package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.combat.QuiverSize;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE PLAYER'S QUIVER: its BASE, its seed, a spend and a set. Its refill and its clamp are {@code QuiverRefillTest}'s.
 *
 * <p>RESTATED 2026-12-23 (u8/e-bow-refill; Ben: "Bows no longer reload."). Three rows pinned the player's reload and went
 * with it: that it completed by time at the one read, its verdicts, and a quit settling it in full. A fourth pinned the
 * clamp at the next WRITE, which Ben has ruled out: "The quiver never holds more than its size."
 */
class PlayerQuiverTest {

    /** Q4: Ben's "24 arrows", one constant, resolved through QuiverSize with its ".5s round up". */
    @Test
    void theCapacityIsTheBaseThroughQuiverSize() {
        assertEquals(24, QuiverSize.PLAYER_BASE);
        assertEquals(24, PlayerQuiver.BASE);
        assertEquals(24, PlayerQuiver.capacity(0, 0));
        assertEquals(30, PlayerQuiver.capacity(6, 0));
        assertEquals(36, PlayerQuiver.capacity(12, 0));
        assertEquals(42, PlayerQuiver.capacity(18, 0));
        assertEquals(31, PlayerQuiver.capacity(0, 30), "24 x 1.3 = 31.2, half-up 31");
        assertEquals(45, PlayerQuiver.capacity(6, 50), "(24 + 6) x 1.5 = 45: percent after flat");
    }

    /** Q6: a join's seed is UNCLAMPED; a negative reads 0. */
    @Test
    void aSeedIsNotClamped() {
        assertEquals(99, PlayerQuiver.of(99).count());
        assertEquals(0, PlayerQuiver.of(-3).count());
        assertEquals(0, PlayerQuiver.of(99).credit());
    }

    /** B1: there is no reload in it: nothing it can be asked or told names one. */
    @Test
    void itHasNoReload() {
        List<String> methods = Arrays.stream(PlayerQuiver.class.getDeclaredMethods()).map(m -> m.getName().toLowerCase()).toList();
        assertTrue(methods.contains("spend"), "the control: its methods were read");
        assertTrue(methods.stream().noneMatch(m -> m.contains("reload") || m.contains("pending") || m.contains("settle")), methods.toString());
    }

    /** B5: a spend takes what it spends and clamps nothing (it used to clamp to the capacity): the refill pass does that. */
    @Test
    void aSpendTakesItsRoundsAndNoMore() {
        assertEquals(39, PlayerQuiver.of(40).spend(1).count());
        assertEquals(38, PlayerQuiver.of(40).spend(2).count());
        assertEquals(0, PlayerQuiver.of(1).spend(3).count(), "never below 0");
        assertTrue(PlayerQuiver.of(1).spend(1).isEmpty());
        assertFalse(PlayerQuiver.of(1).isEmpty());
    }

    /** Q12: /rpg rounds with a bow sets the count, clamped to his capacity once that is ready. */
    @Test
    void aSetIsClampedToHisCapacity() {
        OptionalInt capacity = OptionalInt.of(24);
        assertEquals(12, PlayerQuiver.of(0).set(12, capacity).count());
        assertEquals(24, PlayerQuiver.of(0).set(99, capacity).count());
        assertEquals(0, PlayerQuiver.of(5).set(-1, capacity).count());
        assertEquals(0, PlayerQuiver.of(5).set(-1, OptionalInt.empty()).count());
    }
}
