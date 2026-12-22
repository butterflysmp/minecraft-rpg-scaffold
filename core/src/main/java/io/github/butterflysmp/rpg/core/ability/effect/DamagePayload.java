package io.github.butterflysmp.rpg.core.ability.effect;

import java.util.List;
import java.util.Optional;

/**
 * What a trigger's on_hit payload actually DEALS, and -- the load-bearing part -- where the number
 * comes from.
 *
 * This lives here, next to {@link EffectSpec}, rather than in the lore package where it started,
 * because TWO systems now key off the same distinction and they must never disagree about the same
 * weapon:
 *
 *  - the TOOLTIP renders a basic attack as a stat block (class-labelled damage + attack speed) and
 *    an ability as an ability block (name, prose, element-labelled damage, cadence);
 *  - the COOLDOWN scales a basic attack by the caster's attack-speed stat and leaves an ability's
 *    declared cadence alone.
 *
 * A weapon that rendered as an ability but swung like a basic attack would be exactly the kind of
 * quiet divergence this codebase keeps writing comments about, so the rule is written ONCE, here,
 * and both callers ask it. {@code core.weapon} already depends on this package, and putting it here
 * (rather than in {@code core.weapon}) keeps {@code core.ability} from having to import the weapon
 * package to make a decision about cooldowns -- which would invert the existing direction, since
 * {@code WeaponService} imports {@code AbilityService}.
 */
public final class DamagePayload {

    private DamagePayload() {}

    /**
     * Where a trigger's damage number comes from. This is the line between a BASIC ATTACK and an
     * ABILITY, modelled rather than guessed at from the input name.
     *
     * {@code WEAPON_STAT} means the effect reads the wielder's ATTACK_DAMAGE stat (which the weapon
     * contributes) -- a plain swing. {@code ABILITY_LITERAL} means the effect carries its own
     * authored amount and reads no stat at all.
     *
     * <p><b>The label a tooltip picks from this is IDENTITY, not a claim about which modifiers
     * apply.</b> A basic attack carries the CLASS label because its number IS the class's damage
     * stat; an ability literal carries the ELEMENT label because the element is that ability's
     * identity and its number is an authored base. This javadoc used to justify the split
     * differently -- "no class-typed modifier can ever touch a literal" -- and as of the
     * class-typed-modifier pass that is FALSE: the class damage bonus is added to every direct
     * damage effect, literal and basic-attack alike, gated on the held weapon's class. The labels did
     * not change; the reason did, and the old reason was left standing long enough to be worth naming
     * here so it is not re-derived.
     *
     * <p>What still follows from the distinction is the COOLDOWN: attack speed scales a
     * {@code WEAPON_STAT} trigger's cadence and leaves an {@code ABILITY_LITERAL}'s declared cadence
     * alone, because an ability's cooldown is its balance, not a swing rate. Per-effect modifier
     * applicability and the resolved, gear-boosted number are holder-context, deferred to the
     * stat-screen pass; the static weapon tooltip shows the base.
     */
    public enum DamageSource { WEAPON_STAT, ABILITY_LITERAL }

    /** A trigger's headline damage: how much, of what element, and where the number came from. */
    public record TriggerDamage(double amount, String element, DamageSource source) {}

    /**
     * The damage a trigger deals, from static content: the FIRST damage-bearing effect found,
     * recursing into a Burst/Area's inner effects. A {@code WeaponDamage} reads the weapon's declared
     * {@code attackDamage}; a literal {@code Damage} uses its own amount. Empty when the trigger deals
     * no direct damage (a pure heal/status, or a cosmetic-only payload).
     */
    public static Optional<TriggerDamage> of(List<? extends EffectSpec> onHit, double weaponAttackDamage) {
        return firstDamage(onHit, weaponAttackDamage);
    }

