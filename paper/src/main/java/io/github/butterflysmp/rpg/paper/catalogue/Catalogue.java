package io.github.butterflysmp.rpg.paper.catalogue;

import io.github.butterflysmp.rpg.core.catalogue.CatalogueEntry;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueListing;
import io.github.butterflysmp.rpg.core.catalogue.Discoveries;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.paper.accessory.AccessoryService;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import io.github.butterflysmp.rpg.paper.vault.VaultCodec;
import io.github.butterflysmp.rpg.paper.vault.VaultService;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import io.github.butterflysmp.rpg.storage.AccessoryEntry;
import io.github.butterflysmp.rpg.storage.PlayerAccessories;
import io.github.butterflysmp.rpg.storage.PlayerDiscoveries;
import io.github.butterflysmp.rpg.storage.VaultEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * THE CATALOGUE (the seat's brief, 2026-12-03; Ben: "I'd like to do the Catalogue next"): the listing, the element ids
 * the element filter steps through, and each player's discoveries.
 *
 * <h2>WHERE A DISCOVERY IS DECIDED: ONE PLACE</h2>
 *
 * <p>{@link #possess} is called from the existing slot-change path ({@code RpgListeners.onInventorySlotChange}) and
 * from the join's catch-up, and nowhere else. It reads the gear id off the item ({@link GearIds}) and asks the pure
 * rule ({@link Discoveries#newlyDiscovered}). <b>READ 2026-12-03</b>, in the 26.1.2 server jar: the slot-change event
 * is fired by {@code ServerPlayer$2.slotChanged}, the listener on every menu the player opens, for any changed slot
 * whose container is his own {@code Inventory}, result slots excepted; and {@code ServerPlayer} broadcasts only its
 * CURRENT menu ({@code containerMenu.broadcastChanges} in {@code tick} and {@code take}). So:
 * <ul>
 *   <li><b>armour slots and the off hand: YES</b>, they are his {@code Inventory}; while a chest-type screen is open they
 *       are not in that screen's slots, and the change is broadcast when his own inventory menu is current again;</li>
 *   <li><b>a craft result taken: YES, once it lands in his inventory</b> (the result slot itself is excepted); one held
 *       on the cursor and dropped outside the window never reaches him, and discovers nothing;</li>
 *   <li><b>a pickup: YES</b> ({@code take} broadcasts the current menu, which always holds his inventory slots);</li>
 *   <li><b>an accessory equipped: NO EVENT, and none is needed</b>: the accessory slots are a store of ours, not his
 *       {@code Inventory}, but an equip takes the item from his cursor, which it reached from his inventory, so it was
 *       discovered there. Equipped accessories are read at join by the catch-up.</li>
 * </ul>
 * No periodic scan.
 *
 * <h2>THE CATCH-UP AT JOIN</h2>
 *
 * <p>Once his discoveries file has loaded: his inventory, armour and off hand; his equipped accessories; and his vault.
 * Silent (no chat line); one trace line per discovery, as always.
 */
public final class Catalogue {

    private final List<CatalogueEntry> listing;
    private final Set<String> listedIds;
    /** Every listed id whose rarity is prediscovered (2026-12-17), computed once from the listing. */
    private final Set<String> preDiscovered;
    private final Map<String, GearDefinition> byId;
    private final List<String> elementIds;
    private final io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades smithing;
    private final DiscoveryService discoveries;
    private final Keys keys;
    private final Scheduler scheduler;
    private final Logger log;

    /**
     * @param gear       every definition of the five registries (weapons, armor, shields, tools, accessories)
     * @param elementIds every element id the game declares, in its load order
     * @param smithing   the smithing table's upgrades ({@code content/smithing.yml}), for the detail screen
     */
    public Catalogue(List<? extends GearDefinition> gear, List<String> elementIds,
                     io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades smithing, DiscoveryService discoveries,
                     Keys keys, Scheduler scheduler, Logger log) {
        this.smithing = smithing;
        this.listing = CatalogueListing.of(gear);
        Set<String> ids = new HashSet<>();
        for (CatalogueEntry e : listing) ids.add(e.id());
        this.listedIds = Set.copyOf(ids);
        this.preDiscovered = Discoveries.preDiscovered(listing);
        Map<String, GearDefinition> defs = new LinkedHashMap<>();
        for (GearDefinition g : gear) defs.putIfAbsent(g.id(), g);
        this.byId = Map.copyOf(defs);
        this.elementIds = List.copyOf(elementIds);
        this.discoveries = discoveries;
        this.keys = keys;
        this.scheduler = scheduler;
        this.log = log;
    }

    /** Every listed entry, in the list's order. */
    public List<CatalogueEntry> listing() { return listing; }

    /** The element ids the element filter steps through. */
    public List<String> elementIds() { return elementIds; }

    /** The definition behind a listed id. */
    public Optional<GearDefinition> definition(String id) { return Optional.ofNullable(byId.get(id)); }

    public DiscoveryService discoveries() { return discoveries; }

    /**
     * The smithing upgrade whose RESULT is {@code id}, if the table declares one (a netherite piece): its three inputs
     * are what the detail screen shows (SEAT PLACEHOLDER). Read from {@code content/smithing.yml}, never typed.
     */
    public Optional<io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades.Upgrade> smithingFor(String id) {
        for (var upgrade : smithing.all()) if (upgrade.result().equals(id)) return Optional.of(upgrade);
        return Optional.empty();
    }

    /**
     * The ids his Catalogue shows as discovered: his SAVED ids together with every prediscovered id (Ben, 2026-12-17:
     * "all common, uncommon, and rare items come prediscovered in the catalogue"; {@link Discoveries#isPreDiscovered}).
     * When his file is not loaded (still loading, or failed) it is the prediscovered ids alone, never empty for a listing
     * that has one. The prediscovered ids are never written to his file; the dev command and the selftest snapshot read
     * the SAVED set from {@link DiscoveryService}, not this.
     */
    public Set<String> discoveredBy(UUID playerId) {
        Optional<PlayerDiscoveries> saved = discoveries.discoveries(playerId);
        if (saved.isEmpty()) return preDiscovered;
        Set<String> ids = new HashSet<>(preDiscovered);
        ids.addAll(saved.get().ids());
        return Set.copyOf(ids);
    }

    /**
     * Whether a new discovery of {@code id} sends the chat line. SEAT PLACEHOLDER 2026-12-17 (the seat's H4): a
     * prediscovered id sends NONE, as it was never missing from his Catalogue; EPIC and above announce as before.
     * Package-private, so a unit test can drive the decision without an ItemStack.
     */
    boolean announces(String id, boolean announce) {
        return announce && !preDiscovered.contains(id);
    }

    // --- the one place a discovery is decided -------------------------------------------------------------------

    /**
     * {@code item} is in {@code player}'s possession: discover its gear if it is listed and new. Announced with one chat
     * line when {@code announce} and the gear is not prediscovered ({@link #announces}); the trace line is written
     * either way, and a prediscovered id is still recorded in his file.
     *
     * @return true when this was a new discovery
     */
    public boolean possess(Player player, ItemStack item, String via, boolean announce) {
        Optional<String> carried = GearIds.idOf(item, keys);
        if (carried.isEmpty()) return false;                        // the common case, first: not one of ours
        Optional<GearDefinition> fresh = discover(player.getUniqueId(), player.getName(), carried, via);
        if (fresh.isPresent() && announces(fresh.get().id(), announce)) player.sendMessage(chatLine(fresh.get()));
        return fresh.isPresent();
    }

    /**
     * The item-free half of {@link #possess}, so a unit test can drive it: decide, record, trace.
     *
     * @return the newly discovered definition, or empty
     */
    Optional<GearDefinition> discover(UUID playerId, String playerName, Optional<String> carried, String via) {
        Optional<PlayerDiscoveries> have = discoveries.discoveries(playerId);
        if (have.isEmpty()) return Optional.empty();                 // not loaded: the catch-up reads him at settle
        Optional<String> fresh = Discoveries.newlyDiscovered(carried, listedIds, new HashSet<>(have.get().ids()));
        if (fresh.isEmpty() || !discoveries.add(playerId, fresh.get())) return Optional.empty();
        int total = discoveries.discoveries(playerId).map(PlayerDiscoveries::size).orElse(-1);
        log.info(traceLine(playerName, fresh.get(), via, total));
        return definition(fresh.get());
    }

    /** True for an id the Catalogue lists. */
    public boolean isListed(String id) {
        return listedIds.contains(id);
    }

    /**
     * STAGING ONLY ({@code /rpg catalogue add}, K5): discover {@code id} for him as if he had held it, through the same
     * decision and trace line, {@code via=dev}, with no chat line.
     *
     * @return true when this was a new discovery
     */
    public boolean addByDev(UUID playerId, String playerName, String id) {
        return discover(playerId, playerName, Optional.of(id), "dev").isPresent();
    }

    /** The trace line, by named fields: {@code CATALOGUE DISCOVERED player=Ben id=boltor via=slot-change total=12}. */
    static String traceLine(String playerName, String id, String via, int total) {
        return "CATALOGUE DISCOVERED player=" + playerName + " id=" + id + " via=" + via + " total=" + total;
    }

    /**
     * The chat line on a new discovery (SEAT PLACEHOLDER, CC's wording): "Added to your Catalogue: " in gray, then the
     * item's name in its rarity's colour, through the one place every minted name is coloured.
     */
    static Component chatLine(GearDefinition def) {
        return Component.text("Added to your Catalogue: ", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)
                .append(WeaponItems.displayName(def.displayName(), def.rarity()));
    }

    // --- the catch-up at join -----------------------------------------------------------------------------------

    /**
     * Start his discoveries loading, and once they settle read what he carries, wears and keeps. Called from the join
     * handler AFTER the vault's and the accessories' {@code onJoin}: all three load on the one storage executor, in
     * order, so the accessories have settled by the time his discoveries have. The vault is waited on by its own
     * {@code whenSettled}.
     */
    public void onJoin(Player player, VaultService vaults, AccessoryService accessories) {
        UUID id = player.getUniqueId();
        discoveries.onJoin(id);
        discoveries.whenSettled(id, loaded -> {
            if (loaded.isEmpty()) return;                            // a failed load is logged SEVERE by the service
            // THE THREE HALVES (the seat's F1, 2026-12-03): each runs, and each writes its own CATCHUP line, even if
            // another throws. The boot of 8f8b2720 lost the inventory and accessory halves to one exception.
            scheduler.onEntity(player, () -> {
                log.info(catchUpLine(player.getName(), "inventory", () -> {
                    int n = 0;
                    for (ItemStack item : present(player.getInventory().getContents(), ItemStack::isEmpty)) {
                        if (possess(player, item, "join-inventory", false)) n++;
                    }
                    return Integer.toString(n);
                }, log));
                log.info(catchUpLine(player.getName(), "accessories", () -> {
                    Optional<PlayerAccessories> equipped = accessories.accessories(id);
                    if (equipped.isEmpty()) return "unloaded";
                    int n = 0;
                    for (AccessoryEntry e : equipped.get().entries()) {
                        Optional<ItemStack> item = VaultCodec.decode(e.item());
                        if (item.isPresent() && possess(player, item.get(), "join-accessories", false)) n++;
                    }
                    return Integer.toString(n);
                }, log));
            });
            vaults.whenSettled(id, vault -> scheduler.onEntity(player, () ->
                    log.info(catchUpLine(player.getName(), "vault", () -> {
                        if (vault.isEmpty()) return "unloaded";
                        int n = 0;
                        for (VaultEntry e : vault.get().entries()) {
                            Optional<ItemStack> item = VaultCodec.decode(e.item());
                            if (item.isPresent() && possess(player, item.get(), "join-vault", false)) n++;
                        }
                        return Integer.toString(n);
                    }, log))));
        });
    }

    /**
     * ONE HALF OF THE CATCH-UP, and its line: {@code CATALOGUE CATCHUP player=<name> <half>=<value>}. A half that throws
     * is logged SEVERE with its exception and its line reads {@code <half>=failed:<exception class>}, so the other
     * halves still run and still write theirs.
     */
    static String catchUpLine(String playerName, String half, java.util.function.Supplier<String> body, Logger log) {
        String value;
        try {
            value = body.get();
        } catch (RuntimeException e) {
            log.log(java.util.logging.Level.SEVERE, "Catalogue catch-up's " + half + " half failed for " + playerName, e);
            value = "failed:" + e.getClass().getSimpleName();
        }
        return "CATALOGUE CATCHUP player=" + playerName + " " + half + "=" + value;
    }

    /**
     * EVERY ITEM IN {@code items} THAT IS THERE: a null element and an empty one (air) are skipped, never passed on.
     *
     * <p><b>READ, the 26.1.2 jar:</b> {@code CraftInventoryPlayer.getContents} returns {@code Inventory.getContents}, which
     * is the 36 storage slots followed by every equipment slot ({@code EQUIPMENT_SLOTS_SORTED_BY_INDEX}: the armour and
     * the off hand); {@code CraftInventory.asCraftMirror} turns each empty stack into {@code null}. So {@code getContents}
     * alone is everything he carries, and it holds nulls; {@code List.of} over it threw on the boot of 8f8b2720.
     * Generic over the element, so a unit test can hand it nulls and "air" without a server.
     */
    static <T> List<T> present(T[] items, java.util.function.Predicate<T> empty) {
        List<T> out = new ArrayList<>();
        if (items == null) return out;
        for (T item : items) {
            if (item != null && !empty.test(item)) out.add(item);
        }
        return out;
    }

    // --- the late binding ---------------------------------------------------------------------------------------

    /**
     * {@code AdapterContext}'s handle on the Catalogue, bound at enable once the five registries and the storage
     * executor exist (the {@code Allegiance.Late} pattern). Until bound, every call is a no-op and {@link #get} is empty.
     */
    public static final class Late {
        private volatile Catalogue to;

        public void bind(Catalogue catalogue) {
            this.to = catalogue;
        }

        public Optional<Catalogue> get() {
            return Optional.ofNullable(to);
        }

        /** {@link Catalogue#possess}, announced, from the slot-change path. */
        public void possess(Player player, ItemStack item, String via) {
            Catalogue c = to;
            if (c != null) c.possess(player, item, via, true);
        }

        public void onJoin(Player player, VaultService vaults, AccessoryService accessories) {
            Catalogue c = to;
            if (c != null) c.onJoin(player, vaults, accessories);
        }

        public void onQuit(UUID playerId) {
            Catalogue c = to;
            if (c != null) c.discoveries().onQuit(playerId);
        }
    }
}
