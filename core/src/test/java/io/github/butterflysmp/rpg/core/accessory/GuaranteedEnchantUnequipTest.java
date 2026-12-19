package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantCodec;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * U5 (2026-12-19, Ben: "Make it work on accessories"): an accessory can hold an UN-EQUIPPED built-in enchant, its level
 * kept. The one new honoured shape, and every other shape pinned to the base's answer by executing the base's rule
 * ({@link #honoursBeforeU5}, a copy of {@code GuaranteedEnchant.honours} at {@code 09371f8a}) beside the new one.
 */
class GuaranteedEnchantUnequipTest {

    /** The shipped enchantable accessories' declarations at {@code 09371f8a} (each file's {@code enchants:} list). */
    static final List<List<AccessoryEnchant>> SHIPPED = List.of(
            List.of(new AccessoryEnchant("blink", 1), new AccessoryEnchant("mirage", 0), new AccessoryEnchant("blink_range", 0)),
            List.of(new AccessoryEnchant("one_of_us", 1), new AccessoryEnchant("growth", 0), new AccessoryEnchant("recovery", 0)),
            List.of(new AccessoryEnchant("radiant_pulse", 1), new AccessoryEnchant("pulsar", 0),
                    new AccessoryEnchant("overflow", 0), new AccessoryEnchant("refund", 0)),
            List.of(new AccessoryEnchant("mana_bank", 1), new AccessoryEnchant("mana_battery", 0)));

    private static final List<AccessoryEnchant> NECKLACE = SHIPPED.get(3);

    /** The base's rule, word for word (09371f8a): the minted shape at a legal level, active exactly when unlocked. */
    private static boolean honoursBeforeU5(AccessoryEnchant declared, EnchantSlot slot, int maxLevel) {
        if (slot == null || slot.candidates().size() != 1) return false;
        EnchantCandidate only = slot.candidates().get(0);
        if (!only.enchantId().equals(declared.enchantId())) return false;
        int cap = Math.min(maxLevel, EnchantState.MAX_LEVEL);
        if (only.level() < declared.startsAt() || only.level() > cap) return false;
        return slot.activeIndex() == (only.level() >= 1 ? 0 : EnchantSlot.NONE);
    }

    /** The one new shape: the declared enchant, unlocked within its bounds, with nothing active. */
    private static boolean isUnequipped(AccessoryEnchant declared, EnchantSlot slot, int maxLevel) {
        if (slot.candidates().size() != 1) return false;
        EnchantCandidate only = slot.candidates().get(0);
        int cap = Math.min(maxLevel, EnchantState.MAX_LEVEL);
        return only.enchantId().equals(declared.enchantId()) && only.level() >= Math.max(1, declared.startsAt())
                && only.level() <= cap && slot.activeIndex() == EnchantSlot.NONE;
    }

    /** Every stored shape a slot can take against one declared entry: level 0..cap+1, active or none, a wrong id, two. */
    private static List<EnchantSlot> shapes(AccessoryEnchant e, int cap) {
        List<EnchantSlot> out = new ArrayList<>();
        for (int level = 0; level <= Math.min(cap + 1, EnchantState.MAX_LEVEL); level++) {
            out.add(new EnchantSlot(List.of(new EnchantCandidate(e.enchantId(), level)), EnchantSlot.NONE));
            if (level >= 1) out.add(new EnchantSlot(List.of(new EnchantCandidate(e.enchantId(), level)), 0));
            out.add(new EnchantSlot(List.of(new EnchantCandidate("not_" + e.enchantId(), Math.max(level, 1))),
                    level == 0 ? EnchantSlot.NONE : 0));
            if (level >= 1) {
                out.add(new EnchantSlot(List.of(new EnchantCandidate(e.enchantId(), level), new EnchantCandidate("other", 1)), 0));
                out.add(new EnchantSlot(List.of(new EnchantCandidate(e.enchantId(), level), new EnchantCandidate("other", 1)),
                        EnchantSlot.NONE));
            }
        }
        out.add(EnchantSlot.empty());
        return out;
    }

    /**
     * THE GRID: every shipped enchantable accessory, each declared enchant, caps 1 to 3, every shape. The un-equipped shape
     * is kept as stored; every other cell gives the base's answer exactly (the stored slot when the base honoured it, the
     * minted slot when it did not). The neighbours are held at their minted slot, so only the cell under test varies.
     */
    @Test
    void everyShapeOfEveryShippedDeclarationReadsAsTheBaseDidExceptTheUnequippedOne() {
        int cells = 0;
        int unequipped = 0;
        int changedFromBase = 0;
        for (List<AccessoryEnchant> declared : SHIPPED) {
            EnchantState minted = GuaranteedEnchant.minted(declared);
            for (int i = 0; i < declared.size(); i++) {
                AccessoryEnchant e = declared.get(i);
                for (int cap = 1; cap <= EnchantState.MAX_LEVEL; cap++) {
                    for (EnchantSlot shape : shapes(e, cap)) {
                        List<EnchantSlot> slots = new ArrayList<>(minted.slots());
                        slots.set(i, shape);
                        int c = cap;
                        EnchantState read = GuaranteedEnchant.read(declared, new EnchantState(slots), x -> c);
                        EnchantSlot base = honoursBeforeU5(e, shape, cap) ? shape : minted.slots().get(i);
                        boolean isNew = isUnequipped(e, shape, cap);
                        EnchantSlot expected = isNew ? shape : base;
                        String at = e.enchantId() + " cap " + cap + " shape " + EnchantCodec.encode(new EnchantState(List.of(shape)));
                        assertEquals(expected, read.slots().get(i), at);
                        for (int j = 0; j < declared.size(); j++) {
                            if (j != i) assertEquals(minted.slots().get(j), read.slots().get(j), at + ": neighbour " + j);
                        }
                        cells++;
                        if (isNew) {
                            unequipped++;
                            assertEquals(0, read.activeLevel(e.enchantId()), at + ": un-equipped is OFF");
                            if (!base.equals(shape)) changedFromBase++;
                        }
                    }
                }
            }
        }
        System.out.println("EU GRID cells=" + cells + " unequipped=" + unequipped + " changedFromBase=" + changedFromBase);
        assertTrue(unequipped > 0 && changedFromBase == unequipped,
                "the control: the new shape exists on the grid, and in every such cell the base read it as minted");
    }

    /** The scratch probe's three lines, as rows: each un-equipped enchant stays, at its level; ACTIVATE puts it back equal. */
    @Test
    void manaBankIIIAndManaBatteryIIUnequippedStayAndComeBackEqual() {
        EnchantState equipped = EnchantCodec.decode("v1;mana_bank=3:0;mana_battery=2:0");
        assertEquals("v1;mana_bank=3:0;mana_battery=2:0", EnchantCodec.encode(GuaranteedEnchant.read(NECKLACE, equipped, e -> 3)));

        EnchantState bankOff = equipped.withoutActive(0);
        EnchantState readBank = GuaranteedEnchant.read(NECKLACE, bankOff, e -> 3);
        assertEquals("v1;mana_bank=3:-1;mana_battery=2:0", EnchantCodec.encode(readBank), "Mana Bank III un-equipped stays");
        assertEquals(0, readBank.activeLevel("mana_bank"), "and is off");
        assertEquals(2, readBank.activeLevel("mana_battery"), "its neighbour untouched");
        assertEquals(equipped, readBank.withActive(0, 0), "a left click (ACTIVATE) puts it back equal");

        EnchantState batteryOff = equipped.withoutActive(1);
        EnchantState readBattery = GuaranteedEnchant.read(NECKLACE, batteryOff, e -> 3);
        assertEquals("v1;mana_bank=3:0;mana_battery=2:-1", EnchantCodec.encode(readBattery), "Mana Battery II un-equipped stays");
        assertEquals(0, readBattery.activeLevel("mana_battery"));
        assertEquals(equipped, readBattery.withActive(1, 0));

        // Both off, then both on: equal again, and no level ever moved.
        EnchantState bothOff = GuaranteedEnchant.read(NECKLACE, equipped.withoutActive(0).withoutActive(1), e -> 3);
        assertEquals("v1;mana_bank=3:-1;mana_battery=2:-1", EnchantCodec.encode(bothOff));
        assertTrue(bothOff.effective().isEmpty(), "nothing in effect");
        assertEquals(equipped, bothOff.withActive(0, 0).withActive(1, 0));
    }
}
