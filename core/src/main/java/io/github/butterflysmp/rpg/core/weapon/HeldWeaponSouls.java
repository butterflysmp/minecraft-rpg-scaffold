package io.github.butterflysmp.rpg.core.weapon;

import java.util.Map;
import java.util.Optional;

/**
 * S3 (the seat's brief, 2026-11-28): the SOUL HARVESTING the weapon in the MAIN HAND grants, as ONE source for the ONE
 * soul-harvesting reconcile ({@code PlayerHealthSystem}'s loop). {@code HeldWeaponCrit}'s shape, with one more rule:
 * <b>a broken weapon gives none</b> (the seat: "the Soul Knife in his MAIN HAND, not broken, gives 1").
 *
 * <p>Read off the weapon's DECLARED {@code soul_harvesting}, never its id: no special case on the Soul Knife. Not from
 * the off hand, not carried: the caller hands in the main hand's weapon alone, and the loop re-reads it every pass, so
 * a knife put away is absent from the next pass and its source is dropped. FLAT: no gear score reaches it.
 */
public final class HeldWeaponSouls {

    private HeldWeaponSouls() {}

    /** The one key. */
    public static final String SOURCE = "weapon:MAIN_HAND";

    /** The held weapon's source, or nothing: absent when no weapon is held, it is broken, or it declares none. */
    public static Map<String, Double> sources(Optional<WeaponDefinition> held, boolean broken) {
        if (broken) return Map.of();
        return held.filter(w -> w.soulHarvesting() > WeaponDefinition.NO_SOUL_HARVESTING)
                .map(w -> Map.of(SOURCE, w.soulHarvesting()))
                .orElse(Map.of());
    }
}
