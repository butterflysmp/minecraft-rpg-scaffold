package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.ArmorStrikes.Body;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import io.github.butterflysmp.rpg.core.weapon.ArmorStrike;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A4 (the seat, 2026-12-03): the strike's clock and its choice of bodies, as tables. Numbers are Ben's 2-piece and 4-piece
 * tiers with the seat's placeholders (5 targets, jump 8, memory 200); the tier figures are distinct from every distance
 * staged here so no row can pass on a coincidence of two equal quantities.
 */
class ArmorStrikesTest {

    static final ArmorStrike TWO = new ArmorStrike(8, 80, 300, "wither", 5, 8, 200, "bolt", "sound");
    static final ArmorStrike FOUR = new ArmorStrike(12, 120, 200, "wither", 5, 8, 200, "bolt", "sound");
    static final UUID HIM = new UUID(0, 1);
    static final Vec3 AT = new Vec3(0, 64, 0);
    static final long NOW = 10_000;

    static UUID id(int n) { return new UUID(1, n); }

    /** A hostile mob at x, not targeting him and never hit. */
    static Body mob(int n, double x) {
        return new Body(id(n), Side.MOB, new Vec3(x, 64, 0), true, false, false, false, false, OptionalLong.empty());
    }

    static Body targeting(int n, double x) {
        return new Body(id(n), Side.MOB, new Vec3(x, 64, 0), true, false, false, false, true, OptionalLong.empty());
    }

    static Body hitAt(int n, double x, long tick) {
        return new Body(id(n), Side.MOB, new Vec3(x, 64, 0), true, false, false, false, false, OptionalLong.of(tick));
    }

    static List<UUID> ids(Optional<ArmorStrikes.Struck> s) {
        return s.orElseThrow().bodies().stream().map(Body::id).toList();
    }

    // ---- the clock ----

    @Test
    void theClockArmsAtNowWhenAStrikeFirstGoesLiveAndKeepsWhileLive() {
        assertEquals(OptionalLong.of(NOW), ArmorStrikes.arm(OptionalLong.empty(), true, NOW), "starts on cooldown");
        assertEquals(OptionalLong.of(5), ArmorStrikes.arm(OptionalLong.of(5), true, NOW), "kept while live");
        assertEquals(OptionalLong.empty(), ArmorStrikes.arm(OptionalLong.of(5), false, NOW), "cleared with none live");
        // Mutation: re-arm on every pass -> the second row reads NOW -> reddens.
    }

    @Test
    void readyIsTheLiveTiersCooldownFromTheOneClock() {
        assertFalse(ArmorStrikes.ready(NOW, TWO, NOW + 299));
        assertTrue(ArmorStrikes.ready(NOW, TWO, NOW + 300));
        assertFalse(ArmorStrikes.ready(NOW, FOUR, NOW + 199));
        assertTrue(ArmorStrikes.ready(NOW, FOUR, NOW + 200));
    }

    @Test
    void fourToTwoAndBackInsideACooldownGrantsNoEarlyStrike() {
        // Struck at NOW wearing four (cooldown 200). At NOW+150 he drops to two: still live, so the clock is kept and
        // the 2-piece cooldown of 300 is measured from NOW. Back to four at NOW+180: not ready until NOW+200.
        OptionalLong clock = OptionalLong.of(NOW);
        clock = ArmorStrikes.arm(clock, true, NOW + 150);
        assertFalse(ArmorStrikes.ready(clock.getAsLong(), TWO, NOW + 150));
        assertFalse(ArmorStrikes.ready(clock.getAsLong(), TWO, NOW + 299));
        clock = ArmorStrikes.arm(clock, true, NOW + 180);
        assertFalse(ArmorStrikes.ready(clock.getAsLong(), FOUR, NOW + 199));
        assertTrue(ArmorStrikes.ready(clock.getAsLong(), FOUR, NOW + 200));
    }

    // ---- whom: the first target ----

    @Test
    void theFirstTargetIsTheClosestTargetingOrHitMobInsideTheRadius() {
        var s = ArmorStrikes.strike(AT, HIM, TWO, List.of(targeting(1, 7), targeting(2, 3), mob(3, 1)), NOW);
        assertEquals(id(2), s.orElseThrow().first().id(), "3 is closer than 7; 1 block away is neither");
        assertEquals(ArmorStrikes.Why.TARGETING, s.get().why());
    }

