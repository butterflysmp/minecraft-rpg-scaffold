package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What an accessory definition refuses. Each refusal is a named, skipped file in the boot log, so each
 * row asserts the MESSAGE names the rule -- a refusal for the wrong reason is a row that cannot fail
 * for its stated one.
 */
class AccessoryDefinitionTest {

    private static AccessoryDefinition build(String material, AccessorySlotKind slot, WeaponClass cls,
                                             AccessoryType type, Map<AccessoryStat, Double> modifiers) {
        return new AccessoryDefinition("x", "X", Rarity.COMMON, material, slot, cls, type, modifiers,
                List.of());
    }

    private static String refusal(Runnable build) {
        return assertThrows(IllegalArgumentException.class, build::run).getMessage();
    }

    @Test
    void aUniversalAccessoryNamingAClassOrATypeIsRefused() {
        Map<AccessoryStat, Double> m = Map.of(AccessoryStat.DEFENSE, 3.0);
        assertTrue(refusal(() -> build("echo_shard", AccessorySlotKind.ACCESSORY, WeaponClass.MAGE, null, m))
                .contains("slot: accessory"));
        assertTrue(refusal(() -> build("echo_shard", AccessorySlotKind.ACCESSORY, null, AccessoryType.SCROLL, m))
                .contains("slot: accessory"));
    }

    @Test
    void aClassAccessoryMustNameBothAClassAndAType() {
        Map<AccessoryStat, Double> m = Map.of(AccessoryStat.DEFENSE, 3.0);
        assertTrue(refusal(() -> build("echo_shard", AccessorySlotKind.ARTIFACT, null, AccessoryType.SCROLL, m))
                .contains("must name both"));
        assertTrue(refusal(() -> build("echo_shard", AccessorySlotKind.ARTIFACT, WeaponClass.MAGE, null, m))
                .contains("must name both"));
    }

    /** The whole type/class table, both directions: every mismatched pair refuses, every match loads. */
    @Test
    void theTypeMustMatchTheClass_everyPairChecked() {
        Map<AccessoryStat, Double> m = Map.of(AccessoryStat.DEFENSE, 3.0);
        int loaded = 0;
        for (AccessoryType type : AccessoryType.values()) {
            for (WeaponClass cls : WeaponClass.values()) {
                if (type.weaponClass() == cls) {
                    build("echo_shard", AccessorySlotKind.ARTIFACT, cls, type, m);
                    loaded++;
                } else {
                    assertTrue(refusal(() -> build("echo_shard", AccessorySlotKind.ARTIFACT, cls, type, m))
                            .contains("belongs to"), type + " on " + cls);
                }
            }
        }
        assertEquals(4, loaded, "melee-gauntlet, ranger-quiver, mage-scroll, mage-tome (H2: two types may name one class)");
        assertEquals(WeaponClass.MELEE, AccessoryType.GAUNTLET.weaponClass());
        assertEquals(WeaponClass.RANGER, AccessoryType.QUIVER.weaponClass());
        assertEquals(WeaponClass.MAGE, AccessoryType.SCROLL.weaponClass());
        assertEquals(WeaponClass.MAGE, AccessoryType.TOME.weaponClass());
        assertEquals(4, AccessoryType.values().length, "the one table: four types");
        // Mutation: TOME(WeaponClass.MELEE) -> the TOME line and the loaded count redden.
    }

    /**
     * The §3.7 allowlist. ARROW is named because a reload used to take plain arrows by material, and would have eaten an
     * arrow-material accessory. A reload takes nothing since 2026-12-23; the allowlist is unchanged.
     */
    @Test
    void onlyTheInertMaterialsLoad_andArrowIsRefused() {
        Map<AccessoryStat, Double> m = Map.of(AccessoryStat.DEFENSE, 3.0);
        // "book" since the Healing Tome (H12): a librarian BUYS books (READ, 26.1.2 trade table), and that is closed by
        // a merchant guard on our item, not by the material; see MATERIALS' note.
        for (String material : List.of("echo_shard", "netherite_scrap", "shulker_shell", "prismarine_crystals",
                "book", "ECHO_SHARD")) {
            build(material, AccessorySlotKind.ACCESSORY, null, null, m);
        }
        for (String refused : List.of("arrow", "paper", "writable_book", "enchanted_book", "leather", "rabbit_hide", "iron_helmet",
                "carved_pumpkin", "bread", "stone")) {
            assertTrue(refusal(() -> build(refused, AccessorySlotKind.ACCESSORY, null, null, m))
                    .contains("must be one of"), refused);
        }
        assertTrue(refusal(() -> build(null, AccessorySlotKind.ACCESSORY, null, null, m))
                .contains("must be one of"));
        // Mutation: add "arrow" to AccessoryDefinition.MATERIALS -> reddens.
    }

