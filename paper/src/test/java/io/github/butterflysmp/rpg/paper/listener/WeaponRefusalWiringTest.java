package io.github.butterflysmp.rpg.paper.listener;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WEAPON RIGHT-CLICK HANDLER SENDS ONLY WHAT core's {@code WeaponRefusalWords} RETURNS, read from the source (the
 * seat's brief of 2026-12-11, Q1 to Q3; Ben: "the cooldown message for mage weapons is very annoying and it doesn't need a
 * chat message"). The words are pinned by core's WeaponRefusalWordsTest; the wiring needs a live player, so it is read
 * here, in SoulBondWiringTest's style.
 */
class WeaponRefusalWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The file's code: comment lines dropped, and every run of whitespace made one space. */
    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(PAPER.resolve(file), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    private static int count(String haystack, String needle) {
        return haystack.split(Pattern.quote(needle), -1).length - 1;
    }

    private static final String SILENCE = "if (firesABasicAttack(event.getPlayer())) return;";
    /**
     * RESTATED 2026-12-12 (the cooldown-lines brief, L5; Ben: "Yes"), old -> new: the words went to CHAT,
     * {@code event.getPlayer().sendMessage(Component.text(words, NamedTextColor.GRAY))}; they go to the ACTION BAR through
     * {@code WeaponCooldownNotice.notEnough} (the door's notice entry, the same words and colour, held 30, throttled 10).
     */
    private static final String SEND = "io.github.butterflysmp.rpg.core.ability.WeaponRefusalWords.of(result).ifPresent(words ->"
            + " io.github.butterflysmp.rpg.paper.weapon.WeaponCooldownNotice.notEnough(event.getPlayer(), words,"
            + " cooldowns, adapters.notices()));";

    /** Q1, Q2 and L5: after the basic-attack silence, the handler's one notice is the function's words, and nothing else. */
    @Test
    void theHandlerSendsOnlyWhatTheFunctionReturns() throws IOException {
        String code = flat(Path.of("listener", "RpgListeners.java"));
        assertEquals(1, count(code, SILENCE), "the basic-attack silence, once");
        assertEquals(1, count(code, SEND), "the send, once");
        int silence = code.indexOf(SILENCE);
        int send = code.indexOf(SEND);
        assertTrue(send > silence, "the send is after the silence: " + silence + " " + send);
        String tail = code.substring(silence, code.indexOf("});", send) + 3);   // to the end of the handler's lambda
        // RESTATED 2026-12-12: was "one sendMessage( after the silence"; now none (L5: no longer sent to chat).
        assertEquals(0, count(tail, "sendMessage("), "no chat line after the silence: " + tail);
        assertEquals(1, count(tail, "WeaponCooldownNotice.notEnough("), "one action-bar notice, and it is the function's");
        assertEquals(0, count(tail, "sendActionBar("), "no direct action-bar send: the door's");
        assertEquals(0, count(tail, "playSound("), "no sound");
    }

    /** Q1: no weapon listener builds the cooldown line any more. The control: /rpg cast's reply (Q3) still does. */
    @Test
    void noListenerSaysOnCooldown_andRpgCastStillAnswersAnOp() throws IOException {
        assertEquals(0, count(flat(Path.of("listener", "RpgListeners.java")), "On cooldown for"));
        assertEquals(0, count(flat(Path.of("listener", "WeaponLeftClickListener.java")), "On cooldown for"));
        assertEquals(1, count(flat(Path.of("command", "RpgCommand.java")), "\"On cooldown for %.1fs\""),
                "CONTROL: the needle still finds the line where it stays");
    }

    /** Q2: the mana line moved into the function word for word, and the handler builds no copy of its own. */
    @Test
    void theNotEnoughLineHasOneHome() throws IOException {
        assertEquals(0, count(flat(Path.of("listener", "RpgListeners.java")), "Not enough %s"));
    }
}
