package io.github.butterflysmp.rpg.paper.ultimate;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.build.LandingHook;
import io.github.butterflysmp.rpg.core.ultimate.LaunchControl;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindows;
import io.github.butterflysmp.rpg.core.ultimate.WindowAttacks;
import io.github.butterflysmp.rpg.core.ultimate.WindowContext;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import io.github.butterflysmp.rpg.paper.weapon.StrengthStamps;
import io.github.butterflysmp.rpg.paper.weapon.ViewAim;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * THE ATTACK, ON THE SERVER (the seat's build brief, Solar Divergence part 3, F1 to F8, 2026-12-15). Every decision is
 * core's {@link WindowAttacks}; this is its {@link WindowAttacks.Body} over him and the engine, the crash's step loop on
 * his own entity scheduler, and the events RpgListeners hands it.
 *
 * <p><b>THE FIREBALL</b> (F1, F3) is cast as every stone cast is ({@code StoneCaster.run}): his eye and his look read on
 * his thread at the click, his snapshot, and the engine's {@link CastExecutor} run through {@code onRegion} at his eye. Its
 * executor carries the burst report ({@link CastExecutor#onBurst}), which hops back onto HIS thread
 * ({@code Scheduler.onEntity}) to begin the crash there, the only thread that may read and move him.
 *
 * <p><b>THE BLAST</b> (F5) runs inline, on his thread, where the mark's hook calls it: his feet are in his own region, so
 * the ring's origin is a point his thread owns.
 *
 * <p><b>THREADING.</b> Every entry runs on his own thread: the fire (the stone's click), the burst's hop, the step task,
 * the mark's hook (SafeLandings steps on his entity scheduler) and the teleport, world and mount events. The burst
 * report itself runs on the fireball's region and does nothing there but hop.
 */
public final class AttackService {

    private final AdapterContext adapters;
    private final WindowAttacks attacks;
    private final PlayerAttackBody body;

    AttackService(AdapterContext adapters, LaunchControl launches, Consumer<String> trace) {
        this.adapters = adapters;
        this.body = new PlayerAttackBody(adapters);
        this.attacks = new WindowAttacks(body, launches, trace);
        body.service = this;
    }

    /** The window's hold. */
    WindowAttacks attacks() {
        return attacks;
    }

    void bindWindows(UltimateWindows windows) {
        attacks.bindWindows(windows);
        body.windows = windows;
    }

    /** R12: the stamps' owner, bound once the plugin has built it. */
    public void bindStrength(StrengthStamps strength) {
        body.strength = java.util.Objects.requireNonNull(strength);
    }

    /** F1: the window answered fire. Fires the fireball and books the give-up for a fireball that never bursts. */
    void fired(Player p) {
        UUID id = p.getUniqueId();
        long attack = attacks.fired(id);
        if (attack < 0) return;
        adapters.scheduler().onEntityLater(p, () -> attacks.fizzle(id, attack), attacks.fizzleTicks(id));
    }

    /** R10: a teleport, a world change, or becoming a passenger. */
    public void interrupt(Player p, WindowAttacks.Interrupt why) {
        attacks.interrupt(p.getUniqueId(), why);
    }

    /** F3, F4: the burst, hopped onto his thread: the crash begins, and its steps are booked one a tick. */
    private void burst(Player p, long attack, Vec3 point, String cause) {
        if (attacks.burst(p.getUniqueId(), attack, point, cause, feet(p), p.isOnGround())) {
            adapters.scheduler().onEntityLater(p, () -> step(p, attack), 1);
        }
    }

    private void step(Player p, long attack) {
        if (attacks.step(p.getUniqueId(), attack, feet(p), p.isOnGround())) {
            adapters.scheduler().onEntityLater(p, () -> step(p, attack), 1);
        }
    }

    private static Vec3 feet(Player p) {
        Location l = p.getLocation();
        return new Vec3(l.getX(), l.getY(), l.getZ());
    }

    /** The port: him and the engine, by id, on his own thread. Offline is nothing to do. */
    static final class PlayerAttackBody implements WindowAttacks.Body {

        private final AdapterContext adapters;
        private AttackService service;
        private UltimateWindows windows;
        private StrengthStamps strength;

        PlayerAttackBody(AdapterContext adapters) {
            this.adapters = adapters;
        }

        @Override
        public void fireball(UUID who, long attack, AbilityDefinition fireball) {
            Player p = Bukkit.getPlayer(who);
            if (p == null) return;
            Location eye = p.getEyeLocation();
            CastResult.Success success = new CastResult.Success(fireball,
                    BukkitCombatant.snapshot(p, adapters.stats(), adapters.keys()), ViewAim.of(eye), false);
            adapters.scheduler().onRegion(eye, () -> new CastExecutor(new PaperCombatWorld(p.getWorld(), adapters))
                    .onBurst((point, cause) -> adapters.scheduler().onEntity(p, () -> service.burst(p, attack, point, cause)))
                    .execute(success));
        }

        @Override
        public void armLanding(UUID who, LandingHook hook) {
            Player p = Bukkit.getPlayer(who);
            if (p != null) adapters.safeLandings().arm(p, adapters.scheduler(), hook);
        }

        @Override
        public void push(UUID who, Vec3 velocity) {
            Player p = Bukkit.getPlayer(who);
            if (p != null) p.setVelocity(new Vector(velocity.x(), velocity.y(), velocity.z()));
        }

        @Override
        public void blast(UUID who, AbilityDefinition crash, Vec3 at) {
            Player p = Bukkit.getPlayer(who);
            if (p == null) return;
            CastResult.Success success = new CastResult.Success(crash,
                    BukkitCombatant.snapshot(p, adapters.stats(), adapters.keys()), ViewAim.of(p.getEyeLocation()), false);
            new CastExecutor(new PaperCombatWorld(p.getWorld(), adapters)).blastAt(success, at);
        }

        @Override
        public void restamp(UUID who, String why) {
            if (strength == null) return;   // only before the plugin binds it; RpgPlugin binds it at enable
            String ability = windows.context(who).map(WindowContext::abilityId).orElse("-");
            strength.onUltimate(who, name(who), ability, why);
        }

        @Override
        public String name(UUID who) {
            Player p = Bukkit.getPlayer(who);
            return p == null ? who.toString() : p.getName();
        }
    }
}
