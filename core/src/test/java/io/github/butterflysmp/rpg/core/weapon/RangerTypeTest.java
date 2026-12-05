package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T1 AND T2 OF THE RANGER REWORK (the seat, 2026-12-05): each type's forbidden shapes are refused by
 * {@link WeaponDefinition}, each by a message naming the shape; each store wears its type's name. Every refusal is
 * CAUSED here with a weapon that is valid but for that one shape, beside a control that differs only in it.
 */
class RangerTypeTest {

    private static List<TriggerBinding> rightClick(ResourceCost cost) {
        return List.of(new TriggerBinding("right_click", new AbilityDefinition("w/right_click", "Fire", "kinetic", 16,
                cost, null, List.of(), List.of())));
    }

    private static WeaponDefinition weapon(WeaponClass weaponClass, String material, int quiver, String ammo,
                                           ResourceCost cost, RangerSpec spec) {
        return new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, weaponClass, material, 0.0, 0.0, 0.0,
                quiver, quiver > 0 ? 60 : 0, rightClick(cost), List.of(), Optional.empty(), false, ammo, 0.0, 0.0,
                Optional.ofNullable(spec));
    }

    private static String refusal(WeaponClass weaponClass, String material, int quiver, String ammo, ResourceCost cost,
                                  RangerSpec spec) {
        return assertThrows(IllegalArgumentException.class,
                () -> weapon(weaponClass, material, quiver, ammo, cost, spec)).getMessage();
    }

    private static final RangerSpec BOW = RangerSpec.of(RangerType.BOW);
    private static final RangerSpec CROSSBOW = RangerSpec.of(RangerType.CROSSBOW);

    @Test
    void theControlsLoad() {
        // Every refusal below differs from one of these in exactly the shape it refuses.
        weapon(WeaponClass.RANGER, "bow", 8, null, null, BOW);
        weapon(WeaponClass.RANGER, "crossbow", 8, null, null, CROSSBOW);
        weapon(WeaponClass.RANGER, "crossbow", 0, null, new ResourceCost("souls", 1),
                RangerSpec.of(RangerType.CROSSBOW, RangerException.SOUL_FED));
        weapon(WeaponClass.RANGER, "crossbow", 2, "cobblestone", null,
                RangerSpec.of(RangerType.CROSSBOW, RangerException.OTHER_AMMO));
        // No spec: the record refuses nothing new (the loader refuses a Ranger weapon with none).
        weapon(WeaponClass.RANGER, "crossbow", 2, "cobblestone", null, null);
    }

    @Test
    void aTypeOnAWeaponThatIsNotARangerIsRefused() {
        String m = refusal(WeaponClass.MAGE, "bow", 8, null, null, BOW);
        assertTrue(m.contains("declares ranger_type bow but its class is mage, not ranger"), m);
    }

    @Test
    void eachTypeIsCarriedInItsOwnMaterial() {
        String bow = refusal(WeaponClass.RANGER, "crossbow", 8, null, null, BOW);
        assertTrue(bow.contains("is a bow and must be carried in material 'bow', got 'crossbow'"), bow);
        String crossbow = refusal(WeaponClass.RANGER, "bow", 8, null, null, CROSSBOW);
        assertTrue(crossbow.contains("is a crossbow and must be carried in material 'crossbow', got 'bow'"), crossbow);
        // A namespaced token is the same material, as CraftResultToken normalises every other.
        weapon(WeaponClass.RANGER, "minecraft:bow", 8, null, null, BOW);
    }

    @Test
    void aBowCarriesAQuiver() {
        String m = refusal(WeaponClass.RANGER, "bow", 0, null, null, BOW);
        assertTrue(m.contains("is a bow and declares no quiver_size"), m);
    }

    @Test
    void aBowDeclaresNoException() {
        String m = refusal(WeaponClass.RANGER, "bow", 8, null, null, RangerSpec.of(RangerType.BOW, RangerException.SOUL_FED));
        assertTrue(m.contains("is a bow and declares ranger_exception soul_fed"), m);
    }

    @Test
    void soulFedHasNoStoreAndCostsSouls() {
        RangerSpec soulFed = RangerSpec.of(RangerType.CROSSBOW, RangerException.SOUL_FED);
        String store = refusal(WeaponClass.RANGER, "crossbow", 8, null, new ResourceCost("souls", 1), soulFed);
        assertTrue(store.contains("declares ranger_exception soul_fed and a quiver_size"), store);
        String free = refusal(WeaponClass.RANGER, "crossbow", 0, null, null, soulFed);
        assertTrue(free.contains("declares ranger_exception soul_fed but its right_click costs no souls"), free);
        String mana = refusal(WeaponClass.RANGER, "crossbow", 0, null, new ResourceCost("mana", 1), soulFed);
        assertTrue(mana.contains("costs no souls"), mana);
    }

    @Test
    void otherAmmoIsDeclaredBothWays() {
        String undeclared = refusal(WeaponClass.RANGER, "crossbow", 2, "cobblestone", null, CROSSBOW);
        assertTrue(undeclared.contains("reloads from 'cobblestone', not the arrow, and does not declare ranger_exception"
                + " other_ammo"), undeclared);
        String arrow = refusal(WeaponClass.RANGER, "crossbow", 2, null, null,
                RangerSpec.of(RangerType.CROSSBOW, RangerException.OTHER_AMMO));
        assertTrue(arrow.contains("declares ranger_exception other_ammo but its ammo is the arrow"), arrow);
    }

    @Test
    void theStoreIsAQuiverOnABowAndAMagazineOnACrossbow() {
        assertEquals("Quiver", weapon(WeaponClass.RANGER, "bow", 8, null, null, BOW).storeName());
        assertEquals("Magazine", weapon(WeaponClass.RANGER, "crossbow", 8, null, null, CROSSBOW).storeName());
        assertEquals("Quiver", weapon(WeaponClass.RANGER, "crossbow", 8, null, null, null).storeName(),
                "no type: the word every store wore before the rework");
        assertEquals("Magazine: 5/5", WeaponLoreLines.quiverLine(
                weapon(WeaponClass.RANGER, "crossbow", 5, null, null, CROSSBOW).storeName(), OptionalInt.of(5), 5));
        assertEquals("Quiver: 3/8", WeaponLoreLines.quiverLine("Quiver", OptionalInt.of(3), 8));
    }

    @Test
    void theTokensParse() {
        assertEquals(RangerType.BOW, RangerType.fromName(" Bow "));
        assertEquals(RangerType.CROSSBOW, RangerType.fromName("crossbow"));
        assertEquals(null, RangerType.fromName("slingshot"));
        assertEquals(RangerException.SOUL_FED, RangerException.fromName("soul_fed"));
        assertEquals(RangerException.OTHER_AMMO, RangerException.fromName("OTHER_AMMO"));
        assertEquals(null, RangerException.fromName("souls"));
    }
}
