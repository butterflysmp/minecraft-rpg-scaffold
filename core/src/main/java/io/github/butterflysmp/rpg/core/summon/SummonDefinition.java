package io.github.butterflysmp.rpg.core.summon;

import java.util.OptionalDouble;

/**
 * ONE SUMMON, AS DECLARED IN {@code content/summons/<id>.yml} (D2, the seat's 3a, 2026-11-24). No summon id or weapon id
 * is named in Java; a weapon names its summon by a {@code type: summon} cast.
 *
 * <p><b>NO ELEMENT HERE (the seat's E1, 2026-11-24):</b> a summon's hit is in the WEAPON's element (D3), so the file
 * does not carry one and the loader refuses the key, so nobody authors it twice.
 *
 * <p><b>A SUMMON DECLARES ITS KIND (the Blaze Lantern brief's M2, the seat, 2026-12-01).</b> {@link Guard} is the wolf's
 * kind and the default (a file with no {@code kind:} key is a guard, as every summon file was before); {@link Sentry} is
 * the Blaze's. Each kind carries its OWN required numbers, none defaulted here, and the loader refuses a key of the other
 * kind. The guard's numbers are still read off this record by {@code guardRadius()} and its siblings, so
 * {@link SummonGuard} reads exactly what it read before; asking a sentry for one is a wiring defect and throws.
 *
 * <p>The guard's numbers, and whose they are: {@code health} and {@code damage} are the AUTHORED values, scaled by the
 * weapon's gear score at the cast (D3). {@code guardRadius} 8 and {@code triggerRadius} 30 are BEN's (D4);
 * {@code giveUpRange} 72 is BEN's (2026-11-26, the seat's G3: measured from the OWNER to the target; it replaced the 32 the
 * file called {@code chase_limit}). {@code teleportBack} (48), {@code attackCadenceTicks} (20) and
 * {@code damagedWindowTicks} (how long "a mob that damaged him" stays a reason to attack it) are SEAT PLACEHOLDERS, OPEN
 * FOR BEN; each is required in the file, with no default, so none is invented here.
 *
 * <p>{@code scale} is optional for any kind (the brief's M2): absent leaves the body's size as vanilla made it.
 *
 * <p>{@code silent} is optional for any kind (the seat's ruling on R2's STOP, 2026-12-18): true, the body is spawned with
 * {@code setSilent(true)}, so its ambient, hurt and death sounds never play (READ in {@code SummonService.spawn}'s
 * javadoc). Absent is false, so the wolf, the blaze and the golem are spawned exactly as before.
 *
 * <p>(A {@code record} is a small immutable class: Java writes its constructor and getters from the list. The block
 * after the header is the "compact constructor", which runs first and refuses a bad value. A {@code sealed interface}
 * lists every class allowed to implement it, so a {@code switch} over it is known to be complete.)
 */
