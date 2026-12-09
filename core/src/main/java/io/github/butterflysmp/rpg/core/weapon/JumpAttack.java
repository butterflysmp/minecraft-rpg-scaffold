package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;

import java.util.Optional;

/**
 * WHEN A MELEE HIT CASTS THE JUMP ATTACK (the seat's JA2 and JA3, 2026-12-08), pure.
 *
 * <p>BEN, 2026-12-08: <i>"instead of casting Melee weapon abilities like the mage, Melee weapon abilities are cast like a
 * Vanilla minecraft crit. With a jump attack slamming down."</i>
 *
 * <p><b>THE VERDICT IS VANILLA'S, AND IT ARRIVES AS A BOOLEAN.</b> READ ({@code docs/accounts/strength-reads.md}, JA2):
 * {@code EntityDamageByEntityEvent.isCritical()} is {@code DamageSource.isCritical()}, which {@code Player.attack} sets
 * only when the charge scale is above 0.9, {@code canCriticalAttack} holds and Paper's {@code disablePlayerCrits} is off.
 * The rider passes that bit in; nothing here re-derives a crit.
 *
 * <p><b>THE CAST REPLACES THE HIT'S PAYLOAD (JA3)</b>: with the verdict, a {@code jump_attack} trigger, and enough in the
 * purse, the outcome is {@link Outcome.Cast} and the caller lands that trigger's on_hit INSTEAD of the left click's, the
 * cost spent once here. Without enough: {@link Outcome.Refused}, nothing spent, the plain hit lands (no message to him:
 * the caller logs a line, and only that). Anything else: {@link Outcome.Plain}, untouched.
 */
public final class JumpAttack {

    private JumpAttack() {}

    /** His Strength, read and spent by the caller's pool. The spend is all-or-nothing, as {@code tryConsume} is. */
    public interface Purse {
        double current();

        boolean trySpend(double amount);
    }

    /** What one melee hit does. */
    public sealed interface Outcome {
        /** The jump attack casts: land {@code trigger}'s on_hit in place of the left click's. */
        record Cast(AbilityDefinition trigger, double cost, double before, double after) implements Outcome {}

        /** A critical hit on a weapon with a jump attack, short of Strength: the plain hit, nothing spent. */
        record Refused(double needed, double had) implements Outcome {}

        /** Not critical, or no jump attack on this weapon: the plain hit, nothing asked. */
        record Plain() implements Outcome {}
    }

    /**
     * @param critical vanilla's verdict on this hit ({@code EntityDamageByEntityEvent.isCritical()})
     * @param jump     the held weapon's {@code jump_attack} trigger, if it has one
     * @param purse    his Strength
     */
    public static Outcome decide(boolean critical, Optional<TriggerBinding> jump, Purse purse) {
        if (!critical || jump.isEmpty()) return new Outcome.Plain();
        AbilityDefinition trigger = jump.get().ability();
        ResourceCost cost = trigger.cost();
        double amount = cost == null ? 0 : cost.amount();
        double before = purse.current();
        if (!purse.trySpend(amount)) return new Outcome.Refused(amount, before);
        return new Outcome.Cast(trigger, amount, before, purse.current());
    }

    /**
     * One line per cast (JA6), by named fields:
     * {@code JUMPATTACK cast player=<p> weapon=<w> ability=<name> cost=<c> before=<b> after=<a> victim=<uuid> tick=<t>}.
     */
    public static String castLine(String player, String weapon, Outcome.Cast cast, String victim, long tick) {
        return "JUMPATTACK cast player=" + player + " weapon=" + weapon + " ability=" + cast.trigger().displayName()
                + " cost=" + MeleeStrength.fmt(cast.cost()) + " before=" + MeleeStrength.fmt(cast.before())
                + " after=" + MeleeStrength.fmt(cast.after()) + " victim=" + victim + " tick=" + tick;
    }

    /**
     * One line per critical hit refused for Strength (JA6):
     * {@code JUMPATTACK refused player=<p> weapon=<w> needed=<n> had=<h> tick=<t>}.
     */
    public static String refusedLine(String player, String weapon, Outcome.Refused refused, long tick) {
        return "JUMPATTACK refused player=" + player + " weapon=" + weapon + " needed=" + MeleeStrength.fmt(refused.needed())
                + " had=" + MeleeStrength.fmt(refused.had()) + " tick=" + tick;
    }
}
