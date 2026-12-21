package io.github.butterflysmp.rpg.core.souls;

import java.util.List;
import java.util.Optional;
import java.util.function.DoubleSupplier;

/**
 * SOUL SIPHON (the seat's brief of 2026-12-20, F3). BEN, 2026-12-20: "Add Soul Siphon enchant from the old repo to Undead
 * weapons specifically", and to "Those two, Elemental column (Recommended)": the Revenant Repeater and the Soul Knife, the
 * old game's numbers. The old game (read by the seat, {@code CreaperCrusher/Butterfly-SMP} at {@code cfde8222}): "Chance to
 * harvest extra souls on kill", {@code SOUL_SIPHON = {1, 3, 5}; // souls on a 20% proc}, "20% flat proc chance for Soul
 * Siphon, regardless of tier (tier scales the soul amount)".
 *
 * <p>THE RULE: on a kill {@link SoulKillRule} judges {@link SoulKillRule.Verdict#COUNTS COUNTS}, when the weapon the souls
 * code reads for harvesting carries Soul Siphon ACTIVE at level L, ONE draw in [0, 1); below the chance the kill pays the
 * level's extra souls ON TOP of what it pays today, through the one pool gain ({@link SoulGain#apply(
 * io.github.butterflysmp.rpg.core.combat.ResourcePool, java.util.UUID, double, int)}), so the max still clamps it. One draw
 * a kill whatever the level. Both numbers are content ({@code enchants/soul_siphon.yml}); nothing here knows them.
 *
 * <p>The draw is INJECTED (a {@link DoubleSupplier}), so each boundary is pinned at an exact value with no random source.
 */
public final class SoulSiphon {

    private SoulSiphon() {}

    /**
     * What the held weapon's Soul Siphon is, read in the same pass as its harvesting: the ACTIVE level (0 for none, a
     * locked candidate or an inactive one), the whole extra souls at that level, and the chance in [0, 1].
     *
     * <p>A {@code record} is a class whose fields are fixed at construction (one line for a reader rusty at Java); the
     * block below is its constructor's checks.
     */
    public record Held(int level, int souls, double chance) {
        /** No Soul Siphon on the held weapon: no draw, nothing paid. */
        public static final Held NONE = new Held(0, 0, 0.0);

        public Held {
            if (level < 0) throw new IllegalArgumentException("a level is 0 or more, was " + level);
            if (souls < 0) throw new IllegalArgumentException("extra souls are 0 or more, was " + souls);
            if (!(chance >= 0.0 && chance <= 1.0)) {
                throw new IllegalArgumentException("a chance is in [0, 1], was " + chance);
            }
        }

        /**
         * The enchant at {@code level} from its authored {@code soulsByLevel} (one whole number per level) and its
         * {@code chance}; level 0 is {@link #NONE}. A level past the list is clamped to its last entry, as every curve is.
         */
        public static Held of(int level, List<Integer> soulsByLevel, double chance) {
            if (level <= 0 || soulsByLevel == null || soulsByLevel.isEmpty()) return NONE;
            Integer souls = soulsByLevel.get(Math.min(level, soulsByLevel.size()) - 1);
            return new Held(level, souls == null ? 0 : souls, chance);
        }

        public boolean active() {
            return level > 0;
        }
    }

    /** One roll: the level it was rolled at, the draw, the chance, whether it paid, and the extra souls (0 when not). */
    public record Roll(int level, double draw, double chance, boolean paid, int extra) {}

    /** The content's percent (20) as the chance the draw is compared against (0.2): {@code percent / 100}. */
    public static double chanceFromPercent(double percent) {
        return percent / 100.0;
    }

    /**
     * THE ROLL. Empty, with NO draw taken, when the kill does not count or the held weapon has no active Soul Siphon;
     * otherwise ONE draw, and it pays when the draw is BELOW the chance ({@code CandidateCascade.lands}' half-open rule).
     */
    public static Optional<Roll> roll(SoulKillRule.Verdict verdict, Held held, DoubleSupplier random) {
        if (verdict != SoulKillRule.Verdict.COUNTS || held == null || !held.active()) return Optional.empty();
        double draw = random.getAsDouble();
        boolean paid = draw < held.chance();
        return Optional.of(new Roll(held.level(), draw, held.chance(), paid, paid ? held.souls() : 0));
    }
}
