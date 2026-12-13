package io.github.butterflysmp.rpg.paper.content;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.butterflysmp.rpg.paper.mining.PackBytes;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F4 (pack/a-fire-icon, 2026-12-13): CONTENT AND PACK AGREE. Every character a shipped {@code damage_symbol} draws in the
 * pack's font {@code rpg:icons} is provided by that font's file, and every picture the file names is in the pack and in
 * {@link PackBytes#FILES}. Without this, a damage_symbol naming a character the font lacks draws vanilla's missing-glyph
 * box over every hit, and nothing goes red until someone swings in game.
 *
 * <p>Read off the SHIPPED content through the loader the server runs, and the shipped font file. The pack's own client
 * schema (a bitmap provider's {@code file}, {@code height}, {@code ascent}, {@code chars}; the texture under
 * {@code textures/}) is READ from the 26.3 client jar: {@code docs/accounts/playtest-reads.md}, I1.
 */
class ElementIconsPackTest {

    private static final Path PACK = Path.of("src/main/resources/resourcepack");
    private static final Key ICONS = Key.key("rpg", "icons");
    /** {@code assets/<namespace>/font/<path>.json}: READ, the 26.3 client's {@code FontManager} ({@code FileToIdConverter.json("font")}). */
    private static final String ICONS_FILE = "assets/rpg/font/icons.json";

    private static ElementRegistry shippedElements() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        ElementRegistry registry = new ElementLoader(log).loadAll(new File("src/main/resources/content/elements"));
        assertEquals(7, registry.all().size(), "all seven shipped elements load");
        return registry;
    }

    /** The codepoints each element's damage_symbol draws in {@code rpg:icons}, by inherited font. Elements drawing none are absent. */
    private static Map<String, Set<Integer>> iconCharsByElement() {
        Map<String, Set<Integer>> out = new TreeMap<>();
        for (ElementDefinition e : shippedElements().all()) {
            if (e.damageSymbol() == null) continue;
            Set<Integer> chars = new TreeSet<>();
            Set<Key> otherFonts = new TreeSet<>();
            walk(e.damageSymbol(), null, chars, otherFonts);
            assertEquals(Set.of(), otherFonts, "element '" + e.id() + "' draws in a font the pack does not ship");
            if (!chars.isEmpty()) out.put(e.id(), chars);
        }
        return out;
    }

    private static void walk(Component c, Key inherited, Set<Integer> iconChars, Set<Key> otherFonts) {
        Key font = c.font() != null ? c.font() : inherited;
        if (c instanceof TextComponent t && !t.content().isEmpty() && font != null) {
            if (font.equals(ICONS)) t.content().codePoints().forEach(iconChars::add);
            else otherFonts.add(font);
        }
        for (Component child : c.children()) walk(child, font, iconChars, otherFonts);
    }

    /** The bitmap providers of the shipped {@code rpg:icons}. */
    private static List<JsonObject> providers() throws IOException {
        JsonObject font = JsonParser.parseString(Files.readString(PACK.resolve(ICONS_FILE), StandardCharsets.UTF_8)).getAsJsonObject();
        List<JsonObject> out = new ArrayList<>();
        for (JsonElement p : font.getAsJsonArray("providers")) out.add(p.getAsJsonObject());
        assertFalse(out.isEmpty(), "the font has providers");
        return out;
    }

    private static Set<Integer> providedChars() throws IOException {
        Set<Integer> chars = new TreeSet<>();
        for (JsonObject p : providers()) {
            assertEquals("bitmap", p.get("type").getAsString());
            for (JsonElement row : p.getAsJsonArray("chars")) row.getAsString().codePoints().filter(cp -> cp != 0).forEach(chars::add);
        }
        return chars;
    }

    /** {@code "rpg:font/fire.png"} to {@code assets/rpg/textures/font/fire.png}: READ, {@code BitmapProvider$Definition.load} prefixes {@code textures/}. */
    private static String texturePath(String file) {
        Key key = Key.key(file);
        return "assets/" + key.namespace() + "/textures/" + key.value();
    }

    @Test
    void everyIconCharacterADamageSymbolDrawsIsProvidedByThePacksFont() throws IOException {
        Map<String, Set<Integer>> drawn = iconCharsByElement();
        assertFalse(drawn.isEmpty(), "a positive control: at least one shipped symbol draws in rpg:icons (fire)");
        Set<Integer> provided = providedChars();
        for (var e : drawn.entrySet()) {
            for (int cp : e.getValue()) {
                assertTrue(provided.contains(cp), "element '" + e.getKey() + "' draws U+" + Integer.toHexString(cp).toUpperCase()
                        + " in rpg:icons, and " + ICONS_FILE + " does not provide it: it would draw as the missing-glyph box");
            }
        }
        // Mutation: change fire's character to one the font does not provide -> reddens here.
    }

    /** F3: ONLY FIRE moved to the pack font. The six other elements draw as before, in the default font. */
    @Test
    void onlyFireDrawsInTheIconFontAndItDrawsExactlyUE000() {
        assertEquals(Map.of("fire", Set.of(0xE000)), iconCharsByElement());
        // Mutation: move a second element's symbol into <font:rpg:icons> -> reddens here.
    }

    @Test
    void everyPictureTheFontNamesIsInThePackAndInPackBytesList() throws IOException {
        assertTrue(PackBytes.FILES.contains(ICONS_FILE), "the font file is zipped");
        int pictures = 0;
        for (JsonObject p : providers()) {
            String png = texturePath(p.get("file").getAsString());
            pictures++;
            assertTrue(PackBytes.FILES.contains(png), png + " is named by the font and missing from PackBytes.FILES");
            assertTrue(Files.isRegularFile(PACK.resolve(png)), png + " is not in the pack's tree");
            BufferedImage img = ImageIO.read(PACK.resolve(png).toFile());
            assertNotNull(img, png + " decodes");

            // READ (26.3 BitmapProvider$Definition): height defaults to 8, ascent is required, ascent > height is refused,
            // and the grid's cells are the image divided by the chars' columns and rows.
            int height = p.has("height") ? p.get("height").getAsInt() : 8;
            int ascent = p.get("ascent").getAsInt();
            assertTrue(ascent <= height, "ascent " + ascent + " > height " + height + ": the client refuses the provider");
            var rows = p.getAsJsonArray("chars");
            int columns = rows.get(0).getAsString().codePointCount(0, rows.get(0).getAsString().length());
            assertEquals(0, img.getWidth() % columns, png + " width splits into its columns");
            assertEquals(0, img.getHeight() % rows.size(), png + " height splits into its rows");
            // A WHITE picture, so the text's colour paints it (I2, READ: text.fsh multiplies the texture by the vertex colour).
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int argb = img.getRGB(x, y);
                    assertTrue((argb >>> 24) == 0 || (argb & 0xFFFFFF) == 0xFFFFFF,
                            png + " pixel (" + x + "," + y + ") is neither transparent nor white: " + Integer.toHexString(argb));
                }
            }
        }
        assertEquals(1, pictures, "one picture: the fire flame");
        // Mutation: leave the picture out of PackBytes.FILES -> reddens here (and in MiningPackTest's tree check).
    }

    /** The placeholder's size and the vanilla digit's box it stands in (F2): 8x8, as the 26.3 ascii.png's cells are. */
    @Test
    void theFlameIsDrawnAtTheDigitsSize() throws IOException {
        BufferedImage img = ImageIO.read(PACK.resolve("assets/rpg/textures/font/fire.png").toFile());
        assertEquals(8, img.getWidth());
        assertEquals(8, img.getHeight());
        JsonObject p = providers().get(0);
        assertEquals(8, p.get("height").getAsInt(), "the vanilla ascii provider's height (its default, 8)");
        assertEquals(7, p.get("ascent").getAsInt(), "the vanilla ascii provider's ascent");
    }
}
