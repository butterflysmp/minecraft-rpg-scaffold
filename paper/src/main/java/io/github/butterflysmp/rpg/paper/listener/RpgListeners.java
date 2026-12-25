package io.github.butterflysmp.rpg.paper.listener;

import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;
import io.github.butterflysmp.rpg.core.ability.effect.DamagePayload;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.Ignite;
import io.github.butterflysmp.rpg.core.combat.CritState;
import io.github.butterflysmp.rpg.core.combat.DefenseRule;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.FireCadence;
import io.github.butterflysmp.rpg.core.combat.DamageScale;
import io.github.butterflysmp.rpg.core.combat.RerouteDamagePrice;
import io.github.butterflysmp.rpg.core.combat.RerouteTick;
import io.github.butterflysmp.rpg.core.mob.MobDamagePricing;
import io.github.butterflysmp.rpg.core.mob.VanillaDifficulty;
import io.github.butterflysmp.rpg.core.combat.DamageWindow;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.SweepShare;
import io.github.butterflysmp.rpg.core.combat.stat.HeartScale;
import io.github.butterflysmp.rpg.core.combat.stat.VanillaMirror;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.combat.ShieldExchange;
import io.github.butterflysmp.rpg.core.enchant.Thorns;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ShieldRegistry;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponService;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.player.PlayerPickupArrowEvent;
import org.bukkit.persistence.PersistentDataType;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import io.github.butterflysmp.rpg.paper.adapter.WitherPotion;
import io.github.butterflysmp.rpg.paper.adapter.ImmobilizePhysics;
import io.github.butterflysmp.rpg.paper.health.ArmorBarOverride;
import io.github.butterflysmp.rpg.paper.health.AttackSpeedAttributeOverride;
import io.github.butterflysmp.rpg.paper.health.CustomCreeperGuard;
import io.github.butterflysmp.rpg.paper.health.MobBlaster;
import io.github.butterflysmp.rpg.paper.health.MobGrower;
import io.github.butterflysmp.rpg.paper.health.MobSplitter;
import io.github.butterflysmp.rpg.paper.health.MobNameplateManager;
import io.github.butterflysmp.rpg.paper.menu.AnvilMenu;
import io.github.butterflysmp.rpg.paper.menu.CraftMatrixScreen;
import io.github.butterflysmp.rpg.paper.menu.CraftingMenu;
import io.github.butterflysmp.rpg.paper.menu.EnchantMenu;
import io.github.butterflysmp.rpg.paper.menu.GrindstoneMenu;
import io.github.butterflysmp.rpg.paper.menu.Menu;
import io.github.butterflysmp.rpg.paper.menu.MenuSafety;
import io.github.butterflysmp.rpg.paper.menu.NexusMenu;
import io.github.butterflysmp.rpg.paper.menu.NexusVaultMenu;
import io.github.butterflysmp.rpg.core.recipe.RecipeRegistry;
import io.github.butterflysmp.rpg.paper.content.RecipeRegistrar;
import io.github.butterflysmp.rpg.paper.menu.RecipeCatalogue;
import io.github.butterflysmp.rpg.paper.menu.OwnGridCraft;
import io.github.butterflysmp.rpg.paper.menu.RecipeProbe;
import io.github.butterflysmp.rpg.paper.nexus.NexusCollisionNotice;
import io.github.butterflysmp.rpg.paper.nexus.NexusLock;
import io.github.butterflysmp.rpg.paper.nexus.NexusItems;
import io.github.butterflysmp.rpg.paper.nexus.NexusOpenGesture;
import io.github.butterflysmp.rpg.paper.nexus.NexusSlots;
import io.github.butterflysmp.rpg.storage.PlayerProfile;
import io.github.butterflysmp.rpg.paper.health.PlayerHealthSystem;
import io.github.butterflysmp.rpg.paper.hud.StatsBarSystem;
import io.github.butterflysmp.rpg.paper.health.HealthRegenSystem;
import io.github.butterflysmp.rpg.paper.health.VanillaDamagePolicy;
import io.github.butterflysmp.rpg.paper.health.MobHealPolicy;
import io.github.butterflysmp.rpg.paper.health.VanillaHealPolicy;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.paper.vault.VaultService;
import io.github.butterflysmp.rpg.paper.weapon.MeleeFlash;
import io.github.butterflysmp.rpg.paper.weapon.MeleeHits;
import io.github.butterflysmp.rpg.paper.weapon.PlumeDraw;
import io.github.butterflysmp.rpg.paper.weapon.WeaponFire;
import io.github.butterflysmp.rpg.paper.weapon.BrokenNotice;
import io.github.butterflysmp.rpg.paper.weapon.QuiverNotice;
import io.github.butterflysmp.rpg.paper.weapon.QuiverSweep;
import io.github.butterflysmp.rpg.paper.weapon.WeaponDurability;
import io.github.butterflysmp.rpg.paper.weapon.ShieldBlock;
import io.github.butterflysmp.rpg.paper.weapon.ShieldDurability;
import io.github.butterflysmp.rpg.paper.weapon.ShieldItems;
import io.github.butterflysmp.rpg.paper.weapon.ToolItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import io.github.butterflysmp.rpg.paper.weapon.GearRefresher;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import io.papermc.paper.event.server.ServerResourcesReloadedEvent;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.block.Block;
import org.bukkit.block.Crafter;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import io.papermc.paper.event.entity.EntityMoveEvent;
import io.papermc.paper.event.player.PlayerStopUsingItemEvent;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.attribute.Attribute;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.entity.SmallFireball;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockBreakEvent;
import io.github.butterflysmp.rpg.paper.mining.MiningService;
import io.papermc.paper.event.packet.PlayerChunkLoadEvent;
import io.papermc.paper.event.packet.PlayerChunkUnloadEvent;
import io.papermc.paper.event.player.PlayerArmSwingEvent;
import org.bukkit.inventory.ItemStack;
import java.util.Optional;
import io.github.butterflysmp.rpg.core.build.LockedSlots;
import io.github.butterflysmp.rpg.core.build.StoneInput;
import io.github.butterflysmp.rpg.paper.build.StoneCaster;
import io.github.butterflysmp.rpg.paper.build.StoneItems;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;

/**
 * The single Bukkit Listener. Registered once, in RpgPlugin.
 *
 * Resist adding a second one. Every handler here should be a thin adapter that
 * hands the event to something that does the actual work; the logic belongs there.
 */
public final class RpgListeners implements Listener {

    /**
     * The vanilla damage a ridden melee swing is capped to: enough for the mob to react (red flash,
     * hurt sound, i-frames), too small to matter mechanically -- the real number is custom HP.
     */
    private static final double TOKEN_DAMAGE = 0.01;

    /**
     * Where a tracked mob's vanilla health is floored so the token can't kill it (death is deferred).
     * The mob analog of the player heart floor. Since F20 it is the vanilla mirror's floor too, and it
     * lives in {@link VanillaMirror#LIVE_FLOOR} so the two cannot drift apart. The token floor still
     * matters under the mirror: it covers the scheduler hop between the token landing and the store
     * write that the mirror follows.
     */
    private static final double VANILLA_LIVE_FLOOR = VanillaMirror.LIVE_FLOOR;

    private final CooldownTracker cooldowns;
    private final FireCadence fireCadence;
    private final ResourcePool resources;
    private final ProfileService profiles;

    /**
     * The vault cache.
     *
     * <p>A 17th constructor parameter rather than something reached through {@code plugin}: the
     * plugin arrives here as {@code Plugin}, not {@code RpgPlugin}, so {@code vaults()} is not in
     * scope without a cast. That is the case this class's "do not widen the constructor" note
     * explicitly does not cover -- it refuses widening to reach something ALREADY in scope.
     */
    private final VaultService vaults;
    private final WeaponRegistry weapons;
    private final ShieldRegistry shields;
    private final ArmorRegistry armor;
    private final ToolRegistry tools;
    private final WeaponService weaponService;
    private final AdapterContext adapters;

    /**
     * The recipe roster the browser pages through. ONE instance, for the whole server.
     *
     * <p>Built lazily on the first browser open and cached for the server lifetime. It lives here
     * rather than as a static field because CLAUDE.md's third architecture invariant rules out
     * static mutable singletons, and rather than on the menu because a per-menu instance would
     * rebuild the whole roster every time anyone opened a crafting table.
     */
    private final RecipeCatalogue recipeCatalogue;

    /**
     * The one {@link RecipeCatalogue} on this server.
     *
     * <h2>*** SHARED, NOT SHAREABLE. A SECOND INSTANCE IS A SECOND CACHE. ***</h2>
     *
     * This class builds it and every hub route reaches the crafting screen through here, so it was
     * private until {@code /menu} needed to open the hub without going through a listener at all.
     *
     * <p><b>The obvious alternative -- {@code new RecipeCatalogue(adapters)} in {@code RpgPlugin}
     * for the command -- is wrong, and quietly.</b> This class caches for the server's lifetime by
     * design (see {@code onRecipeChange}'s javadoc on why invalidation is NOT wanted). Two
     * instances would be two caches warming independently, and they would agree right up until one
     * of them had seen a recipe the other had not -- which presents as a hub route showing a
     * different catalogue from a block route, months later, with no test in a position to see it.
     *
     * <p>Exposed rather than hoisted into {@code RpgPlugin} because <b>this class's constructor is
     * where its lifetime is already decided</b>, and moving ownership would widen a constructor
     * that is already fifteen parameters wide for the sake of one reader.
     */
    public RecipeCatalogue recipeCatalogue() {
        return recipeCatalogue;
    }

    /** Held for {@link #onResourcesReloaded}: re-registering recipes needs the plugin and the content. */
    private final Plugin plugin;
    private final RecipeRegistry recipes;
    private final PlayerHealthSystem healthSystem;
    private final MobNameplateManager nameplates;
    private final StatsBarSystem statsBar;
    private final HealthRegenSystem healthRegen;

    /**
     * Timing state for the vanilla-driven basic melee hit: the pending swing's charge, and the
     * per-victim window that stops a rising charge from landing five full hits inside one set of
     * i-frames. Owned here rather than injected because it is listener-scoped -- the two events it
     * bridges are both on this class, and nothing else in the plugin has a use for it.
     */
    private final MeleeHits meleeHits = new MeleeHits(Bukkit::getCurrentTick);

    /**
     * ONE WEAR A HIT (Ben, 2026-12-19: "1 a hit (Recommended)"; the seat's H1): the open hit windows, opened when ours is
     * charged for a landed melee hit and taken by the weapon's own wear event for that hit, which vanilla raises inside the
     * same {@code Player.attack} or {@code stabAttack} call. Core's {@code HitWear}, whose javadoc lists every closer and the
     * javap lines; the closers are {@link #onHitWearSwingEnd}, {@link #onHitWearCancelled}, {@link #onHitWearBlockBreak},
     * {@link #onHitWearSwingStart} and {@link #onQuit}. An instance, like {@link #meleeHits}, never a static.
     */
    private final io.github.butterflysmp.rpg.core.weapon.HitWear.Window hitWear =
            new io.github.butterflysmp.rpg.core.weapon.HitWear.Window(Bukkit::getCurrentTick);

    /**
     * The Dragon's Plume's draw: the charge tracker, its rising tick, and the release that suppresses
     * vanilla's shot. Slice H1 -- it FIRES NOTHING, deliberately; see {@link PlumeDraw}.
     *
     * <p><b>LISTENER-SCOPED AGAIN, AND IT WAS HOISTED FOR EXACTLY ONE READER THAT NO LONGER
     * EXISTS.</b> It moved to {@code RpgPlugin} the day {@code /rpg drawsound} was written, because
     * the command mutated the tick's sound key and this class read it, so the two had to hold the
     * SAME instance. <b>That command was deleted on its own trigger when the sound was ruled</b>
     * ({@link PlumeDraw#TICK_SOUND}), leaving one holder -- so it is built here, beside
     * {@link #meleeHits} and {@code damageWindow}, for their reason: the events it bridges are all
     * on this class and nothing else in the plugin has a use for it.
     *
     * <p>Assigned in the CONSTRUCTOR rather than as a field initialiser, for {@code hijackedBlocks}'
     * reason: it closes over {@code weapons} and {@code adapters}, which a field initialiser would
     * read before the constructor body assigns them.
     */
    private final PlumeDraw plumeDraw;
    /** The Slingshot's release (S4, 2026-12-06), reached from the same entry as every bow's, {@link #releaseBow}. */
    private final io.github.butterflysmp.rpg.paper.weapon.SlingshotDraw slingshotDraw;
    /** The vanilla-driven Bow and Crossbow: their shot and their hit (2026-11-22, the seat's rulings 7 to 10). */
    private final io.github.butterflysmp.rpg.paper.weapon.VanillaShots vanillaShots;

    /**
     * The cadence for environmental damage, owned because the token destroys vanilla's ratchet.
     * Listener-scoped for MeleeHits' reason -- the one handler that claims from it is on this class.
     */
    private final DamageWindow damageWindow = new DamageWindow(Bukkit::getCurrentTick);

    /**
     * BEN'S VOID RULING (2026-11-19; PLAN-world-damage.md): the share of a player's MAXIMUM one void tick takes, from
     * {@code content/world_damage.yml}. Empty, until bound or when the loader refused it: the void is then the server's
     * own, as before (VOID is PASS). Bound by {@code RpgPlugin} beside the selftest's binders.
     */
    private java.util.OptionalDouble voidShare = java.util.OptionalDouble.empty();

    /** Which store hit was the void's, for the selftest's HURT line ({@code cause=void}). */
    private io.github.butterflysmp.rpg.paper.health.VoidHits voidHits = new io.github.butterflysmp.rpg.paper.health.VoidHits();

    /** The smithing table's upgrades of minted weapons and tools ({@code content/smithing.yml}; the seat's brief, part g). */
    private io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades smithing =
            new io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades(java.util.List.of());

    /** Convert on arrival (the seat's ruling, 2026-11-20): the materials our weapons, armour, tools and shields claim when a plain item arrives. */
    private io.github.butterflysmp.rpg.core.weapon.ArrivalClaims arrivals = io.github.butterflysmp.rpg.core.weapon.ArrivalClaims
            .build(java.util.List.of(), io.github.butterflysmp.rpg.core.weapon.CraftResultIndex.build(java.util.List.of(),
                    java.util.List.of(), p -> { }), new io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades(java.util.List.of()),
                    p -> { });

    /** The sidebar (the seat's S3, 2026-12-02): created at join, dropped at quit. Until bound, nothing is sent. */
    private io.github.butterflysmp.rpg.paper.hud.SidebarService sidebar;

    public void bindSidebar(io.github.butterflysmp.rpg.paper.hud.SidebarService sidebar) {
        this.sidebar = java.util.Objects.requireNonNull(sidebar);
    }

    /** THE TIMED SAVE (the seat's S2, 2026-12-11): his timer started at join, ended at quit. Until bound, none runs. */
    private io.github.butterflysmp.rpg.paper.profile.ProfileAutosave autosave;

    public void bindAutosave(io.github.butterflysmp.rpg.paper.profile.ProfileAutosave autosave) {
        this.autosave = java.util.Objects.requireNonNull(autosave);
    }

    /** STRENGTH (the seat's ST1, 2026-12-08): he arrives full at a join and at a respawn. Until bound, nothing. */
    private volatile io.github.butterflysmp.rpg.paper.weapon.StrengthStamps strength;

    public void bindStrength(io.github.butterflysmp.rpg.paper.weapon.StrengthStamps strength) {
        this.strength = java.util.Objects.requireNonNull(strength);
    }

    /**
     * SMELTING TOUCH (the seat's brief of 2026-12-21, T2): the server's furnace smelting recipes, read ONCE at enable on the
     * main thread into an immutable book and published here once. Until bound, the book is empty and nothing is smelted.
     */
    private volatile io.github.butterflysmp.rpg.core.enchant.SmeltingTouch.Recipes smeltingRecipes =
            io.github.butterflysmp.rpg.core.enchant.SmeltingTouch.Recipes.NONE;

    public void bindSmeltingRecipes(io.github.butterflysmp.rpg.core.enchant.SmeltingTouch.Recipes recipes) {
        this.smeltingRecipes = java.util.Objects.requireNonNull(recipes);
    }

    /** The parties (the seat's P-5): a quit starts a member's offline clock, a join stops it. Until bound, nothing. */
    private io.github.butterflysmp.rpg.paper.party.PartyService parties;

    public void bindParties(io.github.butterflysmp.rpg.paper.party.PartyService parties) {
        this.parties = java.util.Objects.requireNonNull(parties);
    }

    /** The party glow (update 7, 2026-12-21): a teammate coming into a member's view. Until bound, nothing. */
    private io.github.butterflysmp.rpg.paper.party.PartyGlowService partyGlow;

    public void bindPartyGlow(io.github.butterflysmp.rpg.paper.party.PartyGlowService partyGlow) {
        this.partyGlow = java.util.Objects.requireNonNull(partyGlow);
    }

    /**
     * G5 (d): a viewer begins to track a player (he comes into view, respawns or changes world). The server leaves the
     * flags byte out of a spawn whose flags are all at their default, so a glowing teammate's lit byte is sent a tick
     * later by the service. At MONITOR, after any cancel (a cancelled track shows nothing to light).
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPartyGlowTrack(io.papermc.paper.event.player.PlayerTrackEntityEvent event) {
        if (partyGlow != null && event.getEntity() instanceof Player target) partyGlow.tracked(event.getPlayer(), target);
    }

    /** R1 (the seat's amendment, 2026-12-21): a respawn reconciles, AFTER his new body is in the world (see the service). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPartyGlowRespawn(com.destroystokyo.paper.event.player.PlayerPostRespawnEvent event) {
        if (partyGlow != null) partyGlow.respawned(event.getPlayer());
    }

    /** R1: a world change reconciles, after he is added to the new world (see the service). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPartyGlowWorldChange(org.bukkit.event.player.PlayerChangedWorldEvent event) {
        if (partyGlow != null) partyGlow.changedWorld(event.getPlayer());
    }

    /** FRIENDS (the seat's brief K4 and K5, 2026-12-21): a join records his name and reminds him of waiting requests. */
    private io.github.butterflysmp.rpg.paper.friend.FriendService friends;

    public void bindFriends(io.github.butterflysmp.rpg.paper.friend.FriendService friends) {
        this.friends = java.util.Objects.requireNonNull(friends);
    }

    /** THE WORLD DROPS (the seat's loot brief, 2026-12-15). Until bound, no death, chest or barter adds anything of ours. */
    private io.github.butterflysmp.rpg.paper.loot.WorldDropService worldDrops;

    /** Binds the world drops' three hooks below. */
    public void bindWorldDrops(io.github.butterflysmp.rpg.paper.loot.WorldDropService worldDrops) {
        this.worldDrops = java.util.Objects.requireNonNull(worldDrops);
    }

    /** Binds the arrival claims. Until bound, nothing converts. */
    public void bindArrivals(io.github.butterflysmp.rpg.core.weapon.ArrivalClaims claims) {
        this.arrivals = java.util.Objects.requireNonNull(claims);
    }

    /** P1 to P3 (the seat, 2026-11-30): an ability hit's anger, and One of Us. Until bound, neither is told anything. */
    private io.github.butterflysmp.rpg.paper.adapter.AbilityAnger abilityAnger;
    private io.github.butterflysmp.rpg.paper.accessory.OneOfUsGuard oneOfUs;

    public void bindAnger(io.github.butterflysmp.rpg.paper.adapter.AbilityAnger anger,
                          io.github.butterflysmp.rpg.paper.accessory.OneOfUsGuard guard) {
        this.abilityAnger = java.util.Objects.requireNonNull(anger);
        this.oneOfUs = java.util.Objects.requireNonNull(guard);
    }

    /**
     * P3: a mob leaving the world. Cause UNLOAD (its chunk, or its world) applies its pending clear now; DEATH and every
     * other cause drop it. MONITOR: it changes nothing the event carries. READ: Paper raises it with these causes
     * ({@code EntityRemoveEvent.Cause}: DEATH, DESPAWN, ..., UNLOAD, DISCARD).
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onAngerHolderRemoved(org.bukkit.event.entity.EntityRemoveEvent event) {
        if (abilityAnger == null) return;
        org.bukkit.event.entity.EntityRemoveEvent.Cause cause = event.getCause();
        abilityAnger.onRemoved(event.getEntity(), cause == org.bukkit.event.entity.EntityRemoveEvent.Cause.UNLOAD,
                cause == org.bukkit.event.entity.EntityRemoveEvent.Cause.DEATH);
        oneOfUs.forget(event.getEntity().getUniqueId());
    }

    /** P3: a world unloading applies every pending clear on a mob in it. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAngerWorldUnload(org.bukkit.event.world.WorldUnloadEvent event) {
        if (abilityAnger != null) abilityAnger.onWorldUnload(event.getWorld().getEntities());
    }

    /** P3, the crash path: a mob loaded carrying our anger marker and no pending clear is cleared. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onAngerHolderLoaded(org.bukkit.event.world.EntitiesLoadEvent event) {
        if (abilityAnger == null) return;
        for (org.bukkit.entity.Entity e : event.getEntities()) abilityAnger.onLoaded(e);
    }

    /** Binds the waypoints (the seat's W3, W5). Until bound, nothing here touches a channel or a marker. */
    public void bindWaypoints(io.github.butterflysmp.rpg.paper.waypoint.WaypointService waypoints) {
        this.waypoints = java.util.Objects.requireNonNull(waypoints);
    }

    private io.github.butterflysmp.rpg.paper.waypoint.WaypointService waypoints;

    /** Solar Divergence part 2, PR 2 (L3, L5, L7): the window's launch and float, told of his jump, teleport, world, glide and join. */
    public void bindLaunches(io.github.butterflysmp.rpg.paper.ultimate.LaunchService launches) {
        this.launches = java.util.Objects.requireNonNull(launches);
    }

    private io.github.butterflysmp.rpg.paper.ultimate.LaunchService launches;

    /**
     * L3: A LAUNCH is a jump while his window is open AND his current input holds jump (R1). MONITOR and ignoreCancelled:
     * a jump another handler cancelled did not happen. On his own thread, as every player event is.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLaunchJump(com.destroystokyo.paper.event.player.PlayerJumpEvent event) {
        if (launches != null) launches.onJump(event.getPlayer(), event.getPlayer().getCurrentInput().isJump());
    }

    /** L5, R5: a teleport ends the float. A change of world arrives as a teleport too, and as its own event below. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLaunchTeleport(org.bukkit.event.player.PlayerTeleportEvent event) {
        if (launches != null) {
            launches.interrupt(event.getPlayer(), io.github.butterflysmp.rpg.core.ultimate.LaunchFlight.End.TELEPORT);
        }
    }

    @EventHandler
    public void onLaunchWorldChange(org.bukkit.event.player.PlayerChangedWorldEvent event) {
        if (launches != null) {
            launches.interrupt(event.getPlayer(), io.github.butterflysmp.rpg.core.ultimate.LaunchFlight.End.WORLD_CHANGE);
        }
    }

    /** L5: starting to glide ends the float. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLaunchGlide(org.bukkit.event.entity.EntityToggleGlideEvent event) {
        if (launches != null && event.isGliding() && event.getEntity() instanceof Player p) {
            launches.interrupt(p, io.github.butterflysmp.rpg.core.ultimate.LaunchFlight.End.GLIDE);
        }
    }

    /** Solar Divergence part 3 (R10): the window attack, told of his teleport, world change and mount. */
    public void bindAttacks(io.github.butterflysmp.rpg.paper.ultimate.AttackService attacks) {
        this.attacks = java.util.Objects.requireNonNull(attacks);
    }

    private io.github.butterflysmp.rpg.paper.ultimate.AttackService attacks;

    /** R10: a teleport that stands ends his attack with no blast. A change of world arrives as a teleport too. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAttackTeleport(org.bukkit.event.player.PlayerTeleportEvent event) {
        if (attacks != null) {
            attacks.interrupt(event.getPlayer(), io.github.butterflysmp.rpg.core.ultimate.WindowAttacks.Interrupt.TELEPORT);
        }
    }

    /** R10 (R5): a change of world ends it, by its own event too. */
    @EventHandler
    public void onAttackWorldChange(org.bukkit.event.player.PlayerChangedWorldEvent event) {
        if (attacks != null) {
            attacks.interrupt(event.getPlayer(), io.github.butterflysmp.rpg.core.ultimate.WindowAttacks.Interrupt.WORLD_CHANGE);
        }
    }

    /** R10: becoming a passenger (a mount that stands) ends it with no blast. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAttackMount(org.bukkit.event.entity.EntityMountEvent event) {
        if (attacks != null && event.getEntity() instanceof Player him) {
            attacks.interrupt(him, io.github.butterflysmp.rpg.core.ultimate.WindowAttacks.Interrupt.PASSENGER);
        }
    }

    /** The Skreel Spear's pounce (the seat's brief K2, 2026-12-18): Shift, his world change; his quit and death below. */
    public void bindPounce(io.github.butterflysmp.rpg.paper.weapon.PounceService spearPounces) {
        this.spearPounces = java.util.Objects.requireNonNull(spearPounces);
    }

    private io.github.butterflysmp.rpg.paper.weapon.PounceService spearPounces;

    /**
     * K2: Shift down or up. MONITOR and never cancelled, so Shift is unchanged for everyone; the service acts only when his
     * main hand holds a weapon that binds sneak_charge.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPounceSneak(org.bukkit.event.player.PlayerToggleSneakEvent event) {
        if (spearPounces != null) spearPounces.onToggle(event.getPlayer(), event.isSneaking());
    }

    /** K2: a change of world ends his hold. */
    @EventHandler
    public void onPounceWorldChange(org.bukkit.event.player.PlayerChangedWorldEvent event) {
        if (spearPounces != null) {
            spearPounces.clear(event.getPlayer(), io.github.butterflysmp.rpg.core.weapon.PounceCharges.Reason.WORLD_CHANGE);
        }
    }

    /** LEVITATE (update 7, O9): a change of world ends his decoy, why=left_world; its body stands in the old world. */
    @EventHandler
    public void onDecoyWorldChange(org.bukkit.event.player.PlayerChangedWorldEvent event) {
        stoneCaster.decoys().onWorldChange(event.getPlayer());
    }

    /**
     * LEVITATE'S BODY TAKES NO DAMAGE, AND RECORDS WHAT A MOB'S HIT ON IT WOULD HAVE SENT (update 7, O6 and O7). Every damage
     * event whose victim is a decoy's body is cancelled, so nothing breaks it (the invulnerable flag would make it no valid
     * target: {@code DecoyService}'s javadoc).
     *
     * <p>AMENDMENT 2's C3 (2026-12-22): THE BODY RECORDS ONLY A HIT NO OTHER HANDLER OF OURS CANCELS. The first build
     * recorded at LOW, before {@code onFrozenMeleeAttack} (NORMAL) cancelled a frozen mob's swing, and this javadoc said the
     * opposite. Now ({@code Decoys.waitsForCancellers}): a hit by anything but a MOB records nothing and is cancelled HERE,
     * at LOW, so no later handler of ours prices it, as before; a MOB's hit is left to {@link #onDecoyBodyHitByMob}, at
     * HIGHEST, after every handler that could cancel it, which records it only if none did, and cancels it in every case.
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDecoyBodyDamaged(EntityDamageEvent event) {
        Entity body = event.getEntity();
        if (!io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(body)) return;
        Entity causing = causingOf(event);
        io.github.butterflysmp.rpg.core.ability.Decoys.Hitter hitter = decoyHitterOf(causing);
        if (io.github.butterflysmp.rpg.core.ability.Decoys.waitsForCancellers(hitter)) return;   // C3: onDecoyBodyHitByMob's
        event.setCancelled(true);
        stoneCaster.decoys().recordHit(body, causing == null ? "none" : causing.getType().name().toLowerCase(java.util.Locale.ROOT),
                hitter, false, 0.0, event.getDamage(), Optional.empty());   // not a mob's: records 0, claims nothing
    }

    /**
     * C3: A MOB'S HIT ON THE BODY, at HIGHEST and NOT ignoreCancelled, so it runs after every handler of ours that can cancel
     * a mob's damage event (the list, with priorities, is in the PR: LOWEST {@code onShotDamaged}, {@code onSummonDamaged},
     * {@code onSummonDealtThorns}, {@code onAlliedVanillaHit}, {@code onDownPlayerDamaged}, {@code onFightDragonHitsItsMage},
     * {@code onWonDragonDeals}, {@code onGatedDamage}, {@code onFightCrystalDamage}; NORMAL {@code onPlumeBodyDamage},
     * {@code onFrozenMeleeAttack}; HIGH {@code onPlayerSweepAttack}, {@code onPlayerMeleeAttack}, {@code onMobMeleeAttack},
     * {@code onFightDragonBreath}, {@code onEnvironmentalDamage}). Cancelled here in every case; recorded only when no one
     * cancelled it first.
     *
     * <p>WHAT IS RECORDED (AMENDMENT 3's D1, 2026-12-22; {@code Decoys.admitted}): melee (ENTITY_ATTACK) at the mob's seeded
     * attack, every time, as {@code onMobMeleeAttack} sends it to a player and consults no window; anything else (its
     * projectile, its blast) admitted through the body's own {@code DamageWindow} on the raw amount, as
     * {@code onEnvironmentalDamage} claims {@code damageWindow} for a player, and the claim priced by
     * {@code MobDamagePricing.price}. The body's amount is NOT scaled by the victim's difficulty (READ:
     * {@code DamageSource.scalesWithDifficulty} is read in {@code Player.hurtServer} only). CORRECTED 2026-12-22 (AMENDMENT
     * 4's E1): this said no undifficulting was applied. The raw amount goes through the player path's own function
     * ({@code Decoys.bodyRawAmount}, {@code VanillaDifficulty.undifficulted}) with the same guardian test, so a guardian's
     * HARD bonus comes off as it does for a player.
     *
     * <p>E2 (2026-12-22): a MOB's arrow-kind projectile whose hit the body took (recorded, or absorbed by its window) is
     * stopped and removed ({@code Decoys.removesProjectile}, {@code DecoyService.dropTakenProjectile}), AFTER the hit is
     * recorded, so it does not fly back; a hit another handler refused returned above and keeps vanilla's bounce.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDecoyBodyHitByMob(EntityDamageEvent event) {
        Entity body = event.getEntity();
        if (!io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(body)) return;
        Entity causing = causingOf(event);
        io.github.butterflysmp.rpg.core.ability.Decoys.Hitter hitter = decoyHitterOf(causing);
        if (!io.github.butterflysmp.rpg.core.ability.Decoys.waitsForCancellers(hitter)) return;   // LOW decided it
        boolean refused = event.isCancelled();
        event.setCancelled(true);                                            // the body takes no damage, in every case
        if (refused) return;                                                 // C3: another handler of ours cancelled it
        boolean melee = event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                && event instanceof EntityDamageByEntityEvent byEntity && byEntity.getDamager() == causing;
        double attack = 0.0;
        if (melee) {
            nameplates.seedCombatStats((LivingEntity) causing);   // idempotent: onMobMeleeAttack's seed
            attack = adapters.stats().attackValue(causing.getUniqueId());
        }
        double raw = io.github.butterflysmp.rpg.core.ability.Decoys.bodyRawAmount(event.getDamage(),
                difficultyOf(body.getWorld()), isGuardianBeam(event));   // E1: the player path's own undifficulting
        stoneCaster.decoys().recordHit(body, causing.getType().name().toLowerCase(java.util.Locale.ROOT), hitter, melee,
                attack, raw, mobSourceOf(event));   // D1: priced and admitted as for a player
        Entity direct = event instanceof EntityDamageByEntityEvent byDamager ? byDamager.getDamager() : null;
        if (io.github.butterflysmp.rpg.core.ability.Decoys.removesProjectile(direct instanceof org.bukkit.entity.AbstractArrow,
                hitter, melee, raw)) {
            stoneCaster.decoys().dropTakenProjectile((org.bukkit.entity.AbstractArrow) direct);   // E2: after the record
        }
    }

    private static Entity causingOf(EntityDamageEvent event) {
        DamageSource source = event.getDamageSource();
        return source == null ? null : source.getCausingEntity();
    }

    /** Who dealt a hit on the body, by the house's sides. */
    private io.github.butterflysmp.rpg.core.ability.Decoys.Hitter decoyHitterOf(Entity causing) {
        if (causing instanceof Player) return io.github.butterflysmp.rpg.core.ability.Decoys.Hitter.PLAYER;
        if (causing instanceof org.bukkit.entity.Mob mob) {
            return io.github.butterflysmp.rpg.paper.adapter.CombatSides.of(mob, adapters.keys())
                    == io.github.butterflysmp.rpg.core.mob.MobHostility.Side.SUMMON
                    ? io.github.butterflysmp.rpg.core.ability.Decoys.Hitter.SUMMON
                    : io.github.butterflysmp.rpg.core.ability.Decoys.Hitter.MOB;
        }
        return io.github.butterflysmp.rpg.core.ability.Decoys.Hitter.NONE;
    }

    /** LEVITATE'S BODY CANNOT BE EDITED (O6): no player takes or puts an item on it. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDecoyBodyManipulated(PlayerArmorStandManipulateEvent event) {
        if (io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(event.getRightClicked())) event.setCancelled(true);
    }

    /**
     * LEVITATE'S BODY CANNOT BE EDITED (O6): no right click on it does anything. AMENDMENT 1's A4 (2026-12-22): the plain
     * {@code PlayerInteractEntityEvent}, which a name tag, a lead, shears and every item use raise, and which its
     * {@code ...AtEntityEvent} subclass also reaches.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDecoyBodyInteracted(org.bukkit.event.player.PlayerInteractEntityEvent event) {
        if (io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(event.getRightClicked())) event.setCancelled(true);
    }

    /**
     * AMENDMENT 1's A4 (2026-12-22): NOTHING MOVES THE BODY. Each push that raises an event is cancelled here (a knockback
     * of any cause: an explosion, a wind charge, a hit; a fishing hook catching it; a vehicle colliding with it or taking it
     * in; any mount, either way round); what raises none (a piston, flowing water) is undone by the anchor
     * ({@code DecoyService.startAnchor}).
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDecoyBodyKnockback(org.bukkit.event.entity.EntityKnockbackEvent event) {
        if (io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDecoyBodyFished(org.bukkit.event.player.PlayerFishEvent event) {
        if (io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(event.getCaught())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDecoyBodyCollided(org.bukkit.event.vehicle.VehicleEntityCollisionEvent event) {
        if (!io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(event.getEntity())) return;
        event.setCancelled(true);
        event.setCollisionCancelled(true);
        event.setPickupCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDecoyBodyEntered(org.bukkit.event.vehicle.VehicleEnterEvent event) {
        if (io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(event.getEntered())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDecoyBodyMounted(org.bukkit.event.entity.EntityMountEvent event) {
        if (io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(event.getEntity())
                || io.github.butterflysmp.rpg.paper.decoy.DecoyService.isBody(event.getMount())) {
            event.setCancelled(true);
        }
    }

    /**
     * AMENDMENT 1's A2a (2026-12-22): A PROJECTILE HE LAUNCHED ends his Levitate, at the launch; AMENDMENT 2's C5: always
     * ({@code DecoyService.onLaunch} says why no launch of his is a Summoner weapon's). MONITOR and ignoreCancelled: only a
     * launch that happened. READ: the
     * vanilla-driven bow's shot ({@code onVanillaShot}, {@code VanillaShots.onShot}) raises no accepted cast, so this is
     * its only end; a cast of ours that also launches already ended it at the accept, and the end is idempotent.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDecoyLaunch(ProjectileLaunchEvent event) {
        if (event.getEntity().getShooter() instanceof Player p) stoneCaster.decoys().onLaunch(p);
    }

    /** L7: at join, no modifier under the window's keys is left on him. */
    @EventHandler
    public void onLaunchJoin(PlayerJoinEvent event) {
        if (launches != null) launches.onJoin(event.getPlayer());
    }

    /** W5: a chunk loaded; a waypoint standing in it gets its marker back (a marker is never saved). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWaypointChunkLoad(org.bukkit.event.world.ChunkLoadEvent event) {
        if (waypoints != null) waypoints.onChunkLoad(event.getChunk());
    }

    /** W3: a quit ends his channel. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWaypointQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        if (waypoints != null) waypoints.onQuit(event.getPlayer());
    }

    /** W3: a death ends his channel (a cancelled death, inside a fight, is no death; no channel runs there). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWaypointDeath(PlayerDeathEvent event) {
        if (waypoints != null) waypoints.onDeath(event.getPlayer());
    }

    /** One of Us: a leaving player's Fire Resistance stops being ours to remove (it lapses on its own). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onOneOfUsQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        if (oneOfUs != null) oneOfUs.forgetPlayer(event.getPlayer().getUniqueId());
    }

    /**
     * S8, THE AMMO TOOLTIP ACROSS A CREATIVE SWITCH (the seat's A5, 2026-12-07). The packet listener decorates a survival
     * viewer's ammunition and not a creative one's, deciding by the mode packet his client was last sent. READ (26.3,
     * {@code ServerPlayer.setGameMode}): a mode change re-sends NO slot, so his client would keep the copies it holds,
     * decorated in creative (and written back into the server's items when he moves one) or undecorated in survival. So
     * his open view is re-sent from the main thread a tick later, after the mode packet has gone: the listener then
     * decides every slot with the new mode. Only a switch INTO or OUT OF creative, and only one that happened.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAmmoTooltipGameModeChange(org.bukkit.event.player.PlayerGameModeChangeEvent event) {
        Player player = event.getPlayer();
        boolean wasCreative = player.getGameMode() == org.bukkit.GameMode.CREATIVE;
        boolean nowCreative = event.getNewGameMode() == org.bukkit.GameMode.CREATIVE;
        if (wasCreative == nowCreative) return;
        adapters.scheduler().onEntityLater(player, player::updateInventory, 1);
    }

    /**
     * CONVERT ON ARRIVAL, EVERY LIVE ROUTE (the seat's brief, part h). READ, the pinned server jar:
     * {@code ServerPlayer$2.slotChanged} is the {@code ContainerListener} that {@code ServerPlayer.initMenu} attaches to
     * EVERY menu the player has (from {@code initInventoryMenu}, {@code openMenu}, {@code openHorseInventory} and one more
     * call site). It fires {@code PlayerInventorySlotChangeEvent} for any changed slot whose container IS the player's own
     * {@code Inventory}, result slots excepted. So a ground pickup, a chest or container take, a trade result, {@code /give},
     * creative and a picked-up mob drop all arrive here, under any open screen.
     *
     * <p>The event fires inside the menu's broadcast, so the slot is converted on the player's next scheduled tick, and
     * only if it still holds an untagged item the same gear claims (a weapon; an armour piece, a tool or a shield since
     * 2026-12-17; or an upgrade's result). An armour or off-hand slot is a slot like any other here: the slot is the
     * inventory's own index (36 to 39 the armour, 40 the off hand), so a worn vanilla piece is replaced by ours in the slot
     * it is worn in, and a vanilla shield in the off hand by ours in the off hand.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventorySlotChange(io.papermc.paper.event.player.PlayerInventorySlotChangeEvent event) {
        // S10 (2026-12-06): THE MIRROR NEVER SHOWS A BOW THAT IS NOT HELD. A held ITEM can change with no held-SLOT
        // change (a different bow put into the selected slot: GATE-ranger-rework's READ (b)), which onHeldItemChange
        // never hears. FIRST, before the air return below: a bow taken OUT of a slot arrives here as air, and must still
        // turn the mirror back to the star. The decision is NexusMirror.slotChangeRedraws's javadoc; the write hops to his
        // next tick, as convertArrival's does below, because this fires inside the menu's broadcast.
        if (io.github.butterflysmp.rpg.paper.nexus.NexusMirror.slotChangeRedraws(adapters,
                event.getOldItemStack(), event.getNewItemStack())) {
            Player holder = event.getPlayer();
            // The MIRROR slotchange line is written UNDER THE TRACE ONLY (the seat's A4, 2026-12-06): every shot and reload
            // of a quiver weapon re-stamps it, so unconditionally it wrote a line per shot in normal play.
            adapters.scheduler().onEntity(holder, () -> io.github.butterflysmp.rpg.paper.nexus.NexusMirror
                    .redrawForSlotChange(holder, adapters,
                            line -> { if (adapters.mobTrace().getAsBoolean()) plugin.getLogger().info(line); }));
        }
        ItemStack now = event.getNewItemStack();
        if (now == null || now.getType().isAir()) return;
        // THE CATALOGUE (K3): the ONE place a discovery is decided. A minted item reaching any slot of his own inventory
        // (armour and off hand included) is discovered; a plain claimed item is minted below and discovered on the
        // slot change that minting causes. See Catalogue's class note for what this event does and does not see.
        adapters.catalogue().possess(event.getPlayer(), now, "slot-change");
        var decision = arrivals.decide(io.github.butterflysmp.rpg.paper.weapon.ArrivalConverter.tagged(now, adapters.keys()),
                materialTokenOf(now));
        if (decision.kind() != io.github.butterflysmp.rpg.core.weapon.ArrivalClaims.Kind.MINT) return;
        Player player = event.getPlayer();
        int slot = event.getSlot();
        adapters.scheduler().onEntity(player, () -> convertArrival(player, slot, decision.weaponId(), "slot-change"));
    }

    /** Convert the item in {@code slot} if it is still an untagged item {@code weaponId} claims; one ARRIVAL line each. */
    private void convertArrival(Player player, int slot, String weaponId, String via) {
        ItemStack current = player.getInventory().getItem(slot);
        if (current == null || current.getType().isAir()) return;
        var again = arrivals.decide(io.github.butterflysmp.rpg.paper.weapon.ArrivalConverter.tagged(current, adapters.keys()),
                materialTokenOf(current));
        if (again.kind() != io.github.butterflysmp.rpg.core.weapon.ArrivalClaims.Kind.MINT || !weaponId.equals(again.weaponId())) {
            return;
        }
        gearOf(weaponId).ifPresent(weapon -> {   // RULING P: any upgrade result, not only a weapon
            int wear = current.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable d ? d.getDamage() : 0;
            int vanillaEnchants = current.getEnchantments().size();
            ItemStack minted = io.github.butterflysmp.rpg.paper.weapon.ArrivalConverter.convert(current, weapon, player, adapters);
            player.getInventory().setItem(slot, minted);
            plugin.getLogger().info("ARRIVAL minted player=" + player.getName() + " slot=" + slot + " material="
                    + materialTokenOf(current) + " weapon=" + weaponId + " wear=" + wear + " vanilla_enchants="
                    + vanillaEnchants + " score=" + minted.getItemMeta().getPersistentDataContainer().get(
                            adapters.keys().gearScore, org.bukkit.persistence.PersistentDataType.INTEGER)
                    + " via=" + via);
        });
    }

    /**
     * The gear an arrival claim names (RULING P, the seat's addendum 1 to the tools brief, 2026-12-02): a weapon, a tool,
     * an armor piece or, since 2026-12-17, a SHIELD, by its id; the claims never name an accessory. The lookup is
     * {@code ArrivalConverter.gearOf}, so a test can resolve every shipped claim through the same four registries.
     */
    private java.util.Optional<io.github.butterflysmp.rpg.core.weapon.GearDefinition> gearOf(String id) {
        return io.github.butterflysmp.rpg.paper.weapon.ArrivalConverter.gearOf(id, weapons, tools, armor, shields);
    }

    /** THE BACKSTOP: on join, every plain claimed item already in his inventory converts (part h: "converts on join"). */
    private void convertArrivalsOnJoin(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || item.getType().isAir()) continue;
            var decision = arrivals.decide(io.github.butterflysmp.rpg.paper.weapon.ArrivalConverter.tagged(item, adapters.keys()),
                    materialTokenOf(item));
            if (decision.kind() == io.github.butterflysmp.rpg.core.weapon.ArrivalClaims.Kind.MINT) {
                convertArrival(player, slot, decision.weaponId(), "join");
            }
        }
    }

    /** Binds the smithing upgrades. Until bound, every minted weapon and tool is refused at the table (never silently lost). */
    public void bindSmithing(io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades upgrades) {
        this.smithing = java.util.Objects.requireNonNull(upgrades);
    }

    /** The weapon id of a minted item, or null for a plain one. */
    private String weaponIdOf(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(adapters.keys().weaponId,
                org.bukkit.persistence.PersistentDataType.STRING);
    }

    /**
     * The id a smithing upgrade is declared by (the seat's brief of 2026-12-02, T3, and its addendum's RULING A: one
     * mechanism for weapons, tools and armor): a minted weapon's, else a minted tool's, else a minted ARMOR piece's, but the
     * armor piece's only at a template the table declares ({@code SmithingUpgrades.declaresTemplate}), because armor alone
     * has a vanilla use besides the upgrade: a trim stays vanilla's. Null for any other item. Shields and accessories are not
     * asked.
     */
    private String smithableIdOf(ItemStack item, String template) {
        String weapon = weaponIdOf(item);
        if (weapon != null) return weapon;
        String tool = ToolItems.toolId(item, adapters.keys()).orElse(null);
        if (tool != null) return tool;
        return smithing.declaresTemplate(template)
                ? io.github.butterflysmp.rpg.paper.weapon.ArmorItems.armorId(item, adapters.keys()).orElse(null) : null;
    }

    /** The upgrade's result, minted from the base by its own kind's upgrade; null (no result) if the id names none. */
    private ItemStack upgradeOf(ItemStack base, String resultId) {
        var weapon = weapons.find(resultId);
        if (weapon.isPresent()) return WeaponItems.upgrade(base, weapon.get(), adapters);
        var tool = tools.find(resultId);
        if (tool.isPresent()) return ToolItems.upgrade(base, tool.get(), adapters);
        return armor.find(resultId)
                .map(piece -> io.github.butterflysmp.rpg.paper.weapon.ArmorItems.upgrade(base, piece, adapters)).orElse(null);
    }

    private static String materialTokenOf(ItemStack item) {
        return item == null || item.getType().isAir() ? null : item.getType().getKey().getKey();
    }

    /**
     * NETHERITE AT THE SMITHING TABLE (the seat's brief, part g; Ben: "Yes"). READ, the pinned paper-api:
     * {@code PrepareSmithingEvent} extends {@code PrepareResultEvent} and carries the result; {@code SmithingInventory}
     * exposes {@code getInputTemplate}, {@code getInputEquipment} and {@code getInputMineral}. Core decides:
     * <ul>
     *   <li>UPGRADE: the result is the base re-minted as the upgrade, carrying enchants, wear (clamped) and gear score;</li>
     *   <li>REFUSE: a minted weapon or tool with no declared upgrade has NO result, so nothing can be taken and no ingot is
     *       spent (the survey's 2e: it used to lose its identity silently);</li>
     *   <li>NOT_OURS: a plain item, left to vanilla.</li>
     * </ul>
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepareSmithing(org.bukkit.event.inventory.PrepareSmithingEvent event) {
        org.bukkit.inventory.SmithingInventory inv = event.getInventory();
        ItemStack base = inv.getInputEquipment();
        String template = materialTokenOf(inv.getInputTemplate());
        io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades.Decision decision = smithing.decide(smithableIdOf(base, template),
                template, materialTokenOf(inv.getInputMineral()));
        switch (decision.kind()) {
            case NOT_OURS -> { }
            case REFUSE -> event.setResult(null);
            case UPGRADE -> event.setResult(upgradeOf(base, decision.result()));
        }
    }

    /** The witness for the smith row: one SMITH line when an upgraded weapon is taken from the table. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSmithItem(org.bukkit.event.inventory.SmithItemEvent event) {
        ItemStack result = event.getInventory().getResult();
        String template = materialTokenOf(event.getInventory().getInputTemplate());
        String from = smithableIdOf(event.getInventory().getInputEquipment(), template);
        String to = smithableIdOf(result, template);
        if (from == null || to == null) return;
        var pdc = result.getItemMeta().getPersistentDataContainer();
        int wear = result.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable d ? d.getDamage() : -1;
        plugin.getLogger().info("SMITH took player=" + event.getWhoClicked().getName() + " from=" + from + " to=" + to
                + " material=" + result.getType().getKey().getKey() + " wear=" + wear + "/" + io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.maxOf(result).orElse(0)
                + " enchant_data=" + pdc.get(adapters.keys().enchantData, org.bukkit.persistence.PersistentDataType.STRING)
                + " score=" + pdc.get(adapters.keys().gearScore, org.bukkit.persistence.PersistentDataType.INTEGER));
    }

    /**
     * BEN'S PUNCH (2026-12-12: "Yes punching should do 5"): our damage for a melee hit on a mob with no weapon of ours in
     * hand, from {@code content/world_damage.yml}. Empty until bound or when the loader refused it: a punch then deals
     * nothing, as before. Read by {@link #onPlayerMeleeAttack}.
     */
    private java.util.OptionalDouble punchDamage = java.util.OptionalDouble.empty();

    /** Binds the punch's authored amount ({@code WorldDamageLoader.Rules.punchDamage}). */
    public void bindPunch(java.util.OptionalDouble damage) {
        this.punchDamage = java.util.Objects.requireNonNull(damage);
    }

    /** The spear charge's rule ({@code WorldDamageLoader.Rules.spearCharge}, 2026-12-14); empty: a charge deals nothing of ours. */
    private java.util.Optional<io.github.butterflysmp.rpg.core.combat.SpearCharge.Rule> spearCharge = java.util.Optional.empty();

    public void bindSpearCharge(java.util.Optional<io.github.butterflysmp.rpg.core.combat.SpearCharge.Rule> rule) {
        this.spearCharge = java.util.Objects.requireNonNull(rule);
    }

    /** Binds the void rule and the hit marks the HURT line reads. */
    public void bindVoidRule(java.util.OptionalDouble share, io.github.butterflysmp.rpg.paper.health.VoidHits hits) {
        this.voidShare = java.util.Objects.requireNonNull(share);
        this.voidHits = java.util.Objects.requireNonNull(hits);
    }

    /**
     * The blocks whose vanilla screen we replace outright, and what opens INSTEAD.
     *
     * <p><b>A table rather than a second hand-written if-block, because this rule has a documented
     * history of being got wrong.</b> The enchanting table's own comment records that its cancel
     * once sat inside the {@code !isSneaking} guard, so a sneak-right-click skipped the block
     * entirely, nothing cancelled the event, and the vanilla enchanting screen opened -- the one
     * screen the hijack exists to replace. Writing that shape a second time by hand is a bet that
     * any future correction lands in both copies. Here there is one copy, in
     * {@link #openHijackedBlock}, and the third hijack is free: {@code Menu}'s own javadoc already
     * names the anvil and class-select screens as coming.
     *
     * <p>The opener takes the clicked block because the enchanting table needs it (bookshelf power
     * is frozen at open); the crafting table ignores it. One signature beats two.
     *
     * <p>Built in the CONSTRUCTOR rather than as a field initialiser: the openers close over
     * {@code weapons}, {@code adapters} and friends, and a field initialiser runs before the
     * constructor body assigns them, which definite-assignment analysis rejects outright.
     */
    private final Map<Material, BiFunction<Player, Block, Menu>> hijackedBlocks;

    /** The Ability Stone's input side (PLAN-build-system.md section 2.5). */
    private final StoneCaster stoneCaster;
    /** Mining slice 1 (PLAN-mining.md 5.4). Every handler below that names it runs on the main thread. */
    private final MiningService mining;
    private final io.github.butterflysmp.rpg.paper.selftest.SelfTestService selfTest;
    /** "The element of this creature", for the Phage's growth (the plan's step R4). */
    private final io.github.butterflysmp.rpg.core.mob.MobElementResolver mobElements;
    /** The Knell's beam (dragon-mobs step R5): a loop per beam mob, started on its add, stopped on its remove. */
    private final io.github.butterflysmp.rpg.paper.health.MobBeamer beams;
    /** The Phalanx's shot (dragon-mobs step R7a): a loop per Phalanx, and the carriers it owns. */
    private final io.github.butterflysmp.rpg.paper.health.MobShooter shots;
    /** The Skreel pair (dragon-mobs step R8): a loop per pair, on the mount; and the target block. */
    private final io.github.butterflysmp.rpg.paper.health.MobPouncer pounces;
    /** The Phage's own fuse (the void implosion's Part C): told of each appearance, removal and new viewer. */
    private final io.github.butterflysmp.rpg.paper.health.PhageFuser fuser;
    /** The dev fight fixture (GATE-fight-ring.md): a mob a player kills while it runs is fed to its ring. */
    private final io.github.butterflysmp.rpg.paper.fight.FightFixtures fights;
    private final io.github.butterflysmp.rpg.paper.summon.SummonService summons;

    public RpgListeners(CooldownTracker cooldowns, FireCadence fireCadence,
                        ResourcePool resources, ProfileService profiles,
                        WeaponRegistry weapons, ShieldRegistry shields, ArmorRegistry armor,
                        ToolRegistry tools,
                        WeaponService weaponService,
                        AdapterContext adapters,
                        PlayerHealthSystem healthSystem, MobNameplateManager nameplates,
                        StatsBarSystem statsBar, HealthRegenSystem healthRegen,
                        Plugin plugin, RecipeRegistry recipes,
                        VaultService vaults, StoneCaster stoneCaster, MiningService mining,
                        io.github.butterflysmp.rpg.paper.selftest.SelfTestService selfTest,
                        io.github.butterflysmp.rpg.core.mob.MobElementResolver mobElements,
                        io.github.butterflysmp.rpg.paper.health.MobBeamer beams,
                        io.github.butterflysmp.rpg.paper.health.MobShooter shots,
                        io.github.butterflysmp.rpg.paper.health.MobPouncer pounces,
                        io.github.butterflysmp.rpg.paper.health.PhageFuser fuser,
                        io.github.butterflysmp.rpg.paper.fight.FightFixtures fights,
                        io.github.butterflysmp.rpg.paper.summon.SummonService summons) {
        this.fights = fights;
        this.summons = summons;   // 3b: a summon cast is decided before it is charged; its lifecycle hooks
        this.fuser = fuser;
        this.pounces = pounces;
        this.shots = shots;
        this.beams = beams;
        this.mobElements = mobElements;
        this.stoneCaster = stoneCaster;
        this.mining = mining;
        this.selfTest = selfTest;
        this.plugin = plugin;
        this.vaults = vaults;
        this.recipes = recipes;
        this.cooldowns = cooldowns;
        this.fireCadence = fireCadence;
        this.resources = resources;
        this.profiles = profiles;
        this.weapons = weapons;
        this.shields = shields;
        this.armor = armor;
        this.tools = tools;
        this.weaponService = weaponService;
        this.adapters = adapters;
        this.plumeDraw = new PlumeDraw(weapons, adapters, weaponService, cooldowns, fireCadence);
        this.slingshotDraw = new io.github.butterflysmp.rpg.paper.weapon.SlingshotDraw(weapons, adapters, weaponService,
                cooldowns, fireCadence);
        this.vanillaShots = new io.github.butterflysmp.rpg.paper.weapon.VanillaShots(adapters, weapons, cooldowns, profiles);
        this.recipeCatalogue = new RecipeCatalogue(adapters);
        this.healthSystem = healthSystem;
        this.nameplates = nameplates;
        this.statsBar = statsBar;
        this.healthRegen = healthRegen;

        this.hijackedBlocks = Map.of(
                Material.ENCHANTING_TABLE,
                (player, block) -> new EnchantMenu(player, weapons, shields, armor, tools, adapters, block),
                Material.CRAFTING_TABLE,
                (player, block) -> new CraftingMenu(player, adapters, recipeCatalogue),
                // THE GRINDSTONE IS ONE MAP ENTRY, AND THE SNEAK-GUARD BUG CANNOT REPRODUCE HERE.
                // openHijackedBlock cancels UNCONDITIONALLY, above the isSneaking check -- the fix
                // PLAN-enchant-table-ui rows 4b/4c paid for. A grindstone route written as its own
                // listener method would have had to re-derive that ordering; written as a table
                // entry it inherits it and cannot get it wrong.
                Material.GRINDSTONE,
                (player, block) -> new GrindstoneMenu(player, weapons, shields, armor, tools,
                        adapters),
                // *** THE ANVIL IS THREE MATERIALS, AND TWO OF THEM ARE THE TRAP. ***
                //
                // ANVIL, CHIPPED_ANVIL and DAMAGED_ANVIL are separate Material constants -- an
                // anvil degrades as it is used, so the chipped and damaged states are what a
                // lived-in world mostly contains. Hijacking only the pristine one leaves the
                // OTHER TWO OPENING VANILLA, which is the one screen this entry exists to replace,
                // and it would look like a bug that "sometimes" happens.
                //
                // Verified against the pinned paper-api rather than remembered: all three exist on
                // 26.1.2.build.74-stable.
                //
                // BEN'S RULING, SLICE 13a: vanilla rename and vanilla repair are BOTH GONE, and
                // there is no fallthrough for either. Renaming has no place in this project;
                // repair is a later conversation and is parked in NEXT.md with its trigger. So
                // after this entry NOTHING in the game restores durability except /rpg durability,
                // which is a dev route -- that is the ruling, not a regression.
                //
                // NO BREADCRUMB, like the grindstone and the crafting table: opened from the block
                // there is no hub in the story, so the anvil's Back cell is bar rather than button.
                Material.ANVIL,
                (player, block) -> new AnvilMenu(player, weapons, shields, armor, tools, adapters),
                Material.CHIPPED_ANVIL,
                (player, block) -> new AnvilMenu(player, weapons, shields, armor, tools, adapters),
                Material.DAMAGED_ANVIL,
                (player, block) -> new AnvilMenu(player, weapons, shields, armor, tools, adapters),
                // *** THE ENDER CHEST, AND IT IS THE ONLY HIJACK THAT TAKES SOMETHING AWAY. ***
                //
                // The other three replace a screen with a better screen. This one replaces the
                // player's 27 vanilla stacks with our own storage, so their things are behind a
                // container they can no longer open until the migration copies them -- which is why
                // the migration is part of THIS PR and not a later one.
                //
                // NO BREADCRUMB. Opened from the block there is no hub in the story, so the vault's
                // Back cell is filler -- CraftingMenuLayout.BACK_SLOT's rule, which the crafting
                // table's entry above relies on in exactly the same way.
                //
                // AND IT OPENS AT EVERY LEVEL, per NexusStationGate's heading: a sub-20 player gets
                // the screen with PAGE 1 OPEN and the other six locked. That is what makes the
                // third locked lore line "An ender chest opens this same vault" true rather than a
                // promise of vanilla storage that is no longer there.
                //
                // *** THIS READ "seven locked pages" UNTIL 2026-09-20, AND IT WAS TRUE WHEN
                // WRITTEN. *** Page 1 cost level 20 under the old ruling, so a sub-20 player really
                // did get seven locked pages and the block really did give them nothing. The
                // 2026-09-18 page-1-free ruling moved that 20 onto the HUB SHORTCUT and left page 1
                // at VaultPageGate.FREE, so the block now gives real storage immediately --
                // unlockedPageCount is "1 for a new player, never 0", and every level below 20 has
                // exactly that one page, since the next threshold is 25.
                //
                // *** THE STALENESS RAN THE SAFE WAY AND IS FIXED ANYWAY, WHICH IS THE POINT. ***
                // The ruling made the lore line MORE true, not less. But this is the sentence that
                // JUSTIFIES that line, and a stale justification is worse than none: the next
                // reader checks the count, finds it wrong, and has no way to tell whether the claim
                // it defends is wrong too. A queued work item to reword the lore was refuted by
                // exactly that route -- see this commit's message.
                Material.ENDER_CHEST,
                (player, block) -> new NexusVaultMenu(player, adapters, profiles, vaults));
    }

    /**
     * A datapack reload wipes every recipe we registered. Put them back.
     *
     * <h2>THE DEFECT THIS CLOSES, OBSERVED 2026-09-04 AS GATE ROW R2</h2>
     *
     * Vanilla {@code /reload} rebuilds the server's recipe manager and does <b>NOT</b> re-enable
     * plugins. {@code onEnable} is the only thing that calls {@code registerAll}, so before this
     * handler existed the Flint Staff's recipe was <b>silently gone until the next restart</b>: the
     * craft simply stopped working, nothing logged, nothing warned.
     *
     * <p><b>Scoped to the REGISTRAR, not to the content.</b> This is not a property of the Flint
     * Staff -- it is a property of anything registered into the recipe manager at enable time on
     * this build, so the next mechanism that registers something meets it too. Fixing it here means
     * that mechanism inherits the fix instead of rediscovering the bug.
     *
     * <h2>Why this ships WITH the mechanism rather than as its own slice</h2>
     *
     * Not "never ship a known defect" -- this slice deliberately ships one, and says so: scorch is
     * {@code kind: fire}, so the Flint Staff's burn is vanilla-rated and does not credit the caster.
     * That gap is <b>STATED</b>: written in the content file, filed as a named debt, explainable to
     * a player who notices.
     *
     * <p>This one was <b>SILENT</b>. And the alternative to fixing it was a caveat carried on every
     * remaining gate row -- "never run this after a /reload" -- which is the decisive argument:
     * <b>a caveat that must be remembered on every row is one that gets forgotten.</b> That is the
     * {@code continue}-inside-the-loop against {@code STATUS_SLOTS}, and the memory version was
     * watched to fail this same week: the stale-jar trap was disarmed by {@code set -e} happening
     * to fire, not by anyone remembering it was armed.
     *
     * <p><b>Re-entry is safe because the registrar was already written for it</b> -- remove-then-add
     * unconditionally, so a key that survived and a key that vanished take the same path. That was
     * written to avoid depending on an undocumented answer, and it is what makes this handler three
     * lines instead of a redesign.
     *
     * <h2>DO NOT ADD A CATALOGUE INVALIDATION HERE</h2>
     *
     * It is the reflexive move and it is wrong. {@code RecipeCatalogue} caches for the server's
     * lifetime and holds key, tier and ingredients -- none of which a drop-and-re-add under the SAME
     * key changes -- and {@code RecipeCatalogue.resolve} re-checks the live roster on every click
     * regardless. Invalidating would throw away a correct cache to fix nothing.
     */
    /**
     * A HOPPER MAY NOT EAT ONE OF OUR MARKERS. Without this, it duplicates items into the economy.
     *
     * <p>A marker -- a thrown ember, a projectile's rendered body -- is a REAL item stack that
     * nobody paid for. Three things collect items and each has to be told separately:
     * {@code setCanPlayerPickup(false)} and {@code setCanMobPickup(false)} handle two of them on the
     * entity, in {@code PaperCombatWorld.configureMarker}. <b>A hopper consults neither.</b>
     * {@code HopperBlockEntity.getItemsAtAndAbove} filters only on {@code ENTITY_STILL_ALIVE}, and
     * {@code addItem(Container, ItemEntity)} copies the stack in and discards the entity -- there is
     * no pickup-delay check anywhere on that path. So the third collector is refused here, at the
     * only place it can be.
     *
     * <p><b>This fixes a PRE-EXISTING defect, surfaced by a gate row rather than introduced by the
     * change that found it.</b> {@code throw_embers} has thrown real blaze powder through the same
     * shared configuration since it shipped, and an ember is an EASIER hopper target than a bolt,
     * not a harder one: it lands and rests for its whole fuse, while a bolt is only ever passing
     * through.
     *
     * <p>Gated on the entity tag, never on the material, so a genuine flint or blaze-powder drop a
     * player earned is collected exactly as vanilla intends. The tag is on the ENTITY and not the
     * stack for the same reason: the stack must stay ordinary, or a marker that somehow was
     * collected would put a tagged item into circulation.
     *
     * <p>Covers hopper minecarts as well as hoppers -- both reach an inventory through this one
     * event, which is why it is cancelled here rather than in a block-specific handler.
     */
    @EventHandler
    public void onHopperPickup(InventoryPickupItemEvent event) {
        if (event.getItem().getPersistentDataContainer()
                .has(adapters.keys().markerEntity, PersistentDataType.BYTE)) {
            event.setCancelled(true);
        }
    }

    /**
     * THE ARROW BODY MUST NEVER BE PICKED UP, AND THIS IS THE DETECTOR RATHER THAN THE FIX.
     *
     * <p>The fix is {@code PaperCombatWorld.spawnBoltMarker}'s
     * {@code setPickupStatus(DISALLOWED)}. With it, {@code AbstractArrow.playerTouch} refuses
     * before this event is ever raised, so <b>this handler should never fire</b>.
     *
     * <p><b>It is kept, and it is LOUD, because the thing it guards reads REDUNDANT and is not.</b>
     * {@code playerTouch}'s guard is {@code isInGround() OR isNoPhysics()} -- and the body runs with
     * {@code noPhysics} on, which satisfies that disjunction IN MID-AIR. An ordinary flying arrow is
     * unpickable because it is neither; ours is pickable-in-principle for exactly the reason it
     * passes through walls. Delete the {@code DISALLOWED} call as tidy-up and every player who walks
     * through a bolt mints a free arrow.
     *
     * <p><b>A silent cancel would hide exactly the failure it exists for</b> -- same argument, same
     * shape, as {@code PlumeDraw.suppressManagedBowShot}. A guard that logs when it fires cannot be
     * hollow: its firing IS the detector.
     */
    @EventHandler
    public void onPlumeBodyPickup(PlayerPickupArrowEvent event) {
        if (!event.getArrow().getPersistentDataContainer()
                .has(adapters.keys().markerEntity, PersistentDataType.BYTE)) {
            return;
        }
        event.setCancelled(true);
        adapters.log().warning(
                "[plume] PlayerPickupArrowEvent fired for a MARKER BODY, picked up by "
                        + event.getPlayer().getName() + " -- setPickupStatus(DISALLOWED) DID NOT"
                        + " TAKE. playerTouch's guard is `isInGround() OR isNoPhysics()`, and the"
                        + " body runs noPhysics, so nothing else refuses this. The pickup is"
                        + " cancelled here, but a free arrow was one call away from entering the"
                        + " economy -- see PaperCombatWorld.spawnBoltMarker.");
    }

    /**
     * *** THE ENTITY-HIT CANCEL. THIS IS THE MECHANISM, AND IT IS NEW. ***
     *
     * <p>The Plume's body is a REAL vanilla arrow now -- physics on, so it finds hit entities and
     * raises this event. {@code castRay} owns every hit in this engine, so a hit FROM the body would
     * be a second, competing resolution: damage the ability never authored, on a target the flight
     * may not have chosen, plus vanilla knockback and the arrow's own removal.
     *
     * <h2>WHY CANCELLING IS ENOUGH, MEASURED FROM THE PINNED JAR</h2>
     *
     * <p>{@code Projectile.preHitTargetOrDeflectSelf} raises this event and then reads its own
     * {@code hitCancelled} flag: <b>if it is set, {@code hitTargetOrDeflectSelf} is never called</b>,
     * so {@code onHit} and {@code AbstractArrow.onHitEntity} never run. That one method is where
     * {@code hurtOrSimulate}, {@code doKnockback} and {@code discard} all live. <b>Cancelling
     * removes all three at once.</b>
     *
     * <h2>*** WHAT IT DOES NOT PREVENT, AND THE GATE ROW SAYS SO RATHER THAN PROMISING OTHERWISE ***</h2>
     *
     * <p>{@code stepMoveAndHit} calls {@code setPos(firstHit.getLocation())} <b>BEFORE</b> the event
     * is raised. So a mob in the path still CLAMPS the body to its surface for that tick -- a
     * one-tick hitch of up to the bolt's per-tick step, which is 2.5 blocks on the Plume. The next
     * tick {@link PaperCombatWorld#driveMarker} sets the velocity again and the body flies on, so it
     * passes through rather than stopping. <b>A pass-through is not a clean pass-through</b>, and the
     * boot row is what says whether that hitch is visible.
     *
     * <p>For an ARROW, {@code ENTITY} only. A BLOCK hit is left alone deliberately: the body is meant
     * to stick, and the armed lifetime removes it on the next tick -- see {@code spawnArrowBody}.
     *
     * <h2>A FIREBALL BODY HAS ITS BLOCK HITS CANCELLED TOO, AND THE KIND TEST IS WHY THE ARROW STILL STICKS</h2>
     *
     * <p>LEGACY-B. A fireball's block hit reaches {@code BlockState.onProjectileHit} unless
     * {@code hitCancelled}, and through it {@code TntBlock} PRIMES (the fireball is always on fire) and
     * {@code CampfireBlock} LIGHTS -- read from the jar, {@code PLAN-legacy-b.md} section 2.2. Cancelling
     * sets {@code hitCancelled}, and {@code Projectile.onHitBlock} then returns before that call. <b>It
     * does not keep the body</b>: {@code SmallFireball.onHit} discards it on any contact, cancelled or
     * not, and the flight resolves on its own ray. <b>And it does not stop fire placement</b>, which is
     * not gated on {@code hitCancelled}; {@code setIsIncendiary(false)} at the spawn does that.
     *
     * <p>Keyed on the body's TYPE, so an arrow's block hit is still left alone. <b>Sole witness: gate
     * row LB5 (b)</b>, the TNT that does not prime. No unit test can raise this event.
     */
    @EventHandler(ignoreCancelled = true)
    public void onPlumeBodyHit(ProjectileHitEvent event) {
        // A block hit is not ours to refuse for an arrow, which sticks; it is for a fireball.
        if (event.getHitEntity() == null && !(event.getEntity() instanceof SmallFireball)) return;
        if (!event.getEntity().getPersistentDataContainer()
                .has(adapters.keys().markerEntity, PersistentDataType.BYTE)) {
            return;
        }
        // SILENT. Unlike the backstop below, this firing is the NORMAL case -- every bolt that meets
        // a mob raises it -- so a log line here would be one per hit rather than a signal.
        event.setCancelled(true);
    }

    /**
     * NO ITEM OF OURS IS BURNED AS FUEL (W7, 2026-12-12): a furnace, blast furnace or smoker about to light from one is
     * refused, and the fuel stays in its slot (READ: {@code FurnaceBurnEvent}, cancelled, returns the tick before
     * {@code consumeFuel}). The rule is {@link io.github.butterflysmp.rpg.paper.weapon.FuelGuard}.
     */
    @EventHandler(ignoreCancelled = true)
    public void onFurnaceBurn(org.bukkit.event.inventory.FurnaceBurnEvent event) {
        if (io.github.butterflysmp.rpg.paper.weapon.FuelGuard.refuses(event.getFuel(), adapters.keys())) {
            event.setCancelled(true);
        }
    }

    /**
     * THE ARROW BODY MUST NEVER DEAL DAMAGE, AND ITS FIRING IS STILL THE SIGNAL.
     *
     * <p>{@code castRay} owns every hit in this engine. The body is decoration driven along the
     * segment the ray already traced, so a hit FROM it would be a second, competing resolution --
     * damage the ability never authored, on a target the flight may not have chosen.
     *
     * <h2>*** IT NOW GUARDS A LIVE PATH INSTEAD OF AN IMPOSSIBLE ONE, AND THAT CHANGES WHAT ITS
     * FIRING MEANS ***</h2>
     *
     * <p>It used to read: <i>"With {@code setNoPhysics(true)} there is no route to it at all ... so if
     * this fires, the switch did not take."</i> <b>That switch is gone.</b> The body is a real arrow
     * with physics on, {@code stepMoveAndHit} runs every tick, and {@code findHitEntities} really does
     * find mobs. <b>The route is open by design.</b>
     *
     * <p>So this is a BACKSTOP behind {@link #onPlumeBodyHit}, not a detector of an impossible state.
     * If it fires, the meaning is narrower and still worth knowing: <b>the cancel did not happen</b> --
     * the listener was not registered, or something re-fired the hit, or a path exists that does not
     * go through {@code preHitTargetOrDeflectSelf}. It is no longer evidence that the body is also
     * sticking in blocks, because the body sticks in blocks now on purpose.
     *
     * <p><b>It stays LOUD, and that is a deliberate choice against the grain.</b> A backstop for a
     * case that should never arrive is exactly the shape that rots into a silent second mechanism;
     * logging is what makes its firing a finding rather than a no-op. {@code suppressManagedBowShot}'s
     * argument, on a path whose premise has changed underneath it.
     */
    @EventHandler(ignoreCancelled = true)
    public void onPlumeBodyDamage(EntityDamageByEntityEvent event) {
        if (!event.getDamager().getPersistentDataContainer()
                .has(adapters.keys().markerEntity, PersistentDataType.BYTE)) {
            return;
        }
        event.setCancelled(true);
        adapters.log().warning(
                "[plume] A MARKER BODY dealt damage to " + event.getEntity().getType()
                        + " -- onPlumeBodyHit's ProjectileHitEvent CANCEL DID NOT TAKE. The body is a"
                        + " real arrow with physics on, so the route is open by design; the cancel is"
                        + " what closes it. Check that onPlumeBodyHit is registered and that this hit"
                        + " came through preHitTargetOrDeflectSelf. The damage is cancelled here;"
                        + " castRay owns every hit -- see PaperCombatWorld.spawnBoltMarker.");
    }

    /**
     * A MARKER BODY MUST NEVER SET ANYTHING ALIGHT. A BACKSTOP, LOUD, THAT SHOULD NEVER FIRE.
     *
     * <p>LEGACY-B. A {@code SmallFireball} that hits an entity raises this event (5 s) before its
     * damage, in {@code SmallFireball.onHitEntity}. {@link #onPlumeBodyHit} cancels the entity hit, and
     * then {@code onHitEntity} never runs, so <b>this should never fire</b>. If it does, the cancel did
     * not take, and the target would burn on vanilla's clock, uncredited, beside our Scorch.
     *
     * <p>Logged for {@link #onPlumeBodyDamage}'s reason: a silent backstop is a second mechanism, and a
     * logged one is a detector.
     */
    @EventHandler(ignoreCancelled = true)
    public void onMarkerBodyCombust(EntityCombustByEntityEvent event) {
        if (!event.getCombuster().getPersistentDataContainer()
                .has(adapters.keys().markerEntity, PersistentDataType.BYTE)) {
            return;
        }
        event.setCancelled(true);
        adapters.log().warning(
                "[fireball] A MARKER BODY set " + event.getEntity().getType() + " alight --"
                        + " onPlumeBodyHit's ProjectileHitEvent CANCEL DID NOT TAKE, so"
                        + " SmallFireball.onHitEntity ran. The combust is cancelled here; castRay owns"
                        + " every hit and Scorch is the burn -- see PaperCombatWorld.spawnFireballBody.");
    }

    /**
     * A MARKER BODY MUST NEVER PLACE FIRE. A BACKSTOP, LOUD, BEHIND {@code setIsIncendiary(false)}.
     *
     * <p>LEGACY-B. {@code SmallFireball.onHitBlock} raises this event before placing fire when the
     * fireball {@code isIncendiary} -- and <b>that branch is not gated on the hit being cancelled</b>,
     * so {@link #onPlumeBodyHit}'s cancel does not reach it. {@code PaperCombatWorld.spawnFireballBody}
     * sets {@code isIncendiary} false, so <b>this should never fire</b>. If it does, that line did not
     * take or was deleted as redundant.
     */
    @EventHandler(ignoreCancelled = true)
    public void onMarkerBodyIgnite(BlockIgniteEvent event) {
        Entity igniter = event.getIgnitingEntity();
        if (igniter == null || !igniter.getPersistentDataContainer()
                .has(adapters.keys().markerEntity, PersistentDataType.BYTE)) {
            return;
        }
        event.setCancelled(true);
        adapters.log().warning(
                "[fireball] A MARKER BODY tried to place fire at " + event.getBlock().getLocation()
                        + " -- setIsIncendiary(false) DID NOT TAKE. The ignite is cancelled here --"
                        + " see PaperCombatWorld.spawnFireballBody.");
    }

    @EventHandler
    public void onResourcesReloaded(ServerResourcesReloadedEvent event) {
        RecipeRegistrar.Report report = RecipeRegistrar.registerAll(
                plugin, recipes.all(), adapters.craftResults(), plugin.getLogger());

        // Logged in the SAME shape as the boot line, because that line is the gate's instrument and
        // a second one is now producible by this route. `replaced` is the CROSS-CHECK on R2's
        // finding: 0 means removeRecipe found nothing, so the reload really had dropped the recipe;
        // 1 would mean the key was still there and R2's failure was something else -- a
        // contradiction to resolve, not a pass.
        plugin.getLogger().info("Custom recipes: " + report.registered() + " registered, "
                + report.replaced() + " replaced, " + report.refused() + " refused, of "
                + report.authored() + " authored (re-registered after a " + event.getCause()
                + " resource reload)");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // THE FIGHT'S STALE LOGIN (step F8b): once his profile has settled, a pending fight return sends him home. The
        // settle callback may run off his thread (ProfileService.whenSettled), so it hops onto his own scheduler.
        Player fightJoiner = event.getPlayer();
        if (strength != null) strength.onArrival(fightJoiner.getUniqueId());   // ST1: full at a join, never saved
        profiles.whenSettled(fightJoiner.getUniqueId(), settled -> adapters.scheduler().onEntity(fightJoiner,
                () -> fights.onJoinSettled(fightJoiner)));
        // Rebuild every carried weapon's display from current content. FIRST, so nothing downstream
        // reads a stale item -- though nothing does today: the stat reconcile loop sources attack
        // damage from the DEFINITION, not the item, which is why only the display was ever stale.
        // Content reloads only on restart and a dev restart reconnects you, so this one handler
        // covers both the stale emberblade (deleted 2026-11) you come back to and the live player logging in after
        // a content update. Already on the joining player's own thread; no scheduler hop needed.
        GearRefresher.refresh(event.getPlayer(), weapons, shields, armor, tools, adapters);
        // THE SIDEBAR (S3): the objective is made now; its lines arrive once his profile has loaded (refresh skips until).
        if (parties != null) parties.joined(event.getPlayer());   // P-5: back before 6000, so not removed
        if (friends != null) friends.joined(event.getPlayer());   // K4, K5: his name recorded; waiting requests, one line
        if (sidebar != null) sidebar.join(event.getPlayer());
        // CONVERT ON ARRIVAL'S BACKSTOP (the seat's brief, part h): a plain claimed item already held converts here (a sword, and since 2026-12-17 any claimed weapon, armour piece, tool or shield). After
        // the refresh, which leaves untagged items alone, so the two never touch one item.
        convertArrivalsOnJoin(event.getPlayer());
        // AFTER the refresh and not before, because the refresh RE-MINTS every carried weapon --
        // a fresh ItemStack each time -- and the sweep is read off the item that ends up in the hand.
        //
        // THE SWEEP IS RE-DERIVED, NOT RESTORED, and it has to be: a vanilla item cooldown is
        // runtime-only state on the Player (neither addAdditionalSaveData nor readAdditionalSaveData
        // touches ItemCooldowns -- measured from the pinned jar), while the reload deadline lives on
        // the ITEM and survives everything. So a player who logs out mid-reload comes back with the
        // reload still running and the overlay gone. See QuiverSweep.
        QuiverSweep.reassert(event.getPlayer(), null,
                event.getPlayer().getInventory().getItemInMainHand(),
                weapons, adapters, Bukkit.getCurrentTick());
        // Returns immediately; the read happens on the storage I/O thread.
        profiles.onJoin(event.getPlayer().getUniqueId());
        // S2 (2026-12-11): his timed save, first run 1200 ticks from now (our flush writes nothing until his profile loads).
        if (autosave != null) autosave.start(event.getPlayer());
        // And their vault, the same way and on the same thread. A missing file becomes an EMPTY
        // vault; an unreadable one stays failed for the session so nothing writes over it.
        vaults.onJoin(event.getPlayer().getUniqueId());
        // And their accessories, the same way. Until the read lands they contribute nothing, which
        // the reconcile loop below picks up on its first pass after it does.
        adapters.accessories().service().onJoin(event.getPlayer().getUniqueId());
        // And their Catalogue discoveries (K3), AFTER the vault and the accessories: the three load in order on the one
        // storage thread, and once the discoveries settle the catch-up reads his inventory, accessories and vault.
        adapters.catalogue().onJoin(event.getPlayer(), vaults, adapters.accessories().service());
        // And their build (PLAN-build-system.md section 2.1), the same way. When it settles, the stone's
        // lore is re-rendered: the stone may already be in the hand showing the pool default, and the
        // saved loadout is only known now. The callback runs on the storage I/O thread, hence the hop.
        Player joining = event.getPlayer();
        adapters.stones().builds().onJoin(joining.getUniqueId()).thenRun(() ->
                adapters.scheduler().onEntity(joining, () -> {
                    if (joining.isOnline()) {
                        adapters.stones().refreshLore(joining, profiles.profile(joining.getUniqueId()));
                    }
                }));
        // Register custom health at base 100, render the heart bar, and start the equip reconcile loop, whose first pass
        // with his profile, accessories and build loaded restores the health he logged out with (H3, 2026-12-03).
        healthSystem.onJoin(event.getPlayer());
        // Start this viewer's per-viewer mob-nameplate LOS loop.
        nameplates.onViewerJoin(event.getPlayer());
        // Start this player's action-bar stats line.
        statsBar.onJoin(event.getPlayer());
        healthRegen.onJoin(event.getPlayer());        // start the passive regeneration loop
        if (quiverRefill != null) quiverRefill.onJoin(event.getPlayer());   // his quiver refills itself (2026-12-23)
        // Exactly one Nexus star, in its locked slot. CONVERGES rather than mints-if-absent: the
        // refusals keep a correct state correct and cannot repair a wrong one, and a star stranded
        // in the backpack would be welded there by the same rule that guards the locked slot.
        // Never destroys a player's item -- the displaced occupant goes through MenuSafety.give.
        //
        // *** THIS WAITS FOR THE PROFILE, AND CALLING IT HERE WOULD BE WRONG. ***
        //
        // The locked slot is per-player and lives in the profile, which profiles.onJoin started
        // reading from disk twelve lines above -- ASYNCHRONOUSLY. A converge on this line reads
        // Optional.empty() on essentially every join, falls back to the default, and places the
        // star at 8 for a player whose slot is 3. The profile then lands carrying 3, and from that
        // moment the two halves disagree: the star sits in 8 while the lock protects 3, so an
        // ordinary hotbar cell is inert for the session with nothing said -- and ONLY for players
        // who changed the setting, which is the population least likely to be tested.
        //
        // whenSettled runs once the load succeeds OR fails, so "empty" there means no stored
        // preference PERMANENTLY rather than "not yet", and the default is then the right answer.
        // It runs on the storage I/O thread, hence the hop: writing an inventory off that thread
        // is the same violation as touching Bukkit from a packet callback.
        // adapters.scheduler() rather than a new constructor parameter: AdapterContext already
        // carries it, this class already holds an AdapterContext, and widening a 16-argument
        // constructor to reach something already in scope is the worse trade.
        Player joined = event.getPlayer();
        profiles.whenSettled(joined.getUniqueId(), profile -> adapters.scheduler().onEntity(joined, () -> {
            // The load can settle after they have left -- a fast join/quit, or a slow disk.
            if (!joined.isOnline()) return;
            // THE NEXUS IS ALWAYS ON (S9, Ben, 2026-12-06: "2. Yes, there's no live server yet so it doesn't
            // matter"). Until then a switched-off star was guarded here so converge would not re-mint it. There is
            // no off state now: a stored starEnabled=false is left in his file and read by nothing, so his star is
            // converged into its slot like anyone's, and whatever he kept there while it was off goes to his
            // storage through MenuSafety.give, or drops at his feet with a chat line if his storage is full.
            NexusSlots.converge(joined, adapters.keys(),
                    profile.map(PlayerProfile::nexusSlot).orElse(NexusLock.DEFAULT_LOCKED_SLOT));
            convergeStone(joined, profile);
            // THE MIRROR (2026-11-22): drawn from the held weapon once the star is in place.
            io.github.butterflysmp.rpg.paper.nexus.NexusMirror.redraw(joined, adapters);
            // UPDATE 6, K2 (2026-12-20): a profile the v5 -> v6 step reset from the removed Kinetic element is told once,
            // here on his own thread, and the pending id is cleared.
            io.github.butterflysmp.rpg.paper.profile.ElementResetNotice.deliver(joined, profile, profiles,
                    plugin.getLogger(), Bukkit.getCurrentTick());
        }));
    }

    /**
     * The Ability Stone's half of join and respawn: re-render its lore for the current cell, then, if it
     * is switched on, converge it to its slot. Called AFTER the star's converge, always -- the fixed order
     * PLAN-build-system.md section 1.3 names -- and {@code LockedSlots} keeps the two targets distinct,
     * so neither can displace the other. The same switched-off guard as the star, for the same reason.
     */
    private void convergeStone(Player player, Optional<PlayerProfile> profile) {
        adapters.stones().refreshLore(player, profile);
        if (!profile.map(PlayerProfile::stoneEnabled).orElse(true)) return;
        NexusSlots.converge(player, adapters.stones().lockedItem(player.getUniqueId(), profile),
                profile.map(NexusSlots::stoneSlotOf).orElse(LockedSlots.DEFAULT_STONE_SLOT));
    }

    /**
     * A mob appeared (spawn OR chunk-load, both funnel here) -- bootstrap its custom HP from vanilla max
     * and cache its nameplate, on the entity's own thread. Dispatch-only; the manager filters armor
     * stands / opt-outs and does the work.
     */
    @EventHandler
    public void onEntityAdd(EntityAddToWorldEvent event) {
        // THE PHALANX'S SHOT FIRST (dragon-mobs step R7a): a shot entity is never seeded and never a beam mob, and one
        // no live shot owns is an orphan, removed here; a Phalanx's shot loop starts here too.
        shots.onAppear(event.getEntity());
        if (shots.isShot(event.getEntity())) return;
        if (event.getEntity() instanceof LivingEntity mob && !(mob instanceof Player)) {
            nameplates.onMobAppear(mob);
            beams.onAppear(mob);   // its beam loop, if its file authors one (dragon-mobs step R5)
            pounces.onAppear(mob);   // a paired or widowed mount, looked at on its next tick (step R8)
            fuser.onAppear(mob);   // a Phage: vanilla's swell goal goes, our fuse starts (the void implosion)
        }
    }

    /**
     * A player began tracking an entity (the void implosion's Part C): a lit Phage shows its swell to the new viewer, a
     * tick later ({@code PhageFuser#onTrack}: this event fires before the entity is sent).
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrackEntity(io.papermc.paper.event.player.PlayerTrackEntityEvent event) {
        fuser.onTrack(event.getPlayer(), event.getEntity());
    }

    /**
     * A mob was removed (death, despawn, chunk-unload) -- drop its nameplate and custom-health state so
     * neither leaks past the entity. Mirrors onQuit for players.
     */
    @EventHandler
    public void onEntityRemove(EntityRemoveFromWorldEvent event) {
        // A Phalanx's shot loop, which must not outlive it (its stop ends every shot it owns), and a shot's carrier.
        shots.onRemove(event.getEntity().getUniqueId());
        if (event.getEntity() instanceof LivingEntity mob && !(mob instanceof Player)) {
            nameplates.onMobRemove(mob.getUniqueId());
            beams.onRemove(mob.getUniqueId());   // and its beam loop, which must not outlive it (step R5)
            pounces.onRemove(mob.getUniqueId());   // and a pair's loop on a mount, which must not outlive it (step R8)
            fuser.onRemove(mob.getUniqueId());   // and a Phage's fuse, which must not outlive it (the void implosion)
            // And its melee window, or the map grows for the lifetime of the server.
            meleeHits.forget(mob.getUniqueId());
            damageWindow.forget(mob.getUniqueId());   // and its environmental window, same reason
            // ...and its burn, or the task outlives the mob.
            //
            // END TWO OF A TWO-ENDED COUPLING -- see onEntityDeath, which ALSO calls forget on this
            // id, earlier, as Ignite's once-ness guard. THIS CALL IS NOT REDUNDANT AND MUST NOT BE
            // DELETED AS SUCH: it covers every removal that is not a death (despawn, chunk-unload)
            // and every death of an UNSCORCHED mob, neither of which onEntityDeath forgets. When a
            // scorched mob dies, the death path has already forgotten it and this call is a no-op --
            // that is expected, and ScorchStatus.forget tolerates it (pinned by
            // ScorchStatusTest.forgettingTwiceIsANoOp).
            adapters.scorch().forget(mob.getUniqueId());
            // Wither has no death-frame forget (no Ignite reads it), so this is its only removal
            // cleanup for a mob: any death, despawn or unload.
            WitherPotion.forgetAndStrip(adapters.wither(), mob);   // and the potion we put on (ruling 6)
        }
    }

    /**
     * A mob converted into another -- a zombie villager, a drowned, a zombified piglin, a stray, or a
     * slime's split children -- keeps its gear score (PLAN-mob-scaling.md §1.7). Dispatch-only; the
     * manager decides who passes what on.
     *
     * <p>Measured from the pinned server jar, and the reason this is enough: the transform event fires
     * BEFORE the new entities are added, so the score is on them when {@link #onEntityAdd} seeds them.
     * ignoreCancelled: a cancelled conversion adds nothing, and there is nothing to inherit.
     */
    @EventHandler(ignoreCancelled = true)
    public void onMobTransform(EntityTransformEvent event) {
        nameplates.inheritGearScore(event.getEntity(), event.getTransformedEntities());
    }

    /**
     * A mob died -- if it was scorched, it IGNITES: an explosion a short fuse later, damaging nearby
     * mobs, credited to whoever lit the fire.
     *
     * <p><b>THE TRIGGER IS THE OPERATOR'S RULING: ANY MOB THAT DIES WHILE SCORCHED IGNITES.</b>
     * Binary -- no stack count -- and the killing blow need not be a Scorched attack, which is why
     * this hangs off {@code EntityDeathEvent} rather than the {@code reachedZero} health seam. A mob
     * killed by {@code VOID} or {@code KILL} is PASSed by {@code VanillaDamagePolicy} and never
     * reaches zero custom HP, so {@code MobDeathSystem} never fires for it; the event covers both
     * paths and the seam covers one. Hooking the seam would silently skip void- and /kill-ed mobs.
     *
     * <h2>EVERYTHING IS CAPTURED HERE, ON THE DEATH FRAME. NOTHING IS READ AT DETONATION.</h2>
     *
     * The fuse outlives the scorch: {@code forget} runs below and again on removal, and the entity
     * itself is gone before the blast lands. A blast that read {@code applier(id)} when it fired
     * would get <b>null</b> -- and would then damage, kill, chain and <b>credit nobody</b>, with a
     * death message the only place it ever showed. So the applier and the position are read now and
     * handed to {@link Ignite#detonate} as values.
     *
     * <h2>THE forget CALL IS THE ONCE-NESS GUARD, AND IT IS DOING TWO JOBS</h2>
     *
     * <b>{@code EntityDeathEvent} does NOT guarantee it fires once per entity.</b> Measured from the
     * pinned API jar rather than assumed: the event is {@code Cancellable} and carries
     * {@code setReviveHealth}, whose own javadoc describes the health an entity revives with <i>after
     * cancelling the event</i> -- so a cancelled death revives the same mob, which can die again and
     * fire again. Any plugin can do that. {@code MobDeathSystem}'s {@code isDead()} guard does not
     * transfer here either: inside a death handler the entity is dying by definition.
     *
     * <p>So once-ness is BUILT, not inherited -- by reading the scorch and immediately forgetting it.
     * A second delivery finds nothing scorched and returns. That reuses state which already exists
     * rather than adding a second map with its own lifetime to leak, which is the shape this repo has
     * refused before ({@code MeleeHits} derives from a window stamp so that "there is nothing to
     * expire, nothing for forget to miss").
     *
     * <p><b>END ONE OF A TWO-ENDED COUPLING.</b> {@code onEntityRemove} also forgets this id. Neither
     * call is redundant -- see the note there -- and deleting this one removes the guard while
     * leaving a suite that still passes.
     *
     * <h2>AND THE ORDERING THIS DEPENDS ON</h2>
     *
     * It works only because scorch is <b>still live when this runs</b>:
     * {@code MobDeathSystem.setHealth(0)} fires {@code EntityDeathEvent}, and {@code onEntityRemove}
     * rides {@code EntityRemoveFromWorldEvent}, which is strictly after. <b>If that order ever
     * inverts, {@code isScorched} is already false on entry and Ignite fires NEVER</b> -- which is
     * indistinguishable from "no mob happened to be scorched", so nothing would report it. That is
     * what {@code GATE-ignite.md} exists to witness.
     */
    /**
     * A MOB'S DEATH, AS OUR MOBS SEE IT: first the GROWTH it feeds (the plan's step R4; {@link MobGrower}), then the
     * SPLIT it causes (step R2; {@link MobSplitter}). <b>THE ORDER IS THE EXCLUSION, AND IT IS WRITTEN HERE, NOT LEFT
     * TO LISTENER REGISTRATION:</b> growth collects its candidates first, on this frame, so a stage 5's own death
     * grows the OTHER Phages near it and never the two children the split spawns a line later (Ben: "No,").
     * {@code DragonGrowthWiringTest} pins the order.
     *
     * <p>THE SPLIT (PLAN-dragon-mobs.md step R2; {@link MobSplitter}): a staged mob dying at its last
     * stage leaves its split's children where it died.
     *
     * <p><b>"Any deaths" (Ben) is every cause that reaches this event</b>: a player, another mob, a fall, fire, the
     * void, {@code /kill} ({@code LivingEntity#kill} hurts with {@code genericKill}, and the death event is raised from
     * {@code LivingEntity#dropAllDeathLoot} on the death path; javap, build 74; on 26.3 {@code LivingEntity#die} raises it,
     * right after {@code dropAllDeathLoot}, READ 2026-12-04). <b>Not a death, and so never a
     * split:</b> a {@code remove()} ({@code CraftEntity#remove} is {@code discard(PLUGIN)}), a despawn
     * ({@code Mob#checkDespawn} is {@code discard(DESPAWN)}), a chunk unload, and a vanilla creeper's own explosion
     * ({@code discard(EXPLODE)}, section 7 F-C). R3's detonation will remove the Phage the same way, without a split.
     *
     * <p><b>MONITOR, ignoreCancelled</b>: the split acts only on a death that HAPPENS. A death another plugin cancels
     * (a revive) splits nothing; the once-only guard ({@code mob_split}) covers the event delivered twice. It is a
     * separate handler from {@link #onEntityDeath} because that one runs at NORMAL and returns early for anything not
     * scorched.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMobDeath(EntityDeathEvent event) {
        if (event.getEntity() instanceof Player) return;
        // A SHOT FEEDS NO GROWTH AND SPLITS NOTHING (dragon-mobs step R7a, the seat's ruling 2). A shot never dies (it is
        // removed), so this is reached only by a death we did not make; it is refused here by name, not left to a bat
        // happening to have no element.
        if (shots.isShot(event.getEntity())) return;
        // THE DEV FIGHT FIXTURE (GATE-fight-ring.md): a kill by a player, any mob (the seat's placeholder), reaches its
        // ring at the killer's feet. It does nothing while no fixture runs.
        fights.onDeath(event);
        // F10 part 3 (amendment A3): a fight's split child that no fight adopted is removed even if the growth or the
        // split throws (the finally; the throw still propagates). `try {` shares the growth's line so the split stays
        // within six code lines of the handler (DragonSplitWiringTest).
        try { MobGrower.onDeath(event.getEntity(), nameplates.mobs(), mobElements, adapters.keys(), adapters.stats(),
                adapters.scheduler(), adapters.log());
            MobSplitter.onDeath(event.getEntity(), nameplates.mobs(), adapters.keys(), nameplates, adapters.log(),
                    this::adoptSplitChild);
        } finally {
            fights.afterSplit();
        }
    }

    /**
     * A split child, inside its pre-spawn consumer: the selftest's tag inheritance first, as before, then the fights'
     * adoption (F10 part 3), which touches only a child of a FIGHT'S parent. Outside a fight the split is unchanged.
     */
    private void adoptSplitChild(LivingEntity parent, LivingEntity child) {
        selfTest.adoptSplitChild(parent, child);
        fights.adoptSplitChild(parent, child);
    }

    // --- THE PHALANX'S SHOT (dragon-mobs step R7a; MobShooter's javadoc carries the whole account) -------------------

    /**
     * ANY VANILLA DAMAGE DESTROYS A SHOT (the seat's ruling 2; Ben: "Any attack destroys it", L: area attacks too): a
     * swing ({@code ENTITY_ATTACK}, {@code ENTITY_SWEEP_ATTACK}), an arrow ({@code PROJECTILE}), a vanilla explosion,
     * fire, {@code /kill}. LOWEST and not ignoreCancelled, so it sees the event first and cancels it: every handler of
     * ours that prices damage is ignoreCancelled and never runs for a shot, and the carrier's vanilla health never moves.
     * Our own pipeline's damage never raises this event; it meets the shot at {@code BukkitCombatant}'s handles.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onShotDamaged(EntityDamageEvent event) {
        if (!shots.isShot(event.getEntity())) return;
        event.setCancelled(true);
        // ONLY AN ATTACK DESTROYS IT (the seat's ruling 1 on #201, after a wall's SUFFOCATION destroyed one at the boot
        // of 8ec16e89). A combatant is the damage source's CAUSING entity: the swinger, the archer, the bomber.
        Entity causing = event.getDamageSource().getCausingEntity();
        boolean byCombatant = causing instanceof LivingEntity;
        String by = "vanilla cause=" + event.getCause();
        if (event instanceof EntityDamageByEntityEvent e) {
            by += " damager=" + e.getDamager().getType().getKey().getKey() + " " + e.getDamager().getUniqueId();
        }
        if (causing != null && !(event instanceof EntityDamageByEntityEvent e2 && e2.getDamager().equals(causing))) {
            by += " causer=" + causing.getType().getKey().getKey() + " " + causing.getUniqueId();
        }
        switch (io.github.butterflysmp.rpg.core.mob.ShotDamage.classify(event.getCause().name(), byCombatant)) {
            case ATTACK -> shots.strike(event.getEntity(), by);
            case END -> shots.end(event.getEntity(), "kill");
            case REFUSED -> shots.refuse(event.getEntity(), event.getCause().name());
        }
    }

    /**
     * THE INSTRUMENT'S EYE ON A REAL SWING (the seat's ruling 4 on #201): an arm swing, an attack and an interact of
     * the run's player, told to the selftest, which logs them only while a row watches. MONITOR and not
     * ignoreCancelled: a refused attack is the reading the row is for.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onShotWatchArm(io.papermc.paper.event.player.PlayerArmSwingEvent event) {
        selfTest.watchSwing(event.getPlayer(), "arm");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onShotWatchAttack(PrePlayerAttackEntityEvent event) {
        selfTest.watchSwing(event.getPlayer(), "attack target=" + event.getAttacked().getUniqueId()
                + (event.isCancelled() ? " cancelled" : ""));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onShotWatchInteract(PlayerInteractEntityEvent event) {
        selfTest.watchSwing(event.getPlayer(), "interact target=" + event.getRightClicked().getUniqueId());
    }

    /** NO MOB TARGETS A SHOT (the seat's ruling 2). READ: only the Warden's predicate could name a bat; this refuses all. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onShotTargeted(org.bukkit.event.entity.EntityTargetEvent event) {
        if (event.getTarget() != null && shots.isShot(event.getTarget())) event.setCancelled(true);
    }

    /**
     * A PAIRED SKREEL OR MOUNT NEVER TAKES A TARGET (dragon-mobs step R8): every target event naming one is cancelled
     * while its pair lives, so no vanilla goal that needs a target (the rider's melee, the spider's leap and attack) can
     * start, and the cycle alone moves the pair. cfde822 nulled both targets every tick (READ); this blocks them at the
     * source and needs no undoing: the tick the pair breaks, the survivor targets as a plain mob again.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPairTargeted(org.bukkit.event.entity.EntityTargetEvent event) {
        if (event.getTarget() != null && pounces.blocksTarget(event.getEntity())) event.setCancelled(true);
    }

    /** A SHOT NEVER CHANGES WORLD (the seat's ruling 6): a portal it flies through is refused, so it flies on. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onShotPortal(org.bukkit.event.entity.EntityPortalEvent event) {
        if (shots.isShot(event.getEntity())) event.setCancelled(true);
    }

    /** A death we did not make (a shot is only ever removed) pays nothing: no drops, no XP. Growth and the split: onMobDeath. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onShotDeath(EntityDeathEvent event) {
        if (!shots.isShot(event.getEntity())) return;
        event.getDrops().clear();
        event.setDroppedExp(0);
    }

    /**
     * THE BOW IT NEVER FIRES (the seat's ruling 7; X3). A mob whose file authors a {@code shot:} holds a bow, and vanilla
     * then runs its RangedBowAttackGoal: draw 20 ticks, release, wait 40 (20 on hard) (READ, RangedBowAttackGoal#tick,
     * AbstractSkeleton#reassessWeaponGoal). The release calls {@code AbstractSkeleton#performRangedAttack}, which raises
     * this event BEFORE the arrow is spawned and, cancelled, removes it unspawned (READ: the arrow is a
     * {@code Projectile.Delayed} whose {@code spawn()} is skipped). So cancelling here means no arrow ever exists.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onShooterBow(org.bukkit.event.entity.EntityShootBowEvent event) {
        if (event.getEntity() instanceof Player || !shots.firesShots(event.getEntity())) return;
        event.setCancelled(true);
        adapters.log().info(io.github.butterflysmp.rpg.paper.health.MobShotLines.bowSuppressed(
                shots.mobIdOf(event.getEntity()), event.getEntity().getUniqueId(), org.bukkit.Bukkit.getCurrentTick()));
    }

    /**
     * A SHOCKWAVE'S RECORDS ON A DEAD MOB ARE FORGOTTEN (the seat's Kinetic Tremors rule, 2026-11-23: "Records forgotten
     * when the target dies"). Every player's hits on it go; nothing else is touched. Its own handler, not a line inside
     * the scorch handler below, which returns early for an unscorched mob.
     */
    /**
     * THE ORB'S SWEEP (Lapis Crystal's D2, B6): an orb's body that no live orb owns is an orphan, removed where it
     * appears, ONE TICK LATER (a removal at the add is refused: OrbRemovals.sweepAppeared). Its own handler, so {@code onEntityAdd} still meets a Phalanx's shot first (DragonShotWiringTest).
     */
    @EventHandler
    public void onOrbBodyAppear(EntityAddToWorldEvent event) {
        io.github.butterflysmp.rpg.paper.weapon.OrbRemovals.sweepAppeared(adapters, event.getEntity());
        io.github.butterflysmp.rpg.paper.weapon.FusedRemovals.sweepAppeared(adapters, event.getEntity());   // F2: and a fused chunk's orphan body
        io.github.butterflysmp.rpg.paper.weapon.OrbitRemovals.sweepAppeared(adapters, event.getEntity());   // Inferno, I7: and a ring's
    }

    /** His orb goes when he dies (Lapis Crystal's D2, B6). Its own handler, beside the death handling below. */
    @EventHandler
    public void onOrbOwnerDeath(PlayerDeathEvent event) {
        io.github.butterflysmp.rpg.paper.weapon.OrbRemovals.remove(adapters, event.getPlayer().getUniqueId(), "death");
        io.github.butterflysmp.rpg.paper.weapon.FusedRemovals.removeAllOf(adapters, event.getPlayer().getUniqueId(), "death");   // F2
        io.github.butterflysmp.rpg.paper.weapon.PulseRemovals.end(adapters, event.getPlayer().getUniqueId(), "death");   // Smolder, Z5: his pending pulses
        io.github.butterflysmp.rpg.paper.weapon.OrbitRemovals.end(adapters, event.getPlayer().getUniqueId(), "death");   // Inferno, I9: his ring
    }

    /** And when he changes world (D2, B6): an orb never outlives his presence in its world. */
    @EventHandler
    public void onOrbOwnerChangedWorld(org.bukkit.event.player.PlayerChangedWorldEvent event) {
        io.github.butterflysmp.rpg.paper.weapon.OrbRemovals.remove(adapters, event.getPlayer().getUniqueId(), "world_change");
        io.github.butterflysmp.rpg.paper.weapon.FusedRemovals.removeAllOf(adapters, event.getPlayer().getUniqueId(), "world_change");   // F2
        io.github.butterflysmp.rpg.paper.weapon.PulseRemovals.end(adapters, event.getPlayer().getUniqueId(), "world_change");   // Smolder, Z5: his pending pulses
        io.github.butterflysmp.rpg.paper.weapon.OrbitRemovals.end(adapters, event.getPlayer().getUniqueId(), "world_change");   // Inferno, I9: his ring
    }

    // ============================================================== THE SUMMON'S LIFECYCLE (3b, D7; the seat's Q4)

    /** A tagged summon body the store does not own is an orphan, removed ONE TICK after it appears (as an orb's). */
    @EventHandler
    public void onSummonBodyAppear(EntityAddToWorldEvent event) {
        io.github.butterflysmp.rpg.paper.summon.SummonRemovals.sweepAppeared(adapters, event.getEntity());
    }

    /** His summons go when he dies. */
    @EventHandler
    public void onSummonOwnerDeath(PlayerDeathEvent event) {
        io.github.butterflysmp.rpg.paper.summon.SummonRemovals.removeAllOf(adapters, event.getPlayer().getUniqueId(),
                io.github.butterflysmp.rpg.core.summon.SummonRemoval.OWNER_DEATH);
    }

    /** And when he changes world: a summon never outlives his presence in its world. */
    @EventHandler
    public void onSummonOwnerChangedWorld(org.bukkit.event.player.PlayerChangedWorldEvent event) {
        io.github.butterflysmp.rpg.paper.summon.SummonRemovals.removeAllOf(adapters, event.getPlayer().getUniqueId(),
                io.github.butterflysmp.rpg.core.summon.SummonRemoval.WORLD_CHANGE);
    }

    /** Its body died (its customHP reached 0, or anything else that kills an entity): the store lets it go. */
    // O1 (READ): a death a plugin CANCELS revives the body, so the store lets it go only for a death that stands.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSummonBodyDeath(org.bukkit.event.entity.EntityDeathEvent event) {
        io.github.butterflysmp.rpg.paper.summon.SummonRemovals.remove(adapters, event.getEntity().getUniqueId(),
                io.github.butterflysmp.rpg.core.summon.SummonRemoval.DEATH);
    }

    /**
     * RULING D (the seat's addendum 1 to the Mini Golem Seeds brief, 2026-12-01): A SUMMON'S DEATH DROPS NOTHING AND GIVES
     * NO XP, every kind, however it dies. The items are Ben's (addendum 2: <i>"1. Yes, no item drops"</i>); the XP is the
     * seat's, OPEN FOR BEN. Keyed on our summon MARKER (the {@code summonOwner} tag), not the store, which
     * {@link #onSummonBodyDeath} lets go of at MONITOR. HIGHEST, so it clears after any other listener has added a drop.
     *
     * <p>READ: paper-api's {@code EntityDeathEvent} carries a mutable {@code getDrops()} and {@code setDroppedExp}. A
     * summon's customHP reaching 0 is a real vanilla death ({@code MobDeathSystem}: {@code setHealth(0)}), which runs the
     * loot table: the iron golem's drops iron with no player condition. {@code /kill} does NOT reach here: vanilla's
     * {@code LivingEntity.kill} is {@code hurtServer(genericKill)}, cause KILL, which {@link #onSummonDamaged} cancels
     * before removing the body ({@code cause=killed}), so no death event fires and no loot table runs.
     */
    /**
     * A1 (the Beehive's amendment 1, 2026-12-22): A SUMMON BODY IS NEVER TRANSFORMED, any body, any transformation (a
     * hive's pig struck by lightning, a zombie summon drowning, any {@code EntityTransformEvent}). READ, paper-api 26.3:
     * {@code PigZapEvent} extends Paper's {@code EntityZapEvent}, which keeps ITS OWN handler list, so the zap is heard
     * separately from the transform. HIGHEST, so it is cancelled after any other listener's say. See
     * {@code SummonRemovals.refuseTransform} for what was READ in the server jar.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSummonTransform(org.bukkit.event.entity.EntityTransformEvent event) {
        refuseSummonTransform(event.getEntity(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSummonZap(com.destroystokyo.paper.event.entity.EntityZapEvent event) {
        refuseSummonTransform(event.getEntity(), event);
    }

    private void refuseSummonTransform(org.bukkit.entity.Entity e, org.bukkit.event.Cancellable event) {
        if (io.github.butterflysmp.rpg.paper.summon.SummonRemovals.refuseTransform(adapters.keys().summonOwner, e, event)) {
            adapters.log().info("SUMMON transform-refused body=" + e.getUniqueId() + " type="
                    + e.getType().getKey().getKey() + " event=" + event.getClass().getSimpleName());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSummonDeathDrops(EntityDeathEvent event) {
        String owner = event.getEntity().getPersistentDataContainer().get(adapters.keys().summonOwner,
                PersistentDataType.STRING);
        io.github.butterflysmp.rpg.core.summon.SummonDrops.clear(owner != null, event.getDrops(), event.getDroppedExp())
                .ifPresent(c -> {
                    event.setDroppedExp(0);
                    adapters.log().info(io.github.butterflysmp.rpg.core.summon.SummonTrace.dropsCleared(owner,
                            event.getEntity().getUniqueId(), event.getEntity().getType().getKey().getKey(), c,
                            Bukkit.getCurrentTick()));
                });
    }

    /**
     * W3 (the seat's loot brief, 2026-12-15): a death's world drops, ADDED to its drops. HIGH, so
     * {@link #onSummonDeathDrops} (HIGHEST) still clears a summon's after it, as Ben ruled; a cancelled (revived) death
     * rolls nothing. The rule, the credit and the mint are {@code WorldDropService.onDeath}'s.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWorldDropDeath(EntityDeathEvent event) {
        if (worldDrops != null) worldDrops.onDeath(event);
    }

    /**
     * W4: a container's loot roll, ADDED to its loot. Vanilla places the whole list after this (READ,
     * {@code LootTable.fill}: the event, then the shuffle and the free slots), so ours is placed like any other stack.
     */
    @EventHandler(ignoreCancelled = true)
    public void onWorldDropChest(org.bukkit.event.world.LootGenerateEvent event) {
        if (worldDrops != null) worldDrops.onChestLoot(event);
    }

    /** W5: a completed barter, ADDED to the outcome the piglin throws. */
    @EventHandler(ignoreCancelled = true)
    public void onWorldDropBarter(org.bukkit.event.entity.PiglinBarterEvent event) {
        if (worldDrops != null) worldDrops.onBarter(event);
    }

    /**
     * D1: untamed and ownerless, so every interaction is refused: feeding, a bone, a dye, a name tag, sitting. The cancel
     * comes FIRST and is unconditional (the seat's fork 5: both events still cancelled), and a rideable summon is then
     * offered to the ride's mount verdict (R2, PR 4, 2026-12-08). READ (the reads account H.g): on 26.3 a right click on an
     * entity raises ONE {@code PlayerInteractAtEntityEvent}, which shares this event's handler list, so this runs once per
     * click per hand.
     */
    @EventHandler(ignoreCancelled = true)
    public void onSummonInteract(org.bukkit.event.player.PlayerInteractEntityEvent event) {
        if (!isSummon(event.getRightClicked())) return;
        event.setCancelled(true);
        summons.rides().interact(event.getPlayer(), event.getRightClicked(), event.getHand());   // R2
    }

    /**
     * R5 (PR 4, 2026-12-08): HIS KEYS, from the server's own event (READ, the reads account H.f: raised on his thread by
     * {@code handlePlayerInput}, only when his input changed). A rider's snapshot is stored; anyone else is ignored.
     */
    @EventHandler
    public void onRideInput(org.bukkit.event.player.PlayerInputEvent event) {
        summons.rides().input(event.getPlayer(), event.getInput());
    }

    /**
     * R11 (PR 4, 2026-12-08): THE ONE DISMOUNT LISTENER, for every way off (vanilla's Shift, and each eject of ours, R12).
     * It NEVER cancels. MONITOR and ignoreCancelled, so it cleans up only after a dismount that stands.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRideDismount(org.bukkit.event.entity.EntityDismountEvent event) {
        if (event.getEntity() instanceof Player him) summons.rides().dismounted(him, event.getDismounted());
    }

    /**
     * K1 (summon/a-no-knock-off, the seat's brief of 2026-12-15; Ben: "No a player should not be able to be knocked off a
     * bone whistle"): THE REFUSAL GUARD. HIGH, so it decides before {@link #onRideDismount}, which a cancel then skips
     * (K4). ignoreCancelled: a dismount another plugin already refused needs no answer. The line is written only when
     * the cancel stood (READ, R1: no caller on 26.3 raises an uncancellable dismount, but setCancelled ignores one).
     * {@code NoKnockOffWiringTest}.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRideDismountGuard(org.bukkit.event.entity.EntityDismountEvent event) {
        if (!(event.getEntity() instanceof Player him) || !summons.rides().refuses(him, event.getDismounted())) return;
        event.setCancelled(true);
        if (event.isCancelled()) summons.rides().refused(him, event.getDismounted());
    }

    /** K1 (c): a teleport that stands takes him off a ride that refuses a knock-off, by our eject, before the server's. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRideTeleport(org.bukkit.event.player.PlayerTeleportEvent event) {
        summons.rides().leaving(event.getPlayer(), null, io.github.butterflysmp.rpg.core.summon.SummonRide.Dismount.TELEPORT);
    }

    /** K1 (c): his mounting of another vehicle that stands, the same way. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRideRemount(org.bukkit.event.entity.EntityMountEvent event) {
        if (event.getEntity() instanceof Player him) {
            summons.rides().leaving(him, event.getMount(), io.github.butterflysmp.rpg.core.summon.SummonRide.Dismount.MOUNT);
        }
    }

    /** K1 (c): a bed he will sleep in (READ: the event is cancelled exactly when he will not), the same way. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRideBed(org.bukkit.event.player.PlayerBedEnterEvent event) {
        summons.rides().leaving(event.getPlayer(), null, io.github.butterflysmp.rpg.core.summon.SummonRide.Dismount.BED);
    }

    /**
     * A SUMMON BODY NEVER TAKES A VANILLA TARGET (the Mini Golem Seeds brief's G7 b, 2026-12-01). READ: with every goal
     * removed, one vanilla path still sets one: {@code IronGolem.doPush} gives a pushed {@code Enemy} (not a creeper) a
     * 1-in-20 chance to become its target, through the {@code setTarget(LivingEntity, TargetReason)} overload (the one
     * that raises this event: INFERRED from its signature). Nothing acts on such a target (no goal reads it), but its
     * {@code aiStep} would then hold vanilla anger ({@code updatePersistentAnger}) and the probe would read
     * {@code vanilla_target}. OUR goals never set one (no summon goal calls {@code setTarget}). CC'S CALL, kind-blind:
     * the wolf and the Blaze have no such path, so nothing of theirs changes. Alternative: leave it (inert).
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSummonTargets(org.bukkit.event.entity.EntityTargetEvent event) {
        if (event.getTarget() != null && isSummon(event.getEntity())) event.setCancelled(true);
    }

    /**
     * THE ONE ENTITY GUARD FOR A MINTED BONE (the Bone Club's M2, 2026-11-26; it REPLACES PR 5's
     * {@code onSummonerWeaponEntityInteract}). READ: {@code Wolf.mobInteract} reads {@code Items.BONE} and calls
     * {@code tryToTame} after {@code consume(1)}; a real right click on an entity raises {@code PlayerInteractAtEntityEvent}
     * (which shares this event's handler list) and {@code handleInteract} returns before {@code interactOn} when it is
     * cancelled. So a minted bone in the hand that clicked, the Bone Club's or the Bone Whistle's, tames nothing and is not
     * eaten; a plain bone is untouched. The decision is {@code MintedBoneUse.refuseEntityUse}, which also keeps PR 5's
     * clause for any minted SUMMONER weapon (CC'S CALL; the alternative is the bone clause alone, which covers every
     * summoner weapon shipped today, the whistle being the only one).
     */
    @EventHandler(ignoreCancelled = true)
    public void onMintedItemEntityInteract(org.bukkit.event.player.PlayerInteractEntityEvent event) {
        org.bukkit.inventory.ItemStack held = event.getPlayer().getInventory().getItem(event.getHand());
        var weapon = io.github.butterflysmp.rpg.paper.weapon.WeaponItems.weaponId(held, adapters.keys());
        boolean summonerWeapon = weapon.flatMap(weapons::find)
                .map(w -> w.weaponClass() == io.github.butterflysmp.rpg.core.weapon.WeaponClass.SUMMONER)
                .orElse(false);
        if (held != null && io.github.butterflysmp.rpg.paper.weapon.MintedBoneUse.refuseEntityUse(
                weapon.isPresent(), held.getType().getKey().getKey(), summonerWeapon)) {
            event.setCancelled(true);
        }
    }

    // --- DRUMMING BEAT'S RESETS THAT ARE NOT HITS (the Bone Club's M5c and its lifecycle exits, 2026-11-26). Each forgets
    // his streak, whatever he held: a streak exists only while the club that made it stays in his main hand, and asking
    // which item moved would be a second reading of the hand. At MONITOR, ignoring cancelled events: only a change that
    // happened resets. A hit with any weapon no Drumming Beat names forgets it too (WeaponFire.landVanillaMelee), which
    // covers a hand changed by a plugin or a command, which raises none of these. His quit is in onQuit.
    // CC'S CALL: ANY inventory click or drag by him resets (a click can replace the held item in many ways: a slot click,
    // a hotbar number, a shift-click, a collect); the alternative reads each click for whether it touched the held slot.

    /** M5c: a slot change. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrumSlotChange(PlayerItemHeldEvent event) {
        adapters.behaviourHits().drums().forget(event.getPlayer().getUniqueId());
    }

    /** M5c: a swap of hands (the F key). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrumSwapHands(org.bukkit.event.player.PlayerSwapHandItemsEvent event) {
        adapters.behaviourHits().drums().forget(event.getPlayer().getUniqueId());
    }

    /** M5c: a drop (the Q key, or a drop from a screen). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrumDrop(org.bukkit.event.player.PlayerDropItemEvent event) {
        adapters.behaviourHits().drums().forget(event.getPlayer().getUniqueId());
    }

    /** M5c: the held item replaced through a screen (CC'S CALL above: any click). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrumInventoryClick(org.bukkit.event.inventory.InventoryClickEvent event) {
        adapters.behaviourHits().drums().forget(event.getWhoClicked().getUniqueId());
    }

    /** M5c: the same, by a drag. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrumInventoryDrag(org.bukkit.event.inventory.InventoryDragEvent event) {
        adapters.behaviourHits().drums().forget(event.getWhoClicked().getUniqueId());
    }

    /** M5: his death. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDrumDeath(org.bukkit.event.entity.PlayerDeathEvent event) {
        adapters.behaviourHits().drums().forget(event.getPlayer().getUniqueId());
    }

    /** M5: a change of world. */
    @EventHandler
    public void onDrumWorldChange(org.bukkit.event.player.PlayerChangedWorldEvent event) {
        adapters.behaviourHits().drums().forget(event.getPlayer().getUniqueId());
    }

    /** D1: a lead does not take it. */
    @EventHandler(ignoreCancelled = true)
    public void onSummonLeash(org.bukkit.event.entity.PlayerLeashEntityEvent event) {
        if (isSummon(event.getEntity())) event.setCancelled(true);
    }

    /** D1: it is never tamed, whatever tries. */
    @EventHandler(ignoreCancelled = true)
    public void onSummonTame(org.bukkit.event.entity.EntityTameEvent event) {
        if (isSummon(event.getEntity())) event.setCancelled(true);
    }

    private boolean isSummon(org.bukkit.entity.Entity e) {
        return io.github.butterflysmp.rpg.paper.adapter.CombatSides.of(e, adapters.keys())
                == io.github.butterflysmp.rpg.core.mob.MobHostility.Side.SUMMON;
    }

    /**
     * Q4 (the seat's ruling, SEAT PLACEHOLDER, OPEN FOR BEN): WHAT A SUMMON TAKES. First of every damage handler (LOWEST).
     * {@code SummonWorldDamage.decide}: VOID removes it ({@code cause=void}), KILL removes it ({@code cause=killed}), a
     * MOB's hit (READ before this: a vanilla mob's melee on a non-player was priced NOWHERE and would have reached its
     * vanilla health) is priced as on a player ({@code MobDamagePricing}) and applied to its customHP with the attacker
     * side given EXPLICITLY as MOB (Q1), the vanilla event cancelled; anything else it refuses is cancelled.
     *
     * <p><b>THE WORLD'S CAUSES LAND (Ben's bug, 2026-12-19: "Bug, Summons aren't taking damage to lava. Probably every
     * environmental damage too").</b> Until then every world cause was cancelled here. Now an environmental cause with no
     * mob behind it is {@code WORLD_HIT}, left uncancelled for {@link #onEnvironmentalDamage}'s reroute, exactly as the
     * ridden fall below is; SUFFOCATION and CRAMMING are still cancelled (S4, SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN).
     *
     * <p><b>A RIDDEN FALL IS THE SUMMON'S (Ben's bug, 2026-12-18; SEAT PLACEHOLDERS, OPEN FOR BEN).</b> Until then the
     * summon's FALL was refused here and its rider's FALL rerouted into HIS HP, so he paid for the summon's landing. Now,
     * HERE and first: a FALL on a player whose vehicle is a summon body is cancelled ({@code SummonWorldDamage
     * .cancelsRiderFall}), at LOWEST, so {@link #onEnvironmentalDamage} never meets it; and the summon's own FALL while
     * it carries a player is {@code RIDDEN_FALL}, left uncancelled for {@link #onEnvironmentalDamage}'s reroute to take
     * into its HP, on a player's share (amendment 1, R1, Ben: "Same share as a player").
     *
     * <p><b>AMENDMENT 1, R2 (the lead, 2026-12-18): HIS SAFE-LANDING MARK IS STILL SPENT</b>, once, here, right after the
     * cancel, exactly as his own FALL spent it in {@link #onEnvironmentalDamage} before this rule (its slam hook
     * included). Unspent, it would outlive the landing: a passenger never reads on-ground (READ, javap, 26.3:
     * {@code Player.tick} sets {@code setOnGround(false)} while {@code isPassenger()}, and the passenger branch of
     * {@code ServerGamePacketListenerImpl.handlePlayerPositionChange} never writes it), so {@code SafeLandings.step}
     * could not clear it, and his next, unrelated fall after he gets off would be free.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSummonDamaged(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player rider) {
            Entity vehicle = rider.getVehicle();
            if (io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.cancelsRiderFall(event.getCause(),
                    vehicle != null && isSummon(vehicle))) {
                event.setCancelled(true);
                adapters.safeLandings().consumeFall(rider);   // R2: spent once, as his own FALL spent it
            }
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity body) || !isSummon(body)) return;
        Optional<MobDamagePricing.Resolved> mob = mobSourceOf(event);
        boolean carriesPlayer = body.getPassengers().stream().anyMatch(p -> p instanceof Player);
        // AMENDMENT 1, W1 (2026-12-19): a world cause is left to land only on a body our health tracks (the reroute returns
        // early for an untracked one, before the token and the floor); untracked, the rule refuses it.
        // V5 (the Voidren set, 2026-12-19; Ben: "Cannot be hurt"): a body whose record says it cannot be hurt refuses every
        // cause, VOID and KILL included (SummonWorldDamage.decide, five arguments).
        switch (io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.decide(event.getCause(), mob.isPresent(),
                carriesPlayer, adapters.stats().tracks(body.getUniqueId()),
                !io.github.butterflysmp.rpg.core.summon.SetSummon.refusesHurt(adapters.summons().of(body.getUniqueId())))) {
            case REMOVE_VOID -> {
                event.setCancelled(true);
                io.github.butterflysmp.rpg.paper.summon.SummonRemovals.remove(adapters, body.getUniqueId(),
                        io.github.butterflysmp.rpg.core.summon.SummonRemoval.VOID);
            }
            case REMOVE_KILLED -> {
                event.setCancelled(true);
                io.github.butterflysmp.rpg.paper.summon.SummonRemovals.remove(adapters, body.getUniqueId(),
                        io.github.butterflysmp.rpg.core.summon.SummonRemoval.KILLED);
            }
            case REFUSED -> event.setCancelled(true);
            // NOT cancelled (the ridden fall 2026-12-18; every world cause that lands 2026-12-19, Ben: "Summons aren't
            // taking damage to lava"). onEnvironmentalDamage (HIGH) reroutes it into the summon's HP.
            case RIDDEN_FALL, WORLD_HIT -> { }
            case MOB_HIT -> {
                event.setCancelled(true);
                // P-1 (ruled 2026-11-25): a mob's MELEE is priced from its seeded attack stat, as on a player
                // (onMobMeleeAttack); every other mob cause keeps the event's amount priced (M16).
                Entity meleeDealer = event.getDamageSource() == null ? null : event.getDamageSource().getCausingEntity();
                double priced = io.github.butterflysmp.rpg.core.summon.SummonHitPrice.of(
                        event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK,
                        meleeDealer == null ? 0.0 : adapters.stats().attackValue(meleeDealer.getUniqueId()),
                        event.getDamage(), mob.get());
                BukkitCombatant.of(body, adapters).handle().applyDamageAs(
                        io.github.butterflysmp.rpg.core.mob.MobHostility.Side.MOB, priced, attributableId(event, body),
                        io.github.butterflysmp.rpg.core.combat.CritState.NORMAL,
                        io.github.butterflysmp.rpg.core.combat.DefenseRule.APPLIES, null, HitAccrual.weapon());
            }
        }
    }

    /**
     * THE SEAT'S RULING ON R2'S STOP (2026-12-18): A SUMMON BODY DEALS NO VANILLA DAMAGE OF ITS OWN. A guardian summon's
     * THORNS on whoever strikes it in melee (a mob or a player) is cancelled HERE, at LOWEST, before every pricing handler
     * (each is ignoreCancelled; {@code onEnvironmentalDamage} would REROUTE it), so the attacker takes nothing. The hit ON
     * the summon is a separate event and still goes through {@link #onSummonDamaged}. The rule is
     * {@code SummonWorldDamage.refusesDealt}'s.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSummonDealtThorns(EntityDamageByEntityEvent event) {
        if (io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.refusesDealt(event.getCause(),
                isSummon(event.getDamager()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBehaviourTargetDeath(EntityDeathEvent event) {
        if (event.getEntity() instanceof Player) return;
        adapters.behaviourHits().streaks().forgetTarget(event.getEntity().getUniqueId());
        // Wildfire's chains on it go too (2026-11-24: "forgotten on the target's death").
        adapters.behaviourHits().chains().forgetTarget(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob instanceof Player) return;   // nothing in the game can scorch a player

        UUID id = mob.getUniqueId();
        if (!adapters.scorch().isScorched(id)) return;

        UUID applier = adapters.scorch().applier(id);
        // THE THIRD CAPTURE, AND IT MUST BE HERE FOR THE SAME REASON AS THE OTHER TWO. forget()
        // below drops this entry, so a depth read at detonation returns 0 -- and 0 means "a player
        // caused this", so EVERY LINK WOULD DETONATE AT DEPTH 1 AND THE CHAIN LIMIT WOULD NEVER
        // ENGAGE. That failure presents as an unbounded cascade, i.e. as "the limit doesn't work",
        // with nothing pointing back at the order of these three lines.
        int depth = adapters.scorch().depth(id);
        // MANA BURN (F2, 2026-11-24): the FOURTH capture, for the same reason. The stamp of the scorch it died with
        // multiplies its Ignite; read after forget() it would always be 0.
        double stamp = adapters.scorch().stamp(id);
        // THE BURN POOL (R7, 2026-12-20): the FIFTH and SIXTH captures, for the same reason. The blast is the unspent
        // pool, with a floor of a share of this mob's MAX health: both are gone after forget() and the removal.
        double pool = adapters.scorch().pool(id);
        double maxHealth = adapters.stats().tracks(id) ? adapters.stats().max(id) : 0.0;
        adapters.scorch().forget(id);        // the guard -- see the javadoc above

        // A WET BODY DOES NOT IGNITE (the seat's E1, 2026-11-27): clause 1 asks the same wet reading as the
        // application, the burn tick and clause 2 (BukkitCombatant's killing blow). A burn tick that found it wet has
        // already ended the Scorch, so this holds the case where the death and the wet state fall in one tick before
        // a burn tick doused it. Read AFTER forget: forget is the once-ness guard and must run whatever is decided.
        java.util.Optional<io.github.butterflysmp.rpg.core.combat.Douse.Cause> wet =
                io.github.butterflysmp.rpg.paper.adapter.EntityScorchSink.wetness(mob);
        if (io.github.butterflysmp.rpg.core.combat.Douse.atDeath(true, false, wet)
                == io.github.butterflysmp.rpg.core.combat.Douse.Ignition.REFUSED) {
            adapters.scorch().igniteRefused(id, mob.getType().key().value(), wet.get());
            return;
        }

        // R6 (2026-12-20): a FIRE hit is inside its store call on this mob, so this death is that hit's -- it adds its
        // share to the pool before the blast is priced. HOLD the capture for it (BukkitCombatant.applyNow takes it as
        // the call returns) instead of blasting here: one death, one blast, the killing share counted once.
        if (adapters.scorch().inFireBlow(id)) {
            adapters.scorch().hold(id, new io.github.butterflysmp.rpg.paper.adapter.ScorchStatus.Held(applier, depth, stamp, pool));
            return;
        }

        // depth + 1: this mob was scorched BY a blast at `depth`, so its own ignition is the next
        // link down. A dev application and a player's weapon both store 0, so both detonate at 1.
        io.github.butterflysmp.rpg.paper.adapter.IgniteBlasts.blast(adapters, mob, applier, depth + 1, pool, stamp, maxHealth);
    }

    /**
     * WATER PUTS OUT SCORCH, BY A SPLASH WATER BOTTLE (Ben's D; the seat's Y1 and E2, 2026-11-27). The set is the
     * server's own: {@code WaterBottleSplashEvent.getToExtinguish()}, which is the set vanilla puts out. READ by javap,
     * the pinned 26.1.2 server: {@code AbstractThrownPotion.onHitAsWater} takes the living bodies in the bottle's box
     * inflated (4, 2, 4), keeps those within {@code distanceToSqr < 16} that are {@code isOnFire() && isAlive()}, and
     * {@code CraftEventFactory.callWaterBottleSplashEvent} hands them to this event before extinguishing them.
     * {@code isOnFire} is {@code !fireImmune() && remainingFireTicks > 0} (READ), so a scorched fire-immune body is not
     * in the set (CC'S CALL: the server's set, exactly, as Y1 asks).
     *
     * <p>A moment, not a state (E2): the Scorch ends, its flame is cleared, and nothing is left, so a later fire kill
     * of a splashed body is clause 2's as a DRY body. On the body's own thread: inline when this region owns it, else
     * one hop.
     */
    @EventHandler(ignoreCancelled = true, priority = org.bukkit.event.EventPriority.MONITOR)
    public void onWaterBottleSplash(io.papermc.paper.event.entity.WaterBottleSplashEvent event) {
        for (LivingEntity body : event.getToExtinguish()) {
            Runnable douse = () -> adapters.scorch().douse(body.getUniqueId(),
                    new io.github.butterflysmp.rpg.paper.adapter.EntityScorchSink(body, adapters),
                    io.github.butterflysmp.rpg.core.combat.Douse.Cause.SPLASH);
            if (Bukkit.isOwnedByCurrentRegion(body)) douse.run();
            else adapters.scheduler().onEntity(body, douse);
        }
    }

    /**
     * A right-click fires the held weapon's right_click trigger -- the costed special.
     * PlayerInteractEvent (unlike the left-click packet path) is reliable for right-click
     * and already runs on the region thread, so this reads the held item and cancels vanilla
     * directly, with no Netty hop and no held-weapon cache.
     *
     * This handler is DISPATCH-ONLY. It decides whether this is a right-click we handle --
     * main hand, air or block -- then hands off to WeaponFire, whose fire() owns the
     * check-spend-commit atomically. It never checks cost or cooldown itself; doing so would
     * reopen the check-then-fire window a fast right-click double-spends through.
     *
     * event.getHand() == HAND is the FIRST branch, and it is load-bearing: PlayerInteractEvent
     * can fire twice for one physical right-click (the main/off-hand pair), and an unfiltered
     * handler would spend mana twice for one press.
     *
     * Vanilla is cancelled when the held weapon actually binds right_click (attempt returns
     * present). ironblade (deleted 2026-11) has no right_click, so its right-click passes through and doors and
     * chests still work with it in hand; only a weapon that uses the input consumes it.
     *
     * There are now TWO exceptions to that fall-through, and they are cancelled for different
     * reasons -- one keyed on WHAT IS HELD, the other on WHAT IS CLICKED:
     *
     * <ul>
     *   <li><b>The NEXUS STAR, checked FIRST.</b> Holding it, a right-click opens the hub and is
     *       cancelled unconditionally, whether it landed on air or on a block. It precedes the
     *       hijacked blocks deliberately: a crafting table right-clicked with the star in hand
     *       opens the NEXUS, because the item in the player's hand is what they pressed.
     *   <li><b>The HIJACKED BLOCKS</b> -- today an enchanting table and a crafting table, listed in
     *       {@link #hijackedBlocks}. Each is cancelled unconditionally whatever is held and whether
     *       or not you are sneaking, because our menu replaces that block's vanilla screen outright
     *       and it must never open. See {@link #openHijackedBlock}.
     * </ul>
     *
     * <p><b>The star's branch has no sneak escape hatch and does not need one.</b> The hijacked
     * blocks have one so a Mage can still cast while standing at an enchanting table; the star
     * binds no {@code right_click} and there is no cast to preserve.
     */
    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        Action action = event.getAction();
        // THE OFF-HAND HALF OF A STONE RIGHT-CLICK IS CANCELLED, AND IT MUST BE ASKED BEFORE THE HAND
        // GUARD BELOW, WHICH WOULD OTHERWISE RETURN AND LEAVE IT TO VANILLA. Measured (PLAN-build-system.md
        // 3.1.0.1): a right-click on a block fires once per hand in the same tick. Only the main-hand
        // event casts (StoneInput); this stops the off hand from also placing or using what it holds on
        // the same press -- a torch placed every time Active 2 is cast.
        if (event.getHand() == EquipmentSlot.OFF_HAND
                && (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK)
                && StoneItems.isStone(event.getPlayer().getInventory().getItemInMainHand(), adapters.keys())) {
            event.setCancelled(true);
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND) return; // FIRST: main hand only, or one click double-spends
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        // THE NEXUS STAR OPENS THE HUB, AND IT WINS OVER EVERYTHING BELOW.
        //
        // Placed here -- after the two guards above, before the hijacked blocks and before
        // WeaponFire -- because all three of those would otherwise fire on the same press:
        //
        //   ahead of openHijackedBlock  so right-clicking a crafting table while holding the star
        //                               opens the NEXUS, not the crafting menu. Two menus cannot
        //                               both open; the item in the player's hand is what they
        //                               pressed, so it decides.
        //   ahead of WeaponFire.attempt so the hub can never cost mana. The star binds no
        //                               right_click and attempt would return empty, but the
        //                               ordering is the guarantee rather than the coincidence.
        //
        // IT IS CANCELLED UNCONDITIONALLY, and that is not tidiness. Without it, right-clicking a
        // block while holding the star ALSO does whatever that block does -- a chest opens behind
        // our menu, a button presses, a nether star is placed into an item frame. The menu would
        // look right and the world would have changed underneath it.
        //
        // KEYED BY keys.nexus THROUGH NexusItems.isNexus, NEVER BY MATERIAL.
        // HealthModifierItems.mint still mints a plain NETHER_STAR for health_boost_TEMP, and a
        // Material check here would make that dev item open the hub -- row 7 of GATE-nexus.md is
        // the same collision from the other side.
        //
        // OPENING AN INVENTORY DIRECTLY FROM AN EVENT HANDLER IS FINE HERE, AND THE CEREMONY
        // CraftingMenu USES DOES NOT APPLY. That hop-through-the-scheduler (Menu.navigateTo since
        // 2026-11-14; close-then-hop before it) exists for MENU-TO-MENU navigation, where a
        // container is already open and openInventory inside its click would race. No container is open on a right-click in the world, so there is
        // nothing to close and nothing to hop for. Do not copy the dance in.
        if (NexusItems.isNexus(event.getPlayer().getInventory().getItemInMainHand(),
                adapters.keys())) {
            event.setCancelled(true);

            // THE COLLISION SPEAKS; THE ORDINARY OPEN DOES NOT. Scoped to the shadowed block and
            // NOT to the open, because the usual way to reach the hub is right-clicking AIR and a
            // line of chat every time a player opens their menu is MenuSafety's "no message
            // repeated sixty-four times helps" objection, earned every session.
            //
            // hijackedBlocks.containsKey IS A MAP LOOKUP WITH NO SIDE EFFECT, and that is why it is
            // asked rather than openHijackedBlock being called to find out: that method CANCELS and
            // OPENS, so using it as a predicate would open the very screen being shadowed.
            //
            // Why this speaks at all when the Nexus lock is silent: the lock refuses a GESTURE and
            // the player can SEE the star did not move, so chat would repeat what is on screen.
            // This SHADOWS something else, and the evidence is the thing that did NOT happen --
            // nothing to see, so something to say. Full boundary in NexusCollisionNotice's javadoc.
            Block clicked = event.getClickedBlock();
            if (action == Action.RIGHT_CLICK_BLOCK && clicked != null
                    && hijackedBlocks.containsKey(clicked.getType())) {
                NexusCollisionNotice.shadowedBlock(event.getPlayer(), cooldowns);
            }

            new NexusMenu(event.getPlayer(), adapters, profiles, weapons, resources,
                    recipeCatalogue, shields, armor, tools, vaults).open();
            return;
        }

        // A KEY ITEM IN THE MAIN HAND (the seat's Eye brief, E5, 2026-12-21): cancelled (onKeyItemUse already did, LOWEST),
        // and nothing below runs, so a crafting table or a chest clicked with the Eye opens nothing and no weapon fires.
        if (io.github.butterflysmp.rpg.paper.keyitem.KeyItems.isKeyItem(event.getPlayer().getInventory().getItemInMainHand(),
                adapters.keys())) {
            event.setCancelled(true);
            return;
        }

        // THE ABILITY STONE CASTS ACTIVE 2 -- SECOND, AFTER THE STAR AND BEFORE THE HIJACKED BLOCKS
        // (PLAN-build-system.md section 2.5, ruling 14). The held locked item wins, as the star does:
        // a crafting table right-clicked with the stone CASTS rather than opens. Cancelled
        // unconditionally for the star's reason -- the world must not change behind the cast.
        //
        // SNEAKING OPENS THE BLOCK INSTEAD, which is ruling 14's second half -- and it is the INVERSE of
        // the weapon rule in openHijackedBlock, where sneaking is the escape hatch that lets a weapon
        // cast. The ruling's recommendation text called this "the existing rule"; it is not, it is the
        // stone's own. So the opener is called here directly rather than through openHijackedBlock,
        // which returns without opening when the player sneaks.
        //
        // Held right-click re-casts whenever the cooldown allows (ruling 19): every input lands here and
        // simply tries; AbilityService's cooldown paces it.
        if (StoneItems.isStone(event.getPlayer().getInventory().getItemInMainHand(), adapters.keys())) {
            event.setCancelled(true);
            Block clicked = event.getClickedBlock();
            if (action == Action.RIGHT_CLICK_BLOCK && clicked != null && event.getPlayer().isSneaking()) {
                BiFunction<Player, Block, Menu> opener = hijackedBlocks.get(clicked.getType());
                if (opener != null) {
                    opener.apply(event.getPlayer(), clicked).open();
                    return;
                }
            }
            stoneCaster.onInput(event.getPlayer(), StoneInput.Input.RIGHT, true, false);
            return;
        }

        // THE VANILLA SCREEN NEVER OPENS ON A HIJACKED BLOCK, sneaking or not. Our menus replace
        // those screens outright, so suppressing them is unconditional and sneaking only decides
        // what happens INSTEAD.
        //
        // Ahead of WeaponFire.attempt deliberately, so the weapon never spends mana on a click
        // that opened a menu.
        if (action == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null
                && openHijackedBlock(event)) {
            return;
        }

        java.util.Optional<CastResult> attempted = WeaponFire.attempt(event.getPlayer(), "right_click", weapons,
                weaponService, adapters, cooldowns, fireCadence, summons);
        // F9b fix D: in a fight world every right-click is logged with its result (or no-weapon), and a cast that lands
        // no hit within 40 ticks says so, so "my cursed emerald isn't working" can be read next time. Reads only.
        fights.noteCast(event.getPlayer(), "right_click", attempted.orElse(null));
        attempted.ifPresent(result -> {
                    // Present == this weapon binds right_click. Suppress the vanilla interaction
                    // whether the special fired or was refused -- the player pressed the special.
                    event.setCancelled(true);

                    // BROKEN is handled BEFORE the basic-attack silence below, and that ordering is
                    // the whole reason the bow reports at all: hunters_bow's (deleted 2026-11) shot is a
                    // weapon_damage basic attack, so firesABasicAttack returns early and the switch
                    // is never reached. A broken weapon must always say so -- doing nothing without
                    // an explanation reads as a bug -- so it bypasses the silence and relies on
                    // BrokenNotice's throttle to keep held input from spamming chat.
                    // A REFUSED SUMMON (3b, D6) says so once, before the silence below, for Broken's reason: no mana, no cooldown.
                    if (result instanceof CastResult.SummonRefused refused) {
                        io.github.butterflysmp.rpg.paper.summon.SummonNotice.notify(event.getPlayer(), cooldowns, refused.notice());   // O4
                        return;
                    }
                    if (result instanceof CastResult.Broken) {
                        BrokenNotice.notify(event.getPlayer(), cooldowns);
                        return;
                    }

                    // THE QUIVER REFUSALS RIDE THE SAME BYPASS, AND FOR THE SAME REASON THE COMMENT
                    // ABOVE GIVES. A quiver weapon's shot is bound to right_click and will usually
                    // BE a basic attack, so firesABasicAttack below returns early and the switch is
                    // never reached. An empty magazine that says nothing is indistinguishable from a
                    // bug -- which is the argument BrokenNotice was written on -- so these bypass the
                    // silence too and lean on their own throttles to survive held input.
                    if (result instanceof CastResult.Empty) {
                        QuiverNotice.empty(event.getPlayer(), cooldowns, adapters.notices(), QuiverNotice.heldStoreName(event.getPlayer(), weapons, adapters.keys()));
                        return;
                    }
                    if (result instanceof CastResult.Reloading reloading) {
                        QuiverNotice.reloading(event.getPlayer(), cooldowns, adapters.notices(), reloading.ticksRemaining());
                        return;
                    }

                    // A deliberate press deserves feedback, unlike the silent left-click swing --
                    // EXCEPT when the right-click IS the basic attack. The bow's shot is bound to
                    // right_click only so that binding it suppresses the vanilla draw; mechanically
                    // it is a swing, and a player holding down fire is spamming an attack, not
                    // repeatedly deciding to cast something. Chatting at them once per rejected
                    // shot is the spam WeaponLeftClickListener.onSwing already refuses to produce for
                    // exactly the same reason. A costed special (emberblade's (deleted 2026-11) Fireball, the staff's
                    // bolt) is a real decision and keeps its feedback.
                    //
                    // The discriminator is DamagePayload.isBasicAttack -- the same question the
                    // tooltip and the cooldown scaler ask -- so a weapon cannot render as a stat
                    // block, swing at stat-block cadence, and then chat like an ability.
                    if (firesABasicAttack(event.getPlayer())) return;

                    // The words are core's WeaponRefusalWords, and this sends exactly those: since 2026-12-11 (Ben,
                    // Q1) a press on cooldown says nothing HERE (a named trigger's cooldown line is WeaponFire's, L3,
                    // 2026-12-12); "Not enough ..." is unchanged in its words and, since 2026-12-12 (the cooldown-lines
                    // brief, L5; Ben: "Yes"), goes to the ACTION BAR, held 30 ticks, throttled 10, no longer to chat.
                    io.github.butterflysmp.rpg.core.ability.WeaponRefusalWords.of(result).ifPresent(words ->
                            io.github.butterflysmp.rpg.paper.weapon.WeaponCooldownNotice.notEnough(event.getPlayer(), words,
                                    cooldowns, adapters.notices()));
                });

        // THE DRAGON'S PLUME'S DRAW STARTS HERE, AND ONLY FOR A WEAPON THAT BINDS NO right_click.
        //
        // Unconditional on purpose: PlumeDraw.onDrawStarted gates on the ITEM, and its gate excludes
        // every weapon whose vanilla interaction the block above just cancelled. A weapon that binds
        // right_click never reaches BowItem.use, so its draw never starts and there is nothing to
        // watch -- which is why hunters_bow (deleted 2026-11), the only bow shipped today, is not a draw weapon.
        //
        // AFTER the attempt rather than before it, so that if a weapon ever binds both, the special
        // is dispatched first and the draw watcher declines on its own terms rather than racing it.
        plumeDraw.onDrawStarted(event.getPlayer());
    }

    /**
     * A MINTED WEAPON IS NEVER PLACED AS A BLOCK (the seat's brief of 2026-11-22, ruling 7: "A Living Lantern must never
     * be placed as a block by its own right-click"). The Living Lantern is the first weapon whose material places
     * ({@code lantern}); every earlier one is a stick, a shard, a sword or a bow.
     *
     * <p><b>Why here as well as in {@link #onRightClick}.</b> The main hand is already safe there: a held weapon that
     * binds {@code right_click} gets {@code event.setCancelled(true)}, which in the pinned paper-api denies both the
     * block interaction and the item use (READ). But the OFF HAND is handed back to vanilla ({@code getHand() !=
     * HAND -> return}), and the only off-hand cancel is the stone's, so a lantern in the off hand would be placed by
     * a right-click on a block (READ). This refuses the PLACEMENT itself, keyed by the weapon id (never the material:
     * a vanilla lantern still places), whichever hand or path produced it.
     */
    @EventHandler(ignoreCancelled = true)
    public void onWeaponPlace(org.bukkit.event.block.BlockPlaceEvent event) {
        if (io.github.butterflysmp.rpg.paper.weapon.WeaponItems.weaponId(event.getItemInHand(), adapters.keys())
                .isPresent()) {
            event.setCancelled(true);
        }
    }

    /**
     * A MINTED CROSSBOW NEVER LOADS A VANILLA PROJECTILE (the seat's brief of 2026-11-22, ruling 5: "the Breacher must
     * never load or fire a vanilla arrow"). The Boltor, the Locust, Dragon's Breath and the Breacher are crossbows.
     *
     * <p><b>The main hand was already safe (READ):</b> {@link #onRightClick} cancels a held weapon's right-click, which
     * in the pinned paper-api denies the item use, so vanilla's crossbow never starts charging. <b>The OFF hand was
     * not:</b> that event is handed back to vanilla ({@code getHand() != HAND -> return}) and only a stone is
     * cancelled there, and nothing else in the tree cancelled a crossbow's load ({@code onManagedBowShot} covers the
     * Plume's draw only). What vanilla then does with an off-hand crossbow (charge, load an arrow from the inventory,
     * fire it on the next use) is INFERRED from the vanilla item, not read in the jar.
     *
     * <p>This refuses the LOAD itself ({@code EntityLoadCrossbowEvent}, cancellable, READ in the pinned paper-api by
     * {@code javap}), keyed by the weapon id, never the material: a vanilla crossbow still loads. A crossbow that never
     * loads never fires a vanilla projectile, so no shot guard is needed behind it.
     */
    @EventHandler(ignoreCancelled = true)
    public void onWeaponCrossbowLoad(io.papermc.paper.event.entity.EntityLoadCrossbowEvent event) {
        var id = io.github.butterflysmp.rpg.paper.weapon.WeaponItems.weaponId(event.getCrossbow(), adapters.keys());
        if (id.isEmpty()) return;
        if (io.github.butterflysmp.rpg.paper.weapon.VanillaShots.crossbowLoadCancelled(id.flatMap(weapons::find))) {
            event.setCancelled(true);
        }
    }

    /**
     * THE RELEASE OF A DRAWN PLUME -- and the event fires for EVERY item release on the server.
     *
     * <p>Eating, drinking, shields, crossbows, tridents, spyglasses: all of them arrive here. The
     * gate is on the ITEM, inside {@link PlumeDraw}, because an ungated {@code clearActiveItem()}
     * in this handler would break every one of those, silently, on a server where nobody is testing
     * the Plume.
     *
     * <p><b>{@code PlayerStopUsingItemEvent} is not cancellable and does not need to be.</b> It
     * fires BEFORE {@code LivingEntity.releaseUsingItem} re-reads its {@code useItem} field, so
     * clearing the active item from in here makes that re-read yield EMPTY and vanilla's whole
     * release -- {@code BowItem.releaseUsing}, {@code draw()}, {@code useAmmo} -- never runs. The
     * measurement is written up at {@link PlumeDraw}.
     */
    @EventHandler
    public void onStopUsingItem(PlayerStopUsingItemEvent event) {
        releaseBow(event.getPlayer(), event.getItem(), event.getTicksHeldFor());
    }

    /**
     * EVERY BOW RELEASE PAST THE TICKS (the Ranger rework's N6, 2026-12-05): the stop-using handler above calls this with
     * the event's own {@code getTicksHeldFor()}, and the selftest's RELEASE step calls it with the ticks a row states
     * ({@code SelfTestService.bindRelease}), so a driven release and a real one are the same code from here.
     * {@code BowReleaseRouteTest} pins the handler's one line.
     */
    public void releaseBow(org.bukkit.entity.Player player, org.bukkit.inventory.ItemStack released, int ticksHeldFor) {
        // S4 (2026-12-06): ONE ENTRY FOR EVERY HELD-AND-RELEASED RANGER WEAPON. A slingshot is answered by its own
        // handler and goes no further; every other item goes to the bow's, which ignores what is not a managed bow.
        if (slingshotDraw.onRelease(player, released, ticksHeldFor)) return;
        plumeDraw.onRelease(player, released, ticksHeldFor);
    }

    /** The pass that refills every quiver (u8/e-bow-refill, 2026-12-23), bound once by {@code RpgPlugin}. */
    private io.github.butterflysmp.rpg.paper.weapon.QuiverRefillSystem quiverRefill;

    public void bindQuiverRefill(io.github.butterflysmp.rpg.paper.weapon.QuiverRefillSystem quiverRefill) {
        this.quiverRefill = quiverRefill;
    }

    /** S2 (2026-12-06): the Slingshot's ammunition, bound once by {@code RpgPlugin} after content loads. */
    public void bindAmmo(io.github.butterflysmp.rpg.core.weapon.AmmoRegistry ammo) {
        slingshotDraw.bindAmmo(ammo);
    }

    /**
     * THE BACKSTOP: A SLINGSHOT IS NEVER CONSUMED (F13 (a), READ: the account's R3). Its wind-up is a consumable
     * component, and a consumable run to completion consumes the item. Its consume time is an hour
     * ({@code SlingshotItems.CONSUME_SECONDS}), so this should never fire; if it does, the completion is cancelled, and
     * the server then cancels the use and re-sends the held slot (R3: {@code Consumable.cancelUsingItem},
     * {@code forceHeldSlot}). LOWEST, so nothing later can un-cancel it by accident.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onSlingshotConsume(org.bukkit.event.player.PlayerItemConsumeEvent event) {
        if (slingshotDraw.slingshot(event.getItem()).isPresent()) event.setCancelled(true);
    }

    /**
     * THE BELT-AND-BRACES GUARD FOR A SHOT THAT SHOULD BE IMPOSSIBLE.
     *
     * <p>If the release clear took, vanilla never reaches the code that fires this event for one of
     * our bows. <b>Its firing is therefore the signal</b> -- see
     * {@link PlumeDraw#suppressManagedBowShot}, which logs loudly rather than cancelling quietly,
     * because a silent cancel would hide exactly the failure the guard exists for.
     */
    @EventHandler
    public void onManagedBowShot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (plumeDraw.suppressManagedBowShot(player, event.getBow())) {
            event.setCancelled(true);
        }
    }

    /**
     * NO MIRROR ARROW EVER LEAVES AS A REAL ONE (the seat's rulings B and C, 2026-11-22; the decision is core's
     * {@code MirrorShot}). Vanilla picks a bow's projectile off hand, main hand, then inventory slots 0 upward (READ,
     * {@code Player.getProjectile}), so any bow can find the Nexus mirror; and it splits the arrow off BEFORE this event
     * (READ, {@code BowItem.releaseUsing} -> {@code draw} -> {@code useAmmo}). So:
     * <ul>
     *   <li>a shot whose consumable is the mirror and that no quiver round paid is CANCELLED (a plain bow in the off hand
     *       gets no free shot); the slot is then re-drawn from the held weapon's count, so nothing is lost or made;</li>
     *   <li>a quiver-paid shot's arrow cannot be picked up (ruling B; the vanilla-driven Bow marks its paid shots, from
     *       the next PR).</li>
     * </ul>
     * HIGHEST, after any handler that pays a round at this shot, and before MONITOR, which may not change the event.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMirrorShot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        boolean nexus = NexusItems.isNexus(event.getConsumable(), adapters.keys());
        boolean paid = quiverPaidShot(event.getProjectile());
        switch (io.github.butterflysmp.rpg.core.weapon.MirrorShot.of(nexus, paid)) {
            case CANCEL -> event.setCancelled(true);
            case NO_PICKUP -> {
                if (event.getProjectile() instanceof org.bukkit.entity.AbstractArrow arrow) {
                    arrow.setPickupStatus(org.bukkit.entity.AbstractArrow.PickupStatus.DISALLOWED);
                }
            }
            case LEAVE -> { }
        }
        // THE MIRROR'S LAST ARROW (the seat's follow-up 2): a shot that took it leaves no Nexus item; put back first.
        if (nexus) io.github.butterflysmp.rpg.paper.weapon.VanillaShots.restoreTakenNexus(player,
                io.github.butterflysmp.rpg.core.weapon.VanillaShot.Consumable.MIRROR, adapters.keys(), profiles, adapters.log());
        if (nexus) io.github.butterflysmp.rpg.paper.nexus.NexusMirror.redraw(player, adapters);
    }

    /**
     * THE VANILLA-DRIVEN BOW AND CROSSBOW'S SHOT (the seat's rulings 7 to 9, B and C, 2026-11-22): give back, spend, stamp,
     * or cancel, per core's {@code VanillaShot}. HIGH: before {@link #onMirrorShot} at HIGHEST, which reads the
     * quiver-paid mark this writes.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVanillaShot(EntityShootBowEvent event) {
        vanillaShots.onShot(event);
    }

    /**
     * THE VANILLA-DRIVEN SHOT'S HIT (ruling 10): ours replaces vanilla's, as the swords' does. Vanilla's number becomes
     * the token (its hurt flash and i-frames, no double hit), the token cannot kill, and the weapon's {@code shot} on_hit
     * lands through the same sum and PLAYERHIT line. {@link #onEnvironmentalDamage} returns early on exactly these
     * ({@code VanillaShots.stamped} is the one predicate both ask).
     */
    /**
     * 2b, THE SIDES GUARD FOR A PLAYER'S VANILLA HIT (his swing, its sweep, his vanilla shot): when the one table refuses
     * PLAYER -> this victim (a summon), the event is cancelled, so neither vanilla's damage nor ours lands, and the caller
     * stops. Read through {@code CombatSides.refused}; false for every victim without a summon cell.
     */
    private boolean refusedForPlayer(LivingEntity victim, org.bukkit.event.Cancellable event) {
        var side = io.github.butterflysmp.rpg.paper.adapter.CombatSides.of(victim, adapters.keys());
        if (!io.github.butterflysmp.rpg.paper.adapter.CombatSides.refused(
                io.github.butterflysmp.rpg.core.mob.MobHostility.Side.PLAYER, side)) {
            return false;
        }
        event.setCancelled(true);
        return true;
    }

    /**
     * A3, THE VANILLA ALLY GUARD (the seat, 2026-12-02; Ben: "No party members cannot hurt each other"): a vanilla hit whose
     * causing entity is a player, on another player he is allied with, is cancelled HERE, at LOWEST, before every rider
     * (each is ignoreCancelled), so neither vanilla's damage nor ours lands. The READ of what each vanilla hit does today,
     * and what no guard sees, is {@code AllyGuard}'s. A stranger's hit is untouched (Ben: "2. A").
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAlliedVanillaHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Entity causing = event.getDamageSource().getCausingEntity();
        if (!io.github.butterflysmp.rpg.paper.party.AllyGuard.refuses(causing == null ? null : causing.getUniqueId(),
                causing instanceof Player, victim.getUniqueId(), true, adapters.allegiance(), adapters.friendship())) {
            return;
        }
        event.setCancelled(true);
        if (adapters.mobTrace().getAsBoolean()) {
            adapters.log().info(io.github.butterflysmp.rpg.paper.party.AllyGuard.traceLine(causing.getName(), victim.getName(),
                    event.getCause().name(), Bukkit.getCurrentTick()));
        }
    }

    /**
     * 2b, THE SIDES GUARD ON TARGETING (H4, H5): a targeting the one table refuses is cancelled. Today that is only a
     * summon targeting a player or a summon; a mob may target a summon (H5). A summon's own choice of target is PR 3's.
     */
    @EventHandler(ignoreCancelled = true)
    public void onSidesTarget(org.bukkit.event.entity.EntityTargetLivingEntityEvent event) {
        if (event.getTarget() == null) return;
        var keys = adapters.keys();
        var targeter = io.github.butterflysmp.rpg.paper.adapter.CombatSides.of(event.getEntity(), keys);
        var target = io.github.butterflysmp.rpg.paper.adapter.CombatSides.of(event.getTarget(), keys);
        if (io.github.butterflysmp.rpg.paper.adapter.CombatSides.refused(targeter, target)) event.setCancelled(true);
    }

    /**
     * THE BLINK'S K7 AT VANILLA'S TARGET EVENT (2026-11-26): while he is blinked no mob may take him. READ: every goal
     * that targets through {@code Mob.setTarget(target, reason)} with a reason raises this event, and so does a brain's
     * {@code StartAttacking}. Our own {@code setTarget} calls raise none (a null reason) and are refused at
     * {@code MobTargets.set} instead. HIGHEST, so a later listener cannot hand him back; not ignoreCancelled, so a refusal
     * is logged even when another listener already cancelled. A null target (forgetting) is never refused.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onHiddenTarget(org.bukkit.event.entity.EntityTargetLivingEntityEvent event) {
        if (event.getTarget() == null) return;
        if (adapters.targetGuard().refuses(event.getEntity(), event.getTarget())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVanillaShotHit(EntityDamageByEntityEvent event) {
        vanillaShots.stamped(event).ifPresent(hit -> {
            if (refusedForPlayer(hit.victim(), event)) return;            // 2b: never a summon (the one table)
            event.setDamage(TOKEN_DAMAGE);
            floorSoTokenCannotKill(hit.victim());
            vanillaShots.land(hit);
        });
    }

    /**
     * VANILLA'S WEAR ON A WEAPON VANILLA SHOOTS IS CANCELLED (the seat's ruling I, Ben's: "I'd rather have our unbreaking
     * work on the two"); ours is charged at the shot. Scoped by {@code VanillaShots.cancelsVanillaWear}: a sword and a
     * shield are untouched (the shield has its own cancel, {@link #onShieldItemDamage}).
     */
    @EventHandler(ignoreCancelled = true)
    public void onVanillaShotWeaponWear(PlayerItemDamageEvent event) {
        if (io.github.butterflysmp.rpg.paper.weapon.VanillaShots.cancelsVanillaWear(
                vanillaShots.mintedWeapon(event.getItem()))) {
            event.setCancelled(true);
        }
    }

    /** Was a quiver round spent for this shot? Marked on the projectile by the paying handler (the vanilla-driven Bow). */
    private boolean quiverPaidShot(org.bukkit.entity.Entity projectile) {
        return projectile != null && projectile.getPersistentDataContainer()
                .has(adapters.keys().quiverPaidShot, org.bukkit.persistence.PersistentDataType.BYTE);
    }

    /**
     * Does the held weapon's right_click trigger deal the wielder's ATTACK_DAMAGE stat -- i.e. is
     * this press a basic attack rather than an ability? Absent weapon, absent binding, or a literal
     * payload all read as false, so the feedback stays on by default and only a genuine basic
     * attack is silenced.
     *
     * Re-resolves the held weapon rather than reading it off the CastResult, because only Success
     * carries the definition and the results being silenced are the refusals. Same tick, same
     * thread, immediately after WeaponFire.attempt looked it up, so the two cannot disagree.
     */
    private boolean firesABasicAttack(Player player) {
        return WeaponItems.heldWeaponId(player, adapters.keys())
                .flatMap(weapons::find)
                .flatMap(weapon -> weapon.trigger("right_click"))
                // A basic attack is a NAMELESS trigger: the one rule the tooltip and the cooldown line ask (2026-12-12).
                .map(binding -> !io.github.butterflysmp.rpg.core.weapon.TriggerNames.named(binding))
                .orElse(false);
    }

    /**
     * Suppress a hijacked block's vanilla screen and open ours instead.
     *
     * <p><b>THE CANCEL IS UNCONDITIONAL AND COMES FIRST</b>, before anything looks at sneaking.
     * That ordering is the whole point of this method existing once rather than twice. It used to
     * live inside the {@code !isSneaking} guard, which meant a sneak-right-click skipped the block
     * entirely, nothing cancelled the event, and the vanilla enchanting screen opened -- the one
     * screen the hijack exists to replace. Sneaking suppresses a container GUI only when you are
     * holding a PLACEABLE item; with an empty hand it does nothing at all, so that guard was
     * resting on a rule that does not exist.
     *
     * <p><b>The bill, stated rather than inherited.</b> The enchanting table's version of this note
     * waved the cost off with "a player who wants to build against one can break and re-place it",
     * which was written about a block a base has one of. Crafting tables are everywhere, and this
     * costs two real, permanent, player-facing things:
     *
     * <ul>
     *   <li>No block can be placed against any face of any crafting table or enchanting table.
     *   <li>The vanilla RECIPE BOOK is gone for 3x3 crafting entirely -- its search, its auto-fill
     *       and its "craftable now" filter do not exist in our menu. Until Quick Craft lands,
     *       players craft from memory.
     * </ul>
     *
     * <p>Unconditional is still right. The alternative is classifying which held items suppress a
     * block-entity GUI, and that list goes stale the first time Minecraft adds a placeable -- the
     * denylist defect again, in a place where being wrong opens the very screen we replaced.
     *
     * <p><b>The sneak path can be a silent dead click, and that is accepted rather than unnoticed.</b>
     * Sneaking with a weapon that binds no {@code right_click} leaves the event cancelled and
     * nothing happens, with no feedback. That is already true of the enchanting table and is the
     * price of the escape hatch that keeps a Mage able to cast while standing at one.
     *
     * @return true if a menu was opened and the caller should stop; false to fall through to
     *         {@code WeaponFire.attempt}, which is both the sneak escape hatch and the ordinary
     *         "this block is not ours" path.
     */
    private boolean openHijackedBlock(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        BiFunction<Player, Block, Menu> opener = hijackedBlocks.get(block.getType());
        if (opener == null) return false;

        event.setCancelled(true);

        // Sneaking: fall through to WeaponFire.attempt so the weapon's right_click still fires.
        // Vanilla is already cancelled above, so the block's own screen opens for neither of us.
        if (event.getPlayer().isSneaking()) return false;

        opener.apply(event.getPlayer(), block).open();
        return true;
    }

    /**
     * Route a click to the menu that owns the top inventory.
     *
     * DISPATCH-ONLY, and the routing lives in Menu because the rule it enforces has to be the same
     * for every menu that will ever exist. Menu.handleClick cancels FIRST, unconditionally, before
     * it looks at anything; a consumer never sees the event and so cannot un-cancel it.
     *
     * getHolder() IS the registry -- no map to keep in step, and identity that a renamed item or a
     * duplicated title cannot spoof. getView().getTopInventory() rather than getInventory(): the
     * same object today, but the explicit form stays right when read beside getClickedInventory().
     *
     * <p><b>ignoreCancelled = true IS NOT DECORATION, AND DELETING IT LOOKS LIKE A TIDY-UP.</b> It
     * is the half of the Nexus lock that lives in this annotation. {@link #onNexusClick} runs at
     * LOWEST and cancels; this runs at NORMAL, strictly after, and must then SKIP -- because
     * MenuRouting does not merely un-cancel own-inventory actions, it PERFORMS shiftMove,
     * hotbarMove, offhandMove and collectToCursor by calling setItem / setCurrentItem /
     * setItemOnCursor directly. Those are real writes. A cancel at any LATER priority arrives after
     * the star has already moved and undoes nothing, which is why the guard is below rather than
     * above.
     *
     * <p><b>What its deletion would look like:</b> the star still cannot be dropped with Q, still
     * cannot be picked up in a plain inventory screen, and every menu still opens. ONLY the
     * performed routes -- shift-click into the crafting grid, number key over a grid cell -- quietly
     * start working again, and every test stays green except {@code NexusWiringSignatureTest},
     * which exists for precisely this. Same arrangement as {@link #onMobMeleeAttack} and
     * {@link #onPlayerMeleeAttack}, whose javadoc states the property both rest on: same-priority
     * order is undefined, a strictly later priority is not.
     */
    @EventHandler(ignoreCancelled = true)
    public void onMenuClick(InventoryClickEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu menu) {
            menu.handleClick(event);
        }
    }

    /**
     * A drag can place items into slots the click handler never sees. Same holder, same rule.
     *
     * <p><b>ignoreCancelled = true, for the reason spelled out on {@link #onMenuClick}</b> --
     * {@link #onNexusDrag} cancels at LOWEST and this must then skip. Pinned by
     * {@code NexusWiringSignatureTest}; deleting it is silent.
     */
    @EventHandler(ignoreCancelled = true)
    public void onMenuDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu menu) {
            menu.handleDrag(event);
        }
    }

    /**
     * Esc, the close button, death, a disconnect and shutdown ALL arrive here. One return path, so
     * the close button and the escape key cannot drift apart -- they are the same code.
     */
    @EventHandler
    public void onMenuClose(InventoryCloseEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu menu) {
            menu.handleClose(event);
        }
    }

    // ------------------------------------------------------------------ the Nexus lock
    //
    // SIX HANDLERS, because the star can leave its slot by six independent families of event and
    // an inventory guard reaches only two of them. Each is a thin adapter: NexusSlots decides,
    // this executes. Refusal is SILENT -- no message, no sound. The player can see the star did
    // not move, and updateInventory() is what makes that true rather than merely intended.
    //
    // DELIBERATELY NOT on onMenuClose: InventoryCloseEvent is not Cancellable, so ignoreCancelled
    // there would be meaningless and a seventh handler would have nothing to cancel. Applying the
    // change uniformly across all three menu dispatchers is the obvious move and the wrong one.

    /**
     * The inventory half of the lock, and the reason {@link #onMenuClick} is ignoreCancelled.
     *
     * <p><b>LOWEST, and it must be strictly below the menu dispatcher rather than above it.</b>
     * MenuRouting PERFORMS its cross-inventory moves -- shiftMove and hotbarMove call
     * {@code setCurrentItem} / {@code setItem} directly -- so a cancel at HIGHEST would arrive
     * after the star had already been written into a crafting grid and would undo nothing. Running
     * first and letting the dispatcher skip is the only arrangement that reaches those two routes.
     * Both are live today: {@code CraftingMenu.acceptsInput} returns true unconditionally over a
     * STACKING grid, and a crafting table is one right-click away.
     *
     * <p>LOWEST -> NORMAL is guaranteed by Bukkit's priority contract, not by registration order.
     * Same-priority order is undefined, which is exactly the trap {@link #onPlayerSweepAttack}'s
     * javadoc records; a strictly lower priority has no coin toss in it.
     *
     * <p><b>If someone later moves the menu dispatcher to LOWEST</b>, the two tie, ordering becomes
     * undefined again and this silently stops working for the performed routes.
     * {@code NexusWiringSignatureTest} is what goes red.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onNexusClick(InventoryClickEvent event) {
        if (!NexusSlots.refuses(event, adapters.keys(), profiles)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        player.updateInventory();

        // A REFUSED CLICK ON THE ABILITY STONE IS RECORDED AS A DROP ATTEMPT, for the Q-swing guard.
        // Measured (PLAN-build-system.md 3.1.0.1): Q over the stone in an open inventory sends an arm
        // swing FIRST and the drop click after it, in one tick -- so this record is what stops that swing
        // casting Active 1 when its deferred decision runs next tick. Recording on ANY refused stone click,
        // not only the DROP ones, is deliberate: an ordinary click sends no swing, so the extra record
        // can suppress nothing real, and it also covers creative's in-screen Q, which arrives as
        // ClickType.CREATIVE rather than DROP (measured). The refusal itself -- no cast from inside a
        // screen -- is the lock's, above; the stone casts nothing here (the clarification under RULINGS).
        if (NexusSlots.refusesStone(event, adapters.keys(), profiles)) stoneCaster.recordDropAttempt(player);

        // THE SIDE EFFECT ON AN ALREADY-REFUSED GESTURE. The refusal above is untouched -- the star
        // does not move, and there is no chat line, sound or title. What is added is that ONE of the
        // gestures this method already refuses now also opens the hub.
        //
        // THE HOOK GOES WHERE THE REFUSAL ALREADY LIVES, and that is the design rather than a
        // convenience: the star's slot is the one cell in a player's inventory where a click is
        // already guaranteed to be intercepted, so nothing new has to reach in.
        //
        // THE FOUR BOOLEANS ARE DERIVED HERE AND THE RULE IS DECIDED IN NexusOpenGesture, which is
        // unit-testable without a server. Two of these predicates did not exist in this project
        // before -- "is the open SCREEN the own inventory" and "is the cursor empty" -- and both are
        // measured rather than approximated; see NexusSlots.isOwnInventoryScreen for the three
        // near-misses that do not answer the first.
        NexusLock.Touched touched = NexusSlots.touchedOf(event.getView(), event.getRawSlot());
        boolean starsOwnSlot = touched.playerInventory()
                && touched.index() == NexusSlots.lockedSlotOf(player, profiles)
                && NexusSlots.starAt(player, adapters.keys()).test(touched.index());

        if (!NexusOpenGesture.opensHub(event.getClick(),
                NexusSlots.isOwnInventoryScreen(event.getView()),
                starsOwnSlot,
                MenuSafety.isEmpty(event.getCursor()))) {
            return;
        }

        // A SCHEDULER HOP, NOT A DIRECT open(). The click event has not finished being processed
        // and the client has not applied the cancellation; opening inline is how a desynced client
        // ends up holding a ghost item. Menu.open's javadoc carries the measured rule --
        // EntityScheduler.run "schedules a task to execute on the next tick", read off the pinned
        // paper-api -- so onEntity is already the hop and onEntityLater(.., 1) would be the same.
        //
        // NO EXPLICIT closeInventory() FIRST. That is a separate question and it is about
        // returnEverything: the own-inventory screen is not one of our menus and holds no input
        // slots of ours, so openInventory's implicit close is sufficient.
        adapters.scheduler().onEntity(player, () -> new NexusMenu(player, adapters, profiles,
                weapons, resources, recipeCatalogue, shields, armor, tools, vaults).open());
    }

    /**
     * A drag never reaches {@link #onMenuDrag} when no menu is open, so this exists in its own
     * right rather than as a second copy of the click guard. Same reason {@code Menu.handleDrag}
     * is separate from {@code handleClick}: a drag places items into slots the click handler never
     * sees, and {@code getRawSlots()} is the only thing that enumerates them.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onNexusDrag(InventoryDragEvent event) {
        if (!NexusSlots.refuses(event, adapters.keys(), profiles)) return;
        event.setCancelled(true);
        if (event.getWhoClicked() instanceof Player player) player.updateInventory();
    }

    /**
     * Q and Ctrl-Q with no screen open. Not an inventory event; the lock above cannot see it.
     *
     * <p><b>For the Ability Stone this is also its Ultimate.</b> The drop is cancelled exactly as the
     * star's is -- the stone never leaves its slot -- and then Q casts (ruling 2). The drop tick is
     * recorded FIRST, so the arm swing that arrives in the same tick (measured, every time) does not
     * also cast Active 1. Creative's hotbar Q arrives here too, as the same event (measured).
     */
    @EventHandler
    public void onNexusDrop(PlayerDropItemEvent event) {
        ItemStack dropped = event.getItemDrop().getItemStack();
        boolean star = NexusItems.isNexus(dropped, adapters.keys());
        boolean stone = StoneItems.isStone(dropped, adapters.keys());
        if (!star && !stone) return;
        event.setCancelled(true);
        event.getPlayer().updateInventory();
        if (stone) {
            stoneCaster.recordDropAttempt(event.getPlayer());
            stoneCaster.onInput(event.getPlayer(), StoneInput.Input.DROP, true, false);
        }
    }

    /**
     * F with no screen open. The in-screen F is a different event entirely and is handled by
     * {@link #onNexusClick} through ClickType.SWAP_OFFHAND.
     *
     * <p>Both directions are checked. Swapping the star OUT of the locked slot is the obvious one;
     * swapping something INTO it from the offhand is the other, and it is what would leave the
     * locked slot holding a stranger's item with the star in the offhand.
     */
    @EventHandler
    public void onNexusSwapHand(PlayerSwapHandItemsEvent event) {
        if (!isLocked(event.getMainHandItem()) && !isLocked(event.getOffHandItem())) return;
        event.setCancelled(true);
        event.getPlayer().updateInventory();
    }

    /** Either locked item -- the Nexus star or the Ability Stone. By PDC key, never by material. */
    private boolean isLocked(ItemStack item) {
        return NexusItems.isNexus(item, adapters.keys()) || StoneItems.isStone(item, adapters.keys());
    }

    /**
     * Right-clicking the held star onto an entity that TAKES it -- an item frame, a glow item
     * frame. The item leaves the hand with no inventory event of any kind, so nothing above sees it.
     *
     * <p><b>The entity type is deliberately NOT filtered.</b> An {@code instanceof ItemFrame} here
     * would read as a tightening and would be a hole: {@code PlayerInteractAtEntityEvent} declares
     * no HandlerList of its own and therefore arrives HERE, covering the whole at-entity family for
     * free. Refusing on "the player is holding the star" needs to know nothing about the target,
     * and slice 1 gives the star no right-click behaviour to preserve.
     */
    @EventHandler
    public void onNexusGiveToEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getItem(event.getHand());
        if (!isLocked(held)) return;
        event.setCancelled(true);
        player.updateInventory();
        // The stone's right-click on an ENTITY is still Active 2 (PLAN-build-system.md section 2.5), main
        // hand only -- StoneInput refuses the off hand. Every input tries (ruling 19), so an echo of the
        // same click through PlayerInteractEvent, if the client sends one, is paced by the cooldown.
        if (StoneItems.isStone(held, adapters.keys())) {
            stoneCaster.onInput(player, StoneInput.Input.RIGHT, event.getHand() == EquipmentSlot.HAND, false);
        }
    }

    /**
     * THE ABILITY STONE'S LEFT CLICK: a main-hand arm swing with the stone held casts Active 1
     * (PLAN-build-system.md section 2.5).
     *
     * <p><b>{@code PlayerArmSwingEvent}</b>, because the Q-swing guard must be ordered against the DROP
     * events, and those are Bukkit events on this thread. On 26.1.2 {@code handleAnimate} fired it for every
     * swing packet, a Q drop's included; on 26.3 {@code ServerGamePacketListenerImpl.handlePunch} fires it
     * (HAND) for every punch, and the client sends a punch only from {@code Minecraft.startAttack} and
     * {@code continueAttack}, never for a drop (READ, the 26.3 client jar, 2026-12-04), so the guard now
     * has nothing to catch and is kept. {@code WeaponLeftClickListener} handles the same event; the stone
     * has no {@code weapon_id}, so it ignores the stone by construction.
     *
     * <p>Registered on {@code PlayerAnimationEvent}, whose HandlerList {@code PlayerArmSwingEvent}
     * inherits (it declares none of its own -- read from the pinned paper-api), and narrowed by
     * {@code instanceof}.
     *
     * <p>The cast is decided ONE TICK LATER inside {@code StoneCaster.onSwing} -- see there, and
     * {@code SwingGuard}, for why. A held left click on a block swings every tick (measured), so it
     * re-casts whenever the cooldown allows (ruling 19); a held left click in AIR swings once.
     */
    @EventHandler
    public void onStoneSwing(PlayerAnimationEvent event) {
        if (!(event instanceof PlayerArmSwingEvent swing) || swing.getHand() != EquipmentSlot.HAND) return;
        if (!StoneItems.isStone(event.getPlayer().getInventory().getItemInMainHand(), adapters.keys())) return;
        stoneCaster.onSwing(event.getPlayer());
    }

    /**
     * THE ABILITY STONE NEVER DAMAGES A BLOCK. A left click on a block with the stone is a cast
     * (Active 1, from the swing above), not a dig -- so the damage is cancelled at its start, and the
     * block shows no crack and cannot break. {@code ServerPlayerGameMode.handleBlockBreakAction} fires
     * this after the {@code LEFT_CLICK_BLOCK} interact (quoted, section 1.7). Main hand only is implicit:
     * digging always uses the main hand.
     */
    @EventHandler
    public void onStoneBlockDamage(BlockDamageEvent event) {
        if (!StoneItems.isStone(event.getPlayer().getInventory().getItemInMainHand(), adapters.keys())) return;
        event.setCancelled(true);
    }

    /**
     * MINING'S INPUT (PLAN-mining.md 5.4; the seat's ruling 1, 2026-11-13): a left-click on a placed
     * patch slot's block. BlockDamageEvent fires once per click, from the dig START, BEFORE the swing
     * resets the attack ticker, so the charge read here is the click's own. No arm-swing handler and
     * no packet listener exist for mining.
     *
     * <p>NOT {@code ignoreCancelled}: {@link #onStoneBlockDamage} may already have cancelled this
     * event for a held stone, and the patch block must be protected and judged regardless (a stone
     * is not a pickaxe, so that click is Denied).
     *
     * <p><b>A BROKEN TOOL MINES NO PATCH</b> (tools amendment 1, T2, 2026-12-18; SEAT PLACEHOLDER, OPEN FOR BEN): refused here,
     * where the patch takes its hit, before the judgement, so there is no charge, no payout and no regrowth. The slot block is
     * still protected (the dig is cancelled), and the notice is the block break's. A patch hit wears no tool (READ: nothing in
     * {@code paper/mining} or {@code core/mining} touches durability), so an unbroken pickaxe still mines one for free.
     */
    @EventHandler
    public void onMiningBlockDamage(BlockDamageEvent event) {
        if (io.github.butterflysmp.rpg.paper.weapon.ToolDurability.refuses(event.getPlayer(), event.getItemInHand(), adapters.keys())
                && mining.isSlotBlock(event.getBlock())) {
            event.setCancelled(true);
            io.github.butterflysmp.rpg.paper.weapon.ToolBrokenNotice.notify(event.getPlayer(), cooldowns);
            return;
        }
        mining.onBlockDamage(event);
    }

    /** F-M5: the break routes BlockDamageEvent does not see (a creative break; a STOP on destroyPos). */
    @EventHandler
    public void onMiningBlockBreak(BlockBreakEvent event) {
        mining.onBlockBreak(event);
    }

    /**
     * Shows the player's patches in a chunk as the client receives it. PlayerChunkLoadEvent is a
     * SYNCHRONOUS event (it extends ChunkEvent with the sync constructor, and its one caller is the
     * player's chunk sender on the server tick), so this runs on the main thread.
     */
    @EventHandler
    public void onMiningChunkLoad(PlayerChunkLoadEvent event) {
        mining.onChunkLoad(event.getPlayer(), event.getChunk());
    }

    @EventHandler
    public void onMiningChunkUnload(PlayerChunkUnloadEvent event) {
        mining.onChunkUnload(event.getPlayer(), event.getChunk());
    }

    /** The dev pack's join toggle ({@code mining.dev-pack-on-join}, default false). */
    @EventHandler
    public void onMiningJoin(PlayerJoinEvent event) {
        mining.onJoin(event.getPlayer());
    }

    /** Logs the client's answer to the dev pack (MINING pack status), the gate's M-PACK witness. */
    @EventHandler
    public void onMiningPackStatus(org.bukkit.event.player.PlayerResourcePackStatusEvent event) {
        mining.onPackStatus(event.getPlayer(), event.getID(), event.getStatus().name());
    }

    /** Forgets what the client was shown. Patches and regrowth clocks are KEPT across logout. */
    @EventHandler
    public void onMiningQuit(PlayerQuitEvent event) {
        mining.onQuit(event.getPlayer());
    }

    /**
     * An armour stand with arms takes a held item, and it needs its OWN handler.
     *
     * <p><b>MEASURED, NOT ASSUMED, because the obvious reading is wrong.</b> Read from the pinned
     * paper-api jar: {@code PlayerArmorStandManipulateEvent} declares its own
     * {@code getHandlerList}/{@code getHandlers}, so it has its own HandlerList and a listener
     * registered for {@code PlayerInteractEntityEvent} NEVER RECEIVES IT -- even though it extends
     * that class. {@code PlayerInteractAtEntityEvent} declares neither and does inherit, which is
     * why {@link #onNexusGiveToEntity} covers that one and not this one. Widening a handler's NAME
     * would not have closed this route.
     */
    @EventHandler
    public void onNexusArmorStand(PlayerArmorStandManipulateEvent event) {
        if (!isLocked(event.getPlayerItem())) return;
        event.setCancelled(true);
        event.getPlayer().updateInventory();
    }

    /**
     * NO VANILLA RECIPE EVER CONSUMES A MINTED ITEM, on any surface that resolves through this
     * event.
     *
     * <p>Hijacking the crafting table block protects ONE surface. This protects the others: the 2x2
     * grid in the player's own inventory, the recipe book's auto-fill, and any workbench screen that
     * reaches a player by a route the block hijack does not cover. A minted item eaten at any of
     * them is the same silent, unrecoverable loss.
     *
     * <p>LOWEST so the result is blanked before any other plugin reads it, and so nothing downstream
     * is reasoning about a result that must not exist.
     *
     * <p><b>The event is not {@code Cancellable} and has no {@code setResult}</b> -- verified
     * against the pinned API, not assumed. Suppression is the covariant {@code getInventory()},
     * whose {@code CraftingInventory} does have {@code setResult}. Blanking to null is the refusal.
     *
     * <p><b>This event CANNOT cover the Crafter block</b>, which is why {@link #onCrafterCraft}
     * exists beside it rather than as belt and braces. See that method.
     *
     * <p>Our own crafting menu never relies on this: it screens its matrix before consulting any
     * matcher. The commit path DOES re-enter here, because the player-taking overload of
     * {@code craftItemResult} fires this event by contract -- and it passes, because the matrix was
     * already screened and holds nothing of ours.
     */
    /** E4, E5 (the seat's Eye brief, 2026-12-21): a key item of ours is never used by the normal game. See the body. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onKeyItemUse(PlayerInteractEvent event) {
        // E4 and E5 (the seat's Eye brief, 2026-12-21): a right click with a KEY ITEM of ours (the Eye of Enderman) in the
        // hand that clicked is cancelled whole, either hand, so the normal game never throws it or sets it in an End portal
        // frame, and the block clicked does nothing either (the Nexus star's rule). The item stays in hand. A plain Eye of
        // Ender is untouched. The READs are on KeyItemVanillaUses; the main hand's own branch is in onRightClick.
        Action action = event.getAction();
        if (io.github.butterflysmp.rpg.paper.keyitem.KeyItemVanillaUses.refusesRightClick(
                action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK,
                io.github.butterflysmp.rpg.paper.keyitem.KeyItems.isKeyItem(event.getItem(), adapters.keys()))) {
            event.setCancelled(true);
            // R2 (the seat's Eye brief, piece 2, 2026-12-21): the cancelled click opens his prompt, ONCE per click: the
            // off hand's event only when the main hand is EMPTY (amendment 2, P2-2, SEAT PLACEHOLDER 2026-12-21, OPEN FOR
            // BEN; EyePrompt.opensFrom). With anything in the main hand the off hand's Eye is still cancelled, above.
            if (eye != null && io.github.butterflysmp.rpg.core.keyitem.EyePrompt.opensFrom(
                    event.getHand() == org.bukkit.inventory.EquipmentSlot.HAND,
                    event.getPlayer().getInventory().getItemInMainHand().isEmpty(),
                    true)) {
                eye.onRightClick(event.getPlayer(), event.getItem());
            }
        }
    }

    /** The Eye's prompt and ready check (the seat's Eye brief, piece 2, 2026-12-21). Until bound, a key item only refuses. */
    public void bindEye(io.github.butterflysmp.rpg.paper.keyitem.EyeService eye) {
        this.eye = java.util.Objects.requireNonNull(eye);
    }

    private io.github.butterflysmp.rpg.paper.keyitem.EyeService eye;

    /** R4: the holder's quit ends the check; an asked member's is his opt out. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onEyeQuit(PlayerQuitEvent event) {
        if (eye != null) eye.onQuit(event.getPlayer());
    }

    /**
     * Amendment 2's P2-1 f (2026-12-21): while his pull is pending, his drop of a key item of ours is cancelled, so the Eye
     * that pays cannot leave by the drop key or a drag out of the window. Both raise this event (READ, paper-26.3.jar:
     * {@code ServerPlayer.drop(boolean)} and {@code AbstractContainerMenu.doClick}'s drops reach {@code LivingEntity.drop},
     * which constructs and calls {@code PlayerDropItemEvent} and puts the item back when it is cancelled). The Nexus
     * star's precedent: cancel, then {@code updateInventory}.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEyeDrop(PlayerDropItemEvent event) {
        if (eye != null && eye.refusesDrop(event.getPlayer(), event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
            event.getPlayer().updateInventory();
        }
    }

    /** R4: the holder's death ends the check (a cancelled death, inside a fight, is no death). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEyeDeath(PlayerDeathEvent event) {
        if (eye != null) eye.onDeath(event.getPlayer());
    }

    /**
     * K7 (2026-11-25): a right click with a MINTED glass bottle (the Broken Bottle) never fills it. The item's own use is
     * denied (a water source, a dragon's breath cloud), and so is the block's, on the three blocks that take a bottle (a
     * water cauldron, a beehive, a bee nest), so a chest still opens with it in hand. Either hand: a minted bottle in the
     * off hand would be destroyed the same way. A plain glass bottle is untouched. The READs are on {@code MintedBottleUse}.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onMintedBottleUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        if (!mintedBottle(event.getItem())) return;
        event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
        Block clicked = event.getClickedBlock();
        if (action == Action.RIGHT_CLICK_BLOCK && clicked != null
                && io.github.butterflysmp.rpg.paper.weapon.MintedBottleUse.denyBlock(clicked.getType().getKey().getKey())) {
            event.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);
        }
    }

    /**
     * K7: a dispenser never fills a minted bottle (READ: {@code DispenseItemBehavior$10} fires this event first; on 26.3
     * the glass bottle's behaviour is {@code $9}, which fires it inside each fill branch, still before the fill).
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onMintedBottleDispense(org.bukkit.event.block.BlockDispenseEvent event) {
        if (mintedBottle(event.getItem())) event.setCancelled(true);
    }

    /**
     * K7: a minted item is never a brewing ingredient. A glass bottle may SIT in a potion slot (READ:
     * {@code BrewingStandMenu$PotionSlot.mayPlaceItem}); a brew with any minted item in the stand is cancelled, so it can
     * never be turned into a potion, whatever mix a later version or plugin adds. FAILS CLOSED: the other slots wait too.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onMintedGearBrew(org.bukkit.event.inventory.BrewEvent event) {
        boolean gear = switch (CraftMatrixScreen.verdict(event.getContents().getContents(), adapters.keys())) {
            case CONTAINS_GEAR -> true;
            case VANILLA_ELIGIBLE -> false;
        };
        if (gear) event.setCancelled(true);
    }

    /**
     * F11 (2026-11-26, the Blast Fungus): a right click with a MINTED red mushroom, in either hand, never places, pots or
     * composts it. The main hand's cast already cancels the whole interaction ({@link #onRightClick}); this covers the OFF
     * hand, which {@code onRightClick} leaves to vanilla. A plain red mushroom is untouched. READs on
     * {@code MintedMushroomUse}.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onMintedMushroomUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        if (!mintedMushroom(event.getItem())) return;
        event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
        Block clicked = event.getClickedBlock();
        if (action == Action.RIGHT_CLICK_BLOCK && clicked != null
                && io.github.butterflysmp.rpg.paper.weapon.MintedMushroomUse.denyBlock(clicked.getType().getKey().getKey())) {
            event.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);
        }
    }

    /** F11: a zombie horse never eats a minted red mushroom (READ: tag {@code zombie_horse_food}), whichever hand holds it. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onMintedMushroomFeed(org.bukkit.event.player.PlayerInteractEntityEvent event) {
        // Only the zombie horse takes one (READ: the only item tag holding red_mushroom is zombie_horse_food), so only there:
        // every other entity interaction with it in hand is left as it is.
        if (event.getRightClicked() instanceof org.bukkit.entity.ZombieHorse
                && mintedMushroom(event.getPlayer().getInventory().getItem(event.getHand()))) {
            event.setCancelled(true);
        }
    }

    /** F11: a hopper never composts a minted red mushroom ({@code CompostItemEvent} cannot be cancelled, READ). */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onMintedMushroomMove(org.bukkit.event.inventory.InventoryMoveItemEvent event) {
        org.bukkit.Location at = event.getDestination().getLocation();
        if (at == null) return;
        if (io.github.butterflysmp.rpg.paper.weapon.MintedMushroomUse.refuseMoveInto(mintedMushroom(event.getItem()),
                at.getBlock().getType().getKey().getKey())) {
            event.setCancelled(true);
        }
    }

    /**
     * G1 (2026-12-01, the Mini Golem Seeds): a right click with MINTED pumpkin seeds, in either hand, never plants or
     * composts them. The main hand's cast already cancels the whole interaction ({@link #onRightClick}); this covers the
     * OFF hand. A plain pumpkin seed is untouched. Chickens and parrots: {@link #onMintedItemEntityInteract}. READs on
     * {@code MintedSeedsUse}.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onMintedSeedsUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        if (!mintedSeeds(event.getItem())) return;
        event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
        Block clicked = event.getClickedBlock();
        if (action == Action.RIGHT_CLICK_BLOCK && clicked != null
                && io.github.butterflysmp.rpg.paper.weapon.MintedSeedsUse.denyBlock(clicked.getType().getKey().getKey())) {
            event.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);
        }
    }

    /** G1: a hopper never composts minted pumpkin seeds ({@code CompostItemEvent} cannot be cancelled, READ). */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onMintedSeedsMove(org.bukkit.event.inventory.InventoryMoveItemEvent event) {
        org.bukkit.Location at = event.getDestination().getLocation();
        if (at == null) return;
        if (io.github.butterflysmp.rpg.paper.weapon.MintedSeedsUse.refuseMoveInto(mintedSeeds(event.getItem()),
                at.getBlock().getType().getKey().getKey())) {
            event.setCancelled(true);
        }
    }

    private boolean mintedSeeds(org.bukkit.inventory.ItemStack item) {
        return item != null && io.github.butterflysmp.rpg.paper.weapon.MintedSeedsUse.isMintedSeeds(
                WeaponItems.weaponId(item, adapters.keys()).isPresent(), item.getType().getKey().getKey());
    }

    private boolean mintedMushroom(org.bukkit.inventory.ItemStack item) {
        return item != null && io.github.butterflysmp.rpg.paper.weapon.MintedMushroomUse.isMintedMushroom(
                WeaponItems.weaponId(item, adapters.keys()).isPresent(), item.getType().getKey().getKey());
    }

    private boolean mintedBottle(org.bukkit.inventory.ItemStack item) {
        return item != null && io.github.butterflysmp.rpg.paper.weapon.MintedBottleUse.isMintedBottle(
                WeaponItems.weaponId(item, adapters.keys()).isPresent(), item.getType().getKey().getKey());
    }

    /**
     * H12 (the Healing Tome's book): A VILLAGER NEVER BUYS ONE OF OUR ACCESSORIES. READ, the server jar:
     * {@code MerchantResultSlot.onTake} fires this event BEFORE {@code MerchantOffer.take(slot 0, slot 1)}, and a cancel
     * zeroes the result, resends the menu and returns, so the cost slots are never taken. {@code PlayerTradeEvent}
     * declares no handler list of its own (READ, javap), so this hears villager and wandering-trader trades alike. A plain
     * book still trades. See {@code AccessoryVanillaUses}.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAccessoryTrade(io.papermc.paper.event.player.PlayerPurchaseEvent event) {
        if (!(event.getPlayer().getOpenInventory().getTopInventory() instanceof org.bukkit.inventory.MerchantInventory m)) {
            return;
        }
        if (!io.github.butterflysmp.rpg.paper.accessory.AccessoryVanillaUses.refusesTrade(
                io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.isAccessory(m.getItem(0), adapters.keys()),
                io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.isAccessory(m.getItem(1), adapters.keys()))) {
            return;
        }
        event.setCancelled(true);
        event.getPlayer().sendMessage(Component.text(
                io.github.butterflysmp.rpg.core.accessory.AccessoryRefusals.TRADE, NamedTextColor.RED));
    }

    /**
     * H12: A PLAYER NEVER PUTS ONE OF OUR ACCESSORIES INTO A CHISELED BOOKSHELF. READ: {@code bookshelf_books} lists
     * {@code minecraft:book}. Cancelling the right-click stops the block's use; a plain book still shelves.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onAccessoryShelved(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        if (!io.github.butterflysmp.rpg.paper.accessory.AccessoryVanillaUses.refusesShelf(
                event.getClickedBlock().getType() == org.bukkit.Material.CHISELED_BOOKSHELF,
                io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.isAccessory(event.getItem(), adapters.keys()))) {
            return;
        }
        event.setCancelled(true);
        event.getPlayer().sendMessage(Component.text(
                io.github.butterflysmp.rpg.core.accessory.AccessoryRefusals.SHELF, NamedTextColor.RED));
    }

    /**
     * N2 (the seat, 2026-11-30): A SMITHING TABLE NEVER SPENDS ONE OF OUR ACCESSORIES. READ: lapis lazuli is in
     * {@code trim_materials}, the addition every armor-trim recipe takes, so a Mana Necklace in the addition slot beside a
     * trim template and a plain armor piece would be consumed as lapis. {@link #onPrepareSmithing} (HIGH) acts only on a
     * minted WEAPON base and leaves a plain base to vanilla, so this runs AFTER it (HIGHEST) and empties the result when any
     * input is an accessory: nothing can be taken and nothing is spent. Silent, as the crafting guards are. A plain lapis
     * still trims. See {@code AccessoryVanillaUses}.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAccessorySmithing(org.bukkit.event.inventory.PrepareSmithingEvent event) {
        org.bukkit.inventory.SmithingInventory inv = event.getInventory();
        if (io.github.butterflysmp.rpg.paper.accessory.AccessoryVanillaUses.refusesSmithing(
                io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.isAccessory(inv.getInputTemplate(), adapters.keys()),
                io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.isAccessory(inv.getInputEquipment(), adapters.keys()),
                io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.isAccessory(inv.getInputMineral(), adapters.keys()))) {
            event.setResult(null);
        }
    }

    /** G5 (the seat, 2026-11-30): no entity but a player picks up an accessory of ours. Silent. {@code AccessoryVanillaUses}. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAccessoryPickedUp(org.bukkit.event.entity.EntityPickupItemEvent event) {
        if (io.github.butterflysmp.rpg.paper.accessory.AccessoryVanillaUses.refusesPickup(
                event.getEntity() instanceof org.bukkit.entity.Player,
                io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.isAccessory(event.getItem().getItemStack(), adapters.keys()))) {
            event.setCancelled(true);
        }
    }

    /** G5: a furnace kind never LIGHTS for an accessory input (no fuel is spent). {@code AccessoryVanillaUses}. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAccessoryFurnaceBurn(org.bukkit.event.inventory.FurnaceBurnEvent event) {
        if (event.getBlock().getState(false) instanceof org.bukkit.block.Furnace furnace
                && io.github.butterflysmp.rpg.paper.accessory.AccessoryVanillaUses.refusesFurnace(
                        io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.isAccessory(
                                furnace.getInventory().getSmelting(), adapters.keys()))) {
            event.setCancelled(true);
        }
    }

    /** G5: nor does a lit one cook an accessory (the input is not taken, no result is made). {@code AccessoryVanillaUses}. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAccessoryFurnaceSmelt(org.bukkit.event.inventory.FurnaceSmeltEvent event) {
        if (io.github.butterflysmp.rpg.paper.accessory.AccessoryVanillaUses.refusesFurnace(
                io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.isAccessory(event.getSource(), adapters.keys()))) {
            event.setCancelled(true);
        }
    }

    /** H12: nor does a hopper (or a hopper minecart) move one into a chiseled bookshelf. A plain book still moves. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAccessoryHoppered(org.bukkit.event.inventory.InventoryMoveItemEvent event) {
        if (io.github.butterflysmp.rpg.paper.accessory.AccessoryVanillaUses.refusesShelf(
                event.getDestination().getType() == org.bukkit.event.inventory.InventoryType.CHISELED_BOOKSHELF,
                io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.isAccessory(event.getItem(), adapters.keys()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        boolean refuse = switch (CraftMatrixScreen.verdict(
                event.getInventory().getMatrix(), adapters.keys())) {
            case CONTAINS_GEAR -> true;
            case VANILLA_ELIGIBLE -> false;
        };
        if (refuse) event.getInventory().setResult(null);
        // THE SEAT'S RULING (b), 2026-12-06 (GATE-slingshot's boot of becb6359 failed R0h on the registrar's WARN): the
        // player's OWN grid cannot mint, so a recipe of ours whose result must be minted shows NO RESULT there; nothing
        // can be taken, so nothing is consumed. A table (and our menu's commit, a 3x3: WORKBENCH) is unchanged. The READ
        // is OwnGridCraft's javadoc.
        if (OwnGridCraft.showsNoResult(event.getInventory().getType() == org.bukkit.event.inventory.InventoryType.CRAFTING,
                RecipeProbe.keyOf(event.getRecipe()),
                adapters.keys().namespace(), adapters.craftResults())) {
            event.getInventory().setResult(null);
        }
    }

    /**
     * The Crafter block, which {@link #onPrepareCraft} is STRUCTURALLY UNABLE to reach.
     *
     * <p>Not a guess and not defensive duplication: {@code CrafterInventory}'s superinterfaces are
     * {@code Inventory} and {@code Iterable<ItemStack>}. It does NOT extend
     * {@code CraftingInventory}, and {@code PrepareItemCraftEvent}'s only constructor takes a
     * {@code CraftingInventory}. The event therefore cannot be constructed for a Crafter, so a
     * redstone-driven Crafter would happily eat a minted item with the other handler in place and
     * nothing would fire.
     *
     * <p>This event, unlike that one, IS {@code Cancellable}. Cancelling is the refusal: the block
     * keeps its ingredients and simply does not craft.
     *
     * <p>The matrix comes from the block's own container, because the event carries the recipe and
     * the result but not the ingredients, and {@code CrafterInventory} exposes no {@code getMatrix}.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onCrafterCraft(CrafterCraftEvent event) {
        // FAILS CLOSED. A CrafterCraftEvent whose block is not a Crafter should be impossible, and
        // if it ever happens we cannot read the ingredients -- which means we cannot tell whether
        // one of them is a player's minted gear. "Unsure means NO CRAFT" is the rule the whole arc
        // rests on, and a bare return here would have been the single line in this slice that said
        // the opposite, in the guard for the surface with the weakest witness.
        //
        // The cost of being wrong in this direction is a Crafter that refuses to craft. The cost of
        // being wrong in the other is a player's weapon, silently and unrecoverably.
        if (!(event.getBlock().getState() instanceof Crafter crafter)) {
            event.setCancelled(true);
            return;
        }

        // GUARD ONE -- THE CORRECTNESS INVARIANT. An INGREDIENT is ours, so the craft would eat a
        // player's minted item. This is the rule the whole arc rests on and it is not negotiable.
        boolean containsGear = switch (CraftMatrixScreen.verdict(
                crafter.getInventory().getContents(), adapters.keys())) {
            case CONTAINS_GEAR -> true;
            case VANILLA_ELIGIBLE -> false;
        };
        if (containsGear) {
            event.setCancelled(true);
            return;
        }

        // GUARD TWO -- THE POLICY. The OUTPUT should be ours. Our table mints on craft; a Crafter
        // does not, so without this a Crafter is the one remaining route to a plain vanilla shield,
        // and the hole widens with every gear kind the roadmap adds. Refusing also stops RPG gear
        // being redstone-farmed, by construction rather than by a list.
        //
        // KEPT SEPARATE FROM GUARD ONE ON PURPOSE, and the two must never be merged into one
        // condition. They refuse for different reasons and have different scopes: guard one protects
        // an item a player already owns and applies to INGREDIENTS; this one is an economy decision
        // about OUTPUTS and applies to items no definition has ever claimed. Someone will eventually
        // want to relax this -- a config flag, a permission, an exception for one material -- and if
        // the two are welded together they will relax the invariant with it, and a Crafter will
        // quietly start eating minted weapons again.
        //
        // ALLOWLIST-SHAPED: everything durable is refused, with no carve-outs for materials that
        // "will never be gear". The moment it becomes "durable except shears, flint and steel,
        // fishing rods" it is ANY_BUT_SHIELD in a new costume, and the next durable item Minecraft
        // adds would be admitted by default rather than refused by default.
        //
        // ACCEPTED COST: cancelling keeps the ingredients, so a redstone clock will pulse a full
        // Crafter forever with nothing coming out, and CrafterCraftEvent has no feedback channel to
        // say why. A REFUSED CRAFTER LOOKS LIKE A JAM, NOT AN ERROR -- the same shape as the
        // sneak-right-click dead click, and accepted for the same reason.
        //
        // GUARD TWO, FIRST ARM -- A RECIPE OF OURS. Required since slice 7, not defensive.
        //
        // The durability test below was a COMPLETE statement of this policy only while every
        // claimed result was durable, which was true for as long as a claim could only be made on a
        // material. A custom recipe breaks it: our recipes register a PLAIN VANILLA result, and the
        // Flint Staff's is a `stick`. A stick is not durable, so the test below waves it straight
        // through, and a redstone Crafter becomes a machine that turns flint into sticks off a
        // recipe whose only purpose is to make weapons.
        //
        // Matched on the KEY rather than the output, because the output is exactly what durability
        // can no longer see.
        // The same predicate the player's own grid asks (OwnGridCraft, 2026-12-06), so the two surfaces cannot disagree.
        if (OwnGridCraft.mintedRecipeOfOurs(RecipeProbe.keyOf(event.getRecipe()),
                adapters.keys().namespace(), adapters.craftResults())) {
            event.setCancelled(true);
            return;
        }

        if (WeaponDurability.maxOf(event.getResult()).isPresent()) {
            event.setCancelled(true);
        }
    }

    /**
     * Earned vanilla XP becomes player XP, one for one.
     *
     * <p>The whole of the progression hook. {@code ProfileService.addLifetimeXp} does the
     * arithmetic and {@code PlayerLevel} owns the curve; this method's only job is to turn an event
     * into a number.
     *
     * <h2>*** WHAT FIRES THIS EVENT IS NARROWER THAN ITS NAME, AND IT WAS MEASURED ***</h2>
     *
     * <b>{@code PlayerExpChangeEvent} is raised from exactly ONE place in the server.</b> Measured
     * 2026-09-17 against the pinned {@code run/versions/26.1.2/paper-26.1.2.jar}: only two classes
     * in the whole jar reference it -- {@code net.minecraft.world.entity.ExperienceOrb}, which
     * raises it, and {@code CraftEventFactory}, which builds it. The factory method's signature is
     * {@code callPlayerExpChangeEvent(Player, ExperienceOrb, int)}: <b>it requires an orb, and
     * there is no orbless overload.</b>
     *
     * <p><b>So this fires on ORB PICKUP and on nothing else</b>, and three consequences follow that
     * would each otherwise need a guard:
     *
     * <ul>
     *   <li><b>{@code setLevel}/{@code setExp} do not reach it.</b> {@code CraftPlayer} is not one
     *       of the two referencing classes. So the enchant table's spend and the grindstone's
     *       refund -- which are wallet-symmetric {@code setLevel}/{@code setExp} writes, by
     *       {@code EnchantMenu}'s ruling -- <b>cannot move a player's level.</b> That is a
     *       CONSEQUENCE OF THE HOOK, NOT A GUARD: there is no check here to delete, and nothing
     *       goes red if someone adds a third wallet writer. Lifetime XP counts what a player
     *       EARNED, and spending is not earning.</li>
     *   <li><b>{@code /xp} does not reach it either.</b> {@code ExperienceCommand$Type}'s bootstrap
     *       table resolves its four arms to {@code Player.giveExperiencePoints},
     *       {@code ServerPlayer.giveExperienceLevels}, {@code setExperiencePoints} and
     *       {@code setExperienceLevels} -- no orb among them -- and
     *       {@code giveExperiencePoints} raises no Bukkit event at all. <b>An operator granting XP
     *       by command moves the vanilla bar and NOT the player level.</b> Recorded because it will
     *       be rediscovered otherwise; see {@code GATE-nexus.md}'s SLICE 9 preamble.</li>
     *   <li><b>A bottle o' enchanting DOES reach it</b>, because
     *       {@code ThrownExperienceBottle} calls {@code ExperienceOrb.awardWithDirection}. That is
     *       the cheap survival-legal staging instrument for the gate rows.</li>
     * </ul>
     *
     * <h2>LOWEST, AND NO {@code ignoreCancelled} -- THE FLAG WOULD BE INERT</h2>
     *
     * <b>LOWEST</b> is Ben's ruling: we read the amount the server produced, before any other
     * plugin's multiplier. Progression is then a function of what the player did, not of what else
     * is installed.
     *
     * <p><b>{@code ignoreCancelled = true} was briefed and is NOT written here, because
     * {@code PlayerExpChangeEvent} IS NOT {@code Cancellable}.</b> Measured against the pinned
     * {@code paper-api-26.1.2.build.74-stable}: the chain is {@code PlayerExpChangeEvent ->
     * PlayerEvent -> Event} and none of the three implements it, against
     * {@code PlayerItemConsumeEvent} on the same instrument, which prints
     * {@code implements org.bukkit.event.Cancellable}. Bukkit only consults the flag for a
     * {@code Cancellable}, so writing it would have been <b>a control credited with protecting
     * something it does not touch</b> -- readable, plausible, and doing nothing forever.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerExpChange(PlayerExpChangeEvent event) {
        // ONE FOR ONE. No multiplier, no curve applied here -- PlayerLevel turns the total into a
        // level, and keeping the stored number raw is what makes a retune cost nothing.
        profiles.addLifetimeXp(event.getPlayer().getUniqueId(), event.getAmount());
        int pickedUp = event.getAmount();
        // MENDING (the seat's brief of 2026-12-20, update 6, E4; Ben: "xp Picked up DOES NOT go to your XP resource but DOES
        // count toward your player level"). AFTER the lifetime XP above, which counts the WHOLE pickup, points Mending uses
        // included. The points it uses are taken off the amount the server then hands to the XP bar (READ, 26.3 server jar:
        // ExperienceOrb.playerTouch calls giveExperiencePoints(event.getAmount()) after this event), and what no item needs
        // goes to the bar as normal. This event is raised by an orb pickup and nothing else (above), so a command, the
        // grindstone's refund and the conversion's refund never reach it: they mend nothing and are never reduced.
        int left = io.github.butterflysmp.rpg.paper.weapon.MendingItems.mendOnPickup(event.getPlayer(), pickedUp,
                adapters.keys(), adapters.enchants(), armor, plugin.getLogger(), adapters.mobTrace(),
                Bukkit::getCurrentTick);
        if (left != pickedUp) event.setAmount(left);
    }

    /**
     * Without these clears, every player who has ever cast anything keeps a
     * cooldown and resource bucket until the server restarts. Both structures
     * are concurrent, so no scheduler hop is needed to drop them.
     *
     * Dropping the mana pool is also correct game behaviour, not just hygiene:
     * an absent pool reads as full, so a returning player starts charged.
     */
    /**
     * THE RELOAD SWEEP ALWAYS DESCRIBES THE WEAPON IN YOUR HAND.
     *
     * <p>A vanilla cooldown belongs to the PLAYER and is keyed by cooldown group; a reload belongs to
     * the ITEM. So the two can diverge, and the divergence is not symmetric -- <b>a sweep that
     * outlives its reload also BLOCKS USE</b> of any weapon in the same group
     * ({@code ServerPlayerGameMode.useItem} returns PASS before it ever calls {@code ItemStack.use}).
     * A second Plume would refuse to draw for a reload it is not running.
     *
     * <p>So each slot change clears the group of the weapon being put away and re-derives the sweep
     * for the one being taken out, from that item's own deadline. <b>Nothing is remembered between
     * the two.</b>
     *
     * <p>Not cancellable-guarded on purpose: this is a read plus two player writes, and a cancelled
     * slot change leaves the player holding the ORIGINAL item, which is the {@code previous} argument
     * -- so the worst case is that the correct sweep is re-derived for the slot they never left.
     */
    @EventHandler
    public void onHeldItemChange(PlayerItemHeldEvent event) {
        var inventory = event.getPlayer().getInventory();
        QuiverSweep.reassert(event.getPlayer(),
                inventory.getItem(event.getPreviousSlot()),
                inventory.getItem(event.getNewSlot()),
                weapons, adapters, Bukkit.getCurrentTick());
        // S3 (the seat's fix-round brief, 2026-12-08): IN THE SADDLE, SWITCHING TO THE WEAPON HIS RIDE CAME FROM RE-DERIVES
        // ITS BITE SWEEP, from the new slot's item (the event fires before the switch, as the mirror below says).
        summons.rides().heldChanged(event.getPlayer(), inventory.getItem(event.getNewSlot()));
        // THE MIRROR (2026-11-22): the event fires BEFORE the slot switches, so it is drawn from the item ABOUT to be
        // held -- the new slot's -- not from getItemInMainHand(), which is still the old one here.
        io.github.butterflysmp.rpg.paper.nexus.NexusMirror.redraw(event.getPlayer(), adapters,
                inventory.getItem(event.getNewSlot()));
    }

    /**
     * The selftest's ASK step reads the player's next chat line (GATE-dragon-fix.md, C6). This runs on Paper's ASYNC
     * chat thread, so it touches nothing: it renders the message to plain text (Adventure serialisation, no Bukkit
     * state) and hands it to the service, which hops to the player's own scheduler. MONITOR, and it never cancels: the
     * line still reaches chat as typed. Without a waiting question the run ignores it.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSelfTestChat(io.papermc.paper.event.player.AsyncChatEvent event) {
        selfTest.onChat(event.getPlayer(),
                net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(event.message()));
    }

    /**
     * A PLAYER'S LEVEL IN CHAT (Ben, 2026-12-19): {@code <Name [Lv N]> message}, N his EFFECTIVE level, the number his
     * sidebar shows. Sets the renderer and nothing else: it never cancels and never sends the message itself, so the
     * signed message goes out as Paper sends it, with our line as its unsigned content.
     *
     * <p><b>THE THREAD.</b> Paper's ASYNC chat thread for a typed line. The level is read ONCE, here, through
     * {@code ProfileService.profile}: a {@code ConcurrentHashMap} of futures and an immutable {@code PlayerProfile}, no
     * Bukkit call. A player whose profile is not loaded keeps the server's default rendering, untouched.
     *
     * <p><b>BESIDE {@link #onSelfTestChat}.</b> This runs at NORMAL, that one at MONITOR, so this sets the renderer
     * first; that one reads {@code event.message()}, which a renderer does not change, so neither disturbs the other.
     */
    @EventHandler(ignoreCancelled = true)
    public void onLevelChat(io.papermc.paper.event.player.AsyncChatEvent event) {
        Optional<io.github.butterflysmp.rpg.storage.PlayerProfile> profile = profiles.profile(event.getPlayer().getUniqueId());
        if (profile.isEmpty()) return;
        int level = io.github.butterflysmp.rpg.core.progression.PlayerLevel.effectiveLevel(profile.get().lifetimeXp());
        event.renderer(io.github.butterflysmp.rpg.paper.profile.LevelChat.renderer(level));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // BEFORE EVERYTHING: a running selftest restores the inventory, XP and position it changed, and
        // the restore must write while the inventory can still be written (PLAN-selftest.md §4).
        selfTest.onQuit(event.getPlayer());
        // THE MIRROR IS NEVER SAVED (2026-11-22): the star goes back before the inventory is written to disk, so no saved
        // inventory holds arrows where the star was. After the selftest's restore, which may itself have put a mirror back.
        io.github.butterflysmp.rpg.paper.nexus.NexusMirror.restoreStar(event.getPlayer(), adapters.keys());
        // A quit inside a fight's world: he is out of it, his return kept for the next login (step F8b).
        fights.onQuit(event.getPlayer());
        if (sidebar != null) sidebar.quit(event.getPlayer());   // S3: dropped at quit
        if (parties != null) parties.quit(event.getPlayer());   // P-5: his offline clock starts
        // His behavioural enchants' records go with him (Kinetic Tremors: "forgotten ... on his quit", 2026-11-23).
        adapters.behaviourHits().streaks().forgetPlayer(event.getPlayer().getUniqueId());
        // And his Wildfire chains (2026-11-24: "forgotten on ... his quit").
        adapters.behaviourHits().chains().forgetPlayer(event.getPlayer().getUniqueId());
        // And his Drumming Beat streak (the Bone Club's M5, 2026-11-26).
        adapters.behaviourHits().drums().forget(event.getPlayer().getUniqueId());
        // And his Whisper of the Void arrow count (brief R1, 2026-12-18: in memory, never saved, dropped when he quits).
        adapters.behaviourHits().shotCounts().forget(event.getPlayer().getUniqueId());
        // And his orb (Lapis Crystal's D2, B6: removed on his quit).
        io.github.butterflysmp.rpg.paper.weapon.OrbRemovals.remove(adapters, event.getPlayer().getUniqueId(), "quit");
        // And his fused chunks (the seat's F2, 2026-11-26: removed on his quit; none goes off after he leaves).
        io.github.butterflysmp.rpg.paper.weapon.FusedRemovals.removeAllOf(adapters, event.getPlayer().getUniqueId(), "quit");
        io.github.butterflysmp.rpg.paper.weapon.PulseRemovals.end(adapters, event.getPlayer().getUniqueId(), "quit");   // Smolder, Z5: his pending pulses
        io.github.butterflysmp.rpg.paper.weapon.OrbitRemovals.end(adapters, event.getPlayer().getUniqueId(), "quit");   // Inferno, I9: his ring
        // And his summons (3b, D7: removed on his quit).
        io.github.butterflysmp.rpg.paper.summon.SummonRemovals.removeAllOf(adapters, event.getPlayer().getUniqueId(),
                io.github.butterflysmp.rpg.core.summon.SummonRemoval.QUIT);
                summons.feeds().forget(event.getPlayer().getUniqueId());   // 4b: nothing of his is kept
        summons.forgetDismissed(event.getPlayer().getUniqueId());   // the dismiss's swing mark (2026-12-19)
        summons.rides().quit(event.getPlayer());   // R5: his ride and its snapshot (he was ejected just above, R12)
        // His blink (the Blink Tome's K4): a blinked state ends on his quit, taking off only what it applied, while he is
        // still valid; and his check clock stops.
        healthSystem.blinkTomes().ifPresent(b -> b.onQuit(event.getPlayer()));
        healthSystem.haze().ifPresent(h -> h.onQuit(event.getPlayer()));   // his haze likewise, after the Blink (its H3)
        // His decoy (Levitate, O9): ended on his quit, why=quit, while he is valid and BEFORE his data is saved, so no
        // effect or modifier of ours is written with him; its body removed.
        stoneCaster.decoys().onQuit(event.getPlayer());

        // FIRST, ahead of the clears: a menu holding this player's weapon must give it back while
        // their inventory can still be written. Writes during PlayerQuitEvent persist -- the save
        // runs after this event. Bukkit does fire InventoryCloseEvent on disconnect, but its
        // ordering relative to this event is version-dependent, and returnEverything is idempotent,
        // so CAUSING the close costs nothing and depends on nothing.
        event.getPlayer().closeInventory();

        UUID playerId = event.getPlayer().getUniqueId();
        // HIS COOLDOWNS ARE KEPT (update 3, 2026-12-17): they are deadlines in server ticks and run on while he is away.
        // Only entries already over go, his and those of anyone not online (CooldownTracker.onQuit, the bound).
        cooldowns.onQuit(playerId, id -> Bukkit.getPlayer(id) != null);
        stoneCaster.forget(playerId);         // the Q-swing guard's drop tick, and the recast state
        adapters.safeLandings().forget(playerId);   // a leap's fall-damage mark (section 7.6)
        if (spearPounces != null) spearPounces.clear(event.getPlayer(), io.github.butterflysmp.rpg.core.weapon.PounceCharges.Reason.QUIT);   // K2
        adapters.reductions().close(playerId);      // the Melee ultimate's reduction (A7): never outlives his session
        meleeHits.forgetAttacker(playerId);   // drop any swing that never landed
        hitWear.close(playerId);              // H1: and any hit window (one never outlives its tick anyway)
        damageWindow.forget(playerId);        // and their environmental window, or the map grows
        voidHits.forget(playerId);            // and any void mark the HURT line never took
        adapters.scorch().forget(playerId);   // and their burn
        WitherPotion.forgetAndStrip(adapters.wither(), event.getPlayer());   // their wither, and its potion
        // S2 (2026-12-11): his timed save ends here, before his quit's own save below. The server retires his entity
        // scheduler after this event anyway (PlayerList.remove, offset 303); this drops our handle.
        if (autosave != null) autosave.stop(playerId);
        // S5 (2026-11-28): his souls into his cached profile BEFORE the pool is cleared and the profile saved below.
        healthSystem.souls().ifPresent(s -> s.onQuit(playerId));
        // B2 (2026-12-23): the refill's loop ends BEFORE his quiver is taken, so no later step of it can seed him again.
        if (quiverRefill != null) quiverRefill.onQuit(playerId);
        // Q6 (2026-12-07): HIS QUIVER into his cached profile, BEFORE the profile saves below.
        adapters.quivers().onQuit(playerId, event.getPlayer().getName());
        // M6 (2026-12-05): the profile's save captures his LIVE MANA from the pool, so the pool is cleared AFTER it. Cleared
        // first, his pool reads FULL (an absent entry is full) and every quit would save full mana.
        profiles.onQuit(playerId);
        resources.clear(playerId);
        // Drop the cached vault. DELIBERATELY DOES NOT SAVE -- write-through already put every page
        // on disk, and a save here would mask a broken write-through by making an ordinary quit look
        // correct on a build whose per-mutation write did nothing. See VaultService.onQuit.
        vaults.onQuit(playerId);
        // And the cached accessories, for the vault's reason: every equip and unequip was written
        // through when it happened, so there is nothing to save here.
        adapters.accessories().service().onQuit(playerId);
        // And the cached Catalogue discoveries (K3), for the vault's reason: each was written through when made.
        adapters.catalogue().onQuit(playerId);
        // And the cached build, for the same reason: every change was written through.
        adapters.stones().builds().onQuit(playerId);
        adapters.accessories().forget(playerId);
        // Drop custom-health state so no modifier or entry leaks across sessions.
        healthSystem.onQuit(playerId);
        // And drop the armor-bar override with it. API-added attribute modifiers persist in player
        // data, so a player who logs out in armor would otherwise carry a large negative armor
        // modifier written by a plugin that might not be installed next time they log in.
        ArmorBarOverride.clear(event.getPlayer(), adapters.keys());
        // Same reasoning for the attack-speed override: a player who logs out holding a boosted
        // weapon would otherwise keep a plugin-written attack-speed modifier in their player data.
        AttackSpeedAttributeOverride.clear(event.getPlayer(), adapters.keys());
        // Stop the action-bar loop and drop its handle.
        statsBar.onQuit(playerId);
        healthRegen.onQuit(playerId);
    }

    /**
     * Death is a setback, not a loot loss: keep inventory + XP, drop nothing. The only path that kills a
     * player is our own setHealth(0) on a custom-HP-zero (PlayerHealthSystem.onChange), so this is global
     * -- there is no vanilla-death path to scope around. Sets flags only; it never touches the store.
     */
    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        // A death inside an arena fight: it is CANCELLED and he goes DOWN (step F9d). His combat state is reset here
        // as a respawn would reset it, because no respawn follows.
        // His blink ends on his death (the Blink Tome's K4), a fight's cancelled death (DOWN) included.
        healthSystem.blinkTomes().ifPresent(b -> b.onDeath(event.getPlayer()));
        healthSystem.haze().ifPresent(h -> h.onDeath(event.getPlayer()));   // Haze's H3: likewise, after the Blink
        stoneCaster.decoys().onDeath(event.getPlayer());   // Levitate, O9: why=died, a fight's DOWN included
        if (fights.onPlayerDeath(event)) onDowned(event.getPlayer());
        // FIRST: return anything a menu is holding while the inventory still exists. The drops list
        // is already populated by the time this event fires, so a returned weapon cannot leak into
        // it -- and setKeepInventory below means it survives the death either way. Caused here
        // rather than relied upon, because "the client closes the container on death" is a
        // behaviour, not a contract.
        event.getPlayer().closeInventory();

        event.setKeepInventory(true);
        event.getDrops().clear();
        event.setKeepLevel(true);
        event.setDroppedExp(0);

        // Section 7.4 and 7.6: the respawned body did not cast the Recall a window was opened for, nor take the
        // leap a safe landing was armed for.
        stoneCaster.onDeath(event.getPlayer().getUniqueId());
        adapters.safeLandings().forget(event.getPlayer().getUniqueId());
        // K2 (2026-12-18): his pounce's hold ends with his death, a fight's DOWN included (this handler runs for both).
        if (spearPounces != null) spearPounces.clear(event.getPlayer(), io.github.butterflysmp.rpg.core.weapon.PounceCharges.Reason.DEATH);
        // A7 (the Melee ultimate's groundwork, 2026-12-15): his reduction does not outlive his death, a fight's DOWN included.
        adapters.reductions().close(event.getPlayer().getUniqueId());
        // P-A1 (Purify's amendment, 2026-12-20): his heal chain ends with his death, a fight's DOWN included; a respawn
        // inside one interval does not bring it back (Purification.Regimens.died).
        adapters.purifyRegimens().died(event.getPlayer().getUniqueId());
    }

    /**
     * F9d a: HE WENT DOWN INSTEAD OF DYING, so no respawn follows. What a respawn resets is reset here, minus what a
     * respawn restarts (his loops never stopped: he was never dead):
     * <ul>
     *   <li>custom HP to his maximum (the store reached zero, which is what killed him; a down player takes no damage,
     *       and a revive sets its own fraction, step F9e);</li>
     *   <li>the damage window, scorch, wither and its potion, the Recall window and the safe landing, as on respawn.</li>
     * </ul>
     */
    private void onDowned(Player p) {
        UUID id = p.getUniqueId();
        if (adapters.stats().tracks(id)) adapters.stats().heal(id, adapters.stats().max(id), id, true);
        damageWindow.forget(id);
        adapters.scorch().forget(id);
        WitherPotion.forgetAndStrip(adapters.wither(), p);
        stoneCaster.onDeath(id);
        adapters.safeLandings().forget(id);
    }

    /**
     * F9d b: A DOWN PLAYER TAKES NO DAMAGE AT ALL, of any kind, first of anything (every pricing handler here ignores a
     * cancelled event). READ: the void's {@code out_of_world} bypasses a spectator's invulnerability.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDownPlayerDamaged(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player p && fights.isDown(p)) event.setCancelled(true);
    }

    /** F9d e: a down spectator who leaves the fight's world by any means is out, and returned. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onFightWorldLeft(org.bukkit.event.player.PlayerChangedWorldEvent event) {
        fights.onWorldChange(event.getPlayer(), event.getFrom());
    }

    /**
     * Respawn after a custom-HP death: reset custom HP to full and RESTART the two per-entity loops that
     * self-cancelled on the death screen (EntityTaskTarget is inactive while dead). Mirrors onJoin's
     * health + nameplate wiring; the profile is not reloaded (it persists across death). The nameplate
     * loop restart is the easy-to-miss one -- without it a respawned player stops seeing mob nameplates.
     */
    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        // A death inside a fight's world: he respawns at his return location (step F8b).
        fights.onPlayerRespawn(event);
        healthSystem.onRespawn(event.getPlayer());     // register at base, render, restart the loop: its first pass fills him to his max (H3)
        if (strength != null) strength.onArrival(event.getPlayer().getUniqueId());   // ST1: full at a respawn
        // The join note's mechanism, arriving through the other door: ServerPlayer.restoreFrom never
        // mentions ItemCooldowns, so respawning also drops the overlay while the item's deadline runs
        // on. Re-derived rather than remembered.
        QuiverSweep.reassert(event.getPlayer(), null,
                event.getPlayer().getInventory().getItemInMainHand(),
                weapons, adapters, Bukkit.getCurrentTick());
        nameplates.onViewerJoin(event.getPlayer());    // restart the per-viewer nameplate LOS loop
        statsBar.onRespawn(event.getPlayer());         // restart the action-bar loop, dead since the death screen
        // 2026-12-19 (Ben's bug, "players don't regenerate health at all"): the regeneration loop is NOT dead here. It
        // runs while he is online, and a death only makes it skip steps. This call ALWAYS cancels the loop he has and
        // starts a fresh one, so a respawn leaves exactly one loop whatever state the old handle was in.
        healthRegen.onRespawn(event.getPlayer());
        if (quiverRefill != null) quiverRefill.onRespawn(event.getPlayer());   // a fresh loop; his count is not touched
        // NOT a leak fix -- a CORRECTNESS one. onQuit does not run on death and onEntityRemove filters
        // players out, so without this a player who died mid-window respawns still holding it and the
        // next environmental hit inside WINDOW_TICKS is absorbed. Respawning into lava or a wall is
        // exactly when environmental damage arrives.
        damageWindow.forget(event.getPlayer().getUniqueId());
        // RESPAWN is a correctness fix, not a leak fix -- DamageWindow.forget's reason exactly: quit
        // handling does not run on death and entity-removal filters players out, so without this a
        // player who died mid-burn respawns still scorched, burning on the old applier's credit.
        adapters.scorch().forget(event.getPlayer().getUniqueId());
        WitherPotion.forgetAndStrip(adapters.wither(), event.getPlayer());   // the same fix, for wither and its potion
        // Same convergence as on join. onQuit does not run on death, and the cursor-at-death path
        // is unverified on 26.1 (GATE-nexus.md row 1), so a star lost to a death would otherwise
        // stay lost until the player's next reconnect rather than until their next respawn.
        //
        // NO WAIT HERE, AND THE ASYMMETRY WITH onJoin IS CORRECT RATHER THAN AN OVERSIGHT. The
        // profile is not reloaded on death (it persists), so by respawn it is already in memory and
        // lockedSlotOf answers synchronously. Its NO_LOCKED_SLOT fallback would only be reached by
        // someone respawning before their join load finished, where converge's own default is the
        // same answer whenSettled would have given.
        // No switched-off guard since S9 (2026-12-06): the Nexus is always on, as on join.
        NexusSlots.converge(event.getPlayer(), adapters.keys(),
                NexusSlots.lockedSlotOf(event.getPlayer(), profiles));
        // The stone second, for onJoin's reasons; the profile is already in memory, as above.
        convergeStone(event.getPlayer(), profiles.profile(event.getPlayer().getUniqueId()));
        // THE MIRROR (2026-11-22): after a death and respawn, drawn from the held weapon.
        io.github.butterflysmp.rpg.paper.nexus.NexusMirror.redraw(event.getPlayer(), adapters);
    }

    // --- Freeze's attack-suppression. Each handler is a thin gate: if the attacking mob is
    // frozen (its freeze immobilize task is live), cancel the attack. The suppression lifts
    // automatically when the freeze ends -- isFrozen goes false on expiry and on death -- so
    // there is no separate suppression state to clean up.

    /** Melee: a frozen mob deals no damage. The player can still damage IT (damager is the player). */
    @EventHandler
    public void onFrozenMeleeAttack(EntityDamageByEntityEvent event) {
        if (isFrozen(event.getDamager())) event.setCancelled(true);
    }

    /**
     * Capture the swing's CHARGE, before vanilla throws it away.
     *
     * <p>MEASURED, not assumed (2026-08-28 Step 0): vanilla calls {@code resetAttackStrengthTicker()}
     * before {@code hurt()}, so the same swing reads {@code getAttackCooldown() == 1.0000} here and a
     * near-zero value inside the damage event. Reading the charge there would scale every hit to its
     * floor, however well timed.
     *
     * <p>The post-reset value is always {@code 0.5 / period}, so it varies with the weapon and none
     * of these numbers is the constant: the boot measured {@code 0.0400} on a plain iron sword
     * (attack speed 1.6) and {@code 0.1000} bare-handed (4.0), while a weapon minted by this build
     * pins 2.0 and so reads {@code 0.0500}. Cited because the shape is what matters -- an order of
     * magnitude below the real charge, whatever the weapon.
     *
     * <p>Damage is NOT dealt here. This event fires for attacks vanilla will go on to refuse -- an
     * i-framed re-hit among them -- so it says a swing was ATTEMPTED, not that one landed. Landing is
     * the damage event's news, which is why the two are split and why this only stashes.
     *
     * <p>Scoped to mob victims: player victims are a PvP rules decision, deferred with the rider's.
     */
    /** F9e a: a down player's copy cannot be hit by anyone: the attack is refused before any damage logic. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onCopyAttacked(PrePlayerAttackEntityEvent event) {
        if (io.github.butterflysmp.rpg.paper.fight.FightCopies.isCopy(event.getAttacked())) event.setCancelled(true);
    }

    /**
     * BEN, 2026-12-19: <i>"Left click the summon with its summon weapon to despawn it. Nothing more."</i> His left click on
     * his own summon with the weapon that made it, in his main hand, dismisses it ({@code SummonService.dismiss}) and the
     * attack is CANCELLED here, at LOWEST: {@code Player.attack} returns at the cancelled event (READ, javap, 26.3), so no
     * damage event, hurt flash, knockback, sound or hit wear follows, and {@link #onPrePlayerAttack} (NORMAL,
     * ignoreCancelled) records no melee swing for it. The punch the same click sends next fires no {@code left_click}
     * ({@code WeaponLeftClickListener}, {@code takeDismissedSwing}). Every other attack is untouched.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSummonDismiss(PrePlayerAttackEntityEvent event) {
        if (summons.dismiss(event.getPlayer(), event.getAttacked())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrePlayerAttack(PrePlayerAttackEntityEvent event) {
        // THE ABILITY STONE DOES NOT HIT. Its left click is Active 1, cast from the swing
        // (onStoneSwing); the attack the same click raises is cancelled HERE, before any damage logic, so
        // there is no 0.01 token hit, no hurt flash and no i-frames on the target. First, and for any
        // victim -- a player included: the stone is not a weapon against anyone.
        if (StoneItems.isStone(event.getPlayer().getInventory().getItemInMainHand(), adapters.keys())) {
            event.setCancelled(true);
            return;
        }
        // A swing at a PART (an Ender Dragon's head, wing or tail; the dragon itself is not pickable) is a swing at the
        // dragon: the damage event that follows is raised on the dragon (EnderDragonPart.hurtServer -> parentMob.hurt),
        // so the swing is recorded against the dragon's id, or onPlayerMeleeAttack finds no swing and lands nothing.
        if (!(io.github.butterflysmp.rpg.paper.adapter.LiveTargets.body(event.getAttacked()) instanceof LivingEntity victim)
                || victim instanceof Player) return;
        meleeHits.record(event.getPlayer().getUniqueId(), victim.getUniqueId(),
                event.getPlayer().getAttackCooldown());
    }

    /**
     * Vanilla's SWEEP, now OWNED rather than cancelled: each swept mob takes a fraction of what the
     * primary target took on the same swing.
     *
     * <p>Same shape as the basic melee rider above -- vanilla selects, we deal the damage. A sweeping
     * sword raises a separate EntityDamageByEntityEvent per neighbouring mob, with the player as
     * damager and cause ENTITY_SWEEP_ATTACK, and vanilla has already decided the hard parts: that the
     * swing was at full charge, that the weapon is a sword, and which mobs are inside the sweep
     * hitbox. None of that is re-derived here. Riding those events is what keeps this from becoming
     * the 120-degree cone Stage 1 retired -- it is not our arc, our reach or our target selection.
     *
     * <p>THE NUMBER is {@code SWEEP_FRACTION x what the primary was hit for}, and taking a fraction
     * of the primary's FINAL figure is what makes sweep inherit the enchant percentage, the class
     * damage bonus and the charge by construction. There is no second multiplier chain here, so there
     * is nothing for the two to disagree about, and a buffed or well-timed swing sweeps harder for
     * free. It does NOT inherit the vanilla crit, because the crit lands on the tokened number and
     * contributes nothing to the custom one -- it will, unchanged, the day a crit multiplier reaches
     * the custom amount.
     *
     * <p>PRE-mitigation, and forced rather than chosen: {@code applyDamage} is deferred onto the
     * victim's entity scheduler and lands NEXT tick, while vanilla raises every sweep event inside the
     * same synchronous {@code Player#attack} as the primary. The primary's post-mitigation figure
     * therefore does not exist yet when we are asked. Each swept mob mitigates its own Defense once,
     * which is also the reading that avoids double-counting armor.
     *
     * <p>FAILS CLOSED at every gate. No declared sweep on the held weapon, or no stashed primary
     * damage, means the event is cancelled exactly as it was before this pass. That one absence
     * covers a windowed-out primary, an untagged or weaponless hit, and a broken weapon -- a broken
     * weapon's swing is cancelled before it can claim anything, so it stashes nothing and sweeps
     * nothing, with no separate gate needed here.
     *
     * <p><b>THE GATES RUN BEFORE THE TOKEN, deliberately unlike the primary rider.</b> That handler
     * tokens unconditionally, so a refused click still flashes the mob -- an accepted cosmetic, with
     * the fix recorded in NEXT.md as a decision to take later. This takes it: a bystander that will
     * not be swept is neither flashed nor given i-frames. That ordering is the whole reason the old
     * cancel-outright existed (a tokened sweep would set a bystander's i-frames and block the next
     * real hit on it for ten ticks), and it is now bought rather than argued away -- a mob is tokened
     * only when it is actually being damaged.
     *
     * <p>TOKENED, not cancelled, once a sweep does land: the token is what keeps vanilla's flash,
     * hurt sound, i-frames AND its little sweep shove. Cancelling would suppress the push the same
     * way it does for a broken weapon. The can't-kill floor is replicated from the primary rider for
     * the same reason it exists there -- death is the custom-HP path's business.
     *
     * <p>DAMAGE ONLY. A swept mob takes a number and nothing else the payload does: no statuses, no
     * visuals, no durability wear. Going through applyDamage directly rather than re-running the
     * weapon's on_hit is what makes that structural -- {@code CastExecutor}'s melee arm already warns
     * that billing a use per body is the bug to avoid.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerSweepAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK) return;
        // NOT a bare return: this handler cancelled EVERY player-damager sweep before sweep was
        // owned, and a victim we will not sweep must keep that cancel rather than have vanilla's
        // sweep damage leak through. A player victim is the live case -- PvP is a deferred rules
        // decision, exactly as the primary rider defers it -- and letting a sweep land on one would
        // be PvP arriving by accident, through the one path nobody would think to look at.
        if (!(event.getEntity() instanceof LivingEntity swept) || swept instanceof Player) {
            event.setCancelled(true);
            return;
        }
        if (refusedForPlayer(swept, event)) return;                      // 2b: never a summon (the one table)

        // What this weapon declares, and what the swing actually dealt. Either being absent means
        // this stays exactly the cancel it was before sweep was owned.
        double fraction = WeaponItems.heldWeaponId(attacker, adapters.keys())
                .flatMap(weapons::find)
                .map(WeaponDefinition::sweep)
                .orElse(SweepShare.NONE);
        var primary = meleeHits.primaryHitThisTick(attacker.getUniqueId());
        if (!SweepShare.sweeps(fraction) || primary.isEmpty()) {
            event.setCancelled(true);
            return;
        }

        // The SWEEPER'S OWN window on the swept mob (W2, 2026-12-11: per attacker and victim), so a mob he
        // already hit this window is not swept on top of it -- the same once-per-10-ticks cadence his primary
        // gets. Another player's claim on this mob does not refuse his sweep.
        //
        // It is NOT what releases this mob's shove, and the boot is what settled that: the sweep
        // knockback arrives with cause SWEEP_ATTACK, which onCombatKnockback returns on before it
        // ever consults the window. The claim still lands first -- all 9 sweep knockback events read
        // landedThisTick=true -- but that is evidence of ORDERING, not the gate doing work. Saying
        // otherwise would credit our code with vanilla's, which this file has had to correct once.
        if (!meleeHits.claimWindow(attacker.getUniqueId(), swept.getUniqueId())) {
            event.setCancelled(true);
            return;
        }

        event.setDamage(TOKEN_DAMAGE);                                   // flash + i-frames + shove
        floorSoTokenCannotKill(swept);
        MeleeFlash.showInsideVanillaWindow(swept);   // W4: a claimed sweep inside vanilla's window still shows

        // The FOUR-arg applyDamage, so the swept mob keeps a NORMAL white number even when the
        // primary critted, and now carries the primary's ELEMENT so a fire sweep is fire damage on
        // every mob it caught. Its DAMAGE still inherits the crit in full -- the stashed figure is
        // already multiplied -- so a crit swing sweeps for half of the doubled number.
        //
        // CRIT AND ELEMENT TRANSFER DIFFERENTLY, AND THE PRECEDENT DOES NOT CARRY FROM ONE TO THE
        // OTHER. A crit is a PER-HIT ROLL the bystander did not receive, so colouring every
        // bystander yellow would claim each of them crit independently -- hence the white numbers
        // and no crit particles here. An element is a PER-WEAPON IDENTITY every target of the swing
        // genuinely did receive, so drawing them unmarked would assert something false the other
        // way. Opposite transfer properties; the white-for-sweep decision is untouched.
        //
        // THE ELEMENT COMES FROM THE STASH, NOT FROM THE HELD WEAPON. Reading
        // WeaponDefinition.element() here would be a SECOND derivation of a fact the seam already
        // reports, and the two CAN disagree: the old dev weapon ability_stone (since deleted) declared
        // element: kinetic at the weapon level while its nested damage effect declared fire.
        BukkitCombatant.of(swept, adapters).handle().applyDamage(
                SweepShare.of(primary.get().damage(), fraction), attacker.getUniqueId(),
                CritState.NORMAL, DefenseRule.APPLIES, primary.get().element(),
                // ACCRUES, AND IT IS A REAL DECISION RATHER THAN A DEFAULT. INERT is the reflexive
                // choice here -- "a derived hit, half the primary's damage, not a real one" -- and it
                // would be wrong: a0eee2b exists so a fire sweep burns what it caught, and
                // emberblade's (deleted 2026-11) flavour was rewritten for it.
                //
                // NO GATE ROW CAN SEE THIS. The share is half the primary, so a bystander takes 3,
                // buys one stack, and on a 20-HP mob its burn reads 1 -- indistinguishable from
                // anything else lighting it. The unit row is the only witness, which is why it
                // exists: SweepShareTest's sibling in RpgListeners has no fixture, so the assertion
                // lives where the decision is readable instead.
                HitAccrual.weapon());
    }

    /**
     * Ride a player's melee hit on a mob: vanilla picks the victim and keeps the cosmetics, we own
     * the mechanics. This is the basic melee attack now -- the arm-swing packet no longer fires it.
     *
     * <p>Vanilla's crosshair attack decides WHO was hit, with its own reach, its own aim and its own
     * occlusion test, so a mob 60 degrees off the crosshair can no longer take a swing meant for
     * something else. We token the vanilla damage -- non-zero so the mob still flashes and takes
     * i-frames, small enough that it cannot double the custom number -- then land the weapon's
     * on_hit payload through the same EffectApplier every ability uses.
     *
     * <p>Runs at HIGH with ignoreCancelled: {@link #onFrozenMeleeAttack} cancels a frozen damager's
     * hit at NORMAL, and same-priority order is undefined. It matters more than it used to -- this
     * handler now DEALS DAMAGE, so a frozen player's suppressed swing must not still land one.
     *
     * <p>ENTITY_ATTACK only, and that gate -- not handler ordering -- is what keeps sweep out.
     * {@link #onPlayerSweepAttack} sits at the SAME priority, so which of the two runs first is
     * undefined; if the canceller lost the coin toss, ignoreCancelled would not save us. The cause
     * check makes the order irrelevant, which is why the cancel there is for the bystander's
     * i-frames rather than for this handler's benefit. Every other cause with a player damager (a
     * thrown potion, a fired arrow's shooter) is not a melee swing and is not ours here either.
     *
     * <p>The charge arrives from the pre-attack stash and FAILS CLOSED: no matching swing means no
     * custom damage, rather than a guessed full-power hit. The window claim is the anti-spam guard,
     * and {@link MeleeHits} documents at length why it keys on our own hit history rather than on
     * vanilla's noDamageTicks -- the short version is that a burning mob's fire ticks drive that
     * counter too, and would have made melee stutter against exactly the mobs our fire content
     * creates.
     *
     * <p>Token-can't-kill is unchanged: death is the custom-HP path's business (MobDeathSystem via
     * setHealth(0)), so the 0.01 token must never drop a tracked mob to zero on its own.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerMeleeAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;    // player-initiated
        if (!(event.getEntity() instanceof LivingEntity victim)) return;
        // AMENDMENT 1's A2b (2026-12-22): a landed melee hit on ANOTHER PLAYER ends his Levitate as any landed hit does
        // (Decoys.endsOnHit), told BEFORE this rider stops for a player victim. The Blink's line below is unchanged and, as
        // before, never reached for a player victim.
        if (victim instanceof Player) {                                  // player->mob only
            if (event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) stoneCaster.decoys().onHitLanded(attacker);
            return;
        }
        if (refusedForPlayer(victim, event)) return;                     // 2b: never a summon (the one table)
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;

        // A BROKEN weapon is inert, and cancelling is what makes it look inert: no damage, and no
        // flash, sound, knockback or i-frames either. A weapon that deals nothing must not stagger
        // anything. Scoped by weapon_id, so an untagged vanilla sword is untouched.
        if (WeaponDurability.isHeldWeaponBroken(attacker, adapters.keys())) {
            event.setCancelled(true);
            return;
        }
        // THE BLINK'S K5 (2026-11-26): his melee hit LANDED on an entity (a vanilla ENTITY_ATTACK, not cancelled, not a
        // summon's or a broken weapon's), whatever he holds. A swing that hits nothing raises no event and ends nothing.
        adapters.attacks().attacked(attacker, io.github.butterflysmp.rpg.core.accessory.Blinks.EndReason.MELEE);
        // LEVITATE'S O8: the same landed hit ends his decoy, unless he made it with a Summoner weapon. A bare punch ends it.
        stoneCaster.decoys().onHitLanded(attacker);
        // P-2 (ruled 2026-11-25): the 4c stand-down for a summon weapon's left click is REMOVED. It was unreachable
        // (PLAN-summoner 11, R4: the whistle's attack value reads 0.000, so vanilla raises no damage event), and the
        // one combination that could reach it -- a direct_summon left click with an attack_damage -- is refused at
        // load by WeaponDefinition.

        // C1 (the seat's RULING 2, 2026-12-14): THE ONE READ of vanilla's amount, and the only exception to this rider's
        // rule that it never reads it. SpearHits.chargeAmount reads it ONLY for a spear's CHARGE on a body that is not
        // multi-part, and hands NaN otherwise; a jab and every sword's swing never reach the read. It must come BEFORE the
        // token below replaces the amount. It feeds only the charge's speed recovery, never a figure. FightDragonSourceTest.
        io.github.butterflysmp.rpg.core.combat.SpearCharge.Kind spearKind =
                io.github.butterflysmp.rpg.paper.weapon.SpearHits.kind(attacker);
        boolean multiPart = io.github.butterflysmp.rpg.paper.weapon.SpearHits.multiPart(victim);
        double chargeAmount = io.github.butterflysmp.rpg.paper.weapon.SpearHits.chargeAmount(event, spearKind, multiPart);

        event.setDamage(TOKEN_DAMAGE);                                   // flash + i-frames, no double
        floorSoTokenCannotKill(victim);

        // Fail closed on a missing swing, and claim HIS window on this victim before dealing anything (W1 and W2,
        // 2026-12-11: per attacker and victim; another player's claim never refuses his). Both are mutations, so
        // neither may be asked twice for one hit. The crit and the jump attack are reached only past a true claim.
        var swing = meleeHits.consume(attacker.getUniqueId(), victim.getUniqueId());
        if (swing.isEmpty()) return;
        if (!meleeHits.claimWindow(attacker.getUniqueId(), victim.getUniqueId())) return;
        // W4: a claimed hit inside vanilla's own window (a second player's, inside the first's) gets no flash from
        // vanilla, so it plays one here, once. No push is added: that is open for Ben.
        MeleeFlash.showInsideVanillaWindow(victim);

        // THE PUNCH (Ben, 2026-12-12: "Yes punching should do 5"; the seat's P1 to P6). No weapon of ours in the main
        // hand: core's Punch decides from the hand alone, and the authored amount (content/world_damage.yml) reaches the
        // seam UNTOUCHED, so no level, class, crit, Strength, enchant, score or charge reaches it. Past the claim above,
        // so one punch per (attacker, victim) window; a player victim and a summon returned at the top. Nothing stashed:
        // a punch sweeps nothing. A weapon of ours falls through to landVanillaMelee exactly as before 2026-12-12.
        // PunchWiringSignatureTest holds these lines.
        java.util.OptionalDouble punch = io.github.butterflysmp.rpg.core.combat.Punch.damage(io.github.butterflysmp.rpg.paper.weapon.PunchHits.held(attacker.getInventory().getItemInMainHand(), adapters.keys(), weapons), punchDamage);
        if (punch.isPresent()) {
            io.github.butterflysmp.rpg.paper.weapon.PunchHits.land(BukkitCombatant.of(victim, adapters), attacker.getUniqueId(), punch.getAsDouble());
            if (adapters.mobTrace().getAsBoolean()) {
                adapters.log().info(io.github.butterflysmp.rpg.core.combat.Punch.traced(attacker.getUniqueId(),
                        victim.getUniqueId(), punch.getAsDouble()).line(victim.getType().key().value()));
            }
            return;
        }

        // T1 (2026-12-14): a spear never raises the arm swing a sword's Strength stamp rides (SP3), so its LANDED hit, jab or
        // charge, stamps through the same StrengthStamps.onSwing. Asked only of a main hand that stabs: a sword's stamp is
        // untouched.
        boolean stabs = io.github.butterflysmp.rpg.paper.weapon.SpearHits.stabs(attacker.getInventory().getItemInMainHand());
        io.github.butterflysmp.rpg.paper.weapon.StrengthStamps stamps = strength;
        // A SPEAR'S CHARGE (the seat's K1 to K5 and C1 to C8, 2026-12-14; BEN: "3. On scaled by speed"), told from a jab by
        // vanilla's own test (SpearHits.kind, K4). It lands the spear's FULL-BAR jab times core's factor (the closing speed
        // recovered from the amount read above, over the reference, capped; 1.0 on a multi-part body), through the SAME seam
        // as a jab, so our crit applies and the spear wears (C4, C5). Past the window claim above (K6). Its contact stamps
        // Strength, landed or not (C8, T1 as built). No authored rule (refused or absent) or no kinetic weapon in hand: it
        // deals nothing of ours, as before 2026-12-14.
        if (spearKind == io.github.butterflysmp.rpg.core.combat.SpearCharge.Kind.CHARGE) {
            if (stabs && stamps != null) stamps.onSwing(attacker);
            var priced = spearCharge.flatMap(rule -> io.github.butterflysmp.rpg.paper.weapon.SpearHits.price(
                    attacker, multiPart, chargeAmount, rule));
            if (priced.isEmpty()) return;
            WeaponFire.landSpearCharge(attacker, victim, priced.get().factor(), strength, weapons, adapters, cooldowns,
                    () -> hitWear.open(attacker.getUniqueId()))
                    .ifPresent(hit -> meleeHits.recordPrimaryHit(attacker.getUniqueId(), hit.amount(), hit.element()));
            if (adapters.mobTrace().getAsBoolean()) {
                adapters.log().info(io.github.butterflysmp.rpg.core.combat.SpearCharge.chargeLine(attacker.getUniqueId(),
                        victim.getUniqueId(), WeaponItems.heldWeaponId(attacker, adapters.keys()).orElse("?"),
                        priced.get()));
            }
            return;
        }

        // STASH WHAT IT DEALT, for the sweep rider. The number is observed through EffectApplier's
        // damage seam, not recomputed, so sweep cannot drift from the hit it is a fraction of; and it
        // is absent whenever nothing was dealt, which is what makes sweep fail closed.
        // JA2 (2026-12-08): VANILLA'S OWN critical verdict on this swing (READ: the event's isCritical() is
        // DamageSource.isCritical(), set by Player.attack). Its x1.5 landed on the vanilla damage, which the token above
        // has already replaced: it reaches nothing of ours (JA4). A critical hit may cast the jump attack instead.
        WeaponFire.landVanillaMelee(attacker, victim, swing.get().charge(), event.isCritical(), strength,
                weapons, adapters, cooldowns, () -> hitWear.open(attacker.getUniqueId()))
                .ifPresent(hit -> {
                    meleeHits.recordPrimaryHit(attacker.getUniqueId(), hit.amount(), hit.element());
                    if (stabs && stamps != null) stamps.onSwing(attacker);
                });
    }

    /**
     * Pass 2 -- ride a MOB's melee hit on a PLAYER: keep vanilla's cosmetics (red flash, hurt sound,
     * i-frames), own the mechanics. Token the vanilla damage so the player's vanilla hearts barely
     * move and the token can't kill (death is deferred), then drain the player's CUSTOM HP via
     * applyDamage -- the heart bar follows. i-frames are PRESERVED: we ride only what vanilla fires
     * and touch noDamageTicks nowhere. CORRECTED 2026-12-22 (AMENDMENT 4's E4, from Levitate's D1): this said "a player
     * is hit at most once per ~0.5s window regardless of swarm size". He is not: the 0.01 token becomes vanilla's
     * lastHurt, so every later swing inside the window is larger, gets through, and is priced here in full; a swarm's
     * hits all land ({@code DamageWindow}'s javadoc: "onMobMeleeAttack consults no window at all").
     *
     * Runs at HIGH, not NORMAL: {@link #onFrozenMeleeAttack} cancels a frozen mob's hit at NORMAL, and
     * same-priority order is undefined -- HIGH runs strictly after, so ignoreCancelled then skips a
     * frozen attacker's suppressed hit.
     *
     * Amount = the mob's custom ATTACK_DAMAGE stat, NOT event.getDamage(): the vanilla bridge is retired.
     * We seed the mob's stat from its vanilla attack-damage attribute (seedCombatStats, opt-out-agnostic
     * so a nameplate-less mob still hits) and read it back -- the mob analog of bootstrapping mob HP from
     * vanilla MAX_HEALTH, and reading it from the store the way player melee does. Same number initially
     * (the path reads the store, proven; magnitude can now be scaled past vanilla, the attack-side >1024
     * mirror). We still token the vanilla damage for cosmetics only.
     *
     * No new token-can't-kill floor here (unlike the mob victim above): the player heart bar already
     * floors vanilla health at ~half a heart, which is >> the 0.01 token, so it cannot kill.
     * Knockback stays vanilla: onCombatKnockback skips players, and mobs have no declared KB spec.
     * No damage popup: the dealer is a mob (dealerIsPlayer resolves false in applyDamage).
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobMeleeAttack(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;          // mob->player only
        if (!(event.getDamager() instanceof LivingEntity attacker)) return; // a living melee attacker
        if (attacker instanceof Player) return;                             // player->player is a later rules decision

        // THE CAUSE GATE, ADDED WITH VanillaDamagePolicy, AND ITS ABSENCE WAS LOAD-BEARING.
        //
        // Both sibling riders have always gated on cause -- onPlayerMeleeAttack on ENTITY_ATTACK
        // (":ENTITY_ATTACK only, and that gate -- not handler ordering -- is what keeps sweep out"),
        // onPlayerSweepAttack on ENTITY_SWEEP_ATTACK. THIS ONE DID NOT, and filtered on entity types
        // alone. So it claimed EVERY EntityDamageByEntityEvent with a player victim and a living
        // non-player damager -- a creeper's ENTITY_EXPLOSION and a warden's SONIC_BOOM among them --
        // and priced each of them as the damager's melee ATTACK_DAMAGE stat.
        //
        // Those causes now belong to VanillaDamagePolicy, which prices them from the event's OWN
        // getDamage() instead. That is the point of the gate rather than a side effect of it: while
        // this handler claimed causes by entity shape, the boundary was not a function of DamageCause,
        // so forCause could not be total, its exhaustive switch could not be meaningful, and it could
        // not be unit-tested without a server. One handler's missing gate was the whole obstacle.
        //
        // What the gate withdraws from those causes, and where each thing went:
        //   - seedCombatStats: NOWHERE NEEDED. onEntityAdd (EntityAddToWorldEvent -- "spawn OR
        //     chunk-load, both funnel here") already seeds every living non-player at world-add, so
        //     the call below was belt-and-braces for the melee path, never the sole route to tracking.
        //   - the shield block AND its durability wear: CARRIED, deliberately, into
        //     onEnvironmentalDamage. Vanilla lets you block a creeper blast; dropping that would be a
        //     gameplay regression, not a repricing, and it is the one that would have shipped unseen.
        //   - the thorns reflect: DELIBERATELY WITHDRAWN. See onEnvironmentalDamage for why.
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;

        // MUST stay first, and not only for the nameplate. bootstrapIfAbsent is what makes the mob
        // TRACKED, and CombatantStats.damage is a silent no-op on an untracked combatant -- so this
        // line is the precondition for the thorns at the bottom as much as for the stat read below.
        // Move or gate it and the reflect vanishes with no error anywhere.
        nameplates.seedCombatStats(attacker);         // idempotent, opt-out-agnostic: seed HP + attack from vanilla

        // THE PRE-MITIGATION BLOW: the attacker's raw stat, before the block AND before the victim's
        // armor (which lands a thread-hop later inside CombatantStats.damage). Thorns reflects a
        // fraction of THIS, so a heavily armored player reflects more than the hit did to them.
        // final, and never reassigned -- ShieldExchange derives both numbers from it below, so no
        // reduced local exists here that could be passed to the reflect by mistake.
        // F9b, section 4: a FIGHT'S DRAGON prices its bite or wing from content (scaled by gear score as any mob's
        // seed is); every other mob reads its seeded stat as before. The dragon's seed is 0: it has no ATTACK_DAMAGE.
        io.github.butterflysmp.rpg.paper.fight.FightInstance.Contact dragonBlow =
                fights.dragonMelee(attacker, victim, event.getDamage());
        // F9b fix A: a contact hit inside the window lands NOTHING: not priced, and vanilla's event cancelled, so no
        // vanilla damage either. The wing's push is not part of the event and stays (READ: knockBack pushes first).
        if (dragonBlow.ours() && !dragonBlow.lands()) {
            event.setCancelled(true);
            return;
        }
        final double preMitigation = dragonBlow.ours() ? dragonBlow.amount()
                : adapters.stats().attackValue(attacker.getUniqueId());
        if (nameplates.tracing()) {
            // G8's witness: the seeded attack over the vanilla attribute it was scaled from (M16).
            var attackAttr = attacker.getAttribute(Attribute.ATTACK_DAMAGE);
            MobDamagePricing.MobFacts facts = nameplates.factsOf(attacker);
            double attribute = attackAttr == null ? 0.0 : attackAttr.getValue();
            MobDamagePricing.resolve(facts, facts, false).ifPresent(source -> traceMobHit(
                    event.getCause().name(), attacker, attacker, attribute, attribute, source, preMitigation, victim));
        }

        // THE BLOCK, and it must be resolved BEFORE the token below. EntityDamageEvent.setDamage
        // re-derives every modifier by scaling it against the new base, so reading the BLOCKING
        // modifier after tokening reports the token's share of the block rather than the block.
        // Vanilla decides WHETHER this was a block -- raised, frontal, in-arc; the shield decides
        // what it is worth. See ShieldBlock for why isBlocking() is not the signal.
        ShieldBlock.Outcome block = ShieldBlock.resolve(
                victim, event, adapters.keys(), shields, adapters.enchants());
        // BOTH numbers, from the ONE raw blow. The choice of which value each is derived from is the
        // slice's load-bearing decision and lives in core where a unit test can reach it -- see
        // ShieldExchange, which exists precisely because this method cannot be unit-tested.
        ShieldExchange exchange = ShieldExchange.of(
                preMitigation, block.blocked(), block.effectiveDr(), block.reflectPercent());

        if (block.blocked()) {
            // Wear is charged HERE and vanilla's own is cancelled in onShieldItemDamage, because
            // our Unbreaking is custom and vanilla would never consult it. AFTER the resolve, so
            // the block that breaks the shield still mitigates in full and only the next one does
            // nothing.
            ShieldDurability.applyWearOnBlock(victim, block.slot(), adapters.keys(), cooldowns);
        }

        event.setDamage(TOKEN_DAMAGE);                // ride: keep flash/sound/i-frames, no double, can't kill
        if (dragonBlow.ours()) {
            // F9b fix B: a fight dragon's hit lands only if he still takes part in that fight WHEN IT IS APPLIED; the
            // first boot's RA3 died at home of two bites priced in the fight and applied after his return.
            UUID dragonId = attacker.getUniqueId();
            double applied = exchange.applied();
            BukkitCombatant.of(victim, adapters).handle().applyDamageIf(
                    () -> fights.dragonVictimInside(dragonId, victim),
                    () -> fights.dragonHitRefused(dragonId, victim, "dragon-contact", applied),
                    applied, dragonId, io.github.butterflysmp.rpg.core.combat.CritState.NORMAL,
                    io.github.butterflysmp.rpg.core.combat.DefenseRule.APPLIES);
        } else {
            BukkitCombatant.of(victim, adapters).handle()
                    .applyDamage(exchange.applied(), attacker.getUniqueId());
        }

        // THE THORNS, and it is LAST for a reason that is NOT tick ordering.
        //
        // Both applyDamage calls defer to their entity's next tick, so "the victim's damage lands
        // first" holds on Paper by FIFO accident and is meaningless on Folia, where the two may be
        // in different regions. Nothing observable depends on the order: the amount was computed
        // synchronously above and there is no shared mutable state.
        //
        // What IS ordering-sensitive is the throw. BukkitCombatant.of runs INLINE and its first act
        // is Regions.requireOwned, which throws for an entity this thread does not own. Placed above
        // the two lines before it, that throw would skip setDamage -- so VANILLA'S FULL DAMAGE would
        // land on the player -- and skip the custom hit as well. Placed here, a throw costs the
        // thorns and nothing else. Fail toward doing less, the same instinct as a dangling
        // shield_id resolving to Outcome.NONE.
        //
        // The two-arg applyDamage, matching the sweep rider: a reflect is computed directly and never
        // passes through the crit multiplier, so it CANNOT crit, and the white number says so
        // honestly. Colour means crit in this game and nothing else.
        //
        // reflects() also skips of()'s wasted snapshot -- a ThreadLocalRandom draw and five stat
        // lookups the reflect discards -- on every ordinary blocked hit.
        if (Thorns.reflects(exchange.reflected())) {
            BukkitCombatant.of(attacker, adapters).handle()
                    .applyDamage(exchange.reflected(), victim.getUniqueId());
        }
    }

    /**
     * F9b, section 4: THE PERCHED BREATH of a fight's dragon. READ, the pinned server jar: the sitting dragon's cloud
     * carries Instant Damage, and {@code CraftEventFactory.handleEntityDamageEvent} names any hit with a damager and no
     * specially mapped type {@code ENTITY_ATTACK}, the damager being the CLOUD (that its type is indirect magic, which is
     * not one of the mapped ones, is INFERRED; the gate reads the cause). So
     * {@link #onMobMeleeAttack} never took it (the damager is not living) and {@code VanillaDamagePolicy} passes
     * {@code ENTITY_ATTACK}: before this, vanilla's own number landed and our store took nothing.
     *
     * <p>Ridden as a mob's melee is: vanilla's damage tokened (flash, sound, i-frames), and the fight's price dealt
     * through armour, blamed on the dragon. Any other cloud (a lingering potion, another dragon's) is left alone.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFightDragonBreath(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!(event.getDamager() instanceof org.bukkit.entity.AreaEffectCloud cloud)) return;
        java.util.OptionalDouble hit = fights.dragonBreath(cloud, victim, event.getDamage());
        if (hit.isEmpty()) return;
        UUID dragonId = ((org.bukkit.entity.Entity) cloud.getSource()).getUniqueId();
        // F9b fix F (Ben: "remove the knock back from it"): the breath's vanilla hit is CANCELLED, not tokened. READ,
        // LivingEntity.hurtServer: the knockback is applied only after actuallyHurt succeeds, and a cancelled event makes
        // it fail, so no push. Our hit still lands, with the store's own hurt flash (BukkitCombatant). The bite's and
        // the wing's pushes are untouched.
        event.setCancelled(true);
        double each = hit.getAsDouble();
        BukkitCombatant.of(victim, adapters).handle().applyDamageIf(
                () -> fights.dragonVictimInside(dragonId, victim),
                () -> fights.dragonHitRefused(dragonId, victim, "breath", each),
                each, dragonId, io.github.butterflysmp.rpg.core.combat.CritState.NORMAL,
                io.github.butterflysmp.rpg.core.combat.DefenseRule.APPLIES);
    }

    /**
     * F9b fix D: a breath cloud's application, handed to the fights (each logs only its own dragon's). Update 7
     * (2026-12-21; Ben: "Players only"): a fight dragon's cloud now has every non-player taken out of the list here, so
     * the priority moved from MONITOR, which must not change an event, to HIGH. READ, javap, the 26.3 server jar:
     * {@code AreaEffectCloud.serverTick} applies the effect to {@code event.getAffectedEntities()} AFTER the call, and
     * {@code AreaEffectCloudApplyEvent} hands back the very ArrayList the cloud built, so a removal here stops the effect.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onFightBreathApply(org.bukkit.event.entity.AreaEffectCloudApplyEvent event) {
        fights.onCloudApply(event.getEntity(), event.getAffectedEntities());
    }

    /**
     * F9c, section 3 d: OUR CRYSTALS SET NO FIRE IN A FIGHT WORLD. READ, the pinned server jar: {@code EndCrystal.tick}
     * sets fire on its own block whenever its level has a dragon fight object, which an END world has even with that
     * fight inert, and it asks {@code CraftEventFactory.callBlockIgniteEvent} first, with the crystal as the igniting
     * entity. Cancelled for every crystal in a fight world (every crystal there is the fight's); logged once each.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onFightCrystalFire(org.bukkit.event.block.BlockIgniteEvent event) {
        if (!(event.getIgnitingEntity() instanceof org.bukkit.entity.EnderCrystal crystal)) return;
        if (!io.github.butterflysmp.rpg.paper.fight.FightWorlds.isFightWorld(event.getBlock().getWorld())) return;
        event.setCancelled(true);
        fights.noteCrystalFire(crystal.getUniqueId(), event.getBlock());
    }

    /**
     * F9b, section 7: a fight's dragon does not hurt that fight's own Mage in vanilla ({@code
     * FightInstance.refusesDragonOnMage} says why his death message credited the dragon). Earliest, so nothing prices it.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onFightDragonHitsItsMage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof org.bukkit.entity.EnderDragon
                && fights.refusesDragonOnMage(event.getDamager(), event.getEntity())) {
            event.setCancelled(true);
        }
    }

    /**
     * P2 on 26.3 (Ben's (B)): A WON FIGHT'S DRAGON DEALS NO HIT. Its wing and head hits ({@code hurtServer(mobAttack)})
     * and its breath cloud's raise this event; cancelled at LOWEST, before any health moves and before our pricing
     * (HIGH, {@code ignoreCancelled}) sees it. {@code FightInstance.refusesWonDragon} logs the line.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onWonDragonDeals(EntityDamageByEntityEvent event) {
        if (fights.refusesWonDragon(io.github.butterflysmp.rpg.core.fight.WonDragon.Kind.DEAL, event.getDamager(),
                event.getEntity(), event.getDamage())) {
            event.setCancelled(true);
        }
    }

    /**
     * P2 on 26.3 (Ben's (B)): A WON FIGHT'S DRAGON PUSHES NOBODY. Its wing's push is {@code Entity.push(…, dragon)},
     * which raises this event and moves nobody when it is cancelled (READ, javap, the 26.3 server jar).
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onWonDragonPushes(io.papermc.paper.event.entity.EntityPushedByEntityAttackEvent event) {
        if (fights.refusesWonDragon(io.github.butterflysmp.rpg.core.fight.WonDragon.Kind.PUSH, event.getPushedBy(),
                event.getEntity(), event.getKnockback().length())) {
            event.setCancelled(true);
        }
    }

    /**
     * EVERY OTHER WAY THE WORLD CAN HURT A TRACKED COMBATANT -- the damage half of the boundary
     * {@link VanillaHealPolicy} states and only half enforces.
     *
     * <p>Fall, drowning, lava, fire, suffocation, cactus, starvation, explosions: before this, all of
     * them moved the VANILLA bar and nothing else. {@code HeartBarRenderer} rewrites that bar from the
     * custom numbers on the next {@code HealthChange} or reconcile tick, so the damage was visible for
     * a fraction of a second and then silently reverted -- which reads to a player as a bug, because
     * it is one. Observed in game as "the health bar changes but the Health number stays at 100".
     *
     * <p><b>Both players AND mobs, and the differing gate is deliberate.</b> {@link #onRegainHealth}
     * gates on "is this a tracked PLAYER" because no vanilla heal was rewriting a mob's health. This
     * gates on "is this combatant TRACKED": mobs read their nameplates from the same store, so mob
     * fall damage was broken the same way. Not a copy-paste slip.
     *
     * <p><b>An untracked combatant is PASSED, and that does not violate the grouping rule.</b> For an
     * untracked combatant vanilla health IS the only truth there is, so leaving the event alone moves
     * the only truth it has. Rerouting would be the bug: {@code CombatantStats.damage} is a silent
     * no-op on an untracked id, so the token would land and the real damage would vanish.
     *
     * <p><b>Registered on the SUPERCLASS.</b> {@code EntityDamageByEntityEvent} declares no
     * {@code HandlerList} of its own, so this receives those too -- which is exactly why the PASS arms
     * for {@code ENTITY_ATTACK} and {@code ENTITY_SWEEP_ATTACK} are load-bearing rather than tidy. The
     * three riders sit at HIGH alongside this one and their relative order is undefined; as with
     * {@link #onPlayerMeleeAttack}, THE CAUSE GATE AND NOT HANDLER ORDERING is what keeps the four
     * disjoint. Reroute a melee cause and every swing lands twice, whichever runs first.
     *
     * <p><b>getDamage(), never getFinalDamage(), and the two are indistinguishable in a green
     * build.</b> {@code getDamage()} is {@code getDamage(BASE)} -- the raw amount before vanilla's
     * armour, resistance and enchantment cuts. We take it raw because {@code CombatantStats.damage}
     * applies our OWN {@code Defense.applyDefense} a thread-hop later. Taking the final amount would
     * mitigate twice, and worse than twice: {@code ArmorBarOverride} has rewritten the player's
     * vanilla ARMOR attribute to MEAN our damage reduction, so vanilla's cut is already this project's
     * own curve wearing vanilla's formula. Same call the mob->player rider makes, for the same reason.
     *
     * <p><b>The shield is resolved here, carried over from the rider that used to see explosions.</b>
     * {@code ShieldBlock.resolve} takes an {@code EntityDamageEvent}, not the ByEntity subclass, and
     * self-gates on {@code isApplicable(BLOCKING)} -- so calling it for every cause is correct with no
     * per-cause branch: a fall has no BLOCKING modifier and resolves to {@code Outcome.NONE}. It must
     * run BEFORE the token, because {@code setDamage} re-derives every modifier against the new base.
     *
     * <p><b>The thorns reflect is NOT carried over, deliberately.</b> Ours is contact reflection off a
     * blocked melee blow; the creeper whose blast is being blocked has already died in the same tick,
     * so the reflect would be a computation with no target. {@code exchange.applied()} is used and
     * {@code exchange.reflected()} is dropped on purpose -- not overlooked. (Vanilla's own THORNS is a
     * separate matter: it is an ARMOUR enchantment raising its own THORNS event, which this handler
     * reroutes like any other. Ours is a SHIELD enchant reflected through {@code applyDamage}, which
     * raises no event. Two sources, not one mechanism applied twice.)
     *
     * <p><b>No MELEE window claim.</b> {@link MeleeHits}' window is melee's anti-spam guard, keyed on our own
     * hit history. <i>Corrected 2026-12-19:</i> this paragraph went on to say that environmental cadence is
     * vanilla's and that tokening preserves it, "lava keeps damaging every ten ticks because vanilla's i-frames
     * survive the ride". That was disproved by GATE-vanilla-damage's D3 (2026-09-06): the token poisons vanilla's
     * ratchet, and the cadence is OURS, through {@link DamageWindow}'s claim below. And since Ben's bug of
     * 2026-12-19 ("Bug, when a player is in lava, the lava sound plays every tick") a WORLD HAZARD's tick with an amount
     * that the window absorbs is CANCELLED, not tokened ({@code RerouteTick}); an absorbed event with no amount, or one
     * an entity dealt, keeps its token and floor (amendment 1, Z1, after the first-pass review of 2026-12-19), and every
     * exit where damage lands still tokens.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEnvironmentalDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        // A STAMPED VANILLA SHOT is onVanillaShotHit's, never also REROUTEd here (ruling 10, 2026-11-22). Same predicate.
        if (vanillaShots.stamped(event).isPresent()) return;
        UUID id = target.getUniqueId();

        // RULING 31 (PLAN-build-system.md section 7.6): the landing right after a leap deals no fall damage. FIRST,
        // before the tracked gate and the scorch arm, and CANCELLED rather than tokened: the ruling is "no fall
        // damage", and a token still plays the hurt flash and sound. A fall has no cadence to preserve (the reason
        // this handler tokens everything else). The mark is spent: one landing per leap.
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL && adapters.safeLandings().consumeFall(target)) {
            event.setCancelled(true);
            return;
        }
        if (!adapters.stats().tracks(id)) return;

        // BEN'S VOID RULING (2026-11-19; PLAN-world-damage.md): a PLAYER below the void loses a share of his MAXIMUM
        // each void tick, defence bypassed, in every world. Mobs fall through to VOID's PASS below, unchanged. A DOWN
        // player never reaches here: F9d cancels his damage at LOWEST and this handler ignores cancelled events.
        if (event.getCause() == EntityDamageEvent.DamageCause.VOID && target instanceof Player player
                && voidShare.isPresent()) {
            onPlayerVoidTick(event, player);
            return;
        }
        if (VanillaDamagePolicy.forCause(event.getCause()) == VanillaDamagePolicy.Action.PASS) return;

        // A SCORCHED VICTIM'S FIRE TICK IS OURS, AND LETTING IT THROUGH IS A DOUBLE-DIP.
        //
        // setFireTicks is a VISUAL THAT CARRIES DAMAGE. Scorch keeps the burn's look and takes over
        // its damage -- on its own 20-tick clock, capped by the applying weapon, credited to the
        // applier, bypassing Defense. Vanilla's FIRE_TICK is none of those things: since the vanilla
        // damage boundary landed it reroutes to custom HP uncapped, and attributableId (below) falls
        // back to the VICTIM's own id because a fire tick names no causing entity. So without this
        // gate a scorched target takes both streams and the kills credit the corpse.
        //
        // THE GATE LIVES HERE, NOT IN VanillaDamagePolicy. That table classifies a CAUSE; this is a
        // fact about a VICTIM, and the two must not be confused.
        // VanillaDamagePolicyTest.theMOTIVATINGFireCausesGetNoSpecialTreatment exists specifically to
        // redden if a Scorch decision leaks into the policy, and it should stay able to.
        //
        // BEFORE damageWindow.claim, DELIBERATELY. A suppressed tick dealt nothing, so it must not
        // consume window budget: claiming first would let a zero-damage fire tick open a window that
        // absorbs a real lava hit for the next ten ticks (DamageWindow.claim's ratchet arm), which
        // would make being scorched a DEFENSIVE BUFF against lava. It still tokens and still floors,
        // because it must not reach vanilla either. (It was "the same shape as the absorbed branch
        // below, minus the claim". Since 2026-12-19, on Ben's "Bug, when a player is in lava, the lava
        // sound plays every tick", a world hazard's absorbed tick with an amount is CANCELLED there, and
        // only the other absorbed events (no amount, or an entity's hit; amendment 1, Z1) keep this
        // shape. This gate was not in that change.)
        //
        // NAMED DEBT: THIS SUPPRESSES ONE MEMBER OF A FAMILY OF FOUR, AND THE OTHER THREE DOUBLE-DIP.
        //
        // Deferred by the operator 2026-09-09, recorded as a bounded question rather than a symptom.
        // Observed as "the burn doubles only while standing in fire", which IS the diagnosis: block
        // contact raises FIRE, the ignition raises FIRE_TICK, and only the second is caught. Step out
        // and it stops.
        //
        //     FIRE_TICK   suppressed while scorched          <- the stream we replaced
        //     FIRE        NOT. Standing in a fire block.
        //     LAVA        NOT.
        //     HOT_FLOOR   NOT. Magma block.
        //
        // Under any of the other three, a scorched victim takes OUR capped, credited, defense-
        // bypassing burn PLUS vanilla's uncapped, uncredited one -- the precise doubling this
        // suppression exists to prevent, arriving through a sibling cause.
        //
        // AND IT IS NOT A ONE-LINE FIX, WHICH IS THE REAL REASON IT IS A QUESTION RATHER THAN A TODO.
        // Suppressing LAVA would mean a scorched mob takes LESS lava damage than an unscorched one --
        // scorch as a defensive buff. This repo already refused that shape once, which is why the
        // FIRE_TICK gate sits BEFORE damageWindow.claim (see above): a suppressed tick dealt nothing,
        // so it must not consume window budget either.
        //
        // THE BOUNDED QUESTION, for whoever takes it: which of these four should scorch suppress, and
        // does suppressing LAVA make scorch a defensive buff? An answer per cause, like the standing
        // "which causes should Defense touch?" question DefenseRule was built for.
        if (event.getCause() == EntityDamageEvent.DamageCause.FIRE_TICK
                && adapters.scorch().isScorched(id)) {
            event.setDamage(TOKEN_DAMAGE);
            floorSoTokenCannotKill(target);
            return;
        }

        // THE SAME GATE FOR WITHER'S LOOK (Q-W7 a, WITHER-STATUS). Our wither puts the vanilla WITHER
        // potion on the victim for its swirl (BukkitCombatant.witherLook), and that potion deals 1.0
        // every 40 ticks of its own, cause WITHER, naming no entity -- so VanillaDamagePolicy would
        // REROUTE it into custom HP, uncapped and credited to the victim, beside our tick. While OUR
        // wither is live this is ours: token it, BEFORE damageWindow.claim, for the FIRE_TICK gate's
        // reasons above. The policy table does not change; this is a fact about a VICTIM.
        //
        // THE CONSEQUENCE, RECORDED (PLAN-wither.md 6.4): a player under our wither who is ALSO hit by
        // a real wither skeleton has that skeleton's vanilla wither swallowed here for as long as ours
        // runs. Live only once PvP is -- nothing can wither a player with a weapon today.
        if (event.getCause() == EntityDamageEvent.DamageCause.WITHER
                && adapters.wither().isActive(id)) {
            event.setDamage(TOKEN_DAMAGE);
            floorSoTokenCannotKill(target);
            return;
        }

        // OWN THE CADENCE. The token we are about to write becomes vanilla's lastHurt, which destroys
        // its ratchet for any cause whose cadence IS the invulnerability window -- lava and
        // suffocation measured at 20 Hz, and at 20 Hz x blocks contacted on a large hitbox (eight
        // LAVA events for one golem in one tick). See DamageWindow for why every alternative is dead.
        //
        // RAW event damage, deliberately: the window stores VANILLA units, upstream of the shield and
        // of Defense. Sound because applyDefense is linear in damage, which DefenseTest now guards.
        //
        // bypassesCooldown is false and cannot be otherwise today: Bukkit's Tag exposes no
        // damage_types registry and DamageType carries no tag membership, so vanilla's
        // BYPASSES_COOLDOWN is unreadable from here. The parameter exists for OUR abilities.
        //
        // M24, MOB DAMAGE IGNORES DIFFICULTY: a mob-sourced hit on a player enters the window with
        // vanilla's difficulty scaling UNDONE. It happens here, on the raw amount and before the claim,
        // because EASY's reversal is affine (2(x - 1)) and would be wrong on a window's partial amount.
        // Resolved here for the same reason, and used below for the price.
        boolean victimIsPlayer = target instanceof Player;
        Optional<MobDamagePricing.Resolved> mobSource = victimIsPlayer
                ? mobSourceOf(event) : Optional.empty();    // F12: a mob victim stays proportional
        double eventAmount = event.getDamage();
        double vanillaAmount = mobSource.isPresent()
                ? VanillaDifficulty.undifficulted(eventAmount, difficultyOf(target.getWorld()),
                        event.getDamageSource().scalesWithDifficulty(), isGuardianBeam(event))
                : eventAmount;
        // A WORLD HAZARD'S ABSORBED TICK IS CANCELLED, NOT TOKENED (Ben's bug, 2026-12-19: "Bug, when a player is in lava,
        // the lava sound plays every tick"). Core's RerouteTick decides it, on the claim's answer, the amount the claim was
        // given, and whether an entity dealt the hit. Vanilla's Entity.lavaHurt plays its burn sound whenever hurtServer
        // returns true, and a token made it return true on every tick the window absorbs (the token is vanilla's lastHurt,
        // so its ratchet admits each): 20 sounds a second for two hits. Cancelled, hurtServer returns false before lastHurt
        // or the cooldown is written, so the tick does nothing in vanilla either. No floor: a cancelled event moves no
        // vanilla health (READ, actuallyHurt returns at its cancelled check, before setHealth).
        //
        // EVERY OTHER ABSORBED EVENT KEEPS ITS TOKEN AND ITS FLOOR, as before this rule (amendment 1, Z1, 2026-12-19, after
        // the first-pass review of that day found the first cut too wide): an event with no amount (the claim answers 0
        // for it before reading any window, so its 0 is not an absorption) and an ENTITY's hit (an arrow, a trident, an
        // explosion, Thorns), which Ben's bug never concerned and whose vanilla handling follows hurtServer's answer (READ:
        // an arrow answered false is deflected back, a cancelled explosion pushes nobody).
        //
        // Either absorbed branch resolves no shield and wears no durability, because nothing landed. Every exit where damage
        // lands keeps its token. (This exit was said here to be "logged with applied=0"; it wrote no line before
        // 2026-12-19, and writes none now.)
        double toDeal = damageWindow.claim(id, vanillaAmount, false);
        if (RerouteTick.decide(vanillaAmount, toDeal, event instanceof EntityDamageByEntityEvent) == RerouteTick.Vanilla.CANCEL) {
            event.setCancelled(true);
            return;
        }
        if (toDeal <= 0.0) {
            event.setDamage(TOKEN_DAMAGE);
            floorSoTokenCannotKill(target);
            return;
        }

        // BEFORE the token, or the BLOCKING modifier reports the token's share of the block rather
        // than the block. ShieldBlock's own javadoc carries this rule; the ordering here obeys it.
        ShieldBlock.Outcome block = ShieldBlock.resolve(
                target, event, adapters.keys(), shields, adapters.enchants());
        ShieldExchange exchange = ShieldExchange.of(
                toDeal, block.blocked(), block.effectiveDr(), block.reflectPercent());
        // The WEAR needs a Player -- it reads an inventory slot -- while the resolve above is happy
        // with any LivingEntity. The narrowing costs nothing: our shields are player gear, so a mob
        // victim resolves to Outcome.NONE and never reaches here. It is written as a pattern rather
        // than a cast so a future mob-held shield is a silent no-wear rather than a ClassCastException
        // in the middle of a damage event.
        if (block.blocked() && target instanceof Player wearer) {
            ShieldDurability.applyWearOnBlock(wearer, block.slot(), adapters.keys(), cooldowns);
        }


        // THE CONVERSION, AND THIS IS ITS ONLY CALL SITE IN THE PROJECT. An audit of every
        // applyDamage entry found exactly one vanilla-denominated number reaching the custom store --
        // this one. Sweep and thorns price from stats().attackValue, and mob melee from the seeded
        // attack; ability and weapon damage from content; the dev commands from an operator-typed
        // integer. A second conversion anywhere would be k squared.
        //
        // MOB SCALING SLICE 2 SPLITS THIS ONE CONVERSION INTO A CHOICE, AND IT IS STILL ONE CALL.
        // A mob-sourced hit on a PLAYER is priced flat, vanilla x 5 x GS/100 (M16), INSTEAD OF
        // DamageScale's share of the player's max, never after it. Stacked, a GS 100 arrow would be
        // x25. RerouteDamagePrice.of makes the choice in core, where RerouteDamagePriceTest asserts
        // both maxes; DamageScale.toCustom is reached only through it.
        //
        // LAST STEP, on the value handed to applyDamage. The window upstream stays in VANILLA units
        // (commit 1's invariant), and the shield's DR and reflect are PERCENTAGES, so they COMMUTE
        // with a scalar -- converting before or after them is the same number. The ordering here is
        // documentation, not correctness.
        //
        // A RIDDEN SUMMON'S FALL (Ben's bug, 2026-12-18; amendment 1, R1 and R3). Keyed on the fall itself, never on
        // the summon tag alone. BEN, verbatim: "Same share as a player (Recommended)": it is priced on a PLAYER's basis,
        // the vanilla amount over a player's vanilla max (DamageScale.VANILLA_BAR_POINTS, 20) times the summon's own
        // custom max, which is the puppeted denominator below, so the reroute's one call stays the one call. Every
        // other event on every other body keeps its own basis (RiddenFallPriceTest.theGenericMobPriceDidNotMove).
        // 2026-12-19 (Ben's bug, "Summons aren't taking damage to lava"): the key is generalised from the ridden fall to
        // every world cause that lands on a summon, ridden or not (SummonWorldDamage.isWorldHit; the price is the same
        // share, SEAT PLACEHOLDER, OPEN FOR BEN). The ridden fall is one of its cells.
        boolean summonWorldHit = io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.isWorldHit(
                event.getCause(), isSummon(target));
        var maxAttr = target.getAttribute(Attribute.MAX_HEALTH);
        double applied = RerouteDamagePrice.of(
                exchange.applied(),
                mobSource,
                victimIsPlayer,
                adapters.stats().max(id),
                maxAttr == null ? Double.NaN : maxAttr.getValue(),
                adapters.stats().isBarPuppeted(id) || summonWorldHit);
        if (mobSource.isPresent()) {
            MobDamagePricing.Resolved source = mobSource.get();
            if (source.from() == MobDamagePricing.From.ABSENT) {
                // Visible, never silent (PLAN §3 slice 2): priced at x5 with no GS factor.
                plugin.getLogger().warning("mob-sourced " + event.getCause() + " on " + target.getName()
                        + " resolved NO gear score (direct " + typeOf(event.getDamageSource().getDirectEntity())
                        + ", causing " + typeOf(event.getDamageSource().getCausingEntity())
                        + "), so it is priced at GS " + source.gearScore());
            }
            traceMobHit(event.getCause().name(), event.getDamageSource().getDirectEntity(),
                    event.getDamageSource().getCausingEntity(), eventAmount, exchange.applied(), source, applied,
                    target);
        }


        event.setDamage(TOKEN_DAMAGE);      // ride: keep i-frames, flash, knockback, cadence
        floorSoTokenCannotKill(target);
        if (summonWorldHit) {
            // A WORLD HIT ON A SUMMON (onSummonDamaged's WORLD_HIT, 2026-12-19, and RIDDEN_FALL, 2026-12-18), keyed on the
            // cause (amendment 1, R3): any other summon event that ever reached here uncancelled keeps the generic path below.
            // A fall credits its victim, and a summon crediting itself is SUMMON -> SUMMON, which the sides guard refuses
            // (MobHostility.refusedSummonCell), so the fall would vanish. So it lands as Soul Bond lands a world hit on the
            // body (BukkitCombatant.takenByBond): side MOB, credited to the body. Its price is a player's share (R1);
            // Defense and Soul Bond's reduction apply after it, as on any hit.
            BukkitCombatant.of(target, adapters).handle().applyDamageAs(
                    io.github.butterflysmp.rpg.core.mob.MobHostility.Side.MOB, applied, id,
                    io.github.butterflysmp.rpg.core.combat.CritState.NORMAL,
                    io.github.butterflysmp.rpg.core.combat.DefenseRule.APPLIES, null, HitAccrual.weapon());
            return;
        }
        BukkitCombatant.of(target, adapters).handle()
                .applyDamage(applied, attributableId(event, target));
    }

    /**
     * Who to blame for a vanilla damage event: the entity that CAUSED it, or the target itself when
     * nothing did.
     *
     * <p><b>Self-attribution follows {@code applyHeal}'s precedent -- "the honest placeholder rather
     * than a null that would read as unknown" -- but ONLY where it is still honest.</b> That
     * justification holds for a heal because a heal has no causing entity, and it held for damage
     * while the population reaching this handler was sourceless. {@link #onMobMeleeAttack}'s new cause
     * gate CHANGED THAT POPULATION: creeper blasts and warden booms arrive here now, and self-attributing
     * those would record a creeper kill as the victim killing themselves, with no aggro -- a regression
     * against what the melee rider did before the gate, not a rounding error.
     *
     * <p>So the causing entity wins where one exists. Gravity still credits the faller. The faction bit
     * is never touched here: {@code applyDamage} derives {@code dealerIsPlayer} from whatever this
     * resolves to, so the seam cannot claim a player's damage came from a mob or the reverse.
     */
    private static UUID attributableId(EntityDamageEvent event, LivingEntity target) {
        DamageSource source = event.getDamageSource();
        Entity causing = source == null ? null : source.getCausingEntity();
        return causing != null ? causing.getUniqueId() : target.getUniqueId();
    }

    /**
     * Whether this hit is mob-sourced, and at what gear score (M16): the direct entity's stamp first,
     * then the causing mob. {@link MobDamagePricing#resolve} owns the order, so this only gathers the
     * facts.
     *
     * <p><b>By the source's ENTITIES, never by its cause.</b> Which vanilla damage type Bukkit maps to
     * which {@code DamageCause} was left unmeasured (PLAN §1.2 ‡), and it does not matter here: a
     * skeleton's arrow is mob-sourced whether it arrives as PROJECTILE or anything else. A cause with no
     * entity, such as a fall, lava or a poison tick (F5), resolves empty and keeps {@code DamageScale}.
     */
    private Optional<MobDamagePricing.Resolved> mobSourceOf(EntityDamageEvent event) {
        DamageSource source = event.getDamageSource();
        if (source == null) return Optional.empty();
        Entity causing = source.getCausingEntity();
        return MobDamagePricing.resolve(
                nameplates.factsOf(source.getDirectEntity()),
                nameplates.factsOf(causing),
                causing instanceof Player);
    }

    /** Bukkit's difficulty as core's, by NAME: core carries vanilla's ids and never Bukkit's type. */
    static VanillaDifficulty.Difficulty difficultyOf(org.bukkit.World world) {
        return switch (world.getDifficulty()) {
            case PEACEFUL -> VanillaDifficulty.Difficulty.PEACEFUL;
            case EASY -> VanillaDifficulty.Difficulty.EASY;
            case NORMAL -> VanillaDifficulty.Difficulty.NORMAL;
            case HARD -> VanillaDifficulty.Difficulty.HARD;
        };
    }

    /**
     * A guardian's beam: {@code indirectMagic(guardian, guardian)}, read from
     * {@code Guardian$GuardianAttackGoal.tick}. MAGIC is part of the test, because the same guardian is
     * the direct entity of its spikes' THORNS hit too, and that carries no HARD bonus. (Its bite is
     * ENTITY_ATTACK, melee, and never reaches this handler.)
     */
    private static boolean isGuardianBeam(EntityDamageEvent event) {
        Entity direct = event.getDamageSource().getDirectEntity();
        return event.getCause() == EntityDamageEvent.DamageCause.MAGIC
                && direct instanceof org.bukkit.entity.Guardian
                && direct == event.getDamageSource().getCausingEntity();
    }

    private static String typeOf(Entity entity) {
        return entity == null ? "none" : entity.getType().key().value();
    }

    /**
     * {@code MOBHIT} -- one line per mob-to-player hit while {@code /rpg mobtrace} is on. It is the probe
     * PLAN §3 slice 2 asked for, kept as a dev trace rather than a throwaway spike, so the gate reads its
     * ratios from the server rather than predicting them. {@code applied / vanilla} is the multiplier
     * (15 at GS 300, at ANY player max, by M16), and {@code victimMax} is printed beside it so a row at
     * max 400 shows the max did not move it. {@code raw} is the event's own amount, WITH vanilla's
     * difficulty scaling; {@code vanilla} is the amount with it undone (M24), after the window and the
     * shield. For melee, both are the attribute.
     */
    private void traceMobHit(String cause, Entity direct, Entity causing, double raw, double vanilla,
                             MobDamagePricing.Resolved source, double applied, LivingEntity victim) {
        if (!nameplates.tracing()) return;
        plugin.getLogger().info(String.format(java.util.Locale.ROOT,
                "MOBHIT cause=%s direct=%s causing=%s difficulty=%s raw=%.3f vanilla=%.3f gs=%s from=%s"
                        + " custom=%s applied=%.3f ratio=%.3f victimMax=%.1f",
                cause, typeOf(direct), typeOf(causing), victim.getWorld().getDifficulty(), raw, vanilla,
                source.hostile() ? String.valueOf(source.gearScore()) : "-", source.from(), source.custom(),
                applied, vanilla > 0 ? applied / vanilla : Double.NaN,
                adapters.stats().max(victim.getUniqueId())));
    }

    /**
     * Keep the 0.01 token from killing a tracked MOB, which death is not supposed to come from.
     *
     * <p>Extracted at the third call site rather than copied a third time. Mob death is
     * {@code MobDeathSystem}'s, through {@code setHealth(0)} on the {@code reachedZero} transition, so
     * a mob whose puppet health happens to sit below the token must not fall over from the ride.
     *
     * <p><b>Mobs only, and that asymmetry is not an omission.</b> A player's vanilla health is already
     * floored at {@code HeartBarRenderer.MIN_LIVE_HEALTH_POINTS} (1.0) by every render, which is a
     * hundred times the token -- so a player needs no floor here and adding one would be a second
     * mechanism competing with the first.
     */
    /**
     * ONE VOID TICK ON A PLAYER (Ben, 2026-11-19: "A player should lose 10% of their health each damage tick (0.5s) to
     * the void regardless of their max health"). The account, with the READ marks, is PLAN-world-damage.md.
     *
     * <ul>
     *   <li><b>The cadence is the server's.</b> READ: {@code LivingEntity.onBelowWorld} calls {@code hurt} EVERY tick
     *       below the void line, and a full hit lands only once {@code invulnerableTime <= invulnerableDuration / 2}
     *       (20 / 2), so every 10 ticks. Our token becomes vanilla's {@code lastHurt}, which lets the in-between ticks
     *       through as events (the ratchet's {@code amount > lastHurt}), so the claim on {@link #damageWindow} (10
     *       ticks, vanilla units, the same window every rerouted cause rides) is what keeps it one hit per 0.5 s.</li>
     *   <li><b>The amount is ours:</b> core's {@code VoidShare}, a share of his MAXIMUM, defence bypassed, no element,
     *       the tenth tick of a full bar taking the last of it.</li>
     *   <li><b>Tokened, not cancelled</b>, for the cadence above, and so vanilla's own 4 never reaches the display
     *       bar (which is how the void used to kill: PLAN-world-damage.md section 3).</li>
     * </ul>
     */
    private void onPlayerVoidTick(EntityDamageEvent event, Player player) {
        UUID id = player.getUniqueId();
        double toDeal = damageWindow.claim(id, event.getDamage(), false);
        event.setDamage(TOKEN_DAMAGE);
        if (toDeal <= 0.0) return;   // inside the window: absorbed, as every rerouted cause is
        io.github.butterflysmp.rpg.core.combat.VoidShare.Hit hit = io.github.butterflysmp.rpg.core.combat.VoidShare.hitFor(
                adapters.stats().max(id), adapters.stats().current(id), voidShare.getAsDouble());
        voidHits.mark(id, Bukkit.getCurrentTick());
        BukkitCombatant.applyVoidTick(player, adapters, hit.amount(),   // S7: the void, told as the void (Soul Bond)
                io.github.butterflysmp.rpg.core.combat.CritState.NORMAL, hit.defense());
    }

    private void floorSoTokenCannotKill(LivingEntity victim) {
        if (victim instanceof Player) return;
        if (!adapters.stats().tracks(victim.getUniqueId())) return;
        if (victim.getHealth() - TOKEN_DAMAGE > 0.0) return;
        var attr = victim.getAttribute(Attribute.MAX_HEALTH);
        double vanillaMax = attr == null ? victim.getHealth() : attr.getValue();
        victim.setHealth(Math.min(vanillaMax, VANILLA_LIVE_FLOOR));
    }

    /**
     * Vanilla must NOT wear one of our shields -- {@link ShieldDurability} does it instead.
     *
     * <p>Our {@code Unbreaking} is a custom enchant whose curve lives in core, because the
     * no-vanilla-enchants policy means a player-held item never carries a vanilla enchant to
     * delegate to. Vanilla charging the shield on a block would never consult it, so Unbreaking
     * would sit on the tooltip doing nothing.
     *
     * <p><b>Measured 2026-08-29: vanilla fired this event ZERO times across 20 blocks</b>, so on
     * this build there is no double-wear to prevent and this cancel is a guard against something
     * not currently happening. It stays -- we own this item's durability outright, and any future
     * vanilla path charging it would be an unaccounted second source -- but it should not be
     * described as fixing an observed doubling. The positive evidence for the wear path is the bar
     * itself: 20 blocks with Unbreaking III took it 336 -> 331, against 5.00 expected.
     *
     * <p>Scoped by the {@code shield_id} tag, the same boundary {@code /rpg durability} and the
     * weapon gates draw: an untagged vanilla shield keeps wearing exactly as it always did.
     *
     * <p>Cancels ALL vanilla wear on our shields, not only wear from blocking. That is deliberate
     * and slightly wider than this slice needs: we own the item's durability outright, so any
     * other vanilla source charging it would be a second, unaccounted wear path.
     */
    @EventHandler(ignoreCancelled = true)
    public void onShieldItemDamage(PlayerItemDamageEvent event) {
        if (ShieldItems.shieldId(event.getItem(), adapters.keys()).isPresent()) {
            event.setCancelled(true);
        }
    }

    /**
     * D2' and D4' (the seat, 2026-11-25): VANILLA'S ARMOR DAMAGE IS SUPPRESSED, so a piece wears once per hit (ours,
     * {@code ArmorWearListener}) and is never deleted.
     *
     * <p>READ, javap on the pinned server jar: {@code LivingEntity.doHurtEquipment} gives every worn piece
     * {@code (int) max(1, damage / 4)} through {@code ItemStack.hurtAndBreak}, so even a TOKENED 0.01 hit would wear 1.
     * {@code hurtAndBreak} calls {@code processDurabilityChange}, which raises this event for a player and returns
     * with no damage when it is cancelled. Vanilla's break, which deletes the item at its maximum, is in the same call,
     * so it is never reached either.
     *
     * <p>The one new piece beside the shield's handler: the scope is our armor by the ONE lookup (tag, then material,
     * A3), so an untagged piece of a content material is suppressed too and wears only by our call. A turtle helmet is
     * left to vanilla. Cancels ALL vanilla wear on those items, as the shield's handler does, for the same reason.
     *
     * <p>EXCEPT A GLIDE PIECE (the elytra, BEN 2026-12-19: "Gliding only"): its normal-game wear is its only wear, so it is
     * not cancelled here; {@link #onToolItemDamage} floors it as a tool's (never below 1 use left, our Unbreaking). READ,
     * 26.3: {@code Items.ELYTRA} is built with {@code setDamageOnHurt(false)}, so {@code doHurtEquipment} never wears it,
     * and the wear that reaches it is {@code updateFallFlying}'s glide tick.
     */
    @EventHandler(ignoreCancelled = true)
    public void onArmorItemDamage(PlayerItemDamageEvent event) {
        if (io.github.butterflysmp.rpg.paper.weapon.ArmorDurability.cancelsVanillaWear(event.getItem(), adapters.keys(), armor)) {
            event.setCancelled(true);
        }
    }

    /**
     * OUR TOOLS NEVER BREAK (Ben's bug, 2026-12-18: "Bug, tools can fully break, tested on Iron Pickaxe"). Vanilla keeps
     * wearing a tool of ours by its own amounts; a wear that would pass {@code max - 1} is cut to land on it, and a tool at
     * it takes no more ({@code ToolWear}, core). READ, javap on the 26.3 server jar: every vanilla wear on a player's held
     * item (mining, a hit, tilling, stripping, a path, shearing an entity or a block) reaches {@code ItemStack.hurtAndBreak},
     * which raises this event before {@code applyDamage}, where the break is. HIGHEST, so the amount it cuts is the one the
     * other handlers left; none of them touches a tool.
     *
     * <p>A MINTED WEAPON IS FLOORED HERE TOO (the seat's G2, 2026-12-19): a sword's or spear's vanilla wear (a landed hit,
     * a broken block) stops one use short of its maximum, through the same helper ({@code ToolWear.decideWeapon}). A weapon
     * vanilla shoots never arrives: {@link #onVanillaShotWeaponWear} cancels its wear first, and this ignores cancelled.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onToolItemDamage(PlayerItemDamageEvent event) {
        io.github.butterflysmp.rpg.paper.weapon.ToolDurability.floorVanillaWear(event.getItem(), event.getDamage(),
                event::setDamage, () -> event.setCancelled(true), event.getPlayer(), adapters.keys(), cooldowns, armor,
                () -> hitWear.take(event.getPlayer().getUniqueId()));
    }

    /**
     * The same floor when a MOB holds a tool of ours (a zombie that picked one up): READ, {@code hurtAndBreak} raises
     * Paper's {@code EntityDamageItemEvent}, not the player's, for any other living holder. No notice: nobody to tell.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onToolItemDamageByMob(io.papermc.paper.event.entity.EntityDamageItemEvent event) {
        io.github.butterflysmp.rpg.paper.weapon.ToolDurability.floorVanillaWear(event.getItem(), event.getDamage(),
                event::setDamage, () -> event.setCancelled(true), null, adapters.keys(), cooldowns, armor,
                () -> false);
    }

    /**
     * H1's WINDOW ENDS WITH THE SWING. READ, javap on the 26.3 server jar: {@code Player.attack} raises the {@code ATTACK}
     * exhaustion (offset 457) after the weapon's wear ({@code itemAttackInteraction}, 433), and {@code stabAttack} does the
     * same per body struck (349 after 325). So a charged hit whose wear never came (a material with no {@code weapon}
     * component, vanilla's own Unbreaking spared it) leaves nothing open past it. MONITOR: it changes nothing the event carries,
     * and cancelled or not, the swing has ended.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onHitWearSwingEnd(org.bukkit.event.entity.EntityExhaustionEvent event) {
        if (event.getExhaustionReason() != org.bukkit.event.entity.EntityExhaustionEvent.ExhaustionReason.ATTACK) return;
        hitWear.close(event.getEntity().getUniqueId());
    }

    /**
     * A HIT CANCELLED AFTER OURS WAS CHARGED raises no wear (READ: {@code actuallyHurt} returns false on a cancelled event, so
     * {@code Player.attack} skips {@code itemAttackInteraction}), so its window closes here. Only the PRIMARY hit
     * ({@code ENTITY_ATTACK}): a sweep's events come between the hit and its wear, and a cancelled sweep must not close it.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onHitWearCancelled(EntityDamageByEntityEvent event) {
        if (!event.isCancelled()) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        if (event.getDamager() instanceof Player attacker) hitWear.close(attacker.getUniqueId());
    }

    /**
     * A BLOCK'S WEAR IS NEVER A HIT'S, EVEN IN THE SAME TICK (the seat's H1). READ: the break event is raised before
     * {@code mineBlock}'s wear ({@code onBrokenToolBreak}'s javadoc), so closing here means a block's two can never meet an
     * open window, and is G2's answer.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onHitWearBlockBreak(BlockBreakEvent event) {
        hitWear.close(event.getPlayer().getUniqueId());
    }

    /** A NEW SWING closes any window an earlier one left: READ, both {@code attack} and {@code stabAttack} raise this first. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onHitWearSwingStart(PrePlayerAttackEntityEvent event) {
        hitWear.close(event.getPlayer().getUniqueId());
    }

    /**
     * A BROKEN TOOL BREAKS NO BLOCK (SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN). Refused at the break, which is where
     * vanilla's own break happens (READ, {@code ServerPlayerGameMode.destroyBlock}: a cancelled event returns before
     * {@code removeBlock}, the drops and {@code mineBlock}'s wear). LOWEST, so every later handler that ignores cancelled
     * events sees nothing to pay out; the one other break handler here ({@link #onMiningBlockBreak}) only cancels.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBrokenToolBreak(BlockBreakEvent event) {
        if (io.github.butterflysmp.rpg.paper.weapon.ToolDurability.refuses(event.getPlayer(),
                event.getPlayer().getInventory().getItemInMainHand(), adapters.keys())) {
            event.setCancelled(true);
            io.github.butterflysmp.rpg.paper.weapon.ToolBrokenNotice.notify(event.getPlayer(), cooldowns);
        }
    }

    /**
     * SMELTING TOUCH (the seat's brief of 2026-12-21, T2): a pickaxe block broken with an active Smelting Touch drops its
     * loot smelted ({@link io.github.butterflysmp.rpg.paper.weapon.SmeltingTouchItems#onDrops}, core {@code SmeltingTouch}).
     * The event carries the block's captured drops and its pre-break snapshot, on the breaking player's own thread. A
     * cancelled drop event is left alone. Logs one {@code SMELTING-TOUCH} line per break that changed a stack, ONLY while the
     * breaker's own {@code /rpg mining trace} is on (off by default), as every per-action MINING line is (C1, 2026-12-21).
     * Only the mined block's own drops are smelted: a neighbour that lost its support (a sea pickle) drops inside this same
     * event, READ in the 26.3 jar (core {@code SmeltingTouch.fromMinedBlock} has the reading; C2, 2026-12-21).
     */
    @EventHandler(ignoreCancelled = true)
    public void onSmeltingTouchDrops(org.bukkit.event.block.BlockDropItemEvent event) {
        int changed = io.github.butterflysmp.rpg.paper.weapon.SmeltingTouchItems.onDrops(event, smeltingRecipes, tools,
                adapters.enchants().all(), adapters.keys());
        if (changed > 0 && mining.isTracing(event.getPlayer())) {
            adapters.log().info("SMELTING-TOUCH player=" + event.getPlayer().getName() + " block="
                    + event.getBlockState().getType().getKey().getKey() + " smelted=" + changed);
        }
    }

    /**
     * A BROKEN TOOL'S RIGHT-CLICK USE ON A BLOCK IS REFUSED: tilling, stripping, scraping, waxing off, a path, shears on a
     * growing plant. READ, {@code ServerPlayerGameMode.useItemOn}: {@code useItemInHand() == DENY} skips the item's own
     * {@code useOn}, and leaves the block's own use (a door, a chest) alone. SILENT, CC'S CALL: this event fires for every
     * right click on any block, so a notice here would speak on a door opened with a broken axe in hand.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onBrokenToolUse(PlayerInteractEvent event) {
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        if (io.github.butterflysmp.rpg.paper.weapon.ToolDurability.refuses(event.getPlayer(), event.getItem(), adapters.keys())) {
            event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
        }
    }

    /** Broken shears shear no entity (a sheep, a mooshroom, a snow golem, a bogged, a copper golem). */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBrokenToolShearEntity(org.bukkit.event.player.PlayerShearEntityEvent event) {
        if (io.github.butterflysmp.rpg.paper.weapon.ToolDurability.refuses(event.getPlayer(), event.getItem(), adapters.keys())) {
            event.setCancelled(true);
            io.github.butterflysmp.rpg.paper.weapon.ToolBrokenNotice.notify(event.getPlayer(), cooldowns);
        }
    }

    /** Broken shears shear no block (READ: a pumpkin's carving and a beehive's harvest raise this). */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBrokenToolShearBlock(io.papermc.paper.event.block.PlayerShearBlockEvent event) {
        if (io.github.butterflysmp.rpg.paper.weapon.ToolDurability.refuses(event.getPlayer(), event.getItem(), adapters.keys())) {
            event.setCancelled(true);
            io.github.butterflysmp.rpg.paper.weapon.ToolBrokenNotice.notify(event.getPlayer(), cooldowns);
        }
    }

    /**
     * A DISPENSER DOES NOT USE BROKEN SHEARS OF OURS. READ, {@code ShearsDispenseItemBehavior.execute}: it wears the shears
     * through {@code hurtAndBreak} with NO entity, so no wear event is raised and the floor above is never asked; at the
     * floor the next shear would destroy them. Refusing the dispense of broken shears closes that one route.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBrokenToolDispense(org.bukkit.event.block.BlockDispenseEvent event) {
        if (event.getItem().getType() == Material.SHEARS
                && io.github.butterflysmp.rpg.paper.weapon.ToolDurability.refuses(null, event.getItem(), adapters.keys())) {
            event.setCancelled(true);
        }
    }

    /**
     * VANILLA HEALS DO NOT MOVE A TRACKED PLAYER'S BAR WITHOUT MOVING THE TRUTH.
     *
     * <p>We own passive regeneration now ({@link HealthRegenSystem}), so vanilla's own must go. But
     * the wider reason applies to every vanilla heal, not only the two being replaced: the vanilla
     * health attribute is a DISPLAY that {@code HeartBarRenderer} rewrites from the custom numbers on
     * the next {@code HealthChange} or reconcile tick. A vanilla heal that lands is therefore visible
     * for a fraction of a second and then silently reverted -- which reads to a player as a bug,
     * because it is one.
     *
     * <p><b>Cancelling is only half the job, and the half that would have made things worse alone.</b>
     * A cancelled healing potion is a SILENT NO-OP: a clean-looking bug that heals zero, worse by this
     * codebase's standards than the visible flicker it replaced. So the potion reasons are cancelled
     * AND translated, in this same handler. Never cancel a heal you are not ready to replace.
     *
     * <p>The classification lives in {@link VanillaHealPolicy} rather than here, because it is the
     * only part of this handler a unit test can reach -- and it is exhaustive over all nine
     * {@code RegainReason} constants with no default arm, so a tenth is a compile error rather than a
     * silent fall-through. See that class for why {@code EATING} is rerouted rather than passed.
     *
     * <p><b>Scope: tracked players here, and tracked MOBS in {@link #healTrackedMob}</b> (mob scaling
     * slice 3, M15). Until that slice this said a mob's heals were not ours, and every vanilla heal on a
     * mob (a witch's potion, an End crystal on the dragon) moved only its vanilla health, which nothing
     * reads. An untracked player is one between join and register, whose store read would throw, so it
     * falls through untouched rather than being handled wrongly.
     *
     * <p>This cannot eat our own heals. Nothing here calls {@code Player#setHealth} through a path
     * that fires this event -- the renderer writes the attribute and the health directly, which the
     * API does not report as a regain -- so the cancel can only ever be catching vanilla.
     */
    @EventHandler(ignoreCancelled = true)
    public void onRegainHealth(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            // Mob scaling slice 3 (M15): a tracked MOB's vanilla heals now reach its store.
            if (event.getEntity() instanceof LivingEntity mob) healTrackedMob(event, mob);
            return;
        }
        UUID id = player.getUniqueId();
        if (!adapters.stats().tracks(id)) return;

        VanillaHealPolicy.Action action = VanillaHealPolicy.forReason(event.getRegainReason());
        if (action == VanillaHealPolicy.Action.PASS) return;

        event.setCancelled(true);
        if (action == VanillaHealPolicy.Action.REROUTE) {
            // The event's amount is in vanilla HEALTH POINTS, on a bar whose scale is a function of
            // this player's custom max. HeartScale.customFromHealthPoints is the inverse of the
            // renderer's own mapping, so a 4-point potion is worth two hearts of whatever bar they
            // have -- 20% of max -- rather than a flat 4 HP that a Growth-raised ceiling would make
            // worthless. Self-attributed: the event names no healer.
            double custom = HeartScale.customFromHealthPoints(event.getAmount(), adapters.stats().max(id));
            if (custom > 0) adapters.stats().heal(id, custom, id, true);
        }
    }

    /**
     * M15: a vanilla heal on a TRACKED MOB is cancelled and rerouted into its custom store, PROPORTIONALLY
     * -- vanilla amount / the VANILLA MAX_HEALTH attribute x the custom max, the same arithmetic as
     * environmental damage on a mob (M13, M14). So an End crystal heals the dragon the same fraction of
     * its bar as in vanilla, and a GS 300 zombie's regeneration is x15, not the withdrawn flat x5 (M8).
     *
     * <p><b>An untracked mob is PASSED:</b> its vanilla health is its only truth, and
     * {@code CombatantStats.heal} is a silent no-op on an untracked id, so cancelling would drop the heal.
     *
     * <p><b>{@code DamageScale.toCustom} is called here, a heal, beside its one DAMAGE site</b>
     * ({@code RerouteDamagePrice.of}). Its javadoc states the rule this does not break: no vanilla DAMAGE
     * is converted twice. {@code MobDamageWiringSignatureTest} pins that paper holds exactly this site.
     *
     * <p>Self-attributed, and {@code dealerIsPlayer} is FALSE: the event names no healer, and the healed
     * mob is not a player. (The plan's sketch passed {@code true}, copied from the player arm, where the
     * healer IS the player.)
     */
    private void healTrackedMob(EntityRegainHealthEvent event, LivingEntity mob) {
        UUID id = mob.getUniqueId();
        // F9b, section 2 (Ben: "No crystals should not heal the dragon"): a crystal's heal on a FIGHT'S dragon is
        // cancelled here, before the reroute, which stops vanilla's setHealth AND the store's heal. Every other mob,
        // and every other reason, falls through to M15 unchanged.
        if (event.getRegainReason() == EntityRegainHealthEvent.RegainReason.ENDER_CRYSTAL
                && fights.refusesCrystalHeal(id, event.getAmount())) {
            event.setCancelled(true);
            return;
        }
        if (!adapters.stats().tracks(id)) return;
        if (MobHealPolicy.forReason(event.getRegainReason()) == MobHealPolicy.Action.PASS) return;

        event.setCancelled(true);
        var maxAttr = mob.getAttribute(Attribute.MAX_HEALTH);
        double vanillaMax = maxAttr == null ? Double.NaN : maxAttr.getValue();
        double before = adapters.stats().current(id);
        double custom = DamageScale.toCustom(event.getAmount(), adapters.stats().max(id), vanillaMax, false);
        if (custom > 0) adapters.stats().heal(id, custom, id, false);
        if (nameplates.tracing()) {
            // MOBHEAL -- the heal rows' witness, on the same /rpg mobtrace switch as MOBSEED and MOBHIT.
            // ratio = custom / vanilla is the proportion (M15): the custom max over the vanilla attribute.
            plugin.getLogger().info(String.format(java.util.Locale.ROOT,
                    "MOBHEAL %s %s reason=%s vanilla=%.3f custom=%.3f ratio=%.3f before=%.3f after=%.3f"
                            + " max=%.1f vanillaMax=%.1f",
                    id, typeOf(mob), event.getRegainReason(), event.getAmount(), custom,
                    event.getAmount() > 0 ? custom / event.getAmount() : Double.NaN,
                    before, adapters.stats().current(id), adapters.stats().max(id), vanillaMax));
        }
    }


    /**
     * VANILLA owns melee knockback -- gated to the hit that earned it.
     *
     * <p>Basic melee wants vanilla's exact feel: the base push, the small upward pop, and the
     * sprint-hit bonus. Vanilla derives all three itself, taking the sprint bonus from the attacker's
     * state at hit time, so the cheapest and most faithful way to get them is to NOT CANCEL. Nothing
     * custom is re-derived, and no melee weapon needs to declare a knockback effect. This replaces
     * the design's older "always cancel vanilla KB, then apply the declared one", which left melee
     * pushing nothing at all because no shipped weapon declares one.
     *
     * <p>THE GATE releases the push on exactly the hit that claimed the {@link MeleeHits} window, so
     * knockback keeps the same once-per-10-tick cadence as the damage.
     *
     * <p><b>It is a SAFETY NET, not the thing that stops spam knockback -- do not describe it as
     * that.</b> The gate was written expecting a windowed-out click to reach vanilla's knockback and
     * shove a mob for zero damage, the knockback analog of the spam-flash. The 2026-08-28 boot
     * produced that exact shape and disproved it: at tick 12170 a windowed-out re-hit DID reach this
     * rider -- an ATTACK line with no CLAIMED -- and raised no knockback event at all. Vanilla
     * suppresses the re-hit's push itself, upstream, before this handler is ever consulted. So for a
     * SINGLE attacker the cancel branch never fires, and crediting this gate with vanilla's work
     * would be a lie in the comment.
     *
     * <p>It stays because one boot with one attacker did not disprove the cases it covers: co-op,
     * where a second player's refused click is a separate attack vanilla has no reason to suppress;
     * a desync where external damage moves the victim's state out from under our window; and a Paper
     * version where re-hits do knock. Cheap, and correct in all of them. Not to be removed on the
     * strength of a single-attacker boot.
     *
     * <p>{@code landedThisTick} is tick-EXACT, not "the window is open": a mob hit three ticks ago
     * still has an open window, and reading that would leak a push to the very spam-click this
     * exists to refuse.
     *
     * <p>ORDERING is what makes the gate work, and it is vanilla's own: the damage event fires from
     * inside {@code hurt()} and knockback is applied after it returns, within one synchronous
     * {@code Player#attack}. So the rider's claim is already recorded when we are asked. It fails
     * LOUD rather than green -- were the order reversed, the signal would never be present and melee
     * would push nothing, which is the first thing a boot notices.
     *
     * <p>The query does not consume, and the boot proved that is load-bearing rather than cautious.
     * A single hit can raise TWO ENTITY_ATTACK knockback events: measured 2026-08-28, eleven
     * non-sprint hits raised one each and three of four SPRINT hits raised two. A consume-on-read
     * signal would have cancelled the second and eaten the sprint bonus. Every event observed
     * arrived as {@code EntityKnockbackByEntityEvent} with cause ENTITY_ATTACK -- a subclass, which
     * reaches this handler because neither it nor {@code EntityPushedByEntityAttackEvent} declares
     * its own HandlerList.
     *
     * <p>Left alone: knockback on PLAYERS (mob->player stays vanilla, the standing Pass 2 decision)
     * and every non-attack cause -- explosions, sweep -- which were never ours to own. SWEEP is now
     * MEASURED rather than assumed: the 2026-08-28 sweep boot logged every knockback cause above this
     * gate and saw 9 events with cause SWEEP_ATTACK (class EntityKnockbackByEntityEvent, the same
     * subclass ENTITY_ATTACK arrives as). They return on the line below and reach vanilla ungated,
     * which is what gives a swept mob its little shove. So owning sweep DAMAGE needed no second cause
     * here -- verified, not inferred. Mob->mob
     * ENTITY_ATTACK knockback stays cancelled: since 2026-12-11 this handler reads the attacker the
     * event names, but only a PLAYER changes the verdict, and a mob attacker gets the verdict an event
     * naming nobody gets (anyone's hit landing on this victim this tick), exactly as before; recorded
     * in NEXT.md rather than fixed here.
     */
    @EventHandler
    public void onCombatKnockback(EntityKnockbackEvent event) {
        if (event.getCause() != EntityKnockbackEvent.Cause.ENTITY_ATTACK) return;
        if (event.getEntity() instanceof Player) return;                 // player->mob only
        // W3 (2026-12-11): THE PUSH FOLLOWS THE ATTACKER. The ByEntity subclass names who struck (getHitBy; READ, the
        // pinned API: org.bukkit.entity.Entity, @NullMarked); his push stands only if HIS hit landed on this mob this
        // tick. An event naming no player keeps the verdict it had before: anyone's hit landing here this tick.
        java.util.Optional<UUID> named =
                event instanceof com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent byEntity
                        && byEntity.getHitBy() instanceof Player hitter
                        ? java.util.Optional.of(hitter.getUniqueId()) : java.util.Optional.empty();
        if (meleeHits.pushStands(named, event.getEntity().getUniqueId())) return;  // the hit that earned it
        event.setCancelled(true);
    }

    /**
     * THE ONE-HIT SHIELD EATS ITS HIT'S PUSH TOO (dragon-mobs step R7b, CHOSEN): a vanilla knockback of ANY cause on a
     * mob whose shield is still up, or absorbed this very tick, is cancelled and logged. A melee hit's knockback arrives
     * after the damage event that the absorb ran inside, so "absorbed this tick" is the case that matters; "still up"
     * covers a push whose damage is yet to come (an explosion's push and hurt arrive in either order). HIGH, so it runs
     * after {@link #onCombatKnockback} and sees its verdict.
     */
    /**
     * THE MAGE'S GATE, ITS VANILLA HALF (the dragon fight's step F6): a vanilla damage event of ANY cause on a guarded
     * mob the gate refuses is CANCELLED here, at LOWEST, before every handler of ours (each is {@code ignoreCancelled}),
     * so no token, no reroute, no flash and no knockback; and {@code /kill} and the void, which never reach the store,
     * are refused too. The custom half is {@code BukkitCombatant}'s, at the store's one entry.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onGatedDamage(EntityDamageEvent event) {
        if (adapters.gate().refuses(event.getEntity().getUniqueId(), event.getDamage(),
                "vanilla/" + event.getCause().name().toLowerCase(java.util.Locale.ROOT))) {
            event.setCancelled(true);
        }
    }

    /**
     * THE FIGHT'S OWN CRYSTALS ARE UNBREAKABLE (step F7). Cancelling stops {@code EndCrystal.hurtServer} before its
     * removal and its explosion (READ, PLAN-dragon-fight.md section 4 e). Only crystals carrying the fight's byte; a
     * player's own crystal is untouched.
     *
     * <p><b>WHAT REACHES THIS, AND IT IS NOT MOST HITS (GATE-fight-mage.md MG7; GATE-fight-site.md).</b> Each crystal is
     * also {@code setInvulnerable(true)}, and READ from the pinned server jar, {@code EndCrystal.hurtServer} returns on
     * {@code isInvulnerableToBase} BEFORE it raises the Bukkit event. So a player's hit and a blast never reach this
     * handler: the invulnerable flag refuses them first. {@code Entity.isInvulnerableToBase} lets a source through an
     * invulnerable entity only if either:
     * <ul>
     *   <li>the source is in {@code DamageTypeTags.BYPASSES_INVULNERABILITY}, which build 74's data lists as
     *       {@code minecraft:out_of_world} and {@code minecraft:generic_kill}
     *       ({@code data/minecraft/tags/damage_type/bypasses_invulnerability.json}); or</li>
     *   <li>the source is {@code isCreativePlayer()}.</li>
     * </ul>
     * Those are what this handler stops, and the row that reaches it is a {@code /damage ... minecraft:out_of_world}.
     * <b>{@code /kill} is out of reach of both:</b> READ, {@code EndCrystal.kill} calls {@code Entity.kill}, which
     * removes the crystal with no damage event.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onFightCrystalDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof org.bukkit.entity.EnderCrystal crystal
                && crystal.getPersistentDataContainer().has(adapters.keys().fightCrystal)) {
            event.setCancelled(true);
            // The witness that a hit or a blast REACHED the crystal (GATE-fight-mage.md MG7): without it, "the crystal
            // is still there" reads the same whether the blast hit it or fell short.
            adapters.log().info(String.format(java.util.Locale.ROOT, "FIGHTCRYSTAL damage refused cause=%s amount=%.3f",
                    event.getCause().name().toLowerCase(java.util.Locale.ROOT), event.getDamage()));
        }
    }

    /**
     * NO FIREBALL FROM THE FIGHT'S DRAGON (step F9; Ben: "Only the fireball"). Cancelled, and logged, for a fight's own
     * dragon only ({@code FightFixtures.onFireball}); any other dragon is left alone. The perched breath is not this
     * event and stays vanilla.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFightDragonFireball(com.destroystokyo.paper.event.entity.EnderDragonShootFireballEvent event) {
        fights.onFireball(event);
    }

    /** A STATIONARY MOB TARGETS NOTHING (step F6, {@code stationary: true}): any target set on it is refused. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onStationaryTarget(org.bukkit.event.entity.EntityTargetEvent event) {
        if (event.getTarget() != null
                && event.getEntity().getPersistentDataContainer().has(adapters.keys().mobStationary)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShieldedKnockback(EntityKnockbackEvent event) {
        if (!(event.getEntity() instanceof LivingEntity mob) || mob instanceof Player) return;
        if (adapters.shields().up(mob)) {
            event.setCancelled(true);
            adapters.log().info("SHIELD knockback cancelled mob=" + mob.getUniqueId() + " cause=" + event.getCause()
                    + " shield=up");
            return;
        }
        if (adapters.shields().suppressRider(mob, "vanilla knockback cause=" + event.getCause())) event.setCancelled(true);
    }

    /** Ranged: a frozen mob looses nothing -- a skeleton frozen mid-draw never fires. */
    @EventHandler
    public void onFrozenProjectileLaunch(ProjectileLaunchEvent event) {
        if (event.getEntity().getShooter() instanceof Entity shooter && isFrozen(shooter)) {
            event.setCancelled(true);
        }
    }

    /**
     * Mob scaling slice 2: a hostile mob's projectile carries its shooter's gear score from launch, so
     * the hit prices at the score it was FIRED at, even if the shooter is dead by impact (G10). HIGH and
     * ignoreCancelled: a frozen mob's cancelled shot (above, at NORMAL) is never stamped.
     *
     * <p>{@code ProjectileLaunchEvent} is raised for any projectile added to the world, not only a bow
     * draw, so this covers arrows, tridents, fireballs, wither skulls, shulker bullets, wind charges and
     * thrown potions alike. Evoker fangs and area clouds are not projectiles and are never stamped; they
     * resolve from their causing entity instead.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobProjectileLaunch(ProjectileLaunchEvent event) {
        // M24: a skeleton's or illusioner's arrow was built by ProjectileUtil.getMobArrow, whose
        // setBaseDamageFromMob adds difficultyId x 0.11 to the triangle's mode. Those two are its only
        // callers (AbstractSkeleton.getArrow, Illusioner.performRangedAttack), and the base is already set
        // when the arrow is added and this event fires (performRangedAttack: getArrow, then
        // Projectile$Delayed.spawn). Moved to NORMAL's base HERE (M24's reference; NORMAL is untouched),
        // because the hit is ceil(speed x base), and a ceiling cannot be reversed at impact. A pillager's
        // crossbow arrow is not built this way, and is left alone.
        if (event.getEntity() instanceof org.bukkit.entity.AbstractArrow arrow
                && (arrow.getShooter() instanceof org.bukkit.entity.AbstractSkeleton
                    || arrow.getShooter() instanceof org.bukkit.entity.Illusioner)) {
            arrow.setDamage(VanillaDifficulty.mobArrowBaseDamage(arrow.getDamage(), difficultyOf(arrow.getWorld())));
        }
        nameplates.stampProjectile(event.getEntity());
    }

    /** Creeper: detonation is an attack -- a frozen creeper does not explode (the per-tick fuse
        reset pauses the swell; this is the guaranteed no-boom backstop). */
    @EventHandler
    public void onFrozenExplosionPrime(ExplosionPrimeEvent event) {
        if (isFrozen(event.getEntity())) event.setCancelled(true);
    }

    /**
     * One of OUR creepers (the Phage) never explodes the vanilla way, and from step R3 it explodes OURS
     * (PLAN-dragon-mobs.md; the seat's ruling 21; {@link CustomCreeperGuard}, {@link MobBlaster}).
     *
     * <p>Vanilla's swell is still the fuse (the seat's ruling 20: Ben kept vanilla's numbers): it starts inside 3
     * blocks, cancels past 7 or out of sight, and fills in the mob's {@code fuse_ticks}. When it is full the server
     * fires this event. <b>The event is cancelled FIRST, always</b>, so there is never a vanilla explosion and never
     * block damage; a FROZEN Phage stops there (a frozen creeper does not explode, as {@link #onFrozenExplosionPrime}
     * already rules, and the order of two handlers at one priority is not ours to rely on); otherwise our
     * detonation runs in its place. Cancelled, the server resets the swell and clears the ignited flag
     * ({@code Creeper.explodeCreeper}, section 7 F-C), on a Phage our detonation has by then removed.
     *
     * <p>The per-prime {@code CREEPERGUARD prime cancelled} line is GONE (ruling 26, revisiting R1's ruling 15): the
     * detonation's own {@code BLAST} line is the witness now. A creeper of ours that authors no blast is still cancelled
     * and now says nothing.
     */
    @EventHandler
    public void onCustomCreeperPrime(ExplosionPrimeEvent event) {
        if (!(event.getEntity() instanceof org.bukkit.entity.Creeper creeper)) return;
        String mobId = creeper.getPersistentDataContainer().get(adapters.keys().mobId, PersistentDataType.STRING);
        if (!CustomCreeperGuard.refusesVanillaDetonation(true, mobId)) return;
        event.setCancelled(true);
        // THE BACKSTOP (the void implosion's Part C): a Phage blows only when OUR fuse (or the instrument's detonate)
        // raised this prime, through PhageFuser.detonate. Vanilla's swell can no longer reach one (its goal is gone, the
        // ignite refused), so a prime arriving any other way is named and refused, never a blast.
        if (!fuser.isRaising(creeper.getUniqueId())) {
            adapters.log().info("CREEPERGUARD prime refused mob=" + mobId + " id=" + creeper.getUniqueId()
                    + " (not raised by our fuse)");
            return;
        }
        if (isFrozen(creeper)) return;
        MobBlaster.detonate(creeper, mobId, nameplates.mobs(), mobElements, adapters);
    }

    /** Flint and steel or a fire charge cannot ignite one of our creepers ({@link CustomCreeperGuard}). */
    @EventHandler
    public void onCustomCreeperIgnite(com.destroystokyo.paper.event.entity.CreeperIgniteEvent event) {
        String mobId = event.getEntity().getPersistentDataContainer()
                .get(adapters.keys().mobId, PersistentDataType.STRING);
        if (event.isIgnited() && CustomCreeperGuard.refusesVanillaDetonation(true, mobId)) {
            event.setCancelled(true);
            adapters.log().info("CREEPERGUARD ignite cancelled mob=" + mobId + " id=" + event.getEntity().getUniqueId());
        }
    }

    /** Lightning cannot charge one of our creepers ({@link CustomCreeperGuard}). */
    @EventHandler
    public void onCustomCreeperPower(org.bukkit.event.entity.CreeperPowerEvent event) {
        String mobId = event.getEntity().getPersistentDataContainer()
                .get(adapters.keys().mobId, PersistentDataType.STRING);
        if (CustomCreeperGuard.refusesVanillaDetonation(true, mobId)) {
            event.setCancelled(true);
            adapters.log().info("CREEPERGUARD power cancelled mob=" + mobId + " id=" + event.getEntity().getUniqueId());
        }
    }

    /**
     * Movement suppression for the teleport class: an immobilized mob (Rooted OR Freeze) cannot
     * teleport away -- a frozen enderman stays put even when hit (getting hit is what triggers its
     * teleport). Only REAL (large) teleports are cancelled, so the immobilize's own sub-block anchor
     * corrections -- which also fire this event -- pass through and aren't self-cancelled.
     */
    @EventHandler
    public void onImmobilizedTeleport(EntityTeleportEvent event) {
        Location from = event.getFrom(), to = event.getTo();
        if (to == null) return;
        boolean immobilized = isImmobilized(event.getEntity());
        if (!from.getWorld().equals(to.getWorld())) {          // cross-world is always a real teleport
            if (immobilized) event.setCancelled(true);
            return;
        }
        double minSq = ImmobilizePhysics.MIN_TELEPORT * ImmobilizePhysics.MIN_TELEPORT;
        if (ImmobilizePhysics.suppressTeleport(immobilized, from.distanceSquared(to), minSq)) {
            event.setCancelled(true);
        }
    }

    /**
     * The source-level movement stop for immobilized mobs: veto the translation BEFORE it commits.
     * A strafing skeleton applies its move via deltaMovement during its own tick, after our per-tick
     * velocity-zero has run -- so the zero is stale and the move commits (the creep). Teleporting it
     * back after fights a lost battle (creep-then-snap). EntityMoveEvent fires before the move
     * applies and is source-agnostic (MoveControl, navigation, momentum all funnel through it), so
     * pinning the position here means the mob never moves -- zero creep, nothing to snap back from.
     *
     * This handler is on the hot path -- EntityMoveEvent fires for EVERY moving living entity every
     * tick -- so the bail-out is cheapest-first: a hasChangedPosition() field check, then an O(1)
     * concurrent-map get in isImmobilized() (on the small set of currently-immobilized mobs, not a
     * scan). Rotation-only moves are let through so the mob still turns to face and aim.
     */
    @EventHandler
    public void onImmobilizedMove(EntityMoveEvent event) {
        if (!event.hasChangedPosition()) return;         // cheapest: no translation -> nothing to veto (mob may still aim)
        if (!isImmobilized(event.getEntity())) return;   // O(1) map get on the immobilized set
        Location from = event.getFrom(), to = event.getTo();
        // Zero tolerance: veto ANY translation (keep from x/z, cap y so a hop can't rise, allow
        // falling). Keep the mob's INTENDED facing (to yaw/pitch) so a rooted archer still shoots.
        double[] fix = ImmobilizePhysics.correction(to.getX(), to.getY(), to.getZ(),
                from.getX(), from.getY(), from.getZ(), 0.0);
        if (fix != null) {
            event.setTo(new Location(to.getWorld(), fix[0], fix[1], fix[2], to.getYaw(), to.getPitch()));
        }
    }

    /** Frozen only: attack suppression is a Freeze mechanic. */
    private boolean isFrozen(Entity entity) {
        return adapters.freeze().isImmobilized(entity.getUniqueId());
    }

    /** Rooted OR Freeze: movement suppression (teleport) belongs to both immobilize configs. */
    private boolean isImmobilized(Entity entity) {
        return adapters.immobilize().isImmobilized(entity.getUniqueId())
                || adapters.freeze().isImmobilized(entity.getUniqueId());
    }
}
