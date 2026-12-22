package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 3b's pure core (the seat, 2026-11-24): the store, scaling (D3), the removal causes (D7), the backstop, the traces. */
class SummonLifecycleTest {

    private static final UUID HIM = new UUID(0, 1), OTHER = new UUID(0, 2);
    private static final UUID B1 = new UUID(1, 1), B2 = new UUID(1, 2), B3 = new UUID(1, 3);
    private static final SummonDefinition WOLF = new SummonDefinition("test_wolf", "wolf", "{owner}'s Wolf", 100, 20,
            8, 30, 32, 48, 20, 100);

    @Test
    void scalingIsAuthoredTimesScoreOverHundredFixedAtTheCast() {
        SummonStore.Summon s = SummonStore.Summon.cast(HIM, "whistle", B1, WOLF, 150, "nature");
        assertEquals(150.0, s.health(), 1e-9, "100 x 150 / 100");
        assertEquals(30.0, s.damage(), 1e-9, "20 x 150 / 100");
        assertEquals(150, s.score(), "the score it was cast at, kept");
        SummonStore.Summon high = SummonStore.Summon.cast(HIM, "whistle", B1, WOLF, 250, "nature");
        assertEquals(250.0, high.health(), 1e-9);
        assertEquals(50.0, high.damage(), 1e-9);
        // READ, GearScore: the score is clamped to its legal band (MIN 100) before it scales; the summon keeps the one used.
        SummonStore.Summon low = SummonStore.Summon.cast(HIM, "whistle", B1, WOLF, 75, "nature");
        assertEquals(100.0, low.health(), 1e-9, "75 is below the band: 100 x 100 / 100");
        assertEquals(100, low.score(), "the score it was scaled at, not the one asked");
    }

    @Test
    void theStoreCountsByWeaponAndAReplaceHandsBackTheOldBody() {
        SummonStore store = new SummonStore();
        assertEquals(Optional.empty(), store.place(SummonStore.Summon.cast(HIM, "whistle", B1, WOLF, 100, "nature")));
        assertEquals(Optional.empty(), store.place(SummonStore.Summon.cast(HIM, "horn", B2, WOLF, 100, "nature")));
        assertEquals(Optional.empty(), store.place(SummonStore.Summon.cast(OTHER, "whistle", B3, WOLF, 100, "nature")));
        assertEquals(Set.of("whistle", "horn"), store.liveWeapons(HIM), "his, by weapon id");
        assertTrue(store.owns(B1) && store.owns(B2) && store.owns(B3));
        UUID b4 = new UUID(1, 4);
        assertEquals(B1, store.place(SummonStore.Summon.cast(HIM, "whistle", b4, WOLF, 100, "nature")).orElseThrow().body(),
                "a recast of the same weapon hands back the body it replaces");
        assertFalse(store.owns(B1));
        assertEquals(Optional.of(HIM), store.remove(b4).map(SummonStore.Summon::owner));
        assertEquals(List.of(B2), store.removeAllOf(HIM).stream().map(SummonStore.Summon::body).toList());
        assertEquals(Set.of(), store.liveWeapons(HIM));
        assertEquals(List.of(B3), store.removeAll().stream().map(SummonStore.Summon::body).toList(), "server stop");
        assertFalse(store.owns(B3));
    }

    /**
     * R3 (the seat, 2026-11-25): the guard's CURRENT target is published by body, so the probe reads ours and not the
     * body's vanilla target; it goes with the body on every way out, the replace included (which also used to leave the
     * replaced body's DIRECTED order behind).
     */
    @Test
    void theGuardsCurrentTargetIsPublishedAndGoesWithTheBody() {
        SummonStore store = new SummonStore();
        UUID mob = new UUID(9, 9);
        SummonGuard.Held held = new SummonGuard.Held(mob, SummonGuard.Why.TARGETING, false);   // G7: published with its tier
        store.place(SummonStore.Summon.cast(HIM, "whistle", B1, WOLF, 100, "nature"));
        assertEquals(Optional.empty(), store.current(B1), "nothing chosen yet");
        store.setCurrent(B1, Optional.of(held));
        assertEquals(Optional.of(mob), store.current(B1));
        assertEquals(Optional.of(SummonGuard.Why.TARGETING), store.currentTier(B1), "and the tier it is held at");
        store.setCurrent(B1, Optional.empty());
        assertEquals(Optional.empty(), store.current(B1), "a drop clears it");
        store.setCurrent(B2, Optional.of(held));
        assertEquals(Optional.empty(), store.current(B2), "only an owned body publishes one");

        store.setCurrent(B1, Optional.of(held));
        store.direct(B1, mob);
        UUID b4 = new UUID(1, 4);
        store.place(SummonStore.Summon.cast(HIM, "whistle", b4, WOLF, 100, "nature"));   // the replace
        assertEquals(Optional.empty(), store.current(B1), "the replaced body's current goes");
        assertEquals(Optional.empty(), store.directed(B1), "and its directed order too");

        store.setCurrent(b4, Optional.of(held));
        store.remove(b4);
        assertEquals(Optional.empty(), store.current(b4), "remove");
        store.place(SummonStore.Summon.cast(HIM, "whistle", B1, WOLF, 100, "nature"));
        store.setCurrent(B1, Optional.of(held));
        store.removeAllOf(HIM);
        assertEquals(Optional.empty(), store.current(B1), "removeAllOf");
        store.place(SummonStore.Summon.cast(HIM, "whistle", B1, WOLF, 100, "nature"));
        store.setCurrent(B1, Optional.of(held));
        store.removeAll();
        assertEquals(Optional.empty(), store.current(B1), "removeAll");
    }

