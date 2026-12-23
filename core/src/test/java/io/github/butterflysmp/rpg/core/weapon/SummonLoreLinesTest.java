package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SUMMONER WEAPON'S STAT LINES (the Summoner lore piece, 2026-12-21, L2 to L5), on fixtures whose numbers differ from
 * every shipped summon's, so a figure typed rather than derived from the definition reads wrong here (L3).
 */
class SummonLoreLinesTest {

    static final SummonDefinition.Bite BITE = new SummonDefinition.Bite(3.0, 120, 1.0, "v");
    static final SummonDefinition.Leap LEAP = new SummonDefinition.Leap(10.0, 0.5, 5.0, 8.0, 1.5, 1.5, 60, "v");
    static final SummonDefinition.Ride RIDE = new SummonDefinition.Ride(7.0, 1.0, 60, false);

    /** A wolf-shaped guard: 200 health, 30 damage, a 44-tick bite, with a bite, a leap and a ride. */
    static SummonDefinition guard(double health, double damage, Optional<SummonDefinition.Ride> ride) {
        return new SummonDefinition("w", "wolf", "{owner}'s Wolf", health, damage, OptionalDouble.empty(),
                new SummonDefinition.Guard(8, 30, 72, 48, 44, 100, Optional.of(BITE), Optional.of(LEAP), ride));
    }

    /** A blaze-shaped sentry: 4 shots every 60 ticks, a fireball of 50 every 120. */
    static SummonDefinition sentry() {
        SummonDefinition.Fireball fb = new SummonDefinition.Fireball(3, 120, 1.8, 24, "fire_charge", 2.0, "t", "c", "b");
        SummonDefinition.Ride ride = new SummonDefinition.Ride(7.0, 1.0, 60, false,
                Optional.of(new SummonDefinition.Fly(0.11, 0.19)), Optional.of(fb));
        return new SummonDefinition("b", "blaze", "{owner}'s Blaze", 140, 20, OptionalDouble.empty(),
                new SummonDefinition.Sentry(4, 60, 4, 20, 12, 35, 1.8, 4, 1.5, 2.0, 0.6, 16, "t", "s", Optional.of(ride)));
    }

    /** A golem-shaped vanguard: 300 health, 40 damage, a melee every 24, a bolt of 0.25 every 80. */
    static SummonDefinition vanguard() {
        return new SummonDefinition("g", "iron_golem", "{owner}'s Golem", 300, 40, OptionalDouble.empty(),
                new SummonDefinition.Vanguard(8, 12, 14, 6, 20, 20, 1.2, 80, 0.25, 24, 32, 24, 100, 0.4, "t", "s"));
    }

    static List<String> plain(List<SummonLoreLines.Row> rows) {
        return rows.stream().map(r -> r.label() + r.value()).toList();
    }

    @Test
    void aGuardsStatsAreItsOwnNumbersScaledByTheScore() {
        SummonDefinition wolf = guard(200, 30, Optional.of(RIDE));
        assertEquals(List.of("Summon Health: 200", "Summon Damage: 30", "Attack Speed: 2.2s"),
                plain(SummonLoreLines.stats(wolf, 100, SummonEnchants.AtCast.NONE)));
        assertEquals(List.of("Summon Health: 300", "Summon Damage: 45", "Attack Speed: 2.2s"),
                plain(SummonLoreLines.stats(wolf, 150, SummonEnchants.AtCast.NONE)));
    }

    @Test
    void l3TheHealthAndDamageMoveWithTheDefinition() {
        assertEquals(List.of("Summon Health: 170", "Summon Damage: 21", "Attack Speed: 2.2s"),
                plain(SummonLoreLines.stats(guard(170, 21, Optional.empty()), 100, SummonEnchants.AtCast.NONE)));
    }

    @Test
    void l4EmpowerAndThickSkinAreInTheFigureAsTheCastPutsThem() {
        // 200 x 1.5 x 1.4 = 420; 30 x 1.5 x 1.2 = 54: the cast's own arithmetic (SummonStore.Summon.cast).
        assertEquals(List.of("Summon Health: 420", "Summon Damage: 54", "Attack Speed: 2.2s"),
                plain(SummonLoreLines.stats(guard(200, 30, Optional.empty()), 150, new SummonEnchants.AtCast(20, 40))));
    }

    @Test
    void aSentryShowsItsBurstAsAShotCount() {
        assertEquals(List.of("Summon Health: 140", "Summon Damage: 20 x 4", "Attack Speed: 3.0s"),
                plain(SummonLoreLines.stats(sentry(), 100, SummonEnchants.AtCast.NONE)));
    }

