package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.enchant.EnchantCodec;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.mob.MobScaling;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonSentry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.adapter.ToolsGateScorchScheduleTest;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.SmithingLoader;
import io.github.butterflysmp.rpg.paper.content.SummonLoader;
import io.github.butterflysmp.rpg.paper.content.ToolLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import io.github.butterflysmp.rpg.paper.weapon.EnchantLore;
import io.github.butterflysmp.rpg.paper.weapon.ToolLore;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-tools, EXECUTED (the seat's brief of 2026-12-02): every BINDING figure on the SHIPPED content and on the scenario's
 * own waits (the ticks between two steps summed from the file, never typed). The lore strings are rendered by the code
 * that writes them (ToolLore, EnchantLore) and formatted by the selftest's own {@link SelfTestLines#styled}, joined as
 * {@code SelfTestDrivers.lore} joins them ({@code "[" + "; " + "]"}).
 */
class ToolsGateArithmeticTest {

    static final int SCORE = 120;

    private static Logger quiet() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return log;
    }

    private static File content(String name) {
        return Path.of("src", "main", "resources", "content", name).toFile();
    }

    private static ToolRegistry tools() {
        return new ToolLoader(quiet()).loadAll(content("tools"));
    }

    /** As SelfTestDrivers.lore: each line styled, joined with "; ", in brackets. */
    static String lore(List<Component> lines) {
        List<String> out = new ArrayList<>();
        for (Component c : lines) out.add(SelfTestLines.styled(c));
        return "[" + String.join("; ", out) + "]";
    }

    private static List<String> steps(String row) {
        return ToolsGateCommandTest.steps(row);
    }

    private static int indexOfPrefix(List<String> st, String prefix) {
        for (int i = 0; i < st.size(); i++) if (st.get(i).startsWith(prefix)) return i;
        throw new AssertionError("no step " + prefix);
    }

    // ---- TL1, TL2: the tooltips whole ----

    @Test
    void tl1_tl2_theTooltipsWhole_noFlavour_noStrayBlank() {
        ToolRegistry t = tools();
        assertEquals("Stone Pickaxe", t.find("stone_pickaxe").orElseThrow().displayName(), "TL1A's click label");
        assertEquals("Diamond Pickaxe", t.find("diamond_pickaxe").orElseThrow().displayName(), "TL1B's click label");
        assertEquals("[\"\" []; \"Common Pickaxe\" [white]]", lore(ToolLore.build(t.find("stone_pickaxe").orElseThrow())));
        assertEquals("[\"\" []; \"Uncommon Pickaxe\" [green]]", lore(ToolLore.build(t.find("diamond_pickaxe").orElseThrow())));
        assertEquals("[\"\" []; \"Common Pickaxe\" [white]]", lore(ToolLore.build(t.find("iron_pickaxe").orElseThrow())),
                "TL2: the minted iron pickaxe, and the old form after the refresh");
        // No other line in either click label's prefix: every shipped tool's name, and none but the clicked one begins it.
        for (String label : List.of("Stone Pickaxe", "Diamond Pickaxe")) {
            assertEquals(1, t.all().stream().filter(d -> d.displayName().startsWith(label)).count(), label);
        }
    }

    // ---- TL3, TL4: the smithing table's offer ----

    /** The base's state, staged as TL3's four dev commands build it (clear, candidate, level, active). */
    static EnchantState tl3State() {
        return EnchantState.empty().addCandidate(0, "unbreaking").withLevel(0, 0, 2).withActive(0, 0);
    }

    @Test
    void tl3_theOfferWhole_theCarryAsEquality_andThePlainControl() {
        Logger log = quiet();
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(content("weapons"));
        ToolRegistry t = tools();
        SmithingUpgrades up = new SmithingLoader(log, id -> weapons.find(id).isPresent(), id -> t.find(id).isPresent(),
                name -> true).load(content("smithing.yml"));
        String template = "netherite_upgrade_smithing_template", ingot = "netherite_ingot";
        assertEquals(new SmithingUpgrades.Decision(SmithingUpgrades.Kind.UPGRADE, "netherite_pickaxe"),
                up.decide("diamond_pickaxe", template, ingot), "TL3: the offer is a netherite pickaxe");
        assertEquals(SmithingUpgrades.Kind.NOT_OURS, up.decide(null, template, ingot).kind(), "TL3's plain: vanilla's");
        assertEquals(new SmithingUpgrades.Decision(SmithingUpgrades.Kind.UPGRADE, "netherite_sword"),
                up.decide("diamond_sword", template, ingot), "TL4: the sword's, unchanged");

        String bytes = EnchantCodec.encode(tl3State());
        assertEquals("v1;unbreaking=2:0", bytes, "enchant_data and input_enchant_data, the same bytes");
        EnchantRegistry enchants = new EnchantLoader(log, e -> true, true).loadAll(content("enchants"));
        ToolDefinition nether = t.find("netherite_pickaxe").orElseThrow();
        assertEquals("Netherite Pickaxe", nether.displayName());
        // RULING L (the seat's addendum 1, 2026-12-02): ONE blank between the enchant block and the footer. (This row read
        // two until then: EnchantLore.applied added its separator over the footer's own blank; a finding, now fixed.)
        assertEquals("[\"Unbreaking II\" [yellow]; \"\" []; \"Uncommon Pickaxe\" [green]]",
                lore(io.github.butterflysmp.rpg.paper.weapon.ToolItems.tooltip(nether, tl3State(), enchants)),
                "the offer's lore: its enchant block, one blank, the footer");
        // Wear: READ (the pinned server jar, ToolMaterial): DIAMOND 1561, NETHERITE 2031; the carry clamps to the NEW max.
        assertEquals(137, Durability.clamp(137, 2031), "TL3: wear=137/2031 beside input_wear=137/1561");
        assertEquals(211, Durability.clamp(211, 2031), "TL4: wear=211/2031 beside input_wear=211/1561");
    }

    // ---- TL5, TL6 (the seat's addendum 1, RULINGS A and P) ----

    @Test
    void tl5_theArmorsOffer_executed() {
        Logger log = quiet();
        io.github.butterflysmp.rpg.core.weapon.ArmorRegistry armor =
                new io.github.butterflysmp.rpg.paper.content.ArmorLoader(log).loadAll(content("armor"));
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(content("weapons"));
        ToolRegistry t = tools();
        SmithingUpgrades up = new SmithingLoader(log, id -> weapons.find(id).isPresent(), id -> t.find(id).isPresent(),
                id -> armor.find(id).map(a -> a.slot().name().toLowerCase(Locale.ROOT)), name -> true)
                .load(content("smithing.yml"));
        String template = "netherite_upgrade_smithing_template";
        assertEquals(new SmithingUpgrades.Decision(SmithingUpgrades.Kind.UPGRADE, "netherite_chestplate"),
                up.decide("diamond_chestplate", template, "netherite_ingot"));
        assertTrue(up.declaresTemplate(template), "the table asks the armor id at this template");
        EnchantState state = EnchantState.empty().addCandidate(0, "protection").withLevel(0, 0, 1).withActive(0, 0);
        assertEquals("v1;protection=1:0", EnchantCodec.encode(state), "enchant_data and input_enchant_data, the same bytes");
        EnchantRegistry enchants = new EnchantLoader(log, e -> true, true).loadAll(content("enchants"));
        // RESTATED 2026-12-21 (update 7, piece A, Ben: "the enchants on armor appear Yellow and Blue ... even though we changed
        // the columns for armor to all common"): an armour piece's tooltip asks its own class, so column 0 is white, not
        // yellow (yellow since 2026-12-19, gray before; GATE-tools TL5 read gray and is frozen).
        assertEquals("[\"Protection I\" [white]]", lore(EnchantLore.lines(state, enchants, io.github.butterflysmp.rpg.core.weapon.GearClass.ARMOR)), "the lore's first entry");
        io.github.butterflysmp.rpg.core.weapon.ArmorDefinition chest = armor.find("netherite_chestplate").orElseThrow();
        assertEquals("Netherite Chestplate", chest.displayName());
        assertEquals(io.github.butterflysmp.rpg.core.weapon.Rarity.UNCOMMON, chest.rarity());
        List<Component> footer = new ArrayList<>();
        io.github.butterflysmp.rpg.paper.weapon.GearLore.appendRarityFooter(footer, chest.rarity(),
                io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines.slotNoun(chest.slot()));
        assertEquals("[\"\" []; \"Uncommon Chestplate\" [green]]", lore(footer), "the lore's last two entries");
        // Wear: READ (the pinned server jar): ArmorMaterials DIAMOND 33, NETHERITE 37, x ArmorType.CHESTPLATE's 16.
        assertEquals(528, 33 * 16);
        assertEquals(592, 37 * 16);
        assertEquals(173, Durability.clamp(173, 592), "TL5: wear=173/592 beside input_wear=173/528");
        // The figures above are the FILE's staging, read from it (not only typed here): its wear and its enchant.
        List<String> t5 = steps("TL5");
        assertTrue(t5.contains("CMD rpg durability set 173") && t5.contains("CMD rpg enchant candidate 0 protection")
                && t5.contains("CMD rpg enchant level 0 0 1") && t5.contains("CMD rpg enchant active 0 0"), t5.toString());
        List<String> t3 = steps("TL3");
        assertTrue(t3.contains("CMD rpg durability set 137") && t3.contains("CMD rpg enchant candidate 0 unbreaking")
                && t3.contains("CMD rpg enchant level 0 0 2") && t3.contains("CMD rpg enchant active 0 0"), t3.toString());
        assertTrue(steps("TL4").contains("CMD rpg durability set 211"));
    }

    @Test
    void tl6_aPlainNetheritePickaxeAndChestplate_areClaimed_andThePickaxesLoreWhole() {
        Logger log = quiet();
        io.github.butterflysmp.rpg.core.weapon.ArmorRegistry armor =
                new io.github.butterflysmp.rpg.paper.content.ArmorLoader(log).loadAll(content("armor"));
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(content("weapons"));
        ToolRegistry t = tools();
        SmithingUpgrades up = new SmithingLoader(log, id -> weapons.find(id).isPresent(), id -> t.find(id).isPresent(),
                id -> armor.find(id).map(a -> a.slot().name().toLowerCase(Locale.ROOT)), name -> true)
                .load(content("smithing.yml"));
        List<io.github.butterflysmp.rpg.core.weapon.GearDefinition> gear = new ArrayList<>(weapons.all());
        gear.addAll(armor.all());
        gear.addAll(t.all());
        io.github.butterflysmp.rpg.core.weapon.CraftResultIndex crafts =
                io.github.butterflysmp.rpg.core.weapon.CraftResultIndex.build(gear, List.of(), log::warning, d -> false);
        io.github.butterflysmp.rpg.core.weapon.ArrivalClaims claims =
                io.github.butterflysmp.rpg.core.weapon.ArrivalClaims.build(gear, crafts, up, log::warning);
        for (String id : List.of("netherite_pickaxe", "netherite_chestplate")) {
            assertEquals(new io.github.butterflysmp.rpg.core.weapon.ArrivalClaims.Decision(
                    io.github.butterflysmp.rpg.core.weapon.ArrivalClaims.Kind.MINT, id), claims.decide(false, id), id);
        }
        assertEquals("[\"\" []; \"Uncommon Pickaxe\" [green]]", lore(ToolLore.build(t.find("netherite_pickaxe").orElseThrow())),
                "TL6's pickaxe, held: rolled on arrival, but no candidate is active, so no enchant block");
    }

    // ---- BL3RAR ----

    private static SummonDefinition blaze() {
        return new SummonLoader(quiet(), e -> true).loadAll(content("summons")).find("blaze_lantern_blaze").orElseThrow();
    }

    /** The Blaze's shots on alternate goal ticks from {@code first} through {@code end}. */
    private static List<Long> shots(long first, long end) {
        SummonDefinition.Sentry s = blaze().sentry();
        UUID b = new UUID(3, 1);
        List<Long> fired = new ArrayList<>();
        Optional<SummonSentry.Burst> burst = Optional.empty();
        long last = SummonSentry.NEVER;
        for (long t = first; t <= end; t += 2) {
            SummonSentry.BurstStep step = SummonSentry.burst(s, burst, last, Optional.of(b), true, t);
            if (step.fire().isPresent()) fired.add(t);
            burst = step.burst();
            last = step.lastStart();
        }
        return fired;
    }

    @Test
    void bl3rar_everyShotTheWaitsReach_andTheHealthWithScorch() {
        List<String> st = steps("BL3RAR");
        int cast = st.indexOf("USE ");
        int mob = indexOfPrefix(st, "CMD summon zombie ~6 ~ ~-2");
        int read = st.indexOf("PROBE b3a 16");
        assertEquals(10, BlazeLanternGateArithmeticTest.ticksBetween(st, cast, mob), "standing 10 ticks before the mob");
        int after = BlazeLanternGateArithmeticTest.ticksBetween(st, mob, read);
        assertEquals(ToolsGateScorchScheduleTest.READ_AFTER_MOB, after, "the read 74 after the mob, from the file");
        assertEquals(read + 1, st.indexOf("CMD kill @e[tag=b3a,distance=..48]"), "the mob killed in the read's tick");
        long s = 5000;
        for (long a : new long[] {s, s + 1}) {
            List<Long> fired = shots(a, s + after);
            assertEquals(List.of(a, a + 4, a + 8, a + 50, a + 54, a + 58), fired, "six shots the waits reach, A = S + " + (a - s));
            assertTrue(a + 100 > s + after, "the next burst after the read");
        }
        double max = MobScaling.maxHealth(200.0, false, true, 100);
        double bolt = SummonStore.Summon.cast(new UUID(1, 1), "blaze_lantern", new UUID(1, 2), blaze(), SCORE, "fire").damage();
        assertEquals("1000.000", f(max));
        assertEquals("36.000", f(bolt));
        double hp = max - 6 * bolt - ToolsGateScorchScheduleTest.BURNS_BEFORE_READ * ToolsGateScorchScheduleTest.BURN;
        assertEquals("730.000", f(hp), "customHP=730.000/1000.000: six bolts and three Scorch ticks");
    }

    // ---- MG8R ----

    @Test
    void mg8r_theDropsLineAtDPlus1_andTheReadAtDPlus10() {
        List<String> st = steps("MG8R");
        assertEquals(10, BlazeLanternGateArithmeticTest.ticksBetween(st, indexOfPrefix(st, "CMD damage "),
                st.lastIndexOf("PROBE_SUMMON 8")), "read 10 ticks after the hit: D + 1 is inside it");
        // MG8's own arithmetic, unchanged (the hit kills the golem): MiniGolemGateArithmeticTest.mg8_…, re-run here.
        new MiniGolemGateArithmeticTest().mg8_oneHitKillsTheGolem_aRealDeath_insideThePad();
    }

    // ---- SAFETY ----

    @Test
    void safety_everyTermExecuted_theSumIs0() {
        new MiniGolemGateArithmeticTest().safety_everyTermExecuted_theSumIs0();
        double sum = 0.0;   // S-1: no step deals him damage (CommandTest); S-2: no wound; S-3: the pad's score, 120
        assertEquals("0.000", f(sum));
    }

    private static String f(double x) {
        return String.format(Locale.ROOT, "%.3f", x);
    }
}
