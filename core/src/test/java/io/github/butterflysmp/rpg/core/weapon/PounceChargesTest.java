package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE HELD-SHIFT CHARGE (the Skreel Spear, K2, 2026-12-18): {@link PounceCharges} over a fake {@link PounceCharges.Port}
 * that records every call in order. The charge is 20 ticks, its charge cue every 5.
 */
class PounceChargesTest {

    static final UUID HIM = UUID.fromString("00000000-0000-0000-0000-00000000beef");
    static final CastSpec.Pounce SPEC = new CastSpec.Pounce(20, 12, 1.2, 3.0, 0.7, 0.4, "charge", 5, "start", "full",
            "launch", "land");
    static final TriggerBinding TRIGGER = new TriggerBinding(WeaponDefinition.SNEAK_CHARGE,
            new AbilityDefinition("skreel_spear/sneak_charge", "Pounce", "kinetic", 120, new ResourceCost("strength", 10),
                    SPEC, List.of(new EffectSpec.Damage(40, "kinetic"))));

    /** A port whose footing and refusal a test sets, and which records what it was asked to do. */
    static final class Port implements PounceCharges.Port {
        PounceCharges.Footing footing = standing();
        PounceCharges.Refusal refusal = PounceCharges.Refusal.NONE;
        boolean launchAccepts = true;
        final List<String> calls = new ArrayList<>();

        @Override public PounceCharges.Footing footing(UUID who, String weaponId) { return footing; }
        @Override public PounceCharges.Refusal refusal(UUID who, TriggerBinding t) { return refusal; }
        @Override public void cue(UUID who, PounceCharges.Cue cue, CastSpec.Pounce spec) { calls.add("cue " + cue); }
        @Override public void refused(UUID who, TriggerBinding t, PounceCharges.Refusal why) { calls.add("notice " + why); }
        @Override public boolean launch(UUID who, String weaponId, TriggerBinding t) {
            calls.add("launch " + weaponId);
            return launchAccepts;
        }
        @Override public String name(UUID who) { return "Ben"; }
    }

    static PounceCharges.Footing standing() {
        return new PounceCharges.Footing(true, false, false, false, false, false, false, true, true);
    }

    final Port port = new Port();
    final List<String> trace = new ArrayList<>();
    final PounceCharges charges = new PounceCharges(port, trace::add);

    /** Ticks a hold n times, as the Paper side does while tick returns true. Returns how many ran. */
    int tick(long id, int n) {
        for (int i = 1; i <= n; i++) {
            if (!charges.tick(HIM, id)) return i;
        }
        return n;
    }

    /**
     * THE COST IS TAKEN AT THE LAUNCH, NEVER AT THE PRESS: a press, 30 ticks of holding and a release make exactly one launch,
     * and it is the LAST call; no launch is asked before the release. Forces red: a launch (the spend) at the press.
     */
    @Test
    void aFullHoldLaunchesOnceAtTheReleaseAndOnlyThere() {
        long id = charges.press(HIM, "skreel_spear", TRIGGER);
        assertTrue(id > 0);
        assertEquals(30, tick(id, 30));
        assertFalse(port.calls.stream().anyMatch(c -> c.startsWith("launch")), "nothing launched before the release: " + port.calls);
        charges.release(HIM);
        assertEquals("launch skreel_spear", port.calls.get(port.calls.size() - 1));
        assertEquals(1, port.calls.stream().filter(c -> c.startsWith("launch")).count());
        assertTrue(charges.hold(HIM).isEmpty());
    }

    /** The cues: start and a charge cue at the press, a charge cue every 5 ticks, full at tick 20, and nothing after it. */
    @Test
    void theCuesFallOnTheirTicks() {
        long id = charges.press(HIM, "skreel_spear", TRIGGER);
        tick(id, 30);
        assertEquals(List.of("cue START", "cue CHARGE", "cue CHARGE", "cue CHARGE", "cue CHARGE", "cue FULL"), port.calls);
        assertTrue(charges.hold(HIM).get().full());
        assertEquals(30, charges.hold(HIM).get().held(), "held past full: still full, nothing more");
    }

    /**
     * AN EARLY RELEASE CANCELS SILENTLY: released at 19 ticks of 20, no launch, no notice, no cost. Forces red: a release
     * that launches whatever the charge.
     */
    @Test
    void anEarlyReleaseLaunchesNothingAndSaysNothing() {
        long id = charges.press(HIM, "skreel_spear", TRIGGER);
        tick(id, 19);
        charges.release(HIM);
        assertFalse(port.calls.stream().anyMatch(c -> c.startsWith("launch") || c.startsWith("notice")), port.calls.toString());
        assertEquals("POUNCE cancel player=Ben reason=early_release held=19", trace.get(trace.size() - 1));
        // And the boundary: at exactly 20 it is full and launches.
        long again = charges.press(HIM, "skreel_spear", TRIGGER);
        tick(again, 20);
        charges.release(HIM);
        assertEquals("launch skreel_spear", port.calls.get(port.calls.size() - 1));
    }

