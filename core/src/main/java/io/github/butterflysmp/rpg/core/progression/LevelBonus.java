package io.github.butterflysmp.rpg.core.progression;

import io.github.butterflysmp.rpg.core.accessory.AccessoryContributions;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;

import java.util.Map;

/**
 * What a player's LEVEL grants, as a pure function of the effective level (seat ruling L3,
 * {@code PLAN-level-bonuses.md} section 0.5). Nothing is stored: the reconcile loop re-derives it from
 * lifetime XP every pass, so retuning a number here, or raising {@link PlayerLevel#ACTIVE_CAP}, costs no
 * migration.
 *
 * <h2>BEN'S WORDS, AND THE ONE CONVENTION UNDER ALL FOUR</h2>
 *
 * <p>Ben, 2026-09-29, verbatim in the plan. <b>Level 1 grants nothing</b>: every bonus is paid on a
 * LEVEL-UP, so a new player has the base stats and the first +5 HP arrives at level 2.
 *
 * <p><b>A LEVEL ADDS NO WEAPON DAMAGE, at any level.</b> Ben, 2026-12-12: <i>"I also want to remove the damage
 * bonus gained from player level."</i> Until that day a fifth bonus, +1 weapon damage per level-up (L50 +49), reached
 * weapon hits only; it is gone with every carrier that existed only for it (the seat's V1).
 *
 * <ul>
 *   <li><b>Max health:</b> a reward per level-up that grows in steps of +1, from +5 (levels 2-7) to +11 (levels
 *       42-50), so L1 0, L2 5, L50 400, and a level-50 player has 500 with his base 100 (Ben, 2026-12-20; the
 *       table is {@code MAX_HEALTH_BANDS}). Custom HP, the unit every gear file authors in.
 *       <br><i>The rule it replaced, kept as a record:</i> from 2026-09-29 to 2026-12-20 it was +5 per level-up and
 *       +10 for the 49 &rarr; 50 level-up, L49 240, L50 250 (Ben: "for a total of +250"), so 350 at level 50.</li>
 *   <li><b>Health regen:</b> +1 HP per 5 seconds at each of levels 10, 15, ..., 50 -- nine steps. The
 *       engine's unit is HP per SECOND, so a step is {@code 1 / 5.0}.</li>
 *   <li><b>Defense:</b> +1 point at each of levels 5, 10, ..., 50 -- ten steps.</li>
 *   <li><b>Crit chance:</b> +1 percentage point at each of levels 10, 20, ..., 50 -- five steps. The
 *       stat is a probability, so a point is {@code 1 / 100.0}.</li>
 * </ul>
 *
 * <h2>DIVIDE ONCE, NEVER ACCUMULATE</h2>
 *
 * <p>Regen and crit are {@code steps / 5.0} and {@code steps / 100.0}: one division of two exact
 * integers, which IEEE-754 rounds correctly. Adding {@code 0.01} five times gives
 * {@code 0.20000000000000004} (executed while surveying), so a loop that summed per level would drift in
 * the last digit.
 *
 * <p><b>Defined only for {@code 1..ACTIVE_CAP}.</b> What the bonuses do above 50 is Ben's call when the
 * cap is raised (Q-L15), so a level past the cap is REFUSED rather than extrapolated -- the same loud
 * refusal {@link PlayerLevel#totalForLevel} gives a bad level. Callers pass
 * {@link PlayerLevel#effectiveLevel}, which cannot exceed the cap.
 */
