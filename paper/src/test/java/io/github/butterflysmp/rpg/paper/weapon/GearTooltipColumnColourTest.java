package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.paper.menu.EnchantMenuLayout;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE GEAR'S OWN TOOLTIP COLOURS EACH ENCHANT NAME BY THAT GEAR'S OWN COLUMNS (update 7, piece A, 2026-12-21).
 *
 * <p>Ben, 2026-12-21: <i>"I've noticed that the enchants on armor appear Yellow and Blue from the first and second column
 * in the tool tip of the item even though we changed the columns for armor to all common"</i>. The cause: every kind's
 * tooltip but an accessory's asked {@code EnchantLore.lines} with NO class, so the colour was a weapon's on all of them.
 * Every tooltip now passes its item's real class ({@code GearItems.gearClassOf}), the same one the enchanting screen asks.
 *
 * <p>Every rendering here goes through each kind's REAL tooltip function ({@link GearTooltipFixtures#tooltip}: {@code
 * WeaponItems.tooltip}, {@code ArmorItems.tooltip}, {@code ShieldItems.tooltip}, {@code ToolItems.tooltip}, {@code
 * AccessoryLore.build}), all pure: no server.
 */
class GearTooltipColumnColourTest {

    /** Four made-up ids, one a column: an id the registry does not know prints title-cased, so each line is findable. */
    private static final List<String> IDS = List.of("column_zero", "column_one", "column_two", "column_three");

    private static final List<NamedTextColor> WEAPON_COLUMNS =
            List.of(NamedTextColor.YELLOW, NamedTextColor.BLUE, NamedTextColor.WHITE, NamedTextColor.WHITE);
    private static final List<NamedTextColor> ALL_WHITE =
            List.of(NamedTextColor.WHITE, NamedTextColor.WHITE, NamedTextColor.WHITE, NamedTextColor.WHITE);
    private static final List<NamedTextColor> ACCESSORY_COLUMNS =
            List.of(NamedTextColor.YELLOW, NamedTextColor.WHITE, NamedTextColor.WHITE, NamedTextColor.WHITE);

    /** Each of the four columns holding its own id, unlocked and ACTIVE at I. */
    private static EnchantState fourColumns() {
        EnchantState s = EnchantState.empty();
        for (int column = 0; column < IDS.size(); column++) {
            s = s.addCandidate(column, IDS.get(column)).withLevel(column, 0, 1).withActive(column, 0);
        }
        return s;
    }

    /** The colour of the one tooltip line that starts with {@code name}; fails unless exactly one does. */
    private static TextColor colourOf(List<Component> lore, String name, String label) {
        List<TextColor> found = new ArrayList<>();
        for (Component line : lore) {
            if (PlainTextComponentSerializer.plainText().serialize(line).startsWith(name + " ")) found.add(line.color());
        }
        assertEquals(1, found.size(), label + ": exactly one line names '" + name + "'");
        return found.get(0);
    }

    /** The name an unknown id prints as: "column_zero" -> "Column_zero" (EnchantLore's fail-soft title case). */
    private static String printed(String id) {
        return Character.toUpperCase(id.charAt(0)) + id.substring(1);
    }

    /** Column i's colour on {@code gear}'s REAL tooltip, every column filled. */
    private static List<TextColor> columnColours(GearDefinition gear, TrueTooltipsConsistencyTest.Content c) {
        List<Component> lore = GearTooltipFixtures.tooltip(gear, fourColumns(), c);
        List<TextColor> out = new ArrayList<>();
        for (String id : IDS) out.add(colourOf(lore, printed(id), gear.id()));
        return out;
    }

    /**
     * BEN'S BUG: an armour piece's tooltip, enchants in all four columns, renders four WHITE names (armour's columns are all
     * Common, 2026-12-20). Every shipped armour piece, the elytra included (its class is ARMOR). It read yellow, blue,
     * white, white before the fix.
     */
    @Test
    void everyArmourPiece_fourWhiteNames() {
        TrueTooltipsConsistencyTest.Content c = TrueTooltipsConsistencyTest.load();
        boolean sawElytra = false;
        for (ArmorDefinition armor : c.armor()) {
            List<Component> lore = ArmorItems.tooltip(armor, fourColumns(), c.enchants(), GearTooltipFixtures.SCORE);
            List<TextColor> got = new ArrayList<>();
            for (String id : IDS) got.add(colourOf(lore, printed(id), armor.id()));
            assertEquals(ALL_WHITE, got, armor.id() + ": armour's four columns are Common, so every name is white");
            sawElytra |= armor.id().equals("elytra");
        }
        assertTrue(sawElytra, "CONTROL: the elytra is among the shipped armour walked");
    }

