package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.Vec3;

import java.util.Optional;
import java.util.UUID;

/**
 * A body arcing under gravity until it hits something. Extracted from CastExecutor so the
 * Projectile CAST and the throw_embers EFFECT share ONE flight loop, not two that drift.
 *
 * NOTE (corrected): that shared-loop claim is no longer true. throw_embers now throws real Bukkit
 * items and runs its own per-tick loop in EffectApplier.trackEmber, so this class has exactly one
 * caller -- CastExecutor.launch. The sentence above is kept because the extraction it describes is
 * still why this file exists; the reuse it promised simply went away.
 *
 * The caster rides as a {@link Caster}: an identity plus the stats frozen at cast time, never a live
 * handle. A projectile outlives the frame that threw it (and, with a fuse on impact, longer still),
 * so nothing here may hold an entity -- see EffectApplier. The frozen STATS are the load-bearing
 * half: this loop hands the Caster to the impact callback, and the callback resolves the payload on
 * the TARGET'S region, which on Folia is not the caster's. An effect that needed the caster's attack
 * damage there could not legally read the store; it reads the value this carried instead. That is
 * why the whole Caster is threaded rather than just the id -- the freeze is visible at the boundary
 * where the region hop actually happens, not buried in one call site's closure.
 *
 * MUST be launched on the thread owning the origin's region; each tick re-enters the region
 * owning the point it has flown to, exactly as a Ray walks chunk columns.
 */
public final class ProjectileFlight {

    private ProjectileFlight() {}

    /** What to do where a projectile lands. {@code target} is null on a wall or a clean miss. */
    @FunctionalInterface
    public interface Impact {
        void at(Combatant target, Vec3 point);

        /**
         * THE FLIGHT RAN OUT OF LIFETIME HAVING STRUCK NOTHING (2026-11-23, Airburst Flames: "Doesn't split if it hits
         * something first"): distinct from {@link #at} with a null target, which a BLOCK hit also produces. {@code point} is
         * the end of the last step and {@code velocity} the step that reached it. The default is what every flight did before
         * this hook existed: go off at the end, as a miss.
         */
        default void expired(Vec3 point, Vec3 velocity) {
            at(null, point);
        }
    }

    /**
     * What a projectile LOOKS like. Two independent presentation concerns, grouped so the flight's
     * parameter list does not grow one slot per visual idea: a per-tick {@code trail} visual id,
     * and an {@code item} material rendered as the bolt's BODY. Either may be null.
     *
     * <p>They are independent on purpose. A trail with no body is what the Flint Staff shipped as
     * one slice earlier; a body with no trail is a silent thrown rock.
     */
    public record Look(String trail, String item, String body, double scale) {

        /** Every look before the scaled body (Solar Flare, F9, 2026-11-27): unscaled. The tail is dropped, as below. */
        public Look(String trail, String item, String body) {
            this(trail, item, body, 0.0);
        }

        /**
         * <b>{@code item} AND {@code body} ARE TWO KINDS OF THE SAME SLOT AND CANNOT BOTH BE SET.</b>
         * One bolt has one body; a flight holding both would have to pick, and whichever it picked
         * would make the other field silently do nothing.
         *
         * <p>{@code trail} is NOT in that exclusion and is orthogonal to both -- a trail with no
         * body is what the Flint Staff shipped as one slice earlier.
         *
         * <p>Judged here as well as in the schema, and the split is the one {@code CastSpec.Homing}
         * already uses: the schema asks a question about a FILE, this asks whether the value means
         * anything, and a unit test reaches this one without a server.
         */
        public Look {
            if (item != null && body != null) {
                throw new IllegalArgumentException(
                        "a projectile has ONE body: item '" + item + "' and body '" + body
                                + "' are mutually exclusive");
            }
        }

        /** Neither -- a bare grenade, and both dev weapons. */
        public static final Look NONE = new Look(null, null, null);

        /**
         * A trail and an ITEM body, the shape every projectile in this repo had before the arrow
         * body existed. <b>The new field went on the END, which is the ladder's own rule</b>: each
         * convenience constructor drops the TAIL, never a middle field, so a reader counting
         * arguments never has to work out which one was omitted.
         */
        public Look(String trail, String item) {
            this(trail, item, null);
        }
    }

    /**
     * How a projectile CHASES. {@code lerp} is how far the flight turns toward its target each
     * tick; {@code activationBlocks} is how far from the SPAWN POINT it flies ballistically first;
     * {@code searchRadius} is how far it looks, re-chosen every tick.
     *
     * <p><b>THE FLIGHT'S OWN PARAMETER RECORD, EXACTLY AS {@link Look} IS</b> -- and for the same
     * reason. {@code core.combat} imports nothing from {@code core.ability} (measured: zero such
     * imports before this slice), so the flight takes its parameters in its own vocabulary and
     * {@code CastExecutor} maps {@code CastSpec.Homing} into it at the call site, the way it already
     * maps {@code trail} and {@code item} into a {@code Look}. The numbers live in one place --
     * the content -- and this is the shape they arrive in.
     *
     * <p><b>NULL means no chasing</b> -- the projectile that flies where it was aimed, which is
     * every bolt in this repo before the Dragon's Plume.
     *
     * <p><b>There is deliberately no {@code NONE} constant to pair with {@link Look#NONE}.</b> A
     * {@code Look} with two nulls is a real, usable value -- the flight asks it for a trail and
     * gets none. There is no such thing for a seek: every field would have to be a lie, and a
     * {@code NONE} that is itself null is a constant nobody can call a method on. <b>Two ways to
     * say "no homing" is one more than the code can keep straight</b>, so there is one.
     */
    public record Seek(double lerp, double activationBlocks, double searchRadius) {}

