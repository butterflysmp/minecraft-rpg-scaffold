package io.github.butterflysmp.rpg.core.friend;

import io.github.butterflysmp.rpg.core.friend.FriendBook.Outcome;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * WHAT /friend SAYS (the seat's brief K5 and K7, 2026-12-21). EVERY LINE HERE IS A SEAT PLACEHOLDER 2026-12-21, OPEN FOR
 * BEN: CC's wording, plain and short in {@code PartyWords}' tone, and each colour CC's call (a refusal red, as a party's).
 * The arriving request is plain text with the commands spelled out, because a party invite is plain today
 * ({@code PartyWords.invitedTarget}). Nobody is told when he is denied or removed (K5, SEAT PLACEHOLDER 2026-12-21).
 */
public final class FriendWords {

    private FriendWords() {}

    public enum Tone { RED, GREEN, YELLOW, GOLD, GRAY }

    public record Msg(String text, Tone tone) {}

    public static final Msg USAGE = new Msg("Usage: /friend <add|list|remove|accept|deny>", Tone.YELLOW);
    public static final Msg PLAYERS_ONLY = new Msg("Players only.", Tone.RED);

    /** K4: none of the three sources knows the name. */
    public static Msg noSuchPlayer(String name) {
        return new Msg("No player known by the name " + name + ".", Tone.RED);
    }

    private static final Msg YOU_AT_LIMIT = new Msg("You have reached the limit of " + FriendBook.LIMIT
            + " friends, counting requests you have sent.", Tone.RED);

    private static Msg theyAtLimit(String name) {
        return new Msg(name + " has reached the limit of " + FriendBook.LIMIT + " friends.", Tone.RED);
    }

    private static Msg nowFriends(String name) {
        return new Msg("You are now friends with " + name + ".", Tone.GREEN);
    }

    private static Msg noRequest(String name) {
        return new Msg("No friend request from " + name + ".", Tone.RED);
    }

    /** To the asker. ACCEPTED when his add answered the other's waiting request (K2). */
    public static Msg add(Outcome o, String target) {
        return switch (o) {
            case REQUESTED -> new Msg("Friend request sent to " + target + ".", Tone.GREEN);
            case SELF -> new Msg("You can't add yourself.", Tone.RED);
            case ALREADY_FRIENDS -> new Msg("You are already friends with " + target + ".", Tone.RED);
            case ALREADY_ASKED -> new Msg("You already sent " + target + " a friend request.", Tone.RED);
            case YOU_AT_LIMIT -> YOU_AT_LIMIT;
            case THEY_AT_LIMIT -> theyAtLimit(target);
            case ACCEPTED -> nowFriends(target);
            default -> unexpected(o);
        };
    }

    public static Msg accept(Outcome o, String from) {
        return switch (o) {
            case ACCEPTED -> nowFriends(from);
            case NO_REQUEST -> noRequest(from);
            case YOU_AT_LIMIT -> YOU_AT_LIMIT;
            case THEY_AT_LIMIT -> theyAtLimit(from);
            default -> unexpected(o);
        };
    }

    public static Msg deny(Outcome o, String from) {
        return switch (o) {
            case DENIED -> new Msg("Denied " + from + "'s friend request.", Tone.YELLOW);
            case NO_REQUEST -> noRequest(from);
            default -> unexpected(o);
        };
    }

    public static Msg remove(Outcome o, String friend) {
        return switch (o) {
            case REMOVED -> new Msg("Removed " + friend + " from your friends.", Tone.YELLOW);
            case NOT_FRIENDS -> new Msg(friend + " is not your friend.", Tone.RED);
            default -> unexpected(o);
        };
    }

    /** K5: to an online player, when a request arrives. */
    public static Msg requestArrived(String from) {
        return new Msg(from + " wants to be your friend. Use /friend accept " + from + " or /friend deny " + from + ".",
                Tone.GOLD);
    }

    /** K5: to an online asker, when his request is accepted. */
    public static Msg requestAccepted(String by) {
        return new Msg(by + " accepted your friend request.", Tone.GREEN);
    }

    /** K5: at login, one line with the count and the names (sorted as the list sorts them); empty with none waiting. */
    public static Optional<Msg> loginReminder(List<String> from) {
        if (from.isEmpty()) return Optional.empty();
        int n = from.size();
        return Optional.of(new Msg("You have " + n + " friend request" + (n == 1 ? "" : "s") + " waiting, from "
                + String.join(", ", sorted(from)) + ". Use /friend accept <name> or /friend deny <name>.", Tone.GOLD));
    }

    /** One friend as {@code /friend list} shows him: online means on this server right now. */
    public record Entry(String name, boolean online) {}

    /** K2's stable order: by name without regard to case, then exactly (so two spellings of one name never swap). */
    private static final Comparator<String> BY_NAME =
            String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder());

    /**
     * {@code /friend list}: his friends, ONLINE FIRST, THEN BY NAME, each marked; then the requests waiting on him, then
     * those he sent. With none of the three, one line saying so.
     */
    public static List<Msg> list(List<Entry> friends, List<String> incoming, List<String> outgoing) {
        if (friends.isEmpty() && incoming.isEmpty() && outgoing.isEmpty()) {
            return List.of(new Msg("You have no friends or friend requests yet.", Tone.YELLOW));
        }
        List<Msg> out = new ArrayList<>();
        if (friends.isEmpty()) {
            out.add(new Msg("You have no friends yet.", Tone.YELLOW));
        } else {
            out.add(new Msg("Friends (" + friends.size() + "):", Tone.GOLD));
            friends.stream()
                    .sorted(Comparator.comparing((Entry e) -> !e.online()).thenComparing(Entry::name, BY_NAME))
                    .forEach(e -> out.add(e.online()
                            ? new Msg("- " + e.name() + " (online)", Tone.GREEN)
                            : new Msg("- " + e.name() + " (offline)", Tone.GRAY)));
        }
        if (!incoming.isEmpty()) out.add(new Msg("Requests to you: " + String.join(", ", sorted(incoming)), Tone.GOLD));
        if (!outgoing.isEmpty()) out.add(new Msg("Requests you sent: " + String.join(", ", sorted(outgoing)), Tone.YELLOW));
        return out;
    }

    private static List<String> sorted(List<String> names) {
        return names.stream().sorted(BY_NAME).toList();
    }

    private static Msg unexpected(Outcome o) {
        throw new IllegalArgumentException("no wording for " + o + " here");
    }
}
