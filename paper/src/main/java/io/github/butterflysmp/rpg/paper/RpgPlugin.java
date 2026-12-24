package io.github.butterflysmp.rpg.paper;

import com.github.retrooper.packetevents.PacketEvents;
import io.github.butterflysmp.rpg.paper.selftest.ScenarioLoader;
import io.github.butterflysmp.rpg.paper.selftest.SelfTestCommand;
import io.github.butterflysmp.rpg.paper.selftest.SelfTestGuard;
import io.github.butterflysmp.rpg.paper.selftest.SelfTestService;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.build.AspectRegistry;
import io.github.butterflysmp.rpg.core.build.FragmentRegistry;
import io.github.butterflysmp.rpg.core.build.PoolRegistry;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.FireCadence;
import io.github.butterflysmp.rpg.core.combat.ManaRegen;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.CompositeHealthListener;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.ShieldDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ShieldRegistry;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.core.mining.OreRegistry;
import io.github.butterflysmp.rpg.core.mining.VeinSizeRegistry;
import io.github.butterflysmp.rpg.core.weapon.AccessoryRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.core.mob.MobElementResolver;
import io.github.butterflysmp.rpg.core.mob.MobRegistry;
import io.github.butterflysmp.rpg.core.recipe.RecipeRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponService;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.ImmobilizePhysics;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.command.MenuCommand;
import io.github.butterflysmp.rpg.paper.command.RpgCommand;
import io.github.butterflysmp.rpg.paper.command.ScreenCommands;
import io.github.butterflysmp.rpg.paper.content.AbilityLoader;
import io.github.butterflysmp.rpg.paper.content.PoolLoader;
import io.github.butterflysmp.rpg.paper.build.StoneCaster;
import io.github.butterflysmp.rpg.paper.build.Stones;
import io.github.butterflysmp.rpg.paper.build.BuildService;
import io.github.butterflysmp.rpg.storage.FileBuildRepository;
import io.github.butterflysmp.rpg.paper.content.MobElementLoader;
import io.github.butterflysmp.rpg.paper.content.MobLoader;
import io.github.butterflysmp.rpg.paper.content.ContentValidator;
import io.github.butterflysmp.rpg.paper.content.ElementLoader;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.StatusLoader;
import io.github.butterflysmp.rpg.paper.content.StatusRegistry;
import io.github.butterflysmp.rpg.paper.content.VisualLoader;
import io.github.butterflysmp.rpg.paper.content.VisualRegistry;
import io.github.butterflysmp.rpg.paper.content.ArmorConsistency;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import io.github.butterflysmp.rpg.paper.content.ShieldLoader;
import io.github.butterflysmp.rpg.paper.content.ToolLoader;
import io.github.butterflysmp.rpg.paper.content.MiningContentLoader;
import io.github.butterflysmp.rpg.paper.content.AccessoryLoader;
import io.github.butterflysmp.rpg.paper.accessory.Accessories;
import io.github.butterflysmp.rpg.paper.accessory.AccessoryService;
import io.github.butterflysmp.rpg.paper.content.RecipeLoader;
import io.github.butterflysmp.rpg.paper.content.RecipeRegistrar;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import io.github.butterflysmp.rpg.paper.health.DamagePopupManager;
import io.github.butterflysmp.rpg.paper.health.PopupEntityIds;
import io.github.butterflysmp.rpg.paper.mining.MiningPack;
import io.github.butterflysmp.rpg.paper.mining.MiningService;
import io.github.butterflysmp.rpg.core.hud.ActionBarHolds;
import io.github.butterflysmp.rpg.core.mining.MiningBook;
import io.github.butterflysmp.rpg.core.mining.RegrowthClock;
import io.github.butterflysmp.rpg.core.mining.SlotRegistry;
import io.github.butterflysmp.rpg.paper.health.MobDeathSystem;
import io.github.butterflysmp.rpg.paper.health.MobNameplateManager;
import io.github.butterflysmp.rpg.paper.health.MobVanillaMirror;
import io.github.butterflysmp.rpg.paper.health.PacketDamagePopupSender;
import io.github.butterflysmp.rpg.paper.health.PacketNameplateSender;
import io.github.butterflysmp.rpg.paper.health.PlayerHealthSystem;
import io.github.butterflysmp.rpg.paper.hud.StatsBarSystem;
import io.github.butterflysmp.rpg.paper.health.HealthRegenSystem;
import io.github.butterflysmp.rpg.paper.listener.RpgListeners;
import io.github.butterflysmp.rpg.paper.menu.Menu;
import io.github.butterflysmp.rpg.paper.menu.MenuIcons;
import io.github.butterflysmp.rpg.paper.packet.ExampleTelegraphListener;
import io.github.butterflysmp.rpg.paper.packet.VanillaCritParticleListener;
import io.github.butterflysmp.rpg.paper.listener.WeaponLeftClickListener;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.paper.scheduler.PaperScheduler;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import io.github.butterflysmp.rpg.paper.vault.VaultService;
import io.github.butterflysmp.rpg.storage.FilePlayerRepository;
import io.github.butterflysmp.rpg.storage.FileVaultRepository;
import io.github.butterflysmp.rpg.storage.FileAccessoryRepository;
import io.github.butterflysmp.rpg.storage.VaultRepository;
import io.github.butterflysmp.rpg.storage.PlayerRepository;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.logging.Level;

public final class RpgPlugin extends JavaPlugin {

    /** Long enough for a flush of everyone online; short enough not to hang a restart. */
    private static final long SHUTDOWN_TIMEOUT_SECONDS = 15;

    /**
     * Everything under this prefix in the plugin jar is shipped as a default on first
     * boot. There is no list. Adding an ability means adding a .yml, and nothing else.
     *
     * This used to be a hardcoded String[] of three paths, which meant the 500th weapon
     * needed a line of Java -- the exact thing CLAUDE.md invariant 2 forbids. The
     * pipeline was intact in the direction the invariant is usually read (an operator
     * drops a .yml into plugins/Rpg/content/ and it loads) and broken in the direction
     * the project needed (shipping that .yml in the jar).
     */
    private static final String CONTENT_PREFIX = "content/";

    /** Ability mana. A full bar in {@link #MANA_REFILL_SECONDS}. Belongs in archetype content later. */
    private static final double MAX_MANA = 100.0;

    /**
     * How long a full bare bar takes to refill: 100 seconds, so the base rate is a round 1 mana/s
     * and reads {@code 5.00/5s} on the stat sheet.
     *
     * <p><b>Rebalanced from 60 in Stats Slice 3.</b> Named rather than inlined so the intent is in
     * one place and the constant below cannot be retuned without the reason moving with it.
     */
    private static final int MANA_REFILL_SECONDS = 100;

    /**
     * The BASE refill rate, per tick.
     *
     * <p><b>Per-tick is canonical; per-second is DERIVED from it</b>
     * ({@code ManaRegen.perSecond(MANA_PER_TICK)}), never the reverse, and the resolver below
     * composes IN TICKS. That is not a style rule -- it is why this is written as one division rather
     * than two.
     *
     * <p><b>The hazard that rule exists for does not show at THIS base, and that is exactly when
     * someone deletes the rule.</b> Slice 2 measured it on the old 60-second base:
     * {@code 100/(60*20)} is {@code 0x1.5555555555555p-4} while {@code (100/60.0)/20.0} is
     * {@code 0x1.5555555555556p-4} -- one ULP apart, {@code ==} false, so reaching the value the
     * other way would have re-rated every player on the server silently. At the 100-second base the
     * two orderings agree exactly ({@code 0x1.999999999999ap-5} either way), because the numbers
     * happen to be kind.
     *
     * <p>They will not always be. The next retune picks a divisor at random as far as this is
     * concerned, so the single-division form and the derive-from-ticks direction stay -- they cost
     * nothing and they are the difference between a rebalance that ships what it says and one that
     * ships a rate nobody chose. {@code ManaRegenTest} keeps the 60-second case as a standing
     * witness for the same reason.
     */
    private static final double MANA_PER_TICK = MAX_MANA / (MANA_REFILL_SECONDS * 20);

    /**
     * STRENGTH'S THREE NUMBERS (the seat's ST2, 2026-12-08), here beside mana's because this is where a resource's base
     * numbers live. BEN, 2026-12-08: "It, like mana, defaults to a 100 cap, but regens much faster. The difference is it
     * doesn't passively regen. It only regens if you haven't attacked for 5 seconds or more. After it starts regening, it
     * takes 5 seconds to fully fill from 0."
     *
     * <p>The cap: "defaults to a 100 cap".
     */
    static final double STRENGTH_MAX = 100.0;

    /** The idle wait, in ticks, from his last attack (or spend) to the first tick of regeneration: "5 seconds or more". */
    static final long STRENGTH_IDLE_TICKS = 100;

    /** Ticks to fill from 0 once regeneration starts: "it takes 5 seconds to fully fill from 0". */
    static final long STRENGTH_FILL_TICKS = 100;

    /** The rate, per tick: the cap over the fill time, one division, so the bar fills in exactly the fill time. */
    static final double STRENGTH_PER_TICK = STRENGTH_MAX / STRENGTH_FILL_TICKS;

    /** The pool's idle delay per resource (ST2): Strength's wait, and none for any other resource. */
    static long idleTicksOf(String resourceId) {
        return ResourceCost.STRENGTH.equals(resourceId) ? STRENGTH_IDLE_TICKS : ResourcePool.NO_IDLE;
    }

    private Scheduler scheduler;
    private Keys keys;
    private AdapterContext adapters;
    private AbilityRegistry abilities;
    private VisualRegistry visuals;
    private StatusRegistry statuses;
    private ElementRegistry elements;
    private EnchantRegistry enchants;
    private PoolRegistry pools;
    /** The timed windows (Solar Divergence part 2, PR 1): built before the stone, ended at disable. */
    private io.github.butterflysmp.rpg.paper.ultimate.UltimateWindowService ultimateWindows;
    /** melee.yml's ultimate_damage_reduction (A6), read at load and bound to the reductions once the adapters exist. */
    private java.util.OptionalDouble meleeUltimateReduction = java.util.OptionalDouble.empty();
    private FragmentRegistry fragments;
    /** The Slingshot's ammunition, content/ammo/ (S2, 2026-12-06). One Loaded line; the slingshot's release reads it. */
    private io.github.butterflysmp.rpg.core.weapon.AmmoRegistry ammo;
    /** S8 (A2): the ammo tooltip's snapshot, published on the main thread, read by the packet thread. */
    private final io.github.butterflysmp.rpg.paper.packet.AmmoTooltipHolder ammoTooltips =
            new io.github.butterflysmp.rpg.paper.packet.AmmoTooltipHolder();
    private AspectRegistry aspects;
    private WeaponRegistry weapons;
    private ShieldRegistry shields;
    private ArmorRegistry armor;
    private ToolRegistry tools;
    // Mining slice 1 (S1-a): loaded and validated only. Nothing reads them in play until S1-b.
    private OreRegistry ores;
    /** The fight files, content/fights/ (PLAN-dragon-fight.md step F4). */
    private java.util.Map<String, io.github.butterflysmp.rpg.paper.content.FightContent> fights = java.util.Map.of();
    /** Convert on arrival: which materials our gear claims (the seat's ruling, 2026-11-20; the brief, part h; armour, tools and shields 2026-12-17). */
    private io.github.butterflysmp.rpg.core.weapon.ArrivalClaims arrivals;
    /** The smithing table's upgrades of minted weapons, content/smithing.yml (the seat's brief, part g). */
    private io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades smithing =
            new io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades(java.util.List.of());
    /** The game-wide damage rules, content/world_damage.yml (PLAN-world-damage.md): Ben's void share and his punch. */
    private io.github.butterflysmp.rpg.paper.content.WorldDamageLoader.Rules worldDamage =
            io.github.butterflysmp.rpg.paper.content.WorldDamageLoader.Rules.none();
    /** Every durable item's maximum by its rarity, content/durability.yml (Ben, 2026-12-19). Loaded once at enable. */
    private io.github.butterflysmp.rpg.core.weapon.DurabilityTable durability;
    /** What repairs what in the anvil screen (content/repair.yml; Ben, 2026-12-19: "Yes, add repair"). */
    private io.github.butterflysmp.rpg.core.anvil.RepairTable repairs;
    /** The dev fixture of steps F4 + F5 (GATE-fight-ring.md), kept for onDisable and the selftest run end. */
    private io.github.butterflysmp.rpg.paper.fight.FightFixtures fightFixtures;
    private VeinSizeRegistry veinSizes;
    private AccessoryRegistry accessoryRegistry;
    /** The cascading loot tables, content/loot/ (PLAN-loot.md). Loaded and logged; since F11 (2026-12-18) the dragon fight's reward rolls its source (lootSource). */
    private java.util.Map<String, io.github.butterflysmp.rpg.paper.content.LootContent> loot;
    /** THE WORLD DROPS' RULES (the seat's loot brief, 2026-12-15), content/loot/world/; published to the service. */
    private java.util.List<io.github.butterflysmp.rpg.core.loot.WorldDropRule> worldDropRules = java.util.List.of();
    private io.github.butterflysmp.rpg.paper.loot.WorldDropService worldDrops;
    /** THE KEY ITEMS (the seat's Eye brief, E1, 2026-12-21): content/keys/, the Eye of Enderman. Loaded once at enable. */
    private io.github.butterflysmp.rpg.core.keyitem.KeyItemRegistry keyItems =
            io.github.butterflysmp.rpg.core.keyitem.KeyItemRegistry.empty();
    private MobRegistry mobs;
    private MobElementResolver mobElements;
    private RecipeRegistry recipes;
    private CraftResultIndex craftResults;
    private CooldownTracker cooldowns;
    private FireCadence fireCadence;
    private ResourcePool resources;
    /** The Skreel Spear's held-Shift pounce (K2, 2026-12-18): built in onEnable, its holds ended in onDisable. */
    private io.github.butterflysmp.rpg.paper.weapon.PounceService pounces;
    /** Levitate's decoys (update 7, O3, 2026-12-21): built in onEnable, every one ended in onDisable. */
    private io.github.butterflysmp.rpg.paper.decoy.DecoyService decoys;

    /** Gunslinger's runs (update 8 piece l, 2026-12-24): built beside the stone that starts them, cleared at disable. */
    private io.github.butterflysmp.rpg.paper.rapidfire.RapidFireService rapidFire;
    private CombatantStats stats;
    private PlayerHealthSystem healthSystem;
    private MobNameplateManager nameplates;
    private io.github.butterflysmp.rpg.paper.hud.SidebarService sidebar;
    private io.github.butterflysmp.rpg.paper.party.PartyService parties;
    /** The party glow (update 7): built with the parties, below the store, so the store's listener reaches it late. */
    private volatile io.github.butterflysmp.rpg.paper.party.PartyGlowService partyGlow;
    private final io.github.butterflysmp.rpg.paper.packet.PartyGlowHolder partyGlows =
            new io.github.butterflysmp.rpg.paper.packet.PartyGlowHolder();
    /** FRIENDS (the seat's brief K6, 2026-12-21): the one live book, loaded once at enable, saved after each change. */
    private io.github.butterflysmp.rpg.paper.friend.FriendService friends;

    /** Pylons and the Rift (the seat's brief of 2026-12-03): the book, the channel and the markers. */
    private io.github.butterflysmp.rpg.paper.waypoint.WaypointService waypoints;
    private StatsBarSystem statsBar;
    private HealthRegenSystem healthRegen;
    private DamagePopupManager popups;
    private MobDeathSystem mobDeath;
    /** The selftest's HURT line (dragon-mobs R3): in the store's composite from the start, bound to the service later. */
    private final io.github.butterflysmp.rpg.paper.selftest.SelfTestDamageTap selfTestDamage =
            new io.github.butterflysmp.rpg.paper.selftest.SelfTestDamageTap();
    /** The fight's landed-hit line (step F9): in the store's composite from the start, bound to the fights later. */
    private final io.github.butterflysmp.rpg.paper.fight.FightHealthTap fightHits =
            new io.github.butterflysmp.rpg.paper.fight.FightHealthTap();
    /** The Phalanx's shot (dragon-mobs step R7a), kept for onDisable: a stop ends every live shot. */
    private io.github.butterflysmp.rpg.paper.health.MobShooter shooter;

