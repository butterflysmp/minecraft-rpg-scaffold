package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Update 7's Time Bomb, P5 (SEAT PLACEHOLDER 2026-12-21 wording): the Build screen's line, read as plain text. */
class TimeBombBuildLineTest {

    private static List<String> plain(List<Component> lore) {
        return lore.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    @Test
    void p5_anEndAppendReadsAsTheLandingOneDoes() {
        var burst = new EffectSpec.Burst(3.0, List.of(new EffectSpec.RecordedDamage(100, "fire")),
                EffectSpec.Burst.DEFAULT_NEEDS_SIGHT);
        var bomb = new AspectDefinition("time_bomb", "Time Bomb", List.of(), "levitate", List.of(), List.of(), List.of(),
                null, null, List.of(), List.of(burst, new EffectSpec.Visual("solar_detonation")));
        // Joined 2026-12-22: m moved BuildMenu.aspectLore into BuildLore.aspectNumbers, so this reads the moved method, with the
        // same expected texts; and the new line's colour is pinned as its addOnLand sibling's.
        List<Component> bombLore = BuildLore.aspectNumbers(bomb, new AbilityRegistry());
        assertEquals(List.of("Changes levitate", "Adds 2 effect(s) at the end"), plain(bombLore));
        var landing = new AspectDefinition("thrash", "Thrash", List.of(), "sunder", List.of(), List.of(), List.of(),
                null, null, List.of(burst), List.of());
        List<Component> landingLore = BuildLore.aspectNumbers(landing, new AbilityRegistry());
        assertEquals(List.of("Changes sunder", "Adds 1 effect(s) on landing"), plain(landingLore), "CONTROL: the line it follows");
        System.out.println("TIMEBOMB-BUILD-LINE end colour " + bombLore.get(1).color() + ", landing colour " + landingLore.get(1).color());
        assertEquals(landingLore.get(1).color(), bombLore.get(1).color(), "the end line is coloured as its addOnLand sibling");
        org.junit.jupiter.api.Assertions.assertNotNull(bombLore.get(1).color(), "CONTROL: the line has a colour to compare");
    }
}
