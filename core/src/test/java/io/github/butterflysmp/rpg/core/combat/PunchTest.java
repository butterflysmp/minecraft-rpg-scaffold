package io.github.butterflysmp.rpg.core.combat;

import org.junit.jupiter.api.Test;

import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The seat's P6 (2026-12-12): the punch decision, one row per kind of hand. Ben, 2026-12-12: "Yes punching should do 5".
 * The 5 itself is content's ({@code world_damage.yml}, held by {@code WorldDamageLoaderTest}); these rows hand in 5.0
 * as the authored value and a second, different value so a row cannot pass on a coincidence.
 */
class PunchTest {

    private static final OptionalDouble FIVE = OptionalDouble.of(5.0);
    private static final OptionalDouble SEVEN = OptionalDouble.of(7.0);

    @Test
    void anEmptyHandPunchesForTheAuthoredAmount() {
        assertEquals(Punch.Outcome.PUNCH, Punch.decide(new Punch.Held.Nothing()));
        assertEquals(5.0, Punch.damage(new Punch.Held.Nothing(), FIVE).orElseThrow(), 0.0);
        assertEquals(7.0, Punch.damage(new Punch.Held.Nothing(), SEVEN).orElseThrow(), 0.0, "the authored value, not a 5 of its own");
    }

    @Test
    void aToolOfOursPunches() {
        assertEquals(Punch.Outcome.PUNCH, Punch.decide(new Punch.Held.Tool("iron_pickaxe")));
        assertEquals(5.0, Punch.damage(new Punch.Held.Tool("iron_axe"), FIVE).orElseThrow(), 0.0);
    }

    @Test
    void anUntaggedItemPunches() {
        assertEquals(Punch.Outcome.PUNCH, Punch.decide(new Punch.Held.Untagged()));
        assertEquals(5.0, Punch.damage(new Punch.Held.Untagged(), FIVE).orElseThrow(), 0.0);
    }

    @Test
    void aMeleeWeaponOfOursIsNotAPunch() {
        Punch.Held club = new Punch.Held.Weapon("bone_club", false, true);
        assertEquals(Punch.Outcome.WEAPON_SWING, Punch.decide(club));
        assertTrue(Punch.damage(club, FIVE).isEmpty());
    }

    /** P1: a staff and a bow of ours have no melee trigger. They deal nothing, as before. */
    @Test
    void aStaffAndABowOfOursAreNotAPunch() {
        for (String id : new String[] {"lapis_staff", "bow"}) {
            Punch.Held held = new Punch.Held.Weapon(id, false, false);
            assertEquals(Punch.Outcome.NOTHING, Punch.decide(held), id);
            assertTrue(Punch.damage(held, FIVE).isEmpty(), id);
        }
    }

    @Test
    void aBrokenWeaponIsNotAPunch() {
        for (boolean melee : new boolean[] {true, false}) {
            Punch.Held held = new Punch.Held.Weapon("iron_sword", true, melee);
            assertEquals(Punch.Outcome.NOTHING, Punch.decide(held), "melee trigger " + melee);
            assertTrue(Punch.damage(held, FIVE).isEmpty());
        }
    }

    /** A weapon id that names no loaded weapon (a deleted dev weapon) has no melee trigger: not a punch. */
    @Test
    void anUnknownWeaponIdIsNotAPunch() {
        assertEquals(Punch.Outcome.NOTHING, Punch.decide(new Punch.Held.Weapon("hunters_bow", false, false)));
    }

    /** The trace line a punch prints under /rpg mobtrace: the PLAYERHIT shape, source punch, no element, no crit. */
    @Test
    void aPunchTracesAsAPlayerhitLine() {
        java.util.UUID a = new java.util.UUID(0, 1);
        java.util.UUID v = new java.util.UUID(0, 2);
        assertEquals("PLAYERHIT caster=" + a + " source=punch target=" + v + " zombie element=null sent=5.000 crit=false"
                + " triggerScore=100", Punch.traced(a, v, 5.0).line("zombie"));
    }

    /** A refused or absent content value: a punch deals nothing, as before 2026-12-12. */
    @Test
    void noLoadedPunchDamageMeansNothing() {
        assertTrue(Punch.damage(new Punch.Held.Nothing(), OptionalDouble.empty()).isEmpty());
    }
}
