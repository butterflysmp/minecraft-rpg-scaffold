package io.github.butterflysmp.rpg.paper.fight;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE FIGHT REFUSES A DEAD ENTRANT ON EVERY ROAD, AND ASKS THE RIFT'S HOLDER AT THE START (the seat's Eye brief, amendment
 * 3, Q8 and Q1, 2026-12-21). READ, paper-26.3.jar: {@code CraftEntity.teleport0} returns false for an entity that is not
 * alive, so a dead entrant was counted as entered and held an arena open with nobody in it.
 *
 * <p><b>THE LIVING ROAD DOES NOT CHANGE (Q8 c).</b> For each of the three methods, the body with exactly the new lines
 * taken out (or the one rewritten block put back) has the length and hash its base body had at {@code 0c57cf6f}, taken by
 * this same strip and body-finder (the scratch tool {@code BodyHash}, whose control read the LF blob and the CRLF working
 * copy alike). Anything else changed in them turns these red.
 */
class FightDeadEntrantTest {

    private static final Path P = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static String code(String file) throws IOException {
        return Files.readString(P.resolve(file), StandardCharsets.UTF_8).replace("\r\n", "\n")
                .replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    private static String body(String code, String header) {
        int at = code.indexOf(header);
        assertTrue(at >= 0, "not found: " + header);
        int open = code.indexOf('{', at);
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(open, i + 1);
        }
        throw new AssertionError("unbalanced: " + header);
    }

    private static String fixtures() throws IOException {
        return code("fight/FightFixtures.java");
    }

    /** The one place a new line sits, found exactly once. */
    private static String without(String body, String piece, String putBack) {
        int at = body.indexOf(piece);
        assertTrue(at >= 0, "not found: " + piece);
        assertEquals(-1, body.indexOf(piece, at + 1), "more than once: " + piece);
        return body.substring(0, at) + putBack + body.substring(at + piece.length());
    }

    private static void sameAsBase(String what, String b, int length, int hash) {
        assertEquals(length + " " + hash, b.length() + " " + b.hashCode(), what + " differs from its base beyond the new lines:\n" + b);
    }

    static final String DEAD_AT_CALL = "        if (p.isDead()) return refusedDead(p, \"enter\", done);\n";
    static final String HOLDER_AT_CALL = "            if (!mayStart.getAsBoolean()) return refusedHolderLost(p, \"enter\", done);\n";
    static final String SCHEDULED = "finishEndStart(who, f, w, withDragon, withWaves, mayStart, done)";
    static final String DEAD_AT_JOIN = "        if (p.isDead()) {\n            a.site().removeEntrant(p.getUniqueId());\n"
            + "            return refusedDead(p, \"join\", done);\n        }\n";
    // RESTATED 2026-12-23 (update 8, the fight's stats): join also begins his row in the fight's stats, as its log line is
    // written. That one line is taken out before the base is compared; the base's length and hash are unchanged. (The
    // space before the newline is where this test's strip took the line's comment.)
    static final String STATS_AT_JOIN = "        a.fight().noteEntered(p); \n";
    static final String START_NEW = "        boolean online = p != null && p.isOnline();\n"
            + "        Optional<String> no = io.github.butterflysmp.rpg.core.fight.EntrantCheck.refusedAtStart(online,\n"
            + "                online && p.isDead(), runningArena() != null, online && FightWorlds.isFightWorld(p.getWorld()),\n"
            + "                mayStart.getAsBoolean());\n"
            + "        if (no.isPresent()) {\n"
            + "            adapters.log().info(\"FIGHTWORLD prepared but unused name=\" + use.getName() + \" why=\" + no.get()\n"
            + "                    + \" (the player left, died or a fight began meanwhile, or the Rift's holder was lost)\");\n";
    static final String START_OLD = "        if (p == null || !p.isOnline() || runningArena() != null || FightWorlds.isFightWorld(p.getWorld())) {\n"
            + "            adapters.log().info(\"FIGHTWORLD prepared but unused name=\" + use.getName()\n"
            + "                    + \" (the player left or a fight began meanwhile)\");\n";

    /** Q8 a, the call: dead is refused before anything is created, reserved or scheduled; Q1: the holder before a world. */
    @Test
    void enterPathRefusesTheDeadAtTheCallAndAsksTheHolderBeforeAWorld() throws IOException {
        String path = body(fixtures(), "private String enterPath(Player p, boolean withDragon, boolean withWaves,\n"
                + "                             java.util.function.BooleanSupplier mayStart, java.util.function.Consumer<Entry> done)");
        int dead = path.indexOf(DEAD_AT_CALL);
        int holder = path.indexOf(HOLDER_AT_CALL);
        assertTrue(dead > path.indexOf("if (profiles.profile(p.getUniqueId()).isEmpty()) {"), "after the existing three");
        assertTrue(dead < path.indexOf("worlds.create(") && dead < path.indexOf("preparing = w;")
                && dead < path.indexOf("onGlobalLater(") && dead < path.indexOf("addEntrant("), "before anything is made");
        assertTrue(holder > path.indexOf("if (preparing != null) return refused(") && holder < path.indexOf("worlds.create("),
                "only a NEW arena asks the holder, before its world is made");
        String base = without(without(without(path, DEAD_AT_CALL, ""), HOLDER_AT_CALL, ""), SCHEDULED,
                "finishEndStart(who, f, w, withDragon, withWaves, done)");
        sameAsBase("enterPath", base, 1489, 1259634982);
    }

