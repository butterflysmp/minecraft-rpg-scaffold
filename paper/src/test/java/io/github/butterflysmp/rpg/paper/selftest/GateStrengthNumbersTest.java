package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.AttackCharge;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.MaxResolver;
import io.github.butterflysmp.rpg.core.combat.RegenResolver;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.JumpAttack;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.ToLongFunction;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-strength, EXECUTED (the seat's brief of 2026-12-08, PR str/d-gate): every BINDING figure on the SHIPPED content
 * (the real weapon loader, the plugin's own Strength constants) and on the scenario's OWN staging (its score, its level,
 * its {@code rpg strength set} amounts, its waits, its zombies' {@code max_health}, its falls), parsed from the file and
 * never typed.
 *
 * <p>THE SUM (gate-rows, <i>A DAMAGE PREDICTION NAMES EVERY TERM</i>): {@code sent = hitBase x chargeScale x crit x
 * multiplier}, {@code hitBase = attack_damage x score/100 x enchant + class + level}: score staged 100; enchant 1.0
 * ({@code rpg enchant clear}); class 0 (no class gear: {@code clear_state}); level {@code LevelBonus.at(1)}, 0; charge 1.0
 * (each attack waits past the weapon's full charge); crit {@code Crit.NO_CRIT} or {@code 1 + Crit.BASE_DAMAGE}, the second
 * allowed reading; the jump attack's {@code multiplier} 1.5 from the shipped trigger.
 */
class GateStrengthNumbersTest {

    private static final double EPS = 1e-9;
    private static final Pattern HEALTH = Pattern.compile("\\{id:\"minecraft:max_health\",base:([0-9.]+)}");

    private static WeaponRegistry weapons() {
        Logger log = Logger.getLogger("GateStrengthNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        File dir = Path.of("src", "main", "resources", "content", "weapons").toFile();
        return new WeaponLoader(log).loadAll(dir);
    }

    private static WeaponDefinition weapon(String id) {
        return weapons().find(id).orElseThrow();
    }

    private static List<String> steps(String row) {
        return GateStrengthCommandTest.steps(row);
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    /** The score the row's last {@code rpg gearscore set} gave, before step {@code upTo}. */
    private static int scoreBefore(List<String> st, int upTo) {
        int score = -1;
        for (String s : st.subList(0, upTo)) {
            if (s.startsWith("CMD rpg gearscore set ")) score = Integer.parseInt(s.substring("CMD rpg gearscore set ".length()));
        }
        assertTrue(score > 0, "a score was staged");
        return score;
    }

    /** The setup's level: {@code rpg playerxp set @s <n> levels}. */
    private static int level() {
        List<String> set = steps("setup").stream().filter(s -> s.startsWith("CMD rpg playerxp set @s ")).toList();
        assertEquals(1, set.size());
        return Integer.parseInt(set.getFirst().split(" ")[5]);
    }

    /** One full-charge left click of {@code w} at {@code score} and the setup's level, no enchant, no class gear. */
    private static double plain(WeaponDefinition w, int score, double crit) {
        double level = LevelBonus.at(level()).weaponDamageSources().values().stream().mapToDouble(Double::doubleValue).sum();
        double hitBase = GearScore.scaledDamage(w.attackDamage(), score) * 1.0 + 0.0 + level;
        return hitBase * AttackCharge.scale(AttackCharge.FULL_CHARGE) * crit;
    }

    private static double jumpMultiplier(WeaponDefinition w) {
        AbilityDefinition a = w.trigger(WeaponDefinition.JUMP_ATTACK).orElseThrow().ability();
        List<Double> m = a.onHit().stream().filter(e -> e instanceof EffectSpec.WeaponDamage)
                .map(e -> ((EffectSpec.WeaponDamage) e).multiplier()).toList();
        assertEquals(1, m.size());
        return m.getFirst();
    }

    private static final double CRIT = Crit.multiplier(Crit.BASE_CHANCE, Crit.BASE_DAMAGE, 0.0);
    private static final double NO = Crit.multiplier(Crit.BASE_CHANCE, Crit.BASE_DAMAGE, 0.99);

    @Test
    void theTermsAreWhatTheyAreNamed() {
        assertEquals(1, level(), "the setup's level");
        assertEquals(java.util.Map.of(), LevelBonus.at(1).weaponDamageSources(), "level 1 grants nothing");
        assertEquals(2.0, CRIT, EPS, "our crit: 1 + Crit.BASE_DAMAGE");
        assertEquals(1.0, NO, EPS);
        assertEquals(1.0, AttackCharge.scale(AttackCharge.FULL_CHARGE), EPS);
        assertEquals(44.0, weapon("bone_club").attackDamage(), EPS, "the shipped club");
        assertEquals(23.0, weapon("iron_sword").attackDamage(), EPS, "the shipped iron sword");
        assertEquals(1.5, jumpMultiplier(weapon("bone_club")), EPS, "Fracture's multiplier");
    }

    /**
     * SG2: Fracture on a falling hit: {@code sent=66.000 crit=false} or {@code sent=132.000 crit=true}. SG3: the club's left
     * click {@code 44.000}/{@code 88.000}; the iron sword's {@code 23.000}/{@code 46.000}. Each at the row's own score.
     */
    @Test
    void sg2AndSg3_theSentFigures_onTheShippedWeapons_atTheRowsScore() {
        WeaponDefinition club = weapon("bone_club");
        WeaponDefinition iron = weapon("iron_sword");
        List<String> sg2 = steps("SG2");
        int s2 = scoreBefore(sg2, sg2.indexOf("ATTACK j2"));
        assertEquals("66.000", f(plain(club, s2, NO) * jumpMultiplier(club)));
        assertEquals("132.000", f(plain(club, s2, CRIT) * jumpMultiplier(club)));
        List<String> sg3 = steps("SG3");
        for (String tag : List.of("j3a", "j3b")) {
            int s = scoreBefore(sg3, sg3.indexOf("ATTACK " + tag));
            assertEquals("44.000", f(plain(club, s, NO)), tag);
            assertEquals("88.000", f(plain(club, s, CRIT)), tag);
        }
        int s3c = scoreBefore(sg3, sg3.indexOf("ATTACK j3c"));
        assertEquals("23.000", f(plain(iron, s3c, NO)));
        assertEquals("46.000", f(plain(iron, s3c, CRIT)));
        // CONTROL, no two figures a row reads staged equal: the cast's two and the plain hit's two are four values.
        assertEquals(4, java.util.Set.of(f(plain(club, s2, NO) * 1.5), f(plain(club, s2, CRIT) * 1.5),
                f(plain(club, s2, NO)), f(plain(club, s2, CRIT))).size());
    }

    /**
     * Every attack waits past its weapon's full charge since the last thing that reset it (the previous attack's
     * {@code reset_charge}, or the weapon's {@code hold}): {@code 20 / attack_speed} ticks, so chargeScale is 1.0.
     */
    @Test
    void everyAttack_waitsPastItsWeaponsFullCharge() {
        for (String row : List.of("SG2", "SG3")) {
            List<String> st = steps(row);
            String held = null;
            int waited = 0;
            for (String s : st) {
                if (s.startsWith("HOLD ")) {
                    held = s.substring(5);
                    waited = 0;
                }
                if (s.equals("RESET_CHARGE ")) waited = 0;
                if (s.startsWith("WAIT ")) waited += Integer.parseInt(s.substring(5).trim());
                if (s.startsWith("ATTACK ")) {
                    double full = 20.0 / weapon(held).attackSpeed();
                    assertTrue(waited >= full, row + " " + s + ": waited " + waited + " of " + full);
                }
            }
        }
    }

    /** The purse the jump attack spends, as {@code StrengthStamps.purse} builds it over the pool. */
    private static JumpAttack.Purse purse(ResourcePool pool, UUID id) {
        return new JumpAttack.Purse() {
            @Override public double current() {
                return pool.current(id, ResourceCost.STRENGTH);
            }

            @Override public boolean trySpend(double amount) {
                return pool.tryConsume(id, ResourceCost.STRENGTH, amount);
            }
        };
    }

    /** The row's {@code rpg strength set <n>} before step {@code upTo}. */
    private static int strengthBefore(List<String> st, int upTo) {
        int v = -1;
        for (String s : st.subList(0, upTo)) {
            if (s.startsWith("CMD rpg strength set ")) v = Integer.parseInt(s.substring("CMD rpg strength set ".length()));
        }
        assertTrue(v >= 0);
        return v;
    }

    /**
     * SG2 and SG3, the purse: the shipped trigger on a CRITICAL hit at the row's staged Strength casts
     * {@code cost=10.000 before=100.000 after=90.000}; at 5 it is refused {@code needed=10.000 had=5.000} and 5 stays; a
     * non-critical hit is Plain and 100 stays; the iron sword has no trigger, so Plain.
     */
    @Test
    void theCastTheRefusalAndThePlainHits_onTheShippedTrigger() throws Exception {
        AtomicLong tick = new AtomicLong(1000);
        ResourcePool pool = pluginPool(tick);
        UUID him = new UUID(9, 1);
        Optional<TriggerBinding> jump = weapon("bone_club").trigger(WeaponDefinition.JUMP_ATTACK);
        List<String> sg2 = steps("SG2");
        pool.setCurrent(him, ResourceCost.STRENGTH, strengthBefore(sg2, sg2.indexOf("ATTACK j2")));
        var cast = assertInstanceOf(JumpAttack.Outcome.Cast.class, JumpAttack.decide(true, jump, purse(pool, him)));
        assertEquals("cost=10.000 before=100.000 after=90.000",
                "cost=" + f(cast.cost()) + " before=" + f(cast.before()) + " after=" + f(cast.after()));
        assertEquals("Fracture", cast.trigger().displayName());
        List<String> sg3 = steps("SG3");
        pool.setCurrent(him, ResourceCost.STRENGTH, strengthBefore(sg3, sg3.indexOf("ATTACK j3a")));
        assertInstanceOf(JumpAttack.Outcome.Plain.class, JumpAttack.decide(false, jump, purse(pool, him)));
        assertEquals("100.000", f(pool.current(him, ResourceCost.STRENGTH)));
        pool.setCurrent(him, ResourceCost.STRENGTH, strengthBefore(sg3, sg3.indexOf("ATTACK j3b")));
        var refused = assertInstanceOf(JumpAttack.Outcome.Refused.class, JumpAttack.decide(true, jump, purse(pool, him)));
        assertEquals("needed=10.000 had=5.000", "needed=" + f(refused.needed()) + " had=" + f(refused.had()));
        assertEquals("5.000", f(pool.current(him, ResourceCost.STRENGTH)));
        pool.setCurrent(him, ResourceCost.STRENGTH, strengthBefore(sg3, sg3.indexOf("ATTACK j3c")));
        assertInstanceOf(JumpAttack.Outcome.Plain.class, JumpAttack.decide(true,
                weapon("iron_sword").trigger(WeaponDefinition.JUMP_ATTACK), purse(pool, him)));
        assertEquals("100.000", f(pool.current(him, ResourceCost.STRENGTH)));
    }

    /** The plugin's own Strength pool: its package-private constants and idle function, read reflectively. */
    private static ResourcePool pluginPool(AtomicLong tick) throws Exception {
        Class<?> plugin = Class.forName("io.github.butterflysmp.rpg.paper.RpgPlugin");
        Field max = plugin.getDeclaredField("STRENGTH_MAX");
        Field rate = plugin.getDeclaredField("STRENGTH_PER_TICK");
        Method idle = plugin.getDeclaredMethod("idleTicksOf", String.class);
        max.setAccessible(true);
        rate.setAccessible(true);
        idle.setAccessible(true);
        ToLongFunction<String> idleOf = id -> {
            try {
                return (long) idle.invoke(null, id);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        };
        return new ResourcePool(tick::get, MaxResolver.fixed(max.getDouble(null)), RegenResolver.fixed(rate.getDouble(null)),
                idleOf);
    }

    /**
     * SG1, on the FILE'S waits: Strength set to 0; the club's swing at A (a restamp); the empty-hand swing writes
     * nothing; the probes at A + 95, A + 150, A + 200 read {@code 0.000}, {@code 50.000}, {@code 100.000}. A non-wait step
     * is counted as taking no tick (each probe is judged against its own line's tick in the gate). Deleted controls: with
     * no idle (passive regen) A + 95 is not 0; with the empty swing stamping, A + 150 is not 50.
     */
    @Test
    void sg1_theRegenGrid_onTheFilesWaits() throws Exception {
        List<String> st = steps("SG1");
        AtomicLong t1 = new AtomicLong();
        assertEquals(List.of("0.000", "50.000", "100.000"), sg1(st, pluginPool(t1), t1, false));
        List<Long> offsets = probeOffsets(st);
        assertEquals(List.of(0L, 95L, 150L, 200L), offsets, "the probes' ticks from A, from the file's waits");
        AtomicLong t2 = new AtomicLong();
        ResourcePool passive = new ResourcePool(t2::get, MaxResolver.fixed(100.0), RegenResolver.fixed(1.0), id -> 0L);
        assertNotEquals("0.000", sg1(st, passive, t2, false).getFirst(), "DELETED: passive regen reads more than 0 at A + 95");
        AtomicLong t3 = new AtomicLong();
        assertNotEquals("50.000", sg1(st, pluginPool(t3), t3, true).get(1), "DELETED: the empty swing stamping moves A");
    }

    /** The probes' ticks relative to the first swing (A), from the file's waits. */
    private static List<Long> probeOffsets(List<String> st) {
        List<Long> out = new ArrayList<>();
        long t = 0;
        Long a = null;
        for (String s : st) {
            if (s.startsWith("WAIT ")) t += Long.parseLong(s.substring(5).trim());
            if (s.equals("SWING ") && a == null) a = t;
            if (s.equals("PROBE_STRENGTH ")) out.add(t);
        }
        long base = a;
        return out.stream().map(x -> x - base).toList();
    }

    /** Runs SG1's steps over {@code pool}: the set, the stamping swing(s), and the reads after the first swing. */
    private static List<String> sg1(List<String> st, ResourcePool pool, AtomicLong tick, boolean emptySwingStamps) {
        UUID him = new UUID(9, 2);
        tick.set(500);
        String held = null;
        boolean swung = false;
        List<String> reads = new ArrayList<>();
        for (String s : st) {
            if (s.startsWith("WAIT ")) tick.addAndGet(Long.parseLong(s.substring(5).trim()));
            if (s.startsWith("HOLD ")) held = s.substring(5);
            if (s.startsWith("CMD rpg strength set ")) {
                pool.setCurrent(him, ResourceCost.STRENGTH, Integer.parseInt(s.substring("CMD rpg strength set ".length())));
            }
            if (s.equals("SWING ")) {
                if ("bone_club".equals(held) || emptySwingStamps) pool.restamp(him, ResourceCost.STRENGTH);
                swung = true;
            }
            if (s.equals("PROBE_STRENGTH ") && swung) reads.add(f(pool.current(him, ResourceCost.STRENGTH)));
        }
        assertEquals(3, reads.size());
        return reads;
    }

    /**
     * SAFETY: the three driven falls, each {@code tp @s ~ ~2 ~ -90 0} from the floor. Vanilla's {@code calculateFallDamage}
     * (READ, 26.3): {@code floor((d + 1.0E-6 - safe_fall_distance) x f x fall_damage_multiplier)}, the attributes' defaults
     * 3.0 and 1.0 (READ, {@code Attributes}), f 1.0 (no effect), and {@code causeFallDamage} hurts only above 0. Each
     * is -1, so 0; THE SUM IS 0.
     */
    @Test
    void safety_theThreeFalls_eachPricedByTheFallFunction_sumZero() {
        double safe = 3.0;
        double mult = 1.0;
        int sum = 0;
        int falls = 0;
        for (String row : List.of("SG2", "SG3")) {
            for (String s : steps(row)) {
                if (!s.startsWith("CMD tp @s ~ ~") || s.startsWith("CMD tp @s ~ ~ ")) continue;
                assertEquals(GateStrengthCommandTest.FALL, s);
                double d = Double.parseDouble(s.substring("CMD tp @s ~ ~".length()).split(" ")[0]);
                int raw = (int) Math.floor((d + 1.0E-6 - safe) * 1.0 * mult);
                assertEquals(-1, raw, s);
                sum += Math.max(0, raw);
                falls++;
            }
        }
        assertEquals(3, falls);
        assertEquals(0, sum, "SAFETY: the sum of the driven falls' damage");
        // CONTROL: the function is not blind: a 5-block fall prices 2.
        assertEquals(2, (int) Math.floor((5 + 1.0E-6 - safe) * 1.0 * mult));
        // SG4: his own jumps on the flat pad. Any fall of 3 blocks or less prices 0 (floor(1.0E-6) at exactly 3).
        assertEquals(0, (int) Math.floor((3 + 1.0E-6 - safe) * 1.0 * mult));
    }

    /**
     * WHY {@code wait 2} (a MODEL, not a binding number): a body falling from rest under gravity 0.08 (READ,
     * {@code Attributes}) and air drag 0.98 (INFERRED from {@code LivingEntity.travel}, not read) has fallen 0.234 after 2
     * ticks (0.768 after 4) and lands on tick 7 (EXECUTED here; the hand figures first written for it were wrong). The row binds its {@code probe_self} witness, never this.
     */
    @Test
    void theFallModel_twoTicksIsMidFall() {
        double v = 0;
        double y = 0;
        List<String> fallen = new ArrayList<>();
        for (int t = 1; t <= 7; t++) {
            v = (v - 0.08) * 0.98;
            y += v;
            fallen.add(f(-y));
        }
        assertEquals(List.of("0.078", "0.234", "0.464", "0.768", "1.145", "1.593", "2.110"), fallen);
    }

    /**
     * The zombies' health: {@code MobScaling.maxHealth(max_health, vanilla, hostile, 100)} (the pad's score, READ in
     * GATE-summon-enchants). SG4's outlives 37 hits at the worst figure a hit of his can send (132.000).
     */
    @Test
    void theZombiesHealth_andSg4sOutlivesThirtySevenOfHisWorstHits() {
        List<String> healths = new ArrayList<>();
        for (String row : List.of("SG2", "SG3", "SG4")) {
            for (String s : steps(row)) {
                Matcher m = HEALTH.matcher(s);
                if (m.find()) healths.add(f(MobScaling.maxHealth(Double.parseDouble(m.group(1)), false, true, 100)));
            }
        }
        assertEquals(List.of("1000.000", "1000.000", "1000.000", "1000.000", "5000.000"), healths);
        double worst = plain(weapon("bone_club"), 100, CRIT) * jumpMultiplier(weapon("bone_club"));
        assertEquals(37, (int) Math.floor((5000.0 - 1e-9) / worst), "hits it survives at 132.000");
    }

    /**
     * SG4's ratio clause: vanilla calls a hit critical only above charge 0.9 (READ: {@code getAttackStrengthScale(0.5) >
     * 0.9}), and our charge is the same call ({@code CraftHumanEntity.getAttackCooldown}, READ), so a cast's
     * {@code sent} lies in {@code (66 x scale(0.9), 66]}, or twice that on our crit, and {@code sent / 1.5} in
     * {@code (44 x scale(0.9), 44]}.
     */
    @Test
    void sg4_theCastsBand_fromTheChargeVanillaRequires() {
        double low = AttackCharge.scale(0.9);
        assertEquals("0.848", f(low));
        WeaponDefinition club = weapon("bone_club");
        assertEquals("55.968", f(plain(club, 100, NO) * low * jumpMultiplier(club)));
        assertEquals("111.936", f(plain(club, 100, CRIT) * low * jumpMultiplier(club)));
        assertEquals("37.312", f(plain(club, 100, NO) * low));
    }

    /** R0e: the visuals count moves 66 to 67 (Fracture's); the reference boot read 66. */
    @Test
    void r0e_theVisualsAre67() {
        File[] files = Path.of("src", "main", "resources", "content", "visuals").toFile()
                .listFiles((d, n) -> n.endsWith(".yml"));
        assertEquals(67, files.length);
        assertTrue(new File(files[0].getParentFile(), "bone_club_fracture.yml").isFile(), "the one this stack added");
    }
}
