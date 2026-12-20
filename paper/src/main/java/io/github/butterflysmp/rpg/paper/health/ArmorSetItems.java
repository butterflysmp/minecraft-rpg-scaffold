package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.weapon.ArmorDefenseSource;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetContributions;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetDecision;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.weapon.ArmorItems;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.EnumMap;
import java.util.Map;

/**
 * B2 and B3 (the seat, 2026-11-25): the four armor slots, read into the pure set decision, and the active set's
 * contributions for the reconcile loop and the summon cap. Every slot resolves through the SAME lookup the Defense
 * scan uses ({@link ArmorDefenseSource#resolve}: the tag, then the material), so a minted piece and an untagged one of
 * the same material count identically (A3).
 *
 * <p><b>The broken flag is the real read since D3' (2026-11-25)</b>: {@code ArmorDurability.isBroken}, the weapons'
 * predicate. The decision ignores it, as Ben ruled: a broken piece still counts toward the set.
 *
 * <p>Reads the live entity, so it runs on the thread that owns the player: the reconcile loop's entity task, and the
 * cast and command paths, which already run there.
 */
public final class ArmorSetItems {

    private ArmorSetItems() {}

    /** A2 (2026-12-03): every set with a live entry, each carrying only its live entries ({@link ArmorSetDecision#active}). */
    public static java.util.List<ArmorSetDecision.ActiveSet> active(Player player, Keys keys, ArmorRegistry armor) {
        EntityEquipment equipment = player.getEquipment();
        if (equipment == null || armor == null) return java.util.List.of();
        Map<ArmorSlot, ArmorSetDecision.Worn> worn = new EnumMap<>(ArmorSlot.class);
        for (ArmorSlot slot : ArmorSlot.values()) {
            ItemStack item = equipment.getItem(EquipmentSlot.valueOf(slot.name()));
            worn.put(slot, new ArmorSetDecision.Worn(ArmorDefenseSource.resolve(armor, ArmorItems.armorId(item, keys),
                    DefenseModifierItems.tokenOf(item), slot),
                    io.github.butterflysmp.rpg.paper.weapon.ArmorDurability.isBroken(item),   // D3': the real read; it still counts
                    // The Defense rework (Ben, 2026-12-20): the piece's score as its Defense reads it, so a set's Defense
                    // bonus is multiplied by the average of its worn pieces' scores ("the set's average gear score / 100").
                    DefenseModifierItems.pieceScore(item, keys, armor)));
        }
        return ArmorSetDecision.active(worn);
    }

    /**
     * THE VOIDREN SET'S V4 (2026-12-19; Ben: "Average of the four pieces"): each worn piece OF THIS SET, in its own slot
     * (the decision's rule), as its score ({@code SetSummon.pieceScore}: its stamp, or 100 when it carries none, as the five
     * seats read it). The mean is core's ({@code SetSummon.meanDown}). Resolved through the same lookup as {@link #active},
     * so the pieces counted here are the ones the decision counted.
     */
    public static java.util.List<Integer> pieceScores(Player player, Keys keys, ArmorRegistry armor, String setId) {
        EntityEquipment equipment = player.getEquipment();
        if (equipment == null || armor == null) return java.util.List.of();
        java.util.List<Integer> scores = new java.util.ArrayList<>();
        for (ArmorSlot slot : ArmorSlot.values()) {
            ItemStack item = equipment.getItem(EquipmentSlot.valueOf(slot.name()));
            var piece = ArmorDefenseSource.resolve(armor, ArmorItems.armorId(item, keys), DefenseModifierItems.tokenOf(item), slot);
            if (piece.isPresent() && piece.get().slot() == slot && piece.get().set().filter(setId::equals).isPresent()) {
                scores.add(io.github.butterflysmp.rpg.core.summon.SetSummon.pieceScore(
                        io.github.butterflysmp.rpg.paper.weapon.GearScoreItems.read(item, keys)));
            }
        }
        return scores;
    }

    public static ArmorSetContributions contributions(Player player, Keys keys, ArmorRegistry armor) {
        return ArmorSetContributions.of(active(player, keys, armor));
    }
}
