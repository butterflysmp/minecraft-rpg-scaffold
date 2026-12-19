package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE POUNCE'S ARC (the Skreel Spear, K2, 2026-12-18): the client's tick loop, as {@link PounceArc} runs it with the
 * constants READ from the pinned 26.3 jar, EXECUTED here, never derived by hand. The brief's STOP: a single impulse must land
 * a player within about 1.5 blocks of the aim on level ground at 12 blocks.
 */
class PounceArcTest {

    /** The Skreel's authored launch_vertical (content/mobs/skreel.yml), and the spear's. */
    static final double SKREEL_VERTICAL = 1.2;

    /** The constants, as the float arithmetic of travelInAir produces them (executed values, pinned). */
    @Test
    void theConstantsAreTheJarsFloatArithmetic() {
        assertEquals(0.9100000262260437, PounceArc.AIR_HORIZONTAL);
        assertEquals((double) 0.91f, PounceArc.AIR_HORIZONTAL);
        assertEquals(0.546000063419342, PounceArc.TAKE_OFF_HORIZONTAL);
        assertEquals(0.9800000190734863, PounceArc.VERTICAL_DRAG);
        assertEquals((double) 0.98f, PounceArc.VERTICAL_DRAG, "the Skreel's own MobPounce.AIR_DRAG");
        assertEquals(0.08, PounceArc.GRAVITY);
    }

    /**
     * THE EXECUTED TABLE, the whole grid: launch_vertical 1.2 on level ground at 4, 8 and 12 blocks. Every row: 29 ticks of
     * flight, an apex of 8.188 blocks (the Skreel's "rises 8.19 blocks and comes down 29 ticks later", MobPounce), the
     * touchdown ON the aim (error under 1e-9 block), and the rest point after the slide on a default block 0.047, 0.098 and
     * 0.151 blocks past it. Under the brief's 1.5 at 12: NO STOP.
     */
    @Test
    void aSingleImpulseTouchesDownOnTheAimAtFourEightAndTwelve() {
        double[] distance = {4, 8, 12};
        double[] speed = {0.602950, 1.205901, 1.808851};
        double[] restPast = {0.047115, 0.098402, 0.151021};
        for (int i = 0; i < distance.length; i++) {
            PounceArc.Launch launch = PounceArc.solve(Vec3.ZERO, new Vec3(distance[i], 0, 0), SKREEL_VERTICAL);
            assertEquals(29, launch.ticks(), "row " + distance[i]);
            assertEquals(8.187664, launch.apex(), 1e-6, "row " + distance[i]);
            assertEquals(speed[i], launch.velocity().x(), 1e-6, "row " + distance[i]);
            assertEquals(SKREEL_VERTICAL, launch.velocity().y(), "row " + distance[i]);
            assertEquals(0.0, launch.velocity().z(), "row " + distance[i]);
            PounceArc.Path path = PounceArc.simulate(launch.velocity().x(), SKREEL_VERTICAL, 0);
            assertEquals(29, path.touchdownTick(), "row " + distance[i]);
            assertEquals(distance[i], path.touchdown(), 1e-9, "row " + distance[i] + ": the touchdown is on the aim");
            assertEquals(restPast[i], path.rest() - distance[i], 1e-6, "row " + distance[i] + ": the slide");
            assertTrue(Math.abs(path.rest() - distance[i]) < 1.5, "the brief's STOP bound");
        }
    }

    /** The take-off tick is the one on the ground: a solve that forgot it (air drag on tick 1) reaches 10.390 blocks per unit speed, not 6.634. */
    @Test
    void theTakeOffTickKeepsTheGroundsShare() {
        assertEquals(1 + 0.546000063419342, PounceArc.reachPerSpeed(2), 1e-12);
        double unit = PounceArc.reachPerSpeed(29);
        assertEquals(6.634046, unit, 1e-6);
        double allAir = 0;
        double v = 1;
        for (int n = 0; n < 29; n++) { allAir += v; v *= PounceArc.AIR_HORIZONTAL; }
        assertEquals(10.390076, allAir, 1e-6);
    }

