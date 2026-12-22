package io.github.butterflysmp.rpg.paper.selftest;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RULING 2 (the seat's amendment 1, 2026-12-21): a {@code click:} matches a slot by its visible plain name OR its
 * menu-given selftest name. The names below are the Build screen's ({@code BuildLoreTest} pins that the menu makes them).
 */
class SelfTestClickNamesTest {

    @Test
    void aSelftestNameAnswersTheFrozenClick() {
        assertTrue(SelfTestClick.matches("Smolder Q", Optional.of("Q: Smolder"), "Q: "));
        assertTrue(SelfTestClick.matches("Ember Step", Optional.of("Fragment 1: Ember Step"), "Fragment 1"));
        // The visible name still matches as before.
        assertTrue(SelfTestClick.matches("Smolder Q", Optional.of("Q: Smolder"), "Smolder"));
    }

    /** The control: the new visible name with NO selftest name does not answer, so the alias is what carries the click. */
    @Test
    void withoutASelftestNameTheNewNameMisses() {
        assertFalse(SelfTestClick.matches("Smolder Q", Optional.empty(), "Q: "));
        assertFalse(SelfTestClick.matches("Ember Step", Optional.empty(), "Fragment 1"));
    }

    /** A menu that gives no selftest name: exactly the old startsWith. */
    @Test
    void noSelftestNameIsTheOldRule() {
        assertTrue(SelfTestClick.matches("Blink I", Optional.empty(), "Blink"));
        assertFalse(SelfTestClick.matches("Blink I", Optional.empty(), "Blink Tome"));
    }

    private static final Path DRIVERS = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper",
            "selftest", "SelfTestDrivers.java");

    /** The driver uses the rule in both its ambiguity count and its click, so the two cannot disagree on a slot. */
    @Test
    void theDriverMatchesThroughTheRuleInBothPlaces() throws Exception {
        String source = Files.readString(DRIVERS, StandardCharsets.UTF_8);
        assertTrue(source.contains("if (SelfTestClick.matches(name, menu.selftestName(raw), a)) matches.add("), "the count");
        assertTrue(source.contains("return click(p, a, (raw, item) -> SelfTestClick.matches(plain(item.effectiveName()),"),
                "the click");
        // The failure line every menu shows is unchanged.
        assertTrue(source.contains("return Optional.of(\"no slot of \" + top.getHolder().getClass().getSimpleName() + \" matches \" + label);"));
    }
}
