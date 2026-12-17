package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.paper.adapter.Keys;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;

/**
 * The {@code crit_chance_boost_TEMP} and {@code crit_damage_boost_TEMP} dev items.
 *
 * FIXTURES, exactly like {@code attack_speed_boost_TEMP} and {@code health_boost_TEMP}, and for the
 * same reason: crit chance bases at 0.15 and crit damage at 1.0, and no content grants either yet, so
 * without a source "gear can modify it" is provable only by unit test. These make both halves
 * something you can hold and feel. They come out when real content grants crit. See NEXT.md, with the
 * other _TEMP fixtures owing removal.
 *
 * <p>TWO stats in one class rather than two classes, because they are the same fixture twice over --
 * same PDC shape, same slot scan, same reconcile discipline, differing only in which key they carry
 * and which stat they converge. Splitting them would duplicate every line below to vary one field.
 *
 * <p>Both amounts are BONUSES, not resolved values: crit chance resolves {@code 0.15 + Σ(modifiers)}
 * and crit damage {@code 1.0 + Σ(modifiers)}. So {@link #DEFAULT_CHANCE_BOOST} of 0.35 yields a
 * resolved 0.5 -- one swing in two, unmistakable over a short boot rather than a rate you would have
 * to count a hundred swings to believe -- and {@link #DEFAULT_DAMAGE_BOOST} of 1.0 yields a resolved
 * 2.0, i.e. a 3.0x crit against the base 2.0x.
 *
 * <p>Keyed by EQUIPMENT SLOT, like every other fixture, so whatever route an item leaves by -- swap,
 * drop, break, death, {@code /clear} -- it is simply absent from the next scan and the reconciler
 * drops its source. No departure event to miss.
 */
public final class CritModifierItems {

    private CritModifierItems() {}

    /** +0.35 on a base of 0.15 -> a resolved 0.5: crits half the time. Countable in a short boot. */
    public static final double DEFAULT_CHANCE_BOOST = 0.35;

    /** +1.0 on a base of 1.0 -> a resolved 2.0 bonus, i.e. a 3.0x crit rather than 2.0x. */
    public static final double DEFAULT_DAMAGE_BOOST = 1.0;

    /**
     * THE CHANCE FIXTURE'S MATERIAL: a gold nugget, NOT a golden sword (the seat's W1, 2026-11-29). READ in the boot of
     * {@code d79366ad}: {@code /rpg critchance -1} gave the fixture as a GOLDEN_SWORD, and moving it to the off hand
     * re-minted it through CONVERT ON ARRIVAL as a plain {@code golden_sword} weapon (content/weapons/golden_sword.yml
     * claims the material), losing the boost. The fixture's PDC key is not a gear id, so the arrival rule sees an untagged
     * claimed sword, which is exactly what it is for. <b>The fix is the fixture's</b>: it is a dev item, so it moves to a
     * material no weapon claims, and the arrival rule gains no exemption. {@code CritFixtureArrivalTest} runs the arrival
     * rule, built from the shipped content, against both fixtures' materials.
     */
    public static final Material CHANCE_MATERIAL = Material.GOLD_NUGGET;

    /**
     * THE DAMAGE FIXTURE'S MATERIAL: a ghast tear, NOT a golden axe (the seat's ruling 1 on PR D, 2026-12-17, W1's
     * precedent: "the fix is the fixture's"). From 2026-12-17 a TOOL's craft_result claims arrival too, and
     * {@code content/tools/golden.yml} claims {@code golden_axe}, so the old fixture would have been re-minted as a plain
     * Golden Axe on its first slot move, losing the boost. A ghast tear is claimed and used by nothing of ours (READ: no
     * mention in main sources or content on 2026-12-17), and vanilla gives it no placement, food, equip or use action
     * (INFERRED, not read in the server jar), so the fixture reads as it did: its PDC key, from any equipment slot
     * ({@link #desired}). {@code CritFixtureArrivalTest} holds that no gear claims it.
     */
    public static final Material DAMAGE_MATERIAL = Material.GHAST_TEAR;

    /** Mint a crit_chance_boost_TEMP granting {@code amount} crit chance while held or worn. */
    public static ItemStack mintChance(Keys keys, double amount) {
        return mint(keys.critChanceBoost, amount, CHANCE_MATERIAL,
                "<gold>Crit Chance <gray>(+" + amount + ")");
    }

    /** Mint a crit_damage_boost_TEMP granting {@code amount} crit BONUS while held or worn. */
    public static ItemStack mintDamage(Keys keys, double amount) {
        return mint(keys.critDamageBoost, amount, DAMAGE_MATERIAL,
                "<gold>Crit Damage <gray>(+" + amount + ")");
    }

    /**
     * The crit-CHANCE modifiers the player's equipped items justify right now, keyed by slot. The
     * "desired" set {@code CombatantStats.reconcileCritChanceModifiers} converges to.
     */
    public static Map<String, Double> desiredChanceModifiers(Player player, Keys keys) {
        return desired(player, keys.critChanceBoost);
    }

    /** The crit-DAMAGE modifiers, same shape. See above. */
    public static Map<String, Double> desiredDamageModifiers(Player player, Keys keys) {
        return desired(player, keys.critDamageBoost);
    }

    private static ItemStack mint(NamespacedKey key, double amount, Material material, String name) {
        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.displayName(MiniMessage.miniMessage()
                    .deserialize(name + " <dark_gray>[TEMP]")
                    .decoration(TextDecoration.ITALIC, false));
            meta.getPersistentDataContainer().set(key, PersistentDataType.DOUBLE, amount);
        });
        return item;
    }

    private static Map<String, Double> desired(Player player, NamespacedKey key) {
        Map<String, Double> desired = new HashMap<>();
        EntityEquipment equipment = player.getEquipment();
        if (equipment == null) return desired;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Double amount = boostAmount(equipment.getItem(slot), key);
            if (amount != null) desired.put(slot.name(), amount);
        }
        return desired;
    }

    /** The bonus this item grants under {@code key}, else null. Untagged rejects first. */
    private static Double boostAmount(ItemStack item, NamespacedKey key) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.DOUBLE);
    }
}
