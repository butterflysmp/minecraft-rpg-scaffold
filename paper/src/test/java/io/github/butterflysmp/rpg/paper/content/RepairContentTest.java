package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.anvil.AnvilRepair;
import io.github.butterflysmp.rpg.core.anvil.RepairSide;
import io.github.butterflysmp.rpg.core.anvil.RepairStack;
import io.github.butterflysmp.rpg.core.anvil.RepairTable;
import io.github.butterflysmp.rpg.core.anvil.RepairVerdict;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code content/repair.yml} AND ITS STRICT LOADER, EXECUTED OVER ALL SHIPPED CONTENT (Ben, 2026-12-19: "Yes, add
 * repair"; "The item's own material"). Every row pinned against the normal game's repair ingredients, READ from the 26.3
 * server jar's item tags on 2026-12-19, and the four SEAT PLACEHOLDERS of 2026-12-19; every durable shipped item resolves
 * to a material; every refusal caused on a file this test writes, and read by its message.
 */
class RepairContentTest {

    /** {@code #minecraft:planks}, READ 2026-12-19 from the 26.3 server jar's {@code data/minecraft/tags/item/planks.json}. */
    static final List<String> PLANKS = List.of("oak_planks", "spruce_planks", "birch_planks", "jungle_planks",
            "acacia_planks", "dark_oak_planks", "pale_oak_planks", "crimson_planks", "warped_planks", "mangrove_planks",
            "bamboo_planks", "cherry_planks", "poplar_planks");

    /**
     * Every row, as it must read. The VANILLA rows are the jar's tags, READ 2026-12-19: {@code wooden_tool_materials}
     * ({@code #minecraft:planks}), {@code stone_tool_materials}, {@code copper/iron/gold/diamond/netherite_tool_materials},
     * {@code repairs_leather/chain/iron/gold/copper/diamond/netherite_armor}; the shield's planks as the seat READ it.
     */
    static final Map<String, List<String>> FAMILIES = new LinkedHashMap<>();
    static final Map<String, List<String>> ITEMS = new LinkedHashMap<>();

    static {
        FAMILIES.put("wooden_", PLANKS);
        FAMILIES.put("stone_", List.of("cobblestone", "blackstone", "cobbled_deepslate"));
        FAMILIES.put("copper_", List.of("copper_ingot"));
        FAMILIES.put("iron_", List.of("iron_ingot"));
        FAMILIES.put("golden_", List.of("gold_ingot"));
        FAMILIES.put("diamond_", List.of("diamond"));
        FAMILIES.put("netherite_", List.of("netherite_ingot"));
        FAMILIES.put("leather_", List.of("leather"));
        FAMILIES.put("chainmail_", List.of("iron_ingot"));
        ITEMS.put("shield", PLANKS);
        // THE FOUR SEAT PLACEHOLDERS, 2026-12-19, OPEN FOR BEN: the normal game names no repair ingredient for these.
        ITEMS.put("bow", List.of("string"));
        ITEMS.put("crossbow", List.of("string"));
        ITEMS.put("stick", List.of("string"));
        ITEMS.put("shears", List.of("iron_ingot"));
        ITEMS.put("elytra", List.of("phantom_membrane"));   // 2026-12-19 (the elytra, E7): BEN, and VANILLA too
    }

    @TempDir
    Path dir;

    private final List<String> lines = new ArrayList<>();

    private Logger log() {
        Logger log = Logger.getLogger("RepairContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getLevel() + " " + r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    /**
     * The production predicate, as RpgPlugin passes it ({@code SmithingLoader}'s: {@code Material.matchMaterial(name) !=
     * null}). {@code Material.isItem()} is not asked: EXECUTED, it reads the registry and throws without a server.
     */
    private static boolean isItem(String id) {
        return Material.matchMaterial(id) != null;
    }

    private static final Path SHIPPED = Path.of("src", "main", "resources", "content", "repair.yml");

    private RepairTable shipped() {
        return new RepairLoader(log(), RepairContentTest::isItem).load(SHIPPED.toFile(), () -> null);
    }

    // ------------------------------------------------------------------ the shipped rows

    @Test
    void theShippedRowsAreTheNormalGamesAndTheFourPlaceholders_exactly() {
        RepairTable t = shipped();
        assertEquals(FAMILIES, t.families(), "the families, in file order");
        assertEquals(ITEMS, t.items(), "the item rows, in file order");
        assertEquals(List.of("INFO Loaded repair: 9 families, 6 items, 24 materials"), lines);
    }

    /** Every row's line in the file says which it is: VANILLA, or SEAT PLACEHOLDER. Read off the file's own text. */
    @Test
    void everyRowSaysWhetherItIsTheNormalGamesOrAPlaceholder() throws IOException {
        List<String> text = Files.readAllLines(SHIPPED, StandardCharsets.UTF_8);
        int rows = 0;
        for (String line : text) {
            String trimmed = line.trim();
            if (!line.startsWith("  ") || trimmed.startsWith("#")) continue;
            rows++;
            String name = trimmed.substring(0, trimmed.indexOf(':'));
            boolean placeholder = List.of("bow", "crossbow", "stick", "shears").contains(name);
            assertTrue(line.contains(placeholder ? "# SEAT PLACEHOLDER 2026-12-19, OPEN FOR BEN" : "# VANILLA"),
                    name + ": " + line);
        }
        assertEquals(15, rows, "CONTROL: every row of both kinds was read (RESTATED 2026-12-19: + elytra, 14 -> 15)");
    }

    /**
     * EXECUTED OVER ALL SHIPPED CONTENT: every durable shipped item (the 98 of {@code DurabilityByRarityContentTest}, RESTATED 2026-12-19 from 94 (+ the four voidren pieces))
     * resolves to at least one material, and is READY with it when worn; every row is asked by at least one durable item,
     * so no row exists for an item that is not durable.
     */
    @Test
    void everyDurableShippedItemResolvesToAMaterial_andEveryRowIsUsed() {
        RepairTable t = shipped();
        int durable = 0;
        int notDurable = 0;
        TreeSet<String> rowsUsed = new TreeSet<>();
        TreeMap<String, Integer> byRow = new TreeMap<>();
        for (GearDefinition g : gear()) {
            String material = g.material().toLowerCase(Locale.ROOT);
            int max = ShippedDurability.maxOf(g);
            if (max <= 0) {
                notDurable++;
                // A non-durable item is never asked for a material: the decision refuses it first, whatever is held.
                for (String m : t.allMaterials()) {
                    assertInstanceOf(RepairVerdict.NotDurable.class,
                            AnvilRepair.evaluate(RepairSide.NOT_DURABLE, new RepairStack.Held(m, 64)), g.id());
                }
                continue;
            }
            durable++;
            List<String> with = t.materialsFor(material);
            System.out.println("REPAIR " + g.id() + " " + material + " " + g.rarity() + " max " + max + " -> " + with);
            assertFalse(with.isEmpty(), g.id() + " (" + material + ") must be repaired by something");
            String row = t.items().containsKey(material) ? material
                    : t.families().keySet().stream().filter(material::startsWith).findFirst().orElseThrow() + "*";
            rowsUsed.add(row);
            byRow.merge(row, 1, Integer::sum);
            // Each of its materials repairs it from broken, in four.
            for (String m : with) {
                RepairVerdict.Ready r = assertInstanceOf(RepairVerdict.Ready.class,
                        AnvilRepair.evaluate(new RepairSide.Durable(max, max - 1, with), new RepairStack.Held(m, 64)),
                        g.id() + " with " + m);
                assertEquals(4, r.used(), g.id());
                assertEquals(0, r.damageAfter(), g.id());
            }
        }
        System.out.println("REPAIR COUNTS durable=" + durable + " not=" + notDurable + " rows=" + byRow);
        // RESTATED 2026-12-20 (unbreakable gear, update 6; Ben: "Make every weapon and armor item that uses durability
        // unbreakable. This does not include tools and the elytra"): 99 -> 30 durable (the tools and the elytra), 23 -> 92.
        assertEquals(30, durable, "the durable shipped items, executed (DurabilityByRarityContentTest's 30; RESTATED 2026-12-19: 98 -> 99, + the elytra; RESTATED 2026-12-19: 94 -> 98, + the four voidren pieces)");
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): unbreakable, so no durability: 93 -> 94
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): unbreakable, so no durability: 94 -> 95
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): a stick, so no durability: 95 -> 96
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): a nautilus shell, so no durability: 96 -> 97
        assertEquals(97, notDurable, "and the 97 with none");   // RESTATED 2026-12-22: + beehive, no durability: 92 -> 93. RESTATED 2026-12-19: - voidren_eye (deleted), no durability: 24 -> 23
        TreeSet<String> allRows = new TreeSet<>(t.items().keySet());
        t.families().keySet().forEach(f -> allRows.add(f + "*"));
        // RESTATED 2026-12-20 (unbreakable gear): six rows name only gear that is unbreakable now. They are KEPT (CC's call,
        // the smallest true change): the anvil does not re-mint what is placed in it, so a piece minted before update 6 and
        // not yet converted (one that sat in a chest) still has its bar, and these rows still repair it until it is.
        TreeSet<String> keptForOldItems = new TreeSet<>(List.of("bow", "chainmail_*", "crossbow", "leather_*", "shield", "stick"));
        TreeSet<String> expected = new TreeSet<>(allRows);
        expected.removeAll(keptForOldItems);
        assertEquals(expected, rowsUsed, "every other row is asked by at least one DURABLE shipped item");
        assertTrue(allRows.containsAll(keptForOldItems), "CONTROL: the six kept rows are in the shipped file");
        // U3 (2026-12-20): a tool and the elytra repair exactly as before, each from broken in four (the loop above).
        assertTrue(rowsUsed.contains("elytra") && rowsUsed.contains("iron_*") && rowsUsed.contains("shears"), rowsUsed.toString());
    }

    /**
     * B: no repair material is an item of ours or one our arrival conversion claims. A claim is a gear's craft result or
     * an upgrade result's material (core's ArrivalClaims), and every one of those is some shipped gear's material or craft
     * result, so this covers them; an accessory's material too.
     */
    @Test
    void b_noRepairMaterialIsAnItemOfOursOrAClaimedOne() {
        RepairTable t = shipped();
        TreeSet<String> ours = new TreeSet<>();
        for (GearDefinition g : gear()) {
            ours.add(g.material().toLowerCase(Locale.ROOT));
            g.craftResult().ifPresent(c -> ours.add(c.toLowerCase(Locale.ROOT)));
        }
        assertTrue(ours.contains("iron_sword") && ours.contains("bow") && ours.contains("stick"),
                "CONTROL: the set holds known gear materials, so an empty intersection means something");
        for (String m : t.allMaterials()) {
            assertFalse(ours.contains(m), m + " is a material or craft result of our gear");
        }
    }

    /** The six maxima core's grid runs over are the shipped table's, so that grid is the shipped one. */
    @Test
    void theCoreGridsSixMaximaAreTheShippedTable() {
        List<Integer> shipped = new ArrayList<>();
        for (Rarity r : Rarity.values()) shipped.add(ShippedDurability.TABLE.maximumOf(r));
        assertEquals(List.of(596, 988, 1365, 2051, 3862, 5680), shipped);
    }

    // ------------------------------------------------------------------ the refusals, each caused

    private String refusal(String yaml) throws IOException {
        File f = dir.resolve("repair-" + System.nanoTime() + ".yml").toFile();
        Files.writeString(f.toPath(), yaml, StandardCharsets.UTF_8);
        lines.clear();
        Supplier<InputStream> jar = () -> {
            try {
                return Files.newInputStream(SHIPPED);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        };
        RepairTable t = new RepairLoader(log(), RepairContentTest::isItem).load(f, jar);
        assertEquals(FAMILIES, t.families(), "a refused file falls back to the jar's copy");
        assertEquals(2, lines.size(), String.valueOf(lines));
        assertEquals("INFO Loaded repair from the jar's own copy: 9 families, 6 items, 24 materials", lines.get(1));
        return lines.get(0);
    }

    @Test
    void everyRefusalIsCausedAndReadByItsText() throws IOException {
        String ok = "families:\n  iron_*: [iron_ingot]\nitems:\n  bow: [string]\n";
        assertEquals(List.of("iron_ingot"),
                new RepairLoader(log(), RepairContentTest::isItem).load(write(ok), () -> null).materialsFor("iron_sword"),
                "CONTROL: the minimal good file loads");

        assertEquals("SEVERE Refusing content/repair.yml: unknown key 'extra'; the only keys are 'families' and 'items'."
                        + " The repair materials built into this jar are used instead, until the file is fixed.",
                refusal(ok + "extra: 1\n"));
        assertTrue(refusal("items:\n  bow: [string]\n").contains("'families' is missing"));
        assertTrue(refusal("families:\n  iron_*: [iron_ingot]\n").contains("'items' is missing"));
        assertTrue(refusal("families:\n  iron: [iron_ingot]\nitems:\n  bow: [string]\n")
                .contains("the family 'iron' must end in '_*'"));
        assertTrue(refusal("families:\n  iron_*: [iron_ingot]\nitems:\n  bow*: [string]\n")
                .contains("the item row 'bow*' names one base item"));
        assertTrue(refusal("families:\n  iron_*: iron_ingot\nitems:\n  bow: [string]\n")
                .contains("'iron_*' must be a list of items"));
        assertTrue(refusal("families:\n  iron_*: [not_an_item_at_all]\nitems:\n  bow: [string]\n")
                .contains("'iron_*' lists 'not_an_item_at_all', which is not an item"));
        assertTrue(refusal("families:\n  iron_*: [5]\nitems:\n  bow: [string]\n")
                .contains("'iron_*' lists '5', which is not an item id"));
        assertTrue(refusal("families:\n  iron_*: []\nitems:\n  bow: [string]\n")
                .contains("'iron_*' names no item that repairs it"));
        assertTrue(refusal("families:\n  iron_*: [iron_ingot, iron_ingot]\nitems:\n  bow: [string]\n")
                .contains("names 'iron_ingot' twice"));
        assertTrue(refusal("families:\n  iron_*: [iron_ingot]\n  iron_*: [gold_ingot]\nitems:\n  bow: [string]\n")
                .contains("'iron_*' is named twice"));
        assertTrue(refusal("families:\n  iron_*: [iron_ingot]\n  \"iron_*\": [gold_ingot]\nitems:\n  bow: [string]\n")
                .contains("is named twice"), "a quoted spelling of the same key is the same key");
        assertTrue(refusal("families:\n  iron_*: [iron_ingot]\n  iron_horse_*: [leather]\nitems:\n  bow: [string]\n")
                .contains("overlap"));
        assertTrue(refusal("families: [\n").contains("it does not parse"));
        assertTrue(refusal("families:\n  Iron_*: [iron_ingot]\nitems:\n  bow: [string]\n")
                .contains("lower-case id"));
    }

    @Test
    void anAbsentFileFallsBack_andARefusedJarCopyThrows() throws IOException {
        lines.clear();
        RepairTable t = new RepairLoader(log(), RepairContentTest::isItem).load(dir.resolve("absent.yml").toFile(),
                () -> new ByteArrayInputStream("families:\n  iron_*: [iron_ingot]\nitems:\n  bow: [string]\n"
                        .getBytes(StandardCharsets.UTF_8)));
        assertEquals(List.of("iron_ingot"), t.materialsFor("iron_axe"));
        assertTrue(lines.get(0).startsWith("SEVERE Refusing content/repair.yml: the file is absent."), lines.get(0));

        lines.clear();
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> new RepairLoader(log(), RepairContentTest::isItem).load(dir.resolve("absent.yml").toFile(),
                        () -> new ByteArrayInputStream("nope: 1\n".getBytes(StandardCharsets.UTF_8))));
        assertTrue(e.getMessage().startsWith("Refusing the jar's own content/repair.yml: unknown key 'nope'"),
                e.getMessage());
        IllegalStateException none = assertThrows(IllegalStateException.class,
                () -> new RepairLoader(log(), RepairContentTest::isItem).load(dir.resolve("absent.yml").toFile(), () -> null));
        assertTrue(none.getMessage().contains("the jar holds no copy"), none.getMessage());
    }

    private File write(String yaml) throws IOException {
        File f = dir.resolve("ok-" + System.nanoTime() + ".yml").toFile();
        Files.writeString(f.toPath(), yaml, StandardCharsets.UTF_8);
        return f;
    }

    // ------------------------------------------------------------------ the shipped gear, as DurabilityByRarityContentTest loads it

    private static List<GearDefinition> gear() {
        Logger q = Logger.getLogger("RepairContentTest-gear-" + System.nanoTime());
        q.setUseParentHandlers(false);
        File c = Path.of("src", "main", "resources", "content").toFile();
        var elements = new ElementLoader(q).loadAll(new File(c, "elements"));
        var w = new WeaponLoader(q).loadAll(new File(c, "weapons"));
        EnchantRegistry enchants = EnchantLoader.withWeapons(q, id -> elements.find(id).isPresent(), w::find, true)
                .loadAll(new File(c, "enchants"));
        List<GearDefinition> gear = new ArrayList<>();
        gear.addAll(w.all());
        gear.addAll(new ShieldLoader(q).loadAll(new File(c, "shields")).all());
        gear.addAll(new ArmorLoader(q).loadAll(new File(c, "armor")).all());
        gear.addAll(new ToolLoader(q).loadAll(new File(c, "tools")).all());
        gear.addAll(new AccessoryLoader(q, 100.0, enchants::find, true).loadAll(new File(c, "accessories"), id -> false).all());
        return gear;
    }
}
