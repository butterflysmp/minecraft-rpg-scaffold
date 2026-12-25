package io.github.butterflysmp.rpg.core.enchant;

import java.util.List;

/**
 * WHAT A BEHAVIOURAL ENCHANT DOES (the seat's B1, 2026-11-23): an effect type the engine knows, with its parameters, the
 * per-level ones as lists, all declared in the enchant's YAML. No weapon id and no enchant id is written in Java; the
 * loader ({@code EnchantLoader}) builds one of these from a file's block and refuses a malformed one by name.
 *
 * <p>A {@code sealed} interface: only the records listed in {@code permits} may implement it, so a {@code switch} over
 * it must answer for every kind (one line for a reader rusty at Java: the compiler checks the list is complete).
 */
public sealed interface EnchantBehaviour permits EnchantBehaviour.Shockwave, EnchantBehaviour.Airburst,
        EnchantBehaviour.Shatter, EnchantBehaviour.FocusedBeam, EnchantBehaviour.GrantTrigger, EnchantBehaviour.CastTune,
        EnchantBehaviour.HitChain, EnchantBehaviour.ScorchBoost, EnchantBehaviour.ClusterBombs,
        EnchantBehaviour.DrummingBeat, EnchantBehaviour.RadiantPulse, EnchantBehaviour.Blink, EnchantBehaviour.VoidPull,
        EnchantBehaviour.SoulSiphon, EnchantBehaviour.Fragmentation, EnchantBehaviour.ManaSiphon, EnchantBehaviour.Haze {

    /**
     * {@code effect: haze}'s block (the seat's brief of 2026-12-23, H1): the BONUS beside its value_by_level (the ticks of
     * invisibility). {@code damagePercent} is what the one firing that breaks the haze adds (Ben: "30%"), above 0, one for
     * every level. The rules are {@code core.combat.Hazes}: it acts on a KILL and at a FIRING, never on a hit.
     */
    record Haze(double damagePercent) implements EnchantBehaviour {
        public Haze {
            if (!(damagePercent > 0 && Double.isFinite(damagePercent))) {
                throw new IllegalArgumentException("haze damage_percent must be above 0, was " + damagePercent);
            }
        }
    }

    /**
     * {@code effect: mana_siphon}'s block (the seat's brief of 2026-12-22, M1): the CHANCE beside its value_by_level (the
     * mana), Soul Siphon's block for the mana pool. {@code chancePercent} is the percent of a counted kill that pays (Ben:
     * "20%"), above 0 and at most 100, one for every level. The rule is {@code core.combat.ManaSiphon}; it acts on a KILL,
     * never on a hit, a cast or a flight.
     */
    record ManaSiphon(double chancePercent) implements EnchantBehaviour {
        public ManaSiphon {
            if (!(chancePercent > 0 && chancePercent <= 100)) {
                throw new IllegalArgumentException("mana_siphon chance_percent must be above 0 and at most 100, was "
                        + chancePercent);
            }
        }

        /** The chance a draw in [0, 1) is compared against: {@code chancePercent / 100}. */
        public double chance() {
            return io.github.butterflysmp.rpg.core.combat.ManaSiphon.chanceFromPercent(chancePercent);
        }
    }

    /**
     * {@code effect: fragmentation}'s block (Fragmentation, the Crystal Shard Staff's; the seat's brief of 2026-12-21, G1 and
     * G2). Ben, verbatim: "Crystals split on impact hitting all targets in a 3 block radius dealing 4/8/12 damage"; asked,
     * "Only the others", "Yes, with gear score" and "Yes, walls block it". When a projectile of the weapon {@code weaponId}'s
     * own cast HITS A MOB, every OTHER mob whose body is within {@code radius} blocks of the point of impact (and, with
     * {@code needsSight}, in clear sight of it) takes {@link #damageAt} the level, in {@code element}, ONCE, as SECONDARY
     * damage through the same Damage arm the weapon's own hit uses ({@code core.ability.effect.CrystalSplit}). {@code visual}
     * plays at each mob a fragment hits, or nothing when null. Refused by name: a blank weapon or element; a damage or
     * radius not above 0.
     */
    record Fragmentation(String weaponId, List<Double> damageByLevel, String element, double radius, boolean needsSight,
                         String visual) implements EnchantBehaviour {
        public Fragmentation {
            if (weaponId == null || weaponId.isBlank()) throw new IllegalArgumentException("fragmentation needs its weapon id");
            damageByLevel = positive("damage_by_level", damageByLevel);
            if (element == null || element.isBlank()) throw new IllegalArgumentException("fragmentation element is required");
            if (!(radius > 0) || Double.isInfinite(radius)) {
                throw new IllegalArgumentException("fragmentation radius must be above 0, was " + radius);
            }
            if (visual != null && visual.isBlank()) visual = null;
        }

        /** The damage at {@code level} (1-based), clamped into the authored levels, BEFORE the hit's terms. */
        public double damageAt(int level) {
            return damageByLevel.get(clamp(level, damageByLevel.size()) - 1);
        }

        public int levels() {
            return damageByLevel.size();
        }
    }

    /**
     * {@code effect: soul_siphon}'s block (the seat's brief of 2026-12-20, F2): the CHANCE beside its value_by_level (the
     * extra souls), as Radiant Pulse's block carries its radius beside its heal. {@code chancePercent} is the percent of a
     * counted kill that pays (the old game's "20% flat proc chance ... regardless of tier"), above 0 and at most 100. No
     * per-level list: the chance is one for every level, so any max_level fits it. The rule is {@code core.souls.SoulSiphon};
     * it acts on a KILL, never on a hit, a cast or a flight.
     */
    record SoulSiphon(double chancePercent) implements EnchantBehaviour {
        public SoulSiphon {
            if (!(chancePercent > 0 && chancePercent <= 100)) {
                throw new IllegalArgumentException("soul_siphon chance_percent must be above 0 and at most 100, was "
                        + chancePercent);
            }
        }

        /** The chance as a draw in [0, 1) is compared against it: {@code chancePercent / 100}. */
        public double chance() {
            return io.github.butterflysmp.rpg.core.souls.SoulSiphon.chanceFromPercent(chancePercent);
        }
    }

    /**
     * {@code effect: void_pull} (Voidpiercer, the Whisper of the Void's; the seat's brief R1, 2026-12-18). Ben, verbatim:
     * "targets that are hit have the Phage's void pull placed at their feet. The weapon enchant will be used to increase
     * it's power. Default the void pull is 4 blocks and every 4th shot. Level 1 is 5 blocks, level 2 is 6 blocks and 3rd
     * shot, level 3 is 7 blocks and 2nd shot." The DEFAULT row is the WEAPON's ({@code EffectSpec.ShotPull}); this
     * carries the three bought levels: {@code reachByLevel} the pull's reach in BLOCKS (its radius, origin to feet), and
     * {@code everyByLevel} which arrow carries it (every Nth, a whole number of 1 or more). {@link VoidPulls#inForce} is
     * the one place that picks the row in force. Refused by name: a blank weapon; a reach not above 0; an N below 1; two
     * lists of different lengths.
     */
    record VoidPull(String weaponId, List<Double> reachByLevel, List<Integer> everyByLevel) implements EnchantBehaviour {
        public VoidPull {
            if (weaponId == null || weaponId.isBlank()) throw new IllegalArgumentException("void_pull needs its weapon id");
            reachByLevel = positive("reach_by_level", reachByLevel);
            if (everyByLevel == null || everyByLevel.isEmpty()) {
                throw new IllegalArgumentException("every_by_level is required: one value per level");
            }
            for (int i = 0; i < everyByLevel.size(); i++) {
                Integer n = everyByLevel.get(i);
                if (n == null || n < 1) {
                    throw new IllegalArgumentException("every_by_level at level " + (i + 1)
                            + " must be 1 or more (every Nth arrow), was " + n);
                }
            }
            everyByLevel = List.copyOf(everyByLevel);
            if (reachByLevel.size() != everyByLevel.size()) {
                throw new IllegalArgumentException("void_pull reach_by_level has " + reachByLevel.size()
                        + " entries and every_by_level " + everyByLevel.size() + "; one each per level");
            }
        }

        /** The reach at {@code level} (1-based, clamped into the authored levels), in blocks. */
        public double reachAt(int level) {
            return reachByLevel.get(clamp(level, reachByLevel.size()) - 1);
        }

        /** Which arrow carries the pull at {@code level} (1-based, clamped): every Nth. */
        public int everyAt(int level) {
            return everyByLevel.get(clamp(level, everyByLevel.size()) - 1);
        }

        public int levels() {
            return reachByLevel.size();
        }
    }

    /**
     * {@code effect: drumming_beat} (Drumming Beat, the Bone Club's; the seat's M3 to M8, 2026-11-26). Ben: "every
     * consecutive hit adds 3/4/5 critical chance. Same conditions" / "No there is no bonus ceiling, landing a crit doesn't
     * reset it". A per-player STREAK of consecutive fully charged primary melee hits on mobs by the weapon {@code weaponId}
     * while this is active on it; the hit made at streak n is rolled with crit chance + {@code stepPercent x n} points
     * ({@link DrumBeats#decide}, asked at the one melee crit roll). It resets on a hit below full charge, on a hit more than
     * {@code gapTicks} after the last counted one, and on the weapon leaving the main hand. Per level: the step, in percent
     * points. {@code beatSound} and {@code resetSound} are Minecraft sound keys (M7, SEAT PLACEHOLDER), null for none.
     */
    record DrummingBeat(String weaponId, int gapTicks, List<Double> stepPercentByLevel, String beatSound,
                        String resetSound) implements EnchantBehaviour {
        public DrummingBeat {
            if (weaponId == null || weaponId.isBlank()) throw new IllegalArgumentException("drumming_beat needs its weapon id");
            if (gapTicks < 1) throw new IllegalArgumentException("drumming_beat gap_ticks must be 1 or more, was " + gapTicks);
            stepPercentByLevel = positive("step_percent_by_level", stepPercentByLevel);
            if (beatSound != null && beatSound.isBlank()) beatSound = null;
            if (resetSound != null && resetSound.isBlank()) resetSound = null;
        }

        /** The step at {@code level} (1-based, clamped into the authored levels), in percent points. */
        public double stepPercentFor(int level) {
            return stepPercentByLevel.get(clamp(level, stepPercentByLevel.size()) - 1);
        }

        public int levels() {
            return stepPercentByLevel.size();
        }
    }

    /**
     * {@code effect: scorch_boost} (Mana Burn; the seat's ruling of 2026-11-24 on PR F). Ben: "Increases Scorch and Ignite
     * damage by 10/20/30%". A primary hit by a weapon carrying it STAMPS the scorch it applies with {@link #percentFor}
     * its level ({@code BehaviourHits.scorchStamp}, carried in {@code HitAccrual}); the stamped scorch's TICK and its
     * Ignite are multiplied by {@code 1 + percent / 100} (F2). The cap is not changed. Per level: the percent.
     */
    record ScorchBoost(List<Double> percentByLevel) implements EnchantBehaviour {
        public ScorchBoost {
            percentByLevel = positive("percent_by_level", percentByLevel);
        }

        /** The stamp a hit at {@code level} carries, in percent. */
        public double percentFor(int level) {
            return percentByLevel.get(clamp(level, percentByLevel.size()) - 1);
        }

        public int levels() {
            return percentByLevel.size();
        }
    }

    /**
     * {@code effect: hit_chain} (Wildfire, the Living Lantern's; the seat's brief of 2026-11-24, PR E). Ben: "Consecutive
     * hits increase damage by +5/10/15% each hit (+60% cap)" / "Same Target, 3s rolling just like Kinetic Tremors, no" /
     * "B". A primary hit by the weapon {@code weaponId}'s own cast on a mob extends that mob's chain when it lands within
     * {@code windowTicks} of the previous one ({@link HitChains}); the n-th hit of a chain deals its damage times
     * {@link #factorFor} = {@code 1 + min(capPercent, stepPercent x (n - 1)) / 100}. Per level: the step.
     */
    record HitChain(String weaponId, int windowTicks, double capPercent, List<Double> stepPercentByLevel)
            implements EnchantBehaviour {
        public HitChain {
            if (weaponId == null || weaponId.isBlank()) throw new IllegalArgumentException("hit_chain needs its weapon id");
            if (windowTicks < 1) throw new IllegalArgumentException("hit_chain window_ticks must be 1 or more, was " + windowTicks);
            if (!(capPercent > 0) || Double.isInfinite(capPercent)) {
                throw new IllegalArgumentException("hit_chain cap_percent must be above 0, was " + capPercent);
            }
            stepPercentByLevel = positive("step_percent_by_level", stepPercentByLevel);
        }

        /** The factor of the {@code n}-th hit of a chain (1-based) at {@code level}. */
        public double factorFor(int level, int n) {
            double step = stepPercentByLevel.get(clamp(level, stepPercentByLevel.size()) - 1) / 100.0;
            return 1 + Math.min(capPercent / 100.0, step * (n - 1));
        }

        public int levels() {
            return stepPercentByLevel.size();
        }
    }

    /**
     * {@code effect: cast_tune} (the seat's G4, 2026-11-24; Ben: "This will just be the normal attack of the weapon and will
     * slightly increase the stats."). THE ONE SEAM FOR A NUMERIC CHANGE TO A WEAPON'S OWN RIGHT CLICK, not one behaviour
     * type per enchant: the file names WHICH QUANTITY of the cast it moves and the value per level, and
     * {@code CastTunes.tune} applies it when the weapon {@code weaponId} makes that cast (the weapon in hand at each shot,
     * ruling 1). Four quantities, each the brief's:
     *
     * <ul>
     *   <li>{@link Quantity#DAMAGE}: ADDED to the authored amount of every literal damage in the cast's on_hit, before
     *       every other term (G5), so the gear score scales it exactly as it scales the base.</li>
     *   <li>{@link Quantity#RANGE}: ADDED to a ray's range (a volley's inner ray's too), in blocks.</li>
     *   <li>{@link Quantity#SHOTS}: a volley's shot count, SET to the value (Ben: "Increases volley count to 4/5/6").</li>
     *   <li>{@link Quantity#WINDUP}: SUBTRACTED from a volley's wind-up, in whole ticks.</li>
     *   <li>{@link Quantity#COOLDOWN}: SUBTRACTED from the cast's cooldown, in whole ticks (Fast and Fungal, F7,
     *       2026-11-26; replaced 2026-12-22 by Rapid Growth, so no shipped enchant authors it now). A cut that would leave
     *       the cooldown at 0 or below throws where {@code CastTunes} builds it.</li>
     *   <li>{@link Quantity#SPREAD_COUNT}: ADDED to a projectile spread's count, in whole bodies (Rapid Growth, the seat's
     *       G1, 2026-12-22; Ben: "+1/2/3 Spores"). The spread keeps its shape (a ring its angle, a polygon its radius). It is
     *       its own quantity, not SHOTS, because SHOTS SETS a volley's count and this ADDS to a spread's.</li>
     * </ul>
     *
     * <p>The record refuses what it can see: a blank weapon, no levels, a damage or range addition not above 0, a shot count
     * that is not a whole number of 1 or more, a wind-up cut that is not a whole number of ticks of 1 or more. Whether the
     * named weapon's cast HAS the quantity, and whether a level would make it invalid, are the loader's (it can see the
     * weapon) and the cast records' own (a wind-up below 0 throws where {@code CastTunes} builds it).
     */
    record CastTune(String weaponId, Quantity quantity, List<Double> valueByLevel) implements EnchantBehaviour {

        /** Which quantity of the weapon's right click it moves. */
        public enum Quantity { DAMAGE, RANGE, SHOTS, WINDUP, COOLDOWN, SPREAD_COUNT }

        public CastTune {
            if (weaponId == null || weaponId.isBlank()) throw new IllegalArgumentException("cast_tune needs its weapon id");
            if (quantity == null) throw new IllegalArgumentException("cast_tune quantity is required");
            if (valueByLevel == null || valueByLevel.isEmpty()) {
                throw new IllegalArgumentException("cast_tune value_by_level is required: one value per level");
            }
            for (int i = 0; i < valueByLevel.size(); i++) {
                Double v = valueByLevel.get(i);
                boolean whole = v != null && v == Math.rint(v);
                boolean ok = switch (quantity) {
                    case DAMAGE, RANGE -> v != null && v > 0 && Double.isFinite(v);
                    case SHOTS, WINDUP, COOLDOWN, SPREAD_COUNT -> whole && v >= 1 && v <= 10_000;
                };
                if (!ok) {
                    throw new IllegalArgumentException("cast_tune " + quantity.name().toLowerCase(java.util.Locale.ROOT)
                            + " at level " + (i + 1) + " was " + v + "; " + switch (quantity) {
                                case DAMAGE, RANGE -> "it must be above 0";
                                case SHOTS -> "a shot count is a whole number of 1 or more";
                                case WINDUP -> "a wind-up cut is a whole number of ticks, 1 or more";
                                case COOLDOWN -> "a cooldown cut is a whole number of ticks, 1 or more";
                                case SPREAD_COUNT -> "a spread addition is a whole number of bodies, 1 or more";
                            });
                }
            }
            valueByLevel = List.copyOf(valueByLevel);
        }

        /** The value at {@code level} (1-based), clamped into the authored levels. */
        public double valueAt(int level) {
            return valueByLevel.get(clamp(level, valueByLevel.size()) - 1);
        }

        public int levels() {
            return valueByLevel.size();
        }
    }

    /**
     * {@code effect: shockwave}: when the weapon carrying it lands {@code hits} hits on ONE target within the last
     * {@code windowTicks}, and the player's own shockwave cooldown ({@code cooldownTicks}) is clear, a shockwave leaves
     * that target's position and damages every mob within the level's radius (the struck one included), as SECONDARY
     * damage through the same damage path as an ability hit. Per level: {@code damageByLevel} and {@code radiusByLevel},
     * each exactly one entry per level.
     *
     * @param element the damage's element
     * @param visual  a visual id presented once at the shockwave's origin, or null for none
     */
    record Shockwave(int hits, int windowTicks, int cooldownTicks, List<Double> damageByLevel,
                     List<Double> radiusByLevel, String element, String visual) implements EnchantBehaviour {
        public Shockwave {
            if (hits < 1) throw new IllegalArgumentException("shockwave hits must be 1 or more, was " + hits);
            if (windowTicks < 1) throw new IllegalArgumentException("shockwave window_ticks must be 1 or more, was " + windowTicks);
            if (cooldownTicks < 0) throw new IllegalArgumentException("shockwave cooldown_ticks must be 0 or more, was " + cooldownTicks);
            damageByLevel = positive("damage_by_level", damageByLevel);
            radiusByLevel = positive("radius_by_level", radiusByLevel);
            if (damageByLevel.size() != radiusByLevel.size()) {
                throw new IllegalArgumentException("shockwave damage_by_level has " + damageByLevel.size()
                        + " entries and radius_by_level " + radiusByLevel.size() + "; one each per level");
            }
            if (element == null || element.isBlank()) throw new IllegalArgumentException("shockwave element is required");
            if (visual != null && visual.isBlank()) visual = null;
        }

        /** The damage at {@code level} (1-based), clamped into the authored levels. */
        public double damageAt(int level) {
            return damageByLevel.get(clamp(level, damageByLevel.size()) - 1);
        }

        /** The radius at {@code level} (1-based), clamped into the authored levels. */
        public double radiusAt(int level) {
            return radiusByLevel.get(clamp(level, radiusByLevel.size()) - 1);
        }

        /** How many levels it authors. */
        public int levels() {
            return damageByLevel.size();
        }
    }

    /**
     * {@code effect: airburst} (Airburst Flames, 2026-11-23): the weapon's projectile, while it has hit nothing, ENDS
     * once it has TRAVELLED {@code travelBlocks}, and {@code count} bursts leave that point, fanned
     * {@code angleDegrees} apart sideways about its direction of travel ({@code SpreadPattern}: the centre one straight
     * on, the others {@code angleDegrees} either side), each at {@code speed} a tick for a further {@code burstTravelBlocks},
     * each a primary hit of the level's {@code damageByLevel} in {@code element} IN PLACE of the projectile's own damage.
     * A projectile that strikes anything before {@code travelBlocks} lands as authored and never splits.
     *
     * <p>{@code homing} (Ben, 2026-11-23: "I want the Airburst Flames to seek as well"): the bursts' OWN homing block, in
     * the projectile grammar's terms, each burst seeking for itself; null, and they fly straight, as before it.
     */
    record Airburst(double travelBlocks, int count, double angleDegrees, double speed, double burstTravelBlocks,
                    List<Double> damageByLevel, String element,
                    io.github.butterflysmp.rpg.core.ability.CastSpec.Homing homing) implements EnchantBehaviour {
        public Airburst {
            if (!(travelBlocks > 0) || Double.isInfinite(travelBlocks)) {
                throw new IllegalArgumentException("airburst travel_blocks must be above 0, was " + travelBlocks);
            }
            if (count < 2) throw new IllegalArgumentException("airburst count must be 2 or more, was " + count);
            if (!(angleDegrees > 0) || !(angleDegrees < 90)) {
                throw new IllegalArgumentException("airburst angle_degrees must be in (0, 90), was " + angleDegrees);
            }
            if (!(speed > 0) || Double.isInfinite(speed)) {
                throw new IllegalArgumentException("airburst speed must be above 0, was " + speed);
            }
            if (!(burstTravelBlocks > 0) || Double.isInfinite(burstTravelBlocks)) {
                throw new IllegalArgumentException("airburst burst_travel_blocks must be above 0, was " + burstTravelBlocks);
            }
            damageByLevel = positive("damage_by_level", damageByLevel);
            if (element == null || element.isBlank()) throw new IllegalArgumentException("airburst element is required");
        }

        public double damageAt(int level) {
            return damageByLevel.get(clamp(level, damageByLevel.size()) - 1);
        }

        public int levels() {
            return damageByLevel.size();
        }

        /**
         * THE TICKS A BODY AT {@code speedPerTick} TAKES TO TRAVEL {@code blocks}: rounded UP, so the distance is reached
         * and never fallen short of. A tiny epsilon absorbs a quotient that floating point leaves a hair above a whole
         * number. EXECUTED (jshell, 2026-11-23): 14 / 0.35 is exactly 40.0, so Ben's numbers never need it; 2.1 / 0.7 is 3.0000000000000004, whose bare ceil would be 4 (pinned in {@code AirburstTest}). This line said 14 / 0.35 was such a case until that run.
         */
        public static int ticksToTravel(double blocks, double speedPerTick) {
            return Math.max(1, (int) Math.ceil(blocks / speedPerTick - 1e-9));
        }
    }

    /**
     * {@code effect: shatter} (Shatter Caps, the Breacher's; the seat's brief of 2026-11-24). Ben: "Instead of shooting 4
     * cobble right away, it shoots 1 stone that splits into 4 cobble after traveling 5 blocks. The damage of the Stone is
     * 35/60/85" / "1. the usual 40 2. their full reach 3. the same pattern." While it is active on the weapon
     * {@code weaponId}, a press of that weapon's SPREAD projectile launches ONE stone along the aim IN PLACE of the spread:
     * at {@code speed} a tick, its body {@code item}, the weapon's trail, carrying the weapon's own on_hit with every
     * damage replaced by the level's {@code damageByLevel} in {@code element} (a primary hit, through the same damage
     * path as every hit, so the gear score scales it). Once it has TRAVELLED {@code travelBlocks} without a hit it ends
     * and the weapon's OWN cast leaves that point: its spread, speed, item, on_hit and full lifetime, read from the
     * weapon at run time ({@code CastExecutor.shatter}). A stone that hits first lands its damage and never splits.
     *
     * <p>A SECOND BEHAVIOUR TYPE BESIDE {@link Airburst}, NOT A SHARED SEAM: Airburst cuts the AUTHORED shot short and
     * launches the ENCHANT's bursts; this replaces the authored shot with the ENCHANT's stone and launches the WEAPON's
     * shot. A shared seam would have to re-route Airburst's path; a separate type leaves it byte-for-byte as read.
     * {@code weaponId} is checked at the cast (the ability id is {@code <weapon>/<input>}), as a granted trigger's is: the
     * dev command can stage any enchant on any weapon, and the stone must not replace another weapon's spread.
     */
    record Shatter(String weaponId, double travelBlocks, double speed, String item, List<Double> damageByLevel,
                   String element) implements EnchantBehaviour {
        public Shatter {
            if (weaponId == null || weaponId.isBlank()) throw new IllegalArgumentException("shatter needs its weapon id");
            if (!(travelBlocks > 0) || Double.isInfinite(travelBlocks)) {
                throw new IllegalArgumentException("shatter travel_blocks must be above 0, was " + travelBlocks);
            }
            if (!(speed > 0) || Double.isInfinite(speed)) {
                throw new IllegalArgumentException("shatter speed must be above 0, was " + speed);
            }
            if (item != null && item.isBlank()) item = null;
            damageByLevel = positive("damage_by_level", damageByLevel);
            if (element == null || element.isBlank()) throw new IllegalArgumentException("shatter element is required");
        }

        public double damageAt(int level) {
            return damageByLevel.get(clamp(level, damageByLevel.size()) - 1);
        }

        public int levels() {
            return damageByLevel.size();
        }

        /** The ticks the stone takes to travel {@code travelBlocks}: {@link Airburst#ticksToTravel}, the one rule. */
        public int splitTicks() {
            return Airburst.ticksToTravel(travelBlocks, speed);
        }
    }

    /**
     * {@code effect: focused_beam} (Focused Beam, the Cursed Emerald's; the seat's brief of 2026-11-24, PR 2). Ben: "Fires
     * one stronger beam after the wind up." / "1. 108/162/216 2. No piece 3. Everything the same except increase the range
     * to 48 blocks. 4. Yes". While it is active on the weapon {@code weaponId}, a press of that weapon's VOLLEY OF RAYS
     * pays and winds up exactly as the volley does, and then fires ONE ray in place of all its shots: the volley's own
     * inner ray, read at run time, with its range replaced by {@code range} and never piercing, carrying the weapon's
     * on_hit with every damage replaced by the level's {@code damageByLevel} in {@code element} (a primary hit, through
     * the same damage path as every hit, so the gear score scales it), along his aim as it is at the wind-up's end
     * ({@code CastExecutor.focusedBeam}).
     *
     * <p>A FOURTH BEHAVIOUR TYPE, NOT A SEAM SHARED WITH {@link Shatter}: Shatter acts where a SPREAD projectile is
     * expanded ({@code CastExecutor.launch}); this acts where a VOLLEY fires its first shot ({@code CastExecutor.volley}).
     * Sharing a "replace what the weapon launches" seam would route Shatter's (and Airburst's, in {@code launchOne})
     * path through code written for a volley; a separate type leaves both byte-for-byte as their gates read them.
     * {@code weaponId} is checked at the cast (the ability id is {@code <weapon>/<input>}), as Shatter's is: a volley
     * re-reads the held weapon's behaviours at each shot (ruling 1), so a Cursed Emerald swapped in during another
     * weapon's wind-up must not turn that weapon's volley into this beam.
     */
    record FocusedBeam(String weaponId, double range, List<Double> damageByLevel, String element)
            implements EnchantBehaviour {
        public FocusedBeam {
            if (weaponId == null || weaponId.isBlank()) throw new IllegalArgumentException("focused_beam needs its weapon id");
            if (!(range > 0) || Double.isInfinite(range)) {
                throw new IllegalArgumentException("focused_beam range must be above 0, was " + range);
            }
            damageByLevel = positive("damage_by_level", damageByLevel);
            if (element == null || element.isBlank()) throw new IllegalArgumentException("focused_beam element is required");
        }

        public double damageAt(int level) {
            return damageByLevel.get(clamp(level, damageByLevel.size()) - 1);
        }

        public int levels() {
            return damageByLevel.size();
        }
    }

    /**
     * {@code effect: grant_trigger} (Lapis Crystal's D1, 2026-11-23): while the enchant is the ACTIVE candidate of its
     * slot at level 1 or more (B2), the weapon {@code weaponId} gains a trigger on {@code input} that casts
     * {@code ability}, an ability authored in the EXISTING grammar (its cost, cooldown, cast and effects are content).
     * The ability's id is {@code <enchant id>/<input>}, so its cooldown is its own, apart from the weapon's triggers'.
     * Only on that weapon: the same state staged on another weapon by the dev command grants nothing
     * ({@code GrantedTriggers}).
     */
    record GrantTrigger(String weaponId, String input,
                        io.github.butterflysmp.rpg.core.ability.AbilityDefinition ability) implements EnchantBehaviour {
        public GrantTrigger {
            if (weaponId == null || weaponId.isBlank()) throw new IllegalArgumentException("grant_trigger needs its weapon");
            if (input == null || input.isBlank()) throw new IllegalArgumentException("grant_trigger input is required");
            if (ability == null) throw new IllegalArgumentException("grant_trigger ability is required");
        }
    }

    /**
     * CLUSTER BOMBS (the seat's F9 and F10, 2026-11-26, the Blast Fungus; Ben: "throws 1 big blast fungus that splits into 3
     * dealing 55/80/105" / "the 3 that split from it deal the normal 55 damage" / "Split out in a triangle shape" / "make
     * the blast size of the big bomb 5 blocks"). While ACTIVE, the weapon's fused spread is replaced, below the commit, by
     * ONE big chunk straight down the aim, on the WEAPON's own flight (its speed, gravity, fuse and trail, read at run
     * time) and the same fuse rules (F1, F2). When it goes off it lands {@code damageByLevel} in {@code element} in a burst
     * of {@code radius} (the weapon's own on_hit with its burst rewritten, {@code BehaviourCasts.clusterBig}), and at the
     * same moment {@code splitCount} ORDINARY chunks leave that point on a horizontal triangle, one point along the throw's
     * heading, each thrown with {@code splitLift} up and the outward speed that brings it to rest {@code splitDistance}
     * out on level ground ({@code core.combat.ClusterSplit}), each with its own fuse of {@code splitFuseTicks} from the
     * split, each going off as the weapon's own chunk (its on_hit, its 55, its radius 3).
     *
     * <p>{@code item} is the big chunk's body (null: the weapon's own item).
     *
     * <p>{@code needsSight} (the block's {@code needs_sight}, optional, default false; Ben, 2026-12-20: "Yes, walls block
     * it"): the BIG blast's burst needs a clear line to each body it hits, as {@code EffectSpec.Burst#needsSight}. The
     * split chunks are the weapon's own and follow the weapon's burst.
     */
    record ClusterBombs(String weaponId, List<Double> damageByLevel, String element, double radius, String item,
                        int splitCount, double splitDistance, int splitFuseTicks, double splitLift, boolean needsSight)
            implements EnchantBehaviour {

        /** A block with no {@code needs_sight}: the big blast goes through walls, as the burst default. */
        public ClusterBombs(String weaponId, List<Double> damageByLevel, String element, double radius, String item,
                            int splitCount, double splitDistance, int splitFuseTicks, double splitLift) {
            this(weaponId, damageByLevel, element, radius, item, splitCount, splitDistance, splitFuseTicks, splitLift,
                    io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Burst.DEFAULT_NEEDS_SIGHT);
        }

        public ClusterBombs {
            if (weaponId == null || weaponId.isBlank()) throw new IllegalArgumentException("cluster_bombs needs its weapon id");
            damageByLevel = positive("damage_by_level", damageByLevel);
            if (element == null || element.isBlank()) throw new IllegalArgumentException("cluster_bombs element is required");
            if (!(radius > 0) || Double.isInfinite(radius)) {
                throw new IllegalArgumentException("cluster_bombs radius must be above 0, was " + radius);
            }
            if (item != null && item.isBlank()) item = null;
            if (splitCount < 1) throw new IllegalArgumentException("cluster_bombs split_count must be 1 or more, was " + splitCount);
            if (!(splitDistance > 0) || Double.isInfinite(splitDistance)) {
                throw new IllegalArgumentException("cluster_bombs split_distance must be above 0, was " + splitDistance);
            }
            if (splitFuseTicks < 1) {
                throw new IllegalArgumentException("cluster_bombs split_fuse_ticks must be 1 or more, was " + splitFuseTicks);
            }
            if (!(splitLift > 0) || Double.isInfinite(splitLift)) {
                throw new IllegalArgumentException("cluster_bombs split_lift must be above 0, was " + splitLift);
            }
        }

        public double damageAt(int level) {
            return damageByLevel.get(clamp(level, damageByLevel.size()) - 1);
        }

        public int levels() {
            return damageByLevel.size();
        }
    }

    private static List<Double> positive(String key, List<Double> values) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException(key + " is required: one value per level");
        }
        for (int i = 0; i < values.size(); i++) {
            Double v = values.get(i);
            if (v == null || !(v > 0) || v.isInfinite()) {
                throw new IllegalArgumentException(key + " at level " + (i + 1) + " must be above 0, was " + v);
            }
        }
        return List.copyOf(values);
    }

    /**
     * {@code effect: radiant_pulse}'s block (the seat's T1, 2026-12-01): the named fields beside its value_by_level (the
     * heal). {@code radius} in blocks, feet to feet (Ben: "8 Block Radius"); {@code intervalTicks} the pulse's interval
     * before Pulsar (Ben: "every 12s", 240). The look on each body actually healed, as the tome's behaviour block declared
     * it before 2026-12-01: {@code particle} x {@code particleCount}, a {@code heartParticle} once, and a {@code sound} to a
     * healed player (H9, SEAT PLACEHOLDER 2026-11-26). Each look field may be null for none. No per-level list: it has no
     * levels of its own, so any max_level fits it.
     */
    record RadiantPulse(double radius, int intervalTicks, String particle, int particleCount, String heartParticle,
                        String sound) implements EnchantBehaviour {
        public RadiantPulse {
            if (!(radius > 0) || Double.isInfinite(radius)) {
                throw new IllegalArgumentException("radiant_pulse radius must be above 0, was " + radius);
            }
            if (intervalTicks < 1) {
                throw new IllegalArgumentException("radiant_pulse interval_ticks must be 1 or more, was " + intervalTicks);
            }
            if (particle != null && particle.isBlank()) particle = null;
            if (heartParticle != null && heartParticle.isBlank()) heartParticle = null;
            if (sound != null && sound.isBlank()) sound = null;
            if (particle != null && particleCount < 1) {
                throw new IllegalArgumentException("radiant_pulse particle_count must be 1 or more with a particle, was "
                        + particleCount);
            }
        }
    }

    /**
     * {@code effect: blink}'s block (the seat's B1, 2026-12-01): the named fields beside its value_by_level (the CHARGES).
     * {@code triggerRadius} (Ben: "Any mob within 5 blocks radius"), {@code range} (Ben: "Somewhere within 16 blocks"),
     * {@code clearRadius} (Ben: "no mobs within 5 blocks"), all feet to feet; {@code invisibilityTicks} before Mirage (Ben:
     * "change the invisibility time to 6s", 120); {@code rechargeTicks} for ONE charge to come back (Ben's "60s cooldown",
     * 1200). The look where he leaves and arrives, as the tome's behaviour block declared it before 2026-12-01: a
     * {@code particle} x {@code particleCount} and a {@code sound} (K11, SEAT PLACEHOLDER 2026-11-26); each may be null.
     */
    record Blink(double triggerRadius, double range, double clearRadius, int invisibilityTicks, int rechargeTicks,
                 String particle, int particleCount, String sound) implements EnchantBehaviour {
        public Blink {
            if (!(triggerRadius > 0) || Double.isInfinite(triggerRadius)) {
                throw new IllegalArgumentException("blink trigger_radius must be above 0, was " + triggerRadius);
            }
            if (!(range > 0) || Double.isInfinite(range)) {
                throw new IllegalArgumentException("blink range must be above 0, was " + range);
            }
            if (!(clearRadius >= 0) || Double.isInfinite(clearRadius)) {
                throw new IllegalArgumentException("blink clear_radius must be 0 or more, was " + clearRadius);
            }
            if (invisibilityTicks < 1) {
                throw new IllegalArgumentException("blink invisibility_ticks must be 1 or more, was " + invisibilityTicks);
            }
            if (rechargeTicks < 1) {
                throw new IllegalArgumentException("blink recharge_ticks must be 1 or more, was " + rechargeTicks);
            }
            if (particle != null && particle.isBlank()) particle = null;
            if (sound != null && sound.isBlank()) sound = null;
            if (particle != null && particleCount < 1) {
                throw new IllegalArgumentException("blink particle_count must be 1 or more with a particle, was "
                        + particleCount);
            }
        }
    }

    private static int clamp(int level, int levels) {
        return Math.max(1, Math.min(level, levels));
    }
}
