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
 * THE LAUNCH'S WIRING, READ FROM SOURCE (the seat's build brief, Solar Divergence part 2, PR 2, 2026-12-15). Every decision
 * is driven in core ({@code LaunchControlTest}); what a Bukkit-free test can only read is that the events reach it with
 * the right reason, and that the modifiers are added and removed in one place each. Comments are stripped before reading.
 */
class LaunchWiringTest {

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

    /** L3: the jump reaches the launch with HIS CURRENT INPUT's jump, at MONITOR, ignoring a cancelled jump. */
    @Test
    void l3_theJumpCarriesHisInput() throws IOException {
        String l = flat("listener", "RpgListeners.java");
        assertTrue(l.contains("@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void onLaunchJump("
                + "com.destroystokyo.paper.event.player.PlayerJumpEvent event) { if (launches != null)"
                + " launches.onJump(event.getPlayer(), event.getPlayer().getCurrentInput().isJump()); }"), LISTENERS);
        String service = flat("ultimate", "LaunchService.java");
        assertTrue(body(service, "public void onJump(Player p, boolean inputHoldsJump)")
                .contains("control.onJump(p.getUniqueId(), p.getLocation().getY(), inputHoldsJump);"), service);
    }

    /** L5, R5: a teleport, a world change and a glide's START each reach the launch, with their own reason. */
    @Test
    void l5_theInterruptionsReachTheLaunchWithTheirReasons() throws IOException {
        String l = flat("listener", "RpgListeners.java");
        assertTrue(body(l, "public void onLaunchTeleport(org.bukkit.event.player.PlayerTeleportEvent event)")
                .contains("launches.interrupt(event.getPlayer(), io.github.butterflysmp.rpg.core.ultimate.LaunchFlight.End.TELEPORT);"));
        assertTrue(body(l, "public void onLaunchWorldChange(org.bukkit.event.player.PlayerChangedWorldEvent event)")
                .contains("launches.interrupt(event.getPlayer(), io.github.butterflysmp.rpg.core.ultimate.LaunchFlight.End.WORLD_CHANGE);"));
        assertTrue(body(l, "public void onLaunchGlide(org.bukkit.event.entity.EntityToggleGlideEvent event)")
                .contains("if (launches != null && event.isGliding() && event.getEntity() instanceof Player p) {"
                        + " launches.interrupt(p, io.github.butterflysmp.rpg.core.ultimate.LaunchFlight.End.GLIDE); }"));
    }

    /** L7: at join, the launch strips him; and the plugin binds the launch into the listeners. */
    @Test
    void l7_aJoinStripsHim_andTheLaunchIsBound() throws IOException {
        String l = flat("listener", "RpgListeners.java");
        assertTrue(body(l, "public void onLaunchJoin(PlayerJoinEvent event)").contains("launches.onJoin(event.getPlayer());"));
        assertTrue(flat("RpgPlugin.java").contains("listeners.bindLaunches(ultimateWindows.launches());"));
    }

    /**
     * L7: EVERY PLACE A MODIFIER OF OURS IS ADDED, AGAINST A PLACE IT IS REMOVED. Each window key is added only in
     * {@code PlayerBody.add} and removed in {@code PlayerBody.remove}, both through the one {@code key(mod)} map, which
     * names all three; the core's strip takes off every {@code Mod} (LaunchControlTest.l7_*).
     */
    @Test
    void l7_everyAddIsPairedWithARemove() throws IOException {
        String all = allMain();
        String service = flat("ultimate", "LaunchService.java");
        for (String key : new String[]{"ultimateLaunch", "ultimateFloatGravity", "ultimateFloatDrag"}) {
            assertEquals(1, count(all, "keys()." + key), key + ": read only in LaunchService's key map");
            assertEquals(1, count(service, "adapters.keys()." + key + ";"), key);
        }
        String add = body(service, "public void add(UUID who, LaunchControl.Mod mod, double amount)");
        String remove = body(service, "public void remove(UUID who, LaunchControl.Mod mod)");
        assertEquals(1, count(add, "a.addTransientModifier(new AttributeModifier(key(mod), amount, AttributeModifier.Operation.ADD_NUMBER));"));
        assertTrue(add.contains("a.removeModifier(key(mod));"), "an add replaces, never stacks");
        assertTrue(remove.contains("if (a != null) a.removeModifier(key(mod));"));
        assertEquals(1, count(service, "addTransientModifier("), "one add in the launch");
        assertEquals(2, count(service, "removeModifier(key(mod))"), "the add's replace, and the remove");
        String attribute = body(service, "static Attribute attribute(LaunchControl.Mod mod)");
        assertTrue(attribute.contains("case LAUNCH -> Attribute.JUMP_STRENGTH; case FLOAT_GRAVITY -> Attribute.GRAVITY;"
                + " case FLOAT_DRAG -> Attribute.AIR_DRAG_MODIFIER;"), attribute);
        String keys = body(service, "private NamespacedKey key(LaunchControl.Mod mod)");
        assertTrue(keys.contains("case LAUNCH -> adapters.keys().ultimateLaunch; case FLOAT_GRAVITY -> adapters.keys().ultimateFloatGravity;"
                + " case FLOAT_DRAG -> adapters.keys().ultimateFloatDrag;"), keys);
    }

    /** L5: the step loop reads his ground and feet each tick on his own scheduler, and stops when core says so. */
    @Test
    void l5_theStepLoopIsOnHisThread() throws IOException {
        String step = body(flat("ultimate", "LaunchService.java"), "private void step(Player p, long id)");
        assertEquals("private void step(Player p, long id) { if (control.step(p.getUniqueId(), id, p.isOnGround(),"
                + " p.getLocation().getY())) { adapters.scheduler().onEntityLater(p, () -> step(p, id), 1); } }", step);
    }

    /** R2: slow falling is refused: nothing of the window's gives it. */
    @Test
    void r2_noSlowFalling() throws IOException {
        for (String f : new String[]{"LaunchService.java", "UltimateWindowService.java"}) {
            assertEquals(0, count(flat("ultimate", f), "SLOW_FALLING"), f);
        }
    }
}
