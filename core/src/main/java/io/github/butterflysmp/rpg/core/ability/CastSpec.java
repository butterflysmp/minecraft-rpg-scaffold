package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;

import java.util.List;

/** How the ability reaches its target. */
public sealed interface CastSpec {

    /**
     * THE BLINK'S B4 (the seat, 2026-12-01; Ben: "Casting a spell does, a summon whistle does not"): does an ACCEPTED cast of
     * this shape end a blinked state? A declared property of the cast type, never a weapon's class or id: every shape says
     * yes except the two a summon whistle presses, {@link Summon} and {@link DirectSummon}. Read at the one accept path
     * ({@code AbilityService}'s cast-accepted listener).
     */
    default boolean endsBlink() {
        return true;
    }

    /**
     * DEVOUR THE WEAKER (Hunger, the seat's U4, 2026-11-29). BEN: "Gain 1 soul for every mob with less max health than the
     * caster in a 8 block range. Those mobs lose 50% of their current health"; then "Make it half of their max health so
     * it can only be done twice".
     *
     * <p>At the cast, every body within {@code radius} (a sphere from his feet) that the table admits on
     * {@code PvpPath.DEVOUR} (MOB side, not passive) and whose custom MAX health is STRICTLY LESS than his, both read at
     * the cast. For each, in order of distance: he gains {@code soulsPerBody} souls (capped at his max; no harvesting
     * needed), THEN the body takes {@code maxHealthFraction} of ITS max health as FLAT damage: no defence, no score, no
     * enchant, no crit (the DoT tick's path, {@code DefenseRule.BYPASSED}, {@code HitAccrual.inert()}). It can kill; the
     * kill is credited to him by the engine's one credit. A body at or above his max is untouched and gives nothing.
     */
    record Devour(double radius, double maxHealthFraction, int soulsPerBody, String element, String visual)
            implements CastSpec {

        public Devour {
            if (!(radius > 0) || Double.isInfinite(radius)) {
                throw new IllegalArgumentException("a devour's radius must be above 0, was " + radius);
            }
            if (!(maxHealthFraction > 0 && maxHealthFraction <= 1)) {
                throw new IllegalArgumentException("a devour's max_health_fraction must be in (0, 1], was " + maxHealthFraction);
            }
            if (soulsPerBody < 0) throw new IllegalArgumentException("a devour's souls_per_body must be 0 or more");
            if (element == null || element.isBlank()) throw new IllegalArgumentException("a devour needs an element");
        }

        /** Is this body the caster's to devour? Strictly less max health; a NaN on either side (untracked) is no. */
        public static boolean weaker(double bodyMax, double casterMax) {
            return bodyMax < casterMax;
        }

        /** The flat amount a body of this max takes. */
        public double take(double bodyMax) {
            return maxHealthFraction * bodyMax;
        }
    }

    /**
     * ONE BURST PRICED BY WHAT THE COST CONSUMED (Harvester, the seat's U3, 2026-11-29). BEN: "Consumes all souls and deals
     * massive damage based on how many souls are consumed in an explosion (Radius is also dependent on Souls consumed)";
     * "30 Damage per soul, Radius 8 Plus + 1 Per 30 souls". Read with a cost of {@code all}: N is
     * {@code Success.consumed}, frozen at the cast. One burst, centred on the caster's feet at the cast:
     *
     * <pre>
     *   damage = damagePerConsumed x N                     element {@code element}
     *   radius = radius + radiusPerStep x floor(N / radiusStepEvery)
     * </pre>
     *
     * No cap on either (Ben gave none). The damage is ORDINARY ability damage after that (score, enchants, the cast's one
     * crit roll), dealt to every body within the radius that {@code MobHostility.PvpPath.CONSUMED_BURST} admits, a
     * SPHERE measured from his feet (the server's search is a box; the cut is the executor's). {@code visual} is drawn
     * at his feet, sized to the radius.
     */
    record ConsumedBurst(double radius, double radiusPerStep, int radiusStepEvery, double damagePerConsumed,
                         String element, String visual) implements CastSpec {

        public ConsumedBurst {
            if (!(radius > 0) || Double.isInfinite(radius)) {
                throw new IllegalArgumentException("a consumed burst's radius must be above 0, was " + radius);
            }
            if (!(radiusPerStep >= 0) || Double.isInfinite(radiusPerStep)) {
                throw new IllegalArgumentException("a consumed burst's radius_per_step must be 0 or more, was " + radiusPerStep);
            }
            if (radiusStepEvery < 1) {
                throw new IllegalArgumentException("a consumed burst's radius_step_every must be 1 or more, was "
                        + radiusStepEvery);
            }
            if (!(damagePerConsumed > 0) || Double.isInfinite(damagePerConsumed)) {
                throw new IllegalArgumentException("a consumed burst's damage_per_consumed must be above 0, was "
                        + damagePerConsumed);
            }
            if (element == null || element.isBlank()) throw new IllegalArgumentException("a consumed burst needs an element");
        }

        /** The burst at N consumed. */
        public record Resolved(long consumed, double damage, double radius) {}

        /** THE ONE PURE FUNCTION: N's damage and radius. N below 0 or not finite is 0 (the cast is refused before this). */
        public Resolved at(double consumed) {
            long n = Double.isFinite(consumed) && consumed > 0 ? (long) Math.floor(consumed) : 0;
            return new Resolved(n, damagePerConsumed * n, radius + radiusPerStep * (n / radiusStepEvery));
        }
    }
    record Self() implements CastSpec {}

    /**
     * THE THROWN ORB (YAML {@code type: orb}; Lapis Crystal's D2, 2026-11-23). A body thrown along the aim to
     * {@code range} blocks, stopping short of the first solid block, arriving in {@code flightTicks}, then resting
     * {@code lifeTicks} counted from arrival. ONE per caster: a new throw removes the standing one. {@code radius} is how
     * close a beam must pass to be stopped by it (D3). {@code CastExecutor.throwOrb} flies it; {@code Orbs} holds it.
     *
     * <p>ITS BODY, ONE OF TWO KINDS (YAML {@code body:}, {@code item} when absent; Ben's item 3, 2026-11-23, PR 2):
     * {@code item} names a non-saved item marker, driven by velocity, the body D2 shipped; {@code block}, when not null,
     * is a floating block display ({@link OrbBlock}), placed on the same path one step a tick (it has no physics). With a
     * block body {@code item} may be null.
     */
    record Orb(double range, int flightTicks, int lifeTicks, double radius, String item, OrbShot shot, OrbBlock block)
            implements CastSpec {
        public Orb {
            if (!(range > 0)) throw new IllegalArgumentException("orb range must be above 0, was " + range);
            if (flightTicks < 1) throw new IllegalArgumentException("orb flight_ticks must be 1 or more, was " + flightTicks);
            if (lifeTicks < 1) throw new IllegalArgumentException("orb life_ticks must be 1 or more, was " + lifeTicks);
            if (!(radius > 0)) throw new IllegalArgumentException("orb radius must be above 0, was " + radius);
            if (item != null && item.isBlank()) item = null;
            if (block == null && item == null) throw new IllegalArgumentException("orb item is required for an item body");
        }

        /** An item-bodied orb with a shot (D3's shape, before PR 2). */
        public Orb(double range, int flightTicks, int lifeTicks, double radius, String item, OrbShot shot) {
            this(range, flightTicks, lifeTicks, radius, item, shot, null);
        }

        /** An orb with no shot: it stands, and a beam into it does nothing (D2's shape). */
        public Orb(double range, int flightTicks, int lifeTicks, double radius, String item) {
            this(range, flightTicks, lifeTicks, radius, item, null, null);
        }
    }

    /**
     * A BLOCK-DISPLAY ORB BODY (YAML the orb's {@code body: block} with its {@code block:} section; Ben: "a Floating Lapis
     * block with glowing", 2026-11-23). {@code block} is a block id ({@code lapis_block}; the paper loader refuses one that
     * is not a block); {@code scale} its edge in blocks, centred on the body's position; {@code glow} the glow outline's
     * colour as {@code #RRGGBB}, OPTIONAL (null: no glow; Ben, 2026-11-23: "Remove the glow, it is excessive").
     *
     * <p>ITS LOOK AT REST (Ben, 2026-11-23: "Make it float up and down and spin slightly similar to a dropped item"; "Add a
     * few particles around the lapis crystal"). The MOTION IS THE BODY'S LOOK ONLY (the seat's ruling): the orb's rest
     * point does not move; every {@code beatTicks} while it rests the display's TRANSFORMATION is set to {@link #pose} (a
     * bob of {@code bobBlocks} over {@code bobPeriodTicks}, one turn per {@code turnTicks}), interpolated over the beat, and
     * {@code particles} (a visual id, optional) is presented at the rest point. 0 is "none" for each figure; a body with
     * any of them needs a beat above 0. All of them SEAT PLACEHOLDERS in the content.
     */
    record OrbBlock(String block, double scale, String glow, double bobBlocks, int bobPeriodTicks, int turnTicks,
                    int beatTicks, String particles) {
        public OrbBlock {
            if (block == null || block.isBlank()) throw new IllegalArgumentException("orb block is required for a block body");
            if (!(scale > 0) || Double.isInfinite(scale)) throw new IllegalArgumentException("orb block scale must be above 0, was " + scale);
            if (glow != null && glow.isBlank()) glow = null;
            if (glow != null && !glow.matches("#[0-9a-fA-F]{6}")) {
                throw new IllegalArgumentException("orb block glow must be a colour #RRGGBB, was " + glow);
            }
            if (!(bobBlocks >= 0) || Double.isInfinite(bobBlocks)) throw new IllegalArgumentException("orb block bob_blocks must be 0 or more, was " + bobBlocks);
            if (bobPeriodTicks < 0 || turnTicks < 0 || beatTicks < 0) {
                throw new IllegalArgumentException("orb block bob_period_ticks, turn_ticks and beat_ticks must be 0 or more");
            }
            if (bobBlocks > 0 && bobPeriodTicks == 0) throw new IllegalArgumentException("orb block bob_blocks needs a bob_period_ticks above 0");
            if (particles != null && particles.isBlank()) particles = null;
            if ((bobBlocks > 0 || turnTicks > 0 || particles != null) && beatTicks == 0) {
                throw new IllegalArgumentException("orb block motion or particles need a beat_ticks above 0");
            }
        }

        /** A still block: no motion, no particles (PR 2's shape). */
        public OrbBlock(String block, double scale, String glow) {
            this(block, scale, glow, 0, 0, 0, 0, null);
        }

        /** The glow colour as 0xRRGGBB; -1 for no glow. */
        public int glowRgb() {
            return glow == null ? -1 : Integer.parseInt(glow.substring(1), 16);
        }

        /** Whether the body has a look to keep up at rest: a beat. */
        public boolean animated() {
            return beatTicks > 0;
        }

        /**
         * The display's transformation {@code t} ticks into its rest: a translation and a turn (radians about the
         * vertical). The block model spans 0 to 1 from the display's position (its corner), and the display composes
         * {@code translation . rotate(yaw) . scale} (READ, {@code Transformation.compose}), so the model's centre
         * {@code (1/2, 1/2, 1/2)} lands at {@code translation + rotY(yaw)(scale/2, scale/2, scale/2)}. The translation is
         * chosen so that point is {@code (0, bob, 0)}: the block turns about its own centre and bobs straight up and down
         * over the display's position, the rest point. At {@code t = 0} it is the still centring, {@code -scale/2} each way.
         */
        public Pose pose(long t) {
            double bob = bobPeriodTicks == 0 ? 0 : bobBlocks * Math.sin(2 * Math.PI * t / bobPeriodTicks);
            double yaw = turnTicks == 0 ? 0 : 2 * Math.PI * (t % turnTicks) / turnTicks;
            double h = scale / 2;
            // rotY(yaw) of (h, h, h): x' = h cos + h sin, z' = -h sin + h cos (the JOML rotateY convention).
            double cx = h * Math.cos(yaw) + h * Math.sin(yaw);
            double cz = -h * Math.sin(yaw) + h * Math.cos(yaw);
            return new Pose(-cx, bob - h, -cz, yaw);
        }

        /** A display transformation: its translation, and its turn in radians about the vertical. */
        public record Pose(double tx, double ty, double tz, double yaw) {}
    }

