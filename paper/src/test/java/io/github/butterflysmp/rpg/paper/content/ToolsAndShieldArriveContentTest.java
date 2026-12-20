package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArrivalClaims;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.ShieldDefinition;
import io.github.butterflysmp.rpg.core.weapon.ShieldRegistry;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.ArrivalConverter;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * VANILLA TOOLS, SHEARS AND THE SHIELD CONVERT ON ARRIVAL (Ben, 2026-12-17, asked "Do you want me to build the conversion
 * for the 24 tools, shears and the shield, with the same rule as swords?": "Yes"). Over the SHIPPED content, by the
 * plugin's own steps ({@code RpgPlugin.onEnable}'s order, as {@link WitherRotContentTest#boot()} builds them):
 * <ul>
 *   <li>each of the 24 tools, the shears and the shield claims its own material, so a plain one becomes that item;</li>
 *   <li>the four netherite tools still claim through their smithing rows;</li>
 *   <li>the whole build reports no problem: no contested craft_result and no refused arrival claim;</li>
 *   <li>every claimed id RESOLVES through {@link ArrivalConverter#gearOf}, the lookup {@code RpgListeners.gearOf} uses,
 *       so no claim decides MINT and then mints nothing (the shield did, until the shield registry joined it).</li>
 * </ul>
 */
class ToolsAndShieldArriveContentTest {

    private record Shipped(WeaponRegistry weapons, ToolRegistry tools, ArmorRegistry armor, ShieldRegistry shields,
                           SmithingUpgrades smithing, ArrivalClaims arrivals, List<String> problems) {}

    /** The plugin's steps over the real content, every problem kept (the craft index's and the arrival claims'). */
    private static Shipped shipped() {
        Logger log = WitherRotContentTest.quiet();
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(WitherRotContentTest.content("weapons"));
        ToolRegistry tools = new ToolLoader(log).loadAll(WitherRotContentTest.content("tools"));
        ArmorRegistry armor = WitherRotContentTest.armor();
        ShieldRegistry shields = new ShieldLoader(log).loadAll(WitherRotContentTest.content("shields"));
        var recipes = new RecipeLoader(log).loadAll(WitherRotContentTest.content("recipes"));
        SmithingUpgrades smithing = new SmithingLoader(log, id -> weapons.find(id).isPresent(),
                id -> tools.find(id).isPresent(), SmithingToolsLoaderTest.armorSlots(armor), name -> true)
                .load(WitherRotContentTest.content("smithing.yml"));
        List<GearDefinition> gear = new ArrayList<>();
        gear.addAll(weapons.all());
        gear.addAll(shields.all());
        gear.addAll(armor.all());
        gear.addAll(tools.all());
        List<String> problems = new ArrayList<>();
        CraftResultIndex crafts = CraftResultIndex.build(gear, recipes.all(), problems::add, definition -> false);
        ArrivalClaims arrivals = ArrivalClaims.build(gear, crafts, smithing, problems::add);
        return new Shipped(weapons, tools, armor, shields, smithing, arrivals, problems);
    }

    @Test
    void eachOfTheTwentyFourToolsAndTheShearsClaimsItsOwnMaterial() {
        Shipped s = shipped();
        int claimed = 0;
        for (ToolDefinition tool : s.tools().all()) {
            if (tool.craftResult().isEmpty()) continue;   // the four netherite tools: smithing only, below
            claimed++;
            String material = tool.craftResult().get();
            assertEquals(tool.material(), material, tool.id());
            assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, tool.id()), s.arrivals().decide(false, material),
                    tool.id() + ": a plain one becomes this tool");
            assertEquals(ArrivalClaims.Kind.LEAVE_TAGGED, s.arrivals().decide(true, material).kind(), tool.id());
        }
        assertEquals(25, claimed, "the control: six tiers of four kinds, and the shears, were walked");
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "shears"), s.arrivals().decide(false, "shears"));
        // Mutation: the tool arm of ArrivalClaims.claimsByCraftResult -> false reddens at the first tool (LEAVE_UNCLAIMED).
    }

    @Test
    void theShieldClaimsItsOwnMaterial() {
        Shipped s = shipped();
        // RESTATED 2026-12-18 (Ben: + buckler): two shields load, and the claim is the plain Shield's alone (BucklerContentTest).
        assertEquals(2, s.shields().all().size(), "the control: the two shipped shields loaded (shield, buckler)");
        ShieldDefinition shield = s.shields().find("shield").orElseThrow();
        assertEquals(Optional.empty(), s.shields().find("buckler").orElseThrow().craftResult(), "the Buckler claims nothing");
        assertEquals(Optional.of("shield"), shield.craftResult());
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "shield"), s.arrivals().decide(false, "shield"),
                "a plain vanilla shield becomes ours");
        // Mutation: the shield arm of ArrivalClaims.claimsByCraftResult -> false reddens (LEAVE_UNCLAIMED).
    }

    @Test
    void theFourNetheriteToolsStillClaimThroughSmithing() {
        Shipped s = shipped();
        List<GearDefinition> tools = new ArrayList<>(s.tools().all());
        List<String> problems = new ArrayList<>();
        ArrivalClaims smithingOnly = ArrivalClaims.build(tools, CraftResultIndex.build(List.of(), List.of(), problems::add),
                s.smithing(), problems::add);
        for (String kind : List.of("pickaxe", "axe", "shovel", "hoe")) {
            String id = "netherite_" + kind;
            assertTrue(s.tools().find(id).orElseThrow().craftResult().isEmpty(), id + " is made at the smithing table only");
            assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, id), smithingOnly.decide(false, id),
                    id + ": the smithing row's result, as before");
            assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, id), s.arrivals().decide(false, id),
                    id + ": and with every route, still one claimant");
        }
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED, smithingOnly.decide(false, "iron_pickaxe").kind(),
                "the control: with no craft index, a crafted tool does not claim");
        assertEquals(List.of(), problems);
    }

    /** R4: over ALL the shipped gear the build reports nothing, and the claims number 74 (BootCountLinesTest prints the line). */
    @Test
    void theShippedGearRefusesNothing() {
        Shipped s = shipped();
        assertEquals(List.of(), s.problems(), "no contested craft_result and no refused arrival claim, over every kind");
        assertEquals(75, s.arrivals().size(), "48 before, + 24 tools, the shears and the shield; RESTATED 2026-12-19: + the elytra, 74 -> 75");
    }

    /**
     * Ruling 2 (the seat, 2026-12-17): EVERY claimed id resolves through the lookup the conversion uses, and to a definition
     * of that id. A claim that decides MINT and resolves nothing converts nothing, with no line in the log.
     */
    @Test
    void everyClaimedIdResolvesThroughTheConvertersLookup() {
        Shipped s = shipped();
        int shields = 0;
        int tools = 0;
        for (Map.Entry<String, String> claim : s.arrivals().all().entrySet()) {
            Optional<GearDefinition> found = ArrivalConverter.gearOf(claim.getValue(), s.weapons(), s.tools(), s.armor(),
                    s.shields());
            assertTrue(found.isPresent(), "claim " + claim + " resolves to no gear: it would mint nothing");
            assertEquals(claim.getValue(), found.get().id());
            if (found.get() instanceof ShieldDefinition) shields++;
            if (found.get() instanceof ToolDefinition) tools++;
        }
        assertEquals(1, shields, "the control: the shield's claim was among those resolved");
        assertEquals(29, tools, "the control: 24 tools, the shears and the four netherite tools");
        // Mutation: drop the shields arm from ArrivalConverter.gearOf -> reddens at the shield's claim.
    }
}
