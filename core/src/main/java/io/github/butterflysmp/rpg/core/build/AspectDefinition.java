package io.github.butterflysmp.rpg.core.build;

import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * An aspect: it changes ONE ability, its {@code target}, by ADDING behaviour (ruling 3) and, under the
 * whitelist, by changing numbers the target already has (ruling 9). PLAN-build-system.md sections 2.4 and
 * 2.4.1. Content, from {@code content/aspects/<id>.yml}.
 *
 * <ul>
 *   <li>{@code addOnHit}: effects appended to the target's {@code on_hit} -- any effect an ability may carry;</li>
 *   <li>{@code addOnCast}: visuals appended to the target's {@code on_cast};</li>
 *   <li>{@code modify}: whitelisted number changes to the target's OWN effects ({@link AspectField}).</li>
 *   <li>{@code recast}: a follow-up ability the target's input casts shortly after it (section 7.4).</li>
 *   <li>{@code replaceCost}: the target's cost REPLACED, resource and amount (the seat's U5, 2026-11-29; Thrash:
 *       "Changes the cost to 20 souls"). Null: the target's own. Never a cost of {@code all}, and never beside a
 *       {@code cost} modify in one aspect.</li>
 *   <li>{@code addOnLand}: effects appended to the target's on_land (U5: "lands with a mini explosion dealing 200
 *       Damage", "On Top" of Sunder's own, which is unchanged). The target must be a dash.</li>
 *   <li>{@code addOnEnd}: effects that fire AT THE BODY when the target's decoy ends (update 7's Time Bomb, 2026-12-21:
 *       "When Levitate's timer runs out, your body explodes"). The target must be a decoy.</li>
 *   <li>{@code element}: the aspect's OWN element, read ONLY by the Build screen's bottom line ({@link #footerElement}),
 *       never by what the aspect does. Null when its file declares none (every aspect but Time Bomb, 2026-12-22).</li>
 * </ul>
 *
 * <p>A record: an immutable value whose fields are fixed at construction.
 */
public record AspectDefinition(String id, String displayName, List<String> description, String target,
                               List<EffectSpec> addOnHit, List<EffectSpec.Visual> addOnCast,
                               List<NumberChange> modify, Recast recast,
                               io.github.butterflysmp.rpg.core.ability.ResourceCost replaceCost,
                               List<EffectSpec> addOnLand, List<EffectSpec> addOnEnd, String element) {

    /** An aspect with no element of its own: every aspect before Time Bomb's bottom line (2026-12-22). */
    public AspectDefinition(String id, String displayName, List<String> description, String target,
                            List<EffectSpec> addOnHit, List<EffectSpec.Visual> addOnCast, List<NumberChange> modify,
                            Recast recast, io.github.butterflysmp.rpg.core.ability.ResourceCost replaceCost,
                            List<EffectSpec> addOnLand, List<EffectSpec> addOnEnd) {
        this(id, displayName, description, target, addOnHit, addOnCast, modify, recast, replaceCost, addOnLand, addOnEnd,
                null);
    }

    /**
     * THE ELEMENT THE BUILD SCREEN'S BOTTOM LINE TAKES: the aspect's OWN when its file declares one, else
     * {@code targetElement}, the element of the ability it changes (SEAT PLACEHOLDER 2026-12-22, OPEN FOR BEN; Ben, of Time
     * Bomb, 2026-12-22: "It is fire"). Null when neither is known.
     */
    public String footerElement(String targetElement) {
        return element != null ? element : targetElement;
    }

    /** An aspect with nothing at a decoy's end: every aspect before update 7's Time Bomb (2026-12-21). */
    public AspectDefinition(String id, String displayName, List<String> description, String target,
                            List<EffectSpec> addOnHit, List<EffectSpec.Visual> addOnCast, List<NumberChange> modify,
                            Recast recast, io.github.butterflysmp.rpg.core.ability.ResourceCost replaceCost,
                            List<EffectSpec> addOnLand) {
        this(id, displayName, description, target, addOnHit, addOnCast, modify, recast, replaceCost, addOnLand, List.of());
    }

    /** An aspect with no cost replacement and no on_land append: every aspect before U5. */
    public AspectDefinition(String id, String displayName, List<String> description, String target,
                            List<EffectSpec> addOnHit, List<EffectSpec.Visual> addOnCast, List<NumberChange> modify,
                            Recast recast) {
        this(id, displayName, description, target, addOnHit, addOnCast, modify, recast, null, List.of());
    }

    /**
     * RECAST (section 7.4, rulings 28-30): pressing the target's input again, from {@code fromTicks} to
     * {@code windowTicks} after casting it, casts {@code ability} instead -- once, for free, with no cooldown of
     * its own. The rule is {@link RecastRule}; the state, {@link RecastTracker}.
     */
    public record Recast(String ability, int fromTicks, int windowTicks) {
        public Recast {
            if (ability == null || ability.isBlank()) throw new IllegalArgumentException("recast needs an ability");
            if (!(0 < fromTicks && fromTicks < windowTicks)) {
                throw new IllegalArgumentException("recast needs 0 < from_ticks < window_ticks, got " + fromTicks
                        + " and " + windowTicks);
            }
        }

        /**
         * A REPEAT (Update 6, 2026-12-20; Ben, of Shatter Step: "An Aspect to recast Shatter Step within 3 seconds, free,
         * one recast"): a recast naming its OWN target casts that ability again, DERIVED as the first was (its fragments
         * and aspects apply, so the second dash hits and trails like the first), free, once. Its cooldown is Ben's: it
         * starts "after the second dash, or when the window runs out". So the first cast stamps the cooldown PLUS the
         * window ({@link #cooldownHoldTicks}), and the repeat stamps it again, from its own tick.
         *
         * <p>Every recast before it names another ability (Updraft's {@code recall_updraft}) and is not a repeat.
         */
        public boolean repeats(String targetId) {
            return ability.equals(targetId);
        }

        /** The ticks the target's own cast adds to its cooldown: the window for a repeat, else none. */
        public int cooldownHoldTicks(String targetId) {
            return repeats(targetId) ? windowTicks : 0;
        }
    }

    /** An aspect with no recast -- every aspect before section 7.4. */
    public AspectDefinition(String id, String displayName, List<String> description, String target,
                            List<EffectSpec> addOnHit, List<EffectSpec.Visual> addOnCast, List<NumberChange> modify) {
        this(id, displayName, description, target, addOnHit, addOnCast, modify, null);
    }

    public AspectDefinition {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("aspect id required");
        if (target == null || target.isBlank()) throw new IllegalArgumentException("aspect " + id + " needs a target");
        if (displayName == null || displayName.isBlank()) displayName = id;
        description = description == null ? List.of() : List.copyOf(description);
        addOnHit = addOnHit == null ? List.of() : List.copyOf(addOnHit);
        addOnCast = addOnCast == null ? List.of() : List.copyOf(addOnCast);
        modify = modify == null ? List.of() : List.copyOf(modify);
        addOnLand = addOnLand == null ? List.of() : List.copyOf(addOnLand);
        addOnEnd = addOnEnd == null ? List.of() : List.copyOf(addOnEnd);
        if (element != null && element.isBlank()) element = null;
        if (replaceCost != null && replaceCost.all()) {
            throw new IllegalArgumentException("aspect " + id + ": replace_cost cannot be 'all' (only a consumed_burst"
                    + " reads N)");
        }
        if (replaceCost != null && modify.stream().anyMatch(c -> c.field() == AspectField.COST)) {
            throw new IllegalArgumentException("aspect " + id + ": replace_cost and a cost modify in one aspect; write"
                    + " the replaced amount instead");
        }
        if (addOnHit.isEmpty() && addOnCast.isEmpty() && modify.isEmpty() && recast == null && replaceCost == null
                && addOnLand.isEmpty() && addOnEnd.isEmpty()) {
            throw new IllegalArgumentException("aspect " + id + " adds and changes nothing");
        }
        Set<AspectField> seen = new HashSet<>();
        for (NumberChange change : modify) {
            if (!seen.add(change.field())) {
                throw new IllegalArgumentException("aspect " + id + " modifies " + change.field().token()
                        + " twice; write one entry with both flat and percent");
            }
        }
    }
}
