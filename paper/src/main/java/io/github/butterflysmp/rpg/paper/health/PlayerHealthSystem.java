package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.accessory.AccessoryContributions;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.build.FragmentContributions;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.ManaTransition;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.HealthArrival;
import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.core.combat.stat.HealthListener;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.accessory.Accessories;
import io.github.butterflysmp.rpg.paper.build.Stones;
import io.github.butterflysmp.rpg.paper.adapter.EntityTaskTarget;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.paper.scheduler.RepeatingTask;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import io.github.butterflysmp.rpg.paper.weapon.AttackSpeedModifierItems;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.weapon.ClassDamageModifierItems;
import io.github.butterflysmp.rpg.paper.weapon.DamageEnchantItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponAttackItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Paper side of player custom health: the display listener, the per-player equip/unequip
 * reconcile loop, and the join/quit lifecycle. Mobs are not handled here -- their nameplate is the
 * next phase; this listener ignores non-player changes.
 *
 * It is the {@link HealthListener} the store emits to, so it renders the heart bar whenever custom
 * health moves. Construction is two-step to break the cycle (the store needs a listener, this needs
 * the store): build this, build the store with it, then {@link #bind}.
 */
public final class PlayerHealthSystem implements HealthListener {

    /**
     * How often the reconcile loop rescans a player's equipment. Equipment changes are rare, so a
     * few times a second is ample and cheap; the cost is a handful of slot reads per player per tick
     * of the period, and at most one tick of latency on a stat change (imperceptible).
     */
    private static final int RECONCILE_PERIOD_TICKS = 5;

    private final Scheduler scheduler;
    /** Where a crashed repeating loop is reported -- see EntityTaskTarget.loopFailed. */
    private final java.util.logging.Logger log;
    private final Keys keys;
    private final WeaponRegistry weapons;
    private final EnchantRegistry enchants;
    /** A1: the armor content, the source of each worn piece's Defense (and, from the sets PR, of the set). */
    private final io.github.butterflysmp.rpg.core.weapon.ArmorRegistry armor;
    private final HeartBarRenderer renderer = new HeartBarRenderer();
    private CombatantStats stats;
    private ResourcePool resources;
    private Accessories accessories;
    private ProfileService profiles;
    private Stones stones;
    private volatile io.github.butterflysmp.rpg.paper.accessory.TomePulses tomePulses;
    private volatile io.github.butterflysmp.rpg.paper.accessory.BlinkTomes blinkTomes;
    /** One of Us's Fire Resistance pass (the seat's G2, amended: level II), run beside the Tomes. */
    private volatile io.github.butterflysmp.rpg.paper.accessory.OneOfUsGuard oneOfUs;

    public PlayerHealthSystem(Scheduler scheduler, Keys keys, WeaponRegistry weapons,
                              EnchantRegistry enchants,
                              io.github.butterflysmp.rpg.core.weapon.ArmorRegistry armor,
                              java.util.logging.Logger log) {
        this.scheduler = scheduler;
        this.keys = keys;
        this.weapons = weapons;
        this.enchants = enchants;
        this.armor = armor;
        this.log = log;
    }

    /** Wire the store this renders. Called once in onEnable, right after the store is built. */
    public void bind(CombatantStats stats) {
        this.stats = stats;
    }

    /**
     * Wire the mana pool the reconcile loop pins on a max-mana change.
     *
     * <p>A second bind rather than a constructor parameter, because the pool is built AFTER this
     * system and cannot be built before it: the pool's own max resolver reads the stat store, and
     * the stat store's listener is this system. That is the same cycle {@link #bind} already breaks,
     * one step further along.
     */
    public void bindResources(ResourcePool resources) {
        this.resources = resources;
    }

    /**
     * Wire the accessory store, which the reconcile loop reads to merge each player's worn Artifact and accessories
     * into the stats, and the profile service, which the loop reads for the fragments, the level bonus and whether his
     * profile has loaded. Since the Artifact rename of 2026-12-20 no class gates an Artifact or an accessory, so the
     * accessory merge itself reads no profile.
     *
     * <p>A third bind, for the reason the other two give: both are built after this system. Until it
     * is called the loop contributes nothing from accessories -- {@link #accessoryContributions}
     * answers {@code NONE} -- which is the same answer an unloaded store gives.
     */
    public void bindAccessories(Accessories accessories, ProfileService profiles) {
        this.accessories = accessories;
        this.profiles = profiles;
    }

    /**
     * What this player's worn accessories contribute this pass. Read ONCE per pass and handed to every
     * merge below, so all stats see the same snapshot of the store and the profile.
     *
     * <p>Read from the ACCESSORY STORE, never from an equipment slot -- an accessory in the hand is an
     * item like any other and contributes nothing (the item carries no stat key; see
     * {@code AccessoryItems}). It reads no class: every worn Artifact contributes, whoever wears it (2026-12-20).
     */
    /**
     * The same reading, for the Healing Pulse's pulse-time re-check ({@code TomePulses}): one function, so the pulse and
     * the stats can never disagree about whether an accessory contributes.
     */
    public AccessoryContributions accessoryContributionsFor(UUID id) {
        return accessoryContributions(id);
    }

    /** The Healing Pulse's clocks, bound after the accessories (the fifth late bind, for the other four's reason). */
    public void bindTomePulses(io.github.butterflysmp.rpg.paper.accessory.TomePulses tomePulses) {
        this.tomePulses = tomePulses;
    }

    /** The armor set's STRIKE (A4, 2026-12-03), bound after the adapters it deals through. */
    private volatile ArmorStrikeDriver armorStrikes;

    public void bindArmorStrikes(ArmorStrikeDriver armorStrikes) {
        this.armorStrikes = armorStrikes;
    }

    /** An armour set's KEPT SUMMON (the Voidren set's V4, 2026-12-19), bound after the summon service it spawns through. */
    private volatile io.github.butterflysmp.rpg.paper.summon.ArmorSummonDriver armorSummons;

    public void bindArmorSummons(io.github.butterflysmp.rpg.paper.summon.ArmorSummonDriver armorSummons) {
        this.armorSummons = armorSummons;
    }

    /** The Blink's check clocks (the Blink Tome, 2026-11-26), bound after the accessories, the pulse's reason. */
    public void bindOneOfUs(io.github.butterflysmp.rpg.paper.accessory.OneOfUsGuard guard) {
        this.oneOfUs = guard;
    }

    /** HAZE's wiring (the seat's brief of 2026-12-23), bound at enable, for its quit and death hooks. */
    private volatile io.github.butterflysmp.rpg.paper.haze.HazeService haze;

    public void bindHaze(io.github.butterflysmp.rpg.paper.haze.HazeService haze) {
        this.haze = haze;
    }

    public java.util.Optional<io.github.butterflysmp.rpg.paper.haze.HazeService> haze() {
        return java.util.Optional.ofNullable(haze);
    }

    public void bindBlinkTomes(io.github.butterflysmp.rpg.paper.accessory.BlinkTomes blinkTomes) {
        this.blinkTomes = blinkTomes;
    }

    /** Souls (S2, S3, 2026-11-28): the sixth late bind, for the other five's reason (built after this system). */
    private volatile io.github.butterflysmp.rpg.paper.souls.SoulsService souls;

    public void bindSouls(io.github.butterflysmp.rpg.paper.souls.SoulsService souls) {
        this.souls = souls;
    }

    /** Login health (H1, H3, 2026-12-03): the seventh late bind, for the other six's reason (built after this system). */
    private volatile HealthArrivals arrivals;

    public void bindArrivals(HealthArrivals arrivals) {
        this.arrivals = arrivals;
    }

    /** The arrivals, for the selftest's hold and release (H6). Empty until bound. */
    public java.util.Optional<HealthArrivals> arrivals() {
        return java.util.Optional.ofNullable(arrivals);
    }

    /**
     * H3: were his profile, his accessories and his build all LOADED? Read at the START of a pass, so a restore that
     * follows it has every source of his max behind it: the profile (his level), the accessories, and the build (a
     * fragment such as {@code fragment_vigor} grants max health, and a still-loading build reads as the pool default).
     * A store that failed to load is not loaded: nothing is restored that session.
     */
    private boolean arrivalInputsLoaded(UUID id) {
        return profiles != null && profiles.profile(id).isPresent()
                && accessories != null && accessories.service().accessories(id).isPresent()
                && stones != null && stones.builds().build(id).isPresent();
    }

    /**
     * H3: the hearts rendered from the restore's result, on his own thread (the loop's), and ONE line reading back what
     * the vanilla bar now holds: {@code HEALTH ARRIVAL RENDER player= current= max= vanillaHealth= vanillaMax= tick=}.
     */
    private void renderArrival(Player player) {
        UUID id = player.getUniqueId();
        renderer.render(new EntityHeartBar(player), stats.current(id), stats.max(id));
        org.bukkit.attribute.AttributeInstance vanillaMax = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
        log.info(HealthArrival.renderLine(player.getName(), stats.current(id), stats.max(id), player.getHealth(),
                vanillaMax == null ? Double.NaN : vanillaMax.getValue(), Bukkit.getCurrentTick()));
    }

    /** The souls service, for the quit hook, the dev command and the selftest snapshot. Empty until bound. */
    public java.util.Optional<io.github.butterflysmp.rpg.paper.souls.SoulsService> souls() {
        return java.util.Optional.ofNullable(souls);
    }

    /** The Blink's wiring, for its quit and death hooks and the selftest's clear. Empty until bound. */
    public java.util.Optional<io.github.butterflysmp.rpg.paper.accessory.BlinkTomes> blinkTomes() {
        return java.util.Optional.ofNullable(blinkTomes);
    }

    private AccessoryContributions accessoryContributions(UUID id) {
        if (accessories == null) return AccessoryContributions.NONE;
        return accessories.contributions(id);
    }

    /**
     * Wire the build system's fragments (slice 4). A fourth bind, for the other three's reason: built
     * after this system. Until it is called {@link #fragmentContributions} answers {@code NONE}.
     */
    public void bindFragments(Stones stones) {
        this.stones = stones;
    }

    /**
     * What the CURRENT cell's fragments contribute this pass (the cell gate, PLAN-build-system.md 1.6).
     * Read once per pass, beside the accessories, and merged into the SAME desired map at every merge
     * point below -- never a second reconcile call, which would remove the first call's keys.
     */
    private FragmentContributions fragmentContributions(UUID id) {
        if (stones == null || profiles == null) return FragmentContributions.NONE;
        return stones.fragmentContributions(id, profiles.profile(id));
    }

    /**
     * What the player's LEVEL grants this pass. Level 1's bonus -- nothing -- until the profile has
     * loaded, which is the same "a join shows no bonus until the profile loads" the accessories accept.
     * Through {@code PlayerLevel.effectiveLevel}, so XP past the active cap grants the cap's bonus.
     */
    private LevelBonus levelBonus(UUID id) {
        if (profiles == null) return LevelBonus.at(1);
        return profiles.profile(id)
                .map(profile -> LevelBonus.forLifetimeXp(profile.lifetimeXp()))
                .orElse(LevelBonus.at(1));
    }

    /** The store this owns, for the dev commands that damage/heal through the observable path. */
    public CombatantStats stats() {
        return stats;
    }

    /**
     * A health change: refresh the player's heart bar, OR kill the player if this change zeroed their
     * custom HP. Only players are handled here; a mob change (the nameplate/mob-death phase) is ignored.
     * Resolves the player and hops onto its own thread before touching Bukkit -- the change may have
     * been emitted from any thread.
     *
     * The kill lives here, not in a separate death listener, so on THIS change we kill INSTEAD OF
     * rendering. setHealth(0) fires a normal PlayerDeathEvent (keep-inventory forced in RpgListeners).
     * onQuit does not run on death, so custom HP sits at 0 until onRespawn.
     *
     * <h2>WHAT THIS GUARANTEES, AND WHAT IT USED TO CLAIM</h2>
     *
     * This branch guarantees that <b>this invocation</b> does not render. <b>It never guaranteed
     * anything about the next one</b>, and the previous wording -- "it and the floored render never
     * race", with the code comment "no floor render competes" -- read as a property of the system.
     *
     * <p>It is not one, because {@code reachedZero} fires only on the TRANSITION to zero. The very
     * next {@code HealthChange} on an already-zero player is not a transition, so it falls through to
     * the render below -- and the render used to floor at half a heart, landing on top of the queued
     * {@code setHealth(0)}. Both hops are next-tick ({@code EntityScheduler.run} is documented as
     * such), so the revival could beat vanilla's death check. Measured 2026-09-06 in lava: death
     * screen up, health 1, respawn button inert, relog the only recovery.
     *
     * <p><b>A DAMAGE TICK AND A PASSIVE HEAL ARE THE SAME EVENT TO THIS METHOD</b> -- both are
     * non-transitioning changes on a zero-HP player -- so there was one defect here, not two, and
     * fixing only the damage path would have left it live behind the regeneration loop.
     *
     * <p>What closes it is {@code HeartBarRenderer} writing ZERO at zero rather than the floor, so a
     * late render agrees with the death instead of undoing it. The floor still applies strictly above
     * zero, which is the case it was always for. This branch's job is unchanged; only its promise has
     * been corrected to the one it can keep.
     */
    @Override
    public void onChange(HealthChange change) {
        if (!change.targetIsPlayer()) return;
        // H3: his window, if one is open, sees every change -- the killing one included -- before anything else here.
        HealthArrivals open = arrivals;
        if (open != null) open.observe(change);
        Player player = Bukkit.getPlayer(change.target());
        if (player == null) return;
        if (change.reachedZero()) {
            scheduler.onEntity(player, () -> player.setHealth(0));   // see below: the RENDER is what used to compete
            return;
        }
        scheduler.onEntity(player, () ->
                renderer.render(new EntityHeartBar(player), change.newCurrent(), change.max()));
    }

    /**
     * Register the player at base 100 full, render once (resetting a vanilla bar left stale from a
     * previous session), and start the reconcile loop that tracks their equipped +HP items.
     *
     * <p><b>THE 100 IS NOT WHAT HE KEEPS</b> (H1 to H3, 2026-12-03; BEN: "B, what you log out with"). His max is not
     * known here: his level, accessories and build load on their own clocks. So his arrival window opens now, and the
     * first reconcile pass that has all three behind it restores what he logged out with
     * ({@link HealthArrivals#afterPass}).
     */
    public void onJoin(Player player) {
        UUID id = player.getUniqueId();
        stats.register(id, CombatantStats.DEFAULT_PLAYER_BASE, true);
        if (arrivals != null) arrivals.begin(id, io.github.butterflysmp.rpg.core.combat.stat.HealthArrival.Cause.JOIN);
        scheduler.onEntity(player, () ->
                renderer.render(new EntityHeartBar(player), stats.current(id), stats.max(id)));
        startReconcileLoop(player);
    }

    /**
     * Drop the player's health state on logout, so no modifier or entry leaks across sessions. AFTER
     * {@code ProfileService.onQuit}, which has already captured his live health for the save (H1).
     */
    public void onQuit(UUID id) {
        if (arrivals != null) arrivals.forget(id);
        stats.clear(id);
        if (tomePulses != null) tomePulses.onQuit(id);   // H4: his pulse clock stops on quit
        if (armorStrikes != null) armorStrikes.onQuit(id);   // A4: a join starts the strike on cooldown; his hits go
    }

    /**
     * Respawn after a custom-HP death: register at base and RESTART the reconcile loop. Mirrors
     * {@link #onJoin}. The reset is owned here because onQuit does not run on death -- custom HP sat at 0
     * through the death screen. The loop restart is the load-bearing part: it self-cancelled on the death
     * screen (EntityTaskTarget is inactive while dead), so without this a respawned player would never
     * track gear +HP again. Profile is NOT reloaded -- it persists across death.
     *
     * <p><b>A RESPAWN IS AT FULL: HIS MAX, NOT 100</b> (H3, 2026-12-03; the seat's assumption, which Ben did not
     * object to). The register's 100 is a placeholder: the window opens here and the loop's first pass restores him to
     * his max ({@link HealthArrivals#afterPass}, cause respawn). Until that pass the bar shows 100 of 100.
     */
    public void onRespawn(Player player) {
        UUID id = player.getUniqueId();
        stats.register(id, CombatantStats.DEFAULT_PLAYER_BASE, true);
        if (arrivals != null) arrivals.begin(id, io.github.butterflysmp.rpg.core.combat.stat.HealthArrival.Cause.RESPAWN);
        // AMENDMENT 1, A2 (the seat, 2026-12-20): the register above zeroes his harvesting until the loop's first pass (5
        // ticks out, scheduled, not inline), so the siphon that pass kept is dropped HERE, beside the stats it rode with:
        // a kill credited in that window must not pay Soul Siphon's extra on a base of 0. The next pass keeps it again.
        // (Below the window's open, not between: H3 pins arrivals.begin to the line right after the register.)
        if (souls != null) souls.siphon(id, io.github.butterflysmp.rpg.core.souls.SoulSiphon.Held.NONE);
        if (armorStrikes != null) armorStrikes.forget(id);   // A4: a respawn starts the strike on cooldown
        scheduler.onEntity(player, () ->
                renderer.render(new EntityHeartBar(player), stats.current(id), stats.max(id)));
        startReconcileLoop(player);
    }

    /**
     * A per-player loop that rescans equipment and converges the store's max modifiers to it. Same
     * shape as the Soaked countdown -- {@link RepeatingTask} on an {@link EntityTaskTarget} -- so it
     * self-cancels when the player leaves and never touches a removed entity. The body never returns
     * false: it runs until the player is gone, at which point the target reports inactive and the
     * task stops. Cleanup of the store is the quit handler's job, not the loop's.
     */
    private void startReconcileLoop(Player player) {
        EntityTaskTarget target = new EntityTaskTarget(player, scheduler, log);
        UUID id = player.getUniqueId();
        RepeatingTask.start(target, RECONCILE_PERIOD_TICKS, "health-reconcile", () -> {
            // EVERY STAT THIS LOOP CONVERGES IS RECONCILED BELOW -- the reconcile calls in this body
            // ARE the list, so this sentence cannot disagree with itself. Five of them, to show the
            // shape: max HP from +HP items, attack damage from the held weapon's declared
            // attack_damage (a MAIN_HAND modifier), attack speed from equipped speed sources, the
            // class-damage bonus from equipped "+N <Class> Damage" gear MATCHING the held weapon's
            // class, and the enchant-damage percent from the damage enchants ON the held weapon
            // matching THAT weapon's class. Same leak-proof diff for every one, so a weapon
            // swap/drop follows within a tick and respawn re-derives them all for free.
            //
            // (THE COUNT IS GONE, AND THAT IS THE THIRD ATTEMPT AT THIS SENTENCE. It read "all five"
            // while the set had grown; it was bumped to "Eleven stats ... all eleven" with a note
            // saying it was "phrased now so it cannot go stale again" -- and that phrasing STILL LED
            // WITH A COUNT. The A2 quiver slice adds two stats to this loop, which would have made
            // both words wrong again, so the number came out one commit BEFORE it would have gone
            // stale rather than one after. A count is a claim about a set; the set is the calls in
            // this body; so the calls are what this sentence points at.)
            //
            // The class one is why a weapon swap needs no event of its own: the held weapon's class
            // is re-read every scan, so the same worn gear simply selects a different grant, and a
            // grant that stops matching is absent from the desired set rather than zeroed.
            // TWO SOURCES, ONE RECONCILE CALL, and that is not a tidiness preference.
            // ModifierReconciler.reconcile removes every applied source absent from the map it is
            // handed, so reconciling the fixture scan and the Growth scan separately would have
            // each wipe the other's sources -- the stat would hold whichever ran last, silently and
            // forever. Merged first, reconciled once.
            //
            // The Growth keys are namespaced ("growth:CHEST") because HealthModifierItems walks ALL
            // slots on bare slot names, so a fixture item and a Growth piece in the same slot would
            // otherwise collide on one key and Stat.putModifier would keep only one of them.
            // THE ACCESSORIES, read once for the whole pass and merged into each stat they touch BEFORE
            // that stat's one reconcile -- the rule the two paragraphs above state, applied to a third
            // source. AccessoryContributions.merged is a named two-argument merge for the reason the
            // quiver-size note below records: an inline putAll here was once deleted and nothing reddened.
            // H3: read FIRST, before any source of his max is read, so "loaded" can only understate what this pass used.
            boolean arrivalInputsLoaded = arrivalInputsLoaded(id);
            AccessoryContributions fromAccessories = accessoryContributions(id);
            // THE HEALING PULSE (the seat's H3): its clock starts and stops on THIS reading's active behaviours, never a
            // second reading of the slot. Null until bound, which is the same "nothing active" an unloaded store gives.
            if (tomePulses != null) tomePulses.reconcile(player, fromAccessories.enchantedSlots());
            // THE BLINK (K1): its check clock starts and stops on the SAME reading, never a second reading of the slot.
            if (blinkTomes != null) blinkTomes.reconcile(player, fromAccessories.enchantedSlots());
            if (oneOfUs != null) oneOfUs.reconcileFire(player,
                    fromAccessories.enchantBehaviourLevel(io.github.butterflysmp.rpg.core.enchant.EnchantEffect.ONE_OF_US));
            FragmentContributions fromFragments = fragmentContributions(id);
            // THE LEVEL, a fourth source (PLAN-level-bonuses.md): Ben's bonuses as a pure function of the
            // EFFECTIVE level, re-derived from lifetime XP every pass, so nothing is stored. Merged AFTER the
            // fragments' map at each stat it grants -- FragmentWiringSignatureTest pins accessories and
            // fragments adjacent on one line -- and never a reconcile call of its own, for the reason above.
            LevelBonus fromLevel = levelBonus(id);
            // THE ARMOR SET, a fifth source (B3, PLAN-armor-sets.md 3): the active set's bonuses, merged into the FIRST (gear)
            // argument of each stat's ONE reconcile through a named merge -- never a second reconcile, never an inline putAll. Off
            // is absence: the set's one key ("armorset:<tier>") is missing from the next pass and the reconciler drops it.
            // A2/A4 (2026-12-03): the four slots are READ ONCE a pass, and both readers take that one reading: the stat
            // bonuses (merged below) and the set's STRIKE, whose clock is asked on this same thread.
            java.util.List<io.github.butterflysmp.rpg.core.weapon.ArmorSetDecision.ActiveSet> activeSets =
                    ArmorSetItems.active(player, keys, armor);
            io.github.butterflysmp.rpg.core.weapon.ArmorSetContributions fromSet =
                    io.github.butterflysmp.rpg.core.weapon.ArmorSetContributions.of(activeSets);
            if (armorStrikes != null) armorStrikes.pass(player, activeSets);
            // V4 (the Voidren set, 2026-12-19): the set's kept summon, asked on this same thread with this same reading.
            if (armorSummons != null) armorSummons.pass(player, activeSets);
            Map<String, Double> desiredMax = new HashMap<>(HealthModifierItems.desiredModifiers(player, keys));
            desiredMax.putAll(GrowthModifierItems.desiredModifiers(player, keys, enchants));
            stats.reconcileMaxModifiers(id, AccessoryContributions.merged(AccessoryContributions.merged(desiredMax, fromSet.sources(AccessoryStat.MAX_HEALTH)),
                    fromAccessories.sources(AccessoryStat.MAX_HEALTH), fromFragments.sources(AccessoryStat.MAX_HEALTH),
                    fromLevel.sources(AccessoryStat.MAX_HEALTH)));
            Map<String, Double> desiredAttack = WeaponAttackItems.desiredAttackModifiers(player, keys, weapons, enchants);
            stats.reconcileAttackModifiers(id, desiredAttack);
            Map<String, Double> desiredSpeed = AttackSpeedModifierItems.desiredModifiers(player, keys);
            stats.reconcileAttackSpeedModifiers(id, desiredSpeed);
            // And REFLECT that stat onto vanilla's own attack-speed attribute, which is what
            // actually paces a basic melee swing now that vanilla's crosshair attack delivers it.
            // Placed immediately after the reconcile above, for the reason the defense pair below
            // states: it must draw the value that just converged, not the previous scan's. The
            // weapon's cadence comes from the held DEFINITION, never from the attribute we write.
            AttackSpeedAttributeOverride.apply(player, keys,
                    WeaponAttackItems.heldMeleeSpeed(player, keys, weapons), stats.attackSpeedValue(id));
            Map<String, Double> desiredClass =
                    ClassDamageModifierItems.desiredModifiers(player, keys, weapons,
                            fromAccessories.classGrants());
            stats.reconcileClassDamageModifiers(id, desiredClass);
            // The fifth reads only the MAIN HAND, unlike the four above: a damage enchant is not
            // worn elsewhere and pointed at your weapon, it is ON the weapon, so the gate compares
            // the enchant's class against the class of the item carrying it.
            Map<String, Double> desiredEnchant =
                    DamageEnchantItems.desiredModifiers(player, keys, weapons, enchants);
            stats.reconcileEnchantDamageModifiers(id, desiredEnchant);

            // The seventh and eighth: crit chance and crit damage, from the two _TEMP fixtures. Same
            // slot scan and same leak-proof diff as the rest, so an item swapped out of a hand is
            // absent from the next scan and its source is dropped. They converge INDEPENDENTLY --
            // one item can raise how often you crit without touching how hard, which is the whole
            // reason crit is two stats rather than one.
            // K2 (2026-11-25): the HELD WEAPON is one more source of the same stat, merged into the FIRST (gear) argument of
            // this ONE reconcile, as the armor set's bonuses are, never a call of its own (the rule above). Its key,
            // "weapon:MAIN_HAND", is absent the pass after it leaves the main hand.
            stats.reconcileCritChanceModifiers(id, AccessoryContributions.merged(AccessoryContributions.merged(
                    CritModifierItems.desiredChanceModifiers(player, keys),
                    io.github.butterflysmp.rpg.core.weapon.HeldWeaponCrit.sources(
                            WeaponItems.heldWeaponId(player, keys).flatMap(weapons::find)),
                    CritChanceEnchantItems.desiredModifiers(player, keys, enchants)),   // K9: its own key, so the two add
                    fromAccessories.sources(AccessoryStat.CRIT_CHANCE), fromFragments.sources(AccessoryStat.CRIT_CHANCE),
                    fromLevel.sources(AccessoryStat.CRIT_CHANCE)));
            stats.reconcileCritDamageModifiers(id, AccessoryContributions.merged(
                    CritModifierItems.desiredDamageModifiers(player, keys),
                    fromAccessories.sources(AccessoryStat.CRIT_DAMAGE), fromFragments.sources(AccessoryStat.CRIT_DAMAGE)));

            // The sixth is the only one whose source is SHIPPED VANILLA CONTENT rather than a dev
            // fixture or an authored weapon: it reads the armor value off whatever armor the player
            // happens to be wearing. The override runs AFTER the reconcile, so it draws the value
            // that just converged rather than the one from the previous scan.
            //
            // TWO NUMBERS FROM ONE WALK. The stat converges to what each slot CONTRIBUTES; the bar
            // cancels what the vanilla attribute actually HOLDS. They are equal today and will not
            // be once an enchant can add Defense, which is why they are read and passed separately
            // rather than one sum serving both -- see DefenseModifierItems.
            // The NINTH and ELEVENTH stats, converged TOGETHER because they share one current.
            // Max mana is the ceiling that current approaches; mana regen is the slope it approaches
            // at. Both live on HealthState, the current lives in ResourcePool, and a change to
            // either has to stamp it -- once.
            //
            // ManaTransition owns that, in core, rather than here. Not tidiness: written inline as
            // `if (reconcileMax(...) || reconcileManaRegen(...))` the || short-circuits, so on any
            // tick where the ceiling changed the RATE reconcile never runs and regen modifiers
            // silently stop converging. In this loop nothing can observe that. In core it is a unit
            // test. Same for the freeze guard -- pinning on a pass where nothing moved re-stamps
            // asOfTick four times a second, so elapsed never grows and mana stops regenerating
            // entirely, with a stat block that still reads correctly.
            ManaTransition.reconcile(stats, resources, id, ResourceCost.DEFAULT_RESOURCE,
                    AccessoryContributions.merged(ManaBankModifierItems.desiredModifiers(player, keys, enchants),
                            fromAccessories.sources(AccessoryStat.MAX_MANA), fromFragments.sources(AccessoryStat.MAX_MANA)),
                    // MANA BATTERY (the seat's B3, 2026-11-27): the worn pieces' MANA_REGEN, merged into the FIRST (gear)
                    // argument beside the TEMP fixture through the named merge, so it reaches this ONE regen reconcile.
                    AccessoryContributions.merged(AccessoryContributions.merged(ManaRegenModifierItems.desiredModifiers(player, keys),
                            ManaBatteryModifierItems.desiredModifiers(player, keys, enchants), fromSet.sources(AccessoryStat.MANA_REGEN)),
                            fromAccessories.sources(AccessoryStat.MANA_REGEN), fromFragments.sources(AccessoryStat.MANA_REGEN)));

            // The TENTH, and the quietest: the passive regeneration RATE, in HP per second. No
            // event, no override, no pin.
            //
            // NOT because "a rate has no current" -- that was this comment's old reason and the
            // eleventh stat above disproves it, being a rate that needs a pin. The reason is that
            // health regen is EAGER: HealthRegenSystem pays rate x dt every second, so nothing is
            // ever accrued-but-unpaid for a rate change to re-price. Mana is LAZY-INTEGRATED
            // (amount + elapsed * rate, evaluated on read), so changing its rate re-prices ticks
            // that already passed. Eager versus lazy is the axis; having a current is not.
            //
            // RECOVERY (the seat's R3, 2026-11-28): the worn pieces' HEALTH_REGEN, merged into the FIRST (gear) argument
            // beside the TEMP fixture and the armor set through the named merge, so it reaches this ONE reconcile.
            stats.reconcileHealthRegenModifiers(id, AccessoryContributions.merged(
                    AccessoryContributions.merged(HealthRegenModifierItems.desiredModifiers(player, keys),
                            RecoveryModifierItems.desiredModifiers(player, keys, enchants), fromSet.sources(AccessoryStat.HEALTH_REGEN)),
                    fromAccessories.sources(AccessoryStat.HEALTH_REGEN), fromFragments.sources(AccessoryStat.HEALTH_REGEN),
                    fromLevel.sources(AccessoryStat.HEALTH_REGEN)));

            // COOLDOWN REDUCTION (Chronos, the seat's T2, 2026-11-28): a percent off weapon and active cooldowns, off the
            // worn chestplate. ONE source today, so ONE reconcile of its own; a later source is merged into this call.
            // SILENT and VOID: the percent is read once, when a cooldown is started, so a change re-prices nothing.
            stats.reconcileCooldownReductionModifiers(id, ChronosModifierItems.desiredModifiers(player, keys, enchants));

            // SOULS (the seat's S2 and S3, 2026-11-28; U2, 2026-11-29): max souls is every worn Soul Bank piece merged with
            // the slotted fragments' MAX_SOULS (Soul Vessel), ONE reconcile; soul harvesting is the MAIN HAND's weapon, not
            // broken, merged with the fragments' SOUL_HARVESTING (Reaper), ONE reconcile. NOTHING comes from his element:
            // BEN, "Actually make these both Fragments", replaced the undead base of 20 (deleted, U2). SoulsTransition
            // writes the max-fell clamp, and the first pass after his profile loads seeds the pool from it (SoulsService).
            if (souls != null) {
                souls.reconcile(id, player.getName(),
                        AccessoryContributions.merged(SoulBankModifierItems.desiredModifiers(player, keys, enchants),   // S6
                                fromFragments.sources(AccessoryStat.MAX_SOULS)),                                     // U2
                        AccessoryContributions.merged(io.github.butterflysmp.rpg.core.weapon.HeldWeaponSouls.sources(
                                        WeaponItems.heldWeaponId(player, keys).flatMap(weapons::find),
                                        io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.isBroken(
                                                player.getInventory().getItemInMainHand())),
                                fromFragments.sources(AccessoryStat.SOUL_HARVESTING)));                              // U2
                // SOUL SIPHON (the seat's brief of 2026-12-20, F4): the SAME main hand as the harvesting above, in the SAME
                // pass, under the same two conditions (a minted weapon, not broken), kept beside the stat for the kill.
                org.bukkit.inventory.ItemStack siphonHand = player.getInventory().getItemInMainHand();
                souls.siphon(id, io.github.butterflysmp.rpg.paper.souls.SoulSiphonItems.held(siphonHand,
                        WeaponItems.heldWeaponId(player, keys).flatMap(weapons::find).isPresent(),
                        io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.isBroken(siphonHand), keys, enchants));
            }


            // QUIVER SIZE: whole arrows added to the PLAYER'S QUIVER (a bow's, since 2026-12-07; never a
            // crossbow's magazine). SILENT and VOID, like health regen -- but for a different reason,
            // and the difference is worth one line because the usual one does not apply.
            //
            // Mana regen returns boolean because the pool accrues LAZILY, so a rate change re-prices
            // elapsed ticks and the caller must pin. His quiver's count is a stored integer that the refill
            // pass steps once a tick (QuiverRefillSystem, 2026-12-23), so a new size re-prices nothing.
            //
            // THE DECREASE-CLAMP IS NOT HERE, AND EACH STORE HAS ITS OWN:
            //   THE PLAYER'S QUIVER: the refill pass removes what no longer fits at its next tick, so within
            //   a tick of this reconcile, and it redraws the Nexus slot (PlayerQuiver.tick).
            //   A MAGAZINE, on a crossbow's item: QuiverItems.setLoaded, which holds the new capacity and the
            //   count in one call with Quiver.clamp between them. Its size is its authored rounds and its own
            //   Extended Mag, never this stat, and is as of its last write (a shot, a reload, a mint).
            // A clamp on this path would be a second enforcement site for one capacity, and an in-play
            // write with no render, which is boot row V1's defect in a new location.
            //
            // TWO SOURCES, ONE RECONCILE CALL -- and it is the same rule the max-health pair above
            // states, arriving at the stat this file's own comment predicted it would. The quiver
            // gained a second source when Expanded Quiver landed: the PDC instrument
            // (QuiverSizeModifierItems, all slots) and the enchant (ExpandedQuiverModifierItems,
            // the leggings since 2026-12-07, the main hand before). ModifierReconciler.reconcile removes every applied source ABSENT
            // from the map it is handed, so reconciling the two separately would have each wipe the
            // other's -- the magazine would hold whichever ran last, silently and forever.
            //
            // The enchant's keys are namespaced ("expandedquiver:HAND") because the instrument scan
            // walks ALL slots on BARE slot names, so an instrument and an enchanted weapon in the
            // SAME HAND would otherwise collide on "HAND" and Stat.putModifier would keep only one.
            // One slot makes that collision one /rpg give away, not hypothetical.
            // A NAMED TWO-ARGUMENT MERGE, NOT AN INLINE putAll, AND THE DIFFERENCE IS MEASURED.
            // This was inline -- new HashMap<>(a) then putAll(b), exactly as the max-health pair
            // above still is -- until 2026-09-13, when the mutation that DELETES the putAll was run
            // and reddened NOTHING across the whole suite. This method needs a live Player, so no
            // unit test reaches it; the core row that models the defect asserts against Stat, not
            // against this line. The trap was documented and not guarded.
            //
            // mergedSources takes both maps, so dropping a source now means dropping an argument,
            // and that does not compile. See its javadoc.
            stats.reconcileQuiverSizeModifiers(id, ExpandedQuiverModifierItems.mergedSources(
                    QuiverSizeModifierItems.desiredModifiers(player, keys),
                    ExpandedQuiverModifierItems.desiredModifiers(player, keys, enchants)));
            // Q1 (2026-11-25): the quiver's PERCENT term, its own stat and its own ONE reconcile; an armor set's
            // quiver_size_percent is its only source, and since C2 (2026-12-07) no shipped set declares one (chainmail moved
            // to the reload, below). It sizes the PLAYER's quiver (PlayerQuiver.capacity), never a crossbow's magazine.
            stats.reconcileQuiverSizePercentModifiers(id, fromSet.quiverPercent());
            // B5a (u8/e-bow-refill, 2026-12-23): BOTH of his quiver's size terms now read what he wears, so the refill pass may
            // clamp and fill it. After the two reconciles and never before: until this line a join or a respawn reads 24.
            stats.quiverSizeConverged(id);
            // C1 (2026-12-07): the reload's PERCENT term, its own stat and its own ONE reconcile; the chainmail set is its only
            // source. Combined with the flat reload term in ReloadTime.resolve(authored, flat, percent), never here.
            stats.reconcileReloadTimePercentModifiers(id, fromSet.reloadPercent());

            // RELOAD TIME: ticks added to the held weapon's authored reload. Silent and void, same
            // as the line above, and for one extra reason of its own -- a running reload's deadline
            // was STAMPED when it began and is never recomputed, so a change here cannot re-price a
            // timer already in flight. A1 made that structural by removing the duration from
            // Quiver.reloadComplete's parameters entirely.
            //
            // SEPARATE FROM THE LINE ABOVE, NOT MERGED INTO IT. Two scanners against two targets is
            // what buys the ability to watch one stat hold still while the other moves; merging them
            // would delete the only staging in which that observation exists.
            // DEFT HANDS made it TWO SOURCES, so they reconcile in ONE call through a named merge, for the reason the
            // quiver pair above gives: separately, each would wipe the other.
            stats.reconcileReloadTimeModifiers(id, DeftHandsModifierItems.mergedSources(
                    ReloadTimeModifierItems.desiredModifiers(player, keys),
                    DeftHandsModifierItems.desiredModifiers(player, keys, weapons, enchants)));

            DefenseModifierItems.Worn worn = DefenseModifierItems.scan(player, keys, enchants, armor);
            // Accessory defense merged BEFORE the reconcile, so the bar override below draws a value that
            // already includes it.
            stats.reconcileDefenseModifiers(id, AccessoryContributions.merged(AccessoryContributions.merged(worn.defense(), fromSet.sources(AccessoryStat.DEFENSE)),
                    fromAccessories.sources(AccessoryStat.DEFENSE), fromFragments.sources(AccessoryStat.DEFENSE),
                    fromLevel.sources(AccessoryStat.DEFENSE)));
            ArmorBarOverride.apply(player, keys, stats.defenseValue(id), worn.nativeArmor());

            // H3, LAST: every stat of this pass has converged, his max among them. Once per join and once per respawn.
            HealthArrivals arriving = arrivals;
            if (arriving != null && arriving.afterPass(id, player.getName(), arrivalInputsLoaded).isPresent()) {
                renderArrival(player);
            }
            return true;
        }, () -> { });
    }
}
