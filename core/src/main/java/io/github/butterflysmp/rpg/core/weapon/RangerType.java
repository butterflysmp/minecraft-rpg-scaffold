package io.github.butterflysmp.rpg.core.weapon;

import java.util.Locale;

/**
 * WHICH KIND OF RANGER WEAPON THIS IS: a bow or a crossbow (the Ranger rework, step 2, the seat's T1, 2026-12-05), or a
 * slingshot (S1, 2026-12-06).
 *
 * <p>Ben, 2026-12-05: <i>"I want every ranger weapon type to be identical in function with stats and abilities defining
 * the differences."</i> The type names the function; the content names the stats. Authored as {@code ranger_type:} on
 * every {@code class: ranger} weapon. {@code WeaponLoader} refuses a Ranger weapon that declares none, and
 * {@link WeaponDefinition} refuses each type's forbidden shapes.
 *
 * <p>Each type owns two words (a slingshot, which has no store, owns none it uses): the item it must be carried in, and the name a player reads for its store (T2). The
 * store is ONE mechanism (the seat's F12 (a)): the same {@code quiver_*} item keys under either name.
 */
public enum RangerType {
    BOW("bow", "Quiver", "Quiver", "Arrow"),
    CROSSBOW("crossbow", "Magazine", "Magazine Size", "Round"),
    /**
     * S1 (the seat's brief, 2026-12-06): Ben's "Slingshot, Ranger weapon ... a wind up animation that takes 0.6s" and
     * "The right click is the attack it throws a projectile". No material of its own (null): it is carried in whatever
     * base the content names (never a bow or a crossbow, {@code WeaponDefinition} refuses both) and looks like itself
     * through the pack. No store, so its three store words are never read; "Ammo" stands in for each.
     */
    SLINGSHOT(null, "Ammo", "Ammo", "Ammo");

    private final String material;
    private final String storeName;
    private final String sizeLabel;
    private final String roundNoun;

    RangerType(String material, String storeName, String sizeLabel, String roundNoun) {
        this.material = material;
        this.storeName = storeName;
        this.sizeLabel = sizeLabel;
        this.roundNoun = roundNoun;
    }

    /**
     * N3 (Ben, 2026-12-05: "4. yes magazine size"): the stats sheet's label for the store's size. A bow reads as it did,
     * "Quiver"; a crossbow reads "Magazine Size". The same rule as {@link #storeName()}, keyed on the type.
     */
    public String sizeLabel() {
        return sizeLabel;
    }

    /** N3: what one round in the store is called, singular: "Arrow" (a bow's "+2 Quiver Arrows"), "Round" (a crossbow's). */
    public String roundNoun() {
        return roundNoun;
    }

    /** The material token this type must be carried in, as {@code CraftResultToken.token} normalises one. Null for a
     * slingshot, which names its own base. */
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
