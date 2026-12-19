package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.menu.EnchantClickIntent.Button;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static io.github.butterflysmp.rpg.paper.menu.EnchantClickIntent.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A RIGHT CLICK TAKES THE EQUIPPED ENCHANT OFF (Ben, 2026-12-19: "5. I want right click to unequip the enchant."), and
 * only a LEFT click buys. The intent over its whole grid, the charge, and the handler's wiring.
 */
class EnchantRightClickTest {

    private static final EnchantDefinition SHARPNESS = new EnchantDefinition(
            "sharpness", "Sharpness", 3, EnchantEffect.DAMAGE, GearClass.MELEE, List.of(5, 10, 15));
    /** Tops out at I, so a stored III is PAST its cap. */
    private static final EnchantDefinition SINGLE_LEVEL = new EnchantDefinition(
            "sharpness", "Mending", 1, EnchantEffect.DURABILITY, null, List.of());

    /** One cell of the grid: a slot, the clicked index, its definition, and the answer for LEFT, RIGHT and OTHER. */
    private record Cell(String name, EnchantSlot slot, int index, EnchantDefinition def,
                        EnchantClickIntent left, EnchantClickIntent right) {}

    private static EnchantSlot slot(int level, int active) {
        return new EnchantSlot(List.of(new EnchantCandidate("sharpness", level), new EnchantCandidate("other", 1)), active);
    }

    private static final List<Cell> GRID = List.of(
            new Cell("locked", slot(0, 1), 0, SHARPNESS, UNLOCK, NOTHING),
            new Cell("unlocked, not active (another is)", slot(2, 1), 0, SHARPNESS, ACTIVATE, NOTHING),
            new Cell("unlocked, nothing active", slot(2, EnchantSlot.NONE), 0, SHARPNESS, ACTIVATE, NOTHING),
            new Cell("active below its cap", slot(1, 0), 0, SHARPNESS, LEVEL_UP, UNEQUIP),
            new Cell("active at its cap", slot(3, 0), 0, SHARPNESS, AT_MAX, UNEQUIP),
            new Cell("active past its cap", slot(3, 0), 0, SINGLE_LEVEL, AT_MAX, UNEQUIP),
            new Cell("an empty row", slot(1, 0), 2, SHARPNESS, EMPTY, NOTHING),
            new Cell("unknown, active", slot(2, 0), 0, null, UNKNOWN_ENCHANT, UNKNOWN_ENCHANT),
            new Cell("unknown, locked", slot(0, 1), 0, null, UNKNOWN_ENCHANT, UNKNOWN_ENCHANT));

    /**
     * THE GRID, times every button. LEFT gives exactly the answers it gave before this date (the three-argument
     * {@code of}, which is the LEFT click, agrees cell by cell); RIGHT gives UNEQUIP only on the active candidate, and
     * NOTHING elsewhere, and the unknown enchant still wins; OTHER gives NOTHING everywhere.
     */
    @Test
    void theIntentOverEveryStateAndEveryButton() {
        for (Cell c : GRID) {
            assertEquals(c.left(), EnchantClickIntent.of(c.slot(), c.index(), c.def(), Button.LEFT), "LEFT, " + c.name());
            assertEquals(c.left(), EnchantClickIntent.of(c.slot(), c.index(), c.def()), "the three-argument of, " + c.name());
            assertEquals(c.right(), EnchantClickIntent.of(c.slot(), c.index(), c.def(), Button.RIGHT), "RIGHT, " + c.name());
            assertEquals(NOTHING, EnchantClickIntent.of(c.slot(), c.index(), c.def(), Button.OTHER), "OTHER, " + c.name());
        }
    }

    /** A right click and any other button never ask for XP: the charge answers FREE for UNEQUIP and NOTHING. */
    @Test
    void aRightClickAndAnyOtherButtonAreFree() {
        assertEquals(EnchantCharge.FREE, EnchantCharge.targetLevel(UNEQUIP, 1));
        assertEquals(EnchantCharge.FREE, EnchantCharge.targetLevel(UNEQUIP, 3));
        assertEquals(EnchantCharge.FREE, EnchantCharge.targetLevel(NOTHING, 0));
        assertEquals(EnchantCharge.FREE, EnchantCharge.targetLevel(NOTHING, 2));
        for (Cell c : GRID) {
            for (Button b : List.of(Button.RIGHT, Button.OTHER)) {
                EnchantClickIntent intent = EnchantClickIntent.of(c.slot(), c.index(), c.def(), b);
                int level = c.index() < c.slot().candidates().size() ? c.slot().candidates().get(c.index()).level() : 0;
                assertEquals(EnchantCharge.FREE, EnchantCharge.targetLevel(intent, level), b + ", " + c.name());
            }
        }
        // The control: the left click on a locked candidate is NOT free, so the rows above can fail.
        assertEquals(1, EnchantCharge.targetLevel(EnchantClickIntent.of(slot(0, 1), 0, SHARPNESS, Button.LEFT), 0));
    }

