package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SEAT'S AMENDMENT 1 TO THE BLAZE TRAIN (2026-12-22), A1 and A2, executed.
 *
 * <p>A1: a removal drops the body's run with everything else the store keeps for it ({@code forget}); the run it dropped
 * is handed to the removal ({@link SummonStore#takeDroppedTrain}) exactly once, and a run that was CHARGING or DASHING
 * writes one train-end line there; a DONE or absent one writes none ({@link SummonTrain#writesOnRemoval}). The dismount
 * that follows finds no run ({@link SummonStore#trainEnded} empty), so it writes no second line.
 *
 * <p>A2: a dismount that ends a run in its DASH stops the blaze dead, y included ({@link SummonTrain#stopsDead}); every
 * other dismount keeps its vertical speed, as before.
 */
class BlazeTrainEndsTest {

    private static final UUID HIM = new UUID(9, 1), BODY = new UUID(9, 2), NEXT = new UUID(9, 5);
    private static final SummonDefinition.Train TRAIN = BlazeTrainTest.TRAIN;   // charge 40, dash 80

    private static SummonStore.Summon cast(UUID body) {
        SummonDefinition blaze = new SummonDefinition("blaze_lantern_blaze", "blaze", "n", 160, 30, OptionalDouble.of(1.0),
                SummonSentryTest.sentry());
        return SummonStore.Summon.cast(HIM, "blaze_lantern", body, blaze, 100, "fire",
                SummonEnchants.AtCast.NONE.withTrain(25));
    }

    private static SummonStore running(long click) {
        SummonStore store = new SummonStore();
        store.place(cast(BODY));
        assertTrue(store.trainStarted(BODY, SummonTrain.start(click, TRAIN)));
        return store;
    }

    /** The decision, at each phase of a run clicked at tick 1000 (charge 1000..1039, dash 1040..1119, done from 1120). */
    @Test
    void a1_aChargingOrDashingRunWritesOnARemoval_aDoneOrAbsentOneDoesNot() {
        SummonTrain.Run run = SummonTrain.start(1000, TRAIN);
        long[] ticks = {1000, 1039, 1040, 1119, 1120, 2000};
        boolean[] writes = {true, true, true, true, false, false};
        for (int i = 0; i < ticks.length; i++) {
            assertEquals(writes[i], SummonTrain.writesOnRemoval(Optional.of(run), ticks[i]), "tick " + ticks[i]);
        }
        assertFalse(SummonTrain.writesOnRemoval(Optional.empty(), 1000), "no run: none");
    }

    /** Every store path that drops a body hands its run over ONCE, and the dismount after it finds none. */
    @Test
    void a1_everyRemovalPath_handsTheDroppedRunOverExactlyOnce() {
        // remove (death, killed, dismiss, unequip, void, backstop, ...)
        SummonStore one = running(1000);
        SummonTrain.Run run = one.train(BODY).orElseThrow();
        one.remove(BODY);
        assertEquals(Optional.empty(), one.trainEnded(BODY), "the dismount that follows finds no run: no second line");
        assertEquals(Optional.of(run), one.takeDroppedTrain(BODY), "the removal takes it");
        assertEquals(Optional.empty(), one.takeDroppedTrain(BODY), "once");
        assertEquals(0, one.trainsDropped(), "nothing left behind");
        // removeAllOf (his death, quit, world change)
        SummonStore his = running(1000);
        assertEquals(1, his.removeAllOf(HIM).size());
        assertEquals(1, his.trainsDropped());
        assertTrue(his.takeDroppedTrain(BODY).isPresent());
        assertEquals(Optional.empty(), his.takeDroppedTrain(BODY));
        // removeAll (server stop)
        SummonStore all = running(1000);
        assertEquals(1, all.removeAll().size());
        assertTrue(all.takeDroppedTrain(BODY).isPresent());
        assertEquals(0, all.trainsDropped());
        // place, a recast replacing the running blaze
        SummonStore recast = running(1000);
        assertEquals(List.of(BODY), recast.place(cast(NEXT)).map(SummonStore.Summon::body).stream().toList());
        assertTrue(recast.takeDroppedTrain(BODY).isPresent(), "the replaced body's run");
        assertEquals(Optional.empty(), recast.takeDroppedTrain(NEXT), "the new body has none");
        // a run already ended through the one door is not dropped again
        SummonStore ended = running(1000);
        assertTrue(ended.trainEnded(BODY).isPresent());
        ended.remove(BODY);
        assertEquals(Optional.empty(), ended.takeDroppedTrain(BODY), "ended before the removal: no second line");
        // no run at all
        SummonStore idle = new SummonStore();
        idle.place(cast(BODY));
        idle.remove(BODY);
        assertEquals(Optional.empty(), idle.takeDroppedTrain(BODY));
        assertEquals(0, idle.trainsDropped());
    }

    /** A2: the dismount's ended run stops the blaze dead only while it was dashing. */
    @Test
    void a2_aDismountMidDash_zeroesTheWholeVelocity_anyOtherKeepsItsVerticalSpeed() {
        SummonTrain.Run run = SummonTrain.start(1000, TRAIN).dashFrom(new Vec3(0, 64, 0));
        long[] ticks = {1000, 1039, 1040, 1119, 1120};
        boolean[] dead = {false, false, true, true, false};
        for (int i = 0; i < ticks.length; i++) {
            assertEquals(dead[i], SummonTrain.stopsDead(Optional.of(run), ticks[i]), "tick " + ticks[i]);
        }
        assertFalse(SummonTrain.stopsDead(Optional.empty(), 1050), "no run: today's dismount");
    }
}
