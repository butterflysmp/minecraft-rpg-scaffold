package io.github.butterflysmp.rpg.core.party;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * ALLEGIANCE: ONE QUESTION, ASKED EVERYWHERE (the seat's A1, 2026-12-02). Are {@code a} and {@code b} on one side? True
 * when they are the same player or in the same party. <b>A SUMMON IS ITS OWNER for this question</b> (Ben: "summons
 * belong to the party just the same as their caster"). A player in no party is allied with himself and his own summons,
 * and with no one else. A mob is allied with nothing but itself.
 *
 * <p>It is a port so that core asks it without knowing who owns a summon or what a party is held in; the paper side
 * binds {@link #of}, over the one {@link PartyBook} and the summon store, into {@link Late} at enable.
 */
@FunctionalInterface
public interface Allegiance {

    boolean allied(UUID a, UUID b);

    /** Before any party exists: allied with oneself only. Every test fixture's default. */
    Allegiance SELF_ONLY = (a, b) -> a != null && a.equals(b);

    /**
     * THE RULE (A1): each id resolved to its owner if it is a summon, then the same id or the same party.
     *
     * @param ownerOf a summon body's owner, or empty for anything that is not a summon
     */
    static Allegiance of(PartyBook book, Function<UUID, Optional<UUID>> ownerOf) {
        return (a, b) -> {
            if (a == null || b == null) return false;
            UUID x = ownerOf.apply(a).orElse(a);
            UUID y = ownerOf.apply(b).orElse(b);
            return x.equals(y) || book.sameParty(x, y);
        };
    }

    /** Bound once at enable; {@link #SELF_ONLY} until then. Read from any thread. */
    final class Late implements Allegiance {
        private volatile Allegiance to = SELF_ONLY;

        public void bind(Allegiance a) {
            this.to = a;
        }

        @Override
        public boolean allied(UUID a, UUID b) {
            return to.allied(a, b);
        }
    }
}
