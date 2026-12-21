package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

import static io.github.butterflysmp.rpg.core.summon.SoulBond.Source.MOB;
import static io.github.butterflysmp.rpg.core.summon.SoulBond.Source.OTHER_PLAYER;
import static io.github.butterflysmp.rpg.core.summon.SoulBond.Source.SUMMON;
import static io.github.butterflysmp.rpg.core.summon.SoulBond.Source.VOID;
import static io.github.butterflysmp.rpg.core.summon.SoulBond.Source.WORLD_OR_SELF;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** SOUL BOND's pure rules (the seat's brief of 2026-12-08): S2's ride requirement, S3's reduction, S4's sort and verdict. */
class SoulBondTest {

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    // ---------------------------------------------------------------------------------------------- S3

    /** S3: x (1 - p/100), on the priced amounts the gate uses, at 0 (no bond) and I, II, III. */
    @Test
    void s3_theReductionIsOneMultiplication() {
        List<String> got = new ArrayList<>();
        for (double p : new double[] {0, 10, 20, 30}) got.add(f(SoulBond.reduced(100.0, p)));
        assertEquals(List.of("100.000", "90.000", "80.000", "70.000"), got);
        assertEquals("0.350", f(SoulBond.reduced(0.5, 30)), "a small hit at III keeps 0.7 of itself");
        assertEquals("159.750", f(SoulBond.reduced(177.5, 10)), "a large hit at I keeps 0.9 of itself");
        assertThrows(IllegalArgumentException.class, () -> SoulBond.reduced(1, -1));
        assertThrows(IllegalArgumentException.class, () -> SoulBond.reduced(1, 101));
        assertThrows(IllegalArgumentException.class, () -> SoulBond.reduced(1, Double.NaN));
    }

    // ---------------------------------------------------------------------------------------------- S4, the sort

    @Test
    void s4_theSortReadsTheVoidFirst_thenHimselfOrNobody_thenTheSide() {
        assertEquals(VOID, SoulBond.classify(true, Side.MOB, true, false), "the void tick names him, and is still the void");
        assertEquals(WORLD_OR_SELF, SoulBond.classify(false, Side.PLAYER, true, false),
                "a fall: the reroute credits the victim, whose side is PLAYER");
        assertEquals(WORLD_OR_SELF, SoulBond.classify(false, Side.MOB, false, true), "no source at all");
        assertEquals(OTHER_PLAYER, SoulBond.classify(false, Side.PLAYER, false, false));
        assertEquals(SUMMON, SoulBond.classify(false, Side.SUMMON, false, false));
        assertEquals(MOB, SoulBond.classify(false, Side.MOB, false, false));
    }

    // ---------------------------------------------------------------------------------------------- S4, the verdict

    /** S4, the whole table: seated on his own bonded summon, a mob's or the world's hit is the summon's; nothing else is. */
    @Test
    void s4_whatHisSummonTakes() {
        StringBuilder out = new StringBuilder();
        for (boolean seated : new boolean[] {true, false}) {
            for (double bond : new double[] {10, 0}) {
                for (SoulBond.Source s : SoulBond.Source.values()) {
                    out.append(seated ? "seated" : "afoot").append(' ').append((int) bond).append(' ').append(s.token())
                            .append(' ').append(SoulBond.takenBySummon(seated, bond, s, 1.0) ? "SUMMON" : "his").append('\n');
                }
            }
        }
        assertEquals("""
                seated 10 mob SUMMON
                seated 10 world_or_self SUMMON
                seated 10 other_player his
                seated 10 summon his
                seated 10 void his
                seated 0 mob his
                seated 0 world_or_self his
                seated 0 other_player his
                seated 0 summon his
                seated 0 void his
                afoot 10 mob his
                afoot 10 world_or_self his
                afoot 10 other_player his
                afoot 10 summon his
                afoot 10 void his
                afoot 0 mob his
                afoot 0 world_or_self his
                afoot 0 other_player his
                afoot 0 summon his
                afoot 0 void his
                """, out.toString());
    }

    /** S4: a heal (a non-positive figure) is never taken, even on the one cell that takes a hit. */
    @Test
    void s4_aHealOrAZeroStaysHis() {
        assertTrue(SoulBond.takenBySummon(true, 30, MOB, 0.001), "control: the cell takes a hit");
        assertFalse(SoulBond.takenBySummon(true, 30, MOB, 0.0));
        assertFalse(SoulBond.takenBySummon(true, 30, MOB, -5.0));
        assertFalse(SoulBond.takenBySummon(true, 30, MOB, Double.NaN));
    }

    // ---------------------------------------------------------------------------------------------- S1, the percent

