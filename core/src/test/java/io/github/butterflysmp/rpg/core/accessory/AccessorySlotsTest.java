package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.butterflysmp.rpg.core.accessory.AccessorySlots.Verdict.OK;
import static io.github.butterflysmp.rpg.core.accessory.AccessorySlots.Verdict.WRONG_SLOT_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The slots' shape and the equip decision.
 *
 * <p>ARTIFACTS, 2026-12-20 (update 6). BEN: "Class accessories are being turned into Artifacts. Every class has one artifact
 * slot and 3 Accessory slots. classes no longer discriminate what accessories you can use in any way", and a player with no
 * class may use the Artifact slot ("Yes, open to everyone"). So the decision takes NO class at all: its only rule is the
 * kind, an Artifact in the top slot and an accessory in the other three. Until this piece it took the profile class and
 * could answer CLASS_SLOT_LOCKED or WRONG_CLASS; both are gone, and the grid below is the whole of what is left.
 */
class AccessorySlotsTest {

    private final AccessoryDefinition quiver = AccessoryFixtures.fletchersQuiver();   // a ranger's Artifact
    private final AccessoryDefinition scroll = AccessoryFixtures.sagesScroll();       // a mage's Artifact
    private final AccessoryDefinition tome = AccessoryFixtures.healingTome();         // a mage's Artifact, enchants only
    private final AccessoryDefinition ward = AccessoryFixtures.wardCharm();           // an accessory

    @Test
    void theShapeIsOneArtifactSlotAndThreeAccessorySlots() {
        assertEquals(4, AccessorySlots.COUNT);
        assertEquals(0, AccessorySlots.ARTIFACT_SLOT, "the top slot, the class slot's index until 2026-12-20");
        assertEquals(AccessorySlotKind.ARTIFACT, AccessorySlots.kindOf(0));
        for (int slot = 1; slot < 4; slot++) {
            assertEquals(AccessorySlotKind.ACCESSORY, AccessorySlots.kindOf(slot));
        }
        assertThrows(IllegalArgumentException.class, () -> AccessorySlots.requireSlot(-1));
        assertThrows(IllegalArgumentException.class, () -> AccessorySlots.requireSlot(4));
    }

    /**
     * *** THE WHOLE EQUIP GRID. The row the kind mutation must redden. *** Any Artifact, of any class's type, goes in the
     * top slot; no Artifact goes in the other three; an accessory goes only in the other three.
     */
    @Test
    void equipping_theWholeGrid_andNoClassIsAsked() {
        for (AccessoryDefinition artifact : List.of(quiver, scroll, tome)) {
            assertEquals(OK, AccessorySlots.canEquip(0, artifact), artifact.id() + " in the Artifact slot");
            for (int slot = 1; slot < 4; slot++) {
                assertEquals(WRONG_SLOT_KIND, AccessorySlots.canEquip(slot, artifact),
                        artifact.id() + " in Accessory slot " + slot);
            }
        }
        assertEquals(WRONG_SLOT_KIND, AccessorySlots.canEquip(0, ward), "an accessory in the Artifact slot");
        for (int slot = 1; slot < 4; slot++) {
            assertEquals(OK, AccessorySlots.canEquip(slot, ward), "an accessory in Accessory slot " + slot);
        }
        assertEquals(List.of(OK, WRONG_SLOT_KIND), List.of(AccessorySlots.Verdict.values()),
                "CLASS_SLOT_LOCKED and WRONG_CLASS are gone (Ben, 2026-12-20)");
        // Mutation: canEquip answers WRONG_SLOT_KIND for every ARTIFACT -> the first row reddens.
    }

    @Test
    void theContentTokensAreArtifactAndAccessory() {
        assertEquals("artifact", AccessorySlotKind.ARTIFACT.token());
        assertEquals("accessory", AccessorySlotKind.ACCESSORY.token());
        assertEquals(AccessorySlotKind.ARTIFACT, AccessorySlotKind.fromName("Artifact"));
        assertEquals(AccessorySlotKind.ACCESSORY, AccessorySlotKind.fromName("accessory"));
        // The tokens of before 2026-12-20 name nothing now: the loader refuses a file that still says them.
        assertEquals(null, AccessorySlotKind.fromName("class"));
        assertEquals(null, AccessorySlotKind.fromName("universal"));
    }
}
