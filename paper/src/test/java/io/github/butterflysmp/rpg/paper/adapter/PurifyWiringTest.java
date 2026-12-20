package io.github.butterflysmp.rpg.paper.adapter;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Update 6, piece three (2026-12-20): Purify's CLEANSE, {@code BukkitCombatant.cleanse}. It reads and writes a live
 * entity (its potion effects, its fire ticks), which no unit test here can build, so these rows are SOURCE PINS.
 *
 * <p><b>WHAT A SOURCE PIN CANNOT SEE:</b> it proves each line is written inside the method; it cannot see a guard placed
 * IN FRONT of a line (an {@code if (false)}, an early return) that stops it running. The parts that can be driven are
 * driven elsewhere: {@code PurifyEndsStatusTest} (Rooted, Freeze, Soaked ended and released), core's {@code PurifyTest}
 * (who is reached, and the heals). Only a running server shows the cleanse itself, in its {@code PURIFY cleanse} line.
 */
class PurifyWiringTest {

    private static String cleanseBody() throws IOException {
        String src = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "adapter", "BukkitCombatant.java"));
        int start = src.indexOf("@Override public void cleanse(UUID casterId) {");
        assertTrue(start >= 0, "the cleanse is where this test looks");
        int end = src.indexOf("@Override public void applyKnockback(", start);
        assertTrue(end > start, "and ends before the knockback");
        return src.substring(start, end);
    }

    /** Every harm Ben named is ended there, the vanilla ones by the server's own category, never a hand-written list. */
    @Test
    void theCleanseEndsEveryHarmBenNamed() throws IOException {
        String body = cleanseBody();
        for (String line : List.of(
                "ctx.scheduler().onEntity(entity, () -> {",
                "ctx.scorch().forget(id);",
                "new EntityScorchSink(entity, ctx).clearFlame();",
                "WitherPotion.forgetAndStrip(ctx.wither(), entity);",
                "if (ctx.freeze().end(id)) removed.add(\"freeze\");",
                "if (ctx.immobilize().end(id)) removed.add(\"rooted\");",
                "if (ctx.soaked().end(id)) removed.add(\"soaked\");",
                "if (effect.getType().getEffectCategory() != PotionEffectType.Category.HARMFUL) continue;",
                "entity.removePotionEffect(effect.getType());",
                "entity.setFireTicks(0);",
                "ctx.log().info(\"PURIFY cleanse player=\"")) {
            assertEquals(1, body.split(java.util.regex.Pattern.quote(line), -1).length - 1, line);
        }
        assertTrue(!body.contains("PotionEffectType.POISON") && !body.contains("PotionEffectType.SLOWNESS"),
                "no hand-written list of effects");
    }
}
