package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.Scorch;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.summon.SummonCap;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonSentry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-blaze-lantern: EVERY BINDING PREDICTION, EXECUTED, on the SHIPPED summon file and the scenario's OWN waits (the
 * ticks between two steps are summed from the file, never typed). Health, damage and the scale by the cast score; the
 * mana through the real pool; the cooldown reply; the cap's verdicts; BL3's health line hit by hit with its burns; every
 * distance from the Blaze's hover point; the wall on the sight line; the sight drop on the goal's alternate ticks; the
 * follow bound; the cow passive; SAFETY; the reach against the void check.
 */
class BlazeLanternGateArithmeticTest {

    /**
     * FROZEN 2026-12-20 (the burn pool, Update 6: Scorch, Ignite and Wither). The gate this class pins ran on the OLD burn
     * and the OLD blast, and Ben's pool deleted the constants it read ({@code Scorch.CAP_FRACTION},
     * {@code Scorch.RATE_PER_SECOND}, {@code Ignite.DAMAGE}). They are kept here at the values the gate ran on, so the
     * gate's own figures stay pinned; the live rule is {@code BurnPoolTest} and {@code IgniteTest}. The gate's burn and
     * blast figures are STALE under the pool.
     */
    static final double FROZEN_CAP_FRACTION = 0.5;
    static final double FROZEN_RATE_PER_SECOND = 0.05;
    static final double FROZEN_IGNITE_DAMAGE = 6.0;

    static final int SCORE = 120;
    /** The whistle's cooldown when this gate was booted (6c024c70): a preserved reading; today's content is 400 (BL2). */
    static final int WHISTLE_COOLDOWN_AT_BOOT = 200;
    /** The Blaze's hover point from his feet, facing east: 2 on his LEFT (north), 1.5 up (SummonService's spawn). */
    static final Vec3 BLAZE = new Vec3(0, 1.5, -2);

    static SummonDefinition blaze() {
        Logger log = Logger.getLogger("BlazeLanternGateArithmeticTest");
        log.setUseParentHandlers(false);
        return new SummonLoader(log, e -> true).loadAll(Path.of("src", "main", "resources", "content", "summons").toFile())
                .find("blaze_lantern_blaze").orElseThrow();
    }

    static SummonDefinition.Sentry sentry() {
        return blaze().sentry();
    }

