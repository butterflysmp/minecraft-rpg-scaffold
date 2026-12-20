package io.github.butterflysmp.rpg.core.mob;

/**
 * Deciding what a mob's custom stats seed FROM: its content definition when it carries a mob tag, or
 * its vanilla attributes when it does not.
 *
 * This is the separation guarantee in one pure function, deliberately Bukkit-free so it can be
 * reddening-tested in the 2-second loop instead of by spawning things on a server. The property that
 * matters is symmetric, and both halves have to be tested:
 *
 *  - a TAGGED mob takes its definition's numbers (the Knell has 360 HP);
 *  - an UNTAGGED mob takes the vanilla numbers, unchanged, on exactly the path it took before this
 *    feature existed (an ordinary wither skeleton is still an ordinary wither skeleton).
 *
 * The second half is the one worth guarding hardest. A bug that scales every mob of a type would look
 * like the feature working -- the Knell would be right -- while quietly changing every wither skeleton
 * on the server.
 */
public final class MobSeeding {

    private MobSeeding() {}

    /**
     * The max HP to seed a mob at.
     *
     * @param mobs      the loaded custom-mob registry
     * @param mobId     the mob's {@code mob_id} PDC tag, or {@code null} when it carries none
     * @param vanillaMax the value the vanilla path would have used (its MAX_HEALTH attribute)
     * @return the definition's {@code max_health} when {@code mobId} is tagged AND known, else
     *         {@code vanillaMax}
     *
     * A tag naming a mob the registry does not know FALLS BACK to vanilla rather than throwing or
     * yielding 0. That case is real -- a content file renamed or deleted while a tagged mob is still
     * alive in a loaded chunk -- and the fail-soft answer is the safe one: an unkillable mob (0 max,
     * never draining) or a crashed seed on an entity add event are both worse than a mob that quietly
     * reverts to its vanilla numbers.
     */
    public static double maxHealth(MobRegistry mobs, String mobId, double vanillaMax) {
        if (mobId == null) return vanillaMax;
        return mobs.find(mobId)
                .map(MobDefinition::maxHealth)
                .orElse(vanillaMax);
    }

    /**
     * The same, for a mob that may be STAGED (PLAN-dragon-mobs.md step R1): a staged mob's base health is its
     * stage's, read from the stage on the live mob; an unstaged mob ignores the stage. A stage outside the mob's
     * range is refused here (paper validates the stored tag before asking, and treats a bad one as stage 1).
     */
    public static double maxHealth(MobRegistry mobs, String mobId, int stage, double vanillaMax) {
        if (mobId == null) return vanillaMax;
        MobDefinition def = mobs.find(mobId).orElse(null);
        if (def == null) return vanillaMax;
        if (def.stages() == null) return def.maxHealth();
        return def.stages().at(stage).maxHealth();
    }

    /**
     * Whether a mob counts as CUSTOM for {@link MobScaling} -- no vanilla 5x (M4).
     *
     * <p>The same predicate {@link #maxHealth} branches on, and it must stay the same one: a dangling
     * tag falls back to VANILLA numbers there, so it must count as vanilla here too. Otherwise a mob
     * whose content file was deleted would seed at 20 x 1 instead of 20 x 5 -- a fifth of the health of
     * its untagged twin, with nothing to show why.
     */
    public static boolean isCustom(MobRegistry mobs, String mobId) {
        return mobId != null && mobs.find(mobId).isPresent();
    }

    /**
     * Whether a mob is given a mob gear score (Ben's bug report, 2026-12-20: <i>"Blaze Lantern summoned in the nether has
     * the 200 gs in it's name"</i>). A HOSTILE mob is (M7); a passive one never is; and a SUMMON's body never is, whatever
     * kind of entity it is. A summon's health and hit are its owner's weapon's, fixed at the cast, so a score rolled from
     * where it stands names nothing about it, and printed as {@code [200]} before its name it says something false.
     *
     * @param hostile whether the body is a hostile kind ({@code MobClassifier.isHostile})
     * @param summon  whether the summon store owns the body
     */
    public static boolean scored(boolean hostile, boolean summon) {
        return hostile && !summon;
    }
}
