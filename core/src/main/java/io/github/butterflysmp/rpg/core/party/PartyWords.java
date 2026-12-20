package io.github.butterflysmp.rpg.core.party;

import io.github.butterflysmp.rpg.core.party.PartyBook.Outcome;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * WHAT /party SAYS (the seat's C, 2026-12-02): the old game's wording, Ben's by "copy" in spirit and a SEAT PLACEHOLDER in
 * the letter. Colours the brief names are as named; every other is CC'S CALL: a refusal red, a kick's notices yellow (as a
 * leave's). The three new notices (full, promoted, removed offline) are CC'S wording, SEAT PLACEHOLDERS.
 */
public final class PartyWords {

    private PartyWords() {}

    public enum Tone { RED, GREEN, YELLOW, GOLD }

    public record Msg(String text, Tone tone) {}

    // SEAT PLACEHOLDER 2026-12-19: "list" added to the usage line.
    public static final Msg USAGE = new Msg("Usage: /party <create|invite|join|list|leave|disband|kick>", Tone.YELLOW);
    public static final Msg PLAYERS_ONLY = new Msg("Players only.", Tone.RED);

    public static Msg playerNotFound(String name) {
        return new Msg("Player not found: " + name, Tone.RED);
    }

    public static Msg create(Outcome o) {
        return switch (o) {
            case CREATED -> new Msg("Party created. Use /party invite <player> to invite members.", Tone.GREEN);
            case ALREADY_IN_PARTY -> new Msg("You are already in a party.", Tone.RED);
            default -> unexpected(o);
        };
    }

    public static Msg invite(Outcome o, String target) {
        return switch (o) {
            case INVITED -> new Msg("Invited " + target + ".", Tone.GREEN);
            // SEAT PLACEHOLDER 2026-12-19: only a member who is not the leader reaches this now (one in no party gets a
            // party made), so "Try /party create first." was wrong advice and is cut.
            case NOT_LEADER_INVITE -> new Msg("Only the party leader can invite members.", Tone.RED);
            case INVITE_SELF -> new Msg("You can't invite yourself.", Tone.RED);
            case TARGET_IN_PARTY -> new Msg(target + " is already in a party.", Tone.RED);
            case PARTY_FULL -> new Msg("Your party is full (" + PartyBook.MAX_SIZE + " members).", Tone.RED);
            default -> unexpected(o);
        };
    }

    // SEAT PLACEHOLDER 2026-12-19: told first, when the invite made the party.
    public static final Msg PARTY_MADE = new Msg("Party created.", Tone.GREEN);

    /** Everything the inviter is told, in order: an invite that made his party says so, then the invite's own line. */
    public static List<Msg> inviteLines(Outcome o, String target) {
        if (o == Outcome.CREATED_AND_INVITED) return List.of(PARTY_MADE, invite(Outcome.INVITED, target));
        return List.of(invite(o, target));
    }

    /** To the invited player. */
    public static Msg invitedTarget(String leader) {
        return new Msg(leader + " has invited you to their party. Use /party join " + leader + " to accept.", Tone.GOLD);
    }

    public static Msg join(Outcome o, String leader) {
        return switch (o) {
            case JOINED -> new Msg("You joined " + leader + "'s party.", Tone.GREEN);
            case ALREADY_IN_PARTY -> new Msg("You are already in a party.", Tone.RED);
            case NO_INVITE -> new Msg("No active invite from " + leader + ".", Tone.RED);
            case PARTY_FULL -> new Msg(leader + "'s party is full (" + PartyBook.MAX_SIZE + " members).", Tone.RED);
            default -> unexpected(o);
        };
    }

    public static Msg joinedOthers(String who) {
        return new Msg(who + " joined the party.", Tone.GREEN);
    }

    public static Msg leave(Outcome o) {
        return switch (o) {
            case LEFT, LEFT_DISBANDED -> new Msg("You left the party.", Tone.YELLOW);
            case NOT_IN_PARTY -> new Msg("You are not in a party.", Tone.RED);
            default -> unexpected(o);
        };
    }

    public static Msg leftOthers(String who) {
        return new Msg(who + " left the party.", Tone.YELLOW);
    }

    public static Msg kick(Outcome o, String target) {
        return switch (o) {
            case KICKED -> new Msg("Kicked " + target + " from the party.", Tone.YELLOW);
            case NOT_LEADER_KICK -> new Msg("Only the party leader can kick members.", Tone.RED);
            case NO_SUCH_MEMBER -> new Msg("No party member named '" + target + "'.", Tone.RED);
            case KICK_SELF -> new Msg("Use /party disband to dissolve your own party.", Tone.RED);
            default -> unexpected(o);
        };
    }

    public static final Msg KICKED_TARGET = new Msg("You were kicked from the party.", Tone.YELLOW);

    public static Msg kickedOthers(String who) {
        return new Msg(who + " was kicked from the party.", Tone.YELLOW);
    }

    public static Msg disband(Outcome o) {
        return switch (o) {
            case DISBANDED -> DISBANDED;
            case NOT_LEADER_DISBAND -> new Msg("Only the party leader can disband the party.", Tone.RED);
            default -> unexpected(o);
        };
    }

    public static final Msg DISBANDED = new Msg("The party has been disbanded.", Tone.YELLOW);

    /** SEAT PLACEHOLDER: to the party, when a leader is succeeded (a leave or an offline removal). */
    public static Msg promoted(String who) {
        return new Msg(who + " is now the party leader.", Tone.GOLD);
    }

    /** SEAT PLACEHOLDER: to the party, when a member is removed for being offline. */
    public static Msg removedOffline(String who) {
        return new Msg(who + " was removed from the party for being offline.", Tone.YELLOW);
    }

    /** One member as {@code /party list} shows him: plain values, gathered by the command. */
    public record Member(String name, boolean leader, boolean online) {}

    /**
     * {@code /party list} (Ben, 2026-12-19: "Add a /party list command that shows all players currently in your party"):
     * his party's members in the party's own order, himself included, under a header; or, in no party, the existing
     * "not in a party" line alone. SEAT PLACEHOLDER 2026-12-19: the header, the "- " and both tags.
     */
    public static List<Msg> list(Optional<List<Member>> party, int cap) {
        if (party.isEmpty()) return List.of(leave(Outcome.NOT_IN_PARTY));
        List<Member> members = party.get();
        List<Msg> out = new ArrayList<>();
        out.add(new Msg("Party (" + members.size() + "/" + cap + "):", Tone.GOLD));
        for (Member m : members) {
            String line = "- " + m.name();
            if (m.leader()) line += " (leader)";
            if (!m.online()) line += " (offline)";
            out.add(new Msg(line, Tone.YELLOW));
        }
        return out;
    }

    private static Msg unexpected(Outcome o) {
        throw new IllegalArgumentException("no wording for " + o + " here");
    }
}
