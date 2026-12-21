package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.*;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.AttackCharge;
import io.github.butterflysmp.rpg.core.combat.ChunkTraversal;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Resolving an aim into an impact: Self, Melee, Ray. */
class CastExecutorTest {

    private static final Aim FORWARD = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));

    private static AbilityDefinition ability(CastSpec cast, EffectSpec... onHit) {
        return new AbilityDefinition("test", "Test", "fire",
                0, ResourceCost.FREE, cast, List.of(onHit));
    }

    /** The same, plus a cast visual -- the on_cast hook, whose whole point is WHEN it fires. */
    private static AbilityDefinition withCastVisual(CastSpec cast, String castVisual,
                                                    EffectSpec... onHit) {
        return new AbilityDefinition("test", "Test", "fire",
                0, ResourceCost.FREE, cast, List.of(onHit), List.of(),
                List.of(new EffectSpec.Visual(castVisual)));
    }

    /** An aim from an eye, so "at the origin" and "at the caster's feet" are distinguishable. */
    private static final Aim EYE_FORWARD = new Aim(new Vec3(0, 1.62, 0), new Vec3(1, 0, 0));

    /**
     * THE POINT OF THE HOOK: a projectile makes its noise when you PRESS, not when it lands.
     *
     * Asserted as an ORDERING against the impact visual, not as mere presence. Presence alone
     * passes on an on_cast wired into on_hit, which for a projectile fires ~5 ticks late at the
     * far end of the shot -- exactly the bug the hook exists to prevent.
     *
     * Mutation, run rather than reasoned: fire onCast from detonate() -- i.e. treat it as another
     * on_hit -- and this reddens with "expected: <[flint_cast]> but was: <[]>".
     *
     * WHAT IT DOES NOT CATCH, stated because the first draft of this comment claimed it did.
     * Moving the applyAll below the switch leaves this test GREEN: for a projectile the switch
     * only SCHEDULES the flight, so on_cast still fires on the launch frame either way, and the
     * list is [flint_cast] before and after. It is
     * {@link #onCastFiresAtTheAimOriginWhileASelfDetonationLandsAtTheFeet} that catches that one,
     * because a Self cast detonates synchronously -- verified: "expected: <[flint_cast, boom]>
     * but was: <[boom, flint_cast]>". Two tests, two different mutations; neither covers both.
     */
    @Test
    void onCastFiresOnTheLaunchFrameNotAtTheProjectilesImpact() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);

        cast(world, caster, withCastVisual(new CastSpec.Projectile(1.0, 0, 5),
                "flint_cast", new EffectSpec.Visual("flint_impact")), EYE_FORWARD);

        assertEquals(List.of("flint_cast"), world.presented,
                "you hear the staff fire on the frame you pressed, with the bolt still in the air");

        world.advanceTicks(50);

        assertEquals(List.of("flint_cast", "flint_impact"), world.presented,
                "and the impact visual lands after it, not before");
    }

    /**
     * The hook is cast-shape independent, and it fires at the AIM ORIGIN -- the eye.
     *
     * That is deliberately not where a Self cast detonates: that arm uses caster.position(), the
     * FEET, because a self-detonation at eye height would float. The two are ~1.5 blocks apart.
     * Irrelevant for a sound, visible for a particle, so it is asserted rather than assumed.
     */
    @Test
    void onCastFiresAtTheAimOriginWhileASelfDetonationLandsAtTheFeet() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);

        cast(world, caster, withCastVisual(new CastSpec.Self(), "flint_cast",
                new EffectSpec.Visual("boom")), EYE_FORWARD);

        assertEquals(List.of("flint_cast", "boom"), world.presented);
        assertEquals(1.62, world.presentedAt.get(0).y(), 1e-9, "on_cast fires at the eye");
        assertEquals(0.0, world.presentedAt.get(1).y(), 1e-9, "the Self detonation is at the feet");
    }

    /**
     * The vanilla-driven basic melee hit fires NO cast visual. It never went through
     * AbilityService's check-spend-commit gate -- there is no cooldown to trip and no mana to
     * spend for a free swing -- and on_cast means "the cast was committed". Firing it here would
     * play the staff's noise on every sword swing vanilla resolves.
     */
    @Test
    void landBasicMeleeDoesNotFireOnCast() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(1, 0, 0));
        caster.attackDamage = 8.0;

        executor(world, () -> {}).landBasicMelee(
                withCastVisual(new CastSpec.Melee(3, 120), "flint_cast", basicAttack()),
                caster.snapshot(), given(victim), AttackCharge.FULL_CHARGE);

        assertTrue(victim.health < 100, "the hit itself still lands");
        assertEquals(List.of(), world.presented, "but nothing announces a cast that never happened");
    }

    /** Run an ability with no cooldown and no cost, so only resolution is under test. */
    private static void cast(FakeWorld world, FakeWorld.Dummy caster, AbilityDefinition def) {
        cast(world, caster, def, FORWARD);
    }

    private static void cast(FakeWorld world, FakeWorld.Dummy caster, AbilityDefinition def, Aim aim) {
        cast(world, caster, def, aim, () -> {});
    }

    /** With the basic-attack use listener that durability wear rides in production. */
    private static void cast(FakeWorld world, FakeWorld.Dummy caster, AbilityDefinition def,
                             Runnable onBasicAttackUse) {
        cast(world, caster, def, FORWARD, onBasicAttackUse);
    }

    private static void cast(FakeWorld world, FakeWorld.Dummy caster, AbilityDefinition def,
                             Aim aim, Runnable onBasicAttackUse) {
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L),
                new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(caster.snapshot(), "test", aim, java.util.Set.of(def.id())));
        new CastExecutor(world, onBasicAttackUse).execute(success);
    }

    /**
     * A dash impulses the caster: direction * speed horizontally, plus lift straight up. The
     * up component is not decoration -- without it a flat-ground dash is friction-damped to
     * ~half a block. Guards the wiring (that lift reaches the impulse), not the feel (that the
     * velocity travels 12 blocks), which is inherently boot. Drop the `+ lift` in the executor
     * and the y assertion reddens.
     */
    @Test
    void dashImpulsesTheCasterByDirectionTimesSpeedPlusLift() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster); // so world.combatant(casterId) resolves the dasher

        cast(world, caster, ability(new CastSpec.Dash(12, 1.6, 0.4,
                CastSpec.DashDirection.MOVEMENT_ELSE_FORWARD))); // FORWARD aim = +X, unit

        assertNotNull(caster.lastImpulse, "the dash must move the caster");
        assertEquals(1.6, caster.lastImpulse.x(), 1e-9, "horizontal drive = direction * speed");
        assertEquals(0.4, caster.lastImpulse.y(), 1e-9, "the up component is lift");
        assertEquals(0.0, caster.lastImpulse.z(), 1e-9);
    }

    /** Ruling 31: a safe_landing dash arms the caster's mark once; an ordinary dash never does. */
    @Test
    void onlyASafeLandingDashArmsTheMark() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        cast(world, caster, ability(new CastSpec.Dash(2, 0.2, 0.85, CastSpec.DashDirection.REVERSE_FACING, true)));
        assertEquals(1, caster.safeLandingArms);
        assertEquals(0.85, caster.lastImpulse.y(), 1e-9, "the leap's vertical part is lift");

        var plain = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(plain);
        cast(world, plain, ability(new CastSpec.Dash(12, 1.6, 0.4, CastSpec.DashDirection.MOVEMENT_ELSE_FORWARD)));
        assertEquals(0, plain.safeLandingArms);
    }

    // --- The ember fan (Recall with Ember Cache): a reverse-facing dash that throws a forward fan. ---

    private static EffectSpec.ThrowEmbers embers(List<Double> angles) {
        return new EffectSpec.ThrowEmbers(angles, 1.2, 0.25, "blaze_powder", 20,
                new EffectSpec.Burst(4.0, List.of(new EffectSpec.Damage(8, "fire"))), null, null);
    }

    /**
     * The three embers fly along the caster's facing, rotated horizontally by each angle.
     * Pure geometry: break the rotation and the wings are no longer 25 degrees off centre.
     */
    @Test
    void emberFanIsFacingRotatedHorizontallyByEachAngle() {
        Vec3 facing = new Vec3(1, 0, 0);
        var dirs = EffectSpec.ThrowEmbers.fan(facing, List.of(0.0, 25.0, -25.0));

        double cos = Math.cos(Math.toRadians(25));
        double sin = Math.sin(Math.toRadians(25));

        assertEquals(3, dirs.size());
        assertEquals(1.0, dirs.get(0).x(), 1e-9, "the centre ember flies straight ahead");
        assertEquals(0.0, dirs.get(0).z(), 1e-9);

        for (Vec3 wing : List.of(dirs.get(1), dirs.get(2))) {
            assertEquals(0.0, wing.y(), 1e-9, "the fan is horizontal");
            assertEquals(cos, wing.dot(facing), 1e-9, "each wing is 25 degrees off centre");
        }
        // Pin the exact wings, not just their symmetry -- +25 and -25 land on OPPOSITE sides.
        // A rotation that flips the z sign is a mirror image that preserves symmetry, so only
        // pinning z catches it.
        assertEquals(-sin, dirs.get(1).z(), 1e-9, "+25 fans to -z");
        assertEquals(+sin, dirs.get(2).z(), 1e-9, "-25 fans to +z, the opposite side");
    }

    /**
     * The embers launch from where the caster STOOD, not where the dash is carrying them. The
     * origin is the pre-dash snapshot, so it survives the live entity drifting after the
     * snapshot was taken (as it does between the player-thread snapshot and the executor, and
     * as the impulse itself will). Read the live position instead and this reddens.
     */
    @Test
    void embersLaunchFromThePreDashSnapshotOriginNotTheLivePosition() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);

        var def = ability(new CastSpec.Dash(12, 2.3, 0.3, CastSpec.DashDirection.REVERSE_FACING),
                embers(List.of(0.0)));

        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L),
                new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.cast(caster.snapshot(), "test", FORWARD, java.util.Set.of(def.id())));

        // The live caster is elsewhere by the time the executor runs.
        caster.moveTo(new Vec3(-5, 0, 0));
        new CastExecutor(world).execute(success);

        // The thrown item is recorded at its launch origin (FakeWorld has no flight physics).
        assertEquals(1, world.markerPositions.size(), "the ember must have been thrown");
        Vec3 launchedFrom = world.markerPositions.values().iterator().next();
        assertEquals(0.0, launchedFrom.x(), 1e-9,
                "embers launch from the pre-dash feet, not the drifted live position");
        assertEquals(0.0, launchedFrom.z(), 1e-9);
    }

    /**
     * A Self cast detonates at the caster's FEET, not at the aim's origin -- which in
     * production is their eye, a metre and a half higher (RpgCommand builds the Aim from
     * getEyeLocation(); a Combatant's position is getLocation()).
     *
     * Nothing pinned this before. Every other Self test heals, and Heal never reads the
     * origin; and in this fake the dummy's position happens to equal the aim origin. So a
     * refactor that resolved the Self origin from the Aim would have moved the detonation
     * 1.62 blocks upward in silence.
     *
     * The bystander is 0.5 blocks from the feet (inside a radius-1 burst) and 1.69 blocks
     * from the eye (outside it). It is damaged if and only if we detonate at the feet.
     */
    @Test
    void selfCastDetonatesAtTheCastersFeetNotTheirEye() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var bystander = new FakeWorld.Dummy(new Vec3(0.5, 0, 0));
        world.entities.add(caster);
        world.entities.add(bystander);

        Aim fromTheEye = new Aim(new Vec3(0, 1.62, 0), new Vec3(1, 0, 0));

        cast(world, caster, ability(new CastSpec.Self(),
                new EffectSpec.Burst(1.0, List.of(new EffectSpec.Damage(10, "fire")))),
                fromTheEye);

        assertEquals(90, bystander.health, 1e-9,
                "the burst must be centred on the caster's feet, not on their eye");
        assertEquals(100, caster.health, 1e-9, "a burst never splashes its own caster");
    }

    @Test
    void selfCastTargetsTheCaster() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(new Vec3(5, 64, 5));
        caster.health = 50;
        var bystander = new FakeWorld.Dummy(new Vec3(6, 64, 5));
        world.entities.add(caster);
        world.entities.add(bystander);

        cast(world, caster, ability(new CastSpec.Self(), new EffectSpec.Heal(20)));

        assertEquals(70, caster.health, 1e-9);
        assertEquals(100, bystander.health, 1e-9, "a self cast must not touch anyone else");
    }

    @Test
    void rayHitsTheFirstCombatantAlongIt() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var near = new FakeWorld.Dummy(new Vec3(5, 0, 0));
        var far = new FakeWorld.Dummy(new Vec3(10, 0, 0));
        world.entities.add(caster);
        world.entities.add(near);
        world.entities.add(far);

        cast(world, caster, ability(new CastSpec.Ray(30), new EffectSpec.Damage(12, "fire")));

        assertEquals(88, near.health, 1e-9);
        assertEquals(100, far.health, 1e-9, "the ray must stop at the first body");
    }

    @Test
    void rayIgnoresTheCasterStandingAtItsOrigin() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var target = new FakeWorld.Dummy(new Vec3(5, 0, 0));
        world.entities.add(caster);
        world.entities.add(target);

        cast(world, caster, ability(new CastSpec.Ray(30), new EffectSpec.Damage(12, "fire")));

        assertEquals(100, caster.health, 1e-9);
        assertEquals(88, target.health, 1e-9);
    }

    @Test
    void rayMissesWhenNothingIsInTheWay() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var offToTheSide = new FakeWorld.Dummy(new Vec3(5, 9, 0));
        world.entities.add(offToTheSide);

        cast(world, caster, ability(new CastSpec.Ray(30),
                new EffectSpec.Damage(12, "fire"), new EffectSpec.Visual("boom")));

        // The miss detonates at the END of the aim, which is a segment away: the ray crosses x=16.
        // 2026-12-20, INSTANT BEAMS (Ben: beams hit instantly at any range): the second segment now
        // runs on the cast frame, because the world owns its column, so the miss lands with NO tick
        // advanced. This row used to assert the far end was not yet reached here and advance one
        // tick; that per-tick walk is now the not-owning path, pinned by
        // rayCrossingAChunkPlaneCostsATick and InstantBeamTest.
        assertEquals(1, world.continuedAt.size(),
                "CONTROL: one hand-off -- the miss really is past a chunk plane, not in column 0");
        assertEquals(0, world.pendingTasks(), "and nothing was left waiting for a later tick");

        assertEquals(100, offToTheSide.health, 1e-9);
        assertEquals(List.of("boom"), world.presented, "an untargeted effect still fires on a miss");
    }

    @Test
    void rayStopsAtAWall() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var behindTheWall = new FakeWorld.Dummy(new Vec3(5, 0, 0));
        world.entities.add(behindTheWall);
        world.blockDistance = 3; // wall between caster and target

        cast(world, caster, ability(new CastSpec.Ray(30), new EffectSpec.Damage(12, "fire")));

        assertEquals(100, behindTheWall.health, 1e-9, "terrain must block the ray");
    }

    @Test
    void rayDoesNotReachBeyondItsRange() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var distant = new FakeWorld.Dummy(new Vec3(40, 0, 0));
        world.entities.add(distant);

        cast(world, caster, ability(new CastSpec.Ray(30), new EffectSpec.Damage(12, "fire")));

        assertEquals(100, distant.health, 1e-9);
    }

    /**
     * A ray no longer resolves in one trace. Its first chunk column runs inline on the cast
     * frame; every column after that costs a tick, because crossing a chunk plane means
     * handing the trace to the region that owns the next chunk.
     *
     * <p>2026-12-20, INSTANT BEAMS: this is now the NOT-OWNING path only (a Folia region border
     * across the ray). The world here owns no column, so the hand-off waits a tick exactly as every
     * hand-off did before; on Paper the world owns every column and InstantBeamTest pins that the
     * same ray strikes on the cast frame. The assertions are unchanged.
     */
    @Test
    void rayCrossingAChunkPlaneCostsATick() {
        var world = new FakeWorld();
        world.ownsColumnAt = near -> false;   // 2026-12-20: the not-owning path, see the javadoc
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var beyondThePlane = new FakeWorld.Dummy(new Vec3(20, 0, 0)); // x=20 is column 1
        world.entities.add(caster);
        world.entities.add(beyondThePlane);

        cast(world, caster, ability(new CastSpec.Ray(30), new EffectSpec.Damage(12, "fire")));

        assertEquals(100, beyondThePlane.health, 1e-9,
                "the first segment stops at x=16 and cannot see into the next column");

        world.advanceTicks(1);
        assertEquals(88, beyondThePlane.health, 1e-9, "the second segment strikes it");
    }

    /**
     * Two planes crossed, two ticks. The cost of a ray varies with how far it reaches.
     * 2026-12-20, INSTANT BEAMS: on the not-owning path only, as the row above.
     */
    @Test
    void rayCrossingTwoChunkPlanesCostsTwoTicks() {
        var world = new FakeWorld();
        world.ownsColumnAt = near -> false;   // 2026-12-20: the not-owning path
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var far = new FakeWorld.Dummy(new Vec3(35, 0, 0)); // column 2
        world.entities.add(caster);
        world.entities.add(far);

        cast(world, caster, ability(new CastSpec.Ray(40), new EffectSpec.Damage(12, "fire")));

        assertEquals(100, far.health, 1e-9);
        world.advanceTicks(1);
        assertEquals(100, far.health, 1e-9, "still only in column 1");
        world.advanceTicks(1);
        assertEquals(88, far.health, 1e-9, "column 2, on tick 2");
    }

    /** Stopping at the first body is what makes an already-hit set unnecessary. */
    @Test
    void rayStrikesExactlyOneBodyEvenAcrossColumns() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var first = new FakeWorld.Dummy(new Vec3(20, 0, 0));  // column 1
        var second = new FakeWorld.Dummy(new Vec3(35, 0, 0)); // column 2
        world.entities.add(caster);
        world.entities.add(first);
        world.entities.add(second);

        cast(world, caster, ability(new CastSpec.Ray(40), new EffectSpec.Damage(12, "fire")));
        world.advanceTicks(10);

        assertEquals(88, first.health, 1e-9);
        assertEquals(100, second.health, 1e-9, "the walk stops at the first body");
        assertEquals(0, world.pendingTasks(), "and schedules no further segments");
    }

    /**
     * A KNOWN, ACCEPTED DEFECT. This test asserts the bug, not the fix.
     *
     * >>> If you fix this, the assertion INVERTS: expect 88, not 100. <<<
     *
     * Confining a segment to one chunk column means the trace only sees entities that
     * column's region owns. This mob's CENTRE is at x=16.05, in column 1. The ray runs up
     * the z axis at x=15.7, entirely inside column 0, and passes 0.35 blocks from the mob
     * -- comfortably inside the 0.6 hitRadius, so it WOULD be struck if it were visible.
     * It is not: column 0's segment cannot see into column 1, and the ray never enters it.
     *
     * The 0.35 matters. An earlier version of this test put the mob at x=16.3, exactly
     * hitRadius away, where 16.3 - 15.7 = 0.6000000000000014 and the fake skipped it for
     * floating-point reasons. It asserted the right answer for the wrong reason, and passed
     * even with the column filter deleted.
     *
     * So a hitbox straddling a chunk plane can be missed. Fixing it needs a widened trace,
     * or a second query into the neighbouring column. Both are out of scope; what is in
     * scope is that FakeWorld can now SEE this, where before it scanned the whole world and
     * could not.
     */
    @Test
    void rayMissesAnEntityWhoseCentreLiesAcrossAChunkPlane() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(new Vec3(15.7, 0, 0));
        var straddler = new FakeWorld.Dummy(new Vec3(16.05, 0, 5)); // centre in column 1
        world.entities.add(caster);
        world.entities.add(straddler);

        // Straight up +z, staying at x=15.7: never leaves column 0.
        Aim upTheZAxis = new Aim(new Vec3(15.7, 0, 0), new Vec3(0, 0, 1));
        cast(world, caster, ability(new CastSpec.Ray(20),
                new EffectSpec.Damage(12, "fire")), upTheZAxis);
        world.advanceTicks(10);

        assertTrue(straddler.position().subtract(new Vec3(15.7, 0, 5)).length() < world.hitRadius,
                "it is well inside hitRadius, so only the column check can hide it");
        assertEquals(100, straddler.health, 1e-9,
                "MISSED: its centre is in a column the ray never traces. See the javadoc.");
    }

    @Test
    void meleeHitsTheNearestTargetInsideTheArc() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var near = new FakeWorld.Dummy(new Vec3(1, 0, 0));
        var alsoInArc = new FakeWorld.Dummy(new Vec3(2, 0, 0));
        world.entities.add(caster);
        world.entities.add(near);
        world.entities.add(alsoInArc);

        cast(world, caster, ability(new CastSpec.Melee(3, 90), new EffectSpec.Damage(12, "fire")));

        assertEquals(88, near.health, 1e-9);
        assertEquals(100, alsoInArc.health, 1e-9, "melee strikes one target, the nearest");
    }

    /**
     * The unified-path invariant: a BASIC ATTACK (a Melee cast) and an ABILITY payload (a Ray cast)
     * both land their damage through the SAME one route -- {@code CombatantHandle.applyDamage(amount,
     * sourceId)} -- with the same call shape: one call, the same amount off custom current, the same
     * caster blamed. There is NO second damage route that a later popup / death (reachedZero) / custom
     * knockback would silently miss for one of the two sources.
     *
     * Guards against reintroducing a bypass: route ability damage (or basic-attack damage) through
     * anything other than applyDamage and one of these `damageCalls == 1` / attribution assertions
     * reddens.
     */
    @Test
    void basicAttackAndAbilityDealDamageThroughTheOneApplyDamageRoute() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        // Melee target sits inside the 90-degree swing (~42 degrees off aim) but 0.9 off the +X
        // axis -- wider than the ray's 0.6 hitRadius, so the ray passes it and strikes only the
        // one on the axis. Each cast lands on a DISTINCT target, so a double-hit is unambiguous.
        var meleeTarget = new FakeWorld.Dummy(new Vec3(1, 0, 0.9));
        var abilityTarget = new FakeWorld.Dummy(new Vec3(5, 0, 0)); // first body down the 30-block ray
        world.entities.add(caster);
        world.entities.add(meleeTarget);
        world.entities.add(abilityTarget);

        // Basic attack: a melee swing carrying the same 12-damage payload.
        cast(world, caster, ability(new CastSpec.Melee(3, 90), new EffectSpec.Damage(12, "fire")));
        // Ability: a ray carrying the identical payload. (abilityTarget is the first body along it.)
        cast(world, caster, ability(new CastSpec.Ray(30), new EffectSpec.Damage(12, "fire")));

        for (var landed : List.of(meleeTarget, abilityTarget)) {
            assertEquals(1, landed.damageCalls, "damage arrived exactly once, through the one port");
            assertEquals(88, landed.health, 1e-9, "the same 12 came off custom current for both sources");
            assertEquals(caster.id(), landed.lastDamageSource, "and both blame the same caster -- one call shape");
        }
    }

    @Test
    void meleeMissesSomeoneBehindTheCaster() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var behind = new FakeWorld.Dummy(new Vec3(-1, 0, 0));
        world.entities.add(caster);
        world.entities.add(behind);

        cast(world, caster, ability(new CastSpec.Melee(3, 90), new EffectSpec.Damage(12, "fire")));

        assertEquals(100, behind.health, 1e-9);
    }

    /** A 90-degree swing reaches 45 degrees either side, so (1,0,1) is on the edge. */
    @Test
    void meleeArcWidthIsTheFullConeNotTheHalfAngle() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var justInside = new FakeWorld.Dummy(new Vec3(1, 0, 0.9)); // ~42 degrees off aim
        var justOutside = new FakeWorld.Dummy(new Vec3(1, 0, 1.1)); // ~48 degrees off aim
        world.entities.add(justInside);
        world.entities.add(justOutside);

        cast(world, caster, ability(new CastSpec.Melee(3, 90), new EffectSpec.Damage(12, "fire")));

        assertEquals(88, justInside.health, 1e-9);
        assertEquals(100, justOutside.health, 1e-9);
    }

    @Test
    void meleeMissesBeyondItsReach() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var tooFar = new FakeWorld.Dummy(new Vec3(5, 0, 0));
        world.entities.add(tooFar);

        cast(world, caster, ability(new CastSpec.Melee(3, 90), new EffectSpec.Damage(12, "fire")));

        assertEquals(100, tooFar.health, 1e-9);
    }

    @Test
    void meleeIgnoresTheCasterItself() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);

        cast(world, caster, ability(new CastSpec.Melee(3, 360), new EffectSpec.Damage(12, "fire")));

        assertEquals(100, caster.health, 1e-9);
    }

    @Test
    void aMissStillDetonatesAtTheEndOfTheAim() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        // Nothing in the ray's path, but something sitting where it ends.
        var atTheEnd = new FakeWorld.Dummy(new Vec3(30, 5, 0));
        world.entities.add(atTheEnd);

        cast(world, caster, ability(new CastSpec.Ray(30),
                new EffectSpec.Area(6.0, 20, 20, List.of(new EffectSpec.Damage(2, "fire")))));

        // The ray crosses x=16, so its far end resolves on tick 1, not on the cast frame.
        // The area placed there pulses one tick_interval later: 1 + 20 = 21.
        world.advanceTicks(21);

        assertEquals(98, atTheEnd.health, 1e-9, "the area should land at the ray's end point");
    }

    // --- WHAT COSTS A USE, AND WHEN. The rule durability wear rides: a basic attack charges, an
    // ability never does; melee charges on CONNECT, every other shape at COMMIT. Core owns the
    // whole rule (CastExecutor.execute) so the wiring cannot get it wrong or forget it, and these
    // are what hold it -- the paper half is a one-line durability charge no test can reach.

    /** A basic attack: reads the wielder's ATTACK_DAMAGE stat, which is what isBasicAttack asks. */
    private static EffectSpec.WeaponDamage basicAttack() {
        return new EffectSpec.WeaponDamage("kinetic");
    }

    /** An ability payload: carries its own authored amount. The emberblade Fireball's shape. */
    private static EffectSpec.Damage abilityPayload() {
        return new EffectSpec.Damage(12, "fire");
    }

    @Test
    void aConnectingMeleeSwingChargesOneUse() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        world.entities.add(new FakeWorld.Dummy(new Vec3(1, 0, 0)));

        var uses = new int[1];
        cast(world, caster, ability(new CastSpec.Melee(3, 120), basicAttack()), () -> uses[0]++);

        assertEquals(1, uses[0], "a swing that lands costs exactly one use");
    }

    /**
     * Miss is free -- the rule that forced the connect signal into core in the first place. The
     * paper half cannot answer it: by the time WeaponFire holds a Success, whether the arc resolved
     * a target is not yet known, and it is decided past the region hop.
     */
    @Test
    void aMeleeSwingThatLandsOnNothingIsFree() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        world.entities.add(new FakeWorld.Dummy(new Vec3(-1, 0, 0))); // behind, outside the arc

        var uses = new int[1];
        cast(world, caster, ability(new CastSpec.Melee(3, 120), basicAttack()), () -> uses[0]++);

        assertEquals(0, uses[0], "a swing that touches nothing costs nothing");
    }

    /**
     * THE DEDUP. One swing is one use however many bodies its payload reaches -- vanilla charges a
     * sword once for a sweep, not once per mob caught.
     *
     * No SHIPPED weapon can produce this: CastExecutor.meleeTarget resolves the single nearest body
     * in the arc, so ironblade and emberblade damage at most one thing per swing and the case
     * cannot be witnessed in-game without inventing a throwaway weapon for a hypothetical. A Burst
     * payload IS the reachable multi-target melee shape (void_slash is exactly this, as an
     * ability), so this test is the guard -- and it is a real one: move the onBasicAttackUse call
     * inside EffectApplier's per-entity loop and it reddens with 2.
     */
    @Test
    void oneMeleeSwingChargesOneUseHoweverManyItSplashes() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        world.entities.add(new FakeWorld.Dummy(new Vec3(1, 0, 0)));
        world.entities.add(new FakeWorld.Dummy(new Vec3(1, 0, 0.5)));

        var uses = new int[1];
        cast(world, caster, ability(new CastSpec.Melee(3, 120),
                        basicAttack(),
                        new EffectSpec.Burst(3.0, List.of(new EffectSpec.Damage(5, "fire")))),
                () -> uses[0]++);

        assertEquals(1, uses[0], "one swing, one use -- not one per body it splashes");
    }

    /**
     * The bow: an arrow costs the bow at LAUNCH, hit or miss, like vanilla. Nothing is in the
     * projectile's path here and the use is still charged on the cast frame, before any flight.
     */
    @Test
    void aProjectileBasicAttackChargesAtLaunchHitOrMiss() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);

        var uses = new int[1];
        cast(world, caster, ability(new CastSpec.Projectile(2.5, 0.05, 60), basicAttack()),
                () -> uses[0]++);

        assertEquals(1, uses[0], "the shot costs the bow at launch, with nothing to hit");
    }

    /**
     * THE GATE, on the shape that needs it most. emberblade's Fireball and hunters_bow's shot are
     * BOTH `type: projectile` -- the cast shape cannot tell them apart, only the payload can. An
     * ability already spends mana; charging it durability as well bills one press twice.
     *
     * Delete the isBasicAttack gate and this reddens, together with the melee case below.
     */
    @Test
    void anAbilityPayloadNeverChargesAUse() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);

        var uses = new int[1];
        cast(world, caster, ability(new CastSpec.Projectile(1.6, 0.03, 100), abilityPayload()),
                () -> uses[0]++);

        assertEquals(0, uses[0], "an ability spends mana, not durability");
    }

    /**
     * The gate again, at the OTHER call site. Written separately because the two are separate
     * `charges &&` conditions: gate the commit point and forget the connect point and only this
     * one reddens. A melee ability (void_slash's shape) that connects must still cost no use.
     */
    @Test
    void aMeleeAbilityNeverChargesAUseEvenOnConnect() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        world.entities.add(new FakeWorld.Dummy(new Vec3(1, 0, 0)));

        var uses = new int[1];
        cast(world, caster, ability(new CastSpec.Melee(3, 120), abilityPayload()), () -> uses[0]++);

        assertEquals(0, uses[0], "a melee ability that connects still spends no durability");
    }

    // ---- Melee line of sight. In range and in arc is not enough; the caster must be able to
    // see the body. Block-only, so a mob behind a mob is still fair game -- that half is
    // boot-witnessed, since with a fake world it would be tautological.

    /**
     * The bound must not be lowered by a candidate that then fails the sight check.
     *
     * REGISTRATION ORDER IS LOAD-BEARING. combatantsNear walks entities in insertion order, and
     * with the clear-far dummy seen first a bound-poisoning bug still leaves it as the target and
     * this test passes green. Walled-near first is the only order that reddens it: the walled body
     * lowers the bound to 1, the clear body at 4 no longer improves on it, and nothing is hit.
     */
    @Test
    void meleeSkipsAWalledNearerTargetForAClearFartherOne() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var walledNear = new FakeWorld.Dummy(new Vec3(1, 0, 0));
        var clearFar = new FakeWorld.Dummy(new Vec3(2, 0, 0));
        world.entities.add(caster);
        world.entities.add(walledNear);   // FIRST, deliberately
        world.entities.add(clearFar);

        world.sightBlocked = (from, to) -> to.x() < 1.5;

        cast(world, caster, ability(new CastSpec.Melee(3, 120), abilityPayload()));

        assertEquals(100, walledNear.health, 1e-9,
                "a wall between us means the nearer body is not a target at all");
        assertEquals(88, clearFar.health, 1e-9,
                "and the swing still finds the nearest body it CAN see, rather than whiffing");
    }

    @Test
    void meleeFindsNoTargetWhenEveryCandidateIsWalled() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var near = new FakeWorld.Dummy(new Vec3(1, 0, 0));
        var far = new FakeWorld.Dummy(new Vec3(2, 0, 0));
        world.entities.add(caster);
        world.entities.add(near);
        world.entities.add(far);

        world.sightBlocked = (from, to) -> true;

        var uses = new int[1];
        cast(world, caster, ability(new CastSpec.Melee(3, 120), basicAttack()), () -> uses[0]++);

        assertEquals(0, near.damageCalls, "nothing behind a wall is struck");
        assertEquals(0, far.damageCalls, "nothing behind a wall is struck");
        assertEquals(0, uses[0], "a swing that can see nothing is a miss, and a miss is free");
    }

    /**
     * Traced from the AIM ORIGIN, which production sets to the player's eye -- not from the
     * caster's feet, which would see under a wall the player is looking over the top of. Same
     * class of bug as a self cast detonating at the feet rather than the eye, one method along.
     */
    @Test
    void meleeSightIsTracedFromTheAimOriginNotTheCastersFeet() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        world.entities.add(new FakeWorld.Dummy(new Vec3(1, 0, 0)));

        var eye = new Vec3(0, 1.62, 0);
        cast(world, caster, ability(new CastSpec.Melee(3, 360), abilityPayload()),
                new Aim(eye, new Vec3(1, 0, 0)));

        assertTrue(world.sightCheckFrom.contains(eye),
                "sight starts at the aim origin -- the eye WeaponFire hands in");
        assertFalse(world.sightCheckFrom.contains(Vec3.ZERO),
                "and never at the caster's feet");
    }

    /**
     * And traced TO the target's own eye. The eye height comes off the snapshot, per entity, so
     * this reddens both if the offset is dropped (back to a floor-hugging feet trace) and if it is
     * replaced by a constant baked into CastExecutor -- which is why the fixture picks 1.4 rather
     * than the 1.62 default or a round 1.0.
     */
    @Test
    void meleeSightIsTracedToTheTargetsEyeNotItsFeet() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var target = new FakeWorld.Dummy(new Vec3(1, 0.5, 0));
        target.eyeHeight = 1.4;
        world.entities.add(caster);
        world.entities.add(target);

        cast(world, caster, ability(new CastSpec.Melee(3, 360), abilityPayload()));

        var traced = world.sightCheckTo.get(0);
        assertEquals(1.0, traced.x(), 1e-9);
        assertEquals(0.0, traced.z(), 1e-9);
        assertEquals(target.position().y() + 1.4, traced.y(), 1e-9,
                "the endpoint is this target's own eye height above its feet");
    }

    // --- landBasicMelee: the hit vanilla already resolved. No cone, no arc, no sight line. ---

    private static Combatant given(FakeWorld.Dummy dummy) {
        return new Combatant(dummy.snapshot(), dummy);
    }

    private static CastExecutor executor(FakeWorld world, Runnable onBasicAttackUse) {
        return new CastExecutor(world, onBasicAttackUse);
    }

    /**
     * The whole point of the change: the target is GIVEN, so none of the cone's filtering runs.
     *
     * The victim is placed directly BEHIND the caster -- 180 degrees off the aim, which no arc in
     * shipped content would ever accept -- and it must still take the hit, because the player's own
     * crosshair attack is what selected it. Vanilla did the reach, the arc and the occlusion test,
     * and did them the way the player expects.
     *
     * The sight-check assertion is the load-bearing half: FakeWorld records every lineOfSightClear
     * call, so an empty list proves this path did not re-trace what vanilla already traced. If a
     * future edit routes this arm back through meleeTarget, the arc alone would redden it -- but the
     * sight list is what catches a partial reroute that still happens to resolve the same body.
     */
    @Test
    void landBasicMeleeHitsTheGivenTargetWithoutSearchingAnArcOrTracingSight() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(-2, 0, 0));   // directly behind: no arc accepts this
        caster.attackDamage = 8.0;

        executor(world, () -> {}).landBasicMelee(
                ability(new CastSpec.Melee(3, 120), basicAttack()),
                caster.snapshot(), given(victim), AttackCharge.FULL_CHARGE);

        assertEquals(92, victim.health, 1e-9, "the victim vanilla chose takes the hit, arc irrelevant");
        assertEquals(caster.id(), victim.lastDamageSource, "attributed to the swinger");
        assertTrue(world.sightCheckFrom.isEmpty(),
                "vanilla already traced the sight line; re-tracing it here would be a second opinion");
        // Mutation: route this through meleeTarget -> the behind-the-caster victim falls out of the
        // arc, takes nothing, and the sight list is non-empty -> reddens twice over.
    }

    /**
     * The dedup, carried over to the new arm. One connecting swing is ONE use however many bodies
     * the payload reaches -- the same rule the cone arm holds, and the reason the charge stayed in
     * CastExecutor rather than moving out to the paper rider.
     */
    @Test
    void oneVanillaMeleeHitChargesOneUseHoweverManyItSplashes() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(1, 0, 0));
        world.entities.add(caster);
        world.entities.add(victim);
        world.entities.add(new FakeWorld.Dummy(new Vec3(1, 0, 0.5)));
        caster.attackDamage = 8.0;

        var uses = new int[1];
        executor(world, () -> uses[0]++).landBasicMelee(
                ability(new CastSpec.Melee(3, 120), basicAttack(),
                        new EffectSpec.Burst(3.0, List.of(new EffectSpec.Damage(5, "fire")))),
                caster.snapshot(), given(victim), AttackCharge.FULL_CHARGE);

        assertEquals(1, uses[0], "one swing, one use -- not one per body it splashes");
        // Mutation: move the charge inside detonate, or into EffectApplier's per-entity loop -> 2+.
    }

    /**
     * Only a BASIC ATTACK charges a use. An ability payload has already been paid for in mana, and
     * billing it durability as well would charge one press twice -- the rule execute() states and
     * this arm must not quietly drop.
     */
    @Test
    void aLiteralPayloadOnTheVanillaArmChargesNoUse() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(1, 0, 0));

        var uses = new int[1];
        executor(world, () -> uses[0]++).landBasicMelee(
                ability(new CastSpec.Melee(3, 120), abilityPayload()),
                caster.snapshot(), given(victim), AttackCharge.FULL_CHARGE);

        assertEquals(12, 100 - victim.health, 1e-9, "the authored amount still lands");
        assertEquals(0, uses[0], "an ability payload costs mana, not durability");
        // Mutation: drop the isBasicAttack gate -> 1 -> reddens.
    }

    /**
     * The charge reaches the damage through this arm -- the seam between the paper rider's
     * getAttackCooldown read and the number the mob actually loses.
     *
     * 8 * scale(0.25) = 8 * 0.25 = 2.0, executed rather than derived. A quarter-charged swing on an
     * 8-damage weapon is the boot row "immediate second swing deals ~20-40%".
     */
    @Test
    void theChargeScaleReachesTheDamageDealt() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(1, 0, 0));
        caster.attackDamage = 8.0;

        executor(world, () -> {}).landBasicMelee(
                ability(new CastSpec.Melee(3, 120), basicAttack()),
                caster.snapshot(), given(victim), AttackCharge.scale(0.25));

        assertEquals(98, victim.health, 1e-9, "a quarter-charged swing deals 2 of its 8");
        // Mutation: pass FULL_CHARGE regardless of the argument -> 92 -> reddens.
    }

    // ---------------------------------------------------------------------------------------
    // THE BEAM. A ray now draws a line down itself as it walks, one chunk-column segment per
    // tick. These four guard the two things a COUNT cannot see -- where the line STOPS, and
    // whether it is drawn at all -- plus the promise that solar_lance is unchanged.
    // ---------------------------------------------------------------------------------------

    /**
     * The range every {@link #beamRay} fires at, exposed so a row that must RE-DERIVE the walk --
     * theSuppressedSegmentCollapsesToAPointInItsOwnCHUNKCOLUMN's control -- reads the fixture's own
     * number instead of restating it. Inert for that control today (segment 0's far end is 16.0 for
     * any range past 0.4), so this is naming rather than a guard; it is shared anyway because a
     * control that restates its fixture is exactly what that row's third draft was about.
     */
    private static final double BEAM_RAY_RANGE = 26;

    /** A 26-block ray with a beam, the Lapis Staff's shape. */
    private static AbilityDefinition beamRay(String beam, EffectSpec... onHit) {
        return ability(new CastSpec.Ray(BEAM_RAY_RANGE, beam), onHit);
    }

    /**
     * THE BEAM STOPS AT THE BODY IT STRUCK, NOT AT THE SEGMENT'S FAR END.
     *
     * <p>This is the whole risk of drawing a beam on a stepped ray, and it is the same
     * off-by-one-step family that cost the Flint Staff two boots. stepRay traces [from, to] and
     * detonates at hit.point() SOMEWHERE INSIDE that segment; a beam drawn from-to would carry on
     * THROUGH the mob it just killed and out the far side.
     *
     * <p>NOTE WHAT IS ASSERTED. A count is structurally blind here -- one beam is drawn either
     * way, on the same tick, with the same visual id. Only the ENDPOINT tells them apart, which is
     * why FakeWorld.Beam records both ends rather than just the id.
     *
     * <p>Mutation, run rather than reasoned: draw to `to` instead of hit.point() -> the endpoint
     * assertion reddens with the segment's far end (x = 16, the first chunk plane) in place of the
     * target at x = 5.
     */
    @Test
    void theBeamStopsAtTheBodyItStruckRatherThanAtTheSegmentsFarEnd() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        var victim = new FakeWorld.Dummy(new Vec3(5, 0, 0));
        world.entities.add(caster);
        world.entities.add(victim);

        cast(world, caster, beamRay("lapis_beam", new EffectSpec.Damage(21, "kinetic")));

        assertEquals(1, world.presentedAlong.size(), "one beam, for the one segment that resolved");
        FakeWorld.Beam beam = world.presentedAlong.get(0);
        assertEquals("lapis_beam", beam.visualId());
        // WAS "it starts at the muzzle", AND THAT PROSE WENT FALSE WITH THE VALUE. The beam now
        // starts one BEAM_ORIGIN_GAP along the aim, so the near blocks are not drawn -- see the gap
        // constant in CastExecutor for why. The end is untouched by the gap and is what this row is
        // actually about.
        assertEquals(new Vec3(1, 0, 0), beam.from(),
                "it starts one gap along the aim, not at the muzzle");
        assertEquals(new Vec3(5, 0, 0), beam.to(),
                "and STOPS at the body -- not at the segment's far end, 11 blocks further on");
    }

    /**
     * THE SAME FOR A BLOCK. A beam must not be drawn through the wall that stopped it.
     *
     * <p>Its own test rather than a second assertion in the one above, because the two arms reach
     * hit.point() by different routes in the adapter (getHitEntity vs a block hit) and a fix to
     * one would not necessarily fix the other. Same mutation reddens both, which is the point:
     * neither alone proves the rule.
     */
    @Test
    void theBeamStopsAtTheWallItStruck() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);
        world.wallX = 4;

        cast(world, caster, beamRay("lapis_beam"));

        assertEquals(1, world.presentedAlong.size());
        assertEquals(new Vec3(4, 0, 0), world.presentedAlong.get(0).to(),
                "the beam ends at the wall face, not 12 blocks inside the rock");
    }

    /**
     * ONE BEAM PER CHUNK-COLUMN SEGMENT, ONE TICK APART -- the walk, drawn as it happens.
     *
     * <p>A 26-block ray down the x axis from the origin crosses the x = 16 plane, so
     * ChunkTraversal splits it into [0, 16] and [16, 26]. The first runs inline on the cast frame;
     * the second costs a tick. That is decision A made observable: the beam is NOT hitscan, and
     * the segments are contiguous and non-overlapping so the line has no gap and no double-draw.
     *
     * <p>Mutation: draw the whole aim once from launchRay instead of per segment -> the count
     * becomes 1 and the "before advancing" assertion reddens. Draw from aim.origin() each time
     * rather than from the segment's own start -> the contiguity assertion reddens.
     *
     * <p>2026-12-20, INSTANT BEAMS: "one tick apart" now holds on the NOT-OWNING path only, which is
     * what this row stages. On the owning path (Paper) the same spans are drawn, in the same order,
     * all on the cast frame: InstantBeamTest compares the two lists. The assertions are unchanged.
     */
    @Test
    void theBeamIsDrawnOncePerChunkSegmentOneTickApart() {
        var world = new FakeWorld();
        world.ownsColumnAt = near -> false;   // 2026-12-20: the not-owning path, see the javadoc
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);

        cast(world, caster, beamRay("lapis_beam"));

        assertEquals(1, world.presentedAlong.size(),
                "only the first column is drawn on the cast frame -- a ray is not hitscan");
        assertEquals(1.0, world.presentedAlong.get(0).from().x(), 1e-9,
                "the beam starts ONE BEAM_ORIGIN_GAP from the RAY ORIGIN, not at the muzzle");
        assertEquals(16.0, world.presentedAlong.get(0).to().x(), 1e-9,
                "the first segment ends ON the chunk plane, which is what confines it to one region");

        world.advanceTicks(1);

        assertEquals(2, world.presentedAlong.size(), "the second column is drawn a tick later");
        assertEquals(world.presentedAlong.get(0).to(), world.presentedAlong.get(1).from(),
                "contiguous: segment two starts exactly where segment one ended -- NO BREAK AT THE "
                        + "JOINT. (Reworded from 'so no gap': after the beam-origin gap landed, that "
                        + "phrasing reads as denying the gap is applied. It is applied -- once, at "
                        + "the origin -- and this asserts it is not applied again here.)");
        assertEquals(26.0, world.presentedAlong.get(1).to().x(), 1e-9, "and runs to full range");

        // THE ANTI-"HOLE AT EVERY PLANE" ASSERTION, and the one a per-segment gap fails. Segment two
        // begins exactly ON the plane at 16, NOT at 17: the gap is a distance from the ray origin,
        // so it is spent once and never re-applied at a chunk boundary.
        assertEquals(16.0, world.presentedAlong.get(1).from().x(), 1e-9,
                "one gap for the whole ray, not one per chunk plane -- 17.0 here would mean the "
                        + "skip was re-derived from the segment instead of from the origin");
    }

    /**
     * <b>THE GAP IS ORIGIN-RELATIVE EVEN WHEN THE FIRST SEGMENT IS SHORTER THAN THE GAP.</b>
     *
     * <p>This is the staging that fails an {@code index == 0} implementation, and it is not a
     * point-blank shot -- it is an ordinary full-range one fired from near a chunk plane. A caster
     * at {@code x = 32.4} facing {@code -x} has a <b>0.4-block first segment</b>
     * ({@code ChunkTraversal} crosses {@code x = 32} almost immediately), so a 1.0 gap cannot fit
     * inside it. Applied per segment the gap would silently become 0.4 -- shrunk by where the
     * caster happened to stand.
     *
     * <p>Endpoints are {@code x = 32.0, 16.0, 6.4}: three segments, of which the first is entirely
     * inside the gap and is <b>suppressed</b>.
     *
     * <p><b>THE SUPPRESSED SEGMENT STILL CALLS presentAlong, WITH A ZERO-LENGTH SPAN</b>, so this
     * row can tell "suppressed by the gap" from "never ran" -- a positive witness rather than an
     * absence. {@code aRayWithNoBeamDrawsNothing} below is this repo's own precedent for that shape,
     * written before this slice: it pairs an empty list with a positive assertion so the row is not
     * satisfied by a dead cast.
     *
     * <p>Mutation: apply the gap only when {@code index == 0} -> the first drawn point lands 0.4
     * from the origin instead of 1.0 and the distance assertion reddens.
     *
     * <p>2026-12-20, INSTANT BEAMS: staged on the NOT-OWNING path, so its tick-by-tick reads stand
     * unchanged. InstantBeamTest stages this same -x fixture on the owning path and asserts the
     * drawn spans are the same list, drawn on the cast frame.
     */
    @Test
    void theGapIsMeasuredFromTheORIGINEvenWhenTheFirstSegmentIsShorterThanIt() {
        var world = new FakeWorld();
        world.ownsColumnAt = near -> false;   // 2026-12-20: the not-owning path, see the javadoc
        var origin = new Vec3(32.4, 0, 0);
        var caster = new FakeWorld.Dummy(origin);
        world.entities.add(caster);

        cast(world, caster, beamRay("lapis_beam"), new Aim(origin, new Vec3(-1, 0, 0)));

        assertEquals(1, world.presentedAlong.size(),
                "the suppressed segment STILL CALLS presentAlong -- this size() is what proves the "
                        + "ray fired and reached the draw site, which an empty list cannot");
        FakeWorld.Beam suppressed = world.presentedAlong.get(0);
        assertEquals(0.0, suppressed.to().subtract(suppressed.from()).length(), 1e-9,
                "and it draws nothing: a zero-length span, which BeamSamples turns into no points");
        assertEquals(origin, suppressed.from(),
                "collapsed to the SEGMENT'S OWN from, not to its far end -- asserted here on the "
                        + "COORDINATE only. This staging aims -x, so its far end 32.0 is in the SAME "
                        + "column as 32.4 (both 2) and the region hazard cannot bite on this row: "
                        + "the REGION rule is exercised by theSuppressedSegmentCollapsesToAPointIn"
                        + "ItsOwnCHUNKCOLUMN below, which aims +x");

        world.advanceTicks(1);

        assertEquals(2, world.presentedAlong.size(), "the second column is drawn a tick later");
        FakeWorld.Beam drawn = world.presentedAlong.get(1);
        assertEquals(1.0, origin.subtract(drawn.from()).length(), 1e-9,
                "THE PROPERTY: the first drawn point is one gap from the RAY ORIGIN, even though the "
                        + "gap boundary fell inside the SECOND segment. A per-segment or "
                        + "first-segment-only implementation gives 0.4 here");
        assertEquals(31.4, drawn.from().x(), 1e-9, "which is x = 32.4 - 1.0, on the -x aim");

        world.advanceTicks(1);
        assertEquals(3, world.presentedAlong.size(),
                "three segments in all: endpoints x = 32.0, 16.0, 6.4");

        // THE CONTIGUITY FILTER, AND ITS POSITIVE CONTROL FIRST. Checking that the drawn spans join
        // up requires dropping the degenerate entry, and A FILTER'S SILENCE IS NOT A RESULT until it
        // has been shown capable of matching. This staging is the control: its input CONTAINS one
        // degenerate span, so a filter that works must remove exactly one. A filter only ever run
        // against input with nothing to reject has never been tested.
        List<FakeWorld.Beam> drawnSpans = world.presentedAlong.stream()
                .filter(b -> b.to().subtract(b.from()).length() > 1e-9)
                .toList();
        assertEquals(2, drawnSpans.size(),
                "CONTROL: the filter must reject exactly one of the three -- 3 -> 2. If this stays 3 "
                        + "the filter is inert and the contiguity assertion below proves nothing");

        assertEquals(drawnSpans.get(0).to(), drawnSpans.get(1).from(),
                "and the drawn spans join: no break at the joint between the columns");
    }

    /**
     * <b>A SUPPRESSED SEGMENT COLLAPSES TO A POINT IN ITS OWN CHUNK COLUMN, AND THIS IS THE ROW
     * WHERE THAT ACTUALLY MATTERS.</b>
     *
     * <p>{@code PaperCombatWorld.presentAlong} hops on {@code onRegion(from)} -- its javadoc's
     * "the end the caller is already standing on". Collapsing a suppressed segment to its FAR end
     * would schedule into a different region to draw nothing.
     *
     * <p><b>THE HAZARD IS DIRECTION-ASYMMETRIC, WHICH IS WHY THIS ROW EXISTS SEPARATELY.</b> A
     * boundary coordinate belongs to the column on its POSITIVE side
     * ({@code columnOf = floor(x / 16)}), so a segment's far end is a different column only when the
     * ray travels {@code +x} or {@code +z}:
     *
     * <pre>
     *   +x from 15.6 -> segment [15.6, 16.0], columnOf(16.0) = 1, segment column 0   HAZARD
     *   -x from 32.4 -> segment [32.4, 32.0], columnOf(32.0) = 2, segment column 2   none
     * </pre>
     *
     * <p>The sibling row above aims {@code -x}, so it discriminates on the COORDINATE but the region
     * rule could not bite there. <b>A reason stated where it cannot bite reads identically whether
     * the hazard exists or not</b> -- which is the same defect as the implementations that comment
     * warns about, one layer up and inside the warning.
     *
     * <p>Mutation: collapse to {@code beamEnd} instead of the segment's own {@code from} -> the
     * column assertion reddens HERE, on the case it guards, rather than only on a coordinate.
     *
     * <p>2026-12-20, INSTANT BEAMS: staged on the NOT-OWNING path, so "the first segment ran" is
     * still read alone, before any later segment. InstantBeamTest stages this +x fixture owning.
     */
    @Test
    void theSuppressedSegmentCollapsesToAPointInItsOwnCHUNKCOLUMN() {
        var world = new FakeWorld();
        world.ownsColumnAt = near -> false;   // 2026-12-20: the not-owning path, see the javadoc
        // THE FIXTURE IS DESCRIBED ONCE. Both the cast and the control below read these, so the
        // control cannot end up describing a staging that no longer exists -- see the note at the
        // control for the third draft this took.
        var origin = new Vec3(15.6, 0, 0);
        var direction = new Vec3(1, 0, 0);
        var range = BEAM_RAY_RANGE;   // the fixture's own, not a restatement of it
        var caster = new FakeWorld.Dummy(origin);
        world.entities.add(caster);

        cast(world, caster, beamRay("lapis_beam"), new Aim(origin, direction));

        assertEquals(1, world.presentedAlong.size(), "the first segment ran and was suppressed");
        FakeWorld.Beam suppressed = world.presentedAlong.get(0);
        assertEquals(0.0, suppressed.to().subtract(suppressed.from()).length(), 1e-9,
                "0.4 blocks of segment, entirely inside a 1.0 gap, so nothing is drawn");

        // THE POSITIVE CONTROL FOR THE REGION RULE: unless the far end really is in another column,
        // this row proves nothing that the -x sibling did not already prove.
        //
        // THE FAR END IS READ FROM THE STAGING, NOT HARDCODED, AND THE FIRST DRAFT GOT THAT WRONG.
        // It asserted columnOf(16.0) == 1 -- two literals, which change only if CHUNK_SIZE does. It
        // never read the fixture, so it could not detect "the staging has stopped exercising the
        // rule", which is the failure its own message promised. A control out of reach of the thing
        // it controls for is this file's own subject matter, one level up.
        // A hardcoded `assertEquals(0, columnOf(origin.x()))` used to sit here and was DELETED, not
        // kept: it restates a property of the literal 15.6, it fires BEFORE the control on any
        // restaging, and it is the same out-of-reach shape as the columnOf(16.0) it was written
        // beside. Measured -- with it present, restaging this row to the -x fixture reddened THAT
        // line and the control never ran.
        //
        // AND IT READS THE FIXTURE'S OWN direction AND range, WHICH IS THE THIRD DRAFT. Draft one
        // (columnOf(16.0)) could not see the fixture at all. Draft two read `origin` but re-derived
        // the direction as a literal -- so editing the row's aim to -x and forgetting this line
        // computes a +x walk from a -x fixture: get(0) is 48.0, column 3 against the origin's 2,
        // assertNotEquals PASSES, and the row proves nothing. That is the exact failure this control
        // exists to catch, surviving in the realistic case -- someone edits the cast and not the
        // control -- while the coordinated case (both edited together) was the one the proof staged.
        // A CONTROL THAT RESTATES ITS FIXTURE CAN GO STALE AGAINST IT.
        Vec3 segmentZeroFarEnd = ChunkTraversal.segmentEndpoints(origin, direction, range).get(0);
        assertNotEquals(ChunkTraversal.columnOf(origin.x()),
                ChunkTraversal.columnOf(segmentZeroFarEnd.x()),
                "CONTROL: segment 0's far end must be in a DIFFERENT column from its start, or "
                        + "collapsing there would not cross a region boundary and this row would "
                        + "prove nothing the -x sibling did not. Read from segmentEndpoints, so it "
                        + "fails if the fixture stops crossing a boundary");

        assertEquals(ChunkTraversal.columnOf(origin.x()),
                ChunkTraversal.columnOf(suppressed.from().x()),
                "THE PROPERTY: the point handed to presentAlong is in the SEGMENT'S OWN column, so "
                        + "the region hop stays where the caller already is");
    }

    /**
     * A RAY WITH NO BEAM DRAWS NOTHING, WHICH IS WHAT KEEPS solar_lance UNCHANGED.
     *
     * <p>`beam` is optional and absent means null, exactly as `trail` and `item` are on Projectile.
     * This uses the one-argument Ray constructor deliberately -- the shape every ray in the repo
     * had before this field existed -- so the test is a statement about the DEFAULT and not merely
     * about a null passed explicitly.
     *
     * <p>Mutation: default `beam` to any id, or drop the null check in stepRay -> this reddens
     * with a beam nobody asked for. Without it, giving every ray a beam would be silent.
     */
    @Test
    void aRayWithNoBeamDrawsNothing() {
        var world = new FakeWorld();
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        world.entities.add(caster);

        cast(world, caster, ability(new CastSpec.Ray(30), new EffectSpec.Visual("solar_lance")));
        world.advanceTicks(5);

        assertEquals(List.of(), world.presentedAlong,
                "solar_lance names no beam and must draw none -- byte-identical to before the field");
        assertEquals(List.of("solar_lance"), world.presented,
                "its impact visual still lands, so this is not a test of a dead cast");
    }
}
