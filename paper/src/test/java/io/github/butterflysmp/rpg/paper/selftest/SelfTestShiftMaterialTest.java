package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SHIFT_CLICK_MATERIAL (GATE-fourth-update, the seat's amendment 1, driver D2, 2026-12-19): its grammar, its load-time
 * refusal, its line whole, and that the driver raises the same event as {@code shift_click} on the bottom half only and
 * skips an item of ours. It runs only inside {@code /rpg selftest}, which {@code SelfTestGuard} refuses off the dev server.
 */
class SelfTestShiftMaterialTest {

    @Test
    void theArgument_oneLowerCaseMaterialKey_andNothingElse() {
        assertEquals(Optional.of("iron_ingot"), SelfTestShiftMaterial.parse(" iron_ingot "));
        assertEquals(Optional.of("diamond"), SelfTestShiftMaterial.parse("diamond"));
        for (String bad : List.of("", "IRON_INGOT", "iron ingot", "minecraft:iron_ingot", "iron_ingot 5", "iron-ingot")) {
            assertEquals(Optional.empty(), SelfTestShiftMaterial.parse(bad), bad);
        }
        assertEquals(Optional.empty(), SelfTestShiftMaterial.parse(null));
    }

    @Test
    void theLoaderRefusesABadArgumentByName() {
        assertEquals(Optional.empty(), SelfTestStaging.refusal(Scenario.Verb.SHIFT_CLICK_MATERIAL, "iron_ingot"));
        assertEquals(Optional.of("shift_click_material takes one vanilla material key (iron_ingot), got 'iron ingot'"),
                SelfTestStaging.refusal(Scenario.Verb.SHIFT_CLICK_MATERIAL, "iron ingot"));
    }

    @Test
    void theLine_whole() {
        assertEquals("DRIVE shift-click-material InventoryClickEvent SHIFT_LEFT MOVE_TO_OTHER_INVENTORY bottom slot=30"
                + " iron_ingot x5", SelfTestShiftMaterial.line(30, "iron_ingot", 5));
    }

    /** The same event as shift_click, on the bottom half only, never on an item carrying a key of ours. */
    @Test
    void theDriverSendsShiftClicksEventFromTheBottomHalf() throws IOException {
        String src = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "selftest",
                "SelfTestDrivers.java"), StandardCharsets.UTF_8).replace("\r", "");
        int from = src.indexOf("    private Optional<String> shiftClickMaterial(Player p, String arg) {");
        assertTrue(from > 0, "the driver is where this test reads it");
        String body = src.substring(from, src.indexOf("\n    }\n", from));
        assertTrue(body.contains("run.log(SelfTestShiftMaterial.line("), "control: the body read is the driver's");
        assertTrue(body.contains("ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY"), "shift_click's event");
        assertTrue(body.contains("for (int raw = top.getSize(); raw < view.countSlots(); raw++)"), "the bottom half only");
        assertTrue(body.contains("k.getNamespace().equals(ours)"), "an item of ours is skipped");
        for (String write : List.of("setItem", "setCurrentItem", "addItem", "setAmount")) {
            assertFalse(body.contains(write), "the driver moves the item itself: " + write);
        }
        assertTrue(src.contains("case SHIFT_CLICK_MATERIAL -> shiftClickMaterial(p, a);"), "the verb reaches this driver");
    }
}
