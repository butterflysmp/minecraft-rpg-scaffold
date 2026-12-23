package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.mob.MobDamagePricing;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.OptionalDouble;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AMENDMENT 1 to the Levitate brief (the seat, 2026-12-22): A1 and A5's pure decisions, executed; AMENDMENT 3's D1 (A7 withdrawn). */
class DecoyAmendmentTest {

    private static final double EPS = 1e-9;

    // --- D1 (AMENDMENT 3, 2026-12-22): the body records a mob's hit as the player path prices and admits it -------------
    //
    // A7 (2026-12-22) was the seat's, rested on a false premise, and is withdrawn: onMobMeleeAttack consults no window,
    // so a player takes every melee hit. Its tests (a7_theWindowGrid, a7_tenZombiesInOneSecond..., a7_aLargerHit...) are
    // gone with Decoys.take; these replace them.

    private static final UUID BODY = UUID.fromString("00000000-0000-0000-0000-00000000b0d1");

    /** A skeleton at gear score 100: its raw 3 is priced 15 (DecoysTest.theThreePricedValues). */
    private static final Optional<MobDamagePricing.Resolved> SKELETON = MobDamagePricing.resolve(
            new MobDamagePricing.MobFacts(false, true, java.util.OptionalInt.of(100)),
            new MobDamagePricing.MobFacts(false, true, java.util.OptionalInt.of(100)), false);

    /** A tally whose clock reads {@code now[0]}. */
    private static DecoyStates.Tally tallyAt(long[] now) {
        return new DecoyStates.Tally(BODY, () -> now[0]);
    }

    @Test
    void d1_tenMeleeHitsOfFifteenTwoTicksApartRecordAllTen() {
        long[] now = {200};
        DecoyStates.Tally t = tallyAt(now);
        for (int k = 0; k < 10; k++) {
            now[0] = 200 + 2L * k;
            assertEquals(15.0, t.record(Decoys.Hitter.MOB, true, 15.0, 3.0, Optional.empty()), EPS, "hit " + k);
        }
        assertEquals(10, t.hits());
        assertEquals(150.0, t.sum(), EPS, "as a player takes them: onMobMeleeAttack consults no window");
    }

    /** Two projectile hits of raw a then b, the second {@code gap} ticks after the first; the body's sum. */
    private static double bodySum(long gap, double a, double b) {
        long[] now = {100};
        DecoyStates.Tally t = tallyAt(now);
        t.record(Decoys.Hitter.MOB, false, 0, a, SKELETON);
        now[0] = 100 + gap;
        t.record(Decoys.Hitter.MOB, false, 0, b, SKELETON);
        return t.sum();
    }

    /** The same two hits through the player path's own class, DamageWindow.claim, each claim priced as RerouteDamagePrice prices it. */
    private static double playerSum(long gap, double a, double b) {
        long[] now = {100};
        io.github.butterflysmp.rpg.core.combat.DamageWindow w = new io.github.butterflysmp.rpg.core.combat.DamageWindow(() -> now[0]);
        UUID him = UUID.randomUUID();
        double sum = MobDamagePricing.price(w.claim(him, a, false), SKELETON.get());
        now[0] = 100 + gap;
        return sum + MobDamagePricing.price(w.claim(him, b, false), SKELETON.get());
    }

    @Test
    void d1_aNonMeleeHitFollowsDamageWindowsOwnRule() {
        long[] gaps = {0, 1, 2, 9, 10, 11, 20};
        double[] seconds = {1, 3, 5};
        StringBuilder grid = new StringBuilder();
        int cells = 0;
        for (long gap : gaps) {
            for (double second : seconds) {
                double body = bodySum(gap, 3, second);
                grid.append(String.format(java.util.Locale.ROOT, "D1 gap=%d second=%.1f body=%.3f%n", gap, second, body));
                assertEquals(playerSum(gap, 3, second), body, EPS, "gap " + gap + " second " + second);
                cells++;
            }
        }
        System.out.print(grid);
        assertEquals(21, cells, "CONTROL: the whole grid was asked");
        // Literal expectations, a skeleton's raw 3 priced 15 (x5 at GS 100):
        assertEquals(15.0, bodySum(2, 3, 3), EPS, "two equal projectile hits inside the window: the second absorbed");
        assertEquals(25.0, bodySum(4, 3, 5), EPS, "a larger one inside it: its excess of raw 2 only, priced 10");
        assertEquals(30.0, bodySum(io.github.butterflysmp.rpg.core.combat.DamageWindow.WINDOW_TICKS, 3, 3), EPS,
                "at exactly the re-arm tick (10): counted whole");
    }

