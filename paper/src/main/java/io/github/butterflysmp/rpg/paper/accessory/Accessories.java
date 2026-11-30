package io.github.butterflysmp.rpg.paper.accessory;

import io.github.butterflysmp.rpg.core.accessory.AccessoryContributions;
import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.accessory.AccessoryLoreLines;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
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
     * One decode of a stored record: the four definitions and, per slot, what its guaranteed enchant grants
     * ({@code enchantStats}) and how the sheet names it ({@code enchantParts}); both empty for a slot with none.
     */
    private record Decoded(PlayerAccessories from, List<AccessoryDefinition> worn,
                           List<Map<AccessoryStat, Double>> enchantStats, List<List<String>> enchantParts) {}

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

    /** Per slot, the sheet's parts for its guaranteed enchant ("Mana Bank II", "+20 Max Mana"); empty lists otherwise. */
    public Optional<List<List<String>>> enchantParts(UUID playerId) {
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
                .map(d -> AccessoryContributions.of(d.worn(), profileClass, d.enchantStats()))
                .orElse(AccessoryContributions.NONE);
    }

    /** Drop the memo for a leaving player. */
    public void forget(UUID playerId) {
        decoded.remove(playerId);
    }

    private Decoded decode(PlayerAccessories stored) {
        List<AccessoryDefinition> slots = new ArrayList<>(Collections.nCopies(AccessorySlots.COUNT, null));
        List<Map<AccessoryStat, Double>> stats = new ArrayList<>(Collections.nCopies(AccessorySlots.COUNT, Map.of()));
        List<List<String>> parts = new ArrayList<>(Collections.nCopies(AccessorySlots.COUNT, List.of()));
        for (int slot = 0; slot < AccessorySlots.COUNT; slot++) {
            Optional<ItemStack> item = stored.item(slot).flatMap(VaultCodec::decode);
            Optional<AccessoryDefinition> def = item.flatMap(i -> AccessoryItems.accessoryId(i, keys)).flatMap(registry::find);
            if (def.isEmpty()) continue;
            slots.set(slot, def.get());
            Optional<AccessoryEnchant> declared = def.get().guaranteedEnchant();
            if (declared.isEmpty() || enchants == null) continue;
            enchantOf(declared.get(), EnchantItems.read(item.get(), keys), stats, parts, slot);
        }
        return new Decoded(stored, Collections.unmodifiableList(slots), Collections.unmodifiableList(stats),
                Collections.unmodifiableList(parts));
    }

    /**
     * One slot's guaranteed enchant: its honoured state ({@code GuaranteedEnchant.read}, E6: a missing or unreadable
     * level is starts_at, never above), its value by THE one function armor's Mana Bank uses
     * ({@link WearerStatEnchants#contribution}, E5), and the sheet's two parts. An enchant with no definition grants
     * nothing (the loader refused such an accessory at boot; this is the same fail-soft as {@code EnchantValues}).
     */
    private void enchantOf(AccessoryEnchant declared, EnchantState carried, List<Map<AccessoryStat, Double>> stats,
                           List<List<String>> parts, int slot) {
        EnchantDefinition def = enchants.find(declared.enchantId()).orElse(null);
        if (def == null || def.effect().wearerStat() == null) return;
        EnchantState state = GuaranteedEnchant.read(declared, carried, def.maxLevel());
        double value = WearerStatEnchants.contribution(state, enchants, def.effect());
        int level = state.activeLevel(declared.enchantId());
        if (value != 0.0) stats.set(slot, Map.of(def.effect().wearerStat(), value));
        List<String> p = new ArrayList<>();
        p.add(EnchantLoreLines.label(def.displayName(), level, def.maxLevel()));
        if (value != 0.0) p.add(AccessoryLoreLines.modifier(def.effect().wearerStat(), value, ""));
        parts.set(slot, List.copyOf(p));
    }
}
