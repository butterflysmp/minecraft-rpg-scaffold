package io.github.butterflysmp.rpg.core.combat;

import io.github.butterflysmp.rpg.core.FakeWorld;
import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.Decoys;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.core.souls.SoulKillRule;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** HAZE'S DECISIONS (the seat's brief of 2026-12-23, H2 to H4 and H7), each executed. */
class HazesTest {

    private static final UUID HIM = new UUID(0, 7);
    private static final List<Integer> TICKS = List.of(40, 60, 80);   // Ben's 2/3/4 s
    private static final Aim FORWARD = new Aim(Vec3.ZERO, new Vec3(1, 0, 0));

    private static Hazes.Held held(int level) {
        return Hazes.Held.of(level, TICKS, 30);
    }

    private static Optional<Blinks.Effect> ours(int ticks) {
        return Optional.of(new Blinks.Effect(ticks, 0, false, false, true));
    }

    private static Optional<Blinks.Effect> potion(int ticks) {
        return Optional.of(new Blinks.Effect(ticks, 0, false, true, true));
    }

    // --- H2 ---------------------------------------------------------------------------------------------------------------

    @Test
    void h2_onlyACountedKillWithHazeActiveStartsIt() {
        for (SoulKillRule.Verdict v : SoulKillRule.Verdict.values()) {
            assertEquals(v == SoulKillRule.Verdict.COUNTS, Hazes.starts(v, held(1)), v + " with Haze active");
            assertFalse(Hazes.starts(v, Hazes.Held.NONE), v + " without it");
        }
        assertEquals(List.of(0, 40, 60, 80), List.of(held(0).ticks(), held(1).ticks(), held(2).ticks(), held(3).ticks()));
    }

    /**
     * RESTATED 2026-12-23 (u8/c-haze, amendment A1.1): it said a second kill SETS the full time. Ruled since: the new end is
     * the LATER of the running one's and now plus this weapon's ticks. So a lower kill never shortens, and none ever adds.
     */
    @Test
    void h2_aSecondKillNeverShortens_andNeverAdds() {
        // level of the first kill at 1000, tick and level of the second, the end
        int[][] rows = {{3, 1010, 1, 1080}, {3, 1070, 3, 1150}, {3, 1070, 1, 1110}, {1, 1010, 3, 1090}, {2, 1020, 1, 1060},
                {1, 1000, 1, 1040}, {3, 1039, 1, 1080}, {3, 1041, 1, 1081}};
        for (int[] r : rows) {
            var first = Hazes.start(held(r[0]), 1000, Optional.empty(), Optional.empty(), List.of(), 0);
            int left = first.state().left(r[1]);
            var second = Hazes.start(held(r[2]), r[1], ours(left), Optional.of(first.state()), List.of(), 0);
            String where = java.util.Arrays.toString(r);
            assertEquals(r[3], second.state().endTick(), where);
            assertEquals(r[1], second.state().startTick(), where);
            assertEquals(ours(r[3] - r[1]), second.put(), where + ": what he shows lasts to the same end");
        }
    }

    /** The older haze's expiry no longer ends anything. */
    @Test
    void h2_aSecondKillOfTheSameLevelRunsTheFullTime() {
        HazedPlayers hazed = new HazedPlayers();
        var first = Hazes.start(held(3), 1000, Optional.empty(), Optional.empty(), List.of(), 0).state();
        hazed.begin(HIM, first);
        assertEquals(1080, first.endTick());
        var second = Hazes.start(held(3), 1050, ours(30), hazed.state(HIM), List.of(), 0).state();
        hazed.begin(HIM, second);
        assertEquals(1130, second.endTick(), "1050 + 80, not 1080 + 80");
        assertTrue(second.applied(), "ours is put on again at the full length");
        assertEquals(Optional.empty(), second.prior(), "the first haze's effect is ours, never his");
        assertFalse(hazed.endIf(HIM, first), "the first one's expiry finds a newer haze");
        assertTrue(hazed.isHazed(HIM));
        assertTrue(hazed.endIf(HIM, second));
        assertFalse(hazed.isHazed(HIM));
    }

