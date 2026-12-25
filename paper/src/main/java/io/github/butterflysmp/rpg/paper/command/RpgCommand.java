package io.github.butterflysmp.rpg.paper.command;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AttackSpeed;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.ability.effect.DamagePayload;
import io.github.butterflysmp.rpg.core.combat.FireCadence;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.combat.ManaRegen;
import io.github.butterflysmp.rpg.core.combat.QuiverSize;
import io.github.butterflysmp.rpg.core.combat.ReloadTime;
import io.github.butterflysmp.rpg.core.combat.StatsSheetLines;
import io.github.butterflysmp.rpg.core.combat.StatsSheetValues;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.mob.GearScoreSource;
import io.github.butterflysmp.rpg.core.mob.MobDefinition;
import io.github.butterflysmp.rpg.core.mob.MobDimension;
import io.github.butterflysmp.rpg.core.mob.MobGearScore;
import io.github.butterflysmp.rpg.core.mob.MobRegistry;
import io.github.butterflysmp.rpg.core.mob.MobSeeding;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.enchant.EnchantLoreLines;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.ShieldDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ShieldRegistry;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.core.weapon.AccessoryRegistry;
import io.github.butterflysmp.rpg.core.accessory.AccessoryRefusals;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.LiveTargets;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.health.CritModifierItems;
import io.github.butterflysmp.rpg.paper.health.HealthRegenModifierItems;
import io.github.butterflysmp.rpg.paper.health.ManaRegenModifierItems;
import io.github.butterflysmp.rpg.paper.health.MobSpawner;
import io.github.butterflysmp.rpg.paper.health.QuiverSizeModifierItems;
import io.github.butterflysmp.rpg.paper.health.ReloadTimeModifierItems;
import io.github.butterflysmp.rpg.paper.hud.AccessorySheet;
import io.github.butterflysmp.rpg.paper.hud.StatsSheet;
import io.github.butterflysmp.rpg.paper.hud.StatsSheetProjection;
import io.github.butterflysmp.rpg.paper.health.HealthModifierItems;
import io.github.butterflysmp.rpg.paper.health.MobClassifier;
import io.github.butterflysmp.rpg.paper.health.MobNameplateManager;
import io.github.butterflysmp.rpg.paper.health.MobOrigin;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.paper.vault.VaultDevCommand;
import io.github.butterflysmp.rpg.paper.vault.VaultService;
import io.github.butterflysmp.rpg.paper.mining.MiningDevCommand;
import io.github.butterflysmp.rpg.paper.weapon.QuiverItems;
import io.github.butterflysmp.rpg.paper.mining.MiningService;
import io.github.butterflysmp.rpg.paper.weapon.AttackSpeedModifierItems;
import io.github.butterflysmp.rpg.paper.weapon.ClassDamageModifierItems;
import io.github.butterflysmp.rpg.paper.weapon.DashAim;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.ViewAim;
import io.github.butterflysmp.rpg.paper.weapon.WeaponClassLabel;
import io.github.butterflysmp.rpg.paper.weapon.WeaponDurability;
import io.github.butterflysmp.rpg.paper.weapon.ArmorItems;
import io.github.butterflysmp.rpg.paper.weapon.ShieldItems;
import io.github.butterflysmp.rpg.paper.weapon.ToolItems;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.paper.weapon.GearScoreDevCommand;
import io.github.butterflysmp.rpg.paper.weapon.GearScoreItems;
import io.github.butterflysmp.rpg.paper.weapon.GearRefresher;
import io.github.butterflysmp.rpg.storage.PlayerProfile;
import io.github.butterflysmp.rpg.core.progression.PlayerLevel;
import io.github.butterflysmp.rpg.core.vault.VaultShape;
import io.github.butterflysmp.rpg.core.progression.XpGrant;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Brigadier commands, registered through the plugin lifecycle manager.
 * NOT CommandExecutor. NOT onCommand. NOT plugin.yml commands: block.
 */
public final class RpgCommand {

    private RpgCommand() {}

    /**
     * The input Q7 is about. Lives HERE and not in {@code WeaponFire}, because {@code FireCadence}
     * is keyed by input and the funnel therefore needs no magic string -- the literal belongs where
     * the question is being asked.
     */
    private static final String RIGHT_CLICK = "right_click";

    /** How far /rpg apply's aim-ray reaches for a mob. Named, and within the 20-30 block ask. */
    private static final double TARGET_RANGE = 25.0;
    /** Hitbox inflation for the aim-ray -- a forgiving crosshair, since this is a dev tool. */
    private static final double TARGET_LENIENCE = 0.3;

