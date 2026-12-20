package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.accessory.AccessorySlotKind;
import io.github.butterflysmp.rpg.core.accessory.AccessoryStat;
import io.github.butterflysmp.rpg.core.accessory.AccessoryType;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.AccessoryRegistry;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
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
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The accessory schema, and whether the SHIPPED roster satisfies it. The headline loads the real
 * {@code content/accessories} out of the resources tree, so a typo in a shipped file reddens here
 * rather than arriving as a short count in a boot log -- and asserts every RULED number, because the
 * roster's values are Ben's (RULINGS Q2), not the author's to drift.
 */
class AccessoryLoaderTest {

    private static final double MANA = 100.0;

    @TempDir
    Path dir;

    private final List<String> warnings = new ArrayList<>();

    private Logger capturing() {
        Logger logger = Logger.getLogger("AccessoryLoaderTest-" + System.nanoTime());
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        return logger;
    }

    private AccessoryRegistry load(String id, String yaml) throws IOException {
        Files.writeString(dir.resolve(id + ".yml"), yaml, StandardCharsets.UTF_8);
        return new AccessoryLoader(capturing(), MANA).loadAll(dir.toFile(), taken -> false);
    }

    private static final String UNIVERSAL = "display_name: \"X\"\nrarity: uncommon\nmaterial: echo_shard\n"
            + "slot: accessory\n";

    private void assertRefused(AccessoryRegistry registry, String id, String because) {
        assertTrue(registry.find(id).isEmpty(), id + " must not load");
        assertTrue(warnings.stream().anyMatch(w -> w.contains(because)),
                "refused for the stated reason '" + because + "'; got " + warnings);
    }

    // --- the shipped roster -------------------------------------------------------------------

    @Test
    void theShippedRosterLoads_allEight_withTheRuledNumbers() {
        File shipped = new File("src/main/resources/content/accessories");
        assertTrue(shipped.isDirectory(), "expected " + shipped.getAbsolutePath());
        // WITH THE SHIPPED ENCHANTS since the Mana Necklace (2026-11-30, E1): its declared mana_bank must be a loaded enchant.
        EnchantRegistry enchants = ManaNecklaceContentTest.shippedEnchants();
        AccessoryRegistry registry = new AccessoryLoader(capturing(), MANA, enchants::find).loadAll(shipped, id -> false);

        // ZERO IS A DEFECT; and NINE is the ruled roster (Q2 six, the Healing Tome and the Blink Tome, Ben 2026-11-26; the
        // Mana Necklace, Ben 2026-11-30, pinned in ManaNecklaceContentTest), so a skipped file is a short count. The six
        // load UNCHANGED (H1): each is pinned below exactly as before, and none has a behaviour.
        assertEquals(10, registry.size(), "the ruled roster is ten (+ the Clump of Gold, G4); warnings: " + warnings);
        assertTrue(warnings.isEmpty(), "no shipped file may warn: " + warnings);

        assertUniversal(registry, "ward_charm", "Ward Charm", Map.of(AccessoryStat.DEFENSE, 3.0));
        assertUniversal(registry, "keen_charm", "Keen Charm", Map.of(AccessoryStat.CRIT_CHANCE, 0.05));
        assertUniversal(registry, "mending_charm", "Mending Charm", Map.of(AccessoryStat.HEALTH_REGEN, 0.1));

        assertClassItem(registry, "brawlers_gauntlet", "Brawler's Gauntlet", WeaponClass.MELEE,
                AccessoryType.GAUNTLET, "netherite_scrap", Map.of(AccessoryStat.CLASS_DAMAGE, 3.0,
                        AccessoryStat.CRIT_DAMAGE, 0.25, AccessoryStat.MAX_MANA, -10.0));
        assertClassItem(registry, "fletchers_quiver", "Fletcher's Quiver", WeaponClass.RANGER,
                AccessoryType.QUIVER, "shulker_shell", Map.of(AccessoryStat.CLASS_DAMAGE, 3.0,
                        AccessoryStat.CRIT_CHANCE, 0.05, AccessoryStat.HEALTH_REGEN, -0.04));
        assertClassItem(registry, "sages_scroll", "Sage's Scroll", WeaponClass.MAGE,
                AccessoryType.SCROLL, "prismarine_crystals", Map.of(AccessoryStat.CLASS_DAMAGE, 3.0,
                        AccessoryStat.MAX_MANA, 20.0, AccessoryStat.CRIT_CHANCE, -0.03));

        // THE HEALING TOME, every field Ben ruled (2026-11-26) and the seat's placeholders, from the shipped file.
        AccessoryDefinition tome = registry.find("healing_tome").orElseThrow(() -> new AssertionError("the tome did not load"));
        assertEquals("Healing Tome", tome.displayName());
        assertEquals(Rarity.RARE, tome.rarity());
        assertEquals("book", tome.material());
        assertEquals(AccessorySlotKind.ARTIFACT, tome.slot());
        assertEquals(WeaponClass.MAGE, tome.accessoryClass());
        assertEquals(AccessoryType.TOME, tome.type());
        assertEquals(Map.of(), tome.modifiers(), "Ben: it's only the healing pulse");
        assertEquals(List.of(), tome.flavor());
        // 2026-12-01 (the seat's T6): Radiant Pulse and its three modifiers are its enchants.
        assertEquals(List.of(new io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant("radiant_pulse", 1),
                new io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant("pulsar", 0),
                new io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant("overflow", 0),
                new io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant("refund", 0)), tome.enchants());

        // THE BLINK TOME, every field Ben ruled (2026-11-26) and the seat's placeholders (the feedback), from the shipped file.
        AccessoryDefinition blink = registry.find("blink_tome").orElseThrow(() -> new AssertionError("the blink tome did not load"));
        assertEquals("Blink Tome", blink.displayName());
        assertEquals(Rarity.RARE, blink.rarity());
        assertEquals("book", blink.material());
        assertEquals(AccessorySlotKind.ARTIFACT, blink.slot());
        assertEquals(WeaponClass.MAGE, blink.accessoryClass());
        assertEquals(AccessoryType.TOME, blink.type());
        assertEquals(Map.of(), blink.modifiers(), "Ben: no other stats");
        assertEquals(List.of(), blink.flavor());
        // 2026-12-01 (the seat's B7): Blink, Mirage and Displacement are its enchants; its numbers are blink.yml's.
        assertEquals(List.of(new io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant("blink", 1),
                new io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant("mirage", 0),
                new io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant("blink_range", 0)), blink.enchants());
        // Mutation: change any ruled number in a shipped file -> reddens.
    }

