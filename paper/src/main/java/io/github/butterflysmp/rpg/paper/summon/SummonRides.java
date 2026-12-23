package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.summon.RideHeadroom;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonFireball;
import io.github.butterflysmp.rpg.core.summon.SummonLeap;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.summon.SummonRide;
import io.github.butterflysmp.rpg.core.summon.SummonSentry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.core.summon.SummonTrain;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.EntityTaskTarget;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * RIDING A SUMMON, ON THE SERVER (the seat's brief "THE RIDEABLE BONE WHISTLE WOLF", PR 4, R2 to R15, 2026-12-08). Core
 * decides ({@link SummonRide}); this reads the world and acts. Every entry point runs on the thread that owns the player
 * or the body (Bukkit events and the body's entity scheduler); nothing here is reached from a packet thread, and his keys
 * come from the server's {@code PlayerInputEvent}, never PacketEvents (R5).
 *
 * <p><b>THE RIDE, END TO END:</b> his right click on the body ({@link #interact}, R2) mounts him and starts the ride
 * (R3): the store's current target is cleared, the path is stopped once, the step modifier goes on (R8), his keys are
 * seeded once from {@code getCurrentInput()}, the every-tick loop starts on the body's entity scheduler (R7), and the
 * notice holds his action bar (R14). His keys arrive as {@code PlayerInputEvent}s ({@link #input}, R5); the jump's press
 * leaps (R9). With the whistle held his left click bites ({@link #bite}, R10). Vanilla's Shift gets him off, and so does
 * every removal of ours ({@link #eject}, R12); either way the one dismount listener ({@link #dismounted}, R11) cleans up.
 */
public final class SummonRides {

    /** R14, the notice's words around his sneak key. SEAT PLACEHOLDER 2026-12-08 (Ben: "Press Left Shift to dismount" or similar). */
    static final String NOTICE_BEFORE = "Press ";
    static final String NOTICE_KEY = "key.sneak";
    static final String NOTICE_AFTER = " to dismount";
    /** R14: the hold's reason, as the stats bar's hold-end line prints it. */
    static final String HOLD_REASON = "ride";

    private final AdapterContext ctx;
    private final Supplier<SummonRegistry> registry;

    SummonRides(AdapterContext ctx, Supplier<SummonRegistry> registry) {
        this.ctx = ctx;
        this.registry = registry;
    }

    // ------------------------------------------------------------------------------------------------ R2, R3: getting on

    /**
     * R2: his right click on a summon body, from {@code onSummonInteract} (which cancels the event first, every time). No
     * ride block: nothing, and no line (R1). Otherwise one {@code RIDE mount} line: mounted, or the first refusal.
     */
    public void interact(Player him, Entity clicked, EquipmentSlot hand) {
        if (hand != EquipmentSlot.HAND) return;   // H1: another hand's click asks nothing and writes no line (still cancelled)
        Optional<SummonStore.Summon> summon = ctx.summons().of(clicked.getUniqueId());
        if (summon.isEmpty() || !(clicked instanceof Mob body)) return;
        Optional<SummonDefinition> def = registry.get().find(summon.get().summonId());
        if (def.isEmpty()) return;
        Optional<SummonDefinition.Ride> ride = SummonRide.rideOf(def.get());
        UUID id = body.getUniqueId();
        SummonRide.Ask ask = new SummonRide.Ask(summon.get().owner().equals(him.getUniqueId()),
                him.getInventory().getItemInMainHand().getType().isAir(),
                him.isSneaking(),
                him.isInsideVehicle(),
                !body.getPassengers().isEmpty(),
                body.isValid() && !body.isDead(),
                ctx.summons().inFlight(id));
        Optional<SummonRide.Mount> verdict = SummonRide.verdict(ride, ask);
        if (verdict.isEmpty()) return;   // R1: no ride block, no line
        long now = Bukkit.getCurrentTick();
        SummonRide.Mount result = verdict.get();
        if (result == SummonRide.Mount.MOUNTED) result = mount(him, body, ride.get(), now);
        ctx.log().info(SummonTrace.rideMount(him.getUniqueId(), id, summon.get().summonId(), result, now));
    }

    /** R3: everything a mount starts, in the brief's order. MOUNTED, or SERVER when the server refused the passenger. */
    private SummonRide.Mount mount(Player him, Mob body, SummonDefinition.Ride ride, long now) {
        UUID id = body.getUniqueId();
        java.util.OptionalLong serial = ctx.summons().mounted(id, him.getUniqueId(), input(him.getCurrentInput()));   // R3: the seed, once
        if (serial.isEmpty()) return SummonRide.Mount.SERVER;   // the verdict passed, so only a race reaches here
        if (!body.addPassenger(him)) {
            ctx.summons().dismounted(him.getUniqueId());
            return SummonRide.Mount.SERVER;
        }
        ctx.summons().setCurrent(id, Optional.empty());   // R3: the store's current; the goal drops its own (R4)
        body.getPathfinder().stopPathfinding();   // R3: once
        stepOn(body, ride, ctx.keys());   // R8
        loop(him, body, ride, serial.getAsLong());   // R7
        notice(him, ride, now);   // R14
        sweep(him, id, now);   // S3: re-derived at the mount
        return SummonRide.Mount.MOUNTED;
    }

    // ------------------------------------------------------------------------------------------------ R7: the loop

    /**
     * R7, EVERY TICK FROM THE MOUNT TO THE DISMOUNT, on the body's entity scheduler: turn the body to his yaw (pitch 0);
     * in a leap's flight write nothing else; otherwise, for a ride without {@code fly}, set the velocity to the steering's
     * horizontal and the body's OWN vertical. Such a ride never writes the vertical; no ride paths. It ends itself when his ride is over or a newer one began
     * (the serial), when he is no longer the passenger, or when the body is invalid.
     *
     * <p>J2 (the seat's brief "J", 2026-12-17): A RIDE WITH A {@code fly} BLOCK (a sentry's, the blaze's) takes the flown
     * arithmetic instead ({@link SummonRide#rideVelocity} chooses): the same steering, and the vertical WRITTEN, {@code +rise}
     * while his jump key is held, else {@code -sink}. A ride without one is exactly the wolf's, above.
     *
     * <p>L2 (the seat's brief "L", 2026-12-17): A FLOWN RIDE'S VELOCITY PASSES THE HEADROOM GUARD ({@link #headroom}) after
     * {@code rideVelocity} and before {@code setVelocity}; a ride without {@code fly} never asks it (L1). The guard only
     * changes what is written (L5). {@code guard} holds the last tick's pick for the trace's edges (L6); it is touched only
     * by this task, on the body's scheduler.
     */
    private void loop(Player him, Mob body, SummonDefinition.Ride ride, long serial) {
        UUID rider = him.getUniqueId();
        UUID id = body.getUniqueId();
        RideHeadroom.Pick[] guard = {RideHeadroom.Pick.GIVEN};
        RepeatingTask.start(new EntityTaskTarget(body, ctx.scheduler(), ctx.log()), 1, "summon-ride",
                () -> {
                    Optional<SummonStore.Riding> r = ctx.summons().riding(rider);
                    if (r.isEmpty() || r.get().serial() != serial) return false;   // dismounted, or a newer ride
                    if (!body.isValid() || !body.getPassengers().contains(him)) return false;
                    float yaw = him.getLocation().getYaw();
                    body.setRotation(yaw, 0f);
                    // X5 TO X7 (2026-12-22): a Blaze Train running: its CHARGE steers as normal; its DASH writes the dash's
                    // velocity, through the same headroom guard, and his keys do nothing (SummonTrains.tick).
                    Optional<Vec3> dash = train(id, him, body, ride);
                    if (dash.isPresent()) {
                        Vec3 d = RideHeadroom.applies(ride) ? headroom(him, id, dash.get(), guard) : dash.get();
                        body.setVelocity(new Vector(d.x(), d.y(), d.z()));
                        return true;
                    }
                    SummonRide.rideVelocity(ctx.summons().inFlight(id), yaw, r.get().input(), ride,
                                    body.getVelocity().getY())
                            .map(v -> RideHeadroom.applies(ride) ? headroom(him, id, v, guard) : v)   // L1, L2
                            .ifPresent(v -> body.setVelocity(new Vector(v.x(), v.y(), v.z())));
                    return true;
                },
                () -> SummonTrains.end(ctx, id, "ride-ended", Bukkit.getCurrentTick()));   // X9: the loop's stop ends a run
    }

    /** X5 to X7: this tick of the body's running Blaze Train, if it has one: the dash's velocity, or empty. */
    private Optional<Vec3> train(UUID id, Player him, Mob body, SummonDefinition.Ride ride) {
        if (ride.train().isEmpty()) return Optional.empty();
        Optional<SummonTrain.Run> run = ctx.summons().train(id);
        Optional<SummonStore.Summon> summon = ctx.summons().of(id);
        if (run.isEmpty() || summon.isEmpty()) return Optional.empty();
        return SummonTrains.tick(ctx, summon.get(), him, body, ride.train().get(), run.get(), Bukkit.getCurrentTick());
    }

    /**
     * L2 to L6, ONE TICK OF THE HEADROOM GUARD for a flown ride: core chooses ({@link RideHeadroom#choose}) from the world's
     * answer to "would his suffocation box be blocked if his eye moved by this offset?" ({@link #blocked}). His eye and his
     * width are read now, on the body's thread (he is its passenger, so he is in its region). One {@code RIDE headroom} line
     * at each edge, under the trace switch (L6). When the ride ends while the guard is overriding, no stop line is written:
     * the {@code RIDE dismount} line ends it.
     */
    private Vec3 headroom(Player him, UUID body, Vec3 v, RideHeadroom.Pick[] guard) {
        Location eyeAt = him.getEyeLocation();
        World world = eyeAt.getWorld();
        Vec3 eye = vec(eyeAt);
        if (world == null || !RideHeadroom.finite(eye)) return v;   // A2: no world or a non-finite eye: v as given, this tick
        double width = him.getWidth();
        RideHeadroom.Choice c = RideHeadroom.choose(v, offset -> blocked(world, RideHeadroom.box(eye, width, offset)));
        RideHeadroom.Edge edge = RideHeadroom.edge(guard[0], c.pick());
        guard[0] = c.pick();
        if (edge != RideHeadroom.Edge.NONE && ctx.mobTrace().getAsBoolean()) {
            ctx.log().info(SummonTrace.rideHeadroom(him.getUniqueId(), body, edge, c.pick(), eye, Bukkit.getCurrentTick()));
        }
        return c.velocity();
    }

    /**
     * L3 AND L5, THE WORLD'S ANSWER, mirroring vanilla's {@code Entity.isInWall} (READ, 26.3): every block cell the box
     * touches whose block {@code isSuffocating()} and whose collision shape, in the block's own 0 to 1 frame, overlaps the
     * box moved into that frame. Vanilla asks the same two things in the same order ({@code BlockState.isSuffocating}, then
     * {@code getCollisionShape} against the box moved by minus the cell). Reads only: a cell in a chunk that is not loaded,
     * or outside the world's height, is NOT blocked and is never read (vanilla's own test loads the chunk; this never does).
     */
    static boolean blocked(World world, RideHeadroom.Box box) {
        int minY = Math.max(box.cellMinY(), world.getMinHeight());
        int maxY = Math.min(box.cellMaxY(), world.getMaxHeight() - 1);
        for (int x = box.cellMinX(); x <= box.cellMaxX(); x++) {
            for (int z = box.cellMinZ(); z <= box.cellMaxZ(); z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;   // L5: never load a chunk; unloaded reads as free
                for (int y = minY; y <= maxY; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    if (!block.isSuffocating()) continue;
                    RideHeadroom.Box local = box.moved(-x, -y, -z);
                    if (block.getCollisionShape().overlaps(new BoundingBox(local.minX(), local.minY(), local.minZ(),
                            local.maxX(), local.maxY(), local.maxZ()))) return true;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------ R5, R9: his keys

    /**
     * R5: his keys changed ({@code PlayerInputEvent}, his own thread). Stored only while he rides; the snapshot is
     * immutable and replaces the last. R15: one {@code RIDE input} line under the trace switch. R9: the jump's press leaps.
     */
    public void input(Player him, org.bukkit.Input keys) {
        SummonRide.Input now = input(keys);
        Optional<SummonRide.Input> before = ctx.summons().input(him.getUniqueId(), now);
        if (before.isEmpty()) return;   // not a rider
        Optional<SummonStore.Riding> r = ctx.summons().riding(him.getUniqueId());
        if (r.isEmpty()) return;
        long tick = Bukkit.getCurrentTick();
        if (ctx.mobTrace().getAsBoolean()) ctx.log().info(SummonTrace.rideInput(him.getUniqueId(), r.get().body(), now, tick));
        if (SummonRide.jumpPressed(before.get(), now)) jump(him, r.get().body(), tick);
    }

    /** R5: the five keys the ride reads; sneak and sprint are not among them (R16). */
    static SummonRide.Input input(org.bukkit.Input in) {
        return new SummonRide.Input(in.isForward(), in.isBackward(), in.isLeft(), in.isRight(), in.isJump());
    }

    /**
     * R9: the PR 3 leap along his yaw, travel {@code leap.distance}, under L4 AS THE SADDLE'S (W1, Ben 2026-12-17: "Remove
     * the cooldown on the jump while riding"): refused only FLYING or AIRBORNE, never for the leap clock; refused, one
     * {@code SUMMON leap-refused} line. The clock is still read, for that line's {@code remaining=} only.
     */
    private void jump(Player him, UUID id, long now) {
        Optional<SummonStore.Summon> summon = ctx.summons().of(id);
        if (summon.isEmpty() || !(Bukkit.getEntity(id) instanceof Mob body)) return;
        Optional<SummonDefinition.Leap> leap = registry.get().find(summon.get().summonId()).flatMap(SummonDefinition::leap);
        if (leap.isEmpty()) return;
        long remaining = ctx.summons().leapRemaining(id, now, leap.get().cooldownTicks());   // the line's figure only (W1)
        Optional<SummonLeap.Refusal> refused = SummonLeap.mayLaunch(body.isOnGround(), remaining, ctx.summons().inFlight(id), true);
        if (refused.isPresent()) {
            ctx.log().info(SummonTrace.leapRefused(summon.get(), vec(body.getLocation()), refused.get(), remaining, now));
            return;
        }
        SummonLeaps.launch(ctx, summon.get(), leap.get(), body, him.getLocation().getYaw(), leap.get().distance(), true, now);
    }

    // ------------------------------------------------------------------------------------------------ R10: the bite

    /**
     * R10: his left click with the whistle, from the {@code direct_summon} path, BEFORE its ray. True when he rides THIS
     * body and it has a bite: the click is the bite (aimed along his yaw, level; no ray, no order, no cost), or, on its
     * clock, one {@code SUMMON bite-refused} line. False otherwise, and the Sic runs as before.
     */
    public boolean bite(Player him, UUID id) {
        Optional<SummonStore.Riding> r = ctx.summons().riding(him.getUniqueId());
        if (r.isEmpty() || !r.get().body().equals(id)) return false;
        Optional<SummonStore.Summon> summon = ctx.summons().of(id);
        if (summon.isEmpty() || !(Bukkit.getEntity(id) instanceof Mob body)) return false;
        Optional<SummonDefinition> def = registry.get().find(summon.get().summonId());
        if (def.isEmpty() || def.get().bite().isEmpty()) return false;
        long now = Bukkit.getCurrentTick();
        long remaining = ctx.summons().biteRemaining(id, now, def.get().attackCadenceTicks());
        if (remaining > 0) {
            ctx.log().info(SummonTrace.biteRefused(summon.get(), vec(body.getLocation()), remaining, now));
            return true;
        }
        // The eye: the body's own, SCALED by now (READ, the reads account H.g: a SCALE change refreshes the dimensions on
        // the body's first tick, and a body is ridden only after a click, so never on that tick).
        // A1 (the seat's amendment 1): aimed at nothing, so the saddle's bite spares every passive body (U1).
        SummonBites.bite(ctx, summon.get(), def.get().bite().get(), body, body.getEyeHeight(),
                him.getLocation().getYaw(), null, true, now);
        BiteSweep.heal(him.getInventory().getItemInMainHand(), summon.get().weaponId(), ctx.keys());   // S2: one minted before
        sweep(him, id, now);   // S1: the sweep for the clock the bite just started
        return true;
    }

    // ------------------------------------------------------------------------------------------------ B5: the fireball
    // REMOVED 2026-12-19 (the seat's brief for the Blaze Lantern's polish, B5; Ben: "Replacing it on the left click is a
    // new attack, shoots a big fire ball"): K1 to K5's saddle burst, burst() and saddleShot(), three bolts along his look
    // on the burst clock. The ridden burst now fires on its own, from the goal (B4), and the ridden click is this:

    /**
     * B5: his left click with the weapon, from the {@code direct_summon} path BEFORE its ray, as R10's bite. Core decides
     * ({@link SummonFireball#click}): PASS (false, and the Mark runs as before) unless he rides THIS body and its summon's
     * ride authors a fireball. Otherwise the click is consumed (true: no ray, no order, no cost): on the fireball's OWN
     * clock ({@code SummonStore.fireballRemaining}, never the burst clock) one {@code SUMMON fireball-refused} line and
     * nothing shown to him; else the clock starts, one {@code SUMMON fireball} line, and the fireball leaves the body's eye
     * along HIS look at this tick, its range out ({@link SummonSentry#saddleAim}), flown by {@link SummonBolt#fireball}.
     * The eye: the body's own, scaled by now, as the saddle's bite reads it (the goal's spawn-time {@code scaledEye} is
     * private to the goal).
     */
    public boolean fireball(Player him, UUID id) {
        Optional<SummonStore.Riding> r = ctx.summons().riding(him.getUniqueId());
        boolean ridesThis = r.isPresent() && r.get().body().equals(id);
        Optional<SummonStore.Summon> summon = ctx.summons().of(id);
        if (!ridesThis || summon.isEmpty() || !(Bukkit.getEntity(id) instanceof Mob body)) return false;
        Optional<SummonDefinition.Fireball> fireball = registry.get().find(summon.get().summonId())
                .flatMap(SummonDefinition::ride).flatMap(SummonDefinition.Ride::fireball);
        long now = Bukkit.getCurrentTick();
        long remaining = fireball.map(f -> ctx.summons().fireballRemaining(id, now, f.cooldownTicks())).orElse(0L);
        return switch (SummonFireball.click(ridesThis, fireball, summon.get().enchants().carriesFireball(), remaining)) {
            case PASS -> false;   // a ridden summon with no fireball: the click is what it is unridden
            // W5 (2026-12-22): the cast carried no Fireball enchant: consumed, one line, nothing thrown and no order.
            case NOT_CARRIED -> {
                ctx.log().info(SummonTrace.rideClickNone(summon.get(), vec(body.getLocation()), now));
                yield true;
            }
            case REFUSED -> {
                ctx.log().info(SummonTrace.fireballRefused(summon.get(), vec(body.getLocation()), remaining, now));
                yield true;   // consumed: no Mark, and nothing shown to him
            }
            case THROW -> {
                ctx.summons().fireballThrown(id, now);   // its own clock, started before it leaves
                Location look = him.getLocation();
                Vec3 from = SummonBolt.eye(body, body.getEyeHeight());
                Vec3 aim = SummonSentry.saddleAim(from, look.getYaw(), look.getPitch(), fireball.get().range());
                ctx.log().info(SummonTrace.fireball(summon.get(), from, look.getYaw(), look.getPitch(), aim, now));
                SummonBolt.fireball(ctx, summon.get(), body, from, aim, fireball.get());
                yield true;
            }
        };
    }

    /**
     * X4 (the seat's brief of 2026-12-22): his left click with the weapon, asked BEFORE {@link #fireball}. Core decides
     * ({@link SummonTrain#click}). PASS and NOT_CARRIED answer false, so the fireball's own answer follows (a cast with
     * neither enchant then gets its {@code ride-click-none} line there, once). BUSY (a charge or dash running) and REFUSED
     * (on its own clock, {@code SummonStore.trainRemaining}) are consumed with one {@code SUMMON train-refused} line, and
     * nothing shown to him. START: the clock starts at the click, the run is stored, the charge's visual plays at the body,
     * one {@code SUMMON train-charge} line; the ride loop runs the rest ({@link SummonTrains#tick}).
     */
    public boolean train(Player him, UUID id) {
        Optional<SummonStore.Riding> r = ctx.summons().riding(him.getUniqueId());
        boolean ridesThis = r.isPresent() && r.get().body().equals(id);
        Optional<SummonStore.Summon> summon = ctx.summons().of(id);
        if (!ridesThis || summon.isEmpty()) return false;
        if (!(Bukkit.getEntity(id) instanceof Mob body)) return false;
        Optional<SummonDefinition.Train> train = registry.get().find(summon.get().summonId())
                .flatMap(SummonDefinition::ride).flatMap(SummonDefinition.Ride::train);
        long now = Bukkit.getCurrentTick();
        Optional<SummonTrain.Run> run = ctx.summons().train(id);
        long remaining = train.map(t -> ctx.summons().trainRemaining(id, now, t.cooldownTicks())).orElse(0L);
        return switch (SummonTrain.click(ridesThis, train, summon.get().enchants().carriesTrain(), run.isPresent(),
                remaining)) {
            case PASS, NOT_CARRIED -> false;
            case BUSY, REFUSED -> {
                String phase = run.map(x -> SummonTrain.phase(x, now).name().toLowerCase(java.util.Locale.ROOT)).orElse("idle");
                ctx.log().info(SummonTrace.trainRefused(summon.get(), vec(body.getLocation()), remaining, phase, now));
                yield true;   // consumed: no fireball, no Mark, and nothing shown to him
            }
            case START -> {
                SummonTrain.Run started = SummonTrain.start(now, train.get());
                ctx.summons().trainStarted(id, started);
                Vec3 at = vec(body.getLocation());
                new io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld(body.getWorld(), ctx)
                        .present(at, train.get().chargeVisual());
                ctx.log().info(SummonTrace.trainCharge(summon.get(), at, train.get().chargeTicks(), train.get().dashTicks(),
                        now));
                yield true;
            }
        };
    }

    /**
     * S1, S3: THE BITE SWEEP, RE-DERIVED FROM THE BODY'S ONE BITE CLOCK, never set once and trusted. While he rides
     * {@code id} and its summon bites, the weapon's group sweeps for {@code biteRemaining} (40 at the bite); otherwise
     * nothing is shown. Called at the bite, at the mount, and when he switches to the weapon in the saddle.
     */
    void sweep(Player him, UUID id, long now) {
        Optional<SummonStore.Riding> r = ctx.summons().riding(him.getUniqueId());
        if (r.isEmpty() || !r.get().body().equals(id)) return;
        Optional<SummonStore.Summon> summon = ctx.summons().of(id);
        if (summon.isEmpty()) return;
        Optional<SummonDefinition> def = registry.get().find(summon.get().summonId());
        if (def.isEmpty() || def.get().bite().isEmpty()) return;
        BiteSweep.show(him, summon.get().weaponId(), ctx.keys(),
                ctx.summons().biteRemaining(id, now, def.get().attackCadenceTicks()));
    }

    /**
     * S3: he switched hotbar slots ({@code PlayerItemHeldEvent}, his thread). If he rides and the item now held is the
     * weapon his ride was cast from (since summon copies, 2026-12-20: that very copy, by its hidden id), its sweep is
     * re-derived. Anything else: nothing.
     */
    public void heldChanged(Player him, org.bukkit.inventory.ItemStack now) {
        Optional<SummonStore.Riding> r = ctx.summons().riding(him.getUniqueId());
        if (r.isEmpty()) return;
        Optional<SummonStore.Summon> summon = ctx.summons().of(r.get().body());
        if (summon.isEmpty()) return;
        if (io.github.butterflysmp.rpg.paper.weapon.WeaponItems.weaponId(now, ctx.keys())
                .filter(summon.get().weaponId()::equals).isEmpty()) return;
        // SUMMON COPIES (C4, 2026-12-20): and it is THE COPY that cast the body he rides, not another copy of its weapon.
        if (SummonItemIds.read(now, ctx.keys()).filter(summon.get().itemId()::equals).isEmpty()) return;
        sweep(him, r.get().body(), Bukkit.getCurrentTick());
    }

    // ------------------------------------------------------------------------------------------------ R11, R12: off

    /**
     * R11, THE ONE DISMOUNT LISTENER'S BODY ({@code EntityDismountEvent}; it cancels nothing, and runs only for a dismount
     * that stands, so never for one {@link #refuses} refused, K4): for a player getting off
     * one of our summon bodies, the step modifier goes off, his ride and its snapshot are dropped (the loop then ends
     * itself, R7), the body's horizontal velocity is zeroed, and one {@code RIDE dismount} line is written. The reason is
     * the one our path set ({@link #eject}), else vanilla's: sneak when he is sneaking (Shift), other otherwise.
     */
    public void dismounted(Player him, Entity vehicle) {
        if (!vehicle.getPersistentDataContainer().has(ctx.keys().summonOwner, PersistentDataType.STRING)) return;
        UUID rider = him.getUniqueId();
        SummonRide.Dismount reason = ctx.summons().takeEjecting(rider).orElseGet(() -> SummonRide.vanilla(him.isSneaking()));
        long tick = Bukkit.getCurrentTick();
        Optional<SummonTrain.Run> ended =
                SummonTrains.end(ctx, vehicle.getUniqueId(), "dismount:" + reason.token(), tick);   // X9
        ctx.summons().dismounted(rider);
        ctx.summons().of(vehicle.getUniqueId()).ifPresent(s -> BiteSweep.clear(him, s.weaponId(), ctx.keys()));   // S3: cleared
        if (vehicle instanceof LivingEntity body) stepOff(body, ctx.keys());
        Vector v = vehicle.getVelocity();
        // A2 (the seat's amendment 1, 2026-12-22): a dismount mid-DASH stops the blaze dead, y included; any other keeps its y.
        boolean dead = SummonTrain.stopsDead(ended, tick);
        vehicle.setVelocity(new Vector(0, dead ? 0.0 : v.getY(), 0));
        ctx.log().info(SummonTrace.rideDismount(rider, vehicle.getUniqueId(), reason, Bukkit.getCurrentTick()));
    }

    /**
     * R12: every path of OURS that kills or removes a body ejects its rider FIRST, in the same tick, called from
     * {@code SummonRemovals.discard} before the body is removed. The reason is set, the eject raises the dismount
     * synchronously ({@link #dismounted} takes it), and whatever is left is taken after, so nothing outlives the call.
     */
    static void eject(AdapterContext ctx, Entity body, SummonRide.Dismount reason, String weaponId) {
        for (Entity passenger : List.copyOf(body.getPassengers())) {
            if (!(passenger instanceof Player rider)) continue;
            ctx.summons().ejecting(rider.getUniqueId(), reason);
            body.removePassenger(rider);
            ctx.summons().takeEjecting(rider.getUniqueId());
            BiteSweep.clear(rider, weaponId, ctx.keys());   // S3: a removal forgot the summon before this, so it clears here
        }
    }

    // ------------------------------------------------------------------------------------------------ K1: no knock-off

    /**
     * K1, THE REFUSAL GUARD'S QUESTION (summon/a-no-knock-off, the seat's brief of 2026-12-15), asked by
     * {@code RpgListeners.onRideDismountGuard} at HIGH, before R11's MONITOR listener, which CANCELS when this answers
     * true (this class cancels nothing, R11). For a player getting off a body of ours whose ride cannot be knocked off,
     * core decides ({@link SummonRide#refusesDismount}). A cancel touches nothing else (K4): the server puts his vehicle
     * back, so R11's listener (ignoreCancelled) never runs, and his ride, its loop, its notice and its log stand.
     * False for anything that is not a ride of ours (or one ours is already letting go of).
     */
    public boolean refuses(Player him, Entity vehicle) {
        Optional<SummonDefinition.Ride> ride = ctx.summons().of(vehicle.getUniqueId())
                .flatMap(s -> registry.get().find(s.summonId())).flatMap(SummonDefinition::ride);
        if (ride.isEmpty()) return false;
        return SummonRide.refusesDismount(leave(him, vehicle, ride.get().canBeKnockedOff(),
                ctx.summons().isEjecting(him.getUniqueId())));
    }

    /** K4: the one {@code RIDE dismount-refused} line, under the trace switch, after the listener's cancel has stood. */
    public void refused(Player him, Entity vehicle) {
        if (!ctx.mobTrace().getAsBoolean()) return;
        String summonId = ctx.summons().of(vehicle.getUniqueId()).map(SummonStore.Summon::summonId).orElse("-");
        ctx.log().info(SummonTrace.rideRefused(him.getUniqueId(), vehicle.getUniqueId(), summonId, Bukkit.getCurrentTick()));
    }

    /**
     * K1 AND K6: THE SIX VALUES, read off the world at the dismount's event (before the server has changed anything: READ,
     * {@code Entity.removePassenger} raises it before it edits the passenger list). Static over the two entities, so the
     * read itself is executed by a test ({@code NoKnockOffWiringTest}).
     */
    static SummonRide.Leave leave(Player him, Entity vehicle, boolean canBeKnockedOff, boolean oursEnding) {
        return new SummonRide.Leave(canBeKnockedOff,
                him.isSneaking(),                                                                    // (a)
                !vehicle.isValid() || vehicle.isDead() || !vehicle.getPassengers().contains(him),   // (b)
                oursEnding,                                                                          // (c)
                him.isDead() || !him.isConnected(),                                                  // (d)
                him.getGameMode() == org.bukkit.GameMode.SPECTATOR);                                 // K3
    }

    /**
     * K1 (c) FOR THREE ACTIONS THAT DISMOUNT HIM AND CARRY ON (summon/a-no-knock-off; READ, the reads account R1): a
     * teleport ({@code PlayerTeleportEvent}, which covers his leaving the world), his mounting of another vehicle
     * ({@code EntityMountEvent}) and his entering a bed ({@code PlayerBedEnterEvent}). The server raises each event, then
     * calls {@code stopRiding}, then carries on whatever the dismount's answer, so a refused dismount would leave him
     * teleported, or on two vehicles, or asleep, while still listed on the wolf. So, at the event that stands (MONITOR),
     * OUR ride code ejects him first, marked with the reason ({@link #eject}); the server's own dismount then finds him
     * off. Only on a ride that cannot be knocked off: every other ride keeps today's behaviour. Nothing when he rides
     * nothing of ours, or when the vehicle he is mounting is the body he rides (our own mount, R3).
     */
    public void leaving(Player him, Entity newMount, SummonRide.Dismount reason) {
        Optional<SummonStore.Riding> r = ctx.summons().riding(him.getUniqueId());
        if (r.isEmpty()) return;
        Entity body = him.getVehicle();   // the body he sits on now; a ride the store holds for another body is not this
        if (body == null || !body.getUniqueId().equals(r.get().body()) || body.equals(newMount)) return;
        Optional<SummonStore.Summon> summon = ctx.summons().of(body.getUniqueId());
        if (summon.isEmpty()) return;
        Optional<SummonDefinition.Ride> ride = registry.get().find(summon.get().summonId()).flatMap(SummonDefinition::ride);
        if (ride.isEmpty() || ride.get().canBeKnockedOff()) return;
        eject(ctx, body, reason, summon.get().weaponId());
    }

    /** R5: at his quit his ride and its snapshot are dropped (his bodies are removed, and he ejected, just before). */
    public void quit(Player him) {
        ctx.summons().dismounted(him.getUniqueId());
    }

    // ------------------------------------------------------------------------------------------------ R8, R14

    /**
     * R8, THE STEP: a TRANSIENT modifier on the body's {@code STEP_HEIGHT} (the ridden-speed form: keyed, added once,
     * never saved), sized so the attribute reads {@code ride.step_height} while he rides. CC'S CALL: sized from the
     * attribute's value at the mount (alternative: its base value; the two differ only if another modifier is on it).
     */
    static void stepOn(LivingEntity body, SummonDefinition.Ride ride, Keys keys) {
        AttributeInstance step = body.getAttribute(Attribute.STEP_HEIGHT);
        if (step == null || step.getModifier(keys.rideStep) != null) return;
        step.addTransientModifier(new AttributeModifier(keys.rideStep, ride.stepHeight() - step.getValue(),
                AttributeModifier.Operation.ADD_NUMBER));
    }

    /** R8, R11: the step modifier off, at the dismount. */
    static void stepOff(LivingEntity body, Keys keys) {
        AttributeInstance step = body.getAttribute(Attribute.STEP_HEIGHT);
        if (step != null) step.removeModifier(keys.rideStep);
    }

    /** R14: "Press <his sneak key> to dismount", red, as the pickaxe's denied notice. SEAT PLACEHOLDER 2026-12-08. */
    static Component notice() {
        return Component.text().color(NamedTextColor.RED)
                .append(Component.text(NOTICE_BEFORE))
                .append(Component.keybind(NOTICE_KEY))
                .append(Component.text(NOTICE_AFTER))
                .build();
    }

    /** R14: at EVERY mount, the notice holds his action bar for {@code ride.notice_ticks}, and is sent at once. */
    private void notice(Player him, SummonDefinition.Ride ride, long now) {
        Component text = notice();
        ctx.notices().send(him, text, HOLD_REASON, now, ride.noticeTicks(), ctx.mobTrace().getAsBoolean());   // held, and sent at once
    }

    private static Vec3 vec(Location l) {
        return new Vec3(l.getX(), l.getY(), l.getZ());
    }
}
