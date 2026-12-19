package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.weapon.PounceArc;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * THE POUNCE'S LANDING (the Skreel Spear, K2, 2026-12-18), run through the engine exactly as the Paper side runs it:
 * {@code new CastExecutor(world).onPulseHit(push).blastAt(landing, feet)}. The landing is the PULSE path, so it SPARES every
 * player (whatever his mode), every summon and every passive body, and the caster by his id; a hostile mob within the
 * radius takes the trigger's 40 and the Skreel's push.
 */
class PounceLandingTest {

    static final CastSpec.Pounce SPEC = new CastSpec.Pounce(20, 12, 1.2, 3.0, 0.7, 0.4, null, 0, null, null, null, null);
    static final AbilityDefinition TRIGGER = new AbilityDefinition("skreel_spear/sneak_charge", "Pounce", "kinetic", 120,
            new ResourceCost("strength", 10), SPEC, List.of(new EffectSpec.Damage(40, "kinetic")));

    private static FakeWorld.Dummy body(FakeWorld world, double x, double y, double z) {
        var d = new FakeWorld.Dummy(new Vec3(x, y, z));
        d.health = 1000;
        world.entities.add(d);
        return d;
    }

    private static void land(FakeWorld world, FakeWorld.Dummy him, Vec3 feet) {
        new CastExecutor(world)
                .onPulseHit((struck, origin) -> {
                    Vec3 push = PounceArc.push(origin, struck.state().position(), SPEC);
                    struck.handle().applyKnockback(push, push.length());
                })
                .blastAt(new AbilityService.CastResult.Success(PounceArc.landingAbility(TRIGGER, SPEC), him.snapshot(),
                        new Aim(him.position(), him.facing), true), feet);
        world.advanceTicks(5);
    }

    /**
     * THE LARGEST DAMAGE THIS ABILITY DEALS TO A PLAYER IS NONE: another player 1 block from his feet, at the centre itself,
     * and a summon and a passive body beside him take nothing and are not pushed; a hostile 2 away takes 40 and the Skreel's
     * push, one 3.1 away nothing. Forces red: the landing on the path that lands on players (BURST).
     */
    @Test
    void theLandingSparesEveryPlayerSummonAndPassiveBody_aHostileIsStruckAndPushed() {
        var world = new FakeWorld();
        var him = body(world, 0, 64, 0);
        him.player = true;
        var otherPlayer = body(world, 1, 64, 0);
        otherPlayer.player = true;
        var atCentre = body(world, 0, 64, 0.01);
        atCentre.player = true;
        var summon = body(world, 0, 64, 1);
        summon.summon = true;
        var cow = body(world, -1, 64, 0);
        cow.passive = true;
        var hostile = body(world, 0, 64, 2);
        var beyond = body(world, 3.1, 64, 0);

        land(world, him, new Vec3(0, 64, 0));

        for (var spared : List.of(him, otherPlayer, atCentre, summon, cow, beyond)) {
            assertEquals(1000.0, spared.health);
            assertEquals(0, spared.knockbackCalls);
        }
        assertEquals(960.0, hostile.health, 1e-9, "the trigger's 40 at the baseline score");
        assertEquals(1, hostile.knockbackCalls);
        assertEquals(0.0, hostile.lastKnockbackDir.x(), 1e-12);
        assertEquals(0.4, hostile.lastKnockbackDir.y(), 1e-12);
        assertEquals(0.7, hostile.lastKnockbackDir.z(), 1e-12);
        assertEquals(Math.hypot(0.7, 0.4), hostile.lastKnockbackStrength, 1e-12);
    }

    /** The engine refuses a pounce cast outright: only its landing reaches the engine, as blastAt. */
    @Test
    void theEngineRefusesAPounceCast() {
        var world = new FakeWorld();
        var him = body(world, 0, 64, 0);
        him.player = true;
        assertThrows(IllegalStateException.class, () -> new CastExecutor(world).execute(
                new AbilityService.CastResult.Success(TRIGGER, him.snapshot(), new Aim(him.position(), him.facing), true)));
    }
}
