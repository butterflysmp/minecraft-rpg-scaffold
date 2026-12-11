package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.summon.SummonBite;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.weapon.QuiverSweep;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * THE BITE'S CLOCK, DRAWN AS VANILLA'S HOTBAR COOLDOWN SWEEP ON THE WEAPON (the seat's fix-round brief, S1 to S3,
 * 2026-12-08; Ben: "for the attack speed, can we add something similar to the Ender pearl cooldown?", and "no don't
 * change the attack speed"). The sweep is a DISPLAY of the body's ONE bite clock ({@code SummonStore.biteRemaining});
 * nothing here decides whether a bite may land, and nothing is saved (S5).
 *
 * <p><b>ITS OWN GROUP (S2), by {@link QuiverSweep}'s method:</b> a {@code use_cooldown} component naming
 * {@link Keys#summonBiteGroup}, with the component's own cooldown at zero ticks. A cooldown on an item that declares no
 * group falls back to its item id, so without it a sweep on the whistle would sweep every bone, the Bone Club's included
 * ({@code QuiverSweep} carries the bytecode). Stamped at mint for a weapon whose summon bites ({@link Late}), and healed
 * on the held item at the bite for one minted earlier ({@link #heal}).
 *
 * <p><b>NEVER SET ONCE AND TRUSTED (S3, QuiverSweep's rule):</b> it is re-derived from the bite clock at the bite, at the
 * mount, and when he switches to the weapon while riding ({@code SummonRides.sweep}); cleared at every dismount.
 *
 * <p><b>IT CANNOT BLOCK "CALL THE WOLF" (S4, READ on 26.3, the reads account's J1):</b> the Bukkit interact event is
 * raised before vanilla's cooldown check, and our cast path reads no item cooldown.
 */
public final class BiteSweep {

    private BiteSweep() {}

    /**
     * S2: does this weapon's summon bite? Core's rule ({@link SummonBite#weaponBites}) over the weapon's casts, with the
     * summons as {@code find} gives them.
     */
    public static boolean bites(WeaponDefinition weapon, Function<String, Optional<SummonDefinition>> find) {
        return SummonBite.weaponBites(weapon.triggers().stream().map(TriggerBinding::ability)
                .map(a -> a.cast()).toList(), find);
    }

    /** S2: declare the weapon's bite group on {@code meta}. Call inside the mint's {@code editMeta}. */
    public static void ensureGroup(ItemMeta meta, String weaponId, Keys keys) {
        QuiverSweep.ensureGroup(meta, keys.summonBiteGroup(weaponId));
    }

    /**
     * S2, SELF-HEALING: a weapon minted before its group existed is given it on {@code held}, once; an item that already
     * declares it is not rewritten. Returns whether it stamped.
     */
    public static boolean heal(ItemStack held, String weaponId, Keys keys) {
        if (held == null || held.isEmpty() || !held.hasItemMeta()) return false;
        if (QuiverSweep.declares(held.getItemMeta(), keys.summonBiteGroup(weaponId))) return false;
        held.editMeta(meta -> ensureGroup(meta, weaponId, keys));
        return true;
    }

    /** S1, S3: the sweep for {@code ticks} on the weapon's group. At or below zero it clears. */
    public static void show(Player player, String weaponId, Keys keys, long ticks) {
        QuiverSweep.show(player, keys.summonBiteGroup(weaponId), ticks);
    }

    /** S3: the sweep off. */
    public static void clear(Player player, String weaponId, Keys keys) {
        show(player, weaponId, keys, 0L);
    }

    /**
     * S2's answer for the mint, BOUND AT ENABLE ({@code RpgPlugin}) over the loaded weapons and summons, read at each ask,
     * so a content reload is seen. Unbound (a unit test, or before enable), no weapon bites.
     */
    public static final class Late {
        private volatile Predicate<String> bites = id -> false;

        public void bind(Predicate<String> weaponBites) {
            this.bites = weaponBites;
        }

        /** Does the weapon with this id summon something that bites? */
        public boolean bites(String weaponId) {
            return bites.test(weaponId);
        }
    }
}
