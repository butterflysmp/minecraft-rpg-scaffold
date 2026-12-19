package io.github.butterflysmp.rpg.paper.listener;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ONE WEAR A HIT (Ben, 2026-12-19: "1 a hit (Recommended)"; the seat's H1), the paper wiring, by reading the source: every
 * handler needs a live server, so the decision and the window are executed in core ({@code HitWearTest}) and this pins,
 * inside each handler's own body, that the window is opened at our charge, taken at the weapon's wear, and closed by each
 * closer core's javadoc names. Never by a line count.
 */
class HitWearWiringTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> code(String p) throws IOException {
        return Files.readAllLines(MAIN.resolve(p), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList();
    }

    private static int at(List<String> c, String needle) {
        for (int i = 0; i < c.size(); i++) if (c.get(i).contains(needle)) return i;
        return -1;
    }

    /** A method's own body: from its signature to the first line closing a member at four spaces' indent. */
    private static List<String> body(List<String> l, String signature) {
        int h = at(l, signature);
        assertTrue(h >= 0, "the method exists: " + signature);
        int end = h + 1;
        while (end < l.size() && !l.get(end).equals("    }")) end++;
        assertTrue(end < l.size(), "the method closes: " + signature);
        return l.subList(h, end + 1);
    }

    private static long count(List<String> body, String needle) {
        return body.stream().filter(line -> line.contains(needle)).count();
    }

    private static List<String> listeners() throws IOException {
        return code("listener/RpgListeners.java");
    }

    @Test
    void theWindowIsAnInstanceNeverAStatic() throws IOException {
        List<String> l = listeners();
        int field = at(l, "private final io.github.butterflysmp.rpg.core.weapon.HitWear.Window hitWear =");
        assertTrue(field > 0, "an instance field");
        assertTrue(l.get(field + 1).contains("new io.github.butterflysmp.rpg.core.weapon.HitWear.Window(Bukkit::getCurrentTick);"));
        assertEquals(1, count(l, "HitWear.Window("), "one window");
        assertFalse(l.get(field).contains("static"), "never a static");
    }

    /** Opened at OUR charge, for a jab or swing and for a spear's charge: the callback the landing runs in its wear hook. */
    @Test
    void theWindowOpensWhereOursIsCharged() throws IOException {
        List<String> melee = body(listeners(), "public void onPlayerMeleeAttack(EntityDamageByEntityEvent event) {");
        assertEquals(2, count(melee, "() -> hitWear.open(attacker.getUniqueId())"), "the charge's landing and the swing's");
        int charge = at(melee, "WeaponFire.landSpearCharge(");
        int swing = at(melee, "WeaponFire.landVanillaMelee(");
        assertTrue(melee.get(charge + 1).contains("() -> hitWear.open(attacker.getUniqueId()))"));
        assertTrue(melee.get(swing + 1).contains("weapons, adapters, cooldowns, () -> hitWear.open(attacker.getUniqueId()))"));

        List<String> land = body(code("weapon/WeaponFire.java"), "private static Optional<Landed> land(");
        int wear = at(land, "WeaponDurability.applyWearOnUse(attacker, adapters.keys(), cooldowns);");
        assertTrue(wear > 0, "our wear, in the landing's hook");
        assertEquals("oursCharged.run();", land.get(wear + 1).trim().replaceAll("\\s*//.*", ""),
                "and the window opens in the SAME hook, right after: exactly when ours is charged");
        assertEquals(1, count(land, "oursCharged.run()"));
    }

    /** Taken at a player's wear, asked of a weapon only, by core's decision; a mob's wear is never a charged hit. */
    @Test
    void theWindowIsTakenAtTheWeaponsWear() throws IOException {
        List<String> l = listeners();
        List<String> player = body(l, "public void onToolItemDamage(PlayerItemDamageEvent event) {");
        assertEquals(1, count(player, "() -> hitWear.take(event.getPlayer().getUniqueId()));"));
        List<String> mob = body(l, "public void onToolItemDamageByMob(io.papermc.paper.event.entity.EntityDamageItemEvent event) {");
        assertEquals(1, count(mob, "() -> false);"));
        assertEquals(0, count(mob, "hitWear"));

        List<String> wear = body(code("weapon/ToolDurability.java"), "public static void floorVanillaWear(");
        assertEquals(1, count(wear, "boolean charged = weapon && chargedHit.getAsBoolean();"), "asked of a weapon only, once");
        assertEquals(1, count(wear, "ToolWear.Decision decision = weapon ? HitWear.decide(charged, charged, current, amount, max.getAsInt())"));
        assertEquals(1, count(wear, "chargedHit.getAsBoolean()"));
    }

    /** Each closer, registered, inside its own body. */
    @Test
    void everyCloserClosesTheWindow() throws IOException {
        List<String> l = listeners();
        String monitor = "@EventHandler(priority = EventPriority.MONITOR)";

        String end = "public void onHitWearSwingEnd(org.bukkit.event.entity.EntityExhaustionEvent event) {";
        assertEquals(monitor, l.get(at(l, end) - 1).trim(), "the swing's end, cancelled or not");
        List<String> endBody = body(l, end);
        assertEquals(1, count(endBody, "if (event.getExhaustionReason() != org.bukkit.event.entity.EntityExhaustionEvent.ExhaustionReason.ATTACK) return;"));
        assertEquals(1, count(endBody, "hitWear.close(event.getEntity().getUniqueId());"));

        String cancelled = "public void onHitWearCancelled(EntityDamageByEntityEvent event) {";
        assertEquals(monitor, l.get(at(l, cancelled) - 1).trim(), "sees cancelled events");
        List<String> c = body(l, cancelled);
        assertEquals(1, count(c, "if (!event.isCancelled()) return;"));
        assertEquals(1, count(c, "if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;"),
                "the primary hit only: a cancelled sweep comes between a hit and its wear");
        assertEquals(1, count(c, "if (event.getDamager() instanceof Player attacker) hitWear.close(attacker.getUniqueId());"));

        String block = "public void onHitWearBlockBreak(BlockBreakEvent event) {";
        assertEquals(monitor, l.get(at(l, block) - 1).trim());
        assertEquals(1, count(body(l, block), "hitWear.close(event.getPlayer().getUniqueId());"));

        String start = "public void onHitWearSwingStart(PrePlayerAttackEntityEvent event) {";
        assertEquals("@EventHandler(priority = EventPriority.LOWEST)", l.get(at(l, start) - 1).trim());
        assertEquals(1, count(body(l, start), "hitWear.close(event.getPlayer().getUniqueId());"));

        assertEquals(1, count(body(l, "public void onQuit(PlayerQuitEvent event) {"), "hitWear.close(playerId);"), "a quit");
        assertEquals(5, count(l, "hitWear.close("), "five closers, no more: each pinned above");
    }
}
