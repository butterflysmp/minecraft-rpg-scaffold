package io.github.butterflysmp.rpg.core.party;

import io.github.butterflysmp.rpg.core.party.PartyBook.Change;
import io.github.butterflysmp.rpg.core.party.PartyBook.Outcome;
import io.github.butterflysmp.rpg.core.party.PartyBook.Party;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE PARTY BOOK (the seat's P-1 to P-6, 2026-12-02; Ben: "Max Party size will be 6", "9. Yes,"). Pure: the clock is a
 * tick counter this test moves, and the random is a queue of indices this test fills, so every promotion is staged.
 */
class PartyBookTest {

    private long now;
    private final Deque<Integer> picks = new ArrayDeque<>();
    private final List<Change> changes = new ArrayList<>();
    private PartyBook book;

    private static final UUID A = new UUID(0, 1), B = new UUID(0, 2), C = new UUID(0, 3), D = new UUID(0, 4),
            E = new UUID(0, 5), F = new UUID(0, 6), G = new UUID(0, 7);

    @BeforeEach
    void setUp() {
        now = 1000;
        book = new PartyBook(() -> now, bound -> {
            int i = picks.isEmpty() ? 0 : picks.pop();
            if (i < 0 || i >= bound) throw new AssertionError("staged pick " + i + " outside 0.." + (bound - 1));
            return i;
        }, changes::add);
    }

    private Party partyOf(UUID p) {
        return book.partyOf(p).orElseThrow();
    }

    /** A leader and members in join order, every invite accepted. */
    private void party(UUID leader, UUID... members) {
        assertEquals(Outcome.CREATED, book.create(leader).outcome());
        for (UUID m : members) {
            assertEquals(Outcome.INVITED, book.invite(leader, m).outcome());
            assertEquals(Outcome.JOINED, book.join(m, leader).outcome());
        }
    }

    // ---- P-1, P-2

    @Test
    void createMakesAPartyOfOneWithHimAsLeader() {
        assertEquals(Outcome.CREATED, book.create(A).outcome());
        assertEquals(new Party(partyOf(A).id(), A, List.of(A)), partyOf(A));
        assertEquals(Outcome.ALREADY_IN_PARTY, book.create(A).outcome());
    }

    @Test
    void membersAreInJoinOrder() {
        party(A, C, B);
        assertEquals(List.of(A, C, B), partyOf(B).members());
        assertEquals(partyOf(A), partyOf(C));
    }

    // ---- P-3

    @Test
    void inviteRefusals() {
        party(A, B);
        assertEquals(Outcome.NOT_LEADER_INVITE, book.invite(B, C).outcome(), "a member is not the leader");
        assertEquals(Outcome.INVITE_SELF, book.invite(A, A).outcome());
        assertEquals(Outcome.TARGET_IN_PARTY, book.invite(A, B).outcome());
        book.create(C);
        assertEquals(Outcome.TARGET_IN_PARTY, book.invite(A, C).outcome());
    }

    // ---- an invite with no party makes one (Ben, 2026-12-19: "inviting a player via the /p invite command while not in
    //      a party automatically creates a party")

    @Test
    void aPartylessInviteMakesHimAPartyHeLeadsAndTheInviteIsLive() {
        party(C);
        book.invite(C, A);   // an invite A holds, from C: making his own party spends it, as create does
        changes.clear();
        var r = book.invite(A, B);
        assertEquals(Outcome.CREATED_AND_INVITED, r.outcome());
        Party made = partyOf(A);
        assertEquals(new Party(made.id(), A, List.of(A)), made, "a party of one, he leads it");
        assertEquals(Optional.of(made), r.party());
        assertTrue(book.hasInvite(B, A), "the invite is live");
        assertFalse(book.hasInvite(A, C), "his own pending invites are dropped, as at create");
        assertEquals(1, changes.size(), "ONE change");
        Change c = changes.get(0);
        assertEquals(new Change(PartyBook.Kind.CREATED, made.id(), A, Optional.empty(), Optional.of(made), Set.of(A)), c,
                "the fields create publishes");
        assertTrue(book.partyOf(B).isEmpty(), "the target is only invited");
    }

    @Test
    void theMadePartyPublishesWhatCreatePublishes() {
        // Two books, one by create-then-invite, one by the invite alone: the same change, field for field.
        List<Change> byCreate = new ArrayList<>();
        PartyBook other = new PartyBook(() -> now, n -> 0, byCreate::add);
        other.create(A);
        book.invite(A, B);
        assertEquals(byCreate, changes);
    }

    @Test
    void theTargetCanJoinTheMadeParty() {
        assertEquals(Outcome.CREATED_AND_INVITED, book.invite(A, B).outcome());
        assertEquals(Outcome.JOINED, book.join(B, A).outcome());
        assertEquals(new Party(partyOf(A).id(), A, List.of(A, B)), partyOf(B));
    }

    @Test
    void aPartylessInviteOfHimselfMakesNothing() {
        assertEquals(Outcome.INVITE_SELF, book.invite(A, A).outcome());
        assertTrue(book.partyOf(A).isEmpty());
        assertEquals(0, book.parties().size());
        assertEquals(List.of(), changes);
    }

    @Test
    void aPartylessInviteOfSomeoneInAPartyMakesNothing() {
        party(B);
        changes.clear();
        assertEquals(Outcome.TARGET_IN_PARTY, book.invite(A, B).outcome());
        assertTrue(book.partyOf(A).isEmpty());
        assertEquals(1, book.parties().size(), "only B's");
        assertEquals(List.of(), changes);
        assertFalse(book.hasInvite(B, A));
    }

    @Test
    void aMemberWhoIsNotTheLeaderIsRefusedAndNothingIsMade() {
        party(A, B);
        changes.clear();
        assertEquals(Outcome.NOT_LEADER_INVITE, book.invite(B, C).outcome());
        assertEquals(1, book.parties().size());
        assertEquals(A, partyOf(B).leader(), "still A's member");
        assertFalse(book.hasInvite(C, B));
        assertEquals(List.of(), changes);
    }

    @Test
    void aLeadersInviteIsAsBefore() {
        party(A);
        changes.clear();
        var r = book.invite(A, B);
        assertEquals(Outcome.INVITED, r.outcome());
        assertEquals(1, book.parties().size());
        assertTrue(book.hasInvite(B, A));
        assertEquals(List.of(), changes, "an invite alone changes no party");
    }

    @Test
    void anInviteLastsTwelveHundredTicks() {
        party(A);
        book.invite(A, B);
        now += PartyBook.INVITE_TICKS - 1;
        assertTrue(book.hasInvite(B, A), "1199 ticks on: live");
        now += 1;
        assertFalse(book.hasInvite(B, A), "1200 ticks on: gone");
        assertEquals(Outcome.NO_INVITE, book.join(B, A).outcome());
        assertEquals(1200, PartyBook.INVITE_TICKS);
    }

    @Test
    void joinNeedsALiveInviteFromThatLeaderAndNoPartyOfHisOwn() {
        party(A);
        party(C);
        assertEquals(Outcome.NO_INVITE, book.join(B, A).outcome());
        book.invite(A, B);
        assertEquals(Outcome.NO_INVITE, book.join(B, C).outcome(), "an invite from A is not one from C");
        book.create(B);
        assertEquals(Outcome.ALREADY_IN_PARTY, book.join(B, A).outcome());
    }

    @Test
    void sixIsTheCapAtTheInviteAndAtTheJoin() {
        party(A, B, C, D, E);
        assertEquals(5, partyOf(A).members().size());
        assertEquals(Outcome.INVITED, book.invite(A, F).outcome());
        assertEquals(Outcome.INVITED, book.invite(A, G).outcome(), "five: a sixth may still be invited");
        assertEquals(Outcome.JOINED, book.join(F, A).outcome());
        assertEquals(6, partyOf(A).members().size());
        assertEquals(Outcome.PARTY_FULL, book.join(G, A).outcome(), "full AT THE JOIN, though invited at five");
        assertEquals(Outcome.PARTY_FULL, book.invite(A, new UUID(0, 99)).outcome());
        assertEquals(6, PartyBook.MAX_SIZE);
    }

    @Test
    void joiningConsumesEveryInviteHeHeld() {
        party(A);
        party(C);
        book.invite(A, B);
        book.invite(C, B);
        book.join(B, A);
        book.leave(B);
        assertFalse(book.hasInvite(B, C), "once he is in a party, his other invites are spent");
    }

    // ---- P-4

    @Test
    void aMemberLeaves() {
        party(A, B, C);
        var r = book.leave(B);
        assertEquals(Outcome.LEFT, r.outcome());
        assertEquals(List.of(A, C), partyOf(A).members());
        assertTrue(book.partyOf(B).isEmpty());
        assertEquals(Outcome.NOT_IN_PARTY, book.leave(B).outcome());
    }

    @Test
    void theLeaderLeavesAndARandomONLINEMemberIsPromoted() {
        party(A, B, C, D);
        book.quit(B);   // B is offline: never picked while one is online
        picks.push(1);  // the online candidates are [C, D] in join order: index 1 is D
        var r = book.leave(A);
        assertEquals(Outcome.LEFT, r.outcome());
        assertEquals(Optional.of(D), r.promoted());
        assertEquals(D, partyOf(C).leader());
        assertEquals(List.of(B, C, D), partyOf(C).members(), "join order kept; the leader is a field");
    }

    @Test
    void noMemberOnlineARandomMemberIsPromoted() {
        party(A, B, C);
        book.quit(B);
        book.quit(C);
        picks.push(1);   // all candidates [B, C]: index 1 is C
        assertEquals(Optional.of(C), book.leave(A).promoted());
    }

    @Test
    void theLastMemberLeavingEndsTheParty() {
        party(A);
        assertEquals(Outcome.LEFT_DISBANDED, book.leave(A).outcome());
        assertTrue(book.partyOf(A).isEmpty());
        assertEquals(0, book.parties().size());
    }

    @Test
    void kick() {
        party(A, B, C);
        assertEquals(Outcome.NOT_LEADER_KICK, book.kick(B, C).outcome());
        assertEquals(Outcome.NO_SUCH_MEMBER, book.kick(A, D).outcome());
        assertEquals(Outcome.KICK_SELF, book.kick(A, A).outcome());
        assertEquals(Outcome.KICKED, book.kick(A, C).outcome());
        assertEquals(List.of(A, B), partyOf(A).members());
        assertTrue(book.partyOf(C).isEmpty());
        assertEquals(Outcome.NOT_LEADER_KICK, book.kick(D, A).outcome(), "no party: not the leader");
    }

    @Test
    void disband() {
        party(A, B);
        assertEquals(Outcome.NOT_LEADER_DISBAND, book.disband(B).outcome());
        assertEquals(Outcome.DISBANDED, book.disband(A).outcome());
        assertTrue(book.partyOf(A).isEmpty());
        assertTrue(book.partyOf(B).isEmpty());
        assertEquals(Outcome.NOT_LEADER_DISBAND, book.disband(A).outcome());
    }

    // ---- P-5

    @Test
    void aMemberWhoQuitsIsRemovedSixThousandTicksLaterUnlessBack() {
        party(A, B, C);
        book.quit(B);
        now += PartyBook.OFFLINE_TICKS - 1;
        book.tick();
        assertEquals(List.of(A, B, C), partyOf(A).members(), "5999 ticks: still a member");
        now += 1;
        book.tick();
        assertEquals(List.of(A, C), partyOf(A).members(), "6000 ticks: removed");
        assertEquals(6000, PartyBook.OFFLINE_TICKS);
    }

    @Test
    void comingBackCancelsTheRemoval() {
        party(A, B);
        book.quit(B);
        now += 3000;
        book.rejoin(B);
        now += 3000;
        book.tick();
        assertEquals(List.of(A, B), partyOf(A).members());
        assertTrue(book.online(B));
    }

    @Test
    void anOfflineLeaderRemovedIsSucceededAsAtALeave() {
        party(A, B, C);
        book.quit(A);
        picks.push(1);   // online [B, C]: C
        now += PartyBook.OFFLINE_TICKS;
        book.tick();
        assertEquals(C, partyOf(B).leader());
        Change removed = changes.get(changes.size() - 1);
        assertEquals(PartyBook.Kind.REMOVED_OFFLINE, removed.kind());
        assertEquals(A, removed.subject());
        assertEquals(Optional.of(C), removed.promoted());
    }

    @Test
    void aPartyNoneOfWhoseMembersHasBeenOnlineForSixThousandTicksIsGone() {
        party(A, B);
        book.quit(A);
        now += 100;
        book.quit(B);
        now += PartyBook.OFFLINE_TICKS - 100;
        book.tick();   // A's 6000 is up; B (offline) is the only one left and is promoted
        assertEquals(List.of(B), partyOf(B).members());
        now += 99;
        book.tick();
        assertTrue(book.partyOf(B).isPresent(), "B has been offline 5999 ticks");
        now += 1;
        book.tick();
        assertTrue(book.partyOf(B).isEmpty(), "none online for 6000 ticks: gone");
        assertEquals(0, book.parties().size());
    }

    @Test
    void aQuitOutsideAnyPartyIsNotRemembered() {
        book.quit(A);
        assertTrue(book.online(A), "only members are tracked");
        assertEquals(List.of(), changes);
    }

    // ---- P-6

    @Test
    void everyChangeNotifiesTheListenerWithEveryoneItTouched() {
        party(A, B);
        changes.clear();
        book.kick(A, B);
        assertEquals(1, changes.size());
        assertEquals(PartyBook.Kind.KICKED, changes.get(0).kind());
        assertEquals(Set.of(A, B), changes.get(0).touched());
        changes.clear();
        book.quit(A);
        assertEquals(PartyBook.Kind.WENT_OFFLINE, changes.get(0).kind(), "the sidebar shows (offline)");
        changes.clear();
        book.rejoin(A);
        assertEquals(PartyBook.Kind.CAME_BACK, changes.get(0).kind());
    }

    @Test
    void aRefusalNotifiesNothing() {
        party(A);
        changes.clear();
        book.create(A);
        book.invite(A, A);
        book.kick(A, A);
        assertEquals(List.of(), changes);
    }

    @Test
    void sameParty() {
        party(A, B);
        party(C);
        assertTrue(book.sameParty(A, B));
        assertFalse(book.sameParty(A, C));
        assertFalse(book.sameParty(A, D), "D in no party");
        assertFalse(book.sameParty(D, D), "the book answers PARTY questions; 'himself' is the allegiance port's");
    }
}
