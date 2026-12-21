package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import io.github.butterflysmp.rpg.core.summon.SummonWatcher.Candidate;
import io.github.butterflysmp.rpg.core.summon.SummonWatcher.Why;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WATCHER AS TABLES (the seat's brief R2 and its rulings on R2's STOP, 2026-12-18). He stands at (10, 64, 20) so no
 * row passes on a coincidence of the origin. The numbers are the shipped file's (each a SEAT PLACEHOLDER): orbit 1.5,
 * height 2.6, a turn every 120, speed 0.6, snap-back 8, range 24, a beam every 60, window 100, push 0.8 level and 0.4 up.
 */
class SummonWatcherTest {

    static SummonDefinition.Watcher watcher() {
        return new SummonDefinition.Watcher(1.5, 2.6, 120, 0.6, 8, 24, 60, 100, 0.8, 0.4, "voidren_eye_beam",
                "voidren_eye_beam_sound");
    }

    static final SummonDefinition.Watcher W = watcher();
    static final Vec3 HIM = new Vec3(10, 64, 20);
    static final UUID A = new UUID(9, 1), B = new UUID(9, 2), C = new UUID(9, 3);
    static final long NOW = 1000;

    /** A hostile mob at (dx, 0, dz) from him, alive, not passive, in sight, with the given attacking facts. */
    static Candidate mob(UUID id, double dx, double dz, boolean targets, OptionalLong damagedAt) {
        return new Candidate(id, Side.MOB, HIM.add(new Vec3(dx, 0, dz)), true, false, true, targets, damagedAt);
    }

    static Candidate targeting(UUID id, double dx) {
        return mob(id, dx, 0, true, OptionalLong.empty());
    }

    // ------------------------------------------------------------------------------------------------ whom it beams

    @Test
    void aMobTargetingHim_isPicked_whyTargeting() {
        var p = SummonWatcher.pick(W, HIM, List.of(targeting(A, 5)), NOW).orElseThrow();
        assertEquals(A, p.id());
        assertEquals(Why.TARGETING, p.why());
        assertEquals(5.0, p.distHim(), 1e-12);
    }

    @Test
    void aMobThatDamagedHim_insideTheWindow_isPicked_outsideIsNot() {
        assertEquals(Why.DAMAGED, SummonWatcher.pick(W, HIM, List.of(mob(A, 5, 0, false, OptionalLong.of(NOW - 100))), NOW)
                .orElseThrow().why(), "100 ticks ago is inside a window of 100 (the guard's own <=)");
        assertTrue(SummonWatcher.pick(W, HIM, List.of(mob(A, 5, 0, false, OptionalLong.of(NOW - 101))), NOW).isEmpty(),
                "101 ticks ago is outside");
    }

    @Test
    void aHostileMobMindingItsOwnBusiness_isNeverPicked() {
        assertTrue(SummonWatcher.pick(W, HIM, List.of(mob(A, 3, 0, false, OptionalLong.empty())), NOW).isEmpty(),
                "Ben: \"Only mobs attacking me\": a hostile mob that has not turned on him or his party is left alone");
    }

    @Test
    void aPassiveMob_aPlayer_aSummon_areNeverPicked() {
        Candidate passive = new Candidate(A, Side.MOB, HIM.add(new Vec3(3, 0, 0)), true, true, true, true, OptionalLong.empty());
        Candidate player = new Candidate(B, Side.PLAYER, HIM.add(new Vec3(3, 0, 0)), true, false, true, true, OptionalLong.empty());
        Candidate summon = new Candidate(C, Side.SUMMON, HIM.add(new Vec3(3, 0, 0)), true, false, true, true, OptionalLong.empty());
        assertTrue(SummonWatcher.pick(W, HIM, List.of(passive, player, summon), NOW).isEmpty());
    }

