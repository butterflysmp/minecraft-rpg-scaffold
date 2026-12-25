package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.combat.QuiverSize;

import java.util.OptionalInt;

/**
 * HOW THE PLAYER'S QUIVER REFILLS ITSELF, one tick at a time (u8/e-bow-refill). BEN, 2026-12-23: <i>"Bows no longer reload."
 * "The quiver refills itself: 2 arrows a second." "Deft Hands on a bow: +1/2/3 arrows a second." "The quiver does not
 * refill while I am drawing a bow." "The quiver never holds more than its size."</i>
 *
 * <h2>THE QUANTITY: a refill rate in whole ARROWS A SECOND</h2>
 *
 * <p>Base 2 ({@link QuiverSize#PLAYER_REFILL_PER_SECOND}), and Deft Hands on the bow in his main hand adds 1, 2 or 3, so
 * the rates a player can have are 2, 3, 4 and 5. WHOLE NUMBERS ONLY: each tick a credit grows by the rate, and each
 * {@link #CREDIT_PER_ARROW} of it is one arrow. A second is 20 ticks, so a rate of r gives r arrows a second, ONE AT A TIME
 * and as evenly as ticks allow (SEAT PLACEHOLDER 2026-12-23), and there is no {@code double} and nothing to round.
 *
 * <p>The ticks of the first second an arrow arrives on, counting from a credit of 0. EXECUTED
 * ({@code QuiverRefillTest.theTickPatternOfEachRate}); every later second is the same:
 * <pre>
 *   2 a second   10, 20
 *   3 a second   7, 14, 20
 *   4 a second   5, 10, 15, 20
 *   5 a second   4, 8, 12, 16, 20
 * </pre>
 *
 * <h2>THE ORDER OF THE RULES</h2>
 * <ol>
 *   <li><b>His capacity is not ready</b> (empty): nothing at all. See {@link PlayerQuiver}'s header for the hazard.</li>
 *   <li><b>More than it holds</b>: the extra arrows are removed, drawing or not. They are gone.</li>
 *   <li><b>Full</b>: the credit is 0 and stays 0, so nothing is banked and the first arrow after a shot from a full quiver
 *       comes one whole interval later (SEAT PLACEHOLDER 2026-12-23).</li>
 *   <li><b>Drawing a bow</b>: nothing is added. The credit he had is KEPT (SEAT PLACEHOLDER 2026-12-23).</li>
 *   <li>Otherwise the credit grows, and at {@link #CREDIT_PER_ARROW} it becomes one arrow.</li>
 * </ol>
 */
public final class QuiverRefill {

    private QuiverRefill() {}

    /** One arrow's worth of credit: the ticks in a second, so a rate in arrows a second is the credit a tick adds. */
    public static final int CREDIT_PER_ARROW = 20;

    /** What one tick did, for the log line and the redraw. */
    public enum Change { NONE, GAINED, CLAMPED }

    /**
     * One tick's result. (A {@code record} is a small immutable class: Java writes its constructor and getters.)
     *
     * @param count  the arrows after the tick
     * @param credit the credit after the tick, 0 to {@link #CREDIT_PER_ARROW} - 1
     */
    public record Step(int count, int credit, Change change) {}

    /** His rate: the base, plus what Deft Hands on the bow in his main hand adds (0 for anything else). */
    public static int rate(int heldBowBonus) {
        return QuiverSize.PLAYER_REFILL_PER_SECOND + Math.max(0, heldBowBonus);
    }

    /**
     * ONE TICK, decided from plain values.
     *
     * @param capacity what his quiver holds, or empty while that is NOT READY (no reconcile pass since his last register)
     * @param drawing  he is drawing one of our bows this tick
     * @param rate     arrows a second, 1 to {@link #CREDIT_PER_ARROW} (one arrow a tick is the fastest one at a time can be)
     */
    public static Step tick(int count, int credit, OptionalInt capacity, boolean drawing, int rate) {
        if (rate < 1 || rate > CREDIT_PER_ARROW) {
            throw new IllegalArgumentException("a refill rate must be 1 to " + CREDIT_PER_ARROW + " arrows a second, got: " + rate);
        }
        if (capacity.isEmpty()) return new Step(count, credit, Change.NONE);
        int most = capacity.getAsInt();
        if (count > most) return new Step(most, 0, Change.CLAMPED);
        if (count == most) return new Step(count, 0, Change.NONE);
        if (drawing) return new Step(count, credit, Change.NONE);
        int grown = credit + rate;
        if (grown < CREDIT_PER_ARROW) return new Step(count, grown, Change.NONE);
        int after = count + 1;
        return new Step(after, after == most ? 0 : grown - CREDIT_PER_ARROW, Change.GAINED);
    }
}
