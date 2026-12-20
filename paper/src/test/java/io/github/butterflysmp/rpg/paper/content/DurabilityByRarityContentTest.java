package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * DURABILITY BY RARITY, EXECUTED OVER ALL SHIPPED CONTENT (Ben, 2026-12-19: "We need to do a Durability Balance across all
 * items"). Every shipped gear, loaded by the production loaders (the dev accessories included, as a dev server loads
 * them); its mint maximum from the mint's own {@link GearItems#maximumAtMint} over its material's measured vanilla maximum
 * ({@link ShippedDurability}) and the shipped {@code durability.yml}.
 */
class DurabilityByRarityContentTest {

    /** What durable meant before 2026-12-19 (unchanged): the material has a vanilla maximum, or the weapon is a slingshot. */
    private static final List<String> SLINGSHOTS = List.of("gilded_slingshot", "slingshot");

    private static List<GearDefinition> gear() {
        Logger q = Logger.getLogger("DurabilityByRarityContentTest-" + System.nanoTime());
        q.setUseParentHandlers(false);
        File c = Path.of("src", "main", "resources", "content").toFile();
        var elements = new ElementLoader(q).loadAll(new File(c, "elements"));
        var w = new WeaponLoader(q).loadAll(new File(c, "weapons"));
        EnchantRegistry enchants = EnchantLoader.withWeapons(q, id -> elements.find(id).isPresent(), w::find, true)
                .loadAll(new File(c, "enchants"));
        List<GearDefinition> gear = new ArrayList<>();
        gear.addAll(w.all());
        gear.addAll(new ShieldLoader(q).loadAll(new File(c, "shields")).all());
        gear.addAll(new ArmorLoader(q).loadAll(new File(c, "armor")).all());
        gear.addAll(new ToolLoader(q).loadAll(new File(c, "tools")).all());
        gear.addAll(new AccessoryLoader(q, 100.0, enchants::find, true).loadAll(new File(c, "accessories"), id -> false).all());
        return gear;
    }

    /**
     * Every durable shipped item's maximum is its rarity's number; every other shipped item has none. The durable set is
     * the one it was: a material with a vanilla maximum, or a slingshot. Counts printed.
     */
    @Test
    void everyDurableItemCarriesItsRaritysNumber_andNoOtherItemHasAny() {
        List<GearDefinition> gear = gear();
        TreeMap<String, Integer> byKind = new TreeMap<>();
        TreeSet<String> notDurable = new TreeSet<>();
        int durable = 0;
        int accessories = 0;
        for (GearDefinition g : gear) {
            int material = ShippedDurability.materialMaxOf(g);
            boolean wasDurable = Durability.isDurable(material) || SLINGSHOTS.contains(g.id());
            OptionalInt minted = GearItems.maximumAtMint(g, material, ShippedDurability.TABLE);
            System.out.println("DURABILITY " + g.id() + " " + g.getClass().getSimpleName() + " " + g.rarity() + " "
                    + g.material() + " " + material + " -> " + (minted.isPresent() ? minted.getAsInt() : "none"));
            if (g instanceof AccessoryDefinition) {
                accessories++;
                assertEquals(0, material, g.id() + ": an accessory's material has no vanilla maximum");
                assertEquals(0, ShippedDurability.maxOf(g), g.id() + ": an accessory's mint writes none");
                notDurable.add(g.id());
                continue;
            }
            if (wasDurable) {
                assertEquals(OptionalInt.of(ShippedDurability.TABLE.maximumOf(g.rarity())), minted, g.id());
                assertEquals(ShippedDurability.TABLE.maximumOf(g.rarity()), ShippedDurability.maxOf(g), g.id());
                durable++;
                byKind.merge(g.getClass().getSimpleName() + " " + g.rarity(), 1, Integer::sum);
            } else {
                assertEquals(OptionalInt.empty(), minted, g.id() + " was not durable and stays so");
                assertEquals(0, ShippedDurability.maxOf(g), g.id());
                notDurable.add(g.id());
            }
        }
        System.out.println("DURABILITY COUNTS durable=" + durable + " not=" + notDurable.size() + " (accessories "
                + accessories + ") total=" + gear.size() + " byKindAndRarity=" + byKind);
        System.out.println("DURABILITY NOT DURABLE " + notDurable);
        assertEquals(99, durable, "the durable shipped items, executed");   // RESTATED 2026-12-19 (the elytra, Rare, 432 vanilla): 98 -> 99. RESTATED 2026-12-19 (the Voidren set): + the four voidren pieces, diamond armour, durable: 94 -> 98
        assertEquals(23, notDurable.size(), "the shipped items with no durability: 13 weapons and 10 accessories, executed");   // RESTATED 2026-12-19: - voidren_eye (deleted), a weapon with no durability: 24 -> 23, 14 -> 13 weapons
        assertEquals(10, accessories, "CONTROL: every accessory file loaded, the dev ones included");
    }

    /**
     * The carry's grid on what actually ships: every vanilla maximum a durable shipped material has today, and 384 (both
     * slingshots' maximum until 2026-12-19), onto each of the six numbers, every damage from 0 to the old maximum.
     */
    @Test
    void theCarrysWholeGrid_overEveryShippedMaterialsMaximum() {
        TreeSet<Integer> olds = new TreeSet<>();
        for (GearDefinition g : gear()) {
            int m = ShippedDurability.materialMaxOf(g);
            if (Durability.isDurable(m)) olds.add(m);
        }
        olds.add(384);
        assertFalse(olds.isEmpty());
        System.out.println("DURABILITY OLD MAXIMA " + olds);
        long cells = 0;
        for (int oldMax : olds) {
            for (Rarity r : Rarity.values()) {
                int newMax = ShippedDurability.TABLE.maximumOf(r);
                int previous = 0;
                for (int d = 0; d <= oldMax; d++) {
                    int got = Durability.rescale(d, oldMax, newMax);
                    String at = d + "/" + oldMax + " -> " + got + "/" + newMax;
                    assertTrue(got >= 0 && got <= newMax - 1, at);
                    assertTrue(got >= previous, at);
                    if (d == 0) assertEquals(0, got, at);
                    if (Durability.isBroken(d, oldMax)) assertEquals(newMax - 1, got, at);
                    else assertTrue(got <= newMax - 2, at);
                    assertEquals(got, Durability.rescale(got, newMax, newMax), "the next re-mint is the identity: " + at);
                    previous = got;
                    cells++;
                }
            }
        }
        System.out.println("DURABILITY GRID cells=" + cells + " old maxima=" + olds.size());
    }

    /** E: a looted diamond sword arriving part-worn, executed through rescale (diamond_sword 1561; Ben's numbers). */
    @Test
    void e_aPartWornLootedDiamondSwordArrives() {
        GearDefinition sword = gear().stream().filter(g -> g.id().equals("diamond_sword")).findFirst().orElseThrow();
        int oldMax = ShippedDurability.materialMaxOf(sword);
        int newMax = ShippedDurability.maxOf(sword);
        assertEquals(1561, oldMax);
        for (int d : new int[] {0, 400, 780, 1000, 1559, 1560}) {
            int got = Durability.rescale(d, oldMax, newMax);
            System.out.println("ARRIVAL diamond_sword " + sword.rarity() + " " + d + "/" + oldMax + " -> " + got + "/" + newMax
                    + " (" + (newMax - got) + " uses left)");
        }
    }
}
