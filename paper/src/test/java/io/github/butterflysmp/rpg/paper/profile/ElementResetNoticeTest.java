package io.github.butterflysmp.rpg.paper.profile;

import io.github.butterflysmp.rpg.storage.PlayerProfile;
import io.github.butterflysmp.rpg.storage.PlayerRepository;
import io.github.butterflysmp.rpg.storage.ProfileMigrations;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Update 6, piece one (K2, 2026-12-20). The notice's words and log line, and the clear through {@link ProfileService}.
 * {@link ElementResetNotice#deliver} itself sends a chat line to a {@code Player}, which no unit test here can build
 * (there is no MockBukkit); its wiring is pinned by SOURCE TEXT below, and a source pin cannot see a guard placed in
 * front of the pinned call.
 *
 * <p>Update 6 tidy (T6, 2026-12-20): each source pin is now bounded by the braces of the block it speaks of
 * ({@link #blockEnd}, with its own control), and {@code deliver}'s decision is executed through
 * {@link ElementResetNotice#pending}. What is still NOT executed: {@code deliver}'s three calls on a real player (the
 * chat line, the log line, the clear), which need a running server.
 */
class ElementResetNoticeTest {

    @Test
    void theWordsAreTheSeatsPlaceholder() {
        assertEquals("The Kinetic element was removed. Choose a new element in the Nexus.",
                ElementResetNotice.chatLine("kinetic"));
    }

    @Test
    void theLogLineNamesHimHisClassAndTheTick() {
        assertEquals("ELEMENT RESET player=Ben class=mage from=kinetic to=none tick=4100",
                ElementResetNotice.logLine("Ben", "mage", "kinetic", 4100));
    }

    private static final class Repo implements PlayerRepository {
        final Map<UUID, PlayerProfile> saved = new ConcurrentHashMap<>();
        @Override public CompletableFuture<Optional<PlayerProfile>> load(UUID id) {
            return CompletableFuture.completedFuture(Optional.ofNullable(saved.get(id)).map(ProfileMigrations::migrate));
        }
        @Override public CompletableFuture<Void> save(PlayerProfile p) {
            saved.put(p.playerId(), p);
            return CompletableFuture.completedFuture(null);
        }
        @Override public CompletableFuture<Boolean> tryAcquireLock(UUID p, String s) { return CompletableFuture.completedFuture(true); }
        @Override public CompletableFuture<Void> releaseLock(UUID p, String s) { return CompletableFuture.completedFuture(null); }
    }

    @Test
    void aResetProfileLoadsPendingAndTheClearIsWrittenThrough() {
        Repo repo = new Repo();
        UUID id = UUID.randomUUID();
        repo.saved.put(id, new PlayerProfile(5, id, "ranger", "kinetic", 1, 0, List.of(), 0L, 8, 10L, null, false));
        Logger quiet = Logger.getLogger("ElementResetNoticeTest");
        quiet.setUseParentHandlers(false);
        quiet.setLevel(Level.OFF);
        ProfileService service = new ProfileService(repo, quiet, () -> 1L);

        service.onJoin(id);
        PlayerProfile loaded = service.profile(id).orElseThrow();
        assertEquals("ranger", loaded.archetypeId());
        assertEquals(PlayerProfile.NONE, loaded.elementId());
        assertEquals("kinetic", loaded.elementResetFromOrNull(), "pending until he is told");

        assertTrue(service.clearElementReset(id));
        assertNull(service.profile(id).orElseThrow().elementResetFromOrNull());
        assertNull(repo.saved.get(id).elementResetFromOrNull(), "written through, so the next login says nothing");
        assertEquals(PlayerProfile.NONE, repo.saved.get(id).elementId());
    }

    // ------------------------------------------------------------------- T6 (Update 6 tidy, 2026-12-20): the source pins

    /**
     * THE END OF THE BLOCK that opens at {@code open}, which must be a '{': the index of its matching '}'. A brace in a
     * line comment, a block comment, a string literal or a char literal is not counted. This is the STRUCTURAL bound of
     * the two source pins below ({@code .claude/skills/merge-procedure/SKILL.md}, the proximity-bound note): a pin
     * bounded only by {@code indexOf} order is satisfied by a call anywhere later in the file. A text block (three
     * quotes) is not understood; neither file read here has one.
     */
    static int blockEnd(String src, int open) {
        assertEquals('{', src.charAt(open), "blockEnd starts on an opening brace");
        int depth = 0;
        for (int i = open; i < src.length(); i++) {
            char c = src.charAt(i);
            boolean more = i + 1 < src.length();
            if (c == '/' && more && src.charAt(i + 1) == '/') {          // a line comment: on to its line's end
                i = src.indexOf('\n', i);
                if (i < 0) break;
            } else if (c == '/' && more && src.charAt(i + 1) == '*') {   // a block comment: on to its close
                i = src.indexOf("*/", i + 2) + 1;
                if (i <= 0) break;
            } else if (c == '"' || c == '\'') {                          // a literal: on to its closing quote, over escapes
                for (i++; i < src.length() && src.charAt(i) != c; i++) if (src.charAt(i) == '\\') i++;
            } else if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return i;
            }
        }
        throw new AssertionError("unbalanced block from " + open);
    }

    private static int count(String haystack, String needle) {
        return haystack.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    private static String source(String file) throws java.io.IOException {
        return Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/" + file)).replace("\r\n", "\n");
    }

    /**
     * CONTROL FOR {@link #blockEnd}: on a source written here, it finds a block's REAL end. A helper that answered
     * {@code open + 1}, the first '}' it met or the file's last would make both pins below vacuous, so each is ruled out:
     * the lambda's body holds a '}' in a line comment, in a block comment, in a string and in a char, and a nested block.
     */
    @Test
    void controlTheBlockHelperFindsABlocksRealEnd() {
        String src = "void a() {\n"
                + "    run(() -> {   // a brace in a comment: }\n"
                + "        say(\"}\");   /* and in this one: } */\n"
                + "        char c = '}';\n"
                + "        if (x) { inner(); }\n"
                + "    });\n"
                + "    after();\n"
                + "}\n"
                + "void b() { later(); }\n";
        int lambda = src.indexOf("-> {") + 3;
        int end = blockEnd(src, lambda);
        assertEquals("});\n    after();", src.substring(end, end + 16), "the lambda's own closing brace");
        String body = src.substring(lambda, end + 1);
        assertTrue(body.contains("inner();") && body.contains("char c"), "the whole body is inside: " + body);
        assertFalse(body.contains("after()"), "and nothing after it is: " + body);
        assertEquals(src.indexOf("}\nvoid b()"), blockEnd(src, src.indexOf('{')),
                "a method's own closing brace: not the lambda's, and not the file's last");
    }

    /**
     * T6: THE NOTICE IS DELIVERED INSIDE THE SETTLED HOP'S LAMBDA. Until this piece the pin was {@code deliver > settled}
     * by {@code indexOf}, which a call anywhere later in {@code RpgListeners.java} satisfied; that assertion is kept, and
     * the call is now also required inside the lambda's own braces, once, and nowhere else in the file.
     */
    @Test
    void theJoinDeliversItOnHisThreadAfterTheProfileSettles() throws Exception {
        String src = source("listener/RpgListeners.java");
        String hop = "profiles.whenSettled(joined.getUniqueId(), profile -> adapters.scheduler().onEntity(joined, () -> {";
        String call = "ElementResetNotice.deliver(joined, profile, profiles,";
        int settled = src.indexOf("profiles.whenSettled(joined.getUniqueId(), profile -> adapters.scheduler().onEntity(joined,");
        int deliver = src.indexOf(call);
        assertTrue(settled > 0, "the Nexus's settled hop");
        assertTrue(deliver > settled, "the notice is delivered inside the settled hop (SOURCE PIN)");

        assertEquals(1, count(src, hop), "one settled hop, opening its lambda's block");
        int open = src.indexOf(hop) + hop.length() - 1;
        int close = blockEnd(src, open);
        String lambda = src.substring(open, close + 1);
        assertTrue(src.startsWith("}));", close), "CONTROL: the block ends where the hop's two calls close");
        assertTrue(lambda.contains("NexusSlots.converge(joined, adapters.keys(),"),
                "CONTROL: the bounded block is the settled hop's body (the star's converge is in it)");
        assertFalse(lambda.contains("private void convergeStone("), "CONTROL: and it stops before the next member");
        assertEquals(1, count(lambda, call), "the notice is delivered INSIDE the settled hop's lambda (SOURCE PIN)");
        assertEquals(1, count(src, call), "and nowhere else in the file");
    }

    /**
     * T6: THE PENDING ID IS CLEARED ONLY AFTER THE LINE IS SENT, INSIDE {@code deliver}. Until this piece the pin compared
     * the two calls' first occurrences in the whole file; that assertion is kept, and both are now required inside
     * {@code deliver}'s own braces, once each, in that order, after the decision is asked.
     */
    @Test
    void deliverClearsOnlyAfterTheLineIsSent() throws Exception {
        String body = source("profile/ElementResetNotice.java");
        assertTrue(body.indexOf("player.sendMessage(") < body.indexOf("profiles.clearElementReset("),
                "cleared only after the line is sent (SOURCE PIN)");

        int declared = body.indexOf("public static void deliver(Player player, Optional<PlayerProfile> profile,");
        assertTrue(declared > 0, "deliver's declaration");
        int open = body.indexOf('{', declared);
        int close = blockEnd(body, open);
        String deliver = body.substring(open, close + 1);
        assertEquals("}", body.substring(close + 1).trim(),
                "CONTROL: deliver is the class's last member, so after its end only the class's own brace is left");
        assertFalse(deliver.contains("static Optional<String> pending("), "CONTROL: and it starts after the member before it");
        int asked = deliver.indexOf("pending(profile, player::isOnline)");
        int sent = deliver.indexOf("player.sendMessage(");
        int cleared = deliver.indexOf("profiles.clearElementReset(");
        assertEquals(1, count(deliver, "player.sendMessage("), "one chat line");
        assertEquals(1, count(deliver, "profiles.clearElementReset("), "one clear");
        assertTrue(asked > 0 && asked < sent, "the decision is asked before anything is sent (SOURCE PIN)");
        assertTrue(sent < cleared, "cleared only after the line is sent, inside deliver (SOURCE PIN)");
    }

    /**
     * T6: THE THREE BRANCHES OF {@code deliver} THAT SAY NOTHING, EXECUTED. {@code deliver} itself needs a {@code Player};
     * its decision was split out as {@link ElementResetNotice#pending}, unchanged, so these rows run it: no profile (and
     * then the player is not even asked whether he is online, as before the split), a player who is offline, and a
     * profile with nothing pending. The fourth row is the control: a pending reset of an online player IS said.
     */
    @Test
    void pendingSaysNothingWithNoProfileOfflineOrNothingPending() {
        UUID id = UUID.randomUUID();
        PlayerProfile reset = ProfileMigrations.migrate(
                new PlayerProfile(5, id, "ranger", "kinetic", 1, 0, List.of(), 0L, 8, 10L, null, false));
        PlayerProfile untouched = ProfileMigrations.migrate(
                new PlayerProfile(5, id, "ranger", "fire", 1, 0, List.of(), 0L, 8, 10L, null, false));
        assertEquals("kinetic", reset.elementResetFromOrNull(), "CONTROL: the staged profile owes a notice");
        assertNull(untouched.elementResetFromOrNull(), "CONTROL: and the other owes none");

        assertEquals(Optional.empty(), ElementResetNotice.pending(Optional.empty(), () -> {
            throw new AssertionError("with no profile, the player is not asked whether he is online");
        }), "no profile");
        assertEquals(Optional.empty(), ElementResetNotice.pending(Optional.of(reset), () -> false), "offline");
        assertEquals(Optional.empty(), ElementResetNotice.pending(Optional.of(untouched), () -> true), "nothing pending");
        assertEquals(Optional.of("kinetic"), ElementResetNotice.pending(Optional.of(reset), () -> true),
                "CONTROL: online with a reset pending, he is told");
    }
}
