package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.anvil.AnvilCost;
import io.github.butterflysmp.rpg.core.anvil.AnvilRepair;
import io.github.butterflysmp.rpg.core.anvil.RepairSide;
import io.github.butterflysmp.rpg.core.anvil.RepairStack;
import io.github.butterflysmp.rpg.core.anvil.RepairVerdict;
import io.github.butterflysmp.rpg.core.combat.RerouteDamagePrice;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.enchant.EnchantCodec;
import io.github.butterflysmp.rpg.core.enchant.EnchantCost;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonLeap;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.weapon.DurabilityTable;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.xp.XpCurve;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import io.github.butterflysmp.rpg.paper.content.DurabilityLoader;
import io.github.butterflysmp.rpg.paper.content.ShieldLoader;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import io.github.butterflysmp.rpg.paper.content.ToolLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-fourth-update: every number the gate's predictions quote is EXECUTED here, on the shipped content and the shipped
 * core, and each is then found in the gate document above {@code ## THE BOOT'S READINGS} in the words the row predicts.
 * Nothing here is restated arithmetic: each figure is the shipped function's own answer.
 */
class GateFourthUpdateNumbersTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateFourthUpdateNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    static DurabilityTable table() {
        return new DurabilityLoader(quiet()).load(CONTENT.resolve("durability.yml").toFile(), () -> null);
    }

    static int max(String kind, String id) {
        Rarity r = switch (kind) {
            case "weapon" -> new WeaponLoader(quiet()).loadAll(CONTENT.resolve("weapons").toFile()).find(id).orElseThrow().rarity();
            case "tool" -> new ToolLoader(quiet()).loadAll(CONTENT.resolve("tools").toFile()).find(id).orElseThrow().rarity();
            case "armor" -> new ArmorLoader(quiet()).loadAll(CONTENT.resolve("armor").toFile()).find(id).orElseThrow().rarity();
            case "shield" -> new ShieldLoader(quiet()).loadAll(CONTENT.resolve("shields").toFile()).find(id).orElseThrow().rarity();
            default -> throw new AssertionError(kind);
        };
        return table().maximumOf(r);
    }

    static SummonDefinition summon(String id) {
        return new SummonLoader(quiet(), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(CONTENT.resolve("summons").toFile()).find(id).orElseThrow(() -> new AssertionError("no " + id));
    }

    static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    /** The document above its readings, CR removed. */
    static String predictions() throws IOException {
        String md = GateFourthUpdateCommandTest.doc();
        int cut = md.indexOf("## THE BOOT'S READINGS");
        assertTrue(cut > 0, "the readings heading");
        return md.substring(0, cut);
    }

    static void inDoc(String... phrases) throws IOException {
        // The prose wraps at 120 columns, so a phrase is matched with each run of whitespace read as one space.
        String p = predictions().replaceAll("\\s+", " ");
        for (String s : phrases) assertTrue(p.contains(s.replaceAll("\\s+", " ")), "the gate predicts: " + s);
    }

    /**
     * ADDED 2026-12-21 (u7/j-eye-item; Ben: "Rare drop from enderman, 1 in 250"): the world drops' Loaded line at THIS head
     * carries the Eye's rule, 17 rules for 17 sources with {@code mob_death:enderman}. The gates' documents are frozen and
     * keep their own heads' 16. So the live line is asserted FIRST, whole, and then read back at 16 for the document. Any
     * other line is returned as it is.
     */
    static String beforeTheEye(String line) {
        if (!line.startsWith("Loaded world drops ")) return line;
        // RESTATED 2026-12-22 (u7/bd-beehive): the live line carries the Beehive's rule too, 18 for 18 with mob_death:bee;
        // both are taken back out for the frozen documents.
        // RESTATED 2026-12-23 (u8/a-eye-drop-off; Ben: "Set the Eye of Enderman drop chance to 0%"): the Enderman rule is
        // REMOVED, so the live line is 17 for 17 WITHOUT mob_death:enderman; only the Beehive's rule is taken back out.
        assertEquals("Loaded world drops 'drops': 17 rules for 17 sources [barter, chest:bastion_bridge,"
                + " chest:bastion_hoglin_stable, chest:bastion_other, chest:bastion_treasure, chest:buried_treasure,"
                + " chest:desert_pyramid, chest:end_city_treasure, chest:shipwreck_map, chest:shipwreck_supply,"
                + " chest:shipwreck_treasure, chest:simple_dungeon, chest:stronghold_library, mob_death:bee, mob_death:blaze,"
                + " mob_death:piglin_brute, mob_death:skeleton]", line);
        return line.replace("17 rules for 17 sources", "16 rules for 16 sources").replace(" mob_death:bee,", "");
    }

    /** Vanilla's POINTS query: floor(experienceProgress * xpNeededForNextLevel), in float (ExperienceCommand$Type, READ). */
    static int vanillaPoints(int total) {
        int level = XpCurve.levelFor(total);
        float progress = XpCurve.progressFor(total);
        return (int) Math.floor(progress * (float) XpCurve.pointsToNextLevel(level));
    }

    // ---- DU ----

    @Test
    void du1_eachKindsMaximumIsItsRaritys() throws IOException {
        Map<String, Integer> want = new LinkedHashMap<>();
        want.put("soul_knife", max("weapon", "soul_knife"));
        want.put("iron_pickaxe", max("tool", "iron_pickaxe"));
        want.put("diamond_chestplate", max("armor", "diamond_chestplate"));
        want.put("shield", max("shield", "shield"));
        assertEquals(Map.of("soul_knife", 1365, "iron_pickaxe", 596, "diamond_chestplate", 988, "shield", 596), want);
        for (int m : want.values()) inDoc("`" + m + "/" + m + " uses left (damage 0)`");
        assertEquals(596, max("weapon", "iron_sword"));
        assertEquals(988, max("weapon", "diamond_sword"));
        assertEquals(596, max("weapon", "breacher"));
        assertEquals(988, max("weapon", "boltor"));
    }

    @Test
    void du2_du3_theShareIsKept() throws IOException {
        assertEquals(494, Durability.rescale(780, 1561, 988));
        assertEquals(298, Durability.rescale(125, 250, 596));
        inDoc("`494/988 uses left (damage 494)`", "`298/596 uses left (damage 298)`", "damage=494", "damage=298", "damage=125",
                "damage=780");
    }

    // ---- WG and TL ----

    @Test
    void wg_tl_theFloorIsMaxMinusOne_andWearClampsThere() throws IOException {
        assertEquals(595, Durability.wear(594, 1, 596));
        assertEquals(595, Durability.wear(595, 1, 596));
        assertTrue(Durability.isBroken(595, 596));
        assertEquals(5, Durability.wear(0, 5, 596));
        assertEquals(2, Durability.wear(0, 2, 596));
        assertEquals(0, Durability.repair(595, 595));
        inDoc("`2/596 uses left (damage 594)`", "`1/596 uses left (damage 595) -- BROKEN`", "`596/596 uses left (damage 0)`",
                "damage=0->2", "damage=594->595", "damage=595->595", "damage=0->1");
    }

    // ---- AR ----

    @Test
    void ar_theRepairFigures() throws IOException {
        assertEquals(149, AnvilRepair.perMaterial(596));
        assertEquals(3, AnvilRepair.fewestToFill(400, 596));
        RepairVerdict ar1 = AnvilRepair.evaluate(new RepairSide.Durable(596, 400, List.of("iron_ingot")),
                new RepairStack.Held("iron_ingot", 5));
        assertEquals(new RepairVerdict.Ready(596, 400, "iron_ingot", 3, 0), ar1);
        RepairVerdict ar2 = AnvilRepair.evaluate(new RepairSide.Durable(596, 595, List.of("iron_ingot")),
                new RepairStack.Held("iron_ingot", 1));
        assertEquals(new RepairVerdict.Ready(596, 595, "iron_ingot", 1, 446), ar2);
        assertEquals(150, 596 - 446);
        assertTrue(AnvilRepair.evaluate(new RepairSide.Durable(596, 400, List.of("iron_ingot")),
                new RepairStack.Held("gold_ingot", 1)) instanceof RepairVerdict.WrongMaterial);
        assertTrue(AnvilRepair.evaluate(new RepairSide.Durable(596, 0, List.of("iron_ingot")),
                new RepairStack.Held("iron_ingot", 5)) instanceof RepairVerdict.NothingToRepair);
        assertTrue(AnvilRepair.evaluate(RepairSide.NOT_DURABLE, new RepairStack.Held("iron_ingot", 5))
                instanceof RepairVerdict.NotDurable);
        inDoc("`196/596 uses left (damage 400)`", "Uses 3 x iron ingot. Durability after: 596/596.",
                "Repair to 596/596 -- 3 x iron ingot", "Repaired to 596/596, using 3 x iron ingot.",
                "Uses 1 x iron ingot. Durability after: 150/596.", "Repair to 150/596 -- 1 x iron ingot",
                "Repaired to 150/596, using 1 x iron ingot.", "damage=446");
    }

    @Test
    void ar5_theTransferButtonsPrice() throws IOException {
        int common = AnvilCost.xpPoints(Rarity.COMMON);
        assertEquals(160, common);
        inDoc("Raise to 120 -- " + common + " XP");
    }

    // ---- EN ----

    @Test
    void en3_thePricesAndHisWallet() throws IOException {
        assertEquals(352, EnchantCost.xpPoints(1, 0));
        assertEquals(910, EnchantCost.xpPoints(2, 0));
        int start = XpCurve.totalForLevel(30);
        assertEquals(1395, start);
        assertEquals(30, XpCurve.levelFor(start));
        assertEquals(0, vanillaPoints(start));
        int afterI = start - 352;
        assertEquals(1043, afterI);
        assertEquals(26, XpCurve.levelFor(afterI));
        assertEquals(46, vanillaPoints(afterI));
        int afterII = afterI - 910;
        assertEquals(133, afterII);
        assertEquals(8, XpCurve.levelFor(afterII));
        assertEquals(21, vanillaPoints(afterII));
        inDoc("Next (I): +5% damage -- 352 XP", "Next (II): +10% damage -- 910 XP",
                "`Unlocked Sharpness I and made it active for 352 XP. (+5% damage)`",
                "`Sharpness is now II for 910 XP. (+10% damage)`", "has 26 experience levels", "has 46 experience points",
                "has 8 experience levels", "has 21 experience points");
    }

    @Test
    void en8_theFourthIsCut_andTheRawStringsAreCanonical() throws IOException {
        String stored = "v1;sharpness=1,unbreaking=2,power=0,attunement=3:3;thorns=2:0";
        assertEquals(Optional.of("v1;sharpness=1,unbreaking=2,power=0:-1;thorns=2:0"), EnchantCodec.recapped(stored));
        for (String raw : List.of("v1;sharpness=0,unbreaking=0,lunge=0:-1", "v1;sharpness=1,unbreaking=0,lunge=0:0",
                "v1;sharpness=2,unbreaking=0,lunge=0:0", "v1;sharpness=2,unbreaking=0,lunge=0:-1",
                "v1;sharpness=0,unbreaking=0,lunge=1:-1")) {
            assertEquals(raw, EnchantCodec.encode(EnchantCodec.decode(raw)), "canonical: " + raw);
            assertEquals(Optional.empty(), EnchantCodec.recapped(raw), "three in a column is not cut: " + raw);
        }
        inDoc("v1;sharpness=1,unbreaking=2,power=0:-1;thorns=2:0");
    }

    /** EN7: Mana Bank I's own figure, the one a right click takes off the worn necklace's maximum mana. */
    @Test
    void en7_manaBankI_isTen() throws IOException {
        var shipped = io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess.shippedEnchants();
        assertEquals(List.of(10, 20, 30), shipped.find("mana_bank").orElseThrow().valueByLevel());
        inDoc("Mana Bank is now active. (+10 Max Mana)", "max=<M - 10.000>");
    }

    // ---- SW and RF ----

    @Test
    void sw_rf_theWolfsFallPrices_andTheRidersRisk() throws IOException {
        SummonDefinition wolf = summon("bone_whistle_wolf");
        double max = GearScore.scaledDamage(wolf.health(), 100);
        assertEquals(160.0, max);
        assertEquals(2, SummonLeap.fallDamage(5));
        assertEquals(1, SummonLeap.fallDamage(4));
        double sw1 = RerouteDamagePrice.of(SummonLeap.fallDamage(5), Optional.empty(), false, max, 8.0, true);
        double rf1 = RerouteDamagePrice.of(SummonLeap.fallDamage(4), Optional.empty(), false, max, 8.0, true);
        assertEquals("16.000", f(sw1));
        assertEquals("8.000", f(rf1));
        double hisMax = CombatantStats.DEFAULT_PLAYER_BASE + LevelBonus.at(1).maxHealth();
        assertEquals("100.000", f(hisMax));
        double ifTheRuleFailed = RerouteDamagePrice.of(SummonLeap.fallDamage(4), Optional.empty(), true, hisMax, 20.0, true);
        double abortMidAir = RerouteDamagePrice.of(SummonLeap.fallDamage(5.42), Optional.empty(), true, hisMax, 20.0, true);
        assertEquals("5.000", f(ifTheRuleFailed));
        assertEquals("10.000", f(abortMidAir));
        inDoc("health=" + f(max - sw1) + "/160.000", "health=" + f(max - rf1) + "/160.000", f(ifTheRuleFailed),
                f(abortMidAir));
    }

    // ---- WV ----

    /** WV: the count runs 0, 1, 2, 3 and the fourth carries, every 4 (the shipped bow's own `every`), reach 4. */
    @Test
    void wv_theCount_everyFour() throws IOException {
        int every = 4;
        String bow = java.nio.file.Files.readString(CONTENT.resolve("weapons").resolve("whisper_of_the_void.yml"));
        assertTrue(bow.contains("every: 4 ") && bow.contains("reach: 4 "), "the shipped bow's every and reach");
        assertEquals(new io.github.butterflysmp.rpg.core.enchant.VoidPulls.Decision(0, 1, 4, false),
                io.github.butterflysmp.rpg.core.enchant.VoidPulls.decide(0, every));
        assertEquals(new io.github.butterflysmp.rpg.core.enchant.VoidPulls.Decision(2, 3, 4, false),
                io.github.butterflysmp.rpg.core.enchant.VoidPulls.decide(2, every));
        assertEquals(new io.github.butterflysmp.rpg.core.enchant.VoidPulls.Decision(3, 0, 4, true),
                io.github.butterflysmp.rpg.core.enchant.VoidPulls.decide(3, every));
        inDoc("before=3 after=0 every=4 reach=4 carries=true", "before=0 after=1 every=4 reach=4 carries=false");
    }

    // ---- VE ----

    @Test
    void ve2_theBeamsSent() throws IOException {
        SummonDefinition eye = summon("voidren_eye_guardian");
        assertEquals(44.0, eye.damage());
        assertEquals("44.000", f(GearScore.scaledDamage(eye.damage(), 100)));
        inDoc("authored=44.000 score=100 sent=44.000");
    }

    // ---- R0 ----

    /**
     * THE MAIN LINE GATE-fourth-update's R0e READ ON ITS OWN HEAD, FROZEN with the gate: asserted ONLY against the gate's
     * document. SPLIT 2026-12-19 (the Voidren set): this head loads 36 armor ({@link GateSolarDivergenceNumbersTest#MAIN_DEV}).
     */
    static final String GATE_FOURTH_UPDATE_OWN_HEAD_MAIN_DEV = "Loaded 35 abilities, 73 visuals, 5 statuses, 7 elements,"
            + " 50 enchants, 28 pools, 8 fragments, 7 aspects, 45 weapons, 2 shields, 32 armor, 29 tools, 10 accessories,"
            + " 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes";

    /**
     * R0e: every content line of a dev boot at this head, executed through the dev-on walk; the main line quoted whole.
     * SPLIT 2026-12-19 (the Voidren set): every line but the main one is still the gate's; the main line is checked live
     * against MAIN_DEV, and the gate's document keeps its own head's, {@link #GATE_FOURTH_UPDATE_OWN_HEAD_MAIN_DEV}.
     */
    @Test
    void r0_theDevLoadedLines_atThisHead() throws Exception {
        List<String> dev = GateSecondUpdateNumbersTest.devOnLoadedLines();
        dev.forEach(l -> System.out.println("G4DEV " + l));
        assertEquals(GateSolarDivergenceNumbersTest.MAIN_DEV, dev.getLast());
        // SPLIT 2026-12-21 (update 7, the fight's waves): the fight's line is read as the gate's own head printed it.
        for (String l : dev.subList(0, dev.size() - 1)) inDoc("`" + GateSixthUpdateNumbersTest.atGateHead(l) + "`");
        inDoc("`" + GATE_FOURTH_UPDATE_OWN_HEAD_MAIN_DEV + "`");
        // RESTATED 2026-12-21 (Levitate, update 7 piece o: + levitate, + levitate_cast and levitate_end): 32 abilities became 33 and 76 visuals 78, read back here.
        assertEquals(GATE_FOURTH_UPDATE_OWN_HEAD_MAIN_DEV,
                // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
                // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
                // Joined 2026-12-22: 58 -> 59 enchants (Mana Siphon on Time Bomb: + mana_siphon) at this position in the line
                // Joined 2026-12-22: 6 -> 7 aspects (a no-op replace, as p says) (Time Bomb on Levitate) at this position in the line
                // Joined 2026-12-22: 33 -> 34 abilities and 78 -> 80 visuals (Levitate on Inferno: + levitate, + levitate_cast, + levitate_end) at this position in the line
                // Joined 2026-12-22: 56 -> 58 enchants (Mark, Arcane Battery), 32 -> 33 abilities and 76 -> 78 visuals (Inferno) at this position in the line
                // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 -> 46 weapons, read back to the gate's 45
                // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 -> 47 weapons, read back to the gate's 45
                // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 -> 48 weapons and 80 -> 83 visuals, read back to the gate's 45 and 73
                // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 -> 49 weapons, read back to the gate's 45
                // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals
                dev.getLast().replace(" 37 armor, ", " 32 armor, ").replace(" 49 weapons, ", " 45 weapons, ").replace(" 85 visuals, ", " 73 visuals, ")   // RESTATED 2026-12-22 (the Beehive: + beehive): 44 -> 45 weapons at this head, the gate's own 45, so the weapons replace is a no-op now. RESTATED 2026-12-22 (Inferno, update 7: + inferno, + inferno_trail, + inferno_flash): 32 -> 33 abilities, 76 -> 78 visuals
                        // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
                        // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
                        // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
                        // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals. The gate ran on 35 too, so the abilities replace is a no-op at this head; kept because the next ability added restates its left side
                        .replace(" 64 enchants, ", " 50 enchants, ").replace("Loaded 35 abilities, ", "Loaded 35 abilities, ").replace(" 24 pools, ", " 28 pools, ").replace(" 9 fragments, ", " 8 fragments, ").replace(" 6 aspects, ", " 7 aspects, "),   // RESTATED 2026-12-21 (Time Bomb, update 7 piece p: + time_bomb): this head loads 7 aspects again, so the 6 -> 7 replace is now a no-op, kept for the record. RESTATED 2026-12-20 (Purify, update 6 piece three: - lingering_sun): 7 aspects became 6. RESTATED 2026-12-20 (Shatter Step, update 6 piece two: + fragment_ember_step): 8 fragments became 9. RESTATED 2026-12-20 (Kinetic removed as a class element, update 6 piece one: - 3 placeholder_*_kinetic abilities, - 4 *_kinetic pools)   // RESTATED 2026-12-22 (Blaze Train, update 7): + blaze_train, 59 -> 60 enchants)
                          // RESTATED 2026-12-22 (Mana Siphon, update 7): + mana_siphon, 58 -> 59 enchants)   // RESTATED 2026-12-22 (Fireball, update 7): + fireball, 58 -> 59 enchants)   // RESTATED 2026-12-21 (Arcane Battery, update 7): + arcane_battery, 57 -> 58 enchants)   // RESTATED 2026-12-21 (Mark, update 7): + mark, 56 -> 57 enchants)   // RESTATED 2026-12-21 (Smelting Touch, update 7): + smelting_touch, 55 -> 56 enchants)   // RESTATED 2026-12-21 (Fragmentation, update 7: + fragmentation, 54 -> 55 enchants)   // RESTATED 2026-12-20 (Mending, update 6: + mending, 53 -> 54 enchants)   // RESTATED 2026-12-20 (Looting and Critical, update 6: + looting, + critical, 51 -> 53 enchants)   // RESTATED 2026-12-20 (Soul Siphon, update 6: + soul_siphon, 50 -> 51 enchants)   // RESTATED 2026-12-19 (- voidren_eye, deleted: 45 -> 44 weapons); RESTATED 2026-12-19 (the Blaze Lantern polish: + 3 fireball visuals, 73 -> 76); RESTATED 2026-12-19 (the elytra: + 1 armor, 36 -> 37)
                "control: only the armour, weapon and visual counts moved from the gate's line");
    }

    static Logger capturing(List<String> lines) {
        Logger log = quiet();
        log.addHandler(new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord r) { lines.add(r.getLevel() + " " + r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return log;
    }

    /**
     * R0e2: the three loaders outside the dev-on walk, on the shipped files (each the plugin's own call, RpgPlugin's
     * onEnable, READ): durability.yml, repair.yml (asked whether each name is a material: every shipped name is), and
     * loot/world/ (asked of the server's mobs and chests: every shipped name is; a refusal would print WARNING here).
     */
    @Test
    void r0_theDurabilityRepairAndWorldDropLines() throws Exception {
        List<String> lines = new java.util.ArrayList<>();
        new DurabilityLoader(capturing(lines)).load(CONTENT.resolve("durability.yml").toFile(), () -> null);
        new io.github.butterflysmp.rpg.paper.content.RepairLoader(capturing(lines), n -> true)
                .load(CONTENT.resolve("repair.yml").toFile(), () -> null);
        new io.github.butterflysmp.rpg.paper.content.WorldDropLoader(capturing(lines), id -> true, id -> false, m -> true,
                c -> true).loadAll(CONTENT.resolve("loot").resolve("world").toFile());
        lines.forEach(l -> System.out.println("G4LOAD " + l));
        assertTrue(lines.stream().allMatch(l -> l.startsWith("INFO Loaded ")), lines.toString());
        assertEquals(3, lines.size(), lines.toString());
        // SPLIT 2026-12-19 (the elytra, E7: + the row elytra: [phantom_membrane]): this head loads 6 items and 24 materials;
        // the gate's document keeps its own head's 5 and 23, FROZEN here.
        assertTrue(lines.contains("INFO Loaded repair: 9 families, 6 items, 24 materials"), lines.toString());
        // RESTATED 2026-12-21 (u7/j-eye-item; Ben: "Rare drop from enderman, 1 in 250"): the world drops' line is read back
        // at the gate's 16 rules through beforeTheEye, which asserts this head's 17 first.
        for (String l : lines) {
            inDoc("`" + beforeTheEye(l.substring("INFO ".length())).replace("Loaded repair: 9 families, 6 items, 24 materials",
                    "Loaded repair: 9 families, 5 items, 23 materials") + "`");
        }
    }

    /** R0g: the pack this head serves. */
    @Test
    void r0_thePackLine() throws Exception {
        var built = io.github.butterflysmp.rpg.paper.mining.PackBytes.fromJar();
        String line = io.github.butterflysmp.rpg.paper.mining.PackBytes.line("pack/rpg-pack.zip", built);
        System.out.println("G4PACK " + line);
        // RESTATED 2026-12-20 (the Blast Fungus item piece; Ben: "I also have a texture for it"): the pack gained his Blast
        // Fungus picture, its model and item definition, so this head's line moved. The gate's own line, which it keeps,
        // is the one before; the gate file is unchanged.
        assertEquals(GateSecondUpdateNumbersTest.THIS_HEADS_PACK_LINE, line);
        inDoc("`PACK file=pack/rpg-pack.zip sha1=382ea14fc7708d369098c1f8b902b1c74f0febef bytes=31826`");
    }

    // ---- Ben's time ----

    @Test
    void bensTime_theWaitsClock() throws IOException {
        long total = 0;
        Map<String, Long> fam = new LinkedHashMap<>();
        var gate = GateFourthUpdateCommandTest.loaded().gates().get(GateFourthUpdateCommandTest.GATE);
        for (Scenario s : gate) {
            List<String> st = s.steps().stream().map(x -> x.verb() + " " + x.arg()).toList();
            long[] c = GateSolarDivergenceNumbersTest.clock(st);
            long t = c.length == 0 ? 0 : c[c.length - 1];
            String family = s.row().equals("setup") ? "setup" : s.row().replaceAll("\\d+$", "");
            fam.merge(family, t, Long::sum);
            total += t;
        }
        System.out.println("G4CLOCK total=" + total + " " + fam);
        inDoc("The waits sum to " + total + " ticks");
        for (var e : fam.entrySet()) inDoc("| " + e.getKey() + " | " + e.getValue() + " |");
    }
}
