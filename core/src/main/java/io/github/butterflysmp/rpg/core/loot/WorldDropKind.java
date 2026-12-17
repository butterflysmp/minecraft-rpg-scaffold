package io.github.butterflysmp.rpg.core.loot;

/**
 * THE THREE KINDS OF WORLD SOURCE (the seat's loot brief, W1, 2026-12-15): a mob's death, a container's loot roll, and a
 * piglin's barter. Each is named in content by {@link #key()}.
 */
public enum WorldDropKind {
    MOB_DEATH("mob_death"),
    CHEST("chest"),
    BARTER("barter");

    private final String key;

    WorldDropKind(String key) {
        this.key = key;
    }

    /** The name content writes. */
    public String key() {
        return key;
    }

    /** The kind a content name means, or null for a name no kind has. */
    public static WorldDropKind fromName(String name) {
        for (WorldDropKind k : values()) {
            if (k.key.equals(name)) return k;
        }
        return null;
    }
}
