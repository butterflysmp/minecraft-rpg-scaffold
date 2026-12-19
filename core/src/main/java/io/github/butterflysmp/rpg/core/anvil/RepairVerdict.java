package io.github.butterflysmp.rpg.core.anvil;

import java.util.List;
import java.util.Locale;

/**
 * What the anvil says about a repair: one READY arm and four named REFUSALS, the repair's twin of {@link AnvilVerdict}.
 *
 * <pre>
 *   SlotEmpty         the left slot holds nothing (or the middle, asked directly; the screen sends an empty middle to the
 *                     transfer, as it does today)
 *   NotDurable        the item has no durability
 *   NothingToRepair   the item is not worn (damage 0)
 *   WrongMaterial     the stack is not what repairs this item; it carries the items that do
 * </pre>
 *
 * Each arm writes its own sentence, read on the preview cell and the confirm button.
 *
 * <p><b>EVERY SENTENCE HERE IS A SEAT PLACEHOLDER, 2026-12-19, OPEN FOR BEN</b>, listed word for word in the PR.
 */
public sealed interface RepairVerdict {

    /** The line the player reads. SEAT PLACEHOLDER 2026-12-19 on every arm. */
    String sentence();

    /**
     * The repair is legal.
     *
     * <p>Every field is a fact of the decision, so two Ready verdicts are equal exactly when they would do the same thing
     * to the same-looking item; the confirm compares the one shown with the one at the click by equality.
     *
     * @param maximum      the item's maximum durability
     * @param damageBefore its damage now
     * @param material     the item id in the middle slot
     * @param used         how many of the stack a confirm takes: the fewest that bring the damage to 0, never more than
     *                     are in the slot
     * @param damageAfter  its damage after the confirm; 0 when the stack was enough
     */
    record Ready(int maximum, int damageBefore, String material, int used, int damageAfter) implements RepairVerdict {
        @Override
        public String sentence() {
            // SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN.
            return "Uses " + used + " x " + nameOf(material) + ". Durability after: " + (maximum - damageAfter) + "/"
                    + maximum + ".";
        }
    }

    /** A slot holds nothing. */
    record SlotEmpty() implements RepairVerdict {
        @Override
        public String sentence() {
            return "Place the item to repair on the left.";   // SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN
        }
    }

    /** The item has no durability: a mage weapon, a bone club. */
    record NotDurable() implements RepairVerdict {
        @Override
        public String sentence() {
            return "This item has no durability to repair.";   // SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN
        }
    }

    /** The item is not worn. */
    record NothingToRepair() implements RepairVerdict {
        @Override
        public String sentence() {
            return "This item is not worn. There is nothing to repair.";   // SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN
        }
    }

    /**
     * The stack is not what repairs this item.
     *
     * <p>The sentence is short, because it is a button's name and a cell's name; {@link #remedy} names the items that do
     * repair it, on its own line, because a family can list many (thirteen planks).
     *
     * @param repairedWith the items that repair the item on the left, in repair.yml's order; empty when no row names it
     */
    record WrongMaterial(List<String> repairedWith) implements RepairVerdict {
        public WrongMaterial {
            if (repairedWith == null) throw new IllegalArgumentException("a wrong material carries the right ones, maybe none");
            repairedWith = List.copyOf(repairedWith);
        }

        @Override
        public String sentence() {
            return "That does not repair this item.";   // SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN
        }

        /** What does repair it. SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN (both forms). */
        public String remedy() {
            if (repairedWith.isEmpty()) return "Nothing repairs this item here.";
            return "It is repaired with " + listOf(repairedWith) + ".";
        }
    }

    /** An item id as a player reads it: {@code iron_ingot} is "iron ingot". */
    static String nameOf(String itemId) {
        return itemId.replace('_', ' ').toLowerCase(Locale.ROOT);
    }

    /** "a", "a or b", "a, b or c". */
    static String listOf(List<String> ids) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) out.append(i == ids.size() - 1 ? " or " : ", ");
            out.append(nameOf(ids.get(i)));
        }
        return out.toString();
    }
}
