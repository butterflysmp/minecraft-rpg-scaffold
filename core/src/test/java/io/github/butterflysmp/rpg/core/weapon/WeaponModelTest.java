package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A WEAPON THAT IS NOT A RANGER WEAPON MAY NAME A PACK MODEL (the Blast Fungus item piece, 2026-12-20; the seat's
 * amendment 1, way (a)). Ben: "I also have a texture for it so it doesn't look odd". Authored {@code model:}, carried
 * as {@link WeaponDefinition#model()}; paper mints it as {@code rpg:weapon/<model>}. A Ranger weapon still names its
 * model in its {@link RangerSpec} (a slingshot only), as since B3 (2026-12-12). Every refusal is CAUSED beside the
 * control that differs only in it.
 */
class WeaponModelTest {

    private static TriggerBinding rightClick() {
        return new TriggerBinding("right_click", new AbilityDefinition("w/right_click", "Cast", "nature", 0, null, null,
                List.of(), List.of()));
    }

    private static WeaponDefinition mage(Optional<String> model) {
        return new WeaponDefinition("w", "W", "nature", Rarity.UNCOMMON, WeaponClass.MAGE, "popped_chorus_fruit", 0.0,
                0.0, 0.0, 0, 0, List.of(rightClick()), List.of(), Optional.empty(), false, null, 0.0, 0.0,
                Optional.empty(), false, model);
    }

    private static String refused(Runnable build) {
        return assertThrows(IllegalArgumentException.class, build::run).getMessage();
    }

    @Test
    void aMageWeaponMayNameAModel() {
        assertEquals(Optional.of("blast_fungus"), mage(Optional.of("blast_fungus")).model());
    }

    @Test
    void absentIsNone_andEveryShapeBeforeItWearsNone() {
        assertEquals(Optional.empty(), mage(Optional.empty()).model());
        assertEquals(Optional.empty(), mage(null).model(), "null is absent, never null");
        WeaponDefinition before = new WeaponDefinition("w", "W", "nature", Rarity.UNCOMMON, WeaponClass.MAGE,
                "popped_chorus_fruit", 0.0, 0.0, 0.0, 0, 0, List.of(rightClick()), List.of(), Optional.empty(), false,
                null, 0.0, 0.0, Optional.empty(), false);
        assertEquals(Optional.empty(), before.model(), "the shape before model: wears none");
    }

    @Test
    void aBlankModelIsRefused() {
        String m = refused(() -> mage(Optional.of("  ")));
        assertTrue(m.contains("a blank model"), m);
    }

    /** The name is a file name in the pack: lower case, digits and underscores (the brief's G2). */
    @Test
    void aModelThatIsNotAPackFileNameIsRefused() {
        for (String bad : List.of("Blast_Fungus", "blast fungus", "weapon/blast_fungus", "rpg:blast_fungus", "blast-fungus")) {
            String m = refused(() -> mage(Optional.of(bad)));
            assertTrue(m.contains("is not a pack file name"), bad + ": " + m);
        }
    }

    /** A Ranger weapon names its model in its ranger spec (a slingshot's, B3); here it is refused, by name. */
    @Test
    void aRangerWeaponNamesItsModelInItsRangerSpecOnly() {
        RangerSpec slingshot = RangerSpec.slingshot(12);
        TriggerBinding draw = new TriggerBinding("draw", new AbilityDefinition("w/draw", "Shot", "kinetic", 0, null,
                null, List.of(), List.of()));
        String m = refused(() -> new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, WeaponClass.RANGER, "stick",
                6.0, 0.0, 0.0, 0, 0, List.of(draw), List.of(), Optional.empty(), false, null, 0.0, 0.0,
                Optional.of(slingshot), false, Optional.of("slingshot")));
        assertTrue(m.contains("is a Ranger weapon; its model: is its ranger spec's"), m);
        // CONTROL: the same slingshot with no model of its own loads.
        new WeaponDefinition("w", "W", "kinetic", Rarity.COMMON, WeaponClass.RANGER, "stick", 6.0, 0.0, 0.0, 0, 0,
                List.of(draw), List.of(), Optional.empty(), false, null, 0.0, 0.0, Optional.of(slingshot), false,
                Optional.empty());
    }
}