    /**
     * Throw it. {@code velocity} is the full first-tick step (direction * speed, plus any
     * launch lift); {@code gravity} is subtracted from the vertical each tick. {@code look}
     * carries the optional trail and body; {@link Look#NONE} for a projectile that shows nothing.
     * {@code seek} carries the chase, or NULL for a bolt that flies where it was aimed.
     *
     * <p>{@code origin} was already a parameter and now does a second job: it is the SPAWN POINT
     * the activation distance is measured from, threaded down the recursion so every tick can ask
     * how far the bolt has come from where it started. That is a straight-line distance, not a path
     * length -- a bolt that curves has travelled further than it has got.
     */
    public static void launch(CombatWorld world, Caster caster, Vec3 origin, Vec3 velocity,
                              double gravity, int maxLifetimeTicks, Look look, Seek seek,
                              Impact onImpact) {
        launch(world, caster, origin, velocity, gravity, maxLifetimeTicks, look, seek, () -> true, onImpact);
    }

    /**
     * As above, and {@code live} is asked at the top of every step (Solar Flare, the seat's F8, 2026-11-27): false ends
     * the flight THERE, its body removed and no impact, so a run its caster's death, quit, world change, the server's
     * stop or a clean has ended takes its shots in flight with it (at most one tick later). Every other flight passes
     * {@code () -> true} and is unchanged.
     */
    public static void launch(CombatWorld world, Caster caster, Vec3 origin, Vec3 velocity,
                              double gravity, int maxLifetimeTicks, Look look, Seek seek,
                              java.util.function.BooleanSupplier live, Impact onImpact) {
        launch(world, caster, io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, origin, velocity, gravity,
                maxLifetimeTicks, look, seek, live, onImpact);
    }

    /**
     * As above, flown for an explicit ATTACKER SIDE (the Blaze Lantern brief's M5, the seat's addendum 1, 2026-12-01): a
     * SUMMON's bolt. The side is what the trace passes to {@link CombatWorld#castRay} (so it passes through a body the one
     * table refuses to that side: a player or a summon, to a summon) and what the struck body is admitted by. Every launch
     * before this overload flies as {@link io.github.butterflysmp.rpg.core.mob.MobHostility#ENGINE_ATTACKER}, unchanged.
     * The homing search ({@code seek}) still asks as the engine's attacker; no summon bolt seeks.
     */
    public static void launch(CombatWorld world, Caster caster, io.github.butterflysmp.rpg.core.mob.MobHostility.Side attacker,
                              Vec3 origin, Vec3 velocity, double gravity, int maxLifetimeTicks, Look look, Seek seek,
                              java.util.function.BooleanSupplier live, Impact onImpact) {
        launch(world, caster, attacker, origin, velocity, gravity, NO_DRAG, maxLifetimeTicks, look, seek, live, onImpact);
    }

    /**
     * NO DRAG: the velocity is never scaled, so every projectile that authors none flies exactly as it did before drag
     * existed (the Ranger rework's N4, 2026-12-05). Not 1.0 multiplied in: the scaling is SKIPPED.
     */
    public static final double NO_DRAG = 0.0;

    /** A plain weapon shot with an authored drag: the bow engine's and the crossbow's (N4). */
    public static void launch(CombatWorld world, Caster caster, Vec3 origin, Vec3 velocity, double gravity, double drag,
                              int maxLifetimeTicks, Look look, Seek seek, Impact onImpact) {
        launch(world, caster, io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, origin, velocity, gravity,
                drag, maxLifetimeTicks, look, seek, () -> true, onImpact);
    }

    /**
     * A PIERCING weapon shot (the seat's P2, 2026-12-12; Ben: "Pierces 1/2/3 times"): the plain shot with drag above,
     * whose bolt may strike {@code pierces} MORE bodies after its first. Fixed here, at the shot. {@code pierces} 0 is
     * the plain shot exactly: the same private launch, with no {@link Pierce} at all, so {@link #step} takes its old
     * branch (P8).
     */
    public static void launch(CombatWorld world, Caster caster, Vec3 origin, Vec3 velocity, double gravity, double drag,
                              int maxLifetimeTicks, Look look, Seek seek, int pierces, Impact onImpact) {
        if (pierces < 0) throw new IllegalArgumentException("a bolt's pierces must be 0 or more, was " + pierces);
        launch(world, caster, io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, origin, velocity, gravity,
                drag, maxLifetimeTicks, look, seek, () -> true, pierces == 0 ? null : new Pierce(pierces, caster.id()),
                onImpact);
    }

    /**
     * ONE PIERCING BOLT'S OWN STATE (P2, P3, P6). Mutable, and owned by ONE flight: each step is scheduled by the one
     * before it, so no two threads hold it at once. {@code remaining} is spent one per body struck after the first;
     * {@code ignored} is every body the bolt has struck or passed (P3: never struck twice; P6: an ally passed for the
     * whole flight), and the caster, whom {@link CombatWorld#castRay} already ignores by id.
     */
    static final class Pierce {
        private int remaining;
        private final java.util.Set<UUID> ignored = new java.util.HashSet<>();

        Pierce(int pierces, UUID casterId) {
            this.remaining = pierces;
            ignored.add(casterId);
        }
    }

    /**
     * THE FLIGHT WITH DRAG (N4). {@code drag} is the per-tick velocity multiplier vanilla names its arrow's AIR DRAG (READ,
     * javap, the 26.3 server jar: {@code AbstractArrow.getAirDrag} is {@code ldc_w 0.99f; freturn}), applied as
     * {@code AbstractArrow.tick} applies it: the move first ({@code stepMoveAndHit}, {@code setPos} at 585-598), then
     * {@code applyInertia(getAirDrag())} (614-617), then {@code applyGravity} (632). {@link #NO_DRAG} skips it.
     */
    public static void launch(CombatWorld world, Caster caster, io.github.butterflysmp.rpg.core.mob.MobHostility.Side attacker,
                              Vec3 origin, Vec3 velocity, double gravity, double drag, int maxLifetimeTicks, Look look,
                              Seek seek, java.util.function.BooleanSupplier live, Impact onImpact) {
        launch(world, caster, attacker, origin, velocity, gravity, drag, maxLifetimeTicks, look, seek, live, null,
                onImpact);
    }

