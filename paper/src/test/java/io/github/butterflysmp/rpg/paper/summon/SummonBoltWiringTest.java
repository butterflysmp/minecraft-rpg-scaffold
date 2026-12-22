package io.github.butterflysmp.rpg.paper.summon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S1 (the Mini Golem Seeds brief, 2026-12-01), read from the source: NO BOLT OF A SUMMON LEAVES FROM AN EYE HEIGHT OTHER
 * THAN THE SCALED ONE. The arithmetic is {@code SummonEyeHeightTest} (core); this pins where it is wired:
 * <ul>
 *   <li>the spawn reads the body's eye height BEFORE it sets the scale (READ: the constructor's, unscaled) and takes it
 *       through {@code def.eyeHeight}, and hands it to the goal;</li>
 *   <li>a bolt's origin is {@code SummonBolt.eye} (feet + that height), and no summon code reads
 *       {@code getEyeLocation()}, whose height is the server's cache, unscaled in the body's first tick (READ).</li>
 * </ul>
 */
class SummonBoltWiringTest {

    private static final Path SUMMON = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "summon");

    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    @Test
    void theSpawn_readsTheUnscaledEye_beforeTheScale_andHandsItOn() throws IOException {
        String service = flat(SUMMON.resolve("SummonService.java"));
        int eye = service.indexOf("scaledEye[0] = def.eyeHeight(mob.getEyeHeight());");
        int scale = service.indexOf("mob.getAttribute(Attribute.SCALE)");
        assertTrue(eye >= 0, "the eye is read through def.eyeHeight");
        assertTrue(scale >= 0, "control: the scale is set in the same consumer");
        assertTrue(eye < scale, "read BEFORE the scale is set: " + eye + " < " + scale);
        assertTrue(service.contains("new SummonSentryGoal(ctx, placed[0], s, body, scaledEye[0])"), "the sentry is handed it");
    }

    @Test
    void everyBoltLeavesFromTheScaledEye_neverTheCachedOne() throws IOException {
        assertTrue(flat(SUMMON.resolve("SummonBolt.java")).contains("return new Vec3(feet.getX(), feet.getY() + scaledEye, feet.getZ());"));
        String sentry = flat(SUMMON.resolve("SummonSentryGoal.java"));
        assertTrue(sentry.contains("Vec3 from = SummonBolt.eye(body, scaledEye);"), "the sentry's shot origin");
        int read = 0;
        try (var files = Files.list(SUMMON)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                read++;
                assertTrue(!flat(f).contains("body.getEyeLocation()"), f.getFileName() + " reads a body's cached eye");
            }
        }
        assertEquals(24, read, "control: the summon code was walked (ls paper/.../summon/*.java | wc -l = 24, RESTATED 2026-12-22, u7/be-bees: + SummonBees, SummonBeeGoal; 22: RESTATED 2026-12-22, the Beehive: + SummonHives; 21: RESTATED 2026-12-22, Blaze Train: + SummonTrains; 20: RESTATED 2026-12-21, Arcane Battery: + SummonBatteries; 19: RESTATED 2026-12-21, Mark: + SummonMarks; 18: RESTATED 2026-12-20, summon copies: + SummonItemIds; 17: RESTATED 2026-12-19, the Voidren set: + ArmorSummonDriver; 16: RESTATED 2026-12-18, R2: + SummonWatcherGoal; 15: 2026-12-08: + RideableWeapons (Soul Bond); 14: 2026-12-08: + SummonEnchantItems; 13 before: 2026-12-08: + SummonBites, SummonLeaps, SummonRides, BiteSweep)");
        assertTrue(flat(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "summon", "SummonService.java"))
                .contains("player.getEyeLocation()"), "control: the needle's form matches where such a call IS (his ray, direct)");
    }
}
