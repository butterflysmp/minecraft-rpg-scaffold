package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantCost;
import io.github.butterflysmp.rpg.core.enchant.EnchantLoreLines;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.ShieldDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ShieldRegistry;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.core.xp.XpCurve;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantConversionItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import io.github.butterflysmp.rpg.core.accessory.AccessoryRefusals;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryItems;
import io.github.butterflysmp.rpg.paper.weapon.ArmorItems;
import io.github.butterflysmp.rpg.paper.weapon.ShieldItems;
import io.github.butterflysmp.rpg.paper.weapon.ToolItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import static io.github.butterflysmp.rpg.paper.menu.EnchantMenuLayout.BACK_SLOT;
import static io.github.butterflysmp.rpg.paper.menu.EnchantMenuLayout.BOOKSHELF_SLOT;
import static io.github.butterflysmp.rpg.paper.menu.EnchantMenuLayout.CLOSE_SLOT;
import static io.github.butterflysmp.rpg.paper.menu.EnchantMenuLayout.INFO_SLOT;
import static io.github.butterflysmp.rpg.paper.menu.EnchantMenuLayout.INPUT_SLOT;

/**
 * The enchant table: what a player sees instead of vanilla enchanting.
 *
 * <p>Place a weapon in the input slot and its enchant slots render as four columns of candidates (three columns until
 * 2026-11-23; corrected here 2026-12-20), up to three a column, under a coloured pane each.
 * Every candidate shows its REAL identity in every state -- icon, name, level, and what it actually
 * does on the weapon it is sitting on -- including a locked one. The table exists so a player can
 * decide what to spend on, and a locked candidate rendered as "???" removes the informed choice the
 * whole screen is for.
 *
 * <p><b>Unlocking and levelling up cost XP; swapping does not.</b> The cost check sits in FRONT of
 * {@code EnchantClickIntent}, never inside it -- what a click MEANS and whether you can afford it
 * are different questions, and {@code EnchantCharge} answers the second only after the first.
 *
 * <p>The price is in XP POINTS, not levels, because levels are not a linear currency: 40 of them is
 * 2920 points and 20 is 550. Discounting the level COUNT would be a different discount at every rung
 * and a far bigger one than it claimed -- 30% off III would really have been 59%. See
 * {@code EnchantCost}, and {@code XpCurve} for the conversion.
 *
 * <p>The deduction is the LAST mutation in {@code applyCandidateClick}, which is why there is no
 * rollback anywhere in this class: every path that can refuse sits above it.
 */
public final class EnchantMenu extends Menu {

    private final WeaponRegistry weapons;
    private final ShieldRegistry shields;
    private final ArmorRegistry armor;
    private final ToolRegistry tools;
    private final AdapterContext adapters;

    /**
     * This table's bookshelf power, counted ONCE when the menu opened and never again.
     *
     * <p>Frozen deliberately. "Place shelves, then reopen" is a fine interaction, and freezing buys
     * the Folia-correct thing for free: the count runs inside the interact event for the very block
     * that was clicked, on the thread that owns it, where a re-read from an inventory click would
     * not be. The {@code Block} itself is NOT kept, so there is nothing here for a later re-read to
     * be written against.
     */
    private final int bookshelfPower;

    /**
     * The way back to the hub, or {@code null} when this screen was opened from a world block.
     *
     * <p><b>The breadcrumb, exactly as {@code CraftingMenu} carries it</b>: a
     * {@code Supplier<Menu>} capturing what the hub already holds, rather than eight services this
     * screen would only use to rebuild the hub.
     *
     * <p><b>The two origins are structurally exclusive here, and that is worth more than an enum.</b>
     * The block constructor takes a {@link Block} and no supplier; the hub constructor takes a
     * supplier and no block. So a powered screen CANNOT have a Back button and an unpowered one
     * CANNOT lack one -- not by convention, but because there is no constructor that would let you.
     * {@code CraftingMenu} needs its {@code Origin} enum because both of its constructors are
     * otherwise identical; this class gets the same guarantee from the signatures it already had.
     */
    private final Supplier<Menu> hub;

    public EnchantMenu(Player viewer, WeaponRegistry weapons, ShieldRegistry shields,
                       ArmorRegistry armor, ToolRegistry tools, AdapterContext adapters, Block table) {
        super(viewer, EnchantMenuLayout.SIZE,
                MenuIcons.line("Enchantments", NamedTextColor.DARK_GRAY));
        this.weapons = weapons;
        this.shields = shields;
        this.armor = armor;
        this.tools = tools;
        this.adapters = adapters;
        // BEFORE render(), which paints the readout from it. Assigned after, every table on the
        // server reads 0/30 for ever, and only a boot gate with a ring built round it would notice.
        this.bookshelfPower = BookshelfPower.at(table);
        // No way back: the player came from a block in the world, not from a screen. A back-arrow
        // here would promise a destination they never came from.
        this.hub = null;
        render();
    }

    /**
     * The enchant screen with NO TABLE BEHIND IT, opened from the Nexus hub.
     *
     * <h2>ZERO POWER, AND IT IS A MEASUREMENT RATHER THAN AN ABSENCE</h2>
     *
     * <b>Ben's ruling: the Nexus enchant screen is an UNPOWERED TABLE.</b> A real table with
     * shelves is how a player reaches 30, and this is how they see that they have not.
     *
     * <p><b>The bookshelf slot therefore reads {@code 0/30}, and that wording is not a choice made
     * here.</b> {@code MenuIcons.placeholder}'s javadoc settled this exact case as its first worked
     * example: <i>"A placeholder became a READOUT by gaining a SCALE. The enchant table's bookshelf
     * slot: '0/30' reads as a measurement where a bare '0%' could not."</i>
     *
     * <p>So it is <b>NOT</b> "no bookshelves", <b>NOT</b> "not available here", and emphatically not
     * {@link MenuIcons#placeholder}. <b>The reading is REAL and CORRECT; it measured zero.</b> A
     * screen that says <i>"not available"</i> where it means <i>"zero"</i> is the recipe browser's
     * empty state wearing the placeholder's clothes -- the defect gate row Q33 would have passed on.
     *
     * <h2>A SECOND CONSTRUCTOR, NOT A NULLABLE BLOCK</h2>
     *
     * <b>Passing {@code null} would put a null {@code Block} one call away from
     * {@code BookshelfPower.at}</b>, which dereferences it. The third caller would find a parameter
     * that is sometimes null with nothing saying when, which is a defect waiting rather than a
     * design. Here the absence is in the SIGNATURE: there is no block to pass, so there is no
     * parameter for one.
     */
    public EnchantMenu(Player viewer, WeaponRegistry weapons, ShieldRegistry shields,
                       ArmorRegistry armor, ToolRegistry tools, AdapterContext adapters,
                       Supplier<Menu> hub) {
        super(viewer, EnchantMenuLayout.SIZE,
                MenuIcons.line("Enchantments", NamedTextColor.DARK_GRAY));
        this.weapons = weapons;
        this.shields = shields;
        this.armor = armor;
        this.tools = tools;
        this.adapters = adapters;
        this.bookshelfPower = 0;
        this.hub = hub;
        render();
    }

