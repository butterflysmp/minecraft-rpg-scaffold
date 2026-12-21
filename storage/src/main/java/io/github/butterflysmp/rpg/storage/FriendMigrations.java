package io.github.butterflysmp.rpg.storage;

/**
 * Brings an older friends file up to {@link FriendsDocument#CURRENT_SCHEMA_VERSION}, in {@link DiscoveryMigrations}'
 * shape: a newer file is refused, never silently read.
 */
public final class FriendMigrations {

    private FriendMigrations() {}

    public static FriendsDocument migrate(FriendsDocument loaded) {
        if (loaded.schemaVersion() > FriendsDocument.CURRENT_SCHEMA_VERSION) {
            throw new IllegalStateException("The friends file has schema version " + loaded.schemaVersion()
                    + " but this server understands at most " + FriendsDocument.CURRENT_SCHEMA_VERSION
                    + ". Refusing to load it rather than silently discarding data.");
        }

        FriendsDocument document = loaded;

        // v0 -> v1: the stamp only. v1 is this file's first version, so no shipped file reaches this arm: Gson leaves an
        // absent int as 0, and only a hand-written or damaged file arrives here. Its one exercise is
        // FileFriendRepositoryTest.absentListsAreEmptyAndVersionZeroIsStamped, which causes the condition.
        if (document.schemaVersion() < 1) {
            document = document.withSchemaVersion(1);
        }

        // v1 -> v2: add the next step here.

        return document;
    }
}
