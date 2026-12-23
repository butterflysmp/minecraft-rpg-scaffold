package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.hud.StatsBarText;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Minting an armor piece, and recognising one. An item is one of ours IFF it carries the
 * {@code armor_id} PDC tag -- no tag, not ours, and the system leaves it untouched. The same
 * boundary {@link WeaponItems} draws with {@code weapon_id} and {@link ShieldItems} with
 * {@code shield_id}.
 *
 * <p>This is the only place that reads or writes the {@code armor_id} tag.
 *
 * <h2>What minting does NOT do, and why that is the whole point of this slice</h2>
 *
 * <p><b>CORRECTED 2026-11-25 (A1):</b> the piece's Defense is now its AUTHORED {@code defense:}, read by
 * {@code DefenseModifierItems.scan} through {@code ArmorDefenseSource} by tag and then by material -- still not
 * written onto the stack, so an untagged piece of the same material reads the same number (A3). The account below
 * is slice 1's, kept as written:
 *
 * <p>It does not give the piece its Defense. It never did and it must not start.
 * {@code DefenseModifierItems.armorOf} sources Defense from
 * {@code ItemType.getDefaultAttributeModifiers(slot)} -- VANILLA's own armor points for the
 * material -- and that read is blind to anything on the stack. Since a minted piece's authored
 * Defense mirrors exactly those vanilla points, a minted diamond helmet and a plain one contribute
 * the identical 3, through the identical code path, with no change to the Defense source anywhere.
 * That is the claim this slice makes, and the boot gate witnesses it by reproducing the vanilla
 * ladder 3 to 11 to 17 to 20 on minted pieces.
 *
 * <h2>HIDE_ATTRIBUTES, and the one edit that would silently break the armor bar</h2>
 *
 * The flag is DISPLAY ONLY. The piece keeps granting its vanilla armor, which is required:
 * {@code ArmorBarOverride} cancels the native armor sum and refills the bar from damage reduction,
 * and {@code Defense.barModifier}'s input IS that native sum. Hiding a tooltip line does not touch
 * it.
 *
 * <p><b>Never call {@code setAttributeModifiers} to strip the armor instead.</b> {@code armorOf}
 * reads the MATERIAL's defaults, not the stack's, so stripping them leaves it still reporting 20 for
 * a full diamond set while the live attribute is 0. {@code barModifier} would then be off by the
 * whole set, the bar would be visibly wrong, the Defense stat would still look right, and nothing
 * anywhere would fail. It is the quietest way to break this slice.
 *
 * <p>The flag is present here for the reason {@code WeaponItems.mint} states: the custom lore block IS
 * the stat display, so vanilla's must be hidden or the tooltip carries two sets of numbers saying
 * different things. Armor has two lines to hide, and the second of them -- Armor Toughness --
 * advertises a stat this project does not implement at all. (This said the flag was absent from
 * {@link ShieldItems} until 2026-12-17; since then every item we mint carries it, tools and shields
 * included, on Ben's word: <i>"I don't want any of them"</i>.)
 *
 * <p><b>Deliberate duplication of {@link ShieldItems} and {@link WeaponItems}.</b> mint / remint /
 * carry-forward repeat their shape. This is the THIRD copy, and the one the project has been waiting
 * for: factoring a shared {@code GearItems} is the immediate follow-up PR, with three call sites to
 * check the abstraction against rather than two. What is NOT duplicated is anything with logic in it
 * -- {@link WeaponItems#displayName}, {@link RarityColors}, {@code EnchantItems}, {@code EnchantLore}
 * and {@link WeaponDurability}'s pure-ITEM helpers are all called directly.
 */
public final class ArmorItems {

    private ArmorItems() {}

    /**
     * Mint a fresh piece from its definition.
     *
     * <p>The Defense number is deliberately NOT written onto the item -- not as a PDC value and not
     * as an attribute modifier. The tooltip renders it from the loaded {@link ArmorDefinition} at
     * mint time, and the STAT comes from vanilla independently. Baking it would create a third place
     * for the truth about a diamond helmet to live, and the two that already exist are one too many
     * -- which is why {@code ArmorConsistency} checks them against each other at boot.
     *
     * <p>(2026-11-25, A1: the stat now reads the same loaded definition the tooltip does, so there is ONE place,
     * the content file; still not baked, for the reason above. ArmorConsistency checks coverage now, A2.)
     */
    public static ItemStack mint(ArmorDefinition armor, AdapterContext adapters) {
        Keys keys = adapters.keys();
        ItemStack item = new ItemStack(materialOf(armor.material(), armor.slot()));

        item.editMeta(meta -> {
            meta.displayName(WeaponItems.displayName(armor.displayName(), armor.rarity()));
            meta.getPersistentDataContainer().set(keys.armorId, PersistentDataType.STRING, armor.id());
            meta.setMaxStackSize(1);   // a piece of armor is always a single item

            // Hide vanilla's "+8 Armor" and "+2 Armor Toughness" tooltip lines. DISPLAY ONLY -- the
            // modifiers stay, and must, because the armor bar's cancellation is computed from them.
            // See the class javadoc: stripping them instead is the quiet way to break this.
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

            // Ben, 2026-12-19: every durable item carries its RARITY's maximum as its own (GearItems.applyDurability).
            GearItems.applyDurability(meta, armor, item.getType(), adapters.durability());

            applyLore(meta, armor, adapters);
        });
        return item;
    }

    /**
     * Rebuild an existing piece against current content, carrying its instance data forward.
     *
     * <p>Order is load-bearing and identical to the weapon and shield paths: carry the instance data
     * across FIRST, then rebuild lore, so the enchant block is rendered from state that has actually
     * arrived rather than from the empty container mint left behind.
     */
    public static ItemStack remint(ItemStack old, ArmorDefinition current, AdapterContext adapters) {
        ItemStack fresh = mint(current, adapters);
        ItemMeta oldMeta = old.getItemMeta();
        if (oldMeta == null) return fresh;   // no meta means no tag; the caller would not have got here
        fresh.editMeta(meta -> {
            GearItems.carryInstanceData(oldMeta, meta, adapters.keys().armorId,
                    adapters.keys(), old.getType(), fresh.getType());
            applyLore(meta, current, adapters);
        });
        return fresh;
    }

    /**
     * NETHERITE AT THE SMITHING TABLE, FOR AN ARMOR PIECE (RULING A, the seat's addendum 1 to the tools brief, 2026-12-02).
     * {@link WeaponItems#upgrade}'s shape, by the seat's ruling of ONE mechanism: the base re-minted AS the upgrade (the carry
     * is {@code GearItems.carryInstanceData}: wear as the same share of the bar (Ben, 2026-12-19), enchants and the rolled mark as raw bytes,
     * the gear score, and since 2026-12-02 an armor TRIM, {@code GearItems.carryTrim}), then the id restamped to the
     * upgrade's, since the carry copied the base's. Name and lore are the upgrade's. NOT carried, because the carry never
     * carried it: a leather piece's dye (no leather piece has an upgrade row).
     */
    public static ItemStack upgrade(ItemStack base, ArmorDefinition into, AdapterContext adapters) {
        ItemStack fresh = remint(base, into, adapters);
        fresh.editMeta(meta -> meta.getPersistentDataContainer().set(adapters.keys().armorId,
                org.bukkit.persistence.PersistentDataType.STRING, into.id()));
        return fresh;
    }

    /**
     * Write this item's whole lore: current content, plus the enchant block THIS ITEM's own state
     * calls for. Rebuilds rather than appends, so no edit path can double the block.
     *
     * The glint is driven by the same {@code state.effective()} list the lore renders, so an
     * enchanted piece shimmers and an unenchanted one does not, and the two cannot disagree.
     */
    /**
     * Re-render this piece's DISPLAY onto meta already being edited. {@code WeaponItems}' door of the
     * same name, and the second of four that {@link GearItems#refreshLore} dispatches to. Renders
     * lore only -- it stamps nothing and rolls nothing.
     */
    public static void refreshLore(ItemMeta meta, ArmorDefinition armor, AdapterContext adapters) {
        applyLore(meta, armor, adapters);
    }

    private static void applyLore(ItemMeta meta, ArmorDefinition armor, AdapterContext adapters) {
        EnchantState state = EnchantItems.read(meta, adapters.keys());
        // The tooltip shows the EFFECTIVE Defense, composed from the same state the enchant block
        // below is rendered from -- so the "Defense: 17" line and the "Protection III" line beneath
        // it can never disagree, and neither can disagree with the reconcile scan, which composes
        // through the same GearScore.armorDefense (Protection.effectiveDefense until 2026-12-20).
        // Protection composes INTO the Defense line; Growth adds a line of its own. One entry per
        // flat-stat enchant, so Slice 2b's Mana Bank is a second element here and nothing else.
        meta.lore(tooltip(armor, state, adapters.enchants(), GearScoreItems.readMeta(meta, adapters.keys())));
        meta.setEnchantmentGlintOverride(!state.effective().isEmpty());
    }

    /**
     * Add a bonus line for one flat-stat effect, if this piece grants any of it.
     *
     * Keyed on the EFFECT, never on an enchant id, so a second max-health enchant would appear here
     * without a code change -- the rule { EnchantValues} already follows and the reason there
     * is no { Growth.ID}.
     */
    /**
     * TRUE TOOLTIPS (2026-11-26, T11/T13): the piece's stat block off a decoded state, with no meta: what
     * {@link #applyLore} renders, extracted unchanged so the consistency test can drive it. Shipped behaviour and wording
     * stand (the seat): Defense with its own Protection, "Health: +N" for Growth, "Mana: +N" for Mana Bank.
     */
    public static List<Component> statLore(ArmorDefinition armor, EnchantState state,
                                           io.github.butterflysmp.rpg.paper.content.EnchantRegistry enchants,
                                           java.util.OptionalInt score) {
        return statBlocks(armor, state, enchants, score).lines();
    }

    /**
     * THE PIECE'S TOOLTIP, pure (the seat's O1 and O4, 2026-12-12): {@link #statBlocks} with the enchant names closing the
     * HEAD, assembled by {@link Tooltip}. {@link #applyLore} writes exactly this.
     */
    public static List<Component> tooltip(ArmorDefinition armor, EnchantState state,
                                          io.github.butterflysmp.rpg.paper.content.EnchantRegistry enchants,
                                          java.util.OptionalInt score) {
        return statBlocks(armor, state, enchants, score).withEnchants(EnchantLore.lines(state, enchants, GearItems.gearClassOf(armor))).lines();
    }

    /** {@link #statLore}'s blocks, before the assembler. */
    public static Tooltip statBlocks(ArmorDefinition armor, EnchantState state,
                                     io.github.butterflysmp.rpg.paper.content.EnchantRegistry enchants,
                                     java.util.OptionalInt score) {
        List<ArmorLore.StatBonus> bonuses = new ArrayList<>();
        addBonus(bonuses, state, enchants, EnchantEffect.MAX_HEALTH,
                ArmorLoreLines.MAX_HEALTH_LABEL, StatsBarText.HEALTH_COLOR);
        addBonus(bonuses, state, enchants, EnchantEffect.MAX_MANA,
                ArmorLoreLines.MAX_MANA_LABEL, StatsBarText.MANA_COLOR);
        // Mana Battery (the seat's B5, 2026-11-27): one line as Mana Bank's, by the same helper, keyed on the effect.
        // U1 (2026-11-27; Ben: "Yes the mana battery's tooltip should read /5"): its value in the sheet's unit, "+3/5s".
        double battery = EnchantValues.totalFor(state, enchants, EnchantEffect.MANA_REGEN);
        if (battery > 0) bonuses.add(new ArmorLore.StatBonus(battery, ArmorLoreLines.MANA_REGEN_LABEL,
                StatsBarText.MANA_COLOR, ArmorLoreLines.manaBatteryValue(battery)));
        // Recovery (the seat's R4, 2026-11-28): Mana Battery's line for health regen, "Health Regen: +3/5s", in the health
        // colour, by the same record. Placed after Mana Battery's (CC'S CALL: the regen lines adjacent).
        double recovery = EnchantValues.totalFor(state, enchants, EnchantEffect.HEALTH_REGEN);
        if (recovery > 0) bonuses.add(new ArmorLore.StatBonus(recovery, ArmorLoreLines.HEALTH_REGEN_LABEL,
                StatsBarText.HEALTH_COLOR, ArmorLoreLines.recoveryValue(recovery)));
        // Chronos (the seat's T7, 2026-11-28): "Cooldown Reduction: 30%", placed as Mana Bank's line is, by the same record.
        // The percent as the seam applies it (clamped). Wording SEAT PLACEHOLDER 2026-11-28.
        double chronos = EnchantValues.totalFor(state, enchants, EnchantEffect.COOLDOWN_REDUCTION);
        if (chronos > 0) bonuses.add(new ArmorLore.StatBonus(chronos, ArmorLoreLines.COOLDOWN_REDUCTION_LABEL,
                io.github.butterflysmp.rpg.paper.hud.StatsSheet.COOLDOWN_COLOR, ArmorLoreLines.chronosValue(chronos)));
        // Soul Bank (the seat's S6, 2026-11-28): "Max Souls: +30", Mana Bank's line for the second resource, by the same
        // helper, in the souls colour. Placed LAST (CC'S CALL: the newest line, as the souls field is last on the bar).
        // Wording and colour SEAT PLACEHOLDERS 2026-11-28.
        addBonus(bonuses, state, enchants, EnchantEffect.MAX_SOULS,
                ArmorLoreLines.MAX_SOULS_LABEL, StatsBarText.SOULS_COLOR);
        return ArmorLore.blocks(armor, EnchantValues.totalFor(state, enchants, EnchantEffect.DEFENSE), bonuses, score);
    }

    private static void addBonus(List<ArmorLore.StatBonus> into, EnchantState state,
                                 io.github.butterflysmp.rpg.paper.content.EnchantRegistry enchants, EnchantEffect effect,
                                 String label, net.kyori.adventure.text.format.NamedTextColor color) {
        double points = EnchantValues.totalFor(state, enchants, effect);
        if (points > 0) into.add(new ArmorLore.StatBonus(points, label, color));
    }

    /**
     * Resolve a piece's material string to a Bukkit Material, falling back to the LEATHER item for
     * its slot.
     *
     * <p>The fallback is per-slot rather than one constant, and that is not tidiness. A typo'd
     * material must still mint something wearable IN THE SLOT THE DEFINITION DECLARES: falling back
     * to a single material would mint a chestplate for a definition that says {@code head}, which
     * then reconciles into the CHEST key and shows a Helmet footer -- wrong in the stat, wrong in
     * the tooltip, and consistent enough to look deliberate. Leather because it is the tier whose
     * points are smallest, so a fallback that escapes notice grants the least.
     */
    private static Material materialOf(String material, ArmorSlot slot) {
        Material resolved = Material.matchMaterial(material);
        if (resolved != null) return resolved;
        return switch (slot) {
            case HEAD -> Material.LEATHER_HELMET;
            case CHEST -> Material.LEATHER_CHESTPLATE;
            case LEGS -> Material.LEATHER_LEGGINGS;
            case FEET -> Material.LEATHER_BOOTS;
        };
    }

    /**
     * The armor id of ANY item, if it is one of ours. The one place the tag is read.
     *
     * Null-guarded like {@code WeaponItems.weaponId}, because {@code Inventory#getContents()} is
     * mostly nulls and this is called against arbitrary slots.
     */
    public static Optional<String> armorId(ItemStack item, Keys keys) {
        return GearItems.idOf(item, keys.armorId);
    }

    /**
     * The armor id of the player's MAIN-HAND item, if it is one of ours.
     *
     * <p>Main hand, not the worn slots, and deliberately: this exists for {@code /rpg enchant},
     * which edits the piece a player is HOLDING. A worn-slot reader is what a future refresher or a
     * set-bonus pass would want, and neither exists yet -- adding one now would be a method with no
     * caller to keep it honest.
     */
    public static Optional<String> heldArmorId(Player player, Keys keys) {
        return armorId(player.getInventory().getItemInMainHand(), keys);
    }

    /**
     * Copy the old piece's INSTANCE data onto the freshly minted one. Everything not copied here is
     * DISPLAY and is rebuilt from current content.
     *
     * The same three things the weapon and shield paths carry, for the same reasons: the id; the
     * accumulated wear, whose loss would be a relog-to-repair exploit; and the enchant blob, whose
     * loss would cost a player an unlock they earned.
     */

    /**
     * Carry the item's enchant state across the re-mint.
     *
     * <p>The RAW STRING moves -- deliberately not decoded and re-encoded, so a blob written by a
     * future build in a grammar this one cannot parse arrives byte for byte. The two keys move
     * INDEPENDENTLY: state without the flag is an item enchanted by hand, the flag without state is
     * a roll that came up empty, and both are legal.
     */

    /**
     * Carry accumulated durability damage across the re-mint, clamped so a material change can never
     * turn a display refresh into a destroyed item.
     */
}
