package io.github.butterflysmp.rpg.paper.health;

import com.google.common.collect.Multimap;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefenseSource;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.paper.weapon.ArmorItems;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantValues;
import io.github.butterflysmp.rpg.paper.weapon.GearScoreItems;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;

import java.util.HashMap;
import java.util.Map;

/**
 * Reading a player's DEFENSE off the armor they are wearing, and -- separately -- the NATIVE ARMOR
 * that armor puts on the vanilla attribute.
 *
 * <h2>Two numbers, not one, and that separation is the whole point of this class</h2>
 *
 * They were one map until Armor Slice 2a. That was sound only while a piece's Defense equalled the
 * armor its material natively grants, which was true for exactly as long as nothing could add
 * Defense to a piece. The moment one can, the two diverge:
 *
 * <ul>
 *   <li><b>{@link Worn#defense()}</b> is what the STAT converges to -- what each slot contributes to
 *       mitigation. A Protection III chestplate contributes 8 + 9.
 *   <li><b>{@link Worn#nativeArmor()}</b> is what the vanilla {@code armor} attribute actually holds,
 *       which {@link ArmorBarOverride} has to cancel before refilling the bar from damage reduction.
 *       That same chestplate contributes 8, because an enchant of ours puts nothing on the attribute.
 * </ul>
 *
 * Feeding the first where the second belongs makes {@code Defense.barModifier} over-subtract by
 * exactly the enchant's contribution, and the attribute lands negative -- which Minecraft clamps to
 * zero. <b>The bar then reads EMPTY on the most-armored player in the game</b>, while the stat, the
 * mitigation and the tooltip all stay correct. Nothing throws and no test can see it; the boot gate's
 * armor-bar row is what witnesses it.
 *
 * <h2>ONE WALK, returned together</h2>
 *
 * {@link #scan} returns both from a single pass over the four slots rather than offering two methods.
 * Two methods would be two walks, and a player who swapped a piece between them would get a stat and
 * a bar computed from different equipment. Returning a record makes that desync unrepresentable.
 *
 * <p>It is also why the defense map keeps ONE ENTRY PER SLOT whose value is that piece's total,
 * rather than separate entries for the material and the enchant. {@code Stat.putModifier} is
 * put-or-REPLACE, so two sources keyed {@code "CHEST"} would silently mean the second wins; and
 * {@code ModifierReconciler.reconcile} removes every applied source absent from the map it is given,
 * so reconciling twice -- once per source -- would have the two calls annihilate each other. One
 * entry meaning "what this slot contributes to Defense" avoids both without inventing a compound key.
 *
 * <p><b>CORRECTED 2026-11-25 (the seat's A1): the DEFENSE no longer comes from vanilla.</b> Each slot's Defense is
 * the {@code defense:} authored in its content file ({@code ArmorDefenseSource}, one lookup by tag then material),
 * because Ben's ladder (5/8/7/4 and up) is no vanilla material's. What follows is kept as the account of the
 * NATIVE half, which still reads vanilla, for exactly the reasons given:
 *
 * <p>The armor values come from VANILLA ITSELF, via
 * {@link ItemType#getDefaultAttributeModifiers(EquipmentSlot)}, never from a hardcoded
 * {@code Material -> armor} table. A table would be the banned in-Java-content pattern, it would
 * silently omit every armor item added by a future Minecraft drop, and it would be a second place for
 * the truth about diamond to live.
 *
 * <p>Keyed by EQUIPMENT SLOT, like {@link HealthModifierItems} and the weapon scanners, so a piece
 * that leaves by any route -- swap, drop, break, death, {@code /clear} -- is simply absent from the
 * map on the next scan and the reconciler drops its source. No departure event to miss.
 *
 * <p>No unit test, for the same reason its siblings have none: every method needs a live Bukkit
 * {@code Player} and an {@code ItemType} registry, neither of which a unit test can construct. The
 * decisions worth testing were pushed into {@code core} -- the curve into
 * {@link io.github.butterflysmp.rpg.core.combat.Defense}, the diff into {@code ModifierReconciler}.
 */
public final class DefenseModifierItems {

    private DefenseModifierItems() {}

