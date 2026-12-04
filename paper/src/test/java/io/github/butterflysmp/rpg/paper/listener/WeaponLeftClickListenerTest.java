package io.github.butterflysmp.rpg.paper.listener;

import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The left-click signal's one pure rule: a MAIN-HAND arm swing is a left click; an off-hand one is not.
 *
 * <p>On 26.3 the server only ever raises {@code PlayerArmSwingEvent} with {@code HAND} from a punch (READ,
 * {@code ServerGamePacketListenerImpl.handlePunch}), but the event's API carries any slot and a plugin, or our own
 * selftest driver, may raise it with another. The rule is what keeps an off-hand swing from firing a weapon.
 */
class WeaponLeftClickListenerTest {

    @Test
    void aMainHandSwingIsALeftClick() {
        assertTrue(WeaponLeftClickListener.isLeftClick(EquipmentSlot.HAND));
    }

    @Test
    void anOffHandSwingIsNotALeftClick() {
        assertFalse(WeaponLeftClickListener.isLeftClick(EquipmentSlot.OFF_HAND));
    }

    @Test
    void noOtherSlotIsALeftClick() {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot == EquipmentSlot.HAND) continue;
            assertFalse(WeaponLeftClickListener.isLeftClick(slot), slot.name());
        }
    }
}
