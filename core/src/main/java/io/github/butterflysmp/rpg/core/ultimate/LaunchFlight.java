package io.github.butterflysmp.rpg.core.ultimate;

import io.github.butterflysmp.rpg.core.build.SafeLanding;

import java.util.Locale;

/**
 * ONE LAUNCH, FROM THE JUMP TO THE LANDING (the seat's build brief, Solar Divergence part 2, PR 2, L4 to L6, 2026-12-15).
 * Pure: stepped once a tick with what the server reports, his ground contact and his feet's height.
 *
 * <ul>
 *   <li><b>RISING</b> from the launch. The float begins at the solver's apex tick ({@code risingTicks}), or as soon as he
 *       stops rising (a ceiling), whichever comes first (L4).</li>
 *   <li><b>FLOATING</b> for {@code floatTicks}, then <b>FALLING</b> normally (L5).</li>
 *   <li><b>LANDED</b> on the first ground contact after he was seen in the air, from any phase (L6). A ground reading
 *       before that is the take-off for {@link SafeLanding#TAKE_OFF_TICKS} ticks, as a leap's mark reads it.</li>
 *   <li>{@link #interrupted}: a teleport, a world change or a glide (R5, L5) ends the float, or stops one beginning; he
 *       falls normally and the landing is still read.</li>
 * </ul>
 * {@link #floatEnd} says why the float ended (null while it has not). The window's end, his death and his quit end the
 * flight whole, in {@code LaunchService}, and are not steps here.
 */
public record LaunchFlight(Phase phase, int ticks, int floatTicks, double lastY, boolean seenAir, End floatEnd) {

    public enum Phase { RISING, FLOATING, FALLING, LANDED }

    /** Why a float ended: its own run, a landing, an interruption, or the window's end ({@code LaunchService}). CRASH (part 3,
     * R11): his crash began, and the float's modifiers come off with it. */
    public enum End {
        FLOAT_TICKS, LANDED, TELEPORT, WORLD_CHANGE, GLIDE, WINDOW_END, CRASH;

        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** The launch, at the height his feet left from. */
    public static LaunchFlight launched(double y) {
        return new LaunchFlight(Phase.RISING, 0, 0, y, false, null);
    }

    public boolean floating() {
        return phase == Phase.FLOATING;
    }

    /** One tick. */
    public LaunchFlight step(boolean onGround, double y, int risingTicks, int floatLimit) {
        if (phase == Phase.LANDED) return this;
        int t = ticks + 1;
        boolean landed = onGround && (seenAir || t > SafeLanding.TAKE_OFF_TICKS);
        if (landed) {
            End end = phase == Phase.FLOATING ? End.LANDED : floatEnd;
            return new LaunchFlight(Phase.LANDED, t, floatTicks, y, seenAir, end);
        }
        boolean air = seenAir || !onGround;
        return switch (phase) {
            case RISING -> {
                boolean stoppedRising = seenAir && y <= lastY;
                yield t >= risingTicks || stoppedRising
                        ? new LaunchFlight(Phase.FLOATING, t, 0, y, air, null)
                        : new LaunchFlight(Phase.RISING, t, 0, y, air, null);
            }
            case FLOATING -> {
                int ft = floatTicks + 1;
                yield ft >= floatLimit
                        ? new LaunchFlight(Phase.FALLING, t, ft, y, air, End.FLOAT_TICKS)
                        : new LaunchFlight(Phase.FLOATING, t, ft, y, air, null);
            }
            case FALLING -> new LaunchFlight(Phase.FALLING, t, floatTicks, y, air, floatEnd);
            case LANDED -> this;
        };
    }

    /** A teleport, a world change or a glide: the float ends (or never begins), and he falls normally. */
    public LaunchFlight interrupted(End why) {
        if (phase == Phase.LANDED || phase == Phase.FALLING) return this;
        return new LaunchFlight(Phase.FALLING, ticks, floatTicks, lastY, seenAir, why);
    }
}