    @Test
    void aMobThatIsNeitherIsNeverAFirstTargetAndNothingFires() {
        assertTrue(ArmorStrikes.strike(AT, HIM, TWO, List.of(mob(1, 2), mob(2, 4)), NOW).isEmpty());
        // Mutation: drop the why() requirement -> mob 1 struck -> reddens.
    }

    @Test
    void theRadiusIsTheTiersAndInclusive() {
        assertTrue(ArmorStrikes.strike(AT, HIM, TWO, List.of(targeting(1, 10)), NOW).isEmpty(), "10 > 8");
        assertEquals(id(1), ArmorStrikes.strike(AT, HIM, FOUR, List.of(targeting(1, 10)), NOW).orElseThrow().first().id(),
                "10 <= 12");
        assertEquals(id(1), ArmorStrikes.strike(AT, HIM, TWO, List.of(targeting(1, 8)), NOW).orElseThrow().first().id(),
                "8 is inside 8");
    }

    @Test
    void aHitCountsForTheMemoryAndNotAfter() {
        var hit = ArmorStrikes.strike(AT, HIM, TWO, List.of(hitAt(1, 3, NOW - 200)), NOW);
        assertEquals(ArmorStrikes.Why.HIT, hit.orElseThrow().why());
        assertTrue(ArmorStrikes.strike(AT, HIM, TWO, List.of(hitAt(1, 3, NOW - 201)), NOW).isEmpty());
        // Mutation: < instead of <= on the memory -> the first row reads empty -> reddens.
    }

    @Test
    void neverAPlayerASummonAPassiveBodyHimOrTheDead() {
        Body player = new Body(id(1), Side.PLAYER, new Vec3(1, 64, 0), true, false, false, false, true, OptionalLong.empty());
        Body summon = new Body(id(2), Side.SUMMON, new Vec3(2, 64, 0), true, false, false, false, true, OptionalLong.empty());
        Body passive = new Body(id(3), Side.MOB, new Vec3(3, 64, 0), true, true, false, false, false, OptionalLong.of(NOW));
        Body dead = new Body(id(4), Side.MOB, new Vec3(4, 64, 0), false, false, false, false, true, OptionalLong.empty());
        Body him = new Body(HIM, Side.MOB, new Vec3(0.5, 64, 0), true, false, false, false, true, OptionalLong.empty());
        assertTrue(ArmorStrikes.strike(AT, HIM, TWO, List.of(player, summon, passive, dead, him), NOW).isEmpty());
        // And the first eligible one beyond them is taken.
        assertEquals(id(5), ArmorStrikes.strike(AT, HIM, TWO, List.of(player, summon, passive, dead, him,
                targeting(5, 6)), NOW).orElseThrow().first().id());
    }

    /**
     * Update 7's tidy (T10): a Body built with {@code friend=true}. MOOT TODAY: ARMOR_STRIKE spares every player
     * ({@code PvpPath.ARMOR_STRIKE} does not land on a player), so a friend is spared whether or not the friend answer is
     * read; this row pins that a friend, targeting him and inside the radius, is never struck, beside a stranger who is
     * spared for the path's own reason. A mob is never anyone's friend: the table reads the answer only in PLAYER ->
     * PLAYER, so a mob body that somehow carried {@code friend=true} would still be struck.
     */
    @Test
    void aFriendIsNeverStruckAndTodayEveryPlayerIsSparedAnyway() {
        Body friend = new Body(id(1), Side.PLAYER, new Vec3(1, 64, 0), true, false, false, true, true, OptionalLong.empty());
        Body stranger = new Body(id(2), Side.PLAYER, new Vec3(2, 64, 0), true, false, false, false, true,
                OptionalLong.empty());
        assertTrue(ArmorStrikes.strike(AT, HIM, TWO, List.of(friend), NOW).isEmpty(), "a friend is never struck");
        assertTrue(ArmorStrikes.strike(AT, HIM, TWO, List.of(stranger), NOW).isEmpty(),
                "and today neither is a stranger: ARMOR_STRIKE spares every player");
        Body mobFlagged = new Body(id(3), Side.MOB, new Vec3(3, 64, 0), true, false, false, true, true,
                OptionalLong.empty());
        assertEquals(id(3), ArmorStrikes.strike(AT, HIM, TWO, List.of(friend, stranger, mobFlagged), NOW).orElseThrow()
                .first().id(), "the friend answer is read only for a player");
    }

