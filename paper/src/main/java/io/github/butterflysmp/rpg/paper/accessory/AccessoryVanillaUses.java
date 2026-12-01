package io.github.butterflysmp.rpg.paper.accessory;

/**
 * H12 (the seat, 2026-11-26): WHAT A BOOK DOES IN VANILLA, AND WHAT STOPS IT FOR A MINTED ACCESSORY. The Healing Tome is
 * the first accessory minted on a material vanilla uses (a {@code book}); the other five materials were chosen inert, so
 * the gear guards were never asked whether they cover accessories. Each row below was READ, and each is closed for OUR
 * item only: a plain book is untouched, because every guard keys on {@code accessory_id}, never on the material.
 *
 * <table>
 *   <caption>A book's vanilla uses on 26.1.2 (READ: the server jar's data and classes)</caption>
 *   <tr><th>use</th><th>READ</th><th>what stops it for a minted accessory</th></tr>
 *   <tr><td>a villager buys it</td><td>{@code villager_trade/librarian/2/book_emerald.json} wants {@code minecraft:book};
 *       four more librarian trades take one as a second cost</td><td>{@link #refusesTrade}, at
 *       {@code PlayerPurchaseEvent} (fired in {@code MerchantResultSlot.onTake} BEFORE {@code MerchantOffer.take}; a
 *       cancel zeroes the result and returns, so the cost slots are never taken)</td></tr>
 *   <tr><td>a chiseled bookshelf takes it</td><td>{@code tags/item/bookshelf_books.json} lists {@code minecraft:book}</td>
 *       <td>{@link #refusesShelf}: a player's click, and a hopper's move into one</td></tr>
 *   <tr><td>a lectern</td><td>{@code tags/item/lectern_books.json}: written and writable books only</td><td>nothing to
 *       stop: a plain book is not accepted</td></tr>
 *   <tr><td>crafting (book and quill, bookshelf, enchanting table)</td><td>{@code recipe/writable_book.json},
 *       {@code bookshelf.json}, {@code enchanting_table.json}</td><td>already: {@code CraftMatrixScreen.isGear} knows
 *       {@code accessory_id}, and every crafting surface refuses CONTAINS_GEAR (the 2x2, the table, the crafter)</td></tr>
 *   <tr><td>the enchanting table, anvil, grindstone</td><td>all three blocks are hijacked into our menus
 *       ({@code RpgListeners.hijackedBlocks})</td><td>already: each refuses an accessory with the A4 words
 *       ({@code AccessoryRefusals})</td></tr>
 * </table>
 *
 * <h2>N2 (the seat, 2026-11-30): WHAT LAPIS LAZULI DOES IN VANILLA, AND WHAT STOPS IT FOR THE MANA NECKLACE</h2>
 *
 * <table>
 *   <caption>Lapis lazuli's vanilla uses on 26.1.2 build 74 (READ: every server class naming {@code LAPIS_LAZULI}, by
 *   javap, and every data file naming {@code lapis_lazuli})</caption>
 *   <tr><th>use</th><th>READ</th><th>what stops it for a minted accessory</th></tr>
 *   <tr><td>the vanilla enchanting table's fuel</td><td>{@code EnchantmentMenu$3.mayPlace}: {@code is(Items.LAPIS_LAZULI)},
 *       and {@code EnchantmentMenu} reads the fuel the same way</td><td>already: the ENCHANTING_TABLE block is hijacked
 *       ({@code RpgListeners.hijackedBlocks}), so the vanilla menu never opens, and no code of ours opens one; our
 *       {@code EnchantMenu} has ONE input ({@code INPUT_SLOT}) and no fuel slot, and takes the necklace as the item being
 *       enchanted (E4)</td></tr>
 *   <tr><td>crafting: blue dye (shapeless), lapis block (3x3)</td><td>{@code recipe/blue_dye.json},
 *       {@code recipe/lapis_block.json}</td><td>already: {@code CraftMatrixScreen.isGear} knows {@code accessory_id}, and
 *       every crafting surface refuses CONTAINS_GEAR (the 2x2, the table, the crafter)</td></tr>
 *   <tr><td>smithing: an armor trim's material</td><td>{@code tags/item/trim_materials.json} lists
 *       {@code minecraft:lapis_lazuli}; the ten {@code *_smithing_trim} recipes take that tag as their addition</td>
 *       <td>{@link #refusesSmithing}, at {@code PrepareSmithingEvent} ({@code RpgListeners.onAccessorySmithing}): the result
 *       is emptied, so nothing can be taken and no input is spent. NEW for the necklace: the smithing listener before it
 *       acted only on a minted WEAPON base, so a trim of plain armor would have taken the necklace</td></tr>
 *   <tr><td>a villager</td><td>{@code villager_trade/cleric/2/emerald_lapis_lazuli.json} WANTS an emerald and GIVES lapis;
 *       no trade wants lapis</td><td>nothing to stop; {@link #refusesTrade} would refuse one anyway</td></tr>
 *   <tr><td>dyes, loom, collars, brewing, composting, beacon, furnace fuel</td><td>no {@code lapis_lazuli} in any tag or
 *       in any other runtime class</td><td>nothing to stop</td></tr>
 * </table>
 *
 * <p>Pure, so each rule is a unit row ({@code AccessoryVanillaUsesTest}); the listeners in {@code RpgListeners}
 * ({@code onAccessoryTrade}, {@code onAccessoryShelved}, {@code onAccessoryHoppered}, {@code onAccessorySmithing}) read the
 * items and ask here.
 */
public final class AccessoryVanillaUses {

    private AccessoryVanillaUses() {}

    /** A trade is refused when either cost slot holds one of our accessories. */
    public static boolean refusesTrade(boolean firstCostIsAccessory, boolean secondCostIsAccessory) {
        return firstCostIsAccessory || secondCostIsAccessory;
    }

    /** Putting an item into a chiseled bookshelf is refused when the item is one of our accessories. */
    public static boolean refusesShelf(boolean intoChiseledBookshelf, boolean itemIsAccessory) {
        return intoChiseledBookshelf && itemIsAccessory;
    }

    /** N2: a smithing result is emptied when ANY of its three inputs (template, base, addition) is one of our accessories. */
    public static boolean refusesSmithing(boolean templateIsAccessory, boolean baseIsAccessory, boolean additionIsAccessory) {
        return templateIsAccessory || baseIsAccessory || additionIsAccessory;
    }

    /**
     * G5, EXTENDED (the seat, 2026-11-30): NO MOB PICKS UP AN ACCESSORY. Any entity but a player is refused any accessory
     * of ours ({@code EntityPickupItemEvent}, raised before the item is taken: READ, {@code PiglinAi.pickUpItem} and every
     * {@code Mob.pickUpItem}). It covers a piglin admiring a dropped Clump (raw gold is {@code piglin_loved}) and a zombie
     * taking a necklace. A player still picks one up.
     */
    public static boolean refusesPickup(boolean pickerIsPlayer, boolean itemIsAccessory) {
        return !pickerIsPlayer && itemIsAccessory;
    }

    /**
     * G5: no furnace, smoker or blast furnace takes an accessory as its INPUT (raw gold smelts and blasts into a gold
     * ingot). READ, {@code AbstractFurnaceBlockEntity}: a cancelled {@code FurnaceBurnEvent} skips lighting and fuel, and
     * a cancelled {@code FurnaceSmeltEvent} returns before the input is taken or the result made; both are refused, so a
     * furnace that is already lit cooks nothing either. A plain raw gold still smelts.
     */
    public static boolean refusesFurnace(boolean inputIsAccessory) {
        return inputIsAccessory;
    }
}
