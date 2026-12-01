package io.github.butterflysmp.rpg.paper.accessory;

import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * The lines an ACCESSORY-BEHAVIOUR enchant family shows on the item and the stats sheet, asked once by both
 * ({@code AccessoryLore}, {@code Accessories.wornEnchants}): Radiant Pulse's family (T8) then Blink's (B8). Each answers
 * empty for an effect outside its family, so an enchant is drawn by exactly one.
 */
public final class AccessoryEnchantLines {

    private AccessoryEnchantLines() {}

    public static List<String> itemLines(EnchantDefinition def, int level, Map<String, Integer> itemLevels,
                                         Function<String, Optional<EnchantDefinition>> find) {
        List<String> out = new ArrayList<>(RadiantPulseTerms.itemLines(def, level, itemLevels, find));
        out.addAll(BlinkTerms.itemLines(def, level, itemLevels, find));
        return List.copyOf(out);
    }
}
