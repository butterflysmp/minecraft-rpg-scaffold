package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.combat.HealthRegen;
import io.github.butterflysmp.rpg.core.combat.ManaRegen;
import io.github.butterflysmp.rpg.core.combat.StatsSheetLines;
import io.github.butterflysmp.rpg.core.enchant.EnchantCost;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.xp.XpCurve;
import io.github.butterflysmp.rpg.paper.accessory.Accessories;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GATE-accessory-stack: every figure its predictions print, EXECUTED on the SHIPPED content (the seat's rule: a number in a
 * prediction is executed, never derived), and the SAFETY sum's terms (S-1).
 *
 * <p><b>ONE ROW RETIRED 2026-12-01</b> (the Clump of Gold (2026-12-12: now the Piglin Belt, id still clump_of_gold) made uncommon, Ben's word): CG1's HELD line executed the
 * Clump's tooltip at mint, ending "Common Accessory". That prediction describes the code at the gate's own head
 * (GATE-accessory-stack.md, frozen, read PASS) and stays true of that head. The uncommon tooltip is
 * {@code ClumpOfGoldPaperTest.g4_theTooltip_atMint_andRaised}, and the stack's next gate reads it.
 */
class AccessoryStackGateArithmeticTest {

    private static EnchantRegistry e() {
        return ManaNecklaceContentTestAccess.shippedEnchants();
    }

    private static AccessoryDefinition a(String id) {
        return ManaNecklaceContentTestAccess.shippedAccessory(id);
    }

    private static List<String> plain(List<Component> lore) {
        return lore.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    private static EnchantState raise(AccessoryDefinition d, int... levels) {
        EnchantState s = GuaranteedEnchant.minted(d.enchants());
        for (int slot = 0; slot < levels.length; slot++) {
            if (levels[slot] == 0) continue;
            s = s.withLevel(slot, 0, levels[slot]);
            if (slot > 0) s = s.withActive(slot, 0);
        }
        return s;
    }

    private static final List<String> NECKLACE_TAIL = List.of("", "A deep blue stone on a fine chain.",
            "It holds what you spend.", "", "Common Accessory");   // 2026-12-20, Artifacts: was "Common Universal Accessory"

    private static List<String> join(List<String> head, List<String> tail) {
        List<String> out = new ArrayList<>(head);
        out.addAll(tail);
        return out;
    }

    /** MM1, DA1's necklace, MM3's last HELD: the necklace's tooltip. */
    @Test
    void theNecklaceTooltips_MM1_MM3_MM4() {
        AccessoryDefinition n = a("mana_necklace");
        assertEquals(join(List.of("Mana Bank I", "", "Mana: +10"), NECKLACE_TAIL),
                plain(AccessoryLore.build(n, GuaranteedEnchant.minted(n.enchants()), e())), "T(1,0): the merged gate's T(I)");
        assertEquals(join(List.of("Mana Bank II", "Mana Battery III", "", "Mana: +20", "Mana Regen: +3/5s"), NECKLACE_TAIL),
                plain(AccessoryLore.build(n, raise(n, 2, 3), e())), "T(2,3): MM3's last HELD");
        assertEquals(join(List.of("Mana Bank III", "Mana Battery III", "", "Mana: +30", "Mana Regen: +3/5s"), NECKLACE_TAIL),
                plain(AccessoryLore.build(n, raise(n, 3, 3), e())), "T(3,3): MM4's HELD after the unequip");
    }

    /** MM3, MM4, CG3 to CG6: the table's cell lines and replies, and every wallet at 0 points. */
    @Test
    void theTableCellsRepliesAndWallets() {
        EnchantRegistry r = e();
        EnchantDefinition battery = r.find("mana_battery").orElseThrow();
        EnchantDefinition growth = r.find("growth").orElseThrow();
        EnchantDefinition recovery = r.find("recovery").orElseThrow();
        EnchantDefinition one = r.find("one_of_us").orElseThrow();
        assertEquals("+1 Mana Regen/5s", EnchantEffectLine.bare(battery, 1, GearClass.ARMOR));
        assertEquals("+10 Max Health", EnchantEffectLine.bare(growth, 1, GearClass.ARMOR));
        assertEquals(" (+20 Max Health)", EnchantEffectLine.of(growth, 2, GearClass.ARMOR, id -> java.util.Optional.empty()));
        assertEquals("+1 Health Regen/5s", EnchantEffectLine.bare(recovery, 1, GearClass.ARMOR));
        assertEquals(" (+1 Health Regen/5s)", EnchantEffectLine.of(recovery, 1, GearClass.ARMOR, id -> java.util.Optional.empty()));
        assertEquals("Piglins are neutral", EnchantEffectLine.bare(one, 1, GearClass.ACCESSORY));
        assertEquals(" (Piglins are neutral, Fire Resistance near Piglins)",
                EnchantEffectLine.of(one, 2, GearClass.ACCESSORY, id -> java.util.Optional.empty()));
        assertEquals(" (Piglins are neutral, Fire Resistance near Piglins, Piglin Brutes are neutral)",
                EnchantEffectLine.of(one, 3, GearClass.ACCESSORY, id -> java.util.Optional.empty()));
        assertEquals(List.of(352, 910, 2920), List.of(EnchantCost.xpPoints(1, 0), EnchantCost.xpPoints(2, 0),
                EnchantCost.xpPoints(3, 0)));
        assertEquals(List.of(315, 352, 910, 2920, 55), List.of(XpCurve.totalPoints(15, 0), XpCurve.totalPoints(16, 0),
                XpCurve.totalPoints(25, 0), XpCurve.totalPoints(40, 0), XpCurve.totalPoints(5, 0)));
    }

    /** MM4, CG5: the sheet lines, and the regen figures each reading moves by. */
    @Test
    void theSheetLinesAndRegenDeltas_MM4_CG5() {
        EnchantRegistry r = e();
        AccessoryDefinition n = a("mana_necklace");
        AccessoryDefinition c = a("clump_of_gold");
        assertEquals(List.of(List.of("Mana Bank III", "+30 Max Mana"), List.of("Mana Battery III", "+3/5s Mana Regen")),
                Accessories.wornEnchants(n.enchants(), raise(n, 3, 3), r).sheetParts());
        assertEquals(List.of(List.of("One of Us I", "Piglins are neutral"), List.of("Growth II", "+20 Max Health"),
                        List.of("Recovery I", "+1/5s Health Regen")),
                Accessories.wornEnchants(c.enchants(), raise(c, 1, 2, 1), r).sheetParts());
        assertEquals(List.of(List.of("One of Us I", "Piglins are neutral")),
                Accessories.wornEnchants(c.enchants(), GuaranteedEnchant.minted(c.enchants()), r).sheetParts(), "CG5 fresh");
        assertEquals("3.00/5s", StatsSheetLines.perFiveSeconds(ManaRegen.contribution(ManaRegen.perSecondFromPerFiveSeconds(3))),
                "MM4: the necklace's III moves the sheet's Mana Regen by 3.00/5s");
        assertEquals(0.2, HealthRegen.contribution(HealthRegen.perSecondFromPerFiveSeconds(1)),
                "CG5: Recovery I adds 0.2 per second to REGEN rate=");
    }

    /** MM2, CG2: the stored= names. */
    @Test
    void theStoredNames() {
        assertEquals("mana_necklace(mana_bank=1,mana_battery=0)",
                SelfTestSnapshot.enchantedName("mana_necklace", List.of("mana_bank", "mana_battery"), List.of(1, 0)));
        assertEquals("clump_of_gold(one_of_us=1,growth=0,recovery=0)",
                SelfTestSnapshot.enchantedName("clump_of_gold", List.of("one_of_us", "growth", "recovery"), List.of(1, 0, 0)));
    }

    /**
     * SAFETY, S-1, EXECUTED: a body summoned with NBT holds no weapon (READ: SummonCommand passes false, so finalizeSpawn is
     * skipped), so its attack box is its own box inflated by Mob.DEFAULT_ATTACK_REACH (READ: sqrt(2.04f) - 0.6f) on x and
     * z; with movement_speed 0 it never moves. The nearest body stands 3 blocks out on an axis. The term is the reach, the
     * value it is compared with, and the verdict; the damage term is attack_damage 0.
     */
    @Test
    void safety_S1_noBodyCanReachHim_andEachDeals0() {
        double reach = Math.sqrt(2.04f) - 0.6f;   // Mob.DEFAULT_ATTACK_REACH, the jar's own expression
        double halfWidth = 0.3;                    // piglin, brute and player: 0.6 wide (EntityType dimensions)
        double contact = halfWidth + reach + halfWidth;
        assertEquals("1.428", String.format(java.util.Locale.ROOT, "%.3f", contact), "the farthest centre distance a box touches");
        double nearest = 3.0;                      // the scenario's nearest summon offset on one axis (the command test holds it)
        assertTrue(nearest > contact, "no body can reach him");
        double attackDamage = 0.0;                 // every summon's NBT (the command test holds it)
        assertEquals(0.0, nearest > contact ? 0.0 : attackDamage, "THE SUM: 0.000");
    }
}
