package io.github.butterflysmp.rpg.paper.summon;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.summon.SummonRide;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import io.github.butterflysmp.rpg.paper.listener.RpgListeners;
import org.bukkit.GameMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K1, K4 and K6 (summon/a-no-knock-off, the seat's brief of 2026-12-15): THE LISTENER'S WIRING, EXECUTED where a test can
 * reach it. {@link SummonRides#refuses} and {@link SummonRides#leaving} run here over the SHIPPED wolf's file (through
 * the real loader), a real {@link SummonStore}, and a proxied player and wolf (an interface stand-in that answers only the
 * calls these paths make). The handlers are pinned by their annotations and their source: {@code RpgListeners} needs a
 * running plugin to build. What only a server shows (that the cancel keeps him seated, the trace line and its tick,
 * which events the server raises and in what order) is UNREAD until the gate; the order is the reads account's R1.
 */
class NoKnockOffWiringTest {

    private static final Path SUMMONS = Path.of("src", "main", "resources", "content", "summons");
    private static final Path LISTENERS = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "listener", "RpgListeners.java");

    private final Keys keys = new Keys((Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(),
            new Class<?>[]{Plugin.class}, (p, m, a) -> m.getName().equals("getName") || m.getName().equals("namespace") ? "rpg" : null));
    private final AdapterContext ctx = new AdapterContext(null, keys, null, null, null, null, quiet(), null, 0.0, null,
            null, null, null, null, () -> false, null, null);
    private final SummonStore store = ctx.summons();
    private final SummonRegistry registry = new SummonRegistry();
    private final SummonRides rides = new SummonRides(ctx, () -> registry);

    // ------------------------------------------------------------------------------------------------ the stand-ins

    /** The rider: each value the paths read is a field a row sets. */
    final class Him {
        final UUID id = UUID.randomUUID();
        boolean sneaking, dead, connected = true;
        GameMode mode = GameMode.SURVIVAL;
        Entity vehicle;
        final Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "isSneaking" -> sneaking;
                    case "isDead" -> dead;
                    case "isConnected" -> connected;
                    case "getGameMode" -> mode;
                    case "getVehicle" -> vehicle;
                    case "equals" -> p == a[0];
                    case "hashCode" -> System.identityHashCode(p);
                    case "toString" -> "him";
                    case "setCooldown" -> null;   // BiteSweep.clear, at our eject
                    default -> throw new AssertionError("unexpected call on the player: " + m.getName());
                });
    }

    /** The wolf: its passengers, its validity, and every removal of a passenger with the reason our eject had set. */
    final class Wolf {
        final UUID id = UUID.randomUUID();
        boolean valid = true, dead;
        final List<Entity> passengers = new ArrayList<>();
        final List<Optional<SummonRide.Dismount>> removed = new ArrayList<>();
        final Entity entity = (Entity) Proxy.newProxyInstance(Entity.class.getClassLoader(), new Class<?>[]{Entity.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "isValid" -> valid;
                    case "isDead" -> dead;
                    case "getPassengers" -> List.copyOf(passengers);
                    case "removePassenger" -> {
                        // What the server's dismount listener does with the mark, synchronously, inside this call (R12).
                        removed.add(store.takeEjecting(((Player) a[0]).getUniqueId()));
                        yield passengers.remove((Entity) a[0]);
                    }
                    case "equals" -> p == a[0];
                    case "hashCode" -> System.identityHashCode(p);
                    case "toString" -> "wolf";
                    default -> throw new AssertionError("unexpected call on the wolf: " + m.getName());
                });
    }

    private static Logger quiet() {
        Logger log = Logger.getLogger("NoKnockOffWiringTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    private SummonDefinition shippedWolf() {
        SummonRegistry shipped = new SummonLoader(quiet(), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(SUMMONS.toFile());
        return shipped.find("bone_whistle_wolf").orElseThrow();
    }

    /** The shipped wolf with its ride's setting as {@code canBeKnockedOff}: the same numbers otherwise. */
    private static SummonDefinition withSetting(SummonDefinition d, boolean canBeKnockedOff) {
        SummonDefinition.Guard g = (SummonDefinition.Guard) d.kind();
        SummonDefinition.Ride r = g.ride().orElseThrow();
        return new SummonDefinition(d.id(), d.entity(), d.name(), d.health(), d.damage(), d.scale(),
                new SummonDefinition.Guard(g.guardRadius(), g.triggerRadius(), g.giveUpRange(), g.teleportBack(),
                        g.attackCadenceTicks(), g.damagedWindowTicks(), g.bite(), g.leap(),
                        Optional.of(new SummonDefinition.Ride(r.speed(), r.stepHeight(), r.noticeTicks(), canBeKnockedOff))));
    }

    /** He rides the wolf: the summon placed, the ride in the store, he its passenger and it his vehicle. */
    private void riding(Him him, Wolf wolf, SummonDefinition def) {
        if (registry.find(def.id()).isEmpty()) registry.register(def);
        store.place(SummonStore.Summon.cast(UUID.randomUUID(), "bone_whistle", wolf.id, def, 100, "kinetic"));
        assertTrue(store.mounted(wolf.id, him.id, SummonRide.Input.NONE).isPresent());
        wolf.passengers.add(him.player);
        him.vehicle = wolf.entity;
    }

    /** The guard's question, as {@code onRideDismountGuard} asks it (the handler's cancel is pinned below, by its source). */
    private boolean refused(Him him, Wolf wolf) {
        return rides.refuses(him.player, wolf.entity);
    }

    // ------------------------------------------------------------------------------------------------ the guard

    @Test
    void theShippedWolf_cannotBeKnockedOff() {
        assertFalse(shippedWolf().ride().orElseThrow().canBeKnockedOff(), "bone_whistle_wolf.yml: can_be_knocked_off: false");
    }

    @Test
    void onTheShippedWolf_aKnockOffIsCancelled_andHisRideAndItsMarkStand() {
        Him him = new Him();
        Wolf wolf = new Wolf();
        riding(him, wolf, shippedWolf());
        assertTrue(refused(him, wolf), "a dismount nobody of K1's list asked for: cancelled");
        assertEquals(wolf.id, store.riding(him.id).orElseThrow().body(), "K4: his ride stands");
        assertEquals(0, store.ejectsPending());
        assertEquals(List.of(), wolf.removed, "the guard ejects nothing");
    }

    @Test
    void k1a_hisSneak_isAllowed() {
        Him him = new Him();
        Wolf wolf = new Wolf();
        riding(him, wolf, shippedWolf());
        him.sneaking = true;
        assertFalse(refused(him, wolf));
    }

    @Test
    void k1b_theWolfGone_isAllowed() {
        Him him = new Him();
        Wolf wolf = new Wolf();
        riding(him, wolf, shippedWolf());
        wolf.valid = false;
        assertFalse(refused(him, wolf), "invalid");
        wolf.valid = true;
        wolf.dead = true;
        assertFalse(refused(him, wolf), "dead");
        wolf.dead = false;
        wolf.passengers.clear();
        assertFalse(refused(him, wolf), "no longer carries him");
        wolf.passengers.add(him.player);
        assertTrue(refused(him, wolf), "control: all three restored, refused again");
    }

    @Test
    void k1c_ourOwnEject_isAllowed_andTheMarkIsLeftForTheDismountListener() {
        Him him = new Him();
        Wolf wolf = new Wolf();
        riding(him, wolf, shippedWolf());
        store.ejecting(him.id, SummonRide.Dismount.REMOVED);
        assertFalse(refused(him, wolf));
        assertEquals(Optional.of(SummonRide.Dismount.REMOVED), store.takeEjecting(him.id), "read, not taken");
    }

    @Test
    void k1d_hisDeathOrQuit_isAllowed() {
        Him him = new Him();
        Wolf wolf = new Wolf();
        riding(him, wolf, shippedWolf());
        him.dead = true;
        assertFalse(refused(him, wolf), "dead");
        him.dead = false;
        him.connected = false;
        assertFalse(refused(him, wolf), "his connection closing");
    }

    @Test
    void k3_theSwitchToSpectator_isAllowed() {
        Him him = new Him();
        Wolf wolf = new Wolf();
        riding(him, wolf, shippedWolf());
        him.mode = GameMode.SPECTATOR;
        assertFalse(refused(him, wolf));
        him.mode = GameMode.CREATIVE;
        assertTrue(refused(him, wolf), "control: creative is not spectator");
    }

    @Test
    void aSummonThatDoesNotAuthorTheSetting_isKnockedOffAsBefore() {
        Him him = new Him();
        Wolf wolf = new Wolf();
        SummonDefinition unauthored = withSetting(shippedWolf(), true);
        riding(him, wolf, unauthored);
        assertFalse(refused(him, wolf));
    }

    @Test
    void aBodyTheStoreDoesNotOwn_isNotOurs_andIsLeftAlone() {
        Him him = new Him();
        Wolf wolf = new Wolf();
        registry.register(shippedWolf());
        wolf.passengers.add(him.player);
        assertFalse(refused(him, wolf));
    }

    /** K7: only a PLAYER getting off is asked, so our charge on a mounted mob of ours still unseats it. */
    @Test
    void aMobGettingOff_isNotAsked() throws IOException {
        assertTrue(listeners().contains("public void onRideDismountGuard(org.bukkit.event.entity.EntityDismountEvent event) {"
                + " if (!(event.getEntity() instanceof Player him) || !summons.rides().refuses(him, event.getDismounted()))"
                + " return; event.setCancelled(true); if (event.isCancelled()) summons.rides().refused(him,"
                + " event.getDismounted()); }"), "the guard asks only for a player, cancels, and writes its line only if the"
                + " cancel stood");
    }

    // ------------------------------------------------------------------------------------------------ K1 (c): leaving

    @Test
    void aTeleportAMountOrABed_onTheShippedWolf_isOurEject_withItsReason() {
        for (SummonRide.Dismount reason : List.of(SummonRide.Dismount.TELEPORT, SummonRide.Dismount.MOUNT,
                SummonRide.Dismount.BED)) {
            Him him = new Him();
            Wolf wolf = new Wolf();
            riding(him, wolf, shippedWolf());
            rides.leaving(him.player, null, reason);
            assertEquals(List.of(Optional.of(reason)), wolf.removed, reason + ": ejected once, marked");
            assertEquals(List.of(), wolf.passengers);
            assertEquals(0, store.ejectsPending(), "nothing outlives the eject");
        }
    }

    @Test
    void leaving_onARideThatCanBeKnockedOff_isTheServersOwnDismount_asBefore() {
        Him him = new Him();
        Wolf wolf = new Wolf();
        riding(him, wolf, withSetting(shippedWolf(), true));
        rides.leaving(him.player, null, SummonRide.Dismount.TELEPORT);
        assertEquals(List.of(), wolf.removed);
    }

    @Test
    void leaving_whenHeRidesNothingOfOurs_orMountsTheBodyHeRides_doesNothing() {
        Him him = new Him();
        Wolf wolf = new Wolf();
        rides.leaving(him.player, null, SummonRide.Dismount.TELEPORT);   // no ride in the store
        riding(him, wolf, shippedWolf());
        rides.leaving(him.player, wolf.entity, SummonRide.Dismount.MOUNT);
        assertEquals(List.of(), wolf.removed, "the mount is the body he rides");
        Wolf other = new Wolf();
        him.vehicle = other.entity;
        rides.leaving(him.player, null, SummonRide.Dismount.TELEPORT);
        assertEquals(List.of(), wolf.removed, "his vehicle is not the body his ride names");
    }

    // ------------------------------------------------------------------------------------------------ the handlers

    private static EventHandler handler(String method, Class<?> event) throws NoSuchMethodException {
        EventHandler h = RpgListeners.class.getDeclaredMethod(method, event).getAnnotation(EventHandler.class);
        assertNotNull(h, method + " has no @EventHandler, so it is never called");
        return h;
    }

    @Test
    void theGuardRunsAtHigh_beforeTheCleanupAtMonitor_whichACancelSkips() throws NoSuchMethodException {
        EventHandler guard = handler("onRideDismountGuard", EntityDismountEvent.class);
        EventHandler cleanup = handler("onRideDismount", EntityDismountEvent.class);
        assertEquals(EventPriority.HIGH, guard.priority());
        assertEquals(EventPriority.MONITOR, cleanup.priority());
        assertTrue(guard.priority().getSlot() < cleanup.priority().getSlot(), "the guard decides first");
        assertTrue(cleanup.ignoreCancelled(), "K4: a refused dismount never reaches the cleanup");
        assertTrue(guard.ignoreCancelled());
    }

    @Test
    void theThreeLeavingHandlers_actOnlyOnAnEventThatStands() throws NoSuchMethodException {
        for (EventHandler h : List.of(handler("onRideTeleport", PlayerTeleportEvent.class),
                handler("onRideRemount", EntityMountEvent.class), handler("onRideBed", PlayerBedEnterEvent.class))) {
            assertEquals(EventPriority.MONITOR, h.priority());
            assertTrue(h.ignoreCancelled());
        }
    }

    /** What each handler hands on, read from the source (comment lines dropped, whitespace flattened). */
    private static String listeners() throws IOException {
        return String.join(" ", Files.readAllLines(LISTENERS, StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*"))).toList())
                .replaceAll("\\s+", " ");
    }

    @Test
    void eachHandlerCallsItsPath_withItsReason() throws IOException {
        String code = listeners();
        String rule = "io.github.butterflysmp.rpg.core.summon.SummonRide.Dismount.";
        assertTrue(code.contains("public void onRideTeleport(org.bukkit.event.player.PlayerTeleportEvent event) {"
                + " summons.rides().leaving(event.getPlayer(), null, " + rule + "TELEPORT); }"), "the teleport");
        assertTrue(code.contains("if (event.getEntity() instanceof Player him) { summons.rides().leaving(him,"
                + " event.getMount(), " + rule + "MOUNT); }"), "the remount");
        assertTrue(code.contains("public void onRideBed(org.bukkit.event.player.PlayerBedEnterEvent event) {"
                + " summons.rides().leaving(event.getPlayer(), null, " + rule + "BED); }"), "the bed");
    }
}
