package io.github.butterflysmp.rpg.storage;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** K3: the discoveries file's version, in {@code VaultMigrationsTest}'s shape. Each test CAUSES its condition. */
class DiscoveryMigrationsTest {

    private static final UUID PLAYER = UUID.fromString("1a2b3c4d-5e6f-4071-8293-a4b5c6d7e8f9");

    /** A file with no stamp (Gson reads 0) is stamped 1, and its ids are untouched. */
    @Test
    void versionZero_isStampedOne_withItsIdsUntouched() {
        PlayerDiscoveries v0 = new PlayerDiscoveries(0, PLAYER, List.of("boltor"));
        PlayerDiscoveries migrated = DiscoveryMigrations.migrate(v0);
        assertEquals(1, migrated.schemaVersion());
        assertEquals(List.of("boltor"), migrated.ids());
    }

    /** The current version passes through as it is. */
    @Test
    void theCurrentVersion_passesThrough() {
        PlayerDiscoveries v1 = new PlayerDiscoveries(1, PLAYER, List.of("boltor"));
        assertEquals(v1, DiscoveryMigrations.migrate(v1));
    }

    /** A file from a newer server is refused, never read: reading it would drop what this build cannot see. */
    @Test
    void aNewerVersion_isRefused() {
        PlayerDiscoveries v2 = new PlayerDiscoveries(PlayerDiscoveries.CURRENT_SCHEMA_VERSION + 1, PLAYER, List.of());
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> DiscoveryMigrations.migrate(v2));
        assertTrue(e.getMessage().contains("Refusing to load"), e.getMessage());
    }

    /** The record keeps one of each id, sorted, and with() of a held id changes nothing. */
    @Test
    void theRecordIsASet_sorted() {
        PlayerDiscoveries d = new PlayerDiscoveries(1, PLAYER, List.of("b", "a", "b"));
        assertEquals(List.of("a", "b"), d.ids());
        assertEquals(d, d.with("a"));
        assertEquals(List.of("c"), d.withIds(List.of("c")).ids(), "withIds replaces, never merges");
    }
}
