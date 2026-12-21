package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.enchant.CandidateCap;
import io.github.butterflysmp.rpg.core.enchant.CandidateCascade;
import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantCodec;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.paper.menu.EnchantMenuLayout;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THREE A COLUMN, OVER EVERY SHIPPED PIECE OF GEAR (Ben, 2026-12-19: "Moving the maxium enchants per column from 4 to
 * 3"), through the real loaders, the shipped roster and the shipped cascade's own file.
 */
class ThreeAColumnShippedTest {

    private static final Logger LOG = Logger.getLogger("ThreeAColumnShippedTest");

    private static File content(String name) {
        return Path.of("src", "main", "resources", "content", name).toFile();
    }

    /** Every shipped weapon, shield, armour piece and tool: the gear that ROLLS (an accessory does not, ruling A4). */
    private static List<GearDefinition> rollingGear() {
        List<GearDefinition> all = new ArrayList<>(new WeaponLoader(LOG).loadAll(content("weapons")).all());
        all.addAll(new ShieldLoader(LOG).loadAll(content("shields")).all());
        all.addAll(new ArmorLoader(LOG).loadAll(content("armor")).all());
        all.addAll(new ToolLoader(LOG).loadAll(content("tools")).all());
        return all;
    }

    /**
     * 300 seeded rolls of every shipped rolling gear: NO COLUMN EVER HOLDS MORE THAN THREE, and every guaranteed enchant
     * of the gear's slot-0 pool is ALWAYS present and FIRST, in roster order. Also, per gear, the guaranteed count is at
     * most three, so no guaranteed enchant can sit at index 3 and be the one a held item loses (R6).
     */
    @Test
    void noShippedGearRollsAFourthAndTheGuaranteedOnesAreFirst() {
        EnchantRegistry enchants = ManaNecklaceContentTest.shippedEnchants();
        var roster = EnchantRollItems.roster(enchants.all());
        CandidateCascade cascade = new EnchantCandidatesLoader(LOG).load(content("enchant_candidates.yml"));
        assertEquals(3, cascade.tiers().getFirst().candidates(), "the control: the shipped cascade's rarest tier is three");
        var rides = ShippedRides.shipped();
        Random random = new Random(20261219L);
        List<GearDefinition> gear = rollingGear();
        assertTrue(gear.size() > 100, "the control: the gear loaded (" + gear.size() + ")");
        int withGuaranteed = 0;
        int maxGuaranteed = 0;
        int sawThree = 0;
        for (GearDefinition g : gear) {
            GearClass gc = GearItems.gearClassOf(g);
            var has = ShippedDurability.has(g, rides);
            String key = EnchantRollItems.slotZeroKey(g);
            List<String> guaranteed = EnchantRoll.weaponPoolFor(key, has, gc, roster).stream()
                    .filter(EnchantRoll.Rollable::guaranteed).map(EnchantRoll.Rollable::enchantId).toList();
            assertTrue(guaranteed.size() <= EnchantRoll.MAX_CANDIDATES, g.id() + " guarantees " + guaranteed);
            if (!guaranteed.isEmpty()) withGuaranteed++;
            maxGuaranteed = Math.max(maxGuaranteed, guaranteed.size());
            for (int n = 0; n < 300; n++) {
                EnchantState s = EnchantRoll.roll(key, g.gearElement(), has, gc, roster, cascade, random::nextDouble);
                for (EnchantSlot slot : s.slots()) {
                    assertTrue(slot.candidates().size() <= 3, g.id() + " rolled " + slot);
                    if (slot.candidates().size() == 3) sawThree++;
                }
                List<String> slot0 = s.slots().get(0).candidates().stream().map(EnchantCandidate::enchantId).toList();
                assertEquals(guaranteed, slot0.subList(0, guaranteed.size()), g.id() + " roll " + n);
                assertSame(s, CandidateCap.capped(s, EnchantRoll.MAX_CANDIDATES), "a fresh roll is within the cap");
            }
        }
        System.out.println("E3 SHIPPED gear=" + gear.size() + " withGuaranteed=" + withGuaranteed + " maxGuaranteed="
                + maxGuaranteed + " columnsOfThree=" + sawThree);
        assertTrue(withGuaranteed > 0, "the control: some shipped gear guarantees an enchant");
        assertTrue(sawThree > 0, "the control: a column of three was rolled, so the bound was reached");
        // RESTATED 2026-12-21 (Fragmentation, update 7): 1 -> 2. The Crystal Shard Staff guarantees Sharp Crystals AND Fragmentation
        // (guaranteed: true is a SEAT PLACEHOLDER 2026-12-21); both are listed first, in file order, and still within the cap.
        assertEquals(2, maxGuaranteed, "only the Crystal Shard Staff guarantees two");
    }

    /**
     * C: AN ACCESSORY'S BUILT-IN ENCHANTS. Every shipped accessory that declares enchants is minted ONE SLOT PER DECLARED
     * ENCHANT, ONE CANDIDATE EACH ({@code GuaranteedEnchant.minted}); so the cap of three changes nothing for any of them,
     * the stored form round-trips, and the table shows every slot. Executed over the shipped accessory files.
     */
    @Test
    void theCapChangesNothingForAnyShippedAccessory() {
        List<String> warnings = new ArrayList<>();
        var accessories = ManaNecklaceContentTest.shippedAccessories(warnings);
        assertEquals(List.of(), warnings);
        int enchantable = 0;
        for (AccessoryDefinition a : accessories.all()) {
            if (!a.enchantable()) continue;
            enchantable++;
            EnchantState minted = GuaranteedEnchant.minted(a.enchants());
            assertEquals(a.enchants().size(), minted.slots().size(), a.id());
            for (EnchantSlot slot : minted.slots()) assertEquals(1, slot.candidates().size(), a.id());
            assertSame(minted, CandidateCap.capped(minted, EnchantRoll.MAX_CANDIDATES), a.id());
            assertEquals(minted, EnchantCodec.decode(EnchantCodec.encode(minted)), a.id());
            assertTrue(EnchantCodec.recapped(EnchantCodec.encode(minted)).isEmpty(), a.id() + ": the carry moves it raw");
            assertTrue(EnchantMenuLayout.overflow(minted).isEmpty(), a.id());
            System.out.println("E3 ACCESSORY " + a.id() + " slots=" + minted.slots().size() + " " + EnchantCodec.encode(minted));
        }
        assertTrue(enchantable > 0, "the control: some shipped accessory declares an enchant");
    }
}
