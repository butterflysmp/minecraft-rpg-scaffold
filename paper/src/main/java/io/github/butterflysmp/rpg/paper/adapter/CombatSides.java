package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.mob.MobHostility;
import org.bukkit.Bukkit;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * THE ONE CLASSIFIER (the seat's H1 and H6, 2026-11-24; 2b): which {@link MobHostility.Side} a server entity is on. Every
 * paper site that needs a side asks HERE: the snapshot's builder ({@code BukkitCombatant}), the mob capabilities (the
 * seven {@code instanceof Player} copies this replaced), the damage guard and the vanilla listeners.
 *
 * <p>A player is PLAYER. An entity carrying the summon tag ({@link Keys#summonOwner}) is SUMMON. Anything else is MOB.
 * <b>Nothing sets the tag on a live entity before PR 3</b>, and then only after the summon store owns the body (D7).
 */
public final class CombatSides {

    private CombatSides() {}

    /** The pure decision, so a test can drive it without a server. A player is never a summon, whatever it carries. */
    static MobHostility.Side classify(boolean isPlayer, boolean summonTagged) {
        if (isPlayer) return MobHostility.Side.PLAYER;
        return summonTagged ? MobHostility.Side.SUMMON : MobHostility.Side.MOB;
    }

    /** This entity's side. Read on the entity's own thread (its data container), as every caller already does. */
    public static MobHostility.Side of(Entity entity, Keys keys) {
        return of(entity, keys.summonOwner);
    }

    /** The same, given the tag's key itself (a test has no plugin to build {@link Keys} from). */
    static MobHostility.Side of(Entity entity, org.bukkit.NamespacedKey summonOwner) {
        return classify(entity instanceof Player, entity.getPersistentDataContainer().has(summonOwner));
    }

    /**
     * The side of a damage's SOURCE, named only by id ({@code applyNow}'s {@code sourceId}). An online player is PLAYER;
     * an entity found by id is classified; an id that resolves to nothing is MOB (no source we can see, which the guard
     * never refuses). FOLIA DEBT: {@code Bukkit.getEntity} reads another entity off its region; correct on Paper today.
     */
    /**
     * PASSIVE (the seat's U1, 2026-11-29, SEAT PLACEHOLDER, OPEN FOR BEN): a MOB-side body that is not a hostile kind,
     * is not one of our custom mobs, and is not targeting a player at this moment. Read on the thread that owns the body.
     * Only the sides table's area arm asks it ({@code MobHostility.harms}); an aimed hit lands on a passive body.
     *
     * <ul>
     *   <li><b>A hostile kind is {@link Enemy}</b> (READ, javap, the pinned paper-api 26.1.2.build.74: {@code Monster},
     *       {@code Slime}, {@code Ghast}, {@code Phantom}, {@code Hoglin}, {@code Shulker} and {@code EnderDragon} extend
     *       it; {@code Wolf}, {@code IronGolem}, {@code Bee}, {@code Villager} and {@code Cow} do not). The Blink Tome's
     *       landing rule reads the same marker ({@code BlinkTomes.blocksALanding}).</li>
     *   <li><b>One of ours</b> ({@code keys.mobId}) is never passive: CC'S CALL, the Blink Tome's second clause. Every
     *       shipped custom mob is on a hostile kind today, so it changes nothing shipped.</li>
     *   <li><b>Targeting a player</b> is {@code Mob.getTarget()} naming a {@link Player} (the Blink Tome reads
     *       {@code getTarget()} the same way). A wolf after a sheep is still passive.</li>
     * </ul>
     */
    public static boolean passive(Entity entity, Keys keys) {
        if (of(entity, keys) != MobHostility.Side.MOB) return false;
        return passive(entity instanceof Enemy, entity.getPersistentDataContainer().has(keys.mobId),
                entity instanceof Mob m && m.getTarget() instanceof Player);
    }

    /**
     * IMMOVABLE (amendment 1 to the seat's brief R1, 2026-12-18; SEAT PLACEHOLDER, OPEN FOR BEN: "a player's pull does not
     * move a boss"): the body's MOB FILE says {@code immovable: true}, stamped on it at its spawn
     * ({@code MobSpawner.stampCustom}, {@code Keys.mobImmovable}). THE ONE READER: an ability's pull and drag ask it
     * ({@code BukkitCombatant}'s snapshot, {@code PaperCombatWorld.startDrag}), and so should any other push of a player's.
     * False for a body no mob file made: a vanilla-spawned Ender Dragon carries no stamp, so it is NOT immovable.
     */
    public static boolean immovable(Entity entity, Keys keys) {
        return entity.getPersistentDataContainer().has(keys.mobImmovable);
    }

    /** The rule, on its three facts, so it unit-tests without a server. */
    static boolean passive(boolean hostileKind, boolean oneOfOurs, boolean targetingAPlayer) {
        return !hostileKind && !oneOfOurs && !targetingAPlayer;
    }

    public static MobHostility.Side ofSource(UUID sourceId, Keys keys) {
        if (sourceId == null) return MobHostility.Side.MOB;
        if (Bukkit.getPlayer(sourceId) != null) return MobHostility.Side.PLAYER;
        Entity e = Bukkit.getEntity(sourceId);
        return e == null ? MobHostility.Side.MOB : of(e, keys);
    }

    /**
     * Q1 (the seat, 2026-11-24): the ATTACKER's side for the guard. An explicit side, when the hit gave one (a summon's
     * hit: SUMMON), is read FIRST; only when none was given is the side classified from the source id, which for a
     * summon's hit is its owner's, a player's, and would let a summon hit a player through.
     */
    static MobHostility.Side attackerOf(MobHostility.Side explicit, java.util.function.Supplier<MobHostility.Side> byId) {
        return explicit != null ? explicit : byId.get();
    }

    /** The guard's question, read off the one table: is this one of the three summon cells that is a "no"? */
    public static boolean refused(MobHostility.Side attacker, MobHostility.Side victim) {
        return MobHostility.refusedSummonCell(attacker, victim);
    }
}
