package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * ST5 (the seat, 2026-12-08): a cost of Strength parses only as a WEAPON TRIGGER's cost. Every other cost (an ability,
 * an aspect's replace_cost, an enchant's granted ability) is refused at the parse, by name. Which weapon may spend it
 * is {@code WeaponDefinition}'s refusal, held in core ({@code MeleeStrengthTest}).
 *
 * <p>Mutation, run and reverted: the refusal removed from {@code parseCost} reds
 * {@link #anyCostButAWeaponTriggersRefusesStrengthByName}.
 */
class StrengthCostParseTest {

    private static YamlConfiguration yaml(String text) throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(text);
        return y;
    }

    @Test
    void anyCostButAWeaponTriggersRefusesStrengthByName() throws Exception {
        var thrown = assertThrows(IllegalArgumentException.class,
                () -> AbilitySchema.parseCost(yaml("resource: strength\namount: 10\n")));
        assertEquals("a cost of 'strength' is accepted only on a class: melee weapon's trigger", thrown.getMessage());
    }

    @Test
    void aWeaponTriggersCostParsesStrength() throws Exception {
        assertEquals(new ResourceCost(ResourceCost.STRENGTH, 10),
                AbilitySchema.parseWeaponCost(yaml("resource: strength\namount: 10\n")));
    }

    @Test
    void manaAndSoulsStillParseEverywhere() throws Exception {
        assertEquals(new ResourceCost("mana", 20), AbilitySchema.parseCost(yaml("amount: 20\n")));
        assertEquals(ResourceCost.allOf("souls"), AbilitySchema.parseCost(yaml("resource: souls\namount: all\n")));
    }
}
