package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The anti-spam window and the charge stash, on a fake clock.
 *
 * This is the one piece of Stage 1 that is NOT in the reviewed plan: the plan's guard read
 * vanilla's noDamageTicks, and the 2026-08-28 boot disproved that -- FIRE_TICK and LAVA drive the
 * same counter, so a burning mob would have gone un-hittable for half of every second. These tests
 * pin the replacement, and the environmental case has a test of its own precisely because it is the
 * failure the original design would have shipped.
 *
 * No Bukkit here: MeleeHits takes a tick supplier, so the whole window is exercised on a fake clock
 * rather than being deferred to a boot the way the listener wiring must be.
 */
class MeleeHitsTest {

    private final long[] tick = {100L};
    private final MeleeHits hits = new MeleeHits(() -> tick[0]);

    private static final UUID ATTACKER = UUID.randomUUID();
    private static final UUID VICTIM = UUID.randomUUID();
    private static final UUID OTHER_VICTIM = UUID.randomUUID();
    /** A second player on the same victim (the seat's W1 to W5, 2026-12-11). */
    private static final UUID SECOND = UUID.randomUUID();

    // --- The window ---

    @Test
    void aVictimTakesOneCustomHitPerWindowHoweverFastTheClicksArrive() {
        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "the first hit lands");
        assertFalse(hits.claimWindow(ATTACKER, VICTIM), "a same-tick re-hit does not");

        tick[0] += MeleeHits.WINDOW_TICKS - 1;
        assertFalse(hits.claimWindow(ATTACKER, VICTIM), "nor does one a tick short of the window");

