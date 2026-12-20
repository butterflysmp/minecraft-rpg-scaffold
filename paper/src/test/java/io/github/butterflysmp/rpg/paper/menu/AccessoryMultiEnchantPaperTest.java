package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.combat.ManaRegen;
import io.github.butterflysmp.rpg.core.combat.StatsSheetLines;
import io.github.butterflysmp.rpg.core.enchant.EnchantCost;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.AccessoryRegistry;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.accessory.Accessories;
import io.github.butterflysmp.rpg.paper.content.AccessoryLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryItems;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.WearerStatEnchants;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SEVERAL GUARANTEED ENCHANTS ON ONE ACCESSORY, the paper half (the seat's brief of 2026-11-30, M1 M4 M5 M6 M7 M8): the
 * loader, the table, the one value function, the tooltip, the sheet, the shipped necklace. Every enchant number is the
 * SHIPPED file's ({@code ManaNecklaceContentTestAccess}), never a fixture's. The core half is
 * {@code AccessoryMultiEnchantTest}. In this package because {@code EnchantCharge} is package-private.
 */
class AccessoryMultiEnchantPaperTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();

    private Logger capturing() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return log;
    }

    private static EnchantRegistry shipped() {
        return ManaNecklaceContentTestAccess.shippedEnchants();
    }

    private static AccessoryDefinition necklace() {
        return ManaNecklaceContentTestAccess.shippedAccessory("mana_necklace");
    }

    private AccessoryRegistry load(String enchantsYaml) throws IOException {
        Files.writeString(dir.resolve("probe.yml"), "display_name: \"Probe\"\nrarity: common\nmaterial: echo_shard\n"
                + "slot: accessory\nenchants:\n" + enchantsYaml, StandardCharsets.UTF_8);
        EnchantRegistry enchants = shipped();
        return new AccessoryLoader(capturing(), 100.0, enchants::find).loadAll(dir.toFile(), id -> false);
    }

    private String onlyWarning() {
        return warnings.stream().filter(w -> w.contains("probe.yml")).findFirst()
                .orElseThrow(() -> new AssertionError("no skip line: " + warnings));
    }

    private static String entry(String id, int startsAt) {
        return "  - id: " + id + "\n    starts_at: " + startsAt + "\n";
    }

    private static List<String> plain(List<Component> lore) {
        return lore.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    private static EnchantState both(int bank, int battery) {
        EnchantState s = GuaranteedEnchant.minted(necklace().enchants());
        if (bank > 1) s = s.withLevel(0, 0, bank);
        if (battery > 0) s = s.withLevel(1, 0, battery).withActive(1, 0);
        return s;
    }

    // ---- M1: the loader ----

    @Test
    void m1_theLoaderTakesTwoInOrder_andRefusesByNameMoreThanTheColumnsOrTheSameIdTwice() throws IOException {
        AccessoryRegistry r = load(entry("mana_bank", 1) + entry("mana_battery", 0));
        assertEquals(List.of(new AccessoryEnchant("mana_bank", 1), new AccessoryEnchant("mana_battery", 0)),
                r.find("probe").orElseThrow().enchants(), "" + warnings);

        warnings.clear();
        load(entry("mana_bank", 1) + entry("mana_battery", 0) + entry("growth", 0) + entry("protection", 0)
                + entry("soul_bank", 0));
        assertTrue(onlyWarning().contains("declares 5 enchants; the enchanting table has 4 enchant columns"), onlyWarning());

        warnings.clear();
        load(entry("mana_bank", 1) + entry("mana_bank", 0));
        assertTrue(onlyWarning().contains("declares enchant 'mana_bank' twice"), onlyWarning());
    }

    @Test
    void m1_theColumnCountTheDefinitionReadsIsTheTables() {
        assertEquals(EnchantMenuLayout.SLOTS, EnchantRoll.SLOTS, "the definition's cap is the table's column count");
    }

    @Test
    void m2_theLoaderRefusesALaterEntryThatStarts_quotingBen() throws IOException {
        load(entry("mana_bank", 1) + entry("mana_battery", 1));
        assertTrue(onlyWarning().contains("only the first column enchant starts"), onlyWarning());
        warnings.clear();
        load(entry("mana_bank", 0) + entry("mana_battery", 0));
        assertTrue(onlyWarning().contains("only the first column enchant starts"), onlyWarning());
    }

    // ---- M8: the shipped necklace ----

    @Test
    void m8_theShippedNecklaceDeclaresBankThenBattery_andMintsBankIActive_batteryLocked() {
        assertEquals(List.of(new AccessoryEnchant("mana_bank", 1), new AccessoryEnchant("mana_battery", 0)),
                necklace().enchants(), "Ben: \"First Column Mana Bank, second Mana Battery\"");
        EnchantState minted = GuaranteedEnchant.minted(necklace().enchants());
        assertEquals(1, minted.activeLevel("mana_bank"));
        assertEquals(0, minted.activeLevel("mana_battery"), "Ben: \"only the first column enchant starts\"");
        assertTrue(minted.slots().get(1).candidates().get(0).isLocked());
        assertEquals(1, minted.slots().get(1).candidates().size(), "the slot's ONE candidate: no pool");
    }

    @Test
    void m8_bothShippedEnchantsAreUnchanged() {
        EnchantDefinition bank = shipped().find("mana_bank").orElseThrow();
        EnchantDefinition battery = shipped().find("mana_battery").orElseThrow();
        assertEquals(List.of(10, 20, 30), bank.valueByLevel());
        assertEquals(List.of(1, 2, 3), battery.valueByLevel(), "per FIVE seconds, unchanged");
        assertEquals(3, battery.maxLevel());
        assertEquals(EnchantEffect.MANA_REGEN, battery.effect());
        assertEquals(GearClass.ARMOR, battery.gearClass(), "armor's Mana Battery untouched: still an armor enchant");
    }

    // ---- M4: the table, each column on its own ----

    @Test
    void m4_columnTwoIsAnUnlockAtTheSharedPrice_andTheUnlockMakesItActive() {
        EnchantDefinition battery = shipped().find("mana_battery").orElseThrow();
        EnchantState minted = GuaranteedEnchant.minted(necklace().enchants());
        EnchantClickIntent intent = EnchantClickIntent.of(minted.slots().get(1), 0, battery);
        assertEquals(EnchantClickIntent.UNLOCK, intent);
        assertEquals(1, EnchantCharge.targetLevel(intent, 0));
        assertEquals(352, EnchantCost.xpPoints(EnchantCharge.targetLevel(intent, 0), 0), "unlock to I at power 0");
        assertEquals(910, EnchantCost.xpPoints(2, 0), "II");
        assertEquals(2920, EnchantCost.xpPoints(3, 0), "III");
        // The gate's wallets (row 3), each staged at 0 points, EXECUTED: 16 levels buys I exactly, 15 does not; 25 buys II
        // exactly; 40 buys III exactly, 39 does not.
        java.util.function.IntUnaryOperator wallet = levels -> io.github.butterflysmp.rpg.core.xp.XpCurve.totalPoints(levels, 0);
        assertEquals(List.of(352, 315, 910, 2920, 2727),
                List.of(wallet.applyAsInt(16), wallet.applyAsInt(15), wallet.applyAsInt(25), wallet.applyAsInt(40),
                        wallet.applyAsInt(39)));
        // The menu's UNLOCK arm, withLevel then withActive (EnchantMenu.applyCandidateClick).
        EnchantState unlocked = minted.withLevel(1, 0, 1).withActive(1, 0);
        assertEquals(1, unlocked.activeLevel("mana_battery"));
        assertEquals(minted.slots().get(0), unlocked.slots().get(0), "column 1 untouched by a click in column 2");
    }

    /**
     * THE TABLE READS ITS STATE BACK THROUGH THE M5 RULE ({@code EnchantMenu.stateOf} -> {@code AccessoryItems.honoured}),
     * so every state a click can produce must be one that rule KEEPS, or the purchase would be undone on the next read.
     */
    @Test
    void m4_everyStateTheClicksCanReachIsKeptByTheRead_andAClickInOneColumnNeverMovesTheOther() {
        List<AccessoryEnchant> declared = necklace().enchants();
        EnchantRegistry r = shipped();
        for (int bank = 1; bank <= 3; bank++) {
            for (int battery = 0; battery <= 3; battery++) {
                EnchantState s = both(bank, battery);
                assertSame(s, AccessoryItems.honoured(declared, s, r), bank + "/" + battery + " is kept");
                if (bank < 3) {
                    EnchantState up = s.withLevel(0, 0, bank + 1);
                    assertEquals(s.slots().get(1), up.slots().get(1), "raising Mana Bank does not move Mana Battery");
                }
                if (battery >= 1 && battery < 3) {
                    EnchantState up = s.withLevel(1, 0, battery + 1);
                    assertEquals(s.slots().get(0), up.slots().get(0), "raising Mana Battery does not move Mana Bank");
                }
            }
        }
        EnchantDefinition bank = r.find("mana_bank").orElseThrow();
        EnchantDefinition battery = r.find("mana_battery").orElseThrow();
        EnchantState top = both(3, 3);
        assertEquals(EnchantClickIntent.AT_MAX, EnchantClickIntent.of(top.slots().get(0), 0, bank));
        assertEquals(EnchantClickIntent.AT_MAX, EnchantClickIntent.of(top.slots().get(1), 0, battery));
        assertEquals(EnchantCharge.FREE, EnchantCharge.targetLevel(EnchantClickIntent.AT_MAX, 3), "a click at III is free");
        // Mutation: GuaranteedEnchant.honours requires level >= 1 (the locked shape refused) -> the battery-0 rows redden.
    }

    @Test
    void m4_eachColumnsCellIsDescribedOnItsEnchantsOwnClass() {
        EnchantDefinition battery = shipped().find("mana_battery").orElseThrow();
        String line = EnchantEffectLine.bare(battery, 1, AccessoryTable.lineClass(GearClass.ACCESSORY, battery));
        assertFalse(line.startsWith("inert"), line);
        assertEquals(line, EnchantEffectLine.bare(battery, 1, GearClass.ARMOR), "read exactly as armor's cell reads");
        // EXECUTED for the gate's row 3: column 2's effect line at I / II / III (a locked cell is described at I), and the
        // reply's effect suffix (EnchantMenu.feedbackFor appends EnchantEffectLine.of).
        List<String> cells = new ArrayList<>();
        List<String> replies = new ArrayList<>();
        for (int level = 1; level <= 3; level++) {
            cells.add(EnchantEffectLine.bare(battery, level, AccessoryTable.lineClass(GearClass.ACCESSORY, battery)));
            replies.add(EnchantEffectLine.of(battery, level, AccessoryTable.lineClass(GearClass.ACCESSORY, battery),
                    id -> java.util.Optional.empty()));
        }
        assertEquals(List.of("+1 Mana Regen/5s", "+2 Mana Regen/5s", "+3 Mana Regen/5s"), cells);
        assertEquals(List.of(" (+1 Mana Regen/5s)", " (+2 Mana Regen/5s)", " (+3 Mana Regen/5s)"), replies);
    }

    @Test
    void m4_theTableTakesTheNecklace_andNeedsNoColumnItDoesNotUse() {
        assertTrue(AccessoryTable.accepts(necklace()));
        EnchantState minted = GuaranteedEnchant.minted(necklace().enchants());
        assertEquals(2, minted.slots().size(), "two columns, so the render loop paints two and leaves the other two");
        for (int slot = 0; slot < minted.slots().size(); slot++) {
            assertFalse(minted.slots().get(slot).candidates().isEmpty(),
                    "no empty slot, so no \"No weapon enchant\" marker is painted (renderEmptyMarkers)");
        }
    }

    // ---- M6: Mana Battery as a wearer stat, one function for armor and the accessory ----

    @Test
    void m6_theOneFunctionGivesManaBatteryPerSecond_throughTheOneConversion_atEachLevel() {
        EnchantRegistry r = shipped();
        for (int level = 1; level <= 3; level++) {
            double got = WearerStatEnchants.contribution(EnchantState.guaranteed("mana_battery", level), r,
                    EnchantEffect.MANA_REGEN);
            // Armor's scan's expression before this change, executed, not predicted: the numbers are unchanged.
            assertEquals(ManaRegen.contribution(ManaRegen.perSecondFromPerFiveSeconds(level)), got, "level " + level);
            assertEquals("+" + level + StatsSheetLines.RATE_SUFFIX, "+" + StatsSheetLines.perFiveSecondsBonus(got),
                    "the sheet's unit reads " + level + " per 5 s");
        }
        assertEquals(0.0, WearerStatEnchants.contribution(GuaranteedEnchant.minted(necklace().enchants()), r,
                EnchantEffect.MANA_REGEN), "locked: no source at all (absent, never zero-written)");
        // Mutation: the MANA_REGEN arm returns the bonus unconverted -> every level row reddens.
    }

    @Test
    void m6_armorsManaBatteryAndTheWornReadBothCallTheOneFunction_andNeitherCopiesTheConversion() throws IOException {
        String armor = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/health/ManaBatteryModifierItems.java"));
        String worn = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/accessory/Accessories.java"));
        for (String src : List.of(armor, worn)) {
            assertTrue(src.contains("WearerStatEnchants.contribution("), "calls the one function");
            assertFalse(src.contains("perSecondFromPerFiveSeconds("), "and does not copy its conversion");
            assertFalse(src.contains("EnchantValues.totalFor("), "nor its sum");
        }
        // Mutation: put the old totalFor + conversion back into ManaBatteryModifierItems -> reddens.
    }

    // ---- M3 / M7: what is worn, and the sheet ----

    @Test
    void m3_aWornNecklaceContributesEachActiveEnchant_andALockedOneNothing() {
        EnchantRegistry r = shipped();
        List<AccessoryEnchant> declared = necklace().enchants();
        Accessories.WornEnchants fresh = Accessories.wornEnchants(declared, GuaranteedEnchant.minted(declared), r);
        assertEquals(Map.of(AccessoryStat.MAX_MANA, 10.0), fresh.stats(), "fresh: +10 max mana, mana regen untouched");
        assertEquals(List.of(List.of("Mana Bank I", "+10 Max Mana")), fresh.sheetParts());

        Accessories.WornEnchants top = Accessories.wornEnchants(declared, both(3, 3), r);
        double regen = WearerStatEnchants.contribution(EnchantState.guaranteed("mana_battery", 3), r, EnchantEffect.MANA_REGEN);
        assertEquals(Map.of(AccessoryStat.MAX_MANA, 30.0, AccessoryStat.MANA_REGEN, regen), top.stats());
        assertEquals(List.of(List.of("Mana Bank III", "+30 Max Mana"), List.of("Mana Battery III", "+3/5s Mana Regen")),
                top.sheetParts(), "one source line each (M7); wording SEAT PLACEHOLDER");
        // An old one-slot necklace at III worn: its Mana Bank is kept, Mana Battery is locked.
        Accessories.WornEnchants old = Accessories.wornEnchants(declared, EnchantState.guaranteed("mana_bank", 3), r);
        assertEquals(Map.of(AccessoryStat.MAX_MANA, 30.0), old.stats());
        // Mutation: wornEnchants reads only declared.get(0) -> the top rows redden.
    }

    @Test
    void m7_theTooltip_freshIsUnchanged_lockedBatteryNotShown_andBothAtIIIInColumnOrder() {
        EnchantRegistry r = shipped();
        AccessoryDefinition n = necklace();
        List<String> fresh = plain(AccessoryLore.build(n, GuaranteedEnchant.minted(n.enchants()), r));
        assertEquals(List.of("Mana Bank I", "", "Mana: +10", "",
                "A deep blue stone on a fine chain.", "It holds what you spend.", "", "Common Accessory"), fresh,   // 2026-12-20, Artifacts: was "Common Universal Accessory"
                "READ: gear's tooltip lists ACTIVE enchants only (EnchantLore.lines reads effective()); a locked one is absent");
        assertEquals(List.of("Mana Bank II", "Mana Battery I", "", "Mana: +20", "Mana Regen: +1/5s", "",
                "A deep blue stone on a fine chain.", "It holds what you spend.", "", "Common Accessory"),   // 2026-12-20, Artifacts: was "Common Universal Accessory"
                plain(AccessoryLore.build(n, both(2, 1), r)));
        assertEquals(List.of("Mana Bank III", "Mana Battery III", "", "Mana: +30", "Mana Regen: +3/5s", 
                "", "A deep blue stone on a fine chain.", "It holds what you spend.", "", "Common Accessory"),   // 2026-12-20, Artifacts: was "Common Universal Accessory"
                plain(AccessoryLore.build(n, both(3, 3), r)));
        assertNotEquals(plain(AccessoryLore.build(n, both(3, 0), r)), plain(AccessoryLore.build(n, both(3, 3), r)),
                "control: the battery's lines are driven by its state");
        // Mutation: the MANA_REGEN arm removed from AccessoryLore -> the "Mana Regen" rows redden.
    }

}
