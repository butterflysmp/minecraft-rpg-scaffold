package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.core.mob.MobDamagePricing;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Update 7's Levitate (the seat's O3 to O9, 2026-12-21): the decoy's pure decisions, executed. */
class DecoysTest {

    private static final int TICKS = 160;   // levitate.yml's duration_ticks (BEN: "8s")

    // --- O4: the effects, and the overlap with a Blink ---------------------------------------------------------------

    @Test
    void oursIsAppliedOverNothingAndRemovedAtTheEnd() {
        Decoys.AtStart s = Decoys.atStart(TICKS, 0, Optional.empty());
        assertTrue(s.apply());
        Blinks.InvisibilityAtEnd e = Decoys.atEnd(TICKS, 0, s, 160, Optional.of(Decoys.ours(0, 0)), 0);
        assertEquals(Blinks.EndAction.REMOVE, e.action());
    }

    @Test
    void aLongerOneHeAlreadyHasIsNeverTouched() {
        Decoys.AtStart s = Decoys.atStart(TICKS, 0, Optional.of(new Blinks.Effect(Blinks.Effect.INFINITE, 0, false, true, true)));
        assertFalse(s.apply());
        assertEquals(Blinks.EndAction.NOTHING,
                Decoys.atEnd(TICKS, 0, s, 40, Optional.of(new Blinks.Effect(Blinks.Effect.INFINITE, 0, false, true, true)), 0).action());
    }

    @Test
    void aWeakerJumpBoostIsReplacedEvenWhenLonger() {
        // Jump Boost I (amplifier 0) for 1000 ticks against ours, Jump Boost II (amplifier 1) for 160: ours goes on.
        Decoys.AtStart s = Decoys.atStart(TICKS, 1, Optional.of(new Blinks.Effect(1000, 0, false, true, true)));
        assertTrue(s.apply());
        // At the end, ours removed and his given back with what is left: 1000 - 160.
        Blinks.InvisibilityAtEnd e = Decoys.atEnd(TICKS, 1, s, 160, Optional.of(Decoys.ours(0, 1)), 0);
        assertEquals(Blinks.EndAction.REMOVE_AND_RESTORE, e.action());
        assertEquals(840, e.restore().get().durationTicks());
        assertEquals(0, e.restore().get().amplifier());
    }

    @Test
    void aBlinkThatAppliedNoneOfItsOwnIsGivenBackItsRemainingTicks() {
        // Levitate at tick 0 (160 ticks). A Blink at tick 100 lasting 100 finds ours (60 left) shorter and applies its own:
        // covered by the Blink's rule. Here the other case: a Blink at tick 50 lasting 100 finds ours (110 left) long
        // enough, applies none, and still runs to tick 150 when ours ends at... it cannot: ours ends at 160 > 150. So the
        // case that needs giving back is Levitate BROKEN early: at tick 60, the Blink (to 150) needs 90 more ticks.
        Decoys.AtStart s = Decoys.atStart(TICKS, 0, Optional.empty());
        Blinks.InvisibilityAtEnd e = Decoys.atEnd(TICKS, 0, s, 60, Optional.of(Decoys.ours(100, 0)), 90);
        assertEquals(Blinks.EndAction.REMOVE_AND_RESTORE, e.action());
        assertEquals(90, e.restore().get().durationTicks());
    }

    @Test
    void aBlinksOwnEffectAppliedOverOursIsLeftAlone() {
        // The Blink replaced ours with its own, longer than ours had left: not ours, so nothing is removed.
        Decoys.AtStart s = Decoys.atStart(TICKS, 0, Optional.empty());
        assertEquals(Blinks.EndAction.NOTHING,
                Decoys.atEnd(TICKS, 0, s, 150, Optional.of(new Blinks.Effect(80, 0, false, false, true)), 80).action());
    }

    @Test
    void theBlinksOwnEndLeavesOursWhenOursIsLonger() {
        // The Blink's rule, as shipped: a Blink applied at tick 100 of ours over a Blink-effect... the reverse case: ours
        // applied over a running Blink's 60 ticks; at the Blink's end (elapsed 60 of its 100) ours, with 100 left, is not
        // the Blink's, so the Blink's end removes nothing.
        Blinks.InvisibilityAtBlink blinkStart = new Blinks.InvisibilityAtBlink(true, Optional.empty());
        assertEquals(Blinks.EndAction.NOTHING,
                Blinks.invisibilityAtEnd(100, blinkStart, 60, Optional.of(Decoys.ours(100, 0))).action());
    }

    @Test
    void jumpBoostLevelTwoIsAmplifierOne() {
        assertEquals(1, Decoys.jumpAmplifier(2));
        assertEquals(-1, Decoys.jumpAmplifier(0));
    }

    // --- O8 -----------------------------------------------------------------------------------------------------------

    @Test
    void onlyASummonerWeaponsTriggerSparesIt() {
        assertFalse(Decoys.endsOnCast(true, WeaponClass.SUMMONER));
        assertTrue(Decoys.endsOnCast(true, WeaponClass.MELEE));
        assertTrue(Decoys.endsOnCast(true, null));
        // A stone's cast ends it whatever is in hand.
        assertTrue(Decoys.endsOnCast(false, WeaponClass.SUMMONER));
        assertTrue(Decoys.endsOnCast(false, null));
    }

