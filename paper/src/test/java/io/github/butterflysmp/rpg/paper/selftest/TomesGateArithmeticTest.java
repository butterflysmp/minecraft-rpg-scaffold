package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.accessory.RadiantPulse;
import io.github.butterflysmp.rpg.core.combat.stat.CombatantStats;
import io.github.butterflysmp.rpg.core.combat.stat.HealthChange;
import io.github.butterflysmp.rpg.core.mob.DimensionGearScore;
import io.github.butterflysmp.rpg.core.mob.MeleeSeed;
import io.github.butterflysmp.rpg.core.mob.MobDimension;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-tomes' figures, EXECUTED (S-1: nothing derived): the held lines, SAFETY's terms, the wolf's wound and every heal
 * a row predicts, the table's replies, and THE LANDING at every range the Blink can have. On the SHIPPED content.
 */
class TomesGateArithmeticTest {

    static EnchantRegistry r() {
        return ManaNecklaceContentTestAccess.shippedEnchants();
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    static List<String> styled(List<Component> lore) {
        List<String> out = new ArrayList<>();
        for (Component c : lore) out.add(SelfTestLines.styled(c));
        return out;
    }

    // ---- TB1: the Blink Tome's HELD line at mint ----

    @Test
    void tb1_theHeldLine_atMint() {
        AccessoryDefinition tome = ManaNecklaceContentTestAccess.shippedAccessory("blink_tome");
        assertEquals("\"Blink Tome\" [blue]", SelfTestLines.styled(WeaponItems.displayName(tome.displayName(), tome.rarity())));
        // The frozen gate row predicted the lines before the seat's T1 to T4 and O3 (2026-12-12): the block's lines gold,
        // the modifiers' own lines, "Mage class accessory" and "Rare Accessory". The gate is not edited; the code now prints:
        assertEquals(List.of("\"Blink I\" [yellow]", "\"\" []", "\"Blink Passive\" [gold, yellow]",
                        "\"When a hostile mob targeting you comes within 5 blocks,\" [gray]",
                        "\"you teleport up to 16 blocks to safety and turn invisible for 6s.\" [gray]",
                        "\"Casting or attacking ends the invisibility.\" [gray]", "\"Cooldown: 60.0s | Charges: 1\" [dark_gray]",
                        "\"\" []", "\"Rare Artifact\" [blue]"),   // 2026-12-20, Artifacts: was "Rare Mage Tome"
                styled(AccessoryLore.build(tome, GuaranteedEnchant.minted(tome.enchants()), r())));
    }

    static io.github.butterflysmp.rpg.core.enchant.EnchantState at(List<io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant> declared,
                                                                         int... levels) {
        io.github.butterflysmp.rpg.core.enchant.EnchantState s = GuaranteedEnchant.minted(declared);
        if (levels[0] > 1) s = s.withLevel(0, 0, levels[0]);
        for (int c = 1; c < levels.length; c++) if (levels[c] > 0) s = s.withLevel(c, 0, levels[c]).withActive(c, 0);
        return s;
    }

    /** TB4's HELD line: Blink I, Mirage III, Displacement III (the row's table clicks). */
    @Test
    void tb4_theHeldLine_blinkI_mirageIII_displacementIII() {
        AccessoryDefinition tome = ManaNecklaceContentTestAccess.shippedAccessory("blink_tome");
        // The frozen gate row predicted the lines before the seat's T1 to T4 and O3 (2026-12-12): the block's lines gold,
        // the modifiers' own lines, "Mage class accessory" and "Rare Accessory". The gate is not edited; the code now prints:
        assertEquals(List.of("\"Blink I\" [yellow]", "\"Mirage III\" [white]", "\"Displacement III\" [white]", "\"\" []",
                        "\"Blink Passive\" [gold, yellow]",
                        "\"When a hostile mob targeting you comes within 5 blocks,\" [gray]",
                        "\"you teleport up to 28 blocks to safety and turn invisible for 12s.\" [gray]",
                        "\"Casting or attacking ends the invisibility.\" [gray]", "\"Cooldown: 60.0s | Charges: 1\" [dark_gray]",
                        "\"\" []", "\"Rare Artifact\" [blue]"),   // 2026-12-20, Artifacts: was "Rare Mage Tome"
                styled(AccessoryLore.build(tome, at(tome.enchants(), 1, 3, 3), r())));
    }

    /** TH5's HELD line: every column at III (the row's table clicks). */
    @Test
    void th5_theHeldLine_allIII() {
        AccessoryDefinition tome = ManaNecklaceContentTestAccess.shippedAccessory("healing_tome");
        // The frozen gate row predicted the lines before the seat's T1 to T4 and O3 (2026-12-12): the block's lines gold,
        // the modifiers' own lines, "Mage class accessory" and "Rare Accessory". The gate is not edited; the code now prints:
        assertEquals(List.of("\"Radiant Pulse III\" [yellow]", "\"Pulsar III\" [white]", "\"Overflow III\" [white]",
                        "\"Refund III\" [white]", "\"\" []", "\"Radiant Pulse Passive\" [gold, yellow]",
                        "\"Heals allies within 8 blocks for 45\" [gray]", "\"and heals you for 60.\" [gray]",
                        "\"Cooldown: 9.0s\" [dark_gray]", "\"\" []", "\"Rare Artifact\" [blue]"),   // 2026-12-20, Artifacts: was "Rare Mage Tome"
                styled(AccessoryLore.build(tome, at(tome.enchants(), 3, 3, 3, 3), r())));
    }

    // ---- SAFETY ----

    /**
     * S-1, the Blink's trigger: a zombie summoned WITH its AI by the NBT form holds no weapon (READ: SummonCommand skips
     * finalizeSpawn), and with movement_speed 0 never moves; its melee box touches at 1.428 (READ: Mob.DEFAULT_ATTACK_REACH,
     * sqrt(2.04f) - 0.6f, both 0.6 wide), and it stands 3 east. A hit it could land would be priced at its SEEDED attack
     * (READ: MobNameplateManager seeds MobScaling.attackDamage(MeleeSeed.attack(base, main hand)), base the attribute's)
     * with base 0: 0.000. Two guards, each executed.
     */
    @Test
    void safety_theBlinksTrigger_cannotReach_andWouldDeal0() {
        double contact = 0.3 + (Math.sqrt(2.04f) - 0.6f) + 0.3;
        assertEquals("1.428", f(contact));
        assertTrue(3.0 > contact);
        int overworld = DimensionGearScore.of(MobDimension.OVERWORLD, 200.0);
        assertEquals(100, overworld, "READ: every overworld mob rolls 100, the pad's worst and only (S-3)");
        double seeded = MobScaling.attackDamage(MeleeSeed.attack(0.0, List.of()).attack(), false, true, overworld);
        assertEquals("0.000", f(seeded));
    }

    /** S-1: the ONE wound to him, TH4's /rpg damage 15 (RpgCommand.damageSelf: stats.damage(id, 15, id, true)). */
    @Test
    void safety_theOneWound_15() {
        List<HealthChange> changes = new ArrayList<>();
        CombatantStats stats = new CombatantStats(changes::add);
        UUID him = UUID.randomUUID();
        stats.register(him, CombatantStats.DEFAULT_PLAYER_BASE, true);
        stats.damage(him, 15, him, true);
        assertEquals("before=15.000 after=15.000", "before=" + f(changes.getLast().beforeDefense()) + " after="
                + f(changes.getLast().amount()));
        assertEquals("85.000/100.000", f(stats.current(him)) + "/" + f(stats.max(him)));
    }

    // ---- THE WOLF ----

    /**
     * The wolf's WOUND, an executed term though it is not his health (the seat's F2): the NoAI zombie with attack_damage 10
     * hits it by `damage … mob_attack by`, an ENTITY_ATTACK on a summon, priced at the dealer's seeded attack (READ:
     * RpgListeners.onSummonDamaged → SummonHitPrice.of(melee=true) = seeded), 5 x 10 x 100/100; on a wolf of 100
     * (bone_whistle_wolf.yml health 100 x score 100/100, READ: SummonStore.Summon.cast) with defence 0. THE 100 IS THE GATE'S,
     * FROZEN (2026-12-08): the file read 100 when GATE-tomes was read; Ben moved it to 160 that day. Today's is
     * RideWolfNumbersTest's.
     */
    @Test
    void theWolf_100_woundedTo50() {
        assertEquals(100.0, GearScore.scaledDamage(100, 100), "the wolf's max at the whistle's score 100");
        double hit = io.github.butterflysmp.rpg.core.summon.SummonHitPrice.of(true,
                MobScaling.attackDamage(MeleeSeed.attack(10.0, List.of()).attack(), false, true, 100), 1.0, null);
        assertEquals("50.000", f(hit));
        CombatantStats stats = new CombatantStats();
        UUID wolf = UUID.randomUUID();
        stats.register(wolf, 100.0, false);
        stats.damage(wolf, hit, UUID.randomUUID(), false);
        assertEquals("50.000/100.000", f(stats.current(wolf)) + "/" + f(stats.max(wolf)));
    }

    private static RadiantPulse.Decision pulse(RadiantPulse.Terms t, double hisHealth, double hisMax, double wolf) {
        UUID him = UUID.nameUUIDFromBytes("him".getBytes());
        UUID hisWolf = UUID.nameUUIDFromBytes("wolf".getBytes());
        // A5 (2026-12-02): the real rule with NO party: him and HIS wolf (a summon is its owner), nobody else.
        var noParty = io.github.butterflysmp.rpg.core.party.Allegiance.of(
                new io.github.butterflysmp.rpg.core.party.PartyBook(() -> 0, n -> 0, c -> { }),
                id -> id.equals(hisWolf) ? java.util.Optional.of(him) : java.util.Optional.empty());
        return RadiantPulse.decide(t, 8, him, "world", new Vec3(0, 1, 0), noParty, List.of(
                new RadiantPulse.Candidate(him, "Ben", RadiantPulse.Kind.PLAYER, "world", new Vec3(0, 1, 0), true, false,
                        hisHealth, hisMax),
                new RadiantPulse.Candidate(UUID.nameUUIDFromBytes("wolf".getBytes()), "Ben's Wolf", RadiantPulse.Kind.SUMMON,
                        "world", new Vec3(1, 1, 1), true, false, wolf, 100)));
    }

    /** Every heal a row predicts, through the real decision, from the wound above and the max raises. */
    @Test
    void theHeals_rowByRow() {
        // TH3: level I, the wolf at 50, he full: 10 to the wolf, nothing to him.
        RadiantPulse.Decision th3 = pulse(new RadiantPulse.Terms(240, 10, 10), 100, 100, 50);
        assertEquals(List.of("summon 10.000 50.000->60.000"), heals(th3));
        // TH5: all III, the wolf at 50, he 100 of 140 (a max raise) plus up to 12 regen payments: the wolf 45, he filled.
        for (double b : new double[] {100.0, 102.4}) {
            RadiantPulse.Decision th5 = pulse(new RadiantPulse.Terms(180, 45, 60), b, 140, 50);
            assertEquals(List.of("self " + f(140 - b) + " " + f(b) + "->140.000", "summon 45.000 50.000->95.000"), heals(th5));
        }
        assertEquals(List.of("summon 5.000 95.000->100.000"), heals(pulse(new RadiantPulse.Terms(180, 45, 60), 140, 140, 95)),
                "TH5's second fire: the wolf topped up, he full");
        // TH6a, TH6b, TH6c.
        assertEquals(List.of("summon 10.000 50.000->60.000"), heals(pulse(new RadiantPulse.Terms(220, 10, 10), 100, 100, 50)));
        assertEquals(List.of("summon 10.000 60.000->70.000"), heals(pulse(new RadiantPulse.Terms(220, 10, 10), 100, 100, 60)));
        assertEquals(List.of("summon 15.000 50.000->65.000"), heals(pulse(new RadiantPulse.Terms(240, 15, 15), 100, 100, 50)));
        for (double b : new double[] {100.0, 102.6}) {
            assertEquals(List.of("self 15.000 " + f(b) + "->" + f(b + 15), "summon 10.000 50.000->60.000"),
                    heals(pulse(new RadiantPulse.Terms(240, 10, 15), b, 120, 50)), "TH6c at " + b);
        }
    }

    private static List<String> heals(RadiantPulse.Decision d) {
        return d.heals().stream().map(h -> h.kind().token() + " " + f(h.amount()) + " " + f(h.before()) + "->" + f(h.after()))
                .toList();
    }

    // ---- THE TABLE'S REPLIES ----

    @Test
    void theTablesReplies_effectText() {
        EnchantRegistry r = r();
        record Want(String id, int level, String text) {}
        for (Want w : List.of(new Want("radiant_pulse", 1, "Heals allies within 8 blocks for 10 every 12s"),
                new Want("pulsar", 2, "-2s Radiant Pulse cooldown"), new Want("overflow", 2, "+10 Radiant Pulse healing"),
                new Want("overflow", 3, "+15 Radiant Pulse healing"), new Want("refund", 2, "+10 Radiant Pulse self-heal"),
                new Want("refund", 3, "+15 Radiant Pulse self-heal"), new Want("blink", 1, "1 charge, back 60s after use"),
                new Want("mirage", 1, "+2s Blink invisibility"), new Want("mirage", 2, "+4s Blink invisibility"),
                new Want("blink_range", 1, "+4 blocks Blink range"), new Want("blink_range", 2, "+8 blocks Blink range"),
                new Want("radiant_pulse", 2, "Heals allies within 8 blocks for 20 every 12s"),
                new Want("radiant_pulse", 3, "Heals allies within 8 blocks for 30 every 12s"),
                new Want("pulsar", 1, "-1s Radiant Pulse cooldown"), new Want("pulsar", 3, "-3s Radiant Pulse cooldown"),
                new Want("overflow", 1, "+5 Radiant Pulse healing"), new Want("refund", 1, "+5 Radiant Pulse self-heal"),
                new Want("blink", 2, "2 charges, each back 60s after use"), new Want("blink", 3, "3 charges, each back 60s after use"),
                new Want("mirage", 3, "+6s Blink invisibility"), new Want("blink_range", 3, "+12 blocks Blink range"))) {
            assertEquals(w.text(), EnchantEffectLine.bare(r.find(w.id()).orElseThrow(), w.level(), GearClass.ACCESSORY), w.toString());
            // The REPLY's own expression (EnchantMenu.feedbackFor): EnchantEffectLine.of, the class the table's lineClass gives.
            var def = r.find(w.id()).orElseThrow();
            assertEquals(" (" + w.text() + ")", EnchantEffectLine.of(def, w.level(),
                    io.github.butterflysmp.rpg.paper.menu.AccessoryTable.lineClass(GearClass.ACCESSORY, def), id -> java.util.Optional.empty()),
                    "the reply's suffix, " + w);
        }
    }

    // ---- AREA REACH (the seat's D1 and D3: every reach inside the preflighted box AND the pad's interior) ----

    static org.bukkit.configuration.file.YamlConfiguration content(String path) {
        return org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                java.nio.file.Path.of("src", "main", "resources", "content", path).toFile());
    }

