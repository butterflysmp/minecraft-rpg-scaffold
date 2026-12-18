package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.mob.MobDefinition;
import io.github.butterflysmp.rpg.core.mob.MobRegistry;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * THE ONE PATH A CUSTOM MOB IS MADE OURS (PLAN-dragon-mobs.md steps R1 and R2). {@code /rpg spawn} and the Phage's
 * split both call {@link #stampCustom} INSIDE {@code World#spawn}'s pre-spawn consumer, with {@code randomizeData}
 * false and {@code SpawnReason.CUSTOM}, so a split child gets exactly what a spawned mob gets: the {@code mob_id} tag
 * (which the creeper guard keys on), the name, the body and the stage tag (which the health seed reads).
 *
 * <p><b>Why inside the consumer, and not after {@code spawn()} returns:</b> the add event seeds the mob's health
 * register-if-absent, so anything written afterwards arrives to find it already seeded from vanilla
 * ({@code RpgCommand.spawnMob}'s javadoc).
 *
 * <p><b>THE SPAWN SEAM (F10 part 2, the seat's brief W2, 2026-12-18): {@link #spawn}.</b> {@code /rpg spawn}'s whole
 * spawning, moved here out of {@code RpgCommand.spawnFor} so the dragon fight's waves (part 3) can spawn the same mob
 * the same way at a LOCATION, with no player. It holds no state and knows no player: the refusals come back as a
 * {@link Refusal} for the caller to word ({@code RpgCommand} words them as it always did), and the chat lines are the
 * caller's.
 */
public final class MobSpawner {

    private MobSpawner() {}

    /**
     * Why {@link #spawn} refused, before anything was spawned. In {@code /rpg spawn}'s order: the first that applies.
     * An {@code enum} is a fixed set of named values.
     */
    public enum Refusal {
        /** No mob file, and no living vanilla type of that key (or the key is {@code player}). */
        UNKNOWN_MOB,
        /** A mob file whose {@code base_entity} is not a living type (the boot's ContentValidator already warned). */
        NOT_LIVING,
        /** A gear score given for a passive mob (M7: a passive mob has no score). */
        PASSIVE_GEAR_SCORE,
        /** A stage given for a mob without stages. */
        NO_STAGES,
        /** A stage outside the mob's stages. */
        NO_SUCH_STAGE,
        /** A mob whose file names a mount that is no mob file, or no mob that can carry it. */
        NO_MOUNT
    }

    /**
     * One body {@link #spawn} made.
     *
     * @param entity     the live entity
     * @param def        its mob file, or {@code null} for a bare vanilla type
     * @param type       its entity type
     * @param baseEntity the type's key as asked ({@code def.baseEntity()}, or the id itself for a vanilla type)
     * @param stage      the stage it was stamped at (1 for an unstaged mob)
     */
    public record Body(LivingEntity entity, MobDefinition def, EntityType type, String baseEntity, int stage) {
        /** Whether its mob file has stages. */
        public boolean staged() {
            return def != null && def.stages() != null;
        }
    }

    /**
     * What {@link #spawn} did. A {@code sealed} interface lists every type that may implement it, so a {@code switch} or
     * an {@code instanceof} chain over it can be checked complete.
     */
    public sealed interface Outcome permits Refused, Spawned {}

    /**
     * Nothing was spawned.
     *
     * @param why     the first refusal that applied
     * @param def     the mob file, or {@code null} when the id names none
     * @param atStage the stage asked for ({@code 1} when none was given)
     */
    public record Refused(Refusal why, MobDefinition def, int atStage) implements Outcome {}

    /**
     * The body, and its mount when its file names one (a Skreel rides its Withered Mount: both spawned, paired).
     *
     * @param body  the mob asked for
     * @param mount its mount, or empty
     */
    public record Spawned(Body body, Optional<Body> mount) implements Outcome {}

    /** {@link #spawn(Location, String, MobRegistry, Keys, Integer, Integer, Consumer, Consumer)} with no hook. */
    public static Outcome spawn(Location at, String mobId, MobRegistry mobs, Keys keys, Integer gearScore,
                                Integer stage, Consumer<? super LivingEntity> preAdd) {
        return spawn(at, mobId, mobs, keys, gearScore, stage, preAdd, body -> {});
    }

    /**
     * SPAWN A MOB AT {@code at}: a content mob by its file's id, or a vanilla one by its entity key ({@code zombie},
     * {@code enderman}), in {@code at}'s world, at {@code gearScore} when one is given and otherwise at whatever its
     * position rolls. A mob whose file names a mount is spawned riding it, and the pair is made.
     *
     * <p><b>THREAD:</b> call it on the thread that owns {@code at} (the region's, on Folia; the main thread on Paper). It
     * schedules nothing and holds nothing.
     *
     * <p><b>THE PRE-ADD ORDER, inside {@code World#spawn}'s pre-spawn consumer, BEFORE the add event:</b> the stamp
     * ({@link #stampCustom}, a content mob only), then the given gear score, then {@code preAdd}. The stored score is
     * written there and not after because the add event's seed is register-if-absent and a stored score wins: a score
     * written after the add event would arrive to find the mob already seeded and scored from its position
     * ({@code RpgCommand.spawnMob}'s javadoc). {@code preAdd} runs LAST, so whatever it adds (the selftest's tags, NoAI)
     * is on the mob before the add event and the mob is never in the world without it.
     *
     * <p>{@code randomizeData} is {@code def == null}: TRUE for a vanilla mob, which runs vanilla's own spawn setup, and
     * FALSE for a content mob, whose file is authoritative (the seat's F16c ruling, {@code RpgCommand.spawnFromCommand}'s
     * javadoc).
     *
     * @param afterBody run once the body exists and before its mount is spawned ({@code /rpg spawn} sends its
     *                  {@code Spawned} line here, so its chat order is the order it always was)
     */
    public static Outcome spawn(Location at, String mobId, MobRegistry mobs, Keys keys, Integer gearScore,
                                Integer stage, Consumer<? super LivingEntity> preAdd,
                                Consumer<? super Body> afterBody) {
        Function<String, EntityType> serverTypes =
                key -> Registry.ENTITY_TYPE.get(NamespacedKey.minecraft(key.toLowerCase(Locale.ROOT)));
        Optional<Refused> refused = refusal(mobId, mobs::find, serverTypes, gearScore, stage);
        if (refused.isPresent()) return refused.get();

        // Every lookup below already passed refusal(), in the same order, from the same sources.
        MobDefinition def = mobs.find(mobId).orElse(null);
        String baseEntity = def != null ? def.baseEntity() : mobId;
        EntityType type = serverTypes.apply(baseEntity);
        Class<? extends LivingEntity> entityClass = type.getEntityClass().asSubclass(LivingEntity.class);
        int atStage = stage == null ? 1 : stage;
        MobDefinition mountDef = def == null || def.mount() == null ? null : mobs.find(def.mount()).orElse(null);
        EntityType mountType = mountDef == null ? null : serverTypes.apply(mountDef.baseEntity());

        LivingEntity spawned = at.getWorld().spawn(
                at, entityClass, CreatureSpawnEvent.SpawnReason.CUSTOM, def == null,
                entity -> {
                    // BEFORE the add event -- see the javadoc above. Order is the whole trick.
                    if (def != null) {
                        // The mob_id tag, the name, the body and the stage: the ONE path a mob is made ours,
                        // shared with the Phage's split (PLAN-dragon-mobs.md step R2).
                        stampCustom(entity, def, atStage, keys);
                    }
                    if (gearScore != null) {
                        entity.getPersistentDataContainer()
                                .set(keys.mobGearScore, PersistentDataType.INTEGER, gearScore);
                    }
                    preAdd.accept(entity);
                });

        // The add event has already seeded it, inside spawn(), so the store holds the real numbers.
        Body body = new Body(spawned, def, type, baseEntity, atStage);
        Integer stored = spawned.getPersistentDataContainer().get(keys.mobGearScore, PersistentDataType.INTEGER);
        afterBody.accept(body);
        if (mountDef == null) return new Spawned(body, Optional.empty());
        return new Spawned(body, Optional.of(spawnMount(spawned, mountDef, mountType, stored, keys, preAdd)));
    }

    /**
     * THE NO-WORLD HALF OF {@link #spawn}'s ELIGIBILITY, ONE RULE FOR THE SEAM AND THE FIGHT'S LOADER (F10 part 3, the
     * seat's brief W3, 2026-12-18, part C). Every refusal {@link #spawn} can make before anything exists, in
     * {@code /rpg spawn}'s order; empty when it would spawn. It reads no world and no server: the caller supplies how a
     * mob id becomes a file ({@code defs}) and how an entity key becomes a type ({@code types}).
     * <ul>
     *   <li>{@link #spawn} passes the registry and {@code Registry.ENTITY_TYPE}, as it always looked them up;</li>
     *   <li>{@code FightLoader} passes the loaded mob files and {@link #ENUM_TYPES}, the {@code EntityType} enum the
     *       pinned API ships, which gives a type's class and {@code isAlive()} with no server (READ, {@code javap -c}
     *       on paper-api 26.3 build 273: {@code getEntityClass} returns the field {@code clazz}, {@code isAlive} the
     *       field {@code living}, both set by the enum's constructor).</li>
     * </ul>
     * So a fight file that names a mob the seam would refuse at the waves' gear score is refused at load, by name.
     */
    public static Optional<Refused> refusal(String mobId, Function<String, Optional<MobDefinition>> defs,
                                            Function<String, EntityType> types, Integer gearScore, Integer stage) {
        MobDefinition def = defs.apply(mobId).orElse(null);
        String baseEntity = def != null ? def.baseEntity() : mobId;
        int asked = stage == null ? 1 : stage;

        EntityType type = types.apply(baseEntity);
        if (def == null && (type == null || !type.isAlive() || type == EntityType.PLAYER)) {
            return Optional.of(new Refused(Refusal.UNKNOWN_MOB, null, asked));
        }
        // Both already warned at boot by ContentValidator; refused here rather than thrown.
        if (type == null || !type.isAlive()) {
            return Optional.of(new Refused(Refusal.NOT_LIVING, def, asked));
        }

        Class<?> entityClass = type.getEntityClass();
        // The same line MobClassifier draws on a live entity (M21), asked of the class before one exists.
        if (gearScore != null && !Enemy.class.isAssignableFrom(entityClass)) {
            return Optional.of(new Refused(Refusal.PASSIVE_GEAR_SCORE, def, asked));
        }
        // THE STAGE (PLAN-dragon-mobs.md step R1). Refused, not dropped, for a mob without stages, for the same reason
        // a gear score is refused for a passive mob: a silently ignored argument reads as a spawn that worked. A staged
        // mob given no stage is stage 1.
        boolean staged = def != null && def.stages() != null;
        if (stage != null && !staged) {
            return Optional.of(new Refused(Refusal.NO_STAGES, def, stage));
        }
        if (staged && !def.stages().isValid(asked)) {
            return Optional.of(new Refused(Refusal.NO_SUCH_STAGE, def, asked));
        }

        // THE MOUNT (dragon-mobs step R8): a mob whose file names a mount is spawned RIDING one, both through this one
        // path. Refused, not half-spawned, when the mount names no mob file or no living mob: a Skreel on foot would
        // read as a spawn that worked.
        MobDefinition mountDef = def == null || def.mount() == null ? null : defs.apply(def.mount()).orElse(null);
        EntityType mountType = mountDef == null ? null : types.apply(mountDef.baseEntity());
        if (def != null && def.mount() != null && (mountDef == null || mountType == null || !mountType.isAlive()
                || !org.bukkit.entity.Mob.class.isAssignableFrom(mountType.getEntityClass())
                || !org.bukkit.entity.Mob.class.isAssignableFrom(entityClass))) {
            return Optional.of(new Refused(Refusal.NO_MOUNT, def, asked));
        }
        return Optional.empty();
    }

    /**
     * Every entity key the pinned API's {@code EntityType} enum names, to its type: {@link #refusal}'s lookup where
     * there is no server (the loader). {@code UNKNOWN} has no key and is skipped. Lower-cased as the seam's own lookup
     * lower-cases.
     */
    public static final Function<String, EntityType> ENUM_TYPES;

    static {
        java.util.Map<String, EntityType> byKey = new java.util.HashMap<>();
        for (EntityType t : EntityType.values()) {
            if (t == EntityType.UNKNOWN) continue;
            byKey.put(t.getKey().getKey(), t);
        }
        java.util.Map<String, EntityType> frozen = java.util.Map.copyOf(byKey);
        ENUM_TYPES = key -> frozen.get(key.toLowerCase(Locale.ROOT));
    }

    /**
     * THE PAIR (dragon-mobs step R8): the mount, spawned at the rider's feet through the same pre-spawn stamp, with the
     * RIDER'S stored gear score written before its add event (so the pair shares one score, as a split child shares its
     * parent's), the same {@code preAdd} (the instrument's tags, its NoAI), and its own body and health; then the rider
     * mounts it and the pair is made ({@code MobPouncer.pair}). Each keeps its own tags, health and nameplate.
     */
    private static Body spawnMount(LivingEntity rider, MobDefinition mountDef, EntityType mountType,
                                   Integer riderScore, Keys keys, Consumer<? super LivingEntity> preAdd) {
        Class<? extends LivingEntity> cls = mountType.getEntityClass().asSubclass(LivingEntity.class);
        LivingEntity mount = rider.getWorld().spawn(rider.getLocation(), cls, CreatureSpawnEvent.SpawnReason.CUSTOM, false,
                entity -> {
                    stampCustom(entity, mountDef, 1, keys);
                    if (riderScore != null) {
                        entity.getPersistentDataContainer()
                                .set(keys.mobGearScore, PersistentDataType.INTEGER, riderScore);
                    }
                    preAdd.accept(entity);
                    // BEFORE its add event, so the add event's MobPouncer.onAppear finds the pair and starts its loop on
                    // the mount's next tick, by when the rider below has mounted it.
                    MobPouncer.mark(entity, rider.getUniqueId(), keys);
                });
        MobPouncer.pair((org.bukkit.entity.Mob) mount, (org.bukkit.entity.Mob) rider, mountDef, keys);
        return new Body(mount, mountDef, mountType, mountDef.baseEntity(), 1);
    }

    /** Make a freshly constructed entity one of ours, at {@code stage} (ignored for an unstaged mob). */
    public static void stampCustom(LivingEntity entity, MobDefinition def, int stage, Keys keys) {
        entity.getPersistentDataContainer().set(keys.mobId, PersistentDataType.STRING, def.id());
        entity.customName(MiniMessage.miniMessage().deserialize(def.displayName()));
        entity.setCustomNameVisible(false);
        // The BODY and the stage, here for the same reason as the tag: before the add event seeds health from the
        // stage (MobBodyApplier's javadoc).
        MobBodyApplier.apply(entity, def, stage, keys);
        // THE STANCE (the dragon fight's step F6): glowing, and stationary. A stationary mob loses every goal, so it never
        // moves, attacks or chooses a target of its own (Paper's MobGoals API, read: removeAllGoals(Mob)); knockback
        // resistance 1 stops vanilla pushes; the byte lets RpgListeners refuse any target set on it. Its AI stays ON, so
        // gravity still acts and it stands on the floor. Pushes by our own setVelocity ignore the attribute: the fight
        // that owns a stationary mob pins it (FightFixtures).
        if (def.stance().glowing()) entity.setGlowing(true);
        if (def.stance().stationary()) {
            entity.getPersistentDataContainer().set(keys.mobStationary, PersistentDataType.BYTE, (byte) 1);
            var kb = entity.getAttribute(org.bukkit.attribute.Attribute.KNOCKBACK_RESISTANCE);
            if (kb != null) kb.setBaseValue(1.0);
            if (entity instanceof org.bukkit.entity.Mob mob) org.bukkit.Bukkit.getMobGoals().removeAllGoals(mob);
        }
        // IMMOVABLE (amendment 1 to R1, 2026-12-18; SEAT PLACEHOLDER, OPEN FOR BEN): a player's pull never moves it. Only
        // the byte: its goals, its flight and its own movement are untouched (that is stationary's job, not this).
        if (def.stance().immovable()) {
            entity.getPersistentDataContainer().set(keys.mobImmovable, PersistentDataType.BYTE, (byte) 1);
        }
        // THE FUSE, from content (dragon-mobs step R3): vanilla's swell is the Phage's fuse (the seat's ruling 20), and
        // its length is the server's maxSwell, which Creeper#setMaxFuseTicks writes (CraftCreeper, javap build 74:
        // putfield maxSwell) and the creeper saves as "Fuse", so it survives an unload. Growth never changes it.
        if (def.blast() != null && entity instanceof org.bukkit.entity.Creeper creeper) {
            creeper.setMaxFuseTicks(def.blast().fuseTicks());
        }
        // THE MAIN HAND, from content (dragon-mobs step R7a: the Phalanx's bow, X3), NEVER DROPPED. Here, before the add
        // event, for the same reason as the rest. Equipping a skeleton re-chooses its weapon goal (READ:
        // AbstractSkeleton#onEquipItem -> reassessWeaponGoal, a bow -> RangedBowAttackGoal at priority 4). The loader
        // refused an unknown key; a null here could only be a registry the loader never saw.
        if (def.mainHand() != null && entity.getEquipment() != null) {
            org.bukkit.Material item = org.bukkit.Material.matchMaterial(def.mainHand());
            if (item != null) {
                entity.getEquipment().setItemInMainHand(new org.bukkit.inventory.ItemStack(item));
                entity.getEquipment().setItemInMainHandDropChance(0f);
            }
        }
        // THE ONE-HIT SHIELD (step R7b): up from birth, its item in the off hand, never dropped. The byte is the state;
        // the item is its look, cleared when it absorbs (cfde822: "off hand cleared; byte removed").
        if (def.shield() != null) {
            entity.getPersistentDataContainer().set(keys.mobShield, PersistentDataType.BYTE, (byte) 1);
            org.bukkit.Material off = org.bukkit.Material.matchMaterial(def.shield().item());
            if (off != null && entity.getEquipment() != null) {
                entity.getEquipment().setItemInOffHand(new org.bukkit.inventory.ItemStack(off));
                entity.getEquipment().setItemInOffHandDropChance(0f);
            }
        }
    }
}
