package io.github.butterflysmp.rpg.core.anvil;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The repair table's lookup and its refusals, executed. */
class RepairTableTest {

    private static RepairTable table() {
        Map<String, List<String>> families = new LinkedHashMap<>();
        families.put("iron_", List.of("iron_ingot"));
        families.put("stone_", List.of("cobblestone", "blackstone"));
        Map<String, List<String>> items = new LinkedHashMap<>();
        items.put("shears", List.of("iron_ingot"));
        items.put("stone_special", List.of("string"));
        return new RepairTable(families, items);
    }

    @Test
    void aFamilyCoversEveryMaterialItBegins_andAnItemRowWins() {
        RepairTable t = table();
        assertEquals(List.of("iron_ingot"), t.materialsFor("iron_sword"));
        assertEquals(List.of("iron_ingot"), t.materialsFor("iron_chestplate"));
        assertEquals(List.of("cobblestone", "blackstone"), t.materialsFor("stone_spear"));
        assertEquals(List.of("iron_ingot"), t.materialsFor("shears"));
        assertEquals(List.of("string"), t.materialsFor("stone_special"), "an item row wins over its family");
        assertEquals(List.of(), t.materialsFor("bow"), "no row: an empty list");
        assertEquals(List.of(), t.materialsFor("iron"), "the prefix is 'iron_', so 'iron' alone is not in the family");
        assertEquals(List.of(), t.materialsFor(null));
    }

    @Test
    void isMaterial_asksEveryRow() {
        RepairTable t = table();
        assertTrue(t.isMaterial("iron_ingot"));
        assertTrue(t.isMaterial("blackstone"));
        assertTrue(t.isMaterial("string"));
        assertFalse(t.isMaterial("gold_ingot"));
        assertFalse(t.isMaterial(null));
        assertEquals(List.of("iron_ingot", "cobblestone", "blackstone", "string"), List.copyOf(t.allMaterials()));
    }

    @Test
    void theTableIsImmutable() {
        Map<String, List<String>> families = new LinkedHashMap<>();
        families.put("iron_", new java.util.ArrayList<>(List.of("iron_ingot")));
        RepairTable t = new RepairTable(families, Map.of());
        families.get("iron_").add("gold_ingot");
        families.put("gold_", List.of("gold_ingot"));
        assertEquals(List.of("iron_ingot"), t.materialsFor("iron_sword"), "a copy, not the caller's map");
        assertEquals(List.of(), t.materialsFor("gold_sword"));
        assertThrows(UnsupportedOperationException.class, () -> t.families().put("x_", List.of("y")));
        assertThrows(UnsupportedOperationException.class, () -> t.materialsFor("iron_sword").add("x"));
    }

    @Test
    void theConstructorRefusesWhatALoaderMustNotLetThrough() {
        assertThrows(IllegalArgumentException.class, () -> new RepairTable(Map.of(), Map.of()), "no row");
        assertThrows(IllegalArgumentException.class,
                () -> new RepairTable(Map.of("iron", List.of("iron_ingot")), Map.of()), "a prefix without '_'");
        assertThrows(IllegalArgumentException.class,
                () -> new RepairTable(Map.of("_", List.of("iron_ingot")), Map.of()), "an empty prefix");
        assertThrows(IllegalArgumentException.class,
                () -> new RepairTable(Map.of("iron_", List.of()), Map.of()), "no material");
        assertThrows(IllegalArgumentException.class,
                () -> new RepairTable(Map.of(), Map.of("bow", List.of("string", "string"))), "a material twice");
        assertThrows(IllegalArgumentException.class,
                () -> new RepairTable(Map.of(), Map.of("Bow", List.of("string"))), "an upper-case name");
        assertThrows(IllegalArgumentException.class,
                () -> new RepairTable(Map.of(), Map.of("bow", List.of("minecraft:string"))), "a namespaced id");
        Map<String, List<String>> overlap = new LinkedHashMap<>();
        overlap.put("iron_", List.of("iron_ingot"));
        overlap.put("iron_horse_", List.of("leather"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> new RepairTable(overlap, Map.of()));
        assertTrue(e.getMessage().contains("overlap"), e.getMessage());
    }
}
