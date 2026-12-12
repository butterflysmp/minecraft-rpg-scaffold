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

    /** Q2: every other result says nothing HERE, as before: Broken, Empty, Reloading and SummonRefused are answered
     *  ahead of the switch, and a weapon cannot be UnknownAbility or Locked. */
    @Test
    void everyOtherResultSaysNothingHere() {
        assertEquals(Optional.empty(), WeaponRefusalWords.of(new CastResult.UnknownAbility("x")));
    }
}
