package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.WeaponLore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BEN'S BALANCE LIST, 2026-12-12 (the seat's brief, PART 2): his items 1, 3, 4, 5, 6, 8, 9, 11 and 14, executed against
 * the SHIPPED files through the loaders the server uses. Items 13 and 15 are not built here.
 *
 * <p>Ben, verbatim: "1. Crystal Shard Staff Balance: Mana Cost 8 -> 4 / 3. Remove the x1.15 from attunement tool tip /
 * 4. Lapis Staff Balance: Mana Cost 10 -> 8; Cooldown 1.0s -> 1.2s; Damage 21 -> 34 / 5. Living Lantern Balance: Mana
 * Cost 12 -> 10; Cooldown 0.8s -> 2.0s / 6. Cursed Emerald Balance: Cooldown 1.5s -> 1.6s; Mana Cost 40 -> 15 / 8. Knell
 * Beam Balance: Mana Cost 13 -> 18 / 9. Blast Fungus Balance: Mana Cost 30 -> 20 / 11. Remove Flair Lines from the
 * following: Lapis Staff, Cursed Emerald, and Blast Fungus / 14. Potential Double space between ability names and the
 * cast key".
 *
 * <p>2026-12-23, after item 4 above (kept as the record): BEN: "Balance change, decrease the cooldown on the Lapis Staff
 * from 1.2s to 0.8s".
 */
class MageBalanceAndLoreTest {

