package io.github.butterflysmp.rpg.paper.ultimate;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE ATTACK'S WIRING, READ FROM SOURCE (the seat's build brief, Solar Divergence part 3, 2026-12-15). Every decision is
 * driven in core ({@code WindowAttacksTest}, {@code SolarDivergenceCastTest}); what a Bukkit-free test can only read is that
 * the fire hook fires it, the burst hops onto his thread, the blast is the engine's at the point core names, the stamps
 * reach Strength, and R10's events reach it with their reasons. Comments are stripped before reading.
 */
class AttackWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    private static String flat(String... parts) throws IOException {
        return flat(PAPER.resolve(Path.of("", parts)));
    }

    private static String body(String code, String head) {
        int at = code.indexOf(head);
        assertTrue(at >= 0, "not found: " + head);
        int depth = 0;
        for (int i = code.indexOf('{', at); i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(at, i + 1);
        }
        throw new AssertionError("unbalanced: " + head);
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) n++;
        return n;
    }

    private static String allMain() throws IOException {
        StringBuilder all = new StringBuilder();
        try (Stream<Path> files = Files.walk(PAPER)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).sorted().toList()) all.append(flat(p)).append('\n');
        }
        return all.toString();
    }

    private static final String LISTENERS = "listener/RpgListeners.java";

    /** F1: the window's fire hook fires the attack; the attack is a hold of every window, after the launch. */
    @Test
    void f1_theFireHookFiresTheAttack_andTheAttackIsAHold() throws IOException {
        String s = flat("ultimate", "UltimateWindowService.java");
        assertEquals("public void fired(Player player) { attacks.fired(player); }", body(s, "public void fired(Player player)"));
        assertTrue(s.contains("holds.add(launches.control()); this.attacks = new AttackService(adapters, launches.control(), trace);"
                + " holds.add(attacks.attacks()); this.windows = new UltimateWindows(holds, trace);"
                + " launches.bindWindows(windows); attacks.bindWindows(windows);"), s);
        String a = flat("ultimate", "AttackService.java");
        String fired = body(a, "void fired(Player p)");
        assertTrue(fired.contains("long attack = attacks.fired(id);"), fired);
        assertTrue(fired.contains("adapters.scheduler().onEntityLater(p, () -> attacks.fizzle(id, attack), attacks.fizzleTicks(id));"), fired);
    }

    /**
     * F1, F3: the fireball is cast as every stone cast is (his snapshot and his eye's aim, the engine run at his eye's
     * region), and its burst report does NOTHING on the burst's thread but hop onto his.
     */
    @Test
    void f3_theFireballIsAStoneCast_andItsReportOnlyHopsOntoHisThread() throws IOException {
        String fireball = body(flat("ultimate", "AttackService.java"), "public void fireball(UUID who, long attack, AbilityDefinition fireball)");
        assertTrue(fireball.contains("BukkitCombatant.snapshot(p, adapters.stats(), adapters.keys()), ViewAim.of(eye), false);"), fireball);
        assertTrue(fireball.contains("adapters.scheduler().onRegion(eye, () -> new CastExecutor(new PaperCombatWorld(p.getWorld(), adapters))"
                + " .onBurst((point, cause) -> adapters.scheduler().onEntity(p, () -> service.burst(p, attack, point, cause)))"
                + " .execute(success));"), fireball);
    }

    /** F4: the crash begins and steps on his thread, from his live feet and his ground reading, one step a tick. */
    @Test
    void f4_theCrashStepsOnHisThreadFromHisLiveFeet() throws IOException {
        String a = flat("ultimate", "AttackService.java");
        assertEquals("private void burst(Player p, long attack, Vec3 point, String cause) { if (attacks.burst(p.getUniqueId(),"
                + " attack, point, cause, feet(p), p.isOnGround())) { adapters.scheduler().onEntityLater(p, () -> step(p, attack), 1); } }",
                body(a, "private void burst(Player p, long attack, Vec3 point, String cause)"));
        assertEquals("private void step(Player p, long attack) { if (attacks.step(p.getUniqueId(), attack, feet(p), p.isOnGround())) {"
                + " adapters.scheduler().onEntityLater(p, () -> step(p, attack), 1); } }", body(a, "private void step(Player p, long attack)"));
        assertTrue(body(a, "public void push(UUID who, Vec3 velocity)")
                .contains("p.setVelocity(new Vector(velocity.x(), velocity.y(), velocity.z()));"));
        assertTrue(body(a, "public void armLanding(UUID who, LandingHook hook)")
                .contains("adapters.safeLandings().arm(p, adapters.scheduler(), hook);"));
    }

    /** F5: the blast is the engine's one instant front at the point core names (his feet), never re-read here. */
    @Test
    void f5_theBlastIsTheEnginesAtThePointCoreNames() throws IOException {
        String blast = body(flat("ultimate", "AttackService.java"), "public void blast(UUID who, AbilityDefinition crash, Vec3 at)");
        assertTrue(blast.contains("new CastExecutor(new PaperCombatWorld(p.getWorld(), adapters)).blastAt(success, at);"), blast);
        // RESTATED 2026-12-18 (K1: + skreel_spear, K2): was 1, "the crash is blastAt's only caller". The Skreel Spear's pounce
        // lands through the same instant front (PounceService.land), so there are two callers, the crash and the landing.
        assertEquals(2, count(allMain(), ".blastAt("), "the crash and the pounce's landing are blastAt's only callers");
        assertEquals(1, count(flat("weapon", "PounceService.java"), ".blastAt("), "the second caller is the pounce's landing");
    }

    /** R12: two stamp sites, the swing and the ultimate's bursts; the plugin binds the stamps to the attack. */
    @Test
    void r12_theBurstsRestampStrength() throws IOException {
        String all = allMain();
        assertEquals(2, count(all, "pool.restamp(") , "the swing's and the ultimate's");
        String stamps = flat("weapon", "StrengthStamps.java");
        assertTrue(body(stamps, "public void onUltimate(UUID id, String name, String abilityId, String why)")
                .contains("double value = pool.restamp(id, MeleeStrength.RESOURCE);"));
        assertTrue(body(flat("ultimate", "AttackService.java"), "public void restamp(UUID who, String why)")
                .contains("strength.onUltimate(who, name(who), ability, why);"));
        String plugin = flat("RpgPlugin.java");
        assertEquals(1, count(plugin, "ultimateWindows.attacks().bindStrength(strengthStamps);"));
        assertEquals(1, count(plugin, "listeners.bindAttacks(ultimateWindows.attacks());"));
    }

    /** R10: a teleport, a world change and a mount reach the attack with their reasons. */
    @Test
    void r10_theInterruptionsReachTheAttackWithTheirReasons() throws IOException {
        String l = flat(LISTENERS);
        assertTrue(l.contains("@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void onAttackTeleport("));
        assertTrue(body(l, "public void onAttackTeleport(org.bukkit.event.player.PlayerTeleportEvent event)")
                .contains("attacks.interrupt(event.getPlayer(), io.github.butterflysmp.rpg.core.ultimate.WindowAttacks.Interrupt.TELEPORT);"));
        assertTrue(body(l, "public void onAttackWorldChange(org.bukkit.event.player.PlayerChangedWorldEvent event)")
                .contains("attacks.interrupt(event.getPlayer(), io.github.butterflysmp.rpg.core.ultimate.WindowAttacks.Interrupt.WORLD_CHANGE);"));
        assertTrue(l.contains("@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void onAttackMount("));
        String mount = body(l, "public void onAttackMount(org.bukkit.event.entity.EntityMountEvent event)");
        assertTrue(mount.contains("event.getEntity() instanceof Player him"), mount);
        assertTrue(mount.contains("attacks.interrupt(him, io.github.butterflysmp.rpg.core.ultimate.WindowAttacks.Interrupt.PASSENGER);"), mount);
    }
}
