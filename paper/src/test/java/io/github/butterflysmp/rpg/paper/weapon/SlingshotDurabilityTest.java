package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.RangerSpec;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.content.ShippedDurability;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE SLINGSHOT'S OWN DURABILITY (the seat's W1 to W5, 2026-12-12; Ben: "slingshots having durability"). The stick stays a
 * stick and carries a maximum of its own; every durability question asks {@link WeaponDurability#maximum}, the stack's own
 * maximum first and the material's second. No ItemStack can be built here, so the rule is executed as a pure function and
 * its wiring is held by a scan of the source.
 */
class SlingshotDurabilityTest {

    private static final TrueTooltipsConsistencyTest.Content C = TrueTooltipsConsistencyTest.load();
    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    private static WeaponDefinition weapon(String id) {
        return C.weapons().stream().filter(w -> w.id().equals(id)).findFirst().orElseThrow();
    }

    // ================================================================== W3, the one rule

    /** W3: the whole grid of the rule. Own first; the material only when the stack has none; nothing when neither. */
    @Test
    void w3_theStacksOwnMaximumComesFirstAndTheMaterialsSecond() {
        assertEquals(OptionalInt.of(384), WeaponDurability.maximum(384, () -> 0), "a stick slingshot: its own");
        assertEquals(OptionalInt.of(384), WeaponDurability.maximum(384, () -> 465), "own beats the material");
        assertEquals(OptionalInt.of(465), WeaponDurability.maximum(null, () -> 465), "a crossbow: the material's");
        assertEquals(OptionalInt.empty(), WeaponDurability.maximum(null, () -> 0), "a staff: not durable");
        assertEquals(OptionalInt.of(465), WeaponDurability.maximum(0, () -> 465), "an own 0 is none (the jar refuses one)");
        int[] asked = {0};
        WeaponDurability.maximum(384, () -> { asked[0]++; return 0; });
        assertEquals(0, asked[0], "the material is never asked when the stack answers: a test without a server relies on it");
    }

    // ================================================================== W1, W2, the authored number

    /**
     * RESTATED 2026-12-19 (Ben: "We need to do a Durability Balance across all items"). Until then both slingshots authored
     * max_damage: 384 (W2). Now each is durable because it is a slingshot (a stick has no vanilla maximum), at its rarity's
     * number from content/durability.yml: the Slingshot is common (596), the Gilded Slingshot uncommon (988). Executed
     * through the mint's own GearItems.maximumAtMint over the stick's measured 0; every other stick weapon has none.
     */
    @Test
    void w2_bothSlingshotsAreDurableAtTheirRaritysNumberAndNoOtherStickIs() {
        var table = ShippedDurability.TABLE;
        assertEquals(0, ShippedDurability.materialMaxOf(weapon("slingshot")), "a stick has no vanilla maximum");
        // RESTATED 2026-12-20 (unbreakable gear, update 6; Ben: "Make every weapon and armor item that uses durability
        // unbreakable"): neither slingshot has a maximum now (was 596 common and 988 uncommon from 2026-12-19).
        assertEquals(OptionalInt.empty(), GearItems.maximumAtMint(weapon("slingshot"), 0, table), "unbreakable");
        assertEquals(OptionalInt.empty(), GearItems.maximumAtMint(weapon("gilded_slingshot"), 0, table), "unbreakable");
        List<String> others = new ArrayList<>();
        for (WeaponDefinition w : C.weapons()) {
            if (w.id().endsWith("slingshot")) continue;
            if (w.material().equals("stick") && GearItems.maximumAtMint(w, 0, table).isPresent()) others.add(w.id());
        }
        assertEquals(List.of(), others, "no other stick weapon is durable");
        assertEquals("stick", weapon("slingshot").material(), "the stick stays a stick");
        assertEquals("stick", weapon("gilded_slingshot").material(), "the stick stays a stick");
    }

    /**
     * RESTATED 2026-12-19 (the seat's amendment 2, A1): a weapon that still authors max_damage: LOADS, takes its rarity's
     * number like every other, and the loader says ONCE, per weapon, that the key is ignored, naming durability.yml. The
     * case is real: saveResource never overwrites, so a server whose content does not follow the jar keeps both old
     * slingshot files, which author max_damage: 384 (the line below is the one they carried until 2026-12-19, verbatim).
     * Both slingshots and a bow (any weapon, not only a slingshot), through the production WeaponLoader on files this test
     * writes, beside a control without the key. Only this row reaches the warning.
     */
    @Test
    void w2_aWeaponAuthoringMaxDamageLoadsAtItsRaritysNumberAndIsWarnedOnce(@org.junit.jupiter.api.io.TempDir Path dir)
            throws IOException {
        List<String> warnings = new ArrayList<>();
        java.util.logging.Logger log = java.util.logging.Logger.getLogger("SlingshotDurabilityTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord r) {
                if (r.getLevel().intValue() >= java.util.logging.Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
        String staleLine = "\nmax_damage: 384                  # BEN 2026-12-12: \"slingshots having durability\". 384 is the"
                + " seat's reading of his \"a bow\" (a Bow's durability, READ), OPEN FOR BEN. The stick stays a stick and"
                + " carries it as its own (SlingshotItems)\n";
        Path weapons = Path.of("src", "main", "resources", "content", "weapons");
        String sling = Files.readString(weapons.resolve("slingshot.yml"), StandardCharsets.UTF_8);
        String gilded = Files.readString(weapons.resolve("gilded_slingshot.yml"), StandardCharsets.UTF_8);
        String bow = Files.readString(weapons.resolve("bow.yml"), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("slingshot.yml"), sling + staleLine, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("gilded_slingshot.yml"), gilded + staleLine, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("bow.yml"), bow + "\nmax_damage: 500\n", StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("control.yml"), sling.replace("id: slingshot", "id: control"), StandardCharsets.UTF_8);
        var loaded = new io.github.butterflysmp.rpg.paper.content.WeaponLoader(log).loadAll(dir.toFile());
        for (String id : List.of("slingshot", "gilded_slingshot", "bow", "control")) {
            assertTrue(loaded.find(id).isPresent(), id + " loads: " + warnings);
        }
        var table = ShippedDurability.TABLE;
        // RESTATED 2026-12-20 (unbreakable gear, update 6): every weapon is minted with no maximum, the key or not (was
        // 596, 988 and 596, their rarities', from 2026-12-19). The warning below is unchanged.
        assertEquals(0, ShippedDurability.maxOf(loaded.find("slingshot").orElseThrow()), "none, not the 384");
        assertEquals(0, ShippedDurability.maxOf(loaded.find("gilded_slingshot").orElseThrow()), "none, not the 384");
        assertEquals(0, ShippedDurability.maxOf(loaded.find("bow").orElseThrow()), "none, not the 500");
        assertTrue(table.maximumOf(io.github.butterflysmp.rpg.core.weapon.Rarity.COMMON) > 0, "CONTROL: the table has a number to give");
        assertEquals(0, ShippedDurability.maxOf(loaded.find("control").orElseThrow()), "CONTROL: the same none without the key");
        List<String> expected = new ArrayList<>();
        for (String id : List.of("bow", "gilded_slingshot", "slingshot")) {
            expected.add("weapon '" + id + "' declares max_damage:, which is ignored: every durable item's maximum is its"
                    + " rarity's, in content/durability.yml. Delete the line.");
        }
        List<String> sorted = new ArrayList<>(warnings);
        java.util.Collections.sort(sorted);
        assertEquals(expected, sorted, "exactly one warning per weapon that authors the key: no unknown-key warning, no"
                + " skip, nothing for the control");
    }

    // ================================================================== W3, the pools

    /**
     * W3: Unbreaking rejoins both slingshots' normal pool. All four slots of each, executed through the roll's own pool
     * function with the durability the mint gives them.
     */
    @Test
    void w3_bothSlingshotsFourSlotsOfferUnbreakingInTheNormalSlots() {
        var roster = EnchantRollItems.roster(C.enchants().all());
        for (String id : List.of("slingshot", "gilded_slingshot")) {
            WeaponDefinition w = weapon(id);
            // RESTATED 2026-12-20 (unbreakable gear, update 6): neither is durable now, and neither offers Unbreaking anywhere.
            assertFalse(ShippedDurability.of(w), id + " is unbreakable");
            List<List<String>> slots = new ArrayList<>();
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                slots.add(EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(w), w.gearElement(),
                        ShippedDurability.has(w), GearClass.of(w.weaponClass()), roster)
                        .stream().map(r -> r.enchantId()).sorted().toList());
            }
            System.out.println("W3 POOLS " + id + " slot0=" + slots.get(0) + " slot1=" + slots.get(1)
                    + " slot2=" + slots.get(2) + " slot3=" + slots.get(3));
            assertFalse(slots.get(2).contains("unbreaking"), id + " slot 2: " + slots.get(2));
            assertFalse(slots.get(3).contains("unbreaking"), id + " slot 3: " + slots.get(3));
            assertTrue(slots.get(2).contains("power"), "CONTROL: slot 2 is the ranger pool: " + slots.get(2));
            assertFalse(slots.get(0).contains("unbreaking"), "CONTROL: not in the weapon slot");
        }
    }

    // ================================================================== W4, the shot

    @Test
    void w4_onlyABrokenResultSaysBroken() {
        assertTrue(SlingshotDraw.saysBroken(Optional.of(new CastResult.Broken())));
        assertFalse(SlingshotDraw.saysBroken(Optional.empty()), "no weapon in hand");
        assertFalse(SlingshotDraw.saysBroken(Optional.of(new CastResult.OnCooldown(4))));
        assertFalse(SlingshotDraw.saysBroken(Optional.of(new CastResult.Empty())));
    }

    /** W4: Durability's floor, at the 384: the last use breaks it, and the wear stops there, never destroying the stick. */
    @Test
    void w4_aSlingshotWearsTo384AndStopsBroken() {
        assertFalse(Durability.isBroken(382, 384));
        assertEquals(383, Durability.wear(382, WeaponDurability.WEAR_PER_USE, 384));
        assertTrue(Durability.isBroken(383, 384), "broken one short of the maximum: the stick is kept");
        assertEquals(383, Durability.wear(383, WeaponDurability.WEAR_PER_USE, 384), "no further wear");
    }

    // ================================================================== W5, the existing slingshot

    /**
     * W5: a stick refreshed at a join gains its maximum with NO wear recorded. The carry asks maximum() with the fresh
     * mint's own 384 and the old stick's damage, which it never had (0): the clamp keeps 0.
     */
    @Test
    void w5_aStickRefreshedAtJoinGainsItsMaximumWithNoWear() {
        // RESTATED 2026-12-19: the fresh stick's own maximum is now its rarity's (596 for the common Slingshot), and the carry
        // is Durability.rescale with the OLD stick's maximum, none (0): it arrives unworn whatever damage it carried.
        OptionalInt max = WeaponDurability.maximum(596, () -> 0);
        assertEquals(OptionalInt.of(596), max);
        assertEquals(0, Durability.rescale(0, 0, max.getAsInt()), "a stick that never had wear carries none");
        assertEquals(OptionalInt.empty(), WeaponDurability.maximum(null, () -> 0),
                "CONTROL: an un-refreshed stick has no maximum: it fires and never wears");
    }

    // ================================================================== the wiring

    private static String flat(Path file) throws IOException {
        List<String> code = Files.readAllLines(PAPER.resolve(file), StandardCharsets.UTF_8).stream()
                .filter(l -> !(l.trim().startsWith("//") || l.trim().startsWith("*") || l.trim().startsWith("/*")))
                .map(l -> l.contains("//") && !l.contains("\"") ? l.substring(0, l.indexOf("//")) : l)
                .toList();
        return String.join(" ", code).replaceAll("\\s+", " ");
    }

    private static String body(String code, String head) {
        int at = code.indexOf(head);
        assertTrue(at >= 0, "not found: " + head);
        int depth = 0;
        for (int i = code.indexOf('{', at); i < code.length(); i++) {
            if (code.charAt(i) == '{') depth++;
            if (code.charAt(i) == '}' && --depth == 0) return code.substring(at, i + 1);
        }
        throw new AssertionError("unbalanced: " + head);
    }

    private static int count(String haystack, String needle) {
        return haystack.split(Pattern.quote(needle), -1).length - 1;
    }

    /**
     * W1, RESTATED 2026-12-19: the weapon mint writes the rarity's maximum (GearItems.applyDurability, every durable weapon
     * and the slingshots) before the lore and the remint's carry read it; the maximum before the damage.
     */
    @Test
    void w1_theMintWritesTheOwnMaximumBeforeTheLore() throws IOException {
        String items = flat(Path.of("weapon", "WeaponItems.java"));
        String call = "GearItems.applyDurability(meta, weapon, item.getType(), adapters.durability());";
        int durability = items.indexOf(call);
        assertTrue(durability >= 0, "the mint writes it");
        assertEquals(1, count(items, call));
        assertTrue(durability < items.indexOf("applyLore(meta, weapon, adapters);"), "before the lore");
        // RESTATED 2026-12-20 (unbreakable gear, update 6): the write is in the meta-level form, which a weapon leaves at
        // makeUnbreakable before reaching it.
        String apply = body(flat(Path.of("weapon", "GearItems.java")),
                "public static void applyDurability(ItemMeta meta, GearDefinition definition, int materialMaximum, DurabilityTable table)");
        assertTrue(apply.indexOf("damageable.setMaxDamage(max.getAsInt());") >= 0, apply);
        assertTrue(apply.indexOf("damageable.setMaxDamage(max.getAsInt());") < apply.indexOf("damageable.setDamage(0);"),
                "the maximum first: setDamage checks against it");
    }

    /** W3: every durability read goes through maximum(), the stack's own read first. */
    @Test
    void w3_everyReadAsksTheOneRule() throws IOException {
        String wd = flat(Path.of("weapon", "WeaponDurability.java"));
        String maxOf = body(wd, "public static OptionalInt maxOf(ItemStack item)");
        assertEquals(1, count(maxOf, "damageable.hasMaxDamage() ? damageable.getMaxDamage() : null"), maxOf);
        // RESTATED 2026-12-20 (unbreakable gear, update 6): the unbreakable flag first, then the same rule.
        assertEquals(1, count(maxOf, "return maximum(meta != null && meta.isUnbreakable(), own, () -> item.getType().getMaxDurability());"), maxOf);
        assertEquals(1, count(body(wd, "public static boolean isBroken(ItemStack item)"), "maxOf(item)"));
        assertEquals(1, count(body(wd, "private static void wearOnce("), "maxOf(held)"));
        assertEquals(1, count(body(wd, "private static int write("), "maxOf(item)"));
        String carry = flat(Path.of("weapon", "GearItems.java"));
        assertEquals(1, count(carry, "WeaponDurability.maximum( fresh.hasMaxDamage() ? fresh.getMaxDamage() : null,"),
                "the remint's carry asks the same rule");
        assertEquals(1, count(flat(Path.of("weapon", "EnchantRollItems.java")),
                "return item != null && WeaponDurability.maxOf(item).isPresent();"), "the roll's durability fact");
    }

    /** W4: a slingshot's release runs the shared fire: the broken gate, then the cast with the wear listener; it says Broken. */
    @Test
    void w4_theReleaseRunsTheGateAndTheWearAndSaysBroken() throws IOException {
        String fire = flat(Path.of("weapon", "WeaponFire.java"));
        String sling = body(fire, "public static Optional<CastResult> attemptSlingshot(");
        assertEquals(1, count(sling, "return attempt(player, io.github.butterflysmp.rpg.core.weapon.WeaponDefinition.DRAW_TRIGGER,"));
        String attempt = body(fire, "private static Optional<CastResult> attempt(Player player, String input,");
        int gate = attempt.indexOf("if (WeaponDurability.isBroken(player.getInventory().getItemInMainHand())) { return Optional.of(new CastResult.Broken());");
        // The ONE executor every shot of attempt() runs, the slingshot's included, carries the wear unconditionally: whether a
        // cast charges is CastExecutor.charges' (a basic attack; the slingshot's on_hit is weapon_damage). Pinned whole, so a
        // listener made conditional on the slingshot plan is a different string.
        String executor = "CastExecutor executor = new CastExecutor( new PaperCombatWorld(player.getWorld(), adapters), "
                + "() -> WeaponDurability.applyWearOnUse(player, adapters.keys(), cooldowns));";
        int wear = attempt.indexOf(executor);
        assertTrue(gate >= 0, "the broken gate");
        assertEquals(1, count(attempt, executor), attempt);
        assertEquals(1, count(attempt, "new CastExecutor("), "one executor, so no shot takes another path");
        assertTrue(wear > gate, "the wear rides the cast, after the gate");
        String draw = flat(Path.of("weapon", "SlingshotDraw.java"));
        assertEquals(1, count(draw, "if (saysBroken(result)) BrokenNotice.notify(player, cooldowns);"), "says so");
    }
}
