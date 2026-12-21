package io.github.butterflysmp.rpg.core.combat;

/**
 * Wither's numbers: OUR damage-over-time, run by the same burn-pool rule as {@link Scorch} ({@link BurnPool}). The
 * STATE lives in {@code paper/adapter/DotStatus}, the same store Scorch uses, created a second time.
 *
 * <h2>WHAT IS TRUE NOW: THE BURN POOL (Ben, 2026-12-20)</h2>
 *
 * <p><i>"Same pool rule: 40% of the hit, paid every 2 seconds over 10 seconds (5 ticks). No blast. Existing immunities
 * unchanged."</i> A wither hit adds {@code share} (40%) of its damage, after Defense and crit included, to the victim's
 * wither pool; every 40 ticks the pool pays {@code pool / ticks left}; a re-hit adds and sets the window back to 200
 * ticks. Mana Burn never touches Wither. The share and the window are CONTENT ({@code withering.yml}'s {@code share}
 * and {@code duration_ticks}); the constants below are only what an absent key means.
 *
 * <p><b>DELETED 2026-12-20:</b> {@code RATE_PER_TICK} (5% of max health a tick), {@code CAP_FRACTION} (the cap, half the
 * hit) and {@code RATES}, with every reader.
 *
 * <h2>HISTORY: BEN'S WORDS OF 2026-09-30, AND THE NUMBERS THEN RULED</h2>
 *
 * <p>Ben, 2026-09-30: <i>"let's make our Wither effect work. It should function fairly similar to
 * Vanilla Wither does and how our scorch already does. Damage over time based off of the damage of the
 * weapon used to inflict. Difference mobs Don't explode when killed by wither"</i>. His answers to
 * Q-W1..Q-W10, verbatim: <i>"8, yes everything else is fine"</i>, which accepted every PROPOSED value:
 *
 * <pre>
 *   Q-W1  a tick every 40 ticks (2 s)              PERIOD_TICKS         vanilla Wither I's 40 >> 0       (KEPT)
 *   Q-W2  min(5% of max, cap) per tick              RATE_PER_TICK        on a 20-max mob, 1.0 per 2 s:   (DELETED)
 *         the cap HALF the applying hit             CAP_FRACTION         exactly vanilla Wither I        (DELETED)
 *   Q-W3  lasts 200 ticks (10 s), so 5 ticks        DEFAULT_DURATION_TICKS  a wither skeleton's hit      (KEPT)
 *   Q-W4  a re-hit RESETS the timer, no stacking    the shared store's refresh, as Scorch's              (KEPT; it now also ADDS)
 * </pre>
 *
 * <h2>WHAT IS NOT HERE, AND WHERE IT IS</h2>
 *
 * <ul>
 *   <li><b>No Ignite.</b> A never-scorched mob killed by Wither does not explode (WS2). Ignite reads
 *       the SCORCH store only; Wither lives in a second instance a wither application never shares.
 *       A mob that is scorched AND withered and dies to a Wither tick still explodes, because Ignite
 *       is "died while scorched" (Q-W8, Ben: "yes").</li>
 *   <li><b>Immunity</b> is content: {@code statuses/withering.yml}'s {@code immune} list (Q-W6).</li>
 *   <li><b>The look</b> is the vanilla WITHER potion with its damage suppressed (Q-W7 a), in
 *       {@code BukkitCombatant} and {@code RpgListeners.onEnvironmentalDamage}.</li>
 *   <li><b>The undeclared damage</b> (a dev {@code /rpg apply}, which declares no damage) is
 *       {@link Scorch#UNDECLARED_DAMAGE}, shared: it belongs to the apply path, not to a status.</li>
 * </ul>
 */
public final class Wither {

    private Wither() {}

    /** Q-W1: a tick every 40 ticks, vanilla Wither I's cadence ({@code 40 >> amplifier 0}). Fixed in code (R2). */
    public static final int PERIOD_TICKS = 40;

    /** The share of a wither hit's damage that goes into the pool when {@code withering.yml} gives none: 0.40 (Ben). */
    public static final double DEFAULT_SHARE = 0.40;

    /** Q-W3, and Ben 2026-12-20: 200 ticks, ten seconds, five ticks at 40; when {@code withering.yml} gives none. */
    public static final int DEFAULT_DURATION_TICKS = 200;
}
