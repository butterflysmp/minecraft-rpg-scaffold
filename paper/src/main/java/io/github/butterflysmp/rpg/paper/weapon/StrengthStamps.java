package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.weapon.MeleeStrength;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * STRENGTH ON THE SERVER (the seat's ST1 and ST3, 2026-12-08): his attack stamp, and his arrival at full.
 *
 * <h2>THE SWING'S ONE SEAM: {@code WeaponLeftClickListener.onSwing} (the ultimate's bursts are the other stamp site, {@link #onUltimate})</h2>
 * A click is one {@code PlayerArmSwingEvent(HAND)} on 26.3, hit or miss (READ, that listener's javadoc:
 * {@code ServerGamePacketListenerImpl.handlePunch} raises it once per punch, and the client sends one punch per press).
 * The attack itself arrives separately, as the damage event, for a click that hit. So stamping on the swing and never
 * on the damage event is what makes one click stamp once. The selftest's {@code swing} verb raises the same event, so a
 * driven swing stamps as a real one does. A driven {@code attack} ({@code Player#attack}) raises no swing and does NOT
 * stamp: a cast it lands still restarts the wait, because the spend writes the pool at that tick.
 *
 * <p><b>A SWING AT A BLOCK STAMPS (CC'S CALL, 2026-12-08).</b> The same event carries it, and a held button keeps
 * raising it each tick while it mines. The alternative, to stamp only a swing at air or at an entity, would need the
 * swing's target re-derived here; it is reported, not built.
 *
 * <h2>ARRIVAL: FULL AT JOIN AND AT RESPAWN (ST1)</h2>
 * Mirrors {@code ManaArrival} in its CAUSES (join, respawn) and its RESPAWN TARGET (full), and in nothing else: Strength
 * is never saved (the seat's assumption, OPEN FOR BEN: "he starts full at login, and it is not saved"), so it has no
 * saved target, no window and no net. Dropping his Strength entry IS full: the pool reads an absent Strength as its max.
 * At a join the quit already dropped it ({@code ResourcePool.clear(owner)}); the drop here says so rather than relying
 * on it.
 */
public final class StrengthStamps {

    private final ResourcePool pool;
    private final AdapterContext adapters;
    private final LongSupplier tick;

    public StrengthStamps(ResourcePool pool, AdapterContext adapters, LongSupplier tick) {
        this.pool = pool;
        this.adapters = adapters;
        this.tick = tick;
    }

    /** ST3: a main-hand swing. Stamps only while he holds a {@code class: melee} weapon; anything else is untouched. */
    public void onSwing(Player player) {
        Optional<WeaponDefinition> held = heldWeapon(player);
        if (!MeleeStrength.isMelee(held)) return;
        double value = pool.restamp(player.getUniqueId(), MeleeStrength.RESOURCE);
        if (adapters.mobTrace().getAsBoolean()) {
            adapters.log().info(MeleeStrength.stampLine(player.getName(), held.get().id(), value, tick.getAsLong()));
        }
    }

    /**
     * R12 (the seat's build brief, Solar Divergence part 3, 2026-12-15): THE SECOND STAMP SITE. His Strength is restamped
     * at each of the window attack's bursts, the fireball's ({@code why} "burst") and the crash's blast ("blast"), whatever
     * he holds: the attack is the ultimate's, fired from the stone. Its trace line is the swing's, its weapon field the
     * ultimate's id and the reason ({@code solar_divergence:burst}).
     */
    public void onUltimate(UUID id, String name, String abilityId, String why) {
        double value = pool.restamp(id, MeleeStrength.RESOURCE);
        if (adapters.mobTrace().getAsBoolean()) {
            adapters.log().info(MeleeStrength.stampLine(name, abilityId + ":" + why, value, tick.getAsLong()));
        }
    }

    /** ST1: he arrives (a join or a respawn) at full Strength. */
    public void onArrival(UUID id) {
        pool.clear(id, MeleeStrength.RESOURCE);
    }

    /**
     * JA3: his Strength as the jump attack reads and spends it. The spend is the pool's one atomic
     * {@code tryConsume}, which also writes the tick, so a cast restarts the idle wait as a stamp does.
     */
    public io.github.butterflysmp.rpg.core.weapon.JumpAttack.Purse purse(UUID id) {
        return new io.github.butterflysmp.rpg.core.weapon.JumpAttack.Purse() {
            @Override public double current() {
                return pool.current(id, MeleeStrength.RESOURCE);
            }

            @Override public boolean trySpend(double amount) {
                return pool.tryConsume(id, MeleeStrength.RESOURCE, amount);
            }
        };
    }

    /** The held weapon's definition, if his main hand is one. */
    public Optional<WeaponDefinition> heldWeapon(Player player) {
        return WeaponItems.heldWeaponId(player, adapters.keys()).flatMap(adapters.weapons()::find);
    }
}
