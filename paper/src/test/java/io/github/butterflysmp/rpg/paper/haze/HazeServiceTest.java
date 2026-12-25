package io.github.butterflysmp.rpg.paper.haze;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.DecoyStates;
import io.github.butterflysmp.rpg.core.ability.Decoys;
import io.github.butterflysmp.rpg.core.accessory.BlinkedPlayers;
import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.core.combat.HazedPlayers;
import io.github.butterflysmp.rpg.core.combat.Hazes;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.paper.adapter.AttackSink;
import io.github.butterflysmp.rpg.paper.adapter.TargetGuard;
import io.github.butterflysmp.rpg.paper.scheduler.Scheduler;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HAZE'S WIRING, driven through the REAL {@link HazeService} (the seat's brief of 2026-12-23, H2 to H4, H7) with Bukkit
 * bodies faked by proxies, his Invisibility a value and the scheduler a list (no server).
 */
class HazeServiceTest {

    private static final UUID HIM = new UUID(0, 7);
    private static final NamespacedKey TAG = new NamespacedKey("rpg", "summon_owner");

    private record Later(int at, Runnable task) {}

    private static final class Rig implements Scheduler, HazeService.Invisibility {
        int now = 1000;
        Hazes.Held hand = new Hazes.Held(1, 40, 30);
        Optional<Blinks.Effect> shown = Optional.empty();
        Optional<DecoyStates.State> decoy = Optional.empty();
        boolean online = true;
        org.bukkit.GameMode mode = org.bukkit.GameMode.SURVIVAL;
        int hops;
        final List<Later> later = new ArrayList<>();
        final List<String> lines = new ArrayList<>();
        final SummonStore summons = new SummonStore();
        final HazedPlayers hazed = new HazedPlayers();
        final BlinkedPlayers blinked = new BlinkedPlayers();
        final HazeService haze = new HazeService(this, hazed, blinked, id -> decoy, summons, TAG, p -> hand, p -> 3, this,
                lines::add, () -> now);
        final Player him = (Player) Proxy.newProxyInstance(HazeServiceTest.class.getClassLoader(), new Class<?>[]{Player.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> HIM;
                    case "getName" -> "Ben";
                    case "isOnline" -> online;
                    case "isDead" -> false;
                    case "getGameMode" -> mode;
                    default -> throw new UnsupportedOperationException(m.getName());
                });

        void kill(LivingEntity victim) {
            haze.onCreditedKill(him, victim);
        }

        /** To tick {@code to}, running what falls due. */
        void until(int to) {
            while (now < to) {
                now++;
                shown = shown.flatMap(e -> e.durationTicks() <= 1 ? Optional.empty()
                        : Optional.of(new Blinks.Effect(e.durationTicks() - 1, e.amplifier(), e.ambient(), e.particles(), e.icon())));
                for (Later l : List.copyOf(later)) if (l.at() == now) l.task().run();
            }
        }

        @Override public Optional<Blinks.Effect> shown(Player player) { return shown; }
        @Override public void put(Player player, Optional<Blinks.Effect> effect) { shown = effect; }
        @Override public void onEntity(Entity entity, Runnable task) { hops++; task.run(); }
        @Override public void onEntityLater(Entity entity, Runnable task, long delay) { later.add(new Later(now + (int) delay, task)); }
        @Override public void onRegion(Location l, Runnable task) { throw new UnsupportedOperationException(); }
        @Override public void onRegionLater(Location l, Runnable task, long d) { throw new UnsupportedOperationException(); }
        @Override public void onGlobal(Runnable task) { throw new UnsupportedOperationException(); }
        @Override public void onGlobalLater(Runnable task, long d) { throw new UnsupportedOperationException(); }
        @Override public void async(Runnable task) { throw new UnsupportedOperationException(); }
    }

