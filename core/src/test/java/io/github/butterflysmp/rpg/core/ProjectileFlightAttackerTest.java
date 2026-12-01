package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * THE FLIGHT'S ATTACKER SIDE (the Blaze Lantern brief's M5; the seat's addendum 1, 2026-12-01: "a launch overload that
 * takes the attacker side; every existing caller unchanged, with a test that an existing launch still flies as PLAYER").
 *
 * <p>The line: a PLAYER-side body 3 east, a passive cow 6 east, a hostile mob 9 east, all on the bolt's path. FakeWorld's
 * castRay passes a body the one table refuses to the attacker (Q3), exactly as the server's does.
 */
class ProjectileFlightAttackerTest {

    private record Fixture(FakeWorld world, FakeWorld.Dummy shooter, FakeWorld.Dummy player, FakeWorld.Dummy cow,
                           FakeWorld.Dummy mob, List<UUID> struck) {}

    private static Fixture line() {
        FakeWorld world = new FakeWorld();
        FakeWorld.Dummy shooter = new FakeWorld.Dummy(Vec3.ZERO);
        FakeWorld.Dummy player = new FakeWorld.Dummy(new Vec3(3, 0, 0));
        player.player = true;
        FakeWorld.Dummy cow = new FakeWorld.Dummy(new Vec3(6, 0, 0));
        cow.passive = true;
        FakeWorld.Dummy mob = new FakeWorld.Dummy(new Vec3(9, 0, 0));
        world.entities.add(shooter);
        world.entities.add(player);
        world.entities.add(cow);
        world.entities.add(mob);
        return new Fixture(world, shooter, player, cow, mob, new ArrayList<>());
    }

    private static ProjectileFlight.Impact recordInto(List<UUID> struck) {
        return (Combatant target, Vec3 point) -> struck.add(target == null ? null : target.id());
    }

    @Test
    void anExistingLaunch_stillFliesAsPlayer_andEndsOnThePlayerSideBody() {
        Fixture f = line();
        ProjectileFlight.launch(f.world(), f.shooter().asCaster(), Vec3.ZERO, new Vec3(1.2, 0, 0), 0, 20,
                ProjectileFlight.Look.NONE, null, recordInto(f.struck()));
        f.world().advanceTicks(25);
        assertEquals(List.of(f.player().id()), f.struck(),
                "PLAYER -> PLAYER on PROJECTILE lands today (PvpPath, unruled): the first body is the player");
    }

    @Test
    void theSummonOverload_passesThroughThePlayer_andStrikesTheCow_theFirstMobOnItsPath() {
        Fixture f = line();
        ProjectileFlight.launch(f.world(), f.shooter().asCaster(), MobHostility.Side.SUMMON, Vec3.ZERO,
                new Vec3(1.2, 0, 0), 0, 20, ProjectileFlight.Look.NONE, null, () -> true, recordInto(f.struck()));
        f.world().advanceTicks(25);
        // The addendum's "UNCHANGED, REPORTED": harms(SUMMON, MOB) ignores passive, so a cow on the path is struck.
        assertEquals(List.of(f.cow().id()), f.struck());
    }

    @Test
    void theSummonOverload_endsAfterItsLifetime_whenNothingIsOnItsPath() {
        FakeWorld world = new FakeWorld();
        FakeWorld.Dummy shooter = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(shooter);
        List<UUID> struck = new ArrayList<>();
        ProjectileFlight.launch(world, shooter.asCaster(), MobHostility.Side.SUMMON, Vec3.ZERO, new Vec3(1.2, 0, 0), 0,
                20, ProjectileFlight.Look.NONE, null, () -> true, recordInto(struck));
        world.advanceTicks(30);
        assertEquals(java.util.Arrays.asList((UUID) null), struck, "one end, at nobody");
        assertEquals(20, world.castRayFrom.size(), "twenty segments: 24 blocks at 1.2");
    }
}
