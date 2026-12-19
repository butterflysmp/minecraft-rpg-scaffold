package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.enchant.Unbreaking;

import java.util.function.DoubleSupplier;

/**
 * OUR TOOLS NEVER BREAK (Ben's bug, 2026-12-18: "Bug, tools can fully break, tested on Iron Pickaxe"), decided purely.
 * A weapon, a shield and an armour piece already floor at {@code max - 1} and go inert; a tool wore by vanilla's own
 * item damage with no floor, so vanilla destroyed it at {@code max}. This is the tool's half of the same promise.
 *
 * <ul>
 *   <li><b>VANILLA STILL WEARS IT.</b> The amount is vanilla's own ({@code PlayerItemDamageEvent.getDamage()}), so a tool
 *       that is not near its floor wears exactly as before. Only the part of a wear that would pass {@code max - 1} is cut,
 *       through {@link Durability#wear}: the floor lives there and nowhere else.</li>
 *   <li><b>AT THE FLOOR IT TAKES NO MORE WEAR</b>, and it is {@link Durability#isBroken}: present, repairable, inert.</li>
 *   <li><b>A BROKEN TOOL IS REFUSED</b> its uses ({@link #refusesUse}), as a broken weapon is, or the floor would make it
 *       an unbreakable tool. SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN: what a broken tool may still do.</li>
 *   <li><b>A VANILLA TOOL THAT IS NOT OURS</b> (no {@code tool_id}) is left to vanilla and breaks as vanilla does.</li>
 * </ul>
 */
public final class ToolWear {

    private ToolWear() {}

    /**
     * The wear vanilla may land on this tool, for the {@code amount} vanilla proposes.
     *
     * <p>Not ours, not a wear ({@code amount <= 0}), or no durability: {@code amount}, untouched. Otherwise the amount
     * that takes it to {@link Durability#wear}'s result, which is {@code amount} itself unless that would pass
     * {@code max - 1}; 0 at the floor. Worked, max 250: {@code (100, 2) -> 2}; {@code (248, 2) -> 1}; {@code (249, 1) -> 0}.
     */
    public static int landed(boolean ours, int currentDamage, int amount, int maxDurability) {
        if (!ours) return amount;
        if (amount <= 0 || !Durability.isDurable(maxDurability)) return amount;
        return Math.max(0, Durability.wear(currentDamage, amount, maxDurability) - currentDamage);
    }

    /**
     * THE WEAR THAT LANDS ON A TOOL, OUR UNBREAKING INCLUDED (amendment 1, T1, 2026-12-18). Each point of vanilla's
     * {@code amount} is consumed or spared by {@link Unbreaking#consumes} at the tool's {@code unbreakingLevel}, ONE roll per
     * point, the weapon's and the shield's function and curve; THEN {@link #landed} floors what is left. Before the floor, so
     * a spared point is never spent against the floor's cut.
     *
     * <p>Level 0 (or less) draws no roll and is {@link #landed} exactly: today's amounts. A tool that is not ours, a
     * non-wear and a material with no durability are passed through as {@link #landed} passes them, unrolled.
     *
     * @param rolls uniform draws in [0, 1), one asked per point
     */
    public static int wearToLand(boolean ours, int currentDamage, int amount, int maxDurability,
                                 int unbreakingLevel, DoubleSupplier rolls) {
        if (!ours || amount <= 0 || !Durability.isDurable(maxDurability) || unbreakingLevel <= 0) {
            return landed(ours, currentDamage, amount, maxDurability);
        }
        // Rolling stops once the consumed points fill the room left above the floor: any more would be cut by it anyway, so
        // the answer is the same and an absurd amount from another plugin cannot spin here.
        long room = Math.max(0L, (long) maxDurability - Durability.MIN_USES - currentDamage);
        int consumed = 0;
        for (int point = 0; point < amount && consumed < room; point++) {
            if (Unbreaking.consumes(unbreakingLevel, rolls.getAsDouble())) consumed++;
        }
        return landed(true, currentDamage, consumed, maxDurability);
    }

    /** What to do with vanilla's wear event: let it land as it is, set its amount, or cancel it. */
    public enum Action { LEAVE, SET, CANCEL }