    /** Every blocker forbids the press: nothing held, nothing said, nothing cued. */
    @Test
    void eachBlockerForbidsThePress() {
        List<PounceCharges.Footing> blocked = List.of(
                new PounceCharges.Footing(false, false, false, false, false, false, false, true, true),
                new PounceCharges.Footing(true, true, false, false, false, false, false, true, true),
                new PounceCharges.Footing(true, false, true, false, false, false, false, true, true),
                new PounceCharges.Footing(true, false, false, true, false, false, false, true, true),
                new PounceCharges.Footing(true, false, false, false, true, false, false, true, true),
                new PounceCharges.Footing(true, false, false, false, false, true, false, true, true),
                new PounceCharges.Footing(true, false, false, false, false, false, true, true, true),
                new PounceCharges.Footing(true, false, false, false, false, false, false, false, true));
        List<PounceCharges.Reason> reasons = List.of(PounceCharges.Reason.NOT_HELD, PounceCharges.Reason.RIDING,
                PounceCharges.Reason.FLYING, PounceCharges.Reason.GLIDING, PounceCharges.Reason.SWIMMING,
                PounceCharges.Reason.DOWNED, PounceCharges.Reason.REVIVE_REACH, PounceCharges.Reason.NOT_ON_GROUND);
        for (int i = 0; i < blocked.size(); i++) {
            assertEquals(reasons.get(i), blocked.get(i).blocker().orElseThrow());
            port.footing = blocked.get(i);
            assertEquals(-1, charges.press(HIM, "skreel_spear", TRIGGER), reasons.get(i).toString());
            assertTrue(charges.hold(HIM).isEmpty());
        }
        assertTrue(port.calls.isEmpty(), port.calls.toString());
        // At the press he is not yet sneaking (the toggle comes first): that alone does not forbid it.
        port.footing = new PounceCharges.Footing(true, false, false, false, false, false, false, true, false);
        assertTrue(charges.press(HIM, "skreel_spear", TRIGGER) > 0);
    }

    /**
     * A RUNNING CHARGE IS CANCELLED SILENTLY by each blocker, at full too: the revive reach (sneaking by a downed ally) above
     * all, so a revive never launches him. No launch after the release.
     */
    @Test
    void aBlockerCancelsARunningChargeEvenAtFull() {
        for (PounceCharges.Reason why : List.of(PounceCharges.Reason.REVIVE_REACH, PounceCharges.Reason.NOT_HELD,
                PounceCharges.Reason.NOT_ON_GROUND, PounceCharges.Reason.RIDING)) {
            port.footing = standing();
            long id = charges.press(HIM, "skreel_spear", TRIGGER);
            tick(id, 25);
            assertTrue(charges.hold(HIM).get().full());
            port.footing = switch (why) {
                case REVIVE_REACH -> new PounceCharges.Footing(true, false, false, false, false, false, true, true, true);
                case NOT_HELD -> new PounceCharges.Footing(false, false, false, false, false, false, false, true, true);
                case NOT_ON_GROUND -> new PounceCharges.Footing(true, false, false, false, false, false, false, false, true);
                default -> new PounceCharges.Footing(true, true, false, false, false, false, false, true, true);
            };
            assertFalse(charges.tick(HIM, id));
            assertTrue(charges.hold(HIM).isEmpty());
            assertEquals("POUNCE cancel player=Ben reason=" + why.token() + " held=25", trace.get(trace.size() - 1));
            charges.release(HIM);
        }
        assertFalse(port.calls.stream().anyMatch(c -> c.startsWith("launch") || c.startsWith("notice")), port.calls.toString());
    }

