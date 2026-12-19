package io.github.butterflysmp.rpg.core.combat;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * LAVA'S BURN SOUND FOLLOWS THE HIT THAT LANDS (Ben's bug, 2026-12-19: "Bug, when a player is in lava, the lava sound
 * plays every tick"). The decision, executed: a WORLD HAZARD's tick with an amount, which the window absorbed, is
 * CANCELLED; everything else keeps its token (amendment 1, Z1, after the first-pass review of 2026-12-19). Paper only
 * carries the answer out ({@code RpgListeners.onEnvironmentalDamage}, pinned by {@code RerouteTickWiringTest}).
 */
class RerouteTickTest {

    private static final UUID VICTIM = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    /**
     * Z1, THE WHOLE GRID: amount (negative, 0, positive) x toDeal (0, positive) x byEntity (true, false). Exactly one
     * cell cancels: a positive amount, nothing to deal, not dealt by an entity. (A positive toDeal on a non-positive
     * amount is a cell the claim never produces, since it returns 0 for those; the decision answers it anyway.)
     */
    @Test
    void onlyAWorldHazardsAbsorbedTickWithAnAmountIsCancelled() {
        double[] amounts = {-1.0, 0.0, 4.0};
        double[] toDeals = {0.0, 3.0};
        boolean[] byEntities = {true, false};
        List<String> cancelled = new ArrayList<>();
        int cells = 0;
        for (double amount : amounts) {
            for (double toDeal : toDeals) {
                for (boolean byEntity : byEntities) {
                    cells++;
                    if (RerouteTick.decide(amount, toDeal, byEntity) == RerouteTick.Vanilla.CANCEL) {
                        cancelled.add(amount + "/" + toDeal + "/" + byEntity);
                    }
                }
            }
        }
        assertEquals(12, cells, "CONTROL: the grid has 3 x 2 x 2 cells");
        assertEquals(List.of("4.0/0.0/false"), cancelled, "one cell cancels: a world hazard's absorbed tick");
    }

    /** The neighbours of that one cell, each one axis away from it, keep the token, by name. */
    @Test
    void eachAxisAloneKeepsTheToken() {
        assertEquals(RerouteTick.Vanilla.CANCEL, RerouteTick.decide(4.0, 0.0, false), "the world hazard's absorbed tick");
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(4.0, 0.0, true),
                "an entity's hit the window absorbed (a skeleton's arrow in lava) keeps its token");
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(0.0, 0.0, false),
                "a zero amount (the claim's own early 0) keeps its token");
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(-0.0, 0.0, false), "negative zero is zero");
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(4.0, 3.0, false), "something lands");
        assertEquals(RerouteTick.Vanilla.CANCEL, RerouteTick.decide(4.0, -0.0, false), "nothing lands, by negative zero");
    }

    @Test
    void anythingThatLandsKeepsItsToken() {
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(4.0, 4.0, false), "a whole lava hit");
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(4.0, 3.0, false), "a ratchet's difference (fire 1, then lava 4)");
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(4.0, Double.MIN_VALUE, false), "the smallest landing still lands");
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(Double.NaN, Double.NaN, false),
                "NaN went on to the landing before this rule (NaN <= 0 is false), and still does");
    }

    /**
     * A PLAYER STANDING IN LAVA (a world hazard), through the real window: one LAVA event of 4 a tick for 21 ticks
     * (vanilla's ratchet admits every one, because the token is its lastHurt). Before this rule all 21 kept a token, so
     * vanilla's hurtServer returned true and lavaHurt played GENERIC_BURN 21 times; now only the three that land do.
     */
    @Test
    void aPlayerInLavaKeepsATokenOnlyOnTheTicksThatLand() {
        long[] now = {1000};
        DamageWindow window = new DamageWindow(() -> now[0]);
        List<Integer> tokened = new ArrayList<>();
        for (int tick = 0; tick <= 20; tick++) {
            now[0] = 1000 + tick;
            if (RerouteTick.decide(4.0, window.claim(VICTIM, 4.0, false), false) == RerouteTick.Vanilla.TOKEN) {
                tokened.add(tick);
            }
        }
        assertEquals(List.of(0, 10, 20), tokened, "ticks 0, 10 and 20 land; 1 to 9 and 11 to 19 are cancelled");
    }

    /**
     * A LARGE HITBOX: eight LAVA events in one tick (the 2026-09-06 capture's iron golem). The first lands and keeps its
     * token; the seven after it, inside the window it opened, are cancelled. Ten ticks later the same again.
     */
    @Test
    void eightEventsInOneTickKeepOneToken() {
        long[] now = {50};
        DamageWindow window = new DamageWindow(() -> now[0]);
        for (int start : new int[] {50, 60}) {
            now[0] = start;
            List<RerouteTick.Vanilla> seen = new ArrayList<>();
            for (int block = 0; block < 8; block++) {
                seen.add(RerouteTick.decide(4.0, window.claim(VICTIM, 4.0, false), false));
            }
            assertEquals(List.of(RerouteTick.Vanilla.TOKEN, RerouteTick.Vanilla.CANCEL, RerouteTick.Vanilla.CANCEL,
                    RerouteTick.Vanilla.CANCEL, RerouteTick.Vanilla.CANCEL, RerouteTick.Vanilla.CANCEL,
                    RerouteTick.Vanilla.CANCEL, RerouteTick.Vanilla.CANCEL), seen, "tick " + start);
        }
    }

    /** A bigger hit inside a live window lands its difference, and so keeps its token: the ratchet arm is not absorbed. */
    @Test
    void aRatchetsDifferenceKeepsItsToken() {
        long[] now = {0};
        DamageWindow window = new DamageWindow(() -> now[0]);
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(1.0, window.claim(VICTIM, 1.0, false), false),
                "a fire tick opens");
        now[0] = 3;
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(4.0, window.claim(VICTIM, 4.0, false), false),
                "lava lands 3");
        now[0] = 4;
        assertEquals(RerouteTick.Vanilla.CANCEL, RerouteTick.decide(4.0, window.claim(VICTIM, 4.0, false), false),
                "then absorbed");
    }

    /**
     * An ENTITY's hit inside a window that lava opened (a skeleton's arrow on a player in lava), through the real window:
     * absorbed, so nothing of ours lands, but it keeps its token (Z1), so vanilla still answers true and the arrow is not
     * turned away.
     */
    @Test
    void anEntitysHitInsideALavaWindowKeepsItsToken() {
        long[] now = {0};
        DamageWindow window = new DamageWindow(() -> now[0]);
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(4.0, window.claim(VICTIM, 4.0, false), false),
                "lava lands and opens the window");
        now[0] = 2;
        double arrow = window.claim(VICTIM, 3.0, false);
        assertEquals(0.0, arrow, "CONTROL: the window absorbs the arrow");
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(3.0, arrow, true), "the arrow keeps its token");
    }
}
