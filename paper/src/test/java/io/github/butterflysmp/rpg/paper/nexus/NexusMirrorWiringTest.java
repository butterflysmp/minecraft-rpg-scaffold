package io.github.butterflysmp.rpg.paper.nexus;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE QUIVER MIRROR'S WIRING, READ FROM SOURCE (the seat's ruling 1 and rulings B, E, 2026-11-22). The decision is core's
 * ({@code QuiverMirror}, {@code MirrorShot}); what no unit test can drive is WHEN it is asked and what is done with the
 * answer, because every hook is a Bukkit event. So each hook is pinned in the METHOD that must hold it, bounded by that
 * method's own closing brace (never a line count, which drifts with the javadoc around it).
 *
 * <p>The server halves are GATE-vanilla-bows' AUTO mirror rows; the off hand and an autosave are UNREAD BY DESIGN.
 */
class NexusMirrorWiringTest {

    private static final String P = "src/main/java/io/github/butterflysmp/rpg/paper/";

    private static String source(String file) throws IOException {
        return Files.readString(Path.of(P + file), StandardCharsets.UTF_8).replace("\r", "");
    }

    /** The body of the method whose declaration contains {@code signature}: up to its own 4-space closing brace. */
    private static String body(String file, String signature) throws IOException {
        String src = source(file);
        int at = src.indexOf(signature);
        assertTrue(at > 0, file + ": '" + signature + "' is not found -- the scan is blind");
        int end = src.indexOf("\n    }\n", at);
        assertTrue(end > at, file + ": no closing brace after '" + signature + "'");
        return src.substring(at, end);
    }

    private static void holds(String file, String signature, String needle) throws IOException {
        String body = body(file, signature);
        assertTrue(body.contains(needle), file + " " + signature + " must hold: " + needle);
    }

    /** CONTROL: the bounding helper stops at the method's own end, so a needle from the NEXT method is not found. */
    @Test
    void theBodyHelperIsBoundedByTheMethod() throws IOException {
        String spend = body("weapon/Quivers.java", "public static void spendRounds(");
        assertTrue(!spend.contains("public static boolean beginReload("), "the helper ran past spendRounds' end");
    }

    /** Ruling 1: re-drawn after a shot, at reload begin and at reload end. */
    @Test
    void theQuiverRedrawsAfterAShotAndAtBothEndsOfAReload() throws IOException {
        String redraw = "NexusMirror.redraw(player, adapters);";
        holds("weapon/Quivers.java", "public static void spendRounds(", redraw);
        holds("weapon/Quivers.java", "public static boolean beginReload(", redraw);
        holds("weapon/Quivers.java", "private static void finishReload(", redraw);
    }

    /** Ruling 1: re-drawn at a held change, join and respawn; the star put back at quit (ruling E). */
    @Test
    void theListenersRedrawAtHeldChangeJoinAndRespawnAndRestoreAtQuit() throws IOException {
        String l = "listener/RpgListeners.java";
        holds(l, "public void onHeldItemChange(PlayerItemHeldEvent event) {",
                "NexusMirror.redraw(event.getPlayer(), adapters,");
        holds(l, "public void onJoin(PlayerJoinEvent event) {", "NexusMirror.redraw(joined, adapters);");
        holds(l, "public void onPlayerRespawn(PlayerRespawnEvent event) {",
                "NexusMirror.redraw(event.getPlayer(), adapters);");
        holds(l, "public void onQuit(PlayerQuitEvent event) {",
                "NexusMirror.restoreStar(event.getPlayer(), adapters.keys());");
    }

    /**
     * Ruling E: the beat is the backstop; the star is put back at plugin disable. The star-off warning and the star
     * toggle's redraw went with the off state (S9, 2026-12-06).
     */
    @Test
    void theBeatRedrawsAndDisableRestores() throws IOException {
        String enable = body("RpgPlugin.java", "public void onEnable() {");
        int bind = enable.indexOf("this.statsBar.bindBeat(player -> {");
        assertTrue(bind > 0, "the beat hook is bound in onEnable");
        String hook = enable.substring(bind, enable.indexOf("});", bind));
        assertTrue(hook.contains("NexusMirror.redraw(player, adapters);"), hook);
        assertTrue(!hook.contains("quiverWarning"), "S9: the star-off warning is gone from the beat");
        holds("hud/StatsBarSystem.java", "private void start(Player player) {", "beatHook.accept(player);");
        holds("RpgPlugin.java", "public void onDisable() {", "NexusMirror.restoreStar(online, adapters.keys());");
    }

