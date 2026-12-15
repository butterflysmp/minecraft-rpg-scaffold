package io.github.butterflysmp.rpg.core.loot;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/**
 * ONE WORLD DROP RULE (the seat's loot brief, W1 and W2, 2026-12-15): at a source of {@code kind} named by one of
 * {@code on}, the item {@code item} lands with probability {@code chance}, rolled on its own.
 *
 * <p>(A {@code record} is a final class whose fields are the parameters listed in its header; the block below, with no
 * parameter list, is its constructor's check.)
 *
 * @param kind   the kind of source
 * @param on     what it applies to: one vanilla mob type for a death (more are allowed), one or more chest table keys
 *               for a chest (the part after {@code minecraft:chests/}), and NONE for a barter, which has no key
 * @param item   the item id to mint
 * @param chance in (0, 1]: not above 0, or above 1, is refused
 */
public record WorldDropRule(WorldDropKind kind, List<String> on, String item, double chance) {

    public WorldDropRule {
        Objects.requireNonNull(kind, "kind");
        on = List.copyOf(on);
        if (item == null || item.isBlank()) throw new IllegalArgumentException("a rule needs an item");
        // !(x > 0) is true for NaN as well as for 0 and below.
        if (!(chance > 0.0) || chance > 1.0) {
            throw new IllegalArgumentException("rule for '" + item + "': chance " + chance
                    + " is not above 0 and at most 1");
        }
        if (kind == WorldDropKind.BARTER && !on.isEmpty()) {
            throw new IllegalArgumentException("rule for '" + item + "': a barter names no key, got " + on);
        }
        if (kind != WorldDropKind.BARTER && on.isEmpty()) {
            throw new IllegalArgumentException("rule for '" + item + "': a " + kind.key() + " rule names what it applies"
                    + " to in 'applies_to:'");
        }
        if (new HashSet<>(on).size() != on.size()) {
            throw new IllegalArgumentException("rule for '" + item + "': 'applies_to:' names a key twice: " + on);
        }
    }

    /** Whether this rule is rolled at an event of this kind and key. A barter rule is rolled at every barter. */
    public boolean appliesTo(WorldDropKind eventKind, String key) {
        return kind == eventKind && (kind == WorldDropKind.BARTER || on.contains(key));
    }
}
