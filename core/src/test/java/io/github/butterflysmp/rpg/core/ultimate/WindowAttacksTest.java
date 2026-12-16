package io.github.butterflysmp.rpg.core.ultimate;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.build.LandingHook;
import io.github.butterflysmp.rpg.core.build.Touchdown;
import io.github.butterflysmp.rpg.core.ultimate.LaunchControl.Mod;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindow.End;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindow.Phase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F1 to F8, R9 to R12 (the seat's build brief, Solar Divergence part 3, 2026-12-15): the attack, driven through the real
 * window store and the real {@link LaunchControl}, with a recording {@link WindowAttacks.Body}. The fixture is the shipped
 * attack's numbers (Ben's range 20, 5 and 200, 8 and 260; the SEAT PLACEHOLDERS speed 2.0 and crash 1.5 a tick), so a row's
 * arithmetic is the game's.
 *
 * <p>Ben stands with his feet at {@code FEET} (0, 70, 0), in the air. The fireball bursts at {@code POINT}, 12 blocks east
 * and 6 down: the crash is carried toward it at 1.5 a tick.
 */
class WindowAttacksTest {

    /** The world, as the attack reaches it: every call recorded, in order. */
    static final class FakeBody implements WindowAttacks.Body {
        final List<String> calls = new ArrayList<>();
        AbilityDefinition fireball;
        long fireballAttack = -1;
        LandingHook hook;
        int armed;
        Vec3 lastPush;
        final List<Vec3> blasts = new ArrayList<>();
        AbilityDefinition crash;
        final List<String> stamps = new ArrayList<>();

        @Override public void fireball(UUID who, long attack, AbilityDefinition f) {
            fireball = f;
            fireballAttack = attack;
            calls.add("fireball");
        }

        @Override public void armLanding(UUID who, LandingHook h) {
            hook = h;
            armed++;
            calls.add("arm");
        }

        @Override public void push(UUID who, Vec3 v) {
            lastPush = v;
            calls.add("push");
        }

        @Override public void blast(UUID who, AbilityDefinition c, Vec3 at) {
            crash = c;
            blasts.add(at);
            calls.add("blast");
        }

        @Override public void restamp(UUID who, String why) {
            stamps.add(why);
            calls.add("restamp " + why);
        }

        @Override public String name(UUID who) {
            return "Ben";
        }
    }

    static final CastSpec.Window.Fireball FIREBALL =
            new CastSpec.Window.Fireball(20.0, 2.0, "solar_flare_trail", "fire_charge", 2.5, "solar_flare_cast", 5.0,
                    "solar_flare_burst", 200.0);
    static final CastSpec.Window.Crash CRASH = new CastSpec.Window.Crash(1.5, 8.0, 260.0, null);
    static final CastSpec.Window.Launch BENS = new CastSpec.Window.Launch(8.0, 30, 2.0, 2.0);
    static final CastSpec.Window SPEC =
            new CastSpec.Window(200, 3, "red", BENS, new CastSpec.Window.Attack(FIREBALL, CRASH));

    private static final Vec3 FEET = new Vec3(0, 70, 0);
    private static final Vec3 POINT = new Vec3(12, 64, 0);

    private final UUID ben = UUID.randomUUID();
    private FakeBody body;
    private LaunchControlTest.FakeBody launchBody;
    private List<String> trace;
    private LaunchControl launches;
    private WindowAttacks attacks;
    private UltimateWindows windows;

    @BeforeEach
    void setUp() {
        body = new FakeBody();
        launchBody = new LaunchControlTest.FakeBody();
        trace = new ArrayList<>();
        launches = new LaunchControl(launchBody, trace::add);
        attacks = new WindowAttacks(body, launches, trace::add);
        windows = new UltimateWindows(List.of(launches, attacks), trace::add);
        launches.bindWindows(windows);
        attacks.bindWindows(windows);
        assertTrue(windows.open(ben, "Ben", new WindowContext("solar_divergence", "fire", SPEC)));
    }

