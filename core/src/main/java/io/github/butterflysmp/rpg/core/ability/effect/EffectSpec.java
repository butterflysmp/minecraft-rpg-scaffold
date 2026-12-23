package io.github.butterflysmp.rpg.core.ability.effect;

import io.github.butterflysmp.rpg.core.Vec3;

import java.util.List;

/**
 * A composable, declarative description of what an ability *does*.
 * Loaded from YAML. Never contains behaviour -- only data.
 *
 * Split by whether an effect needs a victim. A cast can resolve no target at
 * all (a grenade lands in an empty field), so EffectApplier must skip the
 * targeted ones. Encoding that in the type means the check happens once, and
 * the compiler -- not a reviewer -- guarantees a new effect type declares
 * which kind it is.
 *
 * Sealed so that EffectApplier's switch is exhaustive: add a new effect type
 * and the compiler tells you every place that must handle it.
 */
public sealed interface EffectSpec permits EffectSpec.Targeted, EffectSpec.Untargeted {

    /** Needs a victim. Skipped entirely when the cast resolved no target. */
    sealed interface Targeted extends EffectSpec
            permits Damage, Heal, Knockback, Status, WeaponDamage, ShotPull, RecordedDamage {}

    /**
     * A DAMAGE PRICED BY WHAT A DECOY'S BODY RECORDED (update 7's Time Bomb, P2, 2026-12-21; content {@code type:
     * recorded_damage}, keys {@code floor} and {@code element}). It deals {@link RecordedDamages#dealt}: the larger of
     * {@code floor} scaled by the caster's OWN gear score and {@code recorded}, the sum the body recorded. No other term of
     * a player's damage sum applies (SEAT PLACEHOLDER 2026-12-21). Legal only where a decoy ends ({@code add_on_end}):
     * {@code recorded} is {@code NaN} as loaded, and the decoy's end fills it ({@link #withRecorded}) before the effect runs.
     */
    record RecordedDamage(double floor, String element, double recorded) implements Targeted {

        public RecordedDamage {
            if (!(floor > 0)) throw new IllegalArgumentException("Effect 'recorded_damage' floor must be > 0, got: " + floor);
            if (element == null) throw new IllegalArgumentException("Effect 'recorded_damage' needs an element");
        }

        /** As loaded: no sum yet. */
        public RecordedDamage(double floor, String element) {
            this(floor, element, Double.NaN);
        }

        /** The same effect carrying the body's sum, built at the decoy's end. */
        public RecordedDamage withRecorded(double sum) {
            return new RecordedDamage(floor, element, sum);
        }
    }

    /**
     * A VOID PULL CARRIED BY EVERY NTH ARROW ({@code type: void_pull}; the Whisper of the Void, the seat's brief R1,
     * 2026-12-18; Ben: "targets that are hit have the Phage's void pull placed at their feet ... Default the void pull is
     * 4 blocks and every 4th shot"). The WEAPON's default row: {@code every} (which arrow carries it) and the pull's
     * {@code shape}, whose {@code reach} is the default reach; the enchant's levels ({@code EnchantBehaviour.VoidPull})
     * replace those two numbers and nothing else ({@code VoidPulls.inForce}).
     *
     * <p><b>NOT APPLIED BY {@code EffectApplier}'S ARMS.</b> Which arrow carries it is decided on the SHOT's frame
     * ({@code CastExecutor}, from the player's count), so the arm that sees it at the impact does nothing; the shot
     * places it, through {@code EffectApplier#placeShotPull}, at the FEET of the first body its own damage lands on. It
     * pulls only (no damage), and it drags only hostile, non-passive mobs ({@code DragVictims}). Targeted, so a shot that
     * resolves no body (a wall, a miss, its lifetime spent) places nothing.
     */
    record ShotPull(int every, io.github.butterflysmp.rpg.core.shape.Implosion shape, String visual) implements Targeted {
        public ShotPull {
            if (every < 1) throw new IllegalArgumentException("Effect 'void_pull' every must be 1 or more, got: " + every);
            if (shape == null) throw new IllegalArgumentException("Effect 'void_pull' needs a shape");
            if (visual != null && visual.isBlank()) visual = null;
        }

        /** The pull's shape at {@code reach}: every other number as authored. */
        public io.github.butterflysmp.rpg.core.shape.Implosion shapeAt(double reach) {
            return new io.github.butterflysmp.rpg.core.shape.Implosion(reach, shape.falloff(), shape.pull(), shape.lift(),
                    shape.resistance(), shape.durationTicks(), shape.drag());
        }
    }

