package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.accessory.AccessoryBehaviour;
import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.accessory.AccessorySlotKind;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.accessory.AccessoryType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * One accessory, as authored in {@code content/accessories/<id>.yml} -- the fifth gear kind.
 *
 * <p>An accessory is worn in one of a player's four accessory slots (one class, three universal) and
 * adds stat modifiers, drawbacks included. It lives in no equipment slot, so nothing vanilla reads
 * it: its stats are read from THIS definition by the accessory scanner, never from the item. That is
 * load-bearing -- the all-slot scanners read their keys off any equipped stack, main hand included,
 * so an accessory carrying those keys would grant its stats while merely HELD.
 *
 * <p>A record: its fields are fixed at construction, and equals/hashCode come free. It implements
 * the SEALED {@link GearDefinition}, which is what makes every exhaustive switch over gear kinds a
 * compile error until it says what an accessory does there.
 *
 * <h2>What the constructor refuses -- each a named, skipped file in the boot log</h2>
 *
 * <ul>
 *   <li>A class accessory with no {@code class} or {@code type}, a universal one with either, or a
 *       type whose class disagrees with {@code class} (melee wears gauntlets, ranger a quiver, mage a
 *       scroll -- {@link AccessoryType} holds the table).
 *   <li>A material outside {@link #MATERIALS}. The allowlist is the plan's §3.7: each is inert --
 *       not wearable, not ammunition, not food, not placeable, no use action, and not bought by any
 *       villager (measured in the 26.1.2 trade table). {@code ARROW} is therefore refused, which
 *       matters because {@code QuiverAmmo.consume} re-checks only the material.
 *   <li>No modifiers, a zero or non-finite one, or {@link AccessoryStat#CLASS_DAMAGE} on a universal
 *       accessory (a universal item has no class to grant damage to).
 * </ul>
 *
 * <p><b>Negatives are NOT checked here</b>: one bound needs the max-mana base, which lives outside
 * core. The loader applies {@code AccessoryNegatives} to every modifier -- see that class.
 */
public record AccessoryDefinition(
        String id,
        String displayName,
        Rarity rarity,
        String material,
        AccessorySlotKind slot,
        WeaponClass accessoryClass,
        AccessoryType type,
        Map<AccessoryStat, Double> modifiers,
        List<String> flavor,
        AccessoryBehaviour behaviour,
        List<AccessoryEnchant> enchants,
        // THE DEV MARK (the seat's D1, 2026-11-30): a dev item slated for deletion, DECLARED in its file (dev_item: true),
        // never a list of ids in code; the ids do not change. Off a dev server the loader does not register one (D2), no loot
        // table may name one (D3), and its tooltip ends "Dev item" (D4). Nothing else reads it: stats, slots and classes are
        // the same for a marked accessory as for any other.
        boolean devItem
) implements GearDefinition {

    /**
     * The only base materials an accessory may mint onto -- see the class note for what makes each
     * inert. A new material joins here with its reason in {@code PLAN-accessories.md} §3.7's table.
     *
     * <p><b>{@code book} is the one that is NOT inert by itself</b> (the Healing Tome, Ben's material, 2026-11-26). READ in
     * the 26.1.2 server jar: a level-2 librarian BUYS books ({@code villager_trade/librarian/2/book_emerald.json}) and four
     * librarian trades take one as a second cost; the {@code bookshelf_books} tag lets a chiseled bookshelf take one; the
     * {@code lectern_books} tag does NOT (written and writable books only); recipes use one (book and quill, bookshelf,
     * enchanting table); and the enchanting table, anvil and grindstone would take one. Each is closed FOR A MINTED
     * ACCESSORY ONLY, never for a plain book: the merchant and chiseled-bookshelf guards in {@code RpgListeners}
     * ({@code onAccessoryTrade}, {@code onAccessoryShelved}), the crafting guards' {@code isGear} (which knows
     * {@code accessory_id}), and the three hijacked stations' A4 refusals. {@code PLAN-healing-tome.md} H12 has the table.
     *
     * <p><b>{@code lapis_lazuli} is the second that is NOT inert</b> (the Mana Necklace, Ben's material, 2026-11-30: "9.
     * Lapis Lazuli material"; the seat's N2). READ in the 26.1.2 build 74 server jar, every RUNTIME use: the vanilla
     * enchanting table's fuel slot ({@code EnchantmentMenu$3.mayPlace}: {@code is(Items.LAPIS_LAZULI)}); two crafting
     * recipes ({@code recipe/blue_dye.json}, {@code recipe/lapis_block.json}); the {@code trim_materials} tag, which every
     * {@code *_smithing_trim} recipe takes as its addition. NOT a use: the cleric's level-2 trade SELLS lapis for an emerald
     * (it never takes one); it is in no dye, loom or collar tag. Each use is closed FOR A MINTED ACCESSORY ONLY: the
     * enchanting table block is hijacked into our menu (which has one input slot and no fuel slot), the crafting guards'
     * {@code isGear} knows {@code accessory_id}, and {@code RpgListeners.onAccessorySmithing} empties a smithing result
     * that would take one. {@code PLAN-accessory-enchants.md} N2 has the table.
     */
    /*
     * raw_gold is the third that is NOT inert (the Clump of Gold, Ben's material, 2026-11-30: "Any slot, Raw Gold, Loot
     * only"; the seat's G5). READ in the 26.1.2 build 74 server jar, every runtime use: smelting and blasting into a gold
     * ingot (recipe/gold_ingot_from_smelting_raw_gold.json, ..._blasting_raw_gold.json); the 3x3 raw_gold_block recipe;
     * the piglin_loved tag (a piglin wants, picks up and admires one). NOT a use: recipe/raw_gold.json TAKES the block;
     * the block tags (guarded_by_piglins, mineable, needs_iron_tool) name the BLOCK; a hand-over is refused by vanilla
     * (PiglinAi.mobInteract takes only barter currency). Each use is closed FOR ANY MINTED ACCESSORY: the furnace guard
     * (RpgListeners.onAccessoryFurnace*: FurnaceBurnEvent and FurnaceSmeltEvent), the crafting guards' isGear, and the
     * pickup guard (no entity but a player picks up an accessory). AccessoryVanillaUses holds each rule.
     */
    public static final Set<String> MATERIALS =
            Set.of("echo_shard", "netherite_scrap", "shulker_shell", "prismarine_crystals", "book", "lapis_lazuli",
                    "raw_gold");

    /** Every shipped accessory before the Healing Tome: modifiers only, no behaviour. */
    public AccessoryDefinition(String id, String displayName, Rarity rarity, String material, AccessorySlotKind slot,
                               WeaponClass accessoryClass, AccessoryType type, Map<AccessoryStat, Double> modifiers,
                               List<String> flavor) {
        this(id, displayName, rarity, material, slot, accessoryClass, type, modifiers, flavor, null, List.of());
    }

    /** Every shipped accessory before the Mana Necklace: no declared enchant (the eight, E1: "Leave them alone for now"). */
    public AccessoryDefinition(String id, String displayName, Rarity rarity, String material, AccessorySlotKind slot,
                               WeaponClass accessoryClass, AccessoryType type, Map<AccessoryStat, Double> modifiers,
                               List<String> flavor, AccessoryBehaviour behaviour) {
        this(id, displayName, rarity, material, slot, accessoryClass, type, modifiers, flavor, behaviour, List.of());
    }

    /** Every accessory before the dev mark (D1, 2026-11-30): NOT a dev item. */
    public AccessoryDefinition(String id, String displayName, Rarity rarity, String material, AccessorySlotKind slot,
                               WeaponClass accessoryClass, AccessoryType type, Map<AccessoryStat, Double> modifiers,
                               List<String> flavor, AccessoryBehaviour behaviour, List<AccessoryEnchant> enchants) {
        this(id, displayName, rarity, material, slot, accessoryClass, type, modifiers, flavor, behaviour, enchants, false);
    }

    /** True for an accessory that declares guaranteed enchants (the table takes it, E4); false for the eight. */
    public boolean enchantable() {
        return !enchants.isEmpty();
    }

    public AccessoryDefinition {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("accessory id must not be blank");
        }
        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("accessory '" + id + "' has a blank display_name");
        }
        if (rarity == null) {
            throw new IllegalArgumentException("accessory '" + id + "' has no rarity");
        }
        if (material == null || !MATERIALS.contains(material.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("accessory '" + id + "' has material '" + material
                    + "'; it must be one of " + MATERIALS.stream().sorted().toList()
                    + " -- each is inert: not wearable, not ammunition, not food, not placeable,"
                    + " and not bought by any villager");
        }
        material = material.toLowerCase(Locale.ROOT);
        if (slot == null) {
            throw new IllegalArgumentException("accessory '" + id + "' has no slot"
                    + " (universal or class)");
        }
        switch (slot) {
            case UNIVERSAL -> {
                if (accessoryClass != null || type != null) {
                    throw new IllegalArgumentException("accessory '" + id + "' is slot: universal and"
                            + " must not name a class or a type -- those are for slot: class");
                }
            }
            case CLASS -> {
                if (accessoryClass == null || type == null) {
                    throw new IllegalArgumentException("accessory '" + id + "' is slot: class and"
                            + " must name both a class (melee, ranger, mage) and a type"
                            + " (gauntlet, quiver, scroll, tome)");
                }
                if (type.weaponClass() != accessoryClass) {
                    throw new IllegalArgumentException("accessory '" + id + "' is type: "
                            + type.token() + ", which belongs to "
                            + type.weaponClass().name().toLowerCase(Locale.ROOT) + ", not "
                            + accessoryClass.name().toLowerCase(Locale.ROOT));
                }
            }
        }
        if (modifiers == null) modifiers = Map.of();
        enchants = enchants == null ? List.of() : List.copyOf(enchants);
        // M1 (the seat, 2026-11-30; Ben: "Lift the cap generally"): entry 1 is column 1, entry 2 column 2, and so on, so
        // there are at most as many entries as the table has enchant columns. The count is READ from EnchantRoll.SLOTS, which
        // EnchantMenuLayoutTest holds equal to the table's EnchantMenuLayout.SLOTS (paper): no second number is written here.
        if (enchants.size() > io.github.butterflysmp.rpg.core.enchant.EnchantRoll.SLOTS) {
            throw new IllegalArgumentException("accessory '" + id + "' declares " + enchants.size() + " enchants; the"
                    + " enchanting table has " + io.github.butterflysmp.rpg.core.enchant.EnchantRoll.SLOTS
                    + " enchant columns, one enchant each");
        }
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < enchants.size(); i++) {
            AccessoryEnchant e = enchants.get(i);
            if (!seen.add(e.enchantId())) {
                throw new IllegalArgumentException("accessory '" + id + "' declares enchant '" + e.enchantId()
                        + "' twice; each column holds a different enchant");
            }
            // M2 (Ben: "only the first column enchant starts"): entry 1 is active from the mint, every later entry is
            // LOCKED (starts_at 0) until it is unlocked at the table. A content rule, so the files cannot drift from it; it
            // is these two arms to lift when he rules otherwise.
            if (i == 0 && e.startsAt() == 0) {
                throw new IllegalArgumentException("accessory '" + id + "' starts its first enchant '" + e.enchantId()
                        + "' at starts_at 0; the first column's enchant comes active, at 1 or more"
                        + " (Ben: \"only the first column enchant starts\")");
            }
            if (i > 0 && e.startsAt() != 0) {
                throw new IllegalArgumentException("accessory '" + id + "' starts enchant " + (i + 1) + " '" + e.enchantId()
                        + "' at starts_at " + e.startsAt() + "; every enchant after the first starts LOCKED, starts_at 0"
                        + " (Ben: \"only the first column enchant starts\")");
            }
        }
        // E1: an accessory that declares an enchant declares nothing else.
        if (!enchants.isEmpty() && (!modifiers.isEmpty() || behaviour != null)) {
            throw new IllegalArgumentException("accessory '" + id + "' declares an enchant AND "
                    + (!modifiers.isEmpty() ? "modifiers" : "a behaviour") + "; an enchantable accessory carries its enchant"
                    + " only (Ben: \"3. The enchants are the only thing right now\")");
        }
        // H1 (the seat, 2026-11-26): no modifiers is allowed ONLY beside a behaviour, which is then what the tooltip shows.
        // E1: or beside a declared enchant, which is then what the tooltip shows.
        if (modifiers.isEmpty() && behaviour == null && enchants.isEmpty()) {
            throw new IllegalArgumentException("accessory '" + id + "' has no modifiers -- an"
                    + " accessory that changes nothing has nothing to show on its tooltip");
        }
        for (Map.Entry<AccessoryStat, Double> modifier : modifiers.entrySet()) {
            Double amount = modifier.getValue();
            if (modifier.getKey() == null || amount == null || !Double.isFinite(amount) || amount == 0.0) {
                throw new IllegalArgumentException("accessory '" + id + "' has modifier "
                        + modifier.getKey() + ": " + amount + "; every modifier must be a finite,"
                        + " non-zero number");
            }
            if (modifier.getKey() == AccessoryStat.CLASS_DAMAGE && slot != AccessorySlotKind.CLASS) {
                throw new IllegalArgumentException("accessory '" + id + "' grants class_damage but is"
                        + " slot: universal; class damage is granted to the accessory's own class, so"
                        + " only a class accessory may carry it");
            }
        }
        modifiers = modifiers.isEmpty() ? Map.of() : Collections.unmodifiableMap(new EnumMap<>(modifiers));
        flavor = flavor == null ? List.of() : List.copyOf(flavor);
    }

    /** Accessories are never minted by crafting in v1 (ruling A3: admin give only). */
    @Override
    public Optional<String> craftResult() {
        return Optional.empty();
    }

    /** U5: this kind declares no element (2026-11-23), so its unique slot rolls nothing. */
    @Override
    public Optional<String> gearElement() {
        return Optional.empty();
    }
}
