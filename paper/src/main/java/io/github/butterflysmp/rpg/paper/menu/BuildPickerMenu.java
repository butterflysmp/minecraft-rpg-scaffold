package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.build.BuildRules;
import io.github.butterflysmp.rpg.core.build.LoadoutResolution.Equipped;
import io.github.butterflysmp.rpg.core.build.LoadoutSlot;
import io.github.butterflysmp.rpg.core.build.PoolDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.build.BuildService;
import io.github.butterflysmp.rpg.paper.profile.ProfileService;
import io.github.butterflysmp.rpg.storage.CellLoadout;
import io.github.butterflysmp.rpg.storage.PlayerBuild;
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
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Supplier;

/**
 * One of the Build screen's five choices: the class, the element, the Ultimate, Active 1 or Active 2
 * (PLAN-build-system.md section 3.3). ONE picker for all five, as {@code NexusSlotPickerMenu} is one for
 * both locked items; {@link Kind} says which.
 *
 * <p><b>What is offered is {@code BuildRules}' answer, never this class's</b>: the pools' classes, the
 * elements with a pool for the class (FIRE only at ship, ruling 7), and for a loadout slot only what the
 * cell's pool lists in that role. A pick is saved, then the Build screen reopens showing it.
 *
 * <p>Like the Build screen it has <b>no input slots</b> and every option is an icon rendered here, so
 * nothing can leave it -- see {@code BuildMenu}.
 */
public final class BuildPickerMenu extends Menu {

    /** Which choice this picker makes. */
    public enum Kind {
        CLASS, ELEMENT, ULTIMATE, ACTIVE_1, ACTIVE_2,
        /** One of the four fragment slots (slice 4); which one is the picker's {@code slotIndex}. */
        FRAGMENT,
        /** One of the two aspect slots (slice 5); which one is the picker's {@code slotIndex}. */
        ASPECT;

        static Kind of(LoadoutSlot slot) {
            return switch (slot) {
                case ULTIMATE -> ULTIMATE;
                case ACTIVE_1 -> ACTIVE_1;
                case ACTIVE_2 -> ACTIVE_2;
            };
        }

        /** The loadout slot this picks, or empty for the class and element pickers. */
        Optional<LoadoutSlot> loadoutSlot() {
            return switch (this) {
                case CLASS, ELEMENT, FRAGMENT, ASPECT -> Optional.empty();
                case ULTIMATE -> Optional.of(LoadoutSlot.ULTIMATE);
                case ACTIVE_1 -> Optional.of(LoadoutSlot.ACTIVE_1);
                case ACTIVE_2 -> Optional.of(LoadoutSlot.ACTIVE_2);
            };
        }
    }

    private final AdapterContext adapters;
    private final ProfileService profiles;
    private final Kind kind;

    /** How to rebuild the Build screen, for Back and after a pick. */
    private final Supplier<Menu> build;

    /** The 0-based slot this picker fills, for {@link Kind#FRAGMENT} and {@link Kind#ASPECT}; -1 otherwise. */
    private final int slotIndex;

    /** The ids on offer, in option order. Read once per render; a click indexes into it. */
    private List<String> options = List.of();

    /** The option that EMPTIES a fragment slot. Not an id: no fragment file can be named with no characters. */
    static final String EMPTY_THE_SLOT = "";

    public BuildPickerMenu(Player viewer, AdapterContext adapters, ProfileService profiles, Kind kind,
                           Supplier<Menu> build) {
        this(viewer, adapters, profiles, kind, -1, build);
    }

    public BuildPickerMenu(Player viewer, AdapterContext adapters, ProfileService profiles, Kind kind,
                           int slotIndex, Supplier<Menu> build) {
        super(viewer, BuildMenuLayout.SIZE, MenuIcons.line(title(kind, slotIndex), NamedTextColor.DARK_GRAY));
        this.adapters = adapters;
        this.profiles = profiles;
        this.kind = kind;
        this.slotIndex = slotIndex;
        this.build = build;
        render();
    }

    private static String title(Kind kind, int slotIndex) {
        return switch (kind) {
            case FRAGMENT -> "Choose a Fragment (slot " + (slotIndex + 1) + ")";
            case ASPECT -> "Choose an Aspect (slot " + (slotIndex + 1) + ")";
            case CLASS -> "Choose a Class";
            case ELEMENT -> "Choose an Element";
            case ULTIMATE -> "Choose an Ultimate (Q)";
            case ACTIVE_1 -> "Choose an Active (Left)";
            case ACTIVE_2 -> "Choose an Active (Right)";
        };
    }

