package io.github.butterflysmp.rpg.paper.rapidfire;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.RapidFires;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** GUNSLINGER'S RUN ON A PLAYER, EXECUTED with no server (update 8 piece l, 2026-12-24): its end, its two visuals and its lines. */
class RapidFireServiceTest {

    private static final UUID HIM = new UUID(0, 7);
    private static final CastSpec.RapidFire GUNSLINGER = new CastSpec.RapidFire(120, 0.5, "gunslinger_cast", "gunslinger_end");

    private record Later(long at, Runnable task) {}

    private static final class Rig implements Scheduler {
        long now = 1000;
        final List<Later> later = new ArrayList<>();
        final List<String> heard = new ArrayList<>();
        final RapidFires fires = new RapidFires(() -> now);
        final RapidFireService service = new RapidFireService(fires, this, (p, v) -> heard.add(now + " visual " + v),
                heard::add, () -> now);
        final Player him = (Player) Proxy.newProxyInstance(RapidFireServiceTest.class.getClassLoader(), new Class<?>[]{Player.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> HIM;
                    case "getName" -> "Ben";
                    default -> throw new UnsupportedOperationException(m.getName());
                });

        void until(long to) {
            while (now < to) {
                now++;
                for (Later l : List.copyOf(later)) if (l.at() == now) l.task().run();
            }
        }

        @Override public void onEntityLater(Entity entity, Runnable task, long delay) { later.add(new Later(now + delay, task)); }
        @Override public void onEntity(Entity entity, Runnable task) { throw new UnsupportedOperationException(); }
        @Override public void onRegion(Location l, Runnable task) { throw new UnsupportedOperationException(); }
        @Override public void onRegionLater(Location l, Runnable task, long d) { throw new UnsupportedOperationException(); }
        @Override public void onGlobal(Runnable task) { throw new UnsupportedOperationException(); }
        @Override public void onGlobalLater(Runnable task, long d) { throw new UnsupportedOperationException(); }
        @Override public void async(Runnable task) { throw new UnsupportedOperationException(); }
    }

    @Test
    void itRunsForItsTimeAndSaysSo() {
        Rig r = new Rig();
        r.service.start(r.him, GUNSLINGER);
        assertEquals(1.5, r.fires.rate(HIM));
        r.until(1119);
        assertEquals(1.5, r.fires.rate(HIM), "its last tick");
        r.until(1400);
        assertEquals(1.0, r.fires.rate(HIM));
        assertEquals(List.of("RAPIDFIRE start player=Ben t=1000 until=1120 rate=1.500", "1000 visual gunslinger_cast",
                "RAPIDFIRE end player=Ben t=1120 why=expired", "1120 visual gunslinger_end"), r.heard);
    }

    @Test
    void aDeathAndAQuitEndItAtOnce_silently_andTheTimerThenDoesNothing() {
        for (String why : List.of("died", "quit")) {
            Rig r = new Rig();
            r.service.start(r.him, GUNSLINGER);
            r.until(1050);
            if (why.equals("died")) r.service.onDeath(HIM); else r.service.onQuit(HIM);
            assertEquals(1.0, r.fires.rate(HIM), why);
            r.until(1400);
            assertEquals(List.of("RAPIDFIRE start player=Ben t=1000 until=1120 rate=1.500", "1000 visual gunslinger_cast",
                    "RAPIDFIRE end player=" + HIM + " t=1050 why=" + why), r.heard);
            r.service.onDeath(HIM);
            assertEquals(3, r.heard.size(), "nothing to end, nothing said");
        }
    }

    @Test
    void theServersStopClearsIt() {
        Rig r = new Rig();
        r.service.start(r.him, GUNSLINGER);
        r.service.onDisable();
        assertEquals(1.0, r.fires.rate(HIM));
    }

    /** A second cast (an op's, or a cooldown cleared) restarts it: the first timer must not cut the second short. */
    @Test
    void aSecondCastRestartsIt() {
        Rig r = new Rig();
        r.service.start(r.him, GUNSLINGER);
        r.until(1100);
        r.service.start(r.him, GUNSLINGER);
        r.until(1219);
        assertEquals(1.5, r.fires.rate(HIM));
        r.until(1220);
        assertEquals(1.0, r.fires.rate(HIM));
        assertEquals(1, r.heard.stream().filter(l -> l.contains("why=expired")).count());
    }

    @Test
    void bothVisualsAreOptional() {
        Rig r = new Rig();
        r.service.start(r.him, new CastSpec.RapidFire(120, 0.5, null, null));
        r.until(1400);
        assertEquals(2, r.heard.size(), r.heard.toString());
    }
}
