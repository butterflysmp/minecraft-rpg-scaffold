package io.github.butterflysmp.rpg.paper.health;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A FIRE KILL DIES ALIGHT (Ben's bug, 2026-12-18), the wiring, read off the source with comments filtered, where a unit
 * row cannot reach: the one {@code setHealth(0)} runs INSIDE {@code FireKill.die}, inside the credit, and the decision
 * is {@code FireKill.cooks} of this change. The rule itself is core's {@code FireKillTest}.
 */
class FireKillWiringSignatureTest {

    private static final Path FILE = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "health", "MobDeathSystem.java");

    private static List<String> code() throws IOException {
        return Files.readAllLines(FILE, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList();
    }

    private static int at(List<String> c, String needle) {
        for (int i = 0; i < c.size(); i++) if (c.get(i).contains(needle)) return i;
        return -1;
    }

    private static long count(List<String> c, String needle) {
        return c.stream().filter(l -> l.contains(needle)).count();
    }

    @Test
    void theDeathRunsInsideFireKillInsideTheCredit() throws IOException {
        List<String> c = code();
        int cooks = at(c, "boolean cooks = FireKill.cooks(change);");
        int during = at(c, "credit.during(mob.getUniqueId(), killer, () -> {");
        int die = at(c, "FireKill.die(cooks, fireOf(mob), () -> {");
        // RESTATED 2026-12-20 (the seat's Looting brief, amendments 1 and 2): the death is two arms, both inside
        // FireKill.die: an uncredited death keeps setHealth(0) exactly, a credited one dies by kill(source). Our fire-kill
        // rule is unchanged (N2): the same cooks, the same body, around both. It was the one line "mob.setHealth(0);".
        int dies = at(c, "if (killer == null) mob.setHealth(0);");
        int kills = at(c, "else mob.kill(byPlayer(killer));");
        assertTrue(cooks > 0 && cooks < during && during + 1 == die && die + 1 == dies && dies + 1 == kills,
                cooks + " " + during + " " + die + " " + dies + " " + kills);
        assertEquals(1, count(c, "setHealth(0)"), "the one uncredited death, and it is FireKill's");
        assertEquals(1, count(c, ".kill("), "the one credited death, and it is FireKill's");
    }

    @Test
    void theBodyIsTheMobsOwnFire() throws IOException {
        List<String> c = code();
        assertEquals(1, count(c, "@Override public int fireTicks() { return mob.getFireTicks(); }"));
        assertEquals(1, count(c, "@Override public void fireTicks(int ticks) { mob.setFireTicks(ticks); }"));
        assertEquals(1, count(c, "@Override public boolean dead() { return mob.isDead(); }"));
    }
}