    private static void assertUniversal(AccessoryRegistry registry, String id, String name,
                                        Map<AccessoryStat, Double> modifiers) {
        AccessoryDefinition def = registry.find(id).orElseThrow(() -> new AssertionError(id + " did not load"));
        assertEquals(name, def.displayName());
        assertEquals(Rarity.UNCOMMON, def.rarity());
        assertEquals("echo_shard", def.material());
        assertEquals(AccessorySlotKind.ACCESSORY, def.slot());
        assertEquals(modifiers, def.modifiers());
    }

    private static void assertClassItem(AccessoryRegistry registry, String id, String name, WeaponClass cls,
                                        AccessoryType type, String material, Map<AccessoryStat, Double> modifiers) {
        AccessoryDefinition def = registry.find(id).orElseThrow(() -> new AssertionError(id + " did not load"));
        assertEquals(name, def.displayName());
        assertEquals(Rarity.RARE, def.rarity());
        assertEquals(material, def.material());
        assertEquals(AccessorySlotKind.ARTIFACT, def.slot());
        assertEquals(cls, def.accessoryClass());
        assertEquals(type, def.type());
        assertEquals(modifiers, def.modifiers());
        assertTrue(def.modifiers().keySet().stream().noneMatch(s -> s.token().contains("quiver")
                        || s.token().contains("reload")),
                "RULINGS Q6: no quiver_size or reload_time on any v1 accessory");
    }

    // --- the loader's own refusals ------------------------------------------------------------

    /** *** The max-HP refusal, through the loader: the row the max-HP mutation must redden here too. *** */
    @Test
    void aNegativeMaxHealthIsRefused() throws IOException {
        assertRefused(load("frail", UNIVERSAL + "modifiers:\n  max_health: -5\n"), "frail", "no floor");
    }

    @Test
    void aNegativeOverTheFourTimesBoundIsRefused_andOneUnderItLoads() throws IOException {
        assertRefused(load("greedy", UNIVERSAL + "modifiers:\n  crit_chance: 0.1\n  max_mana: -25\n"),
                "greedy", "too large");
        assertTrue(load("fair", UNIVERSAL + "modifiers:\n  crit_chance: 0.1\n  max_mana: -20\n")
                .find("fair").isPresent(), "4 x 20 = 80 < 100 loads; warnings: " + warnings);
    }

    @Test
    void anUnknownStatIsRefused_notIgnored() throws IOException {
        assertRefused(load("fast", UNIVERSAL + "modifiers:\n  attack_speed: 0.1\n"), "fast", "unknown stat");
        assertRefused(load("big", UNIVERSAL + "modifiers:\n  quiver_size: 2\n"), "big", "unknown stat");
    }

