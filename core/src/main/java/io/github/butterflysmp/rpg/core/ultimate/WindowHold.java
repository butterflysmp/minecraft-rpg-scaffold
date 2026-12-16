package io.github.butterflysmp.rpg.core.ultimate;

import java.util.UUID;

/**
 * ONE THING A WINDOW HOLDS OPEN (the seat's build brief, Solar Divergence part 2, W3, 2026-12-15): #560's reduction, the
 * bar, and the launch's modifier. {@link UltimateWindows} opens every hold when a window opens and closes every hold on
 * EVERY end, in one place each, so no end can leave one behind.
 */
public interface WindowHold {

    /** The window opened for {@code who}. */
    void open(UUID who, WindowContext ctx);

    /** The window ended for {@code who}, for {@code why}. Must be safe to call once per open. */
    void close(UUID who, UltimateWindow.End why);

    /** The window's state, re-sent every 2 ticks while it is open (W5). Most holds have nothing to refresh. */
    default void refresh(UUID who, UltimateWindow window) {
    }
}
