package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantHoverLines;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.IntFunction;

/**
 * ONE CANDIDATE CELL'S LINES, from what the table knows (Ben's hover, 2026-12-19). The words and their order are
 * {@link EnchantHoverLines}' (core, pure); this class only gathers its inputs, and takes no Bukkit type, so the test runs
 * it over every shipped enchant in every state.
 *
 * <p>Two inputs are the click's own, by construction rather than by agreement: the cap ({@link EnchantClickIntent#capOf},
 * the AT_MAX line) and the next rung's price ({@link EnchantCharge#price}, the very call {@code applyCandidateClick}
 * charges with, at the same bookshelf power).
 */
final class EnchantCellLines {

    private EnchantCellLines() {}

    /**
     * @param candidate      the candidate in the cell
     * @param equipped       whether it is its column's active candidate
     * @param definition     its content, or null when it has no content file
     * @param statsAt        its stats text at a level ({@code EnchantEffectLine.bare} on the table's gear)
     * @param bookshelfPower the table's power, the one the click is charged at
     */
    static List<EnchantHoverLines.Line> of(EnchantCandidate candidate, boolean equipped, EnchantDefinition definition,
                                           IntFunction<String> statsAt, int bookshelfPower) {
        int level = candidate.level();
        if (definition == null) {
            // Today's words, no levels (the brief's V1): the click on it is refused at any price.
            return EnchantHoverLines.composeUnknown(candidate.enchantId(), level, equipped, statsAt.apply(Math.max(1, level)));
        }
        int cap = EnchantClickIntent.capOf(definition);
        List<String> stats = new ArrayList<>();
        for (int at = 1; at <= Math.max(cap, level); at++) stats.add(statsAt.apply(at));
        OptionalInt next = level < cap
                ? OptionalInt.of(EnchantCharge.price(EnchantCharge.nextRung(level), level, bookshelfPower))
                : OptionalInt.empty();
        return EnchantHoverLines.compose(definition.displayName(), level, cap, equipped, stats, next);
    }
}
