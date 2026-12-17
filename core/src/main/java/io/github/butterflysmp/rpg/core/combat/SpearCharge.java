package io.github.butterflysmp.rpg.core.combat;

import java.util.Locale;
import java.util.UUID;

/**
 * A SPEAR'S TWO ATTACKS IN OUR DAMAGE (the seat's brief of 2026-12-14, K1 to K5; Ben, 2026-12-14: "3. On scaled by
 * speed"; the seat's rulings of 2026-12-14 on #552's two STOPs, C1 to C8). Pure: plain values in, plain values out. The
 * paper rider reads the values on the server and hands them here.
 *
 * <h2>WHICH ATTACK IT IS (K4)</h2>
 * Vanilla's own test, READ in {@code Player.stabAttack} (26.3 build 273, offsets 79 to 94): the attacker is USING AN
 * ITEM, and the hand he uses is the hit's hand. Then the hit is a charge, and vanilla skips the attack bar's scale; else
 * it is a jab. {@link #kind} is that test, over the two booleans the API reads ({@code hasActiveItem()} is
 * {@code isUsingItem()}, {@code getActiveItemHand()} is {@code getUsedItemHand()}: READ, {@code CraftLivingEntity}).
 *
 * <h2>THE NUMBER (K2, C4)</h2>
 * A jab is a sword's swing: the full-bar hit times {@link AttackCharge#scale} of the bar, untouched here. A charge is the
 * full-bar hit times {@link #factor}: closing speed over the REFERENCE, never more than the CAP. The bar is IGNORED for a
 * charge, as vanilla ignores it. OUR CRIT APPLIES to both, exactly as to a sword's swing (the seat's RULING 1,
 * 2026-12-14: "no crit" was the seat's error and is withdrawn). It is not decided here: it is the snapshot's, after this
 * ({@link HitDamage#dealt}), on the seam a sword's swing shares.
 *
 * <h2>THE CLOSING SPEED (K3, the seat's RULING 2 and C3)</h2>
 * Vanilla's own figure, recovered from the amount vanilla computed for the landing, never a second measurement of ours.
 * READ, {@code KineticWeapon.damageEntities} offsets 66 to 73 and 354 to 370: {@code amount = (float) base +
 * floor(relative x multiplier)}, where {@code base} is the attacker's BASE attack damage
 * ({@code getAttributeBaseValue(ATTACK_DAMAGE)}) and {@code multiplier} the tier's {@code damage_multiplier}. So
 * {@code floor(amount - base)} is the step vanilla floored to, and the closing speed lies in
 * {@code [step / multiplier, (step + 1) / multiplier)}. {@link #closingSpeed} returns THE MIDDLE OF THAT STEP (the seat's
 * ruling, 2026-12-14; #552's call was the lower edge), raised to vanilla's own damage threshold
 * ({@code min_relative_speed}, which the landing proves was met) where the middle lies under it. The coarseness is one
 * step, {@code 1 / multiplier} blocks a second (iron 1.053, netherite 0.833, wooden and golden 1.429: EXECUTED), so the
 * middle is off by at most half of one.
 *
 * <h2>WHEN THE AMOUNT IS READ (C1, C2)</h2>
 * Only for a CHARGE, and only on a victim that is NOT a multi-part body ({@link #readsAmount}). A dragon's part scales the
 * amount before the damage event ({@code amount / 4 + min(amount, 1)}, READ, {@code EnderDragon.hurt};
 * {@code FightDragonSourceTest}), so on such a body the amount says nothing about the speed: {@link #price} gives the
 * factor 1.0, one full-bar jab, and never looks at the amount (the seat's ruling, 2026-12-14).
 */
public final class SpearCharge {

    private SpearCharge() {}

    /** A jab (the left click) or a charge's landing (held right click). */
    public enum Kind { JAB, CHARGE }

    /** C2 (the seat's ruling, 2026-12-14): a charge landing on a part of a multi-part body is worth one full-bar jab. */
    public static final double MULTI_PART_FACTOR = 1.0;

    /**
     * The two world-wide numbers, authored once in {@code content/world_damage.yml} ({@code spear_charge:}). Both are SEAT
     * PLACEHOLDERS 2026-12-14, OPEN FOR BEN: reference 6.0 blocks a second, cap 3.0.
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
     * What one charge landing is worth: the factor on the full-bar jab, and the closing speed it came from.
     *
     * @param multiPart    the victim is a multi-part body, so the amount was never read (C2)
     * @param closingSpeed the recovered speed, blocks a second; {@code NaN} when it was not read
     * @param factor       the multiplier on the spear's full-bar jab, before our crit
     */
    public record Priced(boolean multiPart, double closingSpeed, double factor) {}

    /**
     * K4: vanilla's own test. {@code usingItem} is the attacker's {@code isUsingItem()}; {@code usedHandIsHitHand} is
     * whether the hand he is using is the hand the hit is made with (the main hand, for a spear of ours).
     */
    public static Kind kind(boolean usingItem, boolean usedHandIsHitHand) {
        return usingItem && usedHandIsHitHand ? Kind.CHARGE : Kind.JAB;
    }

    /**
     * C1: may the damage event's amount be read for this hit? Only a CHARGE's landing, and only on a body that is NOT a
     * multi-part one. A jab (and so every sword's swing, which is never a charge) never reaches the read.
     */
    public static boolean readsAmount(Kind kind, boolean multiPartVictim) {
        return kind == Kind.CHARGE && !multiPartVictim;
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

    /** K5: the amount, from (jab or charge, the bar, the closing speed, the spear's full-bar jab), before our crit. */
    public static double amount(Kind kind, double barCharge, double closingSpeed, double fullBarJab, Rule rule) {
        return fullBarJab * scale(kind, barCharge, closingSpeed, rule);
    }

    /**
     * K3 and C3: the closing speed vanilla computed for a charge's landing, recovered from its amount as the MIDDLE of
     * the step it floored to (see the class javadoc).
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
        return Math.max(minRelativeSpeed, (step + 0.5) / damageMultiplier);
    }

    /**
     * C1 to C4: what a charge's landing is worth. On a multi-part body the factor is {@link #MULTI_PART_FACTOR} and
     * {@code vanillaAmount} is IGNORED (the rider does not read it there, and hands {@code NaN}); otherwise the speed is
     * recovered from it and priced by the rule.
     */
    public static Priced price(boolean multiPartVictim, double vanillaAmount, double attackBase, double damageMultiplier,
                               double minRelativeSpeed, Rule rule) {
        if (multiPartVictim) return new Priced(true, Double.NaN, MULTI_PART_FACTOR);
        double speed = closingSpeed(vanillaAmount, attackBase, damageMultiplier, minRelativeSpeed);
        return new Priced(false, speed, factor(speed, rule));
    }

    /**
     * The trace line of a charge's landing (C5): it names the hit a charge, with the recovered speed and the factor.
     * Vanilla's amount is NOT on it: it is never a damage figure, and never logged as one (C1). Under the trace switch only.
     */
    public static String chargeLine(UUID attacker, UUID victim, String weaponId, Priced priced) {
        String speed = priced.multiPart() ? "unread part=multi" : String.format(Locale.ROOT, "%.3f", priced.closingSpeed());
        return String.format(Locale.ROOT, "SPEARHIT kind=charge attacker=%s victim=%s weapon=%s speed=%s factor=%.3f",
                attacker, victim, weaponId, speed, priced.factor());
    }
}
