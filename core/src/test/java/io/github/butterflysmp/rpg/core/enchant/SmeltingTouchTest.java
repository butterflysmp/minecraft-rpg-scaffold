package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.enchant.SmeltingTouch.Drop;
import io.github.butterflysmp.rpg.core.enchant.SmeltingTouch.Recipes;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SMELTING TOUCH'S PURE SWAP (the seat's brief of 2026-12-21, T2 and T3). The recipes here are a hand-built book in the
 * shape of the server's own furnace smelting recipes (the pairs Ben was shown: raw metal to ingots, ancient debris to
 * netherite scrap, cobblestone to stone, cobbled deepslate to deepslate, netherrack to nether brick, sandstone to smooth
 * sandstone). The real book is read from the server at enable; only a boot can read it.
 */
class SmeltingTouchTest {

    private static final Recipes BOOK = new Recipes(Map.of(
            "raw_iron", "iron_ingot", "raw_copper", "copper_ingot", "raw_gold", "gold_ingot",
            "ancient_debris", "netherite_scrap", "cobblestone", "stone", "cobbled_deepslate", "deepslate",
            "netherrack", "nether_brick", "sandstone", "smooth_sandstone"));

    private static Drop d(String id, int n) {
        return new Drop(id, n, false);
    }

    @Test
    void everyDropWithARecipeBecomesItsResultAtTheSameCount() {
        assertEquals(List.of(d("iron_ingot", 1)), SmeltingTouch.smelt(List.of(d("raw_iron", 1)), BOOK), "iron ore");
        assertEquals(List.of(d("stone", 1)), SmeltingTouch.smelt(List.of(d("cobblestone", 1)), BOOK), "stone drops cobble");
        assertEquals(List.of(d("deepslate", 1)), SmeltingTouch.smelt(List.of(d("cobbled_deepslate", 1)), BOOK));
        assertEquals(List.of(d("nether_brick", 1)), SmeltingTouch.smelt(List.of(d("netherrack", 1)), BOOK));
        assertEquals(List.of(d("smooth_sandstone", 1)), SmeltingTouch.smelt(List.of(d("sandstone", 1)), BOOK));
        assertEquals(List.of(d("netherite_scrap", 1)), SmeltingTouch.smelt(List.of(d("ancient_debris", 1)), BOOK));
        // SEAT PLACEHOLDER 2026-12-21: it smelts the DROP, so Fortune's extra raw ore is smelted too, count kept.
        assertEquals(List.of(d("copper_ingot", 7)), SmeltingTouch.smelt(List.of(d("raw_copper", 7)), BOOK), "fortune's extras");
    }

    @Test
    void aDropWithNoRecipeAndOneOfOursAreUnchangedAndTheOrderIsKept() {
        Drop ours = new Drop("raw_iron", 1, true);
        List<Drop> in = List.of(d("diamond", 2), ours, d("raw_gold", 3), d("coal", 1));
        assertEquals(List.of(d("diamond", 2), ours, d("gold_ingot", 3), d("coal", 1)), SmeltingTouch.smelt(in, BOOK));
        assertEquals(in, SmeltingTouch.smelt(in, Recipes.NONE), "no book: nothing changes");
        assertEquals(List.of(), SmeltingTouch.smelt(null, BOOK));
    }

    /** The whole truth table of when a break smelts: active, a pickaxe block, and no inventory in the block. */
    @Test
    void itSmeltsOnlyWhenActiveOnAPickaxeBlockThatHeldNoInventory() {
        for (boolean active : new boolean[] {false, true}) {
            for (boolean pickaxe : new boolean[] {false, true}) {
                for (boolean inventory : new boolean[] {false, true}) {
                    assertEquals(active && pickaxe && !inventory, SmeltingTouch.smelts(active, pickaxe, inventory),
                            "active=" + active + " pickaxe=" + pickaxe + " inventory=" + inventory);
                }
            }
        }
    }

    /**
     * THE CONTAINER RULE at the nearest pure seam: a broken furnace's captured drops are its own block item AND its
     * contents (READ, the server jar: both reach one BlockDropItemEvent). With the block holding an inventory nothing is
     * swapped, so the raw iron left inside the furnace comes out raw.
     */
    @Test
    void aBrokenContainersContentsAreNeverSwapped() {
        List<Drop> furnaceBreak = List.of(d("furnace", 1), d("raw_iron", 12), d("cobblestone", 30));
        boolean smelts = SmeltingTouch.smelts(true, true, true);
        assertFalse(smelts);
        List<Drop> out = smelts ? SmeltingTouch.smelt(furnaceBreak, BOOK) : furnaceBreak;
        assertEquals(furnaceBreak, out);
    }

