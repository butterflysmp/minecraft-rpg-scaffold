package io.github.butterflysmp.rpg.core.keyitem;

import io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Msg;
import io.github.butterflysmp.rpg.core.waypoint.WaypointWords.Tone;
import io.github.butterflysmp.rpg.core.weapon.Rarity;

import java.util.List;
import java.util.Locale;

/**
 * EVERY WORD A PLAYER READS ABOUT THE EYE OF ENDERMAN (the seat's Eye brief, E2 and R10, 2026-12-21). The item's name,
 * "Eye of Enderman", is Ben's and lives in its content file. Everything here is a SEAT PLACEHOLDER 2026-12-21, OPEN FOR
 * BEN, built only from his own sentences.
 */
public final class EyeWords {

    private EyeWords() {}

    /**
     * SEAT PLACEHOLDER 2026-12-21: the tooltip's one line of use, from Ben's "Right click it in your hand opens a custom
     * UI" and "it opens the rift and allows players in that players party to enter the dragon fight".
     */
    public static final String USE_LINE = "Right click to open a Rift to the Dragon Fight.";

    /**
     * SEAT PLACEHOLDER 2026-12-21: the footer's noun, after the rarity ("Rare Key Item"). Ben ruled "Rare Artifact" and
     * "Uncommon Accessory" for accessories, and nothing for a key item.
     */
    public static final String FOOTER_NOUN = "Key Item";

    /** The footer's whole line: the rarity, title case, then {@link #FOOTER_NOUN}. */
    public static String footer(Rarity rarity) {
        String r = rarity.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(r.charAt(0)) + r.substring(1) + " " + FOOTER_NOUN;
    }

    // ---- R10: THE SCREENS (SEAT PLACEHOLDER 2026-12-21, the brief's words, built only from Ben's sentence)

    /** Every screen's title. */
    public static final String TITLE = "Eye of Enderman";

    /** The notice, on every screen: from Ben's "an activity meant for multiple players and there is a limited window". */
    public static final List<String> NOTICE = List.of("The Dragon Fight is meant for multiple players.",
            "There is a limited time to enter.");

    /** The holder's two buttons. */
    public static final String CONFIRM = "Confirm";
    public static final String CANCEL = "Cancel";

    /** A member's two buttons. */
    public static final String ACCEPT = "Accept";
    public static final String OPT_OUT = "Opt out";

    /** SEAT PLACEHOLDER 2026-12-21: the countdown clock's name (its amount is the seconds left). */
    public static String timeLeft(int seconds) {
        return "Time left: " + seconds + " s";
    }

    /** SEAT PLACEHOLDER 2026-12-21: the holder's waiting screen, the name of its list of who has answered. */
    public static final String WAITING = "Waiting for your party";

    /** What a member has answered, on the holder's waiting screen. */
    public enum Answer { ACCEPTED, OPTED_OUT, NONE }

    /** SEAT PLACEHOLDER 2026-12-21: one line of the waiting screen's list. */
    public static String answer(String name, Answer a) {
        return name + ": " + switch (a) {
            case ACCEPTED -> "Accepted";
            case OPTED_OUT -> "Opted out";
            case NONE -> "Not chosen yet";
        };
    }

    // ---- R10: THE CHAT LINES, all there are (SEAT PLACEHOLDER 2026-12-21). A refusal of the door is the door's own line.

    /** R2: no Dragon Fight is loaded. */
    public static final Msg NOT_LOADED = new Msg("No Dragon Fight is loaded.", Tone.RED);

    /** R2: a Rift is open, a check runs, or an arena fight is running or being prepared. */
    public static final Msg BUSY = new Msg("A Rift is already open, or a Dragon Fight is running.", Tone.RED);

    /** R2: he is already taking part in a fight. */
    public static final Msg IN_A_FIGHT = new Msg("You are already in a fight.", Tone.RED);

    /**
     * R4: the check ended with nobody pulled (the holder was lost: quit, dead or no Eye, during the check, at its end, or
     * before the pull's first door call); told to the holder and the asked. SEAT PLACEHOLDER 2026-12-21 (amendment 2,
     * P2-1 i).
     */
    public static final Msg RIFT_NOT_OPENED = new Msg("The Rift to the Dragon Fight was not opened.", Tone.RED);
}
