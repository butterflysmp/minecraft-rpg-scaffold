package io.github.butterflysmp.rpg.core.weapon;

/**
 * The durability arithmetic for a weapon that MUST NEVER BREAK.
 *
 * An RPG weapon is earned, so losing one to a durability bar feels cheap. Instead of shattering at
 * 0, a weapon floors at {@link #MIN_USES} and goes inert until it is repaired -- so the item always
 * survives, and "broken" is a state the gate reads rather than an item that is gone.
 *
 * This rides VANILLA durability rather than adding a stat: {@code maxDurability} is the material's
 * own maximum (iron_sword 250, bow 384), and the damage value is the one the item already carries.
 * (2026-12-19, Ben: "We need to do a Durability Balance across all items": every durable item we mint now carries
 * its RARITY's maximum as its own, from {@code content/durability.yml} ({@link DurabilityTable}); the arithmetic here
 * is unchanged and takes whichever maximum the item has.)
 * Paper owns that I/O; this owns the decisions, which is the half worth testing. Same split as
 * {@link RefreshVerdict} and {@link ClassDamageModifiers}: an {@code ItemStack} cannot be built
 * without a running server, so anything expressed as arithmetic here is anything that does not have
 * to wait for a boot to be checked.
 *
 * <p><b>A non-damageable material ({@code maxDurability <= 0}) is handled HERE, in every entry
 * point, not by convention at each call site.</b> {@code ember_staff} (deleted 2026-11) (blaze_rod) and the Flint
 * Staff (a stick) have no vanilla durability, and they are exactly the
 * weapons that should not have any -- so the exemption is free, and making it structural is what
 * stops a future caller forgetting it. Without the guard {@code maxDurability - MIN_USES} is
 * {@code -1}, and a staff would both read as broken and be written a negative damage value.
 */
public final class Durability {

    private Durability() {}

    /**
     * The uses a weapon always keeps. Durability floors here instead of reaching the maximum, and
     * reaching the maximum is precisely what destroys a vanilla item -- so this constant IS the
     * no-break promise. At the floor the weapon is {@link #isBroken}: present, repairable, inert.
     */
    public static final int MIN_USES = 1;

    /**
     * The damage value actually safe to write, for a proposed one.
     *
     * Two guards, each load-bearing:
     *
     *  - the upper clamp to {@code maxDurability - MIN_USES} is the never-destroys floor. Writing
     *    {@code maxDurability} itself is a BROKEN item in the vanilla sense -- gone, not inert.
     *  - the lower clamp to 0 stops a negative damage value, which is not "extra durability" but a
     *    malformed item.
     *
     * Also the clamp {@code GearItems.carryWear} applied across a re-mint until 2026-12-19: copying a raw damage
     * value onto a lower-maximum material (iron 250 to gold 32) would otherwise land past the new
     * maximum, and a display refresh would destroy the weapon it was refreshing. Since then the carry is
     * {@link #rescale} (Ben, 2026-12-19: "Keep the same share of the bar"), which still calls this when the two
     * maxima are equal.
     *
     * Worked: {@code (9999, 250) -> 249}; {@code (0, 250) -> 0}; {@code (-5, 250) -> 0};
     * {@code (50, 32) -> 31} (the re-mint case); {@code (50, 0) -> 0} (not damageable).
     */
    public static int clamp(int proposedDamage, int maxDurability) {
        if (maxDurability <= 0) return 0;
        return Math.min(Math.max(proposedDamage, 0), maxDurability - MIN_USES);
    }

    /**
     * Is this weapon spent -- at the floor, with its last use gone?
     *
     * {@code >=} rather than {@code >} deliberately: the floor is the broken state, not the last
     * usable point. Off by one here and a weapon at 0 uses still swings.
     *
     * A non-damageable material is NEVER broken, whatever damage value it somehow carries. That is
     * the staff-and-stone exemption, and it is why this cannot be written as a bare comparison.
     */
    public static boolean isBroken(int currentDamage, int maxDurability) {
        if (maxDurability <= 0) return false;
        return currentDamage >= maxDurability - MIN_USES;
    }

    /**
     * Does a material with this maximum have durability at all? THE FACT {@code EnchantRoll.Has.durability} carries (Ben,
     * 2026-12-11: "Unbreaking shouldn't be available on magic weapons as they don't have durability"; the seat's U1: true
     * exactly when the material's maximum durability is above 0). The same line every guard in this class draws, named,
     * so the roll and the wear cannot disagree about which items have durability.
     *
     * <p>Paper feeds it {@code Material.getMaxDurability()} of the item being rolled ({@code EnchantRollItems.durable}).
     */
    public static boolean isDurable(int maxDurability) {
        return maxDurability > 0;
    }

