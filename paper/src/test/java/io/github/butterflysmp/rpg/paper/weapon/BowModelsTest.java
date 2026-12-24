package io.github.butterflysmp.rpg.paper.weapon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * T6 OF THE RANGER REWORK (2026-12-05): each drawn bow's pack model scales {@code use_duration} by {@code 1/draw_ticks},
 * so the pull frames and the server's force cannot drift. Read off the SHIPPED content and the SHIPPED pack files.
 *
 * <p>G3 (pack/b-gilded-bow-skin, 2026-12-13): a drawn bow wears {@code rpg:bow/<id>} exactly when the pack ships that
 * item definition ({@link BowModels#modelOf}). Before, a bow whose draw was vanilla's 20 never did; the Gilded Bow is
 * drawn in 20 and wears Ben's skin.
 */
class BowModelsTest {

    private static final Pattern SCALE = Pattern.compile("\"scale\"\\s*:\\s*([0-9.]+)");
    private static final Path PACK = Path.of("src/main/resources/resourcepack");

    private static WeaponRegistry shipped() {
        Logger quiet = Logger.getLogger("BowModelsTest-" + System.nanoTime());
        quiet.setUseParentHandlers(false);
        return new WeaponLoader(quiet).loadAll(new File("src/main/resources/content/weapons"));
    }

    private static double scaleIn(Path model) throws IOException {
        Matcher m = SCALE.matcher(Files.readString(model));
        assertTrue(m.find(), "no scale in " + model);
        double scale = Double.parseDouble(m.group(1));
        assertFalse(m.find(), "one range_dispatch, one scale: " + model);
        return scale;
    }

    @Test
    void everyDrawnBowsModelScalesItsPullToItsOwnDraw() throws IOException {
        Map<String, Integer> checked = new TreeMap<>();
        for (WeaponDefinition weapon : shipped().all()) {
            if (weapon.drawTicks() <= 0) {
                // RESTATED 2026-12-13 (pack/c-gilded-crossbow-skin, X3). Was: "draws nothing and wears no bow model",
                // asserting modelOf is EMPTY. A crossbow whose definition the pack ships now wears rpg:crossbow/<id>
                // (everyShippedCrossbowMintsWithExactlyItsModel holds which); what stays true is that no weapon that
                // draws nothing wears an rpg:bow/ model.
                assertFalse(BowModels.modelOf(weapon).map(k -> k.asString().startsWith("rpg:bow/")).orElse(false),
                        weapon.id() + " draws nothing and wears no bow model");
                continue;
            }
            var key = BowModels.modelOf(weapon);
            Path definition = PACK.resolve("assets/rpg/items/bow/" + weapon.id() + ".json");
            if (key.isEmpty()) {
                // G3 (2026-12-13): no model means no pack file, and only a bow drawn in vanilla's own 20 may go without
                // one (N5, 2026-12-05): its frames are vanilla's, at vanilla's 20, which is its own draw.
                assertFalse(Files.exists(definition), weapon.id() + ": a pack definition no mint reaches");
                assertEquals(20, weapon.drawTicks(), weapon.id() + ": a draw that is not 20 needs its own frames");
                continue;
            }
            assertEquals("rpg:bow/" + weapon.id(), key.get().asString());
            assertTrue(Files.isRegularFile(definition), "missing pack model for " + weapon.id() + ": " + definition);
            double scale = scaleIn(definition);
            assertEquals(1.0, scale * weapon.drawTicks(), 1e-9,
                    weapon.id() + ": scale " + scale + " x draw_ticks " + weapon.drawTicks() + " must be 1");
            checked.put(weapon.id(), weapon.drawTicks());
        }
        // 2026-12-13: + gilded_bow 20 (pack/b-gilded-bow-skin, G3). 2026-12-07: - dev_long_bow (deleted); 2026-12-06: + dev_long_bow (S11)
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): its own definition, 1/18
        assertEquals(Map.of("short_bow", 12, "withered_shortbow", 16, "gilded_bow", 20, "tattered_bow", 18), checked,
                "every bow that wears its own definition, each checked (the loop is not empty)");
    }

    /** G3: what EVERY shipped bow mints with, executed over the shipped content. The Bow and Dragon's Plume as before. */
    @Test
    void everyShippedBowMintsWithExactlyItsModel() {
        Map<String, String> minted = new TreeMap<>();
        for (WeaponDefinition weapon : shipped().all()) {
            if (weapon.drawTicks() <= 0) continue;
            minted.put(weapon.id(), BowModels.modelOf(weapon).map(Object::toString).orElse("none"));
        }
        assertEquals(Map.of(
                "bow", "none",                                   // vanilla's bow, as on master
                "dragons_plume", "none",                         // vanilla's bow, as on master
                "gilded_bow", "rpg:bow/gilded_bow",              // Ben's skin (G3)
                "whisper_of_the_void", "none",                   // R1 (2026-12-18): vanilla's bow; no skin, no new visual
                "tattered_bow", "rpg:bow/tattered_bow",        // 2026-12-24 (u8/i-tattered-bow): its own definition, scaled 1/18
                "short_bow", "rpg:bow/short_bow",                // as on master
                "withered_shortbow", "rpg:bow/withered_shortbow" // as on master
        ), minted);
    }

    /** The mint wears it. Read from SOURCE (mint needs a live ItemMeta): UNGUARDABLE, NOT UNGUARDED, beyond this line. */
    @Test
    void theMintSetsTheModel() throws IOException {
        String raw = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/weapon/WeaponItems.java"));
        String code = raw.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
        assertTrue(code.length() < raw.length(), "comment stripping removed nothing");
        assertTrue(code.contains("BowModels.modelOf(weapon).ifPresent(meta::setItemModel);"));
    }

    @Test
    void theModelIsVanillasBowJsonButForItsScale() throws IOException {
        // READ, the 26.3 client jar: assets/minecraft/items/bow.json, scale 0.05, thresholds 0.65 and 0.9.
        String bow = Files.readString(PACK.resolve("assets/rpg/items/bow/withered_shortbow.json"));
        String shortBow = Files.readString(PACK.resolve("assets/rpg/items/bow/short_bow.json"));
        assertEquals(bow.replaceAll("\"scale\": [0-9.]+", "S"), shortBow.replaceAll("\"scale\": [0-9.]+", "S"),
                "the models differ by their scale and nothing else");
        for (String frame : new String[]{"minecraft:item/bow_pulling_0", "minecraft:item/bow_pulling_1",
                "minecraft:item/bow_pulling_2", "\"threshold\": 0.65", "\"threshold\": 0.9", "minecraft:use_duration"}) {
            assertTrue(bow.contains(frame), frame);
        }
    }

    // ================================================================== G2, the Gilded Bow's skin

    /**
     * G2: THE GILDED BOW'S DEFINITION IS short_bow.json'S SHAPE: the same condition on {@code using_item}, the same
     * thresholds (0.65, 0.9), and only its four models and its scale differ. Its scale (0.05) is held to its draw_ticks
     * by {@link #everyDrawnBowsModelScalesItsPullToItsOwnDraw}.
     */
    @Test
    void theGildedBowsDefinitionIsTheShortBowsShapeWithItsOwnFourModels() throws IOException {
        String gilded = Files.readString(PACK.resolve("assets/rpg/items/bow/gilded_bow.json"));
        String shortBow = Files.readString(PACK.resolve("assets/rpg/items/bow/short_bow.json"));
        String asShortBow = gilded
                .replace("\"rpg:item/bow/gilded_bow_pulling_", "\"minecraft:item/bow_pulling_")
                .replace("\"rpg:item/bow/gilded_bow\"", "\"minecraft:item/bow\"");
        assertEquals(shortBow.replaceAll("\"scale\": [0-9.]+", "S"), asShortBow.replaceAll("\"scale\": [0-9.]+", "S"),
                "the Gilded Bow's definition differs from the Short Bow's by its models and its scale, nothing else");
        for (String model : new String[]{"\"rpg:item/bow/gilded_bow\"", "\"rpg:item/bow/gilded_bow_pulling_0\"",
                "\"rpg:item/bow/gilded_bow_pulling_1\"", "\"rpg:item/bow/gilded_bow_pulling_2\""}) {
            assertEquals(1, gilded.split(Pattern.quote(model), -1).length - 1, model + " named exactly once");
        }
        assertFalse(gilded.contains("minecraft:item/bow"), "no vanilla bow picture left in the Gilded Bow's definition");
    }

    /**
     * G2: THE FOUR MODELS ARE VANILLA'S BOW MODELS WITH ONLY THE PICTURE CHANGED, so the Gilded Bow is held and angled as
     * a vanilla bow is. READ, the 26.3 client jar ({@code docs/accounts/playtest-reads.md}, G1): {@code item/bow} parents
     * {@code item/generated} and carries the four hand transforms below; each {@code bow_pulling_N} parents
     * {@code minecraft:item/bow} and sets only {@code layer0}.
     */
    @Test
    void theGildedBowsFourModelsAreVanillasWithOnlyThePictureChanged() throws IOException {
        JsonObject rest = json("assets/rpg/models/item/bow/gilded_bow.json");
        assertEquals("item/generated", rest.get("parent").getAsString(), "vanilla's item/bow parent, as vanilla spells it");
        assertEquals(JsonParser.parseString("{\"layer0\": \"rpg:item/bow/gilded_bow\"}"), rest.get("textures"));
        assertEquals(JsonParser.parseString(VANILLA_BOW_DISPLAY), rest.get("display"), "vanilla's bow display, unchanged");
        assertEquals(3, rest.size(), "parent, textures, display: nothing else");
        for (int n = 0; n < 3; n++) {
            JsonObject pulling = json("assets/rpg/models/item/bow/gilded_bow_pulling_" + n + ".json");
            assertEquals(JsonParser.parseString("{\"parent\": \"minecraft:item/bow\", \"textures\": {\"layer0\":"
                    + " \"rpg:item/bow/gilded_bow_pulling_" + n + "\"}}"), pulling, "gilded_bow_pulling_" + n);
        }
    }

    /** READ, the 26.3 client jar, {@code assets/minecraft/models/item/bow.json}'s {@code display}, value for value. */
    private static final String VANILLA_BOW_DISPLAY = "{"
            + "\"thirdperson_righthand\": {\"rotation\": [-80, 260, -40], \"translation\": [-1, -2, 2.5], \"scale\": [0.9, 0.9, 0.9]},"
            + "\"thirdperson_lefthand\": {\"rotation\": [-80, -280, 40], \"translation\": [-1, -2, 2.5], \"scale\": [0.9, 0.9, 0.9]},"
            + "\"firstperson_righthand\": {\"rotation\": [0, -90, 25], \"translation\": [1.13, 3.2, 1.13], \"scale\": [0.68, 0.68, 0.68]},"
            + "\"firstperson_lefthand\": {\"rotation\": [0, 90, -25], \"translation\": [1.13, 3.2, 1.13], \"scale\": [0.68, 0.68, 0.68]}"
            + "}";

    /**
     * G2: BEN'S FOUR PICTURES, BYTE FOR BYTE. Each file's SHA-256 is the one read on the files he gave (2026-12-13), and
     * each is 16x16. A re-save, resize or recolour changes the hash and reddens here.
     */
    @Test
    void theGildedBowsFourPicturesAreBensFilesByteForByte() throws IOException, NoSuchAlgorithmException {
        Map<String, String> sha256 = Map.of(
                "gilded_bow", "7bbd1c5defdbfb8278414d745df395c39b6fc70b5de62a74d9065b9f12c7450e",
                "gilded_bow_pulling_0", "108b009092ef94934023f1da82a02493f4b5c10ee35497e748f146d1393f89a6",
                "gilded_bow_pulling_1", "a6ecf1b37ee21df7e5977f3b2410e69f55bc8177bf7075a6869ddbda0915924b",
                "gilded_bow_pulling_2", "8e5508b89be401a8592caaa6bdd9323df780e6af13fdcc413e92ef1f65cbabf3");
        for (var e : sha256.entrySet()) {
            Path png = PACK.resolve("assets/rpg/textures/item/bow/" + e.getKey() + ".png");
            byte[] bytes = Files.readAllBytes(png);
            assertEquals(e.getValue(), HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)), png.toString());
            BufferedImage img = ImageIO.read(png.toFile());
            assertNotNull(img, png + " decodes");
            assertEquals(16, img.getWidth(), png.toString());
            assertEquals(16, img.getHeight(), png.toString());
        }
    }

    // ================================================================== X2 to X6, the Gilded Crossbow's skin

    /**
     * X3 (pack/c-gilded-crossbow-skin, 2026-12-13): WHAT EVERY SHIPPED CROSSBOW MINTS WITH, executed over the shipped
     * content. A crossbow wears {@code rpg:crossbow/<id>} exactly when the pack ships that item definition, the bows' G3
     * rule in the same form. Only the Gilded Crossbow does; every other crossbow mints as on the base, with no item model.
     */
    @Test
    void everyShippedCrossbowMintsWithExactlyItsModel() {
        Map<String, String> minted = new TreeMap<>();
        for (WeaponDefinition weapon : shipped().all()) {
            if (weapon.ranger().map(r -> r.type() != RangerType.CROSSBOW).orElse(true)) continue;
            minted.put(weapon.id(), BowModels.modelOf(weapon).map(Object::toString).orElse("none"));
        }
        assertEquals(Map.of(
                "boltor", "none",                                           // vanilla's crossbow, as on the base
                "breacher", "none",                                         // vanilla's crossbow, as on the base
                "crossbow", "none",                                         // vanilla's crossbow, as on the base
                "dragons_breath", "none",                                   // vanilla's crossbow, as on the base
                "gilded_crossbow", "rpg:crossbow/gilded_crossbow",          // Ben's skin (X3)
                "locust", "none",                                           // vanilla's crossbow, as on the base
                "revenant_repeater", "none"                                 // vanilla's crossbow, as on the base
        ), minted);
    }

    /**
     * READ, the 26.3 client jar, {@code assets/minecraft/items/crossbow.json}, value for value
     * ({@code docs/accounts/playtest-reads.md}, X1): a {@code select} on {@code charge_type} (arrow, rocket), falling back
     * to a {@code condition} on {@code using_item}, whose true branch is a {@code range_dispatch} on
     * {@code crossbow/pull} at 0.58 and 1.0.
     */
    private static final String VANILLA_CROSSBOW_DEFINITION = "{\"model\": {\"type\": \"minecraft:select\", \"cases\": ["
            + "{\"model\": {\"type\": \"minecraft:model\", \"model\": \"minecraft:item/crossbow_arrow\"}, \"when\": \"arrow\"},"
            + "{\"model\": {\"type\": \"minecraft:model\", \"model\": \"minecraft:item/crossbow_firework\"}, \"when\": \"rocket\"}],"
            + "\"fallback\": {\"type\": \"minecraft:condition\","
            + "\"on_false\": {\"type\": \"minecraft:model\", \"model\": \"minecraft:item/crossbow\"},"
            + "\"on_true\": {\"type\": \"minecraft:range_dispatch\", \"entries\": ["
            + "{\"model\": {\"type\": \"minecraft:model\", \"model\": \"minecraft:item/crossbow_pulling_1\"}, \"threshold\": 0.58},"
            + "{\"model\": {\"type\": \"minecraft:model\", \"model\": \"minecraft:item/crossbow_pulling_2\"}, \"threshold\": 1.0}],"
            + "\"fallback\": {\"type\": \"minecraft:model\", \"model\": \"minecraft:item/crossbow_pulling_0\"},"
            + "\"property\": \"minecraft:crossbow/pull\"},"
            + "\"property\": \"minecraft:using_item\"},"
            + "\"property\": \"minecraft:charge_type\"}}";

    /**
     * X2: THE GILDED CROSSBOW'S DEFINITION IS VANILLA'S crossbow.json WITH ONLY THE MODEL NAMES CHANGED. Each vanilla
     * model is renamed to Ben's; the firework case, for which he drew no picture, names his ARROW model. Compared as
     * parsed JSON, so a changed threshold, property, case or branch reddens here.
     */
    @Test
    void theGildedCrossbowsDefinitionIsVanillasWithOnlyTheModelNamesChanged() throws IOException {
        String expected = VANILLA_CROSSBOW_DEFINITION
                .replace("\"minecraft:item/crossbow_arrow\"", "\"rpg:item/crossbow/gilded_crossbow_arrow\"")
                .replace("\"minecraft:item/crossbow_firework\"", "\"rpg:item/crossbow/gilded_crossbow_arrow\"")
                .replace("\"minecraft:item/crossbow_pulling_", "\"rpg:item/crossbow/gilded_crossbow_pulling_")
                .replace("\"minecraft:item/crossbow\"", "\"rpg:item/crossbow/gilded_crossbow\"");
        assertFalse(expected.contains("minecraft:item/"), "CONTROL: every vanilla model name was renamed in the expectation");
        assertEquals(JsonParser.parseString(expected), json("assets/rpg/items/crossbow/gilded_crossbow.json"));
    }

    /**
     * X2: THE FIVE MODELS ARE VANILLA'S CROSSBOW MODELS WITH ONLY THE PICTURE CHANGED, so the Gilded Crossbow is held and
     * angled as a vanilla crossbow is. READ, the 26.3 client jar (X1): {@code item/crossbow} parents
     * {@code item/generated}, pictures {@code item/crossbow_standby} and carries the four hand transforms below; each of
     * {@code crossbow_pulling_N} and {@code crossbow_arrow} parents {@code minecraft:item/crossbow} and sets only
     * {@code layer0}. Vanilla's {@code crossbow_firework} model has no Gilded counterpart: the definition names the arrow.
     */
    @Test
    void theGildedCrossbowsFiveModelsAreVanillasWithOnlyThePictureChanged() throws IOException {
        JsonObject rest = json("assets/rpg/models/item/crossbow/gilded_crossbow.json");
        assertEquals("item/generated", rest.get("parent").getAsString(), "vanilla's item/crossbow parent, as vanilla spells it");
        assertEquals(JsonParser.parseString("{\"layer0\": \"rpg:item/crossbow/gilded_crossbow_standby\"}"), rest.get("textures"));
        assertEquals(JsonParser.parseString(VANILLA_CROSSBOW_DISPLAY), rest.get("display"), "vanilla's crossbow display, unchanged");
        assertEquals(3, rest.size(), "parent, textures, display: nothing else");
        for (String frame : new String[]{"pulling_0", "pulling_1", "pulling_2", "arrow"}) {
            JsonObject model = json("assets/rpg/models/item/crossbow/gilded_crossbow_" + frame + ".json");
            assertEquals(JsonParser.parseString("{\"parent\": \"minecraft:item/crossbow\", \"textures\": {\"layer0\":"
                    + " \"rpg:item/crossbow/gilded_crossbow_" + frame + "\"}}"), model, "gilded_crossbow_" + frame);
        }
    }

    /** READ, the 26.3 client jar, {@code assets/minecraft/models/item/crossbow.json}'s {@code display}, value for value. */
    private static final String VANILLA_CROSSBOW_DISPLAY = "{"
            + "\"thirdperson_righthand\": {\"rotation\": [-90, 0, -60], \"translation\": [2, 0.1, -3], \"scale\": [0.9, 0.9, 0.9]},"
            + "\"thirdperson_lefthand\": {\"rotation\": [-90, 0, 30], \"translation\": [2, 0.1, -3], \"scale\": [0.9, 0.9, 0.9]},"
            + "\"firstperson_righthand\": {\"rotation\": [-90, 0, -55], \"translation\": [1.13, 3.2, 1.13], \"scale\": [0.68, 0.68, 0.68]},"
            + "\"firstperson_lefthand\": {\"rotation\": [-90, 0, 35], \"translation\": [1.13, 3.2, 1.13], \"scale\": [0.68, 0.68, 0.68]}"
            + "}";

    /**
     * X6: BEN'S FIVE PICTURES, BYTE FOR BYTE. Each SHA-256 is the one read on the files he gave (2026-12-13, his folder
     * "Gilded Crossbow"), and equal to the seat's; each is 16x16. A re-save, resize or recolour changes the hash.
     */
    @Test
    void theGildedCrossbowsFivePicturesAreBensFilesByteForByte() throws IOException, NoSuchAlgorithmException {
        Map<String, String> sha256 = Map.of(
                "gilded_crossbow_standby", "92b60200c7dfccaa80f4b00dd19fa68e621faaf00eb93a11ef8a9537e20fdc00",
                "gilded_crossbow_pulling_0", "f138ca0ac5feeb74bd681b960a8247c5c8b534c56faddce58825876e56fc97ad",
                "gilded_crossbow_pulling_1", "402e8ed1306c779e9ed9c4e3ba4546e0048b96dbf0d1b663a609f6ecacbba001",
                "gilded_crossbow_pulling_2", "9277dc8955b1f58b1d944273a858ee1a61ab8f78b9a2e3bcf496ce1b52ce4d9a",
                "gilded_crossbow_arrow", "727d4ea5edccbc018a360d82e20d370faacd18a95c229314cbb83ad6ff84d1a7");
        for (var e : sha256.entrySet()) {
            Path png = PACK.resolve("assets/rpg/textures/item/crossbow/" + e.getKey() + ".png");
            byte[] bytes = Files.readAllBytes(png);
            assertEquals(e.getValue(), HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)), png.toString());
            BufferedImage img = ImageIO.read(png.toFile());
            assertNotNull(img, png + " decodes");
            assertEquals(16, img.getWidth(), png.toString());
            assertEquals(16, img.getHeight(), png.toString());
        }
    }

    private static JsonObject json(String rel) throws IOException {
        return JsonParser.parseString(Files.readString(PACK.resolve(rel))).getAsJsonObject();
    }
}
