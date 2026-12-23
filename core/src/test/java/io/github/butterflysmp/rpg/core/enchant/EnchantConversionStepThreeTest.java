package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Gear;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Result;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE CONVERSION LADDER, STEP 3 (update 7; the seat's brief of 2026-12-21, G5). Ben, of Crystal Shard Staffs players
 * already hold: "Yes, add it (Recommended)", whose option read "At the player's next login every Crystal Shard Staff they
 * hold gets Fragmentation, locked, to unlock with XP like any other enchant."
 *
 * <p>A piece whose Unique column (index 0, {@link EnchantRoll#WEAPON_SLOT}) may offer Fragmentation under the rules as they
 * are now, and does not offer it yet, gains it there, LOCKED at level 0, after everything it already offers; every other
 * candidate, its level and the column's active one are kept, and nothing is refunded. Every other piece is only stamped.
 */
class EnchantConversionStepThreeTest {

    private static EnchantCandidate c(String id, int level) {
        return new EnchantCandidate(id, level);
    }

    /** The staff's pools: column 0 its two weapon enchants, column 1 none (kinetic has no Elemental enchant), 2 and 3 common. */
    private static final Map<Integer, List<String>> STAFF_POOLS = Map.of(
            0, List.of(EnchantConversion.FRAGMENTATION, "sharp_crystals"), 1, List.of(),
            2, List.of("attunement", "looting"), 3, List.of("attunement", "looting"));

    /** A Flint Staff's: its own weapon enchant in column 0, no Fragmentation anywhere. */
    private static final Map<Integer, List<String>> FLINT_POOLS = Map.of(
            0, List.of("large_sparks"), 1, List.of(), 2, List.of("attunement"), 3, List.of("attunement"));

    private static Gear gear(Map<Integer, List<String>> pools) {
        return new Gear(false, false, column -> pools.getOrDefault(column, List.of()), () -> {
            throw new AssertionError("step 3 draws nothing");
        });
    }

    /** A staff rolled before update 7, at step 2: Sharp Crystals II bought and active, Attunement I in column 2. */
    private static final EnchantState HELD_STAFF = new EnchantState(List.of(
            new EnchantSlot(List.of(c("sharp_crystals", 2)), 0), EnchantSlot.empty(),
            new EnchantSlot(List.of(c("attunement", 1), c("looting", 0)), 0),
            new EnchantSlot(List.of(c("looting", 0)), EnchantSlot.NONE)));

    @Test
    void aHeldStaffGainsFragmentationLockedAfterSharpCrystalsAndKeepsEverythingElse() {
        Result r = EnchantConversion.convert(2, HELD_STAFF, gear(STAFF_POOLS), () -> {
            throw new AssertionError("step 3 never rolls a whole item");
        });
        assertEquals(2, r.fromStep());
        // RESTATED 2026-12-21 (Smelting Touch, update 7): 3 -> 4, CURRENT_STEP being 4 (step 4 leaves this piece alone).
        assertEquals(6, r.toStep());   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(new EnchantSlot(List.of(c("sharp_crystals", 2), c(EnchantConversion.FRAGMENTATION, 0)), 0),
                r.state().slots().get(0), "Sharp Crystals II kept and still active; Fragmentation locked after it");
        for (int column = 1; column < 4; column++) {
            assertEquals(HELD_STAFF.slots().get(column), r.state().slots().get(column), "column " + column + " untouched");
        }
        assertTrue(r.removed().isEmpty(), "nothing removed");
        assertEquals(0, r.refundPoints(), "nothing refunded");
        assertTrue(r.changed());
        assertTrue(r.logged());
    }

    @Test
    void aStaffConvertedTwiceIsUnchangedTheSecondTime() {
        Result first = EnchantConversion.convert(2, HELD_STAFF, gear(STAFF_POOLS), () -> null);
        Result second = EnchantConversion.convert(first.toStep(), first.state(), gear(STAFF_POOLS), () -> null);
        assertSame(first.state(), second.state(), "stamped at 3: nothing applies");
        assertFalse(second.changed());
        assertFalse(second.logged());
    }

    @Test
    void aStaffThatAlreadyOffersFragmentationIsOnlyStamped() {
        EnchantState fresh = new EnchantState(List.of(
                new EnchantSlot(List.of(c(EnchantConversion.FRAGMENTATION, 1), c("sharp_crystals", 0)), 0),
                EnchantSlot.empty(), EnchantSlot.empty(), EnchantSlot.empty()));
        Result r = EnchantConversion.convert(2, fresh, gear(STAFF_POOLS), () -> null);
        // RESTATED 2026-12-21 (Smelting Touch, update 7): 3 -> 4, CURRENT_STEP being 4 (step 4 leaves this piece alone).
        assertEquals(6, r.toStep());   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(fresh, r.state());
        assertFalse(r.changed());
    }

    @Test
    void anotherWeaponIsUntouched() {
        EnchantState flint = new EnchantState(List.of(
                new EnchantSlot(List.of(c("large_sparks", 3)), 0), EnchantSlot.empty(),
                new EnchantSlot(List.of(c("attunement", 2)), 0), EnchantSlot.empty()));
        Result r = EnchantConversion.convert(2, flint, gear(FLINT_POOLS), () -> null);
        // RESTATED 2026-12-21 (Smelting Touch, update 7): 3 -> 4, CURRENT_STEP being 4 (step 4 leaves this piece alone).
        assertEquals(6, r.toStep());   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(flint, r.state());
        assertFalse(r.changed());
    }

    /** Gear step 2 leaves alone (a tool, the elytra, an accessory) has no pools at all, so step 3 leaves it alone too. */
    @Test
    void gearWithNoPoolsIsUntouched() {
        Result r = EnchantConversion.convert(2, HELD_STAFF, false, () -> null);
        assertEquals(HELD_STAFF, r.state());
        assertFalse(r.changed());
    }

    /** A staff stamped at 0 (never converted) goes through steps 1, 2 and 3 in order and ends with Fragmentation. */
    @Test
    void aNeverConvertedStaffTakesEveryStepAndEndsWithFragmentation() {
        Result r = EnchantConversion.convert(0, HELD_STAFF, gear(STAFF_POOLS), () -> {
            throw new AssertionError("a staff is not armour: step 1 never rolls it");
        });
        assertEquals(0, r.fromStep());
        // RESTATED 2026-12-21 (Smelting Touch, update 7): 3 -> 4, CURRENT_STEP being 4 (step 4 leaves this piece alone).
        assertEquals(6, r.toStep());   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(List.of(c("sharp_crystals", 2), c(EnchantConversion.FRAGMENTATION, 0)),
                r.state().slots().get(0).candidates());
    }

    /**
     * A FULL Unique column (three candidates, {@link EnchantRoll#MAX_CANDIDATES}) is left as it is: Fragmentation could
     * only join by pushing out an enchant the player holds. CAUSED here: no shipped staff can offer three (its pool has
     * two). Only this test exercises that arm.
     */
    @Test
    void aFullUniqueColumnIsLeftAsItIs() {
        EnchantState full = new EnchantState(List.of(
                new EnchantSlot(List.of(c("sharp_crystals", 1), c("a", 0), c("b", 0)), 0),
                EnchantSlot.empty(), EnchantSlot.empty(), EnchantSlot.empty()));
        Result r = EnchantConversion.convert(2, full, gear(STAFF_POOLS), () -> null);
        assertEquals(full, r.state());
        assertFalse(r.changed());
    }

    @Test
    void theCurrentStepIsThree() {
        // RESTATED 2026-12-21 (Smelting Touch, update 7): 3 -> 4, CURRENT_STEP being 4 (step 4 leaves this piece alone).
        assertEquals(6, EnchantConversion.CURRENT_STEP);   // RESTATED 2026-12-22 (Fireball, update 7): 4 -> 5, CURRENT_STEP being 5 (step 5 leaves this piece alone)   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals("fragmentation", EnchantConversion.FRAGMENTATION);
    }
}