    @Test
    void eachRemovalCauseIsOneValueWithItsLogToken() {
        assertEquals(List.of("death", "owner-death", "quit", "world", "replace", "stop", "clear", "orphan", "backstop",
                "void", "killed", "dismiss", "unequip", "expired"), Arrays.stream(SummonRemoval.values()).map(SummonRemoval::token).toList());
    }

    @Test
    void theBackstopDecision() {
        assertEquals(SummonBackstop.Verdict.REMOVE, SummonBackstop.decide(false, true, 0), "a body the store does not own");
        assertEquals(SummonBackstop.Verdict.REMOVE, SummonBackstop.decide(true, false, 0),
                "its owner is not online in its world");
        assertEquals(SummonBackstop.Verdict.RESTRIP, SummonBackstop.decide(true, true, 1),
                "D1(a)'s UNVERIFIED, guarded: a goal not ours came back");
        assertEquals(SummonBackstop.Verdict.KEEP, SummonBackstop.decide(true, true, 0));
        assertEquals(SummonBackstop.Verdict.REMOVE, SummonBackstop.decide(false, true, 3), "removal before a restrip");
        assertEquals(20, SummonBackstop.PERIOD_TICKS, "the seat's 20 ticks");
    }

    /** O3: foreign goals are counted by KEY; ours never count, whatever their number. */
    @Test
    void foreignGoalsAreCountedByKeyNotByNumber() {
        assertEquals(0, SummonBackstop.foreignGoals(List.of(), "rpg"));
        assertEquals(0, SummonBackstop.foreignGoals(List.of("rpg", "rpg"), "rpg"), "two of ours: none foreign");
        assertEquals(2, SummonBackstop.foreignGoals(List.of("rpg", "minecraft", "minecraft"), "rpg"));
        assertEquals(1, SummonBackstop.foreignGoals(List.of("minecraft"), "rpg"));
    }

    /** O2: a body already gone has no position. */
    @Test
    void aGoneBodyIsLoggedAtUnknown() {
        SummonStore.Summon s = SummonStore.Summon.cast(HIM, "whistle", B1, WOLF, 150, "nature");
        TraceLines.assertLineThenNoItem("SUMMON removed owner=" + HIM + " weapon=whistle body=" + B1 + " at=unknown cause=death",
                SummonTrace.removed(s, null, SummonRemoval.DEATH));
    }

    @Test
    void theTraceLinesCarryOwnerWeaponBodyAndPosition() {
        SummonStore.Summon s = SummonStore.Summon.cast(HIM, "whistle", B1, WOLF, 150, "nature");
        Vec3 at = new Vec3(1.5, 64, -2.25);
        String where = "owner=" + HIM + " weapon=whistle body=" + B1 + " at=1.50 64.00 -2.25";
        TraceLines.assertLineThenNoItem("SUMMON spawn " + where + " summon=test_wolf score=150 health=150.000 damage=30.000",
                SummonTrace.spawn(s, at));
        // G7 (the seat, 2026-11-26): the line names the target, the tier it is HELD at, a drop, and the reason it changed.
        TraceLines.assertLineThenNoItem("SUMMON target " + where + " target=" + B2 + " why=damaged reason=acquired:damaged tick=4100",
                SummonTrace.target(s, at, new SummonGuard.Decision(java.util.Optional.of(new SummonGuard.Held(B2,
                        SummonGuard.Why.DAMAGED, false)), SummonGuard.Change.ACQUIRED, java.util.Optional.empty(),
                        java.util.Optional.empty(), false, false), 4100L));
        TraceLines.assertLineThenNoItem("SUMMON target " + where + " target=none why=none dropped=range reason=dropped:range tick=4101",
                SummonTrace.target(s, at, new SummonGuard.Decision(java.util.Optional.empty(), SummonGuard.Change.DROPPED,
                        java.util.Optional.empty(), java.util.Optional.of(SummonGuard.Dropped.RANGE), false, false), 4101L));
        TraceLines.assertLineThenNoItem("SUMMON target " + where + " target=" + B2 + " why=targeting reason=kept tick=4102",
                SummonTrace.target(s, at, new SummonGuard.Decision(java.util.Optional.of(new SummonGuard.Held(B2,
                        SummonGuard.Why.TARGETING, true)), SummonGuard.Change.KEPT, java.util.Optional.empty(),
                        java.util.Optional.empty(), false, false), 4102L));
        TraceLines.assertLineThenNoItem("SUMMON target " + where + " target=" + B2 + " why=directed reason=switched:targeting->directed tick=4103",
                SummonTrace.target(s, at, new SummonGuard.Decision(java.util.Optional.of(new SummonGuard.Held(B2,
                        SummonGuard.Why.DIRECTED, false)), SummonGuard.Change.SWITCHED,
                        java.util.Optional.of(SummonGuard.Why.TARGETING), java.util.Optional.empty(), false, false), 4103L));
        TraceLines.assertLineThenNoItem("SUMMON hit " + where + " victim=" + B3
                        + " authored=20.000 score=150 sent=30.000 crit=none class=0 level=0 element=nature tick=4321",
                SummonTrace.hit(s, at, B3, WOLF.damage(), "nature", 4321L));   // X2: the tick the cadence is read on
        TraceLines.assertLineThenNoItem("SUMMON teleport " + where + " from=9.00 64.00 0.00", SummonTrace.teleport(s, at, new Vec3(9, 64, 0)));
        TraceLines.assertLineThenNoItem("SUMMON removed " + where + " cause=owner-death", SummonTrace.removed(s, at, SummonRemoval.OWNER_DEATH));
        TraceLines.assertLineThenNoItem("SUMMON goals restored " + where + " foreign=2", SummonTrace.goalsRestored(s, at, 2));
    }
}
