package io.github.butterflysmp.rpg.storage;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Update 6, piece one (the seat's brief K2, 2026-12-20; Ben: "Remove the Kinetic element", and his answer "Reset to no
 * element"): Kinetic is no longer a class element. A profile that still names it is reset ONCE, at load, by the
 * v5 -&gt; v6 profile step, and his saved Kinetic loadout cells are dropped by the v1 -&gt; v2 build step.
 */
class KineticElementResetTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    private static PlayerProfile v5(String classId, String elementId) {
        return new PlayerProfile(5, PLAYER, classId, elementId, 7, 1234, List.of(), 99L, 3, 56_780L, null, true,
                2, false, null, 4, 11, 80.0, 30.0, 6);
    }

    @Test
    void aKineticProfileKeepsItsClassLosesItsElementAndCarriesANotice() {
        PlayerProfile migrated = ProfileMigrations.migrate(v5("mage", "kinetic"));

        assertEquals(6, migrated.schemaVersion());
        assertEquals("mage", migrated.archetypeId(), "his class stays");
        assertEquals(PlayerProfile.NONE, migrated.elementId(), "his element becomes none");
        assertEquals("kinetic", migrated.elementResetFromOrNull(), "a notice is pending for his next login");
        // Everything else rides through.
        assertEquals(3, migrated.nexusSlot());
        assertEquals(56_780L, migrated.lifetimeXp());
        assertTrue(migrated.vaultMigrated());
        assertEquals(2, migrated.stoneSlotOrNull());
        assertFalse(migrated.stoneEnabled());
        assertEquals(4, migrated.maxSummonsBase());
        assertEquals(11, migrated.souls());
        assertEquals(80.0, migrated.savedHealth().getAsDouble());
        assertEquals(30.0, migrated.savedMana().getAsDouble());
        assertEquals(6, migrated.quiver());
    }

    @Test
    void everyOtherElementIsUntouchedAndCarriesNoNotice() {
        for (String element : List.of("fire", "water", "nature", "void", "wither", "undead", PlayerProfile.NONE)) {
            PlayerProfile migrated = ProfileMigrations.migrate(v5("ranger", element));
            assertEquals(6, migrated.schemaVersion());
            assertEquals(element, migrated.elementId(), element);
            assertEquals("ranger", migrated.archetypeId());
            assertNull(migrated.elementResetFromOrNull(), element);
        }
    }

    /** ONCE: a profile already at 6 is not reset again, even if it somehow names kinetic (a hand edit). */
    @Test
    void theStepRunsOnceByTheStamp() {
        PlayerProfile atSix = v5("mage", "kinetic").withSchemaVersion(6);
        PlayerProfile again = ProfileMigrations.migrate(atSix);
        assertEquals("kinetic", again.elementId(), "at the current stamp no step runs");
        assertNull(again.elementResetFromOrNull());

        PlayerProfile first = ProfileMigrations.migrate(v5("mage", "kinetic"));
        assertEquals(first, ProfileMigrations.migrate(first), "migrating the migrated profile changes nothing");
    }

    @Test
    void clearingTheNoticeCarriesEveryOtherField() {
        PlayerProfile migrated = ProfileMigrations.migrate(v5("summoner", "kinetic"));
        PlayerProfile cleared = migrated.withoutElementReset();
        assertNull(cleared.elementResetFromOrNull());
        assertEquals(migrated.withElementResetFrom(null), cleared);
        assertEquals("summoner", cleared.archetypeId());
        assertEquals(PlayerProfile.NONE, cleared.elementId());
        assertEquals(6, cleared.quiver());
        // And every other setter carries the notice.
        PlayerProfile carried = migrated.withNexusSlot(5).withLifetimeXp(9).withVaultMigrated(false)
                .withStarEnabled(true).withLastSeen(1L).withSouls(2).withQuiver(3).withSavedHealth(10.0)
                .withSavedMana(5.0).withStoneSlot(1).withStoneEnabled(true).withMaxSummonsBase(2)
                .withCell("summoner", "fire").withoutSavedMana().withoutSavedHealth();
        assertEquals("kinetic", carried.elementResetFromOrNull());
    }

    @Test
    void theNoticeSurvivesAFileRoundTrip(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) {
        var repo = new FilePlayerRepository(dir, Runnable::run);
        PlayerProfile migrated = ProfileMigrations.migrate(v5("melee", "kinetic"));
        repo.save(migrated).join();
        PlayerProfile back = repo.load(PLAYER).join().orElseThrow();
        assertEquals("kinetic", back.elementResetFromOrNull());
        assertEquals(PlayerProfile.NONE, back.elementId());
        repo.save(back.withoutElementReset()).join();
        assertNull(repo.load(PLAYER).join().orElseThrow().elementResetFromOrNull());
    }

    // ------------------------------------------------------------------ the build file

    private static CellLoadout cell(String classId, String element, String a1) {
        return new CellLoadout(classId, element, "u_" + element, Arrays.asList(a1, null), null, null);
    }

    @Test
    void theBuildStepDropsEveryKineticCellAndKeepsTheRest() {
        PlayerBuild v1 = new PlayerBuild(1, PLAYER, List.of(
                cell("mage", "kinetic", "placeholder_active_a_kinetic"),
                cell("mage", "fire", "ember_step"),
                cell("ranger", "kinetic", "recall"),
                cell("ranger", "water", "recall")));

        PlayerBuild migrated = BuildMigrations.migrate(v1);

        assertTrue(migrated.schemaVersion() >= 2);
        assertTrue(migrated.loadout("mage", "kinetic").isEmpty());
        assertTrue(migrated.loadout("ranger", "kinetic").isEmpty());
        assertTrue(migrated.loadout("mage", "fire").isPresent());
        assertTrue(migrated.loadout("ranger", "water").isPresent());
        assertEquals(2, migrated.cells().size());
    }

    @Test
    void theBuildStepRunsOnceByTheStamp() {
        PlayerBuild atTwo = new PlayerBuild(2, PLAYER, List.of(cell("mage", "kinetic", "x")));
        assertTrue(BuildMigrations.migrate(atTwo).loadout("mage", "kinetic").isPresent(),
                "a file already past the step is not touched by it");
    }
}
