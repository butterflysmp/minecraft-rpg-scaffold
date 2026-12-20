package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE LADDER THROUGH A RE-MINT, AS BEHAVIOUR (amendments 1 and 2 to the armour piece, the seat, 2026-12-20).
 *
 * <p>No unit test here can build an ItemStack ({@code new ItemStack(...)} throws ExceptionInInitializerError without a
 * server; EXECUTED 2026-12-20). So the stamp, the due check and both carries are META-LEVEL functions, driven here over a
 * proxy {@code ItemMeta} whose {@code PersistentDataContainer} is a plain map ({@code AbilityAngerTest}'s pattern). The
 * defect this guards: an enchantable accessory was minted rolled and unstamped, and its re-mint dropped the stamp, so it
 * was due at every click and every login.
 *
 * <p>The two carries: the four gear kinds' shared {@code GearItems.carryEnchants} (weapon, shield, tool, armour, through
 * {@code carryInstanceData}), and the accessory's {@code AccessoryItems.carryLadder}. That each kind's remint REACHES its
 * carry is a source pin, at the end.
 */
class EnchantLadderCarryTest {

    private final Keys keys = new Keys((Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(),
            new Class<?>[]{Plugin.class}, (p, m, a) -> m.getName().equals("getName") || m.getName().equals("namespace") ? "rpg" : null));

    /** A meta whose container is a map: all the ladder touches. */
    private static ItemMeta meta() {
        Map<NamespacedKey, Object> pdc = new HashMap<>();
        PersistentDataContainer container = (PersistentDataContainer) Proxy.newProxyInstance(
                PersistentDataContainer.class.getClassLoader(), new Class<?>[]{PersistentDataContainer.class},
                (p, m, a) -> switch (m.getName()) {
                    case "set" -> { pdc.put((NamespacedKey) a[0], a[2]); yield null; }
                    case "get" -> pdc.get((NamespacedKey) a[0]);
                    case "remove" -> { pdc.remove((NamespacedKey) a[0]); yield null; }
                    case "has" -> pdc.containsKey((NamespacedKey) a[0]);
                    default -> null;
                });
        return (ItemMeta) Proxy.newProxyInstance(ItemMeta.class.getClassLoader(), new Class<?>[]{ItemMeta.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getPersistentDataContainer" -> container;
                    default -> m.getReturnType() == boolean.class ? false : null;
                });
    }

    private static final EnchantState SWORD = new EnchantState(List.of(
            new EnchantSlot(List.of(new EnchantCandidate("sharpness", 2)), 0), EnchantSlot.empty(),
            new EnchantSlot(List.of(new EnchantCandidate("unbreaking", 0)), EnchantSlot.NONE), EnchantSlot.empty()));

    /** A chestplate as rolled before update 6: Chronos III active in column 0. */
    private static final EnchantState CHRONOS_CHEST = new EnchantState(List.of(
            new EnchantSlot(List.of(new EnchantCandidate("chronos", 3)), 0), EnchantSlot.empty(),
            new EnchantSlot(List.of(new EnchantCandidate("protection", 2)), 0), EnchantSlot.empty()));

    private static final EnchantState FRESH = new EnchantState(List.of(
            new EnchantSlot(List.of(new EnchantCandidate("growth", 0)), EnchantSlot.NONE),
            new EnchantSlot(List.of(new EnchantCandidate("recovery", 0)), EnchantSlot.NONE),
            EnchantSlot.empty(), EnchantSlot.empty()));

    private static final List<AccessoryEnchant> DECLARED = List.of(new AccessoryEnchant("mana_bank", 1));

    private final AtomicInteger redraws = new AtomicInteger();

    /** What convertIfDue does to the meta, without the ItemStack: core's convert, then writeConverted. */
    private EnchantConversion.Result convert(ItemMeta m, boolean armour, AtomicInteger rolls) {
        EnchantConversion.Result r = EnchantConversion.convert(EnchantConversionItems.stepOf(m, keys),
                EnchantItems.read(m, keys), armour, () -> {
                    rolls.incrementAndGet();
                    return FRESH;
                });
        EnchantConversionItems.writeConverted(m, r, keys, x -> redraws.incrementAndGet());
        return r;
    }

    /** A minted enchantable accessory's meta: AccessoryItems.mint's two lines, the write and the stamp. */
    private ItemMeta mintedAccessory() {
        ItemMeta m = meta();
        EnchantItems.write(m, io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant.minted(DECLARED), keys);
        AccessoryItems.stampMinted(m, keys);
        return m;
    }

    // ---- THE FOUR GEAR KINDS: GearItems.carryEnchants ----

