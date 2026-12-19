package io.github.butterflysmp.rpg.core.weapon;

/**
 * A SET BONUS THAT KEEPS A SUMMON (the seat's brief for the Voidren armour set, V2, 2026-12-19): the terms of one
 * {@code type: summon} set_bonus entry. While the entry is live the wearer has the summon, with no cost, no cooldown and
 * no cast; when it stops being live the summon goes ({@code SetSummon}, {@code ArmorSummonDriver}). Every term is content
 * and every one is REQUIRED by the loader: nothing here is defaulted.
 *
 * @param summonId    the summon file it keeps ({@code content/summons/<id>.yml}); the loader refuses one not loaded
 * @param element     the element its hits wear (a weapon's summon hits in its WEAPON's element, E1; a set has no weapon,
 *                    so the entry names it); the loader refuses one not loaded
 * @param description the tooltip line under the set's header, the entry's own words ({@code ArmorLoreLines.setBonusLine})
 * @param canBeHurt   {@code false}: every hit, status and push on the kept body is refused, and mobs may not target it
 *                    ({@code SetSummon.refusesHurt}). On the ENTRY, not the summon file, because the same summon file is a
 *                    weapon's summon too, and the weapon's keeps its health.
 */
public record ArmorSummon(String summonId, String element, String description, boolean canBeHurt) {

    public ArmorSummon {
        if (summonId == null || summonId.isBlank()) throw new IllegalArgumentException("a summon set bonus needs its summon");
        if (element == null || element.isBlank()) throw new IllegalArgumentException("a summon set bonus needs its element");
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("a summon set bonus needs its description, the tooltip's line");
        }
        summonId = summonId.trim();
        element = element.trim();
        description = description.trim();
    }
}
