package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.nexus.NexusSlots;
import io.github.butterflysmp.rpg.paper.nexus.LockedItem;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The Nexus settings screen: <b>a hub of settings, not a picker.</b>
 *
 * <p>Which inventory slot the star lives in; and the Ability Stone's slot and its switch:
 *
 * <pre>
 *   Nexus  ->  Settings  ->  Nexus Menu Slot Selector       (the Nexus slot picker)
 *              Settings  ->  Ability Stone Slot Selector    (the stone's picker), and its toggle in place
 * </pre>
 *
 * <p><b>THE SCREEN'S ICONS ARE PLAIN MENU ICONS</b> (Ben, 2026-12-17: a redstone torch header, a Nether Star and an
 * Echo Shard for the two selectors). They are built by {@link MenuIcons#icon}, which writes the menu-icon marker and
 * nothing else, so neither is the real Nexus star nor the real Ability Stone: those are known by their own PDC keys
 * ({@code NexusItems.isNexus}, {@code StoneItems.isStone}), never by material. And none can be taken out: this menu has
 * no input slots and {@code Menu.handleClick} cancels every click first.
 *
 * <p><b>THE STAR HAS NO SWITCH SINCE S9</b> (Ben, 2026-12-06: "2. Yes, there's no live server yet so it doesn't
 * matter"). Its toggle, then at slot 24, is gone. The star is always on: a stored
 * {@code starEnabled=false} is left in the file and read by nothing, and the join and respawn paths converge the star
 * into its slot like anyone's.
 *
 * <p>It WAS the picker until slice 10. The thirty-six choosers moved to
 * {@link NexusSlotPickerMenu}; {@code SettingsMenuLayout}'s javadoc records why they were moved
 * rather than left beside the buttons.
 *
 * <h2>THE FIRST MENU IN THIS PLUGIN THAT WRITES TO A PROFILE, AND THAT IS STILL TRUE</h2>
 *
 * Every other profile write is a command. A menu is reachable in states a command is not: <b>a
 * player rejoining with last session's star already in their inventory can open the hub, and this
 * screen, before their profile has finished loading.</b> The star's right-click handler keys on the
 * item's PDC tag and asks nothing about the profile.
 *
 * <p>So this screen answers by ASKING -- {@link ProfileService#availability} -- and says which of
 * the two refusals applies. <b>"Try again in a moment" is correct for a load in flight and a lie
 * for one that already failed.</b>
 *
 * <h2>*** DISABLING THE STONE REMOVES IT AND TURNS ITS LOCK OFF. BOTH HALVES. ***</h2>
 *
 * {@code NexusLock} refuses the locked slot <b>whether or not it holds a star</b> -- its own
 * javadoc says so. So removing the item while leaving the slot locked hands the player a
 * <b>permanently unusable empty cell</b>, and they will report it as an inventory bug, correctly.
 * See {@link #setStone}. (It was the star's rule first, until S9 took the star's switch away.)
 */
public final class SettingsMenu extends Menu {

    private final AdapterContext adapters;
    private final ProfileService profiles;

    /**
     * How to rebuild the hub for the Back button -- the breadcrumb, captured by whoever opened us.
     *
     * <p><b>A supplier rather than the services a hub needs.</b> It is a breadcrumb and must not
     * become identity; {@code CraftingMenu.Origin} carries that argument and it applies unchanged.
     */
    private final Supplier<Menu> hub;

    public SettingsMenu(Player viewer, AdapterContext adapters, ProfileService profiles,
                        Supplier<Menu> hub) {
        super(viewer, SettingsMenuLayout.SIZE,
                MenuIcons.line("Nexus Settings", NamedTextColor.DARK_GRAY));
        this.adapters = adapters;
        this.profiles = profiles;
        this.hub = hub;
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
        if (click.slot() == SettingsMenuLayout.CLOSE_SLOT) {
            viewer.closeInventory();
            return;
        }
        if (click.slot() == SettingsMenuLayout.BACK_SLOT) {
            // HOP A TICK, DO NOT CLOSE FIRST. Menu.open's measured rule; this screen holds no
            // input slots, so openInventory's implicit close is sufficient.
            adapters.scheduler().onEntity(viewer, () -> hub.get().open());
            return;
        }
        if (click.slot() == SettingsMenuLayout.SLOT_SETTING_SLOT) {
            // THE BREADCRUMB POINTS BACK HERE, not to the hub -- the picker's Back is one step up.
            // It captures THIS screen's own hub supplier, so the chain stays three deep and the
            // picker never has to know what a Nexus hub needs.
            adapters.scheduler().onEntity(viewer, () -> new NexusSlotPickerMenu(
                    viewer, adapters, profiles, NexusSlotPickerMenu.Target.STAR,
                    () -> new SettingsMenu(viewer, adapters, profiles, hub)).open());
            return;
        }
        if (click.slot() == SettingsMenuLayout.STONE_SLOT_SETTING_SLOT) {
            adapters.scheduler().onEntity(viewer, () -> new NexusSlotPickerMenu(
                    viewer, adapters, profiles, NexusSlotPickerMenu.Target.STONE,
                    () -> new SettingsMenu(viewer, adapters, profiles, hub)).open());
            return;
        }
        if (click.slot() == SettingsMenuLayout.STONE_TOGGLE_SETTING_SLOT) {
            setStone(!profiles.stoneEnabled(viewer.getUniqueId()));
        }
        // Filler and the header (HEADER_SLOT) are inert and deliberately have no branch of their own.
    }

    /**
     * The Ability Stone's toggle: the star's former toggle's shape and rules exactly (ruling 2: "the same way the
     * Nexus star is"). Enabling refuses an occupied slot and names it; disabling removes every stone and
     * frees the slot -- the profile write is what takes the lock off, and both happen together.
     */
    private void setStone(boolean enabled) {
        int slot = NexusSlots.stoneChosenSlotOf(viewer, profiles);
        if (slot == io.github.butterflysmp.rpg.paper.nexus.NexusLock.NO_LOCKED_SLOT) {
            viewer.sendMessage(
                    profiles.availability(viewer.getUniqueId()) == ProfileService.Availability.UNREADABLE
                            ? Component.text(ProfileService.UNREADABLE_PROFILE, NamedTextColor.RED)
                            : Component.text(ProfileService.STILL_LOADING, NamedTextColor.GRAY));
            return;
        }
        if (enabled) {
            ItemStack occupant = viewer.getInventory().getItem(slot);
            if (!MenuSafety.isEmpty(occupant)) {
                viewer.sendMessage(Component.text(
                        NexusSlotPickerLayout.slotName(slot)
                                + " is occupied. Clear it or use the Ability Stone slot picker first.",
                        NamedTextColor.RED));
                return;
            }
        }
        if (!profiles.setStoneEnabled(viewer.getUniqueId(), enabled)) {
            viewer.sendMessage(Component.text(ProfileService.STILL_LOADING, NamedTextColor.GRAY));
            return;
        }
        LockedItem stone = adapters.stones().lockedItem(viewer.getUniqueId(), profiles.profile(viewer.getUniqueId()));
        if (enabled) {
            NexusSlots.converge(viewer, stone, slot);
            viewer.sendMessage(Component.text(
                    "The Ability Stone is back, in " + NexusSlotPickerLayout.slotName(slot) + ".",
                    NamedTextColor.AQUA));
        } else {
            NexusSlots.removeAll(viewer, stone);
            viewer.sendMessage(Component.text(
                    "The Ability Stone is off. " + NexusSlotPickerLayout.slotName(slot) + " is yours to use.",
                    NamedTextColor.AQUA));
        }
        render();
    }

    @Override
    protected void onClose(InventoryCloseEvent.Reason reason) {
        // Nothing to return: inputSlots() is empty, so the player never had anything in here.
    }

    private void render() {
        for (int slot : SettingsMenuLayout.FILLER_SLOTS) {
            getInventory().setItem(slot, MenuIcons.filler());
        }
        getInventory().setItem(SettingsMenuLayout.CLOSE_SLOT, MenuIcons.close());
        getInventory().setItem(SettingsMenuLayout.BACK_SLOT,
                MenuIcons.back(Material.ARROW, "the Nexus"));

        getInventory().setItem(SettingsMenuLayout.HEADER_SLOT,
                MenuIcons.icon(HEADER_ICON, headerName(), headerLore()));

        String where = whereOf(NexusSlots.chosenSlotOf(viewer, profiles));
        getInventory().setItem(SettingsMenuLayout.SLOT_SETTING_SLOT,
                MenuIcons.icon(NEXUS_SELECTOR_ICON, nexusSelectorName(), nexusSelectorLore(where)));

        // THE ABILITY STONE'S COLUMN: its selector in row 2, its switch directly below in row 3 (Ben, 2026-12-17).
        String stoneWhere = whereOf(NexusSlots.stoneChosenSlotOf(viewer, profiles));
        getInventory().setItem(SettingsMenuLayout.STONE_SLOT_SETTING_SLOT,
                MenuIcons.icon(STONE_SELECTOR_ICON, stoneSelectorName(), stoneSelectorLore(stoneWhere)));
        boolean stoneEnabled = profiles.stoneEnabled(viewer.getUniqueId());
        getInventory().setItem(SettingsMenuLayout.STONE_TOGGLE_SETTING_SLOT, MenuIcons.icon(
                stoneEnabled ? Material.LIME_DYE : Material.GRAY_DYE,
                MenuIcons.line(stoneEnabled ? "Ability Stone: ON" : "Ability Stone: OFF",
                        stoneEnabled ? NamedTextColor.GREEN : NamedTextColor.GRAY),
                stoneEnabled
                        ? List.of(MenuIcons.line("Click to remove it and free the slot.",
                                NamedTextColor.DARK_GRAY))
                        : List.of(MenuIcons.line("Click to put it back in " + stoneWhere + ".",
                                NamedTextColor.DARK_GRAY))));
    }

    // ---- WHAT THE HEADER AND THE TWO SELECTORS SHOW, as plain values a unit test can read without a server ----
    // (An ItemStack needs a running server; a Material and a Component do not. SettingsMenuTest reads these.)

    /** The header's picture (Ben, 2026-12-17: "a Redstone torch item in the top middle slot"). */
    static final Material HEADER_ICON = Material.REDSTONE_TORCH;

    /** The Nexus selector's picture (Ben, 2026-12-17: "change it's material to Nether Star"). */
    static final Material NEXUS_SELECTOR_ICON = Material.NETHER_STAR;

    /** The stone selector's picture (Ben, 2026-12-17: "change it's material to Echo Shard"). */
    static final Material STONE_SELECTOR_ICON = Material.ECHO_SHARD;

    /** Where an item sits, in words: the picker's cell name, or "not known yet" before the profile has loaded. */
    static String whereOf(int inventorySlot) {
        return inventorySlot == io.github.butterflysmp.rpg.paper.nexus.NexusLock.NO_LOCKED_SLOT
                ? "not known yet"
                : NexusSlotPickerLayout.slotName(inventorySlot);
    }

    /** Ben, 2026-12-17: "a lime name that says "Settings"". GREEN is Minecraft's lime, the "ON" switch's colour. */
    static Component headerName() {
        return MenuIcons.line("Settings", NamedTextColor.GREEN);
    }

    /**
     * Ben, 2026-12-17: lore "Manage your settings here.". SEAT PLACEHOLDER 2026-12-17: the line's colour, GRAY; he gave
     * none.
     */
    static List<Component> headerLore() {
        return List.of(MenuIcons.line("Manage your settings here.", NamedTextColor.GRAY));
    }

    /** Ben, 2026-12-17: "Change the name of the Nexus Slot item to "Nexus Menu Slot Selector"". */
    static Component nexusSelectorName() {
        return MenuIcons.name("Nexus Menu Slot Selector");
    }

    /**
     * Ben, 2026-12-17: first line "Click to move your Nexus Menu" (Light Gray), second line the slot it lies in (Dark
     * grey). SEAT PLACEHOLDER 2026-12-17: the second line's wording, "Currently: &lt;where&gt;", kept from before; he
     * gave none.
     */
    static List<Component> nexusSelectorLore(String where) {
        return List.of(MenuIcons.line("Click to move your Nexus Menu", NamedTextColor.GRAY),
                MenuIcons.line("Currently: " + where, NamedTextColor.DARK_GRAY));
    }

    /**
     * Ben, 2026-12-17: "Same changes as #5 with the Ability Slot item". SEAT PLACEHOLDER 2026-12-17: the name; he gave
     * no wording.
     */
    static Component stoneSelectorName() {
        return MenuIcons.name("Ability Stone Slot Selector");
    }

    /**
     * Ben's #5 shape, for the stone. SEAT PLACEHOLDER 2026-12-17: the first line's wording, and the second line's
     * "Currently: &lt;where&gt;" kept from before; he gave neither.
     */
    static List<Component> stoneSelectorLore(String where) {
        return List.of(MenuIcons.line("Click to move your Ability Stone", NamedTextColor.GRAY),
                MenuIcons.line("Currently: " + where, NamedTextColor.DARK_GRAY));
    }
}
