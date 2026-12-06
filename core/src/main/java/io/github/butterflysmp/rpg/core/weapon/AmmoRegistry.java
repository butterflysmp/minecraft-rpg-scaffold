package io.github.butterflysmp.rpg.core.weapon;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * EVERY SLINGSHOT AMMUNITION, BY THE VANILLA ITEM IT IS (S2, 2026-12-06). One material belongs to ONE entry: two
 * entries claiming it would make the pick's answer depend on load order, so the second is refused naming both (the
 * loader skips that file by name, as every loader here skips a bad file).
 */
public final class AmmoRegistry {

    private final Map<String, AmmoDefinition> byMaterial;
    private final List<AmmoDefinition> all;

    private AmmoRegistry(Map<String, AmmoDefinition> byMaterial, List<AmmoDefinition> all) {
        this.byMaterial = byMaterial;
        this.all = all;
    }

    /** The registry of {@code entries}, or a refusal naming the first material two of them claim. */
    public static AmmoRegistry of(Collection<AmmoDefinition> entries) {
        Map<String, AmmoDefinition> byMaterial = new LinkedHashMap<>();
        for (AmmoDefinition a : entries) {
            for (String m : a.materials()) {
                AmmoDefinition before = byMaterial.putIfAbsent(m, a);
                if (before != null) {
                    throw new IllegalArgumentException("ammo material '" + m + "' is claimed by both '" + before.id()
                            + "' and '" + a.id() + "'");
                }
            }
        }
        return new AmmoRegistry(Map.copyOf(byMaterial), List.copyOf(entries));
    }

    /** The empty registry: no ammunition at all, so every slingshot release finds none. */
    public static AmmoRegistry empty() {
        return new AmmoRegistry(Map.of(), List.of());
    }

    /** The entry covering this material, however it is spelled ({@link CraftResultToken#token}). */
    public Optional<AmmoDefinition> forMaterial(String material) {
        String token = CraftResultToken.token(material);
        return token == null ? Optional.empty() : Optional.ofNullable(byMaterial.get(token));
    }

    /** How many ENTRIES (files), not materials: the dyes' sixteen are one. */
    public int size() {
        return all.size();
    }

    public List<AmmoDefinition> all() {
        return all;
    }
}
