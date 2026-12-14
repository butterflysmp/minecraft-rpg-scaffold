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
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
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

    /**
     * D1 (pack/d-fire-flame-art, 2026-12-13): THE FLAME IS BEN'S FILE, byte for byte. Ben: "Here is the fire particle"
     * (Fire_Particle.png, 245 bytes). The seat's stand-in it replaced was 97 bytes, inked on rows 0-6 (F2).
     */
    static final String BENS_FLAME_SHA256 = "09bf7c895d9eba444804610dfc3a020c3a46033231ec95995845c0c07781a312";

    @Test
    void theFlameIsBensPictureByteForByte() throws Exception {
        byte[] bytes = Files.readAllBytes(PACK.resolve("assets/rpg/textures/font/fire.png"));
        assertEquals(245, bytes.length, "Ben's Fire_Particle.png is 245 bytes");
        assertEquals(BENS_FLAME_SHA256, HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
        // Mutation: put the seat's stand-in back -> reddens here.
    }

    /*
     * THE VANILLA DIGITS' BOX (I1, READ from the 26.3 client): the provider for minecraft:font/ascii.png declares
     * ascent 7 and height 8 (its default), and every digit 0-9 inks rows 0 to 6 of its 8x8 cell. ascii.png is
     * Mojang's and is not in this repo, so the digits' rows are carried here as READ figures; they were measured
     * again from the 26.3 jar's ascii.png on 2026-12-13 (pack/d-fire-flame-art, D2), all ten digits rows 0-6.
     */
    private static final int DIGITS_ASCENT = 7;
    private static final int DIGITS_TOP_INKED_ROW = 0;
    private static final int DIGITS_LOWEST_INKED_ROW = 6;

    /**
     * Where a picture's row lands, in pixels relative to the baseline, at scale 1 (height 8 over an 8-pixel cell): the
     * glyph's top edge is drawn {@code ascent} pixels above the baseline, so row {@code r} spans {@code r - ascent} to
     * {@code r + 1 - ascent}. Negative is above the baseline. Both the flame and the digits are placed by this one rule.
     */
    private static int topEdge(int row, int ascent) { return row - ascent; }
    private static int bottomEdge(int row, int ascent) { return row + 1 - ascent; }

    private static int[] inkedRowRange(BufferedImage img) {
        int top = -1, lowest = -1;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) != 0) {
                    if (top < 0) top = y;
                    lowest = y;
                }
            }
        }
        assertTrue(top >= 0, "the picture inks something");
        return new int[] {top, lowest};
    }

    /**
     * D2 (pack/d-fire-flame-art, the seat's ruling, 2026-12-13): THE ICON IS RAISED ONE PIXEL. Ben's flame inks all
     * eight rows, so at the digits' ascent (7) its bottom row would hang one pixel under the digits. At ascent 8 its
     * lowest row lands where the digits' lowest row lands and its top row stands one pixel above theirs. EXECUTED from
     * the picture's own inked rows and the provider's own ascent; the picture is not edited to do it.
     * The ascent is SEAT PLACEHOLDER 2026-12-13, OPEN FOR BEN at the gate.
     */
    @Test
    void theFlameIsDrawnAtTheDigitsSizeAndItsLowestRowLandsOnTheDigitsLowestRow() throws IOException {
        BufferedImage img = ImageIO.read(PACK.resolve("assets/rpg/textures/font/fire.png").toFile());
        assertEquals(8, img.getWidth());
        assertEquals(8, img.getHeight());
        JsonObject p = providers().get(0);
        int height = p.get("height").getAsInt();
        int ascent = p.get("ascent").getAsInt();
        assertEquals(8, height, "the vanilla ascii provider's height (its default, 8), unchanged");
        assertTrue(ascent <= height, "ascent " + ascent + " > height " + height + ": the client refuses the provider");

        int[] rows = inkedRowRange(img);
        assertEquals(0, rows[0], "Ben's flame inks its top row");
        assertEquals(7, rows[1], "Ben's flame inks its bottom row, where the stand-in left it empty");
        int iconBottom = bottomEdge(rows[1], ascent), digitsBottom = bottomEdge(DIGITS_LOWEST_INKED_ROW, DIGITS_ASCENT);
        int iconTop = topEdge(rows[0], ascent), digitsTop = topEdge(DIGITS_TOP_INKED_ROW, DIGITS_ASCENT);
        System.out.printf("D2 rows: icon inked %d-%d at ascent %d -> top %d, bottom %d; digits inked %d-%d at ascent %d -> top %d, bottom %d%n",
                rows[0], rows[1], ascent, iconTop, iconBottom, DIGITS_TOP_INKED_ROW, DIGITS_LOWEST_INKED_ROW, DIGITS_ASCENT, digitsTop, digitsBottom);
        assertEquals(digitsBottom, iconBottom, "the flame's lowest row sits where the digits' lowest row sits");
        assertEquals(digitsTop - 1, iconTop, "the flame's top row stands one pixel above the digits'");
        assertEquals(8, ascent, "raised one pixel above the digits' 7 (the seat's ruling, 2026-12-13)");
        // Mutation: leave the ascent at 7 -> the flame hangs a pixel below the digits -> reddens here.
        // Mutation: set the ascent to 9 -> greater than the height, the client refuses it -> reddens here.
    }
}
