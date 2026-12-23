package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.souls.SoulKillRule;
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
 * MANA SIPHON (the seat's brief of 2026-12-22, M2, M3 and M5; Ben: "New Common Mage Weapon enchant - Mana Siphon kills
 * have a 20% chance to grant 1/3/5 mana"). One roll a counted kill; below the chance it pays the level's mana through the
 * pool's one gain, capped at his maximum.
 *
 * <p>The figures are the shipped file's, [1, 3, 5] at 20%, against a maximum of 100 (the base, {@code RpgPlugin.MAX_MANA})
 * with no regeneration in the rig, so every expected number is exact.
 */
class ManaSiphonTest {

    private static final UUID HIM = new UUID(0, 91);
    private static final List<Integer> MANA = List.of(1, 3, 5);
    private static final double CHANCE = ManaSiphon.chanceFromPercent(20);
    private static final String MANA_ID = ResourceCost.DEFAULT_RESOURCE;

    private static ManaSiphon.Held at(int level) {
        return ManaSiphon.Held.of(level, MANA, CHANCE);
    }

    /** A supplier that hands out {@code value} and counts how many times it was asked. */
    private record Draws(double value, AtomicInteger asked) implements DoubleSupplier {
        Draws(double value) { this(value, new AtomicInteger()); }
        @Override public double getAsDouble() { asked.incrementAndGet(); return value; }
    }

    private static final class Rig {
        final double[] max = {100};
        final ResourcePool pool = new ResourcePool(new AtomicLong(1)::get,
                (MaxResolver) (owner, id) -> max[0],
                (RegenResolver) (owner, id) -> 0.0);
    }

    /** The chance as the content's 20 makes it: EXECUTED, never predicted. */
    @Test
    void twentyPercentIsExactlyTheDoubleNearestOneFifth() {
        assertEquals(0.2, CHANCE);
    }

    /** THE BOUNDARY, Soul Siphon's own: a draw just below 0.20 pays, 0.20 itself does not ([0, 1) draws). */
    @Test
    void aDrawJustBelowTheChancePays_andTheChanceItselfDoesNot() {
        Optional<ManaSiphon.Roll> below = ManaSiphon.roll(SoulKillRule.Verdict.COUNTS, at(2), new Draws(Math.nextDown(0.2)));
        assertTrue(below.orElseThrow().paid(), "nextDown(0.2) pays");
        assertEquals(3, below.get().mana());
        Optional<ManaSiphon.Roll> on = ManaSiphon.roll(SoulKillRule.Verdict.COUNTS, at(2), new Draws(0.2));
        assertTrue(on.isPresent(), "it rolled");
        assertFalse(on.get().paid(), "0.2 does not pay");
        assertEquals(0, on.get().mana());
        assertTrue(ManaSiphon.roll(SoulKillRule.Verdict.COUNTS, at(2), new Draws(0.0)).orElseThrow().paid(), "0 pays");
        assertFalse(ManaSiphon.roll(SoulKillRule.Verdict.COUNTS, at(2), new Draws(Math.nextDown(1.0))).orElseThrow().paid());
    }

    /** Each level's amount on a paying draw (1, 3, 5), and at each level the same boundary. */
    @Test
    void eachLevelPaysItsOwnAmount_atTheSameChance() {
        for (int level = 1; level <= 3; level++) {
            ManaSiphon.Roll r = ManaSiphon.roll(SoulKillRule.Verdict.COUNTS, at(level), new Draws(Math.nextDown(0.2)))
                    .orElseThrow();
            assertEquals(level, r.level());
            assertTrue(r.paid(), "level " + level);
            assertEquals(MANA.get(level - 1), r.mana(), "level " + level);
            assertFalse(ManaSiphon.roll(SoulKillRule.Verdict.COUNTS, at(level), new Draws(0.2)).orElseThrow().paid(),
                    "level " + level + " at 0.2");
        }
    }

    /** One roll a kill, whatever the level. */
    @Test
    void oneDrawPerKillAtEveryLevel() {
        for (int level = 1; level <= 3; level++) {
            Draws d = new Draws(0.5);
            ManaSiphon.roll(SoulKillRule.Verdict.COUNTS, at(level), d);
            assertEquals(1, d.asked().get(), "level " + level);
        }
    }

    /** No enchant, and level 0 (a locked or inactive candidate, as the item read hands it in), rolls nothing. */
    @Test
    void noActiveEnchantRollsNothing_andPaysNothing() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, MANA_ID, 50);
        Draws d = new Draws(0.0);
        assertEquals(Optional.empty(), ManaSiphon.roll(SoulKillRule.Verdict.COUNTS, ManaSiphon.Held.NONE, d));
        assertEquals(Optional.empty(), ManaSiphon.roll(SoulKillRule.Verdict.COUNTS, at(0), d), "level 0");
        assertEquals(Optional.empty(), ManaSiphon.onKill(SoulKillRule.Verdict.COUNTS, at(0), d, r.pool, HIM));
        assertEquals(0, d.asked().get(), "no draw taken");
        assertEquals(50.0, r.pool.current(HIM, MANA_ID));
    }

    /** A kill that does not COUNT (SoulKillRule: a player, a summon, a summon's blow) rolls nothing and pays nothing. */
    @Test
    void aKillThatDoesNotCountRollsNothing() {
        for (SoulKillRule.Verdict v : SoulKillRule.Verdict.values()) {
            Rig r = new Rig();
            r.pool.setCurrent(HIM, MANA_ID, 50);
            Draws d = new Draws(0.0);
            Optional<ManaSiphon.Paid> paid = ManaSiphon.onKill(v, at(3), d, r.pool, HIM);
            assertEquals(v == SoulKillRule.Verdict.COUNTS, paid.isPresent(), v.name());
            assertEquals(v == SoulKillRule.Verdict.COUNTS ? 1 : 0, d.asked().get(), v.name());
            assertEquals(v == SoulKillRule.Verdict.COUNTS ? 55.0 : 50.0, r.pool.current(HIM, MANA_ID), v.name());
        }
    }

    /** A roll that fails does nothing: no write, nothing returned to log. */
    @Test
    void aFailedRollWritesNothing() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, MANA_ID, 50);
        assertEquals(Optional.empty(), ManaSiphon.onKill(SoulKillRule.Verdict.COUNTS, at(3), new Draws(0.2), r.pool, HIM));
        assertEquals(50.0, r.pool.current(HIM, MANA_ID));
    }

    /** THE GAIN, through the pool's one gain: 40 + 3 = 43 at level II. */
    @Test
    void aPaidRollAddsItsManaToThePool() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, MANA_ID, 40);
        ManaSiphon.Paid p = ManaSiphon.onKill(SoulKillRule.Verdict.COUNTS, at(2), new Draws(0.1), r.pool, HIM).orElseThrow();
        assertEquals(40.0, p.change().before());
        assertEquals(43.0, p.change().after());
        assertEquals(3.0, p.filled());
        assertEquals(0.0, p.overflow());
        assertEquals(43.0, r.pool.current(HIM, MANA_ID));
    }

    /**
     * THE CAP (M3): never past his maximum. At 98 of 100, level III's 5 fills 2 and the other 3 are thrown away (the
     * overflow is reported, never added). At 100 of 100 nothing moves. A raised maximum (Mana Bank, 130) is the cap.
     */
    @Test
    void theMaximumCapsIt() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, MANA_ID, 98);
        ManaSiphon.Paid p = ManaSiphon.onKill(SoulKillRule.Verdict.COUNTS, at(3), new Draws(0.1), r.pool, HIM).orElseThrow();
        assertEquals(98.0, p.change().before());
        assertEquals(100.0, p.change().after());
        assertEquals(2.0, p.filled());
        assertEquals(3.0, p.overflow());
        assertEquals(100.0, r.pool.current(HIM, MANA_ID));

        Rig full = new Rig();   // never charged: an absent mana entry reads full
        ManaSiphon.Paid atMax = ManaSiphon.onKill(SoulKillRule.Verdict.COUNTS, at(3), new Draws(0.1), full.pool, HIM)
                .orElseThrow();
        assertEquals(100.0, atMax.change().after());
        assertEquals(0.0, atMax.filled());
        assertEquals(5.0, atMax.overflow());

        Rig banked = new Rig();
        banked.max[0] = 130;
        banked.pool.setCurrent(HIM, MANA_ID, 128);
        assertEquals(130.0, ManaSiphon.onKill(SoulKillRule.Verdict.COUNTS, at(3), new Draws(0.1), banked.pool, HIM)
                .orElseThrow().change().after());
    }

    /** The held values that cannot be right are refused. */
    @Test
    void theHeldValuesAreRefusedWhenTheyCannotBeRight() {
        assertThrows(IllegalArgumentException.class, () -> new ManaSiphon.Held(1, -1, 0.2));
        assertThrows(IllegalArgumentException.class, () -> new ManaSiphon.Held(1, 1, 1.5));
        assertThrows(IllegalArgumentException.class, () -> new ManaSiphon.Held(-1, 1, 0.2));
        assertEquals(ManaSiphon.Held.NONE, ManaSiphon.Held.of(1, List.of(), CHANCE));
        assertEquals(5, ManaSiphon.Held.of(4, MANA, CHANCE).mana(), "a level past the list takes its last entry");
    }

    /** The one log line a successful roll writes: player, victim, level, the draw, the chance, the mana and the pool. */
    @Test
    void theLogLineNamesEveryTerm() {
        Rig r = new Rig();
        r.pool.setCurrent(HIM, MANA_ID, 98);
        ManaSiphon.Paid p = ManaSiphon.onKill(SoulKillRule.Verdict.COUNTS, at(3), new Draws(0.125), r.pool, HIM)
                .orElseThrow();
        assertEquals("MANA siphon player=Ben victim=zombie level=3 roll=0.125 chance=0.200 mana=5 before=98.00"
                + " after=100.00 filled=2.00 overflow=3.00 max=100 tick=40", ManaSiphon.line("Ben", "zombie", p, 100, 40));
    }
}
