package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Has;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Rollable;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.ToolKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code requires: mining_loot} (the seat's ruling on F1, 2026-12-21, option B): Fortune rolls in a tool's Common columns
 * on every digging tool and never on shears. The requirement is met by the {@code miningLoot} quantity alone, which only
 * {@link Has#ofTool} of a digging kind has.
 */
class EnchantRollMiningLootTest {

    private static final List<Rollable> ROSTER = List.of(
            new Rollable("efficiency", GearClass.TOOL),
            new Rollable("fortune", GearClass.TOOL, Requires.MINING_LOOT));

    private static List<String> normal(Has has) {
        return EnchantRoll.normalPoolFor(has, GearClass.TOOL, ROSTER).stream().map(Rollable::enchantId).toList();
    }

    @Test
    void aDiggingToolsCommonPoolOffersFortuneAndShearsDoNot() {
        for (ToolKind kind : ToolKind.values()) {
            List<String> pool = normal(Has.ofTool(kind, true));
            assertEquals(kind == ToolKind.SHEARS ? List.of("efficiency") : List.of("efficiency", "fortune"), pool, kind.name());
        }
    }

    @Test
    void theRequirementIsMetByMiningLootAloneAndNothingButAToolHasIt() {
        assertTrue(Requires.MINING_LOOT.metBy(new Has(false, false, false, false, false, true)));
        assertFalse(Requires.MINING_LOOT.metBy(new Has(true, true, true, true, true)),
                "the five older quantities, as every weapon, armour piece, shield, accessory and the elytra has them");
        assertFalse(Requires.MINING_LOOT.metBy(Has.NOTHING));
        assertTrue(Requires.MINING_LOOT.metBy(Has.EVERY));
        for (Requires r : Requires.values()) {
            if (r == Requires.NONE || r == Requires.MINING_LOOT) continue;
            assertFalse(r.metBy(new Has(false, false, false, false, false, true)), r + " is not met by mining loot alone");
        }
        assertEquals(Has.ofTool(ToolKind.PICKAXE, false), new Has(false, false, false, false, false, true));
        assertThrows(IllegalArgumentException.class, () -> Has.ofTool(null, true));
    }
}
