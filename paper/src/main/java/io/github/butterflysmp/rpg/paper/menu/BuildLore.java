package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.accessory.AccessoryLoreLines;
import io.github.butterflysmp.rpg.core.build.AspectDefinition;
import io.github.butterflysmp.rpg.core.build.AspectLore;
import io.github.butterflysmp.rpg.core.build.BuildFooter;
import io.github.butterflysmp.rpg.core.build.FragmentDefinition;
import io.github.butterflysmp.rpg.core.build.NumberChange;
import io.github.butterflysmp.rpg.core.build.NumberResolution;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import io.github.butterflysmp.rpg.paper.weapon.GearLore;
import io.github.butterflysmp.rpg.paper.weapon.RarityColors;
import io.github.butterflysmp.rpg.paper.weapon.Tooltip;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.ArrayList;
import java.util.List;

/**
 * THE HOVER TEXT OF A FILLED BUILD CELL AND OF A PICKER'S OPTION, for an Ultimate, Active, Aspect or Fragment, in an
 * item's layout (Ben, 2026-12-21: "I want to change the style of the Build screen and the Ultimates, Actives, Aspects and
 * Fragments to better match the format the weapons and items use"; his answers "Full item layout (Recommended)" and
 * "Hover text only"). The cell ({@link BuildMenu}) and the option ({@link BuildPickerMenu}) both build through here, so
 * the two cannot differ.
 *
 * <pre>
 *   name       the thing's own name in its authored colours; a loadout cell's key after it in YELLOW ("Smolder Q")
 *   INACTIVE   the red line, when its target is not equipped, first and alone
 *   NUMBERS    an ability's "Damage: 9  (12)" (gray label, RED value, DARK GRAY base); an aspect's or a fragment's
 *              changes, GREEN for better and RED for worse, "Changes X" GOLD
 *   DESCRIPTION gray, as authored
 *   FOOTER     "Fire Mage Ultimate" in the element's colour, then the click lines under it
 * </pre>
 *
 * THE BLANKS ARE {@link Tooltip}'S (T1): the blocks go to the house's one assembler, which places ONE blank between two
 * present blocks and one above the footer. Its gear-named slots carry these honestly: {@code head} is the INACTIVE line,
 * {@code stats} the number block, the one {@code abilities} block the description (an item's ability block is the
 * ability's description), and {@code footer} the footer line and the click lines under it, as an item's dev line sits
 * under its footer. Nothing in this class, {@link BuildMenu} or {@link BuildPickerMenu} adds a blank line itself.
 */
final class BuildLore {

    private BuildLore() {}

    // ------------------------------------------------------------------ the whole text

    /**
     * The lore of an Ultimate or Active: its number block, its description, its footer and the click lines.
     * {@code fromDefault} (the cell only) appends " -- the default" to the footer, dark gray.
     */
    static List<Component> ability(AbilityDefinition base, AbilityDefinition derived, BuildFooter footer,
                                   ElementRegistry elements, boolean fromDefault, List<Component> clicks) {
        return assemble(List.of(), abilityNumbers(base, derived), description(base.description()),
                footerLine(footer, elements, fromDefault), clicks);
    }

    /** The lore of an Aspect: the INACTIVE line when {@code inactive} is non-null, its changes, description, footer. */
    static List<Component> aspect(AspectDefinition aspect, AbilityRegistry abilities, Component inactive, BuildFooter footer,
                                  ElementRegistry elements, List<Component> clicks) {
        return assemble(inactive == null ? List.of() : List.of(inactive), aspectNumbers(aspect, abilities),
                description(aspect.description()), footerLine(footer, elements, false), clicks);
    }

    /** The lore of a Fragment: as {@link #aspect}. */
    static List<Component> fragment(FragmentDefinition fragment, AbilityRegistry abilities, Component inactive,
                                    BuildFooter footer, ElementRegistry elements, List<Component> clicks) {
        return assemble(inactive == null ? List.of() : List.of(inactive), fragmentNumbers(fragment, abilities),
                description(fragment.description()), footerLine(footer, elements, false), clicks);
    }

    /** The blocks, laid out by the house's one assembler. The click lines sit directly under the footer. */
    static List<Component> assemble(List<Component> inactive, List<Component> numbers, List<Component> description,
                                    Component footer, List<Component> clicks) {
        List<Component> tail = new ArrayList<>();
        tail.add(footer);
        tail.addAll(clicks);
        return new Tooltip(inactive, numbers, List.of(description), List.of(), List.of(), tail).lines();
    }

    // ------------------------------------------------------------------ the name

