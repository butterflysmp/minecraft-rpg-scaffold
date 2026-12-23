package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.build.LoadoutResolution.Equipped;
import io.github.butterflysmp.rpg.core.build.LoadoutSlot;
import io.github.butterflysmp.rpg.core.build.PoolDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.storage.PlayerProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The Build screen (PLAN-build-system.md section 3.3): the player's class, element and loadout, reached
 * from the Nexus at slot 21. <b>It is the only writer of the cell and the loadout</b>: {@code /rpg class},
 * {@code /rpg element} and the dev {@code /rpg build set} are deleted in this slice.
 *
 * <p>Row 1 opens the class and element pickers; row 2 opens the Ultimate / Active 1 / Active 2 pickers,
 * each offering only what the cell's pool lists in that role ({@code BuildRules}). Rows 3 and 4 are the
 * aspect and fragment cells. The fragment row is LIVE since slice 4 (four slots, one of each, ruling
 * 11) and the aspect row since slice 5 (two slots; an aspect whose target is not equipped reads INACTIVE).
 * Every slot has "Empty this slot" in its picker (ruling 23).
 *
 * <h2>EVERY ICON IS RENDERED HERE; NONE IS A REAL ITEM</h2>
 *
 * {@link #inputSlots()} is empty and {@link #acceptsInput} is unconditionally false -- the Nexus slot
 * picker's anti-dupe rule -- so no gesture can move anything in or out. And no icon is ever a copy of
 * a real item: an ability cell is a plain {@link MenuIcons#icon}, never a minted Ability Stone, so even
 * an icon that escaped would be an inert pane with a name.
 */
public final class BuildMenu extends Menu {

    private final AdapterContext adapters;
    private final ProfileService profiles;

    /** How to rebuild the Nexus for the Back button -- the breadcrumb, captured by the opener. */
    private final Supplier<Menu> hub;

    public BuildMenu(Player viewer, AdapterContext adapters, ProfileService profiles, Supplier<Menu> hub) {
        super(viewer, BuildMenuLayout.SIZE, MenuIcons.line("Build", NamedTextColor.DARK_GRAY));
        this.adapters = adapters;
        this.profiles = profiles;
        this.hub = hub;
        render();
    }

    /** NONE: every cell is a button. See the class javadoc. */
    @Override
    protected Set<Integer> inputSlots() {
        return Set.of();
    }

    /** UNCONDITIONALLY FALSE: there is no cursor content this screen should accept. */
    @Override
    protected boolean acceptsInput(ItemStack cursor) {
        return false;
    }

    @Override
    protected void onClick(MenuClick click) {
        int slot = click.slot();
        if (slot == BuildMenuLayout.CLOSE_SLOT) {
            viewer.closeInventory();
            return;
        }
        if (slot == BuildMenuLayout.BACK_SLOT) {
            // Hop a tick, no explicit close: this screen holds no input slots (Menu.open's rule).
            adapters.scheduler().onEntity(viewer, () -> hub.get().open());
            return;
        }
        if (slot == BuildMenuLayout.CLASS_SLOT) {
            openPicker(BuildPickerMenu.Kind.CLASS);
            return;
        }
        if (slot == BuildMenuLayout.ELEMENT_SLOT) {
            openPicker(BuildPickerMenu.Kind.ELEMENT);
            return;
        }
        java.util.OptionalInt aspectSlot = BuildMenuLayout.aspectIndexAt(slot);
        if (aspectSlot.isPresent()) {
            if (pool().isEmpty()) {
                viewer.sendMessage(Component.text("Choose a class and an element first.", NamedTextColor.YELLOW));
                return;
            }
            openPicker(BuildPickerMenu.Kind.ASPECT, aspectSlot.getAsInt());
            return;
        }
        java.util.OptionalInt fragmentSlot = BuildMenuLayout.fragmentIndexAt(slot);
        if (fragmentSlot.isPresent()) {
            if (pool().isEmpty()) {
                viewer.sendMessage(Component.text("Choose a class and an element first.", NamedTextColor.YELLOW));
                return;
            }
            openPicker(BuildPickerMenu.Kind.FRAGMENT, fragmentSlot.getAsInt());
            return;
        }
        Optional<LoadoutSlot> loadoutSlot = BuildMenuLayout.loadoutSlotAt(slot);
        if (loadoutSlot.isEmpty()) return;   // filler
        if (pool().isEmpty()) {
            viewer.sendMessage(Component.text("Choose a class and an element first.", NamedTextColor.YELLOW));
            return;
        }
        openPicker(BuildPickerMenu.Kind.of(loadoutSlot.get()));
    }

    private void openPicker(BuildPickerMenu.Kind kind) {
        openPicker(kind, -1);
    }

    /** {@code fragmentSlot} is the 0-based fragment slot for {@code Kind.FRAGMENT}, and -1 otherwise. */
    private void openPicker(BuildPickerMenu.Kind kind, int fragmentSlot) {
        Supplier<Menu> back = () -> new BuildMenu(viewer, adapters, profiles, hub);
        adapters.scheduler().onEntity(viewer, () ->
                new BuildPickerMenu(viewer, adapters, profiles, kind, fragmentSlot, back).open());
    }

    @Override
    protected void onClose(InventoryCloseEvent.Reason reason) {
        // Nothing to return: inputSlots() is empty, so the player never had anything in here.
    }

    private Optional<PlayerProfile> profile() {
        return profiles.profile(viewer.getUniqueId());
    }

    private Optional<PoolDefinition> pool() {
        return profile().flatMap(p -> adapters.stones().pools().find(p.archetypeId(), p.elementId()));
    }

    private void render() {
        for (int slot : BuildMenuLayout.FILLER_SLOTS) getInventory().setItem(slot, MenuIcons.filler());
        getInventory().setItem(BuildMenuLayout.CLOSE_SLOT, MenuIcons.close());
        getInventory().setItem(BuildMenuLayout.BACK_SLOT, MenuIcons.back(Material.ARROW, "the Nexus"));

        Optional<PlayerProfile> profile = profile();
        getInventory().setItem(BuildMenuLayout.CLASS_SLOT, axisIcon(Material.NAME_TAG, "Class",
                profile, PlayerProfile::archetypeId, BuildMenu::classLabel));
        getInventory().setItem(BuildMenuLayout.ELEMENT_SLOT, axisIcon(Material.GLOWSTONE_DUST, "Element",
                profile, PlayerProfile::elementId, this::elementLabel));

        Optional<Equipped> equipped = adapters.stones().equippedFor(viewer.getUniqueId(), profile);
        boolean unusable = adapters.stones().storeUnavailable(viewer.getUniqueId());
        for (LoadoutSlot slot : LoadoutSlot.values()) {
            getInventory().setItem(BuildMenuLayout.slotOf(slot), loadoutIcon(slot, equipped, unusable));
        }

        // THE ASPECT ROW, LIVE (slice 5): the current cell's two slots, as equipped. An aspect whose target is
        // not equipped stays slotted and reads INACTIVE (amendment 2).
        List<String> aspects = adapters.stones().equippedAspects(viewer.getUniqueId(), profile);
        java.util.Set<String> equippedIds = equipped.map(e -> java.util.Set.copyOf(e.ids())).orElse(java.util.Set.of());
        for (int i = 0; i < BuildMenuLayout.ASPECT_SLOTS.size(); i++) {
            getInventory().setItem(BuildMenuLayout.ASPECT_SLOTS.get(i),
                    aspectIcon(i, pool().isPresent() ? aspects.get(i) : null, pool().isPresent(), unusable, equippedIds));
        }
        // THE FRAGMENT ROW, LIVE (slice 4): the current cell's four slots, as equipped.
        List<String> fragments = adapters.stones().equippedFragments(viewer.getUniqueId(), profile);
        boolean pooled = pool().isPresent();
        for (int i = 0; i < BuildMenuLayout.FRAGMENT_SLOTS.size(); i++) {
            getInventory().setItem(BuildMenuLayout.FRAGMENT_SLOTS.get(i),
                    fragmentIcon(i, pooled ? fragments.get(i) : null, pooled, unusable, equippedIds));
        }
    }

    /**
     * A class or element cell. An unreadable or still-loading profile says so rather than showing a
     * choice it does not know. The axis is read from the PROFILE, not mapped through an Optional: a null
     * class survives load (PLAN-accessories 8.4) and must read as "none", not as "profile unavailable".
     */
    private ItemStack axisIcon(Material material, String axis, Optional<PlayerProfile> profile,
                               java.util.function.Function<PlayerProfile, String> read,
                               java.util.function.Function<String, Component> label) {
        if (profile.isEmpty()) {
            return MenuIcons.icon(material, MenuIcons.name(axis),
                    List.of(MenuIcons.line(profileUnavailableText(), NamedTextColor.RED)));
        }
        String value = read.apply(profile.get());
        boolean chosen = value != null && !PlayerProfile.NONE.equals(value);
        Component name = MenuIcons.line(axis + ": ", NamedTextColor.GRAY)
                .append(chosen ? label.apply(value) : Component.text("none", NamedTextColor.DARK_GRAY));
        return MenuIcons.icon(material, name,
                List.of(MenuIcons.line("Click to choose.", NamedTextColor.DARK_GRAY)));
    }

    private static Component classLabel(String classId) {
        return Component.text(capitalised(classId), NamedTextColor.WHITE);
    }

    private Component elementLabel(String elementId) {
        return adapters.elements().find(elementId)
                .map(def -> MiniMessage.miniMessage().deserialize(def.displayName()))
                .orElse(Component.text(elementId, NamedTextColor.WHITE));
    }

    /** One loadout cell: the equipped ability, "(empty)", or "choose a class and an element first". */
    private ItemStack loadoutIcon(LoadoutSlot slot, Optional<Equipped> equipped, boolean unusable) {
        String input = BuildMenuLayout.inputLabel(slot);
        String role = slot == LoadoutSlot.ULTIMATE ? "Ultimate" : "Active";
        if (equipped.isEmpty()) {
            return MenuIcons.icon(Material.GRAY_STAINED_GLASS_PANE,
                    MenuIcons.line(input + ": " + role, NamedTextColor.DARK_GRAY),
                    List.of(MenuIcons.line("Choose a class and an element first.", NamedTextColor.DARK_GRAY)));
        }
        Optional<String> id = equipped.get().idFor(slot);
        Optional<AbilityDefinition> ability = id.flatMap(i -> adapters.stones().abilities().find(i));
        Material material = slot == LoadoutSlot.ULTIMATE ? Material.AMETHYST_CLUSTER : Material.PRISMARINE_SHARD;
        if (ability.isEmpty()) {
            // AN EMPTY SLOT (T7): its words exactly as before -- "Q: (empty)", the role line, a blank, the click line.
            // The blank is the assembler's: the role line is a block, the click line the footer.
            Component name = MenuIcons.line(input + ": ", NamedTextColor.GRAY).append(
                    Component.text("(empty)", NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false));
            return MenuIcons.icon(material, name, new io.github.butterflysmp.rpg.paper.weapon.Tooltip(
                    List.of(MenuIcons.line(role + (equipped.get().fromDefault() ? " -- the default" : ""),
                            NamedTextColor.DARK_GRAY)),
                    List.of(), List.of(), List.of(), List.of(), List.of(clickLine(unusable, true))).lines());
        }
        AbilityDefinition def = ability.get();
        // THE NUMBERS COME FROM THE DERIVED DEFINITION -- the same derive the cast uses (section 2.4.1), so the
        // tooltip and the cast cannot disagree. A changed number shows its base in dark gray: "Damage: 9  (12)".
        AbilityDefinition derived = adapters.stones()
                .deriveFor(viewer.getUniqueId(), profiles.profile(viewer.getUniqueId())).apply(def);
        int at = BuildMenuLayout.slotOf(slot);
        selftestName(at, BuildLore.selftestName(input, def.displayName()));
        return MenuIcons.icon(material, BuildLore.name(def.displayName(), input),
                abilityCellLore(def, derived, slot, adapters.stones().pools(), adapters.elements(),
                        equipped.get().fromDefault(), unusable));
    }

    /**
     * A FILLED Ultimate or Active cell's lore (Ben's "Full item layout", 2026-12-21): the number block, the description,
     * the footer ("Fire Mage Ultimate", with " -- the default" when the loadout is the pool's default) and the click line.
     * The picker's option is built by the same {@link BuildLore#ability}.
     */
    static List<Component> abilityCellLore(AbilityDefinition def, AbilityDefinition derived, LoadoutSlot slot,
                                           io.github.butterflysmp.rpg.core.build.PoolRegistry pools,
                                           io.github.butterflysmp.rpg.paper.content.ElementRegistry elements,
                                           boolean fromDefault, boolean unusable) {
        return BuildLore.ability(def, derived, footerOf(slot, def, pools), elements, fromDefault,
                List.of(clickLine(unusable, true)));
    }

    /**
     * The footer of an ability in {@code slot}'s role: the ability's OWN element (Ben, 2026-12-21: "Make it read as
     * Kinetic"), the pools' one class, "Ultimate" or "Active".
     */
    static io.github.butterflysmp.rpg.core.build.BuildFooter footerOf(LoadoutSlot slot, AbilityDefinition def,
                                                                     io.github.butterflysmp.rpg.core.build.PoolRegistry pools) {
        return io.github.butterflysmp.rpg.core.build.BuildFooter.of(slot == LoadoutSlot.ULTIMATE
                ? io.github.butterflysmp.rpg.core.build.BuildFooter.Kind.ULTIMATE
                : io.github.butterflysmp.rpg.core.build.BuildFooter.Kind.ACTIVE, def.id(), def.element(), pools.all());
    }

    /** "Click to change." (or "choose." for an empty slot), dark gray; or the red "Build unavailable" line. */
    static Component clickLine(boolean unusable, boolean filled) {
        return unusable
                ? MenuIcons.line("Build unavailable -- changes cannot be saved.", NamedTextColor.RED)
                : MenuIcons.line("Click to " + (filled ? "change." : "choose."), NamedTextColor.DARK_GRAY);
    }

    /**
     * One fragment cell: the slotted fragment (its own icon, name and modifiers), an empty slot, or "choose a
     * class and an element first". Rendered here as an icon -- never a minted item.
     */
    private ItemStack fragmentIcon(int index, String id, boolean pooled, boolean unusable,
                                   java.util.Set<String> equippedIds) {
        String label = "Fragment " + (index + 1);
        if (!pooled) {
            return MenuIcons.icon(Material.GRAY_STAINED_GLASS_PANE, MenuIcons.line(label, NamedTextColor.DARK_GRAY),
                    List.of(MenuIcons.line("Choose a class and an element first.", NamedTextColor.DARK_GRAY)));
        }
        Optional<io.github.butterflysmp.rpg.core.build.FragmentDefinition> fragment =
                id == null ? Optional.empty() : adapters.stones().fragments().find(id);
        if (fragment.isEmpty()) {
            return MenuIcons.icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                    MenuIcons.name(label + ": (empty)"), List.of(clickLine(unusable, id != null)));
        }
        selftestName(BuildMenuLayout.FRAGMENT_SLOTS.get(index), BuildLore.selftestName(label, fragment.get().displayName()));
        return MenuIcons.icon(fragmentMaterial(fragment.get()), BuildLore.name(fragment.get().displayName(), null),
                fragmentCellLore(fragment.get(), adapters.stones().abilities(), equippedIds, adapters.stones().pools(),
                        adapters.elements(), unusable));
    }

    /**
     * A FILLED fragment cell's lore: the red INACTIVE line first and alone for a behaviour fragment whose target is not
     * equipped (section 7.3, the aspect cell's rule), then {@link BuildLore#fragment}'s blocks and the click line.
     */
    static List<Component> fragmentCellLore(io.github.butterflysmp.rpg.core.build.FragmentDefinition fragment,
                                            io.github.butterflysmp.rpg.core.ability.AbilityRegistry abilities,
                                            java.util.Set<String> equippedIds,
                                            io.github.butterflysmp.rpg.core.build.PoolRegistry pools,
                                            io.github.butterflysmp.rpg.paper.content.ElementRegistry elements,
                                            boolean unusable) {
        Component inactive = fragment.behavioural() && !equippedIds.contains(fragment.target())
                ? BuildLore.inactive(abilities, fragment.target()) : null;
        return BuildLore.fragment(fragment, abilities, inactive, fragmentFooter(fragment.id(), pools), elements,
                List.of(clickLine(unusable, true)));
    }

    /** A fragment's footer: no element (SEAT PLACEHOLDER 2026-12-21), the pools' one class, "Fragment". */
    static io.github.butterflysmp.rpg.core.build.BuildFooter fragmentFooter(String id,
                                                                           io.github.butterflysmp.rpg.core.build.PoolRegistry pools) {
        return io.github.butterflysmp.rpg.core.build.BuildFooter.of(
                io.github.butterflysmp.rpg.core.build.BuildFooter.Kind.FRAGMENT, id, null, pools.all());
    }

    /**
     * An aspect's footer: its OWN element when its file declares one, else its TARGET ability's own element (SEAT PLACEHOLDER
     * 2026-12-22, OPEN FOR BEN; Ben, of Time Bomb: "It is fire"), the pools' one class, "Aspect".
     */
    static io.github.butterflysmp.rpg.core.build.BuildFooter aspectFooter(io.github.butterflysmp.rpg.core.build.AspectDefinition aspect,
                                                                         io.github.butterflysmp.rpg.core.ability.AbilityRegistry abilities,
                                                                         io.github.butterflysmp.rpg.core.build.PoolRegistry pools) {
        return io.github.butterflysmp.rpg.core.build.BuildFooter.of(
                io.github.butterflysmp.rpg.core.build.BuildFooter.Kind.ASPECT, aspect.id(),
                aspect.footerElement(abilities.find(aspect.target()).map(AbilityDefinition::element).orElse(null)), pools.all());
    }

    /** The fragment's authored icon; the loader refused any icon that names no item, so this cannot miss. */
    static Material fragmentMaterial(io.github.butterflysmp.rpg.core.build.FragmentDefinition fragment) {
        Material material = Material.matchMaterial(fragment.icon().toUpperCase(java.util.Locale.ROOT));
        // A bad icon name falls back to the fragment picker's own icon, not a BARRIER: a fragment that loaded
        // is usable, and BARRIER now means "can't use / locked" (the seat's N2; PLAN-nexus-polish.md B5).
        return material == null ? Material.AMETHYST_SHARD : material;
    }

    /**
     * One aspect cell: the slotted aspect -- ACTIVE, or INACTIVE when its target is not equipped (amendment 2)
     * -- an empty slot, or "choose a class and an element first". Rendered here; never an item.
     */
    private ItemStack aspectIcon(int index, String id, boolean pooled, boolean unusable, java.util.Set<String> equippedIds) {
        String label = "Aspect " + (index + 1);
        if (!pooled) {
            return MenuIcons.icon(Material.GRAY_STAINED_GLASS_PANE, MenuIcons.line(label, NamedTextColor.DARK_GRAY),
                    List.of(MenuIcons.line("Choose a class and an element first.", NamedTextColor.DARK_GRAY)));
        }
        Optional<io.github.butterflysmp.rpg.core.build.AspectDefinition> aspect =
                id == null ? Optional.empty() : adapters.stones().aspects().find(id);
        if (aspect.isEmpty()) {
            return MenuIcons.icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                    MenuIcons.name(label + ": (empty)"), List.of(clickLine(unusable, id != null)));
        }
        selftestName(BuildMenuLayout.ASPECT_SLOTS.get(index), BuildLore.selftestName(label, aspect.get().displayName()));
        return MenuIcons.icon(Material.FIRE_CHARGE, BuildLore.name(aspect.get().displayName(), null),
                aspectCellLore(aspect.get(), adapters.stones().abilities(), equippedIds, adapters.stones().pools(),
                        adapters.elements(), unusable));
    }

    /**
     * A FILLED aspect cell's lore: the red INACTIVE line first and alone when its target is not equipped (amendment 2),
     * then {@link BuildLore#aspect}'s blocks and the click line.
     */
    static List<Component> aspectCellLore(io.github.butterflysmp.rpg.core.build.AspectDefinition aspect,
                                          io.github.butterflysmp.rpg.core.ability.AbilityRegistry abilities,
                                          java.util.Set<String> equippedIds,
                                          io.github.butterflysmp.rpg.core.build.PoolRegistry pools,
                                          io.github.butterflysmp.rpg.paper.content.ElementRegistry elements,
                                          boolean unusable) {
        Component inactive = equippedIds.contains(aspect.target()) ? null : BuildLore.inactive(abilities, aspect.target());
        return BuildLore.aspect(aspect, abilities, inactive, aspectFooter(aspect, abilities, pools), elements,
                List.of(clickLine(unusable, true)));
    }

    private String profileUnavailableText() {
        return profiles.availability(viewer.getUniqueId()) == ProfileService.Availability.UNREADABLE
                ? ProfileService.UNREADABLE_PROFILE : ProfileService.STILL_LOADING;
    }

    static String capitalised(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
