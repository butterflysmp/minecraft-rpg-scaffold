package io.github.butterflysmp.rpg.paper.keyitem;

/**
 * E4 (the seat's Eye brief, 2026-12-21): THE NORMAL GAME NEVER USES ONE OF OUR KEY ITEMS, and a plain Eye of Ender is
 * untouched. The decisions, pure; {@code RpgListeners} and {@code CraftMatrixScreen} ask them.
 *
 * <p>Every use READ in the pinned server jar ({@code run/versions/26.3/paper-26.3.jar}), by searching every class under
 * {@code net/minecraft} for the field name {@code ENDER_EYE} and every data file for {@code ender_eye}. The classes that
 * name it: {@code EnderEyeItem}, {@code EyeOfEnder} (the thrown entity's default item), {@code Items},
 * {@code CreativeModeTabs}, {@code ItemIds}, {@code SoundEvents}, {@code CriteriaTriggers} and the data generators. No
 * block class, no dispenser behaviour, no brewing, no composter, no fuel, no trade, no tag names it.
 *
 * <table>
 *   <tr><th>what it does</th><th>where (READ)</th><th>refused by</th></tr>
 *   <tr><td>THROWN into the air: an {@code EyeOfEnder} entity is made toward the nearest stronghold, the stack shrunk by
 *       one</td>
 *       <td>{@code EnderEyeItem.use}, reached through {@code ServerGamePacketListenerImpl.handleUseItem}, which fires
 *       {@code PlayerInteractEvent} first and returns when {@code useItemInHand()} is {@code DENY}</td>
 *       <td>{@link #refusesRightClick}: {@code RpgListeners.onKeyItemUse} cancels the event (both results DENY), in the
 *       hand that holds it</td></tr>
 *   <tr><td>SET in an End portal frame without an eye: the frame gains one, the stack shrinks, a full ring makes a
 *       portal</td>
 *       <td>{@code EnderEyeItem.useOn} (the ITEM's use: {@code EndPortalFrameBlock} declares no use method of its own),
 *       reached through {@code ServerPlayerGameMode.useItemOn}, which sets {@code interactResult} when
 *       {@code useItemInHand()} is {@code DENY} and then skips {@code ItemStack.useOn}</td>
 *       <td>the same cancel</td></tr>
 *   <tr><td>a crafting INGREDIENT: {@code recipe/ender_chest.json} (8 obsidian around it) and
 *       {@code recipe/end_crystal.json} (glass, a ghast tear)</td>
 *       <td>{@code data/minecraft/recipe}</td>
 *       <td>{@code CraftMatrixScreen.isOurs}, which every crafting screen of the house asks: {@code onPrepareCraft}
 *       (a crafting table, the player's own grid, the recipe book's fill), {@code onCrafterCraft} (the Crafter block),
 *       our own crafting menu and its preview, and the recipe book's ingredient walk ({@code neverAnIngredient})</td></tr>
 * </table>
 *
 * <p>({@code recipe/ender_eye.json} MAKES a plain Eye of Ender from a pearl and blaze powder; it takes none, and a plain
 * one it makes is untouched.)
 */
public final class KeyItemVanillaUses {

    private KeyItemVanillaUses() {}

    /**
     * Is a right click (in the air or on a block) with this item in the hand that clicked refused, the whole interaction
     * cancelled? Yes for a key item of ours, whatever its material; no for anything else, a plain Eye of Ender included.
     */
    public static boolean refusesRightClick(boolean rightClick, boolean keyItemInThatHand) {
        return rightClick && keyItemInThatHand;
    }
}
