package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.paper.content.VisualDefinition;
import io.github.butterflysmp.rpg.paper.content.VisualLoader;
import io.github.butterflysmp.rpg.paper.content.VisualSpec;
import org.bukkit.Particle;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L3, L5, L6 and L8 (the seat's brief, 2026-12-08). The rules are core's ({@code SummonLeapTest}); the flight and the
 * goal's branch need a server, so they are pinned by source scans anchored on whole statements, each found exactly once.
 */
class SummonLeapWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> lines(String... path) throws IOException {
        return Files.readAllLines(PAPER.resolve(Path.of("", path)), StandardCharsets.UTF_8).stream().map(String::trim)
                .toList();
    }

    private static int at(List<String> l, String exact) {
        int found = -1;
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).equals(exact)) {
                assertEquals(-1, found, "once: " + exact);
                found = i;
            }
        }
        assertTrue(found >= 0, "present: " + exact);
        return found;
    }

    @Test
    void theFlightIsHeld_everyTick_onTheWolfsEntityScheduler_andNeverWritesTheVertical() throws IOException {
        List<String> l = lines("summon", "SummonLeaps.java");
        int clock = at(l, "ctx.summons().launched(id, now);");
        int stop = at(l, "body.getPathfinder().stopPathfinding();");
        int launch = at(l, "body.setVelocity(new Vector(v.x(), v.y(), v.z()));");
        at(l, "Vec3 v = SummonLeap.launchVelocity(yaw, speed, leap.launchUp());");
        int visual = at(l, "new PaperCombatWorld(body.getWorld(), ctx).present(from, leap.visual());");
        int line = at(l, "ctx.log().info(SummonTrace.leap(summon, from, ridden, yaw, travel, ticks, speed, now));");
        int task = at(l, "RepeatingTask.start(new EntityTaskTarget(body, ctx.scheduler(), ctx.log()), 1, \"summon-leap\",");
        int held = at(l, "Vec3 held = SummonLeap.heldVelocity(yaw, speed, body.getVelocity().getY());");
        at(l, "body.setVelocity(new Vector(held.x(), held.y(), held.z()));");
        // F3 (the seat's ruling 4, 2026-12-08): the end rule is core's Flight, one per launch, asked each run
        int flight = at(l, "SummonLeap.Flight flight = new SummonLeap.Flight(ticks);   // F3: the rule is core's; this holds its state");
        int removed = at(l, "if (!ctx.summons().owns(id)) return false;   // removed: no longer ours");
        int asked = at(l, "Optional<SummonLeap.End> end = flight.run(body.isOnGround());   // F1: landed only after it left the ground");
        assertTrue(line < flight && flight < task && task < removed && removed < asked && asked < held,
                "the flight is made at the launch; each run asks REMOVED first, then core, then holds");
        for (String s : l) {
            if (s.startsWith("*") || s.startsWith("/*") || s.startsWith("//")) continue;
            assertFalse(s.contains("n[0]") || s.contains("isOnGround() &&") || s.contains("&& body.isOnGround()"),
                    "F3: no run counter and no ground rule of paper's own: " + s);
        }
        at(l, "SummonLeap.End[] ended = {SummonLeap.End.REMOVED};");
        int landed = at(l, "ctx.summons().landed(id);");
        at(l, "ctx.log().info(SummonTrace.leapEnd(summon, at, travelled, ended[0], org.bukkit.Bukkit.getCurrentTick()));");
        assertTrue(clock < stop && stop < launch && launch < visual && visual < line && line < task && task < held
                && held < landed, "clock, path stopped, launch, visual, line, then the every-tick task and its one stop");
        for (String s : l) {
            if (s.startsWith("*") || s.startsWith("/*") || s.startsWith("//")) continue;
            assertFalse(s.contains("applyDamage") || s.contains("setFallDistance"),
                    "no damage (L6), and the fall stays vanilla (fork 10): " + s);
        }
    }

    @Test
    void theGoalNeitherPathsNorBitesInFlight_andLeapsOnItsOwnBeforeItPaths() throws IOException {
        List<String> g = lines("summon", "SummonGoal.java");
        int published = at(g, "ctx.summons().setCurrent(body.getUniqueId(), current);   // R3: the probe reads OUR target");
        int flight = at(g, "if (ctx.summons().inFlight(body.getUniqueId())) return;   // L5: in a leap's flight it neither paths nor bites");
        int leap = at(g, "if (def.leap().isPresent() && leapAt(def.leap().get(), victim, now)) return;   // L5: pathing stopped at the launch");
        int path = at(g, "body.getPathfinder().moveTo(victim, SPEED);");
        assertTrue(published < flight && flight < leap && leap < path, "after decide, before any path or bite");
        at(g, "java.util.OptionalDouble travel = SummonLeap.autoTravel(leap, false, d, to.y() - at.y(),");
        int own = at(g, "if (SummonLeap.mayLaunch(body.isOnGround(), ctx.summons().leapRemaining(id, now, leap.cooldownTicks()),");
        // W1 (2026-12-17): the wolf's OWN leap keeps the clock: the three-argument form, never the saddle's
        assertEquals("ctx.summons().inFlight(id)).isPresent()) return false;", g.get(own + 1));
        at(g, "SummonLeaps.launch(ctx, summon, leap, body, SummonBite.yawToward(at, to), travel.getAsDouble(), false, now);");
    }

    /**
     * RESTATED 2026-12-17 (was {@code theLeapsVisualLoads_aDustPuffAndNoSound}, which asserted one step and no sound,
     * SEAT PLACEHOLDER 2026-12-08). W3, Ben: "Add a sound for the jump. The current bite": the dust puff, unchanged, then
     * ONE sound step, the growl the bite played until this date, at the bite's 1.0 and 1.0.
     *
     * <p>RESTATED 2026-12-19 (was {@code theLeapsVisualLoads_aDustPuffThenTheBitesOldGrowl}). Ben: "small change,
     * remove the sound from the bone whistle jump": the growl step is removed, the dust puff is unchanged, and the
     * loaded visual has NO sound step. It plays at every leap, ridden or the wolf's own, so both are silent.
     */
    @Test
    void theLeapsVisualLoads_aDustPuffAndNoSound() {
        Logger quiet = Logger.getLogger("SummonLeapWiringTest-v-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        var visuals = new VisualLoader(quiet).loadAll(Path.of("src", "main", "resources", "content", "visuals").toFile());
        VisualDefinition leap = visuals.find("bone_whistle_leap").orElseThrow();
        assertEquals(1, leap.steps().size(), "the dust alone (a growl followed it from 2026-12-17 to 2026-12-19)");
        assertEquals(0, leap.steps().stream().filter(s -> s instanceof VisualSpec.Sound).count(),
                "Ben, 2026-12-19: no sound step on the jump: " + leap.steps());
        VisualSpec.Particles p = (VisualSpec.Particles) leap.steps().get(0);
        assertEquals(Particle.DUST, p.particle());
        assertEquals(10, p.count());
        assertEquals(0.35, p.spread());
        assertEquals(0.0, p.speed());
        assertTrue(visuals.find("no_such_leap_visual").isEmpty(), "control: the registry can say no");
    }
}
