package io.github.butterflysmp.rpg.paper.waypoint;

import io.github.butterflysmp.rpg.core.waypoint.WaypointBook;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Kind;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Place;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Waypoint;
import io.github.butterflysmp.rpg.paper.mining.MiningPack;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE PAPER SIDE OF WAYPOINTS, WITHOUT A SERVER (the seat's W2, W3, W5, 2026-12-03): the marker's pack models, the trace
 * line's named fields, and the wiring read from the source.
 */
class WaypointPaperTest {

    private static final Path PACK = Path.of("src/main/resources/resourcepack");
    private static final Path SRC = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String src(String rel) throws IOException {
        return Files.readString(SRC.resolve(rel), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    // ---- W5: the marker's models are in the pack, by the validator's own lookup

    @Test
    void bothMarkerModelsAreInThePack_andDifferOnlyInTheirFace() throws IOException {
        ClassLoader loader = getClass().getClassLoader();
        for (Kind k : Kind.values()) {
            assertTrue(MiningPack.hasItemModel(loader, NamespacedKey.fromString(WaypointMarkers.modelOf(k))),
                    k + ": " + WaypointMarkers.modelOf(k));
        }
        String pylon = Files.readString(PACK.resolve("assets/rpg/models/item/waypoint/pylon.json"));
        String rift = Files.readString(PACK.resolve("assets/rpg/models/item/waypoint/rift.json"));
        assertNotEquals(pylon, rift, "a second tint");
        assertEquals(pylon, rift.replace("rift_face", "pylon_face"), "the same frame; only the face differs");
    }

    @Test
    void theFacesAreAnimatedAndTheFrameIsOneTile() throws IOException {
        BufferedImage frame = ImageIO.read(PACK.resolve("assets/rpg/textures/item/waypoint/frame.png").toFile());
        assertNotNull(frame);
        assertEquals(16, frame.getWidth());
        assertEquals(16, frame.getHeight());
        for (String face : new String[] {"pylon_face", "rift_face"}) {
            BufferedImage img = ImageIO.read(PACK.resolve("assets/rpg/textures/item/waypoint/" + face + ".png").toFile());
            assertNotNull(img, face);
            assertEquals(16, img.getWidth(), face);
            assertEquals(0, img.getHeight() % 16, face + ": whole 16 x 16 frames stacked");
            assertTrue(img.getHeight() / 16 >= 2, face + ": more than one frame, so it moves");
            String meta = Files.readString(PACK.resolve("assets/rpg/textures/item/waypoint/" + face + ".png.mcmeta"));
            assertTrue(meta.contains("\"animation\"") && meta.contains("\"frametime\""), face + " is animated");
        }
    }

    @Test
    void theMarkerIsTheSeatsSize() {
        assertEquals(1.2f, WaypointMarkers.WIDTH);
        assertEquals(2.4f, WaypointMarkers.HEIGHT);
    }

    // ---- the trace line's named fields

    @Test
    void theTraceLineNamesEveryField() {
        Waypoint w = new Waypoint(3, Kind.PYLON, new UUID(0, 1), Optional.of(new Place("world", 10.5, 64, -3.25)), 1000,
                25000, 5, 1, false, Optional.empty());
        assertEquals("WAYPOINT spent id=3 kind=pylon owner=Ben at=world 10.500 64.000 -3.250 uses=5 held=1"
                        + " ticks_left=23000 instance=none dragon=false tick=2000",
                WaypointService.traceLine(new WaypointBook.Change(WaypointBook.Event.SPENT, w), 2000, "Ben"));
    }

    // ---- what a server would show, read from the source

    @Test
    void placingSetsHisManaToZeroAfterThePlacing_andIsRefusedInAFightWorld() throws IOException {
        String s = src("waypoint/WaypointService.java");
        int body = s.indexOf("public void place(Player player)");
        int refuse = s.indexOf("if (FightWorlds.isFightWorld(player.getWorld()))", body);
        int placed = s.indexOf("book.placePylon(id, placeOf(at));", body);
        int zero = s.indexOf("resources.setCurrent(id, ResourceCost.DEFAULT_RESOURCE, 0.0);", body);
        assertTrue(body >= 0 && refuse > body && placed > refuse && zero > placed,
                "refused in a fight world first; then placed; then his mana set to 0 whatever it was");
    }

    @Test
    void theEndOrderIsHeldThenSentThenSpent_orReleased() throws IOException {
        String s = src("waypoint/WaypointService.java");
        int complete = s.indexOf("private void complete(Player p, long waypointId)");
        int reserve = s.indexOf("book.reserve(waypointId, p.getUniqueId(), ctx.allegiance());", complete);
        int send = s.indexOf("p.teleportAsync(dest)", complete);
        int confirm = s.indexOf("book.confirm(held);", send);
        assertTrue(complete >= 0 && reserve > complete && send > reserve && confirm > send,
                "allowed is asked again and a use held; he is sent; then the use is spent");
        int failed = s.indexOf("private void failed(Player p, Reserve.Held held, String why)");
        assertTrue(s.indexOf("book.release(held);", failed) > failed, "a failed send releases the use");
    }

    @Test
    void damageDeathAndQuitAreWired() throws IOException {
        String plugin = src("RpgPlugin.java");
        assertTrue(plugin.contains("waypoints.onHealthChange(change);"), "the store's ear feeds the channel");
        assertTrue(plugin.contains("listeners.bindWaypoints(waypoints);"));
        assertTrue(plugin.contains("adapters.waypoints().bind(waypoints);"));
        String listeners = src("listener/RpgListeners.java");
        assertTrue(listeners.contains("waypoints.onQuit(event.getPlayer());"));
        assertTrue(listeners.contains("waypoints.onDeath(event.getPlayer());"));
        assertTrue(listeners.contains("waypoints.onChunkLoad(event.getChunk());"));
    }

    // ---- THE FIXED FACING (Ben, 2026-12-03: "it rotates with the player, that's not how ravenguards works")

    /**
     * The FRAME stands at ONE yaw, its waypoint's, and never turns to the viewer: billboard FIXED (READ-F1, the client
     * jar: the FIXED arm of {@code DisplayRenderer.calculateOrientation} rotates by the entity's own yaw and pitch, the
     * other three by the camera's). The NAME above it still faces the viewer (CENTER): a label, not the frame.
     */
    @Test
    void theFrameStandsAtItsWaypointsYaw_andOnlyTheNameFacesTheViewer() throws IOException {
        String m = src("waypoint/WaypointMarkers.java");
        int frame = m.indexOf("ItemDisplay frame = at.getWorld().spawn(");
        int label = m.indexOf("TextDisplay label = at.getWorld().spawn(");
        assertTrue(frame > 0 && label > frame);
        String frameBlock = m.substring(frame, label);
        assertTrue(frameBlock.contains("d.setBillboard(Display.Billboard.FIXED);"), "the frame is FIXED");
        assertTrue(frameBlock.contains("d.setRotation(yaw, 0f);"), "at its waypoint's yaw, level");
        assertEquals(0, m.split(java.util.regex.Pattern.quote("Billboard.VERTICAL"), -1).length - 1,
                "nothing turns on its vertical axis to the viewer");
        assertTrue(m.substring(label).contains("d.setBillboard(Display.Billboard.CENTER);"), "the name faces the viewer");
        int ensure = m.indexOf("void ensure(long id)");
        assertTrue(m.indexOf("float yaw = w.place().orElseThrow().yaw();", ensure) > ensure,
                "the yaw is read off the waypoint, every re-creation, never off a player");
        assertFalse(m.contains("org.bukkit.entity.Player"), "the markers know no player, so no yaw comes from one");
        assertEquals(1, m.split(java.util.regex.Pattern.quote("getYaw()"), -1).length - 1,
                "one read of a yaw: the MARKER line's read-back off the spawned frame");
        assertTrue(m.contains("frame.getLocation().getYaw()"), "and it is the frame's own");
    }

    /** A PYLON's yaw is the placer's at the placing, exact; the Rift's is its arrival's. */
    @Test
    void aPlacingTakesThePlacersYaw_andTheRiftItsArrivals() throws IOException {
        String s = src("waypoint/WaypointService.java");
        assertTrue(s.contains("return new Place(at.getWorld().getName(), at.getX(), at.getY(), at.getZ(), at.getYaw());"),
                "placeOf carries the location's yaw, exact");
        assertTrue(s.contains("book.placePylon(id, placeOf(at));"), "the placing's location is his");
        assertTrue(s.contains("book.riftStarted(e.instance(), placeOf(e.at()));"), "the Rift's is the arrival's");
    }

    @Test
    void theMarkerIsNeverSaved() throws IOException {
        String m = src("waypoint/WaypointMarkers.java");
        assertEquals(2, m.split(java.util.regex.Pattern.quote("d.setPersistent(false);"), -1).length - 1,
                "the frame and the name, each set not persistent (READ-M1)");
    }
}
