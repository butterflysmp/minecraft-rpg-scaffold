package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S6 OF THE SLINGSHOT (the seat's brief, 2026-12-06): each named ammunition effect, decided here and executed in paper.
 * The two READS they reproduce are recorded where each is decided ({@link AmmoImpacts}).
 */
class AmmoImpactsTest {

    // ------------------------------------------------------------------ the egg: vanilla's own chance

    /**
     * READ, {@code ThrownEgg.onHit} on the 26.3 server jar: hatch if {@code nextInt(8) == 0}; then ALWAYS a second roll,
     * {@code nextInt(32) == 0} makes it four; not hatching makes it none. So 1 in 8 hatches one, 1 in 256 hatches four.
     */
    @Test
    void theEggHatchesOnVanillasTwoRolls() {
        assertEquals(1, AmmoImpacts.chicks(0, 5), "hatched, the second roll not 0: one");
        assertEquals(4, AmmoImpacts.chicks(0, 0), "hatched, the second roll 0: four");
        assertEquals(0, AmmoImpacts.chicks(3, 0), "not hatched: none, whatever the second roll");
        assertEquals(0, AmmoImpacts.chicks(7, 9));
        // Over every pair of rolls, exactly vanilla's odds: 32 of the 256 pairs hatch, and one of them hatches four.
        int one = 0, four = 0;
        for (int a = 0; a < 8; a++) {
            for (int b = 0; b < 32; b++) {
                int n = AmmoImpacts.chicks(a, b);
                if (n == 1) one++;
                if (n == 4) four++;
            }
        }
        assertEquals(31, one);
        assertEquals(1, four);
    }

    // ------------------------------------------------------------------ the dye: a hand-held dye's checks

    @Test
    void aDyesColourIsItsMaterialsName() {
        assertEquals("light_blue", AmmoImpacts.dyeColor("light_blue_dye"));
        assertEquals("red", AmmoImpacts.dyeColor("minecraft:red_dye"));
        assertEquals(null, AmmoImpacts.dyeColor("iron_nugget"), "not a dye: no colour");
    }

    /**
     * READ, {@code DyeItem.interactLivingEntity} on the 26.3 server jar: a sheep, alive, not sheared, holding a different
     * colour. Then {@code SheepDyeWoolEvent} (cancellable; the colour is the event's) and the dye-use sound.
     */
    @Test
    void aSheepIsDyedOnlyWhenAHandHeldDyeWouldDyeIt() {
        assertTrue(AmmoImpacts.dyes(true, false, "white", "red"));
        assertFalse(AmmoImpacts.dyes(false, false, "white", "red"), "dead");
        assertFalse(AmmoImpacts.dyes(true, true, "white", "red"), "sheared");
        assertFalse(AmmoImpacts.dyes(true, false, "red", "red"), "already that colour");
        assertFalse(AmmoImpacts.dyes(true, false, "white", null), "not a dye");
    }

    // ------------------------------------------------------------------ what a shot carries

    private static final List<EffectSpec> AUTHORED = List.of(new EffectSpec.WeaponDamage("kinetic"),
            new EffectSpec.Knockback(0.1));

    private static AmmoDefinition ammo(double damage, AmmoEffect effect) {
        return new AmmoDefinition("a", List.of("red_dye"), Rarity.COMMON, damage, 1.0, 0, Optional.ofNullable(effect), false);
    }

    /** S6: damage 0 is NO damage event, no knockback: every targeted effect is dropped; the impact effect stays. */
    @Test
    void aShotOfNoDamageCarriesNoTargetedEffect() {
        SlingshotShot dye = SlingshotShot.of(ammo(0, AmmoEffect.DYE_SHEEP), "red_dye", 1.0, 3.0, 100);
        assertEquals(List.of(new EffectSpec.AmmoImpact(AmmoEffect.DYE_SHEEP, "red_dye")), dye.onHit(AUTHORED));
    }

    @Test
    void aShotWithDamageKeepsItsEffectsAndAddsItsImpact() {
        SlingshotShot egg = SlingshotShot.of(ammo(3, AmmoEffect.HATCH_CHICKEN), "egg", 1.0, 3.0, 100);
        assertEquals(List.of(new EffectSpec.WeaponDamage("kinetic"), new EffectSpec.Knockback(0.1),
                new EffectSpec.AmmoImpact(AmmoEffect.HATCH_CHICKEN, "egg")), egg.onHit(AUTHORED));
        SlingshotShot plain = SlingshotShot.of(ammo(8, null), "iron_nugget", 1.0, 3.0, 100);
        assertEquals(AUTHORED, plain.onHit(AUTHORED), "no effect: the authored list, unchanged");
    }
}
