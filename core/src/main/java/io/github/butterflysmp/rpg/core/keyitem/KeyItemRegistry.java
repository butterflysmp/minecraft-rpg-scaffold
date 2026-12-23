package io.github.butterflysmp.rpg.core.keyitem;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The loaded key items, by id, in load order. Immutable: a reload builds a new one. Refuses two of one id. */
public final class KeyItemRegistry {

    private final Map<String, KeyItemDefinition> byId;

    private KeyItemRegistry(Map<String, KeyItemDefinition> byId) {
        this.byId = byId;
    }

    public static KeyItemRegistry empty() {
        return new KeyItemRegistry(Map.of());
    }

    public static KeyItemRegistry of(List<KeyItemDefinition> items) {
        Map<String, KeyItemDefinition> m = new LinkedHashMap<>();
        for (KeyItemDefinition k : items) {
            if (m.putIfAbsent(k.id(), k) != null) throw new IllegalArgumentException("two key items named '" + k.id() + "'");
        }
        return new KeyItemRegistry(java.util.Collections.unmodifiableMap(m));
    }

    public Optional<KeyItemDefinition> find(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public List<KeyItemDefinition> all() {
        return List.copyOf(byId.values());
    }

    public int size() {
        return byId.size();
    }
}
