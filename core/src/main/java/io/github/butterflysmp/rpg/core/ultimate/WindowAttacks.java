package io.github.butterflysmp.rpg.core.ultimate;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.build.LandingHook;
import io.github.butterflysmp.rpg.core.build.Touchdown;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * THE ATTACK: THE FIREBALL, THE CRASH AND ITS BLAST (the seat's build brief, Solar Divergence part 3, F1 to F8,
 * 2026-12-15). Ben: <i>"Right clicking the ability stone while in this jump shoots a fire ball in the direct the player is
 * looking, dealing massive damage. After the fire ball lands, the player crashes towards where the fireball landed dealing
 * another instance of damage."</i> Every decision is here; the Paper side is the {@link Body} and the thread hops.
 *
 * <p>One attack per player, in three stages:
 * <ol>
 *   <li><b>FLYING</b> (F1): {@link #fired} fires the fireball through the {@link Body}. Its burst is the engine's, Solar
 *       Flare's path, and the engine reports it back (F3) to {@link #burst}, on his thread.</li>
 *   <li><b>CRASHING</b> (F4, R9, R11): at the burst the float's modifiers come off ({@link LaunchControl#crashBegan}),
 *       Strength is restamped (R12), his mark is RE-ARMED with this attack's landing hook, and he is carried toward the
 *       point, one {@link #step} a tick, at the crash's speed, the velocity set every tick.</li>
 *   <li><b>FALLING</b>: the carry stopped (it reached the point, he touched the ground, he made no progress, or its bound
 *       ran out) and he falls as he would.</li>
 * </ol>
 * It ENDS (F5, F6, R10) when the mark's hook reports his rest: a landing, an absorbed fall or a failed take-off BLASTS at his
 * live feet, Strength is restamped, and the window hears {@code CRASH_LANDED}; the mark's backstop, a supersede or a forget
 * blasts nothing and the window hears {@code BOUND}. A teleport, a world change or becoming a passenger ({@link #interrupt})
 * ends it {@code BOUND} at once, at any stage, with no blast. A fireball that never bursts ends it {@code BOUND} at
 * {@link #fizzle}. The window's own end (death, quit, disable) drops it silently ({@link #close}).
 *
 * <p><b>THREADING.</b> Every entry is on his own thread; the Paper side hops the burst onto it.
 */
public final class WindowAttacks implements WindowHold {

    /**
     * NO PROGRESS, AS A COUNT (CC'S CALL, F4): the carry stops when the distance to the point has not shrunk on this many
     * steps in a row. Two, so one tick of a collision's settling does not stop him. The alternative is one: a single
     * blocked tick (a corner he slides off) would stop him short.
     */
    public static final int NO_PROGRESS_STEPS = 2;

    /**
     * THE CARRY'S MARGIN, IN TICKS (CC'S CALL, F4): the carry is bounded at {@code ceil(distance / speed)} plus this. Ten
     * ticks (half a second) covers a carry slowed by a slide along a wall without letting a stuck one run on. The SAME
     * margin bounds a fireball that never reports a burst ({@link #fizzleTicks}): its own lifetime plus this.
     */
    public static final int MARGIN_TICKS = 10;

    /** Him and the world, as the Paper side reaches them; every call on his own thread. */
    public interface Body {
        /** Fire {@code fireball} from his eye down his look, now, and report its burst to {@link #burst} with {@code attack}. */
        void fireball(UUID who, long attack, AbilityDefinition fireball);

        /** Re-arm his mark with {@code hook}: his rest from here is the crash's (a re-arm supersedes the launch's bare mark). */
        void armLanding(UUID who, LandingHook hook);

        /** Set his velocity, in blocks a tick. */
        void push(UUID who, Vec3 velocity);

        /** The crash's blast: {@code crash}'s one instant front at {@code at}. */
        void blast(UUID who, AbilityDefinition crash, Vec3 at);

        /** R12: his Strength restamped, for the reason given ({@code burst} or {@code blast}). */
        void restamp(UUID who, String why);

        String name(UUID who);
    }

    /** What ends an attack with no blast, from outside it (R10). */
    public enum Interrupt {
        TELEPORT, WORLD_CHANGE, PASSENGER;

        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Stage { FLYING, CRASHING, FALLING }

    /** One attack. {@code point} is the fireball's, once it burst; the carry's own state rides beside it. */
    public record Attack(long id, Stage stage, CastSpec.Window.Attack spec, String abilityId, String element, Vec3 point,
                         int steps, int bound, double lastDistance, int stalled, boolean wasOnGround) {
        Attack with(Stage s, Vec3 p, int st, int b, double d, int stl, boolean g) {
            return new Attack(id, s, spec, abilityId, element, p, st, b, d, stl, g);
        }
    }

    private final Body body;
    private final LaunchControl launches;
    private final Consumer<String> trace;
    private final Map<UUID, Attack> attacks = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();
    private UltimateWindows windows;

    public WindowAttacks(Body body, LaunchControl launches, Consumer<String> trace) {
        this.body = body;
        this.launches = launches;
        this.trace = trace;
    }

    /** The store it tells of each attack's end (F6); bound once, after the store is built with this hold in it. */
    public void bindWindows(UltimateWindows windows) {
        this.windows = windows;
    }

    // ---------------------------------------------------------------------------------------------- the abilities

    /**
     * F1, F2: THE FIREBALL AS A CAST. Solar Flare's own shape, one bursting shot: straight ({@code gravity 0}), for the
     * range's whole number of ticks at its speed, bursting into ONE instant front of the fireball's radius, dealing its
     * damage in the ability's element (R14). Its id is the ability's, so its lines read as the ability's. No cost and no
     * cooldown: the window's cast paid for it.
     */
    public static AbilityDefinition fireballAbility(String abilityId, String element, CastSpec.Window.Fireball f) {
        var burst = new CastSpec.Pulses(1, 1, f.radius(), 0, null, f.pulse());
        var shot = new CastSpec.Projectile(f.speed(), 0.0, f.lifetimeTicks(), f.trail(), f.item(), null, null, null, 0,
                burst, f.bodyScale());
        List<EffectSpec.Visual> onCast = f.castVisual() == null ? List.of() : List.of(new EffectSpec.Visual(f.castVisual()));
        return new AbilityDefinition(abilityId, abilityId, element, 0, ResourceCost.FREE, shot,
                List.of(new EffectSpec.Damage(f.damage(), element)), List.of(), onCast);
    }

    /**
     * F5: THE CRASH'S BLAST AS A CAST: one instant pulse front of the crash's radius, its damage in the ability's element
     * (R14). Its id is the ability's with {@code _crash}, so its lines are told from the fireball's.
     */
    public static AbilityDefinition crashAbility(String abilityId, String element, CastSpec.Window.Crash c) {
        return new AbilityDefinition(abilityId + "_crash", abilityId + "_crash", element, 0, ResourceCost.FREE,
                new CastSpec.Pulses(1, 1, c.radius(), 0, null, c.pulse()),
                List.of(new EffectSpec.Damage(c.damage(), element)));
    }

    // ---------------------------------------------------------------------------------------------- the hold

    @Override
    public void open(UUID who, WindowContext ctx) {
    }

    /** The window ended (death, quit, disable, or after the attack that spent it): any attack still held is dropped. */
    @Override
    public void close(UUID who, UltimateWindow.End why) {
        Attack a = attacks.remove(who);
        if (a != null) trace.accept("ATTACK dropped player=" + body.name(who) + " stage=" + token(a.stage()) + " reason=" + why.token());
    }

    // ---------------------------------------------------------------------------------------------- the events

    /**
     * F1: the window answered fire (a charge is spent). Fires the fireball and returns the attack's id, or -1 when his
     * window has no attack (part 2's shape: the fire spends a charge and nothing more).
     */
    public long fired(UUID who) {
        WindowContext ctx = windows.context(who).orElse(null);
        if (ctx == null || ctx.spec().attack() == null) return -1;
        long id = ids.incrementAndGet();
        CastSpec.Window.Attack spec = ctx.spec().attack();
        attacks.put(who, new Attack(id, Stage.FLYING, spec, ctx.abilityId(), ctx.element(), null, 0, 0, 0, 0, false));
        trace.accept(String.format(Locale.ROOT, "ATTACK fire player=%s range=%.1f charges=%d", body.name(who),
                spec.fireball().rangeBlocks(), windows.window(who).map(UltimateWindow::chargesLeft).orElse(0)));
        body.fireball(who, id, fireballAbility(ctx.abilityId(), ctx.element(), spec.fireball()));
        return id;
    }

    /** How long after the fire a fireball with no reported burst is given up on (F1's lifetime plus {@link #MARGIN_TICKS}). */
    public int fizzleTicks(UUID who) {
        Attack a = attacks.get(who);
        return a == null ? MARGIN_TICKS : a.spec().fireball().lifetimeTicks() + MARGIN_TICKS;
    }

    /**
     * F3, F4: attack {@code id}'s fireball burst at {@code point}, for {@code cause}; he stands at {@code feet}. The crash
     * begins: the float's modifiers come off (R11), Strength is restamped (R12), the mark is re-armed with this attack's
     * hook, and the first step is taken now. Returns whether the caller should step him on the next tick.
     */
    public boolean burst(UUID who, long id, Vec3 point, String cause, Vec3 feet, boolean onGround) {
        Attack a = attacks.get(who);
        if (a == null || a.id() != id || a.stage() != Stage.FLYING) return false;
        trace.accept(String.format(Locale.ROOT, "ATTACK burst player=%s cause=%s at=%s", body.name(who), cause, xyz(point)));
        body.restamp(who, "burst");
        launches.crashBegan(who);
        double distance = point.subtract(feet).length();
        double speed = a.spec().crash().speedBlocks();
        int bound = (int) Math.ceil(distance / speed) + MARGIN_TICKS;
        Attack crashing = a.with(Stage.CRASHING, point, 0, bound, distance, 0, onGround);
        attacks.put(who, crashing);
        body.armLanding(who, hook(who, id));
        trace.accept(String.format(Locale.ROOT, "CRASH begin player=%s from=%s to=%s dist=%.2f speed=%.2f bound=%d",
                body.name(who), xyz(feet), xyz(point), distance, speed, bound));
        return step(who, id, feet, onGround);
    }

    /**
     * F4: one tick of the carry, he at {@code feet}. Sets his velocity toward the point at the crash's speed, or stops the
     * carry, and returns whether the caller should step again. It stops, and he is left at rest to fall, when he is within
     * one step of the point, when he TOUCHES the ground (on it now, not on it the tick before: a crash begun on the ground
     * is carried until one of the others), when the distance has not shrunk for {@link #NO_PROGRESS_STEPS} steps, or past
     * its bound.
     */
    public boolean step(UUID who, long id, Vec3 feet, boolean onGround) {
        Attack a = attacks.get(who);
        if (a == null || a.id() != id || a.stage() != Stage.CRASHING) return false;
        double speed = a.spec().crash().speedBlocks();
        Vec3 toPoint = a.point().subtract(feet);
        double distance = toPoint.length();
        int steps = a.steps() + 1;
        int stalled = steps > 1 && distance >= a.lastDistance() ? a.stalled() + 1 : 0;
        String stop = null;
        if (distance <= speed) stop = "point";
        else if (onGround && !a.wasOnGround()) stop = "ground";
        else if (stalled >= NO_PROGRESS_STEPS) stop = "no_progress";
        else if (steps > a.bound()) stop = "bound";
        if (stop != null) {
            body.push(who, Vec3.ZERO);
            attacks.put(who, a.with(Stage.FALLING, a.point(), steps, a.bound(), distance, stalled, onGround));
            trace.accept(String.format(Locale.ROOT, "CRASH carry_end player=%s reason=%s steps=%d feet=%s",
                    body.name(who), stop, steps, xyz(feet)));
            return false;
        }
        body.push(who, toPoint.scale(speed / distance));
        attacks.put(who, a.with(Stage.CRASHING, a.point(), steps, a.bound(), distance, stalled, onGround));
        return true;
    }

    /** R10: a teleport, a world change or becoming a passenger ends his attack at once, at any stage, with no blast. */
    public void interrupt(UUID who, Interrupt why) {
        Attack a = attacks.remove(who);
        if (a == null) return;
        trace.accept("CRASH end player=" + body.name(who) + " stage=" + token(a.stage()) + " reason=" + why.token() + " blast=false");
        windows.attackEnded(who, UltimateWindow.AttackEnd.BOUND);
    }

    /** A fireball that reported no burst within {@link #fizzleTicks}: the attack ends with no crash and no blast. */
    public void fizzle(UUID who, long id) {
        Attack a = attacks.get(who);
        if (a == null || a.id() != id || a.stage() != Stage.FLYING) return;
        attacks.remove(who, a);
        trace.accept("CRASH end player=" + body.name(who) + " stage=flying reason=no_burst blast=false");
        windows.attackEnded(who, UltimateWindow.AttackEnd.BOUND);
    }

    /** What his attack is doing, for tests and traces. */
    public java.util.Optional<Attack> attack(UUID who) {
        return java.util.Optional.ofNullable(attacks.get(who));
    }

    // ---------------------------------------------------------------------------------------------- inside

    /** F5, R10: the mark's report, for attack {@code id} only; a stale hook (an attack already ended) does nothing. */
    private LandingHook hook(UUID who, long id) {
        return new LandingHook() {
            @Override
            public void landed(Vec3 feet, Touchdown how) {
                Attack a = attacks.get(who);
                if (a == null || a.id() != id || a.stage() == Stage.FLYING) return;
                attacks.remove(who, a);
                body.blast(who, crashAbility(a.abilityId(), a.element(), a.spec().crash()), feet);
                body.restamp(who, "blast");
                trace.accept("CRASH end player=" + body.name(who) + " stage=" + token(a.stage()) + " reason="
                        + how.name().toLowerCase(Locale.ROOT) + " blast=true feet=" + xyz(feet));
                windows.attackEnded(who, UltimateWindow.AttackEnd.CRASH_LANDED);
            }

            @Override
            public void ended(Touchdown how) {
                Attack a = attacks.get(who);
                if (a == null || a.id() != id || a.stage() == Stage.FLYING) return;
                attacks.remove(who, a);
                trace.accept("CRASH end player=" + body.name(who) + " stage=" + token(a.stage()) + " reason="
                        + how.name().toLowerCase(Locale.ROOT) + " blast=false");
                windows.attackEnded(who, UltimateWindow.AttackEnd.BOUND);
            }
        };
    }

    private static String token(Stage s) {
        return s.name().toLowerCase(Locale.ROOT);
    }

    private static String xyz(Vec3 v) {
        return String.format(Locale.ROOT, "%.2f %.2f %.2f", v.x(), v.y(), v.z());
    }
}
