package io.github.butterflysmp.rpg.core.friend;

import io.github.butterflysmp.rpg.core.friend.FriendBook.Outcome;
import io.github.butterflysmp.rpg.core.friend.FriendWords.Entry;
import io.github.butterflysmp.rpg.core.friend.FriendWords.Msg;
import io.github.butterflysmp.rpg.core.friend.FriendWords.Tone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * WHAT /friend SAYS (the seat's brief K5 and K7, 2026-12-21). Every line is a SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN;
 * each is pinned WHOLE here, so a change to any word is seen.
 */
class FriendWordsTest {

    @Test
    void theFixedLines() {
        assertEquals(new Msg("Usage: /friend <add|list|remove|accept|deny>", Tone.YELLOW), FriendWords.USAGE);
        assertEquals(new Msg("Players only.", Tone.RED), FriendWords.PLAYERS_ONLY);
        assertEquals(new Msg("No player known by the name Zed.", Tone.RED), FriendWords.noSuchPlayer("Zed"));
    }

    @Test
    void addSaysEachOutcome() {
        assertEquals(new Msg("Friend request sent to Ann.", Tone.GREEN), FriendWords.add(Outcome.REQUESTED, "Ann"));
        assertEquals(new Msg("You can't add yourself.", Tone.RED), FriendWords.add(Outcome.SELF, "Ben"));
        assertEquals(new Msg("You are already friends with Ann.", Tone.RED),
                FriendWords.add(Outcome.ALREADY_FRIENDS, "Ann"));
        assertEquals(new Msg("You already sent Ann a friend request.", Tone.RED),
                FriendWords.add(Outcome.ALREADY_ASKED, "Ann"));
        assertEquals(new Msg("You have reached the limit of 50 friends, counting requests you have sent.", Tone.RED),
                FriendWords.add(Outcome.YOU_AT_LIMIT, "Ann"));
        assertEquals(new Msg("Ann has reached the limit of 50 friends.", Tone.RED),
                FriendWords.add(Outcome.THEY_AT_LIMIT, "Ann"));
        assertEquals(new Msg("You are now friends with Ann.", Tone.GREEN), FriendWords.add(Outcome.ACCEPTED, "Ann"));
    }

    @Test
    void acceptDenyAndRemoveSayEachOutcome() {
        assertEquals(new Msg("You are now friends with Ann.", Tone.GREEN), FriendWords.accept(Outcome.ACCEPTED, "Ann"));
        assertEquals(new Msg("No friend request from Ann.", Tone.RED), FriendWords.accept(Outcome.NO_REQUEST, "Ann"));
        assertEquals(new Msg("You have reached the limit of 50 friends, counting requests you have sent.", Tone.RED),
                FriendWords.accept(Outcome.YOU_AT_LIMIT, "Ann"));
        assertEquals(new Msg("Ann has reached the limit of 50 friends.", Tone.RED),
                FriendWords.accept(Outcome.THEY_AT_LIMIT, "Ann"));
        assertEquals(new Msg("Denied Ann's friend request.", Tone.YELLOW), FriendWords.deny(Outcome.DENIED, "Ann"));
        assertEquals(new Msg("No friend request from Ann.", Tone.RED), FriendWords.deny(Outcome.NO_REQUEST, "Ann"));
        assertEquals(new Msg("Removed Ann from your friends.", Tone.YELLOW), FriendWords.remove(Outcome.REMOVED, "Ann"));
        assertEquals(new Msg("Ann is not your friend.", Tone.RED), FriendWords.remove(Outcome.NOT_FRIENDS, "Ann"));
    }

    @Test
    void anOutcomeAVerbCannotGetIsAnError() {
        assertThrows(IllegalArgumentException.class, () -> FriendWords.deny(Outcome.ACCEPTED, "Ann"));
        assertThrows(IllegalArgumentException.class, () -> FriendWords.remove(Outcome.REQUESTED, "Ann"));
        assertThrows(IllegalArgumentException.class, () -> FriendWords.accept(Outcome.SELF, "Ann"));
        assertThrows(IllegalArgumentException.class, () -> FriendWords.add(Outcome.DENIED, "Ann"));
    }

    /** K5: the notices, plain (a party invite is plain text today, PartyWords.invitedTarget). */
    @Test
    void theNotices() {
        assertEquals(new Msg("Ben wants to be your friend. Use /friend accept Ben or /friend deny Ben.", Tone.GOLD),
                FriendWords.requestArrived("Ben"));
        assertEquals(new Msg("Ann accepted your friend request.", Tone.GREEN), FriendWords.requestAccepted("Ann"));
    }

    @Test
    void theLoginReminderIsOneLineWithTheCountAndTheNames() {
        assertEquals(Optional.empty(), FriendWords.loginReminder(List.of()));
        assertEquals(Optional.of(new Msg("You have 1 friend request waiting, from Ann."
                        + " Use /friend accept <name> or /friend deny <name>.", Tone.GOLD)),
                FriendWords.loginReminder(List.of("Ann")));
        assertEquals(Optional.of(new Msg("You have 2 friend requests waiting, from Ann, bo."
                        + " Use /friend accept <name> or /friend deny <name>.", Tone.GOLD)),
                FriendWords.loginReminder(List.of("bo", "Ann")));
    }

    @Test
    void theListWithNothing() {
        assertEquals(List.of(new Msg("You have no friends or friend requests yet.", Tone.YELLOW)),
                FriendWords.list(List.of(), List.of(), List.of()));
    }

    /** K2: online first, then by name without regard to case; then the waiting requests, in and out, by name. */
    @Test
    void theListOrdersOnlineFirstThenByName() {
        List<Msg> lines = FriendWords.list(
                List.of(new Entry("dan", false), new Entry("Cy", true), new Entry("Ann", false), new Entry("bo", true)),
                List.of("Zoe", "eve"), List.of("Fay"));
        assertEquals(List.of(
                new Msg("Friends (4):", Tone.GOLD),
                new Msg("- bo (online)", Tone.GREEN),
                new Msg("- Cy (online)", Tone.GREEN),
                new Msg("- Ann (offline)", Tone.GRAY),
                new Msg("- dan (offline)", Tone.GRAY),
                new Msg("Requests to you: eve, Zoe", Tone.GOLD),
                new Msg("Requests you sent: Fay", Tone.YELLOW)), lines);
    }

    @Test
    void theListWithOnlyRequests() {
        assertEquals(List.of(
                new Msg("You have no friends yet.", Tone.YELLOW),
                new Msg("Requests you sent: Fay", Tone.YELLOW)),
                FriendWords.list(List.of(), List.of(), List.of("Fay")));
    }
}
