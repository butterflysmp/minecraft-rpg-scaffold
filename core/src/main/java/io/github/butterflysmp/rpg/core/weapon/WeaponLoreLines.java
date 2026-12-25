package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.DamagePayload;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The plain-text half of the weapon tooltip: pure String/number formatters over the content model.
 * No Adventure, no Bukkit -- lives in core so it runs in the 2-second test loop, and the paper
 * {@code WeaponLore} builder only wraps these in colour/layout with the class label it owns.
 *
 * <h2>*** AN INVARIANT RETIRED 2026-09-21, AND THE WEAKER ONE THAT REPLACES IT ***</h2>
 *
 * <b>This class used to promise:</b> <i>"Every damage number the tooltip shows comes from the
 * {@link WeaponDefinition} STATICALLY -- never the holder's resolved ATTACK_DAMAGE stat. The tooltip
 * describes the weapon, not whoever swings it, so it is mint-time only and cannot drift."</i>
 *
 * <p><b>Slice 12c gave that up ON PURPOSE. It is not a stale comment and it was not edited like a
 * typo</b> -- a guarantee was surrendered, and recording it as a correction would hide that. The
 * reason: slices 12 and 12b made a weapon's real damage a function of its gear-score STAMP, so a
 * definition-only tooltip was showing one number while the weapon dealt another. <b>The static
 * promise was being kept by a tooltip that lied.</b> Truthfulness won.
 *
 * <h2>THE REPLACEMENT, AND IT IS THE HALF THAT MATTERS</h2>
 *
 * <b>Every number this tooltip shows is a function of the DEFINITION and the ITEM'S OWN STORED
 * STATE, and of NOTHING ELSE. In particular, never of whoever is holding it.</b>
 *
 * <p>The surviving axis is <b>item-vs-holder</b>, not definition-vs-item -- and it is the one that
 * was always doing the work. Two consequences, both still true and both worth being able to cite:
 * rendering needs no {@code Player}, and <b>two people looking at the same item see the same
 * number.</b> A holder-dependent line would break both, and that is what may not creep in next.
 *
 * <p>The quiver count was the first line to cross from definition to item (see its own section
 * below, which argued the case before there was a second). <b>Gear score is the second, so this is
 * now the rule rather than an exception</b>, which is why the invariant is restated here instead of
 * a third exception being carved out.
 *
 * <p><b>What a damage number is made of, concretely:</b> the declared {@code attackDamage} for a
 * basic {@code weapon_damage} hit, or an ability's literal {@code Damage.amount} for a costed
 * payload -- each then scaled by the item's own stamped score at the paper render site. <b>Still
 * never the holder's resolved ATTACK_DAMAGE stat</b>, which carries enchant and class bonuses that
 * belong to the player rather than to the item.
 *
 * {@link DamagePayload.DamageSource} is the load-bearing distinction here: it is what lets the
 * tooltip render a basic attack as a STAT BLOCK (class-labelled damage + attack speed, no prose) and
 * an ability as an ABILITY BLOCK (name, prose, element-labelled damage, cadence). A basic attack is a
 * stat, not an ability, and it should not need a whole section to say so. That distinction now lives
 * in {@link DamagePayload} rather than here, because the cooldown scaler asks the same question --
 * see its javadoc for why one shared answer matters.
 *
 * Note what this class does NOT do: the {@code Attack Speed} it formats is the weapon's BASE, never
 * the holder's resolved attack-speed stat. Lore describes the weapon, not whoever is holding it --
 * that is what makes it mint-time safe and non-drifting. A boosted player and an unboosted one
 * reading the same sword must see the same number.
 *
 * <p><b>THE QUIVER LINE IS THE ONE STATED EXCEPTION, AND THE RULE ABOVE IS NOT DELETED.</b> It still
 * governs attack damage and attack speed, which are the lines it was written for. A quiver's
 * denominator is different: once capacity is a stat, a player with +19 genuinely fires 28, so
 * rendering the authored 9 would satisfy the surface rule while being <b>permanently wrong</b>
 * rather than merely stale.
 *
 * <p>The deciding argument is this file's own closing sentence, four paragraphs down: <i>"each
 * formatter reads THE NUMBER THAT ACTUALLY GOVERNS its own weapon, so neither line can drift from
 * what the weapon really does."</i> Static-ness is the MECHANISM by which non-drifting is achieved
 * for attack damage -- there the definition IS what governs. For a quiver it is not, and the deeper
 * principle points the other way.
 *
 * <p><b>And the tooltip still does not cross the item-to-holder axis at render time.</b> It reads a
 * number off the ITEM's own PDC, exactly as the count already does; no {@code Player} is needed to
 * render it, and everyone looking at that item sees the same number. What is new is that an item's
 * stored value now derives from whoever last WROTE it -- so a weapon packed by a boosted player and
 * dropped reads {@code 8/28} in an unboosted player's hand until their next shot or reload. That is
 * named at {@code QuiverItems.setLoaded} and endorsed in {@code PLAN-quiver-a2.md}; it is the price
 * of the stamp being what ENFORCES, which is what stops the tooltip and the refusal disagreeing.
 *
 * <p>With no item at all -- a recipe-browser icon, a craft preview, the definitions-only golden
 * harness -- there is no stamp and the AUTHORED capacity is what renders, which is the true answer
 * for all three.
 *
 * That base now comes from TWO sources, because the two kinds of basic attack no longer share a
 * cadence. A vanilla-driven melee hit is paced by the vanilla attack-speed attribute, authored
 * directly as {@code attack_speed:}; a ranged basic attack is still paced by its trigger's
 * {@code cooldown_ticks} through {@code AttackSpeed.effectiveCooldownTicks}. Each formatter reads
 * the number that actually governs its own weapon, so neither line can drift from what the weapon
 * really does -- which is why this is two methods and not one with a converted argument.
 */