    // --- H3: THREE OWNERS ---------------------------------------------------------------------------------------------------

    /**
     * ONE BODY AND ONE EFFECT SLOT, with the three owners run through the real decisions ({@link Blinks}, {@link Decoys},
     * {@link Hazes}) in the order the server runs them: at an attack the Blink ends, then Haze, then the decoy.
     */
    private static final class Body {
        int now;
        Optional<Blinks.Effect> shown = Optional.empty();
        int potionEnds;
        long blinkStart = -1;
        long decoyStart = -1;
        static final int DECOY = 160;
        /** 120 is the Tome with Mirage; a short one runs out between two kills (A1.2, 2026-12-23). */
        int blinkTicks = 120;
        /** False: the haze-free TWIN of a run, whose kills do nothing. */
        boolean hazes = true;
        Blinks.InvisibilityAtBlink blink;
        Decoys.AtStart decoy;
        final HazedPlayers hazed = new HazedPlayers();

        void drink(int ticks) {
            shown = ticks == 0 ? Optional.empty() : potion(ticks);
            potionEnds = now + ticks;
        }

        void blink() {
            if (blinkStart >= 0) return;   // the trigger is held while he is blinked (BlinkedPlayers.begin)
            var terms = new Blinks.Terms(5, 16, 5, blinkTicks, 1200, 1);
            blink = Blinks.invisibilityAtBlink(terms, shown);
            blinkStart = now;
            if (blink.apply()) shown = Optional.of(Blinks.ours(terms));
        }

        /** A decoy is a stone's cast: its accept has already ended the Blink and the haze. */
        void decoy() {
            attack();
            decoy = Decoys.atStart(DECOY, 0, shown);
            decoyStart = now;
            if (decoy.apply()) shown = Optional.of(Decoys.ours(DECOY, 0));
        }

        void kill(int level) {
            if (!hazes) return;
            List<Hazes.Owner> others = new java.util.ArrayList<>();
            if (blinkStart >= 0 && blink.apply()) others.add(new Hazes.Owner(blinkStart, blinkStart + blinkTicks, blink.prior()));
            if (decoyStart >= 0 && decoy.apply()) others.add(new Hazes.Owner(decoyStart, decoyStart + DECOY, decoy.prior()));
            var s = Hazes.start(held(level), now, shown, hazed.state(HIM), others, Math.max(blinkLeft(), decoyLeft()));
            hazed.begin(HIM, s.state());
            if (s.put().isPresent()) shown = s.put();
        }

        void apply(Blinks.InvisibilityAtEnd act) {
            if (act.action() != Blinks.EndAction.NOTHING) shown = act.restore();
        }

        int hazeLeft() {
            return hazed.state(HIM).map(s -> s.left(now)).orElse(0);
        }

        int blinkLeft() {
            return blinkStart < 0 ? 0 : (int) (blinkStart + blinkTicks - now);
        }

        int decoyLeft() {
            return decoyStart < 0 || !decoy.apply() ? 0 : (int) (decoyStart + DECOY - now);
        }

        void endBlink() {
            if (blinkStart < 0) return;
            int elapsed = (int) (now - blinkStart);
            blinkStart = -1;
            apply(Blinks.invisibilityAtEnd(blinkTicks, blink, elapsed, shown));
        }

        void endHaze() {
            hazed.end(HIM).ifPresent(s -> apply(Hazes.end(s, (int) (now - s.startTick()), shown,
                    Math.max(blinkLeft(), decoyLeft()))));
        }

        void endDecoy() {
            if (decoyStart < 0) return;
            int elapsed = (int) (now - decoyStart);
            decoyStart = -1;
            int blinkNeeds = blinkStart >= 0 && !blink.apply() ? blinkLeft() : 0;
            apply(Decoys.atEnd(DECOY, 0, decoy, elapsed, shown, Math.max(blinkNeeds, hazeLeft())));
        }

        void attack() {
            whistleHit();
            endDecoy();
        }