    /**
     * WHAT AN ORB DOES WHEN HIS OWN BEAM MEETS IT (Lapis Crystal's D3, 2026-11-23; YAML the orb cast's {@code shot:}
     * block): it strikes every mob within {@code radius} of itself that it has a clear line to, each for
     * {@code percentByLevel} (by the throwing enchant's level) of the beam's AUTHORED damage, read from the beam's own
     * ability when it meets the orb, in {@code element}; {@code visual} (optional) is presented once at the orb.
     */
    record OrbShot(double radius, java.util.List<Double> percentByLevel, String element, String visual) {
        public OrbShot {
            if (!(radius > 0)) throw new IllegalArgumentException("orb shot radius must be above 0, was " + radius);
            if (percentByLevel == null || percentByLevel.isEmpty()) {
                throw new IllegalArgumentException("orb shot percent_by_level is required: one per level");
            }
            for (int i = 0; i < percentByLevel.size(); i++) {
                Double p = percentByLevel.get(i);
                if (p == null || !(p > 0) || p.isInfinite()) {
                    throw new IllegalArgumentException("orb shot percent_by_level at level " + (i + 1) + " must be above 0, was " + p);
                }
            }
            percentByLevel = java.util.List.copyOf(percentByLevel);
            if (element == null || element.isBlank()) throw new IllegalArgumentException("orb shot element is required");
            if (visual != null && visual.isBlank()) visual = null;
        }

        /** The percentage at {@code level} (1-based), clamped into the authored levels. */
        public double percentAt(int level) {
            return percentByLevel.get(Math.max(1, Math.min(level, percentByLevel.size())) - 1);
        }

        /** The damage one shot deals off a beam whose authored damage is {@code beamAmount}: amount x percent / 100. */
        public double amountFor(double beamAmount, int level) {
            return beamAmount * percentAt(level) / 100.0;
        }
    }
    record Melee(double reach, double arcDegrees) implements CastSpec {}
    /**
     * VANILLA'S OWN SHOT (YAML {@code type: vanilla}, 2026-11-22): the item's bow or crossbow shot, which vanilla draws,
     * loads and shoots. We NEVER cast it -- it is bound only to the {@code shot} trigger, which no input names -- and its
     * on_hit lands where vanilla's arrow lands ({@code CastExecutor.landVanillaShot}). {@code WeaponDefinition} refuses it
     * anywhere else.
     */
    record Vanilla() implements CastSpec {}

    /**
     * A TIMED WINDOW (YAML {@code type: window}; the seat's build brief, Solar Divergence part 2, W1, 2026-12-15). Casting
     * spends the cost and starts the cooldown as every ability does; then the window opens for {@code durationTicks} with
     * {@code charges} attacks ({@code core.ultimate.UltimateWindow}). Ben: <i>"The actual ability has a 10 second
     * duration. Casting it starts the timer and takes control of the ability stone right and left click casts."</i>
     *
     * <p>{@code barColor} is the bar's colour, an Adventure boss-bar colour name (the loader checks it). <b>The engine never
     * executes one</b>: the stone opens the window ({@code StoneCaster}), and the engine's arm throws, as a summon's does.
     *
     * <p>{@code launch} (PR 2, L1 and L4): the launch and the float in Ben's units, or null for a window with no launch, in
     * which a jump is only a jump and RIGHT never fires.
     *
     * <p>{@code attack} (part 3, F1 to F5): what a right click in the launch fires, the fireball and the crash, or null for
     * a window whose fire spends a charge and does nothing more (part 2's shape). An attack needs a launch: it is fired
     * only in one.
     */
    record Window(int durationTicks, int charges, String barColor, Launch launch, Attack attack) implements CastSpec {
        public Window {
            if (durationTicks <= 0) throw new IllegalArgumentException("a window needs duration_ticks above 0, was " + durationTicks);
            if (charges <= 0) throw new IllegalArgumentException("a window needs charges above 0, was " + charges);
            if (barColor == null || barColor.isBlank()) throw new IllegalArgumentException("a window must name its bar_color");
            if (attack != null && launch == null) {
                throw new IllegalArgumentException("a window's attack is fired in its launch: give the window a 'launch:'");
            }
        }

        /** A window with no attack (part 2's shape). THE NEW FIELD WENT ON THE END, the ladder's rule. */
        public Window(int durationTicks, int charges, String barColor, Launch launch) {
            this(durationTicks, charges, barColor, launch, null);
        }

        /** A window with no launch. */
        public Window(int durationTicks, int charges, String barColor) {
            this(durationTicks, charges, barColor, null);
        }

        /**
         * THE ATTACK (YAML {@code attack:}; the seat's build brief, Solar Divergence part 3, F1 to F5, 2026-12-15). Ben:
         * <i>"Right clicking the ability stone while in this jump shoots a fire ball in the direct the player is looking,
         * dealing massive damage. After the fire ball lands, the player crashes towards where the fireball landed dealing
         * another instance of damage."</i> Both bursts deal the ability's own element.
         */
        public record Attack(Fireball fireball, Crash crash) {
            public Attack {
                if (fireball == null) throw new IllegalArgumentException("an attack needs its 'fireball:'");
                if (crash == null) throw new IllegalArgumentException("an attack needs its 'crash:'");
            }
        }

        /**
         * THE FIREBALL (F1, F2): straight, no gravity, from his eye down his look, for {@code rangeBlocks} at {@code speed}
         * blocks a tick; where it stops it bursts, {@code damage} within {@code radius} blocks, as Solar Flare's shot does.
         * {@code trail}, {@code item}, {@code bodyScale} and {@code castVisual} are its look; {@code pulse} is the burst's
         * visual (each nullable but {@code item}). PRE-RULED (F1): the flight takes a lifetime in ticks, so the range must be
         * a whole number of ticks at the speed, and {@link #lifetimeTicks} is it.
         */
        public record Fireball(double rangeBlocks, double speed, String trail, String item, double bodyScale,
                               String castVisual, double radius, String pulse, double damage) {
            public Fireball {
                if (!(rangeBlocks > 0 && Double.isFinite(rangeBlocks))) {
                    throw new IllegalArgumentException("a fireball needs range_blocks above 0, was " + rangeBlocks);
                }
                if (!(speed > 0 && Double.isFinite(speed))) {
                    throw new IllegalArgumentException("a fireball needs speed above 0, was " + speed);
                }
                double ticks = rangeBlocks / speed;
                if (Math.abs(ticks - Math.rint(ticks)) > 1e-9) {
                    throw new IllegalArgumentException("a fireball's range_blocks " + rangeBlocks + " at speed " + speed
                            + " is " + ticks + " ticks of flight: it must be a whole number of ticks");
                }
                if (!(radius > 0 && Double.isFinite(radius))) {
                    throw new IllegalArgumentException("a fireball needs radius above 0, was " + radius);
                }
                if (!(damage > 0 && Double.isFinite(damage))) {
                    throw new IllegalArgumentException("a fireball needs damage above 0, was " + damage);
                }
            }

            /** The flight's lifetime: range / speed, a whole number by the record's own check. */
            public int lifetimeTicks() {
                return (int) Math.rint(rangeBlocks / speed);
            }
        }

        /**
         * THE CRASH (F4, F5): he is carried toward the fireball's point at {@code speedBlocks} a tick; where he comes to
         * rest it bursts at his feet, {@code damage} within {@code radius} blocks. {@code pulse} is the blast's visual, or
         * null for none.
         */
        public record Crash(double speedBlocks, double radius, double damage, String pulse) {
            public Crash {
                if (!(speedBlocks > 0 && Double.isFinite(speedBlocks))) {
                    throw new IllegalArgumentException("a crash needs speed_blocks above 0, was " + speedBlocks);
                }
                if (!(radius > 0 && Double.isFinite(radius))) {
                    throw new IllegalArgumentException("a crash needs radius above 0, was " + radius);
                }
                if (!(damage > 0 && Double.isFinite(damage))) {
                    throw new IllegalArgumentException("a crash needs damage above 0, was " + damage);
                }
            }
        }

        /**
         * THE LAUNCH AND THE FLOAT, IN BEN'S UNITS (YAML {@code launch:}; PR 2, L1 and L4). Ben: <i>"jump very high (about
         * 8 blocks)"</i>; the float sinks <i>"2 blocks"</i> and he can steer <i>"2"</i>; <i>"1.5 seconds works"</i>.
         * {@code core.ultimate.LaunchPlan} solves them into attribute values; content never carries those.
         */
        public record Launch(double heightBlocks, int floatTicks, double floatSinkBlocks, double floatSteerBlocks) {
            public Launch {
                if (!(heightBlocks > 0)) throw new IllegalArgumentException("a launch needs height_blocks above 0, was " + heightBlocks);
                if (floatTicks <= 0) throw new IllegalArgumentException("a launch needs float_ticks above 0, was " + floatTicks);
                if (!(floatSinkBlocks > 0)) throw new IllegalArgumentException("a launch needs float_sink_blocks above 0, was " + floatSinkBlocks);
                if (!(floatSteerBlocks > 0)) throw new IllegalArgumentException("a launch needs float_steer_blocks above 0, was " + floatSteerBlocks);
            }
        }
    }

