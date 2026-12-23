package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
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
 * THE BLAZE TRAIN ENCHANT ON SHIPPED CONTENT (the seat's brief of 2026-12-22, X1, X11, X12), in FireballEnchantContentTest's form: the file as the SERVER'S loader
 * reads it (weapons resolved against the summons, as {@code RpgPlugin} builds it), its roll on the Blaze Lantern alone,
 * and the loader's by-name refusals of a Blaze Train naming a weapon with no ridden dash, each CAUSED by authored content
 * and read by its warning's text.
 */
class BlazeTrainContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("BlazeTrainContentTest-" + System.nanoTime());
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

    /** The server's weapons: resolved against the shipped summons (RpgPlugin's WeaponLoader.resolving). */
    private static WeaponRegistry resolvedWeapons() {
        var summons = new SummonLoader(quiet(new ArrayList<>()), key -> true).loadAll(dir("summons"));
        return WeaponLoader.resolving(quiet(new ArrayList<>()), summons::find).loadAll(dir("weapons"));
    }

    private static EnchantRegistry load(Function<String, Optional<WeaponDefinition>> weapons, File enchants,
                                        List<String> warnings) {
        return EnchantLoader.withWeapons(quiet(warnings), ELEMENTS::contains, weapons, false).loadAll(enchants);
    }

    /** A directory holding only {@code blaze_train.yml}, its {@code weapon:} line replaced by {@code weaponLine}. */
    private static File withWeaponLine(String weaponLine) throws IOException {
        String text = Files.readString(dir("enchants").toPath().resolve("blaze_train.yml"), StandardCharsets.UTF_8);
        String edited = text.replaceFirst("(?m)^weapon: blaze_lantern .*$", weaponLine);
        assertEquals(1, countDiffering(text, edited), "CONTROL: exactly the weapon line changed");
        Path d = Files.createTempDirectory("blaze-train-enchant");
        Files.writeString(d.resolve("blaze_train.yml"), edited, StandardCharsets.UTF_8);
        return d.toFile();
    }

    private static int countDiffering(String a, String b) {
        String[] x = a.split("\n", -1);
        String[] y = b.split("\n", -1);
        int n = 0;
        for (int i = 0; i < x.length; i++) if (!x[i].equals(y[i])) n++;
        return n;
    }

    @Test
    void x1_theFileLoadsAsWritten_onTheServersLoader() {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition d = load(resolvedWeapons()::find, dir("enchants"), warnings).find("blaze_train")
                .orElseThrow(() -> new AssertionError(warnings));
        assertEquals("Blaze Train", d.displayName());
        assertEquals(EnchantEffect.SUMMON_TRAIN, d.effect());
        assertEquals(GearClass.SUMMONER, d.gearClass());
        assertEquals(3, d.maxLevel());
        assertEquals(List.of(25, 40, 55), d.valueByLevel());
        assertEquals(List.of("blaze_lantern"), d.weapons());
        assertTrue(!d.guaranteed(), "BEN: Fireball is the guaranteed one; this is the other");
        assertEquals(null, d.element(), "a weapon enchant: no element");
        assertEquals(List.of(), warnings.stream().filter(w -> w.contains("blaze_train")).toList(), "loads clean");
    }

    @Test
    void x1_itRollsOnTheBlazeLanternsWeaponColumnAlone() {
        WeaponRegistry weapons = resolvedWeapons();
        var roster = io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.roster(
                load(weapons::find, dir("enchants"), new ArrayList<>()).all());
        int checked = 0;
        for (WeaponDefinition w : weapons.all()) {
            GearClass cls = GearClass.of(w.weaponClass());
            boolean has = EnchantRoll.weaponPoolFor(w.id(), EnchantRoll.Has.NOTHING, cls, roster).stream()
                    .anyMatch(r -> r.enchantId().equals("blaze_train"));
            assertEquals(w.id().equals("blaze_lantern"), has, w.id());
            checked++;
        }
        assertTrue(checked > 40, "CONTROL: the walk met every weapon, " + checked);
    }

    /** X11: the line at the item's score, SEAT PLACEHOLDER wording; inert on any other class. */
    @Test
    void x11_theEnchantLine_atTheItemsScore() {
        EnchantDefinition d = load(resolvedWeapons()::find, dir("enchants"), new ArrayList<>()).find("blaze_train").orElseThrow();
        assertEquals("Left Click while riding: charge for 2s, then dash where you look, dealing 25 damage to anything the blaze touches",
                EnchantEffectLine.bare(d, 1, GearClass.SUMMONER, id -> Optional.empty(), RangerType.BOW, 100));
        assertEquals("Left Click while riding: charge for 2s, then dash where you look, dealing 40 damage to anything the blaze touches",
                EnchantEffectLine.bare(d, 2, GearClass.SUMMONER, id -> Optional.empty(), RangerType.BOW, 100));
        assertEquals("Left Click while riding: charge for 2s, then dash where you look, dealing 192.5 damage to anything the blaze touches",
                EnchantEffectLine.bare(d, 3, GearClass.SUMMONER, id -> Optional.empty(), RangerType.BOW, 350));
        assertTrue(EnchantEffectLine.bare(d, 2, GearClass.MAGE, id -> Optional.empty(), RangerType.BOW, 100)
                .startsWith("inert: "), "on another class it is inert");
    }

    // ---- X12: the refusals, each caused ----

    @Test
    void x12_twoWeapons_areRefusedByName() throws IOException {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(resolvedWeapons()::find, withWeaponLine("weapon: [blaze_lantern, bone_whistle]"), warnings);
        assertEquals(0, r.size(), warnings.toString());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("has effect: summon_train and names 2 weapons")),
                warnings.toString());
    }

    @Test
    void x12_aSummonWhoseRideDashesNot_isRefusedByName() throws IOException {
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(resolvedWeapons()::find, withWeaponLine("weapon: bone_whistle"), warnings);
        assertEquals(0, r.size(), warnings.toString());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("weapon 'bone_whistle''s summon 'bone_whistle_wolf' authors no"
                + " ride.train")), warnings.toString());
    }

    @Test
    void x12_aWeaponThatCastsNoSummon_isRefusedByName() throws IOException {
        // No shipped summoner weapon casts no summon, so the fixture strips the Lantern's summon cast: the same weapon,
        // every trigger but its summon one, nothing resolved.
        WeaponDefinition lantern = resolvedWeapons().find("blaze_lantern").orElseThrow();
        WeaponDefinition bare = new WeaponDefinition(lantern.id(), lantern.displayName(), lantern.element(),
                lantern.rarity(), lantern.weaponClass(), lantern.material(), lantern.attackDamage(), lantern.attackSpeed(),
                lantern.sweep(), lantern.quiverSize(), lantern.reloadTicks(),
                lantern.triggers().stream().filter(t -> !(t.ability().cast()
                        instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Summon)).toList(),
                lantern.flavor(), lantern.craftResult(), lantern.unscored(), lantern.ammo(), lantern.critChance(),
                lantern.soulHarvesting(), lantern.ranger(), lantern.devItem(), lantern.model(), lantern.riding(),
                Optional.empty());
        assertEquals(Optional.empty(), bare.summonId(), "CONTROL: the fixture casts no summon");
        List<String> warnings = new ArrayList<>();
        EnchantRegistry r = load(id -> id.equals("blaze_lantern") ? Optional.of(bare) : Optional.empty(),
                withWeaponLine("weapon: blaze_lantern"), warnings);
        assertEquals(0, r.size(), warnings.toString());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("weapon 'blaze_lantern' casts no summon")), warnings.toString());
    }
}
