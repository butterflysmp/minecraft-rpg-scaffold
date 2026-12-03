package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.core.combat.stat.HealthListener;

import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * "A MOB HE HIT" (the seat's A4, 2026-12-03, the Wither Rot strike): the smallest record that answers it, because nothing
 * did before. READ: the summon guard knows the OTHER direction only ({@code SummonFeeds}, a mob that damaged him; its
 * javadoc: "He hit it is no input at all"), and a mob's target is read live off the entity. So this is
 * {@code SummonFeeds}' mirror, fed from the same one place every damage passes: the store's health changes, with the dealer
 * the store was given.
 *
 * <p><b>What counts</b>: a DAMAGE for more than nothing, by a PLAYER dealer, on a NON-PLAYER target that is not himself.
 * Every route that credits him counts alike: a swing, an ability, a status tick he applied, and the strike's own hits
 * (CC'S CALL, OPEN FOR BEN; the alternative, his direct hits only, needs a cause the store's change does not carry).
 * Kept for {@link #KEEP_TICKS} at most; the strike compares the tick with its own {@code hit_memory_ticks}.
 */
public final class PlayerHits implements HealthListener {

    /** How long an entry is kept at all: well beyond the shipped memory of 200 (CC'S CALL, as SummonFeeds' 1200). */
    static final long KEEP_TICKS = 1200;

    private final LongSupplier now;
    private final Map<UUID, Map<UUID, Long>> byPlayer = new ConcurrentHashMap<>();

    public PlayerHits(LongSupplier now) {
        this.now = now;
    }

    @Override
    public void onChange(HealthChange change) {
        if (change.kind() != HealthChange.Kind.DAMAGE || change.targetIsPlayer() || !change.dealerIsPlayer()) return;
        if (!(change.amount() > 0) || change.dealer() == null || change.dealer().equals(change.target())) return;
        long tick = now.getAsLong();
        Map<UUID, Long> his = byPlayer.computeIfAbsent(change.dealer(), k -> new ConcurrentHashMap<>());
        his.values().removeIf(at -> tick - at > KEEP_TICKS);
        his.put(change.target(), tick);
    }

    /** The tick he last damaged this body, if he has within {@link #KEEP_TICKS}. */
    public OptionalLong hitAt(UUID player, UUID body) {
        Map<UUID, Long> his = byPlayer.get(player);
        Long at = his == null ? null : his.get(body);
        if (at == null || now.getAsLong() - at > KEEP_TICKS) return OptionalLong.empty();
        return OptionalLong.of(at);
    }

    /** His quit: nothing of his is kept. */
    public void forget(UUID player) {
        byPlayer.remove(player);
    }
}
