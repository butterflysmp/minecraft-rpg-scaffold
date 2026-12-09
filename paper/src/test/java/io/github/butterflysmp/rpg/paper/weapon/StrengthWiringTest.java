package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * STRENGTH'S WIRING, read from the source (the seat's ST1, ST3 and ST4, 2026-12-08). Nothing offline raises a swing, a
 * join or a respawn through a server, so what only a running server would show is held here as text, comments removed
 * so a comment naming a call never stands in for it. The gate's SG1 reads the stamp on a server.
 *
 * <p>Mutations, each run and reverted: the stamp moved below the reload's early return in {@code onSwing} reds
 * {@link #theSwingStampsFirstBeforeAnythingCanReturn}; the respawn's arrival line deleted reds
 * {@link #heArrivesFullAtAJoinAndAtARespawn}.
 */
class StrengthWiringTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(String file) throws IOException {
        String src = Files.readString(PAPER.resolve(file)).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) n++;
        return n;
    }

    @Test
    void theSwingStampsFirstBeforeAnythingCanReturn() throws IOException {
        String l = code("listener/WeaponLeftClickListener.java");
        int body = l.indexOf("private void onSwing(Player player) {");
        int stamp = l.indexOf("if (stamps != null) stamps.onSwing(player);", body);
        int reload = l.indexOf("if (Quivers.tryReloadHeldWeapon(", body);
        assertTrue(body > 0 && stamp > body && reload > stamp, body + " " + stamp + " " + reload);
        assertEquals(1, count(l, "stamps.onSwing(player)"), "one stamp per swing");
    }

    @Test
    void theStampAppliesToMeleeOnlyAndIsTracedOnlyUnderTheSwitch() throws IOException {
        String s = code("weapon/StrengthStamps.java");
        int body = s.indexOf("public void onSwing(Player player) {");
        String on = s.substring(body, s.indexOf("public void onArrival", body));
        int gate = on.indexOf("if (!MeleeStrength.isMelee(held)) return;");
        int restamp = on.indexOf("pool.restamp(");
        // Both present, THEN ordered: an absent gate reads -1, which is "before" everything.
        assertTrue(gate > 0 && restamp > gate, "the melee gate, then the stamp: " + gate + " " + restamp);
        assertTrue(on.contains("if (adapters.mobTrace().getAsBoolean()) {"), "the line under his trace switch");
    }

    @Test
    void oneServiceIsBoundToBothListeners() throws IOException {
        String p = code("RpgPlugin.java");
        assertEquals(1, count(p, "new io.github.butterflysmp.rpg.paper.weapon.StrengthStamps(resources, adapters,"));
        assertEquals(1, count(p, "leftClick.bindStrength(strengthStamps);"));
        assertEquals(1, count(p, "listeners.bindStrength(strengthStamps);"));
    }

    @Test
    void heArrivesFullAtAJoinAndAtARespawn() throws IOException {
        String r = code("listener/RpgListeners.java");
        int join = r.indexOf("public void onJoin(PlayerJoinEvent event) {");
        int respawn = r.indexOf("public void onPlayerRespawn(PlayerRespawnEvent event) {");
        int joinEnd = r.indexOf("\n    }\n", join);
        int respawnEnd = r.indexOf("\n    }\n", respawn);
        assertTrue(r.substring(join, joinEnd).contains("strength.onArrival(fightJoiner.getUniqueId());"), "join");
        assertTrue(r.substring(respawn, respawnEnd).contains("strength.onArrival(event.getPlayer().getUniqueId());"),
                "respawn");
        assertTrue(code("weapon/StrengthStamps.java").contains("pool.clear(id, MeleeStrength.RESOURCE);"),
                "arrival drops his Strength entry, which reads full");
    }

    @Test
    void theBarReadsTheHandEveryBeat() throws IOException {
        String b = code("hud/StatsBarSystem.java");
        int beat = b.indexOf("player.sendActionBar(StatsBarText.of(");
        String call = b.substring(beat, b.indexOf("));", b.indexOf("ResourceCost.STRENGTH)", beat)));
        assertTrue(call.contains("MeleeStrength.isMelee(WeaponItems.heldWeaponId(player, adapters.keys())"), call);
        assertTrue(call.contains("resources.current(id, ResourceCost.STRENGTH)"), call);
        assertTrue(call.contains("resources.max(id, ResourceCost.STRENGTH"), call);
    }
}