    /**
     * THE BODY LEFT BEHIND (YAML {@code type: decoy}; update 7's Levitate, the seat's O1 to O12, 2026-12-21). BEN: "Goes
     * invisible and untargetable for 8s and gains speed and jump boost. The new part is mobs target 'your body' (The armor
     * stand you leave behind) as a sort of taunt. you don't take damage from the armor stand. It acts solely as a lure to
     * mobs." For {@code durationTicks} he is invisible, hidden from every ordinary mob, faster by {@code speedBonus} (a
     * MULTIPLY_SCALAR_1 amount: 1.4 is +140%) and given Jump Boost {@code jumpBoostLevel} (2 is Jump Boost II, amplifier 1);
     * an armour stand stands where he cast, and every {@code lurePeriodTicks} each ordinary mob within {@code lureRadius}
     * blocks of it is turned on it. {@code groundDrop} (AMENDMENT 1's A5, 2026-12-22): the body stands on the first solid
     * ground straight below him within that many blocks ({@code Decoys#standAt}), else where he is. {@code castVisual} is presented at the cast and {@code endVisual} where the body stood
     * when it ends (both optional visual ids, resolved by ContentValidator).
     *
     * <p><b>The engine never executes one</b>: the Ability Stone hands it to the decoy service after the cast is charged
     * ({@code StoneCaster}), as a window is; the engine's arm throws. Every number is the file's: none is in Java.
     */
    record Decoy(int durationTicks, double speedBonus, int jumpBoostLevel, double lureRadius, int lurePeriodTicks,
                 double groundDrop, String castVisual, String endVisual, List<EffectSpec> onEnd) implements CastSpec {

        /** A decoy whose end fires nothing: Levitate as authored. Its effects come only from an aspect's add_on_end. */
        public Decoy(int durationTicks, double speedBonus, int jumpBoostLevel, double lureRadius, int lurePeriodTicks,
                     double groundDrop, String castVisual, String endVisual) {
            this(durationTicks, speedBonus, jumpBoostLevel, lureRadius, lurePeriodTicks, groundDrop, castVisual, endVisual,
                    List.of());
        }

        /**
         * The same decoy with {@code effects} fired AT THE BODY when it ends, after its own (update 7's Time Bomb, P2; the
         * add_on_land family). {@code AspectApplication} builds it; which ends fire them is {@code Decoys.firesOnEnd}.
         */
        public Decoy withOnEnd(List<EffectSpec> effects) {
            List<EffectSpec> all = new java.util.ArrayList<>(onEnd);
            all.addAll(effects);
            return new Decoy(durationTicks, speedBonus, jumpBoostLevel, lureRadius, lurePeriodTicks, groundDrop, castVisual,
                    endVisual, all);
        }

        public Decoy {
            onEnd = onEnd == null ? List.of() : List.copyOf(onEnd);
            if (!(groundDrop >= 0) || Double.isInfinite(groundDrop)) {
                throw new IllegalArgumentException("a decoy's ground_drop must be 0 or more, was " + groundDrop);
            }
            if (durationTicks <= 0) throw new IllegalArgumentException("a decoy needs duration_ticks above 0, was " + durationTicks);
            if (!(speedBonus >= 0) || Double.isInfinite(speedBonus)) {
                throw new IllegalArgumentException("a decoy's speed_bonus must be 0 or more, was " + speedBonus);
            }
            if (jumpBoostLevel < 0) throw new IllegalArgumentException("a decoy's jump_boost_level must be 0 or more, was " + jumpBoostLevel);
            if (!(lureRadius > 0) || Double.isInfinite(lureRadius)) {
                throw new IllegalArgumentException("a decoy's lure_radius must be above 0, was " + lureRadius);
            }
            if (lurePeriodTicks <= 0) throw new IllegalArgumentException("a decoy needs lure_period_ticks above 0, was " + lurePeriodTicks);
        }
    }

    /**
     * FASTER RANGED WEAPONS FOR A TIME (YAML {@code type: rapid_fire}; Gunslinger, 2026-12-24). BEN: "Increases rate of fire of
     * all ranged weapons by 50%", "lasts 6 seconds". For {@code durationTicks} his bows and slingshots draw {@code 1 + bonus}
     * times as fast and his crossbows' shot cooldowns are divided by it ({@link RapidFire}). {@code castVisual} is presented
     * at him at the cast and {@code endVisual} when it runs out (both optional visual ids, resolved by ContentValidator).
     *
     * <p><b>The engine never executes one</b>: the Ability Stone hands it to the rapid-fire service after the cast is charged
     * ({@code StoneCaster}), as a decoy is; the engine's arm throws. Every number is the file's: none is in Java.
     */
    record RapidFire(int durationTicks, double bonus, String castVisual, String endVisual) implements CastSpec {
        public RapidFire {
            if (durationTicks <= 0) throw new IllegalArgumentException("a rapid_fire needs duration_ticks above 0, was " + durationTicks);
            if (!(bonus > 0) || Double.isInfinite(bonus)) {
                throw new IllegalArgumentException("a rapid_fire's bonus must be above 0 (0.5 is +50%), was " + bonus);
            }
        }
    }

    /**
     * THE SUMMON CAST (the Summoner slice, 3a; D2 and D6): {@code type: summon} with {@code summon: <id>}, naming a file in
     * {@code content/summons/}. <b>The engine never executes one.</b> A summon cast is decided by the summon service
     * BEFORE the cast is charged, because a refusal at the cap (D6) costs no mana and starts no cooldown; the engine's
     * arm for it throws, so a summon cast that reaches the engine is a wiring defect, named.
     */
    record Summon(String summonId) implements CastSpec {
        /** A summon whistle does not end a blink (Ben). */
        @Override public boolean endsBlink() {
            return false;
        }

        public Summon {
            if (summonId == null || summonId.isBlank()) {
                throw new IllegalArgumentException("a summon cast must name its summon ('summon: <id>')");
            }
        }
    }

    /**
     * THE LEFT CLICK'S ORDER (the Summoner slice, 4c; D5 as ruled): {@code type: direct_summon} with {@code reach: <blocks>}
     * (required; placeholder 32 in content). The first MOB on the caster's ray, within reach, becomes the DIRECTED target of
     * HIS summon of this weapon; air, a player, or nothing of his alive: nothing, silently. Like {@link Summon}, the engine
     * never runs one: the summon service picks before the cast is charged.
     */
    record DirectSummon(double reach) implements CastSpec {
        /** The whistle's left click, likewise. */
        @Override public boolean endsBlink() {
            return false;
        }

        public DirectSummon {
            if (!(reach > 0 && Double.isFinite(reach))) {
                throw new IllegalArgumentException("a direct_summon's reach must be more than 0 blocks, was " + reach);
            }
        }
    }
    /**
     * A straight line to the first thing in the way. {@code beam} is a visual id drawn ALONG each
     * chunk-column segment as the ray walks it, or null for a bare ray that draws nothing between
     * the muzzle and the impact.
     *
     * <p>{@code beam} is OPTIONAL and defaults to absent, which is what makes it not a change to
     * {@code solar_lance}: it specifies no beam, gets null, and behaves byte-identically to before
     * this field existed. Exactly the ladder {@link Projectile} uses for {@code trail} and
     * {@code item}, and for the same reason -- the convenience constructor drops the TAIL, so a
     * reader counting arguments never has to work out which field was omitted.
     *
     * <p><b>A BEAM IS A SEGMENT, AND THAT IS WHY IT IS NOT AN on_hit VISUAL.</b> The nearest
     * existing thing, {@code EffectSpec.Visual}, presents at a POINT -- it would draw a puff at one
     * end of the shot instead of a line down it. Same shape as the {@code throw_embers} trap the
     * Flint Staff hit: the closest available mechanism has the wrong GEOMETRY, and reaching for it
     * produces something that looks like a bug rather than failing loudly.
     */
    record Ray(double range, String beam, boolean pierce, double tolerance) implements CastSpec {

        /**
         * <b>{@code pierce} AND {@code tolerance}, 2026-11-21 (the seat's brief, the Knell Beam, rulings 1 and 2).</b>
         * Both default OFF, and a ray with both off walks exactly as every ray did before them (on
         * {@code CombatWorld.castRay}, stopping at the first body or block it meets).
         *
         * <ul>
         *   <li>{@code pierce}: the walk goes on past a body, to the range or the first block. Every body it strikes
         *       is struck ONCE (a set of struck ids carried across chunk-column hops) and takes the same {@code on_hit},
         *       nearest first.</li>
         *   <li>{@code tolerance}, in BLOCKS: a body is struck when the line meets its box grown by this much on every
         *       side, the Knell mob's geometry ({@code BeamLine.meets}). 0 is the exact box, as the default ray tests.
         *       A margin hit behind a block is refused: the line is clipped at the first block, and a body struck only
         *       in its margin needs a clear sight line from the line to it.</li>
         * </ul>
         */
        public Ray {
            if (!(tolerance >= 0 && Double.isFinite(tolerance))) {
                throw new IllegalArgumentException("a ray's tolerance must be 0 or more blocks, was " + tolerance);
            }
        }

        /** A ray that stops at the first body, tested on its exact box: every ray before the Knell Beam. */
        public Ray(double range, String beam) {
            this(range, beam, false, 0.0);
        }

        /**
         * A ray that draws nothing between muzzle and impact -- what {@code solar_lance} is, and
         * what every ray in this repo was before a beam could be named.
         */
        public Ray(double range) {
            this(range, null);
        }

