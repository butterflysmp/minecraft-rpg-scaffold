package io.github.butterflysmp.rpg.core.combat;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * LAVA'S BURN SOUND FOLLOWS THE HIT THAT LANDS (Ben's bug, 2026-12-19: "Bug, when a player is in lava, the lava sound
 * plays every tick"). The decision, executed: a tick the window absorbs is CANCELLED, a tick that lands keeps its token.
 * Paper only carries the answer out ({@code RpgListeners.onEnvironmentalDamage}, pinned by {@code RerouteTickWiringTest}).
 */
class RerouteTickTest {

    private static final UUID VICTIM = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    @Test
    void nothingLandsIsCancelled() {
        assertEquals(RerouteTick.Vanilla.CANCEL, RerouteTick.decide(0.0), "absorbed: the window's 0");
        assertEquals(RerouteTick.Vanilla.CANCEL, RerouteTick.decide(-0.0));
        assertEquals(RerouteTick.Vanilla.CANCEL, RerouteTick.decide(-1.0), "never reached today; nothing lands either way");
    }

    @Test
    void anythingThatLandsKeepsItsToken() {
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(4.0), "a whole lava hit");
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(3.0), "a ratchet's difference (fire 1, then lava 4)");
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(Double.MIN_VALUE), "the smallest landing still lands");
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(Double.NaN),
                "NaN went on to the landing before this rule (NaN <= 0 is false), and still does");
    }

    /**
     * A PLAYER STANDING IN LAVA, through the real window: one LAVA event of 4 a tick for 21 ticks (vanilla's ratchet admits
     * every one, because the token is its lastHurt). Before this rule all 21 kept a token, so vanilla's hurtServer returned
     * true and lavaHurt played GENERIC_BURN 21 times; now only the three that land do.
     */
    @Test
    void aPlayerInLavaKeepsATokenOnlyOnTheTicksThatLand() {
        long[] now = {1000};
        DamageWindow window = new DamageWindow(() -> now[0]);
        List<Integer> tokened = new ArrayList<>();
        for (int tick = 0; tick <= 20; tick++) {
            now[0] = 1000 + tick;
            if (RerouteTick.decide(window.claim(VICTIM, 4.0, false)) == RerouteTick.Vanilla.TOKEN) tokened.add(tick);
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
            for (int block = 0; block < 8; block++) seen.add(RerouteTick.decide(window.claim(VICTIM, 4.0, false)));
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
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(window.claim(VICTIM, 1.0, false)), "a fire tick opens");
        now[0] = 3;
        assertEquals(RerouteTick.Vanilla.TOKEN, RerouteTick.decide(window.claim(VICTIM, 4.0, false)), "lava lands 3");
        now[0] = 4;
        assertEquals(RerouteTick.Vanilla.CANCEL, RerouteTick.decide(window.claim(VICTIM, 4.0, false)), "then absorbed");
    }
}
