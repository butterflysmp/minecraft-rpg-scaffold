package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.loot.WorldDropEvent;
import io.github.butterflysmp.rpg.core.loot.WorldDropKind;
import io.github.butterflysmp.rpg.core.loot.WorldDropRule;
import io.github.butterflysmp.rpg.core.loot.WorldDrops;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.DoubleSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SHIPPED FILE, content/loot/world/drops.yml, held to the seat's table of 2026-12-15 (fifteen rules), loaded by the
 * real loader with the shipped content and #556's server lists, then decided by core at each rule's edge.
 */
class WorldDropContentTest {

    private static final File DIR = WorldDropFixtures.CONTENT.resolve("loot").resolve("world").toFile();

    private static final List<String> SHIPWRECK = List.of("shipwreck_map", "shipwreck_supply", "shipwreck_treasure");
    private static final List<String> BASTION = List.of("bastion_bridge", "bastion_hoglin_stable", "bastion_other",
            "bastion_treasure");

    /** The seat's table, as values: kind, on, item, chance. */
    private static final List<WorldDropRule> SEAT = List.of(
            new WorldDropRule(WorldDropKind.MOB_DEATH, List.of("skeleton"), "bone_club", 0.025),
            new WorldDropRule(WorldDropKind.CHEST, List.of("simple_dungeon"), "bone_club", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, SHIPWRECK, "broken_bottle", 0.35),
            new WorldDropRule(WorldDropKind.CHEST, List.of("buried_treasure"), "broken_bottle", 0.45),
            new WorldDropRule(WorldDropKind.BARTER, List.of(), "blast_fungus", 0.05),
            new WorldDropRule(WorldDropKind.CHEST, BASTION, "blast_fungus", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, List.of("desert_pyramid"), "soul_knife", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, List.of("desert_pyramid"), "mana_necklace", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, List.of("buried_treasure"), "mana_necklace", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, SHIPWRECK, "mana_necklace", 0.10),
            new WorldDropRule(WorldDropKind.MOB_DEATH, List.of("piglin_brute"), "clump_of_gold", 0.15),
            new WorldDropRule(WorldDropKind.CHEST, BASTION, "clump_of_gold", 0.10),
            new WorldDropRule(WorldDropKind.CHEST, List.of("stronghold_library"), "healing_tome", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, List.of("end_city_treasure"), "blink_tome", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, List.of("stronghold_library"), "blink_tome", 0.10));

    private final List<String> lines = WorldDropFixtures.newLines();

    private List<WorldDropRule> shipped() {
        return WorldDropFixtures.loader(WorldDropFixtures.capturing(lines)).loadAll(DIR);
    }

    private static DoubleSupplier one(double d) {
        double[] left = {d};
        boolean[] used = {false};
        return () -> {
            if (used[0]) throw new AssertionError("a second draw for one rule");
            used[0] = true;
            return left[0];
        };
    }

    @Test
    void theShippedFileIsTheSeatsFifteenRules() {
        assertEquals(SEAT, shipped());
        assertEquals(List.of("INFO Loaded world drops 'drops': 15 rules for 15 sources [barter, chest:bastion_bridge,"
                + " chest:bastion_hoglin_stable, chest:bastion_other, chest:bastion_treasure, chest:buried_treasure,"
                + " chest:desert_pyramid, chest:end_city_treasure, chest:shipwreck_map, chest:shipwreck_supply,"
                + " chest:shipwreck_treasure, chest:simple_dungeon, chest:stronghold_library, mob_death:piglin_brute,"
                + " mob_death:skeleton]"), lines);
    }

    /** Each shipped rule, at each of its keys, alone: lands just under its chance, misses at it. */
    @Test
    void eachShippedRuleLandsAndMissesAtItsEdge() {
        for (WorldDropRule r : shipped()) {
            for (String key : r.kind() == WorldDropKind.BARTER ? List.of("") : r.on()) {
                WorldDropEvent e = new WorldDropEvent(r.kind(), key, false, true);
                assertEquals(List.of(r), WorldDrops.decide(List.of(r), e, one(Math.nextDown(r.chance()))), r + " " + key);
                assertEquals(List.of(), WorldDrops.decide(List.of(r), e, one(r.chance())), r + " " + key);
            }
        }
    }

