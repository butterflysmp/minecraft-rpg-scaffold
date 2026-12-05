package io.github.butterflysmp.rpg.core.weapon;

import java.util.Locale;

/**
 * WHICH KIND OF RANGER WEAPON THIS IS: a bow or a crossbow (the Ranger rework, step 2, the seat's T1, 2026-12-05).
 *
 * <p>Ben, 2026-12-05: <i>"I want every ranger weapon type to be identical in function with stats and abilities defining
 * the differences."</i> The type names the function; the content names the stats. Authored as {@code ranger_type:} on
 * every {@code class: ranger} weapon. {@code WeaponLoader} refuses a Ranger weapon that declares none, and
 * {@link WeaponDefinition} refuses each type's forbidden shapes.
 *
 * <p>Each type owns two words: the item it must be carried in, and the name a player reads for its store (T2). The
 * store is ONE mechanism (the seat's F12 (a)): the same {@code quiver_*} item keys under either name.
 */
public enum RangerType {
    BOW("bow", "Quiver"),
    CROSSBOW("crossbow", "Magazine");

    private final String material;
    private final String storeName;

    RangerType(String material, String storeName) {
        this.material = material;
        this.storeName = storeName;
    }

    /** The material token this type must be carried in, as {@code CraftResultToken.token} normalises one. */
    public String material() {
        return material;
    }

    /** What the store is called wherever a player reads it: the tooltip line and the notices (T2). */
    public String storeName() {
        return storeName;
    }

    /** The content token, {@code bow} or {@code crossbow}, or null for anything else. */
    public static RangerType fromName(String raw) {
        if (raw == null) return null;
        for (RangerType type : values()) {
            if (type.name().toLowerCase(Locale.ROOT).equals(raw.trim().toLowerCase(Locale.ROOT))) return type;
        }
        return null;
    }
}
