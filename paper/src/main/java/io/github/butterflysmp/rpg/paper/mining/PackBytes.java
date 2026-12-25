package io.github.butterflysmp.rpg.paper.mining;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * THE PROJECT RESOURCE PACK'S BYTES, AND THE PACK AS A FILE (L1, the seat's Playtest part 2, 2026-12-11).
 *
 * <p>Moved out of {@link MiningPack}, which still serves these bytes in dev and keeps its old names for them, so that
 * <b>this class touches the JDK and nothing else</b>: no Bukkit, no Adventure. That is what lets
 * {@code scripts/live-bundle.sh} build the same zip with no server, as {@code java -cp <the plugin jar> } this class
 * {@code <folder>}: the same code, reading the same jar's {@code resourcepack/}, so the same bytes. A class that named a
 * Bukkit type could not be loaded without the server's classes on the path.
 *
 * <ul>
 *   <li><b>Built</b> in memory in the fixed order of {@link #FILES}, every entry's time fixed, so the SHA-1 is the same
 *       for the same bytes, on any machine and in any time zone ({@code PackFileTest}). F-M11: {@code .gitattributes}
 *       pins the JSON and mcmeta files to LF and the PNGs to binary, so the bytes are the same on every checkout.</li>
 *   <li><b>Written</b> at every enable to {@code plugins/Rpg/pack/rpg-pack.zip} and its hex SHA-1 to
 *       {@code rpg-pack.sha1}, one line. A file already holding those bytes is left alone; any other is replaced by a
 *       temporary file and an atomic move, so a reader never sees half a zip.</li>
 * </ul>
 */
public final class PackBytes {

    public static final String ROOT = "resourcepack/";
    /** The folder under the plugin's data folder, and the two files in it. */
    public static final String FOLDER = "pack";
    public static final String ZIP = "rpg-pack.zip";
    public static final String SHA1 = "rpg-pack.sha1";
    /** The pack's id: the one {@link MiningPack} offers in dev, and the bundle's {@code resource-pack-id}. */
    public static final java.util.UUID PACK_ID =
            java.util.UUID.nameUUIDFromBytes("rpg-project-pack".getBytes(StandardCharsets.UTF_8));

    /** Every file in the pack, in zip order. {@code MiningPackTest} asserts this matches the tree. */
    public static final List<String> FILES = List.of(
            "pack.mcmeta",
            "assets/rpg/items/mining/crack.json",
            "assets/rpg/items/mining/iron_patch_small.json",
            "assets/rpg/items/mining/iron_patch_medium.json",
            "assets/rpg/items/mining/iron_patch_large.json",
            "assets/rpg/items/mining/iron_patch_extra_large.json",
            "assets/rpg/items/mining/spot.json",
            "assets/rpg/models/item/mining/crack.json",
            "assets/rpg/models/item/mining/iron_patch_small.json",
            "assets/rpg/models/item/mining/iron_patch_medium.json",
            "assets/rpg/models/item/mining/iron_patch_large.json",
            "assets/rpg/models/item/mining/iron_patch_extra_large.json",
            "assets/rpg/models/item/mining/spot.json",
            "assets/rpg/textures/item/mining/crack.png",
            "assets/rpg/textures/item/mining/iron_patch_small.png",
            "assets/rpg/textures/item/mining/iron_patch_medium.png",
            "assets/rpg/textures/item/mining/iron_patch_large.png",
            "assets/rpg/textures/item/mining/iron_patch_extra_large.png",
            "assets/rpg/textures/item/mining/spot.png",
            // THE WAYPOINT MARKER (the seat's W5, 2026-12-03): a frame with a lit, moving face; SEAT PLACEHOLDER art.
            "assets/rpg/items/waypoint/pylon.json",
            "assets/rpg/items/waypoint/rift.json",
            "assets/rpg/models/item/waypoint/pylon.json",
            "assets/rpg/models/item/waypoint/rift.json",
            "assets/rpg/textures/item/waypoint/frame.png",
            "assets/rpg/textures/item/waypoint/pylon_face.png",
            "assets/rpg/textures/item/waypoint/pylon_face.png.mcmeta",
            "assets/rpg/textures/item/waypoint/rift_face.png",
            "assets/rpg/textures/item/waypoint/rift_face.png.mcmeta",
            // THE BOW ENGINE'S PULL FRAMES (the Ranger rework, T6 and N5, 2026-12-05): vanilla's bow.json for a bow whose draw is NOT 20, use_duration
            // scaled 1/draw_ticks (BowModels; BowModelsTest binds each scale to its bow's N).
            "assets/rpg/items/bow/short_bow.json",
            "assets/rpg/items/bow/withered_shortbow.json",
            "assets/rpg/items/bow/tattered_bow.json",
            // THE GILDED BOW'S SKIN (pack/b-gilded-bow-skin, 2026-12-13): BEN'S ART, his four 16x16 pictures copied byte for
            // byte. Its item definition is vanilla's bow.json with only the four models changed (scale 0.05, its draw is 20);
            // each model is vanilla's bow model with only the picture changed, so it is held as a vanilla bow is. BowModels
            // gives a bow its rpg:bow/ model only when its definition is in this list; WeaponModelsPackTest walks the rest.
            "assets/rpg/items/bow/gilded_bow.json",
            "assets/rpg/models/item/bow/gilded_bow.json",
            "assets/rpg/models/item/bow/gilded_bow_pulling_0.json",
            "assets/rpg/models/item/bow/gilded_bow_pulling_1.json",
            "assets/rpg/models/item/bow/gilded_bow_pulling_2.json",
            "assets/rpg/textures/item/bow/gilded_bow.png",
            "assets/rpg/textures/item/bow/gilded_bow_pulling_0.png",
            "assets/rpg/textures/item/bow/gilded_bow_pulling_1.png",
            "assets/rpg/textures/item/bow/gilded_bow_pulling_2.png",
            // THE GILDED CROSSBOW'S SKIN (pack/c-gilded-crossbow-skin, 2026-12-13): BEN'S ART, his five 16x16 pictures copied
            // byte for byte. Its item definition is vanilla's crossbow.json with only the model names changed (the firework
            // case, which he drew no picture for, names his arrow model); each model is vanilla's crossbow model with only
            // the picture changed. BowModels gives a crossbow its rpg:crossbow/ model only when its definition is listed here.
            "assets/rpg/items/crossbow/gilded_crossbow.json",
            "assets/rpg/models/item/crossbow/gilded_crossbow.json",
            "assets/rpg/models/item/crossbow/gilded_crossbow_pulling_0.json",
            "assets/rpg/models/item/crossbow/gilded_crossbow_pulling_1.json",
            "assets/rpg/models/item/crossbow/gilded_crossbow_pulling_2.json",
            "assets/rpg/models/item/crossbow/gilded_crossbow_arrow.json",
            "assets/rpg/textures/item/crossbow/gilded_crossbow_standby.png",
            "assets/rpg/textures/item/crossbow/gilded_crossbow_pulling_0.png",
            "assets/rpg/textures/item/crossbow/gilded_crossbow_pulling_1.png",
            "assets/rpg/textures/item/crossbow/gilded_crossbow_pulling_2.png",
            "assets/rpg/textures/item/crossbow/gilded_crossbow_arrow.png",
            // THE SLINGSHOT'S WIND-UP (S4, 2026-12-06): SEAT PLACEHOLDER art for Ben to skin. Was a stick at rest; vanilla's
            // bow pull frames while wound, use_duration scaled 1/wind_ticks (SlingshotItems; SlingshotModelTest).
            // AT REST, BEN'S PICTURE (pack/e-slingshot-rest, 2026-12-14): his 16x16 slingshot.png copied byte for byte, on a
            // model that is vanilla's stick model with only the picture changed, so it is held as the stick was. The three
            // in-use frames are still vanilla's bow pulling frames: Ben has not drawn his own. The Gilded Slingshot borrows it.
            "assets/rpg/items/slingshot/slingshot.json",
            "assets/rpg/models/item/slingshot/slingshot.json",
            "assets/rpg/textures/item/slingshot/slingshot.png",
            // THE BLAST FUNGUS (the Blast Fungus item piece, 2026-12-20): BEN'S ART, his 16x16 "Blast Fungus.png" copied
            // byte for byte as blast_fungus.png. Its item definition and model are vanilla's popped_chorus_fruit ones with
            // only the names changed, so it is held as that flat item is (WeaponModel: rpg:weapon/<model>).
            "assets/rpg/items/weapon/blast_fungus.json",
            "assets/rpg/models/item/weapon/blast_fungus.json",
            "assets/rpg/textures/item/weapon/blast_fungus.png",
            // THE ICON FONT, rpg:icons (pack/a-fire-icon, 2026-12-13): U+E000 is Fire's damage-number mark. SEAT PLACEHOLDER
            // art, an 8x8 white flame Ben will redraw; white because a bitmap glyph is multiplied by its text's colour, so
            // fire.yml's <gold> paints it (playtest-reads, I2). ElementIconsPackTest binds the font to the content.
            "assets/rpg/font/icons.json",
            "assets/rpg/textures/font/fire.png");

    /**
     * 1980-02-01, NOT 1980-01-01, AND THE PACK'S HASH DEPENDED ON IT (found by {@code PackFileTest}, 2026-12-11). READ,
     * JDK 26.0.1 {@code ZipEntry.setTimeLocal}: a time whose DOS form equals {@code DOSTIME_BEFORE_1980} (2162688, which
     * is exactly 1980-01-01 00:00) takes the branch at offset 105 and sets {@code mtime} from
     * {@code ZoneId.systemDefault()} (offsets 122-136), which then reaches the zip's bytes. So a pack built at 1980-01-01
     * on Ben's machine and on a host in another zone had two hashes. Any later time keeps {@code mtime} null.
     */
    private static final LocalDateTime ENTRY_TIME = LocalDateTime.of(1980, 2, 1, 0, 0);

    private PackBytes() {}

    /** The built pack: its bytes and their hex SHA-1. A record: a class that only holds values. */
    public record Built(byte[] zip, String sha1) {}

    /** The pack this jar ships, built from its own {@code resourcepack/}: the bytes {@link MiningPack} serves. */
    public static Built fromJar() {
        ClassLoader loader = PackBytes.class.getClassLoader();
        byte[] zip = build(name -> loader.getResourceAsStream(ROOT + name));
        return new Built(zip, sha1Hex(zip));
    }

    /** Zips {@link #FILES} in order with fixed entry times. Throws if any file is missing. */
    static byte[] build(Function<String, InputStream> open) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            for (String name : FILES) {
                try (InputStream in = open.apply(name)) {
                    if (in == null) throw new IllegalStateException("resource pack file missing: " + ROOT + name);
                    ZipEntry entry = new ZipEntry(name);
                    entry.setTimeLocal(ENTRY_TIME);
                    out.putNextEntry(entry);
                    in.transferTo(out);
                    out.closeEntry();
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    static String sha1Hex(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Writes the pack into {@code folder} (created if absent) as {@link #ZIP} and {@link #SHA1}. Each file already
     * holding exactly its bytes is left alone; any other is replaced through a temporary file and an atomic move.
     *
     * @return true if either file was written
     */
    public static boolean writeTo(Path folder, Built pack) throws IOException {
        Files.createDirectories(folder);
        boolean zip = replaceUnlessEqual(folder.resolve(ZIP), pack.zip());
        boolean sha1 = replaceUnlessEqual(folder.resolve(SHA1), (pack.sha1() + "\n").getBytes(StandardCharsets.US_ASCII));
        return zip || sha1;
    }

    private static boolean replaceUnlessEqual(Path target, byte[] bytes) throws IOException {
        if (Files.isRegularFile(target) && Arrays.equals(Files.readAllBytes(target), bytes)) return false;
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.write(tmp, bytes);
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        return true;
    }

    /** {@code PACK file=<path> sha1=<hex> bytes=<n>}: the plugin's INFO line at enable, and the bundle's printout. */
    public static String line(String path, Built pack) {
        return "PACK file=" + path + " sha1=" + pack.sha1() + " bytes=" + pack.zip().length;
    }

    /**
     * THE ROUTE THAT NEEDS NO SERVER (L5): {@code java -cp <plugin jar> io.github.butterflysmp.rpg.paper.mining.PackBytes
     * <folder>} writes the two files into {@code <folder>} and prints the line; {@code --id} prints {@link #PACK_ID}.
     * Exit 2 on a wrong argument count.
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("usage: PackBytes <folder> | --id");
            System.exit(2);
        }
        if (args[0].equals("--id")) {
            System.out.println(PACK_ID);
            return;
        }
        Built pack = fromJar();
        Path folder = Path.of(args[0]);
        writeTo(folder, pack);
        System.out.println(line(folder.resolve(ZIP).toString().replace('\\', '/'), pack));
    }
}
