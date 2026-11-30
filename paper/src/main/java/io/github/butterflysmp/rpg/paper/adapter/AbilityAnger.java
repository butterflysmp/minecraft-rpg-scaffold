package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.AngerLedger;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.PiglinAbstract;
import org.bukkit.entity.Player;
import org.bukkit.entity.memory.MemoryKey;
import org.bukkit.persistence.PersistentDataType;

import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.logging.Logger;

/**
 * THE PROVOCATION AN ABILITY HIT OWES (the seat's P1 to P3 and P6, 2026-11-30). Our damage path removed vanilla's: an
 * ability hit never reaches vanilla {@code hurt} (it goes through our health store), and the engine's one targeting seam,
 * {@link MobTargets#set}, calls {@code Mob.setTarget}, which writes a field a piglin's brain never reads (READ, javap
 * 26.1.2 build 74: {@code AbstractPiglin.getTarget} reads the brain's {@code ATTACK_TARGET}; {@code Mob.setTarget} writes
 * the {@code target} field; no piglin class overrides it). So until this, a player the piglins are neutral to (gold armor)
 * could kill them with abilities and never be fought. This pays it back, whether or not he wears the Clump. Melee is
 * untouched (vanilla's {@code wasHurtBy} already writes it).
 *
 * <h2>Which kinds (P1): {@link #recordsAnger}, {@code instanceof PiglinAbstract}, and no wider</h2>
 *
 * READ: the piglin and the piglin brute (both {@code AbstractPiglin}) choose a target from {@code ANGRY_AT} first
 * ({@code PiglinAi} and {@code PiglinBruteAi.findNearestValidAttackTarget}) and their brain ignores {@code setTarget}. The
 * other brain mobs ({@code BlinkTomes}' list: axolotl, frog, zoglin, breeze, creaking, hoglin, warden) were NOT read for
 * this and are not touched.
 *
 * <h2>The length is vanilla's (P2)</h2>
 *
 * The API writes the memory with NO expiry (READ: {@code CraftLivingEntity.setMemory} calls {@code Brain.setMemory(type,
 * value)}), so a clear is scheduled {@link AngerLedger#VANILLA_ANGER_DURATION_TICKS} after the LAST such hit, each hit
 * replacing the last ({@link AngerLedger}: one pending clear per mob; the scheduler has no cancel, so a replaced task finds
 * its generation stale). At the end {@code ANGRY_AT} is cleared only if it still names that player.
 *
 * <h2>No anger left behind (P3)</h2>
 *
 * READ: {@code ANGRY_AT} is registered WITH a codec ({@code MemoryModuleType.register("angry_at", UUIDUtil.CODEC)}), so it
 * is saved with the mob. So every pending clear is applied at once on unload ({@code EntityRemoveEvent} cause UNLOAD), on a
 * world's unload and on the plugin's disable, and dropped when the mob dies or is otherwise removed. Because an autosave
 * can write a mob angry with a clear pending that a crash then loses, the mob also carries {@code Keys.angerMark} in
 * its PDC (saved with it): a mob loaded with that marker and no pending clear is cleared on load ({@link #onLoaded}).
 */
public final class AbilityAnger {

    private final Scheduler scheduler;
    private final Keys keys;
    private final Logger log;
    private final BooleanSupplier trace;
    private final IntSupplier tick;
    private final AngerLedger ledger = new AngerLedger();

    public AbilityAnger(Scheduler scheduler, Keys keys, Logger log, BooleanSupplier trace, IntSupplier tick) {
        this.scheduler = scheduler;
        this.keys = keys;
        this.log = log;
        this.trace = trace;
        this.tick = tick;
    }

    /** P1's test, named: a piglin or a piglin brute (Bukkit's {@code PiglinAbstract}). Nothing else is read. */
    public static boolean recordsAnger(Entity mob) {
        return mob instanceof PiglinAbstract;
    }

    /** The ledger, for a unit row. */
    public AngerLedger ledger() {
        return ledger;
    }

    /** P1: an ability hit on {@code mob} credited to {@code attacker}. On the mob's own thread (the caller's). */
    public void record(Mob mob, Player attacker) {
        if (!recordsAnger(mob) || !mob.isValid()) return;
        UUID player = attacker.getUniqueId();
        mob.setMemory(MemoryKey.ANGRY_AT, player);
        mob.getPersistentDataContainer().set(keys.angerMark, PersistentDataType.STRING, player.toString());
        AngerLedger.Pending p = ledger.record(mob.getUniqueId(), player, tick.getAsInt());
        if (trace.getAsBoolean()) {
            log.info("ANGER set mob=" + mob.getUniqueId() + " kind=" + mob.getType().getKey().getKey()
                    + " player=" + attacker.getName() + " until=" + p.untilTick());
        }
        long generation = p.generation();
        scheduler.onEntityLater(mob, () -> expire(mob, generation), AngerLedger.VANILLA_ANGER_DURATION_TICKS);
    }

    private void expire(Mob mob, long generation) {
        ledger.expire(mob.getUniqueId(), generation).ifPresent(p -> clear(mob, p.player(), "expired"));
    }

    /** P3: the mob is leaving the world. An UNLOAD applies the clear at once; a death or any other removal drops it. */
    public void onRemoved(Entity entity, boolean unloading, boolean died) {
        ledger.drop(entity.getUniqueId()).ifPresent(p -> {
            if (unloading && entity instanceof Mob mob) clear(mob, p.player(), "unload");
            else line(entity.getUniqueId(), p.player(), died ? "died" : "removed");
        });
    }

    /** P3: a world unloading: every pending clear on a mob in it, applied now. */
    public void onWorldUnload(Iterable<? extends Entity> entities) {
        for (Entity e : entities) onRemoved(e, true, false);
    }

    /** P3: the plugin's disable: every pending clear applied now. {@code find} resolves a mob by its UUID. */
    public void onDisable(java.util.function.Function<UUID, Entity> find) {
        for (Map.Entry<UUID, AngerLedger.Pending> e : ledger.drainAll()) {
            Entity entity = find.apply(e.getKey());
            if (entity instanceof Mob mob) clear(mob, e.getValue().player(), "disable");
            else line(e.getKey(), e.getValue().player(), "disable");
        }
    }

    /** P3, the crash path: a mob loaded carrying our marker and no pending clear is cleared now. */
    public void onLoaded(Entity entity) {
        if (!(entity instanceof Mob mob)) return;
        String marked = mob.getPersistentDataContainer().get(keys.angerMark, PersistentDataType.STRING);
        if (marked == null || ledger.peek(mob.getUniqueId()).isPresent()) return;
        UUID player;
        try {
            player = UUID.fromString(marked);
        } catch (IllegalArgumentException ex) {
            mob.getPersistentDataContainer().remove(keys.angerMark);
            return;
        }
        clear(mob, player, "load");
    }

    /** Clear ANGRY_AT only if it still names {@code player} (P2); the marker goes either way. */
    private void clear(Mob mob, UUID player, String reason) {
        UUID current = mob.getMemory(MemoryKey.ANGRY_AT);
        boolean ours = AngerLedger.shouldClear(current, player);
        if (ours) mob.setMemory(MemoryKey.ANGRY_AT, null);
        mob.getPersistentDataContainer().remove(keys.angerMark);
        line(mob.getUniqueId(), player, ours ? reason : "replaced-by-other");
    }

    private void line(UUID mob, UUID player, String reason) {
        if (!trace.getAsBoolean()) return;
        log.info("ANGER clear mob=" + mob + " player=" + player + " reason=" + reason + " tick=" + tick.getAsInt());
    }
}
