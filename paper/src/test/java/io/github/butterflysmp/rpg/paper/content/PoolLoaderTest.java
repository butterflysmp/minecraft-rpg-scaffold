package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.build.LoadoutSlot;
import io.github.butterflysmp.rpg.core.build.PoolDefinition;
import io.github.butterflysmp.rpg.core.build.PoolRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/** PLAN-build-system.md section 3.1.2: the bundled pools load, and each refusal names its file. */
class PoolLoaderTest {

    @TempDir
    Path dir;

    private Logger log;
    private List<LogRecord> warnings;

    /** Resolves an id against the BUNDLED abilities: every shipped ability's file is named for its id. */
    private static final Predicate<String> BUNDLED_ABILITY =
            id -> PoolLoaderTest.class.getResource("/content/abilities/" + id + ".yml") != null;

    /** Resolves an id against the BUNDLED fragments (slice 4): every shipped fragment's file is named for its id. */
    private static final Predicate<String> BUNDLED_FRAGMENT =
            id -> PoolLoaderTest.class.getResource("/content/fragments/" + id + ".yml") != null;

    /** An aspect id -> its target, read from the BUNDLED aspect file's own `target:` line (slice 5). */
    private static final java.util.function.Function<String, java.util.Optional<String>> BUNDLED_ASPECT_TARGET = id -> {
        try (var in = PoolLoaderTest.class.getResourceAsStream("/content/aspects/" + id + ".yml")) {
            if (in == null) return java.util.Optional.empty();
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (line.startsWith("target: ")) return java.util.Optional.of(line.substring("target: ".length()).strip());
            }
            return java.util.Optional.empty();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    };

    /** A BEHAVIOUR fragment id -> its target, read from the bundled fragment file's own `target:` line (section 7.3). */
    private static final java.util.function.Function<String, java.util.Optional<String>> BUNDLED_FRAGMENT_TARGET = id -> {
        try (var in = PoolLoaderTest.class.getResourceAsStream("/content/fragments/" + id + ".yml")) {
            if (in == null) return java.util.Optional.empty();
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (line.startsWith("target: ")) return java.util.Optional.of(line.substring("target: ".length()).strip());
            }
            return java.util.Optional.empty();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    };

