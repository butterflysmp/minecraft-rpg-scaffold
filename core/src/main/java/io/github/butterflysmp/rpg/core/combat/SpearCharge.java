package io.github.butterflysmp.rpg.core.combat;

import java.util.Locale;
import java.util.UUID;

/**
 * A SPEAR'S TWO ATTACKS IN OUR DAMAGE (the seat's brief of 2026-12-14, K1 to K5; Ben, 2026-12-14: "3. On scaled by
 * speed"). Pure: plain values in, plain values out. The paper rider reads the values on the server and hands them here.
 *
 * <h2>WHICH ATTACK IT IS (K4)</h2>
 * Vanilla's own test, READ in {@code Player.stabAttack} (26.3 build 273, offsets 79 to 94): the attacker is USING AN
 * ITEM, and the hand he uses is the hit's hand. Then the hit is a charge, and vanilla skips the attack bar's scale; else
 * it is a jab. {@link #kind} is that test, over the two booleans the API reads ({@code hasActiveItem()} is
 * {@code isUsingItem()}, {@code getActiveItemHand()} is {@code getUsedItemHand()}: READ, {@code CraftLivingEntity}).
 *
 * <h2>THE NUMBER (K2)</h2>
 * A jab is a sword's swing: the full-bar hit times {@link AttackCharge#scale} of the bar, untouched here. A charge is the
 * full-bar hit times {@link #factor}: closing speed over the REFERENCE, never more than the CAP. The bar is IGNORED for a
 * charge, as vanilla ignores it. The crit is not decided here: it is the snapshot's, after this ({@link HitDamage#dealt}).
 *
 * <h2>THE CLOSING SPEED (K3)</h2>
 * Vanilla's own figure, recovered from the amount vanilla computed for the landing, never a second measurement of ours.
 * READ, {@code KineticWeapon.damageEntities} offsets 354 to 370: {@code amount = (float) base + floor(relative x
 * multiplier)}, where {@code base} is the attacker's BASE attack damage and {@code multiplier} the tier's
 * {@code damage_multiplier}. So {@code floor(amount - base)} is the step vanilla floored to, and the closing speed lies in
 * {@code [step / multiplier, (step + 1) / multiplier)}. {@link #closingSpeed} returns the LOWER edge, raised to vanilla's
 * own damage threshold ({@code min_relative_speed}, which the landing proves was met): the least speed vanilla's figure
 * proves, never more. <b>CC'S CALL</b>; the alternative is the bucket's midpoint. The coarseness is one bucket,
 * {@code 1 / multiplier} blocks a second (iron 1.053, netherite 0.833, wooden and golden 1.429: EXECUTED).
 *
 * <h2>WHAT IS WIRED, 2026-12-14</h2>
 * Only {@link #kind}: the paper rider tells a charge from a jab with it. <b>{@link #factor}, {@link #scale},
 * {@link #amount}, {@link #closingSpeed} and {@link #chargeLine} are built and executed here, and NOT WIRED: K3 is
 * STOPPED</b>, because reading the amount breaks the seat's standing rule that the melee rider never reads vanilla's amount
 * ({@code FightDragonSourceTest}: a dragon part scales it before the event), and vanilla's own read
 * ({@code Entity.getKnownSpeed}) is not in the API. Until the seat rules, a charge's landing deals nothing of ours.
 */
public final class SpearCharge {

    private SpearCharge() {}

    /** A jab (the left click) or a charge's landing (held right click). */
    public enum Kind { JAB, CHARGE }

    /**
     * The two world-wide numbers, to be authored once beside the others in {@code content/world_damage.yml} when K3 is
     * ruled (not authored yet: a loaded rule nothing reads would log a false "Loaded" line). Both are SEAT PLACEHOLDERS
     * 2026-12-14, OPEN FOR BEN: reference 6.0 blocks a second, cap 3.0.
     *
     * @param referenceSpeed the closing speed, in blocks a second, at which a charge deals one full-bar jab
     * @param cap            the most jabs one charge landing is worth
     */
    public record Rule(double referenceSpeed, double cap) {
        public Rule {
            if (!(referenceSpeed > 0.0) || !Double.isFinite(referenceSpeed)) {
                throw new IllegalArgumentException("spear charge reference speed must be a finite number above 0, got: "
                        + referenceSpeed);
            }
            if (!(cap > 0.0) || !Double.isFinite(cap)) {
                throw new IllegalArgumentException("spear charge cap must be a finite number above 0, got: " + cap);
            }
        }
    }

    /**
     * K4: vanilla's own test. {@code usingItem} is the attacker's {@code isUsingItem()}; {@code usedHandIsHitHand} is
     * whether the hand he is using is the hand the hit is made with (the main hand, for a spear of ours).
     */
    public static Kind kind(boolean usingItem, boolean usedHandIsHitHand) {
        return usingItem && usedHandIsHitHand ? Kind.CHARGE : Kind.JAB;
    }

    /** K2: closing speed over the reference, never more than the cap. A negative speed is no speed. */
    public static double factor(double closingSpeed, Rule rule) {
        return Math.min(Math.max(0.0, closingSpeed) / rule.referenceSpeed(), rule.cap());
    }

    /**
     * The multiplier on the full-bar hit: a jab's is the bar's ({@link AttackCharge#scale}), a charge's is
     * {@link #factor}, whatever the bar reads.
     */
    public static double scale(Kind kind, double barCharge, double closingSpeed, Rule rule) {
        return switch (kind) {
            case JAB -> AttackCharge.scale(barCharge);
            case CHARGE -> factor(closingSpeed, rule);
        };
    }

    /** K5: the amount, from (jab or charge, the bar, the closing speed, the spear's full-bar jab). No crit. */
    public static double amount(Kind kind, double barCharge, double closingSpeed, double fullBarJab, Rule rule) {
        return fullBarJab * scale(kind, barCharge, closingSpeed, rule);
    }

    /**
     * K3: the closing speed vanilla computed for a charge's landing, recovered from its amount (see the class javadoc).
     *
     * @param vanillaAmount     the amount vanilla handed the damage event, before anything of ours touched it
     * @param attackBase        the attacker's BASE attack damage, which vanilla added
     * @param damageMultiplier  the spear's {@code kinetic_weapon.damage_multiplier}, as vanilla's float
     * @param minRelativeSpeed  the spear's {@code damage_conditions.min_relative_speed}, as vanilla's float
     */
    public static double closingSpeed(double vanillaAmount, double attackBase, double damageMultiplier,
                                      double minRelativeSpeed) {
        double step = Math.floor(vanillaAmount - attackBase);
        if (!(step > 0.0)) step = 0.0;   // NaN and negatives are no step
        return Math.max(minRelativeSpeed, step / damageMultiplier);
    }

    /** The trace line of a charge's landing (K5): it names the hit a charge. Under the trace switch only. */
    public static String chargeLine(UUID attacker, UUID victim, String weaponId, double vanillaAmount,
                                    double closingSpeed, double factor) {
        return String.format(Locale.ROOT, "SPEARHIT kind=charge attacker=%s victim=%s weapon=%s vanilla=%.2f"
                + " speed=%.3f factor=%.3f", attacker, victim, weaponId, vanillaAmount, closingSpeed, factor);
    }
}
