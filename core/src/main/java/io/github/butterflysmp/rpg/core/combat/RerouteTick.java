package io.github.butterflysmp.rpg.core.combat;

/**
 * WHAT THE REROUTE DOES WITH VANILLA'S EVENT, once {@link DamageWindow#claim} has answered (Ben's bug, 2026-12-19: "Bug,
 * when a player is in lava, the lava sound plays every tick"), decided purely.
 *
 * <ul>
 *   <li><b>A WORLD HAZARD'S TICK WITH AN AMOUNT, WHICH THE WINDOW ABSORBED: {@link Vanilla#CANCEL}.</b> All three must
 *       hold: the vanilla amount handed to the claim is above 0, the claim answered with nothing to deal, and no entity
 *       dealt it (lava, fire, magma, cactus, drowning and the rest). READ, javap on the 26.3 server jar:
 *       {@code Entity.lavaHurt} plays {@code GENERIC_BURN} whenever {@code hurtServer} returns true, and a tokened event
 *       made it return true on every tick the window absorbs (vanilla's ratchet admits each, because the token became its
 *       {@code lastHurt}), so lava's sound played 20 times a second while the damage landed twice a second. A cancelled
 *       event makes {@code actuallyHurt}, and so {@code hurtServer}, return false before {@code lastHurt} or the cooldown
 *       is written: no sound, and none of what vanilla does after the event (no flash, no knockback, no lastHurt), on a
 *       tick that dealt nothing.</li>
 *   <li><b>Everything else: {@link Vanilla#TOKEN}</b>, exactly as before this rule. That is every hit that lands, and
 *       two kinds of absorbed event (amendment 1, Z1, 2026-12-19, after the first-pass review of that day found the
 *       first cut too wide): an event with no amount (the claim answers 0 for those before any window is read, so
 *       "nothing to deal" says nothing about a window), and an ENTITY's hit (an arrow, a trident, an explosion, Thorns).
 *       Ben's bug concerned neither, and cancelling an entity's hit changes what vanilla does with it: READ, an arrow
 *       whose hit returns false is deflected back rather than lodging, and an explosion whose event was cancelled pushes
 *       nobody.</li>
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
     * CANCEL only for a world hazard's absorbed tick with an amount; TOKEN otherwise. NaN in either number is TOKEN, as it
     * went on to the landing before this rule ({@code NaN > 0} and {@code NaN <= 0} are both false).
     *
     * @param vanillaAmount the amount handed to {@link DamageWindow#claim} for this event
     * @param toDeal        what the claim returned for it
     * @param byEntity      whether an entity dealt it (Bukkit's {@code EntityDamageByEntityEvent})
     */
    public static Vanilla decide(double vanillaAmount, double toDeal, boolean byEntity) {
        return vanillaAmount > 0.0 && toDeal <= 0.0 && !byEntity ? Vanilla.CANCEL : Vanilla.TOKEN;
    }
}
