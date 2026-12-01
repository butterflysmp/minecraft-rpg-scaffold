package io.github.butterflysmp.rpg.paper.accessory;

import io.github.butterflysmp.rpg.core.accessory.AccessoryContributions;
import io.github.butterflysmp.rpg.core.accessory.OneOfUs;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.paper.adapter.TargetGuard;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Piglin;
import org.bukkit.entity.PiglinBrute;
import org.bukkit.entity.Player;
import org.bukkit.entity.memory.MemoryKey;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.logging.Logger;

/**
 * ONE OF US, the mechanism (the seat's G2 as amended, G2a to G2f). The rules are core {@link OneOfUs}.
 *
 * <h2>The START refusal (G2a): a named rule of the one {@link TargetGuard}</h2>
 *
 * READ (javap, 26.1.2 build 74): a piglin or brute STARTS a target in {@code StartAttacking}, which raises a cancellable
 * {@code EntityTargetLivingEntityEvent} (reason CLOSEST_PLAYER) before it writes {@code ATTACK_TARGET}; a cancel returns
 * before the write and the brain tries again next tick. That event reaches us at {@code RpgListeners.onHiddenTarget}, the
 * one listener, which asks the one guard ({@code AdapterContext.targetGuard}, bound to {@code TargetGuard.all(blink, this)}).
 * {@link #refuses} refuses only a piglin (level >= I) or a brute (level >= III) taking a player who wears an active One of Us
 * at that level and is NOT provoked: the mob's {@code ANGRY_AT} is not him and it has no {@code UNIVERSAL_ANGER}
 * (G2b, the server's own state, read at that moment). It does not hide him ({@link #hides} is false): our own mob
 * abilities still choose him as a victim, and nothing touches damage.
 *
 * <p>NOT done, by ruling: a mob ALREADY attacking him when he puts the Clump on keeps attacking (G2c: READ, no API seam ends
 * a brain mob's fight); a refused piglin targets nobody where vanilla would fall through to a farther player without gold
 * (G2e). Both OPEN FOR BEN.
 *
 * <h2>Fire Resistance (level >= II)</h2>
 *
 * {@link #reconcileFire} runs on each reconcile pass (every 5 ticks, on his thread): while a living piglin or brute is within
 * {@link OneOfUs#NEAR_RADIUS} of him, the VANILLA effect, ambient, no particles, refreshed to {@link OneOfUs#FIRE_EFFECT_TICKS}
 * whenever it falls below {@link OneOfUs#FIRE_REFRESH_BELOW_TICKS}; with none near, OUR effect is removed. Only an effect we
 * put on is ever touched: a potion's Fire Resistance (not ambient) is left alone, and while one is active ours is not added.
 * Nothing else is built (no immunity of ours): what vanilla's effect covers is vanilla's (OPEN FOR BEN).
 *
 * <h2>Trace (G2f), under /rpg mobtrace</h2>
 * {@code ONEOFUS refuse} once per mob per change of verdict; {@code ONEOFUS allow} when a start is allowed because he is
 * provoked, naming the state; {@code ONEOFUS fire ... on|off} on each change.
 */
public final class OneOfUsGuard implements TargetGuard {

    private final Function<UUID, AccessoryContributions> contributions;
    private final Logger log;
    private final BooleanSupplier trace;
    private final IntSupplier tick;

    /** Per mob, the last verdict traced (true = refused), so a line is written once per change. */
    private final Map<UUID, Boolean> verdicts = new ConcurrentHashMap<>();
    /** The players we put Fire Resistance on, so only ours is ever removed. */
    private final Set<UUID> firedUp = ConcurrentHashMap.newKeySet();

    public OneOfUsGuard(Function<UUID, AccessoryContributions> contributions, Logger log, BooleanSupplier trace,
                        IntSupplier tick) {
        this.contributions = contributions;
        this.log = log;
        this.trace = trace;
        this.tick = tick;
    }

