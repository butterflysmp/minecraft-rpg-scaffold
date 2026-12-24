package io.github.butterflysmp.rpg.paper.mining;

import io.github.butterflysmp.rpg.core.mining.OreDefinition;
import io.github.butterflysmp.rpg.core.mining.VeinSize;
import io.github.butterflysmp.rpg.core.mining.VeinSizeRegistry;
import io.github.butterflysmp.rpg.paper.content.MiningContentLoader;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The project resource pack, validated without a boot (PLAN-mining.md 5.8). Re-implements the
 * spike's {@code MineSpikePackTest} checks for slice 1's three models, and adds the two the seat
 * ruled S1-b must have: every ore model id is in the pack (the same lookup ContentValidator uses at
 * boot), and the pack's text files are LF so the hash does not depend on the checkout (F-M11).
 *
 * <p>It CANNOT validate what the client does with the pack: whether it accepts it, and how the
 * models look on screen. Those are gate rows (M-PACK, M-LOOK).
 */
class MiningPackTest {

    private static final Path ROOT = Path.of("src/main/resources/resourcepack");

    private static String read(String rel) {
        try {
            return Files.readString(ROOT.resolve(rel), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<String> treeFiles() throws IOException {
        try (Stream<Path> walk = Files.walk(ROOT)) {
            return walk.filter(Files::isRegularFile)
                    .map(p -> ROOT.relativize(p).toString().replace('\\', '/'))
                    .sorted().toList();
        }
    }

    @Test
    void theFileListIsExactlyTheTree() throws IOException {
        assertEquals(new TreeSet<>(treeFiles()), new TreeSet<>(MiningPack.FILES),
                "MiningPack.FILES must name every file under resourcepack/ and nothing else");
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 58 -> 59, its pull-frame item definition
        assertEquals(59, MiningPack.FILES.size(),   // 2026-12-20: 55 -> 58, + the Blast Fungus's item definition, model and Ben's picture (the Blast Fungus item piece). 2026-12-14: 53 -> 55, + the Slingshot's at-rest model and Ben's picture (pack/e-slingshot-rest). 2026-12-13: 42 -> 53, + the Gilded Crossbow's skin: 1 item definition, 5 models, 5 pictures (pack/c-gilded-crossbow-skin). 2026-12-13: 33 -> 42, + the Gilded Bow's skin: 1 item definition, 4 models, 4 pictures (pack/b-gilded-bow-skin). 2026-12-13: 31 -> 33, + the icon font and its flame (pack/a-fire-icon). 2026-12-07: - the dev bow's frames (deleted). 2026-12-06: + the dev bow's frames (S11); + the slingshot's item definition (S4)
                "pack.mcmeta + 6 item definitions + 6 models + 6 textures (S2: four patch sizes, a spot, a crack)"
                        + " + the waypoint marker's 9: 2 item definitions, 2 models, 3 textures, 2 animations"
                        + " + the two short bows' pull-frame item definitions (T6 and N5, 2026-12-05)"
                        + " + the icon font rpg:icons and its one picture (2026-12-13)"
                        + " + the Gilded Bow's skin: its item definition, 4 models and Ben's 4 pictures (2026-12-13)"
                        + " + the Gilded Crossbow's skin: its item definition, 5 models and Ben's 5 pictures (2026-12-13)"
                        + " + the Slingshot's at-rest model and Ben's picture (2026-12-14)"
                        + " + the Blast Fungus's item definition, model and Ben's picture (2026-12-20)");
    }

    /**
     * EXACTLY 97.1, WHAT 26.3 EXPECTS, AND NOTHING REACHING BACK (the seat's ruling on S2, 2026-12-04: the server is 26.3
     * only). READ, the 26.3 jars: {@code SharedConstants.RESOURCE_PACK_FORMAT_MAJOR = 97}, {@code _MINOR = 1};
     * {@code PackFormat.fullCodec} reads a format as an int (major only, the minor defaulting to 0 in {@code min_format}
     * and to {@code Integer.MAX_VALUE} in {@code max_format}) or as {@code [major, minor]}, so a bare {@code 97} as the
     * max would declare 97.0 to 97.max. Above {@code lastPreMinorVersion} (64 for resources) only {@code min_format}
     * and {@code max_format} are read; {@code pack_format} and {@code supported_formats} are the old fields.
     */
    @Test
    void packMcmetaDeclaresExactly97Point1() {
        String mcmeta = read("pack.mcmeta").replace("\r", "");
        assertTrue(mcmeta.contains("\"min_format\": [97, 1]"), mcmeta);
        assertTrue(mcmeta.contains("\"max_format\": [97, 1]"), mcmeta);
        for (String old : new String[] {"pack_format", "supported_formats", ": 84"}) {
            assertFalse(mcmeta.contains(old), "no " + old + ": " + mcmeta);
        }
    }

    @Test
    void everyItemDefinitionResolvesToAModelAndEveryModelToATexture() throws IOException {
        Pattern model = Pattern.compile("\"model\":\\s*\"rpg:([^\"]+)\"");
        Pattern texture = Pattern.compile("\"(?:face|particle|frame)\":\\s*\"rpg:([^\"]+)\"");
        int items = 0, textures = 0;
        for (String f : MiningPack.FILES) {
            if (!f.startsWith("assets/rpg/items/")) continue;
            // The bows' pull frames (T6, 2026-12-05) are vanilla's own minecraft:item/bow models: BowModelsTest holds them.
            // The Gilded Bow's (2026-12-13) are the pack's own rpg:item/bow models: WeaponModelsPackTest walks them.
            if (f.startsWith("assets/rpg/items/bow/")) continue;
            // The Gilded Crossbow's (2026-12-13, pack/c-gilded-crossbow-skin) are the pack's own rpg:item/crossbow models,
            // pictured through layer0, which this walk does not read: WeaponModelsPackTest walks them.
            if (f.startsWith("assets/rpg/items/crossbow/")) continue;
            // The slingshot's placeholder (S4, 2026-12-06) is vanilla's stick and bow frames too: SlingshotContentTest holds it.
            // (2026-12-14, pack/e-slingshot-rest: at rest it is now the pack's rpg:item/slingshot/slingshot, pictured through
            // layer0, which this walk does not read: WeaponModelsPackTest walks it.)
            if (f.startsWith("assets/rpg/items/slingshot/")) continue;
            // The Blast Fungus's (2026-12-20, the Blast Fungus item piece) is the pack's own rpg:item/weapon model, pictured
            // through layer0, which this walk does not read: WeaponModelsPackTest walks it.
            if (f.startsWith("assets/rpg/items/weapon/")) continue;
            items++;
            Matcher m = model.matcher(read(f));
            assertTrue(m.find(), f + " names no rpg model");
            String modelFile = "assets/rpg/models/" + m.group(1) + ".json";
            assertTrue(Files.isRegularFile(ROOT.resolve(modelFile)), f + " -> missing " + modelFile);
            Matcher t = texture.matcher(read(modelFile));
            while (t.find()) {
                textures++;
                String png = "assets/rpg/textures/" + t.group(1) + ".png";
                assertTrue(Files.isRegularFile(ROOT.resolve(png)), modelFile + " -> missing " + png);
            }
        }
        assertEquals(8, items, "6 mining, 2 waypoint");
        assertEquals(18, textures, "a face and a particle texture per mining model; a frame, a face and a particle per"
                + " waypoint model");
    }

    @Test
    void theTexturesDecodeAndEachPatchIsDrawnAtItsSizesAspect() throws IOException {
        // S2 (the seat's ruling 6): one flat model per size, scaled (width, height, 1) by the display,
        // so each texture is drawn at 16 pixels per block of ITS size, read from the shipped YAML.
        VeinSizeRegistry sizes = new MiningContentLoader(Logger.getAnonymousLogger())
                .loadVeinSizes(new File("src/main/resources/content/vein_sizes"));
        assertEquals(4, sizes.size(), "small, medium, large, extra_large");
        for (VeinSize size : sizes.all()) {
            String png = "assets/rpg/textures/item/mining/iron_patch_" + size.id() + ".png";
            BufferedImage patch = ImageIO.read(ROOT.resolve(png).toFile());
            assertNotNull(patch, png);
            assertEquals(size.width() * 16, patch.getWidth(), size.id() + ": " + size.width() + " blocks x 16");
            assertEquals(size.height() * 16, patch.getHeight(), size.id() + ": " + size.height() + " blocks x 16");
        }
        for (String id : List.of("spot", "crack")) {
            BufferedImage img = ImageIO.read(ROOT.resolve("assets/rpg/textures/item/mining/" + id + ".png").toFile());
            assertNotNull(img, id);
            assertEquals(16, img.getWidth(), id);
            assertEquals(16, img.getHeight(), id);
        }
    }

    @Test
    void theZipIsTheSameBytesOnTwoBuilds() {
        ClassLoader loader = MiningPackTest.class.getClassLoader();
        byte[] a = MiningPack.build(name -> loader.getResourceAsStream(MiningPack.ROOT + name));
        byte[] b = MiningPack.build(name -> loader.getResourceAsStream(MiningPack.ROOT + name));
        assertArrayEquals(a, b);
        assertEquals(MiningPack.sha1Hex(a), MiningPack.sha1Hex(b));
        assertEquals(40, MiningPack.sha1Hex(a).length());
    }

    @Test
    void theTextFilesAreLfSoTheHashDoesNotDependOnTheCheckout() throws IOException {
        // F-M11: .gitattributes pins resourcepack/**/*.json and *.mcmeta to eol=lf. Maven copies the
        // working tree into the jar, so a CR here would change the zip and its SHA-1.
        List<String> withCr = new ArrayList<>();
        int checked = 0;
        for (String f : MiningPack.FILES) {
            if (!(f.endsWith(".json") || f.endsWith(".mcmeta"))) continue;
            checked++;
            for (byte by : Files.readAllBytes(ROOT.resolve(f))) {
                if (by == '\r') { withCr.add(f); break; }
            }
        }
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 37 -> 38, its pull-frame item definition
        assertEquals(38, checked, "the scan reached every text file (13 mining and pack.mcmeta, 6 waypoint, 4 bows, 4 bow models, 1 slingshot, 1 font; 2026-12-07: - the dev bow's frames; 2026-12-13: 22 -> 23, + the icon font; 2026-12-13: 23 -> 28, + the Gilded Bow's definition and 4 models; 2026-12-13: 28 -> 34, + the Gilded Crossbow's definition and 5 models; 2026-12-14: 34 -> 35, + the Slingshot's at-rest model; 2026-12-20: 35 -> 37, + the Blast Fungus's definition and model)");
        assertEquals(List.of(), withCr);
    }

    @Test
    void everyShippedOreModelIsInThePackByTheValidatorsOwnLookup() {
        List<OreDefinition> ores = new ArrayList<>(new MiningContentLoader(Logger.getAnonymousLogger())
                .loadOres(new File("src/main/resources/content/ores")).all());
        assertFalse(ores.isEmpty(), "the shipped ores must load");
        ClassLoader loader = MiningPackTest.class.getClassLoader();
        for (OreDefinition ore : ores) {
            List<String> ids = new ArrayList<>(ore.patchModels().values());
            assertEquals(ore.sizes().size(), ids.size(), "one patch model per size");
            ids.add(ore.spotModel());
            ids.add(ore.crackModel());
            for (String id : ids) {
                NamespacedKey key = NamespacedKey.fromString(id);
                assertNotNull(key, id);
                assertTrue(MiningPack.hasItemModel(loader, key), ore.id() + ": " + id + " is not in the pack");
            }
        }
        // The positive control: a well-formed id the pack does NOT ship is refused by the same lookup.
        assertFalse(MiningPack.hasItemModel(loader, NamespacedKey.fromString("rpg:mining/gold_patch")));
    }
}
