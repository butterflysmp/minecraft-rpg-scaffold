package io.github.butterflysmp.rpg.core.combat.stat;

import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import java.util.Set;

/**
 * One combatant's health: a custom max ({@code base + modifiers}, via {@link Stat}) and a current
 * value that is always {@code <= max}. Custom, not vanilla-backed, so nothing here is bound by
 * vanilla's 1024 cap -- a boss can hold 5000. All combat health math is against these numbers; the
 * vanilla heart bar and the nameplate are downstream displays, never the source of truth.
 *
 * The hard part is the TRANSITION when max changes, not the steady state -- exactly the Soaked
 * cleanup lesson. The two rules are stated here as decisions, not left to emerge:
 *
 *  - Max INCREASES (equip a +HP source): current is UNCHANGED. You gain headroom, not health --
 *    100/100 with +300 max becomes 100/400 (now 25%, hurt-looking until you heal). Equip is never
 *    a free heal.
 *  - Max DECREASES (unequip): current is CLAMPED to the new max, never left above it --
 *    400/400 losing 300 max becomes 100/100. If current was already below the new max it is left
 *    alone (50/400 -> unequip -> 50/100).
 *
 * Not thread-safe: touched only on the owning combatant's thread, like a Soaked entry.
 */
public final class HealthState {

    private final Stat max;
    private final Stat attack;
    /**
     * Attack speed: a MULTIPLIER on a basic attack's authored cadence, so it bases at 1.0 (neutral)
     * for every combatant rather than being handed in. Nothing in content sets a base -- a weapon's
     * cadence is its {@code cooldown_ticks}, and this scales it -- so unlike max HP and attack
     * damage there is no constructor parameter and no bootstrap-from-vanilla story.
     */
    private final Stat attackSpeed = new Stat(io.github.butterflysmp.rpg.core.ability.AttackSpeed.BASE);
    /**
     * Class-typed damage: the sum of equipped {@code +N <Class> Damage} sources whose class matches
     * the class of the weapon the combatant is HOLDING. Base 0.0, and -- like attack speed -- there
     * is no constructor parameter, because nothing in content declares a base for it: the entire
     * value is gear-contributed, converged by the same reconcile loop as the other three.
     *
     * It is a SEPARATE stat rather than a class-gated set of attack-damage modifiers, and that is
     * load-bearing. The held weapon already contributes its declared attack_damage as a MAIN_HAND
     * modifier on the attack stat; folding the class bonus in there too would double-count it
     * through the same source. Keeping them apart also keeps the weapon's INHERENT damage (the bow's
     * 6, the sword's 8) distinct from the gear bonus added on top -- which is why the emberblade's (deleted 2026-11)
     * fireball can take +Melee without inheriting the swing's 8.
     */
    private final Stat classDamage = new Stat(0.0);
    /**
     * The LEVEL's weapon-damage bonus (Ben, 2026-09-29: +1 per level-up), base 0.0. A stat and not a
     * {@code classDamage} source because it must reach WEAPON hits only, and a stat alone cannot know
     * which hit is a weapon's: {@code Caster.weaponLevelDamage} reads it only when the cast was built on a
     * weapon path (seat ruling L1). Kept apart from {@code classDamage} so a stone cast, which reads that
     * one, never sees this one.
     */
    private final Stat levelDamage = new Stat(0.0);
    /**
     * Enchant damage: the sum of the PERCENTAGES granted by the damage enchants active on the weapon
     * this combatant is HOLDING, whose class matches that weapon's own. Base 0.0, no constructor
     * parameter -- the entire value is item-contributed, like attack speed and the class bonus.
     *
     * <p><b>It carries a PERCENT, not a multiplier, and that is the load-bearing decision.</b>
     * {@link Stat#value()} is {@code base + Sum(modifiers)}. Percentages are genuinely additive, so
     * summing is the correct composition and 0.0 is the correct neutral -- the same neutral as the
     * class bonus, which is what lets an untracked combatant resolve to x1.0 for free. A
     * multiplier-valued stat would have to base at 1.0, and Stat would then resolve TWO sources to
     * 2.0 rather than 1.0; worse, any 0.0 default on it would silently zero all damage instead of
     * leaving it alone. {@code DamageEnchants.multiplier} converts, once, at the damage arm.
     *
     * <p>Distinct from {@link #classDamage} because they compose differently, not merely because
     * they come from different items: the percent multiplies the weapon's BASE and the class bonus
     * adds on top of the product. Folding them into one stat would make that ordering unexpressible.
     */
    private final Stat enchantDamagePercent = new Stat(0.0);
    /**
     * Defense: the sum of the vanilla armor values of the pieces this combatant is WEARING. Base
     * 0.0, no constructor parameter -- the entire value is gear-contributed, like attack speed, the
     * class bonus and the enchant percent.
     *
     * <p>A SUMMAND holding raw armor POINTS, not a reduction fraction, and that is the load-bearing
     * decision. Armor points add correctly (a helmet and boots are 3 + 3); damage-reduction
     * fractions do NOT (two 50% sources are not 100%). Keeping the stat linear and converting once,
     * at the point of use via {@link io.github.butterflysmp.rpg.core.combat.Defense}, is what makes
     * the diminishing-returns curve composable -- and it keeps the absent-value convention the same
     * 0.0 as the three summands above rather than adding a fourth rule.
     *
     * <p>The bar the player reads is a FRACTION and the stat is POINTS on purpose: the number shows
     * the input, the bar shows the effect.
     */
    private final Stat defense = new Stat(0.0);

    /**
     * The max-mana BONUS this combatant's gear grants. Base 0.0 -- the entire value is
     * gear-contributed, like defense and the class bonus.
     *
     * <p><b>A BONUS, not the total, and that is deliberate.</b> The base pool lives in
     * {@code RpgPlugin.MAX_MANA}, which {@code NEXT.md} records as becoming archetype CONTENT later;
     * duplicating it here would put the number in two places and make the content move a two-file
     * change. So this stat is the part gear owns, and {@code ResourcePool}'s resolver composes
     * {@code base + bonus}.
     *
     * <p>Base 0.0 also makes the accessor TOTAL for an untracked combatant -- a mob firing a costed
     * trigger reads 0 rather than throwing, which is what lets the resolver be called from inside a
     * cast without a tracks() guard. {@code max()} throws; this must not.
     */
    private final Stat maxManaBonus = new Stat(0.0);