    @BeforeEach
    void setUp() {
        warnings = new ArrayList<>();
        log = Logger.getLogger("PoolLoaderTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord record) {
                if (record.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(record);
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private void write(String name, String yaml) throws IOException {
        Files.writeString(dir.resolve(name), yaml, StandardCharsets.UTF_8);
    }

    private void copyBundled(String name) throws IOException {
        try (var in = getClass().getResourceAsStream("/content/builds/" + name)) {
            assertNotNull(in, "bundled " + name + " is missing from the classpath");
            Files.write(dir.resolve(name), in.readAllBytes());
        }
    }

    private PoolRegistry load(Predicate<String> abilityExists) {
        return new PoolLoader(log).loadAll(new File(dir.toString()), abilityExists, BUNDLED_FRAGMENT,
                BUNDLED_ASPECT_TARGET, BUNDLED_FRAGMENT_TARGET);
    }

    private String warningText() {
        return String.join("\n", warnings.stream().map(LogRecord::getMessage).toList());
    }

    /** The predicate is only worth trusting if it can say NO: the control for every bundled row below. */
    @Test
    void theBundledAbilityPredicateIsNotBlind() {
        assertTrue(BUNDLED_ABILITY.test("solar_lance"));
        assertFalse(BUNDLED_ABILITY.test("no_such_ability"));
    }

    @Test
    void theBundledFireRangerPoolLoads() throws IOException {
        copyBundled("ranger.yml");
        copyBundled("ranger_fire.yml");

        PoolRegistry registry = load(BUNDLED_ABILITY);

        assertTrue(warnings.isEmpty(), warningText());
        PoolDefinition pool = registry.find("ranger", "fire").orElseThrow();
        assertEquals("recall", pool.defaultLoadout().idFor(LoadoutSlot.ACTIVE_1));
        assertEquals("solar_lance", pool.defaultLoadout().idFor(LoadoutSlot.ACTIVE_2));
        assertEquals("solar_flare", pool.defaultLoadout().idFor(LoadoutSlot.ULTIMATE));
        // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger): was [solar_lance, recall].
        assertEquals(List.of("solar_lance", "recall", "gunslinger"), pool.actives(), "the cell's own, then the class-wide two");
        assertTrue(pool.fragments().contains("fragment_ember_cache"));
    }

    // RESTATED 2026-12-20 (Shatter Step, update 6 piece two): Ember Step became shatter_step and Cinder Wake second_step, on
    // Ben's words; every ember_step and cinder_wake in this file was renamed with them.
    @Test
    void theBundledFireMagePoolLoads() throws IOException {
        // RESTATED 2026-12-20 (Purify, update 6 piece three): the default's right Active is Purify, on Ben's words; every
        // solar_grenade in this file's own pools became purify, since Solar Grenade is deleted.
        copyBundled("mage_fire.yml");

        PoolRegistry registry = load(BUNDLED_ABILITY);

        assertTrue(warnings.isEmpty(), warningText());
        PoolDefinition pool = registry.find("mage", "fire").orElseThrow();
        assertEquals("shatter_step", pool.defaultLoadout().idFor(LoadoutSlot.ACTIVE_1));
        assertEquals("purify", pool.defaultLoadout().idFor(LoadoutSlot.ACTIVE_2));
        assertEquals("smolder", pool.defaultLoadout().idFor(LoadoutSlot.ULTIMATE));
        // INFERNO (the seat's I1, 2026-12-22): offered after Smolder; the default above stays Smolder.
        assertEquals(List.of("smolder", "inferno"), pool.ultimates());
    }

    /**
     * PLAN-melee-class.md slice M2: the Fire Melee cell with its class file. Sunder arrives from melee.yml, the
     * thrust is gone, and the default is Ben's [sunder, active_placeholder_melee], left = Sunder (Q7).
     */
    @Test
    void theBundledFireMeleePoolLoads() throws IOException {
        copyBundled("melee.yml");
        copyBundled("melee_fire.yml");

        PoolRegistry registry = load(BUNDLED_ABILITY);

        assertTrue(warnings.isEmpty(), warningText());
        PoolDefinition pool = registry.find("melee", "fire").orElseThrow();
        assertEquals("<gold>Fire Melee</gold>", pool.displayName(), "Ben's name, Q7");
        assertEquals("sunder", pool.defaultLoadout().idFor(LoadoutSlot.ACTIVE_1), "Q7: left = Sunder");
        assertEquals("active_placeholder_melee", pool.defaultLoadout().idFor(LoadoutSlot.ACTIVE_2));
        // 2026-12-15 (Solar Divergence part 3, S2): the default ultimate is Ben's solar_divergence; ultimate_placeholder_melee
        // stays in the list (R15). Was ultimate_placeholder_melee.
        assertEquals("solar_divergence", pool.defaultLoadout().idFor(LoadoutSlot.ULTIMATE));
        assertEquals(List.of("solar_divergence", "ultimate_placeholder_melee"), pool.ultimates());
        assertTrue(pool.actives().contains("sunder"), "merged in from melee.yml: " + pool.actives());
        assertTrue(pool.actives().contains("active_placeholder_melee"), pool.actives().toString());
        assertEquals(2, pool.actives().size(), "the cell's own one plus Sunder, and no thrust: " + pool.actives());
        assertEquals(List.of("fragment_vigor", "fragment_focus", "fragment_keen", "fragment_mending",
                "fragment_ward"), pool.fragments(), "the shared five, and not fragment_ember_cache");
    }

    /** The fragment predicate can say NO too -- the control for the fragment rows below. */
    @Test
    void theBundledFragmentPredicateIsNotBlind() {
        assertTrue(BUNDLED_FRAGMENT.test("fragment_vigor"));
        assertFalse(BUNDLED_FRAGMENT.test("no_such_fragment"));
    }

    /** Slice 4: each bundled pool offers at least four fragments, so all four slots can be filled. */
    @Test
    void eachBundledPoolOffersAtLeastFourFragments() throws IOException {
        copyBundled("ranger.yml");
        copyBundled("ranger_fire.yml");
        copyBundled("mage_fire.yml");
        copyBundled("melee.yml");
        copyBundled("melee_fire.yml");
        PoolRegistry registry = load(BUNDLED_ABILITY);
        assertTrue(warnings.isEmpty(), warningText());
        assertEquals(3, registry.size(), "the loop below must see every cell, or it checks nothing");
        for (PoolDefinition pool : registry.all()) {
            assertTrue(pool.fragments().size() >= 4, pool.cell() + " offers " + pool.fragments());
        }
    }

    @Test
    void aPoolNamingAnUnknownFragmentIsRefusedByName() throws IOException {
        write("ranger_fire.yml", """
                class: ranger
                element: fire
                ultimates: [solar_flare]
                actives: [recall, solar_lance]
                fragments: [fragment_vigor, fragment_nowhere]
                default:
                  ultimate: solar_flare
                  actives: [recall, solar_lance]
                """);

        PoolRegistry registry = load(BUNDLED_ABILITY);

        assertEquals(0, registry.size());
        assertTrue(warningText().contains("fragment_nowhere"), "the refusal names the missing id: " + warningText());
        assertFalse(warningText().contains("fragment_vigor,"), "and only the missing one: " + warningText());
    }

    /** The aspect lookup can say NO, and reads a real target -- the control for the aspect rows below. */
    @Test
    void theBundledAspectLookupIsNotBlind() {
        assertEquals(java.util.Optional.of("solar_lance"), BUNDLED_ASPECT_TARGET.apply("searing_lance"));
        assertEquals(java.util.Optional.empty(), BUNDLED_ASPECT_TARGET.apply("no_such_aspect"));
    }

    /** Slice 5: each bundled pool lists two aspects, each on one of its own abilities. */
    @Test
    void eachBundledPoolOffersTwoAspectsOnItsOwnAbilities() throws IOException {
        copyBundled("ranger.yml");
        copyBundled("ranger_fire.yml");
        copyBundled("mage_fire.yml");
        copyBundled("melee.yml");
        copyBundled("melee_fire.yml");
        PoolRegistry registry = load(BUNDLED_ABILITY);
        assertTrue(warnings.isEmpty(), warningText());
        assertEquals(List.of("searing_lance", "updraft"), registry.find("ranger", "fire").orElseThrow().aspects());
        // RESTATED 2026-12-20 (Purify, update 6 piece three): Lingering Sun went with Solar Grenade; the Fire Mage offers ONE.
        assertEquals(List.of("second_step"), registry.find("mage", "fire").orElseThrow().aspects());
        assertEquals(List.of("keen_arc", "restless_quake"), registry.find("melee", "fire").orElseThrow().aspects());
    }

    /** An aspect whose TARGET the pool does not offer is refused: it could never be active there. */
    @Test
    void anAspectOnAnAbilityThePoolDoesNotOfferIsRefused() throws IOException {
        write("ranger_fire.yml", """
                class: ranger
                element: fire
                ultimates: [solar_flare]
                actives: [recall, solar_lance]
                aspects: [searing_lance, second_step]
                default:
                  ultimate: solar_flare
                  actives: [recall, solar_lance]
                """);
        PoolRegistry registry = load(BUNDLED_ABILITY);
        assertEquals(0, registry.size());
        assertTrue(warningText().contains("second_step") && warningText().contains("shatter_step"),
                "names the aspect and its target: " + warningText());
        assertFalse(warningText().contains("searing_lance ("), "and not the legal one: " + warningText());
    }

    @Test
    void aPoolNamingAnUnknownAspectIsRefused() throws IOException {
        write("ranger_fire.yml", """
                class: ranger
                element: fire
                ultimates: [solar_flare]
                actives: [recall, solar_lance]
                aspects: [aspect_nowhere]
                default:
                  ultimate: solar_flare
                  actives: [recall, solar_lance]
                """);
        assertEquals(0, load(BUNDLED_ABILITY).size());
        assertTrue(warningText().contains("aspect_nowhere"), warningText());
    }

    /**
     * Ruling 7: FIRE only, because only fire has pools. Read from the SHIPPED directory, so a stray file is
     * noticed: three cells and one class file (section 7.1), which is not a cell.
     *
     * <p>Was {@code exactlyTheTwoFirePoolsShip} until PLAN-melee-class.md slice M1 added {@code melee_fire.yml}.
     * M2 added {@code melee.yml} to this list, and the cell count stayed three. Was {@code exactlyTheThreeFireCellsShip}
     * until U6 (2026-11-29) added {@code melee_undead.yml}, the first cell of another element: FOUR cells, three fire and
     * one undead, beside the two class files.
     *
     * <p><b>2026-12-11 (the seat's all-pairs brief, build/a-all-pairs): ALL 28.</b> Ben: "I'd like to start with opening
     * all 28 pairs". Every one of the four classes in every one of the seven elements, 24 of them on placeholders, beside
     * the same two class files: 30 files, 28 cells. The list is the full grid written out, so a missing or a stray file
     * reds it either way.
     */
    @Test
    void exactlyTheShippedCellsShip() throws IOException {
        File shipped = new File("src/main/resources/content/builds");
        String[] names = shipped.list((d, n) -> n.endsWith(".yml"));
        assertNotNull(names, "the shipped builds directory must be readable");
        java.util.Arrays.sort(names);
        // RESTATED 2026-12-21 (Levitate, update 7 piece o): + summoner.yml, the third class file.
        List<String> grid = new ArrayList<>(List.of("melee.yml", "ranger.yml", "summoner.yml"));
        for (String c : List.of("mage", "melee", "ranger", "summoner")) {
            // 2026-12-20 (Update 6 piece one: Kinetic is no longer a class element): kinetic is not in the grid.
            for (String e : List.of("fire", "nature", "undead", "void", "water", "wither")) grid.add(c + "_" + e + ".yml");
        }
        java.util.Collections.sort(grid);
        assertEquals(27, grid.size(), "CONTROL: 24 cells and three class files (28 until 2026-12-20, Update 6 piece one; 26 until 2026-12-21, Levitate)");
        assertEquals(grid, List.of(names));
        for (String name : names) copyBundled(name);
        PoolRegistry registry = load(BUNDLED_ABILITY);
        assertTrue(warnings.isEmpty(), warningText());
        assertEquals(24, registry.size());   // was 28 until 2026-12-20 (Update 6 piece one)
    }

    /**
     * U6 (the seat, 2026-11-29): THE UNDEAD MELEE CELL, as shipped beside the class file. Harvester the ultimate; Hunger
     * and the class-wide Sunder the actives; the shared five fragments and the two souls fragments (SEVEN for four
     * slots); ONE aspect, Thrash, on Sunder; the default Harvester / [Sunder, Hunger]. And the Fire Melee offers neither
     * souls fragment nor Thrash.
     */
    @Test
    void theUndeadMeleeCellAsShipped() throws IOException {
        copyBundled("melee.yml");
        copyBundled("melee_fire.yml");
        copyBundled("melee_undead.yml");
        PoolRegistry registry = load(BUNDLED_ABILITY);
        assertTrue(warnings.isEmpty(), warningText());
        PoolDefinition undead = registry.find("melee", "undead").orElseThrow();
        assertEquals("<dark_green>Undead Melee</dark_green>", undead.displayName());
        assertEquals(List.of("harvester"), undead.ultimates());
        assertTrue(undead.actives().containsAll(List.of("hunger", "sunder")) && undead.actives().size() == 2,
                undead.actives().toString());
        assertEquals(List.of("fragment_vigor", "fragment_focus", "fragment_keen", "fragment_mending", "fragment_ward",
                "fragment_soul_vessel", "fragment_reaper"), undead.fragments());
        assertEquals(List.of("thrash"), undead.aspects());
        assertEquals(new io.github.butterflysmp.rpg.core.build.Loadout("harvester", "sunder", "hunger"), undead.defaultLoadout());
        PoolDefinition fire = registry.find("melee", "fire").orElseThrow();
        assertTrue(fire.fragments().stream().noneMatch(f -> f.equals("fragment_soul_vessel") || f.equals("fragment_reaper")),
                "the souls fragments are offered ONLY by the Undead Melee: " + fire.fragments());
        assertTrue(!fire.aspects().contains("thrash"), fire.aspects().toString());
        // ONE aspect and SEVEN fragments through BuildRules: nothing counts them; the second aspect slot offers nothing
        // once Thrash is held, and every fragment is offered to an empty slot.
        assertEquals(List.of(), io.github.butterflysmp.rpg.core.build.BuildRules.aspectChoices(undead,
                java.util.Arrays.asList("thrash", null), 1));
        assertEquals(7, io.github.butterflysmp.rpg.core.build.BuildRules.fragmentChoices(undead,
                java.util.Arrays.asList(null, null, null, null), 0).size());
    }

    // ------------------------------------------------------------------ section 7.1: the class file

    /**
     * THE CLASS MERGE's row, on the SHIPPED files: without ranger.yml the Fire Ranger pool offers no recall, and
     * its default names it -- so the pool is refused, not quietly short an Active.
     */
    @Test
    void theShippedFireRangerPoolNeedsItsClassFile() throws IOException {
        copyBundled("ranger_fire.yml");
        assertEquals(0, load(BUNDLED_ABILITY).size());
        assertTrue(warningText().contains("recall"), warningText());
    }

    /** Ruling 24: the Mage is offered no Ranger class-wide ability -- and, since slice M1, nor is the Melee. */
    @Test
    void aClassFileReachesOnlyItsOwnClass() throws IOException {
        copyBundled("ranger.yml");
        copyBundled("ranger_fire.yml");
        copyBundled("mage_fire.yml");
        copyBundled("melee.yml");
        copyBundled("melee_fire.yml");
        PoolRegistry registry = load(BUNDLED_ABILITY);
        assertTrue(registry.find("ranger", "fire").orElseThrow().actives().contains("recall"));
        assertFalse(registry.find("mage", "fire").orElseThrow().actives().contains("recall"));
        assertFalse(registry.find("melee", "fire").orElseThrow().actives().contains("recall"));
        assertTrue(registry.find("melee", "fire").orElseThrow().actives().contains("sunder"));
        assertFalse(registry.find("ranger", "fire").orElseThrow().actives().contains("sunder"), "M2: SU1's other half");
        assertFalse(registry.find("mage", "fire").orElseThrow().actives().contains("sunder"));
    }

    /** One fact, one home: an id both class-wide and cell-listed is refused, naming it -- not de-duplicated. */
    @Test
    void anIdBothClassWideAndCellListedRefusesTheCell() throws IOException {
        copyBundled("ranger.yml");
        write("ranger_fire.yml", """
                class: ranger
                element: fire
                ultimates: [solar_flare]
                actives: [recall, solar_lance]
                default:
                  ultimate: solar_flare
                  actives: [recall, solar_lance]
                """);
        assertEquals(0, load(BUNDLED_ABILITY).size());
        assertTrue(warningText().contains("ranger_fire.yml") && warningText().contains("class-wide"), warningText());
    }

    /** The discriminator's guard: a cell file that forgot `element:` is refused, never read as a class file. */
    @Test
    void aCellFileMissingItsElementIsRefusedNotReadAsAClassFile() throws IOException {
        write("ranger_fire.yml", """
                class: ranger
                actives: [recall]
                """);
        assertEquals(0, load(BUNDLED_ABILITY).size());
        assertTrue(warningText().contains("ranger_fire") && warningText().contains("element"), warningText());
    }

    @Test
    void aClassFileCarryingACellKeyIsRefusedByName() throws IOException {
        write("ranger.yml", """
                class: ranger
                actives: [recall]
                fragments: [fragment_vigor]
                """);
        load(BUNDLED_ABILITY);
        assertTrue(warningText().contains("ranger.yml") && warningText().contains("fragments"), warningText());
    }

    @Test
    void aClassFileNamingAnUnknownAbilityIsRefused() throws IOException {
        write("ranger.yml", "class: ranger\nactives: [recall_nowhere]\n");
        load(BUNDLED_ABILITY);
        assertTrue(warningText().contains("recall_nowhere"), warningText());
    }

    @Test
    void aClassFileWithNoCellIsNamed() throws IOException {
        write("ranger.yml", "class: ranger\nactives: [recall]\n");
        assertEquals(0, load(BUNDLED_ABILITY).size());
        assertTrue(warningText().contains("no cell"), warningText());
    }

    // ------------------------------------------------------------------ section 7.3: behaviour fragments

    @Test
    void theBundledFragmentTargetLookupIsNotBlind() {
        assertEquals(java.util.Optional.of("recall"), BUNDLED_FRAGMENT_TARGET.apply("fragment_ember_cache"));
        assertEquals(java.util.Optional.empty(), BUNDLED_FRAGMENT_TARGET.apply("fragment_vigor"), "a stat fragment");
    }

    /** A behaviour fragment on an ability the pool does not offer is refused: it could never be active there. */
    @Test
    void aBehaviourFragmentOnAnAbilityThePoolDoesNotOfferIsRefused() throws IOException {
        write("mage_fire.yml", """
                class: mage
                element: fire
                ultimates: [smolder]
                actives: [shatter_step, purify]
                fragments: [fragment_vigor, fragment_ember_cache]
                default:
                  ultimate: smolder
                  actives: [shatter_step, purify]
                """);
        assertEquals(0, load(BUNDLED_ABILITY).size());
        assertTrue(warningText().contains("fragment_ember_cache") && warningText().contains("recall"), warningText());
        assertFalse(warningText().contains("fragment_vigor ("), "and not the stat fragment: " + warningText());
    }

    @Test
    void aPoolNamingAnUnknownAbilityIsRefusedByName() throws IOException {
        write("ranger_fire.yml", """
                class: ranger
                element: fire
                ultimates: [sunfall]
                actives: [recall, solar_lance]
                default:
                  ultimate: sunfall
                  actives: [recall, solar_lance]
                """);

        PoolRegistry registry = load(BUNDLED_ABILITY);

        assertEquals(0, registry.size());
        assertTrue(warningText().contains("ranger_fire.yml"), warningText());
        assertTrue(warningText().contains("sunfall"), "the refusal names the missing id: " + warningText());
    }

    @Test
    void aDefaultOutsideTheListsIsRefused() throws IOException {
        write("mage_fire.yml", """
                class: mage
                element: fire
                ultimates: [smolder]
                actives: [shatter_step, purify]
                default:
                  ultimate: smolder
                  actives: [shatter_step, solar_lance]
                """);
        assertEquals(0, load(BUNDLED_ABILITY).size());
        assertTrue(warningText().contains("solar_lance"), warningText());
    }

    @Test
    void anAbilityInBothListsIsRefused() throws IOException {
        write("mage_fire.yml", """
                class: mage
                element: fire
                ultimates: [purify]
                actives: [shatter_step, purify]
                default:
                  ultimate: purify
                  actives: [shatter_step, purify]
                """);
        assertEquals(0, load(BUNDLED_ABILITY).size());
        assertTrue(warningText().contains("both an ultimate and an active"), warningText());
    }

    @Test
    void aDefaultWithoutExactlyTwoActivesIsRefused() throws IOException {
        write("mage_fire.yml", """
                class: mage
                element: fire
                ultimates: [smolder]
                actives: [shatter_step, purify]
                default:
                  ultimate: smolder
                  actives: [shatter_step]
                """);
        assertEquals(0, load(BUNDLED_ABILITY).size());
        assertTrue(warningText().contains("exactly 2"), warningText());
    }

    /** Fail-soft: one bad file costs one cell, not the others. */
    @Test
    void aBadFileSkipsOnlyItself() throws IOException {
        copyBundled("ranger.yml");
        copyBundled("ranger_fire.yml");
        write("mage_fire.yml", "class: mage\nelement: fire\n");
        PoolRegistry registry = load(BUNDLED_ABILITY);
        assertEquals(1, registry.size());
        assertTrue(registry.find("ranger", "fire").isPresent());
    }
}
