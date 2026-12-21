package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.combat.AccrualRule;
import io.github.butterflysmp.rpg.core.combat.HitAccrual;
import io.github.butterflysmp.rpg.core.combat.Scorch;
import io.github.butterflysmp.rpg.core.combat.stat.DamageOutcome;
import io.github.butterflysmp.rpg.paper.content.ElementDefinition;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import io.github.butterflysmp.rpg.paper.content.StatusDefinition;
import io.github.butterflysmp.rpg.paper.content.StatusRegistry;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a landed hit accrues. Pure -- no server, no Bukkit entity -- which is the whole reason the
 * decision was split out of {@code BukkitCombatant}: the rows that matter here are about a hit that
 * accrues NOTHING, and "nothing happened" is only a real assertion when the alternative is in the
 * same fixture.
 *
 * <p>The numbers are deliberately all different from one another. {@code dealt} 25 against
 * {@code amount} 30 against {@code newCurrent} 75 means a transposition at any of the three sites
 * reddens, where equal values would let a swap pass as a coincidence -- the trap that made the
 * {@code DamageOutcome} rows use an armoured victim.
 */
class ElementAccrualTest {

    private static final double EPS = 1e-9;

    private static ElementRegistry elements(String id, String appliesStatus) {
        var registry = new ElementRegistry();
        registry.register(new ElementDefinition(id, id, Component.text("*"), appliesStatus));
        return registry;
    }

    private static StatusRegistry statuses() {
        var registry = new StatusRegistry();
        registry.register(new StatusDefinition.Scorch("scorch"));
        registry.register(new StatusDefinition.Immobilize("rooted", false));
        registry.register(new StatusDefinition.Soaked("soaked"));
        registry.register(new StatusDefinition.Potion("potion_fixture", NamespacedKey.minecraft("speed")));
        return registry;
    }

    private static Optional<ElementAccrual.Accrual> accrue(String element, DamageOutcome outcome) {
        return ElementAccrual.forHit(elements("fire", "scorch"), statuses(), element,
                HitAccrual.weapon(), outcome);
    }

    // --- THE PAIR. Neither row discriminates alone. ----------------------------------------------

    @Test
    void aNONLETHALFireHitAddsTheShareOfWhatItDEALT() {
        // THE POSITIVE TWIN of the lethal row below, and it exists because "apply was never called"
        // passes just as well when the call is DELETED OUTRIGHT. Same fixture shape, differing only
        // in the victim's remaining health.
        //
        // REWRITTEN 2026-12-20 (the burn pool; was aNONLETHALFireHitAccruesStacksFromWhatLANDEDAndCapsAtWhatWasASKED):
        // Ben, "30% of its damage (after Defense, including crits, not clamped)". The asked amount is no longer read.
        var accrued = accrue("fire", new DamageOutcome(25.0, 75.0)).orElseThrow();

        assertEquals(25.0, accrued.dealt(), EPS, "what LANDED, after Defense");
        assertEquals(0.30, accrued.effectiveShare(), EPS, "the loaded status's share");
        assertEquals(7.5, accrued.added(), EPS, "30% of the 25 dealt");
        assertEquals(6, accrued.ticks(), "120 / 20");
        assertEquals(Scorch.DEFAULT_DURATION_TICKS, accrued.durationTicks(), "the look's window");
        // Mutation: read the share at 0.5 -> 12.5 -> reddens.
    }

    /** THE SHARE AND THE WINDOW ARE THE LOADED FILE'S, NOT THE CONSTANTS (R11). Mutation: read the default -> red. */
    @Test
    void theShareAndTheWindowAreTheLoadedStatuss() {
        var statuses = new StatusRegistry();
        statuses.register(new StatusDefinition.Scorch("scorch", 0.5, 200, io.github.butterflysmp.rpg.core.combat.Ignite.Rules.DEFAULTS));
        var accrued = ElementAccrual.forHit(elements("fire", "scorch"), statuses, "fire", HitAccrual.weapon(),
                new DamageOutcome(25.0, 75.0)).orElseThrow();
        assertEquals(12.5, accrued.added(), EPS);
        assertEquals(10, accrued.ticks());
        assertEquals(200, accrued.durationTicks());
    }

