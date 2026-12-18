package io.github.butterflysmp.rpg.core.fight;

import java.math.BigDecimal;
import java.math.BigInteger;

/**
 * A FRACTION HELD EXACTLY, as the rational of the decimal it was written as (the seat's brief W1, 2026-12-18: "THE
 * COMPARISON IS EXACT"). {@code 0.25} is held as 1/4, and "{@code alive} is at or below this fraction of {@code size}"
 * is the integer comparison {@code alive x denominator <= numerator x size}, so no double rounding can move a group's
 * release by one body. {@code WaveSettingsTest} executes the whole grid for Ben's 0.25.
 *
 * <p>The decimal is the shortest one that reads back as the double ({@link BigDecimal#valueOf(double)}, which is
 * {@link Double#toString}): what a YAML file says, {@code 0.25}, is what is held.
 *
 * @param numerator   at least 0
 * @param denominator at least 1, a power of ten divided by the common factor, at most 10^9
 */
public record DecimalFraction(long numerator, long denominator) {

    /** The most decimal places a fraction may have, so every product below fits a {@code long}. */
    public static final int MAX_DECIMAL_PLACES = 9;

    /** How many decimal places {@code value} has when written as its shortest decimal. */
    public static int decimalPlaces(double value) {
        return Math.max(0, BigDecimal.valueOf(value).stripTrailingZeros().scale());
    }

    /** The exact rational of {@code value}'s decimal, in lowest terms. {@code value} is finite, 0 or more. */
    public static DecimalFraction ofDecimal(double value) {
        if (!(value >= 0.0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException("a decimal fraction must be finite and >= 0: " + value);
        }
        int places = decimalPlaces(value);
        if (places > MAX_DECIMAL_PLACES) {
            throw new IllegalArgumentException("a decimal fraction may have at most " + MAX_DECIMAL_PLACES
                    + " decimal places: " + value);
        }
        BigInteger num = BigDecimal.valueOf(value).setScale(places).unscaledValue();
        BigInteger den = BigInteger.TEN.pow(places);
        BigInteger gcd = num.gcd(den);
        if (gcd.signum() == 0) gcd = BigInteger.ONE;
        return new DecimalFraction(num.divide(gcd).longValueExact(), den.divide(gcd).longValueExact());
    }

    /** Whether {@code alive} is at or below this fraction of {@code size}: {@code alive x den <= num x size}. */
    public boolean atOrBelow(long alive, long size) {
        return Math.multiplyExact(alive, denominator) <= Math.multiplyExact(numerator, size);
    }
}