    /** (i) a new item (rolled, then stamped by rollOnAcquire) is not due. */
    @Test
    void gear_aNewItemIsNotDue() {
        ItemMeta m = meta();
        EnchantItems.write(m, SWORD, keys);
        EnchantConversionItems.stamp(m, EnchantConversion.CURRENT_STEP, keys);
        assertFalse(EnchantConversionItems.dueFor(m, true, keys));
        ItemMeta control = meta();
        EnchantItems.write(control, SWORD, keys);
        assertTrue(EnchantConversionItems.dueFor(control, true, keys), "the control: the same item unstamped is due");
    }

    /** (ii) an unstamped item is due once; after convert and the carry onto a fresh meta it is not. Absent stays absent. */
    @Test
    void gear_anUnstampedItemIsDueOnce_andTheCarryKeepsTheStamp() {
        ItemMeta old = meta();
        EnchantItems.write(old, SWORD, keys);
        assertTrue(EnchantConversionItems.dueFor(old, true, keys));
        assertFalse(EnchantConversionItems.dueFor(old, false, keys), "no player, not due");

        ItemMeta unconvertedCopy = meta();
        GearItems.carryEnchants(old, unconvertedCopy, keys);
        assertNull(unconvertedCopy.getPersistentDataContainer().get(keys.enchantStep,
                org.bukkit.persistence.PersistentDataType.INTEGER), "absent stays absent");
        assertTrue(EnchantConversionItems.dueFor(unconvertedCopy, true, keys), "so a re-mint before conversion is still due");

        EnchantConversion.Result r = convert(old, false, new AtomicInteger());
        assertFalse(r.changed(), "a weapon passes step 1 unchanged");
        ItemMeta fresh = meta();   // the four kinds' mint writes no stamp and no enchants: the carry brings them
        GearItems.carryEnchants(old, fresh, keys);
        assertEquals(EnchantConversion.CURRENT_STEP, EnchantConversionItems.stepOf(fresh, keys));
        assertFalse(EnchantConversionItems.dueFor(fresh, true, keys), "after convert + re-mint: not due");
        assertEquals(SWORD, EnchantItems.read(fresh, keys), "its enchants rode too");
        assertEquals(0, redraws.get(), "nothing changed, nothing redrawn");
    }

    /** (iii) armour: convert, re-mint (the carry), convert again: the second pays 0 and rolls nothing. */
    @Test
    void armour_convertRemintConvert_paysOnce_rollsOnce() {
        ItemMeta old = meta();
        EnchantItems.write(old, CHRONOS_CHEST, keys);
        AtomicInteger rolls = new AtomicInteger();
        EnchantConversion.Result first = convert(old, true, rolls);
        assertEquals(4182, first.refundPoints());
        assertTrue(first.changed());

        ItemMeta fresh = meta();
        GearItems.carryEnchants(old, fresh, keys);
        assertFalse(EnchantConversionItems.dueFor(fresh, true, keys), "not due after the re-mint");
        EnchantConversion.Result second = convert(fresh, true, rolls);
        assertEquals(0, second.refundPoints(), "the second pays nothing");
        assertEquals(List.of(), second.removed());
        assertEquals(1, rolls.get(), "and rolls nothing");
        assertEquals(first.state(), EnchantItems.read(fresh, keys), "the converted columns rode the re-mint");
        assertEquals(1, redraws.get(), "the changed write was redrawn, once (T9)");
    }

    // ---- THE ACCESSORY: AccessoryItems.stampMinted and carryLadder ----

    /** (i) a minted enchantable accessory is stamped, so it is not due. */
    @Test
    void accessory_aMintedOneIsNotDue() {
        ItemMeta m = mintedAccessory();
        assertTrue(EnchantItems.isRolled(m, keys), "the control: it IS rolled and readable, the condition the defect met");
        assertEquals(EnchantConversion.CURRENT_STEP, EnchantConversionItems.stepOf(m, keys));
        assertFalse(EnchantConversionItems.dueFor(m, true, keys));
        // Mutation: delete the stamp in stampMinted -> this reddens.
    }

