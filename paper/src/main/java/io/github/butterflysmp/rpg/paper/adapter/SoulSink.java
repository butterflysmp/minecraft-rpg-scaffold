package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.ResourcePool;

import java.util.UUID;

/**
 * WHERE A CAST'S SOULS GO (the seat's U4, 2026-11-29; Hunger). The engine's {@code CombatWorld.grantSouls} reaches the
 * souls service through this, so a granted soul is gained, capped and STORED exactly as a kill's is
 * ({@code SoulsService.grant}). The {@code AttackSink.Late} pattern: bound once at enable.
 */
public interface SoulSink {

    ResourcePool.Change grant(UUID player, int amount);

    /** Bound once at enable; until then, and in a unit test, a grant moves nothing. */
    final class Late implements SoulSink {
        private volatile SoulSink to;

        public void bind(SoulSink sink) {
            this.to = sink;
        }

        @Override
        public ResourcePool.Change grant(UUID player, int amount) {
            SoulSink s = to;
            return s != null ? s.grant(player, amount) : new ResourcePool.Change(0, 0);
        }
    }
}
