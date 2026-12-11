package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.enchant.DamageEnchants;

/**
 * THE SUMMONER WEAPON ENCHANTS, AS A SUMMON CARRIES THEM (the seat's brief of 2026-12-08, "THE FIRST SUMMONER WEAPON
 * ENCHANTS"; Ben, that day: <i>"2. Empower - the summon variant of Sharpness"</i>, <i>"3. Thick Skin - Increases Summon HP
 * by 20/40/60%"</i>).
 *
 * <p><b>CAPTURED AT THE CAST (C2).</b> The percents are read ONCE, off the weapon in his hand when he casts, and fixed on
 * that summon for its life beside its score and element ({@link SummonStore.Summon#cast}). A weapon enchanted later changes
 * nothing until he casts again. Nothing here is saved.
 *
 * <p><b>THE ARITHMETIC (E2, T2).</b> The summon's damage is {@code authored x score / 100 x (1 + empower / 100)} and its
 * max health {@code authored x score / 100 x (1 + thickSkin / 100)}, each computed once at the cast. Every reader of
 * the summon's damage (the Guard's hit and bite, the Sentry's bolt, the Vanguard's melee and bolt) reads the ONE stored
 * figure, {@link SummonStore.Summon#damage}; nothing multiplies again downstream.
 *
 * <p>(A {@code record} is a small immutable class whose constructor and getters Java writes from the list.)
 */
public final class SummonEnchants {

    private SummonEnchants() {}

    /**
     * The percents a summon was cast with. {@code empower} is Empower's (effect {@code summon_damage}), {@code thickSkin}
     * Thick Skin's ({@code summon_health}), {@code bond} Soul Bond's ({@code soul_bond}, 2026-12-08, S1). Zero is "not
     * enchanted", the neutral value of every one.
     */
    public record AtCast(double empower, double thickSkin, double bond) {

        /** A summon cast from a weapon that carries none of them. */
        public static final AtCast NONE = new AtCast(0.0, 0.0, 0.0);

        public AtCast {
            requirePercent("empower", empower);
            requirePercent("thick skin", thickSkin);
            requirePercent("soul bond", bond);
            if (bond > 100.0) throw new IllegalArgumentException("soul bond must be 100 or less, was " + bond);
        }

        /** Empower and Thick Skin, no Soul Bond. */
        public AtCast(double empower, double thickSkin) {
            this(empower, thickSkin, 0.0);
        }

        /** S4: was this summon cast with Soul Bond at any level? */
        public boolean bonded() {
            return bond > 0.0;
        }
    }

    /**
     * E2: the summon's damage from its score-scaled damage. Empower is "the summon variant of Sharpness" (BEN), so the
     * multiplier is Sharpness's own, {@link DamageEnchants#multiplier}: the one place {@code 1 + percent / 100} lives.
     */
    public static double damage(double scaledDamage, double empowerPercent) {
        return scaledDamage * DamageEnchants.multiplier(empowerPercent);
    }

    /** T2: the summon's max health from its score-scaled health: {@code 1 + percent / 100} (BEN: "Increases Summon HP"). */
    public static double health(double scaledHealth, double thickSkinPercent) {
        return scaledHealth * (1.0 + thickSkinPercent / 100.0);
    }

    static void requirePercent(String what, double percent) {
        if (!Double.isFinite(percent) || percent < 0.0) {
            throw new IllegalArgumentException(what + " must be a finite percent of 0 or more, was " + percent);
        }
    }
}
