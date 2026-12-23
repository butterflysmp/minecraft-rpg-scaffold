package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.shape.Implosion;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WHISPER OF THE VOID'S ARROWS, flown through the real {@link CastExecutor} and {@link ProjectileFlight} against the
 * fake world (the seat's brief R1, 2026-12-18). The arrow flies down +x at 2 blocks a tick from (0, 1, 0), no gravity;
 * {@code boxHits} is on, so the impact point is where the arrow ENTERS the body's box (x = 8.7, y = 1 for a body whose
 * feet are at (9, 0, 0)), which differs from the feet on two axes.
 */
class WhisperVoidPullShotTest {

    private static final String SOURCE = "whisper_of_the_void/draw";
    private static final double ATTACK = 40.0;
    private static final double EPS = 1e-9;
    private static final Vec3 FEET = new Vec3(9, 0, 0);
    private static final Aim EAST = new Aim(new Vec3(0, 1, 0), new Vec3(1, 0, 0));

    /** The weapon's default row (Ben's 4 blocks, every 4th) with the Phage's drag, after its own damage and knockback. */
    static AbilityDefinition arrow() {
        var pull = new EffectSpec.ShotPull(4, new Implosion(4, Implosion.Falloff.VANILLA_EXPLOSION, 0, 0,
                Implosion.Resistance.EXPLOSION_KNOCKBACK, 20, 0.33), "void_implosion");
        return new AbilityDefinition(SOURCE, "Whisper", "void", 0, ResourceCost.FREE,
                new CastSpec.Projectile(2.0, 0.0, 40, null, null, null, "arrow", null, 0, null, 0.0, null,
                        ProjectileFlight.NO_DRAG),
                List.of(new EffectSpec.WeaponDamage("void", 1.0), new EffectSpec.Knockback(0.1), pull));
    }

    static List<ActiveBehaviour> voidpiercer(int level) {
        return List.of(new ActiveBehaviour("voidpiercer", level, new EnchantBehaviour.VoidPull("whisper_of_the_void",
                List.of(5.0, 6.0, 7.0), List.of(4, 3, 2))));
    }

    private static FakeWorld world() {
        var world = new FakeWorld();
        world.boxHits = true;
        return world;
    }

    private static FakeWorld.Dummy shooter(FakeWorld world) {
        var caster = new FakeWorld.Dummy(Vec3.ZERO);
        caster.player = true;
        caster.attackDamage = ATTACK;
        world.entities.add(caster);
        return caster;
    }

    private static FakeWorld.Dummy body(FakeWorld world, Vec3 at) {
        var d = new FakeWorld.Dummy(at);
        d.health = 1000;
        world.entities.add(d);
        return d;
    }

