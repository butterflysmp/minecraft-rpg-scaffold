package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.summon.SummonEnchants;
import io.github.butterflysmp.rpg.core.summon.SummonHive;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.SummonLoreLines;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SWARM ON SHIPPED CONTENT (u7/bf-swarm, the seat's brief of 2026-12-22, S1 and S2), in BlazeTrainContentTest's form: the
 * file as the SERVER'S loader reads it, its roll on the Beehive alone and guaranteed, the cast's read of it, the hive's
 * life and the tooltip, its line, and the loader's by-name refusals, each CAUSED by authored content. Ben: "It's
 * guaranteed unique enchantment is Swarm - Adds 6/12/18 seconds to the bee hive."
 */
class SwarmContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("SwarmContentTest-" + System.nanoTime());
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

    private static File withWeaponLine(String weaponLine) throws IOException {
        String text = Files.readString(dir("enchants").toPath().resolve("swarm.yml"), StandardCharsets.UTF_8);
        String edited = text.replaceFirst("(?m)^weapon: beehive .*$", weaponLine);
        assertTrue(!edited.equals(text), "CONTROL: the weapon line changed");
        Path d = Files.createTempDirectory("swarm-enchant");
        Files.writeString(d.resolve("swarm.yml"), edited, StandardCharsets.UTF_8);
        return d.toFile();
    }

    @Test
    void s1_theFileLoadsAsWritten_onTheServersLoader() {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition d = load(resolvedWeapons()::find, dir("enchants"), warnings).find("swarm")
                .orElseThrow(() -> new AssertionError(warnings));
        assertEquals("Swarm", d.displayName());
        assertEquals(EnchantEffect.SUMMON_SWARM, d.effect());
        assertEquals(GearClass.SUMMONER, d.gearClass());
        assertEquals(3, d.maxLevel());
        assertEquals(List.of(6, 12, 18), d.valueByLevel());
        assertEquals(List.of("beehive"), d.weapons());
        assertTrue(d.guaranteed(), "BEN: \"It's guaranteed unique enchantment is Swarm\"");
        assertEquals(null, d.element(), "a weapon enchant: no element");
        assertEquals(List.of(), warnings.stream().filter(w -> w.contains("swarm")).toList(), "loads clean");
    }

    @Test
    void s1_itRollsOnTheBeehivesWeaponColumnAlone() {
        WeaponRegistry weapons = resolvedWeapons();
        var roster = io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.roster(
                load(weapons::find, dir("enchants"), new ArrayList<>()).all());
        int checked = 0;
        for (WeaponDefinition w : weapons.all()) {
            GearClass cls = GearClass.of(w.weaponClass());
            boolean has = EnchantRoll.weaponPoolFor(w.id(), EnchantRoll.Has.NOTHING, cls, roster).stream()
                    .anyMatch(r -> r.enchantId().equals("swarm"));
            assertEquals(w.id().equals("beehive"), has, w.id());
            checked++;
        }
        assertTrue(checked > 40, "CONTROL: the walk met every weapon, " + checked);
    }

    private static EnchantState unique(String id, int level, int active) {
        return new EnchantState(List.of(EnchantSlot.empty(),
                new EnchantSlot(List.of(new EnchantCandidate(id, level)), active)));
    }

    /**
     * S1: read once at the cast, off the ACTIVE candidate only, at its level: 6 / 12 / 18 seconds, so the hive stands
     * 720 / 840 / 960 ticks and makes 6 / 7 / 8 bees; offered but not active, none.
     */
    @Test
    void s1_theCastReadsTheActiveSeconds_andTheHiveStandsLonger() {
        EnchantRegistry enchants = load(resolvedWeapons()::find, dir("enchants"), new ArrayList<>());
        var hive = resolvedWeapons().find("beehive").orElseThrow().summon().orElseThrow();
        int[] life = {600, 720, 840, 960};
        int[] bees = {5, 6, 7, 8};
        for (int level = 1; level <= 3; level++) {
            SummonEnchants.AtCast at = SummonEnchantItems.atCast(unique("swarm", level, 0), enchants);
            assertEquals(6.0 * level, at.swarm(), 0.0, "level " + level);
            assertEquals(life[level], SummonHive.lifeTicks(hive.hive(), at), "level " + level);
            assertEquals(bees[level], SummonHive.beesInAll(hive.hive().bees().orElseThrow().everyTicks(),
                    SummonHive.lifeTicks(hive.hive(), at)), "level " + level);
            List<String> rows = SummonLoreLines.stats(hive, 100, at).stream().map(r -> r.label() + r.value()).toList();
            assertEquals("Hive Duration: " + (life[level] / 20) + "s", rows.get(1));
        }
        SummonEnchants.AtCast locked = SummonEnchantItems.atCast(unique("swarm", 3, EnchantSlot.NONE), enchants);
        assertEquals(SummonEnchants.AtCast.NONE, locked, "offered, not active: none");
        assertEquals(life[0], SummonHive.lifeTicks(hive.hive(), locked));
    }

    /** S2: the line, SEAT PLACEHOLDER wording, the same at every score (a time); inert on any other class. */
    @Test
    void s2_theEnchantLine() {
        EnchantDefinition d = load(resolvedWeapons()::find, dir("enchants"), new ArrayList<>()).find("swarm").orElseThrow();
        assertEquals("+6s Hive Duration", EnchantEffectLine.bare(d, 1, GearClass.SUMMONER, id -> Optional.empty(), RangerType.BOW, 100));
        assertEquals("+12s Hive Duration", EnchantEffectLine.bare(d, 2, GearClass.SUMMONER, id -> Optional.empty(), RangerType.BOW, 100));
        assertEquals("+18s Hive Duration", EnchantEffectLine.bare(d, 3, GearClass.SUMMONER, id -> Optional.empty(), RangerType.BOW, 350));
        assertTrue(EnchantEffectLine.bare(d, 2, GearClass.MAGE, id -> Optional.empty(), RangerType.BOW, 100)
                .startsWith("inert: "), "on another class it is inert");
    }

    @Test
    void s1_twoWeapons_areRefusedByName() throws IOException {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(resolvedWeapons()::find, withWeaponLine("weapon: [beehive, bone_whistle]"), warnings);
        assertEquals(0, r.size(), warnings.toString());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("has effect: summon_swarm and names 2 weapons")), warnings.toString());
    }

    @Test
    void s1_aSummonThatIsNoHive_isRefusedByName() throws IOException {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(resolvedWeapons()::find, withWeaponLine("weapon: bone_whistle"), warnings);
        assertEquals(0, r.size(), warnings.toString());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("weapon 'bone_whistle''s summon 'bone_whistle_wolf' is no hive")),
                warnings.toString());
    }

    @Test
    void s1_aWeaponThatCastsNoSummon_isRefusedByName() throws IOException {
        // No shipped summoner weapon casts no summon, so the fixture strips the Beehive's summon cast (BlazeTrainContentTest's form).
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
        EnchantRegistry r = load(id -> id.equals("beehive") ? Optional.of(bare) : Optional.empty(),
                dir("enchants"), warnings);
        assertTrue(r.find("swarm").isEmpty(), warnings.toString());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("summon_swarm: weapon 'beehive' casts no summon")),
                warnings.toString());
    }
}
