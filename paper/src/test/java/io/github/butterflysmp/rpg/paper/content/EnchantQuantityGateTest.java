package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SEAT'S RULING H, 2026-11-22: AN ENCHANT ROLLS ONLY ON A WEAPON THAT HAS ITS QUANTITY. deft_hands needs a reload,
 * expanded_quiver a quiver; the requirement is declared beside the enchant ({@code requires:}), and EnchantRoll's pool
 * applies it after the class filter.
 */
class EnchantQuantityGateTest {

    /**
     * THE WEAPONS WHOSE POOL RULING H CHANGES, and what each loses. Empty on the branch that introduces the gate: every
     * shipped ranger weapon has both quantities. The Crossbow joins it in the content PR (2026-11-22): no reload and no
     * quiver, so it loses both, and its pool is power and unbreaking. The Bow has both and is unchanged.
     */
    private static final Map<String, String> CHANGED = Map.of(
            // 2026-11-29 (the seat's R6): the Revenant Repeater, no quiver and no reload, loses the same two.
            // 2026-12-05 (the Ranger rework, PR F): the Crossbow LEAVES this map: it has a magazine and a reload now.
            "revenant_repeater", "deft_hands,extended_mag",   // 2026-12-06 (S1): the Slingshot has no store, so it loses the same
            "slingshot", "deft_hands,extended_mag",
            // 2026-12-07 (M1): extended_mag is class ranger, requires: quiver, so every ranger weapon with no magazine ON ITS
            // ITEM loses it: the four bows (their arrows are the player's) and the two above.
            "bow", "extended_mag", "dragons_plume", "extended_mag", "short_bow", "extended_mag",
            "withered_shortbow", "extended_mag",
            // 2026-12-08 (Soul Bond, S2): soul_bond is class summoner, requires: ride, so the two summoner weapons whose summon
            // cannot be ridden lose it; the Bone Whistle's wolf can be ridden, and keeps it.
            "blaze_lantern", "soul_bond", "mini_golem_seeds", "soul_bond");
            // 2026-12-07 (the seat's E1): expanded_quiver is class armor, so no weapon's class-alone pool holds it either,
            // and the before/after of this row cannot see it. The four bows (Q2) and these two lost it, and it left the map
            // entirely: ExpandedQuiverContentInvariantTest.noWeaponRollsExpandedQuiver pins that no weapon rolls it.

    /** Before (class alone) against after (the weapon's quantities), for EVERY shipped weapon. */
    @Test
    void noShippedWeaponsPoolChangesButTheNamedOnes() {
        RollPools roll = RollPools.load();
        Map<String, String> changed = new TreeMap<>();
        int compared = 0;
        for (WeaponDefinition w : roll.weapons().all()) {
            var before = roll.before(w);
            var after = roll.after(w);
            compared++;
            if (!before.equals(after)) {
                var lost = new java.util.ArrayList<>(before);
                lost.removeAll(after);
                changed.put(w.id(), String.join(",", lost));
                assertTrue(before.containsAll(after), w.id() + ": the gate may only REMOVE: " + before + " -> " + after);
            }
        }
        assertEquals(roll.weapons().size(), compared, "every shipped weapon compared");
        assertEquals(new TreeMap<>(CHANGED), changed);
    }

    /** Where the requirement is declared: in the two enchant files, and nowhere else does an enchant declare one. */
    @Test
    void theRequirementIsDeclaredBesideTheEnchant() {
        RollPools roll = RollPools.load();
        Map<String, EnchantRoll.Requires> declared = new TreeMap<>();
        roll.enchants().all().forEach(e -> {
            if (e.requires() != EnchantRoll.Requires.NONE) declared.put(e.id(), e.requires());
        });
        // 2026-12-07 (E1): expanded_quiver declares none on leggings; requires: quiver has no shipped user until Extended Mag.
        assertEquals(Map.of("deft_hands", EnchantRoll.Requires.RELOAD, "extended_mag", EnchantRoll.Requires.QUIVER,
                "soul_bond", EnchantRoll.Requires.RIDE), declared);   // + M1; 2026-12-08 (S2): + soul_bond, requires: ride
    }

    /**
     * THE TWO HALVES THE BEFORE/AFTER ROW CANNOT SEE ON THIS BRANCH (every shipped ranger weapon has both quantities, so a
     * gate that answered EVERY, or a roster that dropped the requirement, leaves every pool unchanged): pinned directly.
     */
    @Test
    void theRosterCarriesTheRequirementAndEachWeaponReportsItsOwnQuantities() {
        RollPools roll = RollPools.load();
        assertTrue(roll.roster().contains(new EnchantRoll.Rollable("deft_hands",
                io.github.butterflysmp.rpg.core.weapon.GearClass.RANGER, EnchantRoll.Requires.RELOAD)), roll.roster().toString());
        // 2026-12-07 (E1): expanded_quiver is a leggings enchant, class armor, no requirement, on the legs slot-0 pool.
        assertTrue(roll.roster().stream().anyMatch(r -> r.enchantId().equals("expanded_quiver")
                && r.gearClass() == io.github.butterflysmp.rpg.core.weapon.GearClass.ARMOR
                && r.requires() == EnchantRoll.Requires.NONE && "armor_slot:legs".equals(r.weapon())), roll.roster().toString());
        assertEquals(new EnchantRoll.Has(true, true, true, false),
                io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.has(roll.weapons().find("boltor").orElseThrow()));
        assertEquals(new EnchantRoll.Has(false, false, true, false),   // ruling K: a sword has a wielder's hit
                io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.has(roll.weapons().find("wooden_sword").orElseThrow()));
    }

