package io.github.butterflysmp.rpg.core.souls;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.MaxResolver;
import io.github.butterflysmp.rpg.core.combat.RegenResolver;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S2 and S3 (the seat, 2026-11-28): both stats converge every pass; a max that FALLS below his stored souls lowers them
 * to it, ONCE, and the lowering stays (a rise afterwards returns nothing); a max that RISES moves nothing. And S4's gain
 * decision, and S4's victim rules.
 *
 * <p>Built on real objects, wired as {@code RpgPlugin} wires them: the pool's souls ceiling IS the max-souls stat.
 * Staged values never collide: bank III 30, bank I 10, Soul Vessel 20 (U2), souls 25 / 7.
 */
class SoulsTransitionTest {

    private static final UUID HIM = new UUID(0, 42);

    private static final Map<String, Double> BANK_III = Map.of("soulbank:CHEST", 30.0);
    private static final Map<String, Double> BANK_I = Map.of("soulbank:CHEST", 10.0);
    private static final Map<String, Double> KNIFE = Map.of("weapon:MAIN_HAND", 1.0);

    private static final class Rig {
        final AtomicLong tick = new AtomicLong(1000);
        final CombatantStats stats = new CombatantStats();
        final ResourcePool pool = new ResourcePool(tick::get,
                (MaxResolver) (owner, id) -> Souls.RESOURCE.equals(id) ? stats.maxSoulsValue(owner) : 100,
                (RegenResolver) (owner, id) -> Souls.RESOURCE.equals(id) ? 0.0 : 1.0);

        Rig() {
            stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
        }

        Optional<SoulsTransition.Clamp> pass(Map<String, Double> max, Map<String, Double> harvesting) {
            return SoulsTransition.reconcile(stats, pool, HIM, max, harvesting);
        }

        double souls() {
            return pool.current(HIM, Souls.RESOURCE);
        }
    }

    /** S2: base 0 for a non-undead player, the bank adds, two pieces sum; the stat IS the pool's ceiling. */
    @Test
    void maxSouls_isTheSumOfEveryModifier() {
        Rig r = new Rig();
        r.pass(Map.of(), Map.of());
        assertEquals(0.0, r.pool.max(HIM, Souls.RESOURCE), "no element, no bank: 0");
        r.pass(BANK_III, Map.of());
        assertEquals(30.0, r.pool.max(HIM, Souls.RESOURCE));
        Map<String, Double> two = Map.of("soulbank:CHEST", 30.0, "soulbank:HEAD", 10.0);
        r.pass(two, Map.of());
        assertEquals(40.0, r.pool.max(HIM, Souls.RESOURCE), "two pieces sum");
        Map<String, Double> vesselAndBank = new java.util.HashMap<>(vessel().sources(
                io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MAX_SOULS));
        vesselAndBank.putAll(BANK_I);
        r.pass(vesselAndBank, Map.of());
        assertEquals(30.0, r.pool.max(HIM, Souls.RESOURCE), "Soul Vessel 20 + bank I 10 (U2: it was the undead base)");
    }

    // --- U2 (the seat, 2026-11-29): the two FRAGMENTS replace the undead base; no element gives souls ---

    private static io.github.butterflysmp.rpg.core.build.FragmentDefinition fragment(String id,
            io.github.butterflysmp.rpg.core.accessory.AccessoryStat stat, double amount) {
        return new io.github.butterflysmp.rpg.core.build.FragmentDefinition(id, id, "soul_lantern", java.util.List.of(),
                Map.of(stat, amount));
    }

    private static final io.github.butterflysmp.rpg.core.build.FragmentDefinition SOUL_VESSEL =
            fragment("fragment_soul_vessel", io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MAX_SOULS, 20);
    private static final io.github.butterflysmp.rpg.core.build.FragmentDefinition REAPER =
            fragment("fragment_reaper", io.github.butterflysmp.rpg.core.accessory.AccessoryStat.SOUL_HARVESTING, 1);

    /** The four slots holding these fragments, the rest empty, through the real contributions. */
    private static io.github.butterflysmp.rpg.core.build.FragmentContributions slots(
            io.github.butterflysmp.rpg.core.build.FragmentDefinition... in) {
        java.util.List<io.github.butterflysmp.rpg.core.build.FragmentDefinition> four = new java.util.ArrayList<>(
                java.util.Arrays.asList(new io.github.butterflysmp.rpg.core.build.FragmentDefinition[4]));
        for (int i = 0; i < in.length; i++) four.set(i, in[i]);
        return io.github.butterflysmp.rpg.core.build.FragmentContributions.of(four);
    }

