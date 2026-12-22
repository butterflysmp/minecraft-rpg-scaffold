package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.souls.SoulKillRule;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.DoubleSupplier;

/**
 * MANA SIPHON (the seat's brief of 2026-12-22, M2, M3 and M5). BEN, 2026-12-22: "New Common Mage Weapon enchant - Mana
 * Siphon kills have a 20% chance to grant 1/3/5 mana". The shape of Soul Siphon ({@code core.souls.SoulSiphon}): a flat
 * chance on a kill, the amount by level.
 *
 * <p>THE RULE: on a kill {@link SoulKillRule} judges {@link SoulKillRule.Verdict#COUNTS COUNTS} (the ONE notion of a kill
 * that counts: not a player, not a summon, not a summon's blow; reused, never restated), when the weapon in his main hand
 * at the kill carries Mana Siphon ACTIVE at level L, ONE draw in [0, 1); BELOW the chance (Soul Siphon's half-open rule)
 * he gains the level's mana through the pool's one gain ({@link ResourcePool#gain}), which caps it at his maximum. One
 * draw a kill whatever the level. A draw that fails writes nothing. Both numbers are content
 * ({@code enchants/mana_siphon.yml}); nothing here knows them.
 *
 * <p>The draw is INJECTED (a {@link DoubleSupplier}), so each boundary is pinned at an exact value with no random source.
 */
public final class ManaSiphon {

    private ManaSiphon() {}

    /**
     * What the main hand's Mana Siphon is: the ACTIVE level (0 for none, a locked candidate or an inactive one), the whole
     * mana at that level, and the chance in [0, 1]. A {@code record} is a class whose fields are fixed at construction; the
     * block below is its constructor's checks.
     */
    public record Held(int level, int mana, double chance) {
        /** No Mana Siphon in the hand: no draw, nothing paid. */
        public static final Held NONE = new Held(0, 0, 0.0);

        public Held {
            if (level < 0) throw new IllegalArgumentException("a level is 0 or more, was " + level);
            if (mana < 0) throw new IllegalArgumentException("mana is 0 or more, was " + mana);
            if (!(chance >= 0.0 && chance <= 1.0)) {
                throw new IllegalArgumentException("a chance is in [0, 1], was " + chance);
            }
        }

        /** The enchant at {@code level} from its authored {@code manaByLevel}; level 0 is {@link #NONE}. Clamped as every curve is. */
        public static Held of(int level, List<Integer> manaByLevel, double chance) {
            if (level <= 0 || manaByLevel == null || manaByLevel.isEmpty()) return NONE;
            Integer mana = manaByLevel.get(Math.min(level, manaByLevel.size()) - 1);
            return new Held(level, mana == null ? 0 : mana, chance);
        }

        public boolean active() {
            return level > 0;
        }
    }

    /** One roll: the level it was rolled at, the draw, the chance, whether it paid, and the mana (0 when not). */
    public record Roll(int level, double draw, double chance, boolean paid, int mana) {}

    /**
     * A PAID roll and what the pool did with it. {@link #filled} is what reached his bar; {@link #overflow} is what his
     * maximum threw away (reported only: the seat's M6, Arcane Battery's share of it, is not built).
     */
    public record Paid(Roll roll, ResourcePool.Change change) {
        public double filled() {
            return change.after() - change.before();
        }

        public double overflow() {
            return Math.max(0.0, roll.mana() - filled());
        }
    }

    /** The content's percent (20) as the chance the draw is compared against (0.2). */
    public static double chanceFromPercent(double percent) {
        return percent / 100.0;
    }

    /**
     * THE ROLL. Empty, with NO draw taken, when the kill does not count or the hand has no active Mana Siphon; otherwise
     * ONE draw, and it pays when the draw is BELOW the chance.
     */
    public static Optional<Roll> roll(SoulKillRule.Verdict verdict, Held held, DoubleSupplier random) {
        if (verdict != SoulKillRule.Verdict.COUNTS || held == null || !held.active()) return Optional.empty();
        double draw = random.getAsDouble();
        boolean paid = draw < held.chance();
        return Optional.of(new Roll(held.level(), draw, held.chance(), paid, paid ? held.mana() : 0));
    }

    /**
     * THE KILL: the roll, and on a pay his mana through {@link ResourcePool#gain} (atomic, capped at his maximum). Empty
     * when nothing was paid: no roll, or a roll that failed. Nothing is written then.
     */
    public static Optional<Paid> onKill(SoulKillRule.Verdict verdict, Held held, DoubleSupplier random, ResourcePool pool,
                                        UUID killer) {
        Optional<Roll> roll = roll(verdict, held, random);
        if (roll.isEmpty() || !roll.get().paid()) return Optional.empty();
        ResourcePool.Change change = pool.gain(killer, ResourceCost.DEFAULT_RESOURCE, roll.get().mana());
        return Optional.of(new Paid(roll.get(), change));
    }

    /** The one server log line a paid roll writes, in the souls' {@code SOULS siphon} style. */
    public static String line(String player, String victim, Paid paid, double max, long tick) {
        Roll r = paid.roll();
        return "MANA siphon player=" + player + " victim=" + victim + " level=" + r.level()
                + " roll=" + String.format(Locale.ROOT, "%.3f", r.draw())
                + " chance=" + String.format(Locale.ROOT, "%.3f", r.chance())
                + " mana=" + r.mana()
                + " before=" + String.format(Locale.ROOT, "%.2f", paid.change().before())
                + " after=" + String.format(Locale.ROOT, "%.2f", paid.change().after())
                + " filled=" + String.format(Locale.ROOT, "%.2f", paid.filled())
                + " overflow=" + String.format(Locale.ROOT, "%.2f", paid.overflow())
                + " max=" + String.format(Locale.ROOT, "%.0f", max) + " tick=" + tick;
    }
}