    /** Every launch above, with its {@link Pierce}: null for every bolt but a piercing one. */
    private static void launch(CombatWorld world, Caster caster, io.github.butterflysmp.rpg.core.mob.MobHostility.Side attacker,
                               Vec3 origin, Vec3 velocity, double gravity, double drag, int maxLifetimeTicks, Look look,
                               Seek seek, java.util.function.BooleanSupplier live, Pierce pierce, Impact onImpact) {
        // THE BODY IS SPAWNED ON THE LAUNCH FRAME, AT THE AIM ORIGIN -- which for a weapon is the
        // caster's eye, the very position step() below REFUSES to draw the trail at.
        //
        // That asymmetry is deliberate and the two comments point at each other, because it reads
        // as an inconsistency and the obvious "tidy" is to align them:
        //
        //   a PARTICLE at the eye is a flash inside your own camera;
        //   a rendered BODY at the eye is the bolt leaving the staff.
        //
        // The old repo dropped its flint item immediately, at the eye. A bolt that pops into
        // existence one tick downrange is a different weapon.
        //
        // NOT TRUE OF EVERY BODY KIND, AND THE EXCEPTION IS THE CLIENT'S, NOT OURS: a FIREBALL body
        // (LEGACY-B) is spawned here too, but vanilla's Fireball.shouldRenderAtSqrDistance hides it
        // for its first two ticks within 3.5 blocks of the camera, so it appears a few blocks out.
        // Read from the jar (PLAN-legacy-b.md 2.2), inferred for the client; gate row LB3 reads it. Same distinction EffectApplier's
        // trackEmber relies on when it draws inline on its own launch frame: its particle sits on a
        // body that is already there.
        //
        // Legal here: we are on the region owning `origin`, which is where the entity is created.
        //
        // THREE STATES, WRITTEN AS THREE BRANCHES, AND THE SHAPE IS THE POINT.
        //
        // This was `look.item() == null ? null : spawnMarker(...)` -- a ternary in which ONE null
        // check carried the whole decision. Growing a second body kind onto that shape means the
        // null check silently keeps meaning "item body", and the arrow body arrives as an `else`
        // nobody can see. So the gate is an if/else-if/else with a named local: adding a fourth
        // body kind is a compile-time-visible edit to a list, not a re-reading of a ternary.
        //
        // The arrow body is asked for FIRST because it is the narrower case; the ORDER cannot
        // matter, because Look's own constructor refuses a value with both set. That invariant is
        // what lets this read as a dispatch rather than as a precedence rule.
        final UUID markerId;
        if (look.body() != null) {
            // THE LAUNCH VELOCITY GOES IN AT CREATION, WHICH IS THE OPPOSITE OF THE ITEM PATH.
            // An arrow points along its own velocity; spawned still it has no direction to take on
            // its first frame and snaps into line a tick later. See CombatWorld.spawnBoltMarker.
            // The body id goes through as authored; the adapter knows an arrow from a fireball.
            markerId = world.spawnBoltMarker(origin, velocity, maxLifetimeTicks, look.body());
        } else if (look.item() != null && look.scale() > 0) {
            // THE SCALED BODY (F9): a display entity carrying the item at the look's scale, placed each tick by the
            // same driveMarker (the adapter eases a display there; it moves an item by velocity).
            markerId = world.spawnDisplayMarker(origin, look.item(), look.scale(), maxLifetimeTicks);
        } else if (look.item() != null) {
            markerId = world.spawnMarker(origin, look.item(), maxLifetimeTicks);
        } else {
            markerId = null;
        }
        step(world, caster, attacker, origin, origin, velocity, gravity, drag, maxLifetimeTicks, 0, look, seek,
                markerId, live, pierce, onImpact);
    }

