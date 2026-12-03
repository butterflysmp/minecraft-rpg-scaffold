package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import org.junit.jupiter.api.Test;

import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A4: "a mob he hit", recorded from the store's changes. Only a player's damage on a non-player counts. */
class PlayerHitsTest {

    static final UUID HIM = new UUID(0, 1);
    static final UUID MOB = new UUID(0, 2);
    static final UUID OTHER = new UUID(0, 3);

    static HealthChange damage(UUID target, boolean targetIsPlayer, UUID dealer, boolean dealerIsPlayer, double amount) {
        return new HealthChange(target, targetIsPlayer, HealthChange.Kind.DAMAGE, amount, dealer, dealerIsPlayer, 10, 20,
                false);
    }

    @Test
    void hisDamageOnAMobIsRecordedAtTheTick() {
        AtomicLong now = new AtomicLong(100);
        PlayerHits hits = new PlayerHits(now::get);
        hits.onChange(damage(MOB, false, HIM, true, 5));
        assertEquals(OptionalLong.of(100), hits.hitAt(HIM, MOB));
        now.set(140);
        hits.onChange(damage(MOB, false, HIM, true, 5));
        assertEquals(OptionalLong.of(140), hits.hitAt(HIM, MOB), "the latest hit");
    }

    @Test
    void whatDoesNotCount() {
        PlayerHits hits = new PlayerHits(() -> 100);
        hits.onChange(damage(MOB, false, OTHER, false, 5));          // a mob's damage
        hits.onChange(damage(OTHER, true, HIM, true, 5));            // on a player
        hits.onChange(damage(MOB, false, HIM, true, 0));             // nothing landed
        hits.onChange(new HealthChange(MOB, false, HealthChange.Kind.HEAL, 5, HIM, true, 10, 20, false));
        assertEquals(OptionalLong.empty(), hits.hitAt(HIM, MOB));
        assertEquals(OptionalLong.empty(), hits.hitAt(HIM, OTHER));
        assertEquals(OptionalLong.empty(), hits.hitAt(OTHER, MOB));
        // POSITIVE CONTROL: the same recorder takes a counted hit.
        hits.onChange(damage(MOB, false, HIM, true, 5));
        assertEquals(OptionalLong.of(100), hits.hitAt(HIM, MOB));
    }

    @Test
    void entriesExpireAfterTheKeepAndOnForget() {
        AtomicLong now = new AtomicLong(100);
        PlayerHits hits = new PlayerHits(now::get);
        hits.onChange(damage(MOB, false, HIM, true, 5));
        now.set(100 + PlayerHits.KEEP_TICKS);
        assertEquals(OptionalLong.of(100), hits.hitAt(HIM, MOB), "kept at the edge");
        now.set(101 + PlayerHits.KEEP_TICKS);
        assertEquals(OptionalLong.empty(), hits.hitAt(HIM, MOB));
        now.set(100);
        hits.onChange(damage(MOB, false, HIM, true, 5));
        hits.forget(HIM);
        assertEquals(OptionalLong.empty(), hits.hitAt(HIM, MOB));
    }
}
