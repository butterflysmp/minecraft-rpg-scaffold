package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.weapon.AmmoDefinition;
import io.github.butterflysmp.rpg.core.weapon.AmmoRegistry;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.SlingshotShot;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.AmmoLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S4, S5 AND S7 ON THE SHIPPED CONTENT (the seat's brief, 2026-12-06). Every number a gate row binds about a slingshot
 * shot is EXECUTED here, on the shipped {@code slingshot.yml}, {@code bow.yml} and {@code content/ammo/}, through the
 * functions the server runs: {@code SlingshotShot.of} for the speed and the ammunition's term, and {@code HitDamage} for
 * what a hit sends.
 */
class SlingshotContentTest {

    private static Logger quiet() {
        Logger log = Logger.getLogger("SlingshotContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    private static final WeaponRegistry WEAPONS = new WeaponLoader(quiet()).loadAll(new File("src/main/resources/content/weapons"));
    private static final AmmoRegistry AMMO = new AmmoLoader(quiet(), name -> true).loadAll(new File("src/main/resources/content/ammo"));

    private static double drawSpeed(String id) {
        CastSpec cast = WEAPONS.find(id).orElseThrow().trigger(WeaponDefinition.DRAW_TRIGGER).orElseThrow().ability().cast();
        return ((CastSpec.Projectile) cast).speed();
    }

    @Test
    void theShippedSlingshotLoadsAsItsType() {
        WeaponDefinition s = WEAPONS.find("slingshot").orElseThrow();
        assertEquals(RangerType.SLINGSHOT, s.storeType());
        assertEquals(12, s.windTicks(), "Ben's 0.6 s");
        assertEquals(6.0, s.attackDamage(), "SEAT PLACEHOLDER base");
        assertEquals("stick", s.material());
        assertTrue(SlingshotDraw.isSlingshot(s));
        assertEquals(0.5, drawSpeed("slingshot"), "a unit: Ben's half a normal bow's velocity (2026-12-07)");
        assertEquals(3.0, drawSpeed(SlingshotDraw.BOW_ID), "the plain Bow's full-force speed, READ from bow.yml");
        // Nothing else is a slingshot but the Gilded Slingshot. RESTATED 2026-12-12 (B2, the seat's B7): 1 -> 2.
        assertEquals(java.util.Set.of("slingshot", "gilded_slingshot"), WEAPONS.all().stream()
                .filter(SlingshotDraw::isSlingshot).map(WeaponDefinition::id).collect(java.util.stream.Collectors.toSet()));
    }

    /**
     * Every ammunition's shot at score 100, level 1, no enchant, no class bonus, no crit: the speed, and what one hit
     * SENDS ({@code HitDamage.dealt(hitBase(attack, 0, 0), 1.0, 1.0)}, with attack = the base at score 100 plus the
     * shot's term). The dye is listed for completeness; S6 makes its shot deal nothing (PR 5).
     */
    @Test
    void eachAmmunitionsShotOnTheShippedContent() {
        WeaponDefinition s = WEAPONS.find("slingshot").orElseThrow();
        Map<String, String> read = new LinkedHashMap<>();
        for (AmmoDefinition a : AMMO.all()) {
            SlingshotShot shot = SlingshotShot.of(a, a.materials().get(0), drawSpeed("slingshot"),
                    drawSpeed(SlingshotDraw.BOW_ID), 100);
            double attack = GearScore.scaledDamage(s.attackDamage(), 100) + shot.attackBonus();
            double sent = HitDamage.dealt(HitDamage.hitBase(attack, 0.0, 0.0), 1.0, 1.0);
            read.put(a.id(), String.format(java.util.Locale.ROOT, "speed=%.3f bonus=%.3f crit=%.3f sent=%.3f",
                    shot.speed(), shot.attackBonus(), shot.critBonus(), sent));
        }
        assertEquals(Map.of(
                "amethyst_shard", "speed=1.875 bonus=9.000 crit=0.100 sent=15.000",
                "copper_nugget", "speed=1.500 bonus=6.000 crit=0.000 sent=12.000",
                "dye", "speed=1.500 bonus=0.000 crit=0.000 sent=6.000",
                "egg", "speed=2.250 bonus=3.000 crit=0.000 sent=9.000",
                "flint", "speed=3.000 bonus=4.000 crit=0.000 sent=10.000",
                "gold_nugget", "speed=1.125 bonus=12.000 crit=0.000 sent=18.000",
                "iron_nugget", "speed=1.500 bonus=8.000 crit=0.000 sent=14.000",
                "snowball", "speed=2.250 bonus=4.000 crit=0.000 sent=10.000"), read);
    }

    /**
     * S1 (the seat's brief, 2026-12-07; Ben: "half a normal bows velocity. The power numbers should stay the same"). Each
     * ammunition's speed on the SHIPPED slingshot.yml and bow.yml, through {@code SlingshotShot.of}, read from neither
     * file's numbers retyped: half of power x the Bow's full-force speed. The seat executed the same eight figures.
     * The ammunition's power is read too, so a halving moved into the ammo files instead would redden this row.
     */
    @Test
    void s1EachAmmunitionFliesAtHalfABowsVelocity() {
        Map<String, String> read = new LinkedHashMap<>();
        for (AmmoDefinition a : AMMO.all()) {
            SlingshotShot shot = SlingshotShot.of(a, a.materials().get(0), drawSpeed("slingshot"),
                    drawSpeed(SlingshotDraw.BOW_ID), 100);
            read.put(a.id(), String.format(java.util.Locale.ROOT, "power=%.2f speed=%.3f", a.power(), shot.speed()));
        }
        assertEquals(Map.of(
                "gold_nugget", "power=0.75 speed=1.125",
                "copper_nugget", "power=1.00 speed=1.500",
                "iron_nugget", "power=1.00 speed=1.500",
                "amethyst_shard", "power=1.25 speed=1.875",
                "egg", "power=1.50 speed=2.250",
                "snowball", "power=1.50 speed=2.250",
                "flint", "power=2.00 speed=3.000",
                "dye", "power=1.00 speed=1.500"), read);
    }

    /** The release line a gate reads, by named field, for the iron nugget at 12 ticks from slot 0. */
    @Test
    void theReleaseLinesFields() {
        AmmoDefinition iron = AMMO.forMaterial("iron_nugget").orElseThrow();
        // The shipped unit and the shipped Bow's speed (2026-12-07: was a retyped 1.0 and 3.0, so the line a gate reads
        // stayed 3.000 when the slingshot.yml unit moved).
        SlingshotShot shot = SlingshotShot.of(iron, "iron_nugget", drawSpeed("slingshot"),
                drawSpeed(SlingshotDraw.BOW_ID), 100);
        assertEquals("SLINGRELEASE player=Ben weapon=slingshot ticks=12 wind=12 result=shot ammo=iron_nugget"
                        + " item=iron_nugget slot=0 speed=1.500 bonus=8.000 crit=0.000",
                SlingshotDraw.releaseLine("Ben", "slingshot", 12, 12, "shot",
                        new io.github.butterflysmp.rpg.core.weapon.AmmoPick.Picked(0, iron), shot));
        assertEquals("SLINGRELEASE player=Ben weapon=slingshot ticks=11 wind=12 result=below_wind",
                SlingshotDraw.releaseLine("Ben", "slingshot", 11, 12, "below_wind", null, null));
    }

    // ------------------------------------------------------------------ the pack model

    private static final Pattern SCALE = Pattern.compile("\"scale\"\\s*:\\s*([0-9.]+)");

    @Test
    void theModelScalesItsWindUpToWindTicks() throws IOException {
        WeaponDefinition s = WEAPONS.find("slingshot").orElseThrow();
        var key = SlingshotItems.modelOf(s).orElseThrow();
        assertEquals("rpg:slingshot/slingshot", key.asString());
        Path model = Path.of("src/main/resources/resourcepack/assets/rpg/items/" + key.getKey() + ".json");
        Matcher m = SCALE.matcher(Files.readString(model, StandardCharsets.UTF_8));
        assertTrue(m.find(), "no scale in " + model);
        assertEquals(1.0, Double.parseDouble(m.group(1)) * s.windTicks(), 1e-9, "the frames finish at the wind-up");
        assertTrue(SlingshotItems.modelOf(WEAPONS.find("bow").orElseThrow()).isEmpty(), "a bow wears no slingshot model");
        String pack = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/mining/PackBytes.java"));   // the pack's FILES moved here from MiningPack (L1, 2026-12-11)
        assertTrue(pack.contains("\"assets/rpg/items/slingshot/slingshot.json\""), "the pack ships the file");
    }

    /**
     * B3 (2026-12-12): EVERY loaded slingshot, the borrowers included, names a model the pack SHIPS (in PackBytes' list),
     * and that model's frames finish at THIS weapon's wind_ticks. A borrower whose wind-up differs from its model's would
     * show a pull that ends early or late; one naming a model the pack lacks shows the missing-model cube.
     */
    @Test
    void everySlingshotWearsAShippedModelScaledToItsOwnWindTicks() throws IOException {
        String pack = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/mining/PackBytes.java"));
        int slingshots = 0;
        for (WeaponDefinition w : WEAPONS.all()) {
            var key = SlingshotItems.modelOf(w);
            if (key.isEmpty()) continue;
            slingshots++;
            String file = "assets/rpg/items/" + key.get().getKey() + ".json";
            assertTrue(pack.contains("\"" + file + "\""), w.id() + " wears " + key.get() + ", which the pack does not ship");
            Matcher m = SCALE.matcher(Files.readString(Path.of("src/main/resources/resourcepack/" + file), StandardCharsets.UTF_8));
            assertTrue(m.find(), "no scale in " + file);
            assertEquals(1.0, Double.parseDouble(m.group(1)) * w.windTicks(), 1e-9, w.id() + ": the frames finish at its wind-up");
        }
        assertEquals(2, slingshots, "CONTROL: the Slingshot and the Gilded Slingshot");
    }

    // ------------------------------------------------------------------ Ben's picture at rest (pack/e-slingshot-rest)

    private static final Path PACK = Path.of("src/main/resources/resourcepack");

    /**
     * R3 (2026-12-14): THE DEFINITION IS WHAT IT WAS BUT FOR ITS AT-REST MODEL. At rest (not using): Ben's model,
     * {@code rpg:item/slingshot/slingshot}. In use: vanilla's three bow pulling frames, at the same 0.65 and 0.9 and the
     * same scale (1/12, the wind-up), because Ben has not drawn his own. Compared as parsed JSON, whole.
     */
    @Test
    void theDefinitionChangesOnlyItsAtRestModel() throws IOException {
        String expected = """
                {"model": {
                  "type": "minecraft:condition",
                  "on_false": {"type": "minecraft:model", "model": "rpg:item/slingshot/slingshot"},
                  "on_true": {
                    "type": "minecraft:range_dispatch",
                    "entries": [
                      {"model": {"type": "minecraft:model", "model": "minecraft:item/bow_pulling_1"}, "threshold": 0.65},
                      {"model": {"type": "minecraft:model", "model": "minecraft:item/bow_pulling_2"}, "threshold": 0.9}
                    ],
                    "fallback": {"type": "minecraft:model", "model": "minecraft:item/bow_pulling_0"},
                    "property": "minecraft:use_duration",
                    "scale": 0.0833333333
                  },
                  "property": "minecraft:using_item"
                }}""";
        assertEquals(com.google.gson.JsonParser.parseString(expected), com.google.gson.JsonParser.parseString(
                Files.readString(PACK.resolve("assets/rpg/items/slingshot/slingshot.json"), StandardCharsets.UTF_8)));
    }

    /**
     * R2 (2026-12-14): THE AT-REST MODEL IS VANILLA'S STICK MODEL WITH ONLY THE PICTURE CHANGED. READ, the 26.3 client
     * jar ({@code docs/accounts/playtest-reads.md}, R1): {@code models/item/stick.json} is parent
     * {@code minecraft:item/handheld} and one texture, {@code layer0} {@code minecraft:item/stick}. So the slingshot at
     * rest is held exactly as the stick was.
     */
    @Test
    void theAtRestModelIsVanillasStickModelWithOnlyThePictureChanged() throws IOException {
        String expected = """
                {"parent": "minecraft:item/handheld", "textures": {"layer0": "rpg:item/slingshot/slingshot"}}""";
        assertEquals(com.google.gson.JsonParser.parseString(expected), com.google.gson.JsonParser.parseString(
                Files.readString(PACK.resolve("assets/rpg/models/item/slingshot/slingshot.json"), StandardCharsets.UTF_8)));
    }

    /**
     * R5 (2026-12-14): BEN'S PICTURE, BYTE FOR BYTE. Ben: "I have this image for the Slingshot but before I build any of
     * the phases for it. I want to see it in game". The SHA-256 and size are those read on his slingshot.png
     * (2026-12-14, his Downloads folder), which agree with the seat's; 16x16 is read from the PNG's own header.
     */
    @Test
    void thePictureIsBensFileByteForByte() throws IOException, java.security.NoSuchAlgorithmException {
        byte[] png = Files.readAllBytes(PACK.resolve("assets/rpg/textures/item/slingshot/slingshot.png"));
        assertEquals(504, png.length);
        assertEquals("3bf320096ea6cbd809a160f75d2172f5971b715eb7f97a059f712b90981f2a41",
                java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(png)));
        java.nio.ByteBuffer ihdr = java.nio.ByteBuffer.wrap(png, 16, 8);   // IHDR's width then height, big-endian
        assertEquals(16, ihdr.getInt(), "width");
        assertEquals(16, ihdr.getInt(), "height");
    }

    // ------------------------------------------------------------------ the recipe

    @Test
    void theRecipeIsBensTwoByTwo() throws IOException {
        String recipe = Files.readString(Path.of("src/main/resources/content/recipes/slingshot.yml"), StandardCharsets.UTF_8)
                .replace("\r", "");
        assertTrue(recipe.contains("mints: slingshot\n"));
        assertTrue(recipe.contains("shape:\n  - \" T\"\n  - \"SL\"\n"), recipe);
        assertTrue(recipe.contains("  T: string\n  S: stick\n  L: leather\n"), recipe);
        assertTrue(!recipe.contains("craft_result"), "no arrival claim: a plain stick never becomes a slingshot");
    }

    /**
     * Ben, 2026-12-06: "No blue and brown eggs are not ammo". Only {@code minecraft:egg} is. 26.3 has both materials
     * (READ: {@code BLUE_EGG} and {@code BROWN_EGG} in the pinned paper-api's {@code org.bukkit.Material}), so neither is
     * listed, and the lookup takes the names as {@code getType().name()} gives them.
     */
    @Test
    void onlyThePlainEggIsAmmunition() {
        assertTrue(AMMO.forMaterial("EGG").isPresent(), "control: the plain egg is, by the name the spend asks with");
        assertTrue(AMMO.forMaterial("BLUE_EGG").isEmpty(), "the blue egg is not ammunition");
        assertTrue(AMMO.forMaterial("BROWN_EGG").isEmpty(), "the brown egg is not ammunition");
    }
}