public record SummonDefinition(String id, String entity, String name, double health, double damage,
                               OptionalDouble scale, Kind kind, boolean silent) {

    /**
     * Every summon before R2 (2026-12-18): not silent. (A record may declare extra constructors; each hands every field to
     * the main one with {@code this(...)}.)
     */
    public SummonDefinition(String id, String entity, String name, double health, double damage, OptionalDouble scale,
                            Kind kind) {
        this(id, entity, name, health, damage, scale, kind, false);
    }

    /** What a summon DOES: the wolf's guard, the Blaze's sentry, the golem's vanguard, or the Voidren Eye's watcher. */
    public sealed interface Kind permits Guard, Sentry, Vanguard, Watcher, Hive {}

    /**
     * THE HIVE (the Beehive, the seat's brief of 2026-12-22, H1 to H9; Ben: "It drops a stationary bee hive that lasts for
     * 30s ... The bee hive had health and attracts enemies"). A body that NEVER MOVES, stands for {@code lifeTicks} and then
     * ends ({@link SummonRemoval#EXPIRED}), and turns ordinary hostile mobs near it on itself ({@link SummonHive#lures}).
     * It deals no damage of its own: its file authors none, and its {@code damage} is 0. NAME THE QUANTITY, each:
     *
     * @param lifeTicks       TICKS from the cast to its end (BEN: "lasts for 30s", 600)
     * @param lureRadius      BLOCKS from the hive within which a mob is turned on it (SEAT PLACEHOLDER 2026-12-22: Levitate's 24)
     * @param lurePeriodTicks TICKS between two lure passes, the first at the cast (SEAT PLACEHOLDER 2026-12-22: Levitate's 10)
     * @param groundDrop      BLOCKS: dropped in the air, it stands on the first ground at most this far below his feet,
     *                        else where he is (SEAT PLACEHOLDER 2026-12-22: Levitate's {@code ground_drop}, 8)
     * @param lookBlock       a BLOCK id: what a player sees standing there, a block display (SEAT PLACEHOLDER 2026-12-22: bee_nest)
     * @param bees            what it produces while it stands (u7/be-bees, 2026-12-22); empty: none
     */
    public record Hive(int lifeTicks, double lureRadius, int lurePeriodTicks, double groundDrop, String lookBlock,
                       java.util.Optional<Bees> bees) implements Kind {

        /** A hive that produces nothing (the hive of u7/bd-beehive, and a test's). */
        public Hive(int lifeTicks, double lureRadius, int lurePeriodTicks, double groundDrop, String lookBlock) {
            this(lifeTicks, lureRadius, lurePeriodTicks, groundDrop, lookBlock, java.util.Optional.empty());
        }

        public Hive {
            if (bees == null) throw new IllegalArgumentException("a hive's bees must be present or empty, not null");
            if (lifeTicks < 1) throw new IllegalArgumentException("life_ticks must be at least 1, was " + lifeTicks);
            positiveKey("lure_radius", lureRadius);
            if (lurePeriodTicks < 1) {
                throw new IllegalArgumentException("lure_period_ticks must be at least 1, was " + lurePeriodTicks);
            }
            if (!(groundDrop >= 0 && Double.isFinite(groundDrop))) {
                throw new IllegalArgumentException("ground_drop must be 0 or more, was " + groundDrop);
            }
            named("look_block", lookBlock);
        }
    }

    /**
     * THE HIVE'S BEES (u7/be-bees, the seat's brief of 2026-12-22, B1 to B9). Ben: "Summons a bee every 6 seconds", "The bees
     * have 60 health and deal 8 damage", "Every 2 seconds", "They guard the hive", and "Bees stay until killed or the hive
     * is destroyed then a 30s timer starts and they disappear". NAME THE QUANTITY, each:
     *
     * @param bee          the bee itself, a GUARD (its own health, damage, cadence and its numbers for guarding HIM once
     *                     its hive is gone, the wolf's way), declared inside the hive's file
     * @param everyTicks   TICKS between two bees, the first at the cast (BEN: "every 6 seconds", 120)
     * @param guardRadius  BLOCKS from the HIVE within which a mob is a reason for its bees to attack it while it stands
     *                     (SEAT PLACEHOLDER 2026-12-22: 12)
     * @param hoverRadius  BLOCKS from the hive beyond which an idle bee flies back to it (SEAT PLACEHOLDER 2026-12-22: 4)
     * @param lingerTicks  TICKS a bee lives on once its hive has ended (BEN: "a 30s timer", 600)
     */
    public record Bees(SummonDefinition bee, int everyTicks, double guardRadius, double hoverRadius, int lingerTicks) {
        public Bees {
            if (bee == null || !(bee.kind() instanceof Guard)) {
                throw new IllegalArgumentException("a hive's bee must be a guard");
            }
            // B9: a bee is never ridden. CC'S CALL: nor does it bite or leap (its one hit is its sting, every cadence).
            Guard own = (Guard) bee.kind();
            if (own.ride().isPresent() || own.bite().isPresent() || own.leap().isPresent()) {
                throw new IllegalArgumentException("a hive's bee declares a ride, a bite or a leap; a bee has none");
            }
            if (everyTicks < 1) throw new IllegalArgumentException("bee_every_ticks must be at least 1, was " + everyTicks);
            positiveKey("bee_guard_radius", guardRadius);
            positiveKey("bee_hover_radius", hoverRadius);
            if (lingerTicks < 1) throw new IllegalArgumentException("bee_linger_ticks must be at least 1, was " + lingerTicks);
            hiveGuard(bee, guardRadius, hoverRadius);   // refused here if the bee's own numbers cannot guard a hive
        }

        /**
         * B5: THE BEE AS IT GUARDS THE HIVE, for {@link SummonGuard#decide} measured from the HIVE: the bee's own file with
         * its guard radius the hive's hover radius and its trigger radius the hive's guard radius; its give-up range,
         * teleport-back, cadence and damaged window are its own.
         */
        public SummonDefinition hiveGuard() {
            return hiveGuard(bee, guardRadius, hoverRadius);
        }

        private static SummonDefinition hiveGuard(SummonDefinition bee, double guardRadius, double hoverRadius) {
            Guard g = (Guard) bee.kind();
            return new SummonDefinition(bee.id(), bee.entity(), bee.name(), bee.health(), bee.damage(), bee.scale(),
                    new Guard(hoverRadius, guardRadius, g.giveUpRange(), g.teleportBack(), g.attackCadenceTicks(),
                            g.damagedWindowTicks(), g.bite(), g.leap(), g.ride()), bee.silent());
        }
    }

    /** The hive's numbers. Another kind has none: asking is a wiring defect, said by name. */
    public Hive hive() {
        if (kind instanceof Hive h) return h;
        throw new IllegalStateException("summon '" + id + "' is a " + kind.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT)
                + ", not a hive: it has no hive numbers");
    }

    /**
     * THE WATCHER (the seat's brief R2, 2026-12-18; Ben: "I also want to bring the Voidren Eye set bonus from the Voidren
     * set into it's own summoner weapon. 1. Not ridable 2. Small about an 8th of a block tall", and asked what it shoots,
     * "Only mobs attacking me (Recommended)"). It circles its owner and beams, instantly, a mob that is attacking him or his
     * party ({@link SummonWatcher}). It has no ride, no Mark and no travelling bolt. NAME THE QUANTITY, each (every one a
     * SEAT PLACEHOLDER 2026-12-18, the old game's value unless said, OPEN FOR BEN):
     *
     * @param orbitRadius      BLOCKS, level, from his feet to the orbit's circle (1.5)
     * @param orbitHeight      BLOCKS above his FEET (2.6)
     * @param orbitPeriodTicks TICKS for one whole turn (120); the angle is a function of the server tick, never of his look
     * @param orbitSpeed       BLOCKS PER TICK: the fastest velocity the goal sets toward its orbit point (CC's call)
     * @param teleportBack     BLOCKS from him beyond which it is put back on its orbit point (8)
     * @param range            BLOCKS from HIM: the farthest mob it may beam (24)
     * @param beamEveryTicks   TICKS between beams, counted from the last beam (60)
     * @param damagedWindowTicks TICKS a mob that damaged him (or a party member) stays a reason to beam it (100, the wolf's)
     * @param pushHorizontal   BLOCKS PER TICK added to the struck mob's velocity, level, directly away from HIM
     * @param pushLift         BLOCKS PER TICK added upward
     * @param beamVisual       a visual id: the dust line drawn from its eye to the target
     * @param beamSound        a visual id: played at its eye as it fires
     */
    public record Watcher(double orbitRadius, double orbitHeight, int orbitPeriodTicks, double orbitSpeed,
                          double teleportBack, double range, int beamEveryTicks, int damagedWindowTicks,
                          double pushHorizontal, double pushLift, String beamVisual, String beamSound) implements Kind {}

    /**
     * THE GUARD (D4, G1 to G8): the wolf's numbers, as they always were, and its OPTIONAL moves (the seat's brief "THE
     * RIDEABLE BONE WHISTLE WOLF", 2026-12-08). {@code bite} is the bite block (B1): absent, the guard lands its single
     * hit exactly as before. {@code leap} is the leap block (L1): absent, the guard never leaps. {@code ride} is the ride block
     * (R1): absent, the summon cannot be mounted and nothing else changes. The six-number constructor is a guard with no
     * moves; the seven a guard with a bite only; the eight a guard with a bite and a leap and no ride.
     *
     * <p>(An {@code Optional} holds one value or none; {@code Optional.empty()} is "none".)
     */
    public record Guard(double guardRadius, double triggerRadius, double giveUpRange, double teleportBack,
                        int attackCadenceTicks, int damagedWindowTicks, java.util.Optional<Bite> bite,
                        java.util.Optional<Leap> leap, java.util.Optional<Ride> ride) implements Kind {

        public Guard {
            if (bite == null) throw new IllegalArgumentException("a guard's bite must be present or empty, not null");
            if (leap == null) throw new IllegalArgumentException("a guard's leap must be present or empty, not null");
            if (ride == null) throw new IllegalArgumentException("a guard's ride must be present or empty, not null");
        }

        /** A guard with no moves: every guard before 2026-12-08. */
        public Guard(double guardRadius, double triggerRadius, double giveUpRange, double teleportBack,
                     int attackCadenceTicks, int damagedWindowTicks) {
            this(guardRadius, triggerRadius, giveUpRange, teleportBack, attackCadenceTicks, damagedWindowTicks,
                    java.util.Optional.empty(), java.util.Optional.empty(), java.util.Optional.empty());
        }

        /** A guard with a bite (or none) and no leap. */
        public Guard(double guardRadius, double triggerRadius, double giveUpRange, double teleportBack,
                     int attackCadenceTicks, int damagedWindowTicks, java.util.Optional<Bite> bite) {
            this(guardRadius, triggerRadius, giveUpRange, teleportBack, attackCadenceTicks, damagedWindowTicks, bite,
                    java.util.Optional.empty(), java.util.Optional.empty());
        }

        /** A guard with a bite and a leap (or none) and no ride. */
        public Guard(double guardRadius, double triggerRadius, double giveUpRange, double teleportBack,
                     int attackCadenceTicks, int damagedWindowTicks, java.util.Optional<Bite> bite,
                     java.util.Optional<Leap> leap) {
            this(guardRadius, triggerRadius, giveUpRange, teleportBack, attackCadenceTicks, damagedWindowTicks, bite,
                    leap, java.util.Optional.empty());
        }
    }

    /**
     * THE BITE (the seat's B1, 2026-12-08; Ben: "Left Click: Bite - Deals 23 damage in front of the wolf (this should have
     * about the same properties as a sword's sweep)" and "the bite attack should deal 23 damage to everything that is
     * hit"). Who it bites is {@link SummonBite#bitten}, judged ON THE LEVEL (the seat's W1, amendment 2, 2026-12-08):
     * every MOB-side body whose feet lie within {@code arcDegrees} of the wolf's facing and {@code reach} of its feet, both
     * on the level, and whose height overlaps the wolf's widened by {@code vertical}. It carries NO damage and NO cooldown:
     * each body takes the summon's own damage, and the clock is the guard's {@code attack_cadence_ticks}.
     *
     * @param reach      BLOCKS, LEVEL, from the wolf's feet to a body's feet, inclusive
     * @param arcDegrees the FULL angle ON THE LEVEL, in (0, 180): 120 is 60 either side
     * @param vertical   BLOCKS, 0 or more (W2): how far above the wolf's top a body's feet, and below its feet a body's top,
     *                   may be and still be bitten
     * @param visual     a visual id, played at the bite's front
     */
    public record Bite(double reach, double arcDegrees, double vertical, String visual) {
        public Bite {
            if (!(reach > 0 && Double.isFinite(reach))) {
                throw new IllegalArgumentException("bite.reach must be more than 0, was " + reach);
            }
            if (!(arcDegrees > 0 && arcDegrees < 180)) {
                throw new IllegalArgumentException("bite.arc_degrees must be in (0, 180), was " + arcDegrees);
            }
            if (!(vertical >= 0 && Double.isFinite(vertical))) {
                throw new IllegalArgumentException("bite.vertical must be 0 or more, was " + vertical);
            }
            if (visual == null || visual.isBlank()) throw new IllegalArgumentException("bite.visual is required");
        }
    }


    /**
     * THE LEAP (the seat's L1, 2026-12-08; Ben: "Jump: Leaps forward several blocks (This should jump about 6-8 blocks
     * forward.)", "Cooldown ... for the jump is 3s", and "I want the wolf while autonomous to actually use the jump move
     * to close the distance on targets", "only a leap meant to close distance"). The flight is HELD: its horizontal speed
     * is set every tick so it covers its travel in the flight ticks {@link SummonLeap#flightTicks} gives for
     * {@code launchUp}. It deals no damage. NAME THE QUANTITY, each:
     *
     * @param distance      BLOCKS, horizontal: the ridden leap's travel (the jump key), along his yaw
     * @param launchUp      BLOCKS PER TICK, upward, set at the launch; it alone fixes the flight's ticks
     * @param autoMin       BLOCKS, horizontal, wolf feet to target feet, inclusive: the nearest an own leap starts
     * @param autoMax       BLOCKS, the same, inclusive: the farthest
     * @param autoLandShort BLOCKS: an own leap's travel is the distance less this, so it lands short of the target
     * @param autoMaxRise   BLOCKS: the most the target's feet may lie above or below the wolf's for an own leap
     * @param cooldownTicks TICKS the wolf's OWN leap waits after any launch, its own or the saddle's (one clock per body);
     *                      the saddle's jump never waits on it (W1, 2026-12-17)
     * @param visual        a visual id, played at its feet at the launch
     */
    public record Leap(double distance, double launchUp, double autoMin, double autoMax, double autoLandShort,
                       double autoMaxRise, int cooldownTicks, String visual) {
        public Leap {
            positive("leap.distance", distance);
            positive("leap.launch_up", launchUp);
            positive("leap.auto_min", autoMin);
            positive("leap.auto_max", autoMax);
            positive("leap.auto_land_short", autoLandShort);
            positive("leap.auto_max_rise", autoMaxRise);
            if (cooldownTicks <= 0) {
                throw new IllegalArgumentException("leap.cooldown_ticks must be more than 0, was " + cooldownTicks);
            }
            if (!(autoMin <= autoMax)) {
                throw new IllegalArgumentException("leap.auto_min (" + autoMin + ") must be at most leap.auto_max ("
                        + autoMax + ")");
            }
            if (!(autoMin - autoLandShort > 0)) {
                throw new IllegalArgumentException("leap.auto_min - leap.auto_land_short must be more than 0 (an own leap"
                        + " always travels forward), was " + (autoMin - autoLandShort));
            }
            if (!(autoMax - autoLandShort <= distance)) {
                throw new IllegalArgumentException("leap.auto_max - leap.auto_land_short (" + (autoMax - autoLandShort)
                        + ") must be at most leap.distance (" + distance + "): an own leap is never longer than his");
            }
            if (visual == null || visual.isBlank()) throw new IllegalArgumentException("leap.visual is required");
        }

        private static void positive(String key, double v) {
            if (!(v > 0 && Double.isFinite(v))) throw new IllegalArgumentException(key + " must be more than 0, was " + v);
        }
    }

    /**
     * THE RIDE (the seat's R1, 2026-12-08; Ben: "Getting on is a simple right click on the summon with a bare hand", "You
     * gain full control of the summon while riding it", "Shift while riding it should dismount", and "While riding the
     * wolf, you should be able to step up 1 block without jumping"). Present, the owner may mount the summon
     * ({@link SummonRide#verdict}) and steer it with his movement keys ({@link SummonRide#steer}). NAME THE QUANTITY, each:
     *
     * @param speed       BLOCKS PER SECOND, horizontal, while a movement key is held (divided by 20 for a tick's velocity)
     * @param stepHeight  BLOCKS: the ridden body's STEP_HEIGHT attribute, set by a transient modifier while he rides
     * @param noticeTicks TICKS the "Press Shift to dismount" notice holds his action bar at each mount
     * @param canBeKnockedOff whether a dismount nobody asked for may take him off (summon/a-no-knock-off, 2026-12-15).
     *                    False: only his Shift, a mount gone, our own ride code, or his death, quit or leaving the world
     *                    may ({@link SummonRide#refusesDismount}). Not authored: true, today's behaviour.
     * @param train       X2 (2026-12-22): the ridden Blaze Train, or empty ({@link Train})
     */
    public record Ride(double speed, double stepHeight, int noticeTicks, boolean canBeKnockedOff,
                       java.util.Optional<Fly> fly, java.util.Optional<Fireball> fireball, java.util.Optional<Train> train) {
        /** A ride with no Blaze Train: every ride before 2026-12-22 (X2). */
        public Ride(double speed, double stepHeight, int noticeTicks, boolean canBeKnockedOff,
                    java.util.Optional<Fly> fly, java.util.Optional<Fireball> fireball) {
            this(speed, stepHeight, noticeTicks, canBeKnockedOff, fly, fireball, java.util.Optional.empty());
        }

        /**
         * A ride with no fireball: every ride before 2026-12-19 (the seat's brief for the Blaze Lantern's polish, B5).
         */
        public Ride(double speed, double stepHeight, int noticeTicks, boolean canBeKnockedOff,
                    java.util.Optional<Fly> fly) {
            this(speed, stepHeight, noticeTicks, canBeKnockedOff, fly, java.util.Optional.empty());
        }

        /**
         * A ride that does not author {@code can_be_knocked_off}: he can be knocked off, as before the setting existed.
         * (A record may declare extra constructors; each must hand every field to the main one with {@code this(...)}.)
         */
        public Ride(double speed, double stepHeight, int noticeTicks) {
            this(speed, stepHeight, noticeTicks, true);
        }

        /** A ride that does not fly: every guard's (J1, 2026-12-17: a guard's ride refuses a {@code fly} block). */
        public Ride(double speed, double stepHeight, int noticeTicks, boolean canBeKnockedOff) {
            this(speed, stepHeight, noticeTicks, canBeKnockedOff, java.util.Optional.empty());
        }

        public Ride {
            if (fly == null) throw new IllegalArgumentException("ride.fly must be present or empty, not null");
            if (fireball == null) throw new IllegalArgumentException("ride.fireball must be present or empty, not null");
            if (train == null) throw new IllegalArgumentException("ride.train must be present or empty, not null");
            if (!(speed > 0 && Double.isFinite(speed))) {
                throw new IllegalArgumentException("ride.speed must be more than 0, was " + speed);
            }
            if (!(stepHeight > 0 && Double.isFinite(stepHeight))) {
                throw new IllegalArgumentException("ride.step_height must be more than 0, was " + stepHeight);
            }
            if (noticeTicks <= 0) {
                throw new IllegalArgumentException("ride.notice_ticks must be more than 0, was " + noticeTicks);
            }
        }
    }

    /**
     * THE FLIGHT OF A RIDE (the seat's brief "J", J1, 2026-12-17; Ben: "Hold space to float upwards (should be about the same
     * speed as a normal blaze flying up)"). Only a sentry's ride has one, and a sentry's ride must ({@link #checkSentry},
     * {@link #checkGuard}). Present, the every-tick ride loop writes the vertical itself ({@link SummonRide#flownVelocity})
     * instead of passing the body's own back. NAME THE QUANTITY, each:
     *
     * @param rise BLOCKS PER TICK, upward: the vertical velocity WRITTEN each tick while his jump key is held
     * @param sink BLOCKS PER TICK, downward: the vertical velocity WRITTEN (as {@code -sink}) each tick while it is not. What
     *             the body then moves is the server's: READ, a blaze's own {@code aiStep} multiplies a falling velocity by 0.6
     */
    public record Fly(double rise, double sink) {
        public Fly {
            if (!(rise > 0 && Double.isFinite(rise))) {
                throw new IllegalArgumentException("ride.fly.rise must be more than 0, was " + rise);
            }
            if (!(sink > 0 && Double.isFinite(sink))) {
                throw new IllegalArgumentException("ride.fly.sink must be more than 0, was " + sink);
            }
        }
    }

    /**
     * THE RIDDEN FIREBALL (the seat's brief for the Blaze Lantern's polish, B5, 2026-12-19; Ben: "Replacing it on the left
     * click is a new attack, shoots a big fire ball that bursts on impact dealing damage with a 3 block radius", and his
     * answers "60 (Recommended)" and "5 seconds, no mana (Recommended)"). Only a SENTRY's ride may have one
     * ({@link #checkGuard} refuses it on a guard's). Present, his left click while he rides the body throws it
     * ({@link SummonFireball#click}); absent, a ridden click is what it is unridden. NAME THE QUANTITY, each:
     *
     * <p>NO DAMAGE KEY SINCE 2026-12-22 (the seat's brief W2; Ben: "The left click while riding Fireball attack becomes this
     * enchant: Fireball - Fire a large fireball dealing 40/60/80 damage"): the damage to EACH body in the burst is the
     * Fireball ENCHANT's value at its level, read at the cast ({@link SummonEnchants.AtCast#fireball}), scaled as the
     * summon's own damage is ({@link SummonFireball#damage}). Until then it was {@code damage: 60} here (BEN).
     *
     * @param radius        BLOCKS: the half-extent of the burst's nearby query about the point it ends at (BEN: 3)
     * @param cooldownTicks TICKS between two throws, its own clock per body (BEN: 100, "5 seconds"); at least 1
     * @param speed         BLOCKS PER TICK the fireball flies (SEAT PLACEHOLDER 2026-12-19: the bolts' 1.8)
     * @param range         BLOCKS: how far it is aimed, and so how long it flies ({@link #lifetimeTicks}) (SEAT PLACEHOLDER
     *                      2026-12-19: the bolts' 24)
     * @param item          an ITEM id: the body drawn as it flies, an item display (SEAT PLACEHOLDER 2026-12-19)
     * @param bodyScale     the item display's scale, more than 0 (SEAT PLACEHOLDER 2026-12-19)
     * @param trail         a visual id, drawn each tick of its flight after the first
     * @param castVisual    a visual id, played once at the origin as it leaves
     * @param burstVisual   a visual id, played once where it bursts
     */
    public record Fireball(double radius, int cooldownTicks, double speed, double range, String item,
                           double bodyScale, String trail, String castVisual, String burstVisual) {
        public Fireball {
            positiveKey("ride.fireball.radius", radius);
            if (cooldownTicks < 1) {
                throw new IllegalArgumentException("ride.fireball.cooldown_ticks must be at least 1, was " + cooldownTicks);
            }
            positiveKey("ride.fireball.speed", speed);
            positiveKey("ride.fireball.range", range);
            positiveKey("ride.fireball.body_scale", bodyScale);
            named("ride.fireball.item", item);
            named("ride.fireball.trail", trail);
            named("ride.fireball.cast_visual", castVisual);
            named("ride.fireball.burst_visual", burstVisual);
        }

        /** How many ticks it flies before it ends at its range: {@link #flightTicks}, as a bolt's lifetime. */
        public int lifetimeTicks() {
            return flightTicks(range, speed);
        }
    }

    /**
     * THE RIDDEN BLAZE TRAIN (the seat's brief of 2026-12-22, X2; Ben: "Blaze Train - Left Click while riding to Charge up
     * a dash for 2s and dash the direction you're looking very fast dealing 25/40/55 damage to anything the blaze touches
     * 16s cooldown", "The dash should last 4 seconds", "10 blocks a second", "Steer freely, each mob once"). Only a SENTRY's
     * ride may have one (a guard's ride refuses the block, as the fireball's). Its DAMAGE is the Blaze Train ENCHANT's value
     * at its level, read at the cast ({@link SummonEnchants.AtCast#train}); this block authors none. NAME THE QUANTITY, each:
     *
     * @param chargeTicks   TICKS from the click to the dash (BEN: "2s", 40); at least 1
     * @param dashTicks     TICKS the dash lasts (BEN: "4 seconds", 80); at least 1
     * @param speed         BLOCKS PER SECOND along his full look during the dash (BEN: "10 blocks a second"); divided by 20
     * @param cooldownTicks TICKS from the CLICK to the next train (BEN: "16s", 320; from the click: SEAT PLACEHOLDER)
     * @param touchRadius   BLOCKS from the segment the body moved in a tick within which a mob is touched (SEAT PLACEHOLDER
     *                      2026-12-22: the player dash's DASH_HIT_RADIUS, 1.5)
     * @param chargeVisual  a visual id, played once at the body as the charge starts (SEAT PLACEHOLDER)
     * @param dashVisual    a visual id, played once at the body as the dash starts (SEAT PLACEHOLDER)
     */
    public record Train(int chargeTicks, int dashTicks, double speed, int cooldownTicks, double touchRadius,
                        String chargeVisual, String dashVisual) {
        public Train {
            if (chargeTicks < 1) throw new IllegalArgumentException("ride.train.charge_ticks must be at least 1, was " + chargeTicks);
            if (dashTicks < 1) throw new IllegalArgumentException("ride.train.dash_ticks must be at least 1, was " + dashTicks);
            positiveKey("ride.train.speed", speed);
            if (cooldownTicks < 1) {
                throw new IllegalArgumentException("ride.train.cooldown_ticks must be at least 1, was " + cooldownTicks);
            }
            positiveKey("ride.train.touch_radius", touchRadius);
            named("ride.train.charge_visual", chargeVisual);
            named("ride.train.dash_visual", dashVisual);
        }
    }

    /**
     * A SENTRY'S BOLT BODY (the seat's brief for the Blaze Lantern's polish, B3, 2026-12-19; Ben: "add a small fireball
     * visual that follows the particles"): an ITEM carried by the bolt as an item display at {@code scale}, beside the
     * trail. Optional on a sentry; absent, a bolt is a trail only, as every bolt was before.
     *
     * @param item  an item id (SEAT PLACEHOLDER 2026-12-19 for the blaze: fire_charge)
     * @param scale the display's scale, more than 0 (SEAT PLACEHOLDER 2026-12-19 for the blaze: 0.6)
     */
    public record BoltBody(String item, double scale) {
        public BoltBody {
            named("bolt_item", item);
            positiveKey("bolt_scale", scale);
        }
    }

    private static void positiveKey(String key, double v) {
        if (!(v > 0 && Double.isFinite(v))) throw new IllegalArgumentException(key + " must be more than 0, was " + v);
    }

    private static void named(String key, String v) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(key + " is required");
    }

    /**
     * THE SENTRY (the Blaze Lantern brief's M2 to M5; the seat, 2026-12-01). Whose each number is:
     * <ul>
     *   <li>{@code shots} 3, {@code burstEveryTicks} 50 (counted from the burst's FIRST shot), {@code lostSightTicks} 20
     *       ("more than a second": dropped at the first decision with {@code now - lastSeen > 20}, addendum 1) and
     *       {@code preferRadius} 12 are BEN's.</li>
     *   <li>{@code range} 24, {@code shotGapTicks} 4, {@code boltSpeed} 1.2 blocks a tick (the old game's),
     *       {@code followRadius} 4 and {@code teleportBack} 16 are SEAT PLACEHOLDERS.</li>
     *   <li>{@code hoverHeight} (how far above his feet it holds itself), {@code hoverStandoff} (how far beside him, level)
     *       and {@code hoverSpeed} (its fastest flight, blocks a tick) are CC'S CALLS, SEAT PLACEHOLDERS.</li>
     *   <li>{@code boltTrail} and {@code shotVisual} are visual ids (the existing visuals form): the bolt's per-tick trail
     *       and what plays at the Blaze as each bolt leaves. SEAT PLACEHOLDERS.</li>
     * </ul>
     * All distances are measured FROM THE BLAZE except {@code followRadius}, {@code teleportBack} and the hover, which are
     * from HIM (the brief's M3 and M4).
     *
     * <p>{@code ride} (the seat's brief "J", J1, 2026-12-17): the sentry's OPTIONAL ride block, the guard's four keys plus a
     * REQUIRED {@link Fly}. Absent, it cannot be mounted, as every sentry before. The fourteen-number constructor is a
     * sentry with no ride.
     *
     * <p>{@code boltBody} (the seat's brief for the Blaze Lantern's polish, B3, 2026-12-19): the sentry's OPTIONAL bolt body,
     * {@code bolt_item} and {@code bolt_scale} in the file, both or neither. Absent, a bolt is its trail only, as before.
     * The fifteen-value constructor is a sentry with no bolt body.
     */
    public record Sentry(int shots, int burstEveryTicks, int shotGapTicks, int lostSightTicks, double preferRadius,
                         double range, double boltSpeed, double followRadius, double hoverHeight, double hoverStandoff,
                         double hoverSpeed, double teleportBack, String boltTrail, String shotVisual,
                         java.util.Optional<Ride> ride, java.util.Optional<BoltBody> boltBody) implements Kind {

        public Sentry {
            if (ride == null) throw new IllegalArgumentException("a sentry's ride must be present or empty, not null");
            if (boltBody == null) throw new IllegalArgumentException("a sentry's bolt body must be present or empty, not null");
        }

        /** A sentry with no bolt body: every sentry before 2026-12-19. */
        public Sentry(int shots, int burstEveryTicks, int shotGapTicks, int lostSightTicks, double preferRadius,
                      double range, double boltSpeed, double followRadius, double hoverHeight, double hoverStandoff,
                      double hoverSpeed, double teleportBack, String boltTrail, String shotVisual,
                      java.util.Optional<Ride> ride) {
            this(shots, burstEveryTicks, shotGapTicks, lostSightTicks, preferRadius, range, boltSpeed, followRadius,
                    hoverHeight, hoverStandoff, hoverSpeed, teleportBack, boltTrail, shotVisual, ride,
                    java.util.Optional.empty());
        }

        /** A sentry with no ride: every sentry before 2026-12-17. */
        public Sentry(int shots, int burstEveryTicks, int shotGapTicks, int lostSightTicks, double preferRadius,
                      double range, double boltSpeed, double followRadius, double hoverHeight, double hoverStandoff,
                      double hoverSpeed, double teleportBack, String boltTrail, String shotVisual) {
            this(shots, burstEveryTicks, shotGapTicks, lostSightTicks, preferRadius, range, boltSpeed, followRadius,
                    hoverHeight, hoverStandoff, hoverSpeed, teleportBack, boltTrail, shotVisual, java.util.Optional.empty());
        }

        /**
         * How many ticks a bolt flies before it ends: the fewest whole ticks at {@code boltSpeed} that cover {@code range}
         * (the brief's M5: "ended after 24 blocks travelled (20 ticks at 1.2)"). {@code 24 / 1.2} is not exactly 20 in
         * doubles, so a quotient within one millionth of a whole number IS that number, and only a real remainder rounds
         * up. Executed in {@code SummonSentryTest}.
         */
        public int boltLifetimeTicks() {
            return flightTicks(range, boltSpeed);
        }
    }

    /**
     * THE VANGUARD (the Mini Golem Seeds brief's G2 to G6; the seat, 2026-12-01): it SCREENS him from a far threat, standing
     * between the two and throwing bolts if it has one, and CHARGES a threat that comes close or that he points at. Whose each
     * number is, for the Mini Golem (another vanguard's file says its own; the bolt's figures are {@link VanguardBolt}'s, read
     * through this record's accessors of the same names, which throw when there is no bolt):
     * <ul>
     *   <li>{@code guardRadius} 8 ("in 8 blocks"), {@code meleeRadius} 12 ("within 12 blocks of the player", from HIM),
     *       {@code boltEveryTicks} 60 ("every 3 seconds") and {@code boltFraction} 0.5 ("half that": a bolt deals the
     *       summon's damage x 0.5) are BEN's.</li>
     *   <li>{@code meleeLeaveRadius} 14 (a charge he did not order ends when the mob is beyond it, from HIM),
     *       {@code screenDistance} 6 (how far from him it stands toward the threat), {@code threatRadius} 20 (the guard's
     *       trigger radius), {@code boltRange} 20 (from it), {@code boltSpeed} 1.2, {@code meleeCadenceTicks} 20,
     *       {@code giveUpRange} 32, {@code teleportBack} 24 and {@code damagedWindowTicks} 100 are SEAT PLACEHOLDERS.</li>
     *   <li>{@code knockUp}: the upward push of its melee hit, blocks a tick (vanilla's golem's is 0.4, READ; SEAT
     *       PLACEHOLDER, OPEN FOR BEN). {@code boltTrail} and {@code shotVisual}: visual ids, SEAT PLACEHOLDERS.</li>
     * </ul>
     * WHOM IT FIGHTS is the guard's decision with these numbers ({@link #asGuard}), reused, not copied (G3).
     *
     * <p><b>TWO OPTIONAL THINGS (the Overgrown Totem's brief, 2026-12-23, K1 and K2).</b> {@code bolt} is the whole bolt or
     * none ({@link VanguardBolt}; an {@code Optional} is a box that holds one value or is empty): empty, it never throws.
     * {@code knockBack} is a second push of the same melee hit, level and away from it, blocks a tick as {@code knockUp} is:
     * empty, there is none.
     */
    public record Vanguard(double guardRadius, double meleeRadius, double meleeLeaveRadius, double screenDistance,
                           double threatRadius, java.util.Optional<VanguardBolt> bolt, int meleeCadenceTicks,
                           double giveUpRange, double teleportBack, int damagedWindowTicks, double knockUp,
                           OptionalDouble knockBack) implements Kind {

        public Vanguard {
            if (bolt == null) throw new IllegalArgumentException("a vanguard's bolt must be present or empty, not null");
            if (knockBack == null) throw new IllegalArgumentException("a vanguard's knock_back must be present or empty, not null");
        }

        /** A vanguard with a bolt and no push away: every vanguard before 2026-12-23. */
        public Vanguard(double guardRadius, double meleeRadius, double meleeLeaveRadius, double screenDistance,
                        double threatRadius, double boltRange, double boltSpeed, int boltEveryTicks,
                        double boltFraction, int meleeCadenceTicks, double giveUpRange, double teleportBack,
                        int damagedWindowTicks, double knockUp, String boltTrail, String shotVisual) {
            this(guardRadius, meleeRadius, meleeLeaveRadius, screenDistance, threatRadius,
                    java.util.Optional.of(new VanguardBolt(boltRange, boltSpeed, boltEveryTicks, boltFraction, boltTrail,
                            shotVisual)),
                    meleeCadenceTicks, giveUpRange, teleportBack, damagedWindowTicks, knockUp, OptionalDouble.empty());
        }

        /** Its bolt. A vanguard without one has no bolt figures: asking for one is a wiring defect, and throws. */
        private VanguardBolt itsBolt() {
            return bolt.orElseThrow(() -> new IllegalStateException("this vanguard has no bolt"));
        }

        public double boltRange() { return itsBolt().range(); }

        public double boltSpeed() { return itsBolt().speed(); }

        public int boltEveryTicks() { return itsBolt().everyTicks(); }

        public double boltFraction() { return itsBolt().fraction(); }

        public String boltTrail() { return itsBolt().trail(); }

        public String shotVisual() { return itsBolt().shotVisual(); }

        /**
         * G3: the guard's numbers this kind's target choice reads, so {@link SummonGuard#decide} is called as it is: its
         * trigger radius is the threat radius, its attack cadence the melee cadence.
         */
        public Guard asGuard() {
            return new Guard(guardRadius, threatRadius, giveUpRange, teleportBack, meleeCadenceTicks, damagedWindowTicks);
        }

        /** How many ticks a bolt flies before it ends: the fewest whole ticks at {@code boltSpeed} that cover the range. */
        public int boltLifetimeTicks() {
            return flightTicks(boltRange(), boltSpeed());
        }
    }

    /**
     * A VANGUARD'S BOLT, WHOLE (the Overgrown Totem's brief, 2026-12-23, K1): how far from it one reaches and its speed, the
     * ticks between two, the share of the summon's damage it deals, its trail and what plays as it leaves. One value, so a
     * vanguard has all six or none, never some. The range checks are {@link SummonDefinition}'s, which names the file.
     */
    public record VanguardBolt(double range, double speed, int everyTicks, double fraction, String trail, String shotVisual) {}

    /**
     * The fewest whole ticks at {@code speed} that cover {@code range} (the brief's M5: "ended after 24 blocks travelled
     * (20 ticks at 1.2)"). {@code 24 / 1.2} is not exactly 20 in doubles, so a quotient within one millionth of a whole
     * number IS that number, and only a real remainder rounds up. Executed in {@code SummonSentryTest} and
     * {@code SummonVanguardTest}.
     */
    static int flightTicks(double range, double speed) {
        double q = range / speed;
        long whole = Math.round(q);
        return (int) (Math.abs(q - whole) < 1e-6 ? whole : Math.ceil(q));
    }

    /** THE WOLF'S CONSTRUCTOR, unchanged in shape: a guard with no scale, as every summon file was before the sentry. */
    public SummonDefinition(String id, String entity, String name, double health, double damage,
                            double guardRadius, double triggerRadius, double giveUpRange, double teleportBack,
                            int attackCadenceTicks, int damagedWindowTicks) {
        this(id, entity, name, health, damage, OptionalDouble.empty(),
                new Guard(guardRadius, triggerRadius, giveUpRange, teleportBack, attackCadenceTicks, damagedWindowTicks));
    }

    public SummonDefinition {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("a summon needs an id");
        if (entity == null || entity.isBlank()) throw new IllegalArgumentException("summon '" + id + "' names no entity");
        if (!(health > 0 && Double.isFinite(health))) {
            throw new IllegalArgumentException("summon '" + id + "' health must be more than 0, was " + health);
        }
        // THE HIVE (2026-12-22) deals no damage of its own: its damage is exactly 0. Every other kind's is more than 0.
        if (kind instanceof Hive) {
            if (damage != 0.0) {
                throw new IllegalArgumentException("summon '" + id + "' is a hive, which deals no damage; its damage must be 0, was "
                        + damage);
            }
        } else if (!(damage > 0 && Double.isFinite(damage))) {
            throw new IllegalArgumentException("summon '" + id + "' damage must be more than 0, was " + damage);
        }
        if (scale == null) throw new IllegalArgumentException("summon '" + id + "' scale must be present or empty, not null");
        if (scale.isPresent()) positive(id, "scale", scale.getAsDouble());
        if (kind == null) throw new IllegalArgumentException("summon '" + id + "' has no kind");
        switch (kind) {
            case Guard g -> checkGuard(id, g);
            case Sentry s -> checkSentry(id, s);
            case Vanguard v -> checkVanguard(id, v);
            case Watcher w -> checkWatcher(id, w);
            case Hive h -> { }   // its own record checks its numbers
        }
    }

    private static void checkWatcher(String id, Watcher w) {
        positive(id, "orbit_radius", w.orbitRadius());
        positive(id, "orbit_period_ticks", w.orbitPeriodTicks());
        positive(id, "orbit_speed", w.orbitSpeed());
        positive(id, "teleport_back", w.teleportBack());
        positive(id, "range", w.range());
        positive(id, "beam_every_ticks", w.beamEveryTicks());
        positive(id, "damaged_window_ticks", w.damagedWindowTicks());
        positive(id, "push_horizontal", w.pushHorizontal());
        if (!(w.orbitHeight() >= 0 && Double.isFinite(w.orbitHeight()))) {
            throw new IllegalArgumentException("summon '" + id + "' orbit_height must be 0 or more, was " + w.orbitHeight());
        }
        if (!(w.pushLift() >= 0 && Double.isFinite(w.pushLift()))) {
            throw new IllegalArgumentException("summon '" + id + "' push_lift must be 0 or more, was " + w.pushLift());
        }
        // Its orbit point must lie inside the snap-back, or it would teleport at rest.
        double orbit = Math.hypot(w.orbitRadius(), w.orbitHeight());
        if (orbit >= w.teleportBack()) {
            throw new IllegalArgumentException("summon '" + id + "' orbit point " + orbit + " from him is not inside its"
                    + " teleport_back " + w.teleportBack());
        }
        if (w.beamVisual() == null || w.beamVisual().isBlank()) {
            throw new IllegalArgumentException("summon '" + id + "' names no beam_visual");
        }
        if (w.beamSound() == null || w.beamSound().isBlank()) {
            throw new IllegalArgumentException("summon '" + id + "' names no beam_sound");
        }
    }

    /** The watcher's numbers. Another kind has none: asking is a wiring defect, said by name. */
    public Watcher watcher() {
        if (kind instanceof Watcher w) return w;
        throw new IllegalStateException("summon '" + id + "' is a " + kind.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT)
                + ", not a watcher: it has no watcher numbers");
    }

    private static void checkGuard(String id, Guard g) {
        positive(id, "guard_radius", g.guardRadius());
        positive(id, "trigger_radius", g.triggerRadius());
        positive(id, "give_up_range", g.giveUpRange());
        positive(id, "teleport_back", g.teleportBack());
        positive(id, "attack_cadence_ticks", g.attackCadenceTicks());
        positive(id, "damaged_window_ticks", g.damagedWindowTicks());
        // The seat's D4: a give-up range below the trigger radius would make Ben's "targets the caster within 30" false.
        if (g.giveUpRange() < g.triggerRadius()) {
            throw new IllegalArgumentException("summon '" + id + "' give_up_range " + g.giveUpRange()
                    + " is below its trigger_radius " + g.triggerRadius() + ": it could never reach a mob it must attack");
        }
        if (g.teleportBack() <= g.guardRadius()) {
            throw new IllegalArgumentException("summon '" + id + "' teleport_back " + g.teleportBack()
                    + " must be beyond its guard_radius " + g.guardRadius());
        }
        // J1 (2026-12-17): a guard walks; only a sentry's ride flies.
        if (g.ride().flatMap(Ride::fly).isPresent()) {
            throw new IllegalArgumentException("summon '" + id + "' ride declares a fly block, which only a sentry's ride"
                    + " has; this summon is a guard");
        }
        // B5 (2026-12-19), CC'S CALL: the ridden fireball is a sentry's, as the fly is (a guard's ridden click is its bite).
        if (g.ride().flatMap(Ride::fireball).isPresent()) {
            throw new IllegalArgumentException("summon '" + id + "' ride declares a fireball block, which only a sentry's"
                    + " ride has; this summon is a guard");
        }
        // X2 (2026-12-22): the ridden Blaze Train is a sentry's too, as the fireball is.
        if (g.ride().flatMap(Ride::train).isPresent()) {
            throw new IllegalArgumentException("summon '" + id + "' ride declares a train block, which only a sentry's"
                    + " ride has; this summon is a guard");
        }
    }

    private static void checkSentry(String id, Sentry s) {
        positive(id, "burst_shots", s.shots());
        positive(id, "burst_every_ticks", s.burstEveryTicks());
        positive(id, "shot_gap_ticks", s.shotGapTicks());
        positive(id, "lost_sight_ticks", s.lostSightTicks());
        positive(id, "prefer_radius", s.preferRadius());
        positive(id, "range", s.range());
        positive(id, "bolt_speed", s.boltSpeed());
        positive(id, "follow_radius", s.followRadius());
        positive(id, "hover_standoff", s.hoverStandoff());
        positive(id, "hover_speed", s.hoverSpeed());
        positive(id, "teleport_back", s.teleportBack());
        if (!(s.hoverHeight() >= 0 && Double.isFinite(s.hoverHeight()))) {
            throw new IllegalArgumentException("summon '" + id + "' hover_height must be 0 or more, was " + s.hoverHeight());
        }
        // A burst must end before the next may start, or "every 50 from the first shot" would cut a burst short.
        if ((long) (s.shots() - 1) * s.shotGapTicks() >= s.burstEveryTicks()) {
            throw new IllegalArgumentException("summon '" + id + "' burst of " + s.shots() + " shots " + s.shotGapTicks()
                    + " apart does not end before the next burst, " + s.burstEveryTicks() + " ticks after its first");
        }
        if (s.preferRadius() > s.range()) {
            throw new IllegalArgumentException("summon '" + id + "' prefer_radius " + s.preferRadius()
                    + " is beyond its range " + s.range() + ": nothing it prefers could be shot");
        }
        // Its hover point must lie inside its follow radius, and the snap back beyond it, or it would teleport at rest.
        double hover = Math.hypot(s.hoverStandoff(), s.hoverHeight());
        if (hover > s.followRadius()) {
            throw new IllegalArgumentException("summon '" + id + "' hover point " + hover + " from him is beyond its"
                    + " follow_radius " + s.followRadius());
        }
        if (s.teleportBack() <= s.followRadius()) {
            throw new IllegalArgumentException("summon '" + id + "' teleport_back " + s.teleportBack()
                    + " must be beyond its follow_radius " + s.followRadius());
        }
        if (s.boltTrail() == null || s.boltTrail().isBlank()) {
            throw new IllegalArgumentException("summon '" + id + "' names no bolt_trail");
        }
        if (s.shotVisual() == null || s.shotVisual().isBlank()) {
            throw new IllegalArgumentException("summon '" + id + "' names no shot_visual");
        }
        // J1 (2026-12-17): a sentry has no ground to walk; its ride, when it has one, flies.
        if (s.ride().isPresent() && s.ride().get().fly().isEmpty()) {
            throw new IllegalArgumentException("summon '" + id + "' ride has no fly block: a sentry's ride flies"
                    + " (ride.fly: rise, sink)");
        }
    }

    /**
     * S1 (the Mini Golem Seeds brief, 2026-12-01): the eye height a bolt of this summon leaves from, above its feet: the
     * body's UNSCALED eye (read once at the spawn, before the scale is set) x the declared scale. READ: the server's cached
     * eye height stays unscaled through the body's first tick ({@code refreshDirtyAttributes} runs at the END of
     * {@code LivingEntity.tick}, after the goals), so reading it there sent the Blaze's first bolt from 204.03, not 203.26.
     * Executed in {@code SummonEyeHeightTest}.
     */
    public double eyeHeight(double unscaledEye) {
        return unscaledEye * (scale.isPresent() ? scale.getAsDouble() : 1.0);
    }

    private static void checkVanguard(String id, Vanguard v) {
        positive(id, "guard_radius", v.guardRadius());
        positive(id, "melee_radius", v.meleeRadius());
        positive(id, "melee_leave_radius", v.meleeLeaveRadius());
        positive(id, "screen_distance", v.screenDistance());
        positive(id, "threat_radius", v.threatRadius());
        v.bolt().ifPresent(b -> {
            positive(id, "bolt_range", b.range());
            positive(id, "bolt_speed", b.speed());
            positive(id, "bolt_every_ticks", b.everyTicks());
            positive(id, "bolt_fraction", b.fraction());
        });
        positive(id, "melee_cadence_ticks", v.meleeCadenceTicks());
        positive(id, "give_up_range", v.giveUpRange());
        positive(id, "teleport_back", v.teleportBack());
        positive(id, "damaged_window_ticks", v.damagedWindowTicks());
        positive(id, "knock_up", v.knockUp());
        v.knockBack().ifPresent(push -> positive(id, "knock_back", push));   // K2 (2026-12-23): optional, never 0
        // The guard's own rules, on the numbers it will be called with (G3): give-up at least the threat radius, and the
        // snap-back beyond the guard radius.
        checkGuard(id, v.asGuard());
        // A charge must not end where it may begin, or a mob between the two radii would flicker the stance.
        if (v.meleeLeaveRadius() < v.meleeRadius()) {
            throw new IllegalArgumentException("summon '" + id + "' melee_leave_radius " + v.meleeLeaveRadius()
                    + " is below its melee_radius " + v.meleeRadius() + ": a charge would end where it begins");
        }
        // Its screening point is clamped to the guard radius; a screen distance beyond it would never be reached.
        if (v.screenDistance() > v.guardRadius()) {
            throw new IllegalArgumentException("summon '" + id + "' screen_distance " + v.screenDistance()
                    + " is beyond its guard_radius " + v.guardRadius() + ": it would never stand there");
        }
        v.bolt().ifPresent(b -> {
            if (b.trail() == null || b.trail().isBlank()) {
                throw new IllegalArgumentException("summon '" + id + "' names no bolt_trail");
            }
            if (b.shotVisual() == null || b.shotVisual().isBlank()) {
                throw new IllegalArgumentException("summon '" + id + "' names no shot_visual");
            }
        });
    }

    /** The vanguard's numbers. Another kind has none: asking is a wiring defect, said by name. */
    public Vanguard vanguard() {
        if (kind instanceof Vanguard v) return v;
        throw new IllegalStateException("summon '" + id + "' is a " + kind.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT)
                + ", not a vanguard: it has no vanguard numbers");
    }

    /** The guard's numbers. A sentry has none: asking is a wiring defect, said by name. */
    public Guard guard() {
        if (kind instanceof Guard g) return g;
        throw new IllegalStateException("summon '" + id + "' is a " + kind.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT)
                + ", not a guard: it has no guard numbers");
    }

    /** The sentry's numbers. A guard has none: asking is a wiring defect, said by name. */
    public Sentry sentry() {
        if (kind instanceof Sentry s) return s;
        throw new IllegalStateException("summon '" + id + "' is a " + kind.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT)
                + ", not a sentry: it has no sentry numbers");
    }

    public double guardRadius() { return guard().guardRadius(); }

    public double triggerRadius() { return guard().triggerRadius(); }

    public double giveUpRange() { return guard().giveUpRange(); }

    public double teleportBack() { return guard().teleportBack(); }

    public int attackCadenceTicks() { return guard().attackCadenceTicks(); }

    public int damagedWindowTicks() { return guard().damagedWindowTicks(); }

    /** The bite block (B1), or none. Only a guard has one; asking another kind answers none, never throws. */
    public java.util.Optional<Bite> bite() {
        return kind instanceof Guard g ? g.bite() : java.util.Optional.empty();
    }

    /** The leap block (L1), or none. Only a guard has one; asking another kind answers none, never throws. */
    public java.util.Optional<Leap> leap() {
        return kind instanceof Guard g ? g.leap() : java.util.Optional.empty();
    }

    /**
     * The ride block (R1), or none. A guard or a sentry may have one (J1, 2026-12-17: the sentry's flies); asking a vanguard
     * answers none, never throws.
     */
    public java.util.Optional<Ride> ride() {
        if (kind instanceof Guard g) return g.ride();
        if (kind instanceof Sentry s) return s.ride();
        return java.util.Optional.empty();
    }

    private static void positive(String id, String key, double v) {
        if (!(v > 0 && Double.isFinite(v))) {
            throw new IllegalArgumentException("summon '" + id + "' " + key + " must be more than 0, was " + v);
        }
    }
}