    public static LiteralCommandNode<CommandSourceStack> build(AbilityRegistry registry,
                                                               AbilityService abilityService,
                                                               AdapterContext adapters,
                                                               ProfileService profiles,
                                                               WeaponRegistry weapons,
                                                               ShieldRegistry shields,
                                                               ArmorRegistry armor,
                                                               ToolRegistry tools,
                                                               io.github.butterflysmp.rpg.core.keyitem.KeyItemRegistry keyItems,
                                                               MobRegistry mobs,
                                                               MobNameplateManager nameplates,
                                                               ResourcePool resources,
                                                               FireCadence fireCadence,
                                                               VaultService vaults,
                                                               MiningService mining,
                                                               io.github.butterflysmp.rpg.paper.souls.SoulsService souls,
                                                               boolean devServer) {
        return Commands.literal("rpg")
                .then(Commands.literal("abilities")
                        // requires() gates the whole branch: an unpermitted sender
                        // cannot run it, and does not see it in tab completion.
                        .requires(source -> source.getSender().hasPermission(Permissions.ADMIN))
                        .executes(ctx -> {
                            ctx.getSource().getSender().sendMessage(
                                    Component.text("Loaded abilities: " + registry.size(),
                                            NamedTextColor.GOLD));
                            registry.all().forEach(a ->
                                    ctx.getSource().getSender().sendMessage(
                                            Component.text("  " + a.id() + " (" + a.element() + ")",
                                                    NamedTextColor.GRAY)));
                            return 1;
                        }))
                .then(Commands.literal("cast")
                        .requires(source -> source.getSender().hasPermission(Permissions.CAST))
                        .then(Commands.argument("ability", StringArgumentType.word())
                                // Suggest only what this caster can actually cast. A list that offers
                                // abilities that answer "not in your loadout" is worse than no list.
                                // Ruling 10: a dev player can cast ANY ability, so they are offered all
                                // of them; anyone else holding the node (requires, above), their cell's loadout.
                                .suggests((ctx, builder) -> {
                                    if (ctx.getSource().getExecutor() instanceof Player player) {
                                        if (player.hasPermission(Permissions.DEV)) {
                                            registry.all().forEach(a -> builder.suggest(a.id()));
                                        } else {
                                            adapters.stones().equippedFor(player.getUniqueId(), profiles.profile(player.getUniqueId()))
                                                    .ifPresent(loadout -> loadout.ids().forEach(builder::suggest));
                                        }
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    String id = StringArgumentType.getString(ctx, "ability");
                                    if (!(ctx.getSource().getExecutor() instanceof Player player)) {
                                        ctx.getSource().getSender().sendMessage(
                                                Component.text("Players only.", NamedTextColor.RED));
                                        return 0;
                                    }
                                    return cast(player, id, abilityService, adapters, profiles);
                                })))
                // Dev tooling, not a game mechanic: refill the caller's mana so testing a costed
                // trigger does not mean waiting out the regen between casts. NOT a fixed 60 seconds
                // since Stats Slice 2 -- both the ceiling and the rate are per player now, so the
                // wait depends on what the caller is wearing.
                .then(Commands.literal("mana")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .then(Commands.literal("refill")
                                .executes(ctx -> manaRefill(ctx, resources)))
                        // GATE-mana-battery MB3 (CC'S CALL, 2026-11-27): stage his mana at a figure, so a refill is read
                        // from a known start. ResourcePool.setCurrent, the reconcile pin's own call: it stamps this tick.
                        .then(Commands.literal("set")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> manaSet(ctx, resources,
                                                IntegerArgumentType.getInteger(ctx, "amount"))))))
                // GATE-strength SG1 (str/c, 2026-12-08): stage his Strength at a figure, at this tick, so the idle wait and
                // the refill are read from a known start. Dev tooling, mana set's twin.
                .then(Commands.literal("strength")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .then(Commands.literal("set")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> strengthSet(ctx, resources,
                                                IntegerArgumentType.getInteger(ctx, "amount"))))))
                // SOULS (the seat's S10, 2026-11-28): DEV SERVERS ONLY, for the gate. "rpg souls" prints current, max and
                // harvesting; "rpg souls set <n>" sets them, clamped to 0..max. Not a player feature. Gated as mining is.
                .then(Commands.literal("souls")
                        .requires(source -> MiningDevCommand.permitted(source.getSender().hasPermission(Permissions.DEV), devServer))
                        .executes(ctx -> soulsShow(ctx, souls))
                        .then(Commands.literal("set")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> soulsSet(ctx, souls,
                                                IntegerArgumentType.getInteger(ctx, "amount"))))))
                // THE CATALOGUE'S STAGING (the seat's brief K5, 2026-12-03): list, clear and add the executor's discoveries,
                // for a gate. DEV SERVERS ONLY and op, as souls and mining are: clear wipes a player's progress.
                .then(Commands.literal("catalogue")
                        .requires(source -> MiningDevCommand.permitted(source.getSender().hasPermission(Permissions.DEV), devServer))
                        .then(Commands.literal("list")
                                .executes(ctx -> io.github.butterflysmp.rpg.paper.catalogue.CatalogueDevCommand.list(ctx, adapters)))
                        .then(Commands.literal("clear")
                                .executes(ctx -> io.github.butterflysmp.rpg.paper.catalogue.CatalogueDevCommand.clear(ctx, adapters)))
                        .then(Commands.literal("add")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(ctx -> io.github.butterflysmp.rpg.paper.catalogue.CatalogueDevCommand.add(ctx,
                                                adapters, StringArgumentType.getString(ctx, "id"))))))
                .then(Commands.literal("give")
                        .requires(source -> source.getSender().hasPermission(Permissions.GIVE))
                        // ONE argument for both gear types rather than `give weapon|shield <id>`.
                        // Ids are unique across the two registries -- the boot warns if they ever
                        // are not -- so a second literal would only make the command longer to
                        // type. The argument keeps its "weapon" name so existing muscle memory and
                        // any scripted use keep working; it is the id of any gear we can mint.
                        .then(Commands.argument("weapon", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    weapons.all().forEach(w -> builder.suggest(w.id()));
                                    shields.all().forEach(s -> builder.suggest(s.id()));
                                    armor.all().forEach(a -> builder.suggest(a.id()));
                                    tools.all().forEach(t -> builder.suggest(t.id()));
                                    adapters.accessories().registry().all()
                                            .forEach(a -> builder.suggest(a.id()));
                                    keyItems.all().forEach(k -> builder.suggest(k.id()));   // E3: the Eye of Enderman
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    String id = StringArgumentType.getString(ctx, "weapon");
                                    if (!(ctx.getSource().getExecutor() instanceof Player player)) {
                                        ctx.getSource().getSender().sendMessage(
                                                Component.text("Players only.", NamedTextColor.RED));
                                        return 0;
                                    }
                                    return give(player, id, weapons, shields, armor, tools, keyItems, adapters);
                                })))
                // Force a lore/display refresh of everything you are carrying, without relogging.
                // Join already does this; this is the same call for the case where reconnecting is
                // the slow way round. Dev-gated: it is a content-iteration instrument, and it
                // rewrites items in your inventory.
                .then(Commands.literal("refresh")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> {
                            if (!(ctx.getSource().getExecutor() instanceof Player player)) {
                                ctx.getSource().getSender().sendMessage(
                                        Component.text("Players only.", NamedTextColor.RED));
                                return 0;
                            }
                            return refresh(player, weapons, shields, armor, tools, adapters);
                        }))
                // Durability dev instruments. /rpg repair stands in for a real repair economy
                // (anvil UI, materials); /rpg durability is the WEAR SOURCE this pass needs, since
                // nothing wears items in play yet -- auto-wear is Pass 2's balance question. It is
                // also what finally makes #12's deferred step-9 clamp boot-witnessable.
                //
                // The <amount> bounds are a correctness guard, not tidiness. Durability.wear is
                // overflow-hardened by its long widening; Durability.repair is NOT, and a negative
                // amount there is current - (-n) == current + n, which overflows int and lands on a
                // full repair. Bounding the arg keeps that guard out of the pure kernel. `set`
                // takes integer(0) because 0 is meaningful there -- it IS fully repaired.
                .then(Commands.literal("repair")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> durability(ctx, adapters, DurabilityOp.SET, 0)))
                .then(Commands.literal("durability")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .then(Commands.literal("damage")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> durability(ctx, adapters, DurabilityOp.DAMAGE,
                                                IntegerArgumentType.getInteger(ctx, "amount")))))
                        .then(Commands.literal("repair")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> durability(ctx, adapters, DurabilityOp.REPAIR,
                                                IntegerArgumentType.getInteger(ctx, "amount")))))
                        .then(Commands.literal("set")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> durability(ctx, adapters, DurabilityOp.SET,
                                                IntegerArgumentType.getInteger(ctx, "amount"))))))
                // The enchant dev instrument. This pass's /rpg durability: the per-instance ROLL
                // and the enchant TABLE that will eventually put enchants on items do not exist
                // yet, so this stands in for both, exactly as /rpg durability stood in for auto-wear.
                //
                // <slot> and <candidate> are bounded HERE and deliberately NOT in EnchantState:
                // fixed-3-versus-rolled-1-3 is the roster pass's decision, so the kernel stays
                // uncapped and the provisional limit sits at the reachable surface. <level> takes
                // its bound from the core constant, so the command and the model cannot drift.
                //
                // Every branch re-mints the item rather than patching its lore. That is what makes
                // the enchant block impossible to double, and it means every use of this command
                // exercises the carry-forward -- the invariant this whole pass exists to protect
                // gets hammered on every edit instead of being checked once at login.
                .then(Commands.literal("enchant")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .then(Commands.literal("show")
                                .executes(ctx -> enchant(ctx, adapters, weapons, shields, armor, tools, EnchantOp.SHOW, 0, 0, 0, null)))
                        .then(Commands.literal("pool")
                                .executes(ctx -> enchant(ctx, adapters, weapons, shields, armor, tools, EnchantOp.POOL, 0, 0, 0, null)))
                        // Dev tally of the held gear's roll (2026-11-23): <count> rolls, each slot's 0..4 counts. 1..10000.
                        .then(Commands.literal("rollstats")
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 10000))
                                        .executes(ctx -> enchant(ctx, adapters, weapons, shields, armor, tools, EnchantOp.ROLLSTATS,
                                                0, 0, IntegerArgumentType.getInteger(ctx, "count"), null))))
                        .then(Commands.literal("clear")
                                .executes(ctx -> enchant(ctx, adapters, weapons, shields, armor, tools, EnchantOp.CLEAR, 0, 0, 0, null)))
                        .then(Commands.literal("candidate")
                                .then(Commands.argument("slot", IntegerArgumentType.integer(0, MAX_DEV_SLOT))
                                        .then(Commands.argument("enchant", StringArgumentType.word())
                                                .suggests((ctx, builder) -> {
                                                    adapters.enchants().all().forEach(e -> builder.suggest(e.id()));
                                                    return builder.buildFuture();
                                                })
                                                .executes(ctx -> enchant(ctx, adapters, weapons, shields, armor, tools, EnchantOp.CANDIDATE,
                                                        IntegerArgumentType.getInteger(ctx, "slot"), 0, 0,
                                                        StringArgumentType.getString(ctx, "enchant"))))))
                        .then(Commands.literal("level")
                                .then(Commands.argument("slot", IntegerArgumentType.integer(0, MAX_DEV_SLOT))
                                        .then(Commands.argument("candidate", IntegerArgumentType.integer(0, MAX_DEV_CANDIDATE))
                                                .then(Commands.argument("level", IntegerArgumentType.integer(0, EnchantState.MAX_LEVEL))
                                                        .executes(ctx -> enchant(ctx, adapters, weapons, shields, armor, tools, EnchantOp.LEVEL,
                                                                IntegerArgumentType.getInteger(ctx, "slot"),
                                                                IntegerArgumentType.getInteger(ctx, "candidate"),
                                                                IntegerArgumentType.getInteger(ctx, "level"), null))))))
                        .then(Commands.literal("active")
                                .then(Commands.argument("slot", IntegerArgumentType.integer(0, MAX_DEV_SLOT))
                                        .then(Commands.argument("candidate", IntegerArgumentType.integer(0, MAX_DEV_CANDIDATE))
                                                .executes(ctx -> enchant(ctx, adapters, weapons, shields, armor, tools, EnchantOp.ACTIVE,
                                                        IntegerArgumentType.getInteger(ctx, "slot"),
                                                        IntegerArgumentType.getInteger(ctx, "candidate"), 0, null)))))
                        // Its own literal rather than `active <slot> none`: closed arity, no string
                        // parsing, and no "none" that could collide with an enchant id.
                        .then(Commands.literal("deactivate")
                                .then(Commands.argument("slot", IntegerArgumentType.integer(0, MAX_DEV_SLOT))
                                        .executes(ctx -> enchant(ctx, adapters, weapons, shields, armor, tools, EnchantOp.DEACTIVATE,
                                                IntegerArgumentType.getInteger(ctx, "slot"), 0, 0, null)))))
                // A dev instrument: apply any loaded status, at any stack count and duration,
                // to the mob you are aiming at -- bypassing the class/element/kit gate, which is
                // exactly why it is DEV-gated. It reuses the same applyStatus seam an ability
                // uses, so what it tests is what an ability triggers.
                .then(Commands.literal("apply")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .then(Commands.argument("status", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    adapters.statuses().all().forEach(s -> builder.suggest(s.id()));
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> apply(ctx, adapters, null, null))
                                .then(Commands.argument("duration", IntegerArgumentType.integer(1, 12000))
                                        .executes(ctx -> apply(ctx, adapters,
                                                IntegerArgumentType.getInteger(ctx, "duration"), null))
                                        .then(Commands.argument("stacks", IntegerArgumentType.integer(1, ApplyArgs.MAX_STACKS))
                                                .executes(ctx -> apply(ctx, adapters,
                                                        IntegerArgumentType.getInteger(ctx, "duration"),
                                                        IntegerArgumentType.getInteger(ctx, "stacks")))))))
                // Dev instruments for the custom-health phase: drive the player's OWN custom HP so
                // the heart bar can be witnessed before the damage system (next phase) exists. They
                // mutate through CombatantStats -- the same observable path the popup hooks later --
                // never a side door that skips the seam. DEV-gated, like /rpg apply.
                .then(Commands.literal("damage")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                .executes(ctx -> damageSelf(ctx, adapters))))
                .then(Commands.literal("heal")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                .executes(ctx -> healSelf(ctx, adapters))))
                // Mint a health_boost_TEMP into your inventory to prove the equip/unequip modifier
                // lifecycle: hold it -> max rises (headroom), drop/clear/swap -> max falls (clamp).
                .then(Commands.literal("healthboost")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> healthBoost(ctx, adapters, null))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                .executes(ctx -> healthBoost(ctx, adapters,
                                        IntegerArgumentType.getInteger(ctx, "amount")))))
                // Spawn a custom OR vanilla mob, optionally at a chosen gear score: the mob analogue of
                // /rpg give <weapon>. Dev-gated, because spawning a 12,500-HP Warden on demand is a test
                // instrument, not a player verb. Custom ids resolve first; a custom id that shadows a
                // vanilla name wins. [gs] is 1..500 (M20) and is refused for a passive mob (M7).
                .then(Commands.literal("spawn")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .then(Commands.argument("mob", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    mobs.all().forEach(m -> builder.suggest(m.id()));
                                    for (EntityType type : EntityType.values()) {
                                        if (type.isAlive() && type != EntityType.PLAYER && type.isSpawnable()) {
                                            builder.suggest(type.getKey().getKey());
                                        }
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> spawnFromCommand(ctx, mobs, adapters, null, null))
                                // A STAGED mob at a chosen stage (PLAN-dragon-mobs.md step R1):
                                // /rpg spawn phage stage 3 [gs]. A literal, not a bare second number, because
                                // [gs] is already a bare number and "phage 3" would be ambiguous. The range is
                                // the MOB'S stage count, checked in spawnMob; Brigadier only bounds it below.
                                .then(Commands.literal("stage")
                                        .then(Commands.argument("stage", IntegerArgumentType.integer(1))
                                                .executes(ctx -> spawnFromCommand(ctx, mobs, adapters, null,
                                                        IntegerArgumentType.getInteger(ctx, "stage")))
                                                .then(Commands.argument("gs",
                                                                IntegerArgumentType.integer(MobGearScore.MIN, MobGearScore.CAP))
                                                        .executes(ctx -> spawnFromCommand(ctx, mobs, adapters,
                                                                IntegerArgumentType.getInteger(ctx, "gs"),
                                                                IntegerArgumentType.getInteger(ctx, "stage"))))))
                                .then(Commands.argument("gs",
                                                IntegerArgumentType.integer(MobGearScore.MIN, MobGearScore.CAP))
                                        .executes(ctx -> spawnFromCommand(ctx, mobs, adapters,
                                                IntegerArgumentType.getInteger(ctx, "gs"), null)))))
                // Read the looked-at mob: its hostility, stored gear score, the score its position
                // WOULD roll, its custom HP, and its VANILLA attributes. The last line is what lets a gate
                // check "x5" against a printed number rather than a remembered one, and check M9 (the
                // vanilla MAX_HEALTH attribute still reads vanilla).
                .then(Commands.literal("mobinfo")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> mobInfo(ctx, adapters, mobs)))
                // Toggle the MOBSEED / MOBREMOVE log lines -- the witness that a gear score survived a
                // REAL unload (gate row G12), not a mob that never left. MOBHIT, MOBHEAL and PLAYERHIT
                // ride the same switch.
                .then(Commands.literal("mobtrace")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> {
                            boolean on = nameplates.toggleTrace();
                            ctx.getSource().getSender().sendMessage(Component.text(
                                    "Mob trace " + (on ? "ON" : "OFF")
                                            + " (MOBSEED / MOBREMOVE / MOBHIT / MOBHEAL / PLAYERHIT / DOTTICK in the log).",
                                    NamedTextColor.GREEN));
                            return 1;
                        }))
                // Mint an attack_speed_boost_TEMP. The attack-speed stat bases at 1.0 and no content
                // grants a bonus yet, so without this the feature is invisible at boot: hold it and a
                // basic attack's cooldown scales (10 ticks -> 5 at +1.0), drop it and the cadence
                // returns. An ability's cooldown is deliberately unaffected.
                .then(Commands.literal("attackspeed")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> attackSpeedBoost(ctx, adapters, null))
                        .then(Commands.argument("bonus", DoubleArgumentType.doubleArg(0.0, 20.0))
                                .executes(ctx -> attackSpeedBoost(ctx, adapters,
                                        DoubleArgumentType.getDouble(ctx, "bonus")))))
                // Mint the two crit fixtures. Crit chance bases at 0.15 and crit damage at 1.0, and no
                // content grants either, so without these the boot can only witness the BASE rate and
                // never "gear can modify it". Two commands, not one, because the two stats move
                // independently -- that independence is the thing being demonstrated.
                .then(Commands.literal("critchance")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> critBoost(ctx, adapters, null, true))
                        // GATE-souls SO7 (CC'S CALL, 2026-11-28): the floor is -1.0, so a fixture can STAGE the crit away
                        // (base + every source - 1, clamped by Crit.chance to 0 for any total up to 1). Dev tooling only;
                        // nothing a player holds can carry a negative chance.
                        .then(Commands.argument("bonus", DoubleArgumentType.doubleArg(-1.0, 1.0))
                                .executes(ctx -> critBoost(ctx, adapters,
                                        DoubleArgumentType.getDouble(ctx, "bonus"), true))))
                .then(Commands.literal("critdamage")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> critBoost(ctx, adapters, null, false))
                        .then(Commands.argument("bonus", DoubleArgumentType.doubleArg(0.0, 20.0))
                                .executes(ctx -> critBoost(ctx, adapters,
                                        DoubleArgumentType.getDouble(ctx, "bonus"), false))))
                // Mint a health_regen_boost_TEMP. The regen stat bases at 0.2 HP/s and no content
                // grants a bonus yet, so without this a boot can witness the BASE rate and the
                // saturation window but never "gear can modify it" -- the reconcile surface would go
                // unwitnessed, provable only by unit test. Hold it and the rate goes 0.2 -> 1.0 HP/s;
                // drop it and it returns within a tick of the reconcile loop.
                .then(Commands.literal("healthregen")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> healthRegenBoost(ctx, adapters, null))
                        .then(Commands.argument("bonus", DoubleArgumentType.doubleArg(0.0, 100.0))
                                .executes(ctx -> healthRegenBoost(ctx, adapters,
                                        DoubleArgumentType.getDouble(ctx, "bonus")))))
                // The stat sheet: the eight build stats, read-only, self-only. The ONE player-facing
                // command in this arc -- everything else here is a dev instrument -- so it is gated
                // on its own node, granted to everyone (cast's is op-only since 2026-12-24).
                //
                // SELF-ONLY, and that is a threading decision rather than a scope one. Stat.modifiers
                // is a plain LinkedHashMap and Stat.value() iterates it; only the outer states map is
                // concurrent. Reading YOUR OWN stats runs on your own region thread, which is the
                // same thread your reconcile loop runs on, so nothing can mutate underneath. Reading
                // ANOTHER player's would iterate maps their loop mutates on their region thread four
                // times a second -- a ConcurrentModificationException out of a command, or a torn
                // sum, across eight lines. A <player> argument needs a region hop first.
                .then(Commands.literal("stats")
                        .requires(source -> source.getSender().hasPermission(Permissions.STATS))
                        .executes(ctx -> stats(ctx, adapters, weapons, resources, profiles)))
                // *** /rpg playerxp <add|set> <player> <amount> <levels|xp> -- OPERATOR TOOLING. ***
                //
                // Permissions.DEV, which is `default: op` in paper-plugin.yml. Ben ruled "op-gated,
                // unlike /menu"; DEV is this project's spelling of that, and it already carries the
                // "a dev instrument, not a game feature" line this wants.
                //
                // THE ARITHMETIC IS NOT HERE. XpGrant resolves all four combinations in core; this
                // parses, calls it, and prints. That split is why the levels/xp translation and the
                // negative refusal have unit rows at all.
                //
                // *** IT MOVES THE LEVEL AND NOT THE VANILLA BAR, AND THE HELP TEXT SAYS SO. ***
                // It writes the profile directly, so it raises no PlayerExpChangeEvent and never
                // touches the vanilla wallet. An operator who grants themselves 5,000 and watches
                // the XP bar sit still will otherwise report it as a bug.
                .then(Commands.literal("playerxp")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> playerXpUsage(ctx))
                        .then(Commands.literal("add")
                                .executes(ctx -> playerXpUsage(ctx))
                                .then(playerXpTarget(XpGrant.Op.ADD, profiles)))
                        .then(Commands.literal("set")
                                .executes(ctx -> playerXpUsage(ctx))
                                .then(playerXpTarget(XpGrant.Op.SET, profiles))))
                // *** /rpg gearscore <show|set|clear> -- SLICE 12's ONLY WITNESS. ***
                //
                // Permissions.DEV, like playerxp and vault. `set` multiplies a weapon's damage by up
                // to 5x on whatever the player is holding, which is a damage cheat ungated -- a
                // narrower exposure than the vault's item duplicator, the same kind, the same node.
                // GearScoreWiringSignatureTest asserts this gate.
                //
                // WITHOUT THESE THREE, NOT ONE GATE ROW IN THE SLICE IS STAGEABLE. Every claim is
                // about a real ItemStack with a real PDC integer, and no unit test in any module can
                // build one -- there is no MockBukkit. Worse, two of the rows need states no
                // acquisition path can now produce: a CHOSEN pair of scores on one definition (the
                // roll bands on the average, so it cannot be asked for one) and an item with NO STAMP
                // AT ALL (nothing mints unstamped gear any more). `set` and `clear` are those two.
                //
                // The score argument is bounded by GearScore's own constants rather than by literals,
                // so Brigadier's refusal cannot drift from the arithmetic -- the same rule the vault's
                // page and slot arguments follow through VaultShape.
                .then(Commands.literal("gearscore")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(GearScoreDevCommand::usage)
                        .then(Commands.literal("show")
                                .executes(ctx -> GearScoreDevCommand.show(ctx, adapters)))
                        .then(Commands.literal("clear")
                                .executes(ctx -> GearScoreDevCommand.clear(ctx, adapters,
                                        gearScoreRemint(weapons, shields, armor, tools))))
                        .then(Commands.literal("set")
                                .executes(GearScoreDevCommand::usage)
                                .then(Commands.argument("score", IntegerArgumentType.integer(
                                                GearScore.MIN, GearScore.HARD_CAP))
                                        .executes(ctx -> GearScoreDevCommand.set(ctx, adapters,
                                                gearScoreRemint(weapons, shields, armor, tools),
                                                IntegerArgumentType.getInteger(ctx, "score"))))))
                // *** /rpg vault <dump|store|take> -- OPERATOR TOOLING, AND PR 1's ONLY WITNESS. ***
                //
                // Permissions.DEV, like playerxp, and for a sharper reason: `store` takes an item
                // out of the world into a file and `take` puts one back. Ungated that is an item
                // duplicator. VaultWiringSignatureTest asserts this gate.
                //
                // THE SCREEN DOES NOT EXIST YET. PR 1 ships the storage layer with no player-visible
                // change, so without these three the PDC round trip and the shutdown flush would be
                // witnessable only by a unit test that CANNOT BE WRITTEN -- encoding an ItemStack
                // needs Bukkit.getUnsafe() and there is no MockBukkit. This is what makes PR 1's
                // gate block non-empty.
                //
                // PAGES ARE 1-BASED AS TYPED AND ZERO-BASED IN STORAGE, converted at this seam and
                // nowhere else -- the same split PageMath states, for the same reason.
                .then(Commands.literal("vault")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(VaultDevCommand::usage)
                        .then(Commands.literal("dump")
                                .executes(ctx -> VaultDevCommand.dump(ctx, vaults)))
                        .then(Commands.literal("store")
                                .executes(VaultDevCommand::usage)
                                .then(vaultCell((ctx, page, slot) ->
                                        VaultDevCommand.store(ctx, vaults, page, slot))))
                        .then(Commands.literal("take")
                                .executes(VaultDevCommand::usage)
                                .then(vaultCell((ctx, page, slot) ->
                                        VaultDevCommand.take(ctx, vaults, page, slot)))))
                // *** /rpg mining -- Mining slice 1's dev commands (PLAN-mining.md 5.4). ***
                //
                // Permissions.DEV AND the dev-server marker (the seat's ruling, 2026-11-14, PLAN
                // section 2), on the line after the literal, so the whole branch is gated: off a dev
                // server it is absent (MiningDevCommand.permitted says why). MiningWiringSignatureTest
                // asserts it.
                .then(Commands.literal("mining")
                        .requires(source -> MiningDevCommand.permitted(source.getSender().hasPermission(Permissions.DEV), devServer))
                        .executes(MiningDevCommand::usage)
                        .then(Commands.literal("place")
                                .executes(MiningDevCommand::usage)
                                .then(Commands.argument("ore", StringArgumentType.word())
                                        .executes(MiningDevCommand::usage)
                                        .then(Commands.argument("size", StringArgumentType.word())
                                                .executes(ctx -> MiningDevCommand.place(ctx, mining,
                                                        StringArgumentType.getString(ctx, "ore"),
                                                        StringArgumentType.getString(ctx, "size"))))))
                        .then(Commands.literal("remove")
                                .executes(ctx -> MiningDevCommand.remove(ctx, mining)))
                        .then(Commands.literal("regrow")
                                .executes(ctx -> MiningDevCommand.regrow(ctx, mining)))
                        .then(Commands.literal("trace")
                                .executes(ctx -> MiningDevCommand.trace(ctx, mining)))
                        // S2 (the seat's ruling 7): force the caller's patch at the looked-at slot to a
                        // size. Inside the mining branch, so the branch's Permissions.DEV gates it.
                        .then(Commands.literal("roll")
                                .executes(MiningDevCommand::usage)
                                .then(Commands.argument("size", StringArgumentType.word())
                                        .executes(ctx -> MiningDevCommand.roll(ctx, mining,
                                                StringArgumentType.getString(ctx, "size")))))
                        .then(Commands.literal("pack")
                                .executes(ctx -> MiningDevCommand.pack(ctx, mining))))
                // Mint a mana_regen_boost_TEMP. Same reason as the health-regen fixture: no content
                // grants mana regen yet, so without this the reconcile surface is provable only by
                // unit test. Hold it and a bare bar fills in ~50s instead of 100; drop it and the rate
                // returns within a tick.
                //
                // It is also how the boot gate witnesses the PIN, which is the discriminating check
                // for this slice: cast to empty, wait, THEN equip -- mana must not jump.
                .then(Commands.literal("manaregen")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> manaRegenBoost(ctx, adapters, resources, null))
                        .then(Commands.argument("bonus", DoubleArgumentType.doubleArg(0.0, 100.0))
                                .executes(ctx -> manaRegenBoost(ctx, adapters, resources,
                                        DoubleArgumentType.getDouble(ctx, "bonus")))))
                // Mint a quiver_size_boost. NOT a _TEMP: it moves quiver size by any amount, without an
                // enchant (Expanded Quiver's leggings are the only other source, and are not rollable).
                // See QuiverSizeModifierItems.
                //
                // IT SIZES THE PLAYER'S QUIVER, a bow's (2026-12-07): held or worn, his size follows at the
                // next gear reconcile (5 ticks at most), with nothing to fire; put away, the refill pass
                // removes the arrows that no longer fit within a tick of that (2026-12-23). A crossbow's
                // MAGAZINE does not read it: that size is the authored rounds and its own Extended Mag, as of
                // its last write.
                //
                // The upper bound is 200 rather than 100 so the resolved value can be driven past
                // every authored capacity in content/ if a later row wants that.
                .then(Commands.literal("quiversize")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> quiverSizeBoost(ctx, adapters, weapons, null))
                        .then(Commands.argument("bonus", DoubleArgumentType.doubleArg(0.0, 200.0))
                                .executes(ctx -> quiverSizeBoost(ctx, adapters, weapons,
                                        DoubleArgumentType.getDouble(ctx, "bonus")))))
                // SET THE HELD QUIVER WEAPON'S LOADED ROUNDS (the seat's follow-up 2(c), 2026-11-22). Dev server only,
                // as /rpg mining is: a player-facing build must not hand out rounds. It exists so a gate can stage a
                // quiver at 1 round (the mirror's LAST arrow) or at 0 (the empty quiver) without prompting a shot per
                // round. A magazine's write is QuiverItems.setLoaded, the one door that writes AND re-renders, so it clamps to
                // the capacity; the mirror is redrawn from it at once. With a bow it is his quiver, which then refills by itself.
                .then(Commands.literal("rounds")
                        .requires(source -> MiningDevCommand.permitted(source.getSender().hasPermission(Permissions.DEV), devServer))
                        .then(Commands.argument("count", IntegerArgumentType.integer(0, 99))
                                .executes(ctx -> setRounds(ctx, adapters, weapons,
                                        IntegerArgumentType.getInteger(ctx, "count")))))
                // Mint a reload_time_boost. NOT a _TEMP, same reason as quiversize.
                //
                // THE RANGE IS SIGNED, AND THAT IS THE POINT. Positive ticks mean a SLOWER reload,
                // so reload-SPEED gear carries a negative -- ruled by the operator, and the reason
                // ReloadTime.declares gates on != NONE instead of the > NONE every sibling uses.
                // A bound of 0.0 here would have made the useful direction undrivable from the one
                // instrument that exists.
                //
                // The DEFAULT adds (+14 -> 48) because no reducing default is collision-free at base
                // 34: every candidate lands on an authored number, and the only survivor (-17)
                // resolves to 17, the bonus itself. A negative must therefore be typed by hand, and
                // the row that does it has to read the resolved value rather than assume it -- which
                // the message below prints.
                .then(Commands.literal("reloadtime")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> reloadTimeBoost(ctx, adapters, weapons, null))
                        .then(Commands.argument("bonus", DoubleArgumentType.doubleArg(-200.0, 200.0))
                                .executes(ctx -> reloadTimeBoost(ctx, adapters, weapons,
                                        DoubleArgumentType.getDouble(ctx, "bonus")))))
                // /rpg drawsound WAS HERE AND WAS DELETED ON ITS OWN TRIGGER, 2026-09-14, in the
                // same commit that ruled block.note_block.hat -- which is what the trigger said, in
                // three places. PlumeDraw.TICK_SOUND is a constant again.
                //
                // The account, the measured eight-candidate list and the cost of not having it any
                // more are in GATE-plume-draw.md. This is the pointer.
                // Q7'S INSTRUMENT. Read the held-right-click cadence and CLEAR the sample.
                //
                // No argument: the input is right_click because that is the question Q7 asks, and
                // keeping the string here rather than in WeaponFire is deliberate -- the recorder is
                // keyed by input so the funnel needs no magic string, and the literal lives where
                // the question is being asked.
                //
                // PRINT AND CLEAR, so a second run cannot silently report the first run's numbers.
                .then(Commands.literal("firerate")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> fireRate(ctx, weapons, fireCadence, adapters.log())))
                // Mint a class_damage_boost_TEMP. The class-damage stat bases at 0 and no content
                // grants it yet, so without this the feature is invisible at boot: hold a MATCHING
                // weapon and every direct damage effect gains the bonus (the staff's literal bolt
                // included), swap to another class and the same worn item goes inert.
                .then(Commands.literal("classdamage")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .then(Commands.argument("class", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    for (WeaponClass c : WeaponClass.values()) {
                                        builder.suggest(c.name().toLowerCase(Locale.ROOT));
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> classDamageBoost(ctx, adapters,
                                        StringArgumentType.getString(ctx, "class"), null))
                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(-20.0, 100.0))
                                        .executes(ctx -> classDamageBoost(ctx, adapters,
                                                StringArgumentType.getString(ctx, "class"),
                                                DoubleArgumentType.getDouble(ctx, "amount"))))))
                // max_summons (the Summoner slice, PR 1, 2026-11-24): read it, override its BASE (the selftest's cap
                // row stages 0), or reset the base to Ben's default. The reply is the effective value the cast reads.
                .then(Commands.literal("maxsummons")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .executes(ctx -> maxSummons(ctx, profiles, adapters, armor, null, false))
                        .then(Commands.literal("reset")
                                .executes(ctx -> maxSummons(ctx, profiles, adapters, armor, null, true)))
                        .then(Commands.argument("base", IntegerArgumentType.integer(0, 64))
                                .executes(ctx -> maxSummons(ctx, profiles, adapters, armor,
                                        IntegerArgumentType.getInteger(ctx, "base"), true))))
                // Damage/heal the LOOKED-AT mob's custom health, through the same observable store path
                // the nameplate hooks -- so the mob nameplate's HP-change update is witnessable this
                // phase (the real damage system, which would drive mob HP for real, is a later phase).
                .then(Commands.literal("mobdamage")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                .executes(ctx -> mobMutate(ctx, adapters, nameplates, false))))
                .then(Commands.literal("mobheal")
                        .requires(source -> source.getSender().hasPermission(Permissions.DEV))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                .executes(ctx -> mobMutate(ctx, adapters, nameplates, true))))
                .build();
    }

    /**
     * Damage or heal the mob the player is aiming at, on its custom health. Reuses the /rpg apply
     * aim-ray. DAMAGE routes through the REAL combat path -- {@code BukkitCombatant.applyDamage},
     * the same entry point abilities use -- so the command exercises it (flash, aggro, and the
     * {@code HealthChange} seam) exactly the way /rpg apply exercises {@code applyStatus}. HEAL stays
     * on {@code CombatantStats.heal} directly, but <b>the reason changed in Stats Slice 1 and the old
     * one is now false</b>: {@code applyHeal} was vanilla-only and would not have touched custom HP at
     * all. It now routes to the same store. What it cannot do is CREDIT anyone -- the port takes only
     * an amount, no {@code sourceId}, so it self-attributes -- and this command exists to prove a
     * player-driven heal reaches the plate. So the direct call is now about attribution, not reach.
     *
     * Ensures the target is nameplated first via {@code onMobAppear} -- which is register-if-absent, so
     * re-calling it each cast leaves an existing plate (and its version) untouched. The seam always
     * fires, but {@code MobNameplateManager.onChange} no-ops for a mob that was never nameplated, so
     * without this the HP change would drain the store yet never reach the plate.
     */
    private static int mobMutate(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                                 MobNameplateManager nameplates, boolean heal) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        double amount = IntegerArgumentType.getInteger(ctx, "amount");
        Location eye = player.getEyeLocation();
        adapters.scheduler().onRegion(eye, () -> {
            RayTraceResult hit = player.getWorld().rayTraceEntities(
                    eye, eye.getDirection(), TARGET_RANGE, TARGET_LENIENCE,
                    LiveTargets::isLiveMob);
            LivingEntity target = hit == null ? null : LiveTargets.resolve(hit.getHitEntity());
            if (target == null) {
                player.sendMessage(Component.text("Look at a mob.", NamedTextColor.RED));
                return;
            }
            UUID id = target.getUniqueId();
            CombatantStats stats = adapters.stats();
            // Track AND nameplate the target (idempotent) so the seam fire actually reaches the plate.
            // THROUGH THE ONE SEED, never a bootstrap of its own: this used to call bootstrapIfAbsent
            // with the raw vanilla attributes, a second seed path that bypassed MobSeeding -- harmless
            // only while the add event always seeded first, and under mob scaling it would have seeded
            // an UNSCALED mob whenever it did not (PLAN-mob-scaling.md §6 F2). onMobAppear seeds
            // opt-out-agnostically, so an opted-out mob is still tracked here.
            nameplates.onMobAppear(target);
            if (!stats.tracks(id)) {
                player.sendMessage(Component.text("That mob is not tracked.", NamedTextColor.RED));
                return;
            }
            if (heal) {
                stats.heal(id, amount, player.getUniqueId(), true);   // seam directly, to CREDIT the player
                player.sendMessage(Component.text("%s healed: %.0f/%.0f custom HP".formatted(
                        target.getType().name(), stats.current(id), stats.max(id)), NamedTextColor.GREEN));
                return;
            }
            // THE REPLY IS THE STORE'S READING, NOT AN ESTIMATE (GATE-fight-site.md). applyDamage lands a tick later and
            // may be refused by a gate (the fight's Mage) or reduced by a defence, so a figure computed here, before it,
            // printed 1450/1500 for a hit the Mage's gate refused (GATE-fight-mage.md MG2, MG4). The reply waits until
            // the hit has landed and reads the store; a target the hit killed is no longer tracked, and says so.
            BukkitCombatant.of(target, adapters).handle().applyDamage(amount, player.getUniqueId());
            String type = target.getType().name();
            adapters.scheduler().onRegionLater(target.getLocation(), () -> player.sendMessage(Component.text(
                    stats.tracks(id)
                            ? "%s damaged: %.0f/%.0f custom HP".formatted(type, stats.current(id), stats.max(id))
                            : "%s damaged: no longer tracked (it died)".formatted(type),
                    NamedTextColor.GREEN)), MOB_DAMAGE_REPLY_DELAY_TICKS);
        });
        return 1;
    }

    /** The mobdamage reply waits this long: the hit lands on the next tick, and the reply reads the store after it. */
    static final int MOB_DAMAGE_REPLY_DELAY_TICKS = 2;

    /** Damage the calling player's OWN custom health, through the observable store path. Heart bar follows. */
    private static int damageSelf(CommandContext<CommandSourceStack> ctx, AdapterContext adapters) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        double amount = IntegerArgumentType.getInteger(ctx, "amount");
        CombatantStats stats = adapters.stats();
        UUID id = player.getUniqueId();
        if (!stats.tracks(id)) stats.register(id, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.damage(id, amount, id, true);
        player.sendMessage(Component.text("Custom HP: %.0f/%.0f".formatted(stats.current(id), stats.max(id)),
                NamedTextColor.GREEN));
        return 1;
    }

    /** Heal the calling player's OWN custom health (capped at max), through the observable store path. */
    private static int healSelf(CommandContext<CommandSourceStack> ctx, AdapterContext adapters) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        double amount = IntegerArgumentType.getInteger(ctx, "amount");
        CombatantStats stats = adapters.stats();
        UUID id = player.getUniqueId();
        if (!stats.tracks(id)) stats.register(id, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.heal(id, amount, id, true);
        player.sendMessage(Component.text("Custom HP: %.0f/%.0f".formatted(stats.current(id), stats.max(id)),
                NamedTextColor.GREEN));
        return 1;
    }

    /** Mint a health_boost_TEMP (default +300) into the caller's inventory. */
    private static int healthBoost(CommandContext<CommandSourceStack> ctx, AdapterContext adapters, Integer amount) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        double boost = amount == null ? HealthModifierItems.DEFAULT_BOOST : amount;
        player.getInventory().addItem(HealthModifierItems.mint(adapters.keys(), boost));
        player.sendMessage(Component.text("Gave health_boost_TEMP (+" + (int) boost + "). Hold it to raise max HP.",
                NamedTextColor.GREEN));
        return 1;
    }

    /**
     * Spawn a custom mob at the caller's feet.
     *
     * The load-bearing detail is WHEN the tag is applied, not that it is. {@code EntityAddToWorldEvent}
     * fires as the entity enters the world and runs {@code MobNameplateManager.onMobAppear} ->
     * {@code seedCombatStats}, which is register-IF-ABSENT. Tag the entity after spawning and the mob
     * has already been seeded from its vanilla MAX_HEALTH; the tag then changes nothing, and the Knell
     * quietly has 20 HP with no error anywhere. So the PDC tag and the name are set inside the
     * PRE-SPAWN CONSUMER, which runs before the add event -- and, when {@code randomizeData} is true,
     * AFTER vanilla's {@code finalizeSpawn}. The order in {@code CraftRegionAccessor.addEntity} (read
     * with {@code javap}, PLAN-mob-scaling.md §6 F16) is {@code Mob.finalizeSpawn} (offset 55), then the
     * consumer (80), then {@code addEntityToWorld} (88), which raises the add event. So vanilla's setup
     * cannot overwrite the tag, the score or the name, by order.
     *
     * <p>{@code randomizeData} is TRUE for a VANILLA mob and FALSE for a CUSTOM one (the seat's F16c
     * ruling). A vanilla spawn runs vanilla's own setup, as a natural spawn does: its guaranteed weapon,
     * the wither skeleton's 4.0 attack base, a slime's size, and everything random too (baby, equipment,
     * variant, jockeys). Re-implementing {@code finalizeSpawn} one finding at a time kept leaking. A
     * custom mob's content definition is authoritative, so it gets no vanilla setup, and the Knell stays
     * unarmed with its parked damage (M17).
     *
     * The CustomName is the mob's IDENTITY only, never its HP: the health bar stays a per-viewer packet
     * override (see PacketNameplateSender). CustomNameVisible is false so vanilla does not float the
     * bare name alongside our nameplate -- death messages and /data read "Knell" either way.
     */
    private static int spawnFromCommand(CommandContext<CommandSourceStack> ctx, MobRegistry mobs,
                                        AdapterContext adapters, Integer gearScore, Integer stage) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        return spawnMob(player, StringArgumentType.getString(ctx, "mob"), mobs, adapters, gearScore, stage);
    }

    /**
     * Spawn a custom mob, or a vanilla one by its entity key ({@code zombie}, {@code warden}), at
     * {@code gearScore} when one is given and otherwise at whatever its position rolls.
     *
     * <p>{@code [gs]} is written in the SAME pre-spawn consumer as {@code mob_id}, for the same reason:
     * the seed is register-if-absent and a stored score wins, so a score written after the add event
     * would arrive to find the mob already seeded and scored from its position. It is refused, not
     * dropped, for a passive mob: M7 gives a passive mob no score, and a silently ignored argument
     * reads as a spawn that worked.
     */
    private static int spawnMob(Player player, String mobId, MobRegistry mobs, AdapterContext adapters,
                                Integer gearScore, Integer stage) {
        return spawnFor(player, mobId, mobs, adapters, gearScore, stage, entity -> {}).isPresent() ? 1 : 0;
    }

    /**
     * {@code /rpg spawn}'s whole path, and the selftest's SPAWN step's (GATE-dragon-fix.md, C2): the same refusals,
     * the same reply, the same pre-spawn stamp. {@code preAdd} runs LAST inside the pre-spawn consumer, after the stamp
     * and the gear score, so whatever it adds (the instrument's tags, NoAI) is on the mob before the add event and the
     * mob is never in the world without it. The command passes a no-op. Empty when refused.
     */
    public static Optional<LivingEntity> spawnFor(Player player, String mobId, MobRegistry mobs, AdapterContext adapters,
                                Integer gearScore, Integer stage,
                                java.util.function.Consumer<? super LivingEntity> preAdd) {
        // THE SPAWN SEAM (F10 part 2, the seat's brief W2): the spawning itself is MobSpawner.spawn, shared with the
        // dragon fight's waves. This method words its refusals and its two lines, exactly as before the move; the
        // Spawned line goes out in the seam's afterBody hook, after the body and before its mount, as it always did.
        MobSpawner.Outcome outcome = MobSpawner.spawn(player.getLocation(), mobId, mobs, adapters.keys(), gearScore,
                stage, preAdd, body -> player.sendMessage(spawnedLine(body, gearScore, adapters)));
        if (outcome instanceof MobSpawner.Refused refused) {
            refuse(player, refused, mobId, mobs);
            return Optional.empty();
        }
        MobSpawner.Spawned spawned = (MobSpawner.Spawned) outcome;
        spawned.mount().ifPresent(mount -> player.sendMessage(ridingLine(mount, adapters)));
        return Optional.of(spawned.body().entity());
    }

    /** {@code /rpg spawn}'s refusal lines, one per {@link MobSpawner.Refusal}, worded as before the seam (W2). */
    private static void refuse(Player player, MobSpawner.Refused refused, String mobId, MobRegistry mobs) {
        MobDefinition def = refused.def();
        // An arrow switch (case X -> ...) runs only the matching case, with no fall-through and no break.
        switch (refused.why()) {
            case UNKNOWN_MOB -> {
                player.sendMessage(Component.text("Unknown mob: " + mobId, NamedTextColor.RED));
                String available = String.join(", ", mobs.all().stream().map(MobDefinition::id).toList());
                player.sendMessage(Component.text("Custom: " + available + ", or any vanilla mob (zombie, warden, ...)",
                        NamedTextColor.GRAY));
            }
            // Both already warned at boot by ContentValidator; refuse here rather than throw, so a bad
            // content file is a red chat line and not a stack trace in the command dispatcher.
            case NOT_LIVING -> player.sendMessage(Component.text(
                    "Mob '" + def.id() + "' has base_entity '" + def.baseEntity()
                            + "', which is not a living entity. See the boot log.", NamedTextColor.RED));
            case PASSIVE_GEAR_SCORE -> player.sendMessage(Component.text("'" + mobId
                    + "' is a passive mob and takes no gear score (M7)."
                    + " Spawn it without [gs].", NamedTextColor.RED));
            case NO_STAGES -> player.sendMessage(Component.text("'" + mobId + "' has no stages. Spawn it without 'stage'.",
                    NamedTextColor.RED));
            case NO_SUCH_STAGE -> player.sendMessage(Component.text("'" + mobId + "' has stages 1 to "
                    + def.stages().count() + "; " + refused.atStage() + " is not one of them.", NamedTextColor.RED));
            case NO_MOUNT -> player.sendMessage(Component.text("Mob '" + def.id() + "' rides '" + def.mount()
                    + "', which names no mob that can carry it. See the boot log.", NamedTextColor.RED));
        }
    }

    /** {@code /rpg spawn}'s line for the body: read after the add event has seeded it, so the store holds its numbers. */
    private static Component spawnedLine(MobSpawner.Body body, Integer gearScore, AdapterContext adapters) {
        LivingEntity spawned = body.entity();
        Component name = body.def() == null ? null : MiniMessage.miniMessage().deserialize(body.def().displayName());
        UUID id = spawned.getUniqueId();
        Integer stored = spawned.getPersistentDataContainer()
                .get(adapters.keys().mobGearScore, PersistentDataType.INTEGER);
        String hp = adapters.stats().tracks(id) ? Math.round(adapters.stats().max(id)) + " HP" : "untracked";
        return Component.text("Spawned ", NamedTextColor.AQUA)
                .append(name != null ? name : Component.text(body.type().getKey().getKey()))
                .append(Component.text(" (" + body.baseEntity() + (body.staged() ? ", stage " + body.stage() : "") + ", " + hp
                        + (stored != null ? ", GS " + stored + (gearScore != null ? " given" : " rolled") : ", passive")
                        + ")", NamedTextColor.GRAY));
    }

    /** {@code /rpg spawn}'s line for the mount, read after the pair is made, as before the seam. */
    private static Component ridingLine(MobSpawner.Body mount, AdapterContext adapters) {
        UUID id = mount.entity().getUniqueId();
        Integer stored = mount.entity().getPersistentDataContainer()
                .get(adapters.keys().mobGearScore, PersistentDataType.INTEGER);
        String hp = adapters.stats().tracks(id) ? Math.round(adapters.stats().max(id)) + " HP" : "untracked";
        return Component.text("  riding ", NamedTextColor.AQUA)
                .append(MiniMessage.miniMessage().deserialize(mount.def().displayName()))
                .append(Component.text(" (" + mount.def().baseEntity() + ", " + hp
                        + (stored != null ? ", GS " + stored : ", passive") + ")", NamedTextColor.GRAY));
    }

    /** {@code /rpg mobinfo}: everything about the looked-at mob that a mob-scaling gate row reads. */
    private static int mobInfo(CommandContext<CommandSourceStack> ctx, AdapterContext adapters, MobRegistry mobs) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        Location eye = player.getEyeLocation();
        adapters.scheduler().onRegion(eye, () -> {
            RayTraceResult hit = player.getWorld().rayTraceEntities(
                    eye, eye.getDirection(), TARGET_RANGE, TARGET_LENIENCE,
                    LiveTargets::isLiveMob);
            LivingEntity target = hit == null ? null : LiveTargets.resolve(hit.getHitEntity());
            if (target == null) {
                player.sendMessage(Component.text("Look at a mob.", NamedTextColor.RED));
                return;
            }
            var pdc = target.getPersistentDataContainer();
            String mobId = pdc.get(adapters.keys().mobId, PersistentDataType.STRING);
            boolean hostile = MobClassifier.isHostile(target);
            Integer stored = pdc.has(adapters.keys().mobGearScore, PersistentDataType.INTEGER)
                    ? pdc.get(adapters.keys().mobGearScore, PersistentDataType.INTEGER) : null;

            MobDimension dimension = MobOrigin.dimensionOf(target.getWorld());
            double distance = MobOrigin.horizontalDistance(target.getLocation());
            Location spawn = target.getWorld().getSpawnLocation();
            String origin = dimension == MobDimension.END
                    ? "(0, 0)"
                    : "spawn (" + spawn.getBlockX() + ", " + spawn.getBlockZ() + ")";

            var maxAttr = target.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
            var atkAttr = target.getAttribute(org.bukkit.attribute.Attribute.ATTACK_DAMAGE);
            UUID id = target.getUniqueId();
            CombatantStats stats = adapters.stats();

            List<String> lines = List.of(
                    target.getType().getKey().getKey() + "  mob_id=" + (mobId == null ? "-" : mobId)
                            + (MobSeeding.isCustom(mobs, mobId) ? " (custom)" : "")
                            + "  " + (hostile ? "HOSTILE" : "PASSIVE"),
                    "GS stored=" + (stored == null ? "none" : stored)
                            + "  would roll=" + GearScoreSource.BLANKET.gearScoreFor(dimension, distance)
                            + "  (" + dimension + ", " + Math.round(distance) + " blocks from " + origin + ")",
                    stats.tracks(id)
                            ? "custom HP " + Math.round(stats.current(id)) + "/" + Math.round(stats.max(id))
                                    + "  custom attack " + stats.attackValue(id)
                            : "custom HP: untracked",
                    "vanilla MAX_HEALTH=" + (maxAttr == null ? "none" : maxAttr.getValue())
                            + "  ATTACK_DAMAGE=" + (atkAttr == null ? "none" : atkAttr.getValue()));
            lines.forEach(line -> player.sendMessage(Component.text(line, NamedTextColor.GREEN)));
        });
        return 1;
    }


    /**
     * Mint a class_damage_boost_TEMP (default +5) for a named class into the caller's inventory.
     *
     * The amount range allows NEGATIVES deliberately: a "-N <Class> Damage" curse is the case the
     * amount>0 guard on both damage arms exists for, and a dev item is the only way to witness it
     * before any content authors one.
     */
    /**
     * {@code /rpg maxsummons [<base>|reset]}: with no argument, read; with a base, set the stored base; with reset, clear
     * it. Every form replies with the effective value ({@code ProfileService.maxSummons}), so the selftest reads what the
     * cast will read. Refused while the profile is loading.
     */
    private static int maxSummons(CommandContext<CommandSourceStack> ctx, ProfileService profiles, AdapterContext adapters,
                                  ArmorRegistry armor, Integer base,
                                  boolean write) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        if (write && !profiles.setMaxSummonsBase(player.getUniqueId(), base)) {
            player.sendMessage(Component.text("max_summons: your profile is still loading; nothing changed.",
                    NamedTextColor.RED));
            return 0;
        }
        java.util.OptionalInt now = profiles.maxSummons(player.getUniqueId(),   // B6: with the worn set's grant
                io.github.butterflysmp.rpg.paper.health.ArmorSetItems.contributions(player, adapters.keys(), armor).summonGrants());
        if (now.isEmpty()) {
            player.sendMessage(Component.text("max_summons: your profile is still loading.", NamedTextColor.RED));
            return 0;
        }
        player.sendMessage(Component.text("max_summons: " + now.getAsInt()
                + (write ? (base == null ? " (base reset to the default)" : " (base set to " + base + ")") : ""),
                NamedTextColor.GREEN));
        return 1;
    }

    private static int classDamageBoost(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                                        String className, Double amount) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        WeaponClass weaponClass = WeaponClass.fromName(className);
        if (weaponClass == null) {
            player.sendMessage(Component.text(
                    "Unknown class '" + className + "'. Try: " + java.util.Arrays.stream(WeaponClass.values()).map(c -> c.name().toLowerCase(Locale.ROOT)).toList() + ".", NamedTextColor.RED));
            return 0;
        }
        double bonus = amount == null ? ClassDamageModifierItems.DEFAULT_BOOST : amount;
        player.getInventory().addItem(ClassDamageModifierItems.mint(adapters.keys(), weaponClass, bonus));
        player.sendMessage(Component.text(
                "Gave class_damage_boost_TEMP (+" + bonus + " " + WeaponClassLabel.of(weaponClass)
                        + " Damage). Put it in your OFFHAND -- the main hand holds the weapon -- then"
                        + " hit something with a " + WeaponClassLabel.of(weaponClass) + " weapon.",
                NamedTextColor.GREEN));
        return 1;
    }
    /**
     * Mint an attack_speed_boost_TEMP (default +1.0, i.e. a resolved 2.0) into the caller's inventory.
     * The amount is the BONUS on a base of 1.0, not the multiplier itself.
     */
    private static int attackSpeedBoost(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                                        Double bonus) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        double amount = bonus == null ? AttackSpeedModifierItems.DEFAULT_BOOST : bonus;
        player.getInventory().addItem(AttackSpeedModifierItems.mint(adapters.keys(), amount));
        player.sendMessage(Component.text(
                "Gave attack_speed_boost_TEMP (+" + amount + " -> " + (AttackSpeed.BASE + amount)
                        + "x). Hold it and swing a basic attack.", NamedTextColor.GREEN));
        return 1;
    }

    /**
     * {@code /rpg souls} (S10, dev): one line, {@code SOULS player=<name> current=<n> max=<n> harvesting=<n>
     * seeded=<true|false>}, read on the command's own thread (his), at once; a selftest row reads the reply.|false>}, read on the command's own thread (his), at once. Logged too, so a selftest row reads it.
     */
    private static int soulsShow(CommandContext<CommandSourceStack> ctx,
                                 io.github.butterflysmp.rpg.paper.souls.SoulsService souls) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        java.util.UUID id = player.getUniqueId();
        String line = io.github.butterflysmp.rpg.paper.souls.SoulsCommandLine.show(player.getName(), souls.current(id),
                souls.max(id), souls.harvesting(id), souls.isSeeded(id));
        player.sendMessage(Component.text(line, NamedTextColor.DARK_GREEN));
        return 1;
    }

    /** {@code /rpg souls set <n>} (S10, dev): clamped to 0..max by the pool, stored in his profile cache, then shown. */
    private static int soulsSet(CommandContext<CommandSourceStack> ctx,
                                io.github.butterflysmp.rpg.paper.souls.SoulsService souls, int amount) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        if (souls.set(player.getUniqueId(), amount) < 0) {
            player.sendMessage(Component.text(ProfileService.STILL_LOADING, NamedTextColor.RED));
            return 0;
        }
        return soulsShow(ctx, souls);
    }

    /**
     * Refill the caller's mana to full.
     *
     * <p>Implemented as {@code ResourcePool.clear}, which is not a workaround but the pool's own
     * definition of full: an owner with no entry reads as {@code max}, because the pool stores a
     * spent amount and a tick to regenerate from rather than a current value. So dropping the entry
     * IS a refill, and it needs no new core method and no second notion of "full" to drift from the
     * first.
     *
     * <p>It clears MANA ONLY (the per-resource clear this paragraph once said a second resource would need). Souls are
     * that second resource (2026-11-28), and they start EMPTY, so the old all-resources clear would have zeroed them.
     */
    private static int manaRefill(CommandContext<CommandSourceStack> ctx, ResourcePool resources) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        // MANA ALONE since souls (S1, 2026-11-28): the all-resources clear would now EMPTY his souls (they start empty).
        resources.clear(player.getUniqueId(), ResourceCost.DEFAULT_RESOURCE);
        player.sendMessage(Component.text(
                "Mana refilled to "
                        + Math.round(resources.max(player.getUniqueId(), ResourceCost.DEFAULT_RESOURCE))
                        + ".", NamedTextColor.GREEN));
        return 1;
    }

    /**
     * {@code /rpg mana set <amount>} (dev): his mana set to {@code amount}, clamped to his ceiling, stamped at this tick so
     * the refill from here is read from a known start (GATE-mana-battery MB3). Runs on the command's own thread, the
     * player's, at once: it does not hop, so a probe in the same pass reads it.
     */
    private static int manaSet(CommandContext<CommandSourceStack> ctx, ResourcePool resources, int amount) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        resources.setCurrent(player.getUniqueId(), ResourceCost.DEFAULT_RESOURCE, amount);
        player.sendMessage(Component.text("Mana set to "
                + Math.round(resources.current(player.getUniqueId(), ResourceCost.DEFAULT_RESOURCE)) + ".",
                NamedTextColor.GREEN));
        return 1;
    }

    /**
     * {@code /rpg strength set <amount>} (dev, str/c 2026-12-08): his Strength set to {@code amount}, clamped to his
     * ceiling, written at this tick ({@code ResourcePool.setCurrent}), so the idle wait starts here. Runs on the command's
     * own thread, the player's, at once, as {@link #manaSet} does.
     */
    private static int strengthSet(CommandContext<CommandSourceStack> ctx, ResourcePool resources, int amount) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        resources.setCurrent(player.getUniqueId(), ResourceCost.STRENGTH, amount);
        player.sendMessage(Component.text("Strength set to "
                + Math.round(resources.current(player.getUniqueId(), ResourceCost.STRENGTH)) + ".",
                NamedTextColor.GREEN));
        return 1;
    }

    /**
     * Mint a crit_chance_boost_TEMP or crit_damage_boost_TEMP into the caller's inventory.
     *
     * <p>Both amounts are BONUSES on their stat's base (0.15 for chance, 1.0 for damage), not
     * resolved values -- the message prints the RESOLVED figure so the boot can read what to expect
     * before swinging rather than deciding afterwards what the number it got should have been, the
     * same discipline the enchant effect line follows.
     */
    private static int critBoost(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                                 Double bonus, boolean chance) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        if (chance) {
            double amount = bonus == null ? CritModifierItems.DEFAULT_CHANCE_BOOST : bonus;
            player.getInventory().addItem(CritModifierItems.mintChance(adapters.keys(), amount));
            player.sendMessage(Component.text(
                    "Gave crit_chance_boost_TEMP (+" + amount + " -> "
                            + Math.round(Crit.chance(Crit.BASE_CHANCE + amount) * 100)
                            + "% crit rate). Hold it and swing.", NamedTextColor.GREEN));
        } else {
            double amount = bonus == null ? CritModifierItems.DEFAULT_DAMAGE_BOOST : bonus;
            player.getInventory().addItem(CritModifierItems.mintDamage(adapters.keys(), amount));
            player.sendMessage(Component.text(
                    "Gave crit_damage_boost_TEMP (+" + amount + " -> "
                            + (1.0 + Crit.BASE_DAMAGE + amount) + "x on a crit). Hold it and swing.",
                    NamedTextColor.GREEN));
        }
        return 1;
    }

    /**
     * Mint a health_regen_boost_TEMP into the caller's inventory.
     *
     * <p>The amount is a BONUS on the 0.2 HP/s base, not a resolved rate, so the message prints the
     * RESOLVED figure -- the same discipline {@link #critBoost} follows, and for the same reason: a
     * boot gate should read what to expect before it starts timing, not decide afterwards what the
     * number it got should have been.
     */
    private static int healthRegenBoost(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                                        Double bonus) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        double amount = bonus == null ? HealthRegenModifierItems.DEFAULT_BOOST : bonus;
        player.getInventory().addItem(HealthRegenModifierItems.mint(adapters.keys(), amount));
        player.sendMessage(Component.text(
                "Gave health_regen_boost_TEMP (+" + amount + " -> "
                        + (HealthRegen.BASE_PER_SECOND + amount) + " HP/s, x"
                        + HealthRegen.SATURATED_MULTIPLIER + " while saturated). Hold it and wait.",
                NamedTextColor.GREEN));
        return 1;
    }

    /**
     * The caller's stat sheet: eight build stats, read-only, self-only.
     *
     * <p><b>THIS METHOD IS NOW A RENDERER AND NOTHING ELSE.</b> It reads no stat. Every figure comes
     * from {@link StatsSheetProjection#of}, and {@link StatsSheet} turns them into chat lines.
     *
     * <p>The mechanism -- why the Damage line is a real swing rather than a lookalike, why charge
     * and crit are absent, why the guard is {@code tracks} rather than register-if-absent, and the
     * snapshot-versus-live seam that no unit test can watch -- <b>is recorded at
     * {@code StatsSheetProjection}. This is the POINTER; that is the ACCOUNT.</b> It moved there
     * with the code it describes, when the Nexus stats head became a second reader of the same ten
     * numbers.
     *
     * <p>What stays here is what is specific to being a COMMAND: the executor check, the untracked
     * message, and the exit codes. <b>The untracked wording is
     * {@link StatsSheetLines#UNTRACKED}, not a literal</b> -- the hub's head says the same thing,
     * and two surfaces that disagree about the failure are as wrong as two that disagree about the
     * numbers.
     */
    private static int stats(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                             WeaponRegistry weapons,
                             ResourcePool resources,
                             ProfileService profiles) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        // EVERY FIGURE COMES FROM StatsSheetProjection, WHICH IS THE ONLY PLACE THEY ARE READ.
        // This used to be forty lines of inline projection, and it moved out unchanged when the
        // Nexus hub needed the same ten numbers -- see that class for why a second copy was
        // refused rather than written.
        Optional<StatsSheetValues> values =
                StatsSheetProjection.of(player, adapters, weapons, resources);
        if (values.isEmpty()) {
            player.sendMessage(Component.text(StatsSheetLines.UNTRACKED, NamedTextColor.RED));
            return 0;
        }

        StatsSheet.build(values.get()).forEach(player::sendMessage);
        // Ruling Q4: the accessories' own lines, under the totals they feed.
        AccessorySheet.lines(player.getUniqueId(), adapters.accessories()).forEach(player::sendMessage);
        // And the current cell's fragments (slice 4), under the accessories.
        io.github.butterflysmp.rpg.paper.hud.FragmentSheet.lines(player.getUniqueId(), adapters.stones(),
                profiles.profile(player.getUniqueId())).forEach(player::sendMessage);
        return 1;
    }

    /**
     * Mint a mana_regen_boost_TEMP into the caller's inventory.
     *
     * <p>Prints the RESOLVED per-second rate, the discipline {@link #critBoost} and
     * {@code healthRegenBoost} follow -- a gate should read what to expect before it starts watching.
     * The base comes from the pool, via {@code ManaRegen.perSecond(resources.regen(...))}, so the
     * message composes base and bonus exactly ONCE and cannot drift from what the pool actually does.
     * That accessor is why {@code ResourcePool.regen} exists.
     */
    private static int manaRegenBoost(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                                      ResourcePool resources, Double bonus) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        double amount = bonus == null ? ManaRegenModifierItems.DEFAULT_BOOST : bonus;
        double currentPerSecond = ManaRegen.perSecond(
                resources.regen(player.getUniqueId(), ResourceCost.DEFAULT_RESOURCE));
        player.getInventory().addItem(ManaRegenModifierItems.mint(adapters.keys(), amount));
        player.sendMessage(Component.text(
                String.format("Gave mana_regen_boost_TEMP (+%.2f/s -> %.2f mana/s once held, from %.2f). "
                                + "Hold it and cast.", amount, currentPerSecond + amount, currentPerSecond),
                NamedTextColor.GREEN));
        return 1;
    }

    /**
     * Mint a quiver_size_boost.
     *
     * <p>Prints the RESOLVED capacity his quiver will have, not the bonus -- the discipline
     * {@code critBoost}, {@code healthRegenBoost} and {@link #manaRegenBoost} follow, because a gate
     * should read what to expect before it starts watching. With a bow held the number comes from
     * {@code PlayerQuiver.capacity}, the expression every read of his quiver's size uses, so the message
     * cannot drift from it.
     *
     * <p><b>It says his size is re-read, and nothing about firing</b>, because the PLAYER'S quiver has no
     * packing: the size is read at every decision, and arrows that no longer fit are removed by the refill
     * pass (2026-12-23). A crossbow's MAGAZINE does re-resolve only at a write (a shot, a reload, a mint),
     * and never reads this stat.
     *
     * <p>Holding no quiver weapon is not an error: the instrument is still given, and the message
     * says the bonus alone rather than inventing a base to add it to.
     */
    private static int quiverSizeBoost(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                                       WeaponRegistry weapons, Double bonus) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        double amount = bonus == null ? QuiverSizeModifierItems.DEFAULT_BOOST : bonus;
        player.getInventory().addItem(QuiverSizeModifierItems.mint(adapters.keys(), amount));

        String outcome = WeaponItems.heldWeaponId(player, adapters.keys())
                .flatMap(weapons::find)
                .filter(WeaponDefinition::usesRounds)   // Q3 (2026-12-07): "uses a store at all"
                // Q4: a bow's is HIS quiver, BASE 24 through the same resolver, with the boost's arrows added to his flat stat.
                .map(weapon -> weapon.roundStore().players()
                        ? String.format("%d -> %d arrows in your quiver", adapters.quivers().capacity(player.getUniqueId()),
                                io.github.butterflysmp.rpg.core.weapon.PlayerQuiver.capacity(
                                        adapters.stats().quiverSizeBonusValue(player.getUniqueId()) + amount,
                                        adapters.stats().quiverSizePercentValue(player.getUniqueId())))
                        // E3 (2026-12-07): the boost is a PLAYER quiver stat, and a crossbow's magazine reads none.
                        : String.format("%d rounds: a crossbow's magazine reads no quiver stat",
                        QuiverSize.magazine(weapon.quiverSize(),   // M2: the held crossbow's Extended Mag
                                QuiverItems.magazinePercent(player.getInventory().getItemInMainHand(), adapters))))
                .orElse("no quiver weapon held -- hold one and fire to see it");

        player.sendMessage(Component.text(
                String.format("Gave quiver_size_boost (+%d arrows: %s). Hold it or wear it: your quiver's "
                        + "size is re-read four times a second.", (int) amount, outcome),
                NamedTextColor.GREEN));
        return 1;
    }

    /**
     * {@code /rpg rounds <count>} (the seat's follow-up 2(c), 2026-11-22; dev server only): with a bow held, set the PLAYER'S
     * quiver (Q12; clamped once his gear has been read), from which it goes on refilling. Otherwise set the held weapon's
     * loaded rounds through {@link QuiverItems#setLoaded}, which clamps to the capacity and re-renders the tooltip, then
     * redraw the Nexus mirror. A reload in progress is left as it is. The reply reads the item back, so a gate row sees the
     * value that was stored rather than the one typed: {@code Rounds: <loaded>/<capacity> (<weapon>)}.
     */
    private static int setRounds(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                                 WeaponRegistry weapons, int count) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        Optional<WeaponDefinition> weapon = WeaponItems.heldWeaponId(player, adapters.keys())
                .flatMap(weapons::find)
                .filter(WeaponDefinition::usesRounds);   // Q3 (2026-12-07): "uses a store at all"
        if (weapon.isEmpty()) {
            player.sendMessage(Component.text("Hold a quiver weapon.", NamedTextColor.RED));
            return 0;
        }
        // Q12 (the seat, 2026-12-07; /rpg rounds <count>): WITH A BOW HELD, HIS COUNT, set as a write sets it,
        // so clamped to his capacity. A weapon with its own magazine is unchanged below.
        if (weapon.get().roundStore().players()) {
            java.util.UUID id = player.getUniqueId();
            int capacity = adapters.quivers().capacity(id);
            long now = org.bukkit.Bukkit.getCurrentTick();
            java.util.OptionalInt ready = adapters.quivers().readyCapacity(id);   // B5a: no clamp until his gear has been read
            if (!adapters.quivers().write(id, player.getName(), now, q -> q.set(count, ready))) {
                player.sendMessage(Component.text("Your quiver is not loaded yet.", NamedTextColor.RED));
                return 0;
            }
            io.github.butterflysmp.rpg.paper.nexus.NexusMirror.redraw(player, adapters);
            player.sendMessage(Component.text(String.format("Quiver: %d/%d (yours, holding %s)",
                    adapters.quivers().read(id, player.getName(), now).map(q -> q.count()).orElse(-1),
                    capacity, weapon.get().id()), NamedTextColor.GREEN));
            return 1;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        held.editMeta(meta -> QuiverItems.setLoaded(meta, weapon.get(), adapters, player.getUniqueId(), count));
        player.updateInventory();
        io.github.butterflysmp.rpg.paper.nexus.NexusMirror.redraw(player, adapters);
        player.sendMessage(Component.text(String.format("Rounds: %d/%d (%s)",
                QuiverItems.loadedIn(held, adapters.keys()).orElse(-1),
                QuiverItems.capacityIn(held, adapters.keys()).orElse(-1), weapon.get().id()), NamedTextColor.GREEN));
        return 1;
    }

    /**
     * Mint a reload_time_boost.
     *
     * <p>Prints the RESOLVED duration in ticks AND seconds, because a reload is a thing you time and
     * 48 ticks is not a number anyone feels. Composed through {@code ReloadTime.resolve} -- the same
     * expression {@code Quivers.beginReload} uses -- so the message cannot drift from what the write
     * actually stamps.
     *
     * <p><b>It says "on your next reload", because the deadline is stamped at BEGIN and never
     * recomputed.</b> Equipping this mid-reload does not lengthen the timer already running, and a
     * gate row timed against the opposite belief would read as a bug.
     *
     * <p><b>A NEGATIVE IS A REAL AND EXPECTED INPUT</b> -- that is what reload-speed gear is. The
     * message says SLOWER or FASTER rather than leaving a signed number to be read, since the sign
     * convention here is the opposite of every other stat's.
     */
    private static int reloadTimeBoost(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                                       WeaponRegistry weapons, Double bonus) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        double amount = bonus == null ? ReloadTimeModifierItems.DEFAULT_BOOST : bonus;
        player.getInventory().addItem(ReloadTimeModifierItems.mint(adapters.keys(), amount));

        String outcome = WeaponItems.heldWeaponId(player, adapters.keys())
                .flatMap(weapons::find)
                .filter(WeaponDefinition::hasReload)   // a magazine: since 2026-12-23 a bow has no reload to change
                .map(weapon -> {
                    int resolved = ReloadTime.resolve(weapon.reloadTicks(),
                            adapters.stats().reloadTimeBonusValue(player.getUniqueId()) + amount,
                            adapters.stats().reloadTimePercentValue(player.getUniqueId()));   // C1
                    return String.format("%d -> %d ticks (%.2fs -> %.2fs)",
                            weapon.reloadTicks(), resolved,
                            weapon.reloadTicks() / 20.0, Math.max(resolved, 0) / 20.0);
                })
                .orElse("no weapon that reloads is held -- hold a crossbow and reload to see it");

        player.sendMessage(Component.text(
                String.format("Gave reload_time_boost (%+d ticks, %s: %s). Takes effect on your NEXT "
                                + "reload, not on one already running.",
                        ReloadTime.ticks(amount),
                        ReloadTime.ticks(amount) > 0 ? "SLOWER"
                                : ReloadTime.ticks(amount) < 0 ? "FASTER" : "no change",
                        outcome),
                NamedTextColor.GREEN));
        return 1;
    }

    /**
     * Q7'S READING: how often a held right-click ARRIVES, and how often it becomes a shot.
     *
     * <p><b>Two counters, because one number cannot say which of two mechanisms produced it.</b> A
     * fires-only reading is {@code min(input rate, cooldown)} -- 15 on {@code hunters_bow} (deleted 2026-11) is
     * indistinguishable between <i>the input floor is 15</i> and <i>the cooldown is 15 and the floor
     * is lower</i>, two different facts with different consequences for slice C's 7-tick halving.
     *
     * <p><b>Eight figures, because the row demands them.</b> {@code GATE-quiver.md}'s Q7 text:
     * <i>"Record the raw count and the window, not only the derived interval: the division is
     * recomputable, a remembered 'about five a second' is not."</i> So count, window, mean and
     * MINIMUM for each kind -- the minimum being the FLOOR the row is named for, and the mean the
     * sustained rate; they answer different questions and are printed separately.
     *
     * <p><b>An empty sample says so in words.</b> This is the one command where a plausible zero
     * would be believed: {@code min 0t} reads as an infinitely fast weapon rather than as a
     * measurement that never happened.
     *
     * <p><b>The verdict is PRINTED, never left to be inferred</b> -- {@code /rpg reloadtime}'s
     * discipline, which prints SLOWER or FASTER rather than leaving a sign to be read.
     */
    /**
     * One line of {@code /rpg firerate}: shown to the player AND written to the server log as
     * {@code FIRERATE player=<name> <text>}, the same text.
     *
     * <p><b>WHY THE LOG, 2026-11-21.</b> {@code GATE-crystal-shard-staff.md}'s HF1 went UNREAD: these lines reached
     * Ben's chat and nowhere else, and the gate asked him to type them. Ben, verbatim: "i'm not typing the lines in chat
     * just read them". The seat ruled the brief at fault; now a gate reads them from {@code latest.log}. Every line
     * {@link #fireRate} shows goes through here ({@code FireRateLogTest} scans that it holds no bare
     * {@code player.sendMessage}).
     */
    static void say(java.util.function.Consumer<Component> chat, java.util.function.Consumer<String> log,
                    String playerName, String text, NamedTextColor colour) {
        chat.accept(Component.text(text, colour));
        log.accept("FIRERATE player=" + playerName + " " + text);
    }

    private static int fireRate(CommandContext<CommandSourceStack> ctx, WeaponRegistry weapons,
                                FireCadence cadence, java.util.logging.Logger logger) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }
        java.util.function.Consumer<Component> chat = player::sendMessage;
        java.util.function.Consumer<String> log = logger::info;
        String name = player.getName();
        UUID id = player.getUniqueId();
        // ONE READING PER WEAPON (2026-11-22, the seat's brief, PR 1): the sample is keyed by weapon, so a switch
        // mid-hold is a second reading, never a MIXED one (GATE-knell-beam.md HF1R2 read the beam's when it wanted
        // the staff's). The weapon first used prints first.
        java.util.List<String> sampled = cadence.weapons(id, RIGHT_CLICK);
        int excluded = cadence.excluded(id);

        // ABSENCE IN WORDS, NOT AS A ZERO ROW. Run twice and the second call has nothing; printing
        // figures for a measurement that did not happen is the failure this branch exists for.
        if (sampled.isEmpty()) {
            say(chat, log, name, "No fire-cadence sample. Hold right-click on a weapon that binds it, release, "
                    + "then run this again." + excludedNote(excluded), NamedTextColor.YELLOW);
            cadence.clear(id);
            return 0;
        }
        if (sampled.size() > 1) {
            say(chat, log, name, "Fire cadence -- " + sampled.size() + " weapons sampled, one reading each: "
                    + String.join(", ", sampled), NamedTextColor.GOLD);
        }
        if (excluded > 0) say(chat, log, name, excludedNote(excluded).trim(), NamedTextColor.GRAY);
        for (String weaponId : sampled) {
            // A weapon with fires and no inputs cannot happen (both counters sit in WeaponFire.attempt, inputs
            // first); an empty INPUT sample would print as a zero row, so it is skipped in words instead.
            Optional<FireCadence.Sample> inputs = cadence.sample(id, RIGHT_CLICK, FireCadence.Kind.INPUT, weaponId);
            if (inputs.isEmpty()) {
                say(chat, log, name, "Fire cadence -- " + weaponId + ": fires but no inputs -- INSTRUMENT FAULT",
                        NamedTextColor.RED);
                continue;
            }
            FireCadence.Sample in = inputs.get();
            FireCadence.Sample fire = cadence.sample(id, RIGHT_CLICK, FireCadence.Kind.FIRE, weaponId)
                    // No elapsed figure on a synthetic sample: there is no last event to measure from,
                    // and an absent OptionalLong is how this instrument says so everywhere else.
                    .orElse(new FireCadence.Sample(0, 0L, OptionalDouble.empty(), OptionalLong.empty(),
                            OptionalLong.empty(), weaponId));

            say(chat, log, name, "Fire cadence -- " + weaponId + ", right_click", NamedTextColor.GOLD);
            say(chat, log, name, "  INPUTS  " + line(in), NamedTextColor.GREEN);
            say(chat, log, name, "  FIRES   " + line(fire), NamedTextColor.GREEN);
            weapons.find(weaponId)
                    .flatMap(w -> w.trigger(RIGHT_CLICK).map(b -> cooldownLine(w, b)))
                    .ifPresent(text -> say(chat, log, name, "  " + text, NamedTextColor.GRAY));
            say(chat, log, name, "  " + verdictLine(in, fire), NamedTextColor.AQUA);
        }

        cadence.clear(id);
        say(chat, log, name, "Sample cleared.", NamedTextColor.GRAY);
        return 1;
    }

    /**
     * How many of the selftest's own synthetic presses were kept out ({@code FireCadence.excluding}), as a trailing
     * sentence, or nothing when none were. Package-private so {@code FireRateLogTest} reads the words.
     */
    static String excludedNote(int excluded) {
        return excluded <= 0 ? ""
                : " (" + excluded + " selftest-driven record" + (excluded == 1 ? "" : "s")
                        + " kept out of every sample)";
    }

    /** One kind's four figures. Absent intervals print as words, never as {@code 0}. */
    private static String line(FireCadence.Sample s) {
        String mean = s.meanIntervalTicks().isPresent()
                ? String.format(Locale.ROOT, "%.2ft", s.meanIntervalTicks().getAsDouble())
                : "--";
        String min = s.minIntervalTicks().isPresent()
                ? s.minIntervalTicks().getAsLong() + "t"
                : "--";
        String tail = s.count() <= 1 ? "   (one event is a timestamp, not a cadence)" : "";
        return String.format(Locale.ROOT, "count %-4d window %-6s mean %-8s min %-6s%s",
                s.count(), s.windowTicks() + "t", mean, min, tail);
    }

    /**
     * The weapon's cooldown, AUTHORED and EFFECTIVE.
     *
     * <p>They differ exactly when the trigger is a basic attack: {@code AbilityService:203-209}
     * scales it by the caster's attack speed for a {@code weapon_damage} on_hit, and uses the
     * authored number verbatim otherwise. {@code hunters_bow} (deleted 2026-11) is the first case and
     * {@code quiver_stone} (deleted 2026-11) the second, so printing one figure would look wrong on one of them.
     *
     * <p>Composed through {@code AttackSpeed.effectiveCooldownTicks} -- the same core function the
     * gate path uses, not a second expression of the rule.
     */
    private static String cooldownLine(WeaponDefinition weapon, TriggerBinding binding) {
        int authored = binding.ability().cooldownTicks();
        boolean basic = DamagePayload.isBasicAttack(binding.ability().onHit());
        if (!basic) {
            return "cooldown_ticks " + authored + " authored, " + authored
                    + " effective (not a basic attack -- attack speed does not scale it)";
        }
        return "cooldown_ticks " + authored + " authored; a basic attack, so attack speed scales it "
                + "(at 1.0x: " + AttackSpeed.effectiveCooldownTicks(authored, 1.0) + ")";
    }

    /**
     * The elapsed figure in words, for the one arm that prints it.
     *
     * <p><b>Rendered ONLY inside {@code NO_REPEAT}</b>, not on the sample lines, because it is the
     * control for that arm and nothing else. Putting it on every line would make it look like part
     * of the cadence, which is exactly the confusion {@code windowTicks} is defended against.
     *
     * <p>Absence is words, not a zero -- the same rule the empty-sample branch follows. A
     * {@code 0t} here would read as "taken instantly", which is a claim, where absence is not.
     */
    private static String elapsed(FireCadence.Sample in) {
        return in.sinceLastEventTicks().isPresent()
                ? in.sinceLastEventTicks().getAsLong() + "t elapsed"
                : "no elapsed figure";
    }

    /**
     * The verdict word, and what it means for Q7. Four arms, each a different FACT.
     *
     * <h2>THE {@code COOLDOWN-LIMITED} DISCHARGE CONDITION ASSUMES A NON-UNIFORM GATE, AND ONE
     * AUTHORED VALUE DEFEATS IT — {@code quiver_size: 1}</h2>
     *
     * <p>The caution discharges on {@code FIRES mean == min}, which is sound <b>because a magazine or
     * a durability gate normally interposes on SOME intervals and not others</b>, stretching the ones
     * it touches. <b>With a magazine of exactly 1, every shot is followed by a reload, so the gate
     * interposes on EVERY interval.</b> The sample is then perfectly regular, {@code mean == min}, and
     * <b>the caution discharges itself on a sample that is reload-limited rather than
     * cooldown-limited</b> — precisely the confound it exists to catch.
     *
     * <p>{@code quiver_size: 2} is safe: intervals alternate, {@code mean > min}, and the readout
     * lands on {@code INCONCLUSIVE}, which is the correct branch. <b>Only 1 is invisible.</b>
     *
     * <p><b>INSTANCES: ZERO.</b> <b>DORMANT, NOT ABSENT:</b> a guard with no instances is not a
     * guard that cannot fire, and a heavy single-shot weapon is a design a later slice may well
     * produce. Registered with the other dormant findings in {@code NEXT.md}.
     *
     * <p><b>THE FIGURE IS NOT WRITTEN DOWN, AND THAT IS THE FIX RATHER THAN AN OMISSION.</b> This
     * said <i>"Measured — only {@code boltor} (8) and {@code quiver_stone} (deleted 2026-11) (9) carry
     * {@code quiver_size} at all"</i>, which was true when written and went stale twice without
     * anyone touching this file: {@code locust} (12), {@code dragons_plume} (25) and
     * {@code dragons_breath} (4) have shipped since. <b>A list of instances maintained by hand in the
     * javadoc of the guard is a figure maintained by delta.</b> The count that matters is ZERO
     * INSTANCES OF THE HAZARD, which is a different question from how many magazines exist:
     *
     * <pre>
     * grep -c '^quiver_size: 1$' content/weapons/*.yml      the hazard -- expected: no file
     * grep -h  '^quiver_size:'   content/weapons/*.yml      the population, if you want it
     * </pre>
     *
     * <p><b>{@code dragons_breath} is the closest any shipped weapon has come</b>, at 4, and its own
     * file records that 4 was chosen partly to stay off this trap. That is the useful fact; the
     * roster is not.
     *
     * <p><b>It is the second case in one slice of BLINDNESS THROUGH UNIFORMITY rather than
     * magnitude</b> — the first was {@code INPUT_FLOOR_TICKS} {@code 4 -> 2} in
     * {@code HeldFireQuantisationPinTest}, where every measured point already landed on the mutated
     * grid. Both are values a plausible design produces; <b>both are invisible to a test that looks
     * at variance.</b>
     */
    private static String verdictLine(FireCadence.Sample in, FireCadence.Sample fire) {
        return switch (FireCadence.verdict(in, fire)) {
            case INPUT_LIMITED -> "INPUT-LIMITED -- every input became a fire, so the input repeat "
                    + "IS the limiter. That interval is Q7's answer.";
            case COOLDOWN_LIMITED -> "COOLDOWN-LIMITED -- fires slower. Q7's answer is still the "
                    + "INPUT number; the gap is slice C's. NOTE: a magazine or damaged durability "
                    + "gates too -- BUT CHECK THIS SAMPLE BEFORE RE-TAKING IT. A gate that "
                    + "interposed on SOME intervals shows as a STRETCHED interval, so if FIRES mean "
                    + "equals FIRES min then every interval was identical, nothing interposed on "
                    + "some-but-not-all, and this caution is discharged. A gate on EVERY interval is "
                    + "invisible to that test. If mean exceeds min the sample is INCONCLUSIVE rather than "
                    + "gated: an irregular input stream prints the same signature. To isolate the "
                    + "cooldown deliberately, re-take on a weapon with NO MAGAZINE and full "
                    + "durability.";
            case NO_REPEAT -> "NO REPEAT -- one input and nothing after it, " + elapsed(in)
                    + " between that input and this command. The client is not re-sending on this "
                    + "material. NOT an instrument fault: held-repeat does not work here, and "
                    + "slice B's ruling 1 needs re-ruling before it proceeds. READ THE ELAPSED "
                    + "FIGURE FIRST -- it is ELAPSED time, not HELD time, and it cuts one way "
                    + "only: a handful of ticks DISQUALIFIES this reading, because no repeat had "
                    + "the chance to arrive; a large figure does NOT prove a hold, it only fails "
                    + "to disqualify one. HOW SMALL IS SMALL: there is no fixed threshold and none "
                    + "is needed -- compare this figure against the hold you believe you just "
                    + "performed. Ten seconds intended and 20t reported means the button was not "
                    + "held, whatever the arm says.";
            case INSTRUMENT_FAULT -> "INSTRUMENT FAULT -- more fires than inputs, which is "
                    + "impossible: a gate cannot fire more often than it is asked to. Do not read "
                    + "these numbers as a measurement.";
        };
    }

    /**
     * Apply a status to the mob the player is aiming at. Reuses BukkitCombatant.applyStatus --
     * the exact path an ability's onHit takes -- so /rpg apply is a faithful test instrument.
     * `stacks` is the number of applyStatus calls, because Soaked (and any future stacking
     * status) accumulates by repeated application, not by an amplifier field.
     */
    private static int apply(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                             Integer duration, Integer stacks) {
        String statusId = StringArgumentType.getString(ctx, "status");
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }

        ApplyArgs.Resolution resolution = ApplyArgs.resolve(statusId, duration, stacks,
                id -> adapters.statuses().find(id).isPresent());
        if (!resolution.ok()) {
            player.sendMessage(Component.text(resolution.error(), NamedTextColor.RED));
            return 0;
        }
        ApplyArgs args = resolution.args();

        // Resolve the target and apply on the thread owning the aim -- rayTraceEntities is a
        // world read. Entity-only trace (no block occlusion): a dev tool should hit the mob the
        // crosshair is roughly on, even through a fence. Mob-only: skip players, self, non-living.
        Location eye = player.getEyeLocation();
        adapters.scheduler().onRegion(eye, () -> {
            RayTraceResult hit = player.getWorld().rayTraceEntities(
                    eye, eye.getDirection(), TARGET_RANGE, TARGET_LENIENCE,
                    LiveTargets::isLiveMob);
            LivingEntity target = hit == null ? null : LiveTargets.resolve(hit.getHitEntity());
            if (target == null) {
                player.sendMessage(Component.text("Look at a mob to apply a status.", NamedTextColor.RED));
                return;
            }
            // IMMUNITY IS ASKED HERE, BEFORE THE REPLY (the seat's ruling 5): the status arm refuses an
            // immune target on the entity thread, after this task has already replied, so without this
            // a refusal read "Applied". WS2c reads this reply and the absence of DOTTICK.
            var refusal = ApplyArgs.immunityRefusal(
                    adapters.statuses().find(args.statusId()).orElse(null), target.getType().key().value());
            if (refusal.isPresent()) {
                player.sendMessage(Component.text(refusal.get(), NamedTextColor.RED));
                return;
            }
            var handle = BukkitCombatant.of(target, adapters).handle();
            for (int i = 0; i < args.stacks(); i++) {
                handle.applyStatus(args.statusId(), args.durationTicks(), 0);
            }
            player.sendMessage(Component.text(
                    "Applied " + args.statusId() + " x" + args.stacks() + " (" + args.durationTicks()
                            + "t) to " + target.getType().name(), NamedTextColor.GREEN));
        });
        return 1;
    }

    private static int give(Player player, String id, WeaponRegistry weapons,
                            ShieldRegistry shields, ArmorRegistry armor, ToolRegistry tools,
                            io.github.butterflysmp.rpg.core.keyitem.KeyItemRegistry keyItems,
                            AdapterContext adapters) {
        AccessoryRegistry accessories = adapters.accessories().registry();
        // RESOLVED TO ONE GearDefinition, then minted through the sealed dispatch -- which is what
        // GearItems.mint and gearClassOf were extracted FOR. This used to be three per-kind arms
        // ending in a bare `else` that assumed armor, and gearClassOf's javadoc named "/rpg give's
        // three arms" as one of the five copies of that if-chain it existed to kill. A fourth kind
        // added to the old shape would have called ArmorItems.mint with a null piece.
        //
        // An explicit chain of independent assignments, deliberately, and not a ternary or an
        // if/else: every arm names its own registry and none of them is the fall-through that gets
        // whatever is left over. A fifth kind is one more line here, visibly.
        //
        // ORDER IS weapons, shields, armor, tools, accessories -- the same order the boot-time
        // id-collision checks assert, so a shared id shadows predictably and the warning names the
        // right loser. An ACCESSORY that collides is refused at boot rather than warned about, so
        // the last arm can never be shadowed by a live accessory.
        GearDefinition definition = weapons.find(id).orElse(null);
        if (definition == null) definition = shields.find(id).orElse(null);
        if (definition == null) definition = armor.find(id).orElse(null);
        if (definition == null) definition = tools.find(id).orElse(null);
        if (definition == null) definition = accessories.find(id).orElse(null);

        if (definition == null) {
            // E3 (the seat's Eye brief, 2026-12-21): NOT GEAR, BUT A KEY ITEM (the Eye of Enderman). Asked after every gear kind,
            // and minted by its own door: no enchant roll and no gear score, by its definition's type.
            io.github.butterflysmp.rpg.core.keyitem.KeyItemDefinition key = keyItems.find(id).orElse(null);
            if (key != null) return giveKey(player, key, adapters);
            player.sendMessage(Component.text("Unknown weapon, shield, armor, tool or accessory: " + id,
                    NamedTextColor.RED));
            java.util.List<String> availableIds = Stream.of(weapons.all(), shields.all(), armor.all(), tools.all(),
                            accessories.all())
                    .flatMap(Collection::stream)
                    .map(GearDefinition::id)
                    .collect(Collectors.toCollection(java.util.ArrayList::new));
            keyItems.all().forEach(k -> availableIds.add(k.id()));
            String available = String.join(", ", availableIds);
            player.sendMessage(Component.text("Available: " + available, NamedTextColor.GRAY));
            return 0;
        }

        // First free slot, and if there is none, tell them -- never drop the item on the
        // ground, which is how a "give" silently becomes a "litter the floor".
        if (player.getInventory().firstEmpty() == -1) {
            player.sendMessage(Component.text("Your inventory is full -- make room and try again.",
                    NamedTextColor.YELLOW));
            return 0;
        }

        // EVERY KIND ROLLS, and each one's roster key is gearClassOf's business rather than this
        // method's. The three arms this replaced each carried the argument for their own kind, and
        // they are worth keeping in one place: a shield draws SHIELD (the shield-gated enchants plus
        // the universal ones) rather than the WeaponClass roster it had no answer for; armor draws
        // ARMOR rather than being passed SHIELD "to make it work", which would have rolled Bulwark
        // and Thorns onto a helmet; and a tool draws TOOL: Silk Touch and Fortune in its first column
        // when they name it, Unbreaking and Efficiency in its normal ones (2026-12-17; Unbreaking alone before).
        //
        // THE ROLL FIRES AT ACQUISITION, NEVER IN MINT -- remint calls mint, so a roll placed there
        // would re-roll on every join, refresh and enchant click. See EnchantRollItems.
        ItemStack item = GearItems.mint(definition, adapters);
        EnchantRollItems.rollOnAcquire(item, definition, adapters);
        // AND THE GEAR SCORE, banded on the average THIS PLAYER HAS RIGHT NOW. Same acquisition-path
        // rule as the roll above, and for the same reason -- in mint() it would re-band on every join.
        //
        // BEFORE addItem BELOW, WHICH IS LOAD-BEARING RATHER THAN INCIDENTAL: the average reads the
        // hotbar, so an item stamped after it landed would be in its OWN pool and would help set its
        // own band. Stamping first means a drop is banded on the gear the player HAD.
        GearScoreItems.stampOnAcquire(item, definition, player, adapters);
        Component name = WeaponItems.displayName(definition.displayName(), definition.rarity());

        player.getInventory().addItem(item);
        // Same rarity-coloured name the item itself carries -- the chat echo must not disagree
        // with the thing that just landed in the inventory.
        player.sendMessage(Component.text("Given ", NamedTextColor.AQUA).append(name));
        return 1;
    }

    /**
     * E3 (the seat's Eye brief, 2026-12-21): {@code /rpg give} a KEY ITEM. The mint is {@code KeyItems.mint}, the same door
     * the world drop takes ({@code WorldDropMint.mintKeyFor}); the inventory rule and the echo are {@link #give}'s.
     */
    private static int giveKey(Player player, io.github.butterflysmp.rpg.core.keyitem.KeyItemDefinition key,
                               AdapterContext adapters) {
        if (player.getInventory().firstEmpty() == -1) {
            player.sendMessage(Component.text("Your inventory is full -- make room and try again.",
                    NamedTextColor.YELLOW));
            return 0;
        }
        player.getInventory().addItem(io.github.butterflysmp.rpg.paper.keyitem.KeyItems.mint(key, adapters.keys()));
        player.sendMessage(Component.text("Given ", NamedTextColor.AQUA)
                .append(WeaponItems.displayName(key.displayName(), key.rarity())));
        return 1;
    }

    /**
     * Rebuild the display of every custom weapon the player is carrying, from the content loaded
     * now. The same call the join handler makes; this is for iterating on content without a relog.
     *
     * Hops to the player's own thread before touching their inventory. A command runs on the
     * command thread, not the player's region thread, so once Folia is on, scanning an inventory
     * inline here is a cross-region read. (/rpg give has the same gap today -- not this pass's.)
     *
     * Reports the COUNT rather than "done". A scan that finds nothing and a scan that silently did
     * nothing are indistinguishable from a success message, and "finding zero items is a defect,
     * not a quiet no-op" is exactly the trap CLAUDE.md's verification section names. The number is
     * how the boot gate can tell the difference.
     */
    private static int refresh(Player player, WeaponRegistry weapons, ShieldRegistry shields,
                               ArmorRegistry armor, ToolRegistry tools,
                               AdapterContext adapters) {
        adapters.scheduler().onEntity(player, () -> {
            int refreshed = GearRefresher.refresh(player, weapons, shields, armor, tools, adapters);
            // Make a mid-session swap visible immediately rather than at the client's next sync.
            player.updateInventory();
            player.sendMessage(refreshed > 0
                    ? Component.text("Refreshed " + refreshed + " item(s) from current content.",
                            NamedTextColor.GREEN)
                    : Component.text("Refreshed 0 weapons -- you are carrying none of ours.",
                            NamedTextColor.YELLOW));
        });
        return 1;
    }

    /** Which direction {@link #durability} moves the held gear's wear. */
    private enum DurabilityOp { DAMAGE, REPAIR, SET }

    /**
     * Move the held GEAR's durability, for testing. The wear source Pass 1 needs: nothing wears
     * items in play yet, so without this the break gate and #12's step-9 clamp cannot be produced
     * in-game at all.
     *
     * <p><b>Shields since Slice 2a, and that is completion rather than new scope.</b> 2a gave a
     * broken shield a real consequence -- {@code ShieldBlock.resolve} returns {@code Outcome.NONE},
     * so it stops blocking -- and shipped no way to reach that state: {@code WEAR_PER_BLOCK} is 1
     * against a vanilla shield's ~336 uses, so witnessing the break gate meant roughly 250 blocks,
     * and with Unbreaking III roughly a thousand. A consequence that cannot be produced in-game
     * cannot be gate-witnessed, and an unwitnessable mechanic is exactly what this command exists to
     * prevent. Same argument that put the shield arm on {@code /rpg enchant} in Slice 1.
     *
     * <p>NO new durability logic: {@link WeaponDurability#wear}, {@code repair} and {@code set} are
     * already pure {@code ItemStack} questions and say so, so the kernel is shared rather than
     * dispatched. The only thing that widened is which tags this command will touch.
     *
     * <p>MAIN HAND only, unchanged, matching {@code /rpg enchant}. A shield blocks from either hand,
     * so the gate flow is: hold the shield in the main hand, {@code set} it near-broken, then block
     * with it. One command, one hand, no ambiguity about which item was addressed.
     *
     * Every value goes through the core kernel, so {@code damage} past the floor CLAMPS rather than
     * destroying the item -- this command cannot break the promise it exists to test.
     *
     * Hops to the player's own thread before touching the inventory. A command runs on the command
     * thread, not the player's region thread, which is the contract {@code WeaponRefresher.refresh}
     * states and {@code /rpg refresh} honours.
     *
     * Reports the resulting numbers rather than "done", for the same reason {@code /rpg refresh}
     * reports a count: a no-op and a success must not read alike. The uses-left figure is what the
     * boot gate reads back off the durability bar.
     */
    private static int durability(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                                  DurabilityOp op, int amount) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(
                    Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }

        adapters.scheduler().onEntity(player, () -> {
            ItemStack held = player.getInventory().getItemInMainHand();

            // Scope: our weapons AND our shields, the same boundary /rpg enchant and the gates draw.
            // An untagged vanilla item is not this command's business.
            //
            // A TAG CHECK, not resolveHeldGear, and the difference is deliberate. That resolver also
            // requires the content DEFINITION, because every one of its callers ends in a re-mint
            // and writing state you cannot re-mint leaves an item whose PDC and lore disagree.
            // Durability needs no definition at all -- wear/repair/set are pure ItemStack questions
            // -- so routing through it would newly REFUSE a dangling-id weapon that works today.
            // That would be a behaviour change on the weapon path, which this arm must not make.
            // The dispatch that matters is the one below, and there is none: the kernel is shared.
            if (AccessoryItems.isAccessory(held, adapters.keys())) {
                // An accessory is ours and has no durability at all; say that, rather than the
                // "hold one of our weapons" below, which reads as if it were not ours.
                player.sendMessage(Component.text(AccessoryRefusals.DURABILITY, NamedTextColor.RED));
                return;
            }
            // D1' (2026-11-25): our ARMOR too (the armor_id tag), so a piece is worn, broken and repaired by the same
            // dev commands a weapon is.
            if (WeaponItems.weaponId(held, adapters.keys()).isEmpty()
                    && ShieldItems.shieldId(held, adapters.keys()).isEmpty()
                    && ArmorItems.armorId(held, adapters.keys()).isEmpty()
                    && ToolItems.toolId(held, adapters.keys()).isEmpty()) {
                // A minted tool since 2026-12-02 (GATE-tools TL3 stages a worn diamond pickaxe before the smithing table).
                player.sendMessage(Component.text(
                        "Hold one of our weapons, shields, armor pieces or tools.", NamedTextColor.RED));
                return;
            }

            // A non-Damageable material reports rather than erroring: ember_staff (deleted 2026-11) (blaze_rod) and
            // the Flint Staff (a stick) have no durability by design, and "no durability" is
            // the correct answer, not a failure.
            OptionalInt max = WeaponDurability.maxOf(held);
            if (max.isEmpty()) {
                player.sendMessage(Component.text(
                        held.getType().name().toLowerCase(Locale.ROOT)
                                + " has no durability -- it can never break.",
                        NamedTextColor.YELLOW));
                return;
            }

            int damage = switch (op) {
                case DAMAGE -> WeaponDurability.wear(held, amount);
                case REPAIR -> WeaponDurability.repair(held, amount);
                case SET -> WeaponDurability.set(held, amount);
            };
            // Write the stack back explicitly rather than relying on the main-hand read being a
            // live mirror, and follow WeaponRefresher's habit of an explicit set. updateInventory
            // makes the bar move now rather than at the client's next sync.
            player.getInventory().setItemInMainHand(held);
            player.updateInventory();

            int maximum = max.getAsInt();
            boolean broken = Durability.isBroken(damage, maximum);
            player.sendMessage(Component.text(
                    "%d/%d uses left (damage %d)%s".formatted(
                            maximum - damage, maximum, damage, broken ? " -- BROKEN" : ""),
                    broken ? NamedTextColor.YELLOW : NamedTextColor.GREEN));
        });
        return 1;
    }

    /**
     * The highest slot and candidate index {@code /rpg enchant} will address.
     *
     * A COMMAND-SIDE bound only. {@code EnchantState} deliberately does not cap slot count, because
     * fixed-3-versus-rolled-1-3 is the roster pass's decision and a cap written now would be a
     * number invented before the question was asked. This exists so a dev cannot mint a 400-slot
     * item by typo, which is guarding at the reachable surface rather than in the kernel.
     *
     * <p><b>WAS the literal 2, and it bounded the CANDIDATE index too.</b> On 2026-11-23 the roll grew to four slots and
     * four candidates (the seat's rulings V1 and V2), so both bounds are now read off {@code EnchantRoll}'s constants and
     * cannot drift from what the roll and the table hold.
     */
    private static final int MAX_DEV_SLOT = io.github.butterflysmp.rpg.core.enchant.EnchantRoll.SLOTS - 1;

    /** The highest candidate index {@code /rpg enchant} will address: the roll's and the table's bound, less one. */
    private static final int MAX_DEV_CANDIDATE = io.github.butterflysmp.rpg.core.enchant.EnchantRoll.MAX_CANDIDATES - 1;

    /** Which edit {@link #enchant} makes to the held weapon's enchant state. */
    private enum EnchantOp { CANDIDATE, LEVEL, ACTIVE, DEACTIVATE, CLEAR, SHOW, POOL, ROLLSTATS }

    /**
     * Edit the held weapon's enchant state, for testing. The stand-in for both of the things that
     * will eventually put enchants on an item -- the per-instance roll and the enchant table -- in
     * exactly the way {@code /rpg durability} stood in for auto-wear.
     *
     * Every transition goes through the pure, reddening-tested {@code EnchantState}, so this
     * command cannot construct a state the model forbids. What it CAN do is ask for one, which is
     * why each op pre-validates and answers in English: an IllegalArgumentException escaping into
     * Brigadier reads as an internal error rather than as "you have not unlocked that yet".
     *
     * Hops to the player's own thread before touching the inventory, for the reason
     * {@code /rpg durability} and {@code /rpg refresh} both give: a command runs on the command
     * thread, not the player's region thread.
     *
     * <p><b>Writes then RE-MINTS, rather than patching lore.</b> That routes every edit through
     * {@code WeaponItems.remint} -> {@code carryInstanceData} -> {@code applyLore}, so the lore is
     * rebuilt canonically and the enchant block can never be doubled or left stale. It also means
     * the carry-forward invariant is exercised on every single use of this command rather than
     * only at login, which is where a regression in it would otherwise hide.
     */
    private static int enchant(CommandContext<CommandSourceStack> ctx, AdapterContext adapters,
                               WeaponRegistry weapons, ShieldRegistry shields, ArmorRegistry armor,
                               ToolRegistry tools,
                               EnchantOp op,
                               int slot, int candidate, int level, String enchantId) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(
                    Component.text("Players only.", NamedTextColor.RED));
            return 0;
        }

        adapters.scheduler().onEntity(player, () -> {
            ItemStack held = player.getInventory().getItemInMainHand();

            // Scope: our weapons AND our shields, the same boundary /rpg durability and the gates
            // draw -- widened by exactly one item type, and in ONE place. Every op arm below still
            // has a single call site for the re-mint; see HeldGear.
            HeldGear gear = resolveHeldGear(player, held, weapons, shields, armor, tools, adapters);
            if (gear == null) return;   // resolveHeldGear has already said why

            // THE ROLL POOL (2026-11-22, GATE-vanilla-bows: the seat's ruling H read on the server). The SAME list
            // rollOnAcquire draws from (EnchantRollItems.poolFor): the class filter, then each enchant's requires:.
            // 2026-11-23: "Pool:" is the NORMAL pool (slots 1-3), unchanged in shape; "Unique pool:" is slot 0's, by the
            // gear's element (empty prints nothing after the colon).
            if (op == EnchantOp.POOL) {
                player.sendMessage(Component.text("Pool: " + String.join(", ",
                        io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.normalPoolFor(gear.gear(), io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.durable(held), adapters)),
                        NamedTextColor.GRAY));
                player.sendMessage(Component.text("Unique pool: " + String.join(", ",
                        io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.uniquePoolFor(gear.gear(), io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.durable(held), adapters)),
                        NamedTextColor.GRAY));
                // The columns re-cut (W2, 2026-11-23): slot 0's pool, the enchants naming this gear's id. "Pool:" is now
                // slots 2-3's and "Unique pool:" slot 1's; their wording is unchanged so no older row's line moved.
                player.sendMessage(Component.text("Weapon pool: " + String.join(", ",
                        io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.weaponPoolFor(gear.gear(), io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.durable(held), adapters)),
                        NamedTextColor.GRAY));
                return;
            }

            // THE DEV TALLY (2026-11-23, the seat's amendment): `level` carries the roll count. Writes nothing.
            if (op == EnchantOp.ROLLSTATS) {
                for (String line : io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.rollStats(gear.gear(), io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.durable(held), adapters, level)) {
                    player.sendMessage(Component.text(line, NamedTextColor.GRAY));
                }
                return;
            }

            EnchantState before = EnchantItems.read(held, adapters.keys());

            if (op == EnchantOp.SHOW) {
                // SHOW works on EVERY gear kind now. It refused a shield through Slice 1 and
                // armor through Slice 2, both times for the same reason: showEnchants passes
                // gear.gearClass() into EnchantEffectLine.bare, whose arms dereference it through
                // GearClassLabel.of -- an exhaustive switch with no default arm -- and neither kind
                // had a constant to hand it. Once each got one the refusal had nothing left to
                // protect, and it is gone.
                //
                // It stays gone as the axis grows, and that is the point of the shape rather than
                // luck: a new gear kind cannot reach here without a GearClass constant (gearClassOf
                // is exhaustive over the sealed type) and cannot HAVE one without words in all
                // three GearClassLabel switches. So "SHOW works on it" is enforced by the compiler
                // two steps upstream. Tools arrived in Slice 4 and needed nothing here.
                showEnchants(player, gear, before, adapters);
                return;
            }

            if (op == EnchantOp.CLEAR) {
                if (before.isEmpty() && !EnchantItems.isRolled(held, adapters.keys())) {
                    player.sendMessage(Component.text("This weapon carries no enchant data.",
                            NamedTextColor.YELLOW));
                    return;
                }
                held.editMeta(meta -> EnchantItems.clear(meta, adapters.keys()));
                finishEnchant(player, held, gear, adapters);
                player.sendMessage(Component.text("Enchant data cleared -- both keys removed.",
                        NamedTextColor.GREEN));
                return;
            }

            // Pre-validation, so every refusal is a sentence rather than a stack trace.
            EnchantDefinition enchantDef = null;
            if (op == EnchantOp.CANDIDATE) {
                enchantDef = adapters.enchants().find(enchantId).orElse(null);
                if (enchantDef == null) {
                    player.sendMessage(Component.text("Unknown enchant: " + enchantId, NamedTextColor.RED));
                    String available = adapters.enchants().all().stream()
                            .map(EnchantDefinition::id).collect(Collectors.joining(", "));
                    // An EMPTY list here is the loader having found nothing -- the same defect the
                    // boot warning names, caught from in-game. Say so rather than printing
                    // "Available: " and letting it read like a typo.
                    player.sendMessage(available.isEmpty()
                            ? Component.text("No enchants are loaded at all -- check the boot log "
                                    + "for the content/enchants warning.", NamedTextColor.RED)
                            : Component.text("Available: " + available, NamedTextColor.GRAY));
                    return;
                }
                if (slot > before.slots().size()) {
                    player.sendMessage(Component.text("This weapon has " + before.slots().size()
                            + " slot(s); add to slot " + before.slots().size() + " first.",
                            NamedTextColor.RED));
                    return;
                }
                // 2026-12-19 (U7): a fourth candidate would be cut by the re-mint below, after a green line claiming it
                // was added. Refused before the write. A dev-only sentence, SEAT PLACEHOLDER all the same.
                if (io.github.butterflysmp.rpg.core.enchant.CandidateCap.isFull(before, slot,
                        io.github.butterflysmp.rpg.core.enchant.EnchantRoll.MAX_CANDIDATES)) {
                    player.sendMessage(Component.text("Slot " + slot + " already has "
                            + before.slots().get(slot).candidates().size() + " candidate(s); a column shows at most "
                            + io.github.butterflysmp.rpg.core.enchant.EnchantRoll.MAX_CANDIDATES + ".",
                            NamedTextColor.RED));
                    return;
                }
            } else {
                if (slot >= before.slots().size()) {
                    player.sendMessage(Component.text("This weapon has " + before.slots().size()
                            + " slot(s); slot " + slot + " does not exist.", NamedTextColor.RED));
                    return;
                }
                int candidates = before.slots().get(slot).candidates().size();
                if (op != EnchantOp.DEACTIVATE && candidate >= candidates) {
                    player.sendMessage(Component.text("Slot " + slot + " has " + candidates
                            + " candidate(s).", NamedTextColor.RED));
                    return;
                }
                if (op == EnchantOp.LEVEL || op == EnchantOp.ACTIVE) {
                    String id = before.slots().get(slot).candidates().get(candidate).enchantId();
                    enchantDef = adapters.enchants().find(id).orElse(null);
                    // A per-enchant max_level may be LOWER than the model's. Checked here because
                    // core has no idea which enchants exist.
                    if (op == EnchantOp.LEVEL && enchantDef != null && level > enchantDef.maxLevel()) {
                        player.sendMessage(Component.text(enchantDef.displayName()
                                + "'s maximum level is " + enchantDef.maxLevel() + ".", NamedTextColor.RED));
                        return;
                    }
                    if (op == EnchantOp.ACTIVE
                            && before.slots().get(slot).candidates().get(candidate).isLocked()) {
                        player.sendMessage(Component.text("That candidate is locked (level 0) -- "
                                + "unlock it first: /rpg enchant level " + slot + " " + candidate + " 1",
                                NamedTextColor.RED));
                        return;
                    }
                }
            }

            EnchantState after;
            try {
                after = switch (op) {
                    case CANDIDATE -> before.addCandidate(slot, enchantId);
                    case LEVEL -> before.withLevel(slot, candidate, level);
                    case ACTIVE -> before.withActive(slot, candidate);
                    case DEACTIVATE -> before.withoutActive(slot);
                    // Handled above and returned; listed so the switch stays exhaustive.
                    case CLEAR, SHOW, POOL, ROLLSTATS -> before;   // POOL and ROLLSTATS returned above, before any state was read
                };
            } catch (IllegalArgumentException ex) {
                // The model's own refusals, surfaced verbatim. Reachable for the cases the
                // pre-validation above deliberately does not duplicate -- a duplicate candidate id
                // being the obvious one.
                player.sendMessage(Component.text(ex.getMessage(), NamedTextColor.RED));
                return;
            }

            // A no-op must not wear the same colour as a success. Records give equals() for free,
            // so this costs nothing and catches "I already did that" before it reads as a change.
            if (after.equals(before)) {
                player.sendMessage(Component.text("Nothing changed -- that is already the state.",
                        NamedTextColor.YELLOW));
                return;
            }

            held.editMeta(meta -> EnchantItems.write(meta, after, adapters.keys()));
            finishEnchant(player, held, gear, adapters);

            String name = enchantDef != null ? enchantDef.displayName()
                    : (enchantId != null ? enchantId : "that candidate");
            // DELIBERATELY PARTIAL: three of EnchantOp's six constants, and no default arm.
            //
            // A switch STATEMENT over enum constants is NOT exhaustiveness-checked -- the trap
            // NEXT.md's standing checklist exists to find, and this is the one site in the whole
            // main tree that is still an instance of it. It is not a live bug: SHOW, CLEAR and
            // DEACTIVATE all return before reaching here, so the three arms below cover everything
            // that arrives. But a SEVENTH EnchantOp would fall straight through this block in
            // silence, having already written the state and re-minted the item two lines up -- the
            // player's gear would change and no message would say what happened.
            //
            // Stated rather than defaulted, which is the checklist's own second option: a default
            // that throws would turn a missing message into a command failure AFTER the write, and
            // a half-applied edit is worse than a quiet one. The note this discharges has been owed
            // since the 2026-08-31 audit; the line number in NEXT.md had drifted from 1069 by then.
            switch (op) {
                case CANDIDATE -> player.sendMessage(Component.text("Slot " + slot + " candidate "
                        + (after.slots().get(slot).candidates().size() - 1) + ": " + name
                        + " (locked).", NamedTextColor.GREEN));
                case LEVEL -> player.sendMessage(Component.text(level == 0
                        ? "Slot " + slot + ": " + name + " re-locked."
                        : "Slot " + slot + ": " + name + " unlocked to "
                                + EnchantLoreLines.romanNumeral(level) + ".", NamedTextColor.GREEN));
                case ACTIVE -> {
                    int effective = after.activeLevel(
                            after.slots().get(slot).candidates().get(candidate).enchantId());
                    // The suffix dispatches by effect(), so this says what THIS enchant does -- and
                    // says "inert" when it does nothing here, which is the moment that is
                    // correctable. The full stop is the caller's: it keeps the reply a sentence
                    // like its siblings while the shared string stays exactly what show prints.
                    player.sendMessage(Component.text("Slot " + slot + " active: " + name + " "
                            + EnchantLoreLines.romanNumeral(effective)
                            + gear.effectSuffix(enchantDef, effective,
                                    io.github.butterflysmp.rpg.paper.health.DefenseModifierItems.pieceScore(
                                            player.getInventory().getItemInMainHand(), adapters.keys(), armor))
                            + ".", NamedTextColor.GREEN));
                    // Belt and braces on top of effective()'s max rule: say so, rather than letting
                    // a dev wonder why activating a second copy changed nothing.
                    long copies = after.slots().stream()
                            .filter(s -> s.active().isPresent())
                            .filter(s -> s.active().orElseThrow().enchantId().equals(
                                    after.slots().get(slot).candidates().get(candidate).enchantId()))
                            .count();
                    if (copies > 1) {
                        player.sendMessage(Component.text("Note: that enchant is active in "
                                + copies + " slots. The highest level wins -- they do not stack "
                                + "(provisional; the roster pass decides the real rule).",
                                NamedTextColor.YELLOW));
                    }
                }
                case DEACTIVATE -> player.sendMessage(Component.text("Slot " + slot
                        + " deactivated -- every candidate keeps its level.", NamedTextColor.GREEN));
                case CLEAR, SHOW -> { }
            }
        });
        return 1;
    }

    /**
     * Re-mint the edited weapon back into the player's hand.
     *
     * The re-mint is what rebuilds the lore, so this is also what makes the enchant block appear,
     * change and disappear. Explicit set plus updateInventory for the same reason
     * {@code /rpg durability} does it: the tooltip changes on this command rather than at the
     * client's next sync.
     */
    private static void finishEnchant(Player player, ItemStack held, HeldGear gear,
                                      AdapterContext adapters) {
        player.getInventory().setItemInMainHand(gear.remint(held, adapters));
        player.updateInventory();
    }

    /**
     * The gear {@code /rpg enchant} is editing: ONE {@link GearDefinition}, whatever kind it is.
     *
     * <p>THE CONTAINMENT. {@code enchant} has six op arms and five of them are writes that end in a
     * re-mint. Widening the command by branching per kind inside each arm would multiply all five
     * and guarantee they drift; instead every arm keeps its single call site and this record is the
     * only thing that knows what it is holding.
     *
     * <h2>ONE FIELD, NOT FOUR -- and the three it replaced were a measured trap</h2>
     *
     * This was {@code (String id, WeaponDefinition, ShieldDefinition, ArmorDefinition)} with three
     * nullable fields and three hand-written if-chains. {@code EnchantMenu.PlacedGear} carried the
     * identical shape and a comment recording that both accessors had been TWO-WAY ternaries until
     * armor arrived, when {@code weapon != null ? .. : shield} would have "sent every piece of armor
     * down the shield branch, minting a helmet as a shield with no compiler complaint anywhere".
     *
     * <p>Adding tools would have done it again, and NOT uniformly -- which is the part worth
     * knowing, because it decides what a boot gate can catch:
     *
     * <ul>
     *   <li>{@code remint} and {@code displayName} ended in {@code armor.xxx()} with {@code armor}
     *       null for a tool. Those THROW, loudly, and announce themselves.
     *   <li>{@code gearClass} ended in {@code shield != null ? SHIELD : ARMOR} and would have
     *       returned ARMOR. That is SILENT: the tool draws the armor roster -- Protection, Growth,
     *       Mana Bank -- enchants that can never fire on it. Which is {@code requireGate}'s own
     *       named failure, "sell a player an XP unlock that does nothing", arriving through a door
     *       that check does not watch.
     * </ul>
     *
     * <p>So the fields are gone and every accessor delegates to {@link GearItems}, whose switches
     * are exhaustive over the sealed {@link GearDefinition} with no default arm. A fifth gear kind
     * is now a COMPILE ERROR rather than four silent behaviours, and {@link #displayName} is not a
     * dispatch at all -- it is the interface member.
     */
    /**
     * How {@code /rpg gearscore} re-mints the item it just stamped.
     *
     * <p><b>It reuses {@link #resolveHeldGear}, which is the whole reason this lives here and not in
     * {@code GearScoreDevCommand}.</b> That resolver is the single place a held stack becomes a
     * {@code GearDefinition} of the right kind, and it needs all four registries -- which are already
     * in scope here and would be a four-parameter detour into another class.
     *
     * <p><b>The re-mint is not cosmetic, and skipping it was the first draft's bug.</b> A per-item
     * value that is RENDERED has to be re-rendered wherever it is WRITTEN, or the display is correct
     * only at mint -- boot row V1's failure for the quiver count, in this codebase. Without this,
     * {@code set} would move the damage and leave the tooltip stating the old score, and a gate row
     * that reads the number off the screen would read a lie.
     *
     * <p>Silent on an item of no known kind: {@code resolveHeldGear} has already told the player why,
     * and the PDC write happened regardless. There is nothing to render a score line onto.
     */
    private static GearScoreDevCommand.GearLookup gearScoreRemint(
            WeaponRegistry weapons, ShieldRegistry shields, ArmorRegistry armor, ToolRegistry tools) {
        return (player, held, adapters) -> {
            HeldGear gear = resolveHeldGear(player, held, weapons, shields, armor, tools, adapters);
            if (gear == null) return;   // resolveHeldGear has already said why
            player.getInventory().setItemInMainHand(gear.remint(held, adapters));
            player.updateInventory();
        };
    }

    private record HeldGear(String id, GearDefinition gear) {

        boolean isShield() {
            return gear instanceof ShieldDefinition;
        }

        ItemStack remint(ItemStack held, AdapterContext adapters) {
            return GearItems.remint(held, gear, adapters);
        }

        /** The " -- does X" tail on an ACTIVE reply. Honest for every kind. */
        String effectSuffix(EnchantDefinition enchantDef, int effectiveLevel, int pieceScore) {
            // The Defense rework (2026-12-20): a Protection tail says what the level adds on the held piece, at its score.
            return EnchantEffectLine.of(enchantDef, effectiveLevel, gearClass(), id -> java.util.Optional.empty(),
                    storeType(), pieceScore);
        }

        /** The held weapon's store words (2026-12-23: Deft Hands says one thing on a bow and another on a crossbow). */
        io.github.butterflysmp.rpg.core.weapon.RangerType storeType() {
            return gear instanceof WeaponDefinition weapon ? weapon.storeType()
                    : io.github.butterflysmp.rpg.core.weapon.RangerType.BOW;
        }

        /**
         * The gear's own enchant-gating class. NEVER NULL, and no longer this record's decision:
         * {@code GearItems.gearClassOf} is the single place each kind's roster key is chosen, and
         * the compiler asks it about every new kind.
         */
        GearClass gearClass() {
            return GearItems.gearClassOf(gear);
        }

        /** What to call it in a reply, so {@code show} can name a tool as readily as a weapon. */
        String displayName() {
            return gear.displayName();
        }
    }

    /**
     * Resolve the held item to one of our weapons or one of our shields, or explain why not.
     *
     * <p>Returns null having ALREADY messaged the player, so callers do a bare
     * {@code if (gear == null) return;}. Two refusals, and the second is the load-bearing one:
     *
     * <ul>
     *   <li>No tag at all -- not ours, nothing to edit.
     *   <li>A tag whose content file is gone. REFUSE RATHER THAN HALF-EDIT: writing the enchant
     *       state and then failing to re-mint would leave an item whose PDC and whose lore
     *       disagree, which is the one outcome worse than doing nothing. Same instinct as
     *       {@code RefreshVerdict.Dangling}, and it now covers a dangling {@code shield_id}
     *       exactly as it always covered a dangling {@code weapon_id}.
     * </ul>
     *
     * <p>Weapons are checked first, matching {@code /rpg give}'s resolve order. An item cannot
     * legitimately carry both tags -- nothing mints one that way -- and if one somehow did, being
     * consistent with give is better than being clever here.
     */
    private static HeldGear resolveHeldGear(Player player, ItemStack held, WeaponRegistry weapons,
                                            ShieldRegistry shields, ArmorRegistry armor,
                                            ToolRegistry tools, AdapterContext adapters) {
        // Ruling A4, EXPLICIT: an accessory is ours, so the fall-through below would call it "not
        // one of our weapons..." -- false. Its only caller that can reach here is /rpg enchant;
        // /rpg gearscore set refuses an accessory before it writes anything.
        if (AccessoryItems.isAccessory(held, adapters.keys())) {
            player.sendMessage(Component.text(AccessoryRefusals.ENCHANT, NamedTextColor.RED));
            return null;
        }
        String weaponId = WeaponItems.weaponId(held, adapters.keys()).orElse(null);
        if (weaponId != null) {
            WeaponDefinition definition = weapons.find(weaponId).orElse(null);
            if (definition == null) {
                player.sendMessage(Component.text("'" + weaponId + "' has no content file loaded -- "
                        + "cannot re-mint it, so refusing to edit its enchants.", NamedTextColor.RED));
                return null;
            }
            return new HeldGear(weaponId, definition);
        }

        String shieldId = ShieldItems.shieldId(held, adapters.keys()).orElse(null);
        if (shieldId != null) {
            ShieldDefinition definition = shields.find(shieldId).orElse(null);
            if (definition == null) {
                player.sendMessage(Component.text("'" + shieldId + "' has no content file loaded -- "
                        + "cannot re-mint it, so refusing to edit its enchants.", NamedTextColor.RED));
                return null;
            }
            return new HeldGear(shieldId, definition);
        }

        String armorId = ArmorItems.armorId(held, adapters.keys()).orElse(null);
        if (armorId != null) {
            ArmorDefinition definition = armor.find(armorId).orElse(null);
            if (definition == null) {
                // The same refuse-rather-than-half-edit rule the other two arms apply. A dangling
                // armor_id means no definition to re-mint from, and editing the container without
                // rebuilding the item would leave PDC and lore disagreeing.
                player.sendMessage(Component.text("'" + armorId + "' has no content file loaded -- "
                        + "cannot re-mint it, so refusing to edit its enchants.", NamedTextColor.RED));
                return null;
            }
            return new HeldGear(armorId, definition);
        }

        String toolId = ToolItems.toolId(held, adapters.keys()).orElse(null);
        if (toolId != null) {
            ToolDefinition definition = tools.find(toolId).orElse(null);
            if (definition == null) {
                // The same refuse-rather-than-half-edit rule the other three arms apply.
                player.sendMessage(Component.text("'" + toolId + "' has no content file loaded -- "
                        + "cannot re-mint it, so refusing to edit its enchants.", NamedTextColor.RED));
                return null;
            }
            return new HeldGear(toolId, definition);
        }

        player.sendMessage(Component.text("Hold one of our weapons, shields, armor or tools.",
                NamedTextColor.RED));
        return null;
    }

    /**
     * Print the decoded state AND the raw blob.
     *
     * The raw string is deliberately included: it is the boot gate's evidence that the carry moved
     * BYTES rather than decoding and re-encoding, which is checkable only by comparing the string
     * character for character across a restart. It also makes a decode failure visible -- a blob
     * that is present but reads as empty says so here, where "no enchant data" would not.
     */
    private static void showEnchants(Player player, HeldGear gear,
                                     EnchantState state, AdapterContext adapters) {
        String raw = player.getInventory().getItemInMainHand().getItemMeta()
                .getPersistentDataContainer().get(adapters.keys().enchantData, PersistentDataType.STRING);

        if (raw == null) {
            player.sendMessage(Component.text("This weapon carries no enchant data.", NamedTextColor.YELLOW));
            return;
        }

        player.sendMessage(Component.text(gear.displayName() + " -- " + state.slots().size()
                + " slot(s)", NamedTextColor.AQUA));
        for (int i = 0; i < state.slots().size(); i++) {
            var slot = state.slots().get(i);
            StringBuilder line = new StringBuilder("  Slot " + i + ": [");
            for (int c = 0; c < slot.candidates().size(); c++) {
                if (c > 0) line.append(", ");
                if (c == slot.activeIndex()) line.append('*');
                var cand = slot.candidates().get(c);
                line.append(cand.enchantId()).append(' ')
                        .append(cand.isLocked() ? "locked" : EnchantLoreLines.romanNumeral(cand.level()));
            }
            player.sendMessage(Component.text(line.append(']').toString(), NamedTextColor.GRAY));
        }
        // The Defense rework (2026-12-20): a Protection line says what the level adds on the held piece, at its score.
        int pieceScore = io.github.butterflysmp.rpg.paper.health.DefenseModifierItems.pieceScore(
                player.getInventory().getItemInMainHand(), adapters.keys(), adapters.armor());
        for (var active : state.effective()) {
            player.sendMessage(Component.text("  active: " + active.enchantId() + " "
                    + EnchantLoreLines.romanNumeral(active.level())
                    + EnchantEffectLine.of(adapters.enchants().find(active.enchantId()).orElse(null),
                            active.level(), gear.gearClass(), adapters.weapons()::find,
                            gear.storeType(), pieceScore), NamedTextColor.GRAY));
        }
        player.sendMessage(Component.text("  raw: " + raw, NamedTextColor.DARK_GRAY));
    }

    /** Package-private for {@code CastCommandStoneOnlyTest}, which runs it. */
    static int cast(Player player, String abilityId, AbilityService abilityService,
                            AdapterContext adapters, ProfileService profiles) {

        // RULING 10: A DEV PLAYER'S /rpg cast IS A DEV TOOL -- ANY ability, at any time, with NO cost and
        // NO cooldown. The split is on rpg.command.dev (default: op), the node every other dev
        // instrument checks; rpg.command.cast stays the gate on the command itself, and since 2026-12-24 it is
        // default: op too (Ben: "Just make it OP only"). castUnchecked skips
        // AbilityService.resolve entirely, which is where the cooldown and the mana live, so a dev
        // cast neither spends nor blocks anything -- a stone press right after it is not on cooldown.
        // No profile needed: the dev path gates on nothing the profile holds.
        boolean dev = player.hasPermission(Permissions.DEV);

        // Everyone else who holds rpg.command.cast -- an op without rpg.command.dev, or a player granted the
        // node by a permissions plugin: the gate's input is THE LOADOUT of their cell (PLAN-build-system.md section
        // 2.5.1) -- the same castable set the Ability Stone uses. unlockedAbilities is no longer read
        // (retired in slice 2). If the profile is not loaded yet we cannot know the cell, so we refuse
        // rather than guess -- casting is not urgent enough to risk letting an unloaded player through.
        PlayerProfile profile = profiles.profile(player.getUniqueId()).orElse(null);
        if (profile == null && !dev) {
            player.sendMessage(profileUnavailable(profiles, player));
            return 0;
        }
        Set<String> castable = dev ? Set.of() : adapters.stones().equippedFor(player.getUniqueId(), Optional.of(profile))
                .map(loadout -> Set.copyOf(loadout.ids()))
                .orElse(Set.of());

        // AN ABILITY ONLY THE STONE RUNS (2026-12-24): refused HERE, before the cooldown and the mana, or it would be
        // charged and then thrown out by the engine. After "unknown" and "not in your loadout", which still answer first
        // (such an id falls through to them); before "on cooldown" and "not enough", since waiting would not help.
        var stoneOnly = adapters.stones().abilities().find(abilityId)
                .filter(a -> dev || castable.contains(a.id()))
                .filter(a -> io.github.butterflysmp.rpg.core.ability.CastSpec.stoneOnly(a.cast()));
        if (stoneOnly.isPresent()) {
            player.sendMessage(Component.text("", NamedTextColor.YELLOW)
                    .append(MiniMessage.miniMessage().deserialize(stoneOnly.get().displayName()))
                    .append(Component.text(" is cast with the Ability Stone.")));   // SEAT PLACEHOLDER 2026-12-24
            return 0;
        }

        Location eye = player.getEyeLocation();
        // ViewAim, so /rpg cast is a faithful test instrument for a spread too -- the same
        // reasoning /rpg apply's comment gives for reusing BukkitCombatant.applyStatus rather than
        // a parallel path. A dev command that built a weaker aim would be unable to reproduce the
        // one bug this basis exists to prevent.
        Aim aim = ViewAim.of(eye);

        // Photograph the caster HERE, on the caster's own thread, before the hop below.
        // Taken after the hop it would be the same cross-region read wearing a new type --
        // and on Paper, where both sides of the hop are the main thread, no test could
        // tell. BukkitCombatant.snapshot enforces the thread; this ordering does not.
        CombatantSnapshot caster = BukkitCombatant.snapshot(player, adapters.stats(), adapters.keys());

        // Decide INLINE. cast() reads no world state, and consuming the cooldown
        // and mana here -- rather than inside the region hop below -- is what
        // stops a player spamming the command faster than the hop resolves.
        AbilityService.CastResult result = dev
                ? abilityService.castUnchecked(caster, abilityId, aim)   // ruling 10: the BASE ability, no aspects
                : abilityService.cast(caster, abilityId, aim, castable,
                        adapters.stones().deriveFor(player.getUniqueId(), Optional.of(profile)),
                        // CHRONOS (T4): the kind of the SLOT the id is equipped in, as the stone's; OTHER if none.
                        adapters.stones().equippedFor(player.getUniqueId(), Optional.of(profile))
                                .flatMap(loadout -> loadout.slotOf(abilityId))
                                .map(io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind::ofSlot)
                                .orElse(io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind.OTHER));

        switch (result) {
            case AbilityService.CastResult.Success success -> {
                // A dash steers by WASD, not the look-aim above -- resolve it HERE, on the
                // caster's own thread before the hop, because getCurrentInput() is player
                // state. Every other cast passes through unchanged.
                AbilityService.CastResult.Success toRun = DashAim.resolve(player, success);
                // Resolve and apply on the thread that owns the aim's origin.
                // Everything past this point reads the world: castRay and
                // combatantsNear are illegal anywhere else.
                adapters.scheduler().onRegion(eye, () ->
                        new CastExecutor(new PaperCombatWorld(player.getWorld(), adapters))
                                .execute(toRun));

                player.sendMessage(Component.text("Cast ", NamedTextColor.AQUA)
                        .append(MiniMessage.miniMessage().deserialize(success.ability().displayName())));
                return 1;
            }
            case AbilityService.CastResult.OnCooldown onCooldown -> {
                player.sendMessage(Component.text(
                        "On cooldown for %.1fs".formatted(onCooldown.ticksRemaining() / 20.0),
                        NamedTextColor.GRAY));
                return 0;
            }
            case AbilityService.CastResult.InsufficientResource lacking -> {
                player.sendMessage(Component.text(
                        "Not enough %s: %.0f needed, %.0f available".formatted(
                                lacking.resourceId(), lacking.required(), lacking.available()),
                        NamedTextColor.GRAY));
                return 0;
            }
            case AbilityService.CastResult.UnknownAbility unknown -> {
                player.sendMessage(Component.text("Unknown ability: " + unknown.id(),
                        NamedTextColor.RED));
                return 0;
            }
            case AbilityService.CastResult.Locked locked -> {
                // A half-chosen player and a wrong-kit player fail the same gate but want
                // different advice: one still owes an axis, the other's kit lacks the ability.
                if (!chosen(profile.archetypeId()) || !chosen(profile.elementId())) {
                    player.sendMessage(Component.text(
                            "Choose a class and an element: open the Nexus, then Build.",
                            NamedTextColor.YELLOW));
                } else {
                    player.sendMessage(Component.text(
                            locked.id() + " is not in your loadout.", NamedTextColor.YELLOW));
                }
                return 0;
            }
            case AbilityService.CastResult.Broken ignored -> {
                // Unreachable: /rpg cast goes through AbilityService, which never reads a weapon,
                // and Broken is minted only by WeaponFire.attempt off a held item's durability. The
                // arm exists because CastResult is sealed and this switch has no default -- which
                // is precisely how adding Broken forced every caller to decide what it means.
                return 0;
            }
            case AbilityService.CastResult.Empty ignored -> {
                // Unreachable for Broken's reason exactly: a quiver is a WEAPON's magazine, read off
                // the held item by WeaponFire.attempt, and /rpg cast never touches a weapon.
                //
                // AND THIS ARM IS THE MECHANISM WORKING, NOT CEREMONY. It was written because the
                // compiler refused this file the moment Empty existed -- which is the whole reason
                // both refusals live in the sealed type rather than being paper-local signals. This
                // switch was not in the plan's list of consumers, and nobody would have thought of
                // it; the build named it.
                return 0;
            }
            case AbilityService.CastResult.Reloading ignored -> {
                // Unreachable, same reason as Empty above.
                return 0;
            }
            case AbilityService.CastResult.SummonRefused ignored -> {
                // Unreachable, Broken's reason again: a summon cast is a WEAPON's trigger, decided in WeaponFire.attempt
                // before it is charged (3b); /rpg cast goes through AbilityService.cast, which never mints this.
                return 0;
            }
        }
    }

    /** An axis is chosen once it is anything but the NONE sentinel. */
    private static boolean chosen(String axis) {
        return !PlayerProfile.NONE.equals(axis);
    }

    /**
     * Why this player's profile is unusable, in the words that fit THAT reason.
     *
     * <h2>THIS WAS FOUR COPIES OF ONE LITERAL, AND THE LITERAL WAS WRONG A THIRD OF THE TIME</h2>
     *
     * All four sites said <i>"Your profile is still loading -- try again in a moment."</i> for every
     * empty {@code profile()}. That is right for a load in flight and <b>a lie for a load that
     * already failed</b>: nothing is still happening, so the player retries until they give up.
     *
     * <p>{@code ProfileService.availability} carries the distinction, and this is the one place the
     * commands turn it into a sentence -- so the settings screen, which asks the same question a
     * menu click later, cannot come to answer it differently.
     */
    // PACKAGE-VISIBLE, NOT PRIVATE, SINCE SLICE 10. MenuCommand asks the same question and must
    // not answer it differently -- which is this method's own argument, now with a second caller.
    // Widened rather than copied; a second copy is exactly the four-literals defect it replaced.
    static Component profileUnavailable(ProfileService profiles, Player player) {
        return profiles.availability(player.getUniqueId()) == ProfileService.Availability.UNREADABLE
                ? Component.text(ProfileService.UNREADABLE_PROFILE, NamedTextColor.RED)
                : Component.text(ProfileService.STILL_LOADING, NamedTextColor.GRAY);
    }

    // ------------------------------------------------------------------ /rpg vault

    /** What {@link #vaultCell} calls once both coordinates have been parsed. */
    @FunctionalInterface
    private interface VaultCellAction {
        int apply(CommandContext<CommandSourceStack> ctx, int page, int slot);
    }

    /**
     * The shared tail of {@code store} and {@code take}: {@code <page> <slot>}.
     *
     * <p>Built once and attached under each, for {@link #playerXpTarget}'s reason -- two arms that
     * restate one argument list are two lists that can come to disagree.
     *
     * <p><b>The bounds come from {@code VaultShape}, not from literals</b>, so Brigadier refuses an
     * out-of-range cell before any handler runs and the refusal cannot drift from the storage layer's
     * own validation. The page is converted from the 1-based number an operator types to the
     * zero-based index everything else uses, <b>here and nowhere else</b>.
     */
    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, ?>
            vaultCell(VaultCellAction action) {
        return Commands.argument("page", IntegerArgumentType.integer(1, VaultShape.PAGE_COUNT))
                .then(Commands.argument("slot",
                                IntegerArgumentType.integer(0, VaultShape.SLOTS_PER_PAGE - 1))
                        .executes(ctx -> action.apply(ctx,
                                IntegerArgumentType.getInteger(ctx, "page") - 1,
                                IntegerArgumentType.getInteger(ctx, "slot"))));
    }

    // ------------------------------------------------------------------ /rpg playerxp

    /**
     * The shared tail of both operations: {@code <player> <amount> <levels|xp>}.
     *
     * <p>Built once and attached under each of {@code add} and {@code set}, so the two arms cannot
     * come to disagree about their own argument list -- the same reason {@code PAINTED_SLOTS} is
     * one list used twice rather than two lists checked against each other.
     *
     * <p>{@code ArgumentTypes.player()} rather than a name string: it is the first target-player
     * argument in this plugin, and it brings selector support ({@code @p}, {@code @s}) and
     * tab-completion that a hand-rolled {@code getPlayerExact} does not. The predecessor's
     * "Player not found" arm has no analogue -- Brigadier refuses an unresolvable selector before
     * the handler runs.
     */
    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, ?>
            playerXpTarget(XpGrant.Op op, ProfileService profiles) {
        return Commands.argument("player", ArgumentTypes.player())
                .then(Commands.argument("amount", LongArgumentType.longArg())
                        // The unit is REQUIRED, as it was in the predecessor. A default would make
                        // `/rpg playerxp set bob 13` mean one of two wildly different things -- 13
                        // XP or level 13 -- and the operator would find out afterwards.
                        .then(Commands.literal("xp")
                                .executes(ctx -> playerXp(ctx, op, XpGrant.Unit.XP, profiles)))
                        .then(Commands.literal("levels")
                                .executes(ctx -> playerXp(ctx, op, XpGrant.Unit.LEVELS, profiles)))
                        // Singular accepted, as the predecessor did -- it is what people type.
                        .then(Commands.literal("level")
                                .executes(ctx -> playerXp(ctx, op, XpGrant.Unit.LEVELS, profiles))));
    }

    /**
     * Usage, printed for any incomplete form.
     *
     * <p><b>The second line is not decoration.</b> The level/bar split is the one thing about this
     * command that surprises people, and a javadoc cannot reach the operator standing in the world
     * watching their XP bar not move.
     */
    private static int playerXpUsage(CommandContext<CommandSourceStack> ctx) {
        var sender = ctx.getSource().getSender();
        sender.sendMessage(Component.text(
                "Usage: /rpg playerxp <add|set> <player> <amount> <levels|xp>", NamedTextColor.RED));
        sender.sendMessage(Component.text(
                "This moves the RPG level only. The vanilla XP bar does NOT move -- "
                        + "earning XP from a mob or an orb moves both.", NamedTextColor.GRAY));
        return 0;
    }

    /**
     * Apply one {@code /rpg playerxp} invocation.
     *
     * <h2>*** `set` CAN LOWER LIFETIME XP, AND THAT BREAKS THE MONOTONIC INVARIANT ON PURPOSE ***</h2>
     *
     * {@code PlayerLevel} states that lifetime XP never decreases, and the whole of slice 9 leans
     * on it. <b>This command is the single sanctioned exception</b>, and it is an OPERATOR one:
     * the rule describes what the game does to a player, not what a hand on the dial can do.
     *
     * <p>Recorded here and in {@code ProfileService.setLifetimeXp} because <b>a reader who finds
     * the invariant asserted in one file and contradicted in another will fix one of them</b>, and
     * either fix is wrong -- removing the exception costs the staging instrument, and softening the
     * invariant licenses a second writer that should not exist.
     */
    private static int playerXp(CommandContext<CommandSourceStack> ctx, XpGrant.Op op,
                                XpGrant.Unit unit, ProfileService profiles) {
        var sender = ctx.getSource().getSender();
        Player target;
        try {
            target = ctx.getArgument("player", PlayerSelectorArgumentResolver.class)
                    .resolve(ctx.getSource()).getFirst();
        } catch (CommandSyntaxException error) {
            sender.sendMessage(Component.text(error.getMessage(), NamedTextColor.RED));
            return 0;
        }
        long amount = LongArgumentType.getLong(ctx, "amount");

        PlayerProfile profile = profiles.profile(target.getUniqueId()).orElse(null);
        if (profile == null) {
            sender.sendMessage(profileUnavailable(profiles, target));
            return 0;
        }

        OptionalLong resolved = XpGrant.targetLifetimeXp(op, unit, amount, profile.lifetimeXp());
        if (resolved.isEmpty()) {
            sender.sendMessage(Component.text(XpGrant.ADD_REFUSES_NEGATIVE, NamedTextColor.RED));
            return 0;
        }

        // ONE WRITE, NOT A LOOP. The predecessor chunked by Integer.MAX_VALUE because its
        // addPlayerXp took an int; XpGrant's javadoc records why that loop existed and why it is
        // gone. setLifetimeXp writes through, so the value is on disk before this returns.
        long after = resolved.getAsLong();
        if (!profiles.setLifetimeXp(target.getUniqueId(), after)) {
            sender.sendMessage(profileUnavailable(profiles, target));
            return 0;
        }

        // The EFFECTIVE level, as every player-facing surface shows it (PLAN-level-bonuses.md, L2). Past
        // the active cap the reply also names the CURVE level, because this is the operator's instrument
        // and "set 60 levels" lands on the curve's 60 while every screen reads 50.
        int level = PlayerLevel.effectiveLevel(after);
        int curveLevel = PlayerLevel.levelFor(after);
        String progress = PlayerLevel.isAtActiveCap(after)
                ? "MAX"
                : PlayerLevel.intoCurrentLevel(after) + "/"
                        + (PlayerLevel.intoCurrentLevel(after) + PlayerLevel.xpToNextEffectiveLevel(after).orElseThrow());
        sender.sendMessage(Component.text(
                (op == XpGrant.Op.ADD ? "Added " : "Set ") + amount + " "
                        + (unit == XpGrant.Unit.LEVELS ? "level(s) " : "XP ")
                        + (op == XpGrant.Op.ADD ? "to " : "for ") + target.getName()
                        + " (now level " + level
                        + (curveLevel != level ? " [curve " + curveLevel + "]" : "")
                        + ", " + progress + " into it, "
                        + after + " lifetime).",
                NamedTextColor.GREEN));
        return 1;
    }

    private static Vec3 toVec3(Location location) {
        return new Vec3(location.getX(), location.getY(), location.getZ());
    }

    private static Vec3 toVec3(Vector vector) {
        return new Vec3(vector.getX(), vector.getY(), vector.getZ());
    }
}
