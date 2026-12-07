package io.github.butterflysmp.rpg.paper.packet;

import io.github.butterflysmp.rpg.core.weapon.AmmoDefinition;
import io.github.butterflysmp.rpg.core.weapon.AmmoRegistry;
import io.github.butterflysmp.rpg.core.weapon.AmmoTooltipLines;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.paper.weapon.GearLore;
import io.github.butterflysmp.rpg.paper.weapon.RarityColors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * THE AMMO TOOLTIP'S DATA, AS A PACKET THREAD MAY READ IT (S8; the seat's A2, 2026-12-07): each ammunition material,
 * by its bare id ({@code gold_nugget}), to the finished lore lines its tooltip gains. Built ON THE MAIN THREAD from the
 * {@link AmmoRegistry} at load, and never changed after: the map and every list are copies, and an Adventure
 * {@link Component} is immutable. A reload builds a new one and {@link AmmoTooltipHolder} publishes it.
 *
 * <p>The lines' words and order are core's ({@link AmmoTooltipLines}; Ben's order, B1). Only the colours are decided
 * here, in {@link #colour}, and the blank line's look in {@link #render}: the footer in the tier's colour (RarityColors,
 * the one place a tier becomes a colour, as gear's footer has it); a stat's
 * label gray and its value red, as the Slingshot's own stat lines colour theirs ({@code WeaponLore}'s stat block:
 * "Attack Speed: " gray, "0.6" red); the effect's sentence and the off-hand line gray. <b>SEAT PLACEHOLDER 2026-12-07:
 * the stat colours and the sentence colour.</b>
 *
 * <p><b>Every segment states {@code italic: false}</b>: the 26.3 client draws a lore line dark purple and italic unless
 * it says otherwise (READ, the client's {@code ItemLore.LORE_STYLE}; {@code docs/accounts/ammo-tooltip-reads.md} P5).
 */
public final class AmmoTooltipSnapshot {

    /** No ammunition: decorates nothing. What a listener sees before the first publish. */
    public static final AmmoTooltipSnapshot EMPTY = new AmmoTooltipSnapshot(Map.of());

    private final Map<String, List<Component>> byMaterial;

    private AmmoTooltipSnapshot(Map<String, List<Component>> byMaterial) {
        this.byMaterial = byMaterial;
    }

    /** The snapshot of every entry in {@code registry}: one list of lines per entry, shared by its materials. */
    public static AmmoTooltipSnapshot of(AmmoRegistry registry) {
        Map<String, List<Component>> map = new LinkedHashMap<>();
        for (AmmoDefinition ammo : registry.all()) {
            List<Component> lines = render(ammo);
            for (String material : ammo.materials()) map.put(material, lines);
        }
        return new AmmoTooltipSnapshot(Map.copyOf(map));
    }

    /**
     * One entry's lines as components. The blank line is gear's own ({@link GearLore#blank()}), and the footer's colour is
     * the tier's ({@link RarityColors}, as {@code GearLore}'s footer has it), so the ending is gear's ending (B1;
     * {@code AmmoTooltipGoldenTest.theEndingIsGearsEnding_differingOnlyInTheNoun_onEveryTier}).
     */
    static List<Component> render(AmmoDefinition ammo) {
        List<Component> out = new ArrayList<>();
        for (AmmoTooltipLines.Line line : AmmoTooltipLines.lines(ammo)) {
            if (line.isBlank()) {
                out.add(GearLore.blank());
                continue;
            }
            Component built = null;
            for (AmmoTooltipLines.Segment s : line.segments()) {
                Component piece = Component.text(s.text(), colour(s.tone(), ammo.rarity()))
                        .decoration(TextDecoration.ITALIC, false);
                built = built == null ? piece : built.append(piece);
            }
            out.add(built);
        }
        return List.copyOf(out);
    }

    /** A tone's colour: the one place the ammo lines are coloured. */
    static NamedTextColor colour(AmmoTooltipLines.Tone tone, Rarity rarity) {
        return switch (tone) {
            case RARITY -> RarityColors.of(rarity);
            case LABEL -> NamedTextColor.GRAY;
            case VALUE -> NamedTextColor.RED;
            case NOTE -> NamedTextColor.GRAY;
        };
    }

    /**
     * The lines for a material, by its BARE id ({@code gold_nugget}); empty for anything that is not ammunition. Pure
     * and lock-free: a read of an immutable map.
     */
    public Optional<List<Component>> lines(String bareMaterial) {
        return Optional.ofNullable(byMaterial.get(bareMaterial));
    }

    /** How many materials carry lines (the dyes' sixteen count sixteen). */
    public int materials() {
        return byMaterial.size();
    }
}