    /**
     * The thing's own name in its authored colours, never recoloured (T2); {@code key} after it in YELLOW, one space, as an
     * ability's input follows its name on a weapon ("Smolder Q"), or no key when null.
     */
    static Component name(String displayName, String key) {
        Component name = MiniMessage.miniMessage().deserialize(displayName).decoration(TextDecoration.ITALIC, false);
        return key == null ? name : name.append(GearLore.plain(" " + key, NamedTextColor.YELLOW));
    }

    /**
     * A filled cell's SELFTEST NAME (the seat's amendment 1, ruling 2): exactly the plain text of the name the cell had
     * before this piece, {@code "<label>: <name>"} ("Q: Smolder", "Fragment 1: Vigor"), so a frozen {@code click:} still
     * finds it. Never shown to a player ({@code Menu.selftestName}).
     */
    static String selftestName(String label, String displayName) {
        return label + ": " + plain(displayName);
    }

    // ------------------------------------------------------------------ the number blocks

    /**
     * An ability's numbers, {@code AspectLore.lines} with words and values unchanged (T4a): the label and its colon GRAY,
     * the value RED as an item's stat value is, and where an aspect changed it the base after it DARK GRAY, "  (12)".
     */
    static List<Component> abilityNumbers(AbilityDefinition base, AbilityDefinition derived) {
        List<Component> lines = new ArrayList<>();
        for (AspectLore.Line line : AspectLore.lines(base, derived)) {
            Component text = GearLore.plain(line.label() + ": ", NamedTextColor.GRAY)
                    .append(GearLore.plain(line.value(), NamedTextColor.RED));
            if (line.base() != null) text = text.append(GearLore.plain("  (" + line.base() + ")", NamedTextColor.DARK_GRAY));
            lines.add(text);
        }
        return lines;
    }

    /**
     * BETTER, the colour an accessory gives a modifier that is not a drawback ({@code AccessoryLore}); WORSE, a drawback's.
     * RULING 1 (the seat's amendment 1, 2026-12-21; SEAT PLACEHOLDER, OPEN FOR BEN): "green for better, red for worse".
     */
    static final NamedTextColor BETTER = NamedTextColor.GREEN;
    static final NamedTextColor WORSE = NamedTextColor.RED;

    /**
     * An aspect's lines, words unchanged: "Changes X" GOLD (1d); each change GREEN or RED by MEANING
     * ({@code NumberChange.better}, 1b), and a change whose parts point opposite ways GREEN (1c); every "Adds ...",
     * "Cost becomes ..." and "Recast within ..." line GREEN (1c).
     */
    static List<Component> aspectNumbers(AspectDefinition aspect, AbilityRegistry abilities) {
        List<Component> lore = new ArrayList<>();
        lore.add(GearLore.plain("Changes " + plainName(abilities, aspect.target()), NamedTextColor.GOLD));
        for (NumberChange change : aspect.modify()) {
            lore.add(GearLore.plain(changeText(change), change.better().orElse(true) ? BETTER : WORSE));
        }
        if (!aspect.addOnHit().isEmpty()) {
            lore.add(GearLore.plain("Adds " + aspect.addOnHit().size() + " effect(s) on hit", BETTER));
        }
        if (!aspect.addOnCast().isEmpty()) {
            lore.add(GearLore.plain("Adds " + aspect.addOnCast().size() + " cast visual(s)", BETTER));
        }
        // U5 (Thrash; SEAT PLACEHOLDER wording, the existing lines' form): the replaced cost, and the landing's appends.
        if (aspect.replaceCost() != null) {
            lore.add(GearLore.plain("Cost becomes " + AspectLore.costText(aspect.replaceCost()), BETTER));
        }
        if (!aspect.addOnLand().isEmpty()) {
            lore.add(GearLore.plain("Adds " + aspect.addOnLand().size() + " effect(s) on landing", BETTER));
        }
        // Joined 2026-12-22: Time Bomb's line (p), moved with m's move of BuildMenu.aspectLore into this method, in its
        // siblings' form. Time Bomb (update 7): SEAT PLACEHOLDER 2026-12-21 wording, the line above's form.
        if (!aspect.addOnEnd().isEmpty()) {
            lore.add(GearLore.plain("Adds " + aspect.addOnEnd().size() + " effect(s) at the end", BETTER));
        }
        if (aspect.recast() != null) {
            lore.add(GearLore.plain("Recast within " + formatSeconds(aspect.recast().windowTicks()) + ": "
                    + plainName(abilities, aspect.recast().ability()), BETTER));
        }
        return lore;
    }

