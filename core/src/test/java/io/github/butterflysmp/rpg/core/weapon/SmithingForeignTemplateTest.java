package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RULING A's consequence (the seat's addendum 1 to the tools brief, 2026-12-02): ARMOR JOINS THE TABLE, and armor alone has a
 * vanilla smithing use besides the upgrade: a TRIM, at a template no declared upgrade uses. So the table asks a minted armor
 * piece's id only at a template it DECLARES ({@link SmithingUpgrades#declaresTemplate}); at a trim the piece is vanilla's, as
 * it is today. {@code decide} is unchanged, so a minted weapon or tool is refused at any template with no rule, as before.
 */
class SmithingForeignTemplateTest {

    private static final String UPGRADE = "netherite_upgrade_smithing_template";
    private static final String INGOT = "netherite_ingot";

    private static SmithingUpgrades shipped() {
        return new SmithingUpgrades(List.of(
                new SmithingUpgrades.Upgrade("diamond_sword", UPGRADE, INGOT, "netherite_sword"),
                new SmithingUpgrades.Upgrade("diamond_chestplate", UPGRADE, INGOT, "netherite_chestplate")));
    }

    @Test
    void theTableDeclaresItsUpgradesTemplate_andNoTrim() {
        assertTrue(shipped().declaresTemplate(UPGRADE));
        assertTrue(shipped().declaresTemplate("minecraft:NETHERITE_UPGRADE_SMITHING_TEMPLATE"), "normalised as decide's");
        assertFalse(shipped().declaresTemplate("coast_armor_trim_smithing_template"), "a trim is vanilla's");
        assertFalse(shipped().declaresTemplate(null), "an empty slot");
        assertFalse(new SmithingUpgrades(List.of()).declaresTemplate(UPGRADE), "an empty table declares nothing");
        // Mutation: declaresTemplate answering true for any template -> the trim row reddens.
    }

    @Test
    void decideIsUnchanged_aMintedBaseWithNoRuleIsRefusedAtAnyTemplate() {
        assertEquals(SmithingUpgrades.Kind.REFUSE, shipped().decide("iron_chestplate", UPGRADE, INGOT).kind());
        assertEquals(SmithingUpgrades.Kind.REFUSE,
                shipped().decide("iron_chestplate", "coast_armor_trim_smithing_template", "lapis_lazuli").kind(),
                "decide alone would refuse a trim; the paper side never asks it for armor at a trim");
        assertEquals(new SmithingUpgrades.Decision(SmithingUpgrades.Kind.UPGRADE, "netherite_chestplate"),
                shipped().decide("diamond_chestplate", UPGRADE, INGOT));
    }
}