        /** A hit landed with a Summoner weapon: an attack to the Blink and to Haze, not to a decoy (O8). */
        void whistleHit() {
            endBlink();
            endHaze();
        }

        void tick() {
            now++;
            shown = shown.flatMap(e -> e.durationTicks() <= 1 ? Optional.empty() : Optional.of(new Blinks.Effect(
                    e.durationTicks() - 1, e.amplifier(), e.ambient(), e.particles(), e.icon())));
            if (blinkStart >= 0 && now == blinkStart + blinkTicks) endBlink();
            if (hazed.state(HIM).filter(s -> s.endTick() == now).isPresent()) endHaze();
            if (decoyStart >= 0 && now == decoyStart + DECOY) endDecoy();
        }

        boolean needed() {
            return blinkStart >= 0 || decoyStart >= 0 || hazed.isHazed(HIM) || now < potionEnds;
        }
    }

    private static final List<String> OTHERS = List.of("none", "blink before", "blink after", "decoy before");
    private static final List<String> ENDS = List.of("runs out", "attack", "whistle hit", "launch, then attack");

    /**
     * RULED: none strips another's, and none outlives its owners. Every tick of every run, he is invisible exactly while
     * the Blink, a decoy, Haze or his own potion says so.
     */
    @Test
    void h3_threeOwners_heIsInvisibleExactlyWhileAnyOfThemNeedsIt() {
        int runs = 0;
        int ticks = 0;
        for (int potion : new int[] {0, 25, 70, 100, 300}) {
            for (String other : OTHERS) {
                for (int gap : new int[] {0, 1, 50, 100, 119}) {
                    for (int refresh : new int[] {-1, 0, 1, 30}) {
                        for (int level = 1; level <= 3; level++) {
                            for (String end : ENDS) {
                                for (int endAfter : new int[] {0, 1, 20, 39}) {
                                    Body b = new Body();
                                    b.drink(potion);
                                    if (other.equals("blink before")) b.blink();
                                    if (other.equals("decoy before")) b.decoy();
                                    String where = "potion " + potion + ", " + other + ", gap " + gap + ", refresh " + refresh
                                            + ", level " + level + ", " + end + " after " + endAfter;
                                    int kill = gap;
                                    int last = refresh < 0 ? kill : kill + refresh;
                                    for (int t = 0; t < 700; t++) {
                                        if (t == kill) b.kill(level);
                                        if (refresh >= 0 && t == last) b.kill(4 - level);   // III then I, too
                                        if (t == last && other.equals("blink after")) b.blink();
                                        if (t == last + endAfter) {
                                            switch (end) {
                                                case "attack" -> b.attack();
                                                case "whistle hit" -> b.whistleHit();
                                                case "launch, then attack" -> b.endDecoy();
                                                default -> { }
                                            }
                                        }
                                        if (t == last + endAfter + 5 && end.equals("launch, then attack")) b.attack();
                                        assertEquals(b.needed(), b.shown.isPresent(), where + ", tick " + t);
                                        b.tick();
                                        ticks++;
                                    }
                                    assertFalse(b.needed(), where + ": the run is long enough to end");
                                    runs++;
                                }
                            }
                        }
                    }
                }
            }
        }
        assertEquals(5 * 4 * 5 * 4 * 3 * 4 * 4, runs, "control: every combination ran");
        assertEquals(runs * 700, ticks);
    }

    /**
     * THE REVIEWER'S CASE (A1.2, 2026-12-23): a Haze III kill, a Blink over it, then a Haze I kill. Red at d065f06a, where the
     * lower kill shortened the haze: the Blink's end gave back what was left of a haze that had already ended.
     */
    @Test
    void h3_aBlinkBetweenALongHazeAndAShortOneLeavesNothingBehind() {
        Body b = new Body();
        for (int t = 0; t < 200; t++) {
            if (t == 0) b.kill(3);
            if (t == 10) b.blink();
            if (t == 11) b.kill(1);
            if (t == 60) b.attack();
            assertEquals(b.needed(), b.shown.isPresent(), "tick " + t);
            b.tick();
        }
    }

