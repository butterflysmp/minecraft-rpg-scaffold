package io.github.butterflysmp.rpg.paper.content;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * DEFT HANDS' ELIGIBILITY GATE, and it is a CONTENT INVARIANT, not a roll-pool filter (PLAN-deft-hands.md section
 * 3): {@code deft_hands.yml} is {@code class: ranger}, and {@code EnchantRoll.poolFor} filters on class alone -- the
 * roster carries no weapon -- so the enchant enters EVERY ranger weapon's pool. On one with no reload it would render
 * "-30% Reload Time" and grant ZERO. This test makes that state unbuildable for every ranger weapon but the one named
 * exemption. {@link ExpandedQuiverContentInvariantTest}'s sibling, and deliberately NOT folded into it.
 *
 * <p><b>THE EXEMPTION IS GONE, 2026-11-21.</b> Its one weapon, {@code hunters_bow}, was deleted with the other dev
 * weapons, so every ranger weapon now authors a reload and the gate below has no exception at all. The paragraph
 * beneath this one is kept as the record of the finding.
 *
 * <p><b>It asserts {@code reload_ticks} DIRECTLY</b>, although {@code WeaponDefinition} already enforces magazine
 * &lt;=&gt; reload in both directions ({@code WeaponQuiverDefinitionTest}). Leaning on that would make this gate
 * silently open the day the authoring rule is relaxed; asserting the quantity the enchant actually reads cannot.
 *
 * <p><b>{@code hunters_bow} is exempt and CAN roll Deft Hands uselessly: a FINDING, not a special case</b> (the
 * seat's ruling, 2026-11-06). It is a dev weapon in the deletion set, as for Expanded Quiver.
 *
 * <p><b>RESTATED 2026-12-23 (u8/e-bow-refill, the seat's R1).</b> Ben: "Bows no longer reload." "Deft Hands on a bow: +1/2/3
 * arrows a second." So the quantity the enchant moves is a reload on a weapon that has one, or, on a bow, the refill of the
 * player's quiver; the pool holds exactly the weapons with either. WHICH weapons roll it has not changed.
 */
class DeftHandsContentInvariantTest {

    /**
     * The ranger weapons: boltor, dragons_breath, dragons_plume, locust, short_bow, withered_shortbow. 8 -> 6 on
     * 2026-11-21, when hunters_bow and quiver_stone were deleted (recounted: grep -lE '^class:\s*ranger\s*$'
     * paper/src/main/resources/content/weapons/*.yml).
     *
     * <p><b>6 -&gt; 8 on 2026-11-22: bow and crossbow added</b> (recounted with the same grep). THE PATTERN DOES NOT SEE
     * breacher, whose class and reload_ticks lines carry a trailing "# BEN" comment: a pre-existing blind spot of this
     * row (it read 6 without breacher on the base too). The pool rows below load real definitions and include it.
     */
    // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 13 -> 14 (the same grep)
    private static final int KNOWN_RANGER_WEAPONS = 14;   // 2026-12-18 (R1): + whisper_of_the_void (RESTATED: 12 -> 13; the same grep). 2026-12-12: + gilded_slingshot, + gilded_bow, + gilded_crossbow (RESTATED, B7: 9 -> 12; the same grep). 2026-12-07: - dev_long_bow (deleted). 2026-12-06: + dev_long_bow (S11); + slingshot (the same grep; no store, so the pool rows drop both enchants)

    /** The weapons the reload pattern matches: the ranger weapons above but the Crossbow, which has no reload. */
    private static final List<String> KNOWN_RELOADING_WEAPONS = List.of("boltor", "dragons_breath", "locust");   // 2026-12-23 (R1): 7 -> 3, the bows' reload_ticks removed (Ben: "Bows no longer reload."); by id. 2026-12-07: - dev_long_bow (deleted). 2026-12-06: + dev_long_bow (S11), a copy of the Bow

    /** {@code class: ranger} at column 0 -- the weapon's OWN class, never a nested one. */
    private static final Pattern RANGER_CLASS = Pattern.compile("(?m)^class:\\s*ranger\\s*$");

    /** {@code reload_ticks: <n>} at column 0, with {@code n >= 1} (a 0 authors no reload). */
    private static final Pattern RELOAD_TICKS = Pattern.compile("(?m)^reload_ticks:\\s*[1-9]\\d*\\s*$");

    private static Path contentRoot() {
        try {
            var url = DeftHandsContentInvariantTest.class.getResource("/content");
            assertNotNull(url, "bundled content is missing from the test classpath entirely");
            return Path.of(url.toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<Path> weaponYaml() {
        try (Stream<Path> files = Files.walk(contentRoot().resolve("weapons"))) {
            return files.filter(p -> p.toString().endsWith(".yml")).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String read(Path p) {
        try {
            return Files.readString(p, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String idOf(Path p) {
        String name = p.getFileName().toString();
        return name.substring(0, name.length() - ".yml".length());
    }

    /** THE POSITIVE CONTROL: the walk finds the weapons, and the reload pattern finds the reloads it should. */
    @Test
    void theWeaponContentIsREACHABLEAndTheReloadPatternMatches() {
        List<Path> weapons = weaponYaml();
        assertFalse(weapons.isEmpty(), "the weapon walk found NO yaml at all -- the scan is blind");
        List<String> ranger = new ArrayList<>();
        List<String> reloading = new ArrayList<>();
        for (Path p : weapons) {
            String body = read(p);
            if (RANGER_CLASS.matcher(body).find()) ranger.add(idOf(p));
            if (RELOAD_TICKS.matcher(body).find()) reloading.add(idOf(p));
        }
        assertEquals(KNOWN_RANGER_WEAPONS, ranger.size(), "ranger weapons found: " + ranger);
        assertEquals(KNOWN_RELOADING_WEAPONS, reloading.stream().sorted().toList(),
                "weapons the reload pattern matched: " + reloading + " -- if it matches none, the gate below "
                        + "is measuring nothing");
        assertTrue(reloading.contains("boltor"), "the control: the Boltor authors reload_ticks 60");
    }

    /**
     * WHAT THIS ASSERTS SINCE THE SEAT'S RULING H (2026-11-22): every ranger weapon whose REAL roll pool can hold
     * deft_hands authors a reload, and every one that authors a reload still has it in its pool. It asserted "every ranger
     * weapon authors a reload" until then, because the pool filtered on class alone. Now the pool itself applies the
     * enchant's declared requirement ({@code requires: reload}), so a ranger weapon with no reload (the Crossbow) passes
     * BECAUSE THE ENCHANT CANNOT REACH IT, not because it is excused. NO exemption list exists or may be added.
     *
     * <p>RESTATED 2026-12-23 (R1): "authors a reload, or its rounds are the player's quiver", and every weapon that rolls it
     * by name, the seven bows (2026-12-24: + tattered_bow) apart from the crossbows.
     */
    @Test
    void everyRangerWeaponThatCanRollDeftHandsAuthorsAReload() {
        var roll = RollPools.load();
        List<String> offenders = new ArrayList<>();
        List<String> reached = new ArrayList<>();
        for (var w : roll.weapons().all()) {
            if (w.weaponClass() != io.github.butterflysmp.rpg.core.weapon.WeaponClass.RANGER) continue;
            boolean rolls = roll.after(w).contains("deft_hands");
            if (rolls) reached.add(w.id());
            if (rolls != (w.reloadTicks() > 0 || w.roundStore().players())) offenders.add(w.id() + " reload_ticks=" + w.reloadTicks() + " rolls=" + rolls);
        }
        assertTrue(offenders.isEmpty(),
                "deft_hands' pool and the reload disagree: " + offenders + " -- on a weapon with no reload it would "
                        + "render \"-N% Reload Time\" while granting ZERO; on one with a reload it was lost");
        assertTrue(reached.contains("boltor"), "CONTROL: the Boltor's pool holds deft_hands, so the row can see a hit");
        java.util.Set<String> bows = new java.util.TreeSet<>();
        for (var w : roll.weapons().all()) if (w.roundStore().players()) bows.add(w.id());
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): a bow, six -> seven
        assertEquals(java.util.Set.of("bow", "dragons_plume", "gilded_bow", "short_bow", "tattered_bow", "whisper_of_the_void", "withered_shortbow"),
                bows, "the seven bows");
        assertTrue(reached.containsAll(bows), "every bow rolls it: " + reached);
        assertEquals(List.of("boltor", "breacher", "crossbow", "dragons_breath", "gilded_crossbow", "locust"),
                reached.stream().filter(id -> !bows.contains(id)).sorted().toList(), "and these that are not bows");
    }

    /** The requirement is declared BESIDE THE ENCHANT, so the pool's filter is not silently absent. */
    @Test
    void deftHandsDeclaresTheQuantityItReads() {
        assertEquals(io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.RELOAD,
                RollPools.load().enchants().find("deft_hands").orElseThrow().requires());
    }

    // theExemptionSetHoldsExactlyTheOneDevWeaponItWasWrittenFor DELETED 2026-11-21: the exemption set it pinned held only
    // hunters_bow, deleted that day, and the set is gone. A new exemption would be a new, reviewed list.
}
