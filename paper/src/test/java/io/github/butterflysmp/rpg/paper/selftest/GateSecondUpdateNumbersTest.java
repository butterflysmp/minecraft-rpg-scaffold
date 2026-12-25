package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.AttackCharge;
import io.github.butterflysmp.rpg.core.combat.Crit;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.combat.SpearCharge;
import io.github.butterflysmp.rpg.core.enchant.BaseDamageEnchants;
import io.github.butterflysmp.rpg.core.enchant.EnchantCurve;
import io.github.butterflysmp.rpg.core.enchant.Unbreaking;
import io.github.butterflysmp.rpg.core.hud.CooldownLine;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.progression.LevelBonus;
import io.github.butterflysmp.rpg.core.progression.PlayerLevel;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.GearScoreBand;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.AccessoryLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import io.github.butterflysmp.rpg.paper.weapon.SlingshotItems;
import io.github.butterflysmp.rpg.paper.weapon.WeaponDurability;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-second-update's numbers (the seat's brief and its Amendment 1, 2026-12-15), EXECUTED on the shipped content and
 * the scenario file's own waits. Every figure the gate document predicts is asserted here and quoted from here; the
 * WORLDDROP lines are executed in {@code WorldDropForceTest} (their writer is package-private to {@code loot}).
 *
 * <p>Every weapon hit has TWO allowed readings (the brief): the plain figure with {@code crit=false}, or the crit's with
 * {@code crit=true}. Each is computed by the crit rule's own code at his chance, 0.20 (base and level 50's), with a draw
 * that misses and one that lands.
 */
class GateSecondUpdateNumbersTest {