    private static io.github.butterflysmp.rpg.core.build.FragmentContributions vessel() {
        return slots(SOUL_VESSEL);
    }

    /** The loop's two maps for a player holding nothing that gives souls, beside these fragments (the loop's merge). */
    private static Optional<SoulsTransition.Clamp> passWith(Rig r, Map<String, Double> bank, Map<String, Double> held,
                                                             io.github.butterflysmp.rpg.core.build.FragmentContributions f) {
        return r.pass(io.github.butterflysmp.rpg.core.accessory.AccessoryContributions.merged(bank,
                        f.sources(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MAX_SOULS)),
                io.github.butterflysmp.rpg.core.accessory.AccessoryContributions.merged(held,
                        f.sources(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.SOUL_HARVESTING)));
    }

    /** U2: no fragment, no bank, no soul weapon: max 0 and harvesting 0, WHATEVER his element (no input names it). */
    @Test
    void noFragment_maxZeroAndHarvestingZero() {
        Rig r = new Rig();
        passWith(r, Map.of(), Map.of(), slots());
        assertEquals(0.0, r.pool.max(HIM, Souls.RESOURCE));
        assertEquals(0.0, r.stats.soulHarvestingValue(HIM));
    }

    /** U2: Soul Vessel gives max 20; Reaper gives harvesting 1, so a kill with an iron sword gains 1; both sum with gear. */
    @Test
    void soulVesselIsTwentyMax_reaperIsOneHarvesting_andBothSum() {
        Rig r = new Rig();
        passWith(r, Map.of(), Map.of(), slots(SOUL_VESSEL, REAPER));
        assertEquals(20.0, r.pool.max(HIM, Souls.RESOURCE));
        assertEquals(1.0, r.stats.soulHarvestingValue(HIM));
        SoulGain.Result gain = SoulGain.apply(r.pool, HIM, r.stats.soulHarvestingValue(HIM));
        assertEquals(0.0, gain.before());
        assertEquals(1.0, gain.after(), "Reaper alone, an iron sword in hand: one kill gains 1");
        // with the Soul Knife (+1, the weapon's key) the stat sums: 2 a kill
        passWith(r, BANK_III, KNIFE, slots(SOUL_VESSEL, REAPER));
        assertEquals(50.0, r.pool.max(HIM, Souls.RESOURCE), "bank III 30 + Soul Vessel 20");
        assertEquals(2.0, r.stats.soulHarvestingValue(HIM), "the Soul Knife 1 + Reaper 1");
        assertEquals(3.0, SoulGain.apply(r.pool, HIM, r.stats.soulHarvestingValue(HIM)).after(), "1 + 2");
    }

    /** U2 and Ben's ruling A: unslotting Soul Vessel with souls held lowers them to the new max, once (the clamp). */
    @Test
    void unslottingSoulVessel_clampsHisSouls() {
        Rig r = new Rig();
        passWith(r, BANK_I, Map.of(), vessel());
        r.pool.setCurrent(HIM, Souls.RESOURCE, 25);
        assertEquals(25.0, r.souls());
        assertEquals(Optional.of(new SoulsTransition.Clamp(25, 10, 10)), passWith(r, BANK_I, Map.of(), slots()));
        assertEquals(10.0, r.souls());
    }

    /** S2, THE CLAMP: 25 at max 30, the bank to I (max 10): lowered to 10, one Clamp(25, 10, 10). The next pass: none. */
    @Test
    void aFallenMax_lowersHisSouls_once() {
        Rig r = new Rig();
        r.pass(BANK_III, Map.of());
        r.pool.setCurrent(HIM, Souls.RESOURCE, 25);
        assertEquals(Optional.of(new SoulsTransition.Clamp(25, 10, 10)), r.pass(BANK_I, Map.of()));
        assertEquals(10.0, r.souls());
        assertEquals(Optional.empty(), r.pass(BANK_I, Map.of()), "once: no second clamp on an unchanged max");
    }

