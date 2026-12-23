package io.github.butterflysmp.rpg.paper.fight;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE RIFT'S DOOR INTO THE FIGHT (the seat's W4 and its ruling (b), 2026-12-03), read from the source: a fight cannot be
 * built without a server. Bodies are bounded structurally (declaration to the next member's javadoc or annotation).
 */
class FightRiftSourceTest {

    private static final Path SRC = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(String rel) throws IOException {
        return Files.readString(SRC.resolve(rel), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private static String body(String src, String signature) {
        int start = src.indexOf(signature);
        assertTrue(start >= 0, "declared: " + signature);
        int end = src.length();
        for (String next : new String[] {"\n    /**", "\n    @Override", "\n    // ---"}) {
            int at = src.indexOf(next, start + signature.length());
            if (at >= 0) end = Math.min(end, at);
        }
        return src.substring(start, end);
    }

    private static int count(String haystack, String needle) {
        return haystack.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    @Test
    void theCommandsEnterIsRefusedWhileARiftIsOpen_beforeAnythingElse() throws IOException {
        String enter = body(code("fight/FightFixtures.java"), "public String enter(Player p, boolean withDragon)");
        int refuse = enter.indexOf("if (riftOpen.getAsBoolean()) return RIFT_OPEN;");
        int path = enter.indexOf("return enterPath(p, withDragon, NO_ONE);");
        assertTrue(refuse > 0 && path > refuse, "refused first, then enter's path unchanged: " + enter);
    }

    @Test
    void theRiftsDoorIsEntersOwnPath_withoutTheRiftRefusal() throws IOException {
        String door = body(code("fight/FightFixtures.java"), "public void enterByRift(Player p, boolean withDragon,");
        assertEquals(1, count(door, "enterPath(p, withDragon,"), "the same path enter takes");
        assertEquals(0, count(door, "riftOpen"), "the Rift's own traveller is not refused for its Rift");
        assertEquals(1, count(door, "tell(p, line);"), "enter's own line is told to him, as the command tells it");
    }

    @Test
    void everyOutcomeOfEntersPathTellsTheDoorOnce() throws IOException {
        String f = code("fight/FightFixtures.java");
        String path = body(f, "private String enterPath(Player p, boolean withDragon,");
        assertEquals(5, count(path, "return refused(done, "), "each early refusal tells the door");
        // RESTATED 2026-12-21 (the Eye brief, amendment 3, Q8 and Q1): two more refusals, each telling the door through
        // its helper, which is refused(done, ...) again.
        assertEquals(1, count(path, "return refusedDead(p, \"enter\", done);"));
        assertEquals(1, count(path, "return refusedHolderLost(p, \"enter\", done);"));
        assertEquals(1, count(path, "return join(p, a, f, done);"));
        // RESTATED 2026-12-18 (F10 part 3): the END world's check also carries withWaves; the same needle, one argument longer.
        // RESTATED 2026-12-21 (amendment 3, Q1): and the Rift's question, one argument longer again.
        assertEquals(1, count(path, "finishEndStart(who, f, w, withDragon, withWaves, mayStart, done)"),
                "the END world's check carries it");
        String join = body(f, "private String join(Player p, ArenaFight a, FightContent f,");
        int teleport = join.indexOf("p.teleportAsync(entry);");
        int entered = join.indexOf("done.accept(new Entry.Entered(a.fight().id(), entry.clone()));");
        assertTrue(teleport > 0 && entered > teleport, "Entered is told once he is sent: " + join);
        assertEquals(1, count(join, "return refused(done, \"Your way back could not be saved; not entering.\");"));
        String finish = body(f, "private void finishEndStart(UUID who, FightContent f, World w, boolean withDragon,");
        assertEquals(2, count(finish, "done.accept(new Entry.Refused("), "both of its refusals tell the door");
        assertEquals(1, count(finish, "join(p, a, f, done)"), "its arrival is join's");
    }

    @Test
    void anInstanceEndingByAnyRouteTellsTheWaypointsFirst() throws IOException {
        String forget = body(code("fight/FightFixtures.java"), "private void forget(FightInstance ended)");
        int told = forget.indexOf("this.ended.accept(ended.id());");
        int end = forget.indexOf("endArena(a, false);");
        assertTrue(told > 0 && end > told, "the Rift goes before anyone is moved or the world unloads: " + forget);
        assertTrue(code("fight/FightInstance.java").contains("onFinished.accept(this);"),
                "control: every finish reaches forget through onFinished");
    }

    @Test
    void theRiftSpendsItsUseOnlyWhenEnterTookHimIn() throws IOException {
        String rift = body(code("waypoint/WaypointService.java"),
                "private void completeRift(Player p, Waypoint w, Reserve.Held held)");
        int entered = rift.indexOf("case Arrival.Entered e -> {");
        int refused = rift.indexOf("case Arrival.Refused f ->");
        int confirm = rift.indexOf("book.confirm(held);");
        assertTrue(entered > 0 && confirm > entered && refused > confirm, "spent in the Entered arm only: " + rift);
        assertTrue(rift.substring(refused).contains("failed(p, held,"), "a refusal releases the held use");
        // RESTATED 2026-12-21 (the seat's Eye brief, piece 2, R5 and R7): the binding moved, word for word, into
        // bindArrival, which the channel's arrival and the Eye's pull both call; the channel's arm calls it before the use
        // is spent.
        int bind = rift.indexOf("bindArrival(w, e, p.getName(), \"CHANNEL\");");
        assertTrue(bind > entered && bind < confirm, "the first arrival binds, in the Entered arm, before the use is spent");
        assertTrue(body(code("waypoint/WaypointService.java"),
                "private void bindArrival(Waypoint w, Arrival.Entered e, String player, String via)")
                .contains("book.riftStarted(e.instance(), placeOf(e.at()))"),
                "the first arrival binds the instance and the place");
    }

    @Test
    void theDevCommandOpensARiftWithBothChoicesAndRemovesIt_oneAtATime() throws IOException {
        String cmd = code("fight/FightCommand.java");
        assertTrue(cmd.contains("Commands.literal(\"rift\").executes(ctx -> reply(ctx, devServer, p -> rifts.open(p, true)))"));
        assertTrue(cmd.contains("p -> rifts.open(p, false))))"), "nodragon");
        assertTrue(cmd.contains("Commands.literal(\"remove\").executes(ctx -> reply(ctx, devServer, rifts::remove))"));
        String open = body(code("waypoint/WaypointService.java"),
                "public String openRift(Player owner, boolean withDragon, boolean arenaBusy, boolean loaded)");
        int busy = open.indexOf("else if (arenaBusy)");
        int book = open.indexOf("book.openRift(owner.getUniqueId(), withDragon);");
        assertTrue(busy > 0 && book > busy, "refused while an arena runs or is prepared, before the book is asked");
        String plugin = code("RpgPlugin.java");
        assertTrue(plugin.contains("waypoints.openRift(caller, withDragon, fightFixtures.arenaBusy(), fightFixtures.loaded())"));
        assertTrue(plugin.contains("fightFixtures.bindRiftOpen(() -> waypoints.book().rift().isPresent());"));
        assertTrue(plugin.contains("fightFixtures.bindEnded(waypoints::instanceEnded);"));
        assertTrue(plugin.contains("fightFixtures.enterByRift(p, withDragon,"), "the door is enter's path");
    }

    @Test
    void arenaBusyIsARunningArenaOrAWorldBeingPrepared() throws IOException {
        assertTrue(body(code("fight/FightFixtures.java"), "public boolean arenaBusy()")
                .contains("return runningArena() != null || preparing != null;"));
    }
}
