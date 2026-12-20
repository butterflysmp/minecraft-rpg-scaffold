package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolKind;
import io.github.butterflysmp.rpg.paper.content.CatalogueShippedContent;
import io.github.butterflysmp.rpg.paper.weapon.GearLore;
import io.github.butterflysmp.rpg.paper.weapon.RarityColors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F3 (Ben, 2026-12-03: "Rarity represented in the unknown items. Change the color of the dye to match the rarity and make
 * sure the description shows the rarity [and] type of item"). Each test names its rule. Held by unit tests: no gate row.
 */
class CatalogueRarityDyeTest {

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    /** Every rarity has a dye, never gray, and no two share one. */
    @Test
    void everyRarityHasItsOwnDye_noneGray() {
        Set<Material> seen = new HashSet<>();
        for (Rarity r : Rarity.values()) {
            Material dye = CatalogueMenu.undiscoveredDye(r);
            assertTrue(dye.name().endsWith("_DYE"), r + ": a dye, " + dye);
            assertNotEquals(Material.GRAY_DYE, dye, r + " falls back to gray");
            assertNotEquals(Material.LIGHT_GRAY_DYE, dye, r + " falls back to gray");
            assertTrue(seen.add(dye), r + " shares " + dye);
        }
    }

    /**
     * EXECUTED, not chosen by eye: each rarity's dye is the one whose colour is nearest, by RGB distance, the colour the
     * game gives that rarity's name ({@code RarityColors}). The table it prints is the report's.
     */
    @Test
    void eachDye_isTheNearestToItsRaritysNameColour() {
        Map<Rarity, String> table = new LinkedHashMap<>();
        for (Rarity r : Rarity.values()) {
            int c = RarityColors.of(r).value();
            DyeColor best = null;
            long bestD = Long.MAX_VALUE;
            for (DyeColor d : DyeColor.values()) {
                int x = d.getColor().asRGB();
                long dr = ((c >> 16) & 255) - ((x >> 16) & 255), dg = ((c >> 8) & 255) - ((x >> 8) & 255), db = (c & 255) - (x & 255);
                long dist = dr * dr + dg * dg + db * db;
                if (dist < bestD) { bestD = dist; best = d; }
            }
            assertEquals(Material.valueOf(best.name() + "_DYE"), CatalogueMenu.undiscoveredDye(r), r.name());
            table.put(r, String.format("%06X", c) + " -> " + best + " (" + bestD + ")");
        }
        System.out.println("RARITY DYES " + table);
    }

    /** The lore: the item's own footer line, by the one writer, then "Undiscovered"; nothing else. */
    @Test
    void theLore_isTheItemsOwnFooter_thenUndiscovered() {
        for (Rarity r : Rarity.values()) {
            GearDefinition pick = new ToolDefinition("t_" + r, "Secret Name", r, "iron_pickaxe", ToolKind.PICKAXE, List.of());
            List<Component> lore = CatalogueMenu.undiscoveredLore(Optional.of(pick));
            assertEquals(2, lore.size(), r + ": the footer and Undiscovered, nothing else");
            assertEquals(GearLore.footerLine(pick), lore.get(0), r + ": the footer, the one writer's");
            assertEquals(GearLore.titleCase(r.name()) + " Pickaxe", plain(lore.get(0)), r + ": rarity and type");
            assertEquals(RarityColors.of(r), lore.get(0).color(), r + ": in its rarity's colour");
            assertEquals("Undiscovered", plain(lore.get(1)));
            assertTrue(lore.stream().noneMatch(l -> plain(l).contains("Secret Name")), r + ": the name is not revealed");
        }
    }

    /**
     * THE ONE WRITER: the entry's footer is the LAST line the item's own tooltip writer appends
     * ({@code GearLore.appendRarityFooter(lore, gear)}), for every shipped definition.
     */
    @Test
    void theFooter_isTheLastLineTheTooltipWriterAppends_forEveryShippedItem() {
        for (GearDefinition g : CatalogueShippedContent.gear()) {
            List<Component> tooltip = new ArrayList<>();
            GearLore.appendRarityFooter(tooltip, g);
            assertEquals(tooltip.getLast(), GearLore.footerLine(g), g.id());
        }
    }

    /**
     * THE FOOTER AS IT READS TODAY, for the seven kinds the seat named (READ: GearLore.footerNoun; Ben's examples were
     * "Uncommon Ranger Weapon" and "Legendary Chestplate"). Unchanged by F3: the footer is every tooltip in the game.
     */
    @Test
    void theFooterForTheSevenKinds_asItReadsToday() {
        Map<String, String> read = new LinkedHashMap<>();
        for (String id : List.of("boltor", "knell_beam", "bone_whistle", "iron_chestplate", "shield", "iron_pickaxe",
                "healing_tome")) {
            GearDefinition g = CatalogueShippedContent.gear().stream().filter(d -> d.id().equals(id)).findFirst().orElseThrow();
            read.put(id, plain(GearLore.footerLine(g)));
        }
        System.out.println("FOOTERS " + read);
        assertEquals("Uncommon Ranged Weapon", read.get("boltor"), "a ranger weapon: 'Ranged', not Ben's 'Ranger'");
        assertEquals("Epic Magic Weapon", read.get("knell_beam"));
        assertEquals("Common Summoner Weapon", read.get("bone_whistle"));
        assertEquals("Common Chestplate", read.get("iron_chestplate"));
        assertEquals("Common Shield", read.get("shield"));
        assertEquals("Common Pickaxe", read.get("iron_pickaxe"));
        // O3 (the seat, 2026-12-12): an accessory's footer names its class and type; it read "Rare Accessory" until then.
        assertEquals("Rare Artifact", read.get("healing_tome"));   // 2026-12-20, Artifacts: was "Rare Mage Tome"
    }
}
