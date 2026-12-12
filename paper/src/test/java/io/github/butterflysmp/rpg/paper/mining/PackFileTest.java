package io.github.butterflysmp.rpg.paper.mining;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.TimeZone;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1 (the seat's Playtest part 2, 2026-12-11): THE PACK AS A FILE. At every enable the plugin writes the pack to
 * {@code plugins/Rpg/pack/rpg-pack.zip} and its SHA-1 to {@code rpg-pack.sha1}, byte for byte what {@link MiningPack}
 * serves, and leaves a file that already holds that hash alone.
 */
class PackFileTest {

    private static MiningPack quietPack() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return new MiningPack(log);
    }

    /** THE FILE'S HASH IS THE SERVED HASH: the bytes MiningPack's own HTTP server answers with, fetched, not assumed. */
    @Test
    void theFilesHashIsTheServedHash(@TempDir Path data) throws Exception {
        PackBytes.Built built = PackBytes.fromJar();
        Path folder = data.resolve("pack");
        assertTrue(PackBytes.writeTo(folder, built), "a fresh folder is written");
        byte[] onDisk = Files.readAllBytes(folder.resolve(PackBytes.ZIP));

        MiningPack pack = quietPack();
        try {
            URI url = pack.serve();
            HttpResponse<byte[]> served = HttpClient.newHttpClient()
                    .send(HttpRequest.newBuilder(url).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
            assertEquals(200, served.statusCode());
            assertArrayEquals(served.body(), onDisk, "the file is byte for byte what the server serves");
            assertEquals(PackBytes.sha1Hex(served.body()), pack.servedSha1(), "and the served hash is of those bytes");
        } finally {
            pack.stop();
        }
        assertEquals(PackBytes.sha1Hex(onDisk) + "\n",
                Files.readString(folder.resolve(PackBytes.SHA1), StandardCharsets.US_ASCII), "hex, one line");
        assertEquals(40, built.sha1().length());
    }

    /**
     * TWO BUILDS OF THE BYTES ARE EQUAL, and under two time zones: the bundle builds the pack on Ben's machine and the
     * live server builds it again on the host's, and {@code server.properties} carries the first build's hash for the
     * second to match. Each entry's time is set as a local date-time, so a zone that moved it would move the hash.
     */
    @Test
    void twoBuildsOfTheBytesAreEqualUnderTwoTimeZones() {
        TimeZone was = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"));   // UTC+14
            byte[] east = PackBytes.fromJar().zip();
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Pago_Pago"));    // UTC-11
            byte[] west = PackBytes.fromJar().zip();
            assertArrayEquals(east, west);
        } finally {
            TimeZone.setDefault(was);
        }
        assertArrayEquals(PackBytes.fromJar().zip(), PackBytes.fromJar().zip());
    }

    /** AN EQUAL FILE IS NOT REWRITTEN: its bytes and its time stay; a file that differs is replaced. */
    @Test
    void anEqualFileIsNotRewrittenAndADifferentOneIs(@TempDir Path data) throws IOException {
        PackBytes.Built built = PackBytes.fromJar();
        Path folder = data.resolve("pack");
        assertTrue(PackBytes.writeTo(folder, built));
        FileTime old = FileTime.fromMillis(1_000_000_000_000L);
        Files.setLastModifiedTime(folder.resolve(PackBytes.ZIP), old);
        Files.setLastModifiedTime(folder.resolve(PackBytes.SHA1), old);

        assertFalse(PackBytes.writeTo(folder, built), "the same pack again writes nothing");
        assertEquals(old, Files.getLastModifiedTime(folder.resolve(PackBytes.ZIP)));
        assertEquals(old, Files.getLastModifiedTime(folder.resolve(PackBytes.SHA1)));

        Files.write(folder.resolve(PackBytes.ZIP), new byte[] {1, 2, 3});
        assertTrue(PackBytes.writeTo(folder, built), "a changed zip is replaced");
        assertArrayEquals(built.zip(), Files.readAllBytes(folder.resolve(PackBytes.ZIP)));
        try (var left = Files.list(folder)) {
            assertEquals(2, left.count(), "no temporary file is left beside the two");
        }
    }

    /** The one INFO line, as the plugin logs it and the bundle prints it. */
    @Test
    void theLineNamesThePathTheHashAndTheSize() {
        PackBytes.Built built = new PackBytes.Built(new byte[] {9, 9}, "ab".repeat(20));
        assertEquals("PACK file=pack/rpg-pack.zip sha1=" + "ab".repeat(20) + " bytes=2", PackBytes.line("pack/rpg-pack.zip", built));
    }
}