    /**
     * Did this screen come from the hub?
     *
     * <p>DERIVED, never stored, for the reason {@code CraftingMenu.origin()} records: a stored
     * origin and a stored breadcrumb can disagree, and then two readers get two answers. Consulted
     * in exactly two places -- whether {@link EnchantMenuLayout#BACK_SLOT} is painted, and where
     * its click goes. <b>Do not route anything else on it.</b>
     */
    private boolean openedFromNexus() {
        return hub != null;
    }

    /** The single named exception to the menu's cancel-everything rule. */
    @Override
    protected Set<Integer> inputSlots() {
        return Set.of(INPUT_SLOT);
    }

    /**
     * The gear in the input slot: ONE {@link GearDefinition}, whatever kind it is.
     *
     * <p><b>ONE record, ONE dispatch</b>, deliberately shape-aligned with {@code RpgCommand.HeldGear}
     * -- same members, same meanings. The alternative was forking every site that reads a class or
     * re-mints into per-kind arms, which multiplies them and guarantees they drift.
     *
     * <p><b>Both accessors were TWO-WAY TERNARIES until armor arrived, then IF-CHAINS until tools
     * did, and that history is the trap this comment exists to mark.</b>
     * {@code weapon != null ? ... : shield} read as a complete dispatch and was not one: adding a
     * third field without rewriting both would have sent every piece of armor down the shield
     * branch, minting a helmet as a shield with no compiler complaint anywhere.
     *
     * <p><b>The if-chain that replaced it was the same defect with one more rung.</b> Adding a
     * fourth field would have left {@code remint} ending in {@code ArmorItems.remint(placed, armor,
     * ..)} with {@code armor} null -- an NPE inside a menu render, loud -- and {@code gearClass}
     * ending in {@code shield != null ? SHIELD : ARMOR}, returning ARMOR for a tool. That second
     * one is SILENT, and it is the dangerous half: the tool draws the armor roster and is offered
     * enchants that can never fire on it.
     *
     * <p>So there are no per-kind fields left. Both accessors delegate to {@link GearItems}, whose
     * switches are exhaustive over the sealed {@link GearDefinition} with no default arm. The next
     * gear kind is a compile error here instead of two wrong behaviours, one of them quiet.
     */
    private record PlacedGear(String id, GearDefinition gear) {

        /**
         * The enchant-gating class. NEVER NULL, and not this record's decision any more:
         * {@code GearItems.gearClassOf} is the one place each kind's roster key is chosen.
         */
        GearClass gearClass() {
            return GearItems.gearClassOf(gear);
        }

        /** Returns a NEW stack, so the caller's reference is stale afterwards. */
        ItemStack remint(ItemStack placed, AdapterContext adapters) {
            return GearItems.remint(placed, gear, adapters);
        }
    }

    /**
     * Resolve the placed item, or say why not and return null.
     *
     * <p>Returns null having ALREADY messaged the player when there is something to explain, so
     * callers do a bare {@code if (gear == null) return;} -- the same contract
     * {@code RpgCommand.resolveHeldGear} keeps.
     *
     * <p>An EMPTY slot is silent rather than refused: {@code render} calls this on every repaint,
     * including the one for an empty table, and a chat line per repaint would be spam. The info
     * icon is what speaks there.
     *
     * <p>Weapons are checked first, matching {@code /rpg give} and {@code resolveHeldGear}. An item
     * cannot legitimately carry both tags -- nothing mints one that way.
     */
    /** N3 (2026-12-05): the store words of the weapon on the table, so a crossbow's enchant line reads "Magazine Rounds". */
    private io.github.butterflysmp.rpg.core.weapon.RangerType placedStoreType() {
        return WeaponItems.weaponId(getInventory().getItem(INPUT_SLOT), adapters.keys())
                .flatMap(weapons::find)
                .map(WeaponDefinition::storeType)
                .orElse(io.github.butterflysmp.rpg.core.weapon.RangerType.BOW);
    }

    /**
     * THE DEFENSE REWORK (Ben, 2026-12-20): the score of the piece on the table as its Defense reads it, so a Protection
     * line (the hover's current, next and every-level lines, and the click's feedback) says what that level adds ON THIS
     * PIECE. A weapon reads its own score here and no arm but DEFENSE reads it.
     */
    private int placedPieceScore() {
        return io.github.butterflysmp.rpg.paper.health.DefenseModifierItems.pieceScore(
                getInventory().getItem(INPUT_SLOT), adapters.keys(), armor);
    }