    /**
     * What a player's worn armor is contributing right now, read once.
     *
     * @param defense     slot -> the Defense that slot contributes, in armor points. The reconciler's
     *                    desired set. A slot contributing nothing has NO ENTRY rather than a zero --
     *                    absent, not zeroed, so the removal branch does the cleanup.
     * @param nativeArmor the sum the vanilla {@code armor} attribute actually holds, which is what
     *                    {@link ArmorBarOverride} must cancel. <b>Never pass {@code defense}'s sum
     *                    here.</b>
     */
    public record Worn(Map<String, Double> defense, double nativeArmor) {}

    /**
     * The four slots that can carry armor.
     *
     * Named explicitly rather than walking {@code EquipmentSlot.values()}, which also yields
     * {@code HAND}, {@code OFF_HAND}, {@code BODY} and {@code SADDLE}. A held helmet would contribute
     * nothing anyway -- its modifier is scoped to the HEAD slot group -- but naming the four states
     * the intent, and cannot start reading a horse's barding the next time the enum grows.
     */
    static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    /**
     * Read both numbers off the player's worn armor in one pass.
     *
     * <p>They DIVERGE as of Armor Slice 2a: Protection adds to the first and not the second, because
     * an enchant of ours writes nothing onto the vanilla armor attribute. A Protection III diamond
     * chestplate contributes 17 to the stat and 8 to the native sum.
     */
    public static Worn scan(Player player, Keys keys, EnchantRegistry enchants, ArmorRegistry armor) {
        Map<String, Double> defense = new HashMap<>();
        double nativeArmor = 0.0;

        EntityEquipment equipment = player.getEquipment();
        if (equipment == null) return new Worn(defense, nativeArmor);

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack piece = equipment.getItem(slot);

            // The material's own points. This -- and ONLY this -- is what the vanilla attribute
            // holds, so it is what the bar has to cancel.
            double vanilla = armorOf(piece, slot);

            // *** THE NATIVE SUM IS THE UNSCALED ONE, AND GETTING THIS WRONG EMPTIES THE ARMOR BAR ***
            //
            // It accumulates BEFORE the gear score is applied below, because it is not a statement
            // about how much mitigation this piece buys -- it is a statement about what the vanilla
            // `armor` attribute LITERALLY HOLDS, which the gear score does not touch. ArmorBarOverride
            // cancels exactly this sum before refilling the bar from damage reduction.
            //
            // Feed it the SCALED number and the cancellation over-subtracts by the scaling, the
            // attribute lands negative, and Minecraft clamps it to zero: THE BAR READS EMPTY ON THE
            // MOST-ARMORED PLAYER IN THE GAME, while the stat, the mitigation and the tooltip all stay
            // correct. Nothing throws and no unit test can see it -- the class javadoc above records
            // the same failure arriving the first time, through Protection rather than through this.
            nativeArmor += vanilla;

            // D3' (2026-11-25): A BROKEN PIECE CONTRIBUTES NO DEFENSE, its Protection included. It still holds its vanilla
            // armor on the attribute (it is still worn), which is why the native sum above has already counted it.
            if (io.github.butterflysmp.rpg.paper.weapon.ArmorDurability.isBroken(piece)) continue;

            // THE PIECE'S OWN SCORE SCALES ITS AUTHORED DEFENSE, AND NOTHING ELSE ON THIS LINE. (It said "the
            // material's points" until 2026-11-25, when A1 below moved the source off vanilla.)
            //
            // Per PIECE, not per player: a 340 chestplate over a 100 helmet contributes its own
            // multiple, so the four slots are four independent readings. The weapon side is the same
            // ruling seen from the other end -- WeaponAttackItems scales the authored attack_damage by
            // the score of the stack in hand.
            //
            // A1 (the seat, 2026-11-25): THE AUTHORED NUMBER IS THE SOURCE. One lookup by the tag, then the
            // material (A3), so an untagged mob drop reads what a minted piece of its material reads, at the
            // base score (it carries none). CC'S CALL: a material no content piece covers (the turtle helmet,
            // C2) keeps vanilla's points rather than dropping to 0, so nothing Ben sees on it changes; the
            // alternative is 0. See PLAN-armor-sets.md.
            double authored = ArmorDefenseSource.authored(armor, ArmorItems.armorId(piece, keys),
                    tokenOf(piece), ArmorSlot.valueOf(slot.name())).orElse(vanilla);
            // THE PIECE'S SCORE (the Defense rework, 2026-12-20): its stamp, or 100 when it carries none, or 100 when its
            // definition DECLARES it unscored (the elytra) whatever its PDC holds -- the tooltip's rule, so the two agree.
            int score = pieceScore(piece, keys, armor);

            // Plus whatever this piece's own Protection grants. ONE decode per slot, the hoist
            // ShieldBlock.resolve already models, and the reason the enchant registry is a
            // parameter rather than something read per-enchant.
            //
            // *** OVERTURNED FOR ARMOUR, 2026-12-20 (Ben's Defense rework, change 2: "Protection: added BEFORE the gear
            // score multiply, so it scales (+9 per piece at score 100 becomes +36 per piece at score 400)"). The bonus is
            // now composed INSIDE GearScore.armorDefense, before the score multiplies. The weapon side is untouched. The
            // paragraph below is kept as the ruling that stood until that day. ***
            //
            // THE BONUS ARRIVES UNSCALED, DELIBERATELY, AND IT IS THE SAME SYMMETRY AS THE WEAPON
            // SIDE. Gear score multiplies the AUTHORED figure; an enchant is a separate source on a
            // separate axis. WeaponAttackItems scales attack_damage and never reaches
            // DamageEnchantItems' percent, so scaling Protection here would make armour the one place
            // where a score multiplies an enchant -- two multiplicative axes on one slot, and the
            // tooltip would have to explain which composed first.
            double bonus = EnchantValues.totalFor(
                    EnchantItems.read(piece, keys), enchants, EnchantEffect.DEFENSE);

            // THE ONE RULE (Ben, 2026-12-20): "Per piece: Defense = (base + 25 + Protection) x score/100 - 25". The same
            // function ArmorLore prints the piece's Defense line from, so the stat and the tooltip cannot drift.
            double contributed = GearScore.armorDefense(authored, bonus, score);
            if (contributed > 0) defense.put(slot.name(), contributed);
        }
        return new Worn(defense, nativeArmor);
    }

    /**
     * The score an armour piece's Defense reads at (the Defense rework, 2026-12-20): {@link GearScore#pieceScore} over
     * the piece's stamp and whether its own definition (by its {@code armor_id} tag) declares it unscored. A piece with
     * no definition by tag (an untagged mob drop, a turtle helmet) declares nothing, so it reads its stamp, which it does
     * not carry: 100. One door for the scan, the set decision ({@code ArmorSetItems}) and every Protection line shown
     * on a piece (the enchanting table, {@code /rpg enchant}).
     */
    public static int pieceScore(ItemStack piece, Keys keys, ArmorRegistry armor) {
        boolean unscored = armor != null && ArmorItems.armorId(piece, keys).flatMap(armor::find)
                .map(io.github.butterflysmp.rpg.core.weapon.ArmorDefinition::unscored).orElse(false);
        return GearScore.pieceScore(unscored, GearScoreItems.read(piece, keys));
    }

    /** The item's material as a content token (diamond_helmet), or null for an empty slot. */
    static String tokenOf(ItemStack item) {
        if (item == null || item.getType().isAir()) return null;
        return item.getType().name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The armor points this item inherently grants in {@code slot}, or 0 if it grants none. */
    private static double armorOf(ItemStack item, EquipmentSlot slot) {
        if (item == null || item.getType().isAir()) return 0.0;
        return vanillaArmorPoints(item.getType().asItemType(), slot);
    }

    /**
     * The armor points an ITEM TYPE inherently grants in {@code slot}, straight out of vanilla.
     *
     * Public because it is the number two subsystems have to agree on, and they are in different
     * packages: this scan feeds the Defense STAT and the armor bar, and {@code ArmorConsistency}
     * checks it at boot against the number a content file DISPLAYS.
     *
     * One copy matters more here than in most places. If the two reads ever disagreed, the boot
     * check would be verifying content against a number the stat does not actually use, and it
     * would report a clean run while every armor tooltip lied.
     *
     * Sums ONLY {@link AttributeModifier.Operation#ADD_NUMBER} modifiers. Every vanilla armor
     * modifier is flat, but a scaling one summed as though it were flat would be silently wrong.
     */
    public static double vanillaArmorPoints(ItemType type, EquipmentSlot slot) {
        if (type == null) return 0.0;
        Multimap<Attribute, AttributeModifier> defaults = type.getDefaultAttributeModifiers(slot);
        double armor = 0.0;
        for (AttributeModifier modifier : defaults.get(Attribute.ARMOR)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADD_NUMBER) {
                armor += modifier.getAmount();
            }
        }
        return armor;
    }
}
