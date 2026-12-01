package io.github.butterflysmp.rpg.core.summon;

import java.util.OptionalDouble;

/**
 * ONE SUMMON, AS DECLARED IN {@code content/summons/<id>.yml} (D2, the seat's 3a, 2026-11-24). No summon id or weapon id
 * is named in Java; a weapon names its summon by a {@code type: summon} cast.
 *
 * <p><b>NO ELEMENT HERE (the seat's E1, 2026-11-24):</b> a summon's hit is in the WEAPON's element (D3), so the file
 * does not carry one and the loader refuses the key, so nobody authors it twice.
 *
 * <p><b>A SUMMON DECLARES ITS KIND (the Blaze Lantern brief's M2, the seat, 2026-12-01).</b> {@link Guard} is the wolf's
 * kind and the default (a file with no {@code kind:} key is a guard, as every summon file was before); {@link Sentry} is
 * the Blaze's. Each kind carries its OWN required numbers, none defaulted here, and the loader refuses a key of the other
 * kind. The guard's numbers are still read off this record by {@code guardRadius()} and its siblings, so
 * {@link SummonGuard} reads exactly what it read before; asking a sentry for one is a wiring defect and throws.
 *
 * <p>The guard's numbers, and whose they are: {@code health} and {@code damage} are the AUTHORED values, scaled by the
 * weapon's gear score at the cast (D3). {@code guardRadius} 8 and {@code triggerRadius} 30 are BEN's (D4);
 * {@code giveUpRange} 72 is BEN's (2026-11-26, the seat's G3: measured from the OWNER to the target; it replaced the 32 the
 * file called {@code chase_limit}). {@code teleportBack} (48), {@code attackCadenceTicks} (20) and
 * {@code damagedWindowTicks} (how long "a mob that damaged him" stays a reason to attack it) are SEAT PLACEHOLDERS, OPEN
 * FOR BEN; each is required in the file, with no default, so none is invented here.
 *
 * <p>{@code scale} is optional for any kind (the brief's M2): absent leaves the body's size as vanilla made it.
 *
 * <p>(A {@code record} is a small immutable class: Java writes its constructor and getters from the list. The block
 * after the header is the "compact constructor", which runs first and refuses a bad value. A {@code sealed interface}
 * lists every class allowed to implement it, so a {@code switch} over it is known to be complete.)
 */
