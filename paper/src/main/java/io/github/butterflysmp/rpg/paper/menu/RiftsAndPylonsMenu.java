package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Kind;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Place;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Waypoint;
import io.github.butterflysmp.rpg.core.waypoint.WaypointWords;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.waypoint.WaypointService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Supplier;

/**
 * THE RIFTS AND PYLONS SCREEN (the seat's W6, 2026-12-03; Ben: "The tab can be called Rifts and Pylons"). It lists his
 * bed first when he has one (Ben, 2026-12-19: "First in the list"), then the Rifts he may use, then the pylons he may
 * use, each with its name, where it is, the time left and the uses left (his bed: where it is only); a click
 * starts the channel and closes the screen. Two buttons: place my pylon here (saying it replaces his current one, when he
 * has one) and remove my pylon.
 *
 * <p><b>DISPLAY ONLY, by the framework's own guards:</b> {@code Menu.handleClick} cancels every click FIRST, and
 * {@code handleDrag} refuses any drag touching a slot not in {@link #inputSlots}, which is empty; {@link #acceptsInput}
 * refuses every cursor. Nothing here gives, takes or moves an item.
 *
 * <p>The list is read when the screen opens and not refreshed while it is open (CC'S CALL; the alternative is a redraw
 * each second). A click on an entry that went meanwhile is refused by the service, by name.
 */
public final class RiftsAndPylonsMenu extends Menu {

    private final AdapterContext adapters;
    private final Supplier<Menu> hub;
    private final Optional<WaypointService> service;
    private List<Waypoint> shown = List.of();
    /** What each entry cell holds, in order: his bed first when he has one, then {@link #shown}. */
    private List<RiftsAndPylonsLayout.Entry> entries = List.of();

    public RiftsAndPylonsMenu(Player viewer, AdapterContext adapters, Supplier<Menu> hub) {
        super(viewer, RiftsAndPylonsLayout.SIZE, MenuIcons.line("Rifts and Pylons", NamedTextColor.DARK_GRAY));
        this.adapters = adapters;
        this.hub = hub;
        this.service = adapters.waypoints().get();
        render();
    }

    @Override
    protected Set<Integer> inputSlots() {
        return Set.of();
    }

    @Override
    protected boolean acceptsInput(ItemStack cursor) {
        return false;
    }

    @Override
    protected void onClick(MenuClick click) {
        int slot = click.slot();
        if (slot == RiftsAndPylonsLayout.CLOSE_SLOT) {
            viewer.closeInventory();
            return;
        }
        if (slot == RiftsAndPylonsLayout.BACK_SLOT && hub != null) {
            adapters.scheduler().onEntity(viewer, () -> hub.get().open());
            return;
        }
        if (service.isEmpty()) return;
        WaypointService s = service.get();
        // THE ACTION CLOSES (the seat's W6: "a click starts the channel and closes the screen"): the act, then the close,
        // then return; never a hop. MenuNavigationSignatureTest's census lists these three by their act.
        if (slot == RiftsAndPylonsLayout.PLACE_SLOT) {
            s.place(viewer);
            viewer.closeInventory();
            return;
        }
        if (slot == RiftsAndPylonsLayout.REMOVE_SLOT) {
            s.remove(viewer);
            viewer.closeInventory();
            return;
        }
        OptionalInt index = RiftsAndPylonsLayout.entryIndexOf(slot);
        if (index.isEmpty() || index.getAsInt() >= entries.size()) return;
        RiftsAndPylonsLayout.Entry entry = entries.get(index.getAsInt());
        if (entry.bed()) {
            s.startBedChannel(viewer);
            viewer.closeInventory();
            return;
        }
        s.startChannel(viewer, shown.get(entry.waypoint()).id());
        viewer.closeInventory();
        return;
    }

    @Override
    protected void onClose(InventoryCloseEvent.Reason reason) {
        // Nothing to return: inputSlots() is empty, so he never had anything in here.
    }

    // --- the lines, pure ----------------------------------------------------------------------------------------------

    /** An entry's lore: where, time left, uses left, and what a click does. SEAT PLACEHOLDER wording. */
    static List<String> entryLines(Waypoint w, long now) {
        List<String> lines = new ArrayList<>();
        lines.add("Where: " + WaypointWords.where(w));
        lines.add("Time left: " + WaypointWords.timeLeft(w.ticksLeft(now)));
        lines.add("Uses left: " + w.usesLeft());
        lines.add("Click to travel: stand still for 15 s");
        return lines;
    }

