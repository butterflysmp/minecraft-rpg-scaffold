package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CONVERT ON ARRIVAL (the seat's ruling, 2026-11-20; Ben's answer 5, "Yes", any route). The pure decision: an untagged
 * vanilla item whose material a weapon (or, since 2026-12-17, an armour piece, a tool or a shield) claims is MINTED; a
 * tagged one is LEFT; an unclaimed one is LEFT. A weapon, armour piece, tool or shield claims its material by its
 * craft_result (an accessory never does); any gear claims by being the RESULT of a smithing upgrade (the netherite sword,
 * which is not crafted). Each row names the mutation it reddens.
 */
class ArrivalClaimsTest {

    private static WeaponDefinition sword(String id, String craftResult) {
        return new WeaponDefinition(id, id, "kinetic", Rarity.COMMON, WeaponClass.MELEE, id, 10.0, 1.6, 0.0, 0, 0,
                List.of(new TriggerBinding("left_click", new AbilityDefinition(id + "/left_click", id, "kinetic", 0,
                        null, null, List.of(), List.of()))),
                List.of(), Optional.ofNullable(craftResult), false);
    }

    private static final WeaponDefinition IRON = sword("iron_sword", "iron_sword");
    private static final WeaponDefinition DIAMOND = sword("diamond_sword", "diamond_sword");
    private static final WeaponDefinition NETHERITE = sword("netherite_sword", null);

    private static final SmithingUpgrades UPGRADES = new SmithingUpgrades(List.of(new SmithingUpgrades.Upgrade(
            "diamond_sword", "netherite_upgrade_smithing_template", "netherite_ingot", "netherite_sword")));

    private static ArrivalClaims claims(List<WeaponDefinition> weapons, SmithingUpgrades upgrades, List<String> problems) {
        CraftResultIndex crafts = CraftResultIndex.build(weapons, List.of(), problems::add);
        return ArrivalClaims.build(weapons, crafts, upgrades, problems::add);
    }

    private static ArrivalClaims shipped() {
        return claims(List.of(IRON, DIAMOND, NETHERITE), UPGRADES, new ArrayList<>());
    }

    @Test
    void anUntaggedClaimedSwordIsMinted() {
        ArrivalClaims.Decision d = shipped().decide(false, "iron_sword");
        assertEquals(ArrivalClaims.Kind.MINT, d.kind());
        assertEquals("iron_sword", d.weaponId());
        // Mutation: never MINT -> reddens.
    }

    @Test
    void aTaggedItemIsLeftWhateverItsMaterial() {
        assertEquals(ArrivalClaims.Kind.LEAVE_TAGGED, shipped().decide(true, "iron_sword").kind(),
                "a minted sword (any weapon, ironblade included) is never re-minted on arrival");
        // Mutation: drop the tagged arm -> reddens (every minted sword would be re-rolled on every slot change).
    }

