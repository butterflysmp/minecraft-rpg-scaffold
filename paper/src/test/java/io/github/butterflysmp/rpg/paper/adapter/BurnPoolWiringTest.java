package io.github.butterflysmp.rpg.paper.adapter;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE BURN POOL'S R6 WIRING, READ FROM THE SOURCE (the seat's R6, 2026-12-20: "a fire hit that kills adds its share
 * before the blast is priced, scorched or not, exactly once").
 *
 * <p>UNGUARDABLE AS BEHAVIOUR, NOT UNGUARDED: the order lives in {@code BukkitCombatant.applyNow} and
 * {@code RpgListeners.onEntityDeath}, which need a live entity and a live death event; no fake in this module can drive
 * the death chain that runs inside {@code CombatantStats.damage}. So the rows pin the source: the share is priced once,
 * and handed to exactly one blast on each clause. The share's PRICE is {@code ElementAccrualTest}'s; the hold's
 * once-ness is {@code ScorchStatusTest.aHoldIsTakenOnceAndTheMarkClearsWithIt}.
 */
class BurnPoolWiringTest {

    private static String read(String path) throws IOException {
        return Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper", path), StandardCharsets.UTF_8)
                .replace("\r", "");
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int at = s.indexOf(needle); at >= 0; at = s.indexOf(needle, at + 1)) n++;
        return n;
    }

    /** Mutation: drop the killing hit's share from either clause, or add it twice -> a count reddens. */
    @Test
    void theKillingHitsShareIsPricedOnceAndReachesEachClauseOnce() throws IOException {
        String b = read("adapter/BukkitCombatant.java");
        assertEquals(1, count(b, "ElementAccrual.scorchAddedOnKill("), "priced once");
        assertEquals(1, count(b, "killShare"
                + " = "), "into one local");
        assertEquals(1, count(b, "held.pool() + killShare,"), "clause 1 (held): the unspent pool plus the share");
        assertEquals(1, count(b, "IgniteBlasts.blast(ctx, entity, sourceId, accrual.depth() + 1, killShare,"),
                "clause 2 (never scorched): the share alone");
        assertEquals(3, count(b, "killShare"), "and nowhere else");
    }

    /** The death handler HOLDS a fire hit's victim instead of blasting it, after its wet check. Mutation: blast anyway. */
    @Test
    void theDeathHandlerHoldsAFireHitsVictimAndReturns() throws IOException {
        String l = read("listener/RpgListeners.java");
        int at = l.indexOf("public void onEntityDeath(EntityDeathEvent event) {");
        String body = l.substring(at, l.indexOf("\n    }\n", at));
        int hold = body.indexOf("if (adapters.scorch().inFireBlow(id)) {");
        int held = body.indexOf("adapters.scorch().hold(id,", hold);
        int ret = body.indexOf("return;", held);
        int blast = body.indexOf("IgniteBlasts.blast(", hold);
        assertTrue(hold > 0 && held > hold && ret > held && blast > ret, "hold, return, and only otherwise blast");
    }

    /**
     * R2 AND R4: A TICK BYPASSES DEFENSE AND ADDS NOTHING. The sink is the only road a tick takes to the health store,
     * and it needs a live entity, so its call is pinned from the source. Mutation: hand the tick {@code weapon()} (a tick
     * would feed its own pool) or {@code APPLIES} (Defense counted twice) -> reddens.
     */
    @Test
    void aTickBypassesDefenseAndAccruesNothing() throws IOException {
        String s = read("adapter/EntityScorchSink.java");
        assertEquals(1, count(s, ".applyDamage(amount, applierId, CritState.NORMAL, DefenseRule.BYPASSED,"), "Defense bypassed");
        assertEquals(1, count(s, "element, HitAccrual.inert());"), "and the tick accrues nothing");
        assertEquals(1, count(s, ".applyDamage("), "the one road");
    }

    /**
     * The fire hit marks a LIVE victim around the store call (A1: a corpse gets no mark), and takes the hold in a finally,
     * FIRST, in a finally of its own around the summon mark's clear (A2). Mutation: clear the summon mark first, or mark
     * without aliveBefore -> reddens.
     */
    @Test
    void theFireHitMarksItsLiveVictimAroundTheStoreCallAndClearsTheMarkFirst() throws IOException {
        String b = read("adapter/BukkitCombatant.java");
        int alive = b.indexOf("boolean aliveBefore = ctx.stats().tracks(entity.getUniqueId())");
        int marked = b.indexOf("boolean marked = fireBlow && aliveBefore;", alive);
        int mark = b.indexOf("if (marked) ctx.scorch().fireBlowStarted(entity.getUniqueId());", marked);
        int damage = b.indexOf("outcome = ctx.stats().damage(entity.getUniqueId(), amount, sourceId,", mark);
        int end = b.indexOf("if (marked) held = ctx.scorch().fireBlowEnded(entity.getUniqueId());", damage);
        int summon = b.indexOf("if (summonBlow) ctx.summons().blowEnded(entity.getUniqueId());", damage);
        assertTrue(alive > 0 && marked > alive && mark > marked && damage > mark && end > damage,
                "aliveBefore, mark, damage, take the hold");
        assertTrue(b.substring(damage, end).contains("} finally {"), "in a finally, so a throw cannot leave a mark");
        assertTrue(summon > end && b.substring(end, summon).contains("} finally {"),
                "the fire mark is cleared first, and the summon mark in a finally after it");
        assertTrue(b.contains("ctx.stats().current(entity.getUniqueId()) > 0 && !entity.isDead();"), "alive, by both reads");
    }

    /** The adapter performs core's decision and decides nothing itself. Mutation: re-inline a clause -> reddens. */
    @Test
    void theAdapterPerformsCoresIgnitionDecision() throws IOException {
        String b = read("adapter/BukkitCombatant.java");
        assertEquals(1, count(b, "Ignite.onHit("), "decided once");
        assertEquals(1, count(b, "aliveBefore, wasScorched, held != null, fireBlow, outcome.dealt(), outcome.newCurrent());"));
        assertEquals(1, count(b, "if (ignites == io.github.butterflysmp.rpg.core.combat.Ignite.OnHit.HELD) {"));
        assertEquals(1, count(b, "if (ignites == io.github.butterflysmp.rpg.core.combat.Ignite.OnHit.FRESH) {"));
    }
}
