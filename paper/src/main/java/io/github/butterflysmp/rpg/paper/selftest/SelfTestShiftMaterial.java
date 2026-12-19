package io.github.butterflysmp.rpg.paper.selftest;

import java.util.Optional;

/**
 * SHIFT_CLICK_MATERIAL, ITS GRAMMAR AND ITS LINE (GATE-fourth-update, the seat's amendment 1 to brief G4, A2's driver D2,
 * 2026-12-19). Pure, so the suite holds both whole; {@code SelfTestDrivers.shiftClickMaterial} finds the stack and sends
 * the click.
 *
 * <p>WHY IT EXISTS: {@code shift_click} finds only an item of ours by its id (READ, {@code SelfTestDrivers.shiftClick}),
 * and {@code click} and {@code click_material} search the menu's own half and only raise the event; a place into an empty
 * input slot is one {@code MenuRouting} PERMITS and leaves to vanilla, which never follows a synthetic event (READ,
 * {@code MenuRouting.inputClick}). So no step could put a stack of a vanilla material into a menu's input slot, which the
 * Anvil screen's repair (#605) needs in its middle slot.
 *
 * <p>WHAT IT REACHES (READ): the step finds ONE stack in his own inventory (the view's BOTTOM half) whose material is the
 * one named and which carries no persistent key of ours, and raises the SAME {@code InventoryClickEvent SHIFT_LEFT
 * MOVE_TO_OTHER_INVENTORY} on that raw slot that {@code shift_click} raises. {@code RpgListeners.onMenuClick} routes it to
 * {@code MenuRouting.shiftMove}, which PERFORMS the move itself (top up a matching input, else the first empty input; the
 * menu's {@code acceptsInput} is asked by {@code placeAllowed}; the source is cleared first). WHAT IT SKIPS: the client's
 * click packet and everything before the event (the window id, the state id, the carried-item check). Nothing a client
 * draws is read by it.
 */
final class SelfTestShiftMaterial {

    private SelfTestShiftMaterial() {}

    /**
     * {@code "<material>"}: one lower-case vanilla material key ({@code iron_ingot}); anything else is refused at load. Whether
     * the server knows the material is asked at run time ({@code Material#matchMaterial}); an unknown one SKIPS the row by
     * name, as an unknown attribute does.
     */
    static Optional<String> parse(String arg) {
        String a = arg == null ? "" : arg.trim();
        return a.matches("[a-z0-9_]{1,64}") ? Optional.of(a) : Optional.empty();
    }

    /**
     * {@code DRIVE shift-click-material InventoryClickEvent SHIFT_LEFT MOVE_TO_OTHER_INVENTORY bottom slot=<raw>
     * <material> x<amount>}: the raw slot clicked and the stack's count as it lay before the click.
     */
    static String line(int raw, String material, int amount) {
        return "DRIVE shift-click-material InventoryClickEvent SHIFT_LEFT MOVE_TO_OTHER_INVENTORY bottom slot=" + raw + " "
                + material + " x" + amount;
    }
}