    @Test
    void anUnclaimedItemIsLeft() {
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED, shipped().decide(false, "stick").kind());
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED, shipped().decide(false, null).kind(), "an empty slot");
        // Mutation: MINT an unclaimed item -> reddens.
    }

    @Test
    void theNetheriteSwordIsClaimedAsTheResultOfItsUpgrade() {
        ArrivalClaims.Decision d = shipped().decide(false, "netherite_sword");
        assertEquals(ArrivalClaims.Kind.MINT, d.kind(), "a netherite sword from loot must convert though it is not crafted");
        assertEquals("netherite_sword", d.weaponId());
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED,
                claims(List.of(IRON, DIAMOND, NETHERITE), new SmithingUpgrades(List.of()), new ArrayList<>())
                        .decide(false, "netherite_sword").kind(), "the control: with no upgrade, nothing claims it");
        // Mutation: skip the upgrade results -> reddens on the first assertion.
    }

    @Test
    void materialsNormaliseAsCraftResultsDo() {
        assertEquals("iron_sword", shipped().decide(false, "minecraft:IRON_SWORD").weaponId());
    }

    @Test
    void anUpgradeResultWhoseMaterialAnotherWeaponCraftClaimsIsContestedAndClaimsNothing() {
        // Fail closed, as craft_result is: two weapons for one arriving material means neither.
        WeaponDefinition rival = sword("netherite_sword_rival", "netherite_sword");
        WeaponDefinition rivalOnNetherite = new WeaponDefinition("netherite_sword_rival", "rival", "kinetic", Rarity.COMMON,
                WeaponClass.MELEE, "netherite_sword", 10.0, 1.6, 0.0, 0, 0, rival.triggers(), List.of(),
                Optional.of("netherite_sword"), false);
        List<String> problems = new ArrayList<>();
        ArrivalClaims c = claims(List.of(IRON, DIAMOND, NETHERITE, rivalOnNetherite), UPGRADES, problems);
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED, c.decide(false, "netherite_sword").kind());
        assertTrue(problems.stream().anyMatch(p -> p.startsWith("Refusing arrival claim 'netherite_sword'")), problems.toString());
        assertEquals(ArrivalClaims.Kind.MINT, c.decide(false, "iron_sword").kind(), "the control: the rest still claim");
    }

    private static ArmorDefinition helmet(String id, String material, String craftResult) {
        return new ArmorDefinition(id, id, Rarity.COMMON, material, ArmorSlot.HEAD, 5, List.of(),
                Optional.ofNullable(craftResult));
    }

    private static final ArmorDefinition IRON_HELMET = helmet("iron_helmet", "iron_helmet", "iron_helmet");

    private static ToolDefinition tool(String id, String material, ToolKind kind, String craftResult) {
        return new ToolDefinition(id, id, Rarity.COMMON, material, kind, List.of(), Optional.ofNullable(craftResult));
    }

    private static final ShieldDefinition SHIELD = new ShieldDefinition("shield", "shield", Rarity.COMMON, "shield", 0.35,
            List.of(), Optional.of("shield"));
    private static final ToolDefinition IRON_PICKAXE = tool("iron_pickaxe", "iron_pickaxe", ToolKind.PICKAXE, "iron_pickaxe");
    private static final ToolDefinition SHEARS = tool("shears", "shears", ToolKind.SHEARS, "shears");

    /**
     * Ben, 2026-12-17, asked "Do you want me to build the conversion for the 24 tools, shears and the shield, with the same
     * rule as swords?": "Yes". A TOOL's and a SHIELD's craft_result now claims its material on arrival, as a weapon's and
     * an armour piece's do. (This row replaced {@code shieldsAndToolsStillDoNotClaimByCraftResult}, which held the old
     * rule: the same gear, the opposite answer.)
     */
    @Test
    void aToolShearsAndTheShieldClaimTheirMaterialsByTheirCraftResults() {
        List<GearDefinition> gear = List.of(IRON, SHIELD, IRON_PICKAXE, SHEARS);
        List<String> problems = new ArrayList<>();
        CraftResultIndex crafts = CraftResultIndex.build(gear, List.of(), problems::add);
        ArrivalClaims c = ArrivalClaims.build(gear, crafts, new SmithingUpgrades(List.of()), problems::add);
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "shield"), c.decide(false, "shield"));
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "iron_pickaxe"), c.decide(false, "iron_pickaxe"));
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "shears"), c.decide(false, "shears"));
        assertEquals(ArrivalClaims.Kind.LEAVE_TAGGED, c.decide(true, "iron_pickaxe").kind(),
                "a minted tool (ours already) is never re-minted on arrival");
        assertEquals(4, c.size(), "the sword, the shield, the pickaxe and the shears");
        assertEquals(List.of(), problems);
        // Mutation: the weapons-and-armour-only rule (the tool and shield arms false) -> reddens (LEAVE_UNCLAIMED, size 1).
    }

    /**
     * R2 (the seat, 2026-12-17): EXACTLY four kinds claim by craft_result, and the accessory is refused BY NAME. An
     * accessory cannot carry a craft_result today ({@code AccessoryDefinition.craftResult()} is always empty), so the
     * rule is held on the kind itself, one definition of each of the five kinds.
     */
    @Test
    void exactlyWeaponsArmourToolsAndShieldsClaimByCraftResult_andAnAccessoryDoesNot() {
        AccessoryDefinition accessory = new AccessoryDefinition("mana_necklace", "Mana Necklace", Rarity.COMMON,
                "echo_shard", io.github.butterflysmp.rpg.core.accessory.AccessorySlotKind.UNIVERSAL, null, null,
                java.util.Map.of(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MAX_MANA, 10.0), List.of());
        assertTrue(ArrivalClaims.claimsByCraftResult(IRON), "a weapon");
        assertTrue(ArrivalClaims.claimsByCraftResult(IRON_HELMET), "an armour piece");
        assertTrue(ArrivalClaims.claimsByCraftResult(IRON_PICKAXE), "a tool");
        assertTrue(ArrivalClaims.claimsByCraftResult(SHIELD), "a shield");
        assertFalse(ArrivalClaims.claimsByCraftResult(accessory),
                "an accessory sits on an ordinary material (a book, netherite scrap): a claim would convert every one");
        // Mutation: the accessory arm -> true reddens the last row.
    }

    /** The refusal is unchanged for tools: two DIFFERENT tools claiming one material through the two routes claim none. */
    @Test
    void twoToolsClaimingOneMaterialAreRefusedAndClaimNothing() {
        ToolDefinition crafted = tool("rival_pickaxe", "netherite_pickaxe", ToolKind.PICKAXE, "netherite_pickaxe");
        ToolDefinition upgraded = tool("netherite_pickaxe", "netherite_pickaxe", ToolKind.PICKAXE, null);
        SmithingUpgrades up = new SmithingUpgrades(List.of(new SmithingUpgrades.Upgrade(
                "iron_pickaxe", "netherite_upgrade_smithing_template", "netherite_ingot", "netherite_pickaxe")));
        List<GearDefinition> gear = List.of(IRON_PICKAXE, crafted, upgraded);
        List<String> problems = new ArrayList<>();
        ArrivalClaims c = ArrivalClaims.build(gear, CraftResultIndex.build(gear, List.of(), problems::add), up,
                problems::add);
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED, c.decide(false, "netherite_pickaxe").kind());
        assertTrue(problems.stream().anyMatch(p -> p.startsWith("Refusing arrival claim 'netherite_pickaxe'")),
                problems.toString());
        assertEquals(ArrivalClaims.Kind.MINT, c.decide(false, "iron_pickaxe").kind(), "the control: the rest still claim");
    }

    /** A tool claiming by both routes (its craft_result and an upgrade's result) is one claimant, not a contest. */
    @Test
    void aToolClaimingByBothRoutesIsOneClaimantNotAContest() {
        ToolDefinition diamond = tool("diamond_pickaxe", "diamond_pickaxe", ToolKind.PICKAXE, "diamond_pickaxe");
        ToolDefinition netherite = tool("netherite_pickaxe", "netherite_pickaxe", ToolKind.PICKAXE, "netherite_pickaxe");
        SmithingUpgrades up = new SmithingUpgrades(List.of(new SmithingUpgrades.Upgrade(
                "diamond_pickaxe", "netherite_upgrade_smithing_template", "netherite_ingot", "netherite_pickaxe")));
        List<GearDefinition> gear = List.of(diamond, netherite);
        List<String> problems = new ArrayList<>();
        ArrivalClaims c = ArrivalClaims.build(gear, CraftResultIndex.build(gear, List.of(), problems::add), up,
                problems::add);
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "netherite_pickaxe"),
                c.decide(false, "netherite_pickaxe"));
        assertEquals(List.of(), problems, "the same id twice is not refused");
        assertEquals(2, c.size());
    }

    /** Ben, 2026-12-17: vanilla armour that arrives from a chest or a mob becomes our armour, by its craft_result. */
    @Test
    void anArmourPieceClaimsItsMaterialByItsCraftResult() {
        List<GearDefinition> gear = List.of(IRON, IRON_HELMET);
        List<String> problems = new ArrayList<>();
        CraftResultIndex crafts = CraftResultIndex.build(gear, List.of(), problems::add);
        ArrivalClaims c = ArrivalClaims.build(gear, crafts, new SmithingUpgrades(List.of()), problems::add);
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "iron_helmet"), c.decide(false, "iron_helmet"));
        assertEquals(ArrivalClaims.Kind.LEAVE_TAGGED, c.decide(true, "iron_helmet").kind(),
                "a minted piece (ours already, any armour id) is never re-minted on arrival");
        assertEquals(2, c.size(), "the sword and the helmet");
        assertEquals(List.of(), problems);
        // Mutation: the old weapons-only rule -> reddens (LEAVE_UNCLAIMED, size 1).
    }

    /** An armour piece with NO craft_result claims nothing by this rule (a Wither Rot piece on netherite's material). */
    @Test
    void anArmourPieceWithNoCraftResultClaimsNothing() {
        ArmorDefinition rot = helmet("wither_rot_helmet", "netherite_helmet", null);
        List<GearDefinition> gear = List.of(IRON, rot);
        List<String> problems = new ArrayList<>();
        ArrivalClaims c = ArrivalClaims.build(gear, CraftResultIndex.build(gear, List.of(), problems::add),
                new SmithingUpgrades(List.of()), problems::add);
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED, c.decide(false, "netherite_helmet").kind());
        assertEquals(1, c.size());
        // Mutation: claim by an armour piece's MATERIAL when it has no craft_result -> reddens.
    }

    /** The netherite piece claims by both routes (its craft_result and the upgrade's result): one claimant, not a contest. */
    @Test
    void aPieceClaimingByBothRoutesIsOneClaimantNotAContest() {
        ArmorDefinition diamond = helmet("diamond_helmet", "diamond_helmet", "diamond_helmet");
        ArmorDefinition netherite = helmet("netherite_helmet", "netherite_helmet", "netherite_helmet");
        SmithingUpgrades up = new SmithingUpgrades(List.of(new SmithingUpgrades.Upgrade(
                "diamond_helmet", "netherite_upgrade_smithing_template", "netherite_ingot", "netherite_helmet")));
        List<GearDefinition> gear = List.of(diamond, netherite);
        List<String> problems = new ArrayList<>();
        ArrivalClaims c = ArrivalClaims.build(gear, CraftResultIndex.build(gear, List.of(), problems::add), up,
                problems::add);
        assertEquals(new ArrivalClaims.Decision(ArrivalClaims.Kind.MINT, "netherite_helmet"),
                c.decide(false, "netherite_helmet"));
        assertEquals(List.of(), problems, "the same id twice is not refused");
        assertEquals(2, c.size());
    }

    /** The refusal is unchanged for armour: two DIFFERENT pieces claiming one material through the two routes claim none. */
    @Test
    void twoArmourPiecesClaimingOneMaterialAreRefusedAndClaimNothing() {
        ArmorDefinition crafted = helmet("rival_helmet", "netherite_helmet", "netherite_helmet");
        ArmorDefinition upgraded = helmet("netherite_helmet", "netherite_helmet", null);
        SmithingUpgrades up = new SmithingUpgrades(List.of(new SmithingUpgrades.Upgrade(
                "iron_helmet", "netherite_upgrade_smithing_template", "netherite_ingot", "netherite_helmet")));
        List<GearDefinition> gear = List.of(IRON_HELMET, crafted, upgraded);
        List<String> problems = new ArrayList<>();
        ArrivalClaims c = ArrivalClaims.build(gear, CraftResultIndex.build(gear, List.of(), problems::add), up,
                problems::add);
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED, c.decide(false, "netherite_helmet").kind());
        assertTrue(problems.stream().anyMatch(p -> p.startsWith("Refusing arrival claim 'netherite_helmet'")),
                problems.toString());
        assertEquals(ArrivalClaims.Kind.MINT, c.decide(false, "iron_helmet").kind(), "the control: the rest still claim");
    }
}