    /**
     * S2, THE CLAMP IS WRITTEN: after it, putting III back reads 10, not 25. The mutation (the clamp left to the read,
     * no write) reads 25 here: souls the clamp took, returned by re-wearing the piece.
     */
    @Test
    void theClampStays_aRiseAfterItReturnsNothing() {
        Rig r = new Rig();
        r.pass(BANK_III, Map.of());
        r.pool.setCurrent(HIM, Souls.RESOURCE, 25);
        r.pass(BANK_I, Map.of());
        r.pass(BANK_III, Map.of());
        assertEquals(10.0, r.souls(), "re-wearing III does not return the 15 the clamp took");
    }

    /** S2: a RISE moves nothing (7 at max 10, III worn: still 7, no clamp). */
    @Test
    void aRisenMax_movesNothing() {
        Rig r = new Rig();
        r.pass(BANK_I, Map.of());
        r.pool.setCurrent(HIM, Souls.RESOURCE, 7);
        assertEquals(Optional.empty(), r.pass(BANK_III, Map.of()));
        assertEquals(7.0, r.souls());
    }

    /**
     * THE RESPAWN CASE: the stats are registered FRESH (max 0 for a pass) while the pool still holds 25. The next pass
     * reconciles III back: no clamp, and 25 reads 25. The clamp compares the STORED amount against the new ceiling.
     */
    @Test
    void aFreshStatsRegistration_losesNothing() {
        Rig r = new Rig();
        r.pass(BANK_III, Map.of());
        r.pool.setCurrent(HIM, Souls.RESOURCE, 25);
        r.stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);   // respawn: fresh state, no modifiers
        assertEquals(0.0, r.souls(), "for this pass the read is clamped by a max of 0");
        assertEquals(Optional.empty(), r.pass(BANK_III, Map.of()));
        assertEquals(25.0, r.souls(), "kept on death");
    }

    /** S3: soul harvesting converges in the SAME pass as a max change (ManaTransition's || trap, for souls). */
    @Test
    void bothStatsConverge_onAPassThatChangesTheMax() {
        Rig r = new Rig();
        r.pass(BANK_III, KNIFE);
        assertEquals(30.0, r.pool.max(HIM, Souls.RESOURCE));
        assertEquals(1.0, r.stats.soulHarvestingValue(HIM), "harvesting reconciled although the max also changed");
        r.pass(BANK_I, Map.of());
        assertEquals(0.0, r.stats.soulHarvestingValue(HIM), "the knife put away: its source dropped");
    }

    /** S4: harvesting 1 gains one (0 -> 1); 0 gains nothing; at max, nothing; 2.7 gains 2. */
    @Test
    void theGain() {
        Rig r = new Rig();
        r.pass(BANK_I, KNIFE);
        r.pool.setCurrent(HIM, Souls.RESOURCE, 0);
        assertEquals(new SoulGain.Result(0, 1, 10), SoulGain.apply(r.pool, HIM, 1.0));
        assertTrue(SoulGain.apply(r.pool, HIM, 1.0).gained());
        SoulGain.Result none = SoulGain.apply(r.pool, HIM, 0.0);
        assertEquals(new SoulGain.Result(2, 2, 10), none, "harvesting 0: refused, nothing moves");
        assertFalse(none.gained());
        assertEquals(new SoulGain.Result(2, 4, 10), SoulGain.apply(r.pool, HIM, 2.7));
        r.pool.setCurrent(HIM, Souls.RESOURCE, 10);
        assertEquals(new SoulGain.Result(10, 10, 10), SoulGain.apply(r.pool, HIM, 1.0), "at max: nothing");
    }

    /** S4's victim rules, and the summon-kill rule (SEAT PLACEHOLDER), each arm alone and the one that counts. */
    @Test
    void theKillRule() {
        assertEquals(SoulKillRule.Verdict.COUNTS, SoulKillRule.judge(false, false, false));
        assertEquals(SoulKillRule.Verdict.PLAYER_VICTIM, SoulKillRule.judge(true, false, false));
        assertEquals(SoulKillRule.Verdict.SUMMON_VICTIM, SoulKillRule.judge(false, true, false));
        assertEquals(SoulKillRule.Verdict.SUMMON_KILL, SoulKillRule.judge(false, false, true));
    }

    /** The pool knows souls by the one constant. */
    @Test
    void theResourceId() {
        assertEquals("souls", Souls.RESOURCE);
        assertEquals(ResourceCost.SOULS, Souls.RESOURCE);
    }
}
