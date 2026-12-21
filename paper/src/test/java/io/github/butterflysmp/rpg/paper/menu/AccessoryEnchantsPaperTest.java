package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.accessory.AccessorySlotKind;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantCost;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.AccessoryRegistry;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.paper.content.AccessoryLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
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
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ENCHANTABLE ACCESSORIES, the paper half (the seat's brief of 2026-11-30): the loader (E1, E2), the one value function
 * (E5), the table's click and prices (E4), the tooltip (E7) and how a worn item's level is stored (E6). The core half is
 * {@code AccessoryEnchantsTest}. In this package because {@code EnchantCharge} is package-private.
 */
class AccessoryEnchantsPaperTest {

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

    /** Mana Bank as shipped: max 3, armor, 10 / 20 / 30. */
    static EnchantDefinition manaBank() {
        return new EnchantDefinition("mana_bank", "Mana Bank", 3, EnchantEffect.MAX_MANA, GearClass.ARMOR,
                List.of(10, 20, 30), "lapis_lazuli");
    }

    static EnchantRegistry registry(EnchantDefinition... defs) {
        EnchantRegistry r = new EnchantRegistry();
        for (EnchantDefinition d : defs) r.register(d);
        return r;
    }

    private AccessoryRegistry load(String yaml, EnchantRegistry enchants) throws IOException {
        Files.writeString(dir.resolve("probe.yml"), yaml, StandardCharsets.UTF_8);
        return new AccessoryLoader(capturing(), 100.0, enchants::find).loadAll(dir.toFile(), id -> false);
    }

    private static final String HEAD = "display_name: \"Probe\"\nrarity: common\nmaterial: echo_shard\nslot: accessory\n";

    private String onlyWarning() {
        return warnings.stream().filter(w -> w.contains("probe.yml")).findFirst()
                .orElseThrow(() -> new AssertionError("no skip line: " + warnings));
    }

    // ---- E1, E2: the loader ----

    @Test
    void e1_aDeclaredLoadedEnchantLoads() throws IOException {
        AccessoryRegistry r = load(HEAD + "enchants:\n  - id: mana_bank\n    starts_at: 1\n", registry(manaBank()));
        assertEquals(List.of(new AccessoryEnchant("mana_bank", 1)), r.find("probe").orElseThrow().enchants(), "" + warnings);
    }

    @Test
    void e1_anUnknownEnchantIsRefusedByName() throws IOException {
        load(HEAD + "enchants:\n  - id: mana_vault\n    starts_at: 1\n", registry(manaBank()));
        assertTrue(onlyWarning().contains("'mana_vault', which is not a loaded enchant"), onlyWarning());
        // Mutation: drop the orElseThrow (use a null def) -> reddens with an NPE, not this line.
    }

    @Test
    void e1_startsAtAboveTheEnchantsMaxLevelIsRefusedByName() throws IOException {
        EnchantDefinition two = new EnchantDefinition("mana_bank", "Mana Bank", 2, EnchantEffect.MAX_MANA, GearClass.ARMOR,
                List.of(10, 20), "lapis_lazuli");
        load(HEAD + "enchants:\n  - id: mana_bank\n    starts_at: 3\n", registry(two));
        assertTrue(onlyWarning().contains("above its max_level 2"), onlyWarning());
    }

    @Test
    void e1_theSameEnchantTwiceIsRefused_andAModifierBesideOneToo() throws IOException {
        // Refused as "two entries" (MAX_ENCHANTS, Ben's "2. We'll come back to this later") until the seat's M1 lifted the
        // cap, 2026-11-30; refused now because it is the same enchant twice (AccessoryMultiEnchantPaperTest m1_*).
        load(HEAD + "enchants:\n  - id: mana_bank\n    starts_at: 1\n  - id: mana_bank\n    starts_at: 0\n",
                registry(manaBank()));
        assertTrue(onlyWarning().contains("declares enchant 'mana_bank' twice"), onlyWarning());
        warnings.clear();
        load(HEAD + "modifiers:\n  max_mana: 5\nenchants:\n  - id: mana_bank\n    starts_at: 1\n", registry(manaBank()));
        assertTrue(onlyWarning().contains("The enchants are the only thing right now"), onlyWarning());
    }

    @Test
    void e2_anEnchantWhoseEffectIsNotAWearerStatIsRefusedByName_whateverItsClass() throws IOException {
        EnchantDefinition protection = new EnchantDefinition("protection", "Protection", 3, EnchantEffect.DEFENSE,
                GearClass.ARMOR, List.of(3, 6, 9), "iron_chestplate");
        load(HEAD + "enchants:\n  - id: protection\n    starts_at: 1\n", registry(manaBank(), protection));
        assertTrue(onlyWarning().contains("whose effect defense may not sit on an accessory"), onlyWarning());
        // Control: Mana Bank is class ARMOR and loads (e1_aDeclaredLoadedEnchantLoads): the class does not stop it.
        // Mutation: the wearerStat() == null arm removed -> reddens.
    }

    @Test
    void e1_theTwoArgumentLoaderKnowsNoEnchants() throws IOException {
        Files.writeString(dir.resolve("probe.yml"), HEAD + "enchants:\n  - id: mana_bank\n    starts_at: 1\n");
        new AccessoryLoader(capturing(), 100.0).loadAll(dir.toFile(), id -> false);
        assertTrue(onlyWarning().contains("not a loaded enchant"), onlyWarning());
    }

    // ---- E5: one function for armor and for an accessory ----

    @Test
    void e5_theOneFunctionGivesTheCurveValueAtTheLevel() {
        EnchantRegistry r = registry(manaBank());
        assertEquals(10.0, WearerStatEnchants.contribution(EnchantState.guaranteed("mana_bank", 1), r, EnchantEffect.MAX_MANA));
        assertEquals(20.0, WearerStatEnchants.contribution(EnchantState.guaranteed("mana_bank", 2), r, EnchantEffect.MAX_MANA));
        assertEquals(30.0, WearerStatEnchants.contribution(EnchantState.guaranteed("mana_bank", 3), r, EnchantEffect.MAX_MANA));
        assertEquals(0.0, WearerStatEnchants.contribution(EnchantState.empty(), r, EnchantEffect.MAX_MANA));
        assertThrows(IllegalArgumentException.class,
                () -> WearerStatEnchants.contribution(EnchantState.empty(), r, EnchantEffect.DEFENSE));
    }

    @Test
    void e5_armorAndTheAccessoryReadBothCallTheOneFunction_andNeitherCopiesTheArithmetic() throws IOException {
        String armor = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/health/ManaBankModifierItems.java"));
        String worn = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/accessory/Accessories.java"));
        for (String src : List.of(armor, worn)) {
            assertTrue(src.contains("WearerStatEnchants.contribution("), "calls the one function");
            assertFalse(src.contains("ManaBank.contribution("), "and does not copy its seam");
            assertFalse(src.contains("EnchantValues.totalFor("), "nor its sum");
        }
        // Mutation: put "ManaBank.contribution(bonus)" back into ManaBankModifierItems -> reddens.
    }

    @Test
    void e5_notWhileHeld_theManaBankScanReadsOnlyTheFourArmorSlots() throws IOException {
        String scan = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/health/ManaBankModifierItems.java"));
        assertTrue(scan.contains("for (EquipmentSlot slot : DefenseModifierItems.ARMOR_SLOTS)"), "the scan's one loop");
        String slots = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/health/DefenseModifierItems.java"));
        assertTrue(slots.contains("EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET\n")
                        || slots.contains("EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET\r\n"),
                "ARMOR_SLOTS is the four armor slots, no HAND and no OFF_HAND: a held necklace's Mana Bank is read by nothing");
    }

    // ---- E4: the table ----

    private static AccessoryDefinition necklace() {
        return new AccessoryDefinition("mana_necklace", "Mana Necklace", Rarity.COMMON, "echo_shard",
                AccessorySlotKind.ACCESSORY, null, null, Map.of(), List.of("probe flavour"),
                List.of(new AccessoryEnchant("mana_bank", 1)));
    }

    @Test
    void e4_theTableTakesAnAccessoryThatDeclaresAnEnchant_andNoOther() {
        assertTrue(AccessoryTable.accepts(necklace()));
        AccessoryDefinition keen = new AccessoryDefinition("keen_charm", "Keen Charm", Rarity.UNCOMMON, "echo_shard",
                AccessorySlotKind.ACCESSORY, null, null,
                Map.of(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.CRIT_CHANCE, 0.05), List.of());
        assertFalse(AccessoryTable.accepts(keen), "the eight are still refused");
        assertFalse(AccessoryTable.accepts(null));
    }

    @Test
    void e4_theOneCellLevelsUpToTheCapThenDoesNothing_atTheSamePriceRule() {
        EnchantDefinition mb = manaBank();
        EnchantState one = GuaranteedEnchant.minted(new AccessoryEnchant("mana_bank", 1));
        EnchantClickIntent atI = EnchantClickIntent.of(one.slots().get(0), 0, mb);
        assertEquals(EnchantClickIntent.LEVEL_UP, atI, "active from mint: the click is a level-up, never an unlock");
        assertEquals(2, EnchantCharge.targetLevel(atI, 1));
        EnchantState two = one.withLevel(0, 0, 2);
        assertEquals(EnchantClickIntent.LEVEL_UP, EnchantClickIntent.of(two.slots().get(0), 0, mb));
        assertEquals(3, EnchantCharge.targetLevel(EnchantClickIntent.LEVEL_UP, 2));
        EnchantState three = two.withLevel(0, 0, 3);
        EnchantClickIntent atIII = EnchantClickIntent.of(three.slots().get(0), 0, mb);
        assertEquals(EnchantClickIntent.AT_MAX, atIII, "a further click does nothing");
        assertEquals(EnchantCharge.FREE, EnchantCharge.targetLevel(atIII, 3), "and charges nothing");
    }

    /**
     * THE THREE PRICES, EXECUTED (EnchantCost, the rule every enchant's level uses): XP POINTS to reach a level, at
     * bookshelf power 0 (the Nexus screen, and a table with no shelves) and at the cap 30 (30% off, floored). The
     * necklace never pays I: it comes with it.
     */
    @Test
    void e4_thePricesAreTheSharedRule() {
        assertEquals(List.of(352, 910, 2920),
                List.of(EnchantCost.xpPoints(1, 0), EnchantCost.xpPoints(2, 0), EnchantCost.xpPoints(3, 0)));
        assertEquals(List.of(246, 637, 2044),
                List.of(EnchantCost.xpPoints(1, 30), EnchantCost.xpPoints(2, 30), EnchantCost.xpPoints(3, 30)));
    }

    @Test
    void e4_theCellsEffectLineIsReadOnTheEnchantsOwnClass_notAsInert() {
        EnchantDefinition mb = manaBank();
        assertEquals("+10 Max Mana", EnchantEffectLine.bare(mb, 1, AccessoryTable.lineClass(GearClass.ACCESSORY, mb)));
        assertEquals("+20 Max Mana", EnchantEffectLine.bare(mb, 2, AccessoryTable.lineClass(GearClass.ACCESSORY, mb)));
        assertTrue(EnchantEffectLine.bare(mb, 1, GearClass.ACCESSORY).startsWith("inert"),
                "control: on the accessory's own class the line WOULD read inert");
        // Mutation: lineClass returns gearClass unchanged -> the first two rows redden.
    }

    // ---- E7: the tooltip ----

    private static List<String> plain(List<Component> lore) {
        return lore.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    @Test
    void e7_theTooltipShowsTheEnchantTheWayArmorDoes_andNoModifiersBlock() {
        EnchantRegistry r = registry(manaBank());
        assertEquals(List.of("Mana Bank I", "", "Mana: +10", "", "probe flavour", "",
                        "Common Accessory"),   // 2026-12-20, Artifacts: was "Common Universal Accessory"
                plain(AccessoryLore.build(necklace(), EnchantState.guaranteed("mana_bank", 1), r)));
        assertEquals(List.of("Mana Bank III", "", "Mana: +30", "", "probe flavour", "",
                        "Common Accessory"),   // 2026-12-20, Artifacts: was "Common Universal Accessory"
                plain(AccessoryLore.build(necklace(), EnchantState.guaranteed("mana_bank", 3), r)));
    }

    // ---- E6: the level is in the stored item ----

    @Test
    void e6_theStoreKeepsTheWholeItem_soTheLevelRidesWithIt() throws IOException {
        String equip = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/menu/EquipmentMenu.java"));
        assertTrue(equip.contains("VaultCodec.encode(taken)"), "the Equipment screen stores the WHOLE item");
        String codec = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/vault/VaultCodec.java"));
        assertTrue(codec.contains("serializeAsBytes()"), "as serializeAsBytes: the PDC, enchant blob included");
        String worn = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/accessory/Accessories.java"));
        assertTrue(worn.contains("EnchantItems.read(item.get(), keys)"), "and the worn read takes the level off it");
        String remint = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/weapon/AccessoryItems.java"));
        assertTrue(remint.contains("honoured(declared, EnchantItems.read(oldMeta, adapters.keys()), adapters)"),
                "a re-mint carries the old item's level through GuaranteedEnchant.read");
        // Mutation: remint writes GuaranteedEnchant.minted(declared) instead -> the last row reddens (and in-game, the
        // table's upgrade would be lost on its own re-mint).
    }
}
