package io.github.butterflysmp.rpg.core.fight;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * WHOM A FIGHT DRAGON'S BREATH CLOUD TOUCHES (update 7, 2026-12-21; Ben chose "Players only"): players, and nothing
 * else. The cloud is vanilla's Instant Damage, and Instant Damage HEALS an undead mob: the Mage is a wither skeleton, so
 * every application that reached him gave him back a tenth of his bar. So the cloud touches no Mage, no wave body, no
 * Enderman, no summon and no other mob.
 *
 * <p>The paper side asks this at the cloud's apply event for its own dragon's cloud only, and removes what this names
 * from the event's list before vanilla applies the effect. A cloud that is not a fight dragon's never reaches here.
 */
public final class BreathTargets {

    private BreathTargets() {}

    /**
     * The entries the breath must NOT touch: every one that is not a player, in the list's order. A new list; the
     * argument is not changed.
     *
     * @param affected whom vanilla would apply the cloud to
     * @param isPlayer whether an entry is a player
     */
    public static <T> List<T> dropped(List<T> affected, Predicate<T> isPlayer) {
        List<T> out = new ArrayList<>();
        for (T e : affected) if (!isPlayer.test(e)) out.add(e);
        return out;
    }
}
