package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * OUR TOOLS NEVER BREAK (Ben's bug, 2026-12-18), the paper wiring, by reading the source: every handler needs a live
 * server, so the decisions are pinned in core ({@code ToolWearTest}) and this pins that each event asks them, registered.
 */
class ToolDurabilityWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> code(Path p) throws IOException {
        return Files.readAllLines(MAIN.resolve(p), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList();
    }

    private static int at(List<String> c, String needle) {
        for (int i = 0; i < c.size(); i++) if (c.get(i).contains(needle)) return i;
        return -1;
    }

    /** The handler's signature, its annotation on the line above, and its body naming {@code call} within three lines. */
    private static void handler(List<String> l, String signature, String annotation, String call) {
        int h = at(l, signature);
        assertTrue(h > 0, "the handler exists: " + signature);
        assertTrue(l.get(h - 1).contains(annotation), "registered as " + annotation + ": " + signature);
        boolean calls = false;
        for (int i = h + 1; i <= h + 3; i++) calls |= l.get(i).contains(call);
        assertTrue(calls, signature + " asks " + call);
    }

    @Test
    void theWearIsFlooredForAPlayerAndForAMob() throws IOException {
        List<String> l = code(Path.of("listener", "RpgListeners.java"));
        String highest = "@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)";
        handler(l, "public void onToolItemDamage(PlayerItemDamageEvent event) {", highest, "ToolDurability.floorVanillaWear(");
        handler(l, "public void onToolItemDamageByMob(io.papermc.paper.event.entity.EntityDamageItemEvent event) {", highest,
                "ToolDurability.floorVanillaWear(");
    }

    @Test
    void aBrokenToolsUsesAreRefused() throws IOException {
        List<String> l = code(Path.of("listener", "RpgListeners.java"));
        String lowest = "@EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)";
        handler(l, "public void onBrokenToolBreak(BlockBreakEvent event) {", lowest, "ToolDurability.refuses(");
        handler(l, "public void onBrokenToolUse(PlayerInteractEvent event) {", "@EventHandler(priority = EventPriority.LOWEST)",
                "ToolDurability.refuses(");
        handler(l, "public void onBrokenToolShearEntity(org.bukkit.event.player.PlayerShearEntityEvent event) {", lowest,
                "ToolDurability.refuses(");
        handler(l, "public void onBrokenToolShearBlock(io.papermc.paper.event.block.PlayerShearBlockEvent event) {", lowest,
                "ToolDurability.refuses(");
        handler(l, "public void onBrokenToolDispense(org.bukkit.event.block.BlockDispenseEvent event) {", lowest,
                "ToolDurability.refuses(");
    }

    /** T2 (amendment 1): a broken tool's click on a patch slot is refused BEFORE the patch judges it, with the notice. */
    @Test
    void aBrokenToolMinesNoPatch() throws IOException {
        List<String> l = code(Path.of("listener", "RpgListeners.java"));
        int h = at(l, "public void onMiningBlockDamage(BlockDamageEvent event) {");
        assertTrue(h > 0, "the patch's handler exists");
        assertTrue(l.get(h + 1).contains("ToolDurability.refuses(event.getPlayer(), event.getItemInHand(), adapters.keys())")
                && l.get(h + 2).contains("mining.isSlotBlock(event.getBlock())"), "it asks the refusal, on a slot block");
        assertTrue(l.get(h + 3).contains("event.setCancelled(true);")
                && l.get(h + 4).contains("ToolBrokenNotice.notify(event.getPlayer(), cooldowns);")
                && l.get(h + 5).contains("return;"), "refused: protected, told, and never judged");
        assertTrue(l.get(h + 7).contains("mining.onBlockDamage(event);"), "an unrefused click is judged as before");
    }

    @Test
    void theHelperAsksCoreForEveryDecision() throws IOException {
        List<String> t = code(Path.of("weapon", "ToolDurability.java"));
        // T1: our Unbreaking, off the tool's own stack, into core's per-point roll before the floor.
        int level = at(t, "int unbreaking = ours ? EnchantItems.activeLevel(item, keys, Unbreaking.ID) : 0;");
        int landed = at(t, "int landed = ToolWear.wearToLand(ours, current, amount, max.getAsInt(), unbreaking,");
        assertTrue(level > 0 && landed == level + 1, "the tool's Unbreaking level feeds the wear");
        int cancel = at(t, "cancel.run();");
        int set = at(t, "setDamage.accept(landed);");
        assertTrue(landed > 0 && cancel > landed && set > cancel, "core's amount, then the cancel at the floor, then the cut");
        assertTrue(at(t, "ToolWear.crossesIntoBroken(current, landed, max.getAsInt())") > set, "the notice on the crossing");
        assertTrue(at(t, "return ToolWear.refusesUse(ToolItems.toolId(item, keys).isPresent(),") > 0, "the refusal is core's");
    }
}