    /** NONE, and that is the anti-dupe rule: see {@code BuildMenu}. */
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
        if (click.slot() == BuildMenuLayout.CLOSE_SLOT) {
            viewer.closeInventory();
            return;
        }
        if (click.slot() == BuildMenuLayout.BACK_SLOT) {
            backToBuild();
            return;
        }
        OptionalInt option = BuildMenuLayout.optionAt(click.slot());
        if (option.isEmpty() || option.getAsInt() >= options.size()) return;   // filler; inert
        String id = options.get(option.getAsInt());
        boolean done = switch (kind) {
            case CLASS -> chooseClass(id);
            case ELEMENT -> chooseElement(id);
            case ULTIMATE, ACTIVE_1, ACTIVE_2 -> chooseAbility(kind.loadoutSlot().orElseThrow(), id);
            case FRAGMENT -> chooseFragment(EMPTY_THE_SLOT.equals(id) ? null : id);
            case ASPECT -> chooseAspect(EMPTY_THE_SLOT.equals(id) ? null : id);
        };
        if (done) backToBuild();
    }

    /** Hop a tick, no explicit close: this screen holds no input slots (Menu.open's rule). */
    private void backToBuild() {
        adapters.scheduler().onEntity(viewer, () -> build.get().open());
    }

    @Override
    protected void onClose(InventoryCloseEvent.Reason reason) {
        // Nothing to return: inputSlots() is empty, so the player never had anything in here.
    }

    // ------------------------------------------------------------------ the three writes

    /**
     * Set the class. The element is kept where the new class has a pool for it, else cleared
     * ({@code BuildRules.elementAfterClassPick}), so a profile never names a cell with no pool.
     * <b>Nothing is granted</b> (ruling 6), and cooldowns are kept (section 2.6).
     */
    private boolean chooseClass(String classId) {
        Optional<PlayerProfile> profile = profiles.profile(viewer.getUniqueId());
        if (profile.isEmpty()) return profileUnavailable();
        String element = BuildRules.elementAfterClassPick(adapters.stones().pools().all(), classId,
                profile.get().elementId(), PlayerProfile.NONE);
        return applyCell(classId, element);
    }

    /** Set the element; the class is carried unchanged. */
    private boolean chooseElement(String elementId) {
        Optional<PlayerProfile> profile = profiles.profile(viewer.getUniqueId());
        if (profile.isEmpty()) return profileUnavailable();
        return applyCell(profile.get().archetypeId(), elementId);
    }

    /**
     * Write (class, element) and say where it left the player. The stone's lore is refreshed here:
     * convergence keeps an existing stone rather than re-minting it, so without this it would keep
     * naming the old cell's abilities until the next join.
     */
    private boolean applyCell(String classId, String elementId) {
        if (!profiles.setCell(viewer.getUniqueId(), classId, elementId)) return profileUnavailable();
        Optional<PlayerProfile> updated = profiles.profile(viewer.getUniqueId());
        adapters.stones().refreshLore(viewer, updated);
        Optional<PoolDefinition> pool = adapters.stones().pools().find(classId, elementId);
        if (pool.isPresent()) {
            viewer.sendMessage(Component.text("You are now ", NamedTextColor.AQUA)
                    .append(MiniMessage.miniMessage().deserialize(pool.get().displayName())));
        } else {
            viewer.sendMessage(Component.text("Now choose your "
                    + (kind == Kind.CLASS ? "element." : "class."), NamedTextColor.YELLOW));
        }
        return true;
    }

    /**
     * Save one slot of the current cell's loadout: {@code BuildRules.pick} from what is equipped now
     * (the saved loadout, or the pool default), so picking one slot never empties the other two, and
     * picking the other Active's ability swaps the two. The cell's aspects and fragments are carried.
     *
     * <p>{@code BuildService.save} replaces the cached build BEFORE the write, so the Build screen that
     * reopens a tick later already shows the pick; the file write settles on the I/O thread.
     */
    private boolean chooseAbility(LoadoutSlot slot, String abilityId) {
        Optional<PlayerProfile> profile = profiles.profile(viewer.getUniqueId());
        if (profile.isEmpty()) return profileUnavailable();
        String classId = profile.get().archetypeId();
        String elementId = profile.get().elementId();
        Optional<PoolDefinition> pool = adapters.stones().pools().find(classId, elementId);
        if (pool.isEmpty()) {
            viewer.sendMessage(Component.text("Choose a class and an element first.", NamedTextColor.YELLOW));
            return true;
        }
        BuildService builds = adapters.stones().builds();
        Optional<PlayerBuild> stored = builds.build(viewer.getUniqueId());
        if (stored.isEmpty()) {
            viewer.sendMessage(Component.text(builds.unusable(viewer.getUniqueId())
                    ? "Your build is unavailable this session (see the server log); nothing can be saved."
                    : "Your build is still loading -- try again in a moment.", NamedTextColor.RED));
            return false;
        }
        Equipped current = adapters.stones().equippedFor(viewer.getUniqueId(), profile).orElseThrow();
        Optional<BuildRules.Picked> picked = BuildRules.pick(pool.get(), current, slot, abilityId);
        if (picked.isEmpty()) {
            // Unreachable from the rendered options, which ARE BuildRules.choices. Refused, not trusted.
            viewer.sendMessage(Component.text(abilityId + " is not offered there.", NamedTextColor.RED));
            return false;
        }
        CellLoadout existing = stored.get().loadout(classId, elementId)
                .orElseGet(() -> CellLoadout.empty(classId, elementId));
        CellLoadout next = new CellLoadout(classId, elementId, picked.get().ultimate(),
                Arrays.asList(picked.get().active1(), picked.get().active2()),
                existing.aspects(), existing.fragments());
        Component name = abilityName(abilityId);
        boolean accepted = builds.save(viewer.getUniqueId(), next, ok ->
                adapters.scheduler().onEntity(viewer, () -> {
                    if (!viewer.isOnline()) return;
                    if (ok) {
                        adapters.stones().refreshLore(viewer, profiles.profile(viewer.getUniqueId()));
                        viewer.sendMessage(Component.text("Saved: " + BuildMenuLayout.inputLabel(slot) + " = ",
                                NamedTextColor.AQUA).append(name));
                    } else {
                        viewer.sendMessage(Component.text("The build could not be written; see the server log.",
                                NamedTextColor.RED));
                    }
                }));
        if (!accepted) {
            viewer.sendMessage(Component.text("Your build is still loading -- try again in a moment.",
                    NamedTextColor.RED));
            return false;
        }
        return true;
    }

    /**
     * Put a fragment in this picker's slot, or EMPTY it (a null id). {@code BuildRules.pickFragment} decides:
     * only the pool's fragments, and never one already held in another slot (ruling 11).
     *
     * <p><b>THE ABILITIES ARE SEEDED FROM WHAT IS EQUIPPED, NOT FROM THE SAVED ENTRY.</b> A cell with nothing
     * saved casts its pool default; saving only a fragment into an empty {@code CellLoadout} would store null
     * abilities, and a saved null reads as EMPTY (never the default, {@code LoadoutResolution}) -- the first
     * fragment a player chose would blank their Q, Left and Right. Gate row BF8 reads it.
     */
    private boolean chooseFragment(String fragmentId) {
        Optional<PlayerProfile> profile = profiles.profile(viewer.getUniqueId());
        if (profile.isEmpty()) return profileUnavailable();
        String classId = profile.get().archetypeId();
        String elementId = profile.get().elementId();
        Optional<PoolDefinition> pool = adapters.stones().pools().find(classId, elementId);
        if (pool.isEmpty()) {
            viewer.sendMessage(Component.text("Choose a class and an element first.", NamedTextColor.YELLOW));
            return true;
        }
        BuildService builds = adapters.stones().builds();
        Optional<PlayerBuild> stored = builds.build(viewer.getUniqueId());
        if (stored.isEmpty()) {
            viewer.sendMessage(Component.text(builds.unusable(viewer.getUniqueId())
                    ? "Your build is unavailable this session (see the server log); nothing can be saved."
                    : "Your build is still loading -- try again in a moment.", NamedTextColor.RED));
            return false;
        }
        List<String> equipped = adapters.stones().equippedFragments(viewer.getUniqueId(), profile);
        Optional<List<String>> picked = BuildRules.pickFragment(pool.get(), equipped, slotIndex, fragmentId);
        if (picked.isEmpty()) {
            // Unreachable from the rendered options, which ARE BuildRules.fragmentChoices. Refused, not trusted.
            viewer.sendMessage(Component.text(fragmentId + " cannot go in that slot.", NamedTextColor.RED));
            return false;
        }
        Equipped abilities = adapters.stones().equippedFor(viewer.getUniqueId(), profile).orElseThrow();
        CellLoadout existing = stored.get().loadout(classId, elementId)
                .orElseGet(() -> CellLoadout.empty(classId, elementId));
        CellLoadout next = new CellLoadout(classId, elementId, abilities.ultimate(),
                Arrays.asList(abilities.active1(), abilities.active2()), existing.aspects(), picked.get());
        Component what = fragmentId == null
                ? Component.text("(empty)", NamedTextColor.GRAY)
                : fragmentName(fragmentId);
        boolean accepted = builds.save(viewer.getUniqueId(), next, ok ->
                adapters.scheduler().onEntity(viewer, () -> {
                    if (!viewer.isOnline()) return;
                    if (ok) adapters.stones().refreshLore(viewer, profiles.profile(viewer.getUniqueId()));   // a behaviour fragment changes the derive (2026-12-17)
                    viewer.sendMessage(ok
                            ? Component.text("Saved: Fragment " + (slotIndex + 1) + " = ", NamedTextColor.AQUA).append(what)
                            : Component.text("The build could not be written; see the server log.", NamedTextColor.RED));
                }));
        if (!accepted) {
            viewer.sendMessage(Component.text("Your build is still loading -- try again in a moment.",
                    NamedTextColor.RED));
            return false;
        }
        return true;
    }

    /**
     * Put an aspect in this picker's slot, or EMPTY it (a null id, ruling 23). {@code BuildRules.pickAspect}
     * decides: only the pool's aspects, never the one in the other slot. An aspect whose target is not
     * equipped may still be slotted -- it is INACTIVE, not refused (amendment 2). The abilities are SEEDED
     * from what is equipped and the fragments carried, for {@link #chooseFragment}'s reason.
     */
    private boolean chooseAspect(String aspectId) {
        Optional<PlayerProfile> profile = profiles.profile(viewer.getUniqueId());
        if (profile.isEmpty()) return profileUnavailable();
        String classId = profile.get().archetypeId();
        String elementId = profile.get().elementId();
        Optional<PoolDefinition> pool = adapters.stones().pools().find(classId, elementId);
        if (pool.isEmpty()) {
            viewer.sendMessage(Component.text("Choose a class and an element first.", NamedTextColor.YELLOW));
            return true;
        }
        BuildService builds = adapters.stones().builds();
        Optional<PlayerBuild> stored = builds.build(viewer.getUniqueId());
        if (stored.isEmpty()) {
            viewer.sendMessage(Component.text(builds.unusable(viewer.getUniqueId())
                    ? "Your build is unavailable this session (see the server log); nothing can be saved."
                    : "Your build is still loading -- try again in a moment.", NamedTextColor.RED));
            return false;
        }
        List<String> equipped = adapters.stones().equippedAspects(viewer.getUniqueId(), profile);
        Optional<List<String>> picked = BuildRules.pickAspect(pool.get(), equipped, slotIndex, aspectId);
        if (picked.isEmpty()) {
            // Unreachable from the rendered options, which ARE BuildRules.aspectChoices. Refused, not trusted.
            viewer.sendMessage(Component.text(aspectId + " cannot go in that slot.", NamedTextColor.RED));
            return false;
        }
        Equipped abilities = adapters.stones().equippedFor(viewer.getUniqueId(), profile).orElseThrow();
        CellLoadout existing = stored.get().loadout(classId, elementId)
                .orElseGet(() -> CellLoadout.empty(classId, elementId));
        CellLoadout next = new CellLoadout(classId, elementId, abilities.ultimate(),
                Arrays.asList(abilities.active1(), abilities.active2()), picked.get(), existing.fragments());
        Component what = aspectId == null
                ? Component.text("(empty)", NamedTextColor.GRAY)
                : aspectName(aspectId);
        boolean accepted = builds.save(viewer.getUniqueId(), next, ok ->
                adapters.scheduler().onEntity(viewer, () -> {
                    if (!viewer.isOnline()) return;
                    if (ok) adapters.stones().refreshLore(viewer, profiles.profile(viewer.getUniqueId()));   // an aspect changes the derive (2026-12-17)
                    viewer.sendMessage(ok
                            ? Component.text("Saved: Aspect " + (slotIndex + 1) + " = ", NamedTextColor.AQUA).append(what)
                            : Component.text("The build could not be written; see the server log.", NamedTextColor.RED));
                }));
        if (!accepted) {
            viewer.sendMessage(Component.text("Your build is still loading -- try again in a moment.",
                    NamedTextColor.RED));
            return false;
        }
        return true;
    }

    private Component aspectName(String id) {
        return adapters.stones().aspects().find(id)
                .map(a -> MiniMessage.miniMessage().deserialize(a.displayName()))
                .orElse(Component.text(id, NamedTextColor.RED));
    }

    private Component fragmentName(String id) {
        return adapters.stones().fragments().find(id)
                .map(f -> MiniMessage.miniMessage().deserialize(f.displayName()))
                .orElse(Component.text(id, NamedTextColor.RED));
    }

    private boolean profileUnavailable() {
        viewer.sendMessage(profiles.availability(viewer.getUniqueId()) == ProfileService.Availability.UNREADABLE
                ? Component.text(ProfileService.UNREADABLE_PROFILE, NamedTextColor.RED)
                : Component.text(ProfileService.STILL_LOADING, NamedTextColor.GRAY));
        return false;
    }

    // ------------------------------------------------------------------ render

    private void render() {
        for (int slot : BuildMenuLayout.PICKER_FILLER_SLOTS) getInventory().setItem(slot, MenuIcons.filler());
        getInventory().setItem(BuildMenuLayout.CLOSE_SLOT, MenuIcons.close());
        getInventory().setItem(BuildMenuLayout.BACK_SLOT, MenuIcons.back(Material.ARROW, "Build"));
        getInventory().setItem(BuildMenuLayout.PICKER_TITLE_SLOT, MenuIcons.icon(material(),
                MenuIcons.name(title(kind, slotIndex)), List.of()));

        Optional<PlayerProfile> profile = profiles.profile(viewer.getUniqueId());
        Optional<Equipped> equipped = adapters.stones().equippedFor(viewer.getUniqueId(), profile);
        options = optionsFor(profile);
        String current = currentChoice(profile, equipped);
        String otherActive = otherActive(equipped);

        for (int i = 0; i < BuildMenuLayout.OPTION_SLOTS.size(); i++) {
            int slot = BuildMenuLayout.OPTION_SLOTS.get(i);
            if (i >= options.size()) {
                getInventory().setItem(slot, MenuIcons.filler());
                continue;
            }
            String id = options.get(i);
            getInventory().setItem(slot, optionIcon(id, id.equals(current), id.equals(otherActive)));
        }
    }

    /** What this picker offers -- BuildRules' answer, and nothing else. */
    private List<String> optionsFor(Optional<PlayerProfile> profile) {
        var pools = adapters.stones().pools();
        return switch (kind) {
            case CLASS -> BuildRules.classes(pools.all());
            case ELEMENT -> BuildRules.elementsFor(pools.all(),
                    profile.map(PlayerProfile::archetypeId).orElse(PlayerProfile.NONE));
            case ULTIMATE, ACTIVE_1, ACTIVE_2 -> profile
                    .flatMap(p -> pools.find(p.archetypeId(), p.elementId()))
                    .map(pool -> BuildRules.choices(pool, kind.loadoutSlot().orElseThrow()))
                    .orElse(List.of());
            case ASPECT -> profile
                    .flatMap(p -> pools.find(p.archetypeId(), p.elementId()))
                    .map(pool -> {
                        List<String> equipped = adapters.stones().equippedAspects(viewer.getUniqueId(), profile);
                        List<String> choices = new ArrayList<>(BuildRules.aspectChoices(pool, equipped, slotIndex));
                        // Ruling 23: a filled slot can be emptied; an empty one is not offered "empty".
                        if (equipped.get(slotIndex) != null) choices.add(EMPTY_THE_SLOT);
                        return List.copyOf(choices);
                    })
                    .orElse(List.of());
            case FRAGMENT -> profile
                    .flatMap(p -> pools.find(p.archetypeId(), p.elementId()))
                    .map(pool -> {
                        List<String> equipped = adapters.stones().equippedFragments(viewer.getUniqueId(), profile);
                        List<String> choices = new ArrayList<>(BuildRules.fragmentChoices(pool, equipped, slotIndex));
                        // A filled slot can be emptied; an empty one is not offered "empty".
                        if (equipped.get(slotIndex) != null) choices.add(EMPTY_THE_SLOT);
                        return List.copyOf(choices);
                    })
                    .orElse(List.of());
        };
    }

    private String currentChoice(Optional<PlayerProfile> profile, Optional<Equipped> equipped) {
        return switch (kind) {
            case CLASS -> profile.map(PlayerProfile::archetypeId).orElse(null);
            case ELEMENT -> profile.map(PlayerProfile::elementId).orElse(null);
            case ULTIMATE, ACTIVE_1, ACTIVE_2 ->
                    equipped.flatMap(e -> e.idFor(kind.loadoutSlot().orElseThrow())).orElse(null);
            case FRAGMENT -> adapters.stones().equippedFragments(viewer.getUniqueId(), profile).get(slotIndex);
            case ASPECT -> adapters.stones().equippedAspects(viewer.getUniqueId(), profile).get(slotIndex);
        };
    }

    /** For an Active picker, the ability in the OTHER Active: picking it swaps the two. */
    private String otherActive(Optional<Equipped> equipped) {
        return switch (kind) {
            case ACTIVE_1 -> equipped.flatMap(e -> e.idFor(LoadoutSlot.ACTIVE_2)).orElse(null);
            case ACTIVE_2 -> equipped.flatMap(e -> e.idFor(LoadoutSlot.ACTIVE_1)).orElse(null);
            default -> null;
        };
    }

    private Material material() {
        return switch (kind) {
            case CLASS -> Material.NAME_TAG;
            case ELEMENT -> Material.GLOWSTONE_DUST;
            case ULTIMATE -> Material.AMETHYST_CLUSTER;
            case ACTIVE_1, ACTIVE_2 -> Material.PRISMARINE_SHARD;
            case FRAGMENT -> Material.AMETHYST_SHARD;
            case ASPECT -> Material.FIRE_CHARGE;
        };
    }

    /**
     * One option. The current choice is named in GREEN, reads "Current", and glints; nothing else here
     * glints, because none of these materials does on its own.
     */
    private ItemStack optionIcon(String id, boolean current, boolean inOtherActive) {
        if (EMPTY_THE_SLOT.equals(id)) {
            // NAMES ITS KIND: this option is offered on the fragment AND the aspect pickers, and said "fragment"
            // on both until the NEXUS polish slice (PLAN-nexus-polish.md B1, F2).
            //
            // A BUCKET, NOT A BARRIER: the seat's N2 keeps BARRIER for "can't use / locked" and Ben's "nothing
            // here" (NEXT.md, TWO BARRIERS ON ONE SCREEN), and this is an ACTION. An empty bucket is the
            // default; the material is Ben's.
            String what = kind == Kind.ASPECT ? "aspect" : "fragment";
            return MenuIcons.icon(Material.BUCKET, MenuIcons.name("Empty this slot"),
                    List.of(MenuIcons.line("Click to remove the " + what + " here.", NamedTextColor.DARK_GRAY)));
        }
        // THE CLICK LINES, in today's order and colours: the swap line, then "Current" or "Click to choose.". For an
        // ability, aspect or fragment they sit directly under the footer (T3); a class or element option is only these.
        List<Component> clicks = optionClicks(kind, current, inOtherActive);
        var abilities = adapters.stones().abilities();
        var pools = adapters.stones().pools();
        Component name = switch (kind) {
            case CLASS -> Component.text(BuildMenu.capitalised(id), NamedTextColor.WHITE);
            case ELEMENT -> adapters.elements().find(id)
                    .map(def -> MiniMessage.miniMessage().deserialize(def.displayName()))
                    .orElse(Component.text(id, NamedTextColor.WHITE));
            // T6: a slot's picker carries that slot's key after the name, as the cell does ("Smolder Q").
            case ULTIMATE, ACTIVE_1, ACTIVE_2 -> abilities.find(id)
                    .map(def -> BuildLore.name(def.displayName(),
                            BuildMenuLayout.inputLabel(kind.loadoutSlot().orElseThrow())))
                    .orElse(abilityName(id));
            case FRAGMENT -> adapters.stones().fragments().find(id)
                    .map(f -> BuildLore.name(f.displayName(), null)).orElse(fragmentName(id));
            case ASPECT -> adapters.stones().aspects().find(id)
                    .map(a -> BuildLore.name(a.displayName(), null)).orElse(aspectName(id));
        };
        // T6: THE OPTION READS AS ITS CELL DOES, built by the same functions (BuildLore): the number block, the
        // description, the footer, then the click lines. An ability's numbers are the VIEWER'S derived numbers, through
        // the same deriveFor the cell uses (for an ability not equipped no aspect is active, so they are its base).
        List<Component> lore = switch (kind) {
            case CLASS, ELEMENT -> clicks;
            case ULTIMATE, ACTIVE_1, ACTIVE_2 -> abilities.find(id)
                    .map(def -> abilityOptionLore(def, adapters.stones()
                                    .deriveFor(viewer.getUniqueId(), profiles.profile(viewer.getUniqueId())).apply(def),
                            kind.loadoutSlot().orElseThrow(), pools, adapters.elements(), clicks))
                    .orElse(clicks);
            case FRAGMENT -> adapters.stones().fragments().find(id)
                    .map(f -> fragmentOptionLore(f, abilities, pools, adapters.elements(), clicks)).orElse(clicks);
            case ASPECT -> adapters.stones().aspects().find(id)
                    .map(a -> aspectOptionLore(a, abilities, pools, adapters.elements(), clicks)).orElse(clicks);
        };
        Material optionMaterial = kind == Kind.FRAGMENT
                ? adapters.stones().fragments().find(id).map(BuildMenu::fragmentMaterial).orElse(Material.BARRIER)
                : material();
        ItemStack icon = MenuIcons.icon(optionMaterial,
                name.decoration(TextDecoration.ITALIC, false).colorIfAbsent(current ? NamedTextColor.GREEN : NamedTextColor.WHITE),
                lore);
        if (current) icon.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        return icon;
    }

    /** An ability option's lore: {@link BuildMenu#abilityCellLore}'s blocks with the picker's click lines (T6). */
    static List<Component> abilityOptionLore(AbilityDefinition def, AbilityDefinition derived, LoadoutSlot slot,
                                             io.github.butterflysmp.rpg.core.build.PoolRegistry pools,
                                             io.github.butterflysmp.rpg.paper.content.ElementRegistry elements,
                                             List<Component> clicks) {
        return BuildLore.ability(def, derived, BuildMenu.footerOf(slot, def, pools), elements, false, clicks);
    }

    /** An aspect option's lore: the cell's blocks less its INACTIVE line, with the picker's click lines (T6). */
    static List<Component> aspectOptionLore(io.github.butterflysmp.rpg.core.build.AspectDefinition aspect,
                                            io.github.butterflysmp.rpg.core.ability.AbilityRegistry abilities,
                                            io.github.butterflysmp.rpg.core.build.PoolRegistry pools,
                                            io.github.butterflysmp.rpg.paper.content.ElementRegistry elements,
                                            List<Component> clicks) {
        return BuildLore.aspect(aspect, abilities, null, BuildMenu.aspectFooter(aspect, abilities, pools), elements, clicks);
    }

    /** A fragment option's lore: as {@link #aspectOptionLore}. */
    static List<Component> fragmentOptionLore(io.github.butterflysmp.rpg.core.build.FragmentDefinition fragment,
                                              io.github.butterflysmp.rpg.core.ability.AbilityRegistry abilities,
                                              io.github.butterflysmp.rpg.core.build.PoolRegistry pools,
                                              io.github.butterflysmp.rpg.paper.content.ElementRegistry elements,
                                              List<Component> clicks) {
        return BuildLore.fragment(fragment, abilities, null, BuildMenu.fragmentFooter(fragment.id(), pools), elements, clicks);
    }

    /** The option's click lines, today's words, colours and order: the yellow swap line, then "Current" or "Click to choose.". */
    static List<Component> optionClicks(Kind kind, boolean current, boolean inOtherActive) {
        List<Component> clicks = new ArrayList<>();
        if (inOtherActive) {
            clicks.add(MenuIcons.line("In " + (kind == Kind.ACTIVE_1 ? "Right" : "Left")
                    + " now -- choosing it swaps the two.", NamedTextColor.YELLOW));
        }
        clicks.add(current
                ? MenuIcons.line("Current", NamedTextColor.GREEN)
                : MenuIcons.line("Click to choose.", NamedTextColor.DARK_GRAY));
        return clicks;
    }

    private Component abilityName(String id) {
        return adapters.stones().abilities().find(id)
                .map(AbilityDefinition::displayName)
                .map(MiniMessage.miniMessage()::deserialize)
                .orElse(Component.text(id, NamedTextColor.RED));
    }
}
