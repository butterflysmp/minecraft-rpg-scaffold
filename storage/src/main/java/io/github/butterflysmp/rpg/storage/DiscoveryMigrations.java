package io.github.butterflysmp.rpg.storage;

/**
 * Brings an older discoveries file up to {@link PlayerDiscoveries#CURRENT_SCHEMA_VERSION}, in {@link VaultMigrations}'
 * shape: a newer file is refused, never silently read.
 */
public final class DiscoveryMigrations {

    private DiscoveryMigrations() {}

    public static PlayerDiscoveries migrate(PlayerDiscoveries loaded) {
        if (loaded.schemaVersion() > PlayerDiscoveries.CURRENT_SCHEMA_VERSION) {
            throw new IllegalStateException(
                    "Discoveries " + loaded.playerId() + " have schema version " + loaded.schemaVersion()
                            + " but this server understands at most "
                            + PlayerDiscoveries.CURRENT_SCHEMA_VERSION
                            + ". Refusing to load them rather than silently discarding data.");
        }

        PlayerDiscoveries discoveries = loaded;

        // v0 -> v1: the stamp only. v1 is this file's first version, so no shipped file reaches this arm: Gson leaves an
        // absent int as 0, and only a hand-written or damaged file arrives here. Its one exercise is
        // DiscoveryMigrationsTest, which causes the condition.
        if (discoveries.schemaVersion() < 1) {
            discoveries = discoveries.withSchemaVersion(1);
        }

        // v1 -> v2: add the next step here.

        return discoveries;
    }
}
