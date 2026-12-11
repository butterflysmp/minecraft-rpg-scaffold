package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;

import java.util.Locale;
import java.util.Optional;

/**
 * STRENGTH'S RULES ABOUT THE HELD WEAPON (the seat's ST3 and ST4, 2026-12-08), pure, so the suite holds them.
 *
 * <p>BEN, 2026-12-08: <i>"This bar is Melee exclusive."</i> The seat's reading, told to Ben and not objected to (OPEN
 * FOR BEN): <b>"attacking" is any swing of a melee weapon, hit or miss</b>, and <b>the bar shows only while he holds a
 * melee weapon</b>. Both questions are the same question about his main hand, so they share one predicate,
 * {@link #isMelee}: a swing stamps when it is true, and the field is drawn when it is true. No other weapon and no empty
 * hand does either.
 *
 * <p>The pool owns the arithmetic ({@code ResourcePool.valueAt}); this class owns only who it applies to and what the
 * lines say.
 */
public final class MeleeStrength {

    private MeleeStrength() {}

    /** The resource, under the name every caller reads. */
    public static final String RESOURCE = ResourceCost.STRENGTH;

    /** Is the main hand a {@code class: melee} weapon? Empty (no weapon, or an item no weapon file names) is not. */
    public static boolean isMelee(Optional<WeaponDefinition> held) {
        return held.isPresent() && held.get().weaponClass() == WeaponClass.MELEE;
    }

    /**
     * The stamp's trace line (ST3, JA6: under his trace switch only):
     * {@code STRENGTH stamp player=<name> weapon=<id> value=<v> tick=<t>}. {@code value} is his Strength at the stamp,
     * unchanged by it.
     */
    public static String stampLine(String player, String weapon, double value, long tick) {
        return "STRENGTH stamp player=" + player + " weapon=" + weapon + " value=" + fmt(value) + " tick=" + tick;
    }

    /** Three decimals, Locale.ROOT, as every trace line in this project prints a double. */
    public static String fmt(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }
}
