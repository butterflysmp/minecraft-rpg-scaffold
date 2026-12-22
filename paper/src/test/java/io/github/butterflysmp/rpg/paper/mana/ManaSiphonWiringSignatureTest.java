package io.github.butterflysmp.rpg.paper.mana;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MANA SIPHON'S WIRING (the seat's brief of 2026-12-22, M2 and M4), read off the source with comments removed, where no
 * unit row can reach: the one binding of the credited-kill hook (the souls' first, then Mana Siphon's), and the production
 * hand read (the MAIN HAND, under Soul Siphon's two conditions). The hand read needs a real ItemStack, so a running server.
 */
class ManaSiphonWiringSignatureTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static String code(Path p) throws IOException {
        return Files.readString(MAIN.resolve(p), StandardCharsets.UTF_8).replace("\r\n", "\n")
                .replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "").replaceAll("\\s+", " ");
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) n++;
        return n;
    }

    /** M4: ONE bind, of the composite, the souls' hook first and Mana Siphon's second, over the real mana pool. */
    @Test
    void m4_theOneBindIsTheSoulsThenManaSiphon() throws IOException {
        String c = code(Path.of("RpgPlugin.java"));
        assertEquals(1, count(c, "this.mobDeath.bindCreditedKill("), "bound once");
        int bind = c.indexOf("this.mobDeath.bindCreditedKill(io.github.butterflysmp.rpg.paper.health.CreditedKills.inOrder(getLogger(), ");
        int souls = c.indexOf("new io.github.butterflysmp.rpg.paper.souls.SoulKills(", bind);
        int mana = c.indexOf("new io.github.butterflysmp.rpg.paper.mana.ManaKills(", bind);
        int end = c.indexOf(";", mana);
        assertTrue(bind > 0 && bind < souls && souls < mana, "the composite, the souls', then Mana Siphon's: " + bind + " "
                + souls + " " + mana);
        assertTrue(c.substring(mana, end).contains(" resources, "), "Mana Siphon writes the player's one mana pool");
        assertEquals(1, count(c, "new io.github.butterflysmp.rpg.paper.souls.SoulKills("), "the souls' hook, once");
        assertEquals(1, count(c, "new io.github.butterflysmp.rpg.paper.mana.ManaKills("), "Mana Siphon's hook, once");
    }

    /** M2: the production hand read is the killer's MAIN HAND, a minted weapon, not broken: Soul Siphon's conditions. */
    @Test
    void m2_theHandReadIsTheMainHand_underSoulSiphonsConditions() throws IOException {
        String c = code(Path.of("mana", "ManaKills.java"));
        assertEquals(1, count(c, "ItemStack item = killer.getInventory().getItemInMainHand();"));
        assertEquals(0, count(c, "getItemInOffHand"));
        assertEquals(1, count(c, "boolean isWeapon = WeaponItems.weaponId(item, keys).flatMap(weapons.get()::find).isPresent();"));
        assertEquals(1, count(c, "return ManaSiphonItems.held(item, isWeapon, WeaponDurability.isBroken(item), keys, enchants.get());"));
        String items = code(Path.of("mana", "ManaSiphonItems.java"));
        assertEquals(1, count(items, "if (!isWeapon || broken || item == null) return ManaSiphon.Held.NONE;"));
        // The victim rules are the souls' own read, before the hand is asked.
        int verdict = c.indexOf("SoulKillRule.Verdict verdict = SoulKills.verdictOf(victim, summons, summonOwner);");
        int gate = c.indexOf("if (verdict != SoulKillRule.Verdict.COUNTS) return;");
        int hand = c.indexOf("ManaSiphon.Held held = hand.apply(killer);");
        assertTrue(verdict > 0 && verdict < gate && gate < hand, verdict + " " + gate + " " + hand);
    }
}
