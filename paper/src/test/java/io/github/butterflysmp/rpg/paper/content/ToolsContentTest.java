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
     * flavour line AND no blank line left where it stood (the blanks are Tooltip's since 2026-12-12; a flavour block was a blank plus its lines, GearLore.appendFlavor).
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
        // Mutation: Tooltip.lines keeps an EMPTY flavour block -> 3 lines -> reddens.
    }

    /** The iron pickaxe whole, the row TL2 reads in game: exactly these two lines. */
    @Test
    void theIronPickaxesLoreWhole() {
        ToolDefinition pick = shipped().find("iron_pickaxe").orElseThrow();
        assertEquals("Iron Pickaxe", pick.displayName());
        assertEquals(List.of("", "Common Pickaxe"), plainLore(pick));
    }

    /**
     * T2 (and T3's rows once they land): EVERY SHIPPED TOOL'S KIND, RARITY AND CLAIM, by rules over the files rather than
     * a list typed a second time. The kind is the id's last token (the record already refuses a disagreement; this
     * reads it). Rarity, BEN ("1. yes"): the id's tier token {@code diamond} or {@code netherite} is UNCOMMON, every
     * other tool COMMON (shears has no tier and is common). The claim equals the id, except a netherite tool, which
     * comes from the smithing table and claims no craft.
     *
     * <p>The count is the number of entries in the files:
     * {@code grep -cE '^  [a-z_]+:\s*$' paper/src/main/resources/content/tools/*.yml} (sum the per-file counts).
     */
    @Test
    void everyShippedToolsKindRarityAndClaimFollowTheRules() {
        ToolRegistry tools = shipped();
        assertEquals(29, tools.all().size(), "entries in content/tools (iron 5, wooden/stone/copper/golden/diamond/netherite 4 each)");
        int uncommon = 0;
        for (ToolDefinition t : tools.all()) {
            String id = t.id();
            assertEquals(id, t.material(), id);
            String last = id.substring(id.lastIndexOf('_') + 1);
            assertEquals(last, t.kind().materialToken(), id + ": the kind is the id's last token");
            String tier = id.contains("_") ? id.substring(0, id.indexOf('_')) : "";
            boolean up = tier.equals("diamond") || tier.equals("netherite");
            assertEquals(up ? io.github.butterflysmp.rpg.core.weapon.Rarity.UNCOMMON
                    : io.github.butterflysmp.rpg.core.weapon.Rarity.COMMON, t.rarity(), id);
            if (up) uncommon++;
            assertEquals(tier.equals("netherite") ? java.util.Optional.empty() : java.util.Optional.of(id), t.craftResult(),
                    id + ": the claim");
        }
        assertEquals(8, uncommon, "the control: the uncommon arm is reached (the four diamond and four netherite tools)");
        // Mutation: author diamond_pickaxe rarity: common -> reddens. Mutation: drop a craft_result -> reddens.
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
        // O1 (2026-12-12): no leading blank above the flavour any more; it read "", "a line", "", "Common Pickaxe" until then.
        assertEquals(List.of("a line", "", "Common Pickaxe"), plainLore(t));
        // Mutation: stop reading flavor in ToolLoader.parse -> reddens.
    }
}
