package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.WeaponRefusalWords;
import io.github.butterflysmp.rpg.core.build.LandingHook;
import io.github.butterflysmp.rpg.core.build.Touchdown;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.weapon.PounceArc;
import io.github.butterflysmp.rpg.core.weapon.PounceCharges;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponService;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import io.github.butterflysmp.rpg.paper.fight.FightFixtures;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Optional;
import java.util.UUID;

/**
 * THE SKREEL SPEAR'S POUNCE, ON THE SERVER (the seat's brief K2, 2026-12-18). Every decision is core's
 * ({@link PounceCharges} for the hold, {@link PounceArc} for the launch and the landing); this is their {@link
 * PounceCharges.Port} over him, the hold's tick on his entity scheduler, and the Shift events RpgListeners hands it.
 *
 * <p><b>SHIFT IS READ FROM {@code PlayerToggleSneakEvent}</b>, the Bukkit API, at MONITOR and never cancelled: this
 * changes nothing about Shift for anyone, and acts only when the main hand holds a weapon that binds
 * {@link WeaponDefinition#SNEAK_CHARGE}. A sneak, a sneak-click on a block, a stone, and the spear's own held-right-click
 * charge are untouched (none of them is asked here).
 *
 * <p><b>THE LAUNCH</b> ({@link #launch}): the weapon fires its trigger through {@link WeaponService#fire}, the one path
 * that checks the cooldown, spends the Strength and starts the cooldown atomically; only a Success launches. His aim is the
 * living body or block under his crosshair, else the point {@code range} along his level look, brought down to the
 * ground; clamped to {@code range} horizontally. He is set ONE velocity ({@link PounceArc#solve}) and the safe-landing mark
 * is armed with a hook ({@code SafeLandings}, the dash's and Solar Divergence's): no fall damage, and where it ends in a
 * slam his landing is ONE instant pulse front ({@code CastExecutor.blastAt}, the PULSE path: never a player, a summon or
 * a passive body) carrying the trigger's on_hit, and every body it struck is pushed the Skreel's way.
 *
 * <p><b>THREADING.</b> Every entry is on his own thread: the sneak event, the hold's tick (his entity scheduler), the
 * quit, death and world events, and the mark's hook (SafeLandings steps on his entity scheduler). The landing's ring is
 * at his feet, which his thread owns.
 */
public final class PounceService implements PounceCharges.Port {

    /** How far down the ground under an aim in the air is looked for (CC'S CALL, 2026-12-18). */
    static final double GROUND_PROBE_BLOCKS = 24.0;
    /** How far along his look the crosshair is traced, before the horizontal clamp (CC'S CALL, 2026-12-18). */
    static final double TRACE_FACTOR = 3.0;

    private final AdapterContext adapters;
    private final WeaponService weaponService;
    private final CooldownTracker cooldowns;
    private final ResourcePool resources;
    private final FightFixtures fights;
    private final PounceCharges charges;

    public PounceService(AdapterContext adapters, WeaponService weaponService, CooldownTracker cooldowns,
                         ResourcePool resources, FightFixtures fights) {
        this.adapters = adapters;
        this.weaponService = weaponService;
        this.cooldowns = cooldowns;
        this.resources = resources;
        this.fights = fights;
        this.charges = new PounceCharges(this, this::trace);
    }

    private void trace(String line) {
        if (adapters.mobTrace().getAsBoolean()) adapters.log().info(line);
    }

    /** Shift went down ({@code sneaking}) or came up, from {@code PlayerToggleSneakEvent}. */
    public void onToggle(Player p, boolean sneaking) {
        UUID id = p.getUniqueId();
        if (!sneaking) {
            charges.release(id);
            return;
        }
        Optional<String> weaponId = WeaponItems.heldWeaponId(p, adapters.keys());
        if (weaponId.isEmpty()) return;
        Optional<TriggerBinding> trigger = adapters.weapons().find(weaponId.get())
                .flatMap(w -> w.trigger(WeaponDefinition.SNEAK_CHARGE));
        if (trigger.isEmpty()) return;
        long hold = charges.press(id, weaponId.get(), trigger.get());
        if (hold > 0) adapters.scheduler().onEntityLater(p, () -> step(p, hold), 1);
    }

    private void step(Player p, long hold) {
        if (charges.tick(p.getUniqueId(), hold)) adapters.scheduler().onEntityLater(p, () -> step(p, hold), 1);
    }

    /** His quit, death, a fight's DOWN, or world change: any hold ends silently. */
    public void clear(Player p, PounceCharges.Reason why) {
        charges.clear(p.getUniqueId(), why);
    }

    /** The plugin's disable. */
    public void onDisable() {
        charges.clearAll(PounceCharges.Reason.DISABLE);
    }

    // --- the port ---------------------------------------------------------------------------------------------------

