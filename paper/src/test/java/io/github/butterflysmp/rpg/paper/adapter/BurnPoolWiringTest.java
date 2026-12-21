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

    /** The fire hit marks its victim around the store call, and takes the hold in a finally. */
    @Test
    void theFireHitMarksItsVictimAroundTheStoreCall() throws IOException {
        String b = read("adapter/BukkitCombatant.java");
        int mark = b.indexOf("if (fireBlow) ctx.scorch().fireBlowStarted(entity.getUniqueId());");
        int damage = b.indexOf("outcome = ctx.stats().damage(entity.getUniqueId(), amount, sourceId,", mark);
        int end = b.indexOf("if (fireBlow) held = ctx.scorch().fireBlowEnded(entity.getUniqueId());", damage);
        assertTrue(mark > 0 && damage > mark && end > damage, "mark, damage, take the hold");
        assertTrue(b.substring(damage, end).contains("} finally {"), "in a finally, so a throw cannot leave a mark");
    }
}
