package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.RapidFire;
import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.core.build.LoadoutSlot;
import io.github.butterflysmp.rpg.core.combat.BowForce;
import io.github.butterflysmp.rpg.core.combat.CooldownReduction;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.DrawRelease;
import io.github.butterflysmp.rpg.core.combat.Hazes;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.combat.ReloadTime;
import io.github.butterflysmp.rpg.core.combat.TracedHit;
import io.github.butterflysmp.rpg.core.enchant.DamageEnchants;
import io.github.butterflysmp.rpg.core.mob.MobHostility.Side;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonGuard;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonTrace;
import io.github.butterflysmp.rpg.core.summon.SummonVanguard;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.QuiverRefill;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.AbilityLoader;
import io.github.butterflysmp.rpg.paper.content.ElementLoader;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import io.github.butterflysmp.rpg.paper.weapon.WeaponLore;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-eighth-update (the seat's brief "G8", 2026-12-24): every number the gate's predictions quote is EXECUTED here, on the
 * shipped content and the shipped core at this head, fed the rows' staged inputs, and each is then found in the gate document
 * above {@code ## THE BOOT'S READINGS}, a row's figures in that row's own section ({@link #inRow}), in the words it
 * predicts. The lines are built by the methods that write them.
 */
class GateEighthUpdateNumbersTest {

    /** The scenario's waits, recounted from the file (the ask's own window is not a wait step). */
    static final long TOTAL_WAITS = 3255;

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final UUID HIM = new UUID(8, 1);
    private static final UUID BODY = new UUID(8, 2);
    private static final UUID A = new UUID(8, 3);
    private static final UUID B = new UUID(8, 4);

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateEighthUpdateNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    static String predictions() throws IOException {
        String md = GateEighthUpdateCommandTest.doc();
        int cut = md.indexOf("## THE BOOT'S READINGS");
        assertTrue(cut > 0, "the readings heading");
        return md.substring(0, cut);
    }

    static void inDoc(String... phrases) throws IOException {
        for (String s : phrases) System.out.println("G8DOC " + s);
        String p = predictions().replaceAll("\\s+", " ");
        for (String s : phrases) assertTrue(p.contains(s.replaceAll("\\s+", " ")), "the gate predicts: " + s);
    }

    /** One row's own section: from its {@code ### ROW } heading to the next heading. */
    static String section(String row) throws IOException {
        String p = predictions();
        int from = p.indexOf("\n### " + row + " — ");
        assertTrue(from > 0, "the row's heading: " + row);
        Matcher end = Pattern.compile("\\n#{2,3} ").matcher(p);
        return p.substring(from, end.find(from + 5) ? end.start() : p.length()).replaceAll("\\s+", " ");
    }

    /** {@link #inDoc}, but in the row's OWN section: a figure standing in another row's does not count. */
    static void inRow(String row, String... phrases) throws IOException {
        String p = section(row);
        for (String s : phrases) {
            System.out.println("G8ROW " + row + " " + s);
            assertTrue(p.contains(s.replaceAll("\\s+", " ")), row + " predicts: " + s);
        }
    }

    static double authored(String path, String key) throws IOException {
        Matcher m = Pattern.compile("(?m)^\\s*" + Pattern.quote(key) + ":\\s*([0-9.]+)")
                .matcher(Files.readString(CONTENT.resolve(path), StandardCharsets.UTF_8).replace("\r", ""));
        assertTrue(m.find(), path + ": " + key);
        return Double.parseDouble(m.group(1));
    }

    static List<Integer> levels(String enchant) throws IOException {
        Matcher m = Pattern.compile("(?m)^\\s*(?:value_by_level|bow_refill_by_level):\\s*\\[([^\\]]+)\\]")
                .matcher(Files.readString(CONTENT.resolve("enchants/" + enchant + ".yml"), StandardCharsets.UTF_8));
        List<Integer> out = new ArrayList<>();
        while (m.find()) {
            out.clear();   // deft_hands: the bow's own list comes after the crossbow's percent
            for (String s : m.group(1).split(",")) out.add(Integer.parseInt(s.trim()));
        }
        assertFalse(out.isEmpty(), enchant);
        return out;
    }

    static WeaponRegistry weapons() {
        return WeaponLoader.resolving(quiet(), summons()::find).loadAll(CONTENT.resolve("weapons").toFile());   // the server's resolving form
    }

    static WeaponDefinition weapon(String id) {
        return weapons().find(id).orElseThrow();
    }

    static io.github.butterflysmp.rpg.core.summon.SummonRegistry summons() {
        return new SummonLoader(quiet(), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(CONTENT.resolve("summons").toFile());
    }

    static SummonDefinition summon(String id) {
        return summons().find(id).orElseThrow();
    }

    /** The document's form of a line: the ids it cannot know put back as the row writes them, the tick dropped. */
    static String line(String l) {
        return l.replace(HIM.toString(), "<uuid>").replace(BODY.toString(), "<golem>").replace(A.toString(), "<a>")
                .replace(B.toString(), "<b>");
    }

    /**
     * EVERY TERM OF A PLAYER'S HIT at the rows' staging: hitBase = scaled(amount, score) x (1 + enchant percent/100) + class
     * bonus 0; dealt = hitBase x charge 1.0 x crit 1.0 (the crit charm: level 1's chance less 1.0, so no roll crits).
     */
    static double sum(double amount, int score, double percent) {
        double crit = Crit.multiplier(LevelBonus.at(1).critChance() - 1.0, 0.5, 0.0);
        assertEquals(1.0, crit, 0.0, "the crit charm");
        return HitDamage.dealt(HitDamage.hitBase(GearScore.scaledDamage(amount, score), percent, 0.0), 1.0, crit);
    }

    static String hit(String source, String element, double sent, int score) {
        String l = new TracedHit(HIM, source, A, element, sent, false, score).line("zombie");
        return l.substring(l.indexOf("source="), l.indexOf(" target=")) + " " + l.substring(l.indexOf("element="));
    }

    static String releaseLine(String weapon, int ticks, double rate, int draw, int rounds) throws Exception {
        var decided = DrawRelease.class.getMethod("decide", double.class, int.class, int.class, boolean.class);
        DrawRelease d = (DrawRelease) decided.invoke(null, RapidFire.counted(ticks, rate), draw, rounds, false);
        var m = Class.forName("io.github.butterflysmp.rpg.paper.weapon.PlumeDraw").getDeclaredMethod("releaseLine",
                String.class, String.class, int.class, double.class, int.class, DrawRelease.class);
        m.setAccessible(true);
        return (String) m.invoke(null, "<name>", weapon, ticks, rate, draw, d);
    }

    static List<String> lore(String id, int score) {
        ElementRegistry elements = new ElementLoader(quiet()).loadAll(CONTENT.resolve("elements").toFile());
        List<String> out = new ArrayList<>();
        for (Component c : WeaponLore.build(weapon(id), elements, OptionalInt.empty(), OptionalInt.empty(), OptionalInt.of(score))) {
            out.add(net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(c));
        }
        System.out.println("G8LORE " + id + " " + out);
        return out;
    }

    static void dumpHas(String row, String id, String... lines) throws IOException {
        List<String> l = lore(id, 100);
        for (String s : lines) {
            assertTrue(l.contains(s), id + ": " + s + " in " + l);
            inRow(row, "\"" + s + "\"");
        }
        assertTrue(weapon(id).flavor().isEmpty(), id + " ships no flair line");
    }

    // ---- TB, RS, RC, OG8: the dumps, and their hits ----

    @Test
    void tb_theTatteredBow() throws Exception {
        dumpHas("TB1", "tattered_bow", "Ranged Damage: 20", "Draw Time: 0.9s", "Common Ranged Weapon");
        assertEquals("rpg:bow/tattered_bow", io.github.butterflysmp.rpg.paper.weapon.BowModels.modelOf(weapon("tattered_bow")).orElseThrow().toString());
        inRow("TB1", "`\"rpg:bow/tattered_bow\"`");
        int draw = weapon("tattered_bow").drawTicks();
        assertEquals(18, draw);
        float full = BowForce.force(18, draw), under = BowForce.force(17, draw);
        assertEquals("1.000", f(full));
        assertTrue(under < 1.0f, "17 of 18 is below full");
        inRow("TB2", "`" + releaseLine("tattered_bow", 18, 1.0, draw, 10) + "`", "`" + releaseLine("tattered_bow", 17, 1.0, draw, 9) + "`");
        inRow("TB2", "`" + hit("tattered_bow/draw", "kinetic", sum(20 * full, 150, 0), 150) + "`",
                "`" + hit("tattered_bow/draw", "kinetic", sum(20 * under, 150, 0), 150) + "`");
    }

    @Test
    void rs_rc_theRustySwordAndTheRottenScepter() throws Exception {
        dumpHas("RS1", "rusty_sword", "Melee Damage: 22", "Attack Speed: 1.7", "Common Melee Weapon");
        inRow("RS1", "`" + hit("rusty_sword/left_click", "kinetic", sum(22, 150, 0), 150) + "`");
        dumpHas("RC1", "rotten_scepter", "Light Bolt Right-Click", "Fires a slow bolt of light.", "Magic Damage: 26",
                "Cooldown: 1.2s | Mana Cost: 4", "Common Magic Weapon");
        inRow("RC2", "`" + hit("rotten_scepter/right_click", "kinetic", sum(26, 150, 0), 150) + "`", "down by 4.000");
        assertEquals(4.0, authored("weapons/rotten_scepter.yml", "amount"), 0.0);
        AbilityDefinition bolt = weapon("rotten_scepter").trigger("right_click").orElseThrow().ability();
        CastSpec.Projectile p = (CastSpec.Projectile) bolt.cast();
        assertEquals("35.000", f(p.speed() * p.maxLifetimeTicks()));
        inRow("RC3", "0.7 x 50 = 35.000 blocks", "sent=" + f(sum(26, 150, 0)));
        inRow("RC2", cooldown("rotten_scepter/right_click", bolt.cooldownTicks(), CooldownReduction.Kind.WEAPON));
        inRow("GS3", cooldown("rotten_scepter/right_click", bolt.cooldownTicks(), CooldownReduction.Kind.WEAPON));
        assertEquals(24, bolt.cooldownTicks());
    }

    static String cooldown(String key, int base, CooldownReduction.Kind kind) {
        String cd = CooldownReduction.start(base, 0, kind).line("<name>", key, 0);
        assertTrue(cd.endsWith(" tick=0"), cd);
        return "`" + cd.substring(0, cd.length() - " tick=0".length());
    }

    // ---- BQ, BF: the quiver and the magazines ----

    /** The refill driven tick by tick from credit 0 (the quiver was full the tick before): the counts after each tick. */
    static List<String> refills(int from, int capacity, int rate, int ticks) {
        List<String> out = new ArrayList<>();
        int count = from, credit = 0;
        for (int t = 1; t <= ticks; t++) {
            QuiverRefill.Step s = QuiverRefill.tick(count, credit, OptionalInt.of(capacity), false, rate);
            if (s.change() == QuiverRefill.Change.GAINED) out.add(s.count() + "@" + t);
            count = s.count();
            credit = s.credit();
        }
        return out;
    }

    @Test
    void bq_theRefill_theRates_theCap() throws IOException {
        assertEquals(2, QuiverRefill.rate(0));
        assertEquals(List.of(1, 2, 3), levels("deft_hands"));
        assertEquals(5, QuiverRefill.rate(3));
        assertEquals(List.of("11@10", "12@20", "13@30", "14@40"), refills(10, 24, 2, 45));
        assertEquals(refills(10, 24, 2, 45), refills(10, 24, 2, 49), "four, whatever tick the pass runs on (45, give or take 4)");
        assertEquals(refills(10, 24, 2, 45), refills(10, 24, 2, 41));
        assertEquals(List.of("23@10", "24@20"), refills(22, 24, 2, 40), "and it stops at 24");
        assertEquals(List.of("6@4", "7@8", "8@12", "9@16"), refills(5, 24, 5, 18));
        assertEquals(List.of("4@10", "5@20", "6@30"), refills(3, 24, 2, 37));
        assertEquals(List.of("1@10", "2@20", "3@30", "4@40", "5@50"), refills(0, 24, 2, 55));
        inRow("BQ1", "`count=11`, `12`, `13`, `14`, each `tick=` 10 after the one before", "each `capacity=24 rate=2`",
                "`count=23`, then `24`, and no more", "`NEXUS … material=arrow amount=14`", "`NEXUS … amount=24`");
        inRow("BQ3", "`count=6`, `7`, `8`, `9`, each `tick=` 4 after the one before, each `rate=5`", "line reads `rate=2`, their ticks 10 apart");
        inRow("BQ4", "`count=4`, `5`, `6`, each `rate=2`", "`NEXUS … amount=6`");
        inRow("BQ7", "`count=1` 10 ticks after the release");
        assertEquals(List.of(6, 12, 18), levels("expanded_quiver"));
        int worn = 24 + 18;
        assertEquals(42, worn);
        QuiverRefill.Step off = QuiverRefill.tick(worn, 0, OptionalInt.of(24), false, 2);
        assertEquals(QuiverRefill.Change.CLAMPED, off.change());
        assertEquals(24, off.count());
        inRow("BQ5", "`Quiver: 42/42 (yours, holding bow)`", "`QUIVER clamp player=<name> from=42 to=24");
    }

    @Test
    void bq7_theEmptyRelease() throws Exception {
        inRow("BQ7", "`" + releaseLine("bow", 20, 1.0, 20, 0) + "`");
        var words = Class.forName("io.github.butterflysmp.rpg.paper.weapon.PlumeNotice").getDeclaredField("QUIVER_EMPTY");
        words.setAccessible(true);
        inRow("BQ7", "\"" + words.get(null) + "\"");
        // A driven release reaches PlumeDraw.onRelease, whose fire() calls PlumeNotice.noRounds on NO_ROUNDS; the reason is a
        // literal there, and the call needs a live player, so it is read from the source (A1.1). The control is the other
        // notice's own method, whose token the same cut must find and this path never calls.
        assertTrue(method("weapon/PlumeDraw.java", "private void fire(").contains("PlumeNotice.noRounds(player, cooldowns, adapters.notices())"));
        assertFalse(method("weapon/PlumeDraw.java", "private void fire(").contains("QuiverNotice"));
        assertTrue(method("weapon/PlumeNotice.java", "public static void noRounds(").contains("Component.text(QUIVER_EMPTY,"));
        assertEquals("plume_no_rounds", reason("weapon/PlumeNotice.java", "public static void noRounds("));
        assertEquals("quiver_empty", reason("weapon/QuiverNotice.java", "public static void empty("), "control: the cut reads a method's own token");
        inRow("BQ7", "`HUD hold-end player=<name> reason=plume_no_rounds …`");
        assertFalse(section("BQ7").contains("quiver_empty"), "this path never sends it");
    }

    /** BF1's notice, and BQ6's absence of it: a driven swing reaches onSwing, whose reload tells reloadStarted. */
    @Test
    void bf1_bq6_theReloadsNotice() throws IOException {
        String swing = method("listener/WeaponLeftClickListener.java", "private void onSwing(");
        assertTrue(swing.contains("QuiverNotice.reloadStarted(player, cooldowns, adapters.notices());"));
        assertTrue(method("listener/WeaponLeftClickListener.java", "public void onArmSwing(").contains("onSwing(event.getPlayer());"));
        assertEquals("quiver_reload_started", reason("weapon/QuiverNotice.java", "public static void reloadStarted("));
        inRow("BF1", "`HUD hold-end player=<name> reason=quiver_reload_started …`");
        inRow("BQ6", "`HUD hold-end … reason=quiver_reload_started`");
    }

    /** One method's source, from its declaration to its closing brace at the declaration's own indent, comments dropped. */
    static String method(String file, String declaration) throws IOException {
        String src = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper").resolve(file),
                StandardCharsets.UTF_8).replace("\r", "");
        int from = src.indexOf("    " + declaration);
        assertTrue(from > 0, file + ": " + declaration);
        int to = src.indexOf("\n    }", from);
        assertTrue(to > from, file + ": the end of " + declaration);
        return src.substring(from, to).replaceAll("(?m)//.*$", "");
    }

    /** The reason token a notice method hands the bar: the last string literal of its one {@code bar.notice(} call. */
    static String reason(String file, String declaration) throws IOException {
        Matcher m = Pattern.compile("bar\\.notice\\(player, .*, \"([a-z_]+)\"\\);").matcher(method(file, declaration));
        assertTrue(m.find(), declaration + " tells the bar");
        String token = m.group(1);
        assertFalse(m.find(), declaration + " tells it once");
        return token;
    }

    @Test
    void bf_theReloads_theSoul_theNugget() throws Exception {
        for (String id : List.of("boltor", "breacher")) {
            int base = (int) authored("weapons/" + id + ".yml", "reload_ticks");
            assertEquals(60, base);
            String l = ReloadTime.line(HIM, id, base, base, 0, base);
            String row = id.equals("boltor") ? "BF1" : "BF2";
            inRow(row, "`" + line(l).substring(0, line(l).indexOf(" start=")));
        }
        inRow("BF1", "`completesAt=` 60 after `start=`", "`NEXUS … amount=8`");
        inRow("BF2", "`NEXUS … amount=2`");
        assertEquals(8.0, authored("weapons/boltor.yml", "quiver_size"), 0.0);
        assertEquals(2.0, authored("weapons/breacher.yml", "quiver_size"), 0.0);
        AbilityDefinition shot = weapon("revenant_repeater").trigger("right_click").orElseThrow().ability();
        inRow("BF3", cooldown("revenant_repeater/right_click", shot.cooldownTicks(), CooldownReduction.Kind.WEAPON),
                "`" + hit("revenant_repeater/right_click", "undead", sum(38, 100, 0), 100) + "`");
        assertEquals(12.0, authored("weapons/slingshot.yml", "wind_ticks"), 0.0);
        inRow("BF4", "`SLINGRELEASE player=<name> weapon=slingshot ticks=12 wind=12 result=shot ammo=iron_nugget",
                "`SLINGRELEASE player=<name> weapon=slingshot ticks=12 wind=12 result=no_ammo`");
    }

    // ---- HZ: Haze ----

    @Test
    void hz_theHaze_andTheBreakingShot() throws Exception {
        assertEquals(List.of(40, 60, 80), levels("haze"));
        double percent = authored("enchants/haze.yml", "damage_percent");
        assertEquals(30.0, percent, 0.0);
        assertEquals(List.of(5, 10, 15), levels("power"));
        assertEquals("20.000", f(MobScaling.maxHealth(4.0, false, true, MobScaling.GS_BASELINE)));
        assertEquals("5000.000", f(MobScaling.maxHealth(1000.0, false, true, MobScaling.GS_BASELINE)));
        String shot = "whisper_of_the_void/draw";
        assertEquals("40.000", f(sum(40, 100, 0)));
        assertEquals("44.000", f(sum(40, 100, 10)));
        assertEquals("56.000", f(sum(40, 100, 10 + percent)));
        assertEquals("57.200", f(sum(40, 100, 10) * 1.30), "multiplying instead would read this");
        inRow("HZ1", "`" + hit(shot, "void", sum(40, 100, 0), 100) + "`", "seeded 20.000");
        inRow("HZ3", "`" + hit(shot, "void", sum(40, 100, 10), 100) + "`", "`" + hit(shot, "void", sum(40, 100, 40), 100) + "`",
                "`sent=" + f(sum(40, 100, 10)) + "`", "multiplied it would read 57.200", "seeded 20.000");
        inRow("HZ4", "`" + hit(shot, "void", sum(40, 100, percent), 100) + "`", "seeded 20.000");
        for (String row : List.of("HZ1", "HZ3", "HZ4")) inRow(row, cut(Hazes.startLine("<name>", 0, 3, 80, 0, false)));
        inRow("HZ2", cut(Hazes.startLine("<name>", 0, 3, 80, 1, false)));
        String expired = Hazes.endLine("<name>", 0, Blinks.EndReason.EXPIRED, 80);
        for (String row : List.of("HZ1", "HZ4")) inRow(row, "`" + expired.substring(expired.indexOf("reason=")) + "`");
        for (String row : List.of("HZ3", "HZ4")) inRow(row, "`reason=" + Hazes.reason(Blinks.EndReason.CAST) + "`");
        String bonus = Hazes.bonusLine("<name>", 0, "whisper_of_the_void", percent);
        inRow("HZ3", "`" + bonus.substring(bonus.indexOf("weapon=")) + "`");
        inRow("HZ4", "`" + bonus.substring(bonus.indexOf("percent=")) + "`");
    }

    /** A1.2: at a breaking shot HAZE end is written before HAZE bonus: the rows say so, and the code's own order holds it. */
    @Test
    void hz_theEndIsWrittenBeforeTheBonus() throws IOException {
        String service = Files.readString(Path.of("..", "core", "src", "main", "java", "io", "github", "butterflysmp", "rpg", "core",
                "ability", "AbilityService.java"), StandardCharsets.UTF_8);
        assertTrue(service.lastIndexOf("castAccepted.accepted(") > 0
                && service.lastIndexOf("castAccepted.accepted(") < service.lastIndexOf("return new CastResult.Success("), "the accept, then the Success");
        String fire = Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper", "weapon",
                "WeaponFire.java"), StandardCharsets.UTF_8);
        int fired = fire.indexOf("weaponService.fire(caster, binding.get(), aim, pressBehaviours, shotRate)");
        int bonus = fire.indexOf("Hazes.bonusLine(");
        int flown = fire.indexOf("adapters.scheduler().onRegion(eye");
        assertTrue(fired > 0 && fired < bonus && bonus < flown, "the fire returned, then the bonus line, then the arrow's task: "
                + fired + " " + bonus + " " + flown);
        for (String row : List.of("HZ3", "HZ4")) {
            String s = section(row);
            int end = s.indexOf("`reason=attack`"), line = s.indexOf("`HAZE bonus ");
            assertTrue(end > 0 && end < line, row + " writes the end first");
        }
    }

    /** From {@code level=} on: the fields of a Haze line a row can bind (its tick is the server's). */
    private static String cut(String l) {
        return "`" + l.substring(l.indexOf("level=")) + "`";
    }

    @Test
    void hz5_theTwoPools() throws Exception {
        Class<?> pools = Class.forName("io.github.butterflysmp.rpg.paper.content.RollPools");
        var load = pools.getDeclaredMethod("load");
        load.setAccessible(true);
        Object p = load.invoke(null);
        var has = pools.getDeclaredMethod("has", WeaponDefinition.class);
        has.setAccessible(true);
        ElementRegistry elements = new ElementLoader(quiet()).loadAll(CONTENT.resolve("elements").toFile());
        WeaponRegistry weapons = weapons();
        var roster = io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.roster(io.github.butterflysmp.rpg.paper.content.EnchantLoader
                .withWeapons(quiet(), id -> elements.find(id).isPresent(), weapons::find, false)
                .loadAll(CONTENT.resolve("enchants").toFile()).all());
        Map<String, List<String>> read = new LinkedHashMap<>();
        for (String id : List.of("whisper_of_the_void", "bow")) {
            WeaponDefinition w = weapon(id);
            read.put(id, io.github.butterflysmp.rpg.core.enchant.EnchantRoll.uniquePoolFor(w.gearElement(),
                    (io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Has) has.invoke(p, w),
                    io.github.butterflysmp.rpg.core.weapon.GearClass.of(w.weaponClass()), roster).stream()
                    .map(io.github.butterflysmp.rpg.core.enchant.EnchantRoll.Rollable::enchantId).toList());
        }
        System.out.println("G8POOL " + read);
        assertTrue(read.get("whisper_of_the_void").contains("haze"));
        assertFalse(read.get("bow").contains("haze"));
        inRow("HZ5", "`Unique pool: " + String.join(", ", read.get("whisper_of_the_void")) + "`");
    }

    // ---- GS: Gunslinger ----

    @Test
    void gs_theCast_theDraws_theCooldowns() throws Exception {
        AbilityDefinition g = new AbilityLoader(quiet()).loadAll(CONTENT.resolve("abilities").toFile()).find("gunslinger").orElseThrow();
        CastSpec.RapidFire spec = (CastSpec.RapidFire) g.cast();
        RapidFire.State s = RapidFire.start(1000, spec);
        assertEquals(120, s.endTick() - s.startTick());
        assertEquals(1.5, s.rate(), 0.0);
        inRow("GS1", "`RAPIDFIRE start player=<name> t=<T> until=<T + 120> rate=1.500`", "`RAPIDFIRE end player=<name> t=<T + 120> why=expired`");
        assertEquals("RAPIDFIRE start player=<name> t=1000 until=1120 rate=1.500", RapidFire.startLine("<name>", s));
        assertEquals("RAPIDFIRE end player=<name> t=1120 why=expired", RapidFire.endLine("<name>", 1120, "expired"));
        assertEquals(40.0, authored("abilities/gunslinger.yml", "amount"), 0.0);
        inRow("GS1", cooldown("gunslinger", g.cooldownTicks(), CooldownReduction.Kind.ACTIVE), "40.000 less");
        assertEquals(600, g.cooldownTicks());
        inRow("GS2", "`" + releaseLine("bow", 14, 1.0, 20, 10) + "`", "`" + releaseLine("bow", 14, 1.5, 20, 9) + "`");
        assertEquals("21.000", f(RapidFire.counted(14, 1.5)));
        assertEquals("12.000", f(RapidFire.counted(8, 1.5)));
        inRow("GS2", "8 x 1.5 = 12.000", "14 x 1.5 = 21.000");
        int off = weapon("boltor").trigger("right_click").orElseThrow().ability().cooldownTicks();
        int on = RapidFire.cooldownTicks(off, 1.5, 0);
        assertEquals(16, off);
        assertEquals(11, on);
        inRow("GS3", cooldown("boltor/right_click", off, CooldownReduction.Kind.WEAPON), cooldown("boltor/right_click", on, CooldownReduction.Kind.WEAPON));
    }

    /** The Dragon's Plume under it: numbers only (the seat's ruling: no row). */
    @Test
    void gs_thePlumesSteps_noRow() {
        int draw = weapon("dragons_plume").drawTicks();
        int off = 0, on = 0;
        while (BowForce.force(off, draw) < 1.0f) off++;
        while (BowForce.force(RapidFire.counted(on, 1.5), draw) < 1.0f) on++;
        System.out.println("G8PLUME draw=" + draw + " full off=" + off + " on=" + on);
        assertEquals(draw, off);
        assertEquals((int) Math.ceil(draw / 1.5), on);
    }

    @Test
    void gs5_thePickersLines() throws Exception {
        Class<?> t = Class.forName("io.github.butterflysmp.rpg.paper.menu.BuildLoreTest");
        var load = t.getDeclaredMethod("load");
        load.setAccessible(true);
        Object s = load.invoke(null);
        Map<String, Object> part = new LinkedHashMap<>();
        for (String n : List.of("abilities", "pools", "elements")) {
            var get = s.getClass().getDeclaredMethod(n);
            get.setAccessible(true);
            part.put(n, get.invoke(s));
        }
        var def = ((io.github.butterflysmp.rpg.core.ability.AbilityRegistry) part.get("abilities")).find("gunslinger").orElseThrow();
        var lore = Class.forName("io.github.butterflysmp.rpg.paper.menu.BuildPickerMenu").getDeclaredMethod("abilityOptionLore",
                AbilityDefinition.class, AbilityDefinition.class, LoadoutSlot.class,
                io.github.butterflysmp.rpg.core.build.PoolRegistry.class, ElementRegistry.class, List.class);
        lore.setAccessible(true);
        List<String> out = new ArrayList<>();
        for (Object c : (List<?>) lore.invoke(null, def, def, LoadoutSlot.ACTIVE_1, part.get("pools"), part.get("elements"), List.of())) {
            out.add(net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize((Component) c));
        }
        System.out.println("G8PICKER " + out);
        for (String l : out) if (!l.isEmpty()) inRow("GS5", "\"" + l + "\"");
        assertTrue(out.contains("Kinetic Ranger Active"), out.toString());
        String flat = String.join(" ", out);
        assertTrue(flat.contains("Increases rate of fire of all ranged weapons by 50% for 6 seconds."), flat);
    }

    // ---- OG: the Overgrown Totem ----

    static SummonStore.Summon cast(String weapon, String id, int score) {
        return SummonStore.Summon.cast(HIM, weapon, BODY, summon(id), score, "kinetic");
    }

    @Test
    void og_theCast_theStrike_theKnocks() throws Exception {
        dumpHas("OG8", "overgrown_totem", "Summon Health: 200", "Summon Damage: 25", "Attack Speed: 1.5s",
                "Raise the Overgrown Golem Right-Click", "Charge Left-Click", "Cooldown: 20.0s | Mana Cost: 30",
                "Common Summoner Weapon");
        assertFalse(String.join("|", lore("overgrown_totem", 100)).contains("Bolt"), "no Bolt line");
        SummonStore.Summon g = cast("overgrown_totem", "overgrown_golem", 150);
        Vec3 at = new Vec3(0, 0, 0);
        String spawn = SummonTrace.spawn(g, at);
        inRow("OG1", "`" + spawn.substring(spawn.indexOf("summon="), spawn.indexOf(" item=")) + "`", "`health=300.000/300.000`", "`scale=0.500`");
        String hit = SummonTrace.hit(g, at, A, g.authoredDamage(), g.damage(), "kinetic", 0);
        inRow("OG2", "`" + hit.substring(hit.indexOf("authored="), hit.indexOf(" tick=")) + "`");
        inRow("OG4", hit.substring(hit.indexOf("authored="), hit.indexOf(" crit=")));
        SummonDefinition.Vanguard v = summon("overgrown_golem").vanguard();
        assertEquals("0.330", f(v.knockUp()));
        assertEquals("0.110", f(v.knockBack().orElseThrow()));
        assertEquals(30, v.meleeCadenceTicks());
        inRow("OG2", "`strength=0.330`", "`strength=0.110`", "30 apart");
        SummonDefinition.Vanguard mini = summon("mini_golem").vanguard();
        assertEquals("0.400", f(mini.knockUp()));
        assertTrue(mini.knockBack().isEmpty());
        inRow("OG6", "`strength=0.400`", "down by 45.000");
        inRow("OG1", "down by 30.000", "between the two `MANA`");
        AbilityDefinition cast = weapon("overgrown_totem").trigger("right_click").orElseThrow().ability();
        inRow("OG1", cooldown("overgrown_totem/right_click", cast.cooldownTicks(), CooldownReduction.Kind.WEAPON));
        SummonStore.Summon m = cast("mini_golem_seeds", "mini_golem", 150);
        String bolt = SummonTrace.hit(m, at, A, SummonVanguard.boltAuthored(mini, summon("mini_golem")), SummonVanguard.boltAmount(mini, m), "kinetic", 0);
        String melee = SummonTrace.hit(m, at, A, m.authoredDamage(), m.damage(), "kinetic", 0);
        inRow("OG6", "the bolt's hit on tc `" + bolt.substring(bolt.indexOf("authored="), bolt.indexOf(" tick=")) + "`",
                "the melee `" + melee.substring(melee.indexOf("authored="), melee.indexOf(" tick=")) + "`");
    }

    /** One flight of the goal's own calls, every other tick, a body walking half a block a decision; lines as it writes them. */
    static List<String> fly(String weapon, String id, java.util.function.LongFunction<List<SummonGuard.Candidate>> mobs, long until) {
        SummonDefinition def = summon(id);
        SummonStore.Summon s = cast(weapon, id, 150);
        SummonDefinition.Vanguard v = def.vanguard();
        SummonDefinition view = SummonVanguard.guardView(def);
        Vec3 him = Vec3.ZERO, at = new Vec3(0, 0, -2);
        Optional<SummonGuard.Held> held = Optional.empty();
        SummonVanguard.Stance stance = SummonVanguard.Stance.IDLE;
        Optional<UUID> of = Optional.empty();
        long lastHit = SummonVanguard.NEVER, lastBolt = SummonVanguard.NEVER;
        List<String> out = new ArrayList<>();
        for (long t = 2; t <= until; t += 2) {
            List<SummonGuard.Candidate> near = mobs.apply(t);
            SummonGuard.Decision d = SummonVanguard.decide(v, view, him, at, Optional.empty(), held, stance, of, near, t);
            if (d.change() != SummonGuard.Change.NONE || d.dropped().isPresent()) out.add(line(SummonTrace.target(s, at, d, t)));
            held = d.held();
            Optional<SummonVanguard.Target> target = d.target().map(u -> new SummonVanguard.Target(u,
                    near.stream().filter(c -> c.id().equals(u)).findFirst().orElseThrow().position(), false));
            SummonVanguard.Stance next = SummonVanguard.stance(v, him, target, stance, of);
            if (next != stance) out.add(line(SummonTrace.stance(s, at, stance, next, target.map(SummonVanguard.Target::id), false,
                    target.isEmpty() ? java.util.OptionalDouble.empty() : java.util.OptionalDouble.of(target.get().position().length()), t)));
            stance = next;
            of = d.target();
            if (target.isEmpty()) continue;
            SummonVanguard.Body b = SummonVanguard.body(v, him, at, target, stance);
            Vec3 to = b.move() == SummonVanguard.Move.WALK ? b.point().orElseThrow()
                    : b.move() == SummonVanguard.Move.PATH ? target.get().position() : at;
            Vec3 way = new Vec3(to.x() - at.x(), 0, to.z() - at.z());
            if (way.length() > 0.5) way = way.normalize().scale(0.5);
            at = at.add(way);
            double reach = Math.sqrt(at.distanceSquared(target.get().position()));
            if (SummonVanguard.melee(v, stance, reach, lastHit, t)) {
                lastHit = t;
                out.add("HIT " + (target.get().id().equals(A) ? "<a>" : "<b>"));
            } else if (SummonVanguard.bolt(v, stance, reach, true, lastBolt, t)) {
                lastBolt = t;
                out.add("BOLT");
            }
        }
        return out;
    }

    static SummonGuard.Candidate targeting(UUID id, Vec3 at) {
        return new SummonGuard.Candidate(id, Side.MOB, at, true, OptionalLong.empty(), true);
    }

    @Test
    void og4_itLeavesItsPost_andThrowsNothing_whereTheMiniGolemThrows() throws IOException {
        Vec3 far = new Vec3(18, 0, 0), near = new Vec3(0, 0, 4);
        List<String> og = fly("overgrown_totem", "overgrown_golem", t -> t < 72 ? List.of(targeting(A, far))
                : List.of(targeting(A, far), targeting(B, near)), 72 + 100);
        og.forEach(l -> System.out.println("G8OG4 " + l));
        assertEquals(0, og.stream().filter(l -> l.equals("BOLT") || l.equals("HIT <a>")).count());
        assertTrue(og.stream().filter(l -> l.equals("HIT <b>")).count() >= 2);
        List<String> traced = og.stream().filter(l -> l.startsWith("SUMMON ")).toList();
        assertEquals(4, traced.size(), traced.toString());
        for (String l : traced) {
            String body = l.startsWith("SUMMON target") ? l.substring(l.indexOf("target=")) : l.substring(l.indexOf("stance="));
            inRow("OG4", "`" + body.substring(0, body.indexOf(" tick=")) + "`");
        }
        long bolts = fly("mini_golem_seeds", "mini_golem", t -> List.of(targeting(A, far)), 70).stream().filter("BOLT"::equals).count();
        System.out.println("G8OG6 bolts=" + bolts);
        assertEquals(2, bolts);
        inRow("OG6", "(" + bolts + " by the flight in the numbers test)");
    }

    // ---- A1.4 and A1.7: every line names him as its writer does; every binding figure stands in its own row ----

    @Test
    void a1_eachLineNamesHimAsItsWriterDoes() throws IOException {
        String p = predictions().replaceAll("\\s+", " ");
        assertFalse(p.contains("<him>"), "one token for two things");
        Map<String, String> said = new java.util.TreeMap<>();
        Matcher m = Pattern.compile("`([A-Z]+(?: [a-z][a-z-]*)?)\\s+player=<(name|uuid)>").matcher(p);
        while (m.find()) {
            String before = said.put(m.group(1), m.group(2));
            assertTrue(before == null || before.equals(m.group(2)), m.group(1));
        }
        System.out.println("G8NAMES " + said);
        Map<String, String> want = new java.util.TreeMap<>();
        for (String n : List.of("BOWRELEASE", "COOLDOWN start", "HAZE bonus", "HAZE end", "HAZE start", "HUD hold-end", "QUIVER clamp",
                "QUIVER refill", "RAPIDFIRE end", "RAPIDFIRE start", "SLINGRELEASE", "SOULS")) want.put(n, "name");
        want.put("RELOAD", "uuid");
        assertEquals(want, said, "every quoted line with a player= field, and which token it carries");
        String[][] writers = {
                {"weapon/PlumeDraw.java", "releaseLine(player.getName(), weapon.get().id()"},
                {"RpgPlugin.java", "start.line(who == null ? caster.toString() : who.getName(), key"},
                {"weapon/WeaponFire.java", "Hazes.bonusLine(player.getName()"},
                {"haze/HazeService.java", "Hazes.endLine(player.getName()"},
                {"haze/HazeService.java", "Hazes.startLine(player.getName()"},
                {"hud/StatsBarSystem.java", "ActionBarHolds.endLine(player.getName()"},
                {"weapon/QuiverRefillSystem.java", ".refill(player.getUniqueId(), player.getName()"},
                {"rapidfire/RapidFireService.java", "RapidFire.startLine(player.getName()"},
                {"rapidfire/RapidFireService.java", "RapidFire.endLine(player.getName(), clock.getAsLong(), \"expired\")"},
                {"weapon/SlingshotDraw.java", "releaseLine(player.getName(), weapon.get().id()"},
                {"weapon/SlingshotDraw.java", "\"SLINGSPEND player=\" + player.getName()"},
                {"command/RpgCommand.java", "SoulsCommandLine.show(player.getName()"},
                {"weapon/Quivers.java", "ReloadTime.line(player.getUniqueId()"},
        };
        for (String[] w : writers) {
            assertTrue(Files.readString(Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper").resolve(w[0]),
                    StandardCharsets.UTF_8).contains(w[1]), w[0] + ": " + w[1]);
        }
    }

    /** Every {@code sent=}, {@code base=}, {@code strength=} and {@code rate=} figure of every row's section, against the row's own. */
    @Test
    void a1_everyBindingFigureStandsInItsOwnRow() throws IOException {
        Map<String, Set<String>> sent = new LinkedHashMap<>();
        sent.put("TB2", Set.of(f(sum(20, 150, 0)), f(sum(20 * BowForce.force(17, 18), 150, 0))));
        sent.put("BF3", Set.of(f(sum(38, 100, 0))));
        sent.put("HZ1", Set.of(f(sum(40, 100, 0))));
        sent.put("HZ3", Set.of(f(sum(40, 100, 10)), f(sum(40, 100, 40))));
        sent.put("HZ4", Set.of(f(sum(40, 100, 30))));
        sent.put("RS1", Set.of(f(sum(22, 150, 0))));
        sent.put("RC2", Set.of(f(sum(26, 150, 0))));
        sent.put("RC3", Set.of(f(sum(26, 150, 0))));
        String strike = f(cast("overgrown_totem", "overgrown_golem", 150).damage());
        SummonStore.Summon mini = cast("mini_golem_seeds", "mini_golem", 150);
        sent.put("OG2", Set.of(strike));
        sent.put("OG4", Set.of(strike));
        sent.put("OG6", Set.of(f(mini.damage()), f(SummonVanguard.boltAmount(summon("mini_golem").vanguard(), mini))));
        figures("sent", sent);
        figures("base", Map.of("BF3", Set.of("16"), "GS1", Set.of("600"), "GS3", Set.of("16", "11", "24"), "OG1", Set.of("400"),
                "RC2", Set.of("24")));
        figures("strength", Map.of("OG2", Set.of("0.330", "0.110"), "OG6", Set.of("0.400")));
        figures("rate", Map.of("BQ1", Set.of("2"), "BQ3", Set.of("5", "2"), "BQ4", Set.of("2"), "GS1", Set.of("1.500"),
                "GS2", Set.of("1.500")));
    }

    private static void figures(String field, Map<String, Set<String>> want) throws IOException {
        Map<String, Set<String>> read = new java.util.TreeMap<>();
        for (String row : GateEighthUpdateCommandTest.ROWS) {
            Matcher m = Pattern.compile("(?<![a-z_])" + field + "=([0-9]+(?:\\.[0-9]+)?)").matcher(section(row));
            while (m.find()) read.computeIfAbsent(row, r -> new java.util.TreeSet<>()).add(m.group(1));
        }
        System.out.println("G8FIG " + field + " " + read);
        assertEquals(new java.util.TreeMap<>(want), read, "every " + field + "= figure, in the row it belongs to");
    }

    // ---- SAFETY ----

    /** A lured mob's swing on him, at every score the pad could seed: 5 x 0 = 0. */
    @Test
    void safety_aLuredMobsSwingIsZeroAtEveryScore() throws IOException {
        double worst = 0;
        for (int gs = 1; gs <= 500; gs++) worst = Math.max(worst, MobScaling.attackDamage(0.0, false, true, gs));
        assertEquals("0.000", f(worst));
        assertTrue(MobScaling.attackDamage(3.0, false, true, 100) > 0, "control: a zombie's own 3.0 would not be 0");
        inDoc("5 x 0.0 x score/100 = 0.000 at every score from 1 to 500");
    }

    // ---- R0 ----

    @Test
    void r0_theDevLoadedLines_atThisHead() throws Exception {
        List<String> dev = GateSecondUpdateNumbersTest.devOnLoadedLines();
        assertEquals("Loaded 35 abilities, 85 visuals, 5 statuses, 7 elements, 64 enchants, 24 pools, 9 fragments, 7 aspects,"
                + " 49 weapons, 2 shields, 37 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores,"
                + " 4 vein sizes", dev.getLast());
        assertTrue(dev.contains("Loaded 6 summon(s)"), dev.toString());
        for (String l : dev) inDoc("`" + l + "`");
    }

    @Test
    void r0_theDurabilityRepairAndWorldDropLines() throws Exception {
        List<String> lines = new ArrayList<>();
        new io.github.butterflysmp.rpg.paper.content.DurabilityLoader(GateFourthUpdateNumbersTest.capturing(lines))
                .load(CONTENT.resolve("durability.yml").toFile(), () -> null);
        new io.github.butterflysmp.rpg.paper.content.RepairLoader(GateFourthUpdateNumbersTest.capturing(lines), n -> true)
                .load(CONTENT.resolve("repair.yml").toFile(), () -> null);
        new io.github.butterflysmp.rpg.paper.content.WorldDropLoader(GateFourthUpdateNumbersTest.capturing(lines), id -> true,
                id -> false, m -> true, c -> true).loadAll(CONTENT.resolve("loot").resolve("world").toFile());
        assertEquals(3, lines.size(), lines.toString());
        for (String l : lines) inDoc("`" + l.substring("INFO ".length()) + "`");
    }

    @Test
    void r0_thePackLine() throws Exception {
        String line = io.github.butterflysmp.rpg.paper.mining.PackBytes.line("pack/rpg-pack.zip",
                io.github.butterflysmp.rpg.paper.mining.PackBytes.fromJar());
        assertEquals(GateSecondUpdateNumbersTest.THIS_HEADS_PACK_LINE, line);
        inDoc("`" + line + "`");
    }

    @Test
    void r0_theSelftestCount() throws IOException {
        var l = GateEighthUpdateCommandTest.loaded();
        int scenarios = l.gates().values().stream().mapToInt(List::size).sum() - l.gates().size();
        // RESTATED 2026-12-24 (gate/eighth-update-r): the LIVE count moved to 1037 across 105 with BF3's re-run gate. This gate's
        // document keeps its own count, as it was read; the document is unchanged.
        assertEquals(1002 + 34 + 1, scenarios);
        assertEquals(105, l.gates().size());
        inDoc("1036 scenarios across 104 gates");
    }

    // ---- Ben's time ----

    @Test
    void bensTime_theWaitsClock() throws IOException {
        long total = 0;
        Map<String, Long> fam = new LinkedHashMap<>();
        for (Scenario s : GateEighthUpdateCommandTest.loaded().gates().get(GateEighthUpdateCommandTest.GATE)) {
            List<String> st = s.steps().stream().map(x -> x.verb() + " " + x.arg()).toList();
            long[] c = GateSolarDivergenceNumbersTest.clock(st);
            long t = c.length == 0 ? 0 : c[c.length - 1];
            fam.merge(s.row().equals("setup") ? "setup" : s.row().replaceAll("\\d+$", ""), t, Long::sum);
            total += t;
        }
        System.out.println("G8CLOCK total=" + total + " " + fam);
        assertEquals(TOTAL_WAITS, total, "the sum of waits, recounted from the file");
        inDoc("The waits sum to " + total + " ticks");
        for (var e : fam.entrySet()) inDoc("| " + e.getKey() + " | " + e.getValue() + " |");
    }

    /** A1.3: the waits, every kill's settle at its cap, and the three per-row waits; and the same from TB1's time step on. */
    @Test
    void a1_theRunsUpperBound_andTheNight() throws IOException {
        List<Scenario> gate = GateEighthUpdateCommandTest.loaded().gates().get(GateEighthUpdateCommandTest.GATE);
        long start = SelfTestStaging.LEFTOVER_WAIT_TICKS, end = SelfTestStaging.ROW_END_TICKS + SelfTestStaging.ROW_END_REDRAIN_TICKS;
        long waits = 0, kills = 0, after = 0, killsAfter = 0, starts = 0;
        boolean asked = false;
        List<String> inside = new ArrayList<>();
        for (Scenario s : gate) {
            if (asked) {
                after += start;
                starts++;
            }
            for (int i = 0; i < s.steps().size(); i++) {
                Scenario.Step st = s.steps().get(i);
                long t = st.verb() == Scenario.Verb.WAIT ? Long.parseLong(st.arg().trim()) : 0;
                if (SelfTestStaging.isKill(st)) {
                    kills++;
                    if (asked) killsAfter++;
                    t = SelfTestStaging.SETTLE_CAP_TICKS;
                    if (!s.row().equals("setup") && s.steps().subList(i, s.steps().size()).stream().anyMatch(x -> !SelfTestStaging.isKill(x))) {
                        inside.add(s.row());
                    }
                } else waits += t;
                if (asked) after += t;
                if (st.verb() == Scenario.Verb.ASK) {
                    asked = true;
                    assertEquals("time set 18000", s.steps().get(i + 1).arg(), "the night starts again right after the answer");
                }
            }
            if (asked) after += end;
        }
        long bound = waits + kills * SelfTestStaging.SETTLE_CAP_TICKS + gate.size() * (start + end);
        long over = 18000 + after, margin = 23000 - over;
        System.out.println("G8BOUND waits=" + waits + " kills=" + kills + " scenarios=" + gate.size() + " bound=" + bound
                + " after=" + after + " killsAfter=" + killsAfter + " starts=" + starts + " over=" + over + " margin=" + margin);
        assertEquals(TOTAL_WAITS, waits);
        assertTrue(margin > 0, "the run ends inside the night");
        assertEquals(List.of("RC3"), inside, "the only kill whose settle falls inside a row");
        inDoc("THE RUN'S UPPER BOUND, " + bound + " ticks (" + String.format(Locale.ROOT, "%.2f", bound / 20.0) + " s)",
                "plus " + kills + " `kill` steps at the settle's cap of " + SelfTestStaging.SETTLE_CAP_TICKS + " ticks ("
                        + kills * SelfTestStaging.SETTLE_CAP_TICKS + ")",
                "plus " + gate.size() + " scenarios at " + (start + end) + " ticks each for the row-start and row-end waits ("
                        + gate.size() * (start + end) + ")",
                "from that step to its end is " + after + " ticks", "it ends by " + over + ", before 23000",
                "a margin of " + margin + " ticks", margin / starts + " ticks for each of the " + starts + " row starts",
                "`SETTLE_CAP_TICKS` (" + SelfTestStaging.SETTLE_CAP_TICKS + ")", "`LEFTOVER_WAIT_TICKS` (" + start + ")",
                "`ROW_END_TICKS` (" + SelfTestStaging.ROW_END_TICKS + ")", "`ROW_END_REDRAIN_TICKS` (" + SelfTestStaging.ROW_END_REDRAIN_TICKS + ")");
    }
}