    /**
     * A fragment's lines, words unchanged: for a behaviour fragment "Changes X" GOLD and "Adds n effect(s) on hit" GREEN
     * (1c); each modifier as an accessory's, by the accessory's own rule ({@code AccessoryLoreLines.isDrawback}, 1a).
     */
    static List<Component> fragmentNumbers(FragmentDefinition fragment, AbilityRegistry abilities) {
        List<Component> lore = new ArrayList<>();
        if (fragment.behavioural()) {
            lore.add(GearLore.plain("Changes " + plainName(abilities, fragment.target()), NamedTextColor.GOLD));
            lore.add(GearLore.plain("Adds " + fragment.addOnHit().size() + " effect(s) on hit", BETTER));
        }
        for (var m : fragment.modifiers().entrySet()) {
            lore.add(GearLore.plain(AccessoryLoreLines.modifier(m.getKey(), m.getValue(), null),
                    AccessoryLoreLines.isDrawback(m.getValue()) ? WORSE : BETTER));
        }
        return lore;
    }

    /** The authored description, gray, as a weapon's ability description is. */
    static List<Component> description(List<String> lines) {
        List<Component> out = new ArrayList<>();
        for (String line : lines) out.add(GearLore.plain(line, NamedTextColor.GRAY));
        return out;
    }

    /** The red INACTIVE line: "Inactive -- requires X equipped". */
    static Component inactive(AbilityRegistry abilities, String target) {
        return GearLore.plain("Inactive -- requires " + plainName(abilities, target) + " equipped", NamedTextColor.RED);
    }

    // ------------------------------------------------------------------ the footer

    /**
     * The footer, {@code <Element> <Class> <Kind>} with each word only where {@link BuildFooter} found it true (RULING 3,
     * SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN): the element as the house names it (its display name's words), the class
     * capitalised as the Build screen prints it. In the ELEMENT's own colour when the element is shown, else the Common
     * rarity's. {@code fromDefault} appends " -- the default", dark gray, on the same line.
     */
    static Component footerLine(BuildFooter footer, ElementRegistry elements, boolean fromDefault) {
        List<String> words = new ArrayList<>();
        TextColor color = RarityColors.of(Rarity.COMMON);
        if (footer.elementId() != null) {
            Component element = elements.find(footer.elementId())
                    .map(def -> MiniMessage.miniMessage().deserialize(def.displayName()))
                    .orElse(null);
            // An element with no definition (no shipped pool names one): its id in title case, the Common colour.
            words.add(element == null ? GearLore.titleCase(footer.elementId()) : plainText(element));
            TextColor own = element == null ? null : firstColor(element);
            if (own != null) color = own;
        }
        if (footer.classId() != null) words.add(BuildMenu.capitalised(footer.classId()));
        words.add(footer.kind().word());
        Component line = Component.text(String.join(" ", words), color).decoration(TextDecoration.ITALIC, false);
        return fromDefault ? line.append(GearLore.plain(" -- the default", NamedTextColor.DARK_GRAY)) : line;
    }

    /** The first colour a component's text is drawn in, depth first, or null. */
    static TextColor firstColor(Component c) {
        if (c.color() != null) return c.color();
        for (Component child : c.children()) {
            TextColor found = firstColor(child);
            if (found != null) return found;
        }
        return null;
    }

    // ------------------------------------------------------------------ words

    /** A change as authored: "Damage -25%", "Cost +10", "Cooldown +40 ticks". */
    static String changeText(NumberChange change) {
        String label = switch (change.field()) {
            case COOLDOWN_TICKS -> "Cooldown";
            case COST -> "Cost";
            case DAMAGE_AMOUNT -> "Damage";
            case HEAL_AMOUNT -> "Heal";
            case KNOCKBACK_STRENGTH -> "Knockback";
            case BURST_RADIUS -> "Burst radius";
            case AREA_RADIUS -> "Area radius";
            case AREA_DURATION_TICKS -> "Area duration";
            case STATUS_DURATION_TICKS -> "Status duration";
        };
        String unit = change.field().integer() ? " ticks" : "";
        StringBuilder text = new StringBuilder(label);
        if (change.flat() != 0) text.append(' ').append(signed(change.flat())).append(unit);
        if (change.percent() != 0) text.append(' ').append(signed(change.percent())).append('%');
        return text.toString();
    }

    private static String signed(double value) {
        String plain = NumberResolution.plain(java.math.BigDecimal.valueOf(value));
        return value > 0 ? "+" + plain : plain;
    }

    /** "12s", "0.5s": the recast window's form, as it read before this piece. */
    static String formatSeconds(int ticks) {
        double seconds = ticks / 20.0;
        return (seconds == Math.floor(seconds) ? String.valueOf((int) seconds) : String.valueOf(seconds)) + "s";
    }

    /** An ability's display name as plain text, or its id if nothing defines it. */
    static String plainName(AbilityRegistry abilities, String id) {
        return abilities.find(id).map(def -> plain(def.displayName())).orElse(id);
    }

    /** A MiniMessage display name as plain text. */
    static String plain(String displayName) {
        return plainText(MiniMessage.miniMessage().deserialize(displayName));
    }

    private static String plainText(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }
}
