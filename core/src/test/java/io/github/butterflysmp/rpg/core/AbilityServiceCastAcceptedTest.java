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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * B4 (the seat, 2026-12-01): the ONE place a cast ends a blink is AbilityService's accept path. Told of every ACCEPTED cast
 * (a stone's {@code cast}, a weapon's {@code fireTrigger}, a recast's {@code castUnchecked}) and of no refused one; and the
 * exemption is a declared property of the CAST TYPE ({@code CastSpec.endsBlink}), the two summon shapes alone saying no.
 */
class AbilityServiceCastAcceptedTest {

    private static final Aim FORWARD = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));

    private static AbilityDefinition bolt() {
        return new AbilityDefinition("bolt", "Bolt", "fire", 100, new ResourceCost("mana", 40),
                new CastSpec.Projectile(1.2, 0.03, 100), List.of(new EffectSpec.Damage(5, "fire")));
    }

    @Test
    void b4_everyAcceptedCastIsTold_andNoRefusedOne() {
        long[] tick = {0};
        AbilityRegistry registry = new AbilityRegistry();
        registry.register(bolt());
        AbilityService service = new AbilityService(registry, new CooldownTracker(() -> tick[0]),
                new ResourcePool(() -> tick[0], 100, 0.0));
        List<String> told = new ArrayList<>();
        service.onCastAccepted((caster, ability) -> told.add(ability.id() + "@" + tick[0]));
        var caster = new FakeWorld.Dummy(Vec3.ZERO).snapshot();

        assertInstanceOf(AbilityService.CastResult.Success.class, service.cast(caster, "bolt", FORWARD, Set.of("bolt")));
        assertEquals(List.of("bolt@0"), told, "a stone's accepted cast");
        assertInstanceOf(AbilityService.CastResult.OnCooldown.class, service.cast(caster, "bolt", FORWARD, Set.of("bolt")));
        assertEquals(1, told.size(), "on cooldown: refused, not told");
        tick[0] = 200;
        assertInstanceOf(AbilityService.CastResult.Success.class, service.fireTrigger(caster, bolt(), FORWARD));
        assertEquals(List.of("bolt@0", "bolt@200"), told, "a weapon trigger's accepted cast");
        tick[0] = 400;
        assertInstanceOf(AbilityService.CastResult.InsufficientResource.class, service.fireTrigger(caster, bolt(), FORWARD));
        assertEquals(2, told.size(), "no mana (20 left, 40 needed, no regen): refused, not told");
        assertInstanceOf(AbilityService.CastResult.Locked.class, service.cast(caster, "bolt", FORWARD, Set.of()));
        assertEquals(2, told.size(), "locked: refused, not told");
        assertInstanceOf(AbilityService.CastResult.Success.class, service.castUnchecked(caster, "bolt", FORWARD));
        assertEquals(List.of("bolt@0", "bolt@200", "bolt@400"), told, "a recast's follow-up, accepted unchecked");
        service.castUnchecked(caster, "nothing", FORWARD);
        assertEquals(3, told.size(), "an unknown ability: not told");
    }

    @Test
    void b4_theExemptionIsDeclaredOnTheCastType() {
        assertFalse(new CastSpec.Summon("wolf").endsBlink(), "a summon whistle does not (Ben)");
        assertFalse(new CastSpec.DirectSummon(32).endsBlink(), "nor its left click");
        assertTrue(new CastSpec.Projectile(1.2, 0.03, 100).endsBlink(), "a spell does");
        assertTrue(new CastSpec.Vanilla().endsBlink(), "a basic attack's cast does");
    }
}
