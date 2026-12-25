package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.summon.SummonStore;
import io.github.butterflysmp.rpg.core.summon.SummonVanguard;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.summon.SummonEnchantItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * EMPOWER AND THICK SKIN ON SHIPPED CONTENT (the seat's brief of 2026-12-08, PR ench/a): C1, C3's pools, C4's output, E1's
 * READ, E2 and T2 executed on the three shipped summons, E3. Everything is loaded by the production loaders from
 * {@code src/main/resources/content}.
 */
class EmpowerThickSkinContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final List<String> SUMMONER_WEAPONS = List.of("blaze_lantern", "bone_whistle", "mini_golem_seeds");
    private static final UUID HIM = new UUID(7, 1);
    private static final UUID BODY = new UUID(7, 2);

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("EmpowerThickSkinContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { into.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static File dir(String name) {
        return Path.of("src", "main", "resources", "content", name).toFile();
    }

    private record Shipped(WeaponRegistry weapons, EnchantRegistry enchants, SummonRegistry summons) {}

    private static Shipped shipped() {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry weapons = new WeaponLoader(quiet(warnings)).loadAll(dir("weapons"));
        EnchantRegistry enchants = EnchantLoader.withWeapons(quiet(warnings), ELEMENTS::contains, weapons::find, false)
                .loadAll(dir("enchants"));
        SummonRegistry summons = new SummonLoader(quiet(warnings), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(dir("summons"));
        assertTrue(enchants.find("empower").isPresent() && enchants.find("thick_skin").isPresent(),
                "both files loaded: " + warnings);
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): + overgrown_golem: 5 -> 6, ls content/summons/*.yml | wc -l = 6
        assertEquals(6, summons.all().size(), "CONTROL: the six shipped summons loaded (RESTATED 2026-12-22, the Beehive: 4 -> 5, + beehive_hive, ls content/summons/*.yml | wc -l = 5; RESTATED 2026-12-18, R2: 3 -> 4, + voidren_eye_guardian): " + warnings);
        return new Shipped(weapons, enchants, summons);
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    private static List<String> sorted(List<EnchantRoll.Rollable> pool) {
        return pool.stream().map(EnchantRoll.Rollable::enchantId).sorted().toList();
    }

    /** A state with Empower and Thick Skin ACTIVE at these levels (0: absent), in the normal slots 2 and 3. */
    private static EnchantState active(int empower, int thickSkin) {
        List<EnchantSlot> slots = new ArrayList<>(List.of(EnchantSlot.empty(), EnchantSlot.empty()));
        slots.add(empower == 0 ? EnchantSlot.empty()
                : new EnchantSlot(List.of(new EnchantCandidate("empower", empower)), 0));
        slots.add(thickSkin == 0 ? EnchantSlot.empty()
                : new EnchantSlot(List.of(new EnchantCandidate("thick_skin", thickSkin)), 0));
        return new EnchantState(slots);
    }

    // ---------------------------------------------------------------------------------------------- C1, C4

    /**
     * C4: THE LOADER'S AND THE ROLL'S OUTPUT ON THE SHIPPED FILES AND WEAPONS, as one block, printed for the report and
     * asserted whole.
     */
    @Test
    void c4_theLoaderAndTheRollOnShippedContent() {
        Shipped s = shipped();
        var roster = EnchantRollItems.roster(s.enchants().all());
        StringBuilder out = new StringBuilder();
        for (String id : List.of("empower", "thick_skin")) {
            EnchantDefinition d = s.enchants().find(id).orElseThrow();
            out.append(String.format(Locale.ROOT, "ENCHANT %s name=\"%s\" effect=%s class=%s max_level=%d values=%s icon=%s"
                            + " requires=%s element=%s weapon=%s%n", d.id(), d.displayName(), d.effect().name().toLowerCase(Locale.ROOT),
                    d.gearClass() == null ? "universal" : d.gearClass().name().toLowerCase(Locale.ROOT), d.maxLevel(),
                    d.valueByLevel(), d.icon(), d.requires().name().toLowerCase(Locale.ROOT), d.element(), d.weapon()));
        }
        for (String id : SUMMONER_WEAPONS) {
            WeaponDefinition w = s.weapons().find(id).orElseThrow();
            EnchantRoll.Has has = ShippedDurability.has(w);
            out.append(String.format(Locale.ROOT, "ROLL %s class=%s element=%s wielder_hit=%b weapon=%s unique=%s normal=%s%n",
                    id, GearClass.of(w.weaponClass()).name().toLowerCase(Locale.ROOT), w.element(), has.wielderHit(),
                    sorted(EnchantRoll.weaponPoolFor(id, has, GearClass.SUMMONER, roster)),
                    sorted(EnchantRoll.uniquePoolFor(Optional.of(w.element()), has, GearClass.SUMMONER, roster)),
                    sorted(EnchantRoll.normalPoolFor(has, GearClass.SUMMONER, roster))));
        }
        System.out.print("C4 OUTPUT\n" + out);
        // RESTATED 2026-12-22 (Mana Burn on the Blaze Lantern, Y7): + mana_burn in the Lantern's unique pool (class: [mage, summoner]); read off this run's output.
        // RESTATED 2026-12-22 (Blaze Train, update 7): + blaze_train in the same weapon pool (weapon: blaze_lantern, not guaranteed); read off this run's output.
        // RESTATED 2026-12-22 (Fireball, update 7): + fireball in the Blaze Lantern's weapon pool (weapon: blaze_lantern, guaranteed); read off this run's output.
        // RESTATED 2026-12-21 (Arcane Battery, update 7): + arcane_battery in each summoner weapon's normal pool (class: summoner, no requires); read off this run's output.
        // RESTATED 2026-12-21 (Mark, update 7): + mark in each summoner weapon's normal pool (requires: direct_summon, which all three meet); read off this run's output.
        // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting in each summoner weapon's normal pool; read off this run's output.
        assertEquals("""
                ENCHANT empower name="Empower" effect=summon_damage class=summoner max_level=3 values=[5, 10, 15] icon=bone requires=none element=null weapon=null
                ENCHANT thick_skin name="Thick Skin" effect=summon_health class=summoner max_level=3 values=[20, 40, 60] icon=leather requires=none element=null weapon=null
                ROLL blaze_lantern class=summoner element=fire wielder_hit=false weapon=[blaze_train, fireball] unique=[mana_burn] normal=[arcane_battery, empower, looting, mark, thick_skin]
                ROLL bone_whistle class=summoner element=kinetic wielder_hit=false weapon=[] unique=[] normal=[arcane_battery, empower, looting, mark, thick_skin]
                ROLL mini_golem_seeds class=summoner element=kinetic wielder_hit=false weapon=[] unique=[] normal=[arcane_battery, empower, looting, mark, thick_skin]
                """.replace("\r", ""), out.toString().replace("\r", ""));
    }

    /** C3: the two reach NO weapon but the three summoner weapons, in any slot. */
    @Test
    void c3_theTwoRollOnTheThreeSummonerWeaponsAndNowhereElse() {
        Shipped s = shipped();
        var roster = EnchantRollItems.roster(s.enchants().all());
        List<String> carrying = new ArrayList<>();
        for (WeaponDefinition w : s.weapons().all()) {
            GearClass cls = GearClass.of(w.weaponClass());
            EnchantRoll.Has has = ShippedDurability.has(w);
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                List<String> pool = sorted(EnchantRoll.poolForSlot(slot, w.id(), Optional.of(w.element()), has, cls, roster));
                if (pool.contains("empower") || pool.contains("thick_skin")) carrying.add(w.id() + "@" + slot);
            }
        }
        carrying.sort(null);
        // RESTATED 2026-12-18 (R2): + voidren_eye, the fourth summoner weapon, both normal slots (the name keeps "Three").
        // RESTATED 2026-12-19: - voidren_eye, deleted (its two slots leave): the three summoner weapons again.
        // RESTATED 2026-12-22 (the Beehive): + beehive, the fourth summoner weapon, both normal slots (the name keeps "Three").
        assertEquals(List.of("beehive@2", "beehive@3", "blaze_lantern@2", "blaze_lantern@3", "bone_whistle@2", "bone_whistle@3",
                // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): the fifth summoner weapon, both normal slots (the name keeps "Three")
                "mini_golem_seeds@2", "mini_golem_seeds@3", "overgrown_totem@2", "overgrown_totem@3"), carrying);
    }

    // ---------------------------------------------------------------------------------------------- E1

    /** E1: Ben's "the summon variant of Sharpness": the two curves are equal on shipped content. */
    @Test
    void e1_empowersCurveIsSharpnessesOnShippedContent() {
        Shipped s = shipped();
        assertEquals(s.enchants().find("sharpness").orElseThrow().valueByLevel(),
                s.enchants().find("empower").orElseThrow().valueByLevel());
        assertEquals(List.of(5, 10, 15), s.enchants().find("empower").orElseThrow().valueByLevel(), "the curve itself");
    }

    /**
     * E1's READ, EXECUTED: the DAMAGE mechanism does NOT take class summoner as a file alone. Its gate (MAIN_HAND_ONLY)
     * refuses it by name, so Empower names a new mechanism, {@code summon_damage}. The new gate refuses every other class.
     */
    @Test
    void e1_theDamageMechanismRefusesClassSummoner_andTheNewGateRefusesEveryOtherClass() {
        IllegalArgumentException damage = assertThrows(IllegalArgumentException.class, () -> new EnchantDefinition(
                "x", "X", 3, EnchantEffect.DAMAGE, GearClass.SUMMONER, List.of(5, 10, 15)));
        assertTrue(damage.getMessage().contains("must name a fighting class or universal"), damage.getMessage());
        for (EnchantEffect e : List.of(EnchantEffect.SUMMON_DAMAGE, EnchantEffect.SUMMON_HEALTH)) {
            new EnchantDefinition("x", "X", 3, e, GearClass.SUMMONER, List.of(5, 10, 15));   // admitted
            for (GearClass other : new GearClass[] {null, GearClass.MELEE, GearClass.RANGER, GearClass.MAGE,
                    GearClass.SHIELD, GearClass.ARMOR, GearClass.ACCESSORY}) {
                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                        () -> new EnchantDefinition("x", "X", 3, e, other, List.of(5, 10, 15)), e + " on " + other);
                assertTrue(ex.getMessage().contains("must be class: summoner"), ex.getMessage());
            }
        }
    }

    // ---------------------------------------------------------------------------------------------- E2, T2

    /** E2, EXECUTED on shipped content at score 100: every reader's stored figure. */
    @Test
    void e2_theSummonsDamageAtTheCast_onTheThreeShippedSummons() {
        Shipped s = shipped();
        SummonDefinition wolf = s.summons().find("bone_whistle_wolf").orElseThrow();
        SummonDefinition blaze = s.summons().find("blaze_lantern_blaze").orElseThrow();
        SummonDefinition golem = s.summons().find("mini_golem").orElseThrow();
        List<String> wolfDamage = new ArrayList<>();
        List<String> blazeDamage = new ArrayList<>();
        List<String> golemDamage = new ArrayList<>();
        List<String> golemBolt = new ArrayList<>();
        for (int level = 0; level <= 3; level++) {
            SummonEnchants.AtCast at = SummonEnchantItems.atCast(active(level, 0), s.enchants());
            wolfDamage.add(f(SummonStore.Summon.cast(HIM, "bone_whistle", BODY, wolf, 100, "kinetic", at).damage()));
            blazeDamage.add(f(SummonStore.Summon.cast(HIM, "blaze_lantern", BODY, blaze, 100, "fire", at).damage()));
            SummonStore.Summon g = SummonStore.Summon.cast(HIM, "mini_golem_seeds", BODY, golem, 100, "kinetic", at);
            golemDamage.add(f(g.damage()));
            golemBolt.add(f(SummonVanguard.boltAmount((SummonDefinition.Vanguard) golem.kind(), g)));
        }
        assertEquals(List.of("23.000", "24.150", "25.300", "26.450"), wolfDamage, "the wolf: its hit and its bite");
        assertEquals(List.of("30.000", "31.500", "33.000", "34.500"), blazeDamage, "the blaze: each bolt");
        assertEquals(List.of("50.000", "52.500", "55.000", "57.500"), golemDamage, "the golem: its melee");
        assertEquals(List.of("25.000", "26.250", "27.500", "28.750"), golemBolt, "the golem's bolt reads the stored figure");
    }

    /** T2, EXECUTED on shipped content at score 100: the max health each is born with. */
    @Test
    void t2_theSummonsHealthAtTheCast_onTheThreeShippedSummons() {
        Shipped s = shipped();
        List<String> wolf = new ArrayList<>();
        List<String> blaze = new ArrayList<>();
        List<String> golem = new ArrayList<>();
        for (int level = 0; level <= 3; level++) {
            SummonEnchants.AtCast at = SummonEnchantItems.atCast(active(0, level), s.enchants());
            wolf.add(f(SummonStore.Summon.cast(HIM, "w", BODY, s.summons().find("bone_whistle_wolf").orElseThrow(), 100, "k", at).health()));
            blaze.add(f(SummonStore.Summon.cast(HIM, "w", BODY, s.summons().find("blaze_lantern_blaze").orElseThrow(), 100, "k", at).health()));
            golem.add(f(SummonStore.Summon.cast(HIM, "w", BODY, s.summons().find("mini_golem").orElseThrow(), 100, "k", at).health()));
        }
        assertEquals(List.of("160.000", "192.000", "224.000", "256.000"), wolf);
        assertEquals(List.of("160.000", "192.000", "224.000", "256.000"), blaze);
        assertEquals(List.of("320.000", "384.000", "448.000", "512.000"), golem);
    }

    /** C2: only an ACTIVE enchant counts; a locked candidate (level 0) and an inactive one grant nothing. */
    @Test
    void c2_aLockedOrInactiveCandidateGrantsNothingAtTheCast() {
        Shipped s = shipped();
        EnchantState locked = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                new EnchantSlot(List.of(new EnchantCandidate("empower", 0)), EnchantSlot.NONE),
                new EnchantSlot(List.of(new EnchantCandidate("thick_skin", 3)), EnchantSlot.NONE)));
        assertEquals(SummonEnchants.AtCast.NONE, SummonEnchantItems.atCast(locked, s.enchants()));
        assertEquals(new SummonEnchants.AtCast(15, 60), SummonEnchantItems.atCast(active(3, 3), s.enchants()),
                "control: the same two, active at III, read 15 and 60");
    }

    // ---------------------------------------------------------------------------------------------- E3

    /** E3: the wielder still has no enchant hit on any of the three, and Kinetic Tremors stays barred (ruling K). */
    @Test
    void e3_noWielderHit_andKineticTremorsStaysBarred() {
        Shipped s = shipped();
        var roster = EnchantRollItems.roster(s.enchants().all());
        for (String id : SUMMONER_WEAPONS) {
            WeaponDefinition w = s.weapons().find(id).orElseThrow();
            assertFalse(w.hasWielderHit(), id);
            assertFalse(sorted(EnchantRoll.uniquePoolFor(Optional.of(w.element()), ShippedDurability.has(w), GearClass.SUMMONER,
                    roster)).contains("kinetic_tremors"), id);
        }
        // The control: a kinetic summoner weapon WITH a wielder's hit would be offered it, so the absence is the gate.
        assertTrue(sorted(EnchantRoll.uniquePoolFor(Optional.of("kinetic"), EnchantRoll.Has.EVERY, GearClass.SUMMONER, roster))
                .contains("kinetic_tremors"));
    }

    // ---------------------------------------------------------------------------------------------- the tooltip words

    /** C1's words (SEAT PLACEHOLDER 2026-12-08): the percent enchant's form, and "inert" on any other class. */
    @Test
    void c1_theTooltipLines() {
        Shipped s = shipped();
        EnchantDefinition empower = s.enchants().find("empower").orElseThrow();
        EnchantDefinition thick = s.enchants().find("thick_skin").orElseThrow();
        assertEquals("+5% Summon Damage", EnchantEffectLine.bare(empower, 1, GearClass.SUMMONER));
        assertEquals("+15% Summon Damage", EnchantEffectLine.bare(empower, 3, GearClass.SUMMONER));
        assertEquals("+60% Summon Health", EnchantEffectLine.bare(thick, 3, GearClass.SUMMONER));
        assertTrue(EnchantEffectLine.bare(empower, 3, GearClass.MELEE).startsWith("inert: "));
    }
}
