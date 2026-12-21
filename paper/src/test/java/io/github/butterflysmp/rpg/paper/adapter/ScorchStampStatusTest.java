package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MANA BURN'S STAMP ON THE SCORCH (F1, the seat's ruling of 2026-11-24 on PR F; R8, 2026-12-20). The scorch keeps the
 * stamp of the most recent hit that carried one in its own right: a plain fire hit sets 0 (the stamp follows the
 * credit, as F1 ruled); a blast hands the dead mob's stamp on to a survivor that has none, and leaves a survivor's own
 * stamp alone. Since the burn pool the stamp no longer moves any tick (the boost is in the pool input): it is the
 * percent the Ignite FLOOR of this mob will be raised by. The rule's own arithmetic is core's {@code StoredStampTest}.
 */
class ScorchStampStatusTest {

    private static final UUID ALICE = UUID.randomUUID();
    private static final UUID BOB = UUID.randomUUID();

    private static HitAccrual stamped(double percent) {
        return HitAccrual.weapon().withScorchStamp(percent);
    }

    private static boolean hit(ScorchStatus s, UUID mob, FakeTickTarget clock, FakeScorchSink sink, double dealt,
                               UUID applier, HitAccrual accrual) {
        return s.apply(mob, clock, sink, dealt, 0.30, 6, applier, "fire", accrual.depth(), accrual);
    }

    @Test
    void theScorchKeepsTheStampOfTheHitThatAppliedIt() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        UUID mob = UUID.randomUUID();
        assertEquals(0.0, scorch.stamp(mob), 0.0, "not scorched: no stamp");
        hit(scorch, mob, clock, new FakeScorchSink(clock, 100.0), 60, ALICE, stamped(30.0));
        assertEquals(30.0, scorch.stamp(mob), 0.0);
        assertEquals(ALICE, scorch.applier(mob));
    }

    /** F1: an unenchanted hit on a stamped scorch clears the stamp (the stamp follows the credit). */
    @Test
    void anUnenchantedRefreshClearsTheStamp() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = new FakeScorchSink(clock, 100.0);
        UUID mob = UUID.randomUUID();
        hit(scorch, mob, clock, sink, 60, ALICE, stamped(30.0));
        hit(scorch, mob, clock, sink, 60, BOB, HitAccrual.weapon());
        assertEquals(0.0, scorch.stamp(mob), 0.0, "the stamp follows the credit, the newest applier's");
        assertEquals(BOB, scorch.applier(mob), "and the credit is Bob's");
    }

    /** And the other way: a Mana Burn hit on a plain scorch stamps it. */
    @Test
    void anEnchantedRefreshStampsAPlainScorch() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = new FakeScorchSink(clock, 100.0);
        UUID mob = UUID.randomUUID();
        hit(scorch, mob, clock, sink, 60, BOB, HitAccrual.weapon());
        assertEquals(0.0, scorch.stamp(mob), 0.0, "a plain hit carries no stamp");
        hit(scorch, mob, clock, sink, 60, ALICE, stamped(20.0));
        assertEquals(20.0, scorch.stamp(mob), 0.0);
    }

    /**
     * R8, THE HAND-ON: a blast's accrual (depth > 0) carries the dead mob's stamp. On a body with no stamp it is stored;
     * on a body with one of its own, that one stays. Mutation: store the handed stamp unconditionally -> the second
     * assertion reddens; never store it -> the first does.
     */
    @Test
    void aBlastHandsTheDeadMobsStampToASurvivorWithNone() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = new FakeScorchSink(clock, 100.0);
        UUID bare = UUID.randomUUID();
        UUID own = UUID.randomUUID();
        HitAccrual blast = HitAccrual.chained(1).withHandedStamp(30.0);

        hit(scorch, bare, clock, sink, 20, ALICE, blast);
        assertEquals(30.0, scorch.stamp(bare), 0.0, "an unstamped survivor takes the dead mob's stamp");

        hit(scorch, own, clock, sink, 60, BOB, stamped(10.0));
        hit(scorch, own, clock, sink, 20, ALICE, blast);
        assertEquals(10.0, scorch.stamp(own), 0.0, "a survivor's own stamp stays");
    }

    /** A hit that adds nothing applies nothing, so it changes no stamp. */
    @Test
    void aHitThatAddsNothingLeavesTheStamp() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = new FakeScorchSink(clock, 100.0);
        UUID mob = UUID.randomUUID();
        hit(scorch, mob, clock, sink, 60, ALICE, stamped(30.0));
        hit(scorch, mob, clock, sink, 0, BOB, HitAccrual.weapon());
        assertEquals(30.0, scorch.stamp(mob), 0.0);
    }

    /**
     * THE PORT HANDS THE HIT'S ACCRUAL TO THE SCORCH, read from the source because the site is the paper adapter's (it
     * needs a live entity). Anchored at both ends: the accrual-driven scorch apply ends with the depth and the accrual.
     */
    @Test
    void thePortHandsTheHitsAccrualToTheScorchItApplies() throws java.io.IOException {
        String src = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/io/github/butterflysmp/rpg/paper/adapter/BukkitCombatant.java"));
        String needle = "element, accrual.depth() + 1,";
        int at = src.indexOf(needle);
        assertTrue(at > 0, "the accrual-driven scorch apply was not found");
        // The apply is the CONDITION of the flame's `if` (A4, 2026-11-27), so the call ends at the `{` that opens it.
        String after = src.substring(at + needle.length(), src.indexOf("{", at));
        assertTrue(after.trim().endsWith("accrual))"), "the accrual is not handed on: " + after);
    }

    /** The burn ended or was forgotten: the stamp goes with it, so a later plain scorch carries none. */
    @Test
    void theStampEndsWithTheBurn() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = new FakeScorchSink(clock, 100.0);
        UUID mob = UUID.randomUUID();
        hit(scorch, mob, clock, sink, 60, ALICE, stamped(30.0));
        assertTrue(scorch.forget(mob));
        assertEquals(0.0, scorch.stamp(mob), 0.0, "forgotten");
        scorch.apply(mob, clock, sink, 60, 0.30, 2, ALICE, "fire", 0, stamped(30.0));
        clock.advance(40);
        assertEquals(0.0, scorch.stamp(mob), 0.0, "ran out");
        hit(scorch, mob, clock, sink, 60, BOB, HitAccrual.weapon());
        assertEquals(0.0, scorch.stamp(mob), 0.0, "a later plain scorch carries none");
    }
}
