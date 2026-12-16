package io.github.butterflysmp.rpg.core.ultimate;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * W5: THE BAR, one per player, shown while his window is open. This hold decides WHEN; the {@link BarSink} (the Paper
 * boss bar) decides how it looks. Shown at the open, re-sent every 2 ticks, and hidden on every end.
 */
public final class WindowBars implements WindowHold {

    /** Where a bar is drawn: the Paper side, a boss bar at the top of his screen. */
    public interface BarSink {
        void show(UUID who, String text, float progress, WindowContext ctx);

        void update(UUID who, String text, float progress);

        void hide(UUID who);
    }

    private final BarSink sink;
    private final Set<UUID> shown = ConcurrentHashMap.newKeySet();

    public WindowBars(BarSink sink) {
        this.sink = sink;
    }

    @Override
    public void open(UUID who, WindowContext ctx) {
        UltimateWindow fresh = UltimateWindow.open(ctx.spec().durationTicks(), ctx.spec().charges());
        shown.add(who);
        sink.show(who, fresh.barText(), fresh.barProgress(), ctx);
    }

    @Override
    public void refresh(UUID who, UltimateWindow window) {
        if (shown.contains(who)) sink.update(who, window.barText(), window.barProgress());
    }

    @Override
    public void close(UUID who, UltimateWindow.End why) {
        if (shown.remove(who)) sink.hide(who);
    }

    /** Is a bar shown for him? */
    public boolean shows(UUID who) {
        return shown.contains(who);
    }
}