    private static LivingEntity victim(Class<? extends LivingEntity> kind, UUID id, boolean summonTag) {
        PersistentDataContainer pdc = (PersistentDataContainer) Proxy.newProxyInstance(HazeServiceTest.class.getClassLoader(),
                new Class<?>[]{PersistentDataContainer.class}, (p, m, a) -> summonTag);
        return (LivingEntity) Proxy.newProxyInstance(HazeServiceTest.class.getClassLoader(), new Class<?>[]{kind},
                (p, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "getPersistentDataContainer" -> pdc;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    private static LivingEntity zombie() {
        return victim(Zombie.class, new UUID(0, 50), false);
    }

    private static Optional<Blinks.Effect> ours(int ticks) {
        return Optional.of(new Blinks.Effect(ticks, 0, false, false, true));
    }

    @Test
    void h2_h7_aCountedKillHazesHim_andItRunsOut() {
        Rig r = new Rig();
        r.kill(zombie());
        assertEquals(1, r.hops, "handed to his own thread");
        assertTrue(r.hazed.isHazed(HIM));
        assertEquals(ours(40), r.shown);
        r.until(1039);
        assertTrue(r.haze.hides(r.him));
        r.until(1040);
        assertFalse(r.haze.hides(r.him));
        assertEquals(Optional.empty(), r.shown);
        assertEquals(List.of("HAZE start player=Ben t=1000 level=1 ticks=40 forgot=3 refreshed=false",
                "HAZE end player=Ben t=1040 reason=expired elapsed=40"), r.lines);
    }

    /** H2: refreshed to the full time, not added; the first haze's own expiry ends nothing. */
    @Test
    void h2_aSecondKillRefreshes() {
        Rig r = new Rig();
        r.kill(zombie());
        r.until(1030);
        r.kill(zombie());
        assertEquals(ours(40), r.shown);
        r.until(1069);
        assertTrue(r.hazed.isHazed(HIM));
        r.until(1070);
        assertFalse(r.hazed.isHazed(HIM));
        assertEquals(List.of("HAZE start player=Ben t=1000 level=1 ticks=40 forgot=3 refreshed=false",
                "HAZE start player=Ben t=1030 level=1 ticks=40 forgot=3 refreshed=true",
                "HAZE end player=Ben t=1070 reason=expired elapsed=40"), r.lines);
    }

    /** A1.1 (2026-12-23): a lower kill leaves the running time, and the line says the ticks really left; a higher one lengthens. */
    @Test
    void h2_aLowerKillNeverShortens() {
        Rig r = new Rig();
        r.hand = new Hazes.Held(3, 80, 30);
        r.kill(zombie());
        r.until(1010);
        r.hand = new Hazes.Held(1, 40, 30);
        r.kill(zombie());
        assertEquals(ours(70), r.shown);
        r.until(1079);
        assertTrue(r.hazed.isHazed(HIM));
        r.until(1080);
        assertFalse(r.hazed.isHazed(HIM));
        assertEquals(Optional.empty(), r.shown);
        assertEquals(List.of("HAZE start player=Ben t=1000 level=3 ticks=80 forgot=3 refreshed=false",
                "HAZE start player=Ben t=1010 level=1 ticks=70 forgot=3 refreshed=true",
                "HAZE end player=Ben t=1080 reason=expired elapsed=70"), r.lines);
    }

    /**
     * A1.5 (SEAT PLACEHOLDER 2026-12-23): a spectator starts no haze. A player DOWN in a Dragon Fight is alive and in
     * spectator (READ, {@code FightFixtures.onPlayerDeath} and {@code spectate}), and his arrow may land late.
     */
    @Test
    void h2_aSpectatorStartsNone() {
        Rig r = new Rig();
        r.mode = org.bukkit.GameMode.SPECTATOR;
        r.kill(zombie());
        assertEquals(List.of(), r.lines);
        assertFalse(r.hazed.isHazed(HIM));
        assertEquals(Optional.empty(), r.shown);
        r.mode = org.bukkit.GameMode.ADVENTURE;
        r.kill(zombie());
        assertEquals(1, r.lines.size(), "CONTROL: the same rig, in adventure");
    }

    @Test
    void h2_whatStartsNone() {
        Rig r = new Rig();
        r.kill(victim(Player.class, new UUID(0, 51), false));
        r.kill(victim(Zombie.class, new UUID(0, 52), true));
        UUID bitten = new UUID(0, 53);
        r.summons.blowStarted(bitten);
        r.kill(victim(Zombie.class, bitten, false));
        r.summons.blowEnded(bitten);
        r.hand = Hazes.Held.NONE;
        r.kill(zombie());
        r.hand = new Hazes.Held(3, 80, 30);
        r.online = false;
        r.kill(zombie());
        assertEquals(List.of(), r.lines, "a player, a summon, a summon's blow, no Haze in the hand, gone offline");
        r.online = true;
        r.kill(zombie());
        assertEquals(1, r.lines.size(), "CONTROL: the same rig hazes on a counted kill");
    }

    /** H3: a named rule of the one guard, asked with the others; every mob is refused, and nobody once it has ended. */
    @Test
    void h3_theGuardRefusesEveryMob() {
        Rig r = new Rig();
        TargetGuard.Late one = new TargetGuard.Late();
        TargetGuard nobody = new TargetGuard() {
            @Override public boolean hides(Entity entity) { return false; }
            @Override public boolean refuses(Entity mob, LivingEntity target) { return false; }
        };
        one.bind(TargetGuard.all(nobody, nobody));
        one.also(r.haze);
        Entity mob = (Entity) Proxy.newProxyInstance(HazeServiceTest.class.getClassLoader(), new Class<?>[]{Mob.class},
                (p, m, a) -> { throw new UnsupportedOperationException(m.getName()); });
        assertFalse(one.refuses(mob, r.him));
        r.kill(zombie());
        assertTrue(one.hides(r.him), "hidden from a mob ability's choice");
        assertTrue(one.refuses(mob, r.him), "refused as a target");
        assertFalse(one.refuses(mob, zombie()), "nobody else is");
        r.haze.attacked(r.him, Blinks.EndReason.CAST);
        assertFalse(one.refuses(mob, r.him));
        // CONTROL: a rule bound first is still asked.
        TargetGuard.Late kept = new TargetGuard.Late();
        kept.bind(r.haze);
        kept.also(nobody);
        r.kill(zombie());
        assertTrue(kept.refuses(mob, r.him));
    }

    /** A1.8: `also` with nothing bound was silently lost at the later bind; it is refused, for both seams. */
    @Test
    void alsoBeforeBindIsRefused() {
        Rig r = new Rig();
        String guard = org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> new TargetGuard.Late().also(r.haze)).getMessage();
        assertEquals("TargetGuard: bind first, then also(...): a rule added before the bind would be lost", guard);
        String sink = org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> new AttackSink.Late().also(r.haze)).getMessage();
        assertEquals("AttackSink: bind first, then also(...): a sink added before the bind would be lost", sink);
    }

    /** H3 and H4: every end, by its reason; his attack through the one sink, after the Blink; a second end says nothing. */
    @Test
    void h3_h4_theEnds() {
        for (var why : List.of(Blinks.EndReason.CAST, Blinks.EndReason.MELEE, Blinks.EndReason.DEATH, Blinks.EndReason.QUIT,
                Blinks.EndReason.CLEARED)) {
            Rig r = new Rig();
            r.kill(zombie());
            r.until(1010);
            List<String> told = new ArrayList<>();
            AttackSink.Late sink = new AttackSink.Late();
            sink.bind((p, w) -> told.add("blink, hazed=" + r.hazed.isHazed(HIM)));
            sink.also(r.haze);
            switch (why) {
                case DEATH -> r.haze.onDeath(r.him);
                case QUIT -> r.haze.onQuit(r.him);
                default -> sink.attacked(r.him, why);
            }
            assertEquals(Optional.empty(), r.shown, why + ": his Invisibility is off");
            assertEquals("HAZE end player=Ben t=1010 reason=" + Hazes.reason(why) + " elapsed=10", r.lines.getLast());
            if (why == Blinks.EndReason.CAST) assertEquals(List.of("blink, hazed=true"), told, "the Blink first");
            r.haze.onQuit(r.him);
            r.until(1100);
            assertEquals(2, r.lines.size(), why + ": ended once, and its expiry finds nothing");
        }
    }

    /** H3: a Blink still running keeps what it needs when his haze ends; and his own potion is given back. */
    @Test
    void h3_anotherOwnersNeedIsLeftOnHim() {
        // A decoy applied its own, he was hazed over it near its end, and a whistle's hit ends the haze alone.
        Rig r = new Rig();
        var spec = new CastSpec.Decoy(160, 1.4, 2, 24, 10, 8, null, null);
        r.decoy = Optional.of(new DecoyStates.State(860, 1020, new UUID(0, 9), "world", spec,
                new Decoys.AtStart(true, Optional.empty()), new Decoys.AtStart(false, Optional.empty()), () -> 0L));
        r.shown = ours(20);
        r.kill(zombie());
        assertEquals(ours(40), r.shown);
        r.until(1005);
        r.haze.attacked(r.him, Blinks.EndReason.MELEE);
        assertEquals(ours(15), r.shown, "the decoy's remaining 15 ticks");

        // A1.3: a decoy that began BEFORE the kill and ends EARLY; the haze then ends, and the decoy's remainder is not his.
        Rig d = new Rig();
        d.decoy = Optional.of(new DecoyStates.State(870, 1030, new UUID(0, 9), "world", spec,
                new Decoys.AtStart(true, Optional.empty()), new Decoys.AtStart(false, Optional.empty()), () -> 0L));
        d.shown = ours(30);
        d.kill(zombie());
        assertEquals(ours(40), d.shown);
        d.until(1010);
        d.decoy = Optional.empty();   // launched: DecoyService leaves an effect longer than its own had left
        d.haze.attacked(d.him, Blinks.EndReason.MELEE);
        assertEquals(Optional.empty(), d.shown, "the ended decoy's remainder is not his");

        // A1.2: a refresh takes its earlier haze off, which leaves him a running Blink's need: that is not his own either.
        Rig n = new Rig();
        n.now = 1002;
        n.hazed.begin(HIM, new HazedPlayers.State(1000, 1040, 1, false, Optional.empty()));
        n.blinked.begin(HIM, new BlinkedPlayers.State(1001, 1026, new Blinks.InvisibilityAtBlink(false, ours(39))));
        n.shown = ours(24);
        n.kill(zombie());
        n.until(1006);
        n.blinked.end(HIM);   // his hit ends the Blink first; it applied nothing, so it takes nothing off
        n.haze.attacked(n.him, Blinks.EndReason.MELEE);
        assertEquals(Optional.empty(), n.shown, "what was left for the Blink is not his");

        // The same with a Blink that found the haze long enough and applied none of its own.
        Rig b = new Rig();
        b.kill(zombie());
        b.blinked.begin(HIM, new BlinkedPlayers.State(1000, 1030, new Blinks.InvisibilityAtBlink(false, b.shown)));
        b.until(1010);
        b.haze.attacked(b.him, Blinks.EndReason.MELEE);
        assertEquals(ours(20), b.shown, "the Blink's remaining 20 ticks");

        // His own potion, 30 left: given back with 20 left.
        Rig p = new Rig();
        p.shown = Optional.of(new Blinks.Effect(30, 0, false, true, true));
        p.kill(zombie());
        p.until(1010);
        p.haze.attacked(p.him, Blinks.EndReason.CAST);
        assertEquals(Optional.of(new Blinks.Effect(20, 0, false, true, true)), p.shown);
    }
}
