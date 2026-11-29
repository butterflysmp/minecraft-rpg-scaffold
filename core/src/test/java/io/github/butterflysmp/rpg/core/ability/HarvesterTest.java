package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.FakeWorld;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.build.AspectApplication;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import io.github.butterflysmp.rpg.core.build.AspectField;
import io.github.butterflysmp.rpg.core.build.AspectLore;
import io.github.butterflysmp.rpg.core.build.NumberChange;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HARVESTER (the seat's U3, 2026-11-29). BEN: "Consumes all souls and deals massive damage based on how many souls are
 * consumed"; "30 Damage per soul, Radius 8 Plus + 1 Per 30 souls"; "3 minute cooldown"; "Harvester Costs all souls".
 */
class HarvesterTest {

    /** The shipped numbers (harvester.yml): HarvesterContentTest holds the file to this spec. */
    static final CastSpec.ConsumedBurst SPEC = new CastSpec.ConsumedBurst(8.0, 1.0, 30, 30, "undead", null);

    static AbilityDefinition harvester(CastSpec.ConsumedBurst spec) {
        return new AbilityDefinition("harvester", "Harvester", "undead", 3600, ResourceCost.allOf(ResourceCost.SOULS),
                spec, List.of());
    }

    // --- THE ONE PURE FUNCTION: the brief's table, N = 1, 20, 29, 30, 59, 60, 140 ---

    @Test
    void theTable() {
        long[][] rows = {   // N, damage, radius
                {1, 30, 8}, {20, 600, 8}, {29, 870, 8}, {30, 900, 9}, {59, 1770, 9}, {60, 1800, 10}, {140, 4200, 12}};
        for (long[] row : rows) {
            CastSpec.ConsumedBurst.Resolved at = SPEC.at(row[0]);
            assertEquals(row[0], at.consumed(), "N=" + row[0]);
            assertEquals(row[1], at.damage(), 0.0, "damage at N=" + row[0]);
            assertEquals(row[2], at.radius(), 0.0, "radius at N=" + row[0]);
        }
    }

    // --- THE COST OF ALL: one atomic step, N handed to the cast, refused at 0 ---

    private static final UUID HIM = new UUID(0, 7);

    private static final class Rig {
        final ResourcePool pool = new ResourcePool(() -> 0L, (owner, id) -> ResourceCost.SOULS.equals(id) ? 200 : 100,
                (owner, id) -> 0.0);
        final CooldownTracker cooldowns = new CooldownTracker(() -> 0L);
        final AbilityRegistry registry = new AbilityRegistry();
        final AbilityService service;
        final FakeWorld.Dummy caster = new FakeWorld.Dummy(Vec3.ZERO);

        Rig() {
            registry.register(harvester(SPEC));
            service = new AbilityService(registry, cooldowns, pool);
        }

        AbilityService.CastResult cast() {
            return service.cast(caster.snapshot(), "harvester", new Aim(Vec3.ZERO, new Vec3(1, 0, 0)), Set.of("harvester"),
                    java.util.function.UnaryOperator.identity(),
                    io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind.ULTIMATE);
        }
    }

    @Test
    void atZeroSoulsTheCastIsRefused_noCooldown_nothingConsumed() {
        Rig r = new Rig();
        var refused = assertInstanceOf(AbilityService.CastResult.InsufficientResource.class, r.cast());
        assertEquals(new AbilityService.CastResult.InsufficientResource("souls", 1, 0), refused);
        assertTrue(r.cooldowns.isReady(r.caster.snapshot().id(), "harvester"), "no cooldown on a refusal");
        assertEquals(0.0, r.pool.current(r.caster.snapshot().id(), ResourceCost.SOULS));
    }

    @Test
    void theCastTakesEverySoul_handsTheCastN_andStartsTheUltimatesCooldown() {
        Rig r = new Rig();
        UUID id = r.caster.snapshot().id();
        r.pool.setCurrent(id, ResourceCost.SOULS, 47);
        var ok = assertInstanceOf(AbilityService.CastResult.Success.class, r.cast());
        assertEquals(47.0, ok.consumed(), "N is what the spend took");
        assertEquals(0.0, r.pool.current(id, ResourceCost.SOULS), "every soul");
        assertEquals(3600, r.cooldowns.ticksRemaining(id, "harvester"), "3 minutes; ULTIMATE, so Chronos never reduces it");
        assertInstanceOf(AbilityService.CastResult.OnCooldown.class, r.cast());
    }

    @Test
    void consumeAll_isOneStep_andTakesNothingTwice() {
        ResourcePool pool = new ResourcePool(() -> 0L, (owner, id) -> 200, (owner, id) -> 0.0);
        pool.setCurrent(HIM, ResourceCost.SOULS, 31);
        assertEquals(31.0, pool.consumeAll(HIM, ResourceCost.SOULS));
        assertEquals(0.0, pool.consumeAll(HIM, ResourceCost.SOULS), "nothing left to take");
        assertEquals(0.0, pool.current(HIM, ResourceCost.SOULS));
    }

    // --- THE BURST: a sphere from his feet, MOB side only, a passive body spared, one crit, one trace line ---

    private static FakeWorld.Dummy at(FakeWorld world, double x, double z) {
        var d = new FakeWorld.Dummy(new Vec3(x, 0, z));
        d.health = 100000;
        world.entities.add(d);
        return d;
    }

    private static void castWith(FakeWorld world, FakeWorld.Dummy caster, double n) {
        new CastExecutor(world).execute(new AbilityService.CastResult.Success(harvester(SPEC), caster.snapshot(),
                new Aim(Vec3.ZERO, new Vec3(1, 0, 0)), false, n));
    }

    @Test
    void belowThirty_aBodyJustInsideEightIsHit_andOneJustOutsideIsNot() {
        var world = new FakeWorld();
        world.boxSearch = true;   // the server's box: only the executor's sphere cut keeps the corner body out
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.player = true;
        world.entities.add(caster);
        var inside = at(world, 7.9, 0);
        var outside = at(world, 8.1, 0);
        var corner = at(world, 6, 6);   // inside the box of half-extent 8, outside the sphere (8.49)
        castWith(world, caster, 20);
        assertEquals(100000 - 600, inside.health, 1e-9, "N=20: 30 x 20 = 600");
        assertEquals(100000, outside.health, 1e-9, "radius 8 at N=20");
        assertEquals(100000, corner.health, 1e-9, "a sphere, not the search's box");
        assertEquals(List.of("HARVESTER cast player=Dummy souls=20 damage=600 radius=8 tick=" + world.currentTick()),
                world.namedLines);
    }

    @Test
    void atThirtyOrMore_theRadiusGrows() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.player = true;
        world.entities.add(caster);
        var nine = at(world, 8.9, 0);
        var past = at(world, 9.1, 0);
        castWith(world, caster, 35);
        assertEquals(100000 - 1050, nine.health, 1e-9, "N=35: 1050, radius 9");
        assertEquals(100000, past.health, 1e-9);
        assertTrue(world.namedLines.get(0).contains("souls=35 damage=1050 radius=9 "), world.namedLines.toString());
    }

    @Test
    void mobSideOnly_aPassiveBodyAndAPlayerAndTheCasterAreSpared() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.player = true;
        world.entities.add(caster);
        var zombie = at(world, 2, 0);
        var cow = at(world, 0, 2);
        cow.passive = true;
        var other = at(world, -2, 0);
        other.player = true;
        var summon = at(world, 0, -2);
        summon.summon = true;
        caster.health = 100;
        castWith(world, caster, 10);
        assertEquals(100000 - 300, zombie.health, 1e-9);
        assertEquals(100000, cow.health, 1e-9, "U1: a passive body is spared");
        assertEquals(100000, other.health, 1e-9, "PvpPath.CONSUMED_BURST spares players");
        assertEquals(100000, summon.health, 1e-9, "PLAYER -> SUMMON is no");
        assertEquals(100, caster.health, 1e-9, "never himself");
    }

    @Test
    void ordinaryAbilityDamage_theOneCritRollReachesEveryBody() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.player = true;
        caster.critMultiplier = 2.0;
        world.entities.add(caster);
        var a = at(world, 1, 0);
        var b = at(world, 0, 3);
        castWith(world, caster, 2);
        assertEquals(100000 - 120, a.health, 1e-9, "30 x 2 x crit 2.0");
        assertEquals(100000 - 120, b.health, 1e-9, "the same roll");
    }

    // --- THE DECLARED FORM: its pairing, and the lines that read it ---

    @Test
    void theCastAndTheCostOfAllArePaired() {
        assertThrows(IllegalArgumentException.class, () -> new AbilityDefinition("x", "x", "undead", 0,
                new ResourceCost(ResourceCost.SOULS, 20), SPEC, List.of()), "a consumed burst needs ALL");
        assertThrows(IllegalArgumentException.class, () -> new AbilityDefinition("x", "x", "undead", 0,
                ResourceCost.allOf(ResourceCost.SOULS), new CastSpec.Self(), List.of()), "ALL needs a reader of N");
        assertThrows(IllegalArgumentException.class, () -> new ResourceCost(ResourceCost.SOULS, 3, true));
    }

    @Test
    void theBuildScreenNamesTheCost() {
        AbilityDefinition h = harvester(SPEC);
        assertEquals(new AspectLore.Line("Cost", "all souls", null), AspectLore.lines(h, h).get(0),
                "no damage line (the damage is per soul); the cost first");
        AbilityDefinition mana = new AbilityDefinition("m", "m", "fire", 40, new ResourceCost("mana", 30),
                new CastSpec.Self(), List.of(new EffectSpec.Damage(5, "fire")));
        assertEquals(new AspectLore.Line("Cost", "30", null), AspectLore.lines(mana, mana).get(1), "mana stays bare");
    }

    @Test
    void anAspectCannotModifyACostOfAll() {
        AspectDefinition cheaper = new AspectDefinition("cheaper", "c", List.of(), "harvester", List.of(), List.of(),
                List.of(new NumberChange(AspectField.COST, -5, 0)));
        List<String> refusals = AspectApplication.refusals(harvester(SPEC), List.of(cheaper), s -> true);
        assertEquals(1, refusals.size(), refusals.toString());
        assertTrue(refusals.get(0).contains("cost is 'all'"), refusals.get(0));
        AbilityDefinition derived = AspectApplication.deriveUncached(harvester(SPEC), List.of(cheaper));
        assertTrue(derived.cost().all(), "derive leaves ALL untouched");
        assertFalse(refusals.isEmpty());
    }
}
