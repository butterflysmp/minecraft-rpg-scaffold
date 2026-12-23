package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SMELTING TOUCH'S WIRING (the seat's brief of 2026-12-21, T2 and T3), read from the source because no test here can hold
 * an ItemStack or raise a BlockDropItemEvent (no server). The rules are core's ({@code SmeltingTouchTest}); what only a
 * running server shows (the recipe count, an ingot in the hand) is for a gate.
 */
class SmeltingTouchWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The file's code: comment lines dropped, and every run of whitespace made one space (EnchantConversionWiringTest's). */
    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(PAPER.resolve(file), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    private static int count(String haystack, String needle) {
        return haystack.split(Pattern.quote(needle), -1).length - 1;
    }

    /** The book is read once at enable and bound BEFORE the listeners are registered, so no break runs without it. */
    @Test
    void theRecipesAreReadOnceAndBoundBeforeRegistration() throws IOException {
        String plugin = flat(Path.of("RpgPlugin.java"));
        assertEquals(1, count(plugin, "SmeltingTouchItems.readRecipes(Bukkit.recipeIterator())"), "read once");
        int bound = plugin.indexOf("listeners.bindSmeltingRecipes(smeltingBook.recipes());");
        int mining = plugin.indexOf("mining.bindPayoutSmelt(");
        int registered = plugin.indexOf("getServer().getPluginManager().registerEvents(listeners, this);");
        assertTrue(bound > 0 && mining > 0 && registered > 0, bound + " " + mining + " " + registered);
        assertTrue(bound < registered && mining < registered, "bound before registerEvents");
        assertEquals(1, count(plugin, "registerEvents(listeners, this)"), "no new registration point");
    }

    /**
     * C1 (the seat's review of #657, 2026-12-21): the per-break SMELTING-TOUCH line sits behind the player's own
     * {@code /rpg mining trace} switch, off by default, as every MINING per-action line does (MiningService.trace). The
     * handler prints it in one place only, and only inside that switch.
     */
    @Test
    void thePerBreakLineIsBehindTheMiningTraceSwitch() throws IOException {
        String listeners = flat(Path.of("listener", "RpgListeners.java"));
        assertEquals(1, count(listeners, "\"SMELTING-TOUCH player=\""), "one per-break line");
        assertEquals(1, count(listeners, "if (changed > 0 && mining.isTracing(event.getPlayer())) {"
                + " adapters.log().info(\"SMELTING-TOUCH player=\""), "printed only while the switch is on");
        String mining = flat(Path.of("mining", "MiningService.java"));
        assertEquals(1, count(mining, "private final Set<UUID> tracing = new HashSet<>();"), "the switch starts empty: off");
    }

    /** The drop event and the patch payout both go through the one helper, which calls core's pure swap. */
    @Test
    void bothRoutesCallTheOneSwap() throws IOException {
        String listeners = flat(Path.of("listener", "RpgListeners.java"));
        assertEquals(1, count(listeners, "SmeltingTouchItems.onDrops(event, smeltingRecipes, tools,"), "the drop route");
        assertEquals(1, count(listeners, "public void onSmeltingTouchDrops(org.bukkit.event.block.BlockDropItemEvent event)"));
        String mining = flat(Path.of("mining", "MiningService.java"));
        assertEquals(1, count(mining, "String paid = payoutSmelt.apply(player, ore.payoutItem());"), "the patch route");
        assertEquals(1, count(mining, "Material item = Material.matchMaterial(paid);"), "the patch pays the smelted id");
        String items = flat(Path.of("weapon", "SmeltingTouchItems.java"));
        assertEquals(2, count(items, "SmeltingTouch.smelt("), "both routes use the one pure swap");
        assertEquals(1, count(items, "SmeltingTouch.smelts(active, pickaxeBlock, heldInventory)"), "the gate of a block's break");
        assertEquals(1, count(items, "Tag.MINEABLE_PICKAXE.isTagged(event.getBlockState().getType())"), "the server's own tag");
        assertEquals(1, count(items, "event.getBlockState() instanceof InventoryHolder"), "the container rule");
        // C2 (2026-12-21): each captured drop is asked, by core, whether it spawned in the mined block's own cell.
        assertEquals(1, count(items, "SmeltingTouch.fromMinedBlock(at.getX(), at.getY(), at.getZ(), mined.getX(), mined.getY(), mined.getZ())"),
                "only the mined block's own drops");
        assertEquals(1, count(items, "Location at = entity.getLocation();"), "the drop's spawn point");
        // C3 (2026-12-21): ours() hands the stack's container to oursIn, which SmeltingTouchOursTest pins.
        assertEquals(1, count(items, "return stack != null && stack.hasItemMeta() && oursIn(stack.getItemMeta().getPersistentDataContainer(), keys.toolId.getNamespace());"),
                "ours reads the stack's own container");
        assertEquals(1, count(items, "org.bukkit.block.BlockState mined = event.getBlockState();"), "the mined block's position");
    }
}
