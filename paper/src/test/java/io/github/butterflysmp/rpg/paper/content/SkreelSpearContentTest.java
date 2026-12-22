package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * THE SKREEL SPEAR AS SHIPPED (the seat's brief K1 and K2, 2026-12-18). Every authored value of the file, loaded by the
 * real loader. Ben ruled the name, epic and melee; every other number is a SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN.
 * Mutation: any one of them moved in the file.
 */
class SkreelSpearContentTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger capturing(List<String> into) {
        Logger log = Logger.getLogger("SkreelSpearContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static WeaponDefinition spear() {
        List<String> warnings = new ArrayList<>();
        SummonRegistry s = new SummonLoader(capturing(new ArrayList<>()),
                java.util.Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(CONTENT.resolve("summons").toFile());
        WeaponRegistry w = new WeaponLoader(capturing(warnings), id -> s.find(id).isPresent())
                .loadAll(CONTENT.resolve("weapons").toFile());
        assertEquals(List.of(), warnings, "the shipped weapons load clean");
        return w.find("skreel_spear").orElseThrow();
    }

    @Test
    void theWeaponAsAuthored() {
        WeaponDefinition w = spear();
        assertEquals("Skreel Spear", w.displayName(), "Ben");
        assertEquals(Rarity.EPIC, w.rarity(), "Ben");
        assertEquals(WeaponClass.MELEE, w.weaponClass(), "Ben");
        assertEquals("kinetic", w.element());
        assertEquals("netherite_spear", w.material());
        assertEquals(24.0, w.attackDamage(), 0.0);
        assertEquals(0.870, w.attackSpeed(), 0.0, "the netherite spear's");
        assertEquals(List.of(), w.flavor(), "FLAIR LINES ARE BEN'S ALONE: none");
        assertEquals(Optional.empty(), w.craftResult(), "not craftable");
        assertEquals(List.of("left_click", "sneak_charge"), w.triggers().stream().map(t -> t.input()).toList(),
                "the jab and the held Shift; right_click unbound, as every spear");
        AbilityDefinition jab = w.trigger("left_click").orElseThrow().ability();
        assertEquals(new CastSpec.Melee(3.0, 120), jab.cast(), "the netherite spear's jab");
        assertEquals(List.of(new EffectSpec.WeaponDamage("kinetic")), jab.onHit());
    }

    /**
     * K6 (the seat's amendment 1, 2026-12-18), the wiring core's {@code PounceArcTest} cannot see: the landing hook carries
     * the LAUNCHING weapon's id to {@code land}, and {@code land} asks {@code PounceArc.landingRefusal} with his main hand
     * BEFORE the one {@code blastAt}, returning on a refusal. Read from the source, as {@code AttackWiringTest} reads the
     * crash's. Forces red: the check deleted, or moved after the blast.
     */
    @Test
    void theLandingAsksForTheLaunchingWeaponBeforeItStrikes() throws java.io.IOException {
        String src = java.nio.file.Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg",
                "paper", "weapon", "PounceService.java"), java.nio.charset.StandardCharsets.UTF_8).replace("\r", "");
        assertEquals(true, src.contains("land(p, weaponId, trigger, spec, where, how);"), "the hook carries the id");
        int ask = src.indexOf("PounceArc.landingRefusal(weaponId, held)");
        int ret = src.indexOf("return;", ask);
        int blast = src.indexOf(".blastAt(landing, feet)");
        assertEquals(true, ask > 0 && ret > ask && blast > ret, "asked, and returned on, before the blast: " + ask
                + " " + ret + " " + blast);
        assertEquals(1, src.split("\\.blastAt\\(", -1).length - 1, "one blast in the file");
    }

    @Test
    void thePounceAsAuthored() {
        AbilityDefinition p = spear().trigger("sneak_charge").orElseThrow().ability();
        assertEquals("Pounce", p.displayName());
        assertEquals(List.of(), p.description(), "no description: Ben's alone");
        assertEquals(120, p.cooldownTicks());
        assertEquals("strength", p.cost().resourceId());
        assertEquals(10.0, p.cost().amount(), 0.0, "the Bone Club's Fracture");
        assertEquals(new CastSpec.Pounce(20, 12, 1.2, 3.0, 0.7, 0.4, "skreel_spear_charge", 5, "skreel_spear_start",
                "skreel_spear_full", "skreel_spear_launch", "skreel_spear_land"), p.cast());
        assertEquals(List.of(new EffectSpec.Damage(40, "kinetic")), p.onHit());
    }
}
