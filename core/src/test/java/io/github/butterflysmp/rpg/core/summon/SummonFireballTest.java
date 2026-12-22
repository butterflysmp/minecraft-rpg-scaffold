package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.FakeWorld;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE RIDDEN FIREBALL AND THE BOLT'S BODY, DECIDED (the seat's brief for the Blaze Lantern's polish, B2, B3 and B5,
 * 2026-12-19). Ben: "Replacing it on the left click is a new attack, shoots a big fire ball that bursts on impact dealing
 * damage with a 3 block radius"; "60 (Recommended)"; "5 seconds, no mana (Recommended)"; "36 blocks a second
 * (Recommended)". {@link #FIREBALL} is the shipped block: {@code SaddleFireballWiringTest} loads
 * {@code blaze_lantern_blaze.yml} through the real loader and asserts it equals this record.
 */
class SummonFireballTest {

    static final SummonDefinition.Fireball FIREBALL = new SummonDefinition.Fireball(3, 100, 1.8, 24, "fire_charge",
            2.0, "blaze_lantern_fireball_trail", "blaze_lantern_fireball_cast", "blaze_lantern_fireball_burst");
    private static final UUID HIM = new UUID(13, 1), BODY = new UUID(13, 2);
    /** The Fireball enchant at level II (60), the figure the summon file authored until 2026-12-22. */
    private static final SummonEnchants.AtCast LEVEL_TWO = SummonEnchants.AtCast.NONE.withFireball(60);

    private static SummonStore owned() {
        SummonStore store = new SummonStore();
        SummonDefinition def = new SummonDefinition("blaze_lantern_blaze", "blaze", "n", 160, 30, OptionalDouble.of(1.0),
                SummonSentryTest.sentry());
        store.place(SummonStore.Summon.cast(HIM, "blaze_lantern", BODY, def, 100, "fire"));
        return store;
    }

    private static Combatant body(long id, Side side, boolean passive) {
        return new Combatant(new CombatantSnapshot(new UUID(14, id), Vec3.ZERO, 1.74, true, side, 4, 0, 0, 0, 1, 0,
                passive), null);
    }

    // ---- the click ----

    @Test
    void theClick_passesUnlessHeRidesThisBodyAndItsRideHasAFireball_thenThrowsOrIsRefusedByItsClock() {
        assertEquals(SummonFireball.Click.PASS, SummonFireball.click(false, Optional.of(FIREBALL), true, 0), "not his ride of it");
        assertEquals(SummonFireball.Click.PASS, SummonFireball.click(true, Optional.empty(), true, 0),
                "a ridden summon with no fireball: the click is what it is unridden");
        assertEquals(SummonFireball.Click.PASS, SummonFireball.click(true, Optional.empty(), true, 50), "whatever its clock");
        assertEquals(SummonFireball.Click.THROW, SummonFireball.click(true, Optional.of(FIREBALL), true, 0));
        assertEquals(SummonFireball.Click.REFUSED, SummonFireball.click(true, Optional.of(FIREBALL), true, 1));
        assertEquals(SummonFireball.Click.REFUSED, SummonFireball.click(true, Optional.of(FIREBALL), true, 99));
    }

    // ---- the clock: its own, never the burst's ----

    @Test
    void theFireballClock_is100Ticks_ready1TickLate_never_andTheBurstClockIsUntouched() {
        SummonStore store = owned();
        assertEquals(0, store.fireballRemaining(BODY, 1000, 100), "never thrown: now");
        assertTrue(store.fireballThrown(BODY, 1000));
        assertEquals(99, store.fireballRemaining(BODY, 1001, 100), "1 tick later");
        assertEquals(1, store.fireballRemaining(BODY, 1099, 100), "99 ticks later");
        assertEquals(0, store.fireballRemaining(BODY, 1100, 100), "100 ticks later: ready");
        assertEquals(SummonSentry.NEVER, store.lastBurst(BODY), "a throw never starts the burst clock");
        store.burstBegan(BODY, 1050);
        assertEquals(50, store.fireballRemaining(BODY, 1050, 100), "a burst never moves the fireball clock");
        assertEquals(1050, store.lastBurst(BODY), "control: the burst clock moved");
    }

    @Test
    void theFireballClock_isAnOwnedBodysAndGoesWithIt() {
        SummonStore store = owned();
        assertFalse(store.fireballThrown(new UUID(13, 9), 10), "an unowned body keeps no clock");
        assertEquals(0, store.fireballClocks());
        store.fireballThrown(BODY, 10);
        assertEquals(1, store.fireballClocks());
        store.remove(BODY);
        assertEquals(0, store.fireballClocks(), "gone with the body");
        assertEquals(0, store.fireballRemaining(BODY, 11, 100));
    }

