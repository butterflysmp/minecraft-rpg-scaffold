package io.github.butterflysmp.rpg.core.weapon;

import java.util.OptionalInt;

/**
 * THE QUIVER IN THE NEXUS SLOT (Ben, 2026-11-22: "Any time a bow is in the players hand, the menu item (our nexus menu)
 * turns into arrows of a stack size equal to the remaining Quiver shots"; to the seat: "1. Any weapon with a Quiver",
 * "2. Yes, all that changes is the item material"). THE DECISION, pure: what the star's locked slot shows.
 *
 * <p><b>The weapon's own stamped count is the truth; the slot is a MIRROR of it</b> (the seat's ruling 1). Nothing reads
 * the quiver from the slot; this class is handed the count and says what to draw.
 *
 * <ul>
 *   <li>The main hand holds no quiver weapon (no stamped count): {@link Shown.Star}.</li>
 *   <li>Zero rounds: {@link Shown.Star}, never a stack of zero (ruling 2).</li>
 *   <li>Otherwise {@link Shown.Arrows} of the rounds, capped at {@link #MAX_SHOWN}: an item's max stack size is 1 to 99
 *       (READ, the pinned jar: {@code CraftMetaItem.setMaxStackSize} -> {@code BoundChecker.requireRange(…, 1, 99)}).
 *       The weapon's count is unaffected by the cap.</li>
 * </ul>
 *
 * <p><b>THE NEXUS IS ALWAYS ON (S9, Ben, 2026-12-06: "2. Yes, there's no live server yet so it doesn't matter").</b>
 * Until then this decision took a star-on argument and answered {@code None} with the star off, and a chat warning told
 * him the mirror was off. Both went with the setting: there is no off state left for either to describe. So F3 holds
 * with no condition: a bow with a round always finds an arrow to draw from ({@code QuiverMirrorTest}).
 */
public final class QuiverMirror {

    private QuiverMirror() {}

    /** The largest stack the slot can show: an item's max stack size may not exceed 99 (READ, the pinned jar). */
    public static final int MAX_SHOWN = 99;

    /** What the star's slot shows. */
    public sealed interface Shown {
        /** The Nexus star, as always. */
        record Star() implements Shown {}
        /** The same Nexus item as ARROWS, this many. */
        record Arrows(int count) implements Shown {}
    }

    /**
     * @param heldRounds the rounds loaded in the weapon in his MAIN hand, or empty when it carries no quiver count
     */
    public static Shown decide(OptionalInt heldRounds) {
        if (heldRounds == null || heldRounds.isEmpty() || heldRounds.getAsInt() <= 0) return new Shown.Star();
        return new Shown.Arrows(Math.min(heldRounds.getAsInt(), MAX_SHOWN));
    }

    /**
     * S10 (the seat's brief, 2026-12-06): <b>THE MIRROR NEVER SHOWS A BOW THAT IS NOT HELD.</b> When one of his inventory
     * slots changes, redraw if the item that LEFT or the item that ARRIVED carries a stamped round count. Either side is
     * enough: a bow leaving the held slot must turn the mirror back to the star, and a bow arriving must show its own
     * rounds. Asked of every slot change, not only the held one, because the event's slot number is converted against
     * whatever screen he has open (READ, {@code PlayerInventorySlotChangeEvent}'s constructor calls
     * {@code getOpenInventory().convertSlot}), and a redraw is idempotent: it reads the main hand, never the slot.
     *
     * @param oldCarriesRounds the item that was in the slot carries a stamped quiver count
     * @param newCarriesRounds the item now in the slot carries one
     */
    public static boolean redrawsOnSlotChange(boolean oldCarriesRounds, boolean newCarriesRounds) {
        return oldCarriesRounds || newCarriesRounds;
    }
}
