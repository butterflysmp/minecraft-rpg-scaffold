package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.weapon.RideAbility;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE {@code riding:} KEY (the Summoner lore piece, 2026-12-21): read, ordered, attached with the summon, and refused by
 * name in each way {@code WeaponLoader.riding} and {@code WeaponLoader.resolveSummon} refuse it. This test alone reaches
 * the refusing arms: no shipped file is refused.
 */
class WeaponLoaderRidingTest {

    static final String CONTENT = "src/main/resources/content/";

    static List<String> warnings = new ArrayList<>();

    static Logger log() {
        warnings = new ArrayList<>();
        Logger l = Logger.getAnonymousLogger();
        l.setUseParentHandlers(false);
        l.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return l;
    }

    static SummonRegistry summons() {
        return new SummonLoader(Logger.getAnonymousLogger(), key -> true).loadAll(new File(CONTENT, "summons"));
    }

    /** The shipped whistle with its riding: block replaced, alone in a fresh weapons folder; its warnings, its load. */
    static io.github.butterflysmp.rpg.core.weapon.WeaponRegistry loadWhistle(String riding) throws IOException {
        String yml = Files.readString(Path.of(CONTENT, "weapons", "bone_whistle.yml"), StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
        int at = yml.indexOf("\nriding:\n");
        assertTrue(at > 0, "CONTROL: the shipped whistle has a riding: block");
        Path dir = Files.createTempDirectory("sl-weapons");
        Files.writeString(dir.resolve("bone_whistle.yml"), yml.substring(0, at + 1) + riding, StandardCharsets.UTF_8);
        return WeaponLoader.resolving(log(), summons()::find).loadAll(dir.toFile());
    }

    @Test
    void theShippedWhistleCarriesItsSummonAndItsTwoBlocksInOrder() throws IOException {
        var w = loadWhistle("riding:\n  leap:\n    name: \"L\"\n  bite:\n    name: \"B\"\n    description:\n      - \"d\"\n")
                .find("bone_whistle").orElseThrow();
        assertEquals("bone_whistle_wolf", w.summon().orElseThrow().id());
        assertEquals(List.of(RideAbility.BITE, RideAbility.LEAP), w.riding().stream().map(r -> r.ability()).toList(),
                "RideAbility's order, whatever the file's");
        assertEquals(List.of("d"), w.riding().get(0).description());
        assertTrue(warnings.isEmpty(), "no warning: " + warnings);
    }

    @Test
    void aRidingAbilityWithNoBlockIsRefused() throws IOException {
        assertTrue(loadWhistle("riding:\n  bite:\n    name: \"B\"\n").find("bone_whistle").isEmpty());
        assertEquals(List.of("Skipping malformed weapon 'bone_whistle.yml': weapon 'bone_whistle' gives no riding: block"
                + " to 'leap', which its summon 'bone_whistle_wolf' authors while ridden"), warnings.subList(0, 1));
    }

    @Test
    void aBlockTheSummonDoesNotAuthorIsRefused() throws IOException {
        loadWhistle("riding:\n  bite:\n    name: \"B\"\n  leap:\n    name: \"L\"\n  fireball:\n    name: \"F\"\n");
        assertEquals("Skipping malformed weapon 'bone_whistle.yml': weapon 'bone_whistle' riding: names 'fireball',"
                + " which its summon 'bone_whistle_wolf' does not author while ridden", warnings.get(0));
    }

    @Test
    void aKeyThatNamesNoRidingAbilityIsRefused() throws IOException {
        loadWhistle("riding:\n  burst:\n    name: \"X\"\n");
        assertEquals("Skipping malformed weapon 'bone_whistle.yml': weapon 'bone_whistle' riding: key 'burst' names no"
                + " riding ability (one of fireball, bite, leap)", warnings.get(0));
    }

    @Test
    void aBlockWithNoNameIsRefusedAndAnUnknownInnerKeyWarned() throws IOException {
        loadWhistle("riding:\n  bite:\n    description:\n      - \"d\"\n  leap:\n    name: \"L\"\n");
        assertEquals("Skipping malformed weapon 'bone_whistle.yml': riding block 'bite' has no name", warnings.get(0));
        loadWhistle("riding:\n  bite:\n    name: \"B\"\n    nmae: \"x\"\n  leap:\n    name: \"L\"\n");
        assertEquals("weapon 'bone_whistle' riding 'bite' has unknown key 'nmae'; it is read by nothing and will be"
                + " ignored.", warnings.get(0));
    }

    /** R3 (a), the seat's amendment 1, 2026-12-21: two keys naming one riding ability are refused, never overwritten. */
    @Test
    void twoKeysNamingOneRidingAbilityAreRefused() throws IOException {
        assertTrue(loadWhistle("riding:\n  bite:\n    name: \"B\"\n  Bite:\n    name: \"B2\"\n  leap:\n    name: \"L\"\n")
                .find("bone_whistle").isEmpty());
        assertEquals("Skipping malformed weapon 'bone_whistle.yml': weapon 'bone_whistle' riding: keys 'bite' and 'Bite'"
                + " both name the riding ability 'bite'", warnings.get(0));
    }

    /** R3 (b): a description that is not a list is refused, not ignored. A block with no description stays legal. */
    @Test
    void aDescriptionThatIsNotAListIsRefusedAndNoneIsLegal() throws IOException {
        assertTrue(loadWhistle("riding:\n  bite:\n    name: \"B\"\n    description: \"one line\"\n  leap:\n    name: \"L\"\n")
                .find("bone_whistle").isEmpty());
        assertEquals("Skipping malformed weapon 'bone_whistle.yml': weapon 'bone_whistle' riding 'bite' has a"
                + " description: that is not a YAML list (one '- ' item per line)", warnings.get(0));
        var w = loadWhistle("riding:\n  bite:\n    name: \"B\"\n  leap:\n    name: \"L\"\n").find("bone_whistle").orElseThrow();
        assertEquals(List.of(), w.riding().get(0).description(), "no description: is legal, and reads as none");
        assertTrue(warnings.isEmpty(), "and warns nothing: " + warnings);
    }

    @Test
    void ridingOnAWeaponThatCastsNoSummonIsRefused() throws IOException {
        String yml = Files.readString(Path.of(CONTENT, "weapons", "boltor.yml"), StandardCharsets.UTF_8);
        Path dir = Files.createTempDirectory("sl-weapons");
        Files.writeString(dir.resolve("boltor.yml"), yml + "\nriding:\n  bite:\n    name: \"B\"\n", StandardCharsets.UTF_8);
        WeaponLoader.resolving(log(), summons()::find).loadAll(dir.toFile());
        assertEquals("Skipping malformed weapon 'boltor.yml': weapon 'boltor' declares riding: but casts no summon",
                warnings.get(0));
    }

    @Test
    void aSummonNoFileDefinesIsRefusedByTheResolvingForm() throws IOException {
        Path dir = Files.createTempDirectory("sl-weapons");
        Files.copy(Path.of(CONTENT, "weapons", "mini_golem_seeds.yml"), dir.resolve("mini_golem_seeds.yml"));
        var none = new SummonRegistry();
        assertTrue(WeaponLoader.resolving(log(), none::find).loadAll(dir.toFile()).find("mini_golem_seeds").isEmpty());
        assertEquals("Skipping malformed weapon 'mini_golem_seeds.yml': weapon 'mini_golem_seeds' names summon"
                + " 'mini_golem', which no file in content/summons defines", warnings.get(0));
    }
}
