package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.AccrualRule;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.OrbitRing;
import io.github.butterflysmp.rpg.core.combat.PulseLine;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * INFERNO'S RING, CAUSED (the seat's I5 to I9 and I12, 2026-12-22), on the fake world. Inferno's own numbers (8 bodies,
 * 6 to 2 blocks over 200 ticks, a turn every 30, a damage tick every 20) with a damage of {@code 10}, so a body's health
 * counts its hits: 100 is none, 90 one, 0 ten. The caster stands at the origin; the world's clock starts at 0, so the cast
 * is tick 0. The world searches a BOX, as production's {@code getNearbyEntities} does.
 */
class OrbitCastTest {

    private static final double DAMAGE = 10;
    private static final CastSpec.Orbit INFERNO = new CastSpec.Orbit(8, 6.0, 2.0, 200, 30, 20, 1.2, "magma_block", 0.4,
            "inferno_trail", "inferno_flash", 4, "red");

    private static AbilityDefinition ability() {
        return new AbilityDefinition("inferno", "<gold>Inferno</gold>", "fire", 0, ResourceCost.FREE, INFERNO,
                List.of(new EffectSpec.Damage(DAMAGE, "fire")));
    }

    /** A cast through the real service and executor; a fresh cooldown each call, so a test may cast twice. */
    private static void cast(FakeWorld world, FakeWorld.Dummy caster) {
        var def = ability();
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(caster.snapshot(), def.id(), new Aim(caster.position(), new Vec3(1, 0, 0)), Set.of(def.id())));
        new CastExecutor(world).execute(success);
    }

    private static FakeWorld world() {
        var world = new FakeWorld();
        world.boxSearch = true;
        return world;
    }

    private static FakeWorld.Dummy body(FakeWorld world, double x, double y, double z) {
        var d = new FakeWorld.Dummy(new Vec3(x, y, z));
        world.entities.add(d);
        return d;
    }

    private static FakeWorld.Dummy caster(FakeWorld world) {
        var c = new FakeWorld.Dummy(Vec3.ZERO);
        c.player = true;
        world.entities.add(c);
        return c;
    }

    /** The ticks the hit lines on one body were written at, in order. */
    private static List<Long> hitTicks(FakeWorld world, FakeWorld.Dummy d) {
        return world.pulseLines.stream()
                .filter(p -> p.line().event() == PulseLine.Event.HIT && p.line().target().equals(d.id()))
                .map(FakeWorld.TracedPulse::tick)
                .toList();
    }

    private static List<String> lines(FakeWorld world, String prefix) {
        return world.namedLines.stream().filter(l -> l.startsWith(prefix)).toList();
    }

    // ================================================================================================ I6: who is inside

    /**
     * THE BRIEF'S ROWS: a mob at 5 blocks is struck early and not late (r(40) = 5.2 reaches it, r(60) = 4.8 does not), a
     * mob at 1.5 every damage tick, ten times, at 20, 40, ..., 200; a mob at 6.5 never. The vertical bound is the box of
     * the ring's own radius, a pulse's measure: a mob 1.5 out and 3 up is struck while r(t) >= 3 (t <= 150, seven ticks).
     */
    @Test
    void aMobAtFiveIsStruckEarlyAndNotLateAndAMobAtOneAndAHalfEveryDamageTick() {
        var world = world();
        var him = caster(world);
        var at5 = body(world, 5, 0, 0);
        var at15 = body(world, 0, 0, -1.5);
        var at65 = body(world, -6.5, 0, 0);
        var above = body(world, 1.5, 3, 0);

        cast(world, him);
        world.advanceTicks(260);

        assertEquals(List.of(20L, 40L), hitTicks(world, at5));
        assertEquals(List.of(20L, 40L, 60L, 80L, 100L, 120L, 140L, 160L, 180L, 200L), hitTicks(world, at15));
        assertEquals(0.0, at15.health, "ten hits of 10");
        assertEquals(80.0, at5.health);
        assertEquals(List.of(), hitTicks(world, at65));
        assertEquals(100.0, at65.health);
        assertEquals(List.of(20L, 40L, 60L, 80L, 100L, 120L, 140L), hitTicks(world, above));
    }

    /**
     * THE RING IS A DISC, NOT THE QUERY'S BOX (added 2026-12-22 after the I6 inside mutation stayed green on the row
     * above, whose mobs all sit on an axis, where the box alone decides). A mob at (4, 0, 4) is 5.657 out (sqrt 32): the
     * box of r(t) holds it while r(t) >= 4 (t <= 100), the disc never on a damage tick (r(20) = 5.6 < 5.657). A mob at
     * (3, 0, 3), 4.243 out, is in the disc while r(t) >= 4.243 (t <= 87: hits at 20 to 80) and in the box to t = 150.
     */
    @Test
    void aMobOnTheDiagonalIsStruckByTheDiscAndNotByTheBox() {
        var world = world();
        var him = caster(world);
        var outside = body(world, 4, 0, 4);
        var inside = body(world, 3, 0, 3);

        cast(world, him);
        world.advanceTicks(260);

        assertEquals(List.of(), hitTicks(world, outside), "5.657 out: outside the disc at every damage tick");
        assertEquals(List.of(20L, 40L, 60L, 80L), hitTicks(world, inside), "4.243 out: inside while r >= 4.243");
    }

    /**
     * WHO: exactly whom a Smolder pulse strikes. A summon (PLAYER -> SUMMON is a no), another player (PULSE is spared), a
     * passive animal, and the caster himself are never struck, all of them inside the ring at every damage tick.
     */
    @Test
    void neitherTheCasterNorASummonNorAPlayerNorAPassiveAnimalIsEverStruck() {
        var world = world();
        var him = caster(world);
        var wolf = body(world, 1, 0, 0);
        wolf.summon = true;
        var other = body(world, 0, 0, 1);
        other.player = true;
        var sheep = body(world, -1, 0, 0);
        sheep.passive = true;
        var zombie = body(world, 0, 0, -1);

        cast(world, him);
        world.advanceTicks(260);

        assertEquals(0, wolf.damageCalls + other.damageCalls + sheep.damageCalls + him.damageCalls);
        assertEquals(10, zombie.damageCalls, "the control: a hostile beside them, struck every damage tick");
    }

    /** I6: a mob is struck at most once per damage tick, even when the world's query hands it back twice. */
    @Test
    void aMobIsStruckAtMostOncePerDamageTick() {
        var world = world();
        var him = caster(world);
        var zombie = body(world, 1, 0, 0);
        world.entities.add(zombie);   // the query now finds it twice

        cast(world, him);
        world.advanceTicks(260);

        assertEquals(10, zombie.damageCalls);
        assertEquals(10, hitTicks(world, zombie).size());
    }

    /**
     * THE HIT IS AN ORDINARY ABILITY HIT, the pulse's own: FIRE, through the accruing rule (so Scorch builds by the
     * element), credited to the caster, and its {@code sent=} is the amount the applier dealt with every term of
     * {@code HitDamage}: a 10 % enchant and a +2 class bonus, (10 x 1.10) + 2 = 13 (x the held score / 100, 100 here).
     */
    @Test
    void eachHitIsAFireHitThatAccruesCreditedToTheCasterAndSentIsTheDealtAmount() {
        var world = world();
        var him = caster(world);
        him.enchantDamagePercent = 10;
        him.classDamageBonus = 2;
        var zombie = body(world, 1, 0, 0);

        cast(world, him);
        world.advanceTicks(20);

        assertEquals(1, zombie.damageCalls);
        assertEquals("fire", zombie.lastDamageElement);
        assertEquals(him.id(), zombie.lastDamageSource);
        assertEquals(AccrualRule.ACCRUES, zombie.lastDamageAccrual);
        var hit = world.pulseLines.stream().filter(p -> p.line().event() == PulseLine.Event.HIT).findFirst().orElseThrow();
        assertEquals((10 * 1.10) + 2, hit.line().sent(), 1e-9);
        assertEquals(1, hit.line().n(), "damage tick 1 of 10");
        assertTrue(hit.text().startsWith("INFERNO hit n=1 "), hit.text());
    }

    // ============================================================================================ I5: the bodies, placed

    /**
     * I5 and I7: eight magma blocks, 0.4 on an edge, spawned at their tick-0 points; each tick each is PLACED at its
     * tick-t point about where he stands THAT tick. He walks 50 blocks east at tick 100: tick 101 is drawn about his new
     * feet, and the damage there follows him (a mob beside his old spot is not struck again; one beside the new is).
     */
    @Test
    void theBodiesCircleHimAndTheRingFollowsHimWhenHeMoves() {
        var world = world();
        var him = caster(world);
        var old = body(world, 1, 0, 0);
        var fresh = body(world, 51, 0, 0);

        cast(world, him);
        assertEquals(8, world.orbitBodies.size());
        List<UUID> ids = new ArrayList<>(world.orbitBodies.keySet());
        List<Vec3> t0 = OrbitRing.positions(Vec3.ZERO, 0, INFERNO);
        for (int i = 0; i < 8; i++) {
            var b = world.orbitBodies.get(ids.get(i));
            assertEquals("magma_block", b.block());
            assertEquals(0.4, b.size());
            assertEquals(t0.get(i), b.spawnedAt());
        }

        world.advanceTicks(100);
        him.moveTo(new Vec3(50, 0, 0));
        world.advanceTicks(1);

        List<Vec3> t101 = OrbitRing.positions(new Vec3(50, 0, 0), 101, INFERNO);
        for (int i = 0; i < 8; i++) {
            List<Vec3> placed = world.orbBodyPlacements.get(ids.get(i));
            assertEquals(101, placed.size(), "placed once a tick, ticks 1 to 101");
            assertEquals(t101.get(i), placed.get(100));
            assertEquals(OrbitRing.positions(Vec3.ZERO, 37, INFERNO).get(i), placed.get(36));
        }
        world.advanceTicks(200);
        assertEquals(List.of(20L, 40L, 60L, 80L, 100L), hitTicks(world, old));
        assertEquals(List.of(120L, 140L, 160L, 180L, 200L), hitTicks(world, fresh));
    }

    /** I7: the trail at every body every tick, the flash at every body every 4 ticks, from the cast. */
    @Test
    void theTrailIsDrawnAtEveryBodyEveryTickAndTheFlashEveryFourth() {
        var world = world();
        var him = caster(world);
        cast(world, him);
        world.advanceTicks(260);
        assertEquals(8 * 201, world.presented.stream().filter("inferno_trail"::equals).count());
        assertEquals(8 * 51, world.presented.stream().filter("inferno_flash"::equals).count(), "t = 0, 4, ..., 200");
    }

    // ================================================================================================ I8, I9: bar, end

    /**
     * THE DURATION'S END: the bar shown at the cast (Inferno's name, 200 of 200 left, red, fire), refreshed every second
     * tick, hidden at tick 200; the eight bodies removed at tick 200; the run gone; no task left; no damage after; the
     * cast, ten tick lines and the end line written.
     */
    @Test
    void atTwoHundredTicksTheBodiesGoTheBarIsHiddenAndNothingMoreRuns() {
        var world = world();
        var him = caster(world);
        var zombie = body(world, 1, 0, 0);
        cast(world, him);

        var show = world.timerCalls.getFirst();
        assertEquals("show", show.kind());
        assertEquals("<gold>Inferno</gold>", show.title());
        assertEquals(200, show.ticksLeft());
        assertEquals(200, show.duration());
        assertEquals("red", show.barColor());
        assertEquals("fire", show.element());

        world.advanceTicks(199);
        assertEquals(8, world.markerPositions.keySet().stream().filter(world.orbitBodies::containsKey).count());
        assertTrue(world.timersShown.contains(him.id()));
        world.advanceTicks(1);

        assertEquals(0, world.markerPositions.keySet().stream().filter(world.orbitBodies::containsKey).count(),
                "every body removed at the end");
        assertEquals(8, world.markerRemovedAt.keySet().stream().filter(world.orbitBodies::containsKey).count());
        var hide = world.timerCalls.getLast();
        assertEquals("hide", hide.kind());
        assertEquals(200, hide.tick());
        assertEquals(99, world.timerCalls.stream().filter(c -> c.kind().equals("update")).count(),
                "t = 2, 4, ..., 198: every second tick while it runs");
        assertEquals(0, world.orbitRuns.size());
        assertEquals(0, world.pendingTasks());
        world.advanceTicks(400);
        assertEquals(10, zombie.damageCalls);
        assertEquals(List.of("INFERNO cast player=Dummy bodies=8 radius=6.000 tick=0"), lines(world, "INFERNO cast"));
        assertEquals(10, lines(world, "INFERNO tick").size());
        assertEquals("INFERNO tick t=20 radius=5.600 struck=1 player=Dummy tick=20", lines(world, "INFERNO tick").getFirst());
        assertEquals(List.of("INFERNO end player=Dummy t=200 cause=duration tick=200"), lines(world, "INFERNO end"));
    }

    /** I9: an end from outside (paper's OrbitRemovals: the run taken, its link cancelled) leaves no damage tick to run. */
    @Test
    void aRunEndedFromOutsideRunsNoFurtherTick() {
        var world = world();
        var him = caster(world);
        var zombie = body(world, 1, 0, 0);
        cast(world, him);
        world.advanceTicks(30);
        var ended = world.orbitRuns.end(him.id()).orElseThrow();
        assertTrue(ended.pendingHandle() >= 0, "a link was pending");
        assertEquals(8, ended.bodies().size());
        assertEquals(30, ended.tick());
        world.cancelScheduled(ended.pendingHandle());
        world.advanceTicks(300);
        assertEquals(1, zombie.damageCalls, "tick 20 only");
        assertEquals(0, world.pendingTasks());
    }

    /**
     * I9: HE IS GONE FROM THIS WORLD BEFORE ANY EVENT HAS ENDED THE RING (a quit or a world change on its way): his link
     * does not run (the fake drops it, as production's entity scheduler does for an entity it no longer finds), so
     * nothing moves and nothing is struck, and the run WAITS, live, for the event's removal (paper's OrbitRemovals) to
     * take it: the engine leaves nothing half-cleared.
     */
    @Test
    void aCasterWhoIsGoneMovesAndStrikesNothingAndHisRunWaitsForItsRemoval() {
        var world = world();
        var him = caster(world);
        var zombie = body(world, 1, 0, 0);
        cast(world, him);
        world.advanceTicks(10);
        world.elsewhere.add(him.id());
        world.advanceTicks(100);
        assertEquals(0, zombie.damageCalls);
        for (List<Vec3> placed : world.orbBodyPlacements.values()) assertEquals(10, placed.size(), "ticks 1 to 10 only");
        assertEquals(1, world.orbitRuns.size(), "left for the removal path");
        assertEquals(List.of(), lines(world, "INFERNO end"));
    }

    /**
     * I9: A SECOND CAST WHILE ONE RUNS (no road reaches it but a cooldown reset; here a fresh cooldown tracker): the old
     * ring ends first, its eight bodies removed and its bar hidden, cause replaced; the new one runs its own ten ticks.
     */
    @Test
    void aSecondCastEndsTheFirstRingBeforeTheNewOneStarts() {
        var world = world();
        var him = caster(world);
        var zombie = body(world, 1, 0, 0);
        zombie.health = 1000;   // twelve hits of 10 must not kill it
        cast(world, him);
        world.advanceTicks(50);
        List<UUID> first = new ArrayList<>(world.orbitBodies.keySet());
        cast(world, him);

        for (UUID id : first) assertTrue(world.markerRemovedAt.containsKey(id), "the first ring's bodies are gone");
        assertEquals(List.of("INFERNO end player=Dummy t=50 cause=replaced tick=50"), lines(world, "INFERNO end"));
        assertEquals(List.of("show", "hide", "show"), world.timerCalls.stream().map(FakeWorld.TimerCall::kind)
                .filter(k -> !k.equals("update")).toList());
        world.advanceTicks(400);
        assertEquals(2 + 10, zombie.damageCalls, "ticks 20 and 40 of the first, then all ten of the second");
        assertEquals(0, world.orbitRuns.size());
    }

    /**
     * THE CAST'S PHASE ON PAPER: a link booked from the global phase lands one tick short (the fake models it with
     * serverPhases on). The ring re-books an early tick, so the damage still falls at 20, 40, ..., 200 from the cast.
     */
    @Test
    void theDamageTicksFallOnTheirServerTicksWhenTheCastIsInTheGlobalPhase() {
        var world = world();
        world.serverPhases = true;
        var him = caster(world);
        var zombie = body(world, 1, 0, 0);
        cast(world, him);
        world.advanceTicks(260);
        assertEquals(List.of(20L, 40L, 60L, 80L, 100L, 120L, 140L, 160L, 180L, 200L), hitTicks(world, zombie));
        assertEquals(List.of("INFERNO end player=Dummy t=200 cause=duration tick=200"), lines(world, "INFERNO end"));
    }

    // =================================================================================== I13: the pulses are unchanged

    /** I13: the cooldown floor is the ring's life, and Smolder's floor is what it was (the last ring's end). */
    @Test
    void theCooldownFloorIsTheRingsLifeAndThePulsesFloorIsUnchanged() {
        assertEquals(200, CastSpec.minimumCooldownTicks(INFERNO));
        assertEquals(90 + 15, CastSpec.minimumCooldownTicks(new CastSpec.Pulses(4, 30, 12.0, 15, null, "p")));
    }
}