    private PlacedGear resolveGear(ItemStack placed) {
        if (placed == null || placed.getType().isAir()) return null;

        // Ruling A4, EXPLICIT: accessories take no part in enchanting. acceptsInput refuses one at
        // the door as well; this arm is here so a placed accessory can never resolve to gear by any
        // other route, and so the refusal is a decision rather than an absence from the chain below.
        // E4 (the seat, 2026-11-30): EXCEPT one that declares a guaranteed enchant, which the table levels.
        if (AccessoryItems.isAccessory(placed, adapters.keys())) {
            AccessoryDefinition enchantable = enchantableAccessory(placed);
            if (enchantable == null) {
                say(AccessoryRefusals.ENCHANT, NamedTextColor.GRAY);
                return null;
            }
            return new PlacedGear(enchantable.id(), enchantable);
        }

        String weaponId = WeaponItems.weaponId(placed, adapters.keys()).orElse(null);
        if (weaponId != null) {
            WeaponDefinition definition = weapons.find(weaponId).orElse(null);
            if (definition == null) {
                say("'" + weaponId + "' has no content file loaded -- cannot re-mint it, so"
                        + " refusing to edit its enchants.", NamedTextColor.RED);
                return null;
            }
            return new PlacedGear(weaponId, definition);
        }

        String shieldId = ShieldItems.shieldId(placed, adapters.keys()).orElse(null);
        if (shieldId != null) {
            ShieldDefinition definition = shields.find(shieldId).orElse(null);
            if (definition == null) {
                say("'" + shieldId + "' has no content file loaded -- cannot re-mint it, so"
                        + " refusing to edit its enchants.", NamedTextColor.RED);
                return null;
            }
            return new PlacedGear(shieldId, definition);
        }

        String armorId = ArmorItems.armorId(placed, adapters.keys()).orElse(null);
        if (armorId != null) {
            ArmorDefinition definition = armor.find(armorId).orElse(null);
            if (definition == null) {
                say("'" + armorId + "' has no content file loaded -- cannot re-mint it, so"
                        + " refusing to edit its enchants.", NamedTextColor.RED);
                return null;
            }
            return new PlacedGear(armorId, definition);
        }

        String toolId = ToolItems.toolId(placed, adapters.keys()).orElse(null);
        if (toolId != null) {
            ToolDefinition definition = tools.find(toolId).orElse(null);
            if (definition == null) {
                say("'" + toolId + "' has no content file loaded -- cannot re-mint it, so"
                        + " refusing to edit its enchants.", NamedTextColor.RED);
                return null;
            }
            return new PlacedGear(toolId, definition);
        }

        return null;   // not ours; acceptsInput already refused it at the door
    }

    /**
     * The accessory on {@code item} when it DECLARES a guaranteed enchant (E4), else null: a plain accessory, an accessory
     * whose content file is gone, or not an accessory at all. The one question both doors ask.
     */
    private AccessoryDefinition enchantableAccessory(ItemStack item) {
        return AccessoryItems.accessoryId(item, adapters.keys())
                .flatMap(id -> adapters.accessories().registry().find(id))
                .filter(def -> AccessoryTable.accepts(def))
                .orElse(null);
    }

    /**
     * The state this screen reads and writes for {@code placed}: the item's own, except for an enchantable accessory,
     * whose state is read through {@code AccessoryItems.honoured} (E6, and slot by slot since M5), so a malformed slot is
     * levelled from its starts_at and every state a click produces is one that read keeps.
     */
    private EnchantState stateOf(PlacedGear gear, ItemStack placed) {
        EnchantState raw = EnchantItems.read(placed, adapters.keys());
        if (gear.gear() instanceof AccessoryDefinition accessory && accessory.enchantable()) {
            return AccessoryItems.honoured(accessory.enchants(), raw, adapters);
        }
        return raw;
    }

    /**
     * Three checks, all against the cursor, all before the place is permitted -- so a refusal is a
     * click that did nothing and the item never leaves the player's hand.
     */
    @Override
    protected boolean acceptsInput(ItemStack cursor) {
        // Ruling A4, and FIRST: the check below would also refuse an accessory, in the words "not
        // one of your weapons...", which is false -- it IS one of ours. Say the true reason.
        // E4: an accessory that declares a guaranteed enchant is taken, as the item being enchanted (this screen has one
        // input slot and no fuel slot; inputSlots()).
        boolean enchantable = enchantableAccessory(cursor) != null;
        if (AccessoryItems.isAccessory(cursor, adapters.keys()) && !enchantable) {
            say(AccessoryRefusals.ENCHANT, NamedTextColor.GRAY);
            return false;
        }
        if (!enchantable && WeaponItems.weaponId(cursor, adapters.keys()).isEmpty()
                && ShieldItems.shieldId(cursor, adapters.keys()).isEmpty()
                && ArmorItems.armorId(cursor, adapters.keys()).isEmpty()
                && ToolItems.toolId(cursor, adapters.keys()).isEmpty()) {
            say("That is not one of your weapons, shields, armor or tools.", NamedTextColor.GRAY);
            return false;
        }

        // Two shipped weapons mint on STACKABLE materials -- ember_staff (deleted 2026-11) is a blaze_rod, and two
        // fresh mints share identical meta, so a stack of 2 is constructible with /rpg give alone.
        // One write would enchant both, and the re-mint would then collapse the stack to one.
        if (cursor.getAmount() != 1) {
            say("One item at a time.", NamedTextColor.GRAY);
            return false;
        }

        // Refuse rather than render the first nine cells: the extra slots survive every transition
        // and keep working, so truncating leaves an enchant that is ACTIVE and INVISIBLE.
        Optional<String> problem =
                EnchantMenuLayout.overflow(EnchantItems.read(cursor, adapters.keys()));
        if (problem.isPresent()) {
            say("This item carries more than this table can show (" + problem.get()
                    + "). Use /rpg enchant show to read it.", NamedTextColor.RED);
            // warnOnce, not warning: a player can re-attempt the place as often as they like.
            adapters.warnOnce("An item reached the enchant table carrying " + problem.get()
                    + ". The table refused it rather than showing part of it.");
            return false;
        }
        return true;
    }

