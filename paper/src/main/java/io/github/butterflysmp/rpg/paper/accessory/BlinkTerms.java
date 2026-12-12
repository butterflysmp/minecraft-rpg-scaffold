package io.github.butterflysmp.rpg.paper.accessory;

import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantCurve;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * ONE WORN ITEM'S BLINK (the seat's B1 and B3, 2026-12-01), {@link RadiantPulseTerms}' twin: from that item's active enchant
 * levels by id, its Blink definition (the block: radii, range, invisibility, recharge, the look) and the blink's terms
 * through the one core function ({@link Blinks#terms}). Read by the blink's check ({@code BlinkTomes}), the tooltip, the
 * sheet, the table's cells and the loader's top-level check. A modifier is known by its EFFECT
 * ({@code EnchantEffect.modifies() == BLINK}), never by its id.
 */
public final class BlinkTerms {

    private BlinkTerms() {}

    /** The item's Blink: which enchant it is, its block, and the terms its levels give. */
    public record Resolved(String enchantId, EnchantBehaviour.Blink spec, Blinks.Terms terms) {}

    /** Empty when no enchant on the item with effect {@code blink} is active, or its definition is not loaded. */
    public static Optional<Resolved> of(Map<String, Integer> levelsById, Function<String, Optional<EnchantDefinition>> find) {
        EnchantDefinition blink = null;
        int level = 0;
        List<Blinks.Modifier> modifiers = new ArrayList<>();
        for (Map.Entry<String, Integer> e : levelsById.entrySet()) {
            EnchantDefinition def = find.apply(e.getKey()).orElse(null);
            int l = e.getValue() == null ? 0 : e.getValue();
            if (def == null || l < 1) continue;
            if (def.effect() == EnchantEffect.BLINK && blink == null) {
                blink = def;
                level = l;
            } else if (def.effect().modifies() == EnchantEffect.BLINK) {
                modifiers.add(new Blinks.Modifier((Blinks.Term) def.effect().modifierTerm(), def.valueByLevel(), l));
            }
        }
        if (blink == null || !(blink.behaviour() instanceof EnchantBehaviour.Blink spec)) return Optional.empty();
        String id = blink.id();
        return Blinks.terms(spec.triggerRadius(), spec.range(), spec.clearRadius(), spec.invisibilityTicks(),
                spec.rechargeTicks(), blink.valueByLevel(), level, modifiers).map(t -> new Resolved(id, spec, t));
    }

    /**
     * THE LINES an active enchant of the Blink family shows on the item and the sheet (B8, SEAT PLACEHOLDER 2026-12-01, OPEN
     * FOR BEN): Blink's with the numbers ALL the item's current levels give; a modifier's at its own level. Empty for any
     * other effect.
     */
    public static List<String> itemLines(EnchantDefinition def, int level, Map<String, Integer> itemLevels,
                                         Function<String, Optional<EnchantDefinition>> find) {
        if (def.effect() == EnchantEffect.BLINK) {
            return of(itemLevels, find).map(r -> Blinks.lines(r.terms())).orElse(List.of());
        }
        if (def.effect().modifies() == EnchantEffect.BLINK) return List.of(modifierLine(def, level));
        return List.of();
    }

    /**
     * Blink's ABILITY BLOCK on the item (T3, 2026-12-12), with the numbers ALL the item's current levels give: empty for any
     * other effect, a modifier included.
     */
    public static Optional<AccessoryEnchantLines.AbilityBlock> abilityBlock(EnchantDefinition def, Map<String, Integer> itemLevels,
                                                                        Function<String, Optional<EnchantDefinition>> find) {
        if (def.effect() != EnchantEffect.BLINK) return Optional.empty();
        return of(itemLevels, find).map(r -> new AccessoryEnchantLines.AbilityBlock(def.displayName(),
                Blinks.description(r.terms()), Blinks.cadence(r.terms())));
    }

    /** A modifier's own line at {@code level}, alone (the table's cell, and the item's line). */
    public static String modifierLine(EnchantDefinition def, int level) {
        return Blinks.modifierLine((Blinks.Term) def.effect().modifierTerm(), (int) EnchantCurve.valueAt(def.valueByLevel(), level));
    }

    /** The table's cell for Blink at {@code level} ALONE: the line its level moves, the charges (the unknown-enchant words without a block). */
    public static String aloneLine(EnchantDefinition def, int level) {
        if (!(def.behaviour() instanceof EnchantBehaviour.Blink spec)) return "unknown enchant -- grants nothing";
        return Blinks.terms(spec.triggerRadius(), spec.range(), spec.clearRadius(), spec.invisibilityTicks(),
                        spec.rechargeTicks(), def.valueByLevel(), Math.max(1, level), List.of())
                .map(t -> Blinks.lines(t).getLast()).orElse("");
    }
}
