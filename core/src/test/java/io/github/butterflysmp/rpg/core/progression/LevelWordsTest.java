package io.github.butterflysmp.rpg.core.progression;

import io.github.butterflysmp.rpg.core.progression.LevelWords.Part;
import io.github.butterflysmp.rpg.core.progression.LevelWords.Tone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The old server's two lines (the seat's brief, section 5; Ben, 2026-12-19), word for word and colour for colour, and
 * which gains announce a level-up. Every expected value is written out whole, so a dropped character or a moved colour
 * goes red here.
 */
class LevelWordsTest {

    @Test
    void theChatTagWordForWordAndColourForColour() {
        assertEquals(new Part("<", Tone.WHITE, false), LevelWords.CHAT_OPEN);
        assertEquals(Tone.WHITE, LevelWords.CHAT_NAME_TONE);
        assertEquals(List.of(
                new Part(" ", Tone.WHITE, false),
                new Part("[", Tone.GRAY, false),
                new Part("Lv 7", Tone.AQUA, false),
                new Part("]", Tone.GRAY, false),
                new Part("> ", Tone.WHITE, false)), LevelWords.chatLevelTag(7));
        assertEquals(" [Lv 1]> ", LevelWords.plain(LevelWords.chatLevelTag(1)));
        assertEquals(" [Lv 50]> ", LevelWords.plain(LevelWords.chatLevelTag(50)));
    }

    @Test
    void theLevelUpLineWordForWordAndColourForColour() {
        assertEquals(List.of(
                new Part("\u2726 ", Tone.GOLD, false),
                new Part("Ben_91", Tone.YELLOW, false),
                new Part(" reached ", Tone.GRAY, false),
                new Part("Level 12", Tone.AQUA, true),
                new Part("!", Tone.GRAY, false)), LevelWords.levelUp("Ben_91", 12));
        assertEquals("\u2726 Ben_91 reached Level 12!", LevelWords.plain(LevelWords.levelUp("Ben_91", 12)));
        assertEquals(0x2726, LevelWords.STAR.codePointAt(0));
        assertEquals(1, LevelWords.STAR.length());
    }

    @Test
    void aGainThatCrossesNoLevelAnnouncesNothing() {
        assertEquals(OptionalInt.empty(), LevelWords.announcedLevel(0, 999));
        assertEquals(OptionalInt.empty(), LevelWords.announcedLevel(1000, 1500));
    }

    @Test
    void aGainThatCrossesOneLevelAnnouncesIt() {
        assertEquals(OptionalInt.of(2), LevelWords.announcedLevel(999, 1000));
    }

    @Test
    void aGainThatCrossesSeveralAnnouncesOnceWithTheFINALLevel() {
        // Level 2 at 1000, 3 at 2090, 4 at 3280: from 0 to 3280 is three levels in one gain.
        assertEquals(3280L, PlayerLevel.totalForLevel(4));
        assertEquals(OptionalInt.of(4), LevelWords.announcedLevel(0, 3280));
    }

    @Test
    void atTheActiveCapNothingIsAnnounced_andReachingItIs() {
        long cap = PlayerLevel.totalForLevel(PlayerLevel.ACTIVE_CAP);
        assertEquals(OptionalInt.of(50), LevelWords.announcedLevel(cap - 1, cap), "reaching 50 is announced");
        assertEquals(OptionalInt.of(50), LevelWords.announcedLevel(PlayerLevel.totalForLevel(48), PlayerLevel.totalForLevel(53)),
                "a gain from 48 past the cap announces 50, the number his sidebar shows");
        assertEquals(OptionalInt.empty(), LevelWords.announcedLevel(cap, PlayerLevel.totalForLevel(51)),
                "curve level 51 is still effective level 50: nothing");
        assertEquals(OptionalInt.empty(), LevelWords.announcedLevel(cap, PlayerLevel.totalForLevel(99)));
    }

    @Test
    void theTraceLine() {
        assertEquals("LEVELUP player=Ben_91 from=3 to=5 tick=1234", LevelWords.traceLine("Ben_91", 3, 5, 1234));
    }
}
