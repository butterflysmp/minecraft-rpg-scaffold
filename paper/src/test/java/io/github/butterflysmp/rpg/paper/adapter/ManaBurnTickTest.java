package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.Wither;
import io.github.butterflysmp.rpg.paper.content.StatusDefinition;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MANA BURN ON THE BURN POOL (Ben, 2026-12-20: "Mana Burn's +10/20/30% applies to the pool input, so 30% becomes
 * 33/36/39%"). The share is raised where the hit ADDS to the pool; the tick then pays pool / ticks left and is NOT
 * multiplied again.
 *
 * <p>REWRITTEN 2026-12-20. Until then this file pinned the seat's F2 ruling of 2026-11-24, that the percent multiplied
 * each settled TICK ({@code min(5% of max, cap)} x (1 + p/100)): rows {@code theTickOnAHundredHealthMobAtEachLevel},
 * {@code theStampMultipliesTheSettledTickNotTheCap} and {@code everyTickIsMultipliedAndAClearedStampStopsIt}, deleted
 * with the tick factor. Their ground is now {@code BurnPoolTest.manaBurnRaisesTheShareTo33_36_39} (core) and the rows
 * below.
 */
class ManaBurnTickTest {

    private static final double EPS = 1e-9;

    /**
     * The effective share at each level, through the loaded status's own share. Expected values are core's, EXECUTED in
     * {@code BurnPoolTest}: 0.30 x 1.1 / 1.2 / 1.3. Mutation: apply the percent twice -> reddens.
     */
    @Test
    void theShareIsRaisedAtEachLevel() {
        var scorch = new StatusDefinition.Scorch("scorch");
        assertEquals(0.30, ElementAccrual.effectiveShare(scorch, 0), EPS);
        assertEquals(0.30 * 1.1, ElementAccrual.effectiveShare(scorch, 10), EPS);
        assertEquals(0.30 * 1.2, ElementAccrual.effectiveShare(scorch, 20), EPS);
        assertEquals(0.30 * 1.3, ElementAccrual.effectiveShare(scorch, 30), EPS);
    }

    /** The store pays exactly what the boosted share put in, in equal parts: the tick is not boosted a second time. */
    @Test
    void theTickIsThePoolOverTheTicksAndNotBoostedAgain() {
        var scorch = new ScorchStatus();
        var clock = new FakeTickTarget();
        var sink = new FakeScorchSink(clock, 100.0);
        UUID mob = UUID.randomUUID();
        double share = ElementAccrual.effectiveShare(new StatusDefinition.Scorch("scorch"), 30);
        scorch.apply(mob, clock, sink, 60, share, 6, UUID.randomUUID(), "fire", 0,
                new HitAccrual(HitAccrual.weapon().rule(), 0, 30.0));
        assertEquals(60 * share, scorch.pool(mob), EPS);
        clock.advance(400);
        assertEquals(6, sink.count());
        sink.burns.forEach(b -> assertEquals(60 * share / 6, b.amount(), 1e-9, "pool / 6, once"));
        assertEquals(60 * share, sink.totalDealt(), 1e-9);
    }

    /**
     * THE DEATH FRAME READS THE STAMP AND THE POOL BEFORE THE FORGET, and hands them to the blast. Read from the source:
     * the listener needs a live death event. A read after {@code forget} returns 0, so the ORDER is what this row pins.
     */
    @Test
    void theDeathListenerReadsTheStampAndThePoolBeforeTheForgetAndHandsThemToTheBlast() throws java.io.IOException {
        String src = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/io/github/butterflysmp/rpg/paper/listener/RpgListeners.java"));
        int method = src.indexOf("public void onEntityDeath(EntityDeathEvent event)");
        assertTrue(method > 0, "the death listener was not found");
        int read = src.indexOf("double stamp = adapters.scorch().stamp(id);", method);
        int pool = src.indexOf("double pool = adapters.scorch().pool(id);", method);
        int forget = src.indexOf("adapters.scorch().forget(id);", method);
        int blast = src.indexOf("IgniteBlasts.blast(adapters, mob, applier, depth + 1, pool, stamp, maxHealth);", method);
        assertTrue(read > method && pool > method && forget > read && forget > pool, "read before the forget");
        assertTrue(blast > forget, "and handed to the blast");
    }

    /** Withering shares DotStatus and has no stamp: its tick is its own pool over its own ticks. */
    @Test
    void witheringIsUntouched() {
        var wither = new DotStatus(Wither.PERIOD_TICKS, "wither");
        var clock = new FakeTickTarget();
        var sink = new FakeScorchSink(clock, 100.0);
        assertTrue(wither.apply(UUID.randomUUID(), clock, sink, 50, Wither.DEFAULT_SHARE, 5, UUID.randomUUID(), "wither"));
        clock.advance(Wither.PERIOD_TICKS);
        assertEquals(1, sink.count());
        assertEquals(50 * Wither.DEFAULT_SHARE / 5, sink.burns.get(0).amount(), EPS);
    }
}
