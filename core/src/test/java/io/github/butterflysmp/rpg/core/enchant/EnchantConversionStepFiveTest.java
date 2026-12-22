package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Gear;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Result;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE CONVERSION LADDER, STEP 5 (update 7; the seat's brief of 2026-12-22, W6). Ben, of a Lantern's start: "Locked, like
 * other guaranteed enchants", whose option read "Already-owned Lanterns lose their fireball until their owner unlocks it."
 *
 * <p>A piece whose Unique column ({@link EnchantRoll#WEAPON_SLOT}) may offer Fireball under the rules as they are now, and
 * does not offer it yet, gains it there FIRST (as a fresh roll offers a guaranteed enchant), LOCKED at level 0; every other
 * candidate keeps its level and the active one stays active (its index moves up one). Nothing is removed or refunded.
 */
class EnchantConversionStepFiveTest {

    private static EnchantCandidate c(String id, int level) {
        return new EnchantCandidate(id, level);
    }

    /** The Lantern's pools at this step: column 0 Fireball, column 1 none, 2 and 3 the summoner Commons. */
    private static final Map<Integer, List<String>> LANTERN_POOLS = Map.of(
            0, List.of(EnchantConversion.FIREBALL), 1, List.of(),
            2, List.of("arcane_battery", "empower"), 3, List.of("arcane_battery", "empower"));

    private static Gear gear(Map<Integer, List<String>> pools) {
        return new Gear(false, false, column -> pools.getOrDefault(column, List.of()), () -> {
            throw new AssertionError("step 5 draws nothing");
        });
    }

    private static final java.util.function.Supplier<EnchantState> NO_ROLL = () -> {
        throw new AssertionError("step 5 never rolls a whole item");
    };

    /** A Lantern rolled before this step, at step 4: its Unique column EMPTY (no pool offered it anything), Empower II active. */
    private static final EnchantState HELD_LANTERN = new EnchantState(List.of(
            EnchantSlot.empty(), EnchantSlot.empty(),
            new EnchantSlot(List.of(c("empower", 2), c("arcane_battery", 0)), 0),
            new EnchantSlot(List.of(c("arcane_battery", 0)), EnchantSlot.NONE)));

    @Test
    void aHeldLanternGainsFireballLockedInItsEmptyUniqueColumn_andNothingElseMoves() {
        Result r = EnchantConversion.convert(4, HELD_LANTERN, gear(LANTERN_POOLS), NO_ROLL);
        assertEquals(4, r.fromStep());
        assertEquals(6, r.toStep());   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
        assertEquals(new EnchantSlot(List.of(c(EnchantConversion.FIREBALL, 0)), EnchantSlot.NONE), r.state().slots().get(0),
                "Fireball, locked, nothing active");
        for (int column = 1; column < 4; column++) {
            assertEquals(HELD_LANTERN.slots().get(column), r.state().slots().get(column), "column " + column + " untouched");
        }
        assertEquals(List.of(), r.removed());
        assertEquals(0, r.refundPoints(), "nothing refunded");
        assertTrue(r.changed());
        assertEquals(0, r.state().activeLevel(EnchantConversion.FIREBALL), "locked: it grants nothing until bought");
    }

    @Test
    void itIsOfferedFirst_theActiveOneStaysActive() {
        // Unreachable with shipped content (the Lantern's Unique pool was empty before this step), and pinned all the same:
        // "offered FIRST" is how a fresh roll places a guaranteed enchant.
        EnchantState held = new EnchantState(List.of(new EnchantSlot(List.of(c("other", 2)), 0), EnchantSlot.empty()));
        Result r = EnchantConversion.convert(4, held, gear(Map.of(0, List.of(EnchantConversion.FIREBALL, "other"))), NO_ROLL);
        assertEquals(new EnchantSlot(List.of(c(EnchantConversion.FIREBALL, 0), c("other", 2)), 1), r.state().slots().get(0),
                "Fireball first and locked; the active 'other' keeps its level and stays active at its new index");
    }

    @Test
    void aColumnThatOffersItAlready_orIsFull_isLeftAsItIs_andOtherGearIsOnlyStamped() {
        EnchantState has = new EnchantState(List.of(new EnchantSlot(List.of(c(EnchantConversion.FIREBALL, 3)), 0)));
        Result r = EnchantConversion.convert(4, has, gear(LANTERN_POOLS), NO_ROLL);
        assertSame(has, r.state(), "already offered: untouched (its level III kept)");
        assertFalse(r.changed());
        List<EnchantCandidate> four = new ArrayList<>();
        for (int i = 0; i < EnchantRoll.MAX_CANDIDATES; i++) four.add(c("x" + i, 0));
        EnchantState full = new EnchantState(List.of(new EnchantSlot(four, EnchantSlot.NONE)));
        assertSame(full, EnchantConversion.convert(4, full, gear(LANTERN_POOLS), NO_ROLL).state(),
                "a FULL column (unreachable with shipped content) is left as it is, as step 3 leaves one");
        Result staff = EnchantConversion.convert(4, HELD_LANTERN,
                gear(Map.of(0, List.of("sharp_crystals"), 2, List.of("empower"))), NO_ROLL);
        assertSame(HELD_LANTERN, staff.state(), "a column whose pool offers no Fireball: only stamped");
        assertEquals(6, staff.toStep());   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
    }

    @Test
    void aNewlyRolledItem_atStepFive_isNeverConverted() {
        Result r = EnchantConversion.convert(5, HELD_LANTERN, gear(LANTERN_POOLS), NO_ROLL);
        assertSame(HELD_LANTERN, r.state());
        assertEquals(6, EnchantConversion.CURRENT_STEP);   // RESTATED 2026-12-22 (Rapid Growth, update 7): 5 -> 6, CURRENT_STEP being 6 (step 6 leaves this piece alone)
    }
}