    /** Acts on the world rather than a victim. Always runs. */
    sealed interface Untargeted extends EffectSpec
            permits Area, Burst, Implosion, ThrowEmbers, Visual, AmmoImpact, Trail, Purify {}

    /**
     * PURIFY (Update 6, 2026-12-20; Ben: "Removes any negative status effects and heals for 10/s for 10 seconds to you and
     * every ally in range 8 blocks"). On the caster and every ally within {@code radius} of him at the cast
     * ({@link Purification#isAlly}): the body's harmful statuses, harmful vanilla effects and fire are removed (its own
     * {@code CombatantHandle.cleanse}), {@code visual} is drawn on it, and it is healed {@code heal} every
     * {@code intervalTicks}, {@code heals} times, the first one interval after the cast. FLAT: never gear score, level, a
     * stat or a crit. A second Purify restarts a body's heals and never stacks ({@link Purification.Regimens}).
     *
     * <p>THE CHAIN FOLLOWS THE BODY (the seat's P-A1 and P-A2, 2026-12-20; {@code CombatWorld.followBody}): each heal
     * runs on the body's own thread, wherever it then is, another world included. It ENDS EARLY when the body is dead at a
     * heal or has died since the chain began (a respawn inside one interval does not bring it back), or when the body is
     * removed before its next heal (a quit, a summon's death or despawn); either way the chain is forgotten and one
     * {@code PURIFY heal-ended} line says why.
     */
    record Purify(double radius, double heal, int heals, int intervalTicks, String visual) implements Untargeted {
        public Purify {
            if (!(radius > 0)) throw new IllegalArgumentException("Effect 'purify' radius must be > 0, got: " + radius);
            if (!(heal >= 0)) throw new IllegalArgumentException("Effect 'purify' heal must be >= 0, got: " + heal);
            if (heals < 1) throw new IllegalArgumentException("Effect 'purify' heals must be 1 or more, got: " + heals);
            if (intervalTicks < 1) {
                throw new IllegalArgumentException("Effect 'purify' heal_interval_ticks must be 1 or more, got: " + intervalTicks);
            }
            if (visual != null && visual.isBlank()) visual = null;
        }
    }

    /**
     * A BURNING TRAIL ALONG THE PATH THE CASTER ACTUALLY TRAVELS (Update 6, 2026-12-20; Ben, of the Ember Step fragment:
     * "leaves a burning trail", "Scorch enemies hit"). Applied once at the cast's origin, it follows the caster on his
     * own thread ({@link TrailPath}) and lays a mark at every block of the path; every second mark (and the end) BURNS.
     *
     * <p>Each mark is its own task, scheduled AT the mark: every {@code visualIntervalTicks} it draws {@code visual} once
     * at the ground there, and every {@code tickInterval} a burning mark applies {@code effects} to each body in a box of
     * half-extent {@code width / 2} about it, for {@code durationTicks} from when it was laid. A body is struck at most
     * ONCE per {@code tickInterval} by the whole trail, however many marks it stands in ({@link TrailGuard}, one per cast).
     *
     * <p><b>WHY THE LOOK IS A FIELD AND NOT A NESTED {@code visual}</b>: {@link Area}'s rule (a nested Visual would present
     * once per combatant per pulse) holds here too, so {@code effects} are Targeted only, and the look is drawn by the
     * mark's own loop, once per mark per interval, whoever stands there.
     *
     * <p>Mobs only: the dash line's sides ({@code PvpPath.DASH_LINE}), never a player, a summon or the caster.
     */
    record Trail(double width, int durationTicks, int tickInterval, String visual, int visualIntervalTicks,
                 List<Targeted> effects) implements Untargeted {

        public Trail {
            if (!(width > 0)) throw new IllegalArgumentException("Effect 'trail' width must be > 0, got: " + width);
            if (durationTicks <= 0) {
                throw new IllegalArgumentException("Effect 'trail' duration_ticks must be > 0, got: " + durationTicks);
            }
            if (tickInterval <= 0) {
                throw new IllegalArgumentException("Effect 'trail' tick_interval must be > 0, got: " + tickInterval);
            }
            if (visualIntervalTicks <= 0) {
                throw new IllegalArgumentException("Effect 'trail' visual_interval_ticks must be > 0, got: "
                        + visualIntervalTicks);
            }
            // One loop per mark runs at the visual's interval and burns on the beats that are also a damage beat.
            if (visual != null && tickInterval % visualIntervalTicks != 0) {
                throw new IllegalArgumentException("Effect 'trail' tick_interval (" + tickInterval
                        + ") must be a whole multiple of visual_interval_ticks (" + visualIntervalTicks + ")");
            }
            effects = List.copyOf(effects);
        }

        /** The loop's beat: the visual's interval when there is a look, else the damage interval. */
        public int beatTicks() {
            return visual != null ? visualIntervalTicks : tickInterval;
        }
    }

