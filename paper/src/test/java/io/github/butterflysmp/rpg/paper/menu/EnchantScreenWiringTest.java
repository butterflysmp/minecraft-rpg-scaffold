package io.github.butterflysmp.rpg.paper.menu;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE ENCHANTING SCREEN PAINTS WHAT {@link EnchantMenuLayout} SAYS (update 6, 2026-12-20), read from source.
 *
 * <p><b>Why from source.</b> {@code new ItemStack(Material)} cannot run in this loop ({@code MenuIconMarkingWiringTest}
 * records the reading), so what the layout's pure functions say is pinned in {@code EnchantMenuLayoutTest}, and this
 * pins that {@code EnchantMenu} paints with them: grey headers while the input slot is empty, coloured ones once gear
 * resolves, and Ben's words on the two info items through {@code MenuIcons.line} (which sets italic off). What the
 * screen LOOKS like in a client stays UNREAD until Ben opens it.
 */
class EnchantScreenWiringTest {

    private static final Path MENU = Path.of(
            "src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "menu", "EnchantMenu.java");

    /** The source with its comment lines dropped, so a hit is code and never prose about it. */
    private static String code() throws IOException {
        String src = Files.readString(MENU, StandardCharsets.UTF_8).replace("\r", "");
        return String.join("\n", src.lines()
                .filter(l -> {
                    String s = l.strip();
                    return !s.startsWith("*") && !s.startsWith("/*") && !s.startsWith("//");
                })
                .toList());
    }

    /** The body of the method whose declaration starts with {@code signature}, braces balanced. */
    private static String body(String src, String signature) {
        int at = src.indexOf(signature);
        assertTrue(at >= 0, "the scan finds " + signature);
        int open = src.indexOf('{', at);
        int depth = 0;
        for (int i = open; i < src.length(); i++) {
            if (src.charAt(i) == '{') depth++;
            if (src.charAt(i) == '}' && --depth == 0) return src.substring(open, i + 1);
        }
        throw new AssertionError("unbalanced body: " + signature);
    }

    /**
     * GREY WHILE THE SLOT IS EMPTY. {@code render} hands {@code renderHeaders} a null class when no gear resolves, BEFORE
     * its early return, and {@code renderHeaders} asks {@code headerShown}, whose null answer is the grey header. Every
     * repaint (placing, taking out, a click) runs {@code render}, so the headers follow the slot.
     */
    @Test
    void theScreenPaintsGreyHeadersWhenTheSlotIsEmpty() throws IOException {
        String render = body(code(), "private void render()");
        int headers = render.indexOf("\n        renderHeaders(gear == null ? null : gear.gearClass());\n");
        int early = render.indexOf("if (gear == null)");
        assertTrue(headers >= 0, "render paints the headers with a null class when no gear resolves");
        assertTrue(early >= 0, "CONTROL: the early return is still there to be ordered against");
        assertTrue(headers < early, "the headers are painted before the empty slot's early return");

        String paint = body(code(), "private void renderHeaders(GearClass heldClass)");
        assertTrue(paint.contains("EnchantMenuLayout.headerShown(slot, heldClass)"), "the shown header decides grey or colour");
        assertFalse(paint.contains("EnchantMenuLayout.headerFor("), "no path paints a coloured header past the grey rule");
        assertTrue(paint.contains("Material.valueOf(header.material())"), "the header's material is the layout's");
        assertTrue(paint.contains("MenuIcons.line(header.name(), header.nameColor())"), "the header's name and colour");
    }

    /** The "Enchanting" item: ONE lore, painted before the early return, so the same rows show with and without gear. */
    @Test
    void theEnchantingItemIsPaintedOnceWithBensRows() throws IOException {
        String render = body(code(), "private void render()");
        // A WHOLE LINE, not a substring: "if (gear != null) getInventory().setItem(INFO_SLOT, enchantingIcon());" contains
        // the statement and paints it only with gear (mutation M12, 2026-12-20, stayed green against a substring check).
        int info = render.indexOf("\n        getInventory().setItem(INFO_SLOT, enchantingIcon());\n");
        assertTrue(info >= 0, "render paints the info item, unconditionally, as a statement of its own");
        assertTrue(info < render.indexOf("if (gear == null)"), "before the early return: with and without gear alike");
        assertTrue(render.indexOf("setItem(INFO_SLOT") == render.lastIndexOf("setItem(INFO_SLOT"),
                "painted in one place, so there is one lore");

        String icon = body(code(), "private ItemStack enchantingIcon()");
        assertTrue(icon.contains("Material.ENCHANTING_TABLE"), "its material is unchanged");
        assertTrue(icon.contains("MenuIcons.name(\"Enchanting\")"), "its name is unchanged");
        assertTrue(icon.contains("infoLines(EnchantMenuLayout.enchantingLore())"), "its lore is the layout's");
    }

    /** "Bookshelf Power": its name and lore are the layout's, and every info line goes through MenuIcons.line. */
    @Test
    void theBookshelfItemIsTheLayoutsWords() throws IOException {
        String icon = body(code(), "private ItemStack bookshelfIcon()");
        assertTrue(icon.contains("infoLine(EnchantMenuLayout.bookshelfName(bookshelfPower))"), "the name");
        assertTrue(icon.contains("infoLines(EnchantMenuLayout.bookshelfLore(bookshelfPower))"), "the lore");

        String line = body(code(), "private static Component infoLine(EnchantMenuLayout.InfoLine line)");
        assertTrue(line.contains("MenuIcons.line(line.text(), line.color())"), "each row takes its own colour, italic off");
    }
}
