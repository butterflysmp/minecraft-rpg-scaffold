package io.github.butterflysmp.rpg.core.weapon;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * WHICH ITEM A SLINGSHOT SHOT TAKES (S3, the seat's brief, 2026-12-06). Pure: it reads a view of his slots, never an
 * inventory, so every branch is executed in a test.
 *
 * <ol>
 *   <li><b>The off hand first</b>, if it holds ammunition of any kind (an {@code off_hand_only} one included).</li>
 *   <li><b>Else the hotbar, left to right</b> (slots 0 to 8),</li>
 *   <li><b>then the rest of his storage, in slot order</b> (9 to 35).</li>
 * </ol>
 *
 * <p>Ben, 2026-12-06, on that order: <i>"4. Thats fine"</i>. An {@code off_hand_only} ammunition (the dyes: "Dyes should
 * also only be shot when in the off hand") is never picked from 2 or 3. An item is ammunition by its material AND by
 * carrying none of our keys (the seat's F16 (b)): a minted item, and the Nexus item, are never shot, whatever they are
 * made of. Armour slots are never looked at.
 */
public final class AmmoPick {

    private AmmoPick() {}

    /** The off hand's index in {@code PlayerInventory} space (READ: 36 to 39 are armour, 40 the off hand). */
    public static final int OFF_HAND = 40;

    /** The last storage slot the pick looks in. */
    static final int LAST_STORAGE = 35;

    /**
     * One slot as the pick sees it.
     *
     * @param index    {@code PlayerInventory} index (0 to 35, or {@link #OFF_HAND})
     * @param material the item's material token, or null when the slot is empty
     * @param ours     the item is not plain: it carries a persistent data key of ours, any key (PlainItems, the seat's A1)
     */
    public record Slot(int index, String material, boolean ours) {}

    /** The slot to take one item from, and the ammunition it is. */
    public record Picked(int slot, AmmoDefinition ammo) {}

    /**
     * @param offHand his off hand
     * @param main    his main slots, in any order; anything outside 0 to 35 is ignored
     */
    public static Optional<Picked> pick(Slot offHand, List<Slot> main, AmmoRegistry registry) {
        Optional<AmmoDefinition> held = ammoIn(offHand, registry);
        if (held.isPresent()) return Optional.of(new Picked(OFF_HAND, held.get()));
        return main.stream()
                .filter(s -> s.index() >= 0 && s.index() <= LAST_STORAGE)
                .sorted(Comparator.comparingInt(Slot::index))
                .flatMap(s -> ammoIn(s, registry).filter(a -> !a.offHandOnly()).map(a -> new Picked(s.index(), a)).stream())
                .findFirst();
    }

    private static Optional<AmmoDefinition> ammoIn(Slot slot, AmmoRegistry registry) {
        if (slot == null || slot.material() == null || slot.ours()) return Optional.empty();
        return registry.forMaterial(slot.material());
    }
}
