package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.loot.CascadeTable;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F11 (the seat's brief, 2026-12-18): THE FIGHT FILE'S {@code reward:} KEY. Present, absent, and every refusal, each by
 * its whole warning. A reward that could roll nothing is refused at LOAD, never discovered at a win. The sources here are
 * in memory, so each refusal is CAUSED, not assumed (no shipped content reaches them).
 */
class FightRewardLoaderTest {

    @TempDir
    Path dir;

    private final List<String> lines = new ArrayList<>();
    private final Logger log = capturing();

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

    private static Map<Rarity, List<String>> pools(Rarity r, String... items) {
        Map<Rarity, List<String>> p = new EnumMap<>(Rarity.class);
        p.put(r, List.of(items));
        return p;
    }

    private static final LootContent.Source GOOD_SOURCE = new LootContent.Source(new CascadeTable(List.of(
            new CascadeTable.Tier(Rarity.EPIC, 0.13), new CascadeTable.Tier(Rarity.RARE, 1.0))),
            pools(Rarity.RARE, "voidren_eye"));
    /** Its last tier is NOT guaranteed: a roll may give nothing. */
    private static final LootContent.Source MAY_MISS = new LootContent.Source(new CascadeTable(List.of(
            new CascadeTable.Tier(Rarity.EPIC, 0.13), new CascadeTable.Tier(Rarity.RARE, 0.99))),
            pools(Rarity.RARE, "voidren_eye"));
    /** Guaranteed, but the guaranteed tier has no pool: it falls through to nothing. */
    private static final LootContent.Source NO_LAST_POOL = new LootContent.Source(new CascadeTable(List.of(
            new CascadeTable.Tier(Rarity.EPIC, 0.13), new CascadeTable.Tier(Rarity.RARE, 1.0))),
            pools(Rarity.EPIC, "knell_beam"));

    private static final Map<String, LootContent.Source> SOURCES = Map.of("good", GOOD_SOURCE, "may_miss", MAY_MISS,
            "no_last_pool", NO_LAST_POOL);

    private Map<String, FightContent> load(String tail) throws IOException {
        Files.writeString(dir.resolve("test.yml"), FightLoaderTest.GOOD + tail, StandardCharsets.UTF_8);
        return new FightLoader(log, FightLoaderTest.MOBS::contains, FightLoaderTest.SOUNDS::contains, null,
                id -> Optional.ofNullable(SOURCES.get(id))).loadAll(new File(dir.toString()));
    }

    private void refused(String tail, String warning) throws IOException {
        Map<String, FightContent> got = load(tail);
        assertTrue(got.isEmpty(), "refused whole: " + lines);
        assertEquals(List.of("WARNING Refusing fight 'test' in test.yml: " + warning), lines);
    }

    @Test
    void absent_noReward_andTheLineSaysSo() throws IOException {
        FightContent f = load("").get("test");
        assertEquals(Optional.empty(), f.reward(), lines.toString());
        assertTrue(lines.getFirst().endsWith("; no reward"), lines.getFirst());
    }

    @Test
    void present_resolvedToTheLoadedSource_andTheLineNamesIt() throws IOException {
        FightContent f = load("reward:\n  source: good\n").get("test");
        FightContent.Reward r = f.reward().orElseThrow(() -> new AssertionError(lines.toString()));
        assertEquals("good", r.sourceId());
        assertSame(GOOD_SOURCE, r.source());
        assertTrue(lines.getFirst().endsWith("; reward from 'good'"), lines.getFirst());
    }

    /** THE MUTATION "the fight file's unknown source accepted" turns this red. */
    @Test
    void anUnknownSourceIsRefusedByName() throws IOException {
        refused("reward:\n  source: nope\n",
                "reward.source 'nope' names no source in the loaded cascade (content/loot/, sources:)");
    }

    /** THE MUTATION "the last tier made not guaranteed and accepted" turns this red. */
    @Test
    void aSourceThatIsNotGuaranteedIsRefusedByName() throws IOException {
        refused("reward:\n  source: may_miss\n", "reward.source 'may_miss' is not guaranteed: its last tier, rare at 0.99,"
                + " may miss, and a fight's reward must always give one item");
    }

    @Test
    void aGuaranteedTierWithNoPoolIsRefusedByName() throws IOException {
        refused("reward:\n  source: no_last_pool\n", "reward.source 'no_last_pool' has no pool for its guaranteed tier"
                + " rare, so a roll may give nothing, and a fight's reward must always give one item");
    }

    @Test
    void aDevSourceIsRefusedByName() throws IOException {
        refused("reward:\n  source: dev_example_not_a_drop\n", "reward.source 'dev_example_not_a_drop' is a dev source"
                + " (it starts 'dev_'): a fight's reward must name a real source");
    }

    @Test
    void aRewardWithNoSourceIsRefusedByName() throws IOException {
        refused("reward:\n  other: 1\n", "reward needs 'source:', a cascade source's id (content/loot/), and it is missing");
    }

    @Test
    void aScalarRewardIsRefusedByName() throws IOException {
        refused("reward: good\n", "no 'reward:' section (it is a scalar; it needs indented keys)");
    }

    /** Built WITHOUT the cascade (the loaders that predate F11): the source is recorded, unchecked and unresolved. */
    @Test
    void withoutTheCascadeTheSourceIsUncheckedAndUnresolved() throws IOException {
        Files.writeString(dir.resolve("test.yml"), FightLoaderTest.GOOD + "reward:\n  source: nope\n",
                StandardCharsets.UTF_8);
        FightContent f = new FightLoader(log, FightLoaderTest.MOBS::contains, FightLoaderTest.SOUNDS::contains)
                .loadAll(new File(dir.toString())).get("test");
        FightContent.Reward r = f.reward().orElseThrow(() -> new AssertionError(lines.toString()));
        assertEquals("nope", r.sourceId());
        assertNull(r.source(), "unresolved: the fight pays nothing with it and says so at the win");
    }
}