        /** Whether this ray walks the sweep (pierce or tolerance) rather than the plain first-hit trace. */
        public boolean sweeps() {
            return pierce || tolerance > 0;
        }
    }
    /**
     * A body arcing under gravity until it hits something. {@code trail} is a visual id presented
     * at the projectile's live position once per tick of flight, or null for a bare projectile
     * that leaves nothing.
     *
     * <p>{@code trail} is OPTIONAL and defaults to absent, which is what makes it not a change to
     * the weapons that do not ask for one: {@code hunters_bow} (deleted 2026-11) and {@code ember_staff} (deleted 2026-11) specify no
     * trail, get null, and behave byte-identically to before this field existed. The field is here
     * because {@link io.github.butterflysmp.rpg.core.combat.ProjectileFlight} has ALWAYS presented
     * a trail every step -- there was simply no way for the schema to produce anything but null,
     * and the call site's {@code // a bare projectile leaves no trail} read as a decision when it
     * was the only value available.
     *
     * <p>{@code item} is a material id RENDERED AS THE PROJECTILE'S BODY -- a real item entity
     * driven to the positions this flight computes, un-pickup-able, removed when the bolt resolves.
     * Also optional, and absent for the same two dev weapons.
     *
     * <p>The two are independent on purpose. A trail without a body is what the Flint Staff shipped
     * as one slice earlier; a body without a trail is a silent thrown rock. Neither implies the
     * other, so neither defaults from the other.
     */
    record Projectile(double speed, double gravity, int maxLifetimeTicks, String trail, String item,
                      Homing homing, String body, Spread spread, int fuseTicks, Pulses burst,
                      double bodyScale, Salvo salvo, double drag) implements CastSpec {

        /**
         * THE SHAPE WITHOUT {@code drag} (the Ranger rework's N4, 2026-12-05): every projectile before it, which flies with
         * none ({@code ProjectileFlight.NO_DRAG}).
         */
        public Projectile(double speed, double gravity, int maxLifetimeTicks, String trail, String item, Homing homing,
                          String body, Spread spread, int fuseTicks, Pulses burst, double bodyScale, Salvo salvo) {
            this(speed, gravity, maxLifetimeTicks, trail, item, homing, body, spread, fuseTicks, burst, bodyScale, salvo,
                    io.github.butterflysmp.rpg.core.combat.ProjectileFlight.NO_DRAG);
        }

        /**
         * SHOTS ONE AFTER ANOTHER (Solar Flare, Ben 2026-11-28 via the seat's N1: "I want 3 fireballs one after another",
         * ".5 seconds" apart, each following his aim "yes" at the moment it leaves): {@code count} shots, the first on the
         * cast's tick and each next {@code intervalTicks} after it on the server's tick, each down the aim read ON HIS OWN
         * THREAD on its own tick (the first: the cast's aim). One cost, one cooldown and one crit for all of them: the
         * caster is frozen at the cast, as every burst shot's is.
         *
         * <p><b>NOT A VOLLEY, READ (CC'S CALL, the seat's N1 said use the volley if it carries a per-shot aim read).</b>
         * {@code CastExecutor.volley} does re-read the aim per shot, but it also rebuilds the WHOLE {@code Caster} per
         * shot (a fresh crit roll, the gear score and behaviours re-read: "a burst the player steers"), and its shots
         * are booked with {@code scheduleOn}, a link no run holds, so no removal path can end the ones still to come. N1
         * rules one crit at the cast and every pending shot ended by the pulses' removal path. So a salvo rides the
         * pulses' own scheduling ({@code CastExecutor.bookOnCaster}) inside the burst's run, and is allowed ONLY with a
         * {@code burst} (that run is where the removal path finds it), and never with a {@code spread} (no ruling
         * combines a fan with a salvo).
         */
        public record Salvo(int count, int intervalTicks) {
            public Salvo {
                if (count < 1) throw new IllegalArgumentException("a salvo's count must be 1 or more, was " + count);
                // The scheduler cannot defer by less than a tick (the volley's own reason).
                if (intervalTicks < 1) {
                    throw new IllegalArgumentException("a salvo's interval_ticks must be 1 or more, was " + intervalTicks);
                }
            }
        }

        /** Every projectile before the salvo (2026-11-28): none. THE NEW FIELD WENT ON THE END, the ladder's rule. */
        public Projectile(double speed, double gravity, int maxLifetimeTicks, String trail, String item,
                          Homing homing, String body, Spread spread, int fuseTicks, Pulses burst, double bodyScale) {
            this(speed, gravity, maxLifetimeTicks, trail, item, homing, body, spread, fuseTicks, burst, bodyScale, null);
        }

        /**
         * <b>{@code item} AND {@code body} ARE MUTUALLY EXCLUSIVE, AND IT IS ENFORCED HERE RATHER
         * THAN TRUSTED.</b> A bolt has one body. {@code item} renders a dropped ITEM driven along
         * the flight; {@code body} renders a real projectile ENTITY of the named kind -- an ARROW,
         * oriented along its travel, or a FIREBALL (LEGACY-B) -- with every interaction it would
         * normally have switched off. Authoring both is a content mistake with
         * no sensible resolution -- whichever the flight picked, the other field would silently do
         * nothing.
         *
         * <p><b>{@code body} IS THE TAIL FIELD EVEN THOUGH {@code homing} IS OLDER</b>, because the
         * ladder's rule is that each convenience constructor drops the TAIL and never a middle
         * field. Putting {@code body} beside {@code item}, where it reads more naturally, would
         * have renumbered every existing call site and broken the property that a reader counting
         * arguments never has to work out which one was omitted.
         *
         * <p><b>The values are judged in {@code core}; PRESENCE is judged in the schema.</b> Same
         * split {@link Homing} uses -- {@code AbilitySchema} asks a question about a file, this asks
         * whether the combination means anything, and a unit test reaches this without a server.
         */
        public Projectile {
            // N4 (2026-12-05): drag is vanilla's per-tick velocity multiplier (its arrow's 0.99), or 0 for none. Outside
            // that is a content bug, refused by name; written as !(in range) so NaN is refused too.
            if (!(drag == 0.0 || (drag > 0.0 && drag <= 1.0))) {
                throw new IllegalArgumentException("drag must be 0 (none) or in (0, 1], was " + drag);
            }
            if (item != null && body != null) {
                throw new IllegalArgumentException(
                        "a projectile cast declares ONE body: 'item: " + item + "' and 'body: "
                                + body + "' are mutually exclusive");
            }
            // A FUSED PROJECTILE (the seat's F1, 2026-11-26, the Blast Fungus): fuse_ticks above 0 makes the flight rest on
            // a block instead of ending there, end when the fuse runs out (counted from the THROW), and end at once on
            // touching a mob in flight (core FuseRules). 0 is every projectile before it: unchanged.
            if (fuseTicks < 0) throw new IllegalArgumentException("fuse_ticks must be 0 (none) or more, was " + fuseTicks);
            if (fuseTicks > 0 && homing != null) {
                throw new IllegalArgumentException("a fused projectile cannot also home: a chunk that rests has nothing to"
                        + " chase with, and no ruling covers a seeking fuse");
            }
            if (fuseTicks > 0 && body != null) {
                throw new IllegalArgumentException("a fused projectile's body is an ITEM ('item:'), not 'body: " + body
                        + "': only an item body is held still at rest (CombatWorld.driveMarker with a zero step)");
            }
            // THE BURST (Solar Flare, the seat's F3, 2026-11-27): where the shot stops (a mob, a block, or the end of its
            // range) ONE pulse front goes out from that point -- Smolder's own record, its own ring, its own struck set --
            // and the ability's on_hit is what that ring lands, in place of a hit where the shot stopped. One front: a
            // burst of several pulses has no ruling. A fused chunk already goes off its own way (F1 of the Blast Fungus).
            if (burst != null && burst.count() != 1) {
                throw new IllegalArgumentException("a projectile's burst is ONE pulse front (count 1), was count "
                        + burst.count() + ": no ruling covers a shot that bursts more than once");
            }
            if (burst != null && fuseTicks > 0) {
                throw new IllegalArgumentException("a fused projectile cannot also burst: its chunk goes off on its fuse"
                        + " (FusedPayload), and no ruling combines the two");
            }
            // THE SCALED BODY (Solar Flare, F9): an ITEM body drawn at this scale (a display entity, CombatWorld
            // .spawnDisplayMarker). 0 is none: the dropped item every item body was before. Only an item can be scaled.
            if (!(bodyScale >= 0) || Double.isInfinite(bodyScale)) {
                throw new IllegalArgumentException("body_scale must be 0 (none) or a finite positive scale, was " + bodyScale);
            }
            if (salvo != null && burst == null) {
                throw new IllegalArgumentException("a salvo needs a 'burst:': its pending shots live in the burst's run,"
                        + " which is how a death, a quit or a clear ends them (N1)");
            }
            if (salvo != null && spread != null) {
                throw new IllegalArgumentException("a salvo cannot also spread: no ruling combines a fan with shots one"
                        + " after another");
            }
            // A POLYGON SPREAD (the seat's G3, 2026-12-22, the Blast Fungus; Ben: "land in a triangle/square/pentagon/
            // hexagon in front of the player"): each chunk is thrown to come DOWN on a corner, so it must come down (gravity
            // above 0) and stay where it lands (a fuse). Anything else has no landing to plan, and is refused by name.
            if (spread != null && spread.polygon()) {
                if (fuseTicks < 1) {
                    throw new IllegalArgumentException("a polygon spread lands its bodies on its corners, so it needs a fused"
                            + " projectile ('fuse_ticks:') that rests where it lands");
                }
                if (!(gravity > 0)) {
                    throw new IllegalArgumentException("a polygon spread needs gravity above 0 to come down on its corners,"
                            + " was " + gravity);
                }
            }
            if (bodyScale > 0 && item == null) {
                throw new IllegalArgumentException("body_scale " + bodyScale + " scales an ITEM body, and this projectile"
                        + " declares no 'item:'" + (body == null ? "" : " (it declares 'body: " + body + "')"));
            }
        }

        /** Whether this projectile carries a fuse (F1): it rests on a block and goes off on its fuse or on a mob. */
        public boolean fused() {
            return fuseTicks > 0;
        }

        /**
         * Every projectile before the burst and the scaled body (2026-11-27): neither. THE NEW FIELDS WENT ON THE END,
         * the ladder's rule.
         */
        public Projectile(double speed, double gravity, int maxLifetimeTicks, String trail, String item,
                          Homing homing, String body, Spread spread, int fuseTicks) {
            this(speed, gravity, maxLifetimeTicks, trail, item, homing, body, spread, fuseTicks, null, 0.0);
        }

        /**
         * Every projectile before the fuse (2026-11-26): no fuse. THE NEW FIELD WENT ON THE END, the ladder's rule.
         */
        public Projectile(double speed, double gravity, int maxLifetimeTicks, String trail, String item,
                          Homing homing, String body, Spread spread) {
            this(speed, gravity, maxLifetimeTicks, trail, item, homing, body, spread, 0);
        }

        /**
         * A projectile that fires ONE body down the aim vector -- every projectile in this repo
         * before the Dragon's Breath, and the shape any weapon keeps by simply not authoring a
         * {@code spread} block.
         *
         * <p>THE NEW FIELD WENT ON THE END, WHICH IS THE LADDER'S OWN RULE rather than a
         * preference, and it is the third time this record has applied it. Each convenience
         * constructor drops the TAIL, never a middle field, so a reader counting arguments never
         * has to work out which one was omitted. {@code spread} reads more naturally beside
         * {@code homing} -- they are the two blocks that shape a flight -- and putting it there
         * would have renumbered every existing call site.
         */
        public Projectile(double speed, double gravity, int maxLifetimeTicks, String trail, String item,
                          Homing homing, String body) {
            this(speed, gravity, maxLifetimeTicks, trail, item, homing, body, null);
        }

        /**
         * A projectile with a homing block and an ITEM body -- the canonical form until the arrow
         * body arrived, and what every existing call site still constructs.
         */
        public Projectile(double speed, double gravity, int maxLifetimeTicks, String trail, String item,
                          Homing homing) {
            this(speed, gravity, maxLifetimeTicks, trail, item, homing, null);
        }

        /**
         * A projectile that flies where it was aimed -- every projectile in this repo before the
         * Dragon's Plume, and the shape any weapon keeps by simply not authoring a homing block.
         *
         * <p>THE NEW FIELD WENT ON THE END, WHICH IS THE LADDER'S OWN RULE rather than a
         * preference: each convenience constructor drops the TAIL, never a middle field, so a
         * reader counting arguments never has to work out which one was omitted. That is also why
         * this rung exists at all -- the five-argument form was the canonical constructor until
         * {@code homing} arrived, and it keeps working unchanged.
         */
        public Projectile(double speed, double gravity, int maxLifetimeTicks, String trail, String item) {
            this(speed, gravity, maxLifetimeTicks, trail, item, null);
        }

        /**
         * A projectile with a trail but NO RENDERED BODY -- what the Flint Staff was between the
         * trail landing and the body landing, and what any projectile that wants particles without
         * an entity still is.
         */
        public Projectile(double speed, double gravity, int maxLifetimeTicks, String trail) {
            this(speed, gravity, maxLifetimeTicks, trail, null, null);
        }

        /**
         * A projectile with neither -- every call site that predates both fields, and both dev
         * weapons. The same optional-argument ladder {@code AbilityDefinition} uses for its
         * authored description: each convenience constructor drops the TAIL, never a middle field,
         * so a reader counting arguments never has to work out which one was omitted.
         */
        public Projectile(double speed, double gravity, int maxLifetimeTicks) {
            this(speed, gravity, maxLifetimeTicks, null, null, null);
        }

        /**
         * This projectile at another launch speed, every other field kept: the bow engine's release at a force below 1
         * (the Ranger rework, T4, 2026-12-05: the speed is the authored value x the force, as vanilla's arrow's is).
         */
        public Projectile withSpeed(double newSpeed) {
            return new Projectile(newSpeed, gravity, maxLifetimeTicks, trail, item, homing, body, spread, fuseTicks, burst,
                    bodyScale, salvo, drag);
        }

        /**
         * This projectile at another launch speed AND wearing another item as its body, every other field kept: one
         * slingshot shot (S5, 2026-12-06), whose speed is its ammunition's power and whose look is the item it spent.
         */
        public Projectile withShot(double newSpeed, String newItem) {
            return new Projectile(newSpeed, gravity, maxLifetimeTicks, trail, newItem, homing, body, spread, fuseTicks,
                    burst, bodyScale, salvo, drag);
        }

        /** This projectile with another spread, every other field kept: a SPREAD_COUNT tune (Rapid Growth, 2026-12-22). */
        public Projectile withSpread(Spread newSpread) {
            return new Projectile(speed, gravity, maxLifetimeTicks, trail, item, homing, body, newSpread, fuseTicks, burst,
                    bodyScale, salvo, drag);
        }
    }

