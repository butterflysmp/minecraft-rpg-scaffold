package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.paper.listener.RpgListeners;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WATCHER'S WIRING, read from the source (the goal, the beam and the body need a server). The seat's brief R2 and its
 * rulings on R2's STOP, 2026-12-18:
 * <ul>
 *   <li>the goal only GATHERS: the pick and the push are core's ({@code SummonWatcher}), each called from HIM;</li>
 *   <li>the beam's hit is the wolf's call verbatim, and the existing {@code SUMMON hit} line follows it;</li>
 *   <li>the push is the existing {@code applyKnockback}, and the boss exemption is the one reader R1's amendment 1 made;</li>
 *   <li>the spawn chooses its goal by KIND, sets it silent by the FILE, and never names a guardian;</li>
 *   <li>THORNS (the seat's rule (a)): cancelled at LOWEST, by the cause and the summon tag, never the entity type.</li>
 * </ul>
 * UNGUARDABLE, NOT UNGUARDED, here: that Bukkit raises the thorns event with the Eye as damager, and that a zombie punching
 * the Eye takes nothing, are facts of a running server (READ from the jar; owed as a gate row).
 */
class SummonWatcherWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");
    private static final Path CORE = Path.of("..", "core", "src", "main", "java", "io", "github", "butterflysmp", "rpg",
            "core");

    /** The file's CODE: comment lines dropped, and a trailing {@code //} comment cut off its line. */
    private static List<String> code(Path file) throws IOException {
        return Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
    }

    private static String flat(Path file) throws IOException {
        return String.join(" ", code(file)).replaceAll("\\s+", " ");
    }

    // RESTATED 2026-12-21 (Mark, update 7): every summon hit sends `sent`, Mark's price of its amount (SummonMarks.sent),
    // which is that amount itself on every hit Mark does not touch. It was summon.damage() here.
    private static final String WOLF_HIT = "applyDamageAs(MobHostility.Side.SUMMON, sent, summon.owner(),"
            + " CritState.NORMAL, DefenseRule.APPLIES, summon.element(), HitAccrual.weapon())";

    @Test
    void theGoalGathers_andCoreDecides_fromHim() throws IOException {
        String goal = flat(PAPER.resolve("summon/SummonWatcherGoal.java"));
        assertTrue(goal.contains("SummonWatcher.pick(def, him, candidates(owner), now)"), "the pick, from his position");
        assertTrue(goal.contains("SummonWatcher.push(def, him, vec(victim.getLocation()), immovable(victim))"),
                "the push, away from HIM");
        assertTrue(goal.contains("SummonWatcher.fires(def, lastBeam, pick.isPresent(), now)"), "the cadence is core's");
        assertTrue(goal.contains("Vec3 him = vec(owner.getLocation());"), "him is his feet");
        assertFalse(goal.contains("setTarget("), "never a vanilla target");
        assertFalse(goal.contains("getPathfinder("), "never the pathfinder: it flies by our velocity");
    }

    @Test
    void theBeamsHit_isTheWolfsCall_thenTheHitLine_thenThePush() throws IOException {
        String goal = flat(PAPER.resolve("summon/SummonWatcherGoal.java"));
        assertTrue(goal.contains(WOLF_HIT), "the wolf's call, verbatim");
        assertEquals(1, goal.split("applyDamageAs\\(", -1).length - 1, "one damage call");
        int hit = goal.indexOf(WOLF_HIT);
        int line = goal.indexOf("SummonTrace.hit(summon, feet, victim.getUniqueId(), summon.authoredDamage(), sent, summon.element(), now)");
        int push = goal.indexOf("handle().applyKnockback(p, p.length())");
        int pushLine = goal.indexOf("SummonTrace.push(summon, feet, victim.getUniqueId(), push, now)");
        int beamLine = goal.indexOf("SummonTrace.beam(summon, feet, victim.getUniqueId(), pick.why(), pick.distHim(), now)");
        assertTrue(beamLine >= 0 && beamLine < hit && hit < line && line < push && push < pushLine,
                "beam line, hit, hit line, push, push line: " + beamLine + " " + hit + " " + line + " " + push + " " + pushLine);
        assertTrue(goal.contains("return CombatSides.immovable(victim, ctx.keys());"),
                "the boss exemption is R1 amendment 1's one reader, no second mechanism");
    }

    @Test
    void theSpawn_choosesTheGoalByKind_silentByTheFile_gravityOff() throws IOException {
        String service = flat(PAPER.resolve("summon/SummonService.java"));
        assertTrue(service.contains("case SummonDefinition.Watcher w -> Bukkit.getMobGoals().addGoal(body, 0, new SummonWatcherGoal("));
        assertTrue(service.contains("if (def.silent()) mob.setSilent(true);"), "silent by the file's key");
        assertEquals(1, service.split("setSilent\\(", -1).length - 1, "one silent write");
        assertTrue(service.contains("Bukkit.getMobGoals().removeAllGoals(mob);"),
                "every vanilla goal removed: a guardian's laser (Guardian$GuardianAttackGoal) is one, READ");
        assertTrue(service.contains("if (def.kind() instanceof SummonDefinition.Watcher) mob.setGravity(false);"));
    }

    /** M1's rule for this kind: no code line in the summon code or the summon loader names a guardian, the Eye or Voidren. */
    @Test
    void noSummonCodeNamesAGuardianOrThisWeapon() throws IOException {
        List<Path> roots = List.of(PAPER.resolve("summon"), CORE.resolve("summon"));
        List<String> named = new ArrayList<>();
        int read = 0;
        for (Path root : roots) {
            try (Stream<Path> files = Files.walk(root)) {
                for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                    read++;
                    for (String line : code(f)) {
                        String low = line.toLowerCase();
                        if (low.contains("guardian") || low.contains("voidren")) named.add(f.getFileName() + ": " + line.trim());
                    }
                }
            }
        }
        for (String line : code(PAPER.resolve("content/SummonLoader.java"))) {
            String low = line.toLowerCase();
            if (low.contains("guardian") || low.contains("voidren")) named.add("SummonLoader.java: " + line.trim());
        }
        assertEquals(List.of(), named);
        assertEquals(51, read, "control: the summon code was walked (RESTATED 2026-12-22, the Beehive amendment 1 (A2): 51, core summon + SummonEnd; RESTATED 2026-12-22, u7/be-bees: 50, paper summon 24, + SummonBees, SummonBeeGoal; RESTATED 2026-12-22, the Beehive: 48, core summon + SummonHive, paper summon 22, + SummonHives; RESTATED 2026-12-22, Blaze Train: 46, core summon + SummonTrain, paper summon 21, + SummonTrains; RESTATED 2026-12-21, Arcane Battery: 44, paper summon 20, + SummonBatteries; RESTATED 2026-12-21, Mark: 43, paper summon 19, + SummonMarks) (42: core summon 24, paper summon 18, RESTATED 2026-12-20, summon copies: + SummonItemIds; 41: core summon 24, paper summon 17, RESTATED 2026-12-19, the Blaze Lantern polish: + SummonFireball; 40, core summon 23, RESTATED 2026-12-19, the Voidren set: + SetSummon, + ArmorSummonDriver; 38, core summon 22, paper summon 16, 2026-12-19; was 37, core 21, 2026-12-18)");
        assertTrue(Files.readString(Path.of("src", "main", "resources", "content", "summons", "voidren_eye_guardian.yml"))
                .contains("entity: guardian"), "control: the needle matches where the name IS (content)");
    }

    /** THORNS: the handler's annotation and its source; the rule itself is {@code SummonWorldDamageTest}'s. */
    @Test
    void aSummonsThorns_isCancelledAtLowest_byTheCauseAndTheTag() throws Exception {
        var m = RpgListeners.class.getDeclaredMethod("onSummonDealtThorns", EntityDamageByEntityEvent.class);
        EventHandler h = m.getAnnotation(EventHandler.class);
        assertEquals(EventPriority.LOWEST, h.priority(), "before every pricing handler, and before the reroute (HIGH)");
        assertTrue(h.ignoreCancelled());
        String ls = flat(PAPER.resolve("listener/RpgListeners.java"));
        String handler = "public void onSummonDealtThorns(EntityDamageByEntityEvent event) { if"
                + " (io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.refusesDealt(event.getCause(),"
                + " isSummon(event.getDamager()))) { event.setCancelled(true); } }";
        assertTrue(ls.contains(handler), "the whole handler: the cause and the summon tag, never the entity type");
        assertFalse(handler.contains("Guardian"), "CONTROL on the needle: the pinned handler names no type");
        String rule = flat(PAPER.resolve("summon/SummonWorldDamage.java"));
        assertTrue(rule.contains("return damagerIsSummon && cause == DamageCause.THORNS;"), "the rule, whole");
        var reroute = RpgListeners.class.getDeclaredMethod("onEnvironmentalDamage", org.bukkit.event.entity.EntityDamageEvent.class);
        assertEquals(EventPriority.HIGH, reroute.getAnnotation(EventHandler.class).priority(), "CONTROL: the reroute is HIGH");
        assertTrue(reroute.getAnnotation(EventHandler.class).ignoreCancelled(), "CONTROL: and skips a cancelled event");
    }
}
