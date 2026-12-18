package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.mob.MobElementResolver;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.health.MobNameplateManager;
import io.github.butterflysmp.rpg.paper.mining.MiningService;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * {@code /rpg selftest}'s state: the loaded scenarios, and at most ONE run.
 *
 * <p>Built in {@code RpgPlugin.onEnable}, which logs {@link #enableLine()} -- the boot's witness that the dev marker
 * reached the JVM and how many scenarios the jar carries.
 */
public final class SelfTestService {

    private final AdapterContext adapters;
    private final ProfileService profiles;
    private final ResourcePool resources;
    private final MobNameplateManager nameplates;
    private final MiningService mining;
    private final Logger log;
    private final String build;
    private final boolean devServer;
    private final ScenarioLoader.Loaded loaded;
    private final MobElementResolver mobElements;
    /** The Knell's beam, for the BEAM step (dragon-mobs step R5). */
    private final io.github.butterflysmp.rpg.paper.health.MobBeamer beams;
    private final io.github.butterflysmp.rpg.paper.health.MobShooter shots;
    /** The Skreel pair, for the POUNCE and PROBE_PAIR steps (dragon-mobs step R8). */
    private final io.github.butterflysmp.rpg.paper.health.MobPouncer pounces;
    /** The Phage's own fuse, for the DETONATE, PROBE_FUSE and AWAIT_FUSE steps (the void implosion's Part C). */
    private final io.github.butterflysmp.rpg.paper.health.PhageFuser fuser;
    /** The fire-cadence counters: the USE step's synthetic press runs inside {@code excluding} (2026-11-22, PR 1). */
    private final io.github.butterflysmp.rpg.core.combat.FireCadence fireCadence;
    /** The Knell's teleport, for the TELEPORT_DRAW step (dragon-mobs step R6). */
    private final io.github.butterflysmp.rpg.paper.health.MobTeleporter teleports;
    private final Spawner spawner;
    private SelfTestRun active;

    /** P10: the plugin whose chunk tickets the pad takes (RpgPlugin's), behind {@link #padChunks}. */
    private final org.bukkit.plugin.Plugin plugin;

    /** P10(c): who holds the pad, a run or the pad command; never both, never either twice. */
    private final SelfTestOccupancy occupancy = new SelfTestOccupancy();

    /** The pad command's own tickets while it is in flight, so a server stop releases them too; null otherwise. */
    private SelfTestPadTickets padCommandTickets;

    /** P10(f): the seam's Bukkit half for {@code world}, with the plugin handle. */
    SelfTestPadTickets.Chunks padChunks(org.bukkit.World world) {
        return new BukkitPadChunks(world, plugin);
    }
    /** F9b: names a fight dragon's attack behind a HURT; bound late, by the plugin, to the fights. None until then. */
    private java.util.function.BiFunction<java.util.UUID, java.util.UUID, String> attackNames = (victim, dealer) -> null;

    private io.github.butterflysmp.rpg.paper.health.VoidHits voidHits = new io.github.butterflysmp.rpg.paper.health.VoidHits();

    /** Binds the marks the void handler makes, so a HURT from a void tick reads {@code cause=void} (PLAN-world-damage.md). */
    public void bindVoidHits(io.github.butterflysmp.rpg.paper.health.VoidHits hits) {
        this.voidHits = java.util.Objects.requireNonNull(hits);
    }

    /** The cause the HURT line names: {@code void} for a void tick priced within two ticks, else null. */
    String hurtCauseFor(java.util.UUID victim) {
        return voidHits.take(victim, org.bukkit.Bukkit.getCurrentTick()) ? "void" : null;
    }

    /** Binds the lookup the HURT line names a dragon's attack by ({@code FightFixtures.attackNameFor}). */
    /**
     * RELOAD's route, bound late by {@code RpgPlugin} once {@code WeaponLeftClickListener} exists: the shipped left-click
     * handler's own method. Unbound, a RELOAD logs that it drove nothing, never a silent no-op.
     */
    private java.util.function.Consumer<org.bukkit.entity.Player> leftClick =
            p -> log("SELFTEST RELOAD UNBOUND -- the left-click handler was never bound; nothing was driven");

    private io.github.butterflysmp.rpg.core.combat.CooldownTracker cooldowns;

    /**
     * CLEAR_STATE's route (the seat's rule 2, 2026-11-23): the plugin's one {@code CooldownTracker}, the one every press
     * reads, so a row's clear reaches every cooldown he has (his quit cleared them too until 2026-12-17). Bound once by RpgPlugin; a CLEAR_STATE before it SKIPS its row.
     */
    public void bindCooldowns(io.github.butterflysmp.rpg.core.combat.CooldownTracker tracker) {
        this.cooldowns = java.util.Objects.requireNonNull(tracker);
    }

    io.github.butterflysmp.rpg.core.combat.CooldownTracker cooldowns() { return cooldowns; }

    public void bindLeftClick(java.util.function.Consumer<org.bukkit.entity.Player> handler) {
        this.leftClick = java.util.Objects.requireNonNull(handler);
    }

    /**
     * THE DRAW DRIVER'S ROUTE (the Ranger rework's N6, 2026-12-05): the method {@code PlayerStopUsingItemEvent}'s
     * handler calls once it has read the ticks ({@code RpgListeners.releaseBow}), so a driven release and a real one are
     * the same code past that point. Bound once by RpgPlugin; unbound, a RELEASE says so and drives nothing.
     */
    public interface BowRelease {
        void release(org.bukkit.entity.Player player, org.bukkit.inventory.ItemStack released, int ticksHeldFor);
    }

    private BowRelease release =
            (p, item, ticks) -> log("SELFTEST RELEASE UNBOUND -- the release handler was never bound; nothing was driven");

    public void bindRelease(BowRelease handler) {
        this.release = java.util.Objects.requireNonNull(handler);
    }

    BowRelease release() { return release; }

    public void bindAttackNames(java.util.function.BiFunction<java.util.UUID, java.util.UUID, String> lookup) {
        this.attackNames = java.util.Objects.requireNonNull(lookup);
    }

    /** The attack behind a HURT on {@code victim} from {@code dealer}, or null when it was no fight dragon's. */
    String attackNameFor(java.util.UUID victim, java.util.UUID dealer) {
        return attackNames.apply(victim, dealer);
    }

    /**
     * {@code /rpg spawn}'s own path with a pre-spawn hook, for the SPAWN step (GATE-dragon-fix.md, C2). RpgPlugin binds
     * it to {@code RpgCommand.spawnFor}, so the step spawns exactly what the command spawns. Empty when refused.
     */
    @FunctionalInterface
    public interface Spawner {
        Optional<org.bukkit.entity.LivingEntity> spawn(Player player, String mob, Integer stage, Integer gearScore,
                                                     java.util.function.Consumer<? super org.bukkit.entity.LivingEntity> preAdd);
    }

    public SelfTestService(AdapterContext adapters, ProfileService profiles, ResourcePool resources,
                           MobNameplateManager nameplates, MiningService mining, Logger log, String build, boolean devServer,
                           ScenarioLoader.Loaded loaded, MobElementResolver mobElements, Spawner spawner,
                           io.github.butterflysmp.rpg.paper.health.MobBeamer beams,
                           io.github.butterflysmp.rpg.paper.health.MobTeleporter teleports,
                           io.github.butterflysmp.rpg.paper.health.MobShooter shots,
                           io.github.butterflysmp.rpg.paper.health.MobPouncer pounces,
                           io.github.butterflysmp.rpg.paper.health.PhageFuser fuser,
                           io.github.butterflysmp.rpg.core.combat.FireCadence fireCadence,
                           org.bukkit.plugin.Plugin plugin) {
        this.plugin = java.util.Objects.requireNonNull(plugin, "plugin");
        this.fireCadence = java.util.Objects.requireNonNull(fireCadence, "fireCadence");
        this.fuser = fuser;
        this.pounces = pounces;
        this.shots = shots;
        // A tagged Phalanx's shot is tagged by identity at its fire (step R7a), as a split child is at its birth.
        shots.addListener(this::adoptShot);
        this.teleports = teleports;
        this.beams = beams;
        this.spawner = spawner;
        this.adapters = adapters;
        this.profiles = profiles;
        this.resources = resources;
        this.nameplates = nameplates;
        this.mining = mining;
        this.log = log;
        this.build = build;
        this.devServer = devServer;
        this.loaded = loaded;
        this.mobElements = mobElements;
    }

    /** One line at boot. GATE-selftest.md's R0d reads it. Refusals follow it, one WARN each. */
    public String enableLine() {
        return "Selftest: " + (devServer ? "dev server" : "NOT a dev server (-D" + SelfTestGuard.DEV_PROPERTY
                + "=true absent); /rpg selftest refuses") + ", " + loaded.rows() + " scenarios across "
                + loaded.gates().size() + " gates " + loaded.gates().keySet();
    }

    public List<String> refusals() {
        return loaded.refusals();
    }

    public Map<String, List<Scenario>> gates() {
        return loaded.gates();
    }

    /** Start {@code all}, one gate, or one row of one gate. Returns the reply. */
    public String start(Player player, String gate, String row) {
        Optional<String> refusal = SelfTestGuard.refusal(devServer,
                player.getWorld().equals(Bukkit.getWorlds().getFirst()), Bukkit.getOnlinePlayers().size(),
                player.getGameMode().name());
        if (refusal.isPresent()) return refusal.get();
        String busy = occupancy.refuseRun();   // a run already, or the pad command in flight (P10(c))
        if (busy != null) return busy;

        List<Scenario> queue = new ArrayList<>();
        if (SelfTestGateList.isList(gate)) {
            // ONE COMMAND, SEVERAL GATES (the seat's G1-G6, 2026-11-24): refused before anything starts, else one run.
            String noRow = row == null ? null : SelfTestGateList.rowRefusal(gate);
            if (noRow != null) return noRow;
            // A list item may name ROWS of its gate by reference, gate.ROW[.ROW] (the seat's brief of 2026-11-25).
            SelfTestGateList.Parsed parsed = SelfTestGateList.parse(gate, loaded.gates());
            if (parsed.refusal() != null) return parsed.refusal();
            queue.addAll(SelfTestGateList.queue(parsed, loaded.gates()));
        } else if (gate.equals("all")) {
            loaded.gates().values().forEach(queue::addAll);
        } else {
            List<Scenario> scenarios = loaded.gates().get(gate);
            if (scenarios == null) return "No selftest gate '" + gate + "'. Gates: " + loaded.gates().keySet();
            if (row != null) {
                // ANY LETTER CASE (the seat's brief, 2026-11-23): Ben's "vb3r2" started no run. From here on the
                // row is spelled as the gate spells it, so the START line and the reply name the real row.
                Optional<String> matched = matchRow(scenarios, row);
                if (matched.isEmpty()) return noRow(row, gate);
                row = matched.get();
            }
            queue.addAll(queueFor(scenarios, row));
        }
        // THE SEAT'S V7 (e), 2026-11-27: a gate that predates the pad would run on his ground. Refused HERE, before the run
        // is built: nothing of the command runs and no snapshot is taken (the snapshot is the run's start()).
        String unpadded = SelfTestGateList.padRefusal(queue);
        if (unpadded != null) return unpadded;
        active = new SelfTestRun(this, player, queue);
        occupancy.runStarted();
        active.start(gate + (row == null ? "" : " " + row));
        return "Selftest started: " + gate + (row == null ? "" : " " + row)
                + ". The log carries every reading; this prints none. /rpg selftest stop ends it and restores.";
    }

    /**
     * The row he typed, as the gate spells it, matched IGNORING CASE; empty when no row matches. An exact spelling wins
     * first, so a gate holding two rows that differ only in case (none ships one: {@code SelfTestRowMatchTest}) still
     * reaches each by its own spelling, and a spelling matching neither exactly refuses rather than picking one.
     */
    static Optional<String> matchRow(List<Scenario> scenarios, String typed) {
        for (Scenario s : scenarios) if (s.row().equals(typed)) return Optional.of(s.row());
        List<String> folded = scenarios.stream().map(Scenario::row).filter(r -> r.equalsIgnoreCase(typed)).toList();
        return folded.size() == 1 ? Optional.of(folded.getFirst()) : Optional.empty();
    }

    /** One gate's queue: every scenario when {@code row} is null, else its setup and that row (spelled exactly). */
    static List<Scenario> queueFor(List<Scenario> scenarios, String row) {
        List<Scenario> queue = new ArrayList<>();
        for (Scenario s : scenarios) {
            // A single row still runs its gate's setup first: the row was written against that setup.
            if (row == null || s.row().equals(row) || s.row().equals(Scenario.SETUP)) queue.add(s);
        }
        return queue;
    }

    /** What he is told when no row matches: what he typed, unchanged, and the gate. */
    static String noRow(String typed, String gate) {
        return "No row '" + typed + "' in selftest gate '" + gate + "'.";
    }

    /**
     * Is a selftest run in progress? The {@code active} run is set by {@code start} and cleared by {@link #ended} (every
     * end: the stop, a quit, a disable, the queue's end). The timed save asks it (the seat's S6, 2026-12-11), on the
     * server thread, which is where {@code active} is written.
     */
    public boolean running() {
        return active != null;
    }

    public String stop(Player player) {
        if (active == null) return "No selftest is running.";
        active.end("STOPPED by /rpg selftest stop");
        return "Selftest stopped; everything it changed is restored (the log says what).";
    }

    /**
     * From {@code RpgPlugin.onDisable}, FIRST (GATE-dragon-knell-4.md): a server stop during a run. The quit event comes
     * after the plugin is disabled, so it cannot do this; the run restores here, synchronously, before the server
     * saves players and chunks.
     */
    public void onDisable() {
        if (active != null) active.endAtDisable();
        // P10(b): a pad command still in flight at a server stop releases its tickets here, before the server saves.
        if (padCommandTickets != null) {
            log.info(SelfTestPadTickets.releasedLine(padCommandTickets.release(), "disable"));
            padCommandTickets = null;
            occupancy.padEnded();
        }
    }

    /** From {@code RpgListeners.onQuit}, FIRST: the restore must write while the inventory can still be written. */
    public void onQuit(Player player) {
        if (active != null && active.player().getUniqueId().equals(player.getUniqueId())) {
            active.endAtQuit();   // a synchronous return, so he is never saved on the pad (P6)
        }
    }

    /**
     * {@code /rpg selftest pad build}: the dev command that builds or repairs the pad by hand (the seat's P4). Behind the
     * dev marker and the dev world, as the run is; refused while a run is going. The result arrives after the chunks load.
     */
    public String padBuild(Player player) {
        return pad(player, true);
    }

    /** {@code /rpg selftest pad remove}: every floor and rim cell back to air (P4). */
    public String padRemove(Player player) {
        return pad(player, false);
    }

    private String pad(Player player, boolean build) {
        if (!devServer) return "Refusing: not a dev server (-D" + SelfTestGuard.DEV_PROPERTY + "=true is set only by dev-server.sh).";
        org.bukkit.World dev = Bukkit.getWorlds().getFirst();
        String busy = occupancy.refusePad();   // a run holds the pad, or another pad command is in flight (P10(c))
        if (busy != null) return busy;
        occupancy.padStarted();
        // P10(b): the command takes its own tickets for its own duration and releases them when it reports, on the
        // thread that completed it (the region's), before any hop to him: his leaving cannot strand a ticket.
        SelfTestPadTickets tickets = SelfTestPad.tickets(dev, padChunks(dev));
        padCommandTickets = tickets;
        var future = build ? SelfTestPad.ensure(dev, adapters.scheduler(), tickets)
                : SelfTestPad.remove(dev, adapters.scheduler(), tickets);
        future.whenComplete((r, err) -> {
            boolean ok = err == null && r.ok();
            String text = err != null ? "PAD fail " + err : ok ? r.line() : "PAD fail " + r.why()
                    + (r.line() == null ? "" : " (" + r.line() + ")");
            if (r != null && r.ticketsLine() != null) log.info(r.ticketsLine());
            log.info(text);
            if (padCommandTickets == tickets) {   // not already released by a server stop
                log.info(SelfTestPadTickets.releasedLine(tickets.release(), ok ? "end" : "abort"));
                padCommandTickets = null;
                occupancy.padEnded();
            }
            adapters.scheduler().onEntity(player, () -> player.sendMessage(net.kyori.adventure.text.Component.text(text,
                    ok ? net.kyori.adventure.text.format.NamedTextColor.GREEN : net.kyori.adventure.text.format.NamedTextColor.RED)));
        });
        return (build ? "Building" : "Removing") + " the selftest pad in " + dev.getName() + "; the result follows.";
    }

    /**
     * The player's chat line, from {@code RpgListeners.onSelfTestChat} on the ASYNC chat thread (GATE-dragon-fix.md,
     * C6). Nothing is read or touched here but the hand-off: the run is reached on the player's own scheduler, where it
     * lives, and ignores the line unless a question is waiting.
     */
    public void onChat(Player player, String line) {
        adapters.scheduler().onEntity(player, () -> {
            SelfTestRun run = active;
            if (run != null && run.player().getUniqueId().equals(player.getUniqueId())) run.answer(line);
        });
    }

    /**
     * A DAMAGE change on a player (dragon-mobs step R3), from {@link SelfTestDamageTap}: the running row's HURT line,
     * when the player is the run's. Called on the player's own thread, inside the hit.
     */
    /** Stops a running fight fixture and says what it did, or returns null when none ran (GATE-fight-ring.md). */
    private volatile java.util.function.Supplier<String> fightStop = () -> null;

    /**
     * Bound late, like the damage tap: the fight fixture is built after this service. Every run's end calls it, so a
     * row that aborted with a fixture running cannot leave lightning striking the player.
     */
    public void bindFightStop(java.util.function.Supplier<String> stop) {
        this.fightStop = stop;
    }

    /** The run's end: stop a fixture a row left running; null when none was. */
    String stopFight() {
        return fightStop.get();
    }

    /** Whether the dev command's fight runs, for AWAIT_FIGHT (GATE-fight-site.md). Bound late, like the stop. */
    private volatile java.util.function.BooleanSupplier fightRunning = () -> false;

    public void bindFightRunning(java.util.function.BooleanSupplier running) {
        this.fightRunning = running;
    }

    boolean fightRunning() {
        return fightRunning.getAsBoolean();
    }

    void onPlayerHurt(io.github.butterflysmp.rpg.core.combat.stat.HealthChange change) {
        SelfTestRun run = active;
        if (run != null) run.hurt(change);
    }

    void onPlayerHealed(io.github.butterflysmp.rpg.core.combat.stat.HealthChange change) {
        SelfTestRun run = active;
        if (run != null) run.healed(change);
    }

    void ended(SelfTestRun run) {
        if (active == run) {
            active = null;
            occupancy.runEnded();
        }
    }

    // --- what a run reads ------------------------------------------------------------------------------------------

    void log(String line) { log.info(line); }
    String build() { return build; }
    Keys keys() { return adapters.keys(); }
    /** Every task core scheduled at a point, so the row-start clean can end it there (step R7b, C2). */
    io.github.butterflysmp.rpg.paper.adapter.PendingWork work() { return adapters.work(); }
    io.github.butterflysmp.rpg.paper.adapter.DragTrace dragTrace() { return adapters.dragTrace(); }

    /**
     * A split child of a mob the instrument tagged takes its parent's tags, inside the child's pre-spawn consumer, so
     * it is never in the world untagged (PLAN-dragon-mobs.md step R2; {@link SelfTestSnapshot#tagsForSplitChild}).
     * Called by the split for every child; a no-op for a parent the instrument never tagged. From step R3 a FROZEN
     * parent's child is also born frozen ({@link SelfTestSnapshot#freezeSplitChild}), and each adopted child logs
     * {@code CHILD parent=<uuid> child=<uuid> frozen=<true|false>}, so a gate can read which it was.
     */
    public void adoptSplitChild(org.bukkit.entity.LivingEntity parent, org.bukkit.entity.LivingEntity child) {
        java.util.Set<String> tags = SelfTestSnapshot.tagsForSplitChild(parent.getScoreboardTags());
        if (tags.isEmpty()) return;   // a mob the instrument never tagged: production, untouched
        for (String tag : tags) child.addScoreboardTag(tag);
        // Step R3: a frozen parent's child is born frozen, here, before its first tick (SelfTestSnapshot's javadoc).
        if (SelfTestSnapshot.freezeSplitChild(parent.getScoreboardTags(), parent.hasAI())) child.setAI(false);
        // READ BACK from the child, not the rule's answer, so the line witnesses the freeze landing.
        String line = "CHILD parent=" + parent.getUniqueId() + " child=" + child.getUniqueId()
                + " frozen=" + !child.hasAI();
        SelfTestRun run = active;
        if (run != null) run.log(line);
        else log(line);
    }

    /**
     * A Phalanx's shot was fired (step R7a): if the instrument tagged the Phalanx, the shot takes
     * {@link SelfTestSnapshot#tagsForShot}, and one line names it, so a row reads which carrier is its shot.
     */
    /** One of the player's own swings, attacks or interacts (step R7a): to the active run, which logs it only while a row watches. */
    public void watchSwing(org.bukkit.entity.Player p, String kind) {
        SelfTestRun run = active;
        if (run != null && run.player().equals(p)) run.watchSwing(kind);
    }

    public void adoptShot(org.bukkit.entity.Mob owner, org.bukkit.entity.LivingEntity carrier) {
        java.util.Set<String> tags = SelfTestSnapshot.tagsForShot(owner.getScoreboardTags());
        if (tags.isEmpty()) return;
        for (String tag : tags) carrier.addScoreboardTag(tag);
        String line = "SHOTTAG owner=" + owner.getUniqueId() + " shot=" + carrier.getUniqueId() + " tags="
                + new java.util.TreeSet<>(carrier.getScoreboardTags());
        SelfTestRun run = active;
        if (run != null) run.log(line);
        else log(line);
    }

    /** "The element of this creature", for PROBE_BODY (PLAN-dragon-mobs.md step R1). */
    MobElementResolver mobElements() { return mobElements; }
    io.github.butterflysmp.rpg.paper.health.MobBeamer beams() { return beams; }
    io.github.butterflysmp.rpg.paper.health.MobTeleporter teleports() { return teleports; }
    io.github.butterflysmp.rpg.paper.health.MobShooter shots() { return shots; }
    io.github.butterflysmp.rpg.paper.health.MobPouncer pounces() { return pounces; }
    io.github.butterflysmp.rpg.paper.health.PhageFuser fuser() { return fuser; }
    io.github.butterflysmp.rpg.core.combat.FireCadence fireCadence() { return fireCadence; }
    java.util.function.Consumer<org.bukkit.entity.Player> leftClick() { return leftClick; }
    /** The adapters, for the run's end (the Nexus mirror's redraw after the restore, 2026-11-22). */
    AdapterContext adapters() { return adapters; }
    Spawner spawner() { return spawner; }
    Scheduler scheduler() { return adapters.scheduler(); }
    CombatantStats stats() { return adapters.stats(); }
    ProfileService profiles() { return profiles; }
    ResourcePool resources() { return resources; }
    /** S5 (2026-11-28): the souls service, bound in onEnable right after this service is built. */
    java.util.Optional<io.github.butterflysmp.rpg.paper.souls.SoulsService> souls() { return java.util.Optional.ofNullable(souls); }

    private volatile io.github.butterflysmp.rpg.paper.souls.SoulsService souls;

    /** S5 (2026-11-28): the run's snapshot captures and restores his souls through it. */
    public void bindSouls(io.github.butterflysmp.rpg.paper.souls.SoulsService souls) { this.souls = souls; }

    private volatile io.github.butterflysmp.rpg.paper.health.HealthArrivals arrivals;

    /** H6 (2026-12-03): a run HOLDS his saved health at its start's value until its restore writes the store back. */
    public void bindArrivals(io.github.butterflysmp.rpg.paper.health.HealthArrivals arrivals) { this.arrivals = arrivals; }

    java.util.Optional<io.github.butterflysmp.rpg.paper.health.HealthArrivals> arrivals() {
        return java.util.Optional.ofNullable(arrivals);
    }

    private volatile java.util.function.Function<java.util.UUID, java.util.Optional<java.util.List<io.github.butterflysmp.rpg.core.hud.Sidebar.Line>>> sidebar = id -> java.util.Optional.empty();
    private volatile java.util.function.Function<java.util.UUID, String> leaveParty = id -> "none";

    /** GATE-parties (2026-12-02): PROBE_SIDEBAR reads what his sidebar was last sent through it. */
    public void bindSidebar(java.util.function.Function<java.util.UUID, java.util.Optional<java.util.List<io.github.butterflysmp.rpg.core.hud.Sidebar.Line>>> lastSent) { this.sidebar = lastSent; }

    /** GATE-parties: the run's restore takes him out of a party a row left him in: "left", or "none". */
    public void bindLeaveParty(java.util.function.Function<java.util.UUID, String> leave) { this.leaveParty = leave; }

    java.util.function.Function<java.util.UUID, java.util.Optional<java.util.List<io.github.butterflysmp.rpg.core.hud.Sidebar.Line>>> sidebar() { return sidebar; }

    String leaveParty(java.util.UUID id) { return leaveParty.apply(id); }

    private volatile java.util.function.Function<java.util.UUID, String> clearWaypoints = id -> "none";

    /** GATE-pylons (2026-12-03): the run's restore ends his channel and removes his pylon and any Rift he owns. */
    public void bindClearWaypoints(java.util.function.Function<java.util.UUID, String> clear) { this.clearWaypoints = clear; }

    String clearWaypoints(java.util.UUID id) { return clearWaypoints.apply(id); }
    MobNameplateManager nameplates() { return nameplates; }
    MiningService mining() { return mining; }
}