    @Override
    protected void onClick(MenuClick click) {
        if (click.slot() == CLOSE_SLOT) {
            // Closes, and nothing else. The weapon comes back through onClose -- the SAME path Esc
            // takes -- so the button and the escape key cannot drift apart, because there is only
            // one of them.
            viewer.closeInventory();
            return;
        }

        if (click.slot() == BACK_SLOT && openedFromNexus()) {
            // navigateTo, Menu.open's rule since 2026-11-14. The weapon in slot 19 comes back in
            // THIS click, before the hub replaces the screen next tick; the hub's implicit close then
            // runs onClose, whose returnEverything finds air.
            navigateTo(adapters.scheduler(), hub);
            return;
        }

        if (click.itemMoved()) {
            // The weapon has NOT landed yet: InventoryClickEvent fires before the place applies.
            // Repaint next tick, when the slot holds what the player thinks it holds. onEntityLater
            // is the sanctioned route and clamps a zero delay to one tick.
            // 2026-12-20: converted first (the ladder), so the columns he sees are the ones he can click.
            adapters.scheduler().onEntityLater(viewer, this::convertInputThenRender, 1);
        }

        // A candidate cell, or chrome. cellAt returns empty for filler, chrome, and every raw slot
        // in the player's own inventory, so a click that is not a candidate simply is not one.
        EnchantMenuLayout.cellAt(click.slot())
                // 2026-12-19: the BUTTON rides along (Ben: "5. I want right click to unequip the enchant."). Only a left
                // click buys; see EnchantClickIntent.of.
                .ifPresent(cell -> applyCandidateClick(cell.slot(), cell.candidate(),
                        EnchantClickIntent.buttonOf(click.click())));
    }

    /** After an item moves: convert what landed in the input, if it is due, then repaint. */
    private void convertInputThenRender() {
        convertInputIfDue();
        render();
    }

    /**
     * THE CONVERSION LADDER AT THE TABLE (2026-12-20, update 6; the seat's B6: "Where a player is known, convert and
     * refund"). An item placed here that is below the current step is converted, its removed enchants' XP given to the
     * VIEWER, and re-minted into the input slot, so the columns shown are the converted ones. A third writer of
     * {@code INPUT_SLOT} beside the click's re-mint and {@code returnEverything}; {@link #render} still never writes it.
     *
     * @return true when the conversion CHANGED the columns (the caller's click, if any, is then void: it was aimed at the
     *         old columns). A stamp-only conversion returns false and the click goes on (amendment 1, A3). Either way a
     *         converted item is re-minted and written back here, so its stamp never rests on the slot's mirror.
     */
    private boolean convertInputIfDue() {
        ItemStack placed = getInventory().getItem(INPUT_SLOT);
        if (placed == null || placed.getType().isAir() || placed.getAmount() != 1) return false;
        java.util.Optional<io.github.butterflysmp.rpg.core.enchant.EnchantConversion.Result> converted = EnchantConversionItems.convertIfDue(placed, viewer, weapons, shields, armor, tools, adapters);
        if (converted.isEmpty()) return false;
        PlacedGear gear = resolveGear(placed);
        if (gear != null) getInventory().setItem(INPUT_SLOT, gear.remint(placed, adapters));
        return converted.get().changed();
    }

    @Override
    protected void onClose(InventoryCloseEvent.Reason reason) {
        returnEverything();
    }

    /**
     * Repaint every slot the menu owns.
     *
     * <p><b>NEVER writes {@link EnchantMenuLayout#INPUT_SLOT}.</b> It reads the weapon there and
     * leaves it exactly alone. The only two writers of that slot in this class are the re-mint
     * after a successful click and {@code returnEverything}; a repaint that clobbered or re-minted
     * it would be the same failure class as a bad click route, so it is stated rather than assumed.
     */
    private void render() {
        for (int slot = 0; slot < EnchantMenuLayout.SIZE; slot++) {
            if (slot == INPUT_SLOT) continue;                      // the player's weapon lives here
            getInventory().setItem(slot, MenuIcons.filler());
        }

        getInventory().setItem(CLOSE_SLOT, MenuIcons.close());
        getInventory().setItem(BOOKSHELF_SLOT, bookshelfIcon());

        // PAINTED WITH THE CHROME, AND THAT POSITION IS LOAD-BEARING. The gear == null branch below
        // RETURNS EARLY, and an empty input slot is this screen's opening state -- so a Back button
        // painted after it would be absent exactly until the player placed a weapon, and would
        // appear and vanish as they took it out again. Chrome is painted before anything conditional
        // for the same reason Close is.
        if (openedFromNexus()) {
            getInventory().setItem(BACK_SLOT, MenuIcons.back(Material.ARROW, "the Nexus"));
        }

        ItemStack placed = getInventory().getItem(INPUT_SLOT);
        PlacedGear gear = resolveGear(placed);

        // THE COLUMN HEADERS (Ben, 2026-12-19), painted on EVERY repaint and BEFORE the early return below, so they are
        // there with or without gear in the input, for the reason Back is painted above it. GREY while no gear resolves
        // (Ben, 2026-12-20): the null class is EnchantMenuLayout.headerShown's grey header.
        renderHeaders(gear == null ? null : gear.gearClass());

        // THE "Enchanting" ITEM (Ben's four rows, 2026-12-20): ONE lore, painted before the early return, so it reads the same
        // with and without gear in the slot. Until 2026-12-20 it had one lore for each (SEAT PLACEHOLDER 2026-12-20).
        getInventory().setItem(INFO_SLOT, enchantingIcon());

        if (gear == null) return;

        renderCandidates(stateOf(gear, placed), gear.gearClass());
    }

    /** The "Enchanting" item: its name and material unchanged, its lore {@link EnchantMenuLayout#enchantingLore}. */
    private ItemStack enchantingIcon() {
        return MenuIcons.icon(Material.ENCHANTING_TABLE, MenuIcons.name("Enchanting"),
                infoLines(EnchantMenuLayout.enchantingLore()));
    }

    /** An info item's line, in its own colour, italic off ({@code MenuIcons.line}). */
    private static Component infoLine(EnchantMenuLayout.InfoLine line) {
        return MenuIcons.line(line.text(), line.color());
    }

    private static List<Component> infoLines(List<EnchantMenuLayout.InfoLine> lines) {
        List<Component> out = new ArrayList<>(lines.size());
        for (EnchantMenuLayout.InfoLine line : lines) out.add(infoLine(line));
        return out;
    }

