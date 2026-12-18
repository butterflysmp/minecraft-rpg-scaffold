package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.fight.WaveGroup;
import io.github.butterflysmp.rpg.core.mob.MobRegistry;
import io.github.butterflysmp.rpg.paper.health.MobSpawner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F10 PART 3, PART C (the seat's brief W3, 2026-12-18; a finding of the review of #586): THE LOADER AND THE SEAM ARE ONE
 * RULE. {@code FightLoader} refuses, by name, a fodder mob or a member the spawn seam would refuse on every spawn at the
 * waves' gear score (a passive vanilla type, a content mob whose {@code base_entity} is passive), and a fodder mob that
 * is also a loaded mob file. Both ask {@code MobSpawner.refusal}. The shipped file still loads, and for every id it
 * accepts the seam's own pre-spawn checks pass, read through the REAL loaded mob files.
 */
class FightWavesSeamRuleTest {

    @TempDir
    Path dir;

    private final List<String> lines = new ArrayList<>();
    private final Logger log = capturing();

    private static final File SHIPPED_FIGHTS = new File("src/main/resources/content/fights");
    private static final File SHIPPED_MOBS = new File("src/main/resources/content/mobs");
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

    /** The shipped mob files, loaded by the real loader (elements and sounds accepted: not this test's subject). */
    private MobRegistry shippedMobs() {
        MobRegistry mobs = new MobLoader(log, id -> true, key -> true, key -> true).loadAll(SHIPPED_MOBS);
        assertTrue(mobs.find("knell").isPresent() && mobs.find("skreel").isPresent()
                && mobs.find("withered_mount").isPresent(), "the shipped mobs loaded: " + lines);
        return mobs;
    }

    /** The plugin's four-argument loader: the mob files given, as RpgPlugin gives them. */
    private FightLoader loader(MobRegistry mobs) {
        return new FightLoader(log, id -> mobs.find(id).isPresent(), key -> true, mobs::find);
    }

    private Map<String, FightContent> load(FightLoader loader, String yaml) throws IOException {
        Path d = Files.createDirectories(dir.resolve("fights"));
        Files.writeString(d.resolve("test.yml"), yaml, StandardCharsets.UTF_8);
        return loader.loadAll(d.toFile());
    }

    private void refusedWith(FightLoader loader, String yaml, String whole) throws IOException {
        assertNotEquals(GOOD, yaml, "the edit applied (the fixture changed)");
        lines.clear();
        Map<String, FightContent> fights = load(loader, yaml);
        assertTrue(fights.isEmpty(), "refused: " + lines);
        assertEquals(List.of("WARNING Refusing fight 'test' in test.yml: " + whole), lines);
    }

    // --- the shipped file, and the one-rule proof ---------------------------------------------------------------------

    /**
     * THE ONE-RULE PROOF: every id the loader ACCEPTS in the shipped file (each member of each group, and the fodder)
     * passes the seam's own pre-spawn checks at the waves' gear score with no stage, as the fight will spawn it. The
     * checks are read through the shipped mob files and the API's own {@code EntityType} enum.
     */
    @Test
    void everyIdTheShippedFileAcceptsPassesTheSeamsChecksAtTheWavesGearScore() {
        MobRegistry mobs = shippedMobs();
        lines.clear();
        Map<String, FightContent> fights = loader(mobs).loadAll(SHIPPED_FIGHTS);
        assertEquals(1, fights.size(), "the shipped file loads under the plugin's loader: " + lines);
        FightContent.Waves w = fights.get("dragon").waves();
        Set<String> ids = new LinkedHashSet<>();
        for (WaveGroup g : w.settings().groups()) for (WaveGroup.Member m : g.members()) ids.add(m.mobId());
        ids.add(w.settings().fodderMobId());
        assertEquals(Set.of("enderman", "phage", "knell", "phalanx", "skreel"), ids, "the five, every one read");
        for (String id : ids) {
            assertEquals(Optional.empty(), MobSpawner.refusal(id, mobs::find, MobSpawner.ENUM_TYPES, w.gearScore(), null),
                    id + " at gear score " + w.gearScore());
        }
    }

    /** The control for the proof above: the same call does refuse what it should, so its silence is a reading. */
    @Test
    void theSeamsChecksRefuseAPassiveTypeAtAGearScoreAndPassItWithout() {
        MobRegistry mobs = shippedMobs();
        assertEquals(MobSpawner.Refusal.PASSIVE_GEAR_SCORE,
                MobSpawner.refusal("cow", mobs::find, MobSpawner.ENUM_TYPES, 100, null).orElseThrow().why());
        assertEquals(Optional.empty(), MobSpawner.refusal("cow", mobs::find, MobSpawner.ENUM_TYPES, null, null),
                "no gear score: a cow spawns");
        assertEquals(MobSpawner.Refusal.UNKNOWN_MOB,
                MobSpawner.refusal("wyvern", mobs::find, MobSpawner.ENUM_TYPES, 100, null).orElseThrow().why());
        assertEquals(MobSpawner.Refusal.NO_STAGES,
                MobSpawner.refusal("knell", mobs::find, MobSpawner.ENUM_TYPES, 100, 2).orElseThrow().why());
    }

    /** The plugin's loader is the four-argument one, given the registry's own lookup. */
    @Test
    void thePluginGivesTheLoaderTheMobFiles() throws IOException {
        String plugin = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "RpgPlugin.java"));
        // RESTATED 2026-12-18 (F11, the reward): the call gained a fifth argument, the cascade's sources, after mobs::find.
        // Was "... RpgPlugin::soundKnown, mobs::find)".
        assertTrue(plugin.contains("id -> mobs.find(id).isPresent(), RpgPlugin::soundKnown, mobs::find, this::lootSource)"),
                "RpgPlugin builds FightLoader with mobs::find");
    }

    // --- the refusals, each by its whole message ----------------------------------------------------------------------

    @Test
    void aPassiveVanillaFodderMobIsRefusedByName() throws IOException {
        FightLoader l = loader(shippedMobs());
        refusedWith(l, GOOD.replace("fodder_mob: enderman", "fodder_mob: cow").replace("enderman: 1", "cow: 1"),
                "waves.fodder_mob 'cow' would be refused by the spawn seam on every spawn at gear score 150:"
                        + " PASSIVE_GEAR_SCORE (not an Enemy type; waves always carry a gear score)");
        refusedWith(l, GOOD.replace("fodder_mob: enderman", "fodder_mob: armor_stand")
                        .replace("enderman: 1", "armor_stand: 1"),
                "waves.fodder_mob 'armor_stand' would be refused by the spawn seam on every spawn at gear score 150:"
                        + " PASSIVE_GEAR_SCORE (not an Enemy type; waves always carry a gear score)");
    }

    /** The three-argument loader (the pre-part-C tests') still runs the fodder's check: it needs no mob file. */
    @Test
    void theFodderCheckRunsWithoutTheMobFilesToo() throws IOException {
        FightLoader l = new FightLoader(log, FightLoaderTest.MOBS::contains, key -> true);
        refusedWith(l, GOOD.replace("fodder_mob: enderman", "fodder_mob: cow").replace("enderman: 1", "cow: 1"),
                "waves.fodder_mob 'cow' would be refused by the spawn seam on every spawn at gear score 150:"
                        + " PASSIVE_GEAR_SCORE (not an Enemy type; waves always carry a gear score)");
    }

    /** A fodder id that is ALSO a loaded mob file: the loader treats it as vanilla, the seam would spawn the file. */
    @Test
    void aFodderMobThatIsAlsoAMobFileIsRefusedByName() throws IOException {
        Set<String> withZombieFile = new java.util.HashSet<>(FightLoaderTest.MOBS);
        withZombieFile.add("zombie");
        FightLoader l = new FightLoader(log, withZombieFile::contains, key -> true);
        refusedWith(l, GOOD.replace("fodder_mob: enderman", "fodder_mob: zombie").replace("enderman: 1", "zombie: 1"),
                "waves.fodder_mob 'zombie' is also a loaded mob file (content/mobs/): the fodder is a vanilla type,"
                        + " and the spawn seam would spawn the mob file instead");
    }

    /** A CONTENT member whose base_entity is passive: refused by the seam's rule, read through its real mob file. */
    @Test
    void aContentMemberOnAPassiveBaseIsRefusedByName() throws IOException {
        Path mobsDir = Files.createDirectories(dir.resolve("mobs"));
        for (File f : java.util.Objects.requireNonNull(SHIPPED_MOBS.listFiles((d, n) -> n.endsWith(".yml")))) {
            Files.copy(f.toPath(), mobsDir.resolve(f.getName()));
        }
        Files.writeString(mobsDir.resolve("calf.yml"), "base_entity: cow\ndisplay_name: \"Calf\"\nmax_health: 10\n",
                StandardCharsets.UTF_8);
        MobRegistry mobs = new MobLoader(log, id -> true, key -> true, key -> true).loadAll(mobsDir.toFile());
        assertTrue(mobs.find("calf").isPresent(), "the passive fixture loaded as a mob file: " + lines);
        refusedWith(loader(mobs), GOOD.replace("alpha: { phage: 3 }", "alpha: { phage: 3, calf: 1 }"),
                "waves.groups.alpha.calf would be refused by the spawn seam on every spawn at gear score 150:"
                        + " PASSIVE_GEAR_SCORE (not an Enemy type; waves always carry a gear score)");
        lines.clear();
        assertEquals(1, load(loader(mobs), GOOD).size(), "the good fixture itself loads: " + lines);
    }

    // --- a reading: duplicate group ids -------------------------------------------------------------------------------

    /**
     * READ, EXECUTED (the review of #586 believed it): a group id written twice in the YAML is NOT refused. The YAML
     * parser keeps one key (SnakeYAML's default allows duplicates, and paper-api 26.3 build 273's
     * {@code YamlConfiguration} does not turn that off: READ, {@code javap -c}, it sets only the alias, code-point and
     * nesting limits), so the LAST one's members win, silently, and that group moves to the LAST place in the order. Recorded as a reading, not a
     * rule: no code guards it (the brief: "No code unless it is a few lines"), OPEN FOR THE SEAT.
     */
    @Test
    void aDuplicateGroupIdIsMergedSilentlyTheLastWins() throws IOException {
        String twice = GOOD.replace("    mid: { phalanx: 1, skreel: 1 }\n",
                "    mid: { phalanx: 1, skreel: 1 }\n    zeta: { phage: 1 }\n");
        assertNotEquals(GOOD, twice, "the edit applied");
        lines.clear();
        FightContent f = load(new FightLoader(log, FightLoaderTest.MOBS::contains, key -> true), twice).get("test");
        assertTrue(f != null, "loaded, no refusal: " + lines);
        List<WaveGroup> groups = f.waves().settings().groups();
        // EXECUTED 2026-12-18: the first zeta is gone and the last one stands in the LAST place (the file said first).
        assertEquals(List.of("alpha", "mid", "zeta"), groups.stream().map(WaveGroup::id).toList(), "one zeta, last place");
        assertEquals(List.of(new WaveGroup.Member("phage", 1)), groups.get(2).members(), "the LAST zeta's members");
    }
}