    @Test
    void outOfRange_noSight_dead_areNeverPicked() {
        assertTrue(SummonWatcher.pick(W, HIM, List.of(targeting(A, 24.001)), NOW).isEmpty(), "beyond 24 of him");
        assertEquals(A, SummonWatcher.pick(W, HIM, List.of(targeting(A, 24.0)), NOW).orElseThrow().id(), "24.0 is in range");
        Candidate unseen = new Candidate(A, Side.MOB, HIM.add(new Vec3(3, 0, 0)), true, false, false, true, OptionalLong.empty());
        assertTrue(SummonWatcher.pick(W, HIM, List.of(unseen), NOW).isEmpty(), "the eye does not see it");
        Candidate dead = new Candidate(A, Side.MOB, HIM.add(new Vec3(3, 0, 0)), false, false, true, true, OptionalLong.empty());
        assertTrue(SummonWatcher.pick(W, HIM, List.of(dead), NOW).isEmpty());
    }

    /**
     * Of two eligible, the one closer to HIM. The fixture is built so the answer differs from the eye's: B is 6 from him
     * and A 7, but A lies right under the eye's orbit and B on the far side, so a pick measured from the eye picks A.
     */
    @Test
    void ofTwoEligible_theOneCloserToHim_notToTheEye() {
        Vec3 eye = SummonWatcher.orbitPoint(W, HIM, 0);   // (11.5, 66.6, 20): east of him
        Candidate a = targeting(A, 7);                  // east, 7 from him, 5.5 level from the eye
        Candidate b = targeting(B, -6);                 // west, 6 from him, 7.5 level from the eye
        assertTrue(a.position().distanceSquared(eye) < b.position().distanceSquared(eye), "the fixture: A is nearer the eye");
        assertEquals(B, SummonWatcher.pick(W, HIM, List.of(a, b), NOW).orElseThrow().id());
        assertEquals(B, SummonWatcher.pick(W, HIM, List.of(b, a), NOW).orElseThrow().id(), "the order read does not decide");
    }

    // ------------------------------------------------------------------------------------------------ when it fires

    @Test
    void theCadence_oneBeamPer60_noneWithoutAPick_theFirstAtOnce() {
        assertTrue(SummonWatcher.fires(W, SummonWatcher.NEVER, true, 0), "its first beam fires on the first tick with a pick");
        assertFalse(SummonWatcher.fires(W, SummonWatcher.NEVER, false, 0), "no pick, no beam");
        assertFalse(SummonWatcher.fires(W, 100, true, 158));
        assertTrue(SummonWatcher.fires(W, 100, true, 160), "60 ticks after the last beam");
        assertFalse(SummonWatcher.fires(W, 100, false, 160), "no pick at 160: no beam");
        // A goal on alternate ticks with a target throughout fires every 60 (60 is even).
        long last = SummonWatcher.NEVER;
        List<Long> shots = new java.util.ArrayList<>();
        for (long t = 1000; t <= 1240; t += 2) {
            if (SummonWatcher.fires(W, last, true, t)) {
                shots.add(t);
                last = t;
            }
        }
        assertEquals(List.of(1000L, 1060L, 1120L, 1180L, 1240L), shots);
    }

    // ------------------------------------------------------------------------------------------------ the push

    /**
     * The goal hands the push to the existing knockback as direction = the vector, strength = its length; executed through
     * {@code KnockbackPush.added} (the shipped sum) on a body at rest, the velocity added is the vector.
     */
    @Test
    void thePush_throughTheShippedKnockbackSum_addsTheVector() {
        Vec3 push = SummonWatcher.push(W, HIM, HIM.add(new Vec3(3, 0, 4)), false).orElseThrow();
        Vec3 added = io.github.butterflysmp.rpg.core.combat.KnockbackPush.added(Vec3.ZERO, push, push.length());
        assertEquals(push.x(), added.x(), 1e-12);
        assertEquals(push.y(), added.y(), 1e-12);
        assertEquals(push.z(), added.z(), 1e-12);
        assertEquals(0.48, added.x(), 1e-12);
        assertEquals(0.4, added.y(), 1e-12);
        assertEquals(0.64, added.z(), 1e-12);
    }