    /**
     * {@code /rpg enchant pool} (GATE-vanilla-bows' instrument) prints the pool the ROLL uses: EnchantRollItems.poolFor,
     * which builds it with the same has(definition) and roster(adapters) as rollOnAcquire.
     */
    @Test
    void thePoolCommandPrintsTheRollsOwnPool() throws IOException {
        String items = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/weapon/EnchantRollItems.java"),
                StandardCharsets.UTF_8).replace("\r", "");
        // 2026-11-23: poolFor became normalPoolFor (slots 1-3), and uniquePoolFor (slot 0) joined it on the same command.
        int at = items.indexOf("public static List<String> normalPoolFor(GearDefinition definition, AdapterContext adapters) {");
        assertTrue(at > 0, "normalPoolFor is not found");
        String body = items.substring(at, items.indexOf("\n    }\n", at));
        assertTrue(body.contains("EnchantRoll.normalPoolFor(has(definition, adapters.rideable()::rides), gearClass, roster(adapters))"), body);
        int u = items.indexOf("public static List<String> uniquePoolFor(GearDefinition definition, AdapterContext adapters) {");
        assertTrue(u > 0, "uniquePoolFor is not found");
        String ubody = items.substring(u, items.indexOf("\n    }\n", u));
        assertTrue(ubody.contains("EnchantRoll.uniquePoolFor(definition.gearElement(), has(definition, adapters.rideable()::rides), gearClass, roster(adapters))"),
                ubody);
        String cmd = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/command/RpgCommand.java"),
                StandardCharsets.UTF_8).replace("\r", "");
        assertTrue(cmd.contains("io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.normalPoolFor(gear.gear(), adapters)"));
        assertTrue(cmd.contains("io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.uniquePoolFor(gear.gear(), adapters)"));
        assertTrue(cmd.contains("io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.weaponPoolFor(gear.gear(), adapters)"));
        assertTrue(cmd.contains(".then(Commands.literal(\"pool\")"));
        // And rollOnAcquire rolls with the SAME id and element accessors and the registry's cascade.
        assertTrue(items.contains("EnchantRoll.roll(slotZeroKey(definition), definition.gearElement(), has(definition, adapters.rideable()::rides), gearClass, roster(adapters),\n"
                + "                adapters.enchants().candidates(),"), "rollOnAcquire's roll call");
    }

    @Test
    void anUnknownRequirementIsRefusedByName() {
        var thrown = assertThrows(IllegalArgumentException.class, () -> EnchantLoader.requires("reloads", "x"));
        assertTrue(thrown.getMessage().contains("reload, quiver, wielder_hit or ride"), thrown.getMessage());
        assertEquals(EnchantRoll.Requires.NONE, EnchantLoader.requires(null, "x"));
        assertEquals(EnchantRoll.Requires.RELOAD, EnchantLoader.requires("Reload", "x"));
        assertEquals(EnchantRoll.Requires.QUIVER, EnchantLoader.requires("quiver", "x"));
        assertEquals(EnchantRoll.Requires.RIDE, EnchantLoader.requires("Ride", "x"));   // S2, Soul Bond, 2026-12-08
    }

    /**
     * AN ITEM ALREADY CARRYING ONE OF THESE ENCHANTS IS NOT TOUCHED. READ: rollOnAcquire returns on an item already rolled
     * BEFORE it builds a pool, so ruling H only ever shapes a NEW roll.
     */
    @Test
    void anItemAlreadyRolledIsNeverRerolled() throws IOException {
        String src = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/weapon/EnchantRollItems.java"),
                StandardCharsets.UTF_8).replace("\r", "");
        int at = src.indexOf("public static void rollOnAcquire(");
        assertTrue(at > 0, "rollOnAcquire is not found");
        String body = src.substring(at, src.indexOf("\n    }\n", at));
        int guard = body.indexOf("if (EnchantItems.isRolled(item, adapters.keys())) return;");
        int roll = body.indexOf("EnchantRoll.roll(slotZeroKey(definition), definition.gearElement(), has(definition, adapters.rideable()::rides), gearClass, roster(adapters),");   // the slot-0 key (E1, 2026-11-25; the id before), then the element, since 2026-11-23
        assertTrue(guard > 0 && roll > guard, "the already-rolled guard must come first: " + guard + " / " + roll);
        assertFalse(src.contains("Has.EVERY, gearClass"), "production never builds a class-only pool");
    }
}