    /**
     * S10 (2026-12-06): a change to one of his slots reaches the mirror, so a different bow put into the selected slot
     * (RR3's shape) is drawn at once, not at the next beat. The decision is {@code QuiverMirrorTest}'s
     * {@code s10_aSlotChangeRedrawsWhenEitherSideCarriesRounds}; this pins the hook and what it hands over.
     */
    @Test
    void s10_aSlotChangeReachesTheMirrorWithBothItems() throws IOException {
        String sig = "public void onInventorySlotChange(io.papermc.paper.event.player.PlayerInventorySlotChangeEvent event) {";
        String listener = body("listener/RpgListeners.java", sig);
        int asks = listener.indexOf("NexusMirror.slotChangeRedraws(adapters,");
        int air = listener.indexOf("if (now == null || now.getType().isAir()) return;");
        assertTrue(asks > 0, "the slot-change handler asks the mirror");
        // BEFORE the arrival path's air return: a bow taken OUT of a slot arrives as air, and must still be heard.
        assertTrue(air > asks, "asked at " + asks + ", the air return at " + air);
        // THE WHOLE CONDITION, so nothing (an air filter above all) can be added in front of the decision. Mutation MA9
        // (2026-12-06) added `getNewItemStack() != null && !...isAir() &&` inside it and stayed green against the two
        // needles above; this line is what reddens it. The case itself is QuiverMirrorTest's (true, false) row.
        assertTrue(listener.contains("        if (io.github.butterflysmp.rpg.paper.nexus.NexusMirror.slotChangeRedraws(adapters,\n"
                + "                event.getOldItemStack(), event.getNewItemStack())) {"), listener);
        assertTrue(listener.contains("adapters.scheduler().onEntity(holder,"), "the write hops to his own tick");
        assertTrue(listener.contains(".redrawForSlotChange(holder, adapters,"), listener);
        String decide = body("nexus/NexusMirror.java", "public static boolean slotChangeRedraws(");
        // 2026-12-07 (Q10): each item asks carriesRounds, which is a stamped magazine OR a bow (the player's quiver).
        assertTrue(decide.contains("QuiverMirror.redrawsOnSlotChange(carriesRounds(before, adapters), carriesRounds(after, adapters))"), decide);
        assertTrue(body("nexus/NexusMirror.java", "public static void redrawForSlotChange(").contains("redraw(player, adapters);"));
    }

    /** Ruling 1: the selftest's restore is followed by a redraw, not preceded by one. */
    @Test
    void theSelftestRestoreIsFollowedByARedraw() throws IOException {
        String end = body("selftest/SelfTestRun.java", "private void end(String why,");
        int restore = end.indexOf("snapshot.restore(");
        int redraw = end.indexOf("NexusMirror.redraw(player, service.adapters());");
        assertTrue(restore > 0 && redraw > restore, "restore at " + restore + ", redraw at " + redraw);
    }

    /** Ruling 3 / A: a reload never plans or debits the mirror. */
    @Test
    void aReloadNeverPlansOrDebitsTheMirror() throws IOException {
        holds("weapon/QuiverAmmo.java", "private static List<Cell> cells(",
                "CraftMatrixScreen.neverAnIngredient(item, keys)));");
        holds("weapon/QuiverAmmo.java", "public static void consume(",
                "if (io.github.butterflysmp.rpg.paper.nexus.NexusItems.isNexus(stack, keys)) continue;");
    }

    /** Rulings B and C: the shot guard asks core, and does each of its three answers. */
    @Test
    void theShotGuardAsksCoreAndPerformsEachAnswer() throws IOException {
        String src = source("listener/RpgListeners.java");
        int sig = src.indexOf("public void onMirrorShot(EntityShootBowEvent event) {");
        assertTrue(sig > 0, "onMirrorShot is not found");
        String annotation = src.substring(src.lastIndexOf("@EventHandler", sig), sig);
        assertTrue(annotation.contains("priority = EventPriority.HIGHEST"), annotation);
        String body = body("listener/RpgListeners.java", "public void onMirrorShot(EntityShootBowEvent event) {");
        assertTrue(body.contains("NexusItems.isNexus(event.getConsumable(), adapters.keys());"), body);
        assertTrue(body.contains("MirrorShot.of(nexus, paid)"), body);
        assertTrue(body.contains("case CANCEL -> event.setCancelled(true);"), body);
        assertTrue(body.contains("arrow.setPickupStatus(org.bukkit.entity.AbstractArrow.PickupStatus.DISALLOWED);"), body);
        assertTrue(body.contains("if (nexus) io.github.butterflysmp.rpg.paper.nexus.NexusMirror.redraw(player, adapters);"),
                body);
    }
}