    /** UNEQUIP is withoutActive: no level moves, and the left click's ACTIVATE then returns the state to equal. */
    @Test
    void unequipThenActivateReturnsTheStateToEqualAndNoLevelEverMoves() {
        for (int level = 1; level <= EnchantState.MAX_LEVEL; level++) {
            EnchantState on = new EnchantState(List.of(slot(level, 0), slot(2, 1)));
            assertEquals(UNEQUIP, EnchantClickIntent.of(on.slots().get(0), 0, SHARPNESS, Button.RIGHT));
            EnchantState off = on.withoutActive(0);
            assertEquals(EnchantSlot.NONE, off.slots().get(0).activeIndex(), "off");
            assertEquals(on.slots().get(0).candidates(), off.slots().get(0).candidates(), "every level kept, level " + level);
            assertEquals(on.slots().get(1), off.slots().get(1), "the other column untouched");
            assertEquals(0, off.activeLevel("sharpness"), "no effect while off");
            assertEquals(ACTIVATE, EnchantClickIntent.of(off.slots().get(0), 0, SHARPNESS, Button.LEFT), "a left click is ACTIVATE");
            assertEquals(EnchantCharge.FREE, EnchantCharge.targetLevel(ACTIVATE, level), "for nothing");
            assertEquals(on, off.withActive(0, 0), "back as it was, level " + level);
            // An un-equipped candidate is levelled only once equipped: its left click is ACTIVATE, never LEVEL_UP.
            assertTrue(EnchantClickIntent.of(off.slots().get(0), 0, SHARPNESS, Button.LEFT) != LEVEL_UP);
        }
    }

    /** The menu's button: LEFT and RIGHT as themselves, every other click type OTHER. */
    @Test
    void everyClickTypeMapsToItsButton() {
        List<ClickType> other = new ArrayList<>();
        for (ClickType t : ClickType.values()) {
            Button expected = t == ClickType.LEFT ? Button.LEFT : t == ClickType.RIGHT ? Button.RIGHT : Button.OTHER;
            assertEquals(expected, EnchantClickIntent.buttonOf(t), t.name());
            if (expected == Button.OTHER) other.add(t);
        }
        System.out.println("EU BUTTON OTHER " + other);
        assertTrue(other.contains(ClickType.MIDDLE) && other.contains(ClickType.DROP) && other.contains(ClickType.SHIFT_RIGHT));
    }

    private static String source(String... path) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper").resolve(
                Path.of(path[0], java.util.Arrays.copyOfRange(path, 1, path.length))));
    }

    /**
     * THE WIRING, pinned in the source because {@code EnchantMenu} cannot be built in a test: the handler passes the
     * event's button through, the intent is asked WITH it, and UNEQUIP writes {@code withoutActive}.
     */
    @Test
    void theHandlerPassesTheButtonAndUnequipWritesWithoutActive() throws Exception {
        String menu = source("menu", "EnchantMenu.java");
        assertEquals(1, count(menu, "EnchantClickIntent.buttonOf(click.click())"), "onClick passes the button");
        assertEquals(1, count(menu, "EnchantClickIntent.of(slot, candidateIndex, enchant, button)"), "the click asks with it");
        assertEquals(1, count(menu, "case UNEQUIP -> before.withoutActive(slotIndex);"), "UNEQUIP is withoutActive");
    }

    /** U7: {@code /rpg enchant candidate} asks the pure check before its write. */
    @Test
    void theCandidateCommandRefusesAFullColumnBeforeTheWrite() throws Exception {
        String cmd = source("command", "RpgCommand.java");
        int check = cmd.indexOf("CandidateCap.isFull(before, slot,");
        int write = cmd.indexOf("case CANDIDATE -> before.addCandidate(slot, enchantId);");
        assertTrue(check > 0 && write > check, "the check sits before the write: " + check + " < " + write);
    }

    private static int count(String haystack, String needle) {
        int n = 0;
        for (int i = haystack.indexOf(needle); i >= 0; i = haystack.indexOf(needle, i + 1)) n++;
        return n;
    }
}
