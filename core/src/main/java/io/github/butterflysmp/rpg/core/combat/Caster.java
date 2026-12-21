package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.weapon.GearScore;
import java.util.UUID;

/**
 * The caster as a SOURCE of effects: an identity, plus the stats an effect needs when it lands.
 * <b>Its DAMAGE INPUTS are frozen at cast time, on the caster's own thread; AIM IS NOT PART OF THIS
 * RECORD and a volley re-reads it per shot.</b>
 *
 * <h2>*** NAME WHAT IS FROZEN. "FROZEN AT CAST TIME" HAS NOW MISLED TWICE, IN OPPOSITE DIRECTIONS. ***</h2>
 *
 * This line read simply <i>"Frozen at cast time"</i> until 2026-09-21, and the phrase is memorable
 * enough to stand in for things it does not govern:
 *
 * <ul>
 *   <li><b>Slice 12b:</b> {@code triggerScore} was documented as frozen and defaulting to the
 *       baseline, which made a field <b>nothing ever wrote</b> look correct at the call site.</li>
 *   <li><b>Slice 12c:</b> the same phrase, accurately recalled, made a volley's <b>AIM</b> read as
 *       fixed -- and {@code CastExecutor.volley} re-reads aim per shot, deliberately, so a player
 *       can track a moving target mid-burst. A criterion was written on that false premise.</li>
 * </ul>
 *
 * <b>A documented property, correctly remembered, applied to the adjacent thing it does not
 * govern.</b> The generalisation is cheap and is the whole fix: <b>name WHAT is frozen, never that
 * the record is.</b> "Damage inputs frozen; aim re-read per shot" cannot be stretched the way
 * "frozen at cast time" can.
 *
 * This deliberately is NOT a {@link CombatantSnapshot}, though it is projected from one. A snapshot
 * describes a combatant as a TARGET -- where it is, whether it is alive, whether it is a player --
 * and those are facts about the cast frame. An effect can outlive that frame by a long way: a
 * projectile flies for up to a hundred ticks, and a lingering {@code Area} pulses for seconds after
 * its caster has logged out. Threading the whole snapshot down would put a stale position and a
 * stale liveness flag in reach of code running much later, where they read as current and are not.
 * This record carries only what stays TRUE about the caster-as-source once frozen.
 *
 * Which is also why the stats live here rather than being re-read at impact. {@code attackDamage}
 * is the caster's resolved ATTACK_DAMAGE, captured under {@code Regions.requireOwned} on the thread
 * that owns the caster. A projectile's impact resolves on the TARGET'S region -- cross-region from
 * the caster on Folia -- so reading the store there would be exactly the off-thread read the
 * snapshot/handle split exists to prevent. Melee reads the same frozen value: cast is effectively
 * hit for a swing within reach, so unifying costs nothing and leaves ONE path rather than two with
 * the race half-present.
 *
 * {@code classDamageBonus} is the class-typed damage modifier pass this record's javadoc used to
 * PREDICT, now landed. It is the sum of the caster's equipped {@code +N <Class> Damage} gear whose
 * class matches the class of the weapon they hold, and {@code EffectApplier} adds it to BOTH direct
 * damage arms -- the {@code WeaponDamage} arm's stat and the literal {@code Damage} arm's authored
 * amount alike. Being a field here rather than a parameter is what the prediction was about: every
 * method that threads a caster already carries it, and the cast-time freeze that makes
 * {@code attackDamage} Folia-safe covers it for free.
 *
 * {@code enchantDamagePercent} is the damage-modifier enchant type, landed one pass later still. It
 * is the sum of the percentages granted by the damage enchants ACTIVE ON THE HELD WEAPON whose class
 * matches that weapon's own -- Sharpness on a sword, Power on a bow, Attunement on a staff -- and
 * {@code EffectApplier} multiplies BOTH damage arms' base by it before adding
 * {@code classDamageBonus}.
 *
 * <p><b>Percent on the base, flat bonus on top</b> -- but the rule and its 14.2-vs-14.95 worked
 * example now live in ONE place, {@link HitDamage}, rather than being restated here. This javadoc
 * carried a second copy of them until Stats Slice 3, alongside a third in {@code EffectApplier} and a
 * fourth phrasing in {@link AttackCharge}: four descriptions of a formula that was itself written
 * twice. Read {@link HitDamage#hitBase} for the ordering; these fields are its inputs.
 *
 * <p>It is a PERCENT and not a multiplier for the reason recorded on {@code CombatantSnapshot} and
 * {@code HealthState}: it rides an additive {@code Stat}, percentages compose by addition, and 0.0
 * stays the one absent-value convention. {@code DamageEnchants.multiplier} owns the
 * {@code 1 + pct/100} conversion, and {@link HitDamage} is its only caller.
 *
 * Two things it deliberately is NOT. It is not the weapon's inherent damage -- that stays in
 * ATTACK_DAMAGE (or in the literal), so the bonus adds on top rather than replacing, and the
 * emberblade's (deleted 2026-11) fireball can take +Melee without inheriting the swing's 8. And it is not gated on
 * whether the payload is a basic attack: the gate is the HELD WEAPON'S CLASS, which is what lets the
 * bonus reach a literal-damage weapon like {@code ember_staff} (deleted 2026-11) that reads no stat at all.
 */