    /** MANA BURN RAISES THE SHARE A SCORCH HIT ADDS (R1), and never Wither's. Mutation: drop the stamp -> red. */
    @Test
    void manaBurnRaisesTheScorchShareOnly() {
        var stamped = HitAccrual.weapon().withScorchStamp(30.0);
        var fire = ElementAccrual.forHit(fireAndWither(), withWithering(), "fire", stamped,
                new DamageOutcome(25.0, 75.0)).orElseThrow();
        assertEquals(0.30 * 1.3, fire.effectiveShare(), EPS);
        var wither = ElementAccrual.forHit(fireAndWither(), withWithering(), "wither", stamped,
                new DamageOutcome(25.0, 75.0)).orElseThrow();
        assertEquals(0.40, wither.effectiveShare(), EPS, "Wither's share is never boosted");
    }

    /**
     * R6's PRICE: a killing fire hit's share is what it would have added, Mana Burn included, scorched or not; a non-fire
     * killing hit adds nothing. Only the BukkitCombatant site can say WHEN it is added (UNGUARDABLE in a unit test,
     * NOT UNGUARDED: the site needs a live entity; the mutations of the piece's report ran on the source).
     */
    @Test
    void aKillingFireHitsShareIsPricedAsANonLethalOnesWouldBe() {
        var hit = HitAccrual.weapon().withScorchStamp(20.0);
        assertEquals(25.0 * 0.30 * 1.2, ElementAccrual.scorchAddedOnKill(fireAndWither(), withWithering(), "fire", hit,
                new DamageOutcome(25.0, 0.0)), EPS);
        assertEquals(0.0, ElementAccrual.scorchAddedOnKill(fireAndWither(), withWithering(), "wither", hit,
                new DamageOutcome(25.0, 0.0)), 0.0, "a wither kill adds to no burn pool of Ignite's");
        assertEquals(0.0, ElementAccrual.scorchAddedOnKill(fireAndWither(), withWithering(), "fire",
                HitAccrual.terminal(), new DamageOutcome(25.0, 0.0)), 0.0, "an INERT blast hit adds nothing");
    }

    @Test
    void aLETHALHitAccruesNOTHINGAtAll() {
        // THE ORDERING INVERSION THIS PREVENTS, measured rather than assumed: CombatantStats.damage
        // publishes its seam event BEFORE returning, and MobDeathSystem.onChange calls setHealth(0)
        // SYNCHRONOUSLY -- which fires removal, which calls scorch().forget(id). Accruing here would
        // register a RepeatingTask AFTER the cleanup meant to cancel it, leaving a map entry and a
        // 160-tick task per lethal fire kill with nothing left to cancel them.
        //
        // It also keeps Ignite's death-gate unambiguous: a killing blow never scorches the target it
        // just killed, so it cannot ignite something that was not already alight.
        //
        // AND SINCE THE 2026-09-09 RULING THIS IS LOAD-BEARING RATHER THAN TIDY. "Any mob that dies
        // while scorched ignites" means that if the killing blow accrued, every fire-weapon kill
        // would grant a first stack to a mob that had none and then detonate it. This skip is the
        // only thing between the ruling and "every emberblade kill explodes".
        assertTrue(accrue("fire", new DamageOutcome(25.0, 0.0)).isEmpty(),
                "a hit that took the target to zero accrues nothing");
        // Mutation: loosen the gate to newCurrent >= 0 -> ONLY THIS ROW reddens.
        // Mutation: delete the accrual call entirely -> ONLY THE ROW ABOVE reddens.
        // That is why both exist: neither alone can tell a broken gate from a missing feature.
    }