    /** Smolder's last front ends this many ticks after the cast: (count - 1) x interval + travel, from smolder.yml. */
    static int smolderLastFrontTicks() {
        var y = content("abilities/smolder.yml");
        return (y.getInt("cast.count") - 1) * y.getInt("cast.interval_ticks") + y.getInt("cast.travel_ticks");
    }

    /** From his feet, the frame of the coordinate table: the interior x -2.5..45.5, z -13.5..13.5; the preflight the same. */
    static boolean insideBothBoxes(double cx, double cz, double r) {
        double[] interior = {-2.5, 45.5, -13.5, 13.5};
        double[] preflight = {-2 - 0.5, 45 + 0.5, -13 - 0.5, 13 + 0.5};   // "-2 -13 45 13": whole blocks from his feet block
        for (double[] b : List.of(interior, preflight)) {
            if (cx - r < b[0] || cx + r > b[1] || cz - r < b[2] || cz + r > b[3]) return false;
        }
        return true;
    }

    @Test
    void areaReach_everyCastAndPulseCentredOnGOrTheStand_isInsideBothBoxes() {
        assertEquals(105, smolderLastFrontTicks(), "4 pulses, 30 apart, 15 of travel");
        double smolder = content("abilities/smolder.yml").getDouble("cast.radius");
        double pulse = content("enchants/radiant_pulse.yml").getDouble("radiant_pulse.radius");
        double trigger = content("enchants/blink.yml").getDouble("blink.trigger_radius");
        double clear = content("enchants/blink.yml").getDouble("blink.clear_radius");
        assertEquals(List.of(12.0, 8.0, 5.0, 5.0), List.of(smolder, pulse, trigger, clear), "the shipped radii");
        // TB5's accepted Smolder at G = (10, 0): x -2..22, z -12..12.
        assertTrue(insideBothBoxes(10, 0, smolder), "Smolder at G");
        assertFalse(insideBothBoxes(0, 0, smolder), "control: Smolder at F reaches x -12");
        // The trigger zombie at (23, 0) is 13 from G: outside the 12.
        assertTrue(Math.hypot(23 - 10, 0) > smolder, "the trigger zombie is outside the rings");
        // The pulse's 8 at G (TH rows): x 2..18, z -8..8. At F it would reach x -8 (the control: why the rows move).
        assertTrue(insideBothBoxes(10, 0, pulse), "Radiant Pulse at G");
        assertFalse(insideBothBoxes(0, 0, pulse), "control: the pulse at F reaches x -8");
        // The Blink's trigger 5 at (20, 0) (TB2 to TB6, before a blink) and at G (TB1).
        assertTrue(insideBothBoxes(20, 0, trigger) && insideBothBoxes(10, 0, trigger), "the trigger at (20, 0) and at G");
        assertFalse(insideBothBoxes(0, 0, trigger), "control: the trigger at F reaches x -5");
    }

