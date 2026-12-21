package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * THE TOMES' ABILITY BLOCKS ON THE ITEM (the seat's T1 to T4 and O3, 2026-12-12; BEN: "15. Healing Tome ability description
 * doesn't match other abilities", and "yes" to MOCK-UP 4). Over the SHIPPED tomes and enchants, through the builder the
 * mint calls ({@code AccessoryLore.build(accessory, state, enchants)}, the state through {@code AccessoryItems.honoured}).
 */
class TomeAbilityBlockTest {

    private static final EnchantRegistry ENCHANTS = ManaNecklaceContentTestAccess.shippedEnchants();

    private static List<Component> lore(String accessoryId, int... levels) {
        AccessoryDefinition a = ManaNecklaceContentTestAccess.shippedAccessory(accessoryId);
        EnchantState s = GuaranteedEnchant.minted(a.enchants());
        for (int col = 0; col < levels.length; col++) {
            if (levels[col] > 0) s = s.withLevel(col, 0, levels[col]).withActive(col, 0);
        }
        return AccessoryLore.build(a, AccessoryItems.honoured(a.enchants(), s, ENCHANTS), ENCHANTS);
    }

    private static List<String> plain(List<Component> lore) {
        return lore.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    @Test
    void mockUp4_theHealingTome_atRadiantPulsePulsarOverflowRefundThree() {
        List<Component> lore = lore("healing_tome", 3, 3, 3, 3);
        assertEquals(List.of(
                "Radiant Pulse III",
                "Pulsar III",
                "Overflow III",
                "Refund III",
                "",
                "Radiant Pulse Passive",
                "Heals allies within 8 blocks for 45",
                "and heals you for 60.",
                "Cooldown: 9.0s",
                "",
                "Rare Artifact"), plain(lore), "MOCK-UP 4, Ben's yes");   // 2026-12-20, Artifacts: was "Rare Mage Tome"
        // T1's colours: the name GOLD, " Passive" YELLOW, the description GRAY, the cadence DARK GRAY.
        Component name = lore.get(5);
        assertEquals(NamedTextColor.GOLD, name.color());
        assertEquals("Radiant Pulse", ((net.kyori.adventure.text.TextComponent) name).content());
        assertEquals(1, name.children().size());
        assertEquals(" Passive", ((net.kyori.adventure.text.TextComponent) name.children().getFirst()).content());
        assertEquals(NamedTextColor.YELLOW, name.children().getFirst().color());
        assertEquals(NamedTextColor.GRAY, lore.get(6).color());
        assertEquals(NamedTextColor.GRAY, lore.get(7).color());
        assertEquals(NamedTextColor.DARK_GRAY, lore.get(8).color());
        assertEquals(NamedTextColor.YELLOW, lore.get(0).color(), "Radiant Pulse, column 0: yellow (2026-12-19, Ben's dye colours)");
        for (int i = 1; i < 4; i++) assertEquals(NamedTextColor.WHITE, lore.get(i).color(), "an accessory's columns 1 to 3: white");
    }

    @Test
    void theHealingTome_asMinted() {
        assertEquals(List.of(
                "Radiant Pulse I",
                "",
                "Radiant Pulse Passive",
                "Heals allies within 8 blocks for 10.",
                "Cooldown: 12.0s",
                "",
                "Rare Artifact"), plain(lore("healing_tome")));   // 2026-12-20, Artifacts: was "Rare Mage Tome"
    }

    @Test
    void t4_noModifierLineIsPrintedOnTheItem_atAnyLevel() {
        for (int l = 1; l <= 3; l++) {
            List<String> healing = plain(lore("healing_tome", l, l, l, l));
            List<String> blink = plain(lore("blink_tome", l, l, l));
            for (String line : healing) {
                assertFalse(line.contains("Radiant Pulse cooldown") || line.contains("Radiant Pulse healing")
                        || line.contains("Radiant Pulse self-heal"), "T4: " + line);
            }
            for (String line : blink) {
                assertFalse(line.contains("Blink invisibility") || line.contains("Blink range"), "T4: " + line);
            }
            assertFalse(healing.contains("Mage class accessory"), "O3: the slot line is no longer printed");
            assertFalse(blink.contains("Mage class accessory"), "O3: the slot line is no longer printed");
        }
    }

    @Test
    void t3_theBlinkTome_asMinted() {
        List<Component> lore = lore("blink_tome");
        assertEquals(List.of(
                "Blink I",
                "",
                "Blink Passive",
                "When a hostile mob targeting you comes within 5 blocks,",
                "you teleport up to 16 blocks to safety and turn invisible for 6s.",
                "Casting or attacking ends the invisibility.",
                "Cooldown: 60.0s | Charges: 1",
                "",
                "Rare Artifact"), plain(lore));   // 2026-12-20, Artifacts: was "Rare Mage Tome"
        assertEquals(NamedTextColor.DARK_GRAY, lore.get(6).color());
        assertEquals(NamedTextColor.YELLOW, lore.get(2).children().getFirst().color());
    }

    @Test
    void t3_theBlinkTome_atBlinkMirageBlinkRangeThree() {
        assertEquals(List.of(
                "Blink III",
                "Mirage III",
                "Displacement III",
                "",
                "Blink Passive",
                "When a hostile mob targeting you comes within 5 blocks,",
                "you teleport up to 28 blocks to safety and turn invisible for 12s.",
                "Casting or attacking ends the invisibility.",
                "Cooldown: 60.0s | Charges: 3",
                "",
                "Rare Artifact"), plain(lore("blink_tome", 3, 3, 3)));   // 2026-12-20, Artifacts: was "Rare Mage Tome"
    }
}
