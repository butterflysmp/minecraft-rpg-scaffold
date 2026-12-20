package io.github.butterflysmp.rpg.core.enchant;

import java.util.List;

/**
 * LOOTING (the seat's brief of 2026-12-20 and its amendments 1 and 2; Ben: "Add Looting Enchant into the Common enchant
 * pool for weapons", and "Each level should equal a Vanilla level"). Our Looting works by CARRYING VANILLA'S OWN
 * {@code minecraft:looting} on the weapon, at the vanilla level our active level writes, so a mob's own loot table rolls
 * its drops exactly as vanilla's Looting at that level does. This class decides that level and nothing else; the paper
 * side writes it at every render of a weapon ({@code WeaponItems.applyLore}), {@link CarriedVanillaLunge}'s route.
 *
 * <p>Vanilla reads it off the KILLER'S MAIN HAND at the death (READ, 26.3: {@code EnchantedCountIncreaseFunction} and
 * {@code LootItemRandomChanceWithEnchantedBonusCondition} take the level from the loot context's attacking entity,
 * {@code EnchantmentHelper.getEnchantmentLevel}, looting's slots being {@code mainhand}); {@code MobDeathSystem} makes a
 * credited kill one the player made, so that entity is the player.
 *
 * <p>The level is the highest vanilla level among the ACTIVE enchants of effect {@code looting} that apply to this
 * weapon, never above vanilla's maximum. None active, or none applying: 0, and the item carries none.
 */
public final class CarriedVanillaLooting {

    /** Vanilla's {@code max_level} for {@code minecraft:looting} (READ, {@code data/minecraft/enchantment/looting.json}, 26.3). */
    public static final int VANILLA_MAX_LEVEL = 3;

    private CarriedVanillaLooting() {}

    /**
     * One enchant of effect {@code looting} on the item: its active level (0 when absent from the active set), whether its
     * class list admits this weapon, and its authored {@code value_by_level} (the vanilla level each of our levels writes).
     * A record is a small immutable class whose fields are its constructor's arguments.
     */
    public record Source(int activeLevel, boolean appliesToThisWeapon, List<Integer> vanillaByLevel) {
        public Source {
            vanillaByLevel = vanillaByLevel == null ? List.of() : List.copyOf(vanillaByLevel);
        }
    }

    /** The vanilla looting level to carry: 0 means carry none. */
    public static int level(List<Source> sources) {
        int best = 0;
        for (Source s : sources) {
            if (!s.appliesToThisWeapon() || s.activeLevel() < 1 || s.vanillaByLevel().isEmpty()) continue;
            // A level past the list (only /rpg enchant can write one) carries the list's last value, as EnchantCurve does.
            int value = s.vanillaByLevel().get(Math.min(s.activeLevel(), s.vanillaByLevel().size()) - 1);
            best = Math.max(best, value);
        }
        return Math.max(0, Math.min(best, VANILLA_MAX_LEVEL));
    }
}
