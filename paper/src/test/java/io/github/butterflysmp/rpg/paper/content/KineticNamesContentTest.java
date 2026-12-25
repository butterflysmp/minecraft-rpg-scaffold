package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * BEN, 2026-12-21: "Change sunder to be a Kinetic ability and it appears on all melee classes"; asked what should change
 * (both were already kinetic and class-wide), "Make it read as Kinetic"; then "Make the same change with Ranger's Recall".
 * Their names take KINETIC's own colour, as {@code elements/kinetic.yml} draws it (white), and both stay kinetic.
 * And 2026-12-21, asked whether Shatter Step (on every Mage, filed as fire) should become Kinetic: "Yes, make it Kinetic".
 */
class KineticNamesContentTest {

    private static final File CONTENT = Path.of("src", "main", "resources", "content").toFile();

    private static TextColor colourOf(String displayName) {
        return firstColor(MiniMessage.miniMessage().deserialize(displayName));
    }

    private static TextColor firstColor(Component c) {
        if (c.color() != null) return c.color();
        for (Component child : c.children()) {
            TextColor found = firstColor(child);
            if (found != null) return found;
        }
        return null;
    }

    @Test
    void sunderAndRecallAreKineticAndReadInKineticsColour() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        AbilityRegistry abilities = new AbilityLoader(log).loadAll(new File(CONTENT, "abilities"));
        ElementRegistry elements = new ElementLoader(log).loadAll(new File(CONTENT, "elements"));
        TextColor kinetic = colourOf(elements.find("kinetic").orElseThrow().displayName());
        assertNotNull(kinetic);
        assertEquals(TextColor.color(0xFFFFFF), kinetic, "Kinetic's own colour, read from elements/kinetic.yml");
        for (String id : new String[] {"sunder", "recall", "gunslinger"}) {   // 2026-12-24 (u8/l-gunslinger): + gunslinger
            AbilityDefinition def = abilities.find(id).orElseThrow(() -> new AssertionError(id + " is not shipped"));
            assertEquals("kinetic", def.element(), id + "'s element");
            assertEquals(kinetic, colourOf(def.displayName()), id + "'s name in Kinetic's colour");
        }
        assertEquals("<white>Sunder</white>", abilities.find("sunder").orElseThrow().displayName());
        assertEquals("<white>Recall</white>", abilities.find("recall").orElseThrow().displayName());
        // Nothing else moved: Recall's follow-up keeps its own name.
        assertEquals("<gold>Updraft Leap</gold>", abilities.find("recall_updraft").orElseThrow().displayName());
    }

    /** Shatter Step is filed as kinetic (Ben, 2026-12-21), its name stays in Kinetic's colour, and its hit stays kinetic. */
    @Test
    void shatterStepIsKineticAndReadsInKineticsColour() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        AbilityRegistry abilities = new AbilityLoader(log).loadAll(new File(CONTENT, "abilities"));
        ElementRegistry elements = new ElementLoader(log).loadAll(new File(CONTENT, "elements"));
        TextColor kinetic = colourOf(elements.find("kinetic").orElseThrow().displayName());
        assertEquals(TextColor.color(0xFFFFFF), kinetic, "Kinetic's own colour, read from elements/kinetic.yml");
        AbilityDefinition step = abilities.find("shatter_step").orElseThrow(() -> new AssertionError("shatter_step is not shipped"));
        assertEquals("kinetic", step.element(), "shatter_step's element");
        assertEquals(kinetic, colourOf(step.displayName()), "shatter_step's name in Kinetic's colour");
        assertEquals("<white>Shatter Step</white>", step.displayName());
        assertEquals(java.util.List.of(new io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Damage(40, "kinetic",
                        io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.ScoredBy.OWN)),
                step.onHit().stream().filter(e -> e instanceof io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Damage).toList(),
                "its hit: 40 kinetic, the caster's own score, unchanged");
    }
}
