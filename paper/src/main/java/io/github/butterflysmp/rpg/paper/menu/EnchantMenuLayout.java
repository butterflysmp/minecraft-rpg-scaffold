package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;

import java.util.Optional;

/**
 * Where everything sits in the enchant table, and what will not fit.
 *
 * <p>Pure arithmetic over a 54-slot chest -- no Bukkit, no {@code Inventory}, no {@code ItemStack}
 * -- for the reason {@code WeaponLore} and {@code EnchantEffectLine} are: an {@code ItemStack}
 * cannot be constructed in a unit test ("No RegistryAccess implementation found") and there is no
 * MockBukkit, so the only way any of this reaches the two-second loop is to be the half that does
 * not touch Minecraft. What is left for the boot gate is then genuinely "look at it", not "does the
 * arithmetic work".
 *
 * <h2>COORDINATES ARE 1-BASED IN PROSE AND 0-BASED IN CODE, AND THIS SECTION SAYS WHICH</h2>
 *
 * <b>Every position described in words on this project is 1-BASED</b> -- "row 2, slot 5" is what an
 * operator says and what a player counts. <b>Every index in the code is 0-BASED</b>, because
 * {@code index = row * 9 + col} is what a chest inventory is.
 *
 * <pre>
 *   index = (row - 1) * 9 + (col - 1)        prose -> code
 * </pre>
 *
 * <p><b>THIS FILE USED TO MIX THEM AND IT WAS A DEFECT WAITING TO BE READ.</b> Its javadoc said the
 * candidates were at <i>"COLUMNS 2, 4 and 6 ... ROWS 2, 3 and 4"</i> -- 0-based -- while every
 * instruction about this screen arrives 1-based. <b>"Rows 2, 3 and 4" is true in both conventions
 * and means different rows in each</b>, so a change implemented from the old javadoc would have
 * moved nothing and passed every gate row.
 *
 * <p>That is the raw-versus-index defect {@code NexusLock} records, one abstraction up: <b>two
 * coordinate spaces, the same numerals legal in both, and nothing in the type system to tell them
 * apart.</b> The remedy is the same -- name the space, once, where the numbers live.
 *
 * <h2>THE LAYOUT, IN 1-BASED PROSE (2026-11-23: Ben's, and one SEAT PLACEHOLDER)</h2>
 *
 * <pre>
 *   row 1     col 2   the "Unique" label        index  1   (SEAT PLACEHOLDER 2026-11-23)
 *             col 5   the INPUT slot            index  4   (Ben: "where the Enchantment table info item was")
 *             col 8   the bookshelf readout     index  7   (Ben: "move the bookshelf to the left of that")
 *             col 9   the info item             index  8   (Ben: "the top right corner")
 *   rows 2-5  col 2   the UNIQUE slot's cands   indices 10 19 28 37   (Ben: "collum 2")
 *             cols 4, 6, 8   the normal slots   indices 12 21 30 39 / 14 23 32 41 / 16 25 34 43
 *                                                       (Ben: "where they are today")
 *   row 6     col 5   Back (from the Nexus)     index 48
 *             col 6   Close                     index 49
 * </pre>
 *
 * <p><b>ROWS 2-5 ARE THE SEAT'S PLACEHOLDER, NOT BEN'S</b> (the seat's amendment, 2026-11-23, told to Ben): four
 * candidates a column do not fit on rows 3-5, and row 6 holds Back and Close, so each column runs down rows 2 to 5.
 * The block was rows 3-5 from Ben's earlier ruling until then.
 *
 * <p>A COLUMN is one enchant slot's worth of choices and is read top to bottom; the columns advance
 * by two so they are not adjacent. Slot 0 (the unique slot) is column 2, so the four columns are 2, 4, 6 and 8: ONE
 * stride from ONE first column, which is why both directions below are still three constants.
 *
 * <p>(This block read, until 2026-11-23: the hint at index 4, the bookshelf at 8, the input at 10, three columns at
 * 4/6/8 on rows 2-4, Close at 49. That diagram was itself already stale: the input had moved to 19 and the block down
 * a row, as the constants' own javadoc records.)
 *
 * <h2>2026-12-19: THREE ROWS OF ENCHANTS UNDER A NAMED DYE (Ben's)</h2>
 *
 * Ben, verbatim: <i>"1. Moving the maxium enchants per column from 4 to 3 2. Shifting the enchants down one slot (rows 3
 * 4 and 5 slots 2 4 6 and 8) 3. The previous top slot of each column will now be a Dye with info about what that column
 * is. The first column will be yellow dye named Unique Enchants. The second column Elemental Enchants with blue dye. The
 * third Common Enchants with white dye."</i> Asked about the fourth column, he chose white, "Common Enchants".
 *
 * <pre>
 *   row 1     col 5   the INPUT slot            index  4
 *             col 8   the bookshelf readout     index  7
 *             col 9   the info item             index  8
 *   row 2     cols 2, 4, 6, 8   the column headers   indices 10 12 14 16   ({@link #headerSlotFor})
 *                                yellow "Unique Enchants", blue "Elemental Enchants", white "Common Enchants" x2
 *   rows 3-5  col 2   index 0's candidates      indices 19 28 37
 *             cols 4, 6, 8                       indices 21 30 39 / 23 32 41 / 25 34 43
 *   row 6     col 5   Back 48, col 6 Close 49
 * </pre>
 *
 * <p>The headers are display items, never cells: {@link #cellAt} answers empty on row 2, because the candidate rows now
 * START at row 3. The code's names for the columns are NOT Ben's: see {@code EnchantRoll.Kind}.
 */
