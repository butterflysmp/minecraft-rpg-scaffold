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
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE REVENANT REPEATER'S SHOT COST (the seat's R2, 2026-11-29; BEN: "1 Soul per shot", at 0 "It doesn't fire"). The
 * trigger as {@code revenant_repeater.yml} authors it (RevenantRepeaterContentTest pins the file's fields): a souls cost
 * of 1 through the one {@code tryConsume} every cost uses, a 16-tick cooldown. Below 1 soul the press is REFUSED, nothing
 * consumed and NO cooldown started, so the next press with a soul fires at once; at a max of 0 the same. A basic attack
 * (weapon damage), so the 16 is scaled by attack speed: at the base 1.0 it is 16.
 */
class RevenantShotCostTest {

    private static final AbilityDefinition SHOT = new AbilityDefinition("revenant_repeater/right_click", "Revenant Repeater",
            "undead", 16, new ResourceCost(ResourceCost.SOULS, 1),
            new CastSpec.Projectile(1.25, 0.0, 26, null, null, new CastSpec.Homing(0.45, 0.0, 6.0)),
            List.of(new EffectSpec.Visual("revenant_impact"), new EffectSpec.WeaponDamage("undead"), new EffectSpec.Knockback(0.1)),
            List.of(), List.of(new EffectSpec.Visual("revenant_cast")));

    private record Rig(AtomicLong tick, ResourcePool pool, CooldownTracker cooldowns, WeaponService weapons, FakeWorld.Dummy him) {}

    private static Rig rig(double maxSouls) {
        AtomicLong tick = new AtomicLong(1000);
        var pool = new ResourcePool(tick::get, (owner, id) -> ResourceCost.SOULS.equals(id) ? maxSouls : 100.0,
                (owner, id) -> ResourceCost.SOULS.equals(id) ? 0.0 : 0.05);
        var cooldowns = new CooldownTracker(tick::get);
        var weapons = new WeaponService(new AbilityService(new AbilityRegistry(), cooldowns, pool));
        return new Rig(tick, pool, cooldowns, weapons, new FakeWorld.Dummy(Vec3.ZERO));
    }

    private static AbilityService.CastResult press(Rig r) {
        return r.weapons().fire(r.him().snapshot(), new TriggerBinding("right_click", SHOT), new Aim(Vec3.ZERO, new Vec3(1, 0, 0)));
    }

    private static UUID id(Rig r) {
        return r.him().id();
    }

    @Test
    void atZeroSouls_thePressIsRefused_noCooldown_noSoulMoves_andTheNextSoulFiresAtOnce() {
        Rig r = rig(30);
        assertEquals(0.0, r.pool().current(id(r), ResourceCost.SOULS), "souls start EMPTY");
        var refused = assertInstanceOf(AbilityService.CastResult.InsufficientResource.class, press(r));
        assertEquals(ResourceCost.SOULS, refused.resourceId());
        assertEquals(1.0, refused.required());
        assertEquals(0.0, refused.available());
        assertTrue(r.cooldowns().isReady(id(r), SHOT.id()), "no cooldown started");
        assertEquals(0.0, r.pool().current(id(r), ResourceCost.SOULS), "no soul moved");
        // A held press refused every tick stays refused and silent in the core: still nothing consumed.
        for (int i = 0; i < 4; i++) { r.tick().incrementAndGet(); press(r); }
        assertTrue(r.cooldowns().isReady(id(r), SHOT.id()));
        r.pool().setCurrent(id(r), ResourceCost.SOULS, 3);
        assertInstanceOf(AbilityService.CastResult.Success.class, press(r), "the first soul fires AT ONCE: no cooldown was running");
        assertEquals(2.0, r.pool().current(id(r), ResourceCost.SOULS), "one soul a shot: N - 1");
        assertEquals(16, r.cooldowns().ticksRemaining(id(r), SHOT.id()), "16 at the base attack speed 1.0");
    }

    @Test
    void atAMaxOfZero_theSame() {
        Rig r = rig(0);
        r.pool().setCurrent(id(r), ResourceCost.SOULS, 5);
        assertEquals(0.0, r.pool().current(id(r), ResourceCost.SOULS), "clamped to the max of 0");
        assertInstanceOf(AbilityService.CastResult.InsufficientResource.class, press(r));
        assertTrue(r.cooldowns().isReady(id(r), SHOT.id()));
    }

    /** Held fire on the 16-tick cadence until the souls run out: 4 souls, 4 shots 16 apart, then refused. */
    @Test
    void heldFire_firesEverySixteenTicks_andStopsAtZero() {
        Rig r = rig(30);
        r.pool().setCurrent(id(r), ResourceCost.SOULS, 4);
        List<Long> fired = new java.util.ArrayList<>();
        for (int t = 0; t < 100; t += 4) {   // a held press on the 4-tick grid, 100 ticks
            if (press(r) instanceof AbilityService.CastResult.Success) fired.add(r.tick().get());
            r.tick().addAndGet(4);
        }
        assertEquals(List.of(1000L, 1016L, 1032L, 1048L), fired);
        assertEquals(0.0, r.pool().current(id(r), ResourceCost.SOULS));
    }
}
