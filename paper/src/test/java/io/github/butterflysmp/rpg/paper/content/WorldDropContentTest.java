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
 *
 * <p>RESTATED 2026-12-19 (u5/h-drop-rates): THREE MOB RATES LOWERED, still sixteen rules in the same order. Ben, verbatim:
 * "decrease the chance of the piglin belt to 2.5%" (mob_death:piglin_brute, clump_of_gold, 0.15 -> 0.025), "decrease the
 * chance of the bone club to 1 in 100" (mob_death:skeleton, bone_club, 0.025 -> 0.01), "decrease the chance of the blaze
 * lantern to 1 in 100" (mob_death:blaze, blaze_lantern, 0.025 -> 0.01). The chest rules for the same items do not move.
 */
class WorldDropContentTest {

    private static final File DIR = WorldDropFixtures.CONTENT.resolve("loot").resolve("world").toFile();

    private static final List<String> SHIPWRECK = List.of("shipwreck_map", "shipwreck_supply", "shipwreck_treasure");
    private static final List<String> BASTION = List.of("bastion_bridge", "bastion_hoglin_stable", "bastion_other",
            "bastion_treasure");

    /** The seat's table, as values: kind, on, item, chance. */
    private static final List<WorldDropRule> SEAT = List.of(
            // RESTATED 2026-12-19 (Ben: "decrease the chance of the bone club to 1 in 100"): was 0.025.
            new WorldDropRule(WorldDropKind.MOB_DEATH, List.of("skeleton"), "bone_club", 0.01),
            new WorldDropRule(WorldDropKind.CHEST, List.of("simple_dungeon"), "bone_club", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, SHIPWRECK, "broken_bottle", 0.35),
            new WorldDropRule(WorldDropKind.CHEST, List.of("buried_treasure"), "broken_bottle", 0.45),
            new WorldDropRule(WorldDropKind.BARTER, List.of(), "blast_fungus", 0.05),
            new WorldDropRule(WorldDropKind.CHEST, BASTION, "blast_fungus", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, List.of("desert_pyramid"), "soul_knife", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, List.of("desert_pyramid"), "mana_necklace", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, List.of("buried_treasure"), "mana_necklace", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, SHIPWRECK, "mana_necklace", 0.10),
            // RESTATED 2026-12-19 (Ben: "decrease the chance of the piglin belt to 2.5%"): was 0.15. The chest rule below
            // for the same item stays 0.10.
            new WorldDropRule(WorldDropKind.MOB_DEATH, List.of("piglin_brute"), "clump_of_gold", 0.025),
            new WorldDropRule(WorldDropKind.CHEST, BASTION, "clump_of_gold", 0.10),
            new WorldDropRule(WorldDropKind.CHEST, List.of("stronghold_library"), "healing_tome", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, List.of("end_city_treasure"), "blink_tome", 0.20),
            new WorldDropRule(WorldDropKind.CHEST, List.of("stronghold_library"), "blink_tome", 0.10),
            // RESTATED 2026-12-18 (Ben: Blaze Lantern from blazes): the sixteenth rule.
            // RESTATED 2026-12-19 (Ben: "decrease the chance of the blaze lantern to 1 in 100"): was 0.025.
            new WorldDropRule(WorldDropKind.MOB_DEATH, List.of("blaze"), "blaze_lantern", 0.01),
            // RESTATED 2026-12-21 (u7/j-eye-item; Ben: "Rare drop from enderman, 1 in 250"): the seventeenth rule, a key item.
            // RESTATED 2026-12-23 (u8/a-eye-drop-off; Ben: "I do not want the dragon fight accessable yet. Set the Eye of
            // Enderman drop chance to 0%"): that rule is REMOVED (a chance of 0 is refused by WorldDropRule). It stood here
            // as (MOB_DEATH, [enderman], eye_of_enderman, 0.004).
            // ADDED 2026-12-22 (u7/bd-beehive; Ben: "This item should be a 1/20 drop from bees for now"): the eighteenth rule.
            new WorldDropRule(WorldDropKind.MOB_DEATH, List.of("bee"), "beehive", 0.05));

