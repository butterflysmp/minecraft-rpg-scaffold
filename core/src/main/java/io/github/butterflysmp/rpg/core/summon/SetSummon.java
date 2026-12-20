package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.weapon.ArmorSetContributions;
import io.github.butterflysmp.rpg.core.weapon.GearScore;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * A SUMMON KEPT BY AN ARMOUR SET (the seat's brief for the Voidren armour set, V4 and V5, 2026-12-19; Ben, 2026-12-19:
 * "move the voidren heart summon weapon into the set bonus again"). Pure: the paper side ({@code ArmorSummonDriver}) reads
 * the four slots on the reconcile pass and acts on these. No set, summon or entity is named here: which set keeps which
 * summon is content (a {@code type: summon} set bonus entry).
 *
 * <h2>The store key</h2>
 *
 * A set-kept body is stored under {@code armorset:<tier id>} ({@link #key}), the source key {@link ArmorSetContributions}
 * already gives each set, never under a weapon id. So the weapon's own summon and the set's are two keys, and a cast never
 * replaces a set's body ({@code SummonStore.place} replaces only the same key). {@link #isSetKey} is what the cap asks
 * ({@link SummonCap#decide}): a set-kept body uses no summon slot (SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN).
 */
public final class SetSummon {

    private SetSummon() {}

    /** The set-kept key's prefix: {@link ArmorSetContributions#SOURCE_PREFIX}, the one prefix, never a second literal. */
    public static final String KEY_PREFIX = ArmorSetContributions.SOURCE_PREFIX;

    /** The store key of the body a set keeps: {@code armorset:<tier id>}. */
    public static String key(String setId) {
        return ArmorSetContributions.sourceKey(setId);
    }

    /** Is this store key a set's, not a weapon's? */
    public static boolean isSetKey(String key) {
        return key != null && key.startsWith(KEY_PREFIX);
    }

    // ------------------------------------------------------------------------------------------------ the score

    /**
     * ONE WORN PIECE'S SCORE, as the five seats read it ({@code GearScore.bestFive}: {@link GearScore#orAbsent}): its stamp
     * clamped to [{@link GearScore#MIN}, {@link GearScore#HARD_CAP}], or {@link GearScore#ABSENT} (100) when it carries none.
     */
    public static int pieceScore(OptionalInt stamp) {
        return GearScore.orAbsent(stamp);
    }

    /**
     * BEN (2026-12-19, "Average of the four pieces"): the worn pieces' scores in, their mean ROUNDED DOWN out. Each is
     * {@link #pieceScore}'s, so every input is in [100, 500] and the sum is non-negative: integer division is the floor.
     *
     * @param pieces each worn piece of the set's score, as {@link #pieceScore} gives it; at least one
     */
    public static int meanDown(List<Integer> pieces) {
        if (pieces == null || pieces.isEmpty()) throw new IllegalArgumentException("a set-kept summon's score needs a piece");
        long sum = 0;
        for (int p : pieces) sum += p;
        return (int) (sum / pieces.size());
    }

    // ------------------------------------------------------------------------------------------------ the pass

    /** What one reconcile pass does about one set's kept summon. */
    public enum Action {
        /** Nothing to do: none is owed and none lives, or the live one is right. */
        KEEP,
        /** The bonus is live, he is able, and no body is his for this set: one is made. */
        SPAWN,
        /** The bonus is live and a body lives at another score: a new one is made, the old removed with REPLACE. */
        REPLACE,
        /** The bonus is not live and a body lives: it is removed, cause UNEQUIP. */
        REMOVE
    }

    /**
     * THE PASS'S DECISION, every input named. A body's {@code score} is the one {@code Summon.cast} kept, which is CLAMPED
     * ({@link GearScore#clamp}), so the computed score is clamped before the two are compared: an unclamped compare would
     * replace the body on every pass for a score outside the clamp.
     *
     * <p>Not able (dead, or a spectator) with a body living: KEEP (CC'S CALL: his death removes every summon of his
     * already, and a spectator's is left as it is; the alternative removes it). Not able with none: KEEP, nothing made.
     *
     * @param live      a summon entry of this set is live (its {@code pieces} met)
     * @param able      he is alive and not a spectator
     * @param bodyScore the score of HIS live body under this set's key, or empty when none lives
     * @param computed  the score the body should have now ({@link #meanDown})
     */
    public static Action decide(boolean live, boolean able, OptionalInt bodyScore, int computed) {
        if (!live) return bodyScore.isPresent() ? Action.REMOVE : Action.KEEP;
        if (!able) return Action.KEEP;
        if (bodyScore.isEmpty()) return Action.SPAWN;
        return bodyScore.getAsInt() == GearScore.clamp(computed) ? Action.KEEP : Action.REPLACE;
    }

    // ------------------------------------------------------------------------------------------------ cannot be hurt

    /**
     * BEN (2026-12-19, "Cannot be hurt"): is every hit, status and push on this body refused? True exactly when the body is
     * a summon our store owns and its record says it cannot be hurt (its set bonus entry's {@code can_be_hurt: false}). A
     * weapon's summon is always {@code canBeHurt}, so this is false for it and for every body that is no summon of ours.
     */
    public static boolean refusesHurt(Optional<SummonStore.Summon> summon) {
        return summon.isPresent() && !summon.get().canBeHurt();
    }
}
