package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.summon.SummonBackstop;
import io.github.butterflysmp.rpg.core.summon.SummonCap;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.summon.SummonRemoval;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * THE SUMMON SERVICE (the Summoner slice, 3b; the seat's D1, D3, D6, D7, Q4; 2026-11-24). A 3b summon STANDS WHERE IT
 * WAS SPAWNED AND DOES NOTHING: no guard, no targeting, no left click (PR 4).
 *
 * <p><b>THE CAST (D6).</b> {@code WeaponFire} hands a {@code type: summon} cast here BEFORE the cast is charged.
 * {@link SummonCap} decides; a refusal costs no mana and no cooldown and sends one notice; an allowed cast is charged
 * (the caller's {@code charge}) and, on success, spawns. <b>THE SCALING (D3)</b>: health and hit are the authored values x
 * the held weapon's score / 100, the score read at the cast and fixed ({@code SummonStore.Summon.cast}).
 *
 * <p><b>THE BODY (D1).</b> The entity comes from the summon's YAML; no Java names a wolf. Every vanilla goal removed and
 * only ours added (none in 3b), untamed and ownerless, never saved, attack attribute 0, its health our customHP. The store
 * OWNS the body before it is added to the world, and the tag goes on AFTER (the Lapis Crystal lesson, D7).
 *
 * <p><b>THE LIFECYCLE (D7).</b> Every removal is one {@link SummonRemoval} value, logged {@code SUMMON removed cause=}.
 */
public final class SummonService {

    /** SEAT PLACEHOLDER, OPEN FOR BEN: the one notice of a refused cast, by reason. */
    static String notice(SummonCap.Verdict v, java.util.OptionalInt max) {
        return v == SummonCap.Verdict.REFUSED_UNKNOWN ? "You cannot summon yet: your profile is still loading."
                : "You cannot summon more (max " + (max.isPresent() ? max.getAsInt() : 0) + ").";
    }

    private final AdapterContext ctx;
    private final Supplier<SummonRegistry> registry;
    private final ProfileService profiles;
    private final io.github.butterflysmp.rpg.core.summon.SummonFeeds feeds;
    /** B6: the armor content, so a cast reads the worn set's max_summons grant. */
    private final io.github.butterflysmp.rpg.core.weapon.ArmorRegistry armor;
    /** R2 to R15 (PR 4, 2026-12-08): riding a summon. */
    private final SummonRides rides;
    /** Arcane Battery (2026-12-21, A4): his mana pool, which a battery summon's step reads. */
    private final io.github.butterflysmp.rpg.core.combat.ResourcePool mana;

    public SummonService(AdapterContext ctx, Supplier<SummonRegistry> registry, ProfileService profiles,
                         io.github.butterflysmp.rpg.core.weapon.ArmorRegistry armor,
                         io.github.butterflysmp.rpg.core.summon.SummonFeeds feeds,
                         io.github.butterflysmp.rpg.core.combat.ResourcePool mana) {
        this.ctx = ctx;
        this.registry = registry;
        this.profiles = profiles;
        this.armor = armor;
        this.feeds = feeds;
        this.mana = mana;
        this.rides = new SummonRides(ctx, registry);   // R14: the notice holds the one action bar, through ctx.notices()
    }

    /**
     * H6 (the Beehive, 2026-12-22): does one of our rules refuse this mob ANY target (a Phalanx's shot, a paired Skreel)?
     * Levitate's own question ({@code DecoyService.refusesAnyTarget}), bound once at enable; a hive's lure asks it, since
     * its target seam raises no event.
     */
    private volatile java.util.function.Predicate<Entity> lureRefused = e -> false;

    public void bindLureRefusals(java.util.function.Predicate<Entity> refused) {
        this.lureRefused = refused == null ? e -> false : refused;
    }

    /** Riding a summon (PR 4): the listeners' one way in. */
    public SummonRides rides() {
        return rides;
    }

    /** The "damaged him" feed (4b), for the quit hook to forget him. */
    public io.github.butterflysmp.rpg.core.summon.SummonFeeds feeds() {
        return feeds;
    }

    public SummonStore store() {
        return ctx.summons();
    }

    // ------------------------------------------------------------------------------------------------ the cast

    /**
     * A {@code type: summon} cast from {@code weapon}'s trigger, decided BEFORE {@code charge} (which spends the mana and
     * starts the cooldown, {@code WeaponService.fire}). On the caster's own thread.
     */
    public CastResult cast(Player player, WeaponDefinition weapon, CastSpec.Summon spec, int score,
                           io.github.butterflysmp.rpg.core.summon.SummonEnchants.AtCast enchants, Supplier<CastResult> charge) {
        Optional<SummonDefinition> def = registry.get().find(spec.summonId());
        if (def.isEmpty()) {
            ctx.warnOnce("Summon '" + spec.summonId() + "' named by weapon '" + weapon.id() + "' is not loaded");
            return new CastResult.SummonRefused("That summon is not loaded.");
        }
        // B6 (2026-11-25): the worn set's max_summons is MaxSummons's gear-grants term, read here at every cast from what
        // he wears NOW. Taking the set off removes nothing: the next cast simply obeys the lower cap (SummonCap).
        java.util.OptionalInt max = profiles.maxSummons(player.getUniqueId(),
                io.github.butterflysmp.rpg.paper.health.ArmorSetItems.contributions(player, ctx.keys(), armor).summonGrants());
        // SUMMON COPIES (Ben, 2026-12-20): the cap reads WHICH COPY is cast, by the hidden id of the item in his main hand
        // ("" when it was never stamped: it owns no summon), and every live summon of his in the order it was placed.
        String heldItem = SummonItemIds.read(player.getInventory().getItemInMainHand(), ctx.keys()).orElse("");
        SummonCap.Decision decision = SummonCap.decide(weapon.id(), heldItem, store().live(player.getUniqueId()), max);
        SummonCap.Verdict verdict = decision.verdict();
        if (!verdict.charges()) {
            ctx.log().info("SUMMON refused owner=" + player.getUniqueId() + " weapon=" + weapon.id() + " verdict="
                    + verdict + " max=" + (max.isPresent() ? max.getAsInt() : "unknown") + " "
                    + SummonTrace.itemToken(heldItem));
            return new CastResult.SummonRefused(notice(verdict, max));
        }
        CastResult charged = charge.get();
        if (charged instanceof CastResult.Success) {
            // C1: THE STAMP, only here: the cap allowed it, the charge succeeded, and it is about to spawn.
            String itemId = SummonItemIds.stamp(player, ctx.keys());
            spawn(player, weapon.id(), itemId, decision.replaces(), def.get(), score, weapon.element(), enchants, true);
        }
        return charged;
    }

    /**
     * THE LEFT CLICK'S ORDER (4c; D5 as ruled). The first body on his ray within {@code reach} (passing THROUGH summons, as
     * his shots do, Q3; stopping at a player or a block) becomes the DIRECTED target of HIS summon of this weapon when it is
     * a MOB ({@link #directable}). Nothing of his alive, air, or a player: EMPTY, which the left-click path renders as
     * nothing at all. Only a picked mob charges the cast, so it costs only what the YAML authors.
     */
    public Optional<CastResult> direct(Player player, WeaponDefinition weapon, CastSpec.DirectSummon spec,
                                       Supplier<CastResult> charge) {
        if (beeClick(player, weapon)) return directBees(player, weapon, spec, charge);   // L1 (u7/be-bees): a hive's bees
        // SUMMON COPIES (C4, Ben 2026-12-20: "Only that whistle's wolf"): the summon THE HELD COPY cast. A copy with none
        // alive, or never stamped, orders nothing, exactly as a whistle with no wolf out did; the ridden bite and the
        // ridden fireball below are asked of that same body.
        Optional<UUID> body = store().bodyOf(player.getUniqueId(), weapon.id(),
                SummonItemIds.read(player.getInventory().getItemInMainHand(), ctx.keys()).orElse(""));
        if (body.isEmpty()) return Optional.empty();
        if (rides.bite(player, body.get())) return Optional.empty();   // R10: in the saddle the click IS the bite: no ray, order or cost
        if (rides.train(player, body.get())) return Optional.empty();   // X4 (2026-12-22): a ridden blaze cast with Blaze Train: the click IS the train
        if (rides.fireball(player, body.get())) return Optional.empty();   // B5: a ridden sentry's click IS its fireball: no ray, order or cost
        org.bukkit.Location eye = player.getEyeLocation();
        org.bukkit.util.RayTraceResult hit = player.getWorld().rayTrace(eye, eye.getDirection(), spec.reach(),
                org.bukkit.FluidCollisionMode.NEVER, true, 0.0, e -> {
                    org.bukkit.entity.LivingEntity b = io.github.butterflysmp.rpg.paper.adapter.LiveTargets.resolve(e);
                    return b != null && !b.equals(player) && !io.github.butterflysmp.rpg.paper.adapter.CombatSides.refused(
                            io.github.butterflysmp.rpg.core.mob.MobHostility.Side.PLAYER,
                            io.github.butterflysmp.rpg.paper.adapter.CombatSides.of(b, ctx.keys()));
                });
        org.bukkit.entity.LivingEntity target = hit == null ? null
                : io.github.butterflysmp.rpg.paper.adapter.LiveTargets.resolve(hit.getHitEntity());
        if (target == null || !directable(io.github.butterflysmp.rpg.paper.adapter.CombatSides.of(target, ctx.keys()))) {
            return Optional.empty();
        }
        CastResult charged = charge.get();
        if (charged instanceof CastResult.Success) store().direct(body.get(), target.getUniqueId());
        return Optional.of(charged);
    }

    /**
     * L1 (the Beehive's bees, u7/be-bees): is this left click a Beehive's? True when the held copy has a living bee, or its
     * summon is a standing hive (a hive with none of its bees alive yet, or left). A hive has no ride, so no saddle click
     * is skipped by asking this first.
     */
    private boolean beeClick(Player player, WeaponDefinition weapon) {
        String item = SummonItemIds.read(player.getInventory().getItemInMainHand(), ctx.keys()).orElse("");
        if (item.isEmpty()) return false;
        return !store().bees(player.getUniqueId(), weapon.id(), item).isEmpty()
                || store().slotBody(player.getUniqueId(), weapon.id(), item).filter(store()::isHive).isPresent();
    }

    /**
     * L1, L2 (Ben: "Sends every bee at a mob"): the mob his ray picks, by the same ray and the same rules as the order above
     * ({@link #directable}), becomes the order of EVERY living bee of the held copy's hive, and of the hive itself while it
     * stands, so a bee made while the order lasts takes it ({@link SummonStore#directBees}). With no living bee: EMPTY, and
     * nothing is charged. Mark (L2) needs nothing more: each bee's hit asks its own order ({@link SummonMarks#sent}).
     */
    private Optional<CastResult> directBees(Player player, WeaponDefinition weapon, CastSpec.DirectSummon spec,
                                            Supplier<CastResult> charge) {
        String item = SummonItemIds.read(player.getInventory().getItemInMainHand(), ctx.keys()).orElse("");
        if (store().bees(player.getUniqueId(), weapon.id(), item).isEmpty()) return Optional.empty();
        // the left click's own ray and rules, word for word but for its name (the wiring tests hold the order's ray to one)
        org.bukkit.Location eye = player.getEyeLocation();
        org.bukkit.util.RayTraceResult picked = player.getWorld().rayTrace(eye, eye.getDirection(), spec.reach(),
                org.bukkit.FluidCollisionMode.NEVER, true, 0.0, e -> {
                    org.bukkit.entity.LivingEntity b = io.github.butterflysmp.rpg.paper.adapter.LiveTargets.resolve(e);
                    return b != null && !b.equals(player) && !io.github.butterflysmp.rpg.paper.adapter.CombatSides.refused(
                            io.github.butterflysmp.rpg.core.mob.MobHostility.Side.PLAYER,
                            io.github.butterflysmp.rpg.paper.adapter.CombatSides.of(b, ctx.keys()));
                });
        org.bukkit.entity.LivingEntity target = picked == null ? null
                : io.github.butterflysmp.rpg.paper.adapter.LiveTargets.resolve(picked.getHitEntity());
        if (target == null || !directable(io.github.butterflysmp.rpg.paper.adapter.CombatSides.of(target, ctx.keys()))) {
            return Optional.empty();
        }
        CastResult charged = charge.get();
        if (charged instanceof CastResult.Success) {
            store().directBees(player.getUniqueId(), weapon.id(), item,
                    store().slotBody(player.getUniqueId(), weapon.id(), item).orElse(null), target.getUniqueId());
        }
        return Optional.of(charged);
    }

    // ------------------------------------------------------------------------------------------------ the dismiss

    /**
     * THE DISMISSING CLICK'S SWING (M5): his id to the tick his summon was dismissed. Set only by {@link #dismiss}, taken by
     * the arm swing that follows ({@link #takeDismissedSwing}), dropped at his quit ({@link #forgetDismissed}), so it holds
     * at most one entry per online player. An instance, never a static; a {@code ConcurrentHashMap}, as {@code MeleeHits}'
     * maps are, so it takes no lock of ours.
     */
    private final java.util.Map<UUID, Long> dismissedAt = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * BEN, 2026-12-19: <i>"Left click the summon with its summon weapon to despawn it. Nothing more."</i> Asked by
     * {@code RpgListeners.onSummonDismiss} at the attack, on his thread, before any damage logic. The rule is
     * {@link io.github.butterflysmp.rpg.core.summon.SummonDismiss#dismisses}, over the store's record for the body, him,
     * and his MAIN hand's weapon id. A dismiss is one removal, {@link SummonRemoval#DISMISS}, through
     * {@link SummonRemovals#remove} (its rider ejected, its health record cleared, its body removed, its one line logged),
     * and it charges nothing: no mana, no cooldown, no wear. True when the body was dismissed; the caller then cancels the
     * attack. False, and nothing touched, for every other click.
     */
    public boolean dismiss(Player clicker, Entity attacked) {
        UUID body = attacked.getUniqueId();
        // SUMMON COPIES (C4): and the main hand's hidden id, so only the copy that cast it dismisses it.
        if (!io.github.butterflysmp.rpg.core.summon.SummonDismiss.dismisses(store().of(body), clicker.getUniqueId(),
                io.github.butterflysmp.rpg.paper.weapon.WeaponItems.heldWeaponId(clicker, ctx.keys()),
                SummonItemIds.read(clicker.getInventory().getItemInMainHand(), ctx.keys()))) {
            return false;
        }
        if (!SummonRemovals.remove(ctx, body, SummonRemoval.DISMISS)) return false;
        dismissedAt.put(clicker.getUniqueId(), (long) Bukkit.getCurrentTick());
        return true;
    }

    /**
     * M5: is this main-hand swing the dismissing click's own (its punch, which the server handles after its attack)? Taken,
     * so it answers true once; a mark from a swing that never came (the selftest's {@code attack} drives no swing) is
     * dropped here, stale, by the next swing.
     */
    public boolean takeDismissedSwing(Player player) {
        Long at = dismissedAt.remove(player.getUniqueId());
        return at != null && io.github.butterflysmp.rpg.core.summon.SummonDismiss.swallowsSwing(at, Bukkit.getCurrentTick());
    }

    /** His quit: nothing of his is kept. */
    public void forgetDismissed(UUID player) {
        dismissedAt.remove(player);
    }

    /** D5: only a body the summon may harm can be ordered: a MOB, by the one table (never a player, never a summon). */
    static boolean directable(io.github.butterflysmp.rpg.core.mob.MobHostility.Side side) {
        return io.github.butterflysmp.rpg.core.mob.MobHostility.summonHarms(side, false);
    }

    /**
     * THE BODY'S SET-UP (D1). Each call, and what stands behind it: <br>
     * {@code World.spawn(Location, Class, Consumer)}: the consumer runs on the new entity BEFORE it is added (paper-api,
     * READ by its signature; "before it is added" is its javadoc's, INFERRED) <br>
     * {@code setPersistent(false)}: never saved, D1(b) READ ({@code saveAsPassenger} refuses an entity whose
     * {@code persist} is false unless forced) <br>
     * {@code MobGoals.removeAllGoals}: every vanilla goal gone, D1(a) READ (only {@code registerGoals}, run once by
     * {@code Mob}'s constructor, adds any); the backstop re-checks <br>
     * {@code Tameable.setTamed(false)}, {@code setOwner(null)}: untamed and ownerless (its interactions are cancelled)
     * <br> {@code ATTACK_DAMAGE} base 0: D1(e), no vanilla hit may deal anything; its health stays vanilla's (8 for a
     * wolf, READ) because its HP is our customHP, {@code bootstrapIfAbsent} with the scaled health before it is added.
     *
     * <p><b>THE ONE SPAWN PATH, for a weapon's cast and an armour set's kept summon (the Voidren set's V4, 2026-12-19).</b>
     * Package-private, not private, so {@link ArmorSummonDriver} (this package) reaches it; nothing outside the summon
     * package can. A cast passes its weapon id, its enchants and {@code canBeHurt} true; a set passes its key
     * ({@code armorset:<tier>}), {@code AtCast.NONE} and its entry's {@code can_be_hurt}. {@code weaponId} is the STORE
     * KEY either way.
     *
     * <p>SUMMON COPIES (2026-12-20): this form is a set's, which no item casts ({@code itemId} {@code ""}, nothing to
     * evict); a weapon's cast passes its item's id and the body its cap ruled replaced.
     */
    void spawn(Player owner, String weaponId, SummonDefinition def, int score, String element,
               io.github.butterflysmp.rpg.core.summon.SummonEnchants.AtCast enchants, boolean canBeHurt) {
        spawn(owner, weaponId, "", Optional.empty(), def, score, element, enchants, canBeHurt);
    }

    /**
     * THE SPAWN, with the casting item's id ({@code ""} for a set) and {@code evict}, the body {@code SummonCap} ruled this
     * cast replaces when it is not this item's own (the oldest summon of another copy of the weapon, at a full cap). The
     * store removes that body as it places the new one, and it is discarded with cause REPLACE, as a same-item replace is.
     */
    void spawn(Player owner, String weaponId, String itemId, Optional<UUID> evict, SummonDefinition def, int score,
               String element, io.github.butterflysmp.rpg.core.summon.SummonEnchants.AtCast enchants, boolean canBeHurt) {
        EntityType type = Registry.ENTITY_TYPE.get(NamespacedKey.minecraft(def.entity()));
        if (type == null || type.getEntityClass() == null || !Mob.class.isAssignableFrom(type.getEntityClass())) {
            ctx.warnOnce("Summon '" + def.id() + "' names '" + def.entity() + "', which is not a mob; nothing spawned");
            return;
        }
        Location at = owner.getLocation();
        if (def.kind() instanceof SummonDefinition.Sentry sentry) {
            // M4, CC'S CALL: a sentry is born at its hover point on his LEFT (so it does not stand in his feet and push
            // him, as the wolf's spawn did in V7 (b), nor in front of his aim). Alternative: at his feet, as the wolf.
            org.bukkit.util.Vector facing = owner.getLocation().getDirection().setY(0);
            if (facing.lengthSquared() < 1e-9) facing = new org.bukkit.util.Vector(1, 0, 0);
            facing.normalize();
            Vec3 him = vec(at);
            Vec3 point = io.github.butterflysmp.rpg.core.summon.SummonSentry.hoverPoint(sentry, him,
                    him.add(new Vec3(facing.getZ(), 0, -facing.getX())));
            at = new Location(at.getWorld(), point.x(), point.y(), point.z(), at.getYaw(), 0);
        } else if (def.kind() instanceof SummonDefinition.Watcher watcher) {
            // R2: a watcher is born ON ITS ORBIT POINT for this tick (above him, never in his feet or his aim).
            Vec3 point = io.github.butterflysmp.rpg.core.summon.SummonWatcher.orbitPoint(watcher, vec(at),
                    Bukkit.getCurrentTick());
            at = new Location(at.getWorld(), point.x(), point.y(), point.z(), at.getYaw(), 0);
        } else if (def.kind() instanceof SummonDefinition.Hive hive) {
            // H3 (the Beehive, 2026-12-22): a hive stands on the ground beneath him (Levitate's ground_drop rule).
            at = SummonHives.standAt(owner, hive);
        } else if (def.kind() instanceof SummonDefinition.Vanguard) {
            // CC'S CALL (the Mini Golem Seeds brief): a vanguard is born VANGUARD_BIRTH blocks on his LEFT, level with his
            // feet (not in his feet, which pushed him for the wolf, V7 (b); not in front of his aim). Alternative: his feet.
            at = at.clone().add(leftOf(owner).multiply(VANGUARD_BIRTH));
        }
        // R13: a recast from the saddle of the body it replaces: the new body is born at the OLD body's feet, facing his way.
        // SUMMON COPIES: "the body it replaces" is this item's own (or a set's key's), else the body the cap ruled evicted.
        Entity riding = owner.getVehicle();
        Optional<UUID> replacing = store().slotBody(owner.getUniqueId(), weaponId, itemId).or(() -> evict);
        if (riding != null && replacing.filter(riding.getUniqueId()::equals).isPresent()) {
            Location feet = riding.getLocation();
            at = new Location(feet.getWorld(), feet.getX(), feet.getY(), feet.getZ(), owner.getLocation().getYaw(), 0);
        }
        Optional<SummonStore.Summon>[] replaced = new Optional[] {Optional.empty()};
        SummonStore.Summon[] placed = new SummonStore.Summon[1];
        double[] scaledEye = new double[1];
        Mob body = (Mob) at.getWorld().spawn(at, type.getEntityClass(), e -> {
            Mob mob = (Mob) e;
            // S1 (READ): the eye the constructor cached, UNSCALED, read before the scale is set; the server keeps it
            // unscaled through the body's first tick, so every bolt is sent from this x the scale, never the cache.
            scaledEye[0] = def.eyeHeight(mob.getEyeHeight());
            mob.setPersistent(false);
            Bukkit.getMobGoals().removeAllGoals(mob);
            if (mob instanceof Tameable t) {
                t.setTamed(false);
                t.setOwner(null);
            }
            AttributeInstance attack = mob.getAttribute(Attribute.ATTACK_DAMAGE);
            if (attack != null) attack.setBaseValue(0.0);
            // M2: the optional scale (READ: Attribute.SCALE, registered by LivingEntity.createLivingAttributes).
            if (def.scale().isPresent()) {
                AttributeInstance scale = mob.getAttribute(Attribute.SCALE);
                if (scale != null) scale.setBaseValue(def.scale().getAsDouble());
                else ctx.warnOnce("Summon '" + def.id() + "' declares a scale its entity does not carry");
            }
            // M4: a sentry holds itself in the air by our velocity; with gravity on, a goal-less blaze sinks (READ).
            if (def.kind() instanceof SummonDefinition.Sentry) mob.setGravity(false);
            // R2: a watcher holds itself on its orbit by our velocity, as the sentry does its hover.
            if (def.kind() instanceof SummonDefinition.Watcher) mob.setGravity(false);
            // H3, H8 (the Beehive, 2026-12-22): a hive's hit box is invisible, without gravity or physics, and tagged.
            if (def.kind() instanceof SummonDefinition.Hive) SummonHives.prepare(mob);
            // R2 (the seat's ruling on R2's STOP): the file's optional silent. READ (javap, 26.3 jar): the ambient
            // (Mob.playAmbientSound), hurt (LivingEntity.playHurtSound) and death (LivingEntity.handleEntityEvent) sounds
            // all reach Entity.playSound(SoundEvent, float, float), whose first act is isSilent(). Absent, nothing is set.
            if (def.silent()) mob.setSilent(true);
            mob.customName(Component.text(def.name().replace("{owner}", owner.getName())));
            mob.setCustomNameVisible(true);
            placed[0] = SummonStore.Summon.cast(owner.getUniqueId(), weaponId, mob.getUniqueId(), def, score, element, enchants,
                    canBeHurt).withItem(itemId);
            replaced[0] = store().place(placed[0], evict);   // THE STORE OWNS IT before it is added to the world
            ctx.stats().bootstrapIfAbsent(mob.getUniqueId(), placed[0].health(), 0.0, false);
        });
        // AFTER the add: the tag (D7), so no sweep at the add can meet a tagged body the store does not own.
        body.getPersistentDataContainer().set(ctx.keys().summonOwner, PersistentDataType.STRING,
                owner.getUniqueId().toString());
        ctx.log().info(SummonTrace.spawn(placed[0], vec(body.getLocation())));
        // 4b: ITS ONE GOAL, keyed in our namespace (O3), added once the store owns it and it is tagged.
        // M2: the goal its KIND declares. A guard's is the wolf's SummonGoal, exactly as before.
        switch (def.kind()) {
            case SummonDefinition.Guard g -> Bukkit.getMobGoals().addGoal(body, 0, new SummonGoal(ctx, feeds, placed[0], def, body, scaledEye[0]));
            case SummonDefinition.Sentry s -> Bukkit.getMobGoals().addGoal(body, 0, new SummonSentryGoal(ctx, placed[0], s, body, scaledEye[0]));
            case SummonDefinition.Vanguard v -> Bukkit.getMobGoals().addGoal(body, 0,
                    new SummonVanguardGoal(ctx, feeds, placed[0], def, body, scaledEye[0]));
            case SummonDefinition.Watcher w -> Bukkit.getMobGoals().addGoal(body, 0,
                    new SummonWatcherGoal(ctx, feeds, placed[0], w, body, scaledEye[0]));
            // H4 to H8 (the Beehive, 2026-12-22): a hive has NO goal; its one step a tick is SummonHives'.
            // B1 (u7/be-bees): and its bees, each made by SummonBees with this cast's score and enchants (B8).
            case SummonDefinition.Hive h -> SummonHives.start(ctx, placed[0], h, body, lureRefused, h.bees()
                    .map(b -> SummonBees.maker(ctx, feeds, mana, placed[0], b, body)).orElse(null),   // A7 (b): one shared scan per hive
                    // T2 (u7/bg-territorial): and the bees it releases when it ends, made the same way, at its place.
                    h.bees().map(b -> (java.util.function.IntConsumer) n -> SummonBees.release(ctx, feeds, mana, placed[0], b, body, n))
                            .orElse(null));
        }
        // A4 (Arcane Battery, 2026-12-21): its own heal step, only if it was cast with the enchant.
        SummonBatteries.start(ctx, mana, placed[0], body);
        replaced[0].ifPresent(old -> SummonRemovals.discard(ctx, old, SummonRemoval.REPLACE));
    }

    // ------------------------------------------------------------------------------------------------ the backstop

    /** Every {@link SummonBackstop#PERIOD_TICKS}: each owned body judged (owner present? goals still ours?). */
    public void backstopTick() {
        for (SummonStore.Summon s : store().all()) {
            Entity e = Bukkit.getEntity(s.body());
            if (!(e instanceof Mob mob) || !e.isValid()) {
                SummonRemovals.remove(ctx, s.body(), SummonRemoval.BACKSTOP);
                continue;
            }
            ctx.scheduler().onEntity(mob, () -> judge(s, mob));
        }
    }

    private void judge(SummonStore.Summon s, Mob mob) {
        Player owner = Bukkit.getPlayer(s.owner());
        boolean here = owner != null && owner.isOnline() && owner.getWorld().equals(mob.getWorld());
        int foreign = SummonBackstop.foreignGoals(Bukkit.getMobGoals().getAllGoals(mob).stream()   // O3: by key
                .map(g -> g.getKey().getNamespacedKey().getNamespace()).toList(), ctx.keys().summonOwner.getNamespace());
        switch (SummonBackstop.decide(store().owns(s.body()), here, foreign)) {
            case REMOVE -> SummonRemovals.remove(ctx, s.body(), SummonRemoval.BACKSTOP);
            case RESTRIP -> {
                // O3: strip only what is NOT ours, by key; our goal stays.
                for (var g : java.util.List.copyOf(Bukkit.getMobGoals().getAllGoals(mob))) {
                    if (!g.getKey().getNamespacedKey().getNamespace().equals(ctx.keys().summonOwner.getNamespace())) {
                        Bukkit.getMobGoals().removeGoal(mob, g);
                    }
                }
                ctx.log().info(SummonTrace.goalsRestored(s, vec(mob.getLocation()), foreign));
            }
            case KEEP -> { }
        }
    }

    /** CC'S CALL: how far on his left a vanguard is born, blocks. */
    static final double VANGUARD_BIRTH = 2.0;

    /** His left, level: the unit vector (facing.z, 0, -facing.x) of his flat facing (east facing: north). */
    private static org.bukkit.util.Vector leftOf(Player owner) {
        org.bukkit.util.Vector facing = owner.getLocation().getDirection().setY(0);
        if (facing.lengthSquared() < 1e-9) facing = new org.bukkit.util.Vector(1, 0, 0);
        facing.normalize();
        return new org.bukkit.util.Vector(facing.getZ(), 0, -facing.getX());
    }

    static Vec3 vec(Location l) {
        return new Vec3(l.getX(), l.getY(), l.getZ());
    }

}
