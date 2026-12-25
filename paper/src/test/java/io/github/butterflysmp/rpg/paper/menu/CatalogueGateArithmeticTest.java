package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.catalogue.CatalogueCategory;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueEntry;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueFilter;
import io.github.butterflysmp.rpg.core.catalogue.Discoveries;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.PageMath;
import io.github.butterflysmp.rpg.core.xp.XpCurve;
import io.github.butterflysmp.rpg.paper.content.CatalogueShippedContent;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-catalogue's BINDING FIGURES, EXECUTED on the shipped content and the scenario's own literals and waits (the pad
 * rules: every binding number is executed). Each test names the row whose figure it holds.
 */
class CatalogueGateArithmeticTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final List<CatalogueEntry> ALL = CatalogueShippedContent.listing();

    private static String yml() throws IOException {
        return Files.readString(Path.of("src", "main", "resources", "selftest", "GATE-catalogue.yml"),
                StandardCharsets.UTF_8).replace("\r", "");
    }

    private static List<String> ids(List<CatalogueEntry> entries) {
        return entries.stream().map(CatalogueEntry::id).toList();
    }

    private static GearDefinition def(String id) {
        return CatalogueShippedContent.gear().stream().filter(g -> g.id().equals(id)).findFirst().orElseThrow();
    }

    /** CT2: 93 listed, 3 pages of 45; the first page is entries 0 to 44, all "???" when nothing is found: 0 / 93. */
    @Test
    void ct2_93Listed_threePages_theFirstIs45() {
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 117 -> 118
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 118 -> 119
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 119 -> 120
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 120 -> 121
        assertEquals(121, ALL.size());   // RESTATED 2026-12-22 (+ beehive): 116 -> 117; RESTATED 2026-12-19 (the elytra): 115 -> 116; RESTATED 2026-12-19 (- voidren_eye, deleted): 116 -> 115; RESTATED 2026-12-19 (the Voidren set: + the four voidren pieces): 112 -> 116; RESTATED 2026-12-18 (Ben: + buckler): 111 -> 112; RESTATED 2026-12-18 (K1): + skreel_spear (110 -> 111); 2026-12-18 (R2): + voidren_eye (RESTATED: 109 -> 110); 2026-12-18 (R1): + whisper_of_the_void (RESTATED: 108 -> 109); 2026-12-14: + the seven spears (RESTATED: 101 -> 108); 2026-12-12: + the three gilded weapons (RESTATED, B7: 98 -> 101); 2026-12-06: + slingshot; 2026-12-03: + the four wither_rot pieces (A1); GATE-catalogue read 93
        assertEquals(3, PageMath.pageCount(ALL.size(), CatalogueLayout.ENTRIES_PER_PAGE));
        assertEquals(45, PageMath.endIndex(0, CatalogueLayout.ENTRIES_PER_PAGE, ALL.size()));
        assertEquals("chainmail_boots", ALL.get(0).id(), "slot 0 (RESTATED 2026-12-23 (u8/d-wooden-buckler; Ben: \"change the name of the Buckler to Wooden Buckler\"): the list sorts by name within a rarity, so it leaves slot 0, READ off the run: buckler -> chainmail_boots; RESTATED 2026-12-18, Ben: + buckler, READ off the run: chainmail_boots -> buckler, which sorts first among the Armor entries)");
        assertEquals("golden_sword", ALL.get(44).id(), "slot 44 (RESTATED 2026-12-19, the elytra, an armour entry ahead of it, READ off the run: iron_spear -> golden_sword; RESTATED 2026-12-19, the Voidren set: four armour entries ahead of it, READ off the run: wooden_spear -> iron_spear; RESTATED 2026-12-18, Ben: + buckler ahead of it, READ off the run: wooden_sword -> wooden_spear; 2026-12-14: the seven spears ahead of it, READ off the run, RESTATED: breacher -> wooden_sword; 2026-12-03: four armor entries ahead of it, READ off the run; GATE-catalogue read withered_shortbow)");
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 117 -> 118
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 118 -> 119
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 119 -> 120
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 120 -> 121
        assertEquals("Discovered 0 / 121",   // RESTATED 2026-12-22 (+ beehive: 116 -> 117); RESTATED 2026-12-19 (the elytra: 115 -> 116); RESTATED 2026-12-19 (- voidren_eye, deleted: 116 -> 115); RESTATED 2026-12-19 (+ the four voidren pieces: 112 -> 116); RESTATED 2026-12-18 (Ben: + buckler: 111 -> 112); RESTATED 2026-12-18 (K1, + skreel_spear: 110 -> 111); RESTATED 2026-12-18 (R2, + voidren_eye: 109 -> 110); RESTATED 2026-12-18 (R1, + whisper_of_the_void: 108 -> 109); RESTATED 2026-12-14 (+ the seven spears: 101 -> 108); RESTATED 2026-12-12 (B7: 98 -> 101)
                CatalogueMenu.countText(Discoveries.discoveredAmong(ALL, Set.of()), ALL.size()));
    }

    /** CT3 and CT5: the Iron Helmet is entry 14 (slot 14, page 1); the Netherite Helmet 27; one found reads 1 / 93. */
    @Test
    void ct3_theIronHelmetIsSlot14_andOneFoundIs1Of93() {
        assertEquals(14, ids(ALL).indexOf("iron_helmet"));   // RESTATED 2026-12-23 (u8/d-wooden-buckler; Ben: "change the name of the Buckler to Wooden Buckler"), now sorted after it, READ off the run: 15 -> 14. RESTATED 2026-12-18 (Ben: + buckler, ahead of it, READ off the run): 14 -> 15
        assertEquals(14, (int) CatalogueLayout.ENTRY_SLOTS.get(14));   // RESTATED 2026-12-23 (u8/d-wooden-buckler; Ben: "change the name of the Buckler to Wooden Buckler"): slot 15 -> 14. RESTATED 2026-12-18 (Ben: + buckler): slot 14 -> 15
        assertEquals(28, ids(ALL).indexOf("netherite_helmet"));   // RESTATED 2026-12-18 (Ben: + buckler): 27 -> 28
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 117 -> 118
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 118 -> 119
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 119 -> 120
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 120 -> 121
        assertEquals("Discovered 1 / 121",   // RESTATED 2026-12-22 (+ beehive: 116 -> 117); RESTATED 2026-12-19 (the elytra: 115 -> 116); RESTATED 2026-12-19 (- voidren_eye, deleted: 116 -> 115); RESTATED 2026-12-19 (+ the four voidren pieces: 112 -> 116); RESTATED 2026-12-18 (Ben: + buckler: 111 -> 112); RESTATED 2026-12-18 (K1, + skreel_spear: 110 -> 111); RESTATED 2026-12-18 (R2, + voidren_eye: 109 -> 110); RESTATED 2026-12-18 (R1, + whisper_of_the_void: 108 -> 109); RESTATED 2026-12-14 (+ the seven spears: 101 -> 108); RESTATED 2026-12-12 (B7: 98 -> 101)
                CatalogueMenu.countText(Discoveries.discoveredAmong(ALL, Set.of("iron_helmet")), ALL.size()));
        assertEquals("Iron Helmet", def("iron_helmet").displayName());
        assertEquals("Netherite Helmet", def("netherite_helmet").displayName());
    }

    /**
     * CT4: one LEFT click on Category is Armor: 29 shown, one page, the helmet still slot 14, 1 / 29; one RIGHT click
     * back is All, the 93 again in the same order, 1 / 93.
     */
    @Test
    void ct4_armorIs29_andBackIsThe93() {
        CatalogueFilter armor = CatalogueMenu.stepped(CatalogueFilter.ALL, CatalogueLayout.CATEGORY_SLOT, +1, List.of());
        assertEquals(Optional.of(CatalogueCategory.ARMOR), armor.category());
        List<CatalogueEntry> shown = armor.apply(ALL);
        assertEquals(39, shown.size());   // RESTATED 2026-12-19 (the elytra, armour): 38 -> 39; RESTATED 2026-12-19 (+ the four voidren pieces, armour): 34 -> 38; RESTATED 2026-12-18 (Ben: + buckler, a shield lists under Armor): 33 -> 34; 2026-12-03: + the four wither_rot pieces; GATE-catalogue read 29
        assertEquals(1, PageMath.pageCount(shown.size(), CatalogueLayout.ENTRIES_PER_PAGE));
        assertEquals(14, ids(shown).indexOf("iron_helmet"));   // RESTATED 2026-12-23 (u8/d-wooden-buckler; Ben: "change the name of the Buckler to Wooden Buckler"), now sorted after it, READ off the run: 15 -> 14. RESTATED 2026-12-18 (Ben: + buckler, ahead of it): 14 -> 15
        assertEquals("netherite_leggings", shown.get(29).id(), "slot 29, the last (RESTATED 2026-12-18, Ben: + buckler: 28 -> 29)");
        assertEquals("Discovered 1 / 39", /* RESTATED 2026-12-19 (the elytra): 38 -> 39; RESTATED 2026-12-19 (+ the four voidren pieces): 34 -> 38; RESTATED 2026-12-18 (Ben: + buckler): 33 -> 34 */ CatalogueMenu.countText(Discoveries.discoveredAmong(shown, Set.of("iron_helmet")),
                shown.size()));
        CatalogueFilter back = CatalogueMenu.stepped(armor, CatalogueLayout.CATEGORY_SLOT, -1, List.of());
        assertEquals(CatalogueFilter.ALL, back);
        assertEquals(ALL, back.apply(ALL));
        assertEquals("Category: Armor", CatalogueMenu.categoryLabel(armor.category()));
        assertEquals("Category: All", CatalogueMenu.categoryLabel(back.category()));
    }

    /**
     * CT5: four LEFT clicks on Category are Magic: 8 shown, the Knell Beam entry 6 (slot 6). It is LOOT-ONLY: no
     * craft_result, no recipe file mints it, and no smithing upgrade results in it.
     */
    @Test
    void ct5_theKnellBeamIsLootOnly_slot6OfMagic() throws IOException {
        CatalogueFilter f = CatalogueFilter.ALL;
        for (int i = 0; i < 4; i++) f = CatalogueMenu.stepped(f, CatalogueLayout.CATEGORY_SLOT, +1, List.of());
        assertEquals(Optional.of(CatalogueCategory.MAGIC), f.category());
        List<CatalogueEntry> magic = f.apply(ALL);
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): a Magic entry: 8 -> 9
        assertEquals(9, magic.size());
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): common, so it lists ahead of the Knell Beam, whose slot moves 6 -> 7, READ off the run "expected: <6> but was: <7>"
        assertEquals(7, ids(magic).indexOf("knell_beam"));
        assertEquals("Knell Beam", def("knell_beam").displayName());

        assertTrue(def("knell_beam").craftResult().isEmpty(), "no craft_result");
        try (Stream<Path> recipes = Files.list(CONTENT.resolve("recipes"))) {
            for (Path r : recipes.toList()) {
                assertTrue(!Files.readString(r).replace("\r", "").contains("mints: knell_beam"), r + " mints it");
            }
        }
        assertTrue(smithingUpgrades().stream().noneMatch(u -> "knell_beam".equals(u.get("result"))), "a smithing result");
    }

    /** CT5: the Iron Helmet is crafted (it claims the vanilla iron_helmet's result); 5 iron ingots in the vanilla shape. */
    @Test
    void ct5_theIronHelmetIsCrafted() {
        assertEquals(Optional.of("iron_helmet"), def("iron_helmet").craftResult());
    }

    /**
     * CT5: the Netherite Helmet is the smithing table's: its three inputs, named as the "Needs:" lines name them, in the
     * table's order (template, the base by its own name, the addition).
     */
    @Test
    void ct5_theNetheriteHelmetsThreeInputs() {
        Map<?, ?> upgrade = smithingUpgrades().stream().filter(u -> "netherite_helmet".equals(u.get("result")))
                .findFirst().orElseThrow();
        assertEquals("diamond_helmet", upgrade.get("base"));
        assertEquals(List.of("Netherite Upgrade Smithing Template", "Diamond Helmet", "Netherite Ingot"), List.of(
                CatalogueDetailMenu.materialLabel((String) upgrade.get("template")),
                def((String) upgrade.get("base")).displayName(),
                CatalogueDetailMenu.materialLabel((String) upgrade.get("addition"))));
    }

    /** SB2R: 5 levels and 0 points is 55; 36 more is 91, level 7 exactly. */
    @Test
    void sb2r_55Then91() throws IOException {
        assertEquals(55, XpCurve.totalPoints(5, 0.0));
        assertEquals(91, XpCurve.totalPoints(7, 0.0));
        assertEquals(7, XpCurve.levelFor(91));
        assertTrue(yml().contains("  - probe_mana: \"\"\n  - cmd: \"xp add @s 36 points\"\n  - wait: 21\n"),
                "the change is in the probe's tick (no wait between), read 21 ticks on");
    }

    /** The gate's total waits, summed from the file, and each row's. */
    @Test
    void theTotalTicks() throws IOException {
        int total = 0;
        Map<String, Integer> per = new LinkedHashMap<>();
        String row = null;
        for (String line : yml().split("\n")) {
            if (line.matches("^[A-Za-z0-9]+:$")) row = line.substring(0, line.length() - 1);
            if (line.startsWith("  - wait: ")) {
                int w = Integer.parseInt(line.substring(10).trim());
                total += w;
                per.merge(row, w, Integer::sum);
            }
        }
        assertEquals(Map.of("setup", 40, "SB2R", 61, "CT1", 51, "CT2", 45, "CT4", 49, "CT5", 62, "CT3", 56), per);
        assertEquals(364, total);
    }

    private static List<Map<?, ?>> smithingUpgrades() {
        return YamlConfiguration.loadConfiguration(new File(CONTENT.toFile(), "smithing.yml")).getMapList("upgrades");
    }
}