    private static final List<String> BEFORE = List.of("none", "blink", "decoy");
    private static final List<String> BETWEEN = List.of("none", "blink", "decoy", "decoy, launched", "launch", "launch, then blink",
            "blink, then whistle hit", "blink, then launch", "decoy and blink, then launch");

    /** One run of {@link #h3_aBlinkOrADecoyBetweenTwoKills}: everything that happens in it, and when. */
    private record Plan(int potion, int blinkTicks, String before, int gap, int first, String between, int middle, int pause,
                        int second, String end, int endAfter) {

        /** Every tick at which what he shows is not what is needed; stops once all has run and nothing is left. */
        List<Integer> wrongTicks(boolean hazes, long[] ticks) {
            List<Integer> wrong = new java.util.ArrayList<>();
            Body b = new Body();
            b.blinkTicks = blinkTicks;
            b.hazes = hazes;
            b.drink(potion);
            int mid = gap + middle;
            int midEnd = mid + pause / 2;
            int kill2 = mid + pause;
            int over = kill2 + endAfter + 5;
            for (int t = 0; ; t++) {
                if (t == 0 && before.equals("blink")) b.blink();
                if (t == 0 && before.equals("decoy")) b.decoy();
                if (t == gap) b.kill(first);
                if (t == mid) {
                    switch (between) {
                        case "blink", "blink, then whistle hit", "blink, then launch" -> b.blink();
                        case "decoy and blink, then launch" -> {
                            b.decoy();
                            b.blink();
                        }
                        case "decoy", "decoy, launched" -> b.decoy();
                        case "launch", "launch, then blink" -> b.endDecoy();
                        default -> { }
                    }
                }
                if (t == midEnd) {
                    switch (between) {
                        case "decoy, launched", "blink, then launch", "decoy and blink, then launch" -> b.endDecoy();
                        case "launch, then blink" -> b.blink();
                        case "blink, then whistle hit" -> b.whistleHit();
                        default -> { }
                    }
                }
                if (t == kill2) b.kill(second);
                if (t == kill2 + endAfter) {
                    switch (end) {
                        case "attack" -> b.attack();
                        case "whistle hit" -> b.whistleHit();
                        case "launch, then attack" -> b.endDecoy();
                        default -> { }
                    }
                }
                if (t == over && end.equals("launch, then attack")) b.attack();
                if (b.needed() != b.shown.isPresent()) wrong.add(t);
                ticks[0]++;
                if (t > over && !b.needed() && b.shown.isEmpty()) return wrong;
                if (t > 1000) throw new AssertionError(this + " never ended");
                b.tick();
            }
        }
    }

    /**
     * THE GRID EXTENDED (A1.2, 2026-12-23): a Blink and a decoy begin and end BETWEEN the two kills, and the second kill's
     * level is lower, the same or higher. The same one question at every tick.
     *
     * <p>THE KNOWN DEFECT IS NOT HAZE'S AND IS COUNTED, NOT HIDDEN: a Blink begun over a running decoy remembers the decoy's
     * Invisibility as his own; or, applying none, is left its need by the decoy's early end and never takes it off. A run that is wrong is excused only at ticks where its haze-free TWIN (the same run, its kills
     * doing nothing) is wrong too.
     */
    @Test
    void h3_aBlinkOrADecoyBetweenTwoKills() {
        int runs = 0;
        int excused = 0;   // 26775 when written
        int red = 0;
        long[] ticks = {0};
        Plan firstRed = null;
        List<Integer> firstRedTicks = null;
        for (int potion : new int[] {0, 25, 100, 300})
        for (int blinkTicks : new int[] {25, 120})
        for (String before : BEFORE)
        for (int gap : before.equals("none") ? new int[] {0} : new int[] {0, 50, 119})
        for (int first = 1; first <= 3; first++)
        for (String between : BETWEEN)
        for (int middle : new int[] {1, 10, 39})
        for (int pause : new int[] {1, 5, 45})
        for (int second = 1; second <= 3; second++)
        for (String end : ENDS)
        for (int endAfter : end.equals("runs out") ? new int[] {0} : new int[] {0, 8, 49}) {
            Plan p = new Plan(potion, blinkTicks, before, gap, first, between, middle, pause, second, end, endAfter);
            runs++;
            List<Integer> wrong = p.wrongTicks(true, ticks);
            if (wrong.isEmpty()) continue;
            if (p.wrongTicks(false, new long[1]).containsAll(wrong)) {
                assertTrue((before + between).contains("decoy") && between.contains("blink"), "only a Blink over a running decoy: " + p);
                excused++;
                continue;
            }
            red++;
            if (firstRed == null) {
                firstRed = p;
                firstRedTicks = wrong;
            }
        }
        System.out.println("HAZE-GRID runs=" + runs + " ticks=" + ticks[0] + " excused=" + excused + " red=" + red);
        assertEquals(4 * 2 * 7 * 3 * 9 * 3 * 3 * 3 * 10, runs, "control: every combination ran");
        assertEquals(0, red, "runs wrong by Haze's doing; the first: " + firstRed + " at ticks " + firstRedTicks);
    }

