package io.github.butterflysmp.rpg.paper.adapter;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.combat.ProjectileFlight;
import io.github.butterflysmp.rpg.core.mob.MobHostility;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-homing-aim's figures, EXECUTED (never derived): the HOMING line's aimY, feetY and height for each body as the
 * server will print them, the band each hitY is predicted in, the two damage sums, the bodies and the probes' distances.
 *
 * <p><b>THE HEIGHTS ARE THE SERVER'S FLOATS, WIDENED AS ITS BOX WIDENS THEM.</b> READ (javap, the pinned 26.1.2 jar): a
 * zombie is {@code sized(0.6f, 1.95f)}, a baby zombie {@code scalable(0.49f, 0.99f)}. <b>ON 26.3 THE BABY IS 0.98</b>
 * (READ, javap, {@code Zombie.<clinit>} of the 26.3 server jar, 2026-12-04: {@code BABY_DIMENSIONS = scalable(0.49f,
 * 0.98f)}, eye height 0.775 unchanged; was 0.99 on 26.1.2), so the baby's figures below are 26.3's, re-executed here:
 * {@code height=0.980}, aimY 201.490, the band 201.2450 to 201.980 (were 0.990, 201.495, 201.2475 and 201.990, the
 * geometry GATE-homing-aim HA3 was predicted and read on; that frozen gate carries a dated note). The bounding box is built from the
 * feet at {@code y} to {@code y + height} in doubles (INFERRED from {@code EntityDimensions.makeBoundingBox}), and
 * {@code BoundingBox.getHeight} is {@code maxY - minY}: so the height the snapshot carries is {@code (y + (double) h) - y},
 * which is executed here at the pad's y, 201.0 (the boot of 32238adb: {@code PAD stood at=104.50 201.00 -3.50}).
 */
class HomingAimGateArithmeticTest {

    private static final double FEET = 201.0;

    private static String f3(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    /** The height a body standing at the pad's y carries: its box's maxY - minY. */
    private static double boxHeight(float h) {
        return (FEET + (double) h) - FEET;
    }

    private static CombatantSnapshot body(float h) {
        return new CombatantSnapshot(UUID.randomUUID(), new Vec3(120.5, FEET, 0.5), 1.74, true, MobHostility.Side.MOB, 1.0,
                0.0, 0.0, 0.0, 1.0, 0.0, 0.0, false, 1500.0, boxHeight(h));
    }

    /** The HOMING line's three body fields, as printed; hitY and tick are the boot's. */
    private static String fields(CombatantSnapshot s) {
        String line = ProjectileFlight.homingHitLine("<him>", "zombie", s.bodyAimPoint().y(), s.position().y(),
                s.bodyHeight(), 0.0, 0);
        return line.substring(line.indexOf("aimY="), line.indexOf(" hitY="));
    }

    @Test
    void theHomingLinesBodyFields() {
        assertEquals("aimY=201.975 feetY=201.000 height=1.950", fields(body(1.95f)), "HA1 h, HA2 l, HA4 p, HA5 w: a zombie");
        assertEquals("aimY=201.490 feetY=201.000 height=0.980", fields(body(0.98f)), "HA3 b: a baby zombie");
        assertEquals(0.5, CombatantSnapshot.AIM_FRACTION, "the seat's placeholder");
    }

    /** The band: hitY above feet + height/4 (nearer the middle than the feet) and at most the top of the box. */
    @Test
    void theBands() {
        assertEquals("201.4875", String.format(Locale.ROOT, "%.4f", FEET + boxHeight(1.95f) / 4), "a zombie's lower edge, exclusive");
        assertEquals("202.950", f3(FEET + boxHeight(1.95f)), "a zombie's top, inclusive");
        assertEquals("201.2450", String.format(Locale.ROOT, "%.4f", FEET + boxHeight(0.98f) / 4), "a baby's lower edge, exclusive");
        assertEquals("201.980", f3(FEET + boxHeight(0.98f)), "a baby's top, inclusive");
        // The fixture's figures (HomingAimPointTest.theGatesFlights, the same geometry at y 0) sit inside them:
        assertTrue(FEET + 1.023 > FEET + boxHeight(1.95f) / 4 && FEET + 1.023 <= FEET + boxHeight(1.95f), "HA1's 1.023 above the feet");
        assertTrue(FEET + 0.564 > FEET + boxHeight(0.98f) / 4 && FEET + 0.564 <= FEET + boxHeight(0.98f), "HA3's 0.564");
        // CONTROL: the feet-aim figure of that test (0.121 above the feet) is OUTSIDE the zombie band.
        assertTrue(FEET + 0.121 <= FEET + boxHeight(1.95f) / 4, "the old aim's hit would fail the band");
    }

    @Test
    void theSums() {
        assertEquals(0.0, LevelBonus.at(1).weaponDamage(), 1e-9, "level 1 adds no weapon damage");
        double shot = HitDamage.dealt(HitDamage.hitBase(GearScore.scaledDamage(38, 100), 0.0, LevelBonus.at(1).weaponDamage()),
                1.0, Crit.NO_CRIT);
        assertEquals("38.000", f3(shot), "the Repeater: (38 x 100/100) x 1 + 0 + 0, x 1 x 1");
        double lantern = HitDamage.dealt(HitDamage.hitBase(GearScore.scaledDamage(45, 100), 0.0, LevelBonus.at(1).weaponDamage()),
                1.0, Crit.NO_CRIT);
        assertEquals("45.000", f3(lantern), "the Lantern: (45 x 100/100) x 1 + 0 + 0, x 1 x 1");
        assertEquals("1500.000", f3(MobScaling.maxHealth(300.0, false, true, 100)), "every zombie, the baby included");
        assertEquals("50.000", f3(MobScaling.maxHealth(10.0, false, false, 100)), "the cow");
        assertEquals("1462.000", f3(1500.0 - shot), "one Repeater shot");
        assertEquals("1348.000", f3(1500.0 - 4 * shot), "HA5: four");
    }

    /** PROBE's d=, his feet to the body's, flat: the offsets of the coordinate table. */
    @Test
    void theProbesDistances() {
        assertEquals("16.492", f3(Math.hypot(16, 4)), "h, b, p");
        assertEquals("12.649", f3(Math.hypot(12, 4)), "l");
        assertEquals("18.358", f3(Math.hypot(16, 9)), "m");
        assertEquals("6.708", f3(Math.hypot(6, 3)), "c");
        assertEquals("14.560", f3(Math.hypot(14, 4)), "w");
    }
}
