package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.ability.Decoys;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE BEEHIVE'S HIVE (the seat's brief of 2026-12-22, H2 to H7), executed over whole grids. Ben: "It drops a stationary bee
 * hive that lasts for 30s", "The bee hive had health and attracts enemies", "250".
 */
class SummonHiveTest {

    static final SummonDefinition.Hive HIVE = new SummonDefinition.Hive(600, 24, 10, 8, "bee_nest");

    static SummonDefinition hiveDef() {
        return new SummonDefinition("beehive_hive", "pig", "{owner}'s Hive", 250, 0, OptionalDouble.empty(), HIVE, true);
    }

    /** H4: it stands for elapsed 0 to 599 and ends at 600, the first tick it no longer stands. */
    @Test
    void theHiveEndsAtExactlyItsLife_overTheWholeGrid() {
        List<Long> ends = new ArrayList<>();
        for (long t = 0; t <= 700; t++) if (SummonHive.expired(t, HIVE.lifeTicks())) ends.add(t);
        assertEquals(600L, ends.getFirst(), "the first expired tick");
        assertEquals(101, ends.size(), "600 to 700 inclusive");
        assertFalse(SummonHive.expired(599, 600));
        assertTrue(SummonHive.expired(600, 600));
    }

    /** H6: a pass at the cast and every 10 ticks after; never before the cast. */
    @Test
    void lurePassesFallOnTheCastAndEveryPeriod() {
        List<Long> passes = new ArrayList<>();
        for (long t = -5; t < 600; t++) if (SummonHive.lurePass(t, HIVE.lurePeriodTicks())) passes.add(t);
        assertEquals(60, passes.size(), "0, 10, ..., 590");
        assertEquals(0L, passes.getFirst());
        assertEquals(590L, passes.getLast());
        for (long p : passes) assertEquals(0, p % 10);
    }

    private static Decoys.Near near(MobHostility.Side side, boolean hostile, boolean boss, boolean refused, double d,
                                    Decoys.Holds holds) {
        return new Decoys.Near(side, hostile, false, boss, refused, d * d, holds);
    }

    /**
     * H6: WHO IS LURED, every combination of the inputs that decide it: an ordinary hostile mob holding nothing, the owner
     * or the hive is lured within the radius; one holding anything else (a bee, another player) is not; a boss never; a
     * refused mob never; a summon never; a passive animal only if it already holds the owner or the hive.
     */
    @Test
    void whoIsLured_theWholeGrid() {
        int lured = 0, cells = 0;
        for (MobHostility.Side side : MobHostility.Side.values()) {
            for (boolean hostile : new boolean[] {false, true}) {
                for (boolean boss : new boolean[] {false, true}) {
                    for (boolean refused : new boolean[] {false, true}) {
                        for (double d : new double[] {0, 23.9, 24, 24.1}) {
                            for (Decoys.Holds holds : Decoys.Holds.values()) {
                                cells++;
                                boolean expect = side == MobHostility.Side.MOB && !boss && !refused && d <= 24
                                        && holds != Decoys.Holds.OTHER
                                        && (hostile || holds == Decoys.Holds.CASTER || holds == Decoys.Holds.BODY);
                                boolean got = SummonHive.lures(near(side, hostile, boss, refused, d, holds), HIVE.lureRadius());
                                assertEquals(expect, got, side + " hostile=" + hostile + " boss=" + boss + " refused="
                                        + refused + " d=" + d + " holds=" + holds);
                                if (got) lured++;
                            }
                        }
                    }
                }
            }
        }
        assertEquals(3 * 2 * 2 * 2 * 4 * 4, cells);
        // MOB, not boss, not refused, d in {0, 23.9, 24}: hostile -> NOTHING, CASTER, BODY (3); passive -> CASTER, BODY (2).
        assertEquals(3 * (3 + 2), lured);
        assertFalse(SummonHive.lures(near(MobHostility.Side.MOB, true, true, false, 1, Decoys.Holds.NOTHING), 24),
                "the dragon and the Mage are never fooled");
    }

