package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.weapon.ToolWear;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.OptionalInt;
import java.util.function.IntConsumer;

/**
 * The Bukkit half of OUR TOOLS NEVER BREAK (Ben's bug, 2026-12-18). Every decision is {@link ToolWear}, in core; this only
 * reads the item and hands the answer back to the event. Same split as {@link WeaponDurability}, whose item helpers it uses.
 *
 * <p><b>WHY THE WEAR IS CUT, NOT REPLACED.</b> A shield's and an armour piece's vanilla wear is cancelled outright and ours
 * is charged instead. A tool's is kept: vanilla's own amounts (1 a block, the hit's {@code weapon} component, the uses)
 * reach the tool exactly as before, and only the part that would pass {@code max - 1} is cut. READ, javap on the 26.3
 * server jar, {@code ItemStack.hurtAndBreak}: the event is raised with the amount AFTER {@code processDurabilityChange}
 * (vanilla's own Unbreaking roll), the event's {@code getDamage()} is what lands, and a cancel or a 0 returns before
 * {@code applyDamage}, where the break is. So nothing here moves a tool that is not near its floor.
 */
public final class ToolDurability {

    private ToolDurability() {}

    /**
     * Floor one vanilla wear on {@code item}: cancel it at the floor, cut it to land on the floor, play the notice on the
     * crossing. {@code player} is null for a mob's wear (no notice). Called from {@code RpgListeners.onToolItemDamage} and
     * {@code onToolItemDamageByMob}.
     */
    public static void floorVanillaWear(ItemStack item, int amount, IntConsumer setDamage, Runnable cancel,
                                        Player player, Keys keys, CooldownTracker cooldowns) {
        OptionalInt max = WeaponDurability.maxOf(item);
        if (max.isEmpty()) return;
        boolean ours = ToolItems.toolId(item, keys).isPresent();
        int current = WeaponDurability.damageOf(item);
        int landed = ToolWear.landed(ours, current, amount, max.getAsInt());
        if (landed == amount) return;
        if (landed == 0) {
            cancel.run();
            return;
        }
        setDamage.accept(landed);
        if (player != null && ToolWear.crossesIntoBroken(current, landed, max.getAsInt())) {
            ToolBrokenNotice.notify(player, cooldowns);
        }
    }

    /** Is this use of {@code item} by {@code player} refused: a broken tool of ours, outside creative? */
    public static boolean refuses(Player player, ItemStack item, Keys keys) {
        OptionalInt max = WeaponDurability.maxOf(item);
        if (max.isEmpty()) return false;
        return ToolWear.refusesUse(ToolItems.toolId(item, keys).isPresent(),
                player != null && player.getGameMode() == GameMode.CREATIVE,
                WeaponDurability.damageOf(item), max.getAsInt());
    }
}
