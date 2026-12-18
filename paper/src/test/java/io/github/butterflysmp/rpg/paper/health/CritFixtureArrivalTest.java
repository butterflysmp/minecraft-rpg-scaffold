package io.github.butterflysmp.rpg.paper.health;

import io.github.butterflysmp.rpg.core.recipe.RecipeRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArrivalClaims;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import io.github.butterflysmp.rpg.paper.content.RecipeLoader;
import io.github.butterflysmp.rpg.paper.content.ShieldLoader;
import io.github.butterflysmp.rpg.paper.content.SmithingLoader;
import io.github.butterflysmp.rpg.paper.content.ToolLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * THE CRIT FIXTURES SURVIVE ARRIVAL (the seat's W1, 2026-11-29). CONVERT ON ARRIVAL mints any UNTAGGED item whose
 * material a weapon claims; the crit fixtures carry their own PDC key, which is not a gear id
 * ({@code ArrivalConverter.tagged} reads five keys, none of them a fixture's), so they arrive untagged. They survive only
 * if no weapon claims their material.
 *
 * <p>This builds the claims the way {@code RpgPlugin.onEnable} does ({@code BootCountLinesTest}'s steps, over the real
 * {@code content/}) and asks them about each fixture's material token ({@code RpgListeners.materialTokenOf}: the
 * material's key). Until 2026-11-29 the chance fixture was a GOLDEN_SWORD, which {@code golden_sword.yml} claims; until
 * 2026-12-17 the damage fixture was a GOLDEN_AXE, which {@code tools/golden.yml} claims from that day (PR D, ruling 1).
 */
class CritFixtureArrivalTest {

    private static Logger quiet() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return log;
    }

    private static File content(String name) {
        return Path.of("src", "main", "resources", "content", name).toFile();
    }

    private static ArrivalClaims claims() {
        Logger log = quiet();
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(content("weapons"));
        RecipeRegistry recipes = new RecipeLoader(log).loadAll(content("recipes"));
        SmithingUpgrades smithing = new SmithingLoader(log, id -> weapons.find(id).isPresent(), name -> true)
                .load(content("smithing.yml"));
        List<GearDefinition> allGear = new ArrayList<>(weapons.all());
        allGear.addAll(new ShieldLoader(log).loadAll(content("shields")).all());
        allGear.addAll(new ArmorLoader(log).loadAll(content("armor")).all());
        allGear.addAll(new ToolLoader(log).loadAll(content("tools")).all());
        CraftResultIndex crafts = CraftResultIndex.build(allGear, recipes.all(), log::warning, definition -> false);
        // ALL the gear, as RpgPlugin passes it (since RULING P, and armour, tools and shields claim by craft_result since
        // 2026-12-17): a weapons-only list here would miss an armour or tool claim on a fixture's material.
        return ArrivalClaims.build(allGear, crafts, smithing, log::warning);
    }

    private static String token(Material m) {
        return m.name().toLowerCase(Locale.ROOT);   // the key of a vanilla material is its lower-cased name
    }

    /** CONTROL: the claims are the real ones -- a plain golden sword, the old fixture's material, IS minted. */
    @Test
    void aPlainGoldenSwordIsClaimed() {
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "golden_sword"),
                claims().decide(false, "golden_sword"));
    }

    /**
     * CONTROL (the seat's ruling 1 on PR D, 2026-12-17): a plain golden AXE, the damage fixture's material until that day,
     * IS minted now that a tool's craft_result claims arrival ({@code content/tools/golden.yml}).
     */
    @Test
    void aPlainGoldenAxeIsClaimed() {
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "golden_axe"),
                claims().decide(false, "golden_axe"));
    }

    @Test
    void theChanceFixtureIsLeftAlone() {
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED,
                claims().decide(false, token(CritModifierItems.CHANCE_MATERIAL)).kind(),
                "the crit chance fixture would be re-minted as a weapon on arrival, losing its boost");
    }

    @Test
    void theDamageFixtureIsLeftAlone() {
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED,
                claims().decide(false, token(CritModifierItems.DAMAGE_MATERIAL)).kind(),
                "the crit damage fixture would be re-minted as a weapon on arrival, losing its boost");
    }
}