    /**
     * Crit CHANCE: the probability a hit from this combatant crits. A player bases at
     * {@link Crit#BASE_CHANCE} (0.15); a MOB bases at 0.
     *
     * <p>The faction-dependent base is why this is assigned in the constructor rather than at the
     * declaration like the six above. It is also the whole of "a mob never crits" -- there is no
     * second check at the roll site, because a chance of 0 fails {@code roll < 0} for every roll a
     * half-open source can produce. Gating at the call site instead would leave this stat reading
     * 0.15 for a mob while something elsewhere quietly contradicted it, which is the divergence the
     * store exists to prevent.
     */
    private final Stat critChance;

    /**
     * Crit DAMAGE: the BONUS a crit adds, so the multiplier is {@code 1 + critDamage}. A player bases
     * at {@link Crit#BASE_DAMAGE} (1.0, i.e. a base crit is 2.0x); a mob bases at 0, which is inert
     * anyway since a mob never crits.
     *
     * <p>A SUMMAND, like the four above it, which is what lets gear stack additively on it. Storing
     * the multiplier instead would have needed a different composition rule from every other stat
     * here -- see {@link Crit} for why the bonus convention was chosen.
     */
    private final Stat critDamage;

    /**
     * Passive health regeneration, in HP PER SECOND. A player bases at
     * {@link HealthRegen#BASE_PER_SECOND} (0.2, i.e. 1 HP every 5 seconds); a MOB bases at 0.
     *
     * <p>A SUMMAND, like class damage and the crit pair: gear adds to the rate and the rate is what
     * everything downstream multiplies. There is deliberately no second stat for the saturation
     * window -- saturation multiplies THIS one, so a piece of gear that boosts regeneration boosts
     * the saturated rate with it and there is a single number to tune, show and reason about.
     *
     * <p>The faction-dependent base is why this is assigned in the constructor rather than at the
     * declaration, and it is the whole of "mobs do not passively regenerate": a rate of 0 makes
     * {@link HealthRegen#healAmount} return 0 for every window, so there is no second check at the
     * tick site quietly contradicting what the stat reads. Same reasoning as {@link #critChance}.
     *
     * <p>Unlike max health, this stat has NO current beside it -- it is a rate, read on demand by
     * the regeneration loop and never depleted. So it needs no clamp and its reconciler needs no
     * transition; see {@link #healthRegenTarget}.
     */
    private final Stat healthRegen;

    /**
     * The mana-regeneration BONUS this combatant's gear grants, in MANA PER SECOND. Base 0.0 -- the
     * entire value is gear-contributed, like {@link #maxManaBonus} and defense.
     *
     * <p><b>A BONUS, not the total</b>, for the reason {@link #maxManaBonus} gives: the base rate
     * lives in {@code RpgPlugin} beside the {@code MAX_MANA} it is derived from, which {@code NEXT.md}
     * records as becoming archetype CONTENT later. Base 0.0 also keeps the accessor TOTAL for an
     * untracked combatant, which is what lets {@code ResourcePool}'s rate resolver be called from
     * inside a cast without a {@code tracks()} guard.
     *
     * <p><b>Per SECOND, matching {@link #healthRegen}</b>, so the two regeneration stats share one
     * unit and a stat sheet prints both without a conversion of its own. {@code ManaRegen} owns the
     * single conversion to the per-tick rate the pool counts in -- and composes it in ticks, because
     * the two orderings differ by an ULP.
     *
     * <p><b>This is the first stat that is a RATE and still needs a transition</b>, which is why it
     * sits between the other two rather than beside either. See {@link #manaRegenTarget}.
     */
    private final Stat manaRegenBonus = new Stat(0.0);

    /**
     * The QUIVER-SIZE bonus this combatant's gear grants, in WHOLE ARROWS. Base 0.0 -- the entire
     * value is gear-contributed, like {@link #manaRegenBonus} and defense.
     *
     * <p><b>Stored as a {@code double} because {@link Stat} sums doubles; MEANT as an int.</b>
     * {@code QuiverSize.contribution} takes an {@code int}, so every modifier reaching this field is
     * integral, and {@code QuiverSize.arrows} is the one place it converts back. A sum of integral
     * doubles is exact far below {@code 2^53}, so the round trip is lossless for every value this
     * path can produce.
     *
     * <p><b>THE ONLY STAT SO FAR WHOSE DECREASE IS NOT CLAMPED HERE, AND THAT IS NOT AN OVERSIGHT.</b>
     * {@link #maxTarget} clamps current health when max falls, because the current lives in this
     * object. A quiver's count lives ON THE ITEM, in its PDC, and this class has never seen an
     * {@code ItemStack}. So the ruled decrease-clamps semantics are honoured at the item's own write
     * funnel -- {@code QuiverItems.setLoaded}, which holds the new capacity and the count together
     * and calls {@code Quiver.clamp} between them -- and the reconcile here is SILENT and returns
     * void, like {@link #healthRegenTarget}'s. See {@link #quiverSizeTarget}.
     */
    private final Stat quiverSizeBonus = new Stat(0.0);

    /**
     * Q1 (the seat, 2026-11-25): the quiver's SECOND term, a PERCENT (50 = +50%), beside the additive one above and
     * reconciled by the same mechanism in the same loop. CC'S CALL: its own Stat and its own target, not a second
     * field of the additive one, so neither reconcile can wipe the other's sources (ModifierReconciler removes every
     * source absent from the map it is handed). Base 0.0. Combined with the additive term in ONE place,
     * {@code QuiverSize.resolve}; silent and void, as the additive term is, for the same reason.
     */
    private final Stat quiverSizePercent = new Stat(0.0);

