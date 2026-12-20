package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.accessory.BlinkCharges;
import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.mob.MeleeSeed;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-tomes-2's figures, EXECUTED (the seat's brief of 2026-12-01: "a prediction estimated instead of executed is the
 * defect"): TB3R's charges through the real {@link BlinkCharges}, TH6cR's before= bound from the row's OWN steps, TB5R's
 * mana through the real {@link ResourcePool}, SAFETY, and every reach. On the SHIPPED content.
 */
class TomesGate2ArithmeticTest {

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    private static List<String> steps(String gate, String row) {
        ScenarioLoader.Loaded l = ScenarioLoader.load(path -> TomesGate2ArithmeticTest.class.getClassLoader()
                .getResourceAsStream(path));
        return l.gates().get(gate).stream().filter(s -> s.row().equals(row)).findFirst().orElseThrow().steps().stream()
                .map(st -> st.verb() + " " + st.arg()).toList();
    }

    // ---- TB3R ----

    /** Blink III's tooltip (HELD after the table) and the two replies, through feedbackFor's own EnchantEffectLine.of. */
    @Test
    void tb3R_theHeldLine_atBlinkIII_andTheReplies() {
        AccessoryDefinition tome = ManaNecklaceContentTestAccess.shippedAccessory("blink_tome");
        // The frozen gate row predicted the lines before the seat's T1 to T4 and O3 (2026-12-12): the block's lines gold,
        // the modifiers' own lines, "Mage class accessory" and "Rare Accessory". The gate is not edited; the code now prints:
        assertEquals(List.of("\"Blink III\" [yellow]", "\"\" []", "\"Blink Passive\" [gold, yellow]",
                        "\"When a hostile mob targeting you comes within 5 blocks,\" [gray]",
                        "\"you teleport up to 16 blocks to safety and turn invisible for 6s.\" [gray]",
                        "\"Casting or attacking ends the invisibility.\" [gray]", "\"Cooldown: 60.0s | Charges: 3\" [dark_gray]",
                        "\"\" []", "\"Rare Artifact\" [blue]"),   // 2026-12-20, Artifacts: was "Rare Mage Tome"
                TomesGateArithmeticTest.styled(AccessoryLore.build(tome, TomesGateArithmeticTest.at(tome.enchants(), 3, 0, 0),
                        TomesGateArithmeticTest.r())));
        var blink = TomesGateArithmeticTest.r().find("blink").orElseThrow();
        GearClass line = io.github.butterflysmp.rpg.paper.menu.AccessoryTable.lineClass(GearClass.ACCESSORY, blink);
        assertEquals("Blink is now II for 910 XP. (2 charges, each back 60s after use)",
                "Blink is now II for 910 XP." + EnchantEffectLine.of(blink, 2, line, id -> java.util.Optional.empty()));
        assertEquals("Blink is now III for 2920 XP. (3 charges, each back 60s after use)",
                "Blink is now III for 2920 XP." + EnchantEffectLine.of(blink, 3, line, id -> java.util.Optional.empty()));
    }

    /**
     * B2 at level III, through the real state machine, at the row's own spacing: three spends, each after the last blink
     * ended (the row puts at least 140 ticks between triggers, at most 140 + a 40-tick kill settle); a fourth trigger with
     * no charge; nothing triggers until the fifth, after both waits; ONE charge back at B1 + 1200, the next at B1 + 2400.
     * Run at both spacings, so no prediction depends on the settle.
     */
    @Test
    void tb3R_threeThenRefused_thenOneAtATime() {
        int max = 3;
        int recharge = 1200;
        for (int gap : new int[] {140, 180}) {
            long b1 = 10_000;
            BlinkCharges.State s = BlinkCharges.fresh(max);
            List<String> after = new java.util.ArrayList<>();
            for (int k = 0; k < 3; k++) {
                long b = b1 + (long) k * gap;
                s = BlinkCharges.settle(s, max, recharge, b).state();
                assertTrue(s.charges() >= 1, "a charge for blink " + (k + 1));
                s = BlinkCharges.spend(s, max, recharge, b);
                after.add(s.charges() + "/" + max);
            }
            assertEquals(List.of("2/3", "1/3", "0/3"), after, "the three BLINK lines' charges=");
            assertEquals(b1 + recharge, s.rechargeEnd(), "ONE recharge, started by the first spend");
            long fourth = b1 + 3L * gap;
            assertEquals(0, BlinkCharges.settle(s, max, recharge, fourth).state().charges(), "the fourth: refused");
            BlinkCharges.Settled at1200 = BlinkCharges.settle(s, max, recharge, b1 + recharge + 5);
            assertEquals(List.of(b1 + recharge), at1200.returnedAt(), "ONE charge back, stamped B1 + 1200");
            assertEquals(1, at1200.state().charges());
            BlinkCharges.Settled at2400 = BlinkCharges.settle(at1200.state(), max, recharge, b1 + 2 * recharge + 5);
            assertEquals(List.of(b1 + 2L * recharge), at2400.returnedAt(), "the second, stamped B1 + 2400");
            assertEquals(2, at2400.state().charges());
            assertEquals(b1 + 3L * recharge, at2400.state().rechargeEnd(), "the third runs, after the row");
            BlinkCharges.State fifth = BlinkCharges.spend(at2400.state(), max, recharge, b1 + 2 * recharge + 30);
            assertEquals("1/3", fifth.charges() + "/" + max, "the fifth blink's charges=");
            assertEquals(b1 + 3L * recharge, fifth.rechargeEnd(), "no new recharge starts: one already runs");
        }
    }

