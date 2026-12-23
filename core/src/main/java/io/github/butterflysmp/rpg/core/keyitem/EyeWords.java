package io.github.butterflysmp.rpg.core.keyitem;

import io.github.butterflysmp.rpg.core.weapon.Rarity;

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
}
