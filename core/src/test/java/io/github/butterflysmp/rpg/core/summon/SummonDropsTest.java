package io.github.butterflysmp.rpg.core.summon;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RULING D (the seat's addendum 1 to the Mini Golem Seeds brief, 2026-12-01; Ben, addendum 2: "1. Yes, no item drops"):
 * A SUMMON'S DEATH DROPS NOTHING AND GIVES NO XP, every kind, however it dies. The decision over the death event's own
 * mutable drop list (any element type, so it is exercised here without a server).
 */
class SummonDropsTest {

    @Test
    void aSummonsDeath_clearsEveryStack_andItsXp() {
        List<String> drops = new ArrayList<>(List.of("iron_ingot x4", "poppy x1"));   // an iron golem's loot table, READ
        Optional<SummonDrops.Cleared> c = SummonDrops.clear(true, drops, 7);
        assertEquals(Optional.of(new SummonDrops.Cleared(2, 7)), c, "two stacks and 7 XP cleared, counted BEFORE clearing");
        assertEquals(List.of(), drops, "the event's own list is emptied");
    }

    @Test
    void aMobThatIsNoSummon_isUntouched() {
        List<String> drops = new ArrayList<>(List.of("iron_ingot x4", "poppy x1"));
        assertEquals(Optional.empty(), SummonDrops.clear(false, drops, 7), "no line, nothing cleared");
        assertEquals(List.of("iron_ingot x4", "poppy x1"), drops, "a vanilla iron golem drops its iron");
    }

    @Test
    void aSummonWithNothingToDrop_stillReportsIt() {
        List<String> drops = new ArrayList<>();
        assertEquals(Optional.of(new SummonDrops.Cleared(0, 0)), SummonDrops.clear(true, drops, 0),
                "the line is written for every summon's death, so a boot reads stacks=0 xp=0 rather than nothing");
    }

    @Test
    void theTraceLine_byNamedFields() {
        UUID owner = new UUID(1, 1), body = new UUID(1, 2);
        assertEquals("SUMMON drops_cleared owner=00000000-0000-0001-0000-000000000001"
                        + " body=00000000-0000-0001-0000-000000000002 entity=iron_golem stacks=2 xp=7 tick=90",
                SummonTrace.dropsCleared(owner.toString(), body, "iron_golem", new SummonDrops.Cleared(2, 7), 90));
        assertTrue(SummonTrace.dropsCleared("-", body, "wolf", new SummonDrops.Cleared(0, 0), 1).contains(" owner=- "),
                "a body whose tag names no owner prints -");
    }
}
