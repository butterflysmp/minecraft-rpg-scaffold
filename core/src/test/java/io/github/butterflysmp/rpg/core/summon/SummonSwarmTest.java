package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.weapon.SummonLoreLines;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * SWARM (u7/bf-swarm, the seat's brief of 2026-12-22, S1). Ben: "It's guaranteed unique enchantment is Swarm - Adds
 * 6/12/18 seconds to the bee hive." Executed: the hive's life, its end, its bees and its tooltip at every level.
 */
class SummonSwarmTest {

    static final SummonDefinition.Hive HIVE = SummonBeesTest.HIVE;

    /** S1: 600 + seconds x 20, at no Swarm and each level; the end tick and the bees made, by walking the clock. */
    @Test
    void swarmLengthensTheHive_andItsBeesFollow_overEveryTick() {
        double[] seconds = {0, 6, 12, 18};
        int[] life = {600, 720, 840, 960};
        int[] bees = {5, 6, 7, 8};
        List<Long> firstEnd = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            SummonEnchants.AtCast at = SummonEnchants.AtCast.NONE.withSwarm(seconds[i]);
            int ticks = SummonHive.lifeTicks(HIVE, at);
            assertEquals(life[i], ticks, "seconds " + seconds[i]);
            long end = -1;
            int made = 0;
            for (long t = 0; t <= 1100; t++) {
                if (SummonHive.expired(t, ticks)) { end = t; break; }
                if (SummonHive.beeDue(t, HIVE.bees().orElseThrow().everyTicks(), ticks)) made++;
            }
            firstEnd.add(end);
            assertEquals(bees[i], made, "seconds " + seconds[i]);
            assertEquals(life[i] / 20 + "s", SummonLoreLines.stats(SummonBeesTest.hiveDef(), 100, at).get(1).value());
        }
        assertEquals(List.of(600L, 720L, 840L, 960L), firstEnd);
    }

    /** S1: a negative or non-finite Swarm is refused at the record, as every enchant's at-cast value is. */
    @Test
    void aBadSwarmIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> SummonEnchants.AtCast.NONE.withSwarm(-1));
        assertThrows(IllegalArgumentException.class, () -> SummonEnchants.AtCast.NONE.withSwarm(Double.NaN));
        assertEquals(0.0, SummonEnchants.AtCast.NONE.swarm());
        assertEquals(SummonEnchants.AtCast.NONE, new SummonEnchants.AtCast(0, 0, 0, 0, 0, 0, 0, 0));
    }
}