    /**
     * THE FOUR COLUMN HEADERS (Ben, 2026-12-19): a stained glass pane on row 2 above each column (a dye until 2026-12-20),
     * named in the pane's colour, with {@link EnchantMenuLayout#headerFor}'s lore (SEAT PLACEHOLDERS, OPEN FOR BEN); and
     * while the input slot is empty, a GREY pane with no name and no lore ({@link EnchantMenuLayout#headerShown}, Ben's
     * "remain grey until an item is put into the enchanting slot"). Every repaint runs this, so placing gear colours them
     * and taking it out greys them, without reopening. A display item, never a cell: {@link EnchantMenuLayout#cellAt}
     * answers empty on row 2, so {@link #onClick} does nothing with a click on one, by the same line every filler slot
     * already takes.
     */
    private void renderHeaders(GearClass heldClass) {
        for (int slot = 0; slot < EnchantMenuLayout.SLOTS; slot++) {
            EnchantMenuLayout.Header header = EnchantMenuLayout.headerShown(slot, heldClass);
            List<Component> lore = new ArrayList<>();
            for (int i = 0; i < header.lore().size(); i++) {
                // The column's own sentence in gray, the rule shared by every header in dark gray (CC's call).
                boolean last = i == header.lore().size() - 1;
                lore.add(MenuIcons.line(header.lore().get(i), last ? NamedTextColor.DARK_GRAY : NamedTextColor.GRAY));
            }
            getInventory().setItem(header.rawSlot(), MenuIcons.icon(Material.valueOf(header.material()),
                    MenuIcons.line(header.name(), header.nameColor()), lore));
        }
    }

    /**
     * THE EMPTY-SLOT MARKERS (2026-11-23; the columns re-cut the same day, the seat's W3). One in the FIRST cell of each
     * of the two columns that can be empty, the weapon column (slot 0) and the unique column (slot 1), when that slot has
     * no candidate. Their wordings are {@link EnchantMenuLayout#emptyMarkerFor}'s, SEAT PLACEHOLDERS, OPEN FOR BEN. The
     * "Unique" name tag that sat at index 1 was REMOVED (Ben: "We can remove the placeholder names/labels above the
     * columns."); since 2026-12-19 a named dye sits above each column on row 2 ({@link #renderHeaders}, Ben's), and each
     * marker sits on the column's first candidate row, prose row 3.
     *
     * <p>A click on a marker resolves to (slot, candidate 0), which {@link #applyCandidateClick} returns from at its
     * "filler, not a refusal" line before anything is read, priced or written: the slot has no candidate 0. So it changes
     * nothing and charges nothing, by the same line every empty cell already took.
     */
    private void renderEmptyMarkers(EnchantState state, GearClass heldClass) {
        for (int slot = 0; slot < EnchantMenuLayout.SLOTS && slot < state.slots().size(); slot++) {
            if (!state.slots().get(slot).candidates().isEmpty()) continue;
            int at = slot;
            EnchantMenuLayout.emptyMarkerFor(slot, heldClass).ifPresent(marker ->
                    getInventory().setItem(EnchantMenuLayout.rawSlotFor(at, 0), MenuIcons.icon(Material.GRAY_DYE,
                            MenuIcons.line(marker.name(), NamedTextColor.DARK_GRAY),
                            List.of(MenuIcons.line(marker.lore(), NamedTextColor.DARK_GRAY)))));
        }
    }

    /**
     * The bookshelf readout, which is a real measurement now rather than a labelled placeholder.
     *
     * <p><b>A counted zero is not the zero the placeholder was avoiding.</b> The previous pass
     * deliberately said "Not implemented yet" rather than rendering {@code 0%}, because a readout
     * showing a zero when nothing is measured is indistinguishable from a working one that measured
     * zero. Printing the SCALE beside the count is what settles that: "0/30" is legible as a
     * measurement against a known maximum, where a bare "0%" was not.
     */
    private ItemStack bookshelfIcon() {
        // The words are EnchantMenuLayout's (Ben's, 2026-12-20: the name lime, three rows in light grey). Its discount row
        // is clampPower, not bookshelfPower directly: the percentage shown and the percentage charged come out of ONE
        // expression, so the number here cannot drift from the number on the cells.
        ItemStack icon = MenuIcons.icon(Material.BOOKSHELF,
                infoLine(EnchantMenuLayout.bookshelfName(bookshelfPower)),
                infoLines(EnchantMenuLayout.bookshelfLore(bookshelfPower)));

        // THE STACK SIZE IS THE READOUT AT A GLANCE, AND THE ZERO EDGE IS WHY IT IS CLAMPED.
        //
        // An ItemStack of amount 0 renders as NOTHING -- an empty cell, indistinguishable from a
        // feature that is not there, which is MenuIcons.placeholder's whole argument and the reason
        // this slot printed "0/30" rather than "0%" in the first place. So the AMOUNT floors at 1
        // and the NAME carries the exact figure.
        //
        // That makes power 0 and power 1 show the SAME single book, which is deliberate: an item
        // of amount 1 also shows no count badge, so the two were never distinguishable by bulk
        // anyway. They are distinguishable by TEXT -- "Bookshelf Power 0/30" against "1/30" -- and
        // the text is the measurement. The stack is the glance.
        icon.setAmount(Math.max(1, Math.min(bookshelfPower, icon.getMaxStackSize())));

        // The glint marks the CEILING, so a player can see they have stopped gaining without
        // reading the number. MAX_POWER is EnchantCost's, not a literal, so the mark and the
        // clamp cannot disagree.
        if (bookshelfPower >= EnchantCost.MAX_POWER) {
            icon.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        }
        return icon;
    }

