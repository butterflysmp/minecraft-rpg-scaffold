package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.enchant.DamageEnchants;
import io.github.butterflysmp.rpg.core.weapon.GearScore;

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
     * Thick Skin's ({@code summon_health}), {@code bond} Soul Bond's ({@code soul_bond}, 2026-12-08, S1), {@code mark}
     * Mark's ({@code summon_mark}, 2026-12-21, M1). {@code battery} is Arcane Battery's ({@code summon_battery},
     * 2026-12-21, A1): HP per mana at score 100, not a percent. {@code fireball} is the Fireball enchant's
     * ({@code summon_fireball}, 2026-12-22, W3): the ridden fireball's DAMAGE at score 100, the enchant's value at its
     * level (40 / 60 / 80), not a percent; 0 is "this summon has no fireball" ({@link SummonFireball#click}). {@code train}
     * is Blaze Train's ({@code summon_train}, 2026-12-22, X3): a touch's damage at score 100. {@code manaBurn} is Mana
     * Burn's ({@code scorch_boost}, 2026-12-22, Y3): the PERCENT every fire hit of the summon stamps its scorch with
     * ({@link #scorchStamp}), 10 / 20 / 30. {@code swarm} is Swarm's ({@code summon_swarm}, u7/bf-swarm, S1):
     * the SECONDS a hive's life is lengthened by, 6 / 12 / 18 ({@link SummonHive#lifeTicks}). {@code territorial} is
     * Territorial's ({@code summon_territorial}, u7/bg-territorial, T1): the BEES a hive releases when it times out or is
     * destroyed, 4 / 5 / 6 ({@link SummonHive#releases}). Zero is "not enchanted", the neutral value of every one.
     */
    public record AtCast(double empower, double thickSkin, double bond, double mark, double battery, double fireball,
                         double train, double manaBurn, double swarm, double territorial) {

        /** A summon cast from a weapon that carries none of them. */
        public static final AtCast NONE = new AtCast(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);

        public AtCast {
            requirePercent("empower", empower);
            requirePercent("thick skin", thickSkin);
            requirePercent("soul bond", bond);
            requirePercent("mark", mark);
            if (!Double.isFinite(battery) || battery < 0.0) {
                throw new IllegalArgumentException("arcane battery must be a finite 0 or more, was " + battery);
            }
            if (!Double.isFinite(fireball) || fireball < 0.0) {
                throw new IllegalArgumentException("fireball must be a finite 0 or more, was " + fireball);
            }
            if (!Double.isFinite(train) || train < 0.0) {
                throw new IllegalArgumentException("train must be a finite 0 or more, was " + train);
            }
            if (!Double.isFinite(manaBurn) || manaBurn < 0.0) {   // Y3 (2026-12-22)
                throw new IllegalArgumentException("mana burn must be a finite 0 or more, was " + manaBurn);
            }
            if (!Double.isFinite(swarm) || swarm < 0.0) {   // S1 (u7/bf-swarm, 2026-12-22)
                throw new IllegalArgumentException("swarm must be a finite 0 or more, was " + swarm);
            }
            if (!Double.isFinite(territorial) || territorial < 0.0) {   // T1 (u7/bg-territorial, 2026-12-22)
                throw new IllegalArgumentException("territorial must be a finite 0 or more, was " + territorial);
            }
            if (bond > 100.0) throw new IllegalArgumentException("soul bond must be 100 or less, was " + bond);
        }

        /** Every enchant before the Fireball enchant (2026-12-22): no ride ability carried. */
        public AtCast(double empower, double thickSkin, double bond, double mark, double battery) {
            this(empower, thickSkin, bond, mark, battery, 0.0);
        }

        /** Every enchant before Swarm (u7/bf-swarm, 2026-12-22, S1): no hive seconds added. */
        public AtCast(double empower, double thickSkin, double bond, double mark, double battery, double fireball,
                      double train, double manaBurn) {
            this(empower, thickSkin, bond, mark, battery, fireball, train, manaBurn, 0.0);
        }

        /** Every enchant before Territorial (u7/bg-territorial, 2026-12-22, T1): no bees released. */
        public AtCast(double empower, double thickSkin, double bond, double mark, double battery, double fireball,
                      double train, double manaBurn, double swarm) {
            this(empower, thickSkin, bond, mark, battery, fireball, train, manaBurn, swarm, 0.0);
        }

        /** T1: this cast with Territorial's bees ({@code territorial}) in place of its own. */
        public AtCast withTerritorial(double territorial) {
            return new AtCast(empower, thickSkin, bond, mark, battery, fireball, train, manaBurn, swarm, territorial);
        }

        /** S1: this cast with Swarm's seconds ({@code swarm}) in place of its own. */
        public AtCast withSwarm(double swarm) {
            return new AtCast(empower, thickSkin, bond, mark, battery, fireball, train, manaBurn, swarm, territorial);
        }

        /** Every enchant before Mana Burn reached a summon (2026-12-22, Y3): no scorch stamp. */
        public AtCast(double empower, double thickSkin, double bond, double mark, double battery, double fireball,
                      double train) {
            this(empower, thickSkin, bond, mark, battery, fireball, train, 0.0);
        }

        /** Every enchant before Blaze Train (2026-12-22, X3): Fireball at most. */
        public AtCast(double empower, double thickSkin, double bond, double mark, double battery, double fireball) {
            this(empower, thickSkin, bond, mark, battery, fireball, 0.0);
        }

        /** This cast with the Fireball enchant's damage at score 100 ({@code fireball}) in place of its own. */
        public AtCast withFireball(double fireball) {
            return new AtCast(empower, thickSkin, bond, mark, battery, fireball, train, manaBurn, swarm, territorial);
        }

        /** Empower, Thick Skin, Soul Bond and Mark, no Arcane Battery (every summon before 2026-12-21's battery). */
        public AtCast(double empower, double thickSkin, double bond, double mark) {
            this(empower, thickSkin, bond, mark, 0.0);
        }

        /** Empower, Thick Skin and Soul Bond, no Mark (every summon before 2026-12-21). */
        public AtCast(double empower, double thickSkin, double bond) {
            this(empower, thickSkin, bond, 0.0);
        }

        /** Empower and Thick Skin, no Soul Bond. */
        public AtCast(double empower, double thickSkin) {
            this(empower, thickSkin, 0.0);
        }

        /** X3: this cast with Blaze Train's damage at score 100 ({@code train}) in place of its own. */
        public AtCast withTrain(double train) {
            return new AtCast(empower, thickSkin, bond, mark, battery, fireball, train, manaBurn, swarm, territorial);
        }

        /** Y3: this cast with Mana Burn's percent ({@code manaBurn}) in place of its own. */
        public AtCast withManaBurn(double manaBurn) {
            return new AtCast(empower, thickSkin, bond, mark, battery, fireball, train, manaBurn, swarm, territorial);
        }

        /** X3: was this summon cast with Blaze Train active at level 1 or more? */
        public boolean carriesTrain() {
            return train > 0.0;
        }

        /** W3: was this summon cast with the Fireball enchant active at level 1 or more? */
        public boolean carriesFireball() {
            return fireball > 0.0;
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

    /**
     * Y3 (the seat's brief of 2026-12-22): MANA BURN'S PERCENT AT THE CAST, off the weapon's ACTIVE behaviours: the sum of
     * every {@code ScorchBoost}'s percent at its level, as {@code BehaviourHits.scorchStamp} sums a caster's. Two would add;
     * one ships.
     */
    public static double manaBurn(java.util.List<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> active) {
        double percent = 0;
        for (io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour a : active) {
            if (a.behaviour() instanceof io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.ScorchBoost boost) {
                percent += boost.percentFor(a.level());
            }
        }
        return percent;
    }

    /**
     * Y3: THE SCORCH STAMP ONE HIT OF A SUMMON CARRIES ({@code HitAccrual.withScorchStamp}): its cast's Mana Burn percent
     * on a hit that counts as a mob hit, as {@code BehaviourHits.scorchStamp} gives a Mage's hit (never on a player, B4);
     * 0 otherwise. The pool's boost ({@code BurnPool.added}) and the Ignite minimum's ({@code Ignite.price}) are read from
     * the stamp by the same functions a Mage's hit reaches; nothing here prices them.
     */
    public static double scorchStamp(AtCast enchants, io.github.butterflysmp.rpg.core.mob.MobHostility.Side target) {
        return io.github.butterflysmp.rpg.core.mob.MobHostility.countsAsAMobHit(target) ? enchants.manaBurn() : 0.0;
    }

    /**
     * ONE HIT OF A SUMMON, AS MARK PRICES IT: what is sent, and whether Mark added to it ({@link #marked}).
     */
    public record Hit(double sent, boolean marked) { }

    /**
     * MARK (the seat's brief of 2026-12-21, M2 to M4; Ben: <i>"Mark - Summons deal +10/20/30% damage to targets marked (with
     * the left click ability)"</i>). {@code amount} is what this hit would send today (the stored damage, a bolt's fraction
     * of it, or the ridden fireball's figure), Empower already inside it.
     *
     * <p><b>WHO IS MARKED (M2).</b> The mob this summon is ORDERED at when the hit lands ({@code directed}, read off
     * {@link SummonStore#directed} at that moment): no timer and no state of its own. Any other victim, a summon with no
     * order, and a summon cast with no Mark ({@code mark} 0, {@link AtCast#NONE} among them) send {@code amount}
     * UNCHANGED, the very same double.
     *
     * <p><b>HOW IT COMBINES WITH EMPOWER (M4): IT ADDS TO IT,</b> the precedent of two percent damage enchants on one hit
     * ({@link DamageEnchants}: "Percentages are genuinely additive, so summing is the correct composition"; the wielder's
     * hit is {@code base x multiplier(sum of percents)}, {@code HitDamage}). So a marked hit is
     * {@code scaled x (1 + (empower + mark) / 100)}. Empower is already folded into {@code amount}, so it is taken out
     * and put back with Mark beside it: {@code amount / multiplier(empower) x multiplier(empower + mark)}. With no
     * Empower the divisor is exactly 1.0.
     */
    public static Hit marked(double amount, AtCast enchants, java.util.Optional<java.util.UUID> directed,
                             java.util.UUID victim) {
        if (enchants.mark() <= 0.0 || directed.isEmpty() || !directed.get().equals(victim)) {
            return new Hit(amount, false);
        }
        return new Hit(amount / DamageEnchants.multiplier(enchants.empower())
                * DamageEnchants.multiplier(enchants.empower() + enchants.mark()), true);
    }

    /**
     * ARCANE BATTERY'S STEP (A4): every 20 ticks, a summon cast with it is healed for the mana his pool threw away in the
     * step just ended. SEAT PLACEHOLDER 2026-12-21.
     */
    public static final int BATTERY_STEP_TICKS = 20;

    /**
     * ARCANE BATTERY (the seat's brief of 2026-12-21, A2; Ben: <i>"Mana you gain while at max mana heals your summons for
     * 2/4/6 HP/Mana"</i>, and "grows with gear score"). {@code discarded} is the mana his pool's ceiling threw away
     * ({@code ResourcePool.discardedSince}: today the only mana gained at max is regeneration), {@code perMana} the
     * enchant's value at score 100, {@code castScore} the score the summon was cast at. The score is applied as a summon's
     * damage is: {@link GearScore#scaledDamage}{@code (perMana, castScore)}, which clamps the score. Nothing discarded, or
     * no enchant, heals 0.
     */
    public static double battery(double discarded, double perMana, int castScore) {
        if (!(discarded > 0.0) || !(perMana > 0.0)) return 0.0;
        return discarded * GearScore.scaledDamage(perMana, castScore);
    }

    static void requirePercent(String what, double percent) {
        if (!Double.isFinite(percent) || percent < 0.0) {
            throw new IllegalArgumentException(what + " must be a finite percent of 0 or more, was " + percent);
        }
    }
}