    @Test
    void aCombatantALREADYAtZeroAccruesNothingEither() {
        // The predicate is "still standing", NOT "this hit caused the transition" -- and the
        // difference is reachable, because MobDeathSystem.shouldKill excludes players, so a player
        // at zero custom health stays tracked and alive at the floor. A further hit on them reports
        // reachedZero == false while current is still 0. Keyed on the transition, that hit would
        // look like it landed on a live target.
        assertTrue(accrue("fire", new DamageOutcome(4.0, 0.0)).isEmpty(),
                "zero health is zero health, whichever hit put them there");
    }

    // --- The loop guard, witnessed BEHAVIOURALLY ------------------------------------------------


    @Test
    void anINERTHitWEARSItsElementAndAccruesNOTHINGFromIt() {
        // THE LOOP GUARD, AND THIS ROW IS WHY THE RULE IS A NAMED VALUE RATHER THAN AN ABSENCE.
        //
        // While scorch's burn carried NO element, the guard's only witness was behavioural -- "a burn
        // tick accrues no stacks" -- and that row COULD NOT TELL THE GUARD FROM A REGISTRY MISS,
        // because a null element misses the registry anyway. It passed either way, which is the same
        // ambiguity a dead guard has.
        //
        // Here the element is REAL and RESOLVES: "fire" is registered, declares scorch, and the hit
        // is non-lethal and large enough to buy stacks. Every other reason to return empty is
        // excluded, so INERT is the ONLY thing that can produce this observation.
        var elements = elements("fire", "scorch");

        assertTrue(ElementAccrual.forHit(elements, statuses(), "fire",
                        new HitAccrual(AccrualRule.INERT, 0), new DamageOutcome(25.0, 75.0)).isEmpty(),
                "an INERT hit accrues nothing, even though its element resolves and would accrue");

        // THE CONTROL, in the same fixture and differing only in the rule. Without it, "returns
        // empty" would pass against an implementation that never accrues at all.
        assertTrue(ElementAccrual.forHit(elements, statuses(), "fire",
                        new HitAccrual(AccrualRule.ACCRUES, 0), new DamageOutcome(25.0, 75.0)).isPresent(),
                "and the SAME hit accruing is what proves the rule is doing the work");
        // Mutation: ignore the rule (drop the !accrual.accrues() early return) -> the first assertion
        // reddens and the second stays green, which is the pair discriminating.
    }

    @Test
    void theTWOReasonsForNoAccrualAreDIFFERENTFactsWithTheSameOutcome() {
        // Recorded as a row because collapsing them into "the accrual guard" is how one gets deleted.
        //
        //   null element  =  the hit HAS no element      -> fall damage, a thorns reflect, /rpg apply
        //   INERT         =  it HAS one and must not accrue -> scorch's own burn, and nothing else
        //
        // The short applyDamage arities still mean the FIRST, correctly, for every caller they have.
        // Retrofitting INERT onto them would look tidy and would lose the distinction: lava genuinely
        // has no element, and a burn tick genuinely does.
        var elements = elements("fire", "scorch");

        assertTrue(ElementAccrual.forHit(elements, statuses(), null,
                        new HitAccrual(AccrualRule.ACCRUES, 0), new DamageOutcome(25.0, 75.0)).isEmpty(),
                "no element at all -- nothing to accrue, whatever the rule says");
        assertTrue(ElementAccrual.forHit(elements, statuses(), "fire",
                        new HitAccrual(AccrualRule.INERT, 0), new DamageOutcome(25.0, 75.0)).isEmpty(),
                "an element, but forbidden from accruing -- a different fact, same outcome");
    }

    @Test
    void anUnknownElementAccruesNothingRatherThanThrowing() {
        // Boot validation names a dangling element; a hit must not be where it is discovered.
        assertTrue(accrue("plazma", new DamageOutcome(25.0, 75.0)).isEmpty());
    }

