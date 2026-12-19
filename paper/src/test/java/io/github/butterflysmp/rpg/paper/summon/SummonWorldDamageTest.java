package io.github.butterflysmp.rpg.paper.summon;

import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.Outcome.MOB_HIT;
import static io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.Outcome.REFUSED;
import static io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.Outcome.REMOVE_KILLED;
import static io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.Outcome.REMOVE_VOID;
import static io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.Outcome.RIDDEN_FALL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Q4 (the seat, 2026-11-24): every world cause refused, void and kill remove it, a mob's hit lands. Over the WHOLE enum. */
class SummonWorldDamageTest {

    @SuppressWarnings("deprecation")
    @Test
    void everyWorldCauseIsRefusedAndOnlyAMobsHitLands() {
        Set<DamageCause> named = EnumSet.of(DamageCause.FALL, DamageCause.FIRE, DamageCause.FIRE_TICK, DamageCause.LAVA,
                DamageCause.DROWNING, DamageCause.SUFFOCATION, DamageCause.HOT_FLOOR, DamageCause.CONTACT,
                DamageCause.FREEZE, DamageCause.LIGHTNING, DamageCause.CRAMMING, DamageCause.FALLING_BLOCK);
        for (DamageCause c : named) assertEquals(REFUSED, SummonWorldDamage.decide(c, false), c + ": the ruling's causes");
        for (DamageCause c : DamageCause.values()) {
            if (c == DamageCause.VOID || c == DamageCause.KILL) continue;
            assertEquals(REFUSED, SummonWorldDamage.decide(c, false), c + " with no mob behind it");
            assertEquals(MOB_HIT, SummonWorldDamage.decide(c, true), c + " with a mob behind it: a mob's hit lands");
        }
        assertEquals(REMOVE_VOID, SummonWorldDamage.decide(DamageCause.VOID, false));
        assertEquals(REMOVE_VOID, SummonWorldDamage.decide(DamageCause.VOID, true), "the void removes it whatever pushed it");
        assertEquals(REMOVE_KILLED, SummonWorldDamage.decide(DamageCause.KILL, false));
        assertEquals(REMOVE_KILLED, SummonWorldDamage.decide(DamageCause.KILL, true));
    }

    /**
     * BEN'S BUG (2026-12-18, "fall damage is delt to the player not the summon"): WHILE HE RIDES IT, A FALL IS THE
     * SUMMON'S. Over the WHOLE enum, ridden and unridden: a ridden summon's FALL is RIDDEN_FALL (taken into its HP by the
     * reroute); every other cause, ridden or not, decides exactly as an unridden one does (rule 3: only FALL moves).
     */
    @SuppressWarnings("deprecation")
    @Test
    void aRiddenSummonTakesItsFall_andNothingElseMoves() {
        assertEquals(RIDDEN_FALL, SummonWorldDamage.decide(DamageCause.FALL, false, true), "ridden: the fall is its own");
        assertEquals(REFUSED, SummonWorldDamage.decide(DamageCause.FALL, false, false), "unridden: still refused");
        assertEquals(REFUSED, SummonWorldDamage.decide(DamageCause.LAVA, false, true), "ridden: lava still refused");
        int walked = 0;
        for (DamageCause c : DamageCause.values()) {
            for (boolean mob : new boolean[] {false, true}) {
                assertEquals(SummonWorldDamage.decide(c, mob), SummonWorldDamage.decide(c, mob, false),
                        c + " mob=" + mob + ": unridden is the two-argument rule");
                SummonWorldDamage.Outcome ridden = SummonWorldDamage.decide(c, mob, true);
                if (c == DamageCause.FALL) assertEquals(RIDDEN_FALL, ridden, "FALL ridden, mob=" + mob);
                else assertEquals(SummonWorldDamage.decide(c, mob), ridden, c + " mob=" + mob + ": ridden is unchanged");
                walked++;
            }
        }
        assertEquals(DamageCause.values().length * 2, walked, "CONTROL: the walk saw every cause twice");
    }

    /**
     * THE RIDER'S HALF: a FALL on a player whose vehicle is a summon body is cancelled; any other cause on him, and a
     * fall with no vehicle or a vehicle that is not a summon (Ben's "Normal fall damage" off the blaze in the air), is not.
     */
    @SuppressWarnings("deprecation")
    @Test
    void theRidersFallIsCancelled_onlyOnASummon_onlyForAFall() {
        int cancelled = 0;
        for (DamageCause c : DamageCause.values()) {
            boolean fall = c == DamageCause.FALL;
            assertEquals(fall, SummonWorldDamage.cancelsRiderFall(c, true), c + " on a summon's rider");
            assertFalse(SummonWorldDamage.cancelsRiderFall(c, false), c + " with no summon under him");
            if (SummonWorldDamage.cancelsRiderFall(c, true)) cancelled++;
        }
        assertEquals(1, cancelled, "CONTROL: exactly one cause, FALL, is cancelled on a summon's rider");
    }

    /**
     * AMENDMENT 1 (R1, R3; 2026-12-18): THE REROUTE'S KEY. A FALL on a SUMMON that CARRIES A PLAYER is a ridden fall,
     * priced on a player's share and landed as a MOB-side hit on the body; nothing else is. Over the whole enum and all
     * four combinations of the two facts.
     */
    @SuppressWarnings("deprecation")
    @Test
    void theRiddenFallKey_isAFallOnASummonThatCarriesAPlayer_only() {
        int ridden = 0;
        for (DamageCause c : DamageCause.values()) {
            for (boolean summon : new boolean[] {false, true}) {
                for (boolean carries : new boolean[] {false, true}) {
                    boolean expected = c == DamageCause.FALL && summon && carries;
                    assertEquals(expected, SummonWorldDamage.isRiddenFall(c, summon, carries),
                            c + " summon=" + summon + " carries=" + carries);
                    if (SummonWorldDamage.isRiddenFall(c, summon, carries)) ridden++;
                }
            }
        }
        assertEquals(1, ridden, "CONTROL: one cell of the whole walk, FALL on a ridden summon");
    }

    /**
     * R2 (the seat's ruling on R2's STOP, 2026-12-18): A SUMMON BODY DEALS NO VANILLA DAMAGE OF ITS OWN. Over the WHOLE
     * enum: THORNS whose damager is a summon is refused; THORNS from anything else, and every other cause from a summon,
     * passes (a summon's hits are ours, priced by the store, never a vanilla event this rule sees).
     */
    @SuppressWarnings("deprecation")
    @Test
    void aSummonsThornsIsRefused_andNothingElse() {
        int passed = 0;
        for (DamageCause c : DamageCause.values()) {
            boolean thorns = c == DamageCause.THORNS;
            assertEquals(thorns, SummonWorldDamage.refusesDealt(c, true), c + " from a summon");
            assertEquals(false, SummonWorldDamage.refusesDealt(c, false), c + " from anything else");
            if (!thorns) passed++;
        }
        assertEquals(DamageCause.values().length - 1, passed, "CONTROL: the walk saw every cause, THORNS once");
    }
}
