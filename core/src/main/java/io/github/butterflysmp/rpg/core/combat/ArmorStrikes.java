package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.weapon.ArmorStrike;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

/**
 * WHEN A SET'S STRIKE FIRES AND WHOM IT STRIKES, decided purely against an injected tick (the seat's A4, 2026-12-03, the
 * Wither Rot brief). Paper reads the bodies near him on his own thread and applies what this returns; nothing here knows
 * a server exists.
 *
 * <h2>The clock (A4: ONE per wearer, shared by every tier)</h2>
 *
 * <ul>
 *   <li><b>{@link #arm}</b>: with no live strike the clock is EMPTY. Going from none to one (putting the set on, joining,
 *       respawning, leaving spectator) sets {@code lastStrike} to now, so it starts ON COOLDOWN (SEAT PLACEHOLDER, OPEN FOR
 *       BEN). While a strike stays live the clock is kept as it is, so changing between 2 and 4 pieces never grants an
 *       early strike: the new tier's cooldown is measured from the same {@code lastStrike}.</li>
 *   <li><b>{@link #ready}</b>: {@code now - lastStrike >= cooldown} of the LIVE tier.</li>
 *   <li>Ready with no first target in reach: nothing fires and it STAYS ready; the next pass asks again.</li>
 * </ul>
 *
 * <h2>Whom (A4)</h2>
 *
 * <ul>
 *   <li><b>THE FIRST TARGET</b> (Ben: "Only at mobs that are targeting you or that you've hit"): the CLOSEST body within
 *       {@code radius} of HIM that is targeting him now, or that he damaged within {@code hitMemoryTicks}, and that the
 *       one table lets this strike harm ({@link MobHostility#harms} on {@link MobHostility.PvpPath#ARMOR_STRIKE}: never a
 *       player, never a summon, never a passive body). Alive. A body that is neither targeting him nor hit by him is
 *       never a first target, hostile or not.</li>
 *   <li><b>THE CHAIN</b>: from the LAST body struck, the closest not-yet-struck body within {@code jumpRange} of IT that
 *       the same table admits; up to {@code maxTargets} in all. A chained body need not be targeting him and may lie
 *       beyond {@code radius} of him (Ben: "Chains can exceed this range").</li>
 *   <li>Distances are between positions (feet), in 3D, inclusive at the edge. A tie keeps the order the bodies were
 *       given in (a stable sort), so the result is deterministic for a given read.</li>
 * </ul>
 */
public final class ArmorStrikes {

    private ArmorStrikes() {}

    /**
     * One body near him, as the server read it on its own thread.
     *
     * @param targetsHim its target is him, now
     * @param hitAt      the tick he last damaged it, if he has within the record's keep ({@link PlayerHits})
     * @param allied     the allegiance port's answer for (him, it); read by the table's PLAYER cell only
     * @param friend     the friendship port's answer for (him, it) (Friends piece 2, 2026-12-21); read by the table's
     *                   PLAYER cell only
     */
    public record Body(UUID id, MobHostility.Side side, Vec3 position, boolean alive, boolean passive, boolean allied,
                       boolean friend, boolean targetsHim, OptionalLong hitAt) {}

    /** Why the first target qualified: it is targeting him (checked first), or he hit it. */
    public enum Why { TARGETING, HIT }

    /** What one strike struck: the first body's reason, and every body struck, IN ORDER, the first first. */
    public record Struck(Why why, List<Body> bodies) {

        public Body first() {
            return bodies.getFirst();
        }
    }

    /** The clock after this pass: empty with no live strike; armed at now on the pass that first sees one. */
    public static OptionalLong arm(OptionalLong lastStrike, boolean strikeLive, long now) {
        if (!strikeLive) return OptionalLong.empty();
        return lastStrike.isPresent() ? lastStrike : OptionalLong.of(now);
    }

    public static boolean ready(long lastStrike, ArmorStrike live, long now) {
        return now - lastStrike >= live.cooldownTicks();
    }

    /** May this strike land on this body at all? The one table, on the strike's own path. */
    static boolean admitted(Body b) {
        return b.alive() && MobHostility.harms(MobHostility.ENGINE_ATTACKER, b.side(), false, b.passive(), b.allied(),
                b.friend(), MobHostility.PvpPath.ARMOR_STRIKE);
    }

    /** The first target's reason, or empty when it is neither targeting him nor hit by him within the memory. */
    static Optional<Why> why(Body b, ArmorStrike s, long now) {
        if (b.targetsHim()) return Optional.of(Why.TARGETING);
        if (b.hitAt().isPresent() && now - b.hitAt().getAsLong() <= s.hitMemoryTicks()) return Optional.of(Why.HIT);
        return Optional.empty();
    }

