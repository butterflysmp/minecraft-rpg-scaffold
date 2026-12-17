package io.github.butterflysmp.rpg.core.weapon;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * CONVERT ON ARRIVAL (the seat's ruling, 2026-11-20; PLAN-weapon-tiers.md 1.2, Ben's answer 5, "Yes": a sword obtained by
 * ANY route is minted). Which vanilla materials our gear claims when an untagged item of that material reaches a player,
 * and the pure decision for one item.
 *
 * <ul>
 *   <li><b>A weapon or an armour piece claims by its {@code craft_result}</b>, exactly as the craft index resolved it, so
 *       a contested craft claim (dropped there) claims nothing here either.</li>
 *   <li><b>And by being the RESULT of a smithing upgrade</b>: the netherite sword is not crafted, but a netherite sword
 *       found in loot must still convert. Its material is claimed by the upgrade's result weapon.</li>
 *   <li><b>Fail closed:</b> two gear definitions claiming one material through the two routes claim NOTHING, and the caller logs
 *       {@code Refusing arrival claim '<m>'}.</li>
 * </ul>
 *
 * <p><b>WEAPONS and ARMOUR PIECES claim by {@code craft_result} on arrival.</b> Weapons since part h (the swords',
 * 2026-11-20); armour since 2026-12-17 (Ben chose "Vanilla armour that arrives from a chest or a mob becomes our armour",
 * and for its vanilla enchantments "Same as swords today": dropped, our roll, wear kept). A shield's or tool's
 * {@code craft_result} still mints on craft only. One rule over the kinds, no per-set list: a future armour set with a
 * {@code craft_result} claims by it.
 *
 * <p><b>RULING P (the seat's addendum 1 to the tools brief, 2026-12-02): AN UPGRADE'S RESULT CLAIMS ARRIVAL FOR EVERY KIND
 * OF GEAR</b>, as the Netherite Sword's did. One rule: a plain netherite pickaxe or chestplate converts by the path the plain
 * netherite sword takes. The decision's {@code weaponId} is the GEAR id it names (the component's name predates tools and
 * armor).
 */
public final class ArrivalClaims {

    /** What happens to one item reaching a player's inventory. */
    public enum Kind { MINT, LEAVE_TAGGED, LEAVE_UNCLAIMED }

    /** The decision; {@code weaponId} is the weapon to mint for MINT, else null. */
    public record Decision(Kind kind, String weaponId) {}

    private final Map<String, String> byMaterial;

    private ArrivalClaims(Map<String, String> byMaterial) {
        this.byMaterial = byMaterial;
    }

    /**
     * @param gear      every gear definition; only the WEAPONS and ARMOUR PIECES among them claim by {@code craft_result}
     * @param crafts    the craft index (its contests and refusals already applied)
     * @param upgrades  the smithing upgrades; each result, of ANY kind, claims its own material (RULING P)
     * @param onProblem called once per contested material, naming it
     */
    public static ArrivalClaims build(Collection<? extends GearDefinition> gear, CraftResultIndex crafts,
                                      SmithingUpgrades upgrades, Consumer<String> onProblem) {
        Map<String, List<String>> claimants = new LinkedHashMap<>();
        for (GearDefinition g0 : gear) {
            // A WEAPON or an ARMOUR piece claims by its craft_result (armour since 2026-12-17); a shield, tool or accessory
            // does not. ("x instanceof T" is true when x is a T.)
            if (!(g0 instanceof WeaponDefinition || g0 instanceof ArmorDefinition) || g0.craftResult().isEmpty()) continue;
            String material = g0.craftResult().get();
            crafts.forResult(material).filter(g -> g.id().equals(g0.id()))
                    .ifPresent(g -> add(claimants, material, g0.id()));
        }
        for (SmithingUpgrades.Upgrade u : upgrades.all()) {
            for (GearDefinition g : gear) {
                if (g.id().equals(u.result())) add(claimants, CraftResultToken.token(g.material()), g.id());
            }
        }
        Map<String, String> resolved = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : claimants.entrySet()) {
            if (e.getValue().size() == 1) {
                resolved.put(e.getKey(), e.getValue().get(0));
            } else {
                onProblem.accept("Refusing arrival claim '" + e.getKey() + "': gear " + e.getValue()
                        + " all claim it, so neither is minted on arrival.");
            }
        }
        return new ArrivalClaims(resolved);
    }

    private static void add(Map<String, List<String>> claimants, String material, String id) {
        List<String> ids = claimants.computeIfAbsent(material, k -> new ArrayList<>());
        if (!ids.contains(id)) ids.add(id);
    }

    /**
     * @param tagged   whether the item already carries any gear id (minted)
     * @param material the item's material token, or null for an empty slot
     */
    public Decision decide(boolean tagged, String material) {
        if (tagged) return new Decision(Kind.LEAVE_TAGGED, null);
        String id = material == null ? null : byMaterial.get(CraftResultToken.token(material));
        return id == null ? new Decision(Kind.LEAVE_UNCLAIMED, null) : new Decision(Kind.MINT, id);
    }

    /** How many materials convert on arrival. */
    public int size() {
        return byMaterial.size();
    }

    /** The claimed materials and their weapons, in build order (for the boot line). */
    public Map<String, String> all() {
        return Map.copyOf(byMaterial);
    }
}
