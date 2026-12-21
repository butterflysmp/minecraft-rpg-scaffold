package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.combat.AccrualRule;
import io.github.butterflysmp.rpg.core.combat.stat.DamageOutcome;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefenseSource;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetDecision;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.ArmorStrike;
import io.github.butterflysmp.rpg.core.weapon.ArrivalClaims;
import io.github.butterflysmp.rpg.core.weapon.CraftResultIndex;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.SmithingUpgrades;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.adapter.ElementAccrual;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE WITHER ROT SET AS SHIPPED (the seat's brief A1 to A5, 2026-12-03), executed on content/armor/wither_rot.yml and the
 * real loaders. Each row names the brief's clause or Ben's words it holds.
 */
class WitherRotContentTest {

    static final String[] SLOT_NOUNS = {"helmet", "chestplate", "leggings", "boots"};

    static Logger quiet() {
        Logger log = Logger.getLogger("WitherRotContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.setLevel(Level.OFF);
        return log;
    }

    static File content(String name) {
        return new File("src/main/resources/content", name);
    }

    static ArmorRegistry armor() {
        return new ArmorLoader(quiet()).loadAll(content("armor"));
    }

    // ---- A1: the pieces ----

    @Test
    void fourRarePiecesOnNetheriteWithBensNamesAndDefenseAndNothingElse() {
        ArmorRegistry r = armor();
        String[] names = {"Wither Rot Helmet", "Wither Rot Chestplate", "Wither Rot Leggings", "Wither Rot Boots"};
        double[] defense = {14, 18, 12, 10};   // BEN: "54 total 14/18/12/10"
        double total = 0;
        for (int i = 0; i < 4; i++) {
            ArmorDefinition p = r.find("wither_rot_" + SLOT_NOUNS[i]).orElseThrow(() -> new AssertionError("missing"));
            assertEquals(ArmorSlot.values()[i], p.slot());
            assertEquals("netherite_" + SLOT_NOUNS[i], p.material(), "BEN: Netherite material");
            assertEquals(names[i], p.displayName(), "BEN: \"6. Yes\"");
            assertEquals(Rarity.RARE, p.rarity(), "BEN: Keeping the Rare rarity");
            assertEquals(defense[i], p.defense(), 1e-12);
            assertEquals(Optional.empty(), p.craftResult(), "loot only: nothing vanilla mints it");
            assertEquals(Optional.of("wither_rot"), p.set());
            assertTrue(p.setBonus().stream().allMatch(b -> b.type() == ArmorSetBonus.Type.STRIKE),
                    "BEN: \"Nope only defense and the set bonus\"");
            total += p.defense();
        }
        assertEquals(54, total, 1e-12, "BEN: 54 total");
    }

    // ---- A2/A3: the two tiers, and which is live ----

    static final ArmorStrike TWO = new ArmorStrike(8, 80, 300, "wither", 5, 8, 200, "wither_rot_bolt", "wither_rot_strike");
    static final ArmorStrike FOUR = new ArmorStrike(12, 120, 200, "wither", 5, 8, 200, "wither_rot_bolt", "wither_rot_strike");

    @Test
    void theTwoStrikeTiersAreBensNumbers() {
        assertEquals(List.of(ArmorSetBonus.strike(TWO, 2), ArmorSetBonus.strike(FOUR, 4)),
                armor().find("wither_rot_helmet").orElseThrow().setBonus());
    }

    /** Head, chest, legs, feet: how many Wither Rot pieces, in order from the head; the rest plain netherite. */
    static Map<ArmorSlot, ArmorSetDecision.Worn> wearing(ArmorRegistry r, int witherRot) {
        Map<ArmorSlot, ArmorSetDecision.Worn> w = new EnumMap<>(ArmorSlot.class);
        for (int i = 0; i < 4; i++) {
            String id = (i < witherRot ? "wither_rot_" : "netherite_") + SLOT_NOUNS[i];
            w.put(ArmorSlot.values()[i], new ArmorSetDecision.Worn(r.find(id), false));
        }
        return w;
    }

    static Optional<ArmorStrike> liveStrike(List<ArmorSetDecision.ActiveSet> active) {
        return active.stream().flatMap(s -> s.bonuses().stream()).flatMap(b -> b.strike().stream()).findFirst();
    }

    @Test
    void oneGivesNothingTwoAndThreeTheTwoPieceStrikeFourTheFourPieceStrikeNeverBoth() {
        ArmorRegistry r = armor();
        assertEquals(Optional.empty(), liveStrike(ArmorSetDecision.active(wearing(r, 1))), "WR6: one piece, no strike");
        assertEquals(Optional.of(TWO), liveStrike(ArmorSetDecision.active(wearing(r, 2))));
        assertEquals(Optional.of(TWO), liveStrike(ArmorSetDecision.active(wearing(r, 3))));
        List<ArmorSetDecision.ActiveSet> four = ArmorSetDecision.active(wearing(r, 4));
        assertEquals(Optional.of(FOUR), liveStrike(four));
        assertEquals(1, four.getFirst().bonuses().size(), "never both");
        // Beside its pieces the netherite ones do not make the Netherite set (needs four), and add no Defense bonus.
        assertTrue(ArmorSetDecision.active(wearing(r, 2)).stream().noneMatch(s -> s.id().equals("netherite")));
    }

    // ---- A1's READs: a plain netherite piece is the Netherite set's; a minted Wither Rot piece stays itself ----

    @Test
    void anUntaggedNetheritePieceResolvesToTheNetheriteSetAndATaggedOneToItself() {
        ArmorRegistry r = armor();
        for (int i = 0; i < 4; i++) {
            ArmorSlot slot = ArmorSlot.values()[i];
            String material = "netherite_" + SLOT_NOUNS[i];
            assertEquals("netherite", ArmorDefenseSource.resolve(r, Optional.empty(), material, slot).orElseThrow()
                    .set().orElseThrow(), material + " untagged");
            assertEquals("wither_rot_" + SLOT_NOUNS[i], ArmorDefenseSource.resolve(r,
                    Optional.of("wither_rot_" + SLOT_NOUNS[i]), material, slot).orElseThrow().id(), "tagged");
        }
    }

    record Boot(ArrivalClaims arrivals, SmithingUpgrades smithing) {}

    static Boot boot() {
        Logger log = quiet();
        WeaponRegistry weapons = new WeaponLoader(log).loadAll(content("weapons"));
        var tools = new ToolLoader(log).loadAll(content("tools"));
        ArmorRegistry armor = armor();
        io.github.butterflysmp.rpg.core.recipe.RecipeRegistry recipes = new RecipeLoader(log).loadAll(content("recipes"));
        SmithingUpgrades smithing = new SmithingLoader(log, id -> weapons.find(id).isPresent(), id -> tools.find(id).isPresent(),
                SmithingToolsLoaderTest.armorSlots(armor), name -> true).load(content("smithing.yml"));
        List<GearDefinition> allGear = new ArrayList<>();
        allGear.addAll(weapons.all());
        allGear.addAll(new ShieldLoader(log).loadAll(content("shields")).all());
        allGear.addAll(armor.all());
        allGear.addAll(tools.all());
        CraftResultIndex crafts = CraftResultIndex.build(allGear, recipes.all(), log::warning, definition -> false);
        return new Boot(ArrivalClaims.build(allGear, crafts, smithing, log::warning), smithing);
    }

    @Test
    void onArrivalAPlainNetheritePieceMintsAsNetheriteAndAMintedWitherRotPieceIsLeftAsItIs() {
        Boot b = boot();
        for (String noun : SLOT_NOUNS) {
            var plain = b.arrivals().decide(false, "netherite_" + noun);
            assertEquals(ArrivalClaims.Kind.MINT, plain.kind(), noun);
            assertEquals("netherite_" + noun, plain.weaponId(), "never wither_rot_" + noun);
        }
        assertEquals(ArrivalClaims.Kind.LEAVE_TAGGED, b.arrivals().decide(true, "netherite_helmet").kind(),
                "a tagged piece (a minted Wither Rot one) is never re-minted on arrival");
        assertTrue(b.arrivals().all().values().stream().noneMatch(id -> id.startsWith("wither_rot_")),
                "no material is claimed by a Wither Rot piece");
    }

    @Test
    void atTheSmithingTableAWitherRotPieceIsRefusedAtTheUpgradeAndLeftToVanillaElsewhere() {
        SmithingUpgrades s = boot().smithing();
        for (String noun : SLOT_NOUNS) {
            assertEquals(SmithingUpgrades.Kind.REFUSE, s.decide("wither_rot_" + noun,
                    "netherite_upgrade_smithing_template", "netherite_ingot").kind(), noun + ": no row, so no result");
        }
        // The CONTROL: a diamond piece at the same template upgrades, so the REFUSE is about this id, not the template.
        assertEquals(SmithingUpgrades.Kind.UPGRADE, s.decide("diamond_helmet", "netherite_upgrade_smithing_template",
                "netherite_ingot").kind());
    }

    // ---- A5: Withering lands by the element, with no second status path ----

    @Test
    void theStrikesElementAccruesWitheringAndAnotherElementWouldNot() {
        Logger log = quiet();
        ElementRegistry elements = new ElementLoader(log).loadAll(content("elements"));
        StatusRegistry statuses = new StatusLoader(log).loadAll(content("statuses"));
        DamageOutcome survived = new DamageOutcome(70.0, 130.0);   // the strike landed 70 of 80; the mob lives
        var withering = ElementAccrual.forHit(elements, statuses, TWO.element(),
                io.github.butterflysmp.rpg.core.combat.HitAccrual.weapon(), survived);
        assertEquals("WITHER", withering.orElseThrow().kind().name(), "the shipped element applies withering");
        // RESTATED 2026-12-20 (the burn pool, Update 6): "capped at half the strike", 40, became 40% of what it DEALT.
        assertEquals(28, withering.get().added(), 1e-9, "40% of the 70 dealt (withering.yml share)");
        // The same strike authored with another element accrues no withering: the status comes from the element alone.
        var kinetic = ElementAccrual.forHit(elements, statuses, "kinetic",
                io.github.butterflysmp.rpg.core.combat.HitAccrual.weapon(), survived);
        assertTrue(kinetic.isEmpty() || !kinetic.get().kind().name().equals("WITHER"), String.valueOf(kinetic));
    }
}
