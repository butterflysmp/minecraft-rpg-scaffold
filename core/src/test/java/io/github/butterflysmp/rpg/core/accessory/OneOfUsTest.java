package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.accessory.OneOfUs.Kind;
import io.github.butterflysmp.rpg.core.accessory.OneOfUs.Provoked;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ONE OF US, the rules (the seat's G2 with Ben's amendment, 2026-11-30: I piglins, II Fire Resistance, III piglin brutes;
 * G2b provoked = the server's state). Each level is its own named row, so a mutation that swaps II and III fails by name.
 */
class OneOfUsTest {

    private static final UUID HIM = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Test
    void levelI_piglinsAreNeutral_bruteIsNot_noFireResistance() {
        assertTrue(OneOfUs.neutral(Kind.PIGLIN, 1));
        assertFalse(OneOfUs.neutral(Kind.PIGLIN_BRUTE, 1), "a brute still attacks at I");
        assertFalse(OneOfUs.fireResistance(1), "no Fire Resistance at I");
    }

    @Test
    void levelII_fireResistance_andABruteStillAttacks() {
        assertTrue(OneOfUs.neutral(Kind.PIGLIN, 2), "keeps level I");
        assertTrue(OneOfUs.fireResistance(2), "Ben's amendment: Fire Resistance at II");
        assertFalse(OneOfUs.neutral(Kind.PIGLIN_BRUTE, 2), "Ben's amendment: a brute STILL attacks at II");
        // Mutation (II and III swapped back): BRUTES_FROM = 2, FIRE_RESISTANCE_FROM = 3 -> this row and levelIII redden.
    }

    @Test
    void levelIII_brutesAreNeutral_andTheLowerLevelsAreKept() {
        assertTrue(OneOfUs.neutral(Kind.PIGLIN_BRUTE, 3), "Ben's amendment: brutes at III");
        assertTrue(OneOfUs.neutral(Kind.PIGLIN, 3));
        assertTrue(OneOfUs.fireResistance(3));
    }

    @Test
    void level0_locked_grantsNothing_andOtherKindsAreNeverTouched() {
        assertFalse(OneOfUs.neutral(Kind.PIGLIN, 0));
        assertFalse(OneOfUs.fireResistance(0));
        for (int level = 0; level <= 3; level++) {
            assertFalse(OneOfUs.neutral(Kind.OTHER, level), "zombified piglins, hoglins and the rest: never");
        }
        assertTrue(OneOfUs.countsAsNear(Kind.PIGLIN) && OneOfUs.countsAsNear(Kind.PIGLIN_BRUTE));
        assertFalse(OneOfUs.countsAsNear(Kind.OTHER));
    }

    @Test
    void provokedIsTheServersState_angryAtHimOrUniversalAnger_andNothingElse() {
        assertEquals(Provoked.ANGRY_AT, OneOfUs.provoked(HIM, HIM, false));
        assertEquals(Provoked.ANGRY_AT, OneOfUs.provoked(HIM, HIM, true), "ANGRY_AT is named first");
        assertEquals(Provoked.UNIVERSAL_ANGER, OneOfUs.provoked(null, HIM, true));
        assertEquals(Provoked.UNIVERSAL_ANGER, OneOfUs.provoked(OTHER, HIM, true));
        assertEquals(Provoked.NO, OneOfUs.provoked(OTHER, HIM, false), "angry at someone else: not provoked by him");
        assertEquals(Provoked.NO, OneOfUs.provoked(null, HIM, false));
        // Mutation: the ANGRY_AT arm compares to null instead of the player -> the OTHER row reddens.
    }

    @Test
    void theStartIsRefusedOnlyForANeutralKind_unprovoked() {
        assertTrue(OneOfUs.refusesStart(Kind.PIGLIN, 1, Provoked.NO));
        assertFalse(OneOfUs.refusesStart(Kind.PIGLIN, 1, Provoked.ANGRY_AT));
        assertFalse(OneOfUs.refusesStart(Kind.PIGLIN, 1, Provoked.UNIVERSAL_ANGER));
        assertFalse(OneOfUs.refusesStart(Kind.PIGLIN_BRUTE, 2, Provoked.NO), "a brute at II is allowed");
        assertTrue(OneOfUs.refusesStart(Kind.PIGLIN_BRUTE, 3, Provoked.NO));
        assertFalse(OneOfUs.refusesStart(Kind.PIGLIN, 0, Provoked.NO), "locked: nothing refused");
    }

    @Test
    void theLinesFollowTheAmendedOrder() {
        assertEquals(List.of("Piglins are neutral"), OneOfUs.lines(1));
        assertEquals(List.of("Piglins are neutral", "Fire Resistance near Piglins"), OneOfUs.lines(2));
        assertEquals(List.of("Piglins are neutral", "Fire Resistance near Piglins", "Piglin Brutes are neutral"),
                OneOfUs.lines(3));
        assertEquals("Piglins are neutral, Fire Resistance near Piglins", OneOfUs.effectLine(2));
        assertEquals(List.of(), OneOfUs.lines(0));
    }

    @Test
    void theFirePass_addsOverNothingOrOurOwn_removesOnlyOurs_neverTouchesAPotion() {
        OneOfUs.FireAction ADD = OneOfUs.FireAction.ADD, REMOVE = OneOfUs.FireAction.REMOVE, NONE = OneOfUs.FireAction.NONE;
        assertEquals(ADD, OneOfUs.fireAction(true, false, false, 0, false), "wanted, nothing on: add");
        assertEquals(NONE, OneOfUs.fireAction(true, true, true, 215, true), "ours, still above the mark: leave it");
        assertEquals(ADD, OneOfUs.fireAction(true, true, true, 209, true), "ours, below the mark: refresh");
        assertEquals(NONE, OneOfUs.fireAction(true, true, false, 100, false), "a potion's: never touched, nothing added");
        assertEquals(REMOVE, OneOfUs.fireAction(false, true, true, 180, true), "no piglin near: ours goes");
        assertEquals(NONE, OneOfUs.fireAction(false, true, false, 3000, false), "a potion's stays when none is near");
        assertEquals(NONE, OneOfUs.fireAction(false, false, false, 0, true), "ours already gone (milk): nothing to do");
        // Mutation: REMOVE ignores `ours` -> the potion row reddens (a potion's Fire Resistance stripped).
    }

    @Test
    void theFireTimingNeverFlickersAndStaysAboveTheHudBlink() {
        int reconcilePeriod = 5;   // PlayerHealthSystem.RECONCILE_PERIOD_TICKS (paper), READ
        assertTrue(OneOfUs.FIRE_REFRESH_BELOW_TICKS - reconcilePeriod > 200, "refreshed before it nears 200 (HUD blink)");
        assertTrue(OneOfUs.FIRE_EFFECT_TICKS > OneOfUs.FIRE_REFRESH_BELOW_TICKS);
        assertEquals(16.0, OneOfUs.NEAR_RADIUS);
    }
}
