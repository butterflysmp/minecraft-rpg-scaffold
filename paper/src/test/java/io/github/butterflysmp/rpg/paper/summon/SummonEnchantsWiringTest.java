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
 * C2 AND E2's WIRING, read from the source (the cast needs a live player and a server): the summoner enchants are read off
 * the SAME main hand the score is read off, ONCE, at the cast, and handed to the one cast that fixes them on the summon;
 * no reader of a summon's damage multiplies again.
 */
class SummonEnchantsWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> code(Path file) throws IOException {
        return Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
    }

    private static String flat(Path file) throws IOException {
        return String.join(" ", code(file)).replaceAll("\\s+", " ");
    }

    private static int count(String haystack, String needle) {
        return haystack.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    @Test
    void c2_theFirePathReadsTheEnchantsOffTheMainHand_beside_theScore_andPassesThemToTheCast() throws IOException {
        String fire = flat(PAPER.resolve("weapon/WeaponFire.java"));
        assertEquals(1, count(fire, "SummonEnchantItems.atCast(player.getInventory().getItemInMainHand(), adapters.keys(), adapters.enchants())"),
                "read once, off the main hand");
        assertEquals(1, count(fire, "summons.cast(player, weapon, summonCast, score, enchants,"), "and handed to the cast");
        assertEquals(1, count(fire, "GearScoreItems.heldScore(player, adapters.keys(), adapters.weapons())"),
                "control: the score is read off the same hand, as before");
    }

    @Test
    void c2_theServiceFixesThemOnTheSummonByTheOneCast() throws IOException {
        String service = flat(PAPER.resolve("summon/SummonService.java"));
        // RESTATED 2026-12-20 (summon copies): + the item's id and the cap's evicted body, between the weapon id and the def.
        assertEquals(1, count(service, "spawn(player, weapon.id(), itemId, decision.replaces(), def.get(), score, weapon.element(), enchants, true)"));   // RESTATED 2026-12-19 (the Voidren set, V5): + canBeHurt, true for every cast
        assertEquals(1, count(service, "SummonStore.Summon.cast(owner.getUniqueId(), weaponId, mob.getUniqueId(), def, score, element, enchants, canBeHurt)"));   // RESTATED 2026-12-19 (V5): the spawn passes its flag
        assertEquals(0, count(service, "element)"), "no cast without the enchants is left in the service");
        assertTrue(service.contains("ctx.stats().bootstrapIfAbsent(mob.getUniqueId(), placed[0].health(), 0.0, false)"),
                "T2: born full at the stored max health");
    }

    @Test
    void e2_noReaderMultipliesTheSummonsDamageAgain() throws IOException {
        for (String file : List.of("SummonBites.java", "SummonGoal.java", "SummonSentryGoal.java", "SummonVanguardGoal.java")) {
            String code = flat(PAPER.resolve("summon/" + file));
            assertEquals(0, count(code, "SummonEnchants"), file + " reads the stored figure, never the enchant");
            assertEquals(0, count(code, ".enchants()"), file);
        }
    }
}
