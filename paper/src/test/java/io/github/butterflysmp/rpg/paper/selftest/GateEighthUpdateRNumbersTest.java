package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.MaxResolver;
import io.github.butterflysmp.rpg.core.combat.RegenResolver;
import io.github.butterflysmp.rpg.core.combat.ResourcePool;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.souls.Souls;
import io.github.butterflysmp.rpg.core.souls.SoulsTransition;
import io.github.butterflysmp.rpg.core.weapon.HeldWeaponSouls;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import io.github.butterflysmp.rpg.paper.content.ElementLoader;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.souls.SoulsCommandLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantValues;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-eighth-update-R: every number BF3R predicts, EXECUTED on the shipped content by walking the scenario's OWN steps through
 * the shipped souls store, cost and cooldown, and then found in the gate document above {@code ## THE BOOT'S READINGS}. The
 * control is BF3's own steps, which read here what they read on the boot of 33d99b71: 0 of 0 souls, and no shot at all.
 */
class GateEighthUpdateRNumbersTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final UUID HIM = new UUID(8, 1);
    private static final int RECONCILE_TICKS = 5;
    private static final String KEY = "revenant_repeater/right_click";

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateEighthUpdateRNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    static String predictions() throws IOException {
        String md = GateEighthUpdateRCommandTest.doc();
        int cut = md.indexOf("## THE BOOT'S READINGS");
        assertTrue(cut > 0, "the readings heading");
        return md.substring(0, cut);
    }

    static void inDoc(String... phrases) throws IOException {
        String p = predictions().replaceAll("\\s+", " ");
        for (String s : phrases) {
            System.out.println("G8RDOC " + s);
            assertTrue(p.contains(s.replaceAll("\\s+", " ")), "the gate predicts: " + s);
        }
    }

    /** BF3R's own section, to the next heading. */
    static String section() throws IOException {
        String p = predictions();
        int from = p.indexOf("\n### BF3R — ");
        assertTrue(from > 0, "the row's heading");
        Matcher end = Pattern.compile("\\n#{2,3} ").matcher(p);
        return p.substring(from, end.find(from + 5) ? end.start() : p.length()).replaceAll("\\s+", " ");
    }

    static void inRow(String... phrases) throws IOException {
        String p = section();
        for (String s : phrases) {
            System.out.println("G8RROW " + s);
            assertTrue(p.contains(s.replaceAll("\\s+", " ")), "BF3R predicts: " + s);
        }
    }

    static EnchantRegistry enchants() {
        ElementRegistry elements = new ElementLoader(quiet()).loadAll(CONTENT.resolve("elements").toFile());
        return EnchantLoader.withWeapons(quiet(), id -> elements.find(id).isPresent(), GateEighthUpdateNumbersTest.weapons()::find, false)
                .loadAll(CONTENT.resolve("enchants").toFile());
    }

    /** What the steps from the chestplate's give to its wear put on it: the clear, then each enchant command, in their order. */
    static EnchantState staged(List<String> steps) {
        int from = steps.indexOf("CMD rpg give iron_chestplate"), to = steps.indexOf(GateEighthUpdateRCommandTest.WEAR);
        EnchantState s = EnchantState.empty();
        if (from < 0) return s;
        for (String st : steps.subList(from, to)) {
            String[] w = st.split(" ");
            if (!st.startsWith("CMD rpg enchant ")) continue;
            s = switch (w[3]) {
                case "clear" -> EnchantState.empty();
                case "candidate" -> s.addCandidate(Integer.parseInt(w[4]), w[5]);
                case "level" -> s.withLevel(Integer.parseInt(w[4]), Integer.parseInt(w[5]), Integer.parseInt(w[6]));
                case "active" -> s.withActive(Integer.parseInt(w[4]), Integer.parseInt(w[5]));
                default -> throw new AssertionError(st);
            };
        }
        return s;
    }

    /** The row walked: each souls reply, each press, each cooldown line, in the file's order and at the file's own ticks. */
    static List<String> walk(List<String> steps, WeaponDefinition weapon, ResourceCost cost) {
        AbilityDefinition d = weapon.trigger("right_click").orElseThrow().ability();
        AbilityDefinition shot = new AbilityDefinition(d.id(), d.displayName(), d.element(), d.cooldownTicks(), cost, d.cast(), d.onHit(),
                d.description(), d.onCast(), d.wears());
        AtomicLong tick = new AtomicLong(1000);
        CombatantStats stats = new CombatantStats();
        stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
        ResourcePool pool = new ResourcePool(tick::get, (MaxResolver) (o, id) -> Souls.RESOURCE.equals(id) ? stats.maxSoulsValue(o) : 100,
                (RegenResolver) (o, id) -> Souls.RESOURCE.equals(id) ? 0.0 : 1.0);
        AbilityService service = new AbilityService(new AbilityRegistry(), new CooldownTracker(tick::get), pool);
        List<String> out = new ArrayList<>();
        service.onCooldownStart((caster, key, start) -> out.add(start.line("<name>", key, tick.get())));
        double bank = EnchantValues.totalFor(staged(steps), enchants(), EnchantEffect.MAX_SOULS);
        boolean worn = false, held = false;
        long since = 0;   // ticks since what he wears or holds last changed: at five the loop has passed, whatever its phase
        for (String st : steps) {
            if (st.startsWith("WAIT ")) {
                long w = Long.parseLong(st.substring(5));
                tick.addAndGet(w);
                since += w;
                if (since >= RECONCILE_TICKS) {
                    SoulsTransition.reconcile(stats, pool, HIM, worn && bank > 0 ? Map.of("soulbank:CHEST", bank) : Map.of(),
                            HeldWeaponSouls.sources(held ? Optional.of(weapon) : Optional.empty(), false));
                }
            } else if (st.equals(GateEighthUpdateRCommandTest.WEAR)) {
                worn = true;
                since = 0;
            } else if (st.equals("CMD rpg give revenant_repeater")) {   // into his empty selected hand: hold: empty stands before it
                held = true;
                since = 0;
            } else if (st.startsWith("CMD rpg souls")) {
                if (st.startsWith("CMD rpg souls set ")) pool.setCurrent(HIM, Souls.RESOURCE, Integer.parseInt(st.substring(18)));
                out.add(SoulsCommandLine.show("<name>", pool.current(HIM, Souls.RESOURCE), pool.max(HIM, Souls.RESOURCE),
                        stats.soulHarvestingValue(HIM), true));
            } else if (st.startsWith("USE ")) {
                CombatantSnapshot him = new CombatantSnapshot(HIM, Vec3.ZERO, 1.62, true, Side.PLAYER, 1.0, 38, 0.0, 0.0, 1.0);
                out.add("PRESS " + service.fireTrigger(him, shot, new Aim(new Vec3(0, 1.62, 0), new Vec3(1, 0, 0))).getClass().getSimpleName());
            }
        }
        return out;
    }

    private static ResourceCost shipped() {
        return GateEighthUpdateNumbersTest.weapon("revenant_repeater").trigger("right_click").orElseThrow().ability().cost();
    }

    /** Clauses 1 to 4, in one walk of the row: the witness, the refusal, the one shot and its one soul, the refusal again. */
    @Test
    void bf3r_theRowWalked_onTheShippedContent() throws IOException {
        WeaponDefinition w = GateEighthUpdateNumbersTest.weapon("revenant_repeater");
        assertEquals(Souls.RESOURCE, shipped().resourceId());
        assertEquals(1.0, shipped().amount(), 0.0);
        List<String> read = walk(GateEighthUpdateRCommandTest.row(), w, shipped());
        read.forEach(l -> System.out.println("G8RWALK " + l));
        String none = "SOULS player=<name> current=0 max=30 harvesting=1 seeded=true", one = none.replace("current=0", "current=1");
        String cooldown = read.stream().filter(l -> l.startsWith("COOLDOWN start ")).findFirst().orElseThrow();
        assertEquals(List.of(none, "PRESS InsufficientResource", one, cooldown, "PRESS Success", none, "PRESS InsufficientResource", none), read,
                "refused for want of a soul both times, never by the cooldown");
        inRow("`" + none + "`", "`" + one + "`", "`" + cooldown.substring(0, cooldown.indexOf(" tick=")));
        assertEquals("COOLDOWN start player=<name> key=" + KEY + " base=16 reduction=0 ticks=16 kind=weapon",
                cooldown.substring(0, cooldown.indexOf(" tick=")));
    }

    /** THE CONTROL: BF3's own steps, by the same walk, read what the boot of 33d99b71 read: no soul held, nothing fired. */
    @Test
    void control_bf3sOwnStepsReadTheVoidTheBootRead() throws IOException {
        List<String> read = walk(GateEighthUpdateRCommandTest.steps("eighth-update", "BF3"), GateEighthUpdateNumbersTest.weapon("revenant_repeater"), shipped());
        String none = "SOULS player=<name> current=0 max=0 harvesting=1 seeded=true";
        assertEquals(List.of(none, "PRESS InsufficientResource", none, "PRESS InsufficientResource", none), read);
        inDoc("`" + none + "`");
    }

    /** Clause 5: with the cost gone the first press fires, at 0 souls; and no soul is ever taken. */
    @Test
    void ifTheRuleIsDeleted_theFirstPressFires() {
        List<String> read = walk(GateEighthUpdateRCommandTest.row(), GateEighthUpdateNumbersTest.weapon("revenant_repeater"), ResourceCost.FREE);
        assertEquals(List.of("PRESS Success", "PRESS Success", "PRESS Success"), read.stream().filter(l -> l.startsWith("PRESS ")).toList());
        assertTrue(read.getLast().contains(" current=1 "), read.toString());
    }

    /** The hit: 38 x 100/100, no enchant, no class bonus, charge 1, crit 1; and the chestplate moves none of them. */
    @Test
    void bf3r_theHit_andTheChestplateMovesNoTerm() throws IOException {
        inRow("`" + GateEighthUpdateNumbersTest.hit(KEY, "undead", GateEighthUpdateNumbersTest.sum(38, 100, 0), 100) + "`");
        assertEquals(38.0, GateEighthUpdateNumbersTest.authored("weapons/revenant_repeater.yml", "attack_damage"), 0.0);
        EnchantState on = staged(GateEighthUpdateRCommandTest.row());
        EnchantRegistry r = enchants();
        Set<EnchantEffect> given = new TreeSet<>();
        for (EnchantEffect e : EnchantEffect.values()) if (EnchantValues.totalFor(on, r, e) != 0.0) given.add(e);
        assertEquals(Set.of(EnchantEffect.MAX_SOULS), given, "the worn piece's enchants give souls and nothing else");
        CombatantStats stats = new CombatantStats();
        stats.register(HIM, CombatantStats.DEFAULT_PLAYER_BASE, true);
        List<Double> before = terms(stats);
        assertTrue(stats.reconcileMaxSoulsModifiers(HIM, Map.of("soulbank:CHEST", EnchantValues.totalFor(on, r, EnchantEffect.MAX_SOULS))));
        assertEquals(30.0, stats.maxSoulsValue(HIM), 0.0);
        assertEquals(before, terms(stats), "attack, class, enchant, crit, attack speed, cooldown reduction");
        var chest = new ArmorLoader(quiet()).loadAll(CONTENT.resolve("armor").toFile()).find("iron_chestplate").orElseThrow();
        assertEquals(16.0, chest.defense(), 0.0, "what the piece itself gives: Defense, no term of a hit he deals");
        inRow("Defense 16");
    }

    private static List<Double> terms(CombatantStats s) {
        return List.of(s.attackValue(HIM), s.classDamageValue(HIM), s.enchantDamagePercentValue(HIM), s.critChanceValue(HIM),
                s.critDamageValue(HIM), s.attackSpeedValue(HIM), s.cooldownReductionValue(HIM));
    }

    /** Each press is followed by more ticks than the shot lives and the cooldown runs; every stat has had its pass by the first. */
    @Test
    void bf3r_theWaits() throws IOException {
        List<String> st = GateEighthUpdateRCommandTest.row();
        AbilityDefinition shot = GateEighthUpdateNumbersTest.weapon("revenant_repeater").trigger("right_click").orElseThrow().ability();
        CastSpec.Projectile p = (CastSpec.Projectile) shot.cast();
        assertEquals(26, p.maxLifetimeTicks());
        assertEquals(16, shot.cooldownTicks());
        int ticks = (int) Math.ceil(10 / p.speed());
        assertEquals(8, ticks);
        List<Integer> uses = new ArrayList<>();
        for (int i = 0; i < st.size(); i++) if (st.get(i).startsWith("USE ")) uses.add(i);
        assertEquals(3, uses.size());
        for (int u : uses) {
            assertEquals("WAIT 30", st.get(u + 1));
            assertEquals("WAIT 1", st.get(u - 1));
            assertEquals("AIM rr", st.get(u - 2));
        }
        long gap = GateEighthUpdateCommandTest.waits(st, uses.get(1), uses.get(2));
        assertEquals(33, gap);
        assertTrue(gap > shot.cooldownTicks() && 30 > p.maxLifetimeTicks());
        assertEquals("WAIT 10", st.get(st.indexOf("CMD rpg souls set 0") - 1), "past the five-tick loop");
        inRow("30 ticks", "at most 26 ticks", "10 blocks at 1.25 a tick is 8 ticks", gap + " ticks after the second");
    }

    @Test
    void bf3r_theZombiesHealth() throws IOException {
        String seeded = GateEighthUpdateNumbersTest.f(MobScaling.maxHealth(1000.0, false, true, MobScaling.GS_BASELINE));
        assertEquals("5000.000", seeded);
        inRow("seeded " + seeded);
    }

    /** Every sent=, base=, ticks= and max= figure of the row's section is the row's own. */
    @Test
    void everyBindingFigureOfTheRow() throws IOException {
        for (var want : Map.of("sent", Set.of("38.000"), "base", Set.of("16"), "ticks", Set.of("16"), "max", Set.of("30"),
                "current", Set.of("0", "1"), "triggerScore", Set.of("100")).entrySet()) {
            Set<String> read = new TreeSet<>();
            Matcher m = Pattern.compile("(?<![A-Za-z_])" + want.getKey() + "=([0-9]+(?:\\.[0-9]+)?)").matcher(section());
            while (m.find()) read.add(m.group(1));
            assertEquals(new TreeSet<>(want.getValue()), read, want.getKey());
        }
    }

    // ---- R0 ----

    @Test
    void r0_theContentLines_atThisHead() throws Exception {
        List<String> dev = new ArrayList<>(GateSecondUpdateNumbersTest.devOnLoadedLines());
        List<String> more = new ArrayList<>();
        new io.github.butterflysmp.rpg.paper.content.DurabilityLoader(GateFourthUpdateNumbersTest.capturing(more))
                .load(CONTENT.resolve("durability.yml").toFile(), () -> null);
        new io.github.butterflysmp.rpg.paper.content.RepairLoader(GateFourthUpdateNumbersTest.capturing(more), n -> true)
                .load(CONTENT.resolve("repair.yml").toFile(), () -> null);
        new io.github.butterflysmp.rpg.paper.content.WorldDropLoader(GateFourthUpdateNumbersTest.capturing(more), id -> true,
                id -> false, m -> true, c -> true).loadAll(CONTENT.resolve("loot").resolve("world").toFile());
        for (String l : more) dev.add(l.substring("INFO ".length()));
        dev.add(io.github.butterflysmp.rpg.paper.mining.PackBytes.line("pack/rpg-pack.zip",
                io.github.butterflysmp.rpg.paper.mining.PackBytes.fromJar()));
        assertEquals(14, dev.size(), dev.toString());
        for (String l : dev) inDoc("`" + l + "`");
        String first = GateEighthUpdateNumbersTest.predictions();
        for (String l : dev) assertTrue(first.contains("`" + l + "`"), "the same line the first gate predicted: " + l);
    }

    @Test
    void r0_theSelftestCount() throws IOException {
        var l = GateEighthUpdateRCommandTest.loaded();
        int scenarios = l.gates().values().stream().mapToInt(List::size).sum() - l.gates().size();
        assertEquals(1036 + 1, scenarios);
        assertEquals(105, l.gates().size());
        assertEquals("eighth-update-r", List.copyOf(l.gates().keySet()).getLast());
        inDoc("Selftest: dev server, " + scenarios + " scenarios across " + l.gates().size() + " gates [melee-cell, …, eighth-update, eighth-update-r]");
    }

    // ---- the clock ----

    @Test
    void theClock_theWaitsAndTheUpperBound() throws IOException {
        List<Scenario> gate = GateEighthUpdateRCommandTest.loaded().gates().get(GateEighthUpdateRCommandTest.GATE);
        long waits = 0, setup = 0, kills = 0;
        for (Scenario s : gate) {
            for (Scenario.Step st : s.steps()) {
                if (SelfTestStaging.isKill(st)) kills++;
                if (st.verb() != Scenario.Verb.WAIT) continue;
                long t = Long.parseLong(st.arg().trim());
                waits += t;
                if (s.row().equals("setup")) setup += t;
            }
        }
        long each = SelfTestStaging.LEFTOVER_WAIT_TICKS + SelfTestStaging.ROW_END_TICKS + SelfTestStaging.ROW_END_REDRAIN_TICKS;
        long bound = waits + kills * SelfTestStaging.SETTLE_CAP_TICKS + gate.size() * each;
        System.out.println("G8RCLOCK waits=" + waits + " setup=" + setup + " kills=" + kills + " bound=" + bound);
        inDoc("The waits sum to " + waits + " ticks (" + secs(waits) + " s): " + setup + " in the setup and " + (waits - setup) + " in BF3R",
                kills + " `kill` steps at the settle's cap of " + SelfTestStaging.SETTLE_CAP_TICKS + " ticks (" + kills * SelfTestStaging.SETTLE_CAP_TICKS + ")",
                gate.size() + " scenarios at " + each + " ticks each (" + gate.size() * each + ")",
                "THE RUN'S UPPER BOUND, " + bound + " ticks (" + secs(bound) + " s)", "it ends by " + (18000 + bound) + ", before 23000");
        assertTrue(18000 + bound < 23000);
        assertEquals("CMD kill @e[tag=rr,distance=..48]", GateEighthUpdateRCommandTest.row().getLast(), "no settle falls inside the row");
    }

    private static String secs(long ticks) {
        return String.format(Locale.ROOT, "%.2f", ticks / 20.0);
    }
}
