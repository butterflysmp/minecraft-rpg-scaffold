package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T3 OF THE RANGER REWORK (the seat, 2026-12-05): the reload, both types.
 *
 * <ul>
 *   <li>RESTATED 2026-12-23 (u8/f-free-reload, F1; Ben: "Crossbows do not need arrows in the inventory. They still reload with
 *       left-click."): it fills the magazine and takes nothing. It loaded {@code min(space, what he carries)} and was refused
 *       with none to take. When one begins and what it asks for is EXECUTED in core's {@code QuiverAmmoTest}.</li>
 *   <li>A newly minted store starts EMPTY (SEAT PLACEHOLDER, OPEN FOR BEN).</li>
 * </ul>
 *
 * <p><b>The mint is read from SOURCE, and that is UNGUARDABLE, NOT UNGUARDED, beyond it:</b> {@code WeaponItems.mint}
 * needs a live {@code ItemMeta}, which no unit test here can build. So this pins the stamp's expression and the
 * constant, and the gate's row reads a freshly given weapon's store on a server.
 */
class ReloadRulesTest {

    /** {@code Quivers.java} with its comments stripped, and (below) one method's body by balanced braces. */
    private static String quivers() throws IOException {
        return stripped("weapon", "Quivers.java");
    }

    private static String stripped(String folder, String file) throws IOException {
        String raw = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", folder, file));
        String code = raw.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
        assertTrue(code.length() < raw.length(), "comment stripping removed nothing");
        return code;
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

    /**
     * F1, READ FROM SOURCE (UNGUARDABLE, NOT UNGUARDED, beyond it: a reload needs a live {@code Player}). Of his inventory,
     * {@code Quivers} touches the main hand and nothing else, so a reload reads, counts and takes nothing; and it does not ask
     * his game mode, so every mode is alike.
     *
     * <p>Since 2026-12-23 (A2.3) the reload's entry is read too, ALL of {@code WeaponLeftClickListener}: it reads neither for
     * any purpose, so nothing is left out. {@code tryReloadHeldWeapon}, between the two, is in {@code Quivers}.
     *
     * <p>WHAT THESE SCANS STILL CANNOT SEE (2026-12-23): a helper in another class that either file calls and that reads or
     * takes from his inventory. The gate's rows are what would show it.
     */
    @Test
    void aReloadReadsNothingOfHisInventory() throws IOException {
        String code = quivers();
        assertTrue(body(code, "public static boolean beginReload(").contains("player.getInventory().getItemInMainHand()"),
                "CONTROL: the scan sees the inventory it allows");
        String rest = code.replace("getInventory().getItemInMainHand()", "").replace("getInventory().setItemInMainHand(held)", "");
        assertFalse(rest.contains("getInventory("), "his inventory is touched beyond the main hand");
        assertFalse(code.contains("getGameMode("), "a reload asks his game mode");

        String entry = stripped("listener", "WeaponLeftClickListener.java");
        assertTrue(entry.contains("if (Quivers.tryReloadHeldWeapon(player, weapons, adapters, cooldowns)) {"),
                "CONTROL: this is the file a reload enters by");
        assertFalse(entry.contains("getInventory("), "the reload's entry reads his inventory");
        assertFalse(entry.contains("getGameMode("), "the reload's entry asks his game mode");
    }

    /**
     * F1, by the same scan: the count stamped at the start is the WHOLE gap; the finish still reads the stamped key and the
     * count the magazine held. Exactly ONE write of the pending key in the file (A2.3, 2026-12-23), so no later write can
     * replace the asserted one. A write from another class is not seen here.
     */
    @Test
    void aReloadStampsTheWholeGapAndFinishesFromTheStamp() throws IOException {
        String begin = body(quivers(), "public static boolean beginReload(").replaceAll("\\s+", " ");
        assertTrue(begin.contains("set(keys.quiverReloadPending, PersistentDataType.INTEGER, state.roundsNeeded());"), begin);
        assertEquals(1, java.util.regex.Pattern.compile("\\.set\\(\\s*keys\\.quiverReloadPending\\b").matcher(quivers()).results().count(),
                "Quivers writes the pending count in one place");
        String finish = body(quivers(), "private static void finishReload(").replaceAll("\\s+", " ");
        assertTrue(finish.contains("int pending = pendingRounds(held, keys);"), finish);
        assertTrue(finish.contains("int loaded = QuiverItems.loadedIn(held, keys).orElse(0);"), finish);
        assertTrue(finish.contains("QuiverItems.addRounds(meta, weapon, adapters, player.getUniqueId(), loaded, pending);"), finish);
    }

    @Test
    void aNewlyMintedStoreStartsEmpty() throws IOException {
        assertEquals(0, QuiverItems.MINT_ROUNDS, "SEAT PLACEHOLDER 2026-12-05: a new Ranger weapon's store is empty");
        Path source = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "weapon",
                "QuiverItems.java");
        String raw = Files.readString(source);
        String code = raw.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
        assertTrue(code.length() < raw.length(), "comment stripping removed nothing");
        int start = code.indexOf("public static void stampAtMint(");
        assertTrue(start >= 0, "stampAtMint not found");
        String body = code.substring(start, code.indexOf("public static void", start + 1));
        assertTrue(body.contains("Quiver.clamp(MINT_ROUNDS, weapon.quiverSize())"), body);
        assertFalse(body.contains("Quiver.reload("), "the mint no longer fills the store: " + body);
        // And the mint calls it: WeaponItems is the mint.
        String mint = Files.readString(source.resolveSibling("WeaponItems.java"));
        assertTrue(mint.contains("QuiverItems.stampAtMint(meta, weapon, keys);"), "WeaponItems.mint stamps the store");
    }
}
