package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.enchant.EnchantState;

/**
 * One GUARANTEED enchant an accessory declares in its own file (the seat's E1, 2026-11-30; Ben: "each accessory has only
 * guaranteed enchants. The Mana Necklace has Mana Bank to start"):
 *
 * <pre>
 * enchants:
 *   - id: mana_bank
 *     starts_at: 1
 * </pre>
 *
 * <p>The ACCESSORY owns the list; the enchant's file is not edited to name accessories. The two facts this record can
 * check without the enchant registry are checked here: a non-blank id and a start level inside the model's range. That the
 * id names a LOADED enchant, that {@code starts_at} is at most THAT enchant's {@code max_level}, and that its effect may sit
 * on an accessory at all (E2) are the loader's, because only the loader holds the registry.
 *
 * <p><b>{@code starts_at: 0} means LOCKED</b> (the seat's M2, 2026-11-30; Ben: "only the first column enchant starts"): the
 * enchant is its column's one candidate, not active, level 0, until it is unlocked at the table. WHICH entries may start at
 * 0 is {@code AccessoryDefinition}'s rule (entry 1 starts, every later one is locked); this record only bounds the value.
 *
 * <p>A record: an immutable value whose fields, equals and hashCode come free.
 */
public record AccessoryEnchant(String enchantId, int startsAt) {

    public AccessoryEnchant {
        if (enchantId == null || enchantId.isBlank()) {
            throw new IllegalArgumentException("an accessory enchant needs an id");
        }
        if (startsAt < 0 || startsAt > EnchantState.MAX_LEVEL) {
            throw new IllegalArgumentException("enchant '" + enchantId + "' has starts_at " + startsAt
                    + "; it must be 0 (locked) .. " + EnchantState.MAX_LEVEL + " (Ben: \"It comes with Mana Bank 1\")");
        }
    }
}