    // --- Scope: one status, and only one that can accrue -----------------------------------------

    @Test
    void anElementDeclaringNOStatusAccruesNothing() {
        // Six of the seven shipped elements. Absent means off.
        assertTrue(ElementAccrual.forHit(elements("kinetic", null), statuses(), "kinetic",
                new HitAccrual(AccrualRule.ACCRUES, 0), new DamageOutcome(25.0, 75.0)).isEmpty());
    }

    @Test
    void aNONSTACKINGStatusAccruesNothingEvenThoughItRESOLVES() {
        // applies_status: rooted resolves perfectly -- the file exists, the id is right -- and has
        // no stack count and no duration of its own, so there is nothing to apply.
        // ContentValidator.validateElements NAMES this at boot, which is why this returns empty
        // silently rather than warning per hit.
        for (String id : new String[] {"rooted", "soaked", "potion_fixture"}) {
            assertTrue(ElementAccrual.forHit(elements("nature", id), statuses(), "nature",
                            new HitAccrual(AccrualRule.ACCRUES, 0), new DamageOutcome(25.0, 75.0)).isEmpty(),
                    id + " cannot accrue");
        }
        // Mutation: give the non-Scorch switch arms a scorch application -> all three redden.
    }

    // --- The chip hit, and a hit that lands nothing ----------------------------------------------

    @Test
    void aHitThatLANDSNothingAccruesNothing() {
        // dealt <= 0 is a fully absorbed hit. stacksFor returns 0, and returning empty rather than
        // an Accrual worth 0 matters (since 2026-12-20: a pool addition of 0): the store early-returns on a non-positive
        // count, so a caller could not tell a refused application from an accepted no-op.
        assertTrue(accrue("fire", new DamageOutcome(0.0, 75.0)).isEmpty());
    }

    @Test
    void aCHIPHitStillAddsBecauseAnyLandedFireDamageBurns() {
        // Since the pool (2026-12-20) there is no stack floor to fall through: 1.67 landed adds 30% of 1.67.
        var accrued = accrue("fire", new DamageOutcome(1.67, 18.0)).orElseThrow();
        assertEquals(1.67 * 0.30, accrued.added(), EPS);
    }

    // --- Crit: into the pool, because the share is of what was DEALT ---------------------------------

    @Test
    void aCRITAddsTheShareOfTheCritDamage() {
        // REWRITTEN 2026-12-20 (was aCRITAndANORMALHitOfTheSameBaseCapTheSAMEAndStackDIFFERENTLY, the cap-from-declared
        // ruling). Ben: "after Defense, including crits". A crit doubling the hit doubles what it adds.
        var normal = accrue("fire", new DamageOutcome(20.0, 340.0)).orElseThrow();
        var crit = accrue("fire", new DamageOutcome(40.0, 320.0)).orElseThrow();
        assertEquals(6.0, normal.added(), EPS);
        assertEquals(12.0, crit.added(), EPS);
    }

    // --- accruesScorch: the predicate Ignite's fire-kill clause shares with forHit ---------------

    @Test
    void accruesScorchIsTRUEForAnAccruingHitOfAScorchDeclaringElement() {
        assertTrue(ElementAccrual.accruesScorch(elements("fire", "scorch"), statuses(),
                "fire", AccrualRule.ACCRUES));
    }

    @Test
    void accruesScorchIsFALSEForAnINERTHitOfTheSameElement() {
        // THE ROW THAT KEEPS RULING 2 ALIVE UNDER THE FIRE-KILL CLAUSE, and it is the whole reason
        // the predicate takes the AccrualRule at all.
        //
        // Ignite's blast wears element "fire" -- it must, for the glyph and the effectiveness
        // matrix. So "a fire hit that kills ignites" would mean A BLAST THAT KILLS AN UNSCORCHED MOB
        // IGNITES IT, and the cascade would recruit everything it killed: the terminator becomes
        // "you run out of mobs", which is exactly what INERT was chosen to prevent.
        //
        // The blast passes INERT and every weapon hit passes ACCRUES, so this ONE clause separates
        // them. Same element, same registries, opposite answer.
        assertFalse(ElementAccrual.accruesScorch(elements("fire", "scorch"), statuses(),
                "fire", AccrualRule.INERT),
                "an INERT hit feeds neither accrual nor ignition -- the same job, stated once");
        // Mutation: drop the accrual.accrues() clause -> this reddens, AND the cascade becomes
        // self-recruiting in game. Nothing else in the suite would notice the second half.
    }

