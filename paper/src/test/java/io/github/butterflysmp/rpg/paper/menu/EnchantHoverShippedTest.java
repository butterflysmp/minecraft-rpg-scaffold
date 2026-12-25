package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.enchant.EnchantHoverLines;
import io.github.butterflysmp.rpg.core.enchant.EnchantHoverLines.Line;
import io.github.butterflysmp.rpg.core.enchant.EnchantHoverLines.Role;
import io.github.butterflysmp.rpg.core.enchant.EnchantLoreLines;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ShippedTools;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BEN'S HOVER, EXECUTED FOR EVERY SHIPPED ENCHANT (Ben, 2026-12-19: "I want each enchant, when hovered, to display the
 * stats of the current level, the stats of the next level and it's cost, and the stats of all available levels.").
 *
 * <p>Every shipped enchant, in every state the table can show it in (locked; each level 1 to its cap, equipped and not),
 * at bookshelf power 0, 15 and 30, through {@link EnchantCellLines#of}, the call {@code EnchantMenu.candidateIcon} makes.
 * The shown price is checked against {@link EnchantCharge#price} on the intent the BUYING click resolves to, and the source
 * is read to pin that the charge and the cell call that one method.
 */
class EnchantHoverShippedTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    private static final int[] POWERS = {0, 15, 30};

    private static Logger quiet() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return log;
    }

    private record Shipped(EnchantRegistry enchants, Function<String, Optional<WeaponDefinition>> weapons) {}

    private static Shipped shipped() {
        var weapons = new WeaponLoader(quiet()).loadAll(CONTENT.resolve("weapons").toFile());
        EnchantRegistry enchants = EnchantLoader.withWeapons(quiet(), ELEMENTS::contains, weapons::find, false)
                .withTools(ShippedTools.ids()).loadAll(CONTENT.resolve("enchants").toFile());
        return new Shipped(enchants, weapons::find);
    }

    /** The gear the enchant is read on: its own class, or a melee weapon for a universal one (where it is never inert). */
    private static GearClass heldFor(EnchantDefinition def) {
        return def.isUniversal() || def.gearClass() == null ? GearClass.MELEE : def.gearClass();
    }

    private static IntFunction<String> statsOf(EnchantDefinition def, Shipped s) {
        GearClass line = AccessoryTable.lineClass(heldFor(def), def);
        return level -> EnchantEffectLine.bare(def, level, line, s.weapons());
    }

    /** One column holding the candidate at {@code level}, equipped or not. */
    private static EnchantSlot slotAt(String id, int level, boolean equipped) {
        EnchantState state = EnchantState.empty().addCandidate(0, id);
        if (level > 0) state = state.withLevel(0, 0, level);
        if (equipped && level > 0) state = state.withActive(0, 0);
        return state.slots().get(0);
    }

    private static List<String> texts(List<Line> lines) {
        return lines.stream().map(Line::text).toList();
    }

    @Test
    void everyShippedEnchantInEveryState_readsWhole() {
        Shipped s = shipped();
        List<EnchantDefinition> all = new ArrayList<>(s.enchants().all());
        all.sort(Comparator.comparing(EnchantDefinition::id));
        // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
        // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
        // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
        // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
        // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
        assertEquals(64, all.size(), "2026-12-22 (Territorial, update 7): + territorial, RESTATED 62 -> 63; 2026-12-22 (Swarm, update 7): + swarm, RESTATED 61 -> 62; 2026-12-22 (Mana Siphon, update 7): + mana_siphon, RESTATED 58 -> 59; 2026-12-22 (Blaze Train, update 7): + blaze_train, RESTATED 59 -> 60; 2026-12-22 (Fireball, update 7): + fireball, RESTATED 58 -> 59; 2026-12-21 (Arcane Battery, update 7): + arcane_battery, RESTATED 57 -> 58; 2026-12-21 (Mark, update 7): + mark, RESTATED 56 -> 57; 2026-12-21 (Smelting Touch, update 7): + smelting_touch, RESTATED 55 -> 56; 2026-12-21 (Fragmentation, update 7): + fragmentation, RESTATED 54 -> 55; 2026-12-20 (Mending, update 6): + mending, RESTATED 53 -> 54; 2026-12-20 (Looting and Critical, update 6): + looting, + critical, RESTATED 51 -> 53; 2026-12-20 (Soul Siphon, update 6): + soul_siphon, RESTATED 50 -> 51; CONTROL: every shipped enchant loaded (ls content/enchants/*.yml | wc -l)");

        int cells = 0;
        int rungs = 0;
        String longest = "";
        int longestLines = 0;
        String widest = "";
        String widestId = "";
        String longestId = "";
        for (EnchantDefinition def : all) {
            int cap = EnchantClickIntent.capOf(def);
            IntFunction<String> stats = statsOf(def, s);
            for (int level = 0; level <= cap; level++) {
                for (boolean equipped : level == 0 ? new boolean[] {false} : new boolean[] {false, true}) {
                    for (int power : POWERS) {
                        EnchantSlot slot = slotAt(def.id(), level, equipped);
                        List<Line> lines = EnchantCellLines.of(slot.candidates().get(0), equipped, def, stats, power);
                        String where = def.id() + " level " + level + (equipped ? " equipped" : "") + " power " + power;
                        cells++;

                        for (Line line : lines) {
                            assertFalse(line.text().contains("null"), where + ": " + line);
                            assertFalse(line.text().contains("\n"), where + ": one line is one line: " + line);
                            assertEquals(line.role() == Role.BLANK, line.text().isBlank(), where + ": no blank stat: " + line);
                        }
                        assertEquals(EnchantLoreLines.label(def.displayName(), level, cap), lines.get(0).text(), where);
                        assertEquals(Role.NAME, lines.get(0).role(), where);

                        // Current.
                        Line current = lines.get(1);
                        assertEquals(level == 0 ? "Current: locked" : "Current: " + stats.apply(level), current.text(), where);

                        // All levels: 1 to the cap, each exactly once, the current one standing out.
                        List<Line> levels = lines.stream()
                                .filter(l -> l.role() == Role.LEVEL || l.role() == Role.LEVEL_CURRENT).toList();
                        assertEquals(cap, levels.size(), where + ": every level once");
                        for (int at = 1; at <= cap; at++) {
                            Line l = levels.get(at - 1);
                            assertEquals(EnchantLoreLines.romanNumeral(at) + ": " + stats.apply(at), l.text(), where);
                            assertEquals(at == level ? Role.LEVEL_CURRENT : Role.LEVEL, l.role(), where + " level line " + at);
                        }

                        // Next, and the price: on the Next line and nowhere else; none at the cap.
                        Line next = lines.get(2);
                        assertEquals(Role.NEXT, next.role(), where);
                        // 2026-12-20 (Mending, update 6): the needle is the PRICE's own shape, a number then " XP" at the end of
                        // the line. It was any " XP", and Mending's stat ("restores 2 durability per XP point picked up", SEAT
                        // PLACEHOLDER) names XP on every level line, which is not a price.
                        long withXp = lines.stream().filter(l -> l.text().matches(".* -- \\d+ XP")).count();
                        if (level < cap) {
                            // THE PRICE THE CLICK THAT BUYS THIS RUNG IS CHARGED: unlock from 0, a level-up when equipped.
                            EnchantClickIntent buying = EnchantClickIntent.of(slotAt(def.id(), level, true), 0, def);
                            assertEquals(level == 0 ? EnchantClickIntent.UNLOCK : EnchantClickIntent.LEVEL_UP, buying, where);
                            int charged = EnchantCharge.price(buying, level, power);
                            assertTrue(charged > 0, where + ": a rung below the cap costs something");
                            assertEquals("Next (" + EnchantLoreLines.romanNumeral(level + 1) + "): " + stats.apply(level + 1)
                                    + " -- " + charged + " XP", next.text(), where + ": the shown price IS the charged one");
                            assertEquals(1, withXp, where + ": the price is on the Next line and nowhere else");
                            rungs++;
                        } else {
                            assertEquals("Next: none. This is its highest level.", next.text(), where);
                            assertEquals(0, withXp, where + ": no price at the cap");
                        }

                        // The state lines.
                        List<String> tail = texts(lines.subList(lines.size() - (level == 0 ? 2 : equipped
                                ? (level < cap ? 3 : 2) : 2), lines.size()));
                        if (level == 0) {
                            assertEquals(List.of("Locked.", "Left click to unlock."), tail, where);
                        } else if (equipped) {
                            assertEquals(EnchantClickIntent.UNEQUIP,
                                    EnchantClickIntent.of(slot, 0, def, EnchantClickIntent.Button.RIGHT), where);
                            assertEquals(level < cap
                                    ? List.of("Equipped.", "Left click to raise its level.", "Right click to unequip.")
                                    : List.of("Equipped.", "Right click to unequip."), tail, where);
                        } else {
                            assertEquals(List.of("Unlocked.", "Left click to equip."), tail, where);
                        }

                        if (lines.size() > longestLines) {
                            longestLines = lines.size();
                            longestId = where;
                        }
                        for (Line line : lines) {
                            if (line.text().length() > widest.length()) {
                                widest = line.text();
                                widestId = where;
                            }
                        }
                    }
                }
            }
        }
        System.out.println("EH CELLS enchants=" + all.size() + " cells=" + cells + " rungs-priced=" + rungs);
        System.out.println("EH LONGEST lines=" + longestLines + " at " + longestId);
        System.out.println("EH WIDEST chars=" + widest.length() + " at " + widestId + " :: " + widest);
    }

    /** Shown against charged, every rung of every shipped enchant, at bookshelf power 0, 15 and 30 (the report's D). */
    @Test
    void theShownPriceIsTheChargedPrice_everyRung_atZeroFifteenAndThirty() {
        Shipped s = shipped();
        int compared = 0;
        for (EnchantDefinition def : s.enchants().all()) {
            int cap = EnchantClickIntent.capOf(def);
            for (int level = 0; level < cap; level++) {
                for (int power : POWERS) {
                    for (boolean equipped : level == 0 ? new boolean[] {false} : new boolean[] {false, true}) {
                        EnchantSlot shownSlot = slotAt(def.id(), level, equipped);
                        String next = EnchantCellLines.of(shownSlot.candidates().get(0), equipped, def, statsOf(def, s), power)
                                .get(2).text();
                        int shown = Integer.parseInt(next.substring(next.lastIndexOf(" -- ") + 4, next.length() - 3));
                        EnchantClickIntent buying = EnchantClickIntent.of(slotAt(def.id(), level, true), 0, def);
                        assertEquals(EnchantCharge.price(buying, level, power), shown, def.id() + " " + level + " " + power);
                        compared++;
                    }
                }
            }
        }
        System.out.println("EH PRICES shown==charged compared=" + compared);
        assertTrue(compared > 0, "CONTROL: something was compared");
    }

    /**
     * ONE EXPRESSION, READ FROM SOURCE (the click needs a live Player): the charge in {@code applyCandidateClick} and the
     * cell's Next line both call {@link EnchantCharge#price} at the table's {@code bookshelfPower}, and the menu prices
     * nothing any other way.
     */
    @Test
    void theChargeAndTheCellCallOnePrice() throws IOException {
        Path menu = Path.of("src/main/java/io/github/butterflysmp/rpg/paper/menu");
        String screen = code(menu.resolve("EnchantMenu.java"));
        String cell = code(menu.resolve("EnchantCellLines.java"));
        assertTrue(screen.contains("int cost = EnchantCharge.price(intent, candidate.level(), bookshelfPower);"),
                "the charge");
        assertTrue(cell.contains("EnchantCharge.price(EnchantCharge.nextRung(level), level, bookshelfPower)"), "the cell");
        assertTrue(screen.contains("EnchantCellLines.of(candidate, active,") && screen.contains("bookshelfPower);"),
                "the cell is built with the table's own power");
        assertFalse(screen.contains("EnchantCost.xpPoints("), "the menu prices nothing outside EnchantCharge.price");
        assertFalse(cell.contains("EnchantCost.xpPoints("), "the cell prices nothing outside EnchantCharge.price");
        // V2: the screen's name takes its column's colour, never its state's.
        // columnDye until 2026-12-20 (update 6, the enchanting screen piece: Ben's panes), renamed columnPane.
        assertTrue(screen.contains("MenuIcons.line(lines.get(0).text(), EnchantMenuLayout.columnPane(slot, heldClass).color())"),
                "the cell's name is its column's colour");
    }

    /** The cell's colours by role (CC's calls, OPEN FOR BEN); the name and the blank are never coloured by role. */
    @Test
    void theRoleColours() {
        assertEquals(NamedTextColor.GRAY, EnchantMenu.roleColor(Role.CURRENT));
        assertEquals(NamedTextColor.GRAY, EnchantMenu.roleColor(Role.NEXT));
        assertEquals(NamedTextColor.GRAY, EnchantMenu.roleColor(Role.HEADING));
        assertEquals(NamedTextColor.DARK_GRAY, EnchantMenu.roleColor(Role.LEVEL));
        assertEquals(NamedTextColor.WHITE, EnchantMenu.roleColor(Role.LEVEL_CURRENT));
        assertEquals(NamedTextColor.DARK_GRAY, EnchantMenu.roleColor(Role.LOCKED));
        assertEquals(NamedTextColor.GRAY, EnchantMenu.roleColor(Role.UNLOCKED));
        assertEquals(NamedTextColor.GREEN, EnchantMenu.roleColor(Role.EQUIPPED));
        assertEquals(NamedTextColor.GRAY, EnchantMenu.roleColor(Role.ACTION));
        assertEquals(NamedTextColor.GRAY, EnchantMenu.roleColor(Role.UNEQUIP));
    }

    /** An enchant with no content file keeps today's words, and shows no levels and no price. */
    @Test
    void anUnknownEnchantKeepsTodaysWords() {
        EnchantSlot slot = slotAt("gone", 2, true);
        List<Line> lines = EnchantCellLines.of(slot.candidates().get(0), true, null,
                level -> EnchantEffectLine.bare(null, level, GearClass.MELEE), 30);
        assertEquals(List.of("gone II", "unknown enchant -- grants nothing", "", "Equipped."), texts(lines));
        assertEquals(List.of("gone", "unknown enchant -- grants nothing", "", "Locked."),
                texts(EnchantCellLines.of(slotAt("gone", 0, false).candidates().get(0), false, null,
                        level -> EnchantEffectLine.bare(null, level, GearClass.MELEE), 0)));
    }

    // ---- three worked examples, written out in full, at bookshelf power 0 ------------------------------------------------

    private static List<String> cell(String id, int level, boolean equipped) {
        Shipped s = shipped();
        EnchantDefinition def = s.enchants().find(id).orElseThrow();
        EnchantSlot slot = slotAt(id, level, equipped);
        return texts(EnchantCellLines.of(slot.candidates().get(0), equipped, def, statsOf(def, s), 0));
    }

    /** A PERCENT kind: Sharpness, [5, 10, 15] on a melee weapon. */
    @Test
    void workedExample_sharpness() {
        assertEquals(List.of("Sharpness", "Current: locked", "Next (I): +5% damage -- 352 XP", "", "All levels:",
                "I: +5% damage", "II: +10% damage", "III: +15% damage", "", "Locked.", "Left click to unlock."),
                cell("sharpness", 0, false));
        assertEquals(List.of("Sharpness II", "Current: +10% damage", "Next (III): +15% damage -- 2920 XP", "", "All levels:",
                "I: +5% damage", "II: +10% damage", "III: +15% damage", "", "Equipped.", "Left click to raise its level.",
                "Right click to unequip."), cell("sharpness", 2, true));
        assertEquals(List.of("Sharpness III", "Current: +15% damage", "Next: none. This is its highest level.", "",
                "All levels:", "I: +5% damage", "II: +10% damage", "III: +15% damage", "", "Unlocked.",
                "Left click to equip."), cell("sharpness", 3, false));
    }

    /** A BEHAVIOUR kind: Kinetic Tremors, its shockwave's damage [10, 15, 20] and radius [3, 4, 5] by level, in a 60-tick window. */
    @Test
    void workedExample_kineticTremors() {
        assertEquals(List.of("Kinetic Tremors I",
                "Current: 3 hits on one foe in 3s: a 10 damage shockwave, 3 blocks",
                "Next (II): 3 hits on one foe in 3s: a 15 damage shockwave, 4 blocks -- 910 XP", "", "All levels:",
                "I: 3 hits on one foe in 3s: a 10 damage shockwave, 3 blocks",
                "II: 3 hits on one foe in 3s: a 15 damage shockwave, 4 blocks",
                "III: 3 hits on one foe in 3s: a 20 damage shockwave, 5 blocks", "", "Equipped.",
                "Left click to raise its level.", "Right click to unequip."), cell("kinetic_tremors", 1, true));
    }

    /** A CAP-1 kind: Silk Touch, one line under "All levels:" and no numeral on its name. */
    @Test
    void workedExample_silkTouch() {
        assertEquals(List.of("Silk Touch", "Current: locked",
                "Next (I): a block you mine drops itself, as vanilla's Silk Touch -- 352 XP", "", "All levels:",
                "I: a block you mine drops itself, as vanilla's Silk Touch", "", "Locked.", "Left click to unlock."),
                cell("silk_touch", 0, false));
        assertEquals(List.of("Silk Touch", "Current: a block you mine drops itself, as vanilla's Silk Touch",
                "Next: none. This is its highest level.", "", "All levels:",
                "I: a block you mine drops itself, as vanilla's Silk Touch", "", "Equipped.", "Right click to unequip."),
                cell("silk_touch", 1, true));
    }

    private static String code(Path file) throws IOException {
        return Files.readString(file).replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
    }
}
