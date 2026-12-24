package io.github.butterflysmp.rpg.paper.mining;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Collectors;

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

    /**
     * T1 (Update 6 tidy, 2026-12-20): EVERY ITEM DEFINITION THE PACK CARRIES ({@link PackBytes#FILES}' entries
     * {@code assets/rpg/items/<key>.json}), each beside the name the none-set warning gives it, in the warning's order.
     * {@code ServerPackCheckTest} holds these keys equal to the pack's own list, so a pack item added without a name
     * here turns that test red. Until this piece the warning named five items by hand, and the two gilded skins and the
     * Blast Fungus were missing. The Gilded Slingshot wears the Slingshot's model ({@code gilded_slingshot.yml}).
     *
     * <p>An EMPTY name is art the warning leaves out: the mining patches. The command that places them,
     * {@code /rpg mining}, exists only on a dev server, and this warning is written only off one. The old warning left
     * them out too.
     */
    static final Map<String, String> PACK_ITEMS = new LinkedHashMap<>();   // a map that keeps the order it was filled in
    static {
        for (String patch : List.of("crack", "iron_patch_small", "iron_patch_medium", "iron_patch_large",
                "iron_patch_extra_large", "spot")) PACK_ITEMS.put("mining/" + patch, "");
        PACK_ITEMS.put("waypoint/pylon", "the Pylon marker");
        PACK_ITEMS.put("waypoint/rift", "the Rift marker");
        PACK_ITEMS.put("bow/short_bow", "the Short Bow");
        PACK_ITEMS.put("bow/withered_shortbow", "the Withered Shortbow");
        PACK_ITEMS.put("bow/tattered_bow", "the Tattered Bow");
        PACK_ITEMS.put("bow/gilded_bow", "the Gilded Bow");
        PACK_ITEMS.put("crossbow/gilded_crossbow", "the Gilded Crossbow");
        PACK_ITEMS.put("slingshot/slingshot", "the Slingshot, the Gilded Slingshot");
        PACK_ITEMS.put("weapon/blast_fungus", "the Blast Fungus");
    }

    /** The named items, in order, as the none-set warning lists them. */
    static String namedItems() {
        return PACK_ITEMS.values().stream().filter(name -> !name.isEmpty()).collect(Collectors.joining(", "));
    }

    public static void report(Optional<ServerPack> server, String ourSha1, boolean devServer, Logger log) {
        String hash = server.map(s -> s.hash() == null || s.hash().isBlank() ? "absent"
                : s.hash().equalsIgnoreCase(ourSha1) ? "match" : "differs").orElse("absent");
        boolean required = server.map(ServerPack::required).orElse(false);
        log.info("PACK server=" + (server.isPresent() ? "set" : "none") + " required=" + required + " hash=" + hash);
        if (devServer) return;

        if (server.isEmpty()) {
            log.warning("PACK the server sends no resource pack (resource-pack in server.properties is empty). Without"
                    + " it a player sees the missing-texture cube (magenta and black) on each of these: "
                    + namedItems() + ". This jar's pack is"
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
