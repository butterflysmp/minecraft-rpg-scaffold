package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.ArrivalClaims;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;

import java.util.TreeMap;

/**
 * THE TWO BOOT LINES A GATE'S R0c READS, BUILT IN ONE PLACE (the seat's follow-up 4, 2026-11-22). {@code RpgPlugin} logs
 * them, and {@code BootCountLinesTest} prints them from the same methods over the real content, so R0c's predicted
 * {@code Mint-on-craft} and {@code Convert-on-arrival} lines are MEASURED before a boot rather than derived by hand. An
 * R0 miss costs Ben a boot; a test miss costs a build.
 */
public final class BootLines {

    private BootLines() {}

    /**
     * THREE NUMBERS, AND THE THIRD IS THE ONLY REAL CONTROL. {@code size} and {@code claimed} both derive from the SAME
     * parse; {@code gearDefinitions} comes from the registries, so a parse that dropped every claim of one kind reads
     * wrong at a glance rather than self-consistent.
     */
    public static String mintOnCraft(CraftResultIndex index, int gearDefinitions) {
        return "Mint-on-craft: " + index.size() + " indexed, "
                + index.claimed() + " claiming, of " + gearDefinitions + " gear definitions"
                + (index.contested() > 0 ? ", " + index.contested() + " dropped as contested" : "")
                + (index.refused() > 0 ? ", " + index.refused() + " refused" : "");
    }

    /** The materials our gear claims when a plain item reaches a player, sorted (a TreeMap) so the line is stable. */
    public static String convertOnArrival(ArrivalClaims arrivals) {
        return "Convert-on-arrival: " + arrivals.size() + " materials " + new TreeMap<>(arrivals.all());
    }

    /**
     * The enable's main count line (L4, the seat's Playtest part 2, 2026-12-11): {@code RpgPlugin} logs it, and
     * {@code LiveLoadedLinesTest} prints it from the same method over the shipped content with the dev flag off, so a live
     * server's line is MEASURED before any live boot. A record (a class that only holds values) keeps the eighteen
     * counts named at the call site.
     */
    public record Loaded(int abilities, int visuals, int statuses, int elements, int enchants, int pools, int fragments,
                         int aspects, int weapons, int shields, int armor, int tools, int accessories, int mobs,
                         int mobElements, int recipes, int ores, int veinSizes) {}

    public static String loaded(Loaded c) {
        return "Loaded " + c.abilities() + " abilities, "
                + c.visuals() + " visuals, " + c.statuses() + " statuses, "
                + c.elements() + " elements, " + c.enchants() + " enchants, "
                + c.pools() + " pools, " + c.fragments() + " fragments, " + c.aspects() + " aspects, "
                + c.weapons() + " weapons, "
                + c.shields() + " shields, " + c.armor() + " armor, "
                + c.tools() + " tools, " + c.accessories() + " accessories, "
                + c.mobs() + " mobs, " + c.mobElements() + " mob elements, "
                + c.recipes() + " recipes, "
                + c.ores() + " ores, " + c.veinSizes() + " vein sizes";
    }

    /**
     * FOUR NUMBERS, AND {@code authored} IS THE CONTROL (see {@code RpgPlugin} where it logs this). Built here since L4 so
     * {@code LiveLoadedLinesTest} prints the registrar's line from the same method.
     */
    public static String customRecipes(int registered, int replaced, int refused, int authored, int minting, int dropped) {
        return "Custom recipes: " + registered + " registered, "
                + replaced + " replaced, " + refused + " refused, of "
                + authored + " authored (" + minting
                + " minting gear"
                + (dropped > 0 ? ", " + dropped + " dropped as minting nothing" : "")
                + ")";
    }
}
