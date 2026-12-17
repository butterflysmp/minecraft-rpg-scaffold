package io.github.butterflysmp.rpg.core.weapon;

import java.util.Locale;
import java.util.Optional;

/**
 * A RANGER WEAPON'S TYPE, ITS DECLARED EXCEPTION IF IT HAS ONE, A BOW'S DRAW AND A SLINGSHOT'S WIND-UP (the Ranger
 * rework, step 2, T1 and T4; the Slingshot's S1, 2026-12-06).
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
 * @param windTicks THE SLINGSHOT'S WIND-UP (S1, 2026-12-06): the ticks he must hold before a release fires, authored
 *                  {@code wind_ticks} (Ben's "a wind up animation that takes 0.6s": 12). Required on a slingshot, and
 *                  only a slingshot may author one. Not a force curve: below it nothing fires, at or above it the shot is
 *                  whole (the seat's F14 (a))
 * @param model     A BORROWED PACK MODEL (the seat's B3, 2026-12-12): the id of the slingshot whose
 *                  {@code rpg:slingshot/<id>} model this one wears, authored {@code model:}. Empty wears its own id's.
 *                  The Gilded Slingshot authors {@code model: slingshot} until Ben's skin. Only a slingshot may author
 *                  one: it is the only weapon whose look is built from its id ({@code SlingshotItems.modelOf}). That the
 *                  named model exists in the pack, and its frames fit this weapon's wind_ticks, is a test
 *                  ({@code SlingshotContentTest}), not a load rule: the pack is the jar's, fixed at build time.
 * @param maxDamage A SLINGSHOT'S OWN DURABILITY (the seat's W1 and W2, 2026-12-12; Ben: "slingshots having
 *                  durability"), authored {@code max_damage}: minted onto the stick as its own maximum-damage
 *                  component ({@code SlingshotItems.applyDurability}), so the stick wears, breaks and takes
 *                  Unbreaking as a Bow does while it stays a stick. 0 is absent. Only a slingshot may author one: every
 *                  other weapon's durability is its material's
 */
public record RangerSpec(RangerType type, Optional<RangerException> exception, int drawTicks, boolean chargeFan,
                         int windTicks, Optional<String> model, int maxDamage) {
    public RangerSpec {
        if (type == null) throw new IllegalArgumentException("a ranger spec needs a type (bow, crossbow or slingshot)");
        exception = exception == null ? Optional.empty() : exception;
        String name = type.name().toLowerCase(Locale.ROOT);
        model = model == null ? Optional.empty() : model;
        if (model.isPresent() && model.get().isBlank()) {
            throw new IllegalArgumentException("a blank model; leave model: out to wear the weapon's own");
        }
        if (model.isPresent() && type != RangerType.SLINGSHOT) {
            throw new IllegalArgumentException("model is a slingshot's; a " + name
                    + " wears its material's look or its own bow model");
        }
        if (maxDamage < 0) throw new IllegalArgumentException("max_damage must be > 0 when declared, got: " + maxDamage);
        if (maxDamage > 0 && type != RangerType.SLINGSHOT) {
            throw new IllegalArgumentException("max_damage is a slingshot's; a " + name
                    + "'s durability is its material's");
        }
        if (drawTicks < 0) throw new IllegalArgumentException("draw_ticks must be > 0 when declared, got: " + drawTicks);
        if (drawTicks > 0 && type != RangerType.BOW) {
            throw new IllegalArgumentException("draw_ticks is a bow's; a " + name + " has no draw");
        }
        if (chargeFan && drawTicks == 0) {
            throw new IllegalArgumentException("charge_fan counts from a full draw, so it needs draw_ticks");
        }
        if (windTicks < 0) throw new IllegalArgumentException("wind_ticks must be > 0 when declared, got: " + windTicks);
        if (windTicks > 0 && type != RangerType.SLINGSHOT) {
            throw new IllegalArgumentException("wind_ticks is a slingshot's; a " + name + " has no wind-up");
        }
        if (type == RangerType.SLINGSHOT && windTicks == 0) {
            throw new IllegalArgumentException("a slingshot needs wind_ticks: the hold below which a release fires nothing");
        }
    }

    /** The shape before a slingshot's own durability (W2, 2026-12-12): every caller written before it authors none. */
    public RangerSpec(RangerType type, Optional<RangerException> exception, int drawTicks, boolean chargeFan,
                      int windTicks, Optional<String> model) {
        this(type, exception, drawTicks, chargeFan, windTicks, model, 0);
    }

    /** The shape before a borrowed model (B3, 2026-12-12): every caller written before it wears its own id's. */
    public RangerSpec(RangerType type, Optional<RangerException> exception, int drawTicks, boolean chargeFan,
                      int windTicks) {
        this(type, exception, drawTicks, chargeFan, windTicks, Optional.empty());
    }

    /** The shape before the slingshot (no wind-up): every caller written before 2026-12-06. */
    public RangerSpec(RangerType type, Optional<RangerException> exception, int drawTicks, boolean chargeFan) {
        this(type, exception, drawTicks, chargeFan, 0);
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

    /** A slingshot with its wind-up. */
    public static RangerSpec slingshot(int windTicks) {
        return new RangerSpec(RangerType.SLINGSHOT, Optional.empty(), 0, false, windTicks);
    }

    /** Does this spec declare {@code exception}? */
    public boolean declares(RangerException exception) {
        return this.exception.filter(exception::equals).isPresent();
    }
}
