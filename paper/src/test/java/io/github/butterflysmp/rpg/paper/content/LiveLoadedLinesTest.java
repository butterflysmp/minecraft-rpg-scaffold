package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L4 (the seat's Playtest part 2, 2026-12-11): THE LOADERS WITH THE DEV FLAG OFF, ON THE SHIPPED CONTENT. A live server
 * never sets {@code -Drpg.dev=true}, so it loads less than every boot this repo has read: no {@code dev_item} accessory,
 * no {@code dev_} enchant, no loot table's {@code dev_sources}. This runs every loader {@code RpgPlugin.onEnable} runs, in
 * its order, with {@code devServer = false}, collects every {@code Loaded} line they log, builds the plugin's own main
 * Loaded line through {@link BootLines#loaded}, and PRINTS them. {@code GATE-playtest.md} quotes the printed lines; the
 * live-folder rehearsal reads them field by field.
 *
 * <p><b>WHAT IT CANNOT RUN WITHOUT A SERVER, AND SO ANSWERS YES:</b> whether a material is an item, a sound is known and
 * an entity type is a Mob (each asks the server's registry). Every count here is therefore measured GIVEN that the
 * server knows every name the content uses; that premise is the rehearsal's own "no {@code Skipping}, no
 * {@code Refusing}" clause, read on the boot. <b>The registrar</b> ({@code RecipeRegistrar.registerAll}) calls
 * {@code Server.addRecipe} and {@code getRecipe}, so only its {@code authored} and {@code minting gear} figures are
 * executed here; its {@code registered}, {@code replaced} and {@code refused} are bound only on a server.
 */
class LiveLoadedLinesTest {

    private static final File CONTENT = Path.of("src", "main", "resources", "content").toFile();

    /** Every record a loader logs, in order. */
    private static final class Capture extends Handler {
        final List<LogRecord> records = new ArrayList<>();
        @Override public void publish(LogRecord r) { records.add(r); }
        @Override public void flush() {}
        @Override public void close() {}
    }

    private record Boot(List<String> loadedLines, List<String> warnings, int authoredRecipes, int mintingRecipes,
                        int droppedRecipes, int accessories) {}

    /** {@code RpgPlugin.onEnable}'s loaders, in its order, with the given dev flag. */
    private static Boot boot(boolean devServer) {
        Capture capture = new Capture();
        Logger log = Logger.getLogger("LiveLoadedLinesTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(capture);
        List<String> loaded = new ArrayList<>();

        var abilities = new AbilityLoader(log).loadAll(new File(CONTENT, "abilities"));
        var visuals = new VisualLoader(log).loadAll(new File(CONTENT, "visuals"));
        var statuses = new StatusLoader(log).loadAll(new File(CONTENT, "statuses"));
        var elements = new ElementLoader(log).loadAll(new File(CONTENT, "elements"));
        var summons = new SummonLoader(log, key -> true).loadAll(new File(CONTENT, "summons"));
        log.info("Loaded " + summons.size() + " summon(s)");   // RpgPlugin logs this one itself
        new AmmoLoader(log, name -> true).loadAll(new File(CONTENT, "ammo"));
        var fragments = new FragmentLoader(log, name -> true).loadAll(new File(CONTENT, "fragments"));
        var aspectLoader = new AspectLoader(log, id -> elements.find(id).isPresent());
        var parsedAspects = aspectLoader.loadAll(new File(CONTENT, "aspects"));
        var pools = new PoolLoader(log).loadAll(new File(CONTENT, "builds"),
                id -> abilities.find(id).isPresent(), id -> fragments.find(id).isPresent(),
                id -> parsedAspects.find(id).map(io.github.butterflysmp.rpg.core.build.AspectDefinition::target),
                id -> fragments.find(id).map(io.github.butterflysmp.rpg.core.build.FragmentDefinition::target));
        var aspects = aspectLoader.checkAgainstPools(parsedAspects, pools, abilities::find,
                id -> statuses.find(id).map(def -> def instanceof StatusDefinition.Immobilize
                        || def instanceof StatusDefinition.Soaked).orElse(false));
        var weapons = new WeaponLoader(log, id -> summons.find(id).isPresent()).loadAll(new File(CONTENT, "weapons"));
        // R3 (2026-12-17): the tools load before the enchants, as in RpgPlugin, and the loader is handed them.
        var tools = new ToolLoader(log).loadAll(new File(CONTENT, "tools"));
        var enchants = EnchantLoader.withWeapons(log, id -> elements.find(id).isPresent(), weapons::find, devServer)
                .withTools(id -> tools.find(id).isPresent())
                .loadAll(new File(CONTENT, "enchants"));
        enchants.setCandidates(new EnchantCandidatesLoader(log).load(new File(CONTENT, "enchant_candidates.yml")));
        var shields = new ShieldLoader(log).loadAll(new File(CONTENT, "shields"));
        var armor = new ArmorLoader(log).loadAll(new File(CONTENT, "armor"));
        AccessoryLoader accessoryLoader = new AccessoryLoader(log, 100.0, enchants::find, devServer);
        var accessories = accessoryLoader.loadAll(new File(CONTENT, "accessories"),
                id -> weapons.find(id).isPresent() || shields.find(id).isPresent()
                        || armor.find(id).isPresent() || tools.find(id).isPresent());
        var loot = new LootLoader(log, id -> {
            Optional<? extends GearDefinition> g = weapons.find(id);
            if (g.isEmpty()) g = shields.find(id);
            if (g.isEmpty()) g = armor.find(id);
            if (g.isEmpty()) g = tools.find(id);
            if (g.isEmpty()) g = accessories.find(id);
            return g.map(GearDefinition::rarity);
        }, devServer, accessoryLoader.devItems()::contains).loadAll(new File(CONTENT, "loot"));
        var mobs = new MobLoader(log, id -> elements.find(id).isPresent(), key -> true, key -> true)
                .loadAll(new File(CONTENT, "mobs"));
        var mobElements = new io.github.butterflysmp.rpg.core.mob.MobElementResolver(mobs,
                new MobElementLoader(log, id -> elements.find(id).isPresent()).load(new File(CONTENT, "mob_elements.yml")));
        var recipes = new RecipeLoader(log).loadAll(new File(CONTENT, "recipes"));
        MiningContentLoader mining = new MiningContentLoader(log);
        var veinSizes = mining.loadVeinSizes(new File(CONTENT, "vein_sizes"));
        var ores = mining.loadOres(new File(CONTENT, "ores"));
        // F11 (2026-12-18): the reward's source is asked of the cascade loaded above, as RpgPlugin's lootSource asks it.
        new FightLoader(log, id -> mobs.find(id).isPresent(), key -> true, mobs::find,
                id -> loot.values().stream().map(c -> c.sources().get(id)).filter(java.util.Objects::nonNull).findFirst())
                .loadAll(new File(CONTENT, "fights"));
        new WorldDamageLoader(log).load(new File(CONTENT, "world_damage.yml"));
        new SmithingLoader(log, id -> weapons.find(id).isPresent(), id -> tools.find(id).isPresent(),
                SmithingToolsLoaderTest.armorSlots(armor), name -> true).load(new File(CONTENT, "smithing.yml"));

        String main = BootLines.loaded(new BootLines.Loaded(abilities.size(), visuals.size(), statuses.size(),
                elements.size(), enchants.size(), pools.size(), fragments.size(), aspects.size(), weapons.size(),
                shields.size(), armor.size(), tools.size(), accessories.size(), mobs.size(), mobElements.tableSize(),
                recipes.size(), ores.size(), veinSizes.size()));
        log.info(main);

        List<GearDefinition> allGear = new ArrayList<>();
        allGear.addAll(weapons.all());
        allGear.addAll(shields.all());
        allGear.addAll(armor.all());
        allGear.addAll(tools.all());
        CraftResultIndex crafts = CraftResultIndex.build(allGear, recipes.all(), log::warning, definition -> false);

        List<String> warnings = new ArrayList<>();
        for (LogRecord r : capture.records) {
            if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            else if (r.getMessage().startsWith("Loaded")) loaded.add(r.getMessage());
        }
        return new Boot(loaded, warnings, recipes.size(), crafts.recipesIndexed(), crafts.recipesDropped(),
                accessories.size());
    }

    /**
     * THE LINES A LIVE SERVER LOGS. Printed for the gate to quote; asserted whole, so a content change that moves any
     * count reds this test, and the gate's prediction is re-measured rather than carried.
     */
    @Test
    void theLoadedLinesALiveServerLogsWithTheDevFlagOff() {
        Boot live = boot(false);
        live.loadedLines().forEach(line -> System.out.println("L4 LIVE " + line));
        System.out.println("L4 LIVE registrar authored=" + live.authoredRecipes() + " minting=" + live.mintingRecipes()
                + " dropped=" + live.droppedRecipes());
        assertEquals(List.of(), live.warnings(), "a live boot of the shipped content warns about nothing");
        assertEquals(LIVE_LINES, live.loadedLines());
    }

    /**
     * THE REGISTRAR'S LINE, as {@link BootLines#customRecipes} builds it. {@code authored} and {@code minting gear} are
     * EXECUTED here; {@code registered = authored}, {@code replaced 0} and {@code refused 0} are the PREDICTION a fresh
     * server must meet (each start is a new JVM, so nothing is registered before it), and only a boot binds them.
     */
    @Test
    void theRegistrarsAuthoredAndMintingFiguresAreMeasured() {
        Boot live = boot(false);
        String predicted = BootLines.customRecipes(live.authoredRecipes(), 0, 0, live.authoredRecipes(),
                live.mintingRecipes(), live.droppedRecipes());
        System.out.println("L4 LIVE " + predicted);
        assertEquals(CUSTOM_RECIPES, predicted);
    }

    /**
     * CONTROL: the flag is what this test measures. On a dev server the six {@code dev_item} accessories load, so a test
     * that passed the flag through to nothing would read the same on both; this one reads six apart.
     */
    /**
     * ALL 28 PAIRS (the seat's brief, 2026-12-11, C6): the main Loaded line's abilities and pools figures, EXECUTED with
     * the dev flag on and off. 13 abilities and 4 pools before build/a-all-pairs; +21 placeholders and +24 cells. The flag
     * moves neither (no ability or pool is a dev item), and both whole lines are printed for the PR to quote.
     */
    @Test
    void theAbilitiesAndPoolsFiguresAreTheSameWithTheDevFlagOnAndOff() {
        for (boolean dev : List.of(false, true)) {
            String main = boot(dev).loadedLines().stream().filter(l -> l.contains(" abilities, ")).findFirst()
                    .orElseThrow(() -> new AssertionError("no main Loaded line, dev=" + dev));
            System.out.println("A6 dev=" + dev + " " + main);
            // 2026-12-15 (Solar Divergence part 3, S4): +1, solar_divergence. Was "Loaded 34 abilities, ".
            // RESTATED 2026-12-20 (Kinetic removed as a class element, update 6 piece one: - 3 placeholder_*_kinetic abilities, - 4 *_kinetic pools): 35 abilities became 32, 28 pools 24.
            // RESTATED 2026-12-21 (Levitate, update 7 piece o): + levitate, 32 abilities became 33.
            // Joined 2026-12-22: 33 -> 34 abilities and 78 -> 80 visuals (Levitate on Inferno: + levitate, + levitate_cast, + levitate_end) at this position in the line
            // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals
            assertTrue(main.startsWith("Loaded 35 abilities, "), main);   // RESTATED 2026-12-22 (Inferno, update 7: + inferno, + inferno_trail, + inferno_flash): 32 -> 33 abilities, 76 -> 78 visuals
            assertTrue(main.contains(", 24 pools, "), main);
        }
    }

    @Test
    void theDevFlagMovesTheAccessoryCountBySix() {
        assertEquals(6, boot(true).accessories() - boot(false).accessories());
    }

    /** The lines, in the order the plugin logs them. Re-measure by running this test and reading its L4 LIVE output. */
    static final List<String> LIVE_LINES = List.of(
            // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): + overgrown_golem: 5 -> 6, ls content/summons/*.yml | wc -l = 6
            "Loaded 6 summon(s)",   // RESTATED 2026-12-22 (the Beehive): 4 -> 5, + beehive_hive (ls content/summons/*.yml | wc -l = 5). RESTATED 2026-12-18 (R2): 3 -> 4, + voidren_eye_guardian (ls content/summons/*.yml | wc -l = 4)
            "Loaded 8 ammo type(s) covering 23 item(s)",
            // RESTATED 2026-12-19 (Ben: three a column): the 4-at-10% tier is gone; was "4 at 10.00% (truly 10.000%), 3 at 40.00% (truly 36.000%), 2 at 70.00% (truly 37.800%), 1 at 100.00% (truly 16.200%)".
            "Loaded enchant candidates: 3 at 40.00% (truly 40.000%), 2 at 70.00% (truly 42.000%), 1 at 100.00% (truly 18.000%)",
            // RESTATED 2026-12-18 (F11, the reward): 0 sources [] became 1 sources [dragon_fight], the first real source; the default's figures did not move.
            "Loaded loot 'cascade': default exotic 1.00% (truly 1.000%), legendary 3.00% (truly 2.970%), epic 8.00% (truly 7.682%), rare 12.00% (truly 10.602%), uncommon 20.00% (truly 15.549%), common 40.00% (truly 24.879%), nothing truly 37.318%; 1 sources [dragon_fight]",
            "Loaded fight 'dragon': border 48.0, mage ring 12.0, v_fast 3.80, v_slow 0.60, e_kill 1.00, 10 crystals every 240 ticks, a strike every 40 ticks from 20.0, the Mage lands 16.0 to 36.0 blocks from C; ring dust (170,0,255) size 1.60 every 1.00 blocks at [0.2, 1.7, 3.2, 4.7, 6.2, 7.7], row shift 0.25, turn 1.00/s alternating, every 4 ticks; mage 'dark_mage' refused item.shield.block, landing lightning on; crystals at 40.0, 12.0 up, lit block.beacon.power_select; participants within 128.0; arena at (0, 0) floor y 64, disc 56 x 3, 10 pillars 3 wide on 40.0 to +12, time 18000, entry (0.0, 0.0), environment end, all down 5 s; dragon 'ender_dragon' Mages below [0.8, 0.6, 0.4, 0.2], win return 200 ticks, bar purple, bite 80.0, wing 40.0, breath 30.0/s, one contact hit per 20 ticks; revive within 1.50 blocks for 3 s at 0.50 of max, no limit, label '{player} is down: sneak on them for {seconds} seconds to revive'"
                    // RESTATED 2026-12-21 (update 7, the Mage's landing): ", the Mage lands 16.0 to 36.0 blocks from C" closes the settings part.
                    // 2026-12-18 (F10 part 2, W2): the waves' clause appended to the fight line; nothing before it moved.
                    + "; waves from first_slow_close at GS 350: 5 groups [scouts 2/5, bells 2/4, wall 4/4, riders 2/5, host 5/7] (counting/all), the next at 0.25 left, at most 24 alive, 40 ticks apart, within 40.0 blocks; fodder enderman, 1 every 100 ticks, at most 12 alive"
                    // RESTATED 2026-12-21 (update 7, N): the waves' clause reads at GS 350 now (was 100, a seat placeholder).
                    // RESTATED 2026-12-21 (update 7, the fight's waves): the hunt's and the spawn stage's clause appended; nothing before it moved.
                    + "; hunt every 20 ticks holding 88.0 blocks, staged members at their last stage"
                    // RESTATED 2026-12-18 (F11, the reward): the reward's clause appended, checked against the cascade loaded above; nothing before it moved.
                    + "; reward from 'dragon_fight'",
            "Loaded world damage: void takes 0.10 of a player's maximum health per void tick, defence bypassed; mobs unchanged",
            "Loaded punch: 5.00 of our damage, flat, on a mob hit with no weapon of ours in hand",
            "Loaded spear charge: one full-bar jab at 6.00 blocks a second of closing speed, never more than 3.00 jabs; one jab on a part of a multi-part body",
            "Loaded smithing: 10 upgrades [diamond_sword + netherite_upgrade_smithing_template + netherite_ingot -> netherite_sword, diamond_spear + netherite_upgrade_smithing_template + netherite_ingot -> netherite_spear, diamond_pickaxe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_pickaxe, diamond_axe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_axe, diamond_shovel + netherite_upgrade_smithing_template + netherite_ingot -> netherite_shovel, diamond_hoe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_hoe, diamond_helmet + netherite_upgrade_smithing_template + netherite_ingot -> netherite_helmet, diamond_chestplate + netherite_upgrade_smithing_template + netherite_ingot -> netherite_chestplate, diamond_leggings + netherite_upgrade_smithing_template + netherite_ingot -> netherite_leggings, diamond_boots + netherite_upgrade_smithing_template + netherite_ingot -> netherite_boots]",
            // 2026-12-15 (Solar Divergence part 3, S4): 34 abilities became 35, solar_divergence; nothing else on it moved. 2026-12-17 (the tool enchants): 46 enchants became 49. 2026-12-18 (the Whisper of the Void, R1): 49 enchants became 50 (+ voidpiercer) and 42 weapons 43 (+ whisper_of_the_void). 2026-12-18 (the Voidren Eye, R2): 67 visuals became 68 (+ voidren_eye_beam) and 43 weapons 44 (+ voidren_eye). RESTATED 2026-12-18 (K1: + skreel_spear): 68 visuals became 73 (+ the five skreel_spear_* cues) and 44 weapons 45. RESTATED 2026-12-18 (Ben: + buckler): 1 shields became 2. RESTATED 2026-12-19 (the Voidren set): 32 armor became 36 (+ the four voidren pieces). RESTATED 2026-12-19 (the Voidren Eye weapon deleted): 45 weapons became 44 (- voidren_eye). RESTATED 2026-12-19 (the Blaze Lantern polish): 73 visuals became 76 (+ the three blaze_lantern_fireball_* cues). RESTATED 2026-12-19 (the elytra): 36 armor became 37 (+ content/armor/elytra.yml, one standalone piece).
            // RESTATED 2026-12-20 (Soul Siphon, update 6: + soul_siphon): 50 enchants became 51.
            // RESTATED 2026-12-20 (Looting and Critical, update 6: + looting, + critical): 51 enchants became 53.
            // RESTATED 2026-12-20 (Kinetic removed as a class element, update 6 piece one: - 3 placeholder_*_kinetic abilities, - 4 *_kinetic pools): 35 abilities became 32, 28 pools 24.
            // RESTATED 2026-12-20 (Shatter Step, update 6 piece two: + fragment_ember_step): 8 fragments became 9.
            // RESTATED 2026-12-20 (Purify, update 6 piece three: - lingering_sun): 7 aspects became 6. Abilities stay 32: - solar_grenade, + purify.
            // RESTATED 2026-12-20 (Mending, update 6: + mending): 53 enchants became 54.
            // RESTATED 2026-12-21 (Fragmentation, update 7: + fragmentation): 54 enchants became 55.
            // RESTATED 2026-12-21 (Smelting Touch, update 7: + smelting_touch): 55 enchants became 56.
            // RESTATED 2026-12-21 (Levitate, update 7 piece o): + levitate, + levitate_cast and levitate_end: 32 abilities became 33, 76 visuals 78.
            // RESTATED 2026-12-21 (Time Bomb, update 7 piece p: + time_bomb): 6 aspects became 7.
            // Joined 2026-12-22: 6 -> 7 aspects (Time Bomb on Levitate) at this position in the line
            // Joined 2026-12-22: 33 -> 34 abilities and 78 -> 80 visuals (Levitate on Inferno: + levitate, + levitate_cast, + levitate_end) at this position in the line
            // Joined 2026-12-22: 56 -> 58 enchants (Mark, Arcane Battery), 32 -> 33 abilities and 76 -> 78 visuals (Inferno) at this position in the line
            // RESTATED 2026-12-21 (Mark, update 7: + mark): 56 enchants became 57.
            // RESTATED 2026-12-21 (Arcane Battery, update 7: + arcane_battery): 57 enchants became 58.
            // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
            // RESTATED 2026-12-22 (Mana Siphon, update 7: + mana_siphon): 58 enchants became 59.
            // Joined 2026-12-22: 58 -> 59 enchants (Mana Siphon on Time Bomb: + mana_siphon) at this position in the line
            // RESTATED 2026-12-22 (Fireball, update 7: + fireball): 58 enchants became 59.
            // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
            // RESTATED 2026-12-22 (Blaze Train, update 7: + blaze_train): 59 enchants became 60.
            // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
            // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
            // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
            // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 -> 46 weapons on this line
            // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 -> 47 weapons on this line
            // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 -> 48 weapons, and + its three visuals: 80 -> 83, on this line
            // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 -> 49 weapons on this line
            // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals
            "Loaded 35 abilities, 85 visuals, 5 statuses, 7 elements, 64 enchants, 24 pools, 9 fragments, 7 aspects, 49 weapons, 2 shields, 37 armor, 29 tools, 4 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes");   // RESTATED 2026-12-22 (the Beehive): 44 -> 45 weapons. RESTATED 2026-12-22 (Inferno, update 7: + inferno, + inferno_trail, + inferno_flash): 32 -> 33 abilities, 76 -> 78 visuals
    static final String CUSTOM_RECIPES = "Custom recipes: 10 registered, 0 replaced, 0 refused, of 10 authored (10 minting gear)";
}
