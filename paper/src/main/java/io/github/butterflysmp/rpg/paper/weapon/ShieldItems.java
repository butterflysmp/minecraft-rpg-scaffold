package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.weapon.ShieldDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;

/**
 * Minting a shield item, and recognising one. An item is one of ours IFF it carries the
 * {@code shield_id} PDC tag -- no tag, not a shield, and the system leaves it untouched. That
 * boundary is the same one {@link WeaponItems} draws with {@code weapon_id}, and it is what lets a
 * plain vanilla shield keep behaving exactly like a plain vanilla shield.
 *
 * <p>This is the only place that reads or writes the {@code shield_id} tag.
 *
 * <p><b>Deliberate duplication of {@link WeaponItems}.</b> mint / remint / carry-forward repeat that
 * class's shape. Factoring a shared {@code GearItems} now would mean designing the abstraction from
 * a single example; when armor lands there will be three call sites to check it against. What is
 * NOT duplicated is anything with real logic in it -- {@link WeaponItems#displayName} is called
 * directly, and the durability helpers on {@link WeaponDurability} are reused because they ask pure
 * ITEM questions, not weapon questions.
 *
 * <p>What a shield does not have: no attribute modifiers of its own (a shield pins no attack stats).
 * <b>It DOES carry {@code HIDE_ATTRIBUTES} since 2026-12-17</b>, written in {@link #applyLore} so the
 * mint, the re-mint and the in-place refresh all carry it, on Ben's word that day: <i>"Can we remove the
 * "When in main hand" under pickaxes. I haven't checked where these appear across the game but I don't
 * want any of them"</i>. Until then this said there was <i>"nothing to hide, and adding the flag anyway
 * would suppress the tooltip lines of any vanilla attributes the material carries"</i>; suppressing those
 * lines is now what is wanted, on every item we mint. The flag is DISPLAY ONLY: never strip the modifiers
 * with {@code setAttributeModifiers} instead ({@code ArmorItems}' javadoc says what that breaks).
 */
public final class ShieldItems {

    private ShieldItems() {}

    /**
     * Mint a fresh shield from its definition.
     *
     * The block DR is deliberately NOT written onto the item -- not as a PDC value, and not as a
     * {@code blocks_attacks} component. The rider reads it from the loaded {@link ShieldDefinition}
     * every time it resolves a block, so a content edit plus {@code /rpg refresh} changes what
     * every existing shield does. Baking it would make the number an instance fact and give every
     * shield in every chest its own private copy of a value the content file is supposed to own.
     */
    public static ItemStack mint(ShieldDefinition shield, AdapterContext adapters) {
        Keys keys = adapters.keys();
        ItemStack item = new ItemStack(materialOf(shield.material()));

        item.editMeta(meta -> {
            meta.displayName(WeaponItems.displayName(shield.displayName(), shield.rarity()));
            meta.getPersistentDataContainer().set(keys.shieldId, PersistentDataType.STRING, shield.id());
            meta.setMaxStackSize(1);   // a shield is always a single item
            // Ben, 2026-12-19: every durable item carries its RARITY's maximum as its own (GearItems.applyDurability).
            GearItems.applyDurability(meta, shield, item.getType(), adapters.durability());
            applyLore(meta, shield, adapters);
        });
        return item;
    }

    /**
     * Write this item's whole lore: current content, plus the enchant block THIS ITEM's own state
     * calls for. Rebuilds rather than appends, for the reasons {@code WeaponItems.applyLore}
     * records -- calling it twice produces the same lore, so no edit path can double the block.
     *
     * The glint is driven by the same {@code state.effective()} list the lore renders, so an
     * enchanted shield shimmers and an unenchanted one does not, and the two can never disagree.
     */
    /**
     * Re-render this shield's DISPLAY onto meta already being edited. {@code WeaponItems}' door of
     * the same name, for the same reason, and the third of four that {@link GearItems#refreshLore}
     * dispatches to. Renders lore and glint only -- it stamps nothing and rolls nothing.
     */
    public static void refreshLore(ItemMeta meta, ShieldDefinition shield, AdapterContext adapters) {
        applyLore(meta, shield, adapters);
    }

    /**
     * TRUE TOOLTIPS (2026-11-26, T11/T13): the shield's stat block off a decoded state, with no meta: what
     * {@link #applyLore} renders, extracted unchanged for the consistency test. Damage Reduction with its own Bulwark.
     */
    public static List<Component> statLore(ShieldDefinition shield, EnchantState state,
                                           io.github.butterflysmp.rpg.paper.content.EnchantRegistry enchants,
                                           java.util.OptionalInt score) {
        return ShieldLore.build(shield, EnchantValues.totalFor(state, enchants, EnchantEffect.BLOCK_DR), score);
    }