    /** The selftest, kept for onDisable: a server stop during a run restores through it (GATE-dragon-knell-4.md). */
    private SelfTestService selfTest;
    private AbilityService abilityService;
    private WeaponService weaponService;
    private ExecutorService storageIo;
    private PlayerRepository repository;
    private ProfileService profiles;
    private io.github.butterflysmp.rpg.paper.souls.SoulsService souls;
    /** The Summoner slice (3b): content/summons, and the service that casts, owns and removes their bodies. */
    private io.github.butterflysmp.rpg.core.summon.SummonRegistry summonDefs = new io.github.butterflysmp.rpg.core.summon.SummonRegistry();
    private io.github.butterflysmp.rpg.paper.summon.SummonService summons;
    /** 4b: "a mob that damaged him", fed from the store's health changes. */
    private io.github.butterflysmp.rpg.core.summon.SummonFeeds summonFeeds;
    /** A4 (2026-12-03): "a mob he hit", the strike's second fact; fed by the store like summonFeeds. */
    private io.github.butterflysmp.rpg.core.combat.PlayerHits playerHits;
    /** A4: the armor set's strike, one clock per wearer, asked by the reconcile pass. */
    private io.github.butterflysmp.rpg.paper.health.ArmorStrikeDriver armorStrikes;
    private VaultRepository vaultRepository;
    private VaultService vaults;
    /** The Catalogue's discoveries (K3): held here for the flush at disable, beside the vault's. */
    private io.github.butterflysmp.rpg.paper.catalogue.DiscoveryService discoveries;
    private PopupEntityIds fakeEntityIds;
    private MiningService mining;
    private Accessories accessories;
    /** One of Us and an ability hit's anger (the seat's G2, P1 to P3, 2026-11-30); built at enable. */
    private io.github.butterflysmp.rpg.paper.accessory.OneOfUsGuard oneOfUs;
    private io.github.butterflysmp.rpg.paper.adapter.AbilityAnger abilityAnger;

