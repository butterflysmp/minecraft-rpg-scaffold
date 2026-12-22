package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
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
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * B3, B4, B6 and B7 (the seat's brief, 2026-12-08). The decision is core's ({@code SummonBiteTest}); the paper halves
 * need a server, so they are pinned by source scans anchored on whole statements, each with a control that the scan
 * reads the file it names.
 */
class SummonBiteWiringTest {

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
    void theGoalDispatchesCoresVerdict_andTheBiteGoesToTheOnePlaceABiteLands() throws IOException {
        List<String> g = lines("summon", "SummonGoal.java");
        int act = at(g, "switch (SummonBite.goalAct(def, distance, REACH, now, lastAttackTick, biteRemaining)) {");
        int bite = at(g, "case BITE -> SummonBites.bite(ctx, summon, def.bite().orElseThrow(), body, scaledEye,");
        at(g, "SummonBite.yawToward(vec(body), vec(victim)), victim.getUniqueId(), false, now);");   // A1: aimed at its target
        int hit = at(g, "case HIT -> {");
        assertTrue(act < bite && bite < hit, "the bite is a case of the verdict");
        at(g, "long biteRemaining = ctx.summons().biteRemaining(body.getUniqueId(), now, def.attackCadenceTicks());");
    }

    @Test
    void eachBodyBittenTakesTheGoalsOwnHit_afterOneBiteLine_andTheClockStartsFirst() throws IOException {
        List<String> b = lines("summon", "SummonBites.java");
        int clock = at(b, "ctx.summons().bit(body.getUniqueId(), now);");
        // W4 (the seat's amendment 2, 2026-12-08): the wolf's FEET, its scaled eye and the yaw, for the level judgement
        int who = at(b, "List<Combatant> bitten = SummonBite.bitten(bite, at, scaledEye, yaw,");
        at(b, "world.combatantsNear(aim.origin(), bite.reach() + QUERY_PAD), body.getUniqueId(), aimedAt,");
        at(b, "world::lineOfSightClear);");   // A1: the caller's aimed id, passed through
        at(b, "Vec3 at = new Vec3(feet.getX(), feet.getY(), feet.getZ());");   // `at` is the feet
        at(b, "double yaw, UUID aimedAt, boolean ridden, long now) {");
        int visual = at(b, "world.present(SummonBite.front(aim, bite), bite.visual());");
        int line = at(b, "ctx.log().info(SummonTrace.bite(summon, at, ridden, yaw, bitten.size(), now));");
        int loop = at(b, "for (Combatant victim : bitten) {");
        // RESTATED 2026-12-21 (Mark, update 7): the bite sends Mark's price of summon.damage() (SummonMarks.sent), the
        // stored damage itself on every bite Mark does not touch, and its line reads what was sent.
        int mark = at(b, "double sent = SummonMarks.sent(ctx, summon, body.getUniqueId(), victim.id(), summon.damage(), at, now);");
        assertTrue(loop < mark, "priced inside the loop");
        int hit = at(b, "victim.handle().applyDamageAs(MobHostility.Side.SUMMON, sent, summon.owner(), CritState.NORMAL,");
        assertTrue(mark < hit, "priced, then sent");
        at(b, "DefenseRule.APPLIES, summon.element(), HitAccrual.weapon());");
        int hitLine = at(b, "ctx.log().info(SummonTrace.hit(summon, at, victim.id(), summon.authoredDamage(), sent, summon.element(), now));");
        assertTrue(clock < who && who < visual && visual < line && line < loop && loop < hit && hit < hitLine,
                "clock, who, visual, ONE bite line, then each hit and its line");
        for (String s : b) {
            if (s.startsWith("*") || s.startsWith("/*") || s.startsWith("//")) continue;   // the javadoc names primaryHit
            assertFalse(s.contains("SweepShare") || s.contains("primaryHit") || s.contains("* 0.5"),
                    "full damage to each, never a wielder's hit: " + s);
        }
        List<String> g = lines("summon", "SummonGoal.java");
        assertTrue(g.contains("BukkitCombatant.of(victim, ctx).handle().applyDamageAs(MobHostility.Side.SUMMON, sent,"),   // RESTATED 2026-12-21 (Mark): sent, Mark's price
                "control: the goal's single hit is the call the bite copies");
        assertTrue(g.contains("summon.owner(), CritState.NORMAL, DefenseRule.APPLIES, summon.element(), HitAccrual.weapon());"));
    }

    @Test
    void everyShippedBiteNamesAShippedVisual() {
        Logger log = Logger.getLogger("SummonBiteWiringTest");
        var summons = new SummonLoader(log, Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(Path.of("src", "main", "resources", "content", "summons").toFile());
        Logger quiet = Logger.getLogger("SummonBiteWiringTest-v-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        var visuals = new VisualLoader(quiet).loadAll(Path.of("src", "main", "resources", "content", "visuals").toFile());
        int bites = 0;
        for (String id : List.of("bone_whistle_wolf", "blaze_lantern_blaze", "mini_golem")) {
            SummonDefinition d = summons.find(id).orElseThrow();
            if (d.bite().isEmpty()) continue;
            bites++;
            assertTrue(visuals.find(d.bite().get().visual()).isPresent(), id + "'s bite visual loads");
        }
        assertEquals(1, bites, "the wolf's alone");
        // B7, SEAT PLACEHOLDER 2026-12-08: one vanilla sweep particle. Until 2026-12-12 it had no sound; from then to
        // 2026-12-17 a growl followed the particle (Ben: "Add a noise to the bone whistle bite attack"); since 2026-12-17
        // the sound is the evoker fangs' (W4, a SEAT PLACEHOLDER; BoneWhistleBiteSoundTest holds the key).
        VisualDefinition bite = visuals.find("bone_whistle_bite").orElseThrow();
        assertEquals(2, bite.steps().size(), "the particle, then one sound (one step and no sound until 2026-12-12)");
        VisualSpec.Particles p = (VisualSpec.Particles) bite.steps().get(0);
        assertEquals(Particle.SWEEP_ATTACK, p.particle());
        assertEquals(1, p.count());
        assertEquals(0.0, p.spread());
        assertEquals(0.0, p.speed());
        assertTrue(visuals.find("no_such_bite_visual").isEmpty(), "control: the registry can say no");
    }
}
