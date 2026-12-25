package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.SweepShare;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.HeldWeaponSouls;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponLoreLines;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * THE SOUL KNIFE (the seat's S7, 2026-11-28; Ben: "1. 71 2. 0.6 3. Rare 4. Iron Sword material 5. No Sweep 6. yes", "The
 * Soul Knife has +1 Soul Harvesting"). Its file as loaded, its hit, its harvesting (a declared field: the value ARRIVES,
 * both answers), no status from undead damage, and no recipe or loot source, each absence with a control.
 */
class SoulKnifeContentTest {

    private static Path content() {
        try {
            var url = SoulKnifeContentTest.class.getResource("/content");
            assertNotNull(url, "bundled content is missing from the test classpath");
            return Path.of(url.toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Logger quiet(List<String> warnings) {
        Logger log = Logger.getLogger("SoulKnifeContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static WeaponRegistry weapons(List<String> warnings) {
        return new WeaponLoader(quiet(warnings)).loadAll(content().resolve("weapons").toFile());
    }

    private static WeaponDefinition knife(List<String> warnings) {
        return weapons(warnings).find("soul_knife").orElseThrow(() -> new AssertionError("soul_knife did not load: " + warnings));
    }

    /** Ben's six answers, his +1, and NO warning. */
    @Test
    void itLoadsWithBensNumbersAndNoWarning() {
        List<String> warnings = new ArrayList<>();
        WeaponDefinition k = knife(warnings);
        assertEquals(List.of(), warnings.stream().filter(w -> w.contains("soul_knife")).toList());
        assertEquals("Soul Knife", k.displayName());
        assertEquals(WeaponClass.MELEE, k.weaponClass());
        assertEquals(Rarity.RARE, k.rarity());
        assertEquals("undead", k.element());
        assertEquals("iron_sword", k.material());
        assertEquals(71.0, k.attackDamage());
        assertEquals(0.6, k.attackSpeed());
        assertEquals(0.6, k.meleeCadence(), "the speed reaches the wielder: its hit is vanilla-driven");
        assertEquals(1.0, k.soulHarvesting(), "BEN: +1 Soul Harvesting");
        assertEquals(0.0, k.critChance());
        assertEquals(List.of("Thin, cold, and patient.", "What it cuts, it keeps."), k.flavor(), "SEAT PLACEHOLDER");
    }

    /** BEN: "No Sweep". Absent is 0, which SweepShare reads as "does not sweep". */
    @Test
    void itDoesNotSweep() {
        WeaponDefinition k = knife(new ArrayList<>());
        assertEquals(SweepShare.NONE, k.sweep());
        assertFalse(SweepShare.sweeps(k.sweep()));
    }

    /** A melee basic dealing UNDEAD weapon damage, scored like a sword (71 x score / 100), the swords' reach and arc. */
    @Test
    void itHitsAsAnUndeadSword() {
        WeaponDefinition k = knife(new ArrayList<>());
        var basic = k.vanillaMeleeTrigger().orElseThrow();
        CastSpec.Melee melee = assertInstanceOf(CastSpec.Melee.class, basic.cast());
        assertEquals(3.0, melee.reach());
        assertEquals(120.0, melee.arcDegrees());
        assertEquals(List.of(new EffectSpec.WeaponDamage("undead")), basic.onHit());
        assertTrue(GearScore.carriesScore(GearItems.gearClassOf(k), k.unscored()), "it carries a gear score");
        assertEquals(71.0, GearScore.scaledDamage(71.0, 100));
        assertEquals(142.0, GearScore.scaledDamage(71.0, 200));
    }

    /**
     * S3: the knife's harvesting ARRIVES (the source), and every OTHER shipped weapon's is 0 (no source): both answers of
     * the round trip, so neither a loader that hardcoded 1 nor one that dropped the read passes.
     */
    @Test
    void theHarvestingArrives_andNoOtherWeaponHasAny() {
        WeaponRegistry all = weapons(new ArrayList<>());
        assertEquals(Map.of("weapon:MAIN_HAND", 1.0), HeldWeaponSouls.sources(all.find("soul_knife"), false));
        // 2026-11-29 (the seat's R3, a placeholder): the Revenant Repeater declares the same field, 1 (RevenantRepeaterContentTest).
        assertEquals(Map.of("weapon:MAIN_HAND", 1.0), HeldWeaponSouls.sources(all.find("revenant_repeater"), false));
        int others = 0;
        for (WeaponDefinition w : all.all()) {
            if (w.id().equals("soul_knife") || w.id().equals("revenant_repeater")) continue;
            assertEquals(0.0, w.soulHarvesting(), w.id());
            others++;
        }
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 43 -> 44, ls content/weapons/*.yml | wc -l = 46
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 44 -> 45, ls content/weapons/*.yml | wc -l = 47
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 45 -> 46, ls content/weapons/*.yml | wc -l = 48
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 46 -> 47, ls content/weapons/*.yml | wc -l = 49
        assertEquals(47, others, "control: every other shipped weapon was asked (RESTATED 2026-12-22: 42 -> 43, + beehive, ls content/weapons/*.yml | wc -l = 45; RESTATED 2026-12-19: 43 -> 42, - voidren_eye, deleted, ls content/weapons/*.yml | wc -l = 44; RESTATED 2026-12-18, K1: 42 -> 43, + skreel_spear, ls content/weapons/*.yml | wc -l = 45; RESTATED 2026-12-18, R2: 41 -> 42, + voidren_eye, ls content/weapons/*.yml | wc -l = 44; RESTATED 2026-12-18, R1: 40 -> 41, + whisper_of_the_void, ls content/weapons/*.yml | wc -l = 43; RESTATED 2026-12-14: 33 -> 40, + the seven spears, ls content/weapons/*.yml | wc -l = 42; RESTATED 2026-12-12, B7: 30 -> 33, + the three gilded weapons, ls content/weapons/*.yml | wc -l = 35; ls content/weapons/*.yml | wc -l = 32, 2026-12-07: - dev_long_bow, deleted; 33, 2026-12-06: + dev_long_bow; 32, 2026-12-06: + slingshot; 31, 2026-12-01: + mini_golem_seeds; 30, 2026-12-01: + blaze_lantern; 29, 2026-11-29)");
        assertEquals("+1 Soul Harvesting", WeaponLoreLines.soulHarvestingLine(1.0), "the tooltip line, SEAT PLACEHOLDER");
        assertEquals("", WeaponLoreLines.soulHarvestingLine(0.0), "no line for a weapon granting none");
    }

    /** BEN: undead has no status ("its identity lies with souls"): undead.yml authors no applies_status (anchored). */
    @Test
    void undeadDamageAppliesNoStatus() throws IOException {
        List<String> undead = Files.readAllLines(content().resolve("elements").resolve("undead.yml"), StandardCharsets.UTF_8);
        assertTrue(undead.stream().anyMatch(l -> l.startsWith("display_name:")), "control: the file was read");
        assertFalse(undead.stream().anyMatch(l -> l.startsWith("applies_status:")), "no applies_status key at column 0");
        List<String> fire = Files.readAllLines(content().resolve("elements").resolve("fire.yml"), StandardCharsets.UTF_8);
        assertTrue(fire.stream().anyMatch(l -> l.startsWith("applies_status:")), "control: the anchored needle finds fire's");
    }

    private static List<Path> files(String dir) throws IOException {
        try (Stream<Path> s = Files.list(content().resolve(dir))) {
            return s.filter(p -> p.toString().endsWith(".yml")).toList();
        }
    }

    private static boolean names(Path file, String id) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8).contains(id);
    }

    /** BEN: loot only. No craft claim, no recipe, no loot or dev source (the world loot pass is not built). */
    @Test
    void itIsObtainedByNoRecipeAndNoLootSource() throws IOException {
        WeaponDefinition k = knife(new ArrayList<>());
        assertEquals(Optional.empty(), k.craftResult(), "no vanilla craft mints it");
        List<Path> recipes = files("recipes");
        assertTrue(recipes.size() >= 8, "control: the recipes were listed, " + recipes.size());
        assertTrue(recipes.stream().anyMatch(p -> { try { return names(p, "flint_staff"); } catch (IOException e) { throw new RuntimeException(e); } }),
                "control: the search finds a weapon a recipe does name");
        for (Path p : recipes) assertFalse(names(p, "soul_knife"), p.getFileName() + " names it");
        Path cascade = content().resolve("loot").resolve("cascade.yml");
        assertTrue(names(cascade, "flint_staff"), "control: the search finds a weapon the dev source does pool");
        try (Stream<Path> loot = Files.list(content().resolve("loot"))) {
            for (Path p : loot.filter(f -> f.toString().endsWith(".yml")).toList()) {
                assertFalse(names(p, "soul_knife"), p.getFileName() + " names it");
            }
        }
    }
}
