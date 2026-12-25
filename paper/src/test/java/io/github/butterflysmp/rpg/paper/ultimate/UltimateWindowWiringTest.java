package io.github.butterflysmp.rpg.paper.ultimate;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WINDOW'S WIRING, READ FROM SOURCE (the seat's build brief, Solar Divergence part 2, PR 1, 2026-12-15). The machine
 * and its holds are proved in core ({@code UltimateWindowTest}, {@code UltimateWindowsTest}); what a Bukkit-free test can
 * only read is where the stone asks it, and that every exit reaches it. Comments are stripped before reading.
 */
class UltimateWindowWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static String flat(String... parts) throws IOException {
        List<String> code = Files.readAllLines(PAPER.resolve(Path.of("", parts)), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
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

    private static final String TAKEOVER = "switch (io.github.butterflysmp.rpg.core.ultimate.WindowTakeover.decide("
            + "windows.windows().isOpen(playerId), slot, windows.windows().canFire(playerId))) {"
            + " case PASS -> { } case SWALLOW -> { return; }"
            + " case FIRE -> { if (windows.windows().fire(playerId)) windows.fired(player); return; } }";

    /**
     * W4, R7: the takeover is the FIRST thing the stone's cast does, before the loadout and before the recast tracker, so a
     * swallowed LEFT, ultimate key or recast follow-up never reaches either. Swallows return silently (no notice).
     */
    @Test
    void w4_theTakeoverIsFirst_beforeTheRecastTracker() throws IOException {
        String cast = body(flat("build", "StoneCaster.java"), "private void cast(Player player, LoadoutSlot slot, long inputTick)");
        assertEquals(1, count(cast, TAKEOVER), cast);
        int takeover = cast.indexOf(TAKEOVER);
        int tracker = cast.indexOf("tracker.input(");
        int loadout = cast.indexOf("profiles.");
        assertTrue(tracker > 0 && takeover < tracker, "the takeover precedes the recast tracker: " + cast);
        assertTrue(loadout > 0 && takeover < loadout, "the takeover precedes the loadout: " + cast);
        assertEquals("private void cast(Player player, LoadoutSlot slot, long inputTick) { UUID playerId = player.getUniqueId(); "
                        + TAKEOVER,
                cast.substring(0, ("private void cast(Player player, LoadoutSlot slot, long inputTick) { UUID playerId ="
                        + " player.getUniqueId(); ").length() + TAKEOVER.length()),
                "nothing runs between his id and the takeover");
    }

    /** W1: a successful window cast (cost spent, cooldown started by the service) opens the window and is never run. */
    @Test
    void w1_aWindowCastOpensTheWindowInsteadOfRunning() throws IOException {
        String caster = flat("build", "StoneCaster.java");
        assertEquals(1, count(caster, "if (success.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Window"
                // RESTATED 2026-12-21 (Levitate, update 7 piece o): a decoy arm between the window's and the run; was "...window); } else { run(...); }".
                + " window) { windows.open(player, success.ability(), window); } else if (success.ability().cast() instanceof"
                // RESTATED 2026-12-24 (u8/l-gunslinger): and a rapid_fire arm after the decoy's.
                + " io.github.butterflysmp.rpg.core.ability.CastSpec.Decoy decoy) { decoys.start(player, decoy); } else if"
                + " (success.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.RapidFire faster) {"
                + " rapidFire.start(player, faster); } else { run(player, eye, success); }"), caster);
        // Two runs: the ordinary cast's else arm, and a recast follow-up's. A follow-up can never be a window: AspectLoader
        // refuses it at load (WindowCastContentTest.w1_aRecastsFollowUpMayNotBeAWindow), and the engine's arm throws.
        assertEquals(2, count(caster, "run(player, eye, success);"), caster);
        assertEquals(1, count(caster, "case CastResult.Success success -> run(player, eye, success);"), caster);
    }

    /** W2, W3: his death and his quit end his window, through the stone's own hooks, which RpgListeners already calls. */
    @Test
    void w2_deathAndQuitEndTheWindow() throws IOException {
        String caster = flat("build", "StoneCaster.java");
        assertTrue(body(caster, "public void forget(UUID playerId)").contains("windows.onQuit(playerId);"));
        assertTrue(body(caster, "public void onDeath(UUID playerId)").contains("windows.onDeath(playerId);"));
        String plugin = flat("RpgPlugin.java");
        assertTrue(body(plugin, "public void onDisable()").contains("if (ultimateWindows != null) ultimateWindows.onDisable();"));
        String listeners = flat("listener", "RpgListeners.java");
        assertTrue(listeners.contains("stoneCaster.forget(") && listeners.contains("stoneCaster.onDeath("),
                "the stone's hooks are called: " + "forget=" + listeners.contains("stoneCaster.forget(")
                        + " onDeath=" + listeners.contains("stoneCaster.onDeath("));
    }

    /** W3: the reduction, then the bar, then (PR 2) the launch: one list, one store, opened and closed by it alone. */
    @Test
    void w3_theHoldsAreOneListInOneStore() throws IOException {
        String service = flat("ultimate", "UltimateWindowService.java");
        String ctor = body(service, "public UltimateWindowService(AdapterContext adapters, ElementRegistry elements)");
        // PR 2: the launch joined the list, and the store and the launch share one trace. Was " holds.addAll(extra);".
        // 2026-12-15 (Solar Divergence part 3): the attack joined it, after the launch. Was " holds.add(launches.control());
        // this.windows = new UltimateWindows(holds, trace); launches.bindWindows(windows);".
        assertTrue(ctor.contains("holds.add(new ReductionHold(adapters.reductions())); holds.add(new WindowBars(new BossBarSink(elements)));"
                + " holds.add(launches.control()); this.attacks = new AttackService(adapters, launches.control(), trace);"
                + " holds.add(attacks.attacks()); this.windows = new UltimateWindows(holds, trace); launches.bindWindows(windows);"
                + " attacks.bindWindows(windows);"),
                ctor);
        assertEquals(1, count(service, "new UltimateWindows("));
        assertEquals(0, count(service, "openUltimate("), "the reduction opens only through its hold");
        assertEquals(0, count(service, ".close("), "...and closes only through the store");
    }

    /** W5: ten notches, the content's bar colour, the element's own text colour. */
    @Test
    void w5_theBarsLook() throws IOException {
        // RESTATED 2026-12-22 (Inferno, I8): the window's show now hands its context's element and bar colour to the
        // sink's show from parts, which Inferno's ring also calls; the look is read in that body, and the hand-off here.
        String service = flat("ultimate", "UltimateWindowService.java");
        String window = body(service, "public void show(UUID who, String text, float progress, WindowContext ctx)");
        assertTrue(window.contains("show(who, text, progress, ctx.element(), ctx.spec().barColor());"), window);
        String show = body(service, "public void show(UUID who, String text, float progress, String element, String barColor)");
        assertTrue(show.contains("TextColor colour = elements.find(element).map(ElementColour::of).orElse(null);"), show);
        assertTrue(show.contains("BossBar.Color.NAMES.value(barColor)"), show);
        assertTrue(show.contains("BossBar.Overlay.NOTCHED_10"), show);
    }

    /** W6: the trace lines are gated on the existing switch. */
    @Test
    void w6_theTraceIsUnderTheSwitch() throws IOException {
        String service = flat("ultimate", "UltimateWindowService.java");
        assertTrue(service.contains("line -> { if (adapters.mobTrace().getAsBoolean()) adapters.log().info(line); }"), service);
    }
}
