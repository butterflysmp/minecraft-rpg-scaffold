package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K7 (the seat's amendment 1, 2026-12-18): A {@code type: pounce} CAST LOADS ONLY UNDER A MELEE WEAPON'S
 * {@code sneak_charge} TRIGGER. Everywhere else it is refused at load, by file and key, so the engine's own refusal
 * ({@code CastExecutor}: a pounce cast never runs there) is never reached by content. Caused, not asserted present: no
 * shipped content authors one elsewhere. A weapon trigger off {@code sneak_charge} is {@code SneakChargeValidationTest}'s.
 */
class PounceCastRefusalTest {

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();
    private Logger log;

    @BeforeEach
    void setUp() {
        log = Logger.getLogger("PounceCastRefusalTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
    }

    private static final String POUNCE = """
                type: pounce
                charge_ticks: 20
                range: 12
                launch_vertical: 1.2
                radius: 3.0
                knockback:
                  horizontal: 0.7
                  vertical: 0.4
            """;

    /** A standalone ability file authoring a pounce is skipped by name, with the refusal's words; nothing registers. */
    @Test
    void aStandaloneAbilityWithAPounceCastIsRefusedByFile() throws IOException {
        Files.writeString(dir.resolve("leap.yml"), """
                id: leap
                element: kinetic
                cooldown_ticks: 120
                cast:
                """ + POUNCE.indent(2) + """
                on_hit:
                  - type: damage
                    amount: 40
                    element: kinetic
                """, StandardCharsets.UTF_8);
        AbilityRegistry r = new AbilityLoader(log).loadAll(dir.toFile());
        assertEquals(0, r.size(), warnings.toString());
        assertEquals("Skipping malformed ability 'leap.yml': ability 'leap' cast: a 'type: pounce' cast belongs only"
                + " under a melee weapon's 'sneak_charge' trigger", warnings.getFirst());
    }

    /** An enchant's granted trigger (a click) may not launch one either. */
    @Test
    void anEnchantsGrantedTriggerMayNotLaunchAPounce() throws IOException {
        Files.writeString(dir.resolve("leaping.yml"), """
                display_name: "X"
                max_level: 1
                effect: grant_trigger
                class: universal
                weapon: netherite_sword
                grant_trigger:
                  input: right_click
                  ability:
                    cooldown_ticks: 120
                    cast:
                """ + POUNCE.indent(6), StandardCharsets.UTF_8);
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(new File("src/main/resources/content/weapons"));
        warnings.clear();
        var enchants = EnchantLoader.withWeapons(log,
                Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither")::contains, weapons::find, false)
                .loadAll(dir.toFile());
        assertTrue(enchants.find("leaping").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("enchant 'leaping' grant_trigger: a 'type: pounce' cast"
                + " belongs only under a melee weapon's 'sneak_charge' trigger")), warnings.toString());
    }

    /** The control: the shipped abilities still load clean (none authors a pounce), and the shipped spear's does. */
    @Test
    void theShippedContentStillLoads() {
        AbilityRegistry r = new AbilityLoader(log).loadAll(new File("src/main/resources/content/abilities"));
        assertTrue(r.size() > 0, "the shipped abilities were found");
        assertTrue(warnings.stream().noneMatch(w -> w.contains("pounce")), warnings.toString());
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(new File("src/main/resources/content/weapons"));
        assertTrue(weapons.find("skreel_spear").isPresent(), warnings.toString());
    }
}
