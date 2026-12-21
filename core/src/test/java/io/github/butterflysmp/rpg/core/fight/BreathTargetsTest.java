package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The dragon's breath touches players only (update 7, 2026-12-21; Ben: "Players only"). Each entry is a kind name; a
 * player is any entry starting "player".
 *
 * <p><b>WHAT NO TEST HERE CAN REACH: the cause.</b> The Mage was healed because vanilla's Instant Damage heals an undead
 * mob (READ, javap, the 26.3 server jar: {@code HealOrHarmMobEffect.applyInstantaneousEffect} calls
 * {@code LivingEntity.heal(..., RegainReason.MAGIC)} when the effect's harm flag equals the target's
 * {@code isInvertedHealAndHarm}), and {@code RpgListeners.healTrackedMob} reroutes that heal into his store. That needs a
 * server; no pure seam reaches it. What the update's gate must witness: the Mage's health never rising while a breath
 * cloud lies on him.
 */
class BreathTargetsTest {

    private static boolean player(String kind) {
        return kind.startsWith("player");
    }

    @Test
    void everyEntryThatIsNotAPlayerIsDroppedInOrder() {
        List<String> affected = List.of("WITHER_SKELETON", "player-a", "ENDERMAN", "ZOMBIE", "player-b", "WOLF");
        assertEquals(List.of("WITHER_SKELETON", "ENDERMAN", "ZOMBIE", "WOLF"),
                BreathTargets.dropped(affected, BreathTargetsTest::player));
    }

    @Test
    void playersAloneDropNothing_andNoneGiveNone() {
        assertTrue(BreathTargets.dropped(List.of("player-a", "player-b"), BreathTargetsTest::player).isEmpty());
        assertTrue(BreathTargets.dropped(List.<String>of(), BreathTargetsTest::player).isEmpty());
    }

    @Test
    void theMageAloneIsDropped_andTheListAskedAboutIsNotChanged() {
        List<String> affected = new ArrayList<>(List.of("WITHER_SKELETON"));
        assertEquals(List.of("WITHER_SKELETON"), BreathTargets.dropped(affected, BreathTargetsTest::player));
        assertEquals(List.of("WITHER_SKELETON"), affected, "the decision changes nothing; the listener removes");
    }
}
