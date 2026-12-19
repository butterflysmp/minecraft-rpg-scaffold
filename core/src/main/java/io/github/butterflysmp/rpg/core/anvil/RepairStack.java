package io.github.butterflysmp.rpg.core.anvil;

/**
 * What the anvil's MIDDLE slot holds, for a repair: nothing, or a stack of one plain item, by its id and its count. paper
 * hands over a stack only when it is a plain vanilla item that {@code repair.yml} names for SOME gear; whether it repairs
 * the item on the left is {@link AnvilRepair#evaluate}'s question.
 */
public sealed interface RepairStack {

    /** Nothing in the slot. */
    record Empty() implements RepairStack {}

    /**
     * A stack.
     *
     * @param itemId its item id ({@code iron_ingot})
     * @param count  how many are in the slot; at least 1
     */
    record Held(String itemId, int count) implements RepairStack {
        public Held {
            if (itemId == null || itemId.isEmpty()) throw new IllegalArgumentException("a held stack has an item id");
            if (count < 1) throw new IllegalArgumentException("a held stack holds at least one, got: " + count);
        }
    }

    /** Allocation-free {@link Empty}. */
    RepairStack EMPTY = new Empty();
}
