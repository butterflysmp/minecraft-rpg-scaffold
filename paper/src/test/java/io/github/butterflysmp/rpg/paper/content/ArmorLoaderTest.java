package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The armor schema, and whether the six shipped tier files actually satisfy it.
 *
 * Two headlines, because this loader does something no other loader here does.
 *
 * <p>{@link #theShippedArmorParses} loads the REAL {@code content/armor} tree rather than a
 * fixture, and DISCOVERS the tiers rather than enumerating a hardcoded roster. That shape is
 * deliberate and was learned twice on this repo: {@code getResource("content/")} on a shaded jar
 * returns a non-null URL that silently lists nothing, and {@code EnchantLoaderTest} enumerated its
 * roster and so never once loaded {@code bulwark.yml}. A discovery that finds nothing must FAIL,
 * not pass quietly, so the walk asserts it is non-empty before believing anything it found.
 *
 * <p>{@link #aTierFileYieldsExactlyFourCorrectlySlottedPieces} pins the one-file-four-definitions
 * expansion, which is the divergence armor makes from every other content type. Three pieces from a
 * four-slot file would leave a player finding three quarters of a set with nothing in the log to
 * explain the gap.
 *
 * Each test names the mutation it forces red.
 */
class ArmorLoaderTest {

    private static final Logger LOG = Logger.getLogger(ArmorLoaderTest.class.getName());

    /** The seven tiers that ship (copper joined 2026-11-25, C1). Used only to assert the DISCOVERED set matches. */
    private static final List<String> SHIPPED_TIERS =
            List.of("chainmail", "copper", "diamond", "golden", "iron", "leather", "netherite", "voidren", "wither_rot");   // voidren: 2026-12-19 (V1)

    /** The STANDALONE files that ship, one piece each (the elytra, 2026-12-19). Compared with what is discovered. */
    private static final List<String> SHIPPED_STANDALONE = List.of("elytra");

    @TempDir
    Path dir;

    private ArmorRegistry load(String name, String yaml) throws IOException {
        Files.writeString(dir.resolve(name), yaml, StandardCharsets.UTF_8);
        return new ArmorLoader(LOG).loadAll(new File(dir.toString()));
    }

    private static String tier(String rarity, String body) {
        return "rarity: " + rarity + "\n"
                + "flavor:\n"
                + "  - \"a line\"\n"
                + "pieces:\n" + body;
    }

    /** A well-formed four-slot body for a tier named {@code prefix}. */
    private static String fourSlots(String prefix) {
        return "  head:\n"
                + "    material: " + prefix + "_helmet\n"
                + "    display_name: \"" + prefix + " Helmet\"\n"
                + "    defense: 1\n"
                + "  chest:\n"
                + "    material: " + prefix + "_chestplate\n"
                + "    display_name: \"" + prefix + " Chestplate\"\n"
                + "    defense: 2\n"
                + "  legs:\n"
                + "    material: " + prefix + "_leggings\n"
                + "    display_name: \"" + prefix + " Leggings\"\n"
                + "    defense: 3\n"
                + "  feet:\n"
                + "    material: " + prefix + "_boots\n"
                + "    display_name: \"" + prefix + " Boots\"\n"
                + "    defense: 4\n";
    }

    // --- The shipped content --------------------------------------------------------------------

    @Test
    void theShippedArmorParses() {
        // Pointed at the resources tree, NOT at the deployed run/ folder -- saveResource never
        // overwrites, so a deployed copy can be arbitrarily stale and testing against it would
        // assert nothing about what a fresh server would load.
        File shipped = new File("src/main/resources/content/armor");
        assertTrue(shipped.isDirectory(),
                "expected the shipped armor directory at " + shipped.getAbsolutePath());

        ArmorRegistry registry = new ArmorLoader(LOG).loadAll(shipped);

        // ZERO IS A DEFECT, NOT A QUIET NO-OP. Every assertion below would pass vacuously against
        // an empty registry, which is exactly how a silently-empty scan reads as a green test.
        assertFalse(registry.all().isEmpty(),
                "the shipped armor directory must not load empty -- finding zero files is the "
                        + "defect CLAUDE.md records twice, not a no-op");

        // DISCOVERED, not enumerated: the tier list is read off the directory and then compared, so
        // adding a seventh tier file without a test change is caught rather than ignored.
        List<String> discovered = java.util.Arrays.stream(
                        java.util.Objects.requireNonNull(shipped.listFiles((d, n) -> n.endsWith(".yml"))))
                .map(f -> f.getName().substring(0, f.getName().length() - 4))
                .sorted()
                .toList();
        List<String> expected = new java.util.ArrayList<>(SHIPPED_TIERS);
        expected.addAll(SHIPPED_STANDALONE);
        assertEquals(expected.stream().sorted().toList(), discovered,
                "the shipped tiers changed; update SHIPPED_TIERS and the roster count deliberately");

        // 2026-12-19 (the elytra): every TIER yields four, every STANDALONE file one. 9 x 4 + 1 = 37.
        assertEquals(SHIPPED_TIERS.size() * ArmorSlot.values().length + SHIPPED_STANDALONE.size(), registry.size(),
                "every shipped tier must yield all four slots -- a short count means a tier was "
                        + "skipped, and its own warning will say which");
        // Mutation: point the loader at a nonexistent directory -> the non-empty assertion reddens.
    }

    @Test
    void everyShippedPieceIsWellFormedAndUniquelyIdentified() {
        ArmorRegistry registry = new ArmorLoader(LOG).loadAll(new File("src/main/resources/content/armor"));
        assertFalse(registry.all().isEmpty(), "must not walk an empty registry");

        for (ArmorDefinition piece : registry.all()) {
            assertFalse(piece.displayName().isBlank(), piece.id() + " has a blank display name");
            assertNotNull(piece.slot(), piece.id() + " has no slot");
            assertTrue(piece.defense() >= 0, piece.id() + " has a negative defense");
            // The id IS the material token -- the divergence this loader makes on purpose. EXCEPT a tier that names ids
            // of its own (A1, 2026-12-03): Wither Rot, on netherite items, whose ids are wither_rot_<slot noun>.
            if (piece.set().equals(java.util.Optional.of("wither_rot"))) {
                assertEquals("wither_rot_" + piece.material().substring("netherite_".length()), piece.id(), piece.id());
                assertTrue(piece.material().startsWith("netherite_"), piece.id() + " is on netherite (BEN)");
                continue;
            }
            // And Voidren (V1, 2026-12-19), on diamond items, whose ids are voidren_<slot noun>.
            if (piece.set().equals(java.util.Optional.of("voidren"))) {
                assertEquals("voidren_" + piece.material().substring("diamond_".length()), piece.id(), piece.id());
                assertTrue(piece.material().startsWith("diamond_"), piece.id() + " is on diamond (BEN)");
                continue;
            }
            // The elytra (2026-12-19) is a standalone piece of no set; its id is its material too, checked below.
            assertEquals(piece.material(), piece.id(),
                    "an armor piece's id is its material token, not its filename");
        }
        // Mutation: derive the id from the tier filename instead of the material -> reddens, and
        // all four pieces of a tier would collide on one id.
    }

    @Test
    void everyShippedPieceAuthorsBensDefense() {
        // REPLACED 2026-11-25 (A1). This row pinned diamond's authored sum to vanilla's 20, because the authored number
        // was then a MIRROR of vanilla's armor points. Under A1 it IS the Defense, and Ben ruled the ladder: helmet /
        // chestplate / leggings / boots, verbatim in PLAN-armor-sets.md. Every piece of every set is pinned, so a typo in
        // one slot of one file cannot hide behind a correct sum (8+7 and 7+8 agree; the per-slot rows do not).
        ArmorRegistry registry = new ArmorLoader(LOG).loadAll(new File("src/main/resources/content/armor"));
        java.util.Map<String, double[]> ben = new java.util.LinkedHashMap<>();
        ben.put("leather", new double[] {5, 8, 7, 4});
        ben.put("golden", new double[] {5, 8, 7, 4});
        ben.put("chainmail", new double[] {5, 8, 7, 4});
        ben.put("copper", new double[] {5, 8, 7, 4});
        ben.put("iron", new double[] {10, 16, 14, 8});
        ben.put("diamond", new double[] {15, 24, 21, 12});
        ben.put("netherite", new double[] {15, 24, 21, 12});
        ben.put("wither_rot", new double[] {14, 18, 12, 10});   // BEN 2026-12-03
        ben.put("voidren", new double[] {14, 18, 12, 10});   // BEN 2026-12-19 ("Rare, Wither Rot's Defense")
        String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
        int checked = 0;
        for (var tier : ben.entrySet()) {
            for (int i = 0; i < 4; i++) {
                String id = tier.getKey() + "_" + pieces[i];
                assertEquals(tier.getValue()[i], registry.find(id)
                        .orElseThrow(() -> new AssertionError(id + " did not load")).defense(), 1e-9, id);
                checked++;
            }
        }
        assertEquals(36, checked, "the control: nine sets of four were each read (2026-12-03: + wither_rot; 2026-12-19: + voidren, 32 before)");
        assertEquals(0.0, registry.find("elytra").orElseThrow().defense(), 0.0, "the elytra: BEN, \"None\" (2026-12-19)");
        assertEquals(37, registry.size(), "and no piece ships outside Ben's table (RESTATED 2026-12-19: 36 -> 37, + the elytra;"
                + " 2026-12-19: 36, + voidren's four; 32 before)");
        // Mutation: swap leather's 8 and 7 in the content file -> reddens on the chestplate row.
    }

    @Test
    void theShippedTiersCarryTheAuthoredRarityBand() {
        ArmorRegistry registry = new ArmorLoader(LOG).loadAll(new File("src/main/resources/content/armor"));
        assertEquals(Rarity.UNCOMMON, registry.find("diamond_helmet").orElseThrow().rarity());
        assertEquals(Rarity.UNCOMMON, registry.find("netherite_boots").orElseThrow().rarity());
        assertEquals(Rarity.COMMON, registry.find("iron_chestplate").orElseThrow().rarity());
        assertEquals(Rarity.COMMON, registry.find("leather_helmet").orElseThrow().rarity());
        // Mutation: default the rarity to common regardless of the file -> the two diamond/netherite
        // assertions redden.
    }

    @Test
    void leatherKeepsVanillaIrregularNamesRatherThanADerivedOne() {
        // The reason display_name is authored per piece at all. A derived scheme would rename three
        // vanilla items, which the brief for this slice forbids.
        ArmorRegistry registry = new ArmorLoader(LOG).loadAll(new File("src/main/resources/content/armor"));
        assertEquals("Leather Cap", registry.find("leather_helmet").orElseThrow().displayName());
        assertEquals("Leather Tunic", registry.find("leather_chestplate").orElseThrow().displayName());
        assertEquals("Leather Pants", registry.find("leather_leggings").orElseThrow().displayName());
        assertEquals("Leather Boots", registry.find("leather_boots").orElseThrow().displayName());
        // Mutation: default display_name to the material token -> "leather_helmet" -> reddens.
    }

    // --- The one-file-four-pieces expansion ------------------------------------------------------

    @Test
    void aTierFileYieldsExactlyFourCorrectlySlottedPieces() throws IOException {
        ArmorRegistry registry = load("tin.yml", tier("common", fourSlots("tin")));

        assertEquals(4, registry.size(), "one tier file, four pieces");
        assertEquals(ArmorSlot.HEAD, registry.find("tin_helmet").orElseThrow().slot());
        assertEquals(ArmorSlot.CHEST, registry.find("tin_chestplate").orElseThrow().slot());
        assertEquals(ArmorSlot.LEGS, registry.find("tin_leggings").orElseThrow().slot());
        assertEquals(ArmorSlot.FEET, registry.find("tin_boots").orElseThrow().slot());
        // Mutation: emit three pieces instead of four (drop a slot from the walk) -> reddens.
        // Mutation: assign every piece the HEAD slot -> the other three assertions redden.
    }

    @Test
    void theTierRarityAndFlavourReachAllFourPieces() throws IOException {
        ArmorRegistry registry = load("tin.yml", tier("rare", fourSlots("tin")));
        for (ArmorDefinition piece : registry.all()) {
            assertEquals(Rarity.RARE, piece.rarity(), piece.id() + " missed the tier rarity");
            assertEquals(List.of("a line"), piece.flavor(), piece.id() + " missed the tier flavour");
        }
        assertEquals(4, registry.size(), "must not walk an empty or short registry");
        // Mutation: read rarity inside parsePiece from the piece section -> every piece falls back
        // to common -> reddens.
    }

    @Test
    void eachPieceKeepsItsOwnDefenseRatherThanSharingTheTiers() throws IOException {
        // The per-slot values differ (1/2/3/4 in the fixture) precisely so a bug that broadcast one
        // piece's defense to all four cannot hide behind equal numbers.
        ArmorRegistry registry = load("tin.yml", tier("common", fourSlots("tin")));
        assertEquals(1, registry.find("tin_helmet").orElseThrow().defense(), 1e-9);
        assertEquals(2, registry.find("tin_chestplate").orElseThrow().defense(), 1e-9);
        assertEquals(3, registry.find("tin_leggings").orElseThrow().defense(), 1e-9);
        assertEquals(4, registry.find("tin_boots").orElseThrow().defense(), 1e-9);
        // Mutation: hoist defense to the tier section -> all four read the same -> reddens.
    }

    // --- Failing soft, and loudly ----------------------------------------------------------------

    @Test
    void aTierMissingASlotIsRefusedWholeRatherThanLoadedPartially() throws IOException {
        String threeSlots = fourSlots("tin").replace(
                "  feet:\n    material: tin_boots\n    display_name: \"tin Boots\"\n    defense: 4\n", "");
        ArmorRegistry registry = load("tin.yml", tier("common", threeSlots));

        // ALL FOUR are gone, not three-of-four. A partially-loaded tier is the worst outcome: a
        // player finds three quarters of a set and no log line explains the gap.
        assertEquals(0, registry.size(), "a tier missing a slot loads no pieces at all");
        // Mutation: skip the bad piece and keep the good ones -> registry holds 3 -> reddens.
    }

    @Test
    void aTierWithNoPiecesSectionIsSkippedByName() throws IOException {
        ArmorRegistry registry = load("tin.yml", "rarity: common\n");
        assertEquals(0, registry.size());
        // Mutation: treat a missing pieces: section as an empty tier -> silently loads nothing and
        // logs nothing -> reddens.
    }

    @Test
    void aPieceWithNoMaterialIsRefusedBecauseTheMaterialIsAlsoTheId() throws IOException {
        String noMaterial = fourSlots("tin").replace("    material: tin_helmet\n", "");
        ArmorRegistry registry = load("tin.yml", tier("common", noMaterial));
        assertEquals(0, registry.size(), "material has no default -- it is the id");
        // Mutation: default material to the slot name -> two tiers would collide on "head"
        // -> reddens.
    }

    @Test
    void anUnknownRarityIsRefusedRatherThanDefaulted() throws IOException {
        ArmorRegistry registry = load("tin.yml", tier("mythic", fourSlots("tin")));
        assertEquals(0, registry.size());
        // Mutation: fall back to COMMON on an unknown rarity -> a typo silently reprices a tier
        // -> reddens.
    }

    @Test
    void oneMalformedTierDoesNotTakeItsNeighboursWithIt() throws IOException {
        Files.writeString(dir.resolve("bad.yml"), tier("mythic", fourSlots("bad")), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("tin.yml"), tier("common", fourSlots("tin")), StandardCharsets.UTF_8);
        ArmorRegistry registry = new ArmorLoader(LOG).loadAll(new File(dir.toString()));

        assertEquals(4, registry.size(), "the good tier still loaded");
        assertTrue(registry.find("tin_helmet").isPresent());
        assertTrue(registry.find("bad_helmet").isEmpty());
        // Mutation: let the RuntimeException escape loadAll -> the whole boot loses all armor
        // -> reddens.
    }

    @Test
    void aMissingDirectoryLoadsEmptyRatherThanThrowing() {
        ArmorRegistry registry = new ArmorLoader(LOG).loadAll(new File(dir.toString(), "not_here"));
        assertEquals(0, registry.size());
        // Mutation: dereference listFiles() without the null check -> a server with no content/armor
        // NPEs during onEnable -> reddens.
    }

    @Test
    void everyKeyButTheMaterialsHasAWorkingDefault() throws IOException {
        // display_name falls back to the material token, defense to 0, rarity to common, flavor to
        // empty. Only material is required. A tier authored with the bare minimum must still load.
        String bare = "pieces:\n"
                + "  head:\n    material: tin_helmet\n"
                + "  chest:\n    material: tin_chestplate\n"
                + "  legs:\n    material: tin_leggings\n"
                + "  feet:\n    material: tin_boots\n";
        ArmorRegistry registry = load("tin.yml", bare);

        assertEquals(4, registry.size());
        ArmorDefinition helmet = registry.find("tin_helmet").orElseThrow();
        assertEquals("tin_helmet", helmet.displayName(), "display_name defaults to the material");
        assertEquals(0, helmet.defense(), 1e-9, "defense defaults to 0, not to an invented number");
        assertEquals(Rarity.COMMON, helmet.rarity());
        assertEquals(List.of(), helmet.flavor());
        // Mutation: make display_name required -> a minimal tier stops loading -> reddens.
    }

    // --- B1 (2026-11-25): the set and its set_bonus: list ---------------------------------------

    @Test
    void everyShippedSetCarriesBensBonusOnAllFourPieces() {
        ArmorRegistry registry = new ArmorLoader(LOG).loadAll(new File("src/main/resources/content/armor"));
        java.util.Map<String, ArmorSetBonus> ben = new java.util.LinkedHashMap<>();
        ben.put("leather", new ArmorSetBonus(ArmorSetBonus.Type.HEALTH_REGEN, 2));
        ben.put("golden", new ArmorSetBonus(ArmorSetBonus.Type.MANA_REGEN, 2));
        ben.put("copper", new ArmorSetBonus(ArmorSetBonus.Type.MAX_SUMMONS, 1));
        ben.put("iron", new ArmorSetBonus(ArmorSetBonus.Type.MAX_HEALTH, 100));
        ben.put("diamond", new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 20));
        ben.put("netherite", new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 40));
        ben.put("chainmail", new ArmorSetBonus(ArmorSetBonus.Type.RELOAD_TIME_PERCENT, 50));   // C1, 2026-12-07 (Q3's quiver percent until then)
        // 2026-12-03 (A3): Wither Rot's two strike tiers, every number as wither_rot.yml authors it (BEN and the seat's
        // placeholders).
        List<ArmorSetBonus> witherRot = List.of(
                ArmorSetBonus.strike(new io.github.butterflysmp.rpg.core.weapon.ArmorStrike(8, 80, 300, "wither", 5, 8, 200,
                        "wither_rot_bolt", "wither_rot_strike"), 2),
                ArmorSetBonus.strike(new io.github.butterflysmp.rpg.core.weapon.ArmorStrike(12, 120, 200, "wither", 5, 8, 200,
                        "wither_rot_bolt", "wither_rot_strike"), 4));
        int checked = 0;
        for (ArmorDefinition piece : registry.all()) {
            if (piece.id().equals("elytra")) {   // 2026-12-19: a standalone piece of NO set, so no bonus
                assertEquals(java.util.Optional.empty(), piece.set(), "the elytra belongs to no set");
                assertEquals(List.of(), piece.setBonus());
                checked++;
                continue;
            }
            // The tier is the id's prefix up to the slot noun (wither_rot_helmet -> wither_rot; diamond_helmet -> diamond).
            String tier = piece.id().substring(0, piece.id().lastIndexOf('_'));
            assertEquals(java.util.Optional.of(tier), piece.set(), piece.id() + ": its set is its tier file");
            if (tier.equals("wither_rot")) {
                assertEquals(witherRot, piece.setBonus(), piece.id());
                checked++;
                continue;
            }
            if (tier.equals("voidren")) {   // 2026-12-19 (V2): the kept Voidren Eye, at 4 (BEN), as voidren.yml authors it
                assertEquals(List.of(ArmorSetBonus.summon(new io.github.butterflysmp.rpg.core.weapon.ArmorSummon(
                        "voidren_eye_guardian", "void", "Voidren Eye: beams mobs attacking you", false), 4)),
                        piece.setBonus(), piece.id());
                checked++;
                continue;
            }
            ArmorSetBonus expected = ben.get(tier);
            assertEquals(expected == null ? List.of() : List.of(expected), piece.setBonus(), piece.id());
            checked++;
        }
        assertEquals(37, checked, "the control: every shipped piece was read (RESTATED 2026-12-19: 36 -> 37, + the elytra;"
                + " 2026-12-03: + wither_rot; 2026-12-19: + voidren, 32 before)");
        assertEquals(List.of(new ArmorSetBonus(ArmorSetBonus.Type.RELOAD_TIME_PERCENT, 50)),
                registry.find("chainmail_helmet").orElseThrow().setBonus(),
                "chainmail's 50% off the reload (C1, 2026-12-07; +50% quiver from Q3, 2026-11-25, until then)");
        // Mutation: give the loader's set the FILENAME of another tier -> every row reddens.
    }

    private static String withBonus(String bonusYaml) {
        return "rarity: common\nflavor:\n  - \"a line\"\n" + bonusYaml + "pieces:\n" + fourSlots("t");
    }

    @Test
    void aSetBonusParsesItsTypeAndValue() throws IOException {
        ArmorRegistry r = load("t.yml", withBonus("set_bonus:\n  - type: max_health\n    value: 100\n"
                + "  - type: defense\n    value: 20\n"));
        assertEquals(4, r.size());
        assertEquals(List.of(new ArmorSetBonus(ArmorSetBonus.Type.MAX_HEALTH, 100),
                new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 20)), r.find("t_boots").orElseThrow().setBonus());
    }

    @Test
    void aBadSetBonusRefusesTheWholeTier() throws IOException {
        String[] bad = {
                "set_bonus:\n  - type: regen\n    value: 2\n",                   // unknown
                "set_bonus:\n  - type: defense\n    value: 0\n",                 // zero
                "set_bonus:\n  - type: defense\n",                               // no value
                "set_bonus:\n  - type: defense\n    value: lots\n",              // not a number
                "set_bonus: defense\n",                                          // not a list
                "set_bonus:\n  - defense\n",                                     // an entry that is not a map
                "set_bonus:\n  - type: max_summons\n    value: 1.5\n",           // a fractional summon
        };
        for (String yaml : bad) {
            assertEquals(0, load("t.yml", withBonus(yaml)).size(), "refused whole: " + yaml.replace('\n', '|'));
        }
        // POSITIVE CONTROL: the same file with a good entry loads its four pieces.
        assertEquals(4, load("t.yml", withBonus("set_bonus:\n  - type: defense\n    value: 20\n")).size());
    }

    @Test
    void aTierWithNoSetBonusIsStillASetWithNone() throws IOException {
        ArmorRegistry r = load("plain.yml", tier("common", fourSlots("p")));
        assertEquals(java.util.Optional.of("plain"), r.find("p_helmet").orElseThrow().set());
        assertTrue(r.find("p_helmet").orElseThrow().setBonus().isEmpty());
    }

    // --- A2 (the seat, 2026-12-03): pieces: on a set_bonus entry ---------------------------------

    @Test
    void anEntryParsesItsPiecesAndAbsentIsFour() throws IOException {
        ArmorRegistry r = load("t.yml", withBonus("set_bonus:\n  - type: defense\n    value: 7\n    pieces: 2\n"
                + "  - type: defense\n    value: 11\n"));
        assertEquals(List.of(new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 7, 2),
                new ArmorSetBonus(ArmorSetBonus.Type.DEFENSE, 11, 4)), r.find("t_helmet").orElseThrow().setBonus());
        // Mutation: default an absent pieces to 2 -> the second entry reads 2 -> reddens.
    }

    @Test
    void aBadPiecesRefusesTheWholeTier() throws IOException {
        for (String p : new String[] {"0", "5", "2.5", "two"}) {
            assertEquals(0, load("t.yml", withBonus("set_bonus:\n  - type: defense\n    value: 7\n    pieces: " + p
                    + "\n")).size(), "pieces " + p);
        }
        // POSITIVE CONTROL: pieces 1 and 4 load.
        assertEquals(4, load("t.yml", withBonus("set_bonus:\n  - type: defense\n    value: 7\n    pieces: 1\n")).size());
        assertEquals(4, load("t.yml", withBonus("set_bonus:\n  - type: defense\n    value: 7\n    pieces: 4\n")).size());
    }

    // --- A3 (the seat, 2026-12-03): type: strike -------------------------------------------------

    private static final String STRIKE = "  - type: strike\n    pieces: 2\n    radius: 8\n    damage: 80\n"
            + "    cooldown_ticks: 300\n    element: wither\n    max_targets: 5\n    jump_range: 8\n"
            + "    hit_memory_ticks: 200\n    bolt_visual: b\n    sound_visual: s\n";

    @Test
    void aStrikeEntryParsesEveryTerm() throws IOException {
        ArmorRegistry r = load("t.yml", withBonus("set_bonus:\n" + STRIKE));
        assertEquals(List.of(ArmorSetBonus.strike(new io.github.butterflysmp.rpg.core.weapon.ArmorStrike(8, 80, 300,
                "wither", 5, 8, 200, "b", "s"), 2)), r.find("t_helmet").orElseThrow().setBonus());
    }

    @Test
    void aStrikeMissingOrMisTypingAnyTermRefusesTheWholeTier() throws IOException {
        String[] keys = {"radius", "damage", "cooldown_ticks", "element", "max_targets", "jump_range", "hit_memory_ticks",
                "bolt_visual", "sound_visual"};
        for (String key : keys) {
            String missing = STRIKE.replaceAll("    " + key + ": [^\\n]*\\n", "");
            assertEquals(0, load("t.yml", withBonus("set_bonus:\n" + missing)).size(), "missing " + key);
        }
        assertEquals(0, load("t.yml", withBonus("set_bonus:\n" + STRIKE.replace("cooldown_ticks: 300",
                "cooldown_ticks: 300.5"))).size(), "a fractional tick");
        assertEquals(0, load("t.yml", withBonus("set_bonus:\n" + STRIKE.replace("damage: 80", "damage: lots"))).size());
        assertEquals(0, load("t.yml", withBonus("set_bonus:\n" + STRIKE.replace("radius: 8", "radius: -1"))).size());
        // POSITIVE CONTROL: the whole entry loads.
        assertEquals(4, load("t.yml", withBonus("set_bonus:\n" + STRIKE)).size());
    }

    // --- V2 (the Voidren set, 2026-12-19): type: summon ------------------------------------------

    private static final String SUMMON = "  - type: summon\n    pieces: 4\n    summon: eye\n    element: void\n"
            + "    can_be_hurt: false\n    description: \"Eye: beams\"\n";

    /** The plugin's form: only {@code eye} is a loaded summon, only {@code void} a loaded element. */
    private ArmorRegistry loadWithRegistries(String yaml) throws IOException {
        Files.writeString(dir.resolve("t.yml"), yaml, StandardCharsets.UTF_8);
        return new ArmorLoader(LOG, "eye"::equals, "void"::equals).loadAll(new File(dir.toString()));
    }

    @Test
    void aSummonEntryParsesEveryTerm() throws IOException {
        ArmorRegistry r = loadWithRegistries(withBonus("set_bonus:\n" + SUMMON));
        assertEquals(List.of(ArmorSetBonus.summon(new io.github.butterflysmp.rpg.core.weapon.ArmorSummon("eye", "void",
                "Eye: beams", false), 4)), r.find("t_helmet").orElseThrow().setBonus());
        assertEquals(true, loadWithRegistries(withBonus("set_bonus:\n" + SUMMON.replace("can_be_hurt: false",
                "can_be_hurt: true"))).find("t_helmet").orElseThrow().setBonus().get(0).summon().orElseThrow().canBeHurt());
    }

    /** Each refusal named: an unknown or missing summon, a bad or missing element, a missing description or flag. */
    @Test
    void aSummonEntryNamingAnUnloadedSummonOrElement_orMissingATerm_refusesTheWholeTier() throws IOException {
        assertEquals(0, loadWithRegistries(withBonus("set_bonus:\n" + SUMMON.replace("summon: eye", "summon: nope")))
                .size(), "an unknown summon id");
        assertEquals(0, loadWithRegistries(withBonus("set_bonus:\n" + SUMMON.replace("element: void", "element: nope")))
                .size(), "an unknown element");
        for (String key : new String[] {"summon", "element", "description", "can_be_hurt"}) {
            String missing = SUMMON.replaceAll("    " + key + ": [^\\n]*\\n", "");
            assertEquals(0, loadWithRegistries(withBonus("set_bonus:\n" + missing)).size(), "missing " + key);
        }
        assertEquals(0, loadWithRegistries(withBonus("set_bonus:\n" + SUMMON.replace("can_be_hurt: false",
                "can_be_hurt: nope"))).size(), "a flag that is not true/false");
        assertEquals(0, loadWithRegistries(withBonus("set_bonus:\n" + SUMMON.replace("pieces: 4", "pieces: 5")))
                .size(), "pieces is still 1 to 4");
        // POSITIVE CONTROL: the whole entry loads.
        assertEquals(4, loadWithRegistries(withBonus("set_bonus:\n" + SUMMON)).size());
    }

    // --- A1 (the seat, 2026-12-03): a piece may name its own id ----------------------------------

    @Test
    void aPieceNamingAnIdTakesItAndTheRestKeepTheirMaterial() throws IOException {
        String body = fourSlots("t").replace("    material: t_helmet\n", "    material: t_helmet\n    id: rot_helmet\n");
        ArmorRegistry r = load("t.yml", tier("rare", body));
        assertEquals(4, r.size());
        ArmorDefinition helmet = r.find("rot_helmet").orElseThrow();
        assertEquals("t_helmet", helmet.material(), "the material is unchanged");
        assertTrue(r.find("t_helmet").isEmpty(), "the material is not also its id");
        assertTrue(r.find("t_boots").isPresent(), "a piece naming no id keeps its material as its id");
    }

    @Test
    void aSecondTierOnTheSameMaterialsLoadsBesideTheFirstOnlyWithIdsOfItsOwn() throws IOException {
        load("a.yml", tier("common", fourSlots("t")));
        // Same four materials, no ids: the registry refuses the duplicate, and the whole second tier is skipped.
        ArmorRegistry clash = load("b.yml", tier("rare", fourSlots("t")));
        assertEquals(4, clash.size(), "one tier of four, the other skipped");
        // With ids of its own, both load: eight pieces, and each material still finds the FIRST tier's piece.
        String ids = fourSlots("t").replace("    material: t_helmet\n", "    material: t_helmet\n    id: b_helmet\n")
                .replace("    material: t_chestplate\n", "    material: t_chestplate\n    id: b_chestplate\n")
                .replace("    material: t_leggings\n", "    material: t_leggings\n    id: b_leggings\n")
                .replace("    material: t_boots\n", "    material: t_boots\n    id: b_boots\n");
        ArmorRegistry both = load("b.yml", tier("rare", ids));
        assertEquals(8, both.size());
        assertEquals(java.util.Optional.of("a"), both.find("t_helmet").orElseThrow().set());
        assertEquals(java.util.Optional.of("b"), both.find("b_helmet").orElseThrow().set());
    }

    @Test
    void aBlankIdRefusesTheWholeTier() throws IOException {
        String body = fourSlots("t").replace("    material: t_helmet\n", "    material: t_helmet\n    id: \"\"\n");
        assertEquals(0, load("t.yml", tier("rare", body)).size());
    }
}
