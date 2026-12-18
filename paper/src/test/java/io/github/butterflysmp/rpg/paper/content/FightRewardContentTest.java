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

    /** Exactly these tiers, rarest first, the last guaranteed (SEAT PLACEHOLDERS 2026-12-18: the old game's odds). */
    @Test
    void theShippedSourcesTiersAreExactlyTheOldGamesOddsInCascadeForm() {
        LootContent.Source s = dragonFight(false);
        assertEquals(List.of(new CascadeTable.Tier(Rarity.LEGENDARY, 0.02), new CascadeTable.Tier(Rarity.EPIC, 0.13),
                new CascadeTable.Tier(Rarity.RARE, 1.0)), s.table().tiers());
        assertTrue(s.table().guaranteed(), "the last tier is guaranteed");
    }

    /** Exactly these pools: no legendary pool (Dragon's Plume is not added), the two epics, the one rare. */
    @Test
    void theShippedSourcesPoolsAreExactlyThese() {
        Map<Rarity, List<String>> want = new EnumMap<>(Rarity.class);
        want.put(Rarity.EPIC, List.of("knell_beam", "whisper_of_the_void"));
        want.put(Rarity.RARE, List.of("voidren_eye"));
        assertEquals(want, dragonFight(false).pools());
        assertFalse(dragonFight(false).pools().containsKey(Rarity.LEGENDARY), "no legendary pool");
        assertEquals(List.of(), ShippedLootPools.sourcesNaming("dragons_plume").stream()
                .filter("dragon_fight"::equals).toList(), "Dragon's Plume is in no pool of the dragon's");
        assertFalse(ShippedLootPools.sourcesNaming("dragons_plume").isEmpty(),
                "CONTROL: the walk sees dragons_plume in the dev example's legendary pool");
        assertEquals(dragonFight(false).table().tiers(), dragonFight(true).table().tiers(), "the same tiers on a dev server");
        assertEquals(dragonFight(false).pools(), dragonFight(true).pools(), "and the same pools");
    }

    /**
     * THE TRUE ODDS, EXECUTED: the table's (legendary 2%, epic 12.74%, rare 85.26%, nothing 0%), and what is GIVEN once
     * the empty legendary pool falls through (epic 13%, rare 87%). Printed for the PR body.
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
        assertEquals("legendary 2.000%, epic 12.740%, rare 85.260%, nothing 0.000%", table);
        assertEquals("epic 13.000%, rare 87.000%, legendary 0.000%", gave);
        assertTrue(FightRewards.alwaysGives(s.table(), s.pools()), "a roll always gives one item");
        // Per item, uniform within a rarity (Ben, 2026-11-19): 6.5% each epic, 87% the Voidren Eye.
        assertEquals("6.500 6.500 87.000", String.format(Locale.ROOT, "%.3f %.3f %.3f",
                100 * given.get(Rarity.EPIC) / 2, 100 * given.get(Rarity.EPIC) / 2, 100 * given.get(Rarity.RARE)));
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
