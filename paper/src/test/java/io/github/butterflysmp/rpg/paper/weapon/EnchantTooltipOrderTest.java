package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.content.AccessoryLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ShippedTools;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE GEAR'S OWN TOOLTIP: Ben's order and Ben's colours (2026-12-19).
 *
 * <p>ORDER, Ben verbatim: <i>"I want the order of enchantments in the tooltips to be Unique -> Elemental -> common ->
 * common"</i>. It already was ({@code EnchantLore.lines} walks {@code EnchantState.effective()}, slot 0 to 3); this pins it
 * as his. Column 0 is his "Unique Enchants", 1 his "Elemental Enchants", 2 and 3 his "Common Enchants".
 *
 * <p>COLOUR, Ben verbatim: <i>"I want the name of the enchant in the lore to match the color of the dye the enchant is
 * located under"</i>, "Both places"; on an accessory, <i>"Unique and three common"</i>.
 */
class EnchantTooltipOrderTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger quiet() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return log;
    }

    /** Each column holding one id, equipped at I, in the order {@code equipOrder} (column indices). */
    private static EnchantState equipped(List<String> byColumn, int... equipOrder) {
        EnchantState state = EnchantState.empty();
        for (int column = 0; column < byColumn.size(); column++) state = state.addCandidate(column, byColumn.get(column));
        for (int column : equipOrder) state = state.withLevel(column, 0, 1).withActive(column, 0);
        return state;
    }

    private static List<String> texts(List<Component> lines) {
        return lines.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    private static List<TextColor> colours(List<Component> lines) {
        return lines.stream().map(Component::color).toList();
    }

    /** Ben: "Unique -> Elemental -> common -> common". Column order, 0 to 3, whatever order they were equipped in. */
    @Test
    void bensOrder_uniqueElementalCommonCommon() {
        List<String> ids = List.of("unique_one", "elemental_one", "common_one", "common_two");
        for (int[] order : new int[][] {{0, 1, 2, 3}, {3, 2, 1, 0}, {2, 0, 3, 1}}) {
            List<Component> lines = EnchantLore.lines(equipped(ids, order), null, GearClass.MELEE);
            assertEquals(List.of("Unique_one I", "Elemental_one I", "Common_one I", "Common_two I"), texts(lines),
                    "equipped in the order " + java.util.Arrays.toString(order));
            assertEquals(List.of(NamedTextColor.YELLOW, NamedTextColor.BLUE, NamedTextColor.WHITE, NamedTextColor.WHITE),
                    colours(lines), "each name its dye's colour: yellow, blue, white, white");
            for (Component line : lines) {
                assertEquals(TextDecoration.State.FALSE, line.decoration(TextDecoration.ITALIC), "still not italic");
            }
        }
    }

    /** One enchant equipped in two columns prints once, where its FIRST column falls, in that column's colour. */
    @Test
    void anEnchantInTwoColumnsPrintsOnceInItsFirstColumnsColour() {
        EnchantState state = equipped(List.of("alpha", "twice", "beta", "twice"), 3, 2, 1, 0);
        List<Component> lines = EnchantLore.lines(state, null, GearClass.MELEE);
        assertEquals(List.of("Alpha I", "Twice I", "Beta I"), texts(lines));
        assertEquals(List.of(NamedTextColor.YELLOW, NamedTextColor.BLUE, NamedTextColor.WHITE), colours(lines),
                "'twice' sits in columns 1 and 3: blue, column 1's");
        assertEquals(1, EnchantLore.firstColumn(state, "twice"));
    }

    /** An un-equipped column is skipped: the next equipped column prints, in its own colour. */
    @Test
    void anUnequippedColumnIsSkipped() {
        EnchantState state = equipped(List.of("a", "b", "c", "d"), 0, 2, 3);
        assertEquals(List.of(NamedTextColor.YELLOW, NamedTextColor.WHITE, NamedTextColor.WHITE),
                colours(EnchantLore.lines(state, null, GearClass.MELEE)));
    }

    /** "Unique and three common": on an accessory, yellow then white, white, white. Every other class keeps the kinds'. */
    @Test
    void anAccessoryIsUniqueAndThreeCommon() {
        EnchantState state = equipped(List.of("a", "b", "c", "d"), 0, 1, 2, 3);
        assertEquals(List.of(NamedTextColor.YELLOW, NamedTextColor.WHITE, NamedTextColor.WHITE, NamedTextColor.WHITE),
                colours(EnchantLore.lines(state, null, GearClass.ACCESSORY)));
        for (GearClass other : GearClass.values()) {
            if (other == GearClass.ACCESSORY) continue;
            // RESTATED 2026-12-20 (update 6): armour's four columns are Common, so an armour enchant's name is white in each.
            assertEquals(other == GearClass.ARMOR
                            ? List.of(NamedTextColor.WHITE, NamedTextColor.WHITE, NamedTextColor.WHITE, NamedTextColor.WHITE)
                            : List.of(NamedTextColor.YELLOW, NamedTextColor.BLUE, NamedTextColor.WHITE, NamedTextColor.WHITE),
                    colours(EnchantLore.lines(state, null, other)), other.name());
        }
    }

    /**
     * EVERY SHIPPED ENCHANTABLE ACCESSORY, its own tooltip with every built-in enchant equipped at I, through
     * {@link AccessoryLore#build}: the names in column order, yellow then white. Printed by name for the report.
     */
    @Test
    void everyShippedEnchantableAccessory_onItsOwnTooltip() {
        var weapons = new WeaponLoader(quiet()).loadAll(CONTENT.resolve("weapons").toFile());
        EnchantRegistry enchants = EnchantLoader.withWeapons(quiet(), ELEMENTS::contains, weapons::find, false)
                .withTools(ShippedTools.ids()).loadAll(CONTENT.resolve("enchants").toFile());
        List<AccessoryDefinition> all = new ArrayList<>(new AccessoryLoader(quiet(), 100.0, enchants::find)
                .loadAll(CONTENT.resolve("accessories").toFile(), id -> false).all());
        all.sort(Comparator.comparing(AccessoryDefinition::id));
        int checked = 0;
        for (AccessoryDefinition accessory : all) {
            if (!accessory.enchantable()) continue;
            List<AccessoryEnchant> declared = accessory.enchants();
            List<String> ids = declared.stream().map(AccessoryEnchant::enchantId).toList();
            int[] order = new int[ids.size()];
            for (int i = 0; i < order.length; i++) order[i] = i;
            List<Component> head = AccessoryLore.build(accessory, equipped(ids, order), enchants).subList(0, ids.size());
            List<String> report = new ArrayList<>();
            for (int column = 0; column < ids.size(); column++) {
                String name = enchants.find(ids.get(column)).orElseThrow().displayName();
                String text = PlainTextComponentSerializer.plainText().serialize(head.get(column));
                assertTrue(text.startsWith(name), accessory.id() + " column " + column + ": " + text);
                NamedTextColor want = column == 0 ? NamedTextColor.YELLOW : NamedTextColor.WHITE;
                assertEquals(want, head.get(column).color(), accessory.id() + " column " + column);
                report.add(column + " " + name + " " + want);
            }
            System.out.println("EH ACCESSORY " + accessory.displayName() + " :: " + String.join(" | ", report));
            checked++;
        }
        System.out.println("EH ACCESSORIES enchantable=" + checked);
        assertTrue(checked > 0, "CONTROL: at least one shipped accessory is enchantable");
    }
}
