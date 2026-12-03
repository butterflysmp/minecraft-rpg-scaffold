package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K5 (the seat's brief, 2026-12-03): THE RUN PUTS HIS CATALOGUE AND HIS XpTotal BACK. The pure fields are tested
 * directly; the snapshot needs a live Player, so its wiring is read from source, as {@code SelfTestVanillaXpRestoreTest}
 * reads the level and bar. Each test names its rule.
 */
class SelfTestCatalogueRestoreTest {

    private static final Path SNAPSHOT = Path.of("src/main/java/io/github/butterflysmp/rpg/paper/selftest/SelfTestSnapshot.java");

    private static String src() throws IOException {
        return Files.readString(SNAPSHOT, StandardCharsets.UTF_8).replace("\r", "");
    }

    // --- the pure fields ------------------------------------------------------------------------------------------

    /** The captured count, or none when his file was not loaded at capture. */
    @Test
    void theField_isTheCount_orNone() {
        assertEquals("3", SelfTestDiscoveries.field(Optional.of(List.of("a", "b", "c"))));
        assertEquals("0", SelfTestDiscoveries.field(Optional.of(List.of())));
        assertEquals("none", SelfTestDiscoveries.field(Optional.empty()));
    }

    /** NOT-RESTORED names why: not written, unreadable, or a read-back that differs; nothing when it reads as captured. */
    @Test
    void notRestored_namesWhy() {
        Optional<List<String>> captured = Optional.of(List.of("a", "b"));
        assertEquals(Optional.empty(), SelfTestDiscoveries.notRestored(captured, true, Optional.of(List.of("a", "b"))));
        assertEquals(Optional.of("not-written"), SelfTestDiscoveries.notRestored(captured, false, Optional.of(List.of())));
        assertEquals(Optional.of("unreadable"), SelfTestDiscoveries.notRestored(captured, true, Optional.empty()));
        assertEquals(Optional.of("read-back=3,captured=2"),
                SelfTestDiscoveries.notRestored(captured, true, Optional.of(List.of("a", "b", "c"))));
        assertEquals(Optional.empty(), SelfTestDiscoveries.notRestored(Optional.empty(), false, Optional.empty()),
                "nothing captured, nothing owed");
    }

    /** The XpTotal field: the captured figure, NOT-RESTORED with the reading when it reads otherwise. */
    @Test
    void theTotalField() {
        assertEquals("vanilla_total=6152", SelfTestDiscoveries.totalField(6152, 6152));
        assertEquals("vanilla_total=6152 NOT-RESTORED=vanilla_total(read=6188)", SelfTestDiscoveries.totalField(6152, 6188));
    }

    // --- the snapshot's wiring ------------------------------------------------------------------------------------

    /** Captured at construction: his XpTotal and his discoveries; and the CAPTURED line names both. */
    @Test
    void theSnapshotCapturesBoth_andTheCapturedLineNamesThem() throws IOException {
        String src = src();
        assertTrue(src.contains("this.vanillaTotal = p.getTotalExperience();"), "captured: XpTotal");
        assertTrue(src.contains("this.discoveries = catalogue.flatMap(c -> c.discoveries().discoveries(p.getUniqueId()))"),
                "captured: his discoveries");
        assertTrue(src.contains("\" discoveries=\" + SelfTestDiscoveries.field(discoveries) + \" vanilla_total=\" + vanillaTotal"),
                "the CAPTURED line names both");
    }

    /**
     * The restore writes XpTotal AFTER the level and bar (so neither moves it), and the discoveries AFTER the inventory
     * (so a slot change the restored contents cause is behind the write); and the RESTORED line names both, read back.
     */
    @Test
    void theRestore_writesBothInOrder_andTheRestoredLineReadsThemBack() throws IOException {
        String src = src();
        String body = src.substring(src.indexOf("String restore(Player p,"));
        int contents = body.indexOf("p.getInventory().setContents(contents);");
        int exp = body.indexOf("p.setExp(vanillaProgress);");
        int total = body.indexOf("p.setTotalExperience(vanillaTotal);");
        int replace = body.indexOf("catalogue.get().discoveries().replace(id, discoveries.get(), ok -> { })");
        assertTrue(contents >= 0 && exp >= 0 && total >= 0 && replace >= 0, "all four present");
        assertTrue(exp < total, "XpTotal is written after the bar");
        assertTrue(contents < replace, "the discoveries are written after the inventory");
        assertTrue(body.contains("SelfTestDiscoveries.totalField(vanillaTotal, p.getTotalExperience())"), "XpTotal read back");
        assertTrue(body.contains("+ \" \" + totalLine"), "the RESTORED line carries vanilla_total");
        assertTrue(body.contains("+ \" discoveries=\" + SelfTestDiscoveries.field(discoveries)"),
                "the RESTORED line carries discoveries");
        assertTrue(body.contains("\" NOT-RESTORED=discoveries(\" + why + \")\""), "and names a read-back that differs");
    }

    /** The right-click verb sends a RIGHT click, and the lint treats it as a click (a held-item changer, a label rule). */
    @Test
    void theRightClickVerb_isARightClick_andTheLintKnowsIt() throws IOException {
        String drivers = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/selftest/SelfTestDrivers.java"),
                StandardCharsets.UTF_8).replace("\r", "");
        assertTrue(drivers.contains("case CLICK_RIGHT -> clickNamed(p, a, ClickType.RIGHT, InventoryAction.PICKUP_HALF);"));
        assertTrue(drivers.contains("private Optional<String> clickNamed(Player p, String a) {\n"
                + "        return clickNamed(p, a, ClickType.LEFT, InventoryAction.PICKUP_ALL);"), "click: stays a left click");
        String lint = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/selftest/ScenarioLint.java"),
                StandardCharsets.UTF_8).replace("\r", "");
        assertTrue(lint.contains("case CLICK, CLICK_RIGHT -> inMenu.forEach("));
        assertTrue(lint.contains("case HOLD, HOLD_ONLY, CLEAR_INVENTORY, DROP, CLICK, CLICK_RIGHT, CLICK_MATERIAL, SHIFT_CLICK -> true;"));
    }
}