    @Test
    void theMaterialIsStoredLowercase() {
        assertEquals("echo_shard", build("Echo_Shard", AccessorySlotKind.ACCESSORY, null, null,
                Map.of(AccessoryStat.DEFENSE, 3.0)).material());
    }

    @Test
    void anAccessoryWithNoModifiersOrAZeroOrNonFiniteOneIsRefused() {
        assertTrue(refusal(() -> build("echo_shard", AccessorySlotKind.ACCESSORY, null, null, Map.of()))
                .contains("no modifiers"));
        for (double bad : new double[] {0.0, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertTrue(refusal(() -> build("echo_shard", AccessorySlotKind.ACCESSORY, null, null,
                    Map.of(AccessoryStat.DEFENSE, bad))).contains("finite, non-zero"), "" + bad);
        }
        Map<AccessoryStat, Double> withNull = new HashMap<>();
        withNull.put(AccessoryStat.DEFENSE, null);
        assertTrue(refusal(() -> build("echo_shard", AccessorySlotKind.ACCESSORY, null, null, withNull))
                .contains("finite, non-zero"));
    }

    /**
     * E1 (H1's behaviour case deleted with AccessoryBehaviour, the seat's B7, 2026-12-01): an accessory with enchants and no
     * modifiers LOADS; with neither it is still refused.
     */
    @Test
    void noModifiersLoadsOnlyWithAnEnchant() {
        AccessoryDefinition tome = AccessoryFixtures.blinkTome();
        assertTrue(tome.modifiers().isEmpty());
        assertEquals(3, tome.enchants().size());
        assertTrue(refusal(() -> new AccessoryDefinition("t", "T", Rarity.RARE, "book", AccessorySlotKind.ARTIFACT,
                WeaponClass.MAGE, AccessoryType.TOME, Map.of(), List.of(), List.of())).contains("no modifiers"));
        // Mutation: drop the "&& enchants.isEmpty()" from the empty-modifiers refusal -> the tome line reddens.
    }

    @Test
    void classDamageOnAUniversalAccessoryIsRefused_itHasNoClassToGrantTo() {
        assertTrue(refusal(() -> build("echo_shard", AccessorySlotKind.ACCESSORY, null, null,
                Map.of(AccessoryStat.CLASS_DAMAGE, 3.0))).contains("only an Artifact may carry it"));
        // And on an Artifact it loads.
        build("shulker_shell", AccessorySlotKind.ARTIFACT, WeaponClass.RANGER, AccessoryType.QUIVER,
                Map.of(AccessoryStat.CLASS_DAMAGE, 3.0));
    }

    @Test
    void theModifierMapIsCopiedAndUnmodifiable() {
        Map<AccessoryStat, Double> source = new HashMap<>(Map.of(AccessoryStat.DEFENSE, 3.0));
        AccessoryDefinition def = build("echo_shard", AccessorySlotKind.ACCESSORY, null, null, source);
        source.put(AccessoryStat.MAX_HEALTH, 10.0);
        assertEquals(1, def.modifiers().size(), "a later write to the source must not reach the record");
        assertThrows(UnsupportedOperationException.class,
                () -> def.modifiers().put(AccessoryStat.MAX_HEALTH, 1.0));
    }

    @Test
    void anAccessoryNeverClaimsACraftResult() {
        assertTrue(AccessoryFixtures.wardCharm().craftResult().isEmpty(), "A3: admin give only");
    }
}
