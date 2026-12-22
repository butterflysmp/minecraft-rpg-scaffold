package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * Update 7's Levitate, O8 (2026-12-21): the second accept listener is told of the same accepted casts as the Blink's, and
 * says which were WEAPON triggers: a stone's cast, a recast's follow-up and a repeat are not.
 */
class AbilityServiceCastAcceptedByTest {

    private static final Aim FORWARD = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));

    private static AbilityDefinition bolt() {
        return new AbilityDefinition("bolt", "Bolt", "fire", 100, new ResourceCost("mana", 10),
                new CastSpec.Projectile(1.2, 0.03, 100), List.of(new EffectSpec.Damage(5, "fire")));
    }

    @Test
    void o8_eachAcceptedCastSaysWhetherAWeaponFiredIt() {
        long[] tick = {0};
        AbilityRegistry registry = new AbilityRegistry();
        registry.register(bolt());
        AbilityService service = new AbilityService(registry, new CooldownTracker(() -> tick[0]),
                new ResourcePool(() -> tick[0], 100, 0.0));
        List<String> told = new ArrayList<>();
        service.onCastAcceptedBy((caster, ability, weapon) -> told.add(ability.id() + (weapon ? ":weapon" : ":stone")));
        var caster = new FakeWorld.Dummy(Vec3.ZERO).snapshot();

        assertInstanceOf(AbilityService.CastResult.Success.class, service.cast(caster, "bolt", FORWARD, Set.of("bolt")));
        assertInstanceOf(AbilityService.CastResult.OnCooldown.class, service.cast(caster, "bolt", FORWARD, Set.of("bolt")));
        tick[0] = 200;
        assertInstanceOf(AbilityService.CastResult.Success.class, service.fireTrigger(caster, bolt(), FORWARD));
        assertInstanceOf(AbilityService.CastResult.Success.class, service.castUnchecked(caster, "bolt", FORWARD));
        assertInstanceOf(AbilityService.CastResult.Success.class, service.recastRepeat(caster, "bolt", FORWARD,
                java.util.function.UnaryOperator.identity(),
                io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind.ACTIVE));
        assertEquals(List.of("bolt:stone", "bolt:weapon", "bolt:stone", "bolt:stone"), told);
    }
}
