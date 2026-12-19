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
                java.util.Set.of("wolf", "blaze", "iron_golem", "guardian")::contains)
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
