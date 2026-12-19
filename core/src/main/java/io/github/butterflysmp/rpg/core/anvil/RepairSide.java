package io.github.butterflysmp.rpg.core.anvil;

import java.util.List;

/**
 * What the anvil's LEFT slot holds, as far as a repair is concerned. The repair's twin of {@link Side}: paper maps the
 * slot to one of these three and hands it over, and no {@code ItemStack} crosses.
 *
 * <pre>
 *   Empty        the slot holds nothing
 *   NotDurable   one of ours with no durability (a mage weapon, a bone club): nothing to repair, ever
 *   Durable      a maximum, the damage it carries, and the items that repair it (repair.yml's answer for its material)
 * </pre>
 *
 * A {@code sealed interface} lists every kind it may have, so a {@code switch} over it needs no default arm.
 */
public sealed interface RepairSide {

    /** Nothing in the slot. */
    record Empty() implements RepairSide {}

    /** An item of ours whose stack has no maximum durability. */
    record NotDurable() implements RepairSide {}

    /**
     * A durable item.
     *
     * @param maximum      its maximum durability (the stack's own, {@code WeaponDurability.maxOf}); at least 1
     * @param damage       the damage it carries, 0 (unworn) to {@code maximum - 1} (broken, {@code Durability.isBroken})
     * @param repairedWith the items that repair it ({@code RepairTable.materialsFor}); may be empty, when no row names it
     */
    record Durable(int maximum, int damage, List<String> repairedWith) implements RepairSide {
        public Durable {
            if (maximum < 1) throw new IllegalArgumentException("a durable item's maximum is at least 1, got: " + maximum);
            if (damage < 0 || damage >= maximum) {
                throw new IllegalArgumentException("a durable item's damage is 0 to " + (maximum - 1) + ", got: " + damage);
            }
            if (repairedWith == null) throw new IllegalArgumentException("an item's repair materials are a list, maybe empty");
            repairedWith = List.copyOf(repairedWith);
        }
    }

    /** Allocation-free {@link Empty}. */
    RepairSide EMPTY = new Empty();

    /** Allocation-free {@link NotDurable}. */
    RepairSide NOT_DURABLE = new NotDurable();
}
