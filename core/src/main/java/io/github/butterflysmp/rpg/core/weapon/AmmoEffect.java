package io.github.butterflysmp.rpg.core.weapon;

import java.util.Locale;

/**
 * A NAMED EFFECT AN AMMUNITION FILE MAY AUTHOR (S6, the seat's brief, 2026-12-06: "each a named effect a yml can author,
 * none special-cased by id"). Authored as {@code effect:} in {@code content/ammo/*.yml}.
 *
 * <ul>
 *   <li>{@link #HATCH_CHICKEN}: Ben's egg, "Has a chance to spawn a baby chicken"; vanilla's own chance (READ in the
 *       effect's implementation).</li>
 *   <li>{@link #DYE_SHEEP}: Ben's dyes, "Can Dye Sheep"; the colour is the shot item's own.</li>
 * </ul>
 */
public enum AmmoEffect {
    HATCH_CHICKEN,
    DYE_SHEEP;

    /** The content token, or null for anything else. */
    public static AmmoEffect fromName(String raw) {
        if (raw == null) return null;
        for (AmmoEffect e : values()) if (e.token().equals(raw.trim().toLowerCase(Locale.ROOT))) return e;
        return null;
    }

    public String token() {
        return name().toLowerCase(Locale.ROOT);
    }
}
