package io.github.butterflysmp.rpg.paper.friend;

import io.github.butterflysmp.rpg.paper.command.Permissions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * /friend's wiring (the seat's brief K2, K4, K5 and K8, 2026-12-21), by source scan as {@code PartyWiringTest}: there is
 * no MockBukkit and the Brigadier tree needs a running server. Anchored on whole statements, never a bare token.
 */
class FriendWiringTest {

    private static final Path ROOT = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> lines(Path p) throws IOException {
        return Files.readAllLines(p, StandardCharsets.UTF_8);
    }

    private static boolean has(List<String> lines, String exact) {
        return lines.stream().map(String::trim).anyMatch(l -> l.equals(exact) || l.startsWith(exact + "   //"));
    }

    private static List<String> command() throws IOException {
        return lines(ROOT.resolve(Path.of("friend", "FriendCommand.java")));
    }

    @Test
    void theNodeIsDeclaredForEveryoneInBothPlaces() throws IOException {
        assertEquals("rpg.command.friend", Permissions.FRIEND);
        List<String> yml = lines(Path.of("src", "main", "resources", "paper-plugin.yml"));
        int at = -1;
        for (int i = 0; i < yml.size(); i++) if (yml.get(i).trim().equals("rpg.command.friend:")) at = i;
        assertTrue(at >= 0, "declared in paper-plugin.yml (an undeclared node is op-only)");
        assertEquals("default: true", yml.get(at + 2).trim());
    }

    @Test
    void itIsATopLevelCommandWithItsFiveVerbsBehindItsNode() throws IOException {
        List<String> cmd = command();
        assertTrue(has(cmd, "return Commands.literal(\"friend\")"));
        assertTrue(has(cmd, ".requires(s -> s.getSender().hasPermission(Permissions.FRIEND))"));
        for (String verb : List.of("add", "list", "remove", "accept", "deny")) {
            assertEquals(1, cmd.stream().filter(l -> l.contains(".then(Commands.literal(\"" + verb + "\")")).count(), verb);
        }
        assertEquals(1, cmd.stream().filter(l -> l.contains("Commands.literal(\"friend\")")).count(), "one root");
    }

    /** Ben: "/f, limit of 50": /f is an alias passed at the one registration point, as /p is (update 5). */
    @Test
    void fIsAnAliasOfTheOneNodePassedAtTheOneRegistrationPoint() throws IOException {
        List<String> plugin = lines(ROOT.resolve("RpgPlugin.java"));
        assertTrue(has(plugin, "io.github.butterflysmp.rpg.paper.friend.FriendCommand.build(friends), \"Friends\", List.of(\"f\")));"),
                "the alias rides the one register call of the one node");
        assertEquals(1, plugin.stream().filter(l -> l.contains("FriendCommand.build(")).count(), "registered once");
        assertEquals(0, command().stream().filter(l -> l.contains("literal(\"f\")")).count(), "no second /f tree");
    }

    /** K5 and K8: the join's name and reminder ride the one join handler, bound at the one registration point. */
    @Test
    void aJoinIsToldAtTheOneJoinHandler() throws IOException {
        List<String> listeners = lines(ROOT.resolve(Path.of("listener", "RpgListeners.java")));
        assertTrue(has(listeners, "if (friends != null) friends.joined(event.getPlayer());"));
        List<String> plugin = lines(ROOT.resolve("RpgPlugin.java"));
        assertTrue(has(plugin, "listeners.bindFriends(friends);"));
        assertTrue(has(plugin, "friends.load(SHUTDOWN_TIMEOUT_SECONDS);"), "loaded once at enable");
    }

    /**
     * K4: never a call that can block on a web lookup. {@code Bukkit.getOfflinePlayer(String)} can (its javadoc in the
     * pinned paper-api 26.3.build.273 sources: "may involve a blocking web request"); every lookup by name in the friend
     * package is the cached form, and the one by-id call is by id.
     */
    @Test
    void aNameIsNeverLookedUpOnTheWeb() throws IOException {
        long byName = 0;
        try (var files = Files.list(ROOT.resolve("friend"))) {
            for (Path p : files.toList()) {
                for (String l : lines(p)) {
                    if (l.contains("getOfflinePlayer(") && !l.contains("getOfflinePlayer(id)")) byName++;
                }
            }
        }
        assertEquals(0, byName, "only getOfflinePlayerIfCached and getOfflinePlayer(id)");
        assertTrue(has(command(), "n -> Optional.ofNullable(Bukkit.getOfflinePlayerIfCached(n)).filter(OfflinePlayer::hasPlayedBefore)"));
    }

    /** K5: a request arriving and a request accepted are told to the other player; a deny and a remove tell nobody. */
    @Test
    void theNoticesGoWhereK5Says() throws IOException {
        List<String> cmd = command();
        assertEquals(1, cmd.stream().filter(l -> l.contains("FriendWords.requestArrived(")).count());
        assertEquals(2, cmd.stream().filter(l -> l.contains("FriendWords.requestAccepted(")).count(),
                "from accept, and from an add that accepted");
        assertTrue(has(cmd, "if (r.outcome() == Outcome.REQUESTED) FriendService.tell(target.id(), FriendWords.requestArrived(me.getName()));"));
    }
}