    @Test
    void thePush_awayFromHim_withLift() {
        // The mob is north of him (-z). The function is given HIM and never the eye; that the goal hands it his feet is
        // pinned by SummonWatcherWiringTest.
        Vec3 victim = HIM.add(new Vec3(0, 0, -4));
        Vec3 push = SummonWatcher.push(W, HIM, victim, false).orElseThrow();
        assertEquals(0.0, push.x(), 1e-12);
        assertEquals(0.4, push.y(), 1e-12);
        assertEquals(-0.8, push.z(), 1e-12, "away from HIM: north");
        Vec3 diagonal = SummonWatcher.push(W, HIM, HIM.add(new Vec3(3, 5, 4)), false).orElseThrow();
        assertEquals(0.48, diagonal.x(), 1e-12, "3/5 of 0.8, level: his height and the mob's do not tilt it");
        assertEquals(0.64, diagonal.z(), 1e-12);
        assertEquals(0.4, diagonal.y(), 1e-12);
    }

    @Test
    void anImmovableMob_isNeverPushed_andOneOverHisFeetGetsTheLiftAlone() {
        assertTrue(SummonWatcher.push(W, HIM, HIM.add(new Vec3(3, 0, 0)), true).isEmpty());
        assertEquals(new Vec3(0, 0.4, 0), SummonWatcher.push(W, HIM, HIM.add(new Vec3(0, 3, 0)), false).orElseThrow());
    }

    /**
     * The push's numbers, chosen with the executed kernel (the brief's A.7: "a throw of about 4 blocks on flat ground for
     * an unresisting zombie-sized mob"): 0.8 level and 0.4 up throw 4.1326 blocks in vanilla's step as READ. An ESTIMATE of
     * the game (no walking input, no blocks): only a server shows the real throw.
     */
    @Test
    void theThrow_executed_about4Blocks() {
        assertEquals(4.1326, SummonWatcher.throwBlocks(W.pushHorizontal(), W.pushLift()), 5e-5);
        assertEquals(3.6160, SummonWatcher.throwBlocks(0.7, 0.4), 5e-5, "a control: less push, less throw");
    }

    // ------------------------------------------------------------------------------------------------ where it sits

    @Test
    void theOrbitPoint_atFiveTicks_andTheTickNotHisLook() {
        double[][] expected = {
                {0, 11.5, 20.0}, {30, 10.0, 21.5}, {60, 8.5, 20.0}, {90, 10.0, 18.5}, {120, 11.5, 20.0}};
        for (double[] row : expected) {
            Vec3 p = SummonWatcher.orbitPoint(W, HIM, (long) row[0]);
            assertEquals(row[1], p.x(), 1e-9, "x at tick " + (long) row[0]);
            assertEquals(66.6, p.y(), 1e-9, "2.6 above his FEET at tick " + (long) row[0]);
            assertEquals(row[2], p.z(), 1e-9, "z at tick " + (long) row[0]);
        }
        Vec3 t15 = SummonWatcher.orbitPoint(W, HIM, 15);
        assertEquals(1.5, Math.hypot(t15.x() - HIM.x(), t15.z() - HIM.z()), 1e-12, "on the circle between the quarters");
        assertEquals(SummonWatcher.orbitPoint(W, HIM, 7), SummonWatcher.orbitPoint(W, HIM, 127), "one turn later, the same");
        assertEquals(SummonWatcher.orbitPoint(W, HIM, 113), SummonWatcher.orbitPoint(W, HIM, -7), "a negative tick wraps");
    }