    /**
     * THE SHIELD'S TOOLTIP, pure (the seat's O1 and O4, 2026-12-12): its blocks with the enchant names closing the HEAD,
     * assembled by {@link Tooltip}. {@link #applyLore} writes exactly this.
     */
    public static List<Component> tooltip(ShieldDefinition shield, EnchantState state,
                                          io.github.butterflysmp.rpg.paper.content.EnchantRegistry enchants,
                                          java.util.OptionalInt score) {
        return ShieldLore.blocks(shield, EnchantValues.totalFor(state, enchants, EnchantEffect.BLOCK_DR), score)
                .withEnchants(EnchantLore.lines(state, enchants, GearItems.gearClassOf(shield))).lines();
    }

    private static void applyLore(ItemMeta meta, ShieldDefinition shield, AdapterContext adapters) {
        EnchantState state = EnchantItems.read(meta, adapters.keys());
        // The tooltip shows the EFFECTIVE block, composed from the same state the enchant block
        // below is rendered from -- so the "Block: 65%" line and the "Bulwark III" line beneath it
        // can never disagree, and neither can disagree with the rider, which composes through the
        // same Bulwark.effectiveDr.
        meta.lore(tooltip(shield, state, adapters.enchants(), GearScoreItems.readMeta(meta, adapters.keys())));
        meta.setEnchantmentGlintOverride(!state.effective().isEmpty());
        // Vanilla's attribute block, hidden (Ben, 2026-12-17). DISPLAY ONLY; here so an old shield gains it at its next render.
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
    }

    /**
     * Resolve a shield's material string to a Bukkit Material, falling back to a vanilla shield.
     *
     * The fallback is load-bearing in a way {@code WeaponItems}' sword fallback is not. A weapon
     * that falls back to the wrong material still swings; a shield that falls back to something
     * without vanilla's block behaviour would mint and render perfectly and then never block
     * anything. Falling back to SHIELD keeps a typo'd material a COSMETIC bug rather than a
     * mechanical one.
     */
    private static Material materialOf(String material) {
        Material resolved = Material.matchMaterial(material);
        return resolved != null ? resolved : Material.SHIELD;
    }

    /**
     * The shield id of ANY item, if it is one of ours. The one place the tag is read.
     *
     * Null-guarded like {@code WeaponItems.weaponId}, because {@code Inventory#getContents()} is
     * mostly nulls and this is called against arbitrary slots.
     */
    public static Optional<String> shieldId(ItemStack item, Keys keys) {
        return GearItems.idOf(item, keys.shieldId);
    }

    /** The shield id of the player's main-hand item, if it is one of ours. */
    public static Optional<String> heldShieldId(Player player, Keys keys) {
        return shieldId(player.getInventory().getItemInMainHand(), keys);
    }

