package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.combat.StatsSheetLines;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The plain-text half of an accessory's tooltip and of its stats-sheet line. No Adventure, no
 * Bukkit -- the paper side only colours these. Same split, and same reason, as
 * {@code StatsSheetLines}: the text is the part worth testing.
 *
 * <h2>Numbers are printed from the AUTHORED decimal, not from double arithmetic</h2>
 *
 * {@code BigDecimal.valueOf(double)} goes through {@code Double.toString}, which gives the shortest
 * decimal that round-trips -- the number as authored. Scaling THAT by 100 is exact, so
 * {@code 0.05} prints {@code 5%}. Multiplying the double by 100 instead would be arithmetic whose
 * last digit this project has learned not to predict (see {@code StatsSheetLines} on
 * {@code 1.5000000000000002}); {@code AccessoryLoreLinesTest} asserts every shipped value.
 *
 * <p><b>Rates are the exception, deliberately:</b> health and mana regen go through
 * {@code StatsSheetLines.perFiveSeconds}, the formatter the stats sheet's own regen lines use, so an
 * accessory's "-0.20/5s Health Regen" and the sheet's "Health Regen: 0.80/5s" are one unit from one
 * formatter. That formatter rounds to two decimals, which is what absorbs the arithmetic.
 *
 * <h2>Drawbacks come last</h2>
 *
 * Bonuses first, then drawbacks, each group in {@link AccessoryStat} order. The paper side colours a
 * drawback red; the sign is in the text as well, so the tooltip does not rely on colour alone.
 */
public final class AccessoryLoreLines {

    private AccessoryLoreLines() {}

    /**
     * The LAST line of a dev item's tooltip (the seat's D4, 2026-11-30): SEAT PLACEHOLDER, OPEN FOR BEN (wording, colour,
     * place). The colour is the paper side's (dark grey); only the text is here.
     */
    public static final String DEV_ITEM_LINE = "Dev item";

    /** A modifier's text, sign included: {@code +3 Defense}, {@code -10 Max Mana}. */
    public static String modifier(AccessoryStat stat, double amount, String classLabel) {
        String sign = amount < 0 ? "-" : "+";
        BigDecimal magnitude = BigDecimal.valueOf(Math.abs(amount));
        return switch (stat) {
            case CRIT_CHANCE, CRIT_DAMAGE -> sign + plain(magnitude.movePointRight(2)) + "% " + stat.label();
            // THE SHEET'S UNIT AND THE SHEET'S FORMATTER, not a per-second one of this class's own. The
            // stats sheet prints every rate over StatsSheetLines.RATE_WINDOW_SECONDS ("0.80/5s"), and
            // an item that said "-0.04/s" beside a total that says "0.80/5s" makes a player do the
            // conversion to check either. One unit, one formatter: the Quiver reads "-0.20/5s".
            // U1/U4 (the seat, 2026-11-27): the sheet's TOOLTIP form, whole when whole ("+1/5s"), else the sheet's two
            // decimals. Every shipped accessory regen is non-whole, so every shipped line is unchanged.
            case HEALTH_REGEN, MANA_REGEN ->
                    sign + StatsSheetLines.perFiveSecondsBonus(Math.abs(amount)) + " " + stat.label();
            case CLASS_DAMAGE -> sign + plain(magnitude) + " " + classLabel + " " + stat.label();
            case MAX_HEALTH, MAX_MANA, DEFENSE, MAX_SOULS, SOUL_HARVESTING -> sign + plain(magnitude) + " " + stat.label();
        };
    }

    /** Every modifier's text, bonuses first and drawbacks last. */
    public static List<String> modifiers(AccessoryDefinition accessory, String classLabel) {
        List<String> bonuses = new ArrayList<>();
        List<String> drawbacks = new ArrayList<>();
        for (Map.Entry<AccessoryStat, Double> m : accessory.modifiers().entrySet()) {
            (m.getValue() < 0 ? drawbacks : bonuses).add(modifier(m.getKey(), m.getValue(), classLabel));
        }
        bonuses.addAll(drawbacks);
        return bonuses;
    }

    /** True when a modifier is a drawback -- the paper side's colour decision, in one place. */
    public static boolean isDrawback(double amount) {
        return amount < 0;
    }

    /**
     * THE FOOTER'S NOUN, after the rarity: "Rare Artifact", "Uncommon Accessory". BEN, 2026-12-20: "I want all current class
     * accessories to be turned into Artifacts. It should say so in the last line of it's lore as well example \"Common
     * Artifact\""; for every other accessory he chose "Uncommon Accessory" (rarity and the word Accessory). His words of
     * 2026-12-20 SUPERSEDE his "Rarity & Class & Type" of 2026-12-12 (the seat's O3), which gave "Rare Mage Tome" and
     * "Uncommon Universal Accessory": no class or type word is left in the footer. The footer keeps its colour and place.
     */
    public static String footerNoun(AccessoryDefinition accessory) {
        // A switch EXPRESSION over the enum: it must name every kind, so a new kind does not compile until it has a word.
        return switch (accessory.slot()) {
            case ARTIFACT -> "Artifact";
            case ACCESSORY -> "Accessory";
        };
    }

