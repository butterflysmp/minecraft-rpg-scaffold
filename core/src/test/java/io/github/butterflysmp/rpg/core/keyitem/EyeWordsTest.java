package io.github.butterflysmp.rpg.core.keyitem;

import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** E2 (the seat's Eye brief, 2026-12-21): the tooltip's words, SEAT PLACEHOLDERS, pinned word for word. */
class EyeWordsTest {

    @Test
    void theUseLineIsBuiltFromBensSentence() {
        assertEquals("Right click to open a Rift to the Dragon Fight.", EyeWords.USE_LINE);
    }

    @Test
    void theFooterIsTheRarityThenKeyItem() {
        assertEquals("Key Item", EyeWords.FOOTER_NOUN);
        assertEquals("Rare Key Item", EyeWords.footer(Rarity.RARE));
        assertEquals("Common Key Item", EyeWords.footer(Rarity.COMMON));
        assertEquals("Legendary Key Item", EyeWords.footer(Rarity.LEGENDARY));
    }

    /** R10: the screens' words, the brief's, word for word. */
    @Test
    void theScreensAreBuiltFromBensSentence() {
        assertEquals("Eye of Enderman", EyeWords.TITLE);
        assertEquals(java.util.List.of("The Dragon Fight is meant for multiple players.",
                "There is a limited time to enter."), EyeWords.NOTICE);
        assertEquals("Confirm", EyeWords.CONFIRM);
        assertEquals("Cancel", EyeWords.CANCEL);
        assertEquals("Accept", EyeWords.ACCEPT);
        assertEquals("Opt out", EyeWords.OPT_OUT);
        assertEquals("Time left: 30 s", EyeWords.timeLeft(30));
        assertEquals("Time left: 1 s", EyeWords.timeLeft(1));
        assertEquals("Waiting for your party", EyeWords.WAITING);
        assertEquals("Ben: Accepted", EyeWords.answer("Ben", EyeWords.Answer.ACCEPTED));
        assertEquals("Ben: Opted out", EyeWords.answer("Ben", EyeWords.Answer.OPTED_OUT));
        assertEquals("Ben: Not chosen yet", EyeWords.answer("Ben", EyeWords.Answer.NONE));
    }

    /** R10: the four chat lines, all there are, each with its colour. */
    @Test
    void theChatLinesAreFourAndPlain() {
        assertEquals(new io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Msg("No Dragon Fight is loaded.",
                io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Tone.RED), EyeWords.NOT_LOADED);
        assertEquals(new io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Msg(
                "A Rift is already open, or a Dragon Fight is running.",
                io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Tone.RED), EyeWords.BUSY);
        assertEquals(new io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Msg("You are already in a fight.",
                io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Tone.RED), EyeWords.IN_A_FIGHT);
        assertEquals(new io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Msg(
                "The Rift to the Dragon Fight was not opened.",   // SEAT PLACEHOLDER 2026-12-21 (amendment 2, P2-1 i)
                io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Tone.RED), EyeWords.RIFT_NOT_OPENED);
    }
}
