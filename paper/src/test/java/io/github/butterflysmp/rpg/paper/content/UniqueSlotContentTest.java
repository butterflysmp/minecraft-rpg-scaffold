package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.CandidateCascade;
import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE UNIQUE SLOT, AND SINCE THE COLUMNS WERE RE-CUT THE WEAPON SLOT (W1-W4), OVER EVERY SHIPPED GEAR DEFINITION (the
 * seat's briefs of 2026-11-23), with the dev-only
 * example LOADED (as on a dev server), so the unique pool is not empty everywhere and the rows can fail.
 *
 * <p>Recounted with a control: 25 weapons (2026-11-25: + broken_bottle), 1 shield, 28 armour pieces (2026-11-25: + copper), 5 tools, 6 accessories (65); 11 real enchants
 * and the dev one.
 */
class UniqueSlotContentTest {

    /**
     * EVERY SHIPPED GEAR'S POOL AT MASTER {@code 383ded19}, before this PR: captured by running
     * {@code EnchantRoll.poolFor(EnchantRollItems.has(g), GearItems.gearClassOf(g), roster)} over the same five loaders in
     * a worktree of that commit (2026-11-23), sorted by id. The NORMAL pool (slots 2-3 since the re-cut; 1-3 before) must equal it for
     * every one of the 65, with the dev unique enchant loaded. 2026-11-27: every armor row gains mana_battery (Mana Battery,
     * the seat's B6): armor's normal pool is five. 2026-11-28: every armor row gains recovery (R5): six. 2026-12-11 (U1):
     * fourteen weapon rows lose unbreaking, every one on a material with no durability (UnbreakingDurabilityContentTest). 2026-12-17: every tool row gains efficiency (class: tool, the seat's R2).
     */
    private static final List<String> MASTER_POOLS = List.of(
            "beehive=arcane_battery,empower,looting,mark,thick_skin",   // ADDED 2026-12-22 (the Beehive): the summoner pool; no soul_bond (no ride). RESTATED 2026-12-22 (u7/be-bees, L2): + mark, its left click orders the bees
            "blast_fungus=attunement,looting,mana_siphon",   // RESTATED 2026-12-22 (Mana Siphon, update 7): + mana_siphon on every mage weapon. RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-11-26: + blast_fungus, a nature mage weapon (attunement, unbreaking)
            "blaze_kings_staff=attunement,looting,mana_siphon",   // RESTATED 2026-12-22 (Mana Siphon, update 7): + mana_siphon on every mage weapon. RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "blaze_lantern=arcane_battery,empower,looting,mark,soul_bond,thick_skin",   // RESTATED 2026-12-21 (Arcane Battery, update 7): + arcane_battery on every summoner weapon. RESTATED 2026-12-21 (Mark, update 7): + mark on every summoner weapon (requires: direct_summon). RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. RESTATED 2026-12-17 (the seat's brief "J": the blaze gained a ride, so soul_bond's requires: ride is met; was empower,thick_skin). 2026-12-08 (C3): + empower, + thick_skin, the summoner enchants. 2026-12-01: NEW gear, not a change; a summoner weapon's pool, as the whistle's
            "boltor=deft_hands,extended_mag,looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-07 (E1): - expanded_quiver, a leggings enchant now   // 2026-12-07 (M1): + extended_mag
            "bone_club=critical,looting,sharpness",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-11-26: NEW gear, not a change; a melee weapon's pool, as the bottle's (M10)
            "bone_whistle=arcane_battery,empower,looting,mark,soul_bond,thick_skin",   // RESTATED 2026-12-21 (Arcane Battery, update 7): + arcane_battery on every summoner weapon. RESTATED 2026-12-21 (Mark, update 7): + mark on every summoner weapon (requires: direct_summon). RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-08 (C3): + empower, + thick_skin, the summoner enchants. 2026-11-25 (PR 5): a summoner weapon's pool is the universal one; 2026-12-08 (C3, S2): + soul_bond, the one summoner weapon whose summon can be ridden.
            "bow=deft_hands,looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-07 (Q2): - expanded_quiver, no quiver on a bow's item
            "brawlers_gauntlet=",
            "breacher=deft_hands,extended_mag,looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-07 (E1): - expanded_quiver, a leggings enchant now   // 2026-12-07 (M1): + extended_mag
            "broken_bottle=critical,looting,sharpness",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-11-25: NEW gear, not a change; a melee weapon's pool (K10)
            "buckler=bulwark,thorns,unbreaking",   // RESTATED 2026-12-18 (Ben: + buckler): NEW gear, a shield: the Shield's pool
            "chainmail_boots=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "chainmail_chestplate=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "chainmail_helmet=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "chainmail_leggings=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking", "copper_axe=efficiency,unbreaking", "copper_boots=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking", "copper_chestplate=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking", "copper_helmet=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking", "copper_hoe=efficiency,unbreaking", "copper_leggings=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "copper_pickaxe=efficiency,unbreaking", "copper_shovel=efficiency,unbreaking", "copper_spear=critical,looting,sharpness,unbreaking", "copper_sword=critical,looting,sharpness,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "crossbow=deft_hands,extended_mag,looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-05: the Ranger rework, PR F, a magazine and a reload   // 2026-12-07 (E1): - expanded_quiver, a leggings enchant now   // 2026-12-07 (M1): + extended_mag
            "crystal_shard_staff=attunement,looting,mana_siphon",   // RESTATED 2026-12-22 (Mana Siphon, update 7): + mana_siphon on every mage weapon. RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "cursed_emerald=attunement,looting,mana_siphon",   // RESTATED 2026-12-22 (Mana Siphon, update 7): + mana_siphon on every mage weapon. RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "diamond_axe=efficiency,unbreaking", "diamond_boots=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "diamond_chestplate=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "diamond_helmet=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "diamond_hoe=efficiency,unbreaking", "diamond_leggings=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "diamond_pickaxe=efficiency,unbreaking", "diamond_shovel=efficiency,unbreaking", "diamond_spear=critical,looting,sharpness,unbreaking", "diamond_sword=critical,looting,sharpness,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "dragons_breath=deft_hands,extended_mag,looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-07 (E1): - expanded_quiver, a leggings enchant now   // 2026-12-07 (M1): + extended_mag
            "dragons_plume=deft_hands,looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-07 (Q2): - expanded_quiver, no quiver on a bow's item
            "elytra=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",   // 2026-12-19 (the elytra): NEW gear, not a change; a chest piece, the armour normal pool
            "fletchers_quiver=",
            "flint_staff=attunement,looting,mana_siphon",   // RESTATED 2026-12-22 (Mana Siphon, update 7): + mana_siphon on every mage weapon. RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            // 2026-12-12 (B2, B4; RESTATED, B7): + the three gilded weapons, NEW gear, not a change: each rolls its base's pool.
            "gilded_bow=deft_hands,looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "gilded_crossbow=deft_hands,extended_mag,looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "gilded_slingshot=looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. RESTATED 2026-12-12 (W3): + unbreaking, its own durability
            "golden_axe=efficiency,unbreaking", "golden_boots=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "golden_chestplate=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "golden_helmet=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "golden_hoe=efficiency,unbreaking", "golden_leggings=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "golden_pickaxe=efficiency,unbreaking", "golden_shovel=efficiency,unbreaking", "golden_spear=critical,looting,sharpness,unbreaking", "golden_sword=critical,looting,sharpness,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "iron_axe=efficiency,unbreaking",
            "iron_boots=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "iron_chestplate=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "iron_helmet=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "iron_hoe=efficiency,unbreaking",
            "iron_leggings=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "iron_pickaxe=efficiency,unbreaking",
            "iron_shovel=efficiency,unbreaking",
            "iron_spear=critical,looting,sharpness,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-14: + the seven spears, each as its tier sword
            "iron_sword=critical,looting,sharpness,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "keen_charm=",
            "knell_beam=attunement,looting,mana_siphon",   // RESTATED 2026-12-22 (Mana Siphon, update 7): + mana_siphon on every mage weapon. RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "lapis_staff=attunement,looting,mana_siphon",   // RESTATED 2026-12-22 (Mana Siphon, update 7): + mana_siphon on every mage weapon. RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "leather_boots=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "leather_chestplate=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "leather_helmet=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "leather_leggings=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "living_lantern=attunement,looting,mana_siphon",   // RESTATED 2026-12-22 (Mana Siphon, update 7): + mana_siphon on every mage weapon. RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "locust=deft_hands,extended_mag,looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-07 (E1): - expanded_quiver, a leggings enchant now   // 2026-12-07 (M1): + extended_mag
            "mending_charm=",
            "mini_golem_seeds=arcane_battery,empower,looting,mark,thick_skin",   // RESTATED 2026-12-21 (Arcane Battery, update 7): + arcane_battery on every summoner weapon. RESTATED 2026-12-21 (Mark, update 7): + mark on every summoner weapon (requires: direct_summon). RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-08 (C3): + empower, + thick_skin, the summoner enchants. 2026-12-01: a summoner weapon's pool is the universal one (as the whistle's)
            "netherite_axe=efficiency,unbreaking", "netherite_boots=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "netherite_chestplate=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "netherite_helmet=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "netherite_hoe=efficiency,unbreaking", "netherite_leggings=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "netherite_pickaxe=efficiency,unbreaking", "netherite_shovel=efficiency,unbreaking", "netherite_spear=critical,looting,sharpness,unbreaking", "netherite_sword=critical,looting,sharpness,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "overgrown_totem=arcane_battery,empower,looting,mark,thick_skin",   // ADDED 2026-12-24 (u8/k-overgrown-totem): NEW gear, not in master's snapshot; the Mini Golem Seeds' row, READ off a run
            "revenant_repeater=looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-11-29: + revenant_repeater (R6: no quiver, no reload, as the crossbow)
            "rotten_scepter=attunement,looting,mana_siphon",   // ADDED 2026-12-24 (u8/j-rotten-scepter): NEW gear, not in master's snapshot; the Crystal Shard Staff's row
            "rusty_sword=critical,looting,sharpness,unbreaking",   // ADDED 2026-12-23 (u8/h-rusty-sword): NEW gear, not in master's snapshot; the Iron Sword's row, unbreaking taken out below as for every weapon
            "sages_scroll=",
            "shears=efficiency,unbreaking",
            "shield=bulwark,thorns,unbreaking",
            "short_bow=deft_hands,looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-07 (Q2): - expanded_quiver, no quiver on a bow's item
            // 2026-12-06: NEW gear (S1). No store, so ruling H drops deft_hands and expanded_quiver. unbreaking stayed, and
            // on a stick it granted nothing (no durability): the Flint Staff's case, a finding until 2026-12-11, when U1
            // took unbreaking off every item with no durability.
            "skreel_spear=critical,looting,sharpness,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. RESTATED 2026-12-18 (K1: + skreel_spear): NEW gear, a melee spear: the netherite spear's pool
            "slingshot=looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. RESTATED 2026-12-12 (W3): + unbreaking, its own durability
            "soul_knife=critical,looting,sharpness,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-11-28: NEW gear, not a change; a melee weapon's pool (undead had no element enchant until soul_siphon, 2026-12-20, which is Elemental and so never in this normal pool)
            "stone_axe=efficiency,unbreaking", "stone_hoe=efficiency,unbreaking", "stone_pickaxe=efficiency,unbreaking", "stone_shovel=efficiency,unbreaking", "stone_spear=critical,looting,sharpness,unbreaking", "stone_sword=critical,looting,sharpness,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.
            "tattered_bow=deft_hands,looting,power,unbreaking",   // ADDED 2026-12-24 (u8/i-tattered-bow): NEW gear, not in master's snapshot; the Short Bow's row, unbreaking taken out below as for every weapon
            "voidren_boots=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",   // RESTATED 2026-12-19 (the Voidren set, V1): NEW gear, armor's pool, as wither_rot's
            "voidren_chestplate=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            // RESTATED 2026-12-19: - "voidren_eye=empower,thick_skin", deleted (2026-12-18, R2: NEW gear, a summoner weapon).
            "voidren_helmet=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "voidren_leggings=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "ward_charm=",
            "whisper_of_the_void=deft_hands,looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-18 (R1): + whisper_of_the_void, a ranger bow: the plain Bow's pool
            "wither_rot_boots=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",   // 2026-12-03: NEW gear (A1), armor's pool
            "wither_rot_chestplate=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "wither_rot_helmet=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "wither_rot_leggings=growth,mana_bank,mana_battery,protection,recovery,soul_bank,unbreaking",
            "withered_shortbow=deft_hands,looting,power,unbreaking",   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon. 2026-12-07 (Q2): - expanded_quiver, no quiver on a bow's item
            "wooden_axe=efficiency,unbreaking", "wooden_hoe=efficiency,unbreaking", "wooden_pickaxe=efficiency,unbreaking", "wooden_shovel=efficiency,unbreaking", "wooden_spear=critical,looting,sharpness,unbreaking", "wooden_sword=critical,looting,sharpness,unbreaking"   // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting on every weapon, + critical on every melee weapon.

    );

    private record Loaded(List<GearDefinition> gear, EnchantRegistry real, EnchantRegistry dev, CandidateCascade cascade,
                          int weapons, int shields, int armor, int tools, int accessories) {}

    private static Loaded load() {
        Logger q = Logger.getLogger("UniqueSlotContentTest-" + System.nanoTime());
        q.setUseParentHandlers(false);
        File c = Path.of("src", "main", "resources", "content").toFile();
        var elements = new ElementLoader(q).loadAll(new File(c, "elements"));
        var w = new WeaponLoader(q).loadAll(new File(c, "weapons"));
        var s = new ShieldLoader(q).loadAll(new File(c, "shields"));
        var a = new ArmorLoader(q).loadAll(new File(c, "armor"));
        var t = new ToolLoader(q).loadAll(new File(c, "tools"));
        var x = new AccessoryLoader(q, 100.0).loadAll(new File(c, "accessories"), id -> false);
        List<GearDefinition> gear = new ArrayList<>();
        gear.addAll(w.all());
        gear.addAll(s.all());
        gear.addAll(a.all());
        gear.addAll(t.all());
        gear.addAll(x.all());
        EnchantRegistry real = EnchantLoader.withWeapons(q, id -> elements.find(id).isPresent(),
                w::find, false).withTools(ShippedTools.ids()).loadAll(new File(c, "enchants"));
        EnchantRegistry dev = EnchantLoader.withWeapons(q, id -> elements.find(id).isPresent(),
                w::find, true).withTools(ShippedTools.ids()).loadAll(new File(c, "enchants"));
        CandidateCascade cascade = new EnchantCandidatesLoader(q).load(new File(c, "enchant_candidates.yml"));
        return new Loaded(gear, real, dev, cascade, w.size(), s.size(), a.size(), t.size(), x.size());
    }

    private static List<String> ids(List<EnchantRoll.Rollable> pool) {
        return pool.stream().map(EnchantRoll.Rollable::enchantId).toList();
    }

    @Test
    void theShippedSetIsRecountedWithAControl() {
        Loaded l = load();
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 -> 46, ls content/weapons/*.yml | wc -l = 46
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 -> 47, ls content/weapons/*.yml | wc -l = 47
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 -> 48, ls content/weapons/*.yml | wc -l = 48
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 -> 49, ls content/weapons/*.yml | wc -l = 49
        assertEquals(49, l.weapons(), "RESTATED 2026-12-22: + beehive (44 -> 45; ls content/weapons/*.yml | wc -l = 45); RESTATED 2026-12-19: - voidren_eye, deleted (45 -> 44; ls content/weapons/*.yml | wc -l = 44); RESTATED 2026-12-18 (K1): + skreel_spear (44 -> 45; ls content/weapons/*.yml | wc -l = 45); 2026-12-18 (R2): + voidren_eye (RESTATED: 43 -> 44; ls content/weapons/*.yml | wc -l = 44); 2026-12-18 (R1): + whisper_of_the_void (RESTATED: 42 -> 43; ls content/weapons/*.yml | wc -l = 43); 2026-12-14: + the seven spears (RESTATED: 35 -> 42; ls content/weapons/*.yml | wc -l = 42); 2026-12-12: + the three gilded weapons (RESTATED, B7: 32 -> 35; ls content/weapons/*.yml | wc -l = 35); 2026-12-07: - dev_long_bow, deleted (ls content/weapons/*.yml | wc -l = 32); 2026-12-06: + dev_long_bow (ls content/weapons/*.yml | wc -l = 33); 2026-12-06: + slingshot (ls content/weapons/*.yml | wc -l = 32); 2026-12-01: + mini_golem_seeds (ls content/weapons/*.yml | wc -l = 31); 2026-12-01: + blaze_lantern (ls content/weapons/*.yml | wc -l = 30); 2026-11-29: + revenant_repeater (ls content/weapons/*.yml | wc -l = 29); 2026-11-28: + soul_knife (ls content/weapons/*.yml | wc -l = 28); 2026-11-25: + bone_whistle (PR 5); + broken_bottle; 2026-11-26: + blast_fungus; + bone_club; recount: ls content/weapons | wc -l = 27, 26 at 305e1361");
        assertEquals(2, l.shields());   // RESTATED 2026-12-18 (Ben: + buckler): 1 -> 2 (ls content/shields/*.yml | wc -l = 2)
        assertEquals(37, l.armor());   // RESTATED 2026-12-19: + the elytra (36 -> 37); RESTATED 2026-12-19: + the four voidren pieces (32 -> 36); 2026-12-03: + wither_rot (A1); 2026-11-25: + copper (C1); grep -h "^    material:" content/armor/*.yml | wc -l = 28
        assertEquals(29, l.tools());   // 2026-12-02: + the twenty crafted tools and the four netherite tools (grep -cE "^  [a-z_]+:\s*$" content/tools/*.yml, summed = 29)
        assertEquals(6, l.accessories());   // 2026-12-01: - blink_tome (enchantable now, B7, refused here likewise); - healing_tome (enchantable now: this loader has no enchants, so it is refused here, as the necklace and the Clump are); 2026-11-26: + healing_tome; + blink_tome
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 119 -> 120
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 120 -> 121
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 121 -> 122
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 122 -> 123
        assertEquals(123, l.gear().size());   // RESTATED 2026-12-22: + beehive (118 -> 119); RESTATED 2026-12-19: + the elytra (117 -> 118); RESTATED 2026-12-19: - voidren_eye, deleted (118 -> 117); RESTATED 2026-12-19 (the Voidren set): + the four voidren pieces (114 -> 118); RESTATED 2026-12-18 (Ben: + buckler): 113 -> 114; RESTATED 2026-12-18 (K1): + skreel_spear (112 -> 113); 2026-12-18 (R2): + voidren_eye (RESTATED: 111 -> 112); 2026-12-18 (R1): + whisper_of_the_void (RESTATED: 110 -> 111); 2026-12-14: + the seven spears (RESTATED: 103 -> 110); 2026-12-12: + the three gilded weapons (RESTATED, B7: 100 -> 103); 2026-12-07: - dev_long_bow (deleted); 2026-12-06: + dev_long_bow; + slingshot; 2026-12-03: + the four wither_rot pieces; 2026-12-02: + the twenty crafted tools and the four netherite tools; 2026-12-01: + mini_golem_seeds; 2026-12-01: + blaze_lantern; 2026-12-01: - blink_tome; - healing_tome (as above); 2026-11-29: + revenant_repeater; 2026-11-28: + soul_knife; 2026-11-25: + bone_whistle; + the four copper pieces (C1); + broken_bottle; 2026-11-26: + blast_fungus; + bone_club; + healing_tome; + blink_tome
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 119 -> 120
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 120 -> 121
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 121 -> 122
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 122 -> 123
        assertEquals(123, MASTER_POOLS.size(), "the snapshot covers the same 123 (RESTATED 2026-12-22: + beehive, 118 -> 119; RESTATED 2026-12-19: + the elytra, 117 -> 118; RESTATED 2026-12-19: - voidren_eye, deleted, 118 -> 117; RESTATED 2026-12-19: + the four voidren pieces, 114 -> 118; RESTATED 2026-12-18, Ben: + buckler, 113 -> 114; RESTATED 2026-12-18, K1: + skreel_spear, 112 -> 113; 2026-12-18, R2: + voidren_eye, RESTATED: 111 -> 112; 2026-12-18, R1: + whisper_of_the_void, RESTATED: 110 -> 111; 2026-12-14: + the seven spears, RESTATED: 103 -> 110; 2026-12-12: + the three gilded weapons, RESTATED, B7: 100 -> 103; 2026-12-07: - dev_long_bow, deleted; 2026-12-06: + dev_long_bow; + slingshot; 2026-12-03: + the four wither_rot pieces; 2026-12-02: + the twenty crafted tools and the four netherite tools; 2026-12-01: + mini_golem_seeds; 2026-12-01: + blaze_lantern; 2026-12-01: - blink_tome; - healing_tome, not loaded here; 2026-11-29: + revenant_repeater; 2026-11-28: + soul_knife)");
        // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
        // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
        // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
        // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
        // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
        assertEquals(64, l.real().size(), "2026-12-22 (Territorial, update 7): + territorial, RESTATED 62 -> 63; 2026-12-22 (Swarm, update 7): + swarm, RESTATED 61 -> 62; 2026-12-22 (Mana Siphon, update 7): + mana_siphon, RESTATED 58 -> 59; 2026-12-22 (Blaze Train, update 7): + blaze_train, RESTATED 59 -> 60; 2026-12-22 (Fireball, update 7): + fireball, RESTATED 58 -> 59; 2026-12-21 (Arcane Battery, update 7): + arcane_battery, RESTATED 57 -> 58; 2026-12-21 (Mark, update 7): + mark, RESTATED 56 -> 57; 2026-12-21 (Smelting Touch, update 7): + smelting_touch, RESTATED 55 -> 56; 2026-12-21 (Fragmentation, update 7): + fragmentation, RESTATED 54 -> 55; 2026-12-20 (Mending, update 6): + mending, RESTATED 53 -> 54; 2026-12-20 (Looting and Critical, update 6): + looting, + critical, RESTATED 51 -> 53; 2026-12-20 (update 6): + soul_siphon, 51 (RESTATED: 50 -> 51; ls content/enchants/*.yml | wc -l = 51); 2026-12-18 (R1): + voidpiercer, 50 (RESTATED: 49 -> 50; ls content/enchants/*.yml | wc -l = 50); 2026-12-17: + silk_touch, + fortune, + efficiency, 49 (RESTATED: 46 -> 49; ls content/enchants/*.yml | wc -l = 49); 2026-12-14: + lunge, 46 (RESTATED: 45 -> 46; ls content/enchants/*.yml | wc -l = 46); 2026-12-12 (P1): + piercing, 45 (RESTATED: 44 -> 45; ls content/enchants/*.yml | wc -l); 2026-12-12: + heavy_shots, 44 (RESTATED, B7: 43 -> 44; ls content/enchants/*.yml | wc -l); 2026-12-08: + soul_bond, 43 (ls content/enchants/*.yml | wc -l); 2026-12-08: + empower, + thick_skin, 42 (ls content/enchants/*.yml | wc -l); 2026-12-07: + extended_mag, 40 (ls content/enchants/*.yml | wc -l); 2026-12-01: + blink, + mirage, + blink_range, 39 (ls content/enchants/*.yml | wc -l); 2026-12-01: + radiant_pulse, + pulsar, + overflow, + refund, 36 (ls content/enchants/*.yml | wc -l); 2026-11-30: + one_of_us, 32 (ls content/enchants/*.yml | wc -l); 2026-11-28: + soul_bank, 31 (ls content/enchants/*.yml | wc -l); 2026-11-28: + chronos, 30 (ls content/enchants/*.yml | wc -l); 2026-11-28: + recovery, 29 (ls content/enchants/*.yml | wc -l); 2026-11-27: + mana_battery, 28 (ls content/enchants/*.yml | wc -l); 2026-11-26: + fast_and_fungal, + cluster_bombs, + drumming_beat, 27 (ls content/enchants/*.yml | wc -l; 26 at 921c953c, 24 at fcfbefbb); a real server (2026-11-25: + Sharpened Glass, 23 at 9a6ed020): the eleven, Kinetic Tremors, Airburst Flames, Lapis Crystal, (2026-11-24)"
                + " Shatter Caps, (2026-11-24) Focused Beam (2026-11-24) the five guaranteed cast tunes, Wildfire and (F3) Mana Burn");
        // Joined 2026-12-22: 60 -> 61 enchants (Blaze Train on Rapid Growth: + blaze_train; each side counted one more) at this position in the line
        // Joined 2026-12-22: 59 -> 60 enchants (Fireball on Mana Siphon: + fireball; each side counted one more) at this position in the line
        // RESTATED 2026-12-22 (Swarm, u7/bf-swarm: + swarm): 61 -> 62 enchants on this line
        // RESTATED 2026-12-22 (Territorial, u7/bg-territorial: + territorial): 62 -> 63 enchants on this line
        // RESTATED 2026-12-23 (u8/c-haze: + haze): 63 -> 64 enchants on this line
        assertEquals(64, l.dev().size(), "2026-12-22 (Territorial, update 7): + territorial, RESTATED 62 -> 63; 2026-12-22 (Swarm, update 7): + swarm, RESTATED 61 -> 62; 2026-12-22 (Mana Siphon, update 7): + mana_siphon, RESTATED 58 -> 59; 2026-12-22 (Blaze Train, update 7): + blaze_train, RESTATED 59 -> 60; 2026-12-22 (Fireball, update 7): + fireball, RESTATED 58 -> 59; 2026-12-21 (Arcane Battery, update 7): + arcane_battery, RESTATED 57 -> 58; 2026-12-21 (Mark, update 7): + mark, RESTATED 56 -> 57; 2026-12-21 (Smelting Touch, update 7): + smelting_touch, RESTATED 55 -> 56; 2026-12-21 (Fragmentation, update 7): + fragmentation, RESTATED 54 -> 55; 2026-12-20 (Mending, update 6): + mending, RESTATED 53 -> 54; 2026-12-20 (Looting and Critical, update 6): + looting, + critical, RESTATED 51 -> 53; 2026-12-20 (update 6): + soul_siphon, 51 (RESTATED: 50 -> 51; ls content/enchants/*.yml | wc -l = 51); 2026-12-18 (R1): + voidpiercer, 50 (RESTATED: 49 -> 50; ls content/enchants/*.yml | wc -l = 50); 2026-12-17: + silk_touch, + fortune, + efficiency, 49 (RESTATED: 46 -> 49; ls content/enchants/*.yml | wc -l = 49); 2026-12-14: + lunge, 46 (RESTATED: 45 -> 46; ls content/enchants/*.yml | wc -l = 46); 2026-12-12 (P1): + piercing, 45 (RESTATED: 44 -> 45; ls content/enchants/*.yml | wc -l); 2026-12-12: + heavy_shots, 44 (RESTATED, B7: 43 -> 44; ls content/enchants/*.yml | wc -l); 2026-12-08: + soul_bond, 43 (ls content/enchants/*.yml | wc -l); 2026-12-08: + empower, + thick_skin, 42 (ls content/enchants/*.yml | wc -l); 2026-12-07: + extended_mag, 40 (ls content/enchants/*.yml | wc -l); 2026-12-01: + blink, + mirage, + blink_range, 39 (ls content/enchants/*.yml | wc -l); 2026-12-01: + radiant_pulse, + pulsar, + overflow, + refund, 36 (ls content/enchants/*.yml | wc -l); 2026-11-30: + one_of_us, 32 (ls content/enchants/*.yml | wc -l); 2026-11-28: + soul_bank, 31 (ls content/enchants/*.yml | wc -l); 2026-11-28: + chronos, 30 (ls content/enchants/*.yml | wc -l); 2026-11-28: + recovery, 29 (ls content/enchants/*.yml | wc -l); 2026-11-27: + mana_battery, 28 (ls content/enchants/*.yml | wc -l); 2026-11-26: + fast_and_fungal, + cluster_bombs, + drumming_beat, 27 (ls content/enchants/*.yml | wc -l; 26 at 921c953c, 24 at fcfbefbb); a dev server: the same, since the dev example was deleted (W5); 2026-11-25: + sharpened_glass");
        assertNotSame(CandidateCascade.ONE, l.cascade(), "Ben's file loaded, not the fallback");
    }

    /** {@code row} with fortune added, sorted, when its gear is a tool of a digging kind (2026-12-21, Smelting Touch, update 7). */
    private static String withFortuneOnADiggingTool(String row, Loaded l) {
        String id = row.substring(0, row.indexOf('='));
        boolean digs = l.gear().stream().anyMatch(g -> g.id().equals(id)
                && g instanceof io.github.butterflysmp.rpg.core.weapon.ToolDefinition t && t.kind().hasMiningLoot());
        if (!digs) return row;
        String pool = row.substring(row.indexOf('=') + 1);
        List<String> ids = new ArrayList<>(java.util.Arrays.stream(pool.split(",")).filter(s -> !s.isEmpty()).toList());
        ids.add("fortune");
        ids.sort(null);
        return id + "=" + String.join(",", ids);
    }

    /** {@code row} with mending added, sorted, when its pool holds unbreaking (2026-12-20, Mending, update 6). */
    private static String withMending(String row) {
        String pool = row.substring(row.indexOf('=') + 1);
        List<String> ids = new ArrayList<>(java.util.Arrays.stream(pool.split(",")).filter(s -> !s.isEmpty()).toList());
        if (!ids.contains("unbreaking")) return row;
        ids.add("mending");
        ids.sort(null);
        return row.substring(0, row.indexOf('=') + 1) + String.join(",", ids);
    }

    /** Slots 2-3's pool (W4), for every shipped gear, is master's pool exactly: neither new mechanism took anything from it. */
    @Test
    void theNormalPoolOfEveryShippedGearIsUnchangedFromMaster() {
        Loaded l = load();
        var roster = EnchantRollItems.roster(l.dev().all());
        List<String> after = new ArrayList<>();
        var rides = ShippedRides.shipped();   // S2 (Soul Bond, 2026-12-08): the roll's ride quantity, as production binds it
        for (GearDefinition g : l.gear()) {
            var cls = GearItems.gearClassOf(g);
            List<String> pool = cls == null ? List.of() : ids(EnchantRoll.normalPoolFor(ShippedDurability.has(g, rides), cls, roster));
            after.add(g.id() + "=" + String.join(",", pool));
        }
        after.sort(null);
        // RESTATED 2026-12-20 (unbreakable gear, update 6; Ben: "Remove unbreaking from the pool of common enchants for non
        // tools"): master's snapshot with unbreaking taken out of every unbreakable gear's row (every weapon, shield and
        // hit-worn armour piece). The tools' and the elytra's rows are master's exactly.
        java.util.Set<String> unbreakable = new java.util.HashSet<>();
        for (GearDefinition g : l.gear()) if (GearItems.unbreakable(g)) unbreakable.add(g.id());
        List<String> expected = new ArrayList<>();
        for (String row : MASTER_POOLS) {
            String id = row.substring(0, row.indexOf('='));
            // 2026-12-20 (Mending, update 6): every row that offers unbreaking and is not unbreakable (the tools and the
            // elytra) gains mending, which requires durability as Unbreaking does. Every other row is unchanged by it.
            // RESTATED 2026-12-21 (Smelting Touch, update 7; Ben: "Also move fortune to common enchant pool"): every DIGGING
            // tool's row also gains fortune (requires: mining_loot); shears' and every other row are unchanged by it.
            if (!unbreakable.contains(id)) { expected.add(withFortuneOnADiggingTool(withMending(row), l)); continue; }
            String pool = row.substring(row.indexOf('=') + 1);
            expected.add(id + "=" + String.join(",", java.util.Arrays.stream(pool.split(","))
                    .filter(s -> !s.isEmpty() && !s.equals("unbreaking")).toList()));
        }
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 83 -> 84
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 84 -> 85
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 85 -> 86
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 86 -> 87
        assertEquals(87, unbreakable.size(), "CONTROL: 49 weapons, 2 shields and 36 hit-worn armour pieces");   // RESTATED 2026-12-22: + beehive, 82 -> 83
        assertEquals(expected, after);
    }

    /** U5 over every shipped gear: a weapon's accessor returns its element; every other kind, empty. */
    @Test
    void theElementAccessorAnswersForEveryKind() {
        Loaded l = load();
        int withElement = 0;
        for (GearDefinition g : l.gear()) {
            if (g instanceof WeaponDefinition w) {
                assertEquals(Optional.of(w.element()), g.gearElement(), g.id());
                withElement++;
            } else {
                assertEquals(Optional.empty(), g.gearElement(), g.id() + " declares no element");
            }
        }
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): kinetic: 45 -> 46
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): kinetic: 46 -> 47
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): kinetic: 47 -> 48
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): kinetic: 48 -> 49
        assertEquals(49, withElement); // RESTATED 2026-12-22: + beehive, nature (44 -> 45); RESTATED 2026-12-19: - voidren_eye, void, deleted (45 -> 44); RESTATED 2026-12-18 (K1): + skreel_spear, kinetic (44 -> 45); 2026-12-18 (R2): + voidren_eye, void (RESTATED: 43 -> 44); 2026-12-18 (R1): + whisper_of_the_void, void (RESTATED: 42 -> 43); 2026-12-14: + the seven spears, kinetic (RESTATED: 35 -> 42); 2026-12-12: + the three gilded weapons, kinetic (RESTATED, B7: 32 -> 35); 2026-12-07: - dev_long_bow (deleted); 2026-12-06: + dev_long_bow (kinetic); + slingshot (kinetic); 2026-12-01: + mini_golem_seeds (kinetic); 2026-12-01: + blaze_lantern (fire); 2026-11-29: + revenant_repeater (undead); 2026-11-28: + soul_knife (undead); 2026-11-25: + bone_whistle (PR 5); + broken_bottle; 2026-11-26: + blast_fungus; + bone_club; ls content/weapons | wc -l = 27
    }

    private static final List<String> FIRE_MAGE = List.of("blaze_kings_staff", "flint_staff", "living_lantern");
    /** SOUL SIPHON (2026-12-20, update 6; Ben: "Those two, Elemental column"): the two weapons whose element is undead. */
    private static final List<String> UNDEAD = List.of("revenant_repeater", "soul_knife");
    /** HAZE (2026-12-23, u8/c-haze; Ben: "Void Ranger weapons"): void AND ranger. knell_beam is void but mage: its pool stays empty. */
    private static final List<String> VOID_RANGER = List.of("dragons_plume", "whisper_of_the_void");

    /** The unique pool: Kinetic Tremors on every KINETIC weapon (17 of them since 2026-11-26 and the Bone Club, all three classes), and (F3, 2026-11-24) Mana Burn on the three fire MAGE weapons; nothing anywhere else. */
    @Test
    void theUniquePoolIsKineticTremorsOnEveryKineticWeaponAndEmptyElsewhere() {
        Loaded l = load();
        var roster = EnchantRollItems.roster(l.dev().all());
        int kinetic = 0;
        List<String> undead = new java.util.ArrayList<>();   // SOUL SIPHON, 2026-12-20
        List<String> voidRanger = new java.util.ArrayList<>();   // HAZE, 2026-12-23
        int fireMage = 0;   // MANA BURN (F3, 2026-11-24): element fire AND class mage, the three fire mage weapons
        List<String> tremorKinetic = new java.util.ArrayList<>();
        List<String> barredKinetic = new java.util.ArrayList<>();
        for (GearDefinition g : l.gear()) {
            var cls = GearItems.gearClassOf(g);
            List<String> pool = cls == null ? List.of()
                    : ids(EnchantRoll.uniquePoolFor(g.gearElement(), ShippedDurability.has(g), cls, roster));
            if (g.gearElement().equals(Optional.of("kinetic"))) {
                // RULING K (2026-12-01; Ben: "That's fine for now"): never on a weapon with no wielder's hit.
                if (ShippedDurability.has(g).wielderHit()) {
                    assertEquals(List.of("kinetic_tremors"), pool, g.id());
                    tremorKinetic.add(g.id());
                } else {
                    assertEquals(List.of(), pool, g.id() + ": its hits are its summon's");
                    barredKinetic.add(g.id());
                }
                kinetic++;
            } else if (FIRE_MAGE.contains(g.id())) {
                assertEquals(List.of("mana_burn"), pool, g.id());
                fireMage++;
            } else if (g.id().equals("blaze_lantern")) {
                // 2026-12-22 (Mana Burn on the Blaze Lantern, Y1): the fire summoner weapon's Elemental pool was empty; it is mana_burn.
                assertEquals(List.of("mana_burn"), pool, g.id());
            } else if (g.gearElement().equals(Optional.of("undead"))) {
                // CHANGED 2026-12-20 (Soul Siphon, update 6): the undead weapons' Elemental pool was empty; it is soul_siphon.
                assertEquals(List.of("soul_siphon"), pool, g.id());
                undead.add(g.id());
            } else if (VOID_RANGER.contains(g.id())) {
                // RESTATED 2026-12-23 (u8/c-haze): the void ranger weapons' Elemental pool was empty; it is haze.
                assertEquals(List.of("haze"), pool, g.id());
                voidRanger.add(g.id());
            } else {
                assertEquals(List.of(), pool, g.id());
            }
        }
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): kinetic: 31 -> 32
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): kinetic: 32 -> 33
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): kinetic: 33 -> 34
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): kinetic: 34 -> 35, grep -l '^element: kinetic' content/weapons/*.yml | wc -l = 35
        assertEquals(35, kinetic, "the kinetic weapons (RESTATED 2026-12-18, K1: + skreel_spear, kinetic, 30 -> 31; 2026-12-14: + the seven spears, BEN: kinetic as the swords, RESTATED: 23 -> 30; 2026-12-12: + the three gilded weapons, BEN: \"Kinetic\", RESTATED, B7: 20 -> 23; 2026-12-08: + bone_whistle, Ben: \"Kinetic\", 20; 2026-12-07: - dev_long_bow, deleted, 19; 2026-12-06: + dev_long_bow, 20; + slingshot, 19; 2026-12-01: + mini_golem_seeds, 18; 2026-11-25: + broken_bottle, 15 at 9c01d43f; 2026-11-26: + bone_club, 16 at 305e1361): grep -l '^element: kinetic' content/weapons/*.yml | wc -l");
        // 2026-12-08: the whistle joins the seeds. Both its triggers are summon casts, so it has no wielder's hit.
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): a kinetic summoner weapon, as the Mini Golem Seeds
        assertEquals(List.of("bone_whistle", "mini_golem_seeds", "overgrown_totem"), barredKinetic.stream().sorted().toList(),
                "ruling K bars exactly the two summoner weapons whose hits are their summon's");
        // grep -l '^element: kinetic' content/weapons/*.yml, 2026-12-01: 18, of which every one but the seeds.
        assertEquals(List.of("boltor", "bone_club", "bow", "breacher", "broken_bottle", "copper_spear", "copper_sword", "crossbow",
                "crystal_shard_staff", "cursed_emerald", "diamond_spear", "diamond_sword", "gilded_bow", "gilded_crossbow", "gilded_slingshot", "golden_spear", "golden_sword", "iron_spear", "iron_sword", "lapis_staff",
                // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): kinetic, as the swords
                // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): kinetic, as the Short Bow
                // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): kinetic, as the Crystal Shard Staff
                "netherite_spear", "netherite_sword", "rotten_scepter", "rusty_sword", "short_bow", "skreel_spear", "slingshot", "stone_spear", "stone_sword", "tattered_bow", "wooden_spear", "wooden_sword"), tremorKinetic.stream().sorted().toList(),
                "every OTHER kinetic weapon keeps it (RESTATED 2026-12-18, K1: + skreel_spear; RESTATED 2026-12-14: + the seven spears, as the swords; RESTATED 2026-12-12, B7: + the three gilded weapons, as their bases)");
        assertEquals(3, fireMage, "blaze_kings_staff, flint_staff, living_lantern; dragons_breath is fire but ranger");
        assertEquals(UNDEAD, undead.stream().sorted().toList(), "soul_siphon on exactly the two undead weapons (2026-12-20)");
        assertEquals(VOID_RANGER, voidRanger.stream().sorted().toList(), "haze on exactly the two void ranger weapons (2026-12-23)");
        // And on a REAL server the same: Tremors is real content, not a dev fixture.
        var realRoster = EnchantRollItems.roster(l.real().all());
        for (GearDefinition g : l.gear()) {
            var cls = GearItems.gearClassOf(g);
            if (cls == null) continue;
            boolean tremors = g.gearElement().equals(Optional.of("kinetic")) && ShippedDurability.has(g).wielderHit();   // K
            assertEquals(tremors ? List.of("kinetic_tremors")
                            : FIRE_MAGE.contains(g.id()) ? List.of("mana_burn")
                            : g.id().equals("blaze_lantern") ? List.of("mana_burn")   // 2026-12-22 (Y1): the fire summoner weapon
                            : VOID_RANGER.contains(g.id()) ? List.of("haze")   // 2026-12-23, u8/c-haze
                            : UNDEAD.contains(g.id()) ? List.of("soul_siphon") : List.of(),   // 2026-12-20, update 6
                    ids(EnchantRoll.uniquePoolFor(g.gearElement(), ShippedDurability.has(g), cls, realRoster)), g.id());
        }
    }

    /**
     * W2 over every shipped gear: the weapon pool is EMPTY everywhere except the Living Lantern's, which is Airburst
     * Flames (PR E). The PR that ships Lapis Crystal changes exactly the Lapis Staff's row. (Was "empty everywhere" in PR
     * A, before any weapon-specific enchant shipped.)
     */
    @Test
    void theWeaponPoolIsAirburstOnTheLanternAndEmptyOnEveryOtherGear() {
        Loaded l = load();
        assertTrue(l.dev().find("airburst_flames").isPresent(), "CONTROL: the loader knew the weapons and kept it");
        var roster = EnchantRollItems.roster(l.dev().all());
        int checked = 0;
        for (GearDefinition g : l.gear()) {
            var cls = GearItems.gearClassOf(g);
            if (cls == null) continue;
            assertEquals(g.id().equals("living_lantern") ? List.of("airburst_flames", "wildfire")
                            : g.id().equals("lapis_staff") ? List.of("lapis_crystal", "polished_scepter")
                            : g.id().equals("breacher") ? List.of("shatter_caps")
                            : g.id().equals("cursed_emerald") ? List.of("echo_beam", "focused_beam")
                            : g.id().equals("flint_staff") ? List.of("large_sparks")
                            : g.id().equals("crystal_shard_staff") ? List.of("fragmentation", "sharp_crystals")   // RESTATED 2026-12-21 (Fragmentation, update 7)
                            : g.id().equals("knell_beam") ? List.of("early_toll")
                            : g.id().equals("broken_bottle") ? List.of("sharpened_glass")
                            : g.id().equals("blast_fungus") ? List.of("cluster_bombs", "rapid_growth")   // RESTATED 2026-12-22 (Rapid Growth, update 7): was fast_and_fungal
                            : g.id().equals("bone_club") ? List.of("drumming_beat")
                            // 2026-12-22 (the Fireball enchant, update 7): Fireball, the weapon slot of the Blaze Lantern alone (guaranteed). It was empty.
                            // RESTATED 2026-12-22 (Blaze Train, update 7): + blaze_train, the same slot, not guaranteed.
                            : g.id().equals("blaze_lantern") ? List.of("blaze_train", "fireball")
                            // 2026-12-22 (Swarm, u7/bf-swarm): Swarm, the weapon slot of the Beehive alone (guaranteed). It was empty.
                            // RESTATED 2026-12-22 (Territorial, u7/bg-territorial): + territorial, the same slot, not guaranteed.
                            : g.id().equals("beehive") ? List.of("swarm", "territorial")
                            // 2026-12-12 (B6; RESTATED, B7): Heavy Shots, the weapon slot of both crossbows. They were empty. RESTATED 2026-12-12 (P1): + Piercing.
                            : g.id().equals("crossbow") || g.id().equals("gilded_crossbow") ? List.of("heavy_shots", "piercing")
                            // 2026-12-14 (N1): Lunge, the weapon slot of the seven spears.
                            // 2026-12-18 (R1): Voidpiercer, the weapon slot of the Whisper of the Void alone.
                            : g.id().equals("whisper_of_the_void") ? List.of("voidpiercer")
                            : g.id().endsWith("_spear") ? List.of("lunge")
                            // 2026-12-17 (the seat's R4): Silk Touch and Fortune, the first column of every digging tool; never shears. (`g instanceof ToolDefinition t` tests the type and names it t when it passes.)
                            // RESTATED 2026-12-21 (Smelting Touch, update 7): Fortune left the first column (a Common enchant now);
                            // Smelting Touch joined it on the seven pickaxes. It read List.of("fortune", "silk_touch") on every digging tool.
                            : g instanceof io.github.butterflysmp.rpg.core.weapon.ToolDefinition t && t.kind() == io.github.butterflysmp.rpg.core.weapon.ToolKind.PICKAXE ? List.of("silk_touch", "smelting_touch")
                            : g instanceof io.github.butterflysmp.rpg.core.weapon.ToolDefinition t && t.kind() != io.github.butterflysmp.rpg.core.weapon.ToolKind.SHEARS ? List.of("silk_touch")
                            : List.of(),   // 2026-11-25, K10; 2026-11-26, F7; 2026-11-26, M10
                    ids(EnchantRoll.weaponPoolFor(g.id(), ShippedDurability.has(g), cls, roster)), g.id());
            checked++;
        }
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): no enchant of its own (Ben: "None"), an empty weapon slot: 119 -> 120
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): no enchant of its own, an empty weapon slot: 120 -> 121
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): no enchant of its own, an empty weapon slot: 121 -> 122
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): no enchant of its own, an empty weapon slot: 122 -> 123
        assertEquals(123, checked, "the control: every shipped gear was asked");   // RESTATED 2026-12-22: + beehive (118 -> 119); RESTATED 2026-12-19: + the elytra (117 -> 118); RESTATED 2026-12-19: - voidren_eye, deleted (118 -> 117); RESTATED 2026-12-19: + the four voidren pieces, armour: an empty weapon slot (114 -> 118); RESTATED 2026-12-18 (Ben: + buckler), a shield: an empty weapon slot (113 -> 114); RESTATED 2026-12-18 (K1): + skreel_spear, an empty weapon slot (112 -> 113); 2026-12-18 (R2): + voidren_eye, an empty weapon slot (RESTATED: 111 -> 112); 2026-12-18 (R1): + whisper_of_the_void (RESTATED: 110 -> 111); 2026-12-14: + the seven spears (RESTATED: 103 -> 110); 2026-12-12: + the three gilded weapons (RESTATED, B7: 100 -> 103); 2026-12-07: - dev_long_bow (deleted); 2026-12-06: + dev_long_bow; + slingshot; 2026-12-03: + the four wither_rot pieces; 2026-12-02: + the twenty crafted tools and the four netherite tools; 2026-12-01: + mini_golem_seeds; 2026-12-01: + blaze_lantern; 2026-12-01: - blink_tome; - healing_tome (not loaded here); 2026-11-28: + soul_knife; 2026-11-25: + copper; + broken_bottle; 2026-11-26: + blast_fungus; + bone_club; + healing_tome; + blink_tome
    }

    /**
     * 200 seeded rolls of every shipped gear through Ben's real cascade file: four slots; slot 0 only from the weapon pool,
     * slot 1 only from the unique pool, slots 2-3 only from the normal pool (W2); at most four candidates a slot.
     */
    @Test
    void overEveryShippedGearEachSlotHoldsOnlyItsOwnKind() {
        Loaded l = load();
        var roster = EnchantRollItems.roster(l.dev().all());
        Random random = new Random(383L);
        int uniqueFilled = 0, normalFilled = 0;
        for (GearDefinition g : l.gear()) {
            var cls = GearItems.gearClassOf(g);
            if (cls == null) continue;
            List<String> unique = ids(EnchantRoll.uniquePoolFor(g.gearElement(), ShippedDurability.has(g), cls, roster));
            List<String> weapon = ids(EnchantRoll.weaponPoolFor(g.id(), ShippedDurability.has(g), cls, roster));
            List<String> normal = ids(EnchantRoll.normalPoolFor(ShippedDurability.has(g), cls, roster));
            for (int i = 0; i < 200; i++) {
                EnchantState s = EnchantRoll.roll(g.id(), g.gearElement(), ShippedDurability.has(g), cls, roster, l.cascade(),
                        random::nextDouble);
                assertEquals(4, s.slots().size(), g.id());
                for (int slot = 0; slot < 4; slot++) {
                    assertTrue(s.slots().get(slot).candidates().size() <= 4);
                    for (EnchantCandidate cand : s.slots().get(slot).candidates()) {
                        // RESTATED 2026-12-20 (update 6): by the GEAR's columns, so armour's four are all NORMAL.
                        List<String> allowed = switch (EnchantRoll.kindOf(slot, cls)) {
                            case WEAPON -> weapon;
                            case UNIQUE -> unique;
                            case NORMAL -> normal;
                        };
                        assertTrue(allowed.contains(cand.enchantId()), g.id() + " slot " + slot + ": " + cand.enchantId());
                        if (slot == EnchantRoll.UNIQUE_SLOT) uniqueFilled++; else normalFilled++;
                    }
                }
            }
        }
        assertTrue(uniqueFilled > 0 && normalFilled > 0, "the control: both kinds of slot were filled");
    }
}