    @Override
    public PounceCharges.Footing footing(UUID who, String weaponId) {
        Player p = Bukkit.getPlayer(who);
        if (p == null) return new PounceCharges.Footing(false, false, false, false, false, false, false, false, false);
        boolean holds = WeaponItems.heldWeaponId(p, adapters.keys()).map(weaponId::equals).orElse(false);
        // SWIMMING is any water or lava about him, not only the swimming pose: a pounce from a riverbed is refused.
        boolean swimming = p.isSwimming() || p.isInWater() || p.isInLava();
        return new PounceCharges.Footing(holds, p.isInsideVehicle(), p.isFlying(), p.isGliding(), swimming,
                fights != null && fights.isDown(p), fights != null && fights.inReviveReach(p), p.isOnGround(),
                p.isSneaking());
    }

    @Override
    public PounceCharges.Refusal refusal(UUID who, TriggerBinding trigger) {
        if (!cooldowns.isReady(who, trigger.ability().id())) return PounceCharges.Refusal.COOLDOWN;
        ResourceCost cost = trigger.ability().cost();
        if (cost.amount() > 0 && resources.current(who, cost.resourceId()) < cost.amount()) {
            return PounceCharges.Refusal.STRENGTH;
        }
        return PounceCharges.Refusal.NONE;
    }

    @Override
    public void cue(UUID who, PounceCharges.Cue cue, CastSpec.Pounce spec) {
        Player p = Bukkit.getPlayer(who);
        if (p == null) return;
        String visual = switch (cue) {
            case START -> spec.startVisual();
            case CHARGE -> spec.chargeVisual();
            case FULL -> spec.fullVisual();
        };
        if (visual == null) return;
        Location l = p.getLocation();
        // The charge's particles at his middle, as the Skreel's are drawn at its middle; the sounds at his feet.
        double up = cue == PounceCharges.Cue.CHARGE ? 1.0 : 0.0;
        new PaperCombatWorld(p.getWorld(), adapters).present(new Vec3(l.getX(), l.getY() + up, l.getZ()), visual);
    }

    @Override
    public void refused(UUID who, TriggerBinding trigger, PounceCharges.Refusal why) {
        Player p = Bukkit.getPlayer(who);
        if (p == null) return;
        if (why == PounceCharges.Refusal.COOLDOWN) {
            WeaponCooldownNotice.onCooldown(p, trigger, new CastResult.OnCooldown(
                    cooldowns.ticksRemaining(who, trigger.ability().id())), cooldowns, adapters.notices());
        } else if (why == PounceCharges.Refusal.STRENGTH) {
            ResourceCost cost = trigger.ability().cost();
            say(p, new CastResult.InsufficientResource(cost.resourceId(), cost.amount(),
                    resources.current(who, cost.resourceId())));
        }
    }

    @Override
    public String name(UUID who) {
        Player p = Bukkit.getPlayer(who);
        return p == null ? who.toString() : p.getName();
    }

    private void say(Player p, CastResult result) {
        WeaponRefusalWords.of(result).ifPresent(words -> WeaponCooldownNotice.notEnough(p, words, cooldowns,
                adapters.notices()));
    }

    @Override
    public boolean launch(UUID who, String weaponId, TriggerBinding trigger) {
        Player p = Bukkit.getPlayer(who);
        if (p == null || !(trigger.ability().cast() instanceof CastSpec.Pounce spec)) return false;
        if (WeaponDurability.isBroken(p.getInventory().getItemInMainHand())) {
            BrokenNotice.notify(p, cooldowns);
            return false;
        }
        Location eye = p.getEyeLocation();
        Location at = p.getLocation();
        Vec3 feet = new Vec3(at.getX(), at.getY(), at.getZ());
        CastResult result = weaponService.fire(BukkitCombatant.snapshot(p, adapters.stats(), adapters.keys()), trigger,
                ViewAim.of(eye), new PaperCombatWorld(p.getWorld(), adapters).behavioursOf(who));
        if (result instanceof CastResult.OnCooldown) {
            WeaponCooldownNotice.onCooldown(p, trigger, result, cooldowns, adapters.notices());
            return false;
        }
        if (!(result instanceof CastResult.Success)) {
            say(p, result);
            return false;
        }
        Vec3 aim = groundedAim(p, eye, feet, aimOf(p, eye, feet, spec.range()), spec.range());
        PounceArc.Launch launch = PounceArc.solve(feet, aim, spec.launchVertical());
        p.setVelocity(new Vector(launch.velocity().x(), launch.velocity().y(), launch.velocity().z()));
        adapters.safeLandings().arm(p, adapters.scheduler(), new LandingHook() {
            @Override public void landed(Vec3 where, Touchdown how) {
                land(p, weaponId, trigger, spec, where, how);   // K6: the launching weapon's id travels to the landing
            }

            @Override public void ended(Touchdown how) {
                trace(PounceArc.landLine(p.getName(), how, null));
            }
        });
        if (spec.launchVisual() != null) new PaperCombatWorld(p.getWorld(), adapters).present(feet, spec.launchVisual());
        trace(PounceArc.launchLine(p.getName(), weaponId, feet, aim, launch));
        return true;
    }

