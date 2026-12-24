package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.combat.SpreadPattern;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RAPID GROWTH AS SHIPPED (the seat's brief of 2026-12-22, G1, G3, G5, G7; Ben: "Replace Fast and Fungal enchant with
 * Rapid Growth - +1/2/3 Spores"). It replaces Fast and Fungal, whose file is DELETED: the Blast Fungus's guaranteed enchant
 * (first in slot 0, only there, locked at level 0), a spread_count tune of +1 / +2 / +3; the REAL loader refuses the tune,
 * by name, on a weapon whose right click has no spread count to add to. The Blast Fungus's spread is a polygon and its flair
 * line is Ben's, byte for byte. No other weapon's spread moves.
 *
 * <p>THIS FILE WAS {@code FastAndFungalContentTest} UNTIL 2026-12-22 (moved with {@code git mv}). Its pins, each:
 * {@code itShipsAsBenRuledIt} is RE-POINTED at Rapid Growth (and pins Fast and Fungal ABSENT); the cut-to-zero fixture (120
 * and 119) STAYS, re-pointed at the COOLDOWN arm it always exercised, which no shipped enchant uses now but the loader still
 * judges; the 500-roll slot-0 pin is RE-POINTED at Rapid Growth; the press's behaviours pin (B2) STAYS unchanged, being about
 * WeaponFire, not the enchant.
 */
class RapidGrowthContentTest {

    private static final File CONTENT = Path.of("src", "main", "resources", "content").toFile();

    /** BEN, 2026-12-22, his exact words: "Add a flair line: A sack of fast growing mushrooms ..." (G5). */
    static final String BENS_FLAIR =
            "A sack of fast growing mushrooms picked from the nether that, when charged with mana, explode after a short delay.";

    private static Logger quiet(List<String> warnings) {
        Logger log = Logger.getLogger("RapidGrowthContentTest-" + System.nanoTime());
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

    private static WeaponRegistry weapons(Logger log) {
        return new WeaponLoader(log).loadAll(new File(CONTENT, "weapons"));
    }

    private static EnchantRegistry enchants(Logger log, WeaponRegistry weapons, File dir) {
        var elements = new ElementLoader(log).loadAll(new File(CONTENT, "elements"));
        return EnchantLoader.withWeapons(log, id -> elements.find(id).isPresent(), weapons::find, false).loadAll(dir);
    }

    @Test
    void itShipsAsBenRuledIt_andFastAndFungalIsGone() {
        List<String> warnings = new ArrayList<>();
        Logger log = quiet(warnings);
        EnchantRegistry all = enchants(log, weapons(log), new File(CONTENT, "enchants"));
        EnchantDefinition f = all.find("rapid_growth").orElseThrow(
                () -> new AssertionError("rapid_growth did not load: " + warnings));
        assertEquals(List.of(), warnings.stream().filter(w -> w.contains("rapid_growth")).toList());
        assertEquals("Rapid Growth", f.displayName());
        assertEquals("blast_fungus", f.weapon());
        assertTrue(f.guaranteed());
        assertEquals(3, f.maxLevel());
        var tune = assertInstanceOf(EnchantBehaviour.CastTune.class, f.behaviour());
        assertEquals(EnchantBehaviour.CastTune.Quantity.SPREAD_COUNT, tune.quantity());
        assertEquals(List.of(1.0, 2.0, 3.0), tune.valueByLevel(), "BEN: +1 / 2 / 3 Spores");
        assertTrue(all.find("fast_and_fungal").isEmpty(), "Fast and Fungal is deleted (replaced 2026-12-22 by Rapid Growth)");
        assertFalse(new File(CONTENT, "enchants/fast_and_fungal.yml").exists(), "its file is gone");
    }

    /** G7: the REAL loader refuses, by name, a spread_count tune on a right click with no spread count; the control loads. */
    @Test
    void theRealLoaderRefusesASpreadTuneOnACastWithNoSpread(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("no_spread.yml"), String.join("\n",
                "display_name: \"No Spread\"", "max_level: 1", "effect: cast_tune", "class: universal",
                "weapon: flint_staff", "cast_tune:", "  quantity: spread_count", "  value_by_level: [1]", ""),
                StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("a_ray.yml"), String.join("\n",
                "display_name: \"A Ray\"", "max_level: 1", "effect: cast_tune", "class: universal",
                "weapon: lapis_staff", "cast_tune:", "  quantity: spread_count", "  value_by_level: [1]", ""),
                StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("on_the_fungus.yml"), String.join("\n",
                "display_name: \"On The Fungus\"", "max_level: 1", "effect: cast_tune", "class: universal",
                "weapon: blast_fungus", "cast_tune:", "  quantity: spread_count", "  value_by_level: [1]", ""),
                StandardCharsets.UTF_8);
        List<String> warnings = new ArrayList<>();
        Logger log = quiet(warnings);
        EnchantRegistry r = enchants(log, weapons(log), dir.toFile());
        assertTrue(r.find("no_spread").isEmpty(), "a projectile with no spread: refused");
        assertTrue(r.find("a_ray").isEmpty(), "a ray: refused");
        assertTrue(r.find("on_the_fungus").isPresent(), "the control: the Blast Fungus's spread loads it");
        for (String id : List.of("no_spread", "a_ray")) {
            assertTrue(warnings.stream().anyMatch(w -> w.contains("'" + id + "'") && w.contains("no spread_count to tune")),
                    id + " by name: " + warnings);
        }
    }

    /** THE COOLDOWN ARM (Fast and Fungal's until 2026-12-22, kept): the loader REFUSES, by name, a cut that leaves 0 (120 - 120). */
    @Test
    void theRealLoaderRefusesACooldownCutToZero(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("too_fungal.yml"), String.join("\n",
                "display_name: \"Too Fungal\"", "max_level: 3", "effect: cast_tune", "class: universal",
                "weapon: blast_fungus", "cast_tune:", "  quantity: cooldown", "  value_by_level: [20, 40, 120]", ""),
                StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("fine_fungal.yml"), String.join("\n",
                "display_name: \"Fine Fungal\"", "max_level: 3", "effect: cast_tune", "class: universal",
                "weapon: blast_fungus", "cast_tune:", "  quantity: cooldown", "  value_by_level: [20, 40, 119]", ""),
                StandardCharsets.UTF_8);
        List<String> warnings = new ArrayList<>();
        Logger log = quiet(warnings);
        EnchantRegistry r = enchants(log, weapons(log), dir.toFile());
        assertTrue(r.find("too_fungal").isEmpty(), "refused");
        assertTrue(r.find("fine_fungal").isPresent(), "the control: 1 tick left loads");
        assertTrue(warnings.stream().anyMatch(w -> w.contains("too_fungal") && w.contains("blast_fungus/right_click")),
                "by name: " + warnings);
    }

    /** G1: over 500 seeded rolls, slot 0 of every fresh Blast Fungus offers it FIRST, locked at level 0; no other gear's. */
    @Test
    void itIsOfferedFirstInSlotZeroOfTheBlastFungusOnly() {
        Logger log = quiet(new ArrayList<>());
        WeaponRegistry w = weapons(log);
        EnchantRegistry e = enchants(log, w, new File(CONTENT, "enchants"));
        var roster = EnchantRollItems.roster(e.all());
        var cascade = new EnchantCandidatesLoader(log).load(new File(CONTENT, "enchant_candidates.yml"));
        WeaponDefinition fungus = w.find("blast_fungus").orElseThrow();
        var cls = GearItems.gearClassOf(fungus);
        Random random = new Random(526L);
        for (int i = 0; i < 500; i++) {
            EnchantState s = EnchantRoll.roll(fungus.id(), fungus.gearElement(), ShippedDurability.has(fungus), cls, roster,
                    cascade, random::nextDouble);
            EnchantCandidate first = s.slots().get(0).candidates().getFirst();
            assertEquals("rapid_growth", first.enchantId(), "roll " + i);
            assertEquals(0, first.level(), "locked, not pre-applied (G2)");
        }
        for (WeaponDefinition other : w.all()) {
            if (other.id().equals("blast_fungus")) continue;
            var pool = EnchantRoll.weaponPoolFor(other.id(), ShippedDurability.has(other), GearItems.gearClassOf(other), roster);
            assertTrue(pool.stream().noneMatch(p -> p.enchantId().equals("rapid_growth")), other.id());
        }
    }

    /** G5: Ben's flair line, every character, broken at spaces only; the file's history comment is kept. */
    @Test
    void theFlairLineIsBensExactWords() throws IOException {
        WeaponDefinition fungus = weapons(quiet(new ArrayList<>())).find("blast_fungus").orElseThrow();
        assertEquals(List.of("A sack of fast growing mushrooms picked", "from the nether that, when charged with",
                "mana, explode after a short delay."), fungus.flavor(), "the three lines (the breaks are CC'S CALL)");
        assertEquals(BENS_FLAIR, String.join(" ", fungus.flavor()), "joined at the breaks, it is Ben's sentence byte for byte");
        for (String line : fungus.flavor()) assertEquals(line.strip(), line, "no space lost or added at a break");
        String file = Files.readString(new File(CONTENT, "weapons/blast_fungus.yml").toPath(), StandardCharsets.UTF_8);
        assertTrue(file.contains("# NO FLAIR LINE. BEN 2026-12-12: \"Remove Flair Lines from the following: Lapis Staff, Cursed"
                + " Emerald, and Blast Fungus\"."), "the old comment stays as dated history");
    }

    /** G3: the Blast Fungus's spread is a polygon of three at 2.5, on a fused flight that comes down. */
    @Test
    void theBlastFungusSpreadIsAPolygon() {
        WeaponDefinition fungus = weapons(quiet(new ArrayList<>())).find("blast_fungus").orElseThrow();
        CastSpec.Projectile p = assertInstanceOf(CastSpec.Projectile.class,
                fungus.trigger("right_click").orElseThrow().ability().cast());
        assertEquals(CastSpec.Spread.polygon(3, 2.5), p.spread());
        assertTrue(p.fused() && p.gravity() > 0);
    }

    /**
     * G3: NO OTHER WEAPON'S SPREAD CHANGES BY ONE NUMBER. Every shipped weapon and ability with a spread, except the Blast
     * Fungus, is a RING, and its launch directions from {@link SpreadPattern} equal those of the ring algorithm as it stood
     * before 2026-12-22 (copied below, {@link #ringBefore}, from {@code SpreadPattern.directionsFor} at the base), at a grid
     * of aims. Exactly equal, not within a tolerance: the arithmetic is the same arithmetic.
     */
    @Test
    void everyOtherShippedSpreadFliesExactlyAsBefore() {
        List<String> warnings = new ArrayList<>();
        Logger log = quiet(warnings);
        List<AbilityDefinition> casts = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (WeaponDefinition w : weapons(log).all()) {
            for (TriggerBinding t : w.triggers()) {
                casts.add(t.ability());
                names.add(w.id() + "/" + t.input());
            }
        }
        for (AbilityDefinition a : new AbilityLoader(log).loadAll(new File(CONTENT, "abilities")).all()) {
            casts.add(a);
            names.add("ability " + a.id());
        }
        List<String> rings = new ArrayList<>();
        for (int i = 0; i < casts.size(); i++) {
            CastSpec cast = casts.get(i).cast();
            if (cast instanceof CastSpec.Volley v) cast = v.of();
            if (!(cast instanceof CastSpec.Projectile p) || p.spread() == null) continue;
            if (names.get(i).equals("blast_fungus/right_click")) {
                assertTrue(p.spread().polygon(), "the one polygon");
                continue;
            }
            assertFalse(p.spread().polygon(), names.get(i) + " stays a ring");
            for (double yaw : new double[]{0, 37, 123, 250}) {
                for (double pitch : new double[]{-90, -45, -10, 0, 20, 60, 90}) {
                    double y = Math.toRadians(yaw), pr = Math.toRadians(pitch);
                    Vec3 f = new Vec3(-Math.sin(y) * Math.cos(pr), Math.sin(pr), Math.cos(y) * Math.cos(pr));
                    Vec3 r = new Vec3(-Math.cos(y), 0, -Math.sin(y));
                    assertEquals(ringBefore(f, r, p.spread()), SpreadPattern.directionsFor(f, r, p.spread()),
                            names.get(i) + " yaw " + yaw + " pitch " + pitch);
                }
            }
            rings.add(names.get(i));
        }
        assertFalse(rings.isEmpty(), "CONTROL: the walk found the shipped ring spreads");
        System.out.println("RING SPREADS WALKED " + rings);
    }

    /** SpreadPattern.directionsFor's body as it stood before 2026-12-22 (base 10ad6bf4), the guard and comments left out. */
    private static List<Vec3> ringBefore(Vec3 forward, Vec3 right, CastSpec.Spread spread) {
        Vec3 f = forward.normalize();
        Vec3 r = right.normalize();
        Vec3 up = r.cross(f).normalize();
        double offset = Math.tan(Math.toRadians(spread.angleDegrees()));
        List<Vec3> directions = new ArrayList<>(spread.count());
        directions.add(f);
        int ring = spread.ringCount();
        for (int i = 0; i < ring; i++) {
            double phi = 2 * Math.PI * i / ring + Math.toRadians(spread.rotationDegrees());
            Vec3 lateral = r.scale(Math.cos(phi) * offset).add(up.scale(Math.sin(phi) * offset));
            directions.add(f.add(lateral).normalize());
        }
        return directions;
    }

    /** B2: the press reads the held weapon's behaviours ONCE and hands that list to the resolver and to every charge. */
    @Test
    void thePressHandsTheStampTheBehavioursItRead() throws IOException {
        String f = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/weapon/WeaponFire.java"))
                .replace("\r", "");
        assertTrue(f.contains("pressBehaviours =\n                new io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld("
                + "player.getWorld(), adapters)\n                        .behavioursOf(player.getUniqueId());"), "read at the press");
        // RESTATED 2026-12-24 (u8/l-gunslinger): the ordinary charge now carries his rate of fire after them; still three.
        assertEquals(1, f.split("weaponService\\.fire\\(caster, binding\\.get\\(\\), aim, pressBehaviours, shotRate\\)", -1).length - 1,
                "the ordinary charge, with them");
        assertEquals(2, f.split("weaponService\\.fire\\(caster, binding\\.get\\(\\), aim, pressBehaviours\\)", -1).length - 1,
                "the two summon charges, each with them");
        assertEquals(0, f.split("weaponService\\.fire\\(caster, binding\\.get\\(\\), aim\\)", -1).length - 1,
                "no charge without them");
    }
}
