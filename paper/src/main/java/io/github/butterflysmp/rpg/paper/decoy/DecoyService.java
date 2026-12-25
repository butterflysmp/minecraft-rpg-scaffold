package io.github.butterflysmp.rpg.paper.decoy;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.DecoyStates;
import io.github.butterflysmp.rpg.core.ability.Decoys;
import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.CombatSides;
import io.github.butterflysmp.rpg.paper.adapter.EntityTaskTarget;
import io.github.butterflysmp.rpg.paper.adapter.MobTargets;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import io.github.butterflysmp.rpg.paper.adapter.TargetGuard;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import io.github.butterflysmp.rpg.paper.scheduler.TaskHandle;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * THE DECOY'S WIRING (update 7's Levitate, the seat's O3 to O11, 2026-12-21). The decisions are core's ({@link Decoys},
 * {@link DecoyStates}); this class reads the world into values, spawns and removes the body, applies and takes off the
 * three effects, turns mobs on the body, and hides him. Nothing static but the body's tag, nothing saved, every task
 * through the {@code Scheduler}. The Blink Tome's shape ({@code BlinkTomes}): one state per player, an expiry on his own
 * thread through {@code onEntityLater} that ends only THAT state, and every other end told from outside.
 *
 * <h2>The body: two entities, a hit box and a look (O6; A3, A4 and A5 of AMENDMENT 1; C1 of AMENDMENT 2)</h2>
 *
 * Both stand where {@link Decoys#standAt} puts them (on the ground within {@code ground_drop} below him, else where he
 * is), facing his way; both are {@code setPersistent(false)} (never written to a chunk, so a crash leaves none) and tagged
 * with the house's {@code markerEntity} key and {@link #BODY_TAG}; {@link #isBody} answers for either.
 * <ul>
 *   <li><b>THE HIT BOX</b>, whose id the state holds: a {@code Mannequin} that mobs target and hit ({@link #hitBox}).
 *       READ, javap, the pinned 26.3 server jar: it extends {@code Avatar} extends {@code LivingEntity} and neither
 *       overrides {@code hurtServer}, whose refusals before the damage event carry no gamerule (an armour stand's refuse a
 *       mob's hit with no event when MOB_GRIEFING is off, which is why the stand is not the hit box); {@code canBeSeenAsEnemy}
 *       is {@code !isInvulnerable() && canBeSeenByAnyone()} and {@code LivingEntity.canBeSeenByAnyone} has no invisibility
 *       test, so it is NOT invulnerable and is hidden from every client by {@code setVisibleByDefault(false)} (a tracking
 *       rule), still a valid target on the server. It is pickable (C1: {@code collides} is left true, so a mob's projectile
 *       hits it), and {@code setNoPhysics(true)}, so nothing pushes it and it pushes nothing ({@code Entity.push} returns
 *       when either side has no physics); {@code Entity.canBeCollidedWith} is false for it, so nothing walking into it is
 *       blocked. Immovable, silent, without gravity, picks up nothing. Not a {@code Mob}, not {@code Leashable}, not
 *       {@code Shearable}. Every damage event on it is cancelled ({@code RpgListeners.onDecoyBodyDamaged},
 *       {@code onDecoyBodyHitByMob}).</li>
 *   <li><b>THE LOOK</b>, what a player sees: the armour stand with his head (the old game's look: arms, no base plate, no
 *       gravity), a MARKER (no hit box, so nothing hits, clicks, hooks or names it) and invulnerable ({@link #dress}).</li>
 * </ul>
 * An anchor task ({@link #startAnchor}) puts both back every tick, so no push the listeners do not cancel (a piston,
 * flowing water) moves them. They are removed as two separate guarded steps, the hit box first (C2).
 *
 * <h2>The lure (O6)</h2>
 *
 * ONE repeating task per decoy, on the body's own thread, every {@code lure_period_ticks}: every {@link Mob} within
 * {@code lure_radius} blocks of the body that {@link Decoys#lures} admits is given the body as its target, on its own
 * thread, through the one seam ({@link MobTargets#set}). READ: {@code CraftMob.setTarget} passes a null reason, so the
 * seam raises no target event; the rules our target events apply (a stationary mob, a paired Skreel, a shot, a summon)
 * are asked here instead ({@link #bindRefusals}, and the summon side in {@link Decoys#lures}).
 */
public final class DecoyService implements TargetGuard {

    /** The scoreboard tag on every body: the predicate {@link #isBody} reads it, so any system can leave the body out. */
    public static final String BODY_TAG = "rpg_decoy_body";

    /** At the start, mobs this far from him whose target is him forget him (the Blink's {@code FORGET_RADIUS}). */
    static final double FORGET_RADIUS = io.github.butterflysmp.rpg.paper.accessory.BlinkTomes.FORGET_RADIUS;

    private final AdapterContext adapters;
    private final DecoyStates states;
    private final Map<UUID, TaskHandle> lures = new ConcurrentHashMap<>();
    /** A3: each running decoy's LOOK (the marker stand), by player; the state's {@code body} is the hit box. */
    private final Map<UUID, UUID> looks = new ConcurrentHashMap<>();
    /** A4: each running decoy's anchor task, by player. */
    private final Map<UUID, TaskHandle> anchors = new ConcurrentHashMap<>();
    /** Bound once at enable, after the shooter and the pouncer exist: does one of our rules refuse this mob ANY target? */
    private volatile Predicate<Entity> refusedAnyTarget = e -> false;

    public DecoyService(AdapterContext adapters, DecoyStates states) {
        this.adapters = adapters;
        this.states = states;
    }

    /** Is this entity a decoy's body? Read by every system that must leave it out ({@code LiveTargets}, the listeners). */
    public static boolean isBody(Entity entity) {
        return (entity instanceof ArmorStand || entity instanceof Mannequin) && entity.getScoreboardTags().contains(BODY_TAG);
    }

    public DecoyStates states() {
        return states;
    }

    /** The rules our target events apply, asked of a lure that raises no event (a shot, a paired Skreel). Bound once. */
    public void bindRefusals(Predicate<Entity> refused) {
        this.refusedAnyTarget = refused == null ? e -> false : refused;
    }

    /**
     * Does one of our rules refuse this mob ANY target (the predicate {@link #bindRefusals} bound)? Read, never changed,
     * by the Beehive's lure (2026-12-22, {@code SummonService.bindLureRefusals}), which asks Levitate's same question.
     */
    public boolean refusesAnyTarget(Entity mob) {
        return refusedAnyTarget.test(mob);
    }

    /** A boss (O5): the Ender Dragon, or a fight's Mage (its {@code fightMage} key). */
    boolean isBoss(Entity mob) {
        return mob instanceof EnderDragon || mob.getPersistentDataContainer().has(adapters.keys().fightMage);
    }

    // --- THE START ------------------------------------------------------------------------------------------------------

    /**
     * The stone's cast was charged; start his decoy. On his own thread. AMENDMENT 2's C2 (2026-12-22): IF ANY PART OF THE
     * START THROWS, everything it spawned, applied or booked is undone through the same guarded steps {@link #end} uses
     * ({@link #undoStart}), no state is left, and one WARNING is logged. The cast's cost and cooldown stand, as for any cast.
     */
    public void start(Player player, CastSpec.Decoy spec) {
        UUID id = player.getUniqueId();
        if (states.running(id)) end(player, Decoys.EndReason.BROKEN, -1);   // cannot happen: the accept ended it (O8)
        Entity[] spawned = new Entity[2];   // the hit box and the look, each as soon as it exists
        try {
            begin(player, spec, spawned);
        } catch (RuntimeException e) {
            undoStart(player, spawned, e);
        }
    }

    /**
     * C2: A START THAT THREW, UNDONE. If its state was begun, it is ended and {@link #endSteps} run (why=failed: the effects
     * off, the tasks cancelled, the hit box then the look removed); in every case the two spawned entities are removed if
     * they still stand and his look entry is dropped. One WARNING: the start's failure, and the first undo step that threw.
     */
    private void undoStart(Player player, Entity[] spawned, RuntimeException cause) {
        UUID id = player.getUniqueId();
        java.util.List<Decoys.Step> steps = new java.util.ArrayList<>();
        // E3 (AMENDMENT 4, 2026-12-22): the list is BUILT under a guard too, so a throw while building it still removes
        // the hit box and the look below, and nothing escapes start.
        Optional<Decoys.Failure> building = Optional.empty();
        try {
            states.end(id).ifPresent(s -> steps.addAll(endSteps(player, s, Decoys.EndReason.FAILED)));
        } catch (RuntimeException e) {
            building = Optional.of(new Decoys.Failure("end-steps", e));
        }
        steps.add(new Decoys.Step("tasks", () -> cancelTasks(id)));
        steps.add(new Decoys.Step("spawned-body", () -> removeEntity(spawned[0])));
        steps.add(new Decoys.Step("spawned-look", () -> {
            looks.remove(id);
            removeEntity(spawned[1]);
        }));
        Optional<Decoys.Failure> undo = Decoys.runEach(steps);
        adapters.log().warning(Decoys.startFailedLine(player.getName(), cause, building.isPresent() ? building : undo));
    }

    private static void removeEntity(Entity e) {
        if (e != null && e.isValid()) e.remove();
    }

    /** The start itself: every step after the one before it, the forget pass last. */
    private void begin(Player player, CastSpec.Decoy spec, Entity[] spawned) {
        UUID id = player.getUniqueId();
        Location here = player.getLocation();
        // A5: on the first ground below him within ground_drop, facing his way (the scan finds the block under his feet
        // when he stands, so "on the ground" needs no separate read). A3: the hit box, then the look, at the one place.
        Vec3 stand = Decoys.standAt(vec(here), false, spec.groundDrop(), y -> topOf(here, y));
        Location at = new Location(here.getWorld(), stand.x(), stand.y(), stand.z(), here.getYaw(), 0f);
        Mannequin body = at.getWorld().spawn(at, Mannequin.class, this::hitBox);
        spawned[0] = body;
        ArmorStand look = at.getWorld().spawn(at, ArmorStand.class, s -> dress(s, player));
        spawned[1] = look;
        looks.put(id, look.getUniqueId());
        int now = Bukkit.getCurrentTick();
        int ticks = spec.durationTicks();
        int jumpAmp = Decoys.jumpAmplifier(spec.jumpBoostLevel());
        Decoys.AtStart invis = Decoys.atStart(ticks, 0, effect(player, PotionEffectType.INVISIBILITY));
        Decoys.AtStart jump = jumpAmp < 0 ? new Decoys.AtStart(false, Optional.empty())
                : Decoys.atStart(ticks, jumpAmp, effect(player, PotionEffectType.JUMP_BOOST));
        states.begin(id, new DecoyStates.State(now, now + ticks, body.getUniqueId(), at.getWorld().getName(), spec,
                invis, jump, Bukkit::getCurrentTick));   // D1: the body's own DamageWindow reads the tick the player path's does
        if (invis.apply()) put(player, PotionEffectType.INVISIBILITY, Decoys.ours(ticks, 0));
        if (jump.apply()) put(player, PotionEffectType.JUMP_BOOST, Decoys.ours(ticks, jumpAmp));
        AttributeInstance speed = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(adapters.keys().decoySpeed);
            // TRANSIENT: never written to his saved data (LaunchService's way). MULTIPLY_SCALAR_1 by the file's bonus.
            speed.addTransientModifier(new AttributeModifier(adapters.keys().decoySpeed, spec.speedBonus(),
                    AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
        if (spec.castVisual() != null) new PaperCombatWorld(at.getWorld(), adapters).present(vec(at), spec.castVisual());
        adapters.log().info(Decoys.startLine(player.getName(), body.getUniqueId(), now + ticks));
        startLure(player, body, spec);
        startAnchor(id, body, look, at);
        adapters.scheduler().onEntityLater(player, () -> end(player, Decoys.EndReason.EXPIRED, now), ticks);
        // LAST (C2): every mob on him forgets him, on its own thread; one within the lure radius is turned on the body by
        // the lure. A forgetting cannot be undone and need not be: it only drops HIM as a target.
        for (Entity e : here.getWorld().getNearbyEntities(here, FORGET_RADIUS, FORGET_RADIUS, FORGET_RADIUS)) {
            if (!(e instanceof Mob m) || !player.equals(m.getTarget()) || isBoss(m)) continue;
            adapters.scheduler().onEntity(m, () -> {
                if (m.isValid()) forget(m, player);
            });
        }
    }

    /** A5: the top of the block at {@code y} under {@code here} if it is solid; empty if not, or its chunk is not loaded. */
    private static java.util.OptionalDouble topOf(Location here, int y) {
        org.bukkit.World w = here.getWorld();
        int bx = here.getBlockX();
        int bz = here.getBlockZ();
        if (!w.isChunkLoaded(bx >> 4, bz >> 4)) return java.util.OptionalDouble.empty();   // never load a chunk for this
        org.bukkit.block.Block b = w.getBlockAt(bx, y, bz);
        if (!b.getType().isSolid()) return java.util.OptionalDouble.empty();
        return java.util.OptionalDouble.of(b.getBoundingBox().getMaxY());
    }

    /**
     * A3: THE HIT BOX (class javadoc): a Mannequin no client is sent, that mobs target and hit. Not saved, silent, no
     * gravity, immovable, picks up nothing, NOT invulnerable (the flag would make it no valid target, as for the stand),
     * tagged. AMENDMENT 2's C1 (2026-12-22): COLLIDABLE, so a mob's projectile hits it (READ: {@code setCollidable} writes
     * {@code LivingEntity.collides}; {@code isPickable} is {@code !isRemoved() && collides}; {@code Entity.canBeHitByProjectile}
     * is {@code isAlive() && isPickable()}; {@code Projectile.canHitEntity} asks it), and WITHOUT PHYSICS, so that
     * collidable costs nothing: {@code Entity.push(Entity)} returns when either entity has {@code noPhysics}, so no mob or
     * player shoves it or is shoved by it, and nothing in {@code LivingEntity}, {@code Avatar} or {@code Mannequin} writes
     * the field back.
     */
    private void hitBox(Mannequin m) {
        m.setPersistent(false);
        m.setVisibleByDefault(false);
        m.setSilent(true);
        m.setGravity(false);
        m.setImmovable(true);
        m.setCollidable(true);    // C1: pickable, so a mob's projectile hits it
        m.setNoPhysics(true);     // C1: so no push goes either way
        m.setCanPickupItems(false);
        m.setInvulnerable(false);
        m.addScoreboardTag(BODY_TAG);
        m.getPersistentDataContainer().set(adapters.keys().markerEntity, PersistentDataType.BYTE, (byte) 1);
    }

    /**
     * A4: THE ANCHOR. Every tick, on the hit box's thread: the hit box and the look are put back where they were placed if
     * anything moved them, and taken off any vehicle and cleared of any rider. It stops with the decoy.
     */
    private void startAnchor(UUID id, Mannequin box, ArmorStand look, Location at) {
        UUID boxId = box.getUniqueId();
        TaskHandle[] self = new TaskHandle[1];
        TaskHandle task = RepeatingTask.start(new EntityTaskTarget(box, adapters.scheduler(), adapters.log()), 1,
                "decoy-anchor", () -> {
                    Optional<DecoyStates.State> s = states.state(id);
                    if (s.isEmpty() || !s.get().body().equals(boxId) || !box.isValid()) return false;
                    hold(box, at);
                    if (look.isValid()) hold(look, at);   // FOLIA DEBT: the look stands at the box's point, in its region
                    return true;
                }, () -> anchors.remove(id, self[0]));
        self[0] = task;
        anchors.put(id, task);
    }

    private static void hold(Entity e, Location at) {
        if (e.isInsideVehicle()) e.leaveVehicle();
        if (!e.getPassengers().isEmpty()) e.eject();
        if (e.getLocation().distanceSquared(at) > 1.0e-6) e.teleport(at);
        if (e.getVelocity().lengthSquared() > 0) e.setVelocity(new org.bukkit.util.Vector());
    }

    /**
     * O5: a mob on him forgets him, on its own thread: the Blink Tome's own clears ({@code BlinkTomes.forget}), restated
     * here rather than shared so the Blink's code is untouched. The target through the one seam (a null target is never
     * refused, so {@link MobTargets#set} clears it); then the anger vanilla keeps outside the target.
     */
    private void forget(Mob m, Player him) {
        if (him.equals(m.getTarget())) MobTargets.set(m, null, adapters.targetGuard());
        if (m instanceof org.bukkit.entity.Wolf w && w.isAngry()) w.setAngry(false);
        if (m instanceof org.bukkit.entity.PigZombie z && z.isAngry()) z.setAngry(false);
        if (m instanceof org.bukkit.entity.Bee b && b.getAnger() > 0) b.setAnger(0);
        if (m instanceof org.bukkit.entity.Warden w) w.clearAnger(him);
        if (m instanceof org.bukkit.entity.PiglinAbstract
                && him.getUniqueId().equals(m.getMemory(org.bukkit.entity.memory.MemoryKey.ANGRY_AT))) {
            m.setMemory(org.bukkit.entity.memory.MemoryKey.ANGRY_AT, null);
        }
    }

    /**
     * The old game's look (O6): his head, arms, no base plate, no gravity; not saved; tagged. A3 (2026-12-22): a MARKER,
     * since mobs now target the hit box: no hit box of its own, so nothing hits, clicks, hooks or names it.
     */
    private void dress(ArmorStand stand, Player player) {
        stand.setPersistent(false);
        stand.setGravity(false);
        stand.setArms(true);
        stand.setBasePlate(false);
        stand.setInvulnerable(true);    // A3: it is no target now; the flag refuses what a marker's lack of a box does not
        stand.setMarker(true);
        stand.setVisible(true);
        stand.addScoreboardTag(BODY_TAG);
        stand.getPersistentDataContainer().set(adapters.keys().markerEntity, PersistentDataType.BYTE, (byte) 1);
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta skull) {
            skull.setPlayerProfile(player.getPlayerProfile());
            head.setItemMeta(skull);
        }
        stand.getEquipment().setHelmet(head);
        for (org.bukkit.inventory.EquipmentSlot slot : org.bukkit.inventory.EquipmentSlot.values()) {
            if (slot == org.bukkit.inventory.EquipmentSlot.BODY || slot == org.bukkit.inventory.EquipmentSlot.SADDLE) continue;
            stand.addEquipmentLock(slot, ArmorStand.LockType.REMOVING_OR_CHANGING);
            stand.addEquipmentLock(slot, ArmorStand.LockType.ADDING_OR_CHANGING);
        }
    }

    private void startLure(Player player, LivingEntity body, CastSpec.Decoy spec) {
        UUID id = player.getUniqueId();
        UUID bodyId = body.getUniqueId();
        TaskHandle[] self = new TaskHandle[1];
        TaskHandle task = RepeatingTask.start(new EntityTaskTarget(body, adapters.scheduler(), adapters.log()),
                spec.lurePeriodTicks(), "decoy-lure", () -> {
                    Optional<DecoyStates.State> s = states.state(id);
                    if (s.isEmpty() || !s.get().body().equals(bodyId) || !body.isValid()) return false;
                    lure(player, body, spec.lureRadius());
                    return true;
                }, () -> lures.remove(id, self[0]));
        self[0] = task;
        lures.put(id, task);
        lure(player, body, spec.lureRadius());   // the first pass at the cast, not a period later
    }

    /** One lure pass, on the body's thread: each mob admitted is given the body, on its own thread, through the seam. */
    private void lure(Player player, LivingEntity body, double radius) {
        Location at = body.getLocation();
        int mobs = 0;
        for (Entity e : at.getWorld().getNearbyEntities(at, radius, radius, radius)) {
            if (!(e instanceof Mob m) || !m.isValid() || m.isDead()) continue;
            LivingEntity t = m.getTarget();
            Decoys.Holds holds = t == null ? Decoys.Holds.NOTHING : t.equals(player) ? Decoys.Holds.CASTER
                    : t.equals(body) ? Decoys.Holds.BODY : Decoys.Holds.OTHER;
            Decoys.Near near = new Decoys.Near(CombatSides.of(m, adapters.keys()), m instanceof Enemy,
                    m.getPersistentDataContainer().has(adapters.keys().mobId), isBoss(m),
                    refusedAnyTarget.test(m) || m.getPersistentDataContainer().has(adapters.keys().mobStationary),
                    m.getLocation().distanceSquared(at), holds);
            if (!Decoys.lures(near, radius)) continue;
            mobs++;
            adapters.scheduler().onEntity(m, () -> {
                if (m.isValid() && body.isValid()) MobTargets.set(m, body, adapters.targetGuard());
            });
        }
        if (adapters.mobTrace().getAsBoolean()) adapters.log().info(Decoys.lureLine(player.getName(), mobs));
    }

    // --- O7: A HIT ON THE BODY ------------------------------------------------------------------------------------------

    /**
     * Record one hit on the decoy whose body this is, as the player path would price and admit it
     * ({@link Decoys#admitted}, AMENDMENT 3's D1, 2026-12-22). A stray body records nothing.
     */
    public void recordHit(Entity body, String by, Decoys.Hitter hitter, boolean melee, double meleeAttack, double rawAmount,
                          Optional<io.github.butterflysmp.rpg.core.mob.MobDamagePricing.Resolved> source) {
        Optional<UUID> owner = states.ownerOf(body.getUniqueId());
        if (owner.isEmpty()) return;
        Optional<DecoyStates.State> s = states.state(owner.get());
        if (s.isEmpty() || !s.get().body().equals(body.getUniqueId())) return;
        double amount = s.get().tally().record(hitter, melee, meleeAttack, rawAmount, source);
        if (amount > 0 && adapters.mobTrace().getAsBoolean()) {
            Player p = Bukkit.getPlayer(owner.get());
            adapters.log().info(Decoys.hitLine(p == null ? owner.get().toString() : p.getName(), by, amount));
        }
    }

    /**
     * E2 (AMENDMENT 4, 2026-12-22): A MOB'S ARROW THE BODY TOOK, stopped now and removed one tick later on its own
     * thread. READ, javap, the pinned 26.3 jar: after {@code hurtOrSimulate} answers false, {@code AbstractArrow.onHitEntity}
     * keeps working on the arrow (its fire ticks, {@code deflect(REVERSE)}, then, if it is slower than 1.0E-7, a pickup
     * drop when {@code ALLOWED} and {@code discard}), so it is NOT removed inside its own damage event. Stopped, REVERSE
     * (which scales its own movement) leaves it still, and vanilla discards it in that same call; the pickup is set to
     * DISALLOWED first, so nothing drops. A trident deflects with a movement of its own ({@code ThrownTrident.onHitEntity}),
     * so the one-tick removal is what ends it. Guarded: a throw here is logged and never reaches the recording, which is
     * already done.
     */
    public void dropTakenProjectile(org.bukkit.entity.AbstractArrow arrow) {
        try {
            arrow.setPickupStatus(org.bukkit.entity.AbstractArrow.PickupStatus.DISALLOWED);
            arrow.setVelocity(new org.bukkit.util.Vector());
            adapters.scheduler().onEntityLater(arrow, () -> {
                if (arrow.isValid()) arrow.remove();
            }, 1);
        } catch (RuntimeException e) {
            adapters.log().warning("LEVITATE arrow-failed arrow=" + arrow.getUniqueId() + " error=" + e);
        }
    }

    // --- O8: WHAT ENDS IT EARLY -----------------------------------------------------------------------------------------

    /** Every ACCEPTED cast (AbilityService's O8 listener), on the caster's thread: ended unless a Summoner weapon fired it. */
    public void onAcceptedCast(UUID caster, boolean weaponTrigger) {
        if (!states.running(caster)) return;
        Player p = Bukkit.getPlayer(caster);
        if (p == null) return;
        if (Decoys.endsOnCast(weaponTrigger, heldClass(p))) end(p, Decoys.EndReason.BROKEN, -1);
    }

    /** His melee hit LANDED ({@code RpgListeners.onPlayerMeleeAttack}): ended unless made with a Summoner weapon. */
    public void onHitLanded(Player player) {
        if (!states.running(player.getUniqueId())) return;
        if (Decoys.endsOnHit(heldClass(player))) end(player, Decoys.EndReason.BROKEN, -1);
    }

    /** The class of the weapon of ours in his main hand (WeaponFire fires from the main hand), or null for none. */
    private WeaponClass heldClass(Player p) {
        return io.github.butterflysmp.rpg.paper.weapon.WeaponItems.heldWeaponId(p, adapters.keys())
                .flatMap(adapters.weapons()::find)
                .map(io.github.butterflysmp.rpg.core.weapon.WeaponDefinition::weaponClass).orElse(null);
    }

    /**
     * A PROJECTILE HE LAUNCHED (AMENDMENT 1's A2a, 2026-12-22; {@code RpgListeners.onDecoyLaunch}): ended at the launch.
     * AMENDMENT 2's C5 (2026-12-22): ALWAYS. READ: no Summoner weapon's item can launch a vanilla projectile (a lantern, a
     * bone, pumpkin seeds), and every projectile of ours is spawned with no shooter, so a launch whose shooter is he was made
     * with something other than a Summoner weapon. A stone's or a weapon's own cast already ended it at the accept, and an
     * end is idempotent (the state is removed once), so a cast that also launches cannot end it twice.
     */
    public void onLaunch(Player player) {
        if (states.running(player.getUniqueId())) end(player, Decoys.EndReason.BROKEN, -1);
    }

    /** Death (O9). */
    public void onDeath(Player player) {
        end(player, Decoys.EndReason.DIED, -1);
    }

    /** Quit (O9), while he is still valid and before his data is saved. */
    public void onQuit(Player player) {
        end(player, Decoys.EndReason.QUIT, -1);
    }

    /** A world change (O9): the body stands in the old world. */
    public void onWorldChange(Player player) {
        end(player, Decoys.EndReason.LEFT_WORLD, -1);
    }

    /**
     * The plugin's stop (O9): every decoy ends, every body removed. AMENDMENT 1's A1 (2026-12-22): one player's failure
     * does not skip the others (each is guarded, and logged once at WARNING), and an offline player's lure and anchor are
     * cancelled too.
     */
    public void onDisable() {
        for (UUID id : states.players()) {
            try {
                Player p = Bukkit.getPlayer(id);
                if (p != null) {
                    end(p, Decoys.EndReason.STOPPED, -1);
                } else {
                    states.end(id).ifPresent(s -> Decoys.runEach(java.util.List.of(
                            new Decoys.Step("tasks", () -> cancelTasks(id)),
                            new Decoys.Step("body", () -> removeHitBox(s.body(), null)),
                            new Decoys.Step("look", () -> removeLook(id))))
                            .ifPresent(f -> adapters.log().warning(Decoys.failureLine(id.toString(), f))));
                }
            } catch (RuntimeException e) {
                adapters.log().warning("LEVITATE stop-failed player=" + id + " error=" + e);
            }
        }
    }

    // --- THE END (O9) ---------------------------------------------------------------------------------------------------

    /**
     * End his decoy ({@code startTick} >= 0: only if it is still that one). On his own thread. The body is removed and the
     * three effects taken off, each only if it is still ours. Returns the ended state (piece p reads its tally), empty when
     * none ran.
     */
    public Optional<DecoyStates.State> end(Player player, Decoys.EndReason why, long startTick) {
        UUID id = player.getUniqueId();
        Optional<DecoyStates.State> ended = startTick >= 0 ? states.endIfStarted(id, startTick) : states.end(id);
        if (ended.isEmpty()) return ended;
        DecoyStates.State s = ended.get();
        // AMENDMENT 1's A1 (2026-12-22): EVERY STEP RUNS WHATEVER ANY STEP THROWS (Decoys.runEach), in this order, and the
        // first failure is logged once at WARNING: the state is already removed, so a body left standing would be immortal.
        Decoys.runEach(endSteps(player, s, why))
                .ifPresent(f -> adapters.log().warning(Decoys.failureLine(player.getName(), f)));
        return ended;
    }

    /**
     * The steps of an end, in order (A1): the three effects, the tasks, the HIT BOX, then THE LOOK as a separate step
     * (AMENDMENT 2's C2, 2026-12-22: a throw on one never leaves the other, and the hit box, the one mobs target, goes
     * first), then the line. {@link #undoStart} runs the same list.
     */
    private java.util.List<Decoys.Step> endSteps(Player player, DecoyStates.State s, Decoys.EndReason why) {
        UUID id = player.getUniqueId();
        int now = Bukkit.getCurrentTick();
        int elapsed = (int) (now - s.startTick());
        int ticks = s.spec().durationTicks();
        int jumpAmp = Decoys.jumpAmplifier(s.spec().jumpBoostLevel());
        return java.util.List.of(
                new Decoys.Step("invisibility", () -> apply(player, PotionEffectType.INVISIBILITY, Decoys.atEnd(ticks, 0,
                        s.invisibility(), elapsed, effect(player, PotionEffectType.INVISIBILITY), blinkNeeds(id, now)))),
                new Decoys.Step("jump", () -> apply(player, PotionEffectType.JUMP_BOOST, Decoys.atEnd(ticks, jumpAmp, s.jump(),
                        elapsed, effect(player, PotionEffectType.JUMP_BOOST), 0))),
                new Decoys.Step("speed", () -> {
                    AttributeInstance speed = player.getAttribute(Attribute.MOVEMENT_SPEED);
                    if (speed != null) speed.removeModifier(adapters.keys().decoySpeed);
                }),
                new Decoys.Step("tasks", () -> cancelTasks(id)),
                new Decoys.Step("burst", () -> detonate(player, s, why)),   // Time Bomb (B1: BROKEN's runs next tick)
                new Decoys.Step("body", () -> removeHitBox(s.body(), s.spec().endVisual())),
                new Decoys.Step("look", () -> removeLook(id)),
                new Decoys.Step("line", () -> adapters.log().info(Decoys.endLine(player.getName(), why, s.tally().hits(),
                        s.tally().sum()))));
    }

    /** His lure and anchor, cancelled. */
    private void cancelTasks(UUID id) {
        TaskHandle lure = lures.remove(id);
        if (lure != null) lure.cancel();
        TaskHandle anchor = anchors.remove(id);
        if (anchor != null) anchor.cancel();
    }

    /**
     * TIME BOMB (update 7, P2 to P6, 2026-12-21): at an end {@link Decoys#firesOnEnd} admits (the timer, an early end),
     * the decoy's {@code on_end} effects (an aspect's {@code add_on_end}) fire AT THE BODY, each {@code recorded_damage}
     * carrying the body's sum. A body already gone (its chunk unloaded) fires nothing.
     *
     * <p>AMENDMENT 1's B1 (the seat, 2026-12-22): <b>P4's "before the body is removed" is WITHDRAWN for BROKEN.</b> At a
     * BROKEN end the place, the sum, his snapshot and his own score are captured here, on his thread, the body is removed
     * at once (the next step of {@code end}), and the burst runs on the NEXT tick through the {@code Scheduler}, on the
     * captured place's region ({@link Decoys#burstDelayTicks}). EXPIRED still bursts here, before the body is removed. It
     * fires once: {@code end} runs once per decoy, and this is one of its guarded steps (A1); a burst that throws is
     * logged once at WARNING. Never at death, quit, world change or disable ({@code Decoys.firesOnEnd}).
     */
    private void detonate(Player player, DecoyStates.State s, Decoys.EndReason why) {
        java.util.List<io.github.butterflysmp.rpg.core.ability.effect.EffectSpec> onEnd = s.spec().onEnd();
        if (onEnd.isEmpty() || !Decoys.firesOnEnd(why)) return;
        Optional<Entity> body = bodyOf(s);
        if (body.isEmpty()) return;
        Location at = body.get().getLocation();
        double recorded = s.tally().sum();
        var filled = io.github.butterflysmp.rpg.core.ability.effect.RecordedDamages.filled(onEnd, recorded);
        var snapshot = io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant.snapshot(player, adapters.stats(), adapters.keys());
        var world = new PaperCombatWorld(at.getWorld(), adapters);
        int own = world.ownScoreOf(player.getUniqueId());
        String name = player.getName();
        Runnable burst = () -> {
            try {
                // "decoy": the trace label of the hit
                int victims = new io.github.butterflysmp.rpg.core.ability.CastExecutor(world)
                        .detonateAt("decoy", snapshot, filled, vec(at));
                io.github.butterflysmp.rpg.core.ability.effect.RecordedDamages.first(onEnd).ifPresent(r -> {
                    double floor = io.github.butterflysmp.rpg.core.weapon.GearScore.scaledDamage(r.floor(), own);
                    adapters.log().info(Decoys.timeBombLine(name, recorded, floor,
                            io.github.butterflysmp.rpg.core.ability.effect.RecordedDamages.dealt(r.floor(), own, recorded),
                            victims));
                });
            } catch (RuntimeException e) {
                adapters.log().warning(Decoys.failureLine(name, new Decoys.Failure("burst", e)));
            }
        };
        int delay = Decoys.burstDelayTicks(why);
        if (delay <= 0) {
            burst.run();
        } else {
            adapters.scheduler().onRegionLater(at, burst, delay);
        }
    }

    /** The hit box, if it is still there (its chunk may have unloaded it: then nothing), removed and presented at (C2). */
    private void removeHitBox(UUID box, String visual) {
        Entity body = Bukkit.getEntity(box);   // FOLIA DEBT: read off the body's region; correct on Paper today
        if (body == null || !body.isValid()) return;
        Location at = body.getLocation();
        body.remove();
        if (visual != null) new PaperCombatWorld(at.getWorld(), adapters).present(vec(at), visual);
    }

    /** His look, if it is still there, removed, and his entry for it dropped (C2: a step of its own). */
    private void removeLook(UUID player) {
        UUID lookId = looks.remove(player);
        Entity look = lookId == null ? null : Bukkit.getEntity(lookId);   // FOLIA DEBT, as the hit box's read
        if (look != null && look.isValid()) look.remove();
    }

    /** The body as it stands now, if it does (piece p's burst is centred on it). */
    public static Optional<Entity> bodyOf(DecoyStates.State s) {
        Entity body = Bukkit.getEntity(s.body());
        return body == null || !body.isValid() ? Optional.empty() : Optional.of(body);
    }

    /**
     * A Blink still running that applied NO invisibility of its own (ours was long enough, {@code Blinks.invisibilityAtBlink}):
     * it needs his invisibility for its remaining ticks, so ours ending early gives that back (O4). 0 otherwise.
     * HAZE (its H3, 2026-12-23) is a third owner: a running haze needs its remaining ticks the same way (0 when none runs,
     * and then this is what it was). The longer of the two.
     */
    private int blinkNeeds(UUID id, int now) {
        int blink = adapters.blinked().state(id)
                .filter(b -> !b.invisibility().apply())
                .map(b -> (int) Math.max(0, b.endTick() - now)).orElse(0);
        return Math.max(blink, adapters.hazed().state(id).map(h -> h.left(now)).orElse(0));
    }

    private static void apply(Player player, PotionEffectType type, Blinks.InvisibilityAtEnd act) {
        if (act.action() != Blinks.EndAction.NOTHING) player.removePotionEffect(type);
        act.restore().ifPresent(e -> put(player, type, e));
    }

    /** Ours replaces his own (so vanilla's merging never decides what the end removes): his removed, ours added. */
    private static void put(Player player, PotionEffectType type, Blinks.Effect e) {
        player.removePotionEffect(type);
        player.addPotionEffect(new PotionEffect(type, e.durationTicks(), e.amplifier(), e.ambient(), e.particles(), e.icon()));
    }

    private static Optional<Blinks.Effect> effect(Player p, PotionEffectType type) {
        PotionEffect e = p.getPotionEffect(type);
        if (e == null) return Optional.empty();
        return Optional.of(new Blinks.Effect(e.isInfinite() ? Blinks.Effect.INFINITE : e.getDuration(), e.getAmplifier(),
                e.isAmbient(), e.hasParticles(), e.hasIcon()));
    }

    // --- O5: THE GUARD -------------------------------------------------------------------------------------------------

    /**
     * Hidden from a new victim choice ({@code MobShooter}, {@code MobBeamer}, {@code MobPouncer}): a player whose decoy runs.
     * AMENDMENT 1's A6 (2026-12-22), READ: those three choose victims only for a mob whose definition carries a
     * {@code shot}, a {@code beam} or a {@code pounce} ({@code MobShooter} returns when {@code def.shot()} is null,
     * {@code MobBeamer} when {@code def.beam()} is, {@code MobPouncer} when the rider's {@code pounce()} is); the shipped
     * ones are {@code phalanx.yml} (shot), {@code knell.yml} (beam) and {@code skreel.yml} (pounce), and neither
     * {@code dark_mage.yml} nor {@code ender_dragon.yml} carries any. {@link #isBoss} is true only of an EnderDragon and of
     * the entity {@code FightInstance} keys {@code fightMage}. So no boss chooses through this, and nothing is changed.
     */
    @Override
    public boolean hides(Entity entity) {
        return entity instanceof Player p && states.running(p.getUniqueId());
    }

    /** Refused as a target to every ordinary mob; a boss may still take him (BEN). No side effect, no line. */
    @Override
    public boolean refuses(Entity mob, LivingEntity target) {
        return target instanceof Player p && Decoys.refuses(states.running(p.getUniqueId()), isBoss(mob));
    }

    private static Vec3 vec(Location l) {
        return new Vec3(l.getX(), l.getY(), l.getZ());
    }
}
