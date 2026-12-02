package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T3, THE PAPER HALF (the seat's brief of 2026-12-02): a minted TOOL reaches the smithing table's ONE handler by its
 * {@code tool_id}, and its upgrade is the SAME shape as the sword's, through the SAME carry. The table needs a live
 * server, so the wiring is pinned from the source, comments stripped, as {@code SmithingSourceTest} pins the sword's.
 *
 * <p>What the carry moves is {@code GearItems.carryInstanceData}, one method for every kind: the id tag (then restamped
 * to the upgrade's), the wear clamped to the NEW material's maximum, the enchant container (raw bytes: candidates, levels,
 * the rolled mark), the quiver and the gear score. The name and the lore are DISPLAY, rebuilt from the upgrade's
 * definition, so an anvil rename does not cross the table, for a tool exactly as for the sword.
 */
class SmithingToolsSourceTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(String file) throws IOException {
        String src = Files.readString(PAPER.resolve(file)).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    private static String body(String code, String signature) {
        int from = code.indexOf(signature);
        assertTrue(from >= 0, "found: " + signature);
        int to = code.length();
        for (String next : new String[] {"@EventHandler", "\n    public ", "\n    private ", "\n    static "}) {
            int i = code.indexOf(next, from + signature.length());
            if (i >= 0 && i < to) to = i;
        }
        return code.substring(from, to);
    }

    /** The base is a minted weapon's id, else a minted tool's; any other item (armor included) stays vanilla's. */
    @Test
    void theTableAsksForAWeaponIdThenAToolId_andNothingElse() throws IOException {
        String l = code("listener/RpgListeners.java");
        String id = body(l, "private String smithableIdOf(ItemStack item)");
        assertTrue(id.contains("String weapon = weaponIdOf(item);"), id);
        assertTrue(id.contains("return weapon != null ? weapon : ToolItems.toolId(item, adapters.keys()).orElse(null);"), id);
        assertFalse(id.contains("armorId") || id.contains("shieldId") || id.contains("accessoryId"),
                "armor, shields and accessories are not touched by this stack: " + id);
        String h = body(l, "public void onPrepareSmithing(org.bukkit.event.inventory.PrepareSmithingEvent event)");
        assertTrue(h.contains("smithing.decide(smithableIdOf(base),"), h);
        assertTrue(h.contains("case UPGRADE -> event.setResult(upgradeOf(base, decision.result()));"), h);
        // Mutation: decide by weaponIdOf(base) alone -> reddens (a minted diamond pickaxe would be vanilla's, and
        // vanilla's smith copies its tool_id onto the netherite item: READ, TransmuteRecipe.createWithOriginalComponents).
    }

    /** The result is minted by the upgrade of its own kind: the weapon's for a weapon id, the tool's for a tool id. */
    @Test
    void theUpgradeIsTheResultKindsOwn() throws IOException {
        String u = body(code("listener/RpgListeners.java"), "private ItemStack upgradeOf(ItemStack base, String resultId)");
        assertTrue(u.contains("if (weapon.isPresent()) return WeaponItems.upgrade(base, weapon.get(), adapters);"), u);
        assertTrue(u.contains("return tools.find(resultId).map(tool -> ToolItems.upgrade(base, tool, adapters)).orElse(null);"), u);
    }

    /** ToolItems.upgrade is WeaponItems.upgrade's shape: re-mint (the carry), then the id is the upgrade's. */
    @Test
    void theToolsUpgradeRemintsThenRestampsTheToolId_throughTheSameCarry() throws IOException {
        String u = body(code("weapon/ToolItems.java"),
                "public static ItemStack upgrade(ItemStack base, ToolDefinition into, AdapterContext adapters)");
        int remint = u.indexOf("ItemStack fresh = remint(base, into, adapters);");
        int stamp = u.indexOf("set(adapters.keys().toolId,\n                org.bukkit.persistence.PersistentDataType.STRING, into.id())");
        assertTrue(remint > 0 && stamp > remint, "remint first, then the id: " + u);
        String r = body(code("weapon/ToolItems.java"),
                "public static ItemStack remint(ItemStack old, ToolDefinition current, AdapterContext adapters)");
        assertTrue(r.contains("GearItems.carryInstanceData(oldMeta, meta, adapters.keys().toolId,\n"
                + "                    adapters.keys(), fresh.getType());"), "the same carry, clamped to the NEW type: " + r);
        // Mutation: stamp the base's id (or none) -> the netherite tool would answer to diamond_pickaxe -> reddens.
    }

    /** The witness line names a tool's ids as it names a weapon's (TL3 reads it). */
    @Test
    void theSmithLineNamesEitherKind() throws IOException {
        String w = body(code("listener/RpgListeners.java"), "public void onSmithItem(org.bukkit.event.inventory.SmithItemEvent event)");
        assertTrue(w.contains("String from = smithableIdOf(event.getInventory().getInputEquipment());"), w);
        assertTrue(w.contains("String to = smithableIdOf(result);"), w);
    }
}
