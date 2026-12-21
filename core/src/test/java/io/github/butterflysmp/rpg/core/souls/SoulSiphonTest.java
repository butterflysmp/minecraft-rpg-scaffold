package io.github.butterflysmp.rpg.core.souls;

import io.github.butterflysmp.rpg.core.combat.MaxResolver;
import io.github.butterflysmp.rpg.core.combat.RegenResolver;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.DoubleSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SOUL SIPHON (the seat's brief of 2026-12-20, F3; Ben: "Add Soul Siphon enchant from the old repo to Undead weapons
 * specifically"). One roll a counted kill, below the chance it pays the level's extra souls on top of the kill's own, through
 * the one pool gain, so the max clamps it.
 *
 * <p>The figures are the shipped file's, [1, 3, 5] at 20%, and the base kill pays 1 (the two undead weapons' harvesting),
 * so no two expected numbers collide: 1 alone, 2, 4 and 6 with the siphon.
 */
class SoulSiphonTest {

    private static final UUID HIM = new UUID(0, 77);
    private static final List<Integer> SOULS = List.of(1, 3, 5);
    private static final double CHANCE = SoulSiphon.chanceFromPercent(20);

    private static SoulSiphon.Held at(int level) {
        return SoulSiphon.Held.of(level, SOULS, CHANCE);
    }

    /** A supplier that hands out {@code value} and counts how many times it was asked. */
    private record Draws(double value, AtomicInteger asked) implements DoubleSupplier {
        Draws(double value) { this(value, new AtomicInteger()); }
        @Override public double getAsDouble() { asked.incrementAndGet(); return value; }
    }

    private static final class Rig {
        final double[] max = {100};
        final ResourcePool pool = new ResourcePool(new AtomicLong(1)::get,
                (MaxResolver) (owner, id) -> Souls.RESOURCE.equals(id) ? max[0] : 100,
                (RegenResolver) (owner, id) -> 0.0);
    }

    /** The chance as the content's 20 makes it: EXECUTED here, never predicted (20 / 100.0 against the literal 0.2). */
    @Test
    void twentyPercentIsExactlyTheDoubleNearestOneFifth() {
        assertEquals(0.2, CHANCE);
    }

    /** THE BOUNDARY: a draw just below 0.20 pays, 0.20 itself does not ([0, 1) draws, below the chance pays). */
    @Test
    void aDrawJustBelowTheChancePays_andTheChanceItselfDoesNot() {
        Optional<SoulSiphon.Roll> below = SoulSiphon.roll(SoulKillRule.Verdict.COUNTS, at(2), new Draws(Math.nextDown(0.2)));
        assertTrue(below.isPresent());
        assertTrue(below.get().paid(), "nextDown(0.2) pays");
        assertEquals(3, below.get().extra());
        Optional<SoulSiphon.Roll> on = SoulSiphon.roll(SoulKillRule.Verdict.COUNTS, at(2), new Draws(0.2));
        assertTrue(on.isPresent(), "it rolled");
        assertFalse(on.get().paid(), "0.2 does not pay");
        assertEquals(0, on.get().extra());
        assertTrue(SoulSiphon.roll(SoulKillRule.Verdict.COUNTS, at(2), new Draws(0.0)).get().paid(), "0 pays");
        assertFalse(SoulSiphon.roll(SoulKillRule.Verdict.COUNTS, at(2), new Draws(Math.nextDown(1.0))).get().paid());
    }

    /** Each level's amount, on a paying draw: 1, 3, 5 (Ben's old game's numbers). */
    @Test
    void eachLevelPaysItsOwnAmount() {
        for (int level = 1; level <= 3; level++) {
            SoulSiphon.Roll r = SoulSiphon.roll(SoulKillRule.Verdict.COUNTS, at(level), new Draws(0.1)).orElseThrow();
            assertEquals(level, r.level());
            assertEquals(SOULS.get(level - 1), r.extra(), "level " + level);
        }
    }

    /** One roll a kill, whatever the level. */
    @Test
    void oneDrawPerKillAtEveryLevel() {
        for (int level = 1; level <= 3; level++) {
            Draws d = new Draws(0.5);
            SoulSiphon.roll(SoulKillRule.Verdict.COUNTS, at(level), d);
            assertEquals(1, d.asked().get(), "level " + level);
        }
    }

