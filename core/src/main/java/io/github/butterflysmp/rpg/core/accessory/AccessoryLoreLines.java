package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.combat.StatsSheetLines;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

    /** The class a class accessory belongs to, as a player reads it: {@code Ranger}. */
    public static String className(AccessoryDefinition accessory) {
        String token = AccessorySlots.classToken(accessory.accessoryClass());
        return token.substring(0, 1).toUpperCase(Locale.ROOT) + token.substring(1);
    }

    /** The slot line under the modifiers: {@code Universal accessory}, {@code Ranger class accessory}. */
    public static String slotLine(AccessoryDefinition accessory) {
        return switch (accessory.slot()) {
            case UNIVERSAL -> "Universal accessory";
            case CLASS -> className(accessory) + " class accessory";
        };
    }

    /**
     * One stats-sheet line (ruling Q4): {@code Ward Charm: +3 Defense}, or for a class accessory
     * that is not contributing, {@code Sage's Scroll: inactive (requires Mage)}.
     */
    public static String sheetLine(String plainName, AccessoryDefinition accessory, boolean active,
                                   String classLabel) {
        return sheetLine(plainName, accessory, active, classLabel, List.of());
    }

    /**
     * {@link #sheetLine(String, AccessoryDefinition, boolean, String)} with the slot's guaranteed-enchant parts first (the
     * seat's E5, 2026-11-30: a named source the sheet shows beside the other accessory sources), e.g.
     * {@code "Mana Necklace: Mana Bank II, +20 Max Mana"}. Wording SEAT PLACEHOLDER 2026-11-30, OPEN FOR BEN.
     */
    public static String sheetLine(String plainName, AccessoryDefinition accessory, boolean active,
                                   String classLabel, List<String> enchantParts) {
        if (!active) return plainName + ": inactive (requires " + className(accessory) + ")";
        List<String> parts = new ArrayList<>(enchantParts);
        if (accessory.behaviour() != null) parts.add(accessory.behaviour().name());   // H11: "Healing Tome: Radiant Pulse"
        parts.addAll(modifiers(accessory, classLabel));
        return plainName + ": " + String.join(", ", parts);
    }

    /**
     * A behaviour's tooltip lines (the seat's H11; SEAT PLACEHOLDER 2026-11-26 wording), every number read from the
     * behaviour itself so none is typed twice: its name, then what it does.
     * {@code Radiant Pulse} / {@code Every 4s, heals hurt players within 8 blocks} / {@code for 1 health per your level}.
     */
    public static List<String> behaviour(AccessoryBehaviour behaviour) {
        return switch (behaviour) {
            case AccessoryBehaviour.HealingPulse p -> List.of(
                    p.name(),
                    "Every " + plain(BigDecimal.valueOf(p.intervalTicks()).divide(BigDecimal.valueOf(20))) + "s, heals hurt "
                            + p.targets().token() + " within " + plain(BigDecimal.valueOf(p.radius())) + " blocks",
                    "for " + plain(BigDecimal.valueOf(p.healPerLevel())) + " health per your level");
            // K13 (SEAT PLACEHOLDER 2026-11-26, the brief's wording): the radius, the invisibility and the cooldown from
            // the YAML. The range and the clear radius are not printed (the wording names neither).
            case AccessoryBehaviour.Blink b -> List.of(
                    b.name(),
                    "When a hostile mob targeting you comes within " + plain(BigDecimal.valueOf(b.triggerRadius()))
                            + " blocks,",
                    "you teleport to safety and turn invisible for " + seconds(b.invisibilityTicks()) + "s.",
                    "Attacking ends the invisibility.",
                    "Cooldown: " + seconds(b.cooldownTicks()) + "s");
        };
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
                                          String profileClass,
                                          java.util.function.Function<AccessoryDefinition, String> plainName,
                                          java.util.function.Function<AccessoryDefinition, String> classLabel) {
        return sheetBlock(worn, occupied, profileClass, plainName, classLabel,
                java.util.Collections.nCopies(AccessorySlots.COUNT, List.of()));
    }

    /**
     * {@link #sheetBlock} with each slot's guaranteed enchants: per slot, one parts list per ACTIVE enchant, in column order
     * (e.g. {@code [["Mana Bank III", "+30 Max Mana"], ["Mana Battery I", "+1/5s Mana Regen"]]}), and the slot gets ONE
     * LINE PER ENCHANT, each under the accessory's name (the seat's M7, 2026-11-30: "one source line per active enchant").
     * A slot with none, or an inactive one, gets its one line as before. Wording SEAT PLACEHOLDER 2026-11-30, OPEN FOR BEN.
     */
    public static List<String> sheetBlock(List<AccessoryDefinition> worn, List<Boolean> occupied,
                                          String profileClass,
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
            boolean active = AccessorySlots.contributes(accessory, profileClass);
            List<List<String>> perEnchant = enchantParts.get(slot);
            if (!active || perEnchant.isEmpty()) {
                lines.add(sheetLine(plainName.apply(accessory), accessory, active, classLabel.apply(accessory), List.of()));
                continue;
            }
            for (List<String> parts : perEnchant) {
                lines.add(sheetLine(plainName.apply(accessory), accessory, true, classLabel.apply(accessory), parts));
            }
        }
        if (lines.isEmpty()) return lines;
        lines.add(0, SHEET_HEADER);
        return lines;
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    /** Ticks as seconds at 20 a second, exactly ("8", "60", "2.5"). */
    private static String seconds(int ticks) {
        return plain(BigDecimal.valueOf(ticks).divide(BigDecimal.valueOf(20)));
    }
}
