package io.github.butterflysmp.rpg.core.weapon;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A2 (the seat, 2026-11-25): the boot check that replaced "authored Defense equals vanilla's".
 *
 * <p>Once the authored number IS the Defense (A1), comparing it with vanilla's would shout about every piece by
 * design. What can still go wrong is COVERAGE: a server armor material with no content piece silently keeps vanilla's
 * points (the scan's fallback) and can never be part of a set; a content piece naming a material the server lacks, or
 * authored under a slot that material does not go in, mints a leather fallback or reconciles into no slot at all.
 *
 * <p>Pure: the server's armor materials arrive as a map, read in paper from the item registry, so the decision is
 * testable here with no server.
 */
public final class ArmorCoverage {

    private ArmorCoverage() {}

    /**
     * @param serverArmor every armor item the server has: material token to the slot it is worn in
     * @param pieces      every loaded content piece
     * @param excluded    materials ruled out of content by name (C2: the turtle helmet, Ben 2026-11-25)
     * @return one line per problem, empty when the roster is complete
     */
    public static List<String> problems(Map<String, ArmorSlot> serverArmor, Collection<ArmorDefinition> pieces,
                                        Set<String> excluded) {
        return problems(serverArmor, Map.of(), pieces, excluded);
    }

    /**
     * THE ELYTRA (2026-12-19): the same check, with the items the server lets be WORN in an armour slot although they grant
     * no armour points ({@code serverWearable}: the elytra, READ in 26.3, equippable in the chest with no armour modifier).
     * A content piece on one of those is NOT "armor the server lacks": it mints on its own material and is worn in its own
     * slot. The first half, "a server armor with no content piece", still reads {@code serverArmor} alone, so a wearable
     * nobody authored (a carved pumpkin, a head) is not reported.
     *
     * @param serverWearable material token to the armour slot it is worn in, for items with no armour points
     */
    public static List<String> problems(Map<String, ArmorSlot> serverArmor, Map<String, ArmorSlot> serverWearable,
                                        Collection<ArmorDefinition> pieces, Set<String> excluded) {
        List<String> problems = new ArrayList<>();
        // A1 (2026-12-03): keyed on the pieces whose ID IS their material. A second set on the same items (Wither Rot on
        // netherite) names ids of its own, and the A3 lookup resolves an UNTAGGED item by its material token as an id, so
        // a material held only by a piece with another id would resolve to nothing. Before A1 every id was its material,
        // so this is the same map it always was.
        Map<String, ArmorDefinition> byMaterial = new HashMap<>();
        for (ArmorDefinition p : pieces) if (p.id().equals(p.material())) byMaterial.put(p.material(), p);

        for (Map.Entry<String, ArmorSlot> armor : serverArmor.entrySet()) {
            if (excluded.contains(armor.getKey())) continue;
            if (!byMaterial.containsKey(armor.getKey())) {
                problems.add("the server's armor '" + armor.getKey() + "' (" + armor.getValue()
                        + ") has no content piece whose id is its material: an untagged one keeps vanilla's points"
                        + " and belongs to no set");
            }
        }
        for (ArmorDefinition p : pieces) {
            if (excluded.contains(p.material())) {
                problems.add("armor '" + p.id() + "' names '" + p.material() + "', which is excluded from content");
                continue;
            }
            ArmorSlot actual = serverArmor.getOrDefault(p.material(), serverWearable.get(p.material()));
            if (actual == null) {
                problems.add("armor '" + p.id() + "' names '" + p.material()
                        + "', which is not armor the server has; it will mint as a leather fallback");
            } else if (actual != p.slot()) {
                problems.add("armor '" + p.id() + "' is authored under " + p.slot() + " but '" + p.material()
                        + "' is worn in " + actual + "; it would contribute nothing");
            }
        }
        return problems;
    }
}
