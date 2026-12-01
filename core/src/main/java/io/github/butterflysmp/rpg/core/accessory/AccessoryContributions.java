package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.combat.ManaRegen;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.ClassDamageModifiers.ClassGrant;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a player's worn accessories contribute to each stat, keyed by the source name the
 * reconcilers use -- the pure half of the accessory scanner. The paper half reads the store and the
 * profile, and hands this the four slots.
 *
 * <p>A record: an immutable value with its fields fixed at construction.
 *
 * <h2>The source keys: {@code accessory:<slot>}, and why the prefix</h2>
 *
 * {@code Stat.putModifier} is put-or-REPLACE, and every reconciler clears each applied source absent
 * from the map it is handed. So an accessory's key must not equal any other scanner's key, or one
 * would silently replace the other. The existing keys are bare {@code EquipmentSlot} names
 * ({@code "CHEST"}) or {@code "<prefix>:"+SLOT}; the {@code accessory:} prefix is disjoint from all
 * of them, which {@code AccessorySourceKeysTest} asserts against every prefix rather than trusting
 * the comments -- four of which were found describing the quiver keys wrongly.
 *
 * <p>No internal key here contains {@code quiver} (ruling A2).
 *
 * <h2>The merges are NAMED, TWO-ARGUMENT, and the reason is measured</h2>
 *
 * {@link #merged} and {@link #mergedGrants} take both maps, so dropping a source is dropping an
 * argument, which does not compile. The quiver-size merge in {@code PlayerHealthSystem} was inline
 * until the mutation that deleted its {@code putAll} reddened nothing in the whole suite. They do not
 * throw on a key collision: a throw would crash the reconcile loop, and collisions are made
 * impossible by the disjointness test instead.
 */
public record AccessoryContributions(Map<AccessoryStat, Map<String, Double>> byStat,
                                     Map<String, ClassGrant> classGrants,
                                     List<ActiveBehaviour> behaviours,
                                     // G1 (the seat, 2026-11-30): each ACCESSORY-BEHAVIOUR enchant (One of Us) active on a
                                     // CONTRIBUTING slot, at the highest level any such slot holds it (the max rule
                                     // EnchantState.effective keeps: a duplicate is never a gain). Read by OneOfUsGuard.
                                     Map<io.github.butterflysmp.rpg.core.enchant.EnchantEffect, Integer> enchantBehaviours,
                                     // T2 (the seat, 2026-12-01): each CONTRIBUTING slot whose item carries an active
                                     // accessory-behaviour enchant, with ITS OWN levels by enchant id, so a behaviour and its
                                     // modifiers are read from the SAME worn item (never the max across slots). Read by
                                     // TomePulses.
                                     List<EnchantedSlot> enchantedSlots) {

    /**
     * A behaviour that is ACTIVE this pass (the seat's H3): its accessory is in {@code slot} and contributes by the same
     * rule as every stat here. Read by {@code TomePulses} from the reconcile pass's one reading, never a second reading
     * of the slot.
     */
    public record ActiveBehaviour(int slot, String accessoryId, AccessoryBehaviour behaviour) {}

    /**
     * One contributing slot's active accessory-behaviour enchants (T2): the slot, its accessory's id, and each such enchant's
     * level on THAT item, by enchant id, in column order.
     */
    public record EnchantedSlot(int slot, String accessoryId, Map<String, Integer> levelsById) {
        public EnchantedSlot {
            levelsById = Collections.unmodifiableMap(new java.util.LinkedHashMap<>(levelsById));
        }
    }

    /** Every caller before T2: no per-item reading. */
    public AccessoryContributions(Map<AccessoryStat, Map<String, Double>> byStat, Map<String, ClassGrant> classGrants,
                                  List<ActiveBehaviour> behaviours,
                                  Map<io.github.butterflysmp.rpg.core.enchant.EnchantEffect, Integer> enchantBehaviours) {
        this(byStat, classGrants, behaviours, enchantBehaviours, List.of());
    }

    /** Every caller before behaviours existed: no behaviour active. */
    public AccessoryContributions(Map<AccessoryStat, Map<String, Double>> byStat, Map<String, ClassGrant> classGrants) {
        this(byStat, classGrants, List.of(), Map.of());
    }

    /** Every caller before accessory-behaviour enchants (G1): none active. */
    public AccessoryContributions(Map<AccessoryStat, Map<String, Double>> byStat, Map<String, ClassGrant> classGrants,
                                  List<ActiveBehaviour> behaviours) {
        this(byStat, classGrants, behaviours, Map.of());
    }

    /** The prefix every accessory source key carries. */
    public static final String SOURCE_PREFIX = "accessory:";

    /** Nothing worn, or nothing readable: every stat contributes an empty map. */
    public static final AccessoryContributions NONE =
            new AccessoryContributions(Map.of(), Map.of());

    public AccessoryContributions {
        Map<AccessoryStat, Map<String, Double>> copy = new EnumMap<>(AccessoryStat.class);
        byStat.forEach((stat, sources) -> copy.put(stat, Map.copyOf(sources)));
        byStat = Collections.unmodifiableMap(copy);
        classGrants = Map.copyOf(classGrants);
        behaviours = List.copyOf(behaviours);
        enchantBehaviours = Map.copyOf(enchantBehaviours);
        enchantedSlots = List.copyOf(enchantedSlots);
    }

    /** G1: the level an accessory-behaviour enchant is active at on a contributing slot, or 0 when none is. */
    public int enchantBehaviourLevel(io.github.butterflysmp.rpg.core.enchant.EnchantEffect effect) {
        return enchantBehaviours.getOrDefault(effect, 0);
    }

    /** The source key for one accessory slot. */
    public static String sourceKey(int slot) {
        return SOURCE_PREFIX + AccessorySlots.requireSlot(slot);
    }

    /**
     * What the four slots contribute for a player whose profile class is {@code profileClass}.
     *
     * <p>{@code slots} has one entry per slot index; a {@code null} entry is an empty slot, or one
     * whose stored item could not be read -- either way it contributes nothing.
     *
     * <p>A slot contributes only when (1) its accessory is of the slot's kind -- a class item that
     * somehow sits in a universal slot is not honoured -- and (2) for a class accessory, the profile's
     * class is the accessory's class, EXACTLY ({@link AccessorySlots#contributes}, ruling A1).
     * {@link AccessoryStat#CLASS_DAMAGE} becomes a {@link ClassGrant}, not a flat modifier, so that
     * {@code ClassDamageModifiers.matching} can still gate it on the held weapon (ruling Q3).
     */
    public static AccessoryContributions of(List<AccessoryDefinition> slots, String profileClass) {
        return of(slots, profileClass, java.util.Collections.nCopies(AccessorySlots.COUNT, Map.of()));
    }

    /**
     * {@link #of(List, String)} with each slot's GUARANTEED ENCHANT value beside it (the seat's E5, 2026-11-30):
     * {@code enchantStats.get(slot)} is what that slot's enchant grants, per stat, already computed by the one function
     * armor's Mana Bank uses ({@code WearerStatEnchants} in paper, which holds the curve). It contributes under the slot's
     * own source key, by the SAME gate as a modifier: the item is of the slot's kind and, for a class item, the class
     * matches. An enchantable accessory declares no modifiers (E1), so the key carries one source only.
     *
     * <p>Two copies of one universal worn in two slots (PLAN-accessories Q2): two keys, so EACH contributes.
     */
    public static AccessoryContributions of(List<AccessoryDefinition> slots, String profileClass,
                                            List<Map<AccessoryStat, Double>> enchantStats) {
        return of(slots, profileClass, enchantStats, java.util.Collections.nCopies(AccessorySlots.COUNT, Map.of()));
    }

    /**
     * The four-argument form (G1): {@code enchantBehaviours.get(slot)} is each accessory-behaviour enchant ACTIVE on that
     * slot's item and its level ({@code Accessories.wornEnchants}); a slot that contributes adds it, at the max of every
     * such slot, by the SAME gate as a modifier.
     */
    public static AccessoryContributions of(List<AccessoryDefinition> slots, String profileClass,
                                            List<Map<AccessoryStat, Double>> enchantStats,
                                            List<Map<io.github.butterflysmp.rpg.core.enchant.EnchantEffect, Integer>> enchantBehaviours) {
        return of(slots, profileClass, enchantStats, enchantBehaviours,
                java.util.Collections.nCopies(AccessorySlots.COUNT, Map.of()));
    }

    /**
     * The five-argument form (T2, 2026-12-01): {@code enchantIds.get(slot)} is that slot's active accessory-behaviour
     * enchants by ID, with their levels on that item, in column order ({@code Accessories.WornEnchants.behaviourIds}); a
     * contributing slot with any becomes one {@link EnchantedSlot}, by the SAME gate as a modifier.
     */
    public static AccessoryContributions of(List<AccessoryDefinition> slots, String profileClass,
                                            List<Map<AccessoryStat, Double>> enchantStats,
                                            List<Map<io.github.butterflysmp.rpg.core.enchant.EnchantEffect, Integer>> enchantBehaviours,
                                            List<Map<String, Integer>> enchantIds) {
        if (enchantIds.size() != AccessorySlots.COUNT) {
            throw new IllegalArgumentException("expected " + AccessorySlots.COUNT + " enchant id entries, got "
                    + enchantIds.size());
        }
        List<EnchantedSlot> slotsWithBehaviours = new java.util.ArrayList<>();
        if (enchantBehaviours.size() != AccessorySlots.COUNT) {
            throw new IllegalArgumentException("expected " + AccessorySlots.COUNT
                    + " enchant behaviour entries, got " + enchantBehaviours.size());
        }
        Map<io.github.butterflysmp.rpg.core.enchant.EnchantEffect, Integer> levels =
                new EnumMap<>(io.github.butterflysmp.rpg.core.enchant.EnchantEffect.class);
        if (enchantStats.size() != AccessorySlots.COUNT) {
            throw new IllegalArgumentException("expected " + AccessorySlots.COUNT
                    + " enchant entries, got " + enchantStats.size());
        }
        if (slots.size() != AccessorySlots.COUNT) {
            throw new IllegalArgumentException("expected " + AccessorySlots.COUNT
                    + " accessory slots, got " + slots.size());
        }
        Map<AccessoryStat, Map<String, Double>> byStat = new EnumMap<>(AccessoryStat.class);
        Map<String, ClassGrant> grants = new HashMap<>();
        List<ActiveBehaviour> behaviours = new java.util.ArrayList<>();
        for (int slot = 0; slot < AccessorySlots.COUNT; slot++) {
            AccessoryDefinition accessory = slots.get(slot);
            if (accessory == null) continue;
            if (accessory.slot() != AccessorySlots.kindOf(slot)) continue;
            if (!AccessorySlots.contributes(accessory, profileClass)) continue;
            if (accessory.behaviour() != null) {
                behaviours.add(new ActiveBehaviour(slot, accessory.id(), accessory.behaviour()));
            }
            String key = sourceKey(slot);
            for (Map.Entry<AccessoryStat, Double> modifier : accessory.modifiers().entrySet()) {
                if (modifier.getKey() == AccessoryStat.CLASS_DAMAGE) {
                    grants.put(key, new ClassGrant(accessory.accessoryClass(), modifier.getValue()));
                } else {
                    byStat.computeIfAbsent(modifier.getKey(), s -> new HashMap<>())
                            .put(key, sourceValue(modifier.getKey(), modifier.getValue()));
                }
            }
            Map<io.github.butterflysmp.rpg.core.enchant.EnchantEffect, Integer> slotBehaviours = enchantBehaviours.get(slot);
            if (slotBehaviours != null) slotBehaviours.forEach((e, l) -> { if (l != null && l >= 1) levels.merge(e, l, Math::max); });
            Map<String, Integer> ids = enchantIds.get(slot);
            if (ids != null && !ids.isEmpty()) slotsWithBehaviours.add(new EnchantedSlot(slot, accessory.id(), ids));
            Map<AccessoryStat, Double> enchanted = enchantStats.get(slot);
            if (enchanted != null) {
                for (Map.Entry<AccessoryStat, Double> e : enchanted.entrySet()) {
                    if (e.getValue() == null || e.getValue() == 0.0) continue;
                    // The value is ALREADY the stat modifier (WearerStatEnchants applied the effect's seam); not re-seamed.
                    byStat.computeIfAbsent(e.getKey(), s -> new HashMap<>()).put(key, e.getValue());
                }
            }
        }
        return new AccessoryContributions(byStat, grants, behaviours, levels, slotsWithBehaviours);
    }

    /**
     * The modifier an authored amount becomes, per stat.
     *
     * <p><b>Mana regen goes through {@link ManaRegen#contribution}</b>, the seam
     * {@code ManaRegenModifierItems} already uses: its javadoc names it THE one place a mana-regen
     * bonus becomes a stat modifier, so a future cap or curve lands there and reaches every source.
     * It is the identity today, so nothing an accessory contributes changes -- the point is that the
     * seam covers this source too, rather than being a rule every source but one obeys.
     *
     * <p><b>Health regen goes through {@link HealthRegen#contribution} for the identical reason</b> --
     * its javadoc makes the same "the ONE place" claim, for {@code HealthRegenModifierItems}.
     *
     * <p><b>Max mana deliberately does NOT go through {@code ManaBank.contribution}</b>: that seam's
     * claim is about a MANA BANK bonus -- an enchant -- and an accessory's max mana is not one. Max
     * health likewise has no stat-level seam ({@code Growth.contribution} is the Growth enchant's).
     */
    public static double sourceValue(AccessoryStat stat, double amount) {
        return switch (stat) {
            case MANA_REGEN -> ManaRegen.contribution(amount);
            case HEALTH_REGEN -> HealthRegen.contribution(amount);
            case MAX_HEALTH, MAX_MANA, CRIT_CHANCE, CRIT_DAMAGE, DEFENSE, CLASS_DAMAGE, MAX_SOULS, SOUL_HARVESTING -> amount;
        };
    }

    /** The desired sources for one stat. Never null; empty when nothing contributes. */
    public Map<String, Double> sources(AccessoryStat stat) {
        return byStat.getOrDefault(stat, Map.of());
    }

    /**
     * An existing scanner's desired map merged with every other source for the same stat -- the
     * accessories' map and the fragments' (the build system's slice 4) -- ready for the ONE reconcile call that
     * stat gets. N-way, because a second reconcile call for one stat wipes the first. See the class note.
     */
    @SafeVarargs
    public static Map<String, Double> merged(Map<String, Double> gear, Map<String, Double>... others) {
        Map<String, Double> merged = new HashMap<>(gear);
        for (Map<String, Double> other : others) merged.putAll(other);
        return merged;
    }

    /** {@link #merged}'s twin for class-damage grants, merged BEFORE {@code matching} runs. */
    public static Map<String, ClassGrant> mergedGrants(Map<String, ClassGrant> gear,
                                                       Map<String, ClassGrant> accessories) {
        Map<String, ClassGrant> merged = new HashMap<>(gear);
        merged.putAll(accessories);
        return merged;
    }
}
