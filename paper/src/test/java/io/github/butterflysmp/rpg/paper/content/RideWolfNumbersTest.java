package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WOLF'S REWORK, ITS NUMBERS (the seat's brief "THE RIDEABLE BONE WHISTLE WOLF AND ITS REWORK", PR 1, N3; Ben,
 * 2026-12-08). Read through the REAL loaders on the shipped files, never a copy of their numbers:
 * <ul>
 *   <li>Ben: "Increase the health from 100 -> 160", "Increase the damage from 20 -> 23", the size "B sounds good" (scale
 *       1.6, the seat's ruling 11), the bite "2s" (attack_cadence_ticks 40, the bite's one cooldown, ridden or not).</li>
 *   <li>Ben: "I want to change the element of the Bone Whistle to Kinetic". The whistle stays a weapon with no wielder's
 *       hit (ruling K): both its triggers are summon casts, so Kinetic Tremors does not roll on it.</li>
 * </ul>
 *
 * <p><b>THE SIZE, EXECUTED with the server's float arithmetic</b> (READ, the 26.3 server jar: {@code LivingEntity.getScale}
 * is {@code (float)} of the SCALE attribute; {@code EntityDimensions.scale(f)} multiplies the float width, height and eye
 * by it; {@code EntityAttachments.scale} multiplies each attachment by {@code (double) f}; {@code NodeEvaluator.prepare}
 * sizes the pathfinder's mob as {@code floor(bbWidth + 1)} by {@code floor(bbHeight + 1)}). The wolf is
 * {@code sized(0.6f, 0.85f)} with its passenger attachment at y 0.81875 (READ, {@code EntityType}'s wolf entry; the
 * account {@code docs/accounts/rideable-summons-reads.md}, A3 and G1).
 */
class RideWolfNumbersTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private final List<String> warnings = new ArrayList<>();

    private Logger log() {
        Logger log = Logger.getLogger("RideWolfNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private SummonDefinition wolf() {
        SummonRegistry shipped = new SummonLoader(log(), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(CONTENT.resolve("summons").toFile());
        assertEquals(List.of(), warnings, "the shipped summons load clean");
        return shipped.find("bone_whistle_wolf").orElseThrow();
    }

    private WeaponDefinition whistle() {
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): + overgrown_golem, the summon the totem names
        WeaponRegistry weapons = new WeaponLoader(log(), Set.of("bone_whistle_wolf", "blaze_lantern_blaze", "mini_golem", "voidren_eye_guardian", "beehive_hive", "overgrown_golem")::contains)
                .loadAll(CONTENT.resolve("weapons").toFile());
        assertEquals(List.of(), warnings, "the shipped weapons load clean");
        return weapons.find("bone_whistle").orElseThrow();
    }

    @Test
    void theShippedWolfCarriesBensNumbers() {
        assertEquals(new SummonDefinition("bone_whistle_wolf", "wolf", "{owner}'s Wolf", 160, 23, OptionalDouble.of(1.6),
                        new SummonDefinition.Guard(8, 30, 72, 48, 40, 100,
                        java.util.Optional.of(new SummonDefinition.Bite(3.0, 120, 1.0, "bone_whistle_bite")),
                        // RESTATED 2026-12-17: distance 10.0, BEN "10 blocks" (was 7.0, SEAT PLACEHOLDER 2026-12-08)
                        java.util.Optional.of(new SummonDefinition.Leap(10.0, 0.5, 5.0, 8.0, 1.5, 1.5, 60, "bone_whistle_leap")),
                        java.util.Optional.of(new SummonDefinition.Ride(7.0, 1.0, 60, false)))),   // BEN 2026-12-15: cannot be knocked off
                wolf(), "Ben's 160, 23, B (1.6) and 2s (40); the guard's other numbers unchanged");
    }

    @Test
    void theShippedWhistleIsKineticAndStillHasNoWieldersHit() {
        WeaponDefinition w = whistle();
        assertEquals("kinetic", w.element(), "Ben, 2026-12-08: Kinetic");
        assertFalse(w.hasWielderHit(), "ruling K: both triggers are summon casts, so its hits are its summon's");
        // RESTATED 2026-12-21 (the Summoner lore piece): the description carries no number now; the wolf's 160 and 23 are
        // the tooltip's stat lines, worked out from its summon file (SummonerLoreTest). Was ["Summons a wolf: 160 health,
        // 23 damage", "(x gear score / 100). Recast to replace it."], "the right-click's numbers are the wolf's".
        assertEquals(List.of("Summons a wolf that fights beside you."),
                w.trigger("right_click").orElseThrow().ability().description(), "the right-click's words, no numbers");
    }

    /** N3's EXECUTED size: at Ben's B the wolf is under one block wide, so the pathfinder still sizes it ONE wide. */
    @Test
    void atScaleOnePointSixTheWolfIsUnderOneBlockWideAndTwoNodesHigh() {
        float f = (float) wolf().scale().getAsDouble();
        float width = 0.6f * f;
        float height = 0.85f * f;
        double seat = 0.81875 * (double) f;
        assertEquals("0.96000004", Float.toString(width), "the width, 0.6f x 1.6f");
        assertTrue(width < 1.0f, "under one block wide");
        assertEquals(1, (int) Math.floor(width + 1.0f), "NodeEvaluator's entityWidth (and entityDepth): ONE");
        assertEquals("1.36", Float.toString(height), "the height, 0.85f x 1.6f");
        assertEquals(2, (int) Math.floor(height + 1.0f), "NodeEvaluator's entityHeight: TWO (today's wolf: 1)");
        assertEquals("1.310000019520521", Double.toString(seat), "the passenger attachment's y above its feet");
        assertEquals(1, (int) Math.floor(0.85f + 1.0f), "control: the unscaled wolf is one node high");
    }
}
