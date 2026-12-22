package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindow;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * THE RING'S GEOMETRY AND ITS CLOCK, PURE (Inferno, the seat's I5, I6 and I8, 2026-12-22). Every figure comes from the
 * {@link CastSpec.Orbit} the content authored; nothing here is a number of its own. {@code t} counts ticks from the cast
 * (0 at the cast, {@code durationTicks} at the end).
 *
 * <ul>
 *   <li>The radius: {@code start - (start - end) x t / duration}, steady, held at {@code start} before 0 and {@code end}
 *       after the duration.</li>
 *   <li>Body {@code i}: angle {@code 2 pi (i / count + t / turnTicks)}, on a level circle of that radius about his feet,
 *       {@code heightBlocks} up. The angle grows from east (+x) toward south (+z): clockwise seen from above.</li>
 *   <li>A damage tick: every {@code intervalTicks} from the cast, the first AT {@code intervalTicks} (not at the cast),
 *       the last at or before the duration.</li>
 *   <li>Inside: the horizontal distance from his feet at most the radius at that tick, the edge included: Smolder's own
 *       {@code d <= radius} ({@link PulseFront#reachTick}).</li>
 * </ul>
 */
public final class OrbitRing {

    private OrbitRing() {}

    /** The ring's radius {@code t} ticks from the cast. */
    public static double radiusAt(int t, CastSpec.Orbit spec) {
        if (t <= 0) return spec.startRadius();
        if (t >= spec.durationTicks()) return spec.endRadius();
        return spec.startRadius() - (spec.startRadius() - spec.endRadius()) * t / spec.durationTicks();
    }

    /** Body {@code i}'s angle in radians {@code t} ticks from the cast. */
    public static double angle(int i, int t, CastSpec.Orbit spec) {
        return 2 * Math.PI * ((double) i / spec.count() + (double) t / spec.turnTicks());
    }

    /** Every body's point {@code t} ticks from the cast, about his {@code feet}, body 0 first. */
    public static List<Vec3> positions(Vec3 feet, int t, CastSpec.Orbit spec) {
        double r = radiusAt(t, spec);
        double y = feet.y() + spec.heightBlocks();
        List<Vec3> out = new ArrayList<>(spec.count());
        for (int i = 0; i < spec.count(); i++) {
            double a = angle(i, t, spec);
            out.add(new Vec3(feet.x() + r * Math.cos(a), y, feet.z() + r * Math.sin(a)));
        }
        return out;
    }

    /** Whether tick {@code t} strikes. */
    public static boolean isDamageTick(int t, CastSpec.Orbit spec) {
        return t >= spec.intervalTicks() && t <= spec.durationTicks() && t % spec.intervalTicks() == 0;
    }

    /** Every damage tick, in order. */
    public static List<Integer> damageTicks(CastSpec.Orbit spec) {
        List<Integer> out = new ArrayList<>();
        for (int t = spec.intervalTicks(); t <= spec.durationTicks(); t += spec.intervalTicks()) out.add(t);
        return out;
    }

    /** Whether a body {@code horizontal} blocks from his feet is inside a ring of {@code radius}. */
    public static boolean inside(double horizontal, double radius) {
        return horizontal <= radius;
    }

    /** Whether the flash is drawn on tick {@code t}: every {@code flashEveryTicks} from the cast, when there is one. */
    public static boolean flashes(int t, CastSpec.Orbit spec) {
        return spec.flash() != null && t >= 0 && t % spec.flashEveryTicks() == 0;
    }

    /** The bar's text: the ability's plain name, three spaces, the seconds left (Solar Divergence's own arithmetic). */
    public static String barText(String name, int ticksLeft) {
        return name + "   " + UltimateWindow.secondsText(ticksLeft);
    }

    /** The bar's fill: the time left over the duration. */
    public static float barProgress(int ticksLeft, int durationTicks) {
        return Math.max(0, ticksLeft) / (float) durationTicks;
    }

    // ------------------------------------------------------------------------------------------------ the trace (I12)

    /** {@code <LABEL> cast player=<name> bodies=<n> radius=<r> tick=<n>}: the cast. */
    public static String castLine(String label, String player, int bodies, double radius, long tick) {
        return String.format(Locale.ROOT, "%s cast player=%s bodies=%d radius=%.3f tick=%d", label, player, bodies, radius,
                tick);
    }

    /** {@code <LABEL> tick t=<t> radius=<r> struck=<n> player=<name> tick=<n>}: one damage tick. */
    public static String tickLine(String label, String player, int t, double radius, int struck, long tick) {
        return String.format(Locale.ROOT, "%s tick t=%d radius=%.3f struck=%d player=%s tick=%d", label, t, radius, struck,
                player, tick);
    }

    /** {@code <LABEL> end player=<name> t=<t> cause=<cause> tick=<n>}: the end, and why. */
    public static String endLine(String label, String player, int t, String cause, long tick) {
        return label + " end player=" + player + " t=" + t + " cause=" + cause + " tick=" + tick;
    }

    /** The name a line gives a caster the port cannot name: his id. */
    public static String nameOr(String name, UUID id) {
        return name == null ? id.toString() : name;
    }
}
