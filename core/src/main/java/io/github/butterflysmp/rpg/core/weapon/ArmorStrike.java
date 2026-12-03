package io.github.butterflysmp.rpg.core.weapon;

/**
 * THE STRIKE, a set-bonus KIND that ACTS (the seat's A3, 2026-12-03; the first set bonus that is not a stat): every
 * {@code cooldownTicks}, a bolt from the wearer to the closest mob within {@code radius} of him that is targeting him or
 * that he hit within {@code hitMemoryTicks}, then from each body struck to the closest not-yet-struck body within
 * {@code jumpRange} of it, up to {@code maxTargets} bodies in all. Each takes {@code damage}, FLAT, wearing
 * {@code element}. WHEN and WHOM are {@code core.combat.ArmorStrikes}'; this is only the content's numbers.
 *
 * <p>Every number is content ({@code set_bonus: - type: strike}); no Java names the set that carries it.
 *
 * @param radius         the reach of the FIRST target, from him, in blocks
 * @param damage         what EACH body struck takes, before its Defense (no falloff along the chain)
 * @param cooldownTicks  ticks between strikes; one clock per wearer, shared by every tier
 * @param element        a loaded element id; the element's own status lands by the existing accrual
 * @param maxTargets     bodies struck in all, the first included
 * @param jumpRange      the reach of each link, from the body before it, in blocks
 * @param hitMemoryTicks how long "he hit it" lasts, in ticks
 * @param boltVisual     the visual drawn along each link (particles only)
 * @param soundVisual    the visual played at him when it fires (its sound)
 */
public record ArmorStrike(double radius, double damage, int cooldownTicks, String element, int maxTargets,
                          double jumpRange, int hitMemoryTicks, String boltVisual, String soundVisual) {

    public ArmorStrike {
        // NEGATED RANGES, so NaN is refused with the rest (ArmorDefinition's defense check states why).
        if (!(radius > 0) || Double.isInfinite(radius)) throw bad("radius", radius);
        if (!(damage > 0) || Double.isInfinite(damage)) throw bad("damage", damage);
        if (cooldownTicks < 1) throw bad("cooldown_ticks", cooldownTicks);
        if (element == null || element.isBlank()) throw new IllegalArgumentException("a strike needs an element");
        if (maxTargets < 1) throw bad("max_targets", maxTargets);
        if (!(jumpRange > 0) || Double.isInfinite(jumpRange)) throw bad("jump_range", jumpRange);
        if (hitMemoryTicks < 0) throw bad("hit_memory_ticks", hitMemoryTicks);
        if (boltVisual == null || boltVisual.isBlank()) throw new IllegalArgumentException("a strike needs a bolt_visual");
        if (soundVisual == null || soundVisual.isBlank()) throw new IllegalArgumentException("a strike needs a sound_visual");
    }

    private static IllegalArgumentException bad(String key, double value) {
        return new IllegalArgumentException("a strike's " + key + " is " + value + "; it must be a finite number above 0"
                + (key.equals("hit_memory_ticks") ? " or 0" : ""));
    }
}
