package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.BehaviourCasts;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.CastTunes;
import io.github.butterflysmp.rpg.core.ability.effect.DamagePayload;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.combat.HitDamage;
import io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour;
import io.github.butterflysmp.rpg.core.enchant.Bulwark;
import io.github.butterflysmp.rpg.core.enchant.CritChanceEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.enchant.Growth;
import io.github.butterflysmp.rpg.core.enchant.ManaBank;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorLoreLines;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.GrantedTriggers;
import io.github.butterflysmp.rpg.core.weapon.HeldWeaponCrit;
import io.github.butterflysmp.rpg.core.weapon.ShieldDefinition;
import io.github.butterflysmp.rpg.core.weapon.ShieldLoreLines;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.ArmorLoader;
import io.github.butterflysmp.rpg.paper.content.ElementLoader;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import io.github.butterflysmp.rpg.paper.content.ShippedDurability;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ShieldLoader;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.TreeSet;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T13, THE CONSISTENCY TEST (true tooltips, the seat's ruling of 2026-11-26): for EVERY shipped weapon, armor piece and
 * shield, EVERY enchant its four slots' pools admit, EVERY level, at TWO gear scores, the number on each tooltip line
 * equals the value the ENGINE resolves for that stack. Generated from content: no hand list.
 *
 * <p><b>The expectation is written from the engine's side, not by calling the renderer.</b> {@link #engineDamage}
 * walks the triggers the way {@code CastExecutor} fires them (the cast tune at commit; Focused Beam on a volley's ray;
 * Shatter Caps on a spread; Airburst on a body that reaches its split; a granted orb's shot) and prices each hit's ITEM
 * term with {@code HitDamage.hitBase} at the player's bonus 0, from the enchant curves themselves
 * ({@code damageAt}, {@code orbShotAmount}). Armor and shields are priced by the reconcile's own functions
 * ({@code GearScore.armorDefense} (until 2026-12-20 {@code Protection.effectiveDefense}), {@code Growth}/{@code ManaBank.contribution}, {@code Bulwark.effectiveDr}).
 *
 * <p><b>Nothing-else-moves:</b> where the engine says an enchant changes none of the item's numbers (Polished Scepter,
 * Early Toll, Deft Hands, Expanded Quiver, the conditional ones), the whole tooltip must equal the bare one. That is
 * Ben's "C" (range, wind-up, reload left alone) and T8, witnessed for every level of every such enchant.
 *
 * <p><b>What it does not see:</b> the enchant block (built by {@code EnchantLore.applied}, unchanged and pinned
 * elsewhere), the quiver line (the stamp, T10 withdrawn), and a BROKEN armor piece (the engine drops its Defense, Growth
 * and Mana Bank; its tooltip shows them, as it does today: the seat's ruling, recorded in the plan).
 */
class TrueTooltipsConsistencyTest {

    /** S2 (Soul Bond, 2026-12-08): the roll's ride quantity over shipped content, as RpgPlugin binds it. */
    private static final java.util.function.Predicate<String> RIDES =
            io.github.butterflysmp.rpg.paper.content.ShippedRides.shipped();

    private static final Logger LOG = Logger.getLogger(TrueTooltipsConsistencyTest.class.getName());
    private static final int[] SCORES = {100, 250};
    /** PINNED: the count of cases this walk generates over shipped content. Recount, never adjust: see the plan. */
    // Joined 2026-12-22: 2610 -> 2616 cases (Mana Burn on the Lantern on Blaze Train: + 6; the run decides) at this position in the line
    // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
    // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
    // RESTATED 2026-12-23 (u8/c-haze: 2658 -> 2670, + Haze on two bows at 3 levels x 2 scores, READ off the run's failure "expected: <2658> but was: <2670>")
    // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 2670 -> 2694, READ off this run's failure "expected: <2670> but was: <2694>"
    // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 2694 -> 2718, READ off this run's failure "expected: <2694> but was: <2718>"
    // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 2718 -> 2742, READ off this run's failure "expected: <2718> but was: <2742>"
    // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 2742 -> 2772, READ off this run's failure "expected: <2742> but was: <2772>"
    static final int EXPECTED_CASES = 2772;   // RESTATED 2026-12-22 (u7/bg-territorial: 2652 -> 2658, + Territorial on the Beehive at 3 levels x 2 scores, READ off this run's failure "expected: <2652> but was: <2658>"). RESTATED 2026-12-22 (u7/bf-swarm: 2646 -> 2652, + Swarm on the Beehive at 3 levels x 2 scores, READ off this run's failure "expected: <2646> but was: <2652>"). RESTATED 2026-12-22 (u7/be-bees: 2640 -> 2646, + Mark on the Beehive at 3 levels x 2 scores, READ off this run's failure "expected: <2640> but was: <2646>"). RESTATED 2026-12-22 (the Beehive; 2616 -> 2640): READ off this run's failure ("expected: <2616> but was: <2640>"), + 24 (the Beehive is the only gear this piece adds). RESTATED 2026-12-22 (Mana Siphon, update 7; 2550 -> 2598): READ off the run's T13 line (2598; weapons 1230, armor 1344, shields 24; failure message "expected: <2550> but was: <2598>"), then reconciled: mana_siphon joins the Common pool of the eight mage weapons, 8 weapons x 3 levels x 2 scores = 48 weapon cases (1182 + 48 = 1230). RESTATED 2026-12-22 (Mana Burn on the Blaze Lantern, update 7; 2562 -> 2568): mana_burn joins the Lantern's unique pool, 1 weapon x 3 levels x 2 scores = 6 weapon cases (1194 + 6 = 1200); READ off the run's T13 line, "T13: 2568 cases (weapons 1200, armor 1344, shields 24), 750 where the engine moves nothing" (744 + 6: Mana Burn moves no tooltip number). RESTATED 2026-12-22 (Blaze Train, update 7; 2556 -> 2562): blaze_train joins the Blaze Lantern's weapon pool, 1 weapon x 3 levels x 2 scores = 6 weapon cases (1188 + 6 = 1194); READ off the run's T13 line, "T13: 2562 cases (weapons 1194, armor 1344, shields 24)". RESTATED 2026-12-22 (Fireball, update 7; 2550 -> 2556): fireball joins the Blaze Lantern's weapon pool, 1 weapon x 3 levels x 2 scores = 6 weapon cases (1182 + 6 = 1188); READ off the run's T13 line, "T13: 2556 cases (weapons 1188, armor 1344, shields 24)". RESTATED 2026-12-21 (Arcane Battery, update 7; 2532 -> 2550): READ off the run's T13 line (2550; weapons 1182, armor 1344, shields 24; failure message "expected: <2532> but was: <2550>"), then reconciled: arcane_battery joins the Common pool of the three summoner weapons, 3 weapons x 3 levels x 2 scores = 18 weapon cases (1164 + 18 = 1182). RESTATED 2026-12-21 (Mark, update 7; 2514 -> 2532): READ off the run's T13 line (2532; weapons 1164, armor 1344, shields 24; failure message "expected: <2514> but was: <2532>"), then reconciled: mark joins the Common pool of the three summoner weapons, 3 weapons x 3 levels x 2 scores = 18 weapon cases (1146 + 18 = 1164). RESTATED 2026-12-21 (Fragmentation, update 7; 2508 -> 2514): READ off the run's T13 line (2514; weapons 1146, armor 1344, shields 24; failure message "expected: <2508> but was: <2514>"), then reconciled: fragmentation joins the Crystal Shard Staff's Unique pool alone, 3 levels x 2 scores = 6 weapon cases. RESTATED 2026-12-20 (Mending, update 6; 2502 -> 2508): READ off the run's T13 line (2508; weapons 1140, armor 1344, shields 24; failure message "expected: <2502> but was: <2508>"), then reconciled: mending joins the elytra's pool (the one armour piece with durability), 3 levels x 2 scores = 6 armour cases; no weapon or shield offers it. RESTATED 2026-12-20 (unbreakable gear, update 6; 2916 -> 2502): READ off the run's T13 line (2502; weapons 1140, armor 1338, shields 24; failure message "expected: <2916> but was: <2502>"), then reconciled: unbreaking leaves every unbreakable gear's pool, 3 levels x 2 scores = 6 cases each: the 31 weapons that offered it (44 less the 13 with no durability, which had lost it on 2026-12-11) x 6 = 186 (1326 -> 1140), the 36 hit-worn armour pieces x 6 = 216 (1554 -> 1338; the elytra keeps it), the 2 shields x 6 = 12 (36 -> 24); 414 in all. BEFORE: RESTATED 2026-12-20 (Looting and Critical rebased onto Soul Siphon on the armour line; 2544 -> 2916): READ off the run's T13 line (2916; weapons 1326, armor 1554, shields 36; failure message "expected: <0> but was: <2916>" against a probe value of 0), then reconciled: the line below it, 2544 (weapons 954, armor 1554, shields 36), + Looting's 264 and Critical's 108 weapon cases = 2916. AS FIRST PINNED ON ITS OWN BASE: RESTATED 2026-12-20 (Looting and Critical, update 6; 2658 -> 3030): READ off the run's T13 line (3030; weapons 1326, armor 1668, shields 36; failure message "expected: <2658> but was: <3030>"), then reconciled: looting on all 44 weapons x 3 levels x 2 scores = 264, critical on the 18 melee weapons x 3 x 2 = 108, 372 in all, every one a weapon (954 + 372 = 1326). BEFORE: RESTATED 2026-12-20 (Soul Siphon rebased onto the armour line, u6/b-armour-common; 2532 -> 2544): READ off the run's T13 line (2544; weapons 954, armor 1554, shields 36; failure message "expected: <0> but was: <2544>" against a probe value of 0), then reconciled: the armour line's 2532 (weapons 942, armor 1554, shields 36) + Soul Siphon's 12 weapon cases = 2544. AS FIRST PINNED ON ITS OWN BASE: RESTATED 2026-12-20 (Soul Siphon, update 6; 2646 -> 2658): READ off the run's T13 line (2658; weapons 954, armor 1668, shields 36; failure message "expected: <2646> but was: <2658>"), then reconciled: soul_siphon on the Revenant Repeater and the Soul Knife, 2 weapons x 3 levels x 2 scores = 12, every one a weapon (942 + 12 = 954). BEFORE: RESTATED 2026-12-20 (update 6, chronos and expanded_quiver rollable: false; 2646 -> 2532): READ off the run's T13 line (2532; weapons 942, armor 1554, shields 36; failure message "expected: <2646> but was: <2532>"), then reconciled: armor 1668 -> 1554 is -114 = chronos on the 10 chest pieces x 3 levels x 2 scores (60) + expanded_quiver on the 9 leggings x 3 x 2 (54); weapons and shields unmoved. RESTATED 2026-12-19 (the elytra; 2598 -> 2646): READ off the run's T13 line (2646; weapons 942, armor 1668, shields 36; failure message "expected: <2598> but was: <2646>"), then reconciled: the elytra's pools are a chest piece's, chronos 3 + growth 3 + mana_bank 3 + mana_battery 3 + protection 3 + recovery 3 + soul_bank 3 + unbreaking 3 = 24 levels, at two scores, + 48. RESTATED 2026-12-19 (the Voidren Eye weapon deleted; 2610 -> 2598): READ off the run's T13 line (2598; weapons 942, armor 1620, shields 36; failure message "expected: <2610> but was: <2598>"), then reconciled: its two rollable enchants, empower 3 + thick_skin 3 levels, x 2 scores = 12, all in weapons (954 -> 942). RESTATED 2026-12-19 (the Voidren set: + the four voidren pieces; 2430 -> 2610): READ off the run's T13 line (2610; weapons 954, armor 1620, shields 36; failure message "expected: <2430> but was: <2610>"), then reconciled: every one armour (1440 + 180 = 1620), 4 pieces x the armor normal pool of 7 x 3 levels x 2 scores = 168, + chronos on its chestplate x 3 x 2 = 6, + the leggings' one-candidate slot x 3 x 2 = 6, so 180, as wither_rot's four (1440 / 32 = 45 a piece, 4 x 45 = 180). BEFORE: RESTATED 2026-12-18 (Ben: + buckler; 2412 -> 2430): READ off the run (failure message "expected: <2412> but was: <2430>"), then reconciled: 1 shield x (bulwark 3 + thorns 3 + unbreaking 3) x 2 scores = 18, every one a shield (shields 18 + 18 = 36). BEFORE: RESTATED 2026-12-18 (K1: + skreel_spear; 2388 -> 2412): READ off the run (2412; failure message "expected: <2388> but was: <2412>"), then reconciled: 1 weapon x (sharpness 3 + unbreaking 3 + kinetic_tremors 3 + lunge 3) x 2 scores = 24, every one a weapon (930 + 24 = 954). BEFORE: 2026-12-18 (R2, + voidren_eye; RESTATED: 2376 -> 2388): READ off the run's T13 line (2388; weapons 930, armor 1440, shields 18), then reconciled: 1 weapon x (empower 3 + thick_skin 3) x 2 scores = 12, every one a weapon (918 + 12 = 930). BEFORE: 2026-12-18 (R1, + whisper_of_the_void; RESTATED: 2352 -> 2376): READ off the run's T13 line (2376; weapons 918, armor 1440, shields 18), then reconciled: 1 weapon x (deft_hands 3 + power 3 + unbreaking 3 + voidpiercer 3) x 2 scores = 24, every one a weapon (894 + 24 = 918). BEFORE: 2026-12-17 (+ soul_bond on the Blaze Lantern, whose blaze can now be ridden, the seat's brief "J"; RESTATED: 2346 -> 2352): READ off the run's T13 line (2352; weapons 894, armor 1440, shields 18), then reconciled: 1 weapon x 3 levels x 2 scores = 6, every one a weapon (888 + 6 = 894). BEFORE: 2026-12-14 (+ lunge on the seven spears; RESTATED: 2304 -> 2346): READ off the run (2346), then reconciled: 7 spears x 3 levels x 2 scores = 42, every one a weapon. BEFORE: 2026-12-14 (+ the seven spears; RESTATED: 2178 -> 2304): READ off the run (2304; weapons 846, armor 1440, shields 18), then reconciled: 7 spears x (sharpness 3 + unbreaking 3 + kinetic_tremors 3) x 2 scores = 126, 2178 + 126 = 2304, every one a weapon (720 + 126 = 846). BEFORE: 2026-12-12 (P1, W3; RESTATED: 2154 -> 2178): READ off the run (2178; weapons 720, armor 1440, shields 18), then reconciled: + piercing on the crossbow and the gilded crossbow (2 x 6 = 12); + unbreaking on the slingshot and the gilded slingshot, now durable (2 x 6 = 12); 24 in all, every one a weapon. BEFORE: 2026-12-12 (B2, B6; RESTATED, B7: 2076 -> 2154): READ off the run (2154; weapons 696, armor 1440, shields 18), then reconciled: + heavy_shots on the crossbow (6); + the gilded crossbow, heavy_shots + kinetic_tremors + its four normals (6 x 6 = 36); + the gilded bow, kinetic_tremors + its three normals (4 x 6 = 24); + the gilded slingshot, kinetic_tremors + power (2 x 6 = 12): 78, 2076 + 78 = 2154. 2026-12-11 (U1): - unbreaking on the fourteen weapons with no durability: READ off the run (2076; weapons 618, armor 1440, shields 18), then reconciled: 14 x 3 levels x 2 scores = 84, 2160 - 84 = 2076. 2026-12-08 (Soul Bond): + soul_bond on the Bone Whistle, the one weapon whose summon can be ridden (1 x 3 levels x 2 scores = 6): PREDICTED (2160), then read off the run. 2026-12-08 (summoner enchants): + empower and thick_skin on the three summoner weapons (3 x 2 enchants x 3 levels x 2 scores = 36): READ off the run (2154), reconciled by that arithmetic. 2026-12-07 (M1): + extended_mag on the five crossbows (5 x 3 levels x 2 scores = 30): READ off the run (2118), reconciled by that arithmetic. 2026-12-07 (E1): expanded_quiver leaves the five crossbows (5 x 3 levels x 2 scores = 30) and lands on the eight leggings (8 x 3 x 2 = 48): READ off the run (2088), reconciled by that arithmetic. 2026-12-07 (Q2): - the four bows' quiver cases (a bow has no store line), READ off the run (2070). 2026-12-07: - the dev bow's cases (deleted), READ off the run (2094). 2026-12-06 (S11): + the dev bow's cases, READ off the run (2124); 2026-12-06 (S1): + the slingshot's cases, READ off the run (2094); 2026-12-05 the Ranger rework, PR F: the Crossbow gains deft_hands and expanded_quiver (2 x 3 levels x 2 scores = 12): READ off the run (2076), reconciled by that arithmetic; 2064 before it. 2026-12-03 + the four wither_rot pieces (A1): READ off the run (2064), reconciled by arithmetic: 4 pieces x the armor normal pool of 7 x 3 levels x 2 scores = 168, + chronos on its one chestplate x 3 x 2 = 6, so 174; 1890 before it. 2026-12-01 RULING K: kinetic_tremors barred from mini_golem_seeds (3 levels x 2 scores = 6): READ off the run (1890), reconciled by that arithmetic; 1896 before it. 2026-12-01 + mini_golem_seeds (unbreaking 3 + kinetic_tremors 3, its element's unique pool, x 2 scores = 12): READ off the run (1896), reconciled by that arithmetic; 1884 before it. 2026-12-01 + blaze_lantern (unbreaking 3, x 2 scores = 6; its only rollable enchant): READ off the run, reconciled by that arithmetic; 1878 at 6b5b0b26. 2026-11-29 + revenant_repeater (power 3 + unbreaking 3, x 2 scores = 12): READ off the run, reconciled by that arithmetic; 1866 at feat/gate-tooling-2. weapons 630, armor 1218, shields 18 (see the T13 line for unmoved), 2026-11-28 + soul_knife (sharpness 3 + unbreaking 3, x 2 scores = 12): READ off the run's T13 line, NOT predicted first, then reconciled by that arithmetic; 1854 at feat/soul-bank. Before it, PREDICTED then read: 2026-11-28 + soul_bank (28 armor pieces x 3 levels x 2 scores = 168, all moved; 1686 at feat/souls); 2026-11-28 + chronos (7 chestplates x 3 levels x 2 scores = 42, all moved; 1644 at feat/recovery); 2026-11-28 + recovery (28 armor pieces x 3 levels x 2 scores = 168, all moved; 1476 at cdbd5766); 2026-11-27 + mana_battery (28 armor pieces x 3 levels x 2 scores = 168, all moved; 1308 at 07f03c6b); 2026-11-26 + drumming_beat (3 levels x 2 scores = 6, all unmoved: conditional, T8; 1302 at 921c953c);+ bone_club (sharpness 3 + unbreaking 3 + kinetic_tremors 3, x 2 scores = 18; unbreaking and kinetic_tremors 12 unmoved; 1284 at 305e1361); + cluster_bombs (3 levels x 2 scores, all moved); + fast_and_fungal (3 levels x 2 scores, all moved: the cooldown); + blast_fungus (attunement 3 + unbreaking 3, x 2 scores = 12; unbreaking 6 unmoved); 1260 at fcfbefbb
    private static final Pattern DAMAGE = Pattern.compile("^.* Damage: ([0-9.]+)( x ([0-9]+))?$");
    private static final Pattern CRIT = Pattern.compile("^Crit Chance: \\+([0-9]+)%$");

    record Content(ElementRegistry elements, List<WeaponDefinition> weapons, List<ArmorDefinition> armor,
                   List<ShieldDefinition> shields, EnchantRegistry enchants, List<EnchantRoll.Rollable> roster) {}

    static Content load() {
        String base = "src/main/resources/content/";
        ElementRegistry elements = new ElementLoader(LOG).loadAll(new File(base + "elements"));
        // 2026-12-21 (the Summoner lore piece): the server's RESOLVING form, so a summoner weapon carries its summon and
        // its tooltip its stat lines, as in game. Was new WeaponLoader(LOG), which attaches none.
        var summonDefs = new io.github.butterflysmp.rpg.paper.content.SummonLoader(LOG, key -> true)
                .loadAll(new File(base + "summons"));
        var weaponRegistry = WeaponLoader.resolving(LOG, summonDefs::find).loadAll(new File(base + "weapons"));
        // THE LOADER THE SERVER USES (EnchantLoader.withWeapons): the plain constructor drops every weapon-specific and
        // element enchant (it read 11 of 24 here), which would leave the walk blind to the whole slice.
        EnchantRegistry enchants = EnchantLoader.withWeapons(LOG, id -> elements.find(id).isPresent(), weaponRegistry::find,
                false).loadAll(new File(base + "enchants"));
        List<WeaponDefinition> weapons = new ArrayList<>(weaponRegistry.all());
        List<ArmorDefinition> armor = new ArrayList<>(new ArmorLoader(LOG).loadAll(new File(base + "armor")).all());
        List<ShieldDefinition> shields = new ArrayList<>(new ShieldLoader(LOG).loadAll(new File(base + "shields")).all());
        weapons.sort((a, b) -> a.id().compareTo(b.id()));
        armor.sort((a, b) -> a.id().compareTo(b.id()));
        shields.sort((a, b) -> a.id().compareTo(b.id()));
        assertTrue(weapons.size() > 20, "CONTROL: the shipped weapons loaded, " + weapons.size());
        assertTrue(armor.size() > 10, "CONTROL: the shipped armor loaded, " + armor.size());
        assertFalse(shields.isEmpty(), "CONTROL: the shipped shields loaded");
        assertTrue(enchants.all().size() >= 20, "CONTROL: the shipped enchants loaded, " + enchants.all().size());
        return new Content(elements, weapons, armor, shields, enchants, EnchantRollItems.roster(enchants.all()));
    }

    /** Every enchant ANY of the item's four slots may hold: the union of the roll's own pools, sorted. */
    static List<String> poolsOf(GearDefinition gear, Content c) {
        TreeSet<String> ids = new TreeSet<>();
        var gearClass = GearItems.gearClassOf(gear);
        if (gearClass == null) return List.of();
        for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
            for (EnchantRoll.Rollable r : EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(gear),
                    gear.gearElement(), ShippedDurability.has(gear, RIDES), gearClass, c.roster())) {   // S2 (Soul Bond, 2026-12-08): the roll's ride quantity
                ids.add(r.enchantId());
            }
        }
        return List.copyOf(ids);
    }

    /** One enchant, ACTIVE at {@code level}, in slot 0: the engine reads effective(), never the slot index. */
    static EnchantState activeAt(String enchantId, int level) {
        return EnchantState.empty().addCandidate(0, enchantId).withLevel(0, 0, level).withActive(0, 0);
    }

    static List<String> plain(List<Component> lore) {
        return lore.stream().map(l -> PlainTextComponentSerializer.plainText().serialize(l)).toList();
    }

    // ================================================================== the engine's side, weapons

    /** One damage the engine deals per press, the ITEM'S term: amount and the payloads one press delivers. */
    record Hit(double amount, int count) {}

    static List<Hit> engineDamage(WeaponDefinition w, EnchantState state, int score, EnchantRegistry enchants) {
        List<ActiveBehaviour> beh = BehaviourItems.activeOf(state, w.id(), enchants::find);
        double pct = DamageEnchantItems.percentOn(state, w, enchants);
        boolean scored = GearScore.carriesScore(GearItems.gearClassOf(w), w.unscored());
        java.util.function.DoubleUnaryOperator item =
                a -> HitDamage.hitBase(scored ? GearScore.scaledDamage(a, score) : a, pct, 0.0);
        // B6 (2026-12-12): a weapon_damage hit reads the ATTACK_DAMAGE stat, which WeaponAttackItems builds THROUGH
        // BaseDamageEnchants.scaledBase(attack_damage, the item's base_damage enchants, score). This side calls that SAME
        // function, never a copy of its arithmetic, so the tooltip is checked against what the stat is: a mutation that
        // moves Heavy Shots after the score reddens this test at score 250 (2026-12-12, mutation run).
        double baseBonus = DamageEnchantItems.baseDamageOn(state, w.id(), enchants);
        java.util.function.DoubleSupplier weaponHit = () -> HitDamage.hitBase(scored
                ? io.github.butterflysmp.rpg.core.enchant.BaseDamageEnchants.scaledBase(w.attackDamage(), baseBonus, score)
                : w.attackDamage() + baseBonus, pct, 0.0);

        List<AbilityDefinition> own = new ArrayList<>();
        for (TriggerBinding t : w.triggers()) own.add(CastTunes.tune(t.ability(), beh));   // the commit's tune
        List<AbilityDefinition> all = new ArrayList<>(own);
        for (TriggerBinding g : GrantedTriggers.granted(w, beh)) all.add(CastTunes.tune(g.ability(), beh));

        List<Hit> hits = new ArrayList<>();
        boolean basicPlaced = false;
        for (int i = 0; i < all.size(); i++) {
            AbilityDefinition a = all.get(i);
            // THE JUMP ATTACK (FR2, 2026-12-08): the engine lands it IN PLACE OF the basic hit on a critical swing, the
            // item's term times its authored multiplier, last (EffectApplier's WeaponDamage arm). Its own hit, never the
            // stat block's.
            if (i < own.size() && w.triggers().get(i).input().equals(WeaponDefinition.JUMP_ATTACK)) {
                double multiplier = a.onHit().stream().filter(e -> e instanceof EffectSpec.WeaponDamage)
                        .map(e -> ((EffectSpec.WeaponDamage) e).multiplier()).findFirst().orElseThrow();
                hits.add(new Hit(weaponHit.getAsDouble() * multiplier, 1));
                continue;
            }
            if (DamagePayload.isBasicAttack(a.onHit())) {
                if (!basicPlaced) {
                    basicPlaced = true;
                    hits.add(new Hit(weaponHit.getAsDouble(), 1));
                }
                continue;
            }
            Optional<Double> literal = firstLiteral(a.onHit());
            if (a.cast() instanceof CastSpec.Volley v && BehaviourCasts.focusedBeam(a.id(), v.of(), beh).isPresent()) {
                var active = BehaviourCasts.focusedBeam(a.id(), v.of(), beh).get();
                hits.add(new Hit(item.applyAsDouble(((EnchantBehaviour.FocusedBeam) active.behaviour()).damageAt(active.level())), 1));
            } else if (a.cast() instanceof CastSpec.Projectile p && BehaviourCasts.clusterBombs(a.id(), p, beh).isPresent()) {
                // CLUSTER BOMBS (F9, 2026-11-26): CastExecutor.launchCluster sets off ONE big chunk at the level's damage, then
                // splitCluster sets off splitCount of the weapon's own chunks, each its own literal.
                var active = BehaviourCasts.clusterBombs(a.id(), p, beh).get();
                var bombs = (EnchantBehaviour.ClusterBombs) active.behaviour();
                hits.add(new Hit(item.applyAsDouble(bombs.damageAt(active.level())), 1));
                literal.ifPresent(d -> hits.add(new Hit(item.applyAsDouble(d), bombs.splitCount())));
            } else if (a.cast() instanceof CastSpec.Projectile p && BehaviourCasts.shatter(a.id(), p, beh).isPresent()) {
                var active = BehaviourCasts.shatter(a.id(), p, beh).get();
                hits.add(new Hit(item.applyAsDouble(((EnchantBehaviour.Shatter) active.behaviour()).damageAt(active.level())), 1));
                literal.ifPresent(d -> hits.add(new Hit(item.applyAsDouble(d), p.spread().count())));
            } else if (bodyOf(a.cast()).isPresent() && BehaviourCasts.airburst(bodyOf(a.cast()).get(), beh).isPresent()) {
                var active = BehaviourCasts.airburst(bodyOf(a.cast()).get(), beh).get();
                var burst = (EnchantBehaviour.Airburst) active.behaviour();
                int bodies = payloads(a.cast());
                literal.ifPresent(d -> hits.add(new Hit(item.applyAsDouble(d), bodies)));
                hits.add(new Hit(item.applyAsDouble(burst.damageAt(active.level())), burst.count() * bodies));
            } else if (a.cast() instanceof CastSpec.Orb orb && orb.shot() != null) {
                literal.ifPresent(d -> hits.add(new Hit(item.applyAsDouble(d), 1)));
                int level = beh.stream().filter(b -> b.behaviour() instanceof EnchantBehaviour.GrantTrigger g
                        && g.ability().id().equals(a.id())).findFirst().map(ActiveBehaviour::level).orElse(1);
                own.stream().filter(o -> isRay(o.cast())).findFirst()
                        .flatMap(beam -> {
                            var amount = BehaviourCasts.orbShotAmount(beam.onHit(), orb.shot(), level);
                            return amount.isPresent() ? Optional.of(amount.getAsDouble()) : Optional.<Double>empty();
                        })
                        .ifPresent(d -> hits.add(new Hit(item.applyAsDouble(d), 1)));
            } else {
                literal.ifPresent(d -> hits.add(new Hit(item.applyAsDouble(d), payloads(a.cast()))));
            }
        }
        return hits;
    }

    /** The crit chance the stat holds while this stack is in hand: the weapon's own plus its enchant's contribution. */
    static double engineCrit(WeaponDefinition w, EnchantState state, EnchantRegistry enchants) {
        double own = HeldWeaponCrit.sources(Optional.of(w)).values().stream().mapToDouble(Double::doubleValue).sum();
        double pts = EnchantValues.totalFor(state, enchants, EnchantEffect.CRIT_CHANCE);
        return own + (CritChanceEnchant.boosts(pts) ? CritChanceEnchant.contribution(pts) : 0.0);
    }

    /**
     * The literal the Damage arm prices on a hit. A top-level damage; or, for a FUSED chunk's detonation (the Blast Fungus,
     * 2026-11-26), a burst's damage: READ, {@code EffectApplier.detonateFused} hands a burst's effects to the same
     * per-target loop and the same Damage arm, once per body in its radius.
     */
    /**
     * F8 (2026-11-26, Fast and Fungal): EVERY ability block's Cooldown line equals the ticks the press STAMPS, read from
     * the stamp's own function ({@code AbilityService.stampedCooldownTicks}, with this stack's active behaviours, at a
     * neutral attack speed), never from the renderer. A basic attack has no Cooldown line (its stat block), so it is
     * skipped; a free trigger with no cooldown prints none, and none is asked for.
     */
    /** Every trigger's stamped cooldown under {@code state}, the stamp's own function: what a cooldown tune moves. */
    static List<Integer> stamped(WeaponDefinition w, EnchantState state, EnchantRegistry enchants) {
        List<ActiveBehaviour> beh = BehaviourItems.activeOf(state, w.id(), enchants::find);
        List<Integer> out = new ArrayList<>();
        for (TriggerBinding t : w.triggers()) {
            out.add(io.github.butterflysmp.rpg.core.ability.AbilityService.stampedCooldownTicks(t.ability(), beh, 1.0));
        }
        return out;
    }

    static List<String> cooldownMismatches(String label, List<String> lore, WeaponDefinition w, EnchantState state,
                                           EnchantRegistry enchants) {
        List<ActiveBehaviour> beh = BehaviourItems.activeOf(state, w.id(), enchants::find);
        List<TriggerBinding> triggers = new ArrayList<>(w.triggers());
        triggers.addAll(GrantedTriggers.granted(w, beh));
        List<String> out = new ArrayList<>();
        for (TriggerBinding t : triggers) {
            if (DamagePayload.isBasicAttack(t.ability().onHit())) continue;
            int stamped = io.github.butterflysmp.rpg.core.ability.AbilityService.stampedCooldownTicks(t.ability(), beh, 1.0);
            if (stamped <= 0) continue;
            String want = "Cooldown: " + String.format(java.util.Locale.ROOT, "%.1fs", stamped / 20.0);
            if (lore.stream().noneMatch(l -> l.equals(want) || l.startsWith(want + " |"))) {
                out.add(label + ": " + t.ability().id() + " stamps " + stamped + " ticks, no line reads '" + want + "' " + lore);
            }
        }
        return out;
    }

    private static Optional<Double> firstLiteral(List<EffectSpec> onHit) {
        for (EffectSpec e : onHit) {
            if (e instanceof EffectSpec.Damage d) return Optional.of(d.amount());
            if (e instanceof EffectSpec.Burst b) {
                for (EffectSpec n : b.effects()) if (n instanceof EffectSpec.Damage d) return Optional.of(d.amount());
            }
        }
        return Optional.empty();
    }

    /** The payloads one press delivers, as the executor fires them: a volley's shots times its inner cast's own. */
    private static int payloads(CastSpec cast) {
        if (cast instanceof CastSpec.Volley v) return v.shots() * payloads(v.of());
        if (cast instanceof CastSpec.Projectile p && p.spread() != null) return p.spread().count();
        return 1;
    }

    private static Optional<CastSpec.Projectile> bodyOf(CastSpec cast) {
        if (cast instanceof CastSpec.Projectile p) return Optional.of(p);
        if (cast instanceof CastSpec.Volley v && v.of() instanceof CastSpec.Projectile p) return Optional.of(p);
        return Optional.empty();
    }

    private static boolean isRay(CastSpec cast) {
        return cast instanceof CastSpec.Ray || cast instanceof CastSpec.Volley v && v.of() instanceof CastSpec.Ray;
    }

    // ================================================================== the comparator

    /** Every disagreement between a weapon tooltip and the engine, or none. Its own control is {@link #theComparatorSeesAPlantedMismatch}. */
    /**
     * Ben's class labels (2026-11-26): every damage line's label is the weapon's CLASS word, from the weapon's class (the
     * label function's input), never its element. Its control is in {@link #theComparatorSeesAPlantedMismatch}.
     */
    static List<String> labelMismatches(String label, List<String> lore, WeaponDefinition w) {
        // FROM THE CLASS, NEVER FROM THE LABEL FUNCTION: a first draft read WeaponClassLabel.damageLabel here, and a
        // mutation of that function (every line "Melee") left this walk GREEN, because the expectation moved with it.
        String want = switch (w.weaponClass()) {
            case MELEE -> "Melee Damage: ";
            case RANGER -> "Ranged Damage: ";
            case MAGE -> "Magic Damage: ";
            case SUMMONER -> "Summoner Damage: ";
        };
        return lore.stream().filter(l -> DAMAGE.matcher(l).matches() && !l.startsWith(want))
                .map(l -> label + ": the line \"" + l + "\" is not labelled \"" + want + "\"").toList();
    }

    static List<String> weaponMismatches(String label, List<String> lore, List<Hit> hits, double crit,
                                         boolean hasStatBlock) {
        List<String> out = new ArrayList<>();
        List<Hit> shown = new ArrayList<>();
        Integer shownCrit = null;
        for (String line : lore) {
            Matcher m = DAMAGE.matcher(line);
            if (m.matches()) shown.add(new Hit(Double.parseDouble(m.group(1)), m.group(3) == null ? 1 : Integer.parseInt(m.group(3))));
            Matcher c = CRIT.matcher(line);
            if (c.matches()) shownCrit = Integer.parseInt(c.group(1));
        }
        if (shown.size() != hits.size()) {
            out.add(label + ": " + shown.size() + " damage lines shown, the engine deals " + hits.size() + " " + hits + " | " + lore);
        } else {
            for (int i = 0; i < hits.size(); i++) {
                if (Math.abs(shown.get(i).amount() - hits.get(i).amount()) > 0.005 + 1e-9 || shown.get(i).count() != hits.get(i).count()) {
                    out.add(label + ": line " + i + " shows " + shown.get(i) + ", the engine deals " + hits.get(i));
                }
            }
        }
        Integer expectCrit = hasStatBlock && crit > 0 ? (int) Math.round(crit * 100) : null;
        if (!java.util.Objects.equals(expectCrit, shownCrit)) {
            out.add(label + ": crit shown " + shownCrit + "%, the stat holds " + expectCrit + "%");
        }
        return out;
    }

    // ================================================================== the summoner weapons (2026-12-21, R1 and R2)

    /** The percent one enchant at one level grants to {@code effect}: its own value_by_level, or 0 for another effect. */
    static double rawPercent(EnchantDefinition def, int level, EnchantEffect effect) {
        if (def.effect() != effect || def.valueByLevel().isEmpty()) return 0.0;
        return def.valueByLevel().get(level - 1);
    }

    private static final Pattern SUMMON_NUMBER = Pattern.compile("^([A-Za-z ]+: )([0-9.]+)( x ([0-9]+))?$");

    /**
     * R2 (the seat's amendment 1): EVERY number a summoner weapon's tooltip shows, against the summon definition's RAW
     * fields and the plain arithmetic, never a production function: a figure x score / 100 x (1 + percent / 100), a bolt
     * x bolt_fraction, a period ticks / 20 to one decimal. Health, damage (and a sentry's shot count), the attack period,
     * a vanguard's bolt damage and period, and the ride's fireball damage row and its cooldown line.
     */
    static List<String> summonMismatches(String label, List<String> lore, WeaponDefinition w, int score,
                                         double empower, double thickSkin, double fireball, double train, double swarm) {   // + train, 2026-12-22 (X11); + swarm, u7/bf-swarm
        io.github.butterflysmp.rpg.core.summon.SummonDefinition def = w.summon().orElseThrow();
        double f = score / 100.0;
        double damage = def.damage() * f * (1 + empower / 100.0);
        List<String> out = new ArrayList<>();
        // ADDED 2026-12-22 (the Beehive, H9): a hive's block is its own labels: its health and how long it stands.
        if (def.kind() instanceof io.github.butterflysmp.rpg.core.summon.SummonDefinition.Hive h) {
            expectFigure(out, label, lore, "Hive Health: ", def.health() * f * (1 + thickSkin / 100.0), 1);
            expectExact(out, label, lore, "Hive Duration: " + (h.lifeTicks() / 20 + (int) swarm) + "s");   // + Swarm's seconds, raw (u7/bf-swarm)
            // ADDED 2026-12-22 (u7/be-bees, H9): and its bee's, raw: health and damage x score / 100 x the enchant, the sting's period.
            io.github.butterflysmp.rpg.core.summon.SummonDefinition bee = h.bees().orElseThrow().bee();
            expectFigure(out, label, lore, "Bee Health: ", bee.health() * f * (1 + thickSkin / 100.0), 1);
            expectFigure(out, label, lore, "Bee Damage: ", bee.damage() * f * (1 + empower / 100.0), 1);
            expectExact(out, label, lore, "Attack Speed: "
                    + seconds(((io.github.butterflysmp.rpg.core.summon.SummonDefinition.Guard) bee.kind()).attackCadenceTicks()));
            return out;
        }
        expectFigure(out, label, lore, "Summon Health: ", def.health() * f * (1 + thickSkin / 100.0), 1);
        int shots = def.kind() instanceof io.github.butterflysmp.rpg.core.summon.SummonDefinition.Sentry s ? s.shots() : 1;
        expectFigure(out, label, lore, "Summon Damage: ", damage, shots);
        int ticks = switch (def.kind()) {
            case io.github.butterflysmp.rpg.core.summon.SummonDefinition.Guard g -> g.attackCadenceTicks();
            case io.github.butterflysmp.rpg.core.summon.SummonDefinition.Sentry s -> s.burstEveryTicks();
            case io.github.butterflysmp.rpg.core.summon.SummonDefinition.Vanguard v -> v.meleeCadenceTicks();
            case io.github.butterflysmp.rpg.core.summon.SummonDefinition.Watcher x -> x.beamEveryTicks();
            case io.github.butterflysmp.rpg.core.summon.SummonDefinition.Hive x -> throw new AssertionError("returned above");
        };
        expectExact(out, label, lore, "Attack Speed: " + seconds(ticks));
        if (def.kind() instanceof io.github.butterflysmp.rpg.core.summon.SummonDefinition.Vanguard v) {
            // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): a golem that throws nothing has no bolt row
            if (v.bolt().isPresent()) {
                expectFigure(out, label, lore, "Bolt Damage: ", damage * v.boltFraction(), 1);
                expectExact(out, label, lore, "Bolt Attack Speed: " + seconds(v.boltEveryTicks()));
            } else if (lore.stream().anyMatch(l -> l.contains("Bolt"))) {
                out.add(label + ": no bolt, yet a line speaks of one " + lore);
            }
        }
        // RESTATED 2026-12-22 (the Fireball enchant, W7): the fireball's figure is the enchant's raw value (fireball), and
        // its block is printed only with the enchant active; without it, no fireball row and no fireball cooldown line.
        def.ride().flatMap(io.github.butterflysmp.rpg.core.summon.SummonDefinition.Ride::fireball).ifPresent(fb -> {
            String cooldown = "Cooldown: " + seconds(fb.cooldownTicks());
            if (fireball > 0) {
                expectFigure(out, label, lore, "Summoner Damage: ", fireball * f * (1 + empower / 100.0), 1);
                expectExact(out, label, lore, cooldown);
            } else {
                if (lore.contains(cooldown)) out.add(label + ": no Fireball enchant, yet a fireball line reads '" + cooldown + "' " + lore);
                // RESTATED 2026-12-22 (Blaze Train, X11): with Blaze Train active the row is the train's, checked below.
                if (train == 0 && lore.stream().anyMatch(l -> l.startsWith("Summoner Damage: "))) out.add(label + ": no Fireball enchant, yet a fireball damage row " + lore);
            }
        });
        // 2026-12-22 (Blaze Train, X11): the train's figure is the enchant's raw value (train) at the score, x Empower; its
        // block, and its 16.0s cooldown line, are printed only with the enchant active.
        def.ride().flatMap(io.github.butterflysmp.rpg.core.summon.SummonDefinition.Ride::train).ifPresent(t -> {
            String cooldown = "Cooldown: " + seconds(t.cooldownTicks());
            if (train > 0) {
                expectFigure(out, label, lore, "Summoner Damage: ", train * f * (1 + empower / 100.0), 1);
                expectExact(out, label, lore, cooldown);
            } else if (lore.contains(cooldown)) {
                out.add(label + ": no Blaze Train enchant, yet a train line reads '" + cooldown + "' " + lore);
            }
        });
        return out;
    }

    /** Ticks as seconds to one decimal, with the unit: 50 -> "2.5s". */
    private static String seconds(int ticks) {
        return String.format(java.util.Locale.ROOT, "%.1fs", ticks / 20.0);
    }

    private static void expectExact(List<String> out, String label, List<String> lore, String want) {
        if (!lore.contains(want)) out.add(label + ": no line reads '" + want + "' " + lore);
    }

    /** The one line labelled {@code prefix} shows {@code want} (to the tooltip's two decimals) and {@code count} shots. */
    private static void expectFigure(List<String> out, String label, List<String> lore, String prefix, double want,
                                     int count) {
        List<String> lines = lore.stream().filter(l -> l.startsWith(prefix)).toList();
        if (lines.size() != 1) {
            out.add(label + ": " + lines.size() + " lines labelled '" + prefix + "', want 1 " + lore);
            return;
        }
        Matcher m = SUMMON_NUMBER.matcher(lines.get(0));
        if (!m.matches()) {
            out.add(label + ": the line '" + lines.get(0) + "' is not a figure");
            return;
        }
        int shown = m.group(4) == null ? 1 : Integer.parseInt(m.group(4));
        if (Math.abs(Double.parseDouble(m.group(2)) - want) > 0.005 + 1e-9 || shown != count) {
            out.add(label + ": '" + lines.get(0) + "', the summon's raw numbers give " + want + " x " + count);
        }
    }

    /**
     * The tooltip without the lines {@link #summonMismatches} owns: the stat lines, and the Fireball's one damage row.
     * The hit walk then sees what is left, so a damage line anything else adds is still a hit line with no hit.
     */
    static List<String> withoutSummonLines(List<String> lore, WeaponDefinition w, boolean fireballShown) {
        List<String> out = new ArrayList<>();
        // RESTATED 2026-12-22 (Blaze Train, X11): the one ridden damage row is the Fireball's OR the Blaze Train's (one column,
        // one active candidate), so fireballShown is now "a ridden ability's row is shown", and either block counts.
        boolean fireball = fireballShown && w.summon().flatMap(io.github.butterflysmp.rpg.core.summon.SummonDefinition::ride)
                .filter(r -> r.fireball().isPresent() || r.train().isPresent()).isPresent();
        boolean fireballRowTaken = false;
        for (String l : lore) {
            if (l.startsWith("Summon Health: ") || l.startsWith("Summon Damage: ") || l.startsWith("Attack Speed: ")
                    || l.startsWith("Bolt Damage: ") || l.startsWith("Bolt Attack Speed: ")) continue;
            // ADDED 2026-12-22 (u7/be-bees, H9): the hive's stat lines and its bee's, which summonMismatches owns too
            if (l.startsWith("Hive Health: ") || l.startsWith("Hive Duration: ") || l.startsWith("Bee Health: ")
                    || l.startsWith("Bee Damage: ")) continue;
            if (fireball && !fireballRowTaken && l.startsWith("Summoner Damage: ")) {
                fireballRowTaken = true;
                continue;
            }
            out.add(l);
        }
        return out;
    }

    // ================================================================== the test

    @Test
    void everyTooltipNumberEqualsWhatTheEngineResolves() {
        Content c = load();
        List<String> mismatches = new ArrayList<>();
        int cases = 0, weaponCases = 0, armorCases = 0, shieldCases = 0, unmoved = 0;
        int setRegenLines = 0;   // U5: set-bonus regen lines checked; zero is a defect (a discovery that found nothing)

        int summonCases = 0;   // the summoner tooltips read against their summon's raw numbers (R2, below)
        for (WeaponDefinition w : c.weapons()) {
            // THE SUMMONER WEAPONS (the Summoner lore piece, 2026-12-21; the seat's amendment 1, R1 and R2). They stay in
            // EVERY check of this walk but one: their stat lines and the Fireball's damage row are the SUMMON's numbers, so
            // the hit comparison (weaponMismatches' damage-line count and figures) and the damage-label check
            // (labelMismatches; Ben's stat labels are "Summon Damage" and "Bolt Damage", not the class word) run on the
            // tooltip with exactly those lines taken out (withoutSummonLines). They are read instead by summonMismatches,
            // against the summon definition's raw fields and plain arithmetic. Everything else runs as for any weapon: the
            // crit line (none), the cadence lines (cooldownMismatches), the unmoved rule (with the summon's own terms
            // added to "the engine moves nothing") and the case count.
            boolean summoner = w.summon().isPresent();
            boolean statBlock = w.triggers().stream().anyMatch(t -> DamagePayload.isBasicAttack(t.ability().onHit()));
            for (int score : SCORES) {
                List<String> bare = plain(WeaponLore.build(w, c.elements(), OptionalInt.empty(), OptionalInt.empty(),
                        OptionalInt.of(score), ItemEnchantTermsReader.of(EnchantState.empty(), w, c.enchants())));
                List<Hit> bareHits = engineDamage(w, EnchantState.empty(), score, c.enchants());
                double bareCrit = engineCrit(w, EnchantState.empty(), c.enchants());
                List<String> bareHit = bare;
                if (summoner) {
                    mismatches.addAll(summonMismatches(w.id() + " bare @" + score, bare, w, score, 0, 0, 0, 0, 0));
                    bareHit = withoutSummonLines(bare, w, false);
                    summonCases++;
                }
                mismatches.addAll(weaponMismatches(w.id() + " bare @" + score, bareHit, bareHits, bareCrit, statBlock));
                mismatches.addAll(labelMismatches(w.id() + " bare @" + score, bareHit, w));
                mismatches.addAll(cooldownMismatches(w.id() + " bare @" + score, bare, w, EnchantState.empty(), c.enchants()));
                for (String e : poolsOf(w, c)) {
                    EnchantDefinition def = c.enchants().find(e).orElseThrow();
                    for (int level = 1; level <= def.maxLevel(); level++) {
                        EnchantState state = activeAt(e, level);
                        List<String> lore = plain(WeaponLore.build(w, c.elements(), OptionalInt.empty(), OptionalInt.empty(),
                                OptionalInt.of(score), ItemEnchantTermsReader.of(state, w, c.enchants())));
                        List<Hit> hits = engineDamage(w, state, score, c.enchants());
                        double crit = engineCrit(w, state, c.enchants());
                        String label = w.id() + " + " + e + " " + level + " @" + score;
                        // R2: the enchant's own percent, off its file (value_by_level), by the effect it names.
                        double empower = rawPercent(def, level, EnchantEffect.SUMMON_DAMAGE);
                        double thickSkin = rawPercent(def, level, EnchantEffect.SUMMON_HEALTH);
                        double fireball = rawPercent(def, level, EnchantEffect.SUMMON_FIREBALL);   // 2026-12-22 (W7): its damage at score 100
                        double train = rawPercent(def, level, EnchantEffect.SUMMON_TRAIN);   // 2026-12-22 (X11): a touch's damage at score 100
                        double swarm = rawPercent(def, level, EnchantEffect.SUMMON_SWARM);   // u7/bf-swarm (S1): seconds added to the hive
                        List<String> loreHit = lore;
                        if (summoner) {
                            mismatches.addAll(summonMismatches(label, lore, w, score, empower, thickSkin, fireball, train, swarm));
                            loreHit = withoutSummonLines(lore, w, fireball > 0 || train > 0);
                            summonCases++;
                        }
                        mismatches.addAll(weaponMismatches(label, loreHit, hits, crit, statBlock));
                        mismatches.addAll(labelMismatches(label, loreHit, w));
                        mismatches.addAll(cooldownMismatches(label, lore, w, state, c.enchants()));
                        boolean granted = !GrantedTriggers.granted(w, BehaviourItems.activeOf(state, w.id(), c.enchants()::find)).isEmpty();
                        // F8 (2026-11-26): and the cooldowns the press stamps, or a cooldown tune would read as moving nothing.
                        // 2026-12-21: and, on a summoner weapon, the summon's own terms (Empower, Thick Skin).
                        boolean summonMoved = summoner && (empower != 0 || thickSkin != 0 || fireball != 0 || train != 0 || swarm != 0);   // + fireball, + train, 2026-12-22; + swarm, u7/bf-swarm
                        if (hits.equals(bareHits) && crit == bareCrit && !granted && !summonMoved
                                && stamped(w, state, c.enchants()).equals(stamped(w, EnchantState.empty(), c.enchants()))) {
                            unmoved++;
                            if (!lore.equals(bare)) mismatches.add(label + ": the engine moves nothing, the tooltip moved " + lore);
                        }
                        cases++;
                        weaponCases++;
                    }
                }
            }
        }

        for (ArmorDefinition a : c.armor()) {
            for (int score : SCORES) {
                List<String> bare = plain(ArmorItems.statLore(a, EnchantState.empty(), c.enchants(), OptionalInt.of(score)));
                for (String e : poolsOf(a, c)) {
                    EnchantDefinition def = c.enchants().find(e).orElseThrow();
                    for (int level = 1; level <= def.maxLevel(); level++) {
                        EnchantState state = activeAt(e, level);
                        List<String> lore = plain(ArmorItems.statLore(a, state, c.enchants(), OptionalInt.of(score)));
                        String label = a.id() + " + " + e + " " + level + " @" + score;
                        // RESTATED 2026-12-20 (the Defense rework; Ben: "Per piece: Defense = (base + 25 + Protection) x
                        // score/100 - 25"): the scan's one function, GearScore.armorDefense, with the piece's score as the scan
                        // reads it (an unscored piece reads 100). It was effectiveDefense(scaledDefense(defense, score), protection).
                        double defense = GearScore.armorDefense(a.defense(),
                                EnchantValues.totalFor(state, c.enchants(), EnchantEffect.DEFENSE),
                                GearScore.pieceScore(a.unscored(), OptionalInt.of(score)));
                        // RESTATED 2026-12-19 (the elytra, E9: "A piece with 0 Defense shows no Defense line"): a resolved
                        // Defense of 0 is shown as NO line; every other value as before.
                        if (ArmorLoreLines.showsDefense(defense)) {
                            expectLine(mismatches, label, lore, ArmorLoreLines.DEFENSE_LABEL + ArmorLoreLines.defenseValue(defense));
                        } else if (lore.stream().anyMatch(l -> l.startsWith(ArmorLoreLines.DEFENSE_LABEL))) {
                            mismatches.add(label + ": the engine resolves 0 Defense, and the tooltip shows a line " + lore);
                        }
                        double health = EnchantValues.totalFor(state, c.enchants(), EnchantEffect.MAX_HEALTH);
                        expectBonus(mismatches, label, lore, ArmorLoreLines.MAX_HEALTH_LABEL,
                                Growth.boosts(health) ? Growth.contribution(health) : 0);
                        double mana = EnchantValues.totalFor(state, c.enchants(), EnchantEffect.MAX_MANA);
                        expectBonus(mismatches, label, lore, ArmorLoreLines.MAX_MANA_LABEL,
                                ManaBank.boosts(mana) ? ManaBank.contribution(mana) : 0);
                        // Mana Battery (2026-11-27): the regen line, against the scan's own gate, conversion and contribution.
                        // C4: the line shows the number the SHEET moves by, per five seconds: the engine's per-second
                        // modifier over the sheet's own window.
                        // U5 (2026-11-27): the line IS the sheet's own delta for this source (the scan's per-second
                        // modifier), formatted by the sheet's formatter, with the sheet's suffix.
                        double regen = EnchantValues.totalFor(state, c.enchants(), EnchantEffect.MANA_REGEN);
                        double regenPerSecond = io.github.butterflysmp.rpg.core.combat.ManaRegen.boosts(regen)
                                ? io.github.butterflysmp.rpg.core.combat.ManaRegen.contribution(
                                        io.github.butterflysmp.rpg.core.combat.ManaRegen.perSecondFromPerFiveSeconds(regen))
                                : 0;
                        expectShown(mismatches, label, lore, ArmorLoreLines.MANA_REGEN_LABEL, regenPerSecond,
                                "+" + io.github.butterflysmp.rpg.core.combat.StatsSheetLines.perFiveSecondsBonus(regenPerSecond));
                        // Recovery (R4, 2026-11-28): the same, for health regen, against the scan's own gate, conversion and
                        // contribution (RecoveryModifierItems), shown as the sheet's own delta with the sheet's suffix.
                        double recovery = EnchantValues.totalFor(state, c.enchants(), EnchantEffect.HEALTH_REGEN);
                        double recoveryPerSecond = io.github.butterflysmp.rpg.core.combat.HealthRegen.boosts(recovery)
                                ? io.github.butterflysmp.rpg.core.combat.HealthRegen.contribution(
                                        io.github.butterflysmp.rpg.core.combat.HealthRegen.perSecondFromPerFiveSeconds(recovery))
                                : 0;
                        expectShown(mismatches, label, lore, ArmorLoreLines.HEALTH_REGEN_LABEL, recoveryPerSecond,
                                "+" + io.github.butterflysmp.rpg.core.combat.StatsSheetLines.perFiveSecondsBonus(recoveryPerSecond));
                        // Chronos (T7, 2026-11-28): the chestplate's line, the percent the seam applies (clamped).
                        double chronos = EnchantValues.totalFor(state, c.enchants(), EnchantEffect.COOLDOWN_REDUCTION);
                        expectShown(mismatches, label, lore, ArmorLoreLines.COOLDOWN_REDUCTION_LABEL,
                                io.github.butterflysmp.rpg.core.combat.CooldownReduction.clamp(chronos),
                                Math.round(io.github.butterflysmp.rpg.core.combat.CooldownReduction.clamp(chronos)) + "%");
                        // Soul Bank (S6, 2026-11-28): the max-souls line against the scan's own value (SoulBankModifierItems:
                        // the worn piece's total, strictly above 0, flat).
                        double soulBank = EnchantValues.totalFor(state, c.enchants(), EnchantEffect.MAX_SOULS);
                        expectBonus(mismatches, label, lore, ArmorLoreLines.MAX_SOULS_LABEL, soulBank > 0 ? soulBank : 0);
                        // U5: and each set-bonus regen line, against the reconcile's own value for it.
                        for (io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus b : a.setBonus()) {
                            io.github.butterflysmp.rpg.core.accessory.AccessoryStat stat = switch (b.type()) {
                                case HEALTH_REGEN -> io.github.butterflysmp.rpg.core.accessory.AccessoryStat.HEALTH_REGEN;
                                case MANA_REGEN -> io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MANA_REGEN;
                                default -> null;
                            };
                            if (stat == null) continue;
                            double perSecond = io.github.butterflysmp.rpg.core.accessory.AccessoryContributions
                                    .sourceValue(stat, b.engineValue());
                            expectLine(mismatches, label, lore, "+"
                                    + io.github.butterflysmp.rpg.core.combat.StatsSheetLines.perFiveSecondsAmount(perSecond)
                                    + " " + stat.label() + io.github.butterflysmp.rpg.core.combat.StatsSheetLines.RATE_SUFFIX);
                            setRegenLines++;
                        }
                        boolean moves = EnchantValues.totalFor(state, c.enchants(), EnchantEffect.DEFENSE) > 0
                                || health > 0 || mana > 0 || regen > 0 || recovery > 0 || chronos > 0 || soulBank > 0;
                        if (!moves) {
                            unmoved++;
                            if (!lore.equals(bare)) mismatches.add(label + ": the engine moves nothing, the tooltip moved " + lore);
                        }
                        cases++;
                        armorCases++;
                    }
                }
            }
        }

        for (ShieldDefinition s : c.shields()) {
            for (int score : SCORES) {
                List<String> bare = plain(ShieldItems.statLore(s, EnchantState.empty(), c.enchants(), OptionalInt.of(score)));
                for (String e : poolsOf(s, c)) {
                    EnchantDefinition def = c.enchants().find(e).orElseThrow();
                    for (int level = 1; level <= def.maxLevel(); level++) {
                        EnchantState state = activeAt(e, level);
                        List<String> lore = plain(ShieldItems.statLore(s, state, c.enchants(), OptionalInt.of(score)));
                        String label = s.id() + " + " + e + " " + level + " @" + score;
                        double bulwark = EnchantValues.totalFor(state, c.enchants(), EnchantEffect.BLOCK_DR);
                        double dr = Bulwark.effectiveDr(s.blockDr(), bulwark);
                        expectLine(mismatches, label, lore, ShieldLoreLines.damageReductionLabel(dr));
                        if (bulwark == 0) {
                            unmoved++;
                            if (!lore.equals(bare)) mismatches.add(label + ": the engine moves nothing, the tooltip moved " + lore);
                        }
                        cases++;
                        shieldCases++;
                    }
                }
            }
        }

        System.out.println("TRUE TOOLTIPS T13: " + cases + " cases (weapons " + weaponCases + ", armor " + armorCases
                + ", shields " + shieldCases + "), " + unmoved + " where the engine moves nothing");
        System.out.println("TRUE TOOLTIPS T13: " + setRegenLines + " set-bonus regen lines read against the reconcile");
        System.out.println("TRUE TOOLTIPS T13 SUMMON: " + summonCases + " summoner tooltips read against their summon's raw numbers");
        mismatches.forEach(m -> System.out.println("T13 MISMATCH " + m));
        org.junit.jupiter.api.Assertions.assertTrue(setRegenLines > 0, "U5 found no set-bonus regen line to check");
        // 2026-12-21 (R2): the three summoner weapons at 2 scores, bare and at each of their 33 pooled enchant levels: 2 x
        // (3 + 33) = 72, READ off this run's T13 SUMMON line. Zero would be a walk that found none.
        // Joined 2026-12-22: 72 -> 90 at this position in the line (Mark on r: + mark 3 levels on the three summoner weapons, 3 x 3 x 2 scores = 18, READ off this run's T13 SUMMON line).
        // Joined 2026-12-22: 90 -> 108 at this position in the line (Arcane Battery on s: + arcane_battery 3 levels on the three summoner weapons, 3 x 3 x 2 scores = 18, READ off this run's T13 SUMMON line).
        // RESTATED 2026-12-22 (Fireball, update 7): 108 -> 114, + fireball 3 levels on the Blaze Lantern alone, 1 x 3 x 2 scores = 6.
        // RESTATED 2026-12-22 (Blaze Train, update 7): 114 -> 120, + blaze_train 3 levels on the Blaze Lantern alone, 1 x 3 x 2 scores = 6, READ off this run's T13 SUMMON line ("120 summoner tooltips").
        // RESTATED 2026-12-22 (Mana Burn on the Blaze Lantern, update 7): 120 -> 126, + mana_burn 3 levels on the Blaze Lantern alone, 1 x 3 x 2 scores = 6, READ off this run's T13 SUMMON line ("126 summoner tooltips").
        // RESTATED 2026-12-22 (the Beehive): 126 -> 152, + the Beehive bare and with each of its four normal enchants at 3 levels,
        // (1 + 4 x 3) x 2 scores = 26, READ off this run's failure ("expected: <126> but was: <152>").
        // RESTATED 2026-12-22 (u7/be-bees, L2): 152 -> 158, + the Beehive with Mark at 3 levels x 2 scores = 6, READ off this
        // run's failure ("expected: <152> but was: <158>").
        // RESTATED 2026-12-22 (u7/bf-swarm, S1): 158 -> 164, + the Beehive with Swarm at 3 levels x 2 scores = 6, READ off this
        // run's failure ("expected: <158> but was: <164>").
        // RESTATED 2026-12-22 (u7/bg-territorial, T1): 164 -> 170, + the Beehive with Territorial at 3 levels x 2 scores = 6, READ off
        // this run's failure ("expected: <164> but was: <170>").
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 170 -> 202, READ off this run's failure "expected: <170> but was: <202>"
        assertEquals(202, summonCases, "CONTROL: the summoner weapons were compared");
        assertEquals(List.of(), mismatches, mismatches.size() + " tooltip lines disagree with the engine");
        assertEquals(EXPECTED_CASES, cases, "the generated count moved: recount it from this run's line and re-pin it");
    }

    private static void expectLine(List<String> out, String label, List<String> lore, String expected) {
        if (!lore.contains(expected)) out.add(label + ": expected the line \"" + expected + "\" in " + lore);
    }

    /** {@link #expectBonus} for a line whose value is not a bare {@code +N}: Mana Battery's {@code "+3/5s"}. */
    private static void expectShown(List<String> out, String label, List<String> lore, String stat, double points,
                                    String shown) {
        List<String> found = lore.stream().filter(l -> l.startsWith(stat + ": ")).toList();
        if (points <= 0) {
            if (!found.isEmpty()) out.add(label + ": no " + stat + " granted, the tooltip shows " + found);
            return;
        }
        String want = stat + ": " + shown;
        if (!found.equals(List.of(want))) out.add(label + ": expected \"" + want + "\", the tooltip shows " + found);
    }

    private static void expectBonus(List<String> out, String label, List<String> lore, String stat, double points) {
        List<String> found = lore.stream().filter(l -> l.startsWith(stat + ": ")).toList();
        if (points <= 0) {
            if (!found.isEmpty()) out.add(label + ": no " + stat + " granted, the tooltip shows " + found);
            return;
        }
        String want = stat + ": +" + io.github.butterflysmp.rpg.core.weapon.GearLoreLines.trimNumber(points);
        if (!found.equals(List.of(want))) out.add(label + ": expected \"" + want + "\", the tooltip shows " + found);
    }

    /**
     * THE SEAT'S FIVE EXAMPLES, pinned whole as plain text (2026-11-26), at score absent: what the report quotes is this
     * test's assertion, executed, never a hand-written rendering.
     */
    @Test
    void theSeatsExamplesReadAsQuoted() {
        Content c = load();
        java.util.function.BiFunction<String, EnchantState, List<String>> weapon = (id, state) -> {
            WeaponDefinition w = c.weapons().stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
            return plain(WeaponLore.build(w, c.elements(), OptionalInt.empty(), OptionalInt.empty(), OptionalInt.empty(),
                    ItemEnchantTermsReader.of(state, w, c.enchants())));
        };
        assertEquals(List.of("Fire", "", "Fire Bolt Right-Click", "Hurls a fragment of burning mana", "Magic Damage: 32",
                "Cooldown: 1.2s | Mana Cost: 5", "", "Early magicians learned you could",
                "create fire by striking flint with mana.", "", "Common Magic Weapon"),
                weapon.apply("flint_staff", activeAt("large_sparks", 3)));
        assertEquals(List.of("Kinetic", "", "Cursed Volley Right-Click", "Channel, then loose six",
                // BEN 2026-12-12: 1.5s -> 1.6s, 40 -> 15 mana, and no flair line (it read "Nine facets, and every one of
                // them looking back." / "It asks for a moment before it answers.").
                "bolts down your line of sight.", "Magic Damage: 27 x 6", "Cooldown: 1.6s | Mana Cost: 15", "",
                "Uncommon Magic Weapon"), weapon.apply("cursed_emerald", activeAt("echo_beam", 3)));
        assertEquals(List.of("Kinetic", "", "Cursed Volley Right-Click", "Channel, then loose one focused",
                "beam down your line of sight.", "Magic Damage: 162", "Cooldown: 1.6s | Mana Cost: 15", "",
                "Uncommon Magic Weapon"), weapon.apply("cursed_emerald", activeAt("focused_beam", 2)));
        assertEquals(List.of("Kinetic", "", "Melee Damage: 18", "Attack Speed: 2.0", "Crit Chance: +25%", "",
                "Common Melee Weapon"), weapon.apply("broken_bottle", activeAt("sharpened_glass", 3)));
        ArmorDefinition chest = c.armor().stream().filter(a -> a.id().equals("iron_chestplate")).findFirst().orElseThrow();
        List<String> armorLore = plain(ArmorItems.statLore(chest, activeAt("protection", 3), c.enchants(), OptionalInt.empty()));
        assertEquals("Defense: 25", armorLore.get(0), armorLore.toString());
    }

    /** THE PLANTED CONTROL: the comparator must report a tooltip whose number is off by one from the engine's. */
    @Test
    void theComparatorSeesAPlantedMismatch() {
        Content c = load();
        WeaponDefinition flint = c.weapons().stream().filter(w -> w.id().equals("flint_staff")).findFirst().orElseThrow();
        EnchantState sparks = activeAt("large_sparks", 3);
        List<String> lore = plain(WeaponLore.build(flint, c.elements(), OptionalInt.empty(), OptionalInt.empty(),
                OptionalInt.of(100), ItemEnchantTermsReader.of(sparks, flint, c.enchants())));
        List<Hit> truth = engineDamage(flint, sparks, 100, c.enchants());
        assertEquals(List.of(), weaponMismatches("truth", lore, truth, 0, false), "the control's baseline agrees");
        List<Hit> planted = List.of(new Hit(truth.get(0).amount() + 1, truth.get(0).count()));
        assertEquals(1, weaponMismatches("planted", lore, planted, 0, false).size(), "a planted +1 must be seen");
        List<Hit> plantedCount = List.of(new Hit(truth.get(0).amount(), 2));
        assertEquals(1, weaponMismatches("planted", lore, plantedCount, 0, false).size(), "a planted count must be seen");
        List<String> bare = plain(WeaponLore.build(flint, c.elements(), OptionalInt.empty(), OptionalInt.empty(),
                OptionalInt.of(100), ItemEnchantTerms0.none()));
        assertEquals(1, weaponMismatches("stale", bare, truth, 0, false).size(), "the pre-slice tooltip is a mismatch");
        assertEquals(List.of(), labelMismatches("truth", lore, flint), "the control's labels agree");
        List<String> elementLabelled = lore.stream().map(l -> l.replace("Magic Damage: ", "Fire Damage: ")).toList();
        assertEquals(1, labelMismatches("planted", elementLabelled, flint).size(), "an element label must be seen");
    }

    /** A name for the unenchanted terms that reads as what it is in the control above. */
    private static final class ItemEnchantTerms0 {
        static io.github.butterflysmp.rpg.core.weapon.ItemEnchantTerms none() {
            return io.github.butterflysmp.rpg.core.weapon.ItemEnchantTerms.NONE;
        }
    }
}