    @Override
    public void onEnable() {
        // *** WHICH BUILD IS THIS? FIRST LINE, BEFORE ANYTHING CAN FAIL. ***
        //
        // A boot reading is bound to a jar, and on 2026-09-23 one was credited to the wrong branch
        // because nothing in a log could tell two jars apart: same version string, same content
        // counts, and the only distinguishing symbol was a command that logs nothing. Diagnosing it
        // took the archived logs, the reflog and a jar probe. THIS LINE REPLACES ALL THREE.
        //
        // It is logged FIRST so that a jar which then fails to enable still says what it was.
        getLogger().info("Build: " + buildCommit());
        this.scheduler = new PaperScheduler(this);

        // Every NamespacedKey in the plugin, built once. Never inline at a call site.
        this.keys = new Keys(this);
        // Every menu icon carries keys.menuIcon, so the ammo tooltip's plain rule skips it (the seat's amendment 1 to
        // the icon-tooltip brief, 2026-12-11). Handed over here, before any menu can be built.
        MenuIcons.markWith(keys.menuIcon);

        // The dev-server marker, read ONCE: the selftest's guard, /rpg mining's (the seat's ruling, 2026-11-14), and the
        // loot's dev-only sources and /rpg loot (the seat's queue, item 6) all take this value, so none can disagree
        // about what kind of server this is. Read here, before the content, because the loot load needs it.
        boolean devServer = Boolean.getBoolean(SelfTestGuard.DEV_PROPERTY);

        // L1 and L2 (the seat's Playtest part 2, 2026-12-11): the pack as a file a host can upload, and the server's own
        // pack checked against it. See PackBytes and ServerPackCheck.
        writePackFileAndCheckTheServersPack(devServer);

        // Content: YAML -> definitions. Nothing here is hardcoded in Java.
        // L3 (2026-12-11): OFF a dev server content follows the jar (ContentFollowJar), BEFORE any loader reads it. ON one,
        // and whenever content.follow-jar is false, today's copy-once exactly.
        if (io.github.butterflysmp.rpg.paper.content.ContentFollowJar.enabled(
                getConfig().get(io.github.butterflysmp.rpg.paper.content.ContentFollowJar.KEY), devServer, getLogger())) {
            followJarContent();
        } else {
            saveDefaultContent();
        }

        File contentDir = new File(getDataFolder(), "content");
        this.abilities = new AbilityLoader(getLogger()).loadAll(new File(contentDir, "abilities"));
        this.visuals = new VisualLoader(getLogger()).loadAll(new File(contentDir, "visuals"));
        this.statuses = new StatusLoader(getLogger()).loadAll(new File(contentDir, "statuses"));
        this.elements = new ElementLoader(getLogger()).loadAll(new File(contentDir, "elements"));
        // 3a/3b: content/summons (none ships before PR 5); an entity that is not a Mob is refused, by type, never by name.
        this.summonDefs = new io.github.butterflysmp.rpg.paper.content.SummonLoader(getLogger(), RpgPlugin::isSummonableEntity)
                .loadAll(new File(contentDir, "summons"));
        getLogger().info("Loaded " + summonDefs.size() + " summon(s)");
        // S2 (2026-12-06): the Slingshot's ammunition. One Loaded line, or a Skipping line per bad file (AmmoLoader).
        this.ammo = new io.github.butterflysmp.rpg.paper.content.AmmoLoader(getLogger(), name -> {
                    Material material = Material.matchMaterial(name);
                    return material != null && material.isItem();
                }).loadAll(new File(contentDir, "ammo"));
        // S8 (the seat's A2, 2026-12-07): the ammunition's tooltip lines, built HERE on the main thread from the registry
        // just loaded, and published through the holder's one volatile reference for the packet thread to read.
        ammoTooltips.publish(io.github.butterflysmp.rpg.paper.packet.AmmoTooltipSnapshot.of(ammo));
        // KITS WERE REMOVED (PLAN-build-system.md section 3.2): nothing loads content/kits/ now. See the method.
        warnRetiredKitFiles(new File(contentDir, "kits"));
        // AFTER the abilities, because a pool naming an ability nothing defines is REFUSED, not warned
        // about -- see PoolLoader. One pool per (class, element) cell; the Ability Stone casts its default.
        // Fragments BEFORE the pools, for the abilities' reason: a pool naming a fragment nothing defines
        // is REFUSED (slice 4). Positive-only (ruling 21); the loader names every file it skips.
        this.fragments = new io.github.butterflysmp.rpg.paper.content.FragmentLoader(getLogger(), name -> {
                    Material material = Material.matchMaterial(name);
                    return material != null && material.isItem();
                }).loadAll(new File(contentDir, "fragments"));
        // Aspects are PARSED before the pools (a pool naming an aspect nothing defines, or one whose target it
        // does not offer, is refused) and CHECKED after them: every aspect a pool lists, alone and in every
        // same-target pair, is resolved against its target (section 2.4.1), and a refused one leaves the registry.
        // An aspect's own `element:` (Time Bomb's bottom line, 2026-12-22) must name a loaded element; the elements load above.
        var aspectLoader = new io.github.butterflysmp.rpg.paper.content.AspectLoader(getLogger(),
                id -> elements.find(id).isPresent());
        AspectRegistry parsedAspects = aspectLoader.loadAll(new File(contentDir, "aspects"));
        PoolLoader poolLoader = new PoolLoader(getLogger());
        java.util.function.Supplier<PoolRegistry> loadPools = () -> poolLoader.loadAll(new File(contentDir, "builds"),
                id -> abilities.find(id).isPresent(), id -> fragments.find(id).isPresent(),
                id -> parsedAspects.find(id).map(io.github.butterflysmp.rpg.core.build.AspectDefinition::target),
                // Section 7.3: a BEHAVIOUR fragment's target, so a pool offering one on an ability it lacks is refused.
                id -> fragments.find(id).map(io.github.butterflysmp.rpg.core.build.FragmentDefinition::target));
        this.pools = loadPools.get();
        // B1 (the Melee ultimate's groundwork, 2026-12-15; ST5 widened): an ability costing Strength is kept only if a pool
        // offers it and every pool offering it is class: melee. A refusal leaves the registry, and the pools are loaded again
        // against what is left, so a pool still naming it is refused by name rather than left with a hole.
        AbilityRegistry strengthChecked = new AbilityLoader(getLogger()).refuseStrengthOutsideMelee(abilities, pools);
        if (strengthChecked != abilities) {
            this.abilities = strengthChecked;
            this.pools = loadPools.get();
        }
        // A6: the Melee ultimate's reduction, from melee.yml and nowhere else; bound once the adapters exist.
        this.meleeUltimateReduction = poolLoader.meleeUltimateDamageReduction();
        // status.duration_ticks is allowed only on a status kind TRACED continuous in its duration (slice 5):
        // rooted/freeze (a per-tick countdown) and soaked (the same). Scorch is excluded by the plan; fire and
        // potion hand the duration to vanilla, which was not re-read from the pinned jar, so they stay refused.
        this.aspects = aspectLoader.checkAgainstPools(parsedAspects, pools, abilities::find,
                id -> statuses.find(id).map(def -> def instanceof io.github.butterflysmp.rpg.paper.content.StatusDefinition.Immobilize
                        || def instanceof io.github.butterflysmp.rpg.paper.content.StatusDefinition.Soaked).orElse(false));
        this.weapons = WeaponLoader.resolving(getLogger(), id -> summonDefs.find(id))   // X10: summons load first; since 2026-12-21 each weapon's summon is attached (its tooltip's stat lines)
                .loadAll(new File(contentDir, "weapons"));
        // AFTER the elements: a UNIQUE enchant's element must name a loaded one (the seat's ruling U1, 2026-11-23). AND,
        // since the columns were re-cut (W1, 2026-11-23), AFTER THE WEAPONS: a WEAPON-SPECIFIC enchant's weapon must name
        // a loaded weapon, and its class must be able to match it. Nothing between the elements and here reads the
        // enchants. A dev_ enchant loads only on a dev server. Then Ben's candidate cascade (ruling V3), carried on the
        // registry beside the roster the roll draws from.
        // Since D1 (2026-11-23) the loader is handed the weapons themselves (withWeapons): their class for W1, and their
        // own gestures and quiver for a granted trigger.
        // AND AFTER THE TOOLS (the seat's R3, 2026-12-17): a first-column TOOL enchant (Silk Touch, Fortune) names loaded
        // tools under class: tool (withTools). The tool load reads nothing else loaded here, so it moved up from below the
        // armor load; it logs only warnings, so a clean boot's lines keep their order.
        this.tools = new ToolLoader(getLogger()).loadAll(new File(contentDir, "tools"));
        this.enchants = EnchantLoader.withWeapons(getLogger(), id -> elements.find(id).isPresent(), weapons::find, devServer)
                .withTools(id -> tools.find(id).isPresent())
                .loadAll(new File(contentDir, "enchants"));
        this.enchants.setCandidates(new io.github.butterflysmp.rpg.paper.content.EnchantCandidatesLoader(getLogger())
                .load(new File(contentDir, "enchant_candidates.yml")));
        this.shields = new ShieldLoader(getLogger()).loadAll(new File(contentDir, "shields"));
        // V2 (the Voidren set, 2026-12-19): a summon set bonus naming a summon or an element not loaded refuses its tier by
        // name. The summons and the elements load above, so both are known here.
        this.armor = new ArmorLoader(getLogger(), id -> summonDefs.find(id).isPresent(), id -> elements.find(id).isPresent())
                .loadAll(new File(contentDir, "armor"));
        // AFTER the four other gear kinds, because it refuses an id any of them already holds -- a
        // REFUSAL, not the warning the loops below give the other four. See AccessoryLoader.
        // AFTER the enchants too (the seat's E1, 2026-11-30): an accessory's declared enchant must name a loaded one.
        // D2 (the seat, 2026-11-30): a dev_item accessory loads only on a dev server, by the SAME marker as the dev enchants.
        AccessoryLoader accessoryLoader = new AccessoryLoader(getLogger(), MAX_MANA, enchants::find, devServer);
        this.accessoryRegistry = accessoryLoader.loadAll(
                new File(contentDir, "accessories"),
                id -> weapons.find(id).isPresent() || shields.find(id).isPresent()
                        || armor.find(id).isPresent() || tools.find(id).isPresent());
        // The cascading loot tables (PLAN-loot.md): AFTER every gear kind, because a pool's item id must name one. Loaded
        // and logged; the one thing in the game that rolls them is the dragon fight's reward (F11, 2026-12-18; until then
        // this said "NOTHING in the game rolls them yet").
        // A pool holds only items of its own rarity (the seat's ruling, 2026-11-19), so the loader asks each item's.
        this.loot = new io.github.butterflysmp.rpg.paper.content.LootLoader(getLogger(), id -> {
            java.util.Optional<? extends io.github.butterflysmp.rpg.core.weapon.GearDefinition> g = weapons.find(id);
            if (g.isEmpty()) g = shields.find(id);
            if (g.isEmpty()) g = armor.find(id);
            if (g.isEmpty()) g = tools.find(id);
            if (g.isEmpty()) g = accessoryRegistry.find(id);
            return g.map(io.github.butterflysmp.rpg.core.weapon.GearDefinition::rarity);
        }, devServer, accessoryLoader.devItems()::contains).loadAll(new File(contentDir, "loot")); // D3: no table names a dev item
        // A mob's element must name a loaded element, so elements load first (above) and the mob loader asks.
        this.mobs = new MobLoader(getLogger(), id -> elements.find(id).isPresent(),
                RpgPlugin::soundKnown, k -> org.bukkit.Material.matchMaterial(k) != null)
                .loadAll(new File(contentDir, "mobs"));
        // The vanilla table (PLAN-dragon-mobs.md N2): an Enderman is Void and has no mob file. One resolver answers
        // "the element of this creature": the mob's file, else this table, else none.
        this.mobElements = new MobElementResolver(mobs, new MobElementLoader(getLogger(),
                id -> elements.find(id).isPresent()).load(new File(contentDir, "mob_elements.yml")));
        this.recipes = new RecipeLoader(getLogger()).loadAll(new File(contentDir, "recipes"));
        // Mining (PLAN-mining.md 5.3). Sizes first only for readability: an ore's sizes: are checked
        // against the size registry by ContentValidator.validateMining, not here.
        MiningContentLoader miningLoader = new MiningContentLoader(getLogger());
        this.veinSizes = miningLoader.loadVeinSizes(new File(contentDir, "vein_sizes"));
        this.ores = miningLoader.loadOres(new File(contentDir, "ores"));
        // The dragon fight (PLAN-dragon-fight.md step F4): one Loaded line per fight file, or a Refusing line naming why.
        // F11 (2026-12-18): a fight's reward: names a cascade source, asked of THIS.loot, loaded above (after every gear
        // kind), so the reward is checked against the one loot registry there is.
        this.fights = new io.github.butterflysmp.rpg.paper.content.FightLoader(getLogger(),
                id -> mobs.find(id).isPresent(), RpgPlugin::soundKnown, mobs::find, this::lootSource)
                .loadAll(new File(contentDir, "fights"));
        if (fights.isEmpty()) {
            getLogger().warning("No fights loaded from content/fights -- /rpg fight has nothing to run. "
                    + "Expected 1 (dragon) from dragon.yml.");
        }
        // THE KEY ITEMS (the seat's Eye brief, E1, 2026-12-21): content/keys/, the Eye of Enderman. AFTER the fights (a key
        // names the fight it opens; one no fight file loads is WARNED of, and the key still loads, amendment 2's P1-1, so
        // the world drops that name it still load) and every gear kind (an id a gear item holds
        // is refused), and BEFORE the world drops, which may name one. The world drops moved down here for that reason.
        this.keyItems = new io.github.butterflysmp.rpg.paper.content.KeyItemLoader(getLogger(), name -> {
                    Material material = Material.matchMaterial(name);
                    return material != null && material.isItem();
                }, fights::containsKey, id -> gearDefinition(id).isPresent())
                .loadAll(new File(contentDir, "keys"));
        // THE WORLD DROPS (the seat's loot brief, W1, 2026-12-15): content/loot/world/, one folder below the cascade's
        // files, which LootLoader never reads. Every item, mob type and chest table is asked of what is loaded and of the
        // server; a file naming one it does not know is refused whole, by name.
        this.worldDropRules = new io.github.butterflysmp.rpg.paper.content.WorldDropLoader(getLogger(),
                id -> gearDefinition(id).isPresent() || keyItems.find(id).isPresent(),   // E3: a key item ships too
                accessoryLoader.devItems()::contains,
                RpgPlugin::worldDropMobKnown,
                key -> worldDropChestKnown(key))
                .loadAll(new File(new File(contentDir, "loot"), "world"));
        // The game-wide damage rules (PLAN-world-damage.md): Ben's void share. One Loaded line, or a Refusing line under
        // which the void stays the server's own.
        this.worldDamage = new io.github.butterflysmp.rpg.paper.content.WorldDamageLoader(getLogger())
                .load(new File(contentDir, "world_damage.yml"));
        // Every durable item's maximum, by its rarity (Ben, 2026-12-19: "We need to do a Durability Balance across all
        // items"). One Loaded line. An absent or refused server file is named in one SEVERE line and the jar's own copy is
        // read instead, through the same rules (amendment 2, A2); only a refused jar copy throws, a build defect
        // (DurabilityLoader). Handed to the mints through the AdapterContext below.
        this.durability = new io.github.butterflysmp.rpg.paper.content.DurabilityLoader(getLogger())
                .load(new File(contentDir, "durability.yml"), () -> getResource(CONTENT_PREFIX + "durability.yml"));
        // What repairs what in the anvil screen (Ben, 2026-12-19: "Yes, add repair"; "The item's own material"). One Loaded
        // line; a refused server file is named in one SEVERE line and the jar's own copy is read instead, as durability.yml's
        // is (RepairLoader). Handed to the anvil through the AdapterContext below.
        this.repairs = new io.github.butterflysmp.rpg.paper.content.RepairLoader(getLogger(),
                name -> Material.matchMaterial(name) != null)
                .load(new File(contentDir, "repair.yml"), () -> getResource(CONTENT_PREFIX + "repair.yml"));
        // The smithing table's upgrades of minted weapons, tools and armor (the seat's brief, part g; tools and armor 2026-12-02). One Loaded line, or a Refusing line
        // per bad row; a minted weapon or tool with no upgrade is refused at the table rather than silently lost.
        this.smithing = new io.github.butterflysmp.rpg.paper.content.SmithingLoader(getLogger(),
                id -> weapons.find(id).isPresent(), id -> tools.find(id).isPresent(),
                id -> armor.find(id).map(a -> a.slot().name().toLowerCase(java.util.Locale.ROOT)),
                name -> Material.matchMaterial(name) != null)
                .load(new File(contentDir, "smithing.yml"));
        // Built by BootLines (L4, 2026-12-11), so LiveLoadedLinesTest measures a live server's line before any live boot.
        getLogger().info(io.github.butterflysmp.rpg.paper.content.BootLines.loaded(
                new io.github.butterflysmp.rpg.paper.content.BootLines.Loaded(abilities.size(), visuals.size(),
                        statuses.size(), elements.size(), enchants.size(), pools.size(), fragments.size(),
                        aspects.size(), weapons.size(), shields.size(), armor.size(), tools.size(),
                        accessoryRegistry.size(), mobs.size(), mobElements.tableSize(), recipes.size(), ores.size(),
                        veinSizes.size())));

        // ZERO IS A DEFECT, NOT A QUIET NO-OP. A loader that discovers nothing reads exactly like
        // one that worked, and this is the failure mode CLAUDE.md records twice: getResource on a
        // shaded jar returns a non-null URL whose stream is zero bytes, and on a data folder that
        // is already populated the difference is invisible. Said out loud, at WARNING, because the
        // boot gate's first step is to read this line.
        if (enchants.size() == 0) {
            getLogger().warning("No enchants loaded from content/enchants -- every enchant will "
                    + "render as its raw id, /rpg enchant can grant nothing, and Unbreaking can "
                    + "never appear on a tooltip. Expected at least unbreaking.yml.");
        }

        // The same guard, for the same reason, on the directory this slice adds. content/shields is
        // BRAND NEW, which makes it the most likely of all of them to arrive empty: an existing
        // run/ data folder predates it entirely, and saveResource never overwrites, so the only
        // thing that puts shield.yml on disk is the jar enumeration finding it.
        if (shields.size() == 0) {
            getLogger().warning("No shields loaded from content/shields -- /rpg give can mint none, "
                    + "and blocking will reduce nothing however many shields are held. Expected at "
                    + "least shield.yml.");
        }

        // ONE ID, TWO REGISTRIES. /rpg give resolves weapons before shields, so a shared id would
        // silently make the shield unmintable -- and it would look exactly like the shield having
        // failed to load, which the warning above would then NOT fire for. Neither registry can see
        // the other, so this is the only place the collision is visible.
        for (ShieldDefinition shield : shields.all()) {
            if (weapons.find(shield.id()).isPresent()) {
                getLogger().warning("Shield '" + shield.id() + "' shares its id with a weapon. "
                        + "/rpg give resolves weapons first, so the shield cannot be minted by id. "
                        + "Rename one of the two content files.");
            }
        }


        // And again on content/armor, which this slice adds. Newest directory, same reasoning as
        // shields: an existing run/ data folder predates it entirely, and saveResource never
        // overwrites, so the only thing that puts the six tier files on disk is the jar
        // enumeration finding them. Thirty-two is the expected count -- eight tiers (copper joined
        // 2026-11-25, C1; wither_rot 2026-12-03), four slots -- and a number below that means a tier file was skipped, which
        // its own warning will have said out loud.
        if (armor.size() == 0) {
            getLogger().warning("No armor loaded from content/armor -- /rpg give can mint no armor, "
                    + "every worn piece falls back to vanilla's armor points instead of its authored "
                    + "Defense (A1), and no armor set exists. Expected 32 pieces from eight tier files.");
        }

        // ONE ID, THREE REGISTRIES. /rpg give resolves weapons, then shields, then armor, so a
        // shared id silently shadows whichever comes later -- and that looks exactly like the
        // shadowed piece having failed to load, which the zero-checks above would NOT fire for.
        // No registry can see the others, so this is the only place a collision is visible.
        for (ArmorDefinition piece : armor.all()) {
            if (weapons.find(piece.id()).isPresent()) {
                getLogger().warning("Armor '" + piece.id() + "' shares its id with a weapon. "
                        + "/rpg give resolves weapons first, so the armor piece cannot be minted by "
                        + "id. Rename one of the two content files.");
            }
            if (shields.find(piece.id()).isPresent()) {
                getLogger().warning("Armor '" + piece.id() + "' shares its id with a shield. "
                        + "/rpg give resolves shields first, so the armor piece cannot be minted by "
                        + "id. Rename one of the two content files.");
            }
        }

        // And again on content/tools, which this slice adds. NEWEST directory, so it is the most
        // likely of the four to arrive empty for the reason the shield guard already records: an
        // existing run/ data folder predates it entirely and saveResource never overwrites, so the
        // only thing that puts iron.yml on disk is the jar enumeration finding it. On a populated
        // data folder that failure is invisible; only a FRESH one exposes it.
        //
        // FIVE is the expected count, and the arithmetic is worth stating because it is not a grid:
        // four tiered kinds plus shears, which has no tier at all. A number below five means an
        // ENTRY was skipped -- not the file -- and its own warning will have named it.
        if (tools.size() == 0) {
            getLogger().warning("No tools loaded from content/tools -- /rpg give can mint none, and "
                    + "crafting an iron pickaxe will hand out a plain vanilla one. Note this does "
                    + "NOT break mining: an untagged pickaxe digs exactly as a minted one does, "
                    + "because we pin no attributes. Expected 5 tools from iron.yml.");
        }

        // And again on the two mining directories (PLAN-mining.md 5.3), the NEWEST, so the likeliest
        // to arrive empty on an existing run/ folder for the reason the tools guard records. Mining S2
        // expects four sizes and one ore: small, medium, large, extra_large and iron. A refused entry has already named
        // itself above; these lines say the directory as a whole came up empty.
        if (veinSizes.size() == 0) {
            getLogger().warning("No vein sizes loaded from content/vein_sizes -- no ore patch can be "
                    + "placed. Expected 4 (small, medium, large, extra_large), one file each.");
        }
        if (ores.size() == 0) {
            getLogger().warning("No ores loaded from content/ores -- no ore patch can be placed. "
                    + "Expected 1 (iron) from iron.yml.");
        }

        // ONE ID, FOUR REGISTRIES. /rpg give resolves weapons, then shields, then armor, then
        // tools, so a shared id silently shadows whichever comes later -- and that looks exactly
        // like the shadowed tool having failed to load, which the zero-check above would NOT fire
        // for. No registry can see the others, so this is the only place a collision is visible.
        //
        // Tools resolve LAST, so this loop has three arms where armor's has two. Not symmetry for
        // its own sake: a tool is the one kind that can lose every contest, so it is the one whose
        // collisions most need naming.
        for (ToolDefinition tool : tools.all()) {
            if (weapons.find(tool.id()).isPresent()) {
                getLogger().warning("Tool '" + tool.id() + "' shares its id with a weapon. "
                        + "/rpg give resolves weapons first, so the tool cannot be minted by id. "
                        + "Rename one of the two content files.");
            }
            if (shields.find(tool.id()).isPresent()) {
                getLogger().warning("Tool '" + tool.id() + "' shares its id with a shield. "
                        + "/rpg give resolves shields first, so the tool cannot be minted by id. "
                        + "Rename one of the two content files.");
            }
            if (armor.find(tool.id()).isPresent()) {
                getLogger().warning("Tool '" + tool.id() + "' shares its id with a piece of armor. "
                        + "/rpg give resolves armor first, so the tool cannot be minted by id. "
                        + "Rename one of the two content files.");
            }
        }

        // And again on content/accessories, which the accessories slice adds -- the newest directory,
        // so the likeliest to arrive empty on an existing run/ folder (saveResource never
        // overwrites; boot with --refresh-content). The warning names NO expected count (Update 6 tidy, T2,
        // 2026-12-20): it said "Expected 6" from the accessories slice (three universals, a Quiver, a Scroll and a
        // Gauntlet) long after more shipped. Ten files ship at this head, five Artifacts and five accessories (a
        // live server loads four of them), and the "Loaded ..." line above already prints the count that did load.
        if (accessoryRegistry.size() == 0) {
            getLogger().warning("No accessories loaded from content/accessories -- /rpg give can mint"
                    + " none, and the Equipment screen has nothing to equip.");
        }

        // A2 (2026-11-25): the armor content COVERS the server's armor -- every armor material (bar the turtle
        // helmet, C2) has one piece, and every piece names armor for its slot. Until A1 this compared the
        // authored defense with vanilla's; the authored number is now the Defense, so that comparison ended.
        // This is the only moment the content and the item registry live in the same JVM.
        ArmorConsistency.check(armor, getLogger());

        // A visual_id that resolves to nothing should be found now, by name, not by
        // a player casting the ability in six weeks' time. Registry is only reachable
        // here, with the server up, which is why these arrive as predicates.
        validateContent();

        // WHICH CRAFTED ITEM BECOMES WHICH GEAR. Built once, here, because the crafting preview runs
        // several times a second and a scan per craft would walk every definition on every grid
        // change. Built AFTER the loaders and BEFORE the AdapterContext that carries it.
        //
        // Keyed on craft_result and never on material: materials are contested by design (every
        // sword-shaped weapon leaves material at DEFAULT_MATERIAL), so an index keyed on them would
        // warn forever about correct content and never mint a sword. See CraftResultIndex.
        //
        // AND, since slice 7, which of OUR OWN recipes mints which gear. Two axes, one index:
        // WE DO NOT OWN VANILLA RECIPES, SO THEY ARE IDENTIFIED BY THEIR RESULT.
        // WE OWN OURS, SO THEY ARE IDENTIFIED BY THEIR KEY.
        // The join happens inside build(), so "a recipe mints gear that does not exist" is a
        // decision with a unit test rather than a boot-gate-only one.
        List<GearDefinition> allGear = new ArrayList<>();
        allGear.addAll(weapons.all());
        allGear.addAll(shields.all());
        allGear.addAll(armor.all());
        allGear.addAll(tools.all());
        // FAIL CLOSED (the seat's ruling, 2026-11-20): a claim that is not a material, is not the definition's own
        // material, or has no durability is REFUSED by name here and never indexed; a contested claim is the index's
        // own refusal (neither mints). Shipped content has none of either, and the boot's R0c predicts no Refusing line.
        java.util.Map<String, String> refusedClaims = new ContentValidator(null, null, null, key -> true, key -> true)
                .refusedCraftResults(allGear,
                        name -> Material.matchMaterial(name) != null,
                        name -> {
                            Material material = Material.matchMaterial(name);
                            return material != null && material.getMaxDurability() > 0;
                        });
        refusedClaims.forEach((id, why) -> getLogger().warning("Refusing craft_result on gear '" + id + "': " + why));
        this.craftResults = CraftResultIndex.build(allGear, recipes.all(),
                problem -> getLogger().warning(problem), definition -> refusedClaims.containsKey(definition.id()));

        // THE POSITIVE CONTROL, and it matters as much as the collision warning above. An index that
        // built EMPTY -- a renamed key, a load-order slip, registries not yet populated -- produces
        // exactly the same log as an index with no collisions: silence. Every craft would then stay
        // vanilla and nothing anywhere would say why. So the count that DID register is printed, and
        // a gate row reads this line before anyone starts crafting.
        //
        // THREE NUMBERS, AND THE THIRD IS THE ONLY REAL CONTROL. `size` and `claimed` both derive
        // from the SAME parse: a bug that dropped every armor claim would zero both together and
        // print "1 indexed, 1 claiming" -- internally consistent, and indistinguishable from a
        // server where only the shield opted in. `allGear.size()` comes from the registries instead,
        // so the same bug reads "1 indexed, 1 claiming, of 30" and is wrong at a glance.
        //
        // Same shape as a grep with no positive control: a self-consistent pair proves nothing, and
        // only a number from outside the thing being checked tells a working parse from a dead one.
        // Built by BootLines (the seat's follow-up 4, 2026-11-22), so BootCountLinesTest measures this line before a boot.
        getLogger().info(io.github.butterflysmp.rpg.paper.content.BootLines.mintOnCraft(craftResults, allGear.size()));

        // CONVERT ON ARRIVAL (the seat's ruling, 2026-11-20): the materials our gear claims when a plain item reaches a
        // player, from the craft index (its contests applied; weapons, and armour, tools and shields since 2026-12-17) and the smithing
        // upgrades' results (the netherite sword, and every kind since RULING P). A material two claim is refused by name
        // and claims nothing.
        this.arrivals = io.github.butterflysmp.rpg.core.weapon.ArrivalClaims.build(allGear, craftResults, smithing,
                problem -> getLogger().warning(problem));
        getLogger().info(io.github.butterflysmp.rpg.paper.content.BootLines.convertOnArrival(arrivals));

        // ZERO IS A DEFECT, NOT A QUIET NO-OP -- the same rule the loader counts above follow. Zero
        // here means no crafted item will ever become RPG gear, which in play is indistinguishable
        // from the feature not existing.
        if (craftResults.size() == 0) {
            getLogger().warning("No craft_result claims were indexed -- crafting will never mint RPG "
                    + "gear, and a crafted shield will give ZERO custom protection. Expected at "
                    + "least shield.yml, the armor pieces and the iron tools to claim one.");
        }

        // OUR OWN RECIPES GO ON THE ROSTER, after the index that says which of them mint anything
        // and before the AdapterContext. Nothing enumerates recipes at boot -- RecipeCatalogue is
        // built lazily on the first browser open, precisely so another plugin's onEnable can still
        // register after ours -- so this is safely ahead of every walk.
        RecipeRegistrar.Report registration =
                RecipeRegistrar.registerAll(this, recipes.all(), craftResults, getLogger());

        // FOUR NUMBERS, AND `authored` IS THE CONTROL. It comes from the REGISTRY; the other three
        // come from the registrar's own walk. A registrar that did nothing would otherwise print
        // "0 registered, 0 replaced, 0 refused" -- self-consistent, and identical to a server with
        // no recipe files. "0 registered ... of 1 authored" is wrong at a glance.
        //
        // `replaced` is also the ONLY observable answer to a question the pinned API does not
        // document: what /reload does to recipes we added. On a fresh boot it must be 0. After a
        // /reload, whatever it reads is the fact -- the registration is written so the code is
        // correct either way, and the gate row records the number rather than asserting one.
        getLogger().info(io.github.butterflysmp.rpg.paper.content.BootLines.customRecipes(registration.registered(),
                registration.replaced(), registration.refused(), registration.authored(),
                craftResults.recipesIndexed(), craftResults.recipesDropped()));

        // ZERO IS A DEFECT, NOT A QUIET NO-OP -- the same rule as every count above. content/recipes
        // is BRAND NEW, which makes it the likeliest of all of them to arrive empty: an existing
        // run/ data folder predates the directory entirely and saveResource never overwrites, so the
        // only thing that puts flint_staff.yml on disk is the jar enumeration finding it. Boot with
        // --refresh-content, or this is what you will see.
        if (registration.registered() == 0) {
            getLogger().warning("No custom recipes were registered -- every weapon that is only "
                    + "obtainable by crafting one is unobtainable. Expected at least "
                    + "flint_staff.yml in content/recipes.");
        }

        // The immobilize anchor's drift tolerance -- the one tuning knob, in config.yml so it
        // can be dialled without a rebuild (edit + restart). Clamped so a typo can't break it.
        saveDefaultConfig();
        double anchorDrift = Math.max(0.0, Math.min(2.0,
                getConfig().getDouble("immobilize.anchor-drift-blocks", ImmobilizePhysics.ANCHOR_DRIFT)));
        getLogger().info("Immobilize anchor drift tolerance: " + anchorDrift + " blocks");

        // Custom health: the store is the source of truth; TWO displays ride its HealthChange seam,
        // fanned out by a composite listener -- the player heart bar and the per-viewer mob nameplate.
        // Two-step bind breaks the cycle (the store needs a listener, each display needs the store).
        this.healthSystem = new PlayerHealthSystem(scheduler, keys, weapons, enchants, armor, getLogger());
        this.nameplates = new MobNameplateManager(scheduler, new PacketNameplateSender(), keys, mobs, getLogger());
        // Third display: the per-dealer damage-number popup. Pure seam consumer -- reads amount/dealer
        // off the event, so no bind(stats) and no mob-lifecycle hooks (unlike the nameplate).
        // ONE packet-entity id counter for the popups AND mining's displays (F-M7, the seat's ruling 8).
        this.fakeEntityIds = new PopupEntityIds();
        this.popups = new DamagePopupManager(scheduler, new PacketDamagePopupSender(), elements, fakeEntityIds);
        // Fourth consumer: mob death. Also a pure seam consumer (no bind). Wired LAST so the displays
        // above render the final state before it kills the mob on the reachedZero transition.
        this.mobDeath = new MobDeathSystem(getLogger());
        // F20: a tracked mob's vanilla health mirrors the store after EVERY write (PLAN-mob-scaling.md §7).
        // Before mobDeath, though order does not matter for correctness: the mirror skips the killing
        // change, so it can never revive what mobDeath is about to kill.
        this.summonFeeds = new io.github.butterflysmp.rpg.core.summon.SummonFeeds(org.bukkit.Bukkit::getCurrentTick);   // 4b
        this.playerHits = new io.github.butterflysmp.rpg.core.combat.PlayerHits(org.bukkit.Bukkit::getCurrentTick);   // A4
        this.stats = new CombatantStats(new CompositeHealthListener(
                healthSystem, nameplates, popups, new MobVanillaMirror(), selfTestDamage, fightHits, mobDeath, summonFeeds,
                playerHits,
                // D2' (PLAN-armor-sets.md, 2026-11-25): armor wears on every hit Defense prices; the tracker is read late.
                new io.github.butterflysmp.rpg.paper.health.ArmorWearListener(scheduler, keys, armor, () -> cooldowns),
                // THE PARTY GLOW (update 7): a member's bucket moving recolours his glow. Bound below, with the parties.
                change -> {
                    var glow = partyGlow;
                    if (glow != null) glow.onHealth(change);
                }));
        this.healthSystem.bind(stats);
        this.nameplates.bind(stats);

        // One thread: file writes for a single player must not race each other,
        // and a serialised queue is plenty for milestone-1 storage. Not a daemon
        // thread -- a pending write must finish even if the JVM is winding down.
        //
        // BUILT HERE, ABOVE THE AdapterContext, SINCE THE ACCESSORIES SLICE -- it used to sit with the
        // profile repository below. The accessory store rides on the adapters (see AdapterContext)
        // and needs this executor, so the executor has to exist first. Creating an executor starts
        // no work; nothing is submitted to it until a player joins.
        this.storageIo = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "rpg-storage-io");
            thread.setDaemon(false);
            return thread;
        });

        // The accessory store rides the SAME storageIo as the profile and the vault, for the vault's
        // reason: one serialised queue, and the existing shutdown drain already waits for it. Its own
        // directory beside players/ and vaults/. Every change is written through when it is made, so
        // it needs no flush of its own at shutdown.
        this.accessories = new Accessories(accessoryRegistry,
                new AccessoryService(new FileAccessoryRepository(
                        new File(getDataFolder(), "accessories").toPath(), storageIo), getLogger()),
                keys, enchants);   // E5: a worn enchantable accessory's enchant curve and cap

        // The build store (PLAN-build-system.md section 2.1): one saved loadout per (class, element) cell,
        // in builds/<uuid>.json. The SAME storageIo for the accessories' reason above, and write-through,
        // so it needs no flush of its own at shutdown either.
        BuildService builds = new BuildService(new FileBuildRepository(
                new File(getDataFolder(), "builds").toPath(), storageIo), getLogger());

        // Built once and shared: the adapters' warn-once set must outlive the
        // short-lived BukkitCombatant and PaperCombatWorld instances.
        this.adapters = new AdapterContext(scheduler, keys, visuals, statuses, elements, enchants, getLogger(), stats, anchorDrift, craftResults, weapons, armor, accessories,
                new Stones(keys, pools, abilities, builds, fragments, aspects),
                // /rpg mobtrace's switch, read for PLAYERHIT; nameplates is built above.
                nameplates::tracing,
                // Every durable item's maximum by its rarity (content/durability.yml), read by the four mints.
                durability,
                // What repairs what (content/repair.yml), read by the anvil screen.
                repairs);
        // The nameplate's second bind (Ben's bug report, 2026-12-20): the summon store exists only now, and a body it owns
        // is never given a mob gear score. Before registerEvents and the loaded-mob sweep, so no seed runs without it.
        this.nameplates.bindSummons(adapters.summons());

        // core takes a tick supplier, not Bukkit, so it stays unit-testable.
        this.cooldowns = new CooldownTracker(Bukkit::getCurrentTick);

        // Q7's INSTRUMENT. Same tick source and same shape as the tracker above -- core takes a
        // supplier so the arithmetic is unit-tested with a fake clock; this is the only place the
        // real clock is bound. It records on every weapon fire attempt and is read by /rpg firerate.
        this.fireCadence = new FireCadence(Bukkit::getCurrentTick);

        // THE PLUME'S DRAW STATE WAS HOISTED HERE AND HAS GONE BACK TO THE LISTENER.
        //
        // It was hoisted for exactly one reason: /rpg drawsound retuned the tick's sound key and
        // RpgListeners read it, so the two had to hold the SAME instance. That command was deleted
        // on its own trigger when the sound was ruled, leaving ONE holder -- so the object is
        // listener-scoped again, built in RpgListeners beside meleeHits and damageWindow.
        //
        // Left hoisted it would have kept a justification naming a command that no longer exists,
        // which is the falsified-comment defect this project treats as worse than no comment.

        // THE PER-PLAYER CEILING: the base pool plus whatever Mana Bank the player is wearing.
        //
        // Scoped to DEFAULT_RESOURCE deliberately. The pool is keyed by (owner, resourceId) and
        // promises "mana, and whatever else content asks for", so a resolver that ignored the id
        // would raise the ceiling on every future resource at once.
        //
        // TOTAL by construction: maxManaBonusValue returns 0.0 for an untracked combatant rather
        // than throwing the way max(id) does, so this can be called from inside a cast -- on
        // whatever thread is casting, for a mob firing a costed trigger -- without a tracks() guard.
        //
        // MAX_MANA stays the BASE and stays here, because NEXT.md records it becoming archetype
        // content later; the stat holds only the part gear contributes.
        //
        // THE PER-PLAYER RATE joins it in Stats Slice 2, same shape and same scoping. The stat is in
        // mana per SECOND (matching Health Regen, and matching what a player reads), so the bonus is
        // converted and ADDED TO THE PER-TICK BASE rather than the sum being converted -- see
        // MANA_PER_TICK above for the ULP that makes those two different numbers. With no bonus,
        // ManaRegen.perTick(0.0) is exactly 0.0 and x + 0.0 == x, so an unenchanted player's rate is
        // bit-for-bit what shipped before this slice.
        // SOULS (the seat's S1 and S2, 2026-11-28): the ceiling is his max-souls stat (the Undead element's base plus Soul
        // Bank), whole numbers; the rate is 0: souls never regenerate and never drain. An owner with no souls entry reads 0
        // (ResourcePool.startsEmpty), never this ceiling.
        this.resources = new ResourcePool(Bukkit::getCurrentTick,
                (owner, resourceId) -> ResourceCost.DEFAULT_RESOURCE.equals(resourceId)
                        ? MAX_MANA + stats.maxManaBonusValue(owner)
                        : ResourceCost.SOULS.equals(resourceId)
                        ? stats.maxSoulsValue(owner)
                        : ResourceCost.STRENGTH.equals(resourceId)
                        ? STRENGTH_MAX
                        : MAX_MANA,
                (owner, resourceId) -> ResourceCost.DEFAULT_RESOURCE.equals(resourceId)
                        ? MANA_PER_TICK + ManaRegen.perTick(stats.manaRegenBonusValue(owner))
                        : ResourceCost.SOULS.equals(resourceId)
                        ? 0.0
                        : ResourceCost.STRENGTH.equals(resourceId)
                        ? STRENGTH_PER_TICK
                        : MANA_PER_TICK,
                // ST2 (2026-12-08): Strength waits STRENGTH_IDLE_TICKS from its last write before it refills; every other
                // resource refills from the tick after it is written, as before.
                RpgPlugin::idleTicksOf);
        this.abilityService = new AbilityService(abilities, cooldowns, resources);
        // CHRONOS'S TRACE (the seat's T8, 2026-11-28): EVERY cooldown the service starts, reduced or not, while trace is
        // on (/rpg mobtrace, the selftest's `trace: on`). Called on the caster's own thread, inside resolve.
        this.abilityService.onCooldownStart((caster, key, start) -> {
            if (!adapters.mobTrace().getAsBoolean()) return;
            org.bukkit.entity.Player who = Bukkit.getPlayer(caster);
            getLogger().info(start.line(who == null ? caster.toString() : who.getName(), key, Bukkit.getCurrentTick()));
        });
        // The reconcile loop pins the pool's current value when a max-mana modifier changes, so it
        // needs the pool. A second bind rather than a constructor param because the pool is built
        // AFTER the health system -- the same cycle-breaking two-step bind(stats) already uses.
        this.healthSystem.bindResources(resources);
        // A weapon trigger fires through the same cooldown/mana machinery, gate-free.
        this.weaponService = new WeaponService(abilityService);

        // The action-bar HUD reads the three stores; it owns no state beyond its per-player loops.
        // adapters is the fourth argument as of 2026-09-24, for the quiver field: keys() to read the
        // held item's magazine and weapons() to resolve its definition. Built with the AdapterContext,
        // well above this -- said because a reader checking whether that ordering holds should not
        // have to look. (This named "line 444" until the accessories slice moved it; a section, not
        // a line, is what survives an insertion above it.)
        // Mining S1-c: ONE set of action-bar holds, shared by the bar that draws and the notices that take it. Since
        // 2026-12-12 (the notice-holds brief's H1) it is the one door's, adapters.notices(): every action-bar notice is
        // sent through that door and held. In memory; a hold ends on quit.
        ActionBarHolds<net.kyori.adventure.text.Component> actionBarHolds = adapters.notices().holds();
        this.statsBar = new StatsBarSystem(scheduler, stats, resources, adapters, actionBarHolds,
                Bukkit::getCurrentTick);
        // L2 of the cooldown-lines brief (2026-12-12): a cooldown line sent through the door starts its live refresh here.
        adapters.notices().bindLive(statsBar::startLive);

        // Passive health regeneration: its own per-player loop, on its own clock. See the class
        // javadoc for why it is not folded into the reconcile loop that already visits everyone.
        this.healthRegen = new HealthRegenSystem(scheduler, stats, getLogger());

        // storageIo is built above the AdapterContext -- see the note there.
        this.repository = new FilePlayerRepository(
                new File(getDataFolder(), "players").toPath(), storageIo);
        this.profiles = new ProfileService(repository, getLogger(), System::currentTimeMillis);
        // THE NEXUS MIRROR (2026-11-22): on the stats bar's beat, on the player's thread. The star-off warning that ran
        // beside it went with the off state (S9, 2026-12-06: the Nexus is always on).
        this.statsBar.bindBeat(player -> {
            // RULING M (2026-11-22): the Nexus item heals FIRST, so the redraw below draws the mirror on it this beat.
            io.github.butterflysmp.rpg.paper.nexus.NexusHealing.healIfMissing(player, adapters.keys(), profiles,
                    line -> getLogger().info(line));
            io.github.butterflysmp.rpg.paper.nexus.NexusMirror.redraw(player, adapters);
        });
        // The reconcile loop reads each player's accessories and their PROFILE class (ruling A1), and
        // both exist only from here -- the same late-bind the store and the pool already use.
        this.healthSystem.bindAccessories(accessories, profiles);
        // And the current cell's fragments (slice 4), read through the same Stones the stone casts from.
        this.healthSystem.bindFragments(adapters.stones());
        // LOGIN HEALTH (the seat's H1 to H3, 2026-12-03; BEN: "B, what you log out with"): restored once per join and
        // once per respawn by the loop above, and saved at every save of his profile through the live fields. ALWAYS
        // LOGGED, not under /rpg mobtrace: one line per join or respawn, and a gate reads it without typing anything.
        io.github.butterflysmp.rpg.paper.health.HealthArrivals healthArrivals = new io.github.butterflysmp.rpg.paper.health.HealthArrivals(
                stats, profiles, getLogger()::info, Bukkit::getCurrentTick, resources);   // M5: his mana in the same restore
        this.healthSystem.bindArrivals(healthArrivals);
        profiles.bindLiveFields(healthArrivals::liveFields);
        // A LEVEL-UP, TOLD TO THE WHOLE SERVER (Ben, 2026-12-19): the line by the server's broadcast, the sound to him
        // alone, one LEVELUP trace line. Always logged: one line per level-up, and a gate reads it without typing anything.
        profiles.bindLevelUps(new io.github.butterflysmp.rpg.paper.profile.LevelUpAnnouncer(
                io.github.butterflysmp.rpg.paper.profile.LevelUpAnnouncer.bukkit(), getLogger()::info, Bukkit::getCurrentTick));
        // THE TIMED SAVE'S PULLS (the seat's S1, 2026-12-11): his live souls and his quiver into the cache before a flush
        // writes, by the calls his quit makes, forgetting nothing. The souls service is read at each flush (it is bound
        // into the health system above).
        profiles.bindFlushPulls(id -> healthSystem.souls().ifPresent(s -> s.pull(id)), id -> adapters.quivers().pull(id));
        // HIS QUIVER (the seat's Q5, 2026-12-07): seeded from his profile's count, and put back into it at a quit or a stop.
        adapters.quivers().bind(io.github.butterflysmp.rpg.paper.weapon.PlayerQuivers.Profiles.over(profiles));
        // RADIANT PULSE (the Healing Tome's, an enchant since 2026-12-01): one clock per wearer, started and stopped by the
        // reconcile pass's own accessory reading, and re-checked at each pulse through the same function. It reads the
        // enchants as loaded now, and the summon store to know a summon. Traced under /rpg mobtrace.
        io.github.butterflysmp.rpg.paper.accessory.TomePulses tomePulses = new io.github.butterflysmp.rpg.paper.accessory.TomePulses(
                scheduler, stats, adapters.summons(), id -> this.adapters.enchants().find(id), getLogger(), adapters.mobTrace(),
                Bukkit::getCurrentTick, healthSystem::accessoryContributionsFor);
        tomePulses.bindAllegiance(adapters.allegiance());   // A5: his party and its summons only (bound below, with parties)
        this.healthSystem.bindTomePulses(tomePulses);
        // THE ARMOR SET'S STRIKE (the Wither Rot brief, A4 to A6, 2026-12-03): one clock per wearer, asked by the same
        // reconcile pass with that pass's one reading of the four slots. Deals through the adapters' handles; traced under
        // /rpg mobtrace (ARMORSTRIKE).
        this.armorStrikes = new io.github.butterflysmp.rpg.paper.health.ArmorStrikeDriver(adapters, playerHits,
                Bukkit::getCurrentTick);
        this.healthSystem.bindArmorStrikes(armorStrikes);
        // THE BLINK (the Blink Tome, 2026-11-26): one check clock per wearer, started and stopped by the same reading; its
        // state is the engine's (adapters.blinked()), and it is the guard every target choice asks and the sink every attack
        // tells. Traced under /rpg mobtrace. The random source is the server's own, unseeded.
        io.github.butterflysmp.rpg.paper.accessory.BlinkTomes blinkTomes = new io.github.butterflysmp.rpg.paper.accessory.BlinkTomes(
                scheduler, adapters.keys(), adapters.blinked(), id -> this.adapters.enchants().find(id), getLogger(),
                adapters.mobTrace(), Bukkit::getCurrentTick, healthSystem::accessoryContributionsFor,
                new java.util.SplittableRandom());
        this.healthSystem.bindBlinkTomes(blinkTomes);

        // SOULS (the seat's brief, 2026-11-28): the live value in the pool, stored in his profile; the loop converges
        // the two stats and seeds the pool, and the death system hands its ONE credited killer to the gain. Traced under
        // /rpg mobtrace (the selftest's `trace: on`).
        this.souls = new io.github.butterflysmp.rpg.paper.souls.SoulsService(stats, resources, profiles,
                getLogger()::info, adapters.mobTrace(), Bukkit::getCurrentTick);
        this.healthSystem.bindSouls(souls);
        // U4 (the seat, 2026-11-29): a cast's souls (Hunger) through the same service, gained, capped and stored as a kill's.
        adapters.souls().bind(souls::grant);
        // HAZE (the seat's brief of 2026-12-23): built before the kill seam that calls it; its forget pass is the Blink's own.
        // The decoys are asked lazily: that service is built just below.
        io.github.butterflysmp.rpg.paper.haze.HazeService haze = new io.github.butterflysmp.rpg.paper.haze.HazeService(
                scheduler, adapters.hazed(), adapters.blinked(),
                id -> this.decoys == null ? java.util.Optional.empty() : this.decoys.states().state(id),
                adapters.summons(), adapters.keys().summonOwner,
                p -> io.github.butterflysmp.rpg.paper.haze.HazeItems.mainHand(p, adapters.keys(), this.weapons, this.adapters.enchants()),
                p -> blinkTomes.forgetAround(p, p.getLocation(), "HAZE"),
                io.github.butterflysmp.rpg.paper.haze.HazeService.Invisibility.BUKKIT, getLogger()::info, Bukkit::getCurrentTick);
        this.healthSystem.bindHaze(haze);
        // MANA SIPHON (the seat's brief of 2026-12-22, M4): the ONE credited-kill hook is now the three in a fixed order, the
        // souls' first exactly as before, then Mana Siphon's, then Haze's (2026-12-23), on the same thread; one's exception does
        // not starve the others.
        this.mobDeath.bindCreditedKill(io.github.butterflysmp.rpg.paper.health.CreditedKills.inOrder(getLogger(),
                new io.github.butterflysmp.rpg.paper.souls.SoulKills(stats, adapters.summons(),
                        adapters.keys().summonOwner, souls, getLogger()::info, adapters.mobTrace(), Bukkit::getCurrentTick),
                new io.github.butterflysmp.rpg.paper.mana.ManaKills(adapters.summons(), adapters.keys().summonOwner,
                        io.github.butterflysmp.rpg.paper.mana.ManaKills.mainHand(adapters.keys(), () -> this.weapons,
                                () -> this.adapters.enchants()),
                        resources, () -> java.util.concurrent.ThreadLocalRandom.current().nextDouble(), getLogger()::info,
                        Bukkit::getCurrentTick), haze));   // HAZE (2026-12-23): the third hook, by the same two reads

        // ONE OF US (the seat's G2 as amended, G2a to G2f): a named rule of the ONE target guard (asked at the one listener,
        // RpgListeners.onHiddenTarget), and the Fire Resistance pass the reconcile loop runs. Traced under /rpg mobtrace.
        this.oneOfUs = new io.github.butterflysmp.rpg.paper.accessory.OneOfUsGuard(healthSystem::accessoryContributionsFor,
                getLogger(), adapters.mobTrace(), Bukkit::getCurrentTick);
        this.healthSystem.bindOneOfUs(oneOfUs);
        // V5 (the Voidren set, 2026-12-19): a third named rule, a summon that cannot be hurt is hidden from every mob.
        // LEVITATE (update 7, O5, 2026-12-21): a fourth named rule, a player whose decoy runs is hidden from, and refused to,
        // every ordinary mob; a boss may still take him.
        this.decoys = new io.github.butterflysmp.rpg.paper.decoy.DecoyService(adapters,
                new io.github.butterflysmp.rpg.core.ability.DecoyStates());
        adapters.targetGuard().bind(io.github.butterflysmp.rpg.paper.adapter.TargetGuard.all(blinkTomes, oneOfUs,
                io.github.butterflysmp.rpg.paper.adapter.TargetGuard.unhurtableSummons(adapters.summons()), decoys));
        // O8: every ACCEPTED cast ends his decoy unless a Summoner weapon's trigger fired it. The second accept listener,
        // which says whether a weapon fired the cast; the Blink's one above is untouched.
        this.abilityService.onCastAcceptedBy((caster, ability, weaponTrigger) -> decoys.onAcceptedCast(caster, weaponTrigger));
        // HAZE (H3 and H4, 2026-12-23): a fifth named rule, a hazed player is refused to every mob, bosses included; and his
        // attack ends it as it ends the Blink. The Blink FIRST: its end may give back what is left of Haze's effect, which
        // Haze's end then takes off.
        adapters.targetGuard().also(haze);
        adapters.attacks().bind(blinkTomes);
        adapters.attacks().also(haze);
        // B4 (the seat, 2026-12-01): THE ONE PLACE A CAST ENDS THE INVISIBILITY: every cast the ability service ACCEPTS (a
        // weapon trigger or a stone, active or ultimate, a recast's follow-up), unless its cast type declares it does not (the
        // summon whistle's two, CastSpec.endsBlink). A refused cast is never told. On the caster's own thread; a mob's cast
        // finds no player and does nothing.
        this.abilityService.onCastAccepted((caster, ability) -> {
            if (!ability.cast().endsBlink()) return;
            org.bukkit.entity.Player who = Bukkit.getPlayer(caster);
            if (who != null) adapters.attacks().attacked(who, io.github.butterflysmp.rpg.core.accessory.Blinks.EndReason.CAST);
        });
        // AN ABILITY HIT'S PROVOCATION (the seat's P1 to P3): MobTargets.set tells it; the listeners and onDisable apply its
        // pending clears. Traced under /rpg mobtrace.
        this.abilityAnger = new io.github.butterflysmp.rpg.paper.adapter.AbilityAnger(scheduler, adapters.keys(), getLogger(),
                adapters.mobTrace(), Bukkit::getCurrentTick);
        adapters.provocation().bind(abilityAnger::record);

        // The vault rides the SAME storageIo, and that is the design rather than reuse for its own
        // sake. One serialised queue means a player's profile write and their vault write cannot
        // race each other, and the existing drain below already waits for both -- so the vault needs
        // no shutdown machinery of its own.
        //
        // Its own DIRECTORY, beside players/ rather than inside it: a vault is a separate file with
        // a separate schema line, and anything that ever scans players/ should not have to filter.
        this.vaultRepository = new FileVaultRepository(
                new File(getDataFolder(), "vaults").toPath(), storageIo);
        this.vaults = new VaultService(vaultRepository, getLogger());

        // THE CATALOGUE (the seat's brief K3, 2026-12-03): each player's discoveries in discoveries/<uuid>.json, beside
        // vaults/, on the SAME storageIo for the vault's reason; write-through, flushed at disable like the vault. The
        // listing is derived once from the five registries, which are immutable after load.
        this.discoveries = new io.github.butterflysmp.rpg.paper.catalogue.DiscoveryService(
                new io.github.butterflysmp.rpg.storage.FileDiscoveryRepository(
                        new File(getDataFolder(), "discoveries").toPath(), storageIo), getLogger());
        java.util.List<io.github.butterflysmp.rpg.core.weapon.GearDefinition> catalogueGear = new java.util.ArrayList<>();
        catalogueGear.addAll(weapons.all());
        catalogueGear.addAll(armor.all());
        catalogueGear.addAll(shields.all());
        catalogueGear.addAll(tools.all());
        catalogueGear.addAll(accessoryRegistry.all());
        adapters.catalogue().bind(new io.github.butterflysmp.rpg.paper.catalogue.Catalogue(catalogueGear,
                elements.all().stream().map(io.github.butterflysmp.rpg.paper.content.ElementDefinition::id).toList(),
                smithing, discoveries, keys, scheduler, getLogger()));
        getLogger().info("Catalogue: " + adapters.catalogue().get().map(c -> c.listing().size()).orElse(0)
                + " entries listed of " + catalogueGear.size() + " gear definitions");

        // FRIENDS (the seat's brief K6, 2026-12-21): ONE server-wide file, friends.json, beside players/, on the SAME
        // storageIo for the vault's reason (one ordered queue, drained at disable, so the last book made is the last
        // written). Loaded here, once, before any player can join; a bad file is set aside and said in one loud line.
        this.friends = new io.github.butterflysmp.rpg.paper.friend.FriendService(
                new io.github.butterflysmp.rpg.storage.FileFriendRepository(
                        new File(getDataFolder(), "friends.json").toPath(), storageIo),
                getLogger(), io.github.butterflysmp.rpg.paper.party.PartyService::name);
        friends.load(SHUTDOWN_TIMEOUT_SECONDS);

        // THE registerEvents CALLS LIVE HERE AND NOWHERE ELSE: this one, and WeaponLeftClickListener's beside it. That one
        // is a class of its own by the seat's ruling (b) on S1 (2026-12-04, the 26.3 update), which kept it out of
        // RpgListeners. Until then this read "the one and only registerEvents call"; one registration POINT is the rule.
        //
        // HELD IN A LOCAL SINCE SLICE 10, because /menu needs the SAME RecipeCatalogue this builds.
        // A second instance would be a second lifetime cache -- see recipeCatalogue()'s javadoc.
        // The Ability Stone's input side. Built here, not beside Stones, because it needs the ability
        // service and the profiles, which do not exist when AdapterContext is built.
        // THE TIMED WINDOW (Solar Divergence part 2, W1 to W6, 2026-12-15): the stone opens it and asks it first.
        this.ultimateWindows = new io.github.butterflysmp.rpg.paper.ultimate.UltimateWindowService(adapters, elements);
        // GUNSLINGER (update 8 piece l, 2026-12-24): the timed faster draw and crossbow fire, started by the stone.
        this.rapidFire = new io.github.butterflysmp.rpg.paper.rapidfire.RapidFireService(adapters);
        StoneCaster stoneCaster = new StoneCaster(abilityService, adapters, profiles, cooldowns, adapters.stones(),
                ultimateWindows, decoys, rapidFire);
        // Mining slice 1 (PLAN-mining.md 5.4). Slots, patches and regrowth clocks are IN MEMORY and lost
        // on restart (the seat's ruling 4). The join toggle reads config with a false default, because
        // saveDefaultConfig never rewrites an existing run/ config.yml.
        this.mining = new MiningService(getLogger(), scheduler, ores, veinSizes, new SlotRegistry(),
                new MiningBook(new RegrowthClock(Bukkit::getCurrentTick), new java.util.SplittableRandom(),
                        Bukkit::getCurrentTick),
                new MiningPack(getLogger()), fakeEntityIds,
                getConfig().getBoolean("mining.dev-pack-on-join", false), adapters.notices());
        // /rpg selftest (PLAN-selftest.md). Built before the listeners, which hand it the quit. Its one line
        // says whether the dev marker reached this JVM and how many scenarios the jar carries; GATE-selftest.md
        // R0d reads it, and a refused scenario follows it as a WARN, by name.
        // The dev-server marker was read ONCE, before the content (see there); the selftest's guard and /rpg mining's
        // take that value.
        // THE KNELL'S BEAM (dragon-mobs step R5): one loop per beam mob, started and stopped by RpgListeners' add and
        // remove handlers. this.mobs is read at each mob's appearance (reloadable). java.util.Random is thread-safe,
        // so one instance serves every Knell's own thread.
        io.github.butterflysmp.rpg.paper.health.MobBeamer beams = new io.github.butterflysmp.rpg.paper.health.MobBeamer(
                () -> this.mobs, adapters,
                io.github.butterflysmp.rpg.core.mob.BeamCycle.uniform(new java.util.Random()));
        // THE KNELL'S TELEPORT (dragon-mobs step R6): told of each beam HIT by the beamer, and of each removal.
        io.github.butterflysmp.rpg.paper.health.MobTeleporter teleports = new io.github.butterflysmp.rpg.paper.health.MobTeleporter(
                () -> this.mobs, adapters,
                io.github.butterflysmp.rpg.core.mob.BeamTeleport.uniform(new java.util.Random()));
        beams.addListener(teleports);
        // THE PHALANX'S SHOT (dragon-mobs step R7a): one loop per Phalanx, and the sink every handle of ours asks first.
        shooter = new io.github.butterflysmp.rpg.paper.health.MobShooter(() -> this.mobs, adapters);
        ((io.github.butterflysmp.rpg.paper.adapter.ShotSink.Late) adapters.shots()).bind(shooter);
        shooter.clearShotTeam();   // C4 (step R7b): a crash's leftover team entries go
        // THE PHALANX'S ONE-HIT SHIELD (step R7b): the sink every handle of ours asks after the shot's.
        // THE SKREEL AND ITS MOUNT (dragon-mobs step R8): one loop per pair, on the mount; made by the one spawn path.
        io.github.butterflysmp.rpg.paper.health.MobPouncer pouncer = new io.github.butterflysmp.rpg.paper.health.MobPouncer(
                () -> this.mobs, adapters);
        // Levitate's lure raises no target event (MobTargets.set), so it asks the two event rules that refuse a mob ANY
        // target here: a Phalanx's shot and a paired Skreel (onShotTargeted, onPairTargeted).
        decoys.bindRefusals(e -> shooter.isShot(e) || pouncer.blocksTarget(e));
        ((io.github.butterflysmp.rpg.paper.adapter.ShieldSink.Late) adapters.shields()).bind(
                new io.github.butterflysmp.rpg.paper.health.MobShielder(() -> this.mobs, keys, getLogger()));
        // THE PHAGE'S OWN FUSE (the void implosion's Part C, the seat's route (b)): one loop per Phage, started and
        // stopped by RpgListeners' add and remove handlers. Its self-check names the swell packet's index; R0 reads it.
        io.github.butterflysmp.rpg.paper.health.PhageFuser fuser = new io.github.butterflysmp.rpg.paper.health.PhageFuser(
                this, () -> this.mobs, adapters);
        String swellCheck = fuser.selfCheck();
        if (swellCheck.startsWith("UNVERIFIED")) getLogger().warning(swellCheck); else getLogger().info(swellCheck);
        selfTest = new SelfTestService(adapters, profiles, resources, nameplates, mining, getLogger(),
                buildCommit(), devServer, ScenarioLoader.load(this::getResource), mobElements,
                // The SPAWN step spawns through /rpg spawn's own path; this.mobs is read at call time (reloadable).
                (p, mob, stage, gs, preAdd) -> io.github.butterflysmp.rpg.paper.command.RpgCommand.spawnFor(
                        p, mob, this.mobs, adapters, gs, stage, preAdd), beams, teleports, shooter, pouncer, fuser,
                fireCadence, this);
        selfTest.bindSouls(souls);   // S5: the run's snapshot captures and restores his souls
        healthSystem.arrivals().ifPresent(selfTest::bindArrivals);   // H6: a run holds his saved health
        selfTestDamage.bind(selfTest);
        // The dev fight fixture (GATE-fight-ring.md). The fight file is read at each start, so a reload is picked up.
        fightFixtures = new io.github.butterflysmp.rpg.paper.fight.FightFixtures(adapters,
                () -> java.util.Optional.ofNullable(this.fights.get(
                        io.github.butterflysmp.rpg.paper.fight.FightFixtures.FIGHT_ID)),
                () -> this.mobs, profiles,
                new io.github.butterflysmp.rpg.paper.fight.FightWorlds(adapters.scheduler(), getLogger()),
                new File(getDataFolder(), "arenas").toPath(),   // its revive line holds through adapters.notices()
                pouncer);   // update 7 (the seat's R1, 2026-12-21): a fight's waves hand Skreel pairs their hunt target
        fightFixtures.bindRewardGear(this::gearDefinition);   // F11: the reward's rolled id, minted as /rpg give mints it
        // PYLONS AND THE RIFT (the seat's brief of 2026-12-03): the one book and the one channel, in memory. The store's ear
        // feeds the fight AND the channel (W3: any damage taken ends his channel, whatever dealt it).
        this.waypoints = new io.github.butterflysmp.rpg.paper.waypoint.WaypointService(adapters, resources,
                nameplates::tracing);   // its channel line holds through adapters.notices()
        adapters.waypoints().bind(waypoints);
        fightHits.bind(change -> {
            fightFixtures.onHealthChange(change);
            waypoints.onHealthChange(change);
        });
        // THE RIFT (the seat's ruling (b)): its traveller goes in by enter's own path; /rpg fight enter is refused while one
        // is open; its instance's end, by any route, takes it.
        waypoints.bindRiftDoor((p, withDragon, mayStart, done) -> fightFixtures.enterByRift(p, withDragon, mayStart, e -> done.accept(
                switch (e) {
                    case io.github.butterflysmp.rpg.paper.fight.FightFixtures.Entry.Entered x ->
                            new io.github.butterflysmp.rpg.paper.waypoint.WaypointService.Arrival.Entered(x.instance(), x.at());
                    case io.github.butterflysmp.rpg.paper.fight.FightFixtures.Entry.Refused r ->
                            new io.github.butterflysmp.rpg.paper.waypoint.WaypointService.Arrival.Refused(r.line());
                })));
        fightFixtures.bindRiftOpen(() -> waypoints.book().rift().isPresent());
        fightFixtures.bindEnded(waypoints::instanceEnded);
        selfTest.bindAttackNames(fightFixtures::attackNameFor); // F9b: a HURT from a fight's dragon names its attack
        // THE ORPHAN SWEEP (step F8b): a fight world a crash left behind is deleted, if and only if it passes all four
        // of FightFolders' tests; every refusal is logged and the folder left alone. It must never stop the enable.
        try {
            fightFixtures.sweepOrphans();
        } catch (RuntimeException e) {
            getLogger().warning("FIGHTWORLD sweep failed and was skipped: " + e);
        }
        // Every selftest run's end stops a fixture a row left running, so an aborted row cannot leave him struck.
        selfTest.bindFightStop(() -> fightFixtures.running() ? fightFixtures.stop("selftest-run-end") : null);
        selfTest.bindFightRunning(fightFixtures::running);
        getLogger().info(selfTest.enableLine());
        selfTest.refusals().forEach(getLogger()::warning);
        this.summons = new io.github.butterflysmp.rpg.paper.summon.SummonService(adapters, () -> summonDefs, profiles, armor,
                summonFeeds, resources);   // R14: the ride notice holds the one action bar, through adapters.notices(); A4: the mana pool Arcane Battery reads
        // H6 (the Beehive, 2026-12-22): a hive's lure asks Levitate's own refusal (a shot, a paired Skreel), read through
        // the decoy service, which holds it.
        summons.bindLureRefusals(e -> this.decoys != null && this.decoys.refusesAnyTarget(e));
        // V4 (the Voidren set, 2026-12-19): an armour set's kept summon, asked by the same reconcile pass as the strike,
        // spawning through the summon service's one spawn path. Bound here, after the service it needs.
        this.healthSystem.bindArmorSummons(new io.github.butterflysmp.rpg.paper.summon.ArmorSummonDriver(adapters, summons,
                () -> summonDefs, armor));
        // D7's BACKSTOP and D1(a)'s goal guard, every SummonBackstop.PERIOD_TICKS (20), self-rescheduling on the global
        // scheduler while the plugin is enabled. FOLIA DEBT: it reads bodies by id off their regions; correct on Paper today.
        Runnable[] summonBackstop = new Runnable[1];
        summonBackstop[0] = () -> {
            if (!isEnabled()) return;
            summons.backstopTick();
            scheduler.onGlobalLater(summonBackstop[0], io.github.butterflysmp.rpg.core.summon.SummonBackstop.PERIOD_TICKS);
        };
        scheduler.onGlobalLater(summonBackstop[0], io.github.butterflysmp.rpg.core.summon.SummonBackstop.PERIOD_TICKS);
        // THE SIDEBAR (the seat's S2, S3, 2026-12-02): recomputed every SidebarService.PERIOD_TICKS, self-rescheduling on the
        // global scheduler as the backstop above; each player's own refresh runs on his thread. Traced on mobtrace.
        this.sidebar = new io.github.butterflysmp.rpg.paper.hud.SidebarService(adapters, profiles, weapons,
                nameplates::tracing, java.time.Clock.systemUTC());
        Runnable[] sidebarTick = new Runnable[1];
        sidebarTick[0] = () -> {
            if (!isEnabled()) return;
            sidebar.tick();
            scheduler.onGlobalLater(sidebarTick[0], io.github.butterflysmp.rpg.paper.hud.SidebarService.PERIOD_TICKS);
        };
        scheduler.onGlobalLater(sidebarTick[0], io.github.butterflysmp.rpg.paper.hud.SidebarService.PERIOD_TICKS);
        // PARTIES (the seat's P-1 to P-6): the one book, in memory; its changes refresh the touched sidebars at once (S3).
        // Ticked EVERY tick, so an offline removal lands at exactly 6000 (P-5); invites expire as they are read.
        this.parties = new io.github.butterflysmp.rpg.paper.party.PartyService(adapters, sidebar, nameplates::tracing);
        sidebar.bindParty(parties::sidebarView);
        // PARTY GLOW (update 7, 2026-12-21; Ben: "party members had glowing for teammates and the color of the glow changed
        // based on how much health they had. I want that"): the book's second consumer, traced on mobtrace as the party is.
        this.partyGlow = new io.github.butterflysmp.rpg.paper.party.PartyGlowService(adapters, parties.book(), partyGlows,
                nameplates::tracing);
        parties.bindGlow(partyGlow);
        // ALLEGIANCE (the seat's A1): ONE port, over the one book and the summon store (a summon is its owner). Every engine
        // harms caller, the vanilla ally guard, Radiant Pulse and the summons' defence all read it through this Late.
        adapters.allegiance().bind(io.github.butterflysmp.rpg.core.party.Allegiance.of(parties.book(),
                id -> adapters.summons().of(id).map(io.github.butterflysmp.rpg.core.summon.SummonStore.Summon::owner)));
        // FRIENDS CANNOT HURT EACH OTHER (Friends piece 2, 2026-12-21): ONE port, over the friend service's live book (one
        // volatile reference to an immutable book, read with no lock). Every engine harms caller, the vanilla ally guard and
        // the armour strike read it; nothing that heals or defends does.
        adapters.friendship().bind(io.github.butterflysmp.rpg.core.friend.Friendship.over(friends::book));
        // THE BITE SWEEP'S GROUP AT MINT (the seat's S2, 2026-12-08): a weapon whose summon bites. The fields are read at each
        // ask (a lambda over this), so a content reload's weapons and summons are the ones asked.
        adapters.biteSweep().bind(weaponId -> weapons.find(weaponId)
                .map(w -> io.github.butterflysmp.rpg.paper.summon.BiteSweep.bites(w, id -> summonDefs.find(id)))
                .orElse(false));
        // SOUL BOND'S ROLL (the seat's S2, 2026-12-08): a weapon whose summon can be ridden. Read at each ask, as above.
        adapters.rideable().bind(weaponId -> weapons.find(weaponId)
                .map(w -> io.github.butterflysmp.rpg.paper.summon.RideableWeapons.rides(w, id -> summonDefs.find(id)))
                .orElse(false));
        // THE MELEE ULTIMATE'S REDUCTION (A6, A7, 2026-12-15): the fraction melee.yml carries. Nothing opens a reduction yet.
        adapters.reductions().bindUltimate(meleeUltimateReduction);
        Runnable[] partyTick = new Runnable[1];
        partyTick[0] = () -> {
            if (!isEnabled()) return;
            parties.tick();
            scheduler.onGlobalLater(partyTick[0], 1);
        };
        scheduler.onGlobalLater(partyTick[0], 1);
        // WAYPOINTS (W1, W3): ticked EVERY tick, so a pylon closes and its two notices fall on their exact ticks, and a
        // channel's 300 ticks are counted on the server's clock. FOLIA DEBT: the step reads each channeller's location here.
        Runnable[] waypointTick = new Runnable[1];
        waypointTick[0] = () -> {
            if (!isEnabled()) return;
            waypoints.tick();
            scheduler.onGlobalLater(waypointTick[0], 1);
        };
        scheduler.onGlobalLater(waypointTick[0], 1);
        // W5: no waypoint survives a restart, so any tagged marker found now is an orphan (READ-M1 says there are none).
        getLogger().info("WAYPOINT marker sweep at enable removed=" + waypoints.sweepOrphans());
        RpgListeners listeners = new RpgListeners(cooldowns, fireCadence, resources, profiles, weapons, shields, armor, tools, weaponService, adapters,
                healthSystem, nameplates, statsBar, healthRegen,
                this, recipes, vaults, stoneCaster, mining, selfTest, mobElements, beams, shooter, pouncer, fuser,
                fightFixtures, summons);
        // S2/S4 (2026-12-06): the slingshot's release reads the ammunition loaded above.
        listeners.bindAmmo(ammo);
        // The player's quiver refills itself (u8/e-bow-refill; Ben, 2026-12-23): one loop a player, join to quit.
        listeners.bindQuiverRefill(new io.github.butterflysmp.rpg.paper.weapon.QuiverRefillSystem(scheduler, adapters));
        // Ben's void ruling (PLAN-world-damage.md): one VoidHits shared by the handler that marks and the HURT line that
        // takes, so a selftest row's void tick reads cause=void.
        io.github.butterflysmp.rpg.paper.health.VoidHits voidHits = new io.github.butterflysmp.rpg.paper.health.VoidHits();
        listeners.bindVoidRule(worldDamage.voidShare(), voidHits);
        listeners.bindPunch(worldDamage.punchDamage());   // Ben, 2026-12-12: "Yes punching should do 5"
        listeners.bindSpearCharge(worldDamage.spearCharge());   // Ben, 2026-12-14: "On scaled by speed"; seat placeholders
        listeners.bindSmithing(smithing);   // the seat's brief, part g: the smithing table's upgrades
        listeners.bindArrivals(arrivals);   // the seat's brief, part h: convert on arrival
        // THE WORLD DROPS (the seat's loot brief, 2026-12-15): a death, a chest and a barter, each ADDING ours. The death
        // hook reads the death system's ONE credited killer; the mint is /rpg give's (WorldDropMint).
        this.worldDrops = new io.github.butterflysmp.rpg.paper.loot.WorldDropService(this::gearDefinition, keyItems::find, adapters,
                mobDeath.credit(), getLogger());
        worldDrops.publish(worldDropRules);
        listeners.bindWorldDrops(worldDrops);
        listeners.bindAnger(abilityAnger, oneOfUs);   // P3: the unload, world-unload and load paths; One of Us's forgets
        listeners.bindSidebar(sidebar);   // the seat's S3: created at join, dropped at quit
        listeners.bindParties(parties);   // P-5: a quit starts his offline clock, a join stops it
        listeners.bindPartyGlow(partyGlow);   // update 7: a teammate coming into view gets his lit flags byte a tick later
        listeners.bindFriends(friends);   // K4, K5: a join records his name and reminds him of waiting requests
        listeners.bindWaypoints(waypoints);   // W3 and W5: a quit or a death ends his channel; a chunk load brings a marker back
        // THE EYE OF ENDERMAN (the seat's Eye brief, piece 2, 2026-12-21): its prompt, the party ready check and the pull; the
        // Rift's first arrival takes one Eye from its holder (R6). The key items are read at each ask (a reload's are asked).
        var eye = new io.github.butterflysmp.rpg.paper.keyitem.EyeService(adapters, waypoints, parties::book,
                id -> keyItems.find(id), fightFixtures::loaded, fightFixtures::arenaBusy);
        waypoints.bindFirstArrival(eye::firstArrival);
        listeners.bindEye(eye);
        listeners.bindLaunches(ultimateWindows.launches());   // Solar Divergence part 2, PR 2: the jump, teleport, world, glide and join
        listeners.bindAttacks(ultimateWindows.attacks());   // Solar Divergence part 3 (R10): the teleport, world and mount
        // THE TIMED SAVE (the seat's S2 to S6, 2026-12-11): one timer per player on his own entity scheduler, started at
        // join and ended at quit; idle while a selftest run is in progress.
        listeners.bindAutosave(new io.github.butterflysmp.rpg.paper.profile.ProfileAutosave(
                profiles::flush, selfTest::running, getLogger(), scheduler));
        selfTest.bindVoidHits(voidHits);
        // GATE-parties: PROBE_SIDEBAR reads his last-sent lines; the run's restore leaves a party a row left him in, by the
        // book's own leave (its listener refreshes his sidebar and says any promotion as any leave would).
        selfTest.bindSidebar(sidebar::lastSent);
        selfTest.bindLeaveParty(id -> parties.book().leave(id).outcome()
                == io.github.butterflysmp.rpg.core.party.PartyBook.Outcome.NOT_IN_PARTY ? "none" : "left");
        selfTest.bindClearWaypoints(waypoints::clearFor);   // GATE-pylons: the restore's waypoints= field
        // SMELTING TOUCH (the seat's brief of 2026-12-21, T2 and T3): the server's furnace smelting recipes, read ONCE here on
        // the main thread into an immutable book, before any player can join; the block drops and the ore patch payout share it.
        io.github.butterflysmp.rpg.paper.weapon.SmeltingTouchItems.Book smeltingBook =
                io.github.butterflysmp.rpg.paper.weapon.SmeltingTouchItems.readRecipes(Bukkit.recipeIterator());
        getLogger().info("Smelting Touch: " + smeltingBook.recipes().byInput().size() + " smelting inputs read, "
                + smeltingBook.conflicts() + " named twice (the first kept)");
        listeners.bindSmeltingRecipes(smeltingBook.recipes());
        mining.bindPayoutSmelt((player, item) -> io.github.butterflysmp.rpg.paper.weapon.SmeltingTouchItems.payout(
                player.getInventory().getItemInMainHand(), item, smeltingBook.recipes(), tools, adapters.enchants().all(),
                adapters.keys()));
        getServer().getPluginManager().registerEvents(listeners, this);
        selfTest.bindRelease(listeners::releaseBow);   // N6: the selftest's RELEASE enters where a real release does
        // A REAL LEFT-CLICK: the held weapon's left_click trigger, from PlayerArmSwingEvent(HAND) on the player's own
        // thread. Registered AFTER RpgListeners, so at NORMAL it runs after onStoneSwing; the two never act on one swing
        // (a stone carries no weapon_id and a weapon no stone key: StoneItems.mint and WeaponItems.mint are the only
        // writers). The selftest's RELOAD drives the same method (SelfTestService.bindLeftClick).
        WeaponLeftClickListener leftClick =
                new WeaponLeftClickListener(adapters, weapons, weaponService, cooldowns, fireCadence, summons);
        // STRENGTH (the seat's ST1 and ST3, 2026-12-08): one service, bound to both listeners inside onEnable, before any
        // player can join -- the swing stamps, the join and the respawn fill.
        io.github.butterflysmp.rpg.paper.weapon.StrengthStamps strengthStamps =
                new io.github.butterflysmp.rpg.paper.weapon.StrengthStamps(resources, adapters, Bukkit::getCurrentTick);
        leftClick.bindStrength(strengthStamps);
        listeners.bindStrength(strengthStamps);
        ultimateWindows.attacks().bindStrength(strengthStamps);   // Solar Divergence part 3, R12: the bursts restamp
        // THE SKREEL SPEAR'S POUNCE (the seat's brief K2, 2026-12-18): one service, bound before registerEvents' events
        // can reach it (no player can join inside onEnable); its holds end at disable.
        this.pounces = new io.github.butterflysmp.rpg.paper.weapon.PounceService(adapters, weaponService, cooldowns,
                resources, fightFixtures);
        listeners.bindPounce(pounces);
        getServer().getPluginManager().registerEvents(leftClick, this);
        selfTest.bindLeftClick(leftClick::swing);
        // A reload with players online: no join fires, and his client still holds the old objective. join() sends REMOVE
        // before CREATE (SidebarService's READ), so this is safe on either.
        for (org.bukkit.entity.Player online : getServer().getOnlinePlayers()) {
            scheduler.onEntity(online, () -> sidebar.join(online));
        }

        // MOBS ALREADY LOADED BEFORE THE LISTENER ABOVE EXISTED GET SEEDED TOO (PLAN-mob-scaling.md
        // §6 F7). The seed rides EntityAddToWorldEvent, so a mob that was added before registerEvents
        // never saw one: no plate, no stored gear score, and environmental damage passed to vanilla
        // until something happened to hit it. Whether this build loads any entity that early is
        // unmeasured; the sweep is idempotent (register-if-absent, stored score wins), so it is free
        // when nothing is there. Each seed runs on its own entity's thread, like the add event's.
        for (World world : getServer().getWorlds()) {
            for (LivingEntity mob : world.getLivingEntities()) {
                if (mob instanceof Player) continue;
                scheduler.onEntity(mob, () -> {
                    nameplates.onMobAppear(mob);
                    beams.onAppear(mob);   // a Knell loaded this early gets its beam loop too (step R5); idempotent
                    pouncer.onAppear(mob);   // and a paired or widowed mount (step R8); idempotent
                    fuser.onAppear(mob);   // and a Phage's fuse (the void implosion); idempotent
                });
            }
            // Every entity, not only the living: a shot's display that was somehow saved is an orphan too (step R7a).
            for (org.bukkit.entity.Entity e : world.getEntities()) scheduler.onEntity(e, () -> shooter.onAppear(e));
            // And an orb's body no live orb owns (Lapis Crystal's D2, B6's sweep): at enable, none is live, so any is an orphan.
            for (org.bukkit.entity.Entity e : world.getEntities()) {
                scheduler.onEntity(e, () -> io.github.butterflysmp.rpg.paper.weapon.OrbRemovals.sweep(adapters, e));
                // And a fused chunk's body no live chunk owns (the seat's F2, 2026-11-26): at enable none is live.
                scheduler.onEntity(e, () -> io.github.butterflysmp.rpg.paper.weapon.FusedRemovals.sweep(adapters, e));
                // And a summon body no live summon owns (3b, D7): at enable none is live, so any tagged body is an orphan.
                scheduler.onEntity(e, () -> io.github.butterflysmp.rpg.paper.summon.SummonRemovals.sweep(adapters, e));
            }
        }

        // PacketEvents is a SEPARATE PLUGIN on the server, declared in
        // paper-plugin.yml. We do NOT call PacketEvents.setAPI() or .load()
        // here -- that is only for shaded builds, and shading it would drag
        // GPL-3.0 onto this project.
        //
        // The weapon's left_click is NOT read from a packet any more (WeaponLeftClickListener, registered with the
        // Bukkit listeners above): 26.3 has no swing packet with a hand.
        PacketEvents.getAPI().getEventManager()
                .registerListener(new ExampleTelegraphListener(scheduler));
        // The selftest's CLEAR_STATE clears the tracker, the one every press reads (SelfTestService.bindCooldowns).
        selfTest.bindCooldowns(cooldowns);
        // Suppress vanilla's own crit particles, so a burst means OUR roll. Pure cancel on the
        // Netty thread -- no hop, no Bukkit. See the class for why a packet is justified here and
        // why it cannot eat our own spawnParticle burst.
        PacketEvents.getAPI().getEventManager()
                .registerListener(new VanillaCritParticleListener());
        // The drag's per-tick instrument (feat/drag-additive): counts each player's move packets on the Netty thread
        // into a counter and touches nothing else; DRAGTICK reads it while the selftest has it on.
        PacketEvents.getAPI().getEventManager()
                .registerListener(new io.github.butterflysmp.rpg.paper.packet.MoveCountListener(adapters.dragTrace()));
        // S8 (the seat's A3, A4, A7, 2026-12-07): the ammunition's tooltip lines, added to each viewer's outgoing item
        // packets on the Netty thread from the published snapshot; the server's items are never written. Its AMMOTIP
        // trace line rides /rpg mobtrace and is hopped to the viewer's thread to be logged. See the class.
        PacketEvents.getAPI().getEventManager()
                .registerListener(new io.github.butterflysmp.rpg.paper.packet.AmmoTooltipListener(scheduler, ammoTooltips,
                        adapters.keys().namespace(), adapters.mobTrace(), getLogger()::info));
        // PARTY GLOW (update 7): the glowing bit ADDED to a teammate's flags byte in one viewer's copy, on the Netty thread,
        // from the one volatile snapshot PartyGlowService publishes on the main thread. Calls nothing on Bukkit.
        PacketEvents.getAPI().getEventManager()
                .registerListener(new io.github.butterflysmp.rpg.paper.packet.PartyGlowListener(scheduler, partyGlows));

        // ONE handler, two nodes. A second registerEventHandler would be the sprawl the
        // banned-patterns table names; a second node inside this one is not.
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            var rpg = RpgCommand.build(abilities, abilityService, adapters, profiles, weapons, shields, armor, tools, keyItems, mobs, nameplates, resources, fireCadence, vaults, mining, souls, devServer);
            rpg.addChild(SelfTestCommand.build(selfTest));   // /rpg selftest, without growing build()'s signature
            // /rpg loot roll|odds (PLAN-loot.md, the wiring order's first step): dev only, and it gives nothing.
            // W10: /rpg loot land, the same node and the same dev gate, landing through the hooks' own service.
            rpg.addChild(io.github.butterflysmp.rpg.paper.command.LootDevCommand.build(() -> this.loot, getLogger(),
                    devServer, (caller, kind, key) -> worldDrops.landForCommand(caller, kind, key),
                    (on, dev) -> worldDrops.force(on, dev))); // X1: /rpg loot force on|off, dev only, off at every boot
            rpg.addChild(io.github.butterflysmp.rpg.paper.fight.FightCommand.build(fightFixtures,
                    new io.github.butterflysmp.rpg.paper.fight.FightCommand.RiftOps() {
                        @Override public String open(org.bukkit.entity.Player caller, boolean withDragon) {
                            return waypoints.openRift(caller, withDragon, fightFixtures.arenaBusy(), fightFixtures.loaded());
                        }

                        @Override public String remove(org.bukkit.entity.Player caller) {
                            return waypoints.removeRift(caller);
                        }
                    }, devServer)); // /rpg fight, with W4's rift
            // /rpg waypoint (W7): staging, dev only.
            rpg.addChild(io.github.butterflysmp.rpg.paper.waypoint.WaypointDevCommand.build(waypoints, resources, devServer));
            // /rpg strike ready <ticks> (the Wither Rot gate's clock staging, as W7): dev only.
            rpg.addChild(io.github.butterflysmp.rpg.paper.health.ArmorStrikeDevCommand.build(armorStrikes, getLogger(),
                    devServer));
            event.registrar().register(rpg, "RPG commands");
            // /party, its own top-level command (the seat's C), beside /rpg in this one handler; its labels are logged (R0).
            // /p is its ALIAS (Ben, 2026-12-19: "abreviate the party in /party commands to just /p"): the registrar copies
            // the one node under "p" (PaperBrigadier.copyLiteral: requirement, executes and children, READ), so bare /p,
            // every arm and tab completion are /party's. An alias never displaces another plugin's command, and then "p"
            // is missing from the labels logged here.
            getLogger().info("Party command /party registered as " + event.registrar().register(
                    io.github.butterflysmp.rpg.paper.party.PartyCommand.build(parties), "Parties", List.of("p")));
            // /pylon place|remove (W6), its own top-level command beside /party; its labels are logged (R0).
            getLogger().info("Pylon command /pylon registered as " + event.registrar().register(
                    io.github.butterflysmp.rpg.paper.waypoint.PylonCommand.build(waypoints), "Place or remove your Pylon"));
            // /friend (the seat's brief K2, 2026-12-21), its own top-level command; /f is its ALIAS exactly as /p is
            // /party's (Ben: "/f, limit of 50"). Its labels are logged, so a missing "f" is seen at boot.
            getLogger().info("Friend command /friend registered as " + event.registrar().register(
                    io.github.butterflysmp.rpg.paper.friend.FriendCommand.build(friends), "Friends", List.of("f")));
            // /menu, NOT /rpg menu -- Ben's ruling, for reach. It is the door to the hub and the
            // ONLY route to it once a player turns the Nexus star off, which is why it ships in
            // the same slice as the toggle rather than after it.
            event.registrar().register(
                    MenuCommand.build(adapters, profiles, weapons, resources, listeners.recipeCatalogue(), shields, armor, tools, vaults),
                    "Open the Nexus hub");
            // One command per Nexus screen (Ben, 2026-09-29: "Names are good"). Further nodes in THIS
            // handler, for the reason the /rpg and /menu nodes share it. register() returns the labels it
            // actually took; they are LOGGED, because what it does when a label collides with another
            // plugin's is not in the jar's javadoc (PLAN-nexus-polish.md section 9.1) and a boot row reads it.
            var screenNodes = ScreenCommands.build(adapters, profiles, weapons, resources,
                    listeners.recipeCatalogue(), shields, armor, tools, vaults);
            var screens = io.github.butterflysmp.rpg.paper.menu.NexusScreens.Screen.values();
            for (int i = 0; i < screens.length; i++) {
                var labels = event.registrar().register(screenNodes.get(i), screens[i].description());
                getLogger().info("Screen command /" + screens[i].command() + " registered as " + labels);
            }
        });
    }

    /**
     * The commit this jar was built from, or a sentence saying it is unknown.
     *
     * <p>Read from {@code build-id.properties}, which Maven filters from the {@code build.commit}
     * property. {@code scripts/dev-server.sh} supplies it as {@code git rev-parse --short HEAD},
     * with a {@code -dirty} suffix when the working tree has uncommitted changes.
     *
     * <p><b>{@code unknown} IS INFORMATION RATHER THAN A FAILURE.</b> It means the jar was not built
     * by {@code dev-server.sh} -- a hand {@code ./mvnw package}, an IDE build, another tree -- and
     * that is precisely what a boot reading needs to be told. <b>So this returns a sentence, not a
     * blank</b>: a reader of the log should not have to know that an empty field means anything.
     *
     * <p>Never throws. A missing or unreadable resource is reported in the line itself, because a
     * plugin that refuses to enable over its own build stamp would be a worse outcome than not
     * knowing the build.
     */
    /**
     * Is {@code key} a sound event the server knows (the follow-up of 2026-11-17: a beam sound's key, from
     * content)? {@code NamespacedKey.fromString} answers null for a malformed key, which is then unknown, never a throw.
     */
    static boolean soundKnown(String key) {
        org.bukkit.NamespacedKey k = org.bukkit.NamespacedKey.fromString(key);
        return k != null && org.bukkit.Registry.SOUND_EVENT.get(k) != null;
    }

    /**
     * The jar's build id as content's manifest records it (L3): the {@code commit} property of build-id.properties, or
     * {@code unknown} when it is missing, empty or unreadable. {@link #buildCommit} is the Build line's sentence for the
     * same fact; this is the bare word, so two jars compare.
     */
    private String buildId() {
        try (java.io.InputStream in = getResource("build-id.properties")) {
            if (in == null) return "unknown";
            java.util.Properties p = new java.util.Properties();
            p.load(in);
            String commit = p.getProperty("commit", "").trim();
            return commit.isEmpty() ? "unknown" : commit;
        } catch (Exception e) {
            return "unknown";
        }
    }

    /** F11: a cascade source by id, from the loaded loot tables in file order (the first file that has it). */
    private java.util.Optional<io.github.butterflysmp.rpg.paper.content.LootContent.Source> lootSource(String id) {
        if (loot == null) return java.util.Optional.empty();
        for (io.github.butterflysmp.rpg.paper.content.LootContent c : loot.values()) {
            io.github.butterflysmp.rpg.paper.content.LootContent.Source s = c.sources().get(id);
            if (s != null) return java.util.Optional.of(s);
        }
        return java.util.Optional.empty();
    }

    /** An item id's gear definition, in /rpg give's order: weapons, shields, armour, tools, accessories. */
    private java.util.Optional<? extends io.github.butterflysmp.rpg.core.weapon.GearDefinition> gearDefinition(String id) {
        java.util.Optional<? extends io.github.butterflysmp.rpg.core.weapon.GearDefinition> g = weapons.find(id);
        if (g.isEmpty()) g = shields.find(id);
        if (g.isEmpty()) g = armor.find(id);
        if (g.isEmpty()) g = tools.find(id);
        if (g.isEmpty()) g = accessoryRegistry.find(id);
        return g;
    }

    /**
     * W1: a world drop's mob type is a vanilla LIVING type the server knows, and not one of the three #556's Q4 left out
     * as not mobs (player, armor_stand, mannequin).
     */
    static boolean worldDropMobKnown(String key) {
        if (java.util.Set.of("player", "armor_stand", "mannequin").contains(key)) return false;
        try {
            org.bukkit.entity.EntityType type = org.bukkit.Registry.ENTITY_TYPE.get(org.bukkit.NamespacedKey.minecraft(key));
            return type != null && type.isAlive();
        } catch (IllegalArgumentException ex) {   // a key NamespacedKey refuses (an upper-case letter, a space)
            return false;
        }
    }

    /** W1: a chest key names a loot table minecraft:chests/key the server has (READ: getLootTable is null otherwise). */
    static boolean worldDropChestKnown(String key) {
        try {
            return Bukkit.getLootTable(org.bukkit.NamespacedKey.minecraft("chests/" + key)) != null;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    /**
     * L3: content follows the jar (see ContentFollowJar). A failure is SEVERE and leaves the manifest unwritten, so the
     * next enable tries again; the loaders then read whatever content/ holds.
     */
    private void followJarContent() {
        try {
            io.github.butterflysmp.rpg.paper.content.ContentFollowJar.follow(
                    new File(getDataFolder(), "content").toPath(), buildId(),
                    io.github.butterflysmp.rpg.paper.content.ContentFollowJar.shippedPaths(getFile()),
                    path -> getResource(CONTENT_PREFIX + path), getLogger());
        } catch (IOException ex) {
            getLogger().log(Level.SEVERE, "CONTENT follow-jar failed; the loaders read whatever content/ holds now,"
                    + " and the next enable tries again", ex);
        }
    }

    /**
     * L1: the pack, written to plugins/Rpg/pack/ (PackBytes), with its one INFO line once the file holds it. L2: the
     * server's own pack, read here through the getters (the API has no setter, P8) and checked (ServerPackCheck).
     */
    private void writePackFileAndCheckTheServersPack(boolean devServer) {
        io.github.butterflysmp.rpg.paper.mining.PackBytes.Built pack =
                io.github.butterflysmp.rpg.paper.mining.PackBytes.fromJar();
        try {
            io.github.butterflysmp.rpg.paper.mining.PackBytes.writeTo(
                    new File(getDataFolder(), io.github.butterflysmp.rpg.paper.mining.PackBytes.FOLDER).toPath(), pack);
            getLogger().info(io.github.butterflysmp.rpg.paper.mining.PackBytes.line(
                    io.github.butterflysmp.rpg.paper.mining.PackBytes.FOLDER + "/"
                            + io.github.butterflysmp.rpg.paper.mining.PackBytes.ZIP, pack));
        } catch (IOException ex) {
            getLogger().log(Level.WARNING, "PACK could not write the pack file under plugins/Rpg/"
                    + io.github.butterflysmp.rpg.paper.mining.PackBytes.FOLDER + "; its sha1 is " + pack.sha1(), ex);
        }
        org.bukkit.packs.ResourcePack server = getServer().getServerResourcePack();
        io.github.butterflysmp.rpg.paper.mining.ServerPackCheck.report(java.util.Optional.ofNullable(server)
                        .map(p -> new io.github.butterflysmp.rpg.paper.mining.ServerPackCheck.ServerPack(
                                p.getUrl(), p.getHash(), p.isRequired())),
                pack.sha1(), devServer, getLogger());
    }

    private String buildCommit() {
        try (java.io.InputStream in = getResource("build-id.properties")) {
            if (in == null) return "unknown (build-id.properties missing from the jar)";
            java.util.Properties p = new java.util.Properties();
            p.load(in);
            String commit = p.getProperty("commit", "").trim();
            if (commit.isEmpty() || commit.equals("unknown")) {
                return "unknown -- NOT built by dev-server.sh, so this jar cannot be bound to a commit";
            }
            return commit;
        } catch (Exception e) {
            return "unknown (" + e.getClass().getSimpleName() + " reading build-id.properties)";
        }
    }

    /**
     * Copy every content/**.yml out of the plugin jar into the data folder, once.
OLD
     *
     * Enumerated with JarFile rather than through the resource API, and that is not a
     * stylistic choice. JavaPlugin.getResource returns an InputStream, so it cannot list
     * a directory at all; and a URLClassLoader reaching for the same thing gets a
     * jar:file:...!/content/ URL that opens to a ZERO-BYTE stream and whose getFile()
     * is not a path -- new File(url.getFile()).list() returns null. Measured against the
     * real shaded jar. A scan built on that route does not crash. It silently finds
     * nothing, which on a server whose data folder is already populated looks exactly
     * like a scan that works.
     *
     * Hence the warning below: finding zero shipped files is a defect, not a quiet no-op.
     *
     * saveResource(.., false) never overwrites. So this ships defaults; it does not
     * update them. Editing a .yml in the repo does NOT propagate to a data folder that
     * already holds it -- see NEXT.md's deferred list, "the tuning loop".
     */
    private void saveDefaultContent() {
        List<String> shipped;
        try (JarFile jar = new JarFile(getFile())) {
            shipped = jar.stream()
                    .map(JarEntry::getName)
                    .filter(name -> name.startsWith(CONTENT_PREFIX) && name.endsWith(".yml"))
                    .sorted() // deterministic, like the loaders' Arrays.sort
                    .toList();
        } catch (IOException ex) {
            getLogger().log(Level.SEVERE,
                    "Could not read the plugin jar to find default content under " + CONTENT_PREFIX
                            + "; no defaults will be written", ex);
            return;
        }

        if (shipped.isEmpty()) {
            getLogger().warning("No default content found in the plugin jar under '" + CONTENT_PREFIX
                    + "'. If the data folder is already populated the server will still run, and this"
                    + " will look like it worked. It did not.");
            return;
        }

        for (String path : shipped) {
            saveResource(path, false);
        }
    }

    /**
     * STALE KIT FILES: named once at boot, never deleted (PLAN-build-system.md section 3.2).
     *
     * <p>Kits were removed in the build system's slice 2, and the jar no longer ships
     * {@code content/kits/}. But {@code saveResource(path, false)} never deletes, so a data folder that
     * predates the removal still holds {@code content/kits/*.yml}. <b>Nothing reads that directory now</b>, so
     * the files are INERT -- they grant nothing and load nothing. They are not deleted here: a plugin that
     * removes an operator's files on boot is the worse surprise, and the dev loop's
     * {@code ./scripts/dev-server.sh --refresh-content} already clears deployed content. This line only
     * stops an operator wondering what the files still do.
     */
    private void warnRetiredKitFiles(File kitsDir) {
        File[] stale = kitsDir.listFiles((d, n) -> n.endsWith(".yml"));
        if (stale == null || stale.length == 0) return;
        List<String> names = new ArrayList<>();
        for (File f : stale) names.add(f.getName());
        java.util.Collections.sort(names);
        getLogger().warning(stale.length + " file(s) in " + kitsDir.getPath() + " " + names
                + " are no longer read: kits were removed (a class and element now grant nothing; the"
                + " Ability Stone casts the cell's loadout from content/builds/). They are inert and can be"
                + " deleted; --refresh-content clears them on a dev server.");
    }

    /**
     * A content {@code base_entity} name -> Bukkit EntityType, or null if it names nothing. Uses the
     * Registry rather than {@code EntityType.valueOf}, matching how the plugin resolves attributes,
     * potion effects and sounds -- and unlike valueOf it returns null instead of throwing, which is
     * what lets the validator report a typo by name instead of blowing up the boot.
     */
    private static EntityType entityType(String name) {
        if (name == null || name.isBlank()) return null;
        return Registry.ENTITY_TYPE.get(NamespacedKey.minecraft(name.toLowerCase(Locale.ROOT)));
    }

    /**
     * Warns, never disables the plugin. Fail-soft: the ability still loads and still
     * deals its damage; it just names what it found. What it finds is no longer only
     * dangling references -- see the note at {@code problems} below.
     */
    private void validateContent() {
        var validator = new ContentValidator(visuals, statuses, elements,
                key -> Registry.MOB_EFFECT.get(key) != null,
                key -> Registry.SOUND_EVENT.get(key) != null);

        // THIS LIST IS HETEROGENEOUS, AND ITS SUMMARY MUST DESCRIBE THE COUNT AND NEVER THE KIND.
        // Every member was a dangling reference until checkCooldownFloor added one that is not:
        // an authored cooldown the cast shape has RAISED resolves perfectly and does the opposite
        // of nothing. The summary at the bottom of this method used to read "dangling content
        // reference(s) ... those effects will do nothing", and both clauses were false of that
        // member the first time it fired.
        //
        // A RULE OUTLIVES ITS PREMISE SILENTLY, BECAUSE ITS ARITHMETIC KEEPS EVALUATING.
        // problems.size() counts correctly forever; the NOUN beside it aged out the moment a
        // member of a new class arrived, and no test reads the summary, so nothing reddened. It
        // misled its first reader on the first boot after it shipped -- who went hunting a second,
        // unattributed problem that did not exist.
        //
        // So if you are here to add a THIRD class of check: the per-problem lines above already
        // say what each problem IS. The summary's only job is HOW MANY and THAT BOOT SURVIVED.
        // Do not re-attach a class name to it.
        List<String> problems = validator.validate(abilities);
        // A pool filed under an element nothing defines. Its dangling ABILITY ids never reach here:
        // PoolLoader refuses those files outright (the kit check this replaced only warned).
        problems.addAll(validator.validatePools(pools.all()));
        // An aspect's appended effects dangle a visual or a status exactly as an ability's do.
        problems.addAll(validator.validateAspects(aspects.all()));
        problems.addAll(validator.validateFragments(fragments.all()));
        // A weapon trigger's on_hit can dangle a visual_id or status_id the same way an
        // ability's can, and is checked the same walk. Naming the file at boot beats a
        // silent no-visual the first time someone swings it.
        problems.addAll(validator.validateWeapons(weapons.all()));
        // A3 (2026-12-03): an armor set's strike dangles an element or a visual the same way.
        problems.addAll(validator.validateArmorStrikes(armor.all()));

        // An element name resolving is checked per REFERENCE by checkElement; this checks each
        // element against ITSELF -- the status it accrues and the glyph it marks its numbers with.
        problems.addAll(validator.validateElements(elements.all()));
        // An enchant's icon is the one content field that fails INVISIBLY: a typo neither throws
        // nor skips the file, and the enchant works perfectly while rendering as the fallback book.
        // Material.matchMaterial is the same resolver WeaponItems uses, so the check and the render
        // cannot disagree about what counts as a material.
        problems.addAll(validator.validateEnchants(enchants.all(),
                name -> Material.matchMaterial(name) != null));
        problems.addAll(ContentValidator.validateBehaviourVisuals(enchants.all(), id -> visuals.find(id).isPresent()));
        // An orb's shots are drawn with the beam of the ray that meets it: a ray naming no beam is named here.
        problems.addAll(ContentValidator.validateOrbBeams(enchants.all(), weapons::find));
        // A block-display orb body must name a block: the resolver the spawn uses, so the warning and the body agree.
        // A ring's body must name a block (Inferno, I7): the resolver the spawn uses, as the orb's below.
        problems.addAll(ContentValidator.validateOrbitBodies(abilities,
                id -> io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld.orbBlockMaterial(id) != null));
        problems.addAll(ContentValidator.validateOrbBodies(enchants.all(),
                id -> io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld.orbBlockMaterial(id) != null,
                id -> visuals.find(id).isPresent()));
        // A mob's base_entity must name a real LIVING entity. Resolving that needs the Bukkit registry,
        // which is only reachable here -- so it arrives as predicates, like the potion/sound checks.
        // "arrow" is a real EntityType and would pass a mere existence check, then ClassCastException
        // at the first /rpg spawn; isAlive() is what turns that into a named boot warning instead.
        problems.addAll(validator.validateMobs(mobs.all(),
                name -> entityType(name) != null,
                name -> {
                    EntityType type = entityType(name);
                    return type != null && type.isAlive();
                }));
        // A craft_result must name a real DURABLE material and must equal its own material. Both
        // mistakes are completely silent in play -- one hands the player a different item than the
        // one they crafted, the other indexes cleanly and then never fires -- and boot is the only
        // moment the claim and the Bukkit registry are in the same JVM. Same argument, and the same
        // shape, as ArmorConsistency directly above.
        //
        // getMaxDurability() is why this is a predicate rather than a direct call: it throws
        // ExceptionInInitializerError with no server, which is what keeps the walk unit-testable.
        // SINCE 2026-11-20 these refusals are made where the index is built (FAIL CLOSED: refused by name, never
        // indexed), so they are not also warned here; see "WHICH CRAFTED ITEM BECOMES WHICH GEAR" below.
        // An ore's sizes must have loaded, its payout must be an ITEM, and its two sounds must
        // resolve (PLAN-mining.md 5.3). The same resolver and the same sound seam as above.
        problems.addAll(validator.validateMining(ores.all(), veinSizes,
                name -> {
                    Material material = Material.matchMaterial(name);
                    return material != null && material.isItem();
                },
                // S1-b: the break particle must need no data, or it cannot be spawned bare.
                key -> {
                    org.bukkit.Particle particle = Registry.PARTICLE_TYPE.get(key);
                    return particle != null && particle.getDataType() == Void.class;
                },
                // S1-b: every model id must be in THIS jar's pack (MiningPack's source tree).
                key -> MiningPack.hasItemModel(getClass().getClassLoader(), key)));

        for (String problem : problems) {
            getLogger().warning("Content: " + problem);
        }
        if (!problems.isEmpty()) {
            getLogger().warning(problems.size() + " content problem(s) -- see the Content: lines"
                    + " above. The server is still running.");
        }
    }

    /**
     * The summon loader's entity check in production (3a/3b): the key names a registered entity type whose class is a
     * {@code Mob}, since a summon's body has its goals removed and needs them to exist. By TYPE, never by name: no Java
     * names a wolf.
     */
    static boolean isSummonableEntity(String key) {
        org.bukkit.NamespacedKey k = org.bukkit.NamespacedKey.fromString(key);
        org.bukkit.entity.EntityType type = k == null ? null : org.bukkit.Registry.ENTITY_TYPE.get(k);
        return type != null && type.getEntityClass() != null
                && org.bukkit.entity.Mob.class.isAssignableFrom(type.getEntityClass());
    }

    @Override
    public void onDisable() {
        // THE SELFTEST, FIRST (GATE-dragon-knell-4.md): a /stop during a run. The server saves players and chunks right
        // after this method (MinecraftServer#stopServer disables plugins first), and the player's quit arrives after our
        // listeners are gone, so nothing else restores the run. It restores here, synchronously, before the profile
        // flush below, which must carry the lifetime XP and cell the restore writes back.
        if (selfTest != null) selfTest.onDisable();
        // EVERY OPEN WINDOW, AT STOP (Solar Divergence part 2, W3): its reduction, its bar and its modifier end with it.
        if (ultimateWindows != null) ultimateWindows.onDisable();
        if (pounces != null) pounces.onDisable();   // K2: every held Shift charge ends, silently
        if (decoys != null) decoys.onDisable();     // Levitate, O9: every decoy ends (why=stopped), every body removed
        if (rapidFire != null) rapidFire.onDisable();   // Gunslinger: every run ends, silently
        // EVERY ORB, AT STOP (Lapis Crystal's D2, B6): removed before the worlds save, each with its ORB removed cause=stop line.
        if (adapters != null) io.github.butterflysmp.rpg.paper.weapon.OrbRemovals.removeAll(adapters);
        if (adapters != null) io.github.butterflysmp.rpg.paper.weapon.FusedRemovals.removeAll(adapters);   // F2: every fused chunk at stop, cause=stop
        if (adapters != null) io.github.butterflysmp.rpg.paper.weapon.PulseRemovals.endAll(adapters);   // Smolder, Z5: every pending pulse at stop
        if (adapters != null) io.github.butterflysmp.rpg.paper.weapon.OrbitRemovals.endAll(adapters);   // Inferno, I9: every ring at stop, before the save
        if (adapters != null) io.github.butterflysmp.rpg.paper.summon.SummonRemovals.removeAll(adapters);   // 3b, D7: stop
        // P3 (the seat, 2026-11-30): every pending clear of an ability hit's anger, applied before the worlds save (READ, the
        // note above: MinecraftServer#stopServer disables plugins first). A memory written by the API has no expiry.
        if (abilityAnger != null) abilityAnger.onDisable(Bukkit::getEntity);
        // THE MIRROR IS NEVER SAVED (2026-11-22): after the selftest's own restore, every online player's Nexus slot goes back
        // to the star before the server writes the inventories.
        if (adapters != null) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                io.github.butterflysmp.rpg.paper.nexus.NexusMirror.restoreStar(online, adapters.keys());
            }
        }
        // The dev fight fixture ends cleanly on a stop or a disable (GATE-fight-ring.md). It changed no blocks.
        if (fightFixtures != null) fightFixtures.onDisable();

        // Mining: destroy every player's fake displays and STOP the 127.0.0.1 pack server (the
        // standing rule: the dev HTTP server stops on disable). Touches no player data.
        if (mining != null) mining.shutdown();
        // PARTY GLOW (R3 b): every pair shown is stopped, so a client kept across a disable and enable holds no stale team.
        if (partyGlow != null) partyGlow.onDisable();
        // Every live Phalanx shot ends now (step R7a): none is saved anyway (setPersistent(false)), and this says so.
        if (shooter != null) shooter.shutdown();

        // FIRST, ahead of the profile flush: a menu can be holding a player's weapon, and nothing
        // else in the plugin gives it back. A weapon returned to an inventory has to be written
        // before the shutdown save runs, or it is saved out of existence.
        //
        // returnEverything() is called DIRECTLY rather than relying on closeInventory() still being
        // routed through our handlers while the plugin is disabling. It is idempotent, so the close
        // that follows -- and any InventoryCloseEvent it fires -- is free.
        //
        // Bukkit.getOnlinePlayers() is the right question here despite invariant 3: that invariant
        // is about PLAYER STATE, and "who on this node has a menu open right now" is not state a
        // repository could answer.
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Menu menu) {
                menu.returnEverything();
                player.closeInventory();
            }
        }

        // PlayerQuitEvent is not guaranteed to fire for everyone on shutdown, so
        // flush whoever is left. Blocking is correct here: the server is stopping
        // and unwritten profiles are lost progress.
        // S5: every seated player's souls into his cached profile first, so the save below carries them.
        if (souls != null) souls.saveAll();
        // HIS QUIVER (the seat's Q6, 2026-12-07): its count as it stands, cached, BEFORE the save. It has no reload to settle
        // (2026-12-23), and the credit towards his next arrow is dropped.
        if (adapters != null) adapters.quivers().saveAll();
        if (profiles != null) {
            try {
                profiles.saveAllAndClear().get(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                getLogger().warning("Interrupted while saving profiles on shutdown");
            } catch (Exception e) {
                getLogger().log(Level.SEVERE, "Failed to save all profiles on shutdown", e);
            }
        }

        // *** AND THE VAULTS, BEFORE THE EXECUTOR DRAINS. ***
        //
        // Write-through means every page is already on disk, so this normally writes contents
        // identical to what is there. It is NOT therefore redundant: what it guarantees is that the
        // last write has been ISSUED and awaited before storageIo is shut down below. A vault whose
        // final write were still queued when the executor stopped would lose a page.
        //
        // Said plainly because "write-through makes the shutdown flush unnecessary" is a
        // true-sounding sentence that would justify deleting the one step that makes the last write
        // survive a /stop.
        //
        // After the profile flush rather than before: the two files are independent, and both must
        // land before the drain. Blocking is correct here for the same reason it is above.
        if (vaults != null) {
            try {
                vaults.saveAllAndClear().get(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                getLogger().warning("Interrupted while saving vaults on shutdown");
            } catch (Exception e) {
                getLogger().log(Level.SEVERE, "Failed to save all vaults on shutdown", e);
            }
        }

        // AND THE CATALOGUE'S DISCOVERIES (K3), for the vault's reason above: the last write issued and awaited
        // before storageIo drains.
        if (discoveries != null) {
            try {
                discoveries.saveAllAndClear().get(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                getLogger().warning("Interrupted while saving Catalogue discoveries on shutdown");
            } catch (Exception e) {
                getLogger().log(Level.SEVERE, "Failed to save all Catalogue discoveries on shutdown", e);
            }
        }

        // AND THE FRIEND BOOK (update 7's tidy, T5), for the vault's reason above: if its last save failed and no later
        // change wrote it again, it is written once more, on the same queue, and awaited before storageIo drains.
        if (friends != null) friends.saveAtDisable(SHUTDOWN_TIMEOUT_SECONDS);

        if (storageIo != null) {
            storageIo.shutdown();
            try {
                if (!storageIo.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    getLogger().severe("Storage I/O did not drain; some profiles may be unsaved");
                    storageIo.shutdownNow();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                storageIo.shutdownNow();
            }
        }

        // PacketEvents terminates itself; it owns its own lifecycle.
    }

    public Scheduler scheduler() { return scheduler; }
    public Keys keys() { return keys; }
    public AdapterContext adapters() { return adapters; }
    public AbilityRegistry abilities() { return abilities; }
    public VisualRegistry visuals() { return visuals; }
    public StatusRegistry statuses() { return statuses; }
    public WeaponRegistry weapons() { return weapons; }

    public ShieldRegistry shields() { return shields; }
    public ToolRegistry tools() { return tools; }
    public ArmorRegistry armor() { return armor; }
    public CooldownTracker cooldowns() { return cooldowns; }
    public ResourcePool resources() { return resources; }
    public io.github.butterflysmp.rpg.paper.souls.SoulsService souls() { return souls; }
    public CombatantStats stats() { return stats; }
    public PlayerRepository repository() { return repository; }
    public ProfileService profiles() { return profiles; }
    public VaultService vaults() { return vaults; }

    /**
     * cast() only decides; the caller must run the returned effects on a region
     * thread. Today that is the region owning the caster's eye, which is not always
     * the one owning the impact. See AbilityService for why, and what it costs.
     */
    public AbilityService abilityService() { return abilityService; }

    /** Fires a weapon trigger through the shared cooldown/mana path, gate-free. */
    public WeaponService weaponService() { return weaponService; }
}
