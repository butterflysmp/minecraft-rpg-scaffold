package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.shape.Implosion;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WHISPER OF THE VOID'S RULE, PURE (the seat's brief R1, 2026-12-18). Ben: "Default the void pull is 4 blocks and
 * every 4th shot. Level 1 is 5 blocks, level 2 is 6 blocks and 3rd shot, level 3 is 7 blocks and 2nd shot." The shipped
 * files' table, through the real loaders, is paper's {@code WhisperOfTheVoidContentTest}; this is the rule on its own.
 */
class VoidPullsTest {

    private static final String SOURCE = "whisper_of_the_void/draw";

    /** The weapon's default row, Ben's "4 blocks and every 4th shot", with the Phage's drag. */
    static EffectSpec.ShotPull authored() {
        return new EffectSpec.ShotPull(4, new Implosion(4, Implosion.Falloff.VANILLA_EXPLOSION, 0, 0,
                Implosion.Resistance.EXPLOSION_KNOCKBACK, 20, 0.33), "void_implosion");
    }

    /** Voidpiercer's three levels as Ben gave them. */
    static EnchantBehaviour.VoidPull voidpiercer() {
        return new EnchantBehaviour.VoidPull("whisper_of_the_void", List.of(5.0, 6.0, 7.0), List.of(4, 3, 2));
    }

    private static List<ActiveBehaviour> at(int level) {
        return level == 0 ? List.of() : List.of(new ActiveBehaviour("voidpiercer", level, voidpiercer()));
    }

    // ========================================================================= BEN'S TABLE, CELL BY CELL

    @Test
    void bensTableCellByCell() {
        double[] reach = {4, 5, 6, 7};
        int[] every = {4, 4, 3, 2};
        for (int level = 0; level <= 3; level++) {
            VoidPulls.InForce f = VoidPulls.inForce(authored(), SOURCE, at(level));
            assertEquals(reach[level], f.reach(), 0.0, "reach at level " + level);
            assertEquals(every[level], f.every(), "every at level " + level);
            assertEquals(level, f.level(), "level " + level);
        }
    }

    /** The DEFAULT row is the weapon's: change the weapon's authored numbers and the no-enchant row follows them. */
    @Test
    void theDefaultRowIsTheWeaponsOwn() {
        var other = new EffectSpec.ShotPull(9, authored().shapeAt(11), "void_implosion");
        VoidPulls.InForce f = VoidPulls.inForce(other, SOURCE, List.of());
        assertEquals(11, f.reach(), 0.0);
        assertEquals(9, f.every());
    }

    /** A Voidpiercer staged on another weapon (the dev command can) changes nothing: the cast's weapon is checked. */
    @Test
    void anotherWeaponsCastKeepsTheDefault() {
        VoidPulls.InForce f = VoidPulls.inForce(authored(), "bow/draw", at(3));
        assertEquals(4, f.reach(), 0.0);
        assertEquals(4, f.every());
        assertEquals(0, f.level());
    }

    // ========================================================================= THE COUNTER

    /** Twelve arrows (and more) at each N: arrows N, 2N, 3N carry it, every other none; the count returns to 0 on each. */
    @Test
    void theCounterOverTwelveShotsAtEachN() {
        for (int n = 1; n <= 4; n++) {
            int count = 0;
            List<Integer> carried = new ArrayList<>();
            for (int shot = 1; shot <= 12; shot++) {
                VoidPulls.Decision d = VoidPulls.decide(count, n);
                assertEquals(count, d.before());
                if (d.carries()) {
                    carried.add(shot);
                    assertEquals(0, d.after(), "N=" + n + " shot " + shot + ": the count returns to 0");
                } else {
                    assertEquals(count + 1, d.after());
                }
                count = d.after();
            }
            List<Integer> expected = new ArrayList<>();
            for (int shot = n; shot <= 12; shot += n) expected.add(shot);
            assertEquals(expected, carried, "N=" + n);
        }
    }

