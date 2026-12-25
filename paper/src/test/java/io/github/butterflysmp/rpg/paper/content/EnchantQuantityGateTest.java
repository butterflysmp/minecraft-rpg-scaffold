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
    private static final Map<String, String> CHANGED = Map.ofEntries(   // Map.of until 2026-12-11: nineteen entries pass its ten
            // 2026-11-29 (the seat's R6): the Revenant Repeater, no quiver and no reload, loses the same two.
            // 2026-12-05 (the Ranger rework, PR F): the Crossbow LEAVES this map: it has a magazine and a reload now.
            Map.entry("revenant_repeater", "deft_hands,extended_mag"),   // 2026-12-06 (S1): the Slingshot has no store, so it loses the same
            Map.entry("slingshot", "deft_hands,extended_mag"),   // 2026-12-11 (U1): + unbreaking, a stick has no durability. RESTATED 2026-12-12 (W3): - unbreaking, the stick carries its own durability now
            // 2026-12-07 (M1): extended_mag is class ranger, requires: quiver, so every ranger weapon with no magazine ON ITS
            // ITEM loses it: the four bows (their arrows are the player's) and the two above.
            Map.entry("bow", "extended_mag"), Map.entry("dragons_plume", "extended_mag"), Map.entry("short_bow", "extended_mag"),
            // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): a bow, as the Short Bow
            Map.entry("tattered_bow", "extended_mag"), Map.entry("withered_shortbow", "extended_mag"), Map.entry("whisper_of_the_void", "extended_mag"),   // RESTATED 2026-12-18 (R1): + the Whisper, a bow, as the plain Bow
            // 2026-12-08 (Soul Bond, S2): soul_bond is class summoner, requires: ride, so the two summoner weapons whose summon
            // cannot be ridden lose it; the Bone Whistle's wolf can be ridden, and keeps it.
            // 2026-12-11 (U1): + unbreaking on both, a lantern and pumpkin seeds have no durability.
            // RESTATED 2026-12-17 (the seat's brief "J": the blaze gained a ride): the Blaze Lantern's blaze can be ridden now,
            // so it keeps soul_bond and loses unbreaking alone (was "soul_bond,unbreaking").
            // ADDED 2026-12-22 (the Beehive): its hive has no ride (soul_bond), it has no direct order yet (mark, u7/be-bees adds
            // it), and a bee nest has no durability (unbreaking).
            // RESTATED 2026-12-22 (u7/be-bees, L2): its left click orders the bees (direct_summon), so it keeps mark.
            Map.entry("beehive", "soul_bond,unbreaking"),
            Map.entry("blaze_lantern", "unbreaking"), Map.entry("mini_golem_seeds", "soul_bond,unbreaking"),
            // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): as the golem's seeds: no ride, and a nautilus shell has no durability.
            Map.entry("overgrown_totem", "soul_bond,unbreaking"),
            // RESTATED 2026-12-18 (R2): + the Voidren Eye, as the golem's seeds: its eye has no ride, and popped chorus fruit no durability.
            // RESTATED 2026-12-19: - voidren_eye, deleted, and its row ("soul_bond,unbreaking") with it.
            // 2026-12-11 (U1; Ben: "Unbreaking shouldn't be available on magic weapons as they don't have durability"):
            // unbreaking requires: durability, so every weapon on a material with no durability loses it. Every mage weapon,
            // and the bone, the bottle and the whistle (UnbreakingDurabilityContentTest holds the whole table).
            Map.entry("blast_fungus", "unbreaking"), Map.entry("blaze_kings_staff", "unbreaking"),
            Map.entry("bone_club", "unbreaking"), Map.entry("bone_whistle", "unbreaking"),
            Map.entry("broken_bottle", "unbreaking"), Map.entry("crystal_shard_staff", "unbreaking"),
            Map.entry("cursed_emerald", "unbreaking"), Map.entry("flint_staff", "unbreaking"),
            Map.entry("knell_beam", "unbreaking"), Map.entry("lapis_staff", "unbreaking"),
            Map.entry("living_lantern", "unbreaking"),
            // 2026-12-12 (B2, B4; RESTATED, B7): + two gilded weapons, each losing exactly its base's row above. The Gilded
            // Crossbow, like the Crossbow, has a magazine and a reload and loses nothing, so it is absent as its base is.
            Map.entry("gilded_bow", "extended_mag"), Map.entry("gilded_slingshot", "deft_hands,extended_mag"));   // RESTATED 2026-12-12 (W3): - unbreaking, as its base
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
        // RESTATED 2026-12-20 (unbreakable gear, update 6; Ben: "Remove unbreaking from the pool of common enchants for non
        // tools"): EVERY shipped weapon now loses unbreaking (UnbreakableGearPoolsContentTest holds that), so the map is
        // compared with unbreaking taken out of both sides, and every weapon is asserted to have lost it.
        for (WeaponDefinition w : roll.weapons().all()) {
            assertTrue(changed.getOrDefault(w.id(), "").contains("unbreaking"), w.id() + " loses unbreaking");
            // 2026-12-20 (Mending, update 6): Mending requires durability as Unbreaking does, so every weapon loses it too.
            assertTrue(changed.getOrDefault(w.id(), "").contains("mending"), w.id() + " loses mending");
        }
        assertEquals(withoutUnbreaking(CHANGED), withoutUnbreaking(changed));
    }

    /** {@code rows} with unbreaking taken out of every row, and a row left with nothing dropped. */
    private static Map<String, String> withoutUnbreaking(Map<String, String> rows) {
        Map<String, String> out = new TreeMap<>();
        rows.forEach((id, lost) -> {
            String rest = String.join(",", java.util.Arrays.stream(lost.split(","))
                    .filter(s -> !s.equals("unbreaking") && !s.equals("mending") && !s.isEmpty()).toList());   // + mending, 2026-12-20
            if (!rest.isEmpty()) out.put(id, rest);
        });
        return out;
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
                "soul_bond", EnchantRoll.Requires.RIDE,   // + M1; 2026-12-08 (S2): + soul_bond, requires: ride
                "unbreaking", EnchantRoll.Requires.DURABILITY,   // 2026-12-11 (U1): + unbreaking, requires: durability
                "mending", EnchantRoll.Requires.DURABILITY,   // 2026-12-20 (Mending, update 6): + mending, requires: durability
                "fortune", EnchantRoll.Requires.MINING_LOOT,   // RESTATED 2026-12-21 (Smelting Touch, update 7): + fortune, requires: mining_loot
                "mark", EnchantRoll.Requires.DIRECT_SUMMON), declared);   // RESTATED 2026-12-21 (Mark, update 7): + mark, requires: direct_summon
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
        // 2026-12-07 (E1): expanded_quiver was a leggings enchant, class armor, no requirement, on the legs slot-0 pool.
        // RESTATED 2026-12-20 (update 6; Ben: "remove them from being rolable entirely for now"): rollable: false, so it is
        // in no roster entry at all, and neither is chronos.
        assertTrue(roll.roster().stream().noneMatch(r -> r.enchantId().equals("expanded_quiver")
                || r.enchantId().equals("chronos")), roll.roster().toString());
        // 2026-12-11 (U1): + durability, the fifth quantity; a crossbow (465) and a wooden sword (59) both had it.
        // RESTATED 2026-12-20 (unbreakable gear, update 6): neither has it now, every weapon being unbreakable; a tool does.
        assertEquals(new EnchantRoll.Has(true, true, true, false, false),
                ShippedDurability.has(roll.weapons().find("boltor").orElseThrow()));
        assertEquals(new EnchantRoll.Has(false, false, true, false, false),   // ruling K: a sword has a wielder's hit
                ShippedDurability.has(roll.weapons().find("wooden_sword").orElseThrow()));
        // U1: the roster carries unbreaking's new requirement, and nothing else gained one.
        assertTrue(roll.roster().contains(new EnchantRoll.Rollable("unbreaking", null, EnchantRoll.Requires.DURABILITY)),
                roll.roster().toString());
        // RESTATED 2026-12-20 (Mending, update 6): + mending, requires: durability, as Unbreaking. 1 -> 2.
        assertTrue(roll.roster().contains(new EnchantRoll.Rollable("mending", null, EnchantRoll.Requires.DURABILITY)),
                roll.roster().toString());
        assertEquals(2, roll.roster().stream().filter(r -> r.requires() == EnchantRoll.Requires.DURABILITY).count(),
                "unbreaking and mending alone require durability");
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
        int at = items.indexOf("public static List<String> normalPoolFor(GearDefinition definition, boolean durable, AdapterContext adapters) {");
        assertTrue(at > 0, "normalPoolFor is not found");
        String body = items.substring(at, items.indexOf("\n    }\n", at));
        assertTrue(body.contains("EnchantRoll.normalPoolFor(has(definition, adapters.rideable()::rides, durable), gearClass, roster(adapters))"), body);
        int u = items.indexOf("public static List<String> uniquePoolFor(GearDefinition definition, boolean durable, AdapterContext adapters) {");
        assertTrue(u > 0, "uniquePoolFor is not found");
        String ubody = items.substring(u, items.indexOf("\n    }\n", u));
        assertTrue(ubody.contains("EnchantRoll.uniquePoolFor(definition.gearElement(), has(definition, adapters.rideable()::rides, durable), gearClass, roster(adapters))"),
                ubody);
        String cmd = Files.readString(Path.of("src/main/java/io/github/butterflysmp/rpg/paper/command/RpgCommand.java"),
                StandardCharsets.UTF_8).replace("\r", "");
        assertTrue(cmd.contains("io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.normalPoolFor(gear.gear(), io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.durable(held), adapters)"));
        assertTrue(cmd.contains("io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.uniquePoolFor(gear.gear(), io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.durable(held), adapters)"));
        assertTrue(cmd.contains("io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.weaponPoolFor(gear.gear(), io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.durable(held), adapters)"));
        assertTrue(cmd.contains(".then(Commands.literal(\"pool\")"));
        // And rollOnAcquire rolls with the SAME id and element accessors and the registry's cascade.
        assertTrue(items.contains("EnchantRoll.roll(slotZeroKey(definition), definition.gearElement(), has(definition, adapters.rideable()::rides, durable(item)), gearClass, roster(adapters),\n"
                + "                adapters.enchants().candidates(),"), "rollOnAcquire's roll call");
    }

    @Test
    void anUnknownRequirementIsRefusedByName() {
        var thrown = assertThrows(IllegalArgumentException.class, () -> EnchantLoader.requires("reloads", "x"));
        // RESTATED 2026-12-21 (Mark, update 7): the list gained direct_summon. RESTATED 2026-12-21 (Smelting Touch, update 7): the list of values gained mining_loot.
        assertTrue(thrown.getMessage().contains("reload, quiver, wielder_hit, ride, durability, mining_loot or direct_summon"), thrown.getMessage());
        assertEquals(EnchantRoll.Requires.MINING_LOOT, EnchantLoader.requires("mining_loot", "x"));   // F1, 2026-12-21
        assertEquals(EnchantRoll.Requires.MINING_LOOT, EnchantLoader.requires("Mining_Loot", "x"));
        assertEquals(EnchantRoll.Requires.NONE, EnchantLoader.requires(null, "x"));
        assertEquals(EnchantRoll.Requires.RELOAD, EnchantLoader.requires("Reload", "x"));
        assertEquals(EnchantRoll.Requires.QUIVER, EnchantLoader.requires("quiver", "x"));
        assertEquals(EnchantRoll.Requires.RIDE, EnchantLoader.requires("Ride", "x"));   // S2, Soul Bond, 2026-12-08
        assertEquals(EnchantRoll.Requires.DIRECT_SUMMON, EnchantLoader.requires("Direct_Summon", "x"));   // M5, Mark, 2026-12-21
    }

    /** U1 (2026-12-11): the loader accepts {@code durability}, spelled as its other values are, and refuses a misspelling. */
    @Test
    void theDurabilityRequirementLoads_andAMisspellingIsRefusedByName() {
        assertEquals(EnchantRoll.Requires.DURABILITY, EnchantLoader.requires("durability", "unbreaking"));
        assertEquals(EnchantRoll.Requires.DURABILITY, EnchantLoader.requires("Durability", "unbreaking"));
        for (String misspelt : new String[] {"durable", "durabilty", "max_durability", "durability_above_zero"}) {
            var thrown = assertThrows(IllegalArgumentException.class, () -> EnchantLoader.requires(misspelt, "unbreaking"));
            assertEquals("enchant 'unbreaking' declares requires: '" + misspelt
                    + "'; it must be reload, quiver, wielder_hit, ride, durability, mining_loot or direct_summon, or absent",   // RESTATED 2026-12-21 (Mark, update 7): + direct_summon. RESTATED 2026-12-21 (Smelting Touch, update 7): + mining_loot
                    thrown.getMessage());
        }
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
        int roll = body.indexOf("EnchantRoll.roll(slotZeroKey(definition), definition.gearElement(), has(definition, adapters.rideable()::rides, durable(item)), gearClass, roster(adapters),");   // the slot-0 key (E1, 2026-11-25; the id before), then the element, since 2026-11-23
        assertTrue(guard > 0 && roll > guard, "the already-rolled guard must come first: " + guard + " / " + roll);
        assertFalse(src.contains("Has.EVERY, gearClass"), "production never builds a class-only pool");
    }
}
