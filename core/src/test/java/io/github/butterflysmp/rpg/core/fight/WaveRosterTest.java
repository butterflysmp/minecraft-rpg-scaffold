package io.github.butterflysmp.rpg.core.fight;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F10 PART 3 (the seat's brief W3, 2026-12-18): the fight's roster of the bodies its waves own. Spawned, died,
 * removed, adopted, mounts; "remove all" returns every uuid, mounts included, and leaves it empty.
 */
class WaveRosterTest {

    private static UUID id(int n) {
        return new UUID(0L, n);
    }

    private static WaveDirector.Token token(long n) {
        return new WaveDirector.Token(n);
    }

    @Test
    void aSpawnedBodyIsFoundByItsUuidAndForgottenWhenItDies() {
        WaveRoster r = new WaveRoster();
        r.owned(id(1), token(7), "knell", "bells");
        WaveRoster.Entry e = r.entry(id(1)).orElseThrow();
        assertEquals(token(7), e.token());
        assertEquals("knell", e.mobId());
        assertEquals("bells", e.groupId());
        assertFalse(e.mount());
        assertEquals(Optional.of(e), r.gone(id(1)), "its death hands back its entry, token and all");
        assertTrue(r.entry(id(1)).isEmpty(), "and it is forgotten");
        assertTrue(r.gone(id(1)).isEmpty(), "a second death of it finds nothing");
        assertEquals(0, r.size());
    }

    @Test
    void aMountIsOwnedWithNoTokenAndCountsAsAMountOnly() {
        WaveRoster r = new WaveRoster();
        r.owned(id(1), token(1), "skreel", "riders");
        r.mount(id(2), "withered_mount");
        assertTrue(r.entry(id(2)).orElseThrow().mount(), "the mount has no token");
        assertEquals(null, r.entry(id(2)).orElseThrow().token());
        assertEquals(2, r.size());
        assertEquals(1, r.mounts());
        assertEquals(1, r.tokened());
        assertTrue(r.gone(id(2)).orElseThrow().mount(), "its death forgets it and says it was a mount");
        assertEquals(0, r.mounts());
    }

    @Test
    void anAdoptedChildIsATokenedBodyWithNoGroup() {
        WaveRoster r = new WaveRoster();
        r.owned(id(3), token(9), "phage", null);
        assertEquals(1, r.tokened());
        assertEquals(null, r.entry(id(3)).orElseThrow().groupId());
    }

    @Test
    void aTokenedBodyWithoutItsTokenIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new WaveRoster().owned(id(1), null, "knell", "bells"));
    }

    @Test
    void removeAllReturnsEveryUuidInTheOrderOwnedAndLeavesItEmpty() {
        WaveRoster r = new WaveRoster();
        r.owned(id(1), token(1), "skreel", "riders");
        r.mount(id(2), "withered_mount");
        r.owned(id(3), token(2), "enderman", null);
        r.owned(id(4), token(3), "phage", null);
        r.gone(id(3));
        assertEquals(List.of(id(1), id(2), id(4)), r.removeAll());
        assertEquals(0, r.size());
        assertTrue(r.entries().isEmpty());
        assertEquals(List.of(), r.removeAll(), "a second end removes nothing");
    }

    // --- F10 part 4: the count of bodies a channel turned on a player (the seat's ruling on W4, 2026-12-18) ----------

    @Test
    void aBodyIsCountedAngeredOnceAndOnlyIfOwned() {
        WaveRoster r = new WaveRoster();
        r.owned(id(1), token(1), "enderman", null);
        r.owned(id(2), token(2), "enderman", "scouts");
        assertTrue(r.angered(id(1)), "first time");
        assertFalse(r.angered(id(1)), "a second channel's target does not count it twice");
        assertFalse(r.angered(id(9)), "a body the roster does not own is never counted");
        assertEquals(1, r.angeredCount());
        assertTrue(r.angered(id(2)));
        assertEquals(2, r.angeredCount());
    }

    @Test
    void theCountForgetsABodyOnItsDeathItsRemovalAndTheEnd() {
        WaveRoster r = new WaveRoster();
        r.owned(id(1), token(1), "enderman", null);
        r.owned(id(2), token(2), "enderman", null);
        r.owned(id(3), token(3), "enderman", null);
        r.angered(id(1));
        r.angered(id(2));
        r.angered(id(3));
        r.gone(id(1)); // a death and the sweep's removal both forget through gone()
        assertEquals(2, r.angeredCount());
        r.owned(id(1), token(4), "enderman", null); // the same uuid owned again is not angered
        assertEquals(2, r.angeredCount());
        r.removeAll(); // the end
        assertEquals(0, r.angeredCount());
        assertFalse(r.angered(id(2)), "nothing is owned after the end");
    }
}