public final class EnchantMenuLayout {

    private EnchantMenuLayout() {}

    /** A double chest. Six rows of nine. */
    public static final int SIZE = 54;
    public static final int ROWS = 6;
    private static final int COLUMNS = 9;

    /**
     * Closes the menu and returns the weapon -- the same path Esc takes, because it IS that path.
     *
     * <p>Row 6, column 5. Labelled "Close" on a BARRIER, not "Back" with an arrow: this closes
     * rather than navigates, and {@code MenuIcons.close} carries that distinction.
     *
     * <h2>THE DISAGREEMENT IS OVER. THIS WAS 0, AND EVERY OTHER SCREEN SAID 49</h2>
     *
     * <b>{@code CraftingMenuLayout.CLOSE_SLOT}'s javadoc recorded the divergence as DELIBERATE</b>
     * -- <i>"the two menus disagree about where Close lives, deliberately, because only the
     * crafting screen was redesigned"</i> -- and {@code NexusMenuLayout} cited it as settled and
     * not to be re-litigated. <b>Both paragraphs were true when written and are now false.</b>
     *
     * <p>They are rewritten rather than deleted, and the argument they carried is kept: a
     * divergence that exists because one screen was redesigned and another was not is a REASON, and
     * the next person to find two screens disagreeing needs to know it was noticed rather than
     * overlooked. What changed is that the enchant screen has now been redesigned too, so the
     * condition the divergence rested on is gone.
     *
     * <p><b>Close is 49 on every screen in this plugin.</b> Crafting, the hub, settings, and now
     * here.
     */
    public static final int CLOSE_SLOT = 49;

    /**
     * The one slot in the whole menu a player may put an item into or take one out of.
     *
     * <p>Row 3, column 2 -- left of the candidate block, on its first row.
     *
     * <h2>THIS SLOT HAS BEEN RIGHT TWICE AND SUPERSEDED TWICE. THE WHOLE TRAIL IS KEPT</h2>
     *
     * Per {@code MenuIcons.close}'s precedent: an argument can outlive the thing it argued for, and
     * deleting it along with its position loses the only reason anyone would have to reconsider.
     * <b>The next reader should find the trail rather than the latest state.</b>
     *
     * <p><b>49, BOTTOM-CENTRE -- the first position.</b> Its javadoc said: <i>"Bottom-centre,
     * directly under the three candidate columns, and directly above the player's own inventory --
     * so the item travels the shortest distance and the thing being enchanted sits nearest the
     * choices being made about it."</i> Still true, and still what was given up: from anywhere in
     * the upper rows the item travels further from the hotbar than it did from 49.
     *
     * <p><b>10, TOP-LEFT -- the second.</b> Two reasons: the screen reads as a FORM, input first
     * and results below; and <b>CLOSE takes 49 because every other screen in this project has it
     * there.</b> One of the two had to move, and <b>consistency across screens outranks travel
     * within one</b> -- a player learns Close once and uses it on four screens, and learns the
     * input slot once per screen anyway. <b>Both of those reasons survive intact at 19</b>; the
     * form still reads downwards and Close still has 49.
     *
     * <p><b>19, HERE -- the third, and it is a consequence rather than a new argument.</b> Ben
     * ruled the candidate block down one row; the input keeps its place beside the block's first
     * row and moves with it. Nothing about 10 was found wrong.
     *
     * <p>So: if someone proposes moving the input nearer the player again, the answer is that it
     * costs the Close convergence above, not that nobody thought of it.
     *
     * <p><b>4, TOP-CENTRE -- the fourth, and it is BEN'S, 2026-11-23:</b> <i>"The Slot for the item that is being
     * enchanted should go where the Enchantment table info item was."</i> The info item went to the top right corner
     * (<i>"Move the Enchantment Table info item to the top right corner"</i>), and the candidate block grew to four
     * columns of four, filling rows 2-5 from column 2, so 19 is now a unique-slot cell. Close keeps 49, so the reason 10
     * and 19 were chosen over 49 still holds; what is given up is, again, travel from the hotbar.
     */
    public static final int INPUT_SLOT = 4;

