package io.github.butterflysmp.rpg.core.combat.stat;

import org.junit.jupiter.api.Test;

import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WHAT HE ARRIVES WITH (the seat's H2, 2026-12-03; BEN: "B, what you log out with"). One pure function:
 * {@code min(target, max)}, FULL meaning max, then the net change his health took between the register and the restore,
 * clamped to 0..max. A man who died in that window stays dead. Never above max; 100 is not special.
 */
class HealthArrivalTest {

    private static final OptionalDouble FULL = OptionalDouble.empty();

    private static OptionalDouble saved(double v) {
        return OptionalDouble.of(v);
    }

    @Test
    void aSavedValueBelowHisMaxIsWhatHeArrivesWith_theCaseBenReported() {
        assertEquals(150.0, HealthArrival.arrival(saved(150.0), 200.0, 0.0));
        assertEquals(37.5, HealthArrival.arrival(saved(37.5), 200.0, 0.0));
    }

    @Test
    void aSavedValueAboveHisMax_hisMaxFellWhileHeWasAway_isCappedAtTheMax() {
        assertEquals(180.0, HealthArrival.arrival(saved(250.0), 180.0, 0.0));
        // THE CAP COMES BEFORE THE CARRY. With no change in the window the outer clamp would hide a missing cap (measured:
        // the mutation that deletes it left the line above green), so a hit in the window is what tells them apart.
        assertEquals(150.0, HealthArrival.arrival(saved(250.0), 180.0, -30.0), "min(250, 180) - 30, never 250 - 30");
    }

    @Test
    void fullMeansHisMax_neverOneHundred() {
        assertEquals(237.5, HealthArrival.arrival(FULL, 237.5, 0.0));
        assertEquals(300.0, HealthArrival.arrival(FULL, 300.0, 0.0));
        assertEquals(60.0, HealthArrival.arrival(FULL, 60.0, 0.0));
        assertEquals(100.0, HealthArrival.arrival(saved(100.0), 300.0, 0.0), "a saved 100 is a saved 100, not full");
    }

    @Test
    void theNetChangeOfTheWindowIsCarriedOntoTheTarget() {
        assertEquals(120.0, HealthArrival.arrival(saved(150.0), 200.0, -30.0), "a hit in the window");
        assertEquals(170.0, HealthArrival.arrival(FULL, 200.0, -30.0), "the same hit on a respawn");
        assertEquals(155.0, HealthArrival.arrival(saved(150.0), 200.0, 5.0), "a heal in the window");
    }

    @Test
    void theCarryIsClampedToZeroAndToTheMax() {
        assertEquals(200.0, HealthArrival.arrival(saved(190.0), 200.0, 25.0), "never above max");
        assertEquals(0.0, HealthArrival.arrival(saved(20.0), 200.0, -50.0), "never below zero");
    }

    /** THE WHOLE GRID, never above max, never below 0, for every target and net in it (the error lands in one cell). */
    @Test
    void neverAboveMaxNeverBelowZero_overTheWholeGrid() {
        double[] maxes = {1.0, 60.0, 100.0, 137.5, 300.0};
        double[] targets = {0.5, 37.5, 99.9, 100.0, 100.1, 150.0, 1000.0};
        double[] nets = {-1000.0, -30.0, 0.0, 12.5, 1000.0};
        int cells = 0;
        for (double max : maxes) {
            for (double net : nets) {
                double full = HealthArrival.arrival(FULL, max, net);
                assertTrue(full >= 0.0 && full <= max, "FULL max=" + max + " net=" + net + " -> " + full);
                cells++;
                for (double t : targets) {
                    double r = HealthArrival.arrival(saved(t), max, net);
                    assertTrue(r >= 0.0 && r <= max, "t=" + t + " max=" + max + " net=" + net + " -> " + r);
                    assertEquals(Math.max(0.0, Math.min(max, Math.min(t, max) + net)), r, "t=" + t + " max=" + max);
                    cells++;
                }
            }
        }
        assertEquals(5 * 5 * 8, cells);
    }

    /** A hand-edited file is reachable: a target that is not a finite number reads as FULL, never as NaN health. */
    @Test
    void aTargetThatIsNotFiniteReadsAsFull() {
        assertEquals(200.0, HealthArrival.arrival(saved(Double.NaN), 200.0, 0.0));
        assertEquals(200.0, HealthArrival.arrival(saved(Double.POSITIVE_INFINITY), 200.0, 0.0));
    }

    // --- THE WINDOW: the net change he took between the register and the restore -------------------------------------

    private static final UUID HIM = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    private static HealthChange change(HealthChange.Kind kind, double newCurrent, double max, boolean zero) {
        return new HealthChange(HIM, true, kind, 0.0, null, false, newCurrent, max, zero);
    }

    @Test
    void theWindowSumsWhatDamageAndHealsDid_notWhatAMaxChangeClamped() {
        ArrivalWindow w = new ArrivalWindow(HealthArrival.Cause.JOIN, 100.0);
        assertEquals(0.0, w.net());
        w.observe(change(HealthChange.Kind.MAX_CHANGE, 100.0, 180.0, false));   // the first pass raises max: no change
        assertEquals(0.0, w.net());
        w.observe(change(HealthChange.Kind.DAMAGE, 70.0, 180.0, false));
        assertEquals(-30.0, w.net());
        w.observe(change(HealthChange.Kind.HEAL, 80.0, 180.0, false));
        assertEquals(-20.0, w.net());
        w.observe(change(HealthChange.Kind.MAX_CHANGE, 60.0, 60.0, false));     // a max that fell clamps him: not a hit
        assertEquals(-20.0, w.net());
        w.observe(change(HealthChange.Kind.DAMAGE, 50.0, 60.0, false));        // measured from the clamped 60
        assertEquals(-30.0, w.net());
        assertFalse(w.died());
        assertEquals(HealthArrival.Cause.JOIN, w.cause());
    }

    /** A HEAL that asked for more than it gave is carried at what it GAVE: the window reads newCurrent, never amount. */
    @Test
    void aCappedHealIsCarriedAtWhatItGave() {
        ArrivalWindow w = new ArrivalWindow(HealthArrival.Cause.RESPAWN, 100.0);
        w.observe(new HealthChange(HIM, true, HealthChange.Kind.HEAL, 40.0, HIM, true, 100.0, 100.0, false));
        assertEquals(0.0, w.net());
    }

    @Test
    void aManWhoDiedInTheWindowStaysDead() {
        ArrivalWindow w = new ArrivalWindow(HealthArrival.Cause.JOIN, 100.0);
        w.observe(change(HealthChange.Kind.DAMAGE, 0.0, 100.0, true));
        assertTrue(w.died());
        assertEquals(0.0, HealthArrival.resolve(saved(150.0), 200.0, w), "dead, whatever the target");
        assertEquals(0.0, HealthArrival.resolve(FULL, 200.0, w));
        w.observe(change(HealthChange.Kind.HEAL, 5.0, 100.0, false));          // a late heal does not revive him
        assertEquals(0.0, HealthArrival.resolve(saved(150.0), 200.0, w));
    }

    @Test
    void resolveIsTheArrivalOfTheWindowsNet() {
        ArrivalWindow w = new ArrivalWindow(HealthArrival.Cause.JOIN, 100.0);
        w.observe(change(HealthChange.Kind.DAMAGE, 88.0, 100.0, false));
        assertEquals(138.0, HealthArrival.resolve(saved(150.0), 200.0, w));
        assertEquals(188.0, HealthArrival.resolve(FULL, 200.0, w));
    }

    // --- THE LINE, by named fields -----------------------------------------------------------------------------------

    @Test
    void theRestoreLineCarriesEveryNamedField() {
        assertEquals("HEALTH ARRIVAL player=Ben cause=join target=150.000 max=200.000 net=0.000 result=150.000 tick=812",
                HealthArrival.line("Ben", HealthArrival.Cause.JOIN, saved(150.0), 200.0, 0.0, 150.0, 812L));
        assertEquals("HEALTH ARRIVAL player=Ben cause=respawn target=full max=237.500 net=-12.250 result=225.250 tick=9",
                HealthArrival.line("Ben", HealthArrival.Cause.RESPAWN, FULL, 237.5, -12.25, 225.25, 9L));
    }

    @Test
    void theRenderLineCarriesEveryNamedField() {
        assertEquals("HEALTH ARRIVAL RENDER player=Ben current=150.000 max=200.000 vanillaHealth=15.000 vanillaMax=20.000 tick=812",
                HealthArrival.renderLine("Ben", 150.0, 200.0, 15.0, 20.0, 812L));
    }
}
