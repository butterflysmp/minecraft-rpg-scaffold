package io.github.butterflysmp.rpg.paper.keyitem;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E4 and E5 (the seat's Eye brief, 2026-12-21): the normal game never uses our Eye, and a plain Eye of Ender is untouched.
 * The decision EXECUTED; its three wirings (the right click in either hand, the main hand's branch, and the crafting
 * screens) READ from the source, since a PlayerInteractEvent and an ItemStack need a running server.
 */
class KeyItemVanillaUsesTest {

    @Test
    void aRightClickWithOurKeyItemIsRefusedAndAPlainEyeIsNot() {
        assertTrue(KeyItemVanillaUses.refusesRightClick(true, true), "ours, right click: refused (thrown, framed)");
        assertFalse(KeyItemVanillaUses.refusesRightClick(true, false), "a plain Eye of Ender: untouched");
        assertFalse(KeyItemVanillaUses.refusesRightClick(false, true), "a left click: nothing to refuse");
        assertFalse(KeyItemVanillaUses.refusesRightClick(false, false));
    }

    private static String body(String code, String header) {
        int at = code.indexOf(header);
        assertTrue(at >= 0, "not found: " + header);
        int open = code.indexOf('{', at);
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(open, i + 1);
        }
        throw new AssertionError("unbalanced: " + header);
    }

    /** Either hand: the hand that clicked (event.getItem()), LOWEST, cancelled whole; the item is never taken. */
    @Test
    void theRightClickIsCancelledInTheHandThatHoldsIt() throws IOException {
        String l = KeyItemsTest.code(Path.of("listener", "RpgListeners.java"));
        assertTrue(l.contains("@EventHandler(priority = EventPriority.LOWEST)\n    public void onKeyItemUse(PlayerInteractEvent event) {"));
        String b = body(l, "public void onKeyItemUse(PlayerInteractEvent event) {");
        assertTrue(b.contains("KeyItemVanillaUses.refusesRightClick(\n"
                + "                action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK,\n"
                + "                io.github.butterflysmp.rpg.paper.keyitem.KeyItems.isKeyItem(event.getItem(), adapters.keys()))) {\n"
                + "            event.setCancelled(true);"), b);
        assertFalse(b.contains("setAmount") || b.contains("remove") || b.contains("setItem"), "the Eye stays in hand");
    }

    /** E5: the main hand's branch stops onRightClick before the hijacked blocks and the weapon's fire. */
    @Test
    void theMainHandBranchStopsEverythingBelowIt() throws IOException {
        String r = body(KeyItemsTest.code(Path.of("listener", "RpgListeners.java")), "public void onRightClick(PlayerInteractEvent event) {");
        int key = r.indexOf("if (io.github.butterflysmp.rpg.paper.keyitem.KeyItems.isKeyItem(event.getPlayer().getInventory().getItemInMainHand(),\n"
                + "                adapters.keys())) {\n            event.setCancelled(true);\n            return;\n        }");
        assertTrue(key > 0, r);
        assertTrue(key < r.indexOf("openHijackedBlock(event)"), "before the hijacked blocks");
        assertTrue(key < r.indexOf("WeaponFire.attempt("), "before the weapon's fire");
    }

    /** E4: every crafting screen of the house asks isOurs, which is gear OR a key item, by the tag. */
    @Test
    void noRecipeNoCrafterAndNoIngredientWalkTakesIt() throws IOException {
        String s = KeyItemsTest.code(Path.of("menu", "CraftMatrixScreen.java"));
        assertEquals("{\n        return isGear(item, keys) || io.github.butterflysmp.rpg.paper.keyitem.KeyItems.isKeyItem(item, keys);\n    }",
                body(s, "public static boolean isOurs(ItemStack item, Keys keys) {"));
        assertTrue(body(s, "public static MatrixVerdict verdict(ItemStack[] matrix, Keys keys) {")
                .contains("return verdict(matrix, item -> isOurs(item, keys));"));
        assertTrue(body(s, "public static boolean neverAnIngredient(ItemStack item, Keys keys) {")
                .contains("return refusedAsIngredient(isOurs(item, keys),"));
        String l = KeyItemsTest.code(Path.of("listener", "RpgListeners.java"));
        assertTrue(body(l, "public void onPrepareCraft(PrepareItemCraftEvent event) {").contains("CraftMatrixScreen.verdict("));
        assertTrue(body(l, "public void onCrafterCraft(CrafterCraftEvent event) {").contains("CraftMatrixScreen.verdict("));
    }
}
