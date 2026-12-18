package io.github.butterflysmp.rpg.paper.adapter;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * WHO THE WHISPER'S DRAG MOVES, AT THE SEAM CORE CANNOT SEE (the seat's brief R1, 2026-12-18). The rule is core's
 * {@code DragVictims} (DragVictimsTest, every victim kind); the facts it is asked are the snapshot's own readers
 * ({@code CombatSides.of}, {@code CombatSides.passive}); and the runner asks it of EVERY body on EVERY tick. Read from
 * SOURCE: the predicate's arguments are live entities. What only a server shows (a real wolf, villager or rider in the
 * cube) is UNGUARDABLE, NOT UNGUARDED here: the gate rows owe it.
 */
class VoidPullDragWiringTest {

    private static String code(String rel) throws IOException {
        return Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper").resolve(rel),
                StandardCharsets.UTF_8).replace("\r", "");
    }

    /** The ability path's drag asks DragVictims with the snapshot's own side and passivity. Mutation: the old predicate back. */
    @Test
    void theAbilityDragAsksDragVictimsWithTheSnapshotsReaders() throws IOException {
        String world = code("adapter/PaperCombatWorld.java");
        int at = world.indexOf("public void startDrag(");
        assertTrue(at > 0, "CONTROL: startDrag found");
        String body = world.substring(at, world.indexOf("\n    }\n", at));
        assertTrue(body.contains("ImplosionDrags.start(ctx, world, origin, shape,"), body);
        assertTrue(body.contains("io.github.butterflysmp.rpg.core.ability.effect.DragVictims.dragged(affects,"), body);
        assertTrue(body.contains("CombatSides.of(l, ctx.keys()), CombatSides.passive(l, ctx.keys())"), body);
        assertFalse(body.contains("instanceof Player"), "the pre-R1 predicate (every other non-player) is gone: " + body);
    }

    /**
     * EVERY TICK, NOT ONLY THE FIRST: the runner re-asks {@code allowed} of a body newly in the cube AND of every body it
     * already knows. Mutation: the known-body re-test dropped (a summon dragged once would stay dragged).
     */
    @Test
    void theRunnerReAsksEveryKnownBodyEveryTick() throws IOException {
        String drags = code("adapter/ImplosionDrags.java");
        assertTrue(drags.contains("if (e instanceof LivingEntity l && LiveTargets.isLive(l) && allowed.test(l)) bodies.put("),
                "a body newly in the cube");
        assertTrue(drags.contains("l.getWorld().equals(world) && allowed.test(l)) {"), "a body the drag already knows");
        assertTrue(drags.contains("if (ctx.work().take(id)) step(ctx, world, drag, allowed, source, sourceId, run);"),
                "the next tick is the same step, with the same predicate");
    }

    /**
     * THE COUNT IS DROPPED where the brief and the seat put it: on his quit (as Drumming Beat's streak), and by the
     * selftest's clear_state (the seat's ruling, 2026-12-18), which logs the sum it forgot. NOT on death or a world change
     * (SEAT PLACEHOLDER 2026-12-18): no other call. Mutation: either forget removed.
     */
    @Test
    void theCountIsForgottenOnQuitAndByClearStateAndNowhereElse() throws IOException {
        String listeners = code("listener/RpgListeners.java");
        int quit = listeners.indexOf("adapters.behaviourHits().drums().forget(event.getPlayer().getUniqueId());\n"
                + "        // And his Whisper of the Void arrow count");
        assertTrue(quit > 0, "beside the quit's drum forget");
        assertEquals(1, count(listeners, "shotCounts().forget("), "the quit, and no other listener");
        String drivers = code("selftest/SelfTestDrivers.java");
        assertTrue(drivers.contains("int voidShots = adapters.behaviourHits().shotCounts().total(id);\n"
                + "        adapters.behaviourHits().shotCounts().forget(id);"));
        assertTrue(drivers.contains(" + \" voidshots=\" + voidShots);"), "logged on the STAGE clear_state line");
    }

    private static int count(String hay, String needle) {
        return hay.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    /**
     * THE PHAGE'S OWN PATH IS UNTOUCHED (the seat's ruling, 2026-12-18): MobBlaster starts its drag with its OWN predicate,
     * MobHostility.hostileTo, never DragVictims. Mutation: MobBlaster routed through DragVictims.
     */
    @Test
    void thePhagesDragKeepsItsOwnPredicate() throws IOException {
        String blaster = code("health/MobBlaster.java");
        assertTrue(blaster.contains("ImplosionDrags.start(adapters, world, vec(at), shape, l -> !l.getUniqueId().equals(phageId)"));
        assertTrue(blaster.contains("&& MobHostility.hostileTo(io.github.butterflysmp.rpg.paper.adapter.CombatSides.of(l, adapters.keys()),"));
        assertFalse(blaster.contains("DragVictims"), "the Phage's blast never asks the ability path's rule");
    }
}
