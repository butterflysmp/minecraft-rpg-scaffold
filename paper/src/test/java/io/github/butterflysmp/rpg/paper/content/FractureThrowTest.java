package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.KnockbackPush;
import io.github.butterflysmp.rpg.core.combat.MeleeKnockback;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * K2 (the seat's ruling on FR3, 2026-12-09): FRACTURE'S THROW, EXECUTED against vanilla's Knockback V. BEN: "throws the
 * target back (about as much as knockback 5 would)". The strength is a SEAT PLACEHOLDER; this test holds the arithmetic
 * that chose it, on the shipped {@code bone_club.yml}.
 *
 * <p>Every vanilla figure is READ from the 26.3 jar ({@code docs/accounts/strength-reads.md}, K2):
 * <ul>
 *   <li>{@code LivingEntity.knockback(s, ...)}: {@code s *= 1 - resistance}; the new velocity is
 *       {@code (old.x/2 + away.x*s, onGround ? min(0.4, old.y/2 + s) : old.y, old.z/2 + away.z*s)}.</li>
 *   <li>{@code dealDefaultKnockback}: every hurt by an entity pushes with {@code 0.4000000059604645}, away from the
 *       source's position.</li>
 *   <li>{@code Player.attack}: the extra is {@code getKnockback} (plus 0.5 when sprinting), and {@code getKnockback} is
 *       {@code ATTACK_KNOCKBACK} (a player's: 0.0, the attribute's default) modified by the enchantment, over 2;
 *       {@code knockback.json} adds {@code 1.0 + 1.0 x (level - 1)}.</li>
 *   <li>THE ORDER: our push is {@code entity.getScheduler().run}, a delay of 1, so it lands at the victim's next
 *       {@code executeTick}, which {@code tickChildren} runs before the level's tick; the attack ran earlier, from the
 *       packet queue. So vanilla's base push, then ours, then the body's first move.</li>
 * </ul>
 */
class FractureThrowTest {

    /** READ: {@code dealDefaultKnockback}'s constant, {@code ldc2_w 0.4000000059604645d}. */
    static final double VANILLA_BASE = 0.4000000059604645;

    /** READ: the extra of a Knockback V hit, not sprinting, from a player whose {@code ATTACK_KNOCKBACK} is 0.0. */
    static double knockbackFiveExtra() {
        double attackKnockback = 0.0;                 // Attributes.ATTACK_KNOCKBACK's default (RangedAttribute 0, 0, 5)
        double enchant = 1.0 + 1.0 * (5 - 1);         // knockback.json: base 1.0, per_level_above_first 1.0
        return (attackKnockback + enchant) / 2;       // getKnockback: (attribute modified by the enchant) / 2
    }

    /** READ: {@code LivingEntity.knockback}, on a body with {@code resistance}, pushed along the unit level {@code away}. */
    static Vec3 vanillaKnockback(Vec3 old, double strength, Vec3 away, boolean onGround, double resistance) {
        double s = strength * (1 - resistance);
        return new Vec3(old.x() / 2 + away.x() * s,
                onGround ? Math.min(0.4, old.y() / 2 + s) : old.y(),
                old.z() / 2 + away.z() * s);
    }

    static double level(Vec3 v) {
        return Math.sqrt(v.x() * v.x() + v.z() * v.z());
    }

    private static double fractureStrength() {
        Path content;
        try {
            var url = FractureThrowTest.class.getResource("/content");
            assertNotNull(url, "bundled content is missing from the test classpath");
            content = Path.of(url.toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
        Logger log = Logger.getLogger("FractureThrowTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        WeaponDefinition club = new WeaponLoader(log).loadAll(content.resolve("weapons").toFile()).find("bone_club")
                .orElseThrow();
        List<EffectSpec> onHit = club.trigger(WeaponDefinition.JUMP_ATTACK).map(TriggerBinding::ability).orElseThrow()
                .onHit();
        List<Double> strengths = onHit.stream().filter(e -> e instanceof EffectSpec.Knockback)
                .map(e -> ((EffectSpec.Knockback) e).strength()).toList();
        assertEquals(1, strengths.size(), "Fracture authors exactly one knockback: " + onHit);
        return strengths.get(0);
    }

    @Test
    void theExtraOfKnockbackFiveIsTwoAndAHalf() {
        assertEquals(2.5, knockbackFiveExtra(), 0.0);
    }

    /**
     * From rest, on the ground, no resistance, the attacker at the origin facing the victim at (1.5, 0, 2): vanilla's
     * Knockback V hit (base, then extra) against Fracture's (base, then ours). The level speeds agree; so does the lift.
     */
    @Test
    void fracturesThrowLeavesTheLevelSpeedOfVanillasKnockbackFive() {
        Vec3 attacker = Vec3.ZERO;
        Vec3 victim = new Vec3(1.5, 0, 2);
        Vec3 away = MeleeKnockback.direction(attacker, victim, Optional.empty());
        assertEquals(new Vec3(0.6, 0, 0.8), away, "control: the line from him to it");

        Vec3 afterBase = vanillaKnockback(Vec3.ZERO, VANILLA_BASE, away, true, 0.0);
        Vec3 vanillaFive = vanillaKnockback(afterBase, knockbackFiveExtra(), away, true, 0.0);
        Vec3 fracture = KnockbackPush.added(afterBase, away, fractureStrength());

        System.out.println(String.format(Locale.ROOT,
                "K2 base=%.15f vanillaV=%.15f fracture=%.15f lift vanillaV=%.15f fracture=%.15f strength=%s",
                level(afterBase), level(vanillaFive), level(fracture), vanillaFive.y(), fracture.y(),
                fractureStrength()));
        assertEquals(level(vanillaFive), level(fracture), 1e-6, "the same level speed as vanilla's Knockback V");
        assertEquals(vanillaFive.y(), fracture.y(), 1e-6, "and the same lift: vanilla's capped 0.4, the base's 0.4");
    }

    /**
     * WHY THE ORDER MATTERS, a figure for the report, not a rule: had our push landed BEFORE vanilla's base push, the
     * base would halve it. The same strength would then leave a different speed; the strength is authored for the order
     * READ, and this records by how much it depends on it.
     */
    @Test
    void theStrengthIsAuthoredForTheOrderRead() {
        Vec3 away = new Vec3(0.6, 0, 0.8);
        Vec3 oursFirst = vanillaKnockback(KnockbackPush.added(Vec3.ZERO, away, fractureStrength()), VANILLA_BASE, away,
                true, 0.0);
        Vec3 oursSecond = KnockbackPush.added(vanillaKnockback(Vec3.ZERO, VANILLA_BASE, away, true, 0.0), away,
                fractureStrength());
        System.out.println(String.format(Locale.ROOT, "K2 order: ours first=%.15f ours second (READ)=%.15f",
                level(oursFirst), level(oursSecond)));
        assertEquals(1.55, level(oursFirst), 1e-6, "(2.3 / 2) + 0.4: the order NOT read");
    }

    /**
     * OPEN FOR BEN, EXECUTED: our push does not read knockback resistance; vanilla's does. On a body with resistance
     * 0.5, vanilla's Knockback V leaves half of each push; Fracture's base push is halved and ours is not.
     */
    @Test
    void ourPushIgnoresKnockbackResistance() {
        Vec3 away = new Vec3(0.6, 0, 0.8);
        Vec3 vanillaBase = vanillaKnockback(Vec3.ZERO, VANILLA_BASE, away, true, 0.5);
        Vec3 vanillaFive = vanillaKnockback(vanillaBase, knockbackFiveExtra(), away, true, 0.5);
        Vec3 fracture = KnockbackPush.added(vanillaBase, away, fractureStrength());
        System.out.println(String.format(Locale.ROOT, "K2 resistance 0.5: vanillaV=%.15f fracture=%.15f",
                level(vanillaFive), level(fracture)));
        assertEquals(1.35, level(vanillaFive), 1e-6, "vanilla: 0.2 / 2 + 1.25");
        assertEquals(2.5, level(fracture), 1e-6, "ours: 0.2 + 2.3, the resistance not read");
    }
}