    /**
     * (ii) an accessory a player already holds (minted before the stamp existed) is due once: step 1 changes nothing on it,
     * it is stamped, and after the re-mint (a fresh mint's enchants, then carryLadder) it is not due. An unstamped one
     * re-minted before converting is still due: the mint's own stamp is REMOVED by the carry.
     */
    @Test
    void accessory_anUnstampedOneIsDueOnce_andTheRemintKeepsTheStamp() {
        ItemMeta old = meta();
        EnchantItems.write(old, io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant.minted(DECLARED), keys);
        assertTrue(EnchantConversionItems.dueFor(old, true, keys), "the old accessory is due");

        ItemMeta remintedEarly = mintedAccessory();
        AccessoryItems.carryLadder(old, remintedEarly, keys);
        assertTrue(EnchantConversionItems.dueFor(remintedEarly, true, keys), "absent stays absent through the re-mint");

        EnchantConversion.Result r = convert(old, false, new AtomicInteger());
        assertFalse(r.changed(), "step 1 changes nothing on an accessory");
        assertFalse(r.logged(), "and logs nothing");

        ItemMeta fresh = mintedAccessory();                          // what remint's mint() does
        AccessoryItems.carryLadder(old, fresh, keys);                // then its carry
        assertEquals(EnchantConversion.CURRENT_STEP, EnchantConversionItems.stepOf(fresh, keys));
        assertFalse(EnchantConversionItems.dueFor(fresh, true, keys), "after convert + re-mint: not due, at any click");
        // The SET half: an item stamped by a LATER build (above CURRENT, so left alone, as core's aNewItemIsNeverConverted
        // pins) keeps that stamp through this build's re-mint, rather than taking the mint's CURRENT.
        ItemMeta later = mintedAccessory();
        EnchantConversionItems.stamp(later, EnchantConversion.CURRENT_STEP + 1, keys);
        ItemMeta laterRemint = mintedAccessory();
        AccessoryItems.carryLadder(later, laterRemint, keys);
        assertEquals(EnchantConversion.CURRENT_STEP + 1, EnchantConversionItems.stepOf(laterRemint, keys), "the old stamp rides");
        // Mutations: delete the carry's body -> "absent stays absent" reddens; delete only its set half -> the line above.
    }

    // ---- EACH KIND'S REMINT REACHES ITS CARRY: source pins ----

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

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
     * SOURCE PINS, AND THEIR LIMIT SAID PLAINLY: each reads that a kind's remint CALLS its carry, so DELETING the call
     * turns it red. A guard placed in front of the call (an {@code if (false)}) is NOT seen: the call's text is still
     * there. The first real reading of an accessory levelling at the table is the gate's.
     */
    @Test
    void eachKindsRemintReachesItsCarry() throws IOException {
        Map<String, String> kinds = Map.of(
                "WeaponItems.java", "public static ItemStack remint(ItemStack old, WeaponDefinition current, AdapterContext adapters)",
                "ShieldItems.java", "public static ItemStack remint(ItemStack old, ShieldDefinition current, AdapterContext adapters)",
                "ToolItems.java", "public static ItemStack remint(ItemStack old, ToolDefinition current, AdapterContext adapters)",
                "ArmorItems.java", "public static ItemStack remint(ItemStack old, ArmorDefinition current, AdapterContext adapters)");
        for (Map.Entry<String, String> k : kinds.entrySet()) {
            String remint = body(flat(Path.of("weapon", k.getKey())), k.getValue());
            assertEquals(1, count(remint, "GearItems.carryInstanceData(oldMeta, meta, adapters.keys()."), k.getKey());
        }
        String carry = body(flat(Path.of("weapon", "GearItems.java")), "public static void carryInstanceData(ItemMeta from, ItemMeta to,");
        assertEquals(1, count(carry, "carryEnchants(from, to, keys);"), "carryInstanceData reaches carryEnchants");

        String accessory = flat(Path.of("weapon", "AccessoryItems.java"));
        String remint = body(accessory, "public static ItemStack remint(ItemStack old, AccessoryDefinition current, AdapterContext adapters)");
        assertEquals(1, count(remint, "carryLadder(oldMeta, meta, adapters.keys());"), "the accessory's remint reaches carryLadder");
        String mint = body(accessory, "public static ItemStack mint(AccessoryDefinition accessory, AdapterContext adapters)");
        assertEquals(1, count(mint, "stampMinted(meta, keys);"), "the mint reaches the stamp");
        assertTrue(mint.indexOf("if (accessory.enchantable()) {") < mint.indexOf("stampMinted("), "in the enchantable branch");
        String conv = flat(Path.of("weapon", "EnchantConversionItems.java"));
        // RESTATED 2026-12-20 (unbreakable gear, update 6): the same write, now in a block beside step 2's item half.
        assertEquals(1, count(conv, "writeConverted(meta, result, keys, m -> GearItems.refreshLore(m, definition, adapters));"),
                "convertIfDue writes through writeConverted, with the real lore function as its redraw");
        assertEquals(1, count(conv, "clearWearAtStepTwo(meta, result, definition, materialMaximum);"),
                "and step 2's item half in the same meta edit");
        assertTrue(remint.indexOf("mint(current, adapters)") < remint.indexOf("carryLadder("),
                "the carry runs after the mint's stamp, which it replaces");
    }
}
