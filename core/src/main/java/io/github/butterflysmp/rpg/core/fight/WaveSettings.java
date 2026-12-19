package io.github.butterflysmp.rpg.core.fight;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * F10 PART 1: THE WAVE TABLE (the seat's brief W1, 2026-12-18, M1, and its amendment). Ben, 2026-11-19: "For mob
 * spawning I suggest a random wave roll system. We will design several different groups of mobs with a mixture of
 * endermen, knells, skreels, phages, and phalanx, and when the previous group is basically defeated, say 25% of them
 * left, the next group spawns in spread out throughout the arena."
 *
 * <p>Whose each number is: {@code nextGroupAtFractionLeft} 0.25 is BEN'S ("say 25% of them left"). {@code maxAlive}
 * 24, {@code minTicksBetweenGroups} 40, {@code spawnRadiusBlocks} 40.0 and the groups themselves are SEAT
 * PLACEHOLDERS of 2026-12-18. The fodder mob, {@code enderman}, is Ben's (2026-11-18, first message, answer 6: "the
 * enderman are now the main fodder enemy").
 *
 * <p><b>WHICH MEMBERS COUNT (SEAT RULING AND PLACEHOLDER, 2026-12-18).</b> A member counts toward its group's
 * "25% left" only if it is NOT the fodder mob. The reason: an Enderman is neutral until it is looked at or until a
 * Mage channels (Ben, 2026-11-19: "only agro the players inside either via normal vanilla agro or when the mage is
 * channeling"), so a group that waited on its Endermen might never be "basically defeated". A group with no counting
 * member is therefore REFUSED here. A group's fodder does not fill the wave cap either: it shares the one fodder cap
 * ({@link FodderSettings}, amendment A1).
 *
 * <p>Every refusal names the field it is about. A {@code record}'s compact constructor (the block under the header)
 * runs before the fields are set; {@code groups = List.copyOf(groups)} there replaces the caller's list with an
 * unchangeable copy.
 *
 * @param groups                  the groups the roll picks from, at least one, ids unique
 * @param nextGroupAtFractionLeft the next group is rolled when the current group's counting members alive are at or
 *                                below this fraction of its counting size; strictly between 0 and 1, at most
 *                                {@value DecimalFraction#MAX_DECIMAL_PLACES} decimal places; compared EXACTLY
 *                                ({@link #releasesNext})
 * @param maxAlive                the most fight-owned WAVE bodies alive at once: groups' counting members (their
 *                                leftovers included) and adopted children; never fodder. At least 1; no group may
 *                                have more counting members
 * @param minTicksBetweenGroups   a group is not released sooner than this many ticks after the previous release; 0
 *                                or more (amendment A2)
 * @param spawnRadiusBlocks       orders are spread uniformly over the disc of this radius about the arena's centre
 * @param fodderMobId             the fodder mob's id, {@code enderman}
 */
public record WaveSettings(
        List<WaveGroup> groups,
        double nextGroupAtFractionLeft,
        int maxAlive,
        long minTicksBetweenGroups,
        double spawnRadiusBlocks,
        String fodderMobId) {

    public WaveSettings {
        if (groups == null || groups.isEmpty()) {
            throw new IllegalArgumentException("groups must hold at least one wave group");
        }
        groups = List.copyOf(groups);
        Set<String> ids = new HashSet<>();
        for (WaveGroup g : groups) {
            if (!ids.add(g.id())) throw new IllegalArgumentException("groups: duplicate wave group id '" + g.id() + "'");
        }
        if (!(nextGroupAtFractionLeft > 0.0 && nextGroupAtFractionLeft < 1.0)) {
            throw new IllegalArgumentException("nextGroupAtFractionLeft must lie strictly between 0 and 1: "
                    + nextGroupAtFractionLeft);
        }
        if (DecimalFraction.decimalPlaces(nextGroupAtFractionLeft) > DecimalFraction.MAX_DECIMAL_PLACES) {
            throw new IllegalArgumentException("nextGroupAtFractionLeft must have at most "
                    + DecimalFraction.MAX_DECIMAL_PLACES + " decimal places: " + nextGroupAtFractionLeft);
        }
        if (maxAlive < 1) throw new IllegalArgumentException("maxAlive must be >= 1: " + maxAlive);
        if (minTicksBetweenGroups < 0) {
            throw new IllegalArgumentException("minTicksBetweenGroups must be >= 0: " + minTicksBetweenGroups);
        }
        if (!(spawnRadiusBlocks > 0.0) || Double.isInfinite(spawnRadiusBlocks)) {
            throw new IllegalArgumentException("spawnRadiusBlocks must be finite and > 0: " + spawnRadiusBlocks);
        }
        if (fodderMobId == null || fodderMobId.isBlank()) {
            throw new IllegalArgumentException("fodderMobId must not be blank");
        }
        for (WaveGroup g : groups) {
            int counting = countingSize(g, fodderMobId);
            if (counting == 0) {
                throw new IllegalArgumentException("wave group '" + g.id() + "' has no member that counts toward "
                        + "nextGroupAtFractionLeft: every member is the fodder mob '" + fodderMobId + "'");
            }
            if (counting > maxAlive) {
                throw new IllegalArgumentException("wave group '" + g.id() + "' holds " + counting
                        + " counting members, more than maxAlive " + maxAlive + ": it could never spawn");
            }
        }
    }

    /** Whether a member of this mob counts toward its group's fraction: every mob but the fodder. */
    public boolean counts(String mobId) {
        return counts(mobId, fodderMobId);
    }

    /** How many of a group's members count toward its fraction (and toward the wave cap). */
    public int countingSize(WaveGroup group) {
        return countingSize(group, fodderMobId);
    }

    /** The fraction, held exactly. */
    public DecimalFraction fractionLeft() {
        return DecimalFraction.ofDecimal(nextGroupAtFractionLeft);
    }

    /**
     * Whether a group with {@code countingAlive} of {@code countingSize} left releases the next: at or below the
     * fraction, exactly. A size of 0 (every counting member failed to spawn) always releases. THE ONE CODE PATH for
     * this comparison: {@link WaveDirector} asks it here (amendment A4), so the grid in {@code WaveSettingsTest} pins
     * the director's own comparison.
     */
    public boolean releasesNext(int countingAlive, int countingSize) {
        return fractionLeft().atOrBelow(countingAlive, countingSize);
    }

    private static boolean counts(String mobId, String fodderMobId) {
        return !mobId.equals(fodderMobId);
    }

    private static int countingSize(WaveGroup group, String fodderMobId) {
        int n = 0;
        for (WaveGroup.Member m : group.members()) if (counts(m.mobId(), fodderMobId)) n += m.count();
        return n;
    }
}
