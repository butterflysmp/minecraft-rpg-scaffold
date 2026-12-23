package io.github.butterflysmp.rpg.core.enchant;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * SMELTING TOUCH (the seat's brief of 2026-12-21, T2 and T3). Ben, verbatim: <i>"A new unique enchant for Pickaxes - Smelting
 * Touch, blocks mined come out in their smelted form (This should only work on pickaxe related blocks"</i>; asked which
 * blocks, <i>"Everything a furnace smelts"</i>; asked about our placed ore patches, <i>"Yes, smelt it (Recommended)"</i>.
 *
 * <p>THE SWAP IS PURE: drops in, drops out. Each drop that has a furnace SMELTING recipe becomes that recipe's result, at
 * the SAME count; a drop with no recipe, and any drop that is one of OUR items, is returned unchanged. The recipes are the
 * server's own, read ONCE on the main thread at enable into an immutable {@link Recipes} (paper's
 * {@code SmeltingRecipesReader}); no recipe is looked up per break.
 *
 * <p>WHEN IT SMELTS ({@link #smelts}): the held pickaxe's Smelting Touch is ACTIVE, the broken block is in vanilla's
 * {@code mineable/pickaxe} tag (paper reads {@code Tag.MINEABLE_PICKAXE}, the server's own tag, never a hand-written list),
 * and the broken block held no inventory. That last condition is the CONTAINER RULE: a broken container's contents pass
 * through the SAME captured drop list as the block's own loot (READ, the 26.3 server jar: {@code ServerPlayerGameMode
 * .destroyBlock} opens {@code ServerLevel.captureDrops} before {@code removeBlock}, whose {@code LevelChunk.setBlockState}
 * runs {@code BlockEntity.preRemoveSideEffects} -&gt; {@code Containers.dropContents}, and {@code ServerLevel.addEntity}
 * adds every item entity to the capture list while it is open), so the event cannot tell them apart. A container's own
 * block item has no smelting recipe, so leaving its whole break unswapped loses nothing (CC'S CALL 2026-12-21).
 *
 * <p>SEAT PLACEHOLDERS 2026-12-21, OPEN FOR BEN: it smelts the DROP, so Fortune's extra raw ore is smelted too; the smelt
 * gives no extra XP, changes nothing about the tool's wear, and plays no particle or sound.
 */
public final class SmeltingTouch {

    private SmeltingTouch() {}

    /** The enchant's content file name. */
    public static final String ID = "smelting_touch";

    /**
     * One dropped stack, as the swap sees it: its vanilla item id (a bare lower-case key, {@code raw_iron}), its count, and
     * whether it is one of OUR items (a stack carrying our item id in its PDC), which is never smelted, and whether it is the
     * mined block's own loot ({@link #fromMinedBlock}; C2), since only that is smelted. ({@code record}: a class whose fields
     * are the listed components, with equals and toString made for it.)
     */
    public record Drop(String itemId, int amount, boolean ours, boolean ownLoot) {
        public Drop {
            if (itemId == null || itemId.isBlank()) throw new IllegalArgumentException("a drop needs an item id");
        }

        /** A drop of the mined block's own loot ({@code ownLoot} true): an ore patch's payout, and every test before C2. */
        public Drop(String itemId, int amount, boolean ours) {
            this(itemId, amount, ours, true);
        }
    }

    /**
     * IS THIS DROP THE MINED BLOCK'S OWN (C2, the seat's review of #657, 2026-12-21; Ben: "This should only work on pickaxe
     * related blocks"): true when the drop spawned inside the mined block's cell. READ, the 26.3 server jar:
     * <ul>
     *   <li>{@code ServerPlayerGameMode.destroyBlock} opens {@code captureDrops} before {@code removeBlock} and closes it after
     *       {@code playerDestroy}. {@code removeBlock} -&gt; {@code Level.setBlock} -&gt; {@code notifyAndUpdatePhysics} runs
     *       {@code updateNeighbourShapes} AT ONCE, and a neighbour whose {@code updateShape} returns air (a sea pickle,
     *       {@code SeaPickleBlock.updateShape}) goes {@code Block.updateOrDestroy} -&gt; {@code Level.destroyBlock} -&gt;
     *       {@code dropResources} -&gt; {@code popResource}, which adds its item to the open {@code captureDrops}. So the
     *       neighbour's drop rides the mined block's {@code BlockDropItemEvent}. (Kelp and chorus schedule a tick instead
     *       and drop after the event.)</li>
     *   <li>{@code Block.popResource(Level, BlockPos, ItemStack)} spawns every stack at the block's centre {@code +/- 0.25}
     *       on x and z and at {@code y + 0.5 - itemHeight/2 +/- 0.25}: always inside the block's own cell.</li>
     * </ul>
     * {@code Math.floor}, not a cast: a cast truncates toward zero, and at a negative coordinate the two differ.
     */
    public static boolean fromMinedBlock(double x, double y, double z, int blockX, int blockY, int blockZ) {
        return (int) Math.floor(x) == blockX && (int) Math.floor(y) == blockY && (int) Math.floor(z) == blockZ;
    }

    /** The server's furnace SMELTING recipes, input id to result id, immutable once built. */
    public record Recipes(Map<String, String> byInput) {
        public static final Recipes NONE = new Recipes(Map.of());

        public Recipes {
            byInput = byInput == null ? Map.of() : Map.copyOf(byInput);
        }

        /** The result id of smelting {@code itemId}, or empty when no furnace smelts it. */
        public Optional<String> resultOf(String itemId) {
            return Optional.ofNullable(byInput.get(itemId));
        }
    }

    /**
     * DOES THIS BREAK SMELT: Smelting Touch active on the held tool, the block in {@code mineable/pickaxe}, and the block held
     * no inventory (the container rule above).
     */
    public static boolean smelts(boolean active, boolean pickaxeBlock, boolean heldInventory) {
        return active && pickaxeBlock && !heldInventory;
    }

    /** IS SMELTING TOUCH ACTIVE: an active level of at least 1, on a tool it applies to (one its {@code weapon:} names). */
    public static boolean active(int activeLevel, boolean appliesToThisTool) {
        return activeLevel >= 1 && appliesToThisTool;
    }

    /** THE SWAP: every drop with a smelting recipe becomes its result at the same count; the rest unchanged, in order. */
    public static List<Drop> smelt(List<Drop> drops, Recipes recipes) {
        if (drops == null) return List.of();
        Recipes book = recipes == null ? Recipes.NONE : recipes;
        List<Drop> out = new ArrayList<>(drops.size());
        for (Drop d : drops) {
            if (d.ours() || !d.ownLoot()) {   // ours, or a neighbour's drop that rode this event (C2): never smelted
                out.add(d);
                continue;
            }
            Optional<String> result = book.resultOf(d.itemId());
            out.add(result.isPresent() ? new Drop(result.get(), d.amount(), false) : d);
        }
        return List.copyOf(out);
    }
}