    /** The skeleton's Bone Club is 1 in 40: a draw of 0.02 lands it (at 1 in 80, 0.0125, it would not). */
    @Test
    void theSkeletonIsOneInForty() {
        List<WorldDropRule> got = WorldDrops.decide(shipped(),
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "skeleton", false, true), one(0.02));
        assertEquals(List.of("bone_club"), got.stream().map(WorldDropRule::item).toList());
    }

    /** No other mob and no other table: a stray, a wither skeleton, a piglin, the stronghold's other two tables. */
    @Test
    void theCousinsAndTheOtherStrongholdTablesGiveNothing() {
        List<WorldDropRule> rules = shipped();
        DoubleSupplier never = () -> { throw new AssertionError("no rule should be rolled"); };
        for (String mob : List.of("stray", "wither_skeleton", "piglin", "bogged", "zombified_piglin")) {
            assertEquals(List.of(), WorldDrops.decide(rules,
                    new WorldDropEvent(WorldDropKind.MOB_DEATH, mob, false, true), never), mob);
        }
        for (String key : List.of("stronghold_corridor", "stronghold_crossing", "underwater_ruin_big",
                "underwater_ruin_small", "nether_bridge", "jungle_temple")) {
            assertEquals(List.of(), WorldDrops.decide(rules, new WorldDropEvent(WorldDropKind.CHEST, key, false, true),
                    never), key);
        }
    }

    /** Every bastion table carries both bastion rules, every shipwreck table both shipwreck rules. */
    @Test
    void theFourBastionAndThreeShipwreckTablesEachCarryBoth() {
        List<WorldDropRule> rules = shipped();
        for (String key : BASTION) {
            assertEquals(List.of("blast_fungus", "clump_of_gold"), WorldDrops.decide(rules,
                    new WorldDropEvent(WorldDropKind.CHEST, key, false, true), WorldDrops.EVERY_RULE_LANDS)
                    .stream().map(WorldDropRule::item).toList(), key);
        }
        for (String key : SHIPWRECK) {
            assertEquals(List.of("broken_bottle", "mana_necklace"), WorldDrops.decide(rules,
                    new WorldDropEvent(WorldDropKind.CHEST, key, false, true), WorldDrops.EVERY_RULE_LANDS)
                    .stream().map(WorldDropRule::item).toList(), key);
        }
    }

    /** Only Ben's eight items have a source; chainmail and the "no sources for now" items have none. */
    @Test
    void onlyBensEightItemsHaveASource() {
        Set<String> items = new TreeSet<>();
        for (WorldDropRule r : shipped()) items.add(r.item());
        assertEquals(new TreeSet<>(List.of("blast_fungus", "blink_tome", "bone_club", "broken_bottle", "clump_of_gold",
                "healing_tome", "mana_necklace", "soul_knife")), items);
        for (String none : List.of("short_bow", "blaze_lantern", "gilded_slingshot", "gilded_bow", "gilded_crossbow",
                "withered_shortbow", "locust", "revenant_repeater", "knell_beam", "blaze_kings_staff", "dragons_breath",
                "dragons_plume", "chainmail_helmet", "chainmail_chestplate", "chainmail_leggings", "chainmail_boots")) {
            assertFalse(items.contains(none), none);
        }
    }

    /** Each rule is marked with Ben's words of 2026-12-15, and the barter's chance as the seat's placeholder. */
    @Test
    void eachRuleCarriesItsRuling() throws Exception {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(new File(DIR, "drops.yml"));
        List<Map<?, ?>> raw = y.getMapList("rules");
        assertEquals(15, raw.size());
        for (Map<?, ?> m : raw) {
            String ruled = String.valueOf(m.get("ruled"));
            assertTrue(ruled.contains("BEN 2026-12-15: \""), ruled);
            boolean barter = "barter".equals(m.get("source"));
            assertEquals(barter, ruled.startsWith("SEAT PLACEHOLDER 2026-12-15, OPEN FOR BEN"), ruled);
        }
        assertTrue(Files.readString(new File(DIR, "drops.yml").toPath(), StandardCharsets.UTF_8)
                .contains("Chainmail is not touched"));
    }
}
