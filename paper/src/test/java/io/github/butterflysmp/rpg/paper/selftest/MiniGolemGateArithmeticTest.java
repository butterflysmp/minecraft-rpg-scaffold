package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.accessory.BlinkCharges;
import io.github.butterflysmp.rpg.core.mob.MeleeSeed;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.summon.SummonCap;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonGuard;
import io.github.butterflysmp.rpg.core.summon.SummonHitPrice;
import io.github.butterflysmp.rpg.core.summon.SummonSentry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonVanguard;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-mini-golem, EXECUTED (the seat's brief of 2026-12-01): every BINDING figure on the SHIPPED content and on the
 * scenario's own waits (the ticks between two steps summed from the file, never typed). He stands at the origin, facing
 * east; his golem is born at (0, 0, -2), his Blaze at (0, 1.5, -2).
 */
class MiniGolemGateArithmeticTest {

    static final int SCORE = 120;
    static final Vec3 HIM = Vec3.ZERO;
    static final Vec3 GOLEM_BIRTH = new Vec3(0, 0, -2);
    static final Vec3 BLAZE = new Vec3(0, 1.5, -2);

    private static SummonDefinition summon(String id) {
        Logger log = Logger.getLogger("MiniGolemGateArithmeticTest");
        log.setUseParentHandlers(false);
        return new SummonLoader(log, e -> true).loadAll(Path.of("src", "main", "resources", "content", "summons").toFile())
                .find(id).orElseThrow();
    }

    static SummonDefinition golem() {
        return summon("mini_golem");
    }

    static SummonDefinition.Vanguard v() {
        return golem().vanguard();
    }

    private static String f(double x) {
        return String.format(Locale.ROOT, "%.3f", x);
    }

    private static List<String> steps(String row) {
        return MiniGolemGateCommandTest.steps(row);
    }

    // ---- TB3RR ----

    /**
     * TB3RR, through the real {@link BlinkCharges}: two spends from 3, the first starting the ONE recharge; the read after
     * B1 + 1200 and before B1 + 2400 at every settle the row can take (its two kills, 0 to 40 each).
     */
    @Test
    void tb3RR_oneCooldownAtTheFirstSpend_oneRechargeAtB1Plus1200_readInsideTheWindow() {
        List<String> st = steps("TB3RR");
        int m1 = st.indexOf("MOB_TARGET tq1");
        int read = st.lastIndexOf("PROBE_INVISIBILITY ");
        int waits = BlazeLanternGateArithmeticTest.ticksBetween(st, m1, read);
        long kills = st.subList(m1, read).stream().filter(s -> s.startsWith("CMD kill ")).count();
        assertEquals(2, kills);
        assertEquals(1240, waits, "the waits from the first trigger to the read");
        // B1 in [M1, M1 + 5] (GATE-tomes-2's clock: a blink lands within 5 of its mob_target).
        assertTrue(waits >= 5 + 1200, "the read is after B1 + 1200 at the earliest blink's latest: " + waits);
        assertTrue(waits + 40 * kills < 2400, "and before B1 + 2400 at the longest settles: " + (waits + 40 * kills));

        int max = 3;
        int recharge = 1200;
        for (int gap : new int[] {140, 180}) {   // the two triggers' spacing at the settles' ends
            long b1 = 10_000;
            BlinkCharges.State s = BlinkCharges.fresh(max);
            s = BlinkCharges.spend(BlinkCharges.settle(s, max, recharge, b1).state(), max, recharge, b1);
            assertEquals(b1 + recharge, s.rechargeEnd(), "the first spend STARTS the recharge: its COOLDOWN start, at B1");
            long b2 = b1 + gap;
            BlinkCharges.State before = BlinkCharges.settle(s, max, recharge, b2).state();
            BlinkCharges.State after = BlinkCharges.spend(before, max, recharge, b2);
            assertEquals(before.rechargeEnd(), after.rechargeEnd(), "the second spend starts none: no COOLDOWN start");
            assertEquals("1/3", after.charges() + "/" + max);
            BlinkCharges.Settled back = BlinkCharges.settle(after, max, recharge, b1 + recharge + 5);
            assertEquals(List.of(b1 + recharge), back.returnedAt(), "ONE BLINK recharge, stamped B1 + 1200");
            assertEquals("2/3", back.state().charges() + "/" + max, "its charges=");
        }
    }

    // ---- BL2R ----

    /**
     * BL2R: the text is {@code SummonService.notice} (package-private, called here by reflection, not widened); the
     * channel is {@code SummonNotice.notify}: {@code player.sendMessage(Component.text(notice, RED))}, a chat REPLY, red
     * (READ; the boot of 6c024c70 read it so, GATE-blaze-lantern's BL2).
     */
    @Test
    void bl2R_theLanternRefused_withTheNoticeAsItIs() throws ReflectiveOperationException {
        assertEquals(SummonCap.Verdict.REFUSED_FULL, SummonCap.decide("blaze_lantern", Set.of("bone_whistle"), OptionalInt.of(1)));
        var notice = io.github.butterflysmp.rpg.paper.summon.SummonService.class.getDeclaredMethod("notice",
                SummonCap.Verdict.class, OptionalInt.class);
        notice.setAccessible(true);
        assertEquals("You cannot summon more (max 1).", notice.invoke(null, SummonCap.Verdict.REFUSED_FULL, OptionalInt.of(1)),
                "the REPLY's text, from the code that writes it");
        // THE GATE'S OWN WOLF, FROZEN (2026-12-08). GATE-mini-golem.md read BL2R when bone_whistle_wolf.yml was health 100,
        // damage 20, cadence 20, no scale, and the whistle nature; its prediction is arithmetic on those. Ben moved them on
        // 2026-12-08 ("100 -> 160", "20 -> 23", "B sounds good", "2s", "Kinetic"), so this proves the gate's arithmetic at
        // the numbers the gate recorded and no longer reads today's file. Today's wolf is RideWolfNumbersTest's.
        SummonStore.Summon wolf = SummonStore.Summon.cast(new UUID(1, 1), "bone_whistle", new UUID(1, 2),
                new SummonDefinition("bone_whistle_wolf", "wolf", "{owner}'s Wolf", 100, 20, 8, 30, 72, 48, 20, 100),
                SCORE, "nature");
        assertEquals("120.000 24.000", f(wolf.health()) + " " + f(wolf.damage()), "SUMMON spawn health= damage=");
    }

    // ---- BL3R ----

    /** The Blaze's shots on alternate goal ticks from {@code first}, the first decision at {@code first}. */
    private static List<Long> shots(long first, long then, long end) {
        SummonDefinition.Sentry s = summon("blaze_lantern_blaze").sentry();
        UUID b = new UUID(3, 1);
        List<Long> fired = new ArrayList<>();
        Optional<SummonSentry.Burst> burst = Optional.empty();
        long last = SummonSentry.NEVER;
        List<Long> ticks = new ArrayList<>(List.of(first));
        for (long t = then; t <= end; t += 2) ticks.add(t);
        for (long t : ticks) {
            SummonSentry.BurstStep step = SummonSentry.burst(s, burst, last, Optional.of(b), true, t);
            if (step.fire().isPresent()) fired.add(t);
            burst = step.burst();
            last = step.lastStart();
        }
        return fired;
    }

    @Test
    void bl3R_theBurstTicks_bothCases_fromTheGoalsFirstTick() {
        long s = 5000;
        // (a) standing: every decision already on one parity; the mob summoned at S, seen at the first goal tick A in
        // [S, S + 1]: A, A + 4, A + 8, then A + 50, A + 54.
        for (long a : new long[] {s, s + 1}) {
            assertEquals(List.of(a, a + 4, a + 8, a + 50, a + 54), shots(a, a + 2, a + 55), "case a, A = S + " + (a - s));
        }
        // (b) the mob already there: the first decision in the body's first tick U (tickCount <= 1 runs either parity,
        // READ), then one parity: U + 2k, or U + 1 + 2k.
        long u = 7000;
        assertEquals(List.of(u, u + 4, u + 8, u + 50, u + 54), shots(u, u + 2, u + 55), "case b, the same parity as U");
        assertEquals(List.of(u, u + 5, u + 9, u + 51, u + 55), shots(u, u + 1, u + 56),
                "case b, the other parity: the boot of 6c024c70's A, A + 5, A + 9, A + 51, A + 55");
        // S1: every shot from the scaled eye. The Blaze's feet at his + 1.5 (202.50 on the pad); its unscaled eye 1.53.
        // FROZEN 2026-12-19 (the seat's brief for the Blaze Lantern's polish, B1; Ben: "Increase the blaze Lanterns blaze
        // size to normal"): this row was read at scale 0.5, kept as the literal it stood on. At this head's 1.0 the eye is
        // the unscaled 1.53, so a shot would leave at 204.03 (pinned below).
        double eye = (double) 1.53f * 0.5;
        assertEquals("203.26", String.format(Locale.ROOT, "%.2f", 202.50 + eye), "every SUMMON shot at= y, the first too");
        assertEquals("204.03", String.format(Locale.ROOT, "%.2f",
                202.50 + summon("blaze_lantern_blaze").eyeHeight((double) 1.53f)), "this head's, at scale 1.0");
        // The row's own waits: (a) the mob 10 ticks after the cast; both read after the second burst's second shot.
        List<String> a = steps("BL3RA");
        int cast = a.indexOf("USE ");
        int mob = indexOfPrefix(a, "CMD summon zombie ~6 ~ ~-2");
        assertEquals(10, BlazeLanternGateArithmeticTest.ticksBetween(a, cast, mob), "standing 10 ticks before the mob");
        assertTrue(BlazeLanternGateArithmeticTest.ticksBetween(a, mob, a.indexOf("PROBE_SUMMON 4")) >= 1 + 54,
                "case a read after A + 54");
        List<String> b = steps("BL3RB");
        assertTrue(b.indexOf("USE ") > indexOfPrefix(b, "CMD summon zombie ~6 ~ ~-2"), "case b: the mob before the cast");
        assertTrue(BlazeLanternGateArithmeticTest.ticksBetween(b, b.indexOf("USE "), b.indexOf("PROBE_SUMMON 4")) >= 55,
                "case b read after U + 55");
    }

    private static int indexOfPrefix(List<String> st, String prefix) {
        for (int i = 0; i < st.size(); i++) if (st.get(i).startsWith(prefix)) return i;
        throw new AssertionError("no step " + prefix);
    }

    // ---- BW1 and MG1 ----

    /** The pool's reading 100 -> 100 - cost + one tick of regen, through the real {@link ResourcePool}. */
    private static String spent(double cost) {
        AtomicLong tick = new AtomicLong(1000);
        ResourcePool pool = new ResourcePool(tick::get, 100.0, 100.0 / (100 * 20));
        UUID him = UUID.randomUUID();
        pool.setCurrent(him, "mana", 100);
        tick.incrementAndGet();
        double before = pool.current(him, "mana");
        tick.incrementAndGet();
        assertTrue(pool.tryConsume(him, "mana", cost));
        tick.incrementAndGet();
        return f(before) + " -> " + f(pool.current(him, "mana"));
    }

    @Test
    void bw1_theWhistleAt20s_theSecondPress20Later() {
        assertEquals(400, BlazeLanternGateArithmeticTest.cooldown("bone_whistle"));
        assertEquals("Cooldown: 20.0s", "Cooldown: %.1fs".formatted(BlazeLanternGateArithmeticTest.cooldown("bone_whistle") / 20.0));
        List<String> st = steps("BW1");
        List<Integer> uses = BlazeLanternGateArithmeticTest.indexes(st, "USE ");
        int apart = BlazeLanternGateArithmeticTest.ticksBetween(st, uses.get(0), uses.get(1));
        assertEquals(20, apart);
        assertEquals("On cooldown for 19.0s", "On cooldown for %.1fs".formatted(
                (BlazeLanternGateArithmeticTest.cooldown("bone_whistle") - apart) / 20.0));
        assertEquals("100.000 -> 60.050", spent(40), "40 spent, one tick of regen");
    }

    @Test
    void mg1_theGolemAtScore120_theManaAndTheRefusedSecondPress() {
        SummonStore.Summon s = SummonStore.Summon.cast(new UUID(1, 1), "mini_golem_seeds", new UUID(1, 2), golem(), SCORE,
                "kinetic");
        assertEquals("384.000", f(s.health()), "SUMMON spawn health=, SUMMONPROBE 384.000/384.000");
        assertEquals("60.000", f(s.damage()), "SUMMON spawn damage=, every melee SUMMON hit sent=");
        assertEquals("0.500", f(golem().scale().getAsDouble()), "SUMMONPROBE scale=");
        assertEquals("iron_golem", golem().entity(), "SUMMONPROBE entity=");
        assertEquals("100.000 -> 55.050", spent(45), "45 spent, one tick of regen");
        List<String> st = steps("MG1");
        List<Integer> uses = BlazeLanternGateArithmeticTest.indexes(st, "USE ");
        int apart = BlazeLanternGateArithmeticTest.ticksBetween(st, uses.get(0), uses.get(1));
        assertEquals(20, apart);
        assertEquals("On cooldown for 19.0s", "On cooldown for %.1fs".formatted(
                (BlazeLanternGateArithmeticTest.cooldown("mini_golem_seeds") - apart) / 20.0));
        assertTrue(Math.sqrt(GOLEM_BIRTH.distanceSquared(HIM)) <= 4.0, "born within the probe's 4 of him");
    }

    // ---- MG4: SCREEN ----

    /** The tolerance on the screening point: ARRIVE (it stands within 1.0) + a block's half-diagonal (the pathfinder's node). */
    static final double SCREEN_TOLERANCE = 2.0;

    @Test
    void mg4_screen_thePoint_theBolts_theHealth() {
        Vec3 threat = new Vec3(16, 0, 0);
        assertEquals(SummonVanguard.Stance.SCREEN, SummonVanguard.stance(v(), HIM,
                Optional.of(new SummonVanguard.Target(new UUID(4, 1), threat, false)), SummonVanguard.Stance.IDLE,
                Optional.empty()), "16 of him: beyond 12");
        Vec3 point = SummonVanguard.screenPoint(v(), HIM, threat);
        assertEquals(new Vec3(6, 0, 0), point, "min(6, 16 / 2) toward it, level");
        double tol = SummonVanguard.ARRIVE + Math.sqrt(0.5);
        assertEquals("1.707", f(tol));
        assertTrue(tol <= SCREEN_TOLERANCE, "the stated tolerance covers ARRIVE and a node's offset");
        assertTrue(6 + SCREEN_TOLERANCE <= v().guardRadius(), "anywhere in the tolerance is within the guard radius 8");
        // The guard takes it: targeting him, within the threat radius 20 of him.
        SummonGuard.Decision d = SummonGuard.decide(SummonVanguard.guardView(golem()), HIM, GOLEM_BIRTH, Optional.empty(),
                Optional.empty(), List.of(new SummonGuard.Candidate(new UUID(4, 1), MobHostility.Side.MOB, threat, true,
                        OptionalLong.empty(), true)), 1000);
        assertEquals("acquired:targeting", d.reason());
        // Bolts: the first at A (in range of it where it was born: 16.125 <= 20), then 60 apart, on alternate ticks.
        assertTrue(Math.sqrt(GOLEM_BIRTH.distanceSquared(threat)) <= v().boltRange());
        List<Long> bolts = new ArrayList<>();
        long last = SummonVanguard.NEVER;
        long m = 2000;
        for (long t = m; t <= m + 150; t += 2) {
            if (SummonVanguard.bolt(v(), SummonVanguard.Stance.SCREEN, 10, true, last, t)) {
                bolts.add(t);
                last = t;
            }
        }
        assertEquals(List.of(m, m + 60, m + 120), bolts, "A, A + 60, A + 120 before the read at M + 150");
        // The read at M + 150 (the file's waits): the third bolt (<= M + 121) has landed (a bolt flies at most 17
        // ticks), the fourth (>= M + 180) has not left.
        List<String> st = steps("MG4");
        int read = st.indexOf("PROBE m4 24");
        assertEquals(150, BlazeLanternGateArithmeticTest.ticksBetween(st, st.indexOf("MOB_TARGET m4"), read));
        assertTrue(121 + v().boltLifetimeTicks() < 150 && 180 > 150);
        double hp = MobScaling.maxHealth(200, false, false, 100);
        SummonStore.Summon s = SummonStore.Summon.cast(new UUID(1, 1), "mini_golem_seeds", new UUID(1, 2), golem(), SCORE,
                "kinetic");
        assertEquals("1000.000", f(hp), "m4: vanilla 200 x 5 at gs 100");
        assertEquals("30.000", f(SummonVanguard.boltAmount(v(), s)), "every bolt's SUMMON hit sent=");
        assertEquals("25.000", f(SummonVanguard.boltAuthored(v(), golem())), "its authored=");
        assertEquals("910.000", f(hp - 3 * SummonVanguard.boltAmount(v(), s)), "PROBE m4 customHP= at M + 150");
        assertFalse(SummonVanguard.melee(v(), SummonVanguard.Stance.SCREEN, 0.5, SummonVanguard.NEVER, 0), "no melee");
    }

    // ---- MG5: CHARGE ----

    @Test
    void mg5_charge_theHits_theKnockUp() {
        Vec3 threat = new Vec3(8, 0, 0);
        assertEquals(SummonVanguard.Stance.CHARGE, SummonVanguard.stance(v(), HIM,
                Optional.of(new SummonVanguard.Target(new UUID(5, 1), threat, false)), SummonVanguard.Stance.IDLE,
                Optional.empty()), "8 of him: inside 12");
        assertEquals("8.000", f(Math.sqrt(threat.distanceSquared(HIM))), "SUMMON stance dist_him=");
        assertEquals("0.400", f(v().knockUp()), "SUMMON knockup strength=");
        List<Long> hits = new ArrayList<>();
        long last = SummonVanguard.NEVER;
        for (long t = 3000; t <= 3060; t += 2) {
            if (SummonVanguard.melee(v(), SummonVanguard.Stance.CHARGE, 1.5, last, t)) {
                hits.add(t);
                last = t;
            }
        }
        assertEquals(List.of(3000L, 3020L, 3040L, 3060L), hits, "20 apart once in reach");
        assertFalse(SummonVanguard.bolt(v(), SummonVanguard.Stance.CHARGE, 8, true, SummonVanguard.NEVER, 0), "no bolt");
        double hp = MobScaling.maxHealth(200, false, false, 100);
        for (int k = 0; k <= 6; k++) assertEquals(f(1000 - 60.0 * k), f(hp - 60.0 * k), "1000 - 60 x hits, k = " + k);
    }

    // ---- MG6, MG7 ----

    @Test
    void mg6_neverATarget_mg7_hisOrderCharges() {
        SummonGuard.Decision six = SummonGuard.decide(SummonVanguard.guardView(golem()), HIM, GOLEM_BIRTH, Optional.empty(),
                Optional.empty(), List.of(new SummonGuard.Candidate(new UUID(6, 1), MobHostility.Side.MOB, new Vec3(6, 0, 3),
                        true, OptionalLong.empty(), false)), 1000);
        assertEquals(Optional.empty(), six.target(), "BEN 6. A: neither hurt nor targets him");
        assertEquals(SummonGuard.Change.NONE, six.change(), "no SUMMON target line");
        UUID m7 = new UUID(7, 1);
        SummonGuard.Decision seven = SummonGuard.decide(SummonVanguard.guardView(golem()), HIM, GOLEM_BIRTH, Optional.of(m7),
                Optional.empty(), List.of(new SummonGuard.Candidate(m7, MobHostility.Side.MOB, new Vec3(15, 0, 0), true,
                        OptionalLong.empty(), false)), 1000);
        assertEquals("acquired:directed", seven.reason());
        assertEquals(SummonVanguard.Stance.CHARGE, SummonVanguard.stance(v(), HIM,
                Optional.of(new SummonVanguard.Target(m7, new Vec3(15, 0, 0), true)), SummonVanguard.Stance.IDLE,
                Optional.empty()), "his order: a charge beyond 12");
        assertTrue(15 < 16 - 0.999, "aim's reach 16 with a block of margin (the lint's PROBE_REACH)");
    }

    // ---- MG8: RULING D ----

    /**
     * MG8 (ruling D; Ben: "1. Yes, no item drops"): one hit by selector from a NoAI zombie with attack_damage 80, priced as
     * the wolf's wound was (READ: onSummonDamaged, SummonHitPrice.of(melee=true) = the dealer's seeded attack), on the
     * golem's 384 with defence 0: its customHP reaches 0, the real death that runs the loot table. Removed as
     * {@code cause=death} (onSummonBodyDeath), never {@code killed} (that is /kill's, which no death follows).
     */
    @Test
    void mg8_oneHitKillsTheGolem_aRealDeath_insideThePad() {
        double hit = SummonHitPrice.of(true, MobScaling.attackDamage(MeleeSeed.attack(80.0, List.of()).attack(), false,
                true, 100), 1.0, null);
        assertEquals("400.000", f(hit));
        SummonStore.Summon g = SummonStore.Summon.cast(new UUID(1, 1), "mini_golem_seeds", new UUID(1, 2), golem(), SCORE,
                "kinetic");
        CombatantStats stats = new CombatantStats();
        stats.register(g.body(), g.health(), false);
        stats.damage(g.body(), hit, UUID.randomUUID(), false);
        assertEquals("0.000/384.000", f(stats.current(g.body())) + "/" + f(stats.max(g.body())), "one hit: dead");
        assertEquals("death", io.github.butterflysmp.rpg.core.summon.SummonRemoval.DEATH.token());
        // At G = (20, 0): the golem's selector (distance ..8) and the item read (12) wholly inside the interior.
        assertTrue(20 - 12 >= -2 && 20 + 12 <= 45 && 12 <= 13, "x 8..32, z -12..12 inside x -2..45, z -13..13");
        List<String> st = steps("MG8");
        assertEquals(10, BlazeLanternGateArithmeticTest.ticksBetween(st, indexOfPrefix(st, "CMD damage "),
                st.lastIndexOf("PROBE_SUMMON 8")), "read 10 ticks after the hit");
    }

    // ---- SAFETY ----

    @Test
    void safety_everyTermExecuted_theSumIs0() {
        assertFalse(MobHostility.harms(MobHostility.Side.SUMMON, MobHostility.Side.PLAYER, false, false, false, null),
                "his summon's hit on him: refused");
        assertTrue(MobHostility.refusedSummonCell(MobHostility.Side.SUMMON, MobHostility.Side.PLAYER),
                "a bolt PASSES THROUGH him");
        assertEquals("0.000", f(MobScaling.attackDamage(MeleeSeed.attack(0.0, List.of()).attack(), false, true, 100)),
                "every AI threat and trigger: attack_damage 0, seeded at 0.000");
        double contact = 0.3 + (Math.sqrt(2.04f) - 0.6f) + 0.3;
        assertEquals("1.428", f(contact));
        assertTrue(3.0 > contact && 8.0 > contact && 16.0 > contact, "TB3RR's at 3, MG5's at 8, MG4's at 16: none in contact");
        double sum = 0.0;   // S-1: no step deals him damage (CommandTest); S-2: no wound; S-3: the pad's score, 120
        assertEquals("0.000", f(sum));
    }

    // ---- THE REACH ----

    @Test
    void theReach_theVoidCoversItInXAndZ() {
        // The golem's box over every row: within its guard radius of him (x, z -8..8), and to MG7's mob at 15 east (its
        // charge); a bolt flies bolt_range 20 from it. The Blaze's (BL3R): within 4 of him, range 24.
        int g = (int) v().guardRadius(), r = (int) v().boltRange();
        int[] golemReach = {-g - r, 15 + r, -g - r, g + r};
        assertEquals(List.of(-28, 35, -28, 28), List.of(golemReach[0], golemReach[1], golemReach[2], golemReach[3]));
        // FROZEN 2026-12-19: the Blaze's range when this gate ran, 24, a frozen literal. The shipped file now reads 35 (Ben:
        // "change the range of the blaze lanterns 3 shot burst attack to 35 blocks"); this gate's reach is not re-derived.
        int br = 24;
        int[] blazeReach = {-4 - br, 4 + br, -4 - br, 4 + br};
        assertEquals(List.of(-28, 28, -28, 28), List.of(blazeReach[0], blazeReach[1], blazeReach[2], blazeReach[3]));
        var box = SelfTestVoid.parse("-28 -28 48 28 -8 8").orElseThrow();
        for (int[] reach : List.of(golemReach, blazeReach)) {
            assertTrue(box.x1() <= reach[0] && box.x2() >= reach[1] && box.z1() <= reach[2] && box.z2() >= reach[3]);
        }
        assertTrue(SelfTestVoid.parse("-28 -28 48 28 -9 8").isEmpty(), "control: the tool refuses a dy past 8");
    }
}
