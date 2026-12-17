package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.AttackCharge;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.DamageReduction;
import io.github.butterflysmp.rpg.core.combat.DamageScale;
import io.github.butterflysmp.rpg.core.combat.Defense;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.combat.HitOrigin;
import io.github.butterflysmp.rpg.core.combat.MaxResolver;
import io.github.butterflysmp.rpg.core.combat.RegenResolver;
import io.github.butterflysmp.rpg.core.combat.RerouteDamagePrice;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.mob.DimensionGearScore;
import io.github.butterflysmp.rpg.core.mob.MobDimension;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.progression.PlayerLevel;
import io.github.butterflysmp.rpg.core.summon.SoulBond;
import io.github.butterflysmp.rpg.core.summon.SummonLeap;
import io.github.butterflysmp.rpg.core.ultimate.LaunchPhysics;
import io.github.butterflysmp.rpg.core.ultimate.LaunchPlan;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindow;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.paper.content.AbilityLoader;
import io.github.butterflysmp.rpg.paper.content.PoolLoader;
import org.junit.jupiter.api.Test;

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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-solar-divergence's numbers (the seat's gate brief, 2026-12-17), EXECUTED on the shipped content (the real ability
 * and pool loaders, the plugin's own Strength constants) and on the scenario file's own staging and waits, parsed from the
 * file and never typed. Every figure the gate document binds is asserted here and quoted from here.
 *
 * <p>THE SUM (gate-rows, <i>A DAMAGE PREDICTION NAMES EVERY TERM</i>), for the fireball's burst and the crash's blast,
 * READ in {@code EffectApplier}'s Damage arm: {@code sent = dealt(hitBase(scaledDamage(amount, triggerScore), enchant%,
 * class), chargeScale, crit)}. amount: the shipped 200 and 260; triggerScore: 100 ({@code CastExecutor.commit} reads
 * {@code triggerScoreOf}, the held item's score; the stone carries none, so {@code GearScore.orAbsent} gives 100, and an
 * empty hand the same); enchant% 0 (the stone is no weapon, so no enchant is active); class 0 (no weapon of a class in hand,
 * accessories cleared); chargeScale 1.0 ({@code Caster.of(snapshot)}, full charge); crit: his 0.20, rolled on each cast's
 * snapshot, so the crit's figure is the second allowed reading. No level term (removed 2026-12-12).
 */
class GateSolarDivergenceNumbersTest {

    /**
     * His lifetime XP, READ 2026-12-17 from his dev profile after GATE-second-update's boot
     * ({@code run/plugins/Rpg/players/b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json}, 402 bytes, SHA-256 b48f5027...fc9f0).
     */
    static final long HIS_LIFETIME_XP = 712_585L;
    /** His name, as every trace line of ours prints it ({@code Player#getName}), READ from the same boot's log. */
    static final String HIM = "BaronVonYeetus";

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateSolarDivergenceNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    static AbilityDefinition ability() {
        return new AbilityLoader(quiet()).loadAll(CONTENT.resolve("abilities").toFile()).find("solar_divergence")
                .orElseThrow(() -> new AssertionError("no shipped solar_divergence"));
    }

    static CastSpec.Window window() {
        return (CastSpec.Window) ability().cast();
    }