    /**
     * A SLINGSHOT AMMUNITION'S IMPACT (S6, the seat's brief, 2026-12-06): its named effect where the shot landed, on the
     * body it struck if any (a dyed sheep) or on the spot alone (a hatched egg). Untargeted because it runs on a block
     * impact too; {@code EffectApplier} hands it the target when there is one. NEVER AUTHORED in a weapon or ability
     * file: {@code SlingshotShot.onHit} appends it to one shot's payload from the ammunition the shot spent, so the
     * schema has no key for it.
     *
     * @param item the spent item's material (a dye's colour is its own)
     */
    record AmmoImpact(io.github.butterflysmp.rpg.core.weapon.AmmoEffect effect, String item) implements Untargeted {}

    /**
     * element is a content id ("fire", "kinetic", ...) -- pure identity, validated at boot; never null.
     *
     * <p>{@code scoredBy} (Update 6, 2026-12-20; Ben, of Shatter Step: "scaling with gear score", like weapons): WHICH
     * gear score scales {@code amount}. {@link ScoredBy#HELD}, the default and every damage authored before it, is the
     * item in the main hand ({@code Caster.triggerScore}); {@link ScoredBy#OWN} is the caster's own best-five score
     * ({@code Caster.ownScore}). Content key {@code gear_score: held | own}.
     */
    record Damage(double amount, String element, ScoredBy scoredBy) implements Targeted {

        public Damage {
            if (scoredBy == null) scoredBy = ScoredBy.HELD;
        }

        /** A damage scaled by the held item: every damage authored before 2026-12-20. */
        public Damage(double amount, String element) {
            this(amount, element, ScoredBy.HELD);
        }

        /** The same scoring, another amount: what a rewrite (an aspect's modify, a tune) builds, so the flag survives. */
        public Damage withAmount(double newAmount) {
            return new Damage(newAmount, element, scoredBy);
        }
    }

    /**
     * WHICH GEAR SCORE SCALES A LITERAL DAMAGE (Update 6, 2026-12-20). Both are frozen on the {@code Caster} at the cast,
     * on the caster's own thread, so a hit landing later (a trail's tick) is priced by the cast that made it.
     */
    enum ScoredBy {
        /** The item in the main hand: {@code Caster.triggerScore}. The default. */
        HELD,
        /** The caster's own gear score, the best-five figure: {@code Caster.ownScore}. */
        OWN;

        /** The score this choice reads off {@code caster}. */
        public int scoreOf(io.github.butterflysmp.rpg.core.combat.Caster caster) {
            return this == OWN ? caster.ownScore() : caster.triggerScore();
        }
    }

    /**
     * Deals the CASTER'S attack-damage stat (base + modifiers), FROZEN AT CAST TIME -- not a literal
     * amount, and not a hit-time read. This is the basic attack: a weapon's declared attack_damage
     * flows into the wielder's ATTACK_DAMAGE stat (a MAIN_HAND modifier), which is captured onto
     * {@code CombatantSnapshot} on the caster's own thread and projected into {@code Caster}, so the
     * swing and the tooltip share one source of truth and a projectile cannot read the store from the
     * target's region. element carries identity exactly like {@link Damage}'s (flavour + cell identity),
     * never a multiplier.
     *
     * The caster's class-damage bonus is added to this at application, and to a literal {@link Damage}
     * equally -- so "which effect type" no longer decides whether class-typed gear reaches a payload.
     * The held weapon's class does. Costed/ability payloads keep the literal {@link Damage}.
     */
    record WeaponDamage(String element, double multiplier) implements Targeted {