    // ---- TH6cR: THE BOUND, COMPUTED ----

    /** READ: the reconcile pass (5 ticks) applies a max raise and starts the pulse; regen pays 0.2 every 20 ticks. */
    static final int RECONCILE = 5;
    static final int REGEN_PERIOD = 20;
    static final double PAYMENT = 0.2;

    /** The payments that can land in [the max raise, the fire] given its possible lengths; an inclusive window. */
    static int[] payments(int minTicks, int maxTicks) {
        return new int[] {Math.floorDiv(minTicks, REGEN_PERIOD), Math.floorDiv(maxTicks, REGEN_PERIOD) + 1};
    }

    /** The waits between two steps of a row (the steps excluded), and the kills between them (each settles 0 to 40). */
    static int[] waitsAndKills(List<String> st, String from, String to) {
        int a = st.indexOf(from);
        int b = st.indexOf(to);
        assertTrue(a >= 0 && b > a, from + " before " + to);
        int waits = 0;
        int kills = 0;
        for (String s : st.subList(a + 1, b)) {
            if (s.startsWith("WAIT ")) waits += Integer.parseInt(s.substring(5).trim());
            if (s.startsWith("CMD kill ")) kills++;
        }
        return new int[] {waits, kills};
    }

    /** before= after a max raise to {@code max} from 100, for a fire one interval after the pulse's start. */
    static double[] beforeBound(int waits, int kills, int interval, double max) {
        int min = waits + interval - RECONCILE;                        // raise applied late, pulse started at once
        int maxT = waits + kills * SelfTestStaging.SETTLE_CAP_TICKS + interval + RECONCILE;   // raise at once, pulse late
        int[] n = payments(min, maxT);
        return new double[] {Math.min(max, 100 + n[0] * PAYMENT), Math.min(max, 100 + n[1] * PAYMENT)};
    }

    @Test
    void th6cR_theBound_fromTheRowsOwnSteps() {
        List<String> st = steps("tomes-2", "TH6cR");
        int[] wk = waitsAndKills(st, "CMD rpg playerxp set @s 5 levels", "ACCESSORY equip 0");
        assertEquals(0, wk[0], "the raise in the equip's own tick");
        assertEquals(0, wk[1], "no settling kill inside the window");
        double[] b = beforeBound(wk[0], wk[1], 240, 120);
        assertEquals("102.200 .. 102.600", f(b[0]) + " .. " + f(b[1]), "before= (11 to 13 payments of 0.2)");
        assertTrue(b[1] + 15 <= 120, "Refund's 15 never caps at 120 inside the bound");
        assertEquals("117.200 .. 117.600", f(b[0] + 15) + " .. " + f(b[1] + 15), "after=");
    }

    /**
     * The FROZEN rows' readings against the bound computed the same way (their own steps, a kill settling 0 to 40): TH4
     * read 87.200, TH5 102.400, TH6c 103.000. All three inside, so none of the three readings rested on luck; TH6c's
     * FAIL was its estimated range, not the code.
     */
    @Test
    void theFrozenReadings_lieInsideTheirComputedBounds() {
        // TH5: raised to 9 (max 140), the wolf hit and killed, then the tome; the fire one interval of 180 after T0.
        List<String> th5 = steps("tomes", "TH5");
        int[] w5 = waitsAndKills(th5, "CMD rpg playerxp set @s 9 levels", "ACCESSORY equip 0");
        double[] b5 = beforeBound(w5[0], w5[1], 180, 140);
        assertTrue(b5[0] <= 102.4 + 1e-9 && 102.4 <= b5[1] + 1e-9, "TH5 102.400 in " + f(b5[0]) + " .. " + f(b5[1]));
        // TH6c: raised to 5, the wolf hit and killed, then the tome; 240.
        List<String> th6c = steps("tomes", "TH6c");
        int[] w6 = waitsAndKills(th6c, "CMD rpg playerxp set @s 5 levels", "ACCESSORY equip 0");
        double[] b6 = beforeBound(w6[0], w6[1], 240, 120);
        assertTrue(b6[0] <= 103.0 + 1e-9 && 103.0 <= b6[1] + 1e-9, "TH6c 103.000 in " + f(b6[0]) + " .. " + f(b6[1]));
        assertFalse(103.0 <= 102.6, "control: outside the range GATE-tomes wrote");
        // TH4: wounded to 85 at E + 10 (payments start at once: he is already below his max); fire at T0 + 240.
        List<String> th4 = steps("tomes", "TH4");
        int[] w4 = waitsAndKills(th4, "ACCESSORY equip 0", "CMD rpg damage 15");
        int[] n4 = payments(240 - w4[0], 240 + RECONCILE - w4[0]);
        double lo = 85 + n4[0] * PAYMENT;
        double hi = 85 + n4[1] * PAYMENT;
        assertTrue(lo <= 87.2 + 1e-9 && 87.2 <= hi + 1e-9, "TH4 87.200 in " + f(lo) + " .. " + f(hi));
    }