    /** melee.yml's ultimate_damage_reduction, through the real pool loader, as the plugin binds it (A6). */
    static double reduction() {
        PoolLoader loader = new PoolLoader(quiet());
        loader.loadAll(CONTENT.resolve("builds").toFile(), id -> true, id -> true, id -> Optional.empty());
        return loader.meleeUltimateDamageReduction().orElseThrow();
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    private static List<String> steps(String row) {
        return GateSolarDivergenceCommandTest.steps(row);
    }

    /** A row's clock: each step's tick from the row's start, by the file's own waits (a non-wait step takes no tick). */
    static long[] clock(List<String> st) {
        long t = 0;
        long[] at = new long[st.size()];
        for (int i = 0; i < st.size(); i++) {
            if (st.get(i).startsWith("WAIT ")) t += Long.parseLong(st.get(i).substring(5).trim());
            at[i] = t;
        }
        return at;
    }

    private static List<Integer> indexesOf(List<String> st, String step) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < st.size(); i++) if (st.get(i).equals(step)) out.add(i);
        return out;
    }

    // ------------------------------------------------------------------------------------------------ him

    private static int hisLevel() {
        return PlayerLevel.levelFor(HIS_LIFETIME_XP);
    }

    private static double chance() {
        return Crit.BASE_CHANCE + LevelBonus.at(hisLevel()).critChance();
    }

    /** His Defense at the staged state: armour emptied, accessories cleared, the cell's fragments empty: his level's alone. */
    static double hisDefense() {
        return LevelBonus.at(hisLevel()).defense();
    }

    /** His custom maximum: the player base and his level's bonus (no gear, no accessory, no fragment). */
    static double hisMax() {
        return CombatantStats.DEFAULT_PLAYER_BASE + LevelBonus.at(hisLevel()).maxHealth();
    }

    @Test
    void him_level50_critChance0_20_defense10_max350() {
        assertEquals(50, hisLevel());
        assertEquals(0.20, chance(), 1e-12);
        assertEquals("10.000", f(hisDefense()));
        assertEquals("350.000", f(hisMax()), "his profile's health field read 350.0 at full");
    }

    /** The two allowed PLAYERHIT sent= figures for an ability's authored amount at this score: [no crit, crit]. */
    static List<String> abilityHit(double amount, int triggerScore) {
        double hitBase = HitDamage.hitBase(GearScore.scaledDamage(amount, triggerScore), 0, 0);
        double scale = AttackCharge.scale(AttackCharge.FULL_CHARGE);
        double miss = Crit.multiplier(chance(), Crit.BASE_DAMAGE, Math.nextDown(1.0));
        double land = Crit.multiplier(chance(), Crit.BASE_DAMAGE, 0.0);
        return List.of(f(HitDamage.dealt(hitBase, scale, miss)), f(HitDamage.dealt(hitBase, scale, land)));
    }

    // ------------------------------------------------------------------------------------------------ PART A

    /** R0e: the main Loaded line on a dev boot, through LiveLoadedLinesTest's own boot (GateSecondUpdateNumbersTest's walk). */
    static final String MAIN_DEV = "Loaded 35 abilities, 67 visuals, 5 statuses, 7 elements, 46 enchants, 28 pools, 8 fragments,"
            + " 7 aspects, 42 weapons, 1 shields, 32 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores,"
            + " 4 vein sizes";

    @Test
    void r0e_theDevOnMainLoadedLine_35Abilities() throws Exception {
        List<String> dev = GateSecondUpdateNumbersTest.devOnLoadedLines();
        assertEquals(MAIN_DEV, dev.getLast());
        assertTrue(dev.getLast().replace("Loaded 35 abilities", "Loaded 34 abilities").startsWith("Loaded 34 abilities, 67 visuals"),
                "control: only the abilities count moved from GATE-second-update's reading");
        String loot = dev.stream().filter(l -> l.startsWith("Loaded loot 'cascade'")).findFirst().orElseThrow();
        assertTrue(loot.endsWith(GateSecondUpdateNumbersTest.LOOT_DEV_TAIL), loot);
    }

    /** R0g: the pack this head serves, unchanged by the stack (no resourcepack file moved). */
    @Test
    void r0g_thePackLine() {
        var built = io.github.butterflysmp.rpg.paper.mining.PackBytes.fromJar();
        assertEquals("PACK file=pack/rpg-pack.zip sha1=382ea14fc7708d369098c1f8b902b1c74f0febef bytes=31826",
                io.github.butterflysmp.rpg.paper.mining.PackBytes.line("pack/rpg-pack.zip", built));
    }

    // ------------------------------------------------------------------------------------------------ WN1

    /** WN1's WINDOW lines, by UltimateWindows' writer's own fields: the shipped charges, and the window's duration. */
    @Test
    void wn1_theWindowLines_charges3_andItEndsAtItsDuration() {
        CastSpec.Window w = window();
        assertEquals(3, w.charges());
        assertEquals(200, w.durationTicks());
        UltimateWindow open = UltimateWindow.open(w.durationTicks(), w.charges());
        assertEquals("WINDOW open player=" + HIM + " ability=solar_divergence charges=" + open.chargesLeft(),
                "WINDOW open player=" + HIM + " ability=solar_divergence charges=3");
        UltimateWindow t = open;
        int ticks = 0;
        while (t.end() == null) {
            t = t.tick();
            ticks++;
        }
        assertEquals(UltimateWindow.End.DURATION, t.end());
        assertEquals("duration", t.end().token());
        assertEquals(3, t.chargesLeft(), "nothing was fired");
        assertEquals(200, ticks, "it ends on its 200th tick");
        // The file waits past it: the row's ticks after its first Q press exceed the duration.
        List<String> st = steps("WN1");
        long[] at = clock(st);
        int drop = st.indexOf("DROP selected");
        assertEquals(252, at[st.size() - 1] - at[drop], "WN1's waits after the cast, the gate's figure");
        assertTrue(at[st.size() - 1] - at[drop] > w.durationTicks());
    }

    /**
     * WN1's one COOLDOWN start, by its writer's own format up to the tick: Q is the ULTIMATE slot, so no reduction applies
     * (even at the stat's 90% cap). CONTROL: on an ACTIVE slot the cap would reduce it.
     */
    @Test
    void wn1_theCooldownLine_7200_unreduced() {
        int base = ability().cooldownTicks();
        assertEquals(7200, base);
        var kind = io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind.ofSlot(
                io.github.butterflysmp.rpg.core.build.LoadoutSlot.ULTIMATE);
        var start = io.github.butterflysmp.rpg.core.combat.CooldownReduction.start(base,
                io.github.butterflysmp.rpg.core.combat.CooldownReduction.MAX_PERCENT, kind);
        assertTrue(start.line(HIM, "solar_divergence", 0).startsWith(
                "COOLDOWN start player=" + HIM + " key=solar_divergence base=7200 reduction=0 ticks=7200 kind=ultimate tick="),
                start.line(HIM, "solar_divergence", 0));
        var active = io.github.butterflysmp.rpg.core.combat.CooldownReduction.start(base,
                io.github.butterflysmp.rpg.core.combat.CooldownReduction.MAX_PERCENT,
                io.github.butterflysmp.rpg.core.combat.CooldownReduction.Kind.ofSlot(io.github.butterflysmp.rpg.core.build.LoadoutSlot.ACTIVE_1));
        assertNotEquals(7200, active.ticks(), "control: an active slot is reduced");
    }

    private static ResourcePool pluginStrengthPool(AtomicLong tick) throws Exception {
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

    /** The two STRENGTH current= figures WN1's probes read, on the file's own waits; spend=false is the deleted cost. */
    static List<String> wn1StrengthReads(boolean spend) throws Exception {
        List<String> st = steps("WN1");
        long[] at = clock(st);
        AtomicLong tick = new AtomicLong(1_000);
        long base = tick.get();
        ResourcePool pool = pluginStrengthPool(tick);
        UUID him = UUID.randomUUID();
        int set = st.indexOf("CMD rpg strength set 100");
        int drop = st.indexOf("DROP selected");
        List<Integer> probes = indexesOf(st, "PROBE_STRENGTH ");
        assertEquals(2, probes.size());
        assertTrue(set < probes.get(0) && probes.get(0) < drop && drop < probes.get(1), st.toString());
        tick.set(base + at[set]);
        pool.setCurrent(him, ResourceCost.STRENGTH, 100);
        List<String> out = new ArrayList<>();
        tick.set(base + at[probes.get(0)]);
        out.add(f(pool.current(him, ResourceCost.STRENGTH)));
        tick.set(base + at[drop]);
        ResourceCost cost = ability().cost();
        if (spend) assertTrue(pool.tryConsume(him, cost.resourceId(), cost.amount()));
        tick.set(base + at[probes.get(1)]);
        out.add(f(pool.current(him, ResourceCost.STRENGTH)));
        return out;
    }

    /**
     * WN1's 70 Strength: read 100.000 before the cast and 30.000 five ticks after it (inside the 100-tick idle a spend
     * starts, so no regeneration lands between). CONTROL: with no spend, the second read is 100.000.
     */
    @Test
    void wn1_strength100_then30() throws Exception {
        assertEquals(List.of("100.000", "30.000"), wn1StrengthReads(true));
        assertEquals(new ResourceCost("strength", 70), ability().cost());
        assertEquals(List.of("100.000", "100.000"), wn1StrengthReads(false), "control: the cost deleted");
    }

    // ------------------------------------------------------------------------------------------------ RD1

    private static final Pattern ATTACK = Pattern.compile("\\{id:\"minecraft:attack_damage\",base:([0-9.]+)}");
    private static final Pattern HEALTH = Pattern.compile("\\{id:\"minecraft:max_health\",base:([0-9.]+)}");

    private static double attr(Pattern p, String summon) {
        Matcher m = p.matcher(summon);
        assertTrue(m.find(), summon);
        return Double.parseDouble(m.group(1));
    }

    /** r1's attack attribute, parsed from RD1's own summon. */
    static double r1Attack() {
        String summon = steps("RD1").stream().filter(s -> s.startsWith("CMD summon zombie ")).findFirst().orElseThrow();
        return attr(ATTACK, summon);
    }

    /** The pad's mob score: the overworld's, at every distance (DimensionGearScore). The worst the pad can seed. */
    static int padScore() {
        return DimensionGearScore.of(MobDimension.OVERWORLD, 0.0);
    }

    /** The hit r1 deals, as onMobMeleeAttack prices it: its seeded attack (vanilla attribute x 5 x score/100). */
    static double r1Hit(int score) {
        return MobScaling.attackDamage(r1Attack(), false, true, score);
    }

    /** RD1's two figures: [the control's HURT before=, the window's REDUCTION in=, out=, its HURT before=]. */
    @Test
    void rd1_theReductionLine_andBothHurtLines() {
        double in = r1Hit(padScore());
        double fraction = reduction();
        double out = DamageReduction.cut(fraction, SoulBond.Source.MOB, HitOrigin.SORTED, in);
        assertEquals("REDUCTION victim=" + HIM + " source=mob in=1.000 out=0.200",
                DamageReduction.traceLine(HIM, SoulBond.Source.MOB, in, out));
        assertEquals("mob", SoulBond.Source.MOB.token());
        assertEquals("1.000", f(in));
        assertEquals(0.80, fraction, 0.0);
        assertEquals(0.2, r1Attack(), 0.0);
        assertEquals(100, padScore());
        assertEquals(100, DimensionGearScore.of(MobDimension.OVERWORLD, 1_000_000.0), "at every distance");
        // The HURT lines, by SelfTestBlast's writer, up to the dealer (a uuid the boot prints).
        double d = hisDefense();
        assertEquals("HURT before=1.000 after=0.909 defense=10.000 dealer=",
                SelfTestBlast.hurtLine(in, Defense.applyDefense(in, d), d, "", "zombie").replace(" dealerType=zombie", ""));
        assertEquals("HURT before=0.200 after=0.182 defense=10.000 dealer=",
                SelfTestBlast.hurtLine(out, Defense.applyDefense(out, d), d, "", "zombie").replace(" dealerType=zombie", ""));
        // CONTROL: with the cut deleted, the window's hit reads as the control's.
        assertEquals("1.000", f(DamageReduction.cut(0.0, SoulBond.Source.MOB, HitOrigin.SORTED, in)));
        assertNotEquals(f(in), f(out), "the two HURT figures differ");
    }

    /** RD1's clock: the second hit lands while the window is open; the hits are 40 apart (vanilla's i-frames are 20). */
    @Test
    void rd1_theClock_theSecondHitIsInsideTheWindow_andTheRowOutlastsIt() {
        List<String> st = steps("RD1");
        long[] at = clock(st);
        String hit = "CMD damage @s 0.2 minecraft:mob_attack by @e[tag=r1,distance=..16,limit=1]";
        List<Integer> hits = indexesOf(st, hit);
        assertEquals(2, hits.size());
        int drop = st.indexOf("DROP selected");
        assertTrue(hits.get(0) < drop && drop < hits.get(1));
        long inside = at[hits.get(1)] - at[drop];
        assertTrue(inside > 0 && inside < window().durationTicks(), "the second hit " + inside + " ticks after the cast");
        assertTrue(at[hits.get(1)] - at[hits.get(0)] >= 40);
        assertTrue(at[st.size() - 1] - at[drop] > window().durationTicks(), "the window ends inside the row");
    }

    /**
     * SAFETY (S-1, S-3): the PLANNED damage to him over the whole gate is RD1's two hits, priced at the pad's worst score
     * (100, the overworld's at every distance) and his worst Defense (0): 1.000 + 0.200 = 1.200, at most 12.000. At his
     * staged Defense 10: 0.909 + 0.182.
     */
    @Test
    void safety_thePlannedSum_1_200() {
        double in = r1Hit(padScore());
        double out = DamageReduction.cut(reduction(), SoulBond.Source.MOB, HitOrigin.SORTED, in);
        assertEquals("1.200", f(Defense.applyDefense(in, 0) + Defense.applyDefense(out, 0)));
        assertTrue(in + out <= 12.0);
        assertEquals("0.909", f(Defense.applyDefense(in, hisDefense())));
        assertEquals("0.182", f(Defense.applyDefense(out, hisDefense())));
        long aimed = GateSolarDivergenceCommandTest.all().stream()
                .filter(s -> s.startsWith("CMD damage ") || s.startsWith("CMD rpg damage") || s.startsWith("CMD kill @s")).count();
        assertEquals(2, aimed, "RD1's two hits are the only ones aimed at him");
    }

    // ------------------------------------------------------------------------------------------------ LF1

    static LaunchPlan plan() {
        return LaunchPlan.of(window().launch());
    }

    /** The LAUNCH line's two bound fields, by LaunchControl's own format. */
    static String launchFields() {
        LaunchPlan p = plan();
        return String.format(Locale.ROOT, "strength=%.4f apex_ticks=%d", p.jumpStrength(), p.risingTicks());
    }

    /** The FLOAT begin line's three bound fields, by LaunchControl's own format. */
    static String floatFields() {
        LaunchPlan p = plan();
        return String.format(Locale.ROOT, "gravity=%.5f air_drag=%.3f ticks=%d", p.floatGravity(), p.floatAirDrag(), p.floatTicks());
    }

    /** LF1's bound figures, EXECUTED on the shipped launch block (8 blocks, 30 ticks, sink 2, steer 2). */
    @Test
    void lf1_theLaunchAndTheFloat() {
        assertEquals("strength=1.1848 apex_ticks=14", launchFields());
        assertEquals("gravity=0.00386 air_drag=2.968 ticks=30", floatFields());   // EXECUTED 2026-12-17, this test's first run
        assertEquals(new CastSpec.Window.Launch(8.0, 30, 2.0, 2.0), window().launch());
        assertEquals(8.0, LaunchPhysics.apexBlocks(plan().jumpStrength()), 1e-3, "the apex is Ben's 8 blocks");
    }

    /** LF1 and AT1 read his column's air before the tell: 11 blocks from his feet up, so the launch's head clears them. */
    @Test
    void lf1_at1_hisColumnIsAirToTheApex() {
        double apex = LaunchPhysics.apexBlocks(plan().jumpStrength());
        // His feet at the apex are `apex` above his feet block's floor; his head (1.8 tall) tops out below this block.
        int topBlock = (int) Math.floor(apex + 1.8);
        assertEquals(9, topBlock);
        for (String row : List.of("LF1", "AT1")) {
            assertEquals(1, steps(row).stream().filter(("PROBE_BLOCKS AIR 0 0 0 0 " + (topBlock + 1) + " 0")::equals).count(),
                    row + ": the probe reaches one block past his head at the apex");
        }
    }

    // ------------------------------------------------------------------------------------------------ AT1

    /** AT1's line fields: ATTACK fire's range=, the charges each fire leaves, CRASH begin's speed=. */
    @Test
    void at1_theAttackLines() {
        CastSpec.Window w = window();
        assertEquals("range=20.0", String.format(Locale.ROOT, "range=%.1f", w.attack().fireball().rangeBlocks()));
        assertEquals("speed=1.50", String.format(Locale.ROOT, "speed=%.2f", w.attack().crash().speedBlocks()));
        List<Integer> left = new ArrayList<>();
        UltimateWindow x = UltimateWindow.open(w.durationTicks(), w.charges());
        for (int i = 0; i < 3; i++) {
            x = x.launched().fire();
            left.add(x.chargesLeft());
            x = x.attackEnded(UltimateWindow.AttackEnd.CRASH_LANDED);
            if (x.end() == null) x = x.landed();
        }
        assertEquals(List.of(2, 1, 0), left);
        assertEquals(UltimateWindow.End.CHARGES_SPENT, x.end());
        assertEquals("charges_spent", x.end().token());
    }

    /**
     * AT1's hit figures: the fireball's burst 200, or 400 on a crit; the crash's blast 260, or 520. At score 100 (the stone
     * or an empty hand). CONTROL: at score 150 they would differ, so the score is a term.
     */
    @Test
    void at1_theBurst200or400_theBlast260or520() {
        CastSpec.Window w = window();
        assertEquals(GearScore.BASELINE, GearScore.ABSENT);
        assertEquals(List.of("200.000", "400.000"), abilityHit(w.attack().fireball().damage(), GearScore.ABSENT));
        assertEquals(List.of("260.000", "520.000"), abilityHit(w.attack().crash().damage(), GearScore.ABSENT));
        assertEquals(200.0, w.attack().fireball().damage(), 0.0);
        assertEquals(260.0, w.attack().crash().damage(), 0.0);
        assertNotEquals(List.of("200.000", "400.000"), abilityHit(w.attack().fireball().damage(), 150), "control");
    }

    /** a1 to a3: each seeds 5000 custom HP; three attacks, every one a crit on every body, take 2760: none dies of them. */
    @Test
    void at1_theBodiesOutliveThreeCritAttacks() {
        List<String> summons = steps("AT1").stream().filter(s -> s.startsWith("CMD summon zombie ")).toList();
        assertEquals(3, summons.size());
        for (String s : summons) {
            double seeded = MobScaling.maxHealth(attr(HEALTH, s), false, true, padScore());
            assertEquals("5000.000", f(seeded));
            assertEquals(0.0, attr(ATTACK, s), 0.0);
            assertTrue(3 * (400.0 + 520.0) < seeded);
        }
    }

    /**
     * AT1's geometry: from the launch's apex over his stand, his eye (1.62 above his feet, vanilla's standing eye height,
     * INFERRED) is 15.4 blocks from a body's feet 12 ahead, inside the fireball's 20.
     */
    @Test
    void at1_theBodiesAreInsideTheFireballsReachFromTheApex() {
        double apex = LaunchPhysics.apexBlocks(plan().jumpStrength());
        double reach = Math.sqrt(12.0 * 12.0 + Math.pow(apex + 1.62, 2));
        assertEquals("15.380", f(reach));
        assertTrue(reach < window().attack().fireball().rangeBlocks());
    }

    // ------------------------------------------------------------------------------------------------ SAFETY's other figure

    /**
     * NOT IN THE PLANNED SUM (the brief): ONE UNABSORBED FALL FROM THE LAUNCH'S APEX, the failure case of LF1 and AT1 if the
     * safe landing did not hold. Vanilla's fall rule (READ, javap, the 26.3 server jar: {@code floor(fall + 1e-6 - 3)}),
     * {@code SummonLeap.fallDamage}; rerouted as a FALL through {@code RerouteDamagePrice.of} (no mob source; his bar
     * puppeted, so over 20) at his custom maximum 350. At his staged Defense 10 and at the worst, 0. The tells ask for up
     * to FOUR launches (LF1 one, AT1 up to three).
     */
    @Test
    void safety_oneUnabsorbedFallFromTheApex() {
        double apex = LaunchPhysics.apexBlocks(plan().jumpStrength());
        int vanilla = SummonLeap.fallDamage(apex);
        assertEquals(5, vanilla);
        double custom = RerouteDamagePrice.of(vanilla, Optional.empty(), true, hisMax(), Double.NaN, true);
        assertEquals("87.500", f(custom));
        assertEquals(custom, DamageScale.toCustom(vanilla, hisMax(), Double.NaN, true), 0.0);
        assertEquals("79.545", f(Defense.applyDefense(custom, hisDefense())));
        assertEquals("350.000", f(4 * Defense.applyDefense(custom, 0)), "four unabsorbed falls at Defense 0: his whole maximum");
        assertEquals("318.182", f(4 * Defense.applyDefense(custom, hisDefense())));
    }
}