    /**
     * One tick of flight. Trace the segment actually travelled rather than sampling the
     * endpoint, or a fast projectile tunnels through a target thinner than its per-tick step.
     * The first step runs inline on the launch frame, exactly as before the extraction.
     */
    private static void step(CombatWorld world, Caster caster,
                             io.github.butterflysmp.rpg.core.mob.MobHostility.Side attacker, Vec3 spawn, Vec3 position,
                             Vec3 velocity, double gravity, double drag, int maxLifetimeTicks, int elapsed,
                             Look look, Seek seek, UUID markerId, java.util.function.BooleanSupplier live,
                             Pierce pierce, Impact onImpact) {
        // ENDED FROM OUTSIDE (F8): no trail, no trace, no impact; the body goes. See the six-argument launch's javadoc.
        if (!live.getAsBoolean()) {
            resolve(world, markerId);
            return;
        }
        // NOT on the launch frame. On elapsed == 0 the position IS the aim's origin, which for a
        // weapon is the caster's EYE -- so drawing here puts the first puff of flame inside the
        // shooter's own camera. The old repo never did: its tracker was runTaskTimer(plugin, 1L,
        // 1L), first draw one tick AFTER launch, at a position the bolt had already moved to.
        //
        // THE BODY DOES THE OPPOSITE, ON PURPOSE -- see launch(). A particle at the eye is a flash
        // in your camera; a body at the eye is the bolt leaving the staff. Do not "tidy" these two
        // into agreement; aligning them reintroduces one defect or the other.
        //
        // A per-tick COUNT assertion cannot see this defect -- the count is the same either way --
        // so the test that guards it asserts the first presented POSITION instead.
        //
        // This does NOT generalise to EffectApplier.trackEmber, which draws inline on its launch
        // frame and should keep doing so: throw_embers spawns a real item AT the origin, so its
        // frame-0 particle sits on a visible body rather than in a face.
        //
        // present() is safe here where driveMarker below is not, and the difference is not arbitrary:
        // the adapter hops present() onto the region owning `position` itself. An ENTITY write
        // cannot be hopped that way -- it has to happen where the entity is, and only we know that.
        if (look.trail() != null && elapsed > 0) world.present(position, look.trail());

        Vec3 next = position.add(velocity);

        // A PIERCING BOLT (P2 to P7) resolves its segment on its own branch, and goes on to the drive below only when the
        // segment did not end it. Every other bolt never enters it: pierce is null, and what follows is the old step.
        if (pierce != null) {
            if (pierceSegment(world, caster, attacker, position, next, seek, markerId, pierce, onImpact)) return;
        } else {
        Optional<RayHit> hit = world.castRay(position, next, caster.id(), attacker);
        if (hit.isPresent()) {
            resolve(world, markerId);
            // THE ONE TABLE: a summon never reaches here (Q3: castRay passes through it). What this reads is
            // PvpPath.PROJECTILE, for PLAYER -> PLAYER: if Ben rules it spared, the shot ends on him, untargeted.
            // A SUMMON's bolt (the attacker overload) is admitted by its own row: a mob, passive or not.
            Combatant body = hit.get().combatant();
            boolean admitted = body == null || io.github.butterflysmp.rpg.core.mob.MobHostility.harms(attacker,
                    body.state().side(), false, body.state().passive(), world.allegiance().allied(caster.id(), body.id()), world.friendship().friends(caster.id(), body.id()), io.github.butterflysmp.rpg.core.mob.MobHostility.PvpPath.PROJECTILE);
            // H3's trace (2026-11-29): one line on every HOMING hit, read off the struck body's snapshot (captured by
            // castRay on this tick). hitY is the RayHit's point: where this tick's segment ENTERS the body's box (READ,
            // PaperCombatWorld.castRay: RayTraceResult.getHitPosition, RAY_SIZE 0). Under mobtrace only (traceNamed).
            if (seek != null && admitted && body != null) {
                CombatantSnapshot s = body.state();
                double hitY = hit.get().point().y();
                world.traceNamed(caster.id(), body.id(), (shooter, victim, tick) -> homingHitLine(shooter, victim,
                        s.bodyAimPoint().y(), s.position().y(), s.bodyHeight(), hitY, tick));
            }
            onImpact.at(admitted ? body : null, hit.get().point());
            return;
        }
        }

        int nextElapsed = elapsed + 1;
        if (nextElapsed >= maxLifetimeTicks) {
            // The fuse ran out mid-air. It still lands -- a projectile that quietly vanishes
            // because it hit nothing would be a bug, not a miss.
            resolve(world, markerId);
            onImpact.expired(next, velocity);   // the default is at(null, next), as before
            return;
        }

        // THE MARKER IS DRIVEN HERE, AT THE END OF THE STEP -- NOT AT THE TOP BESIDE THE TRAIL.
        //
        // This step was scheduled by the previous one at ITS `next`, which is our `position`, so we
        // are on region(position) -- and region(position) is where the marker actually IS. Driving
        // it at the top of the NEXT step would touch an entity in region(position) from
        // region(next)'s thread: you would own the destination while Folia requires you to own the
        // source. Setting a velocity is an entity write like any other, so the rule is unchanged
        // from when this line repositioned the marker instead.
        //
        // The adapter's removeMarker and markerLocation do no region hop of their own -- they are
        // getEntity(uuid) and then touch it -- so this contract is the caller's to keep.
        //
        // On Paper every region is one thread, so getting this wrong would pass every boot row and
        // fail only on Folia -- green rather than merely unverified.
        //
        // WHY A VELOCITY AND NOT A POSITION. Repositioning was verified to work server-side and
        // verified NOT to reach the client: the entity was where we put it, 23 times out of 23, and
        // a player watching a near-stationary bolt at 20 blocks saw nothing there. Driving hands the
        // motion to the platform's own mover -- the path every thrown item already uses, and the
        // only one observed to render.
        //
        // `velocity` is exactly one tick's displacement, already carrying this ability's gravity
        // (see nextVelocity below), and the adapter suppresses the platform's own gravity so the two
        // cannot both apply. That is what makes the driven body land ON the computed path rather
        // than near it.
        if (markerId != null) world.driveMarker(markerId, velocity);

        // THE STEER GOES HERE, INTO nextVelocity, AND NEVER INTO `velocity`. THIS IS THE WHOLE
        // TRAP AND IT IS INVISIBLE ONCE WRITTEN WRONG.
        //
        // `velocity` is the displacement ALREADY TRAVELLED this tick. Three things read it and they
        // must agree: `next` is position + velocity, castRay traced exactly that segment, and
        // driveMarker one line above handed the platform's mover the same vector -- which is what
        // makes "the driven body land ON the computed path rather than near it" true.
        //
        // STEER `velocity` AND THE BODY RENDERS ON A PATH THE RAY NEVER TRACED. The hit is computed
        // along one line and drawn along another, and on a fast bolt nobody can see which of the two
        // was wrong. A COUNT cannot see it either -- the same number of drives, the same number of
        // rays -- which is why the guard against it compares the DRIVEN VECTOR to the segment
        // between consecutive ray origins, in ProjectileHomingTest.
        //
        // So the steer belongs exactly where gravity already lives: in the velocity handed to the
        // NEXT tick, computed after everything that reads this one.
        //
        // GRAVITY FIRST, THEN THE STEER, AND THE ORDER IS A DECISION.
        //
        //   this order    the bolt is re-aimed AFTER falling, so a chasing bolt points AT its
        //                 target and does not shoot low.
        //   the other     the bolt is aimed, then gravity droops it every tick, so it chronically
        //                 undershoots a target it is looking straight at -- a homing arrow that
        //                 always lands at the feet.
        //
        // AND UNTIL H1 (2026-11-29) IT LANDED AT THE FEET ANYWAY, BY THE OTHER ROUTE: the order above was
        // right, and the point steered AT was the target's position(), which is its FEET. Ben: "They are
        // home to the feet of the target and it doesn't look good." The order was never the fix for that;
        // the aim point is (steer, below: bodyAimPoint).
        Vec3 nextVelocity = steer(world, caster, spawn, next,
                (drag > NO_DRAG ? velocity.scale(drag) : velocity).add(new Vec3(0, -gravity, 0)), seek);
        world.schedule(next, 1, () ->
                step(world, caster, attacker, spawn, next, nextVelocity, gravity, drag, maxLifetimeTicks, nextElapsed,
                        look, seek, markerId, live, pierce, onImpact));
    }

