package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.accessory.AccessorySlotKind;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.AccessoryRegistry;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.paper.accessory.AccessoryVanillaUses;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE MANA NECKLACE (the seat's N1 and N2, 2026-11-30), loaded from the SHIPPED content with the SHIPPED enchants, so a
 * typo in either file reddens here and not at a boot.
 */
class ManaNecklaceContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final Path MAIN = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static Logger capturing(List<String> into) {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return log;
    }

    static EnchantRegistry shippedEnchants() {
        List<String> warnings = new ArrayList<>();
        var weapons = new WeaponLoader(capturing(warnings)).loadAll(CONTENT.resolve("weapons").toFile());
        return EnchantLoader.withWeapons(capturing(warnings), ELEMENTS::contains, weapons::find, false).withTools(ShippedTools.ids())
                .loadAll(CONTENT.resolve("enchants").toFile());
    }

    static AccessoryRegistry shippedAccessories(List<String> warnings) {
        EnchantRegistry enchants = shippedEnchants();
        return new AccessoryLoader(capturing(warnings), 100.0, enchants::find)
                .loadAll(CONTENT.resolve("accessories").toFile(), id -> false);
    }

    @Test
    void n1_bensNecklace_asShipped() {
        List<String> warnings = new ArrayList<>();
        AccessoryRegistry all = shippedAccessories(warnings);
        assertEquals(List.of(), warnings, "every shipped accessory loads");
        assertEquals(10, all.size(), "the eight, the necklace and the Clump of Gold (ls content/accessories/*.yml | wc -l)");
        AccessoryDefinition n = all.find("mana_necklace").orElseThrow();
        assertEquals("Mana Necklace", n.displayName());
        assertEquals(Rarity.COMMON, n.rarity(), "Ben: \"7. Common\"");
        assertEquals("lapis_lazuli", n.material(), "Ben: \"9. Lapis Lazuli material\"");
        assertEquals(AccessorySlotKind.ACCESSORY, n.slot(), "Ben: \"6. Any class\"");
        assertNull(n.accessoryClass());
        assertEquals(Map.of(), n.modifiers(), "Ben: \"3. The enchants are the only thing right now\"");
        // M8 (the seat, 2026-11-30): Mana Battery joins, locked, in column 2 (Ben: "First Column Mana Bank, second Mana
        // Battery"; "only the first column enchant starts"). It was Mana Bank alone until then.
        assertEquals(List.of(new AccessoryEnchant("mana_bank", 1), new AccessoryEnchant("mana_battery", 0)), n.enchants(),
                "Ben: \"It comes with Mana Bank 1 and you can upgrade it to 2 and 3\"");
    }

    @Test
    void n1_manaBankIsUnchanged_sameNumbersStillClassArmor() {
        EnchantDefinition mb = shippedEnchants().find("mana_bank").orElseThrow();
        assertEquals(List.of(10, 20, 30), mb.valueByLevel(), "Ben: \"5. Same numbers\"");
        assertEquals(3, mb.maxLevel());
        assertEquals(EnchantEffect.MAX_MANA, mb.effect());
        assertEquals(GearClass.ARMOR, mb.gearClass(), "armor UNCHANGED: still an armor enchant (its pool, ArmorPoolsTest)");
    }

    @Test
    void n1_theTooltipWhole_atIAndAtIII() {
        EnchantRegistry enchants = shippedEnchants();
        AccessoryDefinition n = shippedAccessories(new ArrayList<>()).find("mana_necklace").orElseThrow();
        List<String> atI = AccessoryLore.build(n, GuaranteedEnchant.minted(n.enchants().get(0)), enchants).stream()
                .map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
        assertEquals(List.of("Mana Bank I", "", "Mana: +10", "",
                "A deep blue stone on a fine chain.", "It holds what you spend.", "", "Common Accessory"), atI);   // 2026-12-20, Artifacts: was "Common Universal Accessory"
        List<String> atIII = AccessoryLore.build(n, io.github.butterflysmp.rpg.core.enchant.EnchantState.guaranteed("mana_bank", 3),
                enchants).stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
        assertEquals("Mana Bank III", atIII.get(0));
        assertEquals("Mana: +30", atIII.get(2));
    }

    /**
     * Ben's "8. Loot only". Revised 2026-12-15 (the seat's loot brief, loot/b-world-drops): until then no loot file
     * existed to name it, and this read "no loot table names it". Ben's list of that day gives it three sources
     * ("Mana Necklace - 20% from desert temple chests. 20% from Buried Treasure chests, 10% from Shipwreck chests."), so
     * the WORLD DROPS (content/loot/world/) now name it, and only they: still no recipe, no cascade source, no smithing.
     */
    @Test
    void n1_lootOnly_noRecipeAndNoLootTableNamesIt() throws IOException {
        int scanned = 0;
        Path world = CONTENT.resolve("loot").resolve("world");
        assertTrue(Files.readString(world.resolve("drops.yml"), StandardCharsets.UTF_8).contains("item: mana_necklace"),
                "the world drops name it (Ben, 2026-12-15)");
        for (String where : List.of("recipes", "loot")) {
            try (Stream<Path> files = Files.walk(CONTENT.resolve(where))) {
                for (Path f : files.filter(p -> p.toString().endsWith(".yml")).filter(p -> !p.startsWith(world)).toList()) {
                    scanned++;
                    assertFalse(Files.readString(f, StandardCharsets.UTF_8).contains("mana_necklace"), f.toString());
                }
            }
        }
        assertFalse(Files.readString(CONTENT.resolve("smithing.yml")).contains("mana_necklace"));
        assertTrue(scanned > 3, "control: the scan read the recipe and loot files (" + scanned + ")");
        // And the definition says so: an accessory is never minted by crafting (A3).
        assertTrue(shippedAccessories(new ArrayList<>()).find("mana_necklace").orElseThrow().craftResult().isEmpty());
    }

    // ---- N2: lapis is not inert, and every use is closed for the necklace ----

    @Test
    void n2_lapisJoinsTheMaterials_withItsReason() {
        assertTrue(AccessoryDefinition.MATERIALS.contains("lapis_lazuli"));
    }

    @Test
    void n2_smithing_anyAccessoryInputEmptiesTheResult_aPlainOneDoesNot() {
        assertFalse(AccessoryVanillaUses.refusesSmithing(false, false, false), "control: plain lapis still trims");
        assertTrue(AccessoryVanillaUses.refusesSmithing(false, false, true), "the necklace as the trim material");
        assertTrue(AccessoryVanillaUses.refusesSmithing(false, true, false));
        assertTrue(AccessoryVanillaUses.refusesSmithing(true, false, false));
        // Mutation: refusesSmithing returns templateIsAccessory || baseIsAccessory (the addition dropped) -> reddens.
    }

    @Test
    void n2_smithing_theListenerAsksForAllThreeInputs_afterTheWeaponUpgrade() throws IOException {
        String src = Files.readString(MAIN.resolve("listener").resolve("RpgListeners.java"), StandardCharsets.UTF_8);
        int at = src.indexOf("public void onAccessorySmithing(");
        assertTrue(at > 0, "the listener exists");
        String head = src.substring(src.lastIndexOf("@EventHandler", at), at);
        assertTrue(head.contains("EventPriority.HIGHEST"), "after onPrepareSmithing (HIGH), which can write an upgrade");
        String body = src.substring(at, src.indexOf("\n    }", at));
        for (String input : List.of("getInputTemplate()", "getInputEquipment()", "getInputMineral()")) {
            assertTrue(body.contains(input), "asks for " + input);
        }
        assertTrue(body.contains("event.setResult(null)"));
    }

    @Test
    void n2_crafting_theGearTestKnowsAccessories_andEveryCraftingSurfaceAsksIt() throws IOException {
        String screen = Files.readString(MAIN.resolve("menu").resolve("CraftMatrixScreen.java"), StandardCharsets.UTF_8);
        String isGear = screen.substring(screen.indexOf("public static boolean isGear("));
        assertTrue(isGear.substring(0, isGear.indexOf("\n    }")).contains("AccessoryItems.accessoryId(item, keys).isPresent()"),
                "blue_dye and lapis_block see the necklace as gear");
        String listeners = Files.readString(MAIN.resolve("listener").resolve("RpgListeners.java"), StandardCharsets.UTF_8);
        assertTrue(listeners.contains("public void onPrepareCraft(PrepareItemCraftEvent event)"), "the 2x2 and the table");
        assertTrue(listeners.contains("public void onCrafterCraft(CrafterCraftEvent event)"), "the crafter");
    }

    @Test
    void n2_theVanillaEnchantingTableNeverOpens_andOursHasNoFuelSlot() throws IOException {
        String listeners = Files.readString(MAIN.resolve("listener").resolve("RpgListeners.java"), StandardCharsets.UTF_8);
        String table = listeners.substring(listeners.indexOf("this.hijackedBlocks = Map.of("));
        assertTrue(table.substring(0, 200).contains("Material.ENCHANTING_TABLE"), "the block opens OUR menu");
        try (Stream<Path> files = Files.walk(Path.of("src", "main", "java"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                assertFalse(Files.readString(f, StandardCharsets.UTF_8).contains(".openEnchanting("),
                        "no code of ours opens a vanilla enchanting menu: " + f);
            }
        }
        String menu = Files.readString(MAIN.resolve("menu").resolve("EnchantMenu.java"), StandardCharsets.UTF_8);
        assertTrue(menu.contains("return Set.of(INPUT_SLOT);"), "one input, the item being enchanted; no fuel slot");
    }
}
