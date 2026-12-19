package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.build.Touchdown;
import io.github.butterflysmp.rpg.core.mob.MobPounce;

import java.util.Locale;

/**
 * THE POUNCE'S ARC, AIM AND LANDING (the Skreel Spear, the seat's brief K2, 2026-12-18), pure. BEN: <i>"Hold shift to
 * charge up a jump attack similar to the Skreels attack."</i>
 *
 * <p><b>ONE IMPULSE, BECAUSE A PLAYER'S MOVEMENT IS HIS CLIENT'S.</b> The Skreel holds its horizontal speed every tick of its
 * leap ({@code MobPounce.leap}); a player's velocity re-set every tick fights his client. So the launch is ONE velocity,
 * set once, and the client's own physics carry it: the horizontal speed is solved so that the client's tick loop, run
 * here, touches down on the aim.
 *
 * <p><b>THE CLIENT'S LOOP, READ</b> ({@code javap -c -p} on {@code run/versions/26.3/paper-26.3.jar}, the pinned 26.3,
 * {@code net.minecraft.world.entity.LivingEntity}, 2026-12-18; a player in air with no movement key held, no effect, and
 * default attributes):
 * <ul>
 *   <li>{@code aiStep}, before the move: a PLAYER's horizontal speed is zeroed when its square is under {@code 9.0E-6};
 *       the vertical, when its size is under {@code 0.003} ({@link #STOP_HORIZONTAL_SQR}, {@link #STOP_VERTICAL}).</li>
 *   <li>{@code travelInAir}: he MOVES by his velocity first ({@code handleRelativeFrictionAndCalculateMovement}), then the
 *       velocity becomes {@code (x * h, (y - gravity) * v, z * h)}. {@code h} is the block friction (when he was ON THE
 *       GROUND at the tick's start; {@code fconst_1} in air) times {@code computeModifiedFriction(0.91f, AIR_DRAG_MODIFIER)};
 *       {@code v} is {@code computeModifiedFriction(0.98f, AIR_DRAG_MODIFIER)}; {@code computeModifiedFriction(f, m)} is
 *       {@code clamp(1 - (1 - f) * m, 0, 1)} in FLOAT, and the friction on the ground is
 *       {@code computeModifiedFriction(block friction, FRICTION_MODIFIER)}.</li>
 *   <li>{@code Attributes}: {@code gravity} defaults to {@code 0.08}; {@code air_drag_modifier} and {@code friction_modifier}
 *       to {@code 1.0}. {@code BlockBehaviour.Properties}: a block's friction defaults to {@code 0.6f}.</li>
 * </ul>
 * So the launch tick (he stands on the ground when the velocity is set) keeps {@link #TAKE_OFF_HORIZONTAL} of his
 * horizontal speed, and each tick in the air {@link #AIR_HORIZONTAL}. NOT MODELLED, and each moves the landing: a movement
 * key held in the air, a take-off block of another friction (ice, slime), slow falling or levitation, a ceiling or a wall.
 */
public final class PounceArc {

    private PounceArc() {}

    /** BLOCKS PER TICK SQUARED: vanilla's default {@code gravity} attribute (READ). */
    public static final double GRAVITY = 0.08;

    /** A default block's friction (READ: {@code BlockBehaviour.Properties}, {@code ldc 0.6f}). */
    public static final float DEFAULT_BLOCK_FRICTION = 0.6f;

    /** The horizontal factor of a tick begun in the air: {@code computeModifiedFriction(0.91f, 1)}, as a float. */
    public static final double AIR_HORIZONTAL = modified(0.91f);

    /** The vertical factor of every tick: {@code computeModifiedFriction(0.98f, 1)}, as a float. */
    public static final double VERTICAL_DRAG = modified(0.98f);

