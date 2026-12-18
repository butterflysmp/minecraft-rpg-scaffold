package io.github.butterflysmp.rpg.core.fight;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * F10 PART 1: THE WAVE DIRECTOR, a pure state machine (the seat's brief W1, 2026-12-18, M2). One instance belongs to
 * one fight, and the fight owns it (PLAN-dragon-mobs.md section 6, C4: "fight state lives in the fight"). It holds no
 * player, world, entity or server type, and reads nothing outside itself: the fight passes in the tick and the random
 * source, it hands back SPAWN ORDERS, and the fight tells it what became of each order's body by its {@link Token}.
 *
 * <p>Ben, 2026-11-19: "Endermen should spawn frequently throughout the fight" (the TRICKLE) and "when the previous
 * group is basically defeated, say 25% of them left, the next group spawns in spread out throughout the arena" (the
 * GROUPS).
 *
 * <p><b>THE GROUPS.</b> {@link #wavesStart} rolls the first group. On each {@link #tick}, once the current group's
 * COUNTING members alive (not the fodder mob; see {@link WaveSettings}) are at or below the fraction of its counting
 * size, compared exactly, the next group is ROLLED, uniformly at random among the groups and never the same group twice
 * running when the table holds more than one (SEAT PLACEHOLDER, 2026-12-18). It is RELEASED (its orders handed out)
 * on the first tick on which every fight-owned wave body alive plus its whole member count fits under
 * {@code maxAlive}; until then that same group WAITS. Leftovers of older groups stay alive and fight-owned and still
 * fill the cap; they no longer gate anything.
 *
 * <p><b>A BODY'S LIFE.</b> An order's body is ALIVE from the moment the order is handed out (so a group cannot pass
 * its own threshold, nor the cap be overrun, while its bodies are still being placed). {@link #failed}: no ground was
 * found, the member never existed and its group's counting size shrinks by one, so a group cannot stall on a body never
 * placed; a group whose every counting member failed is passed on the next tick. {@link #died} and {@link #removed}
 * are the same to the model: the body is gone.
 *
 * <p><b>ADOPTED CHILDREN (SEAT PLACEHOLDER for PLAN-dragon-mobs.md Q27, 2026-12-18).</b> A body split from a
 * fight-owned body ({@link #adopt}) is fight-owned and counts toward {@code maxAlive}, and does NOT count toward any
 * group's size or its fraction. Ben has not ruled Q27; with his uncapped growth, children can hold the next group at
 * the cap until they are killed.
 *
 * <p><b>THE TRICKLE.</b> From {@link #fightStarted}, every {@code intervalTicks}, {@code perSpawn} fodder orders,
 * unless the trickle's own alive count is at its {@code maxAlive}. A failed or gone one frees its place. Ticks skipped
 * between calls do not pile up spawns: a late tick hands out one spawn's worth, and the next is due on the next
 * multiple of the interval after it.
 *
 * <p><b>WHAT THIS MODEL DELIBERATELY DOES NOT DECIDE (part 2's):</b> when waves start (Ben, 2026-11-21: "Channelling is
 * when the slow close starts but I don't want to start waves yet"; part 2 calls {@link #wavesStart}); the bodies' gear
 * score; whether they drop anything; how an Enderman is angered while a Mage channels; where ground is (an offset is
 * only a column; part 2 finds the ground and reports {@link #failed} when there is none); the placeholder groups
 * themselves (content).
 *
 * <p><b>Time.</b> Every tick passed in may not run backwards. Not thread-safe: the fight's own thread owns it.
 */
public final class WaveDirector {

    /** Whose an order is: a group's member, or the Endermen's trickle. */
    public enum Kind { GROUP, TRICKLE }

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
     * @param currentGroupId the last group released, or {@code null} before the first
     * @param countingAlive  its counting members alive (orders not yet gone or failed)
     * @param countingSize   its counting members ordered, less those that failed
     * @param waveAlive      every fight-owned wave body alive: group members of every group and adopted children
     * @param trickleAlive   the trickle's bodies alive
     * @param waitingGroupId a rolled group waiting on the cap, or {@code null}
     * @param stopped        whether {@link #stop} was called
     */
    public record Snapshot(String currentGroupId, int countingAlive, int countingSize, int waveAlive, int trickleAlive,
                           String waitingGroupId, boolean stopped) {
        /** Whether a rolled group is waiting for room under {@code maxAlive}. */
        public boolean waitingOnCap() {
            return waitingGroupId != null;
        }
    }

    private enum Origin { GROUP, ADOPTED, TRICKLE }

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
        final GroupRun run;      // GROUP only
        final boolean counting;  // GROUP only: not the fodder mob
        boolean spawned;

        Body(Origin origin, GroupRun run, boolean counting, boolean spawned) {
            this.origin = origin;
            this.run = run;
            this.counting = counting;
            this.spawned = spawned;
        }
    }

    private final WaveSettings settings;
    private final TrickleSettings trickle;
    private final Random rng;
    private final DecimalFraction fraction;
    private final Map<Long, Body> alive = new HashMap<>();

    private long nextToken = 1;
    private long lastTick = Long.MIN_VALUE;
    private boolean stopped;

    private boolean fightStarted;
    private long nextTrickleTick;
    private int trickleAlive;

    private boolean wavesStarted;
    private GroupRun current;
    private int lastRolled = -1;
    private int waiting = -1;
    private int waveAlive;

    public WaveDirector(WaveSettings settings, TrickleSettings trickle, Random rng) {
        this.settings = settings;
        this.trickle = trickle;
        this.rng = rng;
        this.fraction = settings.fractionLeft();
    }

    /** The fight began on {@code tick}: the trickle's clock starts. A second call is ignored. */
    public void fightStarted(long tick) {
        clock(tick);
        if (stopped || fightStarted) return;
        fightStarted = true;
        nextTrickleTick = tick + trickle.intervalTicks();
    }

    /** Waves begin on {@code tick}: the first group is rolled, and released on the next {@link #tick}. Idempotent. */
    public void wavesStart(long tick) {
        clock(tick);
        if (stopped || wavesStarted) return;
        wavesStarted = true;
        waiting = roll();
    }

    /** The orders due on {@code tick}: a released group's first, then the trickle's. Empty when none, or stopped. */
    public List<SpawnOrder> tick(long tick) {
        clock(tick);
        if (stopped) return List.of();
        List<SpawnOrder> out = new ArrayList<>();
        if (wavesStarted) {
            if (waiting < 0 && current != null && fraction.atOrBelow(current.countingAlive(), current.countingSize())) {
                waiting = roll();
            }
            if (waiting >= 0 && waveAlive + settings.groups().get(waiting).totalCount() <= settings.maxAlive()) {
                release(waiting, out);
            }
        }
        if (fightStarted && tick >= nextTrickleTick) {
            int n = Math.min(trickle.perSpawn(), trickle.maxAlive() - trickleAlive);
            for (int i = 0; i < n; i++) {
                Token token = issue(new Body(Origin.TRICKLE, null, false, false));
                trickleAlive++;
                out.add(order(Kind.TRICKLE, null, settings.fodderMobId(), token));
            }
            long behind = (tick - nextTrickleTick) / trickle.intervalTicks();
            nextTrickleTick += (behind + 1) * trickle.intervalTicks();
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
     * No ground was found: the member never existed, and its group's counting size shrinks by one. False when the
     * token is not an ordered body still waiting to be placed.
     */
    public boolean failed(Token token) {
        Body b = alive.get(token.value());
        if (b == null || b.spawned) return false;
        alive.remove(token.value());
        free(b);
        if (b.counting) b.run.countingFailed++;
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
     * A body split from {@code parent} (a Phage splits when it dies, so the parent may already be gone). The child is
     * fight-owned, alive at once, counts toward {@code maxAlive} and toward no group's size or fraction (SEAT
     * PLACEHOLDER for Q27). Empty when stopped, or when this director never issued {@code parent}.
     */
    public Optional<Token> adopt(Token parent) {
        if (stopped || parent.value() < 1 || parent.value() >= nextToken) return Optional.empty();
        Token child = issue(new Body(Origin.ADOPTED, null, false, true));
        waveAlive++;
        return Optional.of(child);
    }

    /** No order is ever handed out again. Events are still accepted, so the snapshot stays true. */
    public void stop() {
        stopped = true;
    }

    public Snapshot snapshot() {
        return new Snapshot(
                current == null ? null : current.group.id(),
                current == null ? 0 : current.countingAlive(),
                current == null ? 0 : current.countingSize(),
                waveAlive,
                trickleAlive,
                waiting < 0 ? null : settings.groups().get(waiting).id(),
                stopped);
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

    private void release(int index, List<SpawnOrder> out) {
        WaveGroup group = settings.groups().get(index);
        GroupRun run = new GroupRun(group);
        for (WaveGroup.Member m : group.members()) {
            boolean counting = settings.counts(m.mobId());
            for (int i = 0; i < m.count(); i++) {
                Token token = issue(new Body(Origin.GROUP, run, counting, false));
                waveAlive++;
                if (counting) run.countingOrdered++;
                out.add(order(Kind.GROUP, group.id(), m.mobId(), token));
            }
        }
        current = run;
        waiting = -1;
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
        if (b.counting) b.run.countingGone++;
        return true;
    }

    private void free(Body b) {
        if (b.origin == Origin.TRICKLE) trickleAlive--;
        else waveAlive--;
    }

    private void clock(long tick) {
        if (tick < lastTick) {
            throw new IllegalArgumentException("ticks may not run backwards: " + tick + " after " + lastTick);
        }
        lastTick = tick;
    }
}