    @Test
    void accruesScorchIsFALSEForAnElementThatDeclaresNoStatusOrADIFFERENTOne() {
        assertFalse(ElementAccrual.accruesScorch(elements("kinetic", null), statuses(),
                "kinetic", AccrualRule.ACCRUES), "no applies_status: nothing accrues, nothing ignites");
        assertFalse(ElementAccrual.accruesScorch(elements("nature", "rooted"), statuses(),
                "nature", AccrualRule.ACCRUES),
                "declares a status that is NOT scorch -- resolves perfectly and still does not ignite");
        assertFalse(ElementAccrual.accruesScorch(elements("fire", "scorch"), statuses(),
                "void", AccrualRule.ACCRUES), "an element the registry has never heard of");
        assertFalse(ElementAccrual.accruesScorch(elements("fire", "scorch"), statuses(),
                null, AccrualRule.ACCRUES), "and a hit wearing no element at all");
        // "rooted" is the discriminating case: it EXISTS in the status registry and resolves, so a
        // predicate that merely checked "the element declares something" would pass it. Only the
        // type match rejects it. Mutation: return true for any non-null status -> this reddens.
    }

    @Test
    void forHitAndTheIgniteClauseDifferByTheLETHALGATEAloneAndNothingElse() {
        // THE ANTI-DRIFT ROW. Two call sites ask this question -- forHit for accrual, and
        // BukkitCombatant for Ignite's fire-kill clause -- and the ONLY thing that may differ
        // between them is lethality. Written twice, the copies would be two authorities on what "a
        // fire hit" means and would part company the first time an element gained a status.
        var elements = elements("fire", "scorch");
        var statuses = statuses();

        // Same hit, twice, differing ONLY in whether it left the target standing.
        DamageOutcome survived = new DamageOutcome(25.0, 75.0);
        DamageOutcome killed = new DamageOutcome(25.0, 0.0);

        assertTrue(ElementAccrual.accruesScorch(elements, statuses, "fire", AccrualRule.ACCRUES),
                "the shared predicate says yes -- it does not know about lethality at all");
        assertTrue(ElementAccrual.forHit(elements, statuses, "fire", new HitAccrual(AccrualRule.ACCRUES, 0),
                survived).isPresent(), "and forHit agrees while the target is standing");
        assertTrue(ElementAccrual.forHit(elements, statuses, "fire", new HitAccrual(AccrualRule.ACCRUES, 0),
                killed).isEmpty(), "but refuses the lethal one -- the gate, and only the gate");
        // Ignite's clause is that third line INVERTED, over the same predicate. Mutation: give the
        // predicate its own lethality check -> the first assertion reddens; give forHit its own
        // element check -> nothing reddens here, which is why the extraction is the guard rather
        // than this row.
    }

    // --- WITHER-STATUS: the second accruing kind, and WS2 (no explosion) ----------------------------

    /** Fire -> scorch AND wither -> withering, as shipped, with the two immune types. */
    private static ElementRegistry fireAndWither() {
        var registry = new ElementRegistry();
        registry.register(new ElementDefinition("fire", "fire", Component.text("*"), "scorch"));
        registry.register(new ElementDefinition("wither", "wither", Component.text("x"), "withering"));
        return registry;
    }