    /**
     * THE REACH THAT IS NOT INSIDE, STATED (for the seat): the Blink's trigger check after a landing, and its clear check
     * around each spot the search weighs, are centred on pad floor cells up to the interior's edge, so they read up to 5
     * past it. Both only READ hostile mobs (one refuses a spot, the other needs a mob already targeting him); neither acts
     * on anything. The figure, executed over the range-28 search's own spots.
     */
    @Test
    void areaReach_theBlinksChecksAroundALanding_reachPastThePad() {
        Blinks.Search s = Blinks.search(atRange(28), FROM, PROVED, List.of(TRIGGER));
        double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (Blinks.Spot sp : s.safe()) {
            minX = Math.min(minX, sp.x()); maxX = Math.max(maxX, sp.x());
            minZ = Math.min(minZ, sp.z()); maxZ = Math.max(maxZ, sp.z());
        }
        double r = content("enchants/blink.yml").getDouble("blink.clear_radius");
        assertEquals("spots x -2..45 z -13..13; reach x -7..50 z -18..18",
                String.format(Locale.ROOT, "spots x %.0f..%.0f z %.0f..%.0f; reach x %.0f..%.0f z %.0f..%.0f",
                        minX, maxX, minZ, maxZ, minX - r, maxX + r, minZ - r, maxZ + r));
        assertFalse(insideBothBoxes(minX, minZ, r), "not inside: stated, not hidden");
    }

