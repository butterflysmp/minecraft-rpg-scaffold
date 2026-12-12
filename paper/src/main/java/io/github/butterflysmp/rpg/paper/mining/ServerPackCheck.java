package io.github.butterflysmp.rpg.paper.mining;

import java.util.Optional;
import java.util.logging.Logger;

/**
 * L2 (the seat's Playtest part 2, 2026-12-11): THE SERVER'S OWN PACK, CHECKED AT ENABLE.
 *
 * <p>A live server sends the pack through {@code server.properties}, not through us: the API has getters only (P8, READ).
 * {@code RpgPlugin} reads them once at enable ({@code Bukkit.getServerResourcePack()}: its URL, hash and
 * {@code isRequired}) into a {@link ServerPack} and hands it here with this jar's own pack hash. READ, the pinned server
 * jar: {@code CraftServer.getServerResourcePack} answers null when {@code resource-pack} is empty
 * ({@code DedicatedServerProperties.getServerPackInfo} offsets 0-10 return empty; CraftServer offsets 15-19 map it to
 * null), and {@code CraftResourcePack.getHash} answers the property's text as written, case and all (offsets 0-7). The
 * server itself accepts either case ({@code ^[a-fA-F0-9]{40}$}, static initialiser offset 6), so the comparison here
 * ignores case.
 *
 * <p>One INFO line always: {@code PACK server=<none|set> required=<true|false> hash=<match|differs|absent>}. OFF a dev
 * server, one WARNING for each of: none set; a hash that differs or is absent (both named); not required. With none set
 * only the first: the other two are about a pack that does not exist. ON a dev server, no warning: the dev offer
 * (127.0.0.1, {@code mining.dev-pack-on-join}) is how a dev client gets the pack, and it is unchanged.
 */
public final class ServerPackCheck {

    private ServerPackCheck() {}

    /** What the server says it sends. {@code hash} is empty when {@code resource-pack-sha1} is. */
    public record ServerPack(String url, String hash, boolean required) {}

    public static void report(Optional<ServerPack> server, String ourSha1, boolean devServer, Logger log) {
        String hash = server.map(s -> s.hash() == null || s.hash().isBlank() ? "absent"
                : s.hash().equalsIgnoreCase(ourSha1) ? "match" : "differs").orElse("absent");
        boolean required = server.map(ServerPack::required).orElse(false);
        log.info("PACK server=" + (server.isPresent() ? "set" : "none") + " required=" + required + " hash=" + hash);
        if (devServer) return;

        if (server.isEmpty()) {
            log.warning("PACK the server sends no resource pack (resource-pack in server.properties is empty). Without"
                    + " it a player sees the missing-texture cube (magenta and black) on the Pylon marker, the Rift"
                    + " marker, the Short Bow, the Withered Shortbow and the Slingshot. This jar's pack is"
                    + " plugins/Rpg/pack/rpg-pack.zip, sha1 " + ourSha1 + ". How to set it: docs/LIVE-SERVER.md.");
            return;
        }
        if (!hash.equals("match")) {
            String theirs = hash.equals("absent") ? "none" : server.get().hash();
            log.warning("PACK the server's resource-pack-sha1 is " + theirs + ", and this jar's pack is " + ourSha1
                    + ". Set resource-pack-sha1 to " + ourSha1 + " and upload this jar's plugins/Rpg/pack/rpg-pack.zip (docs/LIVE-SERVER.md).");
        }
        if (!required) {
            log.warning("PACK the server's pack is not required (require-resource-pack=false): a player who declines"
                    + " it plays on, and sees the missing-texture cube. Set require-resource-pack=true"
                    + " (docs/LIVE-SERVER.md).");
        }
    }
}
