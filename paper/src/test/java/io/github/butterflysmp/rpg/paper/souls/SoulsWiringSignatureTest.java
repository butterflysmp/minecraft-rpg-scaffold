package io.github.butterflysmp.rpg.paper.souls;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SOULS' WIRING (the seat's S2 to S5, S10, 2026-11-28), read off the source with comments filtered, where a unit row
 * cannot reach: the quit order, the summon-blow bracket, the one credited kill, the loop's one souls reconcile, the dev
 * command's gate and the mana refill that no longer empties souls.
 */
class SoulsWiringSignatureTest {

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

    /** S5: on quit his souls reach the profile cache BEFORE the pool is cleared and BEFORE the profile is saved. */
    @Test
    void theQuitSavesSoulsBeforeThePoolIsClearedAndTheProfileSaved() throws IOException {
        List<String> c = code(Path.of("listener", "RpgListeners.java"));
        int souls = at(c, "healthSystem.souls().ifPresent(s -> s.onQuit(playerId));");
        int clear = at(c, "resources.clear(playerId);");
        int save = at(c, "profiles.onQuit(playerId);");
        assertTrue(souls > 0 && clear > 0 && save > 0, "all three found: " + souls + " " + clear + " " + save);
        // S5 IS "souls before the clear AND before the save"; the order of the clear and the save is not S5's. It was
        // pinned "clear, then save" until 2026-12-05, when login mana (M6) put the save FIRST: the save captures his live
        // mana from the pool, and a pool cleared first reads full (HealthArrivalsWiringSignatureTest pins that order).
        assertTrue(souls < clear && souls < save, "souls before the pool clear and before the profile save");
        assertEquals(1, count(c, "souls().ifPresent(s -> s.onQuit(playerId))"), "once");
    }

    /** S4: a SUMMON-side hit marks its victim around exactly the store call, in a finally. */
    @Test
    void aSummonBlowBracketsTheStoreCall() throws IOException {
        List<String> c = code(Path.of("adapter", "BukkitCombatant.java"));
        int started = at(c, "if (summonBlow) ctx.summons().blowStarted(entity.getUniqueId());");
        int damage = at(c, "outcome = ctx.stats().damage(entity.getUniqueId(), amount, sourceId,");
        int fin = at(c, "} finally {");
        int ended = at(c, "if (summonBlow) ctx.summons().blowEnded(entity.getUniqueId());");
        assertTrue(started > 0 && started < damage && damage < fin && fin < ended,
                "started, the store call, finally, ended: " + started + " " + damage + " " + fin + " " + ended);
        assertEquals(1, count(c, "boolean summonBlow = attackerSide == io.github.butterflysmp.rpg.core.mob.MobHostility.Side.SUMMON;"));
    }

    /** S4: the gain is handed MobDeathSystem's own killer, before setHealth(0), only when a killer was resolved. */
    @Test
    void theOneCreditIsHandedOn() throws IOException {
        List<String> c = code(Path.of("health", "MobDeathSystem.java"));
        int credit = at(c, "if (killer != null && onKill != null) onKill.onCreditedKill(killer, mob);");
        int dies = at(c, "mob.setHealth(0);");
        assertTrue(credit > 0 && credit < dies, credit + " before " + dies);
        assertEquals(1, count(c, "Player killer = change.dealerIsPlayer() ? Bukkit.getPlayer(change.dealer()) : null;"),
                "ONE notion of killer");
    }

    /**
     * S2, S3 and U2: one souls reconcile per pass, fed Soul Bank and Soul Vessel for the max, and the main hand's weapon
     * (broken or not) and Reaper for harvesting. No element base (U2 deleted it).
     */
    @Test
    void theLoopReconcilesSoulsOnce() throws IOException {
        List<String> c = code(Path.of("health", "PlayerHealthSystem.java"));
        assertEquals(1, count(c, "souls.reconcile(id, player.getName(),"));
        assertEquals(0, count(c, "elementBaseSources"));
        assertEquals(1, count(c, "fromFragments.sources(AccessoryStat.MAX_SOULS)),"));
        assertEquals(1, count(c, "fromFragments.sources(AccessoryStat.SOUL_HARVESTING)));"));
        // CHANGED 2026-12-20 (Soul Siphon, update 6): 1 -> 2, the second the siphon read's below, on the same main hand.
        assertEquals(2, count(c, "io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.isBroken("));
        assertEquals(1, count(c, "player.getInventory().getItemInMainHand())),"));
    }

