package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.recipe.RecipeRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArrivalClaims;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * R0c'S TWO COUNT LINES, MEASURED BEFORE THE BOOT (the seat's follow-up 4, 2026-11-22). {@code GATE-vanilla-bows.md} R0c
 * predicted {@code Mint-on-craft} and {@code Convert-on-arrival} by hand ("36 / 36 / 52 + the two claims; derived, not
 * measured"), and an R0 miss costs Ben a boot. This runs the plugin's own counting steps, in {@code RpgPlugin.onEnable}'s
 * order, over the real {@code content/}: the four gear loaders, the recipe and smithing loaders, then
 * {@code CraftResultIndex.build} and {@code ArrivalClaims.build}; and it prints both lines through {@link BootLines}, the
 * methods the plugin logs them with.
 *
 * <p><b>WHAT IT CANNOT RUN WITHOUT A SERVER, MEASURED:</b> the plugin's refusal pre-pass
 * ({@code ContentValidator.refusedCraftResults}) asks {@code Material.getMaxDurability}, which needs the server's
 * registry: with no server it throws {@code IllegalStateException: No RegistryAccess implementation found} (run
 * 2026-11-22). So this builds the index with NOTHING refused, and the smithing loader's material check is answered yes.
 * <b>Both lines are therefore measured GIVEN that nothing is refused</b>; that premise is R0c's own "no {@code Refusing}"
 * prediction, read on the boot, which still fails R0.
 */
class BootCountLinesTest {

    private static Logger quiet() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return log;
    }

    private static File content(String name) {
        File f = Path.of("src", "main", "resources", "content", name).toFile();
        assertTrue(f.exists(), "no content at " + f.getAbsolutePath());
        return f;
    }

    /** The plugin's steps, in its order, over the real content, nothing refused (see the class javadoc). */
    private record Boot(List<GearDefinition> allGear, CraftResultIndex crafts, ArrivalClaims arrivals) {}

    private static Boot boot() {
        Logger log = quiet();
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(content("weapons"));
        io.github.butterflysmp.rpg.core.weapon.ToolRegistry tools = new ToolLoader(log).loadAll(content("tools"));
        io.github.butterflysmp.rpg.core.weapon.ArmorRegistry armor = new ArmorLoader(log).loadAll(content("armor"));
        RecipeRegistry recipes = new RecipeLoader(log).loadAll(content("recipes"));
        SmithingUpgrades smithing = new SmithingLoader(log, id -> weapons.find(id).isPresent(), id -> tools.find(id).isPresent(),
                SmithingToolsLoaderTest.armorSlots(armor), name -> true)
                .load(content("smithing.yml"));
        List<GearDefinition> allGear = new ArrayList<>();
        allGear.addAll(weapons.all());
        allGear.addAll(new ShieldLoader(log).loadAll(content("shields")).all());
        allGear.addAll(armor.all());
        allGear.addAll(tools.all());
        CraftResultIndex crafts = CraftResultIndex.build(allGear, recipes.all(), log::warning, definition -> false);
        ArrivalClaims arrivals = ArrivalClaims.build(allGear, crafts, smithing, log::warning);   // RULING P: as the plugin passes it
        return new Boot(allGear, crafts, arrivals);
    }

    /** CONTROL: the loaders found the content, so a count of the gear is not a count of an empty directory. */
    @Test
    void theContentIsFound() {
        Boot boot = boot();
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 -> 46, ls content/weapons/*.yml | wc -l = 46
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 -> 47, ls content/weapons/*.yml | wc -l = 47
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 -> 48, ls content/weapons/*.yml | wc -l = 48
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 -> 49, ls content/weapons/*.yml | wc -l = 49
        assertEquals(49, boot.allGear().stream().filter(g -> g instanceof io.github.butterflysmp.rpg.core.weapon.WeaponDefinition)
                .count(), "R0c's Loaded line: 49 weapons (RESTATED 2026-12-24: + overgrown_totem, 48 -> 49; RESTATED 2026-12-24: + rotten_scepter, 47 -> 48; RESTATED 2026-12-24: + tattered_bow, 46 -> 47; RESTATED 2026-12-23: + rusty_sword, 45 -> 46; RESTATED 2026-12-22: + beehive, 44 -> 45, ls content/weapons/*.yml | wc -l = 45; RESTATED 2026-12-19: - voidren_eye, deleted, 45 -> 44, ls content/weapons/*.yml | wc -l = 44; RESTATED 2026-12-18 (K1: + skreel_spear), 44 -> 45, ls content/weapons/*.yml | wc -l = 45; 2026-12-18, R2: + voidren_eye, RESTATED: 43 -> 44, ls content/weapons/*.yml | wc -l = 44; 2026-12-18, R1: + whisper_of_the_void, RESTATED: 42 -> 43, ls content/weapons/*.yml | wc -l = 43; 2026-12-14: + the seven spears, RESTATED: 35 -> 42, ls content/weapons/*.yml | wc -l = 42; 2026-12-12: + gilded_slingshot, + gilded_bow, + gilded_crossbow, RESTATED, B7: 32 -> 35, ls content/weapons/*.yml | wc -l = 35; 2026-12-07: - dev_long_bow, deleted, ls content/weapons/*.yml | wc -l = 32; 2026-12-06: + dev_long_bow, ls content/weapons/*.yml | wc -l = 33; 2026-12-06: + slingshot, ls content/weapons/*.yml | wc -l = 32; 2026-12-01: + mini_golem_seeds, ls content/weapons/*.yml | wc -l = 31; 2026-12-01: + blaze_lantern, ls content/weapons/*.yml | wc -l = 30; 2026-11-29: + revenant_repeater, ls content/weapons/*.yml | wc -l = 29; 2026-11-28: + soul_knife, ls content/weapons/*.yml | wc -l = 28; 2026-11-25: + bone_whistle, PR 5; + broken_bottle, the bottle PR; 2026-11-26: + blast_fungus; + bone_club; ls content/weapons/*.yml | wc -l = 27, 26 at 305e1361)");
    }

    @Test
    void mintOnCraftIsMeasured() {
        Boot boot = boot();
        // 2026-12-02: + the four netherite tools, which claim no craft (the smithing table makes them): 89 gear definitions,
        // indexed and claiming stay 62.
        // 2026-12-02: + the twenty crafted tools, each claiming its own material: 85 gear definitions, 62 indexed and claiming.
        // 2026-12-01: + mini_golem_seeds, 65 gear definitions; its recipe does not populate the material axis (BoltorRecipeTest),
        // so indexed and claiming stay 42.
        // 2026-12-01: + blaze_lantern, 64 gear definitions; it has NO recipe (Ben), so indexed and claiming stay 42.
        // 2026-12-03: + the four wither_rot pieces, which claim no craft (loot only): 93 gear definitions, 62 indexed and claiming.
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): no recipe and no claim: 113 -> 114
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): no recipe and no claim: 114 -> 115
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): no recipe and no claim: 115 -> 116
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): no recipe and no claim: 116 -> 117
        assertEquals("Mint-on-craft: 69 indexed, 69 claiming, of 117 gear definitions",   // RESTATED 2026-12-22 (+ beehive, no recipe and no claim): 112 -> 113. RESTATED 2026-12-19 (the elytra: + content/armor/elytra.yml, craft_result: elytra, indexed and claiming): 68 of 111 -> 69 of 112. RESTATED 2026-12-19 (- voidren_eye, deleted; it had no recipe and no claim): 112 -> 111. RESTATED 2026-12-19 (the Voidren set: + the four voidren pieces), no craft_result and no claim: 108 -> 112. RESTATED 2026-12-18 (Ben: + buckler), no recipe and no claim: 107 -> 108. RESTATED 2026-12-18 (K1: + skreel_spear), no recipe and no claim: 106 -> 107. 2026-12-18 (R2): + voidren_eye, no recipe and no claim (RESTATED: 105 -> 106). 2026-12-18 (R1): + whisper_of_the_void, no recipe and no claim (RESTATED: 104 -> 105). 2026-12-14: + the seven spears, six claiming their crafted material, netherite none (RESTATED: 62 -> 68 indexed and claiming, 97 -> 104). 2026-12-12: + the three gilded weapons, no recipe and no claim (RESTATED, B7: 94 -> 97; indexed and claiming stay 62). 2026-12-07: - dev_long_bow (deleted). 2026-12-06: + dev_long_bow (no recipe, no claim); + slingshot (mints by its recipe, claims nothing)
                BootLines.mintOnCraft(boot.crafts(), boot.allGear().size()));
    }

    /**
     * GATE-player-quiver R0e (2026-12-07): the two other lines this stack moves, MEASURED. The Catalogue line, built as
     * {@code RpgPlugin} builds it (the five kinds, then {@code CatalogueListing.of}); and the Loaded line's enchant count,
     * through the shipped-enchants load the content tests use.
     */
    @Test
    void theCatalogueLineAndTheEnchantCountAreMeasured() {
        List<GearDefinition> gear = CatalogueShippedContent.gear();
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): not a dev item, so listed: 117 of 123 -> 118 of 124
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): not a dev item, so listed: 118 of 124 -> 119 of 125
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): not a dev item, so listed: 119 of 125 -> 120 of 126
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): not a dev item, so listed: 120 of 126 -> 121 of 127
        assertEquals("Catalogue: 121 entries listed of 127 gear definitions",   // RESTATED 2026-12-22 (+ beehive, not a dev item, so listed): 116 of 122 -> 117 of 123. RESTATED 2026-12-19 (the elytra, not a dev item, so listed): 115 of 121 -> 116 of 122. RESTATED 2026-12-19 (- voidren_eye, deleted; it was listed): 116 of 122 -> 115 of 121. RESTATED 2026-12-19 (the Voidren set: + the four voidren pieces), not dev items, so listed: 112 of 118 -> 116 of 122. RESTATED 2026-12-18 (Ben: + buckler), listed: 111 of 117 -> 112 of 118. RESTATED 2026-12-18 (K1: + skreel_spear), listed: 110 of 116 -> 111 of 117. 2026-12-18 (R2): + voidren_eye, listed (RESTATED: 109 of 115 -> 110 of 116). 2026-12-18 (R1): + whisper_of_the_void, listed (RESTATED: 108 of 114 -> 109 of 115). 2026-12-14: + the seven spears, listed (RESTATED: 101 of 107 -> 108 of 114). 2026-12-12: + the three gilded weapons, not dev items, so listed (RESTATED, B7: 98 of 104 -> 101 of 107). 2026-12-07: - dev_long_bow (a dev item, never listed): 105 -> 104
                "Catalogue: " + io.github.butterflysmp.rpg.core.catalogue.CatalogueListing.of(gear).size()
                        + " entries listed of " + gear.size() + " gear definitions");
        // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
        // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
        // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
        // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
        // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
        assertEquals(64, ManaNecklaceContentTest.shippedEnchants().all().size(),
                // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
                // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
                // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
                "the Loaded line's enchants: 64 (2026-12-23, Haze, u8/c-haze: + haze, RESTATED: 63 -> 64; 2026-12-22, Territorial, update 7: + territorial, RESTATED: 62 -> 63; 2026-12-22, Swarm, update 7: + swarm, RESTATED: 61 -> 62; 2026-12-22, Mana Siphon, update 7: + mana_siphon, RESTATED: 58 -> 59; 2026-12-22, Blaze Train, update 7: + blaze_train, RESTATED: 59 -> 60; 2026-12-22, Fireball, update 7: + fireball, RESTATED: 58 -> 59; 2026-12-21, Arcane Battery, update 7: + arcane_battery, RESTATED: 57 -> 58; 2026-12-21, Mark, update 7: + mark, RESTATED: 56 -> 57; 2026-12-21, Smelting Touch, update 7: + smelting_touch, RESTATED: 55 -> 56; 2026-12-21, Fragmentation, update 7: + fragmentation, RESTATED: 54 -> 55; 2026-12-20, Mending, update 6: + mending, RESTATED: 53 -> 54; 2026-12-20, Looting and Critical, update 6: + looting, + critical, RESTATED: 51 -> 53; 2026-12-20, Soul Siphon, update 6: + soul_siphon, RESTATED: 50 -> 51; 2026-12-18, R1: + voidpiercer, RESTATED: 49 -> 50; 2026-12-17: + silk_touch, + fortune, + efficiency, RESTATED: 46 -> 49; 2026-12-14: + lunge, RESTATED: 45 -> 46; 2026-12-12 (P1): + piercing, RESTATED: 44 -> 45; 2026-12-12: + heavy_shots, RESTATED, B7: 43 -> 44; 2026-12-08: + soul_bond, 43; + empower, + thick_skin; ls content/enchants/*.yml | wc -l = 43; 2026-12-07: + extended_mag, 40)");
    }

    @Test
    void convertOnArrivalIsMeasured() {
        // 2026-12-02 (RULING P): every upgrade's RESULT claims arrival, so the four netherite tools and the four netherite
        // armor pieces join the netherite sword: 17 (was 9). Counted over smithing.yml's rows in UpgradeResultsArriveAndRefreshTest.
        // 2026-12-14: + the seven spears (RESTATED: 17 -> 24): six claim their crafted material, and the netherite spear
        // arrives as the smithing row's result, as the netherite sword does.
        // 2026-12-17: an ARMOUR piece's craft_result claims arrival too (Ben: vanilla armour from a chest or a mob becomes
        // ours), so the 24 pieces of leather, chainmail, copper, golden, iron and diamond join (RESTATED: 24 -> 48). The four
        // netherite pieces were already in, and still are, once each.
        // 2026-12-17, the same day: a TOOL's and a SHIELD's craft_result claims too (Ben: "Yes", to converting the 24 tools,
        // shears and the shield by the swords' rule), so the 24 tools of wooden, stone, copper, iron, golden and diamond, the
        // shears and the shield join (RESTATED: 48 -> 74). The four netherite tools were already in, and still are, once each.
        // RESTATED 2026-12-19 (the elytra, E8; BEN: "Convert them all"): its craft_result claims elytra: 74 -> 75.
        assertEquals("Convert-on-arrival: 75 materials {bow=bow, chainmail_boots=chainmail_boots, "
                        + "chainmail_chestplate=chainmail_chestplate, chainmail_helmet=chainmail_helmet, "
                        + "chainmail_leggings=chainmail_leggings, copper_axe=copper_axe, copper_boots=copper_boots, "
                        + "copper_chestplate=copper_chestplate, copper_helmet=copper_helmet, copper_hoe=copper_hoe, "
                        + "copper_leggings=copper_leggings, copper_pickaxe=copper_pickaxe, copper_shovel=copper_shovel, "
                        + "copper_spear=copper_spear, copper_sword=copper_sword, "
                        + "crossbow=crossbow, diamond_axe=diamond_axe, diamond_boots=diamond_boots, "
                        + "diamond_chestplate=diamond_chestplate, diamond_helmet=diamond_helmet, diamond_hoe=diamond_hoe, "
                        + "diamond_leggings=diamond_leggings, diamond_pickaxe=diamond_pickaxe, diamond_shovel=diamond_shovel, "
                        + "diamond_spear=diamond_spear, diamond_sword=diamond_sword, elytra=elytra, golden_axe=golden_axe, "
                        + "golden_boots=golden_boots, golden_chestplate=golden_chestplate, golden_helmet=golden_helmet, "
                        + "golden_hoe=golden_hoe, golden_leggings=golden_leggings, golden_pickaxe=golden_pickaxe, "
                        + "golden_shovel=golden_shovel, golden_spear=golden_spear, golden_sword=golden_sword, "
                        + "iron_axe=iron_axe, iron_boots=iron_boots, iron_chestplate=iron_chestplate, iron_helmet=iron_helmet, "
                        + "iron_hoe=iron_hoe, iron_leggings=iron_leggings, iron_pickaxe=iron_pickaxe, iron_shovel=iron_shovel, "
                        + "iron_spear=iron_spear, iron_sword=iron_sword, leather_boots=leather_boots, "
                        + "leather_chestplate=leather_chestplate, leather_helmet=leather_helmet, "
                        + "leather_leggings=leather_leggings, "
                        + "netherite_axe=netherite_axe, netherite_boots=netherite_boots, "
                        + "netherite_chestplate=netherite_chestplate, netherite_helmet=netherite_helmet, "
                        + "netherite_hoe=netherite_hoe, netherite_leggings=netherite_leggings, "
                        + "netherite_pickaxe=netherite_pickaxe, netherite_shovel=netherite_shovel, "
                        + "netherite_spear=netherite_spear, netherite_sword=netherite_sword, shears=shears, shield=shield, "
                        + "stone_axe=stone_axe, stone_hoe=stone_hoe, stone_pickaxe=stone_pickaxe, stone_shovel=stone_shovel, "
                        + "stone_spear=stone_spear, stone_sword=stone_sword, wooden_axe=wooden_axe, wooden_hoe=wooden_hoe, "
                        + "wooden_pickaxe=wooden_pickaxe, wooden_shovel=wooden_shovel, "
                        + "wooden_spear=wooden_spear, wooden_sword=wooden_sword}",
                BootLines.convertOnArrival(boot().arrivals()));
    }
}