        /**
         * THE MULTIPLIER (the seat's FR2, 2026-12-08; BEN, of Fracture: "deals an extra 50% damage"): ONE more factor on
         * the WHOLE of the hit, after every other term (score, enchant, class and level bonus, charge, crit), so the hit
         * sends exactly {@code multiplier x} what the same swing's plain hit would have. Optional in content
         * ({@code multiplier:}), {@link #NONE} when absent, and {@code x * 1.0 == x}, so every weapon_damage authored
         * before it is bit-for-bit unchanged. Refused unless finite and above 0.
         */
        public WeaponDamage {
            if (!(multiplier > 0) || Double.isInfinite(multiplier)) {
                throw new IllegalArgumentException("Effect 'weapon_damage' multiplier must be above 0, got: " + multiplier);
            }
        }

        /** No multiplier: every weapon_damage before FR2. */
        public static final double NONE = 1.0;

        public WeaponDamage(String element) {
            this(element, NONE);
        }
    }

    record Heal(double amount) implements Targeted {}

    record Knockback(double strength) implements Targeted {}

    /** e.g. "scorch", "slow", "suppress" -- resolved by the status registry. */
    record Status(String statusId, int durationTicks, int amplifier) implements Targeted {}

    /**
     * Applies nested effects to everything in radius ONCE, on the frame it is applied.
     * An explosion's splash, as against Area's lingering field.
     *
     * Applied inline, never scheduled. The Paper adapter clamps a zero delay up to one
     * tick, so scheduling this would put the splash a frame behind the bang -- and it is
     * a bang: the whole point is that it lands with the visual, not after it.
     *
     * Nested effects are Targeted only, for the same reason Area's are: it forbids a
     * Burst of Bursts, and a Visual that would present once per victim.
     *
     * <p>{@code needsSight} (content key {@code needs_sight}, optional, default {@link #DEFAULT_NEEDS_SIGHT} = false; Ben,
     * 2026-12-20: "Yes, walls block it", for the Blast Fungus): when true, a body in the radius is hit only if one of its
     * three sight lines from the blast's centre is clear of blocks ({@link io.github.butterflysmp.rpg.core.combat.BurstSight}).
     * When false the burst hits every body in its radius, walls or not, exactly as every burst did before.
     */
    record Burst(double radius, List<Targeted> effects, boolean needsSight) implements Untargeted {

        /** A burst that does not say {@code needs_sight} goes through walls, as every burst did before 2026-12-20. */
        public static final boolean DEFAULT_NEEDS_SIGHT = false;

        public Burst {
            if (radius <= 0) {
                throw new IllegalArgumentException("Effect 'burst' radius must be > 0, got: " + radius);
            }
            effects = List.copyOf(effects);
        }

        /** A burst with no {@code needs_sight}: {@link #DEFAULT_NEEDS_SIGHT}. */
        public Burst(double radius, List<Targeted> effects) {
            this(radius, effects, DEFAULT_NEEDS_SIGHT);
        }
    }

    /**
     * Applies nested effects to everything in radius, repeatedly.
     *
     * Nested effects are Targeted only, which forbids two things by construction:
     * a nested Area (an area spawning areas every pulse is an unbounded
     * fan-out of scheduled tasks) and a nested Visual (it would present at the
     * area's origin once per combatant per pulse, not at each victim).
     */
    record Area(double radius, int durationTicks, int tickInterval,
                List<Targeted> effects) implements Untargeted {

        public Area {
            // A tickInterval of 0 makes EffectApplier.tickArea reschedule itself forever
            // at zero delay: next = elapsed + 0 never exceeds durationTicks. On a server
            // that is an unbounded task storm, not a hang you would notice in a test.
            // Checked here rather than in AbilityLoader so every caller is defended; the
            // loader's catch(RuntimeException) still turns it into a named, skipped file.
            if (tickInterval <= 0) {
                throw new IllegalArgumentException("Effect 'area' tick_interval must be > 0, got: "
                        + tickInterval);
            }
            if (radius <= 0) {
                throw new IllegalArgumentException("Effect 'area' radius must be > 0, got: " + radius);
            }
            effects = List.copyOf(effects);
        }
    }

    /** WHO a use of a shape affects: the use's predicate, never the shape's. */
    enum Affects {
        /** Every combatant that is not a player (and never the caster). The test fixture's. */
        MOBS,
        /** Every player (never the caster). A creative or spectator player is exempted by the handle. */
        PLAYERS
    }

