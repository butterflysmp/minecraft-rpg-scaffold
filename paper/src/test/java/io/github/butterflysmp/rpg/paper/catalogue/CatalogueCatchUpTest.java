package io.github.butterflysmp.rpg.paper.catalogue;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F1 (the seat's ruling on the boot of 8f8b2720, 2026-12-03): THE JOIN'S CATCH-UP, FIXED. On that boot {@code List.of} over
 * the inventory's contents threw on a null slot, and the inventory and accessory halves never ran. Each test names its rule.
 *
 * <p><b>What still has no unit test:</b> the catch-up against a real {@code PlayerInventory} (no {@code ItemStack} can be
 * built in this module), and the halves' order on the storage thread. {@code GATE-catalogue-2}'s J1R reads both.
 */
class CatalogueCatchUpTest {

    /** An array of nulls, the shape of an empty inventory's contents, yields nothing and does not throw. */
    @Test
    void anArrayOfNulls_yieldsNothing_andDoesNotThrow() {
        assertEquals(List.of(), Catalogue.present(new String[41], s -> s.equals("air")));
        assertEquals(List.of(), Catalogue.present((String[]) null, s -> false), "no array, nothing");
    }

    /** A null and an empty ("air") element are skipped; everything else is kept, in order, once each. */
    @Test
    void nullsAndAirAreSkipped_theRestKeptInOrder() {
        String[] slots = {null, "boltor", "air", null, "iron_helmet", "air"};
        assertEquals(List.of("boltor", "iron_helmet"), Catalogue.present(slots, s -> s.equals("air")));
    }

    /** A half's line, by named fields. */
    @Test
    void aHalfsLine_byNamedFields() {
        assertEquals("CATALOGUE CATCHUP player=Ben inventory=9",
                Catalogue.catchUpLine("Ben", "inventory", () -> "9", DiscoveryServiceTest.capturing(new ArrayList<>())));
    }

    /** A half that throws still writes its line, naming the failure, and logs SEVERE; it does not stop the next half. */
    @Test
    void aHalfThatThrows_stillWritesItsLine_andTheNextHalfRuns() {
        List<String> logged = new ArrayList<>();
        var log = DiscoveryServiceTest.capturing(logged);
        String failed = Catalogue.catchUpLine("Ben", "inventory", () -> { throw new NullPointerException(); }, log);
        String next = Catalogue.catchUpLine("Ben", "accessories", () -> "0", log);
        assertEquals("CATALOGUE CATCHUP player=Ben inventory=failed:NullPointerException", failed);
        assertEquals("CATALOGUE CATCHUP player=Ben accessories=0", next);
        assertTrue(logged.stream().anyMatch(l -> l.startsWith("SEVERE") && l.contains("inventory half failed")), logged.toString());
    }

    /**
     * THE WIRING, read from the source: the inventory half reads getContents ONCE through present (getContents already
     * holds the armour and the off hand: no second read), no List.of is taken over an inventory array, and the three halves
     * each write their line through catchUpLine.
     */
    @Test
    void theJoin_readsGetContentsOnceThroughPresent_andEachHalfWritesItsLine() throws IOException {
        String src = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
                "catalogue", "Catalogue.java")).replace("\r", "");
        assertEquals(1, count(src, "present(player.getInventory().getContents(), ItemStack::isEmpty)"));
        assertEquals(0, count(src, "getArmorContents()"), "no second read of the armour");
        assertEquals(0, count(src, "List.of(inv."), "no List.of over an inventory array");
        for (String half : new String[] {"\"inventory\"", "\"accessories\"", "\"vault\""}) {
            assertEquals(1, count(src, "catchUpLine(player.getName(), " + half + ", "), half);
        }
    }

    private static int count(String haystack, String needle) {
        return haystack.split(java.util.regex.Pattern.quote(needle), -1).length - 1;
    }
}
