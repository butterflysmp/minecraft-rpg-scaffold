package io.github.butterflysmp.rpg.core.keyitem;

import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** E1 (the seat's Eye brief, 2026-12-21): a key item is a plain record, refused when any part is missing. */
class KeyItemDefinitionTest {

    private static KeyItemDefinition eye() {
        return new KeyItemDefinition("eye_of_enderman", "Eye of Enderman", Rarity.RARE, "ender_eye", "dragon");
    }

    @Test
    void theEyeAsBenGaveIt() {
        KeyItemDefinition e = eye();
        assertEquals("eye_of_enderman", e.id());
        assertEquals("Eye of Enderman", e.displayName());
        assertEquals(Rarity.RARE, e.rarity());
        assertEquals("ender_eye", e.material());
        assertEquals("dragon", e.opensFight());
    }

    @Test
    void everyPartIsRequired() {
        String m;
        m = assertThrows(IllegalArgumentException.class,
                () -> new KeyItemDefinition(" ", "Eye of Enderman", Rarity.RARE, "ender_eye", "dragon")).getMessage();
        assertTrue(m.contains("id"), m);
        m = assertThrows(IllegalArgumentException.class,
                () -> new KeyItemDefinition("eye_of_enderman", "", Rarity.RARE, "ender_eye", "dragon")).getMessage();
        assertTrue(m.contains("name"), m);
        m = assertThrows(IllegalArgumentException.class,
                () -> new KeyItemDefinition("eye_of_enderman", "Eye of Enderman", null, "ender_eye", "dragon")).getMessage();
        assertTrue(m.contains("rarity"), m);
        m = assertThrows(IllegalArgumentException.class,
                () -> new KeyItemDefinition("eye_of_enderman", "Eye of Enderman", Rarity.RARE, null, "dragon")).getMessage();
        assertTrue(m.contains("material"), m);
        m = assertThrows(IllegalArgumentException.class,
                () -> new KeyItemDefinition("eye_of_enderman", "Eye of Enderman", Rarity.RARE, "ender_eye", " ")).getMessage();
        assertTrue(m.contains("opens_fight"), m);
    }

    @Test
    void theRegistryFindsByIdAndRefusesASecondOfOneId() {
        KeyItemRegistry r = KeyItemRegistry.of(List.of(eye()));
        assertEquals(1, r.size());
        assertEquals(eye(), r.find("eye_of_enderman").orElseThrow());
        assertTrue(r.find("ender_eye").isEmpty(), "found by id, never by material");
        assertEquals(List.of(eye()), r.all());
        assertEquals(0, KeyItemRegistry.empty().size());
        String m = assertThrows(IllegalArgumentException.class, () -> KeyItemRegistry.of(List.of(eye(), eye()))).getMessage();
        assertTrue(m.contains("eye_of_enderman"), m);
    }
}
