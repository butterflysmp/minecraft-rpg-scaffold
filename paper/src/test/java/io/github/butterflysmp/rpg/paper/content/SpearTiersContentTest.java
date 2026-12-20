package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.combat.SweepShare;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * THE SEVEN SPEARS AS CONTENT (the seat's brief of 2026-12-14, A1, A2, A5). BEN 2026-12-14: "I'd like to mint spears and
 * bring them up to speed", and to the seat's offer of wooden 7, stone 9, copper 11, golden 13, iron 15, diamond 18,
 * netherite 20: "1. That's fine". Attack speeds are vanilla's per tier as playtest-reads.md SP1 printed them (the seat's
 * ruling); rarity follows the sword of the tier. Every figure is read from the shipped files.
 */
class SpearTiersContentTest {

    /** id, Ben's damage, display name, SP1's attacks a second, rarity, craft_result (netherite none), the tier sword. */
    private record Tier(String id, double damage, String name, double speed, Rarity rarity, String craftResult,
                        String sword) {}

    static final List<Tier> SPEARS = List.of(
            new Tier("wooden_spear", 7, "Wooden Spear", 1.538, Rarity.COMMON, "wooden_spear", "wooden_sword"),
            new Tier("stone_spear", 9, "Stone Spear", 1.333, Rarity.COMMON, "stone_spear", "stone_sword"),
            new Tier("copper_spear", 11, "Copper Spear", 1.176, Rarity.COMMON, "copper_spear", "copper_sword"),
            new Tier("golden_spear", 13, "Golden Spear", 1.053, Rarity.COMMON, "golden_spear", "golden_sword"),
            new Tier("iron_spear", 15, "Iron Spear", 1.053, Rarity.COMMON, "iron_spear", "iron_sword"),
            new Tier("diamond_spear", 18, "Diamond Spear", 0.952, Rarity.UNCOMMON, "diamond_spear", "diamond_sword"),
            new Tier("netherite_spear", 20, "Netherite Spear", 0.870, Rarity.UNCOMMON, null, "netherite_sword"));

