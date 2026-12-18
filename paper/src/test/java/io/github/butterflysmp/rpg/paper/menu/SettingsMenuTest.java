package io.github.butterflysmp.rpg.paper.menu;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the settings screen's header and two selectors SHOW (Ben, 2026-12-17), read from the plain values
 * {@code SettingsMenu} builds them from.
 *
 * <p><b>WHAT THIS PROVES, AND WHAT IT DOES NOT.</b> A {@code Menu} cannot be built without a running server
 * ({@code Bukkit.createInventory}), and an {@code ItemStack} cannot either. A {@link Material} and a {@link Component}
 * can, which is the seam {@code AnvilFaceTest} uses. So this reads each icon's material, name and lore lines with
 * their colours; and it reads {@code render()}'s SOURCE to show each live cell is painted, in the way
 * {@code MenuNavigationSignatureTest} does. That the client draws them is a boot's.
 */
class SettingsMenuTest {

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    private static void assertLine(Component line, String text, NamedTextColor color, String what) {
        assertEquals(text, plain(line), what + ": text");
        assertEquals(color, line.color(), what + ": colour");
        assertEquals(TextDecoration.State.FALSE, line.decoration(TextDecoration.ITALIC), what + ": not italic");
    }

    @Test
    void theHeaderIsALimeSettingsTorch() {
        assertEquals(Material.REDSTONE_TORCH, SettingsMenu.HEADER_ICON);
        assertLine(SettingsMenu.headerName(), "Settings", NamedTextColor.GREEN, "header name");
        List<Component> lore = SettingsMenu.headerLore();
        assertEquals(1, lore.size(), "one lore line");
        assertLine(lore.get(0), "Manage your settings here.", NamedTextColor.GRAY, "header lore");
    }

    @Test
    void theNexusSelectorIsANetherStarWithBensTwoLines() {
        assertEquals(Material.NETHER_STAR, SettingsMenu.NEXUS_SELECTOR_ICON);
        assertLine(SettingsMenu.nexusSelectorName(), "Nexus Menu Slot Selector", NamedTextColor.GREEN, "name");
        List<Component> lore = SettingsMenu.nexusSelectorLore("Hotbar 9");
        assertEquals(2, lore.size(), "two lore lines; the old \"Click to choose a different cell.\" is gone");
        assertLine(lore.get(0), "Click to move your Nexus Menu", NamedTextColor.GRAY, "line 1 (his Light Gray)");
        assertLine(lore.get(1), "Currently: Hotbar 9", NamedTextColor.DARK_GRAY, "line 2 (his Dark grey)");
    }

    @Test
    void theStoneSelectorIsAnEchoShardWithTheSameShape() {
        assertEquals(Material.ECHO_SHARD, SettingsMenu.STONE_SELECTOR_ICON);
        assertLine(SettingsMenu.stoneSelectorName(), "Ability Stone Slot Selector", NamedTextColor.GREEN, "name");
        List<Component> lore = SettingsMenu.stoneSelectorLore("Hotbar 8");
        assertEquals(2, lore.size(), "two lore lines; the old \"Click to choose a different hotbar cell.\" is gone");
        assertLine(lore.get(0), "Click to move your Ability Stone", NamedTextColor.GRAY, "line 1");
        assertLine(lore.get(1), "Currently: Hotbar 8", NamedTextColor.DARK_GRAY, "line 2");
    }

    @Test
    void whereIsTheCellNameOrNotKnownYet() {
        assertEquals("not known yet",
                SettingsMenu.whereOf(io.github.butterflysmp.rpg.paper.nexus.NexusLock.NO_LOCKED_SLOT));
        assertEquals("Hotbar 9", SettingsMenu.whereOf(8));
        assertEquals("Row 1, slot 1", SettingsMenu.whereOf(9));
    }

    /**
     * EVERY LIVE CELL IS PAINTED BY render(): the header, the three settings, Back and Close. A statement line, never a
     * comment: only a line that STARTS with the call counts, and a comment line starts with {@code //} or {@code *}.
     */
    @Test
    void renderPaintsTheHeaderAndEveryLiveCell() throws IOException {
        String source = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "menu", "SettingsMenu.java"), StandardCharsets.UTF_8);
        for (String constant : List.of("HEADER_SLOT", "SLOT_SETTING_SLOT", "STONE_SLOT_SETTING_SLOT",
                "STONE_TOGGLE_SETTING_SLOT", "BACK_SLOT", "CLOSE_SLOT")) {
            String call = "getInventory().setItem(SettingsMenuLayout." + constant + ",";
            boolean painted = source.lines().map(String::strip).anyMatch(l -> l.startsWith(call));
            assertTrue(painted, "render() paints SettingsMenuLayout." + constant);
        }
    }
}
