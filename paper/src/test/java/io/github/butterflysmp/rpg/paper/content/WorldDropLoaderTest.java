package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.loot.WorldDropRule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * W1 (the seat's loot brief, 2026-12-15): THE LOADER REFUSES BY NAME. Each refusal is CAUSED here: bad content is
 * authored, the real walk runs, and the warning is read by its text. Every refusal arm is reached only by this test;
 * no shipped content reaches any of them.
 */
class WorldDropLoaderTest {

    @TempDir
    Path dir;

    private final List<String> lines = WorldDropFixtures.newLines();

    private static final String RULE = """
              - source: chest
                applies_to: [simple_dungeon]
                item: bone_club
                chance: 0.20
                ruled: 'BEN 2026-12-15: "test"'
            """;

    private List<WorldDropRule> load(String yaml) throws IOException {
        Files.writeString(dir.resolve("drops.yml"), yaml, StandardCharsets.UTF_8);
        return WorldDropFixtures.loader(WorldDropFixtures.capturing(lines)).loadAll(dir.toFile());
    }

    /** One refused file: no rules, one WARNING naming the file and carrying {@code reason}, and no Loaded line. */
    private void refused(String yaml, String reason) throws IOException {
        List<WorldDropRule> rules = load(yaml);
        assertEquals(List.of(), rules, "a refused file contributes no rule");
        assertEquals(1, lines.size(), lines.toString());
        String w = lines.get(0);
        assertTrue(w.startsWith("WARNING Refusing world drops 'drops' in drops.yml: "), w);
        assertTrue(w.contains(reason), "expected '" + reason + "' in: " + w);
    }

    @Test
    void theFixturesAreTheListsQ2AndQ4Read() {
        assertEquals(90, WorldDropFixtures.MOBS.size());
        assertEquals(58, WorldDropFixtures.CHESTS.size());
    }

    @Test
    void aGoodFileLoadsAndSaysHowManyRulesForHowManySources() throws IOException {
        List<WorldDropRule> rules = load("rules:\n" + RULE + """
              - source: barter
                item: blast_fungus
                chance: 0.05
                ruled: 'x'
            """);
        assertEquals(2, rules.size());
        assertEquals(List.of("INFO Loaded world drops 'drops': 2 rules for 2 sources [barter, chest:simple_dungeon]"),
                lines);
    }

    @Test
    void anUnknownItemIsRefusedByName() throws IOException {
        refused("rules:\n" + RULE.replace("bone_club", "no_such_item"), "names an unknown item 'no_such_item'");
    }

    @Test
    void aDevItemIsRefusedByName() throws IOException {
        assertTrue(WorldDropFixtures.dev("keen_charm") && WorldDropFixtures.ships("keen_charm"),
                "the fixture: keen_charm is a shipped dev item, so only the dev check can refuse it");
        refused("rules:\n" + RULE.replace("bone_club", "keen_charm"),
                "names 'keen_charm', a dev item slated for deletion");
    }

    @Test
    void aChanceNotAboveZeroOrAboveOneIsRefused() throws IOException {
        refused("rules:\n" + RULE.replace("chance: 0.20", "chance: 0"), "chance 0.0 is not above 0 and at most 1");
        lines.clear();
        refused("rules:\n" + RULE.replace("chance: 0.20", "chance: 1.5"), "chance 1.5 is not above 0 and at most 1");
        lines.clear();
        refused("rules:\n" + RULE.replace("chance: 0.20", "chance: '20%'"), "needs a number 'chance:'");
    }

    @Test
    void aMobTypeTheServerDoesNotKnowIsRefusedByName() throws IOException {
        refused("rules:\n" + RULE.replace("source: chest", "source: mob_death").replace("simple_dungeon", "skelton"),
                "names a mob type the server does not know: 'skelton'");
        lines.clear();
        refused("rules:\n" + RULE.replace("source: chest", "source: mob_death").replace("simple_dungeon", "player"),
                "names a mob type the server does not know: 'player'");
    }

    @Test
    void aChestTableTheServerDoesNotKnowIsRefusedByName() throws IOException {
        refused("rules:\n" + RULE.replace("simple_dungeon", "stronghold_libary"),
                "names a chest table the server does not know: 'minecraft:chests/stronghold_libary'");
    }

    @Test
    void anUnknownSourceKindIsRefusedByName() throws IOException {
        refused("rules:\n" + RULE.replace("source: chest", "source: fishing"),
                "has an unknown source 'fishing', expected one of [mob_death, chest, barter]");
    }

    /** #556's Q6: the cascade's loader ignores an unknown key silently. This one refuses it, in a rule and at the top. */
    @Test
    void anUnknownKeyIsRefusedByNameNotIgnored() throws IOException {
        refused("rules:\n" + RULE + "    where: nether\n", "rule 1 has an unknown key 'where'");
        lines.clear();
        refused("rules:\n" + RULE + "rolls: 2\n", "unknown key 'rolls'");
    }

    /**
     * FOUND ON THIS BRANCH'S FIRST RUN: the key was first {@code on:}, and YAML 1.1 (SnakeYAML, under Bukkit's
     * YamlConfiguration) reads a bare {@code on} as the boolean true. The unknown-key refusal caught it, naming 'true'.
     */
    @Test
    void aRuleWrittenWithOnIsRefusedBecauseYamlReadsItAsTrue() throws IOException {
        refused("rules:\n" + RULE.replace("applies_to: [", "on: ["), "rule 1 has an unknown key 'true'");
    }

    @Test
    void aBarterNamingAKeyAndAChestNamingNoneAreRefused() throws IOException {
        refused("rules:\n" + RULE.replace("source: chest", "source: barter"), "a barter names no key");
        lines.clear();
        refused("rules:\n" + RULE.replace("    applies_to: [simple_dungeon]\n", ""), "names what it applies to in 'applies_to:'");
    }

    @Test
    void aRuleWithoutItsRulingIsRefused() throws IOException {
        refused("rules:\n" + RULE.replace("    ruled: 'BEN 2026-12-15: \"test\"'\n", ""), "needs 'ruled:'");
    }

    /** A discovery that finds nothing says so. */
    @Test
    void anEmptyFolderSaysNoWorldDropsLoad() {
        List<WorldDropRule> rules = WorldDropFixtures.loader(WorldDropFixtures.capturing(lines))
                .loadAll(dir.resolve("absent").toFile());
        assertEquals(List.of(), rules);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).startsWith("WARNING No world drop file under ") && lines.get(0).endsWith(
                ": NO world drops are loaded"), lines.get(0));
    }
}
