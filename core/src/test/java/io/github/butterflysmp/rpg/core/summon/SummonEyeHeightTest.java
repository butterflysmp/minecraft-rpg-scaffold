package io.github.butterflysmp.rpg.core.summon;

import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * S1 (the Mini Golem Seeds brief, 2026-12-01): NO BOLT OF A SUMMON LEAVES FROM AN EYE HEIGHT OTHER THAN THE SCALED ONE.
 *
 * <p>READ (javap, the pinned 26.1.2 build 74 server jar): {@code LivingEntity.tick()} runs {@code Entity.tick}, then
 * {@code aiStep} (the goals), and only at its END {@code refreshDirtyAttributes}, whose {@code onAttributeUpdated(SCALE)}
 * is the one call to {@code refreshDimensions}. So in the body's first tick the goal reads the eye height the CONSTRUCTOR
 * cached, unscaled; and {@code CraftLivingEntity.getEyeHeight(boolean)} only returns that same cached value. The boot of
 * {@code 6c024c70} read it: the first bolt from y 204.03 (202.50 + the Blaze's unscaled eye), the rest from 203.26.
 *
 * <p>So the spawn reads the body's eye height ONCE, before it sets the scale (the constructor's, unscaled), and every bolt
 * leaves from feet + {@link SummonDefinition#eyeHeight}: that eye x the declared scale, never the cache.
 */
class SummonEyeHeightTest {

    /** The Blaze's eye as the server holds it: a float (1.53f, the constructor's), widened to a double, as javap shows. */
    private static final double BLAZE_EYE = (double) 1.53f;

    private static SummonDefinition withScale(OptionalDouble scale) {
        return new SummonDefinition("s", "blaze", "n", 160, 30, scale, SummonSentryTest.sentry());
    }

    private static String y2(double y) {
        return String.format(Locale.ROOT, "%.2f", y);
    }

    @Test
    void theBolt_leavesFromTheScaledEye_asTheBootsLaterShotsRead() {
        double eye = withScale(OptionalDouble.of(0.5)).eyeHeight(BLAZE_EYE);
        assertEquals(BLAZE_EYE * 0.5, eye, 0.0);
        // The boot of 6c024c70: feet at 202.50; the later shots read at=... 203.26, the first 204.03. Executed here.
        assertEquals("203.26", y2(202.50 + eye), "the scaled eye: every shot, the first included");
        assertEquals("204.03", y2(202.50 + BLAZE_EYE), "control: the unscaled eye IS the first shot's defect");
    }

    @Test
    void noScaleDeclared_isTheBodysOwnEye() {
        assertEquals(BLAZE_EYE, withScale(OptionalDouble.empty()).eyeHeight(BLAZE_EYE), 0.0);
        assertEquals(BLAZE_EYE * 2.0, withScale(OptionalDouble.of(2.0)).eyeHeight(BLAZE_EYE), 0.0);
    }
}
