package io.github.butterflysmp.rpg.core.loot;

/**
 * ONE WORLD EVENT, AS PLAIN VALUES (the seat's loot brief, W8, 2026-12-15). The paper hooks build it; core decides.
 *
 * @param kind             the kind of source
 * @param key              a death's vanilla mob type, a chest's table key (after {@code minecraft:chests/}); empty for a
 *                         barter
 * @param carriesOurMobId  a death only: the mob carries a {@code mob_id} of ours, so it is one of our custom mobs
 * @param playerFound      the player the item would be minted for was found (W3, W4, W5); without one nothing lands
 */
public record WorldDropEvent(WorldDropKind kind, String key, boolean carriesOurMobId, boolean playerFound) {

    public WorldDropEvent {
        java.util.Objects.requireNonNull(kind, "kind");
        key = key == null ? "" : key;
    }
}