public record Caster(UUID id, double attackDamage, double classDamageBonus,
                     double enchantDamagePercent, double chargeScale, double critMultiplier,
                     double payloadDamage, int triggerScore, int ownScore, String source,
                     boolean weaponHit,
                     java.util.List<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> behaviours, boolean countsAsHit) {

    /**
     * This cast marked as a WEAPON HIT: a weapon trigger, a basic melee swing, a shot.
     *
     * <h2>A FLAG, BECAUSE THE DAMAGE ARMS CANNOT TELL A WEAPON FROM A STONE</h2>
     *
     * <p>A stone-cast Active and a weapon trigger build this record from the same snapshot, through the
     * same {@code AbilityService.resolve} and the same {@code CastExecutor} build sites. Nothing else on
     * it says which one this was ({@link #source} names the ability but "nothing prices or gates on it").
     * So the gate is set where the paths still differ -- {@code CastExecutor}'s build sites, from
     * {@code CastResult.Success.weaponTrigger} and from {@code landBasicMelee} -- and read here.
     *
     * <p><b>WHAT IT GATES TODAY: a volley's later shots re-attach the weapon's behaviours</b> ({@code CastExecutor}'s
     * volley, {@code source.weaponHit()}). Until 2026-12-12 it was also the only way the LEVEL's damage bonus reached a
     * hit ({@code weaponLevelDamage}, seat ruling L1); Ben removed that bonus that day (<i>"I also want to remove the
     * damage bonus gained from player level."</i>), and the term and its field went with it. The flag stays: it was
     * never only the level's.
     *
     * <p><b>{@code false} from {@link #of}</b>, so every caller that does not know it is a weapon -- a
     * stone cast, a dev cast, a mob -- is not one by construction.
     */
    public Caster withWeaponHit() {
        return new Caster(id, attackDamage, classDamageBonus, enchantDamagePercent,
                chargeScale, critMultiplier, payloadDamage, triggerScore, ownScore, source, true, behaviours, countsAsHit);
    }

    /**
     * This cast's payload with its HEADLINE DAMAGE attached -- {@code DamagePayload.headlineDamage},
     * the same figure the tooltip prints.
     *
     * <p>It rides the record for the reason the javadoc above gives for {@code classDamageBonus} and
     * {@code chargeScale}: every method that threads a caster already carries it, so a status arm
     * buried five calls deep inside a burst can read it without a sixth parameter being threaded past
     * the untargeted effects that must never see it.
     *
     * <p><b>Frozen at cast time, like everything else here, and that is what makes it correct for a
     * projectile.</b> A staff's bolt flies for up to a hundred ticks; the scorch it applies on impact
     * is capped by what the staff hit for when it was FIRED, not by whatever the caster happens to be
     * holding a second later. Re-reading at impact would also be the cross-region read the
     * snapshot/handle split exists to prevent.
     *
     * <p>{@code 0.0} means the payload declares no direct damage. It is NOT a neutral value and must
     * not be read as "uncapped" -- see {@code DamagePayload.headlineDamage}.
     */
    public Caster withPayloadDamage(double payloadDamage) {
        return new Caster(id, attackDamage, classDamageBonus, enchantDamagePercent,
                chargeScale, critMultiplier, payloadDamage, triggerScore, ownScore, source, weaponHit, behaviours, countsAsHit);
    }

    /**
     * The GEAR SCORE of the weapon this cast was fired from, as a whole number where
     * {@link GearScore#BASELINE} scales nothing.
     *
     * <h2>IT SCALES THE AUTHORED LITERAL, WHICH IS THE ONE THING {@code attackDamage} CANNOT REACH</h2>
     *
     * <p>{@code WeaponAttackItems} already folds the score into the ATTACK_DAMAGE stat at mint, so the
     * {@code WeaponDamage} arm arrives pre-scaled. A {@code Damage} effect's {@code amount} is authored
     * in content and is not known until the effect fires, so no stat can have touched it. <b>This is
     * the only place a staff's bolt, an emerald's shot or a stone's burst can be scaled at all</b> --
     * the same argument the enchant percentage already makes one line away in {@code EffectApplier}.
     *
     * <p><b>It must therefore NEVER be applied on the {@code WeaponDamage} arm.</b> Both factors are
     * individually correct and each has its own passing test, so applying it twice makes a score-400
     * weapon deal SIXTEEN times rather than four, with nothing in the suite looking wrong.
     *
     * <h2>FROZEN AT CAST TIME, LIKE EVERY OTHER COMPONENT OF THIS RECORD</h2>
     *
     * <p>Read once, when the {@code Caster} is built, and never re-read. A projectile's {@code Caster}
     * is built at the muzzle and flies for up to a hundred ticks; it prices its impact off the weapon
     * that FIRED it, not off whatever is in hand when it lands -- which is the same freeze
     * {@code payloadDamage} above depends on, and for the same cross-region reason.
     *
     * <p><b>A volley re-prices its later shots, and that is NOT this field being live.</b>
     * {@code CastExecutor.volley} builds a WHOLE NEW {@code Caster} for each shot, so the re-read is a
     * property of that loop and is documented there. Two different facts, and conflating them would
     * make a projectile weapon read as violating a rule it obeys.
     *
     * <p>{@link GearScore#BASELINE} is the defined value for a caster with no scored weapon in hand --
     * a mob, an empty hand, an unstamped item. It is stated explicitly rather than left as {@code 0},
     * because {@code 0} is honest only to {@link GearScore#scaledDamage}, whose {@code clamp} floors it
     * back to the baseline. <b>Any other reader -- a tooltip, a log line, a dev command -- would get
     * {@code 0} and print it.</b>
     */
    public Caster withTriggerScore(int triggerScore) {
        return new Caster(id, attackDamage, classDamageBonus, enchantDamagePercent,
                chargeScale, critMultiplier, payloadDamage, triggerScore, ownScore, source, weaponHit, behaviours, countsAsHit);
    }

    /**
     * THE CASTER'S OWN GEAR SCORE (Update 6, 2026-12-20): the best-five figure ({@code GearScoreItems.averageOf} on the
     * server), read on his own thread at the cast and frozen here beside {@link #triggerScore}, for the same reason: a
     * hit that lands later (the Ember Step trail's tick) is priced by the cast that made it. Read only by a damage that
     * says {@code gear_score: own} ({@code EffectSpec.ScoredBy.OWN}); {@link GearScore#BASELINE} until a cast path sets it.
     */
    public Caster withOwnScore(int ownScore) {
        return new Caster(id, attackDamage, classDamageBonus, enchantDamagePercent,
                chargeScale, critMultiplier, payloadDamage, triggerScore, ownScore, source, weaponHit, behaviours, countsAsHit);
    }

    /**
     * WHICH ABILITY this cast is: its id, or {@code <weapon>/<input>} for a weapon trigger
     * ({@code WeaponLoader} names a trigger's ability that way). It exists for ONE reader, the
     * {@code PLAYERHIT} trace ({@link TracedHit}), and nothing prices or gates on it.
     *
     * <p>It rides the record for the reason {@code payloadDamage} does: a projectile's impact and an
     * area's pulse land long after the cast, and a {@code Caster} is all that reaches them.
     *
     * <p><b>Null from {@link #of}</b>, and only {@code CastExecutor}'s three build sites set it -- the
     * same three that set {@link #triggerScore}. A null prints as {@code -} in the trace, never as a
     * made-up id.
     */
    public Caster withSource(String source) {
        return new Caster(id, attackDamage, classDamageBonus, enchantDamagePercent,
                chargeScale, critMultiplier, payloadDamage, triggerScore, ownScore, source, weaponHit, behaviours, countsAsHit);
    }

    /**
     * Did this cast crit? DERIVED from the frozen multiplier rather than carried beside it, so the
     * two cannot disagree about one swing -- the same reason {@code MeleeHits.landedThisTick} derives
     * its answer from the window stamp instead of storing a second flag.
     *
     * <p>Strictly GREATER than {@link Crit#NO_CRIT}, not merely different from it. A crit whose bonus
     * resolved to 0 multiplies by exactly 1.0 and changed nothing, so it must not flash a particle or
     * colour a number -- there is no hit to celebrate. A negative bonus is refused by the same
     * comparison rather than by a second guard.
     */
    /**
     * THE TWO COMPONENTS THE BEHAVIOURAL ENCHANTS ADDED (the seat's B2 and B4, 2026-11-23).
     *
     * <p>{@code behaviours}: the ACTIVE behavioural enchants (level 1 or more, the active candidate of their slot) on the
     * WEAPON THAT MADE THIS CAST OR HIT, frozen when it was made: at a weapon trigger's commit, at a basic swing, at a
     * vanilla shot's release (its stamp). Never the weapon in hand when a slow body lands. EMPTY from {@link #of}, so a
     * stone cast, a dev cast and a mob carry none by construction.
     *
     * <p>{@code countsAsHit}: whether a damage this caster lands is a HIT that a behavioural enchant may count. TRUE from
     * {@link #of}; false on a damage-over-time tick ({@link #asNotAHit}) and on every SECONDARY damage
     * ({@link #asSecondary}), so a shockwave never feeds a shockwave and a crystal's shot never feeds anything.
     */
    public Caster {
        behaviours = behaviours == null ? java.util.List.of() : java.util.List.copyOf(behaviours);
    }

    /** The behaviours of the weapon that made this cast, frozen now (B2). */
    public Caster withBehaviours(java.util.List<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> behaviours) {
        return new Caster(id, attackDamage, classDamageBonus, enchantDamagePercent,
                chargeScale, critMultiplier, payloadDamage, triggerScore, ownScore, source, weaponHit,
                behaviours, countsAsHit);
    }

    /** The same caster, whose damage is NOT a hit (a damage-over-time tick). Its source and terms are unchanged. */
    /**
     * This caster at another charge scale: the bow engine's FORCE (the Ranger rework, T4, 2026-12-05). It is the same
     * {@code chargeScale} term of {@link HitDamage#dealt} that vanilla's shot force rides at {@code landVanillaShot}.
     */
    public Caster withChargeScale(double newChargeScale) {
        return new Caster(id, attackDamage, classDamageBonus, enchantDamagePercent,
                newChargeScale, critMultiplier, payloadDamage, triggerScore, ownScore, source, weaponHit,
                behaviours, countsAsHit);
    }

    public Caster asNotAHit() {
        return new Caster(id, attackDamage, classDamageBonus, enchantDamagePercent,
                chargeScale, critMultiplier, payloadDamage, triggerScore, ownScore, source, weaponHit,
                behaviours, false);
    }

    /**
     * SECONDARY DAMAGE (B4): the same caster and every damage term it carries, under its OWN source on the PLAYERHIT
     * line, never a hit, and carrying NO behaviours, so nothing it lands can trigger anything.
     */
    public Caster asSecondary(String source) {
        return new Caster(id, attackDamage, classDamageBonus, enchantDamagePercent,
                chargeScale, critMultiplier, payloadDamage, triggerScore, ownScore, source, weaponHit,
                java.util.List.of(), false);
    }

    public boolean crit() {
        return critMultiplier > Crit.NO_CRIT;
    }

    /**
     * Project a cast-time snapshot down to what an effect landing later is allowed to read, at
     * FULL charge -- every caller except the basic melee hit.
     *
     * <p>Exact, not approximate: execution confirms {@code AttackCharge.scale(1.0) == 1.0} in
     * binary floating point, so an ability, projectile or area routed through here deals precisely
     * what it dealt before the charge factor existed. Had that identity only been approximate, the
     * whole game's damage would have drifted by a rounding error the day this field landed.
     */
    public static Caster of(CombatantSnapshot snapshot) {
        return of(snapshot, AttackCharge.FULL_CHARGE);
    }

    /**
     * The basic melee entry point: the same projection, carrying how much of the swing was earned.
     *
     * <p>{@code chargeScale} is a MULTIPLIER whose neutral value is 1.0 -- the convention
     * {@code CombatantSnapshot.attackSpeed} uses, and deliberately NOT the 0.0-is-absent convention
     * the three summands above use. The asymmetry is the price of being multiplicative: 0.0 here
     * would mean "this hit lands nothing", which is a real value rather than an absent one, so
     * there is no safe absent encoding and every caller must state its charge.
     *
     * <p>It rides the record rather than travelling as a parameter for the same reason the other
     * three do: {@code EffectApplier} needs it at the damage arms, and threading a fifth argument
     * through every applier method would put it in reach of the untargeted effects that must never
     * scale by it.
     */
    public static Caster of(CombatantSnapshot snapshot, double chargeScale) {
        // triggerScore is BASELINE here, and it is NOT read off the snapshot -- deliberately.
        // A held item's score is a property of the ITEM, not of the combatant, and this snapshot is
        // shared with every mob in the game; a component meaningless for half its users acquires a
        // meaning by accident. Callers that know the weapon set it with withTriggerScore.
        // source is null for the same reason: only a cast path knows which ability it is running.
        // weaponHit is false for the same reason again: only a weapon path knows it is one, and it says so
        // with withWeaponHit.
        return new Caster(snapshot.id(), snapshot.attackDamage(), snapshot.classDamageBonus(),
                snapshot.enchantDamagePercent(), chargeScale, snapshot.critMultiplier(), 0.0,
                GearScore.BASELINE, GearScore.BASELINE, null, false, java.util.List.of(), true);
    }
}
