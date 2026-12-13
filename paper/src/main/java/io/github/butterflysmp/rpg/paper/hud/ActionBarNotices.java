package io.github.butterflysmp.rpg.paper.hud;

import io.github.butterflysmp.rpg.core.hud.ActionBarHolds;
import io.github.butterflysmp.rpg.core.hud.NoticeHolds;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/**
 * THE ONE DOOR TO A PLAYER'S ACTION BAR (H1 of the notice-holds brief, the seat, 2026-12-12). Ben, 2026-12-12: "A big
 * problem currently is the action bar stats (hp defense etc) all override the cooldowns almost instantly and they become
 * unreadable."
 *
 * <p>Every action-bar notice is sent here: {@link #send} sends it NOW and starts its hold in the one
 * {@link ActionBarHolds}, which {@link StatsBarSystem} reads on each beat (re-sending the held message, drawing no stats
 * line, until the hold ends). Nothing else in the plugin calls {@code sendActionBar} but this class and
 * {@code StatsBarSystem}; {@code ActionBarDoorScanTest} holds it.
 *
 * <p>One instance per server, carried by {@code AdapterContext.notices()}. In memory; a hold ends on quit.
 * Thread: the caller's, which is the player's own (an event, or his entity scheduler), as before.
 */
public final class ActionBarNotices {

    private final ActionBarHolds<Component> holds;
    private final LongSupplier now;
    /** Whether a hold started through {@link #notice} or {@link #cooldown} logs its end: the dev trace switch. */
    private final BooleanSupplier traced;

    public ActionBarNotices(ActionBarHolds<Component> holds, LongSupplier now, BooleanSupplier traced) {
        this.holds = Objects.requireNonNull(holds);
        this.now = Objects.requireNonNull(now);
        this.traced = Objects.requireNonNull(traced);
    }

    /** The one set of holds, read by the stats bar and asked {@code isLive} by the pickaxe's DENIED. */
    public ActionBarHolds<Component> holds() {
        return holds;
    }

    /** The current server tick, as this door reads it. */
    public long now() {
        return now.getAsLong();
    }

    /**
     * THE DOOR. Starts this player's hold of {@code message} for {@code ticks} from {@code tick} (replacing any older
     * hold), then sends it at once. {@code reason} names the notice in a traced hold's end line (H6).
     */
    public ActionBarHolds.Hold<Component> send(Player player, Component message, String reason, long tick, int ticks,
                                               boolean traced) {
        ActionBarHolds.Hold<Component> hold = holds.hold(player.getUniqueId(), message, reason, tick, ticks, traced);
        player.sendActionBar(message);
        return hold;
    }

    /** A notice that did not hold the bar before 2026-12-12: held {@link NoticeHolds#HOLD_TICKS} (H2). */
    public ActionBarHolds.Hold<Component> notice(Player player, Component message, String reason) {
        return send(player, message, reason, now.getAsLong(), NoticeHolds.HOLD_TICKS, traced.getAsBoolean());
    }

    /**
     * A COOLDOWN LINE (the cooldown-lines brief, 2026-12-12, L1 and L2; BEN: "only show for 0.5s and the timer should
     * update while it occupies the action bar"). Starts its hold ({@code CooldownLine.holdTicks} of what remains now),
     * sends its first text at once, then hands the player to the live refresh ({@link #bindLive}), which redraws it every
     * {@code CooldownLine.REFRESH_TICKS} from what really remains and draws the stats line the refresh after it ends.
     */
    public ActionBarHolds.Hold<Component> countdown(Player player, String reason,
                                                    ActionBarHolds.Countdown<Component> countdown) {
        ActionBarHolds.Hold<Component> hold = holds.holdCountdown(player.getUniqueId(), reason, now.getAsLong(), countdown,
                traced.getAsBoolean());
        player.sendActionBar(hold.message());
        live.accept(player);
        return hold;
    }

    /** The live refresh a cooldown line starts: {@code StatsBarSystem.startLive}, bound by RpgPlugin. A no-op until then. */
    private volatile java.util.function.Consumer<Player> live = player -> { };

    public void bindLive(java.util.function.Consumer<Player> refresh) {
        this.live = Objects.requireNonNull(refresh);
    }
}
