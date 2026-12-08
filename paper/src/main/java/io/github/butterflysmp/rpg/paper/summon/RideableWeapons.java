package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonRide;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * WHICH WEAPONS CAST A SUMMON THAT CAN BE RIDDEN (Soul Bond's {@code requires: ride}, the seat's S2, 2026-12-08). The roll
 * asks it, through {@code EnchantRollItems.has}, so Soul Bond rolls only where Ben's "while riding your summon" can happen.
 * Declared beside the enchant as a requirement, never as a list of weapon ids: the answer is read off the summon content.
 */
public final class RideableWeapons {

    private RideableWeapons() {}

    /** S2: core's rule ({@link SummonRide#weaponRides}) over the weapon's casts, with the summons as {@code find} gives them. */
    public static boolean rides(WeaponDefinition weapon, Function<String, Optional<SummonDefinition>> find) {
        return SummonRide.weaponRides(weapon.triggers().stream().map(TriggerBinding::ability).map(a -> a.cast()).toList(),
                find);
    }

    /**
     * S2's answer for the roll, BOUND AT ENABLE ({@code RpgPlugin}) over the loaded weapons and summons, read at each ask,
     * so a content reload is seen. Unbound (a unit test, or before enable), no weapon rides, so Soul Bond rolls nowhere: the
     * closed failure, the one that never puts a ride enchant on a weapon that cannot be ridden.
     */
    public static final class Late {
        private volatile Predicate<String> rides = id -> false;

        public void bind(Predicate<String> weaponRides) {
            this.rides = weaponRides;
        }

        /** Does the weapon with this id cast a summon that can be ridden? */
        public boolean rides(String weaponId) {
            return rides.test(weaponId);
        }
    }
}
