package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.ability.effect.Purification;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.party.Allegiance;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PURIFY (Update 6, piece three, 2026-12-20). Ben: "Removes any negative status effects and heals for 10/s for 10 seconds
 * to you and every ally in range 8 blocks"; allies are "Party members and summons". Every row drives the REAL
 * {@link AbilityService} into the REAL {@link CastExecutor}, with Purify as shipped: a self cast, radius 8, ten heals of 10,
 * one every 20 ticks.
 *
 * <p>WHAT CORE CAN SEE: who is reached (each body's {@code cleanse} is called, and its heals land), when the heals land,
 * and that a second Purify restarts them. WHAT IT CANNOT: which statuses a cleanse removes. They live paper-side
 * ({@code BukkitCombatant.cleanse}), and only a running server can read that.
 */
class PurifyTest {

    private static final double EPS = 1e-9;

    private static final AbilityDefinition PURIFY = new AbilityDefinition("purify", "Purify", "fire", 600,
            ResourceCost.FREE, new CastSpec.Self(),
            List.of(new EffectSpec.Purify(8.0, 10.0, 10, 20, "crystal_motes")));

    private static void cast(FakeWorld world, FakeWorld.Dummy caster) {
        var registry = new AbilityRegistry();
        registry.register(PURIFY);
        var service = new AbilityService(registry, new CooldownTracker(world::now), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(caster.snapshot(), "purify", new Aim(Vec3.ZERO, new Vec3(1, 0, 0)), Set.of("purify")));
        new CastExecutor(world).execute(success);
    }

    /** The caster, a party member at 8 (inclusive), his own summon, and the four that are not allies. */
    private static final class Scene {
        final FakeWorld world = new FakeWorld();
        final FakeWorld.Dummy caster = body(Vec3.ZERO, true, false);
        final FakeWorld.Dummy partner = body(new Vec3(8, 0, 0), true, false);
        final FakeWorld.Dummy ownSummon = body(new Vec3(0, 0, 3), false, true);
        final FakeWorld.Dummy farPartner = body(new Vec3(8.01, 0, 0.5), true, false);
        final FakeWorld.Dummy stranger = body(new Vec3(2, 0, 0), true, false);
        final FakeWorld.Dummy strangersSummon = body(new Vec3(-2, 0, 0), false, true);
        final FakeWorld.Dummy mob = body(new Vec3(0, 0, -2), false, false);

        Scene() {
            for (FakeWorld.Dummy d : List.of(caster, partner, ownSummon, farPartner, stranger, strangersSummon, mob)) {
                d.health = 50;
                world.entities.add(d);
            }
            // His party: the partner and the far partner; his summon is his. Nobody else is allied with him.
            Set<UUID> side = Set.of(caster.snapshot().id(), partner.snapshot().id(), ownSummon.snapshot().id(),
                    farPartner.snapshot().id());
            world.allegiance = (a, b) -> a.equals(b) || (side.contains(a) && side.contains(b));
        }

        static FakeWorld.Dummy body(Vec3 at, boolean player, boolean summon) {
            var d = new FakeWorld.Dummy(at);
            d.player = player;
            d.summon = summon;
            return d;
        }
    }

    /** P2: he, his party within 8 (8 itself counts), and his summon. Never a stranger, a stranger's summon or a mob. */
    @Test
    void itReachesHimHisPartyWithinEightAndHisSummon_andNobodyElse() {
        var s = new Scene();
        cast(s.world, s.caster);
        UUID by = s.caster.snapshot().id();
        for (FakeWorld.Dummy reached : List.of(s.caster, s.partner, s.ownSummon)) {
            assertEquals(List.of(by), reached.cleansedBy, "cleansed once, by him");
        }
        for (FakeWorld.Dummy spared : List.of(s.farPartner, s.stranger, s.strangersSummon, s.mob)) {
            assertEquals(List.of(), spared.cleansedBy);
        }
        assertEquals(List.of("PURIFY cast player=Dummy allies=3 kinds=self,player,summon tick=0"),
                s.world.namedLines.stream().filter(l -> l.startsWith("PURIFY cast")).toList());
    }

    /** P1: ten heals of 10, the first at tick 20 and the last at 200; nothing before, nothing after. Flat. */
    @Test
    void tenHealsOfTen_oneASecond_theFirstASecondIn() {
        var s = new Scene();
        s.caster.ownScore = 400;          // a heal does not scale with gear score: Ben gave a flat 10
        s.caster.triggerScore = 400;
        cast(s.world, s.caster);
        s.world.advanceTicks(19);
        assertEquals(50, s.partner.health, EPS, "nothing before a second");
        s.world.advanceTicks(1);
        assertEquals(60, s.partner.health, EPS, "the first heal at tick 20");
        s.world.advanceTicks(180);
        assertEquals(150, s.partner.health, EPS, "the tenth at tick 200");
        s.world.advanceTicks(400);
        for (FakeWorld.Dummy reached : List.of(s.caster, s.partner, s.ownSummon)) {
            assertEquals(150, reached.health, EPS, "ten heals of 10, no more");
        }
        for (FakeWorld.Dummy spared : List.of(s.farPartner, s.stranger, s.strangersSummon, s.mob)) {
            assertEquals(50, spared.health, EPS);
        }
        assertEquals(30, s.world.namedLines.stream().filter(l -> l.startsWith("PURIFY heal")).count(), "one line a heal");
        assertTrue(s.world.namedLines.contains("PURIFY heal player=Dummy target=body1 n=10/10 amount=10.000 tick=200"),
                String.join("\n", s.world.namedLines));
        assertEquals(0, s.world.regimens.tracked(), "every chain forgotten at its end");
    }

    /** It stays on them wherever they go: a partner who walks 50 blocks away keeps being healed. */
    @Test
    void theHealGoesWithThem() {
        var s = new Scene();
        cast(s.world, s.caster);
        s.partner.moveTo(new Vec3(50, 0, 0));
        s.world.advanceTicks(200);
        assertEquals(150, s.partner.health, EPS);
    }

    /** The seat's call: a second Purify RESTARTS the ten heals and never stacks. */
    @Test
    void aSecondPurifyRestartsTheHeals_neverStacks() {
        var s = new Scene();
        cast(s.world, s.caster);
        s.world.advanceTicks(50);                       // heals at 20 and 40: 70
        assertEquals(70, s.partner.health, EPS);
        cast(s.world, s.caster);                        // at tick 50 (no cooldown check: a fresh service)
        s.world.advanceTicks(19);                       // tick 69: the old chain's 60 must NOT land
        assertEquals(70, s.partner.health, EPS, "the first chain is stale: no heal at 60");
        s.world.advanceTicks(1);                        // tick 70: the new chain's first
        assertEquals(80, s.partner.health, EPS);
        s.world.advanceTicks(400);
        assertEquals(70 + 100, s.partner.health, EPS, "two from the first, then ten from the second; never both");
        assertEquals(0, s.world.regimens.tracked());
    }

    /** A body that dies stops being healed, and its chain is forgotten. */
    @Test
    void aDeathEndsTheHeals() {
        var s = new Scene();
        cast(s.world, s.caster);
        s.world.advanceTicks(20);
        assertEquals(60, s.partner.health, EPS);
        s.partner.health = 0;                           // dead: its snapshot says not alive
        s.world.advanceTicks(400);
        assertEquals(0, s.partner.health, EPS, "no heal lands on a dead body");
        assertEquals(0, s.world.regimens.tracked());
    }

    /** The rule alone, at the edge: 8 inclusive, 8.01 not; a dead ally is not reached. */
    @Test
    void theAllyRule() {
        var s = new Scene();
        UUID him = s.caster.snapshot().id();
        Allegiance a = s.world.allegiance;
        var partner = new io.github.butterflysmp.rpg.core.combat.Combatant(s.partner.snapshot(), s.partner);
        assertTrue(Purification.isAlly(him, Vec3.ZERO, 8, partner, a.allied(him, partner.id())));
        assertTrue(!Purification.isAlly(him, Vec3.ZERO, 7.99, partner, true), "outside the radius");
        assertTrue(!Purification.isAlly(him, Vec3.ZERO, 8, partner, false), "not allied");
        var mob = new io.github.butterflysmp.rpg.core.combat.Combatant(s.mob.snapshot(), s.mob);
        assertTrue(!Purification.isAlly(him, Vec3.ZERO, 8, mob, true), "a mob is never an ally, allied or not");
        s.partner.health = 0;
        var dead = new io.github.butterflysmp.rpg.core.combat.Combatant(s.partner.snapshot(), s.partner);
        assertTrue(!Purification.isAlly(him, Vec3.ZERO, 8, dead, true), "a dead body is not reached");
    }

    /** The effect refuses numbers that mean nothing. */
    @Test
    void theEffectRefusesNonsense() {
        assertThrows(IllegalArgumentException.class, () -> new EffectSpec.Purify(0, 10, 10, 20, null));
        assertThrows(IllegalArgumentException.class, () -> new EffectSpec.Purify(8, -1, 10, 20, null));
        assertThrows(IllegalArgumentException.class, () -> new EffectSpec.Purify(8, 10, 0, 20, null));
        assertThrows(IllegalArgumentException.class, () -> new EffectSpec.Purify(8, 10, 10, 0, null));
    }
}
