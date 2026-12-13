package io.github.butterflysmp.rpg.core.ability;

import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * What a weapon's right-click refusal says in chat (Ben, 2026-12-11: "the cooldown message for mage weapons is very
 * annoying and it doesn't need a chat message"). The handler in RpgListeners sends exactly what this returns.
 */
class WeaponRefusalWordsTest {

    /** Q1: on cooldown, nothing at all, whatever the time left. */
    @Test
    void aWeaponOnCooldownSaysNothing() {
        for (long ticks : new long[]{1, 19, 20, 380, 12_000}) {
            assertEquals(Optional.empty(), WeaponRefusalWords.of(new CastResult.OnCooldown(ticks)), "ticks " + ticks);
        }
    }

    /** Q2: not enough of a resource, today's line, word for word. */
    @Test
    void notEnoughManaKeepsTodaysLineWordForWord() {
        assertEquals(Optional.of("Not enough mana: 60 needed, 12 available"),
                WeaponRefusalWords.of(new CastResult.InsufficientResource("mana", 60, 12)));
        assertEquals(Optional.of("Not enough souls: 3 needed, 0 available"),
                WeaponRefusalWords.of(new CastResult.InsufficientResource("souls", 3, 0.4)));
    }

    /**
     * L6's last row (the cooldown-lines brief, 2026-12-12): a NAMED trigger refused on cooldown gives a cooldown line,
     * whatever its time (no threshold: Ben, "I want every cooldown to show no matter how long it has left"); a NAMELESS
     * one gives nothing (L4); a named trigger short of its resource gives the fixed line, word for word (L5); a nameless
     * one short of its resource gives nothing (a basic attack's silence, as before).
     */
    @Test
    void l6_aNamedTriggerOnCooldownGivesALine_aNamelessOneNothing_aResourceRefusalTheFixedLine() {
        for (long ticks : new long[]{1, 19, 79, 80, 380, 12_000}) {
            assertEquals(new WeaponRefusalWords.Line.Cooldown("Fireball", ticks),
                    WeaponRefusalWords.line(true, "Fireball", new CastResult.OnCooldown(ticks)), "named, " + ticks);
            assertEquals(new WeaponRefusalWords.Line.Silent(),
                    WeaponRefusalWords.line(false, "Boltor", new CastResult.OnCooldown(ticks)), "nameless, " + ticks);
        }
        assertEquals(new WeaponRefusalWords.Line.Fixed("Not enough mana: 60 needed, 12 available"),
                WeaponRefusalWords.line(true, "Fireball", new CastResult.InsufficientResource("mana", 60, 12)));
        assertEquals(new WeaponRefusalWords.Line.Silent(),
                WeaponRefusalWords.line(false, "Boltor", new CastResult.InsufficientResource("mana", 60, 12)),
                "a basic attack's refusal gives nothing");
        assertEquals(new WeaponRefusalWords.Line.Silent(),
                WeaponRefusalWords.line(true, "Fireball", new CastResult.Reloading(40)), "answered elsewhere");
    }

    /** Q2: every other result says nothing HERE, as before: Broken, Empty, Reloading and SummonRefused are answered
     *  ahead of the switch, and a weapon cannot be UnknownAbility or Locked. */
    @Test
    void everyOtherResultSaysNothingHere() {
        assertEquals(Optional.empty(), WeaponRefusalWords.of(new CastResult.UnknownAbility("x")));
    }
}