    /**
     * The same headline number as {@link #of}, flattened to a double, or {@code 0.0} when the payload
     * deals no direct damage.
     *
     * <p>This is what a status carried by the payload uses as its CAP -- the number the tooltip
     * prints, so what a scorched target's burn is limited to is the same figure the player read off
     * the weapon. Zero means UNDECLARED, and the adapter must substitute a conservative constant
     * rather than treating it as "no cap": for a percent-of-max-health effect, absent is not
     * unlimited, it is a missing brake.
     */
    public static double headlineDamage(List<? extends EffectSpec> onHit, double weaponAttackDamage) {
        return of(onHit, weaponAttackDamage).map(TriggerDamage::amount).orElse(0.0);
    }

    /**
     * True when this payload READS the attack-damage stat -- a basic attack rather than an ability
     * literal.
     *
     * FIRST-WINS, not contains-anywhere, and the difference is deliberate. For
     * {@code [Damage(5), WeaponDamage]} a "contains" rule would call this a basic attack while the
     * tooltip renders an ability block, and the two systems would disagree about one weapon. This
     * asks the same question the tooltip asks, so they cannot. No shipped content has a mixed
     * payload; this is about which rule is written down for the one that eventually does.
     *
     * The attack-damage figure is irrelevant to the question, so it passes 0 rather than making
     * every caller supply a number it does not need.
     */
    public static boolean isBasicAttack(List<EffectSpec> onHit) {
        return of(onHit, 0.0)
                .map(damage -> damage.source() == DamageSource.WEAPON_STAT)
                .orElse(false);
    }

    private static Optional<TriggerDamage> firstDamage(List<? extends EffectSpec> effects,
                                                       double weaponAttackDamage) {
        for (EffectSpec effect : effects) {
            Optional<TriggerDamage> damage = damageOf(effect, weaponAttackDamage);
            if (damage.isPresent()) return damage;
        }
        return Optional.empty();
    }

    /** The direct damage a single effect contributes, if any. Exhaustive over the sealed EffectSpec. */
    private static Optional<TriggerDamage> damageOf(EffectSpec effect, double weaponAttackDamage) {
        return switch (effect) {
            case EffectSpec.WeaponDamage w ->
                    // FR2: the authored multiplier is part of what this trigger deals (Fracture's 66 on a 44 club).
                    Optional.of(new TriggerDamage(weaponAttackDamage * w.multiplier(), w.element(), DamageSource.WEAPON_STAT));
            case EffectSpec.Damage d ->
                    Optional.of(new TriggerDamage(d.amount(), d.element(), DamageSource.ABILITY_LITERAL));
            case EffectSpec.Burst b        -> firstDamage(b.effects(), weaponAttackDamage);
            case EffectSpec.Area a         -> firstDamage(a.effects(), weaponAttackDamage);
            case EffectSpec.Trail t        -> firstDamage(t.effects(), weaponAttackDamage);   // Update 6: as an area's
            case EffectSpec.Purify p       -> Optional.empty();   // Update 6: it heals, and deals nothing
            // Its authored damage is the zero-distance figure, as a burst's nested damage is; none authored, none.
            case EffectSpec.Implosion i    -> i.damage() == null ? Optional.empty() : damageOf(i.damage(), weaponAttackDamage);
            case EffectSpec.Heal h         -> Optional.empty();
            case EffectSpec.Knockback k    -> Optional.empty();
            case EffectSpec.Status s       -> Optional.empty();
            case EffectSpec.Visual v       -> Optional.empty();
            case EffectSpec.ThrowEmbers t  -> Optional.empty();
            case EffectSpec.AmmoImpact a   -> Optional.empty();   // S6: an ammunition's effect deals no damage itself
            case EffectSpec.ShotPull p     -> Optional.empty();   // R1: the Whisper's pull deals none (Ben: "Pull only")
            // Time Bomb (update 7): its amount is unknown until the decoy ends, and it rides no trigger.
            case EffectSpec.RecordedDamage r -> Optional.empty();
        };
    }
}
