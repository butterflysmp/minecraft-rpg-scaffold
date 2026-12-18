package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.fight.MageCycle;
import io.github.butterflysmp.rpg.core.fight.WaveDirector;
import io.github.butterflysmp.rpg.core.fight.WaveRoster;
import io.github.butterflysmp.rpg.core.fight.WaveStartRule;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F10 PART 3 (the seat's brief W3 and its amendment A5, 2026-12-18): THE DIRECTOR AND THE ROSTER AGREE UNDER THIS
 * SCRIPT. That is all it claims. It does NOT run {@code FightWaves} (which needs a server): it drives the core
 * {@link WaveDirector}, built from the SHIPPED content through the real loader, and the core {@link WaveRoster}, with
 * the calls in the order {@code FightWaves} makes them (read, not executed: the order itself is pinned on the source
 * by {@code FightWavesWiringSourceTest}).
 *
 * <p>The script, seed {@link #SEED}: the trickle alone until the first slow close; then groups released by killing
 * counting members (never a Phage while another counting member is left) until a group with a Skreel AND a group with a
 * Phage have both been released and a Phage is alive; a mount's death; a Phage's death and its two children adopted
 * from ITS token; a removal; the end. At every step the roster's tokened bodies equal the snapshot's wave plus fodder
 * alive, and at the end the roster is empty and the snapshot counts nothing alive.
 */
class WaveDirectorRosterScriptTest {

    private static final File SHIPPED = new File("src/main/resources/content/fights");
    static final long SEED = 20261218L;

    private final WaveRoster roster = new WaveRoster();
    private final List<String> released = new ArrayList<>();
    private int next = 1;

    private FightContent.Waves shipped() {
        Map<String, FightContent> fights = new FightLoader(Logger.getAnonymousLogger(), FightLoaderTest.MOBS::contains,
                key -> true).loadAll(SHIPPED);
        return fights.get("dragon").waves();
    }

    /** One order spawned as FightWaves spawns it: the body tokened, a Skreel's mount owned with no token. */
    private void spawn(WaveDirector d, WaveDirector.SpawnOrder o) {
        assertTrue(d.spawned(o.token()));
        roster.owned(new UUID(7L, next++), o.token(), o.mobId(), o.groupId());
        if (o.mobId().equals("skreel")) roster.mount(new UUID(7L, next++), "withered_mount");
    }

    /** One tick: its orders spawned. A group is released whole in one tick, so it is recorded once here. */
    private boolean tickAndSpawn(WaveDirector d, long t) {
        String group = null;
        for (WaveDirector.SpawnOrder o : d.tick(t)) {
            if (o.kind() == WaveDirector.Kind.GROUP) group = o.groupId();
            spawn(d, o);
        }
        if (group != null) released.add(group);
        return group != null;
    }

    private void agree(WaveDirector d, String when) {
        WaveDirector.Snapshot s = d.snapshot();
        assertEquals(s.waveAlive() + s.fodderAlive(), roster.tokened(), when + ": roster " + roster.entries() + " vs " + s);
    }

    /** The order FightWaves.onDeath follows: forget, then (a tokened body only) tell the director. */
    private WaveRoster.Entry die(WaveDirector d, UUID id) {
        WaveRoster.Entry e = roster.gone(id).orElseThrow();
        if (!e.mount()) assertTrue(d.died(e.token()));
        return e;
    }

    private boolean alive(String mob) {
        return roster.entries().stream().anyMatch(e -> !e.mount() && mob.equals(e.mobId()));
    }

    @Test
    void theDirectorAndTheRosterAgreeUnderThisScript() {
        FightContent.Waves w = shipped();
        assertEquals(FightContent.WavesStart.FIRST_SLOW_CLOSE, w.start(), "the shipped rule");
        WaveDirector d = new WaveDirector(w.settings(), w.fodder(), new java.util.Random(SEED));
        WaveStartRule rule = new WaveStartRule(w.start() == FightContent.WavesStart.FIGHT_START);

        long t = 0;
        d.fightStarted(t);
        assertFalse(rule.fightStarted(), "first_slow_close does not start at the fight's start");
        for (t = 1; t <= 250; t++) {
            for (WaveDirector.SpawnOrder o : d.tick(t)) {
                assertEquals(WaveDirector.Kind.TRICKLE, o.kind(), "no group before waves start, t=" + t);
                spawn(d, o);
            }
            agree(d, "trickle t=" + t);
        }
        assertEquals(2, roster.tokened(), "Endermen at 100 and 200");
        assertFalse(rule.phaseChanged(MageCycle.Phase.FAST_CLOSE));
        assertTrue(rule.phaseChanged(MageCycle.Phase.SLOW_CLOSE));
        d.wavesStart(t);
        assertTrue(tickAndSpawn(d, t), "the first group released at once");
        agree(d, "first release");

        // Release groups until a Skreel's group and a Phage's group have both come, with a Phage alive.
        int rounds = 0;
        while (!(alive("phage") && roster.mounts() > 0)) {
            assertTrue(++rounds <= 12, "a Skreel and a Phage within 12 releases: " + released);
            String current = d.snapshot().currentGroupId();
            boolean next = false;
            while (!next) {
                // A counting member of the current group, a Phage last.
                WaveRoster.Entry victim = roster.entries().stream()
                        .filter(e -> !e.mount() && current.equals(e.groupId()) && !e.mobId().equals("enderman"))
                        .min(Comparator.comparing(e -> e.mobId().equals("phage")))
                        .orElseThrow(() -> new AssertionError("a counting member is left in " + current));
                die(d, victim.body());
                agree(d, "a death in " + current);
                for (int k = 0; k < 41 && !next; k++) {
                    t++;
                    next = tickAndSpawn(d, t);
                    agree(d, "tick " + t);
                }
            }
        }
        // EXECUTED 2026-12-18 at SEED: the groups released, in order.
        assertEquals(List.of("scouts", "bells", "riders", "bells", "host"), released, "the groups this seed released");
        assertTrue(released.contains("riders") || released.contains("host"), "a group with a Skreel came");
        assertTrue(released.contains("scouts") || released.contains("wall") || released.contains("host"),
                "a group with a Phage came");

        // A mount dies: forgotten, and the snapshot does not move.
        WaveRoster.Entry mount = roster.entries().stream().filter(WaveRoster.Entry::mount).findFirst().orElseThrow();
        WaveDirector.Snapshot before = d.snapshot();
        die(d, mount.body());
        assertEquals(before, d.snapshot(), "a mount counts toward nothing");
        agree(d, "a mount died");

        // A PHAGE's split: its death first (forgotten, told), then two children adopted from ITS token.
        WaveRoster.Entry phage = roster.entries().stream().filter(e -> !e.mount() && "phage".equals(e.mobId()))
                .findFirst().orElseThrow();
        int waveBefore = d.snapshot().waveAlive();
        assertEquals("phage", die(d, phage.body()).mobId());
        List<WaveDirector.Token> children = new ArrayList<>();
        for (int c = 0; c < 2; c++) {
            WaveDirector.Token child = d.adopt(phage.token()).orElseThrow();
            children.add(child);
            roster.owned(new UUID(8L, c), child, "phage", null);
            agree(d, "child " + c);
        }
        assertEquals(waveBefore - 1 + 2, d.snapshot().waveAlive(), "the Phage went, its two children came");
        assertEquals(2, children.stream().distinct().count(), "two new tokens");

        // A body gone without a death (the sweep): removed.
        WaveRoster.Entry lost = roster.entries().stream().filter(e -> !e.mount()).findFirst().orElseThrow();
        roster.gone(lost.body());
        assertTrue(d.removed(lost.token()));
        agree(d, "a removal");

        // THE END, as FightWaves.end does it: stop, each tokened body told removed, every body removed.
        d.stop();
        for (WaveRoster.Entry e : roster.entries()) if (!e.mount()) assertTrue(d.removed(e.token()));
        int owned = roster.size();
        assertEquals(owned, roster.removeAll().size(), "every owned body is handed back to be removed");
        assertEquals(0, roster.size(), "nothing owned after the end");
        assertEquals(0, d.snapshot().waveAlive());
        assertEquals(0, d.snapshot().fodderAlive());
        assertTrue(d.snapshot().stopped());
        assertEquals(List.of(), d.tick(t + 1000), "no order after the end");
        assertTrue(d.adopt(phage.token()).isEmpty(), "a child born after the end is not adopted: the caller removes it");
    }
}