    /**
     * A projectile that STEERS toward a mob in flight. Null on a {@link Projectile} means the body
     * flies where it was aimed, which is every projectile this repo shipped before the Dragon's
     * Plume.
     *
     * <p>{@code lerp} is how far the flight turns toward its target each tick -- the direction is
     * blended {@code lerp} of the way from where the bolt is going to where the target is, then
     * renormalised. {@code activationBlocks} is how far from the SPAWN POINT the bolt flies
     * ballistically before it starts steering at all. {@code searchRadius} is how far it looks for
     * something to chase, re-chosen every tick.
     *
     * <h2>THE THREE NUMBERS ARE ANOTHER GAME'S, AND THIS TYPE DOES NOT JUDGE THEM</h2>
     *
     * <p>{@code PLAN-dragons-plume.md} §5 carries them as <b>INHERITED AND UNJUDGED</b> with a gate
     * row each -- 0.65, 15 blocks and 10 blocks, tuned against a weapon that fired an instant fan of
     * three rather than a charged release of five. <b>Nothing here is a ruling about their values</b>,
     * and the record deliberately holds no defaults: a caller states all three or authors no homing.
     *
     * <p><b>AND THE SEARCH RADIUS CROSSED A SHAPE CHANGE, WHICH THE NUMBER DOES NOT SHOW.</b> The
     * old repo's search was {@code getNearbyEntities(10, 10, 10)} -- a <b>20x20x20 BOX</b>, whose
     * corner is {@code sqrt(3) x 10 = 17.32} blocks out. {@link
     * io.github.butterflysmp.rpg.core.combat.CombatWorld#combatantsNear} is a <b>SPHERE</b>. So the
     * same {@code 10} is a strictly smaller search everywhere except along the axes, and
     * <b>a number carried across a shape change is not the same number.</b>
     *
     * <h2>THE VALIDATION THIS RECORD OWED IS NOW HERE, BECAUSE THE CASE BECAME REACHABLE</h2>
     *
     * <p>This section used to say the guard was <b>unreachable</b> -- <i>"no content authors a
     * homing block, because the YAML key does not exist yet"</i> -- and that it was OWED at the
     * schema slice. <b>That slice is this one.</b> {@code AbilitySchema} now reads a
     * {@code homing:} block, so every value below is authorable by anyone editing a yml, and the
     * compact constructor is no longer a dead catch.
     *
     * <p><b>NO BUNDLED CONTENT REACHES ANY OF THESE ARMS, AND IT IS SAID HERE SO THE NEXT READER
     * DOES NOT ASSUME PRODUCTION COVERS THEM.</b> Shipped weapons either author no homing block at
     * all or author three sane numbers. <b>The only exercise these arms get is
     * {@code CastSpecHomingTest}, which CAUSES each condition</b> rather than asserting the arm
     * exists -- and {@code AbilityLoaderTest} which causes them through a real YAML walk and reads
     * the named, skipped file back out of the log.
     *
     * <h2>WHAT IS REFUSED, AND WHY EACH ONE IS SILENT RATHER THAN LOUD</h2>
     *
     * <p><b>Every one of these produces a homing block that resolves perfectly and homes at
     * nothing</b>, which is the failure mode {@code CLAUDE.md} names: a tooltip -- or here, a
     * content file -- advertising a mechanism the player never receives, with nothing going red.
     *
     * <pre>
     * lerp             must be in (0, 1]
     *                    &lt;= 0   no turn at all, and NEGATIVE steers AWAY from the target
     *                    &gt;  1   blends PAST the target direction and mirrors; it oscillates
     *
     * activationBlocks must be &gt;= 0
     *                    &lt;  0   MEASURED IN {@code ProjectileFlight.steer}: the gate is
     *                           {@code distanceSquared(spawn) < activation * activation}, so the
     *                           SIGN IS SQUARED AWAY and -15 behaves exactly like +15. A number
     *                           that silently means its own opposite is worth refusing at the door.
     *
     * searchRadius     must be &gt; 0
     *                    &lt;= 0   {@code combatantsNear} finds nothing, forever
     * </pre>
     *
     * <p><b>The tests are written as positive assertions, which also refuses NaN for free</b> --
     * every comparison against NaN is false, so {@code lerp: nan} fails {@code lerp > 0} and is
     * named rather than flying a bolt whose direction is undefined.
     *
     * <p><b>The loader's half is PRESENCE, not range</b>, and the two halves are deliberately in
     * different places: {@code AbilitySchema} requires all three keys because this record
     * <i>holds no defaults</i> (above), and this constructor judges the values because a value rule
     * belongs where a unit test reaches it without a server.
     */
    record Homing(double lerp, double activationBlocks, double searchRadius) {

        public Homing {
            if (!(lerp > 0 && lerp <= 1)) {
                throw new IllegalArgumentException("homing lerp must be in (0, 1] -- got " + lerp
                        + ". At or below zero the bolt never turns (and a negative one turns AWAY"
                        + " from its target); above one it blends past the target direction and"
                        + " oscillates. Either way the homing block resolves and does nothing.");
            }
            if (!(activationBlocks >= 0)) {
                throw new IllegalArgumentException("homing activation_blocks must be >= 0 -- got "
                        + activationBlocks + ". ProjectileFlight.steer compares"
                        + " distanceSquared(spawn) against activation * activation, so a NEGATIVE"
                        + " activation is squared into its own positive twin and silently behaves"
                        + " like " + Math.abs(activationBlocks) + ".");
            }
            if (!(searchRadius > 0)) {
                throw new IllegalArgumentException("homing search_radius must be > 0 -- got "
                        + searchRadius + ". combatantsNear on a radius at or below zero finds"
                        + " nothing, forever, so the bolt never acquires a target.");
            }
        }
    }

    /**
     * A projectile that leaves the muzzle as SEVERAL bodies at once, in a ring around the aim.
     * Null on a {@link Projectile} means one body down the aim vector, which is every projectile
     * this repo shipped before the Dragon's Breath.
     *
     * <p>{@code count} is the TOTAL number of payloads. One flies down the aim vector; the
     * remaining {@code count - 1} are spaced evenly around a ring {@code angleDegrees} off-axis,
     * in the SHOOTER'S VIEW PLANE. <b>The hexagon falls out of {@code 7 - 1 = 6}</b> rather than
     * being a second authored number that could disagree with the first.
     *
     * <h2>WHY A FIELD HERE AND NOT A SEVENTH {@link CastSpec} MEMBER</h2>
     *
     * <p>{@link Volley} is the nearest existing thing and is not this: it repeats a cast over TIME
     * and <i>"re-reads its caster before every shot -- fresh aim, fresh crit roll, fresh price"</i>,
     * which is a burst the player steers. <b>A spread is the opposite: one decision, delivered
     * seven ways, in one frame.</b>
     *
     * <p>That record's own javadoc names the trap this field avoids -- it asks the next person
     * wanting a new shape to reuse rather than propose <i>"a seventh member of a sealed interface
     * that did not need one."</i> <b>A field composes; a member does not.</b> As a field it sits
     * beside {@code speed}, {@code gravity}, {@code trail}, {@code body} and the absent
     * {@code homing}, so <b>a spread of HOMING arrows is expressible with no second mechanism</b>,
     * and {@link CastSpec#minimumCooldownTicks}'s exhaustive switch needs no new arm.
     *
     * <h2>WHAT IS REFUSED, AND WHY EACH ONE IS SILENT RATHER THAN LOUD</h2>
     *
     * <p><b>Every one of these produces a spread block that resolves perfectly and spreads
     * nothing</b> -- {@link Homing}'s own doctrine, and the failure mode {@code CLAUDE.md} names:
     * a file advertising a mechanism the player never receives, with nothing going red.
     *
     * <pre>
     * count            must be &gt;= 2
     *                    &lt;= 1   a spread of one IS a projectile. It is not wrong, it is a
     *                           block that does nothing -- so the weapon should omit it and say
     *                           so, rather than author a ring with no ring in it.
     *
     * angleDegrees     must be in (0, 90)
     *                    &lt;= 0   EVERY body on the aim vector: N exactly-overlapping copies of
     *                           one shot. The tooltip would say `x 7` and the player would see
     *                           one arrow.
     *                    &gt;= 90  the ring is perpendicular to the aim (90) or BEHIND the
     *                           shooter (&gt; 90). At exactly 90 the forward component is zero and
     *                           the ring bodies travel sideways forever.
     * </pre>
     *
     * <p><b>The tests are written as positive assertions, which also refuses NaN for free</b> --
     * every comparison against NaN is false, so {@code angle_degrees: nan} fails
     * {@code angleDegrees > 0} and is named rather than firing a fan in an undefined direction.
     *
     * <p><b>The loader's half is PRESENCE, not range</b>, exactly as {@link Homing} splits it:
     * {@code AbilitySchema} requires both keys because this record <i>holds no defaults</i>, and
     * this constructor judges the values because a value rule belongs where a unit test reaches it
     * without a server.
     *
     * <p><b>NO BUNDLED CONTENT REACHES ANY OF THESE ARMS, AND IT IS SAID HERE SO THE NEXT READER
     * DOES NOT ASSUME PRODUCTION COVERS THEM.</b> {@code dragons_breath} authors two sane numbers and
     * every other weapon authors no spread block at all. <b>The only exercise these arms get is
     * {@code CastSpecSpreadTest}, which CAUSES each condition</b>, and {@code AbilityLoaderTest},
     * which causes them through a real YAML walk and reads the named, skipped file back out of the
     * log.
     */
    record Spread(int count, double angleDegrees, double rotationDegrees, double radius) {

        /**
         * The shape every file had before {@code rotation_degrees} (2026-11-22): the ring unrotated, its first body at the
         * shooter's RIGHT. Every caller written before the option keeps this constructor and its pattern.
         */
        public Spread(int count, double angleDegrees) {
            this(count, angleDegrees, 0.0);
        }

        /** A RING (every spread before 2026-12-22): one body down the aim and the rest about it. {@code radius} is 0. */
        public Spread(int count, double angleDegrees, double rotationDegrees) {
            this(count, angleDegrees, rotationDegrees, RING);
        }

        /** The radius a RING carries: none. Any radius above it makes the spread a POLYGON. */
        public static final double RING = 0.0;

        /**
         * A POLYGON (the seat's G3, 2026-12-22, the Blast Fungus; Ben: "I want them to land in a triangle/square/pentagon/
         * hexagon in front of the player"): {@code count} bodies thrown to land on the corners of a regular polygon of
         * {@code radius} blocks lying flat at his feet' height, about where one body thrown straight down his aim would land
         * ({@code combat.PolygonSpread}). No body flies down the middle. It has no angle and no rotation: both are 0.
         */
        public static Spread polygon(int count, double radius) {
            return new Spread(count, 0.0, 0.0, radius);
        }

        /** Is this a polygon spread (a radius above 0) rather than a ring? */
        public boolean polygon() {
            return radius > RING;
        }