    /**
     * Wear a weapon by {@code amount}, floored so it can never be destroyed.
     *
     * Delegates its clamping -- and therefore its non-damageable guard -- to {@link #clamp}, so the
     * floor lives in exactly one place.
     *
     * The widening to {@code long} before clamping is not decoration. {@code currentDamage + amount}
     * in {@code int} overflows to a NEGATIVE for a large enough amount, which clamps to 0 -- so a
     * huge wear would silently become a FULL REPAIR. A debuff looping around into the strongest
     * possible buff is the same failure {@code AttackSpeed.MIN_SPEED} exists to prevent.
     *
     * Worked: {@code (240, 100, 250) -> 249}; {@code (0, 10, 250) -> 10};
     * {@code (200, Integer.MAX_VALUE, 250) -> 249} (no wraparound); {@code (5, 10, 0) -> 0}.
     */
    public static int wear(int currentDamage, int amount, int maxDurability) {
        long proposed = (long) currentDamage + (long) amount;
        return clamp((int) Math.max(Integer.MIN_VALUE, Math.min(proposed, Integer.MAX_VALUE)),
                maxDurability);
    }

    /**
     * THE SAME SHARE OF THE BAR, ACROSS A CHANGE OF MAXIMUM (Ben, 2026-12-19, asked what happens to the wear on gear players
     * already hold when its maximum changes: "Keep the same share of the bar"). The damage an item worn to
     * {@code oldDamage} of {@code oldMax} carries onto a fresh item whose maximum is {@code newMax}.
     * {@code GearItems.carryWear} calls it at every re-mint.
     *
     * <p>Whole numbers only: the product is taken in {@code long} (a {@code long} is a 64-bit whole number, so
     * {@code oldDamage * newMax} cannot overflow), and no {@code double} is involved, so no rounding error can land in one
     * cell of the grid. In order:
     * <ol>
     *   <li>{@code newMax <= 0}: 0, the fresh item has no durability. {@code oldMax <= 0}: 0, the old item had none (a stick
     *       slingshot minted before its durability existed), so it arrives unworn.</li>
     *   <li>{@code oldMax == newMax}: {@link #clamp}, the identity on every legal damage. This is the case that runs at
     *       every join once an item carries its rarity's maximum.</li>
     *   <li>{@code oldDamage <= 0}: 0.</li>
     *   <li>The old item was {@link #isBroken}: {@code newMax - MIN_USES}. Broken stays broken; a change of maximum repairs
     *       nothing.</li>
     *   <li>Otherwise {@code oldDamage * newMax / oldMax} rounded half up, never more than {@code newMax - MIN_USES - 1}, so
     *       an item that was not broken never arrives broken. (Nor below 0, which only a {@code newMax} under 2 could ask
     *       for; the content table refuses any maximum under 3, {@code DurabilityTable.MIN_MAXIMUM}.)</li>
     * </ol>
     *
     * Worked (executed in {@code DurabilityRescaleTest}): {@code (1000, 1561, 988) -> 633}; {@code (125, 250, 596) -> 298};
     * {@code (383, 384, 596) -> 595} (broken stays broken); {@code (382, 384, 596) -> 593}.
     */
    public static int rescale(int oldDamage, int oldMax, int newMax) {
        if (newMax <= 0) return 0;
        if (oldMax <= 0) return 0;
        if (oldMax == newMax) return clamp(oldDamage, newMax);
        if (oldDamage <= 0) return 0;
        if (isBroken(oldDamage, oldMax)) return newMax - MIN_USES;
        // Half up: floor((2 * damage * newMax + oldMax) / (2 * oldMax)), all in long.
        long scaled = (2L * oldDamage * newMax + oldMax) / (2L * oldMax);
        long notBroken = Math.max(0L, (long) newMax - MIN_USES - 1);
        return (int) Math.min(scaled, notBroken);
    }

    /**
     * Repair a weapon by {@code amount}. Floors at 0, which is a fully repaired item; an amount at
     * or beyond the current damage is a full repair rather than a negative.
     *
     * Takes no {@code maxDurability}: repairing only ever moves damage DOWN, so no maximum can be
     * exceeded and the non-damageable case needs no guard -- 0 repairs to 0.
     *
     * Worked: {@code (100, 40) -> 60}; {@code (10, 999) -> 0}; {@code (0, 5) -> 0}.
     */
    public static int repair(int currentDamage, int amount) {
        return Math.max(currentDamage - amount, 0);
    }
}