    // ---- how much ----

    @Test
    void theDamage_is60AtScore100_72At120WhereTheBoltIs36_andCarriesEmpower() {
        SummonDefinition def = new SummonDefinition("blaze_lantern_blaze", "blaze", "n", 160, 30, OptionalDouble.of(1.0),
                SummonSentryTest.sentry());
        SummonStore.Summon at100 = SummonStore.Summon.cast(HIM, "blaze_lantern", BODY, def, 100, "fire",
                LEVEL_TWO);   // RESTATED 2026-12-22 (the Fireball enchant, W2): the 60 is the enchant's level II, read at the cast
        SummonStore.Summon at120 = SummonStore.Summon.cast(HIM, "blaze_lantern", BODY, def, 120, "fire", LEVEL_TWO);
        assertEquals(30.0, at100.damage(), 0.0, "control: the bolt at 100");
        assertEquals(60.0, SummonFireball.damage(at100), 0.0);
        assertEquals(36.0, at120.damage(), 0.0, "control: the bolt at 120");
        assertEquals(72.0, SummonFireball.damage(at120), 0.0);
        assertEquals(60.0, SummonFireball.damage(SummonStore.Summon.cast(HIM, "blaze_lantern", BODY, def, 40, "fire", LEVEL_TWO)),
                0.0, "a score below the floor is clamped, as the bolt's is");
        SummonStore.Summon empowered = SummonStore.Summon.cast(HIM, "blaze_lantern", BODY, def, 120, "fire",
                new SummonEnchants.AtCast(15.0, 0.0, 0.0).withFireball(60));
        assertEquals(SummonFireball.damage(empowered) / 72.0, empowered.damage() / 36.0, 1e-12,
                "Empower multiplies the fireball as it multiplies the bolt");
        assertTrue(SummonFireball.damage(empowered) > 72.0, "and it does multiply it");
    }

    // ---- who ----

    @Test
    void theVictims_areMobsOnly_eachOnce_theStruckFirst_neverAPassiveBody_theSummonItselfOrAPlayer() {
        Combatant struck = body(1, Side.MOB, false);
        Combatant other = body(2, Side.MOB, false);
        Combatant player = body(3, Side.PLAYER, false);
        Combatant summon = body(4, Side.SUMMON, false);
        Combatant cow = body(5, Side.MOB, true);
        Combatant self = new Combatant(new CombatantSnapshot(BODY, Vec3.ZERO, 1.74, true, Side.MOB, 4, 0, 0, 0, 1, 0,
                false), null);
        List<Combatant> near = List.of(player, other, struck, summon, cow, self, other);
        List<UUID> ids = SummonFireball.victims(near, struck, BODY).stream().map(Combatant::id).toList();
        assertEquals(List.of(struck.id(), other.id()), ids, "the struck body once and first, the other mob once");
        assertEquals(List.of(other.id(), struck.id()),
                SummonFireball.victims(near, null, BODY).stream().map(Combatant::id).toList(),
                "ended on a block or its range: the query's order, each once");
        assertEquals(List.of(other.id()), SummonFireball.victims(List.of(cow, other), cow, BODY).stream()
                .map(Combatant::id).toList(), "a passive body struck is spared, as a saddle bolt spared it");
        assertEquals(List.of(struck.id()), SummonFireball.victims(List.of(), struck, BODY).stream().map(Combatant::id)
                .toList(), "the struck body is hit even when the query missed it");
    }

    // ---- the flight and the burst, flown through the real ProjectileFlight ----

    private record Flown(FakeWorld world, FakeWorld.Dummy blaze, List<String> bursts) {}

    private static Flown fly(FakeWorld world, Vec3 aim) {
        FakeWorld.Dummy blaze = new FakeWorld.Dummy(Vec3.ZERO);
        blaze.summon = true;
        world.entities.add(blaze);
        List<String> bursts = new ArrayList<>();
        assertTrue(SummonFireball.fly(world, blaze.asCaster(), Vec3.ZERO, aim, FIREBALL, () -> true,
                (point, struck, victims) -> bursts.add((struck == null ? "none" : struck.id()) + " "
                        + victims.stream().map(Combatant::id).toList() + " " + point.x())));
        world.advanceTicks(40);
        return new Flown(world, blaze, bursts);
    }

