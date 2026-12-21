package io.github.butterflysmp.rpg.paper.menu;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WORDS THE EQUIPMENT SCREEN SAYS, AND THAT NO CLASS IS READ (Artifacts, 2026-12-20, H2, H5, H7). BEN: "Every class has
 * one artifact slot and 3 Accessory slots. classes no longer discriminate what accessories you can use in any way". Every
 * new line is SEAT PLACEHOLDER 2026-12-20, OPEN FOR BEN.
 *
 * <p>A scan of the source, comments stripped, because a menu cannot be built without a server (there is no MockBukkit).
 * Each line is asserted WHOLE as a quoted literal, and each deleted line is asserted absent as a literal.
 */
class ArtifactSlotWordsTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static String code(String... path) throws IOException {
        List<String> lines = Files.readAllLines(PAPER.resolve(Path.of("", path)), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.replaceAll("\\s//\\s.*$", ""))   // a trailing comment
                .toList();
        return String.join("\n", lines);
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) n++;
        return n;
    }

    @Test
    void theNewWords_eachOnce() throws IOException {
        String menu = code("menu", "EquipmentMenu.java");
        for (String line : List.of("\"Artifact slot\"", "\"Accessory slot\"", "\"This slot takes an Artifact.\"",
                "\"These slots take accessories; an Artifact goes in the top one.\"",
                "\"Only accessories and Artifacts go in these slots.\"")) {
            assertEquals(1, count(menu, line), line);
        }
    }

    @Test
    void theDeletedWords_andTheDeletedClassRead_areGone() throws IOException {
        String menu = code("menu", "EquipmentMenu.java");
        for (String gone : List.of("\"The class slot is locked: choose a class first.\"", "\"This slot takes a class accessory.\"",
                "\"These slots take universal accessories; a class accessory goes in the top one.\"", "\"That accessory is for \"",
                "\"Class accessory slot\"", "\"Universal accessory slot\"", "\"Choose a class to unlock\"",
                "\"Inactive — requires class: \"", "\"Only accessories go in these slots.\"", "archetypeId", "ProfileService")) {
            assertFalse(menu.contains(gone), gone);
        }
        assertEquals(1, count(menu, "AccessorySlots.canEquip(index, def)"), "the verdict, asked with no class");
        // CONTROL: the scan reads code, so a line that IS there is found.
        assertTrue(menu.contains("\"Your accessories accept no changes right now; nothing moved.\""));
    }

    /** H7: the reconcile reads no class for accessories, so a class change does nothing to a worn Artifact. */
    @Test
    void theReconcileAndTheSheetsReadNoClassForAccessories() throws IOException {
        String health = code("health", "PlayerHealthSystem.java");
        assertEquals(1, count(health, "return accessories.contributions(id);"));
        assertFalse(health.contains("accessories.contributions(id, "), "no class argument");
        assertEquals(1, count(code("command", "RpgCommand.java"),
                "AccessorySheet.lines(player.getUniqueId(), adapters.accessories()).forEach(player::sendMessage);"));
        assertEquals(1, count(code("menu", "NexusMenu.java"),
                "AccessorySheet.lines(viewer.getUniqueId(), adapters.accessories()),"));
        assertFalse(code("hud", "AccessorySheet.java").contains("inactive"), "no line is inactive now");
    }
}
