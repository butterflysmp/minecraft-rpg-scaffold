package io.github.butterflysmp.rpg.paper.loot;

import io.github.butterflysmp.rpg.paper.mining.MiningDevCommand;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WORLD DROPS' WIRING (the seat's loot brief, W3 to W10, 2026-12-15), held by SOURCE SCANS, because every joint here
 * needs a live server event, a {@code Player} or an {@code ItemStack} and there is no MockBukkit. Comments are stripped
 * first, so prose about a call never counts as the call. Each scan is listed UNREAD-IN-GAME until the gate.
 */
class WorldDropWiringSignatureTest {

    private static final Path P = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static String code(Path file) throws IOException {
        return Files.readString(P.resolve(file), StandardCharsets.UTF_8).replace("\r\n", "\n")
                .replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    /** The body of the first method whose header contains {@code header}, by brace matching. */
    private static String body(String code, String header) {
        int at = code.indexOf(header);
        assertTrue(at >= 0, "not found: " + header);
        int open = code.indexOf('{', at);
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(open, i + 1);
        }
        throw new AssertionError("unbalanced: " + header);
    }

    private static final Pattern ACQUIRE = Pattern.compile(
            "[^;{}]*\\b(GearItems\\.mint|EnchantRollItems\\.rollOnAcquire|GearScoreItems\\.stampOnAcquire)\\([^;]*;");

    private static List<String> acquisition(String body) {
        List<String> out = new ArrayList<>();
        Matcher m = ACQUIRE.matcher(body);
        while (m.find()) out.add(m.group().strip().replaceAll("\\s+", " "));
        return out;
    }

    private static int count(String hay, String needle) {
        int n = 0;
        for (int i = hay.indexOf(needle); i >= 0; i = hay.indexOf(needle, i + 1)) n++;
        return n;
    }

    /** W6: the world drop's mint is /rpg give's three statements, the same and in the same order. */
    @Test
    void theMintIsGivesOwnThreeStatements() throws IOException {
        List<String> give = acquisition(body(code(Path.of("command", "RpgCommand.java")), "private static int give("));
        List<String> mint = acquisition(body(code(Path.of("loot", "WorldDropMint.java")), "public static ItemStack mintFor("));
        assertEquals(List.of("ItemStack item = GearItems.mint(definition, adapters);",
                "EnchantRollItems.rollOnAcquire(item, definition, adapters);",
                "GearScoreItems.stampOnAcquire(item, definition, player, adapters);"), give, "give's three, read");
        assertEquals(give, mint, "the world drop mints and rolls exactly as /rpg give does");
    }

    /** W6, W10: the service mints only through WorldDropMint, once, in land(); the hooks and the command all land. */
    @Test
    void everyPathLandsThroughTheOneMint() throws IOException {
        String svc = code(Path.of("loot", "WorldDropService.java"));
        assertFalse(svc.contains("GearItems"), "the service never mints around WorldDropMint");
        assertEquals(1, count(svc, "WorldDropMint.mintFor("), "one mint call");
        assertTrue(body(svc, "public List<ItemStack> land(").contains("WorldDropMint.mintFor(def.get(), player, adapters)"));
        assertTrue(body(svc, "public void onDeath(").contains(
                "event.getDrops().addAll(land(e, killer.orElse(null), Found.NAMED, draw()));"));
        assertTrue(body(svc, "public void onChestLoot(").contains(
                "event.getLoot().addAll(land(e, player, found, draw()));"));
        assertTrue(body(svc, "public void onBarter(").contains(
                "event.getOutcome().addAll(land(e, player, Found.NEAREST, draw()));"));
        assertTrue(body(svc, "public String landForCommand(").contains(
                "land(e, caller, Found.COMMAND, WorldDrops.EVERY_RULE_LANDS)"), "the command runs the REAL landing");
        // W7: ours are ADDED. Nothing in the service clears, removes or sets vanilla's list.
        for (String banned : List.of(".clear()", ".remove(", "setLoot(", ".set(")) {
            assertFalse(svc.contains(banned), "the service touches vanilla's list: " + banned);
        }
    }

    /**
     * X1 (the seat's Amendment 1, M5a, 2026-12-15): the dev force switch is READ in ONE place, {@code draw()}, and each of
     * the three hooks draws through it exactly once and names no random source of its own. Mutation: a hook handed
     * {@code ThreadLocalRandom} again ignores the switch, and the hook pins above go red.
     */
    @Test
    void theForceSwitchIsReadOnlyInTheDraw() throws IOException {
        String svc = code(Path.of("loot", "WorldDropService.java"));
        assertEquals(1, count(svc, "forced ?"), "one read of the switch");
        assertEquals(1, count(svc, "forced = "), "one write, in force()");
        assertTrue(body(svc, "DoubleSupplier draw(").contains(
                "return forced ? WorldDrops.EVERY_RULE_LANDS : ThreadLocalRandom.current()::nextDouble;"));
        for (String hook : List.of("public void onDeath(", "public void onChestLoot(", "public void onBarter(")) {
            String b = body(svc, hook);
            assertEquals(1, count(b, "draw()"), hook + " draws once");
            assertFalse(b.contains("forced") || b.contains("ThreadLocalRandom") || b.contains("EVERY_RULE_LANDS"),
                    hook + " reads no switch and no random source of its own");
        }
        assertEquals(1, count(svc, "ThreadLocalRandom.current()::nextDouble"), "the real source is named once, in draw()");
    }

