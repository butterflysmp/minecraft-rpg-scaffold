package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Gear;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Result;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE CONVERSION LADDER, STEP 6 (update 7; the seat's brief of 2026-12-22, G6). Ben: "Replace Fast and Fungal enchant with
 * Rapid Growth - +1/2/3 Spores"; of a Blast Fungus that already has Fast and Fungal bought, "Keep the level (Recommended)":
 * "A Blast Fungus with Fast and Fungal at level II becomes Rapid Growth at level II, still active if it was active. Nothing
 * is refunded and nothing has to be bought again."
 */
class EnchantConversionStepSixTest {

    private static EnchantCandidate c(String id, int level) {
        return new EnchantCandidate(id, level);
    }

    private static final String FAF = EnchantConversion.FAST_AND_FUNGAL;
    private static final String RG = EnchantConversion.RAPID_GROWTH;

    /** The Blast Fungus's pools at this step: column 0 Rapid Growth and Cluster Bombs, 2 and 3 the mage Commons. */
    private static final Map<Integer, List<String>> FUNGUS_POOLS = Map.of(
            0, List.of(RG, "cluster_bombs"), 1, List.of("attunement"),
            2, List.of("arcane_power", "mana_siphon"), 3, List.of("arcane_power", "mana_siphon"));

    private static Gear gear(Map<Integer, List<String>> pools) {
        return new Gear(false, false, column -> pools.getOrDefault(column, List.of()), () -> {
            throw new AssertionError("step 6 draws nothing");
        });
    }

    private static final java.util.function.Supplier<EnchantState> NO_ROLL = () -> {
        throw new AssertionError("step 6 never rolls a whole item");
    };

    private static final EnchantSlot REST_1 = new EnchantSlot(List.of(c("attunement", 2)), 0);
    private static final EnchantSlot REST_2 = new EnchantSlot(List.of(c("arcane_power", 1), c("mana_siphon", 0)), 0);

    private static EnchantState held(EnchantSlot unique) {
        return new EnchantState(List.of(unique, REST_1, REST_2, EnchantSlot.empty()));
    }

    /** Every level 0 to 3, active and not, alone and with Cluster Bombs beside it (before and after it). */
    @Test
    void fastAndFungalBecomesRapidGrowth_sameLevelSamePlaceSameActive_nothingElseMoves() {
        int cases = 0;
        for (int level = 0; level <= 3; level++) {
            for (boolean active : new boolean[]{false, true}) {
                if (level == 0 && active) continue;   // a locked candidate is never active (EnchantSlot's own rule)
                List<List<EnchantCandidate>> shapes = List.of(
                        List.of(c(FAF, level)),
                        List.of(c(FAF, level), c("cluster_bombs", 2)),
                        List.of(c("cluster_bombs", 1), c(FAF, level)));
                for (List<EnchantCandidate> shape : shapes) {
                    int at = shape.indexOf(c(FAF, level));
                    int activeIndex = active ? at : (shape.size() > 1 ? 1 - at : EnchantSlot.NONE);
                    if (!active && shape.size() > 1 && shape.get(activeIndex).level() == 0) activeIndex = EnchantSlot.NONE;
                    EnchantState before = held(new EnchantSlot(shape, activeIndex));
                    Result r = EnchantConversion.convert(5, before, gear(FUNGUS_POOLS), NO_ROLL);
                    String what = "level " + level + (active ? " active" : " inactive") + " in " + shape;
                    List<EnchantCandidate> want = new ArrayList<>(shape);
                    want.set(at, c(RG, level));
                    assertEquals(new EnchantSlot(want, activeIndex), r.state().slots().get(0), what);
                    assertEquals(active ? level : 0, r.state().activeLevel(RG), what + ": active if it was active");
                    assertEquals(0, r.state().activeLevel(FAF), what);
                    assertTrue(r.removed().isEmpty(), what + ": nothing removed");
                    assertEquals(0, r.refundPoints(), what + ": nothing refunded");
                    for (int column = 1; column < 4; column++) {
                        assertEquals(before.slots().get(column), r.state().slots().get(column), what + ": column " + column);
                    }
                    assertEquals(6, r.toStep());
                    assertTrue(r.changed(), what);
                    cases++;
                }
            }
        }
        assertEquals(7 * 3, cases, "the whole grid ran");
    }

    @Test
    void everyOtherPiecePassesStepSixUnchanged() {
        EnchantState clusterOnly = held(new EnchantSlot(List.of(c("cluster_bombs", 3)), 0));
        assertSame(clusterOnly, EnchantConversion.convert(5, clusterOnly, gear(FUNGUS_POOLS), NO_ROLL).state(),
                "a Blast Fungus with no Fast and Fungal");
        EnchantState staff = held(new EnchantSlot(List.of(c(FAF, 2)), 0));
        Result other = EnchantConversion.convert(5, staff, gear(Map.of(0, List.of("sharp_crystals"))), NO_ROLL);
        assertSame(staff, other.state(), "a column whose pool offers no Rapid Growth: only stamped");
        assertEquals(6, other.toStep());
    }

    /** CC'S CALL, unreachable: a column already holding Rapid Growth loses its Fast and Fungal, refunded; none keeps the id. */
    @Test
    void aColumnAlreadyOfferingRapidGrowth_losesTheFastAndFungal_refunded() {
        EnchantState both = held(new EnchantSlot(List.of(c(RG, 1), c(FAF, 2)), 1));
        Result r = EnchantConversion.convert(5, both, gear(FUNGUS_POOLS), NO_ROLL);
        assertEquals(new EnchantSlot(List.of(c(RG, 1)), EnchantSlot.NONE), r.state().slots().get(0));
        assertEquals(List.of(new EnchantConversion.Removed(0, FAF, 2)), r.removed());
        assertEquals(EnchantConversion.refundFor(List.of(new EnchantConversion.Removed(0, FAF, 2))), r.refundPoints());
    }

    /** A Blast Fungus from before step 1 runs every step: it reaches 6 with Rapid Growth in place. */
    @Test
    void fromStepZero_itArrivesAtSixWithRapidGrowth() {
        EnchantState old = held(new EnchantSlot(List.of(c(FAF, 3)), 0));
        Result r = EnchantConversion.convert(0, old, gear(FUNGUS_POOLS), NO_ROLL);
        assertEquals(6, r.toStep());
        assertEquals(3, r.state().activeLevel(RG));
    }

    @Test
    void aNewlyRolledItem_atStepSix_isNeverConverted() {
        EnchantState state = held(new EnchantSlot(List.of(c(FAF, 2)), 0));
        assertSame(state, EnchantConversion.convert(6, state, gear(FUNGUS_POOLS), NO_ROLL).state());
        assertEquals(6, EnchantConversion.CURRENT_STEP);
    }
}
