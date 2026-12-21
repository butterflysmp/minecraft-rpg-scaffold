package io.github.butterflysmp.rpg.core.friend;

import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE FRIENDSHIP PORT (Friends piece 2, 2026-12-21; the owner: "Friends can't hurt each other"). It answers one question, "are
 * these two friends?", from the live book alone: mutual, only after an accept, and over at once when either removes the
 * other.
 */
class FriendshipTest {

    private static final UUID ALEX = new UUID(0, 1), ANN = new UUID(0, 2), CY = new UUID(0, 3);

    /** Alex asks Ann; Ann accepts. */
    static FriendBook alexAndAnn() {
        FriendBook asked = FriendBook.EMPTY.add(ALEX, ANN).after();
        return asked.accept(ANN, ALEX).after();
    }

    @Test
    void nobodyIsAnybodysFriendByDefault() {
        assertFalse(Friendship.NOBODY.friends(ALEX, ANN));
        assertFalse(new Friendship.Late().friends(ALEX, ANN), "unbound: nobody");
    }

    @Test
    void friendsBothWaysAfterAnAccept_andAStrangerIsNot() {
        Friendship f = Friendship.over(FriendshipTest::alexAndAnn);
        assertTrue(f.friends(ALEX, ANN));
        assertTrue(f.friends(ANN, ALEX), "mutual");
        assertFalse(f.friends(ALEX, CY), "a stranger");
    }

    @Test
    void aWaitingRequestIsNoFriendship() {
        FriendBook asked = FriendBook.EMPTY.add(ALEX, ANN).after();
        Friendship f = Friendship.over(() -> asked);
        assertFalse(f.friends(ALEX, ANN), "the asker");
        assertFalse(f.friends(ANN, ALEX), "the asked");
    }

    /** The port reads the book at each ask, so a removal published by the service ends it on the next question. */
    @Test
    void removingAFriendEndsItAtOnce() {
        AtomicReference<FriendBook> live = new AtomicReference<>(alexAndAnn());
        Friendship f = Friendship.over(live::get);
        assertTrue(f.friends(ALEX, ANN), "CONTROL: friends before");
        live.set(live.get().remove(ANN, ALEX).after());
        assertFalse(f.friends(ALEX, ANN), "removed by Ann: over for Alex too");
        assertFalse(f.friends(ANN, ALEX));
    }

    @Test
    void nobodyIsHisOwnFriend_andANullIsNobody() {
        Friendship f = Friendship.over(FriendshipTest::alexAndAnn);
        assertFalse(f.friends(ALEX, ALEX));
        assertFalse(f.friends(null, ANN));
        assertFalse(f.friends(ALEX, null));
    }

    /**
     * A summon's id is in no book, so it is nobody's friend. The port does not resolve a summon to its owner: the one cell
     * of the table that reads the answer is PLAYER -> PLAYER, which no summon is in (MobHostility).
     */
    @Test
    void anIdTheBookNeverNamedIsNobodysFriend() {
        Friendship f = Friendship.over(FriendshipTest::alexAndAnn);
        UUID annsWolf = new UUID(0, 9);
        assertFalse(f.friends(ALEX, annsWolf));
        assertFalse(f.friends(annsWolf, ALEX));
    }

    @Test
    void theLatePortAnswersWhatItWasBoundTo() {
        Friendship.Late late = new Friendship.Late();
        late.bind(Friendship.over(FriendshipTest::alexAndAnn));
        assertTrue(late.friends(ALEX, ANN));
        assertFalse(late.friends(ALEX, CY));
    }
}
