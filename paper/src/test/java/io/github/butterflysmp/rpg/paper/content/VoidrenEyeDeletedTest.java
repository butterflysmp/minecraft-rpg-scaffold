package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.catalogue.CatalogueListing;
import io.github.butterflysmp.rpg.core.weapon.RefreshVerdict;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE VOIDREN EYE WEAPON IS DELETED (the seat's brief for update 5, 2026-12-19; Ben, 2026-12-19: "Bring the Voidren armor
 * set over from the old repo and move the voidren heart summon weapon into the set bonus again. This means the weapon
 * will not exist anymore. There is no copies of it on the test server or the live server so no need to worry about what
 * happens to it."). It replaces the weapon's own content test, as {@code DevBowDeletedTest} replaced the Dev Bow's on
 * 2026-12-07. The Eye itself, {@code voidren_eye_guardian}, still ships: the Voidren armour set keeps it
 * ({@code VoidrenSetContentTest}).
 *
 * <p>No conversion is built: Ben has ruled that no copy exists. What a copy would do is READ, and held here on the
 * shipped content:
 * <ul>
 *   <li>the join's refresh ({@code GearRefresher.rebuild}) takes the {@code Dangling} arm: the item is LEFT UNTOUCHED and
 *       one {@code warnOnce} names the id;</li>
 *   <li>{@code /rpg give voidren_eye} finds it in no registry and answers as for any unknown id
 *       ({@code RpgCommand}: "Unknown weapon, shield, armor, tool or accessory: voidren_eye");</li>
 *   <li>the Catalogue lists only shipped gear ({@code CatalogueListing.of}), so it has no entry.</li>
 * </ul>
 */
class VoidrenEyeDeletedTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final WeaponRegistry WEAPONS;

    static {
        Logger quiet = Logger.getLogger("VoidrenEyeDeletedTest-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        WEAPONS = new WeaponLoader(quiet).loadAll(CONTENT.resolve("weapons").toFile());
    }

    @Test
    void theFileIsGoneAndTheRegistryHasNoVoidrenEye() {
        assertFalse(Files.exists(CONTENT.resolve("weapons").resolve("voidren_eye.yml")));
        assertTrue(WEAPONS.find("voidren_eye").isEmpty());
        assertTrue(WEAPONS.find("blaze_lantern").isPresent(), "control: the registry is the shipped one");
        assertTrue(Files.exists(CONTENT.resolve("summons").resolve("voidren_eye_guardian.yml")),
                "the Eye's summon file stays: the Voidren set keeps it");
    }

    /** The join's refresh: DANGLING, naming the id, never a remint into another weapon and never "not ours". */
    @Test
    void aLeftoverItemIsDanglingAndLeftAsItIs() {
        RefreshVerdict verdict = RefreshVerdict.decide("voidren_eye", WEAPONS);
        assertEquals("voidren_eye", assertInstanceOf(RefreshVerdict.Dangling.class, verdict).id());
        assertInstanceOf(RefreshVerdict.Remint.class, RefreshVerdict.decide("blaze_lantern", WEAPONS),
                "control: the Blaze Lantern re-mints");
    }

    /** The Catalogue lists the shipped gear, so no entry is the deleted weapon. */
    @Test
    void theCatalogueHasNoEntryForIt() {
        var listing = CatalogueListing.of(CatalogueShippedContent.gear());
        assertTrue(listing.stream().noneMatch(e -> e.id().equals("voidren_eye")));
        assertTrue(listing.stream().anyMatch(e -> e.id().equals("voidren_helmet")), "control: a Voidren piece is listed");
    }

    /**
     * No shipped content names the weapon's id as an item (a loot pool, a recipe, a world drop); only the summon and its
     * visual keep the {@code voidren_eye_} prefix, and comments. Its material, popped chorus fruit, was no content's
     * when the weapon was deleted (2026-12-19). Since 2026-12-20 (the Blast Fungus item piece) it is the Blast Fungus's,
     * and that one line is what this row now holds: no OTHER content names it. (Update 6 tidy, T1: this javadoc still
     * said "is no content's now".)
     */
    @Test
    void noContentNamesItsIdOrItsMaterial() throws IOException {
        List<String> naming = new ArrayList<>();
        List<String> chorus = new ArrayList<>();
        int read = 0;
        try (Stream<Path> files = Files.walk(CONTENT)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".yml")).sorted().toList()) {
                read++;
                for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                    String code = line.contains("#") ? line.substring(0, line.indexOf('#')) : line;
                    if (code.matches(".*\\bvoidren_eye\\b(?!_).*")) naming.add(p.getFileName() + ": " + line.trim());
                    if (code.contains("popped_chorus_fruit")) chorus.add(p.getFileName() + ": " + line.trim());
                }
            }
        }
        assertTrue(read > 100, "CONTROL: the walk read the content (" + read + ")");
        assertEquals(List.of(), naming);
        // RESTATED 2026-12-20 (the Blast Fungus item piece; Ben: "something that isn't place-able"): the Blast Fungus is
        // now carried in popped chorus fruit, the one line that names it. Was List.of(): the Eye's material was no content's.
        assertEquals(List.of("blast_fungus.yml: material: popped_chorus_fruit"), chorus);
        assertTrue("    summon: voidren_eye_guardian".matches(".*\\bvoidren_eye\\b(?!_).*") == false
                        && "      epic: [knell_beam, voidren_eye]".matches(".*\\bvoidren_eye\\b(?!_).*"),
                "CONTROL: the needle skips the summon's id and finds the weapon's");
    }
}
