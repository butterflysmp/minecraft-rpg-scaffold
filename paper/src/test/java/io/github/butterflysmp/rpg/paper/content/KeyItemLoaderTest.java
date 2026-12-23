package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.keyitem.KeyItemDefinition;
import io.github.butterflysmp.rpg.core.keyitem.KeyItemRegistry;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E1 (the seat's Eye brief, 2026-12-21): the key items' loader, EXECUTED on the shipped folder and on authored bad files.
 * Every refusal is CAUSED here by a file that presents it, and read by its WARN line's text.
 */
class KeyItemLoaderTest {

    private static final File SHIPPED = WorldDropFixtures.CONTENT.resolve("keys").toFile();
    private static final Set<String> ITEMS = Set.of("ENDER_EYE", "STICK");

    private final List<String> lines = WorldDropFixtures.newLines();

    private KeyItemLoader loader(Set<String> fights, Set<String> gear) {
        return new KeyItemLoader(WorldDropFixtures.capturing(lines), ITEMS::contains, fights::contains, gear::contains);
    }

    @Test
    void theShippedEyeLoadsAsBenGaveIt() {
        KeyItemRegistry r = loader(Set.of("dragon"), Set.of()).loadAll(SHIPPED);
        assertEquals(List.of(new KeyItemDefinition("eye_of_enderman", "Eye of Enderman", Rarity.RARE, "ender_eye", "dragon")),
                r.all());
        assertEquals(List.of("INFO Loaded 1 key item(s) [eye_of_enderman]"), lines);
    }

    /** No flair line: the shipped file authors no flavor: key, and the loader refuses one (Ben's alone). */
    @Test
    void theShippedFileHasNoFlavourAndTheLoaderReadsNone() throws IOException {
        String text = Files.readString(SHIPPED.toPath().resolve("eye_of_enderman.yml"), StandardCharsets.UTF_8);
        assertFalse(text.contains("flavor:"), "no flair line");
        assertFalse(KeyItemLoader.KEYS.contains("flavor"));
        assertEquals(Set.of("name", "rarity", "material", "opens_fight"), KeyItemLoader.KEYS);
    }

    /**
     * RESTATED 2026-12-21 (the seat's amendment 2, P1-1): was aFightThatDoesNotLoadRefusesTheFileByName. A key item whose
     * fight is not loaded STILL LOADS, with one WARNING naming the file, the fight and what follows: refusing it would
     * have taken every world-drop rule with it (WorldDropLoader refuses a file whole for an item that does not ship).
     */
    @Test
    void aFightThatDoesNotLoadStillLoadsTheKeyWithOneWarning() {
        KeyItemRegistry r = loader(Set.of(), Set.of()).loadAll(SHIPPED);
        assertEquals(List.of(new KeyItemDefinition("eye_of_enderman", "Eye of Enderman", Rarity.RARE, "ender_eye", "dragon")),
                r.all());
        assertEquals(List.of("WARNING Key item 'eye_of_enderman.yml' opens fight 'dragon', which is not loaded: the item"
                        + " still loads and drops, and its prompt answers \"No Dragon Fight is loaded.\"",
                "INFO Loaded 1 key item(s) [eye_of_enderman]"), lines);
    }

    /**
     * P1-1, BY THE LOADERS THEMSELVES: with NO fight loaded, the shipped key items load (with the warning) and the shipped
     * drops.yml, which names the Eye, still loads all 17 rules. The world drops are asked of the gear folders and the key
     * items' own registry, as RpgPlugin asks them.
     */
    @Test
    void withNoFightLoadedTheShippedDropsStillLoadAllSeventeenRules() {
        KeyItemRegistry keys = loader(Set.of(), Set.of()).loadAll(SHIPPED);
        lines.clear();
        java.util.function.Predicate<String> gear = id -> List.of("weapons", "shields", "tools", "accessories").stream()
                .anyMatch(d -> Files.isRegularFile(WorldDropFixtures.CONTENT.resolve(d).resolve(id + ".yml")));
        assertFalse(gear.test("eye_of_enderman"), "control: the Eye ships as a key item only, never as gear");
        List<io.github.butterflysmp.rpg.core.loot.WorldDropRule> rules = new WorldDropLoader(
                WorldDropFixtures.capturing(lines), id -> gear.test(id) || keys.find(id).isPresent(),
                WorldDropFixtures::dev, WorldDropFixtures.MOBS::contains, WorldDropFixtures.CHESTS::contains)
                .loadAll(WorldDropFixtures.CONTENT.resolve("loot").resolve("world").toFile());
        // RESTATED 2026-12-23 (u8/a-eye-drop-off; Ben: "Set the Eye of Enderman drop chance to 0%"): 18 -> 17, the Enderman
        // rule removed. The drops file no longer names the Eye; the shipped key item still loads (above), and the name's
        // "Seventeen" is true again.
        assertEquals(17, rules.size(), lines.toString());   // RESTATED 2026-12-22 (+ mob_death:bee, beehive): 17 -> 18; the name keeps "Seventeen"
        assertEquals(1, lines.size(), lines.toString());
        assertTrue(lines.get(0).startsWith("INFO Loaded world drops 'drops': 17 rules for 17 sources ["), lines.toString());   // RESTATED 2026-12-22: 17 -> 18, + mob_death:bee
        assertTrue(keys.find("eye_of_enderman").isPresent(), "the Eye key item still loads");
    }

    private File one(Path dir, String body) throws IOException {
        Files.writeString(dir.resolve("eye_of_enderman.yml"), body, StandardCharsets.UTF_8);
        return dir.toFile();
    }

    private static final String GOOD = "name: \"Eye of Enderman\"\nrarity: rare\nmaterial: ender_eye\nopens_fight: dragon\n";

    @Test
    void eachBadFileIsSkippedByNameAndReason(@TempDir Path dir) throws IOException {
        record Case(String body, String reason) {}
        List<Case> cases = List.of(
                new Case(GOOD + "flavor: \"x\"\n", "unknown key 'flavor'"),
                new Case(GOOD.replace("rarity: rare", "rarity: shiny"), "rarity 'shiny' is not a rarity"),
                new Case(GOOD.replace("material: ender_eye", "material: ender_eyes"), "material 'ender_eyes' names no item"),
                new Case(GOOD.replace("name: \"Eye of Enderman\"\n", ""), "eye_of_enderman needs a 'name:'"),
                new Case(GOOD.replace("opens_fight: dragon\n", ""), "needs an 'opens_fight:'"));
        for (Case c : cases) {
            lines.clear();
            KeyItemRegistry r = loader(Set.of("dragon"), Set.of()).loadAll(one(dir, c.body()));
            assertEquals(0, r.size(), c.reason());
            assertTrue(lines.get(0).startsWith("WARNING Skipping key item 'eye_of_enderman.yml': ")
                    && lines.get(0).contains(c.reason()), lines.toString());
        }
    }

    @Test
    void anIdAGearItemHoldsIsRefused(@TempDir Path dir) throws IOException {
        KeyItemRegistry r = loader(Set.of("dragon"), Set.of("eye_of_enderman")).loadAll(one(dir, GOOD));
        assertEquals(0, r.size());
        assertEquals("WARNING Skipping key item 'eye_of_enderman.yml': the id 'eye_of_enderman' is already a gear item's",
                lines.get(0));
    }

    @Test
    void anEmptyFolderSaysSo(@TempDir Path dir) {
        KeyItemRegistry r = loader(Set.of("dragon"), Set.of()).loadAll(dir.toFile());
        assertEquals(0, r.size());
        assertTrue(lines.get(0).startsWith("WARNING No key item found under "), lines.toString());
    }
}