    /** No enchant (and a locked or inactive one, which the item read hands in as level 0) rolls nothing and pays nothing. */
    @Test
    void noActiveEnchantRollsNothing() {
        Draws d = new Draws(0.0);
        assertEquals(Optional.empty(), SoulSiphon.roll(SoulKillRule.Verdict.COUNTS, SoulSiphon.Held.NONE, d));
        assertEquals(Optional.empty(), SoulSiphon.roll(SoulKillRule.Verdict.COUNTS, at(0), d), "level 0: locked");
        assertEquals(0, d.asked().get(), "no draw taken");
    }

    /** A kill that does not COUNT (SoulKillRule) rolls nothing: no draw, no line. */
    @Test
    void aKillThatDoesNotCountRollsNothing() {
        for (SoulKillRule.Verdict v : SoulKillRule.Verdict.values()) {
            Draws d = new Draws(0.0);
            Optional<SoulSiphon.Roll> r = SoulSiphon.roll(v, at(3), d);
            assertEquals(v == SoulKillRule.Verdict.COUNTS, r.isPresent(), v.name());
            assertEquals(v == SoulKillRule.Verdict.COUNTS ? 1 : 0, d.asked().get(), v.name());
        }
    }

    /** ON TOP of the kill's own, through the one gain: 1 + 5 = 6 from 0 at level III. */
    @Test
    void theExtraIsAddedToTheKillsOwnSouls() {
        Rig r = new Rig();
        SoulGain.Result base = SoulGain.apply(r.pool, HIM, 1.0, 0);
        assertEquals(1.0, base.after(), "the kill alone");
        SoulGain.Result siphoned = SoulGain.apply(r.pool, HIM, 1.0, 5);
        assertEquals(1.0, siphoned.before());
        assertEquals(7.0, siphoned.after(), "1 + (1 + 5)");
        assertEquals(8.0, SoulGain.apply(r.pool, HIM, 1.0).after(), "the old form pays the kill alone: 7 + 1");
    }

    /** THE CLAMP: the max still caps it. At 8 of 10, 1 + 5 lands on 10, never 14. At a max of 0 nothing moves. */
    @Test
    void theMaxStillClampsIt() {
        Rig r = new Rig();
        r.max[0] = 10;
        r.pool.setCurrent(HIM, Souls.RESOURCE, 8);
        SoulGain.Result g = SoulGain.apply(r.pool, HIM, 1.0, 5);
        assertEquals(8.0, g.before());
        assertEquals(10.0, g.after());
        Rig empty = new Rig();
        empty.max[0] = 0;
        assertEquals(0.0, SoulGain.apply(empty.pool, HIM, 1.0, 5).after(), "a max of 0: nothing to hold them in");
    }

    /** Whole numbers only (S1): the souls by level are whole, and a negative extra is refused rather than draining. */
    @Test
    void theHeldValuesAreRefusedWhenTheyCannotBeRight() {
        assertThrows(IllegalArgumentException.class, () -> new SoulSiphon.Held(1, -1, 0.2));
        assertThrows(IllegalArgumentException.class, () -> new SoulSiphon.Held(1, 1, 1.5));
        assertThrows(IllegalArgumentException.class, () -> new SoulSiphon.Held(-1, 1, 0.2));
        assertThrows(IllegalArgumentException.class, () -> SoulGain.apply(new Rig().pool, HIM, 1.0, -1));
    }

    /** The gate's line: player, level, the draw, the chance, whether it paid and the extra. */
    @Test
    void theTraceLineNamesEveryTerm() {
        SoulSiphon.Roll paid = SoulSiphon.roll(SoulKillRule.Verdict.COUNTS, at(3), new Draws(0.125)).orElseThrow();
        assertEquals("SOULS siphon player=Ben level=3 roll=0.125 chance=0.200 paid=true extra=5 tick=40",
                Souls.siphonLine("Ben", paid, 40));
        SoulSiphon.Roll missed = SoulSiphon.roll(SoulKillRule.Verdict.COUNTS, at(1), new Draws(0.5)).orElseThrow();
        assertEquals("SOULS siphon player=Ben level=1 roll=0.500 chance=0.200 paid=false extra=0 tick=41",
                Souls.siphonLine("Ben", missed, 41));
    }
}
