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
 * THE BLAZE TRAIN'S WIRING (the seat's brief of 2026-12-22, X4 to X9). The paper half needs a server, so it is a
 * SOURCE-TEXT PIN on whole trimmed statements, as {@code SaddleFireballWiringTest}: the click's hook, the loop's dash, the
 * touch's one hit, and every end through the one door ({@code SummonTrains.end}). What only a boot can show (the speed the
 * body really flies, the touches in a world) is listed in the PR, not pretended here.
 */
class BlazeTrainWiringTest {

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

    private static long code(List<String> l, String token) {
        return l.stream().filter(s -> !s.startsWith("*") && !s.startsWith("/*") && !s.startsWith("//"))
                .filter(s -> s.contains(token)).count();
    }

    @Test
    void x5_x6_theLoop_asksTheRunFirst_andADashReplacesHisSteering() throws IOException {
        List<String> l = lines("summon", "SummonRides.java");
        int ask = at(l, "Optional<Vec3> dash = train(id, him, body, ride);");
        assertEquals("if (dash.isPresent()) {", l.get(ask + 1));
        assertEquals("Vec3 d = RideHeadroom.applies(ride) ? headroom(him, id, dash.get(), guard) : dash.get();", l.get(ask + 2));
        assertEquals("body.setVelocity(new Vector(d.x(), d.y(), d.z()));", l.get(ask + 3));
        assertEquals("return true;", l.get(ask + 4), "a dash tick writes the dash and nothing of his keys");
        int vel = at(l, "SummonRide.rideVelocity(ctx.summons().inFlight(id), yaw, r.get().input(), ride,");
        assertTrue(ask < vel, "before his steering");
        int helper = at(l, "private Optional<Vec3> train(UUID id, Player him, Mob body, SummonDefinition.Ride ride) {");
        assertEquals("if (ride.train().isEmpty()) return Optional.empty();", l.get(helper + 1), "a ride with no train: as before");
    }

    @Test
    void x4_theClick_isAskedBeforeTheFireball() throws IOException {
        List<String> s = lines("summon", "SummonService.java");
        int train = at(s, "if (rides.train(player, body.get())) return Optional.empty();   // X4 (2026-12-22): a ridden blaze cast with Blaze Train: the click IS the train");
        int fireball = at(s, "if (rides.fireball(player, body.get())) return Optional.empty();   // B5: a ridden sentry's click IS its fireball: no ray, order or cost");
        assertEquals(train + 1, fireball);
        List<String> l = lines("summon", "SummonRides.java");
        assertEquals(1, code(l, "case PASS, NOT_CARRIED -> false;"), "X4: neither consumes; the fireball answers next");
        int start = at(l, "case START -> {");
        assertEquals("SummonTrain.Run started = SummonTrain.start(now, train.get());", l.get(start + 1));
        assertEquals("ctx.summons().trainStarted(id, started);", l.get(start + 2), "X4: the clock from the click");
    }

    @Test
    void x7_eachTouch_isTheOneSummonHit_atTheTrainsPrice() throws IOException {
        List<String> t = lines("summon", "SummonTrains.java");
        assertEquals(1, code(t, "SummonTrain.touched("), "core decides who");
        assertEquals(1, code(t, "double amount = SummonTrain.damage(summon);"), "core prices it");
        assertEquals(1, code(t, "SummonBolt.hit(ctx, summon, body.getUniqueId(), victim, amount, summon.enchants().train());"),
                "the one summon hit (Mark, the damage, its line)");
        assertEquals(0, code(t, "applyDamage"), "never a second damage path");
        int moved = at(t, "ctx.summons().trainMoved(body.getUniqueId(), run.moved(at, touched.stream().map(Combatant::id).toList()));");
        int hit = at(t, "double sent = SummonBolt.hit(ctx, summon, body.getUniqueId(), victim, amount, summon.enchants().train());");
        assertTrue(moved < hit, "X7: struck is stored before any hit, so a hit that ends the run cannot strike twice");
    }

