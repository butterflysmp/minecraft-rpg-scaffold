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

    @Test
    void w2_bothSlingshotsAuthor384AndNoOtherWeaponAuthorsAny() {
        assertEquals(OptionalInt.of(384), SlingshotItems.maxDamageOf(weapon("slingshot")));
        assertEquals(OptionalInt.of(384), SlingshotItems.maxDamageOf(weapon("gilded_slingshot")));
        List<String> others = new ArrayList<>();
        for (WeaponDefinition w : C.weapons()) {
            if (w.id().endsWith("slingshot")) continue;
            if (SlingshotItems.maxDamageOf(w).isPresent()) others.add(w.id());
        }
        assertEquals(List.of(), others, "no other weapon has an own maximum");
        assertEquals("stick", weapon("slingshot").material(), "the stick stays a stick");
        assertEquals("stick", weapon("gilded_slingshot").material(), "the stick stays a stick");
    }

    /** W2: a weapon that is not a slingshot may not author it, and says so. Only this row reaches the refusal. */
    @Test
    void w2_aBowAuthoringMaxDamageIsRefusedByName() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new RangerSpec(io.github.butterflysmp.rpg.core.weapon.RangerType.BOW, Optional.empty(), 20, false, 0,
                        Optional.empty(), 384));
        assertTrue(e.getMessage().contains("max_damage is a slingshot's"), e.getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> new RangerSpec(io.github.butterflysmp.rpg.core.weapon.RangerType.SLINGSHOT, Optional.empty(), 0, false,
                        12, Optional.empty(), -1), "a negative is refused");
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
            assertTrue(ShippedDurability.of(w), id + " is durable");
            List<List<String>> slots = new ArrayList<>();
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                slots.add(EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(w), w.gearElement(),
                        ShippedDurability.has(w), GearClass.of(w.weaponClass()), roster)
                        .stream().map(r -> r.enchantId()).sorted().toList());
            }
            System.out.println("W3 POOLS " + id + " slot0=" + slots.get(0) + " slot1=" + slots.get(1)
                    + " slot2=" + slots.get(2) + " slot3=" + slots.get(3));
            assertTrue(slots.get(2).contains("unbreaking"), id + " slot 2: " + slots.get(2));
            assertTrue(slots.get(3).contains("unbreaking"), id + " slot 3: " + slots.get(3));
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
        OptionalInt max = WeaponDurability.maximum(384, () -> 0);
        assertEquals(OptionalInt.of(384), max);
        assertEquals(0, Durability.clamp(0, max.getAsInt()), "a stick that never had wear carries none");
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

    /** W1: the mint writes the own maximum onto every weapon it mints, before the lore and the remint's carry read it. */
    @Test
    void w1_theMintWritesTheOwnMaximumBeforeTheLore() throws IOException {
        String items = flat(Path.of("weapon", "WeaponItems.java"));
        int durability = items.indexOf("SlingshotItems.applyDurability(meta, weapon);");
        assertTrue(durability >= 0, "the mint writes it");
        assertEquals(1, count(items, "SlingshotItems.applyDurability(meta, weapon);"));
        assertTrue(durability < items.indexOf("applyLore(meta, weapon, adapters);"), "before the lore");
        String apply = body(flat(Path.of("weapon", "SlingshotItems.java")),
                "public static void applyDurability(org.bukkit.inventory.meta.ItemMeta meta, WeaponDefinition weapon)");
        assertTrue(apply.indexOf("damageable.setMaxDamage(max.getAsInt());") < apply.indexOf("damageable.setDamage(0);"),
                "the maximum first: setDamage checks against it");
    }

    /** W3: every durability read goes through maximum(), the stack's own read first. */
    @Test
    void w3_everyReadAsksTheOneRule() throws IOException {
        String wd = flat(Path.of("weapon", "WeaponDurability.java"));
        String maxOf = body(wd, "public static OptionalInt maxOf(ItemStack item)");
        assertEquals(1, count(maxOf, "damageable.hasMaxDamage() ? damageable.getMaxDamage() : null"), maxOf);
        assertEquals(1, count(maxOf, "return maximum(own, () -> item.getType().getMaxDurability());"), maxOf);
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
