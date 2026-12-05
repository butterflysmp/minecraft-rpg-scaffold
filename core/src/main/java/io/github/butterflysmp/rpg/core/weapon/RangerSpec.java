package io.github.butterflysmp.rpg.core.weapon;

import java.util.Optional;

/**
 * A RANGER WEAPON'S TYPE, ITS DECLARED EXCEPTION IF IT HAS ONE, AND A BOW'S DRAW (the Ranger rework, step 2, T1 and T4).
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
 *
 * @param drawTicks THE BOW ENGINE'S N (T4, 2026-12-05): the ticks to full force, authored {@code draw_ticks}. 0 is
 *                  absent, and only a bow may author one
 * @param chargeFan the Dragon's Plume's 1/3/5 arrows past full draw, authored {@code charge_fan: true}. The engine lets
 *                  any bow author it; only the Plume does (the seat's F5)
 */
public record RangerSpec(RangerType type, Optional<RangerException> exception, int drawTicks, boolean chargeFan) {
    public RangerSpec {
        if (type == null) throw new IllegalArgumentException("a ranger spec needs a type (bow or crossbow)");
        exception = exception == null ? Optional.empty() : exception;
        if (drawTicks < 0) throw new IllegalArgumentException("draw_ticks must be > 0 when declared, got: " + drawTicks);
        if (drawTicks > 0 && type != RangerType.BOW) {
            throw new IllegalArgumentException("draw_ticks is a bow's; a " + type.name().toLowerCase(java.util.Locale.ROOT)
                    + " has no draw");
        }
        if (chargeFan && drawTicks == 0) {
            throw new IllegalArgumentException("charge_fan counts from a full draw, so it needs draw_ticks");
        }
    }

    /** A type with no exception and no draw. */
    public static RangerSpec of(RangerType type) {
        return new RangerSpec(type, Optional.empty(), 0, false);
    }

    /** A type with a declared exception. */
    public static RangerSpec of(RangerType type, RangerException exception) {
        return new RangerSpec(type, Optional.of(exception), 0, false);
    }

    /** A bow with its draw. */
    public static RangerSpec bow(int drawTicks, boolean chargeFan) {
        return new RangerSpec(RangerType.BOW, Optional.empty(), drawTicks, chargeFan);
    }

    /** Does this spec declare {@code exception}? */
    public boolean declares(RangerException exception) {
        return this.exception.filter(exception::equals).isPresent();
    }
}
