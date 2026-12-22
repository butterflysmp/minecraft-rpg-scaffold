package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BLAZE TRAIN, THE PURE HALF (the seat's brief of 2026-12-22, X3, X4, X6, X7, X8): the click's answer, the sequence's
 * phases, the dash's velocity, who a tick's segment touches (each once), the damage and the burst's hold.
 */
class BlazeTrainTest {

    private static final UUID HIM = new UUID(9, 1), ZOMBIE = new UUID(9, 3), OTHER = new UUID(9, 4);

    /** The shipped numbers: Ben's 40, 80, 10, 320 and the seat's 1.5. */
    static final SummonDefinition.Train TRAIN = new SummonDefinition.Train(40, 80, 10.0, 320, 1.5,
            "blaze_lantern_fireball_cast", "blaze_lantern_fireball_burst");

    // ---- X4: the click ----

    @Test
    void x4_theClick_passNotCarriedBusyRefusedStart() {
        Optional<SummonDefinition.Train> t = Optional.of(TRAIN);
        assertEquals(SummonTrain.Click.PASS, SummonTrain.click(false, t, true, false, 0), "not riding this body");
        assertEquals(SummonTrain.Click.PASS, SummonTrain.click(true, Optional.empty(), true, false, 0), "no ride.train");
        assertEquals(SummonTrain.Click.NOT_CARRIED, SummonTrain.click(true, t, false, false, 0), "no Blaze Train at the cast");
        assertEquals(SummonTrain.Click.BUSY, SummonTrain.click(true, t, true, true, 0), "a charge or dash running");
        assertEquals(SummonTrain.Click.BUSY, SummonTrain.click(true, t, true, true, 200), "running wins over the clock");
        assertEquals(SummonTrain.Click.REFUSED, SummonTrain.click(true, t, true, false, 1), "on its cooldown");
        assertEquals(SummonTrain.Click.START, SummonTrain.click(true, t, true, false, 0));
    }

    // ---- X4: the sequence ----

    @Test
    void x4_chargeForty_thenDashEighty_thenDone_countedFromTheClick() {
        SummonTrain.Run run = SummonTrain.start(1000, TRAIN);
        assertEquals(SummonTrain.Phase.CHARGE, SummonTrain.phase(run, 1000));
        assertEquals(SummonTrain.Phase.CHARGE, SummonTrain.phase(run, 1039));
        assertEquals(SummonTrain.Phase.DASH, SummonTrain.phase(run, 1040), "Ben: 2s");
        assertEquals(SummonTrain.Phase.DASH, SummonTrain.phase(run, 1119));
        assertEquals(SummonTrain.Phase.DONE, SummonTrain.phase(run, 1120), "Ben: 4 seconds of dash");
        assertTrue(run.struck().isEmpty());
        assertFalse(run.dashBegun());
    }

    // ---- X6: the dash's velocity ----

    @Test
    void x6_theDashFliesTenBlocksASecond_alongHisFullLook() {
        Vec3 level = SummonTrain.dashVelocity(0, 0, 10.0);
        assertEquals("0.000 0.000 0.500", f(level), "facing south (+z), level: 0.5 a tick");
        Vec3 up = SummonTrain.dashVelocity(90, -30, 10.0);
        assertEquals(0.5, Math.sqrt(up.lengthSquared()), 1e-12, "10 blocks a second at any pitch");
        assertTrue(up.y() > 0, "a look above the horizon climbs");
        assertTrue(up.x() < 0, "yaw 90 faces west (-x)");
        assertEquals(SummonSentry.look(37, 12).scale(0.5), SummonTrain.dashVelocity(37, 12, 10.0), "his look, as the fireball's");
    }

    // ---- X7: who a tick touches ----

    private static Combatant mob(UUID id, Vec3 at) {
        return new Combatant(new CombatantSnapshot(id, at, 1.6, true, MobHostility.Side.MOB, 0, 0, 0, 0, 1.0, 0, false, 20,
                1.9, false), null);
    }

    private static Combatant player(UUID id, Vec3 at) {
        return new Combatant(new CombatantSnapshot(id, at, 1.6, true, MobHostility.Side.PLAYER, 0, 0, 0, 0, 1.0, 0, false, 20,
                1.8, false), null);
    }

    @Test
    void x7_theSegmentNotThePoint_touchesWithinTheRadius_eachMobOnce() {
        UUID body = new UUID(7, 0);
        UUID a = new UUID(7, 1), b = new UUID(7, 2), c = new UUID(7, 3), d = new UUID(7, 4), p = new UUID(7, 5);
        Vec3 from = new Vec3(0, 64, 0), to = new Vec3(0, 64, 0.5);
        List<Combatant> near = List.of(
                mob(a, new Vec3(1.4, 64, 0.25)),    // 1.4 from the segment's middle: touched
                mob(b, new Vec3(1.6, 64, 0.25)),    // 1.6: outside 1.5
                mob(c, new Vec3(0, 64, 1.9)),       // 1.4 past the end: the capsule's cap touches it
                mob(d, new Vec3(0, 64, -1.6)),      // 1.6 behind the start: not touched
                player(p, new Vec3(0, 64, 0.25)),   // a player on the segment: never
                mob(body, new Vec3(0, 64, 0.25)));  // its own body: never
        List<UUID> first = ids(SummonTrain.touched(from, to, 1.5, near, body, Set.of()));
        assertEquals(List.of(a, c), first);
        // each mob once: the same tick again with a and c already struck touches nobody
        assertEquals(List.of(), ids(SummonTrain.touched(from, to, 1.5, near, body, Set.of(a, c))));
    }

    @Test
    void x7_noGapsAtSpeed_consecutiveTicksCoverTheWholePath() {
        UUID body = new UUID(8, 0);
        List<Combatant> line = new ArrayList<>();
        for (int i = 0; i < 40; i++) line.add(mob(new UUID(8, i + 1), new Vec3(1.49, 64, i * 0.25)));
        Set<UUID> struck = new HashSet<>();
        for (int tick = 0; tick < 20; tick++) {
            Vec3 from = new Vec3(0, 64, tick * 0.5), to = new Vec3(0, 64, (tick + 1) * 0.5);
            for (Combatant c : SummonTrain.touched(from, to, 1.5, line, body, struck)) {
                assertTrue(struck.add(c.id()), "struck twice: " + c.id());
            }
        }
        assertEquals(40, struck.size(), "every mob 1.49 off a 10-block path, one tick at a time, touched once");
    }

    @Test
    void x7_theDistanceToASegment() {
        Vec3 a = new Vec3(0, 0, 0), b = new Vec3(0, 0, 2);
        assertEquals(1.0, SummonTrain.distanceToSegment(new Vec3(1, 0, 1), a, b), 1e-12);
        assertEquals(1.0, SummonTrain.distanceToSegment(new Vec3(0, 0, 3), a, b), 1e-12, "past the end: to the end");
        assertEquals(Math.sqrt(2), SummonTrain.distanceToSegment(new Vec3(1, 0, -1), a, b), 1e-12, "before the start");
        assertEquals(1.0, SummonTrain.distanceToSegment(new Vec3(1, 0, 0), a, a), 1e-12, "a segment of no length is a point");
    }

    // ---- X7: the damage, the grid ----

    private static SummonStore.Summon cast(int score, SummonEnchants.AtCast at) {
        SummonDefinition blaze = new SummonDefinition("blaze_lantern_blaze", "blaze", "n", 160, 30, OptionalDouble.of(1.0),
                SummonSentryTest.sentry());
        return SummonStore.Summon.cast(HIM, "blaze_lantern", new UUID(9, 2), blaze, score, "fire", at);
    }

    @Test
    void x7_theTouchDealsTheLevelAtTheCastScore_timesEmpower_markAdded() {
        StringBuilder out = new StringBuilder();
        for (int score : new int[] {100, 350}) {
            for (double empower : new double[] {0, 15}) {
                for (boolean ordered : new boolean[] {false, true}) {
                    out.append(String.format(Locale.ROOT, "score=%d empower=%.0f mark3=%s", score, empower,
                            ordered ? "ordered" : "other"));
                    for (double level : new double[] {25, 40, 55}) {
                        SummonStore.Summon s = cast(score, new SummonEnchants.AtCast(empower, 0, 0, 30).withTrain(level));
                        double amount = SummonTrain.damage(s);
                        double sent = SummonEnchants.marked(amount, s.enchants(), Optional.of(ZOMBIE),
                                ordered ? ZOMBIE : OTHER).sent();
                        out.append(String.format(Locale.ROOT, " %.3f", sent));
                    }
                    out.append('\n');
                }
            }
        }
        System.out.print(out);
        assertEquals("""
                score=100 empower=0 mark3=other 25.000 40.000 55.000
                score=100 empower=0 mark3=ordered 32.500 52.000 71.500
                score=100 empower=15 mark3=other 28.750 46.000 63.250
                score=100 empower=15 mark3=ordered 36.250 58.000 79.750
                score=350 empower=0 mark3=other 87.500 140.000 192.500
                score=350 empower=0 mark3=ordered 113.750 182.000 250.250
                score=350 empower=15 mark3=other 100.625 161.000 221.375
                score=350 empower=15 mark3=ordered 126.875 203.000 279.125
                """, out.toString());
        assertEquals(0.0, SummonTrain.damage(cast(100, SummonEnchants.AtCast.NONE)), 0.0, "no Blaze Train carried: 0");
        assertEquals(GearScore.scaledDamage(25, 350), SummonTrain.damage(cast(350, SummonEnchants.AtCast.NONE.withTrain(25))),
                0.0, "the same scaling as the summon's own damage");
    }

    // ---- X8: the burst on hold ----

    @Test
    void x8_theBurstIsOnHold_duringTheDashOnly() {
        SummonTrain.Run run = SummonTrain.start(1000, TRAIN);
        assertFalse(SummonTrain.burstOnHold(Optional.empty(), 1050), "no train: never");
        assertFalse(SummonTrain.burstOnHold(Optional.of(run), 1020), "the charge: the burst fires as ever");
        assertTrue(SummonTrain.burstOnHold(Optional.of(run), 1040));
        assertTrue(SummonTrain.burstOnHold(Optional.of(run), 1119));
        assertFalse(SummonTrain.burstOnHold(Optional.of(run), 1120), "after the dash");
    }

    @Test
    void x8_onHold_aRunningBurstEnds_noneFires_aDueStartIsSwallowed() {
        SummonDefinition.Sentry def = SummonSentryTest.sentry();
        UUID z = new UUID(10, 1);
        // a burst running, its second shot due: on hold it ends, nothing fires
        SummonSentry.Burst running = new SummonSentry.Burst(z, 1000, 1);
        SummonSentry.BurstStep held = SummonSentry.burst(def, Optional.of(running), 1000, Optional.of(z), true, 1004, true);
        assertEquals(Optional.empty(), held.fire());
        assertEquals(Optional.empty(), held.burst());
        assertEquals(Optional.of(running), held.ended());
        assertEquals(1000, held.lastStart());
        // none running, the clock long past: on hold nothing fires, and the start it would take is SWALLOWED (the clock runs on)
        SummonSentry.BurstStep none = SummonSentry.burst(def, Optional.empty(), 0, Optional.of(z), true, 2000, true);
        assertEquals(Optional.empty(), none.fire());
        assertEquals(Optional.empty(), none.burst());
        assertEquals(2000, none.lastStart(), "swallowed at 2000");
        // nothing due (or no target in sight): on hold the clock is not touched
        assertEquals(1990, SummonSentry.burst(def, Optional.empty(), 1990, Optional.of(z), true, 2000, true).lastStart());
        assertEquals(0, SummonSentry.burst(def, Optional.empty(), 0, Optional.of(z), false, 2000, true).lastStart());
        // off hold, the ordinary rule: the same tick starts one, its first shot now (no saved-up second burst)
        SummonSentry.BurstStep after = SummonSentry.burst(def, Optional.empty(), 0, Optional.of(z), true, 2000, false);
        assertEquals(Optional.of(1), after.fire());
        assertEquals(SummonSentry.burst(def, Optional.empty(), 0, Optional.of(z), true, 2000), after,
                "the old six-argument form is the form off hold");
    }

    /**
     * X8, THE WHOLE DASH, tick by tick (the shipped 50-tick burst, a target in sight throughout): the last burst began at
     * 1000, the click at 1000, so the dash is 1040 to 1119. Starts at 1050 and 1100 are swallowed; at 1120 (the dash over)
     * the next is 30 ticks off, so nothing fires at once; it fires at 1150, its ordinary place.
     */
    @Test
    void x8_afterTheDash_theBurstIsOnItsOrdinaryClock_noSavedUpBurstAtOnce() {
        SummonDefinition.Sentry def = SummonSentryTest.sentry();
        UUID z = new UUID(10, 2);
        SummonTrain.Run run = SummonTrain.start(1000, TRAIN);
        long lastStart = 1000;
        Optional<SummonSentry.Burst> burst = Optional.empty();
        List<Long> fired = new ArrayList<>();
        List<Long> starts = new ArrayList<>();
        for (long now = 1040; now <= 1160; now++) {
            boolean hold = SummonTrain.burstOnHold(now < 1120 ? Optional.of(run) : Optional.empty(), now);
            SummonSentry.BurstStep step = SummonSentry.burst(def, burst, lastStart, Optional.of(z), true, now, hold);
            if (step.lastStart() != lastStart) starts.add(step.lastStart());
            if (step.fire().isPresent()) fired.add(now);
            burst = step.burst();
            lastStart = step.lastStart();
        }
        assertEquals(List.of(1050L, 1100L, 1150L), starts, "the clock ran on through the dash");
        assertEquals(List.of(1150L, 1154L, 1158L), fired, "nothing in the dash, nothing at its end, then the ordinary burst");
    }

    // ---- X9: the store: its own clock from the click, at most one run, both gone with the body ----

    private static SummonStore owned() {
        SummonStore store = new SummonStore();
        store.place(cast(100, SummonEnchants.AtCast.NONE.withTrain(25)));
        return store;
    }

    private static final UUID BODY = new UUID(9, 2);

    @Test
    void x9_theTrainClock_runsFromTheClick_320Ticks_andTheFireballClockIsUntouched() {
        SummonStore store = owned();
        assertEquals(0, store.trainRemaining(BODY, 1000, 320), "never started: now");
        assertTrue(store.trainStarted(BODY, SummonTrain.start(1000, TRAIN)));
        assertEquals(319, store.trainRemaining(BODY, 1001, 320));
        assertEquals(1, store.trainRemaining(BODY, 1319, 320));
        assertEquals(0, store.trainRemaining(BODY, 1320, 320), "16 s after the click: ready");
        assertEquals(0, store.fireballRemaining(BODY, 1001, 100), "the fireball's clock is its own");
        assertEquals(SummonSentry.NEVER, store.lastBurst(BODY), "and the burst's");
    }

    @Test
    void x9_oneRun_endsOnce_throughTheOneDoor_andGoesWithTheBody() {
        SummonStore store = owned();
        assertFalse(store.trainStarted(new UUID(13, 9), SummonTrain.start(10, TRAIN)), "an unowned body keeps none");
        assertEquals(0, store.trainsRunning());
        assertFalse(store.trainMoved(BODY, SummonTrain.start(10, TRAIN)), "no run: nothing to move, an end is never undone");
        SummonTrain.Run run = SummonTrain.start(10, TRAIN);
        store.trainStarted(BODY, run);
        Vec3 at = new Vec3(1, 2, 3);
        assertTrue(store.trainMoved(BODY, run.dashFrom(at)));
        assertEquals(Optional.of(run.dashFrom(at)), store.train(BODY));
        assertEquals(Optional.of(run.dashFrom(at)), store.trainEnded(BODY));
        assertEquals(Optional.empty(), store.trainEnded(BODY), "a second end finds none");
        assertEquals(310, store.trainRemaining(BODY, 20, 320), "the clock stands after the end");
        store.trainStarted(BODY, SummonTrain.start(400, TRAIN));
        assertEquals(1, store.trainsRunning());
        store.remove(BODY);
        assertEquals(0, store.trainsRunning(), "gone with the body");
        assertEquals(0, store.trainClocks());
        SummonStore all = owned();
        all.trainStarted(BODY, SummonTrain.start(1, TRAIN));
        all.removeAll();
        assertEquals(0, all.trainsRunning());
        assertEquals(0, all.trainClocks());
    }

    // ---- X2, X3: the values refused by name ----

    @Test
    void x2_theTrainsNumbers_areRefusedByName() {
        assertEquals("ride.train.charge_ticks must be at least 1, was 0", refused(() -> new SummonDefinition.Train(0, 80, 10,
                320, 1.5, "a", "b")));
        assertEquals("ride.train.dash_ticks must be at least 1, was 0", refused(() -> new SummonDefinition.Train(40, 0, 10,
                320, 1.5, "a", "b")));
        assertEquals("ride.train.cooldown_ticks must be at least 1, was 0", refused(() -> new SummonDefinition.Train(40, 80,
                10, 0, 1.5, "a", "b")));
        assertTrue(refused(() -> new SummonDefinition.Train(40, 80, 0, 320, 1.5, "a", "b")).startsWith("ride.train.speed must"));
        assertTrue(refused(() -> new SummonDefinition.Train(40, 80, 10, 320, Double.NaN, "a", "b"))
                .startsWith("ride.train.touch_radius must"));
        assertEquals("train must be a finite 0 or more, was -1.0",
                refused(() -> SummonEnchants.AtCast.NONE.withTrain(-1)));
        assertFalse(SummonEnchants.AtCast.NONE.carriesTrain());
        assertTrue(SummonEnchants.AtCast.NONE.withTrain(25).carriesTrain());
        assertEquals(60.0, SummonEnchants.AtCast.NONE.withTrain(25).withFireball(60).fireball(), 0.0);
        assertEquals(25.0, SummonEnchants.AtCast.NONE.withTrain(25).withFireball(60).train(), 0.0, "withFireball keeps train");
    }

    private static String refused(Runnable r) {
        try {
            r.run();
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
        throw new AssertionError("not refused");
    }

    // ---- X11: the riding block ----

    @Test
    void x11_theRidingBlock_isTheTrainsOnlyWithItActive_itsDamageAndItsCooldown() {
        SummonDefinition def = new SummonDefinition("blaze_lantern_blaze", "blaze", "n", 160, 30, OptionalDouble.of(1.0),
                withTrain(SummonSentryTest.sentry()));
        assertEquals(List.of(io.github.butterflysmp.rpg.core.weapon.RideAbility.TRAIN),
                io.github.butterflysmp.rpg.core.weapon.RideAbility.authoredBy(def).stream()
                        .filter(a -> a == io.github.butterflysmp.rpg.core.weapon.RideAbility.TRAIN).toList());
        var train = io.github.butterflysmp.rpg.core.weapon.RideAbility.TRAIN;
        assertFalse(io.github.butterflysmp.rpg.core.weapon.SummonLoreLines.shows(train, SummonEnchants.AtCast.NONE));
        assertTrue(io.github.butterflysmp.rpg.core.weapon.SummonLoreLines.shows(train, SummonEnchants.AtCast.NONE.withTrain(40)));
        assertEquals("Cooldown: 16.0s", io.github.butterflysmp.rpg.core.weapon.SummonLoreLines.ridingCadence(train, def));
    }

    private static SummonDefinition.Sentry withTrain(SummonDefinition.Sentry s) {
        return new SummonDefinition.Sentry(s.shots(), s.burstEveryTicks(), s.shotGapTicks(), s.lostSightTicks(),
                s.preferRadius(), s.range(), s.boltSpeed(), s.followRadius(), s.hoverHeight(), s.hoverStandoff(),
                s.hoverSpeed(), s.teleportBack(), s.boltTrail(), s.shotVisual(),
                Optional.of(new SummonDefinition.Ride(7.0, 1.0, 60, false, Optional.of(new SummonDefinition.Fly(0.11, 0.19)),
                        Optional.empty(), Optional.of(TRAIN))),
                s.boltBody());
    }

    private static List<UUID> ids(List<Combatant> cs) {
        return cs.stream().map(Combatant::id).toList();
    }

    private static String f(Vec3 v) {
        return String.format(Locale.ROOT, "%.3f %.3f %.3f", v.x() + 0.0, v.y() + 0.0, v.z() + 0.0);
    }
}
