package io.github.butterflysmp.rpg.paper.profile;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE TIMED SAVE'S WIRING (the seat's S1 to S3 and S6, 2026-12-11), read from the source with comments removed. Nothing
 * offline joins a player or runs his entity scheduler, so what only a running server would show is held here as text:
 * the pulls are bound, the timer is built over the flush and the selftest's run, it starts at join and stops at quit
 * before his quit's own save, and the server's save is his {@code saveData}.
 */
class ProfileAutosaveWiringTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(String file) throws IOException {
        String src = Files.readString(PAPER.resolve(file)).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    private static String handler(String code, String signature) {
        int start = code.indexOf(signature);
        assertTrue(start > 0, "the handler " + signature);
        int end = code.indexOf("@EventHandler", start);
        return code.substring(start, end > 0 ? end : code.length());
    }

    /** S1: both pulls bound, the souls service read at each flush, the quiver store's pull. */
    @Test
    void thePullsAreBoundOnce() throws IOException {
        String p = code("RpgPlugin.java");
        assertEquals(1, count(p, "profiles.bindFlushPulls(id -> healthSystem.souls().ifPresent(s -> s.pull(id)), id -> adapters.quivers().pull(id));"));
    }

    /** S2 and S6: one timer service, over the flush and the selftest's run, bound after the selftest exists. */
    @Test
    void theTimerIsBuiltOverTheFlushAndTheSelftestsRun() throws IOException {
        String p = code("RpgPlugin.java");
        int selftest = p.indexOf("selfTest = new SelfTestService(");
        int bound = p.indexOf("listeners.bindAutosave(new io.github.butterflysmp.rpg.paper.profile.ProfileAutosave(\n"
                + "                profiles::flush, selfTest::running, getLogger(), scheduler));");
        assertTrue(selftest > 0 && bound > selftest, "built after the selftest: " + selftest + " " + bound);
        assertEquals(1, count(p, "listeners.bindAutosave("));
    }

    /** S2: started at his join, after his profile's load begins; ended at his quit, BEFORE his quit's own save. */
    @Test
    void itStartsAtJoinAndStopsAtQuitBeforeTheQuitsSave() throws IOException {
        String l = code("listener/RpgListeners.java");
        String join = handler(l, "public void onJoin(PlayerJoinEvent event)");
        int load = join.indexOf("profiles.onJoin(event.getPlayer().getUniqueId());");
        int start = join.indexOf("if (autosave != null) autosave.start(event.getPlayer());");
        assertTrue(load > 0 && start > load, "load, then timer: " + load + " " + start);

        String quit = handler(l, "public void onQuit(PlayerQuitEvent event)");
        int stop = quit.indexOf("if (autosave != null) autosave.stop(playerId);");
        int souls = quit.indexOf("healthSystem.souls().ifPresent(s -> s.onQuit(playerId));");
        int save = quit.indexOf("profiles.onQuit(playerId);");
        assertTrue(stop > 0 && souls > stop && save > souls, "stop, then the quit's pulls and save: " + stop + " " + souls + " " + save);
    }

    /** S3: the server's save in the run is his own saveData, on his own entity scheduler. */
    @Test
    void theServersSaveIsHisSaveDataOnHisEntityScheduler() throws IOException {
        String a = code("profile/ProfileAutosave.java");
        assertTrue(a.contains("start(player.getUniqueId(), player.getName(), new OnlinePlayer(player, scheduler, log), player::saveData);"));
        assertTrue(a.contains("scheduler.onEntityLater(player, run, delayTicks);"), "his entity scheduler");
        assertTrue(a.contains("return player.isOnline();"), "active until his quit, not his death");
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) n++;
        return n;
    }
}
