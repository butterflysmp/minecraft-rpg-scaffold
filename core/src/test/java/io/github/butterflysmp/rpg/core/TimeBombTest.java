package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.Decoys;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.ability.effect.RecordedDamages;
import io.github.butterflysmp.rpg.core.build.AspectApplication;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Update 7's Time Bomb (the seat's P2 to P4, 2026-12-21), executed on the fake world. */
class TimeBombTest {

    private static final double EPS = 1e-9;

    private static final CastSpec.Decoy LEVITATE = new CastSpec.Decoy(160, 1.4, 2, 24, 10, 8, null, null);

    private static AbilityDefinition levitate() {
        return new AbilityDefinition("levitate", "Levitate", "kinetic", 400, new ResourceCost("mana", 50), LEVITATE, List.of());
    }

    private static final EffectSpec.Burst BOMB = new EffectSpec.Burst(3.0,
            List.of(new EffectSpec.RecordedDamage(100, "fire")), EffectSpec.Burst.DEFAULT_NEEDS_SIGHT);

    private static AspectDefinition timeBomb(String target) {
        return new AspectDefinition("time_bomb", "Time Bomb", List.of(), target, List.of(), List.of(), List.of(), null, null,
                List.of(), List.of(BOMB));
    }

    // --- P2: the key, merged as add_on_land is ------------------------------------------------------------------------

    @Test
    void p2_addOnEndIsAppendedToTheDecoysEnd() {
        AbilityDefinition derived = AspectApplication.deriveUncached(levitate(), List.of(timeBomb("levitate")));
        CastSpec.Decoy d = assertInstanceOf(CastSpec.Decoy.class, derived.cast());
        assertEquals(List.of(BOMB), d.onEnd());
        assertEquals(160, d.durationTicks(), "the decoy's own numbers are untouched");
        assertTrue(LEVITATE.onEnd().isEmpty(), "the base is never changed");
    }

    @Test
    void p2_addOnEndOnACastThatIsNoDecoyIsRefused() {
        AbilityDefinition sunder = new AbilityDefinition("sunder", "Sunder", "kinetic", 240, new ResourceCost("mana", 30),
                new CastSpec.Dash(5, 1.1, 0.5, CastSpec.DashDirection.FACING), List.of());
        assertEquals(List.of("[time_bomb] on sunder: add_on_end matches nothing -- the target is not a decoy, so it leaves no body"),
                AspectApplication.refusals(sunder, List.of(timeBomb("sunder")), s -> true));
        assertEquals(List.of(), AspectApplication.refusals(levitate(), List.of(timeBomb("levitate")), s -> true));
    }

    // --- P4: when -------------------------------------------------------------------------------------------------------

    @Test
    void p4_onlyTheTimerAndAnEarlyEndFireIt() {
        for (Decoys.EndReason why : Decoys.EndReason.values()) {
            boolean fires = why == Decoys.EndReason.EXPIRED || why == Decoys.EndReason.BROKEN;
            assertEquals(fires, Decoys.firesOnEnd(why), why.name());
        }
        assertTrue(!Decoys.firesOnEnd(Decoys.EndReason.FAILED), "a start that threw bursts nothing");
        // RESTATED 2026-12-22 (AMENDMENT 2's C2): 6 became 7, FAILED added.
        assertEquals(7, Decoys.EndReason.values().length, "CONTROL: every end was asked");
    }

    // --- B1 (AMENDMENT 1, 2026-12-22): a BROKEN end bursts on the next tick, the timer's at once ------------------------

    @Test
    void b1_aBrokenEndBurstsOnTheNextTickAndTheTimersAtOnce() {
        assertEquals(1, Decoys.burstDelayTicks(Decoys.EndReason.BROKEN), "the body is removed first, the burst a tick later");
        assertEquals(0, Decoys.burstDelayTicks(Decoys.EndReason.EXPIRED), "before the body goes, as P4 had it");
    }

    // --- B2 (AMENDMENT 1, 2026-12-22): an on_hit or on_cast append on a decoy matches nothing ----------------------------

    @Test
    void b2_anAddOnHitOrAddOnCastOnADecoyIsRefused() {
        var onHit = new AspectDefinition("sparks", "Sparks", List.of(), "levitate",
                List.of(new EffectSpec.Damage(10, "fire")), List.of(), List.of(), null, null, List.of(), List.of());
        assertEquals(List.of("[sparks] on levitate: add_on_hit matches nothing -- the target is a decoy, so it never hits"),
                AspectApplication.refusals(levitate(), List.of(onHit), s -> true));
        var onCast = new AspectDefinition("flash", "Flash", List.of(), "levitate", List.of(),
                List.of(new EffectSpec.Visual("levitate_cast")), List.of(), null, null, List.of(), List.of());
        assertEquals(List.of("[flash] on levitate: add_on_cast matches nothing -- the target is a decoy, so the engine never casts it"),
                AspectApplication.refusals(levitate(), List.of(onCast), s -> true));
        assertEquals(List.of(), AspectApplication.refusals(levitate(), List.of(timeBomb("levitate")), s -> true), "CONTROL");
    }

    // --- P2/P3: the burst at the body, executed ---------------------------------------------------------------------

    /** What a mob 2 blocks from the body lost, and how many hits the end counted. */
    private static double[] bombAt(int ownScore, double recorded) {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(new Vec3(40, 0, 0));
        var near = new FakeWorld.Dummy(new Vec3(2, 0, 0));
        var far = new FakeWorld.Dummy(new Vec3(5, 0, 0));
        near.health = 10000;
        far.health = 10000;
        caster.ownScore = ownScore;
        caster.triggerScore = 100;
        world.entities.add(caster);
        world.entities.add(near);
        world.entities.add(far);
        int victims = new CastExecutor(world).detonateAt("levitate", caster.snapshot(),
                RecordedDamages.filled(List.of(BOMB), recorded), Vec3.ZERO);
        assertEquals(10000.0, far.health, EPS, "radius 3.0: the mob 5 blocks away is untouched");
        return new double[]{10000 - near.health, victims};
    }

    @Test
    void p3_theBurstDealsTheLargerOfTheScaledFloorAndTheSum() {
        // Ben's example at gear score 350: "body took 500, explosion deals 500; body took 200, explosion deals 350".
        assertEquals(500.0, bombAt(350, 500)[0], EPS);
        assertEquals(350.0, bombAt(350, 200)[0], EPS);
        assertEquals(100.0, bombAt(100, 0)[0], EPS);
        assertEquals(1, (int) bombAt(100, 0)[1], "one victim counted");
    }

    @Test
    void p3_aRecordedDamageThatWasNeverFilledDealsNothing() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(new Vec3(40, 0, 0));
        var near = new FakeWorld.Dummy(new Vec3(2, 0, 0));
        world.entities.add(caster);
        world.entities.add(near);
        assertEquals(0, new CastExecutor(world).detonateAt("levitate", caster.snapshot(), List.of(BOMB), Vec3.ZERO));
        assertEquals(100.0, near.health, EPS);
    }

    @Test
    void p6_theLineReadsAsTheBriefNamesIt() {
        assertEquals("TIMEBOMB player=Ben recorded=200.000 floor=350.000 dealt=350.000 victims=2",
                Decoys.timeBombLine("Ben", 200, 350, 350, 2));
        assertFalse(RecordedDamages.first(List.of(BOMB)).isEmpty());
    }
}