    /**
     * Back to the Nexus. <b>Slot 48, beside {@link #CLOSE_SLOT} -- 48/49, like every other
     * screen.</b>
     *
     * <h2>IT WAS MISSING, NOT MISPLACED, AND NO ROW ASKED</h2>
     *
     * The slice that gave the Nexus a crafting station and an enchanting station gave <b>crafting
     * a Back button and enchanting none</b>. Not a wrong position -- the constant did not exist and
     * nothing rendered. A player who opened this screen from the hub could only reach it again by
     * closing and re-opening the star.
     *
     * <p><b>What let it ship: the gate asked the crafting screen and never asked this one.</b>
     * There was a row for Back-from-the-hub on crafting and a control for its absence from a world
     * block; the enchant screen had no equivalent row, so the omission had nothing to fail. <b>A
     * feature missing from one of two parallel surfaces is invisible to a gate that only stages
     * the other.</b>
     *
     * <h2>FREE HERE, UNLIKE CRAFTING</h2>
     *
     * This screen has <b>no status bar</b>, so 48 displaces nothing and needs no exclusion set.
     * {@code CraftingMenuLayout.BACK_SLOT} had to buy the same slot from its bottom row; here it
     * was simply empty.
     */
    public static final int BACK_SLOT = 48;

    /**
     * The bookshelf readout: row 1, column 8, LEFT of the info item (Ben, 2026-11-23: <i>"move the bookshelf to the left
     * of that"</i>). Was 8, the top right corner, which the info item now takes.
     */
    public static final int BOOKSHELF_SLOT = 7;

    /**
     * The info item: row 1, column 9, the TOP RIGHT CORNER (Ben, 2026-11-23: <i>"Move the Enchantment Table info item to
     * the top right corner"</i>). Was 4, top-centre, "where a screen is read from"; the input slot takes 4 now.
     */
    public static final int INFO_SLOT = 8;

    // THE "Unique" LABEL AT INDEX 1 WAS REMOVED, 2026-11-23 (the seat's W3; Ben: "We can remove the placeholder
    // names/labels above the columns."). Nothing replaces it: index 1 is filler. The constant went with it, so no caller
    // can still paint there.

    /** What an empty weapon or unique slot shows in its column's first cell: a name and one lore line. */
    public record EmptyMarker(String name, String lore) {}

    /**
     * THE TWO EMPTY-SLOT MARKERS (the seat's W3, 2026-11-23): the two columns that can be empty, each with its own words.
     * A normal slot never shows one (it has the normal pool, which no shipped gear has empty). The wordings are
     * {@link #emptyMarkerFor(int, io.github.butterflysmp.rpg.core.weapon.GearClass)}'s.
     */
    public static Optional<EmptyMarker> emptyMarkerFor(int slot) {
        return emptyMarkerFor(slot, null);
    }

    /**
     * THE ONE PLACE the empty-column wording is chosen, BY THE GEAR'S KIND (the seat, 2026-11-25).
     *
     * <p><b>RENAMED TO BEN'S COLUMN NAMES, 2026-12-19: SEAT PLACEHOLDERS, OPEN FOR BEN.</b> The header above index 0 now
     * reads "Unique Enchants" and the one above index 1 "Elemental Enchants" (Ben's), so the old marker words ("No weapon
     * enchant", "No piece enchant", "No unique enchant") would have contradicted the header over them. Index 0 reads "No
     * unique enchant" for every kind, its lore line by kind (armour's piece-specific E1 pool keeps its own line); index 1
     * reads "No elemental enchant" for every kind. These replace the seat's placeholders of 2026-11-23 and 2026-11-25.
     * (2026-12-20, update 6: armour has no index 0 or 1 marker at all now; its four columns are Common.)
     *
     * @param gearClass the placed gear's class, or null for none (the weapon's words)
     */
    public static Optional<EmptyMarker> emptyMarkerFor(int slot, io.github.butterflysmp.rpg.core.weapon.GearClass gearClass) {
        // 2026-12-20 (update 6): ARMOUR'S FOUR COLUMNS ARE COMMON (kindOf(slot, ARMOR) is NORMAL), so armour shows no
        // marker in any column; its piece-specific line ("Nothing is tied to this armor slot yet.") went with the column.
        return switch (io.github.butterflysmp.rpg.core.enchant.EnchantRoll.kindOf(slot, gearClass)) {
            case WEAPON -> Optional.of(new EmptyMarker("No unique enchant", "Nothing is tied to this weapon yet."));
            case UNIQUE -> Optional.of(new EmptyMarker("No elemental enchant",
                    "Nothing is tied to this item's element yet."));
            case NORMAL -> Optional.empty();
        };
    }

