package io.github.butterflysmp.rpg.paper.mana;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.ManaSiphon;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.souls.SoulKillRule;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.health.MobDeathSystem;
import io.github.butterflysmp.rpg.paper.souls.SoulKills;
import io.github.butterflysmp.rpg.paper.weapon.WeaponDurability;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * MANA SIPHON'S DOOR (the seat's brief of 2026-12-22, M2 and M3): the second credited-kill hook {@code MobDeathSystem}
 * calls (through {@code health/CreditedKills}, after the souls'), with its ONE killer.
 *
 * <ol>
 *   <li>The victim rules: {@link SoulKills#verdictOf}, the souls' own read (not a player, not a summon, not a summon's
 *       killing blow). Any other verdict returns at once: no draw, no line.</li>
 *   <li>The killer's MAIN HAND, read AT THE KILL ({@link #mainHand}): a minted weapon, not broken, its active Mana Siphon.
 *       So a kill by a lingering burn counts while he holds the weapon, and one after he has switched away does not
 *       (SEAT PLACEHOLDER 2026-12-22, OPEN FOR BEN). Soul Siphon reads the same hand off the reconcile pass, up to 5
 *       ticks old; this reads it at the death itself, with no kept state to clear on respawn or quit.</li>
 *   <li>{@link ManaSiphon#onKill}: one draw; below the chance, his mana through the pool's one gain, capped at his max.
 *       His bar reads the pool, so it shows the change on its next refresh as for any other change.</li>
 *   <li>One {@code MANA siphon} line per PAID roll, always (not behind the trace switch: at most one in five kills of a
 *       holder). A roll that fails says nothing.</li>
 * </ol>
 *
 * <p>THREADING. Called on the MOB's thread, the victim still alive (before its death). The pool is thread-safe (one
 * atomic compute). FOLIA SITE (as {@code MobDeathSystem}'s Looting read): the killer's main hand is read from the mob's
 * thread. On Paper both are the main thread; on Folia a killer in another region would be read from a thread that does
 * not own him.
 */
public final class ManaKills implements MobDeathSystem.CreditedKill {

    private final SummonStore summons;
    private final NamespacedKey summonOwner;
    private final Function<Player, ManaSiphon.Held> hand;
    private final ResourcePool pool;
    private final DoubleSupplier draw;
    private final Consumer<String> log;
    private final LongSupplier tick;

    /**
     * @param hand what the killer's hand carries at the kill ({@link #mainHand} in production; a test hands in its own)
     * @param draw the one draw a counted kill, in [0, 1) ({@code ThreadLocalRandom} in production)
     */
    public ManaKills(SummonStore summons, NamespacedKey summonOwner, Function<Player, ManaSiphon.Held> hand,
                     ResourcePool pool, DoubleSupplier draw, Consumer<String> log, LongSupplier tick) {
        this.summons = summons;
        this.summonOwner = summonOwner;
        this.hand = hand;
        this.pool = pool;
        this.draw = draw;
        this.log = log;
        this.tick = tick;
    }

    /**
     * THE PRODUCTION HAND READ: the killer's MAIN HAND, under Soul Siphon's two conditions (a minted weapon, not broken).
     * The registries are asked at each kill, so a content reload is seen.
     */
    public static Function<Player, ManaSiphon.Held> mainHand(Keys keys, Supplier<WeaponRegistry> weapons,
                                                            Supplier<EnchantRegistry> enchants) {
        return killer -> {
            ItemStack item = killer.getInventory().getItemInMainHand();
            boolean isWeapon = WeaponItems.weaponId(item, keys).flatMap(weapons.get()::find).isPresent();
            return ManaSiphonItems.held(item, isWeapon, WeaponDurability.isBroken(item), keys, enchants.get());
        };
    }

    @Override
    public void onCreditedKill(Player killer, LivingEntity victim) {
        SoulKillRule.Verdict verdict = SoulKills.verdictOf(victim, summons, summonOwner);
        if (verdict != SoulKillRule.Verdict.COUNTS) return;
        ManaSiphon.Held held = hand.apply(killer);
        ManaSiphon.onKill(verdict, held, draw, pool, killer.getUniqueId()).ifPresent(paid -> log.accept(ManaSiphon.line(
                killer.getName(), victim.getType().key().value(), paid,
                pool.max(killer.getUniqueId(), ResourceCost.DEFAULT_RESOURCE), tick.getAsLong())));
    }
}
