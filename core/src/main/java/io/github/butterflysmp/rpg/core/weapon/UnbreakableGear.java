package io.github.butterflysmp.rpg.core.weapon;

/**
 * WHICH GEAR NEVER WEARS (update 6, Ben, 2026-12-20, verbatim: "Make every weapon and armor item that uses durability
 * unbreakable. This does not include tools and the elytra"; asked whether shields do too, he chose "Yes, unbreakable
 * (Recommended)").
 *
 * <p>Unbreakable gear has NO durability: the mint writes it no maximum and no damage ({@code GearItems.applyDurability}),
 * nothing of ours wears it, the Unbreaking enchant is never offered on it ({@code EnchantRollItems.has}), and gear a player
 * already holds is brought to the same state once by step 2 of the conversion ladder ({@code EnchantConversion}).
 *
 * <ul>
 *   <li><b>Unbreakable:</b> every weapon (melee, ranger, mage, summoner), every shield, and every armour piece worn by
 *       hits ({@link ArmorDefinition.Wear#HIT}).</li>
 *   <li><b>Not:</b> tools, the elytra (the one {@link ArmorDefinition.Wear#GLIDE} piece), and accessories, which never
 *       had durability.</li>
 * </ul>
 *
 * <p>Pure, so the rule is unit-tested; paper asks it with {@code GearItems.gearClassOf} and the piece's wear.
 */
public final class UnbreakableGear {

    private UnbreakableGear() {}

    /**
     * Is gear of this class unbreakable? {@code wear} is read only for ARMOR (null there is the armour's own hit wear,
     * as {@link ArmorDefinition} defaults it); pass null for any other class.
     */
    public static boolean of(GearClass gearClass, ArmorDefinition.Wear wear) {
        if (gearClass == null) return false;
        // An exhaustive switch over the enum: a new GearClass stops compiling here until someone decides it.
        return switch (gearClass) {
            case MELEE, RANGER, MAGE, SUMMONER, SHIELD -> true;
            case ARMOR -> wear != ArmorDefinition.Wear.GLIDE;
            case TOOL, ACCESSORY -> false;
        };
    }

    /**
     * Does the mint mark this gear with the NORMAL GAME's unbreakable flag? Only unbreakable gear whose base material has
     * a maximum durability of its own ({@code materialMaximum} above 0), because only that material would otherwise wear.
     * READ, javap on the 26.3 server jar: {@code ItemStack.isDamageableItem} is {@code has(MAX_DAMAGE) && !has(UNBREAKABLE)
     * && has(DAMAGE)}; {@code hurtAndBreak}'s {@code processDurabilityChange} returns 0 for an item that is not damageable,
     * and {@code Item.isBarVisible} is {@code isDamaged}, false for one. The material's own maximum is a default component
     * the item meta cannot remove ({@code CraftMetaItem.setMaxDamage(null)} only drops the item's OWN value), so the flag
     * is the one thing that stops it. A stick, a blaze rod or a bone has no maximum and needs none.
     */
    public static boolean flagged(GearClass gearClass, ArmorDefinition.Wear wear, int materialMaximum) {
        return of(gearClass, wear) && Durability.isDurable(materialMaximum);
    }
}
