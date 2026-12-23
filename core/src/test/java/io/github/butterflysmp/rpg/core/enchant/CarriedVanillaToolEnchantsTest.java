package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaToolEnchants.Carried;
import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaToolEnchants.Source;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SILK TOUCH, FORTUNE AND EFFICIENCY (the seat's brief of 2026-12-17, R6, and its amendment 1, ruling 2): the VANILLA
 * level a tool of ours carries, decided from our enchants' ACTIVE levels on it, whether each applies to this tool, and the
 * authored {@code value_by_level} (the vanilla level our level N writes). The paper side writes exactly this level onto the
 * item at every render ({@code ToolItems.applyLore}), so these rows are the item's.
 *
 * <p>The lists below are the shipped files' SEAT PLACEHOLDERS of 2026-12-17 ({@code silk_touch.yml} [1],
 * {@code fortune.yml} [1, 2, 3], {@code efficiency.yml} [1, 3, 5]). The whole grid is asserted, not samples.
 */
class CarriedVanillaToolEnchantsTest {

    private static final List<Integer> SILK = List.of(1);
    private static final List<Integer> FORTUNE = List.of(1, 2, 3);
    private static final List<Integer> EFFICIENCY = List.of(1, 3, 5);

    private static int one(Carried which, int activeLevel, boolean applies, List<Integer> values) {
        return CarriedVanillaToolEnchants.level(which, List.of(new Source(activeLevel, applies, values)));
    }

    @Test
    void theWholeGridThreeEnchantsByLevelByAppliesOrNot() {
        // expected[level] for level 0..3, when the enchant applies to this tool. Level 0 is "not active".
        // A level above the list's length (only /rpg enchant can write one) carries the list's LAST value.
        int[] silk = {0, 1, 1, 1};
        int[] fortune = {0, 1, 2, 3};
        int[] efficiency = {0, 1, 3, 5};
        for (int level = 0; level <= EnchantState.MAX_LEVEL; level++) {
            assertEquals(silk[level], one(Carried.SILK_TOUCH, level, true, SILK), "silk touch at " + level);
            assertEquals(fortune[level], one(Carried.FORTUNE, level, true, FORTUNE), "fortune at " + level);
            assertEquals(efficiency[level], one(Carried.EFFICIENCY, level, true, EFFICIENCY), "efficiency at " + level);
            assertEquals(0, one(Carried.SILK_TOUCH, level, false, SILK), "silk touch not naming this tool, at " + level);
            assertEquals(0, one(Carried.FORTUNE, level, false, FORTUNE), "fortune not naming this tool, at " + level);
            assertEquals(0, one(Carried.EFFICIENCY, level, false, EFFICIENCY), "efficiency not applying, at " + level);
        }
    }

    @Test
    void noSourceCarriesNone() {
        for (Carried c : Carried.values()) assertEquals(0, CarriedVanillaToolEnchants.level(c, List.of()), c.name());
    }

    @Test
    void neverAboveVanillasMaximumAndTheHighestSourceWins() {
        assertEquals(1, Carried.SILK_TOUCH.vanillaMaxLevel(), "silk_touch.json max_level, 26.3");
        assertEquals(3, Carried.FORTUNE.vanillaMaxLevel(), "fortune.json max_level, 26.3");
        assertEquals(5, Carried.EFFICIENCY.vanillaMaxLevel(), "efficiency.json max_level, 26.3");
        // A hand-built list past vanilla's maximum (the loader refuses it) is clamped, never written above vanilla's.
        assertEquals(1, one(Carried.SILK_TOUCH, 1, true, List.of(4)));
        assertEquals(3, one(Carried.FORTUNE, 1, true, List.of(9)));
        assertEquals(5, one(Carried.EFFICIENCY, 1, true, List.of(6)));
        assertEquals(0, one(Carried.EFFICIENCY, -1, true, EFFICIENCY), "a negative level carries none");
        assertEquals(3, CarriedVanillaToolEnchants.level(Carried.EFFICIENCY, List.of(
                new Source(1, true, EFFICIENCY), new Source(2, true, EFFICIENCY), new Source(3, false, EFFICIENCY))),
                "two applying sources: the higher carried value; the one not applying counts for nothing");
    }

