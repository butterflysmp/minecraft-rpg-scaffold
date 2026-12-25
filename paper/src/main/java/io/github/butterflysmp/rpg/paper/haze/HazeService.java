package io.github.butterflysmp.rpg.paper.haze;

import io.github.butterflysmp.rpg.core.ability.DecoyStates;
import io.github.butterflysmp.rpg.core.accessory.BlinkedPlayers;
import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.core.combat.HazedPlayers;
import io.github.butterflysmp.rpg.core.combat.Hazes;
import io.github.butterflysmp.rpg.core.souls.SoulKillRule;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.paper.adapter.AttackSink;
import io.github.butterflysmp.rpg.paper.adapter.TargetGuard;
import io.github.butterflysmp.rpg.paper.health.MobDeathSystem;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import io.github.butterflysmp.rpg.paper.souls.SoulKills;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.ToIntFunction;

/**
 * HAZE'S WIRING (the seat's brief of 2026-12-23, H2 to H4 and H7). Every decision is {@link Hazes}'; this reads the world
 * and applies.
 *
 * <ul>
 *   <li><b>THE KILL</b> ({@link #onCreditedKill}): the third credited-kill hook, after the souls' and Mana Siphon's, by the
 *       same two reads (the souls' verdict, his main hand AT THE KILL). Called on the MOB's thread, so the start is handed to
 *       his own through the {@link Scheduler}.</li>
 *   <li><b>THE START</b> ({@link #start}): the state first, then his Invisibility, then the BLINK'S OWN forget pass
 *       ({@code BlinkTomes.forgetAround}), then the expiry on his own thread.</li>
 *   <li><b>THE GUARD</b> ({@link #hides}, {@link #refuses}): a named rule of the one {@link TargetGuard}. Bosses are not
 *       exempt, as for the Blink. It logs no refusal.</li>
 *   <li><b>THE END</b>: its time, his attack ({@link #attacked}, the Blink's own notion), his death, his quit. The Blink does
 *       not end at a world change or at a plugin stop, so neither does this (READ, {@code BlinkTomes}).</li>
 * </ul>
 *
 * No teleport, no charge, no sound, no particle and no notice (H8: SEAT PLACEHOLDER 2026-12-23, OPEN FOR BEN).
 */
public final class HazeService implements MobDeathSystem.CreditedKill, TargetGuard, AttackSink {

    /** His Invisibility, read and set. A port, so a unit test can run this class with no server. */
    public interface Invisibility {
        Optional<Blinks.Effect> shown(Player player);

        /** Take off whatever he has and put this on; empty takes it off only. */
        void put(Player player, Optional<Blinks.Effect> effect);

