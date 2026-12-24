package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.AttackCharge;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.MaxResolver;
import io.github.butterflysmp.rpg.core.combat.RegenResolver;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.mob.MeleeSeed;
import io.github.butterflysmp.rpg.core.mob.MobGearScore;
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
        double level = 0.0;   // V1, 2026-12-12: a level adds no weapon damage (Ben removed the bonus)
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
     * SAFETY: the three driven falls, each {@code tp @s ~ ~2.15 ~ -90 0} from the floor (the seat's amendment 4, 2026-12-09). Vanilla's {@code calculateFallDamage}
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
     * THE LIFT'S CLOCK, on the FILE'S lift and wait (the seat's amendment 4, V1, 2026-12-09; strength-reads.md, T1 and A4).
     * READ (T1): he carries a vertical speed of {@code (0 - 0.08) x (double) 0.98f} through the lift; each fall-tick moves by
     * the speed it starts with, then applies gravity 0.08 and drag {@code (double) 0.98f}; he lands on the fall-tick whose
     * move covers the rest of the lift. Server ticks from the lift (tick 0): the earliest falling tick is 1 and the
     * landing tick is the landing fall-tick; each tick of client lag moves both one later. The attack's tick is the
     * file's wait from the lift to the attack. A 2.15 fall lands on fall-tick 8 (fallen 2.1096 after 7, 2.6946 after 8),
     * so an attack at tick 5 is 4 after the earliest falling tick and 3 before the landing; with one tick of lag, 3 and 4.
     * A MODEL of the client's timing: the row binds its {@code probe_self} witness, never this.
     */
    @Test
    void theLiftsClock_landsOnFallTickEight_andTheAttackIsMidFall_onTheFilesLiftAndWait() {
        List<String> clocks = new ArrayList<>();
        for (String row : List.of("SG2", "SG3")) {
            List<String> st = steps(row);
            for (int i = 0; i < st.size(); i++) {
                if (!st.get(i).equals(GateStrengthCommandTest.FALL)) continue;
                double lift = Double.parseDouble(st.get(i).substring("CMD tp @s ~ ~".length()).split(" ")[0]);
                int attackTick = 0;
                int j = i + 1;
                for (; !st.get(j).startsWith("ATTACK "); j++) {
                    if (st.get(j).startsWith("WAIT ")) attackTick += Integer.parseInt(st.get(j).substring(5).trim());
                }
                double v = (0 - 0.08) * (double) 0.98f;
                double fallen = 0;
                List<String> path = new ArrayList<>();
                int landing = 0;
                while (fallen < lift) {
                    landing++;
                    fallen += -v;
                    path.add(String.format(Locale.ROOT, "%.4f", fallen));
                    v = (v - 0.08) * (double) 0.98f;
                }
                int earliestFalling = 1;
                clocks.add(row + " " + st.get(j) + " lift=" + lift + " attack=" + attackTick + " lands=" + landing
                        + " margins=" + (attackTick - earliestFalling) + "/" + (landing - attackTick)
                        + " lagged=" + (attackTick - earliestFalling - 1) + "/" + (landing + 1 - attackTick));
                assertEquals(List.of("0.0784", "0.2336", "0.4642", "0.7685", "1.1451", "1.5926", "2.1096", "2.6946"), path,
                        row + ": the fall, tick by tick");
            }
        }
        assertEquals(List.of(
                "SG2 ATTACK j2 lift=2.15 attack=5 lands=8 margins=4/3 lagged=3/4",
                "SG3 ATTACK j3b lift=2.15 attack=5 lands=8 margins=4/3 lagged=3/4",
                "SG3 ATTACK j3c lift=2.15 attack=5 lands=8 margins=4/3 lagged=3/4"), clocks);
        // CONTROL, the model is not blind to the lift: the old 2-block lift landed on fall-tick 7 (T1's table).
        double v = (0 - 0.08) * (double) 0.98f;
        double fallen = 0;
        int landing = 0;
        while (fallen < 2.0) {
            landing++;
            fallen += -v;
            v = (v - 0.08) * (double) 0.98f;
        }
        assertEquals(7, landing, "a 2.0 lift lands on fall-tick 7");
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

    /**
     * K4 SAFETY (2026-12-09), S-1 to S-3, the three thrown bodies that keep their AI (j2, j3a, j4). Two guards, each
     * EXECUTED. <b>No damage:</b> a mob's melee hit is priced at its SEEDED attack (READ in GATE-tomes:
     * {@code MobNameplateManager} seeds {@code MobScaling.attackDamage(MeleeSeed.attack(base, main hand))}), the base its
     * {@code attack_damage} 0 and its hand empty (the NBT summon skips {@code finalizeSpawn}, READ, {@code SummonCommand}),
     * at the overworld's 100 AND at the worst score a mob can carry, {@code MobGearScore.CAP}: 0.000 each. <b>No reach in
     * SG2 and SG3:</b> {@code Mob.DEFAULT_ATTACK_REACH} (READ in GATE-tomes) touches at 1.428 between two 0.6-wide bodies;
     * each stands 2 or more east, {@code movement_speed} 0, and the throw only moves it away. SG4's j4 CAN be reached (he
     * walks to it): its hit is the first guard's 0.000. THE SUM: 0.000, at most 20.000.
     */
    @Test
    void k4Safety_theThrownBodies_dealZeroAtTheWorstScore_andTwoOfThreeCannotReach() {
        double at100 = MobScaling.attackDamage(MeleeSeed.attack(0.0, List.of()).attack(), false, true, 100);
        double atCap = MobScaling.attackDamage(MeleeSeed.attack(0.0, List.of()).attack(), false, true, MobGearScore.CAP);
        assertEquals("0.000", f(at100));
        assertEquals("0.000", f(atCap));
        assertEquals(500, MobGearScore.CAP);
        // CONTROL: the pricing is not blind: a vanilla zombie's 3.0 at the cap is more than 0.
        assertTrue(MobScaling.attackDamage(MeleeSeed.attack(3.0, List.of()).attack(), false, true, MobGearScore.CAP) > 0);
        double reach = 0.3 + (Math.sqrt(2.04f) - 0.6f) + 0.3;
        assertEquals("1.428", f(reach));
        Pattern east = Pattern.compile("^CMD summon zombie ~(\\d+) ~ ~0 .*Tags:\\[\"(j2|j3a|j4)\",");
        List<String> stands = new ArrayList<>();
        for (String row : List.of("SG2", "SG3", "SG4")) {
            for (String s : steps(row)) {
                Matcher m = east.matcher(s);
                if (m.find()) {
                    assertTrue(Integer.parseInt(m.group(1)) > reach, s);
                    stands.add(m.group(2) + "@" + m.group(1));
                }
            }
        }
        assertEquals(List.of("j2@2", "j3a@2", "j4@3"), stands);
        double sum = 3 * Math.max(at100, atCap);
        assertEquals("0.000", f(sum));
        assertTrue(sum <= 20.0);
    }

    /** READ (26.3 jar): {@code LivingEntity.dealDefaultKnockback}'s strength, the float 0.4 widened. */
    static final double VANILLA_PUSH = 0.4000000059604645;

    /**
     * The throw, a MODEL of {@code LivingEntity.travelInAir} with the constants READ from the 26.3 jar (gravity 0.08,
     * {@code Attributes}; block friction 0.6f, {@code BlockBehaviour$Properties}; air 0.91f; vertical drag 0.98; the
     * modifiers' defaults 1.0) and vanilla's {@code knockback} (horizontal {@code old/2 + s}, vertical on the ground
     * {@code min(0.4, old/2 + s)}). The body rests on the floor (its resting vertical velocity {@code (0 - 0.08) x 0.98}),
     * takes vanilla's push, and our {@code extra} along the same level line, either BEFORE its first move (READ for a
     * packet attack) or AFTER one move on vanilla's alone ({@code oursLate}: the DRIVEN attack runs in his entity
     * scheduler, and whether the zombie's scheduler runs our task in that tick's pass or the next is NOT READ; both are
     * modelled). It omits vanilla's sub-0.003 velocity cut. Returns {distance along the line, the feet's highest lift}.
     */
    static double[] throwModel(double vy0, double extra, boolean oursLate, int ticks) {
        double x = 0;
        double y = 0;
        double vx = VANILLA_PUSH;
        double vy = Math.min(0.4, vy0 / 2 + VANILLA_PUSH);
        boolean onGround = true;
        double peak = 0;
        if (!oursLate) vx += extra;
        for (int t = 1; t <= ticks; t++) {
            if (oursLate && t == 2) vx += extra;
            double g = onGround ? 0.6f * 0.91f : 0.91f;
            x += vx;
            y += vy;
            if (y <= 0) {
                y = 0;
                vy = 0;
                onGround = true;
            } else {
                onGround = false;
            }
            peak = Math.max(peak, y);
            vy = (vy - 0.08) * 0.98;
            vx *= g;
        }
        return new double[] {x, peak};
    }

    private static double fractureKnockback() {
        List<Double> k = weapon("bone_club").trigger(WeaponDefinition.JUMP_ATTACK).orElseThrow().ability().onHit().stream()
                .filter(e -> e instanceof EffectSpec.Knockback).map(e -> ((EffectSpec.Knockback) e).strength()).toList();
        assertEquals(1, k.size());
        return k.getFirst();
    }

    /**
     * K4, SG2's displacement clause and SG3 (a)'s comparison, on the shipped Fracture's {@code knockback} and the FILE'S
     * ticks from the attack to the second place read ({@code GateStrengthCommandTest.displacementTicks}, 22 in both).
     * SG2's body travels 13.459 (ours before the first move) or 18.780 (after one); SG3 (a)'s, vanilla's push alone,
     * 1.994. BOUND in the gate: SG2's farther than SG3 (a)'s. The distances are REPORTED. DELETED (Fracture without its
     * knockback), SG2 reads SG3 (a)'s 1.994 and the comparison fails: the row measures the rule, not its fixture.
     */
    @Test
    void k4_sg2sBodyTravelsFartherThanSg3a_inTheSameTicks_andDeletedItReadsTheSame() {
        double rest = (0 - 0.08) * 0.98;
        double extra = fractureKnockback();
        assertEquals("2.300", f(extra));
        int t2 = GateStrengthCommandTest.displacementTicks("SG2", "ATTACK j2");
        int t3 = GateStrengthCommandTest.displacementTicks("SG3", "ATTACK j3a");
        assertEquals(t2, t3, "the same ticks");
        double early = throwModel(rest, extra, false, t2)[0];
        double late = throwModel(rest, extra, true, t2)[0];
        double plain = throwModel(rest, 0.0, false, t3)[0];
        assertEquals(List.of("13.459", "18.780", "1.994"), List.of(f(early), f(late), f(plain)));
        assertEquals(f(plain), f(throwModel(rest, 0.0, true, t3)[0]), "SG3 (a) has no second push: one figure");
        assertTrue(early > plain && late > plain, "BOUND: SG2's farther, in either order");
        assertEquals(f(plain), f(throwModel(rest, 0.0, false, t2)[0]), "DELETED: SG2 reads the same as SG3 (a)");
    }

    /**
     * K4, the coordinate table: every place a thrown body can come to rest is bounded by the pad's BARRIER rim. The rim
     * stands {@code RIM_HEIGHT} blocks above the floor on all four sides (READ, {@code SelfTestPadShape}); the highest
     * lift any push can give is from vanilla's ground clamp, 0.4 (READ: {@code min(0.4, ...)}), and ours adds none (a
     * melee push is level, K1). EXECUTED: from that clamp the feet rise 1.153 at most, under the rim's 4; collision is
     * swept ({@code Entity.collide} expands the box towards the move, READ: {@code AABB.expandTowards}), so no step
     * crosses the rim between two ticks. SG2's body rests at 2.5 + 18.781 east at most (to rest, 200 ticks), inside
     * {@code X2} 45 + 1 - 0.3.
     */
    @Test
    void k4_everyRestingPlaceIsInsideThePadsRim() {
        double worstLift = throwModel(0.8, 2.3, false, 200)[1];
        assertEquals("1.153", f(worstLift));
        assertTrue(worstLift < SelfTestPadShape.RIM_HEIGHT);
        double rest = (0 - 0.08) * 0.98;
        double farthest = Math.max(throwModel(rest, fractureKnockback(), false, 200)[0],
                throwModel(rest, fractureKnockback(), true, 200)[0]);
        assertEquals("18.782", f(farthest));
        assertTrue(2.5 + farthest < SelfTestPadShape.X2 + 1 - 0.3);
    }

    /**
     * THE VISUALS FIELD GATE-strength's R0e QUOTES FOR ITS OWN HEAD ("`66 visuals` becomes `67 visuals`"), FROZEN with the
     * gate: asserted ONLY against the gate's document. The gate read it on its own head and is booted at its own head only
     * (the seat's ruling, 2026-12-18). SPLIT 2026-12-18 (R2, amendment 1): this head ships 68, asserted live below.
     */
    static final String GATE_STRENGTH_OWN_HEAD_VISUALS = "67 visuals";

    /** R0e: the visuals count moved 66 to 67 (Fracture's) on the gate's own head; the reference boot read 66. */
    @Test
    void r0e_theVisualsAre67() throws java.io.IOException {
        String md = java.nio.file.Files.readString(Path.of("..", "docs", "gates", "GATE-strength.md"),
                java.nio.charset.StandardCharsets.UTF_8).replace("\r", "");
        assertTrue(md.contains("`" + GATE_STRENGTH_OWN_HEAD_VISUALS + "`"), "the gate's document keeps its own head's figure");
        File[] files = Path.of("src", "main", "resources", "content", "visuals").toFile()
                .listFiles((d, n) -> n.endsWith(".yml"));
        // Joined 2026-12-22: 33 -> 34 abilities and 78 -> 80 visuals (Levitate on Inferno: + levitate, + levitate_cast, + levitate_end) at this position in the line
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): + its three visuals: 80 -> 83
        // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals
        assertEquals(85, files.length, "this head's visuals (RESTATED 2026-12-22, Inferno: 76 -> 78, + inferno_trail, inferno_flash; RESTATED 2026-12-19, the Blaze Lantern polish: 73 -> 76, + the three blaze_lantern_fireball_* cues; RESTATED 2026-12-18, K1: 68 -> 73, + the five skreel_spear_* cues; RESTATED 2026-12-18, R2: 67 -> 68, + voidren_eye_beam)");
        assertTrue(new File(files[0].getParentFile(), "bone_club_fracture.yml").isFile(), "the one the gate's stack added");
    }
}
