package io.github.butterflysmp.rpg.paper.build;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.build.LoadoutResolution.Equipped;
import io.github.butterflysmp.rpg.core.build.LoadoutSlot;
import io.github.butterflysmp.rpg.core.weapon.DescriptionTokens;
import io.github.butterflysmp.rpg.core.weapon.WeaponLoreLines;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.nexus.NexusItems;
import io.github.butterflysmp.rpg.paper.weapon.GearLore;
import io.github.butterflysmp.rpg.paper.weapon.Tooltip;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * The Ability Stone item (PLAN-build-system.md section 2.5): mint, identify, and render its name and lore.
 *
 * <p><b>IDENTITY IS {@code Keys.buildStone}, NEVER THE MATERIAL.</b> The stone is an {@code ECHO_SHARD}
 * (ruling 12) -- the material of three accessories (the Ward, Keen and Mending Charms; "universal accessories"
 * until the Artifact rename of 2026-12-20) and of {@code volley_stone} (deleted 2026-11) too
 * (section 2.5.2). {@link #isStone} reads only the PDC key, exactly as {@code NexusItems.isNexus} does.
 *
 * <p>It carries NO {@code weapon_id}, so {@code WeaponFire}, the durability code and every gear scanner
 * ignore it by construction; and no {@code accessory_id}, so {@code Accessories} decodes it as nothing.
 *
 * <p><b>ITS LOOK, BEN 2026-12-17:</b> the name wears the Nexus Menu's gradient ({@link NexusItems#inNexusGradient}), and
 * the lore shows each equipped ability "in the same fashion abilities are on weapons": one block per slot, built from
 * the weapon tooltip's own leaf helpers and laid out by its one assembler ({@link Tooltip}). Until that day the name
 * was a yellow-to-orange gradient ({@code #f1fa8c} to {@code #ffb86c}) and the lore was three lines,
 * "Left click: name", "Right click: name", "Q: name".
 */
public final class StoneItems {

    private StoneItems() {}

    /** Ruling 12. */
    static final Material MATERIAL = Material.ECHO_SHARD;

    /** The input label of each slot. Active 1 and 2 are the weapon's own ("Left-Click", "Right-Click"). */
    static final String ACTIVE_1_INPUT = "left_click";
    static final String ACTIVE_2_INPUT = "right_click";
    /**
     * The Ultimate's label. No weapon has an ultimate key, so {@code WeaponLoreLines.inputLabel} knows none; "Q" is the
     * stone's wording from before 2026-12-17, kept (the seat's L3).
     */
    static final String ULTIMATE_LABEL = "Q";

    /**
     * A fresh stone. Stack size 1 at the source (the standing decision: no custom item stacks above 1),
     * and its lore names the loadout it will cast -- or says there is none yet.
     *
     * @param storeUnavailable the build store failed this session, so the stone is casting the pool
     *                         default; the lore says so (slice 2, gate row BS7)
     * @param derive           this player's derive, {@code Stones.deriveFor}: each ability as his active aspects change
     *                         it, the same definition the cast uses. (A {@code UnaryOperator} is a function that takes a
     *                         value and returns one of the same type.)
     */
    public static ItemStack mint(Keys keys, Optional<Equipped> equipped, boolean storeUnavailable,
                                 AbilityRegistry abilities, UnaryOperator<AbilityDefinition> derive) {
        ItemStack item = new ItemStack(MATERIAL);
        item.editMeta(meta -> {
            meta.displayName(name());
            meta.getPersistentDataContainer().set(keys.buildStone, PersistentDataType.BYTE, (byte) 1);
            meta.setMaxStackSize(1);
            meta.lore(lore(equipped, storeUnavailable, abilities, derive));
            // Vanilla's attribute block, hidden (Ben, 2026-12-17: "I don't want any of them"). Display only; refreshLore too.
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        });
        return item;
    }

    /** The stone's name: "Ability Stone" in the Nexus Menu's gradient, italic off (Ben, 2026-12-17). */
    static Component name() {
        return NexusItems.inNexusGradient("Ability Stone");
    }

    /** Null-safe; presence of the key, not its value -- {@code NexusItems.isNexus}'s rule. */
    public static boolean isStone(ItemStack item, Keys keys) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(keys.buildStone, PersistentDataType.BYTE);
    }

    /**
     * Rewrite a stone's NAME and lore in place, for a loadout that changed under it. Not a stone: untouched.
     *
     * <p>The name too since 2026-12-17, so a stone minted before Ben's new name takes it at the next refresh (join,
     * respawn, a loadout change): exactly what {@link #mint} writes, and no key, no saved shape.
     */
    public static void refreshLore(ItemStack item, Keys keys, Optional<Equipped> equipped, boolean storeUnavailable,
                                   AbilityRegistry abilities, UnaryOperator<AbilityDefinition> derive) {
        if (!isStone(item, keys)) return;
        item.editMeta(meta -> {
            meta.displayName(name());
            meta.lore(lore(equipped, storeUnavailable, abilities, derive));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);   // as mint writes it (2026-12-17), so an old stone gains it here
        });
    }

    /**
     * No loadout: one gray line. A loadout: three ability blocks (Active 1, Active 2, Ultimate), one blank between two,
     * and, when the build store failed, a blank and the red notice -- all placed by {@link Tooltip}, the weapon
     * tooltip's assembler (the red notice rides its footer, which keeps the blank above it).
     */
    static List<Component> lore(Optional<Equipped> equipped, boolean storeUnavailable, AbilityRegistry abilities,
                                UnaryOperator<AbilityDefinition> derive) {
        if (equipped.isEmpty()) {
            return List.of(GearLore.plain("Choose a class and an element to use it.", NamedTextColor.GRAY));
        }
        List<List<Component>> blocks = List.of(
                block(WeaponLoreLines.inputLabel(ACTIVE_1_INPUT), equipped.get().idFor(LoadoutSlot.ACTIVE_1), abilities, derive),
                block(WeaponLoreLines.inputLabel(ACTIVE_2_INPUT), equipped.get().idFor(LoadoutSlot.ACTIVE_2), abilities, derive),
                block(ULTIMATE_LABEL, equipped.get().idFor(LoadoutSlot.ULTIMATE), abilities, derive));
        List<Component> footer = storeUnavailable
                ? List.of(GearLore.plain("Build unavailable -- casting the default.", NamedTextColor.RED))
                : List.of();
        return new Tooltip(List.of(), List.of(), blocks, List.of(), List.of(), footer).lines();
    }

    /**
     * One slot's block, in the weapon's form ({@code WeaponLore.blocks}, its ability block): the gold name and the yellow
     * input, the authored description in gray, and the cadence in dark gray, all read from the DERIVED definition, so the
     * cooldown and cost shown are the ones the stone casts with after his aspects (as the Build screen shows them), and
     * before his cooldown-reduction stat (as a weapon's tooltip, which has no player to ask). An empty slot is "(empty)"
     * in dark gray and an unknown id is the raw id in red, each with the label and nothing else.
     *
     * <p><b>NO DAMAGE LINE (the seat's L4 ruling, 2026-12-17).</b> A weapon's damage line needs its class and its number;
     * a stone has no class, and a stone ability's hit is priced by the caster's held score, enchants, class bonus,
     * charge and crit, so no number here would be the one dealt.
     */
    static List<Component> block(String inputLabel, Optional<String> id, AbilityRegistry abilities,
                                 UnaryOperator<AbilityDefinition> derive) {
        Component label = GearLore.plain(" " + inputLabel, NamedTextColor.YELLOW);
        if (id.isEmpty()) return List.of(GearLore.plain("(empty)", NamedTextColor.DARK_GRAY).append(label));
        Optional<AbilityDefinition> found = abilities.find(id.get());
        if (found.isEmpty()) return List.of(GearLore.plain(id.get(), NamedTextColor.RED).append(label));
        // THE DERIVED DEFINITION, the one the cast uses (Stones.deriveFor; Amendment 2, 2026-12-17): an aspect can move the
        // cooldown and the cost, and the derive never changes the name or the description (AspectApplication.deriveUncached).
        AbilityDefinition ability = derive.apply(found.get());
        List<Component> block = new ArrayList<>();
        block.add(GearLore.plain(plainName(ability.displayName()), NamedTextColor.GOLD).append(label));
        for (String line : DescriptionTokens.fill(ability.description(), ability.cast())) {
            block.add(GearLore.plain(line, NamedTextColor.GRAY));
        }
        String cadence = WeaponLoreLines.cadenceLine(ability.cooldownTicks(), ability.cost());
        if (!cadence.isBlank()) block.add(GearLore.plain(cadence, NamedTextColor.DARK_GRAY));
        return block;
    }

    /**
     * An ability's {@code display_name} with its MiniMessage tags removed (the seat's ruling, 2026-12-17): every stone
     * ability's name carries a colour tag, and a weapon's header is gold plain text, so the tags must never reach the
     * lore. The house's way, as {@code BuildMenu.plainName} and {@code WeaponItems.displayName} do it.
     */
    static String plainName(String displayName) {
        return PlainTextComponentSerializer.plainText().serialize(MiniMessage.miniMessage().deserialize(displayName));
    }
}