    /** A longer Invisibility of his own is never touched, and his shorter one is given back. */
    @Test
    void h3_hisOwnIsKeptAndGivenBack() {
        var longer = Hazes.start(held(3), 0, potion(400), Optional.empty(), List.of(), 0).state();
        assertFalse(longer.applied());
        assertEquals(Blinks.EndAction.NOTHING, Hazes.end(longer, 10, potion(390), 0).action());

        var shorter = Hazes.start(held(3), 0, potion(50), Optional.empty(), List.of(), 0).state();
        assertTrue(shorter.applied());
        var end = Hazes.end(shorter, 10, ours(70), 0);
        assertEquals(Blinks.EndAction.REMOVE_AND_RESTORE, end.action());
        assertEquals(potion(40), end.restore());
        // Milk took it off meanwhile: nothing to do.
        assertEquals(Blinks.EndAction.NOTHING, Hazes.end(shorter, 10, Optional.empty(), 0).action());
    }

    // --- H4 -----------------------------------------------------------------------------------------------------------------

    private static AbilityDefinition shot() {
        return new AbilityDefinition("shot", "Shot", "void", 20, ResourceCost.FREE,
                new CastSpec.Projectile(3.0, 0.05, 100), List.of(new EffectSpec.WeaponDamage("void")));
    }

    /** The server's own order: arm, then fire; the accept inside the fire ends the haze. */
    private static final class Range {
        final HazedPlayers hazed = new HazedPlayers();
        final long[] tick = {0};
        final AbilityService service = new AbilityService(new AbilityRegistry(), new CooldownTracker(() -> tick[0]),
                new ResourcePool(() -> tick[0], 100, 0.0));
        final FakeWorld.Dummy dummy = new FakeWorld.Dummy(Vec3.ZERO);

        Range() {
            service.onCastAccepted((caster, ability) -> hazed.end(caster));
        }

        void haze() {
            hazed.begin(dummy.id(), Hazes.start(held(1), tick[0], Optional.empty(), Optional.empty(), List.of(), 0).state());
        }

        AbilityService.CastResult fire(Hazes.Held weapon) {
            var armed = Hazes.arm(hazed, weapon, dummy.snapshot().plusEnchantDamage(15));   // Power III's 15
            return service.fireTrigger(armed.caster(), shot(), FORWARD);
        }

        double percentOf(AbilityService.CastResult r) {
            return assertInstanceOf(AbilityService.CastResult.Success.class, r).caster().enchantDamagePercent();
        }
    }