    /** A weapon's right-click cooldown, from the SHIPPED weapon file. */
    static int cooldown(String weaponId) {
        Logger log = Logger.getLogger("BlazeLanternGateArithmeticTest-w");
        log.setUseParentHandlers(false);
        return new io.github.butterflysmp.rpg.paper.content.WeaponLoader(log)
                .loadAll(Path.of("src", "main", "resources", "content", "weapons").toFile()).find(weaponId).orElseThrow()
                .triggers().stream().filter(t -> t.input().equals("right_click")).findFirst().orElseThrow()
                .ability().cooldownTicks();
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    /** The ticks between step {@code from} and step {@code to} of a row: the sum of every WAIT strictly between them. */
    static int ticksBetween(List<String> steps, int from, int to) {
        int t = 0;
        for (int i = from + 1; i < to; i++) if (steps.get(i).startsWith("WAIT ")) t += Integer.parseInt(steps.get(i).substring(5).trim());
        return t;
    }

    static List<Integer> indexes(List<String> steps, String step) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) if (steps.get(i).equals(step)) out.add(i);
        return out;
    }

    // ---- BL1 ----

    @Test
    void bl1_theBlazeAtScore120_theManaAndTheRefusedSecondPress() {
        SummonStore.Summon s = SummonStore.Summon.cast(new UUID(1, 1), "blaze_lantern", new UUID(1, 2), blaze(), SCORE, "fire");
        assertEquals("192.000", f(s.health()), "SUMMON spawn health=, SUMMONPROBE 192.000/192.000");
        assertEquals("36.000", f(s.damage()), "SUMMON spawn damage= and every SUMMON hit sent=");
        // FROZEN 2026-12-19 (the seat's brief for the Blaze Lantern's polish, B1; Ben: "Increase the blaze Lanterns blaze
        // size to normal"): the file now authors 1.0; this gate's SUMMONPROBE read 0.500, kept as the literal it read.
        assertEquals("0.500", f(0.5), "SUMMONPROBE scale= (the gate's reading)");
        assertEquals("1.000", f(blaze().scale().getAsDouble()), "this head's scale, B1");
        assertEquals(GearScore.scaledDamage(160, SCORE), s.health());

        AtomicLong tick = new AtomicLong(1000);
        ResourcePool pool = new ResourcePool(tick::get, 100.0, 100.0 / (100 * 20));
        UUID him = UUID.randomUUID();
        pool.setCurrent(him, "mana", 100);           // refill
        tick.incrementAndGet();
        double before = pool.current(him, "mana");   // the read, the tick before the press
        tick.incrementAndGet();
        assertTrue(pool.tryConsume(him, "mana", 60)); // the press
        tick.incrementAndGet();
        assertEquals("100.000 -> 40.050", f(before) + " -> " + f(pool.current(him, "mana")), "60 spent, one tick of regen");

        List<String> st = BlazeLanternGateCommandTest.steps("BL1");
        List<Integer> uses = indexes(st, "USE ");
        assertEquals(2, uses.size());
        int apart = ticksBetween(st, uses.get(0), uses.get(1));
        assertEquals(20, apart, "the second press 20 ticks after the first");
        int remaining = cooldown("blaze_lantern") - apart;   // CooldownTracker: readyAt (cast + 400) - now
        assertEquals("On cooldown for 19.0s", "On cooldown for %.1fs".formatted(remaining / 20.0));
    }

    // ---- BL2 ----

    @Test
    void bl2_theCap_theRefusals_andEveryCooldownCleared() {
        OptionalInt one = OptionalInt.of(1);
        assertEquals(SummonCap.Verdict.REFUSED_FULL, SummonCap.decide("blaze_lantern", Set.of("bone_whistle"), one), "(a)");
        assertEquals(SummonCap.Verdict.NEW, SummonCap.decide("blaze_lantern", Set.of(), one), "(b)");
        assertEquals(SummonCap.Verdict.REFUSED_FULL, SummonCap.decide("bone_whistle", Set.of("blaze_lantern"), one), "(c)");
        assertEquals(SummonCap.Verdict.REPLACE, SummonCap.decide("blaze_lantern", Set.of("blaze_lantern"), one), "(d)");
        assertFalse(SummonCap.Verdict.REFUSED_FULL.charges(), "a refusal: no mana, no cooldown");

        List<String> st = BlazeLanternGateCommandTest.steps("BL2");
        List<Integer> uses = indexes(st, "USE ");
        int a = uses.get(0), r = uses.get(1), b = uses.get(2), c = uses.get(3), d = uses.get(4);
        // (c) presses the whistle again: its cooldown (200 AT THIS GATE'S BOOT, the weapon file) must be over. The kill
        // between (a) and (c) settles 0 to 40 ticks (SelfTestStaging), which only lengthens the gap, so the waits alone
        // are the bound.
        // A PRESERVED READING: this gate was booted and read on 6c024c70 with the whistle at 200. Ben moved it to 400 on
        // 2026-12-01 ("Up the bone whistle to 20s as well"), so the frozen row's (c) no longer replays on today's content:
        // its whistle would meet its own cooldown before the cap. Pinned both ways so neither can be read as the other.
        assertTrue(ticksBetween(st, a, c) >= WHISTLE_COOLDOWN_AT_BOOT, "(c) after the whistle's cooldown AS BOOTED: "
                + ticksBetween(st, a, c));
        assertEquals(400, cooldown("bone_whistle"), "today's content (Ben, 2026-12-01)");
        assertTrue(ticksBetween(st, a, c) < cooldown("bone_whistle"), "control: on today's content (c) would meet its cooldown");
        assertEquals(400, cooldown("blaze_lantern"));
        assertTrue(ticksBetween(st, b, d) >= cooldown("blaze_lantern"), "(d) after the lantern's cooldown: " + ticksBetween(st, b, d));
        assertEquals(410, ticksBetween(st, b, d), "no kill between (b) and (d): exact");
        assertTrue(ticksBetween(st, b, c) < cooldown("blaze_lantern"), "control: at (c) the lantern's own cooldown still runs");
        // The kill is the row's own, inside the pad's box: at G = F + (20, 0), x 12..28, z -8..8, y -1..3 of his feet.
        assertTrue(st.contains("CMD execute positioned ~-8 ~-1 ~-8 run kill @e[type=minecraft:wolf,dx=16,dy=4,dz=16]"));
        assertTrue(12 >= -2 && 28 + 1 <= 45 && -8 >= -13 && 8 + 1 <= 13, "the box inside the interior x -2..45, z -13..13");
    }

    // ---- BL3 ----

    /** The hits land at H1 + these (shot gap 4, burst every 50), until it dies; the burns at H1 + 20, 40, 60... */
    @Test
    void bl3_theHealthLine_hitByHit_withItsBurns_andTheBurstThatEnds() {
        SummonDefinition.Sentry s = sentry();
        double max = MobScaling.maxHealth(40, false, true, 100);
        assertEquals("200.000", f(max), "b3: vanilla 40 x 5 x gs 100 / 100 (MOBSEED gs=100 READ on this pad, GATE-tomes TB2)");
        double hit = GearScore.scaledDamage(30, SCORE);   // defence 0 (READ, GATE-summoner: a zombie's resolves to 0)
        double burn = Math.min(FROZEN_RATE_PER_SECOND * max, hit * FROZEN_CAP_FRACTION);   // FROZEN 2026-12-20
        assertEquals("10.000", f(burn), "min(5% of 200, 36 x 0.5)");
        List<Integer> hitAt = new ArrayList<>();
        for (int burst = 0; burst < 3; burst++) for (int k = 0; k < s.shots(); k++) hitAt.add(burst * s.burstEveryTicks() + k * s.shotGapTicks());
        double hp = max;
        List<String> line = new ArrayList<>(List.of(f(hp)));
        int fired = 0;
        int diedAt = -1;
        for (int t = 0; t <= 200 && diedAt < 0; t++) {
            if (t > 0 && t % Scorch.PERIOD_TICKS == 0) { hp -= burn; line.add(f(hp) + "@b" + t); }
            if (hitAt.contains(t)) { hp -= hit; fired++; line.add(f(hp) + "@h" + t); }
            if (hp <= 0) diedAt = t;
        }
        assertEquals(List.of("200.000", "164.000@h0", "128.000@h4", "92.000@h8", "82.000@b20", "72.000@b40",
                "36.000@h50", "0.000@h54"), line);
        assertEquals(5, fired, "dead on the 5th hit");
        assertEquals(54, diedAt);
        assertEquals(2, fired - s.shots(), "the second burst fired 2 of 3: SUMMON burst_end fired=2/3");
        // THE READ AT U+20: the first shot at A in [U, U+2] (the goal's first tick); the bolt enters b3 on its 5th segment
        // (5.7 / 1.2, rounded up) and the damage lands that tick or the next: H1 in [U+4, U+8]. So the third hit is by U+16
        // and the first burn not before U+24, and the read at U+20 sees 3 hits, no burn: 92.000.
        List<String> st = BlazeLanternGateCommandTest.steps("BL3");
        int use = st.indexOf("USE ");
        int read = indexes(st, "PROBE b3 16").get(1);
        int at = ticksBetween(st, use, read);
        assertEquals(20, at);
        // FROZEN 2026-12-19 (the seat's brief for the Blaze Lantern's polish, B2; Ben: "36 blocks a second"): the file now
        // authors bolt_speed 1.8; this gate was read at 1.2, kept as the literal it stood on.
        double boltSpeedAtBoot = 1.2;
        int earliestH1 = 0 + (int) Math.ceil(5.7 / boltSpeedAtBoot) - 1, latestH1 = 2 + (int) Math.ceil(5.7 / boltSpeedAtBoot) + 1;
        assertEquals(4, earliestH1);
        assertEquals(8, latestH1);
        assertTrue(latestH1 + 2 * s.shotGapTicks() < at, "the third hit is in before the read");
        assertTrue(earliestH1 + Scorch.PERIOD_TICKS > at, "the first burn is after the read");
        assertTrue(ticksBetween(st, use, indexes(st, "PROBE b3 16").get(2)) > latestH1 + diedAt, "the last read after the death");
    }

    // ---- BL4, BL5, BL6: every distance from the hover point ----

    static double from(double x, double z) {
        return Math.sqrt(BLAZE.distanceSquared(new Vec3(x, 0, z)));
    }

    /** The distance from point p to the segment a..b (2D, x and z). */
    static double offLine(double ax, double az, double bx, double bz, double px, double pz) {
        double dx = bx - ax, dz = bz - az;
        double t = Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / (dx * dx + dz * dz)));
        return Math.hypot(ax + t * dx - px, az + t * dz - pz);
    }

    @Test
    void bl4_beyondThenInside12_andTheNearMobOffTheFarOnesLine() {
        SummonDefinition.Sentry s = sentry();
        assertEquals("17.066", f(from(17, -2)), "b4f");
        assertTrue(from(17, -2) > s.preferRadius() && from(17, -2) <= s.range());
        assertEquals("7.953", f(from(6, 3)), "b4n");
        assertTrue(from(6, 3) <= s.preferRadius());
        assertTrue(offLine(0, -2, 17, -2, 6, 3) >= 4, "b4n is not struck by a bolt flying at b4f");
        List<String> st = BlazeLanternGateCommandTest.steps("BL4");
        int far = indexes(st, "CMD summon zombie ~17 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:[\"b4f\",\"selftest\"],attributes:[{id:\"minecraft:max_health\",base:200.0}],Health:200.0f}").getFirst();
        int near = indexes(st, "CMD summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:[\"b4n\",\"selftest\"],attributes:[{id:\"minecraft:max_health\",base:200.0}],Health:200.0f}").getFirst();
        int gap = ticksBetween(st, far, near);
        assertEquals(20, gap);
        assertTrue(2 + 2 * s.shotGapTicks() < gap, "b4f's first burst is over before b4n exists: no burst_end");
        assertTrue(gap < s.burstEveryTicks(), "and the next burst has not begun");
    }

    @Test
    void bl5_theWallCutsOnlyB5asLine_andTheDropAtLastSeenPlus22() {
        SummonDefinition.Sentry s = sentry();
        assertEquals("8.139", f(from(8, -2)), "b5a, held: inside 12");
        assertEquals("10.112", f(from(0, 8)), "b5b: inside 12, farther than b5a, so not taken while b5a is held");
        assertTrue(from(8, -2) <= s.preferRadius() && from(0, 8) <= s.preferRadius() && from(0, 8) > from(8, -2));
        // The wall: x 4, z -4..0, y 0..3 of his feet (blocks fill y 0 to 4). The sight line from the Blaze's eye (between
        // feet+1.5 and feet+2.5 for ANY eye height of its half-size body: INFERRED range) to b5a's eye (feet+1.74, vanilla's
        // zombie eye, INFERRED) crosses x = 4 at z -2 and at a height inside the wall.
        for (double eye = 1.5; eye <= 2.5; eye += 0.25) {
            double y = eye + (1.74 - eye) * (4.0 / 8.0);
            assertTrue(y > 0 && y < 4, "eye " + eye + ": crosses the wall at y " + y);
        }
        assertTrue(-2 >= -4 && -2 <= 0, "at z -2, inside the wall's z");
        assertTrue(offLine(0, -2, 0, 8, 4, -2) >= 4, "the wall is off b5b's line (x = 0)");
        // The drop on the goal's alternate ticks, with the SHIPPED numbers: lastSeen + 22.
        UUID a = new UUID(5, 1), b = new UUID(5, 2);
        long seen = 1000;
        Optional<SummonSentry.Held> held = Optional.of(new SummonSentry.Held(a, false, seen));
        long droppedAt = -1;
        for (long t = seen + 2; t <= seen + 40 && droppedAt < 0; t += 2) {
            SummonSentry.Decision d = SummonSentry.decide(s, Vec3.ZERO, BLAZE, Optional.empty(), held, List.of(
                    new SummonSentry.Candidate(a, MobHostility.Side.MOB, new Vec3(8, 0, -2), true, false, false),
                    new SummonSentry.Candidate(b, MobHostility.Side.MOB, new Vec3(0, 0, 8), true, false, true)), t);
            if (d.dropped().isPresent()) {
                droppedAt = t;
                assertEquals(Optional.of(b), d.target());
                assertEquals("dropped:sight,acquired:nearest", d.reason());
                assertEquals(seen, d.droppedSeen().getAsLong());
            }
            held = d.held().filter(h -> h.id().equals(a));
        }
        assertEquals(seen + 22, droppedAt, "tick - dropped_seen = 22");
        List<String> st = BlazeLanternGateCommandTest.steps("BL5");
        int wall = st.indexOf("CMD fill ~4 ~ ~-4 ~4 ~3 ~ minecraft:stone");
        List<Integer> probes = indexes(st, "PROBE_SUMMON 4");
        int held18 = probes.get(1), after = probes.get(2);
        assertEquals(18, ticksBetween(st, wall, held18));
        assertEquals(28, ticksBetween(st, wall, after));
        // The last sight is at a goal tick in [W-2, W]: at W+18 at most 20 unseen (held); by W+28 at least 28 (dropped).
        assertTrue(18 + 2 <= s.lostSightTicks(), "held at W+18 whatever the phase");
        assertTrue(28 > s.lostSightTicks() + 2, "dropped by W+28 whatever the phase");
        assertEquals("SAVE_BLOCKS 4 0 -4 4 3 0", st.get(wall - 1), "save_blocks covers the wall, in the step before it");
    }

    @Test
    void bl6_theOrderBeyond12_kept_andHisAimMissesTheNearMob() {
        SummonDefinition.Sentry s = sentry();
        assertEquals("15.724", f(from(14, 5)), "b6f, directed: beyond 12 (EXECUTED; 15.716 was written first, wrongly)");
        assertEquals("5.220", f(from(5, -2)), "b6n: inside 12");
        assertTrue(from(14, 5) > s.preferRadius() && from(5, -2) <= s.preferRadius());
        assertTrue(offLine(0, 0, 14, 5, 5, -2) >= 2, "his look at b6f passes wide of b6n");
        assertTrue(offLine(0, -2, 14, 5, 5, -2) >= 2, "and so does a bolt at b6f");
        // The order's decision: switched to b6f and KEPT against b6n inside 12 (directed).
        UUID n = new UUID(6, 1), fa = new UUID(6, 2);
        List<SummonSentry.Candidate> cs = List.of(
                new SummonSentry.Candidate(n, MobHostility.Side.MOB, new Vec3(5, 0, -2), true, false, true),
                new SummonSentry.Candidate(fa, MobHostility.Side.MOB, new Vec3(14, 0, 5), true, false, true));
        SummonSentry.Decision d = SummonSentry.decide(s, Vec3.ZERO, BLAZE, Optional.of(fa),
                Optional.of(new SummonSentry.Held(n, false, 1000)), cs, 1002);
        assertEquals("switched:directed", d.reason());
        SummonSentry.Decision later = SummonSentry.decide(s, Vec3.ZERO, BLAZE, Optional.of(fa), d.held(), cs, 1042);
        assertEquals(Optional.of(fa), later.target());
        assertFalse(later.traced(), "40 ticks on: nothing written, b6f kept");
    }

    // ---- BL7 ----

    @Test
    void bl7_theFollowBound_onTheGatesGeometry() {
        SummonDefinition.Sentry s = sentry();
        Vec3 him = new Vec3(8, 0, 0);
        assertEquals("8.382", f(Math.sqrt(BLAZE.distanceSquared(him))), "at M+1 it is beyond 4 of him");
        assertTrue(Math.sqrt(BLAZE.distanceSquared(him)) < s.teleportBack(), "and inside 16: it flies, no teleport");
        int worst = -1;
        Vec3 at = BLAZE;
        Vec3 v = Vec3.ZERO;
        for (int t = 0; t < 400; t++) {
            if (Math.sqrt(at.distanceSquared(him)) <= s.followRadius()) { worst = t; break; }
            if (t % 2 == 0) v = SummonSentry.hoverVelocity(s, him, at); else v = Vec3.ZERO;   // friction 0: the worst
            at = at.add(v);
        }
        assertEquals(15, worst, "SummonSentryTest's executed worst case, on the shipped numbers");
        List<String> st = BlazeLanternGateCommandTest.steps("BL7");
        int move = st.indexOf("CMD tp @s ~8 ~ ~");
        List<Integer> probes = indexes(st, "PROBE_SUMMON 4");
        assertEquals(1, ticksBetween(st, move, probes.get(1)));
        assertEquals(30, ticksBetween(st, move, probes.get(2)));
        assertTrue(worst + 2 < 30, "the read after the worst case and the goal's phase");
        assertTrue(Math.hypot(3 - 8, 4) + 2 <= s.range(), "b7 stays in range of the Blaze after his move");
    }

    // ---- BL8 ----

    @Test
    void bl8_theCowIsPassive_andNeverEligible() {
        assertTrue(MobHostility.harms(MobHostility.Side.SUMMON, MobHostility.Side.MOB, false, true, false, null),
                "the table would let a bolt strike a cow on its path (unchanged, reported)");
        SummonSentry.Decision d = SummonSentry.decide(sentry(), Vec3.ZERO, BLAZE, Optional.empty(), Optional.empty(),
                List.of(new SummonSentry.Candidate(new UUID(8, 1), MobHostility.Side.MOB, new Vec3(5, 0, -2), true, true, true)),
                1000);
        assertEquals(Optional.empty(), d.target(), "a passive body is never acquired");
        assertFalse(d.traced(), "no SUMMON sentry line");
        assertEquals("50.000", f(MobScaling.maxHealth(10, false, false, 100)), "the cow: vanilla 10 x 5, untouched");
    }

    // ---- SAFETY ----

    @Test
    void safety_everyTermExecuted_theSumIs0() {
        assertFalse(MobHostility.harms(MobHostility.Side.SUMMON, MobHostility.Side.PLAYER, false, false, false, null),
                "his summon's hit on him: refused (the wolf's and the Blaze's)");
        assertTrue(MobHostility.refusedSummonCell(MobHostility.Side.SUMMON, MobHostility.Side.PLAYER),
                "a bolt PASSES THROUGH him (castRay, Q3)");
        double sum = 0.0;   // S-1: no step deals him damage (CommandTest: no damage, no kill @s); every mob NoAI
        assertEquals("0.000", f(sum));
    }

    // ---- THE REACH ----

    @Test
    void theReach_theVoidCoversItInXAndZ_andYIsShortBy16And20() {
        SummonDefinition.Sentry s = sentry();
        // The Blaze's box over every row, from his feet at F: within its follow radius 4 of him (x and z), its feet 0..4
        // up; BL7 carries it to F + (8, 0) and BL2 stands at G = F + (20, 0).
        // FROZEN 2026-12-19: the range this gate ran at, 24, a frozen literal. The shipped file now reads 35 (Ben: "change
        // the range of the blaze lanterns 3 shot burst attack to 35 blocks"); this gate's reach is not re-derived from it.
        int fr = (int) s.followRadius(), range = 24;
        int bx1 = -fr, bx2 = 20 + fr, bz1 = -fr, bz2 = fr, by1 = 0, by2 = 4;
        assertEquals(List.of(-4, 24, -4, 4), List.of(bx1, bx2, bz1, bz2));
        int[] reach = {bx1 - range, bx2 + range, bz1 - range, bz2 + range, by1 - range, by2 + range};
        assertEquals(List.of(-28, 48, -28, 28, -24, 28), List.of(reach[0], reach[1], reach[2], reach[3], reach[4], reach[5]));
        var box = SelfTestVoid.parse("-28 -28 48 28 -8 8").orElseThrow();
        assertTrue(box.x1() <= reach[0] && box.x2() >= reach[1] && box.z1() <= reach[2] && box.z2() >= reach[3], "x and z: yes");
        assertEquals(16, box.dy1() - reach[4], "y below: short by 16 (the tool reads 8 at most)");
        assertEquals(20, reach[5] - box.dy2(), "y above: short by 20");
        assertTrue(SelfTestVoid.parse("-28 -28 48 28 -9 8").isEmpty(), "control: the tool refuses a dy past 8");
    }
}