    /** An aim along a diagonal is reached along it; straight above or below him, he goes straight up. */
    @Test
    void theLaunchPointsAlongTheLineToTheAim() {
        PounceArc.Launch l = PounceArc.solve(new Vec3(10, 64, 10), new Vec3(16, 64, 18), SKREEL_VERTICAL);
        assertEquals(10.0, l.horizontal(), 1e-12);
        assertEquals(0.6, l.velocity().x() / Math.hypot(l.velocity().x(), l.velocity().z()), 1e-12);
        assertEquals(0.8, l.velocity().z() / Math.hypot(l.velocity().x(), l.velocity().z()), 1e-12);
        PounceArc.Launch up = PounceArc.solve(new Vec3(1, 2, 3), new Vec3(1, 2, 3), SKREEL_VERTICAL);
        assertEquals(new Vec3(0, SKREEL_VERTICAL, 0), up.velocity());
    }

    /** An aim on a higher block lands sooner; one lower, later; one too deep is planned at the bound. */
    @Test
    void theAimsHeightMovesTheTouchdownTick() {
        assertEquals(29, PounceArc.flight(SKREEL_VERTICAL, 0).ticks());
        assertTrue(PounceArc.flight(SKREEL_VERTICAL, 3).ticks() < 29);
        assertTrue(PounceArc.flight(SKREEL_VERTICAL, -3).ticks() > 29);
        assertEquals(PounceArc.MAX_FLIGHT_TICKS, PounceArc.flight(SKREEL_VERTICAL, -1000).ticks());
        // An aim above the arc's top is met by the first falling tick: he lands short, where he lands.
        assertEquals(PounceArc.flight(SKREEL_VERTICAL, 8.18).ticks(), PounceArc.flight(SKREEL_VERTICAL, 50).ticks());
    }

    /** The clamp: at most `range` blocks horizontally, along the same line, its height kept; within range, unchanged. */
    @Test
    void theAimIsClampedToTheRangeHorizontally() {
        Vec3 feet = new Vec3(0, 64, 0);
        assertEquals(new Vec3(12, 70, 0), PounceArc.clampAim(feet, new Vec3(20, 70, 0), 12));
        Vec3 diag = PounceArc.clampAim(feet, new Vec3(30, 60, 40), 12);
        assertEquals(12.0, Math.hypot(diag.x(), diag.z()), 1e-12);
        assertEquals(7.2, diag.x(), 1e-12);
        assertEquals(60.0, diag.y());
        Vec3 inside = new Vec3(3, 64, 4);
        assertEquals(inside, PounceArc.clampAim(feet, inside, 12));
    }

    /**
     * K8: the probe under a CLAMPED aim starts at his line of sight's height at `range`: a body 36 out and 20 up, from an
     * eye at 65.62, is looked for under 65.62 + 20 x 12/36 = 72.287, not at 85.62. An aim within range answers its own
     * height; one straight above him (no horizontal distance) answers its own height with no division.
     */
    @Test
    void theProbeUnderAClampedAimStartsOnHisLineOfSight() {
        Vec3 eye = new Vec3(0, 65.62, 0);
        Vec3 far = new Vec3(36, 85.62, 0);
        assertTrue(PounceArc.clamps(new Vec3(0, 64, 0), far, 12));
        assertEquals(65.62 + 20.0 * 12.0 / 36.0, PounceArc.probeStartY(eye, far, 12), 1e-12);
        Vec3 near = new Vec3(5, 70, 5);
        assertFalse(PounceArc.clamps(new Vec3(0, 64, 0), near, 12));
        assertEquals(70.0, PounceArc.probeStartY(eye, near, 12));
        Vec3 above = new Vec3(0, 90, 0);
        assertEquals(90.0, PounceArc.probeStartY(eye, above, 12));
        assertTrue(Double.isFinite(PounceArc.probeStartY(eye, eye, 12)));
        // Zero distance through the whole chain: no clamp, no NaN, straight up.
        Vec3 feet = new Vec3(1, 64, 1);
        assertFalse(PounceArc.clamps(feet, feet, 12));
        assertEquals(feet, PounceArc.clampAim(feet, feet, 12));
        PounceArc.Launch l = PounceArc.solve(feet, feet, SKREEL_VERTICAL);
        assertTrue(Double.isFinite(l.velocity().x()) && Double.isFinite(l.velocity().z()));
        assertEquals(new Vec3(0, SKREEL_VERTICAL, 0), l.velocity());
    }