    /**
     * The four columns (three until 2026-11-23), three candidates deep (four from 2026-11-23 until 2026-12-19). A slot that
     * rolled fewer than three candidates leaves filler behind; an
     * EMPTY weapon or unique slot shows {@link #renderEmptyMarkers}'s item instead of filler in its first cell.
     */
    private void renderCandidates(EnchantState state, GearClass heldClass) {
        renderEmptyMarkers(state, heldClass);
        for (int slot = 0; slot < EnchantMenuLayout.SLOTS && slot < state.slots().size(); slot++) {
            EnchantSlot enchantSlot = state.slots().get(slot);
            for (int index = 0; index < EnchantMenuLayout.CANDIDATES
                    && index < enchantSlot.candidates().size(); index++) {
                getInventory().setItem(EnchantMenuLayout.rawSlotFor(slot, index),
                        candidateIcon(slot, enchantSlot, index, heldClass));
            }
        }
    }

    /**
     * One candidate cell (Ben's hover, 2026-12-19): its lines are {@link EnchantCellLines}' (the words and their order are
     * core's {@code EnchantHoverLines}, SEAT PLACEHOLDERS); this method only turns each line's role into a colour.
     *
     * <p>THE NAME IS ITS COLUMN'S COLOUR, WHATEVER ITS STATE (Ben, 2026-12-19: "I want the name of the enchant in the lore to
     * match the color of the dye the enchant is located under", "Both places"): {@link EnchantMenuLayout#columnPane}, the one
     * mapping. Until 2026-12-19 it was dark gray when locked, green when active and white otherwise; the glint (equipped)
     * and the status line carry the state now.
     *
     * <p>THE PRICE ON THE "NEXT" LINE IS THE CHARGE'S OWN CALL: {@link EnchantCharge#price}, at this table's
     * {@code bookshelfPower}, the call {@link #applyCandidateClick} charges with. One expression, not two that agree today.
     */
    private ItemStack candidateIcon(int slot, EnchantSlot enchantSlot, int index, GearClass heldClass) {
        EnchantCandidate candidate = enchantSlot.candidates().get(index);
        boolean active = enchantSlot.activeIndex() == index;
        EnchantDefinition definition =
                adapters.enchants().find(candidate.enchantId()).orElse(null);
        boolean locked = candidate.isLocked();
        GearClass lineClass = AccessoryTable.lineClass(heldClass, definition);

        List<io.github.butterflysmp.rpg.core.enchant.EnchantHoverLines.Line> lines = EnchantCellLines.of(candidate, active,
                definition,
                level -> EnchantEffectLine.bare(definition, level, lineClass, adapters.weapons()::find, placedStoreType(),
                        placedPieceScore()),
                bookshelfPower);

        Component title = MenuIcons.line(lines.get(0).text(), EnchantMenuLayout.columnPane(slot, heldClass).color());
        List<Component> lore = new ArrayList<>();
        for (io.github.butterflysmp.rpg.core.enchant.EnchantHoverLines.Line line : lines.subList(1, lines.size())) {
            lore.add(line.role() == io.github.butterflysmp.rpg.core.enchant.EnchantHoverLines.Role.BLANK
                    ? MenuIcons.blank()
                    : MenuIcons.line(line.text(), roleColor(line.role())));
        }
        ItemStack icon = MenuIcons.icon(iconMaterial(definition, locked), title, lore);

        // THE GLINT IS THE SELECTION MARK, AND IT IS SET IN BOTH DIRECTIONS. Explicitly false on an
        // inactive cell, not merely left unset.
        //
        // THIS USED TO BE `if (active)` ALONE, and the comment beside it argued the omission was
        // safe: "null means vanilla decides, and vanilla decides no glint because we add no
        // enchantments." THAT REASONING IS CORRECT AND DOES NOT COVER EVERY CASE REACHABLE HERE.
        //
        // Vanilla also glints by MATERIAL, and `iconMaterial` falls back to ENCHANTED_BOOK twice:
        // for a null definition, and for an `icon:` that names no material. An ENCHANTED_BOOK
        // glints on its own. So an enchant whose icon is misspelled -- GATE ROW 23's exact staging
        // -- would render glinting and read as PERMANENTLY SELECTED, in the one screen where the
        // glint is the only thing saying which candidate is active.
        //
        // *** THE DEFAULT IS NOT NEUTRAL, SO SAY IT. *** That is the whole rule, and it already has
        // a second instance in this package: MenuIcons.line's explicit ITALIC=false, because lore
        // renders italic by default and "unset" is not "off". Leaving a default unstated is only
        // safe when you know what the default IS for every input that can reach it.
        //
        // A sweep of the ten DECLARED icons finds none that glints -- blaze_rod, shield,
        // spectral_arrow, golden_apple, lapis_lazuli, bow, diamond_chestplate, iron_sword, arrow,
        // anvil. THAT SWEEP IS CORRECT AND COULD NOT HAVE FOUND THIS: the eleventh material has no
        // `icon:` line to sweep, because it is a fallback in Java rather than a value in content.
        // The hole is in the FALLBACK, not the content, so a content sweep is looking in the wrong
        // file type -- not merely at too few files.
        icon.editMeta(meta -> meta.setEnchantmentGlintOverride(active));
        return icon;
    }

    /**
     * The colour of a cell line by its role. CC'S CALLS 2026-12-19, OPEN FOR BEN: the stats lines gray as the one stats line
     * was; each level under "All levels:" dark gray and the current one white; the status words green when equipped
     * (today's "Active on this item."), gray when unlocked, dark gray when locked (today's locked line); the click lines
     * gray. The NAME is never coloured here: it takes its column's colour.
     */
    static NamedTextColor roleColor(io.github.butterflysmp.rpg.core.enchant.EnchantHoverLines.Role role) {
        return switch (role) {
            case CURRENT, NEXT, HEADING, UNLOCKED, ACTION, UNEQUIP -> NamedTextColor.GRAY;
            case LEVEL, LOCKED -> NamedTextColor.DARK_GRAY;
            case LEVEL_CURRENT -> NamedTextColor.WHITE;
            case EQUIPPED -> NamedTextColor.GREEN;
            case NAME, BLANK -> throw new IllegalArgumentException(role + " is not coloured by its role");
        };
    }

