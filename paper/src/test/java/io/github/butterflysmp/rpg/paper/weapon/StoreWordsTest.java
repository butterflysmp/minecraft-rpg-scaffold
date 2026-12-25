package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.StatsSheetValues;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.WeaponLoreLines;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * N3 OF THE RANGER REWORK (Ben, 2026-12-05: "3. Draw time yes"; "4. yes magazine size"): a bow's draw time on its
 * tooltip, and the store's size and round words keyed on the weapon's type, one rule ({@link RangerType}). Whole strings.
 */
class StoreWordsTest {

    @Test
    void aBowsDrawTimeInSecondsToOneDecimal() {
        assertEquals("0.6s", WeaponLoreLines.drawTimeLabel(12));
        assertEquals("0.8s", WeaponLoreLines.drawTimeLabel(16));
        assertEquals("1.0s", WeaponLoreLines.drawTimeLabel(20));
        assertEquals("", WeaponLoreLines.drawTimeLabel(0), "a crossbow, or any weapon with no draw, shows none");
    }

    @Test
    void theStoreEnchantsLineNamesTheStore() {
        assertEquals("+2 Quiver Arrows", EnchantEffectLine.storeRoundsLine(2, RangerType.BOW), "a bow, as today");
        assertEquals("+1 Quiver Arrow", EnchantEffectLine.storeRoundsLine(1, RangerType.BOW));
        assertEquals("+2 Magazine Rounds", EnchantEffectLine.storeRoundsLine(2, RangerType.CROSSBOW));
        assertEquals("+1 Magazine Round", EnchantEffectLine.storeRoundsLine(1, RangerType.CROSSBOW));
    }

    /** The live wiring, read from SOURCE (each needs a live Player): UNGUARDABLE, NOT UNGUARDED, beyond these lines. */
    @Test
    void theHeldWeaponsTypeReachesEachSite() throws java.io.IOException {
        java.nio.file.Path root = java.nio.file.Path.of("src/main/java/io/github/butterflysmp/rpg/paper");
        java.util.function.Function<String, String> code = rel -> {
            try {
                return java.nio.file.Files.readString(root.resolve(rel)).replaceAll("(?s)/\\*.*?\\*/", " ")
                        .replaceAll("//[^\\n]*", " ");
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        };
        // RESTATED 2026-12-23 (u8/e-bow-refill, B7): one label, passed to both arms; it was the last argument of the one call.
        String projection = code.apply("hud/StatsSheetProjection.java");
        assertEquals(true, projection.contains("String label = weapon.storeType().sizeLabel();"));
        assertEquals(2, projection.split(", label\\);", -1).length - 1, "a bow's pair and a magazine's both name the store");
        assertEquals(true, code.apply("hud/StatsSheet.java").contains("lines.add(line(StatsBarText.SWORDS, v.quiverLabel(),"));
        assertEquals(2, code.apply("menu/EnchantMenu.java").split("adapters.weapons\\(\\)::find, placedStoreType\\(\\)", -1)
                .length - 1, "both of the enchant menu's effect lines name the placed weapon's store");
    }

    @Test
    void theSizeStatsLabel() {
        assertEquals("Quiver", RangerType.BOW.sizeLabel(), "a bow reads as today");
        assertEquals("Magazine Size", RangerType.CROSSBOW.sizeLabel());
        assertEquals("Magazine Size", StatsSheetValues.builder().quiver(5, 40, RangerType.CROSSBOW.sizeLabel()).build()
                .quiverLabel());
        assertEquals("Quiver", StatsSheetValues.builder().quiver(8, 60).build().quiverLabel(),
                "the two-argument pair keeps today's label");
    }
}