    @Test
    void theOrbitVelocity_easedAndCapped_andTheSnapBack() {
        Vec3 at = SummonWatcher.orbitPoint(W, HIM, 0).add(new Vec3(0, -0.2, 0));
        assertEquals(new Vec3(0, 0.1, 0).y(), SummonWatcher.orbitVelocity(W, HIM, at, 0).y(), 1e-12, "half the gap");
        Vec3 far = SummonWatcher.orbitPoint(W, HIM, 0).add(new Vec3(0, -5, 0));
        assertEquals(0.6, SummonWatcher.orbitVelocity(W, HIM, far, 0).length(), 1e-12, "capped at orbit_speed");
        assertEquals(Vec3.ZERO, SummonWatcher.orbitVelocity(W, HIM, SummonWatcher.orbitPoint(W, HIM, 0), 0));
        assertFalse(SummonWatcher.teleport(W, HIM, HIM.add(new Vec3(8, 0, 0))), "at exactly 8 it stays");
        assertTrue(SummonWatcher.teleport(W, HIM, HIM.add(new Vec3(8.001, 0, 0))));
    }

    // ------------------------------------------------------------------------------------------------ the definition

    @Test
    void theWatchersRefusals_byName() {
        assertThrows(IllegalArgumentException.class, () -> def(new SummonDefinition.Watcher(1.5, 2.6, 120, 0.6, 2, 24, 60,
                100, 0.8, 0.4, "b", "s")), "an orbit point beyond the snap-back");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> def(new SummonDefinition.Watcher(1.5, 2.6, 0, 0.6, 8,
                24, 60, 100, 0.8, 0.4, "b", "s"))).getMessage().contains("orbit_period_ticks"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> def(new SummonDefinition.Watcher(1.5, 2.6, 120, 0.6, 8,
                24, 60, 100, 0.8, -0.1, "b", "s"))).getMessage().contains("push_lift"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> def(new SummonDefinition.Watcher(1.5, 2.6, 120, 0.6, 8,
                24, 60, 100, 0.8, 0.4, " ", "s"))).getMessage().contains("beam_visual"));
    }

    @Test
    void aWatcher_hasNoRide_andIsNotSilentUnlessSaid() {
        SummonDefinition d = def(W);
        assertTrue(d.ride().isEmpty(), "not ridable: a watcher has no ride block at all");
        assertFalse(d.silent(), "the seven-argument constructor is every summon before R2: not silent");
        assertTrue(new SummonDefinition("e", "guardian", "n", 160, 44, OptionalDouble.of(0.147), W, true).silent());
        assertEquals(W, d.watcher());
        assertTrue(assertThrows(IllegalStateException.class, d::sentry).getMessage().contains("is a watcher"));
    }

    @Test
    void theTraceLines_byNamedFields() {
        SummonStore.Summon s = SummonStore.Summon.cast(new UUID(1, 1), "voidren_eye", new UUID(1, 2), def(W), 120, "void");
        Vec3 at = new Vec3(1, 2, 3);
        String head = "owner=00000000-0000-0001-0000-000000000001 weapon=voidren_eye body=00000000-0000-0001-0000-000000000002"
                + " at=1.00 2.00 3.00";
        TraceLines.assertLineThenNoItem("SUMMON beam " + head + " victim=" + A + " why=damaged dist_him=6.250 tick=77",
                SummonTrace.beam(s, at, A, Why.DAMAGED, 6.25, 77));
        TraceLines.assertLineThenNoItem("SUMMON push " + head + " victim=" + A + " push=0.480 0.400 0.640 tick=78",
                SummonTrace.push(s, at, A, Optional.of(new Vec3(0.48, 0.4, 0.64)), 78));
        TraceLines.assertLineThenNoItem("SUMMON push " + head + " victim=" + A + " push=none reason=immovable tick=79",
                SummonTrace.push(s, at, A, Optional.empty(), 79));
        TraceLines.assertLineThenNoItem("SUMMON hit " + head + " victim=" + A + " authored=44.000 score=120 sent=52.800 crit=none class=0"
                + " level=0 element=void tick=80", SummonTrace.hit(s, at, A, s.authoredDamage(), "void", 80),
                "the beam's damage line is the existing hit line, unchanged: 44 x 120 / 100");
    }

    static SummonDefinition def(SummonDefinition.Watcher w) {
        return new SummonDefinition("voidren_eye_guardian", "guardian", "{owner}'s Voidren Eye", 160, 44,
                OptionalDouble.of(0.147), w);
    }
}
