package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.fight.DecimalFraction;
import io.github.butterflysmp.rpg.core.fight.FodderSettings;
import io.github.butterflysmp.rpg.core.fight.WaveDirector;
import io.github.butterflysmp.rpg.core.fight.WaveGroup;
import io.github.butterflysmp.rpg.core.fight.WaveSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F10 PART 2 (the seat's brief W2, 2026-12-18): {@code waves:} and {@code fodder:} in {@code content/fights/}. The
 * shipped file's numbers, number by number; the five SEAT PLACEHOLDER groups by id, order, members and counts; the
 * fraction reaching core as exactly 1/4 through the real loader; the file's group order; a refusal per key, each read by
 * its message; and a director built from the SHIPPED settings, run end to end. The mob set and the good fixture are
 * {@link FightLoaderTest}'s.
 */
class FightWavesLoaderTest {

    @TempDir
    Path dir;

    private final List<String> lines = new ArrayList<>();
    private final Logger log = capturing();

    private static final File SHIPPED = new File("src/main/resources/content/fights");
    private static final String GOOD = FightLoaderTest.GOOD;

    private Logger capturing() {
        Logger l = Logger.getAnonymousLogger();
        l.setUseParentHandlers(false);
        l.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getLevel() + " " + r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return l;
    }

    private FightLoader loader() {
        return new FightLoader(log, FightLoaderTest.MOBS::contains, FightLoaderTest.SOUNDS::contains);
    }

    private FightContent.Waves shipped() {
        Map<String, FightContent> fights = loader().loadAll(SHIPPED);
        assertEquals(1, fights.size(), "the shipped directory loads one fight: " + lines);
        return fights.get("dragon").waves();
    }

    private Map<String, FightContent> load(String yaml) throws IOException {
        Files.writeString(dir.resolve("test.yml"), yaml, StandardCharsets.UTF_8);
        return loader().loadAll(new File(dir.toString()));
    }

    private FightContent.Waves good(String yaml) throws IOException {
        FightContent f = load(yaml).get("test");
        assertTrue(f != null, "loads: " + lines);
        return f.waves();
    }

    private void refusedNaming(String yaml, String... needles) throws IOException {
        assertNotEquals(GOOD, yaml, "the edit applied (the fixture changed)");
        lines.clear();
        Map<String, FightContent> fights = load(yaml);
        assertTrue(fights.isEmpty(), "refused: " + lines);
        assertEquals(1, lines.size(), lines.toString());
        assertTrue(lines.get(0).startsWith("WARNING Refusing fight 'test' in test.yml: "), lines.get(0));
        for (String n : needles) assertTrue(lines.get(0).contains(n), "names '" + n + "': " + lines.get(0));
    }

    private static List<WaveGroup.Member> members(Object... pairs) {
        List<WaveGroup.Member> out = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) out.add(new WaveGroup.Member((String) pairs[i], (Integer) pairs[i + 1]));
        return out;
    }

    // --- the shipped file ---------------------------------------------------------------------------------------------

    /** Every number of the shipped waves, one by one: Ben's 0.25, and the SEAT PLACEHOLDERS of 2026-12-18. */
    @Test
    void theShippedWavesLoadWithEveryNumber() {
        FightContent.Waves w = shipped();
        assertEquals(FightContent.WavesStart.FIRST_SLOW_CLOSE, w.start(), "SEAT PLACEHOLDER: the first slow close");
        // RESTATED 2026-12-21 (update 7, N): was 100, a SEAT PLACEHOLDER; Ben: "gear score 350", all of them.
        assertEquals(350, w.gearScore(), "Ben, 2026-12-21: 350, as the dragon's and the Mage's");
        WaveSettings s = w.settings();
        assertEquals(0.25, s.nextGroupAtFractionLeft(), 0.0, "Ben: \"say 25% of them left\"");
        assertEquals(24, s.maxAlive(), "SEAT PLACEHOLDER");
        assertEquals(40L, s.minTicksBetweenGroups(), "SEAT PLACEHOLDER");
        assertEquals(40.0, s.spawnRadiusBlocks(), 0.0, "SEAT PLACEHOLDER");
        assertEquals("enderman", s.fodderMobId(), "Ben: \"the enderman are now the main fodder enemy\"");
        assertEquals(new FodderSettings(100, 1, 12), w.fodder(), "SEAT PLACEHOLDERS: 100 ticks, 1 a spawn, one cap of 12");
    }

    /** The five SEAT PLACEHOLDER groups, by id, in the file's order, with every member and count, in order. */
    @Test
    void theShippedGroupsAreTheFivePlaceholdersInTheFilesOrder() {
        assertEquals(List.of(
                new WaveGroup("scouts", members("enderman", 3, "phage", 2)),
                new WaveGroup("bells", members("knell", 2, "enderman", 2)),
                new WaveGroup("wall", members("phalanx", 2, "phage", 2)),
                new WaveGroup("riders", members("skreel", 2, "enderman", 3)),
                new WaveGroup("host", members("knell", 1, "phalanx", 1, "skreel", 1, "phage", 2, "enderman", 2))),
                shipped().settings().groups());
    }

    /** Each shipped group is playable by the model: at least one counting member, and no more than the wave cap. */
    @Test
    void everyShippedGroupHasACountingMemberAndFitsTheWaveCap() {
        WaveSettings s = shipped().settings();
        List<Integer> counting = s.groups().stream().map(s::countingSize).toList();
        assertEquals(List.of(2, 2, 4, 2, 5), counting, "scouts, bells, wall, riders, host: the members that are not Endermen");
        for (int c : counting) assertTrue(c >= 1 && c <= s.maxAlive(), c + " within 1.." + s.maxAlive());
    }

    /** THE FRACTION, EXECUTED through the real loader on the shipped file: YAML's 0.25 is held by core as 1/4. */
    @Test
    void theShippedFractionReachesCoreAsExactlyOneQuarter() {
        assertEquals(new DecimalFraction(1, 4), shipped().settings().fractionLeft());
    }

    /**
     * A DIRECTOR BUILT FROM THE SHIPPED SETTINGS, run end to end with a seeded {@code Random}: every order is spawned; a
     * released group hands out every counting member (its Endermen only while under the one fodder cap); its counting
     * members are killed until the fraction releases the next; the next is rolled, never the same group twice running,
     * at least the gap later. Eight releases, so the trickle and the groups' Endermen meet the fodder cap.
     */
    @Test
    void aDirectorFromTheShippedSettingsRunsEightGroupsEndToEnd() {
        FightContent.Waves w = shipped();
        WaveSettings s = w.settings();
        Set<String> ids = new HashSet<>();
        for (WaveGroup g : s.groups()) ids.add(g.id());
        WaveDirector director = new WaveDirector(s, w.fodder(), new Random(20261218L));
        director.fightStarted(0);
        director.wavesStart(0);
        List<String> released = new ArrayList<>();
        List<Long> releaseTicks = new ArrayList<>();
        List<WaveDirector.Token> countingAlive = new ArrayList<>();
        int fodderOrders = 0;
        for (long tick = 1; tick <= 2000 && released.size() < 8; tick++) {
            List<WaveDirector.SpawnOrder> orders = director.tick(tick);
            String group = null;
            int counting = 0;
            int groupFodder = 0;
            for (WaveDirector.SpawnOrder o : orders) {
                assertTrue(director.spawned(o.token()), "every order is spawned: " + o);
                assertTrue(Math.hypot(o.dxBlocks(), o.dzBlocks()) <= s.spawnRadiusBlocks(), "inside the radius: " + o);
                if (o.kind() == WaveDirector.Kind.TRICKLE) {
                    assertEquals("enderman", o.mobId());
                    fodderOrders++;
                    continue;
                }
                group = o.groupId();
                if (s.counts(o.mobId())) {
                    counting++;
                    countingAlive.add(o.token());
                } else {
                    groupFodder++;
                    fodderOrders++;
                }
            }
            assertTrue(director.snapshot().fodderAlive() <= w.fodder().maxAliveAllFodder(), "the one fodder cap holds");
            if (group == null) continue;
            assertTrue(ids.contains(group), group);
            String id = group;
            WaveGroup g = s.groups().stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
            assertEquals(s.countingSize(g), counting, "every counting member of " + g.id() + " is ordered");
            assertTrue(groupFodder <= g.totalCount() - s.countingSize(g), "no more Endermen than the group holds");
            if (!released.isEmpty()) {
                assertNotEquals(released.getLast(), group, "never the same group twice running");
                assertTrue(tick - releaseTicks.getLast() >= s.minTicksBetweenGroups(), "the gap: " + tick);
            }
            assertTrue(director.snapshot().waveAlive() <= s.maxAlive(), "the wave cap holds");
            released.add(group);
            releaseTicks.add(tick);
            // Kill this group's counting members until the fraction releases the next, and not one more.
            int size = counting;
            while (!s.releasesNext(countingAlive.size(), size)) {
                assertTrue(director.died(countingAlive.removeFirst()));
            }
            assertEquals(countingAlive.size(), director.snapshot().countingAlive(), "the director agrees");
            // The leftovers (1 of a 4 or a 5 at 1/4; none of a 2) stay alive in the director and fill the wave cap.
            countingAlive.clear();
        }
        System.out.println("W2 DIRECTOR released=" + released + " at ticks=" + releaseTicks + " fodderOrders="
                + fodderOrders + " fodderAlive=" + director.snapshot().fodderAlive());
        assertEquals(8, released.size(), "eight groups released: " + released);
        assertEquals(w.fodder().maxAliveAllFodder(), director.snapshot().fodderAlive(),
                "the Endermen reached the one cap and stopped there (none ever dies here)");
    }

    // --- the file's own order -------------------------------------------------------------------------------------------

    /** The groups and their members arrive in the FILE'S order, on an order no sort produces, and on a second one. */
    @Test
    void theGroupsAndTheirMembersArriveInTheFilesOrder() throws IOException {
        WaveSettings s = good(GOOD).settings();
        assertEquals(List.of("zeta", "alpha", "mid"), s.groups().stream().map(WaveGroup::id).toList());
        assertEquals(members("knell", 2, "enderman", 1), s.groups().get(0).members());
        assertEquals(members("phalanx", 1, "skreel", 1), s.groups().get(2).members());
        String moved = GOOD.replace("    zeta: { knell: 2, enderman: 1 }\n", "")
                .replace("    mid: { phalanx: 1, skreel: 1 }\n", "    mid: { skreel: 1, phalanx: 1 }\n"
                        + "    zeta: { enderman: 1, knell: 2 }\n");
        lines.clear();
        WaveSettings t = good(moved).settings();
        assertEquals(List.of("alpha", "mid", "zeta"), t.groups().stream().map(WaveGroup::id).toList(), lines.toString());
        assertEquals(members("skreel", 1, "phalanx", 1), t.groups().get(1).members());
        assertEquals(members("enderman", 1, "knell", 2), t.groups().get(2).members());
    }

    /** Every value of the good fixture arrives as written; each differs from the shipped one. */
    @Test
    void theGoodFixturesWavesArriveAsWritten() throws IOException {
        FightContent.Waves w = good(GOOD);
        assertEquals(FightContent.WavesStart.FIGHT_START, w.start());
        assertEquals(150, w.gearScore());
        assertEquals(0.5, w.settings().nextGroupAtFractionLeft(), 0.0);
        assertEquals(new DecimalFraction(1, 2), w.settings().fractionLeft());
        assertEquals(9, w.settings().maxAlive());
        assertEquals(7L, w.settings().minTicksBetweenGroups());
        assertEquals(30.0, w.settings().spawnRadiusBlocks(), 0.0);
        assertEquals("enderman", w.settings().fodderMobId());
        assertEquals(new FodderSettings(60, 2, 5), w.fodder());
        // Update 7 (2026-12-21): the two new keys, each different from the shipped one.
        assertEquals(13, w.huntRecheckTicks());
        assertEquals(io.github.butterflysmp.rpg.core.fight.SpawnStage.FIRST, w.stageAtSpawn());
        assertEquals(30.0 + 48.0, w.followRangeBlocks(), 0.0, "the fixture's spawn radius plus its border");
    }

    // --- update 7 (the seat's brief W3, W5 and its ruling R2, 2026-12-21) ----------------------------------------------

    /** The shipped hunt: the re-check's SEAT PLACEHOLDER, Ben's "largest size", and the held range from the file. */
    @Test
    void theShippedHuntAndSpawnStageLoad() {
        FightContent.Waves w = shipped();
        assertEquals(20, w.huntRecheckTicks(), "SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN");
        assertEquals(io.github.butterflysmp.rpg.core.fight.SpawnStage.LAST, w.stageAtSpawn(),
                "Ben, 2026-12-21: \"Phages should spawn at their largest size\"");
    }

    /**
     * R2: the follow range a group body is given is DERIVED, the shipped spawn radius plus the shipped border, read from
     * the shipped file itself, never a literal and never a key.
     */
    @Test
    void theShippedFollowRangeIsTheSpawnRadiusPlusTheBorder() {
        Map<String, FightContent> fights = loader().loadAll(SHIPPED);
        FightContent f = fights.get("dragon");
        assertEquals(40.0, f.waves().settings().spawnRadiusBlocks(), 0.0);
        assertEquals(48.0, f.settings().borderRadiusBlocks(), 0.0);
        assertEquals(88.0, f.waves().followRangeBlocks(), 0.0);
        assertEquals(f.waves().settings().spawnRadiusBlocks() + f.settings().borderRadiusBlocks(),
                f.waves().followRangeBlocks(), 0.0);
    }

    /** The range moves with the border: a control that it is read, not fixed at 48. */
    @Test
    void theFollowRangeMovesWithTheBorder() throws IOException {
        String wider = GOOD.replace("border_radius_blocks: 48.0", "border_radius_blocks: 50.0");
        assertNotEquals(GOOD, wider);
        assertEquals(80.0, good(wider).followRangeBlocks(), 0.0);
        assertEquals(42.0, good(GOOD.replace("spawn_radius_blocks: 30.0", "spawn_radius_blocks: 12.5")
                .replace("border_radius_blocks: 48.0", "border_radius_blocks: 29.5")).followRangeBlocks(), 0.0);
    }

    @Test
    void aBadHuntRecheckIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("  hunt_recheck_ticks: 13\n", ""), "'hunt_recheck_ticks:'", "missing");
        refusedNaming(GOOD.replace("hunt_recheck_ticks: 13", "hunt_recheck_ticks: often"), "'hunt_recheck_ticks:'",
                "'often'");
        refusedNaming(GOOD.replace("hunt_recheck_ticks: 13", "hunt_recheck_ticks: 2.5"), "'hunt_recheck_ticks:'",
                "'2.5'");
        refusedNaming(GOOD.replace("hunt_recheck_ticks: 13", "hunt_recheck_ticks: 0"),
                "waves.hunt_recheck_ticks must be 1 or more, got 0");
        refusedNaming(GOOD.replace("hunt_recheck_ticks: 13", "hunt_recheck_ticks: -20"),
                "waves.hunt_recheck_ticks must be 1 or more, got -20");
        // The edge is legal.
        lines.clear();
        assertEquals(1, good(GOOD.replace("hunt_recheck_ticks: 13", "hunt_recheck_ticks: 1")).huntRecheckTicks(),
                lines.toString());
    }

    @Test
    void aBadStageAtSpawnIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("  stage_at_spawn: first\n", ""), "waves.stage_at_spawn must be 'first' or 'last'",
                "missing");
        refusedNaming(GOOD.replace("stage_at_spawn: first", "stage_at_spawn: largest"),
                "waves.stage_at_spawn must be 'first' or 'last', got 'largest'");
        refusedNaming(GOOD.replace("stage_at_spawn: first", "stage_at_spawn: LAST"),
                "waves.stage_at_spawn must be 'first' or 'last', got 'LAST'");
        refusedNaming(GOOD.replace("stage_at_spawn: first", "stage_at_spawn: 5"),
                "waves.stage_at_spawn must be 'first' or 'last', got '5'");
        lines.clear();
        assertEquals(io.github.butterflysmp.rpg.core.fight.SpawnStage.LAST,
                good(GOOD.replace("stage_at_spawn: first", "stage_at_spawn: last")).stageAtSpawn(), lines.toString());
    }

    // --- refusals, one per key ------------------------------------------------------------------------------------------

    @Test
    void aMissingWavesOrFodderSectionIsRefusedByName() throws IOException {
        refusedNaming(GOOD.substring(0, GOOD.indexOf("waves:\n")), "no 'waves:' section");
        refusedNaming(GOOD.substring(0, GOOD.indexOf("fodder:\n")), "no 'fodder:' section");
    }

    @Test
    void aBadStartIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("  start: fight_start\n", ""), "waves.start", "missing");
        refusedNaming(GOOD.replace("start: fight_start", "start: later"), "waves.start", "'later'");
        refusedNaming(GOOD.replace("start: fight_start", "start: 3"), "waves.start", "'3'");
    }

    @Test
    void aBadFractionIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("  next_group_at_fraction_left: 0.5\n", ""), "'next_group_at_fraction_left:'",
                "missing");
        refusedNaming(GOOD.replace("next_group_at_fraction_left: 0.5", "next_group_at_fraction_left: quarter"),
                "'next_group_at_fraction_left:'", "'quarter'");
        refusedNaming(GOOD.replace("next_group_at_fraction_left: 0.5", "next_group_at_fraction_left: 1.0"),
                "waves: nextGroupAtFractionLeft must lie strictly between 0 and 1: 1.0");
        refusedNaming(GOOD.replace("next_group_at_fraction_left: 0.5", "next_group_at_fraction_left: 0.0"),
                "waves: nextGroupAtFractionLeft must lie strictly between 0 and 1: 0.0");
        refusedNaming(GOOD.replace("next_group_at_fraction_left: 0.5", "next_group_at_fraction_left: 0.1234567891"),
                "waves: nextGroupAtFractionLeft must have at most 9 decimal places");
    }

    @Test
    void aBadMaxAliveIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("  max_alive: 9\n", ""), "'max_alive:'", "missing");
        refusedNaming(GOOD.replace("max_alive: 9", "max_alive: 9.5"), "'max_alive:'", "'9.5'");
        refusedNaming(GOOD.replace("max_alive: 9", "max_alive: 0"), "waves: maxAlive must be >= 1: 0");
        refusedNaming(GOOD.replace("max_alive: 9", "max_alive: 2"),
                "waves: wave group 'alpha' holds 3 counting members, more than maxAlive 2");
    }

    @Test
    void aBadGapIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("  min_ticks_between_groups: 7\n", ""), "'min_ticks_between_groups:'", "missing");
        refusedNaming(GOOD.replace("min_ticks_between_groups: 7", "min_ticks_between_groups: soon"),
                "'min_ticks_between_groups:'", "'soon'");
        refusedNaming(GOOD.replace("min_ticks_between_groups: 7", "min_ticks_between_groups: -1"),
                "waves: minTicksBetweenGroups must be >= 0: -1");
    }

    @Test
    void aBadRadiusIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("  spawn_radius_blocks: 30.0\n", ""), "'spawn_radius_blocks:'", "missing");
        refusedNaming(GOOD.replace("spawn_radius_blocks: 30.0", "spawn_radius_blocks: far"), "'spawn_radius_blocks:'",
                "'far'");
        refusedNaming(GOOD.replace("spawn_radius_blocks: 30.0", "spawn_radius_blocks: 0.0"),
                "waves: spawnRadiusBlocks must be finite and > 0: 0.0");
    }

    @Test
    void aBadGearScoreIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("  gear_score: 150\n", ""), "'gear_score:'", "missing");
        refusedNaming(GOOD.replace("gear_score: 150", "gear_score: high"), "'gear_score:'", "'high'");
        refusedNaming(GOOD.replace("gear_score: 150", "gear_score: 0"), "waves.gear_score must be 1 to 500, got 0");
        refusedNaming(GOOD.replace("gear_score: 150", "gear_score: 501"), "waves.gear_score must be 1 to 500, got 501");
        // The edges are legal (a control that the range is MobGearScore's, inclusive).
        lines.clear();
        assertEquals(1, good(GOOD.replace("gear_score: 150", "gear_score: 1")).gearScore(), lines.toString());
        assertEquals(500, good(GOOD.replace("gear_score: 150", "gear_score: 500")).gearScore(), lines.toString());
    }

    /**
     * THE FODDER MOB IS A LIVING VANILLA TYPE, never a mob file: {@code knell} is a loaded mob file here and is still
     * refused, {@code arrow} is a type but not living, {@code player} is refused as {@code /rpg spawn} refuses it.
     */
    @Test
    void aFodderMobThatIsNoLivingVanillaTypeIsRefused() throws IOException {
        refusedNaming(GOOD.replace("  fodder_mob: enderman\n", ""), "waves has no 'fodder_mob:'");
        refusedNaming(GOOD.replace("fodder_mob: enderman", "fodder_mob: endermann"),
                "waves.fodder_mob 'endermann' names no living vanilla entity type");
        refusedNaming(GOOD.replace("fodder_mob: enderman", "fodder_mob: knell"),
                "waves.fodder_mob 'knell' names no living vanilla entity type");
        refusedNaming(GOOD.replace("fodder_mob: enderman", "fodder_mob: arrow"),
                "waves.fodder_mob 'arrow' names no living vanilla entity type");
        refusedNaming(GOOD.replace("fodder_mob: enderman", "fodder_mob: player"),
                "waves.fodder_mob 'player' names no living vanilla entity type");
    }

    /** The vanilla set is not blind: it holds the living types the content uses, and not the ones above. */
    @Test
    void theLivingVanillaSetHoldsEndermanAndNotArrowOrPlayer() {
        assertTrue(FightLoader.LIVING_VANILLA_TYPES.contains("enderman"));
        assertTrue(FightLoader.LIVING_VANILLA_TYPES.contains("zombie"));
        assertFalse(FightLoader.LIVING_VANILLA_TYPES.contains("arrow"));
        assertFalse(FightLoader.LIVING_VANILLA_TYPES.contains("player"));
        assertFalse(FightLoader.LIVING_VANILLA_TYPES.contains("knell"));
    }

    /** Another living vanilla type is a legal fodder mob, and then the Enderman in a group is an unknown member. */
    @Test
    void anotherVanillaFodderMobLoadsAndMovesWhichMemberIsKnown() throws IOException {
        lines.clear();
        assertEquals("zombie", good(GOOD.replace("fodder_mob: enderman", "fodder_mob: zombie")
                .replace("enderman: 1", "zombie: 1")).settings().fodderMobId(), lines.toString());
        refusedNaming(GOOD.replace("fodder_mob: enderman", "fodder_mob: zombie"),
                "waves.groups.zeta names 'enderman', which is neither a loaded mob file (content/mobs/) nor the"
                        + " fodder_mob 'zombie'");
    }

    @Test
    void aBadGroupsSectionIsRefusedByName() throws IOException {
        String noGroups = GOOD.substring(0, GOOD.indexOf("  groups:\n")) + GOOD.substring(GOOD.indexOf("fodder:\n"));
        refusedNaming(noGroups, "no 'groups:' section");
        refusedNaming(noGroups.replace("fodder:\n", "  groups: three\nfodder:\n"), "no 'groups:' section",
                "it is a scalar");
        refusedNaming(noGroups.replace("fodder:\n", "  groups: {}\nfodder:\n"),
                "waves: groups must hold at least one wave group");
    }

    @Test
    void aBadGroupIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("alpha: { phage: 3 }", "alpha: phage"), "waves.groups.alpha needs its members",
                "'phage'");
        refusedNaming(GOOD.replace("alpha: { phage: 3 }", "alpha: {}"), "waves.groups: wave group 'alpha' has no members");
        refusedNaming(GOOD.replace("alpha: { phage: 3 }", "alpha: { enderman: 3 }"),
                "waves: wave group 'alpha' has no member that counts toward nextGroupAtFractionLeft");
    }

    /** A member naming no mob file and not the fodder mob refuses the file: a vanilla type that is not the fodder too. */
    @Test
    void aGroupNamingAnUnknownMobIsRefused() throws IOException {
        refusedNaming(GOOD.replace("alpha: { phage: 3 }", "alpha: { wyvern: 3 }"),
                "waves.groups.alpha names 'wyvern', which is neither a loaded mob file (content/mobs/) nor the"
                        + " fodder_mob 'enderman'");
        refusedNaming(GOOD.replace("alpha: { phage: 3 }", "alpha: { zombie: 3 }"),
                "waves.groups.alpha names 'zombie', which is neither a loaded mob file");
    }

    @Test
    void aBadMemberCountIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("alpha: { phage: 3 }", "alpha: { phage: three }"),
                "waves.groups.alpha.phage must be a whole number, got 'three'");
        refusedNaming(GOOD.replace("alpha: { phage: 3 }", "alpha: { phage: 1.5 }"),
                "waves.groups.alpha.phage must be a whole number, got '1.5'");
        refusedNaming(GOOD.replace("alpha: { phage: 3 }", "alpha: { phage: 0 }"),
                "waves.groups.alpha: a wave member's count must be >= 1: 0 (mobId phage)");
    }

    @Test
    void aBadTrickleIntervalIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("  trickle_interval_ticks: 60\n", ""), "fodder needs a whole number",
                "'trickle_interval_ticks:'", "missing");
        refusedNaming(GOOD.replace("trickle_interval_ticks: 60", "trickle_interval_ticks: often"),
                "'trickle_interval_ticks:'", "'often'");
        refusedNaming(GOOD.replace("trickle_interval_ticks: 60", "trickle_interval_ticks: 0"),
                "fodder: trickleIntervalTicks must be >= 1: 0");
    }

    @Test
    void aBadTricklePerSpawnIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("  trickle_per_spawn: 2\n", ""), "'trickle_per_spawn:'", "missing");
        refusedNaming(GOOD.replace("trickle_per_spawn: 2", "trickle_per_spawn: one"), "'trickle_per_spawn:'", "'one'");
        refusedNaming(GOOD.replace("trickle_per_spawn: 2", "trickle_per_spawn: 0"),
                "fodder: tricklePerSpawn must be >= 1: 0");
    }

    @Test
    void aBadFodderCapIsRefusedByName() throws IOException {
        refusedNaming(GOOD.replace("  max_alive_all_fodder: 5\n", ""), "'max_alive_all_fodder:'", "missing");
        refusedNaming(GOOD.replace("max_alive_all_fodder: 5", "max_alive_all_fodder: many"), "'max_alive_all_fodder:'",
                "'many'");
        refusedNaming(GOOD.replace("max_alive_all_fodder: 5", "max_alive_all_fodder: 0"),
                "fodder: maxAliveAllFodder must be >= 1: 0");
    }
}
