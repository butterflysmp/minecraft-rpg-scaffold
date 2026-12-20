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

    /**
     * A method's own body, bounded structurally: from its signature to the first line after it that closes a member at
     * four spaces' indent ({@code "    }"}). Never a line count.
     */
    private static List<String> body(List<String> l, String signature) {
        int h = at(l, signature);
        assertTrue(h >= 0, "the method exists: " + signature);
        int end = h + 1;
        while (end < l.size() && !l.get(end).equals("    }")) end++;
        assertTrue(end < l.size(), "the method closes: " + signature);
        return l.subList(h, end + 1);
    }

    private static boolean has(List<String> body, String needle) {
        return body.stream().anyMatch(line -> line.contains(needle));
    }

    /**
     * N1 (amendment 2): the helper carries out core's ONE decision ({@code ToolWear.decide}, executed in ToolWearTest), so
     * the notice's condition is core's and cannot sit in a branch here that skips the ordinary crossing.
     */
    @Test
    void theHelperCarriesOutCoresOneDecision() throws IOException {
        List<String> t = code(Path.of("weapon", "ToolDurability.java"));
        List<String> wear = body(t, "public static void floorVanillaWear(");
        // T1: our Unbreaking, off the tool's own stack, into core's decision.
        assertTrue(has(wear, "int unbreaking = ours ? EnchantItems.activeLevel(item, keys, Unbreaking.ID) : 0;"));
        assertTrue(has(wear, ": ToolWear.decide(ours, current, amount, max.getAsInt(), unbreaking,"));
        assertTrue(has(wear, "if (decision.action() == ToolWear.Action.CANCEL) cancel.run();"));
        assertTrue(has(wear, "if (decision.action() == ToolWear.Action.SET) setDamage.accept(decision.amount());"));
        // RESTATED 2026-12-19 (the elytra, E5): the tool notice is not said for a glide piece, which has the armour's; was "&& !weapon)".
        assertTrue(has(wear, "if (decision.tellPlayer() && player != null && !weapon && !glide) ToolBrokenNotice.notify(player, cooldowns);"));
        int decided = at(wear, "ToolWear.Decision decision = ");
        assertTrue(wear.subList(decided, wear.size()).stream().noneMatch(line -> line.contains("return;")),
                "no return between the decision and the notice can skip it");
        assertTrue(wear.stream().noneMatch(line -> line.contains("crossesIntoBroken")), "the crossing is core's to decide");
        List<String> refuses = body(t, "public static boolean refuses(Player player, ItemStack item, Keys keys) {");
        assertTrue(has(refuses, "return ToolWear.refusesUse(ToolItems.toolId(item, keys).isPresent(),"), "the refusal is core's");
        // N2: the creative exemption reaches core's refusal.
        assertTrue(has(refuses, "player != null && player.getGameMode() == GameMode.CREATIVE,"), "creative is never refused");
    }

    /**
     * G2 (the seat, 2026-12-19): a MINTED WEAPON's vanilla wear is floored by the same helper both handlers call, through
     * core's {@code ToolWear.decideWeapon} (executed in WeaponVanillaWearTest), with the weapon's own broken notice. Pinned
     * inside the helper's own body, never by a line count; the two handlers' calls are pinned above.
     */
    @Test
    void aMintedWeaponsVanillaWearIsFlooredWithItsOwnNotice() throws IOException {
        List<String> wear = body(code(Path.of("weapon", "ToolDurability.java")), "public static void floorVanillaWear(");
        assertTrue(has(wear, "boolean weapon = !ours && WeaponItems.weaponId(item, keys).isPresent();"),
                "a minted weapon is counted, by its weapon_id");
        assertTrue(has(wear, "ToolWear.Decision decision = weapon ? HitWear.decide(charged, charged, current, amount, max.getAsInt())"),
                "a weapon asks core's weapon decision (H1: HitWear.decide, G2's decideWeapon for every uncharged wear)");
        assertTrue(has(wear, "if (decision.tellPlayer() && player != null && weapon) BrokenNotice.notify(player, cooldowns);"),
                "the weapon's own notice, on core's crossing, never for a mob");
        assertTrue(wear.stream().noneMatch(line -> line.contains("return;")
                && wear.indexOf(line) > at(wear, "boolean weapon = ")), "no return after the weapon is counted can skip it");
    }

    /** N2 (amendment 2): what each refusal actually does, inside its own handler's body. */
    @Test
    void eachRefusalDoesWhatItSays() throws IOException {
        List<String> l = code(Path.of("listener", "RpgListeners.java"));
        List<String> use = body(l, "public void onBrokenToolUse(PlayerInteractEvent event) {");
        assertTrue(has(use, "if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;"),
                "a right click on a block only");
        assertTrue(has(use, "event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);"), "the item's own use denied");
        List<String> dispense = body(l, "public void onBrokenToolDispense(org.bukkit.event.block.BlockDispenseEvent event) {");
        assertTrue(has(dispense, "if (event.getItem().getType() == Material.SHEARS"), "shears only");
        assertTrue(has(dispense, "event.setCancelled(true);"));
        for (String signature : List.of("public void onBrokenToolBreak(BlockBreakEvent event) {",
                "public void onBrokenToolShearEntity(org.bukkit.event.player.PlayerShearEntityEvent event) {",
                "public void onBrokenToolShearBlock(io.papermc.paper.event.block.PlayerShearBlockEvent event) {")) {
            assertTrue(has(body(l, signature), "event.setCancelled(true);"), "it cancels: " + signature);
        }
    }
}
