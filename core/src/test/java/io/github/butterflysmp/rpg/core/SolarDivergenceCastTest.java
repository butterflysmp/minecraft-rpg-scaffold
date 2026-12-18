package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.PulseLine;
import io.github.butterflysmp.rpg.core.ultimate.WindowAttacks;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * F1 to F3, F5, R14 (the seat's build brief, Solar Divergence part 3, 2026-12-15): the fireball and the crash's blast run
 * through the real {@link CastExecutor}, on Solar Flare's own path, and read off each dummy's health and the lines. The
 * fixture is the shipped attack's numbers ({@code WindowAttacksTest}'s): range 20 at 2.0 a tick, 5 and 200; 8 and 260.
 *
 * <p>As in {@code SolarFlareCastTest}: the caster stands at the origin facing EAST with his eye 1.62 up, every body at that
 * height, the clock from 0 in the server's phases.
 */
class SolarDivergenceCastTest {

    private static final CastSpec.Window.Fireball FIREBALL =
            new CastSpec.Window.Fireball(20.0, 2.0, "solar_flare_trail", "fire_charge", 2.5, "solar_flare_cast", 5.0,
                    "solar_flare_burst", 200.0);
    private static final CastSpec.Window.Crash CRASH = new CastSpec.Window.Crash(1.5, 8.0, 260.0, null);

    private record Report(Vec3 point, String cause, long tick) {}

    private static FakeWorld world() {
        var world = new FakeWorld();
        world.serverPhases = true;
        return world;
    }

    private static FakeWorld.Dummy body(FakeWorld world, double x, double y, double z) {
        var d = new FakeWorld.Dummy(new Vec3(x, y, z));
        d.health = 1000;
        world.entities.add(d);
        return d;
    }

    private static FakeWorld.Dummy caster(FakeWorld world) {
        var c = body(world, 0, 0, 0);
        c.player = true;
        return c;
    }

    private static Aim eye(FakeWorld.Dummy c) {
        return new Aim(c.position().add(new Vec3(0, c.eyeHeight, 0)), c.facing);
    }

    /** The fire, as the window's hook makes it: the fireball's cast, executed with a burst report. */
    private static List<Report> fire(FakeWorld world, FakeWorld.Dummy him, AbilityDefinition shot) {
        List<Report> reports = new ArrayList<>();
        new CastExecutor(world).onBurst((point, cause) -> reports.add(new Report(point, cause, world.now())))
                .execute(new AbilityService.CastResult.Success(shot, him.snapshot(), eye(him), false));
        return reports;
    }

    private static List<String> texts(FakeWorld world, PulseLine.Event event) {
        return world.pulseLines.stream().filter(p -> p.line().event() == event)
                .map(p -> p.text().replaceAll(" caster=\\S+", "").replaceAll(" target=\\S+ \\S+", "")).toList();
    }

    // ============================================================== F1, F2, F3: the fireball

    /**
     * F1, F2, F3: one shot due east, bursting at the end of its range, 20.000 blocks from his eye (PRE-RULED: the lifetime
     * is tied to content's 20 blocks), on its launch tick + 9 (the 10th step, the launch tick's inline step the first).
     * Its burst strikes a mob 4.9 from the point for 200 fire, never one 5.1 away, never a player, never him (R14). The
     * report carries the point and the cause, once, on the burst's own tick. Forces red: a lifetime off by one step, a
     * radius of the crash's, a burst that strikes a player.
     */
    @Test
    void theFireballBurstsTwentyBlocksOutFor200WithinFive_andReportsItsPointAndCauseOnItsTick() {
        var world = world();
        var him = caster(world);
        var in = body(world, 24.9, 1.62, 0);
        var out = body(world, 25.1, 1.62, 0);
        var other = body(world, 21, 1.62, 1);
        other.player = true;
        List<Report> reports = fire(world, him, WindowAttacks.fireballAbility("solar_divergence", "fire", FIREBALL));
        world.advanceTicks(30);
        assertEquals(List.of("SOLAR_DIVERGENCE shot n=1 dir=-90.000 -0.000 tick=0"), texts(world, PulseLine.Event.SHOT));
        assertEquals(List.of("SOLAR_DIVERGENCE burst n=1 cause=range origin=20.000 1.620 0.000 tick=9"),
                texts(world, PulseLine.Event.BURST));
        assertEquals(List.of(new Report(new Vec3(20.0, 1.62, 0.0), "range", 9)), reports);
        assertEquals(800.0, in.health, 1e-9);
        assertEquals(1000.0, out.health);
        assertEquals(1000.0, other.health, "R14: never a player");
        assertEquals(1000.0, him.health, "never him");
    }

