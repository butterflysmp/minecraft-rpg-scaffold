package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.mining.PackBytes;
import io.github.butterflysmp.rpg.paper.weapon.BowModels;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.SlingshotItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE RANGER REBALANCE AND THE THREE GILDED WEAPONS (the seat's brief, 2026-12-12, B1 to B6). Ben, verbatim: "bow damage
 * 14 -> 23 / Crossbow Time between shots 1.0s -> 2.0s / Crossbow Reload time 2s -> 3s"; the Gilded Slingshot, Bow and
 * Crossbow; Heavy Shots on both crossbows.
 *
 * <p>Read off the SHIPPED content, through the loaders the server uses, so a file edit reddens a row here.
 */
public class GildedWeaponsContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    /**
     * B3: the pack's SHA-1. Was a4d838ebdb29f0891f7148d9a87bac192154e96c, the pack before #540 (the seat's figure), until
     * pack/a-fire-icon (2026-12-13) added the icon font and its flame ON PURPOSE (F5): restated to the hash that build
     * printed. Then e351db894bbffd125a1051609b776cd79363a27f (pack/a-fire-icon), until pack/b-gilded-bow-skin
     * (2026-12-13) added Ben's Gilded Bow skin ON PURPOSE (G5): restated to the hash that build printed. The pin still
     * holds what it held: no PR moves the pack's bytes without restating it here. Then
     * 71c536576d9daa5c0c1a33ad0f4745bc9ad4224f (pack/b-gilded-bow-skin), until pack/c-gilded-crossbow-skin (2026-12-13)
     * added Ben's Gilded Crossbow skin ON PURPOSE (X7): restated to the hash that build printed. Then
     * cd32dd7f6062fa5849913665b18e3082f0e5225e (pack/c-gilded-crossbow-skin), until pack/d-fire-flame-art (2026-12-13)
     * put Ben's flame in fire.png and raised the icon's ascent to 8 ON PURPOSE (D3): restated to the hash that build
     * printed. Then 989455fa20676cda14b30d94376c141a27e35503 (pack/d-fire-flame-art), until pack/e-slingshot-rest
     * (2026-12-14) put Ben's slingshot picture on the Slingshot at rest ON PURPOSE (R6): restated to the hash that build
     * printed. Then 382ea14fc7708d369098c1f8b902b1c74f0febef (pack/e-slingshot-rest), until the Blast Fungus item piece
     * (2026-12-20) added Ben's Blast Fungus picture, its model and item definition ON PURPOSE (G7): restated to the hash
     * that build printed. Then 66ad5c7350423898a116248d98333e78a4ff758a (the Blast Fungus item piece), until u8/i-tattered-bow
     * (2026-12-24) added the Tattered Bow's item definition ON PURPOSE (the seat's A1): restated to the hash that build printed.
     *
     * <p>PUBLIC since 2026-12-20 (Update 6 tidy, T1), and this class with it: this is the hash's ONE home, and the gate
     * numbers tests' pack line is built from it ({@code GateSecondUpdateNumbersTest.THIS_HEADS_PACK_LINE}).
     */
    public static final String PACK_SHA1 = "4725ee412d558d1c06e3980fe278d5e9139d440b";

    /** The gilded weapons and their bases (B2). */
    static final Map<String, String> BASE_OF = Map.of(
            "gilded_slingshot", "slingshot",
            "gilded_bow", "bow",
            "gilded_crossbow", "crossbow");

    private static Logger into(List<String> lines) {
        Logger log = Logger.getLogger("GildedWeaponsContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static WeaponRegistry weapons() {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry registry = new WeaponLoader(into(warnings)).loadAll(CONTENT.resolve("weapons").toFile());
        assertTrue(warnings.stream().noneMatch(w -> w.contains("Skipping")), "every shipped weapon loads: " + warnings);
        return registry;
    }

    private static EnchantRegistry enchants(List<String> warnings) {
        return EnchantLoader.withWeapons(into(warnings), ELEMENTS::contains, weapons()::find, false).withTools(ShippedTools.ids())
                .loadAll(CONTENT.resolve("enchants").toFile());
    }

    private static WeaponDefinition weapon(String id) {
        return weapons().find(id).orElseThrow(() -> new AssertionError(id + " did not load"));
    }

    private static AbilityDefinition rightClick(WeaponDefinition w) {
        return w.trigger("right_click").orElseThrow().ability();
    }

    // ================================================================== B1, the rebalance

    @Test
    void b1_theBowHits23() {
        assertEquals(23.0, weapon("bow").attackDamage(), 0.0, "BEN: \"bow damage 14 -> 23\"");
    }

    @Test
    void b1_theCrossbowFiresEvery40AndReloadsIn60_andNothingElseMoved() {
        WeaponDefinition c = weapon("crossbow");
        assertEquals(40, rightClick(c).cooldownTicks(), "BEN: \"Crossbow Time between shots 1.0s -> 2.0s\"");
        assertEquals(60, c.reloadTicks(), "BEN: \"Crossbow Reload time 2s -> 3s\"");
        assertEquals(37.0, c.attackDamage(), 0.0, "unchanged");
        assertEquals(5, c.quiverSize(), "unchanged");
    }

    // ================================================================== B2, the three weapons

    /**
     * Each gilded weapon IS its base's file with ONLY B2's differences. Built as the base with those fields replaced, then
     * compared WHOLE (a record's equals compares every component), with each trigger's ability id moved to the gilded
     * weapon's (an ability's id is its weapon's, so it necessarily differs).
     */
    @Test
    void b2_eachGildedWeaponIsItsBaseWithOnlyBensDifferences() {
        WeaponDefinition slingshot = weapon("slingshot");
        assertEquals(expected(slingshot, "gilded_slingshot", "Gilded Slingshot", 14, slingshot.quiverSize(),
                        slingshot.reloadTicks(), slingshot.craftResult(), Optional.of("slingshot"), -1),
                weapon("gilded_slingshot"));

        WeaponDefinition bow = weapon("bow");
        assertEquals(expected(bow, "gilded_bow", "Gilded Bow", 36, bow.quiverSize(), bow.reloadTicks(), Optional.empty(),
                        Optional.empty(), -1),
                weapon("gilded_bow"));

        WeaponDefinition crossbow = weapon("crossbow");
        assertEquals(expected(crossbow, "gilded_crossbow", "Gilded Crossbow", 76, 6, 60, Optional.empty(),
                        Optional.empty(), 40),
                weapon("gilded_crossbow"));
    }

    /** The base with B2's fields replaced: id, name, rarity uncommon, damage, magazine, reload, craft_result, model, cooldown. */
    private static WeaponDefinition expected(WeaponDefinition base, String id, String name, double damage, int quiver,
                                             int reload, Optional<String> craftResult, Optional<String> model,
                                             int rightClickCooldown) {
        List<TriggerBinding> triggers = new ArrayList<>();
        for (TriggerBinding b : base.triggers()) {
            AbilityDefinition a = b.ability();
            int cooldown = b.input().equals("right_click") && rightClickCooldown >= 0 ? rightClickCooldown : a.cooldownTicks();
            // An ability's id and, for an unnamed trigger, its display name are its WEAPON's (the loader derives both), so
            // they necessarily move with the weapon's id and name; nothing else of the ability may.
            String abilityName = a.displayName().equals(base.displayName()) ? name : a.displayName();
            triggers.add(new TriggerBinding(b.input(), new AbilityDefinition(a.id().replaceFirst("^" + base.id() + "/", id + "/"),
                    abilityName, a.element(), cooldown, a.cost(), a.cast(), a.onHit(), a.description(), a.onCast())));
        }
        var ranger = base.ranger().map(r -> new io.github.butterflysmp.rpg.core.weapon.RangerSpec(r.type(), r.exception(),
                r.drawTicks(), r.chargeFan(), r.windTicks(), model));   // 2026-12-19: no max_damage any more (W2's 384 went to content/durability.yml)
        return new WeaponDefinition(id, name, base.element(), Rarity.UNCOMMON, base.weaponClass(), base.material(), damage,
                base.attackSpeed(), base.sweep(), quiver, reload, triggers, base.flavor(), craftResult, base.unscored(),
                base.critChance(), base.soulHarvesting(), ranger, base.devItem());
    }

    /** B2: uncommon, kinetic, no flair line, no craft_result, not a dev item, loaded on the live server. */
    @Test
    void b2_eachIsUncommonKineticWithNoFlairNoCraftAndNotADevItem() {
        for (String id : BASE_OF.keySet()) {
            WeaponDefinition g = weapon(id);
            assertEquals(Rarity.UNCOMMON, g.rarity(), id);
            assertEquals("kinetic", g.element(), id);
            assertTrue(g.flavor().isEmpty(), id + " ships no flavor: (FLAIR LINES ARE BEN'S ALONE)");
            assertTrue(g.craftResult().isEmpty(), id + " claims no vanilla craft");
            assertFalse(g.devItem(), id + " loads on the live server");
        }
    }

    /**
     * B2, READ OFF THE FILE AS WELL AS THE DEFINITION: no line of a gilded weapon's file is a {@code flavor} key. The
     * definition alone cannot see a SCALAR {@code flavor:}, which the loader warns about and drops (a mutation of one
     * stayed green against the test above, 2026-12-12); the file can. Control: a shipped weapon that HAS one is seen.
     */
    @Test
    void b2_noGildedFileAuthorsAFlavorKey_scalarOrList() throws IOException {
        java.util.regex.Pattern key = java.util.regex.Pattern.compile("(?m)^\\s*flavor\\s*:");
        assertTrue(key.matcher(Files.readString(CONTENT.resolve("weapons").resolve("boltor.yml"), StandardCharsets.UTF_8))
                .find(), "CONTROL: the pattern sees the Boltor's flavor: key");
        for (String id : BASE_OF.keySet()) {
            String text = Files.readString(CONTENT.resolve("weapons").resolve(id + ".yml"), StandardCharsets.UTF_8);
            assertFalse(key.matcher(text).find(), id + ".yml authors a flavor: key (FLAIR LINES ARE BEN'S ALONE)");
        }
    }

    /** B2: no recipe mints a gilded weapon (they are reached by `rpg give` until the loot pass). */
    @Test
    void b2_noRecipeMintsAGildedWeapon() throws IOException {
        Path recipes = CONTENT.resolve("recipes");
        List<Path> files;
        try (Stream<Path> s = Files.list(recipes)) {
            files = s.filter(p -> p.toString().endsWith(".yml")).toList();
        }
        assertFalse(files.isEmpty(), "CONTROL: the recipes were read");
        boolean slingshotControl = false;
        for (Path f : files) {
            String text = Files.readString(f, StandardCharsets.UTF_8);
            slingshotControl |= text.contains("mints: slingshot");
            assertFalse(text.contains("gilded_"), f + " names a gilded weapon");
        }
        assertTrue(slingshotControl, "CONTROL: the search can see a weapon a recipe mints");
    }

    // ================================================================== B3, their look

    /**
     * B3, RESTATED 2026-12-13 (pack/b-gilded-bow-skin, G5). Was {@code b3_..._andTheOthersWearTheirMaterial}, asserting
     * the Gilded Bow wore no model ("a 20-tick draw wears the vanilla bow's look"). It now wears Ben's skin,
     * {@code rpg:bow/gilded_bow}. The Gilded Slingshot still borrows the Slingshot's model, unchanged.
     *
     * <p>RESTATED AGAIN 2026-12-13 (pack/c-gilded-crossbow-skin, X7). Was
     * {@code b3_..._theGildedBowWearsBensSkin_andTheCrossbowWearsItsMaterial}, asserting the Gilded Crossbow wore no
     * model. It now wears Ben's skin, {@code rpg:crossbow/gilded_crossbow}; the plain Crossbow still wears none.
     */
    @Test
    void b3_theGildedSlingshotBorrowsTheSlingshotsModel_andTheGildedBowAndCrossbowWearBensSkins() {
        assertEquals("rpg:slingshot/slingshot", SlingshotItems.modelOf(weapon("gilded_slingshot")).orElseThrow().toString());
        assertEquals("rpg:slingshot/slingshot", SlingshotItems.modelOf(weapon("slingshot")).orElseThrow().toString());
        assertEquals("rpg:bow/gilded_bow", BowModels.modelOf(weapon("gilded_bow")).orElseThrow().toString(),
                "the Gilded Bow wears Ben's skin (G3)");
        assertTrue(SlingshotItems.modelOf(weapon("gilded_bow")).isEmpty(), "and no slingshot model over it");
        assertTrue(SlingshotItems.modelOf(weapon("gilded_crossbow")).isEmpty());
        assertEquals("rpg:crossbow/gilded_crossbow", BowModels.modelOf(weapon("gilded_crossbow")).orElseThrow().toString(),
                "the Gilded Crossbow wears Ben's skin (X3)");
        assertTrue(BowModels.modelOf(weapon("crossbow")).isEmpty(), "the plain Crossbow wears its material, as before");
        assertTrue(SlingshotItems.modelOf(weapon("crossbow")).isEmpty());
        assertEquals("bow", weapon("gilded_bow").material());
        assertEquals("crossbow", weapon("gilded_crossbow").material());
        assertEquals("stick", weapon("gilded_slingshot").material(), "the Slingshot's material, unchanged (PART 2 reads it)");
    }

    /** B3: NO FILE UNDER resourcepack CHANGES unless {@link #PACK_SHA1} is restated with it (last: pack/e-slingshot-rest, R6). */
    @Test
    void b3_thePackIsUnchanged() {
        assertEquals(PACK_SHA1, PackBytes.fromJar().sha1());
    }

    // ================================================================== B4, the pools

    /**
     * B4: EACH GILDED WEAPON'S POOL IN EACH OF THE FOUR SLOTS IS ITS BASE'S, by the pools' own rules (weapon, element,
     * class, quantities). Printed whole, for the report.
     */
    @Test
    void b4_eachGildedWeaponRollsItsBasesPoolsInAllFourSlots() {
        EnchantRegistry enchants = enchants(new ArrayList<>());
        var roster = EnchantRollItems.roster(enchants.all());
        Map<String, List<List<String>>> pools = new TreeMap<>();
        for (String id : List.of("slingshot", "gilded_slingshot", "bow", "gilded_bow", "crossbow", "gilded_crossbow")) {
            WeaponDefinition w = weapon(id);
            List<List<String>> slots = new ArrayList<>();
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                slots.add(EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(w), w.gearElement(),
                        ShippedDurability.has(w), GearClass.of(w.weaponClass()), roster)
                        .stream().map(EnchantRoll.Rollable::enchantId).toList());
            }
            pools.put(id, slots);
            System.out.println("B4 POOLS " + id + " slot0=" + slots.get(0) + " slot1=" + slots.get(1)
                    + " slot2=" + slots.get(2) + " slot3=" + slots.get(3));
        }
        BASE_OF.forEach((gilded, base) -> assertEquals(pools.get(base), pools.get(gilded), gilded + " rolls as " + base));
        assertEquals(List.of("heavy_shots", "piercing"), pools.get("crossbow").get(0),
                "the Crossbow's weapon slot: one of the two, never both (RESTATED 2026-12-12, P1: + piercing)");
        assertFalse(pools.get("crossbow").get(2).isEmpty(), "CONTROL: a normal pool is read");
    }

    // ================================================================== B6, Heavy Shots

    @Test
    void b6_heavyShotsIsAThreeLevelBaseDamageEnchantOfBothCrossbows() {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition h = enchants(warnings).find("heavy_shots").orElseThrow(() -> new AssertionError(warnings.toString()));
        assertEquals("Heavy Shots", h.displayName());
        assertEquals(3, h.maxLevel());
        assertEquals(List.of(4, 8, 12), h.valueByLevel());
        assertEquals(EnchantEffect.BASE_DAMAGE, h.effect());
        assertEquals(GearClass.RANGER, h.gearClass());
        assertEquals(List.of("crossbow", "gilded_crossbow"), h.weapons());
        assertFalse(h.guaranteed(), "not guaranteed");
        assertEquals("+4 damage", EnchantEffectLine.bare(h, 1, GearClass.RANGER));
        assertEquals("+8 damage", EnchantEffectLine.bare(h, 2, GearClass.RANGER));
        assertEquals("+12 damage", EnchantEffectLine.bare(h, 3, GearClass.RANGER));
    }

    /** B6, ELIGIBILITY: heavy_shots is in EXACTLY the two crossbows' pools, in slot 0, and in no slot of any other weapon. */
    @Test
    void b6_heavyShotsRollsOnExactlyTheTwoCrossbowsInTheWeaponSlot() {
        var roster = EnchantRollItems.roster(enchants(new ArrayList<>()).all());
        TreeSet<String> rolls = new TreeSet<>();
        for (WeaponDefinition w : weapons().all()) {
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                boolean in = EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(w), w.gearElement(),
                        ShippedDurability.has(w), GearClass.of(w.weaponClass()), roster)
                        .stream().anyMatch(r -> r.enchantId().equals("heavy_shots"));
                if (in) {
                    assertEquals(EnchantRoll.WEAPON_SLOT, slot, w.id() + " offers it outside the weapon slot");
                    rolls.add(w.id());
                }
            }
        }
        assertEquals(new TreeSet<>(List.of("crossbow", "gilded_crossbow")), rolls);
    }

    // ================================================================== B6, every shipped enchant still loads as it did

    /**
     * B6: "every shipped enchant still loads as it did". Every file loads with no warning, and every enchant naming a
     * weapon by a SCALAR reads back as exactly that one id (so weapon() answers it, as before).
     */
    @Test
    void b6_everyShippedEnchantLoads_andAScalarWeaponReadsAsItsOneId() throws IOException {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry registry = enchants(warnings);
        assertTrue(warnings.isEmpty(), warnings.toString());
        File[] files = CONTENT.resolve("enchants").toFile().listFiles((d, n) -> n.endsWith(".yml"));
        assertEquals(files.length, registry.all().size(), "one enchant per file");
        int scalars = 0;
        for (File f : files) {
            String id = f.getName().replace(".yml", "");
            String line = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8).stream()
                    .filter(l -> l.startsWith("weapon:")).findFirst().orElse(null);
            EnchantDefinition def = registry.find(id).orElseThrow();
            if (line == null) {
                assertTrue(def.weapons().isEmpty(), id);
                continue;
            }
            String value = line.substring("weapon:".length()).replaceAll("#.*", "").trim();
            if (value.startsWith("[")) continue;
            scalars++;
            assertEquals(List.of(value), def.weapons(), id);
            assertEquals(value, def.weapon(), id);
        }
        assertEquals(20, scalars, "CONTROL: the twenty weapon-specific enchants that name one weapon by a scalar (RESTATED 2026-12-22, Territorial, u7/bg-territorial: 19 -> 20, + territorial; RESTATED 2026-12-22, Swarm, u7/bf-swarm: 18 -> 19, + swarm; RESTATED 2026-12-22, Blaze Train, update 7: 17 -> 18, + blaze_train; RESTATED 2026-12-22, Fireball, update 7: 16 -> 17, + fireball; RESTATED 2026-12-18, R1: 14 -> 15, + voidpiercer; RESTATED 2026-12-21, Fragmentation, update 7: 15 -> 16, + fragmentation)");
    }
}
