package io.github.butterflysmp.rpg.paper.fight;

import io.github.butterflysmp.rpg.core.mob.MobRegistry;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.content.FightContent;
import io.github.butterflysmp.rpg.paper.health.MobPouncer;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.storage.FightReturn;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * THE FIGHTS THE PLUGIN HOLDS, AND THE DEV COMMAND'S ONE (the F8 brief, section 3; step F8b's arena). Dev only, like
 * {@code /rpg selftest}: its command refuses off a dev server.
 *
 * <p>Each fight is a {@link FightInstance} at a {@link FightSite}, held here BY IDENTITY:
 * <ul>
 *   <li>a death is offered to every fight;</li>
 *   <li>plugin disable ends every fight;</li>
 *   <li>a fight that ends by any route removes itself.</li>
 * </ul>
 * So two fights at once are possible in the code. The dev command drives ONE: {@code start} begins one at an
 * {@link OrdinaryWorldSite}; {@code enter} begins one in its OWN WORLD at an {@link ArenaSite}, or joins the arena fight
 * that runs.
 *
 * <p><b>The arena's people</b> (the brief's section 4 c to e):
 * <ul>
 *   <li>Entering saves his RETURN LOCATION in his profile, through {@code PlayerRepository} (C5).</li>
 *   <li>Leaving, death and every ending send him back there and clear it. A death sends him back by setting his
 *       respawn there; he is out of the fight.</li>
 *   <li>A quit puts him out and keeps the return, so his next login sends him back
 *       ({@link #onJoinSettled}).</li>
 *   <li>Every ending returns everyone inside, then unloads the world and deletes its folder ({@link FightWorlds}).</li>
 * </ul>
 */
public final class FightFixtures {

    /** The fight file the fixture runs: {@code content/fights/dragon.yml}. */
    public static final String FIGHT_ID = "dragon";

    private final AdapterContext adapters;
    private final Supplier<Optional<FightContent>> fight;
    private final Supplier<MobRegistry> mobs;
    private final ProfileService profiles;
    private final FightWorlds worlds;
    /** Update 7 (the seat's R1, 2026-12-21): handed to each fight's waves, which give Skreel pairs their hunt target. */
    private final MobPouncer pouncer;

    /** Every fight running, by its id, in the order started. */
    private final Map<UUID, FightInstance> fights = new LinkedHashMap<>();

    /** The arena fights among them, by the same id: their site, world and folder. */
    private final Map<UUID, ArenaFight> arenas = new LinkedHashMap<>();

    /** The fight the dev command drives, or null. */
    private FightInstance current;

    /** One arena fight: its instance, its site (who is inside), its world, and the folder to delete at the end. */
    private record ArenaFight(FightInstance fight, ArenaSite site, World world, Path folder) {}

    /** {@code fight} and {@code mobs} are read at each start, so a content reload is picked up by the next fight. */
    public FightFixtures(AdapterContext adapters, Supplier<Optional<FightContent>> fight, Supplier<MobRegistry> mobs,
                         ProfileService profiles, FightWorlds worlds,
                         java.nio.file.Path arenasDir, MobPouncer pouncer) {
        this.adapters = adapters;
        this.fight = fight;
        this.mobs = mobs;
        this.profiles = profiles;
        this.worlds = worlds;
        this.pouncer = pouncer;
        this.templates = new ArenaTemplates(arenasDir, adapters.log());
    }

    /** Item 2 (C3): the template-file arena source, and the export. */
    private final ArenaTemplates templates;

    // --- step F11: the reward's held items ----------------------------------------------------------------------------

    /** A reward that did not fit when the dragon died: the minted item, and what it is (for his line). */
    private record HeldReward(org.bukkit.inventory.ItemStack item,
                              io.github.butterflysmp.rpg.core.weapon.GearDefinition definition) {}

    /**
     * F11: REWARDS HELD FOR THEIR PLAYER, by his id, until his return hands them over ({@link #handOverHeld}). Held HERE,
     * not by the arena's site, because a player who quits inside is returned at his NEXT LOGIN, after the arena is gone.
     * IN MEMORY ONLY: nothing is written to saved player data (that needs Ben), so a server stop while a held reward's
     * player is OFFLINE loses it. Online players at a stop are handed theirs by {@link #endArena}'s disable branch.
     */
    private final Map<UUID, java.util.List<HeldReward>> heldRewards = new LinkedHashMap<>();

    /** F11: the reward's rolled id to its gear ({@code /rpg give}'s lookup); bound by the plugin. */
    private java.util.function.Function<String, Optional<? extends io.github.butterflysmp.rpg.core.weapon.GearDefinition>>
            rewardGear = id -> Optional.empty();

    /** F11: binds the reward's gear lookup (the plugin's {@code gearDefinition}). */
    public void bindRewardGear(
            java.util.function.Function<String, Optional<? extends io.github.butterflysmp.rpg.core.weapon.GearDefinition>> gear) {
        this.rewardGear = gear;
    }

    /**
     * F11: HIS HELD REWARDS, HANDED OVER WHERE HE ARRIVES, by {@code MenuSafety.give} (inventory, else at his feet in the
     * world he is in). AMENDMENT 1, D1 (the seat, 2026-12-18): THEY ARE HANDED OVER AT THE FIRST MOMENT HE IS ONLINE AND
     * NOT IN A FIGHT WORLD, WHATEVER BROUGHT HIM THERE. The decision is core's ({@code FightRewards.handOver}); the
     * triggers are a return's teleport completing ({@link #returnPlayer}), his join settling ({@link #onJoinSettled},
     * every join), his arrival in another world ({@link #onWorldChange}, every world change) and his respawn
     * ({@link #onPlayerRespawn}). While he is offline or in a fight world they stay held and a {@code reward-kept} line says
     * why; the next of those triggers hands them over. Each trigger is a no-op when he holds nothing: one map lookup.
     * D3: item by item ({@code FightRewards.handOverEach}): an item leaves the list only once it has been given, and a
     * throw leaves the remainder held and logs one warning.
     */
    private void handOverHeld(Player p, String why) {
        java.util.List<HeldReward> list = heldRewards.get(p.getUniqueId());
        if (list == null || list.isEmpty()) return;
        io.github.butterflysmp.rpg.core.fight.FightRewards.HandOver now =
                io.github.butterflysmp.rpg.core.fight.FightRewards.handOver(p.isOnline(),
                        FightWorlds.isFightWorld(p.getWorld()));
        if (now.keeps()) {
            for (HeldReward h : list) {
                adapters.log().info(io.github.butterflysmp.rpg.core.fight.FightRewards.keptLine(p.getName(),
                        h.definition().id(), why, p.getWorld().getName(), now.reason()));
            }
            return;
        }
        boolean[] fits = new boolean[1];
        try {
            io.github.butterflysmp.rpg.core.fight.FightRewards.handOverEach(list, h -> {
                fits[0] = io.github.butterflysmp.rpg.paper.menu.MenuSafety.fits(p, h.item());
                io.github.butterflysmp.rpg.paper.menu.MenuSafety.give(p, h.item());
            }, h -> {
                p.sendMessage(FightInstance.rewardName("The dragon's reward, held for you: ", h.definition()));
                adapters.log().info(io.github.butterflysmp.rpg.core.fight.FightRewards.handedLine(p.getName(),
                        h.definition().id(), why, p.getWorld().getName(), fits[0]
                                ? io.github.butterflysmp.rpg.core.fight.FightRewards.Delivery.INVENTORY
                                : io.github.butterflysmp.rpg.core.fight.FightRewards.Delivery.FEET));
            });
        } catch (RuntimeException e) {
            adapters.log().warning("FIGHT reward-handover failed player=" + p.getName() + " why=" + why + " still_held="
                    + list.size() + " -- " + e);
        } finally {
            if (list.isEmpty()) heldRewards.remove(p.getUniqueId());
        }
    }

    /** How long one progress line holds the bar, ticks (the stats bar redraws every 10). */
    static final int REVIVE_BAR_HOLD_TICKS = 10;

    /** Whether the dev command's fight runs. */
    public boolean running() {
        return current != null && current.running();
    }

    /** How many fights are held right now. */
    public int count() {
        return fights.size();
    }

    /**
     * Starts the dev command's fight with C at the block position of {@code at} (the command's source location: the
     * caller's feet, or wherever {@code execute positioned} put it), ending the one it started before.
     */
    public String start(Player caller, Location at) {
        return start(caller, at, false);
    }

    /**
     * {@code start} or {@code start waves} (F10 part 3, part A): the ordinary-world fixture runs WITHOUT waves unless
     * its command asks for them (the frozen {@code GATE-fight-site} scenario starts it plain).
     */
    public String start(Player caller, Location at, boolean withWaves) {
        Optional<FightContent> content = fight.get();
        if (content.isEmpty()) return "No fight '" + FIGHT_ID + "' is loaded (see the startup log).";
        if (running()) current.stop("replaced by a new start");
        FightContent f = content.get();
        FightSite site = new OrdinaryWorldSite(at, f);
        FightInstance started = new FightInstance(adapters, f, mobs.get(), site, caller.getName(), false, withWaves,
                pouncer, this::forget);
        fights.put(started.id(), started);
        current = started;
        Location c = site.centre();
        return String.format(Locale.ROOT, "Fight fixture started at %.1f %.1f %.1f (ring %.0f about you).",
                c.getX(), c.getY(), c.getZ(), f.settings().borderRadiusBlocks());
    }

    // --- the arena (step F8b) ----------------------------------------------------------------------------------------

    /**
     * {@code enter} (dev only; SEAT PLACEHOLDER per Ben's "yes"): the caller joins the arena fight that runs, or a new
     * one begins in its own world with him in it. His return location is saved in his profile FIRST; if that cannot
     * be saved (his profile is not loaded) he is not taken in.
     */
    public String enter(Player p) {
        return enter(p, true);
    }

    /**
     * {@code enter} or {@code enter nodragon}. A NEW arena fight spawns the dragon unless {@code withDragon} is false
     * (step F9). {@code nodragon} exists so the F8b gate's arena rows, which predate the dragon, still read the fight
     * they were predicted against. Joining a fight that already runs ignores it.
     */
    public String enter(Player p, boolean withDragon) {
        // THE RIFT'S RULING (the seat's (b), 2026-12-03). READ, this class: with a Rift open and no instance yet, enter
        // would START an arena the Rift is not bound to, which the Rift's first traveller would then join through
        // runningArena(); with its instance running, enter would join it and spend none of its uses. Both collide.
        if (riftOpen.getAsBoolean()) return RIFT_OPEN;
        return enterPath(p, withDragon, NO_ONE);
    }

    /**
     * {@code enter waves} and {@code enter nodragon waves} (F10 part 3, part A, the seat's amendment A1, 2026-12-18): a
     * NEW arena fight runs its waves when {@code withWaves}. Plain {@code enter} and {@code enter nodragon} do NOT
     * ({@link #enter(Player, boolean)}): they are dev commands, and three frozen scenarios use plain {@code enter}.
     * Joining a fight that already runs ignores it.
     */
    public String enter(Player p, boolean withDragon, boolean withWaves) {
        if (riftOpen.getAsBoolean()) return RIFT_OPEN;
        return enterPath(p, withDragon, withWaves, NO_ONE);
    }

    /** The command's refusal while a Rift is open (the seat's ruling (b)); SEAT PLACEHOLDER wording. */
    static final String RIFT_OPEN = "A Rift is open: enter through it (Rifts and Pylons), or remove it with"
            + " /rpg fight rift remove.";

    /** What enter's path did, for the Rift's door: told exactly once, now or after the END world's check. */
    public sealed interface Entry {
        /** He is inside {@code instance}, whose way in is {@code at}. */
        record Entered(UUID instance, Location at) implements Entry {}

        /** He was not taken in, and {@code line} says why. */
        record Refused(String line) implements Entry {}
    }

    private static final java.util.function.Consumer<Entry> NO_ONE = e -> { };

    /** Whether a Rift exists; bound by the waypoints at enable (none until then). */
    private java.util.function.BooleanSupplier riftOpen = () -> false;

    /** Told with each fight's id when it ends by any route, before its arena's people are moved. */
    private java.util.function.Consumer<UUID> ended = id -> { };

    public void bindRiftOpen(java.util.function.BooleanSupplier open) {
        this.riftOpen = open;
    }

    public void bindEnded(java.util.function.Consumer<UUID> listener) {
        this.ended = listener;
    }

    /** The ruling's "one Rift at a time": an arena fight running, or a world being prepared for one. */
    public boolean arenaBusy() {
        return runningArena() != null || preparing != null;
    }

    /** Whether the fight file is loaded (a Rift into a fight that cannot start is refused at its opening). */
    public boolean loaded() {
        return fight.get().isPresent();
    }

    /**
     * THE RIFT'S DOOR (the seat's ruling (b)): {@code enter}'s own path, every line it says told to him as the command
     * tells them, and {@code done} told once with what came of it. The first traveller starts the instance (the END
     * world's 4-tick check included) and is its first entrant; every later one joins it. A refusal moves nobody.
     *
     * <p>A refusal AFTER this call returned (the END world's check) has nobody else to tell him; an arrival then is told by
     * finishEndStart, as the command's is. F10 part 3 (amendment A1, RULED): through a Rift with the dragon, the real way
     * in, the waves run by default.
     *
     * <p><b>{@code mayStart} (the seat's Eye brief, amendment 3, Q1).</b> Asked on the tick a new arena would start. When a
     * refusal arrives while it answers false, the door is QUIET: neither line is told, because the asker (the Eye's pull)
     * tells him R4's {@code RIFT_NOT_OPENED}, once. It is decided before {@code done} is told, on the same tick.
     */
    public void enterByRift(Player p, boolean withDragon, java.util.function.BooleanSupplier mayStart,
                            java.util.function.Consumer<Entry> done) {
        boolean[] pending = {true};
        boolean[] quiet = {false};
        String line = enterPath(p, withDragon, withDragon, mayStart, e -> {
            if (e instanceof Entry.Refused && !mayStart.getAsBoolean()) quiet[0] = true;
            if (!pending[0] && e instanceof Entry.Refused r && p.isOnline() && !quiet[0]) tell(p, r.line());
            done.accept(e);
        });
        pending[0] = false;
        if (!quiet[0]) tell(p, line);
    }

    private static void tell(Player p, String line) {
        p.sendMessage(net.kyori.adventure.text.Component.text(line, net.kyori.adventure.text.format.NamedTextColor.GRAY));
    }

    /**
     * {@code enter}'s path, unchanged, with {@code done} told of each final outcome. Returns the line to say now.
     * {@code withWaves} (F10 part 3) reaches a NEW fight only.
     *
     * <p>Amendment 3 (the seat's Eye brief, 2026-12-21), two new lines and nothing else. Q8: a DEAD player is refused after
     * the three existing refusals and before anything is created, reserved or scheduled (READ, paper-26.3.jar:
     * {@code CraftEntity.teleport0} moves no entity that is not alive, so he would count as entered and hold an empty arena
     * open). Q1: a NEW arena asks {@code mayStart} before its world is made; for an END world, {@code finishEndStart} asks
     * it again on the tick it starts.
     */
    private String enterPath(Player p, boolean withDragon, boolean withWaves,
                             java.util.function.BooleanSupplier mayStart, java.util.function.Consumer<Entry> done) {
        Optional<FightContent> content = fight.get();
        if (content.isEmpty()) return refused(done, "No fight '" + FIGHT_ID + "' is loaded (see the startup log).");
        if (FightWorlds.isFightWorld(p.getWorld())) return refused(done, "You are already in a fight world.");
        if (profiles.profile(p.getUniqueId()).isEmpty()) {
            return refused(done, "Your profile is not loaded yet, so your way back cannot be saved; try again in a moment.");
        }
        if (p.isDead()) return refusedDead(p, "enter", done);
        FightContent f = content.get();
        ArenaFight a = runningArena();
        if (a == null) {
            if (preparing != null) return refused(done, "The fight's world is being prepared; try again in a moment.");
            if (!mayStart.getAsBoolean()) return refusedHolderLost(p, "enter", done);
            World w = worlds.create(f.arena());
            if (w == null) return refused(done, "The fight's world could not be created (see the log).");
            if (w.getEnvironment() == World.Environment.THE_END) {
                // F9c: an END world is checked before anything is built in it or anyone enters it (section 3 c).
                preparing = w;
                UUID who = p.getUniqueId();
                adapters.scheduler().onGlobalLater(() -> finishEndStart(who, f, w, withDragon, withWaves, mayStart, done),
                        END_CHECK_DELAY_TICKS);
                return "Preparing an End world for the fight; you enter once vanilla's dragon fight is checked inert.";
            }
            a = startArena(p, f, w, withDragon, withWaves);
        } else {
            a.site().addEntrant(p.getUniqueId());
        }
        return join(p, a, f, done);
    }

    /** Every path but the Rift's door: its question is always true, so it behaves as before (amendment 3, Q1). */
    static final java.util.function.BooleanSupplier ALWAYS = () -> true;

    /** The {@code enter ... waves} commands' path, unchanged: {@link #ALWAYS}. */
    private String enterPath(Player p, boolean withDragon, boolean withWaves, java.util.function.Consumer<Entry> done) {
        return enterPath(p, withDragon, withWaves, ALWAYS, done);
    }

    /**
     * Amendment 3, Q8 b: no new word. None of {@code enterPath}'s or {@code join}'s existing refusal lines is true of a
     * dead player, so his refusal carries the existing "could not be used; try again" line (OPEN FOR BEN); the log says why.
     */
    static final String UNUSED = "The fight's world was prepared but could not be used; try again.";

    private String refusedDead(Player p, String at, java.util.function.Consumer<Entry> done) {
        adapters.log().info("FIGHTWORLD refused player=" + p.getName() + " at=" + at + " why=dead");
        return refused(done, UNUSED);
    }

    /** Amendment 3, Q1: the Rift's holder lost at the start. Through the Rift's door this line is never told (it is quiet). */
    private String refusedHolderLost(Player p, String at, java.util.function.Consumer<Entry> done) {
        adapters.log().info("FIGHTWORLD refused player=" + p.getName() + " at=" + at + " why=holder-lost");
        return refused(done, UNUSED);
    }

    /**
     * Plain {@code enter}'s and {@code enter nodragon}'s path: NO waves (F10 part 3, the seat's amendment A1,
     * 2026-12-18). A dev command runs them only with the {@code waves} literal; the frozen scenarios
     * {@code GATE-fight-dragon}, {@code -end} and {@code -rules} use plain {@code enter} and were approved with no
     * hostile mob in them.
     */
    private String enterPath(Player p, boolean withDragon, java.util.function.Consumer<Entry> done) {
        return enterPath(p, withDragon, false, done);
    }

    private static String refused(java.util.function.Consumer<Entry> done, String line) {
        done.accept(new Entry.Refused(line));
        return line;
    }

    /** F9c: ticks between an END world's creation and its self-check (READ: its fight ticks from the first tick). */
    static final int END_CHECK_DELAY_TICKS = 4;

    /** F9c: an END world made and not yet checked; no second arena is started meanwhile. */
    private World preparing;

    /**
     * F9c, section 3 c: THE END WORLD'S SELF-CHECK, then the fight. Inert: logged, and the arena is built and he
     * enters. NOT inert: a loud line, that world ended through the normal unload-and-delete, and a NORMAL world made
     * instead, so a fight never runs beside vanilla's. Gone or already fighting meanwhile: the world is ended unused.
     *
     * <p>Amendment 3 (the seat's Eye brief, 2026-12-21): that refusal is now core's {@code EntrantCheck.refusedAtStart},
     * its three terms in their old order with two more, and it leaves exactly what it always left. Q8: the entrant DEAD.
     * Q1: the Rift's holder lost ({@code mayStart}), asked on THIS tick, the tick the arena starts and the Eye is taken.
     * Its log line now names why.
     */
    private void finishEndStart(UUID who, FightContent f, World w, boolean withDragon, boolean withWaves,
                                java.util.function.BooleanSupplier mayStart, java.util.function.Consumer<Entry> done) {
        preparing = null;
        io.github.butterflysmp.rpg.core.fight.EndFightCheck.Reading r = worlds.endSelfCheck(w, f.arena().shape());
        String line = io.github.butterflysmp.rpg.core.fight.EndFightCheck.line(w.getName(), r);
        World use = w;
        if (io.github.butterflysmp.rpg.core.fight.EndFightCheck.inert(r)) {
            adapters.log().info(line);
        } else {
            adapters.log().warning(line + " -- vanilla's fight is NOT inert: this world is ended and a NORMAL world made"
                    + " instead, so the fight never runs beside vanilla's");
            worlds.unloadAndDeleteNow(w, FightWorlds.folderOf(w));
            use = worlds.create(f.arena(), FightContent.Environment.NORMAL);
            if (use == null) {
                // SEAT PLACEHOLDER wording: said only through a Rift's door (the command path's done tells no one).
                done.accept(new Entry.Refused("The fight's world could not be created (see the log)."));
                return;
            }
        }
        Player p = Bukkit.getPlayer(who);
        boolean online = p != null && p.isOnline();
        Optional<String> no = io.github.butterflysmp.rpg.core.fight.EntrantCheck.refusedAtStart(online,
                online && p.isDead(), runningArena() != null, online && FightWorlds.isFightWorld(p.getWorld()),
                mayStart.getAsBoolean());
        if (no.isPresent()) {
            adapters.log().info("FIGHTWORLD prepared but unused name=" + use.getName() + " why=" + no.get()
                    + " (the player left, died or a fight began meanwhile, or the Rift's holder was lost)");
            worlds.unloadAndDeleteNow(use, FightWorlds.folderOf(use));
            done.accept(new Entry.Refused("The fight's world was prepared but could not be used; try again."));
            return;
        }
        ArenaFight a = startArena(p, f, use, withDragon, withWaves);
        p.sendMessage(net.kyori.adventure.text.Component.text(join(p, a, f, done),
                net.kyori.adventure.text.format.NamedTextColor.GRAY));
    }

    /** Builds the arena in {@code w} and starts its fight with {@code p} its first entrant. */
    private ArenaFight startArena(Player p, FightContent f, World w, boolean withDragon, boolean withWaves) {
        ArenaSite site = new ArenaSite(w, buildArena(w, f), f.arena().allDownSeconds() * 20);
        site.addEntrant(p.getUniqueId());
        FightInstance started = new FightInstance(adapters, f, mobs.get(), site, p.getName(), withDragon, withWaves,
                pouncer, this::forget);
        ArenaFight a = new ArenaFight(started, site, w, FightWorlds.folderOf(w));
        started.reviveHook(new FightInstance.ReviveHook() {
            @Override public boolean revive(UUID down, Player by, Location at) {
                return FightFixtures.this.revive(a, f, down, by, at);
            }

            @Override public void bar(Player who, String text) {
                net.kyori.adventure.text.Component line = net.kyori.adventure.text.Component.text(text,
                        net.kyori.adventure.text.format.NamedTextColor.GREEN);
                // F9e c: held through the one door, so a reviver's progress is not drawn over by the stats bar (H8).
                adapters.notices().send(who, line, "revive", Bukkit.getCurrentTick(), REVIVE_BAR_HOLD_TICKS, false);
            }
        });
        started.rewardHook(new FightInstance.RewardHook() {
            @Override public Optional<? extends io.github.butterflysmp.rpg.core.weapon.GearDefinition> gear(String id) {
                return rewardGear.apply(id);
            }

            @Override public void hold(Player who, org.bukkit.inventory.ItemStack item,
                                       io.github.butterflysmp.rpg.core.weapon.GearDefinition definition) {
                heldRewards.computeIfAbsent(who.getUniqueId(), k -> new ArrayList<>())
                        .add(new HeldReward(item, definition));
            }
        });
        fights.put(started.id(), started);
        arenas.put(started.id(), a);
        if (running()) current.stop("replaced by an arena fight");
        current = started;
        return a;
    }

    /**
     * Item 2 (C3): THE ARENA, FROM ITS SOURCE. {@code generated}: the stand-in, as before. {@code template}: the file
     * placed and its markers removed. A template that is missing or malformed is refused by name, and the generated
     * arena is built instead, so a fight always has its floor. Returns what the fight reads.
     */
    private io.github.butterflysmp.rpg.core.fight.ArenaLayout buildArena(World w, FightContent f) {
        FightContent.Arena arena = f.arena();
        if (arena.source() == FightContent.Source.TEMPLATE) {
            Object t = templates.load(arena.templateFile(), arena.shape().floorY(), f.settings().crystalCount());
            if (t instanceof ArenaTemplates.Loaded loaded) return templates.place(w, loaded);
            adapters.log().warning("FIGHTWORLD template refused name=" + arena.templateFile() + " why=" + t
                    + " -- the generated arena is built instead");
        }
        worlds.build(w, arena.shape());
        return arena.shape().layout();
    }

    /** Item 2 (dev): {@code export <name>}: the running arena saved as a template, its markers in place. */
    public String exportArena(String name) {
        ArenaFight a = runningArena();
        if (a == null) return "No arena fight is running.";
        Optional<FightContent> content = fight.get();
        if (content.isEmpty()) return "No fight is loaded.";
        return templates.export(a.world(), content.get().arena().shape(), a.site().layout(), name);
    }

    /**
     * Saves his way back and sends him in. Amendment 3, Q8: a DEAD player is refused first, before his way back is saved
     * and before he counts as entered, and is taken out of the arena's entrants again (an arena started for him alone
     * then ends by nobody inside).
     */
    private String join(Player p, ArenaFight a, FightContent f, java.util.function.Consumer<Entry> done) {
        if (p.isDead()) {
            a.site().removeEntrant(p.getUniqueId());
            return refusedDead(p, "join", done);
        }
        Location from = p.getLocation();
        // F9d d: the mode he entered in travels with his way back.
        FightReturn back = new FightReturn(from.getWorld().getName(), from.getX(), from.getY(), from.getZ(),
                from.getYaw(), from.getPitch(), p.getGameMode().name());
        if (!profiles.setFightReturn(p.getUniqueId(), back)) {
            a.site().removeEntrant(p.getUniqueId());
            return refused(done, "Your way back could not be saved; not entering.");
        }
        Location entry = new Location(a.world(), a.site().centre().getX() + f.arena().entryDxBlocks(),
                a.site().centre().getY(), a.site().centre().getZ() + f.arena().entryDzBlocks());
        p.teleportAsync(entry);
        adapters.log().info(String.format(Locale.ROOT, "FIGHTWORLD entered player=%s world=%s return=%s mode=%s",
                p.getName(), a.world().getName(), where(back), back.entryMode()));
        a.fight().noteEntered(p); // update 8: his row in the fight's stats begins, and stays if he leaves
        done.accept(new Entry.Entered(a.fight().id(), entry.clone()));
        return "Entered the fight in " + a.world().getName() + ".";
    }

    /** {@code leave}: he is out of the fight and sent back. With nobody left inside, the fight then ends. */
    public String leave(Player p) {
        ArenaFight a = arenaHolding(p.getUniqueId());
        if (a == null) return "You are not in a fight.";
        a.site().removeEntrant(p.getUniqueId());
        adapters.log().info("FIGHTWORLD left player=" + p.getName() + " world=" + a.world().getName() + " why=leave");
        returnPlayer(p, "left");
        return "You left the fight.";
    }

    /**
     * F9d a: A DEATH INSIDE MAKES HIM DOWN, NOT OUT. The death is CANCELLED (READ, {@code ServerPlayer.die}: a cancelled
     * {@code PlayerDeathEvent} restores his health to the event's revive health and returns before the death game event,
     * the drops and the death screen), so he keeps his inventory and has no screen to click through. On his own thread
     * a tick later he is put in SPECTATOR for the rest of the fight (until revived, step F9e), his effects and fire
     * cleared, and lifted above the floor if he died below it (READ: {@code out_of_world} bypasses a spectator's
     * invulnerability, so he would be hurt there). He stays an ENTRANT, so the fight returns him at its end, but is no
     * participant ({@code ArenaSite.takesPart}).
     *
     * @return true when the death was inside an arena fight (and refused); the caller then resets his combat state as
     *         a respawn would
     */
    public boolean onPlayerDeath(PlayerDeathEvent event) {
        Player p = event.getPlayer();
        ArenaFight a = arenaHolding(p.getUniqueId());
        if (a == null || p.getWorld() != a.world()) return false;
        event.setCancelled(true);
        org.bukkit.attribute.AttributeInstance max = p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
        event.setReviveHealth(max == null ? 20.0 : max.getValue());
        if (!a.site().markDown(p.getUniqueId())) return true; // already down: the death is refused again, nothing more
        Location at = p.getLocation();
        org.bukkit.event.entity.EntityDamageEvent last = p.getLastDamageCause();
        adapters.log().info(String.format(Locale.ROOT, "FIGHT down player=%s t=%d cause=%s at=%.2f %.2f %.2f",
                p.getName(), a.fight().fightTick(), last == null ? "none" : last.getCause().name(),
                at.getX() - a.site().centre().getX(), at.getY() - a.site().centre().getY(),
                at.getZ() - a.site().centre().getZ()));
        a.fight().noteDown(p); // update 8: one death in the fight's stats
        adapters.scheduler().onEntity(p, () -> spectate(p, a));
        a.fight().layCopy(p, at); // F9e a: his copy lies on the floor
        return true;
    }

    /**
     * F9e d: REVIVED. The mode he entered in, at the copy's place, his health at {@code revive_health_fraction} of his
     * maximum (Ben: "50% health"), and a participant again on this tick (he is off the down list). Refused (logged) when
     * he is offline, out of the fight's world, or no longer down.
     */
    private boolean revive(ArenaFight a, FightContent f, UUID downId, Player by, Location at) {
        Player p = Bukkit.getPlayer(downId);
        if (p == null || !p.isOnline() || p.getWorld() != a.world() || !a.site().isDown(downId)) {
            adapters.log().info("FIGHT revive refused player=" + downId + " by=" + by.getName()
                    + " why=not-down-here");
            return false;
        }
        a.site().revive(downId);
        Optional<FightReturn> back = profiles.fightReturn(downId);
        p.setGameMode(org.bukkit.GameMode.valueOf(back.map(FightReturn::restoreMode).orElse("SURVIVAL")));
        p.teleport(at.clone().add(0.0, 0.1, 0.0));
        double max = adapters.stats().tracks(downId) ? adapters.stats().max(downId) : 0.0;
        double health = io.github.butterflysmp.rpg.core.fight.ReviveRules.revivedHealth(max,
                f.revive().healthFraction());
        adapters.stats().setCurrent(downId, health, by.getUniqueId(), true);
        Location c = a.site().centre();
        adapters.log().info(String.format(Locale.ROOT, "FIGHT revived player=%s by=%s t=%d at=%.2f %.2f %.2f"
                        + " health=%.3f/%.3f revives=%d mode=%s", p.getName(), by.getName(), a.fight().fightTick(),
                at.getX() - c.getX(), at.getY() - c.getY(), at.getZ() - c.getZ(), adapters.stats().current(downId), max,
                a.site().revives(downId), p.getGameMode()));
        a.fight().noteRevived(by); // update 8: one revive for him who revived
        return true;
    }

    /** F9e f: {@code copy <name> <dx> <dz>} (dev): a practice copy in the running arena fight. */
    public String practiceCopy(String name, double dxBlocks, double dzBlocks) {
        ArenaFight a = runningArena();
        if (a == null) return "No arena fight is running.";
        return a.fight().layPractice(name, dxBlocks, dzBlocks);
    }

    /** F9d a: the down player's view: spectator, no effects, no fire, above the floor. */
    private void spectate(Player p, ArenaFight a) {
        if (!p.isOnline() || p.getWorld() != a.world() || !a.site().isDown(p.getUniqueId())) return;
        p.setGameMode(org.bukkit.GameMode.SPECTATOR);
        for (org.bukkit.potion.PotionEffect e : new ArrayList<>(p.getActivePotionEffects())) {
            p.removePotionEffect(e.getType());
        }
        p.setFireTicks(0);
        p.setFallDistance(0f);
        if (p.getLocation().getY() < a.site().centre().getY() - 1.0) {
            Location up = a.site().centre().add(0.0, DOWN_LIFT_BLOCKS, 0.0);
            p.teleport(up);
            adapters.log().info("FIGHT down lifted player=" + p.getName() + " (below the floor) to C +"
                    + DOWN_LIFT_BLOCKS);
        }
        adapters.log().info("FIGHT down spectating player=" + p.getName() + " mode=" + p.getGameMode());
    }

    /** F9d a: how far above C a player who went down below the floor is put (CC's choice, SEAT PLACEHOLDER). */
    static final double DOWN_LIFT_BLOCKS = 8.0;

    /** F9d: whether he is DOWN in an arena fight that runs (every damage on him is then refused). */
    public boolean isDown(Player p) {
        ArenaFight a = arenaHolding(p.getUniqueId());
        return a != null && a.site().isDown(p.getUniqueId());
    }

    /**
     * K2 (2026-12-18): whether he stands where his held Shift would revive a downed ally, in the arena fight that holds
     * him ({@link FightInstance#inReviveReach}). No running fight holds him: false.
     */
    public boolean inReviveReach(Player p) {
        ArenaFight a = arenaHolding(p.getUniqueId());
        return a != null && a.fight().inReviveReach(p);
    }

    /**
     * F9d e: A DOWN SPECTATOR WHO LEAVES THE FIGHT WORLD BY ANY MEANS (a spectator teleport, a command) is out of the
     * fight and is returned, in the mode he entered in. A living entrant's world change is not this rule's.
     */
    public void onWorldChange(Player p, World from) {
        for (ArenaFight a : arenas.values()) {
            if (a.world() != from || !a.fight().running() || !a.site().isDown(p.getUniqueId())) continue;
            a.site().removeEntrant(p.getUniqueId());
            a.fight().removeCopyOf(p.getUniqueId(), "out");
            adapters.log().info("FIGHTWORLD left player=" + p.getName() + " world=" + from.getName()
                    + " why=spectator-left to=" + p.getWorld().getName());
            returnPlayer(p, "spectator-left");
            return;
        }
        // F11 amendment 1, D1: his arrival in another world, by any means, is a moment a held reward can be his.
        handOverHeld(p, "world-change");
    }

    /** A respawn with a return pending and no fight holding him: he respawns at his return location. */
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player p = event.getPlayer();
        // F11 (amendment 1, D1): EVERY respawn, return or not. The respawn event fires before he is moved; a tick later he
        // stands where he respawned, and a held reward is his if that is not a fight world. Scheduled only if he holds one.
        if (heldRewards.containsKey(p.getUniqueId())) {
            adapters.scheduler().onEntityLater(p, () -> handOverHeld(p, "died"), 1);
        }
        if (arenaHolding(p.getUniqueId()) != null) return;
        Optional<FightReturn> back = profiles.fightReturn(p.getUniqueId());
        if (back.isEmpty()) return;
        Location to = locationOf(back.get());
        event.setRespawnLocation(to);
        restoreMode(p, back, "died");
        profiles.clearFightReturn(p.getUniqueId());
        adapters.log().info("FIGHTWORLD returned player=" + p.getName() + " to=" + where(back.get()) + " why=died");
    }

    /** A quit inside: he is out of the fight; his return stays saved for his next login. */
    public void onQuit(Player p) {
        ArenaFight a = arenaHolding(p.getUniqueId());
        if (a == null) return;
        a.site().removeEntrant(p.getUniqueId());
        a.fight().removeCopyOf(p.getUniqueId(), "out"); // F9e: a down player who quits is out, and so is his copy
        adapters.log().info("FIGHTWORLD left player=" + p.getName() + " world=" + a.world().getName()
                + " why=quit return=kept");
    }

    /**
     * THE STALE LOGIN (the brief's section 4 d), on the player's own thread once his profile has settled: a return
     * pending while no fight holds him means he quit inside, or the server stopped while he was inside. Wherever he has
     * spawned, he is sent to his return location and the return is cleared.
     *
     * <p>That covers both a fight world that is gone (UNVERIFIED where vanilla puts him then: the brief says the same x,
     * y, z of the overworld) and one still running, which he is out of either way.
     */
    public void onJoinSettled(Player p) {
        if (!p.isOnline() || arenaHolding(p.getUniqueId()) != null) return;
        Optional<FightReturn> back = profiles.fightReturn(p.getUniqueId());
        if (back.isEmpty()) {
            // F11 amendment 1, D1: EVERY settled join. With no return saved nothing will move him, so a held reward is
            // handed over here, if he is not in a fight world. A map lookup; it reads no saved file.
            handOverHeld(p, "login");
            return;
        }
        Location at = p.getLocation();
        adapters.log().info(String.format(Locale.ROOT, "FIGHTWORLD stale login caught player=%s at=%s %.2f %.2f %.2f"
                + " to=%s", p.getName(), at.getWorld().getName(), at.getX(), at.getY(), at.getZ(), where(back.get())));
        returnPlayer(p, "login");
    }

    /** Sends him to his saved return location, clears it, and logs it. A return to a world that is gone goes to spawn. */
    private void returnPlayer(Player p, String why) {
        Optional<FightReturn> back = profiles.fightReturn(p.getUniqueId());
        Location to = back.map(this::locationOf).orElse(Bukkit.getWorlds().getFirst().getSpawnLocation());
        restoreMode(p, back, why);
        // F11: a held reward is handed over where he ARRIVES, once the teleport has completed, on his own thread. The why
        // carries the teleport's outcome (amendment 1, D1). A failed teleport, or a quit before this runs, leaves it held
        // for the next trigger (a world change, a respawn, a settled join): see handOverHeld.
        p.teleportAsync(to).whenComplete((moved, error) -> adapters.scheduler().onEntity(p, () -> handOverHeld(p,
                io.github.butterflysmp.rpg.core.fight.FightRewards.afterTeleport(why, Boolean.TRUE.equals(moved),
                        error != null))));
        profiles.clearFightReturn(p.getUniqueId());
        adapters.log().info("FIGHTWORLD returned player=" + p.getName() + " to="
                + back.map(FightFixtures::where).orElse("spawn (no return saved)") + " why=" + why);
    }

    /**
     * F9d d: HIS MODE ON THE WAY HOME. With a return saved, the mode he entered in ({@link FightReturn#restoreMode}:
     * never spectator, and survival when none was saved). With none saved, only a spectator is changed, to survival: he
     * must never be left in spectator in the normal world. Logged when it changes anything.
     */
    private void restoreMode(Player p, Optional<FightReturn> back, String why) {
        org.bukkit.GameMode want;
        if (back.isPresent()) want = org.bukkit.GameMode.valueOf(back.get().restoreMode());
        else if (p.getGameMode() == org.bukkit.GameMode.SPECTATOR) want = org.bukkit.GameMode.SURVIVAL;
        else return;
        org.bukkit.GameMode was = p.getGameMode();
        if (was == want) return;
        p.setGameMode(want);
        adapters.log().info("FIGHTWORLD mode player=" + p.getName() + " from=" + was + " to=" + want + " why=" + why);
    }

    private Location locationOf(FightReturn r) {
        World w = Bukkit.getWorld(r.worldName());
        if (w == null) return Bukkit.getWorlds().getFirst().getSpawnLocation();
        return new Location(w, r.x(), r.y(), r.z(), r.yaw(), r.pitch());
    }

    private static String where(FightReturn r) {
        return String.format(Locale.ROOT, "%s %.2f %.2f %.2f", r.worldName(), r.x(), r.y(), r.z());
    }

    /** The arena fight that runs, if any (the dev command runs one). */
    private ArenaFight runningArena() {
        for (ArenaFight a : arenas.values()) if (a.fight().running()) return a;
        return null;
    }

    /** The arena fight this player is an entrant of, if any. */
    private ArenaFight arenaHolding(UUID id) {
        for (ArenaFight a : arenas.values()) if (a.fight().running() && a.site().isEntrant(id)) return a;
        return null;
    }

    /** {@code worlds}: the FIGHTWORLDS line. */
    public String worldsLine(Player caller) {
        return worlds.worldsLine(caller);
    }

    /** Startup: the orphan sweep (the brief's section 4 f). */
    public void sweepOrphans() {
        worlds.sweepOrphans();
    }

    // --- every fight -------------------------------------------------------------------------------------------------

    /** A fight ended by any route: it is no longer held, and an arena's people go home and its world goes. */
    private void forget(FightInstance ended) {
        // THE RIFT'S RULING: its instance ending, by ANY route, takes its Rift (told before anyone is moved or the world
        // unloads, so the Rift's marker is removed from a world that is still loaded).
        this.ended.accept(ended.id());
        fights.remove(ended.id());
        if (current == ended) current = null;
        ArenaFight a = arenas.remove(ended.id());
        if (a != null) endArena(a, false);
    }

    /**
     * THE END OF AN ARENA FIGHT, BY ANY ROUTE (the brief's section 4 e). Every player still in its world goes home:
     * <ul>
     *   <li>an entrant to his return location;</li>
     *   <li>anyone else to the main world's spawn.</li>
     * </ul>
     * Then the world is unloaded and its folder deleted. {@code now} (plugin disable) teleports at once and tries the
     * unload and delete once, leaving any failure for the next startup's sweep.
     */
    private void endArena(ArenaFight a, boolean now) {
        probeArena(a, now ? "end-disable" : "end");
        for (Player p : new ArrayList<>(a.world().getPlayers())) {
            boolean entrant = a.site().removeEntrant(p.getUniqueId());
            if (!p.isOnline()) {
                // Quitting: his return must stay for his next login (onJoinSettled); clearing it here would lose it.
                continue;
            }
            if (p.isDead() && !now) {
                // His respawn sends him back (onPlayerRespawn); clearing his return here would send him to spawn.
                adapters.log().info("FIGHTWORLD end leaves player=" + p.getName() + " to his respawn");
                continue;
            }
            if (now) {
                Optional<FightReturn> back = profiles.fightReturn(p.getUniqueId());
                restoreMode(p, back, "end-disable"); // F9d d: a server stop sends him home in his entry mode too
                p.teleport(back.map(this::locationOf).orElse(Bukkit.getWorlds().getFirst().getSpawnLocation()));
                profiles.clearFightReturn(p.getUniqueId());
                adapters.log().info("FIGHTWORLD returned player=" + p.getName() + " why=end-disable");
                handOverHeld(p, "end-disable"); // F11: the teleport above is synchronous; he is where he arrives
            } else if (entrant || profiles.fightReturn(p.getUniqueId()).isPresent()) {
                returnPlayer(p, "end");
            } else {
                restoreMode(p, Optional.empty(), "end-not-entrant"); // F9d d: never left in spectator at home
                p.teleportAsync(Bukkit.getWorlds().getFirst().getSpawnLocation());
                adapters.log().info("FIGHTWORLD returned player=" + p.getName() + " to=spawn why=end-not-entrant");
            }
        }
        if (now) worlds.unloadAndDeleteNow(a.world(), a.folder());
        else worlds.unloadAndDelete(a.world(), a.folder());
    }

    public String land(double dxBlocks, double dzBlocks) {
        return running() ? current.land(dxBlocks, dzBlocks) : "No fight fixture is running.";
    }

    public String landRandom() {
        return running() ? current.landRandom() : "No fight fixture is running.";
    }

    public String play(double minDistanceBlocks, boolean safe) {
        return running() ? current.play(minDistanceBlocks, safe) : "No fight fixture is running.";
    }

    // --- the dragon (step F9) ------------------------------------------------------------------------------------------

    public String dragonHit(Player by, double amount) {
        return running() ? current.dragonHit(by, amount) : "No fight fixture is running.";
    }

    public String dragonStrike(Player by, String part) {
        return running() ? current.dragonStrike(by, part) : "No fight fixture is running.";
    }

    public String dragonPhase(String phase) {
        return running() ? current.dragonPhase(phase) : "No fight fixture is running.";
    }

    public String dragonTouch(Player p, String which) {
        return running() ? current.dragonTouch(p, which) : "No fight fixture is running.";
    }

    public String dragonMove(double dx, double dy, double dz) {
        return running() ? current.dragonMove(dx, dy, dz) : "No fight fixture is running.";
    }

    public String dragonToBreath(Player p) {
        return running() ? current.dragonToBreath(p) : "No fight fixture is running.";
    }

    public String dragonKill() {
        return running() ? current.dragonKill() : "No fight fixture is running.";
    }

    public String dragonProbe() {
        return running() ? current.dragonProbe() : "No fight fixture is running.";
    }

    /** Every write to the store: each fight logs the landed hits on its own Mage and dragon (step F9). */
    public void onHealthChange(io.github.butterflysmp.rpg.core.combat.stat.HealthChange change) {
        if (change.kind() == io.github.butterflysmp.rpg.core.combat.stat.HealthChange.Kind.DAMAGE && change.dealerIsPlayer()
                && change.dealer() != null && !fights.isEmpty()) {
            lastDealtTick.put(change.dealer(), Bukkit.getCurrentTick()); // F9b fix D: the cast's "dealt nothing" line
        }
        for (FightInstance f : new ArrayList<>(fights.values())) f.onHealthChange(change);
    }

    /** A dragon is about to shoot a fireball: cancelled if it is any fight's dragon (step F9); others are untouched. */
    public void onFireball(com.destroystokyo.paper.event.entity.EnderDragonShootFireballEvent event) {
        for (FightInstance f : new ArrayList<>(fights.values())) {
            if (f.onFireball(event)) return;
        }
    }

    /** A mob's melee hit on a player: priced if it is any fight's dragon (F9b, section 4); empty for any other mob. */
    public FightInstance.Contact dragonMelee(org.bukkit.entity.LivingEntity attacker, Player victim,
                                             double vanillaAmount) {
        for (FightInstance f : new ArrayList<>(fights.values())) {
            FightInstance.Contact c = f.dragonMelee(attacker, victim, vanillaAmount);
            if (c.ours()) return c;
        }
        return FightInstance.Contact.NOT_OURS;
    }

    /**
     * F9b fix B: whether {@code victim} still takes part in the fight whose dragon is {@code dragonId}, asked when the
     * dragon's priced hit is APPLIED. False once that fight has ended, or he has left it.
     */
    public boolean dragonVictimInside(UUID dragonId, Player victim) {
        for (FightInstance f : new ArrayList<>(fights.values())) {
            if (dragonId.equals(f.dragonId())) return f.running() && f.holds(victim);
        }
        return false;
    }

    /** F9b fix B: the refusal's line, for the fight whose dragon priced the hit (or a bare line, the fight gone). */
    public void dragonHitRefused(UUID dragonId, Player victim, String source, double amount) {
        for (FightInstance f : new ArrayList<>(fights.values())) {
            if (dragonId.equals(f.dragonId())) {
                f.refusedOutside(victim, source, amount);
                return;
            }
        }
        adapters.log().info(String.format(Locale.ROOT, "FIGHTDAMAGE refused player=%s source=%s amount=%.3f"
                + " why=fight-gone", victim.getName(), source, amount));
    }

    /** A cloud's hit on a player: priced if it is any fight's dragon's breath (F9b, section 4); empty otherwise. */
    public java.util.OptionalDouble dragonBreath(org.bukkit.entity.AreaEffectCloud cloud, Player victim,
                                                  double vanillaAmount) {
        for (FightInstance f : new ArrayList<>(fights.values())) {
            java.util.OptionalDouble hit = f.dragonBreath(cloud, victim, vanillaAmount);
            if (hit.isPresent()) return hit;
        }
        return java.util.OptionalDouble.empty();
    }

    /**
     * The name of the dragon's attack behind a HURT on {@code victim} dealt by {@code dealer}, or null when the dealer is
     * no fight's dragon (F9b, section 4: "HURT lines must name which attack"). Each name is given once, oldest first.
     */
    public String attackNameFor(UUID victim, UUID dealer) {
        if (dealer == null) return null;
        for (FightInstance f : new ArrayList<>(fights.values())) {
            if (dealer.equals(f.dragonId())) return f.takeAttackName(victim);
        }
        return null;
    }

    /** F9b fix D: the server tick of each player's last landed hit (any target), to say when a cast dealt nothing. */
    private final Map<UUID, Integer> lastDealtTick = new java.util.HashMap<>();

    /** Ticks a cast is given to land a hit before its line says it dealt nothing. */
    static final int CAST_DEALT_WITHIN_TICKS = 40;

    /**
     * F9b fix D: A WEAPON'S RIGHT-CLICK IN A FIGHT WORLD (the seat's brief: "my cursed emerald isn't working").
     * READ first, our code: nothing in weapons, mana or casting reads a world's environment or whether it is a fight
     * world (the only readers are {@code MobOrigin}, gear score, and the selftest's guard). So the line is how a
     * refusal or a silent cast is read: its result ({@code no-weapon} if the held item binds no right-click), the item
     * held, and, for a cast that went off, a second line if no hit of his landed within 40 ticks.
     */
    public void noteCast(Player p, String trigger, io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult result) {
        if (!FightWorlds.isFightWorld(p.getWorld())) return;
        String held = p.getInventory().getItemInMainHand().getType().name();
        String r = result == null ? "no-weapon" : result.getClass().getSimpleName();
        adapters.log().info(String.format(Locale.ROOT, "FIGHTCAST player=%s trigger=%s result=%s held=%s", p.getName(),
                trigger, r, held));
        if (!(result instanceof io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult.Success)) return;
        int castTick = Bukkit.getCurrentTick();
        UUID id = p.getUniqueId();
        adapters.scheduler().onGlobalLater(() -> {
            Integer last = lastDealtTick.get(id);
            if (last == null || last < castTick) {
                adapters.log().info(String.format(Locale.ROOT, "FIGHTCAST player=%s trigger=%s dealt=nothing within=%d"
                        + " held=%s", p.getName(), trigger, CAST_DEALT_WITHIN_TICKS, held));
            }
        }, CAST_DEALT_WITHIN_TICKS);
    }

    /** F9b fix D: a breath cloud applied; each fight logs it if the cloud is its dragon's. */
    public void onCloudApply(org.bukkit.entity.AreaEffectCloud cloud, java.util.List<org.bukkit.entity.LivingEntity> affected) {
        for (FightInstance f : new ArrayList<>(fights.values())) f.onCloudApply(cloud, affected);
    }

    /** F9c: the crystals whose fire was cancelled, so each is logged once (bounded). */
    private final java.util.Set<UUID> crystalFireLogged = new java.util.LinkedHashSet<>();

    /**
     * F9c, section 3 d: an End crystal's fire in a fight world was cancelled. READ: {@code EndCrystal.tick} sets fire on
     * its own block whenever its level has a dragon fight object (which an END world has, inert or not), through
     * {@code CraftEventFactory.callBlockIgniteEvent} with the crystal as the igniting entity. Logged once per crystal.
     */
    public void noteCrystalFire(UUID crystal, org.bukkit.block.Block at) {
        if (!crystalFireLogged.add(crystal)) return;
        if (crystalFireLogged.size() > 64) crystalFireLogged.remove(crystalFireLogged.iterator().next());
        adapters.log().info(String.format(Locale.ROOT, "FIGHT crystal-fire cancelled crystal=%s at=%d %d %d world=%s",
                crystal, at.getX(), at.getY(), at.getZ(), at.getWorld().getName()));
    }

    /**
     * {@code arena-probe} (dev; F9c): the running arena's world, its environment, the centre column's top block and its
     * bedrock (vanilla's exit portal is bedrock), fire anywhere a crystal could have set it, crystals and dragons.
     */
    public String arenaProbe() {
        ArenaFight a = runningArena();
        if (a == null) return "No arena fight is running.";
        return probeArena(a, "command");
    }

    /**
     * The arena's probe (F9c, section 3 e): its environment, its centre column, any fire, its crystals and dragons. Run by
     * the command, and (F9b fix D, the seat's brief of 2026-11-19) at EVERY arena fight's end, before anyone is moved.
     */
    private String probeArena(ArenaFight a, String when) {
        World w = a.world();
        io.github.butterflysmp.rpg.core.fight.ArenaLayout s = a.site().layout();
        int bedrock = 0;
        for (int y = w.getMinHeight(); y < w.getMaxHeight(); y++) {
            if (w.getBlockAt(s.centreX(), y, s.centreZ()).getType() == org.bukkit.Material.BEDROCK) bedrock++;
        }
        org.bukkit.Material top = w.getBlockAt(s.centreX(), s.floorY(), s.centreZ()).getType();
        int fire = 0;
        int r = s.scanRadius();
        int fromY = s.floorY() + 1;
        int toY = s.floorY() + s.scanTopAboveFloor();
        for (int x = s.centreX() - r; x <= s.centreX() + r; x++) {
            for (int z = s.centreZ() - r; z <= s.centreZ() + r; z++) {
                for (int y = fromY; y <= toY; y++) {
                    org.bukkit.Material m = w.getBlockAt(x, y, z).getType();
                    if (m == org.bukkit.Material.FIRE || m == org.bukkit.Material.SOUL_FIRE) fire++;
                }
            }
        }
        int crystals = w.getEntitiesByClass(org.bukkit.entity.EnderCrystal.class).size();
        int dragons = w.getEntitiesByClass(org.bukkit.entity.EnderDragon.class).size();
        String line = String.format(Locale.ROOT, "ARENAPROBE when=%s world=%s environment=%s centre_top=%s bedrock_in_column=%d"
                        + " fire=%d (y %d..%d) crystals=%d dragons=%d", when, w.getName(), w.getEnvironment(), top, bedrock,
                fire, fromY, toY, crystals, dragons);
        adapters.log().info(line);
        return line;
    }

    /**
     * A hit dealt or a push given by a WON fight's dragon (P2 on 26.3, Ben's (B)): refused, and logged by that fight.
     * Any other entity's, or a dragon whose fight is not won, is untouched.
     */
    public boolean refusesWonDragon(io.github.butterflysmp.rpg.core.fight.WonDragon.Kind kind,
                                    org.bukkit.entity.Entity dragonSide, org.bukkit.entity.Entity other, double amount) {
        for (FightInstance f : new ArrayList<>(fights.values())) {
            if (f.refusesWonDragon(kind, dragonSide, other, amount)) return true;
        }
        return false;
    }

    /** A vanilla hit: refused if it is a fight's dragon hitting that fight's own Mage (F9b, section 7). */
    public boolean refusesDragonOnMage(org.bukkit.entity.Entity damager, org.bukkit.entity.Entity victim) {
        for (FightInstance f : new ArrayList<>(fights.values())) {
            if (f.refusesDragonOnMage(damager, victim)) return true;
        }
        return false;
    }

    /** A crystal heal on a mob: refused if it is any fight's dragon (F9b, section 2); any other mob's is untouched. */
    public boolean refusesCrystalHeal(UUID healed, double vanillaAmount) {
        for (FightInstance f : new ArrayList<>(fights.values())) {
            if (f.refusesCrystalHeal(healed, vanillaAmount)) return true;
        }
        return false;
    }

    public String mageDie() {
        return running() ? current.mageDie() : "No fight fixture is running.";
    }

    public String probe() {
        return running() ? current.probe() : "No fight fixture is running.";
    }

    /** {@code stats} (dev; update 8): the running fight's FIGHTSTATS lines, now. */
    public String stats() {
        return running() ? current.statsNow() : "No fight fixture is running.";
    }

    /** Ends the dev command's fight, if any. */
    public String stop(String why) {
        return running() ? current.stop(why) : "No fight fixture is running.";
    }

    /** A mob died: offered to every fight held (each knows its own Mage and its own world). */
    public void onDeath(EntityDeathEvent event) {
        for (FightInstance f : new ArrayList<>(fights.values())) {
            f.onDeath(event);
        }
    }

    /** F10 part 3: split children of a fight's parent that no fight adopted, removed once the split returns. */
    private final java.util.List<org.bukkit.entity.LivingEntity> unadopted = new ArrayList<>();

    /**
     * F10 part 3: A SPLIT CHILD, inside its pre-spawn consumer ({@code MobSplitter}'s {@code adopt} hook, after the
     * selftest's). Offered to every fight; the one whose waves own the parent adopts it. A child of a fight's parent
     * that no fight adopts (that fight's director is stopped, or the parent's token is unknown, or that fight is
     * gone) is REMOVED at once, by {@link #afterSplit}. A parent that is no fight's: untouched, so a split OUTSIDE a fight
     * is exactly what it was.
     */
    public void adoptSplitChild(org.bukkit.entity.LivingEntity parent, org.bukkit.entity.LivingEntity child) {
        if (!parent.getPersistentDataContainer().has(adapters.keys().fightBody,
                org.bukkit.persistence.PersistentDataType.STRING)) return;
        for (FightInstance f : new ArrayList<>(fights.values())) {
            FightWaves.Adoption a = f.adoptSplitChild(parent, child);
            if (a == FightWaves.Adoption.ADOPTED) return;
            if (a == FightWaves.Adoption.REMOVE) {
                unadopted.add(child);
                return;
            }
        }
        // A fight's parent whose fight is gone: its child is no world mob either.
        adapters.log().info("FIGHT wave-adopt parent=" + parent.getUniqueId() + " child=none id=" + child.getUniqueId()
                + " removed=true why=no-fight");
        unadopted.add(child);
    }

    /** F10 part 3: after the split returns (its children now in the world), every child no fight adopted is removed. */
    public void afterSplit() {
        if (unadopted.isEmpty()) return;
        for (org.bukkit.entity.LivingEntity child : unadopted) {
            if (child.isValid()) child.remove();
        }
        unadopted.clear();
    }

    /** Plugin disable or server stop: every fight ends cleanly; an arena's people go home at once. */
    public void onDisable() {
        if (preparing != null) {
            // F9c: an END world made and not yet checked has nobody in it: ended at once.
            worlds.unloadAndDeleteNow(preparing, FightWorlds.folderOf(preparing));
            preparing = null;
        }
        for (ArenaFight a : new ArrayList<>(arenas.values())) {
            arenas.remove(a.fight().id());
            endArena(a, true);
        }
        for (FightInstance f : new ArrayList<>(fights.values())) {
            if (f.running()) f.stop("plugin-disable");
        }
    }
}
