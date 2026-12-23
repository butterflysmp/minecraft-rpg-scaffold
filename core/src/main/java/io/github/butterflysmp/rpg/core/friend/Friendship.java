package io.github.butterflysmp.rpg.core.friend;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * THE FRIENDSHIP PORT (Friends piece 2, 2026-12-21; the owner: "Friends can't hurt each other"). Are {@code a} and {@code b}
 * friends? True only after an accept, both ways; a waiting request is no friendship; a removal ends it on the next ask.
 *
 * <p><b>ASKED ONLY BY THINGS THAT HARM.</b> {@code MobHostility.harms} reads it in its PLAYER -> PLAYER cell, beside the
 * party answer, so a friend is spared every route a party member is spared. Nothing that HELPS reads it: heals, cleanses,
 * the summons' defence and the waypoints stay on {@code core.party.Allegiance}, which still means the party.
 *
 * <p><b>NO SUMMON IS RESOLVED TO ITS OWNER HERE, ON PURPOSE.</b> The one cell that reads this answer has a player on both
 * sides, so a summon's id never needs it; and the summon store's lookup takes a lock, which a question asked from region
 * threads must not (CLAUDE.md, THREADING). A summon's id is in no book, so it is nobody's friend.
 *
 * <p>It is a port so that core asks it without knowing where the book is kept; the paper side binds {@link #over} the
 * friend service's live book into {@link Late} at enable. ({@code @FunctionalInterface} means this interface has exactly
 * one method to answer, so a lambda can be one.)
 */
@FunctionalInterface
public interface Friendship {

    boolean friends(UUID a, UUID b);

    /** Nobody is anybody's friend: before enable, and every test fixture's default. */
    Friendship NOBODY = (a, b) -> false;

    /**
     * Over the LIVE book: {@code live} is read at each ask, so the newest book the service published is the one asked.
     * The book is immutable, so whoever holds it may read it on any thread with no lock.
     */
    static Friendship over(Supplier<FriendBook> live) {
        return (a, b) -> a != null && b != null && live.get().areFriends(a, b);
    }

    /** Bound once at enable; {@link #NOBODY} until then. Read from any thread. */
    final class Late implements Friendship {
        private volatile Friendship to = NOBODY;

        public void bind(Friendship f) {
            this.to = f;
        }

        @Override
        public boolean friends(UUID a, UUID b) {
            return to.friends(a, b);
        }
    }
}
