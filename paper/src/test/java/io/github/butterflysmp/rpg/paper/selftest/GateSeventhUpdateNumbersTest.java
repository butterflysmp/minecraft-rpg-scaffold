package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.Decoys;
import io.github.butterflysmp.rpg.core.ability.effect.RecordedDamages;
import io.github.butterflysmp.rpg.core.combat.BurnPool;
import io.github.butterflysmp.rpg.core.combat.CooldownReduction;
import io.github.butterflysmp.rpg.core.combat.DamageScale;
import io.github.butterflysmp.rpg.core.combat.OrbitRing;
import io.github.butterflysmp.rpg.core.combat.PolygonSpread;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonHive;
import io.github.butterflysmp.rpg.core.summon.SummonRemoval;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.paper.content.AbilityLoader;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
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
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-seventh-update (the seat's brief "G7", 2026-12-22): every number the gate's predictions quote is EXECUTED here, on the
 * shipped content and the shipped core at this head, fed the rows' staged inputs, and each is then found in the gate document
 * above {@code ## THE BOOT'S READINGS} in the words the row predicts.
 */
class GateSeventhUpdateNumbersTest {

    /** The scenario's waits, recounted from the file (the ask's own window is not a wait step). */
    static final long TOTAL_WAITS = 6945;

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final UUID HIM = new UUID(7, 1);
    private static final UUID BODY = new UUID(7, 2);
    private static final UUID ZF = new UUID(7, 3);
    private static final UUID ZN = new UUID(7, 4);

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateSeventhUpdateNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    static String predictions() throws IOException {
        String md = GateSeventhUpdateCommandTest.doc();
        int cut = md.indexOf("## THE BOOT'S READINGS");
        assertTrue(cut > 0, "the readings heading");
        return md.substring(0, cut);
    }

    static void inDoc(String... phrases) throws IOException {
        String p = predictions().replaceAll("\\s+", " ");
        for (String s : phrases) assertTrue(p.contains(s.replaceAll("\\s+", " ")), "the gate predicts: " + s);
    }

    static String file(String path) throws IOException {
        return Files.readString(CONTENT.resolve(path), StandardCharsets.UTF_8).replace("\r", "");
    }

    static double authored(String path, String key) throws IOException {
        Matcher m = Pattern.compile("(?m)^\\s*" + Pattern.quote(key) + ":\\s*([0-9.]+)").matcher(file(path));
        assertTrue(m.find(), path + ": " + key);
        return Double.parseDouble(m.group(1));
    }

    static List<Double> authoredList(String path, String key) throws IOException {
        Matcher m = Pattern.compile("(?m)^\\s*" + Pattern.quote(key) + ":\\s*\\[([^\\]]+)\\]").matcher(file(path));
        assertTrue(m.find(), path + ": " + key);
        List<Double> out = new ArrayList<>();
        for (String s : m.group(1).split(",")) out.add(Double.parseDouble(s.trim()));
        return out;
    }

    static io.github.butterflysmp.rpg.core.summon.SummonRegistry summons() {
        return new SummonLoader(quiet(), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(CONTENT.resolve("summons").toFile());
    }

    /** AtCast with only the named percents (the record's order: empower, thickSkin, bond, mark, battery, fireball, train,
     *  manaBurn, swarm, territorial). */
    static SummonEnchants.AtCast at(double empower, double mark, double swarm, double territorial) {
        return new SummonEnchants.AtCast(empower, 0, 0, mark, 0, 0, 0, 0, swarm, territorial);
    }

    // ---- BH: the Beehive (#680 to #683) ----

    @Test
    void bh_theHiveAndItsBees_at150() throws IOException {
        SummonDefinition hive = summons().find("beehive_hive").orElseThrow();
        SummonStore.Summon h = SummonStore.Summon.cast(HIM, "beehive", BODY, hive, 150, "nature");
        assertEquals("375.000", f(h.health()));
        assertEquals("0.000", f(h.damage()));
        SummonDefinition bee = hive.hive().bees().orElseThrow().bee();
        SummonStore.Summon b = SummonStore.Summon.cast(HIM, "beehive", BODY, bee, 150, "nature");
        assertEquals("90.000", f(b.health()));
        assertEquals("12.000", f(b.damage()));
        assertEquals(250.0, authored("summons/beehive_hive.yml", "health"), 0.0);
        inDoc("summon=beehive_hive score=150 health=375.000 damage=0.000",
                "summon=beehive_hive_bee score=150 health=90.000 damage=12.000",
                "health=375.000/375.000", "health=90.000/90.000",
                "authored=8.000 score=150 sent=12.000 crit=none class=0 level=0 element=nature");
        assertEquals(600.0, authored("weapons/beehive.yml", "cooldown_ticks"), 0.0);
        assertEquals(50.0, authored("weapons/beehive.yml", "amount"), 0.0);
        String cd = CooldownReduction.start(600, 0, CooldownReduction.Kind.WEAPON).line("<him>", "beehive/right_click", 0);
        assertTrue(cd.endsWith(" tick=0"), cd);
        inDoc("`" + cd.substring(0, cd.length() - " tick=0".length()));
        inDoc("down by 50.000");
    }

    @Test
    void bh_theClock_theLife_theBees_theRelease() throws IOException {
        SummonDefinition.Hive hive = summons().find("beehive_hive").orElseThrow().hive();
        assertEquals(List.of(6.0, 12.0, 18.0), authoredList("enchants/swarm.yml", "value_by_level"));
        assertEquals(List.of(4.0, 5.0, 6.0), authoredList("enchants/territorial.yml", "value_by_level"));
        int plain = SummonHive.lifeTicks(hive, SummonEnchants.AtCast.NONE);
        int swarm3 = SummonHive.lifeTicks(hive, at(0, 0, 18, 0));
        int terr3 = SummonHive.lifeTicks(hive, at(0, 0, 0, 6));
        assertEquals(600, plain);
        assertEquals(960, swarm3);
        assertEquals(600, terr3, "Territorial does not lengthen the life: Swarm is not read");
        int every = hive.bees().orElseThrow().everyTicks();
        assertEquals(120, every);
        assertEquals(5, SummonHive.beesInAll(every, plain));
        assertEquals(8, SummonHive.beesInAll(every, swarm3));
        assertEquals(600, hive.bees().orElseThrow().lingerTicks());
        var t3 = at(0, 0, 0, 6);
        assertEquals(6, SummonHive.releases(SummonRemoval.EXPIRED, t3));
        assertEquals(6, SummonHive.releases(SummonRemoval.DEATH, t3));
        assertEquals(0, SummonHive.releases(SummonRemoval.REPLACE, t3));
        assertEquals(0, SummonHive.releases(SummonRemoval.CLEAR, t3));
        assertEquals(SummonHive.BeeFate.LINGER, SummonHive.fate(SummonRemoval.EXPIRED));
        assertEquals(SummonHive.BeeFate.LINGER, SummonHive.fate(SummonRemoval.DEATH));
        assertEquals(SummonHive.BeeFate.LINGER, SummonHive.fate(SummonRemoval.REPLACE));
        assertEquals(SummonHive.BeeFate.LEAVE, SummonHive.fate(SummonRemoval.CLEAR));
        assertEquals(SummonRemoval.REPLACE, SummonHive.endCause(SummonRemoval.REPLACE, 426, plain));
        assertEquals(SummonRemoval.EXPIRED, SummonHive.endCause(SummonRemoval.REPLACE, 600, plain));
        inDoc("life 600 gives 5 bees (due at 0, 120, 240, 360, 480)", "Swarm III's life 960 gives 8 bees",
                "Territorial III releases 6", "5 + 6 = 11 bee removals", "a replace at elapsed 426 stays `cause=replace`");
    }

    /**
     * G7 amendment 1, A1: a bee is FALL-immune (the 26.3 jar's {@code fall_damage_immune} tag lists {@code minecraft:bee};
     * {@code Entity.isInvulnerableToBase} tests IS_FALL against it), so BH7's bee is killed by STARVE, which the jar's
     * {@code CraftEventFactory} maps to STARVATION. Both commands are executed through the rule the listener asks
     * ({@code SummonWorldDamage.decide}, the five-argument form, a tracked body that can be hurt, no mob behind it, not
     * ridden) and the one price ({@code RerouteDamagePrice.of}, the summon world hit's puppeted basis).
     */
    @Test
    void bh_theWoundsByCommand_andChronos() throws IOException {
        var starve = org.bukkit.event.entity.EntityDamageEvent.DamageCause.STARVATION;
        var fall = org.bukkit.event.entity.EntityDamageEvent.DamageCause.FALL;
        assertEquals(io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.Outcome.WORLD_HIT,
                io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.decide(starve, false, false, true, true));
        assertEquals(io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.Outcome.WORLD_HIT,
                io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.decide(fall, false, false, true, true));
        assertTrue(io.github.butterflysmp.rpg.paper.summon.SummonWorldDamage.isWorldHit(starve, true));
        assertEquals("750.000", f(io.github.butterflysmp.rpg.core.combat.RerouteDamagePrice.of(40.0, Optional.empty(),
                false, 375.0, 375.0, true)));
        assertEquals("180.000", f(io.github.butterflysmp.rpg.core.combat.RerouteDamagePrice.of(40.0, Optional.empty(),
                false, 90.0, 90.0, true)));
        assertEquals("750.000", f(DamageScale.toCustom(40.0, 375.0, Double.NaN, true)));
        assertEquals("180.000", f(DamageScale.toCustom(40.0, 90.0, Double.NaN, true)));
        inDoc("40 / 20 x 375 = 750.000", "40 / 20 x 90 = 180.000", "`minecraft:starve`, which the jar maps to STARVATION");
        assertEquals(List.of(10.0, 20.0, 30.0), authoredList("enchants/chronos.yml", "value_by_level"));
        String cd = CooldownReduction.start(600, 30, CooldownReduction.Kind.WEAPON).line("<him>", "beehive/right_click", 0);
        inDoc("`" + cd.substring(0, cd.length() - " tick=0".length()));
        assertEquals(420, CooldownReduction.start(600, 30, CooldownReduction.Kind.WEAPON).ticks());
    }

    // ---- LV, TB: Levitate (#667), Time Bomb (#670) ----

    @Test
    void lv_levitatesFile_andItsLines() throws IOException {
        assertEquals(400.0, authored("abilities/levitate.yml", "cooldown_ticks"), 0.0);
        assertEquals(50.0, authored("abilities/levitate.yml", "amount"), 0.0);
        assertEquals(160.0, authored("abilities/levitate.yml", "duration_ticks"), 0.0);
        assertEquals(1.4, authored("abilities/levitate.yml", "speed_bonus"), 0.0);
        assertEquals(2.0, authored("abilities/levitate.yml", "jump_boost_level"), 0.0);
        assertEquals(1, Decoys.jumpAmplifier(2));
        assertEquals("2.400", f(1.0 + 1.4));
        assertEquals(24.0, authored("abilities/levitate.yml", "lure_radius"), 0.0);
        inDoc("`COOLDOWN start player=<him> key=levitate base=400 reduction=0 ticks=400 kind=active",
                "the speed's value is 2.400 x its value before", "`amplifier: 1b`");
        inDoc("`" + Decoys.endLine("<him>", Decoys.EndReason.EXPIRED, 0, 0.0) + "`",
                "`" + Decoys.endLine("<him>", Decoys.EndReason.BROKEN, 0, 0.0) + "`");
    }

    @Test
    void tb_theFloor_theCount_theBurn() throws IOException {
        double floor = GearScore.scaledDamage(100, GearScore.clamp(0));
        assertEquals("100.000", f(floor));
        assertEquals("100.000", f(RecordedDamages.dealt(100, 0, 0.0)));
        double h2 = MobScaling.attackDamage(30.0, false, true, MobScaling.GS_BASELINE);
        assertEquals("150.000", f(h2));
        assertEquals("150.000", f(RecordedDamages.dealt(100, 0, h2)));
        inDoc("`" + Decoys.timeBombLine("<him>", 0.0, 100.0, 100.0, 2) + "`",
                "`" + Decoys.timeBombLine("<him>", 150.0, 100.0, 150.0, 1) + "`",
                "`" + Decoys.timeBombLine("<him>", 0.0, 100.0, 100.0, 1) + "`",
                "`" + Decoys.endLine("<him>", Decoys.EndReason.EXPIRED, 1, 150.0) + "`",
                "5 x 30 x 100/100 = 150.000");
        assertEquals("30.000", f(BurnPool.added(0.30, 0, 100.0)));
        assertEquals("45.000", f(BurnPool.added(0.30, 0, 150.0)));
        inDoc("dealt=100.000 share=0.300 added=30.000", "dealt=150.000 share=0.300 added=45.000");
        assertEquals(3.0, authored("aspects/time_bomb.yml", "radius"), 0.0);
    }

    // ---- SL, MK, AB, FB, MB, BT: the Summoner weapons ----

    @Test
    void sl_theSummonsAt150() throws IOException {
        var s = summons();
        SummonStore.Summon blaze = SummonStore.Summon.cast(HIM, "blaze_lantern", BODY, s.find("blaze_lantern_blaze").orElseThrow(), 150, "fire");
        SummonStore.Summon wolf = SummonStore.Summon.cast(HIM, "bone_whistle", BODY, s.find("bone_whistle_wolf").orElseThrow(), 150, "kinetic");
        SummonStore.Summon golem = SummonStore.Summon.cast(HIM, "mini_golem_seeds", BODY, s.find("mini_golem").orElseThrow(), 150, "kinetic");
        assertEquals("240.000", f(blaze.health()));
        assertEquals("45.000", f(blaze.damage()));
        assertEquals("240.000", f(wolf.health()));
        assertEquals("34.500", f(wolf.damage()));
        assertEquals("480.000", f(golem.health()));
        assertEquals("75.000", f(golem.damage()));
        inDoc("summon=blaze_lantern_blaze score=150 health=240.000 damage=45.000",
                "summon=bone_whistle_wolf score=150 health=240.000 damage=34.500",
                "summon=mini_golem score=150 health=480.000 damage=75.000",
                "\"Summon Health: 240\"", "\"Summon Damage: 45 x 3\"", "\"Summon Damage: 34.5\"", "\"Summon Health: 480\"",
                "\"Summon Damage: 75\"", "\"Bolt Damage: 37.5\"");
        assertEquals("37.500", f(golem.damage() * 0.5));
        assertEquals("120.000", f(GearScore.scaledDamage(80, 150)));
        assertEquals("82.500", f(GearScore.scaledDamage(55, 150)));
        inDoc("\"Summoner Damage: 120\"", "\"Summoner Damage: 82.5\"");
        assertEquals(List.of(40.0, 60.0, 80.0), authoredList("enchants/fireball.yml", "value_by_level"));
        assertEquals(List.of(25.0, 40.0, 55.0), authoredList("enchants/blaze_train.yml", "value_by_level"));
    }

    @Test
    void mk_markAndEmpowerAdd() throws IOException {
        assertEquals(List.of(10.0, 20.0, 30.0), authoredList("enchants/mark.yml", "value_by_level"));
        assertEquals(List.of(5.0, 10.0, 15.0), authoredList("enchants/empower.yml", "value_by_level"));
        double stored = SummonEnchants.damage(GearScore.scaledDamage(30, 150), 15);
        assertEquals("51.750", f(stored));
        var e = at(15, 30, 0, 0);
        assertEquals("65.250", f(SummonEnchants.marked(stored, e, Optional.of(ZF), ZF).sent()));
        assertEquals("51.750", f(SummonEnchants.marked(stored, e, Optional.of(ZF), ZN).sent()));
        assertEquals("67.275", f(stored * 1.30), "multiplying instead would read this");
        inDoc("summon=blaze_lantern_blaze score=150 health=240.000 damage=51.750",
                "percent=30 empower=15 before=51.750 sent=65.250", "30 x 150/100 x (1 + (15 + 30)/100) = 65.250",
                "67.275");
    }

    @Test
    void ab_theBatteryStep() throws IOException {
        assertEquals(List.of(2.0, 4.0, 6.0), authoredList("enchants/arcane_battery.yml", "value_by_level"));
        assertEquals("9.000", f(SummonEnchants.battery(1.0, 6.0, 150)));
        assertEquals("9.000", f(GearScore.scaledDamage(6, 150)));
        assertEquals(20, SummonEnchants.BATTERY_STEP_TICKS);
        // A2: the wound is 10 / 20 x 240 = 120, so the wolf reads 120 of 240 before the refill. The refill-to-last-probe
        // window is 120 ticks, which holds at most 120 / 20 + 1 = 7 steps; with a margin of one step, 8 x 9 = 72 < 120,
        // so no step inside the window is capped by missing health (SummonBatteries.step sends min(heal, max - before)).
        double wound = io.github.butterflysmp.rpg.core.combat.RerouteDamagePrice.of(10.0, Optional.empty(), false, 240.0,
                240.0, true);
        assertEquals("120.000", f(wound));
        double perStep = SummonEnchants.battery(1.0, 6.0, 150);
        int window = 120;
        int steps = window / SummonEnchants.BATTERY_STEP_TICKS + 1;
        assertEquals(7, steps);
        assertTrue((steps + 1) * perStep < wound, "no capped step inside the window, with one step's margin");
        assertEquals("183.000", f(240.0 - wound + steps * perStep), "the most the wolf can read at the last probe");
        // What a capped step prints, and a full wolf: heal = min(9, max - before); 0 writes no line (READ).
        assertEquals("5.000", f(Math.min(perStep, 240.0 - 235.0)));
        assertTrue(!(Math.min(perStep, 240.0 - 240.0) > 0.0), "at full health: no line");
        inDoc("discarded=1.000 per_mana=9.000 heal=9.000", "10 / 20 x 240 = 120.000", "health=120.000/240.000",
                "(7 + 1) x 9.000 = 72.000 is below 120.000", "`heal=5.000` (min(9.000, 240 - 235))");
    }

    @Test
    void fb_mb_bt_theRiddenFigures() throws IOException {
        assertEquals("36.000", f(BurnPool.added(0.30, 0, 120.0)));
        inDoc("victims=1 amount=120.000", "authored=80.000 score=150 sent=120.000", "dealt=120.000 share=0.300 added=36.000");
        assertEquals(100.0, authored("summons/blaze_lantern_blaze.yml", "cooldown_ticks"), 0.0);
        inDoc("fireball-refused", "remaining=79");
        assertEquals(List.of(10.0, 20.0, 30.0), authoredList("enchants/mana_burn.yml", "percent_by_level"));
        double share = 0.30 * (1 + 30 / 100.0);
        assertEquals("0.390", f(share));
        assertEquals("17.550", f(BurnPool.added(0.30, 30, 45.0)));
        inDoc("dealt=45.000 share=0.390 added=17.550");
        inDoc("charge=40 dash=80", "remaining=300 phase=charge", "remaining=190 phase=idle",
                "authored=55.000 score=150 sent=82.500", "before=82.500 sent=82.500", "cause=complete struck=1");
    }

    // ---- FG, IN, RG: the Mage's pieces and the Blast Fungus ----

    /**
     * A3: EVERY TERM OF THE SUM, at each row's staging (his level 1, no gear: armour and accessories cleared, the crit
     * charm). The Damage arm's sum ({@code EffectApplier}, {@code case EffectSpec.Damage}): hitBase = scaled(amount, score)
     * x DamageEnchants.multiplier(enchant percent) + classDamageBonus; dealt = hitBase x chargeScale x critMultiplier; x the
     * Wildfire chain factor (1.0 with no chain). His level adds no damage term (LevelBonus since 2026-12-12: max health,
     * regen, defence, crit chance), and at level 1 its crit chance is 0.
     */
    static double sum(double amount, int score) {
        double crit = io.github.butterflysmp.rpg.core.combat.Crit.multiplier(
                io.github.butterflysmp.rpg.core.progression.LevelBonus.at(1).critChance() - 1.0, 0.5, 0.0);
        assertEquals(1.0, crit, 0.0, "the crit charm: chance at most 0, so even a roll of 0 does not crit");
        assertEquals(0.0, io.github.butterflysmp.rpg.core.progression.LevelBonus.at(1).critChance(), 0.0);
        assertEquals(1.0, io.github.butterflysmp.rpg.core.enchant.DamageEnchants.multiplier(0.0), 0.0);
        return io.github.butterflysmp.rpg.core.combat.HitDamage.dealt(io.github.butterflysmp.rpg.core.combat.HitDamage
                .hitBase(GearScore.scaledDamage(amount, score), 0.0, 0.0), 1.0, crit);
    }

    @Test
    void fg_theCrystalAndTheFragment() throws IOException {
        assertEquals(List.of(4.0, 8.0, 12.0), authoredList("enchants/fragmentation.yml", "damage_by_level"));
        assertEquals("12.000", f(GearScore.scaledDamage(12, 100)));
        assertEquals("16.000", f(GearScore.scaledDamage(16, 100)));
        assertEquals("12.000", f(sum(12, 100)));
        assertEquals("16.000", f(sum(16, 100)));
        assertEquals("80.000", f(sum(80, 100)));
        assertEquals("50.000", f(sum(50, 100)));
        inDoc("score 100 (x 1.000), enchant percent 0 (x 1.000), class bonus +0, level bonus none (no damage term), charge"
                + " x 1.0, crit x 1.0 (the charm)");
        inDoc("`source=fragmentation/fragment`");
        inDoc("element=kinetic sent=16.000 crit=false triggerScore=100", "element=kinetic sent=12.000 crit=false triggerScore=100",
                "enchant=fragmentation level=3 struck=1");
    }

    @Test
    void in_theRingCloses_andTheCounts() throws IOException {
        var reg = new AbilityLoader(quiet()).loadAll(CONTENT.resolve("abilities").toFile());
        CastSpec.Orbit o = (CastSpec.Orbit) reg.find("inferno").orElseThrow().cast();
        List<Integer> ticks = OrbitRing.damageTicks(o);
        assertEquals(List.of(20, 40, 60, 80, 100, 120, 140, 160, 180, 200), ticks);
        List<String> radii = new ArrayList<>();
        Map<Double, Integer> hits = new LinkedHashMap<>();
        for (double d : new double[] {1.5, 4.2, 7.0}) hits.put(d, 0);
        for (int t : ticks) {
            double r = OrbitRing.radiusAt(t, o);
            radii.add(String.format(Locale.ROOT, "%.1f", r));
            for (double d : hits.keySet()) if (OrbitRing.inside(d, r)) hits.merge(d, 1, Integer::sum);
        }
        assertEquals(List.of("5.6", "5.2", "4.8", "4.4", "4.0", "3.6", "3.2", "2.8", "2.4", "2.0"), radii);
        assertEquals(10, hits.get(1.5));
        assertEquals(4, hits.get(4.2));
        assertEquals(0, hits.get(7.0));
        inDoc("5.6, 5.2, 4.8, 4.4, 4.0, 3.6, 3.2, 2.8, 2.4, 2.0", "ia (1.5) 10 hits, ib (4.2) 4 hits (t = 20 to 80), ic (7.0) 0",
                "`INFERNO cast player=<him> bodies=8 radius=6.000", "t=200 cause=duration");
        assertEquals(80.0, authored("abilities/inferno.yml", "amount"), 0.0);
        assertEquals(6000.0, authored("abilities/inferno.yml", "cooldown_ticks"), 0.0);
        assertEquals("24.000", f(BurnPool.added(0.30, 0, 80.0)));
        inDoc("sent=80.000", "dealt=80.000 share=0.300 added=24.000",
                "`COOLDOWN start player=<him> key=inferno base=6000 reduction=0 ticks=6000 kind=ultimate");
    }

    /**
     * A9: the throw's inputs come from the SHIPPED content through the shipped loaders (the Blast Fungus's right click: its
     * speed, gravity, spread count and radius; Rapid Growth III's added spores), so 6.650 moves if the content moves. The eye
     * height is vanilla's: the cast's aim is {@code getEyeLocation()} ({@code PaperCombatWorld}, READ), and a standing
     * player's eye is {@code Avatar.DEFAULT_EYE_HEIGHT = 1.62f} (javap, the 26.3 jar), a FLOAT, so its double is used.
     * feetY is his feet, which on the pad is the floor's top (the stand's {@code feetY}, {@code SelfTestPad}).
     */
    @Test
    void rg_theHexagon() throws IOException {
        Logger log = quiet();
        var weapons = new io.github.butterflysmp.rpg.paper.content.WeaponLoader(log).loadAll(CONTENT.resolve("weapons").toFile());
        var elements = new io.github.butterflysmp.rpg.paper.content.ElementLoader(log).loadAll(CONTENT.resolve("elements").toFile());
        var enchants = io.github.butterflysmp.rpg.paper.content.EnchantLoader.withWeapons(log,
                id -> elements.find(id).isPresent(), weapons::find, false).loadAll(CONTENT.resolve("enchants").toFile());
        CastSpec.Projectile p = (CastSpec.Projectile) weapons.find("blast_fungus").orElseThrow().trigger("right_click")
                .orElseThrow().ability().cast();
        var tune = (io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.CastTune) enchants.find("rapid_growth")
                .orElseThrow().behaviour();
        int count = p.spread().count() + (int) tune.valueAt(3);
        assertEquals(6, count);
        double eye = (double) 1.62f;
        PolygonSpread.Throw t = PolygonSpread.plan(new Vec3(0, eye, 0), 0.0, new Vec3(1, 0, 0), new Vec3(0, 0, 1), p.speed(),
                p.gravity(), count, p.spread().radius());
        assertEquals("6.650", f(t.centre().x()));
        assertEquals("9.500", f(t.ticks()));
        assertEquals(6, t.corners().size());
        for (Vec3 c : t.corners()) {
            assertEquals("2.500", f(Math.hypot(c.x() - t.centre().x(), c.z() - t.centre().z())));
        }
        assertEquals("9.150", f(t.corners().stream().mapToDouble(Vec3::x).max().orElseThrow()));
        inDoc("6.650 east of the throw's `at=` x", "2.500 from their mean", "within 0.002", "sent=50.000");
        assertEquals(List.of(1.0, 2.0, 3.0), authoredList("enchants/rapid_growth.yml", "value_by_level"));
    }

    // ---- R0 ----

    @Test
    void r0_theDevLoadedLines_atThisHead() throws Exception {
        List<String> dev = GateSecondUpdateNumbersTest.devOnLoadedLines();
        dev.forEach(l -> System.out.println("G7DEV " + l));
        // RESTATED 2026-12-23 (u8/c-haze: + haze): this head's line is 64 enchants, asserted FIRST and whole. The gate's document
        // is frozen at its own head's 63, so the live line is then read back at 63 for the document.
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): + its three visuals: 80 -> 83, read back at the frozen gate's 80 below
        // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals
        String live = "Loaded 35 abilities, 85 visuals, 5 statuses, 7 elements, 64 enchants, 24 pools, 9 fragments, 7 aspects,"
                // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 -> 46 weapons, read back at the frozen gate's 45 below
                // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 -> 47 weapons, read back at the frozen gate's 45 below
                // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 -> 48 weapons, read back at the frozen gate's 45 below
                // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 -> 49 weapons, read back at the frozen gate's 45 below
                + " 49 weapons, 2 shields, 37 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores,"
                + " 4 vein sizes";
        assertEquals(live, dev.getLast());
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_golem): this head loads 6 summons, asserted live, then read back
        // at the frozen gate's 5.
        assertTrue(dev.contains("Loaded 6 summon(s)"), "the live summons line: " + dev);
        // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals
        for (String l : dev) inDoc("`" + (l.equals("Loaded 6 summon(s)") ? "Loaded 5 summon(s)" : l.equals(live) ? l.replace("Loaded 35 abilities, ", "Loaded 34 abilities, ").replace(" 64 enchants, ", " 63 enchants, ").replace(" 85 visuals, ", " 80 visuals, ").replace(" 49 weapons, ", " 45 weapons, ") : l) + "`");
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
        lines.forEach(l -> System.out.println("G7LOAD " + l));
        assertEquals(3, lines.size(), lines.toString());
        // RESTATED 2026-12-23 (u8/a-eye-drop-off; Ben: "Set the Eye of Enderman drop chance to 0%"): the Enderman rule is
        // REMOVED, so this head's world drops line is 17 for 17 without mob_death:enderman, asserted FIRST and whole. The
        // gate's document is frozen at its own head's 18, so the live line is then read back at 18 (the Enderman put back)
        // for the document, as GateFourthUpdateNumbersTest.beforeTheEye does for the older gates.
        String live = "INFO Loaded world drops 'drops': 17 rules for 17 sources [barter, chest:bastion_bridge,"
                + " chest:bastion_hoglin_stable, chest:bastion_other, chest:bastion_treasure, chest:buried_treasure,"
                + " chest:desert_pyramid, chest:end_city_treasure, chest:shipwreck_map, chest:shipwreck_supply,"
                + " chest:shipwreck_treasure, chest:simple_dungeon, chest:stronghold_library, mob_death:bee, mob_death:blaze,"
                + " mob_death:piglin_brute, mob_death:skeleton]";
        assertEquals(live, lines.getLast());
        for (String l : lines) {
            // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals
            String atGate = l.equals(live) ? l.replace("Loaded 35 abilities, ", "Loaded 34 abilities, ").replace("17 rules for 17 sources", "18 rules for 18 sources")
                    .replace(" mob_death:blaze,", " mob_death:blaze, mob_death:enderman,") : l;
            inDoc("`" + atGate.substring("INFO ".length()) + "`");
        }
    }

    @Test
    void r0_thePackLine() throws Exception {
        var built = io.github.butterflysmp.rpg.paper.mining.PackBytes.fromJar();
        String line = io.github.butterflysmp.rpg.paper.mining.PackBytes.line("pack/rpg-pack.zip", built);
        // RESTATED 2026-12-24 (u8/i-tattered-bow): the pack gained the Tattered Bow's item definition, so this head's line moved.
        // The gate's own line, which it keeps, is the one before; the gate file is unchanged.
        assertEquals(GateSecondUpdateNumbersTest.THIS_HEADS_PACK_LINE, line);
        inDoc("`PACK file=pack/rpg-pack.zip sha1=66ad5c7350423898a116248d98333e78a4ff758a bytes=32864`");
    }

    @Test
    void r0_theSelftestCount() throws IOException {
        var l = GateSeventhUpdateCommandTest.loaded();
        int scenarios = l.gates().values().stream().mapToInt(List::size).sum() - l.gates().size();
        // RESTATED 2026-12-24 (gate/eighth-update): the LIVE count moved to 1036 across 104 with update 8's gate. This gate's
        // document keeps its own count, as it was read; the document is unchanged.
        // RESTATED 2026-12-24 (gate/eighth-update-r): the LIVE count moved to 1037 across 105 with BF3's re-run gate. This gate's
        // document keeps its own count, as it was read; the document is unchanged.
        assertEquals(1037, scenarios);
        assertEquals(105, l.gates().size());
        inDoc("1002 scenarios across 103 gates");
    }

    // ---- Ben's time ----

    @Test
    void bensTime_theWaitsClock() throws IOException {
        long total = 0;
        Map<String, Long> fam = new LinkedHashMap<>();
        for (Scenario s : GateSeventhUpdateCommandTest.loaded().gates().get(GateSeventhUpdateCommandTest.GATE)) {
            List<String> st = s.steps().stream().map(x -> x.verb() + " " + x.arg()).toList();
            long[] c = GateSolarDivergenceNumbersTest.clock(st);
            long t = c.length == 0 ? 0 : c[c.length - 1];
            String family = s.row().equals("setup") ? "setup" : s.row().replaceAll("\\d+$", "");
            fam.merge(family, t, Long::sum);
            total += t;
        }
        System.out.println("G7CLOCK total=" + total + " " + fam);
        assertEquals(TOTAL_WAITS, total, "the sum of waits, recounted from the file");
        inDoc("The waits sum to " + total + " ticks");
        for (var e : fam.entrySet()) inDoc("| " + e.getKey() + " | " + e.getValue() + " |");
    }
}
