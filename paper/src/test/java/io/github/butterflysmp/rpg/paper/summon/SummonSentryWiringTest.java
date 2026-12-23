package io.github.butterflysmp.rpg.paper.summon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SENTRY'S WIRING, read from the source (the goal, the bolt and the body need a server). The Blaze Lantern brief's M1,
 * M4, M6 and M7, and addendum 1:
 * <ul>
 *   <li>M6: the bolt's hit is the WOLF'S CALL, verbatim; it flies as SUMMON, so the souls rule's {@code inSummonBlow}
 *       (marked in {@code applyNow} for an explicit SUMMON side) covers its kill exactly as the wolf's (M7);</li>
 *   <li>M4 and addendum 1: never {@code setTarget}, never the pathfinder; gravity off and the scale at spawn;</li>
 *   <li>M2: the goal is chosen by the KIND, the guard's being the wolf's {@link SummonGoal}, as before;</li>
 *   <li>M7: the cast path takes no class (a mage may use it: no player can choose the summoner class), and the removal
 *       hooks name no kind (owner death, quit and world change remove a sentry as they remove a guard);</li>
 *   <li>M1: no code line in the summon code or the summon loader names a blaze, a lantern or this weapon.</li>
 * </ul>
 */
class SummonSentryWiringTest {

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

    /** The code joined and every run of whitespace made one space, so a call wrapped across lines reads as one. */
    private static String flat(Path file) throws IOException {
        return String.join(" ", code(file)).replaceAll("\\s+", " ");
    }

    // RESTATED 2026-12-21 (Mark, update 7): every summon hit sends `sent`, Mark's price of its amount (SummonMarks.sent),
    // which is that amount itself on every hit Mark does not touch. It was summon.damage() here.
    private static final String WOLF_HIT = "applyDamageAs(MobHostility.Side.SUMMON, sent, summon.owner(),"
            + " CritState.NORMAL, DefenseRule.APPLIES, summon.element(), HitAccrual.weapon())";

    /**
     * The bolt moved to the shared {@link SummonBolt} (the Mini Golem Seeds brief's G5, 2026-12-01): its call is the wolf's
     * with the caller's {@code amount} in the damage's place, and the sentry passes {@code summon.damage()}.
     */
    @Test
    void theBoltsHit_isTheWolfsCall_verbatim() throws IOException {
        assertTrue(flat(PAPER.resolve("summon/SummonGoal.java")).contains(WOLF_HIT), "control: the wolf makes it");
        String bolt = flat(PAPER.resolve("summon/SummonBolt.java"));
        // RESTATED 2026-12-22 (Mana Burn on the Blaze Lantern, Y3): the bolt makes the wolf's call with ITS accrual: the weapon's,
        // stamped with the cast's Mana Burn (0, the weapon's exactly, without it). It read assertTrue(bolt.contains(WOLF_HIT), ...).
        assertTrue(bolt.contains(WOLF_HIT.replace("HitAccrual.weapon())", "accrual)")),
                "the bolt makes the same call, its amount priced by the caller and then by Mark");   // RESTATED 2026-12-21 (Mark): was WOLF_HIT with amount for summon.damage()
        assertTrue(bolt.contains("HitAccrual accrual = HitAccrual.weapon().withScorchStamp(SummonEnchants.scorchStamp(summon.enchants(), struck.state().side()));"),
                "Y3: the weapon's accrual, stamped");
        assertTrue(!bolt.contains(WOLF_HIT), "control: the replace above is not a no-op");
        assertTrue(bolt.contains("double sent = SummonMarks.sent(ctx, summon, bodyId, struck.id(), amount, from, tick);"), "M3: Mark prices the bolt as it lands");
        assertEquals(1, bolt.split("applyDamageAs\\(", -1).length - 1, "and no second damage call");
        assertTrue(bolt.contains("ProjectileFlight.launch(world, caster, MobHostility.Side.SUMMON,"),
                "the bolt flies as SUMMON: through players and summons, onto mobs");
        assertTrue(!bolt.contains("primaryHit"), "never an enchant hit (B4)");
        String sentry = flat(PAPER.resolve("summon/SummonSentryGoal.java"));
        assertTrue(sentry.contains("SummonBolt.launch(ctx, summon, body, from, aim, def.boltSpeed(), def.boltLifetimeTicks(),"
                + " def.boltTrail(), def.shotVisual(), summon.damage(), summon.authoredDamage(), def.boltBody());"),   // RESTATED 2026-12-19 (B3): + its bolt body
                "the sentry sends its whole damage");
        assertEquals(0, sentry.split("applyDamageAs\\(", -1).length - 1, "and makes no damage call of its own");
        assertTrue(!sentry.contains("ProjectileFlight.launch("), "nor a second launch");
    }

    @Test
    void theSentry_neverTargets_neverPaths() throws IOException {
        String sentry = flat(PAPER.resolve("summon/SummonSentryGoal.java"));
        assertTrue(!sentry.contains("setTarget("), "a target switches the vanilla lift on (READ)");
        assertTrue(!sentry.contains("getPathfinder("), "its only motion is our velocity");
        assertTrue(sentry.contains("body.setVelocity("), "control: it does steer");
        assertTrue(flat(PAPER.resolve("summon/SummonGoal.java")).contains("getPathfinder("),
                "control: the scan sees a pathfinder call where one is");
    }