    @Test
    void aVanguardShowsItsMeleeThenItsBolt() {
        assertEquals(List.of("Summon Health: 300", "Summon Damage: 40", "Attack Speed: 1.2s", "Bolt Damage: 10",
                        "Bolt Attack Speed: 4.0s"),
                plain(SummonLoreLines.stats(vanguard(), 100, SummonEnchants.AtCast.NONE)));
        assertEquals(List.of("Summon Health: 600", "Summon Damage: 80", "Attack Speed: 1.2s", "Bolt Damage: 20",
                        "Bolt Attack Speed: 4.0s"),
                plain(SummonLoreLines.stats(vanguard(), 200, SummonEnchants.AtCast.NONE)));
    }

    @Test
    void theRidingAbilitiesAreExactlyThoseTheSummonAuthors() {
        assertEquals(List.of(RideAbility.BITE, RideAbility.LEAP), RideAbility.authoredBy(guard(1, 1, Optional.of(RIDE))));
        assertEquals(List.of(), RideAbility.authoredBy(guard(1, 1, Optional.empty())), "no ride, no riding ability");
        assertEquals(List.of(RideAbility.FIREBALL), RideAbility.authoredBy(sentry()));
        assertEquals(List.of(), RideAbility.authoredBy(vanguard()));
    }

    @Test
    void theFireballShowsItsOwnScaledDamageAndCooldownTheBiteAndLeapShowNone() {
        // RESTATED 2026-12-22 (the Fireball enchant, W2): the fireball's 50 is the cast's Fireball value now, not the summon's.
        assertEquals(Optional.of("50"), SummonLoreLines.ridingDamage(RideAbility.FIREBALL, sentry(), 100,
                SummonEnchants.AtCast.NONE.withFireball(50)));
        assertEquals(Optional.of("90"), SummonLoreLines.ridingDamage(RideAbility.FIREBALL, sentry(), 150,
                new SummonEnchants.AtCast(20, 0).withFireball(50)));   // 50 x 1.5 x 1.2, SummonFireball.damage's arithmetic
        assertEquals(Optional.of("0"), SummonLoreLines.ridingDamage(RideAbility.FIREBALL, sentry(), 100,
                SummonEnchants.AtCast.NONE), "none carried prices 0; the tooltip never asks (shows is false)");
        assertEquals("Cooldown: 6.0s", SummonLoreLines.ridingCadence(RideAbility.FIREBALL, sentry()));
        SummonDefinition wolf = guard(200, 30, Optional.of(RIDE));
        assertEquals(Optional.empty(), SummonLoreLines.ridingDamage(RideAbility.BITE, wolf, 100, SummonEnchants.AtCast.NONE));
        assertEquals(Optional.empty(), SummonLoreLines.ridingDamage(RideAbility.LEAP, wolf, 100, SummonEnchants.AtCast.NONE));
        assertEquals("", SummonLoreLines.ridingCadence(RideAbility.BITE, wolf));
        assertEquals("", SummonLoreLines.ridingCadence(RideAbility.LEAP, wolf), "the ridden leap has no cooldown (W1)");
    }

    /** W7 (2026-12-22): the fireball's block prints only with the Fireball enchant active; the bite and leap always. */
    @Test
    void w7_theFireballBlockShowsOnlyWithTheEnchantCarried() {
        assertFalse(SummonLoreLines.shows(RideAbility.FIREBALL, SummonEnchants.AtCast.NONE), "locked or inactive: absent");
        assertTrue(SummonLoreLines.shows(RideAbility.FIREBALL, SummonEnchants.AtCast.NONE.withFireball(40)));
        assertTrue(SummonLoreLines.shows(RideAbility.BITE, SummonEnchants.AtCast.NONE));
        assertTrue(SummonLoreLines.shows(RideAbility.LEAP, SummonEnchants.AtCast.NONE));
    }

    @Test
    void aRidingKeyNamesItsAbility() {
        assertEquals(Optional.of(RideAbility.FIREBALL), RideAbility.ofKey("fireball"));
        assertEquals(Optional.of(RideAbility.LEAP), RideAbility.ofKey("leap"));
        assertEquals(Optional.empty(), RideAbility.ofKey("burst"));
        assertEquals("Left Click (Riding)", RideAbility.BITE.inputLabel());
        assertEquals("Jump (Riding)", RideAbility.LEAP.inputLabel());
    }
}