    /**
     * Turn the bolt toward something worth chasing, or hand back what it was already doing.
     *
     * <p><b>A TARGETLESS BOLT KEEPS ITS BALLISTIC BEHAVIOUR</b> -- operator's ruling,
     * {@code PLAN-dragons-plume.md} §3.3, and it is the common case because it is every shot that
     * misses. There is no "fly flat" branch here: the velocity comes back untouched, gravity has
     * already been applied to it by the caller, and the bolt falls like an arrow until something
     * appears to chase. Under the ruled {@code gravity 0.05} a flat stray lands about 22.5 blocks
     * out, which is what keeps the 300-block leash a reach for SEEKING rather than a licence for
     * stray bolts to cross the map.
     *
     * <h2>THE MAGNITUDE IS THE CURRENT ONE, NOT THE LAUNCH SPEED -- A DECISION, NOT A COPY</h2>
     *
     * <p>The inherited algorithm says <i>"renormalised to the ORIGINAL speed"</i>. That fights R12,
     * which rules that the arrow drops like a normal arrow: pinning the magnitude to the launch
     * speed every tick means <b>gravity could only ever bend the direction and never accelerate the
     * fall</b> -- a constant-speed thing that curves, which is not an arrow.
     *
     * <pre>
     * IMPLEMENTED   scale by velocity.length()  -- the speed the bolt actually has, gravity included
     * NOT TAKEN     scale by the launch speed   -- magnitude frozen for the whole flight
     * </pre>
     *
     * <p><b>This applies R12 rather than making a new ruling</b>, and the inherited constant is not
     * being followed off a cliff: a number tuned in another game must not silently decide whether
     * this weapon's arrows accelerate. <b>The alternative is written down so the choice can be
     * reversed with one line</b> if it reads wrong on a boot.
     *
     * <p>It does NOT run away, and the figure was CORRECTED after the slice landed -- the first
     * version quoted a closed form as though it described this loop.
     *
     * <pre>
     * closed form, g^2/(2s) per tick    0.0005 x 120  =  +0.06   +2.4% of launch speed
     * simulated, THIS loop              2.5 -> 2.6209 =  +0.12   +4.8% of launch speed
     * </pre>
     *
     * <p><b>The closed form is a LOWER BOUND that assumes the velocity is FULLY re-aimed each
     * tick.</b> This loop re-aims {@code lerp} of the way -- 65% -- so a residual vertical
     * component persists and the growth roughly doubles. Simulated at {@code lerp = 1.0} the loop
     * gives {@code +0.0593}, which is the closed form, confirming what the discrepancy is.
     * Counter-intuitively a WEAKER lerp grows faster still ({@code 0.35} gives {@code +0.26}),
     * because the residual survives longer.
     *
     * <p><b>The conclusion is unaffected, which is what the figure was there to establish:</b>
     * neither number runs away. It is corrected because <b>a closed form sitting above a worked
     * conclusion gets read as measured</b>, and this one was not a measurement of this code.
     *
     * <p>What the decision DOES preserve is real speed a bolt has built up in a long fall, which
     * the launch-speed form would throw away.
     */
    private static Vec3 steer(CombatWorld world, Caster caster, Vec3 spawn, Vec3 from,
                              Vec3 velocity, Seek seek) {
        if (seek == null) return velocity;                       // not a homing bolt at all

        // BALLISTIC UNTIL activationBlocks FROM THE SPAWN POINT. Straight-line, not path length.
        double activation = seek.activationBlocks();
        if (from.distanceSquared(spawn) < activation * activation) return velocity;

        Combatant target = nearestMob(world, caster, from, seek.searchRadius());
        if (target == null) return velocity;                     // nothing to chase: §3.3, it falls

        // H1: toward the BODY AIM POINT (the middle of the body), never its position (the feet). Only the DIRECTION
        // moves: which body is chosen is nearestMob's, still measured to the feet (H2).
        Vec3 toTarget = target.state().bodyAimPoint().subtract(from).normalize();
        if (toTarget.equals(Vec3.ZERO)) return velocity;         // sitting on top of it; no direction

        double speed = velocity.length();
        if (speed == 0) return velocity;                         // normalize() below would be ZERO
        Vec3 turned = velocity.normalize().scale(1 - seek.lerp())
                .add(toTarget.scale(seek.lerp()))
                .normalize();
        return turned.scale(speed);
    }

