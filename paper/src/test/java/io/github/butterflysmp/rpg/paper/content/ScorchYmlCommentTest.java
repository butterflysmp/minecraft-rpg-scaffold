package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.combat.Scorch;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SCORCH.YML'S COMMENT STATES WHAT THE CODE DOES (the seat's A2, 2026-11-27, after its comment had told the seat the cap
 * was "the damage of whatever applied the stacks" while the code halves it). Each number the comment names is rebuilt
 * here FROM THE CONSTANT, so a retuned constant with a stale comment is a red row, and the old false sentence cannot
 * come back. What a string cannot pin (the refresh keeping the phase) is DotStatusTest's.
 *
 * <p>RESTATED 2026-12-20 (the burn pool, Update 6). The row {@code everyRateTheCommentNamesIsTheConstants} pinned the
 * old rule's constants (rate, cap fraction, stacks, Smolder's cap of 80), all deleted; it is replaced by
 * {@code theCommentStatesThePoolRule}. The pool's numbers are DATA in this file's keys now, pinned by
 * {@code StatusLoaderTest}.
 */
class ScorchYmlCommentTest {

    private static String comment() throws IOException {
        StringBuilder out = new StringBuilder();
        for (String line : Files.readString(Path.of("src/main/resources/content/statuses/scorch.yml"),
                StandardCharsets.UTF_8).split("\\R")) {
            if (line.startsWith("#")) out.append(line.substring(1).strip()).append(' ');
        }
        return out.toString().replaceAll("\\s+", " ");
    }

    @Test
    void theCommentStatesThePoolRule() throws IOException {
        String c = comment();
        assertTrue(c.contains("every " + Scorch.PERIOD_TICKS + " ticks (Scorch.PERIOD_TICKS)"), "period, from the constant");
        assertTrue(c.contains("pool / seconds remaining"), "the tick");
        assertTrue(c.contains("the last tick pays all that is left"), "the last tick");
        assertTrue(c.contains("AFTER Defense, crits included, not clamped"), "what the share is of");
        assertTrue(c.contains("(30% becomes 33/36/39%)"), "Mana Burn on the input");
        assertTrue(c.contains("the ticks do not go through Defense again"), "armour");
        assertTrue(c.contains("Mana Burn raises that minimum, not the pool"), "the blast floor");
    }

    /** The sentences A2 retired, and (2026-12-20) the old rule's worked figure. */
    @Test
    void theRetiredSentencesAreGone() throws IOException {
        String c = comment();
        assertTrue(!c.contains("the damage of whatever applied the stacks"), "the cap is HALF the hit");
        assertTrue(!c.contains("The ability that applies it still decides for how long"), "the element's window is 120");
        assertTrue(!c.contains("Smolder's 160 caps its burn at 80"), "the cap is gone");
    }

    /** Water puts out Scorch (Y1 to Y3, E1), stated in the file a content author reads, naming its classes. */
    @Test
    void theWaterLineNamesTheServersTwoReadingsAndTheAccount() throws IOException {
        String c = comment();
        assertTrue(c.contains("(the server's own isInWater and isInRain)"), "the two readings");
        assertTrue(c.contains("a splash water bottle ends it at once"), "the splash");
        assertTrue(c.contains("A wet body does not"), "E1");
        assertTrue(c.contains("Douse and ScorchStatus are the account"), "the account");
    }
}