    /** F3: a mob in its path stops it there: the burst is at the mob's feet, and the report says "mob". */
    @Test
    void aMobInThePathStopsItAndTheReportSaysMob() {
        var world = world();
        var him = caster(world);
        var mob = body(world, 8, 1.62, 0);
        List<Report> reports = fire(world, him, WindowAttacks.fireballAbility("solar_divergence", "fire", FIREBALL));
        world.advanceTicks(30);
        assertEquals(1, reports.size());
        assertEquals("mob", reports.get(0).cause());
        assertEquals(mob.position(), reports.get(0).point());
        assertEquals(800.0, mob.health, 1e-9);
    }

    /**
     * F3: SOLAR FLARE IS AS IT WAS. Its shipped shape ({@code SolarFlareCastTest.FLARE}, 100 a burst here) cast twice in two
     * worlds, one executor with the report and one without: every pulse line and every body's health the same, and the
     * report heard all three bursts at the wall (x 10), on 4, 14 and 24. Forces red: a burst the report changes.
     */
    @Test
    void solarFlaresBurstsAreUnchangedByTheReport() {
        AbilityDefinition flare = new AbilityDefinition("solar_flare", "Solar Flare", "fire", 4200, ResourceCost.FREE,
                SolarFlareCastTest.FLARE, List.of(new EffectSpec.Damage(100, "fire")));
        List<List<String>> lines = new ArrayList<>();
        List<Double> health = new ArrayList<>();
        List<Report> heard = new ArrayList<>();
        for (boolean report : List.of(false, true)) {
            var world = world();
            world.wallX = 10;
            var him = caster(world);
            var in = body(world, 15.9, 1.62, 0);
            var executor = new CastExecutor(world);
            if (report) executor.onBurst((point, cause) -> heard.add(new Report(point, cause, world.now())));
            executor.execute(new AbilityService.CastResult.Success(flare, him.snapshot(), eye(him), false));
            world.advanceTicks(60);
            lines.add(world.pulseLines.stream().map(p -> p.text().replaceAll(" caster=\\S+", "").replaceAll("[0-9a-f]{8}-[0-9a-f-]{27}", "<body>")).toList());
            health.add(in.health);
        }
        assertEquals(lines.get(0), lines.get(1));
        assertEquals(10, lines.get(0).size(), lines.get(0).toString());
        assertEquals(List.of(700.0, 700.0), health);
        assertEquals(List.of(new Report(new Vec3(10, 1.62, 0), "block", 4), new Report(new Vec3(10, 1.62, 0), "block", 14),
                new Report(new Vec3(10, 1.62, 0), "block", 24)), heard);
    }

    // ============================================================== F5, R14: the crash's blast

