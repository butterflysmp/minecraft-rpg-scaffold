package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.combat.SpearCharge;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A3 and K6 of the seat's brief of 2026-12-14. BEN 2026-12-14: "2. yes", the jab deals its full damage to EVERY mob on its
 * line.
 *
 * <p>The ORDER is vanilla's, READ (26.3 build 273): {@code PiercingWeapon.attack} loops over every body on the line
 * (offsets 72 to 119) calling {@code Player.stabAttack} once per body, and resets the attack bar only AFTER the loop
 * ({@code swingAndResetAttackStrength}, offset 152). Inside each {@code stabAttack}, Paper's pre-attack event comes first
 * (offset 39) and the damage event after it ({@code hurtOrSimulate}, offset 199). So each body is one record, then one
 * consume and claim, all reading the SAME full bar. This test drives the real {@link MeleeHits} in that order, and prices
 * each body through core's own sum ({@link HitDamage#dealt} of the jab's scale), the crit staged away.
 */
class SpearJabTest {

    private static final UUID HIM = new UUID(0, 1);
    private static final double IRON_JAB = 15.0;   // the iron spear at gear score 100 (Ben: "That's fine")
    private static final SpearCharge.Rule RULE = new SpearCharge.Rule(6.0, 3.0);

    private static List<Double> jab(MeleeHits hits, List<UUID> line, double bar) {
        List<Double> dealt = new ArrayList<>();
        for (UUID body : line) {
            hits.record(HIM, body, bar);                                      // PrePlayerAttackEntityEvent
            Optional<MeleeHits.Swing> swing = hits.consume(HIM, body);        // the damage event, onPlayerMeleeAttack
            if (swing.isEmpty() || !hits.claimWindow(HIM, body)) { dealt.add(0.0); continue; }
            double scale = SpearCharge.scale(SpearCharge.Kind.JAB, swing.get().charge(), 0.0, RULE);
            dealt.add(HitDamage.dealt(IRON_JAB, scale, Crit.NO_CRIT));
        }
        return dealt;
    }

    @Test
    void aJabLandsTheFullFigureOnEveryBodyOnItsLine() {
        for (int bodies : new int[]{2, 3}) {
            long[] tick = {100};
            MeleeHits hits = new MeleeHits(() -> tick[0]);
            List<UUID> line = new ArrayList<>();
            for (int i = 0; i < bodies; i++) line.add(new UUID(1, i));
            assertEquals(java.util.Collections.nCopies(bodies, 15.0), jab(hits, line, 1.0), bodies + " bodies, a full bar");
            tick[0] += MeleeHits.WINDOW_TICKS;
            assertEquals(java.util.Collections.nCopies(bodies, 6.0), jab(hits, line, 0.5),
                    bodies + " bodies, half a bar: each 15 x (0.2 + 0.8 x 0.25), the same for every body");
        }
    }

    /**
     * K6: a jab followed AT ONCE by a charge landing on the same body. Our window (one claim per attacker per body per 10
     * ticks) refuses the charge's custom damage until it reopens; vanilla's token still lands. A body the jab did not touch
     * is not refused. (Vanilla's own contact memory does not refuse it: a jab never calls rememberStabbedEntity, READ, so
     * only our window stands between the two.)
     */
    @Test
    void aChargeLandingRightAfterAJabIsRefusedByTheWindowUntilItReopens() {
        long[] tick = {200};
        MeleeHits hits = new MeleeHits(() -> tick[0]);
        UUID body = new UUID(2, 1);
        UUID other = new UUID(2, 2);
        assertEquals(List.of(15.0), jab(hits, List.of(body), 1.0));
        for (int later = 1; later < MeleeHits.WINDOW_TICKS; later++) {
            tick[0] = 200 + later;
            hits.record(HIM, body, 0.1);
            assertTrue(hits.consume(HIM, body).isPresent());
            assertFalse(hits.claimWindow(HIM, body), "a charge " + later + " ticks after the jab: refused");
        }
        hits.record(HIM, other, 0.1);
        assertTrue(hits.consume(HIM, other).isPresent());
        assertTrue(hits.claimWindow(HIM, other), "a body the jab did not touch is not refused");
        tick[0] = 200 + MeleeHits.WINDOW_TICKS;
        hits.record(HIM, body, 0.1);
        assertTrue(hits.consume(HIM, body).isPresent());
        assertTrue(hits.claimWindow(HIM, body), "10 ticks after the jab the window reopens");
    }
}
