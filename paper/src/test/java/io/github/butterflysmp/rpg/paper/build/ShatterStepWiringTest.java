package io.github.butterflysmp.rpg.paper.build;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Update 6, piece two (2026-12-20): the two paper joints no unit test can drive, because both need a live player.
 *
 * <p><b>SOURCE PINS, AND WHAT THEY CANNOT SEE.</b> Each row counts a line of the shipped source. A pin proves the call is
 * written there; it cannot see a guard placed IN FRONT of the call (an {@code if (false)}, an early return) that stops
 * it running. The behaviour behind each joint is pinned in core: {@code SecondStepRecastTest} (the repeat and the held
 * cooldown) and {@code ShatterStepOwnScoreTest} (the own score read at the cast).
 */
class ShatterStepWiringTest {

    private static List<String> source(String... parts) throws IOException {
        return Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper")
                .resolve(Path.of("", parts)));
    }

    private static long count(List<String> lines, String needle) {
        return lines.stream().filter(l -> l.contains(needle)).count();
    }

    /** The stone: a repeat recast is cast by recastRepeat, and an ordinary cast is handed the repeat's hold. */
    @Test
    void theStoneCastsARepeatAgainAndHoldsTheFirstCastsCooldown() throws IOException {
        List<String> stone = source("build", "StoneCaster.java");
        assertEquals(1, count(stone, "boolean repeat = recast.isPresent() && recast.get().repeats(abilityId.get());"));
        assertEquals(1, count(stone, "AbilityService.CastResult followed = repeat"));
        assertEquals(1, count(stone, "? abilityService.recastRepeat(caster, followUp.get(), aim, stones.deriveFor(playerId, profile),"));
        assertEquals(1, count(stone, "recast.map(r -> r.cooldownHoldTicks(abilityId.get())).orElse(0));"));
    }

    /** The world: his own score is the best-five figure, the one his sidebar shows. */
    @Test
    void theWorldsOwnScoreIsTheBestFiveFigure() throws IOException {
        List<String> world = source("adapter", "PaperCombatWorld.java");
        assertEquals(1, count(world, "return GearScoreItems.averageOf(player, ctx.keys(), ctx.weapons(), ctx.armor());"));
    }
}
