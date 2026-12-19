package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * VANILLA'S WEAR NEVER TAKES A WEAPON OF OURS PAST ITS FLOOR (the seat's G2, 2026-12-19, after Ben's "tools can fully break"
 * and "We need to do a Durability Balance across all items"), decided purely: {@link ToolWear#decideWeapon}, the tool's own
 * decision with the weapon counted as ours and our Unbreaking not rolled (SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN).
 *
 * <p>Executed over the WHOLE grid of (current damage, vanilla's amount) around the floor, for the four maxima the rarity
 * table gives a minted weapon today ({@code content/durability.yml}: common 596, uncommon 988, rare 1365, epic 2051), because
 * an off-by-one lands in one cell.
 */
class WeaponVanillaWearTest {

    private static final int[] MAXIMA = {596, 988, 1365, 2051};

    /** The amounts vanilla asks of a sword or spear (1 a hit, 2 a block) and a few past them. */
    private static final int[] AMOUNTS = {0, 1, 2, 3, 5, 10};

    /** Every cell: never above the floor, the notice only on the crossing, the amount untouched below the floor. */
    @Test
    void theWholeGridAroundTheFloor() {
        List<String> failures = new ArrayList<>();
        int cells = 0;
        for (int max : MAXIMA) {
            int floor = max - Durability.MIN_USES;
            for (int current = floor - 12; current <= floor; current++) {
                for (int amount : AMOUNTS) {
                    cells++;
                    ToolWear.Decision d = ToolWear.decideWeapon(current, amount, max);
                    int lands = switch (d.action()) {
                        case LEAVE -> amount;
                        case SET -> d.amount();
                        case CANCEL -> 0;
                    };
                    String cell = "max " + max + ", current " + current + ", amount " + amount + " -> " + d;
                    if (current + lands > floor) failures.add("PAST THE FLOOR: " + cell);
                    if (current + amount <= floor && d.action() != ToolWear.Action.LEAVE) {
                        failures.add("BELOW THE FLOOR, NOT LEFT WHOLE: " + cell);
                    }
                    if (current + amount > floor && current < floor && amount > 0
                            && !(d.action() == ToolWear.Action.SET && d.amount() == floor - current)) {
                        failures.add("A CROSSING WEAR NOT CUT TO LAND ON THE FLOOR: " + cell);
                    }
                    if (current >= floor && amount > 0 && d.action() != ToolWear.Action.CANCEL) {
                        failures.add("AT THE FLOOR, NOT CANCELLED: " + cell);
                    }
                    boolean crosses = current < floor && amount > 0 && current + amount >= floor;
                    if (d.tellPlayer() != crosses) failures.add("NOTICE " + d.tellPlayer() + ", crossing " + crosses + ": " + cell);
                }
            }
        }
        assertEquals(4 * 13 * AMOUNTS.length, cells, "CONTROL: the grid was walked");
        assertTrue(failures.isEmpty(), failures.size() + " cell(s):\n" + String.join("\n", failures));
    }

    /** Worked cells on the common maximum, 596 (floor 595), each value distinct so no two collide. */
    @Test
    void workedCellsOnTheCommonMaximum() {
        assertEquals(new ToolWear.Decision(ToolWear.Action.LEAVE, 0, false), ToolWear.decideWeapon(100, 2, 596),
                "far from the floor: vanilla's 2 lands whole, untouched");
        assertEquals(new ToolWear.Decision(ToolWear.Action.LEAVE, 0, true), ToolWear.decideWeapon(594, 1, 596),
                "the hit's 1 that lands exactly on the floor: whole, and the notice");
        assertEquals(new ToolWear.Decision(ToolWear.Action.SET, 1, true), ToolWear.decideWeapon(594, 2, 596),
                "a block's 2 from one use short: cut to 1, onto the floor, and the notice");
        assertEquals(new ToolWear.Decision(ToolWear.Action.SET, 3, true), ToolWear.decideWeapon(592, 7, 596),
                "7 from 592: cut to 3, onto the floor");
        assertEquals(new ToolWear.Decision(ToolWear.Action.CANCEL, 0, false), ToolWear.decideWeapon(595, 1, 596),
                "at the floor: cancelled, so vanilla never reaches 596 and destroys it; no second notice");
        assertEquals(new ToolWear.Decision(ToolWear.Action.CANCEL, 0, false), ToolWear.decideWeapon(595, 2, 596));
    }

    /**
     * SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN: our Unbreaking does not thin vanilla's wear on a weapon. So a weapon's
     * decision asks for no roll at all (the tool's, at level III, would spare most points).
     */
    @Test
    void ourUnbreakingIsNotRolledOnAWeaponsVanillaWear() {
        assertEquals(new ToolWear.Decision(ToolWear.Action.LEAVE, 0, false), ToolWear.decideWeapon(100, 10, 596),
                "all 10 land, whole: nothing spared");
        // The tool's decision, at level III with every roll sparing, lands NOTHING from the same cell: the two differ.
        assertEquals(ToolWear.Action.CANCEL, ToolWear.decide(true, 100, 10, 596, 3, () -> 0.99).action(),
                "CONTROL: a tool's Unbreaking III with sparing rolls lands none of it");
    }

    /** A weapon is OURS to the floor: the tool decision with ours = false would let vanilla reach the maximum. */
    @Test
    void aWeaponIsCountedAsOurs() {
        ToolWear.Decision d = ToolWear.decideWeapon(595, 1, 596);
        assertEquals(ToolWear.Action.CANCEL, d.action());
        assertFalse(ToolWear.decide(false, 595, 1, 596, 0, () -> 0.0).action() == ToolWear.Action.CANCEL,
                "CONTROL: not ours, vanilla's last point is left to land, and the item is destroyed");
    }
}
