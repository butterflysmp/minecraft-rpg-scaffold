package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.QuiverState;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T3 OF THE RANGER REWORK (the seat, 2026-12-05): the reload, both types.
 *
 * <ul>
 *   <li>It loads {@code min(space, what he carries)}, executed through the real supply plan.</li>
 *   <li>With none to take it is refused ({@code NO_AMMO}), whose notice is the existing one's form
 *       ({@code StoreNameNoticeTest}).</li>
 *   <li>A newly minted store starts EMPTY (SEAT PLACEHOLDER, OPEN FOR BEN).</li>
 * </ul>
 *
 * <p><b>The mint is read from SOURCE, and that is UNGUARDABLE, NOT UNGUARDED, beyond it:</b> {@code WeaponItems.mint}
 * needs a live {@code ItemMeta}, which no unit test here can build. So this pins the stamp's expression and the
 * constant, and the gate's row reads a freshly given weapon's store on a server.
 */
class ReloadRulesTest {

    private static List<QuiverAmmo.Cell> arrows(int... stacks) {
        java.util.ArrayList<QuiverAmmo.Cell> cells = new java.util.ArrayList<>();
        for (int i = 0; i < stacks.length; i++) cells.add(new QuiverAmmo.Cell(i, Material.ARROW, stacks[i], false));
        return cells;
    }

    @Test
    void aReloadLoadsTheLesserOfTheSpaceAndWhatHeCarries() {
        // Space 8 throughout. Carrying more, exactly as much, less, and spread across slots.
        assertEquals(8, QuiverAmmo.plan(true, arrows(20), Material.ARROW, 8).rounds());
        assertEquals(8, QuiverAmmo.plan(true, arrows(8), Material.ARROW, 8).rounds());
        assertEquals(3, QuiverAmmo.plan(true, arrows(3), Material.ARROW, 8).rounds());
        assertEquals(5, QuiverAmmo.plan(true, arrows(2, 3), Material.ARROW, 8).rounds());
        // What it takes is what it loads: the draws sum to the rounds, never more.
        QuiverAmmo.Supply few = QuiverAmmo.plan(true, arrows(2, 3), Material.ARROW, 8);
        assertEquals(5, few.draws().stream().mapToInt(d -> d.amount()).sum());
        // Space 3 with 20 carried: three are taken, seventeen stay.
        QuiverAmmo.Supply room = QuiverAmmo.plan(true, arrows(20), Material.ARROW, 3);
        assertEquals(3, room.rounds());
        assertEquals(3, room.draws().stream().mapToInt(d -> d.amount()).sum());
    }

    @Test
    void withNoneToTakeTheReloadIsRefused() {
        assertEquals(0, QuiverAmmo.plan(true, arrows(), Material.ARROW, 8).rounds());
        assertEquals(0, QuiverAmmo.plan(true, List.of(new QuiverAmmo.Cell(0, Material.SPECTRAL_ARROW, 64, false)),
                Material.ARROW, 8).rounds(), "plain arrows only (F11 (a)): a spectral stack loads nothing");
        assertEquals(QuiverState.Reload.NO_AMMO, QuiverState.loaded(0, 8).reloadVerdict(0L, 0));
        // The control: one arrow is enough to begin.
        assertEquals(QuiverState.Reload.BEGIN, QuiverState.loaded(0, 8).reloadVerdict(0L, 1));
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
