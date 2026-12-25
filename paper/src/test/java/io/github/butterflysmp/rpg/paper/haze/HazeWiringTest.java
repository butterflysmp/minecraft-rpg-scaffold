package io.github.butterflysmp.rpg.paper.haze;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HAZE'S WIRING THAT ONLY A SOURCE SCAN CAN PIN (the seat's brief of 2026-12-23): where the real plugin binds it and the order
 * the firing asks in. Read with comments removed. No server is run here, so these prove the text and not the behaviour.
 */
class HazeWiringTest {

    private static String code(String file) throws IOException {
        return Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper", file), StandardCharsets.UTF_8)
                .replace("\r\n", "\n").replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "").replaceAll("\\s+", " ");
    }

    private static int count(String haystack, String needle) {
        return haystack.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }

    /** H4's ORDER at the one firing: armed off the main hand, then every fire takes the armed snapshot. */
    @Test
    void h4_theFiringIsArmedBeforeItFires() throws IOException {
        String c = code("weapon/WeaponFire.java");
        int armed = c.indexOf("Hazes.Armed armed = io.github.butterflysmp.rpg.core.combat.Hazes.arm( adapters.hazed(),");
        int caster = c.indexOf("CombatantSnapshot caster = armed.caster();");
        int fire = c.indexOf("weaponService.fire(");
        assertTrue(armed > 0 && armed < caster && caster < fire, armed + " " + caster + " " + fire);
        assertEquals(3, count(c, "weaponService.fire(caster, "), "every fire takes the armed snapshot");
        assertEquals(3, count(c, "weaponService.fire("));
        int success = c.indexOf("if (r instanceof CastResult.Success success) {");
        assertTrue(success > 0 && success < c.indexOf("Hazes.bonusLine("), "the bonus line only for a firing that went off");
    }

    /** A1.4, A SOURCE SCAN (no unit test here has an ItemStack): the MAIN hand, a minted weapon of ours, not a broken one. */
    @Test
    void theHandReadIsTheMainHandAndNotABrokenWeapon() throws IOException {
        String c = code("haze/HazeItems.java");
        assertEquals(1, count(c, "ItemStack item = player.getInventory().getItemInMainHand();"), "the main hand");
        assertEquals(0, count(c, "OffHand"), "never the off hand");
        assertEquals(1, count(c, "if (WeaponItems.weaponId(item, keys).flatMap(weapons::find).isEmpty()"
                + " || WeaponDurability.isBroken(item)) { return Hazes.Held.NONE; }"), "minted, and not broken");
        assertEquals(1, count(c, "return heldFrom(EnchantItems.read(item, keys), enchants);"), "and that same item is read");
    }

    @Test
    void h2_h3_h4_thePluginBindsItToTheSeamsThatExist() throws IOException {
        String p = code("RpgPlugin.java");
        assertEquals(1, count(p, "Bukkit::getCurrentTick), haze));"), "H2: the third credited-kill hook");
        assertEquals(1, count(p, "adapters.targetGuard().also(haze);"), "H3: a named rule of the one guard");
        assertTrue(p.indexOf("adapters.targetGuard().bind(") < p.indexOf("adapters.targetGuard().also(haze);"));
        assertEquals(1, count(p, "adapters.attacks().bind(blinkTomes); adapters.attacks().also(haze);"),
                "H4: the Blink's notion of an attack, the Blink first");
        assertEquals(1, count(p, "blinkTomes.forgetAround(p, p.getLocation(), \"HAZE\")"), "H3: the Blink's forget pass");
        String b = code("accessory/BlinkTomes.java");
        assertEquals(1, count(b, "int forgot = forgetAround(player, from, \"BLINK\");"), "and the Blink calls the same one");
        assertEquals(1, count(b, "getNearbyEntities(from, FORGET_RADIUS, FORGET_RADIUS, FORGET_RADIUS)"));
        String l = code("listener/RpgListeners.java");
        for (String hook : new String[] {"onQuit", "onDeath"}) {
            int blink = l.indexOf("healthSystem.blinkTomes().ifPresent(b -> b." + hook + "(event.getPlayer()));");
            int haze = l.indexOf("healthSystem.haze().ifPresent(h -> h." + hook + "(event.getPlayer()));");
            assertTrue(blink > 0 && haze > blink, hook + ": after the Blink");
        }
        assertEquals(1, count(code("decoy/DecoyService.java"),
                "Math.max(blink, adapters.hazed().state(id).map(h -> h.left(now)).orElse(0))"), "H3: a decoy's end leaves Haze's need");
    }
}
