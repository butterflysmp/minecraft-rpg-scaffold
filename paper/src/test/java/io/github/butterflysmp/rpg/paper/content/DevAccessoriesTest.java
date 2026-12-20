package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.AccessoryRegistry;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SIX ACCESSORIES MARKED AS DEV ITEMS, SLATED FOR DELETION (the seat's brief of 2026-11-30, D1 to D4; Ben, verbatim:
 * "First I'd like to mark the following accessories as dev items and slated for deletion: Keen Charm, Ward Charm, Mending
 * Charm, Brawler's Guantlet, Fletcher's Quiver, and Sage's Scroll."). Each test names the ruling it holds.
 */
class DevAccessoriesTest {

    private static final double MANA = 100.0;
    private static final File SHIPPED = new File("src/main/resources/content/accessories");

    /** The six Ben named, by their unchanged ids (D1: THE IDS DO NOT CHANGE), sorted as the loader sorts files. */
    static final List<String> THE_SIX = List.of("brawlers_gauntlet", "fletchers_quiver", "keen_charm", "mending_charm",
            "sages_scroll", "ward_charm");
    /** The three NOT marked (D4: untouched). */
    static final List<String> THE_THREE = List.of("blink_tome", "healing_tome", "mana_necklace");

    /** Every shipped accessory NOT marked dev: the three, and the Clump of Gold (2026-12-12: now the Piglin Belt, id still clump_of_gold) since G4 (2026-11-30). */
    static Set<String> theNonDev() {
        java.util.Set<String> s = new java.util.HashSet<>(THE_THREE);
        s.add("clump_of_gold");
        return Set.copyOf(s);
    }

    @TempDir
    Path dir;

    private final List<String> lines = new ArrayList<>();

    private Logger capturing() {
        Logger l = Logger.getLogger("DevAccessoriesTest-" + System.nanoTime());
        l.setUseParentHandlers(false);
        l.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getLevel() + " " + r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return l;
    }

    private AccessoryLoader shippedLoader(boolean devServer) {
        EnchantRegistry enchants = ManaNecklaceContentTest.shippedEnchants();
        return new AccessoryLoader(capturing(), MANA, enchants::find, devServer);
    }

    // --- D1: the mark is declared in the file ---------------------------------------------------------------------

    /** D1: each of the six declares the mark, each of the three does not; read on a dev server, where all nine load. */
    @Test
    void d1_theSixDeclareTheMark_theThreeDoNot() {
        AccessoryRegistry all = shippedLoader(true).loadAll(SHIPPED, id -> false);
        assertEquals(10, all.size(), lines.toString());   // nine, + the Clump of Gold (G4, 2026-11-30)
        for (String id : THE_SIX) assertTrue(all.find(id).orElseThrow().devItem(), id + " declares dev_item: true");
        for (String id : THE_THREE) assertFalse(all.find(id).orElseThrow().devItem(), id + " is not a dev item");
    }

    /** D1: "with a dated comment quoting Ben", in each of the six files, beside the declaration. */
    @Test
    void d1_eachOfTheSixCarriesTheDatedQuote() throws IOException {
        for (String id : THE_SIX) {
            String text = Files.readString(SHIPPED.toPath().resolve(id + ".yml"), StandardCharsets.UTF_8);
            assertTrue(text.contains("2026-11-30"), id + ": the date");
            assertTrue(text.contains("\"First I'd like to mark the following accessories as dev items and slated for"),
                    id + ": Ben's words, verbatim");
            assertTrue(text.contains("\ndev_item: true"), id + ": the declaration, at the top level");
        }
        for (String id : THE_THREE) {
            String text = Files.readString(SHIPPED.toPath().resolve(id + ".yml"), StandardCharsets.UTF_8);
            assertFalse(text.contains("dev_item"), id + " is untouched");
        }
    }

    /** D1: the key is a boolean; anything else refuses the file by name, as a non-number modifier does. */
    @Test
    void d1_aDevItemThatIsNotABooleanIsRefusedByName() throws IOException {
        Files.writeString(dir.resolve("odd.yml"), "display_name: \"X\"\nrarity: uncommon\nmaterial: echo_shard\n"
                + "slot: accessory\nmodifiers:\n  defense: 3\ndev_item: maybe\n", StandardCharsets.UTF_8);
        AccessoryRegistry r = new AccessoryLoader(capturing(), MANA, id -> Optional.empty(), true)
                .loadAll(dir.toFile(), id -> false);
        assertTrue(r.find("odd").isEmpty(), "refused");
        assertTrue(lines.stream().anyMatch(l -> l.contains("'odd'") && l.contains("dev_item") && l.contains("true or false")),
                lines.toString());
    }

    // --- D2: dev servers only ---------------------------------------------------------------------------------------

    /**
     * D2, OFF A DEV SERVER: the six are not loaded, and ONE line names them, at INFO, in the dev enchants' shape. The
     * three load. This is the line R0 cannot read, since no gate boots off a dev server.
     */
    @Test
    void d2_offADevServer_theSixAreNotLoaded_andOneLineNamesThem() {
        AccessoryLoader loader = shippedLoader(false);
        AccessoryRegistry r = loader.loadAll(SHIPPED, id -> false);
        assertEquals(theNonDev(), Set.copyOf(r.all().stream().map(AccessoryDefinition::id).toList()),
                "only the three load; log: " + lines);
        assertEquals(List.of("INFO Dev-only accessories not loaded (not a dev server): [brawlers_gauntlet,"
                + " fletchers_quiver, keen_charm, mending_charm, sages_scroll, ward_charm]"), lines, "exactly one line");
        assertEquals(Set.copyOf(THE_SIX), loader.devItems(), "the loader still knows which ids are dev items");
    }

    /** D2, ON A DEV SERVER: all nine load (R0c's "9 accessories"), and no dev-only line is printed. */
    @Test
    void d2_onADevServer_allNineLoad_andNothingIsSaid() {
        AccessoryLoader loader = shippedLoader(true);
        AccessoryRegistry r = loader.loadAll(SHIPPED, id -> false);
        assertEquals(10, r.size());   // nine, + the Clump of Gold (G4, 2026-11-30)
        assertEquals(List.of(), lines, "no line on a dev server");
        assertEquals(Set.copyOf(THE_SIX), loader.devItems());
    }

    // --- D3: not obtainable by play -----------------------------------------------------------------------------------

    private static final String TABLE = """
            default:
              tiers:
                - rarity: uncommon
                  chance: 1.0
            sources:
              a_chest:
                pools:
                  uncommon: [boltor, keen_charm]
            """;

    private Map<String, LootContent> loot(String yaml, boolean devServer, Optional<Rarity> keenCharmRarity)
            throws IOException {
        Files.writeString(dir.resolve("t.yml"), yaml, StandardCharsets.UTF_8);
        return new LootLoader(capturing(), id -> id.equals("boltor") ? Optional.of(Rarity.UNCOMMON)
                : id.equals("keen_charm") ? keenCharmRarity : Optional.empty(), devServer, Set.copyOf(THE_SIX)::contains)
                .loadAll(dir.toFile());
    }

    /**
     * D3: a loot table naming a dev item is refused WHOLE, BY NAME: on a dev server, where the item IS loaded (so the
     * unknown-item refusal cannot fire), and off one, where it is not (so the refusal must say "dev item", not "unknown").
     */
    @Test
    void d3_aLootTableNamingADevItemIsRefusedByName_onAndOffADevServer() throws IOException {
        for (boolean devServer : new boolean[] {true, false}) {
            lines.clear();
            Optional<Rarity> rarity = devServer ? Optional.of(Rarity.UNCOMMON) : Optional.empty();
            assertTrue(loot(TABLE, devServer, rarity).isEmpty(), "refused whole, dev=" + devServer);
            assertEquals(1, lines.size(), lines.toString());
            assertTrue(lines.get(0).contains("'keen_charm'") && lines.get(0).contains("dev item"), lines.get(0));
        }
        // The control: the same table without it loads, so the refusal above is the dev item's and nothing else's.
        lines.clear();
        assertEquals(1, loot(TABLE.replace(", keen_charm", ""), true, Optional.of(Rarity.UNCOMMON)).size(), lines.toString());
    }

    /** D3: a DEV source may not name one either ("any loot table"); checked on a dev server, the only place it loads. */
    @Test
    void d3_aDevSourceNamingADevItemIsRefusedToo() throws IOException {
        String yaml = TABLE.replace(", keen_charm", "") + """
                dev_sources:
                  dev_try:
                    pools:
                      uncommon: [keen_charm]
                """;
        assertTrue(loot(yaml, true, Optional.of(Rarity.UNCOMMON)).isEmpty(), lines.toString());
        assertTrue(lines.get(0).contains("'keen_charm'") && lines.get(0).contains("dev item"), lines.get(0));
    }

    /** D3: the SHIPPED table loads on a dev server against the shipped accessories' own dev marks: none of the six in it. */
    @Test
    void d3_theShippedLootTableNamesNoneOfTheSix() throws IOException {
        AccessoryLoader accessories = shippedLoader(true);
        AccessoryRegistry r = accessories.loadAll(SHIPPED, id -> false);
        Files.copy(Path.of("src/main/resources/content/loot/cascade.yml"), dir.resolve("cascade.yml"));
        Map<String, Rarity> weapons = new java.util.HashMap<>();
        for (var w : new WeaponLoader(capturing()).loadAll(new File("src/main/resources/content/weapons")).all()) {
            weapons.put(w.id(), w.rarity());
        }
        lines.clear();
        Map<String, LootContent> got = new LootLoader(capturing(), id -> Optional.ofNullable(weapons.get(id))
                .or(() -> r.find(id).map(AccessoryDefinition::rarity)), true, accessories.devItems()::contains)
                .loadAll(dir.toFile());
        assertTrue(got.containsKey("cascade"), "the shipped table loads on a dev server: " + lines);
        for (List<String> pool : got.get("cascade").sources().get("dev_example_not_a_drop").pools().values()) {
            for (String id : THE_SIX) assertFalse(pool.contains(id), id + " is in a pool");
        }
    }

    // --- D4: what he sees ------------------------------------------------------------------------------------------------

    private static String text(Component c) {
        return c instanceof TextComponent t ? t.content() : c.toString();
    }

    /** D4: each of the six gains ONE last line, "Dev item", dark grey, not italic; every line above it is unchanged. */
    @Test
    void d4_eachOfTheSixEndsWithTheDevItemLine_andIsOtherwiseUnchanged() {
        AccessoryRegistry all = shippedLoader(true).loadAll(SHIPPED, id -> false);
        for (String id : THE_SIX) {
            AccessoryDefinition marked = all.find(id).orElseThrow();
            List<Component> lore = AccessoryLore.build(marked);
            Component last = lore.get(lore.size() - 1);
            assertEquals("Dev item", text(last), id);
            assertEquals(NamedTextColor.DARK_GRAY, last.color(), id + ": dark grey");
            assertEquals(TextDecoration.State.FALSE, last.decoration(TextDecoration.ITALIC), id + ": not italic");
            AccessoryDefinition unmarked = new AccessoryDefinition(marked.id(), marked.displayName(), marked.rarity(),
                    marked.material(), marked.slot(), marked.accessoryClass(), marked.type(), marked.modifiers(),
                    marked.flavor(), marked.enchants(), false);
            assertEquals(AccessoryLore.build(unmarked), lore.subList(0, lore.size() - 1),
                    id + ": everything above the new line is the unmarked tooltip, byte for byte");
        }
    }

    /** D4: the three carry no such line: the two tomes by the plain build, the necklace by its enchant build. */
    @Test
    void d4_theThreeCarryNoDevItemLine() {
        EnchantRegistry enchants = ManaNecklaceContentTest.shippedEnchants();
        AccessoryRegistry all = new AccessoryLoader(capturing(), MANA, enchants::find, true).loadAll(SHIPPED, id -> false);
        for (String id : List.of("blink_tome", "healing_tome")) {
            assertTrue(AccessoryLore.build(all.find(id).orElseThrow()).stream().noneMatch(c -> text(c).equals("Dev item")), id);
        }
        AccessoryDefinition n = all.find("mana_necklace").orElseThrow();
        List<Component> necklace = AccessoryLore.build(n, GuaranteedEnchant.minted(n.enchants().get(0)), enchants);
        assertFalse(necklace.isEmpty());
        assertTrue(necklace.stream().noneMatch(c -> text(c).equals("Dev item")), "the Mana Necklace: no such line");
    }
}
