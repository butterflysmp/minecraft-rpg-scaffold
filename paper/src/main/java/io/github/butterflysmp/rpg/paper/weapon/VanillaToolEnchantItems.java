package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaToolEnchants;
import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaToolEnchants.Carried;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * SILK TOUCH, FORTUNE AND EFFICIENCY ON THE ITEM (the seat's brief of 2026-12-17, R6): writes VANILLA'S
 * {@code minecraft:silk_touch}, {@code minecraft:fortune} and {@code minecraft:efficiency} onto a tool's meta at the levels
 * {@link CarriedVanillaToolEnchants} decides from our enchant state, or removes each. {@link VanillaLungeItems}' mechanism,
 * for tools. Called from ONE place, {@code ToolItems.applyLore}, which the mint, every remint (the enchant table, the
 * grindstone, the smithing upgrade, the join refresh, {@code /rpg enchant}) and every in-place refresh after an enchant
 * write (the acquire roll, the anvil) reach, so the carried levels follow our state both ways. Vanilla's own tooltip lines
 * are hidden ({@link ItemFlag#HIDE_ENCHANTS}) while ANY of the three is carried; our enchant lines are the ones shown. The
 * glint is untouched: {@code applyLore} sets it from our state explicitly. Unbreaking stays ours and is not mirrored.
 *
 * <p>Needs a running server ({@code ItemMeta}, {@code Enchantment}): no unit test calls it. The decision is held by
 * {@code CarriedVanillaToolEnchantsTest}; the call site by {@code VanillaToolEnchantWiringSignatureTest}. That the client
 * hides the lines, and that a block drops and digs as vanilla's enchantment says, is UNREAD until a boot.
 */
public final class VanillaToolEnchantItems {

    private VanillaToolEnchantItems() {}

    /** Vanilla's enchantment for each kind. Exhaustive with no default arm: a fourth kind does not compile until named. */
    static Enchantment vanilla(Carried kind) {
        return switch (kind) {
            case SILK_TOUCH -> Enchantment.SILK_TOUCH;
            case FORTUNE -> Enchantment.FORTUNE;
            case EFFICIENCY -> Enchantment.EFFICIENCY;
        };
    }

    /** The sources of one kind: every enchant of its effect, at its active level on this state, and whether it applies. */
    static List<CarriedVanillaToolEnchants.Source> sources(Carried kind, ToolDefinition tool, EnchantState state,
            Collection<EnchantDefinition> enchants) {
        List<CarriedVanillaToolEnchants.Source> out = new ArrayList<>();
        // THE CARRY ASKS WHAT THE ROLL ASKS (the seat's ruling on F1, 2026-12-21): the enchant's requires: on the tool's
        // quantities, built where every Has is built (EnchantRollItems.has, core's EnchantRoll.Has.ofTool for a tool). Durable:
        // true, because no carried kind requires durability (Silk Touch and Efficiency require nothing, Fortune mining_loot)
        // and every shipped tool's material has a maximum. No tool rides: nothing is asked of it.
        io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Has has = EnchantRollItems.has(tool, id -> false, true);
        for (EnchantDefinition d : enchants) {
            if (d.effect() != kind.effect()) continue;
            out.add(new CarriedVanillaToolEnchants.Source(state.activeLevel(d.id()),
                    CarriedVanillaToolEnchants.appliesTo(d.weapons(), d.requires(), has, tool.id()), d.valueByLevel()));
        }
        return out;
    }

    /** Carry each of the three at its decided level, or carry none; hide vanilla's lines exactly while one is carried. */
    public static void sync(ItemMeta meta, ToolDefinition tool, EnchantState state, Collection<EnchantDefinition> enchants) {
        boolean any = false;
        for (Carried kind : Carried.values()) {
            int level = CarriedVanillaToolEnchants.level(kind, sources(kind, tool, state, enchants));
            if (level > 0) {
                meta.addEnchant(vanilla(kind), level, true);
                any = true;
            } else {
                meta.removeEnchant(vanilla(kind));
            }
        }
        if (any) {
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        } else {
            meta.removeItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
    }
}
