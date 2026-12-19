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


    /**
     * The base is a minted weapon's id, else a minted tool's, else (RULING A) a minted ARMOR piece's, but the armor piece's
     * only at a template the table declares, so a trim stays vanilla's. Shields and accessories are not asked.
     */
    @Test
    void theTableAsksAWeaponId_thenAToolId_thenAnArmorIdAtADeclaredTemplateOnly() throws IOException {
        String l = code("listener/RpgListeners.java");
        String id = body(l, "private String smithableIdOf(ItemStack item, String template)");
        int w = id.indexOf("String weapon = weaponIdOf(item);");
        int t = id.indexOf("String tool = ToolItems.toolId(item, adapters.keys()).orElse(null);");
        int a = id.indexOf("return smithing.declaresTemplate(template)\n"
                + "                ? io.github.butterflysmp.rpg.paper.weapon.ArmorItems.armorId(item, adapters.keys()).orElse(null) : null;");
        assertTrue(w > 0 && t > w && a > t, "weapon, tool, then armor at a declared template: " + id);
        assertFalse(id.contains("shieldId") || id.contains("accessoryId"), "shields and accessories are not asked: " + id);
        String h = body(l, "public void onPrepareSmithing(org.bukkit.event.inventory.PrepareSmithingEvent event)");
        assertTrue(h.contains("String template = materialTokenOf(inv.getInputTemplate());"), h);
        assertTrue(h.contains("smithing.decide(smithableIdOf(base, template),"), h);
        assertTrue(h.contains("case UPGRADE -> event.setResult(upgradeOf(base, decision.result()));"), h);
        // Mutation: decide by weaponIdOf(base) alone -> reddens (a minted diamond pickaxe would be vanilla's, and
        // vanilla's smith copies its tool_id onto the netherite item: READ, TransmuteRecipe.createWithOriginalComponents).
        // Mutation: ask armor at any template -> the armor line reddens (a trim on a minted piece would be refused).
    }

    /** The result is minted by the upgrade of its own kind: a weapon's, a tool's or an armor piece's. */
    @Test
    void theUpgradeIsTheResultKindsOwn() throws IOException {
        String u = body(code("listener/RpgListeners.java"), "private ItemStack upgradeOf(ItemStack base, String resultId)");
        assertTrue(u.contains("if (weapon.isPresent()) return WeaponItems.upgrade(base, weapon.get(), adapters);"), u);
        assertTrue(u.contains("if (tool.isPresent()) return ToolItems.upgrade(base, tool.get(), adapters);"), u);
        assertTrue(u.contains("return armor.find(resultId)\n"
                + "                .map(piece -> io.github.butterflysmp.rpg.paper.weapon.ArmorItems.upgrade(base, piece, adapters)).orElse(null);"), u);
    }

    /** ToolItems.upgrade and ArmorItems.upgrade are WeaponItems.upgrade's shape: re-mint (the carry), then the id. */
    @Test
    void theToolsAndArmorsUpgradeRemintThenRestampTheirId_throughTheSameCarry() throws IOException {
        for (String[] k : new String[][] {{"ToolItems", "ToolDefinition", "toolId"}, {"ArmorItems", "ArmorDefinition", "armorId"}}) {
            String u = body(code("weapon/" + k[0] + ".java"),
                    "public static ItemStack upgrade(ItemStack base, " + k[1] + " into, AdapterContext adapters)");
            int remint = u.indexOf("ItemStack fresh = remint(base, into, adapters);");
            int stamp = u.indexOf("set(adapters.keys()." + k[2] + ",\n                org.bukkit.persistence.PersistentDataType.STRING, into.id())");
            assertTrue(remint > 0 && stamp > remint, k[0] + ": remint first, then the id: " + u);
            String r = body(code("weapon/" + k[0] + ".java"),
                    "public static ItemStack remint(ItemStack old, " + k[1] + " current, AdapterContext adapters)");
            assertTrue(r.contains("GearItems.carryInstanceData(oldMeta, meta, adapters.keys()." + k[2] + ",\n"
                    + "                    adapters.keys(), old.getType(), fresh.getType());"), k[0] + ": the same carry, from the OLD type onto the NEW (2026-12-19): " + r);
        }
        // Mutation: stamp the base's id (or none) -> the netherite piece would answer to diamond_* -> reddens.
    }

    /** The witness line names any kind's ids, with the same template rule (TL3 reads the offer; a take writes this). */
    @Test
    void theSmithLineNamesEveryKind() throws IOException {
        String w = body(code("listener/RpgListeners.java"), "public void onSmithItem(org.bukkit.event.inventory.SmithItemEvent event)");
        assertTrue(w.contains("String template = materialTokenOf(event.getInventory().getInputTemplate());"), w);
        assertTrue(w.contains("String from = smithableIdOf(event.getInventory().getInputEquipment(), template);"), w);
        assertTrue(w.contains("String to = smithableIdOf(result, template);"), w);
    }
}
