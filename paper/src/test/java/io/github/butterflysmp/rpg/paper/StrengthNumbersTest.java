package io.github.butterflysmp.rpg.paper;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.MaxResolver;
import io.github.butterflysmp.rpg.core.combat.RegenResolver;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * STRENGTH'S SHIPPED NUMBERS (the seat's ST2, 2026-12-08), where mana's live, EXECUTED on the brief's grid.
 *
 * <p>BEN: "defaults to a 100 cap" / "It only regens if you haven't attacked for 5 seconds or more" / "it takes 5 seconds
 * to fully fill from 0". The pool below is built from {@code RpgPlugin}'s own constants and its own idle function; the
 * source check holds that the plugin's resolvers hand Strength exactly those constants.
 *
 * <p>Mutations, each run and reverted: {@code STRENGTH_PER_TICK} doubled reds
 * {@link #theBriefsGridOnTheShippedNumbers} (tick 150 reads 100); {@code idleTicksOf} returning {@code NO_IDLE} for
 * Strength reds it too (tick 100 reads 100).
 */
class StrengthNumbersTest {

    private final AtomicLong tick = new AtomicLong();
    private final UUID ben = UUID.randomUUID();

    @Test
    void theThreeNumbersAreBens() {
        assertEquals(100.0, RpgPlugin.STRENGTH_MAX, "the cap");
        assertEquals(100L, RpgPlugin.STRENGTH_IDLE_TICKS, "5 seconds idle");
        assertEquals(100L, RpgPlugin.STRENGTH_FILL_TICKS, "5 seconds to fill");
        assertEquals(1.0, RpgPlugin.STRENGTH_PER_TICK, "100 over 100 ticks");
    }

    @Test
    void onlyStrengthWaits() {
        assertEquals(100L, RpgPlugin.idleTicksOf(ResourceCost.STRENGTH));
        assertEquals(ResourcePool.NO_IDLE, RpgPlugin.idleTicksOf(ResourceCost.DEFAULT_RESOURCE));
        assertEquals(ResourcePool.NO_IDLE, RpgPlugin.idleTicksOf(ResourceCost.SOULS));
    }

    @Test
    void theBriefsGridOnTheShippedNumbers() {
        ResourcePool pool = new ResourcePool(tick::get, MaxResolver.fixed(RpgPlugin.STRENGTH_MAX),
                RegenResolver.fixed(RpgPlugin.STRENGTH_PER_TICK), RpgPlugin::idleTicksOf);
        tick.set(0);
        pool.setCurrent(ben, ResourceCost.STRENGTH, 0);
        assertEquals(0.0, at(pool, 100));
        assertEquals(50.0, at(pool, 150));
        assertEquals(100.0, at(pool, 200));
        assertEquals(100.0, at(pool, 260));
        // An attack at 150 that spends nothing: 50 until 250, then rising.
        tick.set(150);
        pool.restamp(ben, ResourceCost.STRENGTH);
        assertEquals(50.0, at(pool, 250));
        assertEquals(51.0, at(pool, 251));
    }

    /** The plugin's resolvers hand Strength the constants above, and the pool gets the idle function. */
    @Test
    void thePluginsResolversReadTheConstants() throws IOException {
        String p = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/RpgPlugin.java"))
                .replace("\r\n", "\n");
        assertTrue(p.contains(": ResourceCost.STRENGTH.equals(resourceId)\n                        ? STRENGTH_MAX\n"),
                "the max resolver's Strength branch");
        assertTrue(p.contains(": ResourceCost.STRENGTH.equals(resourceId)\n                        ? STRENGTH_PER_TICK\n"),
                "the regen resolver's Strength branch");
        assertTrue(p.contains("RpgPlugin::idleTicksOf);"), "the idle function handed to the pool");
    }

    private double at(ResourcePool pool, long t) {
        tick.set(t);
        return pool.current(ben, ResourceCost.STRENGTH);
    }
}
