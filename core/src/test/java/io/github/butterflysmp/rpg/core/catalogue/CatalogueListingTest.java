package io.github.butterflysmp.rpg.core.catalogue;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.accessory.AccessorySlotKind;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.accessory.AccessoryType;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.ShieldDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolKind;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K1, THE LISTING (the seat's brief, 2026-12-03). Each test names the rule it holds. The count over the SHIPPED content
 * is {@code CatalogueShippedContentTest} in paper, because only paper's loaders read the files.
 */
class CatalogueListingTest {

    // --- fixtures: one of each kind, built the way the loaders build them ------------------------------------------

    static WeaponDefinition weapon(String id, String name, Rarity rarity, WeaponClass cls, String element) {
        return new WeaponDefinition(id, name, element, rarity, cls, "iron_sword", 10.0, 1.6, 0.0, 0, 0,
                List.of(new TriggerBinding("left_click", new AbilityDefinition(id + "/left_click", id, element, 0,
                        null, null, List.of(), List.of()))),
                List.of(), Optional.empty(), false);
    }

    static ArmorDefinition armor(String id, String name, Rarity rarity) {
        return new ArmorDefinition(id, name, rarity, "iron_helmet", ArmorSlot.HEAD, 5, List.of());
    }

    static ShieldDefinition shield(String id, String name, Rarity rarity) {
        return new ShieldDefinition(id, name, rarity, "shield", 0.35, List.of());
    }

    static ToolDefinition tool(String id, String name, Rarity rarity) {
        return new ToolDefinition(id, name, rarity, "iron_pickaxe", ToolKind.PICKAXE, List.of());
    }

    static AccessoryDefinition accessory(String id, String name, Rarity rarity, boolean devItem) {
        return new AccessoryDefinition(id, name, rarity, "echo_shard", AccessorySlotKind.ACCESSORY, null, null,
                Map.of(AccessoryStat.DEFENSE, 3.0), List.of(), List.of(), devItem);
    }

    static AccessoryDefinition classAccessory(String id, String name, AccessoryType type) {
        return new AccessoryDefinition(id, name, Rarity.RARE, "shulker_shell", AccessorySlotKind.ARTIFACT,
                type.weaponClass(), type, Map.of(AccessoryStat.CLASS_DAMAGE, 3.0), List.of());
    }

    private static CatalogueEntry only(GearDefinition def) {
        List<CatalogueEntry> listed = CatalogueListing.of(List.of(def));
        assertEquals(1, listed.size(), "one definition, one line");
        return listed.get(0);
    }

    // --- the seven categories, derived ---------------------------------------------------------------------------

    /** Armor pieces and shields are Armor; a weapon is its class's category; an accessory, Accessory; a tool, Tool. */
    @Test
    void eachKindLandsInItsCategory_derivedNeverTyped() {
        assertEquals(CatalogueCategory.ARMOR, only(armor("a", "A", Rarity.COMMON)).category(), "armor piece");
        assertEquals(CatalogueCategory.ARMOR, only(shield("s", "S", Rarity.COMMON)).category(), "shield");
        assertEquals(CatalogueCategory.MELEE, only(weapon("w1", "W", Rarity.COMMON, WeaponClass.MELEE, "kinetic")).category());
        assertEquals(CatalogueCategory.RANGED, only(weapon("w2", "W", Rarity.COMMON, WeaponClass.RANGER, "kinetic")).category());
        assertEquals(CatalogueCategory.MAGIC, only(weapon("w3", "W", Rarity.COMMON, WeaponClass.MAGE, "fire")).category());
        assertEquals(CatalogueCategory.SUMMON, only(weapon("w4", "W", Rarity.COMMON, WeaponClass.SUMMONER, "nature")).category());
        assertEquals(CatalogueCategory.ACCESSORY, only(accessory("u", "U", Rarity.COMMON, false)).category());
        assertEquals(CatalogueCategory.TOOL, only(tool("t", "T", Rarity.COMMON)).category());
    }

    /** The seven, in the old game's order: Armor, Melee, Ranged, Magic, Summon, Accessory, Tool. */
    @Test
    void theSevenCategories_inTheOldGamesOrder() {
        assertEquals(List.of("Armor", "Melee", "Ranged", "Magic", "Summon", "Accessory", "Tool"),
                java.util.Arrays.stream(CatalogueCategory.values()).map(CatalogueCategory::label).toList());
    }

    // --- dev items -----------------------------------------------------------------------------------------------

    /** A dev item is never listed; the same accessory unmarked is. */
    @Test
    void aDevItemIsNeverListed() {
        List<CatalogueEntry> listed = CatalogueListing.of(List.of(
                accessory("dev_charm", "Dev Charm", Rarity.COMMON, true),
                accessory("real_charm", "Real Charm", Rarity.COMMON, false)));
        assertEquals(List.of("real_charm"), listed.stream().map(CatalogueEntry::id).toList());
    }

    /** S11 (2026-12-06): a WEAPON marked dev_item is never listed either; the same weapon unmarked is. */
    @Test
    void aDevWeaponIsNeverListed() {
        WeaponDefinition plain = weapon("real_bow", "Real Bow", Rarity.COMMON, WeaponClass.RANGER, "kinetic");
        WeaponDefinition dev = new WeaponDefinition("dev_bow", "Dev Bow", "kinetic", Rarity.COMMON, WeaponClass.RANGER,
                "iron_sword", 10.0, 1.6, 0.0, 0, 0, plain.triggers(), List.of(), Optional.empty(), false, null, 0.0, 0.0,
                Optional.empty(), true);
        List<CatalogueEntry> listed = CatalogueListing.of(List.of(dev, plain));
        assertEquals(List.of("real_bow"), listed.stream().map(CatalogueEntry::id).toList());
        assertTrue(CatalogueListing.isDevItem(dev));
        assertFalse(CatalogueListing.isDevItem(plain), "the control: unmarked, listed");
    }

    // --- the order ----------------------------------------------------------------------------------------------

    /**
     * Category first, then rarity ascending, then name ignoring case, then id. The fixture is built so each key, on its
     * own, would give a different order: the Armor RARE "Alpha" sorts after the Armor COMMON "zeta" (rarity before
     * name), every Armor line before the Melee COMMON "Aardvark" (category before rarity and name), "apple" before
     * "Banana" (case ignored), and the two "Twin" lines by id.
     */
    @Test
    void theOrder_categoryThenRarityThenNameThenId() {
        List<CatalogueEntry> listed = CatalogueListing.of(List.of(
                weapon("m1", "Aardvark", Rarity.COMMON, WeaponClass.MELEE, "kinetic"),
                armor("a_rare", "Alpha", Rarity.RARE),
                armor("a_zeta", "zeta", Rarity.COMMON),
                armor("a_banana", "Banana", Rarity.COMMON),
                armor("a_apple", "apple", Rarity.COMMON),
                tool("t_twin_b", "Twin", Rarity.COMMON),
                tool("t_twin_a", "Twin", Rarity.COMMON)));
        assertEquals(List.of("a_apple", "a_banana", "a_zeta", "a_rare", "m1", "t_twin_a", "t_twin_b"),
                listed.stream().map(CatalogueEntry::id).toList());
    }

    // --- class and element, as each kind declares them ------------------------------------------------------------

    /**
     * READ 2026-12-03: a weapon declares a class and an element; a class accessory declares a class and no element; a
     * universal accessory, armor, a shield and a tool declare neither. (Since the Artifact rename of 2026-12-20 those are
     * an Artifact and an accessory. An Artifact's definition still declares its class, which now gates nothing.)
     */
    @Test
    void classAndElement_asEachKindDeclaresThem() {
        CatalogueEntry w = only(weapon("w", "W", Rarity.COMMON, WeaponClass.MAGE, "fire"));
        assertEquals(Optional.of(WeaponClass.MAGE), w.gearClass());
        assertEquals(Optional.of("fire"), w.element());

        CatalogueEntry tome = only(classAccessory("tome", "Tome", AccessoryType.TOME));
        assertEquals(Optional.of(WeaponClass.MAGE), tome.gearClass(), "a class accessory declares its class");
        assertEquals(Optional.empty(), tome.element(), "and no element");

        for (GearDefinition none : List.<GearDefinition>of(accessory("u", "U", Rarity.COMMON, false),
                armor("a", "A", Rarity.COMMON), shield("s", "S", Rarity.COMMON), tool("t", "T", Rarity.COMMON))) {
            CatalogueEntry e = only(none);
            assertEquals(Optional.empty(), e.gearClass(), none.id() + " declares no class");
            assertEquals(Optional.empty(), e.element(), none.id() + " declares no element");
        }
    }

    /** The line carries the definition's own id, name and rarity, unchanged. */
    @Test
    void theLineCarriesIdNameAndRarityAsAuthored() {
        CatalogueEntry e = only(weapon("knell_beam", "Knell Beam", Rarity.EPIC, WeaponClass.MAGE, "void"));
        assertEquals("knell_beam", e.id());
        assertEquals("Knell Beam", e.name());
        assertEquals(Rarity.EPIC, e.rarity());
        assertTrue(CatalogueListing.of(List.of()).isEmpty(), "nothing declared, nothing listed");
    }
}
