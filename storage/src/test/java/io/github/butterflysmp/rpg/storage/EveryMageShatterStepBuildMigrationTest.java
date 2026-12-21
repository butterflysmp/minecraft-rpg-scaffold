package io.github.butterflysmp.rpg.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Update 7 (2026-12-21; Ben: "Shatter step should be available on all mage elements"; and for saved builds, his dialog
 * answer "Swap in Shatter Step (Recommended)"): the v4 -&gt; v5 build step, the seat's M1 and M3. In a saved MAGE loadout of
 * element water, nature, undead, void or wither, an Active slot naming that cell's {@code placeholder_active_a_<element>}
 * (which left the cell's pool, Shatter Step taking its place) becomes {@code shatter_step}, in the same slot. Nothing else in
 * the build moves: the other Active, the ultimate, the aspects, the fragments, every other cell and every other class. The
 * walk over the five elements from the SHIPPED pools is {@code MageShatterStepContentTest} (paper), which this module cannot
 * load; here the rule is pinned cell by cell.
 */
class EveryMageShatterStepBuildMigrationTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-00000000000e");

    private static CellLoadout mage(String element, String left, String right) {
        return new CellLoadout("mage", element, "placeholder_ultimate_" + element, Arrays.asList(left, right),
                Arrays.asList("second_step", null), Arrays.asList("fragment_keen", null, "fragment_ward", null));
    }

    @Test
    void theFiveElementsAreTheNonFireMages() {
        assertEquals(Set.of("water", "nature", "undead", "void", "wither"), BuildMigrations.MAGES_GAINING_SHATTER_STEP);
        assertEquals("placeholder_active_a_water", BuildMigrations.removedMagePlaceholder("water"));
    }

    @Test
    void theWaterMagesPlaceholderOnTheLeftBecomesShatterStep_andNothingElseMoves() {
        PlayerBuild v4 = new PlayerBuild(4, PLAYER, List.of(mage("water", "placeholder_active_a_water", "placeholder_active_b_water")));
        PlayerBuild migrated = BuildMigrations.migrate(v4);
        assertEquals(5, migrated.schemaVersion());
        CellLoadout water = migrated.loadout("mage", "water").orElseThrow();
        assertEquals(Arrays.asList("shatter_step", "placeholder_active_b_water"), water.actives(), "the same slot, the right untouched");
        CellLoadout before = v4.loadout("mage", "water").orElseThrow();
        assertEquals(before.ultimate(), water.ultimate());
        assertEquals(before.aspects(), water.aspects());
        assertEquals(before.fragments(), water.fragments());
    }

    @Test
    void thePlaceholderSavedOnTheRightBecomesShatterStepOnTheRight() {
        PlayerBuild v4 = new PlayerBuild(4, PLAYER, List.of(mage("water", "placeholder_active_b_water", "placeholder_active_a_water")));
        assertEquals(Arrays.asList("placeholder_active_b_water", "shatter_step"),
                BuildMigrations.migrate(v4).loadout("mage", "water").orElseThrow().actives());
    }

    /** Each of the five, walked from the step's own set; the shipped pools' walk is the paper test's. */
    @Test
    void everyOneOfTheFiveIsCarried() {
        for (String e : BuildMigrations.MAGES_GAINING_SHATTER_STEP) {
            PlayerBuild v4 = new PlayerBuild(4, PLAYER, List.of(mage(e, "placeholder_active_a_" + e, null)));
            assertEquals(Arrays.asList("shatter_step", null),
                    BuildMigrations.migrate(v4).loadout("mage", e).orElseThrow().actives(), e);
        }
    }

    /** The same id in a Melee, Ranger or Summoner water cell stays: those cells still list it. */
    @Test
    void anotherClassKeepsThePlaceholder() {
        List<CellLoadout> cells = List.of(
                new CellLoadout("melee", "water", null, Arrays.asList("sunder", "placeholder_active_a_water"), null, null),
                new CellLoadout("ranger", "water", null, Arrays.asList("placeholder_active_a_water", "recall"), null, null),
                new CellLoadout("summoner", "water", null, Arrays.asList("placeholder_active_a_water", "placeholder_active_b_water"), null, null));
        PlayerBuild migrated = BuildMigrations.migrate(new PlayerBuild(4, PLAYER, cells));
        assertEquals(cells, migrated.cells());
    }

    /** A Fire Mage is untouched, even one naming placeholder_active_a_fire (a hand edit: the Summoner's, never the Mage's). */
    @Test
    void theFireMageIsUntouched() {
        CellLoadout fire = new CellLoadout("mage", "fire", "smolder", Arrays.asList("placeholder_active_a_fire", "purify"),
                Arrays.asList("second_step", null), Arrays.asList("fragment_ember_step", null, null, null));
        assertEquals(List.of(fire), BuildMigrations.migrate(new PlayerBuild(4, PLAYER, List.of(fire))).cells());
    }

    /** Only the cell's OWN element's placeholder: a Water Mage naming the void one (a hand edit) keeps it. */
    @Test
    void anotherElementsPlaceholderIsNotCarried() {
        PlayerBuild v4 = new PlayerBuild(4, PLAYER, List.of(mage("water", "placeholder_active_a_void", null)));
        assertEquals(Arrays.asList("placeholder_active_a_void", null),
                BuildMigrations.migrate(v4).loadout("mage", "water").orElseThrow().actives());
    }

    /**
     * NO TWO SHATTER STEPS. A hand-edited v4 file holding Shatter Step AND the placeholder (no shipped pool offered both)
     * ends with Shatter Step once, in its first slot, and the other slot EMPTY: CellLoadout's duplicate rule.
     */
    @Test
    void aCarryThatWouldDuplicateLeavesTheSecondSlotEmpty() {
        PlayerBuild v4 = new PlayerBuild(4, PLAYER, List.of(mage("void", "shatter_step", "placeholder_active_a_void")));
        assertEquals(Arrays.asList("shatter_step", null),
                BuildMigrations.migrate(v4).loadout("mage", "void").orElseThrow().actives());
    }

    /** The same placeholder twice in a FILE never reaches the step: the loader keeps the first and blanks the second. */
    @Test
    void thePlaceholderTwiceInAFileIsCarriedOnce(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve(PLAYER + ".json"), """
                {"schemaVersion": 4, "playerId": "%s", "cells": [
                  {"classId": "mage", "elementId": "nature",
                   "actives": ["placeholder_active_a_nature", "placeholder_active_a_nature"]}
                ]}""".formatted(PLAYER));
        PlayerBuild loaded = new FileBuildRepository(dir, Runnable::run).load(PLAYER).join().orElseThrow();
        assertEquals(5, loaded.schemaVersion());
        assertEquals(Arrays.asList("shatter_step", null), loaded.loadout("mage", "nature").orElseThrow().actives());
    }

    /** ONCE: a v5 build run through again is unchanged, even one that names the placeholder (a hand edit). */
    @Test
    void theStepRunsOnceByTheStamp() {
        PlayerBuild atFive = new PlayerBuild(5, PLAYER, List.of(mage("wither", "placeholder_active_a_wither", null)));
        assertEquals(atFive, BuildMigrations.migrate(atFive));
        PlayerBuild first = BuildMigrations.migrate(new PlayerBuild(4, PLAYER, List.of(mage("wither", "placeholder_active_a_wither", null))));
        assertEquals(first, BuildMigrations.migrate(first), "migrating the migrated build changes nothing");
    }

    /** A v3 file runs both steps in order: the Fire Mage's Solar Lance emptied (v4), the Undead Mage's placeholder carried (v5). */
    @Test
    void aV3BuildRunsBothSteps() {
        PlayerBuild v3 = new PlayerBuild(3, PLAYER, List.of(
                new CellLoadout("mage", "fire", null, Arrays.asList("shatter_step", "solar_lance"), null, null),
                mage("undead", "placeholder_active_b_undead", "placeholder_active_a_undead")));
        PlayerBuild migrated = BuildMigrations.migrate(v3);
        assertEquals(5, migrated.schemaVersion());
        assertEquals(Arrays.asList("shatter_step", null), migrated.loadout("mage", "fire").orElseThrow().actives());
        assertEquals(Arrays.asList("placeholder_active_b_undead", "shatter_step"),
                migrated.loadout("mage", "undead").orElseThrow().actives());
    }

    /** Through the real file store: a v4 file on disk loads carried, at 5. */
    @Test
    void aV4FileOnDiskLoadsCarried(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve(PLAYER + ".json"), """
                {"schemaVersion": 4, "playerId": "%s", "cells": [
                  {"classId": "mage", "elementId": "water", "actives": ["placeholder_active_a_water", "placeholder_active_b_water"]},
                  {"classId": "ranger", "elementId": "water", "actives": ["placeholder_active_a_water", "recall"]}
                ]}""".formatted(PLAYER));
        PlayerBuild loaded = new FileBuildRepository(dir, Runnable::run).load(PLAYER).join().orElseThrow();
        assertEquals(5, loaded.schemaVersion());
        assertEquals(Arrays.asList("shatter_step", "placeholder_active_b_water"), loaded.loadout("mage", "water").orElseThrow().actives());
        assertEquals(Arrays.asList("placeholder_active_a_water", "recall"), loaded.loadout("ranger", "water").orElseThrow().actives());
    }
}
