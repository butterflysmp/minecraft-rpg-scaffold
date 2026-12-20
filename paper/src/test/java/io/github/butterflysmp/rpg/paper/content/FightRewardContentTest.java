package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.fight.FightRewards;
import io.github.butterflysmp.rpg.core.loot.CascadeTable;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F11 (the seat's brief, 2026-12-18): THE SHIPPED REWARD SOURCE AND THE SHIPPED FIGHT FILE THAT NAMES IT, loaded by the
 * real loaders from {@code src/main/resources/content}. The tiers, the pools and the odds are EXECUTED here, not derived.
 */
class FightRewardContentTest {

    private final List<String> lines = new ArrayList<>();

    private Logger capturing() {
        Logger l = Logger.getAnonymousLogger();
        l.setUseParentHandlers(false);
        l.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getLevel() + " " + r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return l;
    }

    private LootContent.Source dragonFight(boolean dev) {
        LootContent.Source s = ShippedLootPools.load(dev, capturing()).get("cascade").sources().get("dragon_fight");
        assertTrue(s != null, "the shipped cascade has the source dragon_fight: " + lines);
        return s;
    }

    /**
     * Exactly these tiers, rarest first, the last guaranteed (SEAT PLACEHOLDERS 2026-12-18: the old game's legendary 2%;
     * the epic 1.0 is the consequence of Ben's ruling below). RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment
     * 3, "A quick fix for update 4, Voidren Eye should be Epic rarity."): no rare item is left in the dragon's pool, so
     * the rare tier went and epic became the guaranteed last tier. Was legendary 0.02, epic 0.13, rare 1.0.
     */
    @Test
    void theShippedSourcesTiersAreExactlyTheOldGamesOddsInCascadeForm() {
        LootContent.Source s = dragonFight(false);
        assertEquals(List.of(new CascadeTable.Tier(Rarity.LEGENDARY, 0.02), new CascadeTable.Tier(Rarity.EPIC, 1.0)),
                s.table().tiers());
        assertTrue(s.table().guaranteed(), "the last tier is guaranteed");
    }

    /**
     * Exactly these pools: the Plume's legendary (Ben's ruling), the two epics, the one rare. RESTATED 2026-12-18 (F11
     * amendment 2; Ben: "The Dragons Plume will join the reward pool"): was "no legendary pool (Dragon's Plume is not
     * added)", with an assertion that no legendary pool exists and that no dragon_fight pool names dragons_plume.
     * RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): the Eye moved from the rare pool to the epic pool,
     * and there is no rare pool. Was epic [knell_beam, whisper_of_the_void], rare [voidren_eye].
     */
    @Test
    void theShippedSourcesPoolsAreExactlyThese() {
        Map<Rarity, List<String>> want = new EnumMap<>(Rarity.class);
        want.put(Rarity.LEGENDARY, List.of("dragons_plume"));
        // RESTATED 2026-12-18 (K1: + skreel_spear, K3; Ben: "This will drop from the dragon fight as well"): was
        // [knell_beam, whisper_of_the_void, voidren_eye].
        // RESTATED 2026-12-19 (the Voidren Eye weapon deleted; Ben: "This means the weapon will not exist anymore"): was
        // [knell_beam, whisper_of_the_void, voidren_eye, skreel_spear].
        want.put(Rarity.EPIC, List.of("knell_beam", "whisper_of_the_void", "skreel_spear"));
        assertEquals(want, dragonFight(false).pools());
        assertFalse(dragonFight(false).pools().containsKey(Rarity.RARE), "no rare pool");
        assertEquals(List.of("dragons_plume"), dragonFight(false).pools().get(Rarity.LEGENDARY), "the legendary pool");
        assertEquals(dragonFight(false).table().tiers(), dragonFight(true).table().tiers(), "the same tiers on a dev server");
        assertEquals(dragonFight(false).pools(), dragonFight(true).pools(), "and the same pools");
    }

    /**
     * AMENDMENT 2, E3 (Ben, 2026-12-18: "The Dragons Plume will join the reward pool"): DRAGON'S PLUME JOINS EXACTLY THE
     * DRAGON'S SOURCE AND NO OTHER on a live load; on a dev load, the dragon's and the dev example. Two instruments, as
     * for the other three items: the one non-comment loot line, and the loaded sources.
     */
    @Test
    void dragonsPlumeJoinsExactlyTheDragonsSourceAndNoOther() {
        assertEquals(List.of("dragon_fight"), ShippedLootPools.load(false, capturing()).get("cascade").sources()
                .entrySet().stream().filter(e -> e.getValue().pools().values().stream()
                        .anyMatch(p -> p.contains("dragons_plume"))).map(Map.Entry::getKey).toList(), "live: one pool");
        assertEquals(List.of("dragon_fight", "dev_example_not_a_drop"), ShippedLootPools.sourcesNaming("dragons_plume"),
                "dev: the dragon's and the dev example");
        assertEquals(List.of("legendary: [dragons_plume]", "legendary: [blaze_kings_staff, dragons_breath, dragons_plume]"),
                ShippedLootPools.nonCommentLinesNaming("loot", "dragons_plume"),
                "the two loot lines that name it, nothing else");
    }

    /**
     * THE TRUE ODDS, EXECUTED, and what is GIVEN. RESTATED 2026-12-18 (F11 amendment 2; Ben: "The Dragons Plume will
     * join the reward pool"): the legendary pool is no longer empty, so nothing falls through and what is given equals
     * the table's own odds, legendary 2%, epic 12.74%, rare 85.26%. Was: given "epic 13.000%, rare 87.000%, legendary
     * 0.000%" and per item "6.500 6.500 87.000". Printed for the PR body.
     * RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): no rare tier, epic guaranteed last, three epics.
     * Was table "legendary 2.000%, epic 12.740%, rare 85.260%, nothing 0.000%", given "epic 12.740%, rare 85.260%,
     * legendary 2.000%", per item "dragons_plume 2.000 knell_beam 6.370 whisper_of_the_void 6.370 voidren_eye 85.260".
     */
    @Test
    void theTrueOddsAndWhatIsGiven_executed() {
        LootContent.Source s = dragonFight(false);
        CascadeTable.Odds o = s.table().trueOdds();
        String table = String.format(Locale.ROOT, "legendary %.3f%%, epic %.3f%%, rare %.3f%%, nothing %.3f%%",
                100 * o.of(Rarity.LEGENDARY), 100 * o.of(Rarity.EPIC), 100 * o.of(Rarity.RARE), 100 * o.nothing());
        Map<Rarity, Double> given = FightRewards.givenOdds(s.table(), s.pools());
        String gave = String.format(Locale.ROOT, "epic %.3f%%, rare %.3f%%, legendary %.3f%%",
                100 * given.getOrDefault(Rarity.EPIC, 0.0), 100 * given.getOrDefault(Rarity.RARE, 0.0),
                100 * given.getOrDefault(Rarity.LEGENDARY, 0.0));
        System.out.println("F11 ODDS table " + table);
        System.out.println("F11 ODDS given " + gave);
        assertEquals("legendary 2.000%, epic 98.000%, rare 0.000%, nothing 0.000%", table);
        assertEquals("epic 98.000%, rare 0.000%, legendary 2.000%", gave);
        assertTrue(FightRewards.alwaysGives(s.table(), s.pools()), "a roll always gives one item");
        // Per item, uniform within a rarity (Ben, 2026-11-19): each pool's items, its rarity's given share over the pool's
        // LOADED size. RESTATED 2026-12-18 (K1: + skreel_spear, K3): the divisor was a literal 3, so a fourth epic left this
        // green at 32.667 each; it is now the pool's own size, read from the load. Was "dragons_plume 2.000 knell_beam 32.667
        // whisper_of_the_void 32.667 voidren_eye 32.667".
        StringBuilder each = new StringBuilder();
        for (Rarity r : List.of(Rarity.LEGENDARY, Rarity.EPIC)) {
            List<String> pool = s.pools().get(r);
            for (String item : pool) {
                each.append(each.isEmpty() ? "" : " ").append(item)
                        .append(String.format(Locale.ROOT, " %.3f", 100 * given.get(r) / pool.size()));
            }
        }
        String perItem = each.toString();
        System.out.println("F11 ODDS per item " + perItem);
        // RESTATED 2026-12-19 (the Voidren Eye weapon deleted): three epics again, READ off this test's run ("F11 ODDS per item"). Was
        // "dragons_plume 2.000 knell_beam 24.500 whisper_of_the_void 24.500 voidren_eye 24.500 skreel_spear 24.500".
        assertEquals("dragons_plume 2.000 knell_beam 32.667 whisper_of_the_void 32.667 skreel_spear 32.667", perItem);
    }

    /**
     * THE SHIPPED FIGHT FILE NAMES IT, and the loader given the cascade resolves it to THE SAME loaded source object (no
     * second copy, no second registry). The Loaded line ends with the reward's clause.
     */
    @Test
    void theShippedFightFileNamesTheSourceAndResolvesToTheLoadedOne() {
        Map<String, LootContent> loot = ShippedLootPools.load(false, capturing());
        LootContent.Source s = loot.get("cascade").sources().get("dragon_fight");
        lines.clear();
        Map<String, FightContent> fights = new FightLoader(capturing(), FightLoaderTest.MOBS::contains,
                FightLoaderTest.SOUNDS::contains, null,
                id -> Optional.ofNullable(loot.get("cascade").sources().get(id)))
                .loadAll(new File("src/main/resources/content/fights"));
        FightContent.Reward r = fights.get("dragon").reward().orElseThrow(() -> new AssertionError("no reward: " + lines));
        assertEquals("dragon_fight", r.sourceId());
        assertSame(s, r.source(), "the loaded source itself");
        assertEquals(1, lines.size(), lines.toString());
        assertTrue(lines.getFirst().endsWith("; reward from 'dragon_fight'"), lines.getFirst());
    }

    /**
     * AMENDMENT 1, D5 (the seat, 2026-12-18): A REFUSED cascade.yml REFUSES dragon.yml WHOLE. With no loaded cascade the
     * lookup finds nothing, and the shipped fight file is refused by name: the fight is then ABSENT, not rewardless.
     * EXECUTED here and printed for the PR body.
     */
    @Test
    void aRefusedCascadeRefusesTheShippedFightWhole_loudlyAndByName() {
        lines.clear();
        Map<String, FightContent> fights = new FightLoader(capturing(), FightLoaderTest.MOBS::contains,
                FightLoaderTest.SOUNDS::contains, null, id -> Optional.empty())
                .loadAll(new File("src/main/resources/content/fights"));
        assertFalse(fights.containsKey("dragon"), "absent, not rewardless: " + fights.keySet());
        assertEquals(List.of("WARNING Refusing fight 'dragon' in dragon.yml: reward.source 'dragon_fight' names no source"
                + " in the loaded cascade (content/loot/, sources:)"), lines);
        System.out.println("F11 A1 REFUSED " + lines.getFirst());
    }

    /** The Loaded loot lines as a live and a dev server print them, EXECUTED and printed for the report. */
    @Test
    void theLootLoadedLines_liveAndDev() {
        ShippedLootPools.load(false, capturing());
        ShippedLootPools.load(true, capturing());
        lines.forEach(l -> System.out.println("F11 LOOT " + l));
        String head = "INFO Loaded loot 'cascade': default exotic 1.00% (truly 1.000%), legendary 3.00% (truly 2.970%),"
                + " epic 8.00% (truly 7.682%), rare 12.00% (truly 10.602%), uncommon 20.00% (truly 15.549%), common 40.00%"
                + " (truly 24.879%), nothing truly 37.318%; ";
        assertEquals(List.of(head + "1 sources [dragon_fight]", head + "2 sources [dragon_fight, dev_example_not_a_drop]"),
                lines);
    }
}