    /** The kind One of Us reads: piglins and piglin brutes, however spawned; everything else (zombified, hoglin) OTHER. */
    public static OneOfUs.Kind kindOf(Entity e) {
        if (e instanceof PiglinBrute) return OneOfUs.Kind.PIGLIN_BRUTE;
        if (e instanceof Piglin) return OneOfUs.Kind.PIGLIN;
        return OneOfUs.Kind.OTHER;
    }

    @Override
    public boolean hides(Entity entity) {
        return false;
    }

    @Override
    public boolean refuses(Entity mob, LivingEntity target) {
        if (!(target instanceof Player player) || !(mob instanceof Mob m)) return false;
        OneOfUs.Kind kind = kindOf(mob);
        if (kind == OneOfUs.Kind.OTHER) return false;
        int level = level(player.getUniqueId());
        if (!OneOfUs.neutral(kind, level)) return false;
        OneOfUs.Provoked provoked = OneOfUs.provoked(m.getMemory(MemoryKey.ANGRY_AT), player.getUniqueId(),
                Boolean.TRUE.equals(m.getMemory(MemoryKey.UNIVERSAL_ANGER)));
        boolean refused = OneOfUs.refusesStart(kind, level, provoked);
        Boolean before = verdicts.put(mob.getUniqueId(), refused);
        if (trace.getAsBoolean() && (before == null || before != refused)) {
            String common = " mob=" + mob.getUniqueId() + " kind=" + mob.getType().getKey().getKey() + " player="
                    + player.getName() + " level=" + level;
            if (refused) {
                log.info("ONEOFUS refuse" + common + " provoked=false tick=" + tick.getAsInt());
            } else {
                log.info("ONEOFUS allow" + common + " provoked=true by=" + provoked.name().toLowerCase(java.util.Locale.ROOT)
                        + " tick=" + tick.getAsInt());
            }
        }
        return refused;
    }

    /** A mob gone: its traced verdict is dropped. */
    public void forget(UUID mob) {
        verdicts.remove(mob);
    }

    /** Fire Resistance, one reconcile pass, on his thread. {@code level} is his One of Us level this pass. */
    public void reconcileFire(Player player, int level) {
        boolean wanted = OneOfUs.fireResistance(level) && nearCount(player) > 0;
        PotionEffect current = player.getPotionEffect(PotionEffectType.FIRE_RESISTANCE);
        boolean ours = firedUp.contains(player.getUniqueId());
        OneOfUs.FireAction action = OneOfUs.fireAction(wanted, current != null, current != null && current.isAmbient(),
                current == null ? 0 : current.getDuration(), ours);
        switch (action) {
            case ADD -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, OneOfUs.FIRE_EFFECT_TICKS, 0,
                        true, false, true));
                if (firedUp.add(player.getUniqueId())) fireLine(player, "on");
            }
            case REMOVE -> player.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
            case NONE -> { }
        }
        // Ours ends when it is no longer wanted: removed above, or already gone (milk, death) or overtaken by a potion.
        if (!wanted && ours) {
            firedUp.remove(player.getUniqueId());
            fireLine(player, "off");
        }
    }

    /** He left: forget that the effect is ours (it lapses on its own, at most {@link OneOfUs#FIRE_EFFECT_TICKS}). */
    public void forgetPlayer(UUID player) {
        firedUp.remove(player);
    }

    private int nearCount(Player player) {
        double r = OneOfUs.NEAR_RADIUS;
        int n = 0;
        for (Entity e : player.getNearbyEntities(r, r, r)) {
            if (!OneOfUs.countsAsNear(kindOf(e)) || !e.isValid() || e.isDead()) continue;
            if (e.getLocation().distanceSquared(player.getLocation()) <= r * r) n++;
        }
        return n;
    }

    private void fireLine(Player player, String state) {
        if (!trace.getAsBoolean()) return;
        log.info("ONEOFUS fire player=" + player.getName() + " near=" + nearCount(player) + " " + state + " tick="
                + tick.getAsInt());
    }

    private int level(UUID player) {
        AccessoryContributions c = contributions.apply(player);
        return c == null ? 0 : c.enchantBehaviourLevel(EnchantEffect.ONE_OF_US);
    }
}