    // ---- THE LANDING ----

    /** His feet at every blink row's stand point, in the pad's frame (y 0 the floor): (20, 1, 0) from the stand. */
    static final Vec3 FROM = new Vec3(20.5, 1, 0.5);
    /** The trigger, three east of him. */
    static final Vec3 TRIGGER = new Vec3(23.5, 1, 0.5);
    /** The PREFLIGHT's box (whole blocks from the stand), the interior. */
    static final int[] BOX = {-2, -13, 45, 13};
    /** The PREFLIGHT_VOID's box and heights, from his feet block (pad dy = feet dy + 1). */
    static final int[] VOID = {-8, -28, 48, 28, -3, 1};

    /**
     * THE GROUND AS THE RUN HAS PROVED IT: the pad's own cells; OUTSIDE its footprint, every floor at the heights the void
     * preflight reads is NOT solid (it ends the run otherwise); everything else outside, and below the pad, at its WORST
     * (a safe floor and a clear body at once), so nothing beyond what was read is assumed.
     */
    static final Blinks.Ground PROVED = new Blinks.Ground() {
        @Override public boolean loaded(int x, int z) {
            return true;
        }

        @Override public boolean insideBorder(int x, int z) {
            return true;
        }

        @Override public Blinks.Floor floor(int x, int y, int z) {
            if (SelfTestVoid.outsideFootprint(x, z) && x >= VOID[0] && x <= VOID[2] && z >= VOID[1] && z <= VOID[3]
                    && y - 1 >= VOID[4] && y - 1 <= VOID[5]) {
                return Blinks.Floor.NOT_SOLID;                       // read by PREFLIGHT_VOID
            }
            SelfTestPadShape.Kind k = SelfTestPadShape.kindAt(x, y, z);
            if (k == null) return Blinks.Floor.SAFE;                  // the worst
            return k == SelfTestPadShape.Kind.AIR ? Blinks.Floor.NOT_SOLID : Blinks.Floor.SAFE;
        }

        @Override public Blinks.Body body(int x, int y, int z) {
            SelfTestPadShape.Kind k = SelfTestPadShape.kindAt(x, y, z);
            if (k == null) return Blinks.Body.CLEAR;                  // the worst
            return k == SelfTestPadShape.Kind.AIR ? Blinks.Body.CLEAR : Blinks.Body.SOLID;
        }
    };

