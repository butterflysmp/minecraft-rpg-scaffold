package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WHERE THE ROUNDS LIVE (the seat's Q1, 2026-12-07): one row per weapon shape, the store {@link RoundStore#decide}
 * names, and the three meanings the audit gives the old accessors ({@code hasQuiver} = on its own item,
 * {@code hasReload} = uses a store at all).
 *
 * <p>RESTATED 2026-12-23 (u8/e-bow-refill; Ben: "Bows no longer reload. Left-click does nothing on a bow."): a bow uses rounds
 * and has no reload, so the second meaning is now two, {@code usesRounds} and {@code hasReload}.
 */
class RoundStoreTest {

    private static TriggerBinding binding(String input, int cooldown, ResourceCost cost) {
        return new TriggerBinding(input, new AbilityDefinition("w/" + input, "Fire", "kinetic", cooldown, cost, null,
                List.of(), List.of()));
    }

    private static WeaponDefinition weapon(String material, int quiver, int reload, List<TriggerBinding> triggers,
                                           Optional<RangerSpec> spec) {
        return new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, WeaponClass.RANGER, material, 0.0, 0.0, 0.0,
                quiver, reload, triggers, List.of(), Optional.empty(), false, null, 0.0, 0.0, spec);
    }

    @Test
    void eachShapeHasOneStore() {
        WeaponDefinition bow = weapon("bow", 0, 0, List.of(binding("draw", 0, null)), Optional.of(RangerSpec.bow(20, false)));
        WeaponDefinition crossbow = weapon("crossbow", 8, 60, List.of(binding("right_click", 16, null)),
                Optional.of(RangerSpec.of(RangerType.CROSSBOW)));
        WeaponDefinition soulFed = weapon("crossbow", 0, 0, List.of(binding("right_click", 16, new ResourceCost("souls", 1))),
                Optional.of(RangerSpec.of(RangerType.CROSSBOW, RangerException.SOUL_FED)));
        WeaponDefinition slingshot = new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, WeaponClass.RANGER, "stick",
                4.0, 0.0, 0.0, 0, 0, List.of(binding("draw", 0, null)), List.of(), Optional.empty(), false, null, 0.0, 0.0,
                Optional.of(RangerSpec.slingshot(20)));   // a slingshot needs its base damage
        WeaponDefinition sword = new WeaponDefinition("s", "S", "kinetic", Rarity.COMMON, WeaponClass.MELEE, "iron_sword",
                0.0, 0.0, 0.0, 0, 0, List.of(binding("right_click", 16, null)), List.of(), Optional.empty(), false, null,
                0.0, 0.0, Optional.empty());

        assertEquals(RoundStore.PLAYER_QUIVER, bow.roundStore());
        assertEquals(RoundStore.ITEM, crossbow.roundStore());
        assertEquals(RoundStore.NONE, soulFed.roundStore());
        assertEquals(RoundStore.NONE, slingshot.roundStore());
        assertEquals(RoundStore.NONE, sword.roundStore());

        // The audit's meanings, read off the same five weapons.
        assertFalse(bow.hasQuiver(), "a bow has no rounds on its own item");
        assertTrue(bow.usesRounds(), "a bow uses a store: the player's");
        assertFalse(bow.hasReload(), "and no left-click reloads it");
        assertTrue(crossbow.hasQuiver());
        assertTrue(crossbow.usesRounds());
        assertTrue(crossbow.hasReload());
        for (WeaponDefinition none : List.of(soulFed, slingshot, sword)) {
            assertFalse(none.hasQuiver(), none.material());
            assertFalse(none.usesRounds(), none.material());
            assertFalse(none.hasReload(), none.material());
        }
    }

    /** The decision itself, including the typeless fixture shape (decided by its size, as it always was). */
    @Test
    void theDecisionIsTheTypeFirstThenTheSize() {
        assertEquals(RoundStore.PLAYER_QUIVER, RoundStore.decide(RangerType.BOW, 0));
        assertEquals(RoundStore.ITEM, RoundStore.decide(RangerType.CROSSBOW, 5));
        assertEquals(RoundStore.NONE, RoundStore.decide(RangerType.CROSSBOW, 0));
        assertEquals(RoundStore.NONE, RoundStore.decide(RangerType.SLINGSHOT, 0));
        assertEquals(RoundStore.ITEM, RoundStore.decide(null, 8));
        assertEquals(RoundStore.NONE, RoundStore.decide(null, 0));
        assertTrue(RoundStore.PLAYER_QUIVER.players() && RoundStore.PLAYER_QUIVER.usesStore()
                && !RoundStore.PLAYER_QUIVER.onItem());
        assertTrue(RoundStore.ITEM.onItem() && RoundStore.ITEM.usesStore() && !RoundStore.ITEM.players());
        assertFalse(RoundStore.NONE.usesStore() || RoundStore.NONE.onItem() || RoundStore.NONE.players());
    }
}