    /**
     * F5, R14: the blast at the point it is given, his live feet where he came to rest (30, 0, 0), NOT where the snapshot
     * stood (the origin): a mob 7.9 from the point takes 260 fire, one 8.1 away nothing, one beside the snapshot nothing,
     * a player beside the point nothing. Its pulse line names the point. Forces red: the blast at the snapshot's position.
     */
    @Test
    void theBlastStrikesWithinEightOfThePointItIsGiven() {
        var world = world();
        var him = caster(world);
        var in = body(world, 37.9, 0, 0);
        var out = body(world, 38.1, 0, 0);
        var bySnapshot = body(world, 1, 0, 0);
        var other = body(world, 31, 0, 0);
        other.player = true;
        new CastExecutor(world).blastAt(new AbilityService.CastResult.Success(
                WindowAttacks.crashAbility("solar_divergence", "fire", CRASH), him.snapshot(), eye(him), false),
                new Vec3(30, 0, 0));
        world.advanceTicks(5);
        assertEquals(List.of("SOLAR_DIVERGENCE_CRASH pulse n=1 tick=0 origin=30.000 0.000 0.000"),
                texts(world, PulseLine.Event.PULSE));
        assertEquals(740.0, in.health, 1e-9);
        assertEquals(1000.0, out.health);
        assertEquals(1000.0, bySnapshot.health);
        assertEquals(1000.0, other.health, "R14: never a player");
        assertEquals(1000.0, him.health);
    }

    // ============================================================== THE CASTER INSIDE HIS OWN BURST AND BLAST

    /**
     * GATE-solar-divergence (the seat's Amendment 3, item 3, 2026-12-17): the caster is skipped BY HIS ID in
     * {@code CastExecutor.ringPass} ({@code c.id().equals(caster.id())}), which both the burst and the blast reach. The
     * caster here is a MOB-side body (not a player), so the side table would strike him: only the id skip spares him, and a
     * mutation that drops it turns this red. CONTROL: a hostile body at his distance from the point is struck.
     */
    private static FakeWorld.Dummy mobSideCaster(FakeWorld world) {
        return body(world, 0, 0, 0);   // player=false: the side table alone would not spare him
    }

    /** His own burst: a mob 3 ahead stops the fireball, which bursts at its feet, 3 from him; he is untouched. */
    @Test
    void theCasterInsideHisOwnBurstIsUntouched_aHostileAtHisDistanceIsStruck() {
        var world = world();
        var him = mobSideCaster(world);
        var stopper = body(world, 3, 1.62, 0);
        var control = body(world, 3, 1.62, 3);   // 3 from the burst point, as he is
        List<Report> reports = fire(world, him, WindowAttacks.fireballAbility("solar_divergence", "fire", FIREBALL));
        world.advanceTicks(30);
        assertEquals(1, reports.size());
        assertEquals("mob", reports.get(0).cause());
        assertEquals(new Vec3(3, 1.62, 0), reports.get(0).point());
        assertEquals(800.0, stopper.health, 1e-9);
        assertEquals(800.0, control.health, 1e-9, "the control: a hostile 3 from the burst is struck");
        assertEquals(1000.0, him.health, "the caster, 3 from his own burst, is untouched");
    }

    /** His own blast, at his own feet as it always is in the game: he is untouched; a hostile 2 away is struck. */
    @Test
    void theCasterAtHisOwnBlastsOriginIsUntouched_aHostileBesideItIsStruck() {
        var world = world();
        var him = mobSideCaster(world);
        var control = body(world, 2, 0, 0);
        new CastExecutor(world).blastAt(new AbilityService.CastResult.Success(
                WindowAttacks.crashAbility("solar_divergence", "fire", CRASH), him.snapshot(), eye(him), false),
                him.position());
        world.advanceTicks(5);
        assertEquals(740.0, control.health, 1e-9, "the control: a hostile 2 from the blast is struck");
        assertEquals(1000.0, him.health, "the caster at his own blast's origin is untouched");
    }

    /** blastAt takes one instant front only. */
    @Test
    void blastAtRefusesAnythingButOneInstantFront() {
        var world = world();
        var him = caster(world);
        var travelling = new AbilityDefinition("x", "x", "fire", 0, ResourceCost.FREE,
                new CastSpec.Pulses(1, 1, 8.0, 4, null, null), List.of(new EffectSpec.Damage(1, "fire")));
        assertThrows(IllegalArgumentException.class, () -> new CastExecutor(world).blastAt(
                new AbilityService.CastResult.Success(travelling, him.snapshot(), eye(him), false), Vec3.ZERO));
    }
}
