package io.github.butterflysmp.rpg.paper.weapon;

import org.bukkit.entity.LivingEntity;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * W4 (the seat's brief, 2026-12-11): A CLAIMED HIT INSIDE VANILLA'S OWN WINDOW STILL SHOWS. Vanilla gives such a hit no
 * flash (READ: {@code LivingEntity.hurtServer} broadcasts the damage event only on a fresh hit, offsets 355-459), so the
 * claimed hit plays the hurt animation itself, once, as an ability hit does ({@code BukkitCombatant}'s
 * {@code playHurtAnimation(0f)}). Outside vanilla's window, vanilla flashes and this adds nothing.
 *
 * <p>A proxy victim that answers the two window reads and records the animation; any other call throws, so the helper
 * cannot touch more of the entity than this test says.
 */
class MeleeFlashTest {

    private final List<Float> flashes = new ArrayList<>();

    private LivingEntity victim(int noDamageTicks, int maximumNoDamageTicks) {
        return (LivingEntity) Proxy.newProxyInstance(LivingEntity.class.getClassLoader(), new Class<?>[]{LivingEntity.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getNoDamageTicks" -> noDamageTicks;
                    case "getMaximumNoDamageTicks" -> maximumNoDamageTicks;
                    case "playHurtAnimation" -> {
                        flashes.add((Float) a[0]);
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    /** B's claimed hit 3 ticks after A's fresh one: vanilla's counter reads 17 of 20, inside, so it flashes, once. */
    @Test
    void aClaimedHitInsideVanillasWindowFlashesOnce() {
        assertTrue(MeleeFlash.showInsideVanillaWindow(victim(17, 20)));
        assertEquals(List.of(0f), flashes, "one hurt animation, at yaw 0, as an ability hit plays it");
        // Mutation (W4): drop the playHurtAnimation call -> no flash recorded -> reddens.
    }

    /** A fresh hit (the counter at or below half): vanilla flashes it itself, so nothing is added. */
    @Test
    void aClaimedHitOutsideVanillasWindowAddsNoFlash() {
        assertFalse(MeleeFlash.showInsideVanillaWindow(victim(0, 20)));
        assertFalse(MeleeFlash.showInsideVanillaWindow(victim(10, 20)));
        assertEquals(List.of(), flashes, "vanilla's own flash is the only one");
    }
}