    /**
     * K5 (the seat's amendment 1, 2026-12-18): THE RELEASE OF A FULL HOLD ASKS THE FOOTING AGAIN. The blocker arrives in
     * the same server tick as the Shift release, after the last tick: the spear left the hand, he mounted, he left the
     * ground, an ally went down in reach. Each cancels silently with its own reason; nothing launches (nothing spent, no
     * cooldown). Forces red: a release that launches a full hold without asking.
     */
    @Test
    void aBlockerArrivingWithTheReleaseCancelsAFullHold() {
        List<PounceCharges.Footing> atRelease = List.of(
                new PounceCharges.Footing(false, false, false, false, false, false, false, true, false),
                new PounceCharges.Footing(true, true, false, false, false, false, false, true, false),
                new PounceCharges.Footing(true, false, false, false, false, false, false, false, false),
                new PounceCharges.Footing(true, false, false, false, false, false, true, true, false));
        List<String> reasons = List.of("not_held", "riding", "not_on_ground", "revive_reach");
        for (int i = 0; i < atRelease.size(); i++) {
            port.footing = standing();
            long id = charges.press(HIM, "skreel_spear", TRIGGER);
            tick(id, 25);
            assertTrue(charges.hold(HIM).get().full());
            port.footing = atRelease.get(i);   // arrives with the release, after the last tick asked
            charges.release(HIM);
            assertTrue(charges.hold(HIM).isEmpty());
            assertEquals("POUNCE cancel player=Ben reason=" + reasons.get(i) + " held=25", trace.get(trace.size() - 1));
        }
        assertFalse(port.calls.stream().anyMatch(c -> c.startsWith("launch") || c.startsWith("notice")), port.calls.toString());
    }

    /** K5's control: Shift has just come up, so not sneaking at the release is no blocker; a clean release launches. */
    @Test
    void aCleanReleaseStillLaunches_notSneakingIsNoBlockerThere() {
        long id = charges.press(HIM, "skreel_spear", TRIGGER);
        tick(id, 20);
        port.footing = new PounceCharges.Footing(true, false, false, false, false, false, false, true, false);
        charges.release(HIM);
        assertEquals("launch skreel_spear", port.calls.get(port.calls.size() - 1));
    }

    /**
     * ON COOLDOWN, OR SHORT OF STRENGTH: the hold is kept with no cue; a short one says nothing; one held to charge_ticks
     * shows the existing notice once, then ends. Nothing launches.
     */
    @Test
    void aRefusedHoldSaysWhyOnlyAtChargeTicks() {
        for (PounceCharges.Refusal r : List.of(PounceCharges.Refusal.COOLDOWN, PounceCharges.Refusal.STRENGTH)) {
            port.calls.clear();
            port.refusal = r;
            long shortHold = charges.press(HIM, "skreel_spear", TRIGGER);
            tick(shortHold, 19);
            charges.release(HIM);
            assertTrue(port.calls.isEmpty(), "a short sneak: nothing at all: " + port.calls);
            long id = charges.press(HIM, "skreel_spear", TRIGGER);
            assertEquals(20, tick(id, 40), "it ends at charge_ticks");
            assertEquals(List.of("notice " + r), port.calls);
            charges.release(HIM);
            assertEquals(List.of("notice " + r), port.calls);
        }
    }

    /** A refusal that arises during a charge (his Strength spent) is shown at charge_ticks and ends it. */
    @Test
    void aRefusalArisingMidChargeEndsItAtFull() {
        long id = charges.press(HIM, "skreel_spear", TRIGGER);
        tick(id, 10);
        port.refusal = PounceCharges.Refusal.STRENGTH;
        assertEquals(10, tick(id, 10));
        assertEquals("notice STRENGTH", port.calls.get(port.calls.size() - 1));
        assertTrue(charges.hold(HIM).isEmpty());
    }

    /** His quit, death, world change or the disable end the hold; a stale tick does nothing. */
    @Test
    void clearEndsTheHoldAndAStaleTickIsNothing() {
        long id = charges.press(HIM, "skreel_spear", TRIGGER);
        charges.clear(HIM, PounceCharges.Reason.QUIT);
        assertFalse(charges.tick(HIM, id));
        assertEquals("POUNCE cancel player=Ben reason=quit held=0", trace.get(trace.size() - 1));
        long second = charges.press(HIM, "skreel_spear", TRIGGER);
        assertFalse(charges.tick(HIM, id), "the first hold's task is stale");
        charges.clearAll(PounceCharges.Reason.DISABLE);
        assertTrue(charges.hold(HIM).isEmpty());
        assertFalse(charges.tick(HIM, second));
    }

    /** A trigger whose cast is not a pounce holds nothing. */
    @Test
    void aTriggerThatIsNotAPounceHoldsNothing() {
        TriggerBinding melee = new TriggerBinding("left_click", new AbilityDefinition("x", "x", "kinetic", 0,
                ResourceCost.FREE, new CastSpec.Melee(3, 120), List.of(new EffectSpec.WeaponDamage("kinetic"))));
        assertEquals(-1, charges.press(HIM, "skreel_spear", melee));
    }
}
