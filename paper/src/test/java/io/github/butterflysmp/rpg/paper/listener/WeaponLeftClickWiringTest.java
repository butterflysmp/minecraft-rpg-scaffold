package io.github.butterflysmp.rpg.paper.listener;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE LEFT-CLICK'S WIRING, read from the source (the seat's ruling (b) on S1, 2026-12-04). Nothing offline raises a
 * {@code PlayerArmSwingEvent} through a server, so the three things a running server alone would show are held here as
 * text: the handler is registered and bound to the selftest, it reads the main-hand rule, and it never cancels the
 * event (a cancel skips vanilla's swing broadcast and its attack-strength reset: READ, 26.3's {@code handlePunch}).
 */
class WeaponLeftClickWiringTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    /** The file with its comments removed, so a comment naming a call never stands in for the call. */
    private static String code(String file) throws IOException {
        String src = Files.readString(PAPER.resolve(file)).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    @Test
    void theHandlerReadsTheMainHandRuleAndCallsTheSharedBody() throws IOException {
        String l = code("listener/WeaponLeftClickListener.java");
        int handler = l.indexOf("public void onArmSwing(PlayerArmSwingEvent event)");
        assertTrue(handler > 0, "the handler");
        assertTrue(l.lastIndexOf("@EventHandler", handler) > 0, "an @EventHandler");
        String body = l.substring(handler, l.indexOf("}", l.indexOf("onSwing(event.getPlayer());", handler)));
        assertTrue(body.contains("if (!isLeftClick(event.getHand())) return;"), "the main-hand rule first");
        assertTrue(body.contains("onSwing(event.getPlayer());"), "the shared body");
    }

    @Test
    void theHandlerNeverCancelsTheEvent() throws IOException {
        String l = code("listener/WeaponLeftClickListener.java");
        assertFalse(l.contains("setCancelled"), "a cancel skips vanilla's swing and attack-strength reset");
    }

    @Test
    void itIsRegisteredBesideTheBukkitListenersAndBoundToTheSelftest() throws IOException {
        String p = code("RpgPlugin.java");
        int listeners = p.indexOf("getServer().getPluginManager().registerEvents(listeners, this);");
        int built = p.indexOf("new WeaponLeftClickListener(adapters, weapons, weaponService, cooldowns, fireCadence, summons);");
        int registered = p.indexOf("getServer().getPluginManager().registerEvents(leftClick, this);");
        int bound = p.indexOf("selfTest.bindLeftClick(leftClick::swing);");
        assertTrue(listeners > 0 && built > listeners && registered > built && bound > registered,
                "built, registered after RpgListeners, then bound: " + listeners + " " + built + " " + registered + " " + bound);
        assertEquals(1, count(p, "selfTest.bindLeftClick("), "one binding of the selftest's left click");
    }

    /** The packet route is gone: no packet listener reads the 26.1.2 swing packet any more. */
    @Test
    void noPacketListenerReadsTheAnimationPacket() throws IOException {
        try (Stream<Path> files = Files.walk(PAPER.resolve("packet"))) {
            for (Path f : files.filter(x -> x.toString().endsWith(".java")).toList()) {
                String src = Files.readString(f).replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
                assertFalse(src.contains("Client.ANIMATION"), f.toString());
            }
        }
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) n++;
        return n;
    }
}