    /**
     * The landing, on his thread from the mark's hook: one instant front at his feet, and the Skreel's push.
     *
     * <p>K6 (the seat's amendment 1, 2026-12-18; SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN): only with the weapon of the
     * id that launched him still in his main hand ({@link PounceArc#landingRefusal}). Otherwise the landing is still safe
     * (the mark already ended) and still heard ({@code land_visual} at his feet), and strikes and pushes nothing, with one
     * {@code POUNCE nohit} line. The engine prices a hit from what he holds when it commits, so this keeps a swap in the
     * air from changing the price either way.
     */
    private void land(Player p, String weaponId, TriggerBinding trigger, CastSpec.Pounce spec, Vec3 feet, Touchdown how) {
        trace(PounceArc.landLine(p.getName(), how, feet));
        if (!p.isOnline() || p.isDead()) return;
        Optional<String> held = WeaponItems.heldWeaponId(p, adapters.keys());
        Optional<String> refusal = PounceArc.landingRefusal(weaponId, held);
        if (refusal.isPresent()) {
            if (spec.landVisual() != null) new PaperCombatWorld(p.getWorld(), adapters).present(feet, spec.landVisual());
            trace(PounceArc.noHitLine(p.getName(), weaponId, held, refusal.get()));
            return;
        }
        CastResult.Success landing = new CastResult.Success(PounceArc.landingAbility(trigger.ability(), spec),
                BukkitCombatant.snapshot(p, adapters.stats(), adapters.keys()), ViewAim.of(p.getEyeLocation()), true);
        new CastExecutor(new PaperCombatWorld(p.getWorld(), adapters))
                .onPulseHit((body, origin) -> {
                    Vec3 push = PounceArc.push(origin, body.state().position(), spec);
                    body.handle().applyKnockback(push, push.length());
                })
                .blastAt(landing, feet);
    }

    /**
     * WHERE HE AIMS: the feet of the living body under his crosshair, else the block face it meets, within
     * {@link #TRACE_FACTOR} x {@code range} along his look; else the point {@code range} along his LEVEL look, brought down
     * to the first block within {@link #GROUND_PROBE_BLOCKS} below it, or at his own height if there is none.
     */
    private static Vec3 aimOf(Player p, Location eye, Vec3 feet, double range) {
        World w = p.getWorld();
        Vector dir = eye.getDirection();
        RayTraceResult hit = w.rayTrace(eye, dir, range * TRACE_FACTOR, FluidCollisionMode.NEVER, true, 0.0,
                e -> e instanceof LivingEntity && !e.getUniqueId().equals(p.getUniqueId()));
        if (hit != null) {
            if (hit.getHitEntity() != null) {
                Location l = hit.getHitEntity().getLocation();
                return new Vec3(l.getX(), l.getY(), l.getZ());
            }
            Vector v = hit.getHitPosition();
            return new Vec3(v.getX(), v.getY(), v.getZ());
        }
        Vector level = new Vector(dir.getX(), 0, dir.getZ());
        if (level.lengthSquared() < 1e-9) return feet;
        level.normalize().multiply(range);
        return new Vec3(feet.x() + level.getX(),
                groundUnder(w, feet.x() + level.getX(), eye.getY(), feet.z() + level.getZ(), feet.y()),
                feet.z() + level.getZ());
    }

    /**
     * K8 (the seat's amendment 1, 2026-12-18): THE AIM, CLAMPED AND GROUNDED. An aim within {@code range} is kept as the
     * crosshair found it. A farther one is pulled in to {@code range} along the level line ({@link PounceArc#clampAim})
     * and its height is the ground under that point: the downward probe starts on his line of sight there
     * ({@link PounceArc#probeStartY}). The arithmetic is core's and tested; the ray traces are only READ.
     */
    private static Vec3 groundedAim(Player p, Location eye, Vec3 feet, Vec3 aim, double range) {
        if (!PounceArc.clamps(feet, aim, range)) return aim;
        Vec3 clamped = PounceArc.clampAim(feet, aim, range);
        double startY = PounceArc.probeStartY(new Vec3(eye.getX(), eye.getY(), eye.getZ()), aim, range);
        return new Vec3(clamped.x(), groundUnder(p.getWorld(), clamped.x(), startY, clamped.z(), feet.y()), clamped.z());
    }

    /**
     * The top of the first block within {@link #GROUND_PROBE_BLOCKS} below {@code (x, startY, z)}; his {@code feetY} when
     * none is found, or when the probe would start inside a block that is not passable ({@link PounceArc#groundY}).
     */
    private static double groundUnder(World w, double x, double startY, double z, double feetY) {
        Location start = new Location(w, x, startY, z);
        boolean inside = !w.getBlockAt(start).isPassable();
        RayTraceResult ground = inside ? null : w.rayTraceBlocks(start, new Vector(0, -1, 0), GROUND_PROBE_BLOCKS,
                FluidCollisionMode.NEVER, true);
        return PounceArc.groundY(ground == null ? null : ground.getHitPosition().getY(), inside, feetY);
    }
}