        /** This spread with another count, its shape kept: what a SPREAD_COUNT tune builds (Rapid Growth, 2026-12-22). */
        public Spread withCount(int newCount) {
            return new Spread(newCount, angleDegrees, rotationDegrees, radius);
        }

        public Spread {
            // A POLYGON (2026-12-22) is judged on its own: three corners or more, a finite radius above 0, and no angle or
            // rotation (they shape a ring, and a polygon authored with one would carry a number that does nothing).
            if (!(radius >= 0) || Double.isInfinite(radius)) {
                throw new IllegalArgumentException("spread radius must be 0 (a ring) or a finite number of blocks above 0"
                        + " (a polygon) -- got " + radius);
            }
            if (radius > RING) {
                if (count < 3) {
                    throw new IllegalArgumentException("a polygon spread needs 3 corners or more -- got " + count);
                }
                if (angleDegrees != 0 || rotationDegrees != 0) {
                    throw new IllegalArgumentException("a polygon spread has no angle_degrees or rotation_degrees (they"
                            + " shape a ring) -- got " + angleDegrees + " and " + rotationDegrees);
                }
            }
            boolean ring = radius == RING;
            if (ring && count < 2) {
                throw new IllegalArgumentException("spread count must be >= 2 -- got " + count
                        + ". A spread of one is a plain projectile: omit the spread block rather"
                        + " than authoring a ring with nothing in it.");
            }
            if (ring && !(angleDegrees > 0)) {
                throw new IllegalArgumentException("spread angle_degrees must be > 0 -- got "
                        + angleDegrees + ". At or below zero every body flies down the aim vector,"
                        + " so the cast delivers " + count + " exactly-overlapping copies of one"
                        + " shot while the tooltip advertises a spread.");
            }
            if (ring && !(angleDegrees < 90)) {
                throw new IllegalArgumentException("spread angle_degrees must be < 90 -- got "
                        + angleDegrees + ". At 90 the ring is perpendicular to the aim and its"
                        + " bodies travel sideways forever; past 90 they fly behind the shooter.");
            }
            // THE RING'S ROTATION (the seat's ruling 1, 2026-11-22): degrees counter-clockwise from the shooter's RIGHT
            // toward his UP, as phi already runs in SpreadPattern; 0 is today's ring. Any finite value (90 turns a ring of
            // three to point up, the Breacher's); NaN or infinite would place every ring body at an undefined angle.
            if (!Double.isFinite(rotationDegrees)) {
                throw new IllegalArgumentException("spread rotation_degrees must be finite -- got " + rotationDegrees);
            }
        }

        /** How many bodies sit on the ring: everything but the one down the aim vector. A polygon has no ring. */
        public int ringCount() {
            return count - 1;
        }
    }

    /**
     * Which way a dash sends the caster. The concrete direction VECTOR is still resolved
     * outside core (it reads a Bukkit player); this only names the RULE, so the same
     * resolver can produce either without core learning what a Player is.
     */
    enum DashDirection {
        /** Shatter Step (Ember Step until 2026-12-20): the way the player is moving (WASD), or facing when stationary. */
        MOVEMENT_ELSE_FORWARD,
        /**
         * Recall: the reverse of facing, ALWAYS -- a straight backpedal, ignoring WASD. Also {@code recall_updraft}'s
         * leap (section 7.5): a small {@code speed} and a large {@code lift} make it "up, and a little back".
         */
        REVERSE_FACING,
        /**
         * Sunder (Ben, Q1: <i>"Always straight ahead"</i>): along facing, ALWAYS, ignoring WASD -- {@code
         * REVERSE_FACING} without the negation. Horizontal, so pitch does nothing (section 8.1).
         */
        FACING
    }

    /**
     * Moves the caster. A one-shot velocity impulse of magnitude {@code speed} along a
     * direction resolved outside core (per {@code direction}), plus a small upward
     * {@code lift}, carried by physics. {@code distance} is the INTENDED length -- the
     * swept line used to find who the dash passes through, independent of the ballistic path
     * the caster actually takes. The concrete vector is deliberately NOT a field: core stays
     * Bukkit-free; only the {@code direction} MODE is declared here.
     *
     * {@code lift} exists because a purely horizontal ground impulse is eaten by Minecraft's
     * first-tick ground friction and barely travels; a touch of up arcs the caster off the
     * floor so the horizontal velocity carries. It is a tuning number -- dialed in the yml
     * against {@code speed} until a flat-ground dash reads the intended distance.
     *
     * {@code safeLanding} (ruling 31, section 7.6): the caster takes no fall damage from the first landing after
     * this dash. False for every dash before Recall's leap.
     *
     * {@code onLand} (Sunder, PLAN-melee-class.md section 8.2, S1): UNTARGETED effects detonated at the caster's
     * LIVE feet when the leap comes down, however it comes down ({@code Touchdown}). Empty for every dash before
     * Sunder, whose {@code on_hit} still fires at take-off. A non-empty {@code onLand} ALSO makes the landing free
     * of fall damage, whatever {@code safeLanding} says: the seat's ruling 5 (Q3 <i>"None"</i>, F-d) is ONE mark that
     * both detonates the slam and spends the fall immunity, so there is no slam without the immunity to express.
     */
    record Dash(double distance, double speed, double lift, DashDirection direction, boolean safeLanding,
                List<EffectSpec> onLand) implements CastSpec {

        public Dash {
            onLand = List.copyOf(onLand);
        }

        /** A dash with no slam -- every dash before Sunder. */
        public Dash(double distance, double speed, double lift, DashDirection direction, boolean safeLanding) {
            this(distance, speed, lift, direction, safeLanding, List.of());
        }

        /** A dash that leaves fall damage alone -- every dash before section 7.5. */
        public Dash(double distance, double speed, double lift, DashDirection direction) {
            this(distance, speed, lift, direction, false);
        }

        /** Whether this leap holds a landing mark: for its slam, or for {@code safeLanding} alone. */
        public boolean armsLanding() {
            return safeLanding || !onLand.isEmpty();
        }
    }

    /**
     * THE HELD-SHIFT POUNCE (the Skreel Spear, the seat's brief K2, 2026-12-18). Ben: <i>"Hold shift to charge up a jump
     * attack similar to the Skreels attack."</i> Legal ONLY under a melee weapon's {@code sneak_charge} trigger
     * ({@code WeaponDefinition}); the engine never runs it ({@code CastExecutor} refuses it by name): the held-Shift charge
     * ({@code core.weapon.PounceCharges}) times it, and the launch is ONE impulse ({@code core.weapon.PounceArc}) with the
     * dash's landing mark. Its trigger's {@code on_hit} lands at his feet where he comes down, as one instant pulse front of
     * {@code radius} ({@code PounceArc.landingAbility}, the PULSE path: never a player, a summon or a passive body).
     *
     * <ul>
     *   <li>{@code chargeTicks}: TICKS of held Shift to a full charge. A release before it launches nothing.</li>
     *   <li>{@code range}: BLOCKS, the most the aim may lie from his feet, horizontally.</li>
     *   <li>{@code launchVertical}: BLOCKS PER TICK upward at the launch (the Skreel's {@code launch_vertical}).</li>
     *   <li>{@code radius}: BLOCKS, the landing front's radius about his feet.</li>
     *   <li>{@code knockbackHorizontal}, {@code knockbackVertical}: BLOCKS PER TICK added to each struck body's velocity, away
     *       from his feet and up (the Skreel's push).</li>
     *   <li>visuals, each optional (null: none): {@code chargeVisual} at his feet every {@code chargeEveryTicks} of the
     *       charge, {@code startVisual} once at its start, {@code fullVisual} once when it is full, {@code launchVisual} at
     *       the launch, {@code landVisual} at the landing (the front's own pulse visual).</li>
     * </ul>
     */
    record Pounce(int chargeTicks, double range, double launchVertical, double radius, double knockbackHorizontal,
                  double knockbackVertical, String chargeVisual, int chargeEveryTicks, String startVisual,
                  String fullVisual, String launchVisual, String landVisual) implements CastSpec {

        public Pounce {
            if (chargeTicks < 1) throw new IllegalArgumentException("pounce charge_ticks must be 1 or more, was " + chargeTicks);
            if (!(range > 0 && Double.isFinite(range))) throw new IllegalArgumentException("pounce range must be above 0, was " + range);
            if (!(launchVertical > 0 && Double.isFinite(launchVertical))) {
                throw new IllegalArgumentException("pounce launch_vertical must be above 0, was " + launchVertical);
            }
            if (!(radius > 0 && Double.isFinite(radius))) throw new IllegalArgumentException("pounce radius must be above 0, was " + radius);
            if (!(knockbackHorizontal >= 0 && Double.isFinite(knockbackHorizontal))) {
                throw new IllegalArgumentException("pounce knockback.horizontal must be 0 or more, was " + knockbackHorizontal);
            }
            if (!(knockbackVertical >= 0 && Double.isFinite(knockbackVertical))) {
                throw new IllegalArgumentException("pounce knockback.vertical must be 0 or more, was " + knockbackVertical);
            }
            if (chargeVisual != null && chargeEveryTicks < 1) {
                throw new IllegalArgumentException("pounce charge_visual needs charge_every_ticks of 1 or more, was "
                        + chargeEveryTicks);
            }
        }
    }

