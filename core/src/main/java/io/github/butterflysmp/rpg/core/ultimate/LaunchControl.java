package io.github.butterflysmp.rpg.core.ultimate;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * THE LAUNCH AND THE FLOAT, DECIDED (the seat's build brief, Solar Divergence part 2, PR 2, L2 to L8, 2026-12-15). A
 * {@link WindowHold}: opened with the window, closed on every end of it. Pure: it acts on him only through {@link Body},
 * the port the Paper side implements over his attributes, his safe landing and his name.
 *
 * <ul>
 *   <li><b>L2, R1 (THE REPLACE WAY):</b> a window with a launch puts {@link Mod#LAUNCH} on him at its open, for as long as
 *       it is open, so his jump is the launch.</li>
 *   <li><b>L3:</b> a jump is a launch only while his window is open with a launch AND his current input holds jump. The
 *       window is told, and a bare safe landing is armed. A jump while the window still has him AIRBORNE proves he
 *       touched the ground first (a held Space on landing, R1): his landing, then this launch.</li>
 *   <li><b>L4, R2:</b> the float, {@link Mod#FLOAT_GRAVITY} and {@link Mod#FLOAT_DRAG}, from the rise's end
 *       ({@link LaunchFlight}).</li>
 *   <li><b>L5:</b> the float comes off at the first of: float_ticks, a landing, the window's end (any reason, death and
 *       quit included), a teleport or a world change (R5), starting to glide.</li>
 *   <li><b>L6:</b> the landing tells the window he is on the ground.</li>
 *   <li><b>L7:</b> every end of the window, and every join, takes all three {@link Mod}s off.</li>
 *   <li><b>L8:</b> LAUNCH, FLOAT begin and FLOAT end lines.</li>
 * </ul>
 */
public final class LaunchControl implements WindowHold {

    /** The three modifiers a window may put on him, each under its own key. */
    public enum Mod { LAUNCH, FLOAT_GRAVITY, FLOAT_DRAG }

    /** Him, as the Paper side reaches him; every call on his own thread. */
    public interface Body {
        /** Put {@code mod} on him, replacing any of the same key, as an ADD_NUMBER of {@code amount} over the default. */
        void add(UUID who, Mod mod, double amount);

        void remove(UUID who, Mod mod);

        /** A bare safe landing: the launch's own fall does not hurt (L3). */
        void armSafeLanding(UUID who);

        String name(UUID who);
    }

    private record Flight(long id, LaunchFlight flight) {}

    private final Body body;
    private final Consumer<String> trace;
    private final Map<UUID, LaunchPlan> plans = new ConcurrentHashMap<>();
    private final Map<UUID, Flight> flights = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();
    private UltimateWindows windows;

    public LaunchControl(Body body, Consumer<String> trace) {
        this.body = body;
        this.trace = trace;
    }

    /** The store it tells of launches and landings; bound once, after the store is built with this hold in it. */
    public void bindWindows(UltimateWindows windows) {
        this.windows = windows;
    }

    // ---------------------------------------------------------------------------------------------- the hold

    @Override
    public void open(UUID who, WindowContext ctx) {
        if (ctx.spec().launch() == null) return;
        LaunchPlan plan = LaunchPlan.of(ctx.spec().launch());
        plans.put(who, plan);
        body.add(who, Mod.LAUNCH, plan.jumpStrength() - LaunchPhysics.VANILLA_JUMP_STRENGTH);
    }

    @Override
    public void close(UUID who, UltimateWindow.End why) {
        plans.remove(who);
        Flight f = flights.remove(who);
        if (f != null && f.flight().floating()) traceFloatEnd(who, f.flight(), why.token());
        strip(who);
    }

    // ---------------------------------------------------------------------------------------------- the events

    /**
     * L3: a jump, from his feet at {@code y}. Returns the new flight's id, which the caller steps once a tick with
     * {@link #step}; or -1 when the jump is not a launch.
     */
    public long onJump(UUID who, double y, boolean inputHoldsJump) {
        LaunchPlan plan = plans.get(who);
        if (plan == null || !inputHoldsJump) return -1;   // the window is shut (or has no launch), or no jump input: nothing
        UltimateWindow before = windows.window(who).orElseThrow();   // a plan is held only while its window is open
        if (before.phase() == UltimateWindow.Phase.AIRBORNE) land(who, LaunchFlight.End.LANDED);
        windows.launched(who);
        UltimateWindow after = windows.window(who).orElseThrow();
        if (after.phase() != UltimateWindow.Phase.AIRBORNE) return -1;   // an attack under way: not a launch
        long id = ids.incrementAndGet();
        flights.put(who, new Flight(id, LaunchFlight.launched(y)));
        body.armSafeLanding(who);
        trace.accept(String.format(Locale.ROOT, "LAUNCH player=%s strength=%.4f apex_ticks=%d charges=%d",
                body.name(who), plan.jumpStrength(), plan.risingTicks(), after.chargesLeft()));
        return id;
    }

    /** One tick of flight {@code id}. False when the caller should stop stepping: it landed, ended, or is stale. */
    public boolean step(UUID who, long id, boolean onGround, double y) {
        Flight f = flights.get(who);
        LaunchPlan plan = plans.get(who);
        if (f == null || f.id() != id || plan == null) return false;
        LaunchFlight before = f.flight();
        LaunchFlight next = before.step(onGround, y, plan.risingTicks(), plan.floatTicks());
        if (!before.floating() && next.floating()) beginFloat(who, plan, next);
        if (before.floating() && !next.floating()) endFloat(who, next, next.floatEnd().token());
        if (next.phase() == LaunchFlight.Phase.LANDED) {
            if (flights.remove(who, f)) windows.landed(who);   // L6
            return false;
        }
        flights.replace(who, f, new Flight(id, next));
        return true;
    }

    /** L5, R5: a teleport, a world change, or starting to glide: the float ends; the landing is still read. */
    public void interrupt(UUID who, LaunchFlight.End why) {
        Flight f = flights.get(who);
        if (f == null) return;
        LaunchFlight next = f.flight().interrupted(why);
        if (next == f.flight()) return;
        if (f.flight().floating()) endFloat(who, next, why.token());
        flights.replace(who, f, new Flight(f.id(), next));
    }

    /**
     * R11 (part 3): his crash began. The flight is over: the float's two modifiers come off now (the launch's own stays, for
     * his next jump), and nothing steps it further. His landing belongs to the crash's mark, and the window hears of it
     * from the crash, not from here. The two come off whether or not a flight is held (a crash begun from the ground).
     */
    public void crashBegan(UUID who) {
        Flight f = flights.remove(who);
        body.remove(who, Mod.FLOAT_GRAVITY);
        body.remove(who, Mod.FLOAT_DRAG);
        if (f != null && f.flight().floating()) traceFloatEnd(who, f.flight(), LaunchFlight.End.CRASH.token());
    }

    /** L7: at join, nothing of ours is on him, whatever ended his last session. */
    public void onJoin(UUID who) {
        strip(who);
    }

    /** What his flight is doing, for tests and traces. */
    public java.util.Optional<LaunchFlight> flight(UUID who) {
        return java.util.Optional.ofNullable(flights.get(who)).map(Flight::flight);
    }

    // ---------------------------------------------------------------------------------------------- inside

    private void land(UUID who, LaunchFlight.End why) {
        Flight f = flights.remove(who);
        if (f != null && f.flight().floating()) endFloat(who, f.flight(), why.token());
        windows.landed(who);
    }

    private void beginFloat(UUID who, LaunchPlan plan, LaunchFlight at) {
        body.add(who, Mod.FLOAT_GRAVITY, plan.floatGravity() - LaunchPhysics.VANILLA_GRAVITY);
        body.add(who, Mod.FLOAT_DRAG, plan.floatAirDrag() - LaunchPhysics.VANILLA_AIR_DRAG);
        trace.accept(String.format(Locale.ROOT, "FLOAT begin player=%s t=%d gravity=%.5f air_drag=%.3f ticks=%d",
                body.name(who), at.ticks(), plan.floatGravity(), plan.floatAirDrag(), plan.floatTicks()));
    }

    private void endFloat(UUID who, LaunchFlight at, String reason) {
        body.remove(who, Mod.FLOAT_GRAVITY);
        body.remove(who, Mod.FLOAT_DRAG);
        traceFloatEnd(who, at, reason);
    }

    private void traceFloatEnd(UUID who, LaunchFlight at, String reason) {
        trace.accept(String.format(Locale.ROOT, "FLOAT end player=%s t=%d float_ticks=%d reason=%s",
                body.name(who), at.ticks(), at.floatTicks(), reason));
    }

    private void strip(UUID who) {
        for (Mod m : Mod.values()) body.remove(who, m);
    }
}
