package io.github.butterflysmp.rpg.paper.summon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RULING D, read from the source (a death event needs a server; the decision is {@code SummonDropsTest}, in core): ONE
 * listener, kind-blind, keyed on the summon MARKER, at HIGHEST, clearing the event's own list and zeroing its XP, with one
 * line; and the READ it rests on, that {@code /kill} on a summon is cancelled before any death (so it drops nothing today).
 */
class SummonDropsWiringTest {

    private static String listeners() throws IOException {
        return String.join(" ", Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg",
                "paper", "listener", "RpgListeners.java"))).replaceAll("\\s+", " ");
    }

    @Test
    void oneListener_keyedOnTheMarker_clearsTheEventsOwnList_andItsXp() throws IOException {
        String l = listeners();
        assertTrue(l.contains("@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true) public void"
                + " onSummonDeathDrops(EntityDeathEvent event) {"), "after any other listener has added a drop");
        assertTrue(l.contains("String owner = event.getEntity().getPersistentDataContainer().get(adapters.keys().summonOwner,"
                + " PersistentDataType.STRING);"), "keyed on the marker, not the store");
        assertTrue(l.contains("io.github.butterflysmp.rpg.core.summon.SummonDrops.clear(owner != null, event.getDrops(),"
                + " event.getDroppedExp())"), "the event's own list");
        assertEquals(1, l.split("SummonDrops\\.clear\\(", -1).length - 1, "one listener");
        int at = l.indexOf("public void onSummonDeathDrops");
        String body = l.substring(at, l.indexOf("@EventHandler", at));
        assertTrue(!body.contains("Sentry") && !body.contains("Vanguard") && !body.contains("kind()"), "kind-blind");
        assertTrue(body.contains("event.setDroppedExp(0);"), "no XP, in THIS listener (two other death listeners write the same line)");
        assertTrue(body.contains("io.github.butterflysmp.rpg.core.summon.SummonTrace.dropsCleared(owner,"), "one line");
        assertEquals(3, l.split("event\\.setDroppedExp\\(0\\);", -1).length - 1, "control: the needle exists in two other listeners too");
    }

    /** The READ: a KILL on a summon is cancelled and the body removed, so no death event and no loot table follow. */
    @Test
    void aKillOnASummon_isCancelledBeforeAnyDeath() throws IOException {
        String l = listeners();
        assertTrue(l.contains("case REMOVE_KILLED -> { event.setCancelled(true);"
                + " io.github.butterflysmp.rpg.paper.summon.SummonRemovals.remove(adapters, body.getUniqueId(),"
                + " io.github.butterflysmp.rpg.core.summon.SummonRemoval.KILLED); }"));
    }
}
