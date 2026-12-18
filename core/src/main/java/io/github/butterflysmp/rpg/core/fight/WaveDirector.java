package io.github.butterflysmp.rpg.core.fight;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * F10 PART 1: THE WAVE DIRECTOR, a pure state machine (the seat's brief W1, 2026-12-18, M2, and its amendment). One
 * instance belongs to one fight, and the fight owns it (PLAN-dragon-mobs.md section 6, C4: "fight state lives in the
 * fight"). It holds no player, world, entity or server type, and reads nothing outside itself: the fight passes in the
 * tick and the random source, it hands back SPAWN ORDERS, and the fight tells it what became of each order's body by
 * its {@link Token}.
 *
 * <p>Ben, 2026-11-19: "Endermen should spawn frequently throughout the fight" (the TRICKLE) and "when the previous
 * group is basically defeated, say 25% of them left, the next group spawns in spread out throughout the arena" (the
 * GROUPS).
 *
 * <p><b>THE GROUPS.</b> {@link #wavesStart} rolls the first group. On each {@link #tick}, once the current group's
 * COUNTING members alive (not the fodder mob; see {@link WaveSettings}) release the next by
 * {@link WaveSettings#releasesNext}, the next group is ROLLED, uniformly at random among the groups and never the same
 * group twice running when the table holds more than one (SEAT PLACEHOLDER, 2026-12-18). The roll happens in
 * {@link #tick} only, never inside a death. The rolled group is RELEASED (its orders handed out) on the first tick on
 * which both of these hold; until then that same group WAITS:
 * <ul>
 *   <li><b>the gap</b> (amendment A2, SEAT PLACEHOLDER): at least {@code minTicksBetweenGroups} ticks since the
 *       previous release. Without it, a group passed because every counting member failed to find ground would be
 *       replaced on the next tick, and the next, for as long as ground is missing. It delays a release; it never
 *       changes which group was rolled.</li>
 *   <li><b>the wave cap:</b> every wave body alive (groups' counting members, their leftovers included, and adopted
 *       children) plus the group's counting members fits under {@code maxAlive}.</li>
 * </ul>
 * Leftovers of older groups stay alive and fight-owned and still fill the wave cap; they no longer gate anything. Each
 * body remembers its own group: a leftover's death or failure is charged to that group, never to the current one.
 *
 * <p><b>THE FODDER (amendment A1, SEAT PLACEHOLDER 2026-12-18).</b> Every fodder body, the trickle's and the groups'
 * alike, shares ONE cap, {@link FodderSettings#maxAliveAllFodder}. A released group's fodder members that do not fit
 * under it are SKIPPED, never waited for, and the group is released anyway. Fodder never counts toward the wave cap.
 * <i>Withdrawn:</i> the brief's first form counted a group's fodder toward the wave cap. Endermen are neutral and never
 * need to die, so the cap filled with idle Endermen and no group was released again.
 *
 * <p><b>A BODY'S LIFE.</b> An order's body is ALIVE from the moment the order is handed out, before {@link #spawned}
 * (so a group cannot pass its own threshold, nor a cap be overrun, while its bodies are still being placed).
 * {@link #failed}: no ground was found, the member never existed and its group's counting size shrinks by one.
 * {@link #died} and {@link #removed} are the same to the model: the body is gone.
 *
 * <p><b>ADOPTED CHILDREN (SEAT PLACEHOLDER for PLAN-dragon-mobs.md Q27, 2026-12-18).</b> A body split from any body
 * this director issued ({@link #adopt}), of any group or of the trickle, is a WAVE body: it counts toward
 * {@code maxAlive}, and toward no group's size or fraction. Ben has not ruled Q27; with his uncapped growth, children
 * can hold the next group at the wave cap until they are killed.
 *
 * <p><b>THE TRICKLE.</b> From {@link #fightStarted}, every {@code trickleIntervalTicks}, {@code tricklePerSpawn} fodder
 * orders, while the shared fodder count is under its cap. Ticks skipped between calls do not pile up spawns: a late
 * tick hands out one spawn's worth, and the next is due on the next multiple of the interval after it.
 *
 * <p><b>FOR PART 2, THE CALLER (amendment A6):</b>
 * <ul>
 *   <li>If {@link #spawned} returns false, the caller removes the entity it just made: the director does not own
 *       it.</li>
 *   <li>{@link #adopt} returns empty after {@link #stop}: a split child born late is the caller's to remove.</li>
 *   <li>ONE tick source feeds {@link #fightStarted}, {@link #wavesStart} and {@link #tick}: the clock throws on a
 *       lower tick than the last.</li>
 *   <li>Every call comes from the one thread that owns the fight. A death seen on another thread (CLAUDE.md,
 *       THREADING: the project is built to move to Folia, where work runs per region) is not handed in from there:
 *       the caller queues it, and the fight's own loop delivers it.</li>
 * </ul>
 *
 * <p><b>WHAT THIS MODEL DELIBERATELY DOES NOT DECIDE (part 2's):</b> when waves start (Ben, 2026-11-21: "Channelling is
 * when the slow close starts but I don't want to start waves yet"; part 2 calls {@link #wavesStart}); the bodies' gear
 * score; whether they drop anything; how an Enderman is angered while a Mage channels; where ground is (an offset is
 * only a column; part 2 finds the ground and reports {@link #failed} when there is none); the placeholder groups
 * themselves (content).
 */
public final class WaveDirector {

    /** Whose an order is: a group's member (its fodder included), or the Endermen's trickle. */
    public enum Kind { GROUP, TRICKLE }

    /** Why a rolled group has not been released yet. */
    public enum Wait {
        /** Nothing waits, or a group rolled by {@link #wavesStart} has not met a tick yet. */
        NONE,
        /** Inside {@code minTicksBetweenGroups} of the previous release (checked first). */
        GAP,
        /** The wave cap has no room for its counting members. */
        CAP
    }

    /** One body, from its order on. The director's own number; no server type. */
    public record Token(long value) {}

    /**
     * One body to spawn.
     *
     * @param kind      GROUP or TRICKLE
     * @param groupId   the group's id, or {@code null} for the trickle
     * @param mobId     the mob to spawn
     * @param dxBlocks  the column's offset from the arena's centre, x, blocks
     * @param dzBlocks  the column's offset from the arena's centre, z, blocks
     * @param token     who this body is from now on
     */
    public record SpawnOrder(Kind kind, String groupId, String mobId, double dxBlocks, double dzBlocks, Token token) {}

    /**
     * What the director holds now, for the fight's log line and for tests.
     *
     * @param currentGroupId   the last group released, or {@code null} before the first
     * @param countingAlive    its counting members alive (orders not yet gone or failed)
     * @param countingSize     its counting members ordered, less those that failed
     * @param waveAlive        every wave body alive: groups' counting members of every group and adopted children
     * @param fodderAlive      every fodder body alive, the trickle's and the groups'
     * @param waitingGroupId   a rolled group not yet released, or {@code null}
     * @param waitReason       why it waits, as of the last {@link #tick}
     * @param waitingSinceTick the tick it was rolled on, or -1 when nothing waits (part 2 logs a stall from it)
     * @param stopped          whether {@link #stop} was called
     */
    public record Snapshot(String currentGroupId, int countingAlive, int countingSize, int waveAlive, int fodderAlive,
                           String waitingGroupId, Wait waitReason, long waitingSinceTick, boolean stopped) {
        public boolean waitingOnCap() {
            return waitReason == Wait.CAP;
        }

        public boolean waitingOnGap() {
            return waitReason == Wait.GAP;
        }
    }

    /** What a body is: a group's counting member, fodder (a group's or the trickle's), or an adopted child. */
    private enum Origin { COUNTING, FODDER, ADOPTED }

    /** One released group's count of its counting members. */
    private static final class GroupRun {
        final WaveGroup group;
        int countingOrdered;
        int countingFailed;
        int countingGone;

        GroupRun(WaveGroup group) { this.group = group; }

        int countingSize() { return countingOrdered - countingFailed; }

        int countingAlive() { return countingSize() - countingGone; }
    }

    /** One body that is alive (ordered or spawned). Removed from the map when it fails or goes. */
    private static final class Body {
        final Origin origin;
        final GroupRun run;      // COUNTING only: the body's OWN group, never "the current one"
        boolean spawned;

        Body(Origin origin, GroupRun run, boolean spawned) {
            this.origin = origin;
            this.run = run;
            this.spawned = spawned;
        }
    }

    private final WaveSettings settings;
    private final FodderSettings fodder;
    private final Random rng;
    private final Map<Long, Body> alive = new HashMap<>();

    private long nextToken = 1;
    private long lastTick = Long.MIN_VALUE;
    private boolean stopped;

    private boolean fightStarted;
    private long nextTrickleTick;
    private int fodderAlive;

    private boolean wavesStarted;
    private GroupRun current;
    private boolean released;
    private long lastReleaseTick;
    private int lastRolled = -1;
    private int waiting = -1;
    private long waitingSince = -1;
    private Wait wait = Wait.NONE;
    private int waveAlive;

    public WaveDirector(WaveSettings settings, FodderSettings fodder, Random rng) {
        this.settings = settings;
        this.fodder = fodder;
        this.rng = rng;
    }

    /** The fight began on {@code tick}: the trickle's clock starts. A second call is ignored. */
    public void fightStarted(long tick) {
        clock(tick);
        if (stopped || fightStarted) return;
        fightStarted = true;
        nextTrickleTick = tick + fodder.trickleIntervalTicks();
    }

    /** Waves begin on {@code tick}: the first group is rolled, and released on the next {@link #tick}. Idempotent. */
    public void wavesStart(long tick) {
        clock(tick);
        if (stopped || wavesStarted) return;
        wavesStarted = true;
        rollNext(tick);
    }

    /** The orders due on {@code tick}: a released group's first, then the trickle's. Empty when none, or stopped. */
    public List<SpawnOrder> tick(long tick) {
        clock(tick);
        if (stopped) return List.of();
        List<SpawnOrder> out = new ArrayList<>();
        if (wavesStarted) {
            if (waiting < 0 && current != null
                    && settings.releasesNext(current.countingAlive(), current.countingSize())) {
                rollNext(tick);
            }
            if (waiting >= 0) {
                WaveGroup next = settings.groups().get(waiting);
                if (released && tick - lastReleaseTick < settings.minTicksBetweenGroups()) {
                    wait = Wait.GAP;
                } else if (waveAlive + settings.countingSize(next) > settings.maxAlive()) {
                    wait = Wait.CAP;
                } else {
                    release(next, tick, out);
                }
            }
        }
        if (fightStarted && tick >= nextTrickleTick) {
            int n = Math.min(fodder.tricklePerSpawn(), fodder.maxAliveAllFodder() - fodderAlive);
            for (int i = 0; i < n; i++) {
                Token token = issue(new Body(Origin.FODDER, null, false));
                fodderAlive++;
                out.add(order(Kind.TRICKLE, null, settings.fodderMobId(), token));
            }
            long behind = (tick - nextTrickleTick) / fodder.trickleIntervalTicks();
            nextTrickleTick += (behind + 1) * fodder.trickleIntervalTicks();
        }
        return out;
    }

    /** The body exists. False when the token is not an ordered body waiting to be placed. */
    public boolean spawned(Token token) {
        Body b = alive.get(token.value());
        if (b == null || b.spawned) return false;
        b.spawned = true;
        return true;
    }

    /**
     * No ground was found: the member never existed, and its OWN group's counting size shrinks by one. False when the
     * token is not an ordered body still waiting to be placed. Accepted after {@link #stop}.
     */
    public boolean failed(Token token) {
        Body b = alive.get(token.value());
        if (b == null || b.spawned) return false;
        alive.remove(token.value());
        free(b);
        if (b.origin == Origin.COUNTING) b.run.countingFailed++;
        return true;
    }

    /** The body died. The same to the model as {@link #removed}. False when it was not alive. */
    public boolean died(Token token) {
        return gone(token);
    }

    /** The body is gone for any reason. The same to the model as {@link #died}. False when it was not alive. */
    public boolean removed(Token token) {
        return gone(token);
    }

    /**
     * A body split from {@code parent} (a Phage splits when it dies, so the parent may already be gone; it may be of
     * any group, or of the trickle). The child is a WAVE body, alive at once, counts toward {@code maxAlive} and toward
     * no group's size or fraction (SEAT PLACEHOLDER for Q27). Empty when stopped, or when this director never issued
     * {@code parent}.
     */
    public Optional<Token> adopt(Token parent) {
        if (stopped || parent.value() < 1 || parent.value() >= nextToken) return Optional.empty();
        Token child = issue(new Body(Origin.ADOPTED, null, true));
        waveAlive++;
        return Optional.of(child);
    }

    /** No order is ever handed out again. Events are still accepted, so the snapshot's counts stay true. */
    public void stop() {
        stopped = true;
    }

    public Snapshot snapshot() {
        return new Snapshot(
                current == null ? null : current.group.id(),
                current == null ? 0 : current.countingAlive(),
                current == null ? 0 : current.countingSize(),
                waveAlive,
                fodderAlive,
                waiting < 0 ? null : settings.groups().get(waiting).id(),
                wait,
                waitingSince,
                stopped);
    }

    private void rollNext(long tick) {
        waiting = roll();
        waitingSince = tick;
        wait = Wait.NONE;
    }

    /** Uniform among the groups, never the last one rolled when there is another. */
    private int roll() {
        int n = settings.groups().size();
        int pick;
        if (n == 1) {
            pick = 0;
        } else if (lastRolled < 0) {
            pick = rng.nextInt(n);
        } else {
            pick = rng.nextInt(n - 1);
            if (pick >= lastRolled) pick++; // skip the last one: uniform over the other n - 1
        }
        lastRolled = pick;
        return pick;
    }

    /** Hands out the group's orders. Its fodder members past the shared fodder cap are skipped (amendment A1). */
    private void release(WaveGroup group, long tick, List<SpawnOrder> out) {
        GroupRun run = new GroupRun(group);
        for (WaveGroup.Member m : group.members()) {
            boolean counting = settings.counts(m.mobId());
            for (int i = 0; i < m.count(); i++) {
                Token token;
                if (counting) {
                    token = issue(new Body(Origin.COUNTING, run, false));
                    waveAlive++;
                    run.countingOrdered++;
                } else {
                    if (fodderAlive >= fodder.maxAliveAllFodder()) continue; // skipped, never waited for
                    token = issue(new Body(Origin.FODDER, null, false));
                    fodderAlive++;
                }
                out.add(order(Kind.GROUP, group.id(), m.mobId(), token));
            }
        }
        current = run;
        released = true;
        lastReleaseTick = tick;
        waiting = -1;
        waitingSince = -1;
        wait = Wait.NONE;
    }

    private SpawnOrder order(Kind kind, String groupId, String mobId, Token token) {
        double[] offset = RandomLanding.pick(settings.spawnRadiusBlocks(), rng);
        return new SpawnOrder(kind, groupId, mobId, offset[0], offset[1], token);
    }

    private Token issue(Body body) {
        long value = nextToken++;
        alive.put(value, body);
        return new Token(value);
    }

    private boolean gone(Token token) {
        Body b = alive.remove(token.value());
        if (b == null) return false;
        free(b);
        if (b.origin == Origin.COUNTING) b.run.countingGone++;
        return true;
    }

    private void free(Body b) {
        if (b.origin == Origin.FODDER) fodderAlive--;
        else waveAlive--;
    }

    private void clock(long tick) {
        if (tick < lastTick) {
            throw new IllegalArgumentException("ticks may not run backwards: " + tick + " after " + lastTick);
        }
        lastTick = tick;
    }
}
