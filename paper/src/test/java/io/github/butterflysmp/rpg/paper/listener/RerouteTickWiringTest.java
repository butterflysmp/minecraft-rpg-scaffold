package io.github.butterflysmp.rpg.paper.listener;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * LAVA'S BURN SOUND FOLLOWS THE HIT THAT LANDS (Ben's bug, 2026-12-19: "Bug, when a player is in lava, the lava sound
 * plays every tick"), the paper wiring, by reading the source: the handler needs a live server, so the decision is
 * executed in core ({@code RerouteTickTest}) and this pins that {@code onEnvironmentalDamage} asks it right after the
 * window's claim, cancels on its answer and returns, and keeps the token on every exit where damage lands.
 */
class RerouteTickWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** Code lines only: a comment line names these needles too, and must not satisfy them. */
    private static List<String> code() throws IOException {
        return Files.readAllLines(MAIN.resolve(Path.of("listener", "RpgListeners.java")), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList();
    }

    private static int at(List<String> c, String needle) {
        for (int i = 0; i < c.size(); i++) if (c.get(i).contains(needle)) return i;
        return -1;
    }

    /**
     * A method's own body, bounded structurally: from its signature to the first line after it that closes a member at
     * four spaces' indent ({@code "    }"}). Never a line count.
     */
    private static List<String> body(List<String> l, String signature) {
        int h = at(l, signature);
        assertTrue(h >= 0, "the method exists: " + signature);
        int end = h + 1;
        while (end < l.size() && !l.get(end).equals("    }")) end++;
        assertTrue(end < l.size(), "the method closes: " + signature);
        return l.subList(h, end + 1);
    }

    private static List<Integer> lines(List<String> body, String needle) {
        return IntStream.range(0, body.size()).filter(i -> body.get(i).contains(needle)).boxed().toList();
    }

    private static final String SIGNATURE = "public void onEnvironmentalDamage(EntityDamageEvent event) {";
    private static final String CLAIM = "double toDeal = damageWindow.claim(id, vanillaAmount, false);";
    private static final String ASK = "if (RerouteTick.decide(toDeal) == RerouteTick.Vanilla.CANCEL) {";
    private static final String CANCEL = "event.setCancelled(true);";
    private static final String TOKEN = "event.setDamage(TOKEN_DAMAGE);";

    /** L1: the absorbed exit asks core's decision directly after the claim, and on CANCEL cancels and returns, nothing else. */
    @Test
    void theAbsorbedExitAsksTheDecisionAfterTheClaimAndCancels() throws IOException {
        List<String> env = body(code(), SIGNATURE);
        int claim = at(env, CLAIM);
        int ask = at(env, ASK);
        assertTrue(claim > 0, "the window's claim is in the handler");
        assertEquals(claim + 1, ask, "the decision is asked on the claim's answer, on the next code line");
        assertTrue(env.get(ask + 1).contains(CANCEL), "CANCEL cancels the vanilla event: " + env.get(ask + 1));
        assertTrue(env.get(ask + 2).trim().equals("return;"), "and returns, writing no token and no floor: " + env.get(ask + 2));
        assertTrue(env.get(ask + 3).trim().equals("}"), "and does nothing else: " + env.get(ask + 3));
        assertEquals(1, lines(env, "RerouteTick.decide(").size(), "CONTROL: one ask of the decision");
    }

    /**
     * L1: only that exit cancels. The handler's cancels are exactly two: the safe landing's FALL (before the tracked gate,
     * unchanged) and the absorbed exit. Its tokens are exactly three: the scorched FIRE_TICK and the live WITHER gates
     * (both before the claim, unchanged) and the landing, after the absorbed exit.
     */
    @Test
    void everyExitWhereDamageLandsKeepsItsToken() throws IOException {
        List<String> env = body(code(), SIGNATURE);
        int tracked = at(env, "if (!adapters.stats().tracks(id)) return;");
        int claim = at(env, CLAIM);
        int ask = at(env, ASK);
        List<Integer> cancels = lines(env, CANCEL);
        assertEquals(List.of(cancels.get(0), ask + 1), cancels, "two cancels: the safe landing's and the absorbed exit's");
        assertTrue(cancels.get(0) < tracked, "the first is the safe landing's, before the tracked gate");
        List<Integer> tokens = lines(env, TOKEN);
        assertEquals(3, tokens.size(), "three tokens: " + tokens);
        assertTrue(tokens.get(0) < claim && tokens.get(1) < claim, "the FIRE_TICK and WITHER gates, before the claim");
        assertTrue(tokens.get(2) > ask + 3, "the landing's token, after the absorbed exit");
        assertTrue(lines(env, "floorSoTokenCannotKill(target);").stream().allMatch(i -> i < claim || i > tokens.get(2)),
                "a floor only where a token is written");
    }
}