    @Test
    void s1_theBondRidesOnTheCastsPercents() {
        SummonEnchants.AtCast at = new SummonEnchants.AtCast(0, 0, 30);
        assertTrue(at.bonded());
        assertFalse(SummonEnchants.AtCast.NONE.bonded());
        assertFalse(new SummonEnchants.AtCast(15, 60).bonded(), "Empower and Thick Skin are not a bond");
        assertThrows(IllegalArgumentException.class, () -> new SummonEnchants.AtCast(0, 0, 101));
        SummonDefinition wolf = new SummonDefinition("bone_whistle_wolf", "wolf", "{owner}'s Wolf", 160, 23,
                OptionalDouble.of(1.6), new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(),
                Optional.empty(), Optional.empty()));
        SummonStore.Summon s = SummonStore.Summon.cast(new UUID(1, 1), "bone_whistle", new UUID(1, 2), wolf, 100, "kinetic", at);
        assertEquals(30.0, s.enchants().bond(), "kept on the summon for its life");
        assertEquals("160.000 23.000", f(s.health()) + " " + f(s.damage()), "and the bond moves neither figure");
    }

    // ---------------------------------------------------------------------------------------------- S2

    /**
     * S5's READ, EXECUTED: the redirected hit lands on the summon as a MOB-side hit, and the one table already lets a mob hurt a
     * summon, so the sides guard passes it with no edit to {@code MobHostility.harms}. The control: a PLAYER-side hit on a
     * summon is refused, so the side the redirect names is what lets it through.
     */
    @Test
    void s5_theSidesTableAlreadyLetsAMobHurtASummon() {
        assertTrue(io.github.butterflysmp.rpg.core.mob.MobHostility.harms(Side.MOB, Side.SUMMON, false, false, false, null));
        assertFalse(io.github.butterflysmp.rpg.core.mob.MobHostility.refusedSummonCell(Side.MOB, Side.SUMMON));
        assertTrue(io.github.butterflysmp.rpg.core.mob.MobHostility.refusedSummonCell(Side.PLAYER, Side.SUMMON), "control");
    }

    /** S8: the two formats, whole. */
    @Test
    void s8_theTwoTraceLines() {
        UUID him = new UUID(0, 1);
        UUID body = new UUID(0, 2);
        assertEquals("RIDE bond rider=00000000-0000-0000-0000-000000000001 body=00000000-0000-0000-0000-000000000002"
                + " in=0.500 took=0.350 source=mob tick=77", SummonTrace.rideBond(him, body, 0.5, 0.35, MOB, 77));
        SummonDefinition wolf = new SummonDefinition("bone_whistle_wolf", "wolf", "{owner}'s Wolf", 160, 23,
                OptionalDouble.empty(), new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(),
                Optional.empty(), Optional.empty()));
        SummonStore.Summon s = SummonStore.Summon.cast(him, "bone_whistle", body, wolf, 100, "kinetic",
                new SummonEnchants.AtCast(0, 0, 30));
        TraceLines.assertLineThenNoItem("SUMMON bond-reduced owner=00000000-0000-0000-0000-000000000001 weapon=bone_whistle"
                + " body=00000000-0000-0000-0000-000000000002 at=1.00 2.00 3.00 percent=30 in=10.000 out=7.000 tick=5",
                SummonTrace.bondReduced(s, new io.github.butterflysmp.rpg.core.Vec3(1, 2, 3), 10.0, 7.0, 5));
    }

    /** S2: RIDE is met by a weapon whose summon can be ridden, and by nothing else; every older requirement ignores it. */
    @Test
    void s2_rideIsMetOnlyByHasRide() {
        assertTrue(EnchantRoll.Requires.RIDE.metBy(new EnchantRoll.Has(false, false, false, true, false)));
        assertFalse(EnchantRoll.Requires.RIDE.metBy(new EnchantRoll.Has(true, true, true, false, false)));
        assertTrue(EnchantRoll.Requires.RIDE.metBy(EnchantRoll.Has.EVERY));
        assertFalse(EnchantRoll.Requires.RIDE.metBy(EnchantRoll.Has.NOTHING));
        for (EnchantRoll.Requires r : List.of(EnchantRoll.Requires.RELOAD, EnchantRoll.Requires.QUIVER,
                EnchantRoll.Requires.WIELDER_HIT)) {
            assertFalse(r.metBy(new EnchantRoll.Has(false, false, false, true, false)), r + " is not met by ride alone");
        }
    }

    /** S2: read off the content: a summon cast naming a summon with a ride block. */
    @Test
    void s2_aWeaponRidesWhenOneOfItsSummonCastsNamesARideableSummon() {
        SummonDefinition.Ride ride = new SummonDefinition.Ride(6.0, 1.0, 10);
        SummonDefinition rideable = new SummonDefinition("w", "wolf", "{owner}'s Wolf", 160, 23, OptionalDouble.empty(),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(), Optional.empty(), Optional.of(ride)));
        SummonDefinition walker = new SummonDefinition("g", "wolf", "{owner}'s Wolf", 160, 23, OptionalDouble.empty(),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(), Optional.empty(), Optional.empty()));
        java.util.function.Function<String, Optional<SummonDefinition>> find =
                id -> id.equals("w") ? Optional.of(rideable) : id.equals("g") ? Optional.of(walker) : Optional.empty();
        assertTrue(SummonRide.weaponRides(List.of(new CastSpec.Summon("w")), find));
        assertFalse(SummonRide.weaponRides(List.of(new CastSpec.Summon("g")), find), "a summon with no ride block");
        assertFalse(SummonRide.weaponRides(List.of(new CastSpec.Summon("missing")), find), "a summon that is not loaded");
        assertFalse(SummonRide.weaponRides(List.of(), find), "no summon cast at all");
        assertTrue(SummonRide.weaponRides(List.of(new CastSpec.Summon("g"), new CastSpec.Summon("w")), find), "any one");
    }
}