    // ---- TB5R: THE MANA, THROUGH THE REAL POOL ----

    /** READ: max 100, regen 100 / (100 x 20) = 0.05 a tick, lazily on the server tick (RpgPlugin, ResourcePool). */
    @Test
    void tb5R_theMana_onEachPress_andOnTheMove() {
        AtomicLong tick = new AtomicLong(1000);
        ResourcePool pool = new ResourcePool(tick::get, 100.0, 100.0 / (100 * 20));
        UUID him = UUID.randomUUID();
        // The refused press: set 0, a tick, the read, the press (refused), a tick, the read.
        pool.setCurrent(him, "mana", 0);
        tick.incrementAndGet();
        double before = pool.current(him, "mana");
        assertFalse(pool.tryConsume(him, "mana", 80), "Smolder refused at 0.050");
        tick.incrementAndGet();
        assertEquals("0.050 -> 0.100", f(before) + " -> " + f(pool.current(him, "mana")), "0 spent: one tick of regen");
        // The whistle: refill, a tick, the read, the press (40), a tick, the read.
        pool.setCurrent(him, "mana", 100);
        tick.incrementAndGet();
        before = pool.current(him, "mana");
        assertTrue(pool.tryConsume(him, "mana", 40));
        tick.incrementAndGet();
        assertEquals("100.000 -> 60.050", f(before) + " -> " + f(pool.current(him, "mana")), "40 spent");
        // The move: refill, the read, return, 2 ticks, the teleport, 1 tick, the read.
        pool.setCurrent(him, "mana", 100);
        double atRefill = pool.current(him, "mana");
        tick.addAndGet(3);
        double atG = pool.current(him, "mana");
        assertEquals("100.000 -> 100.000", f(atRefill) + " -> " + f(atG), "0 spent on the move (and full: no regen)");
        // The accepted Smolder at G: the read, the press (80), a tick, the read.
        assertTrue(pool.tryConsume(him, "mana", 80));
        tick.incrementAndGet();
        assertEquals("20.050", f(pool.current(him, "mana")), "80 spent, then one tick of regen");
    }

    // ---- SAFETY: 0.000 ----

    @Test
    void safety_noWound_theTriggersCannotReachOrDeal() {
        double contact = 0.3 + (Math.sqrt(2.04f) - 0.6f) + 0.3;
        assertEquals("1.428", f(contact));
        assertTrue(3.0 > contact, "every trigger stands 3 east of him");
        assertEquals("0.000", f(MobScaling.attackDamage(MeleeSeed.attack(0.0, List.of()).attack(), false, true, 100)));
    }

    // ---- THE REACHES AND THE LANDING ----

    @Test
    void areaReach_andTheLanding() {
        double smolder = TomesGateArithmeticTest.content("abilities/smolder.yml").getDouble("cast.radius");
        double pulse = TomesGateArithmeticTest.content("enchants/radiant_pulse.yml").getDouble("radiant_pulse.radius");
        double trigger = TomesGateArithmeticTest.content("enchants/blink.yml").getDouble("blink.trigger_radius");
        assertTrue(TomesGateArithmeticTest.insideBothBoxes(10, 0, smolder), "TB5R's Smolder at G");
        assertTrue(TomesGateArithmeticTest.insideBothBoxes(10, 0, pulse), "TH6cR's pulse at G");
        assertTrue(TomesGateArithmeticTest.insideBothBoxes(20, 0, trigger), "every trigger, at (20, 0)");
        assertTrue(Math.hypot(23 - 10, 0) > smolder, "TB5R's trigger at (23, 0) is outside Smolder's rings at G");
        Blinks.Search s = Blinks.search(TomesGateArithmeticTest.atRange(16), TomesGateArithmeticTest.FROM,
                TomesGateArithmeticTest.PROVED, List.of(TomesGateArithmeticTest.TRIGGER));
        assertEquals(662, s.safe().size(), "every blink of tomes-2 is from (20, 0) with its trigger at (23, 0), range 16");
        assertTrue(s.safe().stream().allMatch(sp -> SelfTestPadShape.inInterior(sp.x(), sp.z()) && sp.y() == 1),
                "every spot on the interior's floor");
    }
}