    static Blinks.Terms atRange(int range) {
        return new Blinks.Terms(5, range, 5, 120, 1200, 1);
    }

    /** The BLINK line's safe= at each range, EXECUTED (by this test at ranges 16, 20, 24, 28). */
    static final int[] SAFE_AT = {662, 910, 1124, 1213};

    @Test
    void landing_everySpotAtEveryRange_isOnThePadsInteriorFloor_insideTheBox() {
        int[] ranges = {16, 20, 24, 28};
        int[] counts = new int[ranges.length];
        for (int i = 0; i < ranges.length; i++) {
            Blinks.Search s = Blinks.search(atRange(ranges[i]), FROM, PROVED, List.of(TRIGGER));
            assertFalse(s.safe().isEmpty(), "range " + ranges[i] + ": somewhere to land");
            for (Blinks.Spot sp : s.safe()) {
                assertTrue(SelfTestPadShape.inInterior(sp.x(), sp.z()), "range " + ranges[i] + ": " + sp + " not in the interior");
                assertEquals(1, sp.y(), "range " + ranges[i] + ": " + sp + " not on the floor");
                assertTrue(sp.x() >= BOX[0] && sp.x() <= BOX[2] && sp.z() >= BOX[1] && sp.z() <= BOX[3], sp + " outside the box");
                assertTrue(sp.feet().distanceSquared(TRIGGER) > 25, sp + " within 5 of the trigger");
            }
            counts[i] = s.safe().size();
        }
        assertEquals(java.util.Arrays.toString(SAFE_AT), java.util.Arrays.toString(counts),
                "the BLINK line's safe= at ranges 16, 20, 24, 28");
    }

