package io.github.butterflysmp.rpg.core.weapon;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link DurabilityTable}: every rarity once, each at least {@link DurabilityTable#MIN_MAXIMUM}, immutable. */
class DurabilityTableTest {

    private static Map<Rarity, Integer> bens() {
        Map<Rarity, Integer> m = new EnumMap<>(Rarity.class);
        m.put(Rarity.COMMON, 596);
        m.put(Rarity.UNCOMMON, 988);
        m.put(Rarity.RARE, 1365);
        m.put(Rarity.EPIC, 2051);
        m.put(Rarity.LEGENDARY, 3862);
        m.put(Rarity.EXOTIC, 5680);
        return m;
    }

    @Test
    void everyRarityAnswersItsOwnNumber() {
        DurabilityTable t = new DurabilityTable(bens());
        assertEquals(596, t.maximumOf(Rarity.COMMON));
        assertEquals(988, t.maximumOf(Rarity.UNCOMMON));
        assertEquals(1365, t.maximumOf(Rarity.RARE));
        assertEquals(2051, t.maximumOf(Rarity.EPIC));
        assertEquals(3862, t.maximumOf(Rarity.LEGENDARY));
        assertEquals(5680, t.maximumOf(Rarity.EXOTIC));
    }

    @Test
    void aMissingRarityIsRefusedByName() {
        Map<Rarity, Integer> m = bens();
        m.remove(Rarity.EPIC);
        String e = assertThrows(IllegalArgumentException.class, () -> new DurabilityTable(m)).getMessage();
        assertTrue(e.contains("epic is missing"), e);
    }

    @Test
    void aMaximumBelowThreeIsRefused_andThreeIsAllowed() {
        Map<Rarity, Integer> m = bens();
        m.put(Rarity.RARE, 2);
        String e = assertThrows(IllegalArgumentException.class, () -> new DurabilityTable(m)).getMessage();
        assertTrue(e.contains("rare's maximum must be a whole number of at least 3, got: 2"), e);
        m.put(Rarity.RARE, 3);
        assertEquals(3, new DurabilityTable(m).maximumOf(Rarity.RARE));
        m.put(Rarity.RARE, null);
        assertThrows(IllegalArgumentException.class, () -> new DurabilityTable(m));
    }

    @Test
    void theTableCannotBeChangedAfterItIsBuilt() {
        Map<Rarity, Integer> m = bens();
        DurabilityTable t = new DurabilityTable(m);
        m.put(Rarity.COMMON, 1);
        assertEquals(596, t.maximumOf(Rarity.COMMON), "a copy, not the caller's map");
        assertThrows(UnsupportedOperationException.class, () -> t.byRarity().put(Rarity.COMMON, 7));
    }
}
