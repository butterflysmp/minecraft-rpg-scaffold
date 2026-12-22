package io.github.butterflysmp.rpg.paper.loot;

import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import io.github.butterflysmp.rpg.paper.weapon.GearScoreItems;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;

/**
 * W6 (the seat's loot brief, 2026-12-15): A WORLD DROP IS MINTED AND ROLLED FOR ITS PLAYER EXACTLY AS {@code /rpg give}
 * MINTS AND ROLLS IT. The same three calls, in {@code RpgCommand.give}'s order: the mint, the enchant roll, and the gear
 * score banded on THIS player's current average (stamped before the item reaches any inventory, as give stamps before
 * {@code addItem}). {@code WorldDropMintSignatureTest} holds the three statements here equal to give's.
 *
 * <p><b>The player is never null and never offline here:</b> {@code stampOnAcquire} leaves an item UNSCORED (reading 100
 * for ever, #556's Q5) for a null player, so this refuses one rather than mint an item that path would leave unscored.
 * Both hooks and {@code /rpg loot land} come through this one method, so the dev command is not a copy.
 */
public final class WorldDropMint {

    private WorldDropMint() {}

    public static ItemStack mintFor(GearDefinition definition, Player player, AdapterContext adapters) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(player, "a world drop is minted for a player, never for none");
        if (!player.isOnline()) throw new IllegalStateException("an offline player is never the player: " + player.getName());
        ItemStack item = GearItems.mint(definition, adapters);
        EnchantRollItems.rollOnAcquire(item, definition, adapters);
        GearScoreItems.stampOnAcquire(item, definition, player, adapters);
        return item;
    }

    /**
     * E3 (the seat's Eye brief, 2026-12-21): A KEY ITEM IS MINTED AS {@code /rpg give} MINTS ONE, through
     * {@code KeyItems.mint} alone. Everything gear-only about a drop (the enchant roll, the gear score and its floor) is
     * skipped, by the definition's TYPE: a {@link io.github.butterflysmp.rpg.core.keyitem.KeyItemDefinition} is not a
     * {@code GearDefinition}, so no gear call can take it. The player rules are {@link #mintFor}'s.
     */
    public static ItemStack mintKeyFor(io.github.butterflysmp.rpg.core.keyitem.KeyItemDefinition definition, Player player,
                                       AdapterContext adapters) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(player, "a world drop is minted for a player, never for none");
        if (!player.isOnline()) throw new IllegalStateException("an offline player is never the player: " + player.getName());
        return io.github.butterflysmp.rpg.paper.keyitem.KeyItems.mint(definition, adapters.keys());
    }
}
