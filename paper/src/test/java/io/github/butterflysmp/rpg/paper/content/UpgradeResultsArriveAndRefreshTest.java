package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.recipe.RecipeRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArrivalClaims;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.CraftResultToken;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RULING P and RULING A (the seat's addendum 1 to the tools brief, 2026-12-02), over the SHIPPED smithing.yml's rows, never a
 * typed list:
 * <ul>
 *   <li><b>P:</b> every upgrade's RESULT claims arrival for its material, whatever its kind, so a plain netherite pickaxe or
 *       chestplate reaching a player converts by the path the plain netherite sword takes
 *       ({@code RpgListeners.onInventorySlotChange} → {@code convertArrival} → {@code ArrivalConverter.convert}).</li>
 *   <li><b>A:</b> every armor row's result is a netherite piece of the base's slot on the netherite material, so the
 *       existing refresh (which re-mints by the restamped {@code armor_id}) leaves an upgraded piece netherite.</li>
 * </ul>
 */
class UpgradeResultsArriveAndRefreshTest {

    private static Logger quiet() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return log;
    }

    private static File content(String name) {
        return Path.of("src", "main", "resources", "content", name).toFile();
    }

    private record Shipped(List<GearDefinition> gear, SmithingUpgrades upgrades, ArrivalClaims arrivals, ArmorRegistry armor) {
        Optional<GearDefinition> find(String id) {
            return gear.stream().filter(g -> g.id().equals(id)).findFirst();
        }
    }

    /** The plugin's own steps over the real content, in its order (BootCountLinesTest's shape). */
    private static Shipped shipped() {
        Logger log = quiet();
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(content("weapons"));
        ToolRegistry tools = new ToolLoader(log).loadAll(content("tools"));
        ArmorRegistry armor = new ArmorLoader(log).loadAll(content("armor"));
        RecipeRegistry recipes = new RecipeLoader(log).loadAll(content("recipes"));
        SmithingUpgrades upgrades = new SmithingLoader(log, id -> weapons.find(id).isPresent(), id -> tools.find(id).isPresent(),
                SmithingToolsLoaderTest.armorSlots(armor), name -> true).load(content("smithing.yml"));
        List<GearDefinition> gear = new ArrayList<>();
        gear.addAll(weapons.all());
        gear.addAll(new ShieldLoader(log).loadAll(content("shields")).all());
        gear.addAll(armor.all());
        gear.addAll(tools.all());
        CraftResultIndex crafts = CraftResultIndex.build(gear, recipes.all(), log::warning, definition -> false);
        List<String> problems = new ArrayList<>();
        ArrivalClaims arrivals = ArrivalClaims.build(gear, crafts, upgrades, problems::add);
        assertEquals(List.of(), problems, "no contested arrival claim");
        return new Shipped(gear, upgrades, arrivals, armor);
    }

    @Test
    void p_everyUpgradesResult_claimsArrivalForItsMaterial_andATaggedItemIsLeft() {
        Shipped s = shipped();
        assertEquals(10, s.upgrades().size(), "the control: the sword, the spear (2026-12-14, RESTATED: 9 -> 10), four tools, four armor pieces");
        int kinds = 0;
        for (SmithingUpgrades.Upgrade u : s.upgrades().all()) {
            GearDefinition result = s.find(u.result()).orElseThrow(() -> new AssertionError(u.result()));
            String material = CraftResultToken.token(result.material());
            assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, u.result()), s.arrivals().decide(false, material),
                    u.result() + ": a plain one converts");
            assertEquals(ArrivalClaims.Kind.LEAVE_TAGGED, s.arrivals().decide(true, material).kind(), u.result());
            kinds++;
        }
        assertEquals(10, kinds);   // 2026-12-14: + the spear (RESTATED: 9 -> 10)
        // Mutation: the upgrade loop over WEAPONS only (the old rule) -> the eight tool and armor rows red.
    }

    @Test
    void a_everyArmorRowsResult_isTheBasesSlot_onTheNetheriteMaterial_soARefreshKeepsItNetherite() throws IOException {
        Shipped s = shipped();
        int armorRows = 0;
        for (SmithingUpgrades.Upgrade u : s.upgrades().all()) {
            Optional<ArmorDefinition> base = s.armor().find(u.base());
            if (base.isEmpty()) continue;
            armorRows++;
            ArmorDefinition result = s.armor().find(u.result()).orElseThrow();
            assertEquals(base.get().slot(), result.slot(), u.result());
            assertEquals(u.result(), result.material(), "the refresh re-mints " + u.result() + " on its own material");
            assertTrue(result.material().startsWith("netherite_"), u.result());
        }
        assertEquals(4, armorRows, "the control: the four armor rows were walked");
        // The refresh reaches armor by its armor_id (READ, GearRefresher.refresh), and the upgrade restamps that id to the
        // result's (SmithingToolsSourceTest), so the id the refresh reads is the netherite piece's.
        String refresher = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/weapon/GearRefresher.java"));
        assertTrue(refresher.contains("rebuilt = rebuild(item, keys.armorId, armor, adapters);"));
    }

}
