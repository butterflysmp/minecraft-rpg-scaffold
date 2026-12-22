package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.summon.RideHeadroom;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.VoxelShape;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L1 to L6 on the server side (the seat's brief "L", 2026-12-17). The choice is core's ({@code RideHeadroomTest}).
 * <ul>
 *   <li>The WORLD READ ({@code SummonRides.blocked}) is EXECUTED here against a fake world built from proxies: which
 *       cells it reads, the block-local frame, the unloaded chunk and the height clamp.</li>
 *   <li>The LOOP'S WIRING needs a server, so it is a SOURCE-TEXT PIN, anchored on whole trimmed statements: the guard is
 *       asked after {@code rideVelocity} and before {@code setVelocity}, and only through {@code RideHeadroom.applies}
 *       (L1). The wolf's arithmetic is untouched: {@code SummonRideFlyTest}'s grid still runs unchanged.</li>
 * </ul>
 */
class RideHeadroomWiringTest {

    private static final Path RIDES = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "summon", "SummonRides.java");

    private static List<String> lines() throws IOException {
        return Files.readAllLines(RIDES, StandardCharsets.UTF_8).stream().map(String::trim).toList();
    }

    private static int at(List<String> l, String exact) {
        int found = -1;
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).equals(exact)) {
                assertEquals(-1, found, "once: " + exact);
                found = i;
            }
        }
        assertTrue(found >= 0, "present: " + exact);
        return found;
    }

    private static long code(List<String> l, String token) {
        return l.stream().filter(s -> !s.startsWith("*") && !s.startsWith("/*") && !s.startsWith("//"))
                .filter(s -> s.contains(token)).count();
    }

    // ------------------------------------------------------------------------------------------------ the loop (pins)

    @Test
    void l1_l2_theLoopAsksTheGuard_afterRideVelocity_beforeSetVelocity_onlyForAFlownRide() throws IOException {
        List<String> l = lines();
        int vel = at(l, "SummonRide.rideVelocity(ctx.summons().inFlight(id), yaw, r.get().input(), ride,");
        int guard = at(l, ".map(v -> RideHeadroom.applies(ride) ? headroom(him, id, v, guard) : v)   // L1, L2");
        int write = at(l, ".ifPresent(v -> body.setVelocity(new Vector(v.x(), v.y(), v.z())));");
        assertEquals(vel + 2, guard, "L2: on the chooser's value, nothing between");
        assertEquals(guard + 1, write, "L2: before the write, nothing between");
        // RESTATED 2026-12-22 (Blaze Train, X6): 1 -> 2, the same gate on the dash's velocity, the line after it, then its write.
        // It read assertEquals(1, ..., "L1: the one gate, in the loop").
        int dash = at(l, "Vec3 d = RideHeadroom.applies(ride) ? headroom(him, id, dash.get(), guard) : dash.get();");
        assertEquals("body.setVelocity(new Vector(d.x(), d.y(), d.z()));", l.get(dash + 1), "X6: the dash, guarded, then written");
        assertTrue(dash < vel, "X6: the dash is asked before his steering");
        assertEquals(2, code(l, "RideHeadroom.applies("), "L1: the one gate, in the loop, on his steering and on the dash");
        assertEquals(1, code(l, "headroom(him, id, dash.get(), guard)"), "the dash's one call");
        assertEquals(1, code(l, "headroom(him, id, v, guard)"), "the guard's one caller");
        assertEquals(1, code(l, "RideHeadroom.choose("), "core chooses, once");
        int width = at(l, "double width = him.getWidth();");   // L3: his width READ, never a hard-coded 0.6
        int eye = at(l, "Location eyeAt = him.getEyeLocation();");
        // A2 (amendment 1): no world or a non-finite eye skips the guard this tick, before any world read.
        int skip = at(l, "if (world == null || !RideHeadroom.finite(eye)) return v;   // A2: no world or a non-finite eye: v as given, this tick");
        int choose = at(l, "RideHeadroom.Choice c = RideHeadroom.choose(v, offset -> blocked(world, RideHeadroom.box(eye, width, offset)));");
        assertTrue(eye < skip && skip < choose && width < choose, "the eye guard comes before the choice");
    }

    @Test
    void l6_oneLineAtEachEdge_underTheTraceSwitch() throws IOException {
        List<String> l = lines();
        int iff = at(l, "if (edge != RideHeadroom.Edge.NONE && ctx.mobTrace().getAsBoolean()) {");
        assertEquals("ctx.log().info(SummonTrace.rideHeadroom(him.getUniqueId(), body, edge, c.pick(), eye, Bukkit.getCurrentTick()));",
                l.get(iff + 1));
        assertEquals(1, code(l, "SummonTrace.rideHeadroom("), "never a second writer");
        int edge = at(l, "RideHeadroom.Edge edge = RideHeadroom.edge(guard[0], c.pick());");
        assertEquals("guard[0] = c.pick();", l.get(edge + 1), "the last pick is kept for the next tick's edge");
    }

    /** L5: the guard and its world read change the written velocity only: no teleport, no eject, no block write, no load. */
    @Test
    void l5_theGuardOnlyChangesTheVelocityWritten() throws IOException {
        List<String> l = lines();
        int from = at(l, "private Vec3 headroom(Player him, UUID body, Vec3 v, RideHeadroom.Pick[] guard) {");
        int to = at(l, "// ------------------------------------------------------------------------------------------------ R5, R9: his keys");
        List<String> body = l.subList(from, to);
        for (String never : List.of("teleport", "removePassenger", "eject", "setType", "breakNaturally", "getChunkAt",
                "loadChunk", "setVelocity", ".load(")) {
            assertEquals(0, code(body, never), "L5: " + never);
        }
        assertEquals(1, code(body, "world.isChunkLoaded(x >> 4, z >> 4)"), "L5: the loaded check before every read");
    }

    // ------------------------------------------------------------------------------------------------ the world read (executed)

    /** A fake world: listed cells hold the given block; every other cell is air. Records every block read. */
    static final class FakeWorld {
        final Map<List<Integer>, Block> blocks;
        final Set<List<Integer>> unloadedChunks;
        final List<List<Integer>> reads = new ArrayList<>();
        int shapeReads;

        FakeWorld(Map<List<Integer>, Block> blocks, Set<List<Integer>> unloadedChunks) {
            this.blocks = blocks;
            this.unloadedChunks = unloadedChunks;
        }

        World world() {
            return (World) Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[]{World.class},
                    (p, m, a) -> switch (m.getName()) {
                        case "getMinHeight" -> -64;
                        case "getMaxHeight" -> 320;
                        case "isChunkLoaded" -> !unloadedChunks.contains(List.of((Integer) a[0], (Integer) a[1]));
                        case "getBlockAt" -> {
                            List<Integer> at = List.of((Integer) a[0], (Integer) a[1], (Integer) a[2]);
                            reads.add(at);
                            yield blocks.getOrDefault(at, block(false, List.of()));
                        }
                        default -> throw new UnsupportedOperationException(m.getName());
                    });
        }

        Block block(boolean suffocating, List<BoundingBox> shape) {
            VoxelShape s = (VoxelShape) Proxy.newProxyInstance(VoxelShape.class.getClassLoader(),
                    new Class<?>[]{VoxelShape.class}, (p, m, a) -> switch (m.getName()) {
                        case "overlaps" -> shape.stream().anyMatch(b -> b.overlaps((BoundingBox) a[0]));
                        case "getBoundingBoxes" -> shape;
                        default -> throw new UnsupportedOperationException(m.getName());
                    });
            return (Block) Proxy.newProxyInstance(Block.class.getClassLoader(), new Class<?>[]{Block.class},
                    (p, m, a) -> switch (m.getName()) {
                        case "isSuffocating" -> suffocating;
                        case "getCollisionShape" -> {
                            shapeReads++;
                            yield s;
                        }
                        default -> throw new UnsupportedOperationException(m.getName());
                    });
        }
    }

    static final List<BoundingBox> CUBE = List.of(new BoundingBox(0, 0, 0, 1, 1, 1));
    static final double WIDTH = (double) 0.6f;   // a player's width as the API returns it (a float widened)

    @Test
    void aStoneCeiling_blocksTheBoxThatReachesIt_andNotTheOneBelow() {
        FakeWorld f = new FakeWorld(new java.util.HashMap<>(), Set.of());
        f.blocks.put(List.of(0, 66, 0), f.block(true, CUBE));
        World w = f.world();
        assertTrue(SummonRides.blocked(w, RideHeadroom.box(new Vec3(0.5, 65.95, 0.5), WIDTH, Vec3.ZERO)),
                "the margin's top (66.05) is inside the ceiling's cell");
        assertFalse(SummonRides.blocked(w, RideHeadroom.box(new Vec3(0.5, 65.85, 0.5), WIDTH, Vec3.ZERO)),
                "control: the top at 65.95 is below it");
        assertTrue(SummonRides.blocked(w, RideHeadroom.box(new Vec3(0.5, 65.85, 0.5), WIDTH, new Vec3(0, 0.11, 0))),
                "the candidate's rise is in the box's position");
    }

    @Test
    void aBlockThatDoesNotSuffocate_neverBlocks_andItsShapeIsNeverRead() {
        FakeWorld f = new FakeWorld(new java.util.HashMap<>(), Set.of());
        f.blocks.put(List.of(0, 66, 0), f.block(false, CUBE));   // glass, leaves: a full shape, isSuffocating false
        assertFalse(SummonRides.blocked(f.world(), RideHeadroom.box(new Vec3(0.5, 66.5, 0.5), WIDTH, Vec3.ZERO)));
        assertEquals(0, f.shapeReads, "vanilla's order: isSuffocating first");
    }

    /** The shape is tested in the block's own 0 to 1 frame (the box moved by minus the cell), as vanilla's AABB.move. */
    @Test
    void theShapeIsTestedInTheBlocksOwnFrame() {
        FakeWorld f = new FakeWorld(new java.util.HashMap<>(), Set.of());
        f.blocks.put(List.of(5, 66, -3), f.block(true, List.of(new BoundingBox(0, 0, 0, 1, 0.5, 1))));   // a lower half
        World w = f.world();
        assertFalse(SummonRides.blocked(w, RideHeadroom.box(new Vec3(5.5, 66.6, -2.5), WIDTH, Vec3.ZERO)),
                "above the lower half");
        assertTrue(SummonRides.blocked(w, RideHeadroom.box(new Vec3(5.5, 66.4, -2.5), WIDTH, Vec3.ZERO)),
                "inside the lower half");
    }

    @Test
    void anUnloadedChunk_readsAsFree_andIsNeverRead() {
        FakeWorld f = new FakeWorld(new java.util.HashMap<>(), Set.of(List.of(0, 0)));
        f.blocks.put(List.of(0, 66, 0), f.block(true, CUBE));
        assertFalse(SummonRides.blocked(f.world(), RideHeadroom.box(new Vec3(0.5, 66.5, 0.5), WIDTH, Vec3.ZERO)));
        assertEquals(List.of(), f.reads, "L5: no block of an unloaded chunk is asked for");
    }

    @Test
    void theCellsRead_areTheBoxsOwn_andTheHeightIsClamped() {
        FakeWorld f = new FakeWorld(new java.util.HashMap<>(), Set.of());
        // A box straddling x 0/1 and z 0/1 and the y 66/67 line: eight cells, the worst case of one ask.
        assertFalse(SummonRides.blocked(f.world(), RideHeadroom.box(new Vec3(1.0, 66.95, 1.0), WIDTH, Vec3.ZERO)));
        assertEquals(8, f.reads.size(), "x 0..1, z 0..1, y 66..67: " + f.reads);
        FakeWorld top = new FakeWorld(new java.util.HashMap<>(), Set.of());
        assertFalse(SummonRides.blocked(top.world(), RideHeadroom.box(new Vec3(0.5, 320.5, 0.5), WIDTH, Vec3.ZERO)));
        assertEquals(List.of(), top.reads, "above the world's height nothing is read");
    }
}
