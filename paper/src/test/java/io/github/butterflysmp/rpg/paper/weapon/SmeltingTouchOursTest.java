package io.github.butterflysmp.rpg.paper.weapon;

import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * C3 (the seat's review of #657, 2026-12-21): OUR ITEMS ARE NEVER SMELTED. There is no MockBukkit and an ItemStack needs a
 * server, so, as {@code TrimCarryTest} does with a meta, the container is a JDK {@link Proxy} over
 * {@link PersistentDataContainer} answering {@code getKeys} only. {@code SmeltingTouchItems.ours} reads a stack's meta and
 * hands its container here; that one line is read by {@code SmeltingTouchWiringTest}.
 */
class SmeltingTouchOursTest {

    private static PersistentDataContainer pdc(NamespacedKey... keys) {
        return (PersistentDataContainer) Proxy.newProxyInstance(SmeltingTouchOursTest.class.getClassLoader(),
                new Class<?>[] {PersistentDataContainer.class}, (proxy, m, args) -> switch (m.getName()) {
                    case "getKeys" -> Set.of(keys);
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    @Test
    void aStackCarryingAnyKeyOfOurNamespaceIsOurs() {
        assertTrue(SmeltingTouchItems.oursIn(pdc(new NamespacedKey("rpg", "tool_id")), "rpg"), "our item id");
        assertTrue(SmeltingTouchItems.oursIn(pdc(new NamespacedKey("otherplugin", "x"), new NamespacedKey("rpg", "enchants")), "rpg"),
                "any one of our keys among others");
    }

    @Test
    void aPlainStackOrAnotherPluginsIsNotOurs() {
        assertFalse(SmeltingTouchItems.oursIn(pdc(), "rpg"), "no keys: a plain vanilla drop");
        assertFalse(SmeltingTouchItems.oursIn(pdc(new NamespacedKey("otherplugin", "tool_id")), "rpg"), "the same key name, another namespace");
    }
}