        /** Vanilla's effect. His removed and ours added, so vanilla's merging never decides what the end removes (Blink's K6). */
        Invisibility BUKKIT = new Invisibility() {
            @Override
            public Optional<Blinks.Effect> shown(Player player) {
                PotionEffect e = player.getPotionEffect(PotionEffectType.INVISIBILITY);
                if (e == null) return Optional.empty();
                return Optional.of(new Blinks.Effect(e.isInfinite() ? Blinks.Effect.INFINITE : e.getDuration(),
                        e.getAmplifier(), e.isAmbient(), e.hasParticles(), e.hasIcon()));
            }

            @Override
            public void put(Player player, Optional<Blinks.Effect> effect) {
                player.removePotionEffect(PotionEffectType.INVISIBILITY);
                effect.ifPresent(e -> player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY,
                        e.durationTicks(), e.amplifier(), e.ambient(), e.particles(), e.icon())));
            }
        };
    }

    private final Scheduler scheduler;
    private final HazedPlayers hazed;
    private final BlinkedPlayers blinked;
    private final Function<UUID, Optional<DecoyStates.State>> decoys;
    private final SummonStore summons;
    private final NamespacedKey summonOwner;
    private final Function<Player, Hazes.Held> hand;
    private final ToIntFunction<Player> forget;
    private final Invisibility invisibility;
    private final Consumer<String> log;
    private final IntSupplier tick;

    /**
     * @param decoys his running decoy, if any
     * @param hand   what his main hand's Haze is ({@link HazeItems#mainHand} in production)
     * @param forget the Blink's forget pass around him; how many mobs forgot him
     */
    public HazeService(Scheduler scheduler, HazedPlayers hazed, BlinkedPlayers blinked,
                       Function<UUID, Optional<DecoyStates.State>> decoys, SummonStore summons, NamespacedKey summonOwner,
                       Function<Player, Hazes.Held> hand, ToIntFunction<Player> forget, Invisibility invisibility,
                       Consumer<String> log, IntSupplier tick) {
        this.scheduler = scheduler;
        this.hazed = hazed;
        this.blinked = blinked;
        this.decoys = decoys;
        this.summons = summons;
        this.summonOwner = summonOwner;
        this.hand = hand;
        this.forget = forget;
        this.invisibility = invisibility;
        this.log = log;
        this.tick = tick;
    }

    // --- H2: THE KILL ---------------------------------------------------------------------------------------------------

    /**
     * On the MOB's thread, the victim still alive. SEAT PLACEHOLDER 2026-12-23, OPEN FOR BEN, all three: the hand is the one
     * at the kill (as Mana Siphon); a kill of a player starts none; a second kill never shortens the
     * running time and does not add (A1.1).
     */
    @Override
    public void onCreditedKill(Player killer, LivingEntity victim) {
        SoulKillRule.Verdict verdict = SoulKills.verdictOf(victim, summons, summonOwner);
        if (verdict != SoulKillRule.Verdict.COUNTS) return;
        Hazes.Held held = hand.apply(killer);
        if (!Hazes.starts(verdict, held)) return;
        scheduler.onEntity(killer, () -> start(killer, held));
    }

    /** On his own thread. */
    private void start(Player player, Hazes.Held held) {
        if (!player.isOnline() || player.isDead()) return;
        // SEAT PLACEHOLDER 2026-12-23 (A1.5): a spectator starts none. A player down in a Dragon Fight is alive, in spectator.
        if (player.getGameMode() == GameMode.SPECTATOR) return;
        UUID id = player.getUniqueId();
        int now = tick.getAsInt();
        Optional<HazedPlayers.State> before = hazed.state(id);
        Hazes.Start start = Hazes.start(held, now, invisibility.shown(player), before, owners(id), othersNeed(id, now));
        HazedPlayers.State state = start.state();
        hazed.begin(id, state);   // the state first, so a target event during the forget pass is already refused
        if (start.put().isPresent()) invisibility.put(player, start.put());
        int forgot = forget.applyAsInt(player);
        log.accept(Hazes.startLine(player.getName(), now, held.level(), state.ticks(), forgot, before.isPresent()));
        // The expiry ends only THIS haze: a refresh has put a new state in its place.
        scheduler.onEntityLater(player, () -> {
            if (hazed.endIf(id, state)) finish(player, state, Blinks.EndReason.EXPIRED);
        }, state.ticks());
    }

    // --- H3: THE OTHER TWO OWNERS -----------------------------------------------------------------------------------------

    /** The Blink and the decoy, each only while it runs and only if it put its own effect on him. */
    private List<Hazes.Owner> owners(UUID id) {
        List<Hazes.Owner> owners = new ArrayList<>();
        blinked.state(id).filter(b -> b.invisibility().apply())
                .ifPresent(b -> owners.add(new Hazes.Owner(b.startTick(), b.endTick(), b.invisibility().prior())));
        decoys.apply(id).filter(d -> d.invisibility().apply())
                .ifPresent(d -> owners.add(new Hazes.Owner(d.startTick(), d.endTick(), d.invisibility().prior())));
        return owners;
    }

    /**
     * The ticks the longest other running owner still needs; 0 when none. A decoy that put none of its own on him needs none
     * from here: his own longer potion hides him, and that decoy's end would leave what it was given.
     */
    private int othersNeed(UUID id, int now) {
        long blink = blinked.state(id).map(b -> b.endTick() - now).orElse(0L);
        long decoy = decoys.apply(id).filter(d -> d.invisibility().apply()).map(d -> d.endTick() - now).orElse(0L);
        return (int) Math.max(0, Math.max(blink, decoy));
    }

    // --- H3: THE GUARD ------------------------------------------------------------------------------------------------------

    @Override
    public boolean hides(Entity entity) {
        return entity instanceof Player p && hazed.isHazed(p.getUniqueId());
    }

    @Override
    public boolean refuses(Entity mob, LivingEntity target) {
        return hides(target);
    }

    // --- THE ENDS -----------------------------------------------------------------------------------------------------------

    /** H4: his attack, exactly as the Blink is told of it. A no-op when he is not hazed. */
    @Override
    public void attacked(Player player, Blinks.EndReason reason) {
        end(player, reason);
    }

    public void onDeath(Player player) {
        end(player, Blinks.EndReason.DEATH);
    }

    /** On his thread, while he is still valid and before his data is saved. */
    public void onQuit(Player player) {
        end(player, Blinks.EndReason.QUIT);
    }

    private void end(Player player, Blinks.EndReason why) {
        hazed.end(player.getUniqueId()).ifPresent(s -> finish(player, s, why));
    }

    private void finish(Player player, HazedPlayers.State state, Blinks.EndReason why) {
        int now = tick.getAsInt();
        int elapsed = (int) (now - state.startTick());
        Blinks.InvisibilityAtEnd act = Hazes.end(state, elapsed, invisibility.shown(player),
                othersNeed(player.getUniqueId(), now));
        if (act.action() != Blinks.EndAction.NOTHING) invisibility.put(player, act.restore());
        log.accept(Hazes.endLine(player.getName(), now, why, elapsed));
    }
}
