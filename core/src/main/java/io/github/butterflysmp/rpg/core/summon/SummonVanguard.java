package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * THE VANGUARD'S BODY, decided purely (the Mini Golem Seeds brief's G4 to G6, the seat, 2026-12-01). The third kind,
 * beside {@link SummonGuard} and {@link SummonSentry}, both untouched; nothing here names a golem.
 *
 * <p><b>WHOM IT FIGHTS IS NOT DECIDED HERE.</b> It is {@link SummonGuard#decide} on {@link #guardView} (G3; Ben's
 * "6. A"): directed; else a mob that damaged him inside the window; else a mob targeting him inside the threat radius;
 * held until dead, gone, beyond give-up, or a strictly higher tier. One exception, for a vanguard with NO BOLT only
 * ({@link #decide}, 2026-12-24): it leaves a far mob it could only stand in front of for one in reach of him. Beyond that
 * this class decides only what the body DOES with the target held.
 *
 * <p><b>THREE STANCES</b> (every radius FROM HIM, Ben's "within 12 blocks of the player"):
 * <ul>
 *   <li>{@code IDLE}, no target: beyond the guard radius of him it walks back; else it stands.</li>
 *   <li>{@code SCREEN}, a target he did not order, more than the melee radius from him: it walks to
 *       {@link #screenPoint} and, if it has a bolt, fires bolts ({@link #bolt}); it does not approach the mob. One with no
 *       bolt only stands there, and only while no mob it may fight is within the melee radius of him.</li>
 *   <li>{@code CHARGE}, his order at any distance (Ben's "7. Yes"), or a target within the melee radius of him: it paths
 *       to the mob and, in reach, strikes every melee cadence ({@link #melee}). No bolts. A charge he did not order ends,
 *       back to SCREEN, when the mob is beyond the melee leave radius of him.</li>
 * </ul>
 *
 * <p><b>TIME-BASED</b>: the goal runs on every other server tick (READ, GATE-blaze-lantern's notes), so the bolt and the
 * melee are decided against {@code now} and the tick of the last one, never by counting calls.
 */
public final class SummonVanguard {

    private SummonVanguard() {}

    public enum Stance {
        IDLE, SCREEN, CHARGE;

        public String token() { return name().toLowerCase(Locale.ROOT); }
    }

    /** The target the guard holds, where it stands, and whether it is his order. */
    public record Target(UUID id, Vec3 position, boolean directed) {}

    /** What the body does this decision: stand; walk back toward him; walk to {@code point}; path to the target. */
    public enum Move { STAND, RETURN, WALK, PATH }

    /** {@code point}: the screening point (SCREEN only, present whether it walks or stands there). */
    public record Body(Move move, Optional<Vec3> point) {}

    /** Before any bolt or hit: so long ago that the first may come at once. */
    public static final long NEVER = Long.MIN_VALUE / 4;

    /**
     * CC'S CALL: within 1.0 block of its screening point it stands (so the pathfinder is not re-asked for a point it is
     * already on). Alternative: a content key. Kept in Java: it shapes the approach, not a rule Ben states.
     */
    public static final double ARRIVE = 1.0;

    /** CC'S CALL: in reach at 2.0 blocks, feet to feet (the wolf's {@code SummonGoal.REACH}). */
    public static final double REACH = 2.0;

    /** G3: the definition the guard's decision is called with: this summon's own numbers, as a guard's. */
    public static SummonDefinition guardView(SummonDefinition def) {
        return new SummonDefinition(def.id(), def.entity(), def.name(), def.health(), def.damage(), def.scale(),
                def.vanguard().asGuard());
    }

    /**
     * WHOM IT HOLDS NOW: the guard's decision ({@link SummonGuard#decide} on {@link #guardView}), and for a vanguard that has
     * NO BOLT one rule more (the seat's amendment A1.1 to the Overgrown Totem's brief, 2026-12-24; OPEN FOR BEN).
     *
     * <p><b>THE RULE.</b> It has no way to hurt a mob it only SCREENS, so it does not stay on one while another is in reach of
     * him: when the mob the guard names is not his order and would be screened, any mob the guard would accept that is within
     * the melee radius of him takes the hold at once, whatever the two tiers. The guard itself picks among several, asked over
     * those mobs alone. With none in reach, the guard's decision stands. A mob it is ALREADY charging counts as in reach until
     * the charge rule ends ({@link #stance}, the leave radius), so a far mob that hits him again does not take it back: the
     * two never alternate.
     *
     * <p><b>WHY HERE.</b> {@link SummonGuard#decide} serves every guarding summon and is untouched; this method is asked by the
     * vanguard's goal alone, and returns the guard's own decision first thing for one that has a bolt.
     *
     * @param held           what it held, {@code previous} and {@code previousTarget} its last stance and that stance's target
     */
    public static SummonGuard.Decision decide(SummonDefinition.Vanguard v, SummonDefinition guardView, Vec3 him, Vec3 at,
                                              Optional<UUID> directed, Optional<SummonGuard.Held> held, Stance previous,
                                              Optional<UUID> previousTarget, List<SummonGuard.Candidate> candidates, long now) {
        SummonGuard.Decision d = SummonGuard.decide(guardView, him, at, directed, held, candidates, now);
        if (v.bolt().isPresent()) return d;
        if (stanceOn(v, him, d.held(), candidates, previous, previousTarget) != Stance.SCREEN) return d;
        Optional<SummonGuard.Held> charging = held.filter(h ->
                stanceOn(v, him, Optional.of(h), candidates, previous, previousTarget) == Stance.CHARGE);
        List<SummonGuard.Candidate> inReach = candidates.stream().filter(c -> distance(c.position(), him) <= v.meleeRadius()
                || charging.isPresent() && charging.get().id().equals(c.id())).toList();
        SummonGuard.Decision near = SummonGuard.decide(guardView, him, at, Optional.empty(), charging, inReach, now);
        if (near.held().isEmpty()) return d;
        SummonGuard.Change change = near.change();
        Optional<SummonGuard.Why> from = near.from();
        if (charging.isEmpty() && d.change() != SummonGuard.Change.ACQUIRED) {   // it lets go of the one it screened
            change = SummonGuard.Change.SWITCHED;
            from = d.from().or(() -> Optional.of(d.why()));
        }
        return new SummonGuard.Decision(near.held(), change, from, d.dropped(), d.clearDirected(), d.teleport());
    }

    /** The stance it would take on {@code held}, where that mob now stands; IDLE for nothing, or a mob no longer there. */
    private static Stance stanceOn(SummonDefinition.Vanguard v, Vec3 him, Optional<SummonGuard.Held> held,
                                   List<SummonGuard.Candidate> candidates, Stance previous, Optional<UUID> previousTarget) {
        Optional<Target> target = held.flatMap(h -> candidates.stream().filter(c -> c.id().equals(h.id())).findFirst()
                .map(c -> new Target(h.id(), c.position(), h.tier() == SummonGuard.Why.DIRECTED)));
        return stance(v, him, target, previous, previousTarget);
    }

    /**
     * G4: the stance for the target held now. {@code previous} and {@code previousTarget}: the last decision's stance and
     * target. CC'S CALL: the leave radius keeps a charge only on THE SAME mob; a new mob between the radii is screened.
     */
    public static Stance stance(SummonDefinition.Vanguard v, Vec3 him, Optional<Target> target, Stance previous,
                                Optional<UUID> previousTarget) {
        if (target.isEmpty()) return Stance.IDLE;
        Target t = target.get();
        if (t.directed()) return Stance.CHARGE;
        double d = distance(t.position(), him);
        if (d <= v.meleeRadius()) return Stance.CHARGE;
        if (previous == Stance.CHARGE && previousTarget.equals(Optional.of(t.id())) && d <= v.meleeLeaveRadius()) {
            return Stance.CHARGE;
        }
        return Stance.SCREEN;
    }

    /**
     * G4: where it stands to screen him. On the line from him toward the target, LEVEL at his feet (CC'S CALL: it walks;
     * the pathfinder finds the ground), {@code min(screenDistance, half his flat distance to the target)} from him, and
     * never beyond the guard radius. A target straight above him: his feet.
     */
    public static Vec3 screenPoint(SummonDefinition.Vanguard v, Vec3 him, Vec3 target) {
        double dx = target.x() - him.x();
        double dz = target.z() - him.z();
        double flat = Math.hypot(dx, dz);
        if (flat < 1e-6) return him;
        double s = Math.min(Math.min(v.screenDistance(), flat / 2), v.guardRadius());
        return new Vec3(him.x() + dx * s / flat, him.y(), him.z() + dz * s / flat);
    }

    /** G4: what the body does in this stance. IDLE walks back only STRICTLY beyond the guard radius (8.0 stands). */
    public static Body body(SummonDefinition.Vanguard v, Vec3 him, Vec3 at, Optional<Target> target, Stance stance) {
        return switch (stance) {
            case IDLE -> new Body(distance(at, him) > v.guardRadius() ? Move.RETURN : Move.STAND, Optional.empty());
            case SCREEN -> {
                Vec3 point = screenPoint(v, him, target.orElseThrow().position());
                yield new Body(distance(at, point) > ARRIVE ? Move.WALK : Move.STAND, Optional.of(point));
            }
            case CHARGE -> new Body(Move.PATH, Optional.empty());
        };
    }

    /**
     * G5: a bolt now? Only in SCREEN, the target within the bolt range OF IT and in its sight, and no sooner than
     * {@code boltEveryTicks} after its last; the first as soon as it may. Never for a vanguard that has no bolt (the
     * Overgrown Totem's brief, 2026-12-23, K1): it stands on its screening point and does the far mob no harm, until a mob
     * comes within the melee radius of him and it charges that one ({@link #decide}).
     */
    public static boolean bolt(SummonDefinition.Vanguard v, Stance stance, double toTarget, boolean inSight, long lastBolt,
                               long now) {
        if (v.bolt().isEmpty()) return false;
        return stance == Stance.SCREEN && toTarget <= v.boltRange() && inSight && now - lastBolt >= v.boltEveryTicks();
    }

    /**
     * The melee hit's push AWAY from it (the Overgrown Totem's brief, 2026-12-23, K2): the level unit direction from
     * {@code at}, its feet, to {@code victim}'s, whatever their heights. Empty when the file authors no {@code knock_back}, and
     * when the mob is straight above or below it, where no direction is away.
     */
    public static Optional<Vec3> knockBackDirection(SummonDefinition.Vanguard v, Vec3 at, Vec3 victim) {
        if (v.knockBack().isEmpty()) return Optional.empty();
        Vec3 flat = new Vec3(victim.x() - at.x(), 0, victim.z() - at.z());
        return flat.length() < 1e-6 ? Optional.empty() : Optional.of(flat.normalize());
    }

    /** G6: a melee hit now? Only in CHARGE, within {@link #REACH} of the target, no sooner than the cadence after the last. */
    public static boolean melee(SummonDefinition.Vanguard v, Stance stance, double toTarget, long lastHit, long now) {
        return stance == Stance.CHARGE && toTarget <= REACH && now - lastHit >= v.meleeCadenceTicks();
    }

    /** G6: what a bolt sends: the summon's damage (authored x cast score / 100) x the bolt fraction. */
    public static double boltAmount(SummonDefinition.Vanguard v, SummonStore.Summon s) {
        return s.damage() * v.boltFraction();
    }

    /** G6: the bolt's term before the score, for its hit line: the authored damage x the bolt fraction. */
    public static double boltAuthored(SummonDefinition.Vanguard v, SummonDefinition def) {
        return def.damage() * v.boltFraction();
    }

    static double distance(Vec3 a, Vec3 b) {
        return Math.sqrt(a.distanceSquared(b));
    }
}
