package io.github.butterflysmp.rpg.core.build;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The Build footer's two halves: the ELEMENT is the thing's own, handed in (Ben, 2026-12-21: "Make it read as Kinetic");
 * the CLASS is the one class every pool listing the thing in its role shares, else left out (the seat's amendment 1,
 * ruling 3). The whole shipped table is {@code BuildLoreTest}'s, in paper, where the YAML loads.
 */
class BuildFooterTest {

    private static PoolDefinition pool(String classId, String elementId, String ultimate, List<String> actives,
                                       List<String> fragments, List<String> aspects) {
        return new PoolDefinition(new CellKey(classId, elementId), classId, List.of(ultimate), actives,
                new Loadout(ultimate, actives.get(0), actives.get(1)), fragments, aspects);
    }

    private static final List<PoolDefinition> POOLS = List.of(
            pool("mage", "fire", "smolder", List.of("shatter_step", "purify"), List.of("vigor", "ember"), List.of("second_step")),
            pool("mage", "nature", "nat_ult", List.of("shatter_step", "nat_b"), List.of("vigor"), List.of("second_step")),
            pool("melee", "fire", "fire_ult", List.of("purify", "lunge"), List.of("vigor", "ember"), List.of("thrash")));

    @Test
    void oneClassKeepsTheClassAndTheElementIsTheThingsOwn() {
        assertEquals(new BuildFooter("mage", "fire", BuildFooter.Kind.ULTIMATE),
                BuildFooter.of(BuildFooter.Kind.ULTIMATE, "smolder", "fire", POOLS));
        // shatter_step sits in two mage cells of two elements: the class is shared, the element is its own.
        assertEquals(new BuildFooter("mage", "kinetic", BuildFooter.Kind.ACTIVE),
                BuildFooter.of(BuildFooter.Kind.ACTIVE, "shatter_step", "kinetic", POOLS));
    }

    @Test
    void theCellsElementIsNeverUsed() {
        // nat_ult is listed only by the NATURE mage pool; its own element is handed in, and that is what is kept.
        assertEquals(new BuildFooter("mage", "void", BuildFooter.Kind.ULTIMATE),
                BuildFooter.of(BuildFooter.Kind.ULTIMATE, "nat_ult", "void", POOLS));
    }

    @Test
    void manyClassesDropTheClass() {
        assertEquals(new BuildFooter(null, "fire", BuildFooter.Kind.ACTIVE),
                BuildFooter.of(BuildFooter.Kind.ACTIVE, "purify", "fire", POOLS));
        // The control: the same id over the mage pools alone keeps its class.
        assertEquals(new BuildFooter("mage", "fire", BuildFooter.Kind.ACTIVE),
                BuildFooter.of(BuildFooter.Kind.ACTIVE, "purify", "fire", POOLS.subList(0, 1)));
    }

    @Test
    void aFragmentWithNoElementCanBeTheKindAlone() {
        assertEquals(new BuildFooter(null, null, BuildFooter.Kind.FRAGMENT),
                BuildFooter.of(BuildFooter.Kind.FRAGMENT, "vigor", null, POOLS));
        assertEquals(new BuildFooter("mage", null, BuildFooter.Kind.FRAGMENT),
                BuildFooter.of(BuildFooter.Kind.FRAGMENT, "vigor", null, POOLS.subList(0, 2)));
    }

    @Test
    void anAspectReadsThePoolsAspectsList() {
        assertEquals(new BuildFooter("mage", "kinetic", BuildFooter.Kind.ASPECT),
                BuildFooter.of(BuildFooter.Kind.ASPECT, "second_step", "kinetic", POOLS));
        List<PoolDefinition> more = new ArrayList<>(POOLS);
        more.add(pool("ranger", "void", "v_ult", List.of("a", "b"), List.of(), List.of("second_step")));
        assertEquals(new BuildFooter(null, "kinetic", BuildFooter.Kind.ASPECT),
                BuildFooter.of(BuildFooter.Kind.ASPECT, "second_step", "kinetic", more));
    }

    /**
     * Ben, of Time Bomb, 2026-12-22: "It is fire". An aspect's bottom line takes its OWN element when its file declares one,
     * else the element of the ability it changes (SEAT PLACEHOLDER 2026-12-22, OPEN FOR BEN).
     */
    @Test
    void anAspectsOwnElementWinsAndItsTargetsIsTheFallback() {
        AspectDefinition own = new AspectDefinition("time_bomb", "Time Bomb", List.of(), "levitate", List.of(), List.of(),
                List.of(), null, null, List.of(), List.of(new io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Visual(
                        "solar_detonation")), "fire");
        assertEquals("fire", own.footerElement("kinetic"), "the aspect's own element, over its target's");
        assertEquals("fire", own.footerElement(null), "its own, with no target element known");
        AspectDefinition none = new AspectDefinition("thrash", "Thrash", List.of(), "sunder", List.of(), List.of(), List.of(),
                null, null, List.of(new io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Visual("x")), List.of());
        assertEquals(null, none.element(), "CONTROL: the old constructor declares none");
        assertEquals("kinetic", none.footerElement("kinetic"), "no element of its own: its target's, as before");
        assertEquals(null, none.footerElement(null), "neither known: none");
        AspectDefinition blank = new AspectDefinition("b", "B", List.of(), "sunder", List.of(), List.of(), List.of(),
                null, null, List.of(new io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Visual("x")), List.of(), " ");
        assertEquals("kinetic", blank.footerElement("kinetic"), "a blank element is none");
    }

    @Test
    void theRoleDecidesWhichListIsRead() {
        // smolder is listed only as an ultimate: as an ACTIVE no pool lists it, so no class is true of it.
        assertEquals(new BuildFooter(null, "fire", BuildFooter.Kind.ACTIVE),
                BuildFooter.of(BuildFooter.Kind.ACTIVE, "smolder", "fire", POOLS));
    }

    @Test
    void theKindWords() {
        assertEquals("Ultimate", BuildFooter.Kind.ULTIMATE.word());
        assertEquals("Active", BuildFooter.Kind.ACTIVE.word());
        assertEquals("Aspect", BuildFooter.Kind.ASPECT.word());
        assertEquals("Fragment", BuildFooter.Kind.FRAGMENT.word());
    }
}