    /**
     * THE TOOLTIP AND THE SCREEN TOGETHER, FOR EVERY {@link GearClass}: on a shipped item of each class, through its kind's
     * real tooltip, the name in column i takes {@code EnchantMenuLayout.columnPane(i, thatClass).color()}, the colour the
     * enchanting screen shows over that column. Walks {@code GearClass.values()}, so a class added later fails here until
     * an item of it ships and is walked. Also pins what each class shows today.
     */
    @Test
    void everyClass_tooltipColourIsTheScreensColumnColour() {
        TrueTooltipsConsistencyTest.Content c = TrueTooltipsConsistencyTest.load();
        Map<GearClass, GearDefinition> oneOfEach = new EnumMap<>(GearClass.class);
        List<GearDefinition> all = new ArrayList<>();
        all.addAll(c.weapons());
        all.addAll(c.armor());
        all.addAll(c.shields());
        all.addAll(GearTooltipFixtures.tools());
        for (GearDefinition g : all) oneOfEach.putIfAbsent(GearItems.gearClassOf(g), g);

        for (GearClass cls : GearClass.values()) {
            if (cls == GearClass.ACCESSORY) continue;   // its own test below: its columns hold its declared enchants
            GearDefinition gear = oneOfEach.get(cls);
            assertTrue(gear != null, "a shipped item of class " + cls + " to walk");
            List<TextColor> got = columnColours(gear, c);
            for (int column = 0; column < IDS.size(); column++) {
                assertEquals(EnchantMenuLayout.columnPane(column, cls).color(), got.get(column),
                        cls + " (" + gear.id() + ") column " + column + ": the tooltip's colour is the screen's");
            }
            assertEquals(cls == GearClass.ARMOR ? ALL_WHITE : WEAPON_COLUMNS, got, cls + " (" + gear.id() + ") as shipped");
        }
    }

    /** The ACCESSORY: its declared enchants, one a column, through AccessoryLore.build: yellow, then white (Ben, 2026-12-19). */
    @Test
    void accessory_tooltipColourIsTheScreensColumnColour() {
        TrueTooltipsConsistencyTest.Content c = TrueTooltipsConsistencyTest.load();
        int walked = 0;
        for (AccessoryDefinition a : GearTooltipFixtures.accessories(c)) {
            if (!a.enchantable()) continue;
            List<Component> lore = GearTooltipFixtures.tooltip(a, GearTooltipFixtures.everyDeclaredAtTop(a, c), c);
            for (int column = 0; column < a.enchants().size(); column++) {
                // The enchant names OPEN an accessory's tooltip, one a column (as EnchantTooltipOrderTest reads them): a name
                // may recur lower down (Blink's ability line), so the line is taken by position and its text checked.
                String name = c.enchants().find(a.enchants().get(column).enchantId()).orElseThrow().displayName();
                String text = PlainTextComponentSerializer.plainText().serialize(lore.get(column));
                assertTrue(text.startsWith(name), a.id() + " column " + column + ": " + text);
                TextColor got = lore.get(column).color();
                assertEquals(EnchantMenuLayout.columnPane(column, GearClass.ACCESSORY).color(), got,
                        a.id() + " column " + column + ": the tooltip's colour is the screen's");
                assertEquals(ACCESSORY_COLUMNS.get(column), got, a.id() + " column " + column + " as shipped");
            }
            walked++;
        }
        assertTrue(walked > 0, "CONTROL: at least one shipped accessory is enchantable");
    }

    /**
     * THE TRAP STAYS GONE: EnchantLore offers no {@code lines} that takes no class, so a new caller cannot forget it and
     * silently get a weapon's colours (as all four kinds did until 2026-12-21). Read by reflection over its public methods.
     */
    @Test
    void enchantLore_hasNoLinesWithoutAClass() {
        int withClass = 0;
        for (java.lang.reflect.Method m : EnchantLore.class.getMethods()) {
            if (!m.getName().equals("lines")) continue;
            assertTrue(java.util.Arrays.asList(m.getParameterTypes()).contains(GearClass.class),
                    "EnchantLore." + m + " takes no GearClass: every caller must pass its item's class");
            withClass++;
        }
        assertEquals(1, withClass, "CONTROL: the one lines(state, enchants, gearClass) is found");
    }

    /** EnchantLore itself, for every class: the colour of column i is columnPane(i, that class)'s, nothing else's. */
    @Test
    void enchantLore_everyClassEveryColumn_isColumnPane() {
        for (GearClass cls : GearClass.values()) {
            List<Component> lines = EnchantLore.lines(fourColumns(), null, cls);
            assertEquals(IDS.size(), lines.size(), cls + ": one line a column");
            for (int column = 0; column < IDS.size(); column++) {
                assertEquals(EnchantMenuLayout.columnPane(column, cls).color(), lines.get(column).color(),
                        cls + " column " + column);
            }
        }
    }
}
