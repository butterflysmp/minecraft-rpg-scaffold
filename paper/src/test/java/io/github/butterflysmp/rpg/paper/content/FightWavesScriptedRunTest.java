package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.fight.MageCycle;
import io.github.butterflysmp.rpg.core.fight.WaveDirector;
import io.github.butterflysmp.rpg.core.fight.WaveRoster;
import io.github.butterflysmp.rpg.core.fight.WaveStartRule;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F10 PART 3 (the seat's brief W3, 2026-12-18, TESTS): A SCRIPTED RUN, the fight's bookkeeping without a server. A
 * director built from the SHIPPED content (through the real loader), its start rule, and the fight's roster
 * ({@link WaveRoster}) fed exactly as {@code FightWaves} feeds them: every order spawned (a Skreel with its mount, which
 * has no token), deaths to each threshold, a Phage's split adopted, a body removed without a death, the end. At EVERY
 * step the roster and the director's snapshot agree (tokened bodies = wave alive + fodder alive), and at the end the
 * roster is empty and the snapshot counts nothing alive.
 */
class FightWavesScriptedRunTest {

    private static final File SHIPPED = new File("src/main/resources/content/fights");

    private final WaveRoster roster = new WaveRoster();
    private final List<UUID> spawned = new ArrayList<>();
    private int next = 1;

    private FightContent.Waves shipped() {
        Map<String, FightContent> fights = new FightLoader(Logger.getAnonymousLogger(), FightLoaderTest.MOBS::contains,
                key -> true).loadAll(SHIPPED);
        return fights.get("dragon").waves();
    }

    private UUID body() {
        UUID id = new UUID(7L, next++);
        spawned.add(id);
        return id;
    }

    /** One order spawned as FightWaves spawns it: the body tokened, a Skreel's mount owned with no token. */
    private void spawn(WaveDirector d, WaveDirector.SpawnOrder o) {
        assertTrue(d.spawned(o.token()));
        roster.owned(body(), o.token(), o.mobId(), o.groupId());
        if (o.mobId().equals("skreel")) roster.mount(body(), "withered_mount");
    }

    private void agree(WaveDirector d, String when) {
        WaveDirector.Snapshot s = d.snapshot();
        assertEquals(s.waveAlive() + s.fodderAlive(), roster.tokened(), when + ": roster " + roster.entries() + " vs " + s);
    }

    /** The order FightWaves.onDeath follows: forget, then (a tokened body only) tell the director. */
    private void die(WaveDirector d, UUID id) {
        WaveRoster.Entry e = roster.gone(id).orElseThrow();
        if (!e.mount()) assertTrue(d.died(e.token()));
    }

    private List<WaveRoster.Entry> living(WaveDirector d, String group, boolean counting) {
        List<WaveRoster.Entry> out = new ArrayList<>();
        for (WaveRoster.Entry e : roster.entries()) {
            if (e.mount() || !group.equals(e.groupId())) continue;
            if (counting == !e.mobId().equals("enderman")) out.add(e);
        }
        return out;
    }

    @Test
    void theShippedWavesRunEndToEndAndTheRosterAndSnapshotAgreeAtEveryStep() {
        FightContent.Waves w = shipped();
        assertEquals(FightContent.WavesStart.FIRST_SLOW_CLOSE, w.start(), "the shipped rule");
        WaveDirector d = new WaveDirector(w.settings(), w.fodder(), new Random(20261218L));
        WaveStartRule rule = new WaveStartRule(w.start() == FightContent.WavesStart.FIGHT_START);

        long t = 0;
        d.fightStarted(t);
        assertFalse(rule.fightStarted(), "first_slow_close does not start at the fight's start");
        // The trickle alone until the first slow close: one Enderman per 100 ticks.
        for (t = 1; t <= 250; t++) {
            for (WaveDirector.SpawnOrder o : d.tick(t)) {
                assertEquals(WaveDirector.Kind.TRICKLE, o.kind(), "no group before waves start, t=" + t);
                spawn(d, o);
            }
            agree(d, "trickle t=" + t);
        }
        assertEquals(2, roster.tokened(), "Endermen at 100 and 200");
        // The ring's phases as the loop sees them: FAST_CLOSE, then the first SLOW_CLOSE starts the waves.
        assertFalse(rule.phaseChanged(MageCycle.Phase.FAST_CLOSE));
        assertTrue(rule.phaseChanged(MageCycle.Phase.SLOW_CLOSE));
        d.wavesStart(t);
        String first = null;
        for (WaveDirector.SpawnOrder o : d.tick(t)) {
            if (o.kind() == WaveDirector.Kind.GROUP) first = o.groupId();
            spawn(d, o);
        }
        agree(d, "first release");
        assertTrue(first != null, "the first group released at once");
        assertEquals(first, d.snapshot().currentGroupId());
        assertEquals(roster.tokened() + roster.mounts(), roster.size());

        // Deaths to each threshold, three groups running: kill counting members until the next group is released.
        for (int round = 0; round < 3; round++) {
            String current = d.snapshot().currentGroupId();
            boolean released = false;
            while (!released) {
                List<WaveRoster.Entry> counting = living(d, current, true);
                assertFalse(counting.isEmpty(), "a counting member is left to kill in " + current);
                die(d, counting.get(0).body());
                agree(d, "a death in " + current);
                // A Skreel's mount dies too when its rider does in this script: forgotten, counted by nothing.
                for (int k = 0; k < 41 && !released; k++) {
                    t++;
                    for (WaveDirector.SpawnOrder o : d.tick(t)) {
                        if (o.kind() == WaveDirector.Kind.GROUP) released = true;
                        spawn(d, o);
                    }
                    agree(d, "tick " + t);
                }
            }
            assertTrue(!current.equals(d.snapshot().currentGroupId()), "a new group after " + current);
        }

        // A mount dies: forgotten, and the snapshot does not move.
        Optional<WaveRoster.Entry> mount = roster.entries().stream().filter(WaveRoster.Entry::mount).findFirst();
        if (mount.isPresent()) {
            WaveDirector.Snapshot before = d.snapshot();
            die(d, mount.get().body());
            assertEquals(before, d.snapshot(), "a mount counts toward nothing");
            agree(d, "a mount died");
        }

        // A Phage's split: its death first (forgotten, told), then two children adopted from its token.
        WaveRoster.Entry phage = roster.entries().stream().filter(e -> "phage".equals(e.mobId())).findFirst()
                .orElseGet(() -> {
                    // No group with a Phage was released by this seed: adopt from any tokened body (any group or the
                    // trickle may be a parent), which is what the director allows.
                    return roster.entries().stream().filter(e -> !e.mount()).findFirst().orElseThrow();
                });
        int waveBefore = d.snapshot().waveAlive();
        die(d, phage.body());
        for (int c = 0; c < 2; c++) {
            WaveDirector.Token child = d.adopt(phage.token()).orElseThrow();
            roster.owned(body(), child, "phage", null);
            agree(d, "child " + c);
        }
        assertEquals(waveBefore + 2 - (phage.mobId().equals("enderman") ? 0 : 1), d.snapshot().waveAlive(),
                "two children are wave bodies; the parent's death took one away unless it was fodder");

        // A body gone without a death (the sweep): removed.
        WaveRoster.Entry lost = roster.entries().stream().filter(e -> !e.mount()).findFirst().orElseThrow();
        roster.gone(lost.body());
        assertTrue(d.removed(lost.token()));
        agree(d, "a removal");

        // THE END, as FightWaves.end does it: stop, each tokened body told removed, every body removed.
        d.stop();
        for (WaveRoster.Entry e : roster.entries()) if (!e.mount()) assertTrue(d.removed(e.token()));
        int owned = roster.size();
        List<UUID> removed = roster.removeAll();
        assertEquals(owned, removed.size(), "every owned body is handed back to be removed");
        assertEquals(0, roster.size(), "nothing owned after the end");
        assertEquals(0, d.snapshot().waveAlive());
        assertEquals(0, d.snapshot().fodderAlive());
        assertTrue(d.snapshot().stopped());
        assertEquals(List.of(), d.tick(t + 1000), "no order after the end");
        assertTrue(d.adopt(phage.token()).isEmpty(), "a child born after the end is not adopted: the caller removes it");
    }
}
