package io.github.butterflysmp.rpg.paper.health;

import java.util.Locale;

/**
 * The two server-log lines the regeneration loop writes (Ben's regeneration bug, 2026-12-19, R4), built from plain
 * values so a test pins them word for word. {@code HealthRegenSystem} writes each at most once per stretch of skipped
 * steps: {@code idle} at the first skipped step, {@code resumed} at the first step after it that is not skipped. A
 * death therefore writes one pair; an {@code idle} line with {@code dead=false} is the moment being looked for.
 */
final class RegenLines {

    private RegenLines() {}

    /** The first skipped step of a stretch: why it was skipped, and where he was. */
    static String idle(String player, boolean dead, boolean valid, double health, String mode, String world,
                       long tick) {
        return String.format(Locale.ROOT, "REGEN idle player=%s dead=%b valid=%b health=%.3f mode=%s world=%s tick=%d",
                player, dead, valid, health, mode, world, tick);
    }

    /** The first step after a stretch that is not skipped, with how many steps the stretch skipped. */
    static String resumed(String player, int idleSteps, long tick) {
        return String.format(Locale.ROOT, "REGEN resumed player=%s idle_steps=%d tick=%d", player, idleSteps, tick);
    }
}