    // ---- the chain ----

    @Test
    void theChainJumpsToTheClosestUnstruckBodyFromTheLastAndMayLeaveTheRadius() {
        // First at 10 (inside 12). Then 17 (7 from 10), then 24 (7 from 17, 24 from him: beyond 12), none of them
        // targeting him. 30 is 6 from 24. 50 is 20 from 30: out of the jump. In order.
        var s = ArmorStrikes.strike(AT, HIM, FOUR, List.of(mob(5, 50), mob(3, 24), targeting(1, 10), mob(2, 17),
                mob(4, 30)), NOW);
        assertEquals(List.of(id(1), id(2), id(3), id(4)), ids(s));
        // Mutation: measure each link from HIM instead of the last body -> 24 and 30 out of reach -> reddens.
    }

    @Test
    void theChainStopsAtMaxTargets() {
        var s = ArmorStrikes.strike(AT, HIM, FOUR, List.of(targeting(1, 1), mob(2, 2), mob(3, 3), mob(4, 4), mob(5, 5),
                mob(6, 6), mob(7, 7)), NOW);
        assertEquals(List.of(id(1), id(2), id(3), id(4), id(5)), ids(s));
    }

    @Test
    void theChainNeverStrikesOneBodyTwiceAndSparesPassiveBodies() {
        Body cow = new Body(id(9), Side.MOB, new Vec3(4, 64, 0), true, true, false, false, false, OptionalLong.empty());
        var s = ArmorStrikes.strike(AT, HIM, FOUR, List.of(targeting(1, 2), cow, mob(2, 9)), NOW);
        // 2 -> the cow at 4 is skipped -> 9 is 7 from 2 -> then nothing within 8 of 9 but 2, already struck.
        assertEquals(List.of(id(1), id(2)), ids(s));
    }

    @Test
    void theBoltRunsExactlyEndToEndWithKinksNearTheLine() {
        Vec3 from = new Vec3(0, 65.2, 0);
        Vec3 to = new Vec3(9, 64.5, 0);
        List<Vec3> bolt = ArmorStrikes.bolt(from, to, new java.util.SplittableRandom(7));
        assertEquals(from, bolt.getFirst());
        assertEquals(to, bolt.getLast());
        // ceil(sqrt(81 + 0.49) / 1.5) = ceil(6.0337) = 7 segments, so 8 points.
        assertEquals(8, bolt.size());
        for (int i = 1; i < bolt.size() - 1; i++) {
            double t = i / 7.0;
            Vec3 p = bolt.get(i);
            assertTrue(Math.abs(p.x() - 9 * t) <= ArmorStrikes.BOLT_JITTER, "x " + i);
            assertTrue(Math.abs(p.y() - (65.2 - 0.7 * t)) <= ArmorStrikes.BOLT_JITTER, "y " + i);
            assertTrue(Math.abs(p.z()) <= ArmorStrikes.BOLT_JITTER, "z " + i);
        }
        assertEquals(2, ArmorStrikes.bolt(from, new Vec3(1, 65.2, 0), new java.util.SplittableRandom(7)).size(),
                "a link shorter than a step is straight");
    }

    @Test
    void theTraceLineCarriesItsNamedFields() {
        var s = ArmorStrikes.strike(AT, HIM, FOUR, List.of(targeting(1, 2), mob(2, 9)), NOW).orElseThrow();
        assertEquals("ARMORSTRIKE player=Ben tier=4 damage=120 element=wither first=" + id(1) + " why=targeting count=2"
                + " struck=" + id(1) + "," + id(2) + " tick=77", ArmorStrikes.line("Ben", 4, FOUR, s, 77));
    }
}
