package io.github.butterflysmp.rpg.paper.loot;

import io.github.butterflysmp.rpg.core.keyitem.KeyItemDefinition;
import io.github.butterflysmp.rpg.core.loot.WorldDropEvent;
import io.github.butterflysmp.rpg.core.loot.WorldDropKind;
import io.github.butterflysmp.rpg.core.loot.WorldDropRule;
import io.github.butterflysmp.rpg.core.loot.WorldDrops;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.health.DeathCredit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PiglinBarterEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * THE WORLD DROPS, WIRED (the seat's loot brief, W2 to W10, 2026-12-15). Three hooks, each building a plain
 * {@link WorldDropEvent}, asking core's {@link WorldDrops#decide}, minting what landed through {@link WorldDropMint} for
 * the player found, and ADDING it to the event's own list. Vanilla's drops, chest contents and barter outcome are never
 * removed or changed (W7). {@code RpgListeners} calls the three hooks; nothing here registers a listener.
 *
 * <p>THE PLAYER: a death, the player OUR kill credit names ({@link DeathCredit}); a chest, the player the event names,
 * else the nearest player within {@link #NEAREST_RADIUS} blocks of the container; a barter, the nearest player within
 * {@link #NEAREST_RADIUS} of the piglin (the event names none). None found: nothing of ours is added.
 *
 * <p>THREADING: every hook runs on the thread that raised its event, the one that owns the mob, the container or the
 * piglin. No packet thread reaches here. The rules are an immutable list published through ONE volatile reference.
 */
public final class WorldDropService {

    /** W4, W5: "the NEAREST player within 16 blocks", a sphere measured from the container or the piglin. */
    public static final double NEAREST_RADIUS = 16.0;

    /** What W9's line says about how the player was found. */
    public enum Found {
        NAMED("named"), NEAREST("nearest"), COMMAND("command");

        private final String word;

        Found(String word) {
            this.word = word;
        }

        public String word() {
            return word;
        }
    }

    private volatile List<WorldDropRule> rules = List.of();
    private final Function<String, Optional<? extends GearDefinition>> definitions;
    private final Function<String, Optional<KeyItemDefinition>> keyItems;
    private final AdapterContext adapters;
    private final DeathCredit<Player> credit;
    private final Logger log;

    /**
     * @param definitions an item id's gear definition, in {@code /rpg give}'s order (weapons, shields, armour, tools,
     *                    accessories)
     * @param keyItems    an item id's KEY ITEM definition (E3, the Eye brief, 2026-12-21), asked only when no gear has it
     */
    public WorldDropService(Function<String, Optional<? extends GearDefinition>> definitions,
                            Function<String, Optional<KeyItemDefinition>> keyItems, AdapterContext adapters,
                            DeathCredit<Player> credit, Logger log) {
        this.definitions = definitions;
        this.keyItems = keyItems;
        this.adapters = adapters;
        this.credit = credit;
        this.log = log;
    }

    /** Publishes the loaded rules: a new immutable list, never a mutation of the old one. */
    public void publish(List<WorldDropRule> loaded) {
        this.rules = List.copyOf(loaded);
    }

    public List<WorldDropRule> rules() {
        return rules;
    }

    // --- X1: the dev-only force switch (the seat's gate brief "THE SECOND UPDATE'S ONE GATE", 2026-12-15) ---------

    /** The reply off a dev server: the switch is refused and stays as it was. */
    public static final String FORCE_REFUSED = "The loot force switch is for a dev server only; nothing changed.";

    /**
     * X1: while on, the three REAL hooks roll as if every applicable rule landed ({@link WorldDrops#EVERY_RULE_LANDS}).
     * Nothing else about a hook changes: the same player rule, the same mint, the same line. OFF AT EVERY BOOT: a new
     * service is built in every {@code onEnable}, and a field starts false. Written by the command on the main thread,
     * read by a hook on the thread that raised its event, so it is volatile.
     */
    private volatile boolean forced;

    public boolean forced() {
        return forced;
    }

    /**
     * {@code /rpg loot force on|off}. Refused, and nothing changed, off a dev server: the loot node is already refused
     * there, and this refuses again so that no other caller can turn it on. One {@code WORLDDROP force=} line per change.
     */
    public String force(boolean on, boolean devServer) {
        if (!devServer) return FORCE_REFUSED;
        forced = on;
        log.info(forceLine(on));
        return "Loot force " + (on ? "on" : "off") + (on
                ? ": every world drop rule that applies now lands, for the player each hook finds."
                : ": world drops roll their own chances again.");
    }

    /** The one line a change of the switch writes. */
    static String forceLine(boolean on) {
        return "WORLDDROP force=" + (on ? "on" : "off");
    }

    /** THE ONE READ OF THE SWITCH, and every hook's draw: the real random source, or every rule landing while forced. */
    DoubleSupplier draw() {
        return forced ? WorldDrops.EVERY_RULE_LANDS : ThreadLocalRandom.current()::nextDouble;
    }

    // --- the three hooks ------------------------------------------------------------------------------------------

    /** W3: a death. Exactly the vanilla type, no mob_id of ours, and only with OUR credit naming a player. */
    public void onDeath(EntityDeathEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob instanceof Player) return;
        NamespacedKey type = mob.getType().getKey();
        if (!NamespacedKey.MINECRAFT.equals(type.getNamespace())) return;
        // F10 part 3 (SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN, the plan's Q11): a body of a dragon fight's waves rolls
        // nothing, even a fodder Enderman, which carries no mob_id. Before the roll, so no draw is taken.
        if (mob.getPersistentDataContainer().has(adapters.keys().fightBody, PersistentDataType.STRING)) return;
        boolean ours = mob.getPersistentDataContainer().has(adapters.keys().mobId, PersistentDataType.STRING);
        Optional<Player> killer = credit.killerOf(mob.getUniqueId()).filter(Player::isOnline);
        WorldDropEvent e = new WorldDropEvent(WorldDropKind.MOB_DEATH, type.getKey(), ours, killer.isPresent());
        event.getDrops().addAll(land(e, killer.orElse(null), Found.NAMED, draw()));
    }

    /** W4: a container's roll. The player it names, else the nearest within 16 of the container. */
    public void onChestLoot(LootGenerateEvent event) {
        Optional<String> key = chestKey(event.getLootTable().getKey());
        if (key.isEmpty()) return;
        Player player = null;
        Found found = Found.NAMED;
        if (event.getEntity() instanceof Player named && named.isOnline()) {
            player = named;
        } else {
            Location at = event.getLootContext().getLocation();
            player = nearest(at, at.getWorld() == null ? List.of() : at.getWorld().getPlayers()).orElse(null);
            found = Found.NEAREST;
        }
        WorldDropEvent e = new WorldDropEvent(WorldDropKind.CHEST, key.get(), false, player != null);
        event.getLoot().addAll(land(e, player, found, draw()));
    }

    /** W5: a completed barter. The nearest player within 16 of the piglin. */
    public void onBarter(PiglinBarterEvent event) {
        Location at = event.getEntity().getLocation();
        Player player = nearest(at, at.getWorld().getPlayers()).orElse(null);
        WorldDropEvent e = new WorldDropEvent(WorldDropKind.BARTER, "", false, player != null);
        event.getOutcome().addAll(land(e, player, Found.NEAREST, draw()));
    }

    // --- the landing, shared by the hooks and /rpg loot land ------------------------------------------------------

    /** Decides, mints each landed rule for {@code player}, and logs one W9 line per item. A miss logs nothing. */
    public List<ItemStack> land(WorldDropEvent event, Player player, Found found, DoubleSupplier random) {
        List<WorldDropRule> landed = WorldDrops.decide(rules, event, random);
        if (landed.isEmpty()) return List.of();
        List<ItemStack> out = new ArrayList<>();
        for (WorldDropRule rule : landed) {
            Optional<? extends GearDefinition> def = definitions.apply(rule.item());
            // E3 (the seat's Eye brief, 2026-12-21): an id that is no gear may be a KEY ITEM (the Eye of Enderman), minted
            // by its own door with nothing gear-only rolled. Gear is asked first, as /rpg give asks it.
            Optional<KeyItemDefinition> key = def.isEmpty() ? keyItems.apply(rule.item()) : Optional.empty();
            if (def.isEmpty() && key.isEmpty()) {
                log.warning("WORLDDROP item=" + rule.item() + " is no longer loaded; nothing given");
                continue;
            }
            if (key.isPresent()) out.add(WorldDropMint.mintKeyFor(key.get(), player, adapters));
            else out.add(WorldDropMint.mintFor(def.get(), player, adapters));
            log.info(traceLine(event.kind(), event.key(), rule.item(), player.getName(), found, rule.chance()));
        }
        return out;
    }

    /**
     * W10: {@code /rpg loot land <kind> <key>}, as if every rule of that source had landed, for the caller: the REAL
     * decision (fed {@link WorldDrops#EVERY_RULE_LANDS}) and the REAL mint, then into his inventory, any overflow at
     * his feet. Returns the reply.
     */
    public String landForCommand(Player caller, String kindName, String key) {
        WorldDropKind kind = WorldDropKind.fromName(kindName);
        if (kind == null) return "No source kind '" + kindName + "'. Kinds: mob_death, chest, barter";
        WorldDropEvent e = new WorldDropEvent(kind, kind == WorldDropKind.BARTER ? "" : key, false, true);
        List<ItemStack> items = land(e, caller, Found.COMMAND, WorldDrops.EVERY_RULE_LANDS);
        if (items.isEmpty()) return "No rule for " + kind.key() + (kind == WorldDropKind.BARTER ? "" : " " + key) + ".";
        int dropped = 0;
        for (ItemStack left : caller.getInventory().addItem(items.toArray(new ItemStack[0])).values()) {
            caller.getWorld().dropItem(caller.getLocation(), left);
            dropped++;
        }
        return "Landed " + items.size() + " at " + kind.key() + (kind == WorldDropKind.BARTER ? "" : " " + key)
                + (dropped > 0 ? " (" + dropped + " at your feet: inventory full)" : "") + ".";
    }

    // --- pure parts ---------------------------------------------------------------------------------------------

    /** A chest table's key, the part after {@code minecraft:chests/}; empty for any other table. */
    static Optional<String> chestKey(NamespacedKey table) {
        if (table == null || !NamespacedKey.MINECRAFT.equals(table.getNamespace())) return Optional.empty();
        String path = table.getKey();
        return path.startsWith("chests/") ? Optional.of(path.substring("chests/".length())) : Optional.empty();
    }

    /** The nearest online player to {@code at} within {@link #NEAREST_RADIUS}, measured here, not by the server. */
    static Optional<Player> nearest(Location at, Collection<? extends Player> candidates) {
        if (at == null) return Optional.empty();
        Player best = null;
        double bestSq = NEAREST_RADIUS * NEAREST_RADIUS;
        for (Player p : candidates) {
            if (!p.isOnline() || p.getWorld() != at.getWorld()) continue;
            double sq = p.getLocation().distanceSquared(at);
            if (sq <= bestSq && (best == null || sq < bestSq)) {
                best = p;
                bestSq = sq;
            }
        }
        return Optional.ofNullable(best);
    }

    /** W9's one line per traced drop. */
    static String traceLine(WorldDropKind kind, String key, String item, String player, Found found, double chance) {
        return String.format(Locale.ROOT, "WORLDDROP kind=%s key=%s item=%s player=%s found=%s chance=%s", kind.key(),
                key.isEmpty() ? "-" : key, item, player, found.word(), chance);
    }
}
