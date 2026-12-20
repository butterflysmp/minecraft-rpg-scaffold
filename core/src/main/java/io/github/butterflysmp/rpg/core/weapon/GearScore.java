package io.github.butterflysmp.rpg.core.weapon;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * An item's power rating, and everything the rating decides. 100 is the game as it plays today.
 *
 * <p>Pure, zero dependencies, and the whole of the arithmetic. The impure half -- reading a slot off
 * a {@code PlayerInventory}, reading the stamp off a PDC -- lives in {@code paper/}, which gathers
 * PLAIN NUMBERS and hands them here. Same split as {@code CombatantSnapshot} and {@code VaultCodec};
 * {@code PlayerLevel} is the closest sibling in shape.
 *
 * <h2>*** GS 100 IS EXACTLY THE GAME AS IT PLAYS TODAY. THAT IS WHAT MAKES THIS SHIPPABLE. ***</h2>
 *
 * {@link #scaledDamage} is {@code authored * score / 100}, so <b>every number in every content file
 * keeps its current meaning</b> and nothing needs re-tuning. GS 500 is 5x. An item with no stamp
 * reads {@link #ABSENT}, which is 100, so <b>gear minted before this slice behaves exactly as it did
 * before it</b> -- no stamp, no migration, no schema bump. That is {@code lifetimeXp}'s case:
 * absence has a CORRECT reading rather than a missing one.
 *
 * <h2>*** THREE DIFFERENT QUANTITIES ARE ALL 100 TODAY, AND NO TEST CAN TELL THEM APART ***</h2>
 *
 * {@link #BASELINE}, {@link #MIN} and {@link #ABSENT} are numerically equal and mean three unrelated
 * things -- <b>the divisor</b>, <b>the floor</b>, and <b>what an unstamped item reads as</b>. Swap
 * any two in the code and every row in the suite stays green, because both readings are the same
 * number. This is CLAUDE.md's collision rule arriving in the constants rather than in a fixture:
 * <i>"when two independent quantities in a row are equal, at least one of them is not being
 * tested."</i>
 *
 * <p><b>Naming all three IS the protection, and it is the only one available.</b> There is no
 * staging that separates them while they are equal, so a reader who finds {@code / 100} written as
 * {@code / MIN} has no test that will ever object. Ben moves any one of the three and the other two
 * must not move with it.
 *
 * <h2>WHAT SCALES: WEAPON DAMAGE AND ARMOUR DEFENSE. NOTHING ELSE.</h2>
 *
 * Operator's ruling. {@code attackSpeed}, sweep, {@code quiverSize}, {@code reloadTicks}, crit, mana
 * and both regens stay AUTHORED AND UNTOUCHED -- <b>those are feel, not power</b>. Two named doors
 * rather than one {@code scaled()} for that reason: each names what must not come through it, and
 * the arithmetic is written once behind them so the two cannot drift.
 *
 * <p><b>RARITY DOES NOT ENTER ANY OF THIS.</b> Rarity and power are independent axes -- an EXOTIC can
 * roll low and a COMMON can roll high -- and rarity keeps meaning exactly what it means today:
 * colour, and the enchant candidate pool. There is deliberately no {@code Rarity} parameter anywhere
 * in this class, and adding one would be the change that has to be argued for.
 *
 * <h2>*** UNTIL MOBS SCALE, THE SERVER GETS EASIER -- AND {@link #MIN} IS WHY THAT IS SURVIVABLE ***</h2>
 *
 * Scaling ships now against unscaled mobs. Ben ruled it: nobody plays on it yet. <b>The floor is
 * what bounds the damage at 5x rather than 500x</b> -- without a minimum, a score could be any
 * fraction of the baseline and the arithmetic has no lower stop at all. So {@link #MIN} is not a
 * tuning number and <b>must not be casually lowered</b>; it is the bound that makes an unscaled-mob
 * world playable, and lowering it re-opens a hole nothing else in this class closes.
 *
 * <h2>THE PLAYER'S NUMBER: THE BEST FIVE, OVER FIVE (Ben, 2026-12-12)</h2>
 *
 * Ben: <i>"I want Gear Score to be 4 pieces of armor and 1 weapon. The highest pieces are selected
 * from your entire inventory and what you're wearing. The vault is not included."</i> So there are
 * FIVE SEATS -- helmet, chestplate, leggings, boots, weapon. An armour seat holds the highest score
 * among every piece of ours OF THAT KIND the player wears or carries, the kind being the piece's own
 * definition's slot; the weapon seat holds the highest score among every weapon of ours they carry. A
 * shield is no longer a candidate. The number is the five seats' sum over five, an empty seat 0.
 * {@link #bestFive} selects and {@link #averageOf} divides; {@code paper/} only gathers.
 *
 * <h2>A NEW PLAYER HOLDING ONE SWORD READS 20, AND THAT IS THE INTENDED PRESSURE</h2>
 *
 * {@code 100 / 5 = 20} -- below the minimum any item can roll, so <b>the floor does the early work
 * and drops sit at 100 until the seats fill broadly</b>. Ben accepted the pressure to gear every slot
 * under the old rule, and the new one keeps its shape. Asserted as a row in {@code GearScoreTest} so
 * nobody "fixes" it into a threshold rule.
 *
 * <p><b>Until 2026-12-12 the number was four armour SLOTS (whatever sat in them) plus the two
 * highest-scored items across the hotbar and offhand, over six</b>, so one sword read {@code 100 / 6
 * = 16}, a carried armour piece counted nothing, and a shield in hand could take a hand seat. Kept as
 * the record of what every reading taken before that date measured.
 *
 * @see GearScoreBand for the two RULED band numbers -- the band is average-5 to average+15
 */
public final class GearScore {

    private GearScore() {}

    /**
     * The divisor. <b>An item at {@code BASELINE} scales nothing</b>, which is the property that lets
     * this ship without re-tuning a single content file.
     *
     * <p>Equal to {@link #MIN} and {@link #ABSENT} today and <b>not the same quantity as either</b> --
     * see the class javadoc on why that collision is undetectable by any test. Written as
     * {@code BASELINE} at every division site on purpose.
     */
    public static final int BASELINE = 100;

    /** There is no score below this. See the class javadoc: it is the bound, not a tuning number. */
    public static final int MIN = 100;

    /**
     * Drops clamp here. {@code 401..}{@link #HARD_CAP} is ACTIVITY-BASED and <b>does not exist
     * yet</b> -- no path in this build can produce a score above this, and {@link #roll} enforces it.
     */
    public static final int SOFT_CAP = 400;

    /**
     * The ceiling for any score from any source, including a hand-edited PDC. Above the soft cap only
     * because the activity tier will eventually reach here; nothing today does.
     */
    public static final int HARD_CAP = 500;

    /**
     * What an item carrying no stamp reads as.
     *
     * <p><b>ABSENCE HAS A CORRECT READING, which is why there is no migration.</b> Unlike
     * {@code Keys.quiverLoaded} -- where an unstamped weapon and an empty one must never resolve
     * alike -- an unstamped item genuinely IS a baseline item, so the default is the answer rather
     * than a mask over a failed mint. Same call, same reasoning, as {@code lifetimeXp}.
     */
    public static final int ABSENT = 100;

    /**
     * The five seats, and the average's denominator. Equal to {@code Seat.values().length}, which
     * {@code GearScoreTest} asserts.
     *
     * <p>(Until 2026-12-12 this was {@code AVERAGE_SLOTS = 6}: four armour slots plus the two highest
     * hands, with {@code ARMOR_SLOTS = 4} and {@code HAND_SLOTS = 2} beside it.)
     */
    public static final int SEATS = 5;

    /** An empty seat's contribution. ALWAYS counted, never skipped -- see {@link #averageOf}. */
    public static final int EMPTY = 0;

    /**
     * The five seats, in the order {@link #bestFive} returns them. Ben, 2026-12-12: "4 pieces of armor
     * and 1 weapon". (An {@code enum} is a fixed set of named values; {@code ordinal()} is a value's
     * position in it, 0 to 4 here, and is the seat's index in the array.)
     */
    public enum Seat { HELMET, CHESTPLATE, LEGGINGS, BOOTS, WEAPON }

    /**
     * What a carried item IS, as the seats ask it: the gear id tag it carries. One value per tag, so
     * the paper walk reads it off the item without a registry.
     *
     * <p><b>Not {@link GearClass}, and the difference is the missing-definition rule.</b> The four
     * fighting classes are all ONE seat, and a weapon whose content file was removed still counts at
     * its stamp (the ruling at {@code GearScoreItems.declaredUnscored}: only an explicit declaration
     * removes anything), but its {@code GearClass} can only be read from that definition. The tag is
     * on the item. {@link #carriesScore} stays the STAMP's door, over {@code GearClass}, untouched.
     */
    public enum Kind { WEAPON, SHIELD, ARMOR, TOOL, ACCESSORY }

    /**
     * One item the player wears or carries, as plain values. (A {@code record} is a class whose fields
     * are fixed at construction, with an accessor per field: {@code kind()}, {@code armorSlot()} ...)
     *
     * @param kind             the gear tag it carries, or {@code null} for an item that is none of ours
     * @param armorSlot        for {@link Kind#ARMOR}, the slot its OWN DEFINITION names (never where it
     *                         sits); {@code null} for any other kind, or when the definition is missing
     * @param declaredUnscored whether its definition declares it carries no score
     * @param stamp            the score stamped on it, or empty; empty reads {@link #ABSENT}
     */
    public record Carried(Kind kind, ArmorSlot armorSlot, boolean declaredUnscored, OptionalInt stamp) {
        public Carried {
            if (stamp == null) stamp = OptionalInt.empty();
        }
    }

    // ---------------------------------------------------------------- clamping

    /**
     * Any score, brought inside {@code [}{@link #MIN}{@code , }{@link #HARD_CAP}{@code ]}.
     *
     * <p>The READ clamp: this is what a value off an item's PDC goes through, where it may have been
     * hand-edited to anything at all. Never throws, for {@code PlayerLevel.levelFor}'s reason -- a
     * number off disk is bad data, not a programming error, and a tooltip is not a place to take out
     * a join handler.
     */
    public static int clamp(int score) {
        return Math.min(Math.max(score, MIN), HARD_CAP);
    }

    /**
     * A DROP's score, brought inside {@code [}{@link #MIN}{@code , }{@link #SOFT_CAP}{@code ]}.
     *
     * <p>Distinct from {@link #clamp} because the two ceilings are two different rulings: the hard cap
     * is where the ladder ends, the soft cap is as high as a DROP can roll. Collapsing them would let
     * a drop reach the activity tier, which does not exist yet.
     */
    public static int clampDrop(int score) {
        return Math.min(Math.max(score, MIN), SOFT_CAP);
    }

    /**
     * A stamped score, or {@link #ABSENT} when the item carries none.
     *
     * <p>An {@code OptionalInt} in rather than a sentinel: the paper side reads a PDC that either has
     * an integer or does not, and <b>a sentinel that is a valid score is a defect waiting for the one
     * caller who forgets</b> -- {@code PlayerLevel.xpToNextLevel} records the same argument, and
     * {@code SettingsMenuLayout.chooserFor} refused a {@code -1} for it.
     *
     * <p>A present value still goes through {@link #clamp}, because present does not mean sane.
     */
    public static int orAbsent(OptionalInt stamped) {
        return stamped.isPresent() ? clamp(stamped.getAsInt()) : ABSENT;
    }

    // ---------------------------------------------------------------- the scale

    /**
     * A weapon's authored {@code attack_damage}, scaled by the score of the item carrying it.
     *
     * <p><b>ONLY the authored figure comes through here.</b> Enchant damage is a different source on
     * a different reconcile call ({@code CombatantStats.reconcileEnchantDamageModifiers}, fed from
     * {@code DamageEnchantItems}), so gear score does not multiply an enchant. (Until 2026-12-20 this
     * went on: "and the armour side below is scaled before its Protection composes for exactly the same
     * symmetry.")
     *
     * <p><b>2026-12-20: THE ARMOUR SIDE NO LONGER MIRRORS THIS.</b> Ben's Defense rework, change 2:
     * "Protection: added BEFORE the gear score multiply, so it scales". An armour piece's Protection is
     * now multiplied by the piece's score, inside {@link #armorDefense}. The weapon side above is
     * unchanged: an enchant's damage still arrives unscaled.
     *
     * <p><b>Not attack SPEED, not crit, not sweep share.</b> Those are feel; this is power.
     */
    public static double scaledDamage(double authoredAttackDamage, int score) {
        return scaled(authoredAttackDamage, score);
    }

    /*
     * *** RETIRED 2026-12-20 (the Defense rework): this door was {@code scaledDefense(authored, score)}, an armour
     * piece's authored Defense times its score over 100, and {@link #armorDefense} replaces it for armour. Its javadoc
     * is kept here, as a plain comment, as the record of the two rulings it carried. ***
     *
     * <p>An armour piece's own vanilla armour points, scaled by that piece's score.
     *
     * <p><b>THE MATERIAL'S POINTS, NEVER THE PIECE'S TOTAL.</b> {@code Protection.effectiveDefense}
     * adds an enchant's bonus on top, and that bonus must arrive unscaled -- the weapon side above
     * scales the authored figure and not the enchant, and these two are the same ruling seen from two
     * ends.
     *
     * <p><b>OVERTURNED FOR ARMOUR, 2026-12-20 (Ben's Defense rework, his change 2: "Protection: added BEFORE the gear
     * score multiply, so it scales (+9 per piece at score 100 becomes +36 per piece at score 400)").</b> Protection now
     * scales with the piece's score, inside {@link #armorDefense}. The WEAPON side is untouched: an enchant's damage
     * still arrives unscaled there. The paragraph above is kept as the ruling that stood until that day.
     *
     * <p><b>AND NEVER THE NATIVE SUM. (STANDS, 2026-12-20: the rework touches no native armour number.)</b> {@code DefenseModifierItems.Worn} carries a second number
     * -- what the vanilla {@code armor} attribute actually HOLDS -- which {@code ArmorBarOverride}
     * cancels before refilling the bar from damage reduction. Scaling that would make the
     * cancellation over-subtract, the attribute land negative, and Minecraft clamp it to zero: <b>the
     * bar reads EMPTY on the most-armoured player in the game</b> while the stat, the mitigation and
     * the tooltip all stay correct. Nothing throws and no unit test can see it. That exact failure is
     * already recorded in {@code DefenseModifierItems}' own javadoc, for the enchant that caused it
     * the first time.
     */

    /**
     * Ben, 2026-12-20: <i>"1. Gear score: each armour piece gets +25 Defense per 100 gear score above 100."</i> The 25 in
     * {@link #armorDefense}'s {@code (authored + 25 + protection) x score / 100 - 25}, written once: both of its uses are
     * this constant, so they cannot disagree.
     */
    public static final double ARMOR_DEFENSE_STEP = 25;

    /**
     * *** A WORN ARMOUR PIECE'S DEFENSE: {@code (authored + 25 + protection) x score / 100 - 25}. THE ONE RULE. ***
     *
     * <p>Ben, 2026-12-20: <i>"At gear score 400 a full set of any armor should be 4 times more effective than it's 100
     * gearscore counter part."</i> His design's rule, verbatim: <i>"Per piece: Defense = (base + 25 + Protection) x
     * score/100 - 25"</i>, from <i>"1. Gear score: each armour piece gets +25 Defense per 100 gear score above 100."</i>
     * and <i>"2. Protection: added BEFORE the gear score multiply, so it scales"</i>. The 25 is
     * {@link #ARMOR_DEFENSE_STEP}.
     *
     * <p><b>BOTH DOORS CALL THIS AND NOTHING ELSE</b>: the stat ({@code DefenseModifierItems.scan}) and the tooltip's
     * Defense line ({@code ArmorLore}), so the number a player reads and the number that mitigates cannot drift.
     *
     * <p><b>AT SCORE 100 IT IS {@code authored + protection}, EXACTLY TODAY'S NUMBER</b>, so an unstamped piece (which
     * reads {@link #ABSENT}) and every piece at the baseline keep their Defense. A piece with authored 0 and no score
     * (the elytra) reads its Protection and nothing else. Why the four-piece total is exactly four times as effective at
     * 400: Defense acts as {@code 100 / (100 + D)}, and four pieces' {@code 4 x 25 = 100} make each piece's
     * {@code (authored + 25 + protection)} a share of {@code 100 + D} that the score multiplies whole.
     *
     * <p>No rounding inside: whole inputs at a whole multiple of 100 give whole numbers; any other score gives the
     * exact quotient, and only a tooltip trims it.
     *
     * @param authored   the piece's authored {@code defense:} (or vanilla's points for a material no content covers)
     * @param protection the piece's own {@code DEFENSE} enchant total as authored; this function scales it with the piece
     * @param score      the piece's score ({@link #pieceScore}); clamped on the way in
     */
    public static double armorDefense(double authored, double protection, int score) {
        return (authored + ARMOR_DEFENSE_STEP + protection) * clamp(score) / BASELINE - ARMOR_DEFENSE_STEP;
    }

    /**
     * What a {@code DEFENSE} enchant's points really add on a piece at {@code score}: {@code points x score / 100}. The
     * difference {@link #armorDefense} makes, shown on the enchant's own lines (the enchanting hover, its feedback,
     * {@code /rpg enchant show}). Ben: "+9 per piece at score 100 becomes +36 per piece at score 400".
     */
    public static double protectionOnPiece(double points, int score) {
        return scaled(points, score);
    }

    /**
     * A set's {@code defense}-type bonus, multiplied by the AVERAGE of the scores of that set's worn pieces over 100.
     * Ben, 2026-12-20: <i>"3. Set bonus Defense (Diamond +20, Netherite +40): multiplied by the set's average gear score /
     * 100 (+80 and +160 at 400)."</i> Only Defense: no other set bonus comes through here. No rounding.
     *
     * @param authored     the bonus as authored ({@code value:})
     * @param averageScore the mean of the worn pieces' clamped scores ({@code ArmorSetDecision.ActiveSet.averageScore})
     */
    public static double setDefense(double authored, double averageScore) {
        return authored * averageScore / BASELINE;
    }

    /**
     * The score an armour piece's Defense is read at: its stamp through {@link #orAbsent}, or {@link #ABSENT} when its
     * definition DECLARES it unscored (the elytra), whatever its PDC holds -- the rule the tooltip already kept
     * ({@code ArmorLore}: "A piece that DECLARES itself unscored ... shows none, whatever its PDC holds"), now the stat's
     * too, so a hand-stamped elytra cannot pick up the step.
     */
    public static int pieceScore(boolean declaredUnscored, OptionalInt stamp) {
        return declaredUnscored ? ABSENT : orAbsent(stamp);
    }

    /**
     * {@code authored * score / }{@link #BASELINE}. Written once so the two doors above cannot drift
     * -- {@code ResourceCost} states the rule: <i>"two literals cannot drift apart if there is only
     * one."</i>
     *
     * <p>The score is clamped on the way in, so a hand-edited PDC can neither zero a weapon nor take
     * it past the ceiling.
     */
    private static double scaled(double authored, int score) {
        return authored * clamp(score) / BASELINE;
    }

    // ---------------------------------------------------------------- what carries a score

    /**
     * May an item of this kind carry a score at all?
     *
     * <h2>*** TOOLS DO NOT CARRY A SCORE ***</h2>
     *
     * Ben's ruling, and the reason is specific rather than tidiness: <b>a pickaxe must never fill a
     * seat (until 2026-12-12: become one of the top two hands) and raise a drop level without
     * contributing anything to a fight.</b> A tool anywhere in the inventory is the ordinary case.
     *
     * <p>This is the STAMP's door. Which items fill the player's five seats is {@link #seatOf}, which
     * refuses a tool for the same ruling and, since 2026-12-12, a shield, which this door still admits.
     *
     * <p><b>An exhaustive switch with NO default arm</b>, so a fifth {@link GearClass} stops the
     * build here until someone says whether it scores -- the same discipline {@code GearItems.remint}
     * and {@code GearClass.of} keep, and for the same reason: a new kind that "just worked" by
     * falling through a catch-all would be scored, or not, by accident.
     *
     * <p>The three fighting classes are named individually rather than collapsed into a default,
     * which is what makes the mutation that admits {@link GearClass#TOOL} a one-line change this
     * class's own rows can see. Before this lived in core, the only witness was a boot.
     *
     * <p>A {@code null} kind -- an item that is none of ours -- scores nothing. Same
     * null-means-no-gate convention {@code GearClass.of} and {@code DamageEnchants.matching} share.
     */
    static boolean scoreable(GearClass kind) {
        if (kind == null) return false;
        return switch (kind) {
            case MELEE, RANGER, MAGE, SUMMONER -> true;   // SUMMONER: Ben, "stats scale with gearscore" (2026-11-24)
            case SHIELD -> true;
            case ARMOR -> true;
            case TOOL -> false;
            // Ruling A4: v1 accessories take no part in gear score.
            case ACCESSORY -> false;
        };
    }

    /**
     * *** THE ONE DOOR. Does THIS item carry a score -- kind AND instance together? ***
     *
     * <h2>TWO INDEPENDENT REFUSALS, AND ASKING ONLY ONE OF THEM IS THE DEFECT</h2>
     *
     * <p>{@link #scoreable} is the KIND-level rule: a pickaxe is not gear, whatever its content file
     * says. {@code declaredUnscored} is the INSTANCE-level exception: {@code volley_stone} (deleted 2026-11) is a dev
     * fixture and carries no score although its class is a fighting one. <b>They are different
     * questions with different authors, and every caller must ask BOTH.</b>
     *
     * <p><b>THE FAILURE THIS EXISTS TO PREVENT IS A SILENT COLLAPSE FROM TWO REFUSALS TO ONE.</b> The
     * READ path and the STAMP path refuse independently today. If the stamp keeps asking
     * {@code scoreable(kind)} alone, a freshly minted {@code volley_stone} (deleted 2026-11) still gets a score written
     * into its PDC and only the read refuses -- so the exclusion still LOOKS to work, the average is
     * still correct, and the stamp half is gone with nothing red. The number in the PDC is the only
     * witness, and no unit test can construct an {@code ItemStack} to see it.
     *
     * <p><b>A definition that cannot be found means SCORED, not unscored.</b> A weapon whose content
     * file was removed or renamed must keep the score already in its PDC: only an explicit
     * declaration removes anything. The opposite default is silent -- the item leaves the average, the
     * drop band falls, and nothing reports it. Callers resolve that to {@code false} at the lookup,
     * and the ruling is written at the lookup site rather than assumed here.
     *
     * <h2>*** WHY THIS TAKES A BARE BOOLEAN AND NOT A {@link GearDefinition}. DO NOT "SIMPLIFY" IT
     * WITHOUT READING THIS. ***</h2>
     *
     * <p><b>A definition would be strictly better and is not available.</b> Both call sites now hold
     * one, so the obvious improvement is to take the definition and derive both facts here --
     * deleting the parameter that reads wrong when defaulted, rather than merely warning about it.
     *
     * <p><b>It is blocked on ONE missing accessor:</b> {@code GearDefinition} declares
     * {@code id, displayName, rarity, material, flavor, craftResult} and <b>no gear kind at all</b>.
     * The mapping is {@code GearItems.gearClassOf}, which lives in {@code paper} -- and it is a PURE
     * switch over this very sealed hierarchy, with no Bukkit in it, so <b>it could move here</b>.
     *
     * <p><b>What stops that being this slice's job:</b> measured at 12b, it has FIVE production
     * callers -- mostly {@code EnchantRollItems.rollOnAcquire} and {@code EnchantMenu} -- and its own
     * {@code GearClassOfTest}. Moving it is an enchant-subsystem refactor with its own review, not a
     * tidy-up inside a damage-scaling slice.
     *
     * <p><b>So the condition for deleting this parameter is exact:</b> when the kind mapping reaches
     * core, change this to {@code carriesScore(GearDefinition)} and the hazard disappears instead of
     * being documented. Until then the boolean is load-bearing, and
     * {@code GearScoreWiringSignatureTest} bans a literal at the one call site that could default it.
     *
     * @param kind             the gear kind, or {@code null} for an item that is none of ours
     * @param declaredUnscored whether the item's own DEFINITION declares it carries no score
     */
    public static boolean carriesScore(GearClass kind, boolean declaredUnscored) {
        return scoreable(kind) && !declaredUnscored;
    }

    // ---------------------------------------------------------------- the five seats

    /**
     * The seat this item may fill, or empty when it fills none.
     *
     * <h2>*** THE ONE PLACE A CANDIDATE IS DECIDED. {@code paper/} PASSES EVERY TAGGED ITEM. ***</h2>
     *
     * <p>An exhaustive switch with NO default arm, so a sixth {@link Kind} stops the build here until
     * someone says which seat it fills -- {@link #scoreable}'s discipline, for its reason.
     *
     * <ul>
     *   <li>A WEAPON fills the weapon seat, whatever its class (MELEE, RANGER, MAGE and SUMMONER are one
     *       seat: Ben, "1 weapon").</li>
     *   <li>A piece of ARMOR fills the seat of the slot its own definition names. Not the slot it sits
     *       in: a helmet carried in storage is still a helmet. With no definition there is no slot, so
     *       no seat (CC'S CALL 2026-12-12; the alternative seats it by its material).</li>
     *   <li><b>A SHIELD fills none</b> (Ben, 2026-12-12: "4 pieces of armor and 1 weapon"; until that
     *       day a shield was a hand candidate). Its own score, its tooltip line and what it scales are
     *       untouched: {@link #scoreable} still answers yes for it, because that door is the STAMP's.</li>
     *   <li>A TOOL fills none: a pickaxe must never raise a drop level without contributing anything to
     *       a fight (Ben's ruling).</li>
     *   <li>An ACCESSORY fills none (ruling A4).</li>
     * </ul>
     *
     * <p>A declaration of no score is decisive for every kind, as at {@link #carriesScore}; an item that
     * is none of ours ({@code null} kind) fills nothing.
     */
    static Optional<Seat> seatOf(Carried item) {
        if (item == null || item.kind() == null || item.declaredUnscored()) return Optional.empty();
        return switch (item.kind()) {
            case WEAPON -> Optional.of(Seat.WEAPON);
            case ARMOR -> armorSeat(item.armorSlot());
            case SHIELD -> Optional.empty();      // Ben, 2026-12-12: "4 pieces of armor and 1 weapon"
            case TOOL -> Optional.empty();        // Ben: a pickaxe is not gear
            case ACCESSORY -> Optional.empty();   // ruling A4
        };
    }

    /** The armour seat for a definition's slot. Exhaustive over {@link ArmorSlot}, no default arm. */
    private static Optional<Seat> armorSeat(ArmorSlot slot) {
        if (slot == null) return Optional.empty();
        return Optional.of(switch (slot) {
            case HEAD -> Seat.HELMET;
            case CHEST -> Seat.CHESTPLATE;
            case LEGS -> Seat.LEGGINGS;
            case FEET -> Seat.BOOTS;
        });
    }

    /**
     * The five seats, in {@link Seat} order, each the highest candidate score that fills it, or
     * {@link #EMPTY}.
     *
     * <p><b>THE SELECTION IS ARITHMETIC AND THEREFORE LIVES HERE. {@code paper/} MUST NOT CONTAIN A
     * {@code max()}.</b> The paper walk reads every item the player wears or carries into a
     * {@link Carried} and hands the list over; which of them counts, and for which seat, is decided in
     * this method, where a unit test reaches it at the two-second loop instead of costing a boot.
     *
     * <p><b>One item per seat, never two.</b> Two helmets fill the helmet seat once, with the higher;
     * a second sword does not spill into an empty armour seat. A candidate's score is its stamp through
     * {@link #orAbsent}: an unstamped piece of ours reads {@link #ABSENT}.
     *
     * <p>Order-free: the list's order (worn first, carried first) cannot change the answer, so the
     * walk may read the inventory in whatever order it likes.
     *
     * @param carried every tagged item the player wears or carries, any length including zero
     */
    public static int[] bestFive(List<Carried> carried) {
        int[] seats = new int[SEATS];
        if (carried == null) return seats;
        for (Carried item : carried) {
            Optional<Seat> seat = seatOf(item);
            if (seat.isEmpty()) continue;
            int i = seat.get().ordinal();
            seats[i] = Math.max(seats[i], orAbsent(item.stamp()));
        }
        return seats;
    }

    /**
     * The player's gear score: the five seats, summed and divided by five.
     *
     * <h2>*** AN EMPTY SEAT COUNTS 0, ALWAYS. THERE IS NO THRESHOLD RULE. ***</h2>
     *
     * Ben's ruling (made of the six-slot average, and kept by the five): skipping empties would divide
     * by the number of FILLED seats, so a new player holding one 100 sword would read <b>100</b>
     * instead of <b>20</b> and their first drop would roll at the top of the early band. <b>The
     * pressure to gear every seat is this division and nothing else.</b>
     *
     * <p>Floors, via integer division -- {@code 100 / 5 = 20}, and {@code 501 / 5 = 100}, not 100.2.
     * The value is rendered as a whole number and bands a roll; a fractional number would have to be
     * rounded somewhere, and somewhere is here.
     *
     * <p>Each seat is clamped to {@code [}{@link #EMPTY}{@code , }{@link #HARD_CAP}{@code ]} rather
     * than through {@link #clamp}, because <b>{@link #EMPTY} is below {@link #MIN} and must stay
     * there</b>: putting an empty seat through the read clamp would raise it to 100 and silently
     * delete the ruling above. A negative or absurd value is still refused.
     *
     * <h2>*** THE UNFLOORED NUMBER IS RULED. A FLOOR WAS PROPOSED AND BEN OVERRULED IT. ***</h2>
     *
     * <p>The proposal was {@code max(MIN, sum / seats)}, on the argument that <b>the number is itself
     * a gear score and 20 is outside its own scale</b>. <b>Ben ruled: LEAVE IT. THE DEAD ZONE IS THE
     * EARLY GAME.</b> (Ruled of the six-slot average, where the figure was 16.)
     *
     * <p>So the consequence is intended. With every filled seat at {@link #MIN}, the WHOLE ruled band
     * lies below the floor for one through FOUR filled seats, so <b>every drop lands at exactly 100
     * until the fifth seat fills</b>:
     *
     * <pre>
     *   filled   number   band top (n + 15)   every drop 100?
     *     1        20            35                 yes
     *     4        80            95                 yes
     *     5       100           115                 no
     * </pre>
     *
     * <p><b>MEASURED, not derived.</b> {@code GearScoreTest.everyDropLandsAtTheFloorUntilTheFifthSeatFills}
     * sweeps all five and is the instrument; read it rather than inlining a margin here. (Until
     * 2026-12-12 the same sweep ran over six slots and the dead zone ended at the sixth.)
     *
     * @param seats exactly {@link #SEATS} entries, as {@link #bestFive} builds them
     */
    public static int averageOf(int[] seats) {
        if (seats == null || seats.length != SEATS) {
            throw new IllegalArgumentException("the gear score is over " + SEATS + " seats, got "
                    + (seats == null ? "null" : String.valueOf(seats.length)));
        }
        int sum = 0;
        for (int seat : seats) {
            sum += Math.min(Math.max(seat, EMPTY), HARD_CAP);
        }
        return sum / SEATS;
    }

    // ---------------------------------------------------------------- the roll

    /**
     * The score a freshly acquired item rolls, banded on the player's CURRENT AVERAGE.
     *
     * <p>Uniform over the whole band, inclusive at both ends, then clamped to
     * {@link #clampDrop}'s range. <b>A drop can never exceed {@link #SOFT_CAP}</b> however high the
     * average or the skew, and never fall below {@link #MIN} however low the average -- which is what
     * makes the new player's first drop (a number of 20; 16 until 2026-12-12) land at 100.
     *
     * <p><b>The band's two numbers are NOT defaulted here.</b> They are parameters, so this
     * arithmetic is reddened at any spread a test cares to stage, and the only place a value is
     * written down is {@link GearScoreBand} -- RULED by Ben as average-5 to average+15, which that
     * class stores as a spread of 10 and a skew of 5.
     *
     * @param average the player's current average, from {@link #averageOf}
     * @param spread  half-width. {@code 0} is a degenerate band: every roll lands on the centre
     * @param skew    shifts the centre off the average. {@code 0} centres it, which CONVERGES rather
     *                than climbs -- see {@link GearScoreBand}
     * @param draw    a uniform draw in {@code [0, 1)}, as {@code ThreadLocalRandom.nextDouble}
     *                produces it. Refused outside that range: a caller passing 1.0 would roll one
     *                past the top of the band, which the clamp hides at the cap and not below it
     */
    public static int roll(int average, int spread, int skew, double draw) {
        if (spread < 0) {
            throw new IllegalArgumentException("a band's spread cannot be negative: " + spread);
        }
        // NaN-safe by construction: every comparison against NaN is false, so this catches it without
        // a separate isNaN test. Same idiom as DamageScale.toCustom's guards.
        if (!(draw >= 0.0 && draw < 1.0)) {
            throw new IllegalArgumentException("a draw is in [0, 1), got " + draw);
        }

        int width = 2 * spread + 1;
        int offset = (int) Math.floor(draw * width);
        return clampDrop(average + skew - spread + offset);
    }

    /**
     * *** THE SCORE A FRESHLY ACQUIRED ITEM GETS: THE ROLL, NEVER BELOW THE PLAYER'S OWN SCORE. ***
     *
     * <p>Ben, 2026-12-19: <i>"when a player gets an item with a random gearscore, the gearscore of that
     * item should be no lower than the players."</i> So a draw that {@link #roll} lands below his average
     * is RAISED to his average; the draws are not re-spread (the seat's reading of "no lower than"). With
     * the shipped band, 6 of the 21 draws land exactly on his score and the other 15 are +1 to +15.
     *
     * <p>The drop clamp still wins over the floor: a player below {@link #MIN} still gets {@link #MIN}, as
     * {@link #roll} already gives him, and a player above {@link #SOFT_CAP} gets {@link #SOFT_CAP}, not his
     * own score (SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN: the soft cap wins).
     *
     * <p>{@link #roll} itself is unchanged and stays the band's own arithmetic. Every production roll
     * ({@code GearScoreItems.stampOnAcquire}) and the dev readout ask this instead.
     *
     * @param average the player's current average, from {@link #averageOf}
     * @param spread  as {@link #roll}
     * @param skew    as {@link #roll}
     * @param draw    as {@link #roll}, refused outside {@code [0, 1)} by it
     */
    public static int dropScore(int average, int spread, int skew, double draw) {
        return clampDrop(Math.max(average, roll(average, spread, skew, draw)));
    }
}