    /** Fire one arrow as the weapon's own trigger (a weapon hit), WITHOUT letting it fly. */
    private static void fire(FakeWorld world, FakeWorld.Dummy caster) {
        var def = arrow();
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.fireTrigger(caster.snapshot(), def, EAST));
        new CastExecutor(world).execute(success);
    }

    private static void fireAndLand(FakeWorld world, FakeWorld.Dummy caster) {
        fire(world, caster);
        world.advanceTicks(45);
    }

    // ===================================================================================== THE CENTRE

    /** The 4th arrow places the pull at the struck body's FEET; the impact point (x 8.7, y 1) is not used. */
    @Test
    void theFourthArrowPlacesThePullAtTheTargetsFeetNotTheImpactPoint() {
        var world = world();
        var caster = shooter(world);
        var target = body(world, FEET);
        for (int i = 1; i <= 3; i++) {
            fireAndLand(world, caster);
            assertEquals(0, world.drags.size(), "arrow " + i + " carries nothing");
        }
        fireAndLand(world, caster);
        assertEquals(1, world.drags.size(), "the 4th carries it");
        var drag = world.drags.get(0);
        Vec3 impact = new Vec3(8.7, 1, 0);
        assertNotEquals(impact.x(), FEET.x(), "the fixture's two candidates differ on x");
        assertNotEquals(impact.y(), FEET.y(), "and on y");
        assertEquals(FEET.x(), drag.origin().x(), EPS, "centre x is the feet's");
        assertEquals(FEET.y(), drag.origin().y(), EPS, "centre y is the feet's");
        assertEquals(FEET.z(), drag.origin().z(), EPS);
        assertEquals(4.0, drag.shape().reach(), EPS, "the default reach");
        assertEquals(0.33, drag.shape().drag(), EPS);
        assertEquals(20, drag.shape().durationTicks());
        assertEquals(Implosion.Resistance.EXPLOSION_KNOCKBACK, drag.shape().resistance());
        assertEquals(EffectSpec.Affects.MOBS, drag.affects());
        assertEquals(caster.id(), drag.casterId());
        assertEquals(List.of(4.0), world.presentedRadius, "the visual once, at the reach");
        assertTrue(world.presented.contains("void_implosion"));
        assertTrue(world.namedLines.stream().anyMatch(l -> l.startsWith("VOIDPULL placed player=Dummy source=" + SOURCE
                + " target=body1 " + target.id() + " at=9.000 0.000 0.000 reach=4 tick=")), world.namedLines.toString());
    }

    // ===================================================================================== THE ARROW ITSELF

    /** A carrying arrow lands exactly what a plain one does: its damage and its knockback; the pull adds no damage. */
    @Test
    void aCarryingArrowsDamageAndKnockbackAreUnchangedAndThePullDealsNothing() {
        var world = world();
        var caster = shooter(world);
        var target = body(world, FEET);
        var bystander = body(world, new Vec3(9, 0, 2));   // inside the pull's 4, off the arrow's line
        for (int i = 1; i <= 3; i++) fireAndLand(world, caster);
        double before = target.health;
        fireAndLand(world, caster);
        assertEquals(1, world.drags.size());
        assertEquals(ATTACK, before - target.health, EPS, "the 4th arrow's damage is the plain arrow's");
        assertEquals(4, target.damageCalls, "one damage per arrow, none from the pull");
        assertEquals(4, target.knockbackCalls, "one knockback per arrow");
        assertEquals(0.1, target.lastKnockbackStrength, EPS);
        assertEquals(0, bystander.damageCalls, "the pull damages no one");
        assertEquals(1000, bystander.health, EPS);
    }

    /** A non-carrying arrow places nothing; a carrying one that hits a wall or nothing places nothing, and the count is 0. */
    @Test
    void aCarryingArrowWithNoTargetPlacesNothingAndTheCountHasReturned() {
        var world = world();
        var caster = shooter(world);
        // No body at all: four misses.
        for (int i = 1; i <= 4; i++) fireAndLand(world, caster);
        assertEquals(0, world.drags.size(), "the 4th missed: nothing placed");
        assertEquals(0, world.shotCounts().of(caster.id(), SOURCE), "the count returned to 0 all the same");
        assertTrue(world.namedLines.get(3).contains(" before=3 after=0 every=4 reach=4 carries=true "), world.namedLines.get(3));
        // A wall before the body: four more, the 4th carrying into the wall.
        var target = body(world, FEET);
        world.wallX = 5;
        for (int i = 1; i <= 4; i++) fireAndLand(world, caster);
        assertEquals(0, world.drags.size(), "the wall resolves no body");
        assertEquals(0, target.damageCalls);
    }

    // ===================================================================================== THE SHOT'S FRAME

    /** The count moves when the arrow is FIRED, not when it lands: read before it has flown a tick. */
    @Test
    void theCountIsTakenOnTheShotsFrame() {
        var world = world();
        var caster = shooter(world);
        body(world, FEET);
        fire(world, caster);
        assertEquals(1, world.shotCounts().of(caster.id(), SOURCE), "counted at the shot");
        assertEquals(1, world.namedLines.size(), "and its line written at the shot");
        assertTrue(world.namedLines.get(0).startsWith("VOIDPULL shot player=Dummy source=" + SOURCE
                + " level=0 before=0 after=1 every=4 reach=4 carries=false tick="), world.namedLines.get(0));
    }

    /** The row travels with the arrow: fired at level 3 (reach 7, every 2nd), it lands at 7 though the bow changed. */
    @Test
    void theCarryingArrowsReachIsTheShotFramesRow() {
        var world = world();
        var caster = shooter(world);
        body(world, FEET);
        caster.behaviours = voidpiercer(3);
        fireAndLand(world, caster);
        assertEquals(0, world.drags.size(), "the 1st of every 2nd");
        fire(world, caster);
        caster.behaviours = List.of();   // he takes the enchant off while it flies
        world.advanceTicks(45);
        assertEquals(1, world.drags.size(), "the 2nd carries");
        assertEquals(7.0, world.drags.get(0).shape().reach(), EPS, "level 3's reach, the shot's");
    }

    /** Level 2: every 3rd arrow, 6 blocks. */
    @Test
    void levelTwoIsEveryThirdAtSix() {
        var world = world();
        var caster = shooter(world);
        body(world, FEET);
        caster.behaviours = voidpiercer(2);
        for (int i = 1; i <= 9; i++) fireAndLand(world, caster);
        assertEquals(3, world.drags.size(), "arrows 3, 6 and 9");
        for (var drag : world.drags) assertEquals(6.0, drag.shape().reach(), EPS);
    }

    /** RULED for R1: a pierced second body gets no pull; ONE per carrying arrow, at the FIRST body it damages. */
    @Test
    void aPiercingCarryingArrowPlacesOnePullAtTheFirstBody() {
        var world = world();
        var caster = shooter(world);
        caster.pierces = 1;
        caster.behaviours = voidpiercer(3);   // every 2nd
        var first = body(world, FEET);
        var second = body(world, new Vec3(13, 0, 0));
        fireAndLand(world, caster);
        fireAndLand(world, caster);
        assertEquals(2, first.damageCalls);
        assertEquals(2, second.damageCalls, "both arrows pierced to the second");
        assertEquals(1, world.drags.size(), "one pull for the carrying arrow");
        assertEquals(FEET.x(), world.drags.get(0).origin().x(), EPS, "at the first body");
    }

    // ===================================================================================== B2 (amendment 1, 2026-12-18)

    /**
     * B2: a carrying arrow whose damage does NOT land on its first body places NO pull there; with a pierce left, the pull
     * goes to the FIRST body its damage DOES land on. The refused first body is CAUSED ({@code struckAsDead}: the ray
     * strikes it, its snapshot says not alive, so the Damage arm refuses it). NO SHIPPED PATH REACHES THIS: the server's
     * ray returns live bodies only and the snapshot reads alive at the same moment; the arm's other refusal (a resolved
     * amount of 0) refuses every body of the arrow alike. Mutation: the {@code !landed[0]} clause deleted.
     */
    @Test
    void aCarryingArrowWhoseDamageDoesNotLandOnItsFirstBodyPlacesThePullAtTheNextBodyItLandsOn() {
        var world = world();
        var caster = shooter(world);
        caster.pierces = 1;
        caster.behaviours = voidpiercer(3);   // every 2nd
        var refused = body(world, FEET);
        refused.struckAsDead = true;
        var second = body(world, new Vec3(13, 0, 0));
        fireAndLand(world, caster);
        fireAndLand(world, caster);
        assertEquals(0, refused.damageCalls, "CONTROL: the Damage arm refused the first body both times");
        assertEquals(2, second.damageCalls, "and both arrows pierced on to the second, where it landed");
        assertEquals(1, world.drags.size(), "one pull for the carrying arrow");
        assertEquals(13.0, world.drags.get(0).origin().x(), EPS, "at the second body's feet, never the refused first's (9)");
        assertTrue(world.namedLines.stream().anyMatch(l -> l.startsWith("VOIDPULL placed ") && l.contains(" "
                + second.id() + " at=13.000 0.000 0.000 reach=7 ")), world.namedLines.toString());
    }

    /** B2, with no pierce: the arrow ends on the refused body, and no pull is placed anywhere. */
    @Test
    void aCarryingArrowThatEndsOnABodyItsDamageDoesNotLandOnPlacesNothing() {
        var world = world();
        var caster = shooter(world);
        caster.behaviours = voidpiercer(3);
        var refused = body(world, FEET);
        refused.struckAsDead = true;
        fireAndLand(world, caster);
        fireAndLand(world, caster);
        assertEquals(0, refused.damageCalls);
        assertEquals(0, world.drags.size(), "no landed damage, no pull");
        assertEquals(0, world.shotCounts().of(caster.id(), SOURCE), "the count returned to 0 all the same");
    }

    // ===================================================================================== B6 (amendment 1, 2026-12-18)

    /** The same arrow WITHOUT the pull: what a plain hit of this weapon does. */
    static AbilityDefinition plainArrow() {
        var a = arrow();
        return new AbilityDefinition(a.id(), a.displayName(), a.element(), a.cooldownTicks(), a.cost(), a.cast(),
                a.onHit().stream().filter(e -> !(e instanceof EffectSpec.ShotPull)).toList());
    }

    /**
     * B6: A CARRYING ARROW'S HIT IS A PLAIN ARROW'S HIT PLUS THE PULL, AND NOTHING ELSE. READ: {@code detonate} is one
     * {@code effects.applyAll(ability.onHit(), caster, target, impact)}, and the carrying path runs that same applyAll
     * through an applier on the same world that wraps the same listener. EXECUTED here: four arrows each way, at the
     * same body, in two fresh worlds. EVERY collection and map the fake world records is compared (ids named by role,
     * any other id and identity hash masked); the five the pull is allowed to add differ by EXACTLY the pull's entries.
     * The target's and the caster's every public field match. The DirectDamage listener sees the same calls.
     * Mutation: the carrying path's listener not forwarded.
     */
    @Test
    void aCarryingHitEqualsAPlainHitPlusThePull() throws Exception {
        var carrying = world();
        var carryingCaster = shooter(carrying);
        var carryingTarget = body(carrying, FEET);
        List<String> carryingDirect = new java.util.ArrayList<>();
        var plain = world();
        var plainCaster = shooter(plain);
        var plainTarget = body(plain, FEET);
        List<String> plainDirect = new java.util.ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            fireWith(carrying, carryingCaster, arrow(), carryingDirect);
            fireWith(plain, plainCaster, plainArrow(), plainDirect);
        }
        assertEquals(1, carrying.drags.size(), "CONTROL: the 4th carrying arrow placed its pull");
        assertEquals(0, plain.drags.size(), "CONTROL: the plain arrows placed none");
        assertEquals(4, plainDirect.size(), "CONTROL: four plain hits reported");
        assertEquals(4, plain.traced.size(), "CONTROL: the records compared below are not empty: four HURT traces");
        assertEquals(4, plain.primaryHits.size(), "CONTROL: and four primary hits");
        assertEquals(plainDirect, carryingDirect, "the listener saw the same hits");

        var allowed = java.util.Set.of("drags", "presented", "presentedAt", "presentedRadius", "namedLines");
        int compared = 0;
        for (var f : FakeWorld.class.getFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.getName().equals("entities")) continue;
            Object c = f.get(carrying);
            Object p = f.get(plain);
            if (!(c instanceof java.util.Collection<?>) && !(c instanceof java.util.Map<?, ?>)) continue;
            compared++;
            List<String> cs = normalised(c, carryingCaster, carryingTarget);
            List<String> ps = normalised(p, plainCaster, plainTarget);
            if (allowed.contains(f.getName())) continue;
            assertEquals(ps, cs, "the fake world's " + f.getName());
        }
        // 44: FakeWorld's 45 `public final` List, Map and Set fields at this branch, less `entities` (the dummies, compared
        // field by field below). A field added to the fake moves this, so a new record cannot be silently left out.
        // 45 since Update 6 piece two (2026-12-20): FakeWorld gained `scheduledNear` (where a scheduled task was asked to run).
        // RESTATED 2026-12-20 (Purify's amendment, the seat's P-A1): 46, FakeWorld gained `elsewhere` (bodies in another
        // world, which its combatant() does not find). Empty in both runs here, so it compares equal.
        // 2026-12-20, INSTANT BEAMS: 45, for `continuedAt` (every continueAt the ray walk asked); FakeWorld now has 46.
        // 2026-12-20, ON THE JOINED LINE (Update 6 tidy, T11): 47, FakeWorld's 48 such fields, less `entities`. The two
        // notes above were each counted on its own branch; joined, the line has both `elsewhere` (Purify) and
        // `continuedAt` (the beams), so neither note's figure is the one asserted below.
        // 2026-12-22, INFERNO (the seat's I5 to I8): 50, for `orbitBodies`, `timerCalls` and `timersShown` (the ring's
        // bodies and its bar). Empty in both runs here, so each compares equal.
        assertEquals(50, compared, "every collection and map the fake world declares");
        assertEquals(List.of("void_implosion"), carrying.presented, "the pull's visual, and nothing else drawn");
        assertEquals(List.of(), plain.presented);
        assertEquals(List.of(4.0), carrying.presentedRadius);
        assertEquals(List.of(), plain.presentedRadius);
        assertEquals(List.of(FEET), carrying.presentedAt);
        assertEquals(List.of(), plain.presentedAt);
        assertEquals(List.of(), plain.namedLines, "a plain arrow writes no named line");
        assertEquals(5, carrying.namedLines.size(), "four shot lines and one placed line");
        assertTrue(carrying.namedLines.stream().allMatch(l -> l.startsWith("VOIDPULL ")), carrying.namedLines.toString());

        assertEquals(fields(plainTarget), fields(carryingTarget), "the struck body, field by field");
        assertEquals(fields(plainCaster), fields(carryingCaster), "the shooter, field by field");
    }

    private static void fireWith(FakeWorld world, FakeWorld.Dummy caster, AbilityDefinition def, List<String> direct) {
        var registry = new AbilityRegistry();
        registry.register(def);
        var service = new AbilityService(registry, new CooldownTracker(() -> 0L), new ResourcePool(() -> 0L, 100, 1));
        var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                service.fireTrigger(caster.snapshot(), def, EAST));
        new CastExecutor(world, () -> {}, (amount, element) -> direct.add(amount + " " + element)).execute(success);
        world.advanceTicks(45);
    }

    private static final java.util.regex.Pattern UUID_TEXT =
            java.util.regex.Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    private static String mask(Object o, FakeWorld.Dummy caster, FakeWorld.Dummy target) {
        String s = String.valueOf(o).replace(caster.id().toString(), "CASTER").replace(target.id().toString(), "TARGET");
        return UUID_TEXT.matcher(s).replaceAll("<id>").replaceAll("@[0-9a-f]+", "@obj");
    }

    private static List<String> normalised(Object value, FakeWorld.Dummy caster, FakeWorld.Dummy target) {
        List<String> out = new java.util.ArrayList<>();
        if (value instanceof java.util.Map<?, ?> m) {
            for (var e : m.entrySet()) out.add(mask(e.getKey(), caster, target) + "=" + mask(e.getValue(), caster, target));
            java.util.Collections.sort(out);   // a map keyed by a random marker id has no order to compare
        } else {
            for (Object o : (java.util.Collection<?>) value) out.add(mask(o, caster, target));
            if (value instanceof java.util.Set<?>) java.util.Collections.sort(out);
        }
        return out;
    }

    private static java.util.Map<String, String> fields(FakeWorld.Dummy d) throws IllegalAccessException {
        var out = new java.util.TreeMap<String, String>();
        for (var f : FakeWorld.Dummy.class.getFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            out.put(f.getName(), UUID_TEXT.matcher(String.valueOf(f.get(d))).replaceAll("<id>").replaceAll("@[0-9a-f]+", "@obj"));
        }
        return out;
    }
}
