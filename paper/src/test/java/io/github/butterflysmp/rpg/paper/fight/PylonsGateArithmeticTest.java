package io.github.butterflysmp.rpg.paper.fight;

import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.core.waypoint.ChannelBook;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook;
import io.github.butterflysmp.rpg.paper.content.FightContent;
import io.github.butterflysmp.rpg.paper.content.FightLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-pylons: every BINDING figure EXECUTED, on the shipped classes and content and on the scenario's own literals and
 * waits (never typed from a table). In the fight package, so RF1's figures read the fight's own constants.
 */
class PylonsGateArithmeticTest {

    private static String yml() throws IOException {
        return Files.readString(Path.of("src", "main", "resources", "selftest", "GATE-pylons.yml"),
                StandardCharsets.UTF_8).replace("\r", "");
    }

    /** The waits of one row, in order. */
    private static List<Integer> waits(String row) throws IOException {
        List<Integer> out = new ArrayList<>();
        String at = null;
        for (String line : yml().split("\n")) {
            if (line.matches("^[A-Za-z0-9]+:$")) at = line.substring(0, line.length() - 1);
            if (row.equals(at) && line.startsWith("  - wait: ")) out.add(Integer.parseInt(line.substring(10).trim()));
        }
        return out;
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    // ---- SAFETY

    /** S-1, THE ONE WOUND: PY3's rpg damage 15, naked, at level 1: before=15.000 after=15.000, he reads 85/100. */
    @Test
    void safety_theOneWound_15() {
        List<HealthChange> changes = new ArrayList<>();
        CombatantStats stats = new CombatantStats(changes::add);
        UUID him = UUID.randomUUID();
        stats.register(him, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.damage(him, 15, him, true);
        assertEquals("before=15.000 after=15.000", "before=" + f(changes.getLast().beforeDefense()) + " after="
                + f(changes.getLast().amount()));
        assertEquals("85.000/100.000", f(stats.current(him)) + "/" + f(stats.max(him)));
    }

    @Test
    void safety_theSum_is15() throws IOException {
        String y = yml();
        assertEquals(1, y.split("\n  - cmd: \"rpg damage ", -1).length - 1, "one rpg damage COMMAND");
        assertTrue(y.contains("  - cmd: \"rpg damage 15\"\n"));
    }

    /**
     * RF1 IN THE FIGHT WORLD: NO STRIKE CAN FALL WHILE HE IS INSIDE. The shipped fight's strike interval (READ, AE3R2:
     * the first STRIKE at t=40) against his time inside: he arrives when the channel's 300 ticks and the END world's
     * check are done, and leaves in the tick the row's 320-tick wait ends. No dragon, no landing: nothing else deals
     * damage there (READ, the frozen arena gates; FightWorlds.create sets SPAWN_MOBS false).
     */
    @Test
    void rf1_noStrikeFallsWhileHeIsInside() throws IOException {
        // RESTATED 2026-12-18 (F10 part 3, part C, and amendment A6): the mob predicate was "id -> true", which now also
        // says the fodder mob 'enderman' is a loaded mob file, and the loader refuses that by name. It is now the shipped
        // mob files themselves, read from content/mobs (so it cannot drift from them).
        java.util.Set<String> shippedMobs = new java.util.HashSet<>();
        for (File m : java.util.Objects.requireNonNull(new File("src/main/resources/content/mobs")
                .listFiles((d, n) -> n.endsWith(".yml")))) {
            shippedMobs.add(m.getName().substring(0, m.getName().length() - ".yml".length()));
        }
        assertTrue(shippedMobs.contains("dark_mage") && !shippedMobs.contains("enderman"), "the mob files: " + shippedMobs);
        Map<String, FightContent> fights = new FightLoader(Logger.getAnonymousLogger(), shippedMobs::contains, s -> true)
                .loadAll(new File("src/main/resources/content/fights"));
        FightContent dragon = fights.get(FightFixtures.FIGHT_ID);
        long interval = dragon.settings().strikeIntervalTicks();
        assertEquals(40, interval);
        List<Integer> rf = waits("RF1");
        assertEquals(List.of(40, 3, 320, 60, 3), rf);
        int arriveAfterClick = ChannelBook.CHANNEL_TICKS + FightFixtures.END_CHECK_DELAY_TICKS;
        assertEquals(304, arriveAfterClick);
        int insideTicks = rf.get(2) - arriveAfterClick;
        assertEquals(16, insideTicks, "the fight's own ticks before his leave");
        assertTrue(insideTicks < interval, "no strike can fall: 16 < 40");
        assertTrue(rf.get(2) >= arriveAfterClick + 1, "he is inside before the reads");
    }

    // ---- the clocks each row binds

    /** PY2 and PY4: the channel completes 300 ticks after the click; the 305-tick wait reads after it. */
    @Test
    void py2Py4_theChannelEndsInsideTheWait() throws IOException {
        assertEquals(300, ChannelBook.CHANNEL_TICKS);
        for (String row : List.of("PY2", "PY4")) {
            List<Integer> w = waits(row);
            assertEquals(305, (int) w.getLast(), row);
            assertTrue(w.getLast() > ChannelBook.CHANNEL_TICKS, row);
        }
    }

    /** PY3: each cancel falls inside its channel (20 of 300 ticks in), read 3 ticks later. */
    @Test
    void py3_bothCancelsFallMidChannel() throws IOException {
        assertEquals(List.of(40, 3, 3, 3, 20, 3, 3, 20, 3), waits("PY3"));
        assertTrue(20 < ChannelBook.CHANNEL_TICKS);
        assertTrue(0.6 > ChannelBook.MOVE_LIMIT_BLOCKS, "the driven move is past the limit");
    }

    /** PY5: staged at 40 ticks left, gone at T+40; the 45-tick wait reads after it. */
    @Test
    void py5_theTimerFallsInsideTheWait() throws IOException {
        assertTrue(yml().contains("  - cmd: \"rpg waypoint ticks pylon 40\"\n  - wait: 45\n"));
        long[] now = {1000};
        WaypointBook timed = new WaypointBook(() -> now[0], c -> { });
        timed.placePylon(new UUID(0, 1), new WaypointBook.Place("world", 0, 64, 0));
        long id = timed.all().getFirst().id();
        timed.setTicksLeft(id, 40);
        for (now[0] = 1001; now[0] < 1040; now[0]++) timed.tick();
        assertTrue(timed.find(id).isPresent(), "standing at T+39");
        timed.tick();
        assertTrue(timed.find(id).isEmpty(), "gone at T+40, inside the 45");
    }

    /** PY1: 3 ticks after the placing, the probe reads 24000 - 3 left; 6 uses. */
    @Test
    void py1_theProbesFigures() throws IOException {
        assertEquals(List.of(40, 3, 3), waits("PY1"));
        assertEquals(23997, WaypointBook.LIFE_TICKS - 3);
        assertEquals(6, WaypointBook.USES);
        assertTrue(yml().contains("  - cmd: \"rpg mana set 37\"\n  - cmd: \"pylon place\"\n"),
                "staged and placed in one tick: no regeneration between");
    }

    /** THE GATE'S TOTAL TICKS: the sum of the scenario's waits, per row. */
    @Test
    void theTotalTicks_1457() throws IOException {
        int total = 0;
        Map<String, Integer> per = new LinkedHashMap<>();
        String row = null;
        for (String line : yml().split("\n")) {
            if (line.matches("^[A-Za-z0-9]+:$")) row = line.substring(0, line.length() - 1);
            if (line.startsWith("  - wait: ")) {
                int w = Integer.parseInt(line.substring(10).trim());
                total += w;
                per.merge(row, w, Integer::sum);
            }
        }
        assertEquals(1457, total);
        assertEquals(Map.of("setup", 40, "PY1", 46, "PY2", 354, "PY3", 98, "PY4", 354, "PY5", 88, "RF1", 426,
                "PY6", 51), per);
    }
}