    /**
     * The whole strike, if one has a first target: the first body and the chain behind it. Asked only when
     * {@link #ready}; empty means nothing fires and the clock stays ready.
     *
     * @param him    his position (feet), the centre of {@code radius}
     * @param himId  never struck, whatever the bodies say
     * @param bodies every body the server read near him, in any order; this decides who qualifies
     */
    public static Optional<Struck> strike(Vec3 him, UUID himId, ArmorStrike s, List<Body> bodies, long now) {
        Body first = null;
        Why firstWhy = null;
        double best = Double.POSITIVE_INFINITY;
        double r2 = s.radius() * s.radius();
        for (Body b : bodies) {
            if (b.id().equals(himId) || !admitted(b)) continue;
            Optional<Why> why = why(b, s, now);
            if (why.isEmpty()) continue;
            double d2 = b.position().distanceSquared(him);
            if (d2 > r2 || d2 >= best) continue;   // strictly closer replaces, so a tie keeps the first given
            first = b;
            firstWhy = why.get();
            best = d2;
        }
        if (first == null) return Optional.empty();
        return Optional.of(new Struck(firstWhy, chain(first, himId, s, bodies)));
    }

    /** The first body, then each link: the closest admitted, not-yet-struck body within the jump range of the last. */
    static List<Body> chain(Body first, UUID himId, ArmorStrike s, List<Body> bodies) {
        List<Body> struck = new ArrayList<>();
        struck.add(first);
        double j2 = s.jumpRange() * s.jumpRange();
        while (struck.size() < s.maxTargets()) {
            Body last = struck.getLast();
            Body next = null;
            double best = Double.POSITIVE_INFINITY;
            for (Body b : bodies) {
                if (b.id().equals(himId) || !admitted(b) || contains(struck, b)) continue;
                double d2 = b.position().distanceSquared(last.position());
                if (d2 > j2 || d2 >= best) continue;
                next = b;
                best = d2;
            }
            if (next == null) break;
            struck.add(next);
        }
        return List.copyOf(struck);
    }

    private static boolean contains(List<Body> struck, Body b) {
        for (Body s : struck) if (s.id().equals(b.id())) return true;
        return false;
    }

    /**
     * The one trace line per strike, by NAMED FIELDS (A5): its tier (the count the live entry needs), the damage, the
     * first target and why, and every body struck in order. {@code struck=} lists ids comma-separated, the first first.
     */
    public static String line(String player, int tier, ArmorStrike s, Struck struck, long tick) {
        StringBuilder ids = new StringBuilder();
        for (Body b : struck.bodies()) {
            if (!ids.isEmpty()) ids.append(',');
            ids.append(b.id());
        }
        return "ARMORSTRIKE player=" + player + " tier=" + tier + " damage=" + num(s.damage()) + " element="
                + s.element() + " first=" + struck.first().id() + " why=" + struck.why().name().toLowerCase(
                java.util.Locale.ROOT) + " count=" + struck.bodies().size() + " struck=" + ids + " tick=" + tick;
    }

    /** A6: one kink per this many blocks of a link (SEAT PLACEHOLDER; Ben judges the look by eye). */
    public static final double BOLT_STEP = 1.5;
    /** A6: how far a kink may stray from the straight line, each axis, in blocks (SEAT PLACEHOLDER). */
    public static final double BOLT_JITTER = 0.35;

    /**
     * A6 (the look, Ben: "from the player, not the sky"): the corner points of a JAGGED bolt from {@code from} to
     * {@code to}. The two ends are exact; every interior point lies on the straight line at an even spacing of at most
     * {@link #BOLT_STEP}, moved by up to {@link #BOLT_JITTER} on each axis. A link shorter than one step is straight. The
     * jitter is a LOOK only: it decides nothing.
     */
    public static List<Vec3> bolt(Vec3 from, Vec3 to, java.util.random.RandomGenerator random) {
        double length = Math.sqrt(from.distanceSquared(to));
        int segments = Math.max(1, (int) Math.ceil(length / BOLT_STEP));
        List<Vec3> points = new ArrayList<>(segments + 1);
        points.add(from);
        for (int i = 1; i < segments; i++) {
            double t = (double) i / segments;
            points.add(new Vec3(
                    from.x() + (to.x() - from.x()) * t + jitter(random),
                    from.y() + (to.y() - from.y()) * t + jitter(random),
                    from.z() + (to.z() - from.z()) * t + jitter(random)));
        }
        points.add(to);
        return List.copyOf(points);
    }

    private static double jitter(java.util.random.RandomGenerator random) {
        return (random.nextDouble() * 2 - 1) * BOLT_JITTER;
    }

    private static String num(double v) {
        return v == Math.rint(v) && Math.abs(v) < 1e15 ? Long.toString((long) v)
                : String.format(java.util.Locale.ROOT, "%.3f", v);
    }
}