    @Test
    void x9_everyEnd_goesThroughTheOneDoor() throws IOException {
        List<String> l = lines("summon", "SummonRides.java");
        int reason = at(l, "SummonRide.Dismount reason = ctx.summons().takeEjecting(rider).orElseGet(() -> SummonRide.vanilla(him.isSneaking()));");
        // RESTATED 2026-12-22 (the seat's amendment 1, A2): the tick is read once and the ended run kept, for the dash's stop; it
        // read SummonTrains.end(ctx, vehicle.getUniqueId(), "dismount:" + reason.token(), Bukkit.getCurrentTick()); on reason + 1.
        assertEquals("long tick = Bukkit.getCurrentTick();", l.get(reason + 1));
        assertEquals("SummonTrains.end(ctx, vehicle.getUniqueId(), \"dismount:\" + reason.token(), tick);   // X9",
                l.get(reason + 3), "X9: his dismount, of any kind, ends it with its reason");
        assertEquals("() -> SummonTrains.end(ctx, id, \"ride-ended\", Bukkit.getCurrentTick()));   // X9: the loop's stop ends a run",
                l.get(at(l, "() -> SummonTrains.end(ctx, id, \"ride-ended\", Bukkit.getCurrentTick()));   // X9: the loop's stop ends a run")));
        List<String> t = lines("summon", "SummonTrains.java");
        int done = at(t, "if (phase == SummonTrain.Phase.DONE) {");
        assertEquals("if (run.dashBegun()) touch(ctx, summon, body, train, run, at, now);", t.get(done + 1), "the last segment first");
        assertEquals("end(ctx, id, \"complete\", now);", t.get(done + 2));
        assertEquals(1, code(t, "ctx.summons().trainEnded("), "the one door's one store call");
        int all = 0;
        for (String f : List.of("SummonRides.java", "SummonService.java", "SummonSentryGoal.java", "SummonBolt.java")) {
            all += (int) code(lines("summon", f), "trainEnded(");
        }
        assertEquals(0, all, "no other door");
    }

    /** A1 (the seat's amendment 1, 2026-12-22): every removal ends its running train ONCE, with its own cause, before the eject. */
    @Test
    void a1_everyRemoval_endsItsRunningTrain_once_beforeTheEject() throws IOException {
        List<String> r = lines("summon", "SummonRemovals.java");
        // RESTATED 2026-12-22 (the Beehive amendment 1, A2): discard is one list of steps, every step run; the order is unchanged.
        int clear = at(r, "new SummonEnd.Step(\"stats\", () -> ctx.stats().clear(s.body())),");
        assertEquals("new SummonEnd.Step(\"train\", () -> SummonTrains.removed(ctx, s, why, Bukkit.getCurrentTick())),   // A1: its running train ends here, once, before the eject",
                r.get(clear + 1), "in discard, which every removal (remove, removeAllOf, removeAll, a recast's replace) goes through");
        assertTrue(r.get(clear + 2).startsWith("new SummonEnd.Step(\"eject\", () -> { if (body != null) SummonRides.eject("), "then the eject, whose dismount finds no run");
        assertEquals(1, code(r, "SummonTrains.removed("), "once");
        List<String> t = lines("summon", "SummonTrains.java");
        int take = at(t, "Optional<SummonTrain.Run> run = ctx.summons().takeDroppedTrain(s.body());");
        assertEquals("if (!SummonTrain.writesOnRemoval(run, now)) return;", t.get(take + 1), "core decides which ends write");
        assertEquals("ctx.log().info(SummonTrace.trainEnd(s, run.get().last(), cause.token(), run.get().struck().size(), now));",
                t.get(take + 2), "one line, the removal's own cause");
        assertEquals(1, code(t, "takeDroppedTrain("), "the one take");
    }

    /** A2: a dismount mid-DASH zeroes the whole velocity; any other keeps its y. */
    @Test
    void a2_aDismountMidDash_stopsTheBlazeDead() throws IOException {
        List<String> l = lines("summon", "SummonRides.java");
        int dead = at(l, "boolean dead = SummonTrain.stopsDead(ended, tick);");
        assertEquals("vehicle.setVelocity(new Vector(0, dead ? 0.0 : v.getY(), 0));", l.get(dead + 1));
        assertTrue(at(l, "Optional<SummonTrain.Run> ended =") < dead, "the run the dismount ended");
    }
}
