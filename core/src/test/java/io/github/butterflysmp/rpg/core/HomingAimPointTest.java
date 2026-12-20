package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HOMING SHOTS AIM AT THE BODY, NOT THE FEET (the seat's H1 to H3, 2026-11-29; Ben: "They are home to the feet of the
 * target and it doesn't look good").
 *
 * <p><b>THE GEOMETRY IS THE SERVER'S, NOT THIS FIXTURE'S DEFAULT.</b> Every flight row here turns on
 * {@code FakeWorld.boxHits} (a body is its 0.6-wide bounding box from the feet up, and the hit point is where the
 * segment ENTERS it: READ, {@code PaperCombatWorld.castRay}, {@code getHitPosition} at {@code RAY_SIZE} 0) and
 * {@code boxSearch} (the seek is a box: {@code getNearbyEntities(center, r, r, r)}). The shot leaves the shooter's EYE,
 * 1.62 above the feet he and the target stand on. The default fixture (a sphere at the feet, every body's height NaN)
 * cannot show where on a body a shot lands, which is the whole question.
 *
 * <p><b>THE MUTATIONS, RUN 2026-11-29 (the report carries each with its failing assertion):</b>
 * <pre>
 * MUT-H1-FEET       steer at position() again              -> the three body rows (hitY below the band)
 * MUT-H1-NOGUARD    bodyAimPoint's fallback guard removed  -> the table's NaN / infinite rows
 * MUT-H2-AIMPICK    nearestMob measures to bodyAimPoint    -> theChoiceIsStillMeasuredToTheFeet
 * MUT-H3-HITY       the trace prints aimY as hitY          -> theTraceLineNamesEveryField
 * </pre>
 */
class HomingAimPointTest {

    private static final double EYE = 1.62;
    private static final double ZOMBIE = 1.95;
    private static final double BABY_ZOMBIE = 0.99;      // READ, javap: Zombie.BABY_DIMENSIONS = scalable(0.49f, 0.99f)
    private static final double BABY_WIDTH = 0.49;
    private static final double SILVERFISH_WIDTH = 0.4; // READ, javap: EntityType silverfish sized(0.4f, 0.3f)
    private static final double SILVERFISH = 0.3;

    /** The shipped flights (content/weapons/*.yml at the branch's base; RevenantWispHomingTest has the wisp's). */
    record Flight(String name, double speed, double gravity, int lifetime, double lerp, double activation, double seek) {}

    static final Flight REPEATER = new Flight("revenant_repeater", 1.25, 0.0, 26, 0.45, 0.0, 6.0);
    static final Flight LANTERN = new Flight("living_lantern", 0.35, 0.0, 100, 0.45, 0.0, 7.0);   // 100: BEN 2026-12-19, 35 blocks (was 80)
    static final Flight PLUME = new Flight("dragons_plume", 2.5, 0.05, 120, 0.65, 15.0, 10.0);

    // ---------------------------------------------------------------- H1: the aim point, one pure function

    private static CombatantSnapshot body(Vec3 feet, double height) {
        return new CombatantSnapshot(UUID.randomUUID(), feet, EYE, true, MobHostility.Side.MOB, 1.0, 0.0, 0.0, 0.0,
                1.0, 0.0, false, Double.NaN, height);
    }

    /** H1's table. Only the height moves; a height that is not a finite number above 0 decides nothing (the feet). */
    @Test
    void theAimPointIsTheMiddleOfTheBody_andANonHeightFallsBackToTheFeet() {
        Vec3 feet = new Vec3(3.25, 64.0, -7.5);
        assertEquals(0.5, CombatantSnapshot.AIM_FRACTION, "the seat's placeholder");
        Object[][] table = {
                // height,                   expected y above the feet
                {ZOMBIE,                     0.975},     // a zombie (and a skeleton): 1.95
                {1.8,                        0.9},       // a player
                {BABY_ZOMBIE,                0.495},     // a baby zombie: 0.99 (NOT half a zombie: READ)
                {0.5,                        0.25},      // a 0.5-high body
                {SILVERFISH,                 0.15},      // a silverfish
                {0.0,                        0.0},       // height 0: the feet
                {-1.0,                       0.0},       // a negative: the feet
                {Double.NaN,                 0.0},       // unknown: the feet
                {Double.POSITIVE_INFINITY,   0.0},       // not a number of blocks: the feet
        };
        for (Object[] row : table) {
            double h = (double) row[0];
            Vec3 aim = body(feet, h).bodyAimPoint();
            assertEquals(feet.x(), aim.x(), 0.0, "x is the feet's, height " + h);
            assertEquals(feet.z(), aim.z(), 0.0, "z is the feet's, height " + h);
            assertEquals(feet.y() + (double) row[1], aim.y(), 1e-12, "height " + h);
        }
        // Every older constructor: NaN, so the feet -- the aim every flight had before H1.
        var old = new CombatantSnapshot(UUID.randomUUID(), feet, EYE, true, MobHostility.Side.MOB, 1.0, 0.0, 0.0, 0.0,
                1.0, 0.0, false, 100.0);
        assertTrue(Double.isNaN(old.bodyHeight()));
        assertEquals(feet, old.bodyAimPoint());
        // NOT the sight point (H2 keeps the sight line on the eye).
        assertEquals(feet.y() + EYE, body(feet, ZOMBIE).sightPoint().y(), 1e-12);
    }

    // ---------------------------------------------------------------- the flights

    /** What one shot did: the HOMING hit line's fields, or null on a miss. */
    record Hit(String victim, double aimY, double feetY, double height, double hitY) {}

    private static final Pattern LINE = Pattern.compile(
            "^HOMING hit shooter=(\\S+) victim=(\\S+) aimY=(\\S+) feetY=(\\S+) height=(\\S+) hitY=(\\S+) tick=(\\d+)$");

    static FakeWorld world(FakeWorld.Dummy... bodies) {
        var world = new FakeWorld();
        world.boxSearch = true;
        world.boxHits = true;
        for (var b : bodies) world.entities.add(b);
        return world;
    }

    static FakeWorld.Dummy mob(Vec3 feet, double height) {
        return mob(feet, height, 0.6);
    }

    /** A body of the server's box: {@code width} on x and z about its feet, {@code height} up; the snapshot carries it. */
    static FakeWorld.Dummy mob(Vec3 feet, double height, double width) {
        var d = new FakeWorld.Dummy(feet);
        d.height = height;
        d.width = width;
        d.bodyHeight = height;
        return d;
    }

    /** One shot from an eye 1.62 above y 0, down +x; the world's named lines carry the trace. */
    static FakeWorld shoot(Flight f, FakeWorld world) {
        var def = new AbilityDefinition("homing", "Homing", "undead", 0, ResourceCost.FREE,
                new CastSpec.Projectile(f.speed(), f.gravity(), f.lifetime(), null, null,
                        new CastSpec.Homing(f.lerp(), f.activation(), f.seek())),
                List.of(new EffectSpec.Damage(10, "undead")));
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(new FakeWorld.Dummy(Vec3.ZERO).snapshot(), def.id(),
                        new Aim(new Vec3(0, EYE, 0), new Vec3(1, 0, 0)), Set.of(def.id())));
        new CastExecutor(world).execute(success);
        world.advanceTicks(f.lifetime() + 5);
        return world;
    }

    static Hit hitOf(FakeWorld world) {
        Hit hit = null;
        for (String line : world.namedLines) {
            Matcher m = LINE.matcher(line);
            if (!m.matches()) continue;
            assertEquals(null, hit, "one HOMING hit line per shot: " + world.namedLines);
            hit = new Hit(m.group(2), Double.parseDouble(m.group(3)), Double.parseDouble(m.group(4)),
                    Double.parseDouble(m.group(5)), Double.parseDouble(m.group(6)));
        }
        return hit;
    }

    /**
     * THE BAND (the gate's rows 1 to 3 predict it): {@code hitY} INSIDE the body and NEARER ITS MIDDLE THAN ITS FEET,
     * i.e. above {@code feet + height/4} and at most {@code feet + height}. The wisp meets the box where it enters it,
     * which is on a face, so the band is the body's middle half and the top quarter, not a point.
     */
    static void assertInTheBody(Hit hit, double feetY, double height, String what) {
        assertTrue(hit != null, what + ": hit");
        assertEquals(feetY + height * CombatantSnapshot.AIM_FRACTION, hit.aimY(), 6e-4, what + ": aimY");
        assertEquals(feetY, hit.feetY(), 6e-4, what + ": feetY");
        assertEquals(height, hit.height(), 6e-4, what + ": height");
        assertTrue(hit.hitY() > feetY + height / 4 && hit.hitY() <= feetY + height + 6e-4,
                what + ": hitY " + hit.hitY() + " in (" + (feetY + height / 4) + ", " + (feetY + height) + "]");
    }

    /** Gate row 1's geometry (RR4's): the Repeater at a zombie 16 out and 4 off the line. */
    @Test
    void theRepeaterHitsAZombieOffTheLineInTheMiddleOfItsBody() {
        Hit hit = hitOf(shoot(REPEATER, world(mob(new Vec3(16, 0, 4), ZOMBIE))));
        System.out.println(String.format(Locale.ROOT, "HOMING-AIM repeater zombie (16,0,4): %s", hit));
        assertInTheBody(hit, 0.0, ZOMBIE, "repeater, zombie at (16, 0, 4)");
    }

    /** Gate row 2: the Living Lantern (slow, 0.35 a tick, seek 7), through the same shared steer. */
    @Test
    void theLanternHitsAZombieOffTheLineInTheMiddleOfItsBody() {
        Hit hit = hitOf(shoot(LANTERN, world(mob(new Vec3(12, 0, 4), ZOMBIE))));
        System.out.println(String.format(Locale.ROOT, "HOMING-AIM lantern zombie (12,0,4): %s", hit));
        assertInTheBody(hit, 0.0, ZOMBIE, "lantern, zombie at (12, 0, 4)");
    }

    /** The Plume: gravity 0.05, the arrow re-aimed after it falls, from 15 blocks out. The third shape, core only. */
    @Test
    void thePlumeHitsAZombieOffTheLineInTheMiddleOfItsBody() {
        Hit hit = hitOf(shoot(PLUME, world(mob(new Vec3(24, 0, 5), ZOMBIE))));
        System.out.println(String.format(Locale.ROOT, "HOMING-AIM plume zombie (24,0,5): %s", hit));
        assertInTheBody(hit, 0.0, ZOMBIE, "plume, zombie at (24, 0, 5)");
    }

    /** Gate row 3: short bodies, the eye well above them. The shot must not pass over them, and aims at THEIR middle. */
    @Test
    void shortBodiesAreHitAtTheirOwnMiddle() {
        Hit baby = hitOf(shoot(REPEATER, world(mob(new Vec3(16, 0, 4), BABY_ZOMBIE, BABY_WIDTH))));
        System.out.println(String.format(Locale.ROOT, "HOMING-AIM repeater baby zombie (16,0,4): %s", baby));
        assertInTheBody(baby, 0.0, BABY_ZOMBIE, "repeater, baby zombie");
        Hit fish = hitOf(shoot(REPEATER, world(mob(new Vec3(16, 0, 4), SILVERFISH, SILVERFISH_WIDTH))));
        System.out.println(String.format(Locale.ROOT, "HOMING-AIM repeater silverfish (16,0,4): %s", fish));
        assertTrue(fish != null, "the silverfish is hit, not flown over");
        assertEquals(SILVERFISH * CombatantSnapshot.AIM_FRACTION, fish.aimY(), 6e-4);
    }

    /**
     * CONTROL FOR THE BAND: the same shot at a body whose height the snapshot does NOT carry (NaN, so the feet, the aim
     * before H1) lands below it. So the band is something the aim point decides, not something any hit satisfies.
     */
    @Test
    void control_aShotSteeredAtTheFeetLandsBelowTheBand() {
        var feetOnly = mob(new Vec3(16, 0, 4), ZOMBIE);
        feetOnly.bodyHeight = Double.NaN;
        Hit hit = hitOf(shoot(REPEATER, world(feetOnly)));
        System.out.println(String.format(Locale.ROOT, "HOMING-AIM repeater, feet aim (control): %s", hit));
        assertTrue(hit != null, "it still hits (the box reaches the floor)");
        assertTrue(hit.hitY() <= ZOMBIE / 4, "below the band: hitY " + hit.hitY());
        // AND the trace's hitY is the IMPACT, not the aim: here they differ (aim 0.000, the box entered above it), which
        // no row whose aim and impact both sit in the band can show.
        assertTrue(hit.hitY() > hit.aimY() + 0.05, "hitY " + hit.hitY() + " is the impact, not the aim " + hit.aimY());
    }

    // ---------------------------------------------------------------- H2: what does not change

    /**
     * H2: THE SHIPPED TURN STILL REACHES WHAT ITS TEST SAYS, UNDER THE NEW AIM AND THE SERVER'S GEOMETRY.
     * {@code RevenantWispHomingTest}'s grid runs at the wisp's own height with a sphere at the feet (its bodies carry no
     * height, so its aim is unchanged by H1, and it stays green trivially). This is the same grid with the eye 1.62 above
     * the feet, zombie boxes, and the aim at the middle: the band the wisp test asserts, 0 to 6 off hit at every
     * distance, 6.5 and 7 missed. Printed, so the reading is in the log.
     */
    @Test
    void theRepeatersTurnStillReachesEveryOffsetZeroToSix_underTheNewAim() {
        double[] out = {8, 12, 16, 20, 24};
        StringBuilder grid = new StringBuilder();
        for (double x : out) {
            grid.append(" x").append((int) x).append('[');
            for (double z = 0; z <= 7; z += 0.5) {
                var m = mob(new Vec3(x, 0, z), ZOMBIE);
                shoot(REPEATER, world(m));
                grid.append(m.health < 100 ? '#' : '.');
            }
            grid.append(']');
        }
        System.out.println("HOMING-AIM-GRID lerp 0.45, eye 1.62, middle aim:" + grid);
        for (double x : out) {
            assertTrue(grid.toString().contains(" x" + (int) x + "[#############..]"), "one band at " + x + ":" + grid);
        }
    }

    /** Gate row 4: a body 9 off the line is still not hit; a passive body nearer is still not chosen. */
    @Test
    void choosingIsUnchanged_nineOffIsMissed_andAPassiveBodyIsNotChosen() {
        var far = mob(new Vec3(16, 0, 9), ZOMBIE);
        assertEquals(null, hitOf(shoot(REPEATER, world(far))), "9 off the line, outside the seek");
        assertEquals(100.0, far.health);

        var cow = mob(new Vec3(6, 0, -3), 1.4);
        cow.passive = true;
        var zombie = mob(new Vec3(16, 0, 4), ZOMBIE);
        Hit hit = hitOf(shoot(REPEATER, world(cow, zombie)));
        assertEquals(100.0, cow.health, "the passive cow, nearer, is not chosen");
        assertTrue(hit != null && hit.victim().equals("body1"), "the zombie past it is: " + hit);
    }

    /**
     * WHICH BODY IS CHOSEN IS STILL MEASURED TO THE FEET (H2). Two bodies beside the bolt's first steer point (1, 1.62,
     * 0): A, its feet 5.0 from that point and 6 tall, so its AIM point is 5.83 away; B, its feet 5.5 away and of no
     * height, so its aim point IS its feet. By the feet A is nearer; by the aim point B is (both executed below). The
     * first steered step turns toward A (+z).
     */
    @Test
    void theChoiceIsStillMeasuredToTheFeet() {
        var world = new FakeWorld();                    // a sphere seek: this row is about distance, not the box
        // the bolt's first steer is from (1.25, 1.62, 0). A: feet (1.25, 1.62, 5), height 6 -> aim (1.25, 4.62, 5).
        var a = mob(new Vec3(1.25, EYE, 5.0), 6.0);
        // B: feet (1.25, 1.62, -5.5), height NaN -> aim = feet.
        var b = new FakeWorld.Dummy(new Vec3(1.25, EYE, -5.5));
        world.entities.add(a);
        world.entities.add(b);
        // feet distances 5.0 and 5.5; aim distances sqrt(9 + 25) = 5.83 and 5.5. Executed, not predicted:
        Vec3 from = new Vec3(1.25, EYE, 0);
        assertTrue(a.snapshot().position().distanceSquared(from) < b.snapshot().position().distanceSquared(from));
        assertTrue(a.snapshot().bodyAimPoint().distanceSquared(from) > b.snapshot().bodyAimPoint().distanceSquared(from));
        shoot(new Flight("pick", 1.25, 0.0, 3, 0.45, 0.0, 8.0), world);
        List<Vec3> path = world.castRayFrom;
        Vec3 steered = path.get(2).subtract(path.get(1));
        assertTrue(steered.z() > 0, "turned toward A, the nearer by the feet: " + steered);
    }

    /**
     * GATE-homing-aim's FLIGHTS, EXECUTED (the gate's rows stand on this one): his eye 1.62 above the feet every body
     * stands on, facing +x; each body its server box (READ, javap: a zombie 0.6 x 1.95, a baby zombie 0.49 x 0.99, a cow
     * 0.9 x 1.4). HA1 h (16, 4), HA2 the Lantern at l (12, 4), HA3 the baby b (16, 4), HA4 m (16, 9) never reached and
     * the passive cow c (6, -3) never chosen with p (16, 4) hit, HA5 four shots at w (14, 4). Every hit inside its
     * body's band, and on the flight's own clock: a Repeater hit by its 26th segment, the Lantern's by its 80th.
     */
    @Test
    void theGatesFlights() {
        record Row(String name, Flight f, Vec3 feet, double height, double width) {}
        List<Row> hits = List.of(
                new Row("HA1 h", REPEATER, new Vec3(16, 0, 4), ZOMBIE, 0.6),
                new Row("HA2 l", LANTERN, new Vec3(12, 0, 4), ZOMBIE, 0.6),
                new Row("HA3 b", REPEATER, new Vec3(16, 0, 4), BABY_ZOMBIE, BABY_WIDTH),
                new Row("HA5 w", REPEATER, new Vec3(14, 0, 4), ZOMBIE, 0.6));
        for (Row r : hits) {
            var body = mob(r.feet(), r.height(), r.width());
            var world = shoot(r.f(), world(body));
            Hit hit = hitOf(world);
            long tick = Long.parseLong(world.namedLines.stream().filter(l -> l.startsWith("HOMING")).findFirst()
                    .orElseThrow().replaceAll(".* tick=", ""));
            System.out.println(String.format(Locale.ROOT, "HOMING-AIM-GATE %s: %s tick=%d", r.name(), hit, tick));
            assertInTheBody(hit, 0.0, r.height(), r.name());
            assertTrue(tick >= 0 && tick < r.f().lifetime(), r.name() + ": on the flight's clock, " + tick);
            assertTrue(body.health < 100, r.name() + ": the body was dealt the hit");
        }
        var m = mob(new Vec3(16, 0, 9), ZOMBIE);
        var mWorld = shoot(REPEATER, world(m));
        assertEquals(null, hitOf(mWorld), "HA4 m: no HOMING line");
        assertEquals(100.0, m.health, "HA4 m: untouched");
        var cow = mob(new Vec3(6, 0, -3), 1.4, 0.9);
        cow.passive = true;
        var p = mob(new Vec3(16, 0, 4), ZOMBIE);
        Hit pHit = hitOf(shoot(REPEATER, world(cow, p)));
        assertEquals(100.0, cow.health, "HA4 c: the cow is not chosen");
        assertTrue(pHit != null && pHit.victim().equals("body1"), "HA4 p: the zombie past it is: " + pHit);
        assertInTheBody(pHit, 0.0, ZOMBIE, "HA4 p");
    }

    // ---------------------------------------------------------------- H3: the trace

    /** The trace line, pinned field by field (the gate reads it by NAMED FIELDS). */
    @Test
    void theTraceLineNamesEveryField() {
        assertEquals("HOMING hit shooter=Ben victim=zombie aimY=64.975 feetY=64.000 height=1.950 hitY=65.123 tick=4242",
                ProjectileFlight.homingHitLine("Ben", "zombie", 64.975, 64.0, 1.95, 65.1234, 4242));
        assertEquals("HOMING hit shooter=Ben victim=zombie aimY=64.000 feetY=64.000 height=NaN hitY=64.100 tick=1",
                ProjectileFlight.homingHitLine("Ben", "zombie", 64.0, 64.0, Double.NaN, 64.1, 1));
    }

    /** A flight with no seek prints no HOMING line: it is a homing trace, not a hit trace. */
    @Test
    void aStraightShotPrintsNoHomingLine() {
        var world = world(mob(new Vec3(8, 0, 0), ZOMBIE));
        var def = new AbilityDefinition("straight", "Straight", "undead", 0, ResourceCost.FREE,
                new CastSpec.Projectile(1.25, 0.0, 26, null, null, null), List.of(new EffectSpec.Damage(10, "undead")));
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        new CastExecutor(world).execute(assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(new FakeWorld.Dummy(Vec3.ZERO).snapshot(), def.id(),
                        new Aim(new Vec3(0, 1.0, 0), new Vec3(1, 0, 0)), Set.of(def.id()))));
        world.advanceTicks(30);
        assertTrue(world.entities.get(0).health < 100, "CONTROL: it hit");
        assertFalse(world.namedLines.stream().anyMatch(l -> l.startsWith("HOMING")), world.namedLines.toString());
    }
}
