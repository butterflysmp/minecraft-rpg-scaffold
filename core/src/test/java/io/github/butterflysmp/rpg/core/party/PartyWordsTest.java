package io.github.butterflysmp.rpg.core.party;

import io.github.butterflysmp.rpg.core.party.PartyBook.Outcome;
import io.github.butterflysmp.rpg.core.party.PartyWords.Msg;
import io.github.butterflysmp.rpg.core.party.PartyWords.Tone;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The old game's wording, as the seat read it (the brief's C), word for word, and the colours it names. */
class PartyWordsTest {

    @Test
    void theBriefsWordsAndColoursWordForWord() {
        assertEquals(new Msg("Usage: /party <create|invite|join|leave|disband|kick>", Tone.YELLOW), PartyWords.USAGE);
        assertEquals(new Msg("You are already in a party.", Tone.RED), PartyWords.create(Outcome.ALREADY_IN_PARTY));
        assertEquals(new Msg("Party created. Use /party invite <player> to invite members.", Tone.GREEN),
                PartyWords.create(Outcome.CREATED));
        assertEquals("Player not found: Zed", PartyWords.playerNotFound("Zed").text());
        assertEquals("You can't invite yourself.", PartyWords.invite(Outcome.INVITE_SELF, "Ben").text());
        assertEquals("Only the party leader can invite members. Try /party create first.",
                PartyWords.invite(Outcome.NOT_LEADER_INVITE, "Ann").text());
        assertEquals("Ann is already in a party.", PartyWords.invite(Outcome.TARGET_IN_PARTY, "Ann").text());
        assertEquals(new Msg("Invited Ann.", Tone.GREEN), PartyWords.invite(Outcome.INVITED, "Ann"));
        assertEquals(new Msg("Ben has invited you to their party. Use /party join Ben to accept.", Tone.GOLD),
                PartyWords.invitedTarget("Ben"));
        assertEquals("No active invite from Ben.", PartyWords.join(Outcome.NO_INVITE, "Ben").text());
        assertEquals(new Msg("You joined Ben's party.", Tone.GREEN), PartyWords.join(Outcome.JOINED, "Ben"));
        assertEquals(new Msg("Ann joined the party.", Tone.GREEN), PartyWords.joinedOthers("Ann"));
        assertEquals("You are not in a party.", PartyWords.leave(Outcome.NOT_IN_PARTY).text());
        assertEquals(new Msg("You left the party.", Tone.YELLOW), PartyWords.leave(Outcome.LEFT));
        assertEquals(new Msg("You left the party.", Tone.YELLOW), PartyWords.leave(Outcome.LEFT_DISBANDED));
        assertEquals(new Msg("Ann left the party.", Tone.YELLOW), PartyWords.leftOthers("Ann"));
        assertEquals("Only the party leader can kick members.", PartyWords.kick(Outcome.NOT_LEADER_KICK, "Ann").text());
        assertEquals("No party member named 'Zed'.", PartyWords.kick(Outcome.NO_SUCH_MEMBER, "Zed").text());
        assertEquals("Use /party disband to dissolve your own party.", PartyWords.kick(Outcome.KICK_SELF, "Ben").text());
        assertEquals("Kicked Ann from the party.", PartyWords.kick(Outcome.KICKED, "Ann").text());
        assertEquals("You were kicked from the party.", PartyWords.KICKED_TARGET.text());
        assertEquals("Ann was kicked from the party.", PartyWords.kickedOthers("Ann").text());
        assertEquals("Only the party leader can disband the party.",
                PartyWords.disband(Outcome.NOT_LEADER_DISBAND).text());
        assertEquals(new Msg("The party has been disbanded.", Tone.YELLOW), PartyWords.disband(Outcome.DISBANDED));
    }

    @Test
    void theNewNoticesArePlaceholders() {
        assertEquals("Your party is full (6 members).", PartyWords.invite(Outcome.PARTY_FULL, "Ann").text());
        assertEquals("Ben's party is full (6 members).", PartyWords.join(Outcome.PARTY_FULL, "Ben").text());
        assertEquals("Ann is now the party leader.", PartyWords.promoted("Ann").text());
        assertEquals("Ann was removed from the party for being offline.", PartyWords.removedOffline("Ann").text());
    }

    @Test
    void anOutcomeACommandCannotGetIsAnError() {
        assertThrows(IllegalArgumentException.class, () -> PartyWords.create(Outcome.KICKED));
    }
}