public record LevelBonus(int level, double maxHealth, double healthRegenPerSecond,
                         double defense, double critChance) {

    /**
     * The ONE source key every level modifier carries. One key per stat, so a level-up REPLACES the
     * amount ({@code Stat.putModifier}) rather than adding a second entry.
     */
    public static final String SOURCE = "level";

    /** The bonus at {@code level}. Throws outside {@code 1..PlayerLevel.ACTIVE_CAP}. */
    public static LevelBonus at(int level) {
        if (level < 1 || level > PlayerLevel.ACTIVE_CAP) {
            throw new IllegalArgumentException(
                    "no level bonus for level " + level + "; levels are 1.." + PlayerLevel.ACTIVE_CAP);
        }
        return new LevelBonus(level, maxHealth(level), regenSteps(level) / 5.0,
                level / 5, (level / 10) / 100.0);
    }

    /** From lifetime XP, through the view clamp. The reconcile loop's entry point. */
    public static LevelBonus forLifetimeXp(long lifetimeXp) {
        return at(PlayerLevel.effectiveLevel(lifetimeXp));
    }

    /**
     * One band of the max-health table: every level-up INTO a level up to and including {@code lastLevel} (and above
     * the band before it) pays {@code reward} Max Health. (A {@code record} is a small immutable value class: Java
     * writes its constructor, fields and getters.)
     */
    private record HealthBand(int lastLevel, int reward) {}

    /**
     * Ben, 2026-12-20: <i>"I want a max player (level 50) to have 500 Max Health without any other source. I want the
     * level rewards to slightly increase over time to fill this. Level 2 should still give +5 health and over the
     * levels the +health should increase till it reaches 500"</i>, and asked how it should grow, <i>"Steps of +1"</i>:
     * levels 2-7 +5, 8-14 +6, 15-21 +7, 22-28 +8, 29-34 +9, 35-41 +10, 42-50 +11. The 49 level-ups sum to 400, so a
     * level-50 player has his base 100 plus 400. Whole numbers throughout, so the sum is exact.
     *
     * <p>ONE TABLE, READ TOP TO BOTTOM: the first band whose {@code lastLevel} reaches a level-up pays it. The last
     * band ends at {@link PlayerLevel#ACTIVE_CAP}; {@link #at} refuses anything above it before this is read.
     */
    private static final java.util.List<HealthBand> MAX_HEALTH_BANDS = java.util.List.of(
            new HealthBand(7, 5),
            new HealthBand(14, 6),
            new HealthBand(21, 7),
            new HealthBand(28, 8),
            new HealthBand(34, 9),
            new HealthBand(41, 10),
            new HealthBand(50, 11));

    /** The sum of the table's reward for every level-up 2..level. Level 1 is 0: nothing is paid for being level 1. */
    private static double maxHealth(int level) {
        int total = 0;
        for (int levelUp = 2; levelUp <= level; levelUp++) {
            total += rewardForLevelUpInto(levelUp);
        }
        return total;
    }

    /** The table's reward for the level-up INTO {@code level}: the first band that reaches it. */
    private static int rewardForLevelUpInto(int level) {
        for (HealthBand band : MAX_HEALTH_BANDS) {
            if (level <= band.lastLevel()) return band.reward();
        }
        throw new IllegalStateException("no max-health band reaches level " + level);
    }

    /** Levels 10, 15, ..., 50: one step at 10, and one more every 5 levels after. */
    private static int regenSteps(int level) {
        return level < 10 ? 0 : (level - 10) / 5 + 1;
    }

    /**
     * This bonus as a desired-source map for ONE stat, ready to merge beside gear, accessories and
     * fragments before that stat's single reconcile call. Empty when the bonus is zero, so a level-1
     * player carries no {@code "level"} modifier at all rather than a zero one.
     *
     * <p>Through {@link AccessoryContributions#sourceValue}, the per-stat seam an accessory's amount
     * takes, so a future health-regen cap reaches the level too.
     */
    public Map<String, Double> sources(AccessoryStat stat) {
        double amount = switch (stat) {
            case MAX_HEALTH -> maxHealth;
            case HEALTH_REGEN -> healthRegenPerSecond;
            case DEFENSE -> defense;
            case CRIT_CHANCE -> critChance;
            case MAX_MANA, MANA_REGEN, CRIT_DAMAGE, CLASS_DAMAGE, MAX_SOULS, SOUL_HARVESTING -> 0.0;
        };
        if (amount == 0.0) return Map.of();
        return Map.of(SOURCE, AccessoryContributions.sourceValue(stat, amount));
    }
}
