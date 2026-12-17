package io.github.butterflysmp.rpg.paper.weapon;

import org.bukkit.NamespacedKey;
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
 * W7, FUEL (the seat's brief, 2026-12-12). READ, the pinned server jar: {@code AbstractFurnaceBlockEntity.serverTick} raises
 * {@code FurnaceBurnEvent} before it lights, and a cancelled event returns before the fuel is consumed; one class serves the
 * furnace, the blast furnace and the smoker. So ONE cancellable event covers it, and any item of ours is refused.
 */
class FuelGuardTest {

    private static final String OURS = "butterflyrpg";

    @Test
    void anItemCarryingOneKeyOfOursIsRefused() {
        assertTrue(FuelGuard.refuses(List.of(new NamespacedKey(OURS, "weapon_id")), OURS), "a minted slingshot or bow");
        assertTrue(FuelGuard.refuses(List.of(new NamespacedKey("otherplugin", "x"), new NamespacedKey(OURS, "enchants")), OURS),
                "one of ours among others is enough");
    }

    @Test
    void aPlainItemBurns() {
        assertFalse(FuelGuard.refuses(List.of(), OURS), "a vanilla stick or bow carries no key");
        assertFalse(FuelGuard.refuses(List.of(new NamespacedKey("otherplugin", "weapon_id")), OURS), "another plugin's key");
    }

    /** The wiring: the listener cancels the event the guard refuses, and nothing else. */
    @Test
    void theListenerCancelsWhatTheGuardRefuses() throws IOException {
        String src = String.join(" ", Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg",
                "paper", "listener", "RpgListeners.java"), StandardCharsets.UTF_8)).replaceAll("\\s+", " ");
        String head = "@EventHandler(ignoreCancelled = true) public void onFurnaceBurn(org.bukkit.event.inventory.FurnaceBurnEvent event) {";
        int at = src.indexOf(head);
        assertTrue(at >= 0, "the handler is there, as an EventHandler of the one registered listener");
        assertEquals(at, src.lastIndexOf(head), "once");
        String body = src.substring(at, src.indexOf("} }", at) + 3);
        assertTrue(body.contains("if (io.github.butterflysmp.rpg.paper.weapon.FuelGuard.refuses(event.getFuel(), adapters.keys())) "
                + "{ event.setCancelled(true); }"), body);
    }
}
