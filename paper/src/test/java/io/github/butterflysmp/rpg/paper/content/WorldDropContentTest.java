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
 *
 * <p>RESTATED 2026-12-18 (Ben: Blaze Lantern from blazes): SIXTEEN rules. Ben, verbatim: "1 in 40 from blazes for the
 * Blaze lantern" (mob_death:blaze, blaze_lantern, 0.025). The fifteen of 2026-12-15 are unchanged and kept in order.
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
            new WorldDropRule(WorldDropKind.CHEST, List.of("stronghold_library"), "blink_tome", 0.10),
            // RESTATED 2026-12-18 (Ben: Blaze Lantern from blazes): the sixteenth rule.
            new WorldDropRule(WorldDropKind.MOB_DEATH, List.of("blaze"), "blaze_lantern", 0.025));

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
    void theShippedFileIsTheSeatsSixteenRules() {   // RESTATED 2026-12-18 (Ben: Blaze Lantern from blazes): was ...Fifteen...
        assertEquals(SEAT, shipped());
        // RESTATED 2026-12-18 (Ben: Blaze Lantern from blazes): 15 rules for 15 sources -> 16 for 16, + mob_death:blaze.
        assertEquals(List.of("INFO Loaded world drops 'drops': 16 rules for 16 sources [barter, chest:bastion_bridge,"
                + " chest:bastion_hoglin_stable, chest:bastion_other, chest:bastion_treasure, chest:buried_treasure,"
                + " chest:desert_pyramid, chest:end_city_treasure, chest:shipwreck_map, chest:shipwreck_supply,"
                + " chest:shipwreck_treasure, chest:simple_dungeon, chest:stronghold_library, mob_death:blaze,"
                + " mob_death:piglin_brute,"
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

    /**
     * ADDED 2026-12-18 (Ben: Blaze Lantern from blazes): "1 in 40 from blazes for the Blaze lantern". A blaze's death,
     * credited to a player, lands ONLY the Lantern at a draw of 0.02 (at 1 in 80, 0.0125, it would not), misses at 0.025,
     * and takes one draw: the blaze is no other rule's source.
     */
    @Test
    void theBlazeIsOneInForty_theLanternAlone() {
        WorldDropEvent blaze = new WorldDropEvent(WorldDropKind.MOB_DEATH, "blaze", false, true);
        assertEquals(List.of("blaze_lantern"), WorldDrops.decide(shipped(), blaze, one(0.02)).stream()
                .map(WorldDropRule::item).toList());
        assertEquals(List.of(), WorldDrops.decide(shipped(), blaze, one(0.025)));
        assertEquals(List.of("blaze_lantern"), WorldDrops.decide(shipped(), blaze, WorldDrops.EVERY_RULE_LANDS).stream()
                .map(WorldDropRule::item).toList());
    }

    /**
     * ADDED 2026-12-18 (question A of the brief): THE LANTERN'S OWN BLAZE NEVER DROPS A LANTERN. It is a vanilla
     * {@code blaze} carrying {@code summon_owner}, NOT {@code mob_id} ({@code SummonService} tags only the former), so the
     * predicate's mob_id arm does NOT exclude it: with a player credited, the real decision WOULD land the Lantern (first
     * assertion, stated so nobody reads the mob_id arm as the guard). Two other layers exclude it, both executed here:
     * <ol>
     *   <li>OUR CREDIT NEVER NAMES A PLAYER FOR A SUMMON: {@code MobHostility.harms(PLAYER, SUMMON)} is false and a
     *       summon's body takes only a mob's hit, or (since 2026-12-19, Ben's bug) a world hit credited to the body itself
     *       ({@code SummonWorldDamage}), so {@code MobDeathSystem}'s dealer is never a player; an uncredited death rolls nothing, and takes no draw.</li>
     *   <li>THE BACKSTOP: {@code RpgListeners.onSummonDeathDrops} (HIGHEST) runs {@code SummonDrops.clear} on the
     *       summon-marked body AFTER {@code onWorldDropDeath} (HIGH) added the roll, so even a landed Lantern is
     *       cleared.</li>
     * </ol>
     * The two listener priorities are READ, not run: no test raises a real death through Bukkit's event bus.
     */
    @Test
    void theLanternsOwnSummonedBlazeNeverDropsALantern() {
        List<WorldDropRule> rules = shipped();
        DoubleSupplier never = () -> { throw new AssertionError("no rule should be rolled"); };
        // The mob_id arm does not see a summon: credited, it would land.
        List<WorldDropRule> credited = WorldDrops.decide(rules,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "blaze", false, true), WorldDrops.EVERY_RULE_LANDS);
        assertEquals(List.of("blaze_lantern"), credited.stream().map(WorldDropRule::item).toList());
        // Layer 1: no player can harm a summon, so its death is uncredited, and an uncredited death rolls nothing.
        assertFalse(io.github.butterflysmp.rpg.core.mob.MobHostility.harms(
                io.github.butterflysmp.rpg.core.mob.MobHostility.Side.PLAYER,
                io.github.butterflysmp.rpg.core.mob.MobHostility.Side.SUMMON, false, false, false, null));
        assertEquals(List.of(), WorldDrops.decide(rules,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "blaze", false, false), never));
        // Layer 2: the summon marker's clear empties the list a landed Lantern was added to.
        List<Object> drops = new java.util.ArrayList<>(credited);
        assertTrue(io.github.butterflysmp.rpg.core.summon.SummonDrops.clear(true, drops, 10).isPresent());
        assertEquals(List.of(), drops);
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

    /**
     * Only Ben's nine items have a source; chainmail and the "no sources for now" items have none. RESTATED 2026-12-18
     * (Ben: Blaze Lantern from blazes): eight -> nine, + blaze_lantern, which leaves the "none" list.
     */
    @Test
    void onlyBensNineItemsHaveASource() {
        Set<String> items = new TreeSet<>();
        for (WorldDropRule r : shipped()) items.add(r.item());
        assertEquals(new TreeSet<>(List.of("blast_fungus", "blaze_lantern", "blink_tome", "bone_club", "broken_bottle",
                "clump_of_gold", "healing_tome", "mana_necklace", "soul_knife")), items);
        for (String none : List.of("short_bow", "gilded_slingshot", "gilded_bow", "gilded_crossbow",
                "withered_shortbow", "locust", "revenant_repeater", "knell_beam", "blaze_kings_staff", "dragons_breath",
                "dragons_plume", "chainmail_helmet", "chainmail_chestplate", "chainmail_leggings", "chainmail_boots")) {
            assertFalse(items.contains(none), none);
        }
    }

    /**
     * Each rule is marked with Ben's words of 2026-12-15, and the barter's chance as the seat's placeholder. RESTATED
     * 2026-12-18 (Ben: Blaze Lantern from blazes): 15 -> 16 rules, and the blaze's rule carries his words of 2026-12-18.
     */
    @Test
    void eachRuleCarriesItsRuling() throws Exception {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(new File(DIR, "drops.yml"));
        List<Map<?, ?>> raw = y.getMapList("rules");
        assertEquals(16, raw.size());
        for (Map<?, ?> m : raw) {
            String ruled = String.valueOf(m.get("ruled"));
            boolean blaze = "blaze_lantern".equals(m.get("item"));
            assertTrue(ruled.contains(blaze ? "BEN 2026-12-18: \"1 in 40 from blazes for the Blaze lantern\""
                    : "BEN 2026-12-15: \""), ruled);
            boolean barter = "barter".equals(m.get("source"));
            assertEquals(barter, ruled.startsWith("SEAT PLACEHOLDER 2026-12-15, OPEN FOR BEN"), ruled);
        }
        assertTrue(Files.readString(new File(DIR, "drops.yml").toPath(), StandardCharsets.UTF_8)
                .contains("Chainmail is not touched"));
    }
}