    /**
     * C1 (the seat, 2026-12-07): the RELOAD's percent term (50 = 50% off the authored reload), the chainmail set's. Its own
     * Stat and target for the reason {@link #quiverSizePercent} has its own: neither reconcile may wipe the other's
     * sources. Base 0.0. Combined with the flat reload term in ONE place, {@code ReloadTime.resolve(authored, flat,
     * percent)}.
     */
    private final Stat reloadTimePercent = new Stat(0.0);

    /**
     * T2 (the seat, 2026-11-28): COOLDOWN REDUCTION, a PERCENT (30 = 30% off), base 0.0, fed by Chronos off the worn
     * chestplate and reconciled by the same mechanism in the same loop. Additive across sources (one today). Clamped to
     * 0..90 where it is READ ({@code CooldownReduction.clamp}), never here. Silent and void, as the quiver percent is: a
     * change re-prices nothing, because the percent is read once, when a cooldown is started.
     */
    private final Stat cooldownReduction = new Stat(0.0);

    /**
     * S2 (the seat, 2026-11-28): MAX SOULS, base 0.0 for every combatant. Its sources are all named modifiers: every Soul
     * Bank piece and a slotted Soul Vessel (U2, 2026-11-29: the Undead element's base 20 is deleted). Whole
     * numbers. The CURRENT lives in {@code ResourcePool} under {@code "souls"}, so the max-change transition is
     * {@code SoulsTransition}'s, never a clamp here.
     */
    private final Stat maxSouls = new Stat(0.0);

    /**
     * S3 (the seat, 2026-11-28): SOUL HARVESTING, base 0.0, the sum of its sources (the Soul Knife in the main hand, not
     * broken, gives 1). Read at a credited kill ({@code SoulGain}).
     */
    private final Stat soulHarvesting = new Stat(0.0);

    /**
     * The RELOAD-TIME bonus this combatant's gear grants, in WHOLE TICKS. Base 0.0 -- the entire
     * value is gear-contributed, like {@link #quiverSizeBonus} beside it.
     *
     * <p><b>Positive means SLOWER.</b> The stat is added to the weapon's authored duration, so a
     * bonus of +14 is a fourteen-tick penalty and gear that helps the player carries a NEGATIVE
     * amount. That is the opposite sign convention from every other stat on this class, and it is
     * the reason {@code ReloadTime.ticks} does not inherit the "flooring rounds against the player"
     * phrase its siblings use -- the same {@code Math.floor} lands on the opposite side here.
     *
     * <p><b>No floor, and that is a ruling rather than an omission.</b> A resolved 0 is an instant
     * reload and a fully reachable state -- {@code Quiver.reloadCompletesAt} stamps a deadline equal
     * to its start and {@code reloadComplete} is true on the same tick. Compare
     * {@link #quiverSizeBonus}, where a resolved 0 leaves an item refused on both inputs with no
     * recovery. Same standard, different answers. The balance question stays priced on Q7.
     *
     * <p>Like its neighbour, <b>this stat's effect is stamped onto an item</b> -- the reload deadline
     * is committed when the reload BEGINS and never recomputed, so gear equipped mid-reload does not
     * retroactively lengthen or shorten a timer already running. See {@link #reloadTimeTarget}.
     */
    private final Stat reloadTimeBonus = new Stat(0.0);

    /**
     * Frozen faction — see the constructor. <b>It now has a SECOND reader asking a DIFFERENT
     * question.</b>
     *
     * <p>{@code CombatantStats.isBarPuppeted} reads this bit to answer <i>"is this combatant's vanilla
     * max-health attribute written from the custom numbers"</i>, which decides the vanilla-to-custom
     * damage conversion's denominator. Faction and puppeting are the same bit <b>today only</b>,
     * because the same registration call sets this and decides whether {@code PlayerHealthSystem}
     * renders the bar.
     *
     * <p><b>Recorded at both ends deliberately: a shared value is a coupling, and the coupling is
     * invisible from either side.</b> Puppet a mob's bar for a boss display, or register a
     * player-faction entity whose vanilla max is its own, and one reader breaks while the other's
     * tests stay green. That is the day this needs to become two fields — see
     * {@code CombatantStats.isBarPuppeted} for the same note from the other direction.
     */
    private final boolean player;
    private double current;

    /**
     * A combatant starting full at {@code baseMax}, with attack-damage base {@code baseAttack}.
     * {@code player} is frozen faction, as on the snapshot.
     *
     * Attack damage is the second {@link Stat} on the same combatant -- {@code base + Σ(modifiers)},
     * exactly like max HP, but with no current and no clamp, because attack damage is read on demand,
     * never depleted. A player bases at 0 (weapon-only: no weapon, no hit); a mob bases from its
     * vanilla attack-damage attribute (the mirror of bootstrapping mob HP from vanilla max).
     */
    public HealthState(double baseMax, double baseAttack, boolean player) {
        this.max = new Stat(baseMax);
        this.attack = new Stat(baseAttack);
        this.player = player;
        // Faction-dependent bases: only a player crits, and only a player passively regenerates.
        // See the three fields above.
        this.critChance = new Stat(player ? Crit.BASE_CHANCE : 0.0);
        this.critDamage = new Stat(player ? Crit.BASE_DAMAGE : 0.0);
        this.healthRegen = new Stat(player ? HealthRegen.BASE_PER_SECOND : 0.0);
        this.current = baseMax;
    }

    /** A combatant with attack base 0 -- the player/default case, and what HP-focused tests construct. */
    public HealthState(double baseMax, boolean player) {
        this(baseMax, 0.0, player);
    }

    public double max() {
        return max.value();
    }

    public double current() {
        return current;
    }

    public boolean player() {
        return player;
    }

    /**
     * Set (or replace) the max modifier from {@code source}. Headroom on the way up (current
     * untouched), clamp on the way down (current never left above the new max). One call covers
     * both: raising max leaves {@code current <= max} already, so the clamp is a no-op and headroom
     * is preserved; lowering it below current pulls current down.
     *
     * @return true if the resolved max actually changed -- so the caller emits a change once, on a
     *         real transition, not on an idempotent re-apply every reconcile tick.
     */
    public boolean setMaxModifier(String source, double amount) {
        boolean changed = max.putModifier(source, amount);
        clampCurrentToMax();
        return changed;
    }

