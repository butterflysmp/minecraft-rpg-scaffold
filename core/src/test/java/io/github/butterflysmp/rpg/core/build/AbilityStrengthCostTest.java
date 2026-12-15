package io.github.butterflysmp.rpg.core.build;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * B1 (the seat's groundwork brief, 2026-12-15; ST5 widened): an ability of the stone may cost Strength ONLY IF at least one
 * pool offers it AND every pool that offers it is class: melee. Ben: "This bar is Melee exclusive." Fixtures only (B3).
 */
class AbilityStrengthCostTest {

    private static PoolDefinition pool(String classId, String element, String ultimate, String... actives) {
        return new PoolDefinition(new CellKey(classId, element), classId + " " + element, List.of(ultimate),
                List.of(actives), new Loadout(ultimate, actives[0], actives[1]));
    }

    private static final PoolDefinition MELEE_FIRE = pool("melee", "fire", "the_ult", "a", "b");
    private static final PoolDefinition MELEE_WATER = pool("melee", "water", "the_ult", "a", "b");
    private static final PoolDefinition RANGER_FIRE = pool("ranger", "fire", "the_ult", "a", "b");
    private static final PoolDefinition MAGE_FIRE = pool("mage", "fire", "other_ult", "a", "b");

    @Test
    void b1_offeredOnlyByMeleePoolsIsAccepted() {
        assertEquals(Optional.empty(), AbilityStrengthCost.refusal("the_ult", List.of(MELEE_FIRE, MELEE_WATER, MAGE_FIRE)));
        assertEquals(Optional.empty(), AbilityStrengthCost.refusal("a", List.of(MELEE_FIRE)), "an active too");
    }

    /** B1: one non-melee pool among melee ones refuses it, naming the ability and that pool. */
    @Test
    void b1_offeredAlsoByANonMeleePoolIsRefusedNamingThePool() {
        assertEquals(Optional.of("ability 'the_ult' costs strength, which only a Melee ability may (ST5): pool ranger/fire"
                        + " offers it and is not class: melee"),
                AbilityStrengthCost.refusal("the_ult", List.of(MELEE_FIRE, RANGER_FIRE, MELEE_WATER)));
    }

    /** B1: the FIRST pool that is not melee is the one named. */
    @Test
    void b1_theFirstNonMeleePoolIsNamed() {
        PoolDefinition mageToo = pool("mage", "water", "the_ult", "a", "b");
        assertEquals(Optional.of("ability 'the_ult' costs strength, which only a Melee ability may (ST5): pool mage/water"
                        + " offers it and is not class: melee"),
                AbilityStrengthCost.refusal("the_ult", List.of(MELEE_FIRE, mageToo, RANGER_FIRE)));
    }

    /** B1: offered by no pool at all, it is refused, and says so. */
    @Test
    void b1_offeredByNoPoolIsRefused() {
        assertEquals(Optional.of("ability 'nowhere' costs strength, which only a Melee ability may (ST5): no pool offers it"),
                AbilityStrengthCost.refusal("nowhere", List.of(MELEE_FIRE, RANGER_FIRE)));
        assertEquals(Optional.of("ability 'nowhere' costs strength, which only a Melee ability may (ST5): no pool offers it"),
                AbilityStrengthCost.refusal("nowhere", List.of()));
    }
}