    /**
     * The material an enchant renders as, from its content file.
     *
     * <p>A locked candidate keeps its own icon and is greyed by its NAME rather than by a
     * substituted item: swapping in a padlock would hide which enchant it is, which is the one
     * thing this screen must not do.
     *
     * <p>Fail-soft, the same shape as {@code WeaponItems.materialOf}: an unresolvable name falls
     * back rather than throwing. ContentValidator has already named it at boot, so this does not
     * need to be loud a second time -- but warnOnce catches a definition that never went through
     * the loader.
     */
    private Material iconMaterial(EnchantDefinition definition, boolean locked) {
        if (definition == null) return Material.ENCHANTED_BOOK;
        Material resolved = Material.matchMaterial(definition.icon());
        if (resolved == null) {
            adapters.warnOnce("enchant '" + definition.id() + "' names icon '" + definition.icon()
                    + "', which is not a material; rendering it as "
                    + EnchantDefinition.DEFAULT_ICON);
            return Material.ENCHANTED_BOOK;
        }
        return resolved;
    }

    /**
     * A candidate click, applied.
     *
     * <p>The same steps {@code /rpg enchant} takes, in the same order, for the same reasons: resolve
     * the weapon, read the state, validate in English, transform, reject the no-op, write, RE-MINT.
     * No scheduler hop: {@code InventoryClickEvent} already fires on this player's thread.
     *
     * <p><b>Two things differ from the command, and the second is deliberate.</b> The item lives in
     * an input slot rather than the main hand. And this path CHARGES where the command does not:
     * the economy gates the table, not the dev instrument, because a dev workflow has to be able to
     * build a state without grinding XP and a priced command would put a wallet in the setup line of
     * every future boot gate.
     *
     * <p><b>Where the cost sits, and why there is no rollback.</b> The check goes in front of the
     * transition and the deduction goes behind it, so everything that can refuse -- unaffordable,
     * the model throwing, the no-op, the two arms that only say something -- happens while the
     * wallet is still untouched. The deduction is then the last mutation in the method, which is
     * what makes a compensating write unnecessary rather than merely omitted.
     *
     * <p><b>Never patches lore.</b> Every edit routes through {@code WeaponItems.remint}, which
     * rebuilds the tooltip from the state that just landed and carries the enchant blob across
     * raw (2026-12-19: unless it is a canonical {@code v1} string the candidate cap cuts, rewritten to the cut alone;
     * the state written here is within the cap, so this path's own write always moves raw). Patching would let the
     * enchant block double or go stale.
     */
    private void applyCandidateClick(int slotIndex, int candidateIndex, EnchantClickIntent.Button button) {
        // 2026-12-19: any button but left and right (middle, the drop keys) changes nothing, SILENTLY, before anything is
        // read: not even the empty-table line below.
        if (button == EnchantClickIntent.Button.OTHER) return;
        ItemStack input = getInventory().getItem(INPUT_SLOT);
        if (input == null || input.getType().isAir()) {
            // "on the left" until 2026-11-23, when the input moved to the top (Ben's 3). SEAT PLACEHOLDER 2026-11-23.
            say("Put a weapon, shield, armor piece or tool in the slot at the top.", NamedTextColor.GRAY);
            return;
        }

        // DEFENCE IN DEPTH, and NOT a duplicate of acceptsInput's identical-looking check. THIS is
        // the operation that mints: editMeta would enchant every item in a stack, and remint
        // returns a FRESH stack of amount 1, silently collapsing a stack of two into one. That is
        // item destruction rather than a cosmetic glitch, so the operation that can destroy guards
        // itself instead of trusting the insert seam to have held.
        if (input.getAmount() != 1) {
            say("Only one item at a time -- take the stack out and re-insert a single one.",
                    NamedTextColor.RED);
            return;
        }

        // A re-mint needs the definition. REFUSE rather than half-edit: writing state we cannot
        // re-mint leaves an item whose PDC and whose lore disagree, which is worse than nothing.
        // resolveGear says WHY it refused before returning null, exactly as RpgCommand's
        // resolveHeldGear does -- one resolver, one set of refusals, for weapons and shields alike.
        PlacedGear gear = resolveGear(input);
        if (gear == null) return;

        // THE LADDER BEFORE ANY CLICK (2026-12-20): an item not yet converted is converted now and the click is void, because
        // it was aimed at columns that no longer exist. He sees the new columns and clicks again. Nothing is charged.
        if (convertInputIfDue()) {
            render();
            viewer.updateInventory();
            return;
        }

        EnchantState before = stateOf(gear, input);
        // Filler (an empty row, or an empty column's marker), not a refusal. A LEFT click on it is silent, as before; a
        // RIGHT click is told once what a right click does (2026-12-19), EnchantClickIntent's NOTHING for an empty row.
        if (slotIndex >= before.slots().size()
                || candidateIndex >= before.slots().get(slotIndex).candidates().size()) {
            if (button == EnchantClickIntent.Button.RIGHT) {
                say(EnchantMenuLayout.RIGHT_CLICK_DOES_NOTHING, NamedTextColor.GRAY);
            }
            return;
        }
        EnchantSlot slot = before.slots().get(slotIndex);

        EnchantCandidate candidate = slot.candidates().get(candidateIndex);
        EnchantDefinition enchant = adapters.enchants().find(candidate.enchantId()).orElse(null);
        String name = enchant != null ? enchant.displayName() : candidate.enchantId();
        EnchantClickIntent intent = EnchantClickIntent.of(slot, candidateIndex, enchant, button);

        // THE COST CHECK, IN FRONT OF THE TRANSITION. Nothing has been written and nothing charged,
        // so an unaffordable click is a click that did not happen -- the same shape as acceptsInput
        // refusing a place. The wallet is the player's WHOLE bank including the part-full bar, not a
        // level count: levels are not a linear currency and 40 of them is not twice 20.
        // 2026-12-19: EnchantCharge.price, the ONE call the cell's "Next" line also prices with (Ben's hover).
        int cost = EnchantCharge.price(intent, candidate.level(), bookshelfPower);
        int wallet = XpCurve.totalPoints(viewer.getLevel(), viewer.getExp());
        if (wallet < cost) {
            say(name + " costs " + cost + " XP; you have " + wallet + ".", NamedTextColor.RED);
            return;
        }

        EnchantState after;
        try {
            after = switch (intent) {
                // ORDER IS LOAD-BEARING: withActive REFUSES a locked candidate, so the level has to
                // land first and the activation has to run on the RESULT, not on `before`.
                case UNLOCK -> before.withLevel(slotIndex, candidateIndex, 1)
                        .withActive(slotIndex, candidateIndex);
                case ACTIVATE -> before.withActive(slotIndex, candidateIndex);
                case LEVEL_UP -> before.withLevel(slotIndex, candidateIndex, candidate.level() + 1);
                case AT_MAX -> {
                    say(name + " is already at its maximum.", NamedTextColor.GRAY);
                    yield before;
                }
                case UNKNOWN_ENCHANT -> {
                    say("'" + candidate.enchantId() + "' has no content file loaded -- refusing to"
                            + " change a level nothing defines a maximum for.", NamedTextColor.RED);
                    yield before;
                }
                case EMPTY -> before;
                // 2026-12-19, Ben's right click. Off, its level kept, for nothing; through the same write and re-mint
                // below as every other change, so the item's tooltip, its glint and its vanilla enchants follow.
                case UNEQUIP -> before.withoutActive(slotIndex);
                // A right click that changes nothing is told so once ("a no-op WITH feedback"); the button check is
                // belt and braces, since OTHER returned at the top of this method.
                case NOTHING -> {
                    if (button == EnchantClickIntent.Button.RIGHT) {
                        say(EnchantMenuLayout.RIGHT_CLICK_DOES_NOTHING, NamedTextColor.GRAY);
                    }
                    yield before;
                }
            };
        } catch (IllegalArgumentException ex) {
            // The model's own refusal, verbatim. It knows why better than a paraphrase here would.
            say(ex.getMessage(), NamedTextColor.RED);
            return;
        }

        // Records give equals() free, so a no-op is exact rather than inferred. The arms above have
        // already said why, which is what keeps a handled no-op from looking like a dead click.
        if (after.equals(before)) return;

        input.editMeta(meta -> EnchantItems.write(meta, after, adapters.keys()));
        // remint returns a NEW stack, so `input` is stale from here and render() must re-read.
        getInventory().setItem(INPUT_SLOT, gear.remint(input, adapters));

        // THE DEDUCTION, AND IT IS THE LAST MUTATION IN THIS METHOD. Every path that can refuse sits
        // ABOVE it -- the affordability check, the model's own IllegalArgumentException, the
        // equals(before) no-op, and the two arms that say something and yield `before` -- so a
        // refused click, a no-op click and an unaffordable click are indistinguishable from the
        // wallet's point of view. THERE IS NO ROLLBACK because the ordering removes the need for
        // one: if the write or the re-mint above threw, no XP has moved. A compensating write in a
        // catch would be a second write on an error path no test can reach, and it double-refunds if
        // the throw lands after the wallet was already restored. The residual case -- an exception
        // between the re-mint and here, which no shipped path produces -- grants an enchant free,
        // which fails TOWARDS the player and is visible on the item. Charging first would fail
        // towards a player charged for nothing, which is not visible anywhere.
        //
        // This is NOT setLevel(getLevel() - costInLevels). The deduction is `wallet - cost` in
        // POINTS; setLevel and setExp are only how that computed total is written back, through
        // XpCurve's exact inverse of the read. giveExp(-n) would walk the levels down through float
        // accumulation inside NMS and bump the scoreboard XP score as a side effect.
        if (cost > 0) {
            // max(0, ..) cannot fire -- the check above passed and nothing between here and it
            // yields this thread -- and is kept rather than argued away.
            int remaining = Math.max(0, wallet - cost);
            viewer.setLevel(XpCurve.levelFor(remaining));
            viewer.setExp(XpCurve.progressFor(remaining));
        }

        render();
        viewer.updateInventory();

        say(feedbackFor(intent, name, after, candidate.enchantId(), gear.gearClass(), cost),
                NamedTextColor.GRAY);

        // No stat reconcile: PlayerHealthSystem re-reads the held weapon every scan tick, and the
        // weapon is not held while it is sitting in this menu.
    }

