package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F10 PART 1, THE WAVE DIRECTOR (the seat's brief W1, 2026-12-18, M2, and its amendment A1 to A6). Ben, 2026-11-19:
 * "when the previous group is basically defeated, say 25% of them left, the next group spawns in spread out throughout
 * the arena", and "Endermen should spawn frequently throughout the fight".
 *
 * <p>The groups here are TEST FIXTURES, not the placeholder groups (those are content, part 2). The fraction is Ben's
 * 0.25; every other number is a SEAT PLACEHOLDER of 2026-12-18 or a fixture value chosen so the row can tell its cases
 * apart. Most rows run with no gap between groups (0) so the gap is tested only where it is named. The fodder mob is
 * {@code enderman}.
 */
class WaveDirectorTest {

    private static final String FODDER = "enderman";
    private static final FodderSettings FODDER_12 = new FodderSettings(100, 1, 12);

    private static WaveGroup group(String id, Object... mobAndCount) {
        List<WaveGroup.Member> members = new ArrayList<>();
        for (int i = 0; i < mobAndCount.length; i += 2) {
            members.add(new WaveGroup.Member((String) mobAndCount[i], (Integer) mobAndCount[i + 1]));
        }
        return new WaveGroup(id, members);
    }

    private static WaveDirector director(long seed, int maxAlive, long gap, FodderSettings fodder,
                                         WaveGroup... groups) {
        return new WaveDirector(new WaveSettings(List.of(groups), 0.25, maxAlive, gap, 40.0, FODDER), fodder,
                new Random(seed));
    }

    private static WaveDirector director(long seed, int maxAlive, FodderSettings fodder, WaveGroup... groups) {
        return director(seed, maxAlive, 0L, fodder, groups);
    }

    private static WaveDirector director(long seed, int maxAlive, WaveGroup... groups) {
        return director(seed, maxAlive, 0L, FODDER_12, groups);
    }

    private static void spawnAll(WaveDirector d, List<WaveDirector.SpawnOrder> orders) {
        for (WaveDirector.SpawnOrder o : orders) assertTrue(d.spawned(o.token()));
    }

    private static List<WaveDirector.SpawnOrder> counting(List<WaveDirector.SpawnOrder> orders) {
        return orders.stream().filter(o -> !o.mobId().equals(FODDER)).toList();
    }

    private static List<WaveDirector.SpawnOrder> fodderOf(List<WaveDirector.SpawnOrder> orders) {
        return orders.stream().filter(o -> o.mobId().equals(FODDER)).toList();
    }

    /** Every order of one release names the same group, and the release is the whole group, member by member. */
    private static String oneGroup(List<WaveDirector.SpawnOrder> orders, WaveSettings settings) {
        assertFalse(orders.isEmpty(), "a group was released");
        String id = orders.get(0).groupId();
        for (WaveDirector.SpawnOrder o : orders) {
            assertEquals(WaveDirector.Kind.GROUP, o.kind());
            assertEquals(id, o.groupId());
        }
        WaveGroup g = settings.groups().stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
        assertEquals(g.totalCount(), orders.size(), "the whole group, " + id);
        return id;
    }

    // --- starts -----------------------------------------------------------------------------------------------------

    @Test
    void nothingIsHandedOutBeforeEitherStart() {
        WaveDirector d = director(1, 24, group("a", "knell", 2));
        for (long t = 0; t <= 500; t++) assertEquals(List.of(), d.tick(t));
    }

    @Test
    void wavesStartRollsOneGroupAndASecondCallIsIgnored() {
        WaveDirector d = director(1, 24, group("a", "knell", 2), group("b", "phage", 3));
        d.wavesStart(0);
        d.wavesStart(0);
        d.wavesStart(5);
        List<WaveDirector.SpawnOrder> first = d.tick(5);
        assertEquals(1, first.stream().map(WaveDirector.SpawnOrder::groupId).distinct().count());
        for (long t = 6; t < 200; t++) assertEquals(List.of(), d.tick(t), "no second group from a second start");
    }

    @Test
    void fightStartedTwiceDoesNotRestartTheTrickleClock() {
        WaveDirector d = director(1, 24, group("a", "knell", 2));
        d.fightStarted(0);
        for (long t = 1; t < 50; t++) assertEquals(List.of(), d.tick(t));
        d.fightStarted(50);
        for (long t = 50; t < 100; t++) assertEquals(List.of(), d.tick(t));
        assertEquals(1, d.tick(100).size(), "due at 0 + 100, not 50 + 100");
    }

    @Test
    void ticksMayNotRunBackwards() {
        WaveDirector d = director(1, 24, group("a", "knell", 2));
        d.tick(10);
        assertEquals("ticks may not run backwards: 9 after 10",
                assertThrows(IllegalArgumentException.class, () -> d.tick(9)).getMessage());
    }

    // --- end to end -------------------------------------------------------------------------------------------------

    /**
     * A SEEDED RUN OF SIX GROUPS. Each group is spawned whole; its counting members die one at a time with a tick after
     * each death; the next group is released on the tick after the death that brings the counting alive to
     * floor(size / 4), and on no earlier tick. Leftovers of every group stay alive and fight-owned.
     */
    @Test
    void aSeededRunOfSixGroupsReleasesEachNextGroupAtTheThresholdAndNotOneDeathEarlier() {
        WaveSettings settings = new WaveSettings(List.of(
                group("a", "phage", 4),
                group("b", "knell", 8),
                group("c", "skreel", 3, FODDER, 1)), 0.25, 24, 0L, 40.0, FODDER);
        WaveDirector d = new WaveDirector(settings, FODDER_12, new Random(7));
        long t = 0;
        d.wavesStart(t);
        List<WaveDirector.SpawnOrder> orders = d.tick(++t);
        Set<WaveDirector.Token> tokens = new HashSet<>();
        int countingLeft = 0;
        int fodderLeft = 0;
        String previous = null;
        for (int n = 0; n < 6; n++) {
            String id = oneGroup(orders, settings);
            if (previous != null) assertNotEquals(previous, id, "never the same group twice running");
            for (WaveDirector.SpawnOrder o : orders) assertTrue(tokens.add(o.token()), "every token is new");
            spawnAll(d, orders);
            List<WaveDirector.SpawnOrder> count = counting(orders);
            int size = count.size();
            fodderLeft += fodderOf(orders).size();
            int releaseAt = size / 4; // the grid of WaveSettingsTest, for 0.25
            assertEquals(id, d.snapshot().currentGroupId());
            assertEquals(size, d.snapshot().countingSize());
            assertEquals(size, d.snapshot().countingAlive());
            assertEquals(countingLeft + size, d.snapshot().waveAlive(), "wave bodies: counting members only");
            assertEquals(fodderLeft, d.snapshot().fodderAlive());
            List<WaveDirector.SpawnOrder> next = List.of();
            for (int k = 0; k < size; k++) {
                assertTrue(d.died(count.get(k).token()));
                int alive = size - k - 1;
                // Read before the tick: on the releasing tick the snapshot's current group is already the next one.
                assertEquals(alive, d.snapshot().countingAlive());
                next = d.tick(++t);
                if (alive > releaseAt) {
                    assertEquals(List.of(), next, id + ": " + alive + " of " + size + " alive is not yet 25% left");
                } else {
                    assertFalse(next.isEmpty(), id + ": " + alive + " of " + size + " alive releases the next");
                    break;
                }
            }
            assertFalse(d.snapshot().waitingOnCap(), "the run never fills 24");
            countingLeft += releaseAt;
            orders = next;
            previous = id;
        }
    }

    // --- the roll ---------------------------------------------------------------------------------------------------

    private static List<String> rollSequence(WaveDirector d, int groups) {
        List<String> ids = new ArrayList<>();
        long t = 0;
        d.wavesStart(t);
        List<WaveDirector.SpawnOrder> orders = d.tick(++t);
        for (int n = 0; n < groups; n++) {
            assertEquals(1, orders.size());
            ids.add(orders.get(0).groupId());
            spawnAll(d, orders);
            d.died(orders.get(0).token());
            orders = d.tick(++t);
        }
        return ids;
    }

    @Test
    void withTwoGroupsTheRollAlternatesAndWithThreeNeverRepeats() {
        List<String> two = rollSequence(director(3, 24, group("a", "knell", 1), group("b", "knell", 1)), 40);
        for (int i = 1; i < two.size(); i++) assertNotEquals(two.get(i - 1), two.get(i), "roll " + i + ": " + two);
        List<String> three = rollSequence(director(3, 24, group("a", "knell", 1), group("b", "knell", 1),
                group("c", "knell", 1)), 60);
        for (int i = 1; i < three.size(); i++) {
            assertNotEquals(three.get(i - 1), three.get(i), "roll " + i + ": " + three);
        }
        assertEquals(Set.of("a", "b", "c"), new HashSet<>(three), "every group is rolled");
    }

    @Test
    void aSingleGroupTableRepeatsItsGroup() {
        List<String> ids = rollSequence(director(3, 24, group("solo", "knell", 1)), 5);
        assertEquals(List.of("solo", "solo", "solo", "solo", "solo"), ids);
    }

    // --- the wave cap -----------------------------------------------------------------------------------------------

    @Test
    void theCapMakesARolledGroupWaitAndReleasesTheSameGroupOnTheTickRoomAppears() {
        WaveDirector d = director(11, 9, group("g1", "knell", 8), group("g2", "phage", 8), group("g3", "phalanx", 8));
        long t = 0;
        d.wavesStart(t);
        List<WaveDirector.SpawnOrder> first = d.tick(++t);
        spawnAll(d, first);
        for (int k = 0; k < 6; k++) d.died(first.get(k).token());
        // 2 of 8 alive is 25% left: the next group is rolled, but 2 + 8 = 10 is over 9.
        long rolledOn = ++t;
        assertEquals(List.of(), d.tick(rolledOn));
        WaveDirector.Snapshot waiting = d.snapshot();
        assertTrue(waiting.waitingOnCap());
        assertEquals(WaveDirector.Wait.CAP, waiting.waitReason());
        assertEquals(rolledOn, waiting.waitingSinceTick(), "A3: the tick it was rolled on");
        String rolled = waiting.waitingGroupId();
        assertNotEquals(waiting.currentGroupId(), rolled);
        for (int i = 0; i < 50; i++) {
            assertEquals(List.of(), d.tick(++t));
            assertEquals(rolled, d.snapshot().waitingGroupId(), "the SAME group waits; nothing is re-rolled");
            assertEquals(rolledOn, d.snapshot().waitingSinceTick(), "and the tick it was rolled on does not move");
        }
        d.died(first.get(6).token()); // 1 + 8 = 9 fits
        List<WaveDirector.SpawnOrder> released = d.tick(++t);
        assertEquals(8, released.size());
        for (WaveDirector.SpawnOrder o : released) assertEquals(rolled, o.groupId());
        assertFalse(d.snapshot().waitingOnCap());
        assertEquals(WaveDirector.Wait.NONE, d.snapshot().waitReason());
        assertEquals(-1L, d.snapshot().waitingSinceTick(), "nothing waits");
        assertEquals(rolled, d.snapshot().currentGroupId());
        assertEquals(9, d.snapshot().waveAlive());
    }

    // --- failures ---------------------------------------------------------------------------------------------------

    @Test
    void failuresShrinkTheGroupSoItCannotStallOnABodyNeverPlaced() {
        WaveDirector d = director(1, 24, group("a", "phage", 4));
        long t = 0;
        d.wavesStart(t);
        List<WaveDirector.SpawnOrder> orders = d.tick(++t);
        assertTrue(d.failed(orders.get(0).token()));
        assertTrue(d.failed(orders.get(1).token()));
        spawnAll(d, orders.subList(2, 4));
        assertEquals(2, d.snapshot().countingSize());
        assertEquals(2, d.snapshot().waveAlive());
        d.died(orders.get(2).token());
        // 1 alive of 4 would release; 1 alive of 2 does not.
        assertEquals(List.of(), d.tick(++t));
        d.died(orders.get(3).token());
        assertEquals(4, d.tick(++t).size());
    }

    @Test
    void aGroupWhoseEveryCountingMemberFailedIsPassedAtOnce() {
        WaveDirector d = director(1, 24, group("a", "phage", 2, FODDER, 2));
        long t = 0;
        d.wavesStart(t);
        List<WaveDirector.SpawnOrder> orders = d.tick(++t);
        for (WaveDirector.SpawnOrder o : orders) {
            if (o.mobId().equals(FODDER)) assertTrue(d.spawned(o.token()));
            else assertTrue(d.failed(o.token()));
        }
        assertEquals(0, d.snapshot().countingSize());
        List<WaveDirector.SpawnOrder> next = d.tick(++t);
        assertEquals(4, next.size(), "passed on the next tick (no gap here)");
        assertEquals(2, d.snapshot().waveAlive(), "the new group's two Phages");
        assertEquals(2 + 2, d.snapshot().fodderAlive(), "its Endermen stay fight-owned, under the fodder cap");
    }

    // --- adopted children -------------------------------------------------------------------------------------------

    @Test
    void adoptedChildrenCountTowardTheCapAndNotTowardTheFraction() {
        WaveDirector d = director(1, 7, group("a", "phage", 4));
        long t = 0;
        d.wavesStart(t);
        List<WaveDirector.SpawnOrder> orders = d.tick(++t);
        spawnAll(d, orders);
        // A Phage splits when it dies (PLAN-dragon-mobs G4): the parent is gone before its children are adopted.
        d.died(orders.get(0).token());
        WaveDirector.Token c1 = d.adopt(orders.get(0).token()).orElseThrow();
        d.adopt(orders.get(0).token()).orElseThrow();
        d.died(orders.get(1).token());
        d.adopt(orders.get(1).token()).orElseThrow();
        assertEquals(4, d.snapshot().countingSize(), "children do not join the group's size");
        assertEquals(2, d.snapshot().countingAlive());
        assertEquals(2 + 3, d.snapshot().waveAlive());
        d.died(orders.get(2).token());
        // 1 of 4 alive: the next is rolled; but 1 + 3 children + 4 = 8 is over 7.
        assertEquals(List.of(), d.tick(++t));
        assertTrue(d.snapshot().waitingOnCap());
        assertTrue(d.died(c1));
        assertEquals(4, d.tick(++t).size(), "1 + 2 children + 4 = 7 fits");
    }

    @Test
    void adoptionNeedsATokenThisDirectorIssued() {
        WaveDirector d = director(1, 24, group("a", "phage", 1));
        assertEquals(Optional.empty(), d.adopt(new WaveDirector.Token(1)));
        d.wavesStart(0);
        WaveDirector.SpawnOrder o = d.tick(1).get(0);
        WaveDirector.Token child = d.adopt(o.token()).orElseThrow();
        assertTrue(d.adopt(child).isPresent(), "a child's child is adopted too");
        assertEquals(Optional.empty(), d.adopt(new WaveDirector.Token(999)));
    }

    // --- A1: THE FODDER SHARES ONE CAP AND FILLS NO WAVE CAP --------------------------------------------------------

    @Test
    void aGroupsFodderHoldsNeitherTheFractionNorTheWaveCap() {
        WaveDirector d = director(1, 5, group("a", "knell", 4, FODDER, 4));
        long t = 0;
        d.wavesStart(t);
        List<WaveDirector.SpawnOrder> orders = d.tick(++t);
        assertEquals(8, orders.size());
        spawnAll(d, orders);
        assertEquals(4, d.snapshot().waveAlive());
        assertEquals(4, d.snapshot().fodderAlive());
        List<WaveDirector.SpawnOrder> knells = counting(orders);
        d.died(knells.get(0).token());
        d.died(knells.get(1).token());
        assertEquals(List.of(), d.tick(++t));
        d.died(knells.get(2).token());
        // 1 of 4 knells alive, all 4 Endermen alive: released, and 1 + 4 = 5 fits the wave cap of 5.
        List<WaveDirector.SpawnOrder> next = d.tick(++t);
        assertEquals(8, next.size());
        assertEquals(5, d.snapshot().waveAlive());
        assertEquals(8, d.snapshot().fodderAlive());
    }

    @Test
    void aGroupsFodderPastTheFodderCapIsSkippedAndTheGroupStillReleases() {
        WaveDirector d = director(1, 24, new FodderSettings(100, 1, 3), group("solo", "knell", 2, FODDER, 4));
        long t = 0;
        d.wavesStart(t);
        List<WaveDirector.SpawnOrder> first = d.tick(++t);
        assertEquals(2, counting(first).size());
        assertEquals(3, fodderOf(first).size(), "the fourth Enderman is skipped at the fodder cap of 3");
        spawnAll(d, first);
        for (WaveDirector.SpawnOrder k : counting(first)) d.died(k.token());
        List<WaveDirector.SpawnOrder> second = d.tick(++t);
        assertEquals(2, second.size(), "released anyway, with every Enderman skipped");
        assertEquals(0, fodderOf(second).size());
        assertEquals(3, d.snapshot().fodderAlive());
        assertEquals(2, d.snapshot().countingSize(), "skipped fodder never touches the group's size");
    }

    @Test
    void theTrickleAndAGroupsFodderShareOneCap() {
        WaveDirector d = director(1, 24, new FodderSettings(10, 1, 4), group("a", "knell", 1, FODDER, 3));
        d.fightStarted(0);
        d.wavesStart(0);
        List<WaveDirector.SpawnOrder> group = d.tick(1);
        assertEquals(4, group.size());
        spawnAll(d, group);
        assertEquals(3, d.snapshot().fodderAlive());
        List<WaveDirector.SpawnOrder> one = d.tick(10);
        assertEquals(1, one.size(), "one place left under 4");
        assertEquals(WaveDirector.Kind.TRICKLE, one.get(0).kind());
        assertEquals(List.of(), d.tick(20), "the group's Endermen and the trickle's fill one cap");
        d.died(fodderOf(group).get(0).token());
        assertEquals(1, d.tick(30).size(), "a group's Enderman dying frees a place for the trickle");
    }

    // --- A2: THE GAP BETWEEN GROUPS ---------------------------------------------------------------------------------

    @Test
    void aThresholdReachedAtOnceStillWaitsOutTheGap() {
        WaveDirector d = director(1, 24, 40L, FODDER_12, group("solo", "knell", 1));
        d.wavesStart(0);
        List<WaveDirector.SpawnOrder> first = d.tick(1);
        assertEquals(1, first.size(), "the first group waits on no gap");
        spawnAll(d, first);
        d.died(first.get(0).token());
        assertEquals(List.of(), d.tick(2));
        WaveDirector.Snapshot s = d.snapshot();
        assertEquals("solo", s.waitingGroupId());
        assertTrue(s.waitingOnGap());
        assertEquals(WaveDirector.Wait.GAP, s.waitReason());
        assertEquals(2L, s.waitingSinceTick(), "A3: rolled on tick 2");
        for (long t = 3; t <= 40; t++) assertEquals(List.of(), d.tick(t), "tick " + t + " is inside the gap");
        assertEquals(1, d.tick(41).size(), "41 is 40 after the release on 1");
    }

    @Test
    void aGroupWhoseMembersAllFailDoesNotRollEveryTick() {
        WaveDirector d = director(1, 24, 40L, FODDER_12, group("solo", "phage", 2));
        d.wavesStart(0);
        List<Long> releases = new ArrayList<>();
        for (long t = 1; t <= 200; t++) {
            List<WaveDirector.SpawnOrder> out = d.tick(t);
            if (out.isEmpty()) continue;
            releases.add(t);
            for (WaveDirector.SpawnOrder o : out) assertTrue(d.failed(o.token()));
        }
        assertEquals(List.of(1L, 41L, 81L, 121L, 161L), releases);
    }

    @Test
    void aGapOfZeroMeansNoGap() {
        WaveDirector d = director(1, 24, 0L, FODDER_12, group("solo", "knell", 1));
        d.wavesStart(0);
        List<WaveDirector.SpawnOrder> first = d.tick(1);
        spawnAll(d, first);
        d.died(first.get(0).token());
        assertEquals(1, d.tick(2).size());
    }

    @Test
    void theGapNeverChangesWhichGroupWasRolled() {
        WaveDirector d = director(9, 24, 40L, FODDER_12, group("a", "knell", 1), group("b", "knell", 1),
                group("c", "knell", 1));
        d.wavesStart(0);
        List<WaveDirector.SpawnOrder> first = d.tick(1);
        spawnAll(d, first);
        d.died(first.get(0).token());
        assertEquals(List.of(), d.tick(2));
        String rolled = d.snapshot().waitingGroupId();
        for (long t = 3; t <= 40; t++) {
            assertEquals(List.of(), d.tick(t));
            assertEquals(rolled, d.snapshot().waitingGroupId());
        }
        List<WaveDirector.SpawnOrder> released = d.tick(41);
        assertEquals(rolled, released.get(0).groupId());
    }

    // --- A5: THE SIX GAPS THE REVIEW NAMED --------------------------------------------------------------------------

    /** A5 (1): a leftover's death and a failure are charged to the body's OWN group, never to the current one. */
    @Test
    void eachBodyIsChargedToItsOwnGroupNotTheCurrentOne() {
        WaveDirector d = director(1, 24, group("a", "knell", 8), group("b", "knell", 8));
        long t = 0;
        d.wavesStart(t);
        List<WaveDirector.SpawnOrder> first = d.tick(++t);
        String firstId = first.get(0).groupId();
        spawnAll(d, first.subList(0, 7)); // the eighth stays an unplaced order
        for (int k = 0; k < 6; k++) d.died(first.get(k).token());
        // 1 spawned + 1 unplaced = 2 of 8: the next group.
        List<WaveDirector.SpawnOrder> second = d.tick(++t);
        assertEquals(8, second.size());
        assertNotEquals(firstId, second.get(0).groupId());
        spawnAll(d, second);
        assertTrue(d.died(first.get(6).token()), "a leftover of the first group dies");
        assertTrue(d.failed(first.get(7).token()), "and the first group's unplaced member fails");
        WaveDirector.Snapshot s = d.snapshot();
        assertEquals(second.get(0).groupId(), s.currentGroupId());
        assertEquals(8, s.countingAlive(), "the current group's count does not move");
        assertEquals(8, s.countingSize());
        assertEquals(List.of(), d.tick(++t), "and nothing is rolled");
        assertNull(d.snapshot().waitingGroupId());
    }

    /** A5 (2): skipped ticks do not pile up, and the same tick twice hands out nothing the second time. */
    @Test
    void skippedTicksDoNotPileUpTrickleSpawns() {
        WaveDirector d = director(1, 24, group("a", "knell", 1));
        d.fightStarted(0);
        assertEquals(1, d.tick(1000).size(), "ten intervals late: one spawn's worth");
        assertEquals(List.of(), d.tick(1000), "the same tick again: nothing");
        for (long t = 1001; t < 1100; t++) assertEquals(List.of(), d.tick(t), "tick " + t);
        assertEquals(1, d.tick(1100).size(), "the next multiple of the interval");
    }

    /** A5 (3): events after stop() are accepted, so the snapshot's counts stay true. */
    @Test
    void eventsAfterStopAreStillCounted() {
        WaveDirector d = director(1, 24, group("a", "knell", 4));
        d.wavesStart(0);
        List<WaveDirector.SpawnOrder> orders = d.tick(1);
        spawnAll(d, orders);
        d.stop();
        assertTrue(d.died(orders.get(0).token()));
        assertEquals(3, d.snapshot().countingAlive());
        assertEquals(3, d.snapshot().waveAlive());
    }

    /** A5 (4): the roll happens in tick(), never inside the death. */
    @Test
    void theRollHappensInTheTickNotInTheDeath() {
        WaveDirector d = director(1, 24, 40L, FODDER_12, group("solo", "knell", 4));
        d.wavesStart(0);
        List<WaveDirector.SpawnOrder> orders = d.tick(1);
        spawnAll(d, orders);
        for (int k = 0; k < 3; k++) d.died(orders.get(k).token());
        WaveDirector.Snapshot afterDeath = d.snapshot();
        assertNull(afterDeath.waitingGroupId(), "straight after the death: nothing rolled");
        assertEquals(-1L, afterDeath.waitingSinceTick());
        assertEquals(List.of(), d.tick(2));
        assertEquals("solo", d.snapshot().waitingGroupId(), "after the tick: rolled");
        assertEquals(2L, d.snapshot().waitingSinceTick());
    }

    /** A5 (5): a GROUP body counts as alive from its order, before spawned(), for the fraction and for the wave cap. */
    @Test
    void anUnplacedOrderCountsForTheFractionAndTheWaveCap() {
        WaveDirector d = director(1, 4, group("a", "knell", 4), group("b", "knell", 4));
        d.wavesStart(0);
        List<WaveDirector.SpawnOrder> orders = d.tick(1);
        assertEquals(4, orders.size());
        // Nothing is reported spawned.
        assertEquals(4, d.snapshot().countingAlive());
        assertEquals(4, d.snapshot().waveAlive());
        assertEquals(List.of(), d.tick(2), "4 unplaced of 4 is not 25% left");
        assertNull(d.snapshot().waitingGroupId());
        for (int k = 0; k < 3; k++) assertTrue(d.removed(orders.get(k).token()));
        assertEquals(List.of(), d.tick(3));
        assertTrue(d.snapshot().waitingOnCap(), "1 unplaced + 4 is over 4: the unplaced order fills the cap");
    }

    /** A5 (6): children of a trickle body and of an old group are wave bodies; one token, two events; token 0. */
    @Test
    void adoptionFromATrickleBodyAndFromAnOldGroupAndTheTokenEdges() {
        WaveDirector d = director(1, 24, new FodderSettings(100, 1, 12), group("solo", "knell", 4));
        d.fightStarted(0);
        d.wavesStart(0);
        List<WaveDirector.SpawnOrder> first = d.tick(1);
        spawnAll(d, first);
        List<WaveDirector.SpawnOrder> trickle = d.tick(100);
        assertEquals(WaveDirector.Kind.TRICKLE, trickle.get(0).kind());
        assertTrue(d.adopt(trickle.get(0).token()).isPresent());
        assertEquals(4 + 1, d.snapshot().waveAlive(), "a trickle body's child is a wave body");
        assertEquals(1, d.snapshot().fodderAlive(), "and not fodder");
        for (int k = 0; k < 3; k++) d.died(first.get(k).token());
        List<WaveDirector.SpawnOrder> second = d.tick(101);
        assertEquals(4, second.size());
        assertTrue(d.adopt(first.get(3).token()).isPresent(), "a child of the old group's leftover");
        assertEquals(1 + 1 + 4 + 1, d.snapshot().waveAlive());
        assertEquals(4, d.snapshot().countingAlive(), "the current group's count does not move");
        assertEquals(4, d.snapshot().countingSize());
        assertTrue(d.failed(second.get(0).token()));
        assertFalse(d.died(second.get(0).token()), "failed then died on one token: the second is refused");
        assertEquals(Optional.empty(), d.adopt(new WaveDirector.Token(0)), "token 0 was never issued");
    }

    // --- events -----------------------------------------------------------------------------------------------------

    @Test
    void eachEventActsOnceAndOnlyFromTheRightState() {
        WaveDirector d = director(1, 24, group("a", "phage", 2));
        d.wavesStart(0);
        List<WaveDirector.SpawnOrder> orders = d.tick(1);
        WaveDirector.Token a = orders.get(0).token();
        WaveDirector.Token b = orders.get(1).token();
        assertTrue(d.spawned(a));
        assertFalse(d.spawned(a), "spawned twice");
        assertFalse(d.failed(a), "a body that exists cannot fail to spawn");
        assertTrue(d.died(a));
        assertFalse(d.died(a), "died twice");
        assertFalse(d.removed(a), "removed after death");
        assertTrue(d.removed(b), "a body may go before it is reported spawned");
        assertFalse(d.died(new WaveDirector.Token(999)));
        assertEquals(0, d.snapshot().waveAlive());
        assertEquals(2, d.snapshot().countingSize(), "a gone body is not a failure");
    }

    // --- the trickle ------------------------------------------------------------------------------------------------

    @Test
    void theTrickleComesEveryIntervalUntilItsCapAndAGoneOneFreesItsPlace() {
        WaveDirector d = director(1, 24, new FodderSettings(100, 1, 8), group("a", "knell", 2));
        d.fightStarted(0);
        List<Long> dueTicks = new ArrayList<>();
        List<WaveDirector.SpawnOrder> all = new ArrayList<>();
        for (long t = 1; t <= 1000; t++) {
            List<WaveDirector.SpawnOrder> out = d.tick(t);
            for (WaveDirector.SpawnOrder o : out) {
                assertEquals(WaveDirector.Kind.TRICKLE, o.kind());
                assertNull(o.groupId());
                assertEquals(FODDER, o.mobId());
                dueTicks.add(t);
                assertTrue(d.spawned(o.token()));
            }
            all.addAll(out);
        }
        assertEquals(List.of(100L, 200L, 300L, 400L, 500L, 600L, 700L, 800L), dueTicks, "eight, then the cap");
        assertEquals(8, d.snapshot().fodderAlive());
        assertEquals(0, d.snapshot().waveAlive(), "the trickle's bodies are not wave bodies");
        d.died(all.get(0).token());
        for (long t = 1001; t < 1100; t++) assertEquals(List.of(), d.tick(t));
        List<WaveDirector.SpawnOrder> again = d.tick(1100);
        assertEquals(1, again.size());
        assertTrue(d.failed(again.get(0).token()));
        assertEquals(1, d.tick(1200).size(), "a failed one frees its place");
    }

    @Test
    void perSpawnIsClampedByTheFodderCap() {
        WaveDirector d = director(1, 24, new FodderSettings(10, 3, 5), group("a", "knell", 2));
        d.fightStarted(0);
        assertEquals(3, d.tick(10).size());
        assertEquals(2, d.tick(20).size());
        assertEquals(0, d.tick(30).size());
    }

    @Test
    void aFullFodderCapDoesNotHoldAGroupsCountingMembersAndAFullWaveCapDoesNotHoldTheTrickle() {
        WaveDirector d = director(1, 2, new FodderSettings(10, 8, 8), group("a", "knell", 2));
        d.fightStarted(0);
        List<WaveDirector.SpawnOrder> trickle = d.tick(10);
        assertEquals(8, trickle.size());
        spawnAll(d, trickle);
        d.wavesStart(10);
        List<WaveDirector.SpawnOrder> wave = d.tick(11);
        assertEquals(2, wave.size(), "a full fodder cap does not hold a group's counting members");
        spawnAll(d, wave);
        d.died(trickle.get(0).token());
        assertEquals(1, d.tick(20).size(), "a full wave cap does not hold the trickle");
        assertEquals(2, d.snapshot().waveAlive());
        assertEquals(8, d.snapshot().fodderAlive());
    }

    // --- stop -------------------------------------------------------------------------------------------------------

    @Test
    void afterStopNoOrderIsEverHandedOutAgain() {
        WaveDirector d = director(1, 24, new FodderSettings(1, 1, 50), group("a", "knell", 1));
        d.fightStarted(0);
        d.wavesStart(0);
        List<WaveDirector.SpawnOrder> before = d.tick(1);
        assertEquals(2, before.size(), "one group order and one trickle order");
        spawnAll(d, before);
        d.stop();
        assertTrue(d.snapshot().stopped());
        for (WaveDirector.SpawnOrder o : before) d.died(o.token());
        for (long t = 2; t < 500; t++) assertEquals(List.of(), d.tick(t));
        d.fightStarted(500);
        d.wavesStart(500);
        assertEquals(List.of(), d.tick(1000));
        assertEquals(Optional.empty(), d.adopt(before.get(0).token()));
    }

    // --- offsets and determinism ------------------------------------------------------------------------------------

    @Test
    void fiveThousandOffsetsAllLieInsideTheSpawnRadius() {
        WaveDirector d = director(5, 24, new FodderSettings(1, 50, 50), group("a", "knell", 1));
        d.fightStarted(0);
        int draws = 0;
        int outerHalf = 0;
        for (long t = 1; t <= 100; t++) {
            for (WaveDirector.SpawnOrder o : d.tick(t)) {
                double r = Math.hypot(o.dxBlocks(), o.dzBlocks());
                // 1e-9: hypot of r cos a, r sin a may round a last bit past r; no draw comes near it otherwise.
                assertTrue(r <= 40.0 + 1e-9, "offset " + r + " is outside 40");
                if (r > 20.0) outerHalf++;
                draws++;
                d.failed(o.token());
            }
        }
        assertEquals(5000, draws);
        // Uniform over the disc's AREA puts 3/4 of the draws beyond half the radius; a radius-uniform pick puts 1/2.
        assertTrue(outerHalf > 3600 && outerHalf < 3900, "beyond 20: " + outerHalf);
    }

    private static List<WaveDirector.SpawnOrder> script(long seed) {
        WaveDirector d = director(seed, 24, 40L, new FodderSettings(40, 2, 6),
                group("a", "phage", 4), group("b", "knell", 3, FODDER, 2), group("c", "skreel", 2));
        List<WaveDirector.SpawnOrder> all = new ArrayList<>();
        List<WaveDirector.Token> alive = new ArrayList<>();
        d.fightStarted(0);
        d.wavesStart(0);
        for (long t = 1; t <= 600; t++) {
            for (WaveDirector.SpawnOrder o : d.tick(t)) {
                all.add(o);
                d.spawned(o.token());
                alive.add(o.token());
            }
            if (t % 3 == 0 && !alive.isEmpty()) d.died(alive.remove(0));
        }
        return all;
    }

    @Test
    void theSameSeedHandsOutTheSameOrders() {
        List<WaveDirector.SpawnOrder> one = script(42);
        List<WaveDirector.SpawnOrder> two = script(42);
        assertTrue(one.size() > 30, "the script released several groups: " + one.size());
        assertEquals(one, two);
        assertNotEquals(one, script(43), "and the seed is what decides them");
    }
}
