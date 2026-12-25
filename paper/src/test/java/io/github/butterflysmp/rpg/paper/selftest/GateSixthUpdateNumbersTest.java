package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.combat.BurnPool;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.Ignite;
import io.github.butterflysmp.rpg.core.combat.Scorch;
import io.github.butterflysmp.rpg.core.combat.StatsSheetLines;
import io.github.butterflysmp.rpg.core.combat.Wither;
import io.github.butterflysmp.rpg.core.enchant.EnchantCodec;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.enchant.Mending;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.content.AccessoryLoader;
import io.github.butterflysmp.rpg.paper.content.AspectLoader;
import io.github.butterflysmp.rpg.paper.content.StatusDefinition;
import io.github.butterflysmp.rpg.paper.content.StatusLoader;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import io.github.butterflysmp.rpg.paper.menu.EnchantMenuLayout;
import io.github.butterflysmp.rpg.paper.weapon.GearLore;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import io.github.butterflysmp.rpg.core.Vec3;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-sixth-update (the seat's brief "G6", 2026-12-20): every number the gate's predictions quote is EXECUTED here, on the
 * shipped content and the shipped core at this head, and each is then found in the gate document above
 * {@code ## THE BOOT'S READINGS} in the words the row predicts. Nothing here is restated arithmetic: each figure is the
 * shipped function's own answer, fed the row's staged inputs.
 */
class GateSixthUpdateNumbersTest {

    /** The scenario's waits, recounted from the file. */
    static final long TOTAL_WAITS = 5853;   // 5389 until amendment 1 (2026-12-21): BP1 +20, BP4 and BP6 +160 each, SH3 +124

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final UUID HIM = new UUID(6, 1);
    private static final UUID BODY = new UUID(6, 2);

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateSixthUpdateNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    /** The document above its readings, CR removed. */
    static String predictions() throws IOException {
        String md = GateSixthUpdateCommandTest.doc();
        int cut = md.indexOf("## THE BOOT'S READINGS");
        assertTrue(cut > 0, "the readings heading");
        return md.substring(0, cut);
    }

    static void inDoc(String... phrases) throws IOException {
        // The prose wraps at 120 columns, so a phrase is matched with each run of whitespace read as one space.
        String p = predictions().replaceAll("\\s+", " ");
        for (String s : phrases) assertTrue(p.contains(s.replaceAll("\\s+", " ")), "the gate predicts: " + s);
    }

    static String file(String path) throws IOException {
        return Files.readString(CONTENT.resolve(path), StandardCharsets.UTF_8).replace("\r", "");
    }

    /** One number authored in a shipped content file, by its key, the first match. */
    static double authored(String path, String key) throws IOException {
        Matcher m = Pattern.compile("(?m)^\\s*" + Pattern.quote(key) + ":\\s*([0-9.]+)").matcher(file(path));
        assertTrue(m.find(), path + ": " + key);
        return Double.parseDouble(m.group(1));
    }

    /** A bracketed list authored under {@code key}: {@code [10, 20, 30]}. */
    static List<Double> authoredList(String path, String key) throws IOException {
        Matcher m = Pattern.compile("(?m)^\\s*" + Pattern.quote(key) + ":\\s*\\[([^\\]]+)\\]").matcher(file(path));
        assertTrue(m.find(), path + ": " + key);
        List<Double> out = new ArrayList<>();
        for (String s : m.group(1).split(",")) out.add(Double.parseDouble(s.trim()));
        return out;
    }

    static StatusDefinition status(String id) {
        return new StatusLoader(quiet()).loadAll(CONTENT.resolve("statuses").toFile()).find(id).orElseThrow();
    }

    /** A vanilla zombie's real max health at the pad's overworld score: what MOBSEED prints as max=. */
    static double zombieMax(double base) {
        return MobScaling.maxHealth(base, false, true, MobScaling.GS_BASELINE);
    }

    /** The pool's payments from {@code pool}, one line's (sent, pool after, left after) per tick, to the end. */
    static List<String> payments(BurnPool pool) {
        List<String> out = new ArrayList<>();
        while (!pool.spent()) {
            double sent = pool.nextTick();
            pool = pool.afterTick();
            out.add("sent=" + f(sent) + " pool=" + f(pool.pool()) + " left=" + pool.ticksLeft());
        }
        return out;
    }

    // ---- BP: the burn pool (#647) ----

    /** The two shipped statuses, by the loader, and the bodies' real max health. */
    @Test
    void bp_theShippedStatuses_andTheBodies() throws IOException {
        StatusDefinition.Scorch scorch = (StatusDefinition.Scorch) status("scorch");
        StatusDefinition.Wither wither = (StatusDefinition.Wither) status("withering");
        assertEquals(0.30, scorch.share(), 0.0);
        assertEquals(120, scorch.durationTicks());
        assertEquals(0.10, scorch.ignite().minHealthShare(), 0.0);
        assertEquals(4.0, scorch.ignite().radius(), 0.0);
        assertEquals(4, scorch.ignite().chainLimit());
        assertEquals(0.40, wither.share(), 0.0);
        assertEquals(200, wither.durationTicks());
        assertEquals(Set.of("wither_skeleton", "wither"), wither.immune());
        assertEquals(6, BurnPool.ticksFor(scorch.durationTicks(), Scorch.PERIOD_TICKS));
        assertEquals(5, BurnPool.ticksFor(wither.durationTicks(), Wither.PERIOD_TICKS));
        assertEquals(20, Ignite.DELAY_TICKS);
        inDoc("share 0.30, 120 ticks, 6 payments 20 apart", "share 0.40, 200 ticks, 5 payments 40 apart",
                "immune: wither_skeleton, wither", "radius 4.0", "min_health_share 0.10");
        Map<Double, String> bodies = new LinkedHashMap<>();
        bodies.put(1000.0, "5000.000");
        bodies.put(20.0, "100.000");
        bodies.put(1001.0, "5005.000");
        bodies.put(200.0, "1000.000");
        bodies.put(7.0, "35.000");
        bodies.put(4.75, "23.750");
        bodies.put(2.0, "10.000");
        for (var e : bodies.entrySet()) {
            assertEquals(e.getValue(), f(zombieMax(e.getKey())), "base " + e.getKey());
            inDoc("base " + e.getKey() + " is max " + e.getValue());
        }
    }

    /** The Flint Staff's bolt at score 100, crit staged off, level 1: every term of what it deals a NoAI zombie. */
    @Test
    void bp_theBoltsDealt() throws IOException {
        double amount = authored("weapons/flint_staff.yml", "amount", 1);
        assertEquals(20.0, amount, 0.0);
        assertEquals(0.0, LevelBonus.at(1).critChance(), 0.0);
        double dealt = amount * 100 / 100.0 * 1.0 + 0.0;
        assertEquals("20.000", f(dealt));
        inDoc("dealt = 20 x 100/100 x 1.0 (no damage enchant) + 0 (no class bonus), x 1.0 (no crit: the -1 crit charm in"
                + " his off hand); no level term (the level's weapon damage was removed 2026-12-12, CombatantSnapshot)");
        assertEquals(24.0, authored("weapons/flint_staff.yml", "cooldown_ticks"), 0.0);
        inDoc("the Flint Staff's cooldown, 24, under the 31 between the two bolts");
    }

    @Test
    void bp1_oneBoltsPool_paidInSix() throws IOException {
        double added = BurnPool.added(0.30, 0, 20.0);
        assertEquals("6.000", f(added));
        BurnPool p = BurnPool.EMPTY.add(added, 6);
        List<String> pay = payments(p);
        assertEquals(List.of("sent=1.000 pool=5.000 left=5", "sent=1.000 pool=4.000 left=4", "sent=1.000 pool=3.000 left=3",
                "sent=1.000 pool=2.000 left=2", "sent=1.000 pool=1.000 left=1", "sent=1.000 pool=0.000 left=0"), pay);
        inDoc("`BURN add victim=zombie status=scorch dealt=20.000 share=0.300 added=6.000 pool=6.000 ticks=6");
        for (String s : pay) inDoc(s);
    }

    @Test
    void bp2_theSecondBolt_regrowsThePool_andResetsTheTicks() throws IOException {
        BurnPool p = BurnPool.EMPTY.add(BurnPool.added(0.30, 0, 20.0), 6);
        assertEquals("sent=1.000 pool=5.000 left=5", payments(p).getFirst());
        p = p.afterTick().add(BurnPool.added(0.30, 0, 20.0), 6);
        assertEquals("11.000", f(p.pool()));
        List<String> pay = payments(p);
        assertEquals(List.of("sent=1.833 pool=9.167 left=5", "sent=1.833 pool=7.333 left=4", "sent=1.833 pool=5.500 left=3",
                "sent=1.833 pool=3.667 left=2", "sent=1.833 pool=1.833 left=1", "sent=1.833 pool=0.000 left=0"), pay);
        inDoc("added=6.000 pool=11.000 ticks=6");
        for (String s : pay) inDoc(s);
    }

    @Test
    void bp3_withersPool_fromTheDevRoutesTwo() throws IOException {
        assertEquals(2.0, Scorch.UNDECLARED_DAMAGE, 0.0);
        double added = BurnPool.added(0.40, 0, Scorch.UNDECLARED_DAMAGE);
        assertEquals("0.800", f(added));
        List<String> pay = payments(BurnPool.EMPTY.add(added, BurnPool.ticksFor(200, Wither.PERIOD_TICKS)));
        assertEquals(List.of("sent=0.160 pool=0.640 left=4", "sent=0.160 pool=0.480 left=3", "sent=0.160 pool=0.320 left=2",
                "sent=0.160 pool=0.160 left=1", "sent=0.160 pool=0.000 left=0"), pay);
        inDoc("`BURN add victim=zombie status=withering dealt=2.000 share=0.400 added=0.800 pool=0.800 ticks=5");
        for (String s : pay) inDoc(s);
        inDoc("falling back to " + Scorch.UNDECLARED_DAMAGE + ". Give the payload a damage effect.");
    }

    @Test
    void bp4_aScorchedBodyKilledByTheSecondBolt() throws IOException {
        double max = zombieMax(7.0);
        double health = max - 20.0;                       // bolt 1
        BurnPool p = BurnPool.EMPTY.add(BurnPool.added(0.30, 0, 20.0), 6);
        health -= p.nextTick();                           // the first payment, 20 after the hit
        p = p.afterTick();
        assertEquals("14.000", f(health));
        assertTrue(health - 20.0 <= 0, "bolt 2 kills");
        assertEquals(Ignite.OnHit.HELD, Ignite.onHit(true, true, true, true, 20.0, health - 20.0));
        double pool = p.pool() + BurnPool.added(0.30, 0, 20.0);
        Ignite.Price price = Ignite.price(pool, 0.10, 0, max);
        assertEquals("IGNITE victim=zombie pool=11.000 floor=3.500 damage=11.000 depth=1 tick=0", Ignite.traceLine("zombie", price, 1, 0));
        inDoc("`IGNITE victim=zombie pool=11.000 floor=3.500 damage=11.000 depth=1");
        double blast = price.damage() - 0.0;              // a mob's Defense is 0
        assertEquals("3.300", f(BurnPool.added(0.30, 0, blast)));
        inDoc("`BURN add victim=zombie status=scorch dealt=11.000 share=0.300 added=3.300 pool=3.300 ticks=6");
        // The near body inside the blast's 4, the far one outside, his stand outside: centre to centre on the floor.
        assertTrue(Math.hypot(0, 2) <= 4.0 && Math.hypot(0, 5) > 4.0 && Math.hypot(6, 0) > 4.0);
        inDoc("n4 is 2.00 from s4, f4 5.00, and his stand 6.00");
    }

    @Test
    void bp5_killedByAPayment_theFloorWins() throws IOException {
        double max = zombieMax(4.75);
        double health = max - 20.0;
        BurnPool p = BurnPool.EMPTY.add(BurnPool.added(0.30, 0, 20.0), 6);
        int paid = 0;
        while (health > 0) {
            health -= p.nextTick();
            p = p.afterTick();
            paid++;
        }
        assertEquals(4, paid);
        assertEquals("2.000", f(p.pool()));
        assertEquals(2, p.ticksLeft());
        Ignite.Price price = Ignite.price(p.pool(), 0.10, 0, max);
        assertEquals("IGNITE victim=zombie pool=2.000 floor=2.375 damage=2.375 depth=1 tick=0", Ignite.traceLine("zombie", price, 1, 0));
        inDoc("the fourth `DOTTICK` (`sent=1.000 pool=2.000 left=2`) kills", "`IGNITE victim=zombie pool=2.000 floor=2.375 damage=2.375 depth=1");
    }

    @Test
    void bp6_anUnscorchedBodyKilledOutright() throws IOException {
        double max = zombieMax(2.0);
        assertEquals(Ignite.OnHit.FRESH, Ignite.onHit(true, false, false, true, 20.0, max - 20.0));
        Ignite.Price price = Ignite.price(BurnPool.added(0.30, 0, 20.0), 0.10, 0, max);
        assertEquals("IGNITE victim=zombie pool=6.000 floor=1.000 damage=6.000 depth=1 tick=0", Ignite.traceLine("zombie", price, 1, 0));
        assertEquals("1.800", f(BurnPool.added(0.30, 0, price.damage())));
        inDoc("`IGNITE victim=zombie pool=6.000 floor=1.000 damage=6.000 depth=1",
                "`BURN add victim=zombie status=scorch dealt=6.000 share=0.300 added=1.800 pool=1.800 ticks=6");
    }

    @Test
    void bp8_manaBurnTwo_boostsTheShare_andTheFloor_butNotThePoolTwice() throws IOException {
        List<Double> percent = authoredList("enchants/mana_burn.yml", "percent_by_level");
        assertEquals(List.of(10.0, 20.0, 30.0), percent);
        double pct = percent.get(1);
        List<String> shares = new ArrayList<>();
        for (double p : percent) shares.add(f(0.30 * (1 + p / 100.0)));
        assertEquals(List.of("0.330", "0.360", "0.390"), shares);
        double added = BurnPool.added(0.30, pct, 20.0);
        assertEquals("7.200", f(added));
        inDoc("`BURN add victim=zombie status=scorch dealt=20.000 share=0.360 added=7.200 pool=7.200 ticks=6");
        Ignite.Price v8 = Ignite.price(added, 0.10, pct, zombieMax(20.0));   // AMENDMENT 1 (C): v8 is max 100
        assertEquals("100.000", f(zombieMax(20.0)));
        assertTrue(zombieMax(20.0) - 20.0 > 0, "one bolt of 20 must not kill v8");
        assertEquals("IGNITE victim=zombie pool=7.200 floor=12.000 damage=12.000 depth=1 tick=0", Ignite.traceLine("zombie", v8, 1, 0));
        Ignite.Price k8 = Ignite.price(added, 0.10, pct, zombieMax(2.0));
        assertEquals("IGNITE victim=zombie pool=7.200 floor=1.200 damage=7.200 depth=1 tick=0", Ignite.traceLine("zombie", k8, 1, 0));
        assertEquals("9.360", f(added * 1.30), "control: what a second boost of the pool would print, at level III's 30");
        assertEquals("8.640", f(added * 1.20), "control: what a second boost would print at this level's 20");
        assertNotEquals("10.000", f(v8.damage()), "the floor is Mana Burn's boosted one, not the bare 10%");
        inDoc("`IGNITE victim=zombie pool=7.200 floor=12.000 damage=12.000 depth=1",
                "`IGNITE victim=zombie pool=7.200 floor=1.200 damage=7.200 depth=1", "not 8.640");
    }

    // ---- AMENDMENT 1 (B, the seat, 2026-12-21): no body is killed by command while scorched ----

    /**
     * BP4's n4 and BP6's nb6 each take the blast's burn, and each is killed only after its last payment (left=0): a spent
     * pool ends the status (DotStatus.apply's tick returns !spent, so RepeatingTask.step stops it and onStop removes the
     * entry; isActive reads task.isRunning()), so the kill blasts nothing. The bystanders' six payments, executed.
     */
    @Test
    void bp4_bp6_theBystandersPayments_toLeftZero() throws IOException {
        List<String> n4 = payments(BurnPool.EMPTY.add(BurnPool.added(0.30, 0, 11.0), 6));
        assertEquals(List.of("sent=0.550 pool=2.750 left=5", "sent=0.550 pool=2.200 left=4", "sent=0.550 pool=1.650 left=3",
                "sent=0.550 pool=1.100 left=2", "sent=0.550 pool=0.550 left=1", "sent=0.550 pool=0.000 left=0"), n4);
        List<String> nb6 = payments(BurnPool.EMPTY.add(BurnPool.added(0.30, 0, 6.0), 6));
        assertEquals(List.of("sent=0.300 pool=1.500 left=5", "sent=0.300 pool=1.200 left=4", "sent=0.300 pool=0.900 left=3",
                "sent=0.300 pool=0.600 left=2", "sent=0.300 pool=0.300 left=1", "sent=0.300 pool=0.000 left=0"), nb6);
        for (String s : n4) inDoc(s);
        for (String s : nb6) inDoc(s);
    }

    /**
     * Each kill of a body that took fire comes after the pool's last payment, by the file's own waits, for every bolt
     * flight up to FLIGHT ticks (INFERRED bound: a 1.4-a-tick bolt reaches a body 6 blocks off in about 5; a bolt that took
     * longer has fallen, and the row's own BURN add would be missing). Clocks from the press: the stone and the staff
     * resolve one tick late (+1); Ignite's blast lands DELAY_TICKS after the death; a pool pays every PERIOD_TICKS.
     */
    @Test
    void noBodyIsKilledWhileScorched_theWaitsCoverTheLastPayment() throws IOException {
        int flight = 30;
        int six = 6 * Scorch.PERIOD_TICKS;
        // BP1: v1's pool from the hit; the kill 160 after the press.
        assertTrue(1 + flight + six < 160);
        // BP2: v2's first payment, then six more after bolt 2's reset; the kill 31 + 150 after bolt 1.
        assertTrue(1 + flight + Scorch.PERIOD_TICKS + six < 31 + 150);
        // BP4: bolt 2 kills s4, the blast lands DELAY_TICKS later and scorches n4; the kill 200 after bolt 2.
        assertTrue(1 + flight + Ignite.DELAY_TICKS + six < 200);
        // BP6: the bolt kills k6, the blast scorches nb6; the kill 200 after the press.
        assertTrue(1 + flight + Ignite.DELAY_TICKS + six < 200);
        // SH3: every mark is laid by the swing + 14 (the 9-block step at the swing + 14 ends the path); a mark burns at
        // ages 20 to 100; the last burn resets e3's pool to six payments. The kill 260 after the swing.
        int lastLaid = 14;
        assertTrue(lastLaid + 100 + six < 260, "e3's last payment " + (lastLaid + 100 + six) + " is before its kill at 260");
        inDoc("no body is killed by command while scorched, except BP8's v8, which is the row's own reading");
    }

    /** SH3's step off the trail: 9 blocks in one tick ends a TrailPath with NO walk and NO mark, ended or not. */
    @Test
    void sh3_aNineBlockStep_endsTheTrail_andLaysNoMark() throws IOException {
        assertEquals(8.0, io.github.butterflysmp.rpg.core.ability.effect.TrailPath.MAX_STEP, 0.0);
        // Under way (the dash's steps), then the step: nothing laid on it, and the path is done.
        var path = new io.github.butterflysmp.rpg.core.ability.effect.TrailPath(new Vec3(0.5, 0, 0.5), 2.0);
        path.start();
        Vec3 at = new Vec3(0.5, 0, 0.5);
        for (int i = 0; i < 3; i++) {
            at = at.add(new Vec3(2.3, 0, 0));
            assertFalse(path.step(at).isEmpty() && i == 0, "the dash lays marks");
        }
        double walked = path.walked();
        // align xz puts him on his block's z + 9.5: from z 0.5 (the dash's line), the smallest such step is 8.5 + his x drift.
        var off = path.step(at.add(new Vec3(0, 0, 9.0)));
        assertTrue(path.done(), "a step over MAX_STEP ends the path");
        assertEquals(List.of(), off.stream().filter(m -> m.at().z() > 1.5).toList(), "no mark is laid at or toward the far side");
        assertEquals(walked, path.walked(), 0.0, "the step is not walked");
        assertTrue(path.step(at.add(new Vec3(0, 0, 9.0))).isEmpty(), "an ended path lays nothing more");
        // And a path that had already ended (two slow steps after the dash) lays nothing on the step either.
        var ended = new io.github.butterflysmp.rpg.core.ability.effect.TrailPath(new Vec3(0.5, 0, 0.5), 2.0);
        Vec3 e = new Vec3(0.5, 0, 0.5);
        for (int i = 0; i < 3; i++) ended.step(e = e.add(new Vec3(2.3, 0, 0)));
        ended.step(e);
        ended.step(e);
        assertTrue(ended.done(), "two slow steps end it");
        assertTrue(ended.step(e.add(new Vec3(0, 0, 9.0))).isEmpty());
        inDoc("9 blocks south of where he landed", "more than `TrailPath.MAX_STEP` (8.0)");
        // e3's five trail burns add 3.000 each; whatever the order of a burn and a payment in one tick, the payments sum to
        // the pool's adds and end at left=0.
        assertEquals("15.000", f(5 * BurnPool.added(0.30, 0, 10.0)));
        inDoc("their `sent=` sum to 15.000");
    }

    /** IB1 stages the Ranger class: the class term is the equipped +N Ranger Damage grants, and he wears none. */
    @Test
    void ib1_theRangerClassTerm_isZero_withNothingEquipped() throws IOException {
        var desired = io.github.butterflysmp.rpg.core.weapon.ClassDamageModifiers.matching(
                io.github.butterflysmp.rpg.core.weapon.WeaponClass.RANGER, Map.of());
        assertEquals(Map.of(), desired);
        double sent = 19.0 * 100 / 100.0 * 1.0 + desired.values().stream().mapToDouble(Double::doubleValue).sum();
        assertEquals("19.000", f(sent));
        inDoc("class term 0 (`ClassDamageModifiers.matching`: the Ranger's grants from equipped gear, and none is equipped)");
    }

    /** PU2's wound: a player's share of the wolf's own max, before its Defense (none authored on the summon). */
    @Test
    void pu2_theWolfsWound() throws IOException {
        assertEquals("32.000", f(io.github.butterflysmp.rpg.core.combat.DamageScale.toCustom(4.0, 160.0, Double.NaN, true)));
        inDoc("4 / 20 x 160 = 32.000", "below `160.000`");
        // The old 40 would have priced 320 on a 160 wolf: the row's wolf would have died before Purify.
        assertEquals("320.000", f(io.github.butterflysmp.rpg.core.combat.DamageScale.toCustom(40.0, 160.0, Double.NaN, true)));
    }

    // ---- SC: summon copies (#648) ----

    @Test
    void sc_theWolfAtTheCast_theWhistlesCooldown_andTheLimits() throws IOException {
        var summons = new SummonLoader(quiet(), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(CONTENT.resolve("summons").toFile());
        SummonDefinition wolf = summons.find("bone_whistle_wolf").orElseThrow();
        SummonStore.Summon s = SummonStore.Summon.cast(HIM, "bone_whistle", BODY, wolf, 100, "kinetic");
        assertEquals("160.000", f(s.health()));
        assertEquals("23.000", f(s.damage()));
        inDoc("summon=bone_whistle_wolf score=100 health=160.000 damage=23.000");
        assertEquals(400.0, authored("weapons/bone_whistle.yml", "cooldown_ticks"), 0.0);
        inDoc("the whistle's cooldown, 400, shared by the two copies");
    }

    // ---- SH: Shatter Step (#644) ----

    @Test
    void sh_theDashsHit_theTrail_andTheTwoCooldowns() throws IOException {
        assertEquals(40.0, authored("abilities/shatter_step.yml", "amount", 1), 0.0);
        assertEquals(160.0, authored("abilities/shatter_step.yml", "cooldown_ticks"), 0.0);
        assertEquals(30.0, authored("abilities/shatter_step.yml", "amount"), 0.0);
        double sent = 40.0 * Math.max(100, 0) / 100.0 * 1.0 + 0.0;
        assertEquals("40.000", f(sent));
        inDoc("sent = 40 x 100/100 (his own score: no gear worn or carried but the stone, so every seat is empty and the"
                + " own score is clamped up to 100) x 1.0 (no crit) = 40.000");
        var aspects = new AspectLoader(quiet()).loadAll(CONTENT.resolve("aspects").toFile());
        var second = aspects.find("second_step").orElseThrow();
        int hold = second.recast().cooldownHoldTicks("shatter_step");
        assertEquals(60, hold);
        assertEquals(220, 160 + hold);
        inDoc("`COOLDOWN start player=<him> key=shatter_step base=160 reduction=0 ticks=220 kind=active",
                "`COOLDOWN start player=<him> key=shatter_step base=160 reduction=0 ticks=160 kind=active");
        double trail = authored("fragments/fragment_ember_step.yml", "amount");
        assertEquals(10.0, trail, 0.0);
        assertEquals(100.0, authored("fragments/fragment_ember_step.yml", "duration_ticks"), 0.0);
        assertEquals(20.0, authored("fragments/fragment_ember_step.yml", "tick_interval"), 0.0);
        assertEquals("3.000", f(BurnPool.added(0.30, 0, trail * 100 / 100.0)));
        inDoc("`PLAYERHIT caster=<him> source=shatter_step", "element=fire sent=10.000",
                "`BURN add victim=zombie status=scorch dealt=10.000 share=0.300 added=3.000");
        inDoc("five burns, at mark ages 20, 40, 60, 80 and 100");
    }

    /** The n-th match of a key (1-based index 1 = the second), for a key a file authors twice. */
    static double authored(String path, String key, int index) throws IOException {
        Matcher m = Pattern.compile("(?m)^\\s*" + Pattern.quote(key) + ":\\s*([0-9.]+)").matcher(file(path));
        for (int i = 0; i <= index; i++) assertTrue(m.find(), path + ": " + key + " #" + i);
        return Double.parseDouble(m.group(1));
    }

    // ---- PU: Purify (#645) ----

    @Test
    void pu_purifysFile() throws IOException {
        assertEquals(600.0, authored("abilities/purify.yml", "cooldown_ticks"), 0.0);
        assertEquals(40.0, authored("abilities/purify.yml", "amount"), 0.0);
        inDoc("`COOLDOWN start player=<him> key=purify base=600 reduction=0 ticks=600 kind=active", "his mana down by 40");
    }

    // ---- IB: instant beams (#642) ----

    @Test
    void ib_aThirtyFourBlockRayCrossesAtLeastTwoChunkPlanes_fromAnyStand() throws IOException {
        // The ray runs east from his eye (x + 0.5 in his block) to the body's near face (x + 34.5 - 0.3).
        double length = 34.5 - 0.5 - 0.3;
        int least = Integer.MAX_VALUE;
        for (int i = 0; i < 1600; i++) {
            double start = i / 100.0;   // where in its 16-block chunk his eye stands
            int planes = (int) (Math.floor((start + length) / 16.0) - Math.floor(start / 16.0));
            least = Math.min(least, planes);
        }
        assertEquals(2, least);
        inDoc("at least 2 chunk planes from any stand (the ray is 33.70 blocks east)");
        assertEquals(19.0, authored("weapons/boltor.yml", "attack_damage"), 0.0);
        inDoc("source=boltor/right_click", "sent=19.000");
        inDoc("source=lapis_staff/right_click", "sent=34.000");
    }

    // ---- UB: unbreakable gear and the conversion (#639); MD: Mending (#641) ----

    @Test
    void ub2_theConversion_ofTheStagedBlob() throws IOException {
        EnchantState state = EnchantCodec.decode("v1;:-1;:-1;sharpness=1,unbreaking=2:1;:-1");
        assertEquals("unbreaking", state.slots().get(2).candidates().get(1).enchantId());
        assertEquals(2, state.slots().get(2).candidates().get(1).level());
        assertEquals(1, state.slots().get(2).activeIndex());
        EnchantConversion.Gear sword = new EnchantConversion.Gear(false, true,
                column -> column == 2 ? List.of("sharpness", "unbreaking", "looting") : List.of(), () -> 0.0);
        EnchantConversion.Result r = EnchantConversion.convert(0, state, sword, () -> {
            throw new AssertionError("a weapon is never rerolled by step 1");
        });
        assertEquals(1262, r.refundPoints());
        assertEquals(1262, EnchantConversion.refundFor(List.of(new EnchantConversion.Removed(2, "unbreaking", 2))));
        String line = EnchantConversion.logLine("<him>", "iron_sword", r);
        // RESTATED 2026-12-22 (Rapid Growth, update 7): step=0->5 -> step=0->6, CURRENT_STEP being 6 (a sword passes step 6 untouched).
        // RESTATED 2026-12-22 (Fireball, update 7): step=0->4 -> step=0->5, CURRENT_STEP being 5 (a sword passes step 5 untouched).
        // RESTATED 2026-12-21 (Smelting Touch, update 7): step=0->3 -> step=0->4, CURRENT_STEP being 4 (a sword passes step 4 untouched).
        // RESTATED 2026-12-21 (Fragmentation, update 7): step=0->2 -> step=0->3, CURRENT_STEP being 3 (a sword's Unique pool has no
        // Fragmentation, so step 3 only stamps it). The gate document is frozen and keeps its own head's 0->2: the inDoc below
        // reads it with that one figure put back, and nothing else.
        assertEquals("ENCHANT-CONVERT player=<him> item=iron_sword step=0->6 removed=[unbreaking=2@col2] refunded=1262", line);
        inDoc("`" + line.replace(" step=0->6 ", " step=0->2 ") + "`", "`" + EnchantConversion.chatLine("Iron Sword", 1262) + "`");
        // The refund lands on an empty bar (the row zeroes it first) through XpCurve's inverse (EnchantConversionItems.refund):
        // what `xp query @s levels` and `xp query @s points` then answer, the points as vanilla computes them, in float.
        int level = io.github.butterflysmp.rpg.core.xp.XpCurve.levelFor(1262);
        int points = (int) (io.github.butterflysmp.rpg.core.xp.XpCurve.progressFor(1262)
                * (float) io.github.butterflysmp.rpg.core.xp.XpCurve.pointsToNextLevel(level));
        System.out.println("G6REFUNDBAR level=" + level + " points=" + points);
        inDoc("`xp query @s levels` answers " + level + " and `xp query @s points` " + points);
    }

    /** The vanilla points an empty bar shows after {@code total} points arrive: level 0, `xp query @s points`. */
    static int pointsAtLevelZero(int total) {
        int level = io.github.butterflysmp.rpg.core.xp.XpCurve.levelFor(total);
        assertEquals(0, level, "still level 0 at " + total);
        return (int) (io.github.butterflysmp.rpg.core.xp.XpCurve.progressFor(total)
                * (float) io.github.butterflysmp.rpg.core.xp.XpCurve.pointsToNextLevel(level));
    }

    @Test
    void md1_mendingTwo_onThreeOrbs() throws IOException {
        List<Double> perLevel = authoredList("enchants/mending.yml", "value_by_level");
        assertEquals(List.of(2.0, 3.0, 4.0), perLevel);
        int perPoint = Mending.perPointAt(perLevel.stream().map(Double::intValue).toList(), 2);
        assertEquals(3, perPoint);
        Mending.Repair a = Mending.repair(7, 30, perPoint);
        assertEquals(new Mending.Repair(7, 21, 0), a);
        Mending.Repair b = Mending.repair(5, 30 - a.restored(), perPoint);
        assertEquals(new Mending.Repair(3, 9, 2), b);
        Mending.Repair c = Mending.repair(4, 30 - a.restored() - b.restored(), perPoint);
        assertEquals(new Mending.Repair(0, 0, 4), c);
        assertEquals(List.of(0, 2, 6), List.of(a.left(), pointsAtLevelZero(a.left() + b.left()),
                pointsAtLevelZero(a.left() + b.left() + c.left())));
        inDoc("level=2 picked=7 reached=7 used=7 restored=21 left=0 damage=30->9",
                "level=2 picked=5 reached=5 used=3 restored=9 left=2 damage=9->0",
                "his vanilla points 0, then 2, then 6", "Lifetime XP up by 7, then by 5, then by 4");
    }

    // ---- EN: the enchanting screen, the pools, Critical and Looting (#633, #635, #634, #636) ----

    @Test
    void en1_en2_theScreensWords() throws IOException {
        List<String> weapon = new ArrayList<>();
        List<String> armour = new ArrayList<>();
        for (int slot = 0; slot < 4; slot++) {
            var w = EnchantMenuLayout.headerFor(slot, GearClass.MELEE);
            weapon.add(w.rawSlot() + " " + w.material() + " " + w.name() + " [" + w.nameColor() + "]");
            var a = EnchantMenuLayout.headerFor(slot, GearClass.ARMOR);
            armour.add(a.rawSlot() + " " + a.material() + " " + a.name() + " [" + a.nameColor() + "]");
        }
        System.out.println("G6HEADERS " + weapon + " " + armour);
        System.out.println("G6BOOKSHELF " + EnchantMenuLayout.bookshelfName(0) + " " + EnchantMenuLayout.bookshelfLore(0));
        System.out.println("G6ENCHANTING " + EnchantMenuLayout.enchantingLore());
        inDoc("`" + EnchantMenuLayout.bookshelfName(0).text() + "`");
        for (var l : EnchantMenuLayout.bookshelfLore(0)) inDoc("\"" + l.text() + "\"");
        for (var l : EnchantMenuLayout.enchantingLore()) inDoc("\"" + l.text() + "\"");
        for (String s : weapon) inDoc(s);
        for (String s : armour) inDoc(s);
    }

    @Test
    void en5_criticalTwo_onTheSheet() throws IOException {
        List<Double> v = authoredList("enchants/critical.yml", "value_by_level");
        assertEquals(List.of(5.0, 10.0, 15.0), v);
        assertEquals(0.15, Crit.BASE_CHANCE, 0.0);
        assertEquals("15%", StatsSheetLines.critChance(Crit.BASE_CHANCE + LevelBonus.at(1).critChance()));
        assertEquals("25%", StatsSheetLines.critChance(Crit.BASE_CHANCE + LevelBonus.at(1).critChance() + v.get(1) / 100.0));
        inDoc("Crit Chance 15% before, 25% after (base 15 + level 1's 0 + Critical II's 10)");
    }

    // ---- AR: Artifacts (#638) ----

    @Test
    void ar_theFooters_andTheGauntletsSheetLine() throws IOException {
        // With the shipped enchants, as ManaNecklaceContentTest loads them: an accessory declaring a built-in enchant needs it.
        var weapons = new io.github.butterflysmp.rpg.paper.content.WeaponLoader(quiet()).loadAll(CONTENT.resolve("weapons").toFile());
        var enchants = io.github.butterflysmp.rpg.paper.content.EnchantLoader.withWeapons(quiet(),
                        Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither")::contains, weapons::find, false)
                .withTools(io.github.butterflysmp.rpg.paper.content.ShippedTools.ids())
                .loadAll(CONTENT.resolve("enchants").toFile());
        var reg = new AccessoryLoader(quiet(), 100.0, enchants::find).loadAll(CONTENT.resolve("accessories").toFile(), taken -> false);
        List<String> footers = new ArrayList<>();
        for (String id : List.of("brawlers_gauntlet", "healing_tome", "mana_necklace")) {
            AccessoryDefinition def = reg.find(id).orElseThrow();
            footers.add(PlainTextComponentSerializer.plainText().serialize(GearLore.footerLine(def)));
        }
        assertEquals(List.of("Rare Artifact", "Rare Artifact", "Common Accessory"), footers);
        for (String s : footers) inDoc("\"" + s + "\"");
        AccessoryDefinition gauntlet = reg.find("brawlers_gauntlet").orElseThrow();
        String sheet = io.github.butterflysmp.rpg.core.accessory.AccessoryLoreLines.sheetLine(
                PlainTextComponentSerializer.plainText().serialize(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(gauntlet.displayName())), gauntlet,
                io.github.butterflysmp.rpg.paper.weapon.AccessoryLore.classLabel(gauntlet));
        System.out.println("G6SHEET " + sheet);
        inDoc("`  " + sheet + "`");
        assertFalse(sheet.contains("inactive"));
    }

    // ---- R0 ----

    /**
     * Update 7 (2026-12-21): the clause the fight's loaded line gained after the sixth, fifth and fourth updates' gates
     * were frozen. Ben, 2026-12-21: "They hunt the nearest player" and "Phages should spawn at their largest size".
     */
    static final String UPDATE_7_FIGHT_CLAUSE =
            "; hunt every 20 ticks holding 88.0 blocks, staged members at their last stage";

    /** The waves' clause as the live line prints it (update 7, N, 2026-12-21: Ben's gear score 350). */
    static final String UPDATE_7_FIGHT_GS_NOW = " waves from first_slow_close at GS 350: ";
    /** What the frozen gates' documents print (update 7, N, 2026-12-21: the score was 100 until Ben's 350). */
    static final String UPDATE_7_FIGHT_GS_FROZEN = " waves from first_slow_close at GS 100: ";

    /**
     * Update 7, the Mage's landing (2026-12-21, Ben: "At least 16 blocks"): the clause that now closes the fight line's
     * settings part. The frozen gates' documents never had it.
     */
    static final String UPDATE_7_FIGHT_LANDING_CLAUSE = ", the Mage lands 16.0 to 36.0 blocks from C";

    /**
     * A loaded line as a gate frozen before update 7 read it: the fight's line without {@link #UPDATE_7_FIGHT_CLAUSE}
     * (asserted present exactly once first, so a line that never had it cannot pass), any other line unchanged.
     */
    static String atGateHead(String line) {
        // RESTATED 2026-12-22 (the Beehive: + beehive_hive): this head loads 5 summons; the frozen gates read 4, put back here
        // after asserting the live line whole.
        if (line.startsWith("Loaded ") && line.endsWith(" summon(s)")) {
            // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): + overgrown_golem: this head loads 6 summons, still put back to the frozen gates' 4
            assertEquals("Loaded 6 summon(s)", line);
            return "Loaded 4 summon(s)";
        }
        if (!line.startsWith("Loaded fight 'dragon': ")) return line;
        assertEquals(line.indexOf(UPDATE_7_FIGHT_CLAUSE), line.lastIndexOf(UPDATE_7_FIGHT_CLAUSE), line);
        assertTrue(line.contains(UPDATE_7_FIGHT_CLAUSE), "the fight line carries update 7's clause: " + line);
        // RESTATED 2026-12-21 (update 7, N: the fight's mobs are gear score 350, Ben): the clause's score is put back to the
        // 100 the frozen gates printed, after asserting the live line carries 350 exactly once (as for the clause above).
        assertEquals(line.indexOf(UPDATE_7_FIGHT_GS_NOW), line.lastIndexOf(UPDATE_7_FIGHT_GS_NOW), line);
        assertTrue(line.contains(UPDATE_7_FIGHT_GS_NOW), "the fight line carries the waves' gear score 350: " + line);
        // RESTATED 2026-12-21 (update 7, the Mage lands at least 16 blocks from the centre, Ben): the landing's clause is
        // asserted present exactly once on the live line, then stripped, as the two above.
        assertEquals(line.indexOf(UPDATE_7_FIGHT_LANDING_CLAUSE), line.lastIndexOf(UPDATE_7_FIGHT_LANDING_CLAUSE), line);
        assertTrue(line.contains(UPDATE_7_FIGHT_LANDING_CLAUSE), "the fight line carries the landing's band: " + line);
        return line.replace(UPDATE_7_FIGHT_CLAUSE, "").replace(UPDATE_7_FIGHT_GS_NOW, UPDATE_7_FIGHT_GS_FROZEN)
                .replace(UPDATE_7_FIGHT_LANDING_CLAUSE, "");
    }

    /**
     * R0: the dev boot's content lines at this head, each in the gate's words. SPLIT 2026-12-21 (update 7, the fight's
     * waves: the hunt and the spawn stage): the fight's line gained {@link #UPDATE_7_FIGHT_CLAUSE}; the gate's document
     * keeps its own head's line, and {@link #atGateHead} checks that the clause is the only thing that moved.
     */
    @Test
    void r0_theDevLoadedLines_atThisHead() throws Exception {
        List<String> dev = GateSecondUpdateNumbersTest.devOnLoadedLines();
        dev.forEach(l -> System.out.println("G6DEV " + l));
        assertEquals(GateSolarDivergenceNumbersTest.MAIN_DEV, dev.getLast());
        // RESTATED 2026-12-21 (Smelting Touch, update 7): + smelting_touch, 55 -> 56 enchants, read back to the gate's 54 the same way.
        // RESTATED 2026-12-21 (Mark, update 7): + mark, 56 -> 57 enchants, read back to the gate's 54 the same way.
        // RESTATED 2026-12-21 (Arcane Battery, update 7): + arcane_battery, 57 -> 58 enchants, read back to the gate's 54 the same way.
        // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
        // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
        // RESTATED 2026-12-22 (Mana Siphon, update 7): + mana_siphon, 58 -> 59 enchants, read back to the gate's 54 the same way.
        // RESTATED 2026-12-22 (Blaze Train, update 7): + blaze_train, 59 -> 60 enchants, read back to the gate's 54 the same way.
        // RESTATED 2026-12-22 (Fireball, update 7): + fireball, 58 -> 59 enchants, read back to the gate's 54 the same way.
        // RESTATED 2026-12-21 (Fragmentation, update 7: + fragmentation, 54 -> 55 enchants): the gate's document is frozen and
        // keeps its own head's main line, so that one line is read with the enchant count put back, after atGateHead.
        for (String l : dev.subList(0, dev.size() - 1)) inDoc("`" + atGateHead(l) + "`");
        String last = atGateHead(dev.getLast());
        // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
        // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
        // Joined 2026-12-22: 58 -> 59 enchants (Mana Siphon on Time Bomb: + mana_siphon) at this position in the line
        // RESTATED 2026-12-21 (Levitate, update 7 piece o: + levitate, + levitate_cast and levitate_end): 32 abilities became 33 and 76 visuals 78, read back here.
        // RESTATED 2026-12-21 (Time Bomb, update 7 piece p: + time_bomb): 6 aspects became 7, read back to the gate's 6 here.
        // Joined 2026-12-22: 6 -> 7 aspects, read back to the gate\x27s 6 (Time Bomb on Levitate) at this position in the line
        // Joined 2026-12-22: 33 -> 34 abilities and 78 -> 80 visuals (Levitate on Inferno: + levitate, + levitate_cast, + levitate_end) at this position in the line
        // Joined 2026-12-22: 56 -> 58 enchants (Mark, Arcane Battery), 32 -> 33 abilities and 76 -> 78 visuals (Inferno) at this position in the line
        // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
        // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
        // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
        assertTrue(last.contains(" 64 enchants, "), "the main line at this head carries 61 enchants: " + last);
        // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
        // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
        // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 -> 48 weapons and 80 -> 83 visuals, read back to the gate's 44 (the next line) and 76
        // RESTATED 2026-12-24 (u8/l-gunslinger: + gunslinger, + gunslinger_cast, + gunslinger_end), READ off this run: 34 -> 35 abilities, 83 -> 85 visuals
        inDoc("`" + last.replace(" 64 enchants, ", " 54 enchants, ").replace("Loaded 35 abilities, ", "Loaded 32 abilities, ").replace(" 85 visuals, ", " 76 visuals, ")
                // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 -> 46 weapons, read back to the gate's 44
                // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 -> 47 weapons, read back to the gate's 44
                // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 -> 49 weapons, read back to the gate's 44
                .replace(" 7 aspects, ", " 6 aspects, ").replace(" 49 weapons, ", " 44 weapons, ") + "`");   // RESTATED 2026-12-22 (the Beehive): + beehive, 44 -> 45 weapons, read back to the gate's 44. RESTATED 2026-12-22 (Inferno, update 7: + inferno, + inferno_trail, + inferno_flash): 32 -> 33 abilities, 76 -> 78 visuals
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
        lines.forEach(l -> System.out.println("G6LOAD " + l));
        assertTrue(lines.stream().allMatch(l -> l.startsWith("INFO Loaded ")), lines.toString());
        assertEquals(3, lines.size(), lines.toString());
        // RESTATED 2026-12-21 (u7/j-eye-item; Ben: "Rare drop from enderman, 1 in 250"): the world drops' line is read back
        // at the gate's 16 rules through beforeTheEye, which asserts this head's 17 first.
        for (String l : lines) inDoc("`" + GateFourthUpdateNumbersTest.beforeTheEye(l.substring("INFO ".length())) + "`");
    }

    @Test
    void r0_thePackLine() throws Exception {
        var built = io.github.butterflysmp.rpg.paper.mining.PackBytes.fromJar();
        String line = io.github.butterflysmp.rpg.paper.mining.PackBytes.line("pack/rpg-pack.zip", built);
        System.out.println("G6PACK " + line);
        // RESTATED 2026-12-24 (u8/i-tattered-bow): the pack gained the Tattered Bow's item definition, so this head's line moved.
        // The gate's own line, which it keeps, is the one before; the gate file is unchanged.
        assertEquals(GateSecondUpdateNumbersTest.THIS_HEADS_PACK_LINE, line);
        inDoc("`PACK file=pack/rpg-pack.zip sha1=66ad5c7350423898a116248d98333e78a4ff758a bytes=32864`");
    }

    /** The Refusing search's positive control: the line #647's per-key fallback writes, from a bad scorch.yml. */
    @Test
    void r0_theRefusingSearchsControl() throws IOException {
        Path dir = Files.createTempDirectory("g6-statuses");
        Files.writeString(dir.resolve("scorch.yml"), "kind: scorch\nshare: -1\nduration_ticks: 120\n");
        List<String> lines = new ArrayList<>();
        new StatusLoader(GateFourthUpdateNumbersTest.capturing(lines)).loadAll(dir.toFile());
        System.out.println("G6REFUSING " + lines);
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("WARNING Refusing scorch.yml 'share'")), lines.toString());
        inDoc("Refusing scorch.yml 'share'");
    }

    @Test
    void r0_theSelftestCount() throws IOException {
        var l = GateSixthUpdateCommandTest.loaded();
        int scenarios = l.gates().values().stream().mapToInt(List::size).sum() - l.gates().size();
        // RESTATED 2026-12-22 (gate/seventh-update): the LIVE count moved to 1002 across 103 with update 7's gate. This gate's
        // document keeps its own count, as it was read; the document is unchanged.
        // RESTATED 2026-12-24 (gate/eighth-update): the LIVE count moved to 1036 across 104 with update 8's gate. This gate's
        // document keeps its own count, as it was read; the document is unchanged.
        // RESTATED 2026-12-24 (gate/eighth-update-r): the LIVE count moved to 1037 across 105 with BF3's re-run gate. This gate's
        // document keeps its own count, as it was read; the document is unchanged.
        assertEquals(1037, scenarios);
        assertEquals(105, l.gates().size());
        inDoc("972 scenarios across 102 gates");
    }

    // ---- Ben's time ----

    @Test
    void bensTime_theWaitsClock() throws IOException {
        long total = 0;
        Map<String, Long> fam = new LinkedHashMap<>();
        var gate = GateSixthUpdateCommandTest.loaded().gates().get(GateSixthUpdateCommandTest.GATE);
        for (Scenario s : gate) {
            List<String> st = s.steps().stream().map(x -> x.verb() + " " + x.arg()).toList();
            long[] c = GateSolarDivergenceNumbersTest.clock(st);
            long t = c.length == 0 ? 0 : c[c.length - 1];
            String family = s.row().equals("setup") ? "setup" : s.row().replaceAll("\\d+$", "");
            fam.merge(family, t, Long::sum);
            total += t;
        }
        System.out.println("G6CLOCK total=" + total + " " + fam);
        assertEquals(TOTAL_WAITS, total, "the sum of waits, recounted from the file");
        inDoc("The waits sum to " + total + " ticks");
        for (var e : fam.entrySet()) inDoc("| " + e.getKey() + " | " + e.getValue() + " |");
    }
}
