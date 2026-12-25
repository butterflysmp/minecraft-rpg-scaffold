package io.github.butterflysmp.rpg.core;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.RapidFire;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.CooldownReduction;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * GUNSLINGER'S CROSSBOW RULE AT THE STAMP (update 8 piece l, C5, 2026-12-24): the cooldown a press STARTS is the weapon's divided
 * by 1.5, and Chronos's percent comes after it. Fired through {@link WeaponService} and {@link AbilityService}, and read off
 * the tracker the refusal and the cooldown line read.
 */
class AbilityServiceRapidFireTest {

    private static final Aim FORWARD = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));
    private static final UUID HIM = new UUID(0, 7);
    private static final int[] SHIPPED = {12, 16, 20, 32, 40};
    private static final int[] CHRONOS = {0, 10, 20, 30};

    private static AbilityDefinition shot(int cooldown, CastSpec cast) {
        return new AbilityDefinition("w/right_click", "Fire", "kinetic", cooldown, new ResourceCost("mana", 0), cast,
                List.of(new EffectSpec.Damage(5, "kinetic")));
    }

    private static final CastSpec BOLT = new CastSpec.Projectile(1.2, 0.03, 100);

    private static CombatantSnapshot him(double percent) {
        return new CombatantSnapshot(HIM, Vec3.ZERO, 1.62, true, MobHostility.Side.PLAYER, 1.0, 0.0, 0.0, 0.0, 1.0, percent);
    }

    private final AtomicLong tick = new AtomicLong(1000);
    private final AbilityRegistry registry = new AbilityRegistry();
    private final CooldownTracker tracker = new CooldownTracker(tick::get);
    private final AbilityService abilities = new AbilityService(registry, tracker, new ResourcePool(tick::get, 100, 1.0));
    private final WeaponService weapons = new WeaponService(abilities);

    private long stamped(AbilityDefinition def, double percent, double rate) {
        tick.addAndGet(10_000);
        assertInstanceOf(AbilityService.CastResult.Success.class, weapons.fire(him(percent), new TriggerBinding("right_click", def),
                FORWARD, List.of(), rate));
        return tracker.ticksRemaining(HIM, def.id());
    }

    @Test
    void everyShippedCooldownAtEveryChronosLevel() {
        List<String> rows = new ArrayList<>();
        for (int c : SHIPPED) {
            StringBuilder row = new StringBuilder("base=" + c);
            for (int p : CHRONOS) {
                long on = stamped(shot(c, BOLT), p, 1.5);
                assertEquals(CooldownReduction.reduce((4 * c + 3) / 6, p), on, c + " at " + p + "%: divided, then Chronos");
                assertEquals(CooldownReduction.reduce(c, p), stamped(shot(c, BOLT), p, RapidFire.NORMAL), "off, " + c + " at " + p);
                row.append(" ").append(p).append("%=").append(on);
            }
            rows.add(row.toString());
        }
        rows.forEach(r -> System.out.println("GUNSLINGER COOLDOWN " + r));
        assertEquals(List.of(
                "base=12 0%=8 10%=7 20%=6 30%=6",
                "base=16 0%=11 10%=10 20%=9 30%=8",
                "base=20 0%=13 10%=12 20%=10 30%=9",
                "base=32 0%=21 10%=19 20%=17 30%=15",
                "base=40 0%=27 10%=24 20%=22 30%=19"), rows, "READ off this run");
    }

    /** Divided BEFORE Chronos, and the two orders do not always agree: a case where they differ, so the order is seen. */
    @Test
    void chronosStaysLast() {
        int differ = 0;
        for (int c = 12; c <= 40; c += 4) {
            for (int p = 1; p <= 30; p++) {
                int before = CooldownReduction.reduce(RapidFire.cooldownTicks(c, 1.5, 0), p);
                int after = RapidFire.cooldownTicks(CooldownReduction.reduce(c, p), 1.5, 0);
                assertEquals(before, stamped(shot(c, BOLT), p, 1.5), c + " at " + p + "%");
                if (before != after) differ++;
            }
        }
        System.out.println("GUNSLINGER ORDER cells where the other order differs: " + differ);
        assertEquals(true, differ > 0, "CONTROL: the grid can tell the two orders apart");
    }

    /** The cast's own minimum holds: a volley of 3 shots, 8 apart, is never pressed again before its last. */
    @Test
    void neverBelowTheCastsOwnMinimum() {
        CastSpec volley = new CastSpec.Volley(8, 3, 8, BOLT);
        assertEquals(24, CastSpec.minimumCooldownTicks(volley));
        assertEquals(24, stamped(shot(32, volley), 0, 1.5));
        assertEquals(27, stamped(shot(40, volley), 0, 1.5), "CONTROL: above it, it is divided");
        assertEquals(24, stamped(shot(40, volley), 30, 1.5));
    }

    /** One already running is neither shortened when Gunslinger starts nor lengthened when it ends. */
    @Test
    void aRunningCooldownIsLeftAlone() {
        AbilityDefinition d = shot(40, BOLT);
        assertEquals(40, stamped(d, 0, RapidFire.NORMAL));
        tick.addAndGet(10);
        assertEquals(new AbilityService.CastResult.OnCooldown(30), weapons.fire(him(0), new TriggerBinding("right_click", d),
                FORWARD, List.of(), 1.5), "refused, and still 30 to go");
        assertEquals(30, tracker.ticksRemaining(HIM, d.id()));
        assertEquals(27, stamped(d, 0, 1.5));
        tick.addAndGet(10);
        assertEquals(new AbilityService.CastResult.OnCooldown(17), weapons.fire(him(0), new TriggerBinding("right_click", d),
                FORWARD, List.of(), RapidFire.NORMAL));
    }

    /** An ability's cooldown, an active's or an ultimate's, is stamped as authored: cast() has no rate to be given. */
    @Test
    void anAbilitysCooldownIsNeverDivided() {
        registry.register(new AbilityDefinition("gunslinger", "Gunslinger", "kinetic", 600, new ResourceCost("mana", 0),
                new CastSpec.RapidFire(120, 0.5, null, null), List.of()));
        for (CooldownReduction.Kind kind : CooldownReduction.Kind.values()) {
            tick.addAndGet(10_000);
            assertInstanceOf(AbilityService.CastResult.Success.class, abilities.cast(him(0), "gunslinger", FORWARD, Set.of("gunslinger"),
                    java.util.function.UnaryOperator.identity(), kind));
            assertEquals(600, tracker.ticksRemaining(HIM, "gunslinger"), kind.name());
        }
        tick.addAndGet(10_000);
        abilities.cast(him(30), "gunslinger", FORWARD, Set.of("gunslinger"), java.util.function.UnaryOperator.identity(),
                CooldownReduction.Kind.ACTIVE);
        assertEquals(420, tracker.ticksRemaining(HIM, "gunslinger"), "Chronos III shortens an active, as every active's");
        // And the plain entry points of a weapon trigger stamp as authored.
        tick.addAndGet(10_000);
        abilities.fireTrigger(him(0), shot(40, BOLT), FORWARD);
        assertEquals(40, tracker.ticksRemaining(HIM, "w/right_click"));
    }
}