    /**
     * THE COLOUR OF A COLUMN (Ben, 2026-12-19): the pane over it, and the colour text about that column is printed in. ONE
     * place, by {@link #columnPane}, and the colour each enchant's name takes by the column it sits in (Ben: <i>"I want the
     * name of the enchant in the lore to match the color of the dye the enchant is located under"</i>). {@code material} is
     * a Bukkit {@code Material} NAME, kept as a string so this class stays free of Bukkit and testable in the two-second
     * loop; {@code EnchantMenu} resolves it.
     *
     * <p><b>A DYE until 2026-12-20, a stained glass pane of the same colour since</b> (Ben: <i>"The 4 dyes change to their
     * respective colors of stained glass panes."</i>). The enum was {@code ColumnDye} until then.
     *
     * <p>The text colours are the nearest of Minecraft's sixteen named chat colours to each dye: {@code YELLOW},
     * {@code BLUE}, {@code WHITE}. CC'S CALL, OPEN FOR BEN (the dye's own RGB, blue above all, reads far darker).
     */
    public enum ColumnPane {
        YELLOW("YELLOW_STAINED_GLASS_PANE", net.kyori.adventure.text.format.NamedTextColor.YELLOW),
        BLUE("BLUE_STAINED_GLASS_PANE", net.kyori.adventure.text.format.NamedTextColor.BLUE),
        WHITE("WHITE_STAINED_GLASS_PANE", net.kyori.adventure.text.format.NamedTextColor.WHITE);

        private final String material;
        private final net.kyori.adventure.text.format.NamedTextColor color;

        ColumnPane(String material, net.kyori.adventure.text.format.NamedTextColor color) {
            this.material = material;
            this.color = color;
        }

        /** The pane's {@code Material} name. */
        public String material() {
            return material;
        }

        /** The chat colour the column's name is printed in. */
        public net.kyori.adventure.text.format.NamedTextColor color() {
            return color;
        }
    }

    /**
     * The pane over enchant slot {@code slot} (a dye until 2026-12-20), by its kind (Ben, 2026-12-19): index 0
     * ({@code WEAPON}, his "Unique Enchants") yellow, index 1 ({@code UNIQUE}, his "Elemental Enchants") blue, the
     * {@code NORMAL} ones (his "Common Enchants") white. THE ONE PLACE a column's colour is chosen, for the header's pane,
     * the cell's name and the gear's own tooltip ({@code EnchantLore}).
     *
     * <p>ON AN ACCESSORY (Ben, 2026-12-19: "Unique and three common"): its built-in enchants sit one a column by index, so the
     * kinds do not describe them; index 0 is yellow and indices 1 to 3 are white. No blue on an accessory.
     *
     * @param gearClass the gear's class, or null when there is none; only {@link
     *                  io.github.butterflysmp.rpg.core.weapon.GearClass#ACCESSORY} changes the answer
     */
    public static ColumnPane columnPane(int slot, io.github.butterflysmp.rpg.core.weapon.GearClass gearClass) {
        if (gearClass == io.github.butterflysmp.rpg.core.weapon.GearClass.ACCESSORY) {
            return slot == 0 ? ColumnPane.YELLOW : ColumnPane.WHITE;
        }
        // 2026-12-20 (update 6): by the GEAR's columns, so all four of armour's are white (Common).
        return switch (io.github.butterflysmp.rpg.core.enchant.EnchantRoll.kindOf(slot, gearClass)) {
            case WEAPON -> ColumnPane.YELLOW;
            case UNIQUE -> ColumnPane.BLUE;
            case NORMAL -> ColumnPane.WHITE;
        };
    }

