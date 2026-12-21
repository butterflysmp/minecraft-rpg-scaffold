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

    /** The first line, from {@code from} (inclusive) to {@code to} (exclusive), that trims to {@code exact}; -1 if none. */
    private static int lineOf(List<String> lines, String exact, int from, int to) {
        for (int i = Math.max(0, from); i < Math.min(to, lines.size()); i++) {
            String l = lines.get(i).trim();
            if (l.equals(exact) || l.startsWith(exact + "   //")) return i;
        }
        return -1;
    }

    /** The first line from {@code from} whose trimmed text starts with {@code prefix}; -1 if none. */
    private static int startsAt(List<String> lines, String prefix, int from) {
        for (int i = Math.max(0, from); i < lines.size(); i++) if (lines.get(i).trim().startsWith(prefix)) return i;
        return -1;
    }

    /**
     * Update 7's tidy (T7): the join line sits INSIDE the one join handler, {@code onJoin}: bounded from its signature to
     * the next {@code @EventHandler} (the next member), never by a line count. A control: the bound is not vacuous, since
     * the file's other join handler ({@code onMiningJoin}) lies outside it.
     */
    @Test
    void theJoinLineIsInsideTheJoinHandler() throws IOException {
        List<String> l = lines(ROOT.resolve(Path.of("listener", "RpgListeners.java")));
        int from = startsAt(l, "public void onJoin(PlayerJoinEvent event) {", 0);
        int to = startsAt(l, "@EventHandler", from + 1);
        assertTrue(from >= 0 && to > from, "onJoin, then the next handler");
        assertTrue(lineOf(l, "if (friends != null) friends.joined(event.getPlayer());", from, to) > from,
                "the friends line is in onJoin's body");
        assertEquals(-1, lineOf(l, "public void onMiningJoin(PlayerJoinEvent event) {", from, to),
                "control: the bound stops before the next handler");
        assertTrue(startsAt(l, "public void onMiningJoin(PlayerJoinEvent event) {", 0) >= 0, "control: it exists");
    }

    /**
     * Update 7's tidy (T7): the book is loaded inside {@code onEnable}, BEFORE the listeners are registered (so no join
     * reaches an unloaded book) and before the command registration (so no /friend runs on one). Bounded by
     * {@code onEnable}'s signature and {@code onDisable}'s.
     */
    @Test
    void theBookIsLoadedBeforeTheListenersAndTheCommandsAreRegistered() throws IOException {
        List<String> p = lines(ROOT.resolve("RpgPlugin.java"));
        int enable = startsAt(p, "public void onEnable() {", 0);
        int disable = startsAt(p, "public void onDisable() {", enable + 1);
        assertTrue(enable >= 0 && disable > enable, "onEnable, then onDisable");
        int load = lineOf(p, "friends.load(SHUTDOWN_TIMEOUT_SECONDS);", enable, disable);
        int events = lineOf(p, "getServer().getPluginManager().registerEvents(listeners, this);", enable, disable);
        int commands = startsAt(p, "getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {",
                enable);
        assertTrue(load > enable && events > load && commands > load && commands < disable,
                "load " + load + ", registerEvents " + events + ", commands " + commands);
    }

    /**
     * Update 7's tidy (T5): at disable the friend book's last write is made sure of BEFORE the storage queue is shut down
     * (a write issued after the shutdown would be refused). Inside {@code onDisable}, bounded from its signature to the
     * end of the file's members (the shutdown line is unique to it).
     */
    @Test
    void theFriendBookIsMadeSureOfBeforeTheStorageQueueDrains() throws IOException {
        List<String> p = lines(ROOT.resolve("RpgPlugin.java"));
        int disable = startsAt(p, "public void onDisable() {", 0);
        int flush = lineOf(p, "if (friends != null) friends.saveAtDisable(SHUTDOWN_TIMEOUT_SECONDS);", disable,
                p.size());
        int drain = lineOf(p, "storageIo.shutdown();", disable, p.size());
        assertTrue(disable >= 0 && flush > disable && drain > flush, "disable " + disable + ", flush " + flush
                + ", drain " + drain);
        assertEquals(1, p.stream().filter(x -> x.contains("friends.saveAtDisable(")).count(), "once");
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