    @Test
    void d1_meleeLeavesTheWindowAloneAndOnlyAMobsHitRecords() {
        long[] now = {0};
        DecoyStates.Tally t = tallyAt(now);
        t.record(Decoys.Hitter.MOB, true, 15.0, 3.0, Optional.empty());                     // melee: no window
        now[0] = 2;
        assertEquals(15.0, t.record(Decoys.Hitter.MOB, false, 0, 3.0, SKELETON), EPS, "an arrow after a swing counts whole");
        for (Decoys.Hitter h : new Decoys.Hitter[]{Decoys.Hitter.PLAYER, Decoys.Hitter.SUMMON, Decoys.Hitter.NONE}) {
            now[0] += 20;
            assertEquals(0.0, t.record(h, true, 15.0, 3.0, SKELETON), EPS, h.name());
            assertEquals(0.0, t.record(h, false, 0, 3.0, SKELETON), EPS, h.name());
        }
        now[0] += 20;
        assertEquals(0.0, t.record(Decoys.Hitter.MOB, false, 0, Double.NaN, SKELETON), EPS, "a NaN records nothing");
        assertEquals(0.0, t.record(Decoys.Hitter.MOB, false, 0, 0.0, SKELETON), EPS, "nor a zero");
        assertEquals(15.0, t.record(Decoys.Hitter.MOB, false, 0, 3.0, SKELETON), EPS, "and opened no window");
        assertEquals(3, t.hits());
        assertEquals(45.0, t.sum(), EPS);
    }

    // --- AMENDMENT 4 (the seat, 2026-12-22): E1 and E2 -------------------------------------------------------------------

    @Test
    void e1_onlyAGuardiansBeamOnHardLosesItsBonusAndNothingIsScaled() {
        StringBuilder grid = new StringBuilder();
        int cells = 0;
        for (io.github.butterflysmp.rpg.core.mob.VanillaDifficulty.Difficulty d
                : io.github.butterflysmp.rpg.core.mob.VanillaDifficulty.Difficulty.values()) {
            for (boolean guardian : new boolean[]{true, false}) {
                for (double raw : new double[]{1, 3, 5, 9}) {
                    double body = Decoys.bodyRawAmount(raw, d, guardian);
                    grid.append(String.format(java.util.Locale.ROOT, "E1 %s guardian=%b raw=%.1f body=%.3f%n", d, guardian, raw, body));
                    double expected = guardian && d == io.github.butterflysmp.rpg.core.mob.VanillaDifficulty.Difficulty.HARD
                            ? raw - 2.0 : raw;
                    assertEquals(expected, body, EPS, d + " guardian=" + guardian + " raw=" + raw);
                    cells++;
                }
            }
        }
        System.out.print(grid);
        assertEquals(32, cells, "CONTROL: four difficulties, both kinds, four amounts");
        assertEquals(1.0, Decoys.bodyRawAmount(3, io.github.butterflysmp.rpg.core.mob.VanillaDifficulty.Difficulty.HARD, true), EPS,
                "a guardian's beam on HARD");
        assertEquals(3.0, Decoys.bodyRawAmount(5, io.github.butterflysmp.rpg.core.mob.VanillaDifficulty.Difficulty.HARD, true), EPS,
                "an elder's");
        // CONTROL: the player path's own call, with a player's scaling on, DOES move HARD's amount; the body's does not.
        assertEquals(2.0, io.github.butterflysmp.rpg.core.mob.VanillaDifficulty.undifficulted(3,
                io.github.butterflysmp.rpg.core.mob.VanillaDifficulty.Difficulty.HARD, true, false), EPS);
        // Priced: a guardian at gear score 100, its HARD beam of raw 3 recorded as raw 1 priced (x5).
        long[] now = {0};
        DecoyStates.Tally t = tallyAt(now);
        assertEquals(5.0, t.record(Decoys.Hitter.MOB, false, 0, Decoys.bodyRawAmount(3,
                io.github.butterflysmp.rpg.core.mob.VanillaDifficulty.Difficulty.HARD, true), SKELETON), EPS);
    }

    @Test
    void e2_onlyAMobsArrowThatTheBodyTookIsRemoved() {
        int removed = 0;
        int cells = 0;
        for (boolean arrow : new boolean[]{true, false}) {
            for (Decoys.Hitter h : Decoys.Hitter.values()) {
                for (boolean melee : new boolean[]{true, false}) {
                    for (double raw : new double[]{3.0, 0.0, -1.0, Double.NaN}) {
                        boolean r = Decoys.removesProjectile(arrow, h, melee, raw);
                        assertEquals(arrow && h == Decoys.Hitter.MOB && !melee && raw > 0, r,
                                "arrow=" + arrow + " " + h + " melee=" + melee + " raw=" + raw);
                        if (r) removed++;
                        cells++;
                    }
                }
            }
        }
        assertEquals(64, cells, "CONTROL: the whole grid was asked");
        assertEquals(1, removed, "exactly one cell removes: a mob's arrow-kind non-melee hit with an amount");
        // Recorded or absorbed: the second of two equal arrows two ticks apart is absorbed by the window, and still removed.
        long[] now = {100};
        DecoyStates.Tally t = tallyAt(now);
        assertEquals(15.0, t.record(Decoys.Hitter.MOB, false, 0, 3.0, SKELETON), EPS);
        now[0] = 102;
        assertEquals(0.0, t.record(Decoys.Hitter.MOB, false, 0, 3.0, SKELETON), EPS, "absorbed");
        assertTrue(Decoys.removesProjectile(true, Decoys.Hitter.MOB, false, 3.0), "an absorbed arrow is removed too");
    }

