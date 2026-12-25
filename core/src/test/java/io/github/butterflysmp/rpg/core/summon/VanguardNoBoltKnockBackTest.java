package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.summon.SummonVanguard.Stance;
import io.github.butterflysmp.rpg.core.weapon.SummonLoreLines;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE VANGUARD'S TWO OPTIONAL THINGS (the Overgrown Totem's brief, 2026-12-23, K1 and K2): a vanguard may author no bolt at
 * all, and its melee hit may also push the mob away. {@link SummonVanguardTest} holds the vanguard with a bolt and no
 * push, unchanged; its {@code V} is the control here.
 */
class VanguardNoBoltKnockBackTest {

    private static final SummonDefinition.Vanguard WITH_BOLT = SummonVanguardTest.V;

    private static SummonDefinition.Vanguard vanguard(Optional<SummonDefinition.VanguardBolt> bolt, OptionalDouble knockBack) {
        return new SummonDefinition.Vanguard(8, 12, 14, 6, 20, bolt, 30, 32, 24, 100, 0.4, knockBack);
    }

    private static final SummonDefinition.Vanguard NO_BOLT = vanguard(Optional.empty(), OptionalDouble.of(0.25));

    private static SummonDefinition def(SummonDefinition.Vanguard v) {
        return new SummonDefinition("g", "iron_golem", "n", 200, 25, OptionalDouble.of(0.5), v);
    }

    /** Every tick a bolt is planned over a minute, screening a mob it can see at 15 blocks. */
    private static List<Long> bolts(SummonDefinition.Vanguard v) {
        List<Long> fired = new ArrayList<>();
        long last = SummonVanguard.NEVER;
        for (long t = 1; t <= 1200; t++) {
            if (SummonVanguard.bolt(v, Stance.SCREEN, 15, true, last, t)) {
                fired.add(t);
                last = t;
            }
        }
        return fired;
    }

    /** K1: no bolt is planned over a minute in which the same goal's question plans twenty for the vanguard with one. */
    @Test
    void aVanguardWithNoBoltPlansNone_whereOneWithABoltPlansTwenty() {
        assertEquals(20, bolts(WITH_BOLT).size(), "POSITIVE CONTROL");
        assertEquals(List.of(), bolts(NO_BOLT));
    }

    /** K1: it still holds its three stances and still strikes, on its own cadence. */
    @Test
    void aVanguardWithNoBoltStillStrikes() {
        def(NO_BOLT);
        assertTrue(SummonVanguard.melee(NO_BOLT, Stance.CHARGE, 1.5, 0, 30));
        assertFalse(SummonVanguard.melee(NO_BOLT, Stance.CHARGE, 1.5, 0, 29));
        assertEquals(Stance.SCREEN, SummonVanguard.stance(NO_BOLT, Vec3.ZERO,
                Optional.of(new SummonVanguard.Target(new UUID(1, 1), new Vec3(15, 0, 0), false)), Stance.IDLE, Optional.empty()));
    }

    /** K1: asking a vanguard with no bolt for a bolt's figure is a wiring defect, and throws rather than answering 0. */
    @Test
    void askingForTheBoltItDoesNotHave_throws() {
        SummonStore.Summon s = SummonStore.Summon.cast(new UUID(1, 1), "w", new UUID(1, 2), def(NO_BOLT), 100, "kinetic");
        for (Runnable ask : List.<Runnable>of(NO_BOLT::boltRange, NO_BOLT::boltSpeed, NO_BOLT::boltEveryTicks, NO_BOLT::boltFraction,
                NO_BOLT::boltTrail, NO_BOLT::shotVisual, NO_BOLT::boltLifetimeTicks, () -> SummonVanguard.boltAmount(NO_BOLT, s))) {
            assertEquals("this vanguard has no bolt", assertThrows(IllegalStateException.class, ask::run).getMessage());
        }
    }

    /** K1: the tooltip speaks of no bolt when there is none. */
    @Test
    void theTooltipHasNoBoltLineWithoutABolt() {
        assertEquals(List.of("Summon Health: 200", "Summon Damage: 25", "Attack Speed: 1.5s"),
                SummonLoreLines.stats(def(NO_BOLT), 100, SummonEnchants.AtCast.NONE).stream().map(r -> r.label() + r.value()).toList());
        assertEquals(5, SummonLoreLines.stats(def(WITH_BOLT), 100, SummonEnchants.AtCast.NONE).size(), "CONTROL: two bolt lines more");
    }

