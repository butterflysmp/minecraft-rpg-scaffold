package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaToolEnchants;
import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaToolEnchants.Carried;
import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ToolLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * F1b ON THE SHIPPED CONTENT (the seat's ruling on F1, 2026-12-21): the sources {@link VanillaToolEnchantItems#sync} writes
 * from ask the requirement the roll asks. A hand-built state that names Fortune III ACTIVE (CAUSED: only {@code /rpg enchant}
 * could write one on shears) carries vanilla Fortune III on an iron pickaxe and NOTHING on shears; Efficiency still reaches
 * shears; Silk Touch only the tools it names.
 */
class VanillaToolEnchantCarryTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger quiet() {
        Logger log = Logger.getLogger("VanillaToolEnchantCarryTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        return log;
    }

    private static int carried(Carried kind, ToolDefinition tool, EnchantState state, EnchantRegistry enchants) {
        return CarriedVanillaToolEnchants.level(kind, VanillaToolEnchantItems.sources(kind, tool, state, enchants.all()));
    }

    @Test
    void fortuneIsCarriedOnADiggingToolAndNeverOnShears() {
        ToolRegistry tools = new ToolLoader(quiet()).loadAll(CONTENT.resolve("tools").toFile());
        var weapons = new WeaponLoader(quiet()).loadAll(CONTENT.resolve("weapons").toFile());
        EnchantRegistry enchants = EnchantLoader.withWeapons(quiet(),
                        Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither")::contains, weapons::find, false)
                .withTools(id -> tools.find(id).isPresent())
                .loadAll(CONTENT.resolve("enchants").toFile());
        EnchantState state = new EnchantState(List.of(
                new EnchantSlot(List.of(new EnchantCandidate("silk_touch", 1)), 0), EnchantSlot.empty(),
                new EnchantSlot(List.of(new EnchantCandidate("fortune", 3)), 0),
                new EnchantSlot(List.of(new EnchantCandidate("efficiency", 3)), 0)));
        ToolDefinition pickaxe = tools.find("iron_pickaxe").orElseThrow();
        ToolDefinition shears = tools.find("shears").orElseThrow();
        assertEquals(3, carried(Carried.FORTUNE, pickaxe, state, enchants), "Fortune III on the pickaxe");
        assertEquals(0, carried(Carried.FORTUNE, shears, state, enchants), "never on shears");
        assertEquals(5, carried(Carried.EFFICIENCY, shears, state, enchants), "Efficiency III (vanilla V) reaches shears, as before");
        assertEquals(1, carried(Carried.SILK_TOUCH, pickaxe, state, enchants));
        assertEquals(0, carried(Carried.SILK_TOUCH, shears, state, enchants), "Silk Touch keeps its list: not shears");
    }
}
