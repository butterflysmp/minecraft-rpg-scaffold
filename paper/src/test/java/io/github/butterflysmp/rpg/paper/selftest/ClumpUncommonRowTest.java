package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * THE CLUMP OF GOLD (2026-12-12: now the Piglin Belt, id still clump_of_gold) BECOMES UNCOMMON (Ben, 2026-12-01: "I'd like to increase the rarity of the Clump of Gold to
 * Uncommon"). C4: the shipped Clump is uncommon. And the row the stack's NEXT gate carries (PLAN-clump-of-gold.md section
 * 6), EXECUTED here: the Clump's name and its tooltip WHOLE at mint, styled as the run's HELD line prints them.
 */
class ClumpUncommonRowTest {

    @Test
    void c4_theShippedClumpIsUncommon() {
        assertEquals(Rarity.UNCOMMON, ManaNecklaceContentTestAccess.shippedAccessory("clump_of_gold").rarity());
    }

    /** The next gate's row: the name's colour and the whole tooltip at mint, the rarity line last. */
    @Test
    void theNextGatesRow_theTooltipWholeAtMint() {
        AccessoryDefinition c = ManaNecklaceContentTestAccess.shippedAccessory("clump_of_gold");
        assertEquals(NAME, SelfTestLines.styled(WeaponItems.displayName(c.displayName(), c.rarity())));
        assertEquals(LORE, TomesGateArithmeticTest.styled(AccessoryLore.build(c, GuaranteedEnchant.minted(c.enchants()),
                TomesGateArithmeticTest.r())));
    }

    // RESTATED 2026-12-12 (the Piglin Belt, N1 and N2): the name "Clump of Gold" -> "Piglin Belt"; the flair block (its
    // two lines and their blank) is gone. BEN 2026-12-12: "Just remove the flair lines and change the name".
    static final String NAME = "\"Piglin Belt\" [green]";
    static final List<String> LORE = List.of("\"One of Us I\" [yellow]", "\"\" []", "\"Piglins are neutral\" [gold]",
            "\"\" []", "\"Uncommon Accessory\" [green]");   // 2026-12-20, Artifacts: was "Uncommon Universal Accessory"
}