    /**
     * A cast that runs ANOTHER cast {@code shots} times, {@code intervalTicks} apart, after a
     * {@code windupTicks} telegraph. The repeating primitive the schema did not have.
     *
     * <p>{@code EffectSpec.Area} was the nearest existing thing and is not this: it lingers at a
     * FIXED POINT applying effects to whoever is near it, so it can neither re-cast nor re-aim.
     * A volley re-reads its caster before every shot -- fresh aim, fresh crit roll, fresh price --
     * which is what makes it a burst the player steers rather than six copies of one decision.
     *
     * <p><b>{@code shots: 1} WITH A WIND-UP IS A TELEGRAPHED SINGLE CAST, AND IT COSTS NOTHING.</b>
     * A delayed strike with an audible commitment is something nothing else in this schema can
     * express, and it is simply one shot of this record. It is named here so that the first person
     * who wants a charged single shot reuses this rather than proposing a {@code Delayed} kind --
     * a seventh member of a sealed interface that did not need one.
     *
     * <p><b>{@code of} IS A WHITELIST AT THE LOADER, NOT AN OPEN SLOT.</b> The type permits any
     * {@code CastSpec} because a record cannot say otherwise; {@code AbilitySchema.innerCast}
     * admits only {@code ray} and {@code projectile} and refuses the rest by name. Nesting is
     * refused HERE as well, in the compact constructor, because a volley of volleys is a fork bomb
     * and that is a representability question rather than a content one.
     */
    record Volley(int windupTicks, int shots, int intervalTicks, CastSpec of, boolean lockedAim, Warning warning)
            implements CastSpec {

        /**
         * <b>THE WARNING LINE, 2026-11-21 (the seat's brief, the Knell Beam, ruling 4).</b> A beam visual drawn along the
         * LOCKED line, on each windup tick in {@code flashAt} (0 is the cast frame), the way the Knell mob flashes its
         * line before it fires. Null for a volley that draws nothing before its shot.
         */
        public record Warning(String beam, List<Integer> flashAt) {
            public Warning {
                if (beam == null || beam.isBlank()) {
                    throw new IllegalArgumentException("a volley warning needs a 'beam:' visual id to draw");
                }
                if (flashAt == null || flashAt.isEmpty()) {
                    throw new IllegalArgumentException("a volley warning needs 'flash_at:', the windup ticks it is"
                            + " drawn on; with none it draws nothing");
                }
                flashAt = List.copyOf(flashAt);
            }
        }

        /** A volley that re-aims every shot and draws no warning: every volley before the Knell Beam. */
        public Volley(int windupTicks, int shots, int intervalTicks, CastSpec of) {
            this(windupTicks, shots, intervalTicks, of, false, null);
        }

        /**
         * <p><b>{@code lockedAim} (ruling 3):</b> off, each shot re-reads where the caster looks NOW (the burst a player
         * steers). On, the origin and direction are captured AT THE CAST and every shot fires down that line, wherever
         * the caster has moved or turned: values, not a handle, so nothing about an entity is held across ticks.
         *
         * <p><b>{@code warning} (ruling 4) is REFUSED without {@code lockedAim}</b>: a line drawn along an aim the shot
         * will not use is a lie. It is refused unless {@code of} is a ray (a warning line has the ray's range for its
         * length), and every flash tick must fall inside the windup (a flash at or after the shot warns of nothing).
         */
        public Volley {
            if (windupTicks < 0) {
                throw new IllegalArgumentException("volley windup_ticks must be >= 0, got " + windupTicks
                        + "; 0 means the first shot fires on the cast frame");
            }
            if (shots < 1) {
                throw new IllegalArgumentException("volley shots must be >= 1, got " + shots
                        + "; a volley of nothing is a cast that does nothing");
            }
            // CombatWorld.scheduleOn refuses a delay below 1 because Paper clamps 0 up to 1, so an
            // interval of 0 would silently become 1 rather than firing every shot on one frame.
            // Refused here instead, where the number is authored and the message can say so.
            if (intervalTicks < 1) {
                throw new IllegalArgumentException("volley interval_ticks must be >= 1, got "
                        + intervalTicks + "; the scheduler cannot defer by less than a tick, so 0"
                        + " would quietly become 1");
            }
            if (of == null) {
                throw new IllegalArgumentException("volley has no 'of' cast to repeat");
            }
            if (of instanceof Volley) {
                throw new IllegalArgumentException("a volley cannot repeat a volley: each shot would"
                        + " start its own burst, and the count multiplies every interval");
            }
            // A POLYGON SPREAD (2026-12-22, the Blast Fungus) is planned from the caster's FEET (PolygonSpread), which only
            // the press's own dispatch carries; a volley's later shots do not. No ruling covers one, so it is refused here.
            if (of instanceof Projectile p && p.spread() != null && p.spread().polygon()) {
                throw new IllegalArgumentException("a volley cannot repeat a projectile with a polygon spread: the"
                        + " polygon is planned from the caster's feet at the press, which a volley's later shots do not carry");
            }
            if (warning != null) {
                if (!lockedAim) {
                    throw new IllegalArgumentException("a volley 'warning:' needs 'locked_aim: true': a line drawn"
                            + " along an aim the shot will not use is a lie");
                }
                if (!(of instanceof Ray)) {
                    throw new IllegalArgumentException("a volley 'warning:' needs its 'of:' to be a ray: the line is"
                            + " drawn to the ray's range");
                }
                for (int t : warning.flashAt()) {
                    if (t < 0 || t >= windupTicks) {
                        throw new IllegalArgumentException("a volley warning flash_at tick must be in [0, windup_ticks "
                                + windupTicks + "), was " + t + ": a flash at or after the shot warns of nothing");
                    }
                }
            }
        }

        /**
         * The tick the LAST shot is fired on, counted from the cast frame.
         *
         * <p>Shot 1 lands at {@code windupTicks} and each subsequent shot one interval later, so
         * shot N lands at {@code windupTicks + (N - 1) * intervalTicks}. It is the tick of the last
         * FIRING, not of the last resolution: a ray's chunk-column walk outlives this by however
         * many planes it crosses, and that is deliberate -- see {@link CastSpec#minimumCooldownTicks}
         * for why the guard is drawn at the firing and not at the landing.
         *
         * <p>2026-12-20, INSTANT BEAMS (Ben: "yes", to "Do you want beams to hit instantly at any range, as
         * described?"): the sentence about the walk outliving the last firing is HISTORY on Paper. A ray resolves in
         * the tick it is fired whenever this thread owns the next chunk column, which on Paper is always, so the last
         * shot's firing and its resolution are the same tick. The walk outlives it only on the Folia path.
         */
        public int minimumCooldownTicks() {
            return windupTicks + (shots - 1) * intervalTicks;
        }
    }

    /**
     * A SPELL THAT SWEEPS A CONE IN FRONT OF THE CASTER (the seat's brief of 2026-11-22, the Living Lantern, ruling 1):
     * every body inside a cone of FULL angle {@code arcDegrees} about the aim, out to {@code range} blocks, with a clear
     * line of sight from the eye, takes the {@code on_hit} once.
     *
     * <ul>
     *   <li>{@code range}, in BLOCKS, from the eye to a body's SIGHT POINT ({@code CombatantSnapshot.sightPoint}), the
     *       point the line of sight is traced to (ruling 3).</li>
     *   <li>{@code arcDegrees}, the FULL angle: 60 is 30 either side, up and down as well as left and right. The angle
     *       test is the melee swing's, {@code Aim.withinArc}, reused (one copy). In (0, 180).</li>
     *   <li>{@code travelTicks}: 0 strikes every body on the cast's own tick. N &gt; 0 sends a FRONT out from the eye,
     *       {@code range / N} blocks a tick, from the origin and direction captured AT THE CLICK, as values (ruling 2); a
     *       body is struck on the tick the front first reaches it, once per cast, nearest first within a tick. A body
     *       that walks into the cone BEHIND the front is not struck.</li>
     *   <li>{@code front}, a visual id drawn each tick as a ring at the front's distance, the cone's width there, and its
     *       centre; or null to draw nothing.</li>
     * </ul>
     *
     * <p><b>IT IS NOT THE MELEE CAST, AND THAT IS WHY IT IS A MEMBER RATHER THAN MELEE'S FIELDS.</b> A melee cast picks
     * ONE nearest body, and a weapon whose melee on_hit is a {@code weapon_damage} is a basic attack: vanilla drives it,
     * attack speed scales its cooldown, a charge scales its hit, and the sweep rider splashes it. A cone strikes EVERY
     * body in it and drives none of that: nothing in {@code BasicMelee}, the attack-speed scaling or the sweep reads a
     * cone (each keys on {@code Melee} or on a {@code weapon_damage} on_hit). It reuses the swing's ANGLE TEST, not the
     * swing.
     *
     * <p><b>WHO IT STRIKES (ruling 4, READ 2026-11-22, and KEPT as every spell has it):</b> every live body in it but
     * the caster. ANOTHER PLAYER in the cone IS struck: {@code EffectApplier}'s {@code Damage} arm filters no player and
     * the ability path has no PvP gate, and no {@code PLAYERHIT} line is written for a player target
     * ({@code EffectApplier.trace}). The CASTER never is: a spell's selector leaves him out by id (a ray by
     * {@code castRay}'s ignore id, the swing by {@code casterId}), and the cone does the same in
     * {@code ConeShell.reached}; nothing in the {@code Damage} arm itself would spare him.
     *
     * <p>No bundled content reaches the refusals below; {@code CastSpecConeTest} causes each.
     */
    record Cone(double range, double arcDegrees, int travelTicks, String front) implements CastSpec {
        public Cone {
            if (!(range > 0 && Double.isFinite(range))) {
                throw new IllegalArgumentException("a cone's range must be more than 0 blocks, was " + range);
            }
            if (!(arcDegrees > 0 && arcDegrees < 180)) {
                throw new IllegalArgumentException("a cone's arc_degrees must be in (0, 180), was " + arcDegrees
                        + ": at 0 it strikes nothing, and at 180 or more it reaches beside and behind the caster and"
                        + " has no front ring to draw");
            }
            if (travelTicks < 0) {
                throw new IllegalArgumentException("a cone's travel_ticks must be 0 (instant) or more, was "
                        + travelTicks);
            }
        }
    }

    /**
     * PULSES FROM THE CASTER (YAML {@code type: pulses}; Smolder, the Fire Mage's ultimate, the seat's Z1, 2026-11-27).
     * {@code count} pulses, the first on the cast's own tick and each next one {@code intervalTicks} after the last. Each
     * pulse ORIGINATES at the caster's feet ON ITS OWN TICK, and that origin is then FIXED for the pulse's life: a ring
     * leaves it and grows to {@code radius} blocks over {@code travelTicks} ticks, striking each body once, on the tick
     * the ring first reaches it ({@code core.combat.PulseFront}, the one rule). Each strike takes the ability's
     * {@code on_hit}, at the body's feet.
     *
     * <ul>
     *   <li>{@code ring}: a visual id drawn round the ring each tick of its travel (OPTIONAL; ContentValidator refuses a
     *       sound step in it, as in a cone's front, because it plays at every point on every tick).</li>
     *   <li>{@code pulse}: a visual id presented ONCE at each pulse's origin, on its tick (OPTIONAL; a sound belongs
     *       here).</li>
     * </ul>
     *
     * <p><b>A MEMBER AND NOT A VOLLEY, because nothing here is aimed.</b> A volley re-casts an AIMED cast (a ray or a
     * projectile) and a cone holds a line captured at the click; a pulse reads no aim at all, only where the caster
     * STANDS when it fires. The nearest thing is a cone's travelling front, whose struck-set rule this reuses.
     *
     * <p>No bundled content reaches the refusals below; {@code CastSpecPulsesTest} causes each.
     */
    record Pulses(int count, int intervalTicks, double radius, int travelTicks, String ring, String pulse,
                  SpiralArms spiral)
            implements CastSpec {

        /**
         * SPIRAL ARMS DRAWN WITH THE FRONT (Smolder, Ben 2026-11-28 via the seat's M2: "a triple spiral originating from
         * the player's feet", "One full turn to start"): {@code arms} arms, each winding {@code turns} whole turns
         * between the origin and the radius, drawn tick by tick at the front's own radius
         * ({@code core.combat.PulseFront.spiralPoints}), the {@code visual} presented at every point. A DRAWING ONLY: the
         * hit still lands on the whole circle when the front's radius reaches a body. ContentValidator refuses a sound
         * in the visual, as in a ring.
         */
        public record SpiralArms(int arms, double turns, String visual) {
            public SpiralArms {
                if (arms < 1) throw new IllegalArgumentException("a pulses spiral needs 1 or more arms, was " + arms);
                if (!(turns >= 0 && Double.isFinite(turns))) {
                    throw new IllegalArgumentException("a pulses spiral's turns must be 0 or more, was " + turns);
                }
                if (visual == null || visual.isBlank()) {
                    throw new IllegalArgumentException("a pulses spiral needs a 'visual:' to draw at its points");
                }
            }
        }

        /** Every pulses cast before the spiral (2026-11-28): none. THE NEW FIELD WENT ON THE END, the ladder's rule. */
        public Pulses(int count, int intervalTicks, double radius, int travelTicks, String ring, String pulse) {
            this(count, intervalTicks, radius, travelTicks, ring, pulse, null);
        }

        public Pulses {
            if (count < 1) throw new IllegalArgumentException("pulses count must be 1 or more, was " + count);
            // The scheduler cannot defer by less than a tick (Volley's own reason): 0 would quietly become 1.
            if (intervalTicks < 1) {
                throw new IllegalArgumentException("pulses interval_ticks must be 1 or more, was " + intervalTicks);
            }
            if (!(radius > 0 && Double.isFinite(radius))) {
                throw new IllegalArgumentException("pulses radius must be more than 0 blocks, was " + radius);
            }
            // 0 IS INSTANT (Solar Flare's burst, the seat's N3, 2026-11-28): every body within the radius is struck on the
            // pulse's own tick (PulseFront.radiusAt is the whole radius from tick 0). Refused below 0.
            if (travelTicks < 0) {
                throw new IllegalArgumentException("pulses travel_ticks must be 0 (instant) or more, was " + travelTicks);
            }
            if (ring != null && ring.isBlank()) ring = null;
            if (pulse != null && pulse.isBlank()) pulse = null;
        }

        /** The tick of the LAST ring's end, counted from the cast frame: the last pulse plus its travel. */
        public int minimumCooldownTicks() {
            return (count - 1) * intervalTicks + travelTicks;
        }
    }

