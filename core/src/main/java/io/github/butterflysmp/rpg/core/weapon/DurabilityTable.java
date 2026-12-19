package io.github.butterflysmp.rpg.core.weapon;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * EVERY DURABLE ITEM'S MAXIMUM, BY ITS RARITY (Ben, 2026-12-19: "We need to do a Durability Balance across all items",
 * and his six numbers, Common 596 to Exotic 5680). Authored in {@code content/durability.yml}, read once at enable by
 * {@code DurabilityLoader}, and handed to the four mints, which write it onto every durable item as its own maximum.
 *
 * <p>Which items are durable does not change here: an item is durable exactly when its material has a vanilla maximum, or
 * it is a slingshot ({@code GearItems.maximumAtMint}). This table only says how many uses a durable item has.
 *
 * <p>An immutable value: a {@code record} is a class whose fields are fixed at construction (its accessor
 * {@code byRarity()} reads the field), and the map is copied and wrapped unmodifiable, so nothing can change a loaded
 * table. The constructor refuses a table that does not name every rarity, or names a maximum below {@link #MIN_MAXIMUM}.
 *
 * @param byRarity each rarity's maximum durability
 */
public record DurabilityTable(Map<Rarity, Integer> byRarity) {

    /**
     * The least maximum a rarity may have. At 3 an item has three distinct states the carry can keep apart: unworn (0),
     * worn but usable (1) and broken (2, {@link Durability#isBroken}). Below it {@link Durability#rescale} could not keep
     * a worn, unbroken item unbroken.
     */
    public static final int MIN_MAXIMUM = 3;

    public DurabilityTable {
        if (byRarity == null) throw new IllegalArgumentException("a durability table needs its rarities");
        EnumMap<Rarity, Integer> copy = new EnumMap<>(Rarity.class);
        for (Map.Entry<Rarity, Integer> e : byRarity.entrySet()) {
            if (e.getKey() == null) throw new IllegalArgumentException("a durability table names a null rarity");
            Integer max = e.getValue();
            if (max == null || max < MIN_MAXIMUM) {
                throw new IllegalArgumentException(e.getKey().name().toLowerCase(java.util.Locale.ROOT)
                        + "'s maximum must be a whole number of at least " + MIN_MAXIMUM + ", got: " + max);
            }
            copy.put(e.getKey(), max);
        }
        for (Rarity r : Rarity.values()) {
            if (!copy.containsKey(r)) {
                throw new IllegalArgumentException("a durability table must name every rarity; "
                        + r.name().toLowerCase(java.util.Locale.ROOT) + " is missing");
            }
        }
        byRarity = Collections.unmodifiableMap(copy);
    }

    /** The maximum durability of a durable item of {@code rarity}. */
    public int maximumOf(Rarity rarity) {
        if (rarity == null) throw new IllegalArgumentException("an item's rarity is never null");
        return byRarity.get(rarity);
    }
}
