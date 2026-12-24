package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.catalogue.CatalogueListing;
import io.github.butterflysmp.rpg.core.combat.SweepShare;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.ArrivalClaims;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponLore;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE RUSTY SWORD (the seat's brief of 2026-12-23, update 8, piece h). Ben, verbatim: "New Common Kinetic Melee Weapon,
 * Rusty Sword. 1.7 attack speed and 22 Damage". His answers: how players get it, "No source yet"; its look, "Iron sword for
 * now"; its swing, "Yes, like swords"; its own Unique enchant, "None".
 *
 * <p>The shipped file as loaded, its absence from every source (with a control that the scan can find one), and what the
 * iron sword base item does NOT make it: no craft mints it, no smith upgrades it.
 */
class RustySwordContentTest {

    private static final String ID = "rusty_sword";
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger quiet(List<String> warnings) {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static WeaponRegistry weapons(List<String> warnings) {
        return new WeaponLoader(quiet(warnings)).loadAll(CONTENT.resolve("weapons").toFile());
    }

    private static WeaponDefinition weapon(String id) {
        List<String> warnings = new ArrayList<>();
        return weapons(warnings).find(id).orElseThrow(() -> new AssertionError(id + " did not load: " + warnings));
    }

    /** Ben's words, key by key, and NO loader warning naming it. */
    @Test
    void itLoadsWithBensNumbersAndNoWarning() {
        List<String> warnings = new ArrayList<>();
        WeaponDefinition s = weapons(warnings).find(ID).orElseThrow(() -> new AssertionError(ID + " did not load: " + warnings));
        assertEquals(List.of(), warnings.stream().filter(w -> w.contains(ID)).toList());
        assertEquals("Rusty Sword", s.displayName());
        assertEquals(Rarity.COMMON, s.rarity(), "BEN: Common");
        assertEquals("kinetic", s.element(), "BEN: Kinetic");
        assertEquals(WeaponClass.MELEE, s.weaponClass(), "BEN: Melee");
        assertEquals("iron_sword", s.material(), "BEN: \"Iron sword for now\"");
        assertEquals(22.0, s.attackDamage(), "BEN: 22 Damage");
        assertEquals(1.7, s.attackSpeed(), "BEN: 1.7 attack speed");
        assertEquals(1.7, s.meleeCadence(), "the speed reaches the wielder: its hit is vanilla-driven");
        assertEquals(0.0, s.critChance(), "none stated");
        assertEquals(List.of(), s.flavor(), "Ben gave no flair line, so none is authored");
        assertEquals(Optional.empty(), s.craftResult(), "no vanilla craft mints it");
    }

    /** BEN: "Yes, like swords". The sweep, and the one trigger, are the Iron Sword's own. */
    @Test
    void itSwingsAsTheIronSwordDoes() {
        WeaponDefinition s = weapon(ID);
        WeaponDefinition iron = weapon("iron_sword");
        assertEquals(0.5, s.sweep());
        assertTrue(SweepShare.sweeps(s.sweep()));
        assertEquals(iron.sweep(), s.sweep(), "the Iron Sword's share");
        assertEquals(List.of("left_click"), s.triggers().stream().map(t -> t.input()).toList(), "no ability of its own");
        var basic = s.vanillaMeleeTrigger().orElseThrow();
        CastSpec.Melee melee = assertInstanceOf(CastSpec.Melee.class, basic.cast());
        assertEquals(3.0, melee.reach());
        assertEquals(120.0, melee.arcDegrees());
        assertEquals(List.of(new EffectSpec.WeaponDamage("kinetic")), basic.onHit());
        assertEquals(iron.vanillaMeleeTrigger().orElseThrow().cast(), basic.cast(), "the Iron Sword's reach and arc");
    }

    /** The tooltip of a minted one, whole, at gear score 100 and 150: Ben's 22 and 1.7 are what it reads at 100. */
    @Test
    void itsTooltipReadsBensNumbers() {
        ElementRegistry elements = new ElementLoader(quiet(new ArrayList<>())).loadAll(CONTENT.resolve("elements").toFile());
        WeaponDefinition s = weapon(ID);
        assertTrue(GearScore.carriesScore(GearItems.gearClassOf(s), s.unscored()), "it carries a gear score");
        assertEquals(List.of("Gear Score: 100", "Kinetic", "", "Melee Damage: 22", "Attack Speed: 1.7", "",
                "Common Melee Weapon"), tooltip(s, elements, 100));
        assertEquals(List.of("Gear Score: 150", "Kinetic", "", "Melee Damage: 33", "Attack Speed: 1.7", "",
                "Common Melee Weapon"), tooltip(s, elements, 150));
    }

    private static List<String> tooltip(WeaponDefinition s, ElementRegistry elements, int score) {
        return WeaponLore.build(s, elements, OptionalInt.empty(), OptionalInt.empty(), OptionalInt.of(score)).stream()
                .map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    private static List<Path> ymlUnder(Path dir) throws IOException {
        try (Stream<Path> s = Files.walk(dir)) {
            return s.filter(p -> p.toString().endsWith(".yml")).toList();
        }
    }

    private static List<String> naming(List<Path> files, String id) throws IOException {
        List<String> hits = new ArrayList<>();
        for (Path p : files) {
            if (Files.readString(p, StandardCharsets.UTF_8).contains(id)) hits.add(p.getFileName().toString());
        }
        return hits;
    }

    /**
     * BEN: "No source yet". No world drop rule (mob, chest or barter), no loot table, no fight reward, no recipe and no
     * smithing row names it. CONTROLS: the same rule scan finds the Bone Club's, and the same text scan finds a weapon in
     * the loot files, in the recipes and in smithing.yml.
     */
    @Test
    void nothingInTheGameGivesIt() throws IOException {
        var rules = WorldDropFixtures.loader(WorldDropFixtures.capturing(new ArrayList<>()))
                .loadAll(CONTENT.resolve("loot").resolve("world").toFile());
        assertEquals(2, rules.stream().filter(r -> r.item().equals("bone_club")).count(),
                "CONTROL: the scan finds the Bone Club's rules (skeletons, and the dungeon chest)");
        assertEquals(List.of(), rules.stream().filter(r -> r.item().equals(ID)).toList(), "no drop rule names it");

        List<Path> loot = ymlUnder(CONTENT.resolve("loot"));
        List<Path> recipes = ymlUnder(CONTENT.resolve("recipes"));
        List<Path> fights = ymlUnder(CONTENT.resolve("fights"));
        List<Path> smithing = List.of(CONTENT.resolve("smithing.yml"));
        assertEquals(List.of("drops.yml"), naming(loot, "bone_club"), "CONTROL: the text scan finds a weapon in the loot");
        assertFalse(naming(recipes, "flint_staff").isEmpty(), "CONTROL: and one in the recipes");
        assertFalse(naming(smithing, "diamond_sword").isEmpty(), "CONTROL: and one in the smithing rows");
        assertFalse(naming(fights, "dragon_fight").isEmpty(), "CONTROL: and the reward source in the fights");
        assertEquals(List.of(), naming(loot, ID));
        assertEquals(List.of(), naming(recipes, ID));
        assertEquals(List.of(), naming(fights, ID));
        assertEquals(List.of(), naming(smithing, ID));
    }

    /** NOT A DEV ITEM: the player-facing Catalogue lists it, as it lists the Soul Knife, and its file has no dev key. */
    @Test
    void itIsNotADevItem() throws IOException {
        List<String> listed = CatalogueListing.of(CatalogueShippedContent.gear()).stream().map(e -> e.id()).toList();
        assertTrue(listed.contains("soul_knife"), "CONTROL: the Soul Knife is listed");
        assertTrue(listed.contains(ID), "listed, so not a dev item");
        List<String> file = Files.readAllLines(CONTENT.resolve("weapons").resolve(ID + ".yml"), StandardCharsets.UTF_8);
        assertTrue(file.contains("id: " + ID), "CONTROL: the file was read");
        assertTrue(file.stream().noneMatch(l -> l.startsWith("dev_item:")));
    }

    /**
     * S4, IT IS NOT A TIER SWORD. An iron sword crafted, or arriving from a chest, still becomes the IRON SWORD, and the
     * smithing table refuses a minted Rusty Sword (no result), exactly as it refuses the Soul Knife on the same base item.
     * CONTROL: the Diamond Sword is upgraded by the same table.
     */
    @Test
    void theIronSwordBaseMakesItNothingElse() {
        Logger q = quiet(new ArrayList<>());
        WeaponRegistry weapons = weapons(new ArrayList<>());
        var tools = new ToolLoader(q).loadAll(CONTENT.resolve("tools").toFile());
        var armor = new ArmorLoader(q).loadAll(CONTENT.resolve("armor").toFile());
        SmithingUpgrades smithing = new SmithingLoader(q, id -> weapons.find(id).isPresent(), id -> tools.find(id).isPresent(),
                SmithingToolsLoaderTest.armorSlots(armor), name -> true).load(CONTENT.resolve("smithing.yml").toFile());
        List<GearDefinition> gear = CatalogueShippedContent.gear();
        List<String> problems = new ArrayList<>();
        CraftResultIndex crafts = CraftResultIndex.build(gear, List.of(), problems::add);
        ArrivalClaims arrivals = ArrivalClaims.build(gear, crafts, smithing, problems::add);

        assertEquals(List.of(), problems, "it contests nothing");
        assertEquals("iron_sword", crafts.forResult("iron_sword").orElseThrow().id(), "crafting an iron sword");
        assertEquals("iron_sword", arrivals.decide(false, "iron_sword").weaponId(), "a plain iron sword arriving");

        String template = "netherite_upgrade_smithing_template";
        assertEquals(SmithingUpgrades.Kind.UPGRADE, smithing.decide("diamond_sword", template, "netherite_ingot").kind(), "CONTROL");
        for (String id : List.of(ID, "soul_knife", "iron_sword")) {
            assertEquals(SmithingUpgrades.Kind.REFUSE, smithing.decide(id, template, "netherite_ingot").kind(), id);
        }
    }

    /** It never wears: every weapon is unbreakable (Ben, 2026-12-20). CONTROL: an iron pickaxe has a maximum. */
    @Test
    void itHasNoDurability() {
        for (String id : List.of(ID, "soul_knife", "iron_sword")) {
            WeaponDefinition w = weapon(id);
            assertTrue(GearItems.unbreakable(w), id);
            assertEquals(250, ShippedDurability.materialMaxOf(w), id + ": the base item would wear");
            assertEquals(0, ShippedDurability.maxOf(w), id + ": the mint writes no maximum");
        }
        GearDefinition pickaxe = CatalogueShippedContent.gear().stream().filter(g -> g.id().equals("iron_pickaxe")).findFirst().orElseThrow();
        assertTrue(ShippedDurability.maxOf(pickaxe) > 0, "CONTROL: a tool does wear");
    }

    private static List<String> ids(List<EnchantRoll.Rollable> pool) {
        return pool.stream().map(EnchantRoll.Rollable::enchantId).sorted().toList();
    }

    /**
     * S5, BEN: its own Unique enchant, "None". The three pools as the roll sees them (its real durability: none), equal to
     * the Iron Sword's. CONTROL: the Bone Club's own column is not empty.
     */
    @Test
    void itRollsWhatTheIronSwordRolls() {
        var roster = EnchantRollItems.roster(ManaNecklaceContentTest.shippedEnchants().all());
        WeaponDefinition club = weapon("bone_club");
        assertEquals(List.of("drumming_beat"), ids(EnchantRoll.weaponPoolFor(club.id(), ShippedDurability.has(club),
                GearClass.MELEE, roster)), "CONTROL");
        for (String id : List.of(ID, "iron_sword")) {
            WeaponDefinition w = weapon(id);
            EnchantRoll.Has has = ShippedDurability.has(w);
            assertEquals(List.of(), ids(EnchantRoll.weaponPoolFor(w.id(), has, GearClass.MELEE, roster)), id + ": Unique");
            assertEquals(List.of("kinetic_tremors"), ids(EnchantRoll.uniquePoolFor(w.gearElement(), has, GearClass.MELEE, roster)),
                    id + ": Elemental");
            assertEquals(List.of("critical", "looting", "sharpness"), ids(EnchantRoll.normalPoolFor(has, GearClass.MELEE, roster)),
                    id + ": Common");
        }
    }
}
