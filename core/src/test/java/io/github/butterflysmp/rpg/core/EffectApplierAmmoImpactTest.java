package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.effect.EffectApplier;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.weapon.AmmoEffect;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * S6 (the seat's brief, 2026-12-06): an ammunition's impact reaches the world WITH the body it struck (a dyed sheep
 * needs it), and WITHOUT one on a block (a hatched egg does not). The one untargeted effect handed the target.
 */
class EffectApplierAmmoImpactTest {

    @Test
    void anImpactOnABodyIsHandedThatBody() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var sheep = new FakeWorld.Dummy(new Vec3(4, 0, 0));
        new EffectApplier(world).applyAll(List.of(new EffectSpec.AmmoImpact(AmmoEffect.DYE_SHEEP, "red_dye")),
                caster.asCaster(), new io.github.butterflysmp.rpg.core.combat.Combatant(sheep.snapshot(), sheep), new Vec3(4, 1, 0));
        assertEquals(List.of("dye_sheep red_dye target=" + sheep.id() + " at=4.0,1.0,0.0"), world.ammoImpacts);
    }

    @Test
    void anImpactOnABlockRunsWithNoBody() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        new EffectApplier(world).applyAll(List.of(new EffectSpec.AmmoImpact(AmmoEffect.HATCH_CHICKEN, "egg")),
                caster.asCaster(), null, new Vec3(2, 0, 3));
        assertEquals(List.of("hatch_chicken egg target=none at=2.0,0.0,3.0"), world.ammoImpacts);
    }
}
