package io.github.butterflysmp.rpg.paper.summon;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.event.Cancellable;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A1 (the seat's Beehive amendment 1, 2026-12-22): A SUMMON BODY IS NEVER TRANSFORMED. READ, javap on the pinned 26.3
 * server jar: {@code Pig.thunderHit} (off Peaceful) builds a zombified piglin through {@code convertTo} with a NULL
 * transform reason (so no {@code EntityTransformEvent} and no add), then calls {@code callPigZapEvent} and RETURNS when it
 * is cancelled, before {@code addFreshEntity} and before {@code discard(TRANSFORMATION)}; {@code Mob.convertTo} with a
 * reason returns null when {@code EntityTransformEvent} is cancelled, before the add and the discard. And paper-api's
 * {@code PigZapEvent} extends {@code EntityZapEvent}, which keeps its OWN handler list, so a listener on
 * {@code EntityTransformEvent} alone never hears a pig's zap: both are refused.
 */
class SummonTransformTest {

    private static final NamespacedKey KEY = new NamespacedKey("rpg", "summon_owner");

    /** An entity whose data container answers {@code has(KEY)} with {@code tagged}; nothing else is called. */
    private static Entity entity(boolean tagged) {
        PersistentDataContainer pdc = (PersistentDataContainer) Proxy.newProxyInstance(
                SummonTransformTest.class.getClassLoader(), new Class<?>[] {PersistentDataContainer.class},
                (p, m, a) -> {
                    if (m.getName().equals("has") && a != null && a.length == 1) return tagged && KEY.equals(a[0]);
                    throw new UnsupportedOperationException(m.getName());
                });
        return (Entity) Proxy.newProxyInstance(SummonTransformTest.class.getClassLoader(), new Class<?>[] {Entity.class},
                (p, m, a) -> {
                    if (m.getName().equals("getPersistentDataContainer")) return pdc;
                    throw new UnsupportedOperationException(m.getName());
                });
    }

    private static final class Event implements Cancellable {
        boolean cancelled;
        @Override public boolean isCancelled() { return cancelled; }
        @Override public void setCancelled(boolean cancel) { cancelled = cancel; }
    }

    @Test
    void a1_aTaggedBodysTransformIsCancelled_anUntaggedOnesIsNot() {
        Event onSummon = new Event();
        assertTrue(SummonRemovals.refuseTransform(KEY, entity(true), onSummon));
        assertTrue(onSummon.cancelled, "a summon body is never transformed");
        Event onMob = new Event();
        assertFalse(SummonRemovals.refuseTransform(KEY, entity(false), onMob));
        assertFalse(onMob.cancelled, "a vanilla pig still becomes a zombified piglin");
    }

    private static List<String> listeners() throws IOException {
        return Files.readAllLines(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "listener",
                "RpgListeners.java"), StandardCharsets.UTF_8).stream().map(String::trim).toList();
    }

    private static int once(List<String> l, String exact) {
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

    /** A1: both events are heard at the one registration point, each refused through the same rule. */
    @Test
    void a1_bothTheTransformAndTheZapAreHeard() throws IOException {
        List<String> l = listeners();
        int t = once(l, "public void onSummonTransform(org.bukkit.event.entity.EntityTransformEvent event) {");
        assertEquals("@EventHandler(priority = EventPriority.HIGHEST)", l.get(t - 1));
        assertEquals("refuseSummonTransform(event.getEntity(), event);", l.get(t + 1));
        int z = once(l, "public void onSummonZap(com.destroystokyo.paper.event.entity.EntityZapEvent event) {");
        assertEquals("@EventHandler(priority = EventPriority.HIGHEST)", l.get(z - 1));
        assertEquals("refuseSummonTransform(event.getEntity(), event);", l.get(z + 1));
        once(l, "if (io.github.butterflysmp.rpg.paper.summon.SummonRemovals.refuseTransform(adapters.keys().summonOwner, e, event)) {");
    }
}
