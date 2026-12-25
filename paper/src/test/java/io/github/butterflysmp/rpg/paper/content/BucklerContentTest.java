package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.recipe.RecipeDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArrivalClaims;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.ShieldDefinition;
import io.github.butterflysmp.rpg.core.weapon.ShieldRegistry;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE BUCKLER AS SHIPPED (Ben, 2026-12-18: "I'd like to add a new shield called the Buckler Common Shield"; asked how it
 * differs from the Shield, "Same as the Shield"; asked where it comes from, "No source yet").
 * <ul>
 *   <li>every authored value, loaded by the real loader;</li>
 *   <li>A VANILLA SHIELD STILL BECOMES THE PLAIN SHIELD, by craft and on arrival, with the Buckler loaded beside it: both
 *       lookups are keyed on {@code craft_result}, and the Buckler makes no claim;</li>
 *   <li>no source: no recipe mints it, and no world drop, loot table or smithing row names it.</li>
 * </ul>
 */
class BucklerContentTest {

    private static ShieldRegistry shields() {
        return new ShieldLoader(WitherRotContentTest.quiet()).loadAll(WitherRotContentTest.content("shields"));
    }

    @Test
    void theBucklerAsAuthored() {
        ShieldDefinition b = shields().find("buckler").orElseThrow();
        ShieldDefinition s = shields().find("shield").orElseThrow();
        // RESTATED 2026-12-23 (u8/d-wooden-buckler; Ben: "change the name of the Buckler to Wooden Buckler"): was "Buckler".
        assertEquals("Wooden Buckler", b.displayName(), "Ben");
        assertEquals(Rarity.COMMON, b.rarity(), "Ben");
        assertEquals("shield", b.material(), "the only vanilla item that blocks");
        assertEquals(s.blockDr(), b.blockDr(), 0.0, "Ben: \"Same as the Shield\"");
        assertEquals(0.35, b.blockDr(), 0.0, "the control: the Shield's own figure, so the two cannot both drift");
        assertEquals(List.of(), b.flavor(), "FLAIR LINES ARE BEN'S ALONE: none");
        assertEquals(Optional.empty(), b.craftResult(), "Ben: \"No source yet\"; and the claim on shield is the Shield's");
        // Mutation: give buckler.yml craft_result: shield -> reddens here, and in the two tests below.
    }

    /** Question A of the brief: the plugin's own steps over the shipped gear, as ToolsAndShieldArriveContentTest builds them. */
    @Test
    void aVanillaShieldStillBecomesThePlainShield_byCraftAndOnArrival() {
        Logger log = WitherRotContentTest.quiet();
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(WitherRotContentTest.content("weapons"));
        ToolRegistry tools = new ToolLoader(log).loadAll(WitherRotContentTest.content("tools"));
        var armor = WitherRotContentTest.armor();
        ShieldRegistry shields = shields();
        assertTrue(shields.find("buckler").isPresent(), "the control: the Buckler IS loaded beside the Shield");
        var recipes = new RecipeLoader(log).loadAll(WitherRotContentTest.content("recipes"));
        SmithingUpgrades smithing = new SmithingLoader(log, id -> weapons.find(id).isPresent(),
                id -> tools.find(id).isPresent(), SmithingToolsLoaderTest.armorSlots(armor), name -> true)
                .load(WitherRotContentTest.content("smithing.yml"));
        List<GearDefinition> gear = new ArrayList<>();
        gear.addAll(weapons.all());
        gear.addAll(shields.all());
        gear.addAll(armor.all());
        gear.addAll(tools.all());
        List<String> problems = new ArrayList<>();
        CraftResultIndex crafts = CraftResultIndex.build(gear, recipes.all(), problems::add, definition -> false);
        ArrivalClaims arrivals = ArrivalClaims.build(gear, crafts, smithing, problems::add);

        assertEquals(List.of(), problems, "no contested claim: the Buckler claims nothing");
        assertEquals("shield", crafts.forResult("shield").orElseThrow().id(), "mint on craft: a crafted shield is the Shield");
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "shield"), arrivals.decide(false, "shield"),
                "convert on arrival: a plain vanilla shield is the Shield");
        for (RecipeDefinition r : recipes.all()) {
            assertFalse(r.mints().equals("buckler"), "recipe '" + r.id() + "' mints the Buckler: Ben said no source yet");
        }
        assertTrue(recipes.all().size() > 0, "the control: the recipe walk had recipes to walk");
    }

    /**
     * Why a second claim would not hand anyone a Buckler: CraftResultIndex DROPS a contested result, so neither mints and
     * every vanilla shield stays vanilla. The fail-safe direction, held here so the header of buckler.yml is not prose alone.
     */
    @Test
    void aSecondClaimOnShieldWouldMintNeither() {
        ShieldDefinition s = shields().find("shield").orElseThrow();
        ShieldDefinition claiming = new ShieldDefinition("buckler", "Buckler", Rarity.COMMON, "shield", 0.35, List.of(),
                Optional.of("shield"));
        List<String> problems = new ArrayList<>();
        CraftResultIndex crafts = CraftResultIndex.build(List.of(s, claiming), List.of(), problems::add);
        assertEquals(Optional.empty(), crafts.forResult("shield"));
        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).startsWith("Refusing craft_result 'shield'"), problems.get(0));
    }

    /** No source (Ben: "No source yet"): no loot table, world drop or smithing row names it. */
    @Test
    void noLootTableWorldDropOrSmithingRowNamesIt() throws IOException {
        List<File> files = new ArrayList<>();
        files.add(WitherRotContentTest.content("loot/cascade.yml"));
        files.add(WitherRotContentTest.content("loot/world/drops.yml"));
        files.add(WitherRotContentTest.content("smithing.yml"));
        for (File f : files) {
            assertTrue(f.isFile(), "the control: " + f + " exists");
            String text = Files.readString(f.toPath(), StandardCharsets.UTF_8);
            assertFalse(text.contains("buckler"), f + " names the Buckler");
        }
        // The control: the same read finds what each file does name.
        assertTrue(Files.readString(files.get(0).toPath(), StandardCharsets.UTF_8).contains("skreel_spear"));
        assertTrue(Files.readString(files.get(1).toPath(), StandardCharsets.UTF_8).contains("bone_club"));
        assertTrue(Files.readString(files.get(2).toPath(), StandardCharsets.UTF_8).contains("netherite_sword"));
    }
}
