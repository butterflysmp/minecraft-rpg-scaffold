package io.github.butterflysmp.rpg.storage;

/**
 * Brings a loaded {@link PlayerBuild} up to the current schema. v1 is the first shape; v2 (Update 6) drops the
 * removed Kinetic cells. It refuses a NEWER version, the rule every store here follows: an older server must not load a
 * file a newer one wrote and then write its losses back.
 */
public final class BuildMigrations {

    private BuildMigrations() {}

    public static PlayerBuild migrate(PlayerBuild loaded) {
        if (loaded.schemaVersion() > PlayerBuild.CURRENT_SCHEMA_VERSION) {
            throw new IllegalStateException(
                    "Build " + loaded.playerId() + " has schema version " + loaded.schemaVersion()
                            + " but this server understands at most " + PlayerBuild.CURRENT_SCHEMA_VERSION
                            + ". Refusing to load it rather than silently discarding data.");
        }
        PlayerBuild build = loaded;
        if (build.schemaVersion() < 1) {
            build = build.withSchemaVersion(1);
        }
        // v1 -> v2: KINETIC IS NO LONGER A CLASS ELEMENT (Update 6, the seat's K2, 2026-12-20). Every saved loadout for
        // a (class, kinetic) cell is DROPPED: the cell has no pool any more, nothing can select it, and the store drops
        // a whole entry cleanly (an entry is one list element). The profile's own reset is ProfileMigrations' v5 -> v6.
        if (build.schemaVersion() < 2) {
            build = new PlayerBuild(2, build.playerId(), build.cells().stream()
                    .filter(cell -> !REMOVED_KINETIC.equals(cell.elementId()))
                    .toList());
        }
        // v2 -> v3: add the next step here.
        return build;
    }

    /** The class element the v1 -&gt; v2 step removes (Update 6, 2026-12-20). A historical id, never read from content. */
    static final String REMOVED_KINETIC = "kinetic";
}
