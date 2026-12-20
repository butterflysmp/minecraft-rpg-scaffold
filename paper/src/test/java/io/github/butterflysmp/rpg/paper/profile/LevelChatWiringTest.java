package io.github.butterflysmp.rpg.paper.profile;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The wiring no unit test can call (a live {@code AsyncChatEvent}, a live {@code Player}), held by a source scan as
 * {@code ProgressionWiringSignatureTest} holds the XP hook: the chat handler SETS A RENDERER and neither cancels nor
 * sends; the plugin binds the announcer; the sound goes through {@code Player#playSound} to him alone. Every needle is
 * code, never prose: comment lines are dropped before the scan.
 */
class LevelChatWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> code(Path file) throws IOException {
        List<String> lines = Files.readAllLines(MAIN.resolve(file), StandardCharsets.UTF_8);
        assertTrue(lines.size() > 20, "the scan must have read " + file);
        return lines.stream().map(String::trim)
                .filter(l -> !l.startsWith("//") && !l.startsWith("*") && !l.startsWith("/*"))
                .toList();
    }

    private static int indexOf(List<String> lines, String needle) {
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).contains(needle)) return i;
        return -1;
    }

    /** The handler's body: from its declaration to the next line that is a lone closing brace. */
    private static List<String> body(List<String> lines, String declaration) {
        int start = indexOf(lines, declaration);
        assertTrue(start > 0, "THE CHAT HANDLER IS GONE: expected " + declaration);
        int end = start + 1;
        while (!lines.get(end).equals("}")) end++;
        return lines.subList(start, end);
    }

    @Test
    void theChatHandlerSetsARendererAndNeitherCancelsNorSends() throws IOException {
        List<String> listeners = code(Path.of("listener", "RpgListeners.java"));
        String declaration = "public void onLevelChat(io.papermc.paper.event.player.AsyncChatEvent event) {";
        int at = indexOf(listeners, declaration);
        assertTrue(at > 0, "the handler must exist");
        assertEquals("@EventHandler(ignoreCancelled = true)", listeners.get(at - 1),
                "NORMAL priority, below onSelfTestChat's MONITOR");
        List<String> body = body(listeners, declaration);
        assertTrue(body.stream().anyMatch(l -> l.startsWith("event.renderer(")
                        && l.contains("LevelChat.renderer(level)")),
                "the handler must SET the renderer: " + body);
        assertTrue(body.stream().anyMatch(l -> l.contains("profiles.profile(")), "the level is read through profile()");
        assertTrue(body.stream().anyMatch(l -> l.contains("PlayerLevel.effectiveLevel(")), "the EFFECTIVE level");
        for (String l : body) {
            assertFalse(l.contains("setCancelled"), "it must never cancel: " + l);
            assertFalse(l.contains("sendMessage") || l.contains("broadcast"), "it must never send the line itself: " + l);
            assertFalse(l.contains("levelFor("), "the raw curve level is not what the sidebar shows: " + l);
        }
    }

    @Test
    void thePluginBindsTheAnnouncer() throws IOException {
        List<String> plugin = code(Path.of("RpgPlugin.java"));
        int bind = indexOf(plugin, "profiles.bindLevelUps(new io.github.butterflysmp.rpg.paper.profile.LevelUpAnnouncer(");
        assertTrue(bind > 0, "unbound, ProfileService tells nobody and no level-up is ever announced");
        assertTrue(plugin.get(bind + 1).contains("LevelUpAnnouncer.bukkit()"), "bound to the server's own doors");
    }

    @Test
    void theSoundGoesToHimAlone_throughPlayerPlaySound() throws IOException {
        List<String> announcer = code(Path.of("profile", "LevelUpAnnouncer.java"));
        assertTrue(announcer.stream().anyMatch(l ->
                        l.equals("if (player != null) player.playSound(player.getLocation(), SOUND, VOLUME, PITCH);")),
                "Player#playSound to the levelling player");
        for (String l : announcer) {
            assertFalse(l.contains("getWorld()") || l.contains("getOnlinePlayers"),
                    "a world sound or a loop over everyone is heard by others: " + l);
        }
        assertTrue(announcer.stream().anyMatch(l -> l.equals("Bukkit.broadcast(line);")), "the server's own broadcast");
    }
}
