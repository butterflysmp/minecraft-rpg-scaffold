package io.github.butterflysmp.rpg.core.waypoint;

import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Kind;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Place;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Waypoint;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The old game's words, verbatim as the brief quotes them, and the screen's two derived lines. */
class WaypointWordsTest {

    @Test
    void theOldGamesWordsVerbatim() {
        assertEquals("Channeling teleport — stand still!", WaypointWords.CHANNELING.text());
        assertEquals("Teleporting in 14s — stand still", WaypointWords.countdown(14).text());
        assertEquals("Teleport cancelled — you moved.", WaypointWords.CANCELLED_MOVED.text());
        assertEquals("Teleport cancelled — you took damage.", WaypointWords.CANCELLED_DAMAGED.text());
        assertEquals("Teleported to Ben's Pylon", WaypointWords.teleportedTo("Ben's Pylon").text());
        assertEquals("Ben deployed a Pylon.", WaypointWords.deployed("Ben").text());
        assertEquals("Ben's Pylon expires in 5 minutes.", WaypointWords.expiresIn5("Ben").text());
        assertEquals("Ben's Pylon expires in 1 minute.", WaypointWords.expiresIn1("Ben").text());
    }

    @Test
    void everyCancelHasItsLineButAQuit() {
        for (ChannelBook.Why why : ChannelBook.Why.values()) {
            if (why == ChannelBook.Why.QUIT) assertNull(WaypointWords.cancelled(why));
            else assertEquals(WaypointWords.Tone.RED, WaypointWords.cancelled(why).tone(), why.name());
        }
        assertEquals(WaypointWords.CANCELLED_MOVED, WaypointWords.cancelled(ChannelBook.Why.MOVED));
        assertEquals(WaypointWords.CANCELLED_DAMAGED, WaypointWords.cancelled(ChannelBook.Why.DAMAGED));
    }

    @Test
    void timeLeftRoundsUpToTheSecond() {
        assertEquals("20:00", WaypointWords.timeLeft(24000));
        assertEquals("0:02", WaypointWords.timeLeft(40));
        assertEquals("0:01", WaypointWords.timeLeft(1));
        assertEquals("0:00", WaypointWords.timeLeft(0));
        assertEquals("5:00", WaypointWords.timeLeft(5999), "299.95 s rounds up");
        assertEquals("4:59", WaypointWords.timeLeft(5980));
    }

    @Test
    void whereIsTheBlockOrTheFightNotYetBegun() {
        UUID a = new UUID(0, 1);
        Waypoint p = new Waypoint(1, Kind.PYLON, a, Optional.of(new Place("world", 10.7, 64.0, -3.5)), 0, 24000, 6, 0,
                false, Optional.empty());
        assertEquals("world 10 64 -4", WaypointWords.where(p));
        Waypoint r = new Waypoint(2, Kind.RIFT, a, Optional.empty(), 0, 24000, 6, 0, true, Optional.empty());
        assertEquals("the Dragon Fight (it begins at the first arrival)", WaypointWords.where(r));
        assertEquals("Ben's Rift", WaypointWords.name(Kind.RIFT, "Ben"));
    }
}