    /**
     * The horizontal factor of a tick begun ON THE GROUND of a default block: the block's modified friction times the air's,
     * multiplied as floats as {@code travelInAir} does ({@code fload_3 fload 9 fmul}).
     */
    public static final double TAKE_OFF_HORIZONTAL = (double) (modified(0.6f) * modified(0.91f));

    /** {@code aiStep}'s horizontal stop for a player (READ: {@code ldc2_w 9.0E-6d}). */
    public static final double STOP_HORIZONTAL_SQR = 9.0E-6;

    /** {@code aiStep}'s vertical stop (READ: {@code ldc2_w 0.003d}). */
    public static final double STOP_VERTICAL = 0.003;

    /**
     * TICKS: the longest flight the solve will plan (CC'S CALL, 2026-12-18): three seconds, past the 29 ticks a level
     * {@code launch_vertical 1.2} flight takes. An aim so far below that he cannot come down on it within this many ticks
     * is solved as if he landed at this tick, and he flies on past it.
     */
    public static final int MAX_FLIGHT_TICKS = 60;

    /** {@code computeModifiedFriction(f, 1.0f)}, in float as the jar computes it. */
    static float modified(float f) {
        float v = 1.0f - (1.0f - f) * 1.0f;
        return Math.max(0.0f, Math.min(1.0f, v));
    }

    /** The flight's vertical: the touchdown tick on a surface {@code dy} above his feet, and the highest point risen. */
    public record Flight(int ticks, double apex) {}

    /**
     * THE VERTICAL HALF OF THE CLIENT'S LOOP: from {@code launchVertical} up, the first tick n at which the height risen is
     * at or below {@code dy} while FALLING (the velocity the tick moved by was below 0); at most {@link #MAX_FLIGHT_TICKS}.
     * The same rule as {@code MobPounce.flightTicks}, with the player's vertical stop added.
     */
    public static Flight flight(double launchVertical, double dy) {
        double v = launchVertical;
        double y = 0;
        double apex = 0;
        for (int n = 1; n <= MAX_FLIGHT_TICKS; n++) {
            if (Math.abs(v) < STOP_VERTICAL) v = 0;
            y += v;
            apex = Math.max(apex, y);
            boolean falling = v < 0;
            v = (v - GRAVITY) * VERTICAL_DRAG;
            if (falling && y <= dy) return new Flight(n, apex);
        }
        return new Flight(MAX_FLIGHT_TICKS, apex);
    }

    /**
     * BLOCKS covered horizontally in {@code ticks} ticks per BLOCK PER TICK of launch speed: the launch tick moves by the
     * whole speed and then keeps {@link #TAKE_OFF_HORIZONTAL}; every later tick moves by what is left, then keeps
     * {@link #AIR_HORIZONTAL}. Linear in the speed, so the solve divides by it.
     */
    public static double reachPerSpeed(int ticks) {
        double v = 1.0;
        double covered = 0;
        for (int n = 1; n <= ticks; n++) {
            covered += v;
            v *= n == 1 ? TAKE_OFF_HORIZONTAL : AIR_HORIZONTAL;
        }
        return covered;
    }

    /** The launch: the velocity set once (BLOCKS PER TICK), the planned flight in ticks, the horizontal distance, the apex. */
    public record Launch(Vec3 velocity, int ticks, double horizontal, double apex) {}

    /**
     * THE LAUNCH from {@code feet} toward {@code aim}: up at {@code launchVertical}, and along the horizontal line to the aim
     * at the speed that touches down on it ({@link #reachPerSpeed} of the {@link #flight}'s ticks). An aim straight above or
     * below him launches straight up.
     */
    public static Launch solve(Vec3 feet, Vec3 aim, double launchVertical) {
        Flight f = flight(launchVertical, aim.y() - feet.y());
        double dx = aim.x() - feet.x();
        double dz = aim.z() - feet.z();
        double h = Math.hypot(dx, dz);
        if (h == 0) return new Launch(new Vec3(0, launchVertical, 0), f.ticks(), 0, f.apex());
        double speed = h / reachPerSpeed(f.ticks());
        return new Launch(new Vec3(dx / h * speed, launchVertical, dz / h * speed), f.ticks(), h, f.apex());
    }

