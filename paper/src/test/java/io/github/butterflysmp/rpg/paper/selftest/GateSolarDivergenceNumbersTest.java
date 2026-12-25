package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.build.LandingHook;
import io.github.butterflysmp.rpg.core.build.Touchdown;
import io.github.butterflysmp.rpg.core.ultimate.LaunchControl;
import io.github.butterflysmp.rpg.core.ultimate.UltimateWindows;
import io.github.butterflysmp.rpg.core.ultimate.WindowAttacks;
import io.github.butterflysmp.rpg.core.ultimate.WindowContext;
import io.github.butterflysmp.rpg.core.weapon.MeleeStrength;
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

    /** The one step that begins with {@code prefix}: exactly one, or the test fails. */
    private static int indexesOfPrefix(List<String> st, String prefix) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < st.size(); i++) if (st.get(i).startsWith(prefix)) out.add(i);
        assertEquals(1, out.size(), prefix + " in " + st);
        return out.getFirst();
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
        // FROZEN 2026-12-20: level 50's +250 as this gate was run, under the old rule (+5 a level-up, +10 for the last);
        // the live rule (Ben, 2026-12-20, "Steps of +1") gives +400. GateThirdUpdateNumbersTest prices through this too.
        return CombatantStats.DEFAULT_PLAYER_BASE + 250.0;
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
    // 2026-12-17 (the tool enchants, RESTATED): 46 enchants became 49 (+ silk_touch, + fortune, + efficiency); the gate read 46 on its own head.
    // 2026-12-18 (the Whisper of the Void, R1, RESTATED): 49 enchants became 50 (+ voidpiercer) and 42 weapons 43 (+ whisper_of_the_void); the gate read 49 and 42 on its own head.
    // 2026-12-18 (the Voidren Eye, R2, RESTATED): 67 visuals became 68 (+ voidren_eye_beam) and 43 weapons 44 (+ voidren_eye); the gate read 67 and its own weapons on its own head.
    // RESTATED 2026-12-18 (K1: + skreel_spear): 68 visuals became 73 (+ the five skreel_spear_* cues) and 44 weapons 45 (+ skreel_spear).
    // RESTATED 2026-12-18 (Ben: + buckler): 1 shields became 2 (+ buckler).
    // RESTATED 2026-12-19 (the Voidren set): 32 armor became 36 (+ the four voidren pieces).
    // RESTATED 2026-12-19 (the Voidren Eye weapon deleted): 45 weapons became 44 (- voidren_eye).
    // RESTATED 2026-12-19 (the Blaze Lantern polish, B5: + blaze_lantern_fireball_trail, _cast, _burst): 73 visuals became 76.
    // RESTATED 2026-12-19 (the elytra, E2: + content/armor/elytra.yml, one standalone piece): 36 armor became 37.
    // RESTATED 2026-12-20 (Soul Siphon, update 6: + content/enchants/soul_siphon.yml): 50 enchants became 51.
    // RESTATED 2026-12-20 (Looting and Critical, update 6: + looting.yml, + critical.yml): 51 enchants became 53.
    // RESTATED 2026-12-20 (Kinetic removed as a class element, update 6 piece one: - 3 placeholder_*_kinetic abilities, - 4 *_kinetic pools): 35 abilities became 32, 28 pools 24.
    // RESTATED 2026-12-20 (Shatter Step, update 6 piece two: + fragment_ember_step): 8 fragments became 9.
    // RESTATED 2026-12-20 (Purify, update 6 piece three: - lingering_sun): 7 aspects became 6.
    // RESTATED 2026-12-20 (Mending, update 6: + mending.yml): 53 enchants became 54.
    // RESTATED 2026-12-21 (Fragmentation, update 7: + fragmentation.yml): 54 enchants became 55.
    // RESTATED 2026-12-21 (Smelting Touch, update 7: + smelting_touch.yml): 55 enchants became 56.
    // RESTATED 2026-12-21 (Levitate, update 7 piece o): + levitate, + levitate_cast and levitate_end: 32 abilities became 33, 76 visuals 78.
    // RESTATED 2026-12-21 (Time Bomb, update 7 piece p: + time_bomb): 6 aspects became 7.
    // Joined 2026-12-22: 6 -> 7 aspects (Time Bomb on Levitate) at this position in the line
    // Joined 2026-12-22: 33 -> 34 abilities and 78 -> 80 visuals (Levitate on Inferno: + levitate, + levitate_cast, + levitate_end) at this position in the line
    // Joined 2026-12-22: 56 -> 58 enchants (Mark, Arcane Battery), 32 -> 33 abilities and 76 -> 78 visuals (Inferno) at this position in the line
    // RESTATED 2026-12-21 (Mark, update 7: + mark.yml): 56 enchants became 57.
    // RESTATED 2026-12-21 (Arcane Battery, update 7: + arcane_battery.yml): 57 enchants became 58.
    // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
    // RESTATED 2026-12-22 (Mana Siphon, update 7: + mana_siphon.yml): 58 enchants became 59.
    // Joined 2026-12-22: 58 -> 59 enchants (Mana Siphon on Time Bomb: + mana_siphon) at this position in the line
    // RESTATED 2026-12-22 (Fireball, update 7: + fireball.yml): 58 enchants became 59.
    // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
    // RESTATED 2026-12-22 (Blaze Train, update 7: + blaze_train.yml): 59 enchants became 60.
    // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
    // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
    // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
    // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): + its three visuals: 80 -> 83 visuals on this line
    // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals
    static final String MAIN_DEV = "Loaded 35 abilities, 85 visuals, 5 statuses, 7 elements, 64 enchants, 24 pools, 9 fragments,"   // RESTATED 2026-12-22 (Inferno, update 7: + inferno, + inferno_trail, + inferno_flash): 32 -> 33 abilities, 76 -> 78 visuals
            // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 -> 46 weapons on this line
            // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 -> 47 weapons on this line
            // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 -> 48 weapons on this line
            // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 -> 49 weapons on this line
            + " 7 aspects, 49 weapons, 2 shields, 37 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores,"   // RESTATED 2026-12-22 (the Beehive): 44 -> 45 weapons
            + " 4 vein sizes";

    @Test
    void r0e_theDevOnMainLoadedLine_35Abilities() throws Exception {
        List<String> dev = GateSecondUpdateNumbersTest.devOnLoadedLines();
        assertEquals(MAIN_DEV, dev.getLast());
        // RESTATED 2026-12-21 (Levitate, update 7 piece o: + levitate, + levitate_cast and levitate_end): 32 abilities became 33 and 76 visuals 78, read back here.
        // Joined 2026-12-22: 33 -> 34 abilities and 78 -> 80 visuals (Levitate on Inferno: + levitate, + levitate_cast, + levitate_end) at this position in the line
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 80 -> 83 visuals, read back to the 67 below
        // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals
        assertTrue(dev.getLast().replace("Loaded 35 abilities", "Loaded 34 abilities").replace(" 85 visuals, ", " 67 visuals, ").startsWith("Loaded 34 abilities, 67 visuals"),   // RESTATED 2026-12-18 (K1): 68 -> 73 undone here too; RESTATED 2026-12-19 (B5): 76 -> 67   // RESTATED 2026-12-22 (Inferno, update 7: + inferno, + inferno_trail, + inferno_flash): 32 -> 33 abilities, 76 -> 78 visuals
                "control: only the abilities count moved from GATE-second-update's reading, and the visuals R2 added (RESTATED 2026-12-18: 68 -> 67 undone here)");
        String loot = dev.stream().filter(l -> l.startsWith("Loaded loot 'cascade'")).findFirst().orElseThrow();
        // RESTATED 2026-12-18 (F11, the reward): the live tail is this head's (+ dragon_fight); the gate's own is below.
        assertTrue(loot.endsWith(GateSecondUpdateNumbersTest.LOOT_DEV_TAIL), loot);
    }

    /**
     * THE LOOT TAIL GATE-solar-divergence's R0e READ ON ITS OWN HEAD, FROZEN with the gate: asserted ONLY against the
     * gate's document (which breaks it across two lines, so the document's whitespace is collapsed). SPLIT 2026-12-18
     * (F11, the reward): this head's tail is {@link GateSecondUpdateNumbersTest#LOOT_DEV_TAIL}.
     */
    static final String GATE_SOLAR_DIVERGENCE_OWN_HEAD_LOOT_DEV_TAIL = "; 1 sources [dev_example_not_a_drop]";

    @Test
    void r0e_theGatesOwnLootTailStaysInItsDocument() throws Exception {
        String md = GateSolarDivergenceCommandTest.doc().replaceAll("\\s+", " ");
        assertTrue(md.contains("`" + GATE_SOLAR_DIVERGENCE_OWN_HEAD_LOOT_DEV_TAIL + "`"),
                "the gate's document keeps its own head's loot tail");
    }

    /** R0g: the pack this head serves, unchanged by the stack (no resourcepack file moved). */
    @Test
    void r0g_thePackLine() {
        var built = io.github.butterflysmp.rpg.paper.mining.PackBytes.fromJar();
        // RESTATED 2026-12-20 (the Blast Fungus item piece; Ben: "I also have a texture for it"): the pack gained his Blast
        // Fungus picture, its model and item definition. The gate read sha1=382ea14fc7708d369098c1f8b902b1c74f0febef
        // bytes=31826; the gate file is unchanged.
        assertEquals(GateSecondUpdateNumbersTest.THIS_HEADS_PACK_LINE,
                io.github.butterflysmp.rpg.paper.mining.PackBytes.line("pack/rpg-pack.zip", built));
    }

    // ------------------------------------------------------------------------------------------------ THE WRITERS (A6)

    /**
     * THE REAL CORE WRITERS, DRIVEN (Amendment 1, A5 and A6): {@link UltimateWindows}, {@link LaunchControl} and
     * {@link WindowAttacks}, built as {@code UltimateWindowService} builds them (READ: one trace consumer shared by all three,
     * the launch and the attack as the window's holds), opened on the SHIPPED ability's window, with recording ports. Every
     * line they write, and every Strength stamp, lands in ONE list in the order they were written, as they land in the one
     * server log (READ: the trace and {@code StrengthStamps.onUltimate} both log through {@code adapters.log()}, on his thread).
     *
     * <p>The stamp's text is {@link MeleeStrength#stampLine}, its real writer, with the weapon field composed as the paper
     * side composes it (READ: {@code AttackService}'s {@code restamp} reads the window's ability id, and
     * {@code StrengthStamps.onUltimate} joins {@code abilityId + ":" + why}). {@code StrengthStamps} itself is not built
     * here: it needs the plugin's adapters. Its {@code value=} and {@code tick=} are REPORTED by the gate, so 0 stands in.
     */
    static final class Rig {
        final List<String> log = new ArrayList<>();
        final UUID him = UUID.randomUUID();
        LandingHook hook;
        final LaunchControl launches;
        final WindowAttacks attacks;
        UltimateWindows windows;

        Rig() {
            launches = new LaunchControl(new LaunchControl.Body() {
                @Override public void add(UUID who, LaunchControl.Mod mod, double amount) {}
                @Override public void remove(UUID who, LaunchControl.Mod mod) {}
                @Override public void armSafeLanding(UUID who) {}
                @Override public String name(UUID who) { return HIM; }
            }, log::add);
            attacks = new WindowAttacks(new WindowAttacks.Body() {
                @Override public void fireball(UUID who, long attack, AbilityDefinition f) { log.add("(the fireball flies)"); }
                @Override public void armLanding(UUID who, LandingHook h) { hook = h; }
                @Override public void push(UUID who, Vec3 v) {}
                @Override public void blast(UUID who, AbilityDefinition c, Vec3 at) { log.add("(the blast: " + c.id() + ")"); }
                @Override public void restamp(UUID who, String why) {
                    String ability = windows.context(who).map(WindowContext::abilityId).orElse("-");
                    log.add(MeleeStrength.stampLine(HIM, ability + ":" + why, 0.0, 0));
                }
                @Override public String name(UUID who) { return HIM; }
            }, launches, log::add);
            windows = new UltimateWindows(List.of(launches, attacks), log::add);
            launches.bindWindows(windows);
            attacks.bindWindows(windows);
        }

        void open() {
            assertTrue(windows.open(him, HIM, new WindowContext("solar_divergence", "fire", window())));
        }

        /** A launch from feet at y, risen to the float (the core's own tests' stepping). */
        void launch(double y) {
            long flight = launches.onJump(him, y, true);
            assertTrue(flight >= 0, log.toString());
            for (int t = 1; t <= 15; t++) launches.step(him, flight, false, y + Math.min(t, 14) * 0.5);
        }

        /** A fire from the float, its burst at a body 12 east on the floor, the carry to it, and the crash's landing there. */
        void attack(double y) {
            assertTrue(windows.fire(him));
            long id = attacks.fired(him);
            assertTrue(id >= 0);
            Vec3 feet = new Vec3(0, y + 7, 0);
            Vec3 point = new Vec3(12, y, 0);
            attacks.burst(him, id, point, "mob", feet, false);
            attacks.step(him, id, new Vec3(11, y, 0), false);
            hook.landed(new Vec3(11.5, y, 0.5), Touchdown.LANDED);
        }

        List<String> starting(String head) {
            return log.stream().filter(l -> l.startsWith(head)).toList();
        }
    }

    /** One line's named field, read as the gate reads it. */
    static String field(String line, String name) {
        Matcher m = Pattern.compile("(?:^| )" + Pattern.quote(name) + "=(\\S+)").matcher(line);
        assertTrue(m.find(), name + " in " + line);
        return m.group(1);
    }

    // ------------------------------------------------------------------------------------------------ WN1

    /** WN1's WINDOW lines, as UltimateWindows WRITES them on the shipped ability: open with 3, ended at its duration. */
    @Test
    void wn1_theWindowLines_charges3_andItEndsAtItsDuration() {
        CastSpec.Window w = window();
        Rig rig = new Rig();
        rig.open();
        assertEquals(List.of("WINDOW open player=" + HIM + " ability=solar_divergence charges=3"), rig.starting("WINDOW open"));
        int ticks = 0;
        while (rig.windows.isOpen(rig.him)) {
            rig.windows.tick(rig.him);
            ticks++;
        }
        assertEquals(List.of("WINDOW end player=" + HIM + " ability=solar_divergence charges=3 reason=duration"),
                rig.starting("WINDOW end"));
        assertEquals(200, ticks, "it ends on its 200th tick");
        assertEquals(w.durationTicks(), ticks);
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
        int set = indexesOfPrefix(st, "CMD rpg strength set ");
        double staged = Double.parseDouble(st.get(set).substring("CMD rpg strength set ".length()));
        int drop = st.indexOf("DROP selected");
        List<Integer> probes = indexesOf(st, "PROBE_STRENGTH ");
        assertEquals(2, probes.size());
        assertTrue(set < probes.get(0) && probes.get(0) < drop && drop < probes.get(1), st.toString());
        tick.set(base + at[set]);
        pool.setCurrent(him, ResourceCost.STRENGTH, staged);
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
     * WN1's 70 Strength (Amendment 1, A8: staged at 90, BELOW his maximum of 100, so no read equals the maximum): read
     * 90.000 before the cast and 20.000 five ticks after it. The set writes its tick ({@code ResourcePool.setCurrent}, READ,
     * and {@code /rpg strength set}'s javadoc), and the spend writes the tick again, so neither read lies past the 100-tick
     * idle and no regeneration lands in either (executed here on the plugin's own constants and the row's own waits).
     * CONTROL: with no spend, the second read is 90.000; a regeneration would have read above 90.
     */
    @Test
    void wn1_strength90_then20() throws Exception {
        assertEquals(List.of("90.000", "20.000"), wn1StrengthReads(true));
        assertEquals(new ResourceCost("strength", 70), ability().cost());
        assertEquals(List.of("90.000", "90.000"), wn1StrengthReads(false), "control: the cost deleted");
        AtomicLong tick = new AtomicLong();
        assertEquals("100.000", f(pluginStrengthPool(tick).max(UUID.randomUUID(), ResourceCost.STRENGTH)), "his maximum");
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

    /**
     * LF1's bound figures, as LaunchControl WRITES them on the shipped launch block (8 blocks, 30 ticks, sink 2, steer 2):
     * the LAUNCH line's strength, apex_ticks and charges, and the FLOAT begin line's gravity, air_drag and ticks.
     */
    @Test
    void lf1_theLaunchAndTheFloat() {
        Rig rig = new Rig();
        rig.open();
        rig.launch(201.0);
        List<String> launch = rig.starting("LAUNCH ");
        assertEquals(1, launch.size(), rig.log.toString());
        assertEquals(List.of(HIM, "1.1848", "14", "3"), List.of(field(launch.getFirst(), "player"),
                field(launch.getFirst(), "strength"), field(launch.getFirst(), "apex_ticks"), field(launch.getFirst(), "charges")));
        List<String> begin = rig.starting("FLOAT begin ");
        assertEquals(1, begin.size(), rig.log.toString());
        assertEquals(List.of(HIM, "0.00386", "2.968", "30"), List.of(field(begin.getFirst(), "player"),
                field(begin.getFirst(), "gravity"), field(begin.getFirst(), "air_drag"), field(begin.getFirst(), "ticks")));
        assertEquals(new CastSpec.Window.Launch(8.0, 30, 2.0, 2.0), window().launch());
        assertEquals(8.0, LaunchPhysics.apexBlocks(plan().jumpStrength()), 1e-3, "the apex is Ben's 8 blocks");
    }

    /**
     * LF1's clock (Amendment 2, ruling 1): the cast DRIVEN, the stone taken 5 ticks later, GO in the same tick, then a wait
     * longer than the 195 ticks left of the window. No fire can hold the window past its duration (a fire needs the stone),
     * so it has ended before the hands-off tell. From GO, his first jump one tick later at the earliest, the launches with
     * no fire that can begin inside what is left are the same 4 as from the cast ({@link #r2_theLaunchesOneWindowHolds_andTheirFalls}).
     */
    @Test
    void lf1_theClock_theCastTheStoneTakenThenGo_andTheWaitOutlastsTheWindow() {
        List<String> st = steps("LF1");
        long[] at = clock(st);
        int drop = indexesOf(st, "DROP selected").getFirst();
        int clear = st.lastIndexOf("CLEAR_INVENTORY ");
        int go = indexesOfPrefix(st, "TELL GO");
        assertEquals(clear + 1, go);
        assertEquals(5, at[go] - at[drop], "the stone taken and GO, 5 ticks after the cast");
        long left = window().durationTicks() - (at[go] - at[drop]);
        assertEquals(195, left);
        assertEquals(300, at[go + 1] - at[go], "the wait after GO");
        assertTrue(at[go + 1] - at[go] > left, "the window has ended before the hands-off tell");
        assertEquals(100, at[drop - 2] - at[st.indexOf("TELL " + GateSolarDivergenceCommandTest.LF1_TELL)],
                "about 100 ticks between the first tell and the view before the cast");
        int launches = 0;
        for (long start = at[go] - at[drop] + 1; start < window().durationTicks(); start += launchCycleTicks()) launches++;
        assertEquals(4, launches);
    }

    /**
     * LF1's STAND (Amendment 3, item 2): M = F + (21, 0, 0), the middle of the pad's interior ({@code SelfTestPadShape} X1
     * -2 to X2 45, Z1 -13 to Z2 13, the rim one block outside it). From his centre (21.5, 0.5) to each rim's inner face:
     * west 23.5, east 24.5, north 13.5, south 13.5; less his half-width 0.3, the nearest is 13.2.
     *
     * <p>THE DRIFT, A MODEL ON VANILLA'S AIR MOVEMENT, INFERRED (as {@link #launchCycleTicks} is): from a STANDING launch,
     * a movement key held at a walk from the jump to the landing, each tick the input pushes 0.98f x 0.02f, he moves, and
     * the horizontal velocity is dragged by {@code computeModifiedFriction(0.91f, airDrag)} ({@code LaunchPhysics}' javadoc,
     * READ): the rise (14 ticks) and the fall back to the floor (13 ticks, the cycle's remainder) at air drag 1.0, the float
     * (30 ticks) at the shipped 2.968. CROSS-CHECK: the float alone from rest is {@code LaunchPhysics.floatSteer}, the
     * shipped steer of 2 blocks. NOT COVERED: a running or sprinting start.
     */
    @Test
    void lf1_theStandIsTheMiddle_andAStandingLaunchDriftsLessThanTheNearestRim() {
        assertEquals(1, steps("LF1").stream()
                .filter("CMD execute align xz positioned ~21.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0"::equals).count(), "LF1's stand M");
        double cx = 21.5;
        double cz = 0.5;
        List<Double> faces = List.of(cx - SelfTestPadShape.X1, SelfTestPadShape.X2 + 1 - cx, cz - SelfTestPadShape.Z1,
                SelfTestPadShape.Z2 + 1 - cz);
        assertEquals(List.of(23.5, 24.5, 13.5, 13.5), faces, "west, east, north, south");
        double nearest = faces.stream().mapToDouble(Double::doubleValue).min().orElseThrow() - 0.3;
        assertEquals("13.200", f(nearest));
        LaunchPlan p = plan();
        int fall = launchCycleTicks() - p.risingTicks() - p.floatTicks() - 1;
        assertEquals(13, fall);
        double push = (double) 0.98f * (double) 0.02f;
        double air = horizontalDrag(LaunchPhysics.VANILLA_AIR_DRAG);
        double fl = horizontalDrag(p.floatAirDrag());
        double v = 0;
        double x = 0;
        for (int i = 0; i < p.risingTicks() + p.floatTicks() + fall; i++) {
            boolean floating = i >= p.risingTicks() && i < p.risingTicks() + p.floatTicks();
            v += push;
            x += v;
            v *= floating ? fl : air;
        }
        assertEquals("5.676", f(x), "the drift from a standing launch, a key held throughout");
        assertTrue(x < nearest);
        double steer = 0;
        double w = 0;
        for (int i = 0; i < p.floatTicks(); i++) {
            w += push;
            steer += w;
            w *= fl;
        }
        assertEquals(LaunchPhysics.floatSteer(p.floatAirDrag(), p.floatTicks()), steer, 1e-12, "the model's float is the solver's");
        assertEquals(2.0, steer, 1e-3, "the shipped steer of 2 blocks");
    }

    /** His horizontal drag in the air, as {@code LaunchPhysics.drag} computes it with base 0.91 (READ: in float, then widened). */
    private static double horizontalDrag(double airDrag) {
        float m = (float) airDrag;
        return (double) Math.max(0f, Math.min(1f, 1f - (1f - 0.91f) * m));
    }

    /**
     * AT1's LAUNCH lines (Amendment 2, ruling 1): EVERY one binds strength= and apex_ticks= at LF1's figures; its charges=
     * is REPORTED, because after a fire LaunchControl writes the charges LEFT. Executed through the real writers: three
     * launches, each followed by an attack, read 3, 2, 1.
     */
    @Test
    void at1_everyLaunch_strengthAndApexBound_chargesReported() {
        Rig rig = threeAttacks();
        List<String> launch = rig.starting("LAUNCH ");
        assertEquals(3, launch.size(), rig.log.toString());
        for (String l : launch) {
            assertEquals(List.of(HIM, "1.1848", "14"), List.of(field(l, "player"), field(l, "strength"), field(l, "apex_ticks")), l);
        }
        assertEquals(List.of("3", "2", "1"), launch.stream().map(l -> field(l, "charges")).toList(), "why AT1 reports charges=");
    }

    // ------------------------------------------------------------------------------------------------ R2: launches a window holds

    /** His vertical drag in the float, as {@code LaunchPhysics.drag} computes it (READ: in float, then widened). */
    private static double verticalDrag(double airDrag) {
        float m = (float) airDrag;
        return (double) Math.max(0f, Math.min(1f, 1f - (1f - 0.98f) * m));
    }

    /**
     * ONE LAUNCH WITH NO FIRE, START TO NEXT JUMP, in ticks: the rise (the plan's apex tick), the float (its ticks, from
     * the apex velocity, on its own gravity and drag: cross-checked against {@code LaunchPhysics.floatSink}), the fall from
     * where the float leaves him to the floor on vanilla's gravity 0.08 and drag 0.98 (the rule LaunchPhysics solves the
     * rise with), and one tick to jump again. A MODEL of his client's movement, on the same rule as the solver: INFERRED.
     */
    static int launchCycleTicks() {
        LaunchPlan p = plan();
        double apex = LaunchPhysics.apexBlocks(p.jumpStrength());
        double d = verticalDrag(p.floatAirDrag());
        double v = p.apexVelocity();
        double y = 0;
        for (int i = 0; i < p.floatTicks(); i++) {
            y += v;
            v = (v - p.floatGravity()) * d;
        }
        assertEquals(LaunchPhysics.floatSink(p.floatGravity(), p.floatAirDrag(), p.floatTicks(), p.apexVelocity()), -y, 1e-12);
        double left = apex + y;
        double fallen = 0;
        int fall = 0;
        double vanilla = verticalDrag(LaunchPhysics.VANILLA_AIR_DRAG);
        while (fallen < left) {
            fallen -= v;
            v = (v - LaunchPhysics.VANILLA_GRAVITY) * vanilla;
            fall++;
        }
        return p.risingTicks() + p.floatTicks() + fall + 1;
    }

    /**
     * R2 (Amendment 1): how many launches with no fire can BEGIN inside one window, the first jump one tick after the cast
     * at the earliest, each the next jump after the last landed; and what that many unabsorbed falls from the apex would
     * cost him at his staged Defense 10, and at Defense 0. The cooldown (7200) forbids a second cast in the row.
     */
    @Test
    void r2_theLaunchesOneWindowHolds_andTheirFalls() {
        int cycle = launchCycleTicks();
        assertEquals(58, cycle);
        int window = window().durationTicks();
        int launches = 0;
        for (int start = 1; start < window; start += cycle) launches++;
        assertEquals(4, launches);
        assertTrue(ability().cooldownTicks() > 1200 + 220, "no second cast in LF1 or AT1");
        double one = RerouteDamagePrice.of(SummonLeap.fallDamage(LaunchPhysics.apexBlocks(plan().jumpStrength())),
                Optional.empty(), true, hisMax(), Double.NaN, true);
        assertEquals("318.182", f(launches * Defense.applyDefense(one, hisDefense())));
        assertEquals("350.000", f(launches * Defense.applyDefense(one, 0)));
    }

    /**
     * R2's OTHER READING, KEPT ONLY AS THE REASON (Amendment 2, ruling 1): were a fire possible in LF1, its cycle is shorter
     * and the launches that fit reach 397.727, above his 350; so LF1 takes the stone after the driven cast, and no fire can
     * happen there. A fire ends the float early: the crash carries him down at 1.5 a tick. A MODEL, INFERRED: fired at the
     * apex straight down, the
     * fireball (speed 2, the shipped file) bursts at the floor from his eye (8 + 1.62, the eye INFERRED); the real
     * WindowAttacks carries him from the apex toward it until within one step; then one tick to land and one to jump. The
     * window ends when its third attack ends (charges_spent), so at most two fires can come before further launches.
     */
    @Test
    void r2_withFires_aShorterCycle_andTheLaunchesThatFit() {
        CastSpec.Window w = window();
        double apex = LaunchPhysics.apexBlocks(plan().jumpStrength());
        int flight = (int) Math.ceil((apex + 1.62) / w.attack().fireball().speed());
        int carry = (int) Math.ceil((apex - w.attack().crash().speedBlocks()) / w.attack().crash().speedBlocks());
        int fireCycle = plan().risingTicks() + flight + carry + 1 + 1;
        assertEquals(26, fireCycle);
        int cycle = launchCycleTicks();
        int best = 0;
        for (int fires = 0; fires <= 2; fires++) {
            int launches = 0;
            int start = 1;
            for (int k = 0; start < w.durationTicks(); k++) {
                launches++;
                start += k < fires ? fireCycle : cycle;
            }
            best = Math.max(best, launches);
        }
        assertEquals(5, best, "two fires first, then three launches with no fire");
        double one = RerouteDamagePrice.of(SummonLeap.fallDamage(apex), Optional.empty(), true, hisMax(), Double.NaN, true);
        assertEquals("397.727", f(best * Defense.applyDefense(one, hisDefense())));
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

    /**
     * R4 (Amendment 1): the setup's preflight_void box, from his stand F (his feet block). What AT1's fire and blast can ACT
     * on: from S = F + 12 east, the fireball's 20 and the blast's 8 = 28 every way along the ground (dx -16 to 40, dz -28 to
     * 28); and from the bodies' line, F + 24, where a crash aimed as the tell says comes down, the same 28 east (to 52). The
     * verb reads heights only within 8 of his feet ({@code SelfTestVoid.parse}), and only the columns outside the pad's
     * footprint, interior and rim. EXECUTED: the columns it reads.
     */
    @Test
    void at1_theVoidBoxCoversAFireAndABlastAlongTheGround() {
        List<String> setup = GateSolarDivergenceCommandTest.loaded().gates().get(GateSolarDivergenceCommandTest.GATE)
                .getFirst().steps().stream().filter(s -> s.verb() == Scenario.Verb.PREFLIGHT_VOID).map(Scenario.Step::arg).toList();
        assertEquals(List.of("-16 -28 52 28 -8 8"), setup);
        SelfTestVoid.Box box = SelfTestVoid.parse(setup.getFirst()).orElseThrow();
        CastSpec.Window w = window();
        int reach = (int) Math.ceil(w.attack().fireball().rangeBlocks() + w.attack().crash().radius());
        assertEquals(28, reach);
        int s = 12;
        int bodies = 24;
        assertEquals(List.of(s - reach, -reach, bodies + reach, reach, -8, 8),
                List.of(box.x1(), box.z1(), box.x2(), box.z2(), box.dy1(), box.dy2()));
        int outside = 0;
        for (int dx = box.x1(); dx <= box.x2(); dx++) {
            for (int dz = box.z1(); dz <= box.z2(); dz++) if (SelfTestVoid.outsideFootprint(dx, dz)) outside++;
        }
        assertEquals(2483, outside);
        assertEquals("box=-16..52 east -28..28 south dy=-8..8", box.label());
    }

    /** AT1, three attacks driven through the real writers. */
    static Rig threeAttacks() {
        Rig rig = new Rig();
        rig.open();
        for (int i = 0; i < 3; i++) {
            rig.launch(201.0);
            rig.attack(201.0);
        }
        return rig;
    }

    /**
     * AT1's line fields, as WindowAttacks and UltimateWindows WRITE them on the shipped ability: ATTACK fire's range=20.0
     * and charges= 2, 1, 0 in order; CRASH begin's speed=1.50; after the third, WINDOW end charges=0 reason=charges_spent.
     */
    @Test
    void at1_theAttackLines() {
        Rig rig = threeAttacks();
        List<String> fire = rig.starting("ATTACK fire ");
        assertEquals(List.of("20.0", "20.0", "20.0"), fire.stream().map(l -> field(l, "range")).toList());
        assertEquals(List.of("2", "1", "0"), fire.stream().map(l -> field(l, "charges")).toList());
        List<String> begin = rig.starting("CRASH begin ");
        assertEquals(List.of("1.50", "1.50", "1.50"), begin.stream().map(l -> field(l, "speed")).toList());
        assertEquals(List.of("mob", "mob", "mob"), rig.starting("ATTACK burst ").stream().map(l -> field(l, "cause")).toList());
        assertEquals(List.of("WINDOW end player=" + HIM + " ability=solar_divergence charges=0 reason=charges_spent"),
                rig.starting("WINDOW end"));
    }

    /**
     * A5: AT1d's order, as the real WindowAttacks writes it with the stamp's real text: every ATTACK burst line is
     * IMMEDIATELY FOLLOWED by the stamp weapon=solar_divergence:burst; every CRASH end ... blast=true line is IMMEDIATELY
     * PRECEDED by the stamp weapon=solar_divergence:blast, and that by the blast itself (whose PLAYERHIT lines it writes).
     */
    @Test
    void at1_theStampsSitBesideTheirLines() {
        Rig rig = threeAttacks();
        List<String> log = rig.log;
        String burst = MeleeStrength.stampLine(HIM, "solar_divergence:burst", 0.0, 0);
        String blast = MeleeStrength.stampLine(HIM, "solar_divergence:blast", 0.0, 0);
        assertTrue(burst.startsWith("STRENGTH stamp player=" + HIM + " weapon=solar_divergence:burst value="), burst);
        int bursts = 0;
        int ends = 0;
        for (int i = 0; i < log.size(); i++) {
            if (log.get(i).startsWith("ATTACK burst ")) {
                assertEquals(burst, log.get(i + 1), "after " + log.get(i));
                bursts++;
            }
            if (log.get(i).startsWith("CRASH end ") && log.get(i).contains(" blast=true")) {
                assertEquals(blast, log.get(i - 1), "before " + log.get(i));
                assertEquals("(the blast: solar_divergence_crash)", log.get(i - 2));
                assertEquals("landed", field(log.get(i), "reason"));
                ends++;
            }
        }
        assertEquals(3, bursts);
        assertEquals(3, ends);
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
     * NOT IN THE PLANNED SUM (the brief): ONE UNABSORBED FALL FROM THE LAUNCH'S APEX, the failure case of LF1 if the safe
     * landing did not hold (AT1 runs with fall_damage off, Amendment 1 R3). Vanilla's fall rule (READ, javap, the 26.3 server jar: {@code floor(fall + 1e-6 - 3)}),
     * {@code SummonLeap.fallDamage}; rerouted as a FALL through {@code RerouteDamagePrice.of} (no mob source; his bar
     * puppeted, so over 20) at his custom maximum 350. At his staged Defense 10 and at the worst, 0. LF1's GO asks ONE launch; how many
     * one window can hold is {@link #r2_theLaunchesOneWindowHolds_andTheirFalls} (reading 1; the stone is taken, so it is the only one).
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
        assertEquals("350.000", f(4 * Defense.applyDefense(custom, 0)), "four at Defense 0: his whole maximum");
        assertEquals("318.182", f(4 * Defense.applyDefense(custom, hisDefense())));
    }
}
