package io.github.butterflysmp.rpg.paper.accessory;

import io.github.butterflysmp.rpg.core.accessory.RadiantPulse;
import io.github.butterflysmp.rpg.core.enchant.ActiveEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * ONE WORN ITEM'S RADIANT PULSE (the seat's T2 and T3, 2026-12-01): from that item's active enchant levels by id, its
 * Radiant Pulse definition (the radius, the interval, the look) and the pulse's terms through the one core function
 * ({@link RadiantPulse#terms}). Every reader asks this: the pulse at the moment it fires ({@code TomePulses}), the tooltip
 * ({@code AccessoryLore}), the stats sheet ({@code Accessories.wornEnchants}) and the loader's top-level check.
 *
 * <p>A modifier is recognised by its EFFECT ({@code EnchantEffect.modifies() == RADIANT_PULSE}) and its term by
 * {@code modifierTerm()}, never by its id.
 */
public final class RadiantPulseTerms {

    private RadiantPulseTerms() {}

    /** The item's Radiant Pulse: which enchant it is, its block, and the terms its levels give. */
    public record Resolved(String enchantId, EnchantBehaviour.RadiantPulse spec, RadiantPulse.Terms terms) {}

    /**
     * Empty when no enchant on the item with effect {@code radiant_pulse} is active (level 1 or more), or its definition is
     * not loaded. An id with no definition adds nothing (the fail-soft {@code EnchantValues} keeps).
     *
     * @throws IllegalArgumentException from {@link RadiantPulse#terms} when the interval would fall below 1 tick
     */
    public static Optional<Resolved> of(Map<String, Integer> levelsById, Function<String, Optional<EnchantDefinition>> find) {
        EnchantDefinition pulse = null;
        int level = 0;
        List<RadiantPulse.Modifier> modifiers = new ArrayList<>();
        for (Map.Entry<String, Integer> e : levelsById.entrySet()) {
            EnchantDefinition def = find.apply(e.getKey()).orElse(null);
            int l = e.getValue() == null ? 0 : e.getValue();
            if (def == null || l < 1) continue;
            if (def.effect() == EnchantEffect.RADIANT_PULSE && pulse == null) {
                pulse = def;
                level = l;
            } else if (def.effect().modifies() == EnchantEffect.RADIANT_PULSE) {
                modifiers.add(new RadiantPulse.Modifier((RadiantPulse.Term) def.effect().modifierTerm(), def.valueByLevel(), l));
            }
        }
        if (pulse == null || !(pulse.behaviour() instanceof EnchantBehaviour.RadiantPulse spec)) return Optional.empty();
        String id = pulse.id();
        return RadiantPulse.terms(spec.intervalTicks(), pulse.valueByLevel(), level, modifiers)
                .map(t -> new Resolved(id, spec, t));
    }

    /**
     * THE LINES an active enchant of the pulse family shows on the item and the sheet (T8, SEAT PLACEHOLDER 2026-12-01, OPEN
     * FOR BEN): Radiant Pulse's with the numbers ALL the item's current levels give (and his own heal when Refund raises it),
     * a modifier's at its own level. Empty for any other effect.
     */
    public static List<String> itemLines(EnchantDefinition def, int level, Map<String, Integer> itemLevels,
                                         Function<String, Optional<EnchantDefinition>> find) {
        if (def.effect() == EnchantEffect.RADIANT_PULSE) {
            Optional<Resolved> r = of(itemLevels, find);
            if (r.isEmpty()) return List.of();
            List<String> lines = new ArrayList<>();
            lines.add(RadiantPulse.pulseLine(r.get().spec().radius(), r.get().terms()));
            RadiantPulse.selfLine(r.get().terms()).ifPresent(lines::add);
            return List.copyOf(lines);
        }
        if (def.effect().modifies() == EnchantEffect.RADIANT_PULSE) return List.of(modifierLine(def, level));
        return List.of();
    }

    /**
     * Radiant Pulse's ABILITY BLOCK on the item (T2, 2026-12-12), with the numbers ALL the item's current levels give: empty
     * for any other effect, a modifier included.
     */
    public static Optional<AccessoryEnchantLines.AbilityBlock> abilityBlock(EnchantDefinition def, Map<String, Integer> itemLevels,
                                                                        Function<String, Optional<EnchantDefinition>> find) {
        if (def.effect() != EnchantEffect.RADIANT_PULSE) return Optional.empty();
        return of(itemLevels, find).map(r -> new AccessoryEnchantLines.AbilityBlock(def.displayName(),
                RadiantPulse.description(r.spec().radius(), r.terms()), RadiantPulse.cadence(r.terms())));
    }

    /** A modifier's own line at {@code level}, alone (the table's cell, and the item's line). */
    public static String modifierLine(EnchantDefinition def, int level) {
        return RadiantPulse.modifierLine((RadiantPulse.Term) def.effect().modifierTerm(),
                (int) io.github.butterflysmp.rpg.core.enchant.EnchantCurve.valueAt(def.valueByLevel(), level));
    }

    /** Radiant Pulse's line at {@code level} ALONE, no modifier (the table's cell); without its block, the table's unknown-enchant words. */
    public static String aloneLine(EnchantDefinition def, int level) {
        if (!(def.behaviour() instanceof EnchantBehaviour.RadiantPulse spec)) return "unknown enchant -- grants nothing";
        int heal = (int) io.github.butterflysmp.rpg.core.enchant.EnchantCurve.valueAt(def.valueByLevel(), level);
        return RadiantPulse.pulseLine(spec.radius(), new RadiantPulse.Terms(spec.intervalTicks(), heal, heal));
    }

    /** A state's ACTIVE enchants by id, at their levels, in column order. A locked column is not listed. */
    public static Map<String, Integer> levels(EnchantState state) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (ActiveEnchant a : state.effective()) out.putIfAbsent(a.enchantId(), a.level());
        return out;
    }
}
