package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** B1 (the seat, 2026-11-25): the set bonus entry, its refusals, and its ONE unit conversion. */
class ArmorSetBonusTest {

    @Test
    void healthRegenIsAuthoredPerFiveSecondsAndReachesTheEnginePerSecond() {
        // Ben: "+2 regen (this is to the every 5s number)". 1 per 5 s (0.2/s, the base) becomes 3 per 5 s (0.6/s).
        assertEquals(0.4, new ArmorSetBonus(ArmorSetBonus.Type.HEALTH_REGEN, 2).engineValue(), 1e-12);
        // Mutation: drop the division -> 2.0 -> reddens.
    }

    @Test
    void everyOtherTypeIsAuthoredInTheEnginesUnit() {
        assertEquals(2.0, new ArmorSetBonus(ArmorSetBonus.Type.MANA_REGEN, 2).engineValue());
        assertEquals(1.0, new ArmorSetBonus(ArmorSetBonus.Type.MAX_SUMMONS, 1).engineValue());
        assertEquals(100.0, new ArmorSetBonus(ArmorSetBonus.Type.MAX_HEALTH, 100).engineValue());
        assertEquals(40.0, new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 40).engineValue());
    }

    @Test
    void zeroAndNonFiniteValuesAreRefused() {
        for (double bad : new double[] {0.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, bad),
                    "value " + bad);
        }
    }

    @Test
    void aFractionalSummonIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new ArmorSetBonus(ArmorSetBonus.Type.MAX_SUMMONS, 1.5));
    }

    @Test
    void tokensAreTheLowerCaseNamesAndAnUnknownOneIsNull() {
        assertEquals(ArmorSetBonus.Type.HEALTH_REGEN, ArmorSetBonus.Type.fromToken("health_regen"));
        assertEquals(ArmorSetBonus.Type.MAX_SUMMONS, ArmorSetBonus.Type.fromToken("MAX_SUMMONS"));
        assertEquals(ArmorSetBonus.Type.QUIVER_SIZE_PERCENT, ArmorSetBonus.Type.fromToken("quiver_size_percent"),
                "Q3, 2026-11-25: a type (it was STOPPED, refused as unknown, before the quiver stat had a percent term)");
        assertNull(ArmorSetBonus.Type.fromToken("regen"));
        assertNull(ArmorSetBonus.Type.fromToken(null));
    }

    // ---- A3 (2026-12-03): the STRIKE kind ----

    static ArmorStrike strike() {
        return new ArmorStrike(8, 80, 300, "wither", 5, 8, 200, "bolt", "sound");
    }

    @Test
    void aStrikeEntryCarriesItsTermsItsDamageAsValueAndOnlyAStrikeDoes() {
        ArmorSetBonus s = ArmorSetBonus.strike(strike(), 2);
        org.junit.jupiter.api.Assertions.assertEquals(ArmorSetBonus.Type.STRIKE, s.type());
        org.junit.jupiter.api.Assertions.assertEquals(80, s.value(), 1e-12);
        org.junit.jupiter.api.Assertions.assertEquals(2, s.pieces());
        org.junit.jupiter.api.Assertions.assertEquals(java.util.Optional.of(strike()), s.strike());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ArmorSetBonus(ArmorSetBonus.Type.STRIKE, 80, 2), "a strike with no terms");
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 80, 2, java.util.Optional.of(strike())),
                "a stat with strike terms");
        org.junit.jupiter.api.Assertions.assertEquals(ArmorSetBonus.Type.STRIKE, ArmorSetBonus.Type.fromToken("strike"));
    }

    /** V2 (the Voidren set, 2026-12-19): a summon entry carries its terms, value 1, and only a summon entry does. */
    @Test
    void aSummonEntryCarriesItsTermsAndOnlyASummonEntryDoes() {
        ArmorSummon terms = new ArmorSummon("eye", "void", "Eye: beams", false);
        ArmorSetBonus s = ArmorSetBonus.summon(terms, 4);
        org.junit.jupiter.api.Assertions.assertEquals(ArmorSetBonus.Type.SUMMON, s.type());
        org.junit.jupiter.api.Assertions.assertEquals(1, s.value(), 0.0);
        org.junit.jupiter.api.Assertions.assertEquals(4, s.pieces());
        org.junit.jupiter.api.Assertions.assertEquals(java.util.Optional.of(terms), s.summon());
        org.junit.jupiter.api.Assertions.assertEquals(java.util.Optional.empty(), s.strike());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ArmorSetBonus(ArmorSetBonus.Type.SUMMON, 1, 4), "a summon entry with no terms");
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 1, 4, java.util.Optional.empty(),
                        java.util.Optional.of(terms)), "a stat with summon terms");
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new ArmorSetBonus(ArmorSetBonus.Type.STRIKE, 80, 4, java.util.Optional.of(strike()),
                        java.util.Optional.of(terms)), "a strike with summon terms");
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> ArmorSetBonus.summon(terms, 5), "pieces is still 1 to 4");
        org.junit.jupiter.api.Assertions.assertEquals(ArmorSetBonus.Type.SUMMON, ArmorSetBonus.Type.fromToken("summon"));
        for (Runnable bad : new Runnable[] {
                () -> new ArmorSummon(" ", "void", "d", false),
                () -> new ArmorSummon("eye", null, "d", false),
                () -> new ArmorSummon("eye", "void", "", false)}) {
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, bad::run);
        }
        // V3: the tooltip line is the entry's own description, and it is no stat and no max_summons grant.
        org.junit.jupiter.api.Assertions.assertEquals("Eye: beams", ArmorLoreLines.setBonusLine(s));
        ArmorSetContributions c = ArmorSetContributions.of(java.util.List.of(
                new ArmorSetDecision.ActiveSet("v", 4, java.util.List.of(s))));
        org.junit.jupiter.api.Assertions.assertEquals(0, c.maxSummons());
        org.junit.jupiter.api.Assertions.assertEquals(java.util.Map.of(), c.byStat());
    }

    @Test
    void aStrikeRefusesEveryOutOfRangeTerm() {
        Runnable[] bad = {
                () -> new ArmorStrike(0, 80, 300, "wither", 5, 8, 200, "b", "s"),
                () -> new ArmorStrike(Double.NaN, 80, 300, "wither", 5, 8, 200, "b", "s"),
                () -> new ArmorStrike(8, 0, 300, "wither", 5, 8, 200, "b", "s"),
                () -> new ArmorStrike(8, 80, 0, "wither", 5, 8, 200, "b", "s"),
                () -> new ArmorStrike(8, 80, 300, " ", 5, 8, 200, "b", "s"),
                () -> new ArmorStrike(8, 80, 300, "wither", 0, 8, 200, "b", "s"),
                () -> new ArmorStrike(8, 80, 300, "wither", 5, Double.POSITIVE_INFINITY, 200, "b", "s"),
                () -> new ArmorStrike(8, 80, 300, "wither", 5, 8, -1, "b", "s"),
                () -> new ArmorStrike(8, 80, 300, "wither", 5, 8, 200, "", "s"),
                () -> new ArmorStrike(8, 80, 300, "wither", 5, 8, 200, "b", null),
        };
        for (int i = 0; i < bad.length; i++) {
            Runnable r = bad[i];
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, r::run, "row " + i);
        }
        // POSITIVE CONTROL: the edge values that are legal (a hit memory of 0).
        new ArmorStrike(8, 80, 1, "wither", 1, 8, 0, "b", "s");
    }

    @Test
    void aStrikeIsNoStatSourceAndTheStatBesideItStillAdds() {
        var c = ArmorSetContributions.of(java.util.Optional.of(new ArmorSetDecision.ActiveSet("t", 4, java.util.List.of(
                ArmorSetBonus.strike(strike(), 4), new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 5)))));
        org.junit.jupiter.api.Assertions.assertEquals(java.util.Map.of("armorset:t", 5.0),
                c.sources(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.DEFENSE));
        org.junit.jupiter.api.Assertions.assertEquals(0, c.maxSummons(), "the strike's value is not counted as summons");
    }

    @Test
    void aCountOutsideOneToFourIsRefused() {
        for (int bad : new int[] {0, 5, -1}) {
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                    () -> new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 5, bad), "pieces " + bad);
        }
        for (int good = 1; good <= 4; good++) {
            org.junit.jupiter.api.Assertions.assertEquals(good, new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 5, good).pieces());
        }
    }
}
