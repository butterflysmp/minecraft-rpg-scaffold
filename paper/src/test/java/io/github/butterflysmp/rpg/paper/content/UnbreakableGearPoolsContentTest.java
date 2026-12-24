package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * U2 OF UPDATE 6, WALKED OVER ALL SHIPPED GEAR (Ben, 2026-12-20: "Remove unbreaking from the pool of common enchants for non
 * tools"; and asked which of Unbreaking and Mending the elytra can roll, "Unbreaking and Mending"): UNBREAKING IS IN THE POOL
 * OF EVERY TOOL AND OF THE ELYTRA, AND OF NOTHING ELSE, in any column.
 *
 * <p>Every shipped gear loaded by the production loaders; its pools by production's {@code EnchantRoll.poolForSlot} with
 * production's roster and {@code EnchantRollItems.has}; its durability the mint's ({@link ShippedDurability}). U1 alone
 * makes this true for a NEW item (the mint writes no maximum, so {@code EnchantRollItems.durable} reads none); for a held
 * item minted before update 6, which still carries a maximum until it is re-minted, it is {@code has}'s own definition
 * check that keeps Unbreaking out of a conversion's fresh roll. This walk drives {@code has} with the item's durability
 * FORCED TRUE as well, so it holds that second half too.
 */
class UnbreakableGearPoolsContentTest {

    private static List<GearDefinition> gear(List<EnchantRoll.Rollable>[] roster) {
        Logger q = Logger.getLogger("UnbreakableGearPoolsContentTest-" + System.nanoTime());
        q.setUseParentHandlers(false);
        File c = Path.of("src", "main", "resources", "content").toFile();
        var elements = new ElementLoader(q).loadAll(new File(c, "elements"));
        var w = new WeaponLoader(q).loadAll(new File(c, "weapons"));
        List<GearDefinition> gear = new ArrayList<>();
        gear.addAll(w.all());
        gear.addAll(new ShieldLoader(q).loadAll(new File(c, "shields")).all());
        gear.addAll(new ArmorLoader(q).loadAll(new File(c, "armor")).all());
        gear.addAll(new ToolLoader(q).loadAll(new File(c, "tools")).all());
        gear.addAll(new AccessoryLoader(q, 100.0).loadAll(new File(c, "accessories"), id -> false).all());
        EnchantRegistry enchants = EnchantLoader.withWeapons(q, id -> elements.find(id).isPresent(), w::find, false)
                .withTools(ShippedTools.ids()).loadAll(new File(c, "enchants"));
        assertTrue(enchants.find("unbreaking").isPresent(), "CONTROL: unbreaking loaded");
        roster[0] = EnchantRollItems.roster(enchants.all());
        return gear;
    }

    private static boolean offersUnbreaking(GearDefinition g, EnchantRoll.Has has, List<EnchantRoll.Rollable> roster) {
        GearClass cls = GearItems.gearClassOf(g);
        for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
            if (EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(g), g.gearElement(), has, cls, roster).stream()
                    .anyMatch(r -> r.enchantId().equals("unbreaking"))) return true;
        }
        return false;
    }

    @Test
    void unbreakingIsInThePoolOfEveryToolAndTheElytra_andOfNothingElse() {
        @SuppressWarnings("unchecked") List<EnchantRoll.Rollable>[] roster = new List[1];
        List<GearDefinition> gear = gear(roster);
        TreeSet<String> offered = new TreeSet<>();
        TreeMap<String, Integer> byKind = new TreeMap<>();
        int tools = 0;
        for (GearDefinition g : gear) {
            boolean shouldOffer = g instanceof ToolDefinition
                    || (g instanceof ArmorDefinition a && a.wear() == ArmorDefinition.Wear.GLIDE);
            if (g instanceof ToolDefinition) tools++;
            boolean asMinted = offersUnbreaking(g, ShippedDurability.has(g), roster[0]);
            // An item minted before update 6 still carries its material's maximum: the item's own fact forced true.
            boolean asHeldBefore = offersUnbreaking(g, EnchantRollItems.has(g, id -> false, true), roster[0]);
            if (!(g instanceof AccessoryDefinition) && ShippedDurability.materialMaxOf(g) > 0) {
                assertEquals(shouldOffer, asHeldBefore, g.id() + ": a held, not yet re-minted item, durable material");
            }
            assertEquals(shouldOffer, asMinted, g.id() + " (" + g.getClass().getSimpleName() + ", " + g.material() + ")");
            if (asMinted) offered.add(g.id());
            byKind.merge(g.getClass().getSimpleName() + (asMinted ? " offers" : " never"), 1, Integer::sum);
        }
        System.out.println("U2 UNBREAKING " + byKind + " offered=" + offered);
        assertEquals(29, tools, "CONTROL: the 29 shipped tools, shears among them");
        assertEquals(30, offered.size(), "the 29 tools and the elytra");
        assertTrue(offered.contains("elytra") && offered.contains("shears") && offered.contains("iron_pickaxe"), offered.toString());
        assertFalse(offered.contains("iron_chestplate") || offered.contains("shield") || offered.contains("iron_sword"),
                offered.toString());
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 119 -> 120
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 120 -> 121
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 121 -> 122
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 122 -> 123
        assertEquals(123, gear.size(), "CONTROL: the 123 shipped gear UniqueSlotContentTest counts");   // RESTATED 2026-12-22: + beehive, 118 -> 119
        // Mutation (EXECUTED 2026-12-20): drop "&& !GearItems.unbreakable(definition)" from EnchantRollItems.has -> red on
        // boltor. Dropping the unbreakable arm of GearItems.maximumAtMint leaves THIS test green (has() still answers from
        // the definition); RepairContentTest's count of 30 durable items is what reddens then.
    }

    /** A tool's Unbreaking is in its two common columns, as before update 6. */
    @Test
    void aToolsUnbreakingIsInItsCommonColumns() {
        @SuppressWarnings("unchecked") List<EnchantRoll.Rollable>[] roster = new List[1];
        GearDefinition pick = gear(roster).stream().filter(g -> g.id().equals("iron_pickaxe")).findFirst().orElseThrow();
        for (int slot : new int[] {2, 3}) {
            assertTrue(EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(pick), pick.gearElement(),
                    ShippedDurability.has(pick), GearClass.TOOL, roster[0]).stream()
                    .anyMatch(r -> r.enchantId().equals("unbreaking")), "slot " + slot);
        }
    }
}
