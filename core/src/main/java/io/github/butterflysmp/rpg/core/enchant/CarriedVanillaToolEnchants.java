package io.github.butterflysmp.rpg.core.enchant;

import java.util.List;
import java.util.Optional;

/**
 * SILK TOUCH, FORTUNE AND EFFICIENCY (the seat's brief of 2026-12-17, R6; Ben: <i>"Silk touch, and Fortune will be
 * "weapon specific enchants" aka first column. Efficiency can be a roll for 3rd/4th column"</i>). Our three tool enchants
 * work as {@link CarriedVanillaLunge} does: a tool of ours CARRIES VANILLA'S OWN ENCHANTMENT at a level decided here, so a
 * block breaks, drops and digs exactly as vanilla's enchantment at that level makes it. This class decides that level and
 * nothing else; the paper side writes it at every render of a tool's display ({@code ToolItems.applyLore}).
 *
 * <p>THE LEVEL IS AUTHORED, NOT COMPUTED (the seat's amendment 1, ruling 2, 2026-12-17): each enchant's
 * {@code value_by_level} is "the vanilla level our level N writes on the tool", so our Efficiency III can be vanilla's V
 * while our cap stays {@link EnchantState#MAX_LEVEL}. The level carried is the highest authored value among the enchants
 * of that kind that are ACTIVE on the item and APPLY to this tool, never above vanilla's own maximum. None: 0, and the
 * item carries none.
 *
 * <p>Each kind is decided on its own sources, so an item on which only {@code /rpg enchant} has made Silk Touch and
 * Fortune both active carries both (the table allows one active enchant per column, {@link EnchantSlot#activeIndex}).
 */
public final class CarriedVanillaToolEnchants {

    private CarriedVanillaToolEnchants() {}

    /**
     * The three vanilla enchantments a tool of ours may carry, each with the effect that binds to it and vanilla's own
     * {@code max_level} (READ, the 26.3 server jar's {@code data/minecraft/enchantment/<id>.json}, 2026-12-17).
     */
    public enum Carried {
        SILK_TOUCH(EnchantEffect.SILK_TOUCH, 1),
        FORTUNE(EnchantEffect.FORTUNE, 3),
        EFFICIENCY(EnchantEffect.EFFICIENCY, 5);

        private final EnchantEffect effect;
        private final int vanillaMaxLevel;

        Carried(EnchantEffect effect, int vanillaMaxLevel) {
            this.effect = effect;
            this.vanillaMaxLevel = vanillaMaxLevel;
        }

        public EnchantEffect effect() {
            return effect;
        }

        /** Vanilla's {@code max_level}: no authored value may exceed it, and none is ever carried above it. */
        public int vanillaMaxLevel() {
            return vanillaMaxLevel;
        }

        /** The kind an effect binds to, or empty for every other effect. */
        public static Optional<Carried> of(EnchantEffect effect) {
            for (Carried c : values()) if (c.effect == effect) return Optional.of(c);
            return Optional.empty();
        }
    }

    /**
     * One enchant of a carried kind on the item: its active level (0 when absent from the active set), whether it applies
     * to this tool ({@link #appliesTo}), and its authored {@code value_by_level}.
     */
    public record Source(int activeLevel, boolean appliesToThisTool, List<Integer> vanillaByLevel) {
        public Source {
            vanillaByLevel = vanillaByLevel == null ? List.of() : List.copyOf(vanillaByLevel);
        }
    }

    /**
     * Does an enchant naming {@code named} (its {@code weapon:} list) apply to the tool {@code toolId}? A first-column
     * enchant applies only to the tools it NAMES, as Lunge's does; one naming none (a normal-column enchant) applies to
     * every tool.
     */
    public static boolean appliesTo(List<String> named, String toolId) {
        return named.isEmpty() || named.contains(toolId);
    }

    /**
     * THE CARRY ASKS WHAT THE ROLL ASKS (the seat's ruling on F1, 2026-12-21, F1b): an enchant applies to this tool when it
     * names it (or names none) AND the tool meets the enchant's {@code requires:}, by the same
     * {@link EnchantRoll.Requires#metBy} the roll's pools use, on the tool's {@link EnchantRoll.Has#ofTool}. So Fortune,
     * which names no tool and requires {@code mining_loot}, is never carried by shears, even when a state names it there.
     */
    public static boolean appliesTo(List<String> named, EnchantRoll.Requires requires, EnchantRoll.Has tool,
                                    String toolId) {
        if (requires == null || tool == null) throw new IllegalArgumentException("the requirement and the tool are required");
        return appliesTo(named, toolId) && requires.metBy(tool);
    }

    /** The vanilla level of {@code which} to carry: 0 means carry none. */
    public static int level(Carried which, List<Source> sources) {
        int best = 0;
        for (Source s : sources) {
            if (!s.appliesToThisTool() || s.activeLevel() < 1 || s.vanillaByLevel().isEmpty()) continue;
            // A level past the list (only /rpg enchant can write one) carries the list's last value, as EnchantCurve does.
            int value = s.vanillaByLevel().get(Math.min(s.activeLevel(), s.vanillaByLevel().size()) - 1);
            best = Math.max(best, value);
        }
        return Math.max(0, Math.min(best, which.vanillaMaxLevel()));
    }
}