    private static StatusRegistry withWithering() {
        var registry = statuses();
        registry.register(new StatusDefinition.Wither("withering",
                java.util.Set.of("wither_skeleton", "wither")));
        return registry;
    }

    /**
     * WS2's UNIT HALF (PLAN-wither.md 4.2): A WITHER HIT IS NEVER A SCORCH HIT, SO IGNITE'S SECOND
     * CLAUSE CANNOT FIRE ON THE WITHERED SHORTBOW'S LETHAL ARROW -- AND FIRE, IN THE SAME REGISTRIES,
     * STILL IS (the control, so the false is not a blind predicate).
     *
     * <p>The lethal outcome is staged on purpose: it is the exact shape Ignite's clause reads
     * ({@code !wasScorched && dealt > 0 && newCurrent <= 0 && accruesScorch}).
     *
     * <p>Mutation: map {@code StatusDefinition.Wither} to {@code DotKind.SCORCH} in
     * {@code ElementAccrual.kindOf} -> the wither assertion reddens, the fire control does not.
     */
    @Test
    void aWitherHitNeverAnswersAccruesScorchAndAFireHitStillDoes() {
        var elements = fireAndWither();
        var statuses = withWithering();

        assertFalse(ElementAccrual.accruesScorch(elements, statuses, "wither", AccrualRule.ACCRUES),
                "wither accrues WITHER, never scorch: a lethal wither arrow does not ignite (WS2, K2)");
        assertTrue(ElementAccrual.accruesScorch(elements, statuses, "fire", AccrualRule.ACCRUES),
                "the control: fire in the same registries still answers true");
    }

    /**
     * A SURVIVING WITHER HIT ACCRUES INTO THE WITHER STORE, AT WITHER'S NUMBERS -- not scorch's.
     *
     * <p>Four numbers that could be swapped for scorch's and would still look plausible: the kind, the share (0.40, not
     * 0.30; Ben, 2026-12-20), the window (200 and five ticks, not 120 and six) and the immune set (empty for scorch).
     *
     * <p>Mutations: read Scorch's share for WITHER in {@code accrue} -> the share reddens. Drop the immune set -> the
     * immunity assertion reddens.
     */
    @Test
    void aSurvivingWitherHitAccruesWitherAtWithersNumbers() {
        var accrued = ElementAccrual.forHit(fireAndWither(), withWithering(), "wither",
                new HitAccrual(AccrualRule.ACCRUES, 0), new DamageOutcome(16.0, 84.0)).orElseThrow();

        assertEquals(ElementAccrual.DotKind.WITHER, accrued.kind(), "the wither store, not scorch's");
        assertEquals(6.4, accrued.added(), EPS, "40% of the 16 dealt");
        assertEquals(200, accrued.durationTicks(), "Q-W3: 200 ticks, not scorch's 120");
        assertEquals(5, accrued.ticks(), "every 40, five times");
        assertTrue(accrued.immune().contains("wither_skeleton"), "Q-W6 travels with the accrual");

        var fire = ElementAccrual.forHit(fireAndWither(), withWithering(), "fire",
                new HitAccrual(AccrualRule.ACCRUES, 0), new DamageOutcome(16.0, 84.0)).orElseThrow();
        assertEquals(ElementAccrual.DotKind.SCORCH, fire.kind(), "the control: fire still feeds scorch");
        assertEquals(Scorch.DEFAULT_DURATION_TICKS, fire.durationTicks());
        assertEquals(4.8, fire.added(), EPS, "30% of 16");
        assertTrue(fire.immune().isEmpty(), "scorch has no immune list");
    }

    /** A LETHAL wither hit accrues nothing, for the same ordering reason as fire's. */
    @Test
    void aLethalWitherHitAccruesNothing() {
        assertTrue(ElementAccrual.forHit(fireAndWither(), withWithering(), "wither",
                new HitAccrual(AccrualRule.ACCRUES, 0), new DamageOutcome(16.0, 0.0)).isEmpty());
    }
}
