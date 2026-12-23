package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.summon.SummonDefinition;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonHive;
import io.github.butterflysmp.rpg.core.summon.SummonRemoval;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.summon.SummonEnchantItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TERRITORIAL ON SHIPPED CONTENT (u7/bg-territorial, the seat's brief of 2026-12-22, T1 to T4), in SwarmContentTest's form:
 * the file as the SERVER'S loader reads it, its roll on the Beehive alone and not guaranteed, beside Swarm in the one
 * Unique column, the cast's read of it and what a hive's end releases, its line, and the loader's by-name refusals, each
 * CAUSED by authored content. Ben: "The other unique enchant is Territorial - When the hive is destroyed, release a swarm
 * of 4/5/6 bees", and "Whenever the hive ends".
 */
class TerritorialContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("TerritorialContentTest-" + System.nanoTime());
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

    private static WeaponRegistry resolvedWeapons() {
        var summons = new SummonLoader(quiet(new ArrayList<>()), key -> true).loadAll(dir("summons"));
        return WeaponLoader.resolving(quiet(new ArrayList<>()), summons::find).loadAll(dir("weapons"));
    }

    private static EnchantRegistry load(Function<String, Optional<WeaponDefinition>> weapons, File enchants,
                                        List<String> warnings) {
        return EnchantLoader.withWeapons(quiet(warnings), ELEMENTS::contains, weapons, false).loadAll(enchants);
    }

    /** territorial.yml alone, its weapon line replaced, in a fresh folder. */
    private static File withWeaponLine(String weaponLine) throws IOException {
        String text = Files.readString(dir("enchants").toPath().resolve("territorial.yml"), StandardCharsets.UTF_8);
        String edited = text.replaceFirst("(?m)^weapon: beehive .*$", weaponLine);
        assertTrue(!edited.equals(text), "CONTROL: the weapon line changed");
        Path d = Files.createTempDirectory("territorial-enchant");
        Files.writeString(d.resolve("territorial.yml"), edited, StandardCharsets.UTF_8);
        return d.toFile();
    }

    @Test
    void t1_theFileLoadsAsWritten_onTheServersLoader() {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition d = load(resolvedWeapons()::find, dir("enchants"), warnings).find("territorial")
                .orElseThrow(() -> new AssertionError(warnings));
        assertEquals("Territorial", d.displayName());
        assertEquals(EnchantEffect.SUMMON_TERRITORIAL, d.effect());
        assertEquals(GearClass.SUMMONER, d.gearClass());
        assertEquals(3, d.maxLevel());
        assertEquals(List.of(4, 5, 6), d.valueByLevel());
        assertEquals(List.of("beehive"), d.weapons());
        assertFalse(d.guaranteed(), "Swarm is the guaranteed one");
        assertEquals(null, d.element(), "a weapon enchant: no element");
        assertEquals(List.of(), warnings.stream().filter(w -> w.contains("territorial")).toList(), "loads clean");
    }

    /** T1: it rolls in the Beehive's weapon column and on no other weapon, beside Swarm. */
    @Test
    void t1_itRollsOnTheBeehivesWeaponColumnAlone_besideSwarm() {
        WeaponRegistry weapons = resolvedWeapons();
        var roster = io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.roster(
                load(weapons::find, dir("enchants"), new ArrayList<>()).all());
        int checked = 0;
        for (WeaponDefinition w : weapons.all()) {
            GearClass cls = GearClass.of(w.weaponClass());
            List<String> pool = EnchantRoll.weaponPoolFor(w.id(), EnchantRoll.Has.NOTHING, cls, roster).stream()
                    .map(r -> r.enchantId()).sorted().toList();
            assertEquals(w.id().equals("beehive"), pool.contains("territorial"), w.id());
            if (w.id().equals("beehive")) assertEquals(List.of("swarm", "territorial"), pool);
            checked++;
        }
        assertTrue(checked > 40, "CONTROL: the walk met every weapon, " + checked);
    }

    private static EnchantState unique(List<EnchantCandidate> offered, int active) {
        return new EnchantState(List.of(EnchantSlot.empty(), new EnchantSlot(offered, active)));
    }

    /**
     * T1, T2: read once at the cast, off the ACTIVE candidate only: 4 / 5 / 6 bees released on a time-out or a
     * destruction, none on any other end; offered but not active, none; with Swarm active in the same column, Swarm's
     * seconds and no Territorial (one active Unique).
     */
    @Test
    void t2_theCastReadsTheActiveBees_andOnlyATimeOutOrDestructionReleasesThem() {
        EnchantRegistry enchants = load(resolvedWeapons()::find, dir("enchants"), new ArrayList<>());
        int[] want = {0, 4, 5, 6};
        for (int level = 1; level <= 3; level++) {
            SummonEnchants.AtCast at = SummonEnchantItems.atCast(
                    unique(List.of(new EnchantCandidate("territorial", level)), 0), enchants);
            assertEquals(want[level], at.territorial(), 0.0, "level " + level);
            for (SummonRemoval cause : SummonRemoval.values()) {
                boolean releases = cause == SummonRemoval.EXPIRED || cause == SummonRemoval.DEATH;
                assertEquals(releases ? want[level] : 0, SummonHive.releases(cause, at), cause + " level " + level);
            }
            assertEquals(0.0, at.swarm(), "Territorial adds no seconds");
        }
        List<EnchantCandidate> both = List.of(new EnchantCandidate("swarm", 3), new EnchantCandidate("territorial", 3));
        SummonEnchants.AtCast swarmActive = SummonEnchantItems.atCast(unique(both, 0), enchants);
        assertEquals(18.0, swarmActive.swarm());
        assertEquals(0.0, swarmActive.territorial(), "one active Unique: Swarm's, not Territorial's");
        SummonEnchants.AtCast territorialActive = SummonEnchantItems.atCast(unique(both, 1), enchants);
        assertEquals(0.0, territorialActive.swarm());
        assertEquals(6.0, territorialActive.territorial());
        SummonEnchants.AtCast locked = SummonEnchantItems.atCast(unique(both, EnchantSlot.NONE), enchants);
        assertEquals(SummonEnchants.AtCast.NONE, locked, "offered, not active: none");
    }

    /** T4: the line, SEAT PLACEHOLDER wording, the same at every score (a count); inert on any other class. */
    @Test
    void t4_theEnchantLine() {
        EnchantDefinition d = load(resolvedWeapons()::find, dir("enchants"), new ArrayList<>()).find("territorial").orElseThrow();
        assertEquals("Releases 4 bees when the hive ends", EnchantEffectLine.bare(d, 1, GearClass.SUMMONER, id -> Optional.empty(), RangerType.BOW, 100));
        assertEquals("Releases 5 bees when the hive ends", EnchantEffectLine.bare(d, 2, GearClass.SUMMONER, id -> Optional.empty(), RangerType.BOW, 100));
        assertEquals("Releases 6 bees when the hive ends", EnchantEffectLine.bare(d, 3, GearClass.SUMMONER, id -> Optional.empty(), RangerType.BOW, 350));
        assertTrue(EnchantEffectLine.bare(d, 2, GearClass.MAGE, id -> Optional.empty(), RangerType.BOW, 100)
                .startsWith("inert: "), "on another class it is inert");
    }

    @Test
    void t1_twoWeapons_areRefusedByName() throws IOException {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(resolvedWeapons()::find, withWeaponLine("weapon: [beehive, bone_whistle]"), warnings);
        assertEquals(0, r.size(), warnings.toString());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("has effect: summon_territorial and names 2 weapons")), warnings.toString());
    }

    @Test
    void t1_aSummonThatIsNoHive_isRefusedByName() throws IOException {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(resolvedWeapons()::find, withWeaponLine("weapon: bone_whistle"), warnings);
        assertEquals(0, r.size(), warnings.toString());
        assertTrue(warnings.stream().anyMatch(w -> w.contains(
                "weapon 'bone_whistle''s summon 'bone_whistle_wolf' is no hive that makes bees")), warnings.toString());
    }

    @Test
    void t1_aWeaponThatCastsNoSummon_isRefusedByName() {
        WeaponDefinition hive = resolvedWeapons().find("beehive").orElseThrow();
        WeaponDefinition bare = new WeaponDefinition(hive.id(), hive.displayName(), hive.element(),
                hive.rarity(), hive.weaponClass(), hive.material(), hive.attackDamage(), hive.attackSpeed(),
                hive.sweep(), hive.quiverSize(), hive.reloadTicks(),
                hive.triggers().stream().filter(t -> !(t.ability().cast()
                        instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Summon)).toList(),
                hive.flavor(), hive.craftResult(), hive.unscored(), hive.ammo(), hive.critChance(),
                hive.soulHarvesting(), hive.ranger(), hive.devItem(), hive.model(), hive.riding(),
                Optional.empty());
        assertEquals(Optional.empty(), bare.summonId(), "CONTROL: the fixture casts no summon");
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(id -> id.equals("beehive") ? Optional.of(bare) : Optional.empty(), dir("enchants"), warnings);
        assertTrue(r.find("territorial").isEmpty(), warnings.toString());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("summon_territorial: weapon 'beehive' casts no summon")),
                warnings.toString());
    }

    /** No shipped hive makes no bees, so the fixture is the Beehive with its hive's bees: block taken away. */
    @Test
    void t1_aHiveThatMakesNoBees_isRefusedByName() {
        WeaponDefinition beehive = resolvedWeapons().find("beehive").orElseThrow();
        SummonDefinition s = beehive.summon().orElseThrow();
        SummonDefinition.Hive h = s.hive();
        SummonDefinition beeless = new SummonDefinition(s.id(), s.entity(), s.name(), s.health(), s.damage(), s.scale(),
                new SummonDefinition.Hive(h.lifeTicks(), h.lureRadius(), h.lurePeriodTicks(), h.groundDrop(), h.lookBlock()),
                s.silent());
        WeaponDefinition fixture = beehive.withSummon(beeless);
        assertEquals(Optional.empty(), fixture.summon().orElseThrow().hive().bees(), "CONTROL: the fixture's hive makes no bees");
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(id -> id.equals("beehive") ? Optional.of(fixture) : Optional.empty(), dir("enchants"), warnings);
        assertTrue(r.find("territorial").isEmpty(), warnings.toString());
        assertTrue(r.find("swarm").isPresent(), "CONTROL: a hive with no bees still has a life to lengthen");
        assertTrue(warnings.stream().anyMatch(w -> w.contains(
                "weapon 'beehive''s summon 'beehive_hive' is no hive that makes bees")), warnings.toString());
    }
}