    /**
     * Where a launch at {@code horizontalSpeed} and {@code launchVertical} comes down and comes to rest on a surface
     * {@code dy} above his feet, by the WHOLE client loop (both stops, the take-off tick, the slide on a default block
     * after the touchdown). {@code touchdown} and {@code rest} are horizontal distances from his feet.
     */
    public record Path(int touchdownTick, double touchdown, double rest, double apex) {}

    public static Path simulate(double horizontalSpeed, double launchVertical, double dy) {
        double vh = horizontalSpeed;
        double vy = launchVertical;
        double x = 0;
        double y = 0;
        double apex = 0;
        boolean onGround = true;   // he stands when the velocity is set
        int touchdown = -1;
        double atTouchdown = 0;
        for (int n = 1; n <= MAX_FLIGHT_TICKS + 200; n++) {
            if (vh * vh < STOP_HORIZONTAL_SQR) vh = 0;
            if (Math.abs(vy) < STOP_VERTICAL) vy = 0;
            if (touchdown > 0) {
                // On the ground after the touchdown: the slide, at the default block's friction, until the stop.
                if (vh == 0) break;
                x += vh;
                vh *= TAKE_OFF_HORIZONTAL;
                continue;
            }
            x += vh;
            y += vy;
            apex = Math.max(apex, y);
            boolean falling = vy < 0;
            vh *= onGround ? TAKE_OFF_HORIZONTAL : AIR_HORIZONTAL;
            vy = (vy - GRAVITY) * VERTICAL_DRAG;
            onGround = false;
            if (falling && y <= dy) {
                touchdown = n;
                atTouchdown = x;
            }
        }
        return new Path(touchdown, atTouchdown, x, apex);
    }

    /**
     * THE AIM'S CLAMP: {@code aim} brought along the horizontal line from {@code feet} to at most {@code range} blocks away,
     * its height kept. An aim within range is returned unchanged.
     */
    public static Vec3 clampAim(Vec3 feet, Vec3 aim, double range) {
        double dx = aim.x() - feet.x();
        double dz = aim.z() - feet.z();
        double h = Math.hypot(dx, dz);
        if (h <= range) return aim;
        double k = range / h;
        return new Vec3(feet.x() + dx * k, aim.y(), feet.z() + dz * k);
    }

    /** Whether {@code aim} lies more than {@code range} blocks from {@code feet} horizontally, so {@link #clampAim} moves it. */
    public static boolean clamps(Vec3 feet, Vec3 aim, double range) {
        return Math.hypot(aim.x() - feet.x(), aim.z() - feet.z()) > range;
    }

    /**
     * K8 (the seat's amendment 1, 2026-12-18): WHERE THE DOWNWARD PROBE UNDER A CLAMPED AIM STARTS. It is the height of
     * his line of sight (from {@code eye} to the far {@code aim}) at {@code range} blocks out, so a body 36 out and 20 up
     * is looked for under the line he looked along, not at its own height 24 blocks further on. An aim at no horizontal
     * distance (straight up or down; never clamped) answers its own height: no division, no NaN.
     */
    public static double probeStartY(Vec3 eye, Vec3 aim, double range) {
        double h = Math.hypot(aim.x() - eye.x(), aim.z() - eye.z());
        if (h <= range) return aim.y();
        return eye.y() + (aim.y() - eye.y()) * (range / h);
    }

    /**
     * K8: THE AIM'S HEIGHT FROM A DOWNWARD PROBE. {@code hitY} is the top of the first block the probe met (null: none
     * within its reach). A probe that STARTED INSIDE A BLOCK, or found nothing, falls back to his own {@code feetY}.
     */
    public static double groundY(Double hitY, boolean startedInsideABlock, double feetY) {
        if (startedInsideABlock || hitY == null || !Double.isFinite(hitY)) return feetY;
        return hitY;
    }

