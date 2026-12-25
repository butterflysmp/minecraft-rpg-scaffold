package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.RangerException;
import io.github.butterflysmp.rpg.core.weapon.RangerSpec;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T1 OF THE RANGER REWORK ON THE SHIPPED CONTENT (the seat, 2026-12-05): every Ranger weapon declares its type, and the
 * two declared exceptions are the Revenant Repeater's and the Breacher's. And the loader's own refusal: a Ranger weapon
 * with no {@code ranger_type} is a named, skipped file ({@link WeaponLoader#rangerSpec}).
 */
class RangerTypeContentTest {

    static WeaponRegistry shipped() {
        Logger log = Logger.getLogger("RangerTypeContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.setLevel(Level.OFF);
        try {
            var url = RangerTypeContentTest.class.getResource("/content");
            assertNotNull(url, "bundled content is missing from the test classpath");
            return new WeaponLoader(log).loadAll(new File(Path.of(url.toURI()).resolve("weapons").toString()));
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void everyShippedRangerWeaponDeclaresItsType() {
        Map<String, String> read = new TreeMap<>();
        for (WeaponDefinition weapon : shipped().all()) {
            if (weapon.weaponClass() != WeaponClass.RANGER) continue;
            RangerSpec spec = weapon.ranger().orElseThrow(() -> new AssertionError(weapon.id() + " has no type"));
            read.put(weapon.id(), spec.type().name() + spec.exception().map(e -> "/" + e.name()).orElse(""));
        }
        assertEquals(new TreeMap<>(Map.ofEntries(
                // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): a bow, fifteen -> sixteen
                Map.entry("bow", "BOW"), Map.entry("short_bow", "BOW"), Map.entry("tattered_bow", "BOW"), Map.entry("withered_shortbow", "BOW"), Map.entry("dragons_plume", "BOW"), Map.entry("slingshot", "SLINGSHOT"), Map.entry("gilded_bow", "BOW"), Map.entry("gilded_slingshot", "SLINGSHOT"), Map.entry("whisper_of_the_void", "BOW"),
                Map.entry("crossbow", "CROSSBOW"), Map.entry("boltor", "CROSSBOW"), Map.entry("locust", "CROSSBOW"), Map.entry("dragons_breath", "CROSSBOW"), Map.entry("gilded_crossbow", "CROSSBOW"),
                Map.entry("revenant_repeater", "CROSSBOW/SOUL_FED"), Map.entry("breacher", "CROSSBOW"))), read,
                "the sixteen Ranger weapons, each with its type and any declared exception (2026-12-23, F4: the breacher declares none, RESTATED, it was OTHER_AMMO; 2026-12-18, R1: + whisper_of_the_void, a bow, RESTATED: fourteen -> fifteen; 2026-12-12: + gilded_slingshot, + gilded_bow, + gilded_crossbow, each its base's type, RESTATED, B7: eleven -> fourteen; 2026-12-07: - dev_long_bow, deleted; 2026-12-06: + slingshot; + dev_long_bow)");
    }

    @Test
    void theBowsThatFireThroughTheEngineAndTheirDraws() {
        // T4/F5, PR C (2026-12-05): the Bow and the Plume draw at 20, and only the Plume fans. (The short bows join in D.)
        Map<String, String> read = new TreeMap<>();
        for (WeaponDefinition weapon : shipped().all()) {
            if (weapon.drawTicks() > 0) read.put(weapon.id(), weapon.drawTicks() + (weapon.chargeFan() ? " fan" : ""));
        }
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): BEN: "0.9s Draw Time", 18 ticks
        assertEquals(new TreeMap<>(Map.of("bow", "20", "dragons_plume", "20 fan", "short_bow", "12", "tattered_bow", "18", "withered_shortbow", "16", "gilded_bow", "20", "whisper_of_the_void", "20")),   // 2026-12-18: + whisper_of_the_void, the plain Bow's 20 (RESTATED, R1). 2026-12-12: + gilded_bow, BEN: "Draw time 1.0s" (RESTATED, B7). 2026-12-07: - dev_long_bow (deleted); 2026-12-06: + dev_long_bow (S11)
                read, "every bow draws, at its own N (PR D adds the short bows: F6)");
        WeaponDefinition plume = shipped().find("dragons_plume").orElseThrow();
        assertEquals(java.util.List.of("draw"), plume.triggers().stream().map(t -> t.input()).toList(),
                "the tap bands are gone (F5): the Plume's one binding is its draw");
    }

    @Test
    void theBowAndTheCrossbowAuthorTheShortBowsKnockback() {
        // N2 (Ben, 2026-12-05: "2. sure"): 0.1, by the short bows' key. The short bow is the control: the same value.
        WeaponRegistry weapons = shipped();
        for (String id : java.util.List.of("bow", "crossbow", "short_bow", "whisper_of_the_void")) {   // 2026-12-18 (R1): + the Whisper, the Bow's 0.1
            var hit = weapons.find(id).orElseThrow().triggers().getFirst().ability().onHit();
            assertTrue(hit.contains(new io.github.butterflysmp.rpg.core.ability.effect.EffectSpec.Knockback(0.1)),
                    id + ": knockback 0.1 in " + hit);
        }
    }

    @Test
    void theArrowsThatFlyVanillasArcAuthorItsDrag() {
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): the Short Bow's drag
        // N4 (2026-12-05): vanilla's 0.99 on the Bow, the two short bows and the Crossbow; NONE on the Plume (its reach is
        // Ben's R11, which drag would move: STOPPED), and none on any other weapon's projectile.
        Map<String, Double> read = new TreeMap<>();
        for (WeaponDefinition weapon : shipped().all()) {
            for (var t : weapon.triggers()) {
                if (t.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Projectile p
                        && p.drag() > 0) {
                    read.put(weapon.id(), p.drag());
                }
            }
        }
        assertEquals(new TreeMap<>(Map.of("bow", 0.99, "short_bow", 0.99, "tattered_bow", 0.99, "withered_shortbow", 0.99, "crossbow", 0.99, "slingshot", 0.99, "gilded_bow", 0.99, "gilded_crossbow", 0.99, "gilded_slingshot", 0.99, "whisper_of_the_void", 0.99)),   // 2026-12-18: + whisper_of_the_void, the plain Bow's drag (RESTATED, R1). 2026-12-12: + the three gilded weapons, each its base's drag (RESTATED, B7). 2026-12-07: - dev_long_bow (deleted); 2026-12-06: + dev_long_bow (S11), a copy of the Bow; + slingshot, the Bow's drag (SEAT PLACEHOLDER)
                read);
    }

    @Test
    void noWeaponThatIsNotARangerDeclaresAType() {
        for (WeaponDefinition weapon : shipped().all()) {
            if (weapon.weaponClass() == WeaponClass.RANGER) continue;
            assertEquals(Optional.empty(), weapon.ranger(), weapon.id());
        }
    }

    private static YamlConfiguration yaml(String text) {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(text);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return yaml;
    }

    @Test
    void aRangerWeaponWithNoTypeIsRefusedByName() {
        String m = assertThrows(IllegalArgumentException.class,
                () -> WeaponLoader.rangerSpec("w", WeaponClass.RANGER, yaml("material: bow\n"))).getMessage();
        assertEquals("weapon 'w' is class ranger and declares no ranger_type (one of bow, crossbow, slingshot)", m);
        // The control: the same file on a weapon of another class declares nothing and needs nothing.
        assertEquals(Optional.empty(), WeaponLoader.rangerSpec("w", WeaponClass.MAGE, yaml("material: bow\n")));
    }

    @Test
    void theTokensAreReadAndUnknownOnesRefused() {
        assertEquals(Optional.of(RangerSpec.of(RangerType.CROSSBOW, RangerException.SOUL_FED)), WeaponLoader.rangerSpec(
                "w", WeaponClass.RANGER, yaml("ranger_type: crossbow\nranger_exception: soul_fed\n")));
        String type = assertThrows(IllegalArgumentException.class, () -> WeaponLoader.rangerSpec("w", WeaponClass.RANGER,
                yaml("ranger_type: sling\n"))).getMessage();
        assertTrue(type.contains("Unknown ranger_type 'sling'") && type.contains("expected bow, crossbow or slingshot"), type);
        // S1 (2026-12-06): the slingshot is a type, read with its wind-up; a wind-up with no type is refused by name.
        assertEquals(Optional.of(RangerSpec.slingshot(12)), WeaponLoader.rangerSpec("w", WeaponClass.RANGER,
                yaml("ranger_type: slingshot\nwind_ticks: 12\n")));
        String wind = assertThrows(IllegalArgumentException.class, () -> WeaponLoader.rangerSpec("w", WeaponClass.MAGE,
                yaml("wind_ticks: 12\n"))).getMessage();
        assertTrue(wind.contains("a slingshot's wind-up but no ranger_type"), wind);
        String exception = assertThrows(IllegalArgumentException.class, () -> WeaponLoader.rangerSpec("w",
                WeaponClass.RANGER, yaml("ranger_type: crossbow\nranger_exception: souls\n"))).getMessage();
        assertTrue(exception.contains("Unknown ranger_exception 'souls'"), exception);
        // F4 (2026-12-23; Ben: "Breacher reloads for free, no cobblestone."): the Breacher's old exception is an unknown one now.
        String otherAmmo = assertThrows(IllegalArgumentException.class, () -> WeaponLoader.rangerSpec("w",
                WeaponClass.RANGER, yaml("ranger_type: crossbow\nranger_exception: other_ammo\n"))).getMessage();
        assertEquals("Unknown ranger_exception 'other_ammo' in weapon 'w'; expected soul_fed", otherAmmo);
        String orphan = assertThrows(IllegalArgumentException.class, () -> WeaponLoader.rangerSpec("w", WeaponClass.MAGE,
                yaml("ranger_exception: soul_fed\n"))).getMessage();
        assertTrue(orphan.contains("declares ranger_exception but no ranger_type"), orphan);
    }
}
