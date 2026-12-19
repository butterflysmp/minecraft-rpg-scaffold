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
 * window's claim with the claim's own amount and whether an entity dealt the hit, cancels on its answer and returns,
 * and otherwise keeps every token and floor it had (amendment 1, Z1 and Z3, 2026-12-19).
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
    private static final String ASK = "if (RerouteTick.decide(vanillaAmount, toDeal, event instanceof EntityDamageByEntityEvent)"
            + " == RerouteTick.Vanilla.CANCEL) {";
    private static final String ABSORBED = "if (toDeal <= 0.0) {";
    private static final String CANCEL = "event.setCancelled(true);";
    private static final String TOKEN = "event.setDamage(TOKEN_DAMAGE);";
    private static final String FLOOR = "floorSoTokenCannotKill(target);";

    /**
     * Z1: the decision is asked on the claim's answer, on the next code line, with the claim's own amount and whether an
     * entity dealt the hit; on CANCEL it cancels and returns, nothing else.
     */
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
     * Z1: every other absorbed event (no amount, or an entity's hit) keeps exactly what it had before this PR: the token,
     * the floor and the return, directly after the CANCEL branch.
     */
    @Test
    void theOtherAbsorbedEventsKeepTheirTokenAndFloor() throws IOException {
        List<String> env = body(code(), SIGNATURE);
        int ask = at(env, ASK);
        assertTrue(ask > 0, "the ask is in the handler");
        assertTrue(env.get(ask + 4).trim().equals(ABSORBED), "the absorbed branch follows: " + env.get(ask + 4));
        assertTrue(env.get(ask + 5).trim().equals(TOKEN), "it tokens: " + env.get(ask + 5));
        assertTrue(env.get(ask + 6).trim().equals(FLOOR), "it floors: " + env.get(ask + 6));
        assertTrue(env.get(ask + 7).trim().equals("return;"), "and returns: " + env.get(ask + 7));
        assertTrue(env.get(ask + 8).trim().equals("}"), "and does nothing else: " + env.get(ask + 8));
    }

    /**
     * The handler's counts, executed. Cancels: exactly two, the safe landing's FALL (before the tracked gate, unchanged)
     * and the world hazard's absorbed tick. Tokens: exactly four, the scorched FIRE_TICK and live WITHER gates (both before
     * the claim, unchanged), the other absorbed events, and the landing after them. Floors: exactly four, each on the code
     * line right after a token.
     */
    @Test
    void everyExitWhereDamageLandsKeepsItsToken() throws IOException {
        List<String> env = body(code(), SIGNATURE);
        int tracked = at(env, "if (!adapters.stats().tracks(id)) return;");
        int claim = at(env, CLAIM);
        int ask = at(env, ASK);
        List<Integer> cancels = lines(env, CANCEL);
        assertEquals(2, cancels.size(), "two cancels: " + cancels);
        assertTrue(cancels.get(0) < tracked, "the first is the safe landing's, before the tracked gate");
        assertEquals(ask + 1, (int) cancels.get(1), "the second is the world hazard's absorbed tick");
        List<Integer> tokens = lines(env, TOKEN);
        assertEquals(4, tokens.size(), "four tokens: " + tokens);
        assertTrue(tokens.get(0) < claim && tokens.get(1) < claim, "the FIRE_TICK and WITHER gates, before the claim");
        assertEquals(ask + 5, (int) tokens.get(2), "the other absorbed events");
        assertTrue(tokens.get(3) > ask + 8, "the landing's token, after the absorbed exits");
        List<Integer> floors = lines(env, FLOOR);
        assertEquals(tokens.stream().map(t -> t + 1).toList(), floors, "four floors, each right after a token");
    }
}
