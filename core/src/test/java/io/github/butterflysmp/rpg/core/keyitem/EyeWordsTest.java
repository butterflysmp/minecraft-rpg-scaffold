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
}