    /**
     * Which hand, if either, is holding the one of our shields that vanilla is actually using.
     *
     * <p><b>The ACTIVE hand is authoritative, not a positional preference.</b>
     * {@link LivingEntity#getActiveItemHand()} is the hand vanilla itself has raised, which is the
     * only reading that stays correct for a mixed loadout: a player holding a vanilla shield in the
     * hand they raised and one of ours in the other must get NO custom mitigation, because the hit
     * vanilla blocked was blocked by the vanilla item. A positional offhand-first read would find
     * our shield, apply its DR to a block it had no part in, and charge ITS durability for the
     * other item's work -- wrong twice, and silently.
     *
     * <p>So when there is an active item the answer is FINAL in both directions: the active hand
     * holds one of our shields, or nothing here does. There is deliberately no fall-through to the
     * other hand.
     *
     * <p>The slot comes back directly rather than via {@code getActiveItem()} and a stack
     * comparison, which the plan originally called for. Matching stacks is ambiguous exactly where
     * it matters -- two identical shields, one per hand, are {@code isSimilar} to each other -- and
     * this API answers the question without guessing.
     *
     * <p>The positional fallback survives only for {@code !hasActiveItem()}, which a real block
     * should never reach (vanilla cannot block without a raised item). It exists so a caller that
     * asks outside a block -- a future refresher or gate -- still gets a sensible "where is the
     * shield" answer instead of an empty one. Offhand first there, because that is where a shield
     * lives in play.
     *
     * <p>This answers "which shield is RAISED", not "was the block valid". Validity is vanilla's
     * call, read off the damage event; see {@link ShieldBlock}.
     *
     * <h2>SOMETHING NOW WRITES THE FIELD THIS READS, AND IT IS SAID HERE AS WELL AS THERE</h2>
     *
     * <p>{@code hasActiveItem()} and {@code getActiveItemHand()} are the platform's held-use state.
     * Until slice H1 everything in this project only READ it; {@code PlumeDraw} now WRITES it,
     * calling {@code clearActiveItem()} on the release of a drawn Dragon's Plume to stop vanilla
     * firing an arrow and consuming one from the player's bag.
     *
     * <p><b>They cannot overlap, and the reason is that the field is SINGULAR.</b> A player has one
     * active item: if a Plume is being drawn, no shield is raised in that state, and the clear runs
     * only when the RELEASED item is one of our bows. So this method can never observe a clear
     * {@code PlumeDraw} caused -- and if it somehow did, the honest answer is the one it already
     * gives, since nothing is being used.
     *
     * <p><b>That is a claim about the platform's state machine, and THIS IS THE LAYER THAT HAS
     * ALREADY BEEN WRONG ONCE HERE:</b> {@link ShieldBlock} records {@code isBlocking()} as
     * direction-blind, boot-witnessed at 107 and 160 degrees off the victim's facing. So H1 carries
     * a negative boot row -- eat, raise a shield, fire an ordinary bow, and confirm none of them
     * broke -- rather than resting on the paragraph above.
     */
    public static Optional<EquipmentSlot> shieldHand(LivingEntity entity, Keys keys) {
        EntityEquipment equipment = entity.getEquipment();
        if (equipment == null) return Optional.empty();

        if (entity.hasActiveItem()) {
            EquipmentSlot active = entity.getActiveItemHand();
            return shieldId(equipment.getItem(active), keys).isPresent()
                    ? Optional.of(active)
                    : Optional.empty();   // vanilla is using something that is not ours -- final
        }

        if (shieldId(equipment.getItemInOffHand(), keys).isPresent()) {
            return Optional.of(EquipmentSlot.OFF_HAND);
        }
        if (shieldId(equipment.getItemInMainHand(), keys).isPresent()) {
            return Optional.of(EquipmentSlot.HAND);
        }
        return Optional.empty();
    }

    /**
     * Rebuild an existing shield item's DISPLAY from the definition loaded NOW, keeping everything
     * the item itself earned -- its wear and its enchant state.
     *
     * A full re-mint rather than a lore patch, for the reason {@code WeaponItems.remint} records:
     * material is baked at mint, so a content edit that changes it cannot be applied by rewriting
     * meta on the old stack.
     *
     * <p>Order is load-bearing and identical to the weapon path: carry the instance data across
     * FIRST, then rebuild lore, so the enchant block is rendered from state that has actually
     * arrived rather than from the empty container mint left behind.
     */
    public static ItemStack remint(ItemStack old, ShieldDefinition current, AdapterContext adapters) {
        ItemStack fresh = mint(current, adapters);
        ItemMeta oldMeta = old.getItemMeta();
        if (oldMeta == null) return fresh;   // no meta means no tag; the caller would not have got here
        fresh.editMeta(meta -> {
            GearItems.carryInstanceData(oldMeta, meta, adapters.keys().shieldId,
                    adapters.keys(), old.getType(), fresh.getType());
            applyLore(meta, current, adapters);
        });
        return fresh;
    }

    /**
     * Copy the old shield's INSTANCE data onto the freshly minted one. Everything not copied here
     * is DISPLAY and is rebuilt from current content.
     *
     * Three things, the same three the weapon path carries and for the same reasons: the id; the
     * accumulated wear, whose loss would be a relog-to-repair exploit; and the enchant blob, whose
     * loss would cost a player an unlock they earned.
     */

    /**
     * Carry the item's enchant state across the re-mint.
     *
     * <p>The RAW STRING moves -- deliberately not decoded and re-encoded, so a blob written by a
     * future build in a grammar this one cannot parse arrives byte for byte. Only readers parse.
     * The two keys move INDEPENDENTLY: state without the flag is an item enchanted by hand, the
     * flag without state is a roll that came up empty, and both are legal. Verbatim the contract
     * {@code WeaponItems.carryEnchants} documents, because it is the same container.
     *
     * <p>2026-12-19: except a CANONICAL {@code v1} string whose candidate cap cuts a column, which is rewritten to the
     * cut alone ({@code GearItems.carriedEnchantData}). Every other string still moves byte for byte.
     */

    /**
     * Carry accumulated durability damage across the re-mint, clamped so a material change can
     * never turn a display refresh into a destroyed item. {@link Durability#clamp} is the same
     * floor the dev commands and the break gate apply.
     */
}
