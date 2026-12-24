package io.github.butterflysmp.rpg.paper.hud;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE COOLDOWN LINES' WIRING, READ FROM SOURCE (the cooldown-lines brief, the seat, 2026-12-12, L6's last sentence): the
 * places a live player and a live scheduler are needed to execute. Each is UNREAD in play until the gate. The decisions
 * they wire are executed elsewhere: core's CooldownLineTest (the hold, the live text, the release) and WeaponRefusalWordsTest,
 * paper's WeaponCooldownNoticeTest and ActionBarNoticesTest (the real notices through the real door).
 */
class CooldownLineWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The file's code: whole-line comments dropped, every run of whitespace one space. */
    private static String code(String file) throws IOException {
        return String.join(" ", Files.readAllLines(PAPER.resolve(file), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .toList()).replaceAll("\\s+", " ");
    }

    private static int count(String haystack, String needle) {
        return haystack.split(Pattern.quote(needle), -1).length - 1;
    }

    /** The text of a method, from its signature to the next method's javadoc or the class's end. */
    private static String body(String code, String signature) {
        int at = code.indexOf(signature);
        assertTrue(at >= 0, "found: " + signature);
        int end = code.indexOf(" private ", at + signature.length());
        int pub = code.indexOf(" public ", at + signature.length());
        if (end < 0 || (pub >= 0 && pub < end)) end = pub;
        return end < 0 ? code.substring(at) : code.substring(at, end);
    }

    /** L3: every result WeaponFire produces for a pressed trigger passes the one seam, on all three of its paths. */
    @Test
    void l3_everyWeaponTriggerResultPassesTheCooldownLineSeam() throws IOException {
        String fire = code("weapon/WeaponFire.java");
        // RESTATED 2026-12-24 (u8/l-gunslinger): the ordinary cast's charge now ends "pressBehaviours, shotRate)"; still three.
        assertEquals(1, count(fire, "weaponService.fire(caster, binding.get(), aim, pressBehaviours, shotRate)"),
                "CONTROL: every other cast's charge");
        assertEquals(2, count(fire, "weaponService.fire(caster, binding.get(), aim, pressBehaviours)"),
                "CONTROL: the summon's and the direct summon's charge");
        assertEquals(3, count(fire, "told(player, binding.get(),"), "each wrapped by the seam");
        int from = 0;
        for (int i = 0; i < 3; i++) {
            int seam = fire.indexOf("told(player, binding.get(),", from);
            int charge = fire.indexOf("weaponService.fire(caster, binding.get(), aim, pressBehaviours", seam);
            assertTrue(charge > seam && !fire.substring(seam, charge).contains(";"),
                    "the charge sits inside the seam's call, path " + i);
            from = charge + 1;
        }
        String told = body(fire, "private static Optional<CastResult> told(");
        // Update 3, PR "B" (2026-12-17): the seam now carries the press's held answer, so the needle names it.
        assertTrue(told.contains("WeaponCooldownNotice.onCooldown(player, binding, r, cooldowns, adapters.notices(), held)"), told);
    }

    /**
     * A HELD PRESS (update 3, PR "B", the seat's R3, 2026-12-17): every press is recorded ONCE, at the input counter that
     * every bound press passes before any gate, and its answer reaches every one of the seam's three calls.
     */
    @Test
    void heldPress_everyPressIsRecordedAtTheInputCounter_andItsAnswerReachesTheSeam() throws IOException {
        String fire = code("weapon/WeaponFire.java");
        String press = "boolean pressHeld = io.github.butterflysmp.rpg.core.hud.HeldPress.press(cooldowns, player.getUniqueId());";
        assertEquals(1, count(fire, "HeldPress.press("), "recorded in one place");
        String input = "cadence.record(player.getUniqueId(), input, FireCadence.Kind.INPUT, weapon.id());";
        assertEquals(1, count(fire, input), "CONTROL: the one input counter");
        int at = fire.indexOf(input) + input.length();
        assertTrue(fire.startsWith(" " + press, at), "the very next statement after the input counter: "
                + fire.substring(at, Math.min(fire.length(), at + 200)));
        assertTrue(fire.indexOf(press) < fire.indexOf("WeaponDurability.isBroken("), "before the broken gate");
        assertEquals(3, count(fire, "cooldowns, adapters, pressHeld)"), "each of the seam's three calls passes it");
        assertTrue(body(fire, "private static Optional<CastResult> told(").contains(
                "CooldownTracker cooldowns, AdapterContext adapters, boolean held)"));
    }

    /** L2: the live refresh draws the line while it holds, and the stats line THE MOMENT it ends. */
    @Test
    void l2_theLiveRefreshDrawsTheLine_andTheStatsLineAtOnceWhenItEnds() throws IOException {
        String bar = code("hud/StatsBarSystem.java");
        String start = body(bar, "public void startLive(Player player) {");
        assertTrue(start.contains("RepeatingTask.start(target, CooldownLine.REFRESH_TICKS, \"cooldown-line\","), start);
        assertTrue(start.contains("if (existing != null && existing.isRunning()) return;"), "one refresh per player: " + start);
        String once = body(bar, "boolean refreshOnce(Player player) {");
        assertTrue(once.contains("holds.refresh(player.getUniqueId(), tick)"), once);
        assertTrue(once.contains("if (step.isEmpty()) return false;"), "a fixed notice or none: the task ends, sends nothing");
        int held = once.indexOf("case ActionBarHolds.Beat.Held<Component> line -> {");
        int released = once.indexOf("case ActionBarHolds.Beat.Released<Component> ended -> {");
        assertTrue(held > 0 && released > held, once);
        assertTrue(once.substring(held, released).contains("player.sendActionBar(line.message()); return true;"),
                "the line drawn at this tick, and the task goes on");
        String end = once.substring(released);
        assertTrue(end.contains("drawStats(player); return false;"), "THE STATS LINE AT ONCE when the line ends: " + end);
        assertEquals(1, count(bar, "player.sendActionBar(StatsBarText.of("), "the stats line is drawn in one place");
        assertTrue(body(bar, "private void drawStats(Player player) {").contains("player.sendActionBar(StatsBarText.of("));
        String beat = body(bar, "private void start(Player player) {");
        assertTrue(beat.contains("drawStats(player); return true;"), "the 10-tick beat draws through the same method");
        assertTrue(body(bar, "public void onQuit(UUID playerId) {").contains("TaskHandle refresh = live.remove(playerId);"
                + " if (refresh != null) refresh.cancel();"), "a quit ends the refresh");
    }

    /** L2: the door hands a cooldown line to the stats bar's live refresh, bound once in the plugin. */
    @Test
    void l2_theDoorsLiveRefreshIsTheStatsBars() throws IOException {
        assertEquals(1, count(code("RpgPlugin.java"), "adapters.notices().bindLive(statsBar::startLive);"));
        String door = body(code("hud/ActionBarNotices.java"), "public ActionBarHolds.Hold<Component> countdown(");
        assertTrue(door.contains("player.sendActionBar(hold.message()); live.accept(player);"), "sent at once, then refreshed");
    }

    /** L1: the Stone's line and the reload line are cooldown lines; the Stone reads its remainder under the cast's key. */
    @Test
    void l1_theStoneAndTheReloadLinesAreCooldownLines() throws IOException {
        assertTrue(code("build/StoneCaster.java").contains(
                "StoneNotice.onCooldown(player, cooldowns, adapters.notices(), displayName(abilityId.get()), abilityId.get());"));
        assertTrue(body(code("build/StoneNotice.java"), "public static void onCooldown(").contains("bar.countdown(player, \"stone_cooldown\","));
        assertTrue(body(code("weapon/QuiverNotice.java"), "public static void reloading(").contains("bar.countdown(player, \"quiver_reloading\","));
        // Every main file of the plugin walked: exactly three notices start a counting line, one each (L1).
        java.util.Map<String, Integer> found = new java.util.TreeMap<>();
        try (var files = Files.walk(PAPER)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                int n = count(code(PAPER.relativize(p).toString()), ".countdown(player,");
                if (n > 0) found.put(p.getFileName().toString(), n);
            }
        }
        assertEquals(java.util.Map.of("QuiverNotice.java", 1, "StoneNotice.java", 1, "WeaponCooldownNotice.java", 1), found,
                "three cooldown lines, and no other notice counts down (L1)");
    }
}
