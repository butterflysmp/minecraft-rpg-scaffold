package io.github.butterflysmp.rpg.core.anvil;

import java.util.Optional;

/**
 * THE ANVIL'S REPAIR: the item on the left, its material in the middle (Ben, 2026-12-19: "Yes, add repair"; "Our Anvil
 * screen"; "The item's own material"; "the same layout that the anvil has right now"). Pure, in {@code core}, beside
 * {@link AnvilTransfer}, for the same reason: {@code AnvilMenu} needs a server to construct, so a rule written there has
 * no test at the two-second loop.
 *
 * <h2>THE TWO FIGURES, SEAT PLACEHOLDERS 2026-12-19, OPEN FOR BEN</h2>
 *
 * <ul>
 *   <li><b>One material restores a quarter of the maximum, rounded UP</b> ({@link #perMaterial}), so four always fill any
 *       bar. (The normal game's anvil rounds the quarter DOWN: READ in the PR.)</li>
 *   <li><b>A confirm uses the fewest that bring the damage to 0, never more than are in the slot</b> ({@link #evaluate}).
 *       A stack too small to reach 0 still repairs, with all of it.</li>
 * </ul>
 *
 * <p>No XP (Ben's "The item's own material" is the whole price), and no floating point: every figure is a whole number.
 *
 * <h2>THE ORDER OF THE REFUSALS IS A CALL, STATED</h2>
 *
 * <pre>
 *   1  a slot is empty       before everything: nothing to say about half a pair
 *   2  not durable           a mage weapon is never repaired, whatever is in the middle
 *   3  nothing to repair     an unworn item: naming the right material would send the player to fetch it for nothing
 *   4  wrong material        only once the item really needs a repair
 * </pre>
 */
public final class AnvilRepair {

    private AnvilRepair() {}

    /**
     * How much damage one material removes from an item of this maximum: a quarter, rounded UP. SEAT PLACEHOLDER
     * 2026-12-19, OPEN FOR BEN. Written {@code (maximum - 1) / 4 + 1}, which is {@code (maximum + 3) / 4} without the
     * overflow at the top of the int range.
     */
    public static int perMaterial(int maximum) {
        if (maximum < 1) throw new IllegalArgumentException("a durable item's maximum is at least 1, got: " + maximum);
        return (maximum - 1) / 4 + 1;
    }

    /**
     * The fewest materials that bring {@code damage} to 0 on an item of this maximum: 0 for an unworn item, never more
     * than 4, because the damage is at most {@code maximum - 1} and four quarters rounded up are at least the maximum.
     */
    public static int fewestToFill(int damage, int maximum) {
        if (damage <= 0) return 0;
        int per = perMaterial(maximum);
        return (damage - 1) / per + 1;
    }

    /** Decide what a confirm would do with these two slots. */
    public static RepairVerdict evaluate(RepairSide item, RepairStack stack) {
        if (item == null || stack == null) {
            throw new IllegalArgumentException("an empty slot is RepairSide.EMPTY or RepairStack.EMPTY; a null here means"
                    + " the adapter failed to gather one");
        }
        if (item instanceof RepairSide.Empty || stack instanceof RepairStack.Empty) return new RepairVerdict.SlotEmpty();
        if (!(item instanceof RepairSide.Durable durable)) return new RepairVerdict.NotDurable();
        if (durable.damage() == 0) return new RepairVerdict.NothingToRepair();
        RepairStack.Held held = (RepairStack.Held) stack;
        if (!durable.repairedWith().contains(held.itemId())) {
            return new RepairVerdict.WrongMaterial(durable.repairedWith());
        }
        int used = Math.min(fewestToFill(durable.damage(), durable.maximum()), held.count());
        int after = Math.max(0, durable.damage() - used * perMaterial(durable.maximum()));
        return new RepairVerdict.Ready(durable.maximum(), durable.damage(), held.itemId(), used, after);
    }

    /**
     * May a confirm act on this verdict? Only READY. The arming deadline watches this predicate as it watches
     * {@link AnvilDecision#actionable}: a verdict that becomes actionable starts the three seconds from zero.
     */
    public static boolean actionable(RepairVerdict verdict) {
        return verdict instanceof RepairVerdict.Ready;
    }

    /**
     * The confirm's re-evaluation: what was SHOWN against what is TRUE at the click (the {@link AnvilReconcile} idea).
     * Empty when they are equal; otherwise the sentence to say, and nothing is taken. A record's equality covers every
     * field, so a changed count, damage, maximum or material all disagree. SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN.
     *
     * @param displayed what the preview showed; null when the screen was not showing a repair at all
     * @param current   what the slots decide now; null when the middle slot no longer holds a repair material
     */
    public static Optional<String> reconcile(RepairVerdict displayed, RepairVerdict current) {
        if (displayed != null && displayed.equals(current)) return Optional.empty();
        return Optional.of("The repair changed. Check it and try again.");
    }
}
