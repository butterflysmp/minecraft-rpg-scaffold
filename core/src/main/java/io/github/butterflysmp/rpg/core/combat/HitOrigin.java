package io.github.butterflysmp.rpg.core.combat;

/**
 * WHAT A HIT DECLARES ABOUT ITSELF, as against what its source sorts as (the seat's groundwork brief, 2026-12-15, A3).
 *
 * <p>{@link #SORTED} is every hit today: the reduction asks {@code SoulBond.classify} who dealt it. {@link
 * #DECLARED_ENVIRONMENT} is a hit its caller names as environmental WHOEVER is credited with it: the dragon fight's
 * Storm (Ben, 2026-12-15: <i>"The 80% damage reduction should not work on the storm."</i>). Its dealer today is the
 * victim himself, which sorts WORLD_OR_SELF by coincidence; the declaration is what keeps it uncut if that changes.
 */
public enum HitOrigin {
    SORTED,
    DECLARED_ENVIRONMENT
}