    /**
     * Remove {@code source}'s max modifier and clamp current to the new max.
     *
     * @return true if a modifier was actually removed.
     */
    public boolean clearMaxModifier(String source) {
        boolean removed = max.removeModifier(source);
        if (removed) clampCurrentToMax();
        return removed;
    }

    public boolean hasMaxModifier(String source) {
        return max.hasModifier(source);
    }

    public double maxModifierAmount(String source) {
        return max.amountOf(source);
    }

    public Set<String> maxModifierSources() {
        return max.sources();
    }

    public int maxModifierCount() {
        return max.modifierCount();
    }

    // --- Attack damage: a second Stat, resolved on demand, no current, no clamp --------------------

    /** The resolved attack damage: {@code base + Σ(modifiers)}. Read on demand; never depleted. */
    public double attackValue() {
        return attack.value();
    }

    /** Set (or replace) the attack modifier from {@code source}; true if the resolved value changed. */
    public boolean setAttackModifier(String source, double amount) {
        return attack.putModifier(source, amount);
    }

    /** Remove {@code source}'s attack modifier; true if one was actually removed. */
    public boolean clearAttackModifier(String source) {
        return attack.removeModifier(source);
    }

    public double attackModifierAmount(String source) {
        return attack.amountOf(source);
    }

    public Set<String> attackModifierSources() {
        return attack.sources();
    }

    public int attackModifierCount() {
        return attack.modifierCount();
    }

    // --- Attack speed: a third Stat, a multiplier, base 1.0 -----------------------------------------

    /**
     * The resolved attack-speed multiplier: {@code 1.0 + Σ(modifiers)}. A source granting "+50%
     * attack speed" contributes {@code 0.5}, so the additive {@link Stat} resolves to the multiplier
     * without needing multiplicative stacking -- which also keeps two +50% sources at 2.0 rather than
     * 2.25, the saner balance answer.
     */
    public double attackSpeedValue() {
        return attackSpeed.value();
    }

    /** Set (or replace) the attack-speed modifier from {@code source}; true if the value changed. */
    public boolean setAttackSpeedModifier(String source, double amount) {
        return attackSpeed.putModifier(source, amount);
    }

    /** Remove {@code source}'s attack-speed modifier; true if one was actually removed. */
    public boolean clearAttackSpeedModifier(String source) {
        return attackSpeed.removeModifier(source);
    }

    public double attackSpeedModifierAmount(String source) {
        return attackSpeed.amountOf(source);
    }

    public Set<String> attackSpeedModifierSources() {
        return attackSpeed.sources();
    }

    public int attackSpeedModifierCount() {
        return attackSpeed.modifierCount();
    }

    // --- Class-typed damage: a fourth Stat, a summand, base 0.0 -------------------------------------

    /**
     * The resolved class-damage bonus: {@code 0.0 + Sum(modifiers)}. Added to every direct damage
     * effect this combatant deals -- both the {@code WeaponDamage} arm and the literal {@code Damage}
     * arm -- on top of whatever that effect already deals.
     *
     * A SUMMAND, so 0 is the correct "contributes nothing" value, exactly like attack damage and
     * unlike attack speed (a divisor, which must default to 1.0).
     */
    public double classDamageValue() {
        return classDamage.value();
    }

    /** Set (or replace) the class-damage modifier from {@code source}; true if the value changed. */
    public boolean setClassDamageModifier(String source, double amount) {
        return classDamage.putModifier(source, amount);
    }

    /** Remove {@code source}'s class-damage modifier; true if one was actually removed. */
    public boolean clearClassDamageModifier(String source) {
        return classDamage.removeModifier(source);
    }

    public double classDamageModifierAmount(String source) {
        return classDamage.amountOf(source);
    }

    public Set<String> classDamageModifierSources() {
        return classDamage.sources();
    }

    public int classDamageModifierCount() {
        return classDamage.modifierCount();
    }

    /**
     * The resolved LEVEL weapon-damage bonus: {@code 0.0 + Sum(modifiers)}. A summand, 0 contributes
     * nothing. Carried to every cast on the snapshot, and ADDED only on a weapon hit -- see
     * {@link #levelDamage}.
     */
    public double levelDamageValue() {
        return levelDamage.value();
    }

    // --- Enchant damage: a fifth Stat, a PERCENT, base 0.0 ------------------------------------------

    /**
     * The resolved enchant damage percent: {@code 0.0 + Sum(modifiers)}. A weapon carrying Sharpness
     * III (15%) resolves to {@code 15.0}, which {@code DamageEnchants.multiplier} turns into
     * {@code 1.15} at the damage arm.
     *
     * A PERCENT, so 0 is the correct "scales nothing" value -- and note this is 0 for the SAME reason
     * attack damage and the class bonus are, even though its effect is multiplicative: the conversion
     * to a multiplier happens downstream, precisely so that this side can keep the summand rule and
     * the codebase can keep ONE absent-value convention rather than two.
     */
    public double enchantDamagePercentValue() {
        return enchantDamagePercent.value();
    }

    /** Set (or replace) the enchant-damage modifier from {@code source}; true if the value changed. */
    public boolean setEnchantDamageModifier(String source, double amount) {
        return enchantDamagePercent.putModifier(source, amount);
    }

    /** Remove {@code source}'s enchant-damage modifier; true if one was actually removed. */
    public boolean clearEnchantDamageModifier(String source) {
        return enchantDamagePercent.removeModifier(source);
    }

    public double enchantDamageModifierAmount(String source) {
        return enchantDamagePercent.amountOf(source);
    }

    public Set<String> enchantDamageModifierSources() {
        return enchantDamagePercent.sources();
    }

    public int enchantDamageModifierCount() {
        return enchantDamagePercent.modifierCount();
    }

    // --- Defense: a sixth Stat, a SUMMAND in armor points, base 0.0 --------------------------------

