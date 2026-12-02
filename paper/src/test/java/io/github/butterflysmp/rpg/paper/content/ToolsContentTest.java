package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.paper.weapon.ToolLore;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SHIPPED TOOLS, READ FROM {@code content/tools/} (the seat's brief of 2026-12-02, "the rest of the tools").
 *
 * <p><b>T1, BEN: "c none ... remove the lines from the iron tools too".</b> No shipped tool carries a flavour line, and
 * its tooltip is the footer alone: no flavour line, and no blank line left where one stood. {@code flavor} stays a legal
 * key ({@link #flavorIsStillALegalKey}), because a future tool may have one.
 *
 * <p>Every row walks the files through the real {@link ToolLoader}, never a list typed here a second time.
 */
class ToolsContentTest {

    static Logger quiet() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return log;
    }

    static ToolRegistry shipped() {
        File dir = Path.of("src", "main", "resources", "content", "tools").toFile();
        assertTrue(dir.isDirectory(), "no tools at " + dir.getAbsolutePath());
        ToolRegistry tools = new ToolLoader(quiet()).loadAll(dir);
        assertFalse(tools.all().isEmpty(), "the walk found no tools; a count of nothing proves nothing");
        return tools;
    }

    private static List<String> plainLore(ToolDefinition tool) {
        return ToolLore.build(tool).stream().map(PlainTextComponentSerializer.plainText()::serialize).toList();
    }

    @Test
    void noShippedToolHasAFlavourLine() {
        for (ToolDefinition tool : shipped().all()) {
            assertEquals(List.of(), tool.flavor(), tool.id() + " carries a flavour line");
        }
        // Mutation: put one flavor: line back on iron_pickaxe -> reddens.
    }

    /**
     * THE WHOLE TOOLTIP OF EACH SHIPPED TOOL IS TWO LINES: the footer's own separator and the footer. So there is no
     * flavour line AND no blank line left where it stood (a flavour block is a blank plus its lines, GearLore.appendFlavor).
     */
    @Test
    void everyShippedToolsLoreIsTheFooterAlone() {
        for (ToolDefinition tool : shipped().all()) {
            List<String> lore = plainLore(tool);
            assertEquals(2, lore.size(), tool.id() + ": " + lore);
            assertEquals("", lore.get(0), tool.id() + ": the footer's separator");
            assertTrue(lore.get(1).endsWith(" " + io.github.butterflysmp.rpg.core.weapon.ToolLoreLines.kindNoun(tool.kind())),
                    tool.id() + ": " + lore);
        }
        // Mutation: GearLore.appendFlavor emits its blank before the empty check -> 3 lines -> reddens.
    }

    /** The iron pickaxe whole, the row TL2 reads in game: exactly these two lines. */
    @Test
    void theIronPickaxesLoreWhole() {
        ToolDefinition pick = shipped().find("iron_pickaxe").orElseThrow();
        assertEquals("Iron Pickaxe", pick.displayName());
        assertEquals(List.of("", "Common Pickaxe"), plainLore(pick));
    }

    /** A future tool may still author flavour: the key is read, and its lines render (the schema is not cut). */
    @Test
    void flavorIsStillALegalKey(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("t.yml"), """
                tools:
                  iron_pickaxe:
                    kind: pickaxe
                    display_name: "Iron Pickaxe"
                    rarity: common
                    flavor:
                      - "a line"
                """);
        ToolDefinition t = new ToolLoader(quiet()).loadAll(dir.toFile()).find("iron_pickaxe").orElseThrow();
        assertEquals(List.of("a line"), t.flavor());
        assertEquals(List.of("", "a line", "", "Common Pickaxe"), plainLore(t));
        // Mutation: stop reading flavor in ToolLoader.parse -> reddens.
    }
}
