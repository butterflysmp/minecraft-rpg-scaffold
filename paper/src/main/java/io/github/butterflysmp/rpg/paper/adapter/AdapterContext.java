package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.Wither;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.paper.accessory.Accessories;
import io.github.butterflysmp.rpg.paper.build.Stones;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.StatusDefinition;
import io.github.butterflysmp.rpg.paper.content.StatusRegistry;
import org.bukkit.Bukkit;
import io.github.butterflysmp.rpg.paper.content.VisualRegistry;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;

/**
 * Everything the Bukkit adapters need in order to do their job, built once in
 * onEnable and shared by every adapter instance.
 *
 * Shared is the operative word. PaperCombatWorld.combatantsNear builds a fresh
 * BukkitCombatant per entity per call, and RpgCommand builds a fresh
 * PaperCombatWorld per cast. A warn-once set living on either would be reborn
 * empty on every area pulse, which turns warn-once into warn-always -- the exact
 * log spam it exists to prevent. It has to live here.
 *
 * The content registries ride along for the same reason they always have: the things
 * that need them are reached through {@code adapters}, not through the plugin. {@code elements}
 * joined visuals/statuses so {@link io.github.butterflysmp.rpg.paper.weapon.WeaponItems#mint}
 * can colour a weapon's element line from that element's own content, rather than threading
 * an ElementRegistry through five RpgCommand signatures to reach two mint call sites.
 *
 * <p>{@code enchants} rides along for exactly the same reason: EnchantLore needs an enchant's
 * display name and max_level to render "Unbreaking III", and the only things that render lore are
 * WeaponItems.mint and remint, both of which already take an AdapterContext.
 *
 * <p>{@code craftResults} is the third instance of that argument. The only thing that asks "should
 * this crafted item become one of ours" is {@code CraftingMenu}, which is constructed with nothing
 * but a player and this context -- so threading the three gear registries through the hijack table
 * to reach one lookup would be exactly the five-signature detour {@code elements} was admitted to
 * avoid. The index is built once at boot and is immutable afterwards, like every other registry here.
 *
 * <p>{@code accessories} is the fourth: the accessory registry and store, read by the reconcile
 * loop, the stats sheet on {@code /rpg stats} and on the Nexus hub's stats head, and {@code /rpg give}.
 * The hub is rebuilt from about ten call sites, each passing a fixed set of services; carrying this
 * here rather than adding it to all ten is the same five-signature argument.
 *
 * <p>{@code stones} is the fifth, for the same argument: the Ability Stone's key, pools and ability names,
 * read by the Settings screen and the slot picker, which are built from those same call sites
 * (PLAN-build-system.md section 2.5).
 *
 * <p>{@code armor} is the armour registry (2026-12-12, the seat's G2): the gear score's walk seats a piece by its OWN
 * definition's slot, not the slot it sits in, and two of its callers ({@code InventoryCraft}, {@code ArrivalConverter})
 * hold nothing but a player and this context. Loaded once at enable, before this context, like {@code weapons}.
 *
 * <p>{@code wither} is the second instance of {@code scorch}'s store ({@link DotStatus}, at
 * {@code Wither.PERIOD_TICKS}; WITHER-STATUS). A separate instance on purpose: Ignite reads {@code scorch} alone.
 * <p>{@code safeLandings} is a status store like {@code scorch}: a leap's fall-damage mark (section 7.6), armed by
 * the dash's handle and read by the FALL arm of {@code RpgListeners.onEnvironmentalDamage}.
 *
 * <p>{@code mobTrace} is {@code /rpg mobtrace}'s switch, read by {@code PaperCombatWorld.traceHit} for the
 * {@code PLAYERHIT} line (PLAN-melee-class.md, Q8). The switch itself stays on {@code MobNameplateManager},
 * beside {@code MOBSEED} and {@code MOBHIT}; this is a read of it, not a second copy.
 *
 * <p>{@code durability} is the rarity table of {@code content/durability.yml} (Ben, 2026-12-19: "We need to do a
 * Durability Balance across all items"), core's immutable {@code DurabilityTable}. It rides here for the {@code elements}
 * argument: the four mints that write it take nothing but a definition and this context. Loaded once at enable, before
 * this context, as {@code world_damage.yml}'s rules are.
 *
 * <p>{@code repairs} is {@code content/repair.yml} (Ben, 2026-12-19: "Yes, add repair"; "The item's own material"),
 * core's immutable {@code RepairTable}: which items repair which gear in the anvil screen. It rides here as
 * {@code durability} does, and only {@code AnvilMenu} reads it. Loaded once at enable, before this context.
 */