    /** A launch, risen to the float (14 ticks, LaunchPhysicsTest), and a fire: the window says fire, the attack is fired. */
    private long launchFloatAndFire() {
        long flight = launches.onJump(ben, 64.0, true);
        assertTrue(flight >= 0);
        for (int t = 1; t <= 15; t++) launches.step(ben, flight, false, 64.0 + Math.min(t, 14) * 0.5);
        assertTrue(launchBody.on.containsKey(Mod.FLOAT_GRAVITY), "floating before the fire");
        assertTrue(windows.fire(ben));
        long id = attacks.fired(ben);
        assertTrue(id >= 0);
        return id;
    }

    private long burst() {
        long id = launchFloatAndFire();
        assertTrue(attacks.burst(ben, id, POINT, "block", FEET, false));
        return id;
    }

    // ============================================================== F1, F2: the fireball

    /**
     * F1, F2: the fire fires ONE fireball, as a cast: straight (gravity 0), at the speed, for range / speed = 10 ticks, so
     * 20 blocks (PRE-RULED: content says 20 blocks and this ties the lifetime to it), bursting into one instant front of 5
     * blocks, 200 fire. Forces red: a lifetime not tied to the range, a gravity, a second shot.
     */
    @Test
    void f1_theFireFiresOneStraightFireballOfTwentyBlocks() {
        long id = launchFloatAndFire();
        assertEquals(id, body.fireballAttack);
        assertEquals(List.of("fireball"), body.calls);
        var shot = assertInstanceOf(CastSpec.Projectile.class, body.fireball.cast());
        assertEquals(0.0, shot.gravity());
        assertEquals(2.0, shot.speed());
        assertEquals(10, shot.maxLifetimeTicks());
        assertEquals(20.0, shot.speed() * shot.maxLifetimeTicks(), "the range, in blocks");
        assertNull(shot.salvo());
        assertNull(shot.spread());
        assertEquals(new CastSpec.Pulses(1, 1, 5.0, 0, null, "solar_flare_burst"), shot.burst());
        assertEquals(List.of(new EffectSpec.Damage(200.0, "fire")), body.fireball.onHit());
        assertEquals(List.of(new EffectSpec.Visual("solar_flare_cast")), body.fireball.onCast());
        assertEquals("solar_divergence", body.fireball.id());
        assertEquals("solar_flare_trail", shot.trail());
        assertEquals("fire_charge", shot.item());
        assertEquals(2.5, shot.bodyScale());
        assertTrue(trace.contains("ATTACK fire player=Ben range=20.0 charges=2"), trace.toString());
    }

