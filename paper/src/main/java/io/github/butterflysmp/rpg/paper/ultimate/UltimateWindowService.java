package io.github.butterflysmp.rpg.paper.ultimate;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ultimate.ReductionHold;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindow;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindows;
import io.github.butterflysmp.rpg.core.ultimate.WindowBars;
import io.github.butterflysmp.rpg.core.ultimate.WindowContext;
import io.github.butterflysmp.rpg.core.ultimate.WindowHold;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * THE TIMED WINDOW, ON THE SERVER (the seat's build brief, Solar Divergence part 2, PR 1, 2026-12-15). Owns the one
 * {@link UltimateWindows} store, the boss bar it draws, and each window's tick task.
 *
 * <p>What a window holds open (W3), in this order, opened together and closed together on EVERY end by the store:
 * #560's reduction ({@link ReductionHold}), the bar ({@link WindowBars} over {@link BossBarSink}), the launch and its
 * float ({@link LaunchService}, PR 2), and the attack ({@link AttackService}, part 3).
 *
 * <p><b>THREADING.</b> A window opens from the stone's cast, on his own thread. Its clock is a task on his own entity
 * scheduler, one tick at a time, carrying a token so a stale task from an earlier window does nothing. His death and
 * quit reach the store through {@code StoneCaster}, on his thread. Nothing here runs on a packet thread.
 */
public final class UltimateWindowService {

    private final AdapterContext adapters;
    private final UltimateWindows windows;
    private final LaunchService launches;
    private final AttackService attacks;
    private final Map<UUID, Object> clocks = new ConcurrentHashMap<>();

    public UltimateWindowService(AdapterContext adapters, ElementRegistry elements) {
        this.adapters = adapters;
        Consumer<String> trace = line -> {
            if (adapters.mobTrace().getAsBoolean()) adapters.log().info(line);   // W6, L8: under the existing trace switch
        };
        this.launches = new LaunchService(adapters, trace);
        List<WindowHold> holds = new ArrayList<>();
        holds.add(new ReductionHold(adapters.reductions()));
        holds.add(new WindowBars(new BossBarSink(elements)));
        holds.add(launches.control());
        this.attacks = new AttackService(adapters, launches.control(), trace);
        holds.add(attacks.attacks());
        this.windows = new UltimateWindows(holds, trace);
        launches.bindWindows(windows);
        attacks.bindWindows(windows);
    }

    /** The launch and the float (PR 2): its events come from RpgListeners. */
    public LaunchService launches() {
        return launches;
    }

    /** The attack (part 3): its teleport, world and mount events come from RpgListeners; its stamps from RpgPlugin. */
    public AttackService attacks() {
        return attacks;
    }

    public UltimateWindows windows() {
        return windows;
    }

    /** W1: the stone's cast succeeded (cost spent, cooldown started): open his window and start its clock. */
    public void open(Player player, AbilityDefinition ability, CastSpec.Window spec) {
        UUID id = player.getUniqueId();
        if (!windows.open(id, player.getName(), new WindowContext(ability.id(), ability.element(), spec))) return;
        Object token = new Object();
        clocks.put(id, token);
        adapters.scheduler().onEntityLater(player, () -> tick(player, token), 1);
    }

    private void tick(Player player, Object token) {
        UUID id = player.getUniqueId();
        if (clocks.get(id) != token) return;   // ended, or a newer window's clock owns him now
        windows.tick(id);
        if (windows.isOpen(id)) {
            adapters.scheduler().onEntityLater(player, () -> tick(player, token), 1);
        } else {
            clocks.remove(id, token);
        }
    }

    /**
     * W4: THE FIRE HOOK. The window answered "fire" (a charge is spent, the attack is under way): part 3 fires the
     * window's attack here, the fireball and then the crash ({@link AttackService}), whose end tells
     * {@code windows().attackEnded}.
     */
    public void fired(Player player) {
        attacks.fired(player);
    }

    /** His death: the window ends, and everything it holds with it. */
    public void onDeath(UUID id) {
        clocks.remove(id);
        windows.exit(id, UltimateWindow.End.DEATH);
    }

    /** His quit: the window ends, and everything it holds with it. */
    public void onQuit(UUID id) {
        clocks.remove(id);
        windows.exit(id, UltimateWindow.End.QUIT);
    }

    /** The plugin's disable: every window ends, so no bar or modifier outlives the plugin. */
    public void onDisable() {
        clocks.clear();
        windows.exitAll(UltimateWindow.End.DISABLED);
    }

    /**
     * W5: the boss bar at the top of his screen. Ten notches ({@code NOTCHED_10}, READ in the pinned Adventure 5.2.0),
     * the window's own {@code bar_color}, and its text in the ability's element's colour ({@link ElementColour}).
     */
    public static final class BossBarSink implements WindowBars.BarSink {

        private final ElementRegistry elements;
        private final Map<UUID, Shown> bars = new ConcurrentHashMap<>();

        private record Shown(BossBar bar, TextColor colour) {}

        /**
         * Public since Inferno (the seat's I8, 2026-12-22): its ring's bar is drawn by a SECOND instance of this sink,
         * {@code AdapterContext.orbitBars}, through no window and so through none of a window's holds. A second
         * instance, not this one, so a ring's bar and a window's never overwrite each other's entry.
         */
        public BossBarSink(ElementRegistry elements) {
            this.elements = elements;
        }

        @Override
        public void show(UUID who, String text, float progress, WindowContext ctx) {
            show(who, text, progress, ctx.element(), ctx.spec().barColor());
        }

        /** The bar shown from its parts: what a window's context carries, and what a ring's cast carries (I8). */
        public void show(UUID who, String text, float progress, String element, String barColor) {
            TextColor colour = elements.find(element).map(ElementColour::of).orElse(null);
            BossBar bar = BossBar.bossBar(Component.text(text, colour), clamp(progress),
                    java.util.Objects.requireNonNull(BossBar.Color.NAMES.value(barColor)),
                    BossBar.Overlay.NOTCHED_10);
            Shown previous = bars.put(who, new Shown(bar, colour));
            Player p = Bukkit.getPlayer(who);
            if (previous != null && p != null) p.hideBossBar(previous.bar());
            if (p != null) p.showBossBar(bar);
        }

        @Override
        public void update(UUID who, String text, float progress) {
            Shown shown = bars.get(who);
            if (shown == null) return;
            shown.bar().name(Component.text(text, shown.colour()));
            shown.bar().progress(clamp(progress));
        }

        @Override
        public void hide(UUID who) {
            Shown shown = bars.remove(who);
            if (shown == null) return;
            Player p = Bukkit.getPlayer(who);
            if (p != null) p.hideBossBar(shown.bar());
        }

        private static float clamp(float progress) {
            return Math.max(0f, Math.min(1f, progress));
        }
    }
}