public record AdapterContext(Scheduler scheduler, Keys keys,
                             VisualRegistry visuals, StatusRegistry statuses,
                             ElementRegistry elements, EnchantRegistry enchants,
                             Logger log, Set<String> warned,
                             ImmobilizeStatus immobilize, SoakedStatus soaked,
                             ImmobilizeStatus freeze, ScorchStatus scorch, DotStatus wither,
                             CombatantStats stats, double anchorDrift,
                             CraftResultIndex craftResults, WeaponRegistry weapons, ArmorRegistry armor,
                             Accessories accessories,
                             Stones stones, SafeLandings safeLandings,
                             BooleanSupplier mobTrace, ShotSink shots,
                             ShieldSink shields, PendingWork work,
                             io.github.butterflysmp.rpg.core.shape.DragMotion dragMotion,
                             DragTrace dragTrace,
                             io.github.butterflysmp.rpg.core.fight.DamageGate gate,
                             io.github.butterflysmp.rpg.core.ability.effect.BehaviourHits behaviourHits,
                             io.github.butterflysmp.rpg.core.combat.Orbs orbs,
                             io.github.butterflysmp.rpg.core.summon.SummonStore summons,
                             io.github.butterflysmp.rpg.core.combat.FusedChunks fused,
                             io.github.butterflysmp.rpg.core.accessory.BlinkedPlayers blinked,
                             io.github.butterflysmp.rpg.core.combat.HazedPlayers hazed,
                             TargetGuard.Late targetGuard,
                             AttackSink.Late attacks,
                             io.github.butterflysmp.rpg.core.combat.PulseRuns pulseRuns,
                             SoulSink.Late souls,
                             Provocation.Late provocation,
                             io.github.butterflysmp.rpg.core.party.Allegiance.Late allegiance, io.github.butterflysmp.rpg.paper.catalogue.Catalogue.Late catalogue,
                             io.github.butterflysmp.rpg.paper.waypoint.WaypointService.Late waypoints,
                             io.github.butterflysmp.rpg.paper.weapon.PlayerQuivers quivers,
                             io.github.butterflysmp.rpg.paper.summon.BiteSweep.Late biteSweep,
                             io.github.butterflysmp.rpg.paper.summon.RideableWeapons.Late rideable,
                             io.github.butterflysmp.rpg.paper.hud.ActionBarNotices notices,
                             io.github.butterflysmp.rpg.core.combat.DamageReductions reductions,
                             io.github.butterflysmp.rpg.core.weapon.DurabilityTable durability,
                             io.github.butterflysmp.rpg.core.anvil.RepairTable repairs,
                             io.github.butterflysmp.rpg.core.ability.effect.Purification.Regimens purifyRegimens,
                             io.github.butterflysmp.rpg.core.combat.OrbitRuns orbitRuns,
                             io.github.butterflysmp.rpg.paper.ultimate.UltimateWindowService.BossBarSink orbitBars,
                             io.github.butterflysmp.rpg.core.friend.Friendship.Late friendship,
                             io.github.butterflysmp.rpg.core.ability.RapidFires rapidFires) {

    public AdapterContext(Scheduler scheduler, Keys keys, VisualRegistry visuals,
                          StatusRegistry statuses, ElementRegistry elements,
                          EnchantRegistry enchants, Logger log,
                          CombatantStats stats, double anchorDrift,
                          CraftResultIndex craftResults, WeaponRegistry weapons, ArmorRegistry armor,
                          Accessories accessories,
                          Stones stones, BooleanSupplier mobTrace,
                          io.github.butterflysmp.rpg.core.weapon.DurabilityTable durability,
                          io.github.butterflysmp.rpg.core.anvil.RepairTable repairs) {
        this(scheduler, keys, visuals, statuses, elements, enchants, log, ConcurrentHashMap.newKeySet(),
                new ImmobilizeStatus(), new SoakedStatus(), new ImmobilizeStatus(),
                new ScorchStatus(statusIdOf(statuses, StatusDefinition.Scorch.class, "scorch"),
                        dotTrace(log, mobTrace), douseTrace(log, mobTrace)),
                // THE SECOND INSTANCE OF THE ONE STORE, AND IT MUST BE A SEPARATE ONE (WS1, WS2): Ignite
                // reads scorch() only, so handing this slot the scorch instance would make every withered
                // death explode. DotStatusTest.aWitherApplicationNeverScorches holds it.
                new DotStatus(Wither.PERIOD_TICKS, "wither",
                        statusIdOf(statuses, StatusDefinition.Wither.class, "wither"),
                        dotTrace(log, mobTrace)),
                stats, anchorDrift, craftResults, weapons, armor, accessories, stones, new SafeLandings(), mobTrace,
                new ShotSink.Late(), new ShieldSink.Late(), new PendingWork(),
                // THE ONE TALLY OF EVERY DRAG (2026-11-18): two implosions on one body in one tick add to one velocity.
                new io.github.butterflysmp.rpg.core.shape.DragMotion(),
                // THE DRAG'S PER-TICK INSTRUMENT (feat/drag-additive): off until the selftest turns it on.
                new DragTrace(),
                // THE MAGE'S DAMAGE GATE (the dragon fight's step F6): asked at BukkitCombatant's one choke point.
                new io.github.butterflysmp.rpg.core.fight.DamageGate(),
                // THE ONE BEHAVIOUR EXECUTOR (the seat's B2-B4, 2026-11-23): its state outlives every cast, so one per server.
                new io.github.butterflysmp.rpg.core.ability.effect.BehaviourHits(),
                // EVERY STANDING ORB (Lapis Crystal's D2, 2026-11-23): an orb outlives its cast, so one per server.
                new io.github.butterflysmp.rpg.core.combat.Orbs(),
                new io.github.butterflysmp.rpg.core.summon.SummonStore(),   // 3b: who owns which summon body
                // EVERY LIVE FUSED CHUNK (the seat's F2, 2026-11-26): a chunk outlives its cast by its fuse, so one per server.
                new io.github.butterflysmp.rpg.core.combat.FusedChunks(),
                // EVERY BLINKED PLAYER (the Blink Tome's K4, 2026-11-26): the engine's own state, read on any mob's thread.
                new io.github.butterflysmp.rpg.core.accessory.BlinkedPlayers(),
                // EVERY HAZED PLAYER (Haze, the seat's H3, 2026-12-23): held as the blinked state is, for its reasons.
                new io.github.butterflysmp.rpg.core.combat.HazedPlayers(),
                // WHO A MOB MAY NOT TARGET (K7): bound at enable to the Blink's wiring and the rules beside it, Haze's
                // among them (2026-12-23); until then nobody is hidden.
                new TargetGuard.Late(),
                // HIS ATTACK (K5): the fire and the melee seams tell it; bound at enable to the Blink, then Haze.
                new AttackSink.Late(),
                // EVERY CASTER'S PULSES STILL TO FIRE (Smolder, the seat's Z5, 2026-11-27): a run outlives its cast, so one
                // per server, on the orb's pattern.
                new io.github.butterflysmp.rpg.core.combat.PulseRuns(),
                // WHERE A CAST'S SOULS GO (Hunger, the seat's U4, 2026-11-29): bound to the souls service at enable.
                new SoulSink.Late(),
                // AN ABILITY HIT'S PROVOCATION (the seat's P1, 2026-11-30): MobTargets.set tells it; bound to AbilityAnger.
                new Provocation.Late(),
                // WHO IS ON ONE SIDE (the seat's A1, 2026-12-02): bound over the party book and the summon store at enable.
                new io.github.butterflysmp.rpg.core.party.Allegiance.Late(), new io.github.butterflysmp.rpg.paper.catalogue.Catalogue.Late(),   // THE CATALOGUE (K3, 2026-12-03): bound at enable
                // PYLONS AND THE RIFT (the seat's W1 to W7, 2026-12-03): bound at enable; the screen reads it.
                new io.github.butterflysmp.rpg.paper.waypoint.WaypointService.Late(),
                // EVERY PLAYER'S QUIVER (the seat's Q5 to Q9, 2026-12-07): his count outlives a held bow, so one store per
                // server; bound to his profile at enable. The stats are read lazily, at each decision.
                new io.github.butterflysmp.rpg.paper.weapon.PlayerQuivers(id -> stats.quiverSizeBonusValue(id),
                        id -> stats.quiverSizePercentValue(id), id -> stats.quiverSizeReady(id), line -> log.info(line), mobTrace),   // a lambda: a unit test passes no log
                // WHICH WEAPONS' SUMMONS BITE (the seat's S2, 2026-12-08): the mint stamps the bite sweep's group on them; bound at
                // enable over the loaded weapons and summons.
                new io.github.butterflysmp.rpg.paper.summon.BiteSweep.Late(),
                // WHICH WEAPONS' SUMMONS CAN BE RIDDEN (Soul Bond's S2, 2026-12-08): the roll asks it; bound at enable over the
                // loaded weapons and summons.
                new io.github.butterflysmp.rpg.paper.summon.RideableWeapons.Late(),
                // THE ONE DOOR TO THE ACTION BAR (the notice-holds brief's H1, 2026-12-12): one set of holds per server, read
                // by the stats bar. The tick is read at each send; a hold's end is traced while /rpg mobtrace is on.
                new io.github.butterflysmp.rpg.paper.hud.ActionBarNotices(
                        new io.github.butterflysmp.rpg.core.hud.ActionBarHolds<>(),
                        () -> org.bukkit.Bukkit.getCurrentTick(), mobTrace),
                // WHO CARRIES A LIVE REDUCTION (the Melee ultimate's groundwork, A7, 2026-12-15): one per server, in memory; bound
                // from melee.yml at enable, opened by nothing yet.
                new io.github.butterflysmp.rpg.core.combat.DamageReductions(),
                // EVERY DURABLE ITEM'S MAXIMUM BY ITS RARITY (Ben, 2026-12-19): content/durability.yml, loaded once at enable.
                durability,
                // WHAT REPAIRS WHAT IN THE ANVIL (Ben, 2026-12-19: "The item's own material"): content/repair.yml, loaded once
                // at enable; read by the anvil screen.
                repairs,
                // WHICH PURIFY HEAL CHAIN IS CURRENT ON EACH BODY (Update 6, 2026-12-20): a chain outlives its cast, and a second
                // Purify must find the first to restart it, so one per server, on the orb's pattern.
                new io.github.butterflysmp.rpg.core.ability.effect.Purification.Regimens(),
                // EVERY CASTER'S LIVE RING (Inferno, the seat's I9, 2026-12-22): a ring outlives its cast, so one per server,
                // on the pulse runs' pattern and apart from them.
                new io.github.butterflysmp.rpg.core.combat.OrbitRuns(),
                // THE RING'S TIMER BAR (I8): Solar Divergence's boss-bar sink, a second instance, drawn through no window.
                new io.github.butterflysmp.rpg.paper.ultimate.UltimateWindowService.BossBarSink(elements),
                // WHO IS WHOSE FRIEND (Friends piece 2, 2026-12-21): bound over the friend service's live book at enable;
                // nobody is anybody's friend until then. Asked by the harm side only.
                new io.github.butterflysmp.rpg.core.friend.Friendship.Late(),
                // Gunslinger (2026-12-24): who has it on; the draws and the crossbow's cooldown ask it (a lambda: no server in a test)
                new io.github.butterflysmp.rpg.core.ability.RapidFires(() -> org.bukkit.Bukkit.getCurrentTick()));
    }

    /**
     * The {@code DOTTICK} trace (the seat's S3 ruling): one log line per DoT tick, from both stores,
     * while {@code /rpg mobtrace} is on. The switch is read, not copied ({@code mobTrace}, as PLAYERHIT).
     * The tick time is the server's ({@code Bukkit.getCurrentTick}), read on the victim's thread.
     */
    static DotTrace dotTrace(Logger log, BooleanSupplier mobTrace) {
        return new DotTrace() {
            @Override public void tick(DotTick tick) {
                if (mobTrace.getAsBoolean()) log.info(tick.line(Bukkit.getCurrentTick()));
            }

            /**
             * THE BURN POOL'S {@code BURN add} LINE (R13, 2026-12-20). The applier is written as an online player's name
             * (CC'S CALL: {@code Bukkit.getPlayer(UUID)} is the server's player map, a read with no world in it), else
             * the uuid (a mob or a summon's credit), else {@code -}.
             */
            @Override public void add(BurnAdd add) {
                if (!mobTrace.getAsBoolean()) return;
                String name = null;
                if (add.applier() != null) {
                    org.bukkit.entity.Player p = Bukkit.getPlayer(add.applier());
                    name = p != null ? p.getName() : add.applier().toString();
                }
                log.info(add.line(name, Bukkit.getCurrentTick()));
            }
        };
    }

    /**
     * The {@code SCORCH doused / refused} and {@code IGNITE refused} trace (the seat's Y7 and E1, 2026-11-27): one log
     * line each while {@code /rpg mobtrace} is on, the switch read rather than copied, the tick the server's, as
     * {@link #dotTrace}.
     */
    static DouseTrace douseTrace(Logger log, BooleanSupplier mobTrace) {
        return line -> {
            if (mobTrace.getAsBoolean()) log.info(line.format(Bukkit.getCurrentTick()));
        };
    }

    /**
     * The content id of the loaded status of {@code kind} -- {@code withering} for {@code kind: wither}
     * -- so {@code DOTTICK} names the id the gate rows quote. {@code fallback} (the kind's name) when no
     * registry is given (a unit test) or none of that kind loaded, in which case nothing can apply it
     * anyway. More than one of a kind: their ids joined with {@code |}, rather than one picked silently.
     */
    static String statusIdOf(StatusRegistry statuses, Class<? extends StatusDefinition> kind,
                             String fallback) {
        if (statuses == null) return fallback;
        java.util.List<String> ids = statuses.all().stream().filter(kind::isInstance)
                .map(StatusDefinition::id).sorted().toList();
        return ids.isEmpty() ? fallback : String.join("|", ids);
    }

    /**
     * Report a content mistake once, however many times it is hit. Areas pulse from
     * region threads and hit every combatant in radius, so the set is concurrent.
     */
    public void warnOnce(String message) {
        if (warned.add(message)) log.warning(message);
    }

    /**
     * A SUMMON BODY THAT CANNOT BE HURT (the Voidren set's V5; the seat's amendment 1, A1, 2026-12-19): its store record's
     * flag, never an id. The ONE predicate a mob's area act asks where it builds its victims (MobBlaster's blast and its
     * drag, MobPouncer's landing), so such a body is no victim of any of them: no damage call, no velocity, no safe-landing
     * arm, no line naming it struck. A weapon's summon reads false, so it is a victim exactly as before; the sides table
     * ({@code MobHostility}) is untouched.
     */
    public boolean unhurtable(org.bukkit.entity.Entity e) {
        return e != null && io.github.butterflysmp.rpg.core.summon.SetSummon.refusesHurt(summons.of(e.getUniqueId()));
    }
}