    /**
     * The word after a tome's ability name, "Radiant Pulse Passive" (the seat's T1, 2026-12-12), where a weapon's says its
     * cast key. SEAT PLACEHOLDER 2026-12-12, OPEN FOR BEN.
     */
    public static final String PASSIVE_LABEL = "Passive";

    /**
     * One stats-sheet line (ruling Q4): {@code Ward Charm: +3 Defense}. Every worn item's line is its stats: the
     * "inactive (requires Mage)" line of a class accessory under another class was deleted 2026-12-20, with the class gate.
     */
    public static String sheetLine(String plainName, AccessoryDefinition accessory, String classLabel) {
        return sheetLine(plainName, accessory, classLabel, List.of());
    }

    /**
     * {@link #sheetLine(String, AccessoryDefinition, String)} with the slot's guaranteed-enchant parts first (the
     * seat's E5, 2026-11-30: a named source the sheet shows beside the other accessory sources), e.g.
     * {@code "Mana Necklace: Mana Bank II, +20 Max Mana"}. Wording SEAT PLACEHOLDER 2026-11-30, OPEN FOR BEN.
     */
    public static String sheetLine(String plainName, AccessoryDefinition accessory, String classLabel,
                                   List<String> enchantParts) {
        List<String> parts = new ArrayList<>(enchantParts);
        parts.addAll(modifiers(accessory, classLabel));
        return plainName + ": " + String.join(", ", parts);
    }

    /** The heading of the stats-sheet block. */
    public static final String SHEET_HEADER = "Accessories";

    /** A slot whose stored item this server cannot read: named, never silently dropped. */
    public static String unreadableLine(int slot) {
        return "Slot " + slot + ": unreadable (kept, contributes nothing)";
    }

    /**
     * The whole stats-sheet block (ruling Q4): the header, then one line per OCCUPIED slot in slot
     * order. EMPTY when no slot is occupied -- a player wearing nothing gets no block, rather than a
     * header over nothing.
     *
     * @param worn      the definition per slot, {@code null} for an empty or unreadable slot
     * @param occupied  whether each slot holds a stored item -- what tells unreadable from empty
     * @param plainName an accessory's display name without formatting
     * @param classLabel an accessory's class-damage label ("Ranged")
     */
    public static List<String> sheetBlock(List<AccessoryDefinition> worn, List<Boolean> occupied,
                                          java.util.function.Function<AccessoryDefinition, String> plainName,
                                          java.util.function.Function<AccessoryDefinition, String> classLabel) {
        return sheetBlock(worn, occupied, plainName, classLabel,
                java.util.Collections.nCopies(AccessorySlots.COUNT, List.of()));
    }

    /**
     * {@link #sheetBlock} with each slot's guaranteed enchants: per slot, one parts list per ACTIVE enchant, in column order
     * (e.g. {@code [["Mana Bank III", "+30 Max Mana"], ["Mana Battery I", "+1/5s Mana Regen"]]}), and the slot gets ONE
     * LINE PER ENCHANT, each under the accessory's name (the seat's M7, 2026-11-30: "one source line per active enchant").
     * A slot with none gets its one line as before. Wording SEAT PLACEHOLDER 2026-11-30, OPEN FOR BEN. (No slot is
     * inactive since 2026-12-20: the class input this took is gone.)
     */
    public static List<String> sheetBlock(List<AccessoryDefinition> worn, List<Boolean> occupied,
                                          java.util.function.Function<AccessoryDefinition, String> plainName,
                                          java.util.function.Function<AccessoryDefinition, String> classLabel,
                                          List<List<List<String>>> enchantParts) {
        List<String> lines = new ArrayList<>();
        for (int slot = 0; slot < AccessorySlots.COUNT; slot++) {
            if (!occupied.get(slot)) continue;
            AccessoryDefinition accessory = worn.get(slot);
            if (accessory == null) {
                lines.add(unreadableLine(slot));
                continue;
            }
            List<List<String>> perEnchant = enchantParts.get(slot);
            if (perEnchant.isEmpty()) {
                lines.add(sheetLine(plainName.apply(accessory), accessory, classLabel.apply(accessory), List.of()));
                continue;
            }
            for (List<String> parts : perEnchant) {
                lines.add(sheetLine(plainName.apply(accessory), accessory, classLabel.apply(accessory), parts));
            }
        }
        if (lines.isEmpty()) return lines;
        lines.add(0, SHEET_HEADER);
        return lines;
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
