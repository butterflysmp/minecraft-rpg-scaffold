package io.github.butterflysmp.rpg.paper.weapon;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * U2 (the seat's brief, 2026-12-11): EVERY ROUTE THAT OFFERS AN ENCHANT ASKS THE DURABILITY FACT, read from the source.
 *
 * <h2>WHAT THIS PROVES, AND WHAT IT DOES NOT</h2>
 *
 * It is a SOURCE SCAN, in the shape of {@code SoulBondWiringTest} and {@code AnvilWiringSignatureTest}: it proves every
 * route PASSES the item's durability, written as {@link EnchantRollItems#durable} of the item, and that no route builds a
 * pool any other way. It never proves the server's material answers as {@code ShippedDurability} does: only a boot calls
 * {@code Material.getMaxDurability()} (it throws headless, and there is no MockBukkit), so that joint is UNGUARDABLE, NOT
 * UNGUARDED here. The RULE is core's ({@code EnchantRollDurabilityTest}); the shipped pools are
 * {@code UnbreakingDurabilityContentTest}'s.
 *
 * <h2>THE ROUTES (E1, docs/accounts/playtest-reads.md)</h2>
 *
 * The only places a candidate is OFFERED are the roll at acquisition ({@code rollOnAcquire}: {@code /rpg give}, a craft,
 * a vanilla item converted on arrival) and the three dev pool reads plus the dev tally ({@code /rpg enchant pool},
 * {@code rollstats}), which print what the roll would offer. {@code /rpg enchant candidate} sets an enchant by hand and is
 * NOT narrowed (U2): it never builds a pool.
 */
class EnchantRollDurabilityWiringTest {

    private static final Path PAPER = Path.of("src", "main", "java", "io", "github", "butterflysmp", "rpg", "paper");

    /** The file's code: comment lines dropped, and every run of whitespace made one space (SoulBondWiringTest's). */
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

    /** The roll at acquisition reads the durability of THE ITEM IT ROLLS, and nothing else. */
    @Test
    void theRollAtAcquisitionAsksTheRolledItemsDurability() throws IOException {
        String items = flat(Path.of("weapon", "EnchantRollItems.java"));
        String roll = body(items, "public static void rollOnAcquire(ItemStack item, GearDefinition definition, AdapterContext adapters)");
        assertEquals(1, count(roll, "has(definition, adapters.rideable()::rides, durable(item))"), roll);
        assertEquals(1, count(roll, "has("), "and no second has() in the roll: " + roll);
    }

    /** The three dev pool reads and the tally take the fact as a parameter and pass it on; nothing passes a literal. */
    @Test
    void theDevPoolReadsAndTheTallyPassTheFactTheyAreGiven() throws IOException {
        String items = flat(Path.of("weapon", "EnchantRollItems.java"));
        for (String head : List.of(
                "public static List<String> normalPoolFor(GearDefinition definition, boolean durable, AdapterContext adapters)",
                "public static List<String> uniquePoolFor(GearDefinition definition, boolean durable, AdapterContext adapters)",
                "public static List<String> weaponPoolFor(GearDefinition definition, boolean durable, AdapterContext adapters)")) {
            String b = body(items, head);
            assertEquals(1, count(b, "has(definition, adapters.rideable()::rides, durable)"), b);
        }
        String stats = body(items, "public static List<String> rollStats(GearDefinition definition, boolean durable, AdapterContext adapters, int n)");
        assertEquals(1, count(stats, "has(definition, adapters.rideable()::rides, durable)"), stats);
        // Every has() call in the file, counted: 1 (the roll) + 3 (the pool reads) + 1 (the tally), and its own declaration.
        // RESTATED 2026-12-20 (update 6, the conversion ladder): + freshRoll, the roll a conversion step takes its columns
        // from, which passes durable(item) exactly as rollOnAcquire does (5 -> 6).
        // RESTATED 2026-12-20 (unbreakable gear, update 6): + poolForColumn, the pool step 2 of the conversion draws a
        // replacement from, which passes the fact it is given (6 -> 7).
        assertEquals(7, count(items, "has(definition, adapters.rideable()::rides, "), "seven calls");
        assertEquals(1, count(body(items, "public static List<String> poolForColumn(int column, GearDefinition definition, boolean durable, AdapterContext adapters)"),
                "has(definition, adapters.rideable()::rides, durable)"), "poolForColumn passes the fact it is given");
        assertEquals(2, count(items, "has(definition, adapters.rideable()::rides, durable(item))"), "rollOnAcquire and freshRoll");
        assertEquals(0, count(items, "::rides, true)") + count(items, "::rides, false)"), "no call passes a literal");
    }

    /** /rpg enchant pool and rollstats pass the HELD item's durability: the item the player is asking about. */
    @Test
    void theDevCommandAsksTheHeldItem() throws IOException {
        String cmd = flat(Path.of("command", "RpgCommand.java"));
        for (String read : List.of("normalPoolFor", "uniquePoolFor", "weaponPoolFor")) {
            assertEquals(1, count(cmd, "EnchantRollItems." + read
                    + "(gear.gear(), io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.durable(held), adapters)"), read);
        }
        assertEquals(1, count(cmd, "EnchantRollItems.rollStats(gear.gear(), "
                + "io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems.durable(held), adapters, level)"));
    }

    /** THE FACT, as production reads it: the item's own material, through core's Durability.isDurable, null not durable. */
    @Test
    void theFactIsTheItemsMaterialMaximumThroughCoresOneFunction() throws IOException {
        String items = flat(Path.of("weapon", "EnchantRollItems.java"));
        String durable = body(items, "public static boolean durable(ItemStack item)");
        // RESTATED 2026-12-12 (the seat's W3): was "Durability.isDurable(item.getType().getMaxDurability())", the
        // material's alone. Now WeaponDurability.maxOf, the stack's own maximum first (a slingshot's) and the material's
        // second, the one read the wear and the broken gate make.
        assertEquals(1, count(durable, "return item != null && WeaponDurability.maxOf(item).isPresent();"), durable);
        String maxOf = body(flat(Path.of("weapon", "WeaponDurability.java")), "public static OptionalInt maxOf(ItemStack item)");
        // RESTATED 2026-12-20 (unbreakable gear, update 6): maxOf answers none for a stack marked unbreakable, through the
        // three-argument maximum (UnbreakableMintTest executes it).
        assertEquals(1, count(maxOf, "return maximum(meta != null && meta.isUnbreakable(), own, () -> item.getType().getMaxDurability());"), maxOf);
        String has = body(items, "public static EnchantRoll.Has has(GearDefinition definition, java.util.function.Predicate<String> rides, boolean durable)");
        // RESTATED 2026-12-20 (unbreakable gear, update 6; Ben: "Remove unbreaking from the pool of common enchants for non
        // tools"): the fifth quantity is the fact AND the gear not being unbreakable (UnbreakableGearPoolsContentTest).
        assertEquals(1, count(has, "boolean durability = durable && !GearItems.unbreakable(definition);"), has);
        assertEquals(1, count(has, "rides.test(weapon.id()), durability, false, weapon.hasDirectedSummon());"), "a weapon's fifth quantity is the fact: " + has);   // RESTATED 2026-12-21 (Mark, update 7): + no mining loot, + the directed summon (M5)
        assertEquals(1, count(has, "return new EnchantRoll.Has(false, false, false, false, durability);"),
                "armour, shields and tools carry the fact too, never NOTHING: " + has);
    }

    /** NO OTHER ROUTE: outside EnchantRollItems, no main source builds a roll or a pool itself. */
    @Test
    void noOtherMainSourceBuildsAPool() throws IOException {
        int outside = 0;
        StringBuilder where = new StringBuilder();
        try (var files = Files.walk(PAPER)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                if (p.getFileName().toString().equals("EnchantRollItems.java")) continue;
                String code = flat(PAPER.relativize(p));
                for (String needle : List.of("EnchantRoll.roll(", "EnchantRoll.normalPoolFor(", "EnchantRoll.uniquePoolFor(",
                        "EnchantRoll.weaponPoolFor(", "EnchantRoll.poolForSlot(", "new EnchantRoll.Has(", "EnchantRoll.Has.")) {
                    int n = count(code, needle);
                    if (n > 0) {
                        outside += n;
                        where.append(p.getFileName()).append(':').append(needle).append(' ');
                    }
                }
            }
        }
        assertEquals(0, outside, where.toString());
        // The positive control: the walk found EnchantRollItems' own calls, so a silent walk cannot pass.
        assertTrue(count(flat(Path.of("weapon", "EnchantRollItems.java")), "EnchantRoll.roll(") >= 2, "the walk's control");
    }

    /** The three acquisition routes pass the item they just minted, which is the item the player receives. */
    @Test
    void theThreeAcquisitionRoutesPassTheMintedItem() throws IOException {
        assertEquals(1, count(flat(Path.of("command", "RpgCommand.java")),
                "ItemStack item = GearItems.mint(definition, adapters); EnchantRollItems.rollOnAcquire(item, definition, adapters);"));
        assertEquals(1, count(flat(Path.of("menu", "InventoryCraft.java")),
                "ItemStack minted = GearItems.mint(definition, adapters); EnchantRollItems.rollOnAcquire(minted, definition, adapters);"));
        String arrival = flat(Path.of("weapon", "ArrivalConverter.java"));
        assertEquals(1, count(arrival, "ItemStack minted = GearItems.mint(weapon, adapters);"));
        assertEquals(1, count(arrival, "EnchantRollItems.rollOnAcquire(minted, weapon, adapters);"));
    }
}
