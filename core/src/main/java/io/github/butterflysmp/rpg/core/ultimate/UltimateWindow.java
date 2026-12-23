package io.github.butterflysmp.rpg.core.ultimate;

import java.util.Locale;

/**
 * ONE PLAYER'S TIMED WINDOW, THE WHOLE STATE MACHINE (the seat's build brief, Solar Divergence part 2, W2, 2026-12-15).
 * Pure: a record, and every event returns the next state. Per player, in memory, never saved ({@link UltimateWindows}).
 *
 * <p>Ben: <i>"The actual ability has a 10 second duration. Casting it starts the timer and takes control of the ability
 * stone right and left click casts. ... The player can use this attack up to three times during the duration. Using all
 * three attacks before the end of the duration causes the timer to end early."</i>
 *
 * <p><b>WHERE HE IS</b> ({@link Phase}): on the GROUND; AIRBORNE from a launch ({@link #firedThisLaunch} says whether this
 * launch has fired); or an ATTACK under way (fired, not yet landed from its crash).
 *
 * <p><b>A CHARGE IS SPENT WHEN A FIREBALL IS FIRED</b>, never by a launch.
 *
 * <p><b>IT ENDS</b> ({@link End}):
 * <ul>
 *   <li>at {@code durationTicks}, if no attack is under way; otherwise when that attack ends (R3: it finishes);</li>
 *   <li>at once when the last charge's attack ends;</li>
 *   <li>on an exit: death, quit, or the plugin's disable.</li>
 * </ul>
 * An ended window takes no more events: each returns it unchanged.
 *
 * <p>A record: an immutable value whose fields are fixed at construction.
 */
public record UltimateWindow(int durationTicks, int charges, int elapsed, int chargesLeft, Phase phase,
                             boolean firedThisLaunch, End end) {

    /** Where he is in the window. */
    public enum Phase { GROUND, AIRBORNE, ATTACK }

    /** Why it ended. DURATION and CHARGES_SPENT are the machine's own; the rest are exits. */
    public enum End {
        DURATION, CHARGES_SPENT, DEATH, QUIT, DISABLED;

        /** The token a trace line prints. */
        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** How an attack ended: its crash landed, or its bound ran out first (both wired by the next brief). */
    public enum AttackEnd { CRASH_LANDED, BOUND }

    public UltimateWindow {
        if (durationTicks <= 0) throw new IllegalArgumentException("a window needs a duration above 0, was " + durationTicks);
        if (charges <= 0) throw new IllegalArgumentException("a window needs charges above 0, was " + charges);
    }

    /** The cast: open, on the ground, every charge, a full clock. */
    public static UltimateWindow open(int durationTicks, int charges) {
        return new UltimateWindow(durationTicks, charges, 0, charges, Phase.GROUND, false, null);
    }

    public boolean ended() {
        return end != null;
    }

    /** Ticks left on the clock, never below 0 (an overrun reads 0). */
    public int ticksLeft() {
        return Math.max(0, durationTicks - elapsed);
    }

    /** R3: past the duration, held open by an attack under way. */
    public boolean overrun() {
        return !ended() && elapsed >= durationTicks;
    }

    /** A launch from the ground: in the air, not yet fired. Spends nothing. */
    public UltimateWindow launched() {
        if (ended() || phase != Phase.GROUND) return this;
        return with(Phase.AIRBORNE, false, chargesLeft);
    }

    /** An ordinary landing: on the ground again. An attack's landing is {@link #attackEnded}'s, not this. */
    public UltimateWindow landed() {
        if (ended() || phase != Phase.AIRBORNE) return this;
        return with(Phase.GROUND, false, chargesLeft);
    }

    /** R4: may a right click fire now? In the air from a launch, not yet fired, a charge left, no attack under way. */
    public boolean canFire() {
        return !ended() && phase == Phase.AIRBORNE && !firedThisLaunch && chargesLeft > 0;
    }

    /** A fire: one charge spent, the attack under way. Refused (this, unchanged) when {@link #canFire} is false. */
    public UltimateWindow fire() {
        if (!canFire()) return this;
        return with(Phase.ATTACK, true, chargesLeft - 1);
    }

    /**
     * The attack ends: on the ground if its crash landed, still in the air (this launch spent) if its bound ran out. Then
     * the window ends at once if no charge is left, or if the clock ran out while it was under way (R3).
     */
    public UltimateWindow attackEnded(AttackEnd how) {
        if (ended() || phase != Phase.ATTACK) return this;
        UltimateWindow next = how == AttackEnd.CRASH_LANDED
                ? with(Phase.GROUND, false, chargesLeft)
                : with(Phase.AIRBORNE, true, chargesLeft);
        if (chargesLeft == 0) return next.endAs(End.CHARGES_SPENT);
        if (elapsed >= durationTicks) return next.endAs(End.DURATION);
        return next;
    }

    /** One tick of the clock. At the duration it ends, unless an attack is under way (R3). */
    public UltimateWindow tick() {
        if (ended()) return this;
        UltimateWindow next = new UltimateWindow(durationTicks, charges, elapsed + 1, chargesLeft, phase, firedThisLaunch, null);
        if (next.elapsed >= durationTicks && phase != Phase.ATTACK) return next.endAs(End.DURATION);
        return next;
    }

    /** An exit (death, quit, disable): ends it at once, whatever it was doing. */
    public UltimateWindow exit(End why) {
        if (why == End.DURATION || why == End.CHARGES_SPENT) {
            throw new IllegalArgumentException(why + " is the machine's own end, not an exit");
        }
        if (ended()) return this;
        return endAs(why);
    }

    /**
     * W5's text: {@code "<left>/<charges> Charges   <t>s"}, t the seconds left to one decimal. Integer arithmetic, rounded
     * UP to the tenth, so 0.0 shows only when no time is left (an overrun) and never while a tick remains.
     */
    public String barText() {
        return chargesLeft + "/" + charges + " Charges   " + secondsText(ticksLeft());
    }

    /**
     * {@code ticksLeft} as {@code "<t>s"}, t the seconds to one decimal, rounded UP to the tenth (W5's arithmetic). Shared
     * with Inferno's bar ({@code core.combat.OrbitRing.barText}, the seat's I8, 2026-12-22), so the two count down alike.
     */
    public static String secondsText(int ticksLeft) {
        int tenths = (Math.max(0, ticksLeft) + 1) / 2;   // 2 ticks a tenth of a second; ceiling
        return (tenths / 10) + "." + (tenths % 10) + "s";
    }

    /** W5's fill: the time left over the duration, so it empties as the clock runs; 0 in an overrun. */
    public float barProgress() {
        return ticksLeft() / (float) durationTicks;
    }

    private UltimateWindow with(Phase p, boolean fired, int left) {
        return new UltimateWindow(durationTicks, charges, elapsed, left, p, fired, end);
    }

    private UltimateWindow endAs(End why) {
        return new UltimateWindow(durationTicks, charges, elapsed, chargesLeft, phase, firedThisLaunch, why);
    }
}
