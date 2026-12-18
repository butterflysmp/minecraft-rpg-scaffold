package io.github.butterflysmp.rpg.paper.selftest;

import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.TreeMap;

/**
 * PROBE_ENCHANTS, ITS GRAMMAR AND ITS LINE (GATE-third-update, the seat's brief "G3", G5 TE and G11, 2026-12-18). Pure, so
 * the suite holds the line whole; {@code SelfTestDrivers} reads the item and logs.
 *
 * <p>WHY IT EXISTS: no step read an item's VANILLA enchantments from the server. {@code dump: held} prints the name and the
 * lore, and the three tool enchants' vanilla lines are hidden ({@code HIDE_ENCHANTS}, {@code VanillaToolEnchantItems.sync}),
 * so the lore cannot show them; {@code probe_held} and {@code probe_armor} print the id, and a minted tool, armour piece or
 * shield's id is its material's name, so neither can tell ours from vanilla's. This line names the slot, the item's id as
 * every other probe prints it, its material, WHICH of our gear tags it carries ({@code gear=<kind>:<id>}, or
 * {@code gear=none} for a plain item), its vanilla enchantments by key at their levels, sorted, its damage, and whether
 * vanilla's enchantment lines are hidden.
 *
 * <p>READ-ONLY: it reads one inventory slot and writes one line; it changes nothing. A selftest step, so it runs only
 * inside {@code /rpg selftest}, which {@code SelfTestGuard} refuses off the dev server.
 */
final class SelfTestEnchantProbe {

    private SelfTestEnchantProbe() {}

    /** The highest inventory index a player has: 0-35 storage, 36-39 the armour, 40 the off hand (READ, RpgListeners). */
    static final int MAX_SLOT = 40;

    /** The argument {@code held}: the selected hotbar slot, whichever it is. {@link #parseSlot} returns this for it. */
    static final int HELD = -1;

    /**
     * {@code "held"} (the main hand, {@link #HELD}), or {@code "<slot>"}, a whole number from 0 to {@link #MAX_SLOT};
     * anything else is refused at load.
     */
    static Optional<Integer> parseSlot(String arg) {
        String a = arg == null ? "" : arg.trim();
        if (a.equals("held")) return Optional.of(HELD);
        if (!a.matches("\\d{1,2}")) return Optional.empty();
        int slot = Integer.parseInt(a);
        return slot <= MAX_SLOT ? Optional.of(slot) : Optional.empty();
    }

    /**
     * {@code ENCHANTS slot=<n|held:n> item=<id> material=<MAT> gear=<kind>:<id>|none vanilla=<key>:<level>,...|none
     * damage=<d> hide_enchants=<true|false>}. {@code slot=held:<n>} names the selected slot's index. The enchantments are
     * sorted by key, so one item always prints one line.
     */
    static String line(String slot, String item, String material, String gear, Map<String, Integer> vanilla, int damage,
                       boolean hideEnchants) {
        StringJoiner enchants = new StringJoiner(",");
        new TreeMap<>(vanilla).forEach((key, level) -> enchants.add(key + ":" + level));
        return "ENCHANTS slot=" + slot + " item=" + item + " material=" + material + " gear=" + gear
                + " vanilla=" + (vanilla.isEmpty() ? "none" : enchants.toString()) + " damage=" + damage
                + " hide_enchants=" + hideEnchants;
    }
}
