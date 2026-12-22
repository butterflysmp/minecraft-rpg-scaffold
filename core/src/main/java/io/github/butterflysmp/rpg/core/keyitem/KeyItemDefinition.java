package io.github.butterflysmp.rpg.core.keyitem;

import io.github.butterflysmp.rpg.core.weapon.Rarity;

/**
 * A KEY ITEM (the seat's Eye brief, E1, 2026-12-21): an item of ours that opens something, read from
 * {@code content/keys/<id>.yml}. The first is the Eye of Enderman, which opens the Dragon Fight.
 *
 * <p><b>A KEY IS NOT GEAR.</b> It is deliberately NOT a member of the sealed {@code GearDefinition} family, so every
 * exhaustive {@code switch} over gear stays as it is and no gear rule (gear score, enchants, durability, class) can reach
 * it. It carries only what the item needs: its id, its name, its rarity (the name's colour and the footer), the vanilla
 * material it is carried on (its look), and the id of the fight it opens.
 *
 * <p>(A {@code record} is a class whose fields are fixed at construction; Java writes the getters, {@code equals} and
 * {@code hashCode}. The block below with no parameter list is its "compact constructor": it runs the checks before the
 * fields are set.)
 *
 * @param id          the file's name, and the tag on the item
 * @param displayName the item's name
 * @param rarity      the name's colour and the footer's first word
 * @param material    the vanilla item key it is carried on ({@code ender_eye}), lower case, no namespace
 * @param opensFight  the id of the fight it opens ({@code dragon}); the loader WARNS of one no fight file loads, and
 *                    loads the key anyway (the seat's amendment 2, P1-1, 2026-12-21)
 */
public record KeyItemDefinition(String id, String displayName, Rarity rarity, String material, String opensFight) {

    public KeyItemDefinition {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("a key item needs an id");
        if (displayName == null || displayName.isBlank()) throw new IllegalArgumentException(id + " needs a 'name:'");
        if (rarity == null) throw new IllegalArgumentException(id + " needs a 'rarity:'");
        if (material == null || material.isBlank()) throw new IllegalArgumentException(id + " needs a 'material:'");
        if (opensFight == null || opensFight.isBlank()) {
            throw new IllegalArgumentException(id + " needs an 'opens_fight:', the id of the fight it opens");
        }
    }
}