    /** A range that is not a whole number of ticks at its speed is refused by name. */
    @Test
    void aRangeThatIsNotWholeTicksIsRefused() {
        var e = org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new CastSpec.Window.Fireball(21.0, 2.0, null, "fire_charge", 0, null, 5.0, null, 200.0));
        assertTrue(e.getMessage().contains("whole number of ticks"), e.getMessage());
    }

    /** An attack with no launch is refused: it is fired in a launch. */
    @Test
    void anAttackNeedsALaunch() {
        var e = org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new CastSpec.Window(200, 3, "red", null, new CastSpec.Window.Attack(FIREBALL, CRASH)));
        assertTrue(e.getMessage().contains("launch"), e.getMessage());
    }

    // ============================================================== F4, R11, R12: the crash begins

    /**
     * F4, R11, R12: at the burst, in this order: Strength restamped ("burst"), the float's modifiers OFF (the launch's own
     * stays, for his next jump), the mark RE-ARMED with this attack's hook, and the first push, 1.5 a tick straight at the
     * point. Forces red: the float's modifiers left on in the crash; the mark not re-armed; no stamp at the burst.
     */
    @Test
    void f4_theBurstRestampsTakesTheFloatOffReArmsTheMarkAndPushesAtThePoint() {
        burst();
        assertEquals(List.of("fireball", "restamp burst", "arm", "push"), body.calls);
        assertFalse(launchBody.on.containsKey(Mod.FLOAT_GRAVITY), "R11: the float's gravity is off in the crash");
        assertFalse(launchBody.on.containsKey(Mod.FLOAT_DRAG), "R11: the float's drag is off in the crash");
        assertTrue(launchBody.on.containsKey(Mod.LAUNCH), "the launch's own modifier stays for the window");
        assertTrue(launches.flight(ben).isEmpty(), "the flight is over; the crash's mark has him");
        assertEquals(1, body.armed);
        assertNotNull(body.hook);
        Vec3 expected = POINT.subtract(FEET).normalize().scale(1.5);
        assertEquals(expected.x(), body.lastPush.x(), 1e-12);
        assertEquals(expected.y(), body.lastPush.y(), 1e-12);
        assertEquals(1.5, body.lastPush.length(), 1e-12);
        assertTrue(trace.contains("ATTACK burst player=Ben cause=block at=12.00 64.00 0.00"), trace.toString());
        assertTrue(trace.contains("FLOAT end player=Ben t=15 float_ticks=1 reason=crash"), trace.toString());
        assertTrue(trace.contains("CRASH begin player=Ben from=0.00 70.00 0.00 to=12.00 64.00 0.00 dist=13.42 speed=1.50 bound=19"),
                trace.toString());
    }

    /** A burst for an attack that is not his live one (stale, or already ended) does nothing. */
    @Test
    void aStaleBurstDoesNothing() {
        long id = launchFloatAndFire();
        assertFalse(attacks.burst(ben, id + 1, POINT, "block", FEET, false));
        assertEquals(List.of("fireball"), body.calls);
    }

    // ============================================================== F4: the carry stops

    /** It reaches the point: within one step (1.5), the carry stops, he is left at rest (velocity 0) to fall. */
    @Test
    void f4_theCarryStopsWithinOneStepOfThePoint() {
        long id = burst();
        Vec3 near = POINT.add(new Vec3(-1.4, 0, 0));
        assertFalse(attacks.step(ben, id, near, false));
        assertEquals(Vec3.ZERO, body.lastPush);
        assertEquals(WindowAttacks.Stage.FALLING, attacks.attack(ben).orElseThrow().stage());
        assertTrue(trace.contains("CRASH carry_end player=Ben reason=point steps=2 feet=10.60 64.00 0.00"), trace.toString());
    }

    /** R9: a wall stops him at its foot: the distance stops shrinking for two steps, and the carry stops. */
    @Test
    void f4_noProgressForTwoStepsStopsTheCarry() {
        long id = burst();
        Vec3 wall = new Vec3(5, 67, 0);
        assertTrue(attacks.step(ben, id, wall, false), "the first step at the wall is progress");
        assertTrue(attacks.step(ben, id, wall, false), "one step without progress is not enough");
        assertFalse(attacks.step(ben, id, wall, false), "the second is");
        assertEquals(Vec3.ZERO, body.lastPush);
        assertTrue(trace.stream().anyMatch(l -> l.startsWith("CRASH carry_end player=Ben reason=no_progress")), trace.toString());
    }

    /** He touches the ground (on it now, not the tick before): the carry stops. */
    @Test
    void f4_touchingTheGroundStopsTheCarry() {
        long id = burst();
        assertFalse(attacks.step(ben, id, new Vec3(3, 66, 0), true));
        assertTrue(trace.stream().anyMatch(l -> l.startsWith("CRASH carry_end player=Ben reason=ground")), trace.toString());
    }

    /** R11: a crash may begin from the ground; standing on it is not TOUCHING it, so he is carried. */
    @Test
    void r11_aCrashBegunOnTheGroundIsCarried() {
        long id = launchFloatAndFire();
        assertTrue(attacks.burst(ben, id, POINT, "block", FEET, true));
        assertTrue(attacks.step(ben, id, new Vec3(1.2, 69.4, 0), true), "still on the ground, and progressing");
        assertEquals(1.5, body.lastPush.length(), 1e-12);
    }

    /** Past its bound, ceil(distance / speed) + 10, the carry stops. */
    @Test
    void f4_theCarryStopsPastItsBound() {
        long id = burst();   // bound 19
        for (int s = 2; s <= 19; s++) {
            // progress each step, never reaching the point
            assertTrue(attacks.step(ben, id, new Vec3(s * 0.01, 70, 0), false), "step " + s);
        }
        assertFalse(attacks.step(ben, id, new Vec3(0.2, 70, 0), false));
        assertTrue(trace.contains("CRASH carry_end player=Ben reason=bound steps=20 feet=0.20 70.00 0.00"), trace.toString());
    }

    // ============================================================== F5, R9, R10: the blast, or none

    /**
     * F5, R9, R12, F6: the mark reports his landing: the blast goes off AT HIS LIVE FEET, never at the fireball's point;
     * Strength is restamped ("blast"); the window hears CRASH_LANDED (on the ground, two charges left). Forces red: the
     * blast at the fireball's point; no stamp at the blast.
     */
    @Test
    void f5_theBlastIsAtHisLiveFeetWhereHeCameToRest() {
        burst();
        Vec3 rest = new Vec3(4.0, 65.0, 0.5);
        body.hook.landed(rest, Touchdown.LANDED);
        assertEquals(List.of(rest), body.blasts, "at his feet, not at " + POINT);
        assertEquals(List.of("burst", "blast"), body.stamps);
        assertEquals("solar_divergence_crash", body.crash.id());
        assertEquals(new CastSpec.Pulses(1, 1, 8.0, 0, null, null), body.crash.cast());
        assertEquals(List.of(new EffectSpec.Damage(260.0, "fire")), body.crash.onHit());
        UltimateWindow w = windows.window(ben).orElseThrow();
        assertEquals(Phase.GROUND, w.phase());
        assertEquals(2, w.chargesLeft());
        assertTrue(attacks.attack(ben).isEmpty());
        assertTrue(trace.contains("CRASH end player=Ben stage=crashing reason=landed blast=true feet=4.00 65.00 0.50"), trace.toString());
    }

    /** R10: a fall water absorbs (or a cobweb, a ladder) is coming to rest: the blast goes off there. Forces red: no blast. */
    @Test
    void r10_aFallWaterAbsorbsBlastsWhereItStopped() {
        long id = burst();
        assertFalse(attacks.step(ben, id, new Vec3(11.5, 64.3, 0), false));   // carried to the point; falls
        Vec3 water = new Vec3(11.5, 60.2, 0);
        body.hook.landed(water, Touchdown.ABSORBED);
        assertEquals(List.of(water), body.blasts);
        assertEquals(Phase.GROUND, windows.window(ben).orElseThrow().phase());
        assertTrue(trace.contains("CRASH end player=Ben stage=falling reason=absorbed blast=true feet=11.50 60.20 0.00"), trace.toString());
    }

    /** R10: the mark's backstop: no blast, and the attack simply ends (BOUND: in the air, this launch spent). */
    @Test
    void r10_theBackstopEndsItWithNoBlast() {
        burst();
        body.hook.ended(Touchdown.BACKSTOP);
        assertTrue(body.blasts.isEmpty());
        assertEquals(List.of("burst"), body.stamps);
        UltimateWindow w = windows.window(ben).orElseThrow();
        assertEquals(Phase.AIRBORNE, w.phase());
        assertFalse(w.canFire(), "this launch is spent");
        assertTrue(trace.contains("CRASH end player=Ben stage=crashing reason=backstop blast=false"), trace.toString());
    }

    /**
     * R10: a teleport, a world change or becoming a passenger ends it at once with no blast, and a landing the mark reports
     * after it blasts nothing. Forces red: a blast after a teleport.
     */
    @Test
    void r10_aTeleportWorldChangeOrPassengerEndsItWithNoBlast() {
        for (WindowAttacks.Interrupt why : WindowAttacks.Interrupt.values()) {
            setUp();
            long id = burst();
            attacks.interrupt(ben, why);
            assertTrue(attacks.attack(ben).isEmpty(), why.toString());
            assertFalse(attacks.step(ben, id, FEET, false), "nothing steps after it");
            body.hook.landed(new Vec3(1, 64, 1), Touchdown.LANDED);
            assertTrue(body.blasts.isEmpty(), why + ": no blast after it");
            assertEquals(Phase.AIRBORNE, windows.window(ben).orElseThrow().phase(), why.toString());
            assertTrue(trace.contains("CRASH end player=Ben stage=crashing reason=" + why.token() + " blast=false"), trace.toString());
        }
    }

    /** CC'S CALL: an interruption while the fireball is still in flight ends the attack too; its burst then begins nothing. */
    @Test
    void anInterruptionBeforeTheBurstEndsTheAttack_andTheBurstBeginsNothing() {
        long id = launchFloatAndFire();
        attacks.interrupt(ben, WindowAttacks.Interrupt.TELEPORT);
        assertFalse(attacks.burst(ben, id, POINT, "block", FEET, false));
        assertEquals(List.of("fireball"), body.calls, "no stamp, no crash");
        assertTrue(trace.contains("CRASH end player=Ben stage=flying reason=teleport blast=false"), trace.toString());
    }

    /** A fireball that never reports a burst: at its lifetime plus the margin the attack ends BOUND, no crash. */
    @Test
    void aFireballThatNeverBurstsFizzles() {
        long id = launchFloatAndFire();
        assertEquals(20, attacks.fizzleTicks(ben));
        attacks.fizzle(ben, id);
        assertTrue(attacks.attack(ben).isEmpty());
        assertEquals(Phase.AIRBORNE, windows.window(ben).orElseThrow().phase());
        assertTrue(trace.contains("CRASH end player=Ben stage=flying reason=no_burst blast=false"), trace.toString());
    }

    /** A fizzle after the burst does nothing: the crash owns the attack. */
    @Test
    void aFizzleAfterTheBurstDoesNothing() {
        long id = burst();
        attacks.fizzle(ben, id);
        assertEquals(WindowAttacks.Stage.CRASHING, attacks.attack(ben).orElseThrow().stage());
    }

    // ============================================================== F6: the third attack's end closes the window

    /**
     * F6: three attacks, each landed: the third's end closes the window early (CHARGES_SPENT), and with it every modifier
     * (the launch's own too). Forces red: the window left open after the third attack's end.
     */
    @Test
    void f6_theThirdAttacksEndClosesTheWindowAndEveryModifier() {
        for (int n = 1; n <= 3; n++) {
            burst();
            body.hook.landed(new Vec3(n, 64, 0), Touchdown.LANDED);
            if (n < 3) assertTrue(windows.isOpen(ben), "open after attack " + n);
        }
        assertFalse(windows.isOpen(ben), "the third attack's end closes it");
        assertTrue(launchBody.on.isEmpty(), "every modifier off: " + launchBody.on);
        assertEquals(3, body.blasts.size());
        assertTrue(trace.stream().anyMatch(l -> l.startsWith("WINDOW end") && l.contains("charges_spent")), trace.toString());
    }

    /** The window's own end (his death) mid-crash drops the attack; the mark's later report does nothing. */
    @Test
    void theWindowsEndDropsTheAttack() {
        burst();
        windows.exit(ben, End.DEATH);
        assertTrue(attacks.attack(ben).isEmpty());
        assertTrue(trace.contains("ATTACK dropped player=Ben stage=crashing reason=death"), trace.toString());
        body.hook.ended(Touchdown.FORGOTTEN);
        body.hook.landed(FEET, Touchdown.LANDED);
        assertTrue(body.blasts.isEmpty());
    }

    /** A window with no attack (part 2's shape): the fire spends a charge and fires nothing. */
    @Test
    void aWindowWithNoAttackFiresNothing() {
        windows.exit(ben, End.QUIT);
        assertTrue(windows.open(ben, "Ben", new WindowContext("fixture", "fire", new CastSpec.Window(200, 3, "red", BENS))));
        long flight = launches.onJump(ben, 64.0, true);
        assertTrue(flight >= 0);
        assertTrue(windows.fire(ben));
        assertEquals(-1, attacks.fired(ben));
        assertTrue(body.calls.isEmpty());
    }
}
