package io.github.butterflysmp.rpg.core.fight;

import java.util.Locale;

/**
 * F10 PART 3: THE WAVES' LOG LINES, for a gate to read (the seat's brief W3, 2026-12-18, B9). Every line is in the
 * fight's {@code FIGHT ...} style, carries the fight's own tick {@code t=}, and is formatted with {@link Locale#ROOT}.
 * They live here, pure, so {@code WaveLinesTest} executes each format and a gate can copy it from the test.
 *
 * <p>A {@code null} group (the trickle, an adopted child, a mount) prints as {@code -}.
 */
public final class WaveLines {

    private WaveLines() {}

    /** Waves started, and which rule fired ({@code fight_start} or {@code first_slow_close}). */
    public static String start(long t, String rule) {
        return String.format(Locale.ROOT, "FIGHT waves-start t=%d rule=%s", t, rule);
    }

    /** A group was rolled: its id and its counting size (its members that are not the fodder mob). */
    public static String roll(long t, String group, int countingSize) {
        return String.format(Locale.ROOT, "FIGHT wave-roll t=%d group=%s counting_size=%d", t, group, countingSize);
    }

    /**
     * A rolled group was released: its id, its counting size, how many orders it handed out, and how many of its fodder
     * members were skipped at the one fodder cap.
     */
    public static String release(long t, String group, int countingSize, int orders, int fodderSkipped) {
        return String.format(Locale.ROOT, "FIGHT wave-release t=%d group=%s counting_size=%d orders=%d fodder_skipped=%d",
                t, group, countingSize, orders, fodderSkipped);
    }

    /**
     * One body spawned: whose order (GROUP or TRICKLE), the group, the mob, the token, where it stands from the
     * centre (x, y, z, blocks), the fraction of its order's distance it stands at, and its mount's uuid or {@code none}.
     */
    public static String spawn(long t, WaveDirector.Kind kind, String group, String mob, long token, double dx,
                               double dy, double dz, double fraction, String mount) {
        return String.format(Locale.ROOT, "FIGHT wave-spawn t=%d kind=%s group=%s mob=%s token=%d at=%.2f %.2f %.2f"
                + " fraction=%.2f mount=%s", t, kind, g(group), mob, token, dx, dy, dz, fraction, mount);
    }

    /** An order found no ground: how many candidates were tried, how many had no floor, how many were near a player. */
    public static String noGround(long t, WaveDirector.Kind kind, String group, String mob, long token, double dx,
                                  double dz, WaveGround.Pick pick) {
        return String.format(Locale.ROOT, "FIGHT wave-failed t=%d kind=%s group=%s mob=%s token=%d asked=%.2f %.2f"
                        + " why=no-ground tried=%d no_floor=%d near_player=%d", t, kind, g(group), mob, token, dx, dz,
                pick.tried(), pick.noFloor(), pick.nearPlayer());
    }

    /** The spawn seam refused an order: which refusal. */
    public static String refused(long t, WaveDirector.Kind kind, String group, String mob, long token, String refusal) {
        return String.format(Locale.ROOT, "FIGHT wave-failed t=%d kind=%s group=%s mob=%s token=%d why=refused:%s",
                t, kind, g(group), mob, token, refusal);
    }

    /**
     * A tokened body died ({@code how=died}) or is gone without a death ({@code how=removed}, {@code by} the reason):
     * its token, mob and own group, and after it the CURRENT group's counting alive and size, every wave body and
     * every fodder body alive.
     */
    public static String gone(long t, String how, long token, String mob, String group, WaveDirector.Snapshot s,
                              String by) {
        return String.format(Locale.ROOT, "FIGHT wave-%s t=%d token=%d mob=%s group=%s current=%s counting=%d/%d"
                        + " wave_alive=%d fodder_alive=%d by=%s", how, t, token, mob, g(group), g(s.currentGroupId()),
                s.countingAlive(), s.countingSize(), s.waveAlive(), s.fodderAlive(), by);
    }

    /** A mount died or is gone: it counts toward nothing, so the line names only it. */
    public static String mountGone(long t, String how, String mount, String mob, String by) {
        return String.format(Locale.ROOT, "FIGHT wave-mount-%s t=%d mount=%s mob=%s by=%s", how, t, mount, mob, by);
    }

    /** A split child was adopted: the parent's token, the child's. */
    public static String adopted(long t, long parent, long child, String mob, String childId) {
        return String.format(Locale.ROOT, "FIGHT wave-adopt t=%d parent=%d child=%d mob=%s id=%s", t, parent, child,
                mob, childId);
    }

