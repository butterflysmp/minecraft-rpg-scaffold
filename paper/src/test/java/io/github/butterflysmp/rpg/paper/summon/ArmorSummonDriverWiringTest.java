package io.github.butterflysmp.rpg.paper.summon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE VOIDREN SET'S KEPT SUMMON, WIRED (the seat's brief V4 and V5, 2026-12-19). The decisions are {@code SetSummonTest}'s
 * (core); this reads the joints from the source:
 * <ul>
 *   <li>the driver is called from the reconcile pass with the sets that pass already read, after the strike;</li>
 *   <li>it spawns through the summon service's ONE spawn path (one {@code World.spawn} in the service), which is
 *       package-private, and removes with {@code UNEQUIP} through {@code SummonRemovals.remove};</li>
 *   <li>no charge, cooldown, mana, cast or notice is reachable from it;</li>
 *   <li>he is able only alive and not a spectator;</li>
 *   <li>the cannot-be-hurt rule is asked at the vanilla damage handler, at the one custom-damage door (and the status,
 *       knockback and pull doors), and as a named rule of the one target guard.</li>
 * </ul>
 * UNGUARDABLE, NOT UNGUARDED, here: that the body appears within a pass of the fourth piece going on, and goes within a
 * pass of one coming off, on a running server (the loop's period and the store are boot-witnessed; a gate row is owed).
 */
class ArmorSummonDriverWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The file's CODE, flattened: comment lines dropped, a trailing {@code //} cut, whitespace runs to one space. */
    private static String flat(String relative) throws IOException {
        List<String> code = Files.readAllLines(PAPER.resolve(relative), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    private static int count(String haystack, String needle) {
        return haystack.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    @Test
    void theDriverIsCalledFromTheReconcilePass_withTheSetsItAlreadyRead() throws IOException {
        String health = flat("health/PlayerHealthSystem.java");
        int read = health.indexOf("activeSets = ArmorSetItems.active(player, keys, armor);");
        int strike = health.indexOf("if (armorStrikes != null) armorStrikes.pass(player, activeSets);");
        int kept = health.indexOf("if (armorSummons != null) armorSummons.pass(player, activeSets);");
        assertTrue(read > 0, "control: the one read of the four slots");
        assertTrue(strike > read, "control: the strike after the read");
        assertTrue(kept > strike, "the kept summon is asked after the strike, with the same reading");
        assertEquals(1, count(health, "armorSummons.pass("), "asked once a pass");
        assertEquals(1, count(health, "ArmorSetItems.active("), "the slots are read once a pass");
        String plugin = flat("RpgPlugin.java");
        assertTrue(plugin.contains("this.healthSystem.bindArmorSummons(new io.github.butterflysmp.rpg.paper.summon"
                + ".ArmorSummonDriver(adapters, summons, () -> summonDefs, armor));"), "bound, with the service");
        assertTrue(plugin.indexOf("bindArmorSummons(") > plugin.indexOf("this.summons = new io.github.butterflysmp.rpg"
                + ".paper.summon.SummonService("), "bound after the service exists");
    }

    @Test
    void itSpawnsThroughTheOneSpawnPath_andRemovesWithUnequip() throws IOException {
        String driver = flat("summon/ArmorSummonDriver.java");
        assertEquals(1, count(driver, "summons.spawn(player, key, def.get(), score, terms.element(), "
                + "SummonEnchants.AtCast.NONE, terms.canBeHurt());"), "one spawn, through the service, no enchant");
        assertEquals(1, count(driver, "SummonRemovals.remove(ctx, body.get(), SummonRemoval.UNEQUIP);"));
        assertEquals(1, count(driver, "SummonRemoval."), "no other cause is named");
        assertFalse(driver.contains("getWorld().spawn"), "no spawn of its own");
        assertTrue(driver.contains("boolean able = !player.isDead() && player.getGameMode() != GameMode.SPECTATOR;"));

        String service = flat("summon/SummonService.java");
        assertEquals(1, count(service, ".getWorld().spawn("), "ONE World.spawn: the one spawn path");
        assertTrue(service.contains(" void spawn(Player owner, String weaponId, SummonDefinition def, int score, String element, "
                + "io.github.butterflysmp.rpg.core.summon.SummonEnchants.AtCast enchants, boolean canBeHurt) {"),
                "the one path, opened package-private");
        assertFalse(service.contains("public void spawn("), "never public");
        assertFalse(service.contains("private void spawn("), "control: no second, private copy");
        assertTrue(service.contains("spawn(player, weapon.id(), def.get(), score, weapon.element(), enchants, true);"),
                "a weapon's cast: hurtable, as before");
        assertTrue(service.contains("SummonStore.Summon.cast(owner.getUniqueId(), weaponId, mob.getUniqueId(), def, score, "
                + "element, enchants, canBeHurt);"), "the flag reaches the record");
    }

    @Test
    void noChargeCooldownManaCastOrNoticeIsReachableFromTheDriver() throws IOException {
        String driver = flat("summon/ArmorSummonDriver.java").toLowerCase(java.util.Locale.ROOT);
        for (String banned : List.of("charge", "cooldown", "mana", "castresult", "sendmessage", "actionbar", "notice",
                "notices()", "summoncap", "scheduler", "async")) {
            assertFalse(driver.contains(banned), banned);
        }
        assertTrue(driver.contains("summons.spawn("), "control: the needle reads the driver's code");
    }

    @Test
    void theCannotBeHurtRuleIsAskedAtEveryDoor() throws IOException {
        String listeners = flat("listener/RpgListeners.java");
        assertTrue(listeners.contains("carriesPlayer, adapters.stats().tracks(body.getUniqueId()), "
                + "!io.github.butterflysmp.rpg.core.summon.SetSummon.refusesHurt(adapters.summons().of(body.getUniqueId())))) {"),
                "the vanilla damage handler (LOWEST) asks the five-argument rule");
        String combatant = flat("adapter/BukkitCombatant.java");
        assertEquals(1, count(combatant, "if (unhurtable()) return null;"), "the one custom-damage door");
        assertEquals(3, count(combatant, "if (unhurtable()) return;"), "the status, knockback and pull doors");
        int sides = combatant.indexOf("if (refusedBySides(sourceId, attackerSide, \"damage\")) return null;");
        int door = combatant.indexOf("if (unhurtable()) return null;");
        int store = combatant.indexOf("outcome = ctx.stats().damage(entity.getUniqueId(), amount, sourceId,");
        assertTrue(sides > 0 && door > sides && store > door, "after the sides guard, before the store");
        assertTrue(flat("RpgPlugin.java").contains("TargetGuard.all(blinkTomes, oneOfUs, "
                + "io.github.butterflysmp.rpg.paper.adapter.TargetGuard.unhurtableSummons(adapters.summons()))"),
                "the third named rule of the one target guard");
    }
}