    /** K8: the probe's answer: the block it met; nothing met, or a probe that started inside a block, is his feet. */
    @Test
    void theGroundUnderTheAimFallsBackToHisFeet() {
        assertEquals(61.0, PounceArc.groundY(61.0, false, 64.0));
        assertEquals(64.0, PounceArc.groundY(null, false, 64.0), "nothing within the probe's reach");
        assertEquals(64.0, PounceArc.groundY(61.0, true, 64.0), "the probe started inside a block");
        assertEquals(64.0, PounceArc.groundY(Double.NaN, false, 64.0), "never a NaN");
    }

    /**
     * K6: the landing strikes only with the SAME weapon id that launched in the main hand; a swap in the air (another
     * weapon, or nothing of ours) strikes nothing, with the reason. Forces red: a rule that strikes whatever he holds.
     */
    @Test
    void theLandingStrikesOnlyWithTheLaunchingWeaponInHand() {
        assertEquals(java.util.Optional.empty(),
                PounceArc.landingRefusal("skreel_spear", java.util.Optional.of("skreel_spear")));
        assertEquals(java.util.Optional.of("spear_not_in_hand"),
                PounceArc.landingRefusal("skreel_spear", java.util.Optional.of("netherite_sword")));
        assertEquals(java.util.Optional.of("spear_not_in_hand"),
                PounceArc.landingRefusal("skreel_spear", java.util.Optional.empty()));
        assertEquals("POUNCE nohit player=Ben weapon=skreel_spear held=netherite_sword reason=spear_not_in_hand",
                PounceArc.noHitLine("Ben", "skreel_spear", java.util.Optional.of("netherite_sword"), "spear_not_in_hand"));
    }

    /** The landing cast: one instant front of the radius, the trigger's own on_hit, free, its land visual as the pulse. */
    @Test
    void theLandingIsOneInstantFrontCarryingTheTriggersOnHit() {
        CastSpec.Pounce spec = new CastSpec.Pounce(20, 12, 1.2, 3.0, 0.7, 0.4, null, 0, null, null, null, "land");
        List<EffectSpec> onHit = List.of(new EffectSpec.Damage(40, "kinetic"));
        AbilityDefinition trigger = new AbilityDefinition("skreel_spear/sneak_charge", "Pounce", "kinetic", 120,
                new ResourceCost("strength", 10), spec, onHit);
        AbilityDefinition land = PounceArc.landingAbility(trigger, spec);
        assertEquals("skreel_spear/sneak_charge_land", land.id());
        assertEquals(new CastSpec.Pulses(1, 1, 3.0, 0, null, "land"), land.cast());
        assertEquals(onHit, land.onHit());
        assertEquals(ResourceCost.FREE, land.cost());
        assertEquals(0, land.cooldownTicks());
    }

    /** The Skreel's push: 0.7 away along the level, 0.4 up; straight up over the point. */
    @Test
    void thePushIsTheSkreels() {
        CastSpec.Pounce spec = new CastSpec.Pounce(20, 12, 1.2, 3.0, 0.7, 0.4, null, 0, null, null, null, null);
        Vec3 p = PounceArc.push(new Vec3(0, 64, 0), new Vec3(0, 65, 2), spec);
        assertEquals(new Vec3(0, 0.4, 0.7), p);
        assertEquals(new Vec3(0, 0.4, 0), PounceArc.push(Vec3.ZERO, Vec3.ZERO, spec));
    }
}
