package io.github.butterflysmp.rpg.paper.ultimate;

import io.github.butterflysmp.rpg.core.ultimate.LaunchControl;
import io.github.butterflysmp.rpg.core.ultimate.LaunchFlight;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindows;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * THE LAUNCH AND THE FLOAT, ON THE SERVER (the seat's build brief, Solar Divergence part 2, PR 2, 2026-12-15). Every
 * decision is core's {@link LaunchControl}; this is its {@link LaunchControl.Body} over his attributes, the step loop on
 * his own entity scheduler, and the events RpgListeners hands it.
 *
 * <p><b>THE MODIFIERS</b> (L2, L4, R1, R2): TRANSIENT ({@code addTransientModifier}: never written to his saved data),
 * ADD_NUMBER over the attribute's vanilla default, one key each: {@code JUMP_STRENGTH} under {@code ultimateLaunch},
 * {@code GRAVITY} under {@code ultimateFloatGravity}, {@code AIR_DRAG_MODIFIER} under {@code ultimateFloatDrag}. All three
 * are synced to the client (READ, {@code LaunchPhysics}), which is what moves a player. Added in ONE place
 * ({@link PlayerBody#add}) and removed in ONE place ({@link PlayerBody#remove}).
 *
 * <p><b>THREADING.</b> Every entry runs on his own thread: the window's open and close (the stone's cast; the window's
 * own step, or his death and quit), the jump, teleport, world, glide and join events, and the step task.
 */
public final class LaunchService {

    private final AdapterContext adapters;
    private final LaunchControl control;

    LaunchService(AdapterContext adapters, Consumer<String> trace) {
        this.adapters = adapters;
        this.control = new LaunchControl(new PlayerBody(adapters), trace);
    }

    /** The window's hold. */
    LaunchControl control() {
        return control;
    }

    void bindWindows(UltimateWindows windows) {
        control.bindWindows(windows);
    }

    /** L3: a jump; a launch only while his window is open with a launch AND his current input holds jump. */
    public void onJump(Player p, boolean inputHoldsJump) {
        long id = control.onJump(p.getUniqueId(), p.getLocation().getY(), inputHoldsJump);
        if (id >= 0) adapters.scheduler().onEntityLater(p, () -> step(p, id), 1);
    }

    private void step(Player p, long id) {
        if (control.step(p.getUniqueId(), id, p.isOnGround(), p.getLocation().getY())) {
            adapters.scheduler().onEntityLater(p, () -> step(p, id), 1);
        }
    }

    /** L5, R5: a teleport, a world change, or starting to glide. */
    public void interrupt(Player p, LaunchFlight.End why) {
        control.interrupt(p.getUniqueId(), why);
    }

    /** L7: at join, no modifier under our keys is left on him. */
    public void onJoin(Player p) {
        control.onJoin(p.getUniqueId());
    }

    /** The port: him, by id, on his own thread. Offline is nothing to do. */
    static final class PlayerBody implements LaunchControl.Body {

        private final AdapterContext adapters;

        PlayerBody(AdapterContext adapters) {
            this.adapters = adapters;
        }

        @Override
        public void add(UUID who, LaunchControl.Mod mod, double amount) {
            Player p = Bukkit.getPlayer(who);
            if (p == null) return;
            AttributeInstance a = p.getAttribute(attribute(mod));
            if (a == null) return;
            a.removeModifier(key(mod));
            a.addTransientModifier(new AttributeModifier(key(mod), amount, AttributeModifier.Operation.ADD_NUMBER));
        }

        @Override
        public void remove(UUID who, LaunchControl.Mod mod) {
            Player p = Bukkit.getPlayer(who);
            if (p == null) return;
            AttributeInstance a = p.getAttribute(attribute(mod));
            if (a != null) a.removeModifier(key(mod));
        }

        @Override
        public void armSafeLanding(UUID who) {
            Player p = Bukkit.getPlayer(who);
            if (p != null) adapters.safeLandings().arm(p, adapters.scheduler());
        }

        @Override
        public String name(UUID who) {
            Player p = Bukkit.getPlayer(who);
            return p == null ? who.toString() : p.getName();
        }

        static Attribute attribute(LaunchControl.Mod mod) {
            return switch (mod) {
                case LAUNCH -> Attribute.JUMP_STRENGTH;
                case FLOAT_GRAVITY -> Attribute.GRAVITY;
                case FLOAT_DRAG -> Attribute.AIR_DRAG_MODIFIER;
            };
        }

        private NamespacedKey key(LaunchControl.Mod mod) {
            return switch (mod) {
                case LAUNCH -> adapters.keys().ultimateLaunch;
                case FLOAT_GRAVITY -> adapters.keys().ultimateFloatGravity;
                case FLOAT_DRAG -> adapters.keys().ultimateFloatDrag;
            };
        }
    }
}
