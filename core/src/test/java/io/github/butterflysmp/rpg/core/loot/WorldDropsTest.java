package io.github.butterflysmp.rpg.core.loot;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.DoubleSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * W8 (the seat's loot brief, 2026-12-15): THE DECISION, over plain values. The fifteen rules are the seat's table, typed
 * here as values; {@code WorldDropContentTest} (paper) holds the SHIPPED file to the same table and runs these edges on
 * what the loader read. Each rule is its own roll: land when the draw is BELOW its chance, miss at the chance itself.
 *
 * <p>NOTE 2026-12-19 (u5/h-drop-rates): FIFTEEN IS THE TABLE OF 2026-12-15 AND IS NOT THE SHIPPED FILE. The shipped file
 * has sixteen rules since 2026-12-18 and, since Ben's words of 2026-12-19, the skeleton's bone_club at 0.01, the blaze's
 * blaze_lantern at 0.01 and the piglin brute's clump_of_gold at 0.025; {@code WorldDropContentTest} holds those. The
 * values here test the arithmetic of the decision and are left at the 2026-12-15 table on purpose.
 */
class WorldDropsTest {

    private static final List<String> SHIPWRECK = List.of("shipwreck_map", "shipwreck_supply", "shipwreck_treasure");
    private static final List<String> BASTION = List.of("bastion_bridge", "bastion_hoglin_stable", "bastion_other",
            "bastion_treasure");

    /** The seat's table of 2026-12-15, in its order. */
    static final List<WorldDropRule> FIFTEEN = List.of(
            mob("skeleton", "bone_club", 0.025),
            chest(List.of("simple_dungeon"), "bone_club", 0.20),
            chest(SHIPWRECK, "broken_bottle", 0.35),
            chest(List.of("buried_treasure"), "broken_bottle", 0.45),
            new WorldDropRule(WorldDropKind.BARTER, List.of(), "blast_fungus", 0.05),
            chest(BASTION, "blast_fungus", 0.20),
            chest(List.of("desert_pyramid"), "soul_knife", 0.20),
            chest(List.of("desert_pyramid"), "mana_necklace", 0.20),
            chest(List.of("buried_treasure"), "mana_necklace", 0.20),
            chest(SHIPWRECK, "mana_necklace", 0.10),
            mob("piglin_brute", "clump_of_gold", 0.15),
            chest(BASTION, "clump_of_gold", 0.10),
            chest(List.of("stronghold_library"), "healing_tome", 0.20),
            chest(List.of("end_city_treasure"), "blink_tome", 0.20),
            chest(List.of("stronghold_library"), "blink_tome", 0.10));

    private static WorldDropRule mob(String type, String item, double chance) {
        return new WorldDropRule(WorldDropKind.MOB_DEATH, List.of(type), item, chance);
    }

    private static WorldDropRule chest(List<String> keys, String item, double chance) {
        return new WorldDropRule(WorldDropKind.CHEST, keys, item, chance);
    }

    private static WorldDropEvent death(String type, boolean ours) {
        return new WorldDropEvent(WorldDropKind.MOB_DEATH, type, ours, true);
    }

    private static WorldDropEvent chestOf(String key) {
        return new WorldDropEvent(WorldDropKind.CHEST, key, false, true);
    }

    private static final WorldDropEvent BARTER = new WorldDropEvent(WorldDropKind.BARTER, "", false, true);

    /** A random source that hands out the given draws in order and fails loudly if asked for one more. */
    static DoubleSupplier draws(double... values) {
        Deque<Double> q = new ArrayDeque<>();
        for (double v : values) q.add(v);
        return () -> {
            if (q.isEmpty()) throw new AssertionError("asked for a draw nobody planned");
            return q.poll();
        };
    }

    private static List<String> items(List<WorldDropRule> landed) {
        return landed.stream().map(WorldDropRule::item).toList();
    }

    /** One rule alone at an event of its own: every key it names, landing just under its chance and missing at it. */
    @Test
    void eachOfTheFifteenLandsJustUnderItsChanceAndMissesAtIt() {
        for (WorldDropRule r : FIFTEEN) {
            List<String> keys = r.kind() == WorldDropKind.BARTER ? List.of("") : r.on();
            for (String key : keys) {
                WorldDropEvent e = new WorldDropEvent(r.kind(), key, false, true);
                assertEquals(List.of(r.item()), items(WorldDrops.decide(List.of(r), e, draws(Math.nextDown(r.chance())))),
                        r + " at " + key + " lands just under its chance");
                assertEquals(List.of(), WorldDrops.decide(List.of(r), e, draws(r.chance())),
                        r + " at " + key + " misses at its chance");
            }
        }
    }

    /**
     * The skeleton's edge, named: 1 in 40 is 0.025, and 1 in 80 (0.0125) would land nothing at 0.02. (2026-12-19: the
     * 2026-12-15 table's rate, not the shipped one, which is 1 in 100; see the class note.)
     */
    @Test
    void theSkeletonsBoneClubIsOneInForty() {
        List<String> got = items(WorldDrops.decide(FIFTEEN, death("skeleton", false), draws(0.0249)));
        assertEquals(List.of("bone_club"), got);
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN, death("skeleton", false), draws(0.025)));
    }

    /** Two rules of one source are independent rolls, ONE DRAW EACH, in the file's order: both can land. */
    @Test
    void twoRulesOfOneSourceBothLand() {
        assertEquals(List.of("soul_knife", "mana_necklace"),
                items(WorldDrops.decide(FIFTEEN, chestOf("desert_pyramid"), draws(0.0, 0.0))));
        assertEquals(List.of("healing_tome", "blink_tome"),
                items(WorldDrops.decide(FIFTEEN, chestOf("stronghold_library"), draws(0.1, 0.05))));
        assertEquals(List.of("blast_fungus", "clump_of_gold"),
                items(WorldDrops.decide(FIFTEEN, chestOf("bastion_treasure"), draws(0.1, 0.05))));
        assertEquals(List.of("broken_bottle", "mana_necklace"),
                items(WorldDrops.decide(FIFTEEN, chestOf("buried_treasure"), draws(0.4, 0.1))));
        // and each misses on its own: the first lands, the second does not, and the reverse
        assertEquals(List.of("mana_necklace"),
                items(WorldDrops.decide(FIFTEEN, chestOf("desert_pyramid"), draws(0.5, 0.1))));
        assertEquals(List.of("soul_knife"),
                items(WorldDrops.decide(FIFTEEN, chestOf("desert_pyramid"), draws(0.1, 0.5))));
    }

    /** A custom mob of ours is never a vanilla source, whatever it is built on; no draw is even taken. */
    @Test
    void aCustomMobOfOursGivesNothing() {
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN, death("wither_skeleton", true), draws()));
        // the row that discriminates: one of ours built on a plain skeleton, with a draw that would land
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN, death("skeleton", true), draws()));
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN, death("piglin_brute", true), draws()));
    }

    /** Exactly the vanilla type: a stray, a wither skeleton and a plain piglin are not their cousins. */
    @Test
    void aStrayAWitherSkeletonAndAPlainPiglinGiveNothing() {
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN, death("stray", false), draws()));
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN, death("wither_skeleton", false), draws()));
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN, death("piglin", false), draws()));
        assertEquals(List.of("clump_of_gold"),
                items(WorldDrops.decide(FIFTEEN, death("piglin_brute", false), draws(0.1))));
    }

    /** No player found: nothing of ours, at every kind, and no draw is taken. */
    @Test
    void noPlayerFoundGivesNothing() {
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN,
                new WorldDropEvent(WorldDropKind.CHEST, "desert_pyramid", false, false), draws()));
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN,
                new WorldDropEvent(WorldDropKind.MOB_DEATH, "skeleton", false, false), draws()));
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN,
                new WorldDropEvent(WorldDropKind.BARTER, "", false, false), draws()));
    }

    /** An unknown key, and the stronghold's two other tables, which are not Ben's "Stronghold Library". */
    @Test
    void anUnknownKeyAndStrongholdCorridorGiveNothing() {
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN, chestOf("no_such_table"), draws()));
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN, chestOf("stronghold_corridor"), draws()));
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN, chestOf("stronghold_crossing"), draws()));
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN, death("no_such_mob", false), draws()));
    }

    /** The barter: one rule, no key. A chest key never reaches it, and it never reaches a chest. */
    @Test
    void theBarterIsItsOwnSource() {
        assertEquals(List.of("blast_fungus"), items(WorldDrops.decide(FIFTEEN, BARTER, draws(0.04))));
        assertEquals(List.of(), WorldDrops.decide(FIFTEEN, BARTER, draws(0.05)));
    }

    /** Every bastion table carries both bastion rules; the four are not cut to one. */
    @Test
    void everyBastionTableIsASource() {
        for (String key : BASTION) {
            assertEquals(List.of("blast_fungus", "clump_of_gold"),
                    items(WorldDrops.decide(FIFTEEN, chestOf(key), draws(0.0, 0.0))), key);
        }
        for (String key : SHIPWRECK) {
            assertEquals(List.of("broken_bottle", "mana_necklace"),
                    items(WorldDrops.decide(FIFTEEN, chestOf(key), draws(0.0, 0.0))), key);
        }
    }

    /** The Loaded line's count: fifteen rules name fifteen sources (two mobs, twelve tables, the barter). */
    @Test
    void theFifteenRulesNameFifteenSources() {
        List<String> s = WorldDrops.sources(FIFTEEN);
        assertEquals(15, s.size(), s.toString());
        assertTrue(s.contains("barter") && s.contains("mob_death:skeleton") && s.contains("chest:stronghold_library"));
        assertEquals(s.stream().sorted().toList(), s, "sorted, so the line is stable");
    }

    /** A rule refuses, by name, a chance not above 0 or above 1, a barter naming a key, and a source naming none. */
    @Test
    void aRuleRefusesItsBadShapes() {
        for (double bad : new double[] {0.0, -0.1, 1.0000001, Double.NaN}) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> new WorldDropRule(WorldDropKind.CHEST, List.of("simple_dungeon"), "bone_club", bad));
            assertTrue(ex.getMessage().contains("chance"), ex.getMessage());
        }
        new WorldDropRule(WorldDropKind.CHEST, List.of("simple_dungeon"), "bone_club", 1.0);   // 1 is allowed
        assertThrows(IllegalArgumentException.class,
                () -> new WorldDropRule(WorldDropKind.BARTER, List.of("piglin"), "blast_fungus", 0.05));
        assertThrows(IllegalArgumentException.class,
                () -> new WorldDropRule(WorldDropKind.CHEST, List.of(), "bone_club", 0.2));
        assertThrows(IllegalArgumentException.class,
                () -> new WorldDropRule(WorldDropKind.CHEST, List.of("a", "a"), "bone_club", 0.2));
        assertEquals(WorldDropKind.MOB_DEATH, WorldDropKind.fromName("mob_death"));
        assertEquals(null, WorldDropKind.fromName("fishing"));
    }

    /** Every rule's draw is taken from [0, 1); a draw of 0 lands every applicable rule (what /rpg loot land feeds). */
    @Test
    void aDrawOfZeroLandsEveryApplicableRule() {
        assertEquals(List.of("soul_knife", "mana_necklace"),
                items(WorldDrops.decide(FIFTEEN, chestOf("desert_pyramid"), WorldDrops.EVERY_RULE_LANDS)));
    }
}
