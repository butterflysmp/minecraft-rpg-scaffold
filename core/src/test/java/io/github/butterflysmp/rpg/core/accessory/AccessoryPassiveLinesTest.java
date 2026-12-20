package io.github.butterflysmp.rpg.core.accessory;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * THE TOMES' ABILITY BLOCKS AND THE ACCESSORY FOOTER, the text half (the seat's T1 to T3 and O3, 2026-12-12; BEN: "15.
 * Healing Tome ability description doesn't match other abilities", and his "yes" to MOCK-UP 4). The paper half colours
 * these lines and asserts them on the shipped tome ({@code TomeAbilityBlockTest}).
 */
class AccessoryPassiveLinesTest {

    // ---- T2: Radiant Pulse ----

    @Test
    void radiantPulse_asMinted_oneLineEndingInAFullStop_andItsCooldown() {
        RadiantPulse.Terms minted = new RadiantPulse.Terms(240, 10, 10);
        assertEquals(List.of("Heals allies within 8 blocks for 10."), RadiantPulse.description(8, minted));
        assertEquals("Cooldown: 12.0s", RadiantPulse.cadence(minted));
    }

    @Test
    void radiantPulse_mockUp4_theSelfHealIsASecondLine_andTheFullStopMovesToIt() {
        RadiantPulse.Terms top = new RadiantPulse.Terms(180, 45, 60);
        assertEquals(List.of("Heals allies within 8 blocks for 45", "and heals you for 60."),
                RadiantPulse.description(8, top));
        assertEquals("Cooldown: 9.0s", RadiantPulse.cadence(top));
    }

    @Test
    void radiantPulse_theCooldownIsFormattedAsAWeaponsIs() {
        // WeaponLoreLines.cooldownLabel: one decimal, always. 250 ticks is 12.5s; 10 is 0.5s.
        assertEquals("Cooldown: 12.5s", RadiantPulse.cadence(new RadiantPulse.Terms(250, 10, 10)));
        assertEquals("Cooldown: 0.5s", RadiantPulse.cadence(new RadiantPulse.Terms(10, 10, 10)));
        assertEquals(List.of("Heals allies within 2.5 blocks for 7."),
                RadiantPulse.description(2.5, new RadiantPulse.Terms(10, 7, 7)), "a fractional radius as before");
    }

    // ---- T3: Blink ----

    @Test
    void blink_theThreeDescriptionLinesAreTodaysWordForWord_andTheChargeLineIsTheCadence() {
        Blinks.Terms t = new Blinks.Terms(6, 12, 3, 60, 600, 1);
        List<String> today = Blinks.lines(t);
        assertEquals(today.subList(0, 3), Blinks.description(t), "today's three lines, word for word");
        assertEquals(List.of("When a hostile mob targeting you comes within 6 blocks,",
                "you teleport up to 12 blocks to safety and turn invisible for 3s.",
                "Casting or attacking ends the invisibility."), Blinks.description(t));
        assertEquals("Cooldown: 30.0s | Charges: 1", Blinks.cadence(t));
        assertEquals("Cooldown: 20.0s | Charges: 3", Blinks.cadence(new Blinks.Terms(6, 24, 3, 180, 400, 3)));
    }

    // ---- T1: the word after the name ----

    @Test
    void thePassiveWord_isTheSeatsPlaceholder() {
        assertEquals("Passive", AccessoryLoreLines.PASSIVE_LABEL);
    }

    // ---- the footer's noun: O3 (2026-12-12) gave "<Class> <Type>" or "Universal Accessory"; ARTIFACTS (2026-12-20) ----

    /**
     * *** THE FOOTER'S NOUN. The row the footer mutation must redden. *** BEN, 2026-12-20: "I want all current class
     * accessories to be turned into Artifacts. It should say so in the last line of it's lore as well example \"Common
     * Artifact\""; for the rest he chose "Uncommon Accessory" (rarity and the word Accessory). These supersede his "Rarity &
     * Class & Type" of 2026-12-12: no class or type word is left in any footer.
     */
    @Test
    void theFooterNoun_isArtifactOrAccessory_andNamesNoClass() {
        assertEquals("Artifact", AccessoryLoreLines.footerNoun(AccessoryFixtures.healingTome()));
        assertEquals("Artifact", AccessoryLoreLines.footerNoun(AccessoryFixtures.fletchersQuiver()));
        assertEquals("Artifact", AccessoryLoreLines.footerNoun(AccessoryFixtures.sagesScroll()));
        assertEquals("Artifact", AccessoryLoreLines.footerNoun(
                AccessoryFixtures.classItem("g", AccessoryType.GAUNTLET, Map.of(AccessoryStat.DEFENSE, 1.0))));
        assertEquals("Accessory", AccessoryLoreLines.footerNoun(AccessoryFixtures.wardCharm()));
        // Mutation: footerNoun answers "Accessory" for every kind -> the first row reddens.
    }
}
