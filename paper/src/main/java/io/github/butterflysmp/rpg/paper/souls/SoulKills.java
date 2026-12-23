package io.github.butterflysmp.rpg.paper.souls;

import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.souls.SoulKillRule;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.paper.health.MobDeathSystem;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * THE GAIN'S DOOR (the seat's S4, 2026-11-28): the credited-kill hook {@code MobDeathSystem} calls with its ONE killer.
 * The victim rules ({@link SoulKillRule}), then his soul harvesting READ AT THE DEATH, then {@link SoulsService#onKill}.
 *
 * <p>Runs on the MOB's thread, the victim still alive (before {@code setHealth(0)}): the summon tag is read off the
 * victim here, legally. The killer is only read (his id, his name, a stat from the store); the gain writes the pool and
 * the profile cache, neither of which is the Bukkit API, so nothing hops. The trace's tick is the death's.
 *
 * <p><b>WHAT FOLLOWS, SAID IN THE PLAN</b>: any kill the engine credits counts while the knife is in his hand (a stone
 * cast, a Scorch burn that finishes later), and a kill made with the knife that finishes after he has put it away does
 * not. The stat lags the hand by at most one reconcile pass (5 ticks).
 */
public final class SoulKills implements MobDeathSystem.CreditedKill {

    private final CombatantStats stats;
    private final SummonStore summons;
    private final NamespacedKey summonOwner;
    private final SoulsService souls;
    private final Consumer<String> log;
    private final BooleanSupplier trace;
    private final LongSupplier tick;

    public SoulKills(CombatantStats stats, SummonStore summons, NamespacedKey summonOwner, SoulsService souls,
                     Consumer<String> log, BooleanSupplier trace, LongSupplier tick) {
        this.stats = stats;
        this.summons = summons;
        this.summonOwner = summonOwner;
        this.souls = souls;
        this.log = log;
        this.trace = trace;
        this.tick = tick;
    }

    /**
     * THE ONE READ OF A COUNTED KILL'S VICTIM (moved out of {@link #onCreditedKill} unchanged, 2026-12-22, so Mana Siphon's
     * door asks the same three facts and never a second notion of "a kill that counts"): a player, a summon (its owner
     * tag), a summon's killing blow (the store's bracket). On the mob's thread, the victim still alive.
     */
    public static SoulKillRule.Verdict verdictOf(LivingEntity victim, SummonStore summons, NamespacedKey summonOwner) {
        return SoulKillRule.judge(victim instanceof Player,
                victim.getPersistentDataContainer().has(summonOwner), summons.inSummonBlow(victim.getUniqueId()));
    }

    @Override
    public void onCreditedKill(Player killer, LivingEntity victim) {
        String victimName = victim.getType().key().value();
        SoulKillRule.Verdict verdict = verdictOf(victim, summons, summonOwner);
        if (verdict != SoulKillRule.Verdict.COUNTS) {
            // CC'S CALL: a refusal BEFORE the harvesting check gets its own line, so a gate can see the summon rules act.
            if (trace.getAsBoolean()) {
                log.accept("SOULS skip player=" + killer.getName() + " victim=" + victimName
                        + " reason=" + verdict.name().toLowerCase(java.util.Locale.ROOT) + " tick=" + tick.getAsLong());
            }
            return;
        }
        souls.onKill(killer.getUniqueId(), killer.getName(), victimName,
                stats.soulHarvestingValue(killer.getUniqueId()));
    }
}
