package io.github.butterflysmp.rpg.paper.fight;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P2 ON 26.3, BEN'S (B): FROM THE WIN UNTIL ITS REMOVAL, THE FIGHT'S DRAGON (a) DEALS NO HIT, (b) PUSHES NOBODY, (c) TAKES
 * NO HIT, AND (d) IS OTHERWISE LEFT TO VANILLA. Held here as source, one test per clause (the rule itself, refuses only
 * once won and only this dragon, is {@code WonDragonTest}'s in core). Nothing offline runs a dragon through 26.3's
 * {@code handleKillingBlow}; the gate's J1 reads it on a server.
 */
class FightWonDragonSourceTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(String file) throws IOException {
        String src = Files.readString(PAPER.resolve(file)).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    /** A method's whole body, its braces matched (an anonymous class inside does not end it). */
    private static String method(String code, String signature) {
        int from = code.indexOf(signature);
        assertTrue(from >= 0, "found: " + signature);
        int open = code.indexOf('{', from);
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '{') depth++;
            if (c == '}' && --depth == 0) return code.substring(from, i + 1);
        }
        throw new AssertionError("unclosed: " + signature);
    }

    /** The handler's annotation line, just above its signature. */
    private static String annotationOf(String code, String signature) {
        int at = code.indexOf(signature);
        int start = code.lastIndexOf("@EventHandler", at);
        return code.substring(start, at);
    }

    /** a: a hit DEALT by the won fight's dragon (wing, head, its breath cloud) is cancelled at LOWEST, before pricing. */
    @Test
    void aTheWonDragonsHitIsCancelledBeforeAnyPricing() throws IOException {
        String l = code("listener/RpgListeners.java");
        String sig = "public void onWonDragonDeals(EntityDamageByEntityEvent event)";
        String h = method(l, sig);
        assertTrue(annotationOf(l, sig).contains("priority = EventPriority.LOWEST"), "LOWEST: before the HIGH pricing");
        assertTrue(h.contains("WonDragon.Kind.DEAL, event.getDamager(),"), "keyed on the damager");
        assertTrue(h.contains("event.setCancelled(true);"), "cancelled");
        // The breath cloud is the dragon's side too: ownerOf reads a cloud's source and a part's parent.
        String owner = method(code("fight/FightInstance.java"), "private static UUID ownerOf(");
        assertTrue(owner.contains("cloud.getSource()") && owner.contains("part.getParent()"), owner);
    }

    /** b: a PUSH given by the won fight's dragon (its wing's Entity.push) is cancelled. */
    @Test
    void bTheWonDragonsPushIsCancelled() throws IOException {
        String l = code("listener/RpgListeners.java");
        String sig = "public void onWonDragonPushes(io.papermc.paper.event.entity.EntityPushedByEntityAttackEvent event)";
        String h = method(l, sig);
        assertTrue(annotationOf(l, sig).contains("priority = EventPriority.LOWEST"));
        assertTrue(h.contains("WonDragon.Kind.PUSH, event.getPushedBy(),"), "keyed on the pusher");
        assertTrue(h.contains("event.setCancelled(true);"), "cancelled");
    }

    /**
     * c: a hit TAKEN by the dragon after the win, by vanilla or by our pipeline, is refused: the win KEEPS the dragon's
     * gate, never damageable, where it used to release it. The gate is asked at LOWEST for vanilla
     * ({@code RpgListeners.onGatedDamage}) and at the store's entry for ours ({@code BukkitCombatant}).
     */
    @Test
    void cAHitOnTheWonDragonIsRefusedByItsKeptGate() throws IOException {
        String win = method(code("fight/FightInstance.java"), "private void onDragonDeath(EntityDeathEvent event)");
        assertFalse(win.contains("adapters.gate().release("), "the win no longer releases the gate: " + win);
        assertTrue(win.contains("adapters.gate().guard(killed, wonGate(killed));"), "it keeps it: " + win);
        String rule = method(code("fight/FightInstance.java"), "private DamageGate.Rule wonGate(UUID killed)");
        assertTrue(Pattern.compile("public boolean damageable\\(\\) \\{\\s*return false;").matcher(rule).find(),
                "never damageable: " + rule);
        assertTrue(rule.contains("WonDragon.Kind.TAKE"), "and each refusal is logged");
        // The removal still releases it, with the dragon.
        assertTrue(method(code("fight/FightInstance.java"), "private void removeDragon(String why)")
                .contains("adapters.gate().release(dragon.getUniqueId());"));
    }

    /** d: vanilla is otherwise left alone: the fix sets nothing on the dragon (no health, no phase, no velocity). */
    @Test
    void dTheFixLeavesTheDragonToVanilla() throws IOException {
        String f = code("fight/FightInstance.java");
        String fix = method(f, "private void onDragonDeath(EntityDeathEvent event)")
                + method(f, "public boolean refusesWonDragon(") + method(f, "private static UUID ownerOf(")
                + method(f, "private DamageGate.Rule wonGate(UUID killed)");
        for (String setter : new String[] {"setHealth(", "setPhase(", "setVelocity(", "teleport(", "remove()", "damage("}) {
            assertEquals(-1, fix.indexOf("dragon." + setter), "the fix calls dragon." + setter);
        }
    }
}
