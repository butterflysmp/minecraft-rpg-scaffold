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
 * MANA BURN ON THE BLAZE LANTERN, ON SHIPPED CONTENT (the seat's brief of 2026-12-22, Y1 to Y6): the file as the server's
 * loader reads it, the exact set of weapons it can roll on before and after (by walking every shipped weapon), the
 * percent read at the cast off the active candidate only, Scorch's shipped share and minimum, and the enchant line, which
 * is unchanged (FireballEnchantContentTest's form).
 */
class ManaBurnBlazeContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getLogger("ManaBurnBlazeContentTest-" + System.nanoTime());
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

    /** A directory holding only {@code mana_burn.yml}, its {@code class:} line replaced by {@code classLine}. */
    private static File withClassLine(String classLine) throws IOException {
        String text = Files.readString(dir("enchants").toPath().resolve("mana_burn.yml"), StandardCharsets.UTF_8);
        String edited = text.replaceFirst("(?m)^class: \\[mage, summoner\\] .*$", classLine);
        assertEquals(1, countDiffering(text, edited), "CONTROL: exactly the class line changed");
        Path d = Files.createTempDirectory("mana-burn-enchant");
        Files.writeString(d.resolve("mana_burn.yml"), edited, StandardCharsets.UTF_8);
        return d.toFile();
    }

    private static int countDiffering(String a, String b) {
        String[] x = a.split("\n", -1);
        String[] y = b.split("\n", -1);
        int n = 0;
        for (int i = 0; i < x.length; i++) if (!x[i].equals(y[i])) n++;
        return n;
    }

    /** Every shipped weapon whose Elemental (code: UNIQUE) pool holds mana_burn, by id, sorted. */
    private static List<String> rollsOn(EnchantRegistry enchants, WeaponRegistry weapons) {
        var roster = io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.roster(enchants.all());
        List<String> out = new ArrayList<>();
        int walked = 0;
        for (WeaponDefinition w : weapons.all()) {
            walked++;
            GearClass cls = GearClass.of(w.weaponClass());
            Optional<String> element = Optional.ofNullable(w.element()).filter(e -> !e.isBlank());
            boolean has = EnchantRoll.uniquePoolFor(element, EnchantRoll.Has.NOTHING, cls, roster).stream()
                    .anyMatch(r -> r.enchantId().equals("mana_burn"));
            if (has) out.add(w.id());
        }
        assertTrue(walked > 40, "CONTROL: the walk met every shipped weapon, " + walked);
        return out.stream().sorted().toList();
    }

    @Test
    void y1_theFileLoads_withTwoClasses_andItsBehaviourUnchanged() {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition d = load(resolvedWeapons()::find, dir("enchants"), warnings).find("mana_burn")
                .orElseThrow(() -> new AssertionError(warnings));
        assertEquals(EnchantEffect.SCORCH_BOOST, d.effect());
        assertEquals(List.of(GearClass.MAGE, GearClass.SUMMONER), d.gearClasses());
        assertEquals(null, d.gearClass(), "a class list: no single class");
        assertEquals("fire", d.element());
        assertEquals(new io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.ScorchBoost(List.of(10.0, 20.0, 30.0)),
                d.behaviour(), "BEN: 10/20/30%, unchanged");
        assertTrue(!d.guaranteed() && d.weapons().isEmpty(), "rolled, no weapon:");
        assertEquals(List.of(), warnings.stream().filter(w -> w.contains("mana_burn")).toList(), "loads clean");
    }

    /** Y1: by walking every shipped weapon, the weapons it rolls on BEFORE (class: mage) and AFTER. */
    @Test
    void y1_itRollsOnTheThreeFireMageWeapons_andNowTheBlazeLantern_andNothingElse() throws IOException {
        WeaponRegistry weapons = resolvedWeapons();
        List<String> warnings = new ArrayList<>();
        List<String> before = rollsOn(load(weapons::find, withClassLine("class: mage"), warnings), weapons);
        assertEquals(List.of("blaze_kings_staff", "flint_staff", "living_lantern"), before, "BEFORE: " + warnings);
        List<String> after = rollsOn(load(weapons::find, dir("enchants"), new ArrayList<>()), weapons);
        assertEquals(List.of("blaze_kings_staff", "blaze_lantern", "flint_staff", "living_lantern"), after, "AFTER");
    }

    /** Y3: read once at the cast, off the ACTIVE candidate only, at its level. */
    @Test
    void y3_theCastReadsTheActivePercent_aLockedOneIsNone() {
        EnchantRegistry enchants = load(resolvedWeapons()::find, dir("enchants"), new ArrayList<>());
        for (int level = 1; level <= 3; level++) {
            var state = new io.github.butterflysmp.rpg.core.enchant.EnchantState(List.of(
                    io.github.butterflysmp.rpg.core.enchant.EnchantSlot.empty(),
                    new io.github.butterflysmp.rpg.core.enchant.EnchantSlot(List.of(
                            new io.github.butterflysmp.rpg.core.enchant.EnchantCandidate("mana_burn", level)), 0)));
            assertEquals(10.0 * level,
                    io.github.butterflysmp.rpg.paper.summon.SummonEnchantItems.atCast(state, enchants).manaBurn(), 0.0,
                    "level " + level);
        }
        var locked = new io.github.butterflysmp.rpg.core.enchant.EnchantState(List.of(
                io.github.butterflysmp.rpg.core.enchant.EnchantSlot.empty(),
                new io.github.butterflysmp.rpg.core.enchant.EnchantSlot(List.of(
                        new io.github.butterflysmp.rpg.core.enchant.EnchantCandidate("mana_burn", 3)),
                        io.github.butterflysmp.rpg.core.enchant.EnchantSlot.NONE)));
        assertEquals(io.github.butterflysmp.rpg.core.summon.SummonEnchants.AtCast.NONE,
                io.github.butterflysmp.rpg.paper.summon.SummonEnchantItems.atCast(locked, enchants), "offered, not active: none");
    }

    /** Y4: the quantity's authored values, off the shipped scorch.yml: the share 0.30 and the Ignite minimum 0.10. */
    @Test
    void y4_scorchsShippedShare_andIgniteMinimum() {
        var statuses = new StatusLoader(quiet(new ArrayList<>())).loadAll(dir("statuses"));
        var scorch = (StatusDefinition.Scorch) statuses.find("scorch").orElseThrow();
        assertEquals(0.30, scorch.share(), 0.0);
        assertEquals(0.10, scorch.ignite().minHealthShare(), 0.0);
    }

    /** Y6: the line is the Mage's, unchanged, and not inert on the Lantern's class. */
    @Test
    void y6_theEnchantLine_isUnchanged_onASummonerWeaponToo() {
        EnchantDefinition d = load(resolvedWeapons()::find, dir("enchants"), new ArrayList<>()).find("mana_burn").orElseThrow();
        assertEquals("+20% Scorch and Ignite damage",
                EnchantEffectLine.bare(d, 2, GearClass.MAGE, id -> Optional.empty(), RangerType.BOW, 100));
        assertEquals("+20% Scorch and Ignite damage",
                EnchantEffectLine.bare(d, 2, GearClass.SUMMONER, id -> Optional.empty(), RangerType.BOW, 100));
    }
}

