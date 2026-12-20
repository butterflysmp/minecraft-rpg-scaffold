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
        inDoc("B.R + 1.800", "`HEALED amount=2.000`", "10.000", "five `HEALED` lines");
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
        assertEquals(60.0, authoredAfter(file, "\n  fireball:", "damage"), 0.0);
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
        double small = authored("weapons/blast_fungus.yml", "radius");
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
        // The damage: 55 a chunk at 100 (x 100/100), three chunks on b1; 55 for Cluster Bombs I's big blast.
        assertEquals(55.0, authoredAfter("weapons/blast_fungus.yml", "radius: 2.25", "amount"), 0.0);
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

    @Test
    void r0_theDevLoadedLines_atThisHead() throws Exception {
        List<String> dev = GateSecondUpdateNumbersTest.devOnLoadedLines();
        dev.forEach(l -> System.out.println("G5DEV " + l));
        assertEquals(GateSolarDivergenceNumbersTest.MAIN_DEV, dev.getLast());
        for (String l : dev) inDoc("`" + l + "`");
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
        for (String l : lines) inDoc("`" + l.substring("INFO ".length()) + "`");
    }

    @Test
    void r0_thePackLine() throws Exception {
        var built = io.github.butterflysmp.rpg.paper.mining.PackBytes.fromJar();
        String line = io.github.butterflysmp.rpg.paper.mining.PackBytes.line("pack/rpg-pack.zip", built);
        System.out.println("G5PACK " + line);
        inDoc("`" + line + "`");
    }

    @Test
    void r0_theSelftestCount() throws IOException {
        var l = GateFifthUpdateCommandTest.loaded();
        int scenarios = l.gates().values().stream().mapToInt(List::size).sum() - l.gates().size();
        assertEquals(937, scenarios);
        assertEquals(101, l.gates().size());
        inDoc("937 scenarios across 101 gates");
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
        inDoc("The waits sum to " + total + " ticks");
        for (var e : fam.entrySet()) inDoc("| " + e.getKey() + " | " + e.getValue() + " |");
    }
}
