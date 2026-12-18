package io.github.butterflysmp.rpg.core.fight;

import io.github.butterflysmp.rpg.core.loot.CascadeLoot;
import io.github.butterflysmp.rpg.core.loot.CascadeTable;
import io.github.butterflysmp.rpg.core.loot.PoolPick;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.DoubleSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F11 (the seat's brief, 2026-12-18): THE DRAGON FIGHT'S REWARD, the pure half. Who is paid, one roll each by an injected
 * random, and the log lines whole. The table and pools here are the SHIPPED {@code dragon_fight} source's, written out
 * (the paper side's {@code FightRewardContentTest} loads the real file and checks it equals these).
 */
class FightRewardsTest {

    /**
     * The shipped dragon_fight tiers: legendary 0.02, epic 1.0 (SEAT PLACEHOLDERS 2026-12-18). RESTATED 2026-12-18 (Ben:
     * Voidren Eye epic; F11 amendment 3): no rare item is left in the pool, so the rare tier went and epic is the
     * guaranteed last tier. Was legendary 0.02, epic 0.13, rare 1.0.
     */
    static final CascadeTable SHIPPED = new CascadeTable(List.of(
            new CascadeTable.Tier(Rarity.LEGENDARY, 0.02),
            new CascadeTable.Tier(Rarity.EPIC, 1.0)));

    /**
     * The shipped pools: legendary dragons_plume; epic knell_beam, whisper_of_the_void and voidren_eye. RESTATED
     * 2026-12-18 (F11 amendment 2; Ben: "The Dragons Plume will join the reward pool"): was "no legendary pool".
     * RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): was epic knell_beam and whisper_of_the_void, rare
     * voidren_eye.
     */
    static Map<Rarity, List<String>> shippedPools() {
        Map<Rarity, List<String>> p = new EnumMap<>(Rarity.class);
        p.put(Rarity.LEGENDARY, List.of("dragons_plume"));
        p.put(Rarity.EPIC, List.of("knell_beam", "whisper_of_the_void", "voidren_eye"));
        return p;
    }

    /**
     * A FIXTURE, not shipped: the shipped pools WITHOUT a legendary pool (the first build's). Kept so the fall-through
     * mechanism stays executed now that the shipped source no longer exercises it (F11 amendment 2, E2).
     */
    static Map<Rarity, List<String>> noLegendaryPool() {
        Map<Rarity, List<String>> p = new EnumMap<>(shippedPools());
        p.remove(Rarity.LEGENDARY);
        return p;
    }

    private static final UUID A = new UUID(0, 1);
    private static final UUID B = new UUID(0, 2);
    private static final UUID C = new UUID(0, 3);
    private static final UUID D = new UUID(0, 4);

    /** A scripted random: each draw in order, and a count of how many were taken. */
    private static final class Script implements DoubleSupplier {
        final Deque<Double> q = new ArrayDeque<>();
        int taken;

        Script(double... d) {
            for (double x : d) q.add(x);
        }

        @Override public double getAsDouble() {
            taken++;
            return q.removeFirst();
        }
    }

    // ------------------------------------------------------------------------------------------------ who is paid

    /**
     * RULE 3: every ENTRANT still in the fight (online) at the dragon's death, DOWNED INCLUDED; never someone who is not
     * an entrant (a player who left or quit is no longer one; an onlooker never was), never an entrant who is offline.
     */
    @Test
    void everyOnlineEntrantIsPaid_downedIncluded_andNobodyElse() {
        List<FightRewards.Payee> paid = FightRewards.payees(List.of(
                new FightRewards.Candidate(A, "Ann", true, false, true),    // fighting
                new FightRewards.Candidate(B, "Bob", true, true, true),     // DOWN, a spectator, still an entrant
                new FightRewards.Candidate(C, "Cid", false, false, true),   // in the world, not an entrant (left, or a creative onlooker)
                new FightRewards.Candidate(D, "Dee", true, false, false))); // an entrant gone offline
        assertEquals(List.of(new FightRewards.Payee(A, "Ann", false), new FightRewards.Payee(B, "Bob", true)), paid);
    }

    /** A downed entrant is paid: the mutation "a downed entrant not paid" turns this red. */
    @Test
    void aDownedEntrantAloneIsPaid() {
        List<FightRewards.Payee> paid = FightRewards.payees(List.of(new FightRewards.Candidate(B, "Bob", true, true, true)));
        assertEquals(List.of(new FightRewards.Payee(B, "Bob", true)), paid);
    }

    /** A player who left is no longer an entrant, and is not paid however present he is: the "left paid" mutation. */
    @Test
    void aPlayerWhoLeftIsNotPaid() {
        assertEquals(List.of(), FightRewards.payees(List.of(new FightRewards.Candidate(C, "Cid", false, false, true))));
        assertEquals(List.of(), FightRewards.payees(List.of(new FightRewards.Candidate(C, "Cid", false, true, true))),
                "nor one marked down who is not an entrant");
    }

    /** Each player at most once, whatever the gathering hands in twice (an entrant who is also in the world's list). */
    @Test
    void eachPlayerIsAPayeeAtMostOnce() {
        List<FightRewards.Payee> paid = FightRewards.payees(List.of(
                new FightRewards.Candidate(A, "Ann", true, false, true),
                new FightRewards.Candidate(A, "Ann", true, false, true),
                new FightRewards.Candidate(B, "Bob", true, false, true)));
        assertEquals(List.of(new FightRewards.Payee(A, "Ann", false), new FightRewards.Payee(B, "Bob", false)), paid);
    }

    // ------------------------------------------------------------------------------------------------ one roll each

    /**
     * One roll per payee, his own, in order: one draw per tier reached (legendary, then epic if it missed), and one more
     * for the pick. RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): the table has two tiers now, so a roll
     * takes three draws at most; was three tiers, Bob's rare voidren_eye in four draws, and 10 draws in all.
     */
    @Test
    void oneRollEach_byTheInjectedRandom_eachRarityReached() {
        List<FightRewards.Payee> payees = List.of(new FightRewards.Payee(A, "Ann", false),
                new FightRewards.Payee(B, "Bob", true), new FightRewards.Payee(C, "Cid", false));
        // Ann: legendary misses (0.5), epic lands (0.10 < 1.0), pick 0.5 of three -> whisper_of_the_void.
        // Bob: legendary misses (0.5), epic lands (0.99 < 1.0), pick 0.9 of three -> voidren_eye.
        // Cid: legendary LANDS (0.01 < 0.02), pick 0.0 of one -> dragons_plume.
        Script s = new Script(0.5, 0.10, 0.5, 0.5, 0.99, 0.9, 0.01, 0.0);
        List<FightRewards.Paid> rolls = FightRewards.roll(payees, SHIPPED, shippedPools(), s, PoolPick.UNIFORM);
        assertEquals(3, rolls.size(), "exactly one roll per payee");
        assertEquals(8, s.taken, "every draw taken, none twice: 3 + 3 + 2");
        assertEquals(new FightRewards.Paid(payees.get(0), new CascadeLoot.Result(Rarity.EPIC, "whisper_of_the_void", List.of())),
                rolls.get(0));
        assertEquals(new FightRewards.Paid(payees.get(1), new CascadeLoot.Result(Rarity.EPIC, "voidren_eye", List.of())),
                rolls.get(1));
        assertEquals(new FightRewards.Paid(payees.get(2), new CascadeLoot.Result(Rarity.LEGENDARY, "dragons_plume", List.of())),
                rolls.get(2));
    }

    /**
     * A LEGENDARY THAT LANDS ON AN EMPTY POOL FALLS THROUGH, and the next tier is rolled as usual (Ben, 2026-11-19:
     * "general skip that rarity"). RESTATED 2026-12-18 (F11 amendment 2; Ben: "The Dragons Plume will join the reward
     * pool"): this read "the shipped source has no legendary pool" and rolled the shipped pools; the shipped source now
     * has one, so the mechanism is executed on the FIXTURE {@link #noLegendaryPool()}, the same draws, the same results.
     * RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): epic is now the guaranteed last tier, so there is no
     * epic miss; the second case was "on an epic miss (0.5), the guaranteed rare voidren_eye" and is now "epic is
     * guaranteed, so even a 0.99 draw lands it, and the pick 0.9 of three gives voidren_eye".
     */
    @Test
    void aLandedLegendaryFallsThroughToTheEpicRoll() {
        List<FightRewards.Payee> one = List.of(new FightRewards.Payee(A, "Ann", false));
        Script s = new Script(0.01, 0.12, 0.0);
        FightRewards.Paid r = FightRewards.roll(one, SHIPPED, noLegendaryPool(), s, PoolPick.UNIFORM).getFirst();
        assertEquals(new CascadeLoot.Result(Rarity.EPIC, "knell_beam", List.of(Rarity.LEGENDARY)), r.result());
        Script s2 = new Script(0.01, 0.99, 0.9);
        FightRewards.Paid r2 = FightRewards.roll(one, SHIPPED, noLegendaryPool(), s2, PoolPick.UNIFORM).getFirst();
        assertEquals(new CascadeLoot.Result(Rarity.EPIC, "voidren_eye", List.of(Rarity.LEGENDARY)), r2.result(),
                "and epic is guaranteed, so even a 0.99 draw lands it");
        assertEquals(3, s2.taken, "the legendary tier, the epic tier and the pick");
    }

    /**
     * F11 amendment 2 (Ben, 2026-12-18: "The Dragons Plume will join the reward pool"): ON THE SHIPPED POOLS A LANDED
     * LEGENDARY GIVES THE PLUME, with nothing fallen through: two draws, the tier and the pick of one.
     */
    @Test
    void aLandedLegendaryGivesThePlume() {
        List<FightRewards.Payee> one = List.of(new FightRewards.Payee(A, "Ann", false));
        Script s = new Script(0.01, 0.0);
        FightRewards.Paid r = FightRewards.roll(one, SHIPPED, shippedPools(), s, PoolPick.UNIFORM).getFirst();
        assertEquals(new CascadeLoot.Result(Rarity.LEGENDARY, "dragons_plume", List.of()), r.result());
        assertEquals(2, s.taken, "the legendary tier and the pick, nothing more");
    }

    /** Nobody to pay: no roll and no draw. */
    @Test
    void nobodyToPayDrawsNothing() {
        Script s = new Script();
        assertEquals(List.of(), FightRewards.roll(List.of(), SHIPPED, shippedPools(), s, PoolPick.UNIFORM));
        assertEquals(0, s.taken);
    }

    // ------------------------------------------------------------------------------------------------ always gives

    /**
     * A reward source must always give an item: its last tier guaranteed, and that tier's pool not empty. RESTATED
     * 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): the shipped guaranteed tier is epic now, so the "no pool" case
     * takes the EPIC pool away (was: a pool map with no rare pool). The not-guaranteed table is its own fixture, unchanged.
     */
    @Test
    void theShippedSourceAlwaysGives_andTwoWaysItWouldNot() {
        assertTrue(FightRewards.alwaysGives(SHIPPED, shippedPools()));
        CascadeTable notGuaranteed = new CascadeTable(List.of(new CascadeTable.Tier(Rarity.EPIC, 0.13),
                new CascadeTable.Tier(Rarity.RARE, 0.99)));
        assertFalse(FightRewards.alwaysGives(notGuaranteed, shippedPools()), "the last tier may miss");
        Map<Rarity, List<String>> noEpic = new EnumMap<>(Rarity.class);
        noEpic.put(Rarity.LEGENDARY, List.of("dragons_plume"));
        assertFalse(FightRewards.alwaysGives(SHIPPED, noEpic), "the guaranteed tier has no pool, so it falls through to nothing");
        noEpic.put(Rarity.EPIC, List.of());
        assertFalse(FightRewards.alwaysGives(SHIPPED, noEpic), "an empty pool is no pool");
    }

    /** The true odds of the shipped table, EXECUTED: what the Loaded line's arithmetic would print for this source. */
    @Test
    void theShippedTablesTrueOdds() {
        // RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): two tiers, epic guaranteed. Was "2.000 12.740
        // 85.260 0.000" (legendary, epic, rare, nothing).
        CascadeTable.Odds o = SHIPPED.trueOdds();
        assertEquals("2.000 98.000 0.000 0.000", String.format(java.util.Locale.ROOT, "%.3f %.3f %.3f %.3f",
                100 * o.of(Rarity.LEGENDARY), 100 * o.of(Rarity.EPIC), 100 * o.of(Rarity.RARE), 100 * o.nothing()));
        // RESTATED 2026-12-18 (F11 amendment 2; Ben: "The Dragons Plume will join the reward pool"): the shipped pools now
        // have a legendary pool, so what is GIVEN equals the table's own odds. Was epic "13.000", rare "87.000", legendary 0.
        // RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): was "2.000 12.740 85.260" with a rare figure; there
        // is no rare given now, so it is absent from the map.
        Map<Rarity, Double> shippedGiven = FightRewards.givenOdds(SHIPPED, shippedPools());
        assertEquals("2.000 98.000", String.format(java.util.Locale.ROOT, "%.3f %.3f",
                100 * shippedGiven.get(Rarity.LEGENDARY), 100 * shippedGiven.get(Rarity.EPIC)));
        assertFalse(shippedGiven.containsKey(Rarity.RARE), "no rare is given");
        // THE FALL-THROUGH ON THE FIXTURE (no legendary pool): the 2% that lands legendary goes on to the epic roll, which
        // is guaranteed, so what is GIVEN is epic 100%. RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): was
        // "epic 13%, rare 87%" on the three-tier table, with that sum also written out by hand.
        assertEquals("100.000", String.format(java.util.Locale.ROOT, "%.3f", 100 * FightRewards.givenOdds(SHIPPED,
                noLegendaryPool()).getOrDefault(Rarity.EPIC, 0.0)));
        assertEquals(0.0, FightRewards.givenOdds(SHIPPED, noLegendaryPool()).getOrDefault(Rarity.RARE, 0.0));
        assertEquals(0.0, FightRewards.givenOdds(SHIPPED, noLegendaryPool()).getOrDefault(Rarity.LEGENDARY, 0.0));
    }

    // ------------------------------------------------------------------------------------------------ the lines

    @Test
    void theRewardLine_whole() {
        assertEquals("FIGHT reward player=Ann source=dragon_fight rarity=epic item=knell_beam fell_through=[legendary]"
                        + " delivered=inventory t=1234",
                FightRewards.rewardLine("Ann", "dragon_fight", new CascadeLoot.Result(Rarity.EPIC, "knell_beam",
                        List.of(Rarity.LEGENDARY)), FightRewards.Delivery.INVENTORY, 1234));
        // RESTATED 2026-12-18 (Ben: Voidren Eye epic; F11 amendment 3): Bob's and Dee's lines were rarity=rare, a line the
        // shipped source can no longer print for the Eye. Cid's line below keeps [epic, rare]: it is the format's own
        // fixture (no shipped source reaches "none"), unchanged.
        assertEquals("FIGHT reward player=Bob source=dragon_fight rarity=epic item=voidren_eye fell_through=[]"
                        + " delivered=held t=7",
                FightRewards.rewardLine("Bob", "dragon_fight", new CascadeLoot.Result(Rarity.EPIC, "voidren_eye",
                        List.of()), FightRewards.Delivery.HELD, 7));
        assertEquals("FIGHT reward player=Cid source=dragon_fight rarity=none item=none fell_through=[epic, rare]"
                        + " delivered=none t=7",
                FightRewards.rewardLine("Cid", "dragon_fight", new CascadeLoot.Result(null, null,
                        List.of(Rarity.EPIC, Rarity.RARE)), FightRewards.Delivery.NONE, 7));
        assertEquals("FIGHT reward player=Dee source=dragon_fight rarity=epic item=voidren_eye fell_through=[]"
                        + " delivered=feet t=9",
                FightRewards.rewardLine("Dee", "dragon_fight", new CascadeLoot.Result(Rarity.EPIC, "voidren_eye",
                        List.of()), FightRewards.Delivery.FEET, 9));
        // F11 amendment 2 (Ben, 2026-12-18: "The Dragons Plume will join the reward pool"): the legendary case.
        assertEquals("FIGHT reward player=Eve source=dragon_fight rarity=legendary item=dragons_plume fell_through=[]"
                        + " delivered=inventory t=11",
                FightRewards.rewardLine("Eve", "dragon_fight", new CascadeLoot.Result(Rarity.LEGENDARY, "dragons_plume",
                        List.of()), FightRewards.Delivery.INVENTORY, 11));
    }

    @Test
    void theHandedAndSummaryLines_whole() {
        assertEquals("FIGHT reward-handed player=Bob item=voidren_eye why=end world=world delivered=inventory",
                FightRewards.handedLine("Bob", "voidren_eye", "end", "world", FightRewards.Delivery.INVENTORY));
        assertEquals("FIGHT reward-handed player=Bob item=knell_beam why=login world=world_nether delivered=feet",
                FightRewards.handedLine("Bob", "knell_beam", "login", "world_nether", FightRewards.Delivery.FEET));
        assertEquals("FIGHT reward-kept player=Bob item=voidren_eye why=end world=rpgfight_x reason=still-in-fight-world",
                FightRewards.keptLine("Bob", "voidren_eye", "end", "rpgfight_x", "still-in-fight-world"));
        assertEquals("FIGHT rewards t=1234 entrants=3 paid=2 held=1", FightRewards.summaryLine(1234, 3, 2, 1));
        assertNotEquals(FightRewards.summaryLine(1, 3, 2, 1), FightRewards.summaryLine(1, 3, 1, 2), "CONTROL: paid and held are two fields");
    }

    // --- amendment 1 (the seat, 2026-12-18): D1, D3, D4 ----------------------------------------------------------------

    /** D1: a held reward is handed over at the first moment its owner is online and not in a fight world. */
    @Test
    void handOrKeep_theWholeGrid() {
        assertEquals(FightRewards.HandOver.HAND, FightRewards.handOver(true, false));
        assertEquals(FightRewards.HandOver.KEEP_IN_FIGHT_WORLD, FightRewards.handOver(true, true));
        assertEquals(FightRewards.HandOver.KEEP_OFFLINE, FightRewards.handOver(false, false));
        assertEquals(FightRewards.HandOver.KEEP_OFFLINE, FightRewards.handOver(false, true));
        assertFalse(FightRewards.HandOver.HAND.keeps());
        assertTrue(FightRewards.HandOver.KEEP_OFFLINE.keeps());
        assertTrue(FightRewards.HandOver.KEEP_IN_FIGHT_WORLD.keeps());
        assertEquals("offline", FightRewards.HandOver.KEEP_OFFLINE.reason());
        assertEquals("still-in-fight-world", FightRewards.HandOver.KEEP_IN_FIGHT_WORLD.reason());
    }

    /** D1: a hand-over that a teleport's completion triggered names the teleport's outcome; the other triggers do not. */
    @Test
    void theTeleportsOutcomeTravelsInWhy() {
        assertEquals("end teleport=ok", FightRewards.afterTeleport("end", true, false));
        assertEquals("end teleport=failed", FightRewards.afterTeleport("end", false, false));
        assertEquals("left teleport=error", FightRewards.afterTeleport("left", false, true));
        assertEquals("FIGHT reward-kept player=Bob item=voidren_eye why=end teleport=failed world=rpgfight_x"
                        + " reason=still-in-fight-world",
                FightRewards.keptLine("Bob", "voidren_eye", FightRewards.afterTeleport("end", false, false), "rpgfight_x",
                        FightRewards.HandOver.KEEP_IN_FIGHT_WORLD.reason()));
    }

    /** D3: item by item; an item leaves the list only once given, and a throw leaves the remainder held. */
    @Test
    void handOverEach_removesOnlyWhatWasGiven() {
        List<String> held = new java.util.ArrayList<>(List.of("a", "b", "c"));
        List<String> given = new java.util.ArrayList<>();
        List<String> told = new java.util.ArrayList<>();
        assertEquals(3, FightRewards.handOverEach(held, given::add, told::add));
        assertEquals(List.of(), held);
        assertEquals(List.of("a", "b", "c"), given);
        assertEquals(List.of("a", "b", "c"), told);

        List<String> held2 = new java.util.ArrayList<>(List.of("a", "b", "c"));
        List<String> given2 = new java.util.ArrayList<>();
        RuntimeException e = org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () ->
                FightRewards.handOverEach(held2, s -> {
                    if (s.equals("b")) throw new IllegalStateException("give b");
                    given2.add(s);
                }, s -> {}));
        assertEquals("give b", e.getMessage());
        assertEquals(List.of("a"), given2);
        assertEquals(List.of("b", "c"), held2, "the one that threw and everything after it stay held");

        List<String> held3 = new java.util.ArrayList<>(List.of("a", "b"));
        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () ->
                FightRewards.handOverEach(held3, s -> {}, s -> { throw new IllegalStateException("told " + s); }));
        assertEquals(List.of("b"), held3, "a throw AFTER the give: that one was given and left; the rest stay held");
    }

    /** D4: a fight that names a reward and pays nobody says so. */
    @Test
    void theNoneLine_whole() {
        assertEquals("FIGHT rewards none t=77 reason=no-arena", FightRewards.noneLine(77, "no-arena"));
    }
}
