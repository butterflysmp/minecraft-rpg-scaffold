package io.github.butterflysmp.rpg.core.enchant;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * LOOTING (the seat's brief of 2026-12-20, L2 to L4; Ben: "Each level should equal a Vanilla level"): the level of
 * VANILLA'S looting a minted weapon carries, decided from our Looting's ACTIVE level on it, whether it applies to this
 * weapon's class, and its authored {@code value_by_level} (the vanilla level each of our levels writes). The paper side
 * writes exactly this level onto the item at every render ({@code WeaponItems.applyLore}).
 */
class CarriedVanillaLootingTest {

    private static final List<Integer> ONE_TWO_THREE = List.of(1, 2, 3);

    private static CarriedVanillaLooting.Source on(int activeLevel) {
        return new CarriedVanillaLooting.Source(activeLevel, true, ONE_TWO_THREE);
    }

    @Test
    void eachActiveLevelCarriesThatVanillaLevel() {
        assertEquals(1, CarriedVanillaLooting.level(List.of(on(1))));
        assertEquals(2, CarriedVanillaLooting.level(List.of(on(2))));
        assertEquals(3, CarriedVanillaLooting.level(List.of(on(3))));
    }

    @Test
    void theAuthoredListDecidesTheVanillaLevelNotOurLevel() {
        // Two values that differ from the level, so a level-passthrough cannot pass this row.
        assertEquals(3, CarriedVanillaLooting.level(List.of(new CarriedVanillaLooting.Source(1, true, List.of(3, 3, 3)))));
    }

    @Test
    void lockedOrInactiveCarriesNone() {
        assertEquals(0, CarriedVanillaLooting.level(List.of()), "absent");
        assertEquals(0, CarriedVanillaLooting.level(List.of(on(0))), "present, locked or not the slot's active one");
    }

    @Test
    void anEnchantThatDoesNotApplyToThisWeaponCarriesNone() {
        assertEquals(0, CarriedVanillaLooting.level(List.of(new CarriedVanillaLooting.Source(3, false, ONE_TWO_THREE))));
        assertEquals(2, CarriedVanillaLooting.level(List.of(new CarriedVanillaLooting.Source(3, false, ONE_TWO_THREE), on(2))));
    }

    @Test
    void neverAboveVanillasMaximumAndALevelPastTheListCarriesItsLast() {
        assertEquals(3, CarriedVanillaLooting.VANILLA_MAX_LEVEL, "READ, data/minecraft/enchantment/looting.json, 26.3");
        assertEquals(3, CarriedVanillaLooting.level(List.of(new CarriedVanillaLooting.Source(1, true, List.of(9)))));
        assertEquals(3, CarriedVanillaLooting.level(List.of(on(5))), "a level past the list (only /rpg enchant writes one)");
    }

    @Test
    void twoSourcesCarryTheHigherNeverTheSum() {
        assertEquals(2, CarriedVanillaLooting.level(List.of(on(1), on(2))));
        // Both orders: with the higher FIRST, a rule that kept the last source would read 1 (a mutation found the
        // one-order fixture blind to that, 2026-12-20).
        assertEquals(2, CarriedVanillaLooting.level(List.of(on(2), on(1))));
    }
}
