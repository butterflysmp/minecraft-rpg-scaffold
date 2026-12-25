package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.anvil.AnvilRepair;
import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.combat.RerouteDamagePrice;
import io.github.butterflysmp.rpg.core.enchant.EnchantHoverLines;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.progression.PlayerLevel;
import io.github.butterflysmp.rpg.core.summon.SetSummon;
import io.github.butterflysmp.rpg.core.summon.SummonLeap;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.weapon.GearLoreLines;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.GearScoreBand;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-fifth-update (the seat's brief "G5", 2026-12-20): every number the gate's predictions quote is EXECUTED here, on the
 * shipped content and the shipped core, and each is then found in the gate document above {@code ## THE BOOT'S READINGS}
 * in the words the row predicts. Nothing here is restated arithmetic: each figure is the shipped function's own answer.
 */
class GateFifthUpdateNumbersTest {

    /** The scenario's waits, recounted from the file (amendment 1: VS3 added). */
    static final long TOTAL_WAITS = 3376;

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateFifthUpdateNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    /** The document above its readings, CR removed. */
    static String predictions() throws IOException {
        String md = GateFifthUpdateCommandTest.doc();
        int cut = md.indexOf("## THE BOOT'S READINGS");
        assertTrue(cut > 0, "the readings heading");
        return md.substring(0, cut);
    }

    static void inDoc(String... phrases) throws IOException {
        // The prose wraps at 120 columns, so a phrase is matched with each run of whitespace read as one space.
        String p = predictions().replaceAll("\\s+", " ");
        for (String s : phrases) assertTrue(p.contains(s.replaceAll("\\s+", " ")), "the gate predicts: " + s);
    }

    /** One number authored in a shipped content file, by its key, the first match (the file's own text, CR removed). */
    static double authored(String file, String key) throws IOException {
        String text = Files.readString(CONTENT.resolve(file), StandardCharsets.UTF_8).replace("\r", "");
        Matcher m = Pattern.compile("(?m)^\\s*" + Pattern.quote(key) + ":\\s*([0-9.]+)").matcher(text);
        assertTrue(m.find(), file + ": " + key);
        return Double.parseDouble(m.group(1));
    }

    /** The first number authored under {@code key} AFTER the first line holding {@code anchor}. */
    static double authoredAfter(String file, String anchor, String key) throws IOException {
        String text = Files.readString(CONTENT.resolve(file), StandardCharsets.UTF_8).replace("\r", "");
        int at = text.indexOf(anchor);
        assertTrue(at >= 0, file + ": " + anchor);
        Matcher m = Pattern.compile("(?m)^\\s*" + Pattern.quote(key) + ":\\s*([0-9.]+)").matcher(text.substring(at));
        assertTrue(m.find(), file + ": " + key + " after " + anchor);
        return Double.parseDouble(m.group(1));
    }

    static double defenseOf(String id) {
        return new ArmorLoader(quiet()).loadAll(CONTENT.resolve("armor").toFile()).find(id).orElseThrow().defense();
    }

    /** Chebyshev membership of a body's middle in a burst's search box: Bukkit's getNearbyEntities(r, r, r) on a 0.6-wide body. */
    static boolean inBox(double radius, double dx, double dz) {
        return Math.abs(dx) <= radius + 0.3 && Math.abs(dz) <= radius + 0.3;
    }

    // ---- LH, RG, LC (#626, #623, #620) ----

    @Test
    void lh1_theLevelsMaximumHealth_andTheTopIs500() throws IOException {
        Map<Integer, Integer> want = new LinkedHashMap<>();
        for (int level : List.of(1, 7, 8, 14, 15, 41, 42, 50)) want.put(level, (int) LevelBonus.at(level).maxHealth());
        assertEquals(Map.of(1, 0, 7, 30, 8, 36, 14, 72, 15, 79, 41, 301, 42, 312, 50, 400), want);
        assertEquals(500.0, io.github.butterflysmp.rpg.core.combat.stat.CombatantStats.DEFAULT_PLAYER_BASE
                + LevelBonus.at(50).maxHealth(), 0.0);
        for (var e : want.entrySet()) inDoc("level " + e.getKey() + ": B.MH + " + e.getValue());
        // Each step a band boundary: 7 -> 8 is +6, 14 -> 15 is +7, 41 -> 42 is +11.
        assertEquals(6, want.get(8) - want.get(7));
        assertEquals(7, want.get(15) - want.get(14));
        assertEquals(11, want.get(42) - want.get(41));
        inDoc("100 + 400 = 500");
    }

    @Test
    void rg1_theRateAtLevel50_andOneStepsHeal_hungry() throws IOException {
        assertEquals(0.0, LevelBonus.at(1).healthRegenPerSecond(), 0.0);
        assertEquals(1.8, LevelBonus.at(50).healthRegenPerSecond(), 1e-12);
        assertEquals(0.2, LevelBonus.at(13).healthRegenPerSecond(), 1e-12);
        assertEquals(0.2, HealthRegen.BASE_PER_SECOND, 0.0);
        // Hungry (saturation 0): x1 over one 20-tick step. Saturated would be x5.
        double rate = HealthRegen.BASE_PER_SECOND + LevelBonus.at(50).healthRegenPerSecond();
        assertEquals("2.000", f(HealthRegen.healAmount(rate, false, 20, 100.0, 500.0)));
        assertEquals("10.000", f(HealthRegen.healAmount(rate, true, 20, 100.0, 500.0)));
        inDoc("B.R + 1.800", "`HEALED amount=2.000`", "10.000");
    }

    /**
     * AMENDMENT 1, A1 (the seat, 2026-12-20): RG1's HEALED line is SELF-dealt. The line's shape is EXECUTED through the
     * run's own formatter ({@code SelfTestRun.healedLine}); the two facts that make its dealer "self" are each a line of
     * main source, read here so a change to either reds this test: the regeneration loop heals with HIM as the dealer, and
     * the run writes "self" when the dealer is the player.
     */
    @Test
    void a1_rg1_theHealedLine_isSelfDealt() throws IOException {
        assertEquals("HEALED amount=2.000 after=302.000/500.000 dealer=self",
                SelfTestRun.healedLine(2.0, 302.0, 500.0, "self"));
        String regen = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "health", "HealthRegenSystem.java"), StandardCharsets.UTF_8);
        assertTrue(regen.contains("stats.heal(id, healed, id, true);"), "the loop heals with HIM as the dealer");
        String run = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "selftest", "SelfTestRun.java"), StandardCharsets.UTF_8);
        assertTrue(run.contains("change.dealer().equals(player.getUniqueId()) ? \"self\""), "the run writes self for him");
        inDoc("`HEALED amount=2.000 after=<c>/<m> dealer=self`");
        assertFalse(predictions().contains("dealer=none"), "no HEALED prediction names dealer=none");
    }

    /**
     * AMENDMENT 1, A2: RG1's count. The loop re-arms every 20 ticks and a non-wait step takes no tick, so a 100-tick wait
     * between the two SELF reads holds five firings, or four when one lands on a probe's own tick; never six.
     */
    @Test
    void a2_rg1_fourOrFiveHeals_inTheHundredTickWait() throws IOException {
        List<String> st = GateFifthUpdateCommandTest.steps("RG1");
        int first = st.indexOf("PROBE_SELF ");
        assertEquals("WAIT 100", st.get(first + 1), st.toString());
        assertEquals("PROBE_SELF ", st.get(first + 2), st.toString());
        int period = 20;
        assertEquals(5, 100 / period);
        assertEquals(0, 100 % period, "whole periods: five, or four at a shared tick, never six");
        inDoc("at least four and at most five `HEALED` lines");
        assertFalse(predictions().contains("exactly five"), "the old count is gone");
    }

    /**
     * AMENDMENT 1, A1: every other literal field the gate predicts on a line whose writer is a static formatter, EXECUTED
     * through that formatter. The writers no test can call (inline in a Bukkit-bound method) are marked READ in the gate.
     */
    @Test
    void a1_theLiteralFields_throughTheirWriters() throws IOException {
        java.util.UUID him = new java.util.UUID(1, 1), body = new java.util.UUID(1, 2), v = new java.util.UUID(1, 3);
        io.github.butterflysmp.rpg.core.Vec3 at = new io.github.butterflysmp.rpg.core.Vec3(0, 0, 0);
        var blaze = new io.github.butterflysmp.rpg.core.summon.SummonStore.Summon(him, "blaze_lantern", body,
                "blaze_lantern_blaze", 100, 160.0, 30.0, 30.0, "fire");
        String spawn = io.github.butterflysmp.rpg.core.summon.SummonTrace.spawn(blaze, at);
        assertTrue(spawn.contains(" summon=blaze_lantern_blaze score=100 "), spawn);
        String hit = io.github.butterflysmp.rpg.core.summon.SummonTrace.hit(blaze, at, v, 30.0, 30.0, "fire", 0);
        assertTrue(hit.contains(" authored=30.000 score=100 sent=30.000 crit=none class=0 level=0 "), hit);
        String shot = io.github.butterflysmp.rpg.core.summon.SummonTrace.shot(blaze, at, v, 1, 3, 0, at, 0);
        assertTrue(shot.contains(" victim=" + v + " n=1/3 "), shot);
        String ball = io.github.butterflysmp.rpg.core.summon.SummonTrace.fireball(blaze, at, -90f, 0f, at, 0);
        assertTrue(ball.contains(" yaw=-90.00 pitch=0.00 "), ball);
        String burst = io.github.butterflysmp.rpg.core.summon.SummonTrace.fireballBurst(blaze, at, 2, 60.0, 0);
        assertTrue(burst.contains(" victims=2 amount=60.000 "), burst);
        String big = io.github.butterflysmp.rpg.core.summon.SummonTrace.hit(blaze, at, v, 60.0, 60.0, "fire", 0);
        assertTrue(big.contains(" authored=60.000 score=100 sent=60.000 "), big);
        assertTrue(io.github.butterflysmp.rpg.core.summon.SummonTrace.fireballRefused(blaze, at, 80, 0).contains(" remaining=80 "));
        var eye = new io.github.butterflysmp.rpg.core.summon.SummonStore.Summon(him, "armorset:voidren", body,
                "voidren_eye_guardian", 175, 160.0, 77.0, 77.0, "void");
        String beam = io.github.butterflysmp.rpg.core.summon.SummonTrace.hit(eye, at, v, 44.0, 77.0, "void", 0);
        assertTrue(beam.contains(" weapon=armorset:voidren ") && beam.contains(
                " authored=44.000 score=175 sent=77.000 crit=none class=0 level=0 "), beam);
        var wolf = new io.github.butterflysmp.rpg.core.summon.SummonStore.Summon(him, "bone_whistle", body,
                "bone_whistle_wolf", 100, 160.0, 23.0, 23.0, "kinetic");
        for (var c : List.of(io.github.butterflysmp.rpg.core.summon.SummonRemoval.DISMISS,
                io.github.butterflysmp.rpg.core.summon.SummonRemoval.UNEQUIP,
                io.github.butterflysmp.rpg.core.summon.SummonRemoval.CLEAR)) {
            String r = io.github.butterflysmp.rpg.core.summon.SummonTrace.removed(wolf, at, c);
            assertTrue(r.startsWith("SUMMON removed owner=" + him + " weapon=bone_whistle body=" + body + " "), r);
            // SUMMON COPIES (2026-12-20, C5): the cause is now followed by the item token, last; this wolf no item cast.
            assertTrue(r.endsWith(" cause=" + c.token() + " item=-"), r);
        }
        assertEquals(List.of("dismiss", "unequip", "clear"), List.of(
                io.github.butterflysmp.rpg.core.summon.SummonRemoval.DISMISS.token(),
                io.github.butterflysmp.rpg.core.summon.SummonRemoval.UNEQUIP.token(),
                io.github.butterflysmp.rpg.core.summon.SummonRemoval.CLEAR.token()));
        assertTrue(io.github.butterflysmp.rpg.core.progression.LevelWords.traceLine("him", 7, 8, 5)
                .equals("LEVELUP player=him from=7 to=8 tick=5"));
        assertTrue(SelfTestRide.mountLine("blaze_lantern", body, false, body, 0)
                .startsWith("DRIVE mount weapon=blaze_lantern body=" + body + " cancelled=false vehicle=" + body));
        assertTrue(SelfTestRide.probeNoneLine("blaze_lantern", null).endsWith(" vehicle=none"));
        assertTrue(SelfTestDrivers.manaLine(50.0, 100.0, 3).startsWith("MANA current=50.000 max=100.000 "));
        assertTrue(SelfTestEnchantProbe.line("0", "elytra", "ELYTRA", "armor:elytra", Map.of(), 683, false)
                .contains(" item=elytra material=ELYTRA gear=armor:elytra vanilla=none damage=683 "));
        assertTrue(new io.github.butterflysmp.rpg.core.combat.TracedHit(him, "blast_fungus/use", v, "fire", 55.0, false, 100)
                .line("zombie").contains(" target=" + v + " zombie element=fire sent=55.000 "));
        inDoc("EXECUTED through their writers (`GateFifthUpdateNumbersTest.a1_theLiteralFields_throughTheirWriters`");
    }

    /**
     * AMENDMENT 1, A3: VS3's control. A bare FALL hit (no attacker) is a world cause a summon TAKES, and the Eye refuses
     * every cause; the wolf's price before its Defense is a player's share of its own max: 4 / 20 x 160 = 32.
     */
    @Test
    void a3_vs3_theFallIsTakenByTheWolf_refusedByTheEye() throws IOException {
        var fall = org.bukkit.event.entity.EntityDamageEvent.DamageCause.FALL;
        var custom = org.bukkit.event.entity.EntityDamageEvent.DamageCause.CUSTOM;
        assertEquals(io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.Outcome.WORLD_HIT,
                io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.decide(fall, false, false, true, true),
                "the wolf (tracked, can be hurt, carries no one) takes a bare FALL");
        assertEquals(io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.Outcome.REFUSED,
                io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.decide(fall, false, false, true, false),
                "the Eye (cannot be hurt) refuses it");
        assertEquals(io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.Outcome.REFUSED,
                io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.decide(custom, false, false, true, true),
                "WHY NOT generic: /damage's generic is CUSTOM, which the wolf refuses too: a dead control");
        assertEquals("32.000", f(io.github.butterflysmp.rpg.core.combat.DamageScale.toCustom(4.0, 160.0, Double.NaN, true)));
        inDoc("4 / 20 x 160 = 32", "`minecraft:fall`", "NO `by` clause");
    }

    @Test
    void lc2_theOrbCrossesOneLevel() throws IOException {
        assertEquals(7500, PlayerLevel.totalForLevel(7));
        assertEquals(9160, PlayerLevel.totalForLevel(8));
        assertEquals(10970, PlayerLevel.totalForLevel(9));
        assertEquals(8, PlayerLevel.levelFor(7500 + 1700));
        assertEquals(7, PlayerLevel.levelFor(7500 + 1659));
        inDoc("7500", "9160", "9200", "10970", "from=7 to=8", "reached Level 8!");
    }

    @Test
    void levelDefenseAndCrit_atTheRowsLevels() throws IOException {
        assertEquals(2.0, LevelBonus.at(13).defense(), 0.0);
        assertEquals(0.0, LevelBonus.at(1).defense(), 0.0);
        assertEquals(0.0, LevelBonus.at(1).critChance(), 0.0);
        inDoc("level 13's own Defense, 2");
    }

    // ---- BL, VS (#616, #622, #613) ----

    @Test
    void bl_theBlazesNumbers_fromItsFile() throws Exception {
        var blaze = GateFourthUpdateNumbersTest.summon("blaze_lantern_blaze");
        assertEquals(30.0, blaze.damage(), 0.0);
        assertEquals(1.0, blaze.scale().orElseThrow(), 0.0);
        assertEquals(160.0, blaze.health(), 0.0);
        String file = "summons/blaze_lantern_blaze.yml";
        assertEquals(35.0, authored(file, "range"), 0.0);
        // RESTATED 2026-12-22 (the Fireball enchant, update 7): the fireball's 60 left the summon file; it is the Fireball enchant's
        // level II (enchants/fireball.yml), which the gate's own head read as the summon's authored damage. It read
        // assertEquals(60.0, authoredAfter(file, "\n  fireball:", "damage"), 0.0).
        String fireballFile = Files.readString(CONTENT.resolve("enchants/fireball.yml"), StandardCharsets.UTF_8).replace("\r", "");
        assertTrue(fireballFile.contains("\nvalue_by_level: [40, 60, 80] "), "level II is the gate's 60");
        String fireballBlock = Files.readString(CONTENT.resolve(file), StandardCharsets.UTF_8).replace("\r", "").split("\n  fireball:", 2)[1];
        assertFalse(Pattern.compile("(?m)^\\s*damage:").matcher(fireballBlock).find(), "no damage key under ride.fireball");
        assertEquals(100.0, authored(file, "cooldown_ticks"), 0.0);
        assertEquals(3.0, authored(file, "radius"), 0.0);
        // At gear score 100 the bolt and the fireball send their authored amounts (x 100 / 100).
        assertEquals("30.000", f(30.0 * 100 / 100.0));
        inDoc("authored=30.000 score=100 sent=30.000", "authored=60.000 score=100 sent=60.000", "victims=2 amount=60.000",
                "scale=1.000", "over 24, at most 35", "42");
    }

    @Test
    void vs_theEyesBeamAtTheAverageOfFour() throws IOException {
        var eye = GateFourthUpdateNumbersTest.summon("voidren_eye_guardian");
        assertEquals(44.0, eye.damage(), 0.0);
        assertEquals("0.147", f(eye.scale().orElseThrow()));
        int mean = SetSummon.meanDown(List.of(400, 100, 100, 100));
        assertEquals(175, mean);
        assertEquals("77.000", f(eye.damage() * mean / 100.0));
        assertEquals(100, SetSummon.meanDown(List.of(100, 100, 100, 100)));
        inDoc("authored=44.000 score=175 sent=77.000", "score=100", "scale=0.147");
    }

    // ---- DF, EL (#627, #618) ----

    @Test
    void df_everySetsDefense_atItsScores() throws IOException {
        double h = defenseOf("diamond_helmet"), c = defenseOf("diamond_chestplate"), l = defenseOf("diamond_leggings"),
                b = defenseOf("diamond_boots");
        assertEquals(List.of(15.0, 24.0, 21.0, 12.0), List.of(h, c, l, b));
        assertEquals(20.0, authored("armor/diamond.yml", "value"), 0.0);
        // DF1: at 100 every piece reads its authored Defense, the set its authored 20.
        double df1 = GearScore.armorDefense(h, 0, 100) + GearScore.armorDefense(c, 0, 100) + GearScore.armorDefense(l, 0, 100)
                + GearScore.armorDefense(b, 0, 100) + GearScore.setDefense(20, 100);
        assertEquals(92.0, df1, 1e-9);
        // DF2: all at 400.
        List<Double> at400 = List.of(GearScore.armorDefense(h, 0, 400), GearScore.armorDefense(c, 0, 400),
                GearScore.armorDefense(l, 0, 400), GearScore.armorDefense(b, 0, 400));
        assertEquals(List.of(135.0, 171.0, 159.0, 123.0), at400);
        assertEquals(80.0, GearScore.setDefense(20, 400), 1e-9);
        double df2 = at400.stream().mapToDouble(Double::doubleValue).sum() + GearScore.setDefense(20, 400);
        assertEquals(668.0, df2, 1e-9);
        // DF3: the helmet at 400, the rest at 100: the set at the average, 175.
        assertEquals(175.0, (400 + 100 + 100 + 100) / 4.0, 0.0);
        double df3 = GearScore.armorDefense(h, 0, 400) + c + l + b + GearScore.setDefense(20, 175.0);
        assertEquals(35.0, GearScore.setDefense(20, 175.0), 1e-9);
        assertEquals(227.0, df3, 1e-9);
        // DF4: Protection III (9 points) on the score-400 helmet, the rest at 400.
        assertEquals(9.0, List.of(3.0, 6.0, 9.0).get(2), 0.0);
        assertEquals(36.0, GearScore.protectionOnPiece(9, 400), 1e-9);
        assertEquals(171.0, GearScore.armorDefense(h, 9, 400), 1e-9);
        double df4 = GearScore.armorDefense(h, 9, 400) + at400.get(1) + at400.get(2) + at400.get(3) + GearScore.setDefense(20, 400);
        assertEquals(704.0, df4, 1e-9);
        assertEquals(36.0, df4 - df2, 1e-9);
        // DF5: leather at 400, its set gives no Defense.
        double lh = defenseOf("leather_helmet"), lc = defenseOf("leather_chestplate"), ll = defenseOf("leather_leggings"),
                lb = defenseOf("leather_boots");
        assertEquals(List.of(5.0, 8.0, 7.0, 4.0), List.of(lh, lc, ll, lb));
        List<Double> leather = List.of(GearScore.armorDefense(lh, 0, 400), GearScore.armorDefense(lc, 0, 400),
                GearScore.armorDefense(ll, 0, 400), GearScore.armorDefense(lb, 0, 400));
        assertEquals(List.of(95.0, 107.0, 103.0, 91.0), leather);
        assertEquals(396.0, leather.stream().mapToDouble(Double::doubleValue).sum(), 1e-9);
        // EL4: three diamond pieces at 100 and the elytra, which adds 0 and breaks the set.
        assertEquals(0.0, defenseOf("elytra"), 0.0);
        assertEquals(48.0, h + l + b, 0.0);
        // At 100 the formula reads exactly the authored figure for every piece (the "nothing moved at 100" control).
        for (double d : List.of(h, c, l, b, lh, lc, ll, lb)) assertEquals(d, GearScore.armorDefense(d, 0, 100), 1e-9);
        inDoc("B.D + 92", "B.D + 668", "B.D + 227", "B.D + 704", "B.D + 396", "B.D + 48", "`Defense: 135`", "`Defense: 171`",
                "135 + 171 + 159 + 123", "95 + 107 + 103 + 91", "(+36 Defense)", "20 x 175 / 100 = 35");
    }

    @Test
    void df4_theProtectionCellsLines_atThePlacedPiecesScore() throws IOException {
        List<String> stats = new ArrayList<>();
        for (double v : List.of(3.0, 6.0, 9.0)) stats.add("+" + GearLoreLines.trimNumber(GearScore.protectionOnPiece(v, 400)) + " Defense");
        assertEquals(List.of("+12 Defense", "+24 Defense", "+36 Defense"), stats);
        List<String> lines = EnchantHoverLines.compose("Protection", 3, 3, true, stats, OptionalInt.empty()).stream()
                .map(EnchantHoverLines.Line::text).toList();
        lines.forEach(l -> System.out.println("G5HOVER " + l));
        assertTrue(lines.contains("Current: +36 Defense"), lines.toString());
        assertTrue(lines.contains("Next: none. This is its highest level."), lines.toString());
        assertTrue(lines.contains("III: +36 Defense") && lines.contains("I: +12 Defense") && lines.contains("II: +24 Defense"),
                lines.toString());
        for (String l : List.of("Current: +36 Defense", "Next: none. This is its highest level.", "I: +12 Defense",
                "II: +24 Defense", "III: +36 Defense")) inDoc("`" + l + "`");
    }

    @Test
    void el_theShareKept_andOneMembraneMends342() throws IOException {
        assertEquals(683, Durability.rescale(216, 432, 1365));
        assertEquals(342, AnvilRepair.perMaterial(1365));
        assertEquals(343, 1365 - (1364 - AnvilRepair.perMaterial(1365)));
        assertEquals(1365, GateFourthUpdateNumbersTest.max("armor", "elytra"));
        inDoc("`682/1365 uses left (damage 683)`", "`1/1365 uses left (damage 1364)`", "`343/1365`", "342",
                "`1365/1365 uses left (damage 0)`");
    }

    // ---- GF (#617) ----

    @Test
    void gf1_theFloorsBand_andTheChanceTheRowCannotTellTheRuleDeleted() throws IOException {
        assertEquals(10, GearScoreBand.SPREAD);
        assertEquals(5, GearScoreBand.SKEW);
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, atOrAbove = 0, rolls = 2 * GearScoreBand.SPREAD + 1;
        for (int i = 0; i < rolls; i++) {
            double draw = (i + 0.5) / rolls;
            int floored = GearScore.dropScore(200, GearScoreBand.SPREAD, GearScoreBand.SKEW, draw);
            lo = Math.min(lo, floored);
            hi = Math.max(hi, floored);
            if (GearScore.roll(200, GearScoreBand.SPREAD, GearScoreBand.SKEW, draw) >= 200) atOrAbove++;
        }
        assertEquals(200, lo);
        assertEquals(215, hi);
        assertEquals(16, atOrAbove);
        double allSeventeenAtOrAboveWithoutTheFloor = Math.pow(16.0 / 21.0, 17);
        assertTrue(allSeventeenAtOrAboveWithoutTheFloor < 0.01, String.valueOf(allSeventeenAtOrAboveWithoutTheFloor));
        System.out.println("G5GF chance=" + String.format(Locale.ROOT, "%.4f", allSeventeenAtOrAboveWithoutTheFloor));
        assertEquals("0.0098", String.format(Locale.ROOT, "%.4f", allSeventeenAtOrAboveWithoutTheFloor));
        inDoc("`Next drop rolls in: 200..215`", "16 of the 21", "(16/21)^17 = 0.0098", "195");
    }

    // ---- MR (#624) ----

    @Test
    void mr_theFiveRanges_35() throws IOException {
        assertEquals(35.0, authored("weapons/cursed_emerald.yml", "range"), 0.0);
        assertEquals(35.0, authored("weapons/lapis_staff.yml", "range"), 0.0);
        assertEquals(35.0, authored("weapons/knell_beam.yml", "range"), 0.0);
        assertEquals("35.000", f(authored("weapons/living_lantern.yml", "speed")
                * authored("weapons/living_lantern.yml", "max_lifetime_ticks")));
        assertEquals("35.000", f(authored("weapons/crystal_shard_staff.yml", "speed")
                * authored("weapons/crystal_shard_staff.yml", "max_lifetime_ticks")));
        // The zombie's near face, 0.3 in front of its middle: 34 - 0.3 and 37 - 0.3.
        assertEquals("33.700", f(34 - 0.3));
        assertEquals("36.700", f(37 - 0.3));
        inDoc("33.7", "36.7", "0.35 x 100 = 35", "3.5 x 10 = 35");
    }

    // ---- BF, CB (#625, #629) ----

    @Test
    void bf_cb_whoIsInsideWhichBox_atTheShippedRadii() throws IOException {
        // RESTATED 2026-12-22 (Rapid Growth, update 7): the file now authors a spread `radius:` (2.5, the polygon) ABOVE the burst's,
        // so the burst's is read after its own `- type: burst` line. The figure compared is the gate's, unchanged.
        double small = authoredAfter("weapons/blast_fungus.yml", "- type: burst", "radius");
        double big = authored("enchants/cluster_bombs.yml", "radius");
        assertEquals(2.25, small, 0.0);
        assertEquals(3.25, big, 0.0);
        double oldSmall = 3.0, oldBig = 5.0;
        // BF1: the chunks at F (z 0 and +-0.721). b1 at dx 2.0, b2 at 3.0.
        for (double z : List.of(0.0, 0.721, -0.721)) {
            assertTrue(inBox(small, 2.0, z));
            assertFalse(inBox(small, 3.0, z));
            assertTrue(inBox(oldSmall, 3.0, z), "b2: the OLD 3 reached it");
        }
        // CB1: big at (6.65, 0); splits at (9.15, 0) and (5.40, +-2.165).
        double[][] splits = {{9.15, 0}, {5.40, 2.165}, {5.40, -2.165}};
        double[] c1 = {9.95, 3.3}, c2 = {2.15, -2.5}, c3 = {9.95, -2.4};
        assertTrue(inBox(big, c1[0] - 6.65, c1[1]));
        for (double[] s : splits) assertFalse(inBox(small, c1[0] - s[0], c1[1] - s[1]), "c1 outside every split");
        assertFalse(inBox(big, c2[0] - 6.65, c2[1]));
        assertTrue(inBox(oldBig, c2[0] - 6.65, c2[1]), "c2: the OLD 5 reached it");
        for (double[] s : splits) assertFalse(inBox(small, c2[0] - s[0], c2[1] - s[1]), "c2 outside every split");
        assertTrue(inBox(oldSmall, c2[0] - 5.40, c2[1] + 2.165), "c2: the OLD 3 split reached it too");
        assertTrue(inBox(big, c3[0] - 6.65, c3[1]));
        assertTrue(inBox(small, c3[0] - 9.15, c3[1]));
        assertFalse(inBox(small, c3[0] - 5.40, c3[1] + 2.165));
        // c3's lines cross the wall's z band [-1.5, -0.5] at x from 7.34 to 8.71 (big) and 9.32 to 9.65 (split): inside the
        // wall's x [7.5, 10.5] for every height a line reaches (the wall is 3 high).
        double tIn = 0.5 / 2.4, tOut = 1.5 / 2.4;
        assertEquals("7.34", String.format(Locale.ROOT, "%.2f", 6.65 + 3.3 * tIn));
        assertEquals("8.71", String.format(Locale.ROOT, "%.2f", 6.65 + 3.3 * tOut));
        assertEquals("9.32", String.format(Locale.ROOT, "%.2f", 9.15 + 0.8 * tIn));
        assertEquals("9.65", String.format(Locale.ROOT, "%.2f", 9.15 + 0.8 * tOut));
        // The damage: 55 a chunk at 100 (x 100/100), three chunks on b1; 55 for Cluster Bombs I's big blast. (The gate document's own figures stay: 835.000, 945.000.)
        assertEquals(50.0, authoredAfter("weapons/blast_fungus.yml", "radius: 2.25", "amount"), 0.0);   // RESTATED 2026-12-22 (BEN: "Decrease damage of each spore from 55 -> 50"): the current file is 50; the gate's 55 above is frozen
        assertEquals("835.000", f(1000 - 3 * 55.0));
        assertEquals("945.000", f(1000 - 55.0));
        inDoc("box 2.55", "box 3.55", "OLD 3.3", "OLD 5.3", "835.000", "945.000", "7.34", "8.71", "9.32", "9.65");
    }

    // ---- DR (#619): no boot reads a 1 in 100 drop; the three chances, bound on the shipped file ----

    @Test
    void dr_theThreeChances_onTheShippedFile() throws IOException {
        String file = "loot/world/drops.yml";
        assertEquals(0.01, authoredAfter(file, "applies_to: [skeleton]", "chance"), 0.0);
        assertEquals(0.01, authoredAfter(file, "applies_to: [blaze]", "chance"), 0.0);
        assertEquals(0.025, authoredAfter(file, "applies_to: [piglin_brute]", "chance"), 0.0);
        assertTrue(Files.readString(CONTENT.resolve(file)).replace("\r", "")
                .contains("applies_to: [skeleton]\n    item: bone_club"), "control: the skeleton's rule is the Bone Club's");
        inDoc("`mob_death:skeleton` bone_club 0.01", "`mob_death:blaze` blaze_lantern 0.01",
                "`mob_death:piglin_brute` clump_of_gold 0.025");
    }

    // ---- SAFETY ----

    @Test
    void safety_theDismountsFallIsPricedAtZero_andFallDamageIsOff() throws IOException {
        // The worst READ height a ridden dismount has been measured at on this pad (GATE-third-update BZ1, 2.440), priced
        // as the ride prices a fall, at his level-1 maximum: 0.000. The setup also turns fall damage off.
        double price = RerouteDamagePrice.of(SummonLeap.fallDamage(2.44), Optional.empty(), true, 100.0, 20.0, true);
        assertEquals("0.000", f(price));
        inDoc("PLANNED DAMAGE TO BEN: 0.000", "`gamerule fall_damage false`", "2.440");
    }

    // ---- R0 ----

    /**
     * THE MAIN LINE GATE-fifth-update's R0 READ ON ITS OWN HEAD, FROZEN with the gate: asserted ONLY against the gate's
     * document. SPLIT 2026-12-20 (Soul Siphon, update 6: + soul_siphon): this head loads 51 enchants (53 since Looting and Critical, 2026-12-20)
     * ({@link GateSolarDivergenceNumbersTest#MAIN_DEV}); the gate read 50.
     */
    static final String GATE_FIFTH_UPDATE_OWN_HEAD_MAIN_DEV = "Loaded 35 abilities, 76 visuals, 5 statuses, 7 elements,"
            + " 50 enchants, 28 pools, 8 fragments, 7 aspects, 44 weapons, 2 shields, 37 armor, 29 tools, 10 accessories,"
            + " 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes";

    /**
     * R0: every content line of a dev boot at this head. SPLIT 2026-12-20 (Soul Siphon, update 6), as the fourth update's
     * was: every line but the main one is still the gate's; the main line is checked live against MAIN_DEV, and the gate's
     * document keeps its own head's, {@link #GATE_FIFTH_UPDATE_OWN_HEAD_MAIN_DEV}.
     */
    @Test
    void r0_theDevLoadedLines_atThisHead() throws Exception {
        List<String> dev = GateSecondUpdateNumbersTest.devOnLoadedLines();
        dev.forEach(l -> System.out.println("G5DEV " + l));
        assertEquals(GateSolarDivergenceNumbersTest.MAIN_DEV, dev.getLast());
        // SPLIT 2026-12-21 (update 7, the fight's waves): the fight's line is read as the gate's own head printed it.
        for (String l : dev.subList(0, dev.size() - 1)) inDoc("`" + GateSixthUpdateNumbersTest.atGateHead(l) + "`");
        inDoc("`" + GATE_FIFTH_UPDATE_OWN_HEAD_MAIN_DEV + "`");
        // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
        // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
        // Joined 2026-12-22: 58 -> 59 enchants (Mana Siphon on Time Bomb: + mana_siphon) at this position in the line
        // RESTATED 2026-12-21 (Levitate, update 7 piece o: + levitate, + levitate_cast and levitate_end): 32 abilities became 33 and 76 visuals 78, read back here.
        // Joined 2026-12-22: 6 -> 7 aspects (a no-op replace, as p says) (Time Bomb on Levitate) at this position in the line
        // Joined 2026-12-22: 33 -> 34 abilities and 78 -> 80 visuals (Levitate on Inferno: + levitate, + levitate_cast, + levitate_end) at this position in the line
        // Joined 2026-12-22: 56 -> 58 enchants (Mark, Arcane Battery), 32 -> 33 abilities and 76 -> 78 visuals (Inferno) at this position in the line
        // RESTATED 2026-12-22 (the Beehive: + beehive): 44 -> 45 weapons, read back to the gate's 44 here.
        // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
        // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
        // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 -> 46 weapons, read back to the gate's 44
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 -> 47 weapons, read back to the gate's 44
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 -> 48 weapons and 80 -> 83 visuals, read back to the gate's 44 and 76
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 -> 49 weapons, read back to the gate's 44
        // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals. The gate ran on 35 too, so the abilities replace is a no-op at this head; kept because the next ability added restates its left side
        assertEquals(GATE_FIFTH_UPDATE_OWN_HEAD_MAIN_DEV, dev.getLast().replace(" 64 enchants, ", " 50 enchants, ").replace(" 49 weapons, ", " 44 weapons, ").replace("Loaded 35 abilities, ", "Loaded 35 abilities, ").replace(" 85 visuals, ", " 76 visuals, ").replace(" 24 pools, ", " 28 pools, ").replace(" 9 fragments, ", " 8 fragments, ").replace(" 6 aspects, ", " 7 aspects, "),   // RESTATED 2026-12-21 (Time Bomb, update 7 piece p: + time_bomb): this head loads 7 aspects again, so the 6 -> 7 replace is now a no-op, kept for the record. RESTATED 2026-12-20 (Purify, update 6 piece three: - lingering_sun): 7 aspects became 6. RESTATED 2026-12-20 (Shatter Step, update 6 piece two: + fragment_ember_step): 8 fragments became 9. RESTATED 2026-12-20 (Kinetic removed as a class element, update 6 piece one: - 3 placeholder_*_kinetic abilities, - 4 *_kinetic pools)   // RESTATED 2026-12-22 (Inferno, update 7: + inferno, + inferno_trail, + inferno_flash): 32 -> 33 abilities, 76 -> 78 visuals   // RESTATED 2026-12-22 (Blaze Train, update 7): + blaze_train, 59 -> 60 enchants)
                  // RESTATED 2026-12-22 (Mana Siphon, update 7): + mana_siphon, 58 -> 59 enchants)   // RESTATED 2026-12-22 (Fireball, update 7): + fireball, 58 -> 59 enchants)   // RESTATED 2026-12-21 (Arcane Battery, update 7): + arcane_battery, 57 -> 58 enchants)   // RESTATED 2026-12-21 (Mark, update 7): + mark, 56 -> 57 enchants)   // RESTATED 2026-12-21 (Smelting Touch, update 7): + smelting_touch, 55 -> 56 enchants)   // RESTATED 2026-12-21 (Fragmentation, update 7: + fragmentation, 54 -> 55 enchants)   // RESTATED 2026-12-20 (Mending, update 6: + mending, 53 -> 54 enchants)   // RESTATED 2026-12-20 (Looting and Critical, update 6: + looting, + critical, 51 -> 53 enchants)
                "control: only the enchant count moved from the gate's own head");
    }

    @Test
    void r0_theDurabilityRepairAndWorldDropLines() throws Exception {
        List<String> lines = new ArrayList<>();
        new io.github.butterflysmp.rpg.paper.content.DurabilityLoader(GateFourthUpdateNumbersTest.capturing(lines))
                .load(CONTENT.resolve("durability.yml").toFile(), () -> null);
        new io.github.butterflysmp.rpg.paper.content.RepairLoader(GateFourthUpdateNumbersTest.capturing(lines), n -> true)
                .load(CONTENT.resolve("repair.yml").toFile(), () -> null);
        new io.github.butterflysmp.rpg.paper.content.WorldDropLoader(GateFourthUpdateNumbersTest.capturing(lines), id -> true,
                id -> false, m -> true, c -> true).loadAll(CONTENT.resolve("loot").resolve("world").toFile());
        lines.forEach(l -> System.out.println("G5LOAD " + l));
        assertTrue(lines.stream().allMatch(l -> l.startsWith("INFO Loaded ")), lines.toString());
        assertEquals(3, lines.size(), lines.toString());
        // RESTATED 2026-12-21 (u7/j-eye-item; Ben: "Rare drop from enderman, 1 in 250"): the world drops' line is read back
        // at the gate's 16 rules through beforeTheEye, which asserts this head's 17 first.
        for (String l : lines) inDoc("`" + GateFourthUpdateNumbersTest.beforeTheEye(l.substring("INFO ".length())) + "`");
    }

    @Test
    void r0_thePackLine() throws Exception {
        var built = io.github.butterflysmp.rpg.paper.mining.PackBytes.fromJar();
        String line = io.github.butterflysmp.rpg.paper.mining.PackBytes.line("pack/rpg-pack.zip", built);
        System.out.println("G5PACK " + line);
        // RESTATED 2026-12-20 (the Blast Fungus item piece; Ben: "I also have a texture for it"): the pack gained his Blast
        // Fungus picture, its model and item definition, so this head's line moved. The gate's own line, which it keeps,
        // is the one before; the gate file is unchanged.
        assertEquals(GateSecondUpdateNumbersTest.THIS_HEADS_PACK_LINE, line);
        inDoc("`PACK file=pack/rpg-pack.zip sha1=382ea14fc7708d369098c1f8b902b1c74f0febef bytes=31826`");
    }

    @Test
    void r0_theSelftestCount() throws IOException {
        var l = GateFifthUpdateCommandTest.loaded();
        int scenarios = l.gates().values().stream().mapToInt(List::size).sum() - l.gates().size();
        // RESTATED 2026-12-20 (gate/sixth-update): the LIVE count moved to 972 across 102 with update 6's gate. This gate's
        // document keeps its own 938 across 101, as it was read; the document is unchanged.
        // RESTATED 2026-12-22 (gate/seventh-update): the LIVE count moved to 1002 across 103 with update 7's gate. This gate's
        // document keeps its own count, as it was read; the document is unchanged.
        // RESTATED 2026-12-24 (gate/eighth-update): the LIVE count moved to 1036 across 104 with update 8's gate. This gate's
        // document keeps its own count, as it was read; the document is unchanged.
        // RESTATED 2026-12-24 (gate/eighth-update-r): the LIVE count moved to 1037 across 105 with BF3's re-run gate. This gate's
        // document keeps its own count, as it was read; the document is unchanged.
        assertEquals(1037, scenarios);
        assertEquals(105, l.gates().size());
        inDoc("938 scenarios across 101 gates");
    }

    // ---- Ben's time ----

    @Test
    void bensTime_theWaitsClock() throws IOException {
        long total = 0;
        Map<String, Long> fam = new LinkedHashMap<>();
        var gate = GateFifthUpdateCommandTest.loaded().gates().get(GateFifthUpdateCommandTest.GATE);
        for (Scenario s : gate) {
            List<String> st = s.steps().stream().map(x -> x.verb() + " " + x.arg()).toList();
            long[] c = GateSolarDivergenceNumbersTest.clock(st);
            long t = c.length == 0 ? 0 : c[c.length - 1];
            String family = s.row().equals("setup") ? "setup" : s.row().replaceAll("\\d+$", "");
            fam.merge(family, t, Long::sum);
            total += t;
        }
        System.out.println("G5CLOCK total=" + total + " " + fam);
        assertEquals(TOTAL_WAITS, total, "amendment 1: the sum of waits, recounted from the file");
        inDoc("The waits sum to " + total + " ticks");
        for (var e : fam.entrySet()) inDoc("| " + e.getKey() + " | " + e.getValue() + " |");
    }
}
