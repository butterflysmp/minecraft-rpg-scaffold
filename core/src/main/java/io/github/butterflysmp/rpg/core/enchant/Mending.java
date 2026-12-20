package io.github.butterflysmp.rpg.core.enchant;

import java.util.ArrayList;
import java.util.List;

/**
 * MENDING (the seat's brief of 2026-12-20, update 6, E2 and E3). Ben, verbatim: "Add Mending into the pool of common
 * enchants for tools", and asked what it should do: "Three levels, 2/3/4 durability per xp point picked up. xp Picked up
 * DOES NOT go to your XP resource but DOES count toward your player level". Asked what happens to the rest once the tool is
 * full: "It goes to you as normal" ("Only the XP needed for the repair is used up. Once the tool is at full durability,
 * picked-up XP fills your XP bar as usual.").
 *
 * <p>OURS, not vanilla's: no item of ours carries {@code minecraft:mending}. The rule is whole-number arithmetic over three
 * numbers: the XP points one pickup carries, the durability the item is missing (its damage value), and the level's rate
 * (durability per point, the file's {@code value_by_level}). Paper reads the items and writes the results
 * ({@code paper.weapon.MendingItems}); every decision is here, where it is unit-tested.
 */
public final class Mending {

    private Mending() {}

    /** The id, which is also its content file's name ({@code content/enchants/mending.yml}). */
    public static final String ID = "mending";

    /**
     * One item's share of one pickup. {@code used}: the points the repair took (they never reach the XP bar);
     * {@code restored}: the durability given back; {@code left}: the points that go on (to the next item, then the bar).
     * A {@code record} is a small immutable class whose fields, constructor and equals Java writes for you.
     */
    public record Repair(int used, int restored, int left) {}

    /** One item in the order: the durability it is {@code missing} and its {@code perPoint} rate (0: no active Mending). */
    public record Target(int missing, int perPoint) {}

    /** A whole pickup over the items in order: one {@link Repair} per target, same order, and the points left at the end. */
    public record Split(List<Repair> repairs, int left) {
        public Split {
            repairs = List.copyOf(repairs);
        }

        /** The points Mending took from this pickup, over every item. */
        public int used() {
            int sum = 0;
            for (Repair r : repairs) sum += r.used();
            return sum;
        }
    }

    /**
     * E2, ONE ITEM: the points USED are the fewest that restore the missing durability, {@code ceil(missing / perPoint)},
     * never more than {@code pickedUp}; the durability restored is {@code min(missing, used x perPoint)}; the rest is left.
     * Nothing missing, no rate, or no points: nothing used, every point left (a negative amount passes through untouched).
     * Whole numbers only; the products are taken in {@code long} (a 64-bit whole number), so nothing overflows.
     *
     * <p>Worked (executed in {@code MendingTest}): {@code (7, 1, 4) -> used 1, restored 1, left 6};
     * {@code (3, 5, 2) -> 3, 5, 0}; {@code (7, 595, 2) -> 7, 14, 0}.
     */
    public static Repair repair(int pickedUp, int missing, int perPoint) {
        if (pickedUp <= 0 || missing <= 0 || perPoint <= 0) return new Repair(0, 0, pickedUp);
        long need = ((long) missing + perPoint - 1) / perPoint;          // ceil(missing / perPoint)
        int used = (int) Math.min(need, pickedUp);
        int restored = (int) Math.min((long) missing, (long) used * perPoint);
        return new Repair(used, restored, pickedUp - used);
    }

    /**
     * E3, THE ORDER (SEAT PLACEHOLDER 2026-12-20): the first target takes the whole pickup's repair, what it does not need
     * goes to the next, and what none needs is {@link Split#left}, which reaches the player's XP bar. Paper gives the
     * targets in the order main hand, off hand, worn elytra; one that is undamaged or has no active Mending is a
     * {@link Target} with 0 missing or 0 rate, which takes nothing.
     */
    public static Split split(int pickedUp, List<Target> targets) {
        List<Repair> out = new ArrayList<>(targets.size());
        int left = pickedUp;
        for (Target t : targets) {
            Repair r = repair(left, t.missing(), t.perPoint());
            out.add(r);
            left = r.left();
        }
        return new Split(out, left);
    }

    /**
     * The level's rate, durability per point: the file's {@code value_by_level} at {@code level} by
     * {@link EnchantCurve#valueAt} (a level above the list reads its last entry), 0 at level 0 or below. The loader holds
     * every entry to a whole number of at least 0.
     */
    public static int perPointAt(List<Integer> valueByLevel, int level) {
        return (int) Math.round(EnchantCurve.valueAt(valueByLevel, level));
    }
}
