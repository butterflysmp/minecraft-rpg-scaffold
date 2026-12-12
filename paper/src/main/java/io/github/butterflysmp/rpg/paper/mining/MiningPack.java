package io.github.butterflysmp.rpg.paper.mining;

import com.sun.net.httpserver.HttpServer;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * The project resource pack, built from the plugin jar and offered in DEV (PLAN-mining.md 5.8).
 * Re-implemented from the spike's {@code MineSpikePack}; nothing was cherry-picked.
 *
 * <ul>
 *   <li><b>Built</b> in memory from {@code resourcepack/} in the jar, in the fixed order of
 *       {@link #FILES}, with every entry's time fixed, so the SHA-1 is the same for the same bytes.
 *       F-M11: {@code .gitattributes} pins the JSON and mcmeta files to LF and the PNGs to binary,
 *       so the bytes are the same on every checkout.</li>
 *   <li><b>Served</b> by a {@code com.sun.net.httpserver.HttpServer} bound to 127.0.0.1 ONLY,
 *       started on the first offer and stopped on plugin disable (the standing rule). That assumes
 *       the client runs on the server's machine, which spike 1 confirmed for Ben's seat (F-M17).</li>
 *   <li><b>Offered</b> with {@code required(false)}: by {@code /rpg mining pack}, and at join when
 *       {@code mining.dev-pack-on-join} is true (default false). Ben: "it might be better to have it
 *       prompt or toggle for dev work". <b>REQUIRED on the real server is the target, NOT built.</b></li>
 * </ul>
 * Main thread only, apart from the HTTP server's own thread, which only writes the built bytes.
 */
public final class MiningPack {

    /** The pack's bytes live in {@link PackBytes} since L1 (2026-12-11); these names are kept for the tests that read them. */
    static final String ROOT = PackBytes.ROOT;
    static final List<String> FILES = PackBytes.FILES;

    static final String PATH = "/rpg-pack.zip";
    static final UUID PACK_ID = PackBytes.PACK_ID;

    private final Logger log;
    private HttpServer server;
    private byte[] zip;
    private String sha1;

    public MiningPack(Logger log) {
        this.log = log;
    }

    /**
     * Does the jar's pack ship an item model definition for this key, as
     * {@code assets/<ns>/items/<path>.json}? ContentValidator's in-pack check (the seat's ruling,
     * 2026-11-13: S1-b must add it).
     */
    public static boolean hasItemModel(ClassLoader loader, NamespacedKey key) {
        return loader.getResource(ROOT + itemModelPath(key)) != null;
    }

    static String itemModelPath(NamespacedKey key) {
        return "assets/" + key.getNamespace() + "/items/" + key.getKey() + ".json";
    }

    /** Offers the pack to one player, starting the server on first use. */
    public void offer(Player player) throws IOException {
        String url = serve().toString();
        log.info("MINING pack offer player=" + player.getName() + " url=" + url + " sha1=" + sha1
                + " bytes=" + zip.length);
        player.sendResourcePacks(ResourcePackRequest.resourcePackRequest()
                .packs(ResourcePackInfo.resourcePackInfo(PACK_ID, URI.create(url), sha1))
                .required(false)
                .replace(false)
                .prompt(Component.text("RPG project pack (dev): ore patch art"))
                .build());
    }

    /** Stops the server. Called from onDisable. */
    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    /**
     * Starts the server on first use and answers the URL the pack is served at. Package-private for
     * {@code PackFileTest}, which fetches the served bytes and compares them with the pack file (L1).
     */
    URI serve() throws IOException {
        if (server == null) start();
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + PATH);
    }

    /** The hash of the bytes being served, once {@link #serve} has started the server. */
    String servedSha1() {
        return sha1;
    }

    /** Zips the pack. Kept under this name for {@code MiningPackTest}; the code is {@link PackBytes#build}'s. */
    static byte[] build(Function<String, InputStream> open) {
        return PackBytes.build(open);
    }

    static String sha1Hex(byte[] data) {
        return PackBytes.sha1Hex(data);
    }

    private void start() throws IOException {
        PackBytes.Built built = PackBytes.fromJar();   // the same bytes the pack file holds (L1)
        zip = built.zip();
        sha1 = built.sha1();
        byte[] body = zip;
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext(PATH, exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/zip");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
    }
}
