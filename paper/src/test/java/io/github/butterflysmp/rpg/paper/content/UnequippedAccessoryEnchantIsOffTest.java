package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.paper.accessory.Accessories;
import io.github.butterflysmp.rpg.paper.accessory.RadiantPulseTerms;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryItems;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * U5 (2026-12-19, Ben: "Make it work on accessories"): AN UN-EQUIPPED ACCESSORY ENCHANT IS OFF AT EVERY READER, and the
 * equipped one gives its stored level. Executed over every shipped enchantable accessory and each of its declared
 * enchants, at the enchant's own maximum level: the honoured read, the worn sheet (stats, lines, behaviours), the
 * accessory's tooltip, its glint's input, Radiant Pulse's item levels, and the selftest's name. Each reader is checked
 * EQUIPPED first (the control: it does read this enchant) and then UN-EQUIPPED.
 */
class UnequippedAccessoryEnchantIsOffTest {

    private static String plain(List<net.kyori.adventure.text.Component> lines) {
        StringBuilder out = new StringBuilder();
        for (var c : lines) out.append(PlainTextComponentSerializer.plainText().serialize(c)).append('\n');
        return out.toString();
    }

    @Test
    void everyDeclaredEnchantOfEveryShippedAccessoryIsOffWhenUnequippedAndOnWhenEquipped() {
        EnchantRegistry enchants = ManaNecklaceContentTest.shippedEnchants();
        List<String> warnings = new ArrayList<>();
        var accessories = ManaNecklaceContentTest.shippedAccessories(warnings);
        assertEquals(List.of(), warnings);
        int cells = 0;
        for (AccessoryDefinition a : accessories.all()) {
            if (!a.enchantable()) continue;
            List<AccessoryEnchant> declared = a.enchants();
            // Every declared enchant equipped at its own maximum: the fullest item the table can make.
            List<EnchantSlot> slots = new ArrayList<>();
            for (AccessoryEnchant e : declared) {
                int max = enchants.find(e.enchantId()).orElseThrow().maxLevel();
                slots.add(new EnchantSlot(List.of(new EnchantCandidate(e.enchantId(), max)), 0));
            }
            EnchantState equipped = new EnchantState(slots);
            for (int i = 0; i < declared.size(); i++) {
                AccessoryEnchant e = declared.get(i);
                EnchantDefinition def = enchants.find(e.enchantId()).orElseThrow();
                int max = def.maxLevel();
                String at = a.id() + " / " + e.enchantId();
                EnchantState off = equipped.withoutActive(i);

                // 1. The honoured read (AccessoryItems.honoured -> GuaranteedEnchant.read): kept, level kept, off.
                EnchantState readOn = AccessoryItems.honoured(declared, equipped, enchants);
                EnchantState readOff = AccessoryItems.honoured(declared, off, enchants);
                assertEquals(equipped, readOn, at + ": the equipped item reads as stored");
                assertEquals(off, readOff, at + ": the un-equipped item reads as stored");
                assertEquals(max, readOff.slots().get(i).candidates().get(0).level(), at + ": its level kept");
                assertEquals(max, readOn.activeLevel(e.enchantId()), at + ": equipped gives its level");
                assertEquals(0, readOff.activeLevel(e.enchantId()), at + ": un-equipped gives 0 (the selftest name's read)");

                // 2. The worn sheet: Accessories.wornEnchants, stats, lines and behaviours.
                Accessories.WornEnchants wornOn = Accessories.wornEnchants(declared, equipped, enchants);
                Accessories.WornEnchants wornOff = Accessories.wornEnchants(declared, off, enchants);
                String label = def.displayName();
                assertTrue(wornOn.sheetParts().stream().anyMatch(p -> p.get(0).startsWith(label)), at + ": the control, a line on");
                assertFalse(wornOff.sheetParts().stream().anyMatch(p -> p.get(0).startsWith(label)), at + ": no line off");
                assertFalse(wornOff.behaviourIds().containsKey(e.enchantId()), at + ": no behaviour off");
                if (def.effect().onAccessory() && !def.effect().accessoryBehaviour()) {
                    var stat = def.effect().wearerStat();
                    boolean shared = declared.stream().filter(o -> !o.equals(e))
                            .map(o -> enchants.find(o.enchantId()).orElseThrow().effect()).anyMatch(def.effect()::equals);
                    assertFalse(shared, at + ": the shipped accessories give each stat from one enchant");
                    assertTrue(wornOn.stats().containsKey(stat), at + ": the control, the stat on");
                    assertFalse(wornOff.stats().containsKey(stat), at + ": no stat off");
                } else if (def.effect().accessoryBehaviour()) {
                    assertEquals(max, wornOn.behaviourIds().get(e.enchantId()), at + ": the control, the behaviour on");
                }

                // 3. The tooltip (AccessoryLore.build) and the glint's input (effective()).
                assertTrue(plain(AccessoryLore.build(a, readOn, enchants)).contains(label), at + ": the control, on the tooltip");
                assertFalse(plain(AccessoryLore.build(a, readOff, enchants)).contains(label), at + ": off the tooltip");
                assertFalse(readOff.effective().stream().anyMatch(x -> x.enchantId().equals(e.enchantId())), at + ": no glint input");

                // 4. Radiant Pulse's (and Blink's) item levels.
                assertEquals(max, RadiantPulseTerms.levels(readOn).get(e.enchantId()), at + ": the control, item levels on");
                assertFalse(RadiantPulseTerms.levels(readOff).containsKey(e.enchantId()), at + ": item levels off");

                // 5. And a left click puts it back exactly.
                assertEquals(equipped, readOff.withActive(i, 0), at + ": ACTIVATE restores it");
                cells++;
            }
        }
        System.out.println("EU READERS accessory enchants checked=" + cells);
        assertEquals(12, cells, "blink_tome 3 + clump_of_gold 3 + healing_tome 4 + mana_necklace 2");
    }
}
