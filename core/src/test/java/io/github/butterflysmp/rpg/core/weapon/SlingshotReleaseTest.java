package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * S4 AND S5 OF THE SLINGSHOT (the seat's brief, 2026-12-06): what a release does, and what the shot it fires is.
 *
 * <p>F14 (a): fires on release at {@code wind_ticks} held or more; nothing below, and then nothing is consumed. Ben, on
 * a release before the wind-up: "no shot at all". The wind-up is checked FIRST, so a short twitch with no ammunition is
 * silent rather than a notice about ammunition (the bow's own order, {@code DrawRelease}).
 */
class SlingshotReleaseTest {

    private static final AmmoDefinition IRON = new AmmoDefinition("iron_nugget", List.of("iron_nugget"), Rarity.COMMON,
            8, 1.00, 0, Optional.empty(), false);
    private static final AmmoDefinition GOLD = new AmmoDefinition("gold_nugget", List.of("gold_nugget"), Rarity.COMMON,
            12, 0.75, 0, Optional.empty(), false);
    private static final AmmoDefinition AMETHYST = new AmmoDefinition("amethyst_shard", List.of("amethyst_shard"),
            Rarity.COMMON, 9, 1.25, 0.10, Optional.empty(), false);
    private static final Optional<AmmoPick.Picked> IRON_AT_3 = Optional.of(new AmmoPick.Picked(3, IRON));

    @Test
    void belowTheWindUpNothingFires_withOrWithoutAmmunition() {
        assertEquals(new SlingshotRelease.Nothing(SlingshotRelease.Reason.BELOW_WIND), SlingshotRelease.decide(11, 12, IRON_AT_3));
        assertEquals(new SlingshotRelease.Nothing(SlingshotRelease.Reason.BELOW_WIND), SlingshotRelease.decide(0, 12, IRON_AT_3));
        assertEquals(new SlingshotRelease.Nothing(SlingshotRelease.Reason.BELOW_WIND),
                SlingshotRelease.decide(11, 12, Optional.empty()), "silent: the wind-up is checked before the ammunition");
    }

    @Test
    void atOrAboveTheWindUpItFiresThePickedAmmunition() {
        assertEquals(new SlingshotRelease.Shot(IRON_AT_3.get()), SlingshotRelease.decide(12, 12, IRON_AT_3));
        assertEquals(new SlingshotRelease.Shot(IRON_AT_3.get()), SlingshotRelease.decide(63, 12, IRON_AT_3),
                "held long past the wind-up is the same whole shot: no force curve");
    }

    @Test
    void atTheWindUpWithNoAmmunitionNothingFires_andTheReasonSaysSo() {
        assertEquals(new SlingshotRelease.Nothing(SlingshotRelease.Reason.NO_AMMO), SlingshotRelease.decide(12, 12, Optional.empty()));
    }

    /**
     * S5, the seat's reading of Ben (which he has seen): speed = the slingshot's authored unit x the ammunition's power x
     * the plain Bow's full-force speed; the amount the ammunition adds is its damage scaled by the weapon's gear score,
     * as the slingshot's own base is ({@code GearScore.scaledDamage}); its crit chance is added to this shot only.
     */
    @Test
    void theShotIsTheAmmunitionsPowerTimesTheBowsSpeed_andItsDamageScaledByTheScore() {
        SlingshotShot iron = SlingshotShot.of(IRON, "iron_nugget", 1.0, 3.0, 100);
        assertEquals(new SlingshotShot(3.0, 8.0, 0.0, "iron_nugget"), iron);
        SlingshotShot gold = SlingshotShot.of(GOLD, "gold_nugget", 1.0, 3.0, 100);
        assertEquals(new SlingshotShot(2.25, 12.0, 0.0, "gold_nugget"), gold);
        SlingshotShot amethyst = SlingshotShot.of(AMETHYST, "amethyst_shard", 1.0, 3.0, 150);
        assertEquals(new SlingshotShot(3.75, 13.5, 0.10, "amethyst_shard"), amethyst, "9 at score 150 is 13.5");
        // The authored unit scales every ammunition alike; 1.0 is the seat's reading.
        assertEquals(6.0, SlingshotShot.of(IRON, "iron_nugget", 2.0, 3.0, 100).speed());
    }

    /** The item the shot wears is the picked stack's own material (a red dye flies red), not the entry's first. */
    @Test
    void theShotWearsThePickedItemsOwnMaterial() {
        AmmoDefinition dye = new AmmoDefinition("dye", List.of("white_dye", "red_dye"), Rarity.COMMON, 0, 1.0, 0,
                Optional.of(AmmoEffect.DYE_SHEEP), true);
        assertEquals("red_dye", SlingshotShot.of(dye, "minecraft:red_dye", 1.0, 3.0, 100).item());
    }

    /** The projectile the shot flies: the authored cast, at the shot's speed and wearing its item; nothing else moves. */
    @Test
    void theCastKeepsEveryAuthoredFieldButTheSpeedAndTheItem() {
        CastSpec.Projectile authored = new CastSpec.Projectile(1.0, 0.05, 120, null, null, null, null, null, 0, null, 0.0,
                null, 0.99);
        CastSpec.Projectile flown = SlingshotShot.of(GOLD, "gold_nugget", 1.0, 3.0, 100).cast(authored);
        assertEquals(new CastSpec.Projectile(2.25, 0.05, 120, null, "gold_nugget", null, null, null, 0, null, 0.0, null, 0.99),
                flown);
    }
}
