package io.github.butterflysmp.rpg.core;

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
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * CHRONOS IN THE ENGINE (the seat's T3, T4, T8, 2026-11-28): every cooldown {@link AbilityService} starts goes through
 * {@link CooldownReduction#start}, by the KIND its entry point names; the percent is the snapshot's, read once at the start;
 * the listener hears every start, reduced or not.
 */
class AbilityServiceChronosTest {

    private static final Aim FORWARD = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));
    private static final UUID HIM = new UUID(0, 7);

    /** A plain damage projectile (not a basic attack, so attack speed does not enter), cooldown 140, cost 0. */
    private static AbilityDefinition def(String id, int cooldown) {
        return new AbilityDefinition(id, id, "fire", cooldown, new ResourceCost("mana", 0),
                new CastSpec.Projectile(1.2, 0.03, 100), List.of(new EffectSpec.Damage(5, "fire")));
    }

    private static CombatantSnapshot him(double percent) {
        return new CombatantSnapshot(HIM, Vec3.ZERO, 1.62, true, MobHostility.Side.PLAYER, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0,
                percent);
    }

    private record Rig(AbilityService service, CooldownTracker tracker, AtomicLong tick, List<String> heard) {}

    private static Rig rig(AbilityDefinition... defs) {
        AtomicLong tick = new AtomicLong(1000);
        AbilityRegistry registry = new AbilityRegistry();
        for (AbilityDefinition d : defs) registry.register(d);
        CooldownTracker tracker = new CooldownTracker(tick::get);
        AbilityService service = new AbilityService(registry, tracker, new ResourcePool(tick::get, 100, 1.0));
        List<String> heard = new ArrayList<>();
        service.onCooldownStart((caster, key, start) -> heard.add(start.line("him", key, tick.get())));
        return new Rig(service, tracker, tick, heard);
    }

    /** T4 (i): a weapon trigger is reduced: 140 at 30% starts 98. The control: 0% starts 140. */
    @Test
    void aWeaponTrigger_isReduced() {
        Rig r = rig();
        assertInstanceOf(AbilityService.CastResult.Success.class, r.service().fireTrigger(him(30), def("blast", 140), FORWARD));
        assertEquals(98, r.tracker().ticksRemaining(HIM, "blast"));
        assertEquals(List.of("COOLDOWN start player=him key=blast base=140 reduction=30 ticks=98 kind=weapon tick=1000"),
                r.heard());
        Rig c = rig();
        c.service().fireTrigger(him(0), def("blast", 140), FORWARD);
        assertEquals(140, c.tracker().ticksRemaining(HIM, "blast"), "the control");
    }

    /** T4 (ii) and (iii): the KIND the caller names decides, never the id. An active is reduced; an ultimate is not. */
    @Test
    void anActiveIsReduced_anUltimateIsNot_andACastWithNoKindIsNot() {
        AbilityDefinition lance = def("solar_lance", 100);
        AbilityDefinition smolder = def("smolder", 6000);
        Rig r = rig(lance, smolder);
        Set<String> castable = Set.of("solar_lance", "smolder");
        r.service().cast(him(30), "solar_lance", FORWARD, castable, d -> d, CooldownReduction.Kind.ACTIVE);
        r.service().cast(him(30), "smolder", FORWARD, castable, d -> d, CooldownReduction.Kind.ULTIMATE);
        assertEquals(70, r.tracker().ticksRemaining(HIM, "solar_lance"));
        assertEquals(6000, r.tracker().ticksRemaining(HIM, "smolder"), "BEN: not ultimates");
        assertEquals(List.of(
                "COOLDOWN start player=him key=solar_lance base=100 reduction=30 ticks=70 kind=active tick=1000",
                "COOLDOWN start player=him key=smolder base=6000 reduction=0 ticks=6000 kind=ultimate tick=1000"), r.heard());

        // The SAME ability cast as an ULTIMATE is not reduced: the kind decides, not the id.
        Rig s = rig(lance);
        s.service().cast(him(30), "solar_lance", FORWARD, Set.of("solar_lance"), d -> d, CooldownReduction.Kind.ULTIMATE);
        assertEquals(100, s.tracker().ticksRemaining(HIM, "solar_lance"));
        // And the four-argument cast (no kind) starts OTHER, unreduced.
        Rig o = rig(lance);
        o.service().cast(him(30), "solar_lance", FORWARD, Set.of("solar_lance"));
        assertEquals(100, o.tracker().ticksRemaining(HIM, "solar_lance"));
        assertEquals("COOLDOWN start player=him key=solar_lance base=100 reduction=0 ticks=100 kind=other tick=1000",
                o.heard().getFirst());
    }

    /**
     * T5 IN THE ENGINE: the flat change first, then the percent. A press of "blast_fungus/right_click" (140) with a cooldown
     * tune of -60 (Fast and Fungal III's shape) at 30% starts 56 = (140 - 60) x 0.7, never 140 x 0.7 - 60 = 38 nor 98.
     */
    @Test
    void theOrder_inResolve() {
        var tune = new io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour("fast_and_fungal", 3,
                new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.CastTune("blast_fungus",
                        io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.CastTune.Quantity.COOLDOWN,
                        List.of(20.0, 40.0, 60.0)));
        Rig r = rig();
        r.service().fireTrigger(him(30), def("blast_fungus/right_click", 140), FORWARD, List.of(tune));
        assertEquals(56, r.tracker().ticksRemaining(HIM, "blast_fungus/right_click"));
        assertEquals("COOLDOWN start player=him key=blast_fungus/right_click base=80 reduction=30 ticks=56 kind=weapon tick=1000",
                r.heard().getFirst());
    }

    /** T3: READ ONCE AT THE START. A running cooldown does not move when the percent he wears changes after. */
    @Test
    void aRunningCooldown_isNeverRecomputed() {
        Rig r = rig();
        r.service().fireTrigger(him(30), def("blast", 140), FORWARD);
        r.tick().addAndGet(20);
        // He takes the chestplate off: his next snapshot reads 0. A refused press reads the SAME remaining time.
        AbilityService.CastResult refused = r.service().fireTrigger(him(0), def("blast", 140), FORWARD);
        assertEquals(78, assertInstanceOf(AbilityService.CastResult.OnCooldown.class, refused).ticksRemaining(),
                "98 - 20, never 140 - 20");
        assertEquals(1, r.heard().size(), "a refusal starts nothing");
    }

    /** CC'S CALL: the in-flight floor of a volley is raised again after the percent (a burst is never re-pressed mid-flight). */
    @Test
    void aVolleysInFlightFloor_survivesThePercent() {
        CastSpec volley = new CastSpec.Volley(0, 5, 4, new CastSpec.Projectile(1.2, 0.03, 100));
        AbilityDefinition v = new AbilityDefinition("volley", "volley", "fire", 24, new ResourceCost("mana", 0), volley,
                List.of(new EffectSpec.Damage(5, "fire")));
        int floor = CastSpec.minimumCooldownTicks(volley);
        Rig r = rig();
        r.service().fireTrigger(him(90), v, FORWARD);
        System.out.println("VOLLEY floor=" + floor + " started=" + r.tracker().ticksRemaining(HIM, "volley"));
        assertEquals(Math.max(CooldownReduction.reduce(24, 90), floor), r.tracker().ticksRemaining(HIM, "volley"));
        assertEquals(true, floor > CooldownReduction.reduce(24, 90), "the fixture presents the condition: floor " + floor);
    }
}
