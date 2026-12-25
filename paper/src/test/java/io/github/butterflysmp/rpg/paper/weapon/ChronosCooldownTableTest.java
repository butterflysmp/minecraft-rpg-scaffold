package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.AbilityRegistry;
import io.github.butterflysmp.rpg.core.ability.AbilityService;
import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.combat.CooldownReduction;
import io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.AbilityLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * CHRONOS OVER THE SHIPPED CONTENT, EXECUTED (the seat's T3 to T5 and T9, 2026-11-28), through the functions the press uses:
 * the base is {@code AbilityService.stampedCooldownTicks} (the tune, attack speed 1.0, the in-flight floor: what the
 * engine starts today), then {@link CooldownReduction#start} with the cast's in-flight floor, as {@code resolve} calls it.
 * The gate's predictions (CH2 to CH6) are read off these rows.
 */
class ChronosCooldownTableTest {

    private static final Logger LOG = Logger.getLogger("ChronosCooldownTableTest");

    private static int at(AbilityDefinition def, List<ActiveBehaviour> beh, int percent, CooldownReduction.Kind kind) {
        int base = AbilityService.stampedCooldownTicks(def, beh, 1.0);
        return CooldownReduction.start(base, percent, kind, CastSpec.minimumCooldownTicks(def.cast())).ticks();
    }

    /**
     * T4 (i): EVERY shipped weapon trigger, its base and its I / II / III. Pinned whole, so a content change to any weapon's
     * cooldown shows here as a moved row. Read off this run before pinning (never predicted by hand).
     */
    @Test
    void everyShippedWeaponTrigger() {
        var c = TrueTooltipsConsistencyTest.load();
        List<String> rows = new ArrayList<>();
        for (WeaponDefinition w : c.weapons()) {
            for (TriggerBinding t : w.triggers()) {
                AbilityDefinition d = t.ability();
                rows.add(w.id() + "/" + t.input() + " base=" + at(d, List.of(), 0, CooldownReduction.Kind.WEAPON)
                        + " I=" + at(d, List.of(), 10, CooldownReduction.Kind.WEAPON)
                        + " II=" + at(d, List.of(), 20, CooldownReduction.Kind.WEAPON)
                        + " III=" + at(d, List.of(), 30, CooldownReduction.Kind.WEAPON)
                        + " floor=" + CastSpec.minimumCooldownTicks(d.cast()));
            }
        }
        rows.forEach(r -> System.out.println("CHRONOS WEAPON " + r));
        assertEquals(EXPECTED_WEAPONS, rows);
    }

    /**
     * T5 and CH2 to CH4 on the Blast Fungus. RESTATED 2026-12-22 (Rapid Growth, update 7): Fast and Fungal is DELETED, so
     * the CH4 rows that priced it (120 - 60 = 60, then 42; and the other order's 24) are REMOVED with it: no shipped enchant
     * cuts a cooldown by a flat amount now, and the order flat-then-percent stays pinned on its fixture in core
     * ({@code AbilityServiceChronosTest}, a -60 tune). In their place: Rapid Growth III, which does NOT change the cooldown,
     * so the press reads exactly the base rows with it active. (The method's name is kept for the gate document that cites it.)
     */
    @Test
    void theOrder_flatFirstThenThePercent() {
        var c = TrueTooltipsConsistencyTest.load();
        WeaponDefinition fungus = c.weapons().stream().filter(w -> w.id().equals("blast_fungus")).findFirst().orElseThrow();
        AbilityDefinition press = fungus.trigger("right_click").orElseThrow().ability();
        List<ActiveBehaviour> rapid3 = BehaviourItems.activeOf(TrueTooltipsConsistencyTest.activeAt("rapid_growth", 3),
                fungus.id(), c.enchants()::find);
        assertEquals(1, rapid3.size(), "CONTROL: Rapid Growth III is active on the Blast Fungus (a missing id would be an empty list)");
        assertEquals(120, at(press, List.of(), 0, CooldownReduction.Kind.WEAPON), "CH2's base; RESTATED 2026-12-22 (BEN: \"Decrease cooldown from 7s -> 6s\"), was 140");
        assertEquals(List.of(108, 96, 84), List.of(at(press, List.of(), 10, CooldownReduction.Kind.WEAPON),
                at(press, List.of(), 20, CooldownReduction.Kind.WEAPON), at(press, List.of(), 30, CooldownReduction.Kind.WEAPON)),
                "CH2 and CH3 (RESTATED 2026-12-22: were 126, 112, 98 at base 140)");
        assertEquals(List.of(120, 108, 96, 84), List.of(at(press, rapid3, 0, CooldownReduction.Kind.WEAPON),
                at(press, rapid3, 10, CooldownReduction.Kind.WEAPON), at(press, rapid3, 20, CooldownReduction.Kind.WEAPON),
                at(press, rapid3, 30, CooldownReduction.Kind.WEAPON)), "Rapid Growth III: the cooldown is NOT changed by it");
    }

    /**
     * T4 (ii) and (iii): every shipped build ability, as an ACTIVE and as an ULTIMATE, at III. An Ultimate is never reduced
     * whatever it is; the gate's CH5 (Solar Lance, 100 -> 70) and CH6 (Smolder, 6000 -> 6000) are read here.
     */
    @Test
    void theStonesAbilities() {
        AbilityRegistry abilities = new AbilityLoader(LOG).loadAll(new File("src/main/resources/content/abilities"));
        AbilityDefinition lance = abilities.find("solar_lance").orElseThrow();
        AbilityDefinition smolder = abilities.find("smolder").orElseThrow();
        AbilityDefinition flare = abilities.find("solar_flare").orElseThrow();
        assertEquals(List.of(100, 90, 80, 70), List.of(at(lance, List.of(), 0, CooldownReduction.Kind.ACTIVE),
                at(lance, List.of(), 10, CooldownReduction.Kind.ACTIVE), at(lance, List.of(), 20, CooldownReduction.Kind.ACTIVE),
                at(lance, List.of(), 30, CooldownReduction.Kind.ACTIVE)), "CH5");
        assertEquals(6000, at(smolder, List.of(), 30, CooldownReduction.Kind.ULTIMATE), "CH6");
        assertEquals(4200, at(flare, List.of(), 30, CooldownReduction.Kind.ULTIMATE));
        assertEquals(1200, CooldownReduction.start(1200, 30, CooldownReduction.Kind.ACCESSORY).ticks(), "the tome's kind");
    }

    /**
     * A FINDING, RECORDED (NAME THE QUANTITY, the standing decision; PLAN-recovery-chronos.md 2.9): a HELD right click's
     * real fire interval is the cooldown rounded UP to the 4-tick input grid, {@code ceil(n / 4) x 4} -- an UNTESTED
     * EMPIRICAL FIT (standing-decisions.md), with one measurement: a held 14 fires every 16 (GATE-living-lantern HF1R3,
     * 2026-11-22). Under that fit Chronos's held effect on a fast weapon is partly swallowed: the Boltor's 16 reduces to
     * 14 / 13 / 11 and HOLDS at 16 / 16 / 12. A CLICKED press and a stone cast are not on the grid. This row computes the
     * fit; it does not measure the client, and it asserts nothing Ben ruled.
     */
    @Test
    void heldFire_underTheGridFit_isRecorded() {
        int[][] boltor = {{16, 16}, {14, 16}, {13, 16}, {11, 12}};   // started, held interval under the fit
        for (int[] r : boltor) assertEquals(r[1], (r[0] + 3) / 4 * 4, "ceil(" + r[0] + " / 4) x 4");
        assertEquals(List.of(16, 14, 13, 11), List.of(CooldownReduction.reduce(16, 0), CooldownReduction.reduce(16, 10),
                CooldownReduction.reduce(16, 20), CooldownReduction.reduce(16, 30)));
    }

    /** Read off the run of 2026-11-28 on feat/chronos, then pinned. */
    static final List<String> EXPECTED_WEAPONS = List.of(
            "beehive/right_click base=600 I=540 II=480 III=420 floor=0",   // ADDED 2026-12-22 (the Beehive; BEN: "The hive has a 30 second cooldown"), READ off this run
            "beehive/left_click base=0 I=0 II=0 III=0 floor=0",   // ADDED 2026-12-22 (u7/be-bees, L1: "Sting" authors no cooldown), READ off this run
            "blast_fungus/right_click base=120 I=108 II=96 III=84 floor=0",   // RESTATED 2026-12-22 (BEN: "Decrease cooldown from 7s -> 6s"): was base=140 I=126 II=112 III=98
            "blaze_kings_staff/right_click base=8 I=7 II=6 III=6 floor=0",
            "blaze_lantern/right_click base=400 I=360 II=320 III=280 floor=0",   // 2026-12-01: + blaze_lantern
            "blaze_lantern/left_click base=0 I=0 II=0 III=0 floor=0",
            "boltor/right_click base=16 I=14 II=13 III=11 floor=0",
            "bone_club/left_click base=0 I=0 II=0 III=0 floor=0",
            "bone_club/jump_attack base=0 I=0 II=0 III=0 floor=0",   // 2026-12-08: + Fracture (JA5: no cooldown)
            "bone_whistle/right_click base=400 I=360 II=320 III=280 floor=0",
            "bone_whistle/left_click base=0 I=0 II=0 III=0 floor=0",
            "bow/draw base=0 I=0 II=0 III=0 floor=0",   // the bow engine, 2026-12-05 (was bow/shot)
            "breacher/right_click base=20 I=18 II=16 III=14 floor=0",
            "broken_bottle/left_click base=0 I=0 II=0 III=0 floor=0",
            "copper_spear/left_click base=0 I=0 II=0 III=0 floor=0",
            "copper_sword/left_click base=0 I=0 II=0 III=0 floor=0",
            "crossbow/right_click base=40 I=36 II=32 III=28 floor=0",   // RESTATED 2026-12-12 (B7: base 20 -> 40, BEN: "Crossbow Time between shots 1.0s -> 2.0s"). the crossbow standard, 2026-12-05 (was crossbow/shot)
            "crystal_shard_staff/right_click base=16 I=14 II=13 III=11 floor=0",
            "cursed_emerald/right_click base=32 I=29 II=26 III=24 floor=24",   // BEN 2026-12-12: 30 -> 32 (READ off the run)
            "diamond_spear/left_click base=0 I=0 II=0 III=0 floor=0",
            "diamond_sword/left_click base=0 I=0 II=0 III=0 floor=0",
            "dragons_breath/right_click base=32 I=29 II=26 III=22 floor=0",
            "dragons_plume/draw base=0 I=0 II=0 III=0 floor=0",
            "flint_staff/right_click base=24 I=22 II=19 III=17 floor=0",
            "gilded_bow/draw base=0 I=0 II=0 III=0 floor=0",   // 2026-12-12: + the three gilded weapons, each its base's cooldown (RESTATED, B7)
            "gilded_crossbow/right_click base=40 I=36 II=32 III=28 floor=0",
            "gilded_slingshot/draw base=0 I=0 II=0 III=0 floor=0",
            "golden_spear/left_click base=0 I=0 II=0 III=0 floor=0",
            "golden_sword/left_click base=0 I=0 II=0 III=0 floor=0",
            "iron_spear/left_click base=0 I=0 II=0 III=0 floor=0",
            "iron_sword/left_click base=0 I=0 II=0 III=0 floor=0",
            "knell_beam/right_click base=48 I=43 II=38 III=34 floor=24",
            "lapis_staff/right_click base=16 I=14 II=13 III=11 floor=0",   // RESTATED 2026-12-23 (BEN: "...cooldown on the Lapis Staff from 1.2s to 0.8s"): was base=24 I=22 II=19 III=17 (READ off the run). BEN 2026-12-12: 20 -> 24
            "living_lantern/right_click base=40 I=36 II=32 III=28 floor=0",   // BEN 2026-12-12: 16 -> 40 (READ off the run)
            "locust/right_click base=12 I=11 II=10 III=8 floor=0",
            "mini_golem_seeds/right_click base=400 I=360 II=320 III=280 floor=0",
            "mini_golem_seeds/left_click base=0 I=0 II=0 III=0 floor=0",
            "netherite_spear/left_click base=0 I=0 II=0 III=0 floor=0",
            "netherite_sword/left_click base=0 I=0 II=0 III=0 floor=0",
            "overgrown_totem/right_click base=400 I=360 II=320 III=280 floor=0",   // 2026-12-24 (u8/k-overgrown-totem), READ off this run
            "overgrown_totem/left_click base=0 I=0 II=0 III=0 floor=0",   // 2026-12-24 (u8/k-overgrown-totem), READ off this run
            "revenant_repeater/right_click base=16 I=14 II=13 III=11 floor=0",   // 2026-11-29
            "rotten_scepter/right_click base=24 I=22 II=19 III=17 floor=0",   // 2026-12-24 (u8/j-rotten-scepter), READ off this run
            "rusty_sword/left_click base=0 I=0 II=0 III=0 floor=0",   // 2026-12-23 (u8/h-rusty-sword), READ off this run
            "short_bow/draw base=0 I=0 II=0 III=0 floor=0",   // a draw bow, 2026-12-05
            // RESTATED 2026-12-18 (K1: + skreel_spear): its jab, and the held-Shift Pounce at 120 (READ off the run).
            "skreel_spear/left_click base=0 I=0 II=0 III=0 floor=0",
            "skreel_spear/sneak_charge base=120 I=108 II=96 III=84 floor=0",
            "slingshot/draw base=0 I=0 II=0 III=0 floor=0",   // 2026-12-06 (S1): its release, no interval
            "soul_knife/left_click base=0 I=0 II=0 III=0 floor=0",
            "stone_spear/left_click base=0 I=0 II=0 III=0 floor=0",
            "stone_sword/left_click base=0 I=0 II=0 III=0 floor=0",
            "tattered_bow/draw base=0 I=0 II=0 III=0 floor=0",   // 2026-12-24 (u8/i-tattered-bow), a draw bow, READ off this run
            "whisper_of_the_void/draw base=0 I=0 II=0 III=0 floor=0",   // RESTATED 2026-12-18 (R1): a draw bow, as the plain Bow
            "withered_shortbow/draw base=0 I=0 II=0 III=0 floor=0",   // a draw bow, 2026-12-05
            "wooden_spear/left_click base=0 I=0 II=0 III=0 floor=0",
            "wooden_sword/left_click base=0 I=0 II=0 III=0 floor=0"
    );
}