    /** His lifetime XP, READ from his dev profile (run/plugins/Rpg/players/b6ae27e9-...json, SHA-256 19021c24...), 2026-12-15. */
    static final long HIS_LIFETIME_XP = 712_580L;

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger quiet() {
        Logger log = Logger.getLogger("GateSecondUpdateNumbersTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    private static WeaponRegistry weapons() {
        return new WeaponLoader(quiet()).loadAll(CONTENT.resolve("weapons").toFile());
    }

    private static WeaponDefinition weapon(String id) {
        return weapons().find(id).orElseThrow(() -> new AssertionError("no shipped weapon " + id));
    }

    /** The elements the shipped enchants name (GildedWeaponsContentTest's set). */
    private static final java.util.Set<String> ELEMENTS = java.util.Set.of("fire", "kinetic", "nature", "undead", "void", "water",
            "wither");

    /** The shipped enchants, loaded WITH the shipped weapons, as the server loads them (ManaNecklaceContentTest's chain). */
    private static io.github.butterflysmp.rpg.paper.content.EnchantRegistry enchants() {
        List<String> lines = new ArrayList<>();
        var registry = EnchantLoader.withWeapons(capturing(lines), ELEMENTS::contains, weapons()::find, false).withTools(io.github.butterflysmp.rpg.paper.content.ShippedTools.ids())
                .loadAll(CONTENT.resolve("enchants").toFile());
        assertTrue(lines.stream().noneMatch(l -> l.contains("Skipping")), "every shipped enchant loads: " + lines);
        return registry;
    }

    private static Logger capturing(List<String> lines) {
        Logger log = quiet();
        log.addHandler(new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord r) { lines.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return log;
    }

    private static EnchantDefinition enchant(String id) {
        return enchants().find(id)
                .orElseThrow(() -> new AssertionError("no shipped enchant " + id));
    }

    private static AccessoryDefinition accessory(String id) {
        List<String> lines = new ArrayList<>();
        var registry = new AccessoryLoader(capturing(lines), 100.0, enchants()::find)
                .loadAll(CONTENT.resolve("accessories").toFile(), taken -> false);
        assertTrue(lines.stream().noneMatch(l -> l.contains("Skipping")), "every shipped accessory loads: " + lines);
        return registry.find(id)
                .orElseThrow(() -> new AssertionError("no shipped accessory " + id));
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    /** His crit chance at level 50: the base and his level's. */
    private static double chance() {
        return Crit.BASE_CHANCE + LevelBonus.at(PlayerLevel.levelFor(HIS_LIFETIME_XP)).critChance();
    }

    /** The two allowed PLAYERHIT sent= figures for a hit of this base at this scale: [no crit, crit]. */
    static List<String> twoReadings(double hitBase, double scale) {
        double miss = Crit.multiplier(chance(), Crit.BASE_DAMAGE, Math.nextDown(1.0));
        double land = Crit.multiplier(chance(), Crit.BASE_DAMAGE, 0.0);
        return List.of(f(HitDamage.dealt(hitBase, scale, miss)), f(HitDamage.dealt(hitBase, scale, land)));
    }

    /** A weapon hit at full charge: the item term, no enchant percent, no class term (accessories cleared). */
    static List<String> hit(double itemTerm) {
        return twoReadings(HitDamage.hitBase(itemTerm, 0, 0), AttackCharge.scale(AttackCharge.FULL_CHARGE));
    }

    /** A row's clock: each step's tick from the row's first step matching {@code zeroStep}, by the file's own waits. */
    static List<Long> ticksOf(String row, String zeroStep, String step) {
        List<String> st = GateSecondUpdateCommandTest.steps(row);
        long t = 0;
        long[] at = new long[st.size()];
        for (int i = 0; i < st.size(); i++) {
            if (st.get(i).startsWith("WAIT ")) t += Long.parseLong(st.get(i).substring(5).trim());
            at[i] = t;
        }
        long zero = at[st.indexOf(zeroStep)];
        List<Long> out = new ArrayList<>();
        for (int i = 0; i < st.size(); i++) if (st.get(i).equals(step)) out.add(at[i] - zero);
        return out;
    }

    // ------------------------------------------------------------------------------------------------ PART A

    /**
     * A1, A3: THE LINES A DEV BOOT LOGS, through LiveLoadedLinesTest's own boot of the shipped content with the dev flag
     * ON (its {@code boot} is private, so it is reached by reflection: the same walk, not a copy of it). CC'S CALL.
     */
    @SuppressWarnings("unchecked")
    static List<String> devOnLoadedLines() throws Exception {
        Class<?> test = Class.forName("io.github.butterflysmp.rpg.paper.content.LiveLoadedLinesTest");
        var boot = test.getDeclaredMethod("boot", boolean.class);
        boot.setAccessible(true);
        Object b = boot.invoke(null, true);
        var lines = b.getClass().getDeclaredMethod("loadedLines");
        lines.setAccessible(true);
        var warnings = b.getClass().getDeclaredMethod("warnings");
        warnings.setAccessible(true);
        assertEquals(List.of(), warnings.invoke(b), "a dev boot of the shipped content warns about nothing");
        return (List<String>) lines.invoke(b);
    }

    /**
     * A1's main Loaded line on a dev boot, EXECUTED 2026-12-15 (printed by this test's first run). 2026-12-15 (Solar
     * Divergence part 3, S4): 34 abilities became 35, solar_divergence, on this branch; the gate boots its own branch's
     * head, where it is still 34. Was "Loaded 34 abilities, ...".
     */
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
    /**
     * RN1: on a dev boot the loot line names the dev table. RESTATED 2026-12-18 (F11, the reward): this head's tail lists
     * the first real source before the dev one; was "; 1 sources [dev_example_not_a_drop]", which is the gate's own
     * figure, {@link #GATE_SECOND_UPDATE_OWN_HEAD_LOOT_DEV_TAIL}.
     */
    static final String LOOT_DEV_TAIL = "; 2 sources [dragon_fight, dev_example_not_a_drop]";

    /**
     * THE LOOT TAIL GATE-second-update's A1 READ ON ITS OWN HEAD, FROZEN with the gate: asserted ONLY against the gate's
     * document. SPLIT 2026-12-18 (F11): this head's is {@link #LOOT_DEV_TAIL}.
     */
    static final String GATE_SECOND_UPDATE_OWN_HEAD_LOOT_DEV_TAIL = "; 1 sources [dev_example_not_a_drop]";

    @Test
    void a1_theGatesOwnLootTailStaysInItsDocument() throws Exception {
        assertTrue(GateSecondUpdateCommandTest.doc().contains("`" + GATE_SECOND_UPDATE_OWN_HEAD_LOOT_DEV_TAIL + "`"),
                "the gate's document keeps its own head's loot tail");
    }

    /**
     * A1, A3: the dev boot's lines are LiveLoadedLinesTest.LIVE_LINES with exactly two lines moved by the flag (the six
     * dev accessories in the main line; the dev loot table in the loot line) and every other line, the punch's and the
     * spear charge's included, EQUAL. The control: the two differ.
     */
    @Test
    void a1_a3_theDevOnLoadedLines() throws Exception {
        List<String> dev = devOnLoadedLines();
        var field = Class.forName("io.github.butterflysmp.rpg.paper.content.LiveLoadedLinesTest").getDeclaredField("LIVE_LINES");
        field.setAccessible(true);
        @SuppressWarnings("unchecked") List<String> live = (List<String>) field.get(null);
        assertEquals(live.size(), dev.size());
        List<Integer> moved = new ArrayList<>();
        for (int i = 0; i < live.size(); i++) if (!live.get(i).equals(dev.get(i))) moved.add(i);
        assertEquals(2, moved.size(), "two lines moved: " + moved);
        assertEquals(MAIN_DEV, dev.getLast());
        assertTrue(live.getLast().contains(", 4 accessories, "), "control: the live line has 4");
        String loot = dev.stream().filter(l -> l.startsWith("Loaded loot 'cascade'")).findFirst().orElseThrow();
        assertTrue(loot.endsWith(LOOT_DEV_TAIL), loot);
        assertTrue(dev.contains("Loaded punch: 5.00 of our damage, flat, on a mob hit with no weapon of ours in hand"));
        assertTrue(dev.contains("Loaded spear charge: one full-bar jab at 6.00 blocks a second of closing speed, never more"
                + " than 3.00 jabs; one jab on a part of a multi-part body"));
    }

    /**
     * THE ONE HOME OF THIS HEAD'S PACK LINE (Update 6 tidy, T1, 2026-12-20). Until then the whole line was written out in
     * five gate numbers tests (this one, Solar Divergence's and the third, fourth and fifth updates'), so a pack change
     * restated six places. The sha1 has one home, {@code GildedWeaponsContentTest.PACK_SHA1}, with its history; the byte
     * count's home is here. Each of the five still compares the line {@code PackBytes} builds against this exact text.
     */
    static final String THIS_HEADS_PACK_LINE = "PACK file=pack/rpg-pack.zip sha1="
            // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): the pack gained bow/tattered_bow.json: 32864 -> 33263 bytes, READ off this run
            + io.github.butterflysmp.rpg.paper.content.GildedWeaponsContentTest.PACK_SHA1 + " bytes=33263";

    /** A2: the pack this head serves, as PackBytes builds it from the jar's own resourcepack files. */
    @Test
    void a2_thePackLine() {
        var built = io.github.butterflysmp.rpg.paper.mining.PackBytes.fromJar();
        // RESTATED 2026-12-20 (the Blast Fungus item piece; Ben: "I also have a texture for it"): the pack gained his
        // Blast Fungus picture, its model and item definition. The gate read sha1=382ea14fc7708d369098c1f8b902b1c74f0febef
        // bytes=31826; the gate file is unchanged.
        assertEquals(GateSecondUpdateNumbersTest.THIS_HEADS_PACK_LINE,
                io.github.butterflysmp.rpg.paper.mining.PackBytes.line("pack/rpg-pack.zip", built));
    }

    // ------------------------------------------------------------------------------------------------ him

    @Test
    void hisLevelIs50_andHisCritChanceIs0_20() {
        assertEquals(50, PlayerLevel.levelFor(HIS_LIFETIME_XP));
        assertEquals(0.20, chance(), 1e-12);
        assertTrue(Crit.crits(chance(), 0.1999) && !Crit.crits(chance(), 0.20), "control: the chance is 0.20");
    }

    // ------------------------------------------------------------------------------------------------ HS1, PI1

    /** HS1: the crossbow's 37 and Heavy Shots III's 12, added before the score: (37 + 12) x 100/100 = 49, or 98. */
    @Test
    void hs1_heavyShotsIII_theBoltSends49_or98() {
        WeaponDefinition crossbow = weapon("crossbow");
        assertEquals(37.0, crossbow.attackDamage(), 0.0);
        EnchantDefinition heavy = enchant("heavy_shots");
        assertTrue(heavy.weapons().contains("crossbow"), "it may sit on the crossbow");
        double bonus = EnchantCurve.valueAt(heavy.valueByLevel(), 3);
        assertEquals(12.0, bonus, 0.0);
        double base = BaseDamageEnchants.scaledBase(crossbow.attackDamage(), bonus, 100);
        assertEquals(List.of("49.000", "98.000"), hit(base));
        assertEquals(List.of("37.000", "74.000"), hit(BaseDamageEnchants.scaledBase(37, 0, 100)), "control: without it");
    }

    /**
     * PI1: Piercing I is one body AFTER the first, so two in all, each the crossbow's plain 37 (or 74): ONE crit roll per
     * cast, frozen in the caster's snapshot, so both bodies read the same crit. The third is untouched.
     */
    @Test
    void pi1_piercingI_twoBodies_each37_or74() {
        EnchantDefinition piercing = enchant("piercing");
        assertTrue(piercing.weapons().contains("crossbow"));
        assertEquals(1.0, EnchantCurve.valueAt(piercing.valueByLevel(), 1), 0.0, "bodies after the first");
        assertEquals(List.of("37.000", "74.000"), hit(BaseDamageEnchants.scaledBase(weapon("crossbow").attackDamage(), 0, 100)));
    }

    // ------------------------------------------------------------------------------------------------ SW1

    /**
     * SW1: the slingshot's own maximum 384; one shot with no Unbreaking (level 0 always consumes) wears 1. The dev command's
     * reply, in its own format: 384/384 (damage 0) before; after the shot, the command's own +1 reads damage 2. Damage 1
     * would mean the shot wore nothing.
     */
    /**
     * SW1's maximum AS THE GATE RAN IT, FROZEN: 384, the slingshot's authored max_damage from 2026-12-12 to 2026-12-19. It is
     * asserted only against the gate's own document, never against live content, because the gate is a record.
     */
    static final int SW1_GATE_MAXIMUM = 384;

    /**
     * THE SLINGSHOT'S LIVE MAXIMUM TODAY: 596, its rarity's (common). Ben, 2026-12-19: "We need to do a Durability Balance
     * across all items", "Common - 596". A re-run of SW1 on today's build would read 596, not the gate's 384.
     */
    static final int SW1_LIVE_MAXIMUM = 596;

    /** The split (2026-12-19): the frozen figure is the gate document's; the live one is today's content's. */
    @Test
    void sw1_theGatesFrozen384_andTheLive596() throws IOException {
        String gate = Files.readString(Path.of("..", "docs", "gates", "GATE-second-update.md"), StandardCharsets.UTF_8);
        assertTrue(gate.contains("`" + SW1_GATE_MAXIMUM + "/" + SW1_GATE_MAXIMUM + " uses left (damage 0)`"),
                "the gate's own SW1a reads the frozen figure");
        // RESTATED 2026-12-20 (unbreakable gear, update 6; Ben: "Make every weapon and armor item that uses durability
        // unbreakable. This does not include tools and the elytra"): the live slingshot has NO maximum now, so a re-run of
        // SW1 on today's build would read "slingshot has no durability -- it can never break." (RpgCommand's /rpg
        // durability), not 596. The gate's frozen 384 above is untouched; SW1_LIVE_MAXIMUM is the 2026-12-19 reading, kept.
        assertEquals(OptionalInt.empty(),
                GearItems.maximumAtMint(weapon("slingshot"), 0, io.github.butterflysmp.rpg.paper.content.ShippedDurability.TABLE),
                "the live slingshot: unbreakable, no maximum (was " + SW1_LIVE_MAXIMUM + " from 2026-12-19 to 2026-12-20)");
    }

    @Test
    void sw1_384_andOneShotWearsOne_theTwoReplies() throws IOException {
        int max = SW1_GATE_MAXIMUM;   // 2026-12-19: the frozen figure; the live one is sw1_theGatesFrozen384_andTheLive596's
        assertEquals(384, max);
        for (double roll : new double[] {0.0, 0.5, Math.nextDown(1.0)}) assertTrue(Unbreaking.consumes(0, roll));
        assertEquals(1, WeaponDurability.WEAR_PER_USE);
        String format = "%d/%d uses left (damage %d)%s";
        String rpg = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/command/RpgCommand.java"),
                StandardCharsets.UTF_8);
        assertTrue(rpg.contains("\"" + format + "\".formatted(\n") || rpg.contains("\"" + format + "\".formatted(\r\n"),
                "the command's own format");
        assertEquals("384/384 uses left (damage 0)", format.formatted(384, 384, Math.max(0 - 1, 0), ""), "repair 1 at 0");
        assertEquals("382/384 uses left (damage 2)", format.formatted(384 - 2, 384, 1 + 1, ""), "the shot's 1, the command's 1");
        assertEquals("383/384 uses left (damage 1)", format.formatted(384 - 1, 384, 0 + 1, ""), "the failure: no wear");
    }

    // ------------------------------------------------------------------------------------------------ CL1

    /**
     * CL1 (M2): the Lapis Beam's cooldown; the second press 2 ticks after the first, by the file's waits; what remains then
     * is held at most 10 (CooldownLine.holdTicks), and every remaining from 1 to the whole cooldown holds 1 to 10.
     */
    @Test
    void cl1_theHoldIsAtMost10_atEveryRemaining() {
        var beam = weapon("lapis_staff").trigger("right_click").orElseThrow().ability();
        assertEquals(16, beam.cooldownTicks());   // RESTATED 2026-12-23 (BEN: "...cooldown on the Lapis Staff from 1.2s to 0.8s"): was 24
        assertEquals(List.of(0L, 2L), ticksOf("CL1", "USE ", "USE "), "the two presses");
        assertEquals(10, CooldownLine.holdTicks(16 - 2), "at the second press: 14 remain, 10 held");   // RESTATED 2026-12-23 (BEN: "...cooldown on the Lapis Staff from 1.2s to 0.8s"): was 24 - 2, 22 remain
        for (int remaining = 1; remaining <= beam.cooldownTicks(); remaining++) {
            int held = CooldownLine.holdTicks(remaining);
            assertTrue(held >= 1 && held <= 10, remaining + " -> " + held);
        }
        assertTrue(ticksOf("CL1", "USE ", "WAIT 40").getFirst() >= 2, "the 40 after the second press reaches the end line");
    }

    // ------------------------------------------------------------------------------------------------ PB1

    @Test
    void pb1_theShippedNameIsPiglinBelt() {
        assertEquals("Piglin Belt", accessory("clump_of_gold").displayName());
        assertEquals("raw_gold", accessory("clump_of_gold").material().toLowerCase(Locale.ROOT));
    }

    // ------------------------------------------------------------------------------------------------ LT1 (M1)

    private static GearScore.Carried weaponAt(int score) {
        return new GearScore.Carried(GearScore.Kind.WEAPON, null, false, OptionalInt.of(score));
    }

    private static GearScore.Carried chestAt(int score) {
        return new GearScore.Carried(GearScore.Kind.ARMOR, ArmorSlot.CHEST, false, OptionalInt.of(score));
    }

    /** LT1's seats: the 400 sword and the 350 chestplate carried, armour and off hand empty: 150, the band 145..165. */
    @Test
    void lt1_theSeatsAre150_theBand145to165() {
        int[] seats = GearScore.bestFive(List.of(weaponAt(400), chestAt(350)));
        assertArrayEquals(new int[] {0, 350, 0, 0, 400}, seats);
        int avg = GearScore.averageOf(seats);
        assertEquals(150, avg);
        int lo = GearScore.roll(avg, GearScoreBand.SPREAD, GearScoreBand.SKEW, 0.0);
        int hi = GearScore.roll(avg, GearScoreBand.SPREAD, GearScoreBand.SKEW, Math.nextDown(1.0));
        assertEquals(145, lo);
        assertEquals(165, hi);
        assertEquals("Next drop rolls in: 145..165", "Next drop rolls in: " + lo + ".." + hi);
        assertTrue(lo > GearScore.ABSENT, "no knife in the band reads like an unstamped 100");
    }

    /**
     * M1: THE KNIFE CARRIES A SCORE AND THE NECKLACE DOES NOT, BY RULE, through the calls the mint makes:
     * {@code GearScore.carriesScore(GearItems.gearClassOf(def), declaredUnscored(def))}. {@code declaredUnscored} is
     * private; its one expression is restated here and pinned to the source exactly. The necklace's show line.
     */
    @Test
    void lt1_theKnifeCarriesAScore_theNecklaceDoesNot_byRuleA4() throws IOException {
        String src = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/weapon/GearScoreItems.java"),
                StandardCharsets.UTF_8);
        assertTrue(src.contains("if (!GearScore.carriesScore(GearItems.gearClassOf(definition), declaredUnscored(definition))) return;"));
        assertTrue(src.contains("return definition instanceof WeaponDefinition weapon && weapon.unscored();"));
        WeaponDefinition knife = weapon("soul_knife");
        AccessoryDefinition necklace = accessory("mana_necklace");
        boolean knifeUnscored = knife instanceof WeaponDefinition w && w.unscored();
        assertFalse(knifeUnscored);
        assertTrue(GearScore.carriesScore(GearItems.gearClassOf(knife), knifeUnscored), "the knife is stamped");
        assertFalse(GearScore.carriesScore(GearItems.gearClassOf(necklace), false), "the necklace is not: Ruling A4");
        assertEquals("Held: no stamp (reads 100)", "Held: " + "no stamp (reads " + GearScore.ABSENT + ")");
        assertEquals("iron_sword", knife.material());
        assertEquals("lapis_lazuli", necklace.material().toLowerCase(Locale.ROOT));
    }

    // ------------------------------------------------------------------------------------------------ LT2

    /** LT2: a staged skeleton (and stray) at score 100 holds 1000; the pre-wound of 990 leaves 10, under any sword hit. */
    @Test
    void lt2_1000_less990_is10_underTheSwordsHit() {
        double max = MobScaling.maxHealth(200, false, true, 100);
        assertEquals(1000.0, max, 0.0);
        assertEquals(10.0, max - 990, 0.0);
        double sword = HitDamage.hitBase(GearScore.scaledDamage(weapon("iron_sword").attackDamage(), 100), 0, 0);
        assertTrue(sword > max - 990, "the hit kills: " + sword);
        assertEquals("bone", weapon("bone_club").material(), "the club on the ground reads as bone");
    }

    // ------------------------------------------------------------------------------------------------ SJ1, SC1

    /** SJ1: the iron spear's full-bar jab at 100: 15, or 30. */
    @Test
    void sj1_theJabIs15_or30() {
        double jab = GearScore.scaledDamage(weapon("iron_spear").attackDamage(), 100);
        assertEquals(15.0, jab, 0.0);
        assertEquals(15.0, SpearCharge.amount(SpearCharge.Kind.JAB, 1.0, 0.0, jab, new SpearCharge.Rule(6.0, 3.0)), 0.0);
        assertEquals(List.of("15.000", "30.000"), hit(jab));
    }

    /** FI1: the Flint Staff's Fire Bolt, its authored 20 of element fire, at 100 and no enchant: 20, or 40. */
    @Test
    void fi1_theFireBoltSends20_or40_elementFire() {
        var bolt = weapon("flint_staff").trigger("right_click").orElseThrow().ability();
        List<EffectSpec.Damage> damage = bolt.onHit().stream().filter(e -> e instanceof EffectSpec.Damage)
                .map(e -> (EffectSpec.Damage) e).toList();
        assertEquals(1, damage.size(), "one damage effect");
        assertEquals(20.0, damage.getFirst().amount(), 0.0);
        assertEquals("fire", damage.getFirst().element());
        assertEquals(List.of("20.000", "40.000"), hit(GearScore.scaledDamage(damage.getFirst().amount(), 100)));
    }

    /** The iron spear's vanilla figures, READ (SpearChargeTest K3): kinetic damage_multiplier 0.95f, min_relative_speed 4.6f. */
    static final double IRON_MULT = 0.95f;
    static final double IRON_MIN = 4.6f;

    /**
     * SC1: EVERY charge line the iron spear can log, one per whole step vanilla's amount can floor to, until the cap: its
     * speed= and factor= as printed, and the two allowed PLAYERHIT sent= figures. A step past the last row is the last
     * row's figures (the cap). The rule is the shipped world_damage.yml's, 6.0 and 3.0.
     */
    static List<String> chargeTable() {
        SpearCharge.Rule rule = new SpearCharge.Rule(6.0, 3.0);
        double jab = 15.0;
        List<String> rows = new ArrayList<>();
        for (int step = 0; step <= 40; step++) {
            double speed = SpearCharge.closingSpeed(step + 1.0, 1.0, IRON_MULT, IRON_MIN);
            double factor = SpearCharge.factor(speed, rule);
            List<String> two = twoReadings(jab, factor);
            String row = "speed=" + f(speed) + " factor=" + f(factor) + " sent=" + two.get(0) + " or " + two.get(1);
            rows.add(row);
            if (factor >= rule.cap()) break;
        }
        return rows;
    }

    /**
     * SC1's table, EXECUTED (its first run printed it, 2026-12-15). Steps 0 to 3 all read the floor, 4.600; the 18th row
     * is the cap, and every faster charge reads it. A charge line whose speed= is not in this column is a failed clause.
     */
    @Test
    void sc1_everyChargeLineTheIronSpearCanLog() {
        assertEquals(List.of(
                "speed=4.600 factor=0.767 sent=11.500 or 23.000",
                "speed=4.600 factor=0.767 sent=11.500 or 23.000",
                "speed=4.600 factor=0.767 sent=11.500 or 23.000",
                "speed=4.600 factor=0.767 sent=11.500 or 23.000",
                "speed=4.737 factor=0.789 sent=11.842 or 23.684",
                "speed=5.789 factor=0.965 sent=14.474 or 28.947",
                "speed=6.842 factor=1.140 sent=17.105 or 34.211",
                "speed=7.895 factor=1.316 sent=19.737 or 39.474",
                "speed=8.947 factor=1.491 sent=22.368 or 44.737",
                "speed=10.000 factor=1.667 sent=25.000 or 50.000",
                "speed=11.053 factor=1.842 sent=27.632 or 55.263",
                "speed=12.105 factor=2.018 sent=30.263 or 60.526",
                "speed=13.158 factor=2.193 sent=32.895 or 65.789",
                "speed=14.211 factor=2.368 sent=35.526 or 71.053",
                "speed=15.263 factor=2.544 sent=38.158 or 76.316",
                "speed=16.316 factor=2.719 sent=40.789 or 81.579",
                "speed=17.368 factor=2.895 sent=43.421 or 86.842",
                "speed=18.421 factor=3.000 sent=45.000 or 90.000"), chargeTable());
        assertEquals(new SpearCharge.Rule(6.0, 3.0), new io.github.butterflysmp.rpg.paper.content.WorldDamageLoader(quiet())
                .load(CONTENT.resolve("world_damage.yml").toFile()).spearCharge().orElseThrow(), "the shipped rule");
    }

    /** SC1's run: c1 stands 40 east of his stand, inside the pad's interior, and the preflight box covers the run. */
    @Test
    void sc1_thePadsClearRunIs40_insideTheInterior() {
        assertEquals(-2, SelfTestPadShape.X1);
        assertEquals(45, SelfTestPadShape.X2);
        assertTrue(SelfTestPadShape.inInterior(40, 0) && SelfTestPadShape.inInterior(0, 0));
        assertTrue(SelfTestPadShape.RIM_HEIGHT >= 2, "air at his feet and head along the run");
        assertTrue(GateSecondUpdateCommandTest.steps("SC1").contains(GateSecondUpdateCommandTest.zombie("c1", 40)));
    }
}
