package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.combat.Scorch;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>THE ENFORCER FOR {@link Scorch#UNDECLARED_CAP}'S OWN INVARIANT. A RULE THAT LIVES ONLY IN A
 * COMMENT GETS BUILT PAST.</b>
 *
 * <p>The constant is 2.0 <i>because</i> that is the smallest fire damage any shipped content
 * declares, and the rule that fixes it is: <b>an undeclared cap must never exceed the smallest
 * declared one</b>, so an author who forgets to declare a damage number cannot get a STRONGER scorch
 * than an author who declares one. Author a fire ability at 1.5 tomorrow and the constant silently
 * violates its own documented invariant, in exactly the direction the rule exists to prevent -- and
 * nothing else in the build would notice.
 *
 * <p>It is a BUILD-time check rather than a boot-time one on purpose. {@code ContentValidator}'s own
 * javadoc is explicit -- <i>"Warns; never throws. A typo in the 400th weapon must not take the server
 * down"</i> -- so it names problems, it does not fail. This cannot be built past, which is stronger.
 * (A matching {@code ContentValidator} arm covers content that did not exist at build time: datapack
 * reloads and operator-authored files outside the jar.)
 *
 * <h2>IT MUST FAIL LOUDLY WHEN IT DISCOVERS NOTHING</h2>
 *
 * This DISCOVERS rather than asserts -- it walks a directory looking for files -- and CLAUDE.md
 * records that failure mode twice: {@code getResource("content/")} on a shaded jar returns a non-null
 * URL whose stream is empty, so a scan that finds zero files reads exactly like a scan that ran and
 * found nothing wrong. <b>So the counts below are asserted, not merely logged.</b> If the walk stops
 * finding scorch appliers, this test reddens rather than passing vacuously.
 */
class ScorchContentInvariantTest {

    /**
     * Every site whose damage ACCRUES scorch in shipped content. Asserted, not logged.
     *
     * <p><b>This counted `status_id: scorch` and now counts `element: fire` damage effects.</b> The
     * nine explicit applications were stripped in the content pass -- fire declares
     * applies_status, so naming the status beside every fire damage effect was saying the same
     * thing twice, from two cap bases and two stack rules.
     *
     * <p><b>IT WAS NOT SET TO ZERO, AND THAT IS THE WHOLE POINT OF THE GUARD.</b> A scan asserting
     * that it finds nothing cannot tell "correctly empty" from "the regex stopped matching the
     * schema" -- which is the defect CLAUDE.md records twice and the reason this file exists. So
     * the count was re-pointed at what now carries the invariant rather than retired: the cap basis
     * is a damage amount either way, and there are MORE of them than there were explicit statuses.
     *
     * <p><b>12 -> 13 on 2026-09-22, when {@code dragons_breath} changed element from kinetic to
     * fire, and this row is what noticed</b> -- on the first full-reactor run after the rebrand,
     * which is the behaviour this constant exists for. One new site: the weapon's single literal
     * {@code damage} effect.
     *
     * <p><b>AND ONE SITE IS NOT ONE ACCRUAL, WHICH IS THE INTERESTING PART AND IS WHY IT IS
     * RECORDED HERE.</b> That single authored site fires SEVEN payloads per press -- the weapon is
     * a spread -- so it is the first content site in the tree whose accrual count per press is not
     * one. <b>It buys no extra burn</b>: scorch's stack count has no consumer, the cap is
     * overwritten by the most recent applier with the same number six times, and the window is
     * merely refreshed. Executed rather than reasoned, in {@code SevenArrowScorchTest}.
     *
     * <p>So this constant counts AUTHORED SITES and not accrual events, and the two have now
     * diverged. Said plainly because a future reader counting fire weapons to predict this number
     * will be right, and a future reader counting fire HITS will not.
     *
     * <p><b>13 -> 14 on 2026-09-25, the Ability Stone slice: -1 +2, measured AFTER {@code ./mvnw clean}.</b>
     * Minus one: the dev weapon {@code ability_stone} was deleted, and its thrown ember's burst carried
     * one {@code element: fire} damage site. Plus two: {@code ultimate_placeholder_ranger} (one
     * {@code damage}) and {@code ultimate_placeholder_mage} (one {@code damage} inside its {@code burst}),
     * both PLACEHOLDERS. The first run read 15 because Maven's resource copy had left the deleted file
     * in {@code target/} -- {@code ContentFreshnessTest} named it on the same run.
     *
     * <p><b>14 -> 17 on 2026-09-26, the build system's slice 5: +3, one per aspect that APPENDS fire damage</b>
     * -- {@code searing_lance}'s burst, {@code banked_embers}' ember burst and {@code cinder_wake}'s area, all
     * PLACEHOLDERS in {@code content/aspects/}. Counted per file with this test's own pattern; {@code
     * lingering_sun} only modifies numbers and adds none. An aspect's appended damage accrues scorch like any
     * other fire damage: it reaches the same {@code EffectApplier}.
     *
     * <p><b>17 -> 17 on 2026-09-27, Recall (PLAN-build-system.md section 7): -2 +2, a count that did not move
     * while four sites did.</b> Minus two: {@code rekindle.yml}'s ember burst (Recall throws no embers,
     * ruling 24) and {@code banked_embers.yml} (deleted, ruling 26). Plus two: {@code fragment_ember_cache}'s burst
     * (Rekindle's, moved, ruling 27) and {@code recall_updraft}'s ring burst (ruling 32). Counted per file with
     * this test's own pattern; the unchanged total is not evidence that nothing changed.
     *
     * <p><b>17 -> 21 on 2026-09-29, the Fire Melee cell (PLAN-melee-class.md slice M1): +4, all PLACEHOLDERS.</b>
     * {@code active_placeholder_melee} carries two (the direct hit and its burst), {@code
     * active_placeholder_melee_thrust} one and {@code ultimate_placeholder_melee} one, inside its burst. The two
     * new aspects only modify numbers and add none. Recount with this test's own pattern.
     *
     * <p><b>21 -> 23 on 2026-09-29, LEGACY-A (PLAN-legacy-port.md): +2, both {@code blaze_kings_staff}.</b> Its
     * Fireball's direct hit and its Smolder burst. {@code short_bow} is kinetic and adds none. Counted per file with
     * this test's own pattern (blaze 2, short bow 0; control: {@code flint_staff} 1), not by adding the delta.
     *
     * <p><b>23 -> 22 on 2026-09-29, the same slice, before any boot: Smolder removed</b> (Ben: "Let's remove the
     * smolder ability on the blaze kings staff"). Its burst was one site. This test's own discovery reads 22, and
     * the per-file count gives {@code blaze_kings_staff} 1 (control: {@code flint_staff} 1).
     *
     * <p><b>22 -> 21 on 2026-09-29, still before any row was read: the staff left LEGACY-A.</b> Ben wants a real
     * fireball in straight flight on right-click, which needs engine work, so the staff moves to LEGACY-B (the seat).
     * This test's own discovery reads 21, M1's figure: LEGACY-A now adds no fire site ({@code short_bow} is kinetic).
     *
     * <p><b>21 -> 22 in LEGACY-B: the staff is re-added</b>, as a right-click fireball with one fire damage site.
     * This test's own discovery reads 22 (the first run after the re-add reddened with "expected 21 ... found 22").
     *
     * <p><b>22 -> 21 in MELEE M2 (PLAN-melee-class.md section 8): {@code active_placeholder_melee_thrust}
     * deleted</b>, one site. {@code sunder} is kinetic and adds none. Counted per file with this test's own pattern
     * (thrust 1 at the base, sunder 0; control: {@code flint_staff} 1); the run before this edit reddened with
     * "expected 22 ... found 21".
     *
     * <p><b>21 -> 18 on 2026-11-21: the four dev weapons deleted</b> (feat/remove-dev-weapons). {@code emberblade} had
     * two (its swing's weapon_damage and its Fireball's burst damage) and {@code hunters_bow} one (its shot's
     * weapon_damage); {@code ironblade} and {@code quiver_stone} were kinetic. The run after the deletion reddened with
     * "expected 21 ... found 18"; at the base, an indented {@code element: fire} grep reads emberblade 2, hunters_bow 1.
     *
     * <p><b>18 -> 17 on 2026-11-21: {@code ember_staff} deleted</b> (feat/ember-staff-deleted, Ben: "The Ember staff is
     * also a dev weapon and should be slated for deletion"). One site: its Ember Bolt's burst {@code damage}, element
     * fire. The run after the deletion reddened with "expected 18 fire damage sites in content, found 17". The new
     * {@code crystal_shard_staff} is kinetic and adds none.
     *
     * <p><b>17 -> 18 on 2026-11-22: {@code living_lantern} added</b> (feat/living-lantern), one site: its Lantern's
     * Breath {@code damage}, element fire (Ben: "Fire element"). Its visuals carry no element. The run before this edit
     * reddened with "expected 17 fire damage sites in content, found 18".
     *
     * <p><b>18 -> 19 on 2026-11-23: {@code airburst_flames} added</b> (feat/airburst-flames), one site: its {@code airburst:}
     * block's {@code element: fire}, the bursts' damage (Ben's 25 / 30 / 35, the lantern's element). An enchant file, not a
     * weapon: the first fire damage site under content/enchants. The run before this edit reddened with "expected 18 fire
     * damage sites in content, found 19".
     *
     * <p><b>19 -> 19 on 2026-11-27, Smolder (feat/smolder): -1 +1, a count that did not move while two sites did.</b>
     * Minus one: {@code ultimate_placeholder_mage} deleted (its burst's {@code damage}). Plus one: {@code smolder}'s
     * {@code damage 160 element: fire}, its only effect (the seat's A1: Scorch by the element, no status step). The full
     * reactor run on the branch read green at 19; the unchanged total is not evidence that nothing changed.
     *
     * <p><b>19 -> 19 on 2026-11-27, Solar Flare (feat/solar-flare): -1 +1, again.</b> Minus one:
     * {@code ultimate_placeholder_ranger} deleted (its {@code damage 30 element: fire}). Plus one: {@code solar_flare}'s
     * {@code damage 250 element: fire}, its only effect, which its three rings land (F6: no status step). The full reactor
     * run on the branch read green at 19.
     *
     * <p><b>19 -> 23 on 2026-12-11, all 28 pairs (build/a-all-pairs): +4.</b> The three fire placeholders the Fire
     * Summoner offers, copies of Ben's Fire Melee placeholders in fire: {@code placeholder_active_a_fire} +2 (its direct
     * {@code damage 9} and its burst's {@code damage 5}), {@code placeholder_active_b_fire} +1 (its burst's
     * {@code damage 9}), {@code placeholder_ultimate_fire} +1 (its burst's {@code damage 25}). The other eighteen
     * placeholders are of other elements. Predicted +4 before the run; the run read 23.
     *
     * <p><b>23 -> 22 on 2026-12-20, Shatter Step (update 6 piece two): -2 +1.</b> Minus two: Ember Step's fire hit (it
     * became {@code shatter_step}, whose hit is KINETIC, on Ben's words) and {@code cinder_wake}'s area (deleted, Ben).
     * Plus one: {@code fragment_ember_step}'s trail damage, 10 fire. That site is written in BLOCK form on purpose: this
     * pattern finds an inline map's {@code element: fire} only when the map ends after it, so
     * {@code { type: damage, amount: 10, element: fire, gear_score: own }} would have been missed (measured: the first run
     * read 21 with it inline). Predicted 22 for the block form.
     *
     * <p><b>22 -> 19 on 2026-12-20, Purify (update 6 piece three): -3.</b> {@code solar_grenade} was deleted (Ben: "Fire
     * Mage remove Solar Lance and Solar Grenade"), with its three fire sites: its direct {@code damage 8}, its burst's
     * {@code damage 6} and its field's {@code damage 2}. Purify deals nothing. Predicted 19 before the run.
     *
     * <p><b>19 -> 20 on 2026-12-21, Time Bomb (update 7 piece p): +1.</b> {@code time_bomb.yml}'s burst carries one
     * {@code recorded_damage} with {@code element: fire}; it reaches the same {@code applyDamage}, so it accrues scorch as
     * any fire hit does. The run before this edit reddened with "expected 19 fire damage sites in content, found 20".
     */
    // Joined 2026-12-22: 20 -> 21 fire damage sites (Inferno\x27s + Time Bomb\x27s recorded_damage fire) (Time Bomb on Levitate) at this position in the line
    private static final int KNOWN_FIRE_DAMAGE_SITES = 21;   // RESTATED 2026-12-22 (Inferno, update 7): + inferno.yml's damage 80 fire, 19 -> 20

    /**
     * An EFFECT-LEVEL `element: fire`, block or inline-map. INDENTED on purpose: a bare
     * `element: fire` at column 0 is the OWNER element of a weapon, ability or pool -- 13 such
     * lines at the build system's slice 2, counted `grep -rcE '^element: fire' content/` -- and those are not damage sites. Counting them would inflate the guard with
     * declarations that carry no cap.
     */
    private static final Pattern FIRE_DAMAGE =
            Pattern.compile("(?m)^\\s+element:\\s*fire\\b|element:\\s*fire\\s*\\}");

    /** `amount: <n>` on a damage effect. The cap basis. */

    private static Path contentRoot() {
        try {
            var url = ScorchContentInvariantTest.class.getResource("/content");
            assertNotNull(url, "bundled content is missing from the test classpath entirely");
            return Path.of(url.toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<Path> yamlUnder(Path root) {
        try (Stream<Path> files = Files.walk(root)) {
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

    @Test
    void theBundledContentIsREACHABLEAndNonEmpty() {
        // THE POSITIVE CONTROL. Everything below is a search; a search that cannot find the haystack
        // must say so rather than reporting a clean needle count.
        List<Path> yaml = yamlUnder(contentRoot());
        assertFalse(yaml.isEmpty(), "the content walk found NO yaml at all -- the scan is blind, and "
                + "a blind scan reports zero problems exactly like a clean one");
        assertTrue(yaml.size() > 40,
                "expected the full shipped content tree, found only " + yaml.size() + " files");
        try (InputStream in = getClass().getResourceAsStream("/content/statuses/scorch.yml")) {
            assertNotNull(in, "scorch.yml itself is not on the classpath -- the scan is looking in the "
                    + "wrong place");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * THE DISCOVERY GUARD, WHICH IS WHAT SURVIVED. It walks the bundled content and asserts it found
     * the fire damage sites it expects, so a scan that stops matching the schema reddens instead of
     * reading as a clean verdict.
     *
     * <h2>THE CAP COMPARISON THAT USED TO LIVE HERE IS RETIRED, AND ITS PREMISE DIED FIRST</h2>
     *
     * This method also asserted that every authored fire damage was at least
     * {@link Scorch#UNDECLARED_CAP}, enforcing the rule in that constant's javadoc: <i>"an author who
     * forgets cannot get a stronger scorch than an author who declares."</i>
     *
     * <p><b>That rule compared two AUTHORING ROUTES, and the content pass removed one of them.</b>
     * It weighed "declare a status and give it damage" against "declare a status and forget the
     * damage". After {@code 1233469} stripped the nine explicit sites, nobody writes
     * {@code type: status, status_id: scorch} at all -- so there is no route on which anything can be
     * forgotten, and the comparison has no second side.
     *
     * <p><b>And the two numbers stopped being comparable at the same moment.</b> The explicit path's
     * cap is {@code caster.payloadDamage()}, the cast-frozen headline, which {@link Scorch#CAP_FRACTION}
     * never touches -- the halving happens at the accrual site only. So the assertion set a DAMAGE
     * effect's authored amount against a STATUS effect's fallback: two mechanisms' numbers, which
     * stopped being two spellings of one thing the day a single path applied scorch and it was the
     * element.
     *
     * <blockquote>
     * <b>A RULE OUTLIVES ITS PREMISE SILENTLY, BECAUSE ITS ARITHMETIC KEEPS EVALUATING.</b> The
     * premise died at {@code 1233469}. The comparison went on returning a boolean for two more
     * commits -- green on {@code 2 >= 2.0}, measuring nothing -- and only became visible at
     * {@code eab7738}, when {@code CAP_FRACTION} made the two sides diverge by a factor of two. #5
     * did not break this rule. It made a dead rule's arithmetic diverge, which is the only reason
     * anybody looked.
     * </blockquote>
     *
     * <h2>THIS IS A DIFFERENT SPECIES FROM THE TERNARY DELETED IN {@code 20cb8cf}</h2>
     *
     * <b>A guard with no instances is not a guard that cannot fire</b>, and the distinction decides
     * whether forward cover is owed:
     *
     * <ul>
     *   <li>{@code ElementAccrual}'s {@code UNDECLARED_CAP} ternary was unreachable BY THE MECHANISM
     *       -- {@code stacks > 0} implies {@code amount > 0}, always, and no content can change that.
     *       Deleted outright, no cover needed.</li>
     *   <li>This rule is unreachable BY TODAY'S CONTENT. The schema still permits
     *       {@code type: status, status_id: scorch}, so an author could write one tomorrow.</li>
     * </ul>
     *
     * <p>Hence the one line of forward cover in {@code BukkitCombatant}'s Scorch arm: if explicit
     * scorch is ever authored again, its cap comes from the UNHALVED headline while accrual's comes
     * from the halved amount, and the two paths disagree by a factor of two with nothing watching.
     */
    @Test
    void theFireDamageSitesAreALLDISCOVERED() {
        int sites = 0;
        for (Path file : yamlUnder(contentRoot())) {
            Matcher fire = FIRE_DAMAGE.matcher(read(file));
            while (fire.find()) sites++;
        }

        // ZERO IS A DEFECT, NOT A CLEAN VERDICT. This walks a directory looking for matches, and
        // CLAUDE.md records that failure mode twice: a scan that finds nothing reads exactly like a
        // scan that ran and found nothing wrong.
        assertEquals(KNOWN_FIRE_DAMAGE_SITES, sites,
                "expected " + KNOWN_FIRE_DAMAGE_SITES + " fire damage sites in content, "
                        + "found " + sites + ". If content genuinely changed, update the constant; if "
                        + "it did not, this scan has gone blind and its clean verdict is worthless");
        // Mutation: break the regex -> found 0 -> reddens rather than passing vacuously. Re-run after
        // the content pass re-pointed this from status_id: scorch to element: fire, and again here.
    }
}
