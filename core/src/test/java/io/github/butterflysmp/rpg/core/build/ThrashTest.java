package io.github.butterflysmp.rpg.core.build;

import io.github.butterflysmp.rpg.core.FakeWorld;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THRASH (the seat's U5, 2026-11-29). BEN: "For Sunder, Changes the cost to 20 souls and lands with a mini explosion
 * dealing 200 Damage"; "On Top". Two DECLARED aspect fields: {@code replaceCost} and {@code addOnLand}.
 *
 * <p>Staged so nothing collides: Sunder's own burst 20 kinetic, Thrash's 200 undead, mana 100, souls 19 / 25.
 */
class ThrashTest {

    static final EffectSpec.Burst SUNDER_BURST = new EffectSpec.Burst(3.0, List.of(new EffectSpec.Damage(20, "kinetic"),
            new EffectSpec.Knockback(0.6)));
    static final EffectSpec.Burst THRASH_BURST = new EffectSpec.Burst(3.0,
            List.of(new EffectSpec.Damage(200, "undead")));

    /** sunder.yml's shape: a facing dash whose on_land is its own burst, 30 mana, 240 ticks. */
    static AbilityDefinition sunder() {
        return new AbilityDefinition("sunder", "Sunder", "kinetic", 240, new ResourceCost("mana", 30),
                new CastSpec.Dash(5, 1.1, 0.5, CastSpec.DashDirection.FACING, false, List.of(SUNDER_BURST)), List.of());
    }

    static AspectDefinition thrash() {
        return new AspectDefinition("thrash", "Thrash", List.of(), "sunder", List.of(), List.of(), List.of(), null,
                new ResourceCost("souls", 20), List.of(THRASH_BURST));
    }

    @Test
    void theDerivedSunderCostsTwentySouls_andLandsBothBursts_ownFirst() {
        AbilityDefinition d = AspectApplication.deriveUncached(sunder(), List.of(thrash()));
        assertEquals(new ResourceCost("souls", 20), d.cost(), "Ben: \"Changes the cost to 20 souls\"");
        var dash = assertInstanceOf(CastSpec.Dash.class, d.cast());
        assertEquals(List.of(SUNDER_BURST, THRASH_BURST), dash.onLand(), "Ben: \"On Top\": Sunder's own, unchanged, first");
        assertEquals(240, d.cooldownTicks(), "nothing else moved");
        assertEquals(List.of(), AspectApplication.refusals(sunder(), List.of(thrash()), s -> true));
    }

    @Test
    void withoutThrash_sunderIsItsOwn() {
        AbilityDefinition base = sunder();
        assertSame(base, AspectApplication.deriveUncached(base, List.of()));
        assertEquals(new ResourceCost("mana", 30), base.cost());
        assertEquals(List.of(SUNDER_BURST), ((CastSpec.Dash) base.cast()).onLand(), "no second burst");
    }

    // --- the cost, through the one service ---

    private static final class Rig {
        final ResourcePool pool = new ResourcePool(() -> 0L, (o, id) -> 100, (o, id) -> 0.0);
        final AbilityService service;
        final FakeWorld.Dummy caster = new FakeWorld.Dummy(Vec3.ZERO);

        Rig() {
            AbilityRegistry registry = new AbilityRegistry();
            registry.register(sunder());
            service = new AbilityService(registry, new CooldownTracker(() -> 0L), pool);
        }

        AbilityService.CastResult cast(boolean withThrash) {
            return service.cast(caster.snapshot(), "sunder", new Aim(Vec3.ZERO, new Vec3(1, 0, 0)), Set.of("sunder"),
                    def -> withThrash ? AspectApplication.deriveUncached(def, List.of(thrash())) : def);
        }

        UUID id() {
            return caster.snapshot().id();
        }
    }

    @Test
    void at19SoulsItIsRefused_andNoManaIsSpent() {
        Rig r = new Rig();
        r.pool.setCurrent(r.id(), "souls", 19);
        assertEquals(new AbilityService.CastResult.InsufficientResource("souls", 20, 19), r.cast(true));
        assertEquals(100.0, r.pool.current(r.id(), "mana"));
        assertEquals(19.0, r.pool.current(r.id(), "souls"));
    }

    @Test
    void atTwentyFiveItSpendsTwentySouls_andNoMana() {
        Rig r = new Rig();
        r.pool.setCurrent(r.id(), "souls", 25);
        assertInstanceOf(AbilityService.CastResult.Success.class, r.cast(true));
        assertEquals(5.0, r.pool.current(r.id(), "souls"));
        assertEquals(100.0, r.pool.current(r.id(), "mana"), "no mana");
    }

    @Test
    void withoutThrashItSpendsThirtyMana_andNoSouls() {
        Rig r = new Rig();
        r.pool.setCurrent(r.id(), "souls", 25);
        assertInstanceOf(AbilityService.CastResult.Success.class, r.cast(false));
        assertEquals(70.0, r.pool.current(r.id(), "mana"));
        assertEquals(25.0, r.pool.current(r.id(), "souls"));
    }

    // --- the landing: both bursts, the 200 ordinary ability damage with the cast's one crit ---

    @Test
    void theLandingDealsSundersOwnAndTheTwoHundred_withTheCastsCrit() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.player = true;
        caster.critMultiplier = 2.0;
        world.entities.add(caster);
        var zombie = new FakeWorld.Dummy(new Vec3(1, 0, 0));
        zombie.health = 10000;
        world.entities.add(zombie);
        var cow = new FakeWorld.Dummy(new Vec3(0, 0, 1));
        cow.health = 10000;
        cow.passive = true;
        world.entities.add(cow);
        AbilityDefinition d = AspectApplication.deriveUncached(sunder(), List.of(thrash()));
        new CastExecutor(world).execute(new AbilityService.CastResult.Success(d, caster.snapshot(),
                new Aim(Vec3.ZERO, new Vec3(1, 0, 0)), false));
        caster.landingHook.landed(Vec3.ZERO, Touchdown.LANDED);
        assertEquals(10000 - 40 - 400, zombie.health, 1e-9, "Sunder's 20 x 2 and Thrash's 200 x 2, one roll");
        assertEquals(10000, cow.health, 1e-9, "U1: both bursts spare a passive body");
        assertEquals(2, zombie.damageCalls, "two bursts, one hit each");
    }

    // --- refusals: what the two fields need ---

    @Test
    void anOnLandAppendNeedsADash_andACostOfAllIsNotAReplacement() {
        AbilityDefinition notADash = new AbilityDefinition("x", "x", "fire", 40, new ResourceCost("mana", 10),
                new CastSpec.Self(), List.of(new EffectSpec.Damage(5, "fire")));
        AspectDefinition onLand = new AspectDefinition("a", "a", List.of(), "x", List.of(), List.of(), List.of(), null,
                null, List.of(THRASH_BURST));
        List<String> refusals = AspectApplication.refusals(notADash, List.of(onLand), s -> true);
        assertEquals(1, refusals.size(), refusals.toString());
        assertTrue(refusals.get(0).contains("add_on_land matches nothing"), refusals.get(0));

        assertThrows(IllegalArgumentException.class, () -> new AspectDefinition("b", "b", List.of(), "x", List.of(),
                List.of(), List.of(), null, ResourceCost.allOf("souls"), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new AspectDefinition("c", "c", List.of(), "x", List.of(),
                List.of(), List.of(new NumberChange(AspectField.COST, 5, 0)), null, new ResourceCost("souls", 20),
                List.of()), "a replacement beside a cost modify");
    }

    @Test
    void twoReplacementsCannotBothStand() {
        AspectDefinition other = new AspectDefinition("other", "o", List.of(), "sunder", List.of(), List.of(), List.of(),
                null, new ResourceCost("mana", 5), List.of());
        List<String> refusals = AspectApplication.refusals(sunder(), List.of(thrash(), other), s -> true);
        assertTrue(refusals.stream().anyMatch(r -> r.contains("replace_cost is set by more than one aspect")),
                refusals.toString());
    }

    @Test
    void theBuildScreenShowsTheChangedCost() {
        AbilityDefinition base = sunder();
        AbilityDefinition d = AspectApplication.deriveUncached(base, List.of(thrash()));
        assertEquals(new AspectLore.Line("Cost", "20 souls", "30"), AspectLore.lines(base, d).get(0),
                "the derived cost, the base beside it");
    }
}
