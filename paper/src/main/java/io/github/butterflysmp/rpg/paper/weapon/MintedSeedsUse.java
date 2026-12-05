package io.github.butterflysmp.rpg.paper.weapon;

import java.util.Set;

/**
 * G1 (the seat's brief of 2026-12-01, the Mini Golem Seeds): A MINTED PUMPKIN SEED DOES NOTHING A PUMPKIN SEED DOES; a
 * plain one is untouched. The decisions, pure; {@code RpgListeners} asks them, shaped as {@link MintedMushroomUse}. Every
 * use READ in the pinned server jar ({@code run/versions/26.1.2/paper-26.1.2.jar}, = {@code paper.version}
 * {@code 26.1.2.build.74-stable}), by searching every class's constant pool for {@code PUMPKIN_SEEDS} and every data file
 * for {@code "minecraft:pumpkin_seeds"}:
 *
 * <table>
 *   <tr><th>what it does</th><th>where (READ)</th><th>blocked by</th></tr>
 *   <tr><td>plants a pumpkin stem (on farmland)</td><td>{@code Items} registers it with
 *       {@code createBlockItemWithCustomItemName(Blocks.PUMPKIN_STEM)}: a block item</td>
 *       <td>main hand: {@code onRightClick} cancels the whole interaction for a weapon that binds right_click; either
 *       hand: {@code onWeaponPlace} cancels {@code BlockPlaceEvent} for any minted weapon; and
 *       {@code setUseItemInHand(DENY)} here ({@link #isMintedSeeds}), for the off hand</td></tr>
 *   <tr><td>composts (a player's click)</td><td>{@code ComposterBlock} names it ({@code bootStrap}); on 26.3
 *       {@code Items} registers it {@code compostable(COMPOSTABLE_LOW)} and the composter reads the item's component</td>
 *       <td>{@code setUseInteractedBlock(DENY)} on {@code composter}: {@link #denyBlock}</td></tr>
 *   <tr><td>composts (a hopper)</td><td>{@code ComposterBlock$InputContainer}, firing {@code CompostItemEvent}, not
 *       cancellable</td><td>{@code InventoryMoveItemEvent} into a composter, cancelled ({@link #refuseMoveInto}); that it
 *       fires on this path is INFERRED, as the mushroom's</td></tr>
 *   <tr><td>a chicken eats it (breeds), consumed</td><td>tag {@code chicken_food}, read by {@code Chicken}</td>
 *       <td>already: {@code onMintedItemEntityInteract} cancels any right click on an entity with a minted SUMMONER
 *       weapon in the hand that clicked ({@code MintedBoneUse.refuseEntityUse}'s second clause)</td></tr>
 *   <tr><td>tames a parrot, consumed</td><td>tag {@code parrot_food}, read by {@code Parrot}</td>
 *       <td>already: the same entity guard</td></tr>
 * </table>
 *
 * <p>Not uses (READ): its only recipe PRODUCES it (from a pumpkin); the wandering trader only SELLS it
 * ({@code VillagerTrades}); {@code DispenseItemBehavior} names no {@code PUMPKIN_SEEDS} (a dispenser drops it whole); no
 * other tag holds it, and no tag holds {@code chicken_food} or {@code parrot_food}. The rest of the classes that name it
 * are data generators and {@code CreativeModeTabs}. A chicken or a parrot is TEMPTED by one held: cosmetic, not blocked
 * (CC'S CALL, as the bone's beg and the mushroom's tempt).
 */
public final class MintedSeedsUse {

    private MintedSeedsUse() {}

    static final String SEEDS = "pumpkin_seeds";
    static final Set<String> SEEDS_BLOCKS = Set.of("composter");

    /** A minted weapon whose material is a pumpkin seed: the Mini Golem Seeds today, any such weapon tomorrow. */
    public static boolean isMintedSeeds(boolean minted, String materialKey) {
        return minted && SEEDS.equals(materialKey);
    }

    /** The clicked blocks whose own use takes a pumpkin seed: the click is denied there, so it is not composted. */
    public static boolean denyBlock(String blockKey) {
        return SEEDS_BLOCKS.contains(blockKey);
    }

    /** A minted pumpkin seed moving into a composter (a hopper's insert) is refused. */
    public static boolean refuseMoveInto(boolean mintedSeeds, String destinationBlockKey) {
        return mintedSeeds && "composter".equals(destinationBlockKey);
    }
}