    // --- A5: where the body stands -----------------------------------------------------------------------------------------

    /** Solid full blocks at the given block ys; anything else is air. */
    private static IntFunction<OptionalDouble> solidAt(int... ys) {
        return y -> {
            for (int s : ys) if (s == y) return OptionalDouble.of(y + 1.0);
            return OptionalDouble.empty();
        };
    }

    @Test
    void a5_onTheGroundBelowWithinTheDrop() {
        Vec3 feet = new Vec3(0.5, 70.2, 0.5);
        assertEquals(new Vec3(0.5, 64.0, 0.5), Decoys.standAt(feet, false, 8, solidAt(63)), "6.2 below: stood on it");
        // Corrected 2026-12-22 on the first run: block 61's top is 62.0, 8.2 below 70.2, so that one is out of reach.
        assertEquals(feet, Decoys.standAt(feet, false, 8, solidAt(61)), "8.2 below: where he is");
        Vec3 level = new Vec3(0.5, 70.0, 0.5);
        assertEquals(new Vec3(0.5, 62.0, 0.5), Decoys.standAt(level, false, 8, solidAt(61)), "exactly 8 below: stood on it");
        assertEquals(feet, Decoys.standAt(feet, false, 8, solidAt(60)), "9.2 below: where he is");
        assertEquals(feet, Decoys.standAt(feet, false, 8, solidAt()), "no ground at all: where he is");
        assertEquals(feet, Decoys.standAt(feet, true, 8, solidAt(63)), "on the ground: his feet");
        assertEquals(new Vec3(0.5, 68.0, 0.5), Decoys.standAt(feet, false, 8, solidAt(67, 63)), "the FIRST ground below");
        assertEquals(feet, Decoys.standAt(feet, false, 0, solidAt(69)), "a drop of 0: where he is");
    }

    @Test
    void a5_aSlabsTopAndABlockHeIsInside() {
        Vec3 feet = new Vec3(0.5, 66.7, 0.5);
        IntFunction<OptionalDouble> slab = y -> y == 64 ? OptionalDouble.of(64.5) : OptionalDouble.empty();
        assertEquals(new Vec3(0.5, 64.5, 0.5), Decoys.standAt(feet, false, 8, slab), "a slab's top, not its block's");
        IntFunction<OptionalDouble> inside = y -> y == 66 ? OptionalDouble.of(67.0)
                : y == 62 ? OptionalDouble.of(63.0) : OptionalDouble.empty();
        assertEquals(new Vec3(0.5, 63.0, 0.5), Decoys.standAt(feet, false, 8, inside), "a block he is inside is not below him");
    }

    // --- AMENDMENT 2 (2026-12-22): C2's end reason and C3's order -------------------------------------------------------

    @Test
    void c2_aStartThatThrowsEndsAsFailed() {
        assertEquals("failed", Decoys.EndReason.FAILED.token());
        assertEquals("LEVITATE start-failed player=Ben error=java.lang.IllegalStateException: spawn",
                Decoys.startFailedLine("Ben", new IllegalStateException("spawn"), Optional.empty()));
        assertEquals("LEVITATE start-failed player=Ben error=java.lang.IllegalStateException: spawn undo-step=look"
                        + " undo-error=java.lang.IllegalArgumentException: gone",
                Decoys.startFailedLine("Ben", new IllegalStateException("spawn"),
                        Optional.of(new Decoys.Failure("look", new IllegalArgumentException("gone")))));
    }

    @Test
    void c3_onlyAMobsHitWaitsForEveryCanceller() {
        for (Decoys.Hitter h : Decoys.Hitter.values()) {
            assertEquals(h == Decoys.Hitter.MOB, Decoys.waitsForCancellers(h), h.name());
        }
        assertEquals(4, Decoys.Hitter.values().length, "CONTROL: every hitter was asked");
    }

    // --- A1: every step of an end runs ----------------------------------------------------------------------------------

    @Test
    void a1_aStepThatThrowsStopsNoLaterStepAndTheFirstFailureIsNamed() {
        List<String> ran = new ArrayList<>();
        Optional<Decoys.Failure> f = Decoys.runEach(List.of(
                new Decoys.Step("effects", () -> ran.add("effects")),
                new Decoys.Step("lure", () -> { throw new IllegalStateException("one"); }),
                new Decoys.Step("burst", () -> { throw new IllegalStateException("two"); }),
                new Decoys.Step("body", () -> ran.add("body"))));
        assertEquals(List.of("effects", "body"), ran, "the body is removed after both throws");
        assertTrue(f.isPresent());
        assertEquals("lure", f.get().step());
        assertEquals("one", f.get().error().getMessage());
        assertEquals("LEVITATE end-failed player=Ben step=lure error=java.lang.IllegalStateException: one",
                Decoys.failureLine("Ben", f.get()));
        assertTrue(Decoys.runEach(List.of(new Decoys.Step("a", () -> { }))).isEmpty());
    }
}
