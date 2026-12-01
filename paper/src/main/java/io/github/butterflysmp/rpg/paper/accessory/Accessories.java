package io.github.butterflysmp.rpg.paper.accessory;

import io.github.butterflysmp.rpg.core.accessory.AccessoryContributions;
import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.accessory.AccessoryLoreLines;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantLoreLines;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantItems;
import io.github.butterflysmp.rpg.paper.weapon.WearerStatEnchants;
import org.bukkit.inventory.ItemStack;
import io.github.butterflysmp.rpg.core.accessory.AccessorySlots;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.AccessoryRegistry;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.vault.VaultCodec;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryItems;
import io.github.butterflysmp.rpg.storage.PlayerAccessories;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The accessory kind's runtime: its registry, its store, and the one read everything else makes --
 * "which definitions is this player wearing?".
 *
 * <p>Carried on {@code AdapterContext}, which every screen and command already holds, rather than
 * threaded through the Nexus hub's constructor and the ten call sites that rebuild it.
 *
 * <h2>Decoded once per stored record, not once per reconcile tick</h2>
 *
 * The store holds each item as base64 text. The reconcile loop asks four times a second, and
 * decoding four ItemStacks per player per pass would put the NBT reader on the hottest loop in the
 * plugin. So the decoded definitions are memoised against the stored record's IDENTITY: a write
 * replaces the record, the next read sees a different object and decodes again, and every other read
 * is a map lookup.
 *
 * <p>A slot whose item cannot be decoded, or whose id no longer has a content file, reads as
 * {@code null} -- it contributes nothing, and the stored text is left exactly as it was.
 */
public final class Accessories {

    private final AccessoryRegistry registry;
    private final AccessoryService service;
    private final Keys keys;

    /**
     * One decode of a stored record: the four definitions and, per slot, what its guaranteed enchants grant
     * ({@code enchantStats}) and how the sheet names them ({@code enchantParts}: one parts list per ACTIVE enchant, M7);
     * both empty for a slot with none.
     */
    private record Decoded(PlayerAccessories from, List<AccessoryDefinition> worn,
                           List<Map<AccessoryStat, Double>> enchantStats, List<List<List<String>>> enchantParts,
                           List<Map<EnchantEffect, Integer>> enchantBehaviours, List<Map<String, Integer>> enchantIds) {}

    /**
     * What one worn enchantable accessory grants: per accessory stat, the summed value of its active enchants for that
     * stat (what {@code AccessoryContributions.of} files under the slot's own key), per ACTIVE enchant, in column order,
     * the stats sheet's parts ("Mana Bank II", "+20 Max Mana"), and each ACTIVE accessory-behaviour enchant's level (G1:
     * One of Us). A locked enchant grants nothing and has no line.
     */
    public record WornEnchants(Map<AccessoryStat, Double> stats, List<List<String>> sheetParts,
                               Map<EnchantEffect, Integer> behaviours, Map<String, Integer> behaviourIds) {

        /** Every caller before accessory-behaviour enchants: none. */
        public WornEnchants(Map<AccessoryStat, Double> stats, List<List<String>> sheetParts) {
            this(stats, sheetParts, Map.of());
        }

        /** Every caller before T2 (2026-12-01): no levels by id. */
        public WornEnchants(Map<AccessoryStat, Double> stats, List<List<String>> sheetParts,
                            Map<EnchantEffect, Integer> behaviours) {
            this(stats, sheetParts, behaviours, Map.of());
        }
    }

    private final Map<UUID, Decoded> decoded = new ConcurrentHashMap<>();

    /** The loaded enchants, for an enchantable accessory's curve and cap (E5); null reads every enchant as granting nothing. */
    private final EnchantRegistry enchants;

    public Accessories(AccessoryRegistry registry, AccessoryService service, Keys keys) {
        this(registry, service, keys, null);
    }

    public Accessories(AccessoryRegistry registry, AccessoryService service, Keys keys, EnchantRegistry enchants) {
        this.registry = registry;
        this.service = service;
        this.keys = keys;
        this.enchants = enchants;
    }

    public AccessoryRegistry registry() { return registry; }

    public AccessoryService service() { return service; }

    /**
     * The four slots' definitions, index = slot; {@code null} for an empty or unreadable slot. Empty
     * Optional when the store is not loaded or unusable -- different from four nulls, and the stats
     * sheet says which.
     */
    public Optional<List<AccessoryDefinition>> worn(UUID playerId) {
        return memo(playerId).map(Decoded::worn);
    }

    /** Per slot, the sheet's parts for each ACTIVE guaranteed enchant ({@link WornEnchants#sheetParts}); empty otherwise. */
    public Optional<List<List<List<String>>>> enchantParts(UUID playerId) {
        return memo(playerId).map(Decoded::enchantParts);
    }

    private Optional<Decoded> memo(UUID playerId) {
        Optional<PlayerAccessories> stored = service.accessories(playerId);
        if (stored.isEmpty()) {
            decoded.remove(playerId);
            return Optional.empty();
        }
        Decoded memo = decoded.get(playerId);
        if (memo == null || memo.from() != stored.get()) {
            memo = decode(stored.get());
            decoded.put(playerId, memo);
        }
        return Optional.of(memo);
    }

    /**
     * What the player's accessories contribute, for a profile class of {@code profileClass}: their modifiers, and each
     * WORN enchantable accessory's enchant at the level its stored item carries (E5). Only a worn item is read: this is
     * the store, so a necklace carried, held or in a chest contributes nothing.
     */
    public AccessoryContributions contributions(UUID playerId, String profileClass) {
        return memo(playerId)
                .map(d -> AccessoryContributions.of(d.worn(), profileClass, d.enchantStats(), d.enchantBehaviours(),
                        d.enchantIds()))
                .orElse(AccessoryContributions.NONE);
    }

