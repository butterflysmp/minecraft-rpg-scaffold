package io.github.butterflysmp.rpg.core.build;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * RULING 1b (the seat's amendment 1, 2026-12-21; SEAT PLACEHOLDER, OPEN FOR BEN): an aspect's number-change line is GREEN
 * when the change makes the ability better and RED when worse, by MEANING, not by sign. A lower cooldown or cost is better;
 * a higher anything else is better. A change whose flat and percent parts point opposite ways has no direction.
 */
class NumberChangeDirectionTest {

    /** Every field, its direction: the whole table, so a field added later must be added here too. */
    @Test
    void everyFieldHasItsDirection() {
        Map<AspectField, Boolean> expected = Map.of(
                AspectField.COOLDOWN_TICKS, false,
                AspectField.COST, false,
                AspectField.DAMAGE_AMOUNT, true,
                AspectField.HEAL_AMOUNT, true,
                AspectField.KNOCKBACK_STRENGTH, true,
                AspectField.BURST_RADIUS, true,
                AspectField.AREA_RADIUS, true,
                AspectField.AREA_DURATION_TICKS, true,
                AspectField.STATUS_DURATION_TICKS, true);
        assertEquals(AspectField.values().length, expected.size(), "the table names every field");
        for (AspectField field : AspectField.values()) {
            assertEquals(expected.get(field), field.higherIsBetter(), field.token());
        }
    }

    @Test
    void theShippedAspectsChangesByMeaning() {
        // restless_quake: cooldown_ticks flat -240 -> better (the sign alone would have called it a drawback).
        assertEquals(Optional.of(true), new NumberChange(AspectField.COOLDOWN_TICKS, -240, 0).better());
        // searing_lance: damage.amount percent -25 -> worse.
        assertEquals(Optional.of(false), new NumberChange(AspectField.DAMAGE_AMOUNT, 0, -25).better());
        // keen_arc: damage.amount percent +20 -> better.
        assertEquals(Optional.of(true), new NumberChange(AspectField.DAMAGE_AMOUNT, 0, 20).better());
    }

    @Test
    void aHigherCostOrCooldownIsWorse() {
        assertEquals(Optional.of(false), new NumberChange(AspectField.COST, 10, 0).better());
        assertEquals(Optional.of(false), new NumberChange(AspectField.COOLDOWN_TICKS, 0, 15).better());
        assertEquals(Optional.of(true), new NumberChange(AspectField.COST, 0, -50).better());
    }

    @Test
    void bothPartsTheSameWayHaveADirection() {
        assertEquals(Optional.of(true), new NumberChange(AspectField.AREA_RADIUS, 1, 10).better());
        assertEquals(Optional.of(true), new NumberChange(AspectField.COOLDOWN_TICKS, -20, -10).better());
    }

    @Test
    void partsPointingOppositeWaysHaveNone() {
        assertEquals(Optional.empty(), new NumberChange(AspectField.DAMAGE_AMOUNT, 2, -10).better());
        assertEquals(Optional.empty(), new NumberChange(AspectField.COOLDOWN_TICKS, -20, 10).better());
    }
}
