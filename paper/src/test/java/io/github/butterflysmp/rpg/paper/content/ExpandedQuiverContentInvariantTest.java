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
 * <b>THE ENFORCER FOR EXPANDED QUIVER'S ROLL GATE: A RANGER WEAPON WITH NO MAGAZINE WOULD RENDER AN
 * HONEST-LOOKING TOOLTIP FOR NOTHING.</b>
 *
 * <p><b>SUPERSEDED IN PART, 2026-12-07 (the seat's E1):</b> Expanded Quiver is {@code class: armor},
 * {@code armor_slot: legs}, and moves the PLAYER's quiver, so it reaches no weapon at all. The rows below now pin that,
 * and the account that follows is KEPT as the record of the ranger shape it was written for.
 *
 * <p>{@code expanded_quiver.yml} is {@code class: ranger}, so it enters the roll pool of EVERY ranger
 * weapon. Its effect resolves a MAGAZINE. A ranger weapon that authors no {@code quiver_size} would
 * therefore roll the enchant, render <i>"+2 Quiver Arrows"</i>, and grant <b>zero</b> -- which is the
 * exact defect Slice D was organised around and eliminated three times in the arithmetic. This is
 * that defect arriving through the ROLL TABLE instead.
 *
 * <h2>WHY A TEST AND NOT A GATE OR A VALIDATOR ARM</h2>
 *
 * <p>The obvious homes cannot see what they would need to:
 *
 * <ul>
 *   <li><b>The roll</b> keys purely on {@link io.github.butterflysmp.rpg.core.weapon.GearClass} --
 *       {@code EnchantRoll.roll(EnchantRoll.Has.EVERY, gearClass, roster, rng)} is handed {@code (id, gearClass)} pairs and
 *       no weapon at all, so it cannot ask whether a magazine exists.
 *   <li><b>The tooltip</b> ({@code EnchantEffectLine}) receives a {@code GearClass}, not a
 *       {@code WeaponDefinition}, so it cannot render an {@code inert:} line for this case the way it
 *       does for a class mismatch.
 *   <li><b>{@code ContentValidator.validateEnchants}</b> receives only the enchants, so it cannot see
 *       the weapons.
 * </ul>
 *
 * <p>Each could be taught to, and each is a signature change rippling through its callers. <b>This
 * check needs neither, is build-time rather than boot-time, and CANNOT BE BUILT PAST</b> -- which is
 * strictly stronger than {@code ContentValidator}, whose own javadoc is explicit that it <i>"warns;
 * never throws"</i>. Same argument, same shape, as {@code ScorchContentInvariantTest}.
 *
 * <p><b>It is a mechanical check rather than a review obligation</b>, which is the property that
 * matters: the difference between <i>inert by design and visible in the content</i> and <i>inert in a
 * way only a player discovers</i>.
 *
 * <h2>IT MUST FAIL LOUDLY WHEN IT DISCOVERS NOTHING</h2>
 *
 * <p>This DISCOVERS rather than asserts -- it walks a directory looking for files -- and
 * {@code CLAUDE.md} records that failure mode twice: a scan finding zero items reads exactly like a
 * scan that ran and found nothing wrong. So the ranger count below is <b>asserted, not logged</b>.
 */
class ExpandedQuiverContentInvariantTest {

    /**
     * Ranger weapons in shipped content, as first written: {@code boltor}, {@code dragons_plume}, {@code locust},
     * {@code quiver_stone}, {@code dragons_breath}, {@code hunters_bow} ({@code quiver_stone} and {@code hunters_bow} are dev
     * weapons, deleted 2026-11; the current six are listed at the foot of this comment). <b>Asserted rather than
     * logged</b>, so a regex that stops matching the schema reddens instead of reporting a clean
     * verdict over an empty set.
     *
     * <p>Expected to CHANGE, and in both directions -- the dev-weapon deletion removes two of these.
     * Update it with the content; do not relax it to a lower bound.
     *
     * <p><b>4 -> 5 when {@code dragons_plume.yml} landed, and this row is what noticed.</b> It is a
     * deliberate edit to a named count rather than a relaxation: the Plume is a REAL ranger weapon
     * that authors {@code quiver_size: 25}, so
     * {@link #everyRangerWeaponAuthorsAMagazine} passes on it unchanged and
     * Expanded Quiver rolling onto it grants ACTUAL arrows -- the opposite of {@code hunters_bow},
     * which is exempt by name precisely because it has no magazine for the enchant to enlarge.
     *
     * <p><b>5 -> 6 when {@code dragons_breath.yml} landed, and this row noticed again</b> -- on the
     * first full-reactor run of that slice, which is the behaviour this constant exists for. Same
     * reasoning as the Plume: it authors {@code quiver_size: 5}, so the invariant below passed on it
     * unedited and only the population count moved.
     *
     * <p><b>AND IT IS THE STEEPEST MAGAZINE THE ENCHANT HAS EVER ROLLED ONTO.</b> A flat {@code +3}
     * is {@code +60%} of five, against {@code +25%} on the Locust -- so
     * {@code expanded_quiver.yml}'s "nearly uniform in effect" argument now has a counter-example,
     * and that file's table was updated in the same slice. <b>Recorded here because this is the row
     * a future author meets first</b>, and the interesting fact about a sixth ranger weapon is not
     * that there are six.
     *
     * <p><b>6 -> 7 on 2026-09-29, LEGACY-A: {@code short_bow}</b>, the old project's instant bow
     * (PLAN-legacy-port.md 2.3). It authors {@code quiver_size: 8} (the Boltor's, provisional), so the
     * invariant below passed on it unedited, as it did for the Plume. It is NOT in the dev-weapon exemption set.
     *
     * <p><b>7 -> 8 on 2026-10-01, WITHERED-SHORTBOW: {@code withered_shortbow}</b> (PLAN-wither.md 9). This test's
     * own discovery found it ("expected 7 ranger weapons, found [..., withered_shortbow]"). It authors
     * {@code quiver_size: 8} (provisional), so the invariant below passed on it unedited.
     *
     * <p><b>8 -> 6 on 2026-11-21: {@code hunters_bow} and {@code quiver_stone} deleted</b> with the other dev weapons.
     * Recounted: {@code grep -lE '^class:\s*ranger\s*$' paper/src/main/resources/content/weapons/*.yml} lists boltor,
     * dragons_breath, dragons_plume, locust, short_bow and withered_shortbow.
     *
     * <p><b>6 -&gt; 8 on 2026-11-22: bow and crossbow added</b> (the same grep). It does not see breacher, whose class
     * line carries a trailing "# BEN" comment: a pre-existing blind spot of this row; the pool rows load real definitions.
     */
    // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 13 -> 14 (the same grep)
    private static final int KNOWN_RANGER_WEAPONS = 14;   // 2026-12-18 (R1): + whisper_of_the_void (RESTATED: 12 -> 13; the same grep). 2026-12-12: + gilded_slingshot, + gilded_bow, + gilded_crossbow (RESTATED, B7: 9 -> 12; the same grep). 2026-12-07: - dev_long_bow (deleted). 2026-12-06: + dev_long_bow (S11); + slingshot (the same grep; no store, so the pool rows drop both enchants)

    // THE ONE EXEMPTION WENT WITH ITS WEAPON, 2026-11-21. EXEMPT_DEV_WEAPONS held only hunters_bow (class: ranger, no
    // quiver_size), exempt because it was scheduled for deletion (ruled 2026-09-12). It was deleted that day, so every
    // ranger weapon now authors a magazine and the invariant below has no exception. A new exemption would be a new,
    // reviewed list, never a quiet append.

    /** {@code class: ranger} at column 0 -- the weapon's OWN class, never a nested one. */
    private static final Pattern RANGER_CLASS = Pattern.compile("(?m)^class:\\s*ranger\\s*$");

    /** {@code quiver_size:} at column 0. ANCHORED, so prose naming the key is not mistaken for it. */
    private static final Pattern QUIVER_SIZE = Pattern.compile("(?m)^quiver_size:\\s*\\d+\\s*$");

    private static Path contentRoot() {
        try {
            var url = ExpandedQuiverContentInvariantTest.class.getResource("/content");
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

    @Test
    void theWeaponContentIsREACHABLEAndHoldsTheRangerWeaponsExpected() {
        // THE POSITIVE CONTROL. Everything below is a search; a search that cannot find its haystack
        // must say so rather than reporting a clean needle count.
        List<Path> weapons = weaponYaml();
        assertFalse(weapons.isEmpty(),
                "the weapon walk found NO yaml at all -- the scan is blind, and a blind scan reports "
                        + "zero problems exactly like a clean one");

        List<String> ranger = new ArrayList<>();
        for (Path p : weapons) {
            if (RANGER_CLASS.matcher(read(p)).find()) ranger.add(idOf(p));
        }
        assertEquals(KNOWN_RANGER_WEAPONS, ranger.size(),
                "expected " + KNOWN_RANGER_WEAPONS + " ranger weapons, found " + ranger
                        + " -- if content moved, update the constant; if the regex stopped matching "
                        + "the schema, the check below is measuring nothing");
    }

    /**
     * THE INVARIANT. Every ranger weapon authors a magazine (until 2026-11-21: "or is a named dev weapon on its way
     * out"; that one weapon was deleted).
     *
     * <p>Reddens the day someone ships a ranger weapon with no {@code quiver_size} while
     * {@code expanded_quiver.yml} is {@code class: ranger}. The fix is then a deliberate choice
     * between authoring a magazine, narrowing the enchant's gate, or teaching the roll to ask -- and
     * the point is that it is a CHOICE rather than a silent tooltip.
     */
    /**
     * WHAT THIS ASSERTS SINCE THE SEAT'S RULING H (2026-11-22): every ranger weapon whose REAL roll pool can hold
     * expanded_quiver authors a magazine, and every one that authors a magazine still has it in its pool. It asserted
     * "every ranger weapon authors a magazine" until then, because the pool filtered on class alone. Now the pool applies
     * the enchant's declared requirement ({@code requires: quiver}), so a ranger weapon with no magazine (the Crossbow)
     * passes BECAUSE THE ENCHANT CANNOT REACH IT, not because it is excused. NO exemption list exists or may be added.
     */
    /**
     * SINCE THE SEAT'S E1 (2026-12-07; Ben: "Instead we will place it onto leggings as a legging specific
     * enchantment."): NO WEAPON ROLLS IT, ranger or not. The quantity it moves is now the PLAYER's quiver, which every
     * player has (24 at base), and it rolls on leggings alone ({@code ExpandedQuiverLeggingsTest}). Until then this row
     * asserted "a ranger weapon rolls it exactly when it authors a magazine", and the Boltor was its control. The
     * control is now a ranger enchant the Boltor still rolls.
     */
    @Test
    void noWeaponRollsExpandedQuiver() {
        var roll = RollPools.load();
        List<String> offenders = new ArrayList<>();
        int asked = 0;
        for (var w : roll.weapons().all()) {
            if (roll.after(w).contains("expanded_quiver")) offenders.add(w.id());
            asked++;
        }
        assertTrue(offenders.isEmpty(), "a weapon rolls expanded_quiver: " + offenders);
        assertTrue(asked > 30, "the control: every weapon was asked (" + asked + ")");
        assertTrue(roll.after(roll.weapons().find("boltor").orElseThrow()).contains("deft_hands"),
                "CONTROL: the Boltor's pool was read, and holds deft_hands");
    }

    /**
     * It declares NO requirement since E1: a leggings slot has no magazine to require, and the player's quiver it moves
     * exists on everyone. It was {@code requires: quiver} (ruling H, 2026-11-22) while it rolled on weapons.
     */
    @Test
    void expandedQuiverDeclaresNoRequirementOnLeggings() {
        assertEquals(io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Requires.NONE,
                RollPools.load().enchants().find("expanded_quiver").orElseThrow().requires());
    }

    // theExemptionSetHoldsExactlyTheOneDevWeaponItWasWrittenFor DELETED 2026-11-21 with the set it pinned (hunters_bow
    // only, deleted that day).
}
