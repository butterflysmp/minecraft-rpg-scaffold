package io.github.butterflysmp.rpg.core.waypoint;

import io.github.butterflysmp.rpg.core.party.Allegiance;
import io.github.butterflysmp.rpg.core.party.PartyBook;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Event;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Kind;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Place;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Reserve;
import io.github.butterflysmp.rpg.core.waypoint.WaypointBook.Waypoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WAYPOINT BOOK (the seat's W1, 2026-12-03, and its ruling (b) on the Rift). Pure: the clock is a tick counter this
 * test moves, and who is allied with whom is a real {@link PartyBook} behind the real {@link Allegiance#of}, so "allied
 * AT THE MOMENT OF USE" is read through the same port the server binds.
 */
class WaypointBookTest {

    private long now;
    private final List<WaypointBook.Change> changes = new ArrayList<>();
    private WaypointBook book;
    private PartyBook parties;
    private Allegiance allied;

    private static final UUID A = new UUID(0, 1), B = new UUID(0, 2), C = new UUID(0, 3), D = new UUID(0, 4);
    private static final Place HERE = new Place("world", 10.5, 64.0, -3.5);
    private static final Place THERE = new Place("world_nether", 1.0, 70.0, 2.0);

    @BeforeEach
    void setUp() {
        now = 1000;
        book = new WaypointBook(() -> now, changes::add);
        parties = new PartyBook(() -> now, n -> 0, c -> { });
        allied = Allegiance.of(parties, id -> Optional.empty());
    }

    private void party(UUID leader, UUID... members) {
        parties.create(leader);
        for (UUID m : members) {
            parties.invite(leader, m);
            parties.join(m, leader);
        }
    }

    private List<Event> events() {
        return changes.stream().map(WaypointBook.Change::event).toList();
    }

    /** His bed's channel id ({@link ChannelBook#BED}) is never a waypoint's: every id issued is 1 or more, and new. */
    @Test
    void everyIdIssuedIsPositiveAndNeverTheBeds() {
        List<Long> ids = new ArrayList<>();
        ids.add(book.openRift(A, true).orElseThrow().id());
        for (int i = 0; i < 50; i++) ids.add(book.placePylon(i % 2 == 0 ? A : B, HERE).now().id());
        book.removeRift();
        ids.add(book.openRift(C, false).orElseThrow().id());
        assertEquals(1L, ids.getFirst(), "the first id is 1");
        for (int i = 1; i < ids.size(); i++) assertTrue(ids.get(i) > ids.get(i - 1), "each id is new and larger");
        assertFalse(ids.contains(ChannelBook.BED));
        assertTrue(book.find(ChannelBook.BED).isEmpty());
    }

    // ---- W1: the pylon, one per player, Ben's numbers

    @Test
    void benNumbers() {
        assertEquals(24000, WaypointBook.LIFE_TICKS, "Ben: \"20 Minutes\"");
        assertEquals(6, WaypointBook.USES, "Ben: \"uses 6 max\"; the Rift's \"At most 6 per fight\"");
        assertEquals(6000, WaypointBook.WARN_FIRST_TICKS, "the old game's \"expires in 5 minutes\"");
        assertEquals(1200, WaypointBook.WARN_LAST_TICKS, "the old game's \"expires in 1 minute\"");
    }

    @Test
    void aPylonIsHisWithSixUsesAndTwentyMinutes() {
        WaypointBook.Placed placed = book.placePylon(A, HERE);
        Waypoint w = placed.now();
        assertEquals(Kind.PYLON, w.kind());
        assertEquals(A, w.owner());
        assertEquals(Optional.of(HERE), w.place());
        assertEquals(6, w.usesLeft());
        assertEquals(1000 + 24000, w.closesAt());
        assertEquals(Optional.empty(), placed.replaced());
        assertEquals(List.of(Event.PLACED), events());
    }

    @Test
    void placingAgainReplacesHisOneAndOnlyHis() {
        Waypoint first = book.placePylon(A, HERE).now();
        book.placePylon(B, HERE);
        now += 5;
        WaypointBook.Placed again = book.placePylon(A, THERE);
        assertEquals(Optional.of(first.id()), again.replaced().map(Waypoint::id));
        assertEquals(2, book.all().size(), "one per player: his new one and B's");
        assertEquals(Optional.of(THERE), book.pylonOf(A).flatMap(Waypoint::place));
        assertTrue(book.pylonOf(B).isPresent(), "B's is untouched");
        assertEquals(1005 + 24000, book.pylonOf(A).orElseThrow().closesAt(), "a fresh clock, from the new placing");
        assertEquals(List.of(Event.PLACED, Event.PLACED, Event.GONE_REPLACED, Event.PLACED), events());
    }

    @Test
    void removeTakesHisPylonAndSaysNoWhenHeHasNone() {
        assertFalse(book.removePylon(A));
        book.placePylon(A, HERE);
        assertTrue(book.removePylon(A));
        assertTrue(book.all().isEmpty());
        assertEquals(Event.GONE_REMOVED, changes.getLast().event());
    }

    // ---- W1: who may use one, asked at the moment of use

    @Test
    void aSoloPlayerUsesHisOwnAndNobodyElses() {
        book.placePylon(A, HERE);
        assertEquals(1, book.usableBy(A, allied).size(), "a player in no party uses his own");
        assertTrue(book.usableBy(B, allied).isEmpty(), "an outsider sees nothing");
    }

    @Test
    void anAllyAtTheMomentOfUseMayUseItAndLeavingRemovesNothing() {
        book.placePylon(A, HERE);
        long id = book.pylonOf(A).orElseThrow().id();
        assertFalse(WaypointBook.mayUse(book.find(id).orElseThrow(), B, allied), "before the party: an outsider");
        party(A, B);
        assertTrue(WaypointBook.mayUse(book.find(id).orElseThrow(), B, allied), "in A's party: allowed");
        assertInstanceOf(Reserve.Held.class, book.reserve(id, B, allied));
        parties.leave(B);
        assertFalse(WaypointBook.mayUse(book.find(id).orElseThrow(), B, allied), "left: refused");
        assertTrue(book.find(id).isPresent(), "nothing is stored against a party: the pylon stays");
        assertEquals(Reserve.NOT_ALLOWED, book.reserve(id, B, allied));
    }

    @Test
    void anOutsiderIsRefusedEvenWithUsesLeft() {
        book.placePylon(A, HERE);
        long id = book.pylonOf(A).orElseThrow().id();
        assertEquals(Reserve.NOT_ALLOWED, book.reserve(id, C, allied));
        assertEquals(6, book.find(id).orElseThrow().usesLeft());
    }

    @Test
    void theListIsRiftsFirstThenPylonsEachHeMayUse() {
        party(A, B);
        book.placePylon(B, THERE);
        book.placePylon(A, HERE);
        book.placePylon(C, HERE);                      // an outsider's: not listed
        book.openRift(A, true);
        List<Waypoint> listed = book.usableBy(B, allied);
        assertEquals(List.of(Kind.RIFT, Kind.PYLON, Kind.PYLON), listed.stream().map(Waypoint::kind).toList());
        assertEquals(List.of(A, B, A), listed.stream().map(Waypoint::owner).toList(),
                "the Rift, then the pylons in the order placed");
    }

    // ---- W3's end order: allowed, then the use, held until he is sent

    @Test
    void aConfirmedUseIsSpentAndTheLastOneTakesThePylon() {
        book.placePylon(A, HERE);
        long id = book.pylonOf(A).orElseThrow().id();
        book.setUses(id, 1);
        Reserve.Held held = (Reserve.Held) book.reserve(id, A, allied);
        assertEquals(1, book.find(id).orElseThrow().usesLeft(), "held, not yet spent");
        book.confirm(held);
        assertTrue(book.find(id).isEmpty(), "no uses left: gone");
        assertEquals(Event.GONE_USED_UP, changes.getLast().event());
    }

    @Test
    void aReleasedUseIsNotSpent() {
        book.placePylon(A, HERE);
        long id = book.pylonOf(A).orElseThrow().id();
        Reserve.Held held = (Reserve.Held) book.reserve(id, A, allied);
        book.release(held);
        assertEquals(6, book.find(id).orElseThrow().usesLeft());
        assertEquals(6, book.find(id).orElseThrow().available());
        assertFalse(events().contains(Event.SPENT));
    }

    @Test
    void twoTravellersAndOneUseLeft_theSecondIsRefusedAndKeepsNothing() {
        party(A, B);
        book.placePylon(A, HERE);
        long id = book.pylonOf(A).orElseThrow().id();
        book.setUses(id, 1);
        Reserve first = book.reserve(id, A, allied);
        Reserve second = book.reserve(id, B, allied);
        assertInstanceOf(Reserve.Held.class, first);
        assertEquals(Reserve.NO_USES, second, "the last use went to the other traveller this tick");
        book.confirm((Reserve.Held) first);
        assertEquals(Reserve.GONE, book.reserve(id, B, allied));
    }

    @Test
    void aUseHeldThenReleasedComesBackForTheNextTraveller() {
        party(A, B);
        book.placePylon(A, HERE);
        long id = book.pylonOf(A).orElseThrow().id();
        book.setUses(id, 1);
        Reserve.Held first = (Reserve.Held) book.reserve(id, A, allied);
        book.release(first);
        assertInstanceOf(Reserve.Held.class, book.reserve(id, B, allied));
    }

    @Test
    void confirmingAfterTheWaypointWentSpendsNothing() {
        book.placePylon(A, HERE);
        long id = book.pylonOf(A).orElseThrow().id();
        Reserve.Held held = (Reserve.Held) book.reserve(id, A, allied);
        book.removePylon(A);
        int before = changes.size();
        book.confirm(held);
        assertEquals(before, changes.size(), "nothing to spend on a gone waypoint");
    }

    // ---- the clock: closing and the two notices

    @Test
    void itClosesAtItsClosingTickAndNotBefore() {
        book.placePylon(A, HERE);
        now = 1000 + 24000 - 1;
        book.tick();
        assertTrue(book.pylonOf(A).isPresent());
        now++;
        book.tick();
        assertTrue(book.pylonOf(A).isEmpty());
        assertEquals(Event.GONE_EXPIRED, changes.getLast().event());
    }

    @Test
    void theTwoNoticesFallAtFiveMinutesAndOneMinuteLeftOnce() {
        book.placePylon(A, HERE);
        for (now = 1001; now <= 1000 + 24000; now++) book.tick();
        assertEquals(List.of(Event.PLACED, Event.WARN_FIRST, Event.WARN_LAST, Event.GONE_EXPIRED), events());
    }

    @Test
    void stagedTicksLeftMovesTheClosingTick() {
        book.placePylon(A, HERE);
        long id = book.pylonOf(A).orElseThrow().id();
        now = 2000;
        book.setTicksLeft(id, 40);
        assertEquals(2040, book.find(id).orElseThrow().closesAt());
        for (now = 2001; now < 2040; now++) book.tick();
        assertTrue(book.find(id).isPresent());
        book.tick();
        assertTrue(book.find(id).isEmpty(), "gone on tick 2040 exactly");
        assertEquals(List.of(Event.PLACED, Event.STAGED, Event.GONE_EXPIRED), events(),
                "staged to 40 left: neither notice, they fall only on their own tick");
    }

    // ---- THE FIXED FACING (Ben, 2026-12-03: "it rotates with the player, that's not how ravenguards works")

    @Test
    void aPlacesYawIsKeptWithItAndAPlaceWithoutOneFacesSouth() {
        assertEquals(0f, new Place("world", 1, 2, 3).yaw(), "a place given no yaw faces 0 (south)");
        Place facing = new Place("world", 1, 2, 3, -37.25f);
        assertEquals(-37.25f, facing.yaw(), "exact, not snapped to a compass point");
    }

    @Test
    void thePylonsYawIsTheOneItWasPlacedWith_throughEveryChange() {
        Place at = new Place("world", 10.5, 64, -3.5, 123.5f);
        book.placePylon(A, at);
        long id = book.pylonOf(A).orElseThrow().id();
        book.setUses(id, 3);
        book.setTicksLeft(id, 500);
        Reserve.Held held = (Reserve.Held) book.reserve(id, A, allied);
        book.confirm(held);
        assertEquals(123.5f, book.find(id).orElseThrow().place().orElseThrow().yaw(),
                "set once at the placing; staging and spending never touch it");
        book.placePylon(A, new Place("world", 0, 64, 0, -90f));
        assertEquals(-90f, book.pylonOf(A).orElseThrow().place().orElseThrow().yaw(), "a new placing, a new yaw");
    }

    @Test
    void theRiftsYawIsTheArrivalsAndIsBoundOnce() {
        book.openRift(A, false);
        book.riftStarted(new UUID(9, 9), new Place("rpgfight:f", 0.5, 65, 0.5, 0f));
        book.riftStarted(new UUID(8, 8), new Place("rpgfight:g", 0.5, 65, 0.5, 90f));
        assertEquals(0f, book.rift().orElseThrow().place().orElseThrow().yaw());
    }

    @Test
    void stagingUsesToZeroTakesIt() {
        book.placePylon(A, HERE);
        long id = book.pylonOf(A).orElseThrow().id();
        book.setUses(id, 0);
        assertTrue(book.find(id).isEmpty());
        assertEquals(Event.GONE_USED_UP, changes.getLast().event());
    }

    // ---- the Rift (the seat's ruling (b))

    @Test
    void theRiftOpensWithNoInstanceAndNoPlace() {
        Waypoint r = book.openRift(A, false).orElseThrow();
        assertEquals(Kind.RIFT, r.kind());
        assertEquals(A, r.owner());
        assertEquals(Optional.empty(), r.place());
        assertEquals(Optional.empty(), r.instance());
        assertFalse(r.withDragon());
        assertEquals(6, r.usesLeft());
        assertEquals(1000 + 24000, r.closesAt(), "from the OPENING (the seat's ruling; OPEN FOR BEN)");
    }

    @Test
    void oneRiftAtATime() {
        assertTrue(book.openRift(A, true).isPresent());
        assertTrue(book.openRift(B, true).isEmpty());
        assertTrue(book.removeRift());
        assertFalse(book.removeRift());
        assertTrue(book.openRift(B, true).isPresent());
    }

    @Test
    void theFirstArrivalBindsTheInstanceAndItsPlaceOnce() {
        book.openRift(A, true);
        UUID fight = new UUID(9, 9);
        Place in = new Place("rpgfight:fight_1", 0.5, 65.0, 0.5);
        assertTrue(book.riftStarted(fight, in));
        Waypoint r = book.rift().orElseThrow();
        assertEquals(Optional.of(fight), r.instance());
        assertEquals(Optional.of(in), r.place());
        assertFalse(book.riftStarted(new UUID(8, 8), in), "bound once");
        assertEquals(Optional.of(fight), book.rift().orElseThrow().instance());
    }

    /**
     * R7 (the seat's Eye brief, 2026-12-21; Ben: "20 minutes until the first person enters then it becomes 2 minutes"):
     * a Rift closes 20 minutes after its opening while nobody has arrived, and at its FIRST arrival its closing tick
     * becomes that tick + 2 minutes. Every Rift's rule, the dev command's too.
     */
    @Test
    void theRiftsWindowBecomesTwoMinutesAtItsFirstArrival() {
        assertEquals(2400, WaypointBook.RIFT_AFTER_START_TICKS, "Ben: \"then it becomes 2 minutes\"");
        book.openRift(A, true);
        assertEquals(1000 + 24000, book.rift().orElseThrow().closesAt(), "20 minutes while nobody has arrived");
        now = 7000;
        book.riftStarted(new UUID(9, 9), HERE);
        assertEquals(7000 + 2400, book.rift().orElseThrow().closesAt(), "the arrival's tick + 2 minutes");
        now = 9000;
        assertFalse(book.riftStarted(new UUID(8, 8), HERE));
        assertEquals(7000 + 2400, book.rift().orElseThrow().closesAt(), "a later arrival does not move it again");
    }

    /** R7: the window is the arrival's tick + 2 minutes even when less than that was left (the brief's words). */
    @Test
    void aLateFirstArrivalStillGetsTwoMinutes() {
        book.openRift(A, true);
        now = 1000 + 24000 - 100;
        book.riftStarted(new UUID(9, 9), HERE);
        assertEquals(now + 2400, book.rift().orElseThrow().closesAt());
    }

    /**
     * R7: WHAT A RIFT'S BOOK SAYS AFTER ITS FIRST ARRIVAL. Its 5-minute warning is already past and is never sent late;
     * its 1-minute warning falls on its tick; then it expires. (The service tells players the warnings of a PYLON only,
     * so a Rift's two are trace lines; its expiry is told to its owner's allies.)
     */
    @Test
    void afterTheFirstArrivalOnlyTheOneMinuteWarningThenTheExpiry() {
        book.openRift(A, true);
        now = 2000;
        book.riftStarted(new UUID(9, 9), HERE);
        changes.clear();
        for (now = 2001; now <= 2000 + 2400; now++) book.tick();
        assertEquals(List.of(Event.WARN_LAST, Event.GONE_EXPIRED), events());
        assertTrue(book.rift().isEmpty());
    }

    /**
     * Amendment 2's P2-6 (pins what {@code riftStarted}'s comment says; no behaviour changed): a first arrival with under a
     * minute left moves the closing tick LATER, so the 1-minute warning, already fired, fires a SECOND time. The 5-minute
     * one was fired once, at its tick, before the arrival.
     */
    @Test
    void aFirstArrivalWithUnderAMinuteLeftFiresTheOneMinuteWarningASecondTime() {
        Waypoint w = book.openRift(A, true).orElseThrow();
        for (now = 1001; now < w.closesAt() - 600; now++) book.tick();   // to 30 seconds left
        book.riftStarted(new UUID(9, 9), HERE);
        for (; now <= w.closesAt() - 600 + 2400; now++) book.tick();
        assertEquals(List.of(Event.WARN_FIRST, Event.WARN_LAST, Event.WARN_LAST, Event.GONE_EXPIRED),
                events().stream().filter(e -> e != Event.RIFT_OPENED && e != Event.RIFT_STARTED).toList());
    }

    /** R7: pylons are unchanged: 20 minutes from the placing, both warnings. */
    @Test
    void aPylonsWindowIsUnchanged() {
        book.placePylon(A, HERE);
        changes.clear();
        for (now = 1001; now <= 1000 + 24000; now++) book.tick();
        assertEquals(List.of(Event.WARN_FIRST, Event.WARN_LAST, Event.GONE_EXPIRED), events());
    }

    @Test
    void theInstanceEndingTakesTheRiftAndNoOtherInstanceDoes() {
        book.openRift(A, true);
        UUID fight = new UUID(9, 9);
        book.riftStarted(fight, HERE);
        book.instanceEnded(new UUID(1, 1));
        assertTrue(book.rift().isPresent(), "another fight's end is not this Rift's");
        book.instanceEnded(fight);
        assertTrue(book.rift().isEmpty());
        assertEquals(Event.GONE_INSTANCE_ENDED, changes.getLast().event());
    }

    @Test
    void beforeAnyArrivalNoInstanceEndCanTakeTheRift() {
        book.openRift(A, true);
        book.instanceEnded(new UUID(9, 9));
        assertTrue(book.rift().isPresent());
    }

    @Test
    void theRiftAbidesByThePylonRules() {
        party(A, B);
        book.openRift(A, true);
        long id = book.rift().orElseThrow().id();
        assertEquals(Reserve.NOT_ALLOWED, book.reserve(id, C, allied), "an outsider");
        Reserve.Held b = (Reserve.Held) book.reserve(id, B, allied);
        book.confirm(b);
        assertEquals(5, book.rift().orElseThrow().usesLeft(), "a second party member used it");
        book.setUses(id, 1);
        Reserve.Held last = (Reserve.Held) book.reserve(id, A, allied);
        assertEquals(Reserve.NO_USES, book.reserve(id, B, allied));
        book.confirm(last);
        assertTrue(book.rift().isEmpty());
        assertTrue(book.openRift(D, false).isPresent(), "used up: a new one may open");
    }

    @Test
    void aPylonIsNeverTakenByAnInstanceEnd() {
        book.placePylon(A, HERE);
        book.instanceEnded(new UUID(0, 0));
        assertTrue(book.pylonOf(A).isPresent());
    }
}
