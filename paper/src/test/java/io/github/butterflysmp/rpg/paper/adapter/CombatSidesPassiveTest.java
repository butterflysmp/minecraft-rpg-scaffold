package io.github.butterflysmp.rpg.paper.adapter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * PASSIVE, ON ITS THREE FACTS (the seat's U1, 2026-11-29; SEAT PLACEHOLDER, OPEN FOR BEN). A body is passive only when it
 * is not a hostile kind, not one of our custom mobs, and not targeting a player: every one of the eight combinations.
 */
class CombatSidesPassiveTest {

    @Test
    void passiveOnlyWhenAllThreeFactsAreFalse() {
        for (int bits = 0; bits < 8; bits++) {
            boolean hostileKind = (bits & 1) != 0, oneOfOurs = (bits & 2) != 0, targeting = (bits & 4) != 0;
            assertEquals(bits == 0, CombatSides.passive(hostileKind, oneOfOurs, targeting),
                    "hostileKind=" + hostileKind + " oneOfOurs=" + oneOfOurs + " targetingAPlayer=" + targeting);
        }
    }

    /**
     * THE WIRING, by signature (a live entity cannot be captured offline): the snapshot carries the classifier as an
     * argument, once, the whole line matched (U4 appended maxHealth after it, so the line ends with a comma). Comment
     * lines are filtered out, so prose cannot satisfy it.
     */
    @Test
    void theSnapshotCarriesTheClassifier() throws java.io.IOException {
        java.util.List<String> code = java.nio.file.Files.readAllLines(java.nio.file.Path.of(
                        "src/main/java/io/github/butterflysmp/rpg/paper/adapter/BukkitCombatant.java"),
                java.nio.charset.StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList();
        org.junit.jupiter.api.Assertions.assertTrue(code.size() > 50, "control: the file was read");
        assertEquals(1, code.stream().filter(l -> l.trim().equals("CombatSides.passive(entity, keys),")).count());
    }
}
