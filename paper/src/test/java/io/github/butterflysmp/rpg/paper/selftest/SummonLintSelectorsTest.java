package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * X1: the lint's summon selectors are exactly one per entity a shipped summon uses, so a new summon entity cannot ship
 * with rows the lint is blind to. The CONTROL is the shipped count: one summon, so the set is not read off an empty load.
 */
class SummonLintSelectorsTest {

    @Test
    void oneSelectorPerShippedSummonEntity() {
        Logger log = Logger.getLogger("SummonLintSelectorsTest");
        log.setUseParentHandlers(false);
        var shipped = new SummonLoader(log, e -> true)
                .loadAll(Path.of("src", "main", "resources", "content", "summons").toFile());
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): + overgrown_golem, an iron golem as the Mini Golem is, so no new selector
        assertEquals(6, shipped.size(), "CONTROL: ls content/summons/*.yml | wc -l = 6 (RESTATED 2026-12-22: + beehive_hive; RESTATED 2026-12-18, R2: + voidren_eye_guardian; 3 before, 2026-12-01: + blaze_lantern_blaze; + mini_golem)");
        Set<String> want = new TreeSet<>();
        for (SummonDefinition d : shipped.all()) {
            want.add("type=minecraft:" + d.entity());
            // ADDED 2026-12-22 (u7/be-bees): a hive's bee is a body too, though it is no summon file of its own
            if (d.kind() instanceof SummonDefinition.Hive h) h.bees().ifPresent(b -> want.add("type=minecraft:" + b.bee().entity()));
        }
        assertEquals(want, new TreeSet<>(ScenarioLint.SUMMON_SELECTORS));
    }
}
