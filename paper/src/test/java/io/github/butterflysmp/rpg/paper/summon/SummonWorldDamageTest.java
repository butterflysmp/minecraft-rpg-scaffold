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
import static io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.Outcome.WORLD_HIT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Q4 (the seat, 2026-11-24): void and kill remove it, a mob's hit lands. Over the WHOLE enum.
 *
 * <p><b>RESTATED 2026-12-19, BEN (verbatim): "Bug, Summons aren't taking damage to lava. Probably every environmental damage
 * too".</b> The seat's 2026-11-24 placeholder (every world cause refused) is overturned: an environmental cause LANDS
 * ({@link SummonWorldDamage.Outcome#WORLD_HIT}); SUFFOCATION and CRAMMING stay refused (S4, SEAT PLACEHOLDER 2026-12-19,
 * OPEN FOR BEN); everything an entity deals, and every potion effect, decides exactly as before.
 */
class SummonWorldDamageTest {

    /** The brief's LANDS row (2026-12-19), the environmental causes. */
    @SuppressWarnings("deprecation")
    private static final Set<DamageCause> LANDS = EnumSet.of(DamageCause.LAVA, DamageCause.FIRE, DamageCause.FIRE_TICK,
            DamageCause.HOT_FLOOR, DamageCause.CAMPFIRE, DamageCause.DROWNING, DamageCause.FALL, DamageCause.CONTACT,
            DamageCause.FREEZE, DamageCause.LIGHTNING, DamageCause.BLOCK_EXPLOSION, DamageCause.FALLING_BLOCK,
            DamageCause.DRYOUT, DamageCause.MELTING, DamageCause.WORLD_BORDER, DamageCause.FLY_INTO_WALL,
            DamageCause.STARVATION);

    /** S4 (SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN): we size and place summons ourselves. */
    private static final Set<DamageCause> STILL_REFUSED = EnumSet.of(DamageCause.SUFFOCATION, DamageCause.CRAMMING);

    /** Unchanged: what an entity deals, the potion effects, CUSTOM, SUICIDE, and the two removals. */
    @SuppressWarnings("deprecation")
    private static final Set<DamageCause> AS_BEFORE = EnumSet.of(DamageCause.ENTITY_ATTACK,
            DamageCause.ENTITY_SWEEP_ATTACK, DamageCause.PROJECTILE, DamageCause.ENTITY_EXPLOSION, DamageCause.THORNS,
            DamageCause.SONIC_BOOM, DamageCause.DRAGON_BREATH, DamageCause.MAGIC, DamageCause.POISON, DamageCause.WITHER,
            DamageCause.CUSTOM, DamageCause.SUICIDE, DamageCause.VOID, DamageCause.KILL);

    /**
     * RE-PINNED 2026-12-19 (Ben: "Bug, Summons aren't taking damage to lava. Probably every environmental damage too").
     * This test read "every world cause is refused"; the ruling's causes now split. Fire, fall and drowning, which it named
     * as refused, now LAND; suffocation and cramming stay refused; every cause with a mob behind it is still a mob's hit.
     */
    @SuppressWarnings("deprecation")
    @Test
    void everyWorldCauseOnceRefused_nowSplits_andAMobsHitStillLands() {
        Set<DamageCause> named = EnumSet.of(DamageCause.FALL, DamageCause.FIRE, DamageCause.FIRE_TICK, DamageCause.LAVA,
                DamageCause.DROWNING, DamageCause.SUFFOCATION, DamageCause.HOT_FLOOR, DamageCause.CONTACT,
                DamageCause.FREEZE, DamageCause.LIGHTNING, DamageCause.CRAMMING, DamageCause.FALLING_BLOCK);
        for (DamageCause c : named) {
            // RE-PINNED 2026-12-19 (Ben): was REFUSED for all twelve.
            SummonWorldDamage.Outcome expected = STILL_REFUSED.contains(c) ? REFUSED : WORLD_HIT;
            assertEquals(expected, SummonWorldDamage.decide(c, false), c + ": the ruling's causes");
        }
        for (DamageCause c : DamageCause.values()) {
            if (c == DamageCause.VOID || c == DamageCause.KILL) continue;
            // RE-PINNED 2026-12-19 (Ben): with no mob behind it, an environmental cause now lands.
            assertEquals(LANDS.contains(c) ? WORLD_HIT : REFUSED, SummonWorldDamage.decide(c, false),
                    c + " with no mob behind it");
            assertEquals(MOB_HIT, SummonWorldDamage.decide(c, true), c + " with a mob behind it: a mob's hit lands");
        }
        assertEquals(REMOVE_VOID, SummonWorldDamage.decide(DamageCause.VOID, false));
        assertEquals(REMOVE_VOID, SummonWorldDamage.decide(DamageCause.VOID, true), "the void removes it whatever pushed it");
        assertEquals(REMOVE_KILLED, SummonWorldDamage.decide(DamageCause.KILL, false));
        assertEquals(REMOVE_KILLED, SummonWorldDamage.decide(DamageCause.KILL, true));
    }

    /**
     * BEN'S BUG (2026-12-19): EVERY CONSTANT OF THE PINNED API'S {@code DamageCause} IS CLASSIFIED, and each named row of the
     * brief's table gives its outcome. The three sets are disjoint and together are the whole enum, so a constant a future
     * Paper adds reddens the count here (and fails to compile in {@code SummonWorldDamage.treatment}, whose switch has no
     * default).
     */
    @Test
    void everyCauseIsClassified_andEachRowOfTheTableGivesItsOutcome() {
        int walked = 0;
        for (DamageCause c : DamageCause.values()) {
            int homes = (LANDS.contains(c) ? 1 : 0) + (STILL_REFUSED.contains(c) ? 1 : 0) + (AS_BEFORE.contains(c) ? 1 : 0);
            assertEquals(1, homes, c + " is in exactly one row of the table");
            SummonWorldDamage.Treatment t = SummonWorldDamage.treatment(c);
            if (LANDS.contains(c)) assertEquals(SummonWorldDamage.Treatment.LANDS, t, c.name());
            if (STILL_REFUSED.contains(c)) assertEquals(SummonWorldDamage.Treatment.REFUSED, t, c.name());
            if (AS_BEFORE.contains(c)) assertEquals(SummonWorldDamage.Treatment.AS_BEFORE, t, c.name());
            walked++;
        }
        assertEquals(DamageCause.values().length, walked, "CONTROL: the walk saw every cause");
        assertEquals(33, DamageCause.values().length, "the pinned API's enum: 33 constants (a new one is classified here first)");
        assertEquals(17, LANDS.size(), "CONTROL: the LANDS row");
        assertEquals(LANDS.size() + STILL_REFUSED.size() + AS_BEFORE.size(), DamageCause.values().length,
                "CONTROL: the three rows are the whole enum");
        assertEquals(WORLD_HIT, SummonWorldDamage.decide(DamageCause.LAVA, false, false), "Ben's bug: lava lands");
        assertEquals(WORLD_HIT, SummonWorldDamage.decide(DamageCause.LAVA, false, true), "and on a ridden one");
        assertEquals(WORLD_HIT, SummonWorldDamage.decide(DamageCause.DROWNING, false, true),
                "a blaze's water and rain (DROWNING) land, ridden or not (S3, Ben: \"Both, as in the normal game\")");
        assertEquals(WORLD_HIT, SummonWorldDamage.decide(DamageCause.FALL, false, false), "an unridden fall lands");
        assertEquals(REFUSED, SummonWorldDamage.decide(DamageCause.SUFFOCATION, false, false), "S4: suffocation refused");
        assertEquals(REFUSED, SummonWorldDamage.decide(DamageCause.CRAMMING, false, true), "S4: cramming refused");
    }

    /**
     * A PLAYER'S VANILLA HIT, ARROW OR POTION ON A SUMMON STILL DOES NOTHING (2026-12-19). A player is never a mob source,
     * so every cause his hand, bow or potion raises (melee, sweep, arrow, a harming or poison potion, a wither effect, his
     * TNT's entity explosion, THORNS off his armour) is REFUSED, ridden or not, exactly as before.
     */
    @Test
    void aPlayersVanillaHitArrowOrPotionOnASummonStillDoesNothing() {
        for (DamageCause c : EnumSet.of(DamageCause.ENTITY_ATTACK, DamageCause.ENTITY_SWEEP_ATTACK, DamageCause.PROJECTILE,
                DamageCause.MAGIC, DamageCause.POISON, DamageCause.WITHER, DamageCause.ENTITY_EXPLOSION, DamageCause.THORNS)) {
            for (boolean carries : new boolean[] {false, true}) {
                assertEquals(REFUSED, SummonWorldDamage.decide(c, false, carries), c + " from a player, carries=" + carries);
            }
        }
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
        // RE-PINNED 2026-12-19 (Ben: "Bug, Summons aren't taking damage to lava. Probably every environmental damage too"):
        // these two read REFUSED (the unridden fall, and lava on a ridden one).
        assertEquals(WORLD_HIT, SummonWorldDamage.decide(DamageCause.FALL, false, false), "unridden: the fall lands too");
        assertEquals(WORLD_HIT, SummonWorldDamage.decide(DamageCause.LAVA, false, true), "ridden: lava lands");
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
     * AMENDMENT 1 (R1, R3; 2026-12-18): THE REROUTE'S KEY. RE-PINNED 2026-12-19 (Ben: "Bug, Summons aren't taking damage to
     * lava. Probably every environmental damage too"): the key was "a FALL on a summon that carries a player" (one cell of
     * the walk). It is generalised to "a LANDS cause on a summon", ridden or not ({@link SummonWorldDamage#isWorldHit});
     * the ridden fall is one of its cells, and nothing that is not a summon ever is.
     */
    @Test
    void theRiddenFallKey_isNowAnyLandingCauseOnASummon() {
        int keyed = 0;
        for (DamageCause c : DamageCause.values()) {
            for (boolean summon : new boolean[] {false, true}) {
                boolean expected = summon && LANDS.contains(c);
                assertEquals(expected, SummonWorldDamage.isWorldHit(c, summon), c + " summon=" + summon);
                if (SummonWorldDamage.isWorldHit(c, summon)) keyed++;
            }
        }
        assertEquals(LANDS.size(), keyed, "CONTROL: the LANDS row on a summon, and nothing else");
        assertEquals(true, SummonWorldDamage.isWorldHit(DamageCause.FALL, true), "the ridden fall is still keyed");
    }

    /**
     * AMENDMENT 1, W1 (the lead, 2026-12-19): A WORLD CAUSE IS LEFT TO LAND ONLY ON A BODY OUR HEALTH TRACKS. The reroute
     * returns early for an untracked body, before the token and the floor, so an uncancelled world cause there would land
     * vanilla's raw amount. Untracked: WORLD_HIT and RIDDEN_FALL are refused, as every world cause was before 2026-12-19;
     * VOID and KILL still remove it; a mob's hit is a MOB_HIT as before (cancelled; our store's damage on an untracked id
     * is a no-op, {@code DamageOutcome.UNTRACKED}). Tracked: exactly the three-argument rule. Over the whole enum.
     */
    @Test
    void aWorldCauseLandsOnlyOnATrackedBody() {
        assertEquals(WORLD_HIT, SummonWorldDamage.decide(DamageCause.LAVA, false, false, true), "tracked lava lands");
        assertEquals(REFUSED, SummonWorldDamage.decide(DamageCause.LAVA, false, false, false), "untracked lava refused");
        assertEquals(REFUSED, SummonWorldDamage.decide(DamageCause.FALL, false, true, false), "untracked ridden fall refused");
        assertEquals(RIDDEN_FALL, SummonWorldDamage.decide(DamageCause.FALL, false, true, true), "tracked ridden fall");
        assertEquals(REMOVE_VOID, SummonWorldDamage.decide(DamageCause.VOID, false, false, false), "untracked void");
        assertEquals(REMOVE_KILLED, SummonWorldDamage.decide(DamageCause.KILL, false, false, false), "untracked kill");
        assertEquals(MOB_HIT, SummonWorldDamage.decide(DamageCause.ENTITY_ATTACK, true, false, false),
                "untracked mob hit: as before");
        int refusedOnlyWhenUntracked = 0;
        for (DamageCause c : DamageCause.values()) {
            for (boolean mob : new boolean[] {false, true}) {
                for (boolean carries : new boolean[] {false, true}) {
                    SummonWorldDamage.Outcome tracked = SummonWorldDamage.decide(c, mob, carries, true);
                    assertEquals(SummonWorldDamage.decide(c, mob, carries), tracked,
                            c + " mob=" + mob + " carries=" + carries + ": tracked is the three-argument rule");
                    SummonWorldDamage.Outcome untracked = SummonWorldDamage.decide(c, mob, carries, false);
                    boolean leftForTheReroute = tracked == WORLD_HIT || tracked == RIDDEN_FALL;
                    assertEquals(leftForTheReroute ? REFUSED : tracked, untracked,
                            c + " mob=" + mob + " carries=" + carries + ": untracked");
                    if (leftForTheReroute) refusedOnlyWhenUntracked++;
                }
            }
        }
        // CONTROL: the LANDS row with no mob (17 causes x 2 rides; FALL ridden is RIDDEN_FALL), plus a ridden FALL with a
        // mob behind it (RIDDEN_FALL precedes the mob arm): 34 + 1.
        assertEquals(LANDS.size() * 2 + 1, refusedOnlyWhenUntracked, "CONTROL: the cells the guard turns");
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

    /**
     * THE VOIDREN SET'S V5 (2026-12-19; Ben: "Cannot be hurt"): a body that cannot be hurt is REFUSED for every cause, every
     * mob-sourced and ridden combination, tracked or not, VOID and KILL included; a body that can be hurt is exactly the
     * four-argument rule, every cell (so no weapon's summon takes anything differently).
     */
    @Test
    void aBodyThatCannotBeHurt_refusesEveryCause_andOneThatCanIsUnchanged() {
        int cells = 0;
        int landedForAHurtableBody = 0;
        for (DamageCause cause : DamageCause.values()) {
            for (boolean mob : new boolean[] {false, true}) {
                for (boolean ridden : new boolean[] {false, true}) {
                    for (boolean tracked : new boolean[] {false, true}) {
                        assertEquals(REFUSED, SummonWorldDamage.decide(cause, mob, ridden, tracked, false),
                                cause + " mob=" + mob + " ridden=" + ridden + " tracked=" + tracked);
                        SummonWorldDamage.Outcome hurtable = SummonWorldDamage.decide(cause, mob, ridden, tracked, true);
                        assertEquals(SummonWorldDamage.decide(cause, mob, ridden, tracked), hurtable, cause.name());
                        if (hurtable != REFUSED) landedForAHurtableBody++;
                        cells++;
                    }
                }
            }
        }
        assertEquals(DamageCause.values().length * 8, cells, "CONTROL: every cell walked");
        assertTrue(landedForAHurtableBody > 0, "CONTROL: a hurtable body is not refused everything");
        assertEquals(REMOVE_VOID, SummonWorldDamage.decide(DamageCause.VOID, false, false, true, true), "control: void");
        assertEquals(REFUSED, SummonWorldDamage.decide(DamageCause.VOID, false, false, true, false), "void cannot arise");
        assertEquals(REFUSED, SummonWorldDamage.decide(DamageCause.KILL, false, false, true, false), "killed cannot arise");
        assertEquals(WORLD_HIT, SummonWorldDamage.decide(DamageCause.LAVA, false, false, true, true), "control: lava lands");
        assertEquals(REFUSED, SummonWorldDamage.decide(DamageCause.LAVA, false, false, true, false), "lava does not");
    }
}