    @Test
    void aLandedHitEndsItUnlessMadeWithASummonerWeapon() {
        assertFalse(Decoys.endsOnHit(WeaponClass.SUMMONER));
        assertTrue(Decoys.endsOnHit(WeaponClass.MELEE));
        assertTrue(Decoys.endsOnHit(null));   // a bare hand
    }

    // --- O5 -----------------------------------------------------------------------------------------------------------

    @Test
    void anOrdinaryMobIsRefusedHimABossIsNot() {
        assertTrue(Decoys.refuses(true, false));
        assertFalse(Decoys.refuses(true, true));
        assertFalse(Decoys.refuses(false, false));
    }

    // --- O6 -----------------------------------------------------------------------------------------------------------

    private static Decoys.Near near(MobHostility.Side side, boolean hostile, boolean ours, boolean boss, boolean refused,
                                    double dist, Decoys.Holds holds) {
        return new Decoys.Near(side, hostile, ours, boss, refused, dist * dist, holds);
    }

    @Test
    void anOrdinaryHostileMobInRangeIsLured() {
        assertTrue(Decoys.lures(near(MobHostility.Side.MOB, true, false, false, false, 24.0, Decoys.Holds.NOTHING), 24));
        assertTrue(Decoys.lures(near(MobHostility.Side.MOB, true, false, false, false, 3.0, Decoys.Holds.CASTER), 24));
        assertTrue(Decoys.lures(near(MobHostility.Side.MOB, false, true, false, false, 3.0, Decoys.Holds.NOTHING), 24));
        assertTrue(Decoys.lures(near(MobHostility.Side.MOB, true, false, false, false, 3.0, Decoys.Holds.BODY), 24));
        // a neutral one he angered
        assertTrue(Decoys.lures(near(MobHostility.Side.MOB, false, false, false, false, 3.0, Decoys.Holds.CASTER), 24));
    }

    @Test
    void aBossASummonAPassiveAnimalAFarOneAndARefusedOneAreNot() {
        assertFalse(Decoys.lures(near(MobHostility.Side.MOB, true, true, true, false, 3.0, Decoys.Holds.CASTER), 24));
        assertFalse(Decoys.lures(near(MobHostility.Side.SUMMON, true, false, false, false, 3.0, Decoys.Holds.NOTHING), 24));
        assertFalse(Decoys.lures(near(MobHostility.Side.PLAYER, false, false, false, false, 3.0, Decoys.Holds.NOTHING), 24));
        assertFalse(Decoys.lures(near(MobHostility.Side.MOB, false, false, false, false, 3.0, Decoys.Holds.NOTHING), 24));
        assertFalse(Decoys.lures(near(MobHostility.Side.MOB, true, false, false, false, 24.01, Decoys.Holds.NOTHING), 24));
        assertFalse(Decoys.lures(near(MobHostility.Side.MOB, true, false, false, true, 3.0, Decoys.Holds.NOTHING), 24));
        assertFalse(Decoys.lures(near(MobHostility.Side.MOB, true, false, false, false, 3.0, Decoys.Holds.OTHER), 24));
    }

    // --- O7: what a hit records -----------------------------------------------------------------------------------------

    @Test
    void aMobsMeleeRecordsItsSeededAttackAndAnythingElseItsMobPrice() {
        Optional<MobDamagePricing.Resolved> gs100 = MobDamagePricing.resolve(
                new MobDamagePricing.MobFacts(false, true, java.util.OptionalInt.of(100)), null, false);
        assertEquals(15.0, Decoys.recorded(Decoys.Hitter.MOB, true, 15.0, 3.0, gs100));
        assertEquals(MobDamagePricing.price(4.0, gs100.get()), Decoys.recorded(Decoys.Hitter.MOB, false, 99, 4.0, gs100));
    }

    @Test
    void aPlayersASummonsAndTheWorldsHitRecordNothing() {
        Optional<MobDamagePricing.Resolved> gs100 = MobDamagePricing.resolve(
                new MobDamagePricing.MobFacts(false, true, java.util.OptionalInt.of(100)), null, false);
        assertEquals(0.0, Decoys.recorded(Decoys.Hitter.PLAYER, true, 15.0, 3.0, gs100));
        assertEquals(0.0, Decoys.recorded(Decoys.Hitter.SUMMON, true, 15.0, 3.0, gs100));
        assertEquals(0.0, Decoys.recorded(Decoys.Hitter.NONE, false, 15.0, 3.0, Optional.empty()));
        assertEquals(0.0, Decoys.recorded(Decoys.Hitter.MOB, true, Double.NaN, 3.0, gs100));
        assertEquals(0.0, Decoys.recorded(Decoys.Hitter.MOB, false, 0, 3.0, Optional.empty()));
    }