    /**
     * A RING OF BODIES CIRCLING THE CASTER (YAML {@code type: orbit}; Inferno, the Fire Mage's second ultimate, the seat's
     * brief I4, 2026-12-22). Ben: <i>"Casts 8 Fire balls ... these fire balls rotate around the caster at about 1 rotation
     * per 1.5s they last for 10 seconds and slowly come closer to the player. Any mob inside of the ring takes massive
     * Scorch damage each second they are inside. ... 6 starting radius."</i>
     *
     * <p>{@code count} bodies sit on a level circle about the caster's CURRENT feet, {@code heightBlocks} up, whose radius
     * runs steadily from {@code startRadius} to {@code endRadius} over {@code durationTicks}; body {@code i} at tick
     * {@code t} is at angle {@code 2 pi (i / count + t / turnTicks)} ({@code core.combat.OrbitRing}). A positive
     * {@code turnTicks} turns the angle from east (+x) toward south (+z): CLOCKWISE seen from above, as Smolder's arms
     * wind; a negative one turns the other way. Every {@code intervalTicks} from the cast (the first at
     * {@code intervalTicks}, the last at or before {@code durationTicks}) every body INSIDE the ring takes the ability's
     * {@code on_hit}: a pulse's measure and a pulse's side rule ({@code CastExecutor}). The bodies touch nothing.
     *
     * <p>{@code block} and {@code bodySize}: each body is a floating block display of that block, {@code bodySize} on an
     * edge, centred on its point. {@code trail} (a visual id, optional) is presented at every body every tick;
     * {@code flash} (optional) at every body every {@code flashEveryTicks}. {@code barColor} is the timer bar's colour,
     * an Adventure boss-bar colour name (the loader checks it). The bar is NOT a {@link Window}: no hold of a window's.
     *
     * <p>No bundled content reaches the refusals below; {@code OrbitSpecTest} causes each.
     */
    record Orbit(int count, double startRadius, double endRadius, int durationTicks, int turnTicks, int intervalTicks,
                 double heightBlocks, String block, double bodySize, String trail, String flash, int flashEveryTicks,
                 String barColor) implements CastSpec {
        public Orbit {
            if (count < 1) throw new IllegalArgumentException("an orbit's count must be 1 or more, was " + count);
            if (!(startRadius > 0 && Double.isFinite(startRadius))) {
                throw new IllegalArgumentException("an orbit's start_radius must be more than 0 blocks, was " + startRadius);
            }
            if (!(endRadius >= 0 && Double.isFinite(endRadius))) {
                throw new IllegalArgumentException("an orbit's end_radius must be 0 blocks or more, was " + endRadius);
            }
            if (endRadius > startRadius) {
                throw new IllegalArgumentException("an orbit's end_radius (" + endRadius + ") must not be above its"
                        + " start_radius (" + startRadius + "): the ring closes in, it does not open out");
            }
            if (durationTicks < 1) {
                throw new IllegalArgumentException("an orbit's duration_ticks must be 1 or more, was " + durationTicks);
            }
            if (turnTicks == 0) {
                throw new IllegalArgumentException("an orbit's turn_ticks must not be 0: a turn takes some ticks (negative"
                        + " turns the other way)");
            }
            // The scheduler cannot defer by less than a tick (the pulses' own reason).
            if (intervalTicks < 1) {
                throw new IllegalArgumentException("an orbit's interval_ticks must be 1 or more, was " + intervalTicks);
            }
            if (!Double.isFinite(heightBlocks)) {
                throw new IllegalArgumentException("an orbit's height_blocks must be a number, was " + heightBlocks);
            }
            if (block == null || block.isBlank()) throw new IllegalArgumentException("an orbit needs its body's 'block:'");
            if (!(bodySize > 0 && Double.isFinite(bodySize))) {
                throw new IllegalArgumentException("an orbit's body size must be more than 0 blocks, was " + bodySize);
            }
            if (trail != null && trail.isBlank()) trail = null;
            if (flash != null && flash.isBlank()) flash = null;
            if (flash != null && flashEveryTicks < 1) {
                throw new IllegalArgumentException("an orbit's flash_every_ticks must be 1 or more, was " + flashEveryTicks);
            }
            if (barColor == null || barColor.isBlank()) throw new IllegalArgumentException("an orbit must name its bar_color");
        }
    }

    /**
     * IS THIS A CAST ONLY THE ABILITY STONE RUNS (2026-12-24)? The stone hands these three to a service of their own and the
     * engine throws for one, so whatever casts through the engine ({@code /rpg cast}) asks this BEFORE it charges. The engine
     * also throws for {@link Summon}, {@link DirectSummon} and {@link Pounce}: those are a WEAPON trigger's, no ability carries
     * one, and the stone could not cast it either. {@code StoneOnlyCastTest} holds this and the engine in step.
     */
    static boolean stoneOnly(CastSpec cast) {
        return switch (cast) {
            case Window ignored -> true;
            case Decoy ignored -> true;
            case RapidFire ignored -> true;
            case Self ignored -> false;
            case Melee ignored -> false;
            case Vanilla ignored -> false;
            case Ray ignored -> false;
            case Projectile ignored -> false;
            case Dash ignored -> false;
            case Volley ignored -> false;
            case Cone ignored -> false;
            case Pulses ignored -> false;
            case Orbit ignored -> false;
            case Orb ignored -> false;
            case ConsumedBurst ignored -> false;
            case Devour ignored -> false;
            case Summon ignored -> false;         // a weapon's trigger: see above
            case DirectSummon ignored -> false;   // a weapon's trigger
            case Pounce ignored -> false;         // a weapon's trigger
        };
    }

    /**
     * The shortest cooldown this cast shape may be given, whatever its file authored.
     *
     * <p><b>THIS EXISTS BECAUSE A DERIVATION THAT LIVES IN A PLAN DOCUMENT IS NOT A MECHANISM.</b>
     * A volley of 6 shots, 2 ticks apart, after a 20-tick wind-up runs for 30 ticks. Authoring
     * {@code cooldown_ticks: 30} beside it reproduces an in-flight guard only while two
     * independently-computed durations stay exactly equal -- and nothing in the file states that
     * they must. Retune the wind-up to 22 and the volley ends at t=32 while the cooldown expires at
     * t=30: two volleys overlap, twelve shots interleave, and no test reddens, because no test knows
     * the two numbers were meant to agree. Deriving it from the record that owns all three inputs
     * makes an under-length cooldown UNREPRESENTABLE rather than merely unlikely.
     *
     * <p>{@code AbilityService} applies this as a FLOOR -- {@code max(authored, derived)} -- so a
     * longer authored cooldown is still honoured and only an impossible one is raised.
     * {@code ContentValidator} warns at load when the floor binds, because a value that was
     * overridden and a value that was never read look identical from the file.
     *
     * <p><b>THE GUARD IS DRAWN AT THE LAST FIRING, NOT THE LAST LANDING</b>, and the difference is
     * real: a 64-block ray walks up to four chunk columns after it is fired, so shot 6's beam is
     * still travelling when this expires. That is not an overlap -- rays within one volley already
     * overlap by design. The hazard is two VOLLEYS running at once, and the last firing is exactly
     * where that stops.
     *
     * <p>2026-12-20, INSTANT BEAMS (Ben: "yes", to "Do you want beams to hit instantly at any range, as
     * described?"): "still travelling when this expires" is HISTORY on Paper. A ray resolves in the tick it is
     * fired whenever this thread owns the next chunk column, which on Paper is always, so the last firing IS the
     * last landing there, and its beam is drawn one tick later, all at once. The two differ only on the Folia
     * path. The guard is unchanged and is still drawn at the last firing.
     *
     * <p>An EXHAUSTIVE pattern switch rather than a {@code default} method on this interface, and
     * deliberately: a default of 0 would let a seventh kind inherit "no floor" silently, which is
     * the admitted-by-default shape this project refuses. A new kind has to state its answer.
     *
     * <p><b>TRIGGER -- the residual hole, recorded rather than guarded.</b> {@code CooldownTracker}
     * keys on CASTER AND ABILITY, so this stops a caster re-pressing the SAME volley and nothing
     * else. The day a SECOND volley ability ships, a caster can hold one volley in flight and start
     * another. That is when an active-cast set keyed on the caster alone becomes necessary, and not
     * before: today the fixture is the only volley in the tree, so the case is content-unreachable
     * rather than mechanism-unreachable.
     */
    static int minimumCooldownTicks(CastSpec cast) {
        return switch (cast) {
            case Volley volley -> volley.minimumCooldownTicks();
            // Two runs of one caster's pulses must not overlap: the floor is the last ring's end.
            case Pulses pulses -> pulses.minimumCooldownTicks();
            case Self ignored -> 0;
            case Melee ignored -> 0;
            case Vanilla ignored -> 0;   // never cast by us; vanilla's draw and load are the cadence
            case Ray ignored -> 0;
            case Projectile ignored -> 0;
            case Dash ignored -> 0;
            // A cone in flight when the next is cast is two casts, each with its own struck set: nothing doubles up
            // within one, and two overlapping cones are two presses the cooldown already priced. No floor.
            case Cone ignored -> 0;
            // A second throw REPLACES the standing orb (one per caster), so nothing in flight can double up. No floor.
            case Orb ignored -> 0;
            // A recast REPLACES its summon (D6: one per weapon), so nothing in flight can double up. No floor.
            case Summon ignored -> 0;
            case DirectSummon ignored -> 0;   // an order, never in flight
            case ConsumedBurst ignored -> 0;  // one burst at the cast, nothing in flight (U3)
            case Devour ignored -> 0;         // one selection at the cast, nothing in flight (U4)
            case Window ignored -> 0;         // the stone swallows its key while the window is open (W4): never two at once
            case Pounce ignored -> 0;         // one charge per player; its cooldown is authored, and stamped at the launch
            // Two rings of one caster must not overlap: the floor is the ring's whole life. (A second ring that arrives
            // anyway, by a cooldown reset, REPLACES the first: OrbitRuns.start.)
            case Orbit orbit -> orbit.durationTicks();
            // One per player: a second accepted cast ends the first (O8 ends it at the accept) before the new one starts.
            case Decoy ignored -> 0;
            case RapidFire ignored -> 0;      // one per player: a second replaces the first, nothing doubles up
        };
    }
}