    /** The constructor every vanguard was made by before 2026-12-23 is a vanguard with that bolt and no push. */
    @Test
    void theOldConstructorIsABoltAndNoPush() {
        assertEquals(Optional.of(new SummonDefinition.VanguardBolt(20, 1.2, 60, 0.5, "mini_golem_bolt_trail", "mini_golem_shot")),
                WITH_BOLT.bolt());
        assertEquals(OptionalDouble.empty(), WITH_BOLT.knockBack());
        assertEquals(20, WITH_BOLT.boltRange());
        assertEquals(1.2, WITH_BOLT.boltSpeed());
        assertEquals(60, WITH_BOLT.boltEveryTicks());
        assertEquals(0.5, WITH_BOLT.boltFraction());
        assertEquals("mini_golem_bolt_trail", WITH_BOLT.boltTrail());
        assertEquals("mini_golem_shot", WITH_BOLT.shotVisual());
    }

    // ------------------------------------------------------------------------------------------------ the push (K2)

    /** K2: level, a unit long, from the golem toward the mob and so away from it, whatever their heights. */
    @Test
    void thePushIsLevelAndAwayFromTheGolem() {
        Vec3 golem = new Vec3(10, 64, -3);
        assertEquals(Optional.of(new Vec3(1, 0, 0)), SummonVanguard.knockBackDirection(NO_BOLT, golem, new Vec3(11.5, 64, -3)));
        assertEquals(Optional.of(new Vec3(-1, 0, 0)), SummonVanguard.knockBackDirection(NO_BOLT, golem, new Vec3(9, 66, -3)),
                "the mob's height adds nothing upward");
        Vec3 slant = SummonVanguard.knockBackDirection(NO_BOLT, golem, new Vec3(13, 64, 1)).orElseThrow();
        assertEquals(0.6, slant.x(), 1e-12);
        assertEquals(0.0, slant.y(), 0.0);
        assertEquals(0.8, slant.z(), 1e-12);
    }

    /** K2: none authored, no push; and a mob exactly above or inside the golem has no "away". */
    @Test
    void noPushWhenNoneIsAuthored_orThereIsNoAway() {
        assertEquals(Optional.empty(), SummonVanguard.knockBackDirection(WITH_BOLT, Vec3.ZERO, new Vec3(1, 0, 0)));
        assertEquals(Optional.empty(), SummonVanguard.knockBackDirection(NO_BOLT, Vec3.ZERO, new Vec3(0, 2, 0)));
    }

    @Test
    void theDefinitionRefusesABadPushOrABadBolt() {
        def(NO_BOLT);   // control
        for (double bad : new double[] {0, -0.1, Double.NaN}) {
            assertEquals("summon 'g' knock_back must be more than 0, was " + bad, assertThrows(IllegalArgumentException.class,
                    () -> def(vanguard(Optional.empty(), OptionalDouble.of(bad)))).getMessage());
        }
        assertEquals("summon 'g' names no shot_visual", assertThrows(IllegalArgumentException.class, () -> def(vanguard(
                Optional.of(new SummonDefinition.VanguardBolt(20, 1.2, 60, 0.5, "t", " ")), OptionalDouble.empty()))).getMessage());
        assertThrows(IllegalArgumentException.class, () -> def(vanguard(null, OptionalDouble.empty())));
        assertThrows(IllegalArgumentException.class, () -> def(vanguard(Optional.empty(), null)));
    }

    /** K2: its own line. The knock-up's line is unchanged ({@code SummonVanguardTest} pins it whole). */
    @Test
    void thePushHasItsOwnTraceLine() {
        SummonStore.Summon s = SummonStore.Summon.cast(new UUID(1, 1), "w", new UUID(1, 2), def(NO_BOLT), 100, "kinetic");
        UUID mob = new UUID(7, 1);
        TraceLines.assertLineThenNoItem("SUMMON knockback owner=00000000-0000-0001-0000-000000000001 weapon=w"
                        + " body=00000000-0000-0001-0000-000000000002 at=1.00 2.00 3.00 victim=" + mob
                        + " strength=0.250 away=0.600 0.800 tick=80",
                SummonTrace.knockBack(s, new Vec3(1, 2, 3), mob, 0.25, new Vec3(0.6, 0, 0.8), 80));
    }
}
