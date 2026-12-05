package io.github.butterflysmp.rpg.core.weapon;

import java.util.Optional;

/**
 * A RANGER WEAPON'S TYPE, AND ITS DECLARED EXCEPTION IF IT HAS ONE (the Ranger rework, step 2, T1).
 *
 * <p>One component on {@link WeaponDefinition} rather than one per key, so a weapon that is not a Ranger weapon carries
 * a single empty value and every convenience constructor written before the rework passes {@code Optional.empty()}.
 * (A {@code record} is a class whose fields are fixed at construction and whose accessors are generated:
 * {@code spec.type()} reads the field.)
 *
 * <p><b>Where a missing type is refused:</b> in {@code WeaponLoader}, for content. A Ranger weapon built in Java with no
 * spec is not refused by the record, because test fixtures build Ranger-class weapons of every shape through the
 * convenience constructors. The SHAPES each type forbids are refused by {@link WeaponDefinition} whenever a spec is
 * present, so a hand-built weapon that declares a type is held to it.
 */
public record RangerSpec(RangerType type, Optional<RangerException> exception) {
    public RangerSpec {
        if (type == null) throw new IllegalArgumentException("a ranger spec needs a type (bow or crossbow)");
        exception = exception == null ? Optional.empty() : exception;
    }

    /** A type with no exception: every Ranger weapon but the Revenant Repeater and the Breacher. */
    public static RangerSpec of(RangerType type) {
        return new RangerSpec(type, Optional.empty());
    }

    /** A type with a declared exception. */
    public static RangerSpec of(RangerType type, RangerException exception) {
        return new RangerSpec(type, Optional.of(exception));
    }

    /** Does this spec declare {@code exception}? */
    public boolean declares(RangerException exception) {
        return this.exception.filter(exception::equals).isPresent();
    }
}
