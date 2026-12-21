package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * R1, R2, R5, R6, R7, R9, R11, R12 and R15 (the seat's brief, PR 4, 2026-12-08). The steering's figures were EXECUTED
 * (jshell, 2026-12-08, this class's {@code steer}); the tolerance 1e-12 is CC'S CALL, for the sin and cos of a whole
 * degree, which land a few ulps off the exact axis.
 */
class SummonRideTest {

    /** The wolf's ride: speed 7.0 (SEAT PLACEHOLDER), step 1.0 (BEN), notice 60 (SEAT PLACEHOLDER). */
    static final SummonDefinition.Ride RIDE = new SummonDefinition.Ride(7.0, 1.0, 60);

    private static SummonRide.Input keys(boolean f, boolean b, boolean l, boolean r) {
        return new SummonRide.Input(f, b, l, r, false);
    }

    // ---- R6: the steering ----

    @Test
    void theSteeringGoesWhereHeLooks_atTheRideSpeedOverTwenty() {
        Vec3 fwd0 = SummonRide.steer(0, keys(true, false, false, false), 7.0);
        assertEquals(0.0, fwd0.x(), 1e-12, "yaw 0 forward is +z");
        assertEquals(0.35, fwd0.z(), 1e-12, "7.0 blocks a second is 0.35 a tick");
        assertEquals(0.0, fwd0.y(), 0.0, "never vertical");

        Vec3 fwdEast = SummonRide.steer(-90, keys(true, false, false, false), 7.0);
        assertEquals(0.35, fwdEast.x(), 1e-12, "yaw -90 forward is +x at 0.35");
        assertEquals(0.0, fwdEast.z(), 1e-12);

        Vec3 left0 = SummonRide.steer(0, keys(false, false, true, false), 7.0);
        assertEquals(0.35, left0.x(), 1e-12, "yaw 0 left is +x");
        assertEquals(0.0, left0.z(), 1e-12);
        Vec3 right0 = SummonRide.steer(0, keys(false, false, false, true), 7.0);
        assertEquals(-0.35, right0.x(), 1e-12, "control: right is -x");
        Vec3 back0 = SummonRide.steer(0, keys(false, true, false, false), 7.0);
        assertEquals(-0.35, back0.z(), 1e-12, "control: back is -z");

        Vec3 diag = SummonRide.steer(0, keys(true, false, true, false), 7.0);
        assertEquals(0.35, Math.hypot(diag.x(), diag.z()), 1e-12, "a diagonal has the same length");
        assertTrue(diag.x() > 0 && diag.z() > 0, "forward-left at yaw 0 is +x +z");
    }

    @Test
    void oppositeKeysAndNoKeysGiveZero() {
        assertEquals(Vec3.ZERO, SummonRide.steer(37, SummonRide.Input.NONE, 7.0), "no keys");
        assertEquals(Vec3.ZERO, SummonRide.steer(37, keys(true, true, false, false), 7.0), "forward and back");
        assertEquals(Vec3.ZERO, SummonRide.steer(37, keys(false, false, true, true), 7.0), "left and right");
        assertEquals(Vec3.ZERO, SummonRide.steer(37, keys(true, true, true, true), 7.0), "all four");
        Vec3 jumpOnly = SummonRide.steer(37, new SummonRide.Input(false, false, false, false, true), 7.0);
        assertEquals(Vec3.ZERO, jumpOnly, "the jump moves nothing (R8: Space never hops)");
    }

    // ---- R7: one tick ----

    @Test
    void oneTickWritesTheSteeringAndKeepsTheVertical_andNothingInAFlight() {
        Vec3 v = SummonRide.tickVelocity(false, -90, keys(true, false, false, false), 7.0, -0.0784).orElseThrow();
        assertEquals(0.35, v.x(), 1e-12);
        assertEquals(-0.0784, v.y(), 0.0, "the body's own vertical, unchanged");
        assertEquals(Optional.empty(), SummonRide.tickVelocity(true, -90, keys(true, false, false, false), 7.0, 0.3),
                "in a leap's flight the ride writes no velocity");
        Vec3 still = SummonRide.tickVelocity(false, 0, SummonRide.Input.NONE, 7.0, -0.0784).orElseThrow();
        assertEquals(new Vec3(0, -0.0784, 0), still, "no key: the horizontal is stopped, the vertical kept");
    }

    // ---- R9: the jump's edge ----

    @Test
    void theJumpLeapsOnItsPress_notWhileHeld_notOnItsRelease() {
        SummonRide.Input up = SummonRide.Input.NONE;
        SummonRide.Input down = new SummonRide.Input(false, false, false, false, true);
        SummonRide.Input downFwd = new SummonRide.Input(true, false, false, false, true);
        assertTrue(SummonRide.jumpPressed(up, down));
        assertFalse(SummonRide.jumpPressed(down, downFwd), "held while another key changes");
        assertFalse(SummonRide.jumpPressed(down, up), "released");
        assertFalse(SummonRide.jumpPressed(up, up));
    }

    // ---- R1: the block ----

    @Test
    void theBlockRefusesANonPositiveSpeedOrStep_andANoticeOfNoTicks() {
        assertEquals("ride.speed must be more than 0, was 0.0", message(() -> new SummonDefinition.Ride(0, 1, 60)));
        assertEquals("ride.speed must be more than 0, was NaN", message(() -> new SummonDefinition.Ride(Double.NaN, 1, 60)));
        assertEquals("ride.step_height must be more than 0, was -1.0", message(() -> new SummonDefinition.Ride(7, -1, 60)));
        assertEquals("ride.notice_ticks must be more than 0, was 0", message(() -> new SummonDefinition.Ride(7, 1, 0)));
        new SummonDefinition.Ride(0.1, 0.1, 1);   // control: the least values load
    }

    private static String message(Runnable r) {
        return assertThrows(IllegalArgumentException.class, r::run).getMessage();
    }

    @Test
    void onlyAGuardHasARide_andWithoutItNoLineIsWritten() {
        SummonDefinition wolf = new SummonDefinition("w", "wolf", "n", 160, 23, OptionalDouble.of(1.6),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(), Optional.empty(), Optional.of(RIDE)));
        assertEquals(Optional.of(RIDE), SummonRide.rideOf(wolf));
        SummonDefinition plain = new SummonDefinition("w", "wolf", "n", 100, 20, 8, 30, 72, 48, 20, 100);
        assertEquals(Optional.empty(), SummonRide.rideOf(plain));
        assertEquals(Optional.empty(), SummonRide.verdict(SummonRide.rideOf(plain), ALL_GOOD),
                "R1: no ride block, no verdict and no line");
        assertThrows(IllegalArgumentException.class,
                () -> new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(), Optional.empty(), null));
    }

    // ---- R2: the mount verdict, in its order ----

    static final SummonRide.Ask ALL_GOOD = new SummonRide.Ask(true, true, false, false, false, true, false);

    @Test
    void theMountIsRefusedByTheFirstFailingCheck_inTheBriefsOrder() {
        Optional<SummonDefinition.Ride> r = Optional.of(RIDE);
        assertEquals(Optional.of(SummonRide.Mount.MOUNTED), SummonRide.verdict(r, ALL_GOOD));
        // each check failing ALONE names itself
        assertEquals(SummonRide.Mount.OWNER, SummonRide.verdict(r, new SummonRide.Ask(false, true, false, false, false, true, false)).orElseThrow());
        assertEquals(SummonRide.Mount.HAND_FULL, SummonRide.verdict(r, new SummonRide.Ask(true, false, false, false, false, true, false)).orElseThrow());
        assertEquals(SummonRide.Mount.SNEAKING, SummonRide.verdict(r, new SummonRide.Ask(true, true, true, false, false, true, false)).orElseThrow());
        assertEquals(SummonRide.Mount.RIDING, SummonRide.verdict(r, new SummonRide.Ask(true, true, false, true, false, true, false)).orElseThrow());
        assertEquals(SummonRide.Mount.OCCUPIED, SummonRide.verdict(r, new SummonRide.Ask(true, true, false, false, true, true, false)).orElseThrow());
        assertEquals(SummonRide.Mount.DEAD, SummonRide.verdict(r, new SummonRide.Ask(true, true, false, false, false, false, false)).orElseThrow());
        assertEquals(SummonRide.Mount.LEAPING, SummonRide.verdict(r, new SummonRide.Ask(true, true, false, false, false, true, true)).orElseThrow());
        // and the ORDER: every check failing at once, the first named wins; then each removed in turn names the next
        boolean[] bad = {false, false, true, true, true, false, true};   // every check failing
        SummonRide.Mount[] order = {SummonRide.Mount.OWNER, SummonRide.Mount.HAND_FULL,
                SummonRide.Mount.SNEAKING, SummonRide.Mount.RIDING, SummonRide.Mount.OCCUPIED, SummonRide.Mount.DEAD,
                SummonRide.Mount.LEAPING};
        boolean[] good = {true, true, false, false, false, true, false};
        boolean[] ask = bad.clone();
        for (int i = 0; i < order.length; i++) {
            assertEquals(order[i], SummonRide.verdict(r, ask(ask)).orElseThrow(), "with checks 0.." + (i - 1) + " passing");
            ask[i] = good[i];
        }
        assertEquals(SummonRide.Mount.MOUNTED, SummonRide.verdict(r, ask(ask)).orElseThrow(), "all passing");
    }

    /** H1 (the seat's ruling 7, 2026-12-08): "hand" left the refusal reasons; paper asks the hand before the verdict. */
    @Test
    void h1_handIsNoLongerARefusal() {
        for (SummonRide.Mount m : SummonRide.Mount.values()) {
            assertFalse(m.result().equals("refused:hand"), "no refused:hand: " + m);
        }
        assertTrue(java.util.Arrays.stream(SummonRide.Mount.values()).anyMatch(m -> m.result().equals("refused:hand-full")),
                "control: hand-full stays, and the scan can find a refusal");
    }

    private static SummonRide.Ask ask(boolean[] a) {
        return new SummonRide.Ask(a[0], a[1], a[2], a[3], a[4], a[5], a[6]);
    }

    // ---- R5, R11, R12: the ride's state, and that it never outlives a ride ----

    private static SummonStore.Summon summon(UUID owner, UUID body) {
        SummonDefinition def = new SummonDefinition("bone_whistle_wolf", "wolf", "n", 160, 23, OptionalDouble.of(1.6),
                new SummonDefinition.Guard(8, 30, 72, 48, 40, 100, Optional.empty(), Optional.empty(), Optional.of(RIDE)));
        return SummonStore.Summon.cast(owner, "bone_whistle", body, def, 100, "kinetic");
    }

    @Test
    void aRideHoldsHisLatestKeys_andOnlyARiderStoresAny() {
        SummonStore store = new SummonStore();
        UUID him = new UUID(9, 1), body = new UUID(9, 2), stranger = new UUID(9, 3);
        store.place(summon(him, body));
        SummonRide.Input seed = keys(true, false, false, false);
        OptionalLong serial = store.mounted(body, him, seed);
        assertTrue(serial.isPresent());
        assertEquals(Optional.of(him), store.riderOf(body));
        assertEquals(seed, store.riding(him).orElseThrow().input(), "R3: the seed is his keys at the mount");
        SummonRide.Input jump = new SummonRide.Input(true, false, false, false, true);
        assertEquals(Optional.of(seed), store.input(him, jump), "the snapshot it replaced");
        assertEquals(jump, store.riding(him).orElseThrow().input());
        assertEquals(Optional.empty(), store.input(stranger, jump), "R5: not a rider, nothing stored");
        assertEquals(1, store.ridesRunning());
        assertFalse(store.mounted(body, stranger, seed).isPresent(), "the body already carries a rider");
        assertFalse(store.mounted(new UUID(9, 4), stranger, seed).isPresent(), "an unowned body is never ridden");
        assertEquals(Optional.of(body), store.dismounted(him), "R11");
        assertEquals(Optional.empty(), store.riderOf(body));
        assertEquals(0, store.ridesRunning(), "R5: cleared at the dismount");
        assertTrue(store.mounted(body, him, seed).getAsLong() > serial.getAsLong(), "a new mount is a new serial");
    }

    @Test
    void theRideGoesWithTheBody_onEveryRemovalPath_soTheMapIsBounded() {
        SummonStore store = new SummonStore();
        UUID him = new UUID(10, 1);
        UUID a = new UUID(10, 2), b = new UUID(10, 3), c = new UUID(10, 4);
        store.place(summon(him, a));
        store.mounted(a, him, SummonRide.Input.NONE);
        store.place(summon(him, b));   // replace
        assertEquals(0, store.ridesRunning(), "replace");
        assertEquals(Optional.empty(), store.riderOf(a), "replace");
        store.mounted(b, him, SummonRide.Input.NONE);
        store.remove(b);
        assertEquals(0, store.ridesRunning(), "remove");
        store.place(summon(him, c));
        store.mounted(c, him, SummonRide.Input.NONE);
        store.removeAllOf(him);
        assertEquals(0, store.ridesRunning(), "removeAllOf");
        store.place(summon(him, a));
        store.mounted(a, him, SummonRide.Input.NONE);
        assertEquals(1, store.ridesRunning(), "control");
        store.removeAll();
        assertEquals(0, store.ridesRunning(), "removeAll");
        assertEquals(Optional.empty(), store.riding(him), "removeAll");
    }

    @Test
    void ourEjectsReasonIsTakenOnce_andAVanillaDismountIsSneakOrOther() {
        SummonStore store = new SummonStore();
        UUID him = new UUID(11, 1);
        store.ejecting(him, SummonRide.Dismount.DEATH);
        assertEquals(1, store.ejectsPending());
        assertEquals(Optional.of(SummonRide.Dismount.DEATH), store.takeEjecting(him));
        assertEquals(Optional.empty(), store.takeEjecting(him), "read once");
        assertEquals(0, store.ejectsPending());
        assertEquals(SummonRide.Dismount.SNEAK, SummonRide.vanilla(true));
        assertEquals(SummonRide.Dismount.OTHER, SummonRide.vanilla(false));
        assertEquals(SummonRide.Dismount.DEATH, SummonRide.of(SummonRemoval.DEATH));
        assertEquals(SummonRide.Dismount.REPLACE, SummonRide.of(SummonRemoval.REPLACE));
        assertEquals(SummonRide.Dismount.QUIT, SummonRide.of(SummonRemoval.QUIT));
        for (SummonRemoval other : SummonRemoval.values()) {
            if (other == SummonRemoval.DEATH || other == SummonRemoval.REPLACE || other == SummonRemoval.QUIT) continue;
            assertEquals(SummonRide.Dismount.REMOVED, SummonRide.of(other), other.token());
        }
    }

    // ---- R15: the trace lines ----

    @Test
    void theRideTraceLinesReadByNamedFields() {
        UUID him = new UUID(12, 1), body = new UUID(12, 2);
        String who = "rider=00000000-0000-000c-0000-000000000001 body=00000000-0000-000c-0000-000000000002";
        assertEquals("RIDE mount " + who + " summon=bone_whistle_wolf result=mounted tick=700",
                SummonTrace.rideMount(him, body, "bone_whistle_wolf", SummonRide.Mount.MOUNTED, 700));
        assertEquals("RIDE mount " + who + " summon=bone_whistle_wolf result=refused:hand-full tick=701",
                SummonTrace.rideMount(him, body, "bone_whistle_wolf", SummonRide.Mount.HAND_FULL, 701));
        assertEquals("RIDE mount " + who + " summon=bone_whistle_wolf result=refused:server tick=702",
                SummonTrace.rideMount(him, body, "bone_whistle_wolf", SummonRide.Mount.SERVER, 702));
        assertEquals("RIDE input " + who + " forward=true backward=false left=true right=false jump=false tick=703",
                SummonTrace.rideInput(him, body, keys(true, false, true, false), 703));
        assertEquals("RIDE dismount " + who + " reason=sneak tick=704",
                SummonTrace.rideDismount(him, body, SummonRide.Dismount.SNEAK, 704));
        SummonStore.Summon s = summon(new UUID(8, 1), new UUID(8, 2));
        String head = "owner=00000000-0000-0008-0000-000000000001 weapon=bone_whistle body=00000000-0000-0008-0000-000000000002";
        TraceLines.assertLineThenNoItem("SUMMON leap-refused " + head + " at=1.00 64.00 3.00 reason=cooldown remaining=17 tick=705",
                SummonTrace.leapRefused(s, new Vec3(1, 64, 3), SummonLeap.Refusal.COOLDOWN, 17, 705));
        TraceLines.assertLineThenNoItem("SUMMON bite-refused " + head + " at=1.00 64.00 3.00 remaining=23 tick=706",
                SummonTrace.biteRefused(s, new Vec3(1, 64, 3), 23, 706));
    }
}