    /** U2 (2026-11-29): the souls pair is a FRAGMENT's; an accessory carrying either is refused by name. */
    @Test
    void theSoulsStatsAreRefusedOnAnAccessory() throws IOException {
        assertRefused(load("jar", UNIVERSAL + "modifiers:\n  max_souls: 20\n"), "jar", "only a fragment may carry");
        assertRefused(load("scythe", UNIVERSAL + "modifiers:\n  soul_harvesting: 1\n"), "scythe",
                "only a fragment may carry");
    }

    @Test
    void aModifierThatIsNotANumberIsRefused() throws IOException {
        assertRefused(load("word", UNIVERSAL + "modifiers:\n  defense: lots\n"), "word", "not a number");
    }

    @Test
    void theDefinitionsOwnRulesArriveAsNamedSkippedFiles() throws IOException {
        assertRefused(load("arrowy", "display_name: \"A\"\nmaterial: arrow\nslot: accessory\n"
                + "modifiers:\n  defense: 1\n"), "arrowy", "must be one of");
        assertRefused(load("mismatch", "display_name: \"M\"\nmaterial: shulker_shell\nslot: artifact\n"
                + "class: mage\ntype: quiver\nmodifiers:\n  defense: 1\n"), "mismatch", "belongs to");
        assertRefused(load("classy", UNIVERSAL + "class: ranger\nmodifiers:\n  defense: 1\n"),
                "classy", "slot: accessory");
        assertRefused(load("noslot", "display_name: \"N\"\nmaterial: echo_shard\nmodifiers:\n  defense: 1\n"),
                "noslot", "expected accessory or artifact");
        // 2026-12-20: the tokens of before Artifacts name no kind now. A data folder's stale copy that still says one is a
        // named skipped file, never a silently different item (the live server's content follows the jar).
        assertRefused(load("oldclass", "display_name: \"O\"\nmaterial: shulker_shell\nslot: class\n"
                + "class: ranger\ntype: quiver\nmodifiers:\n  defense: 1\n"), "oldclass", "expected accessory or artifact");
        assertRefused(load("olduniversal", "display_name: \"U\"\nmaterial: echo_shard\nslot: universal\n"
                + "modifiers:\n  defense: 1\n"), "olduniversal", "expected accessory or artifact");
    }

    private static final String TOME = "display_name: \"T\"\nrarity: rare\nmaterial: book\nslot: artifact\nclass: mage\ntype: tome\n";

    /**
     * B7 (the seat, 2026-12-01): THE `behaviour:` BLOCK IS GONE. Every accessory ability is an enchant, AccessoryBehaviour
     * was deleted, and a file that still writes the block is refused BY NAME, whatever it holds (the two types it once
     * held, and a block beside modifiers). Without the block, no modifiers and no enchant is still "changes nothing".
     */
    @Test
    void aBehaviourBlockIsRefusedByName() throws IOException {
        String blink = "behaviour:\n  type: blink\n  name: \"B\"\n  trigger_radius: 5\n  range: 16\n"
                + "  clear_radius: 5\n  invisibility_ticks: 160\n  cooldown_ticks: 1200\n";
        String pulse = "behaviour:\n  type: healing_pulse\n  name: \"P\"\n  heal_per_level: 1\n"
                + "  interval_ticks: 80\n  radius: 8\n  targets: players\n";
        assertRefused(load("t1", TOME + blink), "t1", "behaviour:, removed 2026-12-01: an ability is now an enchant");
        assertRefused(load("t2", TOME + pulse), "t2", "behaviour:, removed 2026-12-01");
        assertRefused(load("t3", TOME + blink + "modifiers:\n  max_mana: 5\n"), "t3", "behaviour:, removed 2026-12-01");
        assertRefused(load("t4", TOME), "t4", "no modifiers");
        assertTrue(load("t5", TOME + "modifiers:\n  max_mana: 5\n").find("t5").isPresent(),
                "control: modifiers stay (the six dev accessories use them): " + warnings);
        // Mutation: drop refuseBehaviour's call -> t1 to t3 load (or refuse for "no modifiers"), and redden.
    }

    /** An id another gear kind holds is REFUSED -- the other four kinds only warn. */
    @Test
    void anIdAnotherGearKindHoldsIsRefused() throws IOException {
        Files.writeString(dir.resolve("boltor.yml"), UNIVERSAL + "modifiers:\n  defense: 1\n");
        AccessoryRegistry registry = new AccessoryLoader(capturing(), MANA)
                .loadAll(dir.toFile(), id -> id.equals("boltor"));
        assertRefused(registry, "boltor", "already a weapon");
    }

    @Test
    void aMissingDirectoryLoadsNothing_quietly() {
        AccessoryRegistry registry = new AccessoryLoader(capturing(), MANA)
                .loadAll(dir.resolve("absent").toFile(), id -> false);
        assertEquals(0, registry.size());
        assertFalse(warnings.stream().anyMatch(w -> w.contains("skipped")));
    }
}