    /**
     * His bed's lore (Ben, 2026-12-19): where it is, and what a click does. No time left and no uses left: it has
     * neither (Ben: "Nothing: free, any time"). SEAT PLACEHOLDER wording, the pylon's own two lines.
     */
    static List<String> bedLines(Place bed) {
        return List.of("Where: " + WaypointWords.where(bed), "Click to travel: stand still for 15 s");
    }

    /** The place button's lore: what it costs, and what it replaces when he has one. SEAT PLACEHOLDER wording. */
    static List<String> placeLines(Optional<Waypoint> his) {
        List<String> lines = new ArrayList<>();
        lines.add("Uses all your mana.");
        his.ifPresent(w -> lines.add("Replaces your Pylon at " + WaypointWords.where(w) + "."));
        return lines;
    }

    // --- render ---------------------------------------------------------------------------------------------------

    private void render() {
        long now = Bukkit.getCurrentTick();
        shown = service.map(s -> s.usableBy(viewer)).orElse(List.of());
        // His bed, by the cheap read (no chunk loaded): checked again, validated, at the channel's end.
        Optional<Place> bed = service.flatMap(s -> s.bedOf(viewer))
                .map(l -> new Place(l.getWorld().getName(), l.getX(), l.getY(), l.getZ()));
        entries = RiftsAndPylonsLayout.order(bed.isPresent(), shown.size());
        int cells = RiftsAndPylonsLayout.ENTRY_SLOTS.size();
        for (int i = 0; i < cells; i++) {
            ItemStack icon = null;
            if (i < entries.size()) {
                RiftsAndPylonsLayout.Entry e = entries.get(i);
                icon = e.bed() ? bedIcon(bed.orElseThrow()) : iconFor(shown.get(e.waypoint()), now);
            }
            getInventory().setItem(RiftsAndPylonsLayout.ENTRY_SLOTS.get(i), icon);
        }
        if (entries.isEmpty()) {
            getInventory().setItem(4, MenuIcons.icon(Material.BARRIER,
                    MenuIcons.line("No Rift or Pylon you can use", NamedTextColor.GRAY), List.of()));
        }
        for (int slot : RiftsAndPylonsLayout.FILLER) getInventory().setItem(slot, MenuIcons.filler());
        Optional<Waypoint> his = service.flatMap(s -> s.book().pylonOf(viewer.getUniqueId()));
        getInventory().setItem(RiftsAndPylonsLayout.PLACE_SLOT, MenuIcons.icon(Material.AMETHYST_CLUSTER,
                MenuIcons.name("Place my Pylon here"), gray(placeLines(his))));
        getInventory().setItem(RiftsAndPylonsLayout.REMOVE_SLOT, his.isPresent()
                ? MenuIcons.icon(Material.BARRIER, MenuIcons.name("Remove my Pylon"),
                        gray(List.of("At " + WaypointWords.where(his.get()) + ".")))
                : MenuIcons.icon(Material.GRAY_DYE, MenuIcons.name("Remove my Pylon"),
                        gray(List.of("You have no Pylon."))));
        getInventory().setItem(RiftsAndPylonsLayout.BACK_SLOT,
                hub != null ? MenuIcons.back(Material.ARROW, "the Nexus") : MenuIcons.filler());
        getInventory().setItem(RiftsAndPylonsLayout.CLOSE_SLOT, MenuIcons.close());
    }

    private static ItemStack iconFor(Waypoint w, long now) {
        boolean rift = w.kind() == Kind.RIFT;
        return MenuIcons.icon(rift ? Material.END_PORTAL_FRAME : Material.CRYING_OBSIDIAN,
                MenuIcons.line(WaypointService.name(w), rift ? NamedTextColor.AQUA : NamedTextColor.LIGHT_PURPLE),
                gray(entryLines(w, now)));
    }

    /** His bed: a red bed, "Your Bed" in yellow (SEAT PLACEHOLDER colour, 2026-12-19). */
    private static ItemStack bedIcon(Place bed) {
        return MenuIcons.icon(Material.RED_BED, MenuIcons.line(WaypointWords.BED_NAME, NamedTextColor.YELLOW),
                gray(bedLines(bed)));
    }

    private static List<Component> gray(List<String> lines) {
        return lines.stream().map(l -> MenuIcons.line(l, NamedTextColor.GRAY)).toList();
    }
}