    /**
     * THE WHOLE DECISION FOR ONE WEAR EVENT (amendment 2, N1, 2026-12-18). A {@code record} is a small immutable data class:
     * Java writes its constructor, its getters ({@code action()}, {@code amount()}, {@code tellPlayer()}) and its
     * {@code equals} from the line below.
     *
     * @param amount the amount to set; meaningful only for {@link Action#SET}, 0 otherwise
     * @param tellPlayer play the broken notice: this wear is the one that crosses into broken
     */
    public record Decision(Action action, int amount, boolean tellPlayer) {}

    /**
     * Decide one vanilla wear on a tool: {@link #wearToLand} gives what lands, and THE NOTICE FOLLOWS THE WEAR THAT CROSSES,
     * whatever happened to the amount (passed whole, cut by the floor, or reduced by Unbreaking). Never when nothing lands,
     * never for a tool that is not ours, never once already broken. Paper only carries the answer out
     * ({@code ToolDurability.floorVanillaWear}), and does not notify when there is no player to tell.
     */
    public static Decision decide(boolean ours, int currentDamage, int amount, int maxDurability,
                                  int unbreakingLevel, DoubleSupplier rolls) {
        int landed = wearToLand(ours, currentDamage, amount, maxDurability, unbreakingLevel, rolls);
        boolean tellPlayer = ours && landed > 0 && crossesIntoBroken(currentDamage, landed, maxDurability);
        if (landed == amount) return new Decision(Action.LEAVE, 0, tellPlayer);
        if (landed == 0) return new Decision(Action.CANCEL, 0, false);
        return new Decision(Action.SET, landed, tellPlayer);
    }

    /**
     * VANILLA'S WEAR ON A WEAPON OF OURS (the seat's G2, 2026-12-19; Ben: "We need to do a Durability Balance across all
     * items", after his "tools can fully break"): {@link #decide} with the weapon counted as OURS, so vanilla's wear on a
     * minted sword or spear (a landed hit's 1, a broken block's 2, READ on the 26.3 server jar) stops one use short of the
     * maximum, as a tool's does, and the item is kept, broken. Below the floor vanilla's amount lands whole and untouched.
     *
     * <p><b>OUR UNBREAKING IS NOT ROLLED HERE: SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN.</b> A tool's vanilla wear is thinned
     * by our Unbreaking point by point; whether a weapon's should be is a number a player can feel, and Ben has not said. So
     * vanilla's wear on a weapon lands whole, as it did before this, only floored. The weapon's own wear (ours, one a use) is
     * Unbreaking-rolled as it always was ({@code WeaponDurability.applyWearOnUse}).
     */
    public static Decision decideWeapon(int currentDamage, int amount, int maxDurability) {
        return decide(true, currentDamage, amount, maxDurability, WEAPON_VANILLA_WEAR_UNBREAKING, NO_ROLL);
    }

    /** The Unbreaking level a weapon's VANILLA wear is rolled at: none (SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN). */
    static final int WEAPON_VANILLA_WEAR_UNBREAKING = 0;

    /** A weapon's decision asks for no roll; one asked is a defect, named. */
    private static final DoubleSupplier NO_ROLL = () -> {
        throw new IllegalStateException("a weapon's vanilla wear rolls no Unbreaking (SEAT PLACEHOLDER 2026-12-19)");
    };

    /** Did this landed wear take the tool from usable to broken? The one wear the broken notice is played for. */
    public static boolean crossesIntoBroken(int currentDamage, int landed, int maxDurability) {
        return !Durability.isBroken(currentDamage, maxDurability)
                && Durability.isBroken(currentDamage + landed, maxDurability);
    }

    /**
     * Is this use refused: a tool of ours, broken, in the hand of a player who is not in creative? Creative is never
     * refused (SEAT PLACEHOLDER 2026-12-18): vanilla wears nothing in creative, so the floor cannot be farmed there, and an
     * operator building with a floored tool is not stopped.
     */
    public static boolean refusesUse(boolean ours, boolean creative, int currentDamage, int maxDurability) {
        return ours && !creative && Durability.isBroken(currentDamage, maxDurability);
    }
}
