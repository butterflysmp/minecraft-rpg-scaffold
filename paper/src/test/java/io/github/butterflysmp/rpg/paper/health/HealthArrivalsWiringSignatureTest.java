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
 * LOGIN HEALTH'S WIRING (the seat's H1, H3, H4 and H6, 2026-12-03), read off the source with comments filtered, where a
 * unit row cannot reach: these joints need a live Player. {@code SoulsWiringSignatureTest}'s method.
 */
class HealthArrivalsWiringSignatureTest {

    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static List<String> code(Path p) throws IOException {
        return Files.readAllLines(MAIN.resolve(p), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList();
    }

    private static int at(List<String> c, String needle) {
        for (int i = 0; i < c.size(); i++) if (c.get(i).contains(needle)) return i;
        return -1;
    }

    private static int after(List<String> c, int from, String needle) {
        for (int i = from + 1; i < c.size(); i++) if (c.get(i).contains(needle)) return i;
        return -1;
    }

    private static long count(List<String> c, String needle) {
        return c.stream().filter(l -> l.contains(needle)).count();
    }

    private static final Path HEALTH = Path.of("health", "PlayerHealthSystem.java");

    /** H1: the profile's quit save captures his live health BEFORE the health system forgets him and clears the store. */
    @Test
    void theQuitSavesTheProfileBeforeTheHealthStateIsDropped() throws IOException {
        List<String> c = code(Path.of("listener", "RpgListeners.java"));
        int save = at(c, "profiles.onQuit(playerId);");
        int drop = at(c, "healthSystem.onQuit(playerId);");
        assertTrue(save > 0 && drop > 0 && save < drop, "the save, then the drop: " + save + " " + drop);
        List<String> h = code(HEALTH);
        int quit = at(h, "public void onQuit(UUID id) {");
        int forget = after(h, quit, "if (arrivals != null) arrivals.forget(id);");
        int clear = after(h, quit, "stats.clear(id);");
        assertTrue(quit > 0 && forget == quit + 1 && clear == quit + 2, "forget, then clear: " + quit + " " + forget + " " + clear);
    }

    /** H3: the pass reads "loaded" BEFORE any source of his max, and restores LAST, after every reconcile. */
    @Test
    void thePassReadsLoadedFirstAndRestoresLast() throws IOException {
        List<String> c = code(HEALTH);
        int loop = at(c, "RepeatingTask.start(target, RECONCILE_PERIOD_TICKS, \"health-reconcile\", () -> {");
        int loaded = after(c, loop, "boolean arrivalInputsLoaded = arrivalInputsLoaded(id);");
        int accessories = after(c, loop, "AccessoryContributions fromAccessories = accessoryContributions(id);");
        int fragments = after(c, loop, "FragmentContributions fromFragments = fragmentContributions(id);");
        int level = after(c, loop, "LevelBonus fromLevel = levelBonus(id);");
        int max = after(c, loop, "stats.reconcileMaxModifiers(id,");
        int armorBar = after(c, loop, "ArmorBarOverride.apply(player, keys, stats.defenseValue(id), worn.nativeArmor());");
        int restore = after(c, loop, "arriving.afterPass(id, player.getName(), arrivalInputsLoaded).isPresent()");
        int render = after(c, restore, "renderArrival(player);");
        int done = after(c, restore, "return true;");
        assertTrue(loop > 0 && loaded == loop + 1, "the first line of the body: " + loop + " " + loaded);
        assertTrue(loaded < accessories && accessories < fragments && fragments < level && level < max,
                "loaded before every source: " + loaded + " " + accessories + " " + fragments + " " + level + " " + max);
        assertTrue(max < armorBar && armorBar < restore && restore < render && render < done,
                "the restore after every reconcile, then the render: " + armorBar + " " + restore + " " + render + " " + done);
        assertEquals(1, count(c, ".afterPass("), "one restore site");
    }

    /** H3: the loaded check names all three stores. */
    @Test
    void loadedMeansProfileAccessoriesAndBuild() throws IOException {
        List<String> c = code(HEALTH);
        int m = at(c, "private boolean arrivalInputsLoaded(UUID id) {");
        assertTrue(m > 0);
        String body = String.join("\n", c.subList(m, m + 4));
        assertTrue(body.contains("profiles.profile(id).isPresent()"), body);
        assertTrue(body.contains("accessories.service().accessories(id).isPresent()"), body);
        assertTrue(body.contains("stones.builds().build(id).isPresent()"), body);
    }

    /** H3: the window opens right after each register; H4: the death branch is as it was, and the window sees it first. */
    @Test
    void theWindowOpensAtEachRegister_andTheDeathPathIsUntouched() throws IOException {
        List<String> c = code(HEALTH);
        int join = at(c, "public void onJoin(Player player) {");
        assertEquals(join + 2, after(c, join, "stats.register(id, CombatantStats.DEFAULT_PLAYER_BASE, true);"));
        assertEquals(join + 3, after(c, join, "arrivals.begin(id, io.github.butterflysmp.rpg.core.combat.stat.HealthArrival.Cause.JOIN);"));
        int respawn = at(c, "public void onRespawn(Player player) {");
        assertEquals(respawn + 2, after(c, respawn, "stats.register(id, CombatantStats.DEFAULT_PLAYER_BASE, true);"));
        assertEquals(respawn + 3, after(c, respawn,
                "arrivals.begin(id, io.github.butterflysmp.rpg.core.combat.stat.HealthArrival.Cause.RESPAWN);"));

        int change = at(c, "public void onChange(HealthChange change) {");
        int observe = after(c, change, "if (open != null) open.observe(change);");
        int zero = after(c, change, "if (change.reachedZero()) {");
        assertTrue(observe > change && observe < zero, "observed before the death branch: " + observe + " " + zero);
        assertTrue(c.get(zero + 1).contains("scheduler.onEntity(player, () -> player.setHealth(0));"), c.get(zero + 1));
        assertEquals("return;", c.get(zero + 2).trim());
    }

    /** H1, H6: one live-fields bind, from the one registration point; the selftest's hold and release. */
    @Test
    void theBindsAndTheSelftestHold() throws IOException {
        List<String> p = code(Path.of("RpgPlugin.java"));
        assertEquals(1, count(p, "profiles.bindLiveFields(healthArrivals::liveFields);"));
        assertEquals(1, count(p, "this.healthSystem.bindArrivals(healthArrivals);"));
        assertEquals(1, count(p, "healthSystem.arrivals().ifPresent(selfTest::bindArrivals);"));
        List<String> r = code(Path.of("selftest", "SelfTestRun.java"));
        int take = at(r, "snapshot = SelfTestSnapshot.take(");
        int hold = after(r, take, "a.hold(player.getUniqueId(), snapshot.health(), snapshot.mana())");   // M6: and his mana
        assertTrue(take > 0 && hold > take && hold < take + 6, "the hold right after the capture: " + take + " " + hold);
        assertEquals(1, count(r, "() -> service.arrivals().ifPresent(a -> a.release(player.getUniqueId())));"));
    }

    /**
     * M5 and M6 (2026-12-05): production builds the MANA-CARRYING arrivals, once, with the pool; and the quit's save
     * captures his mana BEFORE the pool is cleared (cleared first, the pool reads full and every quit saves full mana:
     * {@code ManaArrivalsTest.theOtherOrderWouldSaveFull_whichIsWhyTheQuitWasReordered}).
     */
    @Test
    void manaIsCarried_andTheQuitSavesBeforeThePoolIsCleared() throws IOException {
        List<String> p = code(Path.of("RpgPlugin.java"));
        assertEquals(1, count(p, "stats, profiles, getLogger()::info, Bukkit::getCurrentTick, resources);"));
        assertEquals(1, count(p, "new io.github.butterflysmp.rpg.paper.health.HealthArrivals("), "one construction");
        List<String> c = code(Path.of("listener", "RpgListeners.java"));
        int souls = at(c, "healthSystem.souls().ifPresent(s -> s.onQuit(playerId));");
        int save = at(c, "profiles.onQuit(playerId);");
        int clear = at(c, "resources.clear(playerId);");
        assertTrue(souls > 0 && souls < save && save < clear, "souls, the save, then the pool: " + souls + " " + save + " " + clear);
        assertEquals(1, count(c, "resources.clear(playerId);"), "one clear of his pools");
    }
}