    /**
     * K6 (the seat's amendment 1, 2026-12-18; SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN): WHETHER THE LANDING STRIKES. It
     * does only when his main hand holds a weapon of the SAME id that launched him ({@code heldAtLanding}); otherwise the
     * landing is safe and heard but hits and pushes nothing, so a swap in the air can neither raise nor lower its price.
     * Empty when it strikes, else the reason for the trace line.
     */
    public static java.util.Optional<String> landingRefusal(String launchedWeaponId,
                                                            java.util.Optional<String> heldAtLanding) {
        if (heldAtLanding.isPresent() && heldAtLanding.get().equals(launchedWeaponId)) return java.util.Optional.empty();
        return java.util.Optional.of("spear_not_in_hand");
    }

    /**
     * THE LANDING AS A CAST: one instant pulse front of the pounce's {@code radius} at his feet ({@code CastExecutor.blastAt},
     * the PULSE path: never a player, a summon or a passive body; never the caster, by his id), carrying the trigger's own
     * {@code on_hit} and presenting {@code land_visual} at its origin. Free and with no cooldown: the trigger paid at the
     * launch. Its id is the trigger's with {@code _land}, so its pulse lines are told from anything else.
     */
    public static AbilityDefinition landingAbility(AbilityDefinition trigger, CastSpec.Pounce spec) {
        return new AbilityDefinition(trigger.id() + "_land", trigger.displayName(), trigger.element(), 0, ResourceCost.FREE,
                new CastSpec.Pulses(1, 1, spec.radius(), 0, null, spec.landVisual()), trigger.onHit());
    }

    /**
     * THE SKREEL'S PUSH on a struck body: {@code knockback.horizontal} along the horizontal line from the landing point to its
     * feet and {@code knockback.vertical} up ({@code MobPounce.push}'s rule, unchanged). A player's ability knockback reads
     * no knockback resistance ({@code KnockbackPush}), so neither does this: resistance 0.
     */
    public static Vec3 push(Vec3 landing, Vec3 victimFeet, CastSpec.Pounce spec) {
        return MobPounce.push(landing, victimFeet, 0.0, spec.knockbackHorizontal(), spec.knockbackVertical());
    }

    /** One line per launch: {@code POUNCE launch player=<p> weapon=<w> from=<x y z> aim=<x y z> h=<b> v=<x y z> ticks=<t> apex=<b>}. */
    public static String launchLine(String player, String weapon, Vec3 from, Vec3 aim, Launch launch) {
        return String.format(Locale.ROOT, "POUNCE launch player=%s weapon=%s from=%s aim=%s h=%.3f v=%s ticks=%d apex=%.3f",
                player, weapon, xyz(from), xyz(aim), launch.horizontal(), xyz(launch.velocity()), launch.ticks(), launch.apex());
    }

    /** One line per landing, slam or not: {@code POUNCE land player=<p> how=<ending> slam=<b> at=<x y z|->}. */
    public static String landLine(String player, Touchdown how, Vec3 feet) {
        return "POUNCE land player=" + player + " how=" + how.name() + " slam=" + how.slams() + " at="
                + (feet == null ? "-" : xyz(feet));
    }

    /** K6: the landing that strikes nothing: {@code POUNCE nohit player=<p> weapon=<launched> held=<id|-> reason=<r>}. */
    public static String noHitLine(String player, String launchedWeaponId, java.util.Optional<String> held, String reason) {
        return "POUNCE nohit player=" + player + " weapon=" + launchedWeaponId + " held=" + held.orElse("-")
                + " reason=" + reason;
    }

    static String xyz(Vec3 v) {
        return String.format(Locale.ROOT, "%.3f %.3f %.3f", v.x(), v.y(), v.z());
    }
}