    private static Path content() {
        try {
            var url = SpearTiersContentTest.class.getResource("/content");
            assertNotNull(url, "bundled content is missing from the test classpath");
            return Path.of(url.toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Logger quiet(List<String> warnings) {
        Logger log = Logger.getLogger("SpearTiersContentTest-" + System.nanoTime());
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

    private static WeaponRegistry shippedWeapons(List<String> warnings) {
        return new WeaponLoader(quiet(warnings)).loadAll(content().resolve("weapons").toFile());
    }

    /** A1: each spear's numbers and shape, read from its file. No sweep, no flavour, the basic attack only. */
    @Test
    void everySpearCarriesBensNumberAndTheSwordsShape() {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry weapons = shippedWeapons(warnings);
        for (Tier tier : SPEARS) {
            WeaponDefinition w = weapons.find(tier.id()).orElseThrow(() -> new AssertionError("no weapon " + tier.id()));
            assertEquals(tier.damage(), w.attackDamage(), 0.0, tier.id() + ": Ben's number");
            assertEquals(tier.name(), w.displayName(), tier.id() + ": vanilla's name");
            assertEquals(tier.id(), w.material(), tier.id() + ": the vanilla spear of that tier");
            assertEquals(tier.speed(), w.attackSpeed(), 0.0, tier.id() + ": vanilla's speed, as SP1 printed it");
            assertEquals(tier.rarity(), w.rarity(), tier.id() + ": the sword's rarity");
            assertEquals("kinetic", w.element(), tier.id());
            assertEquals(WeaponClass.MELEE, w.weaponClass(), tier.id());
            assertEquals(SweepShare.NONE, w.sweep(), 0.0, tier.id() + ": vanilla never sweeps with a spear");
            assertEquals(List.of(), w.flavor(), tier.id() + ": flair lines are Ben's alone, and he has given none");
            assertEquals(Optional.ofNullable(tier.craftResult()), w.craftResult(), tier.id());
            assertEquals(List.of("left_click"), w.triggers().stream().map(t -> t.input()).toList(),
                    tier.id() + ": the jab only. No right_click: binding one would cancel vanilla's charge (SP6)");
            assertTrue(w.vanillaMeleeTrigger().isPresent(), tier.id() + ": the jab is vanilla-driven, as a sword's swing");
        }
        assertTrue(warnings.stream().noneMatch(m -> SPEARS.stream().anyMatch(t -> m.contains("'" + t.id() + "'"))),
                "no loader warning names a spear: " + warnings);
    }

    /** FLAIR LINES ARE BEN'S ALONE: no spear FILE carries a flavor key, empty or not. */
    @Test
    void noSpearFileCarriesAFlavorKey() throws Exception {
        for (Tier tier : SPEARS) {
            String text = Files.readString(content().resolve("weapons").resolve(tier.id() + ".yml"), StandardCharsets.UTF_8);
            assertFalse(text.lines().anyMatch(l -> l.startsWith("flavor:")), tier.id());
            assertFalse(text.lines().anyMatch(l -> l.startsWith("sweep:")), tier.id());
        }
    }

    /** A1 and A2: one claim per crafted spear across ALL shipped gear; netherite none (it is smithed). */
    @Test
    void exactlyOneGearClaimsEachCraftedSpearAndNoneClaimsNetherite() {
        WeaponRegistry weapons = shippedWeapons(new ArrayList<>());
        List<GearDefinition> all = new ArrayList<>(weapons.all());
        all.addAll(new ShieldLoader(quiet(new ArrayList<>())).loadAll(content().resolve("shields").toFile()).all());
        all.addAll(new ArmorLoader(quiet(new ArrayList<>())).loadAll(content().resolve("armor").toFile()).all());
        all.addAll(new ToolLoader(quiet(new ArrayList<>())).loadAll(content().resolve("tools").toFile()).all());
        List<String> problems = new ArrayList<>();
        CraftResultIndex index = CraftResultIndex.build(all, List.of(), problems::add);
        assertEquals(List.of(), problems, "no contest anywhere in shipped gear");
        for (Tier tier : SPEARS) {
            long claims = all.stream().filter(g -> g.craftResult().equals(Optional.of(tier.id()))).count();
            assertEquals(tier.craftResult() == null ? 0 : 1, claims, tier.id() + " claimed by " + claims);
            if (tier.craftResult() == null) assertTrue(index.forResult(tier.id()).isEmpty(), tier.id());
            else assertEquals(tier.id(), index.forResult(tier.id()).orElseThrow().id(), "crafting " + tier.id());
        }
    }

    /** A2: the smithing table's row, in the sword's form, loads from the shipped file. */
    @Test
    void theNetheriteSpearIsSmithedFromTheDiamondSpearAsTheSwordIs() {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry weapons = shippedWeapons(new ArrayList<>());
        var tools = new ToolLoader(quiet(new ArrayList<>())).loadAll(content().resolve("tools").toFile());
        var armor = new ArmorLoader(quiet(new ArrayList<>())).loadAll(content().resolve("armor").toFile());
        var smithing = new SmithingLoader(quiet(warnings), id -> weapons.find(id).isPresent(), id -> tools.find(id).isPresent(),
                SmithingToolsLoaderTest.armorSlots(armor), m -> true).load(content().resolve("smithing.yml").toFile());
        assertEquals(List.of(), warnings);
        var spear = smithing.all().stream().filter(u -> u.base().equals("diamond_spear")).toList();
        assertEquals(1, spear.size(), "one spear row");
        assertEquals("netherite_spear", spear.get(0).result());
        var sword = smithing.all().stream().filter(u -> u.base().equals("diamond_sword")).findFirst().orElseThrow();
        assertEquals(sword.template(), spear.get(0).template(), "the sword's template");
        assertEquals(sword.addition(), spear.get(0).addition(), "the sword's addition");
    }

    /**
     * A5: a spear's four enchant slots offer what the sword of its tier offers, by the pools' own rules (the weapon slot by
     * the gear's id, the unique slot by element, class and requires, the two normal slots by class and requires). Both are
     * durable, ride nothing, reload nothing.
     */
    @Test
    void aSpearsFourSlotsOfferWhatItsTierSwordsDo() {
        // The REAL registry, built as UniqueSlotContentTest's real() is: with the element and weapon lookups, without which
        // every element-keyed and weapon-keyed enchant is refused and both sides of the comparison read an empty slot.
        WeaponRegistry weapons = shippedWeapons(new ArrayList<>());
        ElementRegistry elements = new ElementLoader(quiet(new ArrayList<>())).loadAll(content().resolve("elements").toFile());
        EnchantRegistry enchants = EnchantLoader.withWeapons(quiet(new ArrayList<>()), id -> elements.find(id).isPresent(),
                weapons::find, false).loadAll(content().resolve("enchants").toFile());
        List<EnchantRoll.Rollable> roster = EnchantRollItems.roster(enchants.all());
        List<String> rosterIds = ids(roster);
        assertTrue(rosterIds.contains("kinetic_tremors") && rosterIds.contains("piercing"),
                "the control: the element-keyed and the weapon-keyed enchants loaded, " + rosterIds);
        for (Tier tier : SPEARS) {
            List<List<String>> spear = pools(weapons.find(tier.id()).orElseThrow(), roster);
            List<List<String>> sword = pools(weapons.find(tier.sword()).orElseThrow(), roster);
            System.out.println("A5 " + tier.id() + " slot0(weapon)=" + spear.get(0) + " slot1(unique)=" + spear.get(1)
                    + " slot2(normal)=" + spear.get(2) + " slot3(normal)=" + spear.get(3) + "  [" + tier.sword() + ": "
                    + sword + "]");
            // 2026-12-14 (N1, ench/b-lunge): the weapon slot is Lunge's, which names the spears and no sword; the other three
            // slots stay the tier sword's.
            assertEquals(List.of("lunge"), spear.get(0), tier.id() + "'s weapon slot");
            assertEquals(sword.subList(1, 4), spear.subList(1, 4), tier.id() + " against " + tier.sword());
        }
        List<List<String>> iron = pools(weapons.find("iron_spear").orElseThrow(), roster);
        assertEquals(List.of("lunge"), iron.get(0), "the weapon slot: Lunge (2026-12-14, ench/b-lunge; it was empty in PR A)");
        assertEquals(List.of("kinetic_tremors"), iron.get(1), "the unique slot: the kinetic element's, as the sword's");
        // RESTATED 2026-12-20 (unbreakable gear, update 6): - unbreaking, the spear and its sword being unbreakable.
        assertEquals(List.of("critical", "looting", "sharpness"), iron.get(2).stream().sorted().toList(),
                "the normal slots: the tier sword's sharpness, + critical, + looting (2026-12-20, update 6)");
    }

    private static List<List<String>> pools(WeaponDefinition w, List<EnchantRoll.Rollable> roster) {
        var gearClass = io.github.butterflysmp.rpg.paper.weapon.GearItems.gearClassOf(w);
        EnchantRoll.Has has = ShippedDurability.has(w);   // the measured durability the roll sees
        List<String> weapon = ids(EnchantRoll.weaponPoolFor(EnchantRollItems.slotZeroKey(w), has, gearClass, roster));
        List<String> unique = ids(EnchantRoll.uniquePoolFor(w.gearElement(), has, gearClass, roster));
        List<String> normal = ids(EnchantRoll.normalPoolFor(has, gearClass, roster));
        return List.of(weapon, unique, normal, normal);
    }

    private static List<String> ids(List<EnchantRoll.Rollable> pool) {
        return pool.stream().map(EnchantRoll.Rollable::enchantId).toList();
    }

    /**
     * A MINTED spear's tooltip, at gear score 100, for all seven: executed through the same WeaponLore.build the sword's
     * test pins. Printed whole (plain and with its colours, by MiniMessage) for the report; pinned whole for the iron and
     * the netherite spear.
     */
    @Test
    void aMintedSpearsTooltipReads() {
        WeaponRegistry weapons = shippedWeapons(new ArrayList<>());
        ElementRegistry elements = new ElementLoader(quiet(new ArrayList<>())).loadAll(content().resolve("elements").toFile());
        java.util.function.Function<String, List<net.kyori.adventure.text.Component>> lore = id ->
                io.github.butterflysmp.rpg.paper.weapon.WeaponLore.build(weapons.find(id).orElseThrow(), elements,
                        java.util.OptionalInt.empty(), java.util.OptionalInt.empty(), java.util.OptionalInt.of(100));
        var plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText();
        var mini = net.kyori.adventure.text.minimessage.MiniMessage.miniMessage();
        for (Tier tier : SPEARS) {
            WeaponDefinition w = weapons.find(tier.id()).orElseThrow();
            System.out.println("TOOLTIP " + tier.id() + " NAME " + mini.serialize(
                    io.github.butterflysmp.rpg.paper.weapon.WeaponItems.displayName(w.displayName(), w.rarity())));
            for (var c : lore.apply(tier.id())) System.out.println("TOOLTIP " + tier.id() + " | " + mini.serialize(c));
        }
        // The speed line is one decimal, as printed by this test's first run (EXECUTED): 1.053 reads 1.1, 0.870 reads 0.9.
        assertEquals(List.of("Gear Score: 100", "Kinetic", "", "Melee Damage: 15", "Attack Speed: 1.1", "",
                "Common Melee Weapon"), lore.apply("iron_spear").stream().map(plain::serialize).toList());
        assertEquals(List.of("Gear Score: 100", "Kinetic", "", "Melee Damage: 20", "Attack Speed: 0.9", "",
                "Uncommon Melee Weapon"), lore.apply("netherite_spear").stream().map(plain::serialize).toList());
    }
}