    /** Q8 a and Q1 at the END world's start: one decision with the offline refusal's own aftermath. */
    @Test
    void finishEndStartRefusesTheDeadAndAskstheHolderAsTheOfflineRefusalDoes() throws IOException {
        String finish = body(fixtures(), "private void finishEndStart(UUID who, FightContent f, World w, boolean withDragon, boolean withWaves,");
        int at = finish.indexOf(START_NEW);
        assertTrue(at >= 0, "the start's one decision, dead and the holder among its terms:\n" + finish);
        String after = finish.substring(at);
        assertTrue(after.startsWith(START_NEW + "            worlds.unloadAndDeleteNow(use, FightWorlds.folderOf(use));\n"
                + "            done.accept(new Entry.Refused(\"The fight's world was prepared but could not be used; try again.\"));\n"
                + "            return;\n        }\n        ArenaFight a = startArena(p, f, use, withDragon, withWaves);"),
                "the refusal's aftermath is the offline one's, and the start follows it with nothing between");
        sameAsBase("finishEndStart", without(finish, START_NEW, START_OLD), 1690, -2080066000);
    }

    /** Q8 a at join: before his way back is saved and before he is counted as entered; he is taken out again. */
    @Test
    void joinRefusesTheDeadBeforeHisWayBack() throws IOException {
        String join = body(fixtures(), "private String join(Player p, ArenaFight a, FightContent f, java.util.function.Consumer<Entry> done)");
        assertTrue(join.startsWith("{\n" + DEAD_AT_JOIN), "first");
        sameAsBase("join", without(without(join, DEAD_AT_JOIN, ""), STATS_AT_JOIN, ""), 1018, 1046352974);
    }

    /** Q8 b: no new word; each dead refusal tells the existing "could not be used" line, and logs why=dead. */
    @Test
    void theDeadRefusalTellsAnExistingLine() throws IOException {
        String f = fixtures();
        assertTrue(f.contains("static final String UNUSED = \"The fight's world was prepared but could not be used; try again.\";"));
        String dead = body(f, "private String refusedDead(Player p, String at, java.util.function.Consumer<Entry> done)");
        assertTrue(dead.contains("adapters.log().info(\"FIGHTWORLD refused player=\" + p.getName() + \" at=\" + at + \" why=dead\");"));
        assertTrue(dead.contains("return refused(done, UNUSED);"));
        String lost = body(f, "private String refusedHolderLost(Player p, String at, java.util.function.Consumer<Entry> done)");
        assertTrue(lost.contains("\" why=holder-lost\""));
        assertTrue(lost.contains("return refused(done, UNUSED);"));
    }

    /**
     * Q1 a and b: every door but the pull's first-capable call asks a question that is always true, so their behaviour is
     * unchanged; and when the holder's question fails, the door tells the entrant NOTHING (the pull tells RIFT_NOT_OPENED,
     * once). Control: the counter finds every door call in the file.
     */
    @Test
    void onlyThePullsFirstCallAsksTheHolderAndThenTheDoorIsQuiet() throws IOException {
        String w = code("waypoint/WaypointService.java");
        assertEquals(3, w.split("door\\.enter\\(", -1).length - 1, "control: the channel's, pullFirst's and pullOne's");
        assertEquals(2, w.split("door\\.enter\\(p, w\\.withDragon\\(\\), RiftDoor\\.ALWAYS, ", -1).length - 1, "the channel and pullOne");
        assertEquals(1, w.split("door\\.enter\\(p, w\\.withDragon\\(\\), watch::mayStart, ", -1).length - 1, "the pull's first-capable call");
        assertTrue(w.contains("java.util.function.BooleanSupplier ALWAYS = () -> true;"));
        String f = fixtures();
        assertTrue(f.contains("static final java.util.function.BooleanSupplier ALWAYS = () -> true;"));
        assertTrue(body(f, "private String enterPath(Player p, boolean withDragon, boolean withWaves, java.util.function.Consumer<Entry> done)")
                .contains("return enterPath(p, withDragon, withWaves, ALWAYS, done);"), "the dev commands' path: always true");
        String door = body(f, "public void enterByRift(Player p, boolean withDragon, java.util.function.BooleanSupplier mayStart,");
        assertTrue(door.contains("if (e instanceof Entry.Refused && !mayStart.getAsBoolean()) quiet[0] = true;\n"
                + "            if (!pending[0] && e instanceof Entry.Refused r && p.isOnline() && !quiet[0]) tell(p, r.line());\n"
                + "            done.accept(e);"), "quiet decided before the pull hears it");
        assertTrue(door.contains("if (!quiet[0]) tell(p, line);"));
        assertTrue(code("RpgPlugin.java").contains("waypoints.bindRiftDoor((p, withDragon, mayStart, done) -> fightFixtures.enterByRift(p, withDragon, mayStart, e -> done.accept("));
    }
}
