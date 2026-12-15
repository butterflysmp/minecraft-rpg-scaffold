package io.github.butterflysmp.rpg.core.enchant;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * N2 and N5 (the seat's brief of 2026-12-14): the level of VANILLA'S lunge a minted weapon carries, decided from our
 * enchants' ACTIVE levels on it and whether each names this weapon. The paper side writes exactly this level onto the
 * item at every render (WeaponItems.applyLore), so these rows are the item's.
 */
class CarriedVanillaLungeTest {

    private static CarriedVanillaLunge.Source on(int activeLevel) {
        return new CarriedVanillaLunge.Source(activeLevel, true);
    }

    @Test
    void anActiveLungeCarriesVanillasAtExactlyOurLevel() {
        assertEquals(1, CarriedVanillaLunge.level(List.of(on(1))));
        assertEquals(2, CarriedVanillaLunge.level(List.of(on(2))));
        assertEquals(3, CarriedVanillaLunge.level(List.of(on(3))));
    }

    @Test
    void noLungeOrAnInactiveOneCarriesNone() {
        assertEquals(0, CarriedVanillaLunge.level(List.of()), "absent");
        assertEquals(0, CarriedVanillaLunge.level(List.of(on(0))), "present, inactive (locked or not the slot's active one)");
    }

    @Test
    void aWeaponTheEnchantDoesNotNameNeverCarriesIt() {
        // /rpg enchant can write any id onto any item (the dev route), so an active Lunge on a sword is reachable state.
        assertEquals(0, CarriedVanillaLunge.level(List.of(new CarriedVanillaLunge.Source(3, false))));
        assertEquals(2, CarriedVanillaLunge.level(List.of(new CarriedVanillaLunge.Source(3, false), on(2))));
    }

    @Test
    void neverAboveVanillasMaximumAndTheHighestSourceWins() {
        assertEquals(3, CarriedVanillaLunge.VANILLA_MAX_LEVEL, "lunge.json max_level, read from the pinned server jar");
        assertEquals(3, CarriedVanillaLunge.level(List.of(on(4))), "a hand-built level 4 carries vanilla's 3");
        assertEquals(0, CarriedVanillaLunge.level(List.of(on(-1))));
        assertEquals(2, CarriedVanillaLunge.level(List.of(on(1), on(2))));
    }
}