    @Test
    void holdsReadsTheTargetAgainstTheOwnerAndTheHive() {
        UUID owner = new UUID(0, 1), hive = new UUID(0, 2), bee = new UUID(0, 3);
        assertEquals(Decoys.Holds.NOTHING, SummonHive.holds(null, owner, hive));
        assertEquals(Decoys.Holds.CASTER, SummonHive.holds(owner, owner, hive));
        assertEquals(Decoys.Holds.BODY, SummonHive.holds(hive, owner, hive));
        assertEquals(Decoys.Holds.OTHER, SummonHive.holds(bee, owner, hive), "a mob holding a bee or another summon");
    }

    /** H5: 250 at score 100, scaled exactly as every summon's health is; the hive deals nothing. */
    @Test
    void theHivesHealthScalesWithTheScore_andItDealsNothing() {
        assertEquals(250.0, SummonStore.Summon.cast(new UUID(0, 1), "beehive", new UUID(0, 2), hiveDef(), 100, "nature").health());
        assertEquals(875.0, SummonStore.Summon.cast(new UUID(0, 1), "beehive", new UUID(0, 2), hiveDef(), 350, "nature").health());
        assertEquals(0.0, SummonStore.Summon.cast(new UUID(0, 1), "beehive", new UUID(0, 2), hiveDef(), 350, "nature").damage());
        assertEquals(300.0, SummonStore.Summon.cast(new UUID(0, 1), "beehive", new UUID(0, 2), hiveDef(), 100, "nature",
                new SummonEnchants.AtCast(0, 20)).health(), "Thick Skin raises the hive's health (B8)");
    }

    @Test
    void aHiveWithDamage_orAnyOtherKindWithNone_isRefused() {
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition("h", "pig", "h", 250, 5,
                OptionalDouble.empty(), HIVE, false));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition("w", "wolf", "w", 160, 0,
                8, 30, 72, 48, 40, 100));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Hive(0, 24, 10, 8, "bee_nest"));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Hive(600, 24, 0, 8, "bee_nest"));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Hive(600, 24, 10, -1, "bee_nest"));
        assertThrows(IllegalArgumentException.class, () -> new SummonDefinition.Hive(600, 24, 10, 8, " "));
        assertThrows(IllegalStateException.class, () -> new SummonDefinition("w", "wolf", "w", 160, 23,
                8, 30, 72, 48, 40, 100).hive());
    }

    /** H9: the tooltip's hive lines, worked out by the cast for the item's score. */
    @Test
    void theHivesStatLines() {
        var rows = io.github.butterflysmp.rpg.core.weapon.SummonLoreLines.stats(hiveDef(), 100, SummonEnchants.AtCast.NONE);
        assertEquals(List.of("Hive Health: 250", "Hive Duration: 30s"),
                rows.stream().map(r -> r.label() + r.value()).toList());
        var scored = io.github.butterflysmp.rpg.core.weapon.SummonLoreLines.stats(hiveDef(), 350, SummonEnchants.AtCast.NONE);
        assertEquals("875", scored.getFirst().value());
    }

    /** H7: the hive IS a summon for the cap: it takes his one slot, and another weapon's cast is refused. */
    @Test
    void theHiveTakesTheSlot() {
        UUID hiveBody = new UUID(0, 9);
        List<SummonCap.Live> live = List.of(new SummonCap.Live("beehive", "item-a", hiveBody));
        assertEquals(SummonCap.Verdict.REFUSED_FULL,
                SummonCap.decide("bone_whistle", "item-w", live, java.util.OptionalInt.of(1)).verdict());
        SummonCap.Decision recast = SummonCap.decide("beehive", "item-a", live, java.util.OptionalInt.of(1));
        assertEquals(SummonCap.Verdict.REPLACE, recast.verdict(), "a recast from the same item replaces it");
        assertEquals(java.util.Optional.of(hiveBody), recast.replaces());
    }
}
