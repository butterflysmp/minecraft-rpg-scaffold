package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.combat.stat.HealthArrival;
import org.junit.jupiter.api.Test;

import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WHAT HE ARRIVES WITH, IN MANA (the seat's M1 to M4, 2026-12-05; BEN, 2026-12-04: "A but when you respawn I want mana and
 * health to be full"). One pure function, {@link ManaArrival#resolve}: his saved mana (or FULL), capped at his REAL max,
 * then what the pool did in the window between the register and the restore, clamped to 0..max. It reuses
 * {@link HealthArrival#arrival}'s arithmetic unchanged; only the window's net is mana's own.
 */
class ManaArrivalTest {

    private static final OptionalDouble FULL = OptionalDouble.empty();

    private static OptionalDouble saved(double v) {
        return OptionalDouble.of(v);
    }

    /** M1: a JOIN arrives with what he logged out with. Registered at the base 100, full; nothing moved in the window. */
    @Test
    void m1_aJoinArrivesWithTheSavedValue() {
        assertEquals(60.0, ManaArrival.resolve(saved(60.0), 150.0, 100.0, 100.0));
        assertEquals(130.0, ManaArrival.resolve(saved(130.0), 150.0, 100.0, 100.0), "above the base 100, below his max");
        assertEquals(0.0, ManaArrival.resolve(saved(0.0), 150.0, 100.0, 100.0), "a saved 0 is a saved 0, never FULL");
    }

    /** M1: capped to his REAL max (his max fell while he was away), and never below 0 (a hand-edited negative). */
    @Test
    void m1_theCapAtHisMax_andNeverBelowZero() {
        assertEquals(120.0, ManaArrival.resolve(saved(150.0), 120.0, 100.0, 100.0));
        // THE CAP BEFORE THE CARRY: with a zero net the outer clamp hides a missing cap, so a spend in the window tells them apart.
        assertEquals(100.0, ManaArrival.resolve(saved(150.0), 120.0, 100.0, 80.0), "min(150, 120) - 20, never 150 - 20");
        assertEquals(0.0, ManaArrival.resolve(saved(-5.0), 150.0, 100.0, 100.0));
    }

    /** M2 and M3: no saved value (first login, an old file) and every respawn are FULL against his REAL max. */
    @Test
    void m2_m3_fullMeansHisRealMax_neverTheBase() {
        assertEquals(150.0, ManaArrival.resolve(FULL, 150.0, 100.0, 100.0), "a join with no key, Mana Bank worn");
        assertEquals(80.0, ManaArrival.resolve(FULL, 80.0, 100.0, 80.0), "a max BELOW the base (a negative accessory)");
        // A respawn: he died with 30 left, the register's ceiling was the base 100, and nothing moved in the window.
        assertEquals(175.0, ManaArrival.resolve(FULL, 175.0, 30.0, 30.0));
    }

    /** M4: nothing regenerates offline. The function has no clock: the arrival is the saved value, whatever time passed. */
    @Test
    void m4_noOfflineRegen_theFunctionTakesNoTime() throws Exception {
        for (java.lang.reflect.Method m : ManaArrival.class.getDeclaredMethods()) {
            if (!m.getName().equals("resolve")) continue;
            for (Class<?> t : m.getParameterTypes()) {
                assertTrue(t == OptionalDouble.class || t == double.class, "resolve takes no clock: " + m);
            }
            assertEquals(4, m.getParameterCount(), "target, max, registered, now: " + m);
        }
    }

    /** THE WINDOW'S NET (ruling b): what he did between the register and the restore is carried, as health's is. */
    @Test
    void theWindowsNetIsCarried() {
        assertEquals(40.0, ManaArrival.resolve(saved(60.0), 150.0, 100.0, 80.0), "a 20-mana cast in the window");
        assertEquals(130.0, ManaArrival.resolve(FULL, 150.0, 100.0, 80.0), "the same cast on a respawn: full less the cast");
        assertEquals(0.0, ManaArrival.resolve(saved(60.0), 150.0, 100.0, 0.0), "a pylon placed in the window: 60 - 100, at 0");
        assertEquals(150.0, ManaArrival.resolve(FULL, 150.0, 30.0, 35.0), "a respawn's regen in the window: full, capped");
    }

    /**
     * THE NET IS NOT A CEILING MOVE. A max that ROSE in the window pinned his amount (ManaTransition: headroom, not mana);
     * a max that FELL clamped it. Neither is a change he made, so neither is carried: the registered value is read
     * against the max NOW.
     */
    @Test
    void aCeilingMoveInTheWindowIsNotCarried() {
        assertEquals(0.0, ManaArrival.net(100.0, 100.0, 150.0), "max rose 100 -> 150, amount pinned at 100");
        assertEquals(0.0, ManaArrival.net(100.0, 80.0, 80.0), "max fell 100 -> 80, amount clamped to 80");
        assertEquals(60.0, ManaArrival.resolve(saved(60.0), 80.0, 100.0, 80.0), "the clamp did not take 20 off him");
        assertEquals(-20.0, ManaArrival.net(100.0, 60.0, 80.0), "the clamp to 80 FIRST, then a 20 cast: the cast alone is carried");
        // THE STATED BLIND SPOT (ManaArrival's class note): the cast FIRST (100 -> 60), then the max falls to 80 with no
        // clamp owed. 40 was spent; the difference reads 20. Pinned so a change to it is a decision, not a drift.
        assertEquals(-20.0, ManaArrival.net(100.0, 60.0, 80.0), "the cast first: carried short by the fall");
    }

    /** THE WHOLE GRID: never above max, never below 0, for every target, max and window in it. */
    @Test
    void theGrid_neverAboveMax_neverBelowZero() {
        double[] targets = {Double.NaN, -10, 0, 0.5, 60, 100, 149.99, 150, 400};
        double[] maxes = {0, 80, 100, 150, 400};
        double[] values = {0, 20, 80, 100, 150, 400};
        for (double t : targets) for (double m : maxes) for (double r : values) for (double n : values) {
            OptionalDouble target = Double.isNaN(t) ? FULL : saved(t);
            double got = ManaArrival.resolve(target, m, r, n);
            assertTrue(got >= 0.0 && got <= m, "t=" + t + " m=" + m + " r=" + r + " n=" + n + " -> " + got);
        }
    }

    @Test
    void theLine_namedFields_healthsTwin() {
        assertEquals("MANA ARRIVAL player=Ben cause=join target=60.000 max=150.000 net=0.000 result=60.000 tick=2793",
                ManaArrival.line("Ben", HealthArrival.Cause.JOIN, saved(60.0), 150.0, 0.0, 60.0, 2793));
        assertEquals("MANA ARRIVAL player=Ben cause=respawn target=full max=175.000 net=-20.000 result=155.000 tick=9",
                ManaArrival.line("Ben", HealthArrival.Cause.RESPAWN, FULL, 175.0, -20.0, 155.0, 9));
    }
}
