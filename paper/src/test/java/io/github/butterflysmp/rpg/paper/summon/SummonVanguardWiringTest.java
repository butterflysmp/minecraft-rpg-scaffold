package io.github.butterflysmp.rpg.paper.summon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE VANGUARD'S WIRING, read from the source (the goal and the body need a server). The Mini Golem Seeds brief's G1, G3,
 * G5, G6 and G8:
 * <ul>
 *   <li>G3: whom it fights is {@code SummonGuard.decide} on {@code SummonVanguard.guardView}, called as it is;</li>
 *   <li>G6: the melee is THE WOLF'S CALL, verbatim; the knock-up the existing {@code applyKnockback}, straight up, its
 *       strength the file's; a bolt is the shared {@code SummonBolt}, sending damage x fraction;</li>
 *   <li>it never {@code setTarget}s; it moves only by the pathfinder; the spawn wires it by kind and hands it the eye;</li>
 *   <li>G8: the removal hooks name no kind; a summon body never takes a vanilla target (kind-blind);</li>
 *   <li>G1: no code line in the summon code or the summon loader names a golem, a seed or this weapon.</li>
 * </ul>
 */
class SummonVanguardWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");
    private static final Path CORE = Path.of("..", "core", "src", "main", "java", "io", "github", "butterflysmp", "rpg",
            "core");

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
    void whomItFights_isTheGuardsDecision_calledAsItIs() throws IOException {
        String goal = flat(PAPER.resolve("summon/SummonVanguardGoal.java"));
        assertTrue(goal.contains("this.guardView = SummonVanguard.guardView(def);"));
        // RESTATED 2026-12-24 (the seat's amendment A1.1 to the Overgrown Totem's brief): the goal asks SummonVanguard.decide,
        // which asks the guard's decision as it is and returns it untouched for a vanguard with a bolt
        // (VanguardLeavesItsPostTest executes both, core). It was the guard's decision asked by the goal itself.
        assertTrue(goal.contains("SummonVanguard.decide(v, guardView, him, at, directed, current, stance, stanceTarget,"
                + " candidates(owner, directed), now)"));
        assertTrue(!goal.contains("SummonGuard.decide("), "one question, asked once");
        assertTrue(flat(CORE.resolve("summon/SummonVanguard.java")).contains("SummonGuard.Decision d = SummonGuard.decide(guardView,"
                + " him, at, directed, held, candidates, now); if (v.bolt().isPresent()) return d;"));
        assertTrue(!goal.contains("SummonSentry."), "not the sentry's any-hostile rule (BEN: 6. A)");
    }

    @Test
    void theMeleeIsTheWolfsCall_theKnockUpTheExistingCall_theBoltTheSharedOne() throws IOException {
        String goal = flat(PAPER.resolve("summon/SummonVanguardGoal.java"));
        assertTrue(flat(PAPER.resolve("summon/SummonGoal.java")).contains(WOLF_HIT), "control: the wolf makes it");
        assertTrue(goal.contains(WOLF_HIT), "the melee makes the same call");
        assertEquals(1, goal.split("applyDamageAs\\(", -1).length - 1, "and the goal makes no other damage call");
        assertTrue(goal.contains("BukkitCombatant.of(victim, ctx).handle().applyKnockback(UP, v.knockUp());"),
                "the knock-up: the existing call, its strength the file's");
        assertTrue(goal.contains("static final Vec3 UP = new Vec3(0, 1, 0);"), "straight up");
        assertTrue(goal.contains("ctx.log().info(SummonTrace.knockUp(summon, vec(body.getLocation()), victim.getUniqueId(), v.knockUp(), now));"),
                "one line per knock-up");
        assertTrue(goal.contains("SummonBolt.launch(ctx, summon, body, from, aim, v.boltSpeed(), v.boltLifetimeTicks(), v.boltTrail(),"
                + " v.shotVisual(), SummonVanguard.boltAmount(v, summon), SummonVanguard.boltAuthored(v, def));"));
        assertTrue(goal.contains("Vec3 from = SummonBolt.eye(body, scaledEye);"), "S1: from the scaled eye");
        assertTrue(!goal.contains("ProjectileFlight") && !goal.contains("primaryHit"), "no second launch; never an enchant hit");
    }

    @Test
    void itNeverTargets_movesByThePathfinder_andIsWiredByKind() throws IOException {
        String goal = flat(PAPER.resolve("summon/SummonVanguardGoal.java"));
        assertTrue(!goal.contains("setTarget("), "never a vanilla target");
        assertTrue(!goal.contains("setVelocity("), "it walks: no velocity of ours");
        assertTrue(goal.contains("body.getPathfinder().moveTo("), "control: it does move");
        String service = flat(PAPER.resolve("summon/SummonService.java"));
        assertTrue(service.contains("case SummonDefinition.Vanguard v -> Bukkit.getMobGoals().addGoal(body, 0,"
                + " new SummonVanguardGoal(ctx, feeds, placed[0], def, body, scaledEye[0]));"));
        assertEquals(2, service.split("setGravity\\(", -1).length - 1, "gravity stays on for it: two writes, the sentry's and the watcher's (RESTATED 2026-12-18, R2: 1 -> 2)");
        assertTrue(service.contains("if (def.kind() instanceof SummonDefinition.Sentry) mob.setGravity(false);")
                && service.contains("if (def.kind() instanceof SummonDefinition.Watcher) mob.setGravity(false);"), "neither write is the golem's");
    }

    @Test
    void theRemovalsAreKindBlind_andASummonNeverTakesAVanillaTarget() throws IOException {
        String removals = flat(PAPER.resolve("summon/SummonRemovals.java"));
        assertTrue(removals.contains("SummonRemoval"), "control: the file was read");
        assertTrue(!removals.contains("Vanguard") && !removals.contains("kind()"), "every removal is kind-blind");
        String listeners = flat(PAPER.resolve("listener/RpgListeners.java"));
        assertTrue(listeners.contains("public void onSummonTargets(org.bukkit.event.entity.EntityTargetEvent event) {"
                + " if (event.getTarget() != null && isSummon(event.getEntity())) event.setCancelled(true); }"));
        // G8, no souls from a summon's kill: the sentry's M7 wiring (SummonSentryWiringTest) covers any SUMMON-side hit;
        // the vanguard's hits are SUMMON-side by the same call, asserted above.
    }

    @Test
    void noSummonCodeNamesAGolemASeedOrThisWeapon() throws IOException {
        List<String> named = new ArrayList<>();
        int read = 0;
        for (Path root : List.of(PAPER.resolve("summon"), CORE.resolve("summon"))) {
            try (Stream<Path> files = Files.walk(root)) {
                for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                    read++;
                    for (String line : code(f)) {
                        String low = line.toLowerCase();
                        if (low.contains("golem") || low.contains("seeds") || low.contains("pumpkin")) {
                            named.add(f.getFileName() + ": " + line.trim());
                        }
                    }
                }
            }
        }
        for (String line : code(PAPER.resolve("content/SummonLoader.java"))) {
            String low = line.toLowerCase();
            if (low.contains("golem") || low.contains("seeds") || low.contains("pumpkin")) named.add("SummonLoader: " + line.trim());
        }
        assertEquals(List.of(), named);
        // 2026-12-01: ls paper/.../paper/summon/*.java | wc -l = 8; ls core/.../core/summon/*.java | wc -l = 14 (+ SummonDrops, ruling D).
        assertEquals(51, read, "control: the summon code was walked (RESTATED 2026-12-22, the Beehive amendment 1 (A2): 51, core summon + SummonEnd; RESTATED 2026-12-22, u7/be-bees: 50, paper summon 24, + SummonBees, SummonBeeGoal; RESTATED 2026-12-22, the Beehive: 48, core summon + SummonHive, paper summon 22, + SummonHives; RESTATED 2026-12-22, Blaze Train: 46, core summon + SummonTrain, paper summon 21, + SummonTrains; RESTATED 2026-12-21, Arcane Battery: 44, paper summon 20, + SummonBatteries; RESTATED 2026-12-21, Mark: 43, paper summon 19, + SummonMarks)");   // RESTATED 2026-12-20 (summon copies): 42, paper summon 18 (+ SummonItemIds). RESTATED 2026-12-19 (the Blaze Lantern polish): 41, core summon 24 (+ SummonFireball), paper summon 17. RESTATED 2026-12-19 (the Voidren set): 40, core summon 23 (+ SetSummon), paper summon 17 (+ ArmorSummonDriver). RESTATED 2026-12-19 (the dismiss): 38, core summon 22 (+ SummonDismiss), paper summon 16. RESTATED 2026-12-18 (R2): 37, core summon 21 (+ SummonWatcher), paper summon 16 (+ SummonWatcherGoal). RESTATED 2026-12-17 (the seat's brief "L"): 35, core summon 20 (+ RideHeadroom), paper summon 15. 2026-12-08 (Soul Bond): paper summon 15 (+ RideableWeapons), core 19 (+ SoulBond); 32 before. 2026-12-08 (summoner enchants): paper summon 14 (+ SummonEnchantItems), core 18 (+ SummonEnchants); 30 before. 2026-12-08: paper summon 13 (+ SummonBites, SummonLeaps, SummonRides, BiteSweep), core 17 (+ SummonBite, SummonLeap, SummonRide)
        assertTrue(Files.readString(Path.of("src", "main", "resources", "content", "summons", "mini_golem.yml"))
                .toLowerCase().contains("golem"), "control: the needle matches where the name IS (content)");
        assertTrue(Files.readString(Path.of("src", "main", "resources", "content", "weapons", "mini_golem_seeds.yml"))
                .toLowerCase().contains("seeds"), "control: and the narrowed 'seeds' needle too ('seed' hit seededAttack)");
    }
}