    /**
     * What just happened, and what it means ON THIS WEAPON.
     *
     * <p>Routed through {@code EnchantEffectLine} so the reply says "inert: a Melee enchant on a
     * Ranged weapon" when that is the truth -- the moment the mistake is correctable is right after
     * making it, not on a later inspection. Same reasoning that put the line on
     * {@code /rpg enchant active}.
     */
    private String feedbackFor(EnchantClickIntent intent, String name, EnchantState after,
                               String enchantId, GearClass heldClass, int cost) {
        EnchantDefinition enchant = adapters.enchants().find(enchantId).orElse(null);
        int level = after.activeLevel(enchantId);
        String effect = EnchantEffectLine.of(enchant, Math.max(1, level), AccessoryTable.lineClass(heldClass, enchant),
                adapters.weapons()::find, placedStoreType(), placedPieceScore());

        return switch (intent) {
            // The spend is named on the two arms that spend, and NOT on ACTIVATE -- whose silence
            // about cost is the message. Saying "for 0 XP" there would make a free action read as a
            // transaction.
            case UNLOCK -> "Unlocked " + name + " I and made it active for " + cost + " XP." + effect;
            case ACTIVATE -> name + " is now active." + effect;
            // 2026-12-19: no effect line -- the enchant no longer has one on this item. SEAT PLACEHOLDER.
            case UNEQUIP -> EnchantMenuLayout.unequipped(name);
            case LEVEL_UP -> name + " is now " + EnchantLoreLines.romanNumeral(level)
                    + " for " + cost + " XP." + effect;
            // Unreachable: these four arms return `before`, so equals() short-circuits above them.
            // Kept because the switch is exhaustive and a silent default arm is how a new intent
            // ships with no words.
            case AT_MAX, UNKNOWN_ENCHANT, EMPTY, NOTHING -> name + " is unchanged.";
        };
    }

    private void say(String message, NamedTextColor color) {
        viewer.sendMessage(Component.text(message, color));
    }
}
