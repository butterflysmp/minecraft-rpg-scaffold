package io.github.butterflysmp.rpg.paper.waypoint;

import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Kind;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Waypoint;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * THE MARKER (the seat's W5, 2026-12-03; Ben: "a textured entity ... the classic texture pack trick ... slightly taller
 * and wider than a player ... Very similar to a smaller lit nether portal in shape"). Two display entities per waypoint:
 * the FRAME, an {@link ItemDisplay} carrying a pack model by the route the mining slice already uses (an item whose
 * {@code item_model} names a model in the project pack), and the NAME above it, a {@link TextDisplay}. No block is placed;
 * the world is untouched.
 *
 * <p><b>DERIVED, NEVER STATE.</b> A marker exists exactly while its waypoint does, and nothing here outlives the book:
 * <ul>
 *   <li><b>Never saved</b> ({@code setPersistent(false)}). READ-M1 (the pinned server jar, build 74): the chunk's entity
 *       save calls {@code Entity.save} → {@code saveAsPassenger(out, true, false, false)}, whose fourth argument is false,
 *       and {@code saveAsPassenger} returns false (nothing written) when {@code persist} is false. So a chunk unload
 *       removes the marker for good, and a restart finds none. "A marker with no waypoint" cannot be kept.</li>
 *   <li><b>Ensured on chunk load</b> ({@code WaypointService.onChunkLoad}), a tick later on the chunk's region: "a
 *       waypoint here with no marker" lasts at most until its chunk is loaded and that tick has run.</li>
 *   <li><b>Removed</b> when its waypoint goes (every {@code GONE_*}).</li>
 *   <li><b>Swept at enable</b> ({@link #sweepAll}): any entity carrying the tag is an orphan, since no waypoint survives
 *       a restart. With READ-M1 there should be none; the sweep logs what it removed.</li>
 * </ul>
 *
 * <p>READ-M2 (the client jar, 26.1.2): {@code ModelManager.getItemModel} returns {@code MissingItemModel} for an
 * {@code item_model} the client has no definition for, so a player WITHOUT the pack sees the missing-model cube (magenta
 * and black), stretched to the frame's 1.2 x 2.4 scale, with the name above it. READ-M3: {@code DisplayRenderer} renders
 * no name tag, so the name is its own text display rather than a custom name on the frame.
 */
public final class WaypointMarkers {

    /** The frame's size, blocks (the seat's W5: "About 1.2 wide and 2.4 tall"). */
    static final float WIDTH = 1.2f;
    static final float HEIGHT = 2.4f;

    /** The name's height above his feet, blocks (CC'S CALL: just above the frame). */
    static final double NAME_ABOVE = 2.75;

    /** The pack models (SEAT PLACEHOLDER art; Ben judges it by eye). */
    static final String PYLON_MODEL = "rpg:waypoint/pylon";
    static final String RIFT_MODEL = "rpg:waypoint/rift";

    /** One waypoint's two entities. */
    record Pair(UUID frame, UUID label) {}

    private final AdapterContext ctx;
    private final Consumer<String> trace;
    private final NamespacedKey key;
    private final Map<Long, Pair> live = new HashMap<>();

    WaypointMarkers(AdapterContext ctx, Consumer<String> trace) {
        this.ctx = ctx;
        this.trace = trace;
        this.key = ctx.keys().waypointMarker;
    }

    /** The model a kind wears. */
    static String modelOf(Kind kind) {
        return kind == Kind.RIFT ? RIFT_MODEL : PYLON_MODEL;
    }

    /** Ensure, a tick later on the place's region (never inside a chunk-load or a book change). */
    void ensureSoon(Waypoint w) {
        Location at = locationOf(w);
        if (at == null) return;
        ctx.scheduler().onRegion(at, () -> ensure(w.id()));
    }

    /** Its marker stands, if the waypoint is still in the book and its chunk is loaded. Idempotent. */
    void ensure(long id) {
        WaypointService service = ctx.waypoints().get().orElse(null);
        Waypoint w = service == null ? null : service.book().find(id).orElse(null);
        if (w == null) {
            remove(id);
            return;
        }
        Location at = locationOf(w);
        if (at == null || !at.getWorld().isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) return;
        Pair p = live.get(id);
        if (p != null && valid(p.frame()) && valid(p.label())) return;
        remove(id);
        String name = WaypointService.name(w);
        // THE FIXED FACING (Ben, 2026-12-03: "it rotates with the player, that's not how ravenguards works"): the frame
        // stands at its waypoint's yaw, set once at the placing or the arrival and read from the book on every
        // re-creation (a chunk load included), never from a player. READ-F1: billboard FIXED orients by this yaw alone.
        float yaw = w.place().orElseThrow().yaw();
        ItemDisplay frame = at.getWorld().spawn(at.clone().add(0.0, HEIGHT / 2.0, 0.0), ItemDisplay.class, d -> {
            d.setPersistent(false);
            d.setItemStack(modelItem(modelOf(w.kind())));
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            d.setBillboard(Display.Billboard.FIXED);
            d.setRotation(yaw, 0f);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(),
                    new Vector3f(WIDTH, HEIGHT, WIDTH), new AxisAngle4f()));
        });
        TextDisplay label = at.getWorld().spawn(at.clone().add(0.0, NAME_ABOVE, 0.0), TextDisplay.class, d -> {
            d.setPersistent(false);
            d.text(Component.text(name, w.kind() == Kind.RIFT ? NamedTextColor.AQUA : NamedTextColor.LIGHT_PURPLE));
            d.setBillboard(Display.Billboard.CENTER);
        });
        frame.getPersistentDataContainer().set(key, PersistentDataType.LONG, id);
        label.getPersistentDataContainer().set(key, PersistentDataType.LONG, id);
        live.put(id, new Pair(frame.getUniqueId(), label.getUniqueId()));
        Location f = frame.getLocation();
        trace.accept(String.format(Locale.ROOT, "MARKER spawned id=%d kind=%s frame=%s label=%s at=%s %.3f %.3f %.3f"
                        + " model=%s persistent=%s billboard=%s yaw=%.3f tick=%d", id,
                w.kind().name().toLowerCase(Locale.ROOT), frame.getUniqueId(), label.getUniqueId(), f.getWorld().getName(),
                f.getX(), f.getY(), f.getZ(), modelOf(w.kind()), frame.isPersistent(), frame.getBillboard(),
                frame.getLocation().getYaw(), Bukkit.getCurrentTick()));
    }

    /** Its entities removed, if any are still in the world. */
    void remove(long id) {
        Pair p = live.remove(id);
        if (p == null) return;
        int removed = 0;
        for (UUID e : new UUID[]{p.frame(), p.label()}) {
            Entity entity = Bukkit.getEntity(e);
            if (entity != null && entity.isValid()) {
                entity.remove();
                removed++;
            }
        }
        trace.accept("MARKER removed id=" + id + " entities=" + removed + " tick=" + Bukkit.getCurrentTick());
    }

    /** Enable: every tagged entity in every loaded world is removed, and counted. */
    int sweepAll() {
        int n = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (e.getPersistentDataContainer().has(key, PersistentDataType.LONG)) {
                    e.remove();
                    n++;
                }
            }
        }
        live.clear();
        return n;
    }

    /**
     * The tagged frames and names standing for {@code id} in its world right now, read off the world (not off this
     * class's map): {@code [frames, labels]}. The selftest's probe and the dev list read this.
     */
    public int[] countInWorld(long id, World world) {
        int frames = 0, labels = 0;
        for (Entity e : world.getEntities()) {
            Long tag = e.getPersistentDataContainer().get(key, PersistentDataType.LONG);
            if (tag == null || tag != id || !e.isValid()) continue;
            if (e instanceof ItemDisplay) frames++;
            else if (e instanceof TextDisplay) labels++;
        }
        return new int[]{frames, labels};
    }

    /** Every tagged frame in every loaded world, whatever its id (the selftest's "no marker left" read). */
    public int framesEverywhere() {
        int n = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (e instanceof ItemDisplay && e.isValid()
                        && e.getPersistentDataContainer().has(key, PersistentDataType.LONG)) n++;
            }
        }
        return n;
    }

    /** The frame of {@code id}, if it stands. */
    public java.util.Optional<Entity> frameOf(long id) {
        Pair p = live.get(id);
        if (p == null) return java.util.Optional.empty();
        Entity e = Bukkit.getEntity(p.frame());
        return e != null && e.isValid() ? java.util.Optional.of(e) : java.util.Optional.empty();
    }

    private static boolean valid(UUID id) {
        Entity e = Bukkit.getEntity(id);
        return e != null && e.isValid();
    }

    private static Location locationOf(Waypoint w) {
        return w.place().map(p -> {
            World world = Bukkit.getWorld(p.world());
            return world == null ? null : new Location(world, p.x(), p.y(), p.z());
        }).orElse(null);
    }

    static ItemStack modelItem(String model) {
        ItemStack item = new ItemStack(Material.PAPER);
        item.editMeta(meta -> meta.setItemModel(NamespacedKey.fromString(model)));
        return item;
    }
}
