package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.combat.CritState;
import io.github.butterflysmp.rpg.core.combat.DefenseRule;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.Punch;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;
import java.util.UUID;

/**
 * THE PUNCH's two Bukkit-side halves (Ben, 2026-12-12: "Yes punching should do 5"; the seat's P1 to P6). Core's
 * {@link Punch} decides; this reads the hand into core's terms and lands the result.
 *
 * <p>Called from {@code RpgListeners.onPlayerMeleeAttack} on the attacker's own thread (the damage event's), past every
 * guard that handler has and past the claim of his window on this victim: so one punch per (attacker, victim) window,
 * and a player victim or a summon never reaches here.
 */
public final class PunchHits {

    private PunchHits() {}

    /**
     * What the main hand holds, in core's terms. An item with a weapon id is a {@link Punch.Held.Weapon} whatever else it
     * carries; its melee trigger is the same {@code vanillaMeleeTrigger} {@code WeaponFire.landVanillaMelee} selects by.
     * Read by {@code PunchWiringSignatureTest}: no paper test can build an {@code ItemStack} without a server, so this
     * method is UNREAD until a boot.
     */
    public static Punch.Held held(ItemStack item, Keys keys, WeaponRegistry weapons) {
        if (item == null || item.getType().isAir()) return new Punch.Held.Nothing();
        Optional<String> weaponId = WeaponItems.weaponId(item, keys);
        if (weaponId.isPresent()) {
            boolean melee = weapons.find(weaponId.get()).flatMap(WeaponDefinition::vanillaMeleeTrigger).isPresent();
            return new Punch.Held.Weapon(weaponId.get(), WeaponDurability.isBroken(item), melee);
        }
        Optional<String> toolId = ToolItems.toolId(item, keys);
        if (toolId.isPresent()) return new Punch.Held.Tool(toolId.get());
        return new Punch.Held.Untagged();
    }

    /**
     * Land {@code amount} on the victim through the same port a basic melee hit ends in ({@code EffectApplier}'s
     * {@code WeaponDamage} arm calls this six-argument {@code applyDamage}, on the victim's HANDLE, the one point {@code DragonBlinkWiringTest} requires): so the damage number shows, the store's
     * death chain credits {@code attacker}, and whatever follows a kill follows.
     *
     * <p>The amount passes UNTOUCHED (P3). {@link CritState#NORMAL}: no crit. {@link DefenseRule#APPLIES}: the rule every
     * melee hit takes (no shipped mob carries Defense, 2026-12-12, so 5 lands as 5). Element {@code null} and
     * {@link HitAccrual#inert()}: no element and no status (P2).
     */
    public static void land(Combatant victim, UUID attacker, double amount) {
        victim.handle().applyDamage(amount, attacker, CritState.NORMAL, DefenseRule.APPLIES, null, HitAccrual.inert());
    }
}
