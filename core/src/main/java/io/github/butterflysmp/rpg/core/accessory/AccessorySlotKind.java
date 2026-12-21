package io.github.butterflysmp.rpg.core.accessory;

/**
 * Which of a player's four slots an item is authored for: the one Artifact slot, or any of the three Accessory slots. The
 * content token is the lowercase name ({@code slot: artifact}, {@code slot: accessory}).
 *
 * <p>ARTIFACTS, 2026-12-20 (update 6). BEN: "Class accessories are being turned into Artifacts. Every class has one artifact
 * slot and 3 Accessory slots. classes no longer discriminate what accessories you can use in any way". Until then these were
 * CLASS ({@code slot: class}, gated on the profile class, PLAN-accessories.md ruling A1) and UNIVERSAL
 * ({@code slot: universal}); the kind is still what decides the slot, and nothing else does.
 */
public enum AccessorySlotKind {
    ACCESSORY,
    ARTIFACT;

    /** Case-insensitive lookup for the loader. Null on a miss, so the caller names the file. */
    public static AccessorySlotKind fromName(String name) {
        if (name == null) return null;
        for (AccessorySlotKind kind : values()) {
            if (kind.name().equalsIgnoreCase(name)) return kind;
        }
        return null;
    }

    /** The content token, as authored. */
    public String token() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
