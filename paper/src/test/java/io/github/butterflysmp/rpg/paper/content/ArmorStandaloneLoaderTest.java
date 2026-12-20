package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E1 (the seat's brief, 2026-12-19): THE STANDALONE ARMOUR FILE, one {@code piece:} of no set, beside the four-piece tier.
 * Every refusal is CAUSED here with authored bad content and read back by its warning's text.
 */
class ArmorStandaloneLoaderTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();

    private Logger log() {
        Logger log = Logger.getLogger("ArmorStandaloneLoaderTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private ArmorRegistry load(String name, String yaml) throws IOException {
        Files.writeString(dir.resolve(name), yaml, StandardCharsets.UTF_8);
        return new ArmorLoader(log()).loadAll(new File(dir.toString()));
    }

    private static final String WING = "rarity: rare\npiece:\n  slot: chest\n  material: elytra\n  display_name: \"Wing\"\n";

    @Test
    void aStandalonePieceLoadsAsOnePieceOfNoSet() throws IOException {
        ArmorRegistry r = load("wing.yml", WING + "  defense: 0\n  unscored: true\n  wear: glide\n  footer_noun: \"Wing\"\n");
        assertEquals(1, r.size(), "one piece: " + warnings);
        ArmorDefinition p = r.find("elytra").orElseThrow();
        assertEquals(ArmorSlot.CHEST, p.slot());
        assertEquals(Rarity.RARE, p.rarity());
        assertEquals(Optional.empty(), p.set(), "no set");
        assertEquals(List.of(), p.setBonus());
        assertTrue(p.unscored());
        assertEquals(ArmorDefinition.Wear.GLIDE, p.wear());
        assertEquals(Optional.of("Wing"), p.footerNoun());
        assertEquals(List.of(), warnings);
    }

    @Test
    void absentTheElytrasKeysAPieceIsScoredWornByHitsAndFooteredByItsSlot() throws IOException {
        ArmorDefinition p = load("wing.yml", WING).find("elytra").orElseThrow();
        assertFalse(p.unscored());
        assertEquals(ArmorDefinition.Wear.HIT, p.wear());
        assertEquals(Optional.empty(), p.footerNoun());
    }

    /** Each bad file, and the words its refusal must carry. */
    private void refused(String yaml, String... words) throws IOException {
        warnings.clear();
        ArmorRegistry r = load("wing.yml", yaml);
        assertEquals(0, r.size(), "refused whole: " + yaml);
        // The refusal, then the loader's own tally line ("1 armor tier file(s) were skipped, ...").
        assertEquals(2, warnings.size(), warnings.toString());
        assertTrue(warnings.get(1).startsWith("1 armor tier file(s) were skipped"), warnings.toString());
        String w = warnings.get(0);
        assertTrue(w.startsWith("Skipping malformed armor tier 'wing.yml': "), w);
        assertTrue(w.endsWith(" -- this file defines 1 piece, and it is now missing."), w);
        for (String word : words) assertTrue(w.contains(word), "'" + word + "' in: " + w);
    }

    @Test
    void bothFormsInOneFileAreRefusedNamingBothKeys() throws IOException {
        refused(WING + "pieces:\n  head:\n    material: x_helmet\n",
                "armor file 'wing' has both 'piece:' and 'pieces:'");
    }

    @Test
    void aSetBonusOnAStandalonePieceIsRefused() throws IOException {
        refused("set_bonus:\n  - type: defense\n    value: 5\n" + WING,
                "armor file 'wing' is a standalone 'piece:' with a 'set_bonus:'");
        // Mutation (2): drop the set_bonus refusal -> the standalone never reads set_bonus:, so the piece LOADS with the
        // bonus silently ignored -> the size reddens.
    }

    @Test
    void aMissingOrUnknownSlotIsRefusedNamingTheKey() throws IOException {
        refused(WING.replace("  slot: chest\n", ""), "armor file 'wing' piece has no 'slot:'", "[head, chest, legs, feet]");
        refused(WING.replace("slot: chest", "slot: back"), "armor file 'wing' piece has unknown 'slot: back'");
    }

    @Test
    void aPieceThatIsNotASectionIsRefused() throws IOException {
        refused("rarity: rare\npiece: elytra\n", "armor file 'wing' has a 'piece:' that is not a section of keys");
    }

    @Test
    void anUnknownWearAndANonBooleanUnscoredAreRefusedNotDefaulted() throws IOException {
        refused(WING + "  wear: flight\n", "has unknown 'wear: flight'; it must be hit or glide");
        refused(WING + "  unscored: maybe\n", "has an 'unscored:' that is not true/false: maybe");
    }

    /**
     * The seat's amendment 1 (2026-12-19): a file whose LOAD throws costs that file, and the others still load. EXECUTED
     * through the loader's package-private reader seam, with a reader that throws for one file only.
     */
    @Test
    void aFileWhoseLoadThrowsIsSkippedAndTheOthersStillLoad() throws IOException {
        Files.writeString(dir.resolve("wing.yml"), WING, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("broken.yml"), "rarity: rare\n", StandardCharsets.UTF_8);
        java.util.function.Function<File, org.bukkit.configuration.file.YamlConfiguration> reader = f -> {
            if (f.getName().equals("broken.yml")) throw new IllegalStateException("the read itself failed");
            return org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(f);
        };
        ArmorRegistry r = new ArmorLoader(log(), id -> true, id -> true, reader).loadAll(new File(dir.toString()));
        assertEquals(1, r.size(), "the other file still loads: " + warnings);
        assertTrue(r.find("elytra").isPresent());
        assertEquals(List.of("Skipping malformed armor tier 'broken.yml': the read itself failed -- this file could not be"
                        + " read, so the pieces it defines are not known; ALL of them are now missing.",
                        "1 armor tier file(s) were skipped, costing 4 pieces. The server is still running, but those pieces"
                                + " cannot be minted."),
                warnings);
        // Mutation (amendment 1): move the read back out of the try -> the exception escapes loadAll -> reddens.
    }

    @Test
    void aTierFileMissingASlotIsStillRefusedWholeBesideAStandalone() throws IOException {
        Files.writeString(dir.resolve("wing.yml"), WING, StandardCharsets.UTF_8);
        String tier = "rarity: common\npieces:\n"
                + "  head:\n    material: tin_helmet\n"
                + "  chest:\n    material: tin_chestplate\n"
                + "  legs:\n    material: tin_leggings\n";
        Files.writeString(dir.resolve("tin.yml"), tier, StandardCharsets.UTF_8);
        ArmorRegistry r = new ArmorLoader(log()).loadAll(new File(dir.toString()));
        assertEquals(1, r.size(), "the standalone loads; the three-slot tier does not");
        assertTrue(r.find("tin_helmet").isEmpty());
        assertTrue(warnings.contains("Skipping malformed armor tier 'tin.yml': armor tier 'tin' is missing its 'feet' piece"
                + " -- this file defines 4 pieces, and ALL of them are now missing."), warnings.toString());
        // Mutation (1): let a tier file missing a slot load its other three -> reddens here (and in ArmorLoaderTest).
    }
}
