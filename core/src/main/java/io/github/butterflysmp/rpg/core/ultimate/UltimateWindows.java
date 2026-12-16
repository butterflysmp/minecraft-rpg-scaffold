package io.github.butterflysmp.rpg.core.ultimate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * EVERY PLAYER'S OPEN WINDOW (the seat's build brief, Solar Divergence part 2, W2, W3, W6, 2026-12-15). Per player, in
 * memory, never saved; one per server.
 *
 * <p><b>ONE PLACE OPENS AND ONE PLACE CLOSES (W3).</b> {@link #open} opens every {@link WindowHold}, in order. Every event
 * goes through one step, and when the machine says the window ended, that step removes it and closes every hold, in
 * reverse order. A hold that throws on close does not stop the others closing. So no end can leave a hold behind: the
 * reduction, the bar, and the launch's modifier are opened and closed together.
 *
 * <p><b>THREADING.</b> Every event for a player arrives on his own thread: the stone's input, his jump, his landing, his
 * death and quit events, and his tick task. The map is concurrent only because different players live on different
 * regions under Folia.
 */
public final class UltimateWindows {

    private record Live(UltimateWindow window, WindowContext ctx, String name) {}

    private final List<WindowHold> holds;
    private final Consumer<String> trace;
    private final Map<UUID, Live> live = new ConcurrentHashMap<>();

    /**
     * @param holds what every window holds open, opened in this order and closed in reverse
     * @param trace the W6 lines; the caller gates them on the trace switch
     */
    public UltimateWindows(List<WindowHold> holds, Consumer<String> trace) {
        this.holds = List.copyOf(holds);
        this.trace = trace;
    }

    /** The cast: opens his window and every hold. False, and nothing opened, if one is already open. */
    public boolean open(UUID who, String name, WindowContext ctx) {
        UltimateWindow fresh = UltimateWindow.open(ctx.spec().durationTicks(), ctx.spec().charges());
        if (live.putIfAbsent(who, new Live(fresh, ctx, name)) != null) return false;
        for (WindowHold hold : holds) hold.open(who, ctx);
        trace.accept("WINDOW open player=" + name + " ability=" + ctx.abilityId() + " charges=" + fresh.chargesLeft());
        return true;
    }

    public boolean isOpen(UUID who) {
        return live.containsKey(who);
    }

    public Optional<UltimateWindow> window(UUID who) {
        return Optional.ofNullable(live.get(who)).map(Live::window);
    }

    public Optional<WindowContext> context(UUID who) {
        return Optional.ofNullable(live.get(who)).map(Live::ctx);
    }

    /** R4: may a right click fire now? */
    public boolean canFire(UUID who) {
        return window(who).map(UltimateWindow::canFire).orElse(false);
    }

    public void launched(UUID who) {
        step(who, UltimateWindow::launched, false);
    }

    public void landed(UUID who) {
        step(who, UltimateWindow::landed, false);
    }

    /** A right click asking to fire: true, and one charge spent, only when the window answers fire. */
    public boolean fire(UUID who) {
        if (!canFire(who)) return false;
        step(who, UltimateWindow::fire, false);
        return true;
    }

    public void attackEnded(UUID who, UltimateWindow.AttackEnd how) {
        step(who, w -> w.attackEnded(how), false);
    }

    /** One tick of his clock. The bar is re-sent on every second tick (W5). */
    public void tick(UUID who) {
        step(who, UltimateWindow::tick, true);
    }

    /** An exit for one player: death or quit. */
    public void exit(UUID who, UltimateWindow.End why) {
        step(who, w -> w.exit(why), false);
    }

    /** An exit for everyone: the plugin's disable. */
    public void exitAll(UltimateWindow.End why) {
        for (UUID who : List.copyOf(live.keySet())) exit(who, why);
    }

    private void step(UUID who, UnaryOperator<UltimateWindow> event, boolean clock) {
        Live before = live.get(who);
        if (before == null) return;
        UltimateWindow next = event.apply(before.window());
        if (next == before.window()) return;
        if (!next.ended()) {
            live.replace(who, before, new Live(next, before.ctx(), before.name()));
            if (clock && next.elapsed() % 2 == 0) {
                for (WindowHold hold : holds) hold.refresh(who, next);
            }
            return;
        }
        if (!live.remove(who, before)) return;   // another step ended it first
        trace.accept("WINDOW end player=" + before.name() + " ability=" + before.ctx().abilityId()
                + " charges=" + next.chargesLeft() + " reason=" + next.end().token());
        closeAll(who, next.end());
    }

    /** Every hold, in reverse order; one that throws does not stop the rest, and the first failure is rethrown after. */
    private void closeAll(UUID who, UltimateWindow.End why) {
        RuntimeException first = null;
        List<WindowHold> reversed = new ArrayList<>(holds);
        java.util.Collections.reverse(reversed);
        for (WindowHold hold : reversed) {
            try {
                hold.close(who, why);
            } catch (RuntimeException e) {
                if (first == null) first = e;
            }
        }
        if (first != null) throw first;
    }
}
