package io.github.butterflysmp.rpg.paper.health;

import java.util.Locale;

/**
 * The seven server-log lines the regeneration loop writes (Ben's regeneration bug, 2026-12-19; R4, then amendments 1 and
 * 3), built from plain values so a test pins them word for word. {@code HealthRegenSystem} writes each at most once per
 * stretch:
 * <ul>
 *   <li>{@code idle} / {@code resumed}: he read DEAD (nothing paid). Written only for a dead player since amendment 1,
 *       so an {@code idle} line always says {@code dead=true}. A death writes one pair.</li>
 *   <li>{@code untracked} / {@code tracked}: alive but not valid. He is still paid.</li>
 *   <li>{@code unpaid}, closed by {@code paid} (a paid step) or {@code full} (a full-health step, amendment 3): alive
 *       and hurt, and the step paid nothing. A store at zero opens none.</li>
 * </ul>
 * What names the hunted moment on the live server is a {@code LOOP stopped} line with {@code dead=false}, a
 * {@code REGEN untracked}, a {@code REGEN unpaid}, or a freeze with NO line at all (the step itself never ran).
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

    /**
     * Amendment 1, N1: the first step of a stretch where he is ALIVE but not valid. He is still paid; this only names
     * the moment.
     */
    static String untracked(String player, double health, String mode, String world, long tick) {
        return String.format(Locale.ROOT, "REGEN untracked player=%s health=%.3f mode=%s world=%s tick=%d",
                player, health, mode, world, tick);
    }

    /** N1: the first step after an untracked stretch, with how many steps it held. */
    static String tracked(String player, int untrackedSteps, long tick) {
        return String.format(Locale.ROOT, "REGEN tracked player=%s untracked_steps=%d tick=%d",
                player, untrackedSteps, tick);
    }

    /**
     * N2: the first step of a stretch that paid nothing to a hurt, living player, with the store's numbers. When the
     * store does not track him the caller passes zeros: {@code current} and {@code max} throw for an untracked id.
     */
    static String unpaid(String player, boolean tracks, double rate, double current, double max, boolean saturated,
                         long tick) {
        return String.format(Locale.ROOT,
                "REGEN unpaid player=%s tracks=%b rate=%.3f current=%.3f max=%.3f saturated=%b tick=%d",
                player, tracks, rate, current, max, saturated, tick);
    }

    /** N2: the first paid step after an unpaid stretch, with how many steps it held. */
    static String paid(String player, int unpaidSteps, long tick) {
        return String.format(Locale.ROOT, "REGEN paid player=%s unpaid_steps=%d tick=%d", player, unpaidSteps, tick);
    }

    /**
     * Amendment 3, N4: the first full-health step after an unpaid stretch that ended by another route (a potion, a
     * respawn's refill), with how many steps it held. Without it the stretch stayed open and the next one wrote nothing.
     */
    static String full(String player, int unpaidSteps, long tick) {
        return String.format(Locale.ROOT, "REGEN full player=%s unpaid_steps=%d tick=%d", player, unpaidSteps, tick);
    }
}
