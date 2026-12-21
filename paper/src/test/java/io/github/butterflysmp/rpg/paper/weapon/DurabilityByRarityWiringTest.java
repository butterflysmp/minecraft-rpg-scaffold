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
 * THE WIRING OF DURABILITY BY RARITY (Ben, 2026-12-19: "We need to do a Durability Balance across all items"; "Keep the
 * same share of the bar"). No ItemStack can be built without a server, so the rules are executed as pure functions
 * ({@code DurabilityRescaleTest}, {@code DurabilityByRarityContentTest}) and their wiring is held here by a scan of the
 * source, comments stripped.
 */
class DurabilityByRarityWiringTest {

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

    /** Each of the four mints writes the rarity's maximum once, inside its meta edit, before its lore. */
    @Test
    void eachOfTheFourMintsWritesTheRaritysMaximumBeforeItsLore() throws IOException {
        String[][] mints = {
                {"WeaponItems.java", "public static ItemStack mint(WeaponDefinition weapon, AdapterContext adapters)", "weapon"},
                {"ToolItems.java", "public static ItemStack mint(ToolDefinition tool, AdapterContext adapters)", "tool"},
                {"ArmorItems.java", "public static ItemStack mint(ArmorDefinition armor, AdapterContext adapters)", "armor"},
                {"ShieldItems.java", "public static ItemStack mint(ShieldDefinition shield, AdapterContext adapters)", "shield"},
        };
        for (String[] m : mints) {
            String mint = body(flat(Path.of("weapon", m[0])), m[1]);
            String call = "GearItems.applyDurability(meta, " + m[2] + ", item.getType(), adapters.durability());";
            assertEquals(1, count(mint, call), m[0] + " writes it once: " + mint);
            int edit = mint.indexOf("item.editMeta(meta -> {");
            int lore = mint.indexOf("applyLore(meta, " + m[2] + ", adapters);");
            assertTrue(edit >= 0 && edit < mint.indexOf(call), m[0] + ": inside the meta edit");
            assertTrue(lore > mint.indexOf(call), m[0] + ": before the lore");
        }
        assertEquals(4, count(flat(Path.of("weapon", "WeaponItems.java")) + flat(Path.of("weapon", "ToolItems.java"))
                + flat(Path.of("weapon", "ArmorItems.java")) + flat(Path.of("weapon", "ShieldItems.java")),
                "GearItems.applyDurability("), "four writers");
        assertEquals(0, count(flat(Path.of("weapon", "AccessoryItems.java")), "applyDurability"),
                "an accessory has no durability and its mint writes none");
    }

    /** The write: the mint's maximum, then a damage of 0. */
    @Test
    void theWriteIsTheMaximumThenTheDamage() throws IOException {
        // RESTATED 2026-12-20 (unbreakable gear, update 6): the Material form reads the material's maximum and hands it to
        // the meta-level form, which makes unbreakable gear so first (UnbreakableMintTest drives it) and writes the rest.
        String outer = body(flat(Path.of("weapon", "GearItems.java")),
                "public static void applyDurability(ItemMeta meta, GearDefinition definition, Material material, DurabilityTable table)");
        assertEquals(1, count(outer, "applyDurability(meta, definition, material.getMaxDurability(), table);"), outer);
        String apply = body(flat(Path.of("weapon", "GearItems.java")),
                "public static void applyDurability(ItemMeta meta, GearDefinition definition, int materialMaximum, DurabilityTable table)");
        assertEquals(1, count(apply, "java.util.OptionalInt max = maximumAtMint(definition, materialMaximum, table);"), apply);
        assertTrue(apply.indexOf("makeUnbreakable(meta, materialMaximum);") >= 0
                && apply.indexOf("makeUnbreakable(meta, materialMaximum);") < apply.indexOf("maximumAtMint("), apply);
        int max = apply.indexOf("damageable.setMaxDamage(max.getAsInt());");
        assertTrue(max >= 0 && max < apply.indexOf("damageable.setDamage(0);"), apply);
    }

    /** The carry: the OLD item's own maximum first, else the OLD material's; the fresh one's; rescaled between them. */
    @Test
    void theCarryRescalesFromTheOldItemsMaximumOntoTheFreshOnes() throws IOException {
        String carry = body(flat(Path.of("weapon", "GearItems.java")),
                "public static void carryWear(ItemMeta from, Material fromMaterial, ItemMeta to, Material toMaterial)");
        assertEquals(1, count(carry, "java.util.OptionalInt newMax = WeaponDurability.maximum( "
                + "fresh.hasMaxDamage() ? fresh.getMaxDamage() : null, () -> toMaterial.getMaxDurability());"), carry);
        assertEquals(1, count(carry, "java.util.OptionalInt oldMax = WeaponDurability.maximum( "
                + "worn.hasMaxDamage() ? worn.getMaxDamage() : null, () -> fromMaterial.getMaxDurability());"), carry);
        assertEquals(1, count(carry,
                "fresh.setDamage(Durability.rescale(worn.getDamage(), oldMax.orElse(0), newMax.getAsInt()));"), carry);
        String instance = body(flat(Path.of("weapon", "GearItems.java")), "public static void carryInstanceData(");
        assertEquals(1, count(instance, "carryWear(from, fromMaterial, to, material);"), instance);
    }

    /** Every caller hands the carry the OLD stack's material: the four re-mints and the arrival. */
    @Test
    void everyCallerHandsTheCarryTheOldMaterial() throws IOException {
        for (String f : new String[] {"WeaponItems.java", "ToolItems.java", "ArmorItems.java", "ShieldItems.java"}) {
            String code = flat(Path.of("weapon", f));
            assertEquals(1, count(code, "adapters.keys(), old.getType(), fresh.getType());"), f);
            assertEquals(1, count(code, "GearItems.carryInstanceData("), f);
        }
        String arrival = flat(Path.of("weapon", "ArrivalConverter.java"));
        assertEquals(1, count(arrival, "GearItems.carryWear(old, plain.getType(), meta, minted.getType())"), arrival);
    }

    /** The table is loaded once at enable and handed to the mints through the context; the two readers print maxOf's. */
    @Test
    void theTableIsLoadedOnceAndHandedOn_andTheTwoReadersPrintMaxOf() throws IOException {
        String plugin = flat(Path.of("RpgPlugin.java"));
        assertEquals(1, count(plugin, "this.durability = new io.github.butterflysmp.rpg.paper.content.DurabilityLoader(getLogger())"
                + " .load(new File(contentDir, \"durability.yml\"), () -> getResource(CONTENT_PREFIX + \"durability.yml\"));"),
                "loaded once, with the jar's own copy as the fallback (amendment 2, A2)");
        assertEquals(1, count(plugin, "private static final String CONTENT_PREFIX = \"content/\";"),
                "the jar's copy is the resource content/durability.yml");
        // 2026-12-19: the anvil's repair table (content/repair.yml) rides in the next argument, after this one.
        assertEquals(1, count(plugin, "nameplates::tracing, durability, repairs);"), "handed to the context");
        assertEquals(0, count(flat(Path.of("listener", "RpgListeners.java")), "result.getType().getMaxDurability()"));
        assertEquals(1, count(flat(Path.of("listener", "RpgListeners.java")),
                "\" wear=\" + wear + \"/\" + io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.maxOf(result).orElse(0)"));
        String drivers = flat(Path.of("selftest", "SelfTestDrivers.java"));
        assertEquals(0, count(drivers, "item.getType().getMaxDurability()"));
        assertEquals(1, count(drivers, "+ \"/\" + io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.maxOf(item).orElse(0);"));
    }
}
