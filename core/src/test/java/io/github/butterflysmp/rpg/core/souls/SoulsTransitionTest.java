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
 * Staged values never collide: bank III 30, bank I 10, the element base 20, souls 25 / 7.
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
    void maxSouls_isTheElementBasePlusEveryModifier() {
        Rig r = new Rig();
        r.pass(Map.of(), Map.of());
        assertEquals(0.0, r.pool.max(HIM, Souls.RESOURCE), "no element, no bank: 0");
        r.pass(BANK_III, Map.of());
        assertEquals(30.0, r.pool.max(HIM, Souls.RESOURCE));
        Map<String, Double> two = Map.of("soulbank:CHEST", 30.0, "soulbank:HEAD", 10.0);
        r.pass(two, Map.of());
        assertEquals(40.0, r.pool.max(HIM, Souls.RESOURCE), "two pieces sum");
        Map<String, Double> undeadAndBank = new java.util.HashMap<>(Souls.elementBaseSources("undead"));
        undeadAndBank.putAll(BANK_I);
        r.pass(undeadAndBank, Map.of());
        assertEquals(30.0, r.pool.max(HIM, Souls.RESOURCE), "undead 20 + bank I 10");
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
