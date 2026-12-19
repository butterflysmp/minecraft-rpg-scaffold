package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import java.util.List;

/**
 * One ability, fully described. Constructed from YAML by the content loader
 * in the paper module -- core never reads files.
 *
 * <p>{@code onCast} is what fires the MOMENT the cast is committed, at the aim's origin, as
 * against {@code onHit} which fires where the cast RESOLVES. For a self, melee or dash cast the
 * two are near enough the same instant that the repo has always faked a cast visual by putting an
 * untargeted one in {@code onHit} -- {@code recall.yml} does,
 * and it works because a Dash's untargeted effects fire once at the origin whether or not it
 * catches anyone. A PROJECTILE is where that idiom breaks: its {@code onHit} fires at the impact
 * point, after flight, so there was nowhere to hang "you hear the staff fire". This is that place.
 *
 * <p>{@code wears} (Ben, 2026-12-19: "Yes, the Breacher should wear one a shot") is a weapon trigger's authored
 * {@code wears: true}: this cast costs its weapon one use of durability as a basic attack does, though its damage is a
 * literal. Read only by {@code CastExecutor.charges}. False for every ability that does not author it.
 */
public record AbilityDefinition(
        String id,
        String displayName,
        String element,
        int cooldownTicks,
        ResourceCost cost,
        CastSpec cast,
        List<EffectSpec> onHit,
        List<String> description,
        List<EffectSpec.Visual> onCast,
        boolean wears
) {
    public AbilityDefinition {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("ability id required");
        onHit = List.copyOf(onHit);
        // Optional authored prose for the tooltip (weapon triggers carry it; standalone abilities
        // leave it empty). Absent -> empty, never null.
        description = description == null ? List.of() : List.copyOf(description);
        onCast = onCast == null ? List.of() : List.copyOf(onCast);
        FusedPayload.check(id, cast, onHit);
        // U3 (the seat, 2026-11-29): a burst priced by what its cost consumed needs a cost of ALL, or it would read N = 0;
        // and a cost of ALL is refused on any other cast, which has nothing that reads N (CC'S CALL: strict both ways).
        boolean all = cost != null && cost.all();
        if (cast instanceof CastSpec.ConsumedBurst && !all) {
            throw new IllegalArgumentException("ability " + id + ": a consumed_burst needs a cost of 'amount: all'");
        }
        if (all && !(cast instanceof CastSpec.ConsumedBurst)) {
            throw new IllegalArgumentException("ability " + id + ": a cost of 'all' is read only by a consumed_burst cast");
        }
    }

    /** An ability that does not author {@code wears} -- every call site that predates the key (2026-12-19). */
    public AbilityDefinition(String id, String displayName, String element,
                             int cooldownTicks, ResourceCost cost, CastSpec cast,
                             List<EffectSpec> onHit, List<String> description, List<EffectSpec.Visual> onCast) {
        this(id, displayName, element, cooldownTicks, cost, cast, onHit, description, onCast, false);
    }

    /**
     * An ability with nothing on cast -- every call site that predates the hook.
     *
     * <p>{@code onCast} is the tail of the ladder {@code description} started: each convenience
     * constructor drops the LAST field, so a reader counting arguments never has to work out which
     * middle one was omitted. That is the whole reason the component is appended rather than
     * placed beside {@code onHit}, where it belongs by meaning.
     */
    public AbilityDefinition(String id, String displayName, String element,
                             int cooldownTicks, ResourceCost cost, CastSpec cast,
                             List<EffectSpec> onHit, List<String> description) {
        this(id, displayName, element, cooldownTicks, cost, cast, onHit, description,
                List.of());
    }

    /** An ability with no authored description: standalone abilities and the older test/call sites. */
    public AbilityDefinition(String id, String displayName, String element,
                             int cooldownTicks, ResourceCost cost, CastSpec cast, List<EffectSpec> onHit) {
        this(id, displayName, element, cooldownTicks, cost, cast, onHit, List.of());
    }

    /** This ability with another cast, every other field kept (the bow engine's force-scaled launch, T4, 2026-12-05). */
    public AbilityDefinition withCast(CastSpec newCast) {
        return new AbilityDefinition(id, displayName, element, cooldownTicks, cost, newCast, onHit, description, onCast,
                wears);
    }

    /** This ability with another on-hit payload, every other field kept (one slingshot shot's, S6, 2026-12-06). */
    public AbilityDefinition withOnHit(List<EffectSpec> newOnHit) {
        return new AbilityDefinition(id, displayName, element, cooldownTicks, cost, cast, newOnHit, description, onCast,
                wears);
    }
}
