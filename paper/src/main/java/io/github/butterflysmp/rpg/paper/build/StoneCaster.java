package io.github.butterflysmp.rpg.paper.build;

import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.build.LoadoutResolution.Equipped;
import io.github.butterflysmp.rpg.core.build.LoadoutSlot;
import io.github.butterflysmp.rpg.core.build.RecastTracker;
import io.github.butterflysmp.rpg.core.build.StoneInput;
import io.github.butterflysmp.rpg.core.build.SwingGuard;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.paper.weapon.DashAim;
import io.github.butterflysmp.rpg.paper.weapon.ViewAim;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns an Ability Stone input into a cast (PLAN-build-system.md section 2.5).
 *
 * <p>Every input goes through here, and here only decides nothing: {@link StoneInput} picks the slot,
 * {@link SwingGuard} vets a swing, the loadout names the ability, and the EXISTING
 * {@link AbilityService#cast} checks the cooldown, spends the mana and starts the cooldown. So:
 * <ul>
 *   <li>the cooldown key is the bare ability id, shared with {@code /rpg cast};</li>
 *   <li><b>a held input re-casts whenever the cooldown allows (ruling 19)</b> -- each input simply
 *       tries, and {@code resolve} refuses until the cooldown ends, so holding cannot cast faster
 *       than the cooldown;</li>
 *   <li>a refusal is an action-bar line ({@link StoneNotice}), never chat.</li>
 * </ul>
 *
 * <p><b>THREADING.</b> Every entry point is called from a Bukkit event handler on the player's own
 * thread, and the deferred swing decision is {@code Scheduler.onEntityLater}. Nothing here runs on a
 * Netty thread. The drop-attempt ticks are per player, in memory, and dropped on quit (CLAUDE.md
 * invariant 3: no persistent static player state).
 */
public final class StoneCaster {

    private final AbilityService abilityService;
    private final AdapterContext adapters;
    private final ProfileService profiles;
    private final CooldownTracker cooldowns;
    private final Stones stones;
    /** The timed window (Solar Divergence part 2, W1 to W4): opened by a window cast, and asked first by every input. */
    private final io.github.butterflysmp.rpg.paper.ultimate.UltimateWindowService windows;
    /** Levitate's decoys (update 7, O3): started by a decoy cast, after the cast is charged; ended at his quit and death. */
    private final io.github.butterflysmp.rpg.paper.decoy.DecoyService decoys;

    /** Gunslinger (2026-12-24): started by a rapid_fire cast, after the cast is charged; ended at his quit and death. */
    private final io.github.butterflysmp.rpg.paper.rapidfire.RapidFireService rapidFire;

    /** Each player's most recent stone DROP ATTEMPT tick, for the Q-swing guard. */
    private final Map<UUID, Long> lastDropAttempt = new ConcurrentHashMap<>();

    /**
     * Each player's RECAST state (section 7.4): a hold per button and the open window. Fed EVERY input that
     * names an ability, refused ones included -- a held click's refused inputs are what carry its hold.
     */
    private final Map<UUID, RecastTracker> recasts = new ConcurrentHashMap<>();

    public StoneCaster(AbilityService abilityService, AdapterContext adapters, ProfileService profiles,
                       CooldownTracker cooldowns, Stones stones,
                       io.github.butterflysmp.rpg.paper.ultimate.UltimateWindowService windows,
                       io.github.butterflysmp.rpg.paper.decoy.DecoyService decoys,
                       io.github.butterflysmp.rpg.paper.rapidfire.RapidFireService rapidFire) {
        this.windows = windows;
        this.decoys = decoys;
        this.rapidFire = rapidFire;
        this.abilityService = abilityService;
        this.adapters = adapters;
        this.profiles = profiles;
        this.cooldowns = cooldowns;
        this.stones = stones;
    }

    /**
     * A right-click or a Q with the stone. Decided and cast now: neither has a same-tick twin to wait for.
     *
     * @param mainHand   the event came from the main hand
     * @param screenOpen the input came through an open inventory screen
     */
    public void onInput(Player player, StoneInput.Input input, boolean mainHand, boolean screenOpen) {
        onInput(player, input, mainHand, screenOpen, Bukkit.getCurrentTick());
    }

    /** {@link #onInput}, for an input that ARRIVED at {@code inputTick} -- a swing decided a tick later. */
    private void onInput(Player player, StoneInput.Input input, boolean mainHand, boolean screenOpen, long inputTick) {
        StoneInput.slotFor(input, mainHand, screenOpen).ifPresent(slot -> cast(player, slot, inputTick));
    }

    /**
     * A stone drop attempt -- a Q from the hotbar, or a refused click on the stone in a screen. Recorded
     * so a swing in the SAME tick does not also cast Active 1 (measured: every Q comes with one).
     */
    public void recordDropAttempt(Player player) {
        lastDropAttempt.put(player.getUniqueId(), (long) Bukkit.getCurrentTick());
    }

    /**
     * A main-hand swing with the stone: a left click. NOT cast now -- decided ONE TICK LATER, because an
     * in-screen Q's swing arrives BEFORE its drop click in the same tick (measured, section 3.1.0.1), and
     * only a late decision sees both. The cost is 1 tick (50 ms) of latency on Active 1.
     */
    public void onSwing(Player player) {
        long swingTick = Bukkit.getCurrentTick();
        adapters.scheduler().onEntityLater(player, () -> {
            if (!player.isOnline()) return;
            long lastDrop = lastDropAttempt.getOrDefault(player.getUniqueId(), SwingGuard.NEVER);
            if (!SwingGuard.castsActive1(swingTick, lastDrop)) return;
            // Still holding the stone? A swing that was the last act before switching slots must not
            // cast from whatever is in the hand now.
            if (!StoneItems.isStone(player.getInventory().getItemInMainHand(), adapters.keys())) return;
            // The SWING's tick, not this deferred one: the recast window and the hold are measured in input ticks.
            onInput(player, StoneInput.Input.LEFT, true, false, swingTick);
        }, 1);
    }

    /** Levitate's decoys, for the listeners' ends (O8, O9). */
    public io.github.butterflysmp.rpg.paper.decoy.DecoyService decoys() {
        return decoys;
    }

    public void forget(UUID playerId) {
        lastDropAttempt.remove(playerId);
        recasts.remove(playerId);
        windows.onQuit(playerId);   // W2: his quit ends his window, and everything it holds
        rapidFire.onQuit(playerId);   // Gunslinger: his quit ends it; it is never saved
    }

    /** Death closes any recast window: the respawned player did not cast what it was opened for. */
    public void onDeath(UUID playerId) {
        windows.onDeath(playerId);   // W2: his death ends his window, and everything it holds
        rapidFire.onDeath(playerId);   // Gunslinger: his death ends it, a fight's DOWN included
        RecastTracker tracker = recasts.get(playerId);
        if (tracker != null) tracker.clear();
    }

    private void cast(Player player, LoadoutSlot slot, long inputTick) {
        UUID playerId = player.getUniqueId();
        // W4, THE TAKEOVER (Solar Divergence part 2, 2026-12-15), FIRST: before the loadout, before the recast tracker. While
        // his window is open, LEFT, the ultimate key and any recast follow-up are swallowed (R7), silently; RIGHT fires only
        // when the window answers fire (R4). His weapons never come here.
        switch (io.github.butterflysmp.rpg.core.ultimate.WindowTakeover.decide(windows.windows().isOpen(playerId), slot,
                windows.windows().canFire(playerId))) {
            case PASS -> { }
            case SWALLOW -> { return; }
            case FIRE -> {
                if (windows.windows().fire(playerId)) windows.fired(player);
                return;
            }
        }
        Optional<io.github.butterflysmp.rpg.storage.PlayerProfile> profile = profiles.profile(playerId);
        Optional<Equipped> equipped = stones.equippedFor(playerId, profile);
        if (equipped.isEmpty()) {
            StoneNotice.noLoadout(player, cooldowns, adapters.notices());
            return;
        }
        // A SAVED loadout may leave a slot empty (an id the pool no longer offers there -- LoadoutResolution).
        // Nothing to cast is said on the action bar, like every other refusal here.
        Optional<String> abilityId = equipped.get().idFor(slot);
        if (abilityId.isEmpty()) {
            StoneNotice.emptySlot(player, cooldowns, adapters.notices());
            return;
        }
        Set<String> castable = Set.copyOf(equipped.get().ids());

        // THE RECAST (section 7.4), decided BEFORE the ordinary cast. Every input is recorded first, refused or not.
        // An accepted recast casts the follow-up through castUnchecked -- no cost, no cooldown check, no cooldown
        // of its own (ruling 30) -- and the ordinary cast is not attempted. A refused one (too early, too late,
        // already used, or the hold that cast the target) falls through to it, and the player sees the target's
        // own cooldown line.
        RecastTracker tracker = recasts.computeIfAbsent(playerId, id -> new RecastTracker());
        Optional<io.github.butterflysmp.rpg.core.build.AspectDefinition.Recast> recast =
                stones.recastFor(playerId, profile, abilityId.get());
        Optional<String> followUp = tracker.input(slot, inputTick, abilityId.get(), recast.isPresent());
        // A REPEAT (Update 6, 2026-12-20; Second Step): the recast names this very ability. It is cast again DERIVED (its
        // fragments ride, so the second dash hits and trails), free, and its cooldown starts again from it; the first
        // cast's cooldown was held by the window (AbilityService.recastRepeat, AspectDefinition.Recast#repeats).
        boolean repeat = recast.isPresent() && recast.get().repeats(abilityId.get());

        // The /rpg cast shape exactly: aim and snapshot on the caster's own thread, decide inline so the
        // cooldown and mana are spent before any hop, then run the effects on the region that owns the aim.
        Location eye = player.getEyeLocation();
        Aim aim = ViewAim.of(eye);
        CombatantSnapshot caster = BukkitCombatant.snapshot(player, adapters.stats(), adapters.keys());
        if (followUp.isPresent()) {
            AbilityService.CastResult followed = repeat
                    ? abilityService.recastRepeat(caster, followUp.get(), aim, stones.deriveFor(playerId, profile),
                            io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind.ofSlot(slot))
                    : abilityService.castUnchecked(caster, followUp.get(), aim);
            switch (followed) {
                case CastResult.Success success -> run(player, eye, success);
                // The loader refuses a recast naming no loaded ability, so this is a registry that changed after.
                case CastResult.UnknownAbility unknown ->
                        adapters.warnOnce("Ability Stone: recast names unknown ability '" + unknown.id() + "'");
                default -> { }
            }
            return;
        }
        // THE PLAYER'S DERIVE (slice 5): their active aspects' changes, applied before the cost and cooldown, and
        // their behaviour fragments' appends (section 7.3).
        // CHRONOS (T4, 2026-11-28): the cooldown's kind is the SLOT's -- Left and Right ACTIVE (reduced), Q ULTIMATE
        // (never: BEN, "This does not include ultimate abilities").
        CastResult result = abilityService.cast(caster, abilityId.get(), aim, castable,
                stones.deriveFor(playerId, profile),
                io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind.ofSlot(slot),
                // A repeat's window holds the cooldown: it starts when the window runs out (Update 6). 0 for every other.
                recast.map(r -> r.cooldownHoldTicks(abilityId.get())).orElse(0));

        switch (result) {
            case CastResult.Success success -> {
                // A recast aspect active on this ability opens its window; a cast of it without one closes any.
                tracker.castSucceeded(abilityId.get(), inputTick, recast);
                // W1: a window cast is never run by the engine. Its cost is spent and its cooldown started; the window opens.
                if (success.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Window window) {
                    windows.open(player, success.ability(), window);
                } else if (success.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Decoy decoy) {
                    // Levitate (O3): never run by the engine either. Charged and on cooldown; the body is left behind.
                    decoys.start(player, decoy);
                } else if (success.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.RapidFire faster) {
                    // Gunslinger: never run by the engine either. Charged and on cooldown; his ranged weapons fire faster from now.
                    rapidFire.start(player, faster);
                } else {
                    run(player, eye, success);
                }
            }
            case CastResult.OnCooldown onCooldown ->
                    StoneNotice.onCooldown(player, cooldowns, adapters.notices(), displayName(abilityId.get()), abilityId.get());
            case CastResult.InsufficientResource lacking ->
                    StoneNotice.notEnoughMana(player, cooldowns, adapters.notices(), displayName(abilityId.get()),
                            lacking.resourceId(), lacking.required(), lacking.available());
            // A pool naming an ability nothing defines is refused at load (PoolLoader), so this is a
            // registry that changed after the pools loaded -- nothing in this build does that.
            case CastResult.UnknownAbility unknown ->
                    adapters.warnOnce("Ability Stone: loadout names unknown ability '" + unknown.id() + "'");
            // castable IS the loadout the id came from, so Locked cannot arise here.
            case CastResult.Locked ignored -> { }
            // Weapon-only results: minted by WeaponFire off a held weapon, which the stone is not.
            case CastResult.Broken ignored -> { }
            case CastResult.Empty ignored -> { }
            case CastResult.Reloading ignored -> { }
            case CastResult.SummonRefused ignored -> { }   // the Stone casts no summon (a summon cast is a weapon's trigger)
        }
    }

    /** Aim-correct a dash, then run the effects on the region that owns the aim. */
    private void run(Player player, Location eye, CastResult.Success success) {
        CastResult.Success toRun = DashAim.resolve(player, success);
        adapters.scheduler().onRegion(eye, () ->
                new CastExecutor(new PaperCombatWorld(player.getWorld(), adapters)).execute(toRun));
    }

    private String displayName(String abilityId) {
        return stones.abilities().find(abilityId).map(def -> def.displayName()).orElse(abilityId);
    }
}
