package io.github.butterflysmp.rpg.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Update 6, piece two (the seat's S1 and S5, 2026-12-20): the v2 -&gt; v3 build step. Ember Step became Shatter Step and its
 * id moved with it, so every saved Active naming {@code ember_step} is carried to {@code shatter_step} in the same slot (a
 * player who had Ember Step equipped has Shatter Step equipped); Cinder Wake was removed, so every saved Aspect slot naming
 * {@code cinder_wake} is EMPTIED. Nothing else in the file moves, and the step runs once, by the stamp.
 */
// RESTATED 2026-12-20 (Purify, update 6 piece three): migrate() now also runs the v3 -> v4 step, which empties the Fire
// Mage's solar_grenade, solar_lance and lingering_sun. So every expectation below reads schema 4, and the slots those ids
// held read empty; what this file pins about the v2 -> v3 step (the carry and the emptying of cinder_wake) is unchanged.
class ShatterStepBuildMigrationTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-00000000000c");

    private static PlayerBuild v2() {
        return new PlayerBuild(2, PLAYER, List.of(
                new CellLoadout("mage", "fire", "smolder", Arrays.asList("ember_step", "solar_grenade"),
                        Arrays.asList("cinder_wake", "lingering_sun"), Arrays.asList("fragment_keen", null, null, null)),
                new CellLoadout("ranger", "fire", null, Arrays.asList("solar_lance", null),
                        Arrays.asList("searing_lance", null), null)));
    }

    @Test
    void emberStepIsCarriedToShatterStep_andCinderWakeIsEmptied() {
        PlayerBuild migrated = BuildMigrations.migrate(v2());
        assertEquals(5, migrated.schemaVersion());   // 2026-12-21 (Update 7, Shatter Step on every Mage): the v4 -> v5 step runs on; was 4
        CellLoadout mage = migrated.loadout("mage", "fire").orElseThrow();
        assertEquals(Arrays.asList("shatter_step", null), mage.actives(), "the same slot, the new id");
        assertEquals(Arrays.asList(null, null), mage.aspects(), "Cinder Wake's slot is empty");
        assertEquals("smolder", mage.ultimate());
        assertEquals(Arrays.asList("fragment_keen", null, null, null), mage.fragments());
        assertEquals(v2().loadout("ranger", "fire"), migrated.loadout("ranger", "fire"), "another cell is untouched");
    }

    /** Either slot: Ember Step saved on the right is carried on the right. */
    @Test
    void emberStepOnTheRightStaysOnTheRight() {
        PlayerBuild right = new PlayerBuild(2, PLAYER, List.of(new CellLoadout("mage", "fire", null,
                Arrays.asList("solar_lance", "ember_step"), Arrays.asList("lingering_sun", "cinder_wake"), null)));
        CellLoadout mage = BuildMigrations.migrate(right).loadout("mage", "fire").orElseThrow();
        assertEquals(Arrays.asList(null, "shatter_step"), mage.actives());
        assertEquals(Arrays.asList(null, null), mage.aspects());
    }

    /** ONCE: a file already at 3 is not touched by the step (even one that somehow names the old ids: a hand edit). */
    @Test
    void theStepRunsOnceByTheStamp() {
        PlayerBuild atThree = new PlayerBuild(3, PLAYER, v2().cells());
        CellLoadout mage = BuildMigrations.migrate(atThree).loadout("mage", "fire").orElseThrow();
        assertEquals("ember_step", mage.actives().get(0), "the v2 -> v3 carry did not run again");
        assertEquals("cinder_wake", mage.aspects().get(0), "nor its emptying");
    }

    /** A v1 file runs both steps: its Kinetic cells dropped, then its Ember Step carried. */
    @Test
    void aV1FileRunsBothSteps() {
        PlayerBuild v1 = new PlayerBuild(1, PLAYER, List.of(
                new CellLoadout("mage", "kinetic", null, Arrays.asList("placeholder_active_a_kinetic", null), null, null),
                new CellLoadout("mage", "fire", null, Arrays.asList("ember_step", null), null, null)));
        PlayerBuild migrated = BuildMigrations.migrate(v1);
        assertEquals(5, migrated.schemaVersion());   // 2026-12-21 (Update 7, Shatter Step on every Mage): the v4 -> v5 step runs on; was 4
        assertEquals(1, migrated.cells().size());
        assertEquals(Arrays.asList("shatter_step", null), migrated.loadout("mage", "fire").orElseThrow().actives());
    }

    /** Through the real file store: a v2 file on disk loads carried. */
    @Test
    void aV2FileOnDiskLoadsCarried(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve(PLAYER + ".json"), """
                {"schemaVersion": 2, "playerId": "%s", "cells": [
                  {"classId": "mage", "elementId": "fire", "actives": ["ember_step", null],
                   "aspects": ["cinder_wake", null]}
                ]}""".formatted(PLAYER));
        PlayerBuild loaded = new FileBuildRepository(dir, Runnable::run).load(PLAYER).join().orElseThrow();
        assertEquals(5, loaded.schemaVersion());   // 2026-12-21 (Update 7, Shatter Step on every Mage): the v4 -> v5 step runs on; was 4
        assertEquals(Arrays.asList("shatter_step", null), loaded.loadout("mage", "fire").orElseThrow().actives());
        assertEquals(Arrays.asList(null, null), loaded.loadout("mage", "fire").orElseThrow().aspects());
    }
}
