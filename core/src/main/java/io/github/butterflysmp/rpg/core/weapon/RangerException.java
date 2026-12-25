package io.github.butterflysmp.rpg.core.weapon;

import java.util.Locale;

/**
 * A DECLARED EXCEPTION TO THE CROSSBOW STANDARD (the seat's T1 and F9, 2026-12-05). Authored as
 * {@code ranger_exception:} on the weapon, never a special case in code by id.
 *
 * <ul>
 *   <li>{@link #SOUL_FED}: no store at all; each shot costs a soul (the Revenant Repeater; Ben, 2026-12-05, "2. Yes", read
 *       by the seat as <i>stays soul-fed</i>, OPEN FOR BEN to reverse).</li>
 * </ul>
 *
 * <p>{@code other_ammo}, the Breacher's cobblestone, was a second one until 2026-12-23 (Ben: "Breacher reloads for free, no
 * cobblestone."). A file that declares it is refused as naming an unknown exception.
 *
 * <p>Declared both ways: a weapon whose shape needs one must declare it, and a weapon that declares one must have the
 * shape. So the exception is visible in the file that has it, and cannot be left behind when the shape changes.
 */
public enum RangerException {
    SOUL_FED;

    /** The content token, {@code soul_fed}, or null for anything else. */
    public static RangerException fromName(String raw) {
        if (raw == null) return null;
        for (RangerException exception : values()) {
            if (exception.name().toLowerCase(Locale.ROOT).equals(raw.trim().toLowerCase(Locale.ROOT))) return exception;
        }
        return null;
    }

    /** The content token, for messages. */
    public String token() {
        return name().toLowerCase(Locale.ROOT);
    }
}
