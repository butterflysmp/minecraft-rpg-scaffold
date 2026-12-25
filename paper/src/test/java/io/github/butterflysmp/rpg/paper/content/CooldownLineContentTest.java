package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.hud.CooldownLine;
import io.github.butterflysmp.rpg.core.weapon.GrantedTriggers;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.TriggerNames;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * L4 and L7 of the cooldown-lines brief (the seat, 2026-12-12), READ by executing the shipped content through the real
 * loaders: every weapon trigger with a cooldown, the enchant-granted ones included, split by {@link TriggerNames}, the one
 * rule the tooltip and the cooldown line ask. The lists are the report's; a change to shipped content reddens this and is
 * read again.
 */
class CooldownLineContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");

    private static Logger quiet() {
        Logger log = Logger.getLogger("CooldownLineContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static File content(String dir) {
        return Path.of("src", "main", "resources", "content", dir).toFile();
    }

    /** Every trigger with a cooldown, keyed "weapon input" (a granted one "weapon input (enchant)"), to its cooldown. */
    private static List<Row> rows() {
        WeaponRegistry weapons = new WeaponLoader(quiet()).loadAll(content("weapons"));
        assertEquals(content("weapons").list((d, n) -> n.endsWith(".yml")).length, weapons.size(), "CONTROL: every shipped weapon file loaded");
        EnchantRegistry enchants = EnchantLoader.withWeapons(quiet(), ELEMENTS::contains, weapons::find, false)
                .loadAll(content("enchants"));
        assertTrue(enchants.find("lapis_crystal").isPresent(), "CONTROL: the enchants loaded");
        List<Row> rows = new ArrayList<>();
        for (WeaponDefinition w : weapons.all()) {
            for (TriggerBinding t : w.triggers()) {
                if (t.ability().cooldownTicks() > 0) rows.add(new Row(w.id() + " " + t.input(), t, w.displayName()));
            }
        }
        for (EnchantDefinition e : enchants.all()) {
            if (!(e.behaviour() instanceof EnchantBehaviour.GrantTrigger g)) continue;
            WeaponDefinition w = weapons.find(g.weaponId()).orElseThrow();
            List<TriggerBinding> granted = GrantedTriggers.granted(w,
                    List.of(new io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour(e.id(), 1, g)));
            for (TriggerBinding t : granted) {
                if (t.ability().cooldownTicks() > 0) rows.add(new Row(w.id() + " " + t.input() + " (" + e.id() + ")", t, w.displayName()));
            }
        }
        return rows;
    }

    private record Row(String where, TriggerBinding binding, String weaponName) { }

    /**
     * L4: the nameless triggers with a cooldown, which send nothing. THE SEAT READ SEVEN; EXECUTED, IT IS FIVE. The Breacher
     * and Dragon's Breath shoot a LITERAL {@code damage} payload, not a basic attack, so their tooltips draw an ability
     * block headed by a gold name: the weapon's own, by WeaponLoader's fallback, since neither authors {@code name:}
     * (golden-lore.txt: "Breacher Right-Click"). By L3's definition ("the ability name its tooltip shows") both are NAMED,
     * and on this branch their time between shots shows a cooldown line. A STOP for the seat, 2026-12-12: OPEN.
     */
    @Test
    void l4_everyNamelessTriggerWithACooldownIsACrossbowsTimeBetweenShots() {
        TreeSet<String> nameless = new TreeSet<>();
        for (Row r : rows()) if (!TriggerNames.named(r.binding())) nameless.add(r.where());
        assertEquals(new TreeSet<>(List.of("boltor right_click", "crossbow right_click", "gilded_crossbow right_click",
                "locust right_click", "revenant_repeater right_click")), nameless);
    }

    /** L7: every shipped named trigger with a cooldown, and the line its press on cooldown shows at its full cooldown. */
    @Test
    void l7_everyNamedTriggerWithACooldownAndItsLine() {
        TreeMap<String, String> named = new TreeMap<>();
        for (Row r : rows()) {
            if (!TriggerNames.named(r.binding())) continue;
            long c = r.binding().ability().cooldownTicks();
            String fallback = r.binding().ability().displayName().equals(r.weaponName()) ? " [the weapon's name]" : "";
            named.put(r.where(), r.binding().ability().displayName() + CooldownLine.readyIn(c) + " (" + c + " ticks)" + fallback);
        }
        StringBuilder report = new StringBuilder();
        named.forEach((k, v) -> report.append(k).append(" => ").append(v).append('\n'));
        System.out.println("L7 NAMED TRIGGERS WITH A COOLDOWN (" + named.size() + "):\n" + report);
        assertTrue(named.containsKey("lapis_staff left_click (lapis_crystal)"), "an enchant-granted trigger counts: " + named);
        assertEquals(EXPECTED, report.toString());
    }

    /** READ by execution 2026-12-12, at the cooldown-lines branch's base 5bb20375 plus this branch (no content changed). */
    private static final String EXPECTED = ""
            + "beehive right_click => Set the Hive -- ready in 30.0s (600 ticks)\n"   // ADDED 2026-12-22 (the Beehive; BEN: "The hive has a 30 second cooldown")
            + "blast_fungus right_click => Fungal Barrage -- ready in 6.0s (120 ticks)\n"   // RESTATED 2026-12-22 (BEN: "Decrease cooldown from 7s -> 6s"): was 7.0s (140 ticks)
            + "blaze_kings_staff right_click => Fireball -- ready in 0.4s (8 ticks)\n"
            + "blaze_lantern right_click => Kindle the Blaze -- ready in 20.0s (400 ticks)\n"
            + "bone_whistle right_click => Call the Wolf -- ready in 20.0s (400 ticks)\n"
            + "breacher right_click => Breacher -- ready in 1.0s (20 ticks) [the weapon's name]\n"
            + "crystal_shard_staff right_click => Crystal Shard -- ready in 0.8s (16 ticks)\n"
            + "cursed_emerald right_click => Cursed Volley -- ready in 1.6s (32 ticks)\n"
            + "dragons_breath right_click => Dragon's Breath -- ready in 1.6s (32 ticks) [the weapon's name]\n"
            + "flint_staff right_click => Fire Bolt -- ready in 1.2s (24 ticks)\n"
            + "knell_beam right_click => Knell's Toll -- ready in 2.4s (48 ticks)\n"
            + "lapis_staff left_click (lapis_crystal) => Lapis Crystal -- ready in 30.0s (600 ticks)\n"
            + "lapis_staff right_click => Lapis Beam -- ready in 0.8s (16 ticks)\n"   // RESTATED 2026-12-23 (BEN: "...cooldown on the Lapis Staff from 1.2s to 0.8s"): was 1.2s (24 ticks)
            + "living_lantern right_click => Lantern's Breath -- ready in 2.0s (40 ticks)\n"
            + "mini_golem_seeds right_click => Raise the Golem -- ready in 20.0s (400 ticks)\n"
            + "overgrown_totem right_click => Raise the Overgrown Golem -- ready in 20.0s (400 ticks)\n"   // ADDED 2026-12-24 (u8/k-overgrown-totem), READ off this run
            // RESTATED 2026-12-18 (K1: + skreel_spear): its held-Shift Pounce, 120 ticks (a SEAT PLACEHOLDER).
            + "rotten_scepter right_click => Light Bolt -- ready in 1.2s (24 ticks)\n"   // ADDED 2026-12-24 (u8/j-rotten-scepter), READ off this run
            + "skreel_spear sneak_charge => Pounce -- ready in 6.0s (120 ticks)\n";
            // RESTATED 2026-12-18 (R2): + the Voidren Eye's right click, the Blaze Lantern's 400 ticks. RESTATED 2026-12-19: - voidren_eye,
            // deleted, and its line with it ("voidren_eye right_click => Summon Voidren Eye -- ready in 20.0s (400 ticks)").
}