    /** W3: the death hook reads OUR credit and the mob_id tag, never vanilla's getKiller. */
    @Test
    void theDeathHookReadsOurCreditAndTheMobId() throws IOException {
        String death = body(code(Path.of("loot", "WorldDropService.java")), "public void onDeath(");
        assertTrue(death.contains("credit.killerOf(mob.getUniqueId())"));
        assertTrue(death.contains("has(adapters.keys().mobId, PersistentDataType.STRING)"));
        assertFalse(death.contains("getKiller"), "vanilla's lastHurtByPlayer is not our credit");
        String system = code(Path.of("health", "MobDeathSystem.java"));
        // 2026-12-18: the death runs inside FireKill.die (a fire kill dies alight), still inside the credit.
        // RESTATED 2026-12-20 (the seat's Looting brief, amendments 1 and 2): two deaths, both inside the credit. An
        // uncredited death keeps setHealth(0); a credited one dies by kill(source), its player named.
        assertEquals(1, count(system, "credit.during(mob.getUniqueId(), killer, () -> {\n"
                + "            FireKill.die(cooks, fireOf(mob), () -> {\n                if (killer == null) mob.setHealth(0);\n"
                + "                else mob.kill(byPlayer(killer));\n            });\n        });"));
        assertEquals(1, count(system, "mob.setHealth(0)"), "no death outside the credit");
        assertEquals(1, count(system, "mob.kill("), "no death outside the credit");
    }

    /** The three hooks are registered on RpgListeners, at the priorities the javadocs give, each handing to the service. */
    @Test
    void theThreeHooksAreListeners() throws IOException {
        String l = code(Path.of("listener", "RpgListeners.java"));
        assertTrue(l.contains("@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)\n"
                + "    public void onWorldDropDeath(EntityDeathEvent event) {\n"
                + "        if (worldDrops != null) worldDrops.onDeath(event);"));
        assertTrue(l.contains("@EventHandler(ignoreCancelled = true)\n"
                + "    public void onWorldDropChest(org.bukkit.event.world.LootGenerateEvent event) {\n"
                + "        if (worldDrops != null) worldDrops.onChestLoot(event);"));
        assertTrue(l.contains("@EventHandler(ignoreCancelled = true)\n"
                + "    public void onWorldDropBarter(org.bukkit.event.entity.PiglinBarterEvent event) {\n"
                + "        if (worldDrops != null) worldDrops.onBarter(event);"));
        assertTrue(l.contains("@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)\n"
                + "    public void onSummonDeathDrops("), "a summon's drops are still cleared AFTER ours (HIGHEST)");
    }

    /** RpgPlugin loads the rules, publishes them, binds the hooks to the death system's credit, and lands the command. */
    @Test
    void thePluginBindsItAll() throws IOException {
        String plugin = code(Path.of("RpgPlugin.java"));
        assertTrue(plugin.contains(".loadAll(new File(new File(contentDir, \"loot\"), \"world\"));"));
        assertTrue(plugin.contains("mobDeath.credit(), getLogger());"));
        assertTrue(plugin.contains("worldDrops.publish(worldDropRules);"));
        assertTrue(plugin.contains("listeners.bindWorldDrops(worldDrops);"));
        assertTrue(plugin.contains("(caller, kind, key) -> worldDrops.landForCommand(caller, kind, key)"));
        assertEquals(1, count(plugin, "registerEvents(listeners, this)"), "no new registration point");
    }

    /** W10: land is a child of the ONE gated loot node, and the gate refuses off a dev server. */
    @Test
    void theLandCommandIsDevOnly() throws IOException {
        String c = body(code(Path.of("command", "LootDevCommand.java")), "public static LiteralCommandNode<CommandSourceStack> build(");
        int gate = c.indexOf(".requires(source -> MiningDevCommand.permitted(source.getSender().hasPermission(Permissions.DEV), devServer))");
        int land = c.indexOf("Commands.literal(\"land\")");
        assertTrue(gate > 0 && land > gate, "land hangs under the gated node");
        assertEquals(1, count(c, ".requires("), "one gate, on the node");
        assertFalse(MiningDevCommand.permitted(true, false), "off a dev server: refused, even with the permission");
        assertFalse(MiningDevCommand.permitted(false, true));
        assertTrue(MiningDevCommand.permitted(true, true));
    }
}
