package io.github.butterflysmp.rpg.storage;

/**
 * Brings a loaded {@link PlayerBuild} up to the current schema. v1 is the first shape; v2 (Update 6) drops the
 * removed Kinetic cells; v3 (Update 6, piece two) carries Ember Step to Shatter Step and empties Cinder Wake; v4 (Update 6, piece three) empties the Fire Mage's Solar Grenade, Solar Lance and Lingering Sun; v5 (Update 7) carries the five non-fire Mages' first placeholder Active to Shatter Step. It refuses a NEWER version, the rule every store here follows: an older server must not load a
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
        // v2 -> v3: SHATTER STEP (Update 6, piece two; the seat's S1 and S5, 2026-12-20). Ember Step's id moved with its name,
        // so a saved Active naming ember_step is CARRIED to shatter_step in the same slot; Cinder Wake was removed, so a
        // saved Aspect naming it is EMPTIED (a null slot, which the store keeps as one; the hole LoadoutResolution would
        // show anyway, made explicit). Every other id, slot and cell rides through.
        if (build.schemaVersion() < 3) {
            build = new PlayerBuild(3, build.playerId(), build.cells().stream().map(BuildMigrations::shatterStep).toList());
        }
        // v3 -> v4: PURIFY (Update 6, piece three; the seat's P4, 2026-12-20; Ben: "Fire Mage remove Solar Lance and Solar
        // Grenade"). In the FIRE MAGE's cell an Active naming solar_grenade or solar_lance is EMPTIED, and an Aspect naming
        // lingering_sun is EMPTIED, in place (K2's call, as Cinder Wake's). Solar Grenade and Lingering Sun no longer exist, so
        // they are emptied in any cell; Solar Lance stays an ability (the Fire Ranger's), so only the Fire Mage loses it.
        if (build.schemaVersion() < 4) {
            build = new PlayerBuild(4, build.playerId(), build.cells().stream().map(BuildMigrations::purify).toList());
        }
        // v4 -> v5: SHATTER STEP ON EVERY MAGE (Update 7, 2026-12-21; the seat's M1; Ben: "Shatter step should be available on
        // all mage elements", and for saved builds "Swap in Shatter Step (Recommended)"). Shatter Step took the place of
        // placeholder_active_a_<element> in the Water, Nature, Undead, Void and Wither Mage pools, so in THOSE five Mage cells
        // only, an Active naming that cell's placeholder is CARRIED to shatter_step in the same slot. Every other id, slot,
        // cell and class rides through: the other classes' cells still list the placeholder.
        if (build.schemaVersion() < 5) {
            build = new PlayerBuild(5, build.playerId(), build.cells().stream().map(BuildMigrations::everyMageDashes).toList());
        }
        // v5 -> v6: add the next step here.
        return build;
    }

    /** The class element the v1 -&gt; v2 step removes (Update 6, 2026-12-20). A historical id, never read from content. */
    static final String REMOVED_KINETIC = "kinetic";

    /** The v2 -&gt; v3 step's ids (Update 6, 2026-12-20): historical, never read from content. */
    static final String RENAMED_EMBER_STEP = "ember_step";
    static final String SHATTER_STEP = "shatter_step";
    static final String REMOVED_CINDER_WAKE = "cinder_wake";

    /** The v3 -&gt; v4 step's ids (Update 6, 2026-12-20): historical, never read from content. */
    static final String REMOVED_SOLAR_GRENADE = "solar_grenade";
    static final String REMOVED_LINGERING_SUN = "lingering_sun";
    static final String FIRE_MAGE_LOSES_SOLAR_LANCE = "solar_lance";

    /**
     * The v4 -&gt; v5 step's cells (Update 7, 2026-12-21): the Mage elements whose first placeholder Active Shatter Step
     * replaced. Historical, never read from content. Public for {@code MageShatterStepContentTest} (paper), which checks
     * this set against the shipped pools.
     */
    public static final java.util.Set<String> MAGES_GAINING_SHATTER_STEP = java.util.Set.of("water", "nature", "undead", "void", "wither");

    /** The id the v4 -&gt; v5 step carries to Shatter Step in a Mage cell of {@code element}. */
    public static String removedMagePlaceholder(String element) {
        return "placeholder_active_a_" + element;
    }

    private static CellLoadout everyMageDashes(CellLoadout cell) {
        if (!"mage".equals(cell.classId()) || !MAGES_GAINING_SHATTER_STEP.contains(cell.elementId())) return cell;
        String removed = removedMagePlaceholder(cell.elementId());
        // Stream.toList keeps a null element, so an empty slot stays empty in its place. A carry that would put Shatter Step
        // in both slots (a hand-edited file: no shipped pool offered both) is blanked in the SECOND by CellLoadout's own
        // duplicate rule, which keeps the first.
        java.util.List<String> actives = cell.actives().stream()
                .map(id -> removed.equals(id) ? SHATTER_STEP : id).toList();
        return new CellLoadout(cell.classId(), cell.elementId(), cell.ultimate(), actives, cell.aspects(), cell.fragments());
    }

    private static CellLoadout purify(CellLoadout cell) {
        boolean fireMage = "mage".equals(cell.classId()) && "fire".equals(cell.elementId());
        java.util.List<String> actives = cell.actives().stream()
                .map(id -> REMOVED_SOLAR_GRENADE.equals(id) || (fireMage && FIRE_MAGE_LOSES_SOLAR_LANCE.equals(id)) ? null : id)
                .toList();
        java.util.List<String> aspects = cell.aspects().stream()
                .map(id -> REMOVED_LINGERING_SUN.equals(id) ? null : id).toList();
        return new CellLoadout(cell.classId(), cell.elementId(), cell.ultimate(), actives, aspects, cell.fragments());
    }

    private static CellLoadout shatterStep(CellLoadout cell) {
        // Stream.toList keeps a null element, so an empty slot stays empty in its place.
        java.util.List<String> actives = cell.actives().stream()
                .map(id -> RENAMED_EMBER_STEP.equals(id) ? SHATTER_STEP : id).toList();
        java.util.List<String> aspects = cell.aspects().stream()
                .map(id -> REMOVED_CINDER_WAKE.equals(id) ? null : id).toList();
        return new CellLoadout(cell.classId(), cell.elementId(), cell.ultimate(), actives, aspects, cell.fragments());
    }
}
