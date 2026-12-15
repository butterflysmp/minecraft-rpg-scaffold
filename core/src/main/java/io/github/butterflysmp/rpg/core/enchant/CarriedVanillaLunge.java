package io.github.butterflysmp.rpg.core.enchant;

import java.util.List;

/**
 * LUNGE (the seat's brief of 2026-12-14, N1 to N5; Ben: "I'd like for the Vanilla lunge enchantment to be converted to
 * an enchantment in our enchanting system. Weapon specific to spears"). Our Lunge works by CARRYING VANILLA'S OWN
 * ENCHANTMENT on the item, at our active level, so a jab lunges exactly as vanilla's Lunge at that level does. This class
 * decides that level and nothing else; the paper side writes it at every render of a weapon's display
 * ({@code WeaponItems.applyLore}), which the mint, every remint and every enchant write reach.
 *
 * <p>The level is the highest ACTIVE level among the enchants of effect {@code lunge} on the item that NAME this
 * weapon, never more than vanilla's maximum. None active, or none naming the weapon: 0, and the item carries none.
 */
public final class CarriedVanillaLunge {

    /** Vanilla's {@code max_level} for {@code minecraft:lunge} (READ, {@code data/minecraft/enchantment/lunge.json}, 26.3). */
    public static final int VANILLA_MAX_LEVEL = 3;

    private CarriedVanillaLunge() {}

    /**
     * One enchant of effect {@code lunge} on the item: its active level (0 when absent from the active set) and whether
     * its {@code weapon:} list names this weapon.
     */
    public record Source(int activeLevel, boolean namesThisWeapon) {}

    /** The vanilla level to carry: 0 means carry none. */
    public static int level(List<Source> sources) {
        int best = 0;
        for (Source s : sources) {
            if (!s.namesThisWeapon()) continue;
            best = Math.max(best, s.activeLevel());
        }
        return Math.min(best, VANILLA_MAX_LEVEL);
    }
}