    /**
     * THE ORDER, AND THE ONE FIRING: the firing that ends the haze carries Power III's 15 and Haze's 30 as 45 in the snapshot
     * every one of its hits is priced from; the shot before the kill and the next firing carry 15.
     */
    @Test
    void h4_theFiringThatEndsTheHazeCarriesTheBonus_andNoOther() {
        Range r = new Range();
        var before = r.fire(held(1));
        r.haze();
        assertEquals(15.0, r.percentOf(before), "a shot fired before he was hazed: frozen at its firing");
        assertInstanceOf(AbilityService.CastResult.OnCooldown.class, r.fire(held(1)));
        assertTrue(r.hazed.isHazed(r.dummy.id()), "a refused press is no attack: the haze stands, and arming ended nothing");
        r.tick[0] = 20;
        var breaking = r.fire(held(1));
        assertEquals(45.0, r.percentOf(breaking), "15 + 30, summed");
        assertFalse(r.hazed.isHazed(r.dummy.id()), "and that firing ended it");
        r.tick[0] = 40;
        assertEquals(15.0, r.percentOf(r.fire(held(1))), "the next firing gets nothing");
        // A counted kill by that shot starts a new haze, and the next firing carries the bonus again.
        assertTrue(Hazes.starts(SoulKillRule.Verdict.COUNTS, held(1)));
        r.haze();
        r.tick[0] = 60;
        assertEquals(45.0, r.percentOf(r.fire(held(1))));
    }

    /**
     * ONE FIRING, SEVERAL PROJECTILES, LANDING LATER: a release of three arrows made from the haze. The haze is over before
     * any lands, and each deals the 130; the same release without it deals the 100.
     */
    @Test
    void h4_everyArrowOfTheFiringLandsWithTheBonus() {
        for (boolean fromTheHaze : new boolean[] {true, false}) {
            Range r = new Range();
            r.dummy.attackDamage = 100;
            if (fromTheHaze) r.haze();
            var world = new FakeWorld();
            world.entities.add(r.dummy);
            var target = new FakeWorld.Dummy(new Vec3(9, 0, 0));
            target.health = 1000;
            world.entities.add(target);
            var armed = Hazes.arm(r.hazed, held(1), r.dummy.snapshot());
            var success = assertInstanceOf(AbilityService.CastResult.Success.class,
                    r.service.fireTrigger(armed.caster(), shot(), FORWARD));
            new io.github.butterflysmp.rpg.core.ability.CastExecutor(world, () -> { })
                    .executeFan(success, new double[] {0, 0, 0}, 0L, 1.0);
            assertFalse(r.hazed.isHazed(r.dummy.id()), "over before the first arrow lands");
            assertEquals(1000.0, target.health, "and none has landed yet");
            world.advanceTicks(40);
            assertEquals(fromTheHaze ? 610.0 : 700.0, target.health, "three arrows, from the haze: " + fromTheHaze);
        }
    }

    /** A weapon without Haze active: no bonus, and its attack still ends the haze. */
    @Test
    void h4_aWeaponWithoutHazeEndsItWithNoBonus() {
        Range r = new Range();
        r.haze();
        assertEquals(15.0, r.percentOf(r.fire(Hazes.Held.NONE)));
        assertFalse(r.hazed.isHazed(r.dummy.id()));
        var caster = r.dummy.snapshot();
        assertSame(caster, Hazes.arm(r.hazed, held(3), caster).caster(), "not hazed: the snapshot itself");
        assertEquals(0.0, Hazes.arm(r.hazed, held(3), caster).bonusPercent());
    }

    // --- H7 -----------------------------------------------------------------------------------------------------------------

    @Test
    void h7_theLines() {
        assertEquals("HAZE start player=Ben t=1000 level=2 ticks=60 forgot=3 refreshed=false",
                Hazes.startLine("Ben", 1000, 2, 60, 3, false));
        assertEquals("HAZE bonus player=Ben t=1010 weapon=whisper_of_the_void percent=30",
                Hazes.bonusLine("Ben", 1010, "whisper_of_the_void", 30.0));
        assertEquals("HAZE end player=Ben t=1010 reason=attack elapsed=10",
                Hazes.endLine("Ben", 1010, Blinks.EndReason.CAST, 10));
        assertEquals(List.of("expired", "attack", "attack", "death", "quit", "cleared"),
                java.util.Arrays.stream(Blinks.EndReason.values()).map(Hazes::reason).toList());
    }
}