    /**
     * The resolved defense: {@code 0.0 + Sum(modifiers)}, in vanilla armor points. A full diamond set
     * resolves to {@code 20.0}, which {@code Defense.applyDefense} turns into about a sixth off an
     * incoming hit.
     *
     * POINTS, so 0 is the correct "turns nothing away" value -- and 0 is neutral here for the same
     * reason it is for the class bonus: {@code Defense.applyDefense(x, 0)} returns x untouched.
     */
    public double defenseValue() {
        return defense.value();
    }

    /** Set (or replace) the defense modifier from {@code source}; true if the value changed. */
    public boolean setDefenseModifier(String source, double amount) {
        return defense.putModifier(source, amount);
    }

    /** Remove {@code source}'s defense modifier; true if one was actually removed. */
    public boolean clearDefenseModifier(String source) {
        return defense.removeModifier(source);
    }

    public double defenseModifierAmount(String source) {
        return defense.amountOf(source);
    }

    public Set<String> defenseModifierSources() {
        return defense.sources();
    }

    public int defenseModifierCount() {
        return defense.modifierCount();
    }

    // --- Max mana: a ninth Stat, the BONUS gear adds to the base pool, base 0.0 -------------------

    /**
     * The resolved max-mana bonus: {@code 0.0 + Sum(modifiers)}. Four Mana Bank III pieces resolve
     * to {@code 120.0}, which the pool's resolver adds to the base to reach a ceiling of 220.
     *
     * <p>0 for a combatant with no such gear, and 0 is the correct neutral: the resolver adds it to
     * the base, so a player with nothing equipped gets exactly the base pool.
     */
    public double maxManaBonusValue() {
        return maxManaBonus.value();
    }

    /** Set (or replace) the max-mana modifier from {@code source}; true if the value changed. */
    public boolean setMaxManaModifier(String source, double amount) {
        return maxManaBonus.putModifier(source, amount);
    }

    /** Remove {@code source}'s max-mana modifier; true if one was actually removed. */
    public boolean clearMaxManaModifier(String source) {
        return maxManaBonus.removeModifier(source);
    }

    public double maxManaModifierAmount(String source) {
        return maxManaBonus.amountOf(source);
    }

    public Set<String> maxManaModifierSources() {
        return maxManaBonus.sources();
    }

    public int maxManaModifierCount() {
        return maxManaBonus.modifierCount();
    }

    // --- Health regen: a TENTH Stat, HP PER SECOND, base 0.2 for a player and 0 for a mob --------

    /**
     * The resolved regeneration rate in HP per second: {@code base + Sum(modifiers)}, where base is
     * {@link HealthRegen#BASE_PER_SECOND} for a player and 0 for a mob.
     *
     * <p>The FLAT rate, and only the flat rate. The saturation multiplier is applied downstream by
     * {@link HealthRegen#healAmount} from a boolean sampled at the tick, because whether a player has
     * saturation is not a property of their gear -- it changes second to second and belongs nowhere
     * near a reconciled stat. This is also the number a stat sheet shows.
     */
    public double healthRegenValue() {
        return healthRegen.value();
    }

    /** Set (or replace) the health-regen modifier from {@code source}; true if the value changed. */
    public boolean setHealthRegenModifier(String source, double amount) {
        return healthRegen.putModifier(source, amount);
    }

    /** Remove {@code source}'s health-regen modifier; true if one was actually removed. */
    public boolean clearHealthRegenModifier(String source) {
        return healthRegen.removeModifier(source);
    }

    public double healthRegenModifierAmount(String source) {
        return healthRegen.amountOf(source);
    }

    public Set<String> healthRegenModifierSources() {
        return healthRegen.sources();
    }

    public int healthRegenModifierCount() {
        return healthRegen.modifierCount();
    }

    // --- Mana regen: an ELEVENTH Stat, the BONUS gear adds to the base rate, MANA PER SECOND -----

    /**
     * The resolved mana-regen bonus in mana per second: {@code 0.0 + Sum(modifiers)}.
     *
     * <p>0 for a combatant with no such gear, and 0 is the correct neutral: the pool's rate resolver
     * adds it to the base, so a player with nothing equipped regenerates at exactly the base rate --
     * and, because the composition happens in ticks and {@code ManaRegen.perTick(0.0)} is exactly
     * {@code 0.0}, at bit-for-bit the rate that shipped before this stat existed.
     */
    public double manaRegenBonusValue() {
        return manaRegenBonus.value();
    }

    /** Set (or replace) the mana-regen modifier from {@code source}; true if the value changed. */
    public boolean setManaRegenModifier(String source, double amount) {
        return manaRegenBonus.putModifier(source, amount);
    }

    /** Remove {@code source}'s mana-regen modifier; true if one was actually removed. */
    public boolean clearManaRegenModifier(String source) {
        return manaRegenBonus.removeModifier(source);
    }

    public double manaRegenModifierAmount(String source) {
        return manaRegenBonus.amountOf(source);
    }

    public Set<String> manaRegenModifierSources() {
        return manaRegenBonus.sources();
    }

    public int manaRegenModifierCount() {
        return manaRegenBonus.modifierCount();
    }

    // --- Quiver size: a TWELFTH Stat, the BONUS gear adds to a weapon's magazine, WHOLE ARROWS ---

    /**
     * The resolved quiver-size bonus in whole arrows: {@code 0.0 + Sum(modifiers)}.
     *
     * <p>0 for a combatant with no such gear, and 0 is the correct neutral: {@code QuiverSize.resolve}
     * adds it to the weapon's authored {@code quiver_size}, so a player wearing nothing carries
     * exactly the magazine the weapon declares -- the number the tooltip has always shown, and the
     * number a browser icon with no item behind it still shows.
     *
     * <p>Returns {@code double} rather than {@code int} because {@link Stat} sums doubles and this
     * accessor is a pass-through; {@code QuiverSize.arrows} owns the conversion, at the one site
     * that resolves a capacity. Two conversions is how a tooltip and a refusal come to disagree.
     */
    public double quiverSizeBonusValue() {
        return quiverSizeBonus.value();
    }

