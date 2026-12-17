package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;


/**
 * HEAVY SHOTS ON THE ITEM (the seat's B6, 2026-12-12): "The weapon's Ranged Damage line shows the raised number, as a
 * damage enchant's does." Rendered by WeaponLore with the item's own terms (ItemEnchantTermsReader), on the shipped
 * content, and checked against the SAME read the ATTACK_DAMAGE stat takes (DamageEnchantItems.baseDamageOn).
 */
class HeavyShotsLoreTest {

    private static final TrueTooltipsConsistencyTest.Content C = TrueTooltipsConsistencyTest.load();

    private static WeaponDefinition weapon(String id) {
        return C.weapons().stream().filter(w -> w.id().equals(id)).findFirst().orElseThrow();
    }

    private static String rangedDamageLine(WeaponDefinition w, EnchantState state, OptionalInt score) {
        var lore = WeaponLore.build(w, C.elements(), OptionalInt.empty(), OptionalInt.empty(), score,
                ItemEnchantTermsReader.of(state, w, C.enchants()));
        return TrueTooltipsConsistencyTest.plain(lore).stream().filter(l -> l.startsWith("Ranged Damage: ")).findFirst()
                .orElseThrow(() -> new AssertionError("no Ranged Damage line on " + w.id()));
    }

    @Test
    void theCrossbowsRangedDamageLineReadsTheRaisedNumberAtEachLevel() {
        WeaponDefinition crossbow = weapon("crossbow");
        String[] expected = {"Ranged Damage: 41", "Ranged Damage: 45", "Ranged Damage: 49"};
        for (int level = 1; level <= 3; level++) {
            assertEquals(expected[level - 1], rangedDamageLine(crossbow,
                    TrueTooltipsConsistencyTest.activeAt("heavy_shots", level), OptionalInt.empty()), "level " + level);
        }
        assertEquals("Ranged Damage: 37", rangedDamageLine(crossbow, EnchantState.empty(), OptionalInt.empty()), "CONTROL: bare");
    }

    @Test
    void theGildedCrossbowsLineReads80_84_88() {
        WeaponDefinition gilded = weapon("gilded_crossbow");
        String[] expected = {"Ranged Damage: 80", "Ranged Damage: 84", "Ranged Damage: 88"};
        for (int level = 1; level <= 3; level++) {
            assertEquals(expected[level - 1], rangedDamageLine(gilded,
                    TrueTooltipsConsistencyTest.activeAt("heavy_shots", level), OptionalInt.empty()), "level " + level);
        }
    }

    /** INSIDE THE SCORE: at score 200, Heavy Shots III and Power III, the line reads (37 + 12) x 2 x 1.15 = 112.7. */
    @Test
    void atScore200WithPower3TheLineReads112point7() {
        EnchantState both = EnchantState.empty()
                .addCandidate(0, "heavy_shots").withLevel(0, 0, 3).withActive(0, 0)
                .addCandidate(1, "power").withLevel(1, 0, 3).withActive(1, 0);   // the engine reads effective(), not the slot
        assertEquals("Ranged Damage: 112.7", rangedDamageLine(weapon("crossbow"), both, OptionalInt.of(200)));
    }

    /** The tooltip and the stat take ONE read: baseDamageOn is the figure both add; a weapon it does not name gets 0. */
    @Test
    void theStatsReadAddsTheLevelOnlyToANamedWeapon() {
        EnchantState three = TrueTooltipsConsistencyTest.activeAt("heavy_shots", 3);
        assertEquals(12.0, DamageEnchantItems.baseDamageOn(three, "crossbow", C.enchants()), 0.0);
        assertEquals(12.0, DamageEnchantItems.baseDamageOn(three, "gilded_crossbow", C.enchants()), 0.0);
        assertEquals(0.0, DamageEnchantItems.baseDamageOn(three, "bow", C.enchants()), 0.0, "not a weapon it names");
        assertEquals(0.0, DamageEnchantItems.baseDamageOn(three, "boltor", C.enchants()), 0.0, "not a weapon it names");
        assertEquals(0.0, DamageEnchantItems.baseDamageOn(EnchantState.empty(), "crossbow", C.enchants()), 0.0);
        assertEquals(List.of("crossbow", "gilded_crossbow"), C.enchants().find("heavy_shots").orElseThrow().weapons(),
                "CONTROL: it loaded, naming both");
    }
}