    /**
     * The nearest MOB within {@code radius} of the bolt, or null.
     *
     * <p><b>R2 IS MOBS ONLY, AND THE SKIP GATES THE ASSIGNMENT RATHER THAN FOLLOWING IT.</b> A
     * filter applied after {@code best} has already been taken is a filter that cannot see the
     * defect: with a player standing nearer than the mob it would still have been chosen and then
     * discarded, leaving the bolt chasing nothing while a mob stood in range. So the {@code
     * continue} comes BEFORE the distance comparison, and the test stages the player NEARER than
     * the mob and registers it FIRST, because a fixture where the wrong answer happens to lose on
     * distance proves nothing.
     *
     * <p>The skip itself is the form already in the tree three times --
     * {@code EffectApplier.applyToNearbyMobs}, {@code Ignite}, {@code SweptLine} -- read off the
     * FROZEN SNAPSHOT so a core test can reach it. No new port method: {@code combatantsNear}
     * already existed, and it is a SPHERE where the inherited constant described a box
     * (see {@code CastSpec.Homing}).
     *
     * <h2>A BOLT MUST BE ABLE TO SEE WHAT IT CHASES -- RULED, AND IT WAS AN OPEN QUESTION</h2>
     *
     * <p>This paragraph used to say sight was <b>unruled rather than excluded</b>, and that a bolt
     * would turn toward a mob through a wall and bury itself in the wall. <b>The question was put
     * and the answer is yes:</b> a mob the bolt cannot see is not a candidate. Behind a wall the
     * bolt <b>flies on ballistically</b> -- §3.3's targetless case, unchanged -- and <b>picks the
     * target up if it steps into view</b>, which costs nothing extra because the target is
     * re-chosen every tick anyway.
     *
     * <p><b>What it chose against:</b> chasing regardless of sight, which is what the inherited
     * algorithm did. That version is cheaper -- no trace at all -- and it produces a bolt that
     * commits to a mob it cannot reach and dies in the masonry between them.
     *
     * <h2>THE TRACE IS FROM THE BOLT, NOT FROM THE CASTER, AND THAT IS THE WHOLE DIFFERENCE</h2>
     *
     * <p>{@code CastExecutor}'s melee sweep traces from {@code aim.origin()} -- the shooter's eye --
     * because it picks its target <b>at the moment of the cast</b>, when the swinger is the one who
     * has to see. <b>A bolt is somewhere else entirely by tick 40, and it is the BOLT that has to
     * see the target.</b> Tracing from the eye would make a bolt refuse a mob it is twenty blocks
     * from and staring straight at, because a wall stands between that mob and the player who fired
     * it. So the origin here is {@code from}, the bolt's own position this tick.
     *
     * <h2>BLOCKS ONLY, INHERITED AND STATED RATHER THAN ABSORBED</h2>
     *
     * <p>{@link CombatWorld#lineOfSightClear} is block-only by its own contract: entities never
     * occlude. {@code CastExecutor} records the consequence for the sweep -- <i>"a mob behind
     * another mob is still fair game"</i> -- and <b>the same rule holds here, deliberately.</b> A
     * bolt that refused to chase the second zombie in a queue would be worse than one that does,
     * and the alternative is not reachable through this port anyway.
     *
     * <h2>AND THE CHECK GATES THE ASSIGNMENT, EXACTLY AS THE PLAYER SKIP DOES</h2>
     *
     * <p><b>The answer is the nearest VISIBLE mob, never the nearest-then-checked.</b> A sight test
     * applied after {@code best} was taken would let one mob behind a wall block the bolt from
     * chasing a perfectly visible one three blocks further out: the loop takes the invisible
     * nearest, discards it, and chases nothing while a valid target stands in range.
     *
     * <p>The ordering is {@code CastExecutor}'s: <b>the cheap distance bound first, the trace
     * second, the assignment last</b>. That is not only tidiness -- it means a trace runs ONLY for
     * a candidate that would otherwise win, so the per-tick cost is bounded by the number of
     * candidates and is usually well below it.
     */
    private static Combatant nearestMob(CombatWorld world, Caster caster, Vec3 from, double radius) {
        Combatant best = null;
        double bestDistanceSquared = Double.POSITIVE_INFINITY;
        for (Combatant candidate : world.combatantsNear(from, radius)) {
            if (candidate.id().equals(caster.id())) continue;
            if (!io.github.butterflysmp.rpg.core.mob.MobHostility.harms(io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, candidate.state().side(), false, candidate.state().passive(), world.allegiance().allied(caster.id(), candidate.id()), world.friendship().friends(caster.id(), candidate.id()),
                    io.github.butterflysmp.rpg.core.mob.MobHostility.PvpPath.HOMING_PICK)) continue;   // R2: the one table
            // A BODY THAT CANNOT BE HURT NOW IS PASSED OVER (update 7, 2026-12-21; Ben: "Homing weapons should not target
            // the mage while it is immortal", and "skip both": the dragon too). The fight's own damage gate answers, so
            // homing and the gate cannot disagree. Beside the hostility skip and BEFORE the distance bound, so a refused
            // body never shadows a valid one behind it. Re-asked every tick: a body that becomes refused is let go.
            if (world.hitRefusedNow(candidate.id())) continue;
            double distanceSquared = candidate.state().position().distanceSquared(from);
            if (distanceSquared >= bestDistanceSquared) continue;
            // FROM THE BOLT. Never from the caster -- see above. And BEFORE the assignment, so the
            // result is the nearest VISIBLE mob rather than the nearest one, checked.
            if (!world.lineOfSightClear(from, candidate.state().sightPoint())) continue;

            bestDistanceSquared = distanceSquared;
            best = candidate;
        }
        return best;
    }

    /**
     * H3's trace line, pinned by {@code HomingAimPointTest}: {@code HOMING hit shooter= victim= aimY= feetY= height=
     * hitY= tick=}. Heights to three places; a height the snapshot does not carry prints {@code NaN}.
     */
    public static String homingHitLine(String shooter, String victim, double aimY, double feetY, double height,
                                       double hitY, long tick) {
        return String.format(java.util.Locale.ROOT, "HOMING hit shooter=%s victim=%s aimY=%.3f feetY=%.3f height=%.3f hitY=%.3f tick=%d",
                shooter, victim, aimY, feetY, height, hitY, tick);
    }

