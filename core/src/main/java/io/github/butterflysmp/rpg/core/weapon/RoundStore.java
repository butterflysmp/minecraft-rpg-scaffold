package io.github.butterflysmp.rpg.core.weapon;

/**
 * WHERE A WEAPON'S ROUNDS LIVE (the seat's Q1, 2026-12-07; Ben: "unlink the Quiver from Bows and link it to the
 * player"). THE ONE PLACE this is decided: every decision that reads or writes rounds asks {@link #decide}, through
 * {@link WeaponDefinition#roundStore()}, and never re-derives it from the type or the authored size.
 *
 * <table>
 *   <tr><th>the weapon</th><th>its rounds</th></tr>
 *   <tr><td>a bow ({@code ranger_type: bow})</td><td>{@link #PLAYER_QUIVER}: the player's own quiver, one count shared
 *       by every bow he holds, saved on his profile</td></tr>
 *   <tr><td>any weapon with a {@code quiver_size} (shipped: only a {@code ranger_type: crossbow})</td><td>{@link #ITEM}:
 *       its own magazine, on the item, exactly as before</td></tr>
 *   <tr><td>a slingshot, a soul-fed crossbow, every other weapon</td><td>{@link #NONE}</td></tr>
 * </table>
 *
 * <p><b>A bow is decided by its TYPE, before the size is consulted</b>, and {@code WeaponDefinition} refuses a bow that
 * declares a {@code quiver_size}, so the two rows can never both claim a weapon. A weapon that declares no type (test
 * fixtures only: the loader refuses a Ranger weapon without one) is decided by its size alone, as it always was.
 */
public enum RoundStore {

    /** The player's quiver: a bow. The count is his, never the item's; it refills itself and never reloads (2026-12-23). */
    PLAYER_QUIVER,
    /** The weapon's own magazine, stamped on the item. */
    ITEM,
    /** No rounds at all: nothing is spent, nothing reloads. */
    NONE;

    /**
     * THE DECISION. A bow is the player's; a weapon with an authored size carries its own; anything else has none.
     *
     * <p>It takes the two facts rather than the definition so {@code WeaponDefinition} can ask it from its own fields
     * (its compact constructor and {@link WeaponDefinition#roundStore()}), and so the authored size is read here as a
     * value passed in, not through the accessor {@code QuiversSignatureTest} counts the readers of.
     *
     * @param type          the weapon's declared Ranger type, or {@code null} when it declares none
     * @param authoredSize  its {@code quiver_size}, 0 when absent
     */
    public static RoundStore decide(RangerType type, int authoredSize) {
        if (type == RangerType.BOW) return PLAYER_QUIVER;
        return authoredSize > WeaponDefinition.NO_QUIVER ? ITEM : NONE;
    }

    /** Has rounds on its OWN ITEM: a magazine that is stamped, carried across a re-mint, and rendered on its tooltip. */
    public boolean onItem() {
        return this == ITEM;
    }

    /** Spends the PLAYER'S quiver. */
    public boolean players() {
        return this == PLAYER_QUIVER;
    }

    /** Uses a store at all: a shot spends a round. Only {@link #onItem()} reloads. */
    public boolean usesStore() {
        return this != NONE;
    }
}
