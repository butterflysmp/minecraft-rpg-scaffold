package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SUMMONER'S POOLS (the seat's PR 1, 2026-11-24): a class with no class enchants yet gets what the existing rules give
 * it, which is the universal enchants a main-hand weapon with no magazine and no reload can hold. Measured from the shipped
 * enchants, then pinned: the pools are what the roll will offer the Bone Whistle (class summoner, element kinetic since
 * 2026-12-08, Ben: "Kinetic"; was nature). Its unique slot is still empty: Kinetic Tremors requires a wielder's hit, which a
 * weapon whose triggers are all summon casts lacks (ruling K).
 *
 * <p><b>2026-12-08 (the summoner enchants, C3):</b> the class HAS class enchants now. Empower and Thick Skin join slots 2
 * and 3 of every summoner weapon; the test names keep their old wording, and the assertions are the measured pools.
 */
class SummonerPoolsTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("SummonerPoolsTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static List<EnchantRoll.Rollable> roster() {
        var weapons = new WeaponLoader(quiet(new ArrayList<>()))
                .loadAll(Path.of("src", "main", "resources", "content", "weapons").toFile());
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = EnchantLoader.withWeapons(quiet(warnings), ELEMENTS::contains, weapons::find, false).withTools(ShippedTools.ids())
                .loadAll(new File(Path.of("src", "main", "resources", "content", "enchants").toString()));
        // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
        // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
        // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
        // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
        // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
        assertEquals(64, r.all().size(), "2026-12-22 (Territorial, update 7): + territorial, RESTATED 62 -> 63; 2026-12-22 (Swarm, update 7): + swarm, RESTATED 61 -> 62; 2026-12-22 (Mana Siphon, update 7): + mana_siphon, RESTATED 58 -> 59; 2026-12-22 (Blaze Train, update 7): + blaze_train, RESTATED 59 -> 60; 2026-12-22 (Fireball, update 7): + fireball, RESTATED 58 -> 59; 2026-12-21 (Arcane Battery, update 7): + arcane_battery, RESTATED 57 -> 58; 2026-12-21 (Mark, update 7): + mark, RESTATED 56 -> 57; 2026-12-21 (Smelting Touch, update 7): + smelting_touch, RESTATED 55 -> 56; 2026-12-21 (Fragmentation, update 7): + fragmentation, RESTATED 54 -> 55; 2026-12-20 (Mending, update 6): + mending, RESTATED 53 -> 54; 2026-12-20 (Looting and Critical, update 6): + looting, + critical, RESTATED 51 -> 53; 2026-12-20 (Soul Siphon, update 6): + soul_siphon, RESTATED 50 -> 51; 2026-12-18 (R1): + voidpiercer, 50 (RESTATED: 49 -> 50; ls content/enchants/*.yml | wc -l = 50); 2026-12-17: + silk_touch, + fortune, + efficiency, 49 (RESTATED: 46 -> 49; ls content/enchants/*.yml | wc -l = 49); 2026-12-14: + lunge, 46 (RESTATED: 45 -> 46; ls content/enchants/*.yml | wc -l = 46); 2026-12-12 (P1): + piercing, 45 (RESTATED: 44 -> 45; ls content/enchants/*.yml | wc -l); 2026-12-12: + heavy_shots, 44 (RESTATED, B7: 43 -> 44; ls content/enchants/*.yml | wc -l); 2026-12-08: + soul_bond, 43 (ls content/enchants/*.yml | wc -l); 2026-12-08: + empower, + thick_skin, 42 (ls content/enchants/*.yml | wc -l); 2026-12-07: + extended_mag, 40 (ls content/enchants/*.yml | wc -l); 2026-12-01: + blink, + mirage, + blink_range, 39 (ls content/enchants/*.yml | wc -l); 2026-12-01: + radiant_pulse, + pulsar, + overflow, + refund, 36 (ls content/enchants/*.yml | wc -l); 2026-11-30: + one_of_us, 32 (ls content/enchants/*.yml | wc -l); 2026-11-28: + soul_bank, 31 (ls content/enchants/*.yml | wc -l); 2026-11-28: + chronos, 30 (ls content/enchants/*.yml | wc -l); 2026-11-28: + recovery, 29 (ls content/enchants/*.yml | wc -l); 2026-11-27: + mana_battery, 28 (ls content/enchants/*.yml | wc -l); 2026-11-26: + fast_and_fungal, + cluster_bombs, + drumming_beat, 27 (ls content/enchants/*.yml | wc -l; 26 at 921c953c, 24 at fcfbefbb); CONTROL: the 24 shipped enchants loaded (2026-11-25: + sharpened_glass, 23 at 9a6ed020): " + warnings);
        return EnchantRollItems.roster(r.all());
    }

    private static List<String> ids(List<EnchantRoll.Rollable> pool) {
        return pool.stream().map(EnchantRoll.Rollable::enchantId).sorted().toList();
    }

    @Test
    void theSummonersPoolsAreTheUniversalOnes() {
        var roster = roster();
        List<String> normal = ids(EnchantRoll.normalPoolFor(EnchantRoll.Has.NOTHING, GearClass.SUMMONER, roster));
        List<String> unique = ids(EnchantRoll.uniquePoolFor(Optional.of("kinetic"), EnchantRoll.Has.NOTHING,
                GearClass.SUMMONER, roster));
        List<String> weapon = ids(EnchantRoll.weaponPoolFor("bone_whistle", EnchantRoll.Has.NOTHING, GearClass.SUMMONER,
                roster));
        assertEquals(List.of("arcane_battery", "empower", "looting", "thick_skin"), normal, "slots 2 and 3: the summoner enchants (RESTATED 2026-12-21, Arcane Battery, update 7: + arcane_battery, which requires nothing), and since 2026-12-20 (update 6) Looting, whose class: names every weapon class; 2026-12-11 (U1): - unbreaking, which NOTHING (no durability: a bone, as the whistle) no longer meets; since 2026-12-08 (C3) the two summoner enchants");
        assertEquals(List.of(), unique, "slot 1: Kinetic Tremors is barred, no wielder's hit (ruling K)");
        // The control: the same roster gives a kinetic SUMMONER weapon WITH a wielder's hit Kinetic Tremors, so the empty
        // slot above is the requires gate, not an empty roster or the class.
        assertEquals(List.of("kinetic_tremors"), ids(EnchantRoll.uniquePoolFor(Optional.of("kinetic"),
                new EnchantRoll.Has(false, false, true, false, false), GearClass.SUMMONER, roster)));
        assertEquals(List.of(), weapon, "slot 0: no enchant names a summoner weapon");
        // The control: the same roster gives a mage weapon its class enchant, so the summoner's short pool is the class
        // filter and not an empty roster.
        assertTrue(ids(EnchantRoll.normalPoolFor(EnchantRoll.Has.NOTHING, GearClass.MAGE, roster)).contains("attunement"));
    }

    /**
     * THE BLAZE LANTERN (2026-12-01): a FIRE summoner weapon. Its summon's hit is never an enchant "hit" (B4), so a fire
     * enchant that keyed on hits would roll onto it and advertise a number the player never receives (CLAUDE.md, NAME THE
     * QUANTITY: the eligibility half). Measured: its three pools, against the same roster.
     */
    @Test
    void theBlazeLanternsPools_holdNoFireEnchant() {
        var roster = roster();
        assertEquals(List.of("arcane_battery", "empower", "looting", "thick_skin"), ids(EnchantRoll.normalPoolFor(EnchantRoll.Has.NOTHING, GearClass.SUMMONER, roster)));   // RESTATED 2026-12-21 (Arcane Battery, update 7): + arcane_battery, which requires nothing. 2026-12-20 (update 6): + looting. 2026-12-11 (U1): - unbreaking, a lantern has no durability (NOTHING, as the lantern)
        // RESTATED 2026-12-22 (Mana Burn on the Blaze Lantern, Y7; Ben: "Also add Mana Burn into the pool of enchants for the Blaze
        // Lantern"): slot 1 holds Mana Burn, class: [mage, summoner]; it read List.of(), "slot 1: no fire enchant rolls on a
        // summoner weapon". The test's name is kept so its history reads; it now holds ONE fire enchant, Mana Burn.
        assertEquals(List.of("mana_burn"), ids(EnchantRoll.uniquePoolFor(Optional.of("fire"), EnchantRoll.Has.NOTHING,
                GearClass.SUMMONER, roster)), "slot 1: Mana Burn, and no other fire enchant, rolls on a fire summoner weapon");
        // RESTATED 2026-12-22 (the Fireball enchant, update 7): slot 0 holds Fireball, the Lantern's ridden fireball (weapon:
        // blaze_lantern); it read List.of(), "slot 0: no enchant names it". Fireball is no FIRE enchant: it keys on the
        // ridden fireball the Lantern's summon authors (EnchantLoader.summonFireballWeapon), never on a hit.
        // RESTATED 2026-12-22 (Blaze Train, update 7): + blaze_train, the Lantern's ridden dash (EnchantLoader.summonTrainWeapon),
        // no FIRE enchant either: it keys on the ride.train the summon authors. It read List.of("fireball"), "slot 0: Fireball names it".
        assertEquals(List.of("blaze_train", "fireball"), ids(EnchantRoll.weaponPoolFor("blaze_lantern", EnchantRoll.Has.NOTHING, GearClass.SUMMONER,
                roster)), "slot 0: Blaze Train and Fireball name it");
        assertTrue(!ids(EnchantRoll.uniquePoolFor(Optional.of("fire"), EnchantRoll.Has.NOTHING, GearClass.MAGE, roster)).isEmpty(),
                "control: the same roster gives a FIRE MAGE weapon a unique pool, so the empty one is the class filter");
    }
}
