package io.github.butterflysmp.rpg.paper.content;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * The server's lists as #556 READ them from the pinned 26.3 jar (docs/accounts/playtest-reads.md, Q2 and Q4), standing
 * in for the server in a unit test. The plugin asks the live server (RpgPlugin's worldDropMobKnown and
 * worldDropChestKnown); that those answer the same is UNREAD until a boot reads the Loaded line.
 */
final class WorldDropFixtures {

    private WorldDropFixtures() {}

    /** Q4: the 90 vanilla mob types (93 living types, less player, armor_stand and mannequin). */
    static final Set<String> MOBS = Set.of(("allay armadillo axolotl bat bee blaze bogged breeze camel camel_husk cat"
            + " cave_spider chicken cod copper_golem cow creaking creeper dolphin donkey drowned elder_guardian"
            + " ender_dragon enderman endermite evoker fox frog ghast giant glow_squid goat guardian happy_ghast hoglin"
            + " horse husk illusioner iron_golem llama magma_cube mooshroom mule nautilus ocelot panda parched parrot"
            + " phantom pig piglin piglin_brute pillager polar_bear pufferfish rabbit ravager salmon sheep shulker"
            + " silverfish skeleton skeleton_horse slime sniffer snow_golem spider squid stray strider sulfur_cube"
            + " tadpole trader_llama tropical_fish turtle vex villager vindicator wandering_trader warden witch wither"
            + " wither_skeleton wolf zoglin zombie zombie_horse zombie_nautilus zombie_villager zombified_piglin")
            .split(" "));

    /** Q2: the 58 chest tables, each minecraft:chests/key. */
    static final Set<String> CHESTS = Set.of(("abandoned_camp_common_chest abandoned_camp_secret_chest"
            + " abandoned_mineshaft ancient_city ancient_city_ice_box bastion_bridge bastion_hoglin_stable bastion_other"
            + " bastion_treasure buried_treasure desert_pyramid end_city_treasure igloo_chest jungle_temple"
            + " jungle_temple_dispenser nether_bridge pillager_outpost ruined_portal shipwreck_map shipwreck_supply"
            + " shipwreck_treasure simple_dungeon spawn_bonus_chest stronghold_corridor stronghold_crossing"
            + " stronghold_library trial_chambers/corridor trial_chambers/entrance trial_chambers/intersection"
            + " trial_chambers/intersection_barrel trial_chambers/reward trial_chambers/reward_common"
            + " trial_chambers/reward_ominous trial_chambers/reward_ominous_common trial_chambers/reward_ominous_rare"
            + " trial_chambers/reward_ominous_unique trial_chambers/reward_rare trial_chambers/reward_unique"
            + " trial_chambers/supply underwater_ruin_big underwater_ruin_small village/village_armorer"
            + " village/village_butcher village/village_cartographer village/village_desert_house village/village_fisher"
            + " village/village_fletcher village/village_mason village/village_plains_house village/village_savanna_house"
            + " village/village_shepherd village/village_snowy_house village/village_taiga_house village/village_tannery"
            + " village/village_temple village/village_toolsmith village/village_weaponsmith woodland_mansion")
            .split(" "));

    static final Path CONTENT = Path.of("src", "main", "resources", "content");

    /** An id ships when a weapon, shield, tool, accessory or (2026-12-21, the Eye brief's E3) KEY ITEM file of that name is in the shipped content. */
    static boolean ships(String id) {
        for (String dir : List.of("weapons", "shields", "tools", "accessories", "keys")) {
            if (Files.isRegularFile(CONTENT.resolve(dir).resolve(id + ".yml"))) return true;
        }
        return false;
    }

    /** A dev item: an accessory file declaring dev_item: true, as AccessoryLoader reads it. */
    static boolean dev(String id) {
        Path f = CONTENT.resolve("accessories").resolve(id + ".yml");
        try {
            return Files.isRegularFile(f) && Files.readAllLines(f, StandardCharsets.UTF_8).stream()
                    .anyMatch(l -> l.strip().equals("dev_item: true"));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    static WorldDropLoader loader(Logger log) {
        return new WorldDropLoader(log, WorldDropFixtures::ships, WorldDropFixtures::dev, MOBS::contains,
                CHESTS::contains);
    }

    static Logger capturing(List<String> lines) {
        Logger l = Logger.getAnonymousLogger();
        l.setUseParentHandlers(false);
        l.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getLevel() + " " + r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return l;
    }

    static List<String> newLines() {
        return new ArrayList<>();
    }
}
