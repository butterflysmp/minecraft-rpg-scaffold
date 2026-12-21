package io.github.butterflysmp.rpg.paper.content;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Immutable-after-load lookup for every status the server knows about. */
public final class StatusRegistry {
    private final Map<String, StatusDefinition> byId = new LinkedHashMap<>();

    public void register(StatusDefinition def) {
        if (byId.putIfAbsent(def.id(), def) != null) {
            throw new IllegalStateException("Duplicate status id: " + def.id());
        }
    }

    public Optional<StatusDefinition> find(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public Collection<StatusDefinition> all() {
        return Collections.unmodifiableCollection(byId.values());
    }

    public int size() { return byId.size(); }

    /**
     * IGNITE'S RULES (the seat's R11, 2026-12-20): the {@code ignite:} section of the loaded scorch status, read at each
     * death so a blast never reads a static. The first {@code kind: scorch} status by id; {@code Ignite.Rules.DEFAULTS}
     * when none loaded (a unit test, or a data folder without scorch.yml, where nothing can scorch anyway).
     */
    public io.github.butterflysmp.rpg.core.combat.Ignite.Rules igniteRules() {
        return byId.values().stream()
                .filter(d -> d instanceof StatusDefinition.Scorch)
                .map(d -> (StatusDefinition.Scorch) d)
                .sorted(java.util.Comparator.comparing(StatusDefinition.Scorch::id))
                .map(StatusDefinition.Scorch::ignite)
                .findFirst()
                .orElse(io.github.butterflysmp.rpg.core.combat.Ignite.Rules.DEFAULTS);
    }
}
