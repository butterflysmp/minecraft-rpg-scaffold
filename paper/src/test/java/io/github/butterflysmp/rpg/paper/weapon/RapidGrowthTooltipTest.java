package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RAPID GROWTH IN THE TOOLTIP (the seat's brief of 2026-12-22, G4), rendered from the shipped files by the builder the
 * game uses. {@code {shots_word}} follows the EFFECTIVE cast (three, four, five, six for levels 0 to 3); the enchant's own
 * line is "+1 Spore", "+2 Spores", "+3 Spores" (Ben's "+1/2/3 Spores", the singular a SEAT PLACEHOLDER); the Cooldown line
 * reads the weapon's own 6.0s at every level, since nothing shortens it now; and the damage line counts the chunks.
 */
class RapidGrowthTooltipTest {

    private static List<String> lore(TrueTooltipsConsistencyTest.Content c, WeaponDefinition w, EnchantState state) {
        return TrueTooltipsConsistencyTest.plain(WeaponLore.build(w, c.elements(), OptionalInt.empty(), OptionalInt.empty(),
                OptionalInt.empty(), ItemEnchantTermsReader.of(state, w, c.enchants())));
    }

    @Test
    void theWordTheEnchantLineAndTheCooldownAtEveryLevel() {
        var c = TrueTooltipsConsistencyTest.load();
        WeaponDefinition fungus = c.weapons().stream().filter(w -> w.id().equals("blast_fungus")).findFirst().orElseThrow();
        EnchantDefinition rapid = c.enchants().find("rapid_growth").orElseThrow();
        List<String> words = List.of("three", "four", "five", "six");
        for (int level = 0; level <= 3; level++) {
            EnchantState state = level == 0 ? EnchantState.empty() : TrueTooltipsConsistencyTest.activeAt("rapid_growth", level);
            List<String> lines = lore(c, fungus, state);
            String what = "level " + level + ": " + lines;
            assertTrue(lines.contains("Lobs " + words.get(level) + " spore chunks that burst"), what);
            assertTrue(lines.contains("after 2 seconds, or on touching a mob."), what);
            assertTrue(lines.contains("Magic Damage: 50 x " + (3 + level)), what);
            assertTrue(lines.contains("Cooldown: 6.0s | Mana Cost: 20"), what + ": the cooldown is the weapon's own");
        }
        assertEquals(List.of("+1 Spore", "+2 Spores", "+3 Spores"), List.of(
                EnchantEffectLine.bare(rapid, 1, rapid.gearClass()), EnchantEffectLine.bare(rapid, 2, rapid.gearClass()),
                EnchantEffectLine.bare(rapid, 3, rapid.gearClass())));
    }

    /** G8: with Cluster Bombs active the press is the Cluster Bombs', and its prose is its own, whatever this would add. */
    @Test
    void withClusterBombsActiveTheDescriptionIsTheClusterBombs() {
        var c = TrueTooltipsConsistencyTest.load();
        WeaponDefinition fungus = c.weapons().stream().filter(w -> w.id().equals("blast_fungus")).findFirst().orElseThrow();
        List<String> lines = lore(c, fungus, TrueTooltipsConsistencyTest.activeAt("cluster_bombs", 3));
        assertTrue(lines.contains("bursts, then splits into three more."), lines.toString());
        assertTrue(lines.contains("Magic Damage: 50 x 3"), lines.toString());
    }
}
