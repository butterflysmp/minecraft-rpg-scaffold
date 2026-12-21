package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolKind;
import io.github.butterflysmp.rpg.paper.content.ToolLoader;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T1's carried half (the seat's brief of 2026-12-02): AN IRON TOOL MINTED BEFORE THE FLAVOUR WAS REMOVED LOSES ITS LINE AT
 * THE EXISTING REFRESH (the join and {@code /rpg refresh}), and no new refresh path is added.
 *
 * <p>The tomes' old-form shape ({@code BlinkTomeEnchantsTest}'s F1 rows): a unit test cannot build an ItemStack (no server),
 * so the re-mint is held as its two halves. (1) The path: the refresh reaches a tool by its {@code tool_id}, re-mints it
 * through {@code ToolItems.remint}, which carries instance data (no lore among it) and then SETS the whole lore from the
 * definition loaded now. (2) The function that lore is built from, on the shipped iron pickaxe: the footer alone. The item
 * itself is the gate's (TL2).
 */
class ToolOldFormRefreshTest {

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
        for (String next : new String[] {"\n    public ", "\n    private ", "\n    static "}) {
            int i = code.indexOf(next, from + signature.length());
            if (i >= 0 && i < to) to = i;
        }
        return code.substring(from, to);
    }

    @Test
    void theRefreshReachesATool_andTheRemintSetsTheWholeLoreFromTheDefinitionNow() throws IOException {
        String refresh = body(code("weapon/GearRefresher.java"), "public static int refresh(");
        assertTrue(refresh.contains("rebuilt = rebuild(item, keys.toolId, tools, adapters);"), refresh);
        String dispatch = body(code("weapon/GearItems.java"), "public static ItemStack remint(");
        assertTrue(dispatch.contains("case ToolDefinition tool -> ToolItems.remint(item, tool, adapters);"), dispatch);

        String remint = body(code("weapon/ToolItems.java"),
                "public static ItemStack remint(ItemStack old, ToolDefinition current, AdapterContext adapters)");
        int mint = remint.indexOf("ItemStack fresh = mint(current, adapters);");
        int carry = remint.indexOf("GearItems.carryInstanceData(oldMeta, meta, adapters.keys().toolId,");
        int lore = remint.indexOf("applyLore(meta, current, adapters);");
        assertTrue(mint >= 0 && carry > mint && lore > carry, "mint, carry, then the lore from current: " + remint);

        String apply = body(code("weapon/ToolItems.java"), "private static void applyLore(");
        // Since 2026-12-12 (the seat's O2) the lore is the tool's tooltip(...), its blocks through the one assembler; until
        // then ToolLore.build, then EnchantLore.applied. Still a SET of the whole lore.
        assertTrue(apply.contains("meta.lore(tooltip(tool, state, adapters.enchants()));"), "a SET of the whole lore, not an append: " + apply);
        String tooltip = body(code("weapon/ToolItems.java"), "public static List<Component> tooltip(");
        assertTrue(tooltip.contains("return ToolLore.blocks(tool).withEnchants(EnchantLore.lines(state, enchants, GearItems.gearClassOf(tool))).lines();"), tooltip);

        String carried = body(code("weapon/GearItems.java"), "public static void carryInstanceData(");
        assertFalse(carried.toLowerCase().contains("lore"), "the carry moves no lore: " + carried);
        // Mutation: carry the old lore across in carryInstanceData -> the last assertion reddens.
    }

    @Test
    void theOldFormsLine_isNotInTheLoreTheRefreshBuilds() {
        // The old form, as minted before this change: its flavour block above the footer.
        ToolDefinition old = new ToolDefinition("iron_pickaxe", "Iron Pickaxe", Rarity.COMMON, "iron_pickaxe",
                ToolKind.PICKAXE, List.of("Bites stone like it owes it money."));
        assertEquals(List.of("Bites stone like it owes it money.", "", "Common Pickaxe"), plain(ToolLore.build(old)),
                "the control: the old form's lore carries the line");

        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        ToolDefinition now = new ToolLoader(log).loadAll(Path.of("src/main/resources/content/tools").toFile())
                .find("iron_pickaxe").orElseThrow();
        assertEquals(List.of("", "Common Pickaxe"), plain(ToolLore.build(now)), "what the refresh sets, from content now");
    }

    private static List<String> plain(List<net.kyori.adventure.text.Component> lore) {
        return lore.stream().map(PlainTextComponentSerializer.plainText()::serialize).toList();
    }
}