    /** The void box holds every column the search can read at range 28 from (20, 0) that lies outside the footprint. */
    @Test
    void landing_theVoidBoxCoversTheWholeDiscAt28() {
        int r = 28;
        int outside = 0;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (dx * dx + dz * dz > r * r) continue;
            int x = 20 + dx;
            int z = dz;
            if (!SelfTestVoid.outsideFootprint(x, z)) continue;
            outside++;
            assertTrue(x >= VOID[0] && x <= VOID[2] && z >= VOID[1] && z <= VOID[3], "column " + x + " " + z);
        }
        assertTrue(outside > 0, "control: the disc at 28 does reach past the rim");
    }

    /**
     * THE CONTROL: without the void preflight (every cell outside at its worst) the same decision DOES offer spots off the
     * pad at range 28, so the preflight is what closes it, not the model.
     */
    @Test
    void landing_theControl_withoutTheVoidReadSpotsOffThePadAreChoosable() {
        Blinks.Ground worst = new Blinks.Ground() {
            @Override public boolean loaded(int x, int z) { return true; }
            @Override public boolean insideBorder(int x, int z) { return true; }
            @Override public Blinks.Floor floor(int x, int y, int z) {
                SelfTestPadShape.Kind k = SelfTestPadShape.kindAt(x, y, z);
                if (k == null) return Blinks.Floor.SAFE;
                return k == SelfTestPadShape.Kind.AIR ? Blinks.Floor.NOT_SOLID : Blinks.Floor.SAFE;
            }
            @Override public Blinks.Body body(int x, int y, int z) {
                SelfTestPadShape.Kind k = SelfTestPadShape.kindAt(x, y, z);
                if (k == null) return Blinks.Body.CLEAR;
                return k == SelfTestPadShape.Kind.AIR ? Blinks.Body.CLEAR : Blinks.Body.SOLID;
            }
        };
        long off = Blinks.search(atRange(28), FROM, worst, List.of(TRIGGER)).safe().stream()
                .filter(sp -> !SelfTestPadShape.inInterior(sp.x(), sp.z())).count();
        assertTrue(off > 0, "control: off-pad spots exist without the read");
    }
}