    @Test
    void theFlight_burstsOnAMob_andHitsTheMobsWithinTheRadius_notThePlayerOrTheOneOutside() {
        FakeWorld world = new FakeWorld();
        FakeWorld.Dummy rider = new FakeWorld.Dummy(new Vec3(2, 0, 0));
        rider.player = true;
        FakeWorld.Dummy zombie = new FakeWorld.Dummy(new Vec3(9, 0, 0));
        FakeWorld.Dummy beside = new FakeWorld.Dummy(new Vec3(10, 0, 2));
        FakeWorld.Dummy far = new FakeWorld.Dummy(new Vec3(15, 0, 0));
        world.entities.addAll(List.of(rider, zombie, beside, far));
        Flown f = fly(world, new Vec3(24, 0, 0));
        assertEquals(1, f.bursts().size(), "one burst");
        assertTrue(f.bursts().get(0).startsWith(zombie.id() + " [" + zombie.id() + ", " + beside.id() + "]"),
                "through the rider, struck the zombie, and hit it and the mob beside it: " + f.bursts());
        assertEquals(List.of("blaze_lantern_fireball_cast"), f.world().presented.subList(0, 1), "cast at the origin, once");
        assertEquals(Vec3.ZERO, f.world().presentedAt.get(0));
        assertEquals("blaze_lantern_fireball_burst", f.world().presented.getLast(), "the burst's visual, last");
        assertEquals(1, f.world().presented.stream().filter("blaze_lantern_fireball_burst"::equals).count());
        assertEquals(2.0, f.world().displayScalesEver.values().iterator().next(), 0.0, "its body: a display at 2.0");
        assertTrue(f.world().markers.isEmpty(), "its body is gone at the burst");
    }

    @Test
    void theFlight_burstsOnABlock_withNobodyStruck() {
        FakeWorld world = new FakeWorld();
        world.wallX = 6.5;
        FakeWorld.Dummy nearWall = new FakeWorld.Dummy(new Vec3(5.5, 0, 1));
        world.entities.add(nearWall);
        Flown f = fly(world, new Vec3(24, 0, 0));
        assertEquals(1, f.bursts().size());
        assertTrue(f.bursts().get(0).startsWith("none [" + nearWall.id() + "] 6.5"), "at the wall: " + f.bursts());
        assertTrue(f.world().markers.isEmpty());
    }

    @Test
    void theFlight_burstsAtTheEndOfItsRange_14TicksOut() {
        FakeWorld world = new FakeWorld();
        Flown f = fly(world, new Vec3(24, 0, 0));
        assertEquals(1, f.bursts().size(), "it bursts where its range ends: " + f.bursts());
        assertTrue(f.bursts().get(0).startsWith("none [] "), f.bursts().get(0));
        double x = Double.parseDouble(f.bursts().get(0).substring("none [] ".length()));
        assertEquals(14 * 1.8, x, 1e-9, "the end of the 14th step");
        assertEquals(14, f.world().castRayFrom.size(), "fourteen segments");
        assertTrue(f.world().markers.isEmpty());
    }

    @Test
    void theFlight_endedByLive_hasNoBurst_andItsBodyGoes() {
        FakeWorld world = new FakeWorld();
        FakeWorld.Dummy blaze = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(blaze);
        List<String> bursts = new ArrayList<>();
        boolean[] live = {true};
        SummonFireball.fly(world, blaze.asCaster(), Vec3.ZERO, new Vec3(24, 0, 0), FIREBALL, () -> live[0],
                (p, s, v) -> bursts.add("burst"));
        world.advanceTicks(3);
        live[0] = false;   // the summon is no longer owned: dismissed, replaced, his death, quit or world change
        world.advanceTicks(30);
        assertEquals(List.of(), bursts);
        assertTrue(world.markers.isEmpty(), "its body removed");
        assertFalse(SummonFireball.fly(world, blaze.asCaster(), Vec3.ZERO, Vec3.ZERO, FIREBALL, () -> true,
                (p, s, v) -> bursts.add("x")), "an aim at the origin flies nothing");
    }

    // ---- the record ----