    /** Where a fused chunk went off, and why ({@code fuse} or {@code touch}). */
    @FunctionalInterface
    public interface Detonation {
        void at(Vec3 point, String cause);
    }

    /**
     * THROW A FUSED CHUNK (the seat's F1 and F2, 2026-11-26, the Blast Fungus). Its decisions are {@link FuseRules}'
     * table, asked once a step; its life is {@link FusedChunks}', which is the only way it goes off: the step takes it out
     * of the store first, so a chunk removed meanwhile (his quit, the selftest's clear) never goes off, and one that has
     * gone off is never removed again.
     *
     * <p><b>WHAT CHANGED FROM AN ORDINARY FLIGHT (READ, {@link #step}):</b> an ordinary flight that meets a block resolves
     * there and removes its body. A fused one comes to REST at the point it met the block: the body is driven by the
     * remaining displacement on that tick (the witnessed mechanism, a velocity, never a reposition: see {@link #resolve})
     * and then driven by a ZERO step every resting tick, so it stays where the flight put it; the platform's own gravity
     * is already off on a marker ({@code spawnMarker}). It goes off at the FLIGHT'S point, never the body's: a body pushed
     * by water, a piston or an explosion moves the look only, as for every flight ({@code castRay} owns resolution).
     *
     * <p>{@code velocity} is the first step (direction x speed); {@code gravity} is taken off the vertical each flying
     * tick. The body is an ITEM ({@code look.item()}) or none ({@code CastSpec.Projectile} refuses a {@code body:}), and
     * its armed despawn is the fuse ({@code spawnMarker}'s expected lifetime): the backstop.
     *
     * @return the chunk's id in the store
     */
    public static long launchFused(CombatWorld world, Caster caster, Vec3 origin, Vec3 velocity, double gravity,
                                   int fuseTicks, Look look, Detonation onDetonate) {
        if (fuseTicks < 1) throw new IllegalArgumentException("a fuse is 1 tick or more, was " + fuseTicks);
        UUID markerId = look.item() == null ? null : world.spawnMarker(origin, look.item(), fuseTicks);
        long id = world.fusedChunks().add(caster.id(), markerId, origin);
        if (markerId != null) world.claimFusedBody(markerId);   // AFTER the store owns it (the orb's order)
        world.traceFused(caster.id(), id, "throw", origin, null);
        stepFused(world, caster, id, markerId, origin, velocity, gravity, fuseTicks, 0, FuseRules.Phase.FLYING, look,
                onDetonate);
        return id;
    }

    private static void stepFused(CombatWorld world, Caster caster, long id, UUID markerId, Vec3 position, Vec3 velocity,
                                  double gravity, int fuseTicks, int elapsed, FuseRules.Phase phase, Look look,
                                  Detonation onDetonate) {
        // A REMOVAL TOOK IT (quit, death, world change, stop, the selftest's clear): it never goes off, and the removal
        // already discarded the body. Nothing more is scheduled.
        if (!world.fusedChunks().live(id)) return;
        if (phase == FuseRules.Phase.FLYING && look.trail() != null && elapsed > 0) world.present(position, look.trail());

        FuseRules.Touch touch = FuseRules.Touch.NOTHING;
        Vec3 met = null;
        if (FuseRules.traces(phase, elapsed, fuseTicks)) {
            Optional<RayHit> hit = world.castRay(position, position.add(velocity), caster.id(),
                    io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER);
            if (hit.isPresent()) {
                Combatant body = hit.get().combatant();
                if (body == null) {
                    touch = FuseRules.Touch.BLOCK;
                    met = hit.get().point();
                } else if (io.github.butterflysmp.rpg.core.mob.MobHostility.harms(
                        io.github.butterflysmp.rpg.core.mob.MobHostility.ENGINE_ATTACKER, body.state().side(), false, body.state().passive(), world.allegiance().allied(caster.id(), body.id()), world.friendship().friends(caster.id(), body.id()),
                        io.github.butterflysmp.rpg.core.mob.MobHostility.PvpPath.FUSED_BURST)) {
                    touch = FuseRules.Touch.MOB;
                    met = hit.get().point();
                }
                // A body the table spares (another player) is no touch: the chunk flies on through it (FuseRules).
            }
        }

        switch (FuseRules.decide(phase, elapsed, fuseTicks, touch)) {
            case DETONATE_FUSE -> detonateFused(world, id, markerId, position, "fuse", onDetonate);
            case DETONATE_TOUCH -> detonateFused(world, id, markerId, met, "touch", onDetonate);
            case REST -> {
                // The body sits at this step's start; one drive by the remaining displacement carries it to the rest point.
                if (markerId != null) world.driveMarker(markerId, met.subtract(position));
                world.fusedChunks().moved(id, met, true);
                world.traceFused(caster.id(), id, "rest", met, null);
                Vec3 rest = met;
                world.schedule(rest, 1, () -> stepFused(world, caster, id, markerId, rest, Vec3.ZERO, gravity, fuseTicks,
                        elapsed + 1, FuseRules.Phase.RESTING, look, onDetonate));
            }
            case STAY -> {
                if (markerId != null) world.driveMarker(markerId, Vec3.ZERO);   // held still: no drift between ticks
                world.schedule(position, 1, () -> stepFused(world, caster, id, markerId, position, Vec3.ZERO, gravity,
                        fuseTicks, elapsed + 1, FuseRules.Phase.RESTING, look, onDetonate));
            }
            case FLY_ON -> {
                Vec3 next = position.add(velocity);
                if (markerId != null) world.driveMarker(markerId, velocity);
                world.fusedChunks().moved(id, next, false);
                Vec3 nextVelocity = velocity.add(new Vec3(0, -gravity, 0));
                world.schedule(next, 1, () -> stepFused(world, caster, id, markerId, next, nextVelocity, gravity,
                        fuseTicks, elapsed + 1, FuseRules.Phase.FLYING, look, onDetonate));
            }
        }
    }

