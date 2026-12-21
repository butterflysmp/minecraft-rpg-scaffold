package io.github.butterflysmp.rpg.core.summon;

import java.util.Optional;
import java.util.UUID;

/**
 * DISMISSING A SUMMON, DECIDED (Ben, 2026-12-19: <i>"Left click the summon with its summon weapon to despawn it. Nothing
 * more."</i>). Pure: the paper side ({@code SummonService.dismiss}) reads the click and acts on these.
 *
 * <p>A left click (an attack) on a body dismisses it when ALL of: the body is a summon our store owns (its record is
 * present); the clicker is that record's owner; and the item in his MAIN hand is one of our weapons whose id is the
 * record's {@code weaponId}, the weapon that made it (never its {@code summonId}). Anything else is not a dismiss, and
 * the click does exactly what it did before.
 */
public final class SummonDismiss {

    private SummonDismiss() {}

    /**
     * How many ticks after a dismiss his next main-hand swing is still the dismissing click's own. READ (26.3 client,
     * {@code Minecraft.startAttack}): one left click on an entity sends the attack packet, then the punch packet, in that
     * order; the server handles the attack (the dismiss) first, then the punch (the arm swing that fires a weapon's
     * {@code left_click}). CC'S CALL: the two normally land in one server tick, and the next tick is allowed too, for the
     * two packets straddling a tick.
     */
    public static final long SWING_WINDOW_TICKS = 1;

    /**
     * M1, THE RULE, and since summon copies (Ben, 2026-12-20: "Each copy commands, recasts and dismisses its own summon")
     * the item's id too: the item in his main hand must be THE copy that cast it. Another copy of the same weapon, or a
     * copy never stamped, does not dismiss it; a summon no item cast (a set's) is never dismissed by an item.
     *
     * @param summon           the store's record for the clicked body; empty when the body is no summon of ours
     * @param clicker          who clicked
     * @param mainHandWeaponId the weapon id of the item in his MAIN hand; empty when it is no weapon of ours (or nothing)
     * @param mainHandItemId   that item's hidden summon id; empty when it was never stamped
     */
    public static boolean dismisses(Optional<SummonStore.Summon> summon, UUID clicker, Optional<String> mainHandWeaponId,
                                    Optional<String> mainHandItemId) {
        if (summon.isEmpty() || mainHandWeaponId.isEmpty() || mainHandItemId.isEmpty()) return false;
        SummonStore.Summon s = summon.get();
        return s.owner().equals(clicker) && s.weaponId().equals(mainHandWeaponId.get())
                && !s.itemId().isEmpty() && s.itemId().equals(mainHandItemId.get());
    }

    /**
     * M5: is a main-hand swing at {@code now} the dismissing click's own, the dismiss having been made at
     * {@code dismissedAt}? True from that tick through {@link #SWING_WINDOW_TICKS} after it, and never before it.
     */
    public static boolean swallowsSwing(long dismissedAt, long now) {
        long since = now - dismissedAt;
        return since >= 0 && since <= SWING_WINDOW_TICKS;
    }
}
