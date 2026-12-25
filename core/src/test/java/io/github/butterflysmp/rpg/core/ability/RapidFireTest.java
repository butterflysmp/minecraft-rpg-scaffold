package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.build.AspectApplication;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.BowForce;
import io.github.butterflysmp.rpg.core.combat.DrawCharge;
import io.github.butterflysmp.rpg.core.combat.DrawRelease;
import io.github.butterflysmp.rpg.core.weapon.AmmoDefinition;
import io.github.butterflysmp.rpg.core.weapon.AmmoPick;
import io.github.butterflysmp.rpg.core.weapon.RangerSpec;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.SlingshotRelease;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GUNSLINGER'S RULES, PURE (update 8 piece l, 2026-12-24). BEN: "Increases rate of fire of all ranged weapons by 50%", "lasts 6
 * seconds", "Bow and slingshot draw speed, crossbow rate of fire". Every draw length and every held tick is asserted, never
 * sampled, against the same rule in WHOLE NUMBERS: h ticks at 1.5 against N are 3h against 2N.
 */
class RapidFireTest {

    private static final CastSpec.RapidFire GUNSLINGER = new CastSpec.RapidFire(120, 0.5, null, null);
    private static final UUID HIM = new UUID(0, 1);
    private static final UUID ANOTHER = new UUID(0, 2);
    /** Every draw_ticks a shipped bow authors, and the slingshots' wind_ticks (12). */
    private static final int[] DRAWS = {12, 16, 18, 20};
    private static final int LONGEST_HOLD = 80;

    // --- C3, the run ---------------------------------------------------------------------------------------------------

    @Test
    void onFromTheCastsTickForItsDuration() {
        long[] now = {1000};
        RapidFires fires = new RapidFires(() -> now[0]);
        assertEquals(1.0, fires.rate(HIM), "before the cast");
        assertEquals(new RapidFire.State(1000, 1120, 1.5), fires.start(HIM, GUNSLINGER));
        int on = 0;
        for (long t = 1000; t < 1300; t++) {
            now[0] = t;
            boolean expected = t < 1120;
            assertEquals(expected ? 1.5 : 1.0, fires.rate(HIM), "tick " + t);
            assertEquals(1.0, fires.rate(ANOTHER), "nobody else's");
            if (fires.rate(HIM) == 1.5) on++;
        }
        assertEquals(120, on, "BEN: 6 seconds");
        now[0] = 999;
        assertEquals(1.0, fires.rate(HIM), "not before its own start");
        assertEquals(1.0, fires.rate(null));
    }

    @Test
    void itsEndTakesItDown_andATimerNeverTakesDownALaterRun() {
        long[] now = {0};
        RapidFires fires = new RapidFires(() -> now[0]);
        fires.start(HIM, GUNSLINGER);
        now[0] = 60;
        fires.start(HIM, GUNSLINGER);   // replaced, not added to
        assertEquals(1.5, fires.rate(HIM));
        assertTrue(fires.endIfStarted(HIM, 0).isEmpty(), "the first run's timer finds the second");
        now[0] = 179;
        assertEquals(1.5, fires.rate(HIM));
        now[0] = 100;
        assertEquals(Optional.of(new RapidFire.State(60, 180, 1.5)), fires.end(HIM), "his death or quit");
        assertEquals(1.0, fires.rate(HIM), "off at once");
        assertTrue(fires.end(HIM).isEmpty());
        assertTrue(fires.end(null).isEmpty());
        fires.start(HIM, GUNSLINGER);
        assertTrue(fires.endIfStarted(HIM, 100).isPresent(), "its own timer");
        fires.start(HIM, GUNSLINGER);
        fires.start(ANOTHER, GUNSLINGER);
        fires.clear();
        assertEquals(1.0, fires.rate(HIM));
        assertEquals(1.0, fires.rate(ANOTHER));
    }