public record SummonDefinition(String id, String entity, String name, double health, double damage,
                               OptionalDouble scale, Kind kind) {

    /** What a summon DOES: the wolf's guard, or the Blaze's sentry. */
    public sealed interface Kind permits Guard, Sentry {}

    /** THE GUARD (D4, G1 to G8): the wolf's numbers, as they always were. */
    public record Guard(double guardRadius, double triggerRadius, double giveUpRange, double teleportBack,
                        int attackCadenceTicks, int damagedWindowTicks) implements Kind {}

    /**
     * THE SENTRY (the Blaze Lantern brief's M2 to M5; the seat, 2026-12-01). Whose each number is:
     * <ul>
     *   <li>{@code shots} 3, {@code burstEveryTicks} 50 (counted from the burst's FIRST shot), {@code lostSightTicks} 20
     *       ("more than a second": dropped at the first decision with {@code now - lastSeen > 20}, addendum 1) and
     *       {@code preferRadius} 12 are BEN's.</li>
     *   <li>{@code range} 24, {@code shotGapTicks} 4, {@code boltSpeed} 1.2 blocks a tick (the old game's),
     *       {@code followRadius} 4 and {@code teleportBack} 16 are SEAT PLACEHOLDERS.</li>
     *   <li>{@code hoverHeight} (how far above his feet it holds itself), {@code hoverStandoff} (how far beside him, level)
     *       and {@code hoverSpeed} (its fastest flight, blocks a tick) are CC'S CALLS, SEAT PLACEHOLDERS.</li>
     *   <li>{@code boltTrail} and {@code shotVisual} are visual ids (the existing visuals form): the bolt's per-tick trail
     *       and what plays at the Blaze as each bolt leaves. SEAT PLACEHOLDERS.</li>
     * </ul>
     * All distances are measured FROM THE BLAZE except {@code followRadius}, {@code teleportBack} and the hover, which are
     * from HIM (the brief's M3 and M4).
     */
    public record Sentry(int shots, int burstEveryTicks, int shotGapTicks, int lostSightTicks, double preferRadius,
                         double range, double boltSpeed, double followRadius, double hoverHeight, double hoverStandoff,
                         double hoverSpeed, double teleportBack, String boltTrail, String shotVisual) implements Kind {

        /**
         * How many ticks a bolt flies before it ends: the fewest whole ticks at {@code boltSpeed} that cover {@code range}
         * (the brief's M5: "ended after 24 blocks travelled (20 ticks at 1.2)"). {@code 24 / 1.2} is not exactly 20 in
         * doubles, so a quotient within one millionth of a whole number IS that number, and only a real remainder rounds
         * up. Executed in {@code SummonSentryTest}.
         */
        public int boltLifetimeTicks() {
            double q = range / boltSpeed;
            long whole = Math.round(q);
            return (int) (Math.abs(q - whole) < 1e-6 ? whole : Math.ceil(q));
        }
    }

    /** THE WOLF'S CONSTRUCTOR, unchanged in shape: a guard with no scale, as every summon file was before the sentry. */
    public SummonDefinition(String id, String entity, String name, double health, double damage,
                            double guardRadius, double triggerRadius, double giveUpRange, double teleportBack,
                            int attackCadenceTicks, int damagedWindowTicks) {
        this(id, entity, name, health, damage, OptionalDouble.empty(),
                new Guard(guardRadius, triggerRadius, giveUpRange, teleportBack, attackCadenceTicks, damagedWindowTicks));
    }

    public SummonDefinition {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("a summon needs an id");
        if (entity == null || entity.isBlank()) throw new IllegalArgumentException("summon '" + id + "' names no entity");
        if (!(health > 0 && Double.isFinite(health))) {
            throw new IllegalArgumentException("summon '" + id + "' health must be more than 0, was " + health);
        }
        if (!(damage > 0 && Double.isFinite(damage))) {
            throw new IllegalArgumentException("summon '" + id + "' damage must be more than 0, was " + damage);
        }
        if (scale == null) throw new IllegalArgumentException("summon '" + id + "' scale must be present or empty, not null");
        if (scale.isPresent()) positive(id, "scale", scale.getAsDouble());
        if (kind == null) throw new IllegalArgumentException("summon '" + id + "' has no kind");
        switch (kind) {
            case Guard g -> checkGuard(id, g);
            case Sentry s -> checkSentry(id, s);
        }
    }

    private static void checkGuard(String id, Guard g) {
        positive(id, "guard_radius", g.guardRadius());
        positive(id, "trigger_radius", g.triggerRadius());
        positive(id, "give_up_range", g.giveUpRange());
        positive(id, "teleport_back", g.teleportBack());
        positive(id, "attack_cadence_ticks", g.attackCadenceTicks());
        positive(id, "damaged_window_ticks", g.damagedWindowTicks());
        // The seat's D4: a give-up range below the trigger radius would make Ben's "targets the caster within 30" false.
        if (g.giveUpRange() < g.triggerRadius()) {
            throw new IllegalArgumentException("summon '" + id + "' give_up_range " + g.giveUpRange()
                    + " is below its trigger_radius " + g.triggerRadius() + ": it could never reach a mob it must attack");
        }
        if (g.teleportBack() <= g.guardRadius()) {
            throw new IllegalArgumentException("summon '" + id + "' teleport_back " + g.teleportBack()
                    + " must be beyond its guard_radius " + g.guardRadius());
        }
    }

    private static void checkSentry(String id, Sentry s) {
        positive(id, "burst_shots", s.shots());
        positive(id, "burst_every_ticks", s.burstEveryTicks());
        positive(id, "shot_gap_ticks", s.shotGapTicks());
        positive(id, "lost_sight_ticks", s.lostSightTicks());
        positive(id, "prefer_radius", s.preferRadius());
        positive(id, "range", s.range());
        positive(id, "bolt_speed", s.boltSpeed());
        positive(id, "follow_radius", s.followRadius());
        positive(id, "hover_standoff", s.hoverStandoff());
        positive(id, "hover_speed", s.hoverSpeed());
        positive(id, "teleport_back", s.teleportBack());
        if (!(s.hoverHeight() >= 0 && Double.isFinite(s.hoverHeight()))) {
            throw new IllegalArgumentException("summon '" + id + "' hover_height must be 0 or more, was " + s.hoverHeight());
        }
        // A burst must end before the next may start, or "every 50 from the first shot" would cut a burst short.
        if ((long) (s.shots() - 1) * s.shotGapTicks() >= s.burstEveryTicks()) {
            throw new IllegalArgumentException("summon '" + id + "' burst of " + s.shots() + " shots " + s.shotGapTicks()
                    + " apart does not end before the next burst, " + s.burstEveryTicks() + " ticks after its first");
        }
        if (s.preferRadius() > s.range()) {
            throw new IllegalArgumentException("summon '" + id + "' prefer_radius " + s.preferRadius()
                    + " is beyond its range " + s.range() + ": nothing it prefers could be shot");
        }
        // Its hover point must lie inside its follow radius, and the snap back beyond it, or it would teleport at rest.
        double hover = Math.hypot(s.hoverStandoff(), s.hoverHeight());
        if (hover > s.followRadius()) {
            throw new IllegalArgumentException("summon '" + id + "' hover point " + hover + " from him is beyond its"
                    + " follow_radius " + s.followRadius());
        }
        if (s.teleportBack() <= s.followRadius()) {
            throw new IllegalArgumentException("summon '" + id + "' teleport_back " + s.teleportBack()
                    + " must be beyond its follow_radius " + s.followRadius());
        }
        if (s.boltTrail() == null || s.boltTrail().isBlank()) {
            throw new IllegalArgumentException("summon '" + id + "' names no bolt_trail");
        }
        if (s.shotVisual() == null || s.shotVisual().isBlank()) {
            throw new IllegalArgumentException("summon '" + id + "' names no shot_visual");
        }
    }

    /**
     * S1 (the Mini Golem Seeds brief, 2026-12-01): the eye height a bolt of this summon leaves from, above its feet: the
     * body's UNSCALED eye (read once at the spawn, before the scale is set) x the declared scale. READ: the server's cached
     * eye height stays unscaled through the body's first tick ({@code refreshDirtyAttributes} runs at the END of
     * {@code LivingEntity.tick}, after the goals), so reading it there sent the Blaze's first bolt from 204.03, not 203.26.
     * Executed in {@code SummonEyeHeightTest}.
     */
    public double eyeHeight(double unscaledEye) {
        return unscaledEye * (scale.isPresent() ? scale.getAsDouble() : 1.0);
    }

    /** The guard's numbers. A sentry has none: asking is a wiring defect, said by name. */
    public Guard guard() {
        if (kind instanceof Guard g) return g;
        throw new IllegalStateException("summon '" + id + "' is a " + kind.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT)
                + ", not a guard: it has no guard numbers");
    }

    /** The sentry's numbers. A guard has none: asking is a wiring defect, said by name. */
    public Sentry sentry() {
        if (kind instanceof Sentry s) return s;
        throw new IllegalStateException("summon '" + id + "' is a guard, not a sentry: it has no sentry numbers");
    }

    public double guardRadius() { return guard().guardRadius(); }

    public double triggerRadius() { return guard().triggerRadius(); }

    public double giveUpRange() { return guard().giveUpRange(); }

    public double teleportBack() { return guard().teleportBack(); }

    public int attackCadenceTicks() { return guard().attackCadenceTicks(); }

    public int damagedWindowTicks() { return guard().damagedWindowTicks(); }

    private static void positive(String id, String key, double v) {
        if (!(v > 0 && Double.isFinite(v))) {
            throw new IllegalArgumentException("summon '" + id + "' " + key + " must be more than 0, was " + v);
        }
    }
}
