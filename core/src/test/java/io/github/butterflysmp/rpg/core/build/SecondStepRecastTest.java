package io.github.butterflysmp.rpg.core.build;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.CooldownReduction;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SECOND STEP (Update 6, 2026-12-20; the seat's S4; Ben: "An Aspect to recast Shatter Step: within 3 seconds, free, one
 * recast; the 160 tick cooldown starts after the second dash, or when the window expires"). A REPEAT recast: the aspect's
 * {@code recast:} names its own target. The window is the existing {@link RecastTracker}; what is new is that the
 * follow-up is the same ability, derived, and that its cooldown is HELD by the window ({@link AbilityService}).
 */
class SecondStepRecastTest {

    /** Second Step as content authors it: {@code shatter_step}, from tick 1, a 60 tick window. */
    private static final AspectDefinition.Recast SECOND_STEP = new AspectDefinition.Recast("shatter_step", 1, 60);
    private static final AspectDefinition.Recast UPDRAFT = new AspectDefinition.Recast("recall_updraft", 10, 50);
    private static final Optional<String> NONE = Optional.empty();
    private static final Optional<String> AGAIN = Optional.of("shatter_step");

    private static final Aim FORWARD = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));
    private static final UUID HIM = new UUID(0, 11);

    /** Shatter Step cast by an input at {@code tick}, with Second Step active. */
    private static RecastTracker dashAt(long tick) {
        RecastTracker t = new RecastTracker();
        assertEquals(NONE, t.input(LoadoutSlot.ACTIVE_1, tick, "shatter_step", true), "the casting input is no recast");
        t.castSucceeded("shatter_step", tick, Optional.of(SECOND_STEP));
        return t;
    }

    @Test
    void aRecastNamingItsOwnTargetIsARepeat_andHoldsTheCooldownByItsWindow() {
        assertTrue(SECOND_STEP.repeats("shatter_step"));
        assertEquals(60, SECOND_STEP.cooldownHoldTicks("shatter_step"));
        assertFalse(UPDRAFT.repeats("recall"), "Updraft names another ability: no repeat");
        assertEquals(0, UPDRAFT.cooldownHoldTicks("recall"), "and holds nothing: Recall's cooldown is as it was");
    }

    /** THE WINDOW'S EDGES: a fresh press 60 ticks after the dash dashes again; at 61 it does not. */
    @Test
    void tick60Recasts_tick61DoesNot() {
        assertEquals(AGAIN, dashAt(1000).input(LoadoutSlot.ACTIVE_1, 1060, "shatter_step", true));
        assertEquals(NONE, dashAt(1000).input(LoadoutSlot.ACTIVE_1, 1061, "shatter_step", true));
    }

    @Test
    void oneRecastOnly() {
        RecastTracker t = dashAt(1000);
        assertEquals(AGAIN, t.input(LoadoutSlot.ACTIVE_1, 1020, "shatter_step", true));
        assertEquals(NONE, t.input(LoadoutSlot.ACTIVE_1, 1040, "shatter_step", true), "the third press is no recast");
    }

    /** A DEATH inside the window closes it (StoneCaster.onDeath calls clear; a quit drops the whole tracker). */
    @Test
    void aDeathInsideTheWindowClosesIt() {
        RecastTracker t = dashAt(1000);
        t.clear();
        assertEquals(NONE, t.input(LoadoutSlot.ACTIVE_1, 1020, "shatter_step", true));
    }

    // --- the cooldown --------------------------------------------------------------------------------------------

    private record Rig(AbilityService service, CooldownTracker tracker, ResourcePool mana, AtomicLong tick,
                       List<String> heard) {}

    /** Shatter Step's shape: a dash, cooldown 160, 30 mana. */
    private static AbilityDefinition shatterStep() {
        return new AbilityDefinition("shatter_step", "Shatter Step", "kinetic", 160, new ResourceCost("mana", 30),
                new CastSpec.Dash(12, 2.3, 0.3, CastSpec.DashDirection.MOVEMENT_ELSE_FORWARD),
                List.of(new EffectSpec.Damage(40, "kinetic", EffectSpec.ScoredBy.OWN)));
    }

    private static CombatantSnapshot him() {
        return new CombatantSnapshot(HIM, Vec3.ZERO, 1.62, true, MobHostility.Side.PLAYER, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0);
    }

    private static Rig rig() {
        AtomicLong tick = new AtomicLong(1000);
        AbilityRegistry registry = new AbilityRegistry();
        registry.register(shatterStep());
        CooldownTracker tracker = new CooldownTracker(tick::get);
        ResourcePool mana = new ResourcePool(tick::get, 100, 0.0);
        AbilityService service = new AbilityService(registry, tracker, mana);
        List<String> heard = new ArrayList<>();
        service.onCooldownStart((caster, key, start) -> heard.add(start.line("him", key, tick.get())));
        return new Rig(service, tracker, mana, tick, heard);
    }

    private static AbilityService.CastResult firstDash(Rig r) {
        return r.service().cast(him(), "shatter_step", FORWARD, Set.of("shatter_step"), d -> d,
                CooldownReduction.Kind.ACTIVE, SECOND_STEP.cooldownHoldTicks("shatter_step"));
    }

    /** THE WINDOW RUNS OUT: the first dash stamps 160 + 60, so the cooldown starts when the window ends. */
    @Test
    void withNoRecast_theCooldownStartsWhenTheWindowRunsOut() {
        Rig r = rig();
        assertInstanceOf(AbilityService.CastResult.Success.class, firstDash(r));
        assertEquals(220, r.tracker().ticksRemaining(HIM, "shatter_step"));
        assertEquals(70.0, r.mana().current(HIM, "mana"), 1e-9, "the first dash costs its 30");
        r.tick().set(1060);
        assertEquals(160, r.tracker().ticksRemaining(HIM, "shatter_step"), "the window's end: 160 to go");
        assertEquals(List.of("COOLDOWN start player=him key=shatter_step base=160 reduction=0 ticks=220 kind=active tick=1000"),
                r.heard(), "the trace reports the stamp, the hold included");
    }

    /** THE SECOND DASH: free, derived, and the cooldown starts again from it. */
    @Test
    void theRepeatIsFree_derived_andStartsTheCooldownFromItself() {
        Rig r = rig();
        firstDash(r);
        r.tick().set(1030);
        AbilityService.CastResult second = r.service().recastRepeat(him(), "shatter_step", FORWARD,
                d -> new AbilityDefinition(d.id(), "DERIVED", d.element(), d.cooldownTicks(), d.cost(), d.cast(),
                        d.onHit()),
                CooldownReduction.Kind.ACTIVE);
        AbilityService.CastResult.Success ok = assertInstanceOf(AbilityService.CastResult.Success.class, second,
                "the first dash's cooldown is running, and the repeat is not refused by it");
        assertEquals("DERIVED", ok.ability().displayName(), "the repeat is the DERIVED ability: its fragments ride");
        assertEquals(70.0, r.mana().current(HIM, "mana"), 1e-9, "free: no mana taken");
        assertEquals(160, r.tracker().ticksRemaining(HIM, "shatter_step"), "160 from the second dash");
        assertEquals(2, r.heard().size());
        assertEquals("COOLDOWN start player=him key=shatter_step base=160 reduction=0 ticks=160 kind=active tick=1030",
                r.heard().get(1));
    }

    /** A recast at the window's last tick lands its cooldown exactly where the window's end would have. */
    @Test
    void aRepeatAtTick60EndsWhereTheWindowWould() {
        Rig r = rig();
        firstDash(r);
        r.tick().set(1060);
        r.service().recastRepeat(him(), "shatter_step", FORWARD, d -> d, CooldownReduction.Kind.ACTIVE);
        assertEquals(160, r.tracker().ticksRemaining(HIM, "shatter_step"));
        r.tick().set(1219);
        assertFalse(r.tracker().isReady(HIM, "shatter_step"));
        r.tick().set(1220);
        assertTrue(r.tracker().isReady(HIM, "shatter_step"));
    }

    // --- 2026-12-20, the seat's S-A4: the rows with a cooldown reduction (30%) ---------------------------------------

    /** Him, wearing {@code percent} cooldown reduction (0..100, as the stat reads). */
    private static CombatantSnapshot him(double percent) {
        return new CombatantSnapshot(HIM, Vec3.ZERO, 1.62, true, MobHostility.Side.PLAYER, 0.0, 0.0, 0.0, 0.0, 1.0, percent);
    }

    private static AbilityService.CastResult firstDashAt30(Rig r) {
        return r.service().cast(him(30), "shatter_step", FORWARD, Set.of("shatter_step"), d -> d,
                CooldownReduction.Kind.ACTIVE, SECOND_STEP.cooldownHoldTicks("shatter_step"));
    }

    /**
     * AT 30%: the first dash stamps the REDUCED cooldown plus the whole window, 112 + 60 = 172 (the hold is not reduced);
     * an unused window leaves it ready at 172. EXECUTED (CooldownReduction.start has floors), not predicted.
     */
    @Test
    void at30Percent_theFirstDashStamps112Plus60_andAnUnusedWindowIsReadyAt172() {
        Rig r = rig();
        assertInstanceOf(AbilityService.CastResult.Success.class, firstDashAt30(r));
        assertEquals(172, r.tracker().ticksRemaining(HIM, "shatter_step"));
        assertEquals(List.of("COOLDOWN start player=him key=shatter_step base=160 reduction=30 ticks=172 kind=active tick=1000"),
                r.heard());
        r.tick().set(1171);
        assertFalse(r.tracker().isReady(HIM, "shatter_step"));
        r.tick().set(1172);
        assertTrue(r.tracker().isReady(HIM, "shatter_step"), "ready at 172");
    }

    /** AT 30%: a repeat at tick d stamps 112 from d (the reduced cooldown, no hold). */
    @Test
    void at30Percent_aRepeatStamps112FromItself() {
        Rig r = rig();
        firstDashAt30(r);
        r.tick().set(1025);
        assertInstanceOf(AbilityService.CastResult.Success.class,
                r.service().recastRepeat(him(30), "shatter_step", FORWARD, d -> d, CooldownReduction.Kind.ACTIVE));
        assertEquals(112, r.tracker().ticksRemaining(HIM, "shatter_step"));
        assertEquals("COOLDOWN start player=him key=shatter_step base=160 reduction=30 ticks=112 kind=active tick=1025",
                r.heard().get(1));
        r.tick().set(1136);
        assertFalse(r.tracker().isReady(HIM, "shatter_step"));
        r.tick().set(1137);
        assertTrue(r.tracker().isReady(HIM, "shatter_step"), "ready at 1025 + 112");
    }

    /** The control: a cast with no hold stamps 160, as every other ability does. */
    @Test
    void theControl_noHoldStampsTheCooldownAlone() {
        Rig r = rig();
        r.service().cast(him(), "shatter_step", FORWARD, Set.of("shatter_step"), d -> d, CooldownReduction.Kind.ACTIVE);
        assertEquals(160, r.tracker().ticksRemaining(HIM, "shatter_step"));
    }
}