        tick[0] += 1;
        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "the window reopens exactly on time");
        // Mutation: make claimWindow always return true -> the escalation hole reopens and a rising
        // charge lands ~5 full hits inside one set of i-frames -> reddens on the second assertion.
    }

    /**
     * THE LAVA-BAT TEST. The window closes ONLY when we ourselves land a hit.
     *
     * A victim we have never hit is claimable no matter how much time has passed and no matter what
     * else has been damaging it. Environmental damage -- fire ticks on a burning zombie, lava, fall
     * -- drives vanilla's noDamageTicks, which is why the guard cannot read it: a mob set alight by
     * our own Scorch DoT would otherwise be un-hittable for half of every second.
     *
     * MeleeHits never sees noDamageTicks at all, and that absence is the fix. This test states it as
     * a property rather than a comment: nothing but our own claim can close the window.
     */
    @Test
    void onlyOurOwnHitsCloseTheWindowSoEnvironmentalDamageCannotSuppressASwing() {
        // Time passes -- during which, in the world, this mob is burning and taking a fire tick a
        // second, each one setting its noDamageTicks to 20. None of that reaches here, because there
        // is no API by which it could: MeleeHits is told about OUR hits and nothing else.
        tick[0] += 500;
        assertEquals(0, hits.trackedVictims(),
                "nothing but our own hit may ever put a victim in the map");

        // So the very first swing at a long-burning mob lands, where a noDamageTicks-based guard
        // would have refused it for half of every second.
        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "a mob we have not hit is hittable, however it is burning");

        // And our own hit is what closes it -- the anti-spam half still holds.
        assertFalse(hits.claimWindow(ATTACKER, VICTIM), "our hit, and only our hit, closes the window");
        tick[0] += MeleeHits.WINDOW_TICKS;
        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "which reopens on our clock, not the world's");
        // Mutation: seed the map from anything the world writes, or make claimWindow consult a
        // victim's incoming damage -> the trackedVictims assertion fails -> reddens.
    }

    @Test
    void theWindowIsPerVictimAndNotGlobal() {
        assertTrue(hits.claimWindow(ATTACKER, VICTIM));
        assertTrue(hits.claimWindow(ATTACKER, OTHER_VICTIM),
                "hitting one mob must not lock out every other mob in the world");
        assertFalse(hits.claimWindow(ATTACKER, VICTIM), "and each keeps its own window");
        // Mutation: key the tracker on a constant instead of the victim id -> the second assertion
        // fails and one swing locks the whole server out for 10 ticks -> reddens.
    }

    // --- The knockback signal: "a hit landed HERE, NOW" ---
    //
    // Vanilla's melee knockback is no longer cancelled outright; it is released on exactly the hit
    // that claimed the window, so the push keeps the same once-per-window cadence as the damage.
    // These pin the signal the gate reads. The distinction every one of them turns on is
    // LANDED-THIS-TICK vs WINDOW-IS-OPEN: a mob hit three ticks ago still has an open window, and
    // reading that would leak a push to the very spam-click the gate exists to refuse.

    @Test
    void aClaimedHitSignalsOnItsOwnTickAndNotOnTheNext() {
        assertTrue(hits.claimWindow(ATTACKER, VICTIM));
        assertTrue(hits.landedThisTick(ATTACKER, VICTIM), "the hit that just claimed the window earned its push");

        tick[0] += 1;
        assertFalse(hits.landedThisTick(ATTACKER, VICTIM), "and one tick later it has not");
        // Mutation: read ticksRemaining > 0 -- "the window is open" instead of "a hit landed this
        // tick" -> the second assertion fails, and every knockback event for the next nine ticks
        // would be let through -> reddens.
    }

    /**
     * THE SPAM-CLICK. The case the gate exists for, and the case a window-open reading gets wrong.
     *
     * Three ticks after a real hit the window is still shut, so the click deals nothing -- and it
     * must knock nothing either, or a spammer shoves a mob around on clicks worth zero damage.
     */
    @Test
    void aWindowedOutRehitEarnsNeitherDamageNorAPush() {
        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "the real hit");

        tick[0] += 3;
        assertFalse(hits.claimWindow(ATTACKER, VICTIM), "the spam-click is refused its damage");
        assertFalse(hits.landedThisTick(ATTACKER, VICTIM), "and refused its knockback on the same cadence");
        // Mutation: read ticksRemaining > 0 -> the last assertion fails. This is the one that proves
        // the signal is tick-exact rather than window-shaped -> reddens.
    }

    @Test
    void aVictimWeHaveNeverHitNeverSignals() {
        assertFalse(hits.landedThisTick(ATTACKER, VICTIM), "no hit, no push");

        tick[0] += 500;
        assertFalse(hits.landedThisTick(ATTACKER, VICTIM), "and time passing cannot manufacture one");
        // Mutation: test for ticksRemaining != 0, or drop the WINDOW_TICKS comparison -> an unhit
        // mob reads as freshly hit and vanilla knockback leaks on any ENTITY_ATTACK -> reddens.
    }

    @Test
    void theSignalIsPerVictimAndNotGlobal() {
        assertTrue(hits.claimWindow(ATTACKER, VICTIM));

        assertTrue(hits.landedThisTick(ATTACKER, VICTIM));
        assertFalse(hits.landedThisTick(ATTACKER, OTHER_VICTIM),
                "hitting one mob must not release a push on every other mob being hit this tick");
        // Mutation: key on a constant instead of the victim id -> the second assertion fails ->
        // reddens.
    }

    /**
     * Asking must not consume. One attack can raise more than one knockback event -- Paper's
     * EntityPushedByEntityAttackEvent says so outright ("multiple acceleration calculations") -- and
     * a one-shot signal would cancel the second one, silently eating the sprint bonus that is the
     * whole reason vanilla owns this push.
     */
    @Test
    void askingDoesNotConsumeTheSignalSoOneHitCanReleaseSeveralKnockbacks() {
        assertTrue(hits.claimWindow(ATTACKER, VICTIM));

        assertTrue(hits.landedThisTick(ATTACKER, VICTIM), "the base push");
        assertTrue(hits.landedThisTick(ATTACKER, VICTIM), "the sprint bonus, same tick, same hit");
        assertTrue(hits.landedThisTick(ATTACKER, VICTIM), "and any further acceleration vanilla computes");
        // Mutation: clear the stamp on read -> the second assertion fails, and a sprint hit would
        // land its base push with no bonus -> reddens.
    }

    @Test
    void theWindowReopeningIsNotTheSameAsAHitLanding() {
        assertTrue(hits.claimWindow(ATTACKER, VICTIM));

        tick[0] += MeleeHits.WINDOW_TICKS;
        assertFalse(hits.landedThisTick(ATTACKER, VICTIM),
                "the window is claimable again, but nothing has been hit on this tick");
        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "claiming it is what makes the hit real");
        assertTrue(hits.landedThisTick(ATTACKER, VICTIM), "and only then is a push earned");
        // Mutation: signal on readiness rather than on the claim -> the first assertion fails, and a
        // swing that never landed would still push -> reddens.
    }

    @Test
    void forgettingAVictimDropsItsSignalAlongWithItsWindow() {
        assertTrue(hits.claimWindow(ATTACKER, VICTIM));
        assertTrue(hits.landedThisTick(ATTACKER, VICTIM));

        hits.forget(VICTIM);
        assertFalse(hits.landedThisTick(ATTACKER, VICTIM), "a forgotten victim carries no stale push");
        assertEquals(0, hits.trackedVictims(), "and the signal leaves nothing of its own behind");
        // The signal is DERIVED from the window rather than stored beside it, so this is what says
        // the derivation inherits the cleanup -- there is no second map for forget to miss.
    }

    /**
     * W3's PIN (the seat's brief, 2026-12-11): TODAY'S VERDICT on a knockback event that names no player. Written and
     * run green BEFORE the window became per attacker, against the victim-only reading onCombatKnockback makes today:
     * the push stands on the tick a claim landed on that victim, by anyone, and on no other tick. The per-attacker
     * change must keep exactly this for an event naming no player.
     */
    @Test
    void aPushNamingNoPlayerStandsExactlyOnTheTickAClaimLandedOnThatVictim() {
        assertFalse(hits.pushStands(Optional.empty(), VICTIM), "never hit: cancelled");
        assertTrue(hits.claimWindow(ATTACKER, VICTIM));
        assertTrue(hits.pushStands(Optional.empty(), VICTIM), "claimed this tick: stands");
        assertFalse(hits.pushStands(Optional.empty(), OTHER_VICTIM), "another victim's claim does not stand for this one");
        tick[0] += 1;
        assertFalse(hits.pushStands(Optional.empty(), VICTIM), "one tick later: cancelled");
        tick[0] += MeleeHits.WINDOW_TICKS - 1;
        assertTrue(hits.claimWindow(ATTACKER, VICTIM));
        assertTrue(hits.pushStands(Optional.empty(), VICTIM), "the next claim: stands again");
        // After the change: ANY attacker's claim stands for an event that names no player (W3).
        tick[0] += 3;
        assertTrue(hits.claimWindow(SECOND, VICTIM));
        assertTrue(hits.pushStands(Optional.empty(), VICTIM), "a second attacker's claim: stands, as today");
    }

    // --- The pending swing ---

    @Test
    void aSwingIsConsumedByTheAttemptSoAStaleOneCannotBeMisreadLater() {
        hits.record(ATTACKER, VICTIM, 0.75);

        assertTrue(hits.consume(ATTACKER, VICTIM).isPresent(), "the swing that landed");
        assertTrue(hits.consume(ATTACKER, VICTIM).isEmpty(), "and it is gone, not reusable");
        assertEquals(0, hits.pendingSwings());
        // Mutation: peek instead of remove -> the second assertion fails, and one stashed charge
        // would be reused by every later hit that found no swing of its own -> reddens.
    }

    @Test
    void aSwingAtADifferentVictimFailsClosedRatherThanGuessingACharge() {
        hits.record(ATTACKER, VICTIM, 1.0);

        assertTrue(hits.consume(ATTACKER, OTHER_VICTIM).isEmpty(),
                "a mismatched victim yields nothing -- the caller deals no damage rather than guess");
        assertTrue(hits.consume(ATTACKER, VICTIM).isEmpty(),
                "and the mismatch still consumed it, so it cannot go stale");
        // Mutation: drop the victim check -> the first assertion fails, and a swing aimed at one mob
        // would supply the charge for a hit on another -> reddens.
    }

    @Test
    void consumingWithNoSwingRecordedYieldsNothing() {
        assertTrue(hits.consume(ATTACKER, VICTIM).isEmpty());
    }

    @Test
    void theChargeSurvivesTheHandoffIntact() {
        hits.record(ATTACKER, VICTIM, 0.7600);
        assertEquals(0.7600, hits.consume(ATTACKER, VICTIM).orElseThrow().charge(), 1e-9,
                "the pre-attack read is what reaches the damage arm, unmodified");
    }

    @Test
    void aSecondSwingReplacesOneThatNeverLanded() {
        hits.record(ATTACKER, VICTIM, 0.2);
        hits.record(ATTACKER, VICTIM, 0.9);

        assertEquals(1, hits.pendingSwings(), "one attacker holds at most one pending swing");
        assertEquals(0.9, hits.consume(ATTACKER, VICTIM).orElseThrow().charge(), 1e-9,
                "the newer swing wins; the older one never landed");
    }

    // --- Bounds ---

    @Test
    void forgettingAVictimDropsItsWindowSoTheMapCannotGrowForever() {
        hits.claimWindow(ATTACKER, VICTIM);
        hits.claimWindow(ATTACKER, OTHER_VICTIM);
        assertEquals(2, hits.trackedVictims());

        hits.forget(VICTIM);
        assertEquals(1, hits.trackedVictims(), "death, despawn and chunk-unload all route here");
        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "and a forgotten victim starts clean");

        hits.forget(OTHER_VICTIM);
        hits.forget(VICTIM);
        assertEquals(0, hits.trackedVictims(), "nothing is left behind");
        // Mutation: make forget a no-op -> the map grows with every mob the server ever spawns ->
        // reddens. This is the leak check the plan asked for.
    }

    @Test
    void forgettingAnAttackerDropsAnUnlandedSwing() {
        hits.record(ATTACKER, VICTIM, 0.5);
        assertEquals(1, hits.pendingSwings());

        hits.forgetAttacker(ATTACKER);
        assertEquals(0, hits.pendingSwings(), "a player who logs out mid-swing leaves nothing behind");
    }

    @Test
    void forgettingSomethingUnknownIsSafe() {
        hits.forget(UUID.randomUUID());
        hits.forgetAttacker(UUID.randomUUID());
        assertEquals(0, hits.trackedVictims());
        assertEquals(0, hits.pendingSwings());
    }

    // --- The primary-damage stash, which the sweep rider reads ---

    @Test
    void thePrimaryDamageIsReadableOnTheTickItWasDealt() {
        hits.recordPrimaryHit(ATTACKER, 14.2, "fire");

        assertEquals(14.2, hits.primaryHitThisTick(ATTACKER).orElseThrow().damage(), 1e-9);
        // Mutation: stamp with tick+1 -> the sweep events, which fire on this very tick, read empty
        // and no weapon in the game ever sweeps -> reddens.
    }

    /**
     * THE ONE THAT MATTERS: reading does not consume.
     *
     * One sweeping swing raises one damage event per swept mob, and every one of them asks this same
     * question. A consume-on-read would serve the first bystander and silently leave the rest
     * untouched -- a sweep that hits exactly one mob, which is indistinguishable from a sweep that
     * works if you only ever test with two mobs standing together.
     *
     * The direct analog of theKnockbackSignalIsNotConsumedByReadingIt above, and the same lesson the
     * 2026-08-28 boot taught about a sprint hit's two knockback events.
     */
    @Test
    void thePrimaryDamageIsNotConsumedByReadingItSoEverySweptMobSeesIt() {
        hits.recordPrimaryHit(ATTACKER, 14.2, "fire");

        assertEquals(14.2, hits.primaryHitThisTick(ATTACKER).orElseThrow().damage(), 1e-9, "the first swept mob");
        assertEquals(14.2, hits.primaryHitThisTick(ATTACKER).orElseThrow().damage(), 1e-9, "the second");
        assertEquals(14.2, hits.primaryHitThisTick(ATTACKER).orElseThrow().damage(), 1e-9, "and the third");
        // Mutation: remove() on read instead of get() -> only the first swept mob takes damage and
        // the rest are silently skipped -> reddens on the second assertion.
    }

    @Test
    void aStashFromAnEarlierTickBelongsToADifferentSwingAndIsRefused() {
        hits.recordPrimaryHit(ATTACKER, 14.2, "fire");

        tick[0] += 1;
        assertTrue(hits.primaryHitThisTick(ATTACKER).isEmpty(),
                "one tick later is already a different swing");
        tick[0] += 100;
        assertTrue(hits.primaryHitThisTick(ATTACKER).isEmpty(), "and it never comes back");
        // Mutation: drop the tick comparison -> a sweep event from a LATER swing reads the previous
        // swing's number, so a sword that swung hard once sweeps for that figure forever -> reddens.
    }

    @Test
    void anAttackerWhoDealtNothingHasNothingStashed() {
        assertTrue(hits.primaryHitThisTick(ATTACKER).isEmpty(),
                "nothing recorded means nothing to sweep with");
        // Mutation: return OptionalDouble.of(0.0) rather than empty -> the rider stops failing closed
        // and starts tokening bystanders for a swing that never landed -> reddens.
    }

    @Test
    void aFreshSwingOverwritesTheLastOnesNumber() {
        hits.recordPrimaryHit(ATTACKER, 14.2, "fire");
        tick[0] += MeleeHits.WINDOW_TICKS;
        hits.recordPrimaryHit(ATTACKER, 3.2, "water");    // a poorly timed follow-up

        assertEquals(3.2, hits.primaryHitThisTick(ATTACKER).orElseThrow().damage(), 1e-9,
                "this swing's number, not the last one's");
        // Mutation: putIfAbsent instead of put -> a weak swing sweeps for the strong swing's figure
        // -> reddens.
    }

    @Test
    void oneAttackersStashIsNotAnothers() {
        UUID other = UUID.randomUUID();
        hits.recordPrimaryHit(ATTACKER, 14.2, "fire");

        assertTrue(hits.primaryHitThisTick(other).isEmpty(),
                "a second player's sweep must not ride the first player's hit");
        // Mutation: key the map on anything but the attacker -> in co-op one player's swing arms the
        // other's sweep -> reddens.
    }

    @Test
    void forgettingAnAttackerDropsTheirStashedPrimaryHitToo() {
        hits.recordPrimaryHit(ATTACKER, 14.2, "fire");
        assertEquals(1, hits.stashedPrimaries());

        hits.forgetAttacker(ATTACKER);

        assertEquals(0, hits.stashedPrimaries(), "nothing left behind on quit");
        assertTrue(hits.primaryHitThisTick(ATTACKER).isEmpty());
        // Mutation: drop primaries.remove from forgetAttacker -> an entry per player who ever swung
        // sits there until restart -> reddens on the leak check.
    }

    // --- Two attackers on one victim (the seat's W1 to W5, 2026-12-11; Ben: "I frames per player per mob") ---
    //
    // The brief's staging, on the fake clock: A at 0 and B at 3 both land; A's re-hit at 5 is refused; A's at 10 lands.
    // "0" here is tick 100, MeleeHitsTest's start, so nothing passes on a zero-valued stamp.

    /** W1: each attacker's claim is refused only by HIS OWN claim on that victim in the last 10 ticks. */
    @Test
    void twoAttackersOnOneVictimEachLandAndEachIsRefusedOnlyByHisOwnClaim() {
        assertEquals(10, MeleeHits.WINDOW_TICKS, "the length stays 10");

        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "A at 0 lands");
        tick[0] += 3;
        assertTrue(hits.claimWindow(SECOND, VICTIM), "B at 3 lands: A's claim does not refuse his");
        tick[0] += 2;
        assertFalse(hits.claimWindow(ATTACKER, VICTIM), "A's re-hit at 5 is refused by his own claim at 0");
        tick[0] += 5;
        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "A at 10 lands");
        assertFalse(hits.claimWindow(SECOND, VICTIM), "B at 10: his own claim at 3 still holds");
        tick[0] += 3;
        assertTrue(hits.claimWindow(SECOND, VICTIM), "B at 13 lands");
        // Mutation (W1): key the claim on the victim alone -> B at 3 is refused -> reddens on the second assertion.
    }

    /**
     * W3: a push from an event that NAMES a player stands only if THAT player landed on THAT victim this tick. Another
     * player's claim this tick does not release it, and neither does his own claim from an earlier tick.
     */
    @Test
    void aPushNamingAPlayerStandsOnlyIfThatPlayerLandedOnThatVictimThisTick() {
        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "A at 0");
        assertTrue(hits.pushStands(Optional.of(ATTACKER), VICTIM), "A's push at 0: his hit landed");
        assertFalse(hits.pushStands(Optional.of(SECOND), VICTIM), "B's push at 0: B landed nothing");

        tick[0] += 3;
        assertTrue(hits.claimWindow(SECOND, VICTIM), "B at 3");
        assertTrue(hits.pushStands(Optional.of(SECOND), VICTIM), "B's push at 3: his hit landed");
        assertFalse(hits.pushStands(Optional.of(ATTACKER), VICTIM),
                "A's push at 3: B landed this tick, A did not, so A's push is cancelled");
        assertFalse(hits.pushStands(Optional.of(SECOND), OTHER_VICTIM), "and B's landing is on this victim only");

        tick[0] += 2;
        assertFalse(hits.claimWindow(ATTACKER, VICTIM), "A's refused re-hit at 5");
        assertFalse(hits.pushStands(Optional.of(ATTACKER), VICTIM), "earns no push");
        // Mutation (W3): read any attacker's landing whoever the event names -> A's push at 3 stands -> reddens.
    }

    /**
     * W4, vanilla's own window test, as the server makes it (READ: {@code LivingEntity.hurtServer} offsets 136-149,
     * {@code (float) damageCooldownTime > (float) invulnerableDuration / 2.0f}; the API reads those two fields as
     * {@code getNoDamageTicks()} and {@code getMaximumNoDamageTicks()}). For whole tick counts a float half and an int
     * half give the same answer, so the grid cannot tell them apart and does not try to.
     */
    @Test
    void vanillasWindowTestIsStrictlyAboveHalfTheMaximum() {
        assertFalse(MeleeHits.insideVanillaWindow(0, 20), "never hit");
        assertFalse(MeleeHits.insideVanillaWindow(10, 20), "exactly half: outside (vanilla's > is strict)");
        assertTrue(MeleeHits.insideVanillaWindow(11, 20), "one above half: inside");
        assertTrue(MeleeHits.insideVanillaWindow(17, 20), "B's hit 3 ticks after A's fresh hit");
        assertTrue(MeleeHits.insideVanillaWindow(20, 20), "the tick of a fresh hit");
        assertFalse(MeleeHits.insideVanillaWindow(5, 11), "an odd maximum: 5 is not above 5.5");
        assertTrue(MeleeHits.insideVanillaWindow(6, 11), "6 is");
    }

    /** W5: a victim's forget drops ALL his pairs, and a victim forgotten is claimable by everyone. */
    @Test
    void aVictimsForgetDropsEveryPairOnIt() {
        assertTrue(hits.claimWindow(ATTACKER, VICTIM));
        tick[0] += 3;
        assertTrue(hits.claimWindow(SECOND, VICTIM));
        assertTrue(hits.claimWindow(ATTACKER, OTHER_VICTIM));
        assertEquals(3, hits.trackedPairs());
        assertEquals(2, hits.trackedVictims());

        hits.forget(VICTIM);
        assertEquals(1, hits.trackedPairs(), "both pairs on the forgotten victim are gone");
        assertEquals(1, hits.trackedVictims());
        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "and he starts clean for A");
        assertTrue(hits.claimWindow(SECOND, VICTIM), "and for B");
    }

    /** W5: an attacker's quit drops HIS pairs on every victim, and nobody else's; a victim left with none leaves too. */
    @Test
    void anAttackersQuitDropsHisPairsOnEveryVictimAndNoOneElses() {
        assertTrue(hits.claimWindow(ATTACKER, VICTIM));
        assertTrue(hits.claimWindow(ATTACKER, OTHER_VICTIM));
        assertTrue(hits.claimWindow(SECOND, VICTIM));
        assertEquals(3, hits.trackedPairs());

        hits.forgetAttacker(ATTACKER);
        assertEquals(1, hits.trackedPairs(), "only B's pair is left");
        assertEquals(1, hits.trackedVictims(), "OTHER_VICTIM held only A's pair, so it left with it");
        assertFalse(hits.claimWindow(SECOND, VICTIM), "B's own claim still refuses him");
        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "A, back, is not refused by a pair he no longer holds");
    }

    /**
     * W5: HOW A LAPSED PAIR LEAVES. A pair lapses when its 10 ticks run out, and it leaves at the next claim on THAT
     * victim, by anyone, which prunes every lapsed pair on it first. Until then it is held, inert: it refuses nothing
     * and signals nothing. Otherwise the victim's forget (death, despawn, unload) takes it.
     */
    @Test
    void aLapsedPairLeavesAtTheNextClaimOnThatVictim() {
        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "A at 0: lapses at 10");
        tick[0] += 3;
        assertTrue(hits.claimWindow(SECOND, VICTIM), "B at 3: lapses at 13");
        tick[0] += 10;
        assertEquals(2, hits.trackedPairs(), "at 13 both have lapsed and are still held");
        assertFalse(hits.pushStands(Optional.empty(), VICTIM), "inert: no push");

        assertTrue(hits.claimWindow(ATTACKER, VICTIM), "A at 13");
        assertEquals(1, hits.trackedPairs(), "both lapsed pairs left at that claim; only A's new one is held");
        // Mutation: drop the prune -> 2 pairs (A's re-claimed, B's lapsed) -> reddens.
    }
}
