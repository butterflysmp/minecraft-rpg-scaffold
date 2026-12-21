package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.ActiveEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantLoreLines;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.menu.EnchantMenuLayout;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The enchant block of the tooltip: one line per ACTIVE enchant, in vanilla style.
 *
 * <p><b>This is the only lore code that reads per-ITEM state, and it is a separate class for
 * exactly that reason.</b> {@link WeaponLore#build} takes only a definition and the element
 * registry, and its "mint-time only and cannot drift" promise is enforced by that SIGNATURE rather
 * than by discipline -- {@code WeaponLoreTest} says so in as many words. Widening it to accept an
 * {@link EnchantState} would put per-item state in reach of every line in it and turn a structural
 * guarantee back into a convention. So the two never meet: WeaponLore sees only static content,
 * EnchantLore sees only item state and takes no {@code WeaponDefinition} at all.
 *
 * <p>Pure Adventure, no {@code ItemStack} -- so it is unit-testable, like {@link WeaponLore} and
 * {@code NameplateText}. The text itself comes from {@code EnchantLoreLines} in core, so the roman
 * numerals run in the two-second loop.
 */
public final class EnchantLore {

    private EnchantLore() {}

    /**
     * One line per active enchant: {@code "Unbreaking III"}, its COLUMN's colour, not italic.
     *
     * <p>Walks {@link EnchantState#effective()}, which is what makes the tooltip and the durability
     * seam agree by construction: the same enchant active in two slots renders ONCE, at the level
     * {@code effective()} resolved, which is literally the number the seam will act on. Rendering
     * per slot would let the tooltip promise two Unbreakings while one took effect.
     *
     * <p>THE ORDER IS BEN'S (2026-12-19: "I want the order of enchantments in the tooltips to be Unique -> Elemental ->
     * common -> common"): {@code effective()} walks the slots in index order, 0 to 3, and an enchant equipped in two columns
     * prints where its first column falls. It already was; {@code EnchantTooltipOrderTest} pins it as his.
     *
     * <p>THE COLOUR IS THE COLUMN'S (Ben, 2026-12-19: "I want the name of the enchant in the lore to match the color of the
     * dye the enchant is located under", "Both places"), from the ONE mapping, {@link EnchantMenuLayout#columnPane}; this
     * class keeps no table of its own. An enchant equipped in two columns takes its FIRST column's colour, where it prints.
     * Until 2026-12-19 every name was gray. A tooltip is rendered when an item is minted or re-minted, so an item already in
     * the world keeps gray names until its next re-render (a join or {@code /rpg refresh} for what a player carries, and
     * any write: the enchant table, the anvil, the grindstone).
     *
     * <p>An id the registry no longer knows is title-cased and rendered ANYWAY, rather than hidden.
     * That is the deliberate choice, and it follows from the seam: the seam compares ids and never
     * consults the registry, so a deleted content file leaves the enchant WORKING. An enchant that
     * silently works while showing nothing is a worse bug than one with an ugly name. Same
     * fail-soft instinct as {@code WeaponLore.elementLine} for an unknown element.
     *
     * @param gearClass the gear's class ({@code GearItems.gearClassOf}), which only the colour reads: an ACCESSORY's columns
     *                  are "Unique and three common" (Ben, 2026-12-19), ARMOUR's four are Common, all white (2026-12-20).
     *                  Every shipped caller passes its item's real class (2026-12-21); null colours as a weapon.
     */
    public static List<Component> lines(EnchantState state, EnchantRegistry enchants, GearClass gearClass) {
        List<Component> lines = new ArrayList<>();
        for (ActiveEnchant active : state.effective()) {
            EnchantDefinition def = enchants == null ? null : enchants.find(active.enchantId()).orElse(null);
            String name = def != null ? def.displayName() : titleCase(active.enchantId());
            int maxLevel = def != null ? def.maxLevel() : EnchantState.MAX_LEVEL;

            // NOT italic, explicitly -- matching WeaponLore.plain and modern vanilla, where the flavour block is the only
            // italic thing on the tooltip. The explicit false is load-bearing and must not be "simplified" to a deletion:
            // lore renders italic by DEFAULT, so dropping the call leaves the line italic via NOT_SET rather than making
            // it plain.
            lines.add(Component.text(EnchantLoreLines.label(name, active.level(), maxLevel),
                    EnchantMenuLayout.columnPane(firstColumn(state, active.enchantId()), gearClass).color())
                    .decoration(TextDecoration.ITALIC, false));
        }
        return lines;
    }

    // A two-argument lines(state, enchants), which passed NO class, was deleted 2026-12-21 (update 7, piece A). Every kind's
    // tooltip but an accessory's called it, so each was coloured as a weapon is: an armour piece showed yellow and blue in
    // columns 0 and 1 (Ben: "the enchants on armor appear Yellow and Blue from the first and second column in the tool tip
    // of the item even though we changed the columns for armor to all common"). Every caller now passes its item's real
    // class, GearItems.gearClassOf, the class the enchanting screen asks columnPane with.

    /**
     * The first column where {@code enchantId} takes effect: the first slot whose active candidate is it, unlocked -- the
     * same test {@link EnchantState#effective()} makes, in the same order, so the colour and the position agree.
     */
    static int firstColumn(EnchantState state, String enchantId) {
        for (int slot = 0; slot < state.slots().size(); slot++) {
            io.github.butterflysmp.rpg.core.enchant.EnchantCandidate on = state.slots().get(slot).active().orElse(null);
            if (on != null && !on.isLocked() && on.enchantId().equals(enchantId)) return slot;
        }
        throw new IllegalStateException("'" + enchantId + "' takes effect in no column");
    }

    // applied(base, enchantLines), which PREPENDED this block and one blank above every other line, was removed 2026-12-12
    // (the seat's O1 and O2; BEN: "Name, GS, Element, Enchant 1, ..."): the names now CLOSE the tooltip's HEAD, after the
    // Gear Score and Element lines, through Tooltip.withEnchants, and the one assembler places every blank. Its RULING L
    // (one blank, never two, when a tool's base opened with its footer's blank) is Tooltip.lines' by construction.

    /** "unbreaking" -> "Unbreaking", for an id whose content file has gone missing. */
    private static String titleCase(String raw) {
        if (raw.isEmpty()) return raw;
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1).toLowerCase(Locale.ROOT);
    }
}