    private static Logger collecting(List<String> warnings) {
        Logger log = Logger.getLogger("MageBalanceAndLoreTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static File dir(String name) {
        File d = Path.of("src", "main", "resources", "content", name).toFile();
        assertTrue(d.isDirectory(), "no content directory " + d.getAbsolutePath());
        return d;
    }

    private static WeaponRegistry shipped() {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry weapons = new WeaponLoader(collecting(warnings)).loadAll(dir("weapons"));
        assertTrue(weapons.all().size() > 20, "CONTROL: the shipped weapons loaded, " + weapons.all().size());
        return weapons;
    }

    private static AbilityDefinition rightClick(WeaponRegistry weapons, String id) {
        return weapons.find(id).orElseThrow(() -> new AssertionError(id + " did not load"))
                .trigger("right_click").orElseThrow().ability();
    }

    /** The first literal damage amount in the ability's on_hit. */
    private static double damage(AbilityDefinition a) {
        return a.onHit().stream().filter(e -> e instanceof EffectSpec.Damage).map(e -> ((EffectSpec.Damage) e).amount())
                .findFirst().orElseThrow();
    }

    /** B1: each changed number as the shipped file now loads it. Cooldowns in ticks, 20 a second. */
    @Test
    void b1_bensNumbers_fromTheShippedFiles() {
        WeaponRegistry w = shipped();
        assertEquals(4.0, rightClick(w, "crystal_shard_staff").cost().amount(), 0.0, "Ben 1: mana 8 -> 4");

        AbilityDefinition lapis = rightClick(w, "lapis_staff");
        assertEquals(8.0, lapis.cost().amount(), 0.0, "Ben 4: mana 10 -> 8");
        assertEquals(16, lapis.cooldownTicks(), "Ben 2026-12-23: 1.2s -> 0.8s");   // RESTATED 2026-12-23 (BEN: "...cooldown on the Lapis Staff from 1.2s to 0.8s"): was 24
        assertEquals(34.0, damage(lapis), 0.0, "Ben 4: damage 21 -> 34");

        AbilityDefinition lantern = rightClick(w, "living_lantern");
        assertEquals(10.0, lantern.cost().amount(), 0.0, "Ben 5: mana 12 -> 10");
        assertEquals(40, lantern.cooldownTicks(), "Ben 5: 0.8s -> 2.0s");

        AbilityDefinition emerald = rightClick(w, "cursed_emerald");
        assertEquals(32, emerald.cooldownTicks(), "Ben 6: 1.5s -> 1.6s");
        assertEquals(15.0, emerald.cost().amount(), 0.0, "Ben 6: mana 40 -> 15");

        assertEquals(18.0, rightClick(w, "knell_beam").cost().amount(), 0.0, "Ben 8: mana 13 -> 18");
        assertEquals(20.0, rightClick(w, "blast_fungus").cost().amount(), 0.0, "Ben 9: mana 30 -> 20");
    }

    /** B1, the values B1 does NOT move, held so an edit that moved a neighbour is caught: every other number read. */
    @Test
    void b1_theUnmovedNumbers_stayAsTheyWere() {
        WeaponRegistry w = shipped();
        assertEquals(16, rightClick(w, "crystal_shard_staff").cooldownTicks());
        assertEquals(16.0, damage(rightClick(w, "crystal_shard_staff")), 0.0);
        assertEquals(45.0, damage(rightClick(w, "living_lantern")), 0.0);
        assertEquals(27.0, damage(rightClick(w, "cursed_emerald")), 0.0);
        assertEquals(48, rightClick(w, "knell_beam").cooldownTicks());
        assertEquals(63.0, damage(rightClick(w, "knell_beam")), 0.0);
        assertEquals(120, rightClick(w, "blast_fungus").cooldownTicks());   // RESTATED 2026-12-22 (BEN: "Decrease cooldown from 7s -> 6s"): was 140
    }

    /** B1, the cadence line a player reads, rendered from the shipped files by the tooltip builder. */
    @Test
    void b1_theCadenceLinesRender() {
        WeaponRegistry w = shipped();
        ElementRegistry elements = new ElementLoader(Logger.getLogger("MageBalanceAndLoreTest")).loadAll(dir("elements"));
        assertEquals(List.of(
                        "crystal_shard_staff: Cooldown: 0.8s | Mana Cost: 4",
                        "lapis_staff: Cooldown: 0.8s | Mana Cost: 8",   // RESTATED 2026-12-23 (BEN: "...cooldown on the Lapis Staff from 1.2s to 0.8s"): was 1.2s
                        "living_lantern: Cooldown: 2.0s | Mana Cost: 10",
                        "cursed_emerald: Cooldown: 1.6s | Mana Cost: 15",
                        "knell_beam: Cooldown: 2.4s | Mana Cost: 18",
                        "blast_fungus: Cooldown: 6.0s | Mana Cost: 20"),   // RESTATED 2026-12-22 (BEN: "Decrease cooldown from 7s -> 6s"): was 7.0s
                List.of("crystal_shard_staff", "lapis_staff", "living_lantern", "cursed_emerald", "knell_beam", "blast_fungus")
                        .stream().map(id -> id + ": " + plain(WeaponLore.build(w.find(id).orElseThrow(), elements)).stream()
                                .filter(l -> l.startsWith("Cooldown: ")).findFirst().orElseThrow()).toList());
        assertTrue(plain(WeaponLore.build(w.find("lapis_staff").orElseThrow(), elements)).contains("Magic Damage: 34"),
                "Ben 4: the Lapis Staff's damage line reads 34");
    }

    /** B2 (Ben 3): the DAMAGE arm says the percent alone, for each of the three enchants it serves. */
    @Test
    void b2_theDamageEnchantLine_isThePercentAlone() {
        EnchantRegistry enchants = ManaNecklaceContentTestAccess.shippedEnchants();
        for (String id : List.of("attunement", "sharpness", "power")) {
            EnchantDefinition def = enchants.find(id).orElseThrow(() -> new AssertionError(id + " did not load"));
            assertEquals(io.github.butterflysmp.rpg.core.enchant.EnchantEffect.DAMAGE, def.effect(), "CONTROL: " + id);
            assertEquals("+15% damage", EnchantEffectLine.bare(def, 3, def.gearClass()), id + " III, bare");
            assertEquals(" (+15% damage)", EnchantEffectLine.of(def, 3, def.gearClass()), id + " III, bracketed");
            assertEquals("+5% damage", EnchantEffectLine.bare(def, 1, def.gearClass()), id + " I, bare");
        }
    }

    /**
     * B3 (Ben 14): ONE space between an ability's name and its cast key, on every ability header every shipped weapon
     * renders. A header is the line whose first child is yellow (the cast key).
     */
    @Test
    void b3_oneSpace_betweenTheAbilityNameAndItsCastKey() {
        WeaponRegistry w = shipped();
        ElementRegistry elements = new ElementLoader(Logger.getLogger("MageBalanceAndLoreTest")).loadAll(dir("elements"));
        int headers = 0;
        for (WeaponDefinition weapon : w.all()) {
            for (Component line : WeaponLore.build(weapon, elements)) {
                if (line.children().isEmpty()) continue;
                Component key = line.children().get(0);
                if (!net.kyori.adventure.text.format.NamedTextColor.YELLOW.equals(key.color())) continue;
                headers++;
                String text = ((TextComponent) key).content();
                assertTrue(text.startsWith(" ") && !text.startsWith("  "),
                        weapon.id() + ": the cast key reads '" + text + "', not one space then the key");
            }
        }
        assertTrue(headers >= 15, "CONTROL: the walk read the ability headers (17 at e940c30c), " + headers);
        assertEquals("Lapis Beam Right-Click", plain(WeaponLore.build(w.find("lapis_staff").orElseThrow(), elements)).stream()
                .filter(l -> l.startsWith("Lapis Beam")).findFirst().orElseThrow());
    }

    /** B4 (Ben 11): the three weapons ship with no flair line; the flair lines Ben did not name are untouched. */
    @Test
    void b4_threeFlairLinesRemoved_theOthersKept() {
        WeaponRegistry w = shipped();
        // RESTATED 2026-12-22 (BEN: "Add a flair line: A sack of fast growing mushrooms ..."): the Blast Fungus has a flair
        // line again, Ben's own, so it leaves this list; RapidGrowthContentTest pins its exact words.
        for (String id : List.of("lapis_staff", "cursed_emerald")) {
            assertTrue(w.find(id).orElseThrow().flavor().isEmpty(), "Ben 11: " + id + " has no flair line");
        }
        assertFalse(w.find("blast_fungus").orElseThrow().flavor().isEmpty(), "Ben, 2026-12-22: the Blast Fungus's new flair line");
        assertEquals(List.of("Early magicians learned you could", "create fire by striking flint with mana."),
                w.find("flint_staff").orElseThrow().flavor(), "CONTROL: a flair line Ben did not name is kept");
        assertFalse(w.find("boltor").orElseThrow().flavor().isEmpty(), "CONTROL: the Boltor keeps its flair line");
    }

    private static List<String> plain(List<Component> lore) {
        return lore.stream().map(c -> net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(c)).toList();
    }
}