    /**
     * SOUL SIPHON (the seat's brief of 2026-12-20, F4): read once a pass, right after the one souls reconcile, off the MAIN
     * HAND, under the harvesting's own two conditions (a minted weapon, not broken).
     */
    @Test
    void theLoopReadsSoulSiphonOffTheSameMainHandRightAfterTheReconcile() throws IOException {
        List<String> c = code(Path.of("health", "PlayerHealthSystem.java"));
        int reconcile = at(c, "souls.reconcile(id, player.getName(),");
        int hand = at(c, "org.bukkit.inventory.ItemStack siphonHand = player.getInventory().getItemInMainHand();");
        int siphon = at(c, "souls.siphon(id, io.github.butterflysmp.rpg.paper.souls.SoulSiphonItems.held(siphonHand,");
        assertTrue(reconcile > 0 && reconcile < hand && hand < siphon && siphon - reconcile < 12,
                "reconcile, the hand, the siphon, together: " + reconcile + " " + hand + " " + siphon);
        // CHANGED 2026-12-20 (amendment 1, A2): the needle names the loop's read, since onRespawn's clear is a siphon call too.
        assertEquals(1, count(c, "souls.siphon(id, io.github.butterflysmp.rpg.paper.souls.SoulSiphonItems.held("), "once a pass");
        assertEquals(1, count(c, "WeaponItems.heldWeaponId(player, keys).flatMap(weapons::find).isPresent(),"));
        assertEquals(1, count(c, "io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.isBroken(siphonHand), keys, enchants));"));
    }

    /**
     * AMENDMENT 1, A2 (the seat, 2026-12-20): a respawn's register zeroes his harvesting until the restarted loop's first
     * pass, so the kept siphon is dropped in onRespawn, within two code lines of that register (H3 owns the line right
     * after it: HealthArrivalsWiringSignatureTest) and before the loop restarts.
     */
    @Test
    void aRespawnDropsTheKeptSiphonBesideTheStatsReset() throws IOException {
        List<String> c = code(Path.of("health", "PlayerHealthSystem.java"));
        int respawn = at(c, "public void onRespawn(Player player) {");
        int register = -1;
        for (int i = respawn; i < c.size(); i++) {
            if (c.get(i).contains("stats.register(id, CombatantStats.DEFAULT_PLAYER_BASE, true);")) { register = i; break; }
        }
        String clearLine = "if (souls != null) souls.siphon(id, io.github.butterflysmp.rpg.core.souls.SoulSiphon.Held.NONE);";
        int clear = at(c, clearLine);
        int loop = -1;
        for (int i = respawn; i < c.size(); i++) if (c.get(i).contains("startReconcileLoop(player);")) { loop = i; break; }
        assertTrue(respawn > 0 && respawn < register && register < clear && clear < loop && clear - register <= 2,
                "onRespawn, its register, the clear, the loop: " + respawn + " " + register + " " + clear + " " + loop);
        assertEquals(1, count(c, clearLine), "once, in onRespawn only");
    }

    /**
     * U4 (Hunger): the engine's soul grant reaches the souls service, and only through the sink bound once at enable; the
     * snapshot carries the custom max Hunger compares, NaN for an untracked body.
     */
    @Test
    void aCastsSoulsReachTheServiceThroughTheBoundSink() throws IOException {
        assertEquals(1, count(code(Path.of("RpgPlugin.java")), "adapters.souls().bind(souls::grant);"));
        assertEquals(1, count(code(Path.of("adapter", "PaperCombatWorld.java")), "return ctx.souls().grant(playerId, amount);"));
        assertEquals(1, count(code(Path.of("adapter", "BukkitCombatant.java")),
                // H1 (2026-11-29) appended bodyHeight after it, so the line now ends in a comma: anchored there, not loosened.
                "stats.tracks(entity.getUniqueId()) ? stats.max(entity.getUniqueId()) : Double.NaN,"));
    }

    /** S10: dev servers only, gated as mining is; and S1: the mana refill clears mana ALONE. */
    @Test
    void theDevCommandIsDevOnly_andTheRefillClearsManaAlone() throws IOException {
        List<String> c = code(Path.of("command", "RpgCommand.java"));
        int lit = at(c, ".then(Commands.literal(\"souls\")");
        assertTrue(lit > 0, "the literal");
        assertEquals(".requires(source -> MiningDevCommand.permitted(source.getSender().hasPermission(Permissions.DEV), devServer))",
                c.get(lit + 1).trim(), "gated on the line after the literal");
        assertEquals(1, count(c, "resources.clear(player.getUniqueId(), ResourceCost.DEFAULT_RESOURCE);"));
        assertEquals(0, count(c, "resources.clear(player.getUniqueId());"), "never the all-resources clear");
    }

    /** S5: the stop flushes souls into the cache before the profiles are saved. */
    @Test
    void theStopFlushesSoulsFirst() throws IOException {
        List<String> c = code(Path.of("RpgPlugin.java"));
        int flush = at(c, "if (souls != null) souls.saveAll();");
        int save = at(c, "profiles.saveAllAndClear().get(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS);");
        assertTrue(flush > 0 && flush < save, flush + " before " + save);
    }
}