    @Test
    void theSpawn_choosesTheGoalByKind_gravityOffForASentry_andAppliesTheScale() throws IOException {
        String service = flat(PAPER.resolve("summon/SummonService.java"));
        assertTrue(service.contains("case SummonDefinition.Guard g -> Bukkit.getMobGoals().addGoal(body, 0, new SummonGoal("));
        assertTrue(service.contains("case SummonDefinition.Sentry s -> Bukkit.getMobGoals().addGoal(body, 0, new SummonSentryGoal("));
        assertTrue(service.contains("if (def.kind() instanceof SummonDefinition.Sentry) mob.setGravity(false);"),
                "gravity off for a sentry only");
        assertTrue(service.contains("mob.getAttribute(Attribute.SCALE)"), "the scale reaches the body");
        assertTrue(service.contains("if (def.kind() instanceof SummonDefinition.Watcher) mob.setGravity(false);"), "R2: the watcher's");
        assertEquals(2, service.split("setGravity\\(", -1).length - 1, "two gravity writes, the sentry's and the watcher's (RESTATED 2026-12-18, R2: 1 -> 2)");
    }

    @Test
    void theCastPathTakesNoClass_andTheRemovalHooksNameNoKind() throws IOException {
        String service = flat(PAPER.resolve("summon/SummonService.java"));
        assertTrue(service.contains("public CastResult cast(Player player, WeaponDefinition weapon, CastSpec.Summon spec, int score, io.github.butterflysmp.rpg.core.summon.SummonEnchants.AtCast enchants, Supplier<CastResult> charge)"),   // 2026-12-08: + the enchants read at the cast (C2), still no class
                "the cast's whole input: no class");
        String removals = flat(PAPER.resolve("summon/SummonRemovals.java"));
        assertTrue(removals.contains("SummonRemoval"), "control: the file was read");
        assertTrue(!removals.contains("Sentry") && !removals.contains("Guard") && !removals.contains("kind()"),
                "every removal is kind-blind");
    }

    @Test
    void noSummonCodeNamesABlazeALanternOrThisWeapon() throws IOException {
        List<Path> roots = List.of(PAPER.resolve("summon"), CORE.resolve("summon"));
        List<String> named = new java.util.ArrayList<>();
        int read = 0;
        for (Path root : roots) {
            try (Stream<Path> files = Files.walk(root)) {
                for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                    read++;
                    for (String line : code(f)) {
                        String low = line.toLowerCase();
                        if (low.contains("blaze") || low.contains("lantern")) named.add(f.getFileName() + ": " + line.trim());
                    }
                }
            }
        }
        for (String line : code(PAPER.resolve("content/SummonLoader.java"))) {
            String low = line.toLowerCase();
            if (low.contains("blaze") || low.contains("lantern")) named.add("SummonLoader.java: " + line.trim());
        }
        assertEquals(List.of(), named);
        // 2026-12-01: ls paper/.../paper/summon/*.java | wc -l = 8 (SummonBolt, S1/G5; SummonVanguardGoal); ls core/.../core/summon/*.java | wc -l = 14 (SummonVanguard; SummonDrops).
        assertEquals(51, read, "control: the summon code was walked (RESTATED 2026-12-22, the Beehive amendment 1 (A2): 51, core summon + SummonEnd; RESTATED 2026-12-22, u7/be-bees: 50, paper summon 24, + SummonBees, SummonBeeGoal; RESTATED 2026-12-22, the Beehive: 48, core summon + SummonHive, paper summon 22, + SummonHives; RESTATED 2026-12-22, Blaze Train: 46, core summon + SummonTrain, paper summon 21, + SummonTrains; RESTATED 2026-12-21, Arcane Battery: 44, paper summon 20, + SummonBatteries; RESTATED 2026-12-21, Mark: 43, paper summon 19, + SummonMarks)");   // RESTATED 2026-12-20 (summon copies): 42, paper summon 18 (+ SummonItemIds). RESTATED 2026-12-19 (the Blaze Lantern polish): 41, core summon 24 (+ SummonFireball), paper summon 17. RESTATED 2026-12-19 (the Voidren set): 40, core summon 23 (+ SetSummon), paper summon 17 (+ ArmorSummonDriver). RESTATED 2026-12-19 (the dismiss): 38, core summon 22 (+ SummonDismiss), paper summon 16. RESTATED 2026-12-18 (R2): 37, core summon 21 (+ SummonWatcher), paper summon 16 (+ SummonWatcherGoal). RESTATED 2026-12-17 (the seat's brief "L"): 35, core summon 20 (+ RideHeadroom), paper summon 15. 2026-12-08 (Soul Bond): paper summon 15 (+ RideableWeapons), core 19 (+ SoulBond); 32 before. 2026-12-08 (summoner enchants): paper summon 14 (+ SummonEnchantItems), core 18 (+ SummonEnchants); 30 before. 2026-12-08: paper summon 13 (+ SummonBites, SummonLeaps, SummonRides, BiteSweep), core 17 (+ SummonBite, SummonLeap, SummonRide)
        assertTrue(Files.readString(Path.of("src", "main", "resources", "content", "summons", "blaze_lantern_blaze.yml"))
                .toLowerCase().contains("blaze"), "control: the needle matches where the name IS (content)");
    }
}
