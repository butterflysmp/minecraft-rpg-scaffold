package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantCodec;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.xp.XpCurve;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Optional;

/**
 * THE BUKKIT HALF OF THE CONVERSION LADDER (the seat's mechanism ruling, 2026-12-20): read an item's step, apply the
 * missing steps through {@code core/enchant/EnchantConversion}, write the result and the stamp, give the XP back, and say
 * so. Every decision is core's and unit-tested there.
 *
 * <h2>ONLY WITH A PLAYER (the seat's B6)</h2>
 *
 * {@link #convertIfDue} takes the player who holds the item, and does nothing without one: no conversion, no stamp. Its
 * callers are the routes that know who holds the item: the join and {@code /rpg refresh} ({@code GearRefresher}), the
 * enchanting table when an item is placed or clicked, and the grindstone before a strip. Every other re-mint (a smithing
 * upgrade, {@code /rpg enchant}, {@code /rpg gearscore}) carries the step as it is ({@code GearItems.carryEnchants}).
 *
 * <h2>THE REFUND'S ROUTE, AND WHY IT DOES NOT RAISE HIS LEVEL</h2>
 *
 * The grindstone's: {@code XpCurve.totalPoints} read, the refund added, written back with {@code setLevel} and
 * {@code setExp}. It is NOT {@code giveExp}, which raises {@code PlayerExpChangeEvent}, the one event
 * {@code RpgListeners.onPlayerExpChange} turns into {@code profiles.addLifetimeXp}: XP given back was earned once already
 * and must not count toward his player level twice. {@code EnchantConversionWiringTest} pins it.
 *
 * <h2>THE ORDER: THE ITEM FIRST, THEN THE XP</h2>
 *
 * CC'S CALL 2026-12-20. The stamp is what makes the refund once, so it is written before the XP moves: if anything threw
 * between the two, the player would lose the refund (visible in the log line, which is written last and would be
 * missing), rather than be paid again at every login.
 */
public final class EnchantConversionItems {

    private EnchantConversionItems() {}

    /** The step {@code meta} is stamped at: absent is 0. */
    public static int stepOf(ItemMeta meta, Keys keys) {
        if (meta == null) return 0;
        Integer step = meta.getPersistentDataContainer().get(keys.enchantStep, PersistentDataType.INTEGER);
        return step == null ? 0 : step;
    }

    /** Stamp {@code meta} at {@code step}. Called by the roll (a new item), the accessory mint, and a conversion. */
    public static void stamp(ItemMeta meta, int step, Keys keys) {
        meta.getPersistentDataContainer().set(keys.enchantStep, PersistentDataType.INTEGER, step);
    }

    /** Remove the stamp: the accessory re-mint's "absent stays absent" ({@code AccessoryItems.carryLadder}). */
    public static void unstamp(ItemMeta meta, Keys keys) {
        meta.getPersistentDataContainer().remove(keys.enchantStep);
    }

    /**
     * IS THIS META DUE A CONVERSION: core's four conditions read off the meta. META-LEVEL so a test drives it over a proxy
     * meta (amendment 2, 2026-12-20: no unit test can build an ItemStack here).
     */
    public static boolean dueFor(ItemMeta meta, boolean holderKnown, Keys keys) {
        if (meta == null) return false;
        String raw = meta.getPersistentDataContainer().get(keys.enchantData, PersistentDataType.STRING);
        return EnchantConversion.due(stepOf(meta, keys), EnchantItems.isRolled(meta, keys), EnchantCodec.readable(raw),
                holderKnown);
    }

    /**
     * Write a conversion's result onto {@code meta}: the stamp always, the new state only where a step changed it (a piece
     * no step touched keeps its blob byte for byte), and then {@code redraw}, the item's lore function, which every
     * enchant write is followed by (T9). {@code convertIfDue} passes {@code GearItems.refreshLore}; a test passes a
     * counter, since no test can render lore without a server.
     */
    public static void writeConverted(ItemMeta meta, EnchantConversion.Result result, Keys keys,
                                      java.util.function.Consumer<ItemMeta> redraw) {
        stamp(meta, result.toStep(), keys);
        if (result.changed()) {
            EnchantItems.write(meta, result.state(), keys);
            redraw.accept(meta);
        }
    }

    /**
     * STEP 2's ITEM HALF (update 6, Ben, 2026-12-20: weapons, armour and shields are unbreakable): when a conversion crossed
     * step 2 on unbreakable gear, its damage is cleared and it becomes as the mint now makes it
     * ({@link GearItems#makeUnbreakable}): no maximum, no damage, the flag where its material would wear. A broken one works
     * again. A tool, the elytra and an accessory are untouched. Every caller re-mints afterwards, and the re-mint makes the
     * same item (its mint writes the same, and {@code GearItems.carryWear} carries no wear onto it); this states it at the
     * step so it holds whatever the caller does next. META-LEVEL, so a test drives it over a proxy meta.
     */
    public static void clearWearAtStepTwo(ItemMeta meta, EnchantConversion.Result result, GearDefinition definition,
                                          int materialMaximum) {
        if (result.fromStep() >= 2 || result.toStep() < 2) return;
        if (!GearItems.unbreakable(definition)) return;
        GearItems.makeUnbreakable(meta, materialMaximum);
    }

