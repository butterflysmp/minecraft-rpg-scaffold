package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.accessory.AccessoryLoreLines;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantCost;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantLoreLines;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.xp.XpCurve;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import io.github.butterflysmp.rpg.paper.menu.AccessoryTable;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.WearerStatEnchants;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * EVERY FIGURE GATE-mana-necklace.md PRINTS, EXECUTED (the seat's rule: a figure in a gate is executed, never derived by
 * hand). On the SHIPPED content (the necklace, Mana Bank, the Keen Charm).
 */
class ManaNecklaceGateArithmeticTest {

    /** RpgPlugin.MAX_MANA, the base pool every player has; his level adds none (LevelBonus: MAX_MANA 0.0). */
    static final double BASE = 100.0;

    private static EnchantRegistry enchants() {
        return ManaNecklaceContentTestAccess.shippedEnchants();
    }

    private static AccessoryDefinition necklace() {
        return ManaNecklaceContentTestAccess.shippedAccessory("mana_necklace");
    }

    private static double worn(int level) {
        return WearerStatEnchants.contribution(EnchantState.guaranteed("mana_bank", level), enchants(), EnchantEffect.MAX_MANA);
    }

    @Test
    void theMaxManaReadings_MN2_MN4_MN6_MN7() {
        assertEquals(100.0, BASE, "carried, held, taken off: max=100.000");
        assertEquals(110.0, BASE + worn(1), "MN2 worn at I: max=110.000");
        assertEquals(130.0, BASE + worn(3), "MN4 worn at III: max=130.000");
        assertEquals(120.0, BASE + worn(1) + worn(1), "MN7 two at I, each contributes: max=120.000");
        assertEquals(130.0, BASE + worn(3), "MN6 armor's Mana Bank III on a chestplate (the same one function): max=130.000");
    }

    @Test
    void theTablesPricesAndWallets_MN3() {
        assertEquals(910, EnchantCost.xpPoints(2, 0), "II at bookshelf power 0 (the Nexus screen)");
        assertEquals(2920, EnchantCost.xpPoints(3, 0), "III");
        assertEquals(910, XpCurve.totalForLevel(25), "xp set 25 levels, 0 points: wallet 910 = II's price");
        assertEquals(List.of(0, 0), List.of(XpCurve.levelFor(910 - 910), (int) (XpCurve.progressFor(0) * 1000)),
                "after II: 0 levels, 0 points");
        assertEquals(2727, XpCurve.totalForLevel(39), "xp set 39 levels: 2727 < 2920, refused, 39 / 0 unchanged");
        assertEquals(2920, XpCurve.totalForLevel(40), "xp set 40 levels: 2920 = III's price, then 0 / 0");
        assertEquals(55, XpCurve.totalForLevel(5), "xp set 5 levels: at III a click is FREE, 5 / 0 unchanged");
    }

    @Test
    void theTablesOneCell_MN3() {
        EnchantDefinition mb = enchants().find("mana_bank").orElseThrow();
        GearClass line = AccessoryTable.lineClass(GearClass.ACCESSORY, mb);
        assertEquals(List.of("Mana Bank I", "+10 Max Mana", "Click to raise its level -- 910 XP."),
                List.of(EnchantLoreLines.label("Mana Bank", 1, 3), EnchantEffectLine.bare(mb, 1, line),
                        "Click to raise its level -- " + EnchantCost.xpPoints(2, 0) + " XP."));
        assertEquals(List.of("Mana Bank II", "+20 Max Mana", "Click to raise its level -- 2920 XP."),
                List.of(EnchantLoreLines.label("Mana Bank", 2, 3), EnchantEffectLine.bare(mb, 2, line),
                        "Click to raise its level -- " + EnchantCost.xpPoints(3, 0) + " XP."));
        assertEquals(List.of("Mana Bank III", "+30 Max Mana"),
                List.of(EnchantLoreLines.label("Mana Bank", 3, 3), EnchantEffectLine.bare(mb, 3, line)));
        assertEquals(" (+20 Max Mana)", EnchantEffectLine.of(mb, 2, line), "the level-up reply's tail");
    }

    @Test
    void theTooltips_MN1_MN4_MN6() {
        List<String> atI = plain(AccessoryLore.build(necklace(), GuaranteedEnchant.minted(necklace().enchants().get(0)),
                enchants()));
        assertEquals(List.of("Mana Bank I", "", "Mana: +10", "", "A deep blue stone on a fine chain.",
                "It holds what you spend.", "", "Common Accessory"), atI);   // 2026-12-20, Artifacts: was "Common Universal Accessory"
        List<String> atIII = plain(AccessoryLore.build(necklace(), EnchantState.guaranteed("mana_bank", 3), enchants()));
        assertEquals(List.of("Mana Bank III", "", "Mana: +30", "", "A deep blue stone on a fine chain.",
                "It holds what you spend.", "", "Common Accessory"), atIII);   // 2026-12-20, Artifacts: was "Common Universal Accessory"
        // 2026-11-30, AFTER this gate was read (the seat's D4): the Keen Charm is a dev item and gains ONE last line, "Dev
        // item". MN6 as frozen (GATE-mana-necklace.md, read on f6aa7940) predicted the six lines above it, which are unchanged.
        assertEquals(List.of("+5% Crit Chance", "", "It finds the gap for you.", "", "Uncommon Accessory",   // 2026-12-20, Artifacts: was "Uncommon Universal Accessory"
                        "Dev item"),
                plain(AccessoryLore.build(ManaNecklaceContentTestAccess.shippedAccessory("keen_charm"))),
                "unchanged but for D4's last line");
    }

    @Test
    void theSheetLinesAndTheStoredName_MN2_MN4_MN6_MN7() {
        AccessoryDefinition n = necklace();
        assertEquals("Mana Necklace: Mana Bank I, +10 Max Mana", AccessoryLoreLines.sheetLine("Mana Necklace", n, "",
                List.of(EnchantLoreLines.label("Mana Bank", 1, 3), AccessoryLoreLines.modifier(AccessoryStat.MAX_MANA, worn(1), ""))));
        assertEquals("Mana Necklace: Mana Bank III, +30 Max Mana", AccessoryLoreLines.sheetLine("Mana Necklace", n, "",
                List.of(EnchantLoreLines.label("Mana Bank", 3, 3), AccessoryLoreLines.modifier(AccessoryStat.MAX_MANA, worn(3), ""))));
        assertEquals("Keen Charm: +5% Crit Chance", AccessoryLoreLines.sheetLine("Keen Charm",
                ManaNecklaceContentTestAccess.shippedAccessory("keen_charm"), ""));
        assertEquals("mana_necklace(mana_bank=3)", SelfTestSnapshot.enchantedName("mana_necklace", "mana_bank", 3));
        assertEquals("mana_necklace(mana_bank=1)", SelfTestSnapshot.enchantedName("mana_necklace", "mana_bank", 1));
    }

    private static List<String> plain(List<net.kyori.adventure.text.Component> lore) {
        return lore.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }
}