    /**
     * One column's header: where it sits, its material (a {@code Material} NAME), its name's colour, its name (Ben's) and
     * its lore lines (placeholders). Until 2026-12-20 it carried the {@code ColumnDye} itself; it carries the material and
     * colour now so the GREY header ({@link #greyHeaderFor}), which is no column's colour, is the same shape.
     */
    public record Header(int rawSlot, String material, net.kyori.adventure.text.format.NamedTextColor nameColor, String name,
                         java.util.List<String> lore) {

        /** A coloured header: the column's pane, its name in the column's colour. */
        static Header of(int rawSlot, ColumnPane pane, String name, java.util.List<String> lore) {
            return new Header(rawSlot, pane.material(), pane.color(), name, lore);
        }
    }

    /** The material of every header while the input slot is empty (Ben, 2026-12-20: "remain grey"). */
    public static final String GREY_HEADER_MATERIAL = "GRAY_STAINED_GLASS_PANE";

    /**
     * THE GREY HEADER over column {@code slot} (Ben, 2026-12-20: <i>"Those same glass panes remain grey until an item is
     * put into the enchanting slot"</i>): a GRAY stained glass pane with NO name and NO lore. SEAT PLACEHOLDER 2026-12-20,
     * OPEN FOR BEN: nameless and loreless because a column's kind is not known until gear is in the slot (armour, weapons
     * and accessories differ). It is NOT the filler: {@code MenuIcons.FILLER} is black.
     */
    public static Header greyHeaderFor(int slot) {
        return new Header(headerSlotFor(slot), GREY_HEADER_MATERIAL, net.kyori.adventure.text.format.NamedTextColor.GRAY, "",
                java.util.List.of());
    }

    /**
     * THE HEADER THE SCREEN SHOWS over column {@code slot}: grey ({@link #greyHeaderFor}) while no gear is in the input,
     * else {@link #headerFor}'s, in its column's colour. The one place {@code EnchantMenu} asks.
     *
     * @param placedClass the class of the gear in the input, or null when no gear resolves there (an empty slot)
     */
    public static Header headerShown(int slot, io.github.butterflysmp.rpg.core.weapon.GearClass placedClass) {
        return placedClass == null ? greyHeaderFor(slot) : headerFor(slot, placedClass);
    }

    /** One line of an info item: its words and their colour. {@code EnchantMenu} renders it, italic off. */
    public record InfoLine(String text, net.kyori.adventure.text.format.NamedTextColor color) {}

    /** Ben's "light grey" (2026-12-20), the colour of both info items' lore. {@code GRAY}, not {@code DARK_GRAY}. */
    private static final net.kyori.adventure.text.format.NamedTextColor INFO_LORE_COLOR =
            net.kyori.adventure.text.format.NamedTextColor.GRAY;

    /**
     * THE "Enchanting" ITEM'S LORE (Ben, 2026-12-20), his four rows, light grey, the same with and without gear in the slot
     * (SEAT PLACEHOLDER 2026-12-20: until then it had two lores, and Ben gave one). The "four" and the "3" are built from
     * {@code EnchantRoll.SLOTS} and {@code EnchantRoll.MAX_CANDIDATES}, so if either moves the text moves with it and
     * {@code EnchantMenuLayoutTest} goes red on Ben's sentence rather than letting it go stale.
     */
    public static java.util.List<InfoLine> enchantingLore() {
        return java.util.List.of(
                new InfoLine("Place an item into the empty slot to enchant it.", INFO_LORE_COLOR),
                new InfoLine("Use XP to enchant and upgrade your item.", INFO_LORE_COLOR),
                new InfoLine("Each item has " + numberWord(io.github.butterflysmp.rpg.core.enchant.EnchantRoll.SLOTS)
                        + " columns and up to " + io.github.butterflysmp.rpg.core.enchant.EnchantRoll.MAX_CANDIDATES
                        + " enchants in each.", INFO_LORE_COLOR),
                new InfoLine("Enchants are randomly pulled from specific pools.", INFO_LORE_COLOR));
    }