    /** Drop the memo for a leaving player. */
    public void forget(UUID playerId) {
        decoded.remove(playerId);
    }

    private Decoded decode(PlayerAccessories stored) {
        List<AccessoryDefinition> slots = new ArrayList<>(Collections.nCopies(AccessorySlots.COUNT, null));
        List<Map<AccessoryStat, Double>> stats = new ArrayList<>(Collections.nCopies(AccessorySlots.COUNT, Map.of()));
        List<List<List<String>>> parts = new ArrayList<>(Collections.nCopies(AccessorySlots.COUNT, List.of()));
        List<Map<EnchantEffect, Integer>> behaviourLevels = new ArrayList<>(Collections.nCopies(AccessorySlots.COUNT, Map.of()));
        List<Map<String, Integer>> behaviourIds = new ArrayList<>(Collections.nCopies(AccessorySlots.COUNT, Map.of()));
        for (int slot = 0; slot < AccessorySlots.COUNT; slot++) {
            Optional<ItemStack> item = stored.item(slot).flatMap(VaultCodec::decode);
            Optional<AccessoryDefinition> def = item.flatMap(i -> AccessoryItems.accessoryId(i, keys)).flatMap(registry::find);
            if (def.isEmpty()) continue;
            slots.set(slot, def.get());
            if (!def.get().enchantable() || enchants == null) continue;
            WornEnchants worn = wornEnchants(def.get().enchants(), EnchantItems.read(item.get(), keys), enchants);
            stats.set(slot, worn.stats());
            parts.set(slot, worn.sheetParts());
            behaviourLevels.set(slot, worn.behaviours());
            behaviourIds.set(slot, worn.behaviourIds());
        }
        return new Decoded(stored, Collections.unmodifiableList(slots), Collections.unmodifiableList(stats),
                Collections.unmodifiableList(parts), Collections.unmodifiableList(behaviourLevels),
                Collections.unmodifiableList(behaviourIds));
    }

    /**
     * One worn accessory's guaranteed enchants: the honoured state ({@code AccessoryItems.honoured}, M5: slot by slot, a
     * missing or unreadable slot reads as minted, never above its cap), each stat's value by THE one function armor uses
     * ({@link WearerStatEnchants#contribution}, E5 and M6), and one sheet line's parts per ACTIVE enchant in column order
     * (M7). An enchant with no definition, or whose effect is not a wearer stat, grants nothing (the loader refused such an
     * accessory at boot; this is the same fail-soft as {@code EnchantValues}).
     *
     * <p>Each STAT is computed once over the whole state (so two enchants with one effect would sum, as armor's scan sums a
     * piece), and each LINE's value over that enchant alone. Both shipped enchants have distinct effects, so the two agree.
     */
    public static WornEnchants wornEnchants(List<AccessoryEnchant> declared, EnchantState carried, EnchantRegistry enchants) {
        EnchantState state = AccessoryItems.honoured(declared, carried, enchants);
        Map<AccessoryStat, Double> stats = new java.util.EnumMap<>(AccessoryStat.class);
        List<List<String>> parts = new ArrayList<>();
        Map<EnchantEffect, Integer> behaviours = new java.util.EnumMap<>(EnchantEffect.class);
        Map<String, Integer> behaviourIds = new java.util.LinkedHashMap<>();
        Map<String, Integer> itemLevels = RadiantPulseTerms.levels(state);
        for (AccessoryEnchant e : declared) {
            EnchantDefinition def = enchants.find(e.enchantId()).orElse(null);
            if (def == null || !def.effect().onAccessory()) continue;
            // G1: an ACCESSORY BEHAVIOUR (One of Us) grants no stat: its level is recorded, and its sheet line names what
            // the level grants (core OneOfUs.lines, joined). A locked one: nothing.
            if (def.effect().accessoryBehaviour()) {
                int bl = state.activeLevel(e.enchantId());
                if (bl < 1) continue;
                behaviours.merge(def.effect(), bl, Math::max);
                behaviourIds.putIfAbsent(e.enchantId(), bl);
                // T8 (2026-12-01): Radiant Pulse's line carries the numbers ALL this item's levels give; a modifier's, its own.
                List<String> pulseLines = AccessoryEnchantLines.itemLines(def, bl, itemLevels, enchants::find);
                List<String> p = new ArrayList<>();
                p.add(EnchantLoreLines.label(def.displayName(), bl, def.maxLevel()));
                if (pulseLines.isEmpty()) {
                    p.add(io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine.bare(def, bl, def.gearClass()));
                } else {
                    p.addAll(pulseLines);
                }
                parts.add(List.copyOf(p));
                continue;
            }
            AccessoryStat stat = def.effect().wearerStat();
            if (!stats.containsKey(stat)) {
                double total = WearerStatEnchants.contribution(state, enchants, def.effect());
                if (total != 0.0) stats.put(stat, total);
            }
            int level = state.activeLevel(e.enchantId());
            if (level < 1) continue;   // locked (M2): not active, no line
            double value = WearerStatEnchants.contribution(EnchantState.guaranteed(e.enchantId(), level), enchants,
                    def.effect());
            List<String> p = new ArrayList<>();
            p.add(EnchantLoreLines.label(def.displayName(), level, def.maxLevel()));
            if (value != 0.0) p.add(AccessoryLoreLines.modifier(stat, value, ""));
            parts.add(List.copyOf(p));
        }
        return new WornEnchants(Collections.unmodifiableMap(stats), List.copyOf(parts), Collections.unmodifiableMap(behaviours),
                Collections.unmodifiableMap(behaviourIds));
    }
}