    /** A split child was NOT adopted (the director is stopped, or never issued the parent): it is removed at once. */
    public static String adoptRefused(long t, long parent, String mob, String childId, String why) {
        return String.format(Locale.ROOT, "FIGHT wave-adopt t=%d parent=%d child=none mob=%s id=%s removed=true why=%s",
                t, parent, mob, childId, why);
    }

    /** A rolled group has waited on the wave cap since {@code capSince}: once per wait. */
    public static String stall(long t, String group, long capSince, int waveAlive, int maxAlive, int countingSize) {
        return String.format(Locale.ROOT, "FIGHT wave-stall t=%d group=%s waiting=CAP since=%d for=%d wave_alive=%d"
                + " counting_size=%d max_alive=%d", t, group, capSince, t - capSince, waveAlive, countingSize, maxAlive);
    }

    /** The fight's start: whether it runs waves, and if so by which start rule and at which gear score (amendment A4). */
    public static String armed(long t, boolean on, String rule, int gearScore) {
        return on ? String.format(Locale.ROOT, "FIGHT waves on start=%s gs=%d t=%d", rule, gearScore, t)
                : String.format(Locale.ROOT, "FIGHT waves off t=%d", t);
    }

    /**
     * A throw from the waves, contained by the fight (amendment A2): where it came from and what it was. The fight goes
     * on without waves after it. {@code error} is the throwable's {@code toString()}, newlines folded to spaces.
     */
    public static String failed(long t, String where, String error) {
        return String.format(Locale.ROOT, "FIGHT waves-failed t=%d where=%s error=%s", t, where,
                error.replace('\n', ' ').replace('\r', ' '));
    }

    /** The waves ended: why, and how many owned bodies were removed (tokened and mounts). */
    public static String end(long t, String why, int removed, int tokened, int mounts) {
        return String.format(Locale.ROOT, "FIGHT waves-end t=%d why=%s removed=%d tokened=%d mounts=%d", t, why, removed,
                tokened, mounts);
    }

    /**
     * The probe's clause: the director's snapshot, what the fight owns, and (F10 part 4) how many of its bodies alive a
     * channel has turned on a player.
     */
    public static String probe(WaveDirector.Snapshot s, int owned, int mounts, int angered) {
        String waiting = s.waitingGroupId() == null ? "none"
                : s.waitingGroupId() + "(" + s.waitReason() + " since " + s.waitingSinceTick() + ")";
        return String.format(Locale.ROOT, " waves=on group=%s counting=%d/%d wave_alive=%d fodder_alive=%d waiting=%s"
                        + " owned=%d mounts=%d stopped=%s angered=%d", g(s.currentGroupId()), s.countingAlive(),
                s.countingSize(), s.waveAlive(), s.fodderAlive(), waiting, owned, mounts, s.stopped(), angered);
    }

    /**
     * F10 part 4: the Mage started channelling (the phase became SLOW_CLOSE): the fodder bodies alive, how many were
     * given a target on this tick, and how many participants the ring contains.
     */
    public static String channelStart(long t, int fodderAlive, int targeted, int inside) {
        return String.format(Locale.ROOT, "FIGHT wave-channel-start t=%d fodder_alive=%d targeted=%d inside=%d", t,
                fodderAlive, targeted, inside);
    }

    /** F10 part 4: a later beat of the channel that gave at least one Enderman a target. */
    public static String channelAgain(long t, int targeted, int fodderAlive, int inside) {
        return String.format(Locale.ROOT, "FIGHT wave-channel-target t=%d targeted=%d fodder_alive=%d inside=%d", t,
                targeted, fodderAlive, inside);
    }

    /**
     * F10 part 4: the channel ended (the phase left SLOW_CLOSE). Facts only: the fodder bodies alive, and how many of them
     * hold a participant as their target at that moment. Nothing is calmed (the seat's ruling, 2026-12-18).
     */
    public static String channelEnd(long t, int fodderAlive, int onParticipant) {
        return String.format(Locale.ROOT, "FIGHT wave-channel-end t=%d fodder_alive=%d on_participant=%d", t,
                fodderAlive, onParticipant);
    }

    /**
     * Update 7 (the seat's brief W4, 2026-12-21): a hunt beat that gave at least one group body a target, or found nobody
     * eligible ({@link WaveHunt#logs}): the group bodies alive, how many were given a target, how many wanted one and
     * found no eligible participant.
     */
    public static String hunt(long t, int alive, int targeted, int noneEligible) {
        return String.format(Locale.ROOT, "FIGHT wave-hunt t=%d alive=%d targeted=%d none_eligible=%d", t, alive,
                targeted, noneEligible);
    }

    /** The probe's clause when the fight runs without waves. */
    public static String probeOff() {
        return " waves=off";
    }

    private static String g(String group) {
        return group == null ? "-" : group;
    }
}