    @Test
    void theFireballRecord_refusesEachBadValue_byItsKey() {
        assertEquals(14, FIREBALL.lifetimeTicks(), "24 / 1.8 = " + (24 / 1.8) + ": a real remainder rounds up");
        assertEquals("ride.fireball.cooldown_ticks must be at least 1, was 0", assertThrows(IllegalArgumentException.class,
                () -> new SummonDefinition.Fireball(3, 0, 1.8, 24, "fire_charge", 2.0, "t", "c", "b")).getMessage());
        assertEquals("ride.fireball.radius must be more than 0, was -1.0", assertThrows(IllegalArgumentException.class,
                () -> new SummonDefinition.Fireball(-1, 100, 1.8, 24, "fire_charge", 2.0, "t", "c", "b")).getMessage());
        assertEquals("ride.fireball.burst_visual is required", assertThrows(IllegalArgumentException.class,
                () -> new SummonDefinition.Fireball(3, 100, 1.8, 24, "fire_charge", 2.0, "t", "c", " ")).getMessage());
        assertEquals("ride.fireball.body_scale must be more than 0, was 0.0", assertThrows(IllegalArgumentException.class,
                () -> new SummonDefinition.Fireball(3, 100, 1.8, 24, "fire_charge", 0, "t", "c", "b")).getMessage());
    }

    @Test
    void aGuardsRideMayNotHaveAFireball() {
        SummonDefinition.Ride ride = new SummonDefinition.Ride(7, 1, 60, true, Optional.empty(), Optional.of(FIREBALL));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> new SummonDefinition("w", "wolf",
                "n", 100, 20, OptionalDouble.empty(), new SummonDefinition.Guard(8, 30, 72, 48, 20, 100,
                Optional.empty(), Optional.empty(), Optional.of(ride))));
        assertEquals("summon 'w' ride declares a fireball block, which only a sentry's ride has; this summon is a guard",
                e.getMessage());
    }

    // ---- B2 and B3: the bolt ----

    @Test
    void b2_theBoltsAt1_8_fly14Ticks_andAtMost25_2Blocks() {
        SummonDefinition.Sentry s = new SummonDefinition.Sentry(3, 50, 4, 20, 12, 24, 1.8, 4, 1.5, 2.0, 0.6, 16, "t", "v");
        assertEquals(14, s.boltLifetimeTicks());
        assertEquals(25.2, s.boltLifetimeTicks() * s.boltSpeed(), 1e-9, "the farthest a bolt flies: "
                + (s.boltLifetimeTicks() * s.boltSpeed()));
    }

    @Test
    void b3_aBoltBodyIsAnItemDisplayAtItsScale_andNoneIsTheTrailAlone() {
        ProjectileFlight.Look none = SummonSentry.boltLook("blaze_lantern_bolt_trail", Optional.empty());
        assertEquals(new ProjectileFlight.Look("blaze_lantern_bolt_trail", null), none, "exactly the look before");
        assertNull(none.item());
        assertEquals(0.0, none.scale(), 0.0);
        ProjectileFlight.Look lit = SummonSentry.boltLook("blaze_lantern_bolt_trail",
                Optional.of(new SummonDefinition.BoltBody("fire_charge", 0.6)));
        assertEquals(new ProjectileFlight.Look("blaze_lantern_bolt_trail", "fire_charge", null, 0.6), lit);
        assertEquals("bolt_scale must be more than 0, was 0.0", assertThrows(IllegalArgumentException.class,
                () -> new SummonDefinition.BoltBody("fire_charge", 0)).getMessage());
        assertEquals("bolt_item is required", assertThrows(IllegalArgumentException.class,
                () -> new SummonDefinition.BoltBody(" ", 0.6)).getMessage());
    }

    /** B3 flown: a bolt with a body spawns one display at its scale and removes it where it ends; one without, none. */
    @Test
    void b3_flown_aBodiedBoltSpawnsADisplayAndLeavesNone_aBareBoltSpawnsNothing() {
        FakeWorld world = new FakeWorld();
        FakeWorld.Dummy blaze = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(blaze);
        ProjectileFlight.launch(world, blaze.asCaster(), Side.SUMMON, Vec3.ZERO, new Vec3(1.8, 0, 0), 0, 14,
                SummonSentry.boltLook("t", Optional.of(new SummonDefinition.BoltBody("fire_charge", 0.6))), null,
                () -> true, (c, p) -> { });
        world.advanceTicks(20);
        assertEquals(1, world.markersEverSpawned.size());
        assertEquals(0.6, world.displayScalesEver.values().iterator().next(), 0.0);
        assertTrue(world.markers.isEmpty(), "removed at its end");
        FakeWorld bare = new FakeWorld();
        bare.entities.add(blaze);
        ProjectileFlight.launch(bare, blaze.asCaster(), Side.SUMMON, Vec3.ZERO, new Vec3(1.8, 0, 0), 0, 14,
                SummonSentry.boltLook("t", Optional.empty()), null, () -> true, (c, p) -> { });
        bare.advanceTicks(20);
        assertEquals(0, bare.markersEverSpawned.size(), "a summon that authors no bolt body flies none");
    }
}
