package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

import static io.github.butterflysmp.rpg.core.summon.SummonCap.Verdict.NEW;
import static io.github.butterflysmp.rpg.core.summon.SummonCap.Verdict.REFUSED_FULL;
import static io.github.butterflysmp.rpg.core.summon.SummonCap.Verdict.REFUSED_UNKNOWN;
import static io.github.butterflysmp.rpg.core.summon.SummonCap.Verdict.REPLACE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SUMMON COPIES (Ben, 2026-12-20: <i>"I want players to be able to use duplicates of summons if they have multiple weapons
 * for it"</i>; his answers: <i>"Yes, it uses a slot"</i>, <i>"Only that whistle's wolf"</i>, <i>"Yes, stamp a hidden
 * ID"</i>). Each copy of a summon weapon carries its own item id; its summon is stored under (owner, weapon id, item id).
 *
 * <p>The cap's rows (the seat's C3) are run as CASTS against a real {@link SummonStore}: {@link #cast} asks
 * {@link SummonCap#decide} over {@link SummonStore#live}, and places the body the way the paper cast does, handing the
 * verdict's body to {@link SummonStore#place(SummonStore.Summon, Optional)}. So each row reads what the player is left
 * with, not only the verdict.
 */
class SummonCopiesTest {

    private static final UUID HIM = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

    private static final String WHISTLE = "bone_whistle";
    private static final String GOLEM = "mini_golem_seeds";
    private static final String BLAZE = "blaze_lantern";

    /** Three copies of a weapon, and a fourth and fifth, as their stamped ids. Each is longer than the trace's 8. */
    private static final String A = "aaaaaaaa-0000-4000-8000-000000000001";
    private static final String B = "bbbbbbbb-0000-4000-8000-000000000002";
    private static final String C = "cccccccc-0000-4000-8000-000000000003";
    private static final String D = "dddddddd-0000-4000-8000-000000000004";
    private static final String E = "eeeeeeee-0000-4000-8000-000000000005";

    private static OptionalInt max(int n) {
        return OptionalInt.of(n);
    }

    private static SummonStore.Summon summon(UUID owner, String weapon, String item, UUID body) {
        return new SummonStore.Summon(owner, weapon, body, weapon + "_summon", 100, 160.0, 23.0, 23.0, "kinetic")
                .withItem(item);
    }

    /** One cast's outcome: the verdict, and the body it made (null when refused). */
    private record Cast(SummonCap.Decision decision, UUID body, Optional<SummonStore.Summon> removed) {
        SummonCap.Verdict verdict() {
            return decision.verdict();
        }
    }

    /** A cast by HIM with this copy, at this max, as the paper cast runs it: decide, then (allowed) place. */
    private static Cast cast(SummonStore store, String weapon, String item, OptionalInt max) {
        SummonCap.Decision d = SummonCap.decide(weapon, item, store.live(HIM), max);
        if (!d.verdict().charges()) return new Cast(d, null, Optional.empty());
        UUID body = UUID.randomUUID();
        Optional<SummonStore.Summon> removed = store.place(summon(HIM, weapon, item, body), d.replaces());
        return new Cast(d, body, removed);
    }

    private static int count(SummonStore store) {
        return store.live(HIM).size();
    }

    // ------------------------------------------------------------------------------------------------ C3: the rows

    @Test
    void max1_oneWhistle_new_thenItReplacesItsOwn() {
        SummonStore store = new SummonStore();
        Cast first = cast(store, WHISTLE, A, max(1));
        assertEquals(NEW, first.verdict());
        assertEquals(Optional.empty(), first.decision().replaces());
        Cast again = cast(store, WHISTLE, A, max(1));
        assertEquals(REPLACE, again.verdict(), "its own lives: replaced, at the cap");
        assertEquals(Optional.of(first.body()), again.decision().replaces(), "the verdict names its own body");
        assertEquals(first.body(), again.removed().orElseThrow().body(), "and that body is the one handed back for removal");
        assertEquals(1, count(store));
        assertEquals(Optional.of(again.body()), store.bodyOf(HIM, WHISTLE, A));
    }

    @Test
    void max1_twoWhistles_theSecondReplacesTheFirstsWolf() {
        SummonStore store = new SummonStore();
        Cast a = cast(store, WHISTLE, A, max(1));
        Cast b = cast(store, WHISTLE, B, max(1));
        assertEquals(NEW, a.verdict());
        assertEquals(REPLACE, b.verdict(), "Ben: at a limit of 1, the second whistle replaces the first whistle's wolf");
        assertEquals(Optional.of(a.body()), b.decision().replaces(), "the verdict names the first whistle's wolf");
        assertEquals(a.body(), b.removed().orElseThrow().body(), "removed as a replace is");
        assertEquals(1, count(store));
        assertEquals(Optional.empty(), store.bodyOf(HIM, WHISTLE, A), "the first whistle owns nothing now");
        assertEquals(Optional.of(b.body()), store.bodyOf(HIM, WHISTLE, B));
    }

    @Test
    void max2_twoWhistles_twoWolves_andEachRecastReplacesOnlyItsOwn() {
        SummonStore store = new SummonStore();
        Cast a = cast(store, WHISTLE, A, max(2));
        Cast b = cast(store, WHISTLE, B, max(2));
        assertEquals(NEW, a.verdict());
        assertEquals(NEW, b.verdict(), "two whistles, two wolves: it uses a slot, and there is one");
        assertEquals(2, count(store));
        Cast a2 = cast(store, WHISTLE, A, max(2));
        assertEquals(REPLACE, a2.verdict());
        assertEquals(Optional.of(a.body()), a2.decision().replaces(), "A's recast replaces A's wolf");
        assertEquals(Optional.of(b.body()), store.bodyOf(HIM, WHISTLE, B), "B's wolf stands");
        Cast b2 = cast(store, WHISTLE, B, max(2));
        assertEquals(REPLACE, b2.verdict());
        assertEquals(Optional.of(b.body()), b2.decision().replaces(), "B's recast replaces B's wolf");
        assertEquals(Optional.of(a2.body()), store.bodyOf(HIM, WHISTLE, A), "A's new wolf stands");
        assertEquals(2, count(store));
    }

    @Test
    void max2_wolfAndGolem_aSecondWhistleReplacesTheFirstWhistlesWolf_theGolemStays() {
        SummonStore store = new SummonStore();
        Cast wolf = cast(store, WHISTLE, A, max(2));
        Cast golem = cast(store, GOLEM, C, max(2));
        assertEquals(NEW, wolf.verdict());
        assertEquals(NEW, golem.verdict());
        Cast b = cast(store, WHISTLE, B, max(2));
        assertEquals(REPLACE, b.verdict());
        assertEquals(Optional.of(wolf.body()), b.decision().replaces(), "the first whistle's wolf, never the golem");
        assertEquals(Optional.of(golem.body()), store.bodyOf(HIM, GOLEM, C), "the golem stays");
        assertEquals(2, count(store));
    }

    @Test
    void max2_golemAndBlaze_aWhistleIsRefused() {
        SummonStore store = new SummonStore();
        Cast golem = cast(store, GOLEM, C, max(2));
        Cast blaze = cast(store, BLAZE, D, max(2));
        Cast whistle = cast(store, WHISTLE, A, max(2));
        assertEquals(REFUSED_FULL, whistle.verdict(), "full, and no summon of the whistle's kind lives to replace");
        assertEquals(Optional.empty(), whistle.decision().replaces());
        assertEquals(Optional.of(golem.body()), store.bodyOf(HIM, GOLEM, C));
        assertEquals(Optional.of(blaze.body()), store.bodyOf(HIM, BLAZE, D));
        assertEquals(2, count(store));
    }

    @Test
    void max3_threeWhistles_thenAFourthAndFifthCopyReplaceTheOldestFirst() {
        SummonStore store = new SummonStore();
        Cast a = cast(store, WHISTLE, A, max(3));
        Cast b = cast(store, WHISTLE, B, max(3));
        Cast c = cast(store, WHISTLE, C, max(3));
        assertEquals(List.of(NEW, NEW, NEW), List.of(a.verdict(), b.verdict(), c.verdict()));
        assertEquals(3, count(store));
        Cast d = cast(store, WHISTLE, D, max(3));
        assertEquals(REPLACE, d.verdict());
        assertEquals(Optional.of(a.body()), d.decision().replaces(), "the OLDEST of that weapon's summons");
        Cast e = cast(store, WHISTLE, E, max(3));
        assertEquals(Optional.of(b.body()), e.decision().replaces(), "then the next oldest");
        assertEquals(3, count(store));
        assertEquals(Optional.of(c.body()), store.bodyOf(HIM, WHISTLE, C), "the newest of the first three stands");
    }

    /** A recast REPLACE moves its summon to the newest place, so "oldest" is the order they were cast in, last cast last. */
    @Test
    void aRecastMakesItsSummonTheNewest() {
        SummonStore store = new SummonStore();
        Cast a = cast(store, WHISTLE, A, max(2));
        Cast b = cast(store, WHISTLE, B, max(2));
        Cast a2 = cast(store, WHISTLE, A, max(2));   // A recast: now B is the oldest
        Cast c = cast(store, WHISTLE, C, max(2));
        assertEquals(Optional.of(b.body()), c.decision().replaces());
        assertEquals(Optional.of(a2.body()), store.bodyOf(HIM, WHISTLE, A));
        assertFalse(store.owns(a.body()));
    }

    @Test
    void theSetSummonNeverCounts_andIsNeverReplaced() {
        SummonStore store = new SummonStore();
        UUID eye = UUID.randomUUID();
        store.place(summon(HIM, SetSummon.key("voidren"), "", eye));
        Cast a = cast(store, WHISTLE, A, max(1));
        assertEquals(NEW, a.verdict(), "the set's Eye takes no slot");
        Cast b = cast(store, WHISTLE, B, max(1));
        assertEquals(Optional.of(a.body()), b.decision().replaces(), "the first whistle's wolf, never the Eye");
        Cast golem = cast(store, GOLEM, C, max(1));
        assertEquals(REFUSED_FULL, golem.verdict(), "full: the Eye is never the body a cast replaces");
        assertTrue(store.owns(eye));
        assertEquals(Optional.of(eye), store.bodyOf(HIM, SetSummon.key("voidren")), "the set's key, exactly as today");
    }

    @Test
    void anUnknownMax_refusesUnknown() {
        SummonStore store = new SummonStore();
        assertEquals(REFUSED_UNKNOWN, cast(store, WHISTLE, A, OptionalInt.empty()).verdict());
        cast(store, WHISTLE, A, max(1));
        assertEquals(REFUSED_UNKNOWN, cast(store, WHISTLE, A, OptionalInt.empty()).verdict(), "even with its own alive");
    }

    /**
     * CC'S CALL, kept from today: a max LOWERED below what lives (the Copper set taken off with two summons out) refuses
     * even a replace, as {@code SummonCap} did before (others + 1 > max). A replace never leaves him over his max.
     */
    @Test
    void aMaxLoweredBelowWhatLives_refusesEvenAReplace_asToday() {
        SummonStore store = new SummonStore();
        cast(store, WHISTLE, A, max(2));
        cast(store, WHISTLE, B, max(2));
        assertEquals(REFUSED_FULL, cast(store, WHISTLE, A, max(1)).verdict(), "its own recast");
        assertEquals(REFUSED_FULL, cast(store, WHISTLE, C, max(1)).verdict(), "another copy");
        assertEquals(2, count(store));
    }

    /** An item never yet stamped owns no summon: its cast never REPLACES "its own". */
    @Test
    void anUnstampedItem_ownsNoSummon() {
        SummonStore store = new SummonStore();
        Cast a = cast(store, WHISTLE, A, max(2));
        SummonCap.Decision d = SummonCap.decide(WHISTLE, "", store.live(HIM), max(2));
        assertEquals(NEW, d.verdict(), "room for one more: a new wolf, A's stands");
        assertEquals(REPLACE, SummonCap.decide(WHISTLE, "", store.live(HIM), max(1)).verdict());
        assertEquals(Optional.of(a.body()), SummonCap.decide(WHISTLE, "", store.live(HIM), max(1)).replaces(),
                "full: the oldest whistle's wolf, as any other copy");
        assertEquals(Optional.empty(), store.bodyOf(HIM, WHISTLE, ""), "no body answers an empty id");
    }

    /** The by-weapon-id form the older tests and gates read: one copy of each weapon, the same verdicts as before. */
    @Test
    void theByWeaponIdForm_isEveryWeaponAsOneCopy() {
        assertEquals(REPLACE, SummonCap.decide(WHISTLE, Set.of(WHISTLE), max(1)));
        assertEquals(REFUSED_FULL, SummonCap.decide(WHISTLE, Set.of(GOLEM), max(1)));
        assertEquals(NEW, SummonCap.decide(WHISTLE, Set.of(GOLEM), max(2)));
    }

    // ------------------------------------------------------------------------------------------------ C2: the store

    @Test
    void twoCopiesHoldTwoSummonsSideBySide() {
        SummonStore store = new SummonStore();
        UUID wa = UUID.randomUUID();
        UUID wb = UUID.randomUUID();
        assertEquals(Optional.empty(), store.place(summon(HIM, WHISTLE, A, wa)));
        assertEquals(Optional.empty(), store.place(summon(HIM, WHISTLE, B, wb)), "B's place replaces nothing of A's");
        assertEquals(Set.of(WHISTLE), store.liveWeapons(HIM), "the weapon ids: one kind");
        assertEquals(2, store.live(HIM).size());
        assertEquals(Optional.of(wa), store.bodyOf(HIM, WHISTLE, A));
        assertEquals(Optional.of(wb), store.bodyOf(HIM, WHISTLE, B));
        assertEquals(Optional.of(wb), store.bodyOf(HIM, WHISTLE), "the weapon-id form: the most recently placed");
        UUID wa2 = UUID.randomUUID();
        assertEquals(wa, store.place(summon(HIM, WHISTLE, A, wa2)).orElseThrow().body(), "A's recast replaces A's");
        assertEquals(Optional.of(wa2), store.bodyOf(HIM, WHISTLE), "and is now the most recently placed");
        store.remove(wa2);
        assertEquals(Optional.of(wb), store.bodyOf(HIM, WHISTLE), "B's stands when A's goes");
        assertEquals(Optional.empty(), store.bodyOf(HIM, WHISTLE, A));
    }

    @Test
    void anEvictNamesOnlyHisOwnBody() {
        SummonStore store = new SummonStore();
        UUID his = UUID.randomUUID();
        UUID theirs = UUID.randomUUID();
        store.place(summon(HIM, WHISTLE, A, his));
        store.place(summon(OTHER, WHISTLE, C, theirs));
        assertEquals(Optional.empty(), store.place(summon(HIM, WHISTLE, B, UUID.randomUUID()), Optional.of(theirs)),
                "another player's body is never evicted by his cast");
        assertTrue(store.owns(theirs));
        assertEquals(his, store.place(summon(HIM, WHISTLE, D, UUID.randomUUID()), Optional.of(his)).orElseThrow().body());
        assertFalse(store.owns(his));
        assertEquals(Optional.empty(), store.bodyOf(HIM, WHISTLE, A), "the evicted copy owns nothing");
        assertEquals(2, store.live(HIM).size());
    }

    @Test
    void removeAllOf_takesEveryCopy() {
        SummonStore store = new SummonStore();
        store.place(summon(HIM, WHISTLE, A, UUID.randomUUID()));
        store.place(summon(HIM, WHISTLE, B, UUID.randomUUID()));
        assertEquals(2, store.removeAllOf(HIM).size());
        assertEquals(List.of(), store.live(HIM));
    }

    @Test
    void aSummonsItemIdIsNeverNull() {
        assertEquals("", new SummonStore.Summon(HIM, WHISTLE, UUID.randomUUID(), "w", 100, 1, 1, 1, "kinetic").itemId(),
                "the older constructors: no item (a set summon's)");
        try {
            summon(HIM, WHISTLE, null, UUID.randomUUID());
            throw new AssertionError("a null item id was accepted");
        } catch (IllegalArgumentException expected) {
            // the record refuses it
        }
    }

    // ------------------------------------------------------------------------------------------------ C4: the dismiss

    @Test
    void onlyTheCopyThatMadeItDismissesIt() {
        UUID body = UUID.randomUUID();
        Optional<SummonStore.Summon> wolfA = Optional.of(summon(HIM, WHISTLE, A, body));
        assertTrue(SummonDismiss.dismisses(wolfA, HIM, Optional.of(WHISTLE), Optional.of(A)));
        assertFalse(SummonDismiss.dismisses(wolfA, HIM, Optional.of(WHISTLE), Optional.of(B)), "another copy of the weapon");
        assertFalse(SummonDismiss.dismisses(wolfA, HIM, Optional.of(WHISTLE), Optional.empty()), "a copy never stamped");
        assertFalse(SummonDismiss.dismisses(wolfA, OTHER, Optional.of(WHISTLE), Optional.of(A)), "his copy, another's hand");
        assertFalse(SummonDismiss.dismisses(wolfA, HIM, Optional.of(BLAZE), Optional.of(A)), "the id under another weapon");
        Optional<SummonStore.Summon> eye = Optional.of(summon(HIM, SetSummon.key("voidren"), "", body));
        assertFalse(SummonDismiss.dismisses(eye, HIM, Optional.of(SetSummon.key("voidren")), Optional.of("")),
                "a summon with no item id is never dismissed by an item");
    }

    // ------------------------------------------------------------------------------------------------ C5: the traces

    @Test
    void everySummonLineEndsWithItsItem_andNoOlderTokenMoves() {
        UUID body = UUID.fromString("00000000-0000-0000-0000-0000000000c3");
        SummonStore.Summon plain = summon(HIM, WHISTLE, "", body);
        SummonStore.Summon copy = summon(HIM, WHISTLE, A, body);
        Vec3 at = new Vec3(1, 2, 3);
        assertEquals(SummonTrace.spawn(plain, at).replace(" item=-", " item=aaaaaaaa"), SummonTrace.spawn(copy, at));
        assertTrue(SummonTrace.spawn(copy, at).endsWith(" item=aaaaaaaa"), SummonTrace.spawn(copy, at));
        assertTrue(SummonTrace.spawn(plain, at).endsWith(" item=-"), "no item: a set summon's");
        assertTrue(SummonTrace.removed(copy, at, SummonRemoval.REPLACE).endsWith(" cause=replace item=aaaaaaaa"));
        assertTrue(SummonTrace.removed(copy, null, SummonRemoval.DISMISS).endsWith(" cause=dismiss item=aaaaaaaa"));
        assertEquals("item=-", SummonTrace.itemToken(""));
        assertEquals("item=abc", SummonTrace.itemToken("abc"), "an id shorter than 8 is printed whole");
        assertEquals("item=aaaaaaaa", SummonTrace.itemToken(A));
    }
}
