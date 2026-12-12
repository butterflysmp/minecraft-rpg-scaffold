package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.combat.AttackCharge;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.Defense;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.combat.Punch;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.progression.PlayerLevel;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.GearLoreLines;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import io.github.butterflysmp.rpg.paper.content.WorldDamageLoader;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-first-update's BINDING numbers (the seat's M2, 2026-12-12), EXECUTED on the shipped content and on the scenario's own
 * waits (parsed from the file, never typed):
 * <ul>
 *   <li>PU1 and PU2: the shipped punch through core's {@link Punch}, its {@code PLAYERHIT} line, and its landing through
 *       {@link Defense#applyDefense} with the zombie's defense as its input (0, GATE-summoner SM12's reading: M3);</li>
 *   <li>PU3: the shipped Flint Staff is no punch and has no melee trigger, so nothing of ours lands;</li>
 *   <li>LV1: the shipped Iron Sword at score 100, no enchant, no class, no level term, a full charge: 23.000, or the crit
 *       rule's own multiplier at his level's chance (M5); his level 50, READ from his lifetime XP;</li>
 *   <li>GS1: the five seats and the number for a 300 sword and a 200 chestplate carried, and again with a 150 sword
 *       added, through core's own {@link GearScore#bestFive} and {@link GearScore#averageOf}, and the REPLY text they make.</li>
 * </ul>
 */
class GateFirstUpdateNumbersTest {

    private static final double EPS = 1e-9;

    /**
     * THE ZOMBIE'S DEFENSE, the seat's M3: GATE-summoner.md's readings, row SM12 ("READ AS PREDICTED"): {@code probe s12a}
     * {@code 1000.000 -> 880.000 (= 1000 - 6 x 20)} under six {@code SUMMON hit ... sent=20.000}, on a NoAI vanilla
     * {@code summon}ed zombie at max health 200. Every hit landed whole, so its defense entered as 0.
     */
    static final double ZOMBIE_DEFENSE = 0.0;

    /** His lifetime XP, READ from his dev profile (run/plugins/Rpg/players/b6ae27e9-...json, SHA-256 fe0e7f79...), 2026-12-12. */
    static final long HIS_LIFETIME_XP = 712_580L;

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateFirstUpdateNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    private static WeaponRegistry weapons() {
        return new WeaponLoader(quiet()).loadAll(Path.of("src", "main", "resources", "content", "weapons").toFile());
    }

    private static OptionalDouble shippedPunch() {
        return new WorldDamageLoader(quiet()).load(Path.of("src", "main", "resources", "content", "world_damage.yml")
                .toFile()).punchDamage();
    }

    /** A row's clock: each step's tick from the row's first {@code attack} (tick 0), by the file's own waits. */
    static List<Long> ticksOf(String row, String step) {
        List<String> st = GateFirstUpdateCommandTest.steps(row);
        long t = 0;
        long[] at = new long[st.size()];
        for (int i = 0; i < st.size(); i++) {
            if (st.get(i).startsWith("WAIT ")) t += Long.parseLong(st.get(i).substring(5).trim());
            at[i] = t;
        }
        long zero = at[st.indexOf(st.stream().filter(s -> s.startsWith("ATTACK ")).findFirst().orElseThrow())];
        List<Long> out = new ArrayList<>();
        for (int i = 0; i < st.size(); i++) if (st.get(i).equals(step)) out.add(at[i] - zero);
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the clock

    /** Each hit row: the turn at -1, the attack at 0, the reads at -1 and +5, the body placed at -41 (40 to settle). */
    @Test
    void hitRows_theTurnAtMinus1_theAttackAt0_theReadsAtMinus1AndPlus5() {
        for (int r = 0; r < GateFirstUpdateCommandTest.HIT_ROWS.size(); r++) {
            String row = GateFirstUpdateCommandTest.HIT_ROWS.get(r);
            String tag = GateFirstUpdateCommandTest.TAGS.get(r);
            assertEquals(List.of(-1L), ticksOf(row, "AIM " + tag), row);
            assertEquals(List.of(0L), ticksOf(row, "ATTACK " + tag), row);
            assertEquals(List.of(-1L, 5L), ticksOf(row, "PROBE " + tag), row);
            assertEquals(List.of(-1L), ticksOf(row, "PROBE_AT " + tag), row);
            assertEquals(List.of(-41L),
                    ticksOf(row, "CMD execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=" + tag + ",distance=..16,limit=1] ~ ~ ~ 90 0"),
                    row);
        }
    }

    // ------------------------------------------------------------------------------------------------ PU1, PU2, PU3

    /** PU1 and PU2: the shipped 5, flat, for an empty hand and a tool of ours; it lands as 5 through the zombie's defense. */
    @Test
    void pu1_pu2_thePunchIs5_itsLine_andItLandsAs5ThroughTheZombiesDefense() {
        OptionalDouble shipped = shippedPunch();
        assertEquals(5.0, shipped.orElseThrow(), 0.0, "content/world_damage.yml punch.damage");
        UUID ben = new UUID(0, 1);
        UUID mob = new UUID(0, 2);
        for (Punch.Held held : List.<Punch.Held>of(new Punch.Held.Nothing(), new Punch.Held.Tool("iron_pickaxe"))) {
            double sent = Punch.damage(held, shipped).orElseThrow();
            assertEquals(5.0, sent, 0.0, held.toString());
            assertEquals("PLAYERHIT caster=" + ben + " source=punch target=" + mob + " zombie element=null sent=5.000"
                    + " crit=false triggerScore=100", Punch.traced(ben, mob, sent).line("zombie"), held.toString());
            double landed = Defense.applyDefense(sent, ZOMBIE_DEFENSE);
            assertEquals(5.0, landed, 0.0, "the customHP drop, " + held);
        }
        assertEquals(5.0 * 100 / 110, Defense.applyDefense(5.0, 10.0), EPS, "control: a defense would move it");
    }

    /** PU3: the shipped Flint Staff carries a weapon id and no melee trigger, so it is no punch and lands nothing of ours. */
    @Test
    void pu3_theShippedFlintStaffIsNoPunch_andHasNoMeleeTrigger() {
        WeaponDefinition staff = weapons().find("flint_staff").orElseThrow();
        assertTrue(staff.vanillaMeleeTrigger().isEmpty(), "no melee trigger: landVanillaMelee returns at once");
        Punch.Held held = new Punch.Held.Weapon("flint_staff", false, staff.vanillaMeleeTrigger().isPresent());
        assertEquals(Punch.Outcome.NOTHING, Punch.decide(held));
        assertTrue(Punch.damage(held, shippedPunch()).isEmpty(), "no PLAYERHIT, the customHP unchanged");
        WeaponDefinition sword = weapons().find("iron_sword").orElseThrow();
        assertTrue(sword.vanillaMeleeTrigger().isPresent(), "control: the sword has one");
    }

    // ------------------------------------------------------------------------------------------------ LV1

    /** His level as READ: PlayerLevel on his lifetime XP gives 50, and level 50 carries no weapon-damage term (V1). */
    @Test
    void lv1_hisLevelIs50_andItsBonusHasNoWeaponDamageTerm() {
        assertEquals(50, PlayerLevel.levelFor(HIS_LIFETIME_XP));
        assertEquals(List.of("level", "maxHealth", "healthRegenPerSecond", "defense", "critChance"),
                Arrays.stream(LevelBonus.class.getRecordComponents()).map(java.lang.reflect.RecordComponent::getName).toList());
        assertEquals(0.05, LevelBonus.at(50).critChance(), 0.0);
    }

    /**
     * M5: the sword's hit, every term named. 23 x 100/100 x 1.0 (no enchant) + 0 (no class: accessories cleared) + NO level
     * term, x the full charge, x the crit rule's own multiplier: {@link Crit#NO_CRIT} (23.000) or, on a crit, 1 + his crit
     * damage (46.000). The crit's chance is his base and his level's, 0.20; the roll is the run's, so either reading is allowed.
     */
    @Test
    void lv1_theSwordSends23_or46OnACrit_byTheCritRulesOwnCode() {
        WeaponDefinition sword = weapons().find("iron_sword").orElseThrow();
        assertEquals(23.0, sword.attackDamage(), 0.0);
        double hitBase = HitDamage.hitBase(GearScore.scaledDamage(sword.attackDamage(), 100), 0, 0);
        double chance = Crit.BASE_CHANCE + LevelBonus.at(50).critChance();
        double charge = AttackCharge.scale(AttackCharge.FULL_CHARGE);
        double noCrit = HitDamage.dealt(hitBase, charge, Crit.multiplier(chance, Crit.BASE_DAMAGE, Math.nextDown(1.0)));
        double crit = HitDamage.dealt(hitBase, charge, Crit.multiplier(chance, Crit.BASE_DAMAGE, 0.0));
        assertEquals(23.0, noCrit, EPS);
        assertEquals(46.0, crit, EPS);
        assertEquals("23.000", String.format(java.util.Locale.ROOT, "%.3f", noCrit));
        assertEquals("46.000", String.format(java.util.Locale.ROOT, "%.3f", crit));
        assertTrue(Crit.crits(chance, 0.1999) && !Crit.crits(chance, 0.20), "control: the chance is 0.20");
        assertEquals(23.0, Defense.applyDefense(noCrit, ZOMBIE_DEFENSE), 0.0, "the customHP drop, no crit");
        assertEquals(46.0, Defense.applyDefense(crit, ZOMBIE_DEFENSE), 0.0, "the customHP drop, a crit");
    }

    // ------------------------------------------------------------------------------------------------ GS1

    private static GearScore.Carried weapon(int score) {
        return new GearScore.Carried(GearScore.Kind.WEAPON, null, false, OptionalInt.of(score));
    }

    private static GearScore.Carried chest(int score) {
        return new GearScore.Carried(GearScore.Kind.ARMOR, ArmorSlot.CHEST, false, OptionalInt.of(score));
    }

    /** The REPLY lines' plain text, as GearScoreDevCommand.show builds them. */
    private static String seatsText(int[] seats) {
        return "Seats: " + Arrays.toString(seats);
    }

    private static String numberText(int number) {
        return GearLoreLines.SCORE_LABEL + GearLoreLines.scoreValue(number) + "  over " + GearScore.SEATS + " seats";
    }

    /** M2: {0, 200, 0, 0, 300} gives 100; with a 150 sword added the seats and the number do not move. */
    @Test
    void gs1_theSeatsAre0_200_0_0_300_andTheNumber100_andThe150MovesNothing() {
        int[] first = GearScore.bestFive(List.of(weapon(300), chest(200)));
        assertArrayEquals(new int[] {0, 200, 0, 0, 300}, first);
        assertEquals(100, GearScore.averageOf(first));
        assertEquals("Seats: [0, 200, 0, 0, 300]", seatsText(first));
        assertEquals("Gear Score: 100  over 5 seats", numberText(GearScore.averageOf(first)));

        int[] second = GearScore.bestFive(List.of(weapon(300), chest(200), weapon(150)));
        assertArrayEquals(new int[] {0, 200, 0, 0, 300}, second);
        assertEquals(100, GearScore.averageOf(second));
        int[] heldFirst = GearScore.bestFive(List.of(weapon(150), weapon(300), chest(200)));
        assertArrayEquals(second, heldFirst, "the walk's order does not decide it");

        // Controls: what the number would read if the carried pieces were not seen, or the held 150 took the seat.
        assertEquals(30, GearScore.averageOf(GearScore.bestFive(List.of(weapon(150)))), "only the held 150");
        assertEquals(70, GearScore.averageOf(new int[] {0, 200, 0, 0, 150}), "the 150 in the weapon seat");
        assertEquals(0, GearScore.averageOf(GearScore.bestFive(List.of())), "nothing carried");
    }
}
