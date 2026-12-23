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
 * Update 6, piece three (the seat's P4, 2026-12-20; Ben: "Fire Mage remove Solar Lance and Solar Grenade"): the v3 -&gt; v4
 * build step. In a saved FIRE MAGE loadout, an Active naming {@code solar_grenade} or {@code solar_lance} is EMPTIED, and
 * an Aspect naming {@code lingering_sun} is EMPTIED (K2's call, as Cinder Wake's: a null slot, the hole
 * {@code LoadoutResolution} would show anyway, made explicit; the player picks Purify in the Nexus). A FIRE RANGER keeps
 * Solar Lance: only the (mage, fire) cell is touched, and Solar Lance is still an ability. Runs once, by the stamp.
 */
class PurifyBuildMigrationTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-00000000000d");

    private static PlayerBuild v3() {
        return new PlayerBuild(3, PLAYER, List.of(
                new CellLoadout("mage", "fire", "smolder", Arrays.asList("shatter_step", "solar_grenade"),
                        Arrays.asList("second_step", "lingering_sun"), Arrays.asList("fragment_ember_step", null, null, null)),
                new CellLoadout("ranger", "fire", "solar_flare", Arrays.asList("solar_lance", "recall"),
                        Arrays.asList("searing_lance", null), null)));
    }

    @Test
    void theFireMagesSolarAbilitiesAndLingeringSunAreEmptied_theRangerKeepsSolarLance() {
        PlayerBuild migrated = BuildMigrations.migrate(v3());
        assertEquals(5, migrated.schemaVersion());   // 2026-12-21 (Update 7, Shatter Step on every Mage): the v4 -> v5 step runs on; was 4
        CellLoadout mage = migrated.loadout("mage", "fire").orElseThrow();
        assertEquals(Arrays.asList("shatter_step", null), mage.actives(), "Solar Grenade's slot is empty");
        assertEquals(Arrays.asList("second_step", null), mage.aspects(), "Lingering Sun's slot is empty");
        assertEquals("smolder", mage.ultimate());
        assertEquals(Arrays.asList("fragment_ember_step", null, null, null), mage.fragments());
        assertEquals(v3().loadout("ranger", "fire"), migrated.loadout("ranger", "fire"), "the Fire Ranger is untouched");
    }

    /** Solar Lance on a Fire Mage, in either slot, is emptied there; the other slot stays. */
    @Test
    void solarLanceLeavesTheFireMageInEitherSlot() {
        PlayerBuild lance = new PlayerBuild(3, PLAYER, List.of(new CellLoadout("mage", "fire", null,
                Arrays.asList("solar_lance", "shatter_step"), Arrays.asList(null, null), null)));
        assertEquals(Arrays.asList(null, "shatter_step"),
                BuildMigrations.migrate(lance).loadout("mage", "fire").orElseThrow().actives());
    }

    /** ONCE: a file already at 4 is not touched (even one that somehow names the old ids: a hand edit). */
    @Test
    void theStepRunsOnceByTheStamp() {
        PlayerBuild atFour = new PlayerBuild(4, PLAYER, v3().cells());
        // RESTATED 2026-12-21 (Update 7, Shatter Step on every Mage): migrate() now runs the v4 -> v5 step too, which stamps
        // 5 and touches no Fire cell. So the CELLS are compared; was assertEquals(atFour, migrate(atFour)).
        assertEquals(atFour.cells(), BuildMigrations.migrate(atFour).cells());
    }

    /** A v2 file runs both steps: Ember Step carried to Shatter Step, then the Solar Grenade beside it emptied. */
    @Test
    void aV2FileRunsBothSteps() {
        PlayerBuild v2 = new PlayerBuild(2, PLAYER, List.of(new CellLoadout("mage", "fire", null,
                Arrays.asList("ember_step", "solar_grenade"), Arrays.asList("cinder_wake", "lingering_sun"), null)));
        CellLoadout mage = BuildMigrations.migrate(v2).loadout("mage", "fire").orElseThrow();
        assertEquals(Arrays.asList("shatter_step", null), mage.actives());
        assertEquals(Arrays.asList(null, null), mage.aspects());
    }

    /** Through the real file store: a v3 file on disk loads emptied, at 4. */
    @Test
    void aV3FileOnDiskLoadsEmptied(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve(PLAYER + ".json"), """
                {"schemaVersion": 3, "playerId": "%s", "cells": [
                  {"classId": "mage", "elementId": "fire", "actives": ["solar_lance", "solar_grenade"],
                   "aspects": ["lingering_sun", "second_step"]}
                ]}""".formatted(PLAYER));
        PlayerBuild loaded = new FileBuildRepository(dir, Runnable::run).load(PLAYER).join().orElseThrow();
        assertEquals(5, loaded.schemaVersion());   // 2026-12-21 (Update 7, Shatter Step on every Mage): the v4 -> v5 step runs on; was 4
        assertEquals(Arrays.asList(null, null), loaded.loadout("mage", "fire").orElseThrow().actives());
        assertEquals(Arrays.asList(null, "second_step"), loaded.loadout("mage", "fire").orElseThrow().aspects());
    }
}
