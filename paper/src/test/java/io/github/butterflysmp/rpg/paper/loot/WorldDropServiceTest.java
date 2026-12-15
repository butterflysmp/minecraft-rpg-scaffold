package io.github.butterflysmp.rpg.paper.loot;

import io.github.butterflysmp.rpg.core.loot.WorldDropKind;
import io.github.butterflysmp.rpg.paper.health.DeathCredit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The service's pure parts, EXECUTED: the nearest player within 16 (W4, W5), the chest key (W4), the trace line (W9),
 * and the death credit (W3). A {@code Player} and a {@code World} here are {@link Proxy} stand-ins answering only what
 * these parts ask (a Proxy is an object built at run time that implements an interface by calling one handler).
 */
class WorldDropServiceTest {

    private static Object identity(Object proxy, java.lang.reflect.Method m, Object[] args) {
        return switch (m.getName()) {
            case "equals" -> proxy == args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            case "toString" -> "proxy";
            default -> throw new UnsupportedOperationException(m.getName());
        };
    }

    private static World world() {
        return (World) Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[] {World.class},
                WorldDropServiceTest::identity);
    }

    private static Player player(String name, Location at, boolean online) {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class},
                (proxy, m, args) -> switch (m.getName()) {
                    case "getLocation" -> at.clone();
                    case "getWorld" -> at.getWorld();
                    case "isOnline" -> online;
                    case "getName" -> name;
                    default -> identity(proxy, m, args);
                });
    }

    @Test
    void theRadiusIsSixteen() {
        assertEquals(16.0, WorldDropService.NEAREST_RADIUS);
    }

    /** At exactly 16 blocks a player is found; at 16.01 he is not; a nearer one wins; an offline one never counts. */
    @Test
    void theNearestPlayerWithinSixteenIsFound() {
        World w = world();
        Location chest = new Location(w, 0, 64, 0);
        Player at16 = player("at16", new Location(w, 16, 64, 0), true);
        Player beyond = player("beyond", new Location(w, 16.01, 64, 0), true);
        Player near = player("near", new Location(w, 3, 64, 4), true);
        Player offline = player("offline", new Location(w, 1, 64, 0), false);
        Player otherWorld = player("other", new Location(world(), 0, 64, 0), true);

        assertSame(at16, WorldDropService.nearest(chest, List.of(at16)).orElseThrow());
        assertEquals(Optional.empty(), WorldDropService.nearest(chest, List.of(beyond)));
        assertSame(near, WorldDropService.nearest(chest, List.of(beyond, at16, near)).orElseThrow());
        assertSame(at16, WorldDropService.nearest(chest, List.of(offline, at16)).orElseThrow());
        assertEquals(Optional.empty(), WorldDropService.nearest(chest, List.of(offline, otherWorld, beyond)));
        assertEquals(Optional.empty(), WorldDropService.nearest(chest, List.of()), "nobody there: nothing of ours");
    }

    /** Only minecraft:chests/... is a chest key; the barter, fishing and entity tables are not. */
    @Test
    void aChestKeyIsThePartAfterChests() {
        assertEquals(Optional.of("stronghold_library"),
                WorldDropService.chestKey(NamespacedKey.minecraft("chests/stronghold_library")));
        assertEquals(Optional.of("village/village_armorer"),
                WorldDropService.chestKey(NamespacedKey.minecraft("chests/village/village_armorer")));
        assertEquals(Optional.empty(), WorldDropService.chestKey(NamespacedKey.minecraft("gameplay/piglin_bartering")));
        assertEquals(Optional.empty(), WorldDropService.chestKey(NamespacedKey.minecraft("entities/skeleton")));
        assertEquals(Optional.empty(), WorldDropService.chestKey(new NamespacedKey("other", "chests/simple_dungeon")));
        assertEquals(Optional.empty(), WorldDropService.chestKey(null));
    }

    /** W9: the source kind, the key, the item, the player, how he was found, the chance. */
    @Test
    void theTraceLineNamesEverything() {
        assertEquals("WORLDDROP kind=chest key=desert_pyramid item=soul_knife player=Ben found=nearest chance=0.2",
                WorldDropService.traceLine(WorldDropKind.CHEST, "desert_pyramid", "soul_knife", "Ben",
                        WorldDropService.Found.NEAREST, 0.2));
        assertEquals("WORLDDROP kind=barter key=- item=blast_fungus player=Ben found=nearest chance=0.05",
                WorldDropService.traceLine(WorldDropKind.BARTER, "", "blast_fungus", "Ben",
                        WorldDropService.Found.NEAREST, 0.05));
        assertEquals("WORLDDROP kind=mob_death key=skeleton item=bone_club player=Ben found=named chance=0.025",
                WorldDropService.traceLine(WorldDropKind.MOB_DEATH, "skeleton", "bone_club", "Ben",
                        WorldDropService.Found.NAMED, 0.025));
    }

    /** W3: our credit is readable for its victim only while its death is raised, and never after. */
    @Test
    void theDeathCreditIsHeldForTheDeathOnly() {
        DeathCredit<String> credit = new DeathCredit<>();
        UUID skeleton = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        AtomicReference<Optional<String>> during = new AtomicReference<>();
        AtomicReference<Optional<String>> otherDuring = new AtomicReference<>();
        AtomicReference<Optional<String>> nestedOuter = new AtomicReference<>();
        credit.during(skeleton, "Ben", () -> {
            during.set(credit.killerOf(skeleton));
            otherDuring.set(credit.killerOf(other));
            credit.during(other, "Alex", () -> { });   // a death raised inside this one
            nestedOuter.set(credit.killerOf(skeleton));
        });
        assertEquals(Optional.of("Ben"), during.get());
        assertEquals(Optional.empty(), otherDuring.get(), "another victim never reads this credit");
        assertEquals(Optional.of("Ben"), nestedOuter.get(), "an inner death restores the outer credit");
        assertEquals(Optional.empty(), credit.killerOf(skeleton), "after the death, nothing");

        AtomicReference<Optional<String>> uncredited = new AtomicReference<>();
        credit.during(skeleton, null, () -> uncredited.set(credit.killerOf(skeleton)));
        assertEquals(Optional.empty(), uncredited.get(), "a death nobody of ours is credited with names no player");
    }

    /** A credit on one thread is not seen on another (two regions' deaths). */
    @Test
    void aCreditIsPerThread() throws InterruptedException {
        DeathCredit<String> credit = new DeathCredit<>();
        UUID victim = UUID.randomUUID();
        AtomicReference<Optional<String>> seen = new AtomicReference<>();
        credit.during(victim, "Ben", () -> {
            Thread t = new Thread(() -> seen.set(credit.killerOf(victim)));
            t.start();
            try {
                t.join();
            } catch (InterruptedException ex) {
                throw new IllegalStateException(ex);
            }
        });
        assertTrue(seen.get().isEmpty());
    }
}