    /** N falls mid-count (level 1 to level 3): a count already at N - 1 or more carries on the very next arrow. */
    @Test
    void nFallingMidCountCarriesOnTheNextArrow() {
        // Three arrows at N 4 (counts 1, 2, 3): none carries.
        int count = 0;
        for (int i = 0; i < 3; i++) {
            VoidPulls.Decision d = VoidPulls.decide(count, 4);
            assertFalse(d.carries());
            count = d.after();
        }
        assertEquals(3, count);
        // Level 3 bought: N 2. The count (3) is past N - 1 (1), so this arrow carries, and the count returns to 0.
        VoidPulls.Decision d = VoidPulls.decide(count, 2);
        assertTrue(d.carries());
        assertEquals(0, d.after());
        // Exactly N - 1 carries too: count 1 at N 2.
        assertTrue(VoidPulls.decide(1, 2).carries());
        // Below N - 1 does not: count 0 at N 2.
        assertFalse(VoidPulls.decide(0, 2).carries());
    }

    @Test
    void theCountsArePerPlayerAndPerSourceAndForgotten() {
        var counts = new ShotCounts();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        counts.shoot(a, SOURCE, 4);
        counts.shoot(a, SOURCE, 4);
        counts.shoot(b, SOURCE, 4);
        assertEquals(2, counts.of(a, SOURCE));
        assertEquals(1, counts.of(b, SOURCE));
        assertEquals(0, counts.of(a, "other/draw"));
        assertEquals(2, counts.held());
        counts.shoot(a, "other/draw", 4);
        assertEquals(3, counts.total(a), "the selftest's clear_state logs the sum it forgets: 2 + 1");
        assertEquals(1, counts.total(b));
        counts.forget(a);
        assertEquals(0, counts.total(a));
        assertEquals(0, counts.of(a, SOURCE));
        assertEquals(1, counts.of(b, SOURCE));
        assertEquals(1, counts.held());
        assertTrue(counts.shoot(b, SOURCE, 2).carries(), "b's second at N 2");
        assertEquals(0, counts.held(), "a returned count holds nothing");
    }

    // ========================================================================= THE BEHAVIOUR'S REFUSALS

    @Test
    void theBehaviourRefusesByName() {
        var e1 = assertThrows(IllegalArgumentException.class,
                () -> new EnchantBehaviour.VoidPull("w", List.of(5.0, 0.0), List.of(4, 3)));
        assertEquals("reach_by_level at level 2 must be above 0, was 0.0", e1.getMessage());
        var e2 = assertThrows(IllegalArgumentException.class,
                () -> new EnchantBehaviour.VoidPull("w", List.of(5.0, 6.0), List.of(4, 0)));
        assertEquals("every_by_level at level 2 must be 1 or more (every Nth arrow), was 0", e2.getMessage());
        var e3 = assertThrows(IllegalArgumentException.class,
                () -> new EnchantBehaviour.VoidPull("w", List.of(5.0, 6.0), List.of(4)));
        assertEquals("void_pull reach_by_level has 2 entries and every_by_level 1; one each per level", e3.getMessage());
        var e4 = assertThrows(IllegalArgumentException.class,
                () -> new EnchantBehaviour.VoidPull(" ", List.of(5.0), List.of(4)));
        assertEquals("void_pull needs its weapon id", e4.getMessage());
        var e5 = assertThrows(IllegalArgumentException.class, () -> new EffectSpec.ShotPull(0, authored().shape(), null));
        assertEquals("Effect 'void_pull' every must be 1 or more, got: 0", e5.getMessage());
    }

    // ========================================================================= THE TWO LINES

    /** Part C: the two formats, EXECUTED here so a gate can copy them. */
    @Test
    void theTwoLinesAsAGateReadsThem() {
        var force = VoidPulls.inForce(authored(), SOURCE, at(2));
        var d = VoidPulls.decide(2, force.every());
        assertEquals("VOIDPULL shot player=Ben source=whisper_of_the_void/draw level=2 before=2 after=0 every=3 reach=6"
                + " carries=true tick=100", VoidPulls.shotLine("Ben", SOURCE, force, d, 100));
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
        assertEquals("VOIDPULL placed player=Ben source=whisper_of_the_void/draw target=zombie"
                        + " 00000000-0000-0000-0000-000000000001 at=5.000 64.000 -2.500 reach=6 tick=101",
                VoidPulls.placedLine("Ben", SOURCE, "zombie", id, new io.github.butterflysmp.rpg.core.Vec3(5, 64, -2.5), 6,
                        101));
    }
}
