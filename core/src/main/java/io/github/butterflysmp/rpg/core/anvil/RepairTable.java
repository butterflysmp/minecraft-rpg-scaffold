package io.github.butterflysmp.rpg.core.anvil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * WHICH ITEMS REPAIR WHICH GEAR, by the gear's base material (Ben, 2026-12-19: "Yes, add repair", and to what a repair
 * costs, "The item's own material"). Authored in {@code content/repair.yml}, read once at enable by {@code RepairLoader},
 * and handed to the anvil screen through the {@code AdapterContext}, the way {@link io.github.butterflysmp.rpg.core.weapon.DurabilityTable}
 * reaches the mints.
 *
 * <p><b>TWO KINDS OF ROW.</b> A FAMILY names a prefix of the base material, written {@code iron_*} in the file and held
 * here as {@code iron_}: every base material beginning with it is repaired by the row's items, so one row covers a whole
 * tier of swords, spears, tools and armour. An ITEM row names one base material exactly ({@code shield}, {@code bow}). An
 * item row wins over a family; a base material may match at most one family, because the constructor refuses a family
 * whose prefix begins another's.
 *
 * <p>The expansion needs no server: it is a string comparison on the material's own name, which is what the content
 * files author ({@code iron_sword}) and what the screen reads off a stack.
 *
 * <p>An immutable value (a {@code record}: its fields are fixed at construction). Both maps and every list are copied and
 * wrapped unmodifiable, so a loaded table cannot change.
 *
 * @param families a family's prefix (ending in {@code _}) to the items that repair it, in file order
 * @param items    an exact base material to the items that repair it, in file order
 */
public record RepairTable(Map<String, List<String>> families, Map<String, List<String>> items) {

    /** An item id or a base material: lower-case letters, digits and underscores, as vanilla's item ids are. */
    private static final Pattern ID = Pattern.compile("[a-z0-9_]+");

    public RepairTable {
        if (families == null || items == null) throw new IllegalArgumentException("a repair table needs both kinds of row");
        families = copy(families, "family", true);
        items = copy(items, "item", false);
        if (families.isEmpty() && items.isEmpty()) throw new IllegalArgumentException("a repair table names no row");
        List<String> prefixes = new ArrayList<>(families.keySet());
        for (String a : prefixes) {
            for (String b : prefixes) {
                if (!a.equals(b) && b.startsWith(a)) {
                    throw new IllegalArgumentException("the families '" + a + "*' and '" + b
                            + "*' overlap: a material beginning '" + b + "' would match both");
                }
            }
        }
    }

    private static Map<String, List<String>> copy(Map<String, List<String>> rows, String kind, boolean family) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : rows.entrySet()) {
            String key = e.getKey();
            if (key == null || !ID.matcher(key).matches()) {
                throw new IllegalArgumentException("a " + kind + " row's name must be a lower-case id, got: '" + key + "'");
            }
            if (family && !key.endsWith("_")) {
                throw new IllegalArgumentException("a family's prefix ends in '_', got: '" + key + "'");
            }
            if (family && key.equals("_")) throw new IllegalArgumentException("a family's prefix cannot be empty");
            List<String> with = e.getValue();
            String name = family ? key + "*" : key;
            if (with == null || with.isEmpty()) {
                throw new IllegalArgumentException("'" + name + "' names no item that repairs it");
            }
            Set<String> seen = new LinkedHashSet<>();
            for (String item : with) {
                if (item == null || !ID.matcher(item).matches()) {
                    throw new IllegalArgumentException("'" + name + "' names '" + item + "', which is not a lower-case item id");
                }
                if (!seen.add(item)) throw new IllegalArgumentException("'" + name + "' names '" + item + "' twice");
            }
            out.put(key, List.copyOf(seen));
        }
        return Collections.unmodifiableMap(out);
    }

    /**
     * The items that repair gear of this base material ({@code iron_sword}, {@code stick}), in the file's order, or an
     * empty list when no row names it. An item row first, then the one family whose prefix begins it.
     */
    public List<String> materialsFor(String baseMaterial) {
        if (baseMaterial == null) return List.of();
        List<String> exact = items.get(baseMaterial);
        if (exact != null) return exact;
        for (Map.Entry<String, List<String>> e : families.entrySet()) {
            if (baseMaterial.startsWith(e.getKey())) return e.getValue();
        }
        return List.of();
    }

    /** Does any row name this item as a repair material? Asked of the middle slot's stack, by its item id. */
    public boolean isMaterial(String itemId) {
        if (itemId == null) return false;
        for (List<String> with : families.values()) if (with.contains(itemId)) return true;
        for (List<String> with : items.values()) if (with.contains(itemId)) return true;
        return false;
    }

    /** Every item any row names, once each, in file order (families first). */
    public Set<String> allMaterials() {
        Set<String> all = new LinkedHashSet<>();
        families.values().forEach(all::addAll);
        items.values().forEach(all::addAll);
        return Collections.unmodifiableSet(all);
    }
}