public final class WeaponLoreLines {

    private WeaponLoreLines() {}

    /** Ticks to a one-decimal second label: 10 -> "0.5s", 60 -> "3.0s". */
    public static String cooldownLabel(int ticks) {
        return String.format(Locale.ROOT, "%.1fs", ticks / 20.0);
    }

    /** An input id as a readable label: "left_click" -> "Left-Click". */
    public static String inputLabel(String input) {
        // JA1 (2026-12-08): the jump attack reads "Jump Attack", SEAT PLACEHOLDER; the rule below would give "Jump-Attack".
        if (WeaponDefinition.JUMP_ATTACK.equals(input)) return "Jump Attack";
        // K4 (the seat's brief, 2026-12-18): the held-Shift pounce reads "Hold Shift" (the brief's label); the rule below
        // would give "Sneak-Charge".
        if (WeaponDefinition.SNEAK_CHARGE.equals(input)) return "Hold Shift";
        String[] parts = input.split("_");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) out.append('-');
            out.append(capitalize(parts[i]));
        }
        return out.toString();
    }

    /**
     * The trigger's cadence folded onto one line: "Cooldown: 0.5s", or with a cost
     * "Cooldown: 3.0s | Mana Cost: 40". The resource name comes from the cost's resourceId
     * ("mana" -> "Mana Cost"). A free, instant trigger yields "" -- the caller drops the line.
     */
    public static String cadenceLine(int cooldownTicks, ResourceCost cost) {
        List<String> parts = new ArrayList<>();
        if (cooldownTicks > 0) parts.add("Cooldown: " + cooldownLabel(cooldownTicks));
        if (!isFree(cost)) parts.add(capitalize(cost.resourceId()) + " Cost: " + trimNumber(cost.amount()));
        return String.join(" | ", parts);
    }

    /**
     * The magazine, as the tooltip shows it: {@code "Quiver: 8/9"}. Empty string for a weapon that
     * carries no quiver, which the caller drops.
     *
     * <p><b>THE FIRST TOOLTIP LINE IN THIS FILE THAT IS PER-ITEM RATHER THAN PER-DEFINITION.</b>
     * Every other line here is a function of the weapon's content, so two copies of the same weapon
     * render identically forever. This one is not: two Quiver Stones (deleted 2026-11) in one inventory show different
     * numbers, and the same stack changes as it is fired. That is why {@code loaded} arrives as a
     * parameter read off the ITEM rather than off {@code weapon} -- and why the stamp has to precede
     * {@code applyLore} at the mint, which was a free ordering until this line existed and is
     * load-bearing now.
     *
     * <p><b>An ABSENT count renders "{@code Quiver: --/9}", not "{@code 0/9}".</b> Absence is not
     * emptiness anywhere else in this feature and it is not here either: a missing stamp is a defect
     * in a mint path, and showing it as a spent magazine would hide that behind a tooltip a player
     * would read as ordinary. The dashes are meant to look wrong.
     *
     * <p>Worked: {@code (9, 9) -> "Quiver: 9/9"}; {@code (0, 9) -> "Quiver: 0/9"};
     * {@code (absent, 9) -> "Quiver: --/9"}; {@code (anything, 0) -> ""} (no quiver).
     */
    /**
     * N3 (Ben, 2026-12-05: "3. Draw time yes"): a bow's draw time, in seconds to one decimal, {@code "0.6s"} for 12 ticks.
     * Empty for a weapon with no draw. The label "Draw Time" and its place are SEAT PLACEHOLDER 2026-12-05, OPEN FOR BEN.
     */
    public static String drawTimeLabel(int drawTicks) {
        if (drawTicks <= 0) return "";
        return String.format(java.util.Locale.ROOT, "%.1fs", drawTicks / 20.0);
    }

    /**
     * THE SLINGSHOT'S "Attack Speed" (Ben, 2026-12-06: "it should read: \"Attack Speed: 0.6\""): its wind-up in SECONDS,
     * {@code windTicks / 20} to one decimal, no unit; "" for anything that is not a slingshot, or has no wind-up.
     *
     * <p><b>Its own rule, keyed on the type, not {@link #rangedAttackSpeedLabel}</b> (the seat's ruling 4): that one prints
     * a RATE, {@code 20 / cooldown_ticks} per second (1.7 for these 12 ticks), and a melee weapon's line prints its
     * authored vanilla attack-speed attribute. OPEN FOR BEN: the same label then means seconds here and a rate elsewhere.
     */
    public static String slingshotAttackSpeedLabel(RangerType type, int windTicks) {
        if (type != RangerType.SLINGSHOT || windTicks <= 0) return "";
        return String.format(java.util.Locale.ROOT, "%.1f", windTicks / 20.0);
    }

    public static String quiverLine(OptionalInt loaded, int capacity) {
        return quiverLine(RangerType.BOW.storeName(), loaded, capacity);
    }

    /**
     * T2 OF THE RANGER REWORK (2026-12-05): the same line under the store's own name, {@code "Magazine: 5/5"} on a
     * crossbow. {@code storeName} is {@link WeaponDefinition#storeName()}; the worked values above hold with "Quiver".
     */
    public static String quiverLine(String storeName, OptionalInt loaded, int capacity) {
        if (capacity <= WeaponDefinition.NO_QUIVER) return "";
        return storeName + ": " + (loaded.isPresent() ? String.valueOf(loaded.getAsInt()) : "--")
                + "/" + capacity;
    }

    /**
     * The damage a trigger deals. Delegates to {@link DamagePayload}, which owns the walk and the
     * basic-attack/ability distinction -- the tooltip and the cooldown scaler both ask it, so the
     * two cannot disagree about the same weapon. Kept here so the lore call sites read naturally.
     */
    public static Optional<DamagePayload.TriggerDamage> triggerDamage(List<EffectSpec> onHit,
                                                                      double weaponAttackDamage) {
        return DamagePayload.of(onHit, weaponAttackDamage);
    }

    /**
     * A RANGED basic attack's rate as ATTACKS PER SECOND: 16 ticks between shots -> "1.3". Vanilla
     * Minecraft states attack speed this way on its own item tooltips, so a player already knows
     * that higher is better -- which is why this is not just {@link #cooldownLabel} reused. An
     * ability's cadence still reads as a cooldown in seconds, where lower is better.
     *
     * Derived from the trigger's cooldown because that is what gates the shot: it is scaled by
     * {@code AttackSpeed.effectiveCooldownTicks} and checked by {@code CooldownTracker}. Deriving it
     * rather than authoring a second number is what stops the two disagreeing the first time someone
     * edits one and forgets the other.
     *
     * BUT THE AUTHORED COOLDOWN IS NOT THE DELIVERED INTERVAL UNDER HELD FIRE, SO THIS NUMBER CAN BE
     * FALSE. A held right-click's inputs are quantised onto a 4-tick grid (Q7, {@code GATE-q7.md}), so
     * the real interval is the cooldown rounded UP to the next multiple of 4 -- and this method does
     * not round. (This said "delivers an input only every 4 ticks" until 2026-09-13, when
     * {@code GATE-locust.md} row 1 read {@code INPUTS min 3t} twice: the stream is not periodic, the
     * grid and its arithmetic are unaffected.) Executed across authored 4..40, 18 of 37 values print a rate the weapon does not
     * deliver; authored 5 prints "4.0" against a delivered 2.5/s. The digit is true by construction
     * only when the cooldown is on the 4-tick grid, which both shipped callers happen to satisfy or
     * to miss harmlessly. This sentence used to read "for a ranged basic attack that IS the cadence"
     * and was falsified by that measurement. The full account, and why it is not fixed here, is at
     * {@code WeaponLoader}'s {@code cooldown_ticks} section.
     *
     * A non-positive cooldown yields "" and the caller drops the line: no shipped ranged basic
     * attack has one, and the guard is what stops a zero-cooldown weapon_damage trigger dividing by
     * zero and printing "Infinity" on someone's tooltip.
     */
    public static String rangedAttackSpeedLabel(int cooldownTicks) {
        if (cooldownTicks <= 0) return "";
        return String.format(Locale.ROOT, "%.1f", 20.0 / cooldownTicks);
    }

    /**
     * A MELEE basic attack's rate, read straight off the weapon's authored {@code attack_speed}.
     *
     * Not derived from anything: since vanilla's crosshair attack took over the melee hit, the
     * weapon's cadence IS this number -- it is written onto the wielder's vanilla attack-speed
     * attribute and paces the attack-strength meter the charge curve reads. Authoring it directly
     * rather than deriving it from a tick count is also what makes true vanilla values expressible:
     * every vanilla sword is 1.6, and {@code 20 / n} cannot produce 1.6 for any integer n.
     *
     * A non-positive speed yields "" and the caller drops the line. In practice unreachable for a
     * vanilla-driven melee weapon -- {@code WeaponDefinition} rejects one outright -- so this guard
     * covers the weapon that has no melee basic at all rather than a legal-but-odd number.
     */
    public static String meleeAttackSpeedLabel(double attackSpeed) {
        if (attackSpeed <= 0) return "";
        return String.format(Locale.ROOT, "%.1f", attackSpeed);
    }

    /**
     * K2 (2026-11-25): the crit chance a weapon grants while held, as the stat block prints it ("+10%"), or "" for a weapon
     * that grants none, and the caller drops the line. A whole percent, rounded as the stats sheet rounds the stat
     * ({@code StatsSheetLines.critChance}). The wording around it is a SEAT PLACEHOLDER of 2026-11-25, open for Ben.
     */
    public static String critChanceLabel(double critChance) {
        if (critChance <= WeaponDefinition.NO_CRIT) return "";
        return "+" + Math.round(critChance * 100) + "%";
    }

    /**
     * S7 (the seat, 2026-11-28): the soul harvesting a weapon grants while held, as its tooltip line, {@code "+1 Soul
     * Harvesting"}, or "" for a weapon that grants none, and the caller drops the line. The declared field, whole, flat:
     * the same number {@code HeldWeaponSouls} hands the stat. Wording SEAT PLACEHOLDER 2026-11-28, open for Ben.
     */
    public static String soulHarvestingLine(double soulHarvesting) {
        if (soulHarvesting <= WeaponDefinition.NO_SOUL_HARVESTING) return "";
        return "+" + Math.round(soulHarvesting) + " Soul Harvesting";
    }

    /**
     * How many payloads ONE PRESS of this cast delivers, or empty when there is no multiplier worth
     * printing.
     *
     * <h2>*** THE CRITERION IS SEQUENTIAL-VS-SIMULTANEOUS, NOT FIXED-VS-TRACKING AIM ***</h2>
     *
     * <b>Render {@code x N} when the cast declares a shot count that is DELIVERED IN FULL, one
     * payload at a time, from one press.</b> A {@link CastSpec.Volley} fires its shots one after
     * another and <b>re-reads the caster's aim per shot, deliberately</b>, so a player tracking a
     * moving target lands all of them. {@code x 6} therefore states what that press delivers.
     *
     * <p><b>An earlier draft of this rule said "delivered to a single aim point" and was FALSE about
     * the one shape it existed to include</b> -- a volley does not hold its aim. The property being
     * named is that the payloads arrive one at a time, each individually aimable, not that they
     * arrive at one place.
     *
     * <h2>*** A FAN OR A SPREAD IS EXCLUDED -- OVERTURNED 2026-09-21. THE CRITERION IS NOW COUNT,
     * SEQUENTIAL OR SIMULTANEOUS ***</h2>
     *
     * <p><b>The superseded rule is kept rather than edited away</b>, because a reversed argument
     * that vanishes leaves the next reader unable to tell a decision from a default:
     *
     * <blockquote><i>"{@code EffectSpec.ThrowEmbers} releases its payloads AT ONCE across fixed
     * angles -- its count is the length of {@code angles_degrees} -- and {@code DrawFan} does the
     * same with a count that varies by charge step. <b>No single target receives them in full</b>,
     * so {@code x 3} there would promise damage the player will not receive."</i></blockquote>
     *
     * <p><b>WHAT OVERTURNED IT IS GEOMETRY, NOT A CHANGE OF MIND -- and that is why the reason is
     * recorded HERE, beside the rule, rather than in a plan.</b> The objection was never that a
     * simultaneous count is meaningless; it was that <b>no single target receives the payloads in
     * full</b>, so the number is a promise the weapon cannot keep. <b>The Dragon's Breath's 3-degree
     * ring is the answer to exactly that objection.</b> The angle was chosen so a full seven-arrow
     * hit EXISTS:
     *
     * <pre>
     * spread diameter = 2 * d * tan(3 deg)      a player-sized target is ~0.6 blocks wide
     *
     *   d =  5 blocks   0.524   all seven can land
     *   d = 10 blocks   1.048   centre and one or two
     *   d = 20 blocks   2.096   centre only
     *
     *   the whole pattern fits a 0.6-wide target out to  5.72 blocks
     *   the whole pattern fits a 0.9-wide target out to  8.59 blocks
     * </pre>
     *
     * <p><b>THESE FIGURES WERE 5 DEGREES' UNTIL 2026-09-22, AND THEY WERE REPLACED RATHER THAN
     * LEFT.</b> The ring narrowed to 3 and every number above moved with it -- at 5 degrees the
     * full hit reached only 3.43 blocks, against 5.72 now.
     *
     * <p><b>A JUSTIFICATION QUOTING NUMBERS THE CONTENT NO LONGER CARRIES IS A STALE FIGURE IN THE
     * ONE PLACE THAT MUST NOT HAVE ONE.</b> This table is the ARGUMENT that let the rule above be
     * overturned; if it goes stale the overturn is left resting on arithmetic nobody can reproduce,
     * and the next reader finds a rule reversed for reasons that do not check out. <b>The narrowing
     * makes the argument STRONGER, which is exactly why it would have been easy not to re-check.</b>
     *
     * <p>{@code DrawFan}'s ruled 10 degrees was REJECTED for this weapon for the same reason: at
     * 10 degrees the full hit is unreachable at any range and the old objection would still stand.
     * <b>So the overturn is conditional on the geometry, and a spread authored wide enough to make
     * a full hit impossible re-opens it.</b>
     *
     * <h2>TWO FANS, TWO ANSWERS -- A KNOWN INCONSISTENCY, WITH ITS CAUSE</h2>
     *
     * <p>A Dragon's Plume five-arrow release <b>still renders nothing</b>, and a Dragon's Breath
     * renders {@code x 7}. The cause is structural rather than principled: {@code DrawFan} and
     * {@code ThrowEmbers} <b>are not {@code CastSpec} members and cannot reach this method</b>,
     * where {@link CastSpec.Spread} is a field on {@link CastSpec.Projectile} and does. Putting the
     * spread on {@code Projectile} is precisely what made a fan reachable here for the first time.
     *
     * <p><b>It is recorded rather than smoothed over.</b> The Plume's fan is also 10 degrees apart
     * and does not satisfy the geometry test above, so a count there would still be the promise the
     * old rule refused -- the two answers happen to be defensible, but <b>they are not being
     * DECIDED by the same mechanism</b>, and the next person to move either should know that.
     *
     * <h2>"DELIVERED IN FULL" IS TRUE BY DEFAULT AND FALSE ON INTERRUPTION, AND THAT IS ACCEPTED</h2>
     *
     * A dead caster, a dead target, a weapon swap or exhausted mana all cut a volley short. <b>The
     * line is then wrong BY ACCIDENT, where a fan's would be wrong BY DESIGN.</b> That is the whole
     * distinction, and it is recorded here so the objection is not re-raised later as a defect.
     *
     * <h2>AN EXHAUSTIVE SWITCH, SO A SEVENTH SHAPE CANNOT SKIP THE QUESTION</h2>
     *
     * {@code CastSpec} is sealed, so listing every member makes a new shape a COMPILE ERROR here,
     * which forces the next author to apply the criterion above instead of inheriting a silent
     * {@code 1}. Prefer the compile error to the scanner.
     *
     * <p><b>AND IT HAS ALREADY EARNED ITS KEEP ONCE, WHICH IS WORTH RECORDING.</b> This javadoc
     * used to add that {@code Volley} was "the only {@code CastSpec} member carrying a count today,
     * so this is currently equivalent to an {@code instanceof} check". <b>That stopped being true
     * when the spread landed</b> -- and the switch is what made the question unavoidable rather
     * than letting a projectile inherit {@code 1} in silence. <b>A count arrived through a FIELD on
     * an existing member rather than through a new member, which the sealed switch did NOT catch:
     * the {@code Projectile} arm still compiled.</b> Prefer the compile error, and know its limit.
     *
     * <h2>A VOLLEY OF A SPREAD MULTIPLIES, AND NO SHIPPED CONTENT DOES IT</h2>
     *
     * <p>{@code AbilitySchema.innerCast} admits a {@code projectile} as a volley's inner cast, so
     * <b>a three-shot volley of a seven-body spread is authorable today</b> and delivers 21
     * payloads from one press. Reading only the outer count would render {@code x 3} on a weapon
     * that delivers 21 -- the same class of lie this method exists to prevent, arriving through
     * composition rather than through a new shape.
     *
     * <p>So the volley arm multiplies by its inner cast's own count. Nesting deeper is
     * unrepresentable: {@code Volley}'s compact constructor refuses a volley of a volley.
     *
     * <p>Empty rather than {@code 1}: the renderer's question is "is there a multiplier to print",
     * and a literal {@code x 1} on every single-shot weapon in the game is noise. {@code Volley}'s
     * own compact constructor already refuses {@code shots < 1}, so the {@code > 1} here is about
     * what is worth SAYING, not about defending against a bad count.
     */
    public static OptionalInt deliveredShots(CastSpec cast) {
        int shots = payloadsOf(cast);
        return shots > 1 ? OptionalInt.of(shots) : OptionalInt.empty();
    }

    /** The raw payload count of one press, always at least 1: what {@code {shots}} in a description reads (D1). */
    public static int shotCount(CastSpec cast) {
        return payloadsOf(cast);
    }

    /**
     * A damage figure as a tooltip prints it (true tooltips, 2026-11-26): the true number, rounded to two decimals so
     * floating-point noise never reaches the screen, with a trailing ".0" dropped. {@code 19.549999999999997 -> "19.55"},
     * {@code 33.25 -> "33.25"}, {@code 32.0 -> "32"}. CC'S CALL, OPEN FOR BEN: the rounding (the alternative, printing the
     * double whole as {@code trimNumber} does, shows the noise once an enchant percent multiplies a figure).
     */
    public static String damageNumber(double n) {
        return GearLoreLines.trimNumber(Math.round(n * 100.0) / 100.0);
    }

    /**
     * The raw count, always at least 1, so the volley arm can multiply without special-casing.
     *
     * <p>Split from {@link #deliveredShots} only because a volley needs its inner cast's answer and
     * the public method converts to an {@code OptionalInt}. Recursion terminates at depth one: a
     * volley of a volley is refused by {@code Volley}'s own compact constructor.
     */
    private static int payloadsOf(CastSpec cast) {
        return switch (cast) {
            case CastSpec.Volley volley -> volley.shots() * payloadsOf(volley.of());
            case CastSpec.Projectile projectile ->
                    projectile.spread() == null ? 1 : projectile.spread().count();
            case CastSpec.Self ignored -> 1;
            case CastSpec.Melee ignored -> 1;
            case CastSpec.Vanilla ignored -> 1;   // one arrow per shot
            case CastSpec.Ray ignored -> 1;
            case CastSpec.Dash ignored -> 1;
            // One payload per body it reaches, like a burst: the tooltip's "x N" counts deliveries from one press, and a
            // cone delivers its on_hit once to each body, never N times to one.
            case CastSpec.Cone ignored -> 1;
            case CastSpec.Pulses pulses -> pulses.count();   // each pulse delivers its on_hit to each body once
            case CastSpec.Orb ignored -> 1;
            case CastSpec.Summon ignored -> 1;   // one summon per press (its on_hit is the summon's own hits, PR 4)
            case CastSpec.DirectSummon ignored -> 1;   // one order per press
            case CastSpec.ConsumedBurst ignored -> 1;  // one burst per press (U3)
            case CastSpec.Devour ignored -> 1;         // one selection per press (U4)
            case CastSpec.Window ignored -> 1;         // never on a weapon (WeaponDefinition refuses it); one window per press
            case CastSpec.Pounce ignored -> 1;         // one landing per launch (K2)
            // A ring (Inferno, I4): each damage tick delivers its on_hit once to each body inside, the pulses' count rule.
            // No weapon authors one today (Inferno is a stone ultimate), so no tooltip reads this.
            case CastSpec.Orbit orbit -> io.github.butterflysmp.rpg.core.combat.OrbitRing.damageTicks(orbit).size();
            case CastSpec.Decoy ignored -> 1;          // never on a weapon (WeaponDefinition refuses it); one body per press
            case CastSpec.RapidFire ignored -> 1;      // never on a weapon (WeaponDefinition refuses it)
        };
    }

    private static boolean isFree(ResourceCost cost) {
        return !cost.all() && (cost.amount() == 0 || cost.resourceId().equals("none"));   // U3: ALL is never free
    }

    /** A double with the trailing ".0" dropped: 12.0 -> "12", 12.5 -> "12.5". */
    private static String trimNumber(double n) {
        return GearLoreLines.trimNumber(n);
    }

    private static String capitalize(String s) {
        if (s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
