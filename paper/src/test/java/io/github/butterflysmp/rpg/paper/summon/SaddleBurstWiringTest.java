package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonSentry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SADDLE'S BURST ON THE SERVER SIDE (the seat's brief "K", K1 to K9, amendments 1 and 2, 2026-12-17). The decisions
 * are core's ({@code SummonSaddleBurstTest}); the wiring needs a server, so it is pinned the way the saddle's bite is
 * ({@code SummonRideWiringTest}): SOURCE-TEXT PINS on whole trimmed statements, each found exactly once, and their order.
 * The shipped file's numbers are EXECUTED through the real loader.
 */
class SaddleBurstWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");
    private static final Path SUMMONS = Path.of("src", "main", "resources", "content", "summons");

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

    /** Code lines (not comments) containing {@code token}. */
    private static long code(List<String> l, String token) {
        return l.stream().filter(s -> !s.startsWith("*") && !s.startsWith("/*") && !s.startsWith("//"))
                .filter(s -> s.contains(token)).count();
    }

    private static SummonDefinition shippedBlaze() {
        return new SummonLoader(Logger.getLogger("SaddleBurstWiringTest"), Set.of("wolf", "blaze", "iron_golem", "guardian")::contains)
                .loadAll(SUMMONS.toFile()).find("blaze_lantern_blaze").orElseThrow();
    }

    // ---- K1: the hook ----

    /**
     * K1 and amendment 1: ridden, the click is the burst, BEFORE the ray and the charge, and so before the one line that
     * stores an order ({@code store().direct}), which the burst's return never reaches. The wolf's bite is asked first and
     * is unchanged; a body it answers for never reaches the burst.
     */
    @Test
    void k1_inTheSaddleASentrysClickIsTheBurst_beforeTheRayTheChargeAndTheOrder() throws IOException {
        List<String> s = lines("summon", "SummonService.java");
        int body = at(s, "Optional<UUID> body = store().bodyOf(player.getUniqueId(), weapon.id());");
        int bite = at(s, "if (rides.bite(player, body.get())) return Optional.empty();   // R10: in the saddle the click IS the bite: no ray, order or cost");
        int burst = at(s, "if (rides.burst(player, body.get())) return Optional.empty();   // K1: a ridden sentry's click IS its burst: no ray, order or cost");
        int ray = at(s, "org.bukkit.util.RayTraceResult hit = player.getWorld().rayTrace(eye, eye.getDirection(), spec.reach(),");
        int charge = s.subList(ray, s.size()).indexOf("CastResult charged = charge.get();") + ray;   // the direct's own charge
        assertTrue(charge > ray, "present after the ray: the direct's charge");
        int order = at(s, "if (charged instanceof CastResult.Success) store().direct(body.get(), target.getUniqueId());");
        assertEquals(bite + 1, burst, "K1: beside the bite's hook");
        assertTrue(body < bite && burst < ray && ray < charge && charge < order, "K1: before the ray, the charge and the order");
        assertEquals(1, code(s, "store().direct("), "amendment 1: the ONE order write, which a saddle click never reaches");
    }

    /** K1: only a ridden SENTRY that can be ridden answers; the wolf (a guard) falls through to its bite, as before. */
    @Test
    void k1_theBurstAnswersOnlyForThisBody_aSentryWithARide() throws IOException {
        List<String> l = lines("summon", "SummonRides.java");
        int head = at(l, "public boolean burst(Player him, UUID id) {");
        assertEquals("Optional<SummonStore.Riding> r = ctx.summons().riding(him.getUniqueId());", l.get(head + 1));
        assertEquals("if (r.isEmpty() || !r.get().body().equals(id)) return false;", l.get(head + 2), "not riding this body: the Mark");
        int kind = at(l, ".filter(k -> k instanceof SummonDefinition.Sentry s && s.ride().isPresent())");
        assertEquals("if (sentry.isEmpty()) return false;", l.get(kind + 2), "not a ridable sentry: the Mark (or, for the wolf, its bite)");
    }

    // ---- K3, K4: the clock ----

    @Test
    void k3_k4_onTheClockOneRefusedLineAndTheClickIsConsumed_elseTheClockStartsBeforeTheFirstBolt() throws IOException {
        List<String> l = lines("summon", "SummonRides.java");
        int remaining = at(l, "long remaining = ctx.summons().burstRemaining(id, now, sentry.get().burstEveryTicks());");
        int refused = at(l, "ctx.log().info(SummonTrace.burstRefused(summon.get(), vec(body.getLocation()), remaining, now));");
        assertEquals("if (remaining > 0) {", l.get(refused - 1));
        assertEquals("return true;", l.get(refused + 1), "K4: consumed, no Mark");
        int began = at(l, "ctx.summons().burstBegan(id, now);   // K3: the ONE clock, started before the first bolt");
        int first = at(l, "if (ticks.get(k) == 0) saddleShot(him, body, summon.get(), sentry.get(), serial, n, now);");
        assertTrue(remaining < refused && refused < began && began < first);
        assertEquals(0, code(l, "sendMessage("), "K4: no chat line");
    }

    /** K3: the goal reads the store's ONE clock and writes it only when a burst of its own began. */
    @Test
    void k3_theGoalReadsAndWritesTheStoresClock_andKeepsNoClockOfItsOwn() throws IOException {
        List<String> l = lines("summon", "SummonSentryGoal.java");
        int read = at(l, "long lastStart = ctx.summons().lastBurst(body.getUniqueId());   // K3: the ONE clock, either kind's last start");
        int step = at(l, "SummonSentry.BurstStep step = SummonSentry.burst(def, burst, lastStart, d.target(), heldInSight, now);");
        int write = at(l, "if (step.lastStart() != lastStart) ctx.summons().burstBegan(body.getUniqueId(), step.lastStart());   // K3: a goal burst began");
        int shoot = at(l, "shoot(owner, victim, step.fire().get(), step.lastStart(), now);");
        assertTrue(read < step && step < write && write < shoot);
        assertEquals(0, code(l, "private long lastStart"), "no private clock");
        assertEquals(1, code(l, "lastStart = "), "the one local, read from the store");
    }

    // ---- K2, K5: each bolt ----

    @Test
    void k2_k5_eachLaterBoltIsOnTheBodysSchedulerAndFiresOnlyWhileTheRideStands_alongHisLookAtItsTick() throws IOException {
        List<String> l = lines("summon", "SummonRides.java");
        at(l, "else ctx.scheduler().onEntityLater(body, () -> saddleShot(him, body, summon.get(), sentry.get(), serial, n, now),");
        int head = at(l, "int n, long burst) {");
        int stands = at(l, "if (!SummonRide.rideStands(ctx.summons().riding(him.getUniqueId()), body.getUniqueId(), serial, body.isValid(),");
        assertEquals(head + 1, stands, "K5: the first thing each bolt does");
        assertEquals("body.getPassengers().contains(him))) return;   // K5: off, ejected, a new ride, or the body ended", l.get(stands + 1));
        int look = at(l, "Location look = him.getLocation();");
        int aim = at(l, "Vec3 aim = SummonSentry.saddleAim(from, look.getYaw(), look.getPitch(), sentry.range());");
        int line = at(l, "ctx.log().info(SummonTrace.saddleShot(summon, from, n, sentry.shots(), burst, look.getYaw(), look.getPitch(), aim,");
        int launch = at(l, "SummonBolt.saddle(ctx, summon, body, from, aim, sentry.boltSpeed(), sentry.boltLifetimeTicks(), sentry.boltTrail(),");
        assertEquals("sentry.shotVisual(), summon.damage(), summon.authoredDamage());", l.get(launch + 1),
                "K2: the goal's own damage and authored figure");
        assertTrue(stands < look && look < aim && aim < line && line < launch);
    }

    // ---- K6, the seat's ruling: the saddle's bolt spares, the goal's does not ----

    @Test
    void k6_aSaddlesBoltStopsOnAPassiveBodyAndDealsNothing_aGoalsBoltIsUnchanged() throws IOException {
        List<String> b = lines("summon", "SummonBolt.java");
        int goal = at(b, "return fly(ctx, summon, body, from, aim, speed, lifetimeTicks, trail, shotVisual, amount, authored, false);   // K6: a goal's bolt, never spared");
        int saddle = at(b, "return fly(ctx, summon, body, from, aim, speed, lifetimeTicks, trail, shotVisual, amount, authored, true);   // K6: from the saddle");
        int none = at(b, "if (struck == null) return;");
        int spare = at(b, "if (SummonBite.boltSpares(fromSaddle, struck.state().passive(), struck.id())) {   // K6: spent, and nothing dealt");
        int line = at(b, "ctx.log().info(SummonTrace.boltSpared(summon, vec(Bukkit.getEntity(bodyId)), struck.id(), Bukkit.getCurrentTick()));");
        int damage = at(b, "struck.handle().applyDamageAs(MobHostility.Side.SUMMON, amount,");
        assertEquals(spare + 1, line);
        assertEquals("return;", b.get(line + 1), "spared: no damage, no element, no hit line");
        assertTrue(goal < saddle && none < spare && spare < damage, "the spare is asked before the one damage call");
        assertEquals(1, code(b, "applyDamageAs("), "and there is one damage call");
        // The GOAL's bolts are UNCHANGED: both goals still call the never-spared entry with their old arguments.
        List<String> sentry = lines("summon", "SummonSentryGoal.java");
        at(sentry, "SummonBolt.launch(ctx, summon, body, from, aim, def.boltSpeed(), def.boltLifetimeTicks(), def.boltTrail(),");
        assertEquals(0, code(sentry, "SummonBolt.saddle("), "the goal never fires a saddle's bolt");
        assertEquals(0, code(lines("summon", "SummonVanguardGoal.java"), "SummonBolt.saddle("));
        assertEquals(1, code(lines("summon", "SummonRides.java"), "SummonBolt.saddle("), "the saddle's one bolt");
    }

    // ---- the shipped file, EXECUTED ----

    @Test
    void theShippedBlazesSaddleBurst_isThreeBoltsAt0_4_8_every50_overItsRange() {
        SummonDefinition.Sentry s = shippedBlaze().sentry();
        assertEquals(List.of(0L, 4L, 8L), SummonSentry.saddleShotTicks(s), "executed on the shipped file");
        assertEquals(50, s.burstEveryTicks(), "BEN: 2.5 s, one clock ridden or not");
        assertEquals(24.0, s.range(), 0.0, "how far out each bolt is aimed");
        assertTrue(s.ride().isPresent(), "a sentry that can be ridden, so the click is its burst");
    }

    /**
     * READ AND REPORT 2, EXECUTED (S-1): what one saddle bolt sends, through the goal's own figure
     * ({@code Summon.cast(...).damage()}, which both the goal's shot and the saddle's pass as the amount). The gate stages
     * 120; 500 is {@code GearScore.HARD_CAP}, the most any score can be; Empower III (15) is the most the summon's damage
     * enchant adds. These price a TARGET: no saddle bolt reaches a player (K6's READ).
     */
    @Test
    void readAndReport2_theSaddleBoltsDamage_executedAtTheScoresAGateMeets() {
        SummonDefinition blaze = shippedBlaze();
        UUID him = new UUID(12, 1), body = new UUID(12, 2);
        assertEquals(30.0, SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, 100, "fire").damage(), 0.0);
        assertEquals(36.0, SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, 120, "fire").damage(), 0.0);
        assertEquals(150.0, SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, GearScore.HARD_CAP, "fire").damage(), 0.0);
        assertEquals(172.5, SummonStore.Summon.cast(him, "blaze_lantern", body, blaze, GearScore.HARD_CAP, "fire",
                new SummonEnchants.AtCast(15.0, 0.0, 0.0)).damage(), 0.0, "the worst: score 500 and Empower III");
    }

    // ---- K9: the weapon's text ----

    @Test
    void k9_theLanternsMarkSaysWhatItDoesInTheSaddle() throws IOException {
        String yml = Files.readString(Path.of("src", "main", "resources", "content", "weapons", "blaze_lantern.yml"));
        assertTrue(yml.contains("      - \"While riding it: your blaze fires its burst where you look.\"   # SEAT PLACEHOLDER 2026-12-17 (K9)"),
                "K9");
        assertTrue(yml.contains("  - \"Something small and bright keeps watch inside.\"   # SEAT PLACEHOLDER 2026-12-01"),
                "control: its flavor is untouched");
    }
}