    /** EXACTLY ONCE: only the caller that takes the chunk out of the store sets it off. */
    private static void detonateFused(CombatWorld world, long id, UUID markerId, Vec3 at, String cause,
                                      Detonation onDetonate) {
        Optional<FusedChunks.Chunk> taken = world.fusedChunks().take(id);
        if (taken.isEmpty()) return;
        resolve(world, markerId);
        world.traceFused(taken.get().owner(), id, "detonate", at, cause);
        onDetonate.at(at, cause);
    }

    /**
     * Retire the body when the bolt resolves.
     *
     * <p><b>IT IS NOT REPOSITIONED TO THE IMPACT POINT FIRST, AND THAT ABSENCE IS A DECISION.</b>
     * Do not read it as an oversight and "fix" it back.
     *
     * <p>There IS a gap. The impact resolves at {@code hit.point()}, somewhere along the segment
     * just traced, while the body sits at the segment's START -- so the flint vanishes between 0
     * and one full step short of the burst, which at the staff's speed 1.4 means a mean of about
     * 0.7 blocks. The old repo had no such gap, because its hit was found within 0.7 blocks of the
     * item's own location and the two coincided by construction.
     *
     * <p>An earlier version closed it with a reposition immediately before the removal. That
     * version <b>compiled, read well, carried an accurate javadoc, and did nothing a player could
     * see</b>: repositioning is verified to move the entity server-side and verified not to reach
     * the client's entity tracker. Keeping it would have left an inert call in the code with a
     * convincing comment attached, which is worse than the gap it pretended to close.
     *
     * <p>So the gap is RECORDED rather than fixed -- measured at the boot, written down in
     * {@code NEXT.md}. If it reads badly, the candidate that stays inside the witnessed mechanism is
     * to drive the marker by {@code (impact - position)} on the resolving tick and delay the removal
     * one tick so the platform's mover actually carries it there. That is sized and deliberately not
     * adopted: it reintroduces a scheduled removal that can fail to run, and it would be the SECOND
     * attempt at closing this gap. It gets a witness before it gets believed.
     *
     * <p>Removing without repositioning also closed a race by deletion. The reposition was
     * asynchronous, and its callback was observed completing AFTER this removal had run -- six
     * refusals in one session, every one of them the last move of a flight. With no reposition there
     * is no in-flight callback to lose to.
     *
     * <p>Called while still on the region owning the marker, so the write is legal.
     */
    /**
     * ONE TICK'S SEGMENT OF A PIERCING BOLT (the seat's P2 to P7, 2026-12-12). True when the flight ENDED on it.
     *
     * <p>The segment is asked again and again, nearest first ({@link CombatWorld#castRay} with every body already struck
     * or passed ignored), until it is clear (false: the bolt flies on, its velocity, gravity, drag and lifetime untouched,
     * because the caller's step goes on exactly as for a bolt that met nothing) or something ends it:
     * <ul>
     *   <li>P4: a BLOCK ends it, always, as today: the body goes, then the impact at no target.</li>
     *   <li>P6: a body the table will not let it harm (an ally, a spared player) is PASSED: added to the ignored set for
     *       the whole flight, nothing dealt, no pierce spent. Today's bolt ends on him; a piercing one never does.</li>
     *   <li>P2: a body it may harm takes the impact exactly as a first body does (the one {@link Caster}, frozen at the
     *       shot: one crit, the same numbers), and is never struck again (P3). With a pierce left one is spent and the
     *       loop goes on; with none the body goes FIRST and then the impact, today's order, and the flight ends.</li>
     * </ul>
     * <p>P5 needs nothing here: the dead, a down player's copy, the shooter and a refused summon are never returned by
     * {@link CombatWorld#castRay} at all, so they cost nothing. P9: the body is removed only where the flight ends.
     */
    private static boolean pierceSegment(CombatWorld world, Caster caster,
                                         io.github.butterflysmp.rpg.core.mob.MobHostility.Side attacker, Vec3 position,
                                         Vec3 next, Seek seek, UUID markerId, Pierce pierce, Impact onImpact) {
        while (true) {
            Optional<RayHit> hit = world.castRay(position, next, pierce.ignored, attacker);
            if (hit.isEmpty()) return false;
            Combatant body = hit.get().combatant();
            if (body == null) {
                resolve(world, markerId);
                onImpact.at(null, hit.get().point());
                return true;
            }
            boolean admitted = io.github.butterflysmp.rpg.core.mob.MobHostility.harms(attacker, body.state().side(), false,
                    body.state().passive(), world.allegiance().allied(caster.id(), body.id()), world.friendship().friends(caster.id(), body.id()),
                    io.github.butterflysmp.rpg.core.mob.MobHostility.PvpPath.PROJECTILE);
            pierce.ignored.add(body.id());
            if (!admitted) continue;
            if (seek != null) {
                CombatantSnapshot s = body.state();
                double hitY = hit.get().point().y();
                world.traceNamed(caster.id(), body.id(), (shooter, victim, tick) -> homingHitLine(shooter, victim,
                        s.bodyAimPoint().y(), s.position().y(), s.bodyHeight(), hitY, tick));
            }
            if (pierce.remaining == 0) {
                resolve(world, markerId);
                onImpact.at(body, hit.get().point());
                return true;
            }
            pierce.remaining--;
            onImpact.at(body, hit.get().point());
        }
    }

    private static void resolve(CombatWorld world, UUID markerId) {
        if (markerId == null) return;
        world.removeMarker(markerId);
    }
}