    /** Q1: the summed percent modifiers on the quiver (50 = +50%). */
    public double quiverSizePercentValue() {
        return quiverSizePercent.value();
    }

    /** C1: the summed percent modifiers on the reload (50 = 50% off). */
    public double reloadTimePercentValue() {
        return reloadTimePercent.value();
    }

    /** T2: the summed cooldown-reduction percent (30 = 30% off), UNCLAMPED; the reader clamps. */
    public double cooldownReductionValue() {
        return cooldownReduction.value();
    }

    /** S2: max souls, base plus every modifier (the element's base and Soul Bank). */
    public double maxSoulsValue() {
        return maxSouls.value();
    }

    /** S3: soul harvesting, the sum of its sources. */
    public double soulHarvestingValue() {
        return soulHarvesting.value();
    }

    /** Set (or replace) the quiver-size modifier from {@code source}; true if the value changed. */
    public boolean setQuiverSizeModifier(String source, double amount) {
        return quiverSizeBonus.putModifier(source, amount);
    }

    /** Remove {@code source}'s quiver-size modifier; true if one was actually removed. */
    public boolean clearQuiverSizeModifier(String source) {
        return quiverSizeBonus.removeModifier(source);
    }

    public double quiverSizeModifierAmount(String source) {
        return quiverSizeBonus.amountOf(source);
    }

    public Set<String> quiverSizeModifierSources() {
        return quiverSizeBonus.sources();
    }

    public int quiverSizeModifierCount() {
        return quiverSizeBonus.modifierCount();
    }

    // --- Reload time: a THIRTEENTH Stat, ticks added to a weapon's reload. POSITIVE = SLOWER -----

    /**
     * The resolved reload-time bonus in whole ticks: {@code 0.0 + Sum(modifiers)}.
     *
     * <p>0 for a combatant with no such gear, and 0 is the correct neutral: {@code ReloadTime.resolve}
     * adds it to the weapon's authored {@code reload_ticks}, so a player wearing nothing reloads at
     * exactly the speed the weapon declares.
     *
     * <p><b>Positive is a PENALTY</b> -- see the field. Nothing about this accessor enforces a sign,
     * and nothing downstream does either: {@code ReloadTime.declares} gates on {@code != NONE}, so
     * <b>both directions reach this stat</b>.
     *
     * <p><b>This paragraph previously read "the content pipeline is increase-only via
     * ReloadTime.boosts" -- a statement of a DEFECT written as a design property.</b> That gate was
     * {@code > NONE}, copied from a stat whose sign is the other way up, and it would have made a
     * reload-speed item declare nothing and do nothing, silently, on every scan. Caught in review
     * before the scanner shipped; the operator ruled that the Ranger has reload gear in both
     * directions, and the helper was renamed off {@code boosts} because that verb was naming the
     * wrong thing too.
     */
    public double reloadTimeBonusValue() {
        return reloadTimeBonus.value();
    }

    /** Set (or replace) the reload-time modifier from {@code source}; true if the value changed. */
    public boolean setReloadTimeModifier(String source, double amount) {
        return reloadTimeBonus.putModifier(source, amount);
    }

    /** Remove {@code source}'s reload-time modifier; true if one was actually removed. */
    public boolean clearReloadTimeModifier(String source) {
        return reloadTimeBonus.removeModifier(source);
    }

    public double reloadTimeModifierAmount(String source) {
        return reloadTimeBonus.amountOf(source);
    }

    public Set<String> reloadTimeModifierSources() {
        return reloadTimeBonus.sources();
    }

    public int reloadTimeModifierCount() {
        return reloadTimeBonus.modifierCount();
    }

    // --- Crit: a seventh and eighth Stat. Chance is a PROBABILITY, damage is a BONUS ------------

    /**
     * The resolved crit chance: {@code base + Sum(modifiers)}, where base is 0.15 for a player and 0
     * for a mob. NOT clamped here -- {@link Crit#chance} clamps at the point of use, so the stat
     * reports what the gear actually grants and the cap is stated once, where the decision is made.
     */
    public double critChanceValue() {
        return critChance.value();
    }

    /** Set (or replace) the crit-chance modifier from {@code source}; true if the value changed. */
    public boolean setCritChanceModifier(String source, double amount) {
        return critChance.putModifier(source, amount);
    }

    /** Remove {@code source}'s crit-chance modifier; true if one was actually removed. */
    public boolean clearCritChanceModifier(String source) {
        return critChance.removeModifier(source);
    }

    public double critChanceModifierAmount(String source) {
        return critChance.amountOf(source);
    }

    public Set<String> critChanceModifierSources() {
        return critChance.sources();
    }

    public int critChanceModifierCount() {
        return critChance.modifierCount();
    }

    /**
     * The resolved crit BONUS: {@code base + Sum(modifiers)}, base 1.0 for a player. The multiplier a
     * crit applies is {@code 1 + this}, so 1.0 means 2.0x.
     */
    public double critDamageValue() {
        return critDamage.value();
    }

    /** Set (or replace) the crit-damage modifier from {@code source}; true if the value changed. */
    public boolean setCritDamageModifier(String source, double amount) {
        return critDamage.putModifier(source, amount);
    }

    /** Remove {@code source}'s crit-damage modifier; true if one was actually removed. */
    public boolean clearCritDamageModifier(String source) {
        return critDamage.removeModifier(source);
    }

    public double critDamageModifierAmount(String source) {
        return critDamage.amountOf(source);
    }

    public Set<String> critDamageModifierSources() {
        return critDamage.sources();
    }

    public int critDamageModifierCount() {
        return critDamage.modifierCount();
    }

    // --- Modifier targets: one per stat, so the reconcile diff is written once (see ModifierTarget) --

