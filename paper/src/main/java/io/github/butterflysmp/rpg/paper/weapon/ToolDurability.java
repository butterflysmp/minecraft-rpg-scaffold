package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.enchant.Unbreaking;
import io.github.butterflysmp.rpg.core.weapon.HitWear;
import io.github.butterflysmp.rpg.core.weapon.ToolWear;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.OptionalInt;
import java.util.concurrent.ThreadLocalRandom;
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
 * {@code applyDamage}, where the break is. So nothing here moves a tool that is not near its floor, except our Unbreaking.
 *
 * <p><b>OUR UNBREAKING (amendment 1, T1, 2026-12-18)</b> acts here, the tool's one wear site, as it does at a weapon's and a
 * shield's: one {@code Unbreaking.consumes} roll per point of vanilla's amount, before the floor ({@code ToolWear.wearToLand}).
 * Vanilla's own Unbreaking never acts on a tool of ours: {@code VanillaToolEnchantItems} carries only Silk Touch, Fortune and
 * Efficiency, and the arrival mint carries no vanilla enchantment, so the two cannot both act on one tool.
 */
public final class ToolDurability {

    private ToolDurability() {}

    /**
     * Floor one vanilla wear on {@code item}: cancel it at the floor, cut it to land on the floor, play the notice on the
     * crossing. {@code player} is null for a mob's wear (no notice). Called from {@code RpgListeners.onToolItemDamage} and
     * {@code onToolItemDamageByMob}.
     *
     * <p><b>A MINTED WEAPON TOO (the seat's G2, 2026-12-19, after Ben's "tools can fully break").</b> Vanilla wears a sword
     * or a spear of ours (READ, the 26.3 server jar: a landed hit's 1 through {@code ItemStack.postHurtEnemy}, a broken
     * block's 2 through {@code Item.mineBlock}), and with no floor it destroyed one at its maximum. Now a weapon of ours
     * whose vanilla wear reaches here (one no earlier handler cancelled: a vanilla-shot weapon's is, in
     * {@code onVanillaShotWeaponWear}) is floored by core's {@code ToolWear.decideWeapon}: kept, broken, and the weapon's
     * own broken notice on the crossing. Our Unbreaking is not rolled on it (SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN).
     *
     * <p><b>ONE WEAR A HIT (Ben, 2026-12-19: "1 a hit (Recommended)"; the seat's H1).</b> {@code chargedHit} is asked for a
     * weapon of ours only, once: was ours charged for the landed hit this wear belongs to ({@code HitWear.Window#take})? Then
     * core's {@code HitWear.decide} cancels vanilla's point; otherwise it is G2's answer exactly. A mob's wear passes
     * {@code () -> false}.
     */
    public static void floorVanillaWear(ItemStack item, int amount, IntConsumer setDamage, Runnable cancel,
                                        Player player, Keys keys, CooldownTracker cooldowns,
                                        io.github.butterflysmp.rpg.core.weapon.ArmorRegistry armor,
                                        java.util.function.BooleanSupplier chargedHit) {
        OptionalInt max = WeaponDurability.maxOf(item);
        if (max.isEmpty()) return;
        // THE ELYTRA (BEN, 2026-12-19: "Gliding only"): a glide piece of ours (ArmorWear.floorsVanillaWear, core) is floored
        // here exactly as a tool is, its own Unbreaking rolled; its crossing tells him with the ARMOUR notice.
        boolean glide = ArmorDurability.floorsVanillaWear(item, keys, armor);
        boolean ours = ToolItems.toolId(item, keys).isPresent() || glide;
        boolean weapon = !ours && WeaponItems.weaponId(item, keys).isPresent();
        int current = WeaponDurability.damageOf(item);
        // T1 (amendment 1): OUR Unbreaking, read off THE TOOL's own stack, rolled per point the way ShieldDurability draws.
        int unbreaking = ours ? EnchantItems.activeLevel(item, keys, Unbreaking.ID) : 0;
        // N1 (amendment 2): the whole decision is core's, executed in ToolWearTest; this only carries it out.
        // G2: a weapon of ours is core's decideWeapon, executed in WeaponVanillaWearTest.
        // H1: and a charged hit's wear is cancelled, core's HitWear.decide, executed in HitWearTest. Asked of a weapon only.
        boolean charged = weapon && chargedHit.getAsBoolean();
        ToolWear.Decision decision = weapon ? HitWear.decide(charged, charged, current, amount, max.getAsInt())
                : ToolWear.decide(ours, current, amount, max.getAsInt(), unbreaking,
                () -> ThreadLocalRandom.current().nextDouble());
        if (decision.action() == ToolWear.Action.CANCEL) cancel.run();
        if (decision.action() == ToolWear.Action.SET) setDamage.accept(decision.amount());
        if (decision.tellPlayer() && player != null && weapon) BrokenNotice.notify(player, cooldowns);
        if (decision.tellPlayer() && player != null && !weapon && !glide) ToolBrokenNotice.notify(player, cooldowns);
        if (decision.tellPlayer() && player != null && glide) ArmorBrokenNotice.notify(player, cooldowns);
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
