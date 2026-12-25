package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.DeftHandsBowRefillTest;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.OptionalInt;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WHAT THE REFILL PASS DECIDES ABOUT HIS HANDS (u8/e-bow-refill, B3, B4, B7a; Ben, 2026-12-23), on the shipped weapons and
 * the shipped Deft Hands. The reads of a live player's hands are wiring ({@link PlayerQuiverWiringTest}).
 */
class QuiverRefillSystemTest {

    private static final WeaponRegistry WEAPONS = weapons();

    private static WeaponRegistry weapons() {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        return new WeaponLoader(log).loadAll(new File("src/main/resources/content/weapons"));
    }

    private static WeaponDefinition weapon(String id) {
        return WEAPONS.find(id).orElseThrow(() -> new AssertionError(id + " did not load"));
    }

    private static EnchantState deftHands(int level) {
        return new EnchantState(List.of(new EnchantSlot(List.of(new EnchantCandidate("deft_hands", level)), 0),
                EnchantSlot.empty(), EnchantSlot.empty(), EnchantSlot.empty()));
    }

    private static int rate(String mainHand, EnchantState enchants) {
        EnchantRegistry registry = new EnchantRegistry();
        registry.register(DeftHandsBowRefillTest.shipped());
        return QuiverRefillSystem.rate(mainHand == null ? null : weapon(mainHand), enchants, registry);
    }

    /** Ben: "2 arrows a second", "Deft Hands on a bow: +1/2/3 arrows a second", on every bow. */
    @Test
    void theHeldBowsDeftHandsAddsItsArrowsToTheRate() {
        for (String bow : List.of("bow", "short_bow", "gilded_bow", "withered_shortbow", "whisper_of_the_void", "dragons_plume")) {
            assertEquals(List.of(2, 3, 4, 5), List.of(rate(bow, null), rate(bow, deftHands(1)), rate(bow, deftHands(2)),
                    rate(bow, deftHands(3))), bow);
        }
    }

    /** Ben: "Deft Hands only counts while that bow is in my hand": anything else in it, enchanted or not, is the plain 2. */
    @Test
    void anythingElseInHisMainHandRefillsAtTheBase() {
        assertEquals(2, rate(null, null), "bare-handed");
        for (String other : List.of("boltor", "crossbow", "slingshot", "revenant_repeater")) {
            assertEquals(2, rate(other, deftHands(3)), other + ": its Deft Hands is its reload's, never the quiver's");
        }
    }

    /** Ben: "The quiver does not refill while I am drawing a bow": a bow, and not a slingshot's wind-up or a crossbow. */
    @Test
    void onlyABowOfOursPausesTheRefill() {
        for (String bow : List.of("bow", "short_bow", "gilded_bow", "withered_shortbow", "whisper_of_the_void", "dragons_plume")) {
            assertTrue(QuiverRefillSystem.isBow(weapon(bow)), bow);
        }
        for (String other : List.of("boltor", "crossbow", "slingshot", "gilded_slingshot", "revenant_repeater")) {
            assertFalse(QuiverRefillSystem.isBow(weapon(other)), other);
        }
        assertFalse(QuiverRefillSystem.isBow(null), "a shield, food, a vanilla item");
    }

    /**
     * B7a (the seat's R4): a draw that did not start is spoken about at 0 arrows, and is SILENT with any in the quiver, where
     * no true sentence was ruled. A draw that ran and ended is silent always, and so is a quiver nobody has seeded.
     */
    @Test
    void aDrawThatDidNotStartIsSpokenOfOnlyAtAnEmptyQuiver() {
        assertTrue(PlumeDraw.refusedForWantOfARound(0, OptionalInt.of(0)));
        assertFalse(PlumeDraw.refusedForWantOfARound(0, OptionalInt.of(1)), "silence: he has an arrow");
        assertFalse(PlumeDraw.refusedForWantOfARound(0, OptionalInt.of(24)));
        assertFalse(PlumeDraw.refusedForWantOfARound(1, OptionalInt.of(0)), "it had started");
        assertFalse(PlumeDraw.refusedForWantOfARound(0, OptionalInt.empty()));
    }
}