    /** ADDED 2026-12-19: Ben's words of 2026-12-19, verbatim, for each lowered mob_death rule, by item. */
    private static final Map<String, String> LOWERED_2026_12_19 = Map.of(
            "clump_of_gold", "decrease the chance of the piglin belt to 2.5%",
            "bone_club", "decrease the chance of the bone club to 1 in 100",
            "blaze_lantern", "decrease the chance of the blaze lantern to 1 in 100");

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
        // RESTATED 2026-12-21 (u7/j-eye-item; Ben: "Rare drop from enderman, 1 in 250"): 16 for 16 -> 17 for 17, +
        // mob_death:enderman. GATE-sixth-update.md's R0 quotes the 16; that gate is frozen and is not edited.
        // RESTATED 2026-12-22 (u7/bd-beehive): 17 for 17 -> 18 for 18, + mob_death:bee.
        // RESTATED 2026-12-23 (u8/a-eye-drop-off; Ben: "Set the Eye of Enderman drop chance to 0%"): 18 for 18 -> 17 for
        // 17, - mob_death:enderman. The frozen gates that quote 18 are not edited.
        assertEquals(List.of("INFO Loaded world drops 'drops': 17 rules for 17 sources [barter, chest:bastion_bridge,"
                + " chest:bastion_hoglin_stable, chest:bastion_other, chest:bastion_treasure, chest:buried_treasure,"
                + " chest:desert_pyramid, chest:end_city_treasure, chest:shipwreck_map, chest:shipwreck_supply,"
                + " chest:shipwreck_treasure, chest:simple_dungeon, chest:stronghold_library, mob_death:bee, mob_death:blaze,"
                + " mob_death:piglin_brute,"
                + " mob_death:skeleton]"), lines);
        // ADDED 2026-12-23 (u8/a-eye-drop-off): no shipped rule names the Enderman or the Eye.
        for (WorldDropRule r : shipped()) {
            assertFalse(r.on().contains("enderman"), r.toString());
            assertFalse(r.item().equals("eye_of_enderman"), r.toString());
        }
    }

    /**
     * ADDED 2026-12-19 (u5/h-drop-rates, the seat's B): the sixteen rules as the loader read them, PRINTED (kind, keys,
     * item, chance) so a reader sees the shipped values, and each of the three mob items held to ONE mob_death rule.
     */
    @Test
    void theSixteenAsLoaded_printed_andOneMobRuleEachForTheThree() {
        List<WorldDropRule> rules = shipped();
        for (WorldDropRule r : rules) {
            System.out.println("WORLDDROP-RULE kind=" + r.kind().key() + " on=" + r.on() + " item=" + r.item()
                    + " chance=" + r.chance());
        }
        for (String item : LOWERED_2026_12_19.keySet()) {
            assertEquals(1, rules.stream().filter(r -> r.kind() == WorldDropKind.MOB_DEATH && r.item().equals(item))
                    .count(), item);
        }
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

    /**
     * The skeleton's Bone Club is 1 in 100: a draw of 0.009 lands it and 0.01 misses (WorldDrops lands strictly BELOW the
     * chance). RESTATED 2026-12-19 (Ben: "decrease the chance of the bone club to 1 in 100"): was theSkeletonIsOneInForty,
     * landing at 0.02; that draw now MISSES, which is the assertion that tells the two rates apart.
     */
    @Test
    void theSkeletonIsOneInAHundred() {
        WorldDropEvent skeleton = new WorldDropEvent(WorldDropKind.MOB_DEATH, "skeleton", false, true);
        List<WorldDropRule> got = WorldDrops.decide(shipped(), skeleton, one(0.009));
        assertEquals(List.of("bone_club"), got.stream().map(WorldDropRule::item).toList());
        assertEquals(List.of(), WorldDrops.decide(shipped(), skeleton, one(0.01)));
        assertEquals(List.of(), WorldDrops.decide(shipped(), skeleton, one(0.02)), "0.02 landed at the old 1 in 40");
    }

    /**
     * ADDED 2026-12-19 (Ben: "decrease the chance of the piglin belt to 2.5%"): a Piglin Brute's death lands the Piglin
     * Belt (clump_of_gold) at a draw of 0.0249 and misses at 0.025; 0.1, which landed at the old 15%, now misses.
     */
    @Test
    void thePiglinBruteIsTwoAndAHalfPercent() {
        WorldDropEvent brute = new WorldDropEvent(WorldDropKind.MOB_DEATH, "piglin_brute", false, true);
        assertEquals(List.of("clump_of_gold"), WorldDrops.decide(shipped(), brute, one(0.0249)).stream()
                .map(WorldDropRule::item).toList());
        assertEquals(List.of(), WorldDrops.decide(shipped(), brute, one(0.025)));
        assertEquals(List.of(), WorldDrops.decide(shipped(), brute, one(0.1)), "0.1 landed at the old 15%");
    }

    /**
     * ADDED 2026-12-18 (Ben: Blaze Lantern from blazes): "1 in 40 from blazes for the Blaze lantern". A blaze's death,
     * credited to a player, lands ONLY the Lantern at a draw of 0.02 (at 1 in 80, 0.0125, it would not), misses at 0.025,
     * and takes one draw: the blaze is no other rule's source.
     *
     * <p>RESTATED 2026-12-19 (Ben: "decrease the chance of the blaze lantern to 1 in 100"): was theBlazeIsOneInForty_...
     * It lands at 0.009 and misses at 0.01; 0.02, which landed at the old 1 in 40, now misses. Still one draw, the Lantern
     * alone. The paragraph above is kept as the record.
     */
    @Test
    void theBlazeIsOneInAHundred_theLanternAlone() {
        WorldDropEvent blaze = new WorldDropEvent(WorldDropKind.MOB_DEATH, "blaze", false, true);
        assertEquals(List.of("blaze_lantern"), WorldDrops.decide(shipped(), blaze, one(0.009)).stream()
                .map(WorldDropRule::item).toList());
        assertEquals(List.of(), WorldDrops.decide(shipped(), blaze, one(0.01)));
        assertEquals(List.of(), WorldDrops.decide(shipped(), blaze, one(0.02)), "0.02 landed at the old 1 in 40");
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

    /**
     * ADDED 2026-12-22 (u7/bd-beehive, D1; Ben: "This item should be a 1/20 drop from bees for now"): a bee's death,
     * credited to a player, lands ONLY the Beehive below a draw of 0.05 and misses at 0.05; the bee is no other rule's
     * source.
     */
    @Test
    void theBeeIsOneInTwenty_theBeehiveAlone() {
        WorldDropEvent bee = new WorldDropEvent(WorldDropKind.MOB_DEATH, "bee", false, true);
        assertEquals(List.of("beehive"), WorldDrops.decide(shipped(), bee, one(0.049)).stream()
                .map(WorldDropRule::item).toList());
        assertEquals(List.of(), WorldDrops.decide(shipped(), bee, one(0.05)));
        assertEquals(List.of(), WorldDrops.decide(shipped(), bee, one(0.5)));
        assertEquals(List.of("beehive"), WorldDrops.decide(shipped(), bee, WorldDrops.EVERY_RULE_LANDS).stream()
                .map(WorldDropRule::item).toList());
    }

    /**
     * ADDED 2026-12-22 (u7/bd-beehive, D2): A SUMMONED BEE NEVER DROPS ANYTHING, by the same two layers as the Lantern's
     * blaze above (a bee of the Beehive is a vanilla {@code bee} carrying {@code summon_owner}, not {@code mob_id}). Its
     * hive's body, a {@code pig}, is no rule's source at all.
     */
    @Test
    void aSummonedBeeNeverDropsABeehive_andTheHivesBodyIsNoSource() {
        List<WorldDropRule> rules = shipped();
        DoubleSupplier never = () -> { throw new AssertionError("no rule should be rolled"); };
        List<WorldDropRule> credited = WorldDrops.decide(rules,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "bee", false, true), WorldDrops.EVERY_RULE_LANDS);
        assertEquals(List.of("beehive"), credited.stream().map(WorldDropRule::item).toList(), "the mob_id arm does not see a summon");
        assertEquals(List.of(), WorldDrops.decide(rules,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "bee", false, false), never), "uncredited: nothing, no draw");
        List<Object> drops = new java.util.ArrayList<>(credited);
        assertTrue(io.github.butterflysmp.rpg.core.summon.SummonDrops.clear(true, drops, 3).isPresent());
        assertEquals(List.of(), drops, "the summon marker's clear empties it");
        assertEquals(List.of(), WorldDrops.decide(rules,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "pig", false, true), WorldDrops.EVERY_RULE_LANDS), "the hive's body");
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
        // RESTATED 2026-12-21 (u7/j-eye-item; Ben: "Rare drop from enderman, 1 in 250"): nine gear items -> nine and the
        // Eye of Enderman, a KEY ITEM (content/keys/), which is not gear.
        // RESTATED 2026-12-22 (u7/bd-beehive): + beehive, a gear item.
        // RESTATED 2026-12-23 (u8/a-eye-drop-off; Ben: "Set the Eye of Enderman drop chance to 0%"): - eye_of_enderman,
        // which joins the "none" list below.
        assertEquals(new TreeSet<>(List.of("beehive", "blast_fungus", "blaze_lantern", "blink_tome", "bone_club", "broken_bottle",
                "clump_of_gold", "healing_tome", "mana_necklace", "soul_knife")), items);
        for (String none : List.of("eye_of_enderman", "short_bow", "gilded_slingshot", "gilded_bow", "gilded_crossbow",
                "withered_shortbow", "locust", "revenant_repeater", "knell_beam", "blaze_kings_staff", "dragons_breath",
                "dragons_plume", "chainmail_helmet", "chainmail_chestplate", "chainmail_leggings", "chainmail_boots")) {
            assertFalse(items.contains(none), none);
        }
    }

    /**
     * ADDED 2026-12-21 (u7/j-eye-item, the seat's Eye brief, E3; Ben: "Rare drop from enderman, 1 in 250"). THE QUANTITY:
     * a probability per credited Enderman kill, 0.004, one draw, landing below it. EVERY plain Enderman has it; a mob of
     * ours built on an Enderman, an Endermite and a kill nobody is credited with do not.
     *
     * <p>RESTATED 2026-12-23 (u8/a-eye-drop-off; Ben: "one issue i just thought of, I do not want the dragon fight
     * accessable yet. Set the Eye of Enderman drop chance to 0%"): was theEyeLandsBelowOneIn250OnAPlainEndermanOnly. The
     * Enderman rule is removed (a chance of 0 is refused by WorldDropRule), so THE EYE NEVER LANDS: a credited kill of a
     * plain Enderman rolls nothing at any draw, a draw of 0.0 and every-rule-lands included, and takes no draw at all. The
     * paragraph above is kept as the record.
     */
    @Test
    void theEyeNeverLands_aPlainEndermanRollsNothing() {
        List<WorldDropRule> rules = shipped();
        DoubleSupplier never = () -> { throw new AssertionError("no rule should be rolled"); };
        WorldDropEvent plain = new WorldDropEvent(WorldDropKind.MOB_DEATH, "enderman", false, true);
        assertEquals(List.of(), WorldDrops.decide(rules, plain, never), "no draw is taken");
        for (double d : new double[] {0.0, 0.0039, 0.004, 0.5}) {
            assertEquals(List.of(), WorldDrops.decide(rules, plain, () -> d), "a plain Enderman at " + d);
        }
        assertEquals(List.of(), WorldDrops.decide(rules, plain, WorldDrops.EVERY_RULE_LANDS), "every rule lands");
        assertEquals(List.of(), WorldDrops.decide(rules,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "enderman", true, true), never), "a mob of ours");
        assertEquals(List.of(), WorldDrops.decide(rules,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "enderman", false, false), never), "nobody credited");
        assertEquals(List.of(), WorldDrops.decide(rules,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "endermite", false, true), never), "an Endermite");
    }

    /**
     * ADDED 2026-12-21 (u7/j-eye-item, E3): A DRAGON FIGHT'S OWN ENDERMEN NEVER DROP THE EYE. Its Endermen are the waves'
     * fodder; every body the waves spawn is marked {@code fight_body} before it is added (FightWavesWiringSourceTest pins
     * the mark); the death hook returns on that mark before any draw; and an arena world spawns no mob of its own, so no
     * unmarked Enderman can stand in one. READ from the shipped files.
     */
    @Test
    void aDragonFightsEndermenRollNoEye() throws Exception {
        String dragon = Files.readString(WorldDropFixtures.CONTENT.resolve("fights").resolve("dragon.yml"),
                StandardCharsets.UTF_8);
        assertTrue(dragon.contains("\n  fodder_mob: enderman"), "the waves' fodder is the Enderman");
        java.nio.file.Path src = java.nio.file.Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");
        String service = Files.readString(src.resolve("loot").resolve("WorldDropService.java"), StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
        int hook = service.indexOf("public void onDeath(EntityDeathEvent event) {");
        int skip = service.indexOf(
                "if (mob.getPersistentDataContainer().has(adapters.keys().fightBody, PersistentDataType.STRING)) return;", hook);
        int roll = service.indexOf("land(e, killer.orElse(null), Found.NAMED, draw())", hook);
        assertTrue(hook > 0 && skip > hook && roll > skip, "the fight body returns before the roll: " + hook + " " + skip
                + " " + roll);
        String worlds = Files.readString(src.resolve("fight").resolve("FightWorlds.java"), StandardCharsets.UTF_8);
        assertTrue(worlds.contains("world.setGameRule(org.bukkit.GameRules.SPAWN_MOBS, false);"), "no natural Enderman");
    }

    /**
     * Each rule is marked with Ben's words of 2026-12-15, and the barter's chance as the seat's placeholder. RESTATED
     * 2026-12-18 (Ben: Blaze Lantern from blazes): 15 -> 16 rules, and the blaze's rule carries his words of 2026-12-18.
     */
    @Test
    void eachRuleCarriesItsRuling() throws Exception {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(new File(DIR, "drops.yml"));
        List<Map<?, ?>> raw = y.getMapList("rules");
        assertEquals(17, raw.size());   // RESTATED 2026-12-23 (u8/a-eye-drop-off; Ben: "Set the Eye of Enderman drop chance to 0%"): 18 -> 17, the Enderman rule removed. RESTATED 2026-12-22 (u7/bd-beehive): 17 -> 18, the Beehive. RESTATED 2026-12-21 (u7/j-eye-item): 16 -> 17, the Eye of Enderman
        for (Map<?, ?> m : raw) {
            String ruled = String.valueOf(m.get("ruled"));
            boolean blaze = "blaze_lantern".equals(m.get("item"));
            // RESTATED 2026-12-21 (u7/j-eye-item): the Eye's rule carries Ben's words of 2026-12-21, whole.
            boolean eye = "eye_of_enderman".equals(m.get("item"));
            // ADDED 2026-12-22 (u7/bd-beehive): the Beehive's rule carries Ben's words of 2026-12-22, whole.
            boolean bee = "beehive".equals(m.get("item"));
            assertTrue(bee ? ruled.equals("BEN 2026-12-22: \"This item should be a 1/20 drop from bees for now\"")
                    : eye ? ruled.equals("BEN 2026-12-21: \"Rare drop from enderman, 1 in 250\"")
                    : ruled.contains(blaze ? "BEN 2026-12-18: \"1 in 40 from blazes for the Blaze lantern\""
                    : "BEN 2026-12-15: \""), ruled);
            boolean barter = "barter".equals(m.get("source"));
            assertEquals(barter, ruled.startsWith("SEAT PLACEHOLDER 2026-12-15, OPEN FOR BEN"), ruled);
            // ADDED 2026-12-19 (u5/h-drop-rates): the three lowered MOB rules lead with Ben's words of 2026-12-19 (the
            // earlier ruling is kept inside the same string, as "(was ...)"); every other rule carries none.
            String lowered = "mob_death".equals(m.get("source")) ? LOWERED_2026_12_19.get(String.valueOf(m.get("item")))
                    : null;
            if (lowered != null) {
                assertTrue(ruled.startsWith("BEN 2026-12-19: \"" + lowered + "\" (was "), ruled);
            } else {
                assertFalse(ruled.contains("2026-12-19"), ruled);
            }
        }
        assertTrue(Files.readString(new File(DIR, "drops.yml").toPath(), StandardCharsets.UTF_8)
                .contains("Chainmail is not touched"));
    }
}
