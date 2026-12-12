package io.github.butterflysmp.rpg.paper.listener;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE PUNCH's WIRING (Ben, 2026-12-12: "Yes punching should do 5"; the seat's P5 and P6), held by a SCAN because no
 * test here can raise an {@code EntityDamageByEntityEvent}: {@code RpgListeners.onPlayerMeleeAttack} needs a server.
 * The decision ({@code PunchTest}) and the landing ({@code PunchHitsTest}) are executed; this holds the joint between
 * them, and the joint stays UNREAD until a boot.
 *
 * <p>What it holds: the two punch lines appear exactly once, inside {@code onPlayerMeleeAttack}, AFTER the window is
 * claimed and BEFORE {@code landVanillaMelee}, with a {@code return} between; the landing passes
 * {@code punch.getAsDouble()} and nothing else (so nothing multiplies or adds to it); and the amount is bound once,
 * from the loader, by {@code RpgPlugin}.
 */
class PunchWiringSignatureTest {

    private static final Path LISTENERS = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "listener", "RpgListeners.java");
    private static final Path PLUGIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "RpgPlugin.java");

    static final String DECIDE = "java.util.OptionalDouble punch = io.github.butterflysmp.rpg.core.combat.Punch.damage("
            + "io.github.butterflysmp.rpg.paper.weapon.PunchHits.held(attacker.getInventory().getItemInMainHand(),"
            + " adapters.keys(), weapons), punchDamage);";
    static final String LAND = "io.github.butterflysmp.rpg.paper.weapon.PunchHits.land("
            + "BukkitCombatant.of(victim, adapters), attacker.getUniqueId(), punch.getAsDouble());";

    private static int only(List<String> lines, String exact, int from, int to) {
        int at = -1;
        int count = 0;
        for (int i = from; i < to; i++) {
            if (lines.get(i).trim().equals(exact)) {
                at = i;
                count++;
            }
        }
        assertEquals(1, count, "exactly one line, inside onPlayerMeleeAttack: " + exact);
        return at;
    }

    private static int first(List<String> lines, String contains, int from) {
        for (int i = from; i < lines.size(); i++) {
            if (lines.get(i).contains(contains)) return i;
        }
        throw new AssertionError("not found after line " + from + ": " + contains);
    }

    @Test
    void thePunchReachesTheSeamUntouched_pastTheClaim_beforeTheWeapon() throws IOException {
        List<String> lines = Files.readAllLines(LISTENERS, StandardCharsets.UTF_8);
        assertTrue(lines.size() > 3000, "the scan must have read the file, read " + lines.size());

        int start = first(lines, "public void onPlayerMeleeAttack(EntityDamageByEntityEvent event) {", 0);
        int weapon = first(lines, "WeaponFire.landVanillaMelee(", start);
        int claim = first(lines, "if (!meleeHits.claimWindow(attacker.getUniqueId(), victim.getUniqueId())) return;", start);

        int decide = only(lines, DECIDE, start, weapon);
        int land = only(lines, LAND, start, weapon);
        assertTrue(claim < decide && decide < land && land < weapon,
                "claim " + claim + " < decide " + decide + " < land " + land + " < landVanillaMelee " + weapon);
        boolean returns = false;
        for (int i = land; i < weapon; i++) {
            if (lines.get(i).trim().equals("return;")) returns = true;
        }
        assertTrue(returns, "a punch returns before the weapon's swing");

        long elsewhere = lines.stream().filter(l -> l.contains("PunchHits.land(")).count();
        assertEquals(1, elsewhere, "one landing in the whole listener");
    }

    @Test
    void theAmountIsBoundOnceFromTheLoader() throws IOException {
        List<String> lines = Files.readAllLines(LISTENERS, StandardCharsets.UTF_8);
        assertEquals(1, lines.stream().filter(l -> l.contains("this.punchDamage =")).count(), "one writer");
        List<String> plugin = Files.readAllLines(PLUGIN, StandardCharsets.UTF_8);
        assertTrue(plugin.size() > 1000, "the scan must have read the plugin, read " + plugin.size());
        assertEquals(1, plugin.stream().filter(l -> l.trim().startsWith(
                "listeners.bindPunch(worldDamage.punchDamage());")).count(), "bound from the loader's rules");
    }
}
