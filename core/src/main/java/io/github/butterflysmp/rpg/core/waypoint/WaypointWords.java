package io.github.butterflysmp.rpg.core.waypoint;

import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Kind;

import java.util.Locale;

/**
 * WHAT PYLONS AND RIFTS SAY (the seat's W3 and W6, 2026-12-03). Five channel lines and three notices are the OLD GAME'S
 * WORDS, as the brief quotes them; every other line here is CC'S wording, a SEAT PLACEHOLDER, and says so. Colours are
 * CC'S CALL: a refusal or a cancel red, progress yellow, an arrival and a placing green, a notice gold.
 */
public final class WaypointWords {

    private WaypointWords() {}

    public enum Tone { RED, GREEN, YELLOW, GOLD, GRAY }

    public record Msg(String text, Tone tone) {}

    // ---- the channel, on the action bar: the old game's words

    public static final Msg CHANNELING = new Msg("Channeling teleport — stand still!", Tone.YELLOW);

    public static Msg countdown(int seconds) {
        return new Msg("Teleporting in " + seconds + "s — stand still", Tone.YELLOW);
    }

    public static final Msg CANCELLED_MOVED = new Msg("Teleport cancelled — you moved.", Tone.RED);
    public static final Msg CANCELLED_DAMAGED = new Msg("Teleport cancelled — you took damage.", Tone.RED);

    public static Msg teleportedTo(String name) {
        return new Msg("Teleported to " + name, Tone.GREEN);
    }

    // ---- the channel's other ends: SEAT PLACEHOLDERS

    public static final Msg CANCELLED_DIED = new Msg("Teleport cancelled — you died.", Tone.RED);
    public static final Msg CANCELLED_GONE = new Msg("Teleport cancelled — it is gone.", Tone.RED);
    public static final Msg CANCELLED_NOT_ALLOWED = new Msg("Teleport cancelled — you can no longer use it.", Tone.RED);

    /** The cancel line for a reason, or null for a quit (nobody to tell). */
    public static Msg cancelled(ChannelBook.Why why) {
        return switch (why) {
            case MOVED -> CANCELLED_MOVED;
            case DAMAGED -> CANCELLED_DAMAGED;
            case DIED -> CANCELLED_DIED;
            case GONE -> CANCELLED_GONE;
            case NOT_ALLOWED -> CANCELLED_NOT_ALLOWED;
            case QUIT -> null;
        };
    }

    /** SEAT PLACEHOLDER: refused at the end, after standing still (the use is not spent). */
    public static Msg refusedAtEnd(WaypointBook.Reserve.Refused why) {
        return switch (why.why()) {
            case "gone" -> new Msg("Teleport failed — it is gone.", Tone.RED);
            case "not-allowed" -> new Msg("Teleport failed — you can no longer use it.", Tone.RED);
            default -> new Msg("Teleport failed — it has no uses left.", Tone.RED);
        };
    }

    /** SEAT PLACEHOLDER: the send itself failed (the use is not spent). */
    public static final Msg SEND_FAILED = new Msg("Teleport failed — try again.", Tone.RED);

    /** SEAT PLACEHOLDER: refused at the start. */
    public static final Msg IN_A_FIGHT = new Msg("You can't teleport from inside a fight.", Tone.RED);

    // ---- his bed (Ben, 2026-12-19): SEAT PLACEHOLDERS, 2026-12-19

    /** SEAT PLACEHOLDER, 2026-12-19: the bed's entry on the screen. */
    public static final String BED_NAME = "Your Bed";

    /** SEAT PLACEHOLDER, 2026-12-19: what the arrival line names, as {@code teleportedTo(BED_ARRIVAL)}. */
    public static final String BED_ARRIVAL = "your Bed";

    /** SEAT PLACEHOLDER, 2026-12-19: at the click, he has no bed (any more). */
    public static final Msg BED_GONE_AT_START = new Msg("Teleport cancelled — your bed is gone.", Tone.RED);

    /** SEAT PLACEHOLDER, 2026-12-19: at the end of the channel, his bed is gone, broken or blocked. */
    public static final Msg BED_GONE_AT_END = new Msg("Teleport failed — your bed is gone.", Tone.RED);

    // ---- names (SEAT PLACEHOLDER: the marker's "<owner>'s Pylon")

    public static String name(Kind kind, String owner) {
        return owner + "'s " + (kind == Kind.RIFT ? "Rift" : "Pylon");
    }

    // ---- placing and removing: SEAT PLACEHOLDERS

    public static final Msg PLACED = new Msg("Pylon placed. It used all your mana.", Tone.GREEN);
    public static final Msg REPLACED = new Msg("Pylon moved here. It used all your mana.", Tone.GREEN);
    public static final Msg NOT_IN_A_FIGHT_WORLD = new Msg("You can't place a Pylon inside a fight.", Tone.RED);
    public static final Msg REMOVED = new Msg("Your Pylon was removed.", Tone.YELLOW);
    public static final Msg NO_PYLON = new Msg("You have no Pylon.", Tone.RED);
    public static final Msg USAGE = new Msg("Usage: /pylon <place|remove>", Tone.YELLOW);

    // ---- notices to those allied with the owner: the old game's words, then SEAT PLACEHOLDERS

    public static Msg deployed(String owner) {
        return new Msg(owner + " deployed a Pylon.", Tone.GOLD);
    }

    public static Msg expiresIn5(String owner) {
        return new Msg(owner + "'s Pylon expires in 5 minutes.", Tone.GOLD);
    }

    public static Msg expiresIn1(String owner) {
        return new Msg(owner + "'s Pylon expires in 1 minute.", Tone.GOLD);
    }

    /** SEAT PLACEHOLDER: the notice when a waypoint closes on its clock. */
    public static Msg expired(Kind kind, String owner) {
        return new Msg(name(kind, owner) + " has closed.", Tone.GOLD);
    }

    /** SEAT PLACEHOLDER: the notice when its last use is spent. */
    public static Msg usedUp(Kind kind, String owner) {
        return new Msg(name(kind, owner) + " has no uses left and has closed.", Tone.GOLD);
    }

    // ---- the screen's lines: SEAT PLACEHOLDERS

    /** "m:ss" of whole seconds left, rounded up, so a waypoint with any ticks left never reads 0:00. */
    public static String timeLeft(long ticks) {
        long s = (Math.max(0, ticks) + 19) / 20;
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    public static String where(WaypointBook.Waypoint w) {
        return w.place().map(WaypointWords::where).orElse("the Dragon Fight (it begins at the first arrival)");
    }

    /** A place as "world x y z", each floored to its block: a pylon's and his bed's alike. */
    public static String where(WaypointBook.Place p) {
        return String.format(Locale.ROOT, "%s %d %d %d", p.world(),
                (long) Math.floor(p.x()), (long) Math.floor(p.y()), (long) Math.floor(p.z()));
    }
}