    /**
     * THE THREE PRICED VALUES the brief asks for (O7), EXECUTED through the shipped pricing. Their vanilla inputs are named:
     * a vanilla zombie's ATTACK_DAMAGE attribute is 3.0 (vanilla's Zombie.createAttributes), in the overworld at gear score
     * 100 (DimensionGearScore), not one of ours; a skeleton's arrow arriving with an event amount of 3.0 (an assumed vanilla
     * amount: an arrow's is speed-dependent), overworld, gear score 100; and a wave mob (one of ours, custom) whose
     * attribute is 3.0 at the fight's gear score 350.
     */
    @Test
    void theThreePricedValues() {
        double zombie = MobScaling.attackDamage(3.0, false, true, 100);
        Optional<MobDamagePricing.Resolved> skeleton = MobDamagePricing.resolve(
                new MobDamagePricing.MobFacts(false, true, java.util.OptionalInt.of(100)),
                new MobDamagePricing.MobFacts(false, true, java.util.OptionalInt.of(100)), false);
        double arrow = Decoys.recorded(Decoys.Hitter.MOB, false, 0, 3.0, skeleton);
        double wave = MobScaling.attackDamage(3.0, true, true, 350);
        System.out.println("PRICED zombie_melee=" + zombie + " skeleton_arrow=" + arrow + " wave_melee_gs350=" + wave);
        assertEquals(15.0, Decoys.recorded(Decoys.Hitter.MOB, true, zombie, 3.0, Optional.empty()));
        assertEquals(15.0, arrow);
        // EXECUTED 2026-12-21: 10.5 (a custom mob's attack is its authored value x GS/100, no x5); the first prediction,
        // 52.5, assumed the x5 and was wrong, which is why these are read and not reasoned.
        assertEquals(10.5, Decoys.recorded(Decoys.Hitter.MOB, true, wave, 3.0, Optional.empty()));
    }

    // --- CastSpec.Decoy -----------------------------------------------------------------------------------------------

    @Test
    void aDecoyRefusesABadNumberByName() {
        new CastSpec.Decoy(160, 1.4, 2, 24, 10, 8, null, null);
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Decoy(0, 1.4, 2, 24, 10, 8, null, null));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Decoy(160, -1, 2, 24, 10, 8, null, null));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Decoy(160, 1.4, -1, 24, 10, 8, null, null));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Decoy(160, 1.4, 2, 0, 10, 8, null, null));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Decoy(160, 1.4, 2, 24, 0, 8, null, null));
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.Decoy(160, 1.4, 2, 24, 10, -1, null, null));   // A5
    }

    // --- O3: one per player ---------------------------------------------------------------------------------------------

    @Test
    void oneDecoyPerPlayerEndedOnceAndItsBodyKnown() {
        DecoyStates states = new DecoyStates();
        UUID him = UUID.randomUUID();
        UUID body = UUID.randomUUID();
        CastSpec.Decoy spec = new CastSpec.Decoy(160, 1.4, 2, 24, 10, 8, null, null);
        Decoys.AtStart none = Decoys.atStart(160, 0, Optional.empty());
        assertTrue(states.begin(him, new DecoyStates.State(10, 170, body, "world", spec, none, none, () -> 0L)));
        assertFalse(states.begin(him, new DecoyStates.State(11, 171, UUID.randomUUID(), "world", spec, none, none, () -> 0L)));
        assertEquals(Optional.of(him), states.ownerOf(body));
        assertTrue(states.endIfStarted(him, 11).isEmpty());        // not that one
        // RESTATED 2026-12-22 (AMENDMENT 3's D1; A7's tick-stamped add is withdrawn): a mob's melee of 15 records 15; a
        // negative and a NaN melee price record nothing. The same three values as before.
        states.state(him).get().tally().record(Decoys.Hitter.MOB, true, 15.0, 3.0, Optional.empty());
        states.state(him).get().tally().record(Decoys.Hitter.MOB, true, -3.0, 3.0, Optional.empty());        // no hit
        states.state(him).get().tally().record(Decoys.Hitter.MOB, true, Double.NaN, 3.0, Optional.empty());  // no hit
        DecoyStates.State ended = states.end(him).get();
        assertEquals(1, ended.tally().hits());
        assertEquals(15.0, ended.tally().sum());
        assertTrue(states.end(him).isEmpty());
        assertTrue(states.ownerOf(body).isEmpty());
    }

    @Test
    void theLinesReadAsTheBriefNamesThem() {
        UUID body = new UUID(0, 1);
        assertEquals("LEVITATE start player=Ben body=00000000-0000-0000-0000-000000000001 ends_tick=170",
                Decoys.startLine("Ben", body, 170));
        assertEquals("LEVITATE end player=Ben why=expired hits=2 recorded=30.000",
                Decoys.endLine("Ben", Decoys.EndReason.EXPIRED, 2, 30.0));
        assertEquals("LEVITATE lure player=Ben mobs=3", Decoys.lureLine("Ben", 3));
        assertEquals("LEVITATE hit player=Ben by=zombie amount=15.000", Decoys.hitLine("Ben", "zombie", 15.0));
    }
}
