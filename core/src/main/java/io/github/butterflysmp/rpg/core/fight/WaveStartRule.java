package io.github.butterflysmp.rpg.core.fight;

/**
 * F10 PART 3: WHEN ONE FIGHT'S WAVES START (the seat's brief W3, 2026-12-18, B1). The content's {@code waves.start}:
 * {@code fight_start}, at once; or {@code first_slow_close}, on the FIRST change of the ring's phase into
 * {@link MageCycle.Phase#SLOW_CLOSE}, once per fight. Either way it says yes at most once.
 *
 * <p>Ben, 2026-11-21: "Channelling is when the slow close starts but I don't want to start waves yet". The shipped
 * {@code first_slow_close} is a SEAT PLACEHOLDER of 2026-12-18 that starts them at exactly that moment; whether it is
 * now the right one is OPEN FOR BEN (PLAN-dragon-fight.md section 7, item 18).
 *
 * <p>A fight whose waves are off has no rule at all: it is never built (FightInstance's {@code withWaves}).
 */
public final class WaveStartRule {

    private final boolean atFightStart;
    private boolean fired;

    /** @param atFightStart {@code true} for {@code fight_start}, {@code false} for {@code first_slow_close} */
    public WaveStartRule(boolean atFightStart) {
        this.atFightStart = atFightStart;
    }

    /** The fight started: yes, once, when the rule is {@code fight_start}. */
    public boolean fightStarted() {
        if (fired || !atFightStart) return false;
        fired = true;
        return true;
    }

    /** The ring's phase changed to {@code now}: yes, once, on the first change into SLOW_CLOSE under {@code first_slow_close}. */
    public boolean phaseChanged(MageCycle.Phase now) {
        if (fired || atFightStart || now != MageCycle.Phase.SLOW_CLOSE) return false;
        fired = true;
        return true;
    }

    /** Whether the rule has said yes. */
    public boolean fired() {
        return fired;
    }

    /** The rule's name, as the content writes it and the log prints it. */
    public String name() {
        return atFightStart ? "fight_start" : "first_slow_close";
    }
}
