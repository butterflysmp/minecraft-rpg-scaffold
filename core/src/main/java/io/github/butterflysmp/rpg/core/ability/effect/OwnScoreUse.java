package io.github.butterflysmp.rpg.core.ability.effect;

import java.util.List;

/**
 * DO THESE EFFECTS READ THE CASTER'S OWN GEAR SCORE? (the seat's S-A3, 2026-12-20, after the first-pass review of Shatter
 * Step.) The own score is a walk of the whole inventory with a data read per item, so {@code CastExecutor} reads it only
 * for a cast or a hit whose effects contain a {@link EffectSpec.ScoredBy#OWN} damage, at any depth: an area's, a burst's,
 * a trail's, an implosion's or a thrown ember's burst. Otherwise the {@code Caster}'s own score stays
 * {@code GearScore.BASELINE} and nothing reads it.
 *
 * <p>The {@code switch} names EVERY effect record and has no {@code default}. A {@code switch} over a sealed type must
 * cover every permitted type to compile, so a new effect type (one that nests effects above all) cannot be added without
 * a line here saying whether it reads the own score.
 */
public final class OwnScoreUse {

    private OwnScoreUse() {}

    /** True when any of {@code effects}, at any depth, is a damage that says {@code gear_score: own}. */
    public static boolean anyOwn(List<? extends EffectSpec> effects) {
        for (EffectSpec e : effects) {
            if (uses(e)) return true;
        }
        return false;
    }

    /** True when {@code effect}, or an effect it nests, is a damage that says {@code gear_score: own}. */
    public static boolean uses(EffectSpec effect) {
        return switch (effect) {
            case EffectSpec.Damage d -> d.scoredBy() == EffectSpec.ScoredBy.OWN;
            case EffectSpec.RecordedDamage r -> true;   // Time Bomb (update 7): its floor is scaled by his OWN score
            case EffectSpec.WeaponDamage w -> false;
            case EffectSpec.Heal h -> false;
            case EffectSpec.Knockback k -> false;
            case EffectSpec.Status s -> false;
            case EffectSpec.ShotPull p -> false;
            case EffectSpec.Area a -> anyOwn(a.effects());
            case EffectSpec.Burst b -> anyOwn(b.effects());
            case EffectSpec.Trail t -> anyOwn(t.effects());
            case EffectSpec.Implosion i -> i.damage() != null && uses(i.damage());
            case EffectSpec.ThrowEmbers t -> t.burst() != null && uses(t.burst());
            case EffectSpec.Visual v -> false;
            case EffectSpec.AmmoImpact a -> false;
            case EffectSpec.Purify p -> false;   // heals and cleanses; deals no damage (Update 6 piece three, 2026-12-20)
        };
    }
}
