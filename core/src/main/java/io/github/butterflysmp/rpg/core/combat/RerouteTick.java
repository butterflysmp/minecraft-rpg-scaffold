package io.github.butterflysmp.rpg.core.combat;

/**
 * WHAT THE REROUTE DOES WITH VANILLA'S EVENT, once {@link DamageWindow#claim} has answered (Ben's bug, 2026-12-19: "Bug,
 * when a player is in lava, the lava sound plays every tick"), decided purely.
 *
 * <ul>
 *   <li><b>Something lands: {@link Vanilla#TOKEN}</b>, exactly as before. Vanilla's damage is written down to the token,
 *       our own number is dealt, and vanilla's flash, sound, knockback and i-frames ride the event.</li>
 *   <li><b>Nothing lands (the window absorbed it): {@link Vanilla#CANCEL}.</b> READ, javap on the 26.3 server jar:
 *       {@code Entity.lavaHurt} plays {@code GENERIC_BURN} whenever {@code hurtServer} returns true, and a tokened event
 *       makes it return true on every tick the window absorbs (vanilla's ratchet admits each, because the token became its
 *       {@code lastHurt}), so lava's sound played 20 times a second while the damage landed twice. A cancelled event makes
 *       {@code actuallyHurt}, and so {@code hurtServer}, return false before {@code lastHurt} or the cooldown is
 *       written: no sound, and none of what vanilla does after the event (no flash, no knockback, no lastHurt), on a
 *       tick that dealt nothing.</li>
 * </ul>
 *
 * <p>The window, not vanilla, owns the cadence ({@link DamageWindow}), so cancelling only the absorbed ticks moves no
 * damage. Paper carries the answer out in {@code RpgListeners.onEnvironmentalDamage}, and only there.
 */
public final class RerouteTick {

    private RerouteTick() {}

    /** Vanilla's event after the claim: keep it with the token, or cancel it. */
    public enum Vanilla { TOKEN, CANCEL }

    /**
     * The window's answer decides it: {@code toDeal <= 0} is absorbed, so CANCEL; anything else lands, so TOKEN. NaN is
     * TOKEN, as it went on to the landing before this rule ({@code NaN <= 0} is false).
     *
     * @param toDeal what {@link DamageWindow#claim} returned for this event
     */
    public static Vanilla decide(double toDeal) {
        return toDeal <= 0.0 ? Vanilla.CANCEL : Vanilla.TOKEN;
    }
}