    /**
     * The max-HP modifier surface. Its {@code setModifier} routes through {@link #setMaxModifier}, so a
     * reconcile that raises max gives headroom and one that lowers it clamps current -- the transition
     * rules stay here, the diff stays in {@link ModifierReconciler}.
     */
    ModifierTarget maxTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return max.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return setMaxModifier(source, amount);   // clamps current on a decrease
            }
            @Override public boolean clearModifier(String source) { return clearMaxModifier(source); }
        };
    }

    /** The attack-damage modifier surface. A plain {@link Stat} -- no current, so nothing to clamp. */
    ModifierTarget attackTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return attack.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return attack.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return attack.removeModifier(source); }
        };
    }

    /** The attack-speed modifier surface. A plain {@link Stat}, like attack damage. */
    ModifierTarget attackSpeedTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return attackSpeed.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return attackSpeed.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return attackSpeed.removeModifier(source); }
        };
    }

    /** The class-damage modifier surface. A plain {@link Stat}, like attack damage. */
    ModifierTarget classDamageTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return classDamage.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return classDamage.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return classDamage.removeModifier(source); }
        };
    }

    /** The level weapon-damage modifier surface. A plain {@link Stat}, like class damage. */
    ModifierTarget levelDamageTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return levelDamage.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return levelDamage.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return levelDamage.removeModifier(source); }
        };
    }

    /** The enchant-damage modifier surface. A plain {@link Stat}, like attack damage. */
    ModifierTarget enchantDamageTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return enchantDamagePercent.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return enchantDamagePercent.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) {
                return enchantDamagePercent.removeModifier(source);
            }
        };
    }

    /**
     * The max-mana modifier surface. A plain {@link Stat}, like defense.
     *
     * <p><b>No clamp here, unlike {@link #maxTarget}.</b> Max health stores a CURRENT that has to be
     * pulled down when the ceiling falls. Mana's current lives in {@code ResourcePool}, which stores
     * a spent amount and a tick rather than a value -- so its transition is the pool's
     * {@code setCurrent}, called by the reconcile loop when this stat actually changes. Putting a
     * clamp here would be clamping a current this class does not have.
     */
    ModifierTarget maxManaTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return maxManaBonus.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return maxManaBonus.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return maxManaBonus.removeModifier(source); }
        };
    }

    /** The defense modifier surface. A plain {@link Stat}, like attack damage. */
    ModifierTarget defenseTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return defense.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return defense.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return defense.removeModifier(source); }
        };
    }

    /** The crit-chance modifier surface. A plain {@link Stat}, like attack damage. */
    ModifierTarget critChanceTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return critChance.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return critChance.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return critChance.removeModifier(source); }
        };
    }

    /** The crit-damage modifier surface. A plain {@link Stat}, like attack damage. */
    ModifierTarget critDamageTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return critDamage.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return critDamage.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return critDamage.removeModifier(source); }
        };
    }

    /**
     * The health-regen modifier surface. A plain {@link Stat}, like attack damage.
     *
     * <p><b>No clamp, and no transition either</b> -- the two things {@link #maxTarget} and
     * {@code maxManaTarget} respectively needed. Max health owns a current that must be pulled down
     * when its ceiling falls; max mana's current lives in another store and has to be pinned when the
     * ceiling moves. A modifier landing or leaving here simply changes what the next window pays.
     *
     * <p><b>CORRECTED BY STATS SLICE 2.</b> This javadoc used to say the reason was that the stat is
     * "a RATE with no current anywhere", and that this is "why
     * {@code reconcileHealthRegenModifiers} can return void where {@code reconcileMaxManaModifiers}
     * had to return boolean". That was a PROXY, not the cause, and {@code manaRegenBonus} is the
     * counter-example: it is also a rate with no current of its own, and it DOES need a boolean and a
     * pin.
     *
     * <p>The real axis is <b>eager versus lazy-integrated</b>. Health regeneration is eager --
     * {@code HealthRegenSystem} pays {@code rate x dt} every second, so there is never anything
     * accrued-but-unpaid for a rate change to re-price. Mana regeneration is lazy --
     * {@code ResourcePool.regenerated} computes {@code amount + elapsed * rate} on read, so changing
     * the rate re-prices ticks that already passed. Nothing is integrated here, so nothing can be
     * re-priced, so no transition is needed. See {@link #manaRegenTarget}.
     */
    ModifierTarget healthRegenTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return healthRegen.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return healthRegen.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return healthRegen.removeModifier(source); }
        };
    }

    /**
     * The mana-regen modifier surface. A plain {@link Stat}, like defense.
     *
     * <p><b>No clamp -- but a TRANSITION, and it is the only rate in this class that needs one.</b>
     * There is no current here to clamp: like health regen, this is a slope. But unlike health regen,
     * the thing it is the slope OF is computed lazily. {@code ResourcePool.regenerated} evaluates
     * {@code amount + elapsed * rate} at read time, so raising the rate pays the NEW rate for ticks
     * that already elapsed at the old one -- a player empty for twelve seconds has accrued 20 mana,
     * and equipping a rate-doubler makes the very next read say 40.
     *
     * <p>That is the same free-on-equip defect {@code maxManaTarget} exists to prevent for the
     * ceiling, so it gets the same answer: {@code CombatantStats.reconcileManaRegenModifiers} returns
     * BOOLEAN, and the caller pins the pre-change reading. {@code ManaTransition} does both halves at
     * once, because mana has one current and either stat moving should stamp it exactly once.
     */
    ModifierTarget manaRegenTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return manaRegenBonus.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return manaRegenBonus.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return manaRegenBonus.removeModifier(source); }
        };
    }

    /**
     * The quiver-size modifier surface. <b>No transition, and the reason is not that this stat has no
     * current -- it is that its current is not HERE.</b>
     *
     * <p>{@link #maxTarget} clamps current health when max falls; {@code maxManaTarget} pins a
     * reading when the ceiling moves. Both can, because the value they protect is a field on this
     * object. A quiver's count is an integer in an {@code ItemStack}'s PDC, which {@code core} has
     * no way to reach and never will.
     *
     * <p>So the ruled semantics -- <i>increase is headroom, decrease clamps</i> -- are honoured at
     * the item's own write funnel instead. {@code QuiverItems.setLoaded} is the one place a count is
     * written, it resolves the capacity and writes both in the same call, and {@code Quiver.clamp}
     * sits between them. <b>A decrease therefore clamps at the wielder's next shot or reload rather
     * than at the reconcile tick</b>, which is the ENDORSED consequence recorded in
     * {@code PLAN-quiver-a2.md}: <i>capacity is as of your last shot or reload.</i>
     *
     * <p>That also means a reconcile-loop clamp would be a SECOND place capacity is enforced, and
     * two enforcers is how a tooltip and a refusal come to disagree -- the defect this whole slice
     * was reorganised to make unrepresentable. {@code CombatantStats.reconcileQuiverSizeModifiers}
     * returns void and is silent, like {@link #healthRegenTarget}'s.
     */
    /** S2: the max-souls target. No clamp here: the current lives in the pool (SoulsTransition clamps it). */
    ModifierTarget maxSoulsTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return maxSouls.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return maxSouls.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return maxSouls.removeModifier(source); }
        };
    }

    /** S3: the soul-harvesting target. */
    ModifierTarget soulHarvestingTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return soulHarvesting.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return soulHarvesting.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return soulHarvesting.removeModifier(source); }
        };
    }

    /** T2: the cooldown-reduction stat's own target, the quiver percent's shape. */
    ModifierTarget cooldownReductionTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return cooldownReduction.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return cooldownReduction.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return cooldownReduction.removeModifier(source); }
        };
    }

    /** C1: the reload percent's own target, the quiver percent's shape. */
    ModifierTarget reloadTimePercentTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return reloadTimePercent.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return reloadTimePercent.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return reloadTimePercent.removeModifier(source); }
        };
    }

    /** Q1: the percent term's own target, the additive one's shape. */
    ModifierTarget quiverSizePercentTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return quiverSizePercent.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return quiverSizePercent.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return quiverSizePercent.removeModifier(source); }
        };
    }

    ModifierTarget quiverSizeTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return quiverSizeBonus.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return quiverSizeBonus.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return quiverSizeBonus.removeModifier(source); }
        };
    }

    /**
     * The reload-time modifier surface. <b>No transition, for the same reason as
     * {@link #quiverSizeTarget} and one of its own.</b>
     *
     * <p>Like quiver size, the value this stat governs does not live on this object -- it is a pair
     * of longs in an {@code ItemStack}'s PDC, which {@code core} cannot reach.
     *
     * <p><b>And unlike quiver size, a change here cannot affect anything already in flight, by
     * construction.</b> {@code Quiver.reloadCompletesAt} stamps the deadline when a reload BEGINS and
     * nothing recomputes it from the live duration, so equipping reload gear mid-reload does not
     * retroactively lengthen or shorten a timer already running. That is not a new call:
     * {@code AbilityService.resolve} settled the identical question for cooldowns, and A1 made it
     * structural here by removing {@code reloadTicks} from {@code Quiver.reloadComplete} entirely --
     * with nowhere to pass a live duration, the free-instant-reload defect became unrepresentable
     * rather than guarded against.
     *
     * <p>So there is no reading to pin and no clamp to apply: {@code reconcileReloadTimeModifiers}
     * returns void and is silent.
     */
    ModifierTarget reloadTimeTarget() {
        return new ModifierTarget() {
            @Override public Set<String> sources() { return reloadTimeBonus.sources(); }
            @Override public boolean setModifier(String source, double amount) {
                return reloadTimeBonus.putModifier(source, amount);
            }
            @Override public boolean clearModifier(String source) { return reloadTimeBonus.removeModifier(source); }
        };
    }

    /**
     * Reduce current by {@code amount}, never below 0. The custom health is what damage touches.
     *
     * Custom current FLOORS at 0 and does NOT kill -- an entity at 0 custom HP is a deliberate,
     * documented TEMPORARY state this phase (death is the next pass; it sits at the display floor,
     * alive). Do not add a kill here; the death system consumes {@link #damage}'s return instead.
     *
     * @return true only when this hit CROSSED to 0 (was above 0, now exactly 0) -- the death hook,
     *         fired once on the transition, never on a subsequent hit to an already-0 target.
     */
    public boolean damage(double amount) {
        if (amount <= 0) return false;
        double before = current;
        current = Math.max(0.0, current - amount);
        return before > 0.0 && current == 0.0;
    }

    /** Raise current by {@code amount}, never above max. Healing cannot exceed the ceiling. */
    public void heal(double amount) {
        if (amount <= 0) return;
        current = Math.min(max.value(), current + amount);
    }

    private void clampCurrentToMax() {
        double m = max.value();
        if (current > m) current = m;
    }

    /** The max-modifier source a staged mob's stage change writes (PLAN-dragon-mobs.md, growth). */
    public static final String STAGE_MAX_SOURCE = "mob_stage";

    /**
     * "SAME SHARE" (Ben, on a growing Phage): current health after a max change, at the same fraction of the maximum
     * it had before. Pure, so it is a unit row. A maximum of 0 or less has no fraction, so the new maximum is full.
     */
    public static double sameShare(double currentBefore, double maxBefore, double maxAfter) {
        if (maxBefore <= 0) return maxAfter;
        return currentBefore / maxBefore * maxAfter;
    }

    /**
     * Move this combatant's maximum to {@code newMax} and put current at the SAME SHARE of it (a growing Phage).
     * The move is written as ONE max modifier, {@link #STAGE_MAX_SOURCE}, measured from the seeded base: the base is
     * recovered as {@code max - thatModifier}, so a second call to the same maximum changes nothing and a third to a
     * higher one moves from where it is, never compounding.
     *
     * @return true if the maximum actually changed
     */
    public boolean rescaleMaxKeepingShare(double newMax) {
        double maxBefore = max.value();
        double currentBefore = current;
        double base = maxBefore - max.amountOf(STAGE_MAX_SOURCE);
        boolean changed = max.putModifier(STAGE_MAX_SOURCE, newMax - base);
        double maxAfter = max.value();
        current = Math.max(0.0, Math.min(maxAfter, sameShare(currentBefore, maxBefore, maxAfter)));
        return changed;
    }
}
