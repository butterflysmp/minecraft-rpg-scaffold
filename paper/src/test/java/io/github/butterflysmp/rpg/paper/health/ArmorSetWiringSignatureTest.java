package io.github.butterflysmp.rpg.paper.health;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * B3 and B6 (the seat, 2026-11-25): the set's bonuses reach the EXISTING stat paths. The reconcile loop needs a live
 * player, so no unit test reaches it; this pins the wiring by reading the source, with every needle anchored on the
 * line it must sit on and a control that the file was read. The decisions are pinned in core
 * ({@code ArmorSetDecisionTest}, {@code ArmorSetContributionsTest}).
 */
class ArmorSetWiringSignatureTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> code(Path p) throws IOException {
        return Files.readAllLines(MAIN.resolve(p), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList();
    }

    private static int at(List<String> c, String needle) {
        for (int i = 0; i < c.size(); i++) if (c.get(i).contains(needle)) return i;
        return -1;
    }

    private static long count(List<String> c, String needle) {
        return c.stream().filter(l -> l.contains(needle)).count();
    }

    @Test
    void theLoopReadsTheSetOnceAndMergesItIntoFourReconcilesFirstArguments() throws IOException {
        List<String> c = code(Path.of("health", "PlayerHealthSystem.java"));
        assertTrue(c.size() > 150, "control: the loop's file was read (198 code lines, comments filtered, 2026-11-25), " + c.size() + " lines");
        // 2026-12-03 (A2/A4): the slots are read ONCE into activeSets, and both readers take that one reading.
        assertEquals(1, count(c, "ArmorSetItems.active(player, keys, armor);"), "ONE read per pass");
        assertEquals(0, count(c, "ArmorSetItems.contributions("), "and no second read beside it");
        assertEquals(1, count(c, "ArmorSetContributions.of(activeSets);"), "the stat bonuses from that reading");
        assertEquals(1, count(c, "armorStrikes.pass(player, activeSets);"), "the strike from that same reading");
        assertEquals(4, count(c, "fromSet.sources(AccessoryStat."), "exactly the four Stat-path bonuses");

        int max = at(c, "stats.reconcileMaxModifiers(id, AccessoryContributions.merged(AccessoryContributions.merged(desiredMax, fromSet.sources(AccessoryStat.MAX_HEALTH)),");
        int def = at(c, "stats.reconcileDefenseModifiers(id, AccessoryContributions.merged(AccessoryContributions.merged(worn.defense(), fromSet.sources(AccessoryStat.DEFENSE)),");
        // 2026-11-27 (Mana Battery, the seat's B3): the worn pieces' MANA_REGEN joins the TEMP fixture in the same FIRST
        // argument, before the set's, so the regen merge spans two lines: the opening, then Mana Battery and the set.
        int mana = at(c, "ManaBatteryModifierItems.desiredModifiers(player, keys, enchants), fromSet.sources(AccessoryStat.MANA_REGEN)),");
        assertTrue(mana > 0 && c.get(mana - 1).trim().equals(
                        "AccessoryContributions.merged(AccessoryContributions.merged(ManaRegenModifierItems.desiredModifiers(player, keys),"),
                "Mana Battery is merged beside the fixture, inside the one regen merge: " + (mana > 0 ? c.get(mana - 1) : "absent"));
        assertEquals(1, count(c, "ManaBatteryModifierItems.desiredModifiers("), "read once a pass, and never reconciled alone");
        // 2026-11-28 (Recovery, the seat's R3): the worn pieces' HEALTH_REGEN joins the TEMP fixture in the same FIRST
        // argument, before the set's, exactly as Mana Battery does: the opening line, then Recovery and the set.
        int recovery = at(c, "RecoveryModifierItems.desiredModifiers(player, keys, enchants), fromSet.sources(AccessoryStat.HEALTH_REGEN)),");
        int regen = recovery > 0 && c.get(recovery - 1).trim().equals(
                "AccessoryContributions.merged(HealthRegenModifierItems.desiredModifiers(player, keys),") ? recovery - 1 : -1;
        assertEquals(1, count(c, "RecoveryModifierItems.desiredModifiers("), "read once a pass, and never reconciled alone");
        assertTrue(max > 0 && def > 0 && mana > 0 && regen > 0,
                "each bonus merges into its own stat's ONE reconcile: max=" + max + " def=" + def + " mana=" + mana
                        + " regen=" + regen);
        assertTrue(at(c, "stats.reconcileHealthRegenModifiers(id, AccessoryContributions.merged(") == regen - 1,
                "the regen merge is the first argument of the health-regen reconcile");
        assertTrue(at(c, "ArmorBarOverride.apply(player, keys, stats.defenseValue(id), worn.nativeArmor());") > def,
                "the bar draws the converged Defense (set included) and the NATIVE sum, which the set never touches");
        assertEquals(0, count(c, "nativeArmor() + fromSet") + count(c, "nativeArmor += fromSet"),
                "the set bonus never reaches the native armor the bar cancels");
    }

    /**
     * THE DEFENSE REWORK (Ben, 2026-12-20: "Set bonus Defense ... multiplied by the set's average gear score / 100"): each
     * slot's Worn is handed the piece's score as its Defense reads it, the one door the scan uses, so the set's average is
     * over the scores the pieces' own Defense is read at. The average itself is core's (DefenseReworkTest).
     */
    @Test
    void theSetDecisionIsHandedEachPiecesScore() throws IOException {
        List<String> s = code(Path.of("health", "ArmorSetItems.java"));
        assertTrue(s.size() > 30, "control: the file was read, " + s.size() + " lines");
        int worn = at(s, "worn.put(slot, new ArmorSetDecision.Worn(ArmorDefenseSource.resolve(armor, ArmorItems.armorId(item, keys),");
        int score = at(s, "DefenseModifierItems.pieceScore(item, keys, armor)));");
        assertTrue(worn > 0 && score > worn && score - worn <= 3,
                "the Worn's third argument is the piece's score: worn=" + worn + " score=" + score);
        List<String> d = code(Path.of("health", "DefenseModifierItems.java"));
        assertEquals(1, count(d, "int score = pieceScore(piece, keys, armor);"), "and the scan reads the same door");
    }

    @Test
    void bothSummonCapReadersPassTheWornSetsGrant() throws IOException {
        List<String> s = code(Path.of("summon", "SummonService.java"));
        int cast = at(s, "java.util.OptionalInt max = profiles.maxSummons(player.getUniqueId(),");
        assertTrue(cast > 0 && s.get(cast + 1).contains(
                "ArmorSetItems.contributions(player, ctx.keys(), armor).summonGrants());"), "the cast");
        List<String> r = code(Path.of("command", "RpgCommand.java"));
        int cmd = at(r, "java.util.OptionalInt now = profiles.maxSummons(player.getUniqueId(),");
        assertTrue(cmd > 0 && r.get(cmd + 1).contains(
                "ArmorSetItems.contributions(player, adapters.keys(), armor).summonGrants());"), "/rpg maxsummons");
    }
}
