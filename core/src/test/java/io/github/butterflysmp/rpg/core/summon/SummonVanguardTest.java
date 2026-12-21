package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import io.github.butterflysmp.rpg.core.summon.SummonVanguard.Body;
import io.github.butterflysmp.rpg.core.summon.SummonVanguard.Move;
import io.github.butterflysmp.rpg.core.summon.SummonVanguard.Stance;
import io.github.butterflysmp.rpg.core.summon.SummonVanguard.Target;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE VANGUARD AS TABLES (the Mini Golem Seeds brief's G2 to G6, the seat, 2026-12-01). He stands at the origin. Numbers:
 * Ben's (guard 8, melee 12, bolt every 60, fraction 0.5) and the seat's placeholders (leave 14, screen 6, threat 20, bolt
 * range 20, speed 1.2, cadence 20, give-up 32, teleport 24, window 100), the knock-up vanilla's 0.4.
 *
 * <p><b>THE GOAL RUNS ON ALTERNATE TICKS</b> (READ, GATE-blaze-lantern's notes), so the clock rows step every SECOND tick
 * and assert the ticks the rules land on; nothing here counts calls.
 */
class SummonVanguardTest {

    static SummonDefinition.Vanguard vanguard() {
        return new SummonDefinition.Vanguard(8, 12, 14, 6, 20, 20, 1.2, 60, 0.5, 20, 32, 24, 100, 0.4,
                "mini_golem_bolt_trail", "mini_golem_shot");
    }

    static final SummonDefinition.Vanguard V = vanguard();
    static final SummonDefinition DEF = new SummonDefinition("g", "iron_golem", "n", 320, 50, OptionalDouble.of(0.5), V);
    static final Vec3 HIM = Vec3.ZERO;
    static final UUID A = new UUID(7, 1), B = new UUID(7, 2);

    private static Optional<Target> at(UUID id, double x, boolean directed) {
        return Optional.of(new Target(id, new Vec3(x, 0, 0), directed));
    }

    // ------------------------------------------------------------------------------------------------ the stance (G4)

    @Test
    void theStance_byTheRadiiFromHim() {
        assertEquals(Stance.IDLE, SummonVanguard.stance(V, HIM, Optional.empty(), Stance.IDLE, Optional.empty()));
        assertEquals(Stance.CHARGE, SummonVanguard.stance(V, HIM, at(A, 25, true), Stance.IDLE, Optional.empty()),
                "his order: a charge at ANY distance (BEN: 7. Yes)");
        assertEquals(Stance.CHARGE, SummonVanguard.stance(V, HIM, at(A, 12.0, false), Stance.IDLE, Optional.empty()),
                "within 12 of him: 12.0 charges");
        assertEquals(Stance.SCREEN, SummonVanguard.stance(V, HIM, at(A, 12.001, false), Stance.IDLE, Optional.empty()),
                "beyond 12 of him: it screens");
        assertEquals(Stance.SCREEN, SummonVanguard.stance(V, HIM, at(A, 13, false), Stance.SCREEN, Optional.of(A)),
                "between 12 and 14, not yet charging: it screens");
    }

    @Test
    void aChargeHeDidNotOrder_endsBeyondTheLeaveRadius_andOnlyForTheSameMob() {
        assertEquals(Stance.CHARGE, SummonVanguard.stance(V, HIM, at(A, 13, false), Stance.CHARGE, Optional.of(A)));
        assertEquals(Stance.CHARGE, SummonVanguard.stance(V, HIM, at(A, 14.0, false), Stance.CHARGE, Optional.of(A)),
                "14.0 keeps the charge");
        assertEquals(Stance.SCREEN, SummonVanguard.stance(V, HIM, at(A, 14.001, false), Stance.CHARGE, Optional.of(A)),
                "beyond 14 of him: back to SCREEN");
        assertEquals(Stance.SCREEN, SummonVanguard.stance(V, HIM, at(B, 13, false), Stance.CHARGE, Optional.of(A)),
                "CC'S CALL: the leave radius holds a charge on THE SAME mob; a new mob at 13 is screened");
        assertEquals(Stance.CHARGE, SummonVanguard.stance(V, HIM, at(A, 30, true), Stance.CHARGE, Optional.of(A)),
                "a directed charge never ends by distance");
    }

    // ------------------------------------------------------------------------------------------------ the body (G4)

    @Test
    void theScreenPoint_onTheLineTowardTheThreat_atMinOfSixAndHalfHisDistance() {
        assertEquals(new Vec3(6, 0, 0), SummonVanguard.screenPoint(V, HIM, new Vec3(20, 0, 0)), "min(6, 10) = 6");
        assertEquals(new Vec3(4, 0, 0), SummonVanguard.screenPoint(V, HIM, new Vec3(8, 0, 0)), "min(6, 4) = 4");
        assertEquals(new Vec3(3, 0, 4), SummonVanguard.screenPoint(V, HIM, new Vec3(6, 3, 8)),
                "CC'S CALL: level, at his feet; the flat distance 10, so 5 along (0.6, 0.8)");
        assertEquals(HIM, SummonVanguard.screenPoint(V, HIM, new Vec3(0, 5, 0)), "a threat straight above him: his feet");
        Vec3 off = new Vec3(10, 64, -3);
        assertEquals(new Vec3(16, 64, -3), SummonVanguard.screenPoint(V, off, new Vec3(40, 70, -3)), "measured from HIM");
        // Never beyond the guard radius of him, over a grid of threats (screen 6 <= guard 8 is the definition's rule).
        for (int x = -40; x <= 40; x += 3) {
            for (int z = -40; z <= 40; z += 7) {
                Vec3 p = SummonVanguard.screenPoint(V, HIM, new Vec3(x, 0, z));
                assertTrue(Math.sqrt(p.distanceSquared(HIM)) <= V.guardRadius() + 1e-9, x + "," + z);
            }
        }
    }

    @Test
    void theBody_idleWalksBackBeyondEight_screenWalksToItsPoint_chargePathsToTheMob() {
        assertEquals(new Body(Move.RETURN, Optional.empty()),
                SummonVanguard.body(V, HIM, new Vec3(8.001, 0, 0), Optional.empty(), Stance.IDLE));
        assertEquals(new Body(Move.STAND, Optional.empty()),
                SummonVanguard.body(V, HIM, new Vec3(8.0, 0, 0), Optional.empty(), Stance.IDLE), "8.0 stands");
        assertEquals(new Body(Move.WALK, Optional.of(new Vec3(6, 0, 0))),
                SummonVanguard.body(V, HIM, new Vec3(0, 0, 2), at(A, 20, false), Stance.SCREEN));
        assertEquals(new Body(Move.STAND, Optional.of(new Vec3(6, 0, 0))),
                SummonVanguard.body(V, HIM, new Vec3(6.5, 0, 0.5), at(A, 20, false), Stance.SCREEN),
                "within ARRIVE (1.0) of its point it stands");
        assertEquals(new Body(Move.PATH, Optional.empty()),
                SummonVanguard.body(V, HIM, new Vec3(3, 0, 0), at(A, 10, false), Stance.CHARGE));
    }

    // ------------------------------------------------------------------------------------------------ the bolt (G5)

    @Test
    void theBolt_onlyScreening_inRange_inSight_sixtyApart_onAlternateTicks() {
        long now = 1001;   // the goal's parity: odd ticks
        List<Long> fired = new ArrayList<>();
        long last = SummonVanguard.NEVER;
        for (long t = now; t <= now + 200; t += 2) {
            if (SummonVanguard.bolt(V, Stance.SCREEN, 15, true, last, t)) {
                fired.add(t);
                last = t;
            }
        }
        assertEquals(List.of(1001L, 1061L, 1121L, 1181L), fired, "the first as soon as it may, then 60 apart");
        assertFalse(SummonVanguard.bolt(V, Stance.SCREEN, 15, true, 1001, 1059), "59 after: not yet");
        assertTrue(SummonVanguard.bolt(V, Stance.SCREEN, 20.0, true, SummonVanguard.NEVER, 0), "20.0 from it: in range");
        assertFalse(SummonVanguard.bolt(V, Stance.SCREEN, 20.001, true, SummonVanguard.NEVER, 0), "beyond 20");
        assertFalse(SummonVanguard.bolt(V, Stance.SCREEN, 15, false, SummonVanguard.NEVER, 0), "out of sight: held, no bolt");
        assertFalse(SummonVanguard.bolt(V, Stance.CHARGE, 15, true, SummonVanguard.NEVER, 0), "no bolts while charging");
        assertFalse(SummonVanguard.bolt(V, Stance.IDLE, 15, true, SummonVanguard.NEVER, 0));
    }

    @Test
    void theBoltFlies_seventeenTicks_andDealsHalfTheHit() {
        assertEquals(17, V.boltLifetimeTicks(), "20 / 1.2 = 16.67: the fewest whole ticks that cover 20");
        assertEquals(20, SummonDefinition.flightTicks(24, 1.2), "control: the sentry's 24 at 1.2 is exactly 20");
        // G6, executed at the gate's score 120: melee 50 x 120/100 = 60; a bolt 60 x 0.5 = 30.
        SummonStore.Summon s = SummonStore.Summon.cast(new UUID(1, 1), "w", new UUID(1, 2), DEF, 120, "kinetic");
        assertEquals(60.0, s.damage(), 0.0);
        assertEquals(30.0, SummonVanguard.boltAmount(V, s), 0.0);
        assertEquals(25.0, SummonVanguard.boltAuthored(V, DEF), 0.0);
        assertEquals(384.0, s.health(), 0.0, "320 x 120 / 100");
    }

    // ------------------------------------------------------------------------------------------------ the melee (G6)

    @Test
    void theMelee_onlyCharging_inReach_twentyApart() {
        List<Long> hit = new ArrayList<>();
        long last = SummonVanguard.NEVER;
        for (long t = 500; t <= 560; t += 2) {
            if (SummonVanguard.melee(V, Stance.CHARGE, 1.5, last, t)) {
                hit.add(t);
                last = t;
            }
        }
        assertEquals(List.of(500L, 520L, 540L, 560L), hit);
        assertTrue(SummonVanguard.melee(V, Stance.CHARGE, SummonVanguard.REACH, SummonVanguard.NEVER, 0), "2.0: in reach");
        assertFalse(SummonVanguard.melee(V, Stance.CHARGE, 2.001, SummonVanguard.NEVER, 0));
        assertFalse(SummonVanguard.melee(V, Stance.SCREEN, 1.0, SummonVanguard.NEVER, 0), "a screen never strikes");
    }

    // ------------------------------------------------------------------------------------------------ whom (G3)

    @Test
    void whomItFights_isTheGuardsDecision_onItsOwnNumbers() {
        SummonDefinition view = SummonVanguard.guardView(DEF);
        assertEquals(20.0, view.triggerRadius(), 0.0, "the threat radius is the guard's trigger radius");
        assertEquals(32.0, view.giveUpRange(), 0.0);
        assertEquals(24.0, view.teleportBack(), 0.0);
        assertEquals(100, view.damagedWindowTicks());
        assertEquals(8.0, view.guardRadius(), 0.0);
        Function<List<SummonGuard.Candidate>, Optional<UUID>> pick = cs -> SummonGuard.decide(view, HIM, new Vec3(1, 0, 0),
                Optional.empty(), Optional.empty(), cs, 1000).target();
        assertEquals(Optional.of(A), pick.apply(List.of(targeting(A, 20.0))), "targets him within 20: taken");
        assertEquals(Optional.empty(), pick.apply(List.of(targeting(A, 20.001))), "beyond 20: not");
        assertEquals(Optional.empty(), pick.apply(List.of(mob(A, 5, OptionalLong.empty(), false))),
                "BEN 6. A: a hostile that neither hurt him nor targets him is NOT a target");
        assertEquals(Optional.of(B), pick.apply(List.of(targeting(A, 6), mob(B, 15, OptionalLong.of(950), false))),
                "a mob that damaged him in the window outranks one targeting him");
        assertEquals(Optional.of(A), pick.apply(List.of(targeting(A, 6), targeting(B, 9))), "ties to the nearest TO HIM");
        // Beyond teleport-back of him with nothing held: the guard's G4 teleport.
        assertTrue(SummonGuard.decide(view, HIM, new Vec3(24.001, 0, 0), Optional.empty(), Optional.empty(), List.of(), 1000)
                .teleport());
        assertFalse(SummonGuard.decide(view, HIM, new Vec3(24.0, 0, 0), Optional.empty(), Optional.empty(), List.of(), 1000)
                .teleport());
        assertEquals(DEF.scale(), view.scale());
        assertThrows(IllegalStateException.class, DEF::guardRadius, "the vanguard itself is no guard: only its view is");
    }

    private static SummonGuard.Candidate mob(UUID id, double x, OptionalLong damagedAt, boolean targetsHim) {
        return new SummonGuard.Candidate(id, Side.MOB, new Vec3(x, 0, 0), true, damagedAt, targetsHim);
    }

    private static SummonGuard.Candidate targeting(UUID id, double x) {
        return mob(id, x, OptionalLong.empty(), true);
    }

    // ------------------------------------------------------------------------------------------------ the definition

    @Test
    void theDefinition_refusesWhatCouldNotWork() {
        Function<SummonDefinition.Vanguard, SummonDefinition> make =
                v -> new SummonDefinition("g", "iron_golem", "n", 320, 50, OptionalDouble.of(0.5), v);
        make.apply(V);   // control: the shipped numbers stand
        assertThrows(IllegalArgumentException.class, () -> make.apply(new SummonDefinition.Vanguard(8, 12, 11.9, 6, 20, 20,
                1.2, 60, 0.5, 20, 32, 24, 100, 0.4, "t", "s")), "leave below melee");
        assertThrows(IllegalArgumentException.class, () -> make.apply(new SummonDefinition.Vanguard(8, 12, 14, 8.5, 20, 20,
                1.2, 60, 0.5, 20, 32, 24, 100, 0.4, "t", "s")), "screen beyond guard");
        assertThrows(IllegalArgumentException.class, () -> make.apply(new SummonDefinition.Vanguard(8, 12, 14, 6, 20, 20,
                1.2, 60, 0.5, 20, 19, 24, 100, 0.4, "t", "s")), "give-up below the threat radius (the guard's rule)");
        assertThrows(IllegalArgumentException.class, () -> make.apply(new SummonDefinition.Vanguard(8, 12, 14, 6, 20, 20,
                1.2, 60, 0.5, 20, 32, 8, 100, 0.4, "t", "s")), "teleport-back not beyond guard (the guard's rule)");
        assertThrows(IllegalArgumentException.class, () -> make.apply(new SummonDefinition.Vanguard(8, 12, 14, 6, 20, 20,
                1.2, 60, 0.5, 20, 32, 24, 100, 0, "t", "s")), "no knock-up");
        assertThrows(IllegalArgumentException.class, () -> make.apply(new SummonDefinition.Vanguard(8, 12, 14, 6, 20, 20,
                1.2, 0, 0.5, 20, 32, 24, 100, 0.4, "t", "s")), "bolt every 0");
        assertThrows(IllegalArgumentException.class, () -> make.apply(new SummonDefinition.Vanguard(8, 12, 14, 6, 20, 20,
                1.2, 60, 0.5, 20, 32, 24, 100, 0.4, " ", "s")), "no trail");
        assertThrows(IllegalStateException.class, DEF::sentry, "a vanguard has no sentry numbers");
        assertEquals("summon 'g' is a vanguard, not a sentry: it has no sentry numbers",
                assertThrows(IllegalStateException.class, DEF::sentry).getMessage());
    }

    // ------------------------------------------------------------------------------------------------ the trace (G4-G6)

    @Test
    void theTraceLines_byNamedFields() {
        SummonStore.Summon s = SummonStore.Summon.cast(new UUID(1, 1), "w", new UUID(1, 2), DEF, 120, "kinetic");
        Vec3 at = new Vec3(1, 2, 3);
        TraceLines.assertLineThenNoItem("SUMMON stance owner=00000000-0000-0001-0000-000000000001 weapon=w body=00000000-0000-0001-0000-000000000002"
                        + " at=1.00 2.00 3.00 stance=charge from=screen target=" + A + " directed=false dist_him=11.500 tick=77",
                SummonTrace.stance(s, at, Stance.SCREEN, Stance.CHARGE, Optional.of(A), false, OptionalDouble.of(11.5), 77));
        TraceLines.assertLineThenNoItem("SUMMON stance owner=00000000-0000-0001-0000-000000000001 weapon=w body=00000000-0000-0001-0000-000000000002"
                        + " at=1.00 2.00 3.00 stance=idle from=charge target=none directed=false dist_him=- tick=78",
                SummonTrace.stance(s, at, Stance.CHARGE, Stance.IDLE, Optional.empty(), false, OptionalDouble.empty(), 78));
        TraceLines.assertLineThenNoItem("SUMMON bolt owner=00000000-0000-0001-0000-000000000001 weapon=w body=00000000-0000-0001-0000-000000000002"
                        + " at=1.00 2.00 3.00 victim=" + A + " aim=4.00 5.00 6.00 dist=15.000 tick=79",
                SummonTrace.bolt(s, at, A, new Vec3(4, 5, 6), 15, 79));
        TraceLines.assertLineThenNoItem("SUMMON knockup owner=00000000-0000-0001-0000-000000000001 weapon=w body=00000000-0000-0001-0000-000000000002"
                        + " at=1.00 2.00 3.00 victim=" + A + " strength=0.400 tick=80",
                SummonTrace.knockUp(s, at, A, 0.4, 80));
        assertTrue(SummonTrace.hit(s, at, A, 25.0, 30.0, "kinetic", 81).contains(" authored=25.000 score=120 sent=30.000 "),
                "the bolt's hit: the fraction before the score, what was sent");
    }
}
