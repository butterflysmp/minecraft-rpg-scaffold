package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T4'S PAPER HALF (the Ranger rework, PR C, 2026-12-05): the force reaches the executor. No unit test here can build a
 * {@code Player}, so the path from the release to {@code executeFan} is pinned from SOURCE, comments stripped. That is
 * UNGUARDABLE, NOT UNGUARDED, beyond these lines: the gate's partial-draw row reads the hit on a server. The arithmetic
 * once the force arrives is {@code BowEngineFanTest}'s (core).
 */
class BowEngineWiringTest {

    private static String code(String file) throws IOException {
        Path source = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "weapon", file);
        String raw = Files.readString(source);
        String code = raw.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
        assertTrue(code.length() < raw.length(), "comment stripping removed nothing in " + file);
        return code;
    }

    @Test
    void theReleaseDecidesOnTheBowsOwnDrawAndFiresAtItsForce() throws IOException {
        String draw = code("PlumeDraw.java");
        // RESTATED 2026-12-24 (u8/l-gunslinger): the held ticks are counted at his rate of fire; was "decide(ticksHeldFor, ".
        assertTrue(draw.contains("DrawRelease.decide(RapidFire.counted(ticksHeldFor, rate), weapon.get().drawTicks(),"),
                "decided on the bow's N");
        assertTrue(draw.contains("cap(weapon.get(), player), weapon.get().chargeFan());"), "and its own charge_fan");
        assertTrue(draw.contains("fire(player, weapon.get(), decided);"), "what was decided is what fires (N6 logs it first)");
        assertTrue(draw.contains("release(player, CHARGED_INPUT, DrawFan.offsetsFor(shot.arrows()), shot.force());"),
                "the shot's force is what is released");
        assertTrue(draw.contains("cooldowns, cadence, force);"), "and handed to WeaponFire");
    }

    @Test
    void weaponFireHandsTheForceToTheExecutor() throws IOException {
        String fire = code("WeaponFire.java");
        assertTrue(fire.contains("else executor.executeFan(toRun, yawOffsets, pressTick, force);"), fire.length() + "");
        assertTrue(fire.contains("yawOffsets, null, force, null);"), "attemptFan passes its force through (and no slingshot plan)");
    }
}
