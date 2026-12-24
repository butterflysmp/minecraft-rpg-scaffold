package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.DamageOutcome;
import io.github.butterflysmp.rpg.core.combat.Defense;
import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.mob.MobGearScore;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.summon.SoulBond;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import io.github.butterflysmp.rpg.paper.summon.SummonEnchantItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-summon-enchants, EXECUTED (the seat's brief of 2026-12-08, PR d): every BINDING figure on the SHIPPED content (the
 * real enchant, weapon and summon loaders) and on the scenario's OWN staging: the score its {@code rpg gearscore set}
 * gives, the levels its {@code rpg enchant level} gives, and each NoAI zombie's {@code attack_damage} from its
 * {@code summon} line. Parsed from the file, never typed. A mob's melee on him or on a summon is priced from its SEEDED
 * attack, {@code MobScaling.attackDamage(attribute, false, true, score)} (READ: {@code onMobMeleeAttack} and
 * {@code SummonHitPrice.of}'s melee arm), the pad's vanilla-summoned score 100 (READ: {@code DimensionGearScore.of}, the
 * overworld at every distance).
 */
class GateSummonEnchantsNumbersTest {

    static final int PAD_SCORE = 100;
    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final UUID HIM = new UUID(8, 1);
    private static final UUID BODY = new UUID(8, 2);
    private static final UUID MOB = new UUID(8, 3);
    private static final Pattern ATTACK = Pattern.compile("\\{id:\"minecraft:attack_damage\",base:([0-9.]+)}");
    private static final Pattern BY = Pattern.compile("^damage (\\S+) [0-9.]+ minecraft:mob_attack by @e\\[tag=([a-z0-9]+),limit=1]$");

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateSummonEnchantsNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    private static File dir(String name) {
        return Path.of("src", "main", "resources", "content", name).toFile();
    }

    private record Shipped(EnchantRegistry enchants, SummonRegistry summons) {}

    private static Shipped shipped() {
        WeaponRegistry weapons = new WeaponLoader(quiet()).loadAll(dir("weapons"));
        EnchantRegistry enchants = EnchantLoader.withWeapons(quiet(), ELEMENTS::contains, weapons::find, false)
                .loadAll(dir("enchants"));
        SummonRegistry summons = new SummonLoader(quiet(), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(dir("summons"));
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): + overgrown_golem: 5 -> 6, ls content/summons/*.yml | wc -l = 6
        assertEquals(6, summons.all().size(), "CONTROL: the six shipped summons loaded (RESTATED 2026-12-22, the Beehive: 4 -> 5, + beehive_hive, ls content/summons/*.yml | wc -l = 5; RESTATED 2026-12-18, R2: 3 -> 4, + voidren_eye_guardian)");
        return new Shipped(enchants, summons);
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    private static List<String> steps(String row) {
        return GateSummonEnchantsCommandTest.steps(row);
    }

    /** The score the row's {@code rpg gearscore set} gives the held weapon. */
    private static int score(String row) {
        List<String> set = steps(row).stream().filter(s -> s.startsWith("CMD rpg gearscore set ")).toList();
        assertEquals(1, set.size(), row);
        return Integer.parseInt(set.getFirst().substring("CMD rpg gearscore set ".length()));
    }

    /**
     * The state the row's dev commands build, as {@code rpg enchant} builds it: {@code clear} leaves no slot, each
     * {@code candidate <slot> <id>} opens the next one, {@code level <slot> 0 <n>} sets it, {@code active <slot> 0}
     * makes it the active one.
     */
    private static EnchantState state(String row) {
        List<String> ids = new ArrayList<>();
        List<Integer> levels = new ArrayList<>();
        List<Boolean> active = new ArrayList<>();
        for (String s : steps(row)) {
            if (s.equals("CMD rpg enchant clear")) {
                ids.clear();
                levels.clear();
                active.clear();
            } else if (s.startsWith("CMD rpg enchant candidate ")) {
                String[] p = s.substring("CMD rpg enchant candidate ".length()).split(" ");
                assertEquals(ids.size(), Integer.parseInt(p[0]), row + ": the dev command opens only the next slot");
                ids.add(p[1]);
                levels.add(1);
                active.add(false);
            } else if (s.startsWith("CMD rpg enchant level ")) {
                String[] p = s.substring("CMD rpg enchant level ".length()).split(" ");
                assertEquals("0", p[1], row);
                levels.set(Integer.parseInt(p[0]), Integer.parseInt(p[2]));
            } else if (s.startsWith("CMD rpg enchant active ")) {
                String[] p = s.substring("CMD rpg enchant active ".length()).split(" ");
                assertEquals("0", p[1], row);
                active.set(Integer.parseInt(p[0]), true);
            }
        }
        List<EnchantSlot> slots = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            assertTrue(active.get(i), row + ": slot " + i + " is made active");
            slots.add(new EnchantSlot(List.of(new EnchantCandidate(ids.get(i), levels.get(i))), 0));
        }
        return new EnchantState(slots);
    }

    /** The {@code attack_damage} of the row's zombie with this tag, from its {@code summon} line. */
    private static double attack(String row, String tag) {
        for (String s : steps(row)) {
            if (!s.startsWith("CMD summon zombie ") || !s.contains("\"" + tag + "\"")) continue;
            Matcher m = ATTACK.matcher(s);
            assertTrue(m.find(), row + ": " + tag + " names its attack");
            return Double.parseDouble(m.group(1));
        }
        throw new AssertionError(row + ": no zombie tagged " + tag);
    }

    /** The row's {@code damage} commands, each as {target, dealer tag}, in order. */
    private static List<String[]> hits(String row) {
        List<String[]> out = new ArrayList<>();
        for (String s : steps(row)) {
            if (!s.startsWith("CMD damage ")) continue;
            Matcher m = BY.matcher(s.substring(4));
            assertTrue(m.matches(), row + ": " + s);
            out.add(new String[] {m.group(1), m.group(2)});
        }
        return out;
    }

    /** A mob's seeded melee at this score: the price of every scripted hit in this gate. */
    private static double priced(double attack, int score) {
        return MobScaling.attackDamage(attack, false, true, score);
    }

    private static SummonStore.Summon cast(Shipped s, String row, String weapon, String summon, String element) {
        SummonDefinition def = s.summons().find(summon).orElseThrow();
        SummonEnchants.AtCast at = SummonEnchantItems.atCast(state(row), s.enchants());
        return SummonStore.Summon.cast(HIM, weapon, BODY, def, score(row), element, at);
    }

    // ---- SE1, SE2: THE SPAWN LINES ----

    @Test
    void se1_empowerAndThickSkinIII_onTheWhistle_256And26Point450() {
        Shipped s = shipped();
        SummonStore.Summon wolf = cast(s, "SE1", "bone_whistle", "bone_whistle_wolf", "kinetic");
        assertEquals("health=256.000 damage=26.450", "health=" + f(wolf.health()) + " damage=" + f(wolf.damage()),
                "the spawn line, and the bite's sent=");
        assertEquals(List.of("empower", "thick_skin"), state("SE1").slots().stream()
                .map(sl -> sl.candidates().getFirst().enchantId()).toList());
        SummonStore.Summon bare = SummonStore.Summon.cast(HIM, "bone_whistle", BODY,
                s.summons().find("bone_whistle_wolf").orElseThrow(), PAD_SCORE, "kinetic", SummonEnchants.AtCast.NONE);
        assertEquals("160.000 23.000", f(bare.health()) + " " + f(bare.damage()), "control: what it reads with neither");
    }

    @Test
    void se2_empowerIII_onTheLantern_1Point15TimesItsFile() {
        Shipped s = shipped();
        SummonDefinition blaze = s.summons().find("blaze_lantern_blaze").orElseThrow();
        SummonStore.Summon b = cast(s, "SE2", "blaze_lantern", "blaze_lantern_blaze", "fire");
        SummonStore.Summon bare = SummonStore.Summon.cast(HIM, "blaze_lantern", BODY, blaze, score("SE2"), "fire",
                SummonEnchants.AtCast.NONE);
        assertEquals("30.000", f(bare.damage()), "its file's 30 at score 100");
        assertEquals(f(1.15 * bare.damage()), f(b.damage()));
        assertEquals("health=160.000 damage=34.500", "health=" + f(b.health()) + " damage=" + f(b.damage()));
    }

    // ---- SE3 TO SE5: THE HITS ----

    @Test
    void se3_notRiding_theWolfTakes7OfTen_hisOwnHitIsHis() {
        Shipped s = shipped();
        SummonStore.Summon wolf = cast(s, "SE3", "bone_whistle", "bone_whistle_wolf", "kinetic");
        assertEquals(30.0, wolf.enchants().bond());
        List<String[]> hits = hits("SE3");
        assertEquals(2, hits.size());
        assertEquals("@e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] p3", hits.get(0)[0] + " " + hits.get(0)[1]);
        assertEquals("@s q3", hits.get(1)[0] + " " + hits.get(1)[1]);
        double in = priced(attack("SE3", "p3"), PAD_SCORE);
        double out = SoulBond.reduced(in, wolf.enchants().bond());
        CombatantStats st = new CombatantStats();
        st.bootstrapIfAbsent(BODY, wolf.health(), 0.0, false);
        DamageOutcome o = st.damage(BODY, out, MOB, false);
        assertEquals("in=10.000 out=7.000 dealt=7.000 left=153.000",
                "in=" + f(in) + " out=" + f(out) + " dealt=" + f(o.dealt()) + " left=" + f(o.newCurrent()));
        double his = priced(attack("SE3", "q3"), PAD_SCORE);
        assertEquals("0.010", f(his), "HURT before=, on foot: his");
        assertFalse(SoulBond.takenBySummon(false, wolf.enchants().bond(), SoulBond.Source.MOB, his), "not seated");
    }

    @Test
    void se4_riding_theWolfTakes0Point350_ofHis0Point500() {
        Shipped s = shipped();
        SummonStore.Summon wolf = cast(s, "SE4", "bone_whistle", "bone_whistle_wolf", "kinetic");
        List<String[]> hits = hits("SE4");
        assertEquals(1, hits.size());
        assertEquals("@s q4", hits.get(0)[0] + " " + hits.get(0)[1]);
        double in = priced(attack("SE4", "q4"), PAD_SCORE);
        assertTrue(SoulBond.takenBySummon(true, wolf.enchants().bond(), SoulBond.Source.MOB, in));
        double out = SoulBond.reduced(in, wolf.enchants().bond());
        CombatantStats st = new CombatantStats();
        st.bootstrapIfAbsent(BODY, wolf.health(), 0.0, false);
        DamageOutcome o = st.damage(BODY, out, MOB, false);
        assertEquals("in=0.500 took=0.350 left=159.650", "in=" + f(in) + " took=" + f(o.dealt()) + " left="
                + f(o.newCurrent()));
    }

    /**
     * SE5, CC'S CALL: the wolf's least health at score 100 is 160 (control below), so a hit AIMED AT HIM that empties it
     * cannot fit SAFETY's 20. It is emptied to 0.700 first by p5's hit on the WOLF, then q5's hit on him empties it.
     * {@code took=} reads the whole reduced hit (0.900), not what was left (0.700): {@code DamageOutcome.dealt} is the
     * amount that landed, uncapped, EXECUTED here.
     */
    @Test
    void se5_bondI_theHitThatEmptiesTheWolf_isAbsorbedWhole() {
        Shipped s = shipped();
        SummonStore.Summon wolf = cast(s, "SE5", "bone_whistle", "bone_whistle_wolf", "kinetic");
        assertEquals("10 160.000", String.format(Locale.ROOT, "%.0f", wolf.enchants().bond()) + " " + f(wolf.health()));
        List<String[]> hits = hits("SE5");
        assertEquals(2, hits.size());
        assertEquals("p5", hits.get(0)[1]);
        assertEquals("@s q5", hits.get(1)[0] + " " + hits.get(1)[1]);
        CombatantStats st = new CombatantStats();
        st.bootstrapIfAbsent(BODY, wolf.health(), 0.0, false);
        double pre = priced(attack("SE5", "p5"), PAD_SCORE);
        DamageOutcome first = st.damage(BODY, SoulBond.reduced(pre, 10), MOB, false);
        assertEquals("in=177.000 out=159.300 left=0.700", "in=" + f(pre) + " out=" + f(first.dealt()) + " left="
                + f(first.newCurrent()));
        double in = priced(attack("SE5", "q5"), PAD_SCORE);
        assertTrue(SoulBond.takenBySummon(true, 10, SoulBond.Source.MOB, in));
        DamageOutcome last = st.damage(BODY, SoulBond.reduced(in, 10), MOB, false);
        assertEquals("in=1.000 took=0.900 left=0.000", "in=" + f(in) + " took=" + f(last.dealt()) + " left="
                + f(last.newCurrent()));
        assertTrue(SoulBond.reduced(in, 10) > first.newCurrent(), "it empties the wolf");
        assertTrue(priced(attack("SE5", "q5"), MobGearScore.CAP) / 0.9 < wolf.health(),
                "control: no hit inside SAFETY empties a whole wolf");
    }

    // ---- SAFETY ----

    /**
     * Every hit aimed at him (a {@code damage @s}), priced at the worst score (S-3: {@code MobGearScore.CAP}, 500) and
     * with the bond FAILING (all of it his), executed; then his defence 0 (S-1's worst: {@code Defense.applyDefense}
     * lowers only). Every other {@code damage} names the wolf by type.
     */
    @Test
    void safety_threeHitsAimedAtHim_theirWorstSumIs7Point550() {
        List<String> terms = new ArrayList<>();
        double sum = 0;
        for (String row : GateSummonEnchantsCommandTest.ROWS) {
            for (String[] h : hits(row)) {
                if (!h[0].equals("@s")) {
                    assertEquals("@e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest]", h[0], row);
                    continue;
                }
                double worst = Defense.applyDefense(priced(attack(row, h[1]), MobGearScore.CAP), 0);
                terms.add(row + " " + h[1] + " " + f(worst));
                sum += worst;
            }
        }
        assertEquals(List.of("SE3 q3 0.050", "SE4 q4 2.500", "SE5 q5 5.000"), terms);
        assertEquals("7.550", f(sum));
        assertTrue(sum <= 20.0);
    }
}