    /** A count in words, as Ben wrote "four"; past nine, the digits. */
    private static String numberWord(int n) {
        String[] words = {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine"};
        return n >= 0 && n < words.length ? words[n] : Integer.toString(n);
    }

    /**
     * THE "Bookshelf Power" ITEM'S NAME: {@code "Bookshelf Power N/30"}, unchanged, in LIME (Ben, 2026-12-20). SEAT
     * PLACEHOLDER 2026-12-20: "lime" read as {@code GREEN} (#55FF55, the light green the "Enchanting" name already uses;
     * {@code DARK_GREEN} is the dark one).
     */
    public static InfoLine bookshelfName(int power) {
        return new InfoLine("Bookshelf Power " + power + "/" + io.github.butterflysmp.rpg.core.enchant.EnchantCost.MAX_POWER,
                net.kyori.adventure.text.format.NamedTextColor.GREEN);
    }

    /**
     * THE "Bookshelf Power" ITEM'S LORE (Ben, 2026-12-20), three rows, light grey. Row 2's figures are built from the
     * cost model: one shelf is power 1 ({@code BookshelfPower} counts one a shelf), and {@code EnchantCost.clampPower(1)}
     * is the percent that power takes off; the cap is {@code EnchantCost.MAX_POWER}. Row 3 is the current discount (Ben
     * chose "The current discount"), {@code clampPower(power)}, the expression the charge uses.
     */
    public static java.util.List<InfoLine> bookshelfLore(int power) {
        int perShelf = io.github.butterflysmp.rpg.core.enchant.EnchantCost.clampPower(1);
        return java.util.List.of(
                new InfoLine("Place bookshelves in a ring around the table for a discount.", INFO_LORE_COLOR),
                new InfoLine("Each Bookshelf is " + perShelf + "% off. Caps at "
                        + io.github.butterflysmp.rpg.core.enchant.EnchantCost.MAX_POWER + "%.", INFO_LORE_COLOR),
                new InfoLine("Current discount: " + io.github.butterflysmp.rpg.core.enchant.EnchantCost.clampPower(power) + "%",
                        INFO_LORE_COLOR));
    }

    /** The last lore line on every header. SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN. */
    public static final String HEADER_LAST_LINE = "One enchant in each column can be equipped.";

    /** The one column line on every header over an ACCESSORY (2026-12-19). SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN. */
    public static final String ACCESSORY_HEADER_LINE = "Built into this accessory.";

    /**
     * THE RIGHT CLICK's WORDS (2026-12-19, Ben's "5. I want right click to unequip the enchant."). SEAT PLACEHOLDERS,
     * OPEN FOR BEN. The refusal is said once to a right click that changes nothing; the confirmation follows a right click
     * that did. (The cell's own line, "Right click to unequip.", moved 2026-12-19 to {@code EnchantHoverLines}, with every
     * other word of the cell.)
     */
    public static final String RIGHT_CLICK_DOES_NOTHING =
            "Right click takes an equipped enchant off. Left click to unlock, equip or level.";

    /** What a player is told after an UNEQUIP. SEAT PLACEHOLDER 2026-12-19, CC's words. */
    public static String unequipped(String enchantName) {
        return enchantName + " is no longer active.";
    }

    /**
     * THE HEADER OVER COLUMN {@code slot} (Ben, 2026-12-19: <i>"The previous top slot of each column will now be a Dye
     * with info about what that column is"</i>). Its NAME and COLOUR are Ben's (a dye until 2026-12-20, a stained glass pane since: {@link #columnPane}); its lore lines are SEAT PLACEHOLDERS
     * 2026-12-19, OPEN FOR BEN:
     * <ul>
     *   <li>"Unique Enchants": "Enchants only this item can roll." (until 2026-12-20, armour in the input read "Enchants
     *       only this armor slot can roll."; since then armour's four headers are all "Common Enchants")</li>
     *   <li>"Elemental Enchants": "Enchants tied to this item's element."</li>
     *   <li>"Common Enchants": "Enchants any gear of this class can roll."</li>
     *   <li>then, on every header, {@link #HEADER_LAST_LINE}.</li>
     * </ul>
     *
     * @param gearClass the placed gear's class, or null when the input is empty
     */
    public static Header headerFor(int slot, io.github.butterflysmp.rpg.core.weapon.GearClass gearClass) {
        if (gearClass == io.github.butterflysmp.rpg.core.weapon.GearClass.ACCESSORY) {
            // Ben, 2026-12-19: "Unique and three common". The column sentences below are false on an accessory, whose
            // enchants are built in, one a column; ACCESSORY_HEADER_LINE is a SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN.
            return Header.of(headerSlotFor(slot), columnPane(slot, gearClass), slot == 0 ? "Unique Enchants" : "Common Enchants",
                    java.util.List.of(ACCESSORY_HEADER_LINE, HEADER_LAST_LINE));
        }
        String name;
        String line;
        // 2026-12-20 (update 6): by the GEAR's columns, so armour's four are all "Common Enchants" with the Common line;
        // its piece-specific line ("Enchants only this armor slot can roll.") went with the column.
        switch (io.github.butterflysmp.rpg.core.enchant.EnchantRoll.kindOf(slot, gearClass)) {
            case WEAPON -> {
                name = "Unique Enchants";
                line = "Enchants only this item can roll.";
            }
            case UNIQUE -> {
                name = "Elemental Enchants";
                line = "Enchants tied to this item's element.";
            }
            default -> {
                name = "Common Enchants";
                line = "Enchants any gear of this class can roll.";
            }
        }
        return Header.of(headerSlotFor(slot), columnPane(slot, gearClass), name, java.util.List.of(line, HEADER_LAST_LINE));
    }

    /**
     * The chest index of column {@code slot}'s header: the row ABOVE its first candidate, from the same constants as
     * {@link #rawSlotFor} (2026-12-19): 0 -> 10, 1 -> 12, 2 -> 14, 3 -> 16.
     */
    public static int headerSlotFor(int slot) {
        if (slot < 0 || slot >= SLOTS) {
            throw new IllegalArgumentException("slot " + slot + " is outside 0.." + (SLOTS - 1));
        }
        return (FIRST_CANDIDATE_ROW - 1) * COLUMNS + (FIRST_SLOT_COLUMN + COLUMN_STRIDE * slot);
    }

    /**
     * The bound: FOUR enchant slots (the unique one and three normal) of FOUR candidates each (2026-11-23, the seat's
     * rulings V1 and V2: Ben's "3 in addition to the unique enchantment" and "a chance for 4 enchantments in each
     * instead of 3"). Was three of three.
     *
     * <p>A UI-SIDE bound, exactly as {@code RpgCommand.MAX_DEV_SLOT = 2} is a command-side one.
     * {@link EnchantState} deliberately does not cap slot count -- whether an item gets a fixed 3 or
     * a rolled 1--3 is the roster pass's decision, and the kernel does not pre-empt it. So this
     * guards the reachable surface rather than the model.
     *
     * <p>It is NOT a truncation. See {@link #overflow}.
     *
     * <p><b>2026-12-19: THREE candidates a column</b> (Ben: <i>"Moving the maxium enchants per column from 4 to 3"</i>).
     * {@code CANDIDATES} now READS {@code EnchantRoll.MAX_CANDIDATES} rather than repeating it: nothing argued for two
     * numbers, and the codec now caps every stored slot at the roll's bound, so the table and the read share one.
     */
    public static final int SLOTS = 4;
    public static final int CANDIDATES = io.github.butterflysmp.rpg.core.enchant.EnchantRoll.MAX_CANDIDATES;

    /**
     * The first row of candidates, 0-BASED -- prose row 3. Row 0 carries the input, the bookshelf and the info item; row
     * 1 (prose row 2) carries the column headers ({@link #headerSlotFor}).
     *
     * <p><b>It was 1, then 2 when Ben ruled the block down one row, then 1 again on 2026-11-23</b> (four candidates a
     * column needed four rows), <b>and is 2 again on 2026-12-19</b>, Ben's: <i>"Shifting the enchants down one slot (rows
     * 3 4 and 5 slots 2 4 6 and 8)"</i>, three candidates on prose rows 3-5, the row above them the headers. The lowest
     * rank lands on indices 37-43, still clear of the chrome row (45-53).
     */
    private static final int FIRST_CANDIDATE_ROW = 2;
    /**
     * The leftmost enchant-slot column, 0-BASED -- prose column 2, index 0's (the weapon slot since the re-cut of
     * 2026-11-23, Ben's "Unique Enchants" since 2026-12-19; until this was corrected it said "the UNIQUE slot's", which
     * was index 0 only before the re-cut). The other slots then land on prose columns 4, 6 and 8. Was 3 (prose column 4)
     * until 2026-11-23.
     */
    private static final int FIRST_SLOT_COLUMN = 1;
    private static final int COLUMN_STRIDE = 2;

    /**
     * The chest index a candidate cell occupies (2026-12-19): slot 0 (the weapon slot, Ben's "Unique Enchants") ->
     * {19, 28, 37}, 1 -> {21, 30, 39}, 2 -> {23, 32, 41}, 3 -> {25, 34, 43}. (Until 2026-12-19 each column began a row
     * higher and ran four deep, and this javadoc called slot 0 "unique", which it had stopped being on 2026-11-23.)
     */
    public static int rawSlotFor(int slot, int candidate) {
        if (slot < 0 || slot >= SLOTS) {
            throw new IllegalArgumentException("slot " + slot + " is outside 0.." + (SLOTS - 1));
        }
        if (candidate < 0 || candidate >= CANDIDATES) {
            throw new IllegalArgumentException(
                    "candidate " + candidate + " is outside 0.." + (CANDIDATES - 1));
        }
        return (FIRST_CANDIDATE_ROW + candidate) * COLUMNS
                + (FIRST_SLOT_COLUMN + COLUMN_STRIDE * slot);
    }

    /**
     * The (slot, candidate) a chest index addresses, or empty for chrome, filler, and anything
     * outside the menu.
     *
     * <p>The exact inverse of {@link #rawSlotFor}, and the reason a click handler never has to
     * carry a slot->cell table of its own: the click arrives as an index and leaves as a cell.
     *
     * <h2>IT NEEDED NO EDIT WHEN THE LAYOUT MOVED, AND THAT IS A PROPERTY WORTH NAMING</h2>
     *
     * <b>Both directions are computed from the SAME THREE CONSTANTS</b> --
     * {@link #FIRST_CANDIDATE_ROW}, {@link #FIRST_SLOT_COLUMN} and {@link #COLUMN_STRIDE} -- so
     * re-ruling the grid moves the forward function and this one together, by construction. The
     * 2026-09-16 move (rows 2-4 to columns 4-6-8 in prose) changed two constants and neither
     * function body, and <b>the later drop of the whole block down one row changed exactly one
     * constant and neither function body</b> -- two independent re-rulings, no edit here for
     * either.
     *
     * <p><b>That is a claim about today's code, not a guarantee about tomorrow's</b>, which is why
     * {@code EnchantMenuLayoutTest} round-trips all TWELVE positions (nine until 2026-11-23, sixteen until 2026-12-19):
     * {@code rawSlotFor(cellAt(n)) == n}. A future change that touched one direction and not the
     * other would compile, would move the screen, and would be caught only there -- a click landing
     * on one cell and resolving to another is silent, and the player sees the wrong enchant
     * selected.
     */
    public static Optional<Cell> cellAt(int rawSlot) {
        if (rawSlot < 0 || rawSlot >= SIZE) return Optional.empty();
        int row = rawSlot / COLUMNS;
        int column = rawSlot % COLUMNS;

        int candidate = row - FIRST_CANDIDATE_ROW;
        if (candidate < 0 || candidate >= CANDIDATES) return Optional.empty();

        int offset = column - FIRST_SLOT_COLUMN;
        // The stride check is what keeps the gaps between columns as gaps. Without it, column 3
        // would round into slot 0 and the filler between two columns would become clickable.
        if (offset < 0 || offset % COLUMN_STRIDE != 0) return Optional.empty();
        int slot = offset / COLUMN_STRIDE;
        if (slot >= SLOTS) return Optional.empty();

        return Optional.of(new Cell(slot, candidate));
    }

    /** One candidate cell: which enchant slot, and which choice within it. */
    public record Cell(int slot, int candidate) {}

    /**
     * What this item carries that the table CANNOT SHOW, or empty when it all fits.
     *
     * <p><b>The table refuses an oversized item rather than rendering the first twelve cells and
     * saying nothing.</b> Truncating would be display-only -- the extra slots survive every
     * transition and keep working -- and that is exactly what makes it dangerous: an enchant that is
     * ACTIVE and INVISIBLE. It is the same defect {@code EnchantLore} refuses to create when it
     * renders an unknown id rather than hiding it, and the same rule as "a scan that discovers
     * nothing must say so": silently dropping what you found is worse than finding nothing.
     *
     * <p>Returns a sentence rather than a boolean because the refusal is shown to a player, and
     * "this weapon has 4 enchant slots" is actionable where "cannot open" is not.
     *
     * <p><b>THE CANDIDATE ARM IS NOW A GUARD NOTHING SHIPPED REACHES (2026-12-19).</b> {@code EnchantCodec.decode} caps
     * every stored slot at {@code EnchantRoll.MAX_CANDIDATES}, which IS {@link #CANDIDATES}, so no state read off an item
     * can trip it. It is kept, and {@code EnchantMenuLayoutTest} exercises it by building a state directly; only that test
     * reaches it. The slot arm is still reachable (the codec does not cap the slot count).
     */
    public static Optional<String> overflow(EnchantState state) {
        if (state.slots().size() > SLOTS) {
            return Optional.of("this weapon has " + state.slots().size()
                    + " enchant slots and the table shows " + SLOTS);
        }
        for (int slot = 0; slot < state.slots().size(); slot++) {
            EnchantSlot candidates = state.slots().get(slot);
            if (candidates.candidates().size() > CANDIDATES) {
                return Optional.of("enchant slot " + (slot + 1) + " offers "
                        + candidates.candidates().size() + " candidates and the table shows "
                        + CANDIDATES);
            }
        }
        return Optional.empty();
    }
}
