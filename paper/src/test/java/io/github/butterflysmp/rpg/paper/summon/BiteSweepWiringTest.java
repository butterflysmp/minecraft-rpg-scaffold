package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S1 to S5 (the seat's fix-round brief, 2026-12-08): THE BITE SWEEP. The rule "does this weapon's summon bite" is core's
 * ({@code SummonBiteTest.s2_…}) and is executed here on the SHIPPED content; the rest needs a server, so it is pinned by
 * source scans anchored on whole trimmed statements, each found exactly once, as {@code SummonRideWiringTest} does.
 */
class BiteSweepWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static List<String> lines(String... path) throws IOException {
        return Files.readAllLines(PAPER.resolve(Path.of("", path)), StandardCharsets.UTF_8).stream().map(String::trim)
                .toList();
    }

    private static int at(List<String> l, String exact) {
        int found = -1;
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).equals(exact)) {
                assertEquals(-1, found, "once: " + exact);
                found = i;
            }
        }
        assertTrue(found >= 0, "present: " + exact);
        return found;
    }

    private static boolean comment(String s) {
        return s.startsWith("*") || s.startsWith("/*") || s.startsWith("//");
    }

    private static Logger quiet() {
        Logger log = Logger.getLogger("BiteSweepWiringTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    // ---- S2: its own group, at mint, healed at the bite ----

    @Test
    void s2_onTheShippedContent_onlyTheBoneWhistleBites_notTheBoneClub() {
        WeaponRegistry weapons = new WeaponLoader(quiet()).loadAll(CONTENT.resolve("weapons").toFile());
        SummonRegistry summons = new SummonLoader(quiet(), e -> true).loadAll(CONTENT.resolve("summons").toFile());
        List<String> biting = new ArrayList<>();
        for (WeaponDefinition w : weapons.all()) if (BiteSweep.bites(w, summons::find)) biting.add(w.id());
        assertEquals(List.of("bone_whistle"), biting, "the one weapon whose summon bites");
        assertFalse(BiteSweep.bites(weapons.find("bone_club").orElseThrow(), summons::find), "the Bone Club never sweeps with it");
        assertTrue(weapons.all().size() > 10, "control: the walk saw the shipped weapons (" + weapons.all().size() + ")");
    }

    @Test
    void s2_theGroupIsTheBitesOwn_stampedAtMintForABitingWeapon_byQuiverSweepsMethod_andHealedAtTheBite() throws IOException {
        List<String> k = lines("adapter", "Keys.java");
        at(k, "return new NamespacedKey(plugin, \"summon_bite_\" + weaponId);");
        at(k, "return new NamespacedKey(plugin, \"quiver_reload_\" + weaponId);");   // control: a different name

        List<String> w = lines("weapon", "WeaponItems.java");
        int reload = at(w, "if (weapon.usesRounds()) {");   // 2026-12-23: was hasReload(), which a bow no longer answers
        int bite = at(w, "} else if (adapters.biteSweep().bites(weapon.id())) {");
        at(w, "io.github.butterflysmp.rpg.paper.summon.BiteSweep.ensureGroup(meta, weapon.id(), keys);");
        assertTrue(reload < bite);

        List<String> q = lines("weapon", "QuiverSweep.java");
        int head = at(q, "public static void ensureGroup(ItemMeta meta, NamespacedKey group) {");
        assertEquals("cooldown.setCooldownSeconds(GROUP_ONLY_SECONDS);", q.get(head + 2), "zero ticks of its own, every call");
        assertEquals("cooldown.setCooldownGroup(group);", q.get(head + 3));

        List<String> b = lines("summon", "BiteSweep.java");
        at(b, "QuiverSweep.ensureGroup(meta, keys.summonBiteGroup(weaponId));");
        at(b, "if (QuiverSweep.declares(held.getItemMeta(), keys.summonBiteGroup(weaponId))) return false;");
        at(b, "held.editMeta(meta -> ensureGroup(meta, weaponId, keys));");

        List<String> p = Files.readAllLines(PAPER.resolve("RpgPlugin.java"), StandardCharsets.UTF_8).stream().map(String::trim).toList();
        at(p, "adapters.biteSweep().bind(weaponId -> weapons.find(weaponId)");
    }

    // ---- S1, S3: re-derived at the bite, the mount and the switch; cleared at every dismount ----

    @Test
    void s1_s3_theSweepIsReDerivedFromTheBiteClock_atTheBiteTheMountAndTheSwitch_andClearedAtEveryDismount() throws IOException {
        List<String> l = lines("summon", "SummonRides.java");
        int refused = at(l, "ctx.log().info(SummonTrace.biteRefused(summon.get(), vec(body.getLocation()), remaining, now));");
        assertEquals("return true;", l.get(refused + 1), "S1: a refused click shows nothing new");
        int lands = at(l, "SummonBites.bite(ctx, summon.get(), def.get().bite().get(), body, body.getEyeHeight(),");
        int heal = at(l, "BiteSweep.heal(him.getInventory().getItemInMainHand(), summon.get().weaponId(), ctx.keys());   // S2: one minted before");
        int shown = at(l, "sweep(him, id, now);   // S1: the sweep for the clock the bite just started");
        assertTrue(lands < heal && heal < shown, "S1: after the bite started the clock; healed before it is shown");
        int notice = at(l, "notice(him, ride, now);   // R14");
        assertEquals("sweep(him, id, now);   // S3: re-derived at the mount", l.get(notice + 1));
        at(l, "BiteSweep.show(him, summon.get().weaponId(), ctx.keys(),");
        at(l, "ctx.summons().biteRemaining(id, now, def.get().attackCadenceTicks()));");
        at(l, "if (def.isEmpty() || def.get().bite().isEmpty()) return;");
        at(l, "sweep(him, r.get().body(), Bukkit.getCurrentTick());");
        at(l, ".filter(summon.get().weaponId()::equals).isEmpty()) return;");
        // cleared: a vanilla dismount from the store's summon; a removal (which forgot it first) in the eject
        int clear = at(l, "ctx.summons().of(vehicle.getUniqueId()).ifPresent(s -> BiteSweep.clear(him, s.weaponId(), ctx.keys()));   // S3: cleared");
        int drop = at(l, "ctx.summons().dismounted(rider);");
        assertTrue(drop < clear, "after his ride is dropped, before the line");
        int taken = at(l, "ctx.summons().takeEjecting(rider.getUniqueId());");
        assertEquals("BiteSweep.clear(rider, weaponId, ctx.keys());   // S3: a removal forgot the summon before this, so it clears here",
                l.get(taken + 1));
        List<String> ls = lines("listener", "RpgListeners.java");
        int held = at(ls, "public void onHeldItemChange(PlayerItemHeldEvent event) {");
        int sw = at(ls, "summons.rides().heldChanged(event.getPlayer(), inventory.getItem(event.getNewSlot()));");
        assertTrue(held < sw && sw < held + 12, "S3: in the slot-change handler, from the NEW slot");
        // nothing else sets it
        long shows = Stream.of(lines("summon", "SummonRides.java"), lines("summon", "SummonBites.java"),
                        lines("summon", "SummonService.java"), lines("listener", "RpgListeners.java"))
                .flatMap(List::stream).filter(s -> !comment(s)).filter(s -> s.contains("BiteSweep.show(")).count();
        assertEquals(1, shows, "one writer of the sweep: sweep(), re-derived each time");
    }

    // ---- S4: it cannot block "Call the Wolf" ----

    /** Code lines of {@code l} that read a player's item cooldown or the interact event's item verdict. */
    static List<String> cooldownReads(List<String> l) {
        return l.stream().filter(s -> !comment(s)).filter(s -> s.contains(".getCooldown(") || s.contains(".hasCooldown(")
                || s.contains("isOnCooldown(") || s.contains("getCooldowns(")).toList();
    }

    /**
     * S4 (READ on 26.3, the reads account's J1): the interact event comes before vanilla's cooldown check on the air path,
     * and on the block path it is raised with only {@code useItemInHand} DENY. So "Call the Wolf" casts under the sweep as
     * long as OUR path reads no cooldown and no item verdict. Red if either is ever added. The selftest's own probes are
     * outside the cast path and excluded by name.
     */
    @Test
    void theCastPathReadsNoItemCooldown_soTheSweepCannotBlockCallTheWolf() throws IOException {
        assertEquals(List.of("player.getCooldown(key) > 0"), cooldownReads(List.of("// p.getCooldown(x)", "player.getCooldown(key) > 0")),
                "control: the scan finds a read, and skips a comment");
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(PAPER)) {
            for (Path f : files.filter(x -> x.toString().endsWith(".java")).toList()) {
                if (f.startsWith(PAPER.resolve("selftest"))) continue;
                for (String s : cooldownReads(Files.readAllLines(f, StandardCharsets.UTF_8).stream().map(String::trim).toList())) {
                    found.add(f.getFileName() + ": " + s);
                }
            }
        }
        assertEquals(List.of(), found, "no item-cooldown read outside the selftest");
        List<String> ls = lines("listener", "RpgListeners.java");
        int head = at(ls, "public void onRightClick(PlayerInteractEvent event) {");
        assertEquals("@EventHandler", ls.get(head - 1), "not ignoreCancelled: a DENY'd or cancelled click still casts");
        int attempt = -1;
        for (int i = head; i < ls.size() && attempt < 0; i++) if (ls.get(i).contains("WeaponFire.attempt(event.getPlayer(), \"right_click\"")) attempt = i;
        assertTrue(attempt > head, "the cast is in onRightClick");
        for (String s : ls.subList(head, attempt)) {
            if (comment(s)) continue;
            assertFalse(s.contains("useItemInHand()") || s.contains("event.isCancelled()"), "read before the cast: " + s);
        }
    }

    // ---- S5: nothing saved, no attack speed, no lore ----

    @Test
    void s5_nothingSaved_noAttackSpeedKey() throws IOException {
        List<String> b = lines("summon", "BiteSweep.java");
        assertEquals(0, b.stream().filter(s -> !comment(s)).filter(s -> s.contains("PersistentData") || s.contains("Lore")
                || s.contains("lore(")).count(), "the sweep writes no PDC and no lore");
        String yml = Files.readString(CONTENT.resolve(Path.of("weapons", "bone_whistle.yml")), StandardCharsets.UTF_8);
        assertFalse(yml.contains("attack_speed"), "Ben: \"no don't change the attack speed\"");
        assertTrue(yml.contains("cooldown_ticks: 400"), "control: the file was read");
    }
}
