package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CONVERT ON ARRIVAL (the seat's ruling, 2026-11-20; Ben's answer 5, "Yes", any route). The pure decision: an untagged
 * vanilla item whose material a weapon (or, since 2026-12-17, an armour piece) claims is MINTED; a tagged one is LEFT; an
 * unclaimed one is LEFT. A weapon or armour piece claims its material by its craft_result; any gear claims by being the
 * RESULT of a smithing upgrade (the netherite sword, which is not crafted). Each row names the mutation it reddens.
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

    /** Every kind but the WEAPON and the ARMOUR piece keeps its craft_result for the table only. */
    @Test
    void shieldsAndToolsStillDoNotClaimByCraftResult() {
        // Weapons claim since 2026-11-20 (part h), armour since 2026-12-17 (Ben: vanilla armour from a chest or a mob
        // becomes ours). A shield's or tool's craft_result still mints on craft only: nobody asked for those.
        ShieldDefinition shield = new ShieldDefinition("shield", "shield", Rarity.COMMON, "shield", 0.35, List.of(),
                Optional.of("shield"));
        ToolDefinition pickaxe = new ToolDefinition("iron_pickaxe", "iron_pickaxe", Rarity.COMMON, "iron_pickaxe",
                ToolKind.PICKAXE, List.of(), Optional.of("iron_pickaxe"));
        List<GearDefinition> gear = List.of(IRON, shield, pickaxe);
        List<String> problems = new ArrayList<>();
        CraftResultIndex crafts = CraftResultIndex.build(gear, List.of(), problems::add);
        assertTrue(crafts.forResult("shield").isPresent() && crafts.forResult("iron_pickaxe").isPresent(),
                "the control: both ARE in the craft index, so only the arrival rule leaves them out");
        ArrivalClaims c = ArrivalClaims.build(gear, crafts, new SmithingUpgrades(List.of()), problems::add);
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED, c.decide(false, "shield").kind());
        assertEquals(ArrivalClaims.Kind.LEAVE_UNCLAIMED, c.decide(false, "iron_pickaxe").kind());
        assertEquals(1, c.size(), "iron_sword only");
        assertEquals(List.of(), problems);
        // Mutation: let every kind claim by craft_result -> reddens (size 3).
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
