package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolKind;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * RULING L (the seat's addendum 1 to the tools brief, 2026-12-02): ONE blank line, never two, between an enchant block and
 * what follows it; none added when there is no block (T1). READ: every kind's lore reaches the tooltip through the ONE
 * {@code EnchantLore.applied} (WeaponItems, ShieldItems, ArmorItems, ToolItems, AccessoryLore), which put a blank after the
 * block whatever the base began with. A weapon's, a shield's and an armor piece's base begins with a STAT line (or the score
 * line), so they had one blank; a tool's begins with its footer's own blank, so it had two. So the fix is that line: the
 * separator is added only when the base does not already begin with a blank. Weapons and armor are untouched by it.
 */
class EnchantLoreOneBlankTest {

    private static List<String> plain(List<Component> lore) {
        return lore.stream().map(PlainTextComponentSerializer.plainText()::serialize).toList();
    }

    private static final Component ENCHANT = Component.text("Unbreaking II", NamedTextColor.GRAY);

    @Test
    void aToolsEnchantBlock_isFollowedByOneBlank_thenTheFooter() {
        ToolDefinition pick = new ToolDefinition("diamond_pickaxe", "Diamond Pickaxe", Rarity.UNCOMMON, "diamond_pickaxe",
                ToolKind.PICKAXE, List.of());
        assertEquals(List.of("Unbreaking II", "", "Uncommon Pickaxe"),
                plain(EnchantLore.applied(ToolLore.build(pick), List.of(ENCHANT))));
        // Mutation: always add the separator (the old line) -> two blanks -> reddens.
    }

    @Test
    void aBaseThatBeginsWithAStatLine_keepsItsSeparator() {
        List<Component> base = List.of(Component.text("Defense: 8"), GearLore.blank(), Component.text("Uncommon Chestplate"));
        assertEquals(List.of("Unbreaking II", "", "Defense: 8", "", "Uncommon Chestplate"),
                plain(EnchantLore.applied(base, List.of(ENCHANT))), "armor and weapons, unchanged");
        // Mutation: never add the separator -> the enchant block runs into the stat line -> reddens.
    }

    @Test
    void noEnchantBlock_addsNothing() {
        List<Component> base = List.of(GearLore.blank(), Component.text("Common Pickaxe"));
        assertEquals(base, EnchantLore.applied(base, List.of()));
    }

    /**
     * Every shipped ENCHANTABLE accessory at its minted state: no two blank lines in a row anywhere in its lore. Measured
     * BEFORE the fix (the report's "another kind of gear"): the ids this row then listed are in the gate's notes.
     */
    @Test
    void noShippedEnchantableAccessory_showsTwoBlanksInARow() {
        EnchantRegistry enchants = ManaNecklaceContentTestAccess.shippedEnchants();
        List<String> doubled = new ArrayList<>();
        int asked = 0;
        for (String id : List.of("healing_tome", "blink_tome", "mana_necklace", "clump_of_gold")) {
            AccessoryDefinition d = ManaNecklaceContentTestAccess.shippedAccessory(id);
            if (!d.enchantable()) continue;
            asked++;
            EnchantState minted = GuaranteedEnchant.minted(d.enchants());
            List<String> lore = plain(AccessoryLore.build(d, minted, enchants));
            for (int i = 1; i < lore.size(); i++) {
                if (lore.get(i).isEmpty() && lore.get(i - 1).isEmpty()) { doubled.add(id); break; }
            }
        }
        assertEquals(4, asked, "the control: all four are enchantable");
        assertEquals(List.of(), doubled);
    }
}
