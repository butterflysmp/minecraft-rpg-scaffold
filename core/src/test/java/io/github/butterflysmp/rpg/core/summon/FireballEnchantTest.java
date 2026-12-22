package io.github.butterflysmp.rpg.core.summon;

import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE FIREBALL ENCHANT, AS A SUMMON CARRIES IT (the seat's brief of 2026-12-22, W3 to W5). Ben: "The left click while riding
 * Fireball attack becomes this enchant: Fireball - Fire a large fireball dealing 40/60/80 damage"; "This enchant is the
 * guarenteed one"; and of a Lantern's start, "Locked, like other guaranteed enchants" ("Until then, left click while riding
 * the blaze does nothing").
 */
class FireballEnchantTest {

    private static final UUID HIM = new UUID(31, 1), BODY = new UUID(31, 2), ZOMBIE = new UUID(31, 3), OTHER = new UUID(31, 4);

    private static SummonDefinition blaze() {
        return new SummonDefinition("blaze_lantern_blaze", "blaze", "n", 160, 30, OptionalDouble.of(1.0),
                SummonSentryTest.sentry());
    }

    private static SummonStore.Summon cast(int score, double empower, double mark, double fireball) {
        return SummonStore.Summon.cast(HIM, "blaze_lantern", BODY, blaze(), score, "fire",
                new SummonEnchants.AtCast(empower, 0, 0, mark, 0, fireball));
    }

    // ---- W5: the click ----

    @Test
    void w5_aRiddenClickWithNoFireballCarried_isConsumedAndThrowsNothing_whateverTheClock() {
        Optional<SummonDefinition.Fireball> fb = Optional.of(SummonFireballTest.FIREBALL);
        assertEquals(SummonFireball.Click.NOT_CARRIED, SummonFireball.click(true, fb, false, 0));
        assertEquals(SummonFireball.Click.NOT_CARRIED, SummonFireball.click(true, fb, false, 50), "the clock is not asked");
        assertEquals(SummonFireball.Click.THROW, SummonFireball.click(true, fb, true, 0), "control: carried, it throws");
        assertEquals(SummonFireball.Click.REFUSED, SummonFireball.click(true, fb, true, 1), "control: carried, on its clock");
        assertEquals(SummonFireball.Click.PASS, SummonFireball.click(false, fb, false, 0), "not his ride: what it is unridden");
        assertEquals(SummonFireball.Click.PASS, SummonFireball.click(true, Optional.empty(), false, 0),
                "a ride with no fireball authored (the wolf's): what it is unridden");
    }

    @Test
    void w3_aCastCarriesTheFireballOnlyAtOneOrMore_andRefusesABadValue() {
        assertFalse(SummonEnchants.AtCast.NONE.carriesFireball());
        assertEquals(0.0, SummonEnchants.AtCast.NONE.fireball(), 0.0);
        assertFalse(new SummonEnchants.AtCast(15, 20, 10, 30, 6).carriesFireball(), "every enchant but this one: none");
        assertTrue(SummonEnchants.AtCast.NONE.withFireball(40).carriesFireball());
        assertEquals(new SummonEnchants.AtCast(15, 20, 10, 30, 6, 80), new SummonEnchants.AtCast(15, 20, 10, 30, 6)
                .withFireball(80), "withFireball keeps every other term");
        assertEquals("fireball must be a finite 0 or more, was -1.0", assertThrows(IllegalArgumentException.class,
                () -> new SummonEnchants.AtCast(0, 0, 0, 0, 0, -1)).getMessage());
        assertEquals("fireball must be a finite 0 or more, was NaN", assertThrows(IllegalArgumentException.class,
                () -> new SummonEnchants.AtCast(0, 0, 0, 0, 0, Double.NaN)).getMessage());
    }

    // ---- W4: how much ----

    @Test
    void w4_levelTwoAtScore100_dealsExactlyTodaysSixty_atEveryEmpowerAndMark() {
        // Today's fireball before the enchant: damage 60 authored in the summon file, scaled the same way (SEAT's W4 pin).
        assertEquals(60.0, SummonFireball.damage(cast(100, 0, 0, 60)), 0.0);
        assertEquals(60.0 * 1.15, SummonFireball.damage(cast(100, 15, 0, 60)), 0.0, "Empower 15: 60 x multiplier(15), as before");
        assertEquals(0.0, SummonFireball.damage(cast(100, 15, 0, 0)), 0.0, "a cast with none prices 0 (and never throws)");
    }

    /**
     * THE EXECUTED GRID (the brief's section 8): levels I to III (40 / 60 / 80), scores 100 and 350, Empower 0 and 15, Mark
     * III (30) on the ordered mob or on another. Each cell is what the burst sends one body: SummonFireball.damage, then
     * SummonEnchants.marked, the two calls SummonBolt.fireball and SummonBolt.hit make. Literal, from this run's output.
     */
    @Test
    void w4_theGrid() {
        StringBuilder out = new StringBuilder();
        for (int score : new int[] {100, 350}) {
            for (double empower : new double[] {0, 15}) {
                for (boolean marked : new boolean[] {false, true}) {
                    out.append(String.format(Locale.ROOT, "score=%d empower=%.0f mark3=%s", score, empower, marked ? "ordered" : "other"));
                    for (double level : new double[] {40, 60, 80}) {
                        SummonStore.Summon s = cast(score, empower, 30, level);
                        double sent = SummonEnchants.marked(SummonFireball.damage(s), s.enchants(), Optional.of(ZOMBIE),
                                marked ? ZOMBIE : OTHER).sent();
                        out.append(String.format(Locale.ROOT, " %.3f", sent));
                    }
                    out.append('\n');
                }
            }
        }
        System.out.print("W4 GRID\n" + out);
        assertEquals("""
                score=100 empower=0 mark3=other 40.000 60.000 80.000
                score=100 empower=0 mark3=ordered 52.000 78.000 104.000
                score=100 empower=15 mark3=other 46.000 69.000 92.000
                score=100 empower=15 mark3=ordered 58.000 87.000 116.000
                score=350 empower=0 mark3=other 140.000 210.000 280.000
                score=350 empower=0 mark3=ordered 182.000 273.000 364.000
                score=350 empower=15 mark3=other 161.000 241.500 322.000
                score=350 empower=15 mark3=ordered 203.000 304.500 406.000
                """, out.toString());
    }

    @Test
    void w2_theShippedRangeStays24_so14TicksOut() {
        assertEquals(24.0, SummonFireballTest.FIREBALL.range(), 0.0, "Ben asked for 24; it already was (W2)");
        assertEquals(14, SummonFireballTest.FIREBALL.lifetimeTicks());
    }
}
