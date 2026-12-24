package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonRegistry;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.summon.RideableWeapons;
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
import java.util.function.Predicate;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SOUL BOND ON SHIPPED CONTENT (the seat's brief of 2026-12-08, PR ench/b): S1's file, S2's ride requirement read off the
 * summon content, C3's pools, C4's output. Everything is loaded by the production loaders from
 * {@code src/main/resources/content}, and the ride quantity is built as {@code RpgPlugin} binds it.
 */
class SoulBondContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final List<String> SUMMONER_WEAPONS = List.of("blaze_lantern", "bone_whistle", "mini_golem_seeds");

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("SoulBondContentTest-" + System.nanoTime());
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

    private record Shipped(WeaponRegistry weapons, EnchantRegistry enchants, SummonRegistry summons, Predicate<String> rides) {}

    private static Shipped shipped() {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry weapons = new WeaponLoader(quiet(warnings)).loadAll(dir("weapons"));
        EnchantRegistry enchants = EnchantLoader.withWeapons(quiet(warnings), ELEMENTS::contains, weapons::find, false)
                .loadAll(dir("enchants"));
        SummonRegistry summons = new SummonLoader(quiet(warnings), Set.of("wolf", "blaze", "iron_golem", "guardian", "pig", "bee")::contains)
                .loadAll(dir("summons"));
        assertTrue(enchants.find("soul_bond").isPresent(), "the file loaded: " + warnings);
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): + overgrown_golem: 5 -> 6, ls content/summons/*.yml | wc -l = 6
        assertEquals(6, summons.all().size(), "CONTROL: the six shipped summons loaded (RESTATED 2026-12-22, the Beehive: 4 -> 5, + beehive_hive, ls content/summons/*.yml | wc -l = 5; RESTATED 2026-12-18, R2: 3 -> 4, + voidren_eye_guardian): " + warnings);
        Predicate<String> rides = id -> weapons.find(id).map(w -> RideableWeapons.rides(w, summons::find)).orElse(false);
        return new Shipped(weapons, enchants, summons, rides);
    }

    private static List<String> sorted(List<EnchantRoll.Rollable> pool) {
        return pool.stream().map(EnchantRoll.Rollable::enchantId).sorted().toList();
    }

    // ---------------------------------------------------------------------------------------------- S1, C4

    /** C4 for Soul Bond: the loader's and the roll's output on the shipped files and the three weapons, printed and asserted. */
    @Test
    void c4_theLoaderAndTheRollOnShippedContent() {
        Shipped s = shipped();
        var roster = EnchantRollItems.roster(s.enchants().all());
        StringBuilder out = new StringBuilder();
        EnchantDefinition d = s.enchants().find("soul_bond").orElseThrow();
        out.append(String.format(Locale.ROOT, "ENCHANT %s name=\"%s\" effect=%s class=%s max_level=%d values=%s icon=%s"
                        + " requires=%s element=%s weapon=%s%n", d.id(), d.displayName(), d.effect().name().toLowerCase(Locale.ROOT),
                d.gearClass().name().toLowerCase(Locale.ROOT), d.maxLevel(), d.valueByLevel(), d.icon(),
                d.requires().name().toLowerCase(Locale.ROOT), d.element(), d.weapon()));
        for (String id : SUMMONER_WEAPONS) {
            WeaponDefinition w = s.weapons().find(id).orElseThrow();
            EnchantRoll.Has has = ShippedDurability.has(w, s.rides());
            out.append(String.format(Locale.ROOT, "ROLL %s ride=%b weapon=%s unique=%s normal=%s%n", id, has.ride(),
                    sorted(EnchantRoll.weaponPoolFor(id, has, GearClass.SUMMONER, roster)),
                    sorted(EnchantRoll.uniquePoolFor(Optional.of(w.element()), has, GearClass.SUMMONER, roster)),
                    sorted(EnchantRoll.normalPoolFor(has, GearClass.SUMMONER, roster))));
        }
        System.out.print("C4 OUTPUT (soul bond)\n" + out);
        // RESTATED 2026-12-22 (Mana Burn on the Blaze Lantern, Y7): + mana_burn in the Lantern's unique pool (class: [mage, summoner]); read off this run's output.
        // RESTATED 2026-12-22 (Blaze Train, update 7): + blaze_train in the same weapon pool (weapon: blaze_lantern, not guaranteed); read off this run's output.
        // RESTATED 2026-12-22 (Fireball, update 7): + fireball in the Blaze Lantern's weapon pool (weapon: blaze_lantern, guaranteed); read off this run's output.
        // RESTATED 2026-12-21 (Arcane Battery, update 7): + arcane_battery in each row's normal pool (class: summoner, no requires); read off this run's output.
        // RESTATED 2026-12-21 (Mark, update 7): + mark in each row's normal pool (requires: direct_summon, which all three meet); read off this run's output.
        // RESTATED 2026-12-20 (Looting and Critical, update 6): + looting in each row's normal pool; read off this run's output.
        // RESTATED 2026-12-17 (the seat's brief "J": the blaze gained a ride): the Blaze Lantern's row was
        // "ROLL blaze_lantern ride=false weapon=[] unique=[] normal=[empower, thick_skin]"; read off this run's output.
        assertEquals("""
                ENCHANT soul_bond name="Soul Bond" effect=soul_bond class=summoner max_level=3 values=[10, 20, 30] icon=saddle requires=ride element=null weapon=null
                ROLL blaze_lantern ride=true weapon=[blaze_train, fireball] unique=[mana_burn] normal=[arcane_battery, empower, looting, mark, soul_bond, thick_skin]
                ROLL bone_whistle ride=true weapon=[] unique=[] normal=[arcane_battery, empower, looting, mark, soul_bond, thick_skin]
                ROLL mini_golem_seeds ride=false weapon=[] unique=[] normal=[arcane_battery, empower, looting, mark, thick_skin]
                """.replace("\r", ""), out.toString().replace("\r", ""));
    }

    // ---------------------------------------------------------------------------------------------- S2, C3

    /**
     * S2 on shipped content: of every shipped weapon, the Bone Whistle and the Blaze Lantern cast a summon that can be ridden.
     * RESTATED 2026-12-17 (the seat's brief "J": the blaze gained a ride): was the Bone Whistle alone, [bone_whistle]. The
     * name is kept, so the history reads; the Mini Golem Seeds are the control that still does not ride.
     */
    @Test
    void s2_theBoneWhistleAloneRides() {
        Shipped s = shipped();
        List<String> riding = s.weapons().all().stream().map(WeaponDefinition::id).filter(s.rides()).sorted().toList();
        assertEquals(List.of("blaze_lantern", "bone_whistle"), riding);
        assertTrue(s.summons().find("bone_whistle_wolf").orElseThrow().ride().isPresent(), "control: the wolf has its ride block");
        assertTrue(s.summons().find("blaze_lantern_blaze").orElseThrow().ride().isPresent(), "the blaze has its ride block");
        assertFalse(s.summons().find("mini_golem").orElseThrow().ride().isPresent(), "control: the golem has none");
    }

    /**
     * C3: Soul Bond reaches no slot of any weapon but the Bone Whistle's and the Blaze Lantern's slots 2 and 3. RESTATED
     * 2026-12-17 (the seat's brief "J"): was [bone_whistle@2, bone_whistle@3].
     */
    @Test
    void c3_soulBondRollsOnTheBoneWhistleAndNowhereElse() {
        Shipped s = shipped();
        var roster = EnchantRollItems.roster(s.enchants().all());
        List<String> carrying = new ArrayList<>();
        for (WeaponDefinition w : s.weapons().all()) {
            EnchantRoll.Has has = ShippedDurability.has(w, s.rides());
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                if (sorted(EnchantRoll.poolForSlot(slot, w.id(), Optional.of(w.element()), has, GearClass.of(w.weaponClass()),
                        roster)).contains("soul_bond")) carrying.add(w.id() + "@" + slot);
            }
        }
        carrying.sort(null);
        assertEquals(List.of("blaze_lantern@2", "blaze_lantern@3", "bone_whistle@2", "bone_whistle@3"), carrying);
    }

    /** S2, the closed failure: the roll's one-argument has answers "no" for ride, so an unbound roll never offers Soul Bond. */
    @Test
    void s2_unboundTheWhistleIsNotOfferedIt() {
        Shipped s = shipped();
        var roster = EnchantRollItems.roster(s.enchants().all());
        WeaponDefinition whistle = s.weapons().find("bone_whistle").orElseThrow();
        assertFalse(ShippedDurability.has(whistle).ride());
        assertFalse(sorted(EnchantRoll.normalPoolFor(ShippedDurability.has(whistle), GearClass.SUMMONER, roster)).contains("soul_bond"));
        assertFalse(new RideableWeapons.Late().rides("bone_whistle"), "an unbound Late: no weapon rides");
        RideableWeapons.Late bound = new RideableWeapons.Late();
        bound.bind(s.rides());
        assertTrue(bound.rides("bone_whistle"), "bound over shipped content, as RpgPlugin binds it");
        // RESTATED 2026-12-17 (the seat's brief "J": the blaze gained a ride): this read assertFalse(bound.rides("blaze_lantern")).
        // The lantern rides now; the bound control that does not is the Mini Golem Seeds.
        assertTrue(bound.rides("blaze_lantern"));
        assertFalse(bound.rides("mini_golem_seeds"));
    }

    // ---------------------------------------------------------------------------------------------- S1's gate and words

    @Test
    void s1_soulBondIsSummonerOnly() {
        new EnchantDefinition("x", "X", 3, EnchantEffect.SOUL_BOND, GearClass.SUMMONER, List.of(10, 20, 30));   // admitted
        for (GearClass other : new GearClass[] {null, GearClass.MELEE, GearClass.RANGER, GearClass.MAGE, GearClass.SHIELD,
                GearClass.ARMOR, GearClass.ACCESSORY}) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> new EnchantDefinition("x", "X", 3, EnchantEffect.SOUL_BOND, other, List.of(10, 20, 30)), "" + other);
            assertTrue(ex.getMessage().contains("must be class: summoner"), ex.getMessage());
        }
    }

    /** S1's words (SEAT PLACEHOLDER 2026-12-08). */
    @Test
    void s1_theTooltipLine() {
        EnchantDefinition bond = shipped().enchants().find("soul_bond").orElseThrow();
        assertEquals("-10% Summon Damage Taken; it takes your hits while ridden", EnchantEffectLine.bare(bond, 1, GearClass.SUMMONER));
        assertEquals("-30% Summon Damage Taken; it takes your hits while ridden", EnchantEffectLine.bare(bond, 3, GearClass.SUMMONER));
        assertTrue(EnchantEffectLine.bare(bond, 3, GearClass.MAGE).startsWith("inert: "));
    }

    // ---------------------------------------------------------------------------------------------- C2

    /** C2: the bond is read at the cast off the active candidate, as Empower is; a locked or inactive one grants none. */
    @Test
    void c2_theBondIsReadAtTheCastFromTheActiveCandidate() {
        Shipped s = shipped();
        List<String> got = new ArrayList<>();
        for (int level = 1; level <= 3; level++) {
            EnchantState state = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                    new EnchantSlot(List.of(new EnchantCandidate("soul_bond", level)), 0), EnchantSlot.empty()));
            got.add(String.valueOf(SummonEnchantItems.atCast(state, s.enchants()).bond()));
        }
        assertEquals(List.of("10.0", "20.0", "30.0"), got);
        EnchantState inactive = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                new EnchantSlot(List.of(new EnchantCandidate("soul_bond", 3)), EnchantSlot.NONE), EnchantSlot.empty()));
        assertEquals(SummonEnchants.AtCast.NONE, SummonEnchantItems.atCast(inactive, s.enchants()));
    }
}