    /**
     * Convert {@code item} IN PLACE if it is due, refunding {@code holder}; the caller re-mints it afterwards, so its tooltip
     * is rebuilt from the new state. Returns the result when it converted, empty when it did nothing.
     *
     * @param holder the player who holds the item; null (no player known) is a no-op, and the item stays unstamped
     */
    public static Optional<EnchantConversion.Result> convertIfDue(ItemStack item, GearDefinition definition, Player holder,
                                                                  AdapterContext adapters) {
        if (item == null || definition == null || !item.hasItemMeta()) return Optional.empty();
        Keys keys = adapters.keys();
        ItemMeta read = item.getItemMeta();
        int stamped = stepOf(read, keys);
        if (!dueFor(read, holder != null, keys)) return Optional.empty();
        boolean armour = GearItems.gearClassOf(definition) == GearClass.ARMOR;
        // STEP 2 (update 6, 2026-12-20): what core needs to know about this piece. Its column pools are the rules as they
        // are NOW (EnchantRollItems.has answers no durability for unbreakable gear, so Unbreaking is in none of them).
        boolean durable = EnchantRollItems.durable(item);
        EnchantConversion.Gear gear = new EnchantConversion.Gear(armour, GearItems.unbreakable(definition),
                column -> EnchantRollItems.poolForColumn(column, definition, durable, adapters),
                () -> java.util.concurrent.ThreadLocalRandom.current().nextDouble());
        EnchantConversion.Result result = EnchantConversion.convert(stamped, EnchantItems.read(read, keys), gear,
                () -> EnchantRollItems.freshRoll(item, definition, adapters));
        int materialMaximum = item.getType().getMaxDurability();

        // THE ITEM FIRST (see the class note): the new state where a step changed it, and the stamp always. A piece whose
        // state no step touched keeps its blob byte for byte.
        item.editMeta(meta -> {
            writeConverted(meta, result, keys, m -> GearItems.refreshLore(m, definition, adapters));
            clearWearAtStepTwo(meta, result, definition, materialMaximum);
        });

        if (result.refundPoints() > 0) {
            refund(holder, result.refundPoints());
            // SEAT PLACEHOLDER 2026-12-20: the words and the gray.
            holder.sendMessage(Component.text(EnchantConversion.chatLine(definition.displayName(), result.refundPoints()),
                    NamedTextColor.GRAY));
        }
        // Amendment 1, A4: a stamp-only conversion (every item at a player's first login) logs nothing.
        if (result.logged()) adapters.log().info(EnchantConversion.logLine(holder.getName(), definition.id(), result));
        return Optional.of(result);
    }

    /**
     * {@link #convertIfDue} for an item whose definition the caller has not resolved: its gear id tag, looked up in the
     * registry of that kind, in {@code GearRefresher}'s order (weapon, shield, armour, tool, accessory). SILENT: an item of
     * no kind, or whose content file is gone, is left exactly as it is, as the refresh leaves it.
     */
    public static Optional<EnchantConversion.Result> convertIfDue(ItemStack item, Player holder,
                                                                  io.github.butterflysmp.rpg.core.weapon.WeaponRegistry weapons,
                                                                  io.github.butterflysmp.rpg.core.weapon.ShieldRegistry shields,
                                                                  io.github.butterflysmp.rpg.core.weapon.ArmorRegistry armor,
                                                                  io.github.butterflysmp.rpg.core.weapon.ToolRegistry tools,
                                                                  AdapterContext adapters) {
        Keys keys = adapters.keys();
        Optional<? extends GearDefinition> definition = GearItems.idOf(item, keys.weaponId).flatMap(weapons::find);
        if (definition.isEmpty()) definition = GearItems.idOf(item, keys.shieldId).flatMap(shields::find);
        if (definition.isEmpty()) definition = GearItems.idOf(item, keys.armorId).flatMap(armor::find);
        if (definition.isEmpty()) definition = GearItems.idOf(item, keys.toolId).flatMap(tools::find);
        if (definition.isEmpty()) {
            definition = GearItems.idOf(item, keys.accessoryId).flatMap(adapters.accessories().registry()::find);
        }
        if (definition.isEmpty()) return Optional.empty();
        return convertIfDue(item, definition.get(), holder, adapters);
    }

    /**
     * Give {@code points} back by the grindstone's route (its {@code attemptStrip}): the wallet in points, the refund added,
     * written back through {@code XpCurve}'s exact inverse. Never {@code giveExp}: see the class note.
     */
    static void refund(Player holder, int points) {
        int wallet = XpCurve.totalPoints(holder.getLevel(), holder.getExp());
        int after = Math.max(wallet, wallet + points);   // saturating, as the grindstone's; cannot fire at these sizes
        holder.setLevel(XpCurve.levelFor(after));
        holder.setExp(XpCurve.progressFor(after));
    }
}