    @Test
    void activeMeansALevelOnAToolItAppliesTo() {
        assertTrue(SmeltingTouch.active(1, true));
        assertFalse(SmeltingTouch.active(0, true), "locked or not active");
        assertFalse(SmeltingTouch.active(1, false), "on a tool it does not name");
        assertEquals("smelting_touch", SmeltingTouch.ID);
    }

    /**
     * C2 (the seat's review of #657, 2026-12-21; Ben: "This should only work on pickaxe related blocks"): ONLY THE MINED
     * BLOCK'S OWN DROPS ARE SMELTED. READ, the 26.3 jar: a neighbour that cannot survive (a sea pickle on the stone) is
     * destroyed inside {@code removeBlock}, while the capture is open, and its drop rides the same event. A drop that is not
     * the mined block's own is left exactly as it was, even when a furnace smelts it (sea pickle to lime dye).
     */
    @Test
    void aDropThatIsNotTheMinedBlocksOwnIsNeverSmelted() {
        List<Drop> in = List.of(new Drop("cobblestone", 1, false, true), new Drop("sea_pickle", 3, false, false));
        assertEquals(List.of(new Drop("stone", 1, false, true), new Drop("sea_pickle", 3, false, false)),
                SmeltingTouch.smelt(in, new Recipes(Map.of("cobblestone", "stone", "sea_pickle", "lime_dye"))));
        assertTrue(new Drop("raw_iron", 2, false).ownLoot(), "the three-part form is the mined block's own");
    }

    /**
     * C2's test of ownership: a drop is the mined block's own when it was spawned inside that block's cell. READ, the 26.3 jar,
     * {@code Block.popResource(Level, BlockPos, ItemStack)}: every stack of a block's loot spawns at the block's centre
     * {@code +/- 0.25} on x and z, and at {@code y + 0.5 - height/2 +/- 0.25} (an item is 0.25 tall), so always inside its own
     * cell; a neighbour's spawns inside the neighbour's. Asserted over the whole spawn box's corners, at negative
     * coordinates too (where a truncating cast and a floor differ), and against each of the six neighbours.
     */
    @Test
    void aDropIsTheMinedBlocksOwnWhenItSpawnedInsideThatBlocksCell() {
        int[][] blocks = {{10, 64, -5}, {-1, -60, 0}, {0, 0, 0}, {-30000, 319, 29999}};
        double half = 0.125;   // EntityType.ITEM's height 0.25, halved, as popResource subtracts it
        for (int[] b : blocks) {
            for (double dx : new double[] {-0.25, 0.25}) for (double dy : new double[] {-0.25, 0.25}) for (double dz : new double[] {-0.25, 0.25}) {
                double x = b[0] + 0.5 + dx, y = b[1] + 0.5 - half + dy, z = b[2] + 0.5 + dz;
                assertTrue(SmeltingTouch.fromMinedBlock(x, y, z, b[0], b[1], b[2]), java.util.Arrays.toString(b) + " own " + x + "," + y + "," + z);
                int[][] faces = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
                for (int[] f : faces) {
                    assertFalse(SmeltingTouch.fromMinedBlock(x + f[0], y + f[1], z + f[2], b[0], b[1], b[2]),
                            java.util.Arrays.toString(b) + " neighbour " + java.util.Arrays.toString(f));
                }
            }
        }
    }

    @Test
    void theBookIsImmutableAndADropNeedsAnId() {
        java.util.HashMap<String, String> source = new java.util.HashMap<>(Map.of("raw_iron", "iron_ingot"));
        Recipes r = new Recipes(source);
        source.put("raw_iron", "gold_ingot");
        assertEquals("iron_ingot", r.resultOf("raw_iron").orElseThrow(), "copied at build");
        assertThrows(UnsupportedOperationException.class, () -> r.byInput().put("x", "y"));
        assertThrows(IllegalArgumentException.class, () -> new Drop(" ", 1, false));
    }
}