    @Test
    void silkTouchAndFortuneBothActiveAreDecidedEachOnItsOwn() {
        // R7: the table allows one active enchant per column (EnchantSlot.activeIndex), so only /rpg enchant can make both
        // active. Each vanilla enchantment is decided on its own sources, so both are carried, deterministically.
        List<Source> silk = List.of(new Source(1, true, SILK));
        List<Source> fortune = List.of(new Source(3, true, FORTUNE));
        assertEquals(1, CarriedVanillaToolEnchants.level(Carried.SILK_TOUCH, silk));
        assertEquals(3, CarriedVanillaToolEnchants.level(Carried.FORTUNE, fortune));
    }

    @Test
    void appliesNamesThisToolOrNamesNone() {
        assertTrue(CarriedVanillaToolEnchants.appliesTo(List.of(), "shears"), "a normal-column enchant applies to any tool");
        assertTrue(CarriedVanillaToolEnchants.appliesTo(List.of("iron_pickaxe", "iron_axe"), "iron_axe"));
        assertFalse(CarriedVanillaToolEnchants.appliesTo(List.of("iron_pickaxe", "iron_axe"), "shears"));
    }

    /**
     * F1b (the seat's ruling on F1, 2026-12-21): the carry asks the requirement the roll asks. Fortune names no tool and
     * requires mining_loot: carried on every digging kind, never on shears. Efficiency (no list, no requirement) still
     * reaches shears exactly as before. Silk Touch keeps its list: only the tools it names.
     */
    @Test
    void theCarryAsksTheSameRequirementTheRollAsks() {
        EnchantRoll.Requires mining = EnchantRoll.Requires.MINING_LOOT;
        EnchantRoll.Requires none = EnchantRoll.Requires.NONE;
        for (io.github.butterflysmp.rpg.core.weapon.ToolKind kind : io.github.butterflysmp.rpg.core.weapon.ToolKind.values()) {
            EnchantRoll.Has tool = EnchantRoll.Has.ofTool(kind, true);
            boolean digs = kind != io.github.butterflysmp.rpg.core.weapon.ToolKind.SHEARS;
            String id = "iron_" + kind.materialToken();
            assertEquals(digs, CarriedVanillaToolEnchants.appliesTo(List.of(), mining, tool, id), "fortune on " + kind);
            assertEquals(digs, mining.metBy(tool), "the roll's answer on " + kind + " is the carry's");
            assertTrue(CarriedVanillaToolEnchants.appliesTo(List.of(), none, tool, id), "efficiency on " + kind);
        }
        EnchantRoll.Has shears = EnchantRoll.Has.ofTool(io.github.butterflysmp.rpg.core.weapon.ToolKind.SHEARS, true);
        EnchantRoll.Has pickaxe = EnchantRoll.Has.ofTool(io.github.butterflysmp.rpg.core.weapon.ToolKind.PICKAXE, true);
        assertTrue(CarriedVanillaToolEnchants.appliesTo(List.of("iron_pickaxe"), none, pickaxe, "iron_pickaxe"), "silk touch");
        assertFalse(CarriedVanillaToolEnchants.appliesTo(List.of("iron_pickaxe"), none, shears, "shears"), "silk touch");
        // CAUSED: a hand-built state that names Fortune ACTIVE at III on shears (only /rpg enchant could write one). The
        // carried level is 0: the sources' "applies" is the carry's answer, false on shears.
        boolean onShears = CarriedVanillaToolEnchants.appliesTo(List.of(), mining, shears, "shears");
        assertEquals(0, CarriedVanillaToolEnchants.level(Carried.FORTUNE, List.of(new Source(3, onShears, FORTUNE))));
        boolean onPick = CarriedVanillaToolEnchants.appliesTo(List.of(), mining, pickaxe, "iron_pickaxe");
        assertEquals(3, CarriedVanillaToolEnchants.level(Carried.FORTUNE, List.of(new Source(3, onPick, FORTUNE))));
    }

    @Test
    void eachCarriedKindIsItsEffectsAndNoOtherEffectIsOne() {
        assertEquals(Optional.of(Carried.SILK_TOUCH), Carried.of(EnchantEffect.SILK_TOUCH));
        assertEquals(Optional.of(Carried.FORTUNE), Carried.of(EnchantEffect.FORTUNE));
        assertEquals(Optional.of(Carried.EFFICIENCY), Carried.of(EnchantEffect.EFFICIENCY));
        int carried = 0;
        for (EnchantEffect e : EnchantEffect.values()) if (Carried.of(e).isPresent()) carried++;
        assertEquals(3, carried);
    }
}