    /**
     * THE VOID IMPLOSION, NAMED FROM CONTENT ({@code type: implosion}; PLAN-dragon-mobs.md, the 2026-11-17 brief's
     * Part D). Applied inline on the frame it lands, like a {@link Burst}: everyone inside the shape's reach whom
     * {@code affects} names is pulled toward the origin by the shape ({@code CombatantHandle#applyPull}, which reads the
     * victim's footing on its own thread), and, when the use authors {@code damage}, dealt that damage x the shape's
     * falloff at its distance first. The {@code visual} (or null) is drawn ONCE at the origin at the shape's reach
     * ({@code CombatWorld#present(Vec3, String, double)}). Its first use is the Phage's blast, which does not go
     * through here: a mob's blast is priced by the mob rules, not by a caster.
     *
     * <pre>
     * on_hit:
     *   - type: implosion
     *     reach: 5                       # BLOCKS, origin to feet, inclusive
     *     falloff: vanilla_explosion     # or flat: the share of `damage` taken at distance d
     *     pull: 1.0                      # a MULTIPLIER of the push's horizontal part, toward the origin
     *     lift: 0                        # optional, default 0: a MULTIPLIER of the push's lift (0 stays grounded)
     *     resistance: knockback          # explosion_knockback | knockback | none: the attribute that cuts it
     *     affects: mobs                  # or players
     *     visual: void_implosion         # optional, drawn at the reach
     *     damage: { amount: 6, element: void }   # optional
     * </pre>
     */
    record Implosion(io.github.butterflysmp.rpg.core.shape.Implosion shape, Affects affects, String visual,
                     Damage damage) implements Untargeted {

        public Implosion {
            if (shape == null) throw new IllegalArgumentException("Effect 'implosion' needs a shape");
            if (affects == null) throw new IllegalArgumentException("Effect 'implosion' needs 'affects'");
        }
    }

    /** Presentation only. Delegated to CombatWorld.present. */
    record Visual(String visualId) implements Untargeted {}

    /**
     * Throws a fan of REAL items from the caster, then runs ONE per-tick loop per ember: each
     * tick it draws {@code trail} at the item's LIVE position and counts the fuse down, and when
     * the fuse reaches zero it detonates {@code burst} (mob-only) right there and removes the
     * item. The thrown item IS the marker: vanilla physics flies and lands it, so there is no
     * landing detection, no separate marker, and no resting-item pop. This is the old Blast
     * Fungus mechanism.
     *
     * The per-tick loop earns two things at once. The {@code trail} is a clean particle LINE:
     * one flame per tick at where the item actually is, so the item's own motion draws the arc
     * (as opposed to the old scattered trail, or a computed flight path that no longer exists).
     * And because the loop re-enters the item's region every tick to read its position, the
     * detonation runs on the region that owns the item -- region-correct on Folia, exactly as
     * ProjectileFlight re-enters each tick for the grenade.
     *
     * Directions are the caster's facing rotated horizontally by each of {@code anglesDegrees};
     * each item launches at {@code speed} with a touch of {@code launchLift} so it arcs.
     * {@code itemId} is the material thrown (e.g. blaze_powder). {@code visual} is presented at
     * the detonation point when the fuse fires (a boom/flash), or null for none. {@code trail}
     * is the per-tick flight particle id, or null for a bare item.
     *
     * {@code speed} is a real launch velocity (blocks/tick), interpreted by the adapter's
     * physical item -- NOT the old virtual per-tick flight step, so it lives on a different
     * scale and is tuned by feel on the content loop.
     */
    record ThrowEmbers(List<Double> anglesDegrees, double speed, double launchLift,
                       String itemId, int fuseTicks, Burst burst, String visual, String trail)
            implements Untargeted {

        public ThrowEmbers {
            if (anglesDegrees.isEmpty()) {
                throw new IllegalArgumentException("Effect 'throw_embers' needs at least one angle");
            }
            if (fuseTicks < 1) {
                throw new IllegalArgumentException(
                        "Effect 'throw_embers' fuse_ticks must be >= 1, got: " + fuseTicks);
            }
            anglesDegrees = List.copyOf(anglesDegrees);
        }

        /**
         * The launch direction of each ember: {@code facing} rotated horizontally by each
         * angle. Pure geometry, so a mutation to the rotation -- or to how an angle is applied
         * -- reddens a unit test rather than surfacing only in a boot.
         */
        public static List<Vec3> fan(Vec3 facing, List<Double> anglesDegrees) {
            return anglesDegrees.stream().map(facing::rotateAboutY).toList();
        }
    }
}
