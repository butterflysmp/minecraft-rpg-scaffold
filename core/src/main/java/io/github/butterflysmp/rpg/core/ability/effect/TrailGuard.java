package io.github.butterflysmp.rpg.core.ability.effect;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * ONE TRAIL'S ONCE-PER-INTERVAL RULE (Update 6, 2026-12-20; the seat's A3 (2): "a mob takes the trail's damage AT MOST
 * ONCE per second, however many pieces of trail it stands in"). One guard per cast, shared by every burning mark of it.
 *
 * <p>WHY IT IS NEEDED, READ: a mark's search is {@code CombatWorld.combatantsNear}, which on the server is
 * {@code World#getNearbyEntities(centre, r, r, r)}, a BOX of half-extent r that a body's own box need only touch. Burning
 * marks lie {@code width} apart with half-extent {@code width / 2}, so neighbouring boxes share a face, and on a
 * diagonal path they overlap: a body standing between two marks is inside both. Without this guard it would be struck by
 * each.
 *
 * <p>Thread-safe: the marks run on the regions that own them, which under Folia may be different threads.
 */
public final class TrailGuard {

    private final int intervalTicks;
    private final Map<UUID, Long> lastStruck = new HashMap<>();

    public TrailGuard(int intervalTicks) {
        if (intervalTicks <= 0) throw new IllegalArgumentException("interval must be > 0, got " + intervalTicks);
        this.intervalTicks = intervalTicks;
    }

    /** May this body be struck at {@code tick}? True claims the strike: no other mark may strike it for an interval. */
    public synchronized boolean claim(UUID body, long tick) {
        Long last = lastStruck.get(body);
        if (last != null && tick - last < intervalTicks) return false;
        lastStruck.put(body, tick);
        return true;
    }
}
