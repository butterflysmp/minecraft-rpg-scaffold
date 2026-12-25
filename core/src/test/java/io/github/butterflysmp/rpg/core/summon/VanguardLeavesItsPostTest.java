package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import io.github.butterflysmp.rpg.core.summon.SummonGuard.Candidate;
import io.github.butterflysmp.rpg.core.summon.SummonVanguard.Stance;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.LongFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A GOLEM THAT CANNOT THROW LEAVES ITS POST FOR A MOB IN REACH OF HIM (the seat's amendment A1.1, 2026-12-24): {@link
 * SummonVanguard#decide}. Each scenario is flown through the same calls the goal makes, every second tick: the decision, the
 * stance, the body's move and the melee and bolt clocks. He stands at the origin; the mobs stand where the scenario puts
 * them. The two definitions are the shipped files' figures ({@code overgrown_golem.yml}, {@code mini_golem.yml}), which the
 * content tests in paper hold the files to (OvergrownTotemContentTest, MiniGolemSeedsContentTest).
 */
class VanguardLeavesItsPostTest {

    private static final SummonDefinition OVERGROWN = new SummonDefinition("overgrown_golem", "iron_golem",
            "{owner}'s Overgrown Golem", 200, 25, OptionalDouble.of(0.5),
            new SummonDefinition.Vanguard(8, 12, 14, 6, 20, Optional.empty(), 30, 32, 24, 100, 0.33, OptionalDouble.of(0.11)));
    private static final SummonDefinition MINI = SummonVanguardTest.DEF;

    private static final UUID SKELETON = new UUID(9, 1), ZOMBIE = new UUID(9, 2), OTHER = new UUID(9, 3);
    private static final Vec3 HIM = Vec3.ZERO, FAR = new Vec3(18, 0, 0);

    private static String name(UUID id) {
        return id.equals(SKELETON) ? "skeleton" : id.equals(ZOMBIE) ? "zombie" : "other";
    }

    private static Candidate mob(UUID id, Vec3 at, long hitHimAt, boolean targetsHim) {
        return new Candidate(id, Side.MOB, at, true, hitHimAt < 0 ? OptionalLong.empty() : OptionalLong.of(hitHimAt), targetsHim);
    }

    /** The reviewer's fight: a skeleton 18 off hits him once, at tick 2; from 200 a zombie 1.5 off hits him every 20 ticks. */
    private static List<Candidate> reviewers(long t) {
        List<Candidate> out = new ArrayList<>();
        out.add(mob(SKELETON, FAR, 2, true));
        if (t >= 200) out.add(mob(ZOMBIE, new Vec3(0, 0, 1.5), t - (t - 200) % 20, true));
        return out;
    }

    /** One tick of the flight, as the goal would act on it. */
    private record Step(long t, SummonGuard.Decision d, Stance stance, boolean strike, boolean bolt) {
        String line() {
            return "t=" + t + " held=" + d.target().map(VanguardLeavesItsPostTest::name).orElse("nothing") + " tier=" + d.why()
                    + " stance=" + stance + " " + d.reason() + (strike ? " STRIKE" : "") + (bolt ? " BOLT" : "");
        }
    }

    private interface Decider {
        SummonGuard.Decision decide(Vec3 at, Optional<UUID> order, Optional<SummonGuard.Held> held, Stance stance,
                                    Optional<UUID> stanceTarget, List<Candidate> mobs, long now);
    }

    /** The goal's own question today. */
    private static Decider now(SummonDefinition def) {
        SummonDefinition view = SummonVanguard.guardView(def);
        return (at, order, held, stance, of, mobs, t) ->
                SummonVanguard.decide(def.vanguard(), view, HIM, at, order, held, stance, of, mobs, t);
    }

    /** The goal's question at f2fb501c: the guard's decision alone. */
    private static Decider before(SummonDefinition def) {
        SummonDefinition view = SummonVanguard.guardView(def);
        return (at, order, held, stance, of, mobs, t) -> SummonGuard.decide(view, HIM, at, order, held, mobs, t);
    }

    private static List<Step> fly(SummonDefinition def, Decider decider, LongFunction<List<Candidate>> mobs, Optional<UUID> order,
                                  long until) {
        SummonDefinition.Vanguard v = def.vanguard();
        List<Step> out = new ArrayList<>();
        Vec3 at = new Vec3(2, 0, 0);
        Optional<SummonGuard.Held> held = Optional.empty();
        Stance stance = Stance.IDLE;
        Optional<UUID> stanceTarget = Optional.empty();
        long lastHit = SummonVanguard.NEVER, lastBolt = SummonVanguard.NEVER;
        for (long t = 2; t <= until; t += 2) {
            List<Candidate> now = mobs.apply(t);
            SummonGuard.Decision d = decider.decide(at, order, held, stance, stanceTarget, now, t);
            held = d.held();
            Optional<SummonVanguard.Target> target = d.target().map(id -> new SummonVanguard.Target(id,
                    now.stream().filter(c -> c.id().equals(id)).findFirst().orElseThrow().position(), d.why() == SummonGuard.Why.DIRECTED));
            stance = SummonVanguard.stance(v, HIM, target, stance, stanceTarget);
            stanceTarget = d.target();
            SummonVanguard.Body move = SummonVanguard.body(v, HIM, at, target, stance);
            Vec3 to = switch (move.move()) {
                case STAND -> at;
                case RETURN -> HIM;
                case WALK -> move.point().orElseThrow();
                case PATH -> target.orElseThrow().position();
            };
            Vec3 way = new Vec3(to.x() - at.x(), 0, to.z() - at.z());
            if (way.length() > 0.5) way = way.normalize().scale(0.5);
            at = at.add(way);   // half a block a decision: a walk
            boolean strike = false, bolt = false;
            if (target.isPresent()) {
                double reach = Math.sqrt(at.distanceSquared(target.get().position()));
                if (strike = SummonVanguard.melee(v, stance, reach, lastHit, t)) lastHit = t;
                else if (bolt = SummonVanguard.bolt(v, stance, reach, true, lastBolt, t)) lastBolt = t;
            }
            out.add(new Step(t, d, stance, strike, bolt));
        }
        return out;
    }

    private static List<String> lines(List<Step> steps) {
        return steps.stream().map(Step::line).toList();
    }

    private static Step at(List<Step> steps, long t) {
        return steps.stream().filter(s -> s.t() == t).findFirst().orElseThrow();
    }

    /** Each tick on which who is held changed, with the line of that tick. */
    private static List<String> changes(List<Step> steps) {
        List<String> out = new ArrayList<>();
        Optional<UUID> last = Optional.empty();
        for (Step s : steps) {
            if (!s.d().target().equals(last)) out.add(s.line());
            last = s.d().target();
        }
        return out;
    }

    /** Every tick the goal would write a SUMMON target line on, so a switch said every tick cannot hide. */
    private static long traced(List<Step> steps) {
        return steps.stream().filter(s -> s.d().change() != SummonGuard.Change.NONE || s.d().dropped().isPresent()).count();
    }

    // ------------------------------------------------------------------------------------ (a) and (e), the reviewer's fight

    /** (a) for the golem that cannot throw; (e) THE CONTROL: the Mini Golem reads line for line what it read at f2fb501c. */
    @Test
    void itLeavesTheFarSkeletonForTheZombieAtHisFeet_andTheMiniGolemReadsAsItDid() {
        List<Step> was = fly(OVERGROWN, before(OVERGROWN), VanguardLeavesItsPostTest::reviewers, Optional.empty(), 600);
        List<Step> is = fly(OVERGROWN, now(OVERGROWN), VanguardLeavesItsPostTest::reviewers, Optional.empty(), 600);
        for (long t : new long[] {2, 198, 200, 202, 300, 600}) {
            System.out.println("A1.1 before " + at(was, t).line());
            System.out.println("A1.1 now    " + at(is, t).line());
        }
        for (long t : new long[] {2, 200, 300, 600}) {
            assertTrue(at(was, t).line().startsWith("t=" + t + " held=skeleton tier=DAMAGED stance=SCREEN"), at(was, t).line());
        }
        assertEquals(0, was.stream().filter(Step::strike).count(), "the defect: before, no strike in 600 ticks");

        List<Step> mini = fly(MINI, now(MINI), VanguardLeavesItsPostTest::reviewers, Optional.empty(), 600);
        List<Step> miniWas = fly(MINI, before(MINI), VanguardLeavesItsPostTest::reviewers, Optional.empty(), 600);
        for (long t : new long[] {2, 200, 300, 600}) {
            System.out.println("A1.1 mini before " + at(miniWas, t).line());
            System.out.println("A1.1 mini now    " + at(mini, t).line());
        }
        assertEquals(lines(miniWas), lines(mini), "THE CONTROL");
        assertEquals("t=300 held=skeleton tier=DAMAGED stance=SCREEN none", at(mini, 300).line());
        assertTrue(mini.stream().anyMatch(Step::bolt), "CONTROL: and it throws");

        assertTrue(at(is, 198).line().startsWith("t=198 held=skeleton tier=DAMAGED stance=SCREEN"), at(is, 198).line());
        assertTrue(at(is, 300).line().startsWith("t=300 held=zombie tier=DAMAGED stance=CHARGE"), at(is, 300).line());
        assertEquals("t=200 held=zombie tier=DAMAGED stance=CHARGE switched:damaged->damaged", at(is, 200).line());
        assertTrue(is.stream().anyMatch(Step::strike), "and a strike is planned");
    }

    // ------------------------------------------------------------------------------------------------ (a), whatever the tiers

    /** (a) a mob that only TARGETS him takes the hold from one that DAMAGED him. */
    @Test
    void aMobThatHasOnlyTurnedOnHim_takesTheHoldFromOneThatHitHim() {
        List<Step> s = fly(OVERGROWN, now(OVERGROWN), t -> List.of(mob(SKELETON, FAR, 2, true),
                mob(ZOMBIE, new Vec3(0, 0, t < 50 ? 12.5 : 11.5), -1, true)), Optional.empty(), 90);
        assertEquals("t=48 held=skeleton tier=DAMAGED stance=SCREEN none", at(s, 48).line(), "12.5 off is not in reach");
        assertEquals("t=50 held=zombie tier=TARGETING stance=CHARGE switched:damaged->targeting", at(s, 50).line());
    }

    /** Only a mob the guard would accept: a cow beside him, a player and another summon take nothing. */
    @Test
    void aMobTheGuardWouldNotAccept_takesNothing() {
        List<Step> s = fly(OVERGROWN, now(OVERGROWN), t -> List.of(mob(SKELETON, FAR, 2, true), mob(ZOMBIE, new Vec3(0, 0, 2), -1, false),
                new Candidate(OTHER, Side.SUMMON, new Vec3(2, 0, 0), true, OptionalLong.of(2), true),
                new Candidate(new UUID(9, 4), Side.PLAYER, new Vec3(3, 0, 0), true, OptionalLong.of(2), true)), Optional.empty(), 60);
        assertEquals(1, changes(s).size(), () -> changes(s).toString());
        assertEquals(Stance.SCREEN, at(s, 60).stance());
    }

    /** Among several in reach the guard's own order picks: one that hit him before one that has not, then the nearest to him. */
    @Test
    void amongSeveralInReach_theGuardsOwnOrderPicks() {
        List<Step> hit = fly(OVERGROWN, now(OVERGROWN), t -> t < 20 ? List.of(mob(SKELETON, FAR, 2, true))
                : List.of(mob(SKELETON, FAR, 2, true), mob(OTHER, new Vec3(0, 0, 2), -1, true), mob(ZOMBIE, new Vec3(0, 0, 9), 20, true)),
                Optional.empty(), 30);
        assertEquals("t=20 held=zombie tier=DAMAGED stance=CHARGE switched:damaged->damaged", at(hit, 20).line());
        List<Step> near = fly(OVERGROWN, now(OVERGROWN), t -> t < 20 ? List.of(mob(SKELETON, FAR, 2, true))
                : List.of(mob(SKELETON, FAR, 2, true), mob(OTHER, new Vec3(0, 0, 9), -1, true), mob(ZOMBIE, new Vec3(0, 0, 2), -1, true)),
                Optional.empty(), 30);
        assertEquals("t=20 held=zombie tier=TARGETING stance=CHARGE switched:damaged->targeting", at(near, 20).line());
    }

    /** With nothing held when both arrive, it goes straight to the one in reach, and says acquired, not switched. */
    @Test
    void bothArrivingAtOnce_itAcquiresTheOneInReach() {
        List<Step> s = fly(OVERGROWN, now(OVERGROWN), t -> List.of(mob(SKELETON, FAR, 2, true), mob(ZOMBIE, new Vec3(0, 0, 3), -1, true)),
                Optional.empty(), 40);
        assertEquals(List.of("t=2 held=zombie tier=TARGETING stance=CHARGE acquired:targeting"), changes(s));
    }

    // ------------------------------------------------------------------------------------------------ (b), (c), (d), and after

    /** (b) HIS ORDER IS NEVER DROPPED: sent at the skeleton, it charges the skeleton with the zombie at his feet. */
    @Test
    void hisOrderIsNeverDroppedByTheRule() {
        List<Step> s = fly(OVERGROWN, now(OVERGROWN), VanguardLeavesItsPostTest::reviewers, Optional.of(SKELETON), 600);
        assertEquals(List.of("t=2 held=skeleton tier=DIRECTED stance=CHARGE acquired:directed"), changes(s));
        assertTrue(s.stream().allMatch(x -> x.stance() == Stance.CHARGE));
        assertTrue(s.stream().anyMatch(Step::strike), "and it strikes it");
    }

    /** (c) NOTHING IN REACH: line for line what it was at f2fb501c, the far one held and screened. */
    @Test
    void withNothingInReach_itHoldsAndScreensAsItDid() {
        LongFunction<List<Candidate>> far = t -> List.of(mob(SKELETON, FAR, 2, true), mob(ZOMBIE, new Vec3(0, 0, 13), -1, true));
        List<String> is = lines(fly(OVERGROWN, now(OVERGROWN), far, Optional.empty(), 400));
        assertEquals(lines(fly(OVERGROWN, before(OVERGROWN), far, Optional.empty(), 400)), is);
        assertEquals("t=400 held=skeleton tier=DAMAGED stance=SCREEN none", is.getLast());
    }

    /**
     * (d) NO FLICKER, on the hardest pair: the far skeleton hits him every 40 ticks (the guard's higher tier, every tick), the
     * zombie only follows him and never hits, and wanders between 1.5 and 13.9 blocks of him, inside the leave radius of 14.
     * Over 2400 ticks who is held changes twice, onto the skeleton and off it, and two lines are traced, not one a tick.
     */
    @Test
    void oneFarAndOneInReach_neverAlternate() {
        LongFunction<List<Candidate>> pair = t -> {
            List<Candidate> out = new ArrayList<>(List.of(mob(SKELETON, FAR, t - (t - 2) % 40, true)));
            if (t >= 200) out.add(mob(ZOMBIE, new Vec3(0, 0, 7.7 - 6.2 * Math.cos((t - 200) / 40.0)), -1, true));
            return out;
        };
        List<Step> s = fly(OVERGROWN, now(OVERGROWN), pair, Optional.empty(), 2600);
        assertEquals(List.of("t=2 held=skeleton tier=DAMAGED stance=SCREEN acquired:damaged",
                "t=200 held=zombie tier=TARGETING stance=CHARGE switched:damaged->targeting"), changes(s));
        assertEquals(2, traced(s), "and it is said twice");
        assertTrue(s.stream().filter(x -> x.t() >= 200).allMatch(x -> x.stance() == Stance.CHARGE));
    }

    /** (d) the charge rule's own end is kept: beyond 14 of him the zombie is let go for the skeleton; within 12 it is taken again. */
    @Test
    void beyondTheLeaveRadiusItGoesBackToItsPost_andWithinReachItLeavesItAgain() {
        List<Step> s = fly(OVERGROWN, now(OVERGROWN), t -> List.of(mob(SKELETON, FAR, t - (t - 2) % 40, true),
                mob(ZOMBIE, new Vec3(0, 0, t < 100 ? 5 : t < 200 ? 14.0 : t < 300 ? 14.1 : t < 400 ? 13 : 12), -1, true)),
                Optional.empty(), 500);
        assertEquals(List.of("t=2 held=zombie tier=TARGETING stance=CHARGE acquired:targeting",
                "t=200 held=skeleton tier=DAMAGED stance=SCREEN switched:targeting->damaged",
                "t=400 held=zombie tier=TARGETING stance=CHARGE switched:damaged->targeting"), changes(s));
        assertEquals(3, traced(s));
    }

    /** AFTER THE ZOMBIE DIES the ordinary decision runs: back to the skeleton if it still targets him, else nothing. */
    @Test
    void afterTheZombieDies_theOrdinaryDecisionRuns() {
        for (boolean still : new boolean[] {true, false}) {
            List<Step> s = fly(OVERGROWN, now(OVERGROWN), t -> {
                List<Candidate> out = new ArrayList<>(List.of(mob(SKELETON, FAR, 2, still)));
                if (t >= 200) out.add(new Candidate(ZOMBIE, Side.MOB, new Vec3(0, 0, 1.5), t < 400, OptionalLong.of(200), true));
                return out;
            }, Optional.empty(), 500);
            System.out.println("A1.1 zombie dead at 400, skeleton " + (still ? "still targets him: " : "no longer targets him: ")
                    + at(s, 400).line());
            assertEquals(still ? "t=400 held=skeleton tier=TARGETING stance=SCREEN dropped:dead,acquired:targeting"
                    : "t=400 held=nothing tier=NONE stance=IDLE dropped:dead", at(s, 400).line());
        }
    }
}