    @Test
    void aCastWithNoTimeOrNoBonusIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new CastSpec.RapidFire(0, 0.5, null, null));
        for (double bonus : new double[] {0, -0.5, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> new CastSpec.RapidFire(120, bonus, null, null), "" + bonus);
        }
    }

    // --- C4, the draws -------------------------------------------------------------------------------------------------

    @Test
    void everyBowDrawAtEveryHeldTick() {
        List<String> firsts = new ArrayList<>();
        int asked = 0;
        for (int n : DRAWS) {
            int fullPlain = -1, fullFast = -1, firesPlain = -1, firesFast = -1;
            for (int h = 0; h <= LONGEST_HOLD; h++) {
                String at = "draw " + n + " held " + h;
                double counted = RapidFire.counted(h, 1.5);
                assertEquals(3 * h, 2 * counted, 0.0, at + ": no rounding");
                float fast = BowForce.force(counted, n);
                // The same rule in whole numbers: 3h held against a draw of 2N.
                assertEquals(Float.floatToIntBits(BowForce.force(3 * h, 2 * n)), Float.floatToIntBits(fast), at);
                assertEquals(3 * h >= 2 * n, fast == 1.0f, at + ": full");
                boolean fires = BowForce.fires(fast);
                DrawRelease expected = fires ? new DrawRelease.Shot(fast, 0, 1)
                        : new DrawRelease.Nothing(DrawRelease.Reason.BELOW_THRESHOLD);
                assertEquals(expected, DrawRelease.decide(counted, n, 24, false), at);

                // C8: without it the hold counts as itself, and the force is vanilla's own arithmetic on the whole ticks.
                assertEquals(h, RapidFire.counted(h, RapidFire.NORMAL), 0.0, at);
                float f = h * 20.0f / n / 20.0f;
                f = Math.min(1.0f, (f * f + f * 2.0f) / 3.0f);
                float plain = BowForce.force(RapidFire.counted(h, RapidFire.NORMAL), n);
                assertEquals(Float.floatToIntBits(f), Float.floatToIntBits(plain), at + ": off");

                if (fullPlain < 0 && plain == 1.0f) fullPlain = h;
                if (fullFast < 0 && fast == 1.0f) fullFast = h;
                if (firesPlain < 0 && BowForce.fires(plain)) firesPlain = h;
                if (firesFast < 0 && fires) firesFast = h;
                asked++;
            }
            firsts.add("draw=" + n + " full=" + fullPlain + "->" + fullFast + " fires=" + firesPlain + "->" + firesFast);
        }
        firsts.forEach(r -> System.out.println("GUNSLINGER DRAW " + r));
        assertEquals(DRAWS.length * (LONGEST_HOLD + 1), asked, "CONTROL: the whole grid");
        assertEquals(List.of(
                "draw=12 full=12->8 fires=2->2",
                "draw=16 full=16->11 fires=3->2",
                "draw=18 full=18->12 fires=3->2",
                "draw=20 full=20->14 fires=3->2"), firsts, "READ off this run");
    }

    @Test
    void theChargeStepsPastFullDraw() {
        List<String> steps = new ArrayList<>();
        int plainTold = 0, fastTold = 0;
        for (int h = 0; h <= LONGEST_HOLD; h++) {
            int fast = DrawCharge.stepsFor(RapidFire.counted(h, 1.5), 20);
            // Whole numbers: 3h against 2 x 20, then a step each 2 x 16.
            assertEquals(3 * h < 40 ? 0 : Math.min(3, 1 + (3 * h - 40) / 32), fast, "held " + h);
            int plain = DrawCharge.stepsFor(RapidFire.counted(h, RapidFire.NORMAL), 20);
            assertEquals(h < 20 ? 0 : Math.min(3, 1 + (h - 20) / 16), plain, "off, held " + h);
            assertEquals(DrawCharge.stepsFor(h), plain, "off, held " + h);
            DrawRelease expected = fast == 0 ? DrawRelease.decide(RapidFire.counted(h, 1.5), 20, 24, false)
                    : new DrawRelease.Shot(1.0f, fast, DrawCharge.arrowsForStep(fast));
            assertEquals(expected, DrawRelease.decide(RapidFire.counted(h, 1.5), 20, 24, true), "held " + h);
            for (; plainTold < plain; plainTold++) steps.add("step " + (plainTold + 1) + " off at " + h);
            for (; fastTold < fast; fastTold++) steps.add("step " + (fastTold + 1) + " on at " + h);
        }
        System.out.println("GUNSLINGER PLUME " + steps);
        assertEquals(List.of("step 1 on at 14", "step 1 off at 20", "step 2 on at 24", "step 3 on at 35", "step 2 off at 36",
                "step 3 off at 52"), steps, "READ off this run");
    }

    @Test
    void theTrackersCheckCountsAtTheTrackersOwnRate() {
        for (int h = 0; h <= LONGEST_HOLD; h++) {
            int told = DrawCharge.stepsFor(RapidFire.counted(h, 1.5), 20);
            assertTrue(DrawCharge.disagreement(told, h, 1.5).isEmpty(), "held " + h);
            if (told < 3) assertTrue(DrawCharge.disagreement(told + 1, h, 1.5).isPresent(), "a step it never earned, held " + h);
            assertEquals(DrawCharge.disagreement(told, h), DrawCharge.disagreement(told, h, 1.0), "held " + h);
        }
        assertTrue(DrawCharge.disagreement(1, 14).isPresent(), "CONTROL: 14 ticks earn step 1 only at 1.5");
    }

    @Test
    void theSlingshotsRelease() {
        AmmoDefinition iron = new AmmoDefinition("iron_nugget", List.of("iron_nugget"), Rarity.COMMON, 8, 1.00, 0,
                Optional.empty(), false);
        Optional<AmmoPick.Picked> picked = Optional.of(new AmmoPick.Picked(3, iron));
        int firstOff = -1, firstOn = -1;
        for (int h = 0; h <= LONGEST_HOLD; h++) {
            SlingshotRelease on = SlingshotRelease.decide(RapidFire.counted(h, 1.5), 12, picked);
            SlingshotRelease off = SlingshotRelease.decide(RapidFire.counted(h, RapidFire.NORMAL), 12, picked);
            assertEquals(3 * h >= 24 ? new SlingshotRelease.Shot(picked.get())
                    : new SlingshotRelease.Nothing(SlingshotRelease.Reason.BELOW_WIND), on, "held " + h);
            assertEquals(h >= 12 ? new SlingshotRelease.Shot(picked.get())
                    : new SlingshotRelease.Nothing(SlingshotRelease.Reason.BELOW_WIND), off, "off, held " + h);
            if (firstOn < 0 && on instanceof SlingshotRelease.Shot) firstOn = h;
            if (firstOff < 0 && off instanceof SlingshotRelease.Shot) firstOff = h;
        }
        System.out.println("GUNSLINGER SLINGSHOT wind=12 fires=" + firstOff + "->" + firstOn);
        assertEquals("12->8", firstOff + "->" + firstOn, "READ off this run");
    }

    @Test
    void theRateIsTheOneAtTheRelease() {
        long[] now = {0};
        RapidFires fires = new RapidFires(() -> now[0]);
        assertEquals(11.0, RapidFire.counted(11, fires.rate(HIM)));
        fires.start(HIM, GUNSLINGER);
        now[0] = 119;
        assertEquals(16.5, RapidFire.counted(11, fires.rate(HIM)), "released on its last tick: every held tick counts");
        now[0] = 120;
        assertEquals(11.0, RapidFire.counted(11, fires.rate(HIM)), "released after it: none does");
    }

    // --- C5, the shot's cooldown ---------------------------------------------------------------------------------------

    @Test
    void everyWholeCooldownIsDividedToTheNearestTick() {
        for (int c = 1; c <= 1200; c++) {
            // 2c/3 to the nearest whole number, in whole numbers; 2c/3 is never on a half.
            int expected = Math.max(1, (4 * c + 3) / 6);
            assertEquals(expected, RapidFire.cooldownTicks(c, 1.5, 0), "cooldown " + c);
            assertEquals(c, RapidFire.cooldownTicks(c, RapidFire.NORMAL, 0), "off, cooldown " + c);
            assertEquals(Math.max(expected, Math.min(24, c)), RapidFire.cooldownTicks(c, 1.5, Math.min(24, c)),
                    "never below the cast's own minimum, cooldown " + c);
        }
        assertEquals(0, RapidFire.cooldownTicks(0, 1.5, 0), "a draw has no interval, and gets none");
        assertEquals(1, RapidFire.cooldownTicks(1, 3.0, 0), "never below 1");
        assertEquals(3, RapidFire.cooldownTicks(5, 2.0, 0), "a half goes up");
        assertThrows(IllegalArgumentException.class, () -> RapidFire.cooldownTicks(16, 0.5, 0));
        assertThrows(IllegalArgumentException.class, () -> RapidFire.cooldownTicks(16, Double.NaN, 0));
    }

    private static WeaponDefinition weapon(WeaponClass type, String material, RangerSpec spec, String... inputs) {
        List<TriggerBinding> triggers = new ArrayList<>();
        for (String input : inputs) {
            triggers.add(new TriggerBinding(input, new AbilityDefinition("w/" + input, "Fire", "kinetic", 16, null, null,
                    List.of(), List.of())));
        }
        double damage = spec != null && spec.windTicks() > 0 ? 10.0 : 0.0;   // a slingshot must declare one
        return new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, type, material, damage, 0.0, 0.0, 0, 0, triggers,
                List.of(), Optional.empty(), false, 0.0, 0.0, Optional.ofNullable(spec));
    }

    @Test
    void onlyARangersOwnShotIsSpedUp() {
        RapidFires fires = new RapidFires(() -> 0L);
        fires.start(HIM, GUNSLINGER);
        WeaponDefinition crossbow = weapon(WeaponClass.RANGER, "crossbow", null, "right_click", "left_click");
        assertEquals(1.5, fires.shotRate(HIM, crossbow, "right_click"));
        assertEquals(1.0, fires.shotRate(ANOTHER, crossbow, "right_click"), "not on for him");
        assertEquals(1.0, fires.shotRate(HIM, crossbow, "left_click"), "not its shot");
        assertEquals(1.0, fires.shotRate(HIM, crossbow, "draw"), "it binds no draw: a granted input is not its own");
        WeaponDefinition bow = weapon(WeaponClass.RANGER, "bow", RangerSpec.bow(20, false), "draw");
        assertEquals(1.5, fires.shotRate(HIM, bow, "draw"));
        WeaponDefinition sling = weapon(WeaponClass.RANGER, "stick", RangerSpec.slingshot(12), "draw");
        assertEquals(1.5, fires.shotRate(HIM, sling, "draw"));
        int others = 0;
        for (WeaponClass c : WeaponClass.values()) {
            if (c == WeaponClass.RANGER) continue;
            assertEquals(1.0, fires.shotRate(HIM, weapon(c, "stick", null, "right_click", "left_click"), "right_click"), c.name());
            others++;
        }
        assertTrue(others >= 3, "CONTROL: the other classes were asked, " + others);
        assertFalse(crossbow.isRangerShot(null));
    }

    // --- the cast type -------------------------------------------------------------------------------------------------

    @Test
    void theEngineRefusesIt_andAnAspectsAppendsMatchNothing() {
        AbilityDefinition gunslinger = new AbilityDefinition("gunslinger", "Gunslinger", "kinetic", 600, new ResourceCost("mana", 40),
                GUNSLINGER, List.of());
        assertEquals(0, CastSpec.minimumCooldownTicks(GUNSLINGER));
        assertTrue(GUNSLINGER.endsBlink(), "a cast like any other");
        var world = new io.github.butterflysmp.rpg.core.FakeWorld();
        var caster = new io.github.butterflysmp.rpg.core.FakeWorld.Dummy(io.github.butterflysmp.rpg.core.Vec3.ZERO);
        var success = new AbilityService.CastResult.Success(gunslinger, caster.snapshot(), new io.github.butterflysmp.rpg.core.combat.Aim(
                io.github.butterflysmp.rpg.core.Vec3.ZERO, new io.github.butterflysmp.rpg.core.Vec3(1, 0, 0)), false);
        assertTrue(assertThrows(IllegalStateException.class, () -> new CastExecutor(world).execute(success)).getMessage()
                .contains("a rapid_fire cast reached the engine"));
        var onHit = new AspectDefinition("sparks", "Sparks", List.of(), "gunslinger",
                List.of(new EffectSpec.Damage(10, "fire")), List.of(), List.of(), null, null, List.of(), List.of());
        assertEquals(List.of("[sparks] on gunslinger: add_on_hit matches nothing -- the target is a rapid_fire, so it never hits"),
                AspectApplication.refusals(gunslinger, List.of(onHit), s -> true));
        var onCast = new AspectDefinition("flash", "Flash", List.of(), "gunslinger", List.of(),
                List.of(new EffectSpec.Visual("gunslinger_cast")), List.of(), null, null, List.of(), List.of());
        assertEquals(List.of("[flash] on gunslinger: add_on_cast matches nothing -- the target is a rapid_fire, so the engine never"
                + " casts it"), AspectApplication.refusals(gunslinger, List.of(onCast), s -> true));
    }

    @Test
    void aWeaponMayNotCastOne() {
        var binding = new TriggerBinding("right_click", new AbilityDefinition("w/right_click", "Fire", "kinetic", 16, null,
                GUNSLINGER, List.of(), List.of()));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON,
                WeaponClass.MAGE, "stick", 0.0, 0.0, 0.0, 0, 0, List.of(binding), List.of(), Optional.empty(), false, 0.0, 0.0,
                Optional.empty())).getMessage().contains("a rapid_fire is cast only by the Ability Stone"));
    }

    @Test
    void theLogLines() {
        assertEquals("RAPIDFIRE start player=Ben t=5 until=125 rate=1.500",
                RapidFire.startLine("Ben", RapidFire.start(5, GUNSLINGER)));
        assertEquals("RAPIDFIRE end player=Ben t=125 why=expired", RapidFire.endLine("Ben", 125, "expired"));
        assertEquals("", RapidFire.traced(RapidFire.NORMAL));
        assertEquals(" rate=1.500", RapidFire.traced(1.5));
    }
}
