package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.accessory.RadiantPulse;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantCost;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.accessory.AccessoryType;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.paper.accessory.Accessories;
import io.github.butterflysmp.rpg.paper.accessory.RadiantPulseTerms;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.AccessoryLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryItems;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE HEALING TOME REWORKED INTO ENCHANTS, the paper half (the seat's brief of 2026-12-01, T1 to T8). Every number is the
 * SHIPPED files'; the wording is SEAT PLACEHOLDER 2026-12-01, OPEN FOR BEN, predicted whole here before the code was
 * written.
 */
class HealingTomeEnchantsTest {

    @TempDir
    Path dir;

    private static EnchantRegistry shipped() {
        return ManaNecklaceContentTestAccess.shippedEnchants();
    }

    private static AccessoryDefinition tome() {
        return ManaNecklaceContentTestAccess.shippedAccessory("healing_tome");
    }

    private static List<String> plain(List<Component> lore) {
        return lore.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    private static final List<AccessoryEnchant> DECLARED = List.of(new AccessoryEnchant("radiant_pulse", 1),
            new AccessoryEnchant("pulsar", 0), new AccessoryEnchant("overflow", 0), new AccessoryEnchant("refund", 0));

    /** The tome's state at the four levels (0 = locked), built by the table's own state operations. */
    private static EnchantState at(int radiant, int pulsar, int overflow, int refund) {
        EnchantState s = GuaranteedEnchant.minted(DECLARED);
        if (radiant > 1) s = s.withLevel(0, 0, radiant);
        int[] l = {0, pulsar, overflow, refund};
        for (int col = 1; col <= 3; col++) if (l[col] > 0) s = s.withLevel(col, 0, l[col]).withActive(col, 0);
        return s;
    }

    private static Map<String, Integer> levels(int radiant, int pulsar, int overflow, int refund) {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("radiant_pulse", radiant);
        if (pulsar > 0) m.put("pulsar", pulsar);
        if (overflow > 0) m.put("overflow", overflow);
        if (refund > 0) m.put("refund", refund);
        return m;
    }

    // ---- T1: four accessory-only enchants, every number in its own file ----

    @Test
    void t1_theFourShippedFiles() {
        EnchantRegistry r = shipped();
        record Want(String id, EnchantEffect effect, List<Integer> curve) {}
        for (Want w : List.of(new Want("radiant_pulse", EnchantEffect.RADIANT_PULSE, List.of(10, 20, 30)),
                new Want("pulsar", EnchantEffect.PULSAR, List.of(20, 40, 60)),
                new Want("overflow", EnchantEffect.OVERFLOW, List.of(5, 10, 15)),
                new Want("refund", EnchantEffect.REFUND, List.of(5, 10, 15)))) {
            EnchantDefinition d = r.find(w.id()).orElseThrow(() -> new AssertionError(w.id() + " did not load"));
            assertEquals(w.effect(), d.effect(), w.id());
            assertEquals(GearClass.ACCESSORY, d.gearClass(), w.id());
            assertEquals(3, d.maxLevel(), w.id());
            assertEquals(w.curve(), d.valueByLevel(), w.id());
        }
        EnchantBehaviour.RadiantPulse spec = (EnchantBehaviour.RadiantPulse) r.find("radiant_pulse").orElseThrow().behaviour();
        assertEquals(new EnchantBehaviour.RadiantPulse(8, 240, "happy_villager", 6, "heart", "block.amethyst_block.chime"),
                spec, "Ben: 8 blocks, every 12s; the tome's old look, moved here (T6)");
        for (String m : List.of("pulsar", "overflow", "refund")) assertNull(r.find(m).orElseThrow().behaviour(), m);
    }

    @Test
    void t1_inNoRollPool() {
        List<EnchantRoll.Rollable> roster = EnchantRollItems.roster(shipped().all());
        for (String id : List.of("radiant_pulse", "pulsar", "overflow", "refund")) {
            assertTrue(roster.stream().anyMatch(r -> r.enchantId().equals(id)), "control: " + id + " is in the roster");
            for (GearClass c : GearClass.values()) {
                assertFalse(EnchantRoll.normalPoolFor(EnchantRoll.Has.EVERY, c, roster).stream()
                        .anyMatch(r -> r.enchantId().equals(id)), id + " never offered on " + c);
            }
        }
    }

    private List<String> loadEnchant(String yaml) throws IOException {
        for (java.io.File f : dir.toFile().listFiles()) f.delete();
        Files.writeString(dir.resolve("probe.yml"), yaml, StandardCharsets.UTF_8);
        List<String> warnings = new ArrayList<>();
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        EnchantRegistry loaded = EnchantLoader.withWeapons(log, e -> true, w -> java.util.Optional.empty(), false)
                .loadAll(dir.toFile());
        if (loaded.find("probe").isPresent()) warnings.add("LOADED");
        return warnings;
    }

    private static final String PULSE_HEAD = "display_name: \"P\"\nmax_level: 3\neffect: radiant_pulse\nclass: accessory\n"
            + "value_by_level: [10, 20, 30]\n";

    @Test
    void t1_radiusAndIntervalAreDeclaredAndValidated_byName() throws IOException {
        assertEquals(List.of("LOADED"), loadEnchant(PULSE_HEAD + "radiant_pulse:\n  radius: 8\n  interval_ticks: 240\n"),
                "control: the minimal block loads");
        assertTrue(loadEnchant(PULSE_HEAD).stream().anyMatch(w -> w.contains("requires its radiant_pulse: block")));
        assertTrue(loadEnchant(PULSE_HEAD + "radiant_pulse:\n  radius: 0\n  interval_ticks: 240\n").stream()
                .anyMatch(w -> w.contains("radius must be above 0")));
        assertTrue(loadEnchant(PULSE_HEAD + "radiant_pulse:\n  radius: 8\n  interval_ticks: 0\n").stream()
                .anyMatch(w -> w.contains("interval_ticks must be 1 or more")));
        assertTrue(loadEnchant(PULSE_HEAD + "radiant_pulse:\n  interval_ticks: 240\n").stream()
                .anyMatch(w -> w.contains("radius")), "a missing radius is named, never defaulted");
        assertTrue(loadEnchant(PULSE_HEAD + "radiant_pulse:\n  radius: 8\n  interval_ticks: 240.5\n").stream()
                .anyMatch(w -> w.contains("interval_ticks")), "a fractional interval is refused");
        assertTrue(loadEnchant(PULSE_HEAD + "radiant_pulse:\n  radius: 8\n  interval_ticks: 240\n  particle: no_such\n")
                .stream().anyMatch(w -> w.contains("unknown particle")));
        assertTrue(loadEnchant("display_name: \"P\"\nmax_level: 3\neffect: radiant_pulse\nclass: mage\n"
                + "value_by_level: [10, 20, 30]\nradiant_pulse:\n  radius: 8\n  interval_ticks: 240\n").stream()
                .anyMatch(w -> w.contains("must be class: accessory")));
        assertTrue(loadEnchant("display_name: \"P\"\nmax_level: 3\neffect: pulsar\nclass: accessory\n"
                + "value_by_level: [20, 40, 60]\nradiant_pulse:\n  radius: 8\n  interval_ticks: 240\n").stream()
                .anyMatch(w -> w.contains("must not declare a behaviour block")), "a modifier declares no block");
        assertEquals(List.of("LOADED"), loadEnchant("display_name: \"P\"\nmax_level: 3\neffect: pulsar\nclass: accessory\n"
                + "value_by_level: [20, 40, 60]\n"), "control: a modifier with its curve loads");
    }

    // ---- T2: a modifier without its behaviour is refused by name ----

    private List<String> loadAccessory(String yaml) throws IOException {
        for (java.io.File f : dir.toFile().listFiles()) f.delete();
        Files.writeString(dir.resolve("probe_tome.yml"), yaml, StandardCharsets.UTF_8);
        List<String> warnings = new ArrayList<>();
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord r) { warnings.add(r.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        EnchantRegistry r = shipped();
        if (new AccessoryLoader(log, 100.0, r::find).loadAll(dir.toFile(), id -> false).find("probe_tome").isPresent()) {
            warnings.add("LOADED");
        }
        return warnings;
    }

    private static final String TOME_HEAD = "display_name: \"T\"\nrarity: rare\nmaterial: book\nslot: artifact\nclass: mage\n"
            + "type: tome\nenchants:\n";

    @Test
    void t2_aModifierWithoutRadiantPulseIsRefusedByName() throws IOException {
        assertEquals(List.of("LOADED"), loadAccessory(TOME_HEAD + "  - id: radiant_pulse\n    starts_at: 1\n"
                + "  - id: pulsar\n    starts_at: 0\n"), "control: with its behaviour it loads");
        List<String> alone = loadAccessory(TOME_HEAD + "  - id: overflow\n    starts_at: 1\n");
        assertTrue(alone.stream().anyMatch(w -> w.contains("'overflow'") && w.contains("radiant_pulse")
                && w.contains("does nothing by itself")), "" + alone);
        List<String> withOther = loadAccessory(TOME_HEAD + "  - id: one_of_us\n    starts_at: 1\n"
                + "  - id: refund\n    starts_at: 0\n");
        assertTrue(withOther.stream().anyMatch(w -> w.contains("'refund'") && w.contains("radiant_pulse")), "" + withOther);
    }

    // ---- T3: the shipped files through the one function ----

    @Test
    void t3_theShippedNumbers() {
        EnchantRegistry r = shipped();
        record Row(int a, int b, int c, int d, int interval, int ally, int self) {}
        for (Row row : List.of(new Row(1, 0, 0, 0, 240, 10, 10), new Row(1, 1, 0, 0, 220, 10, 10),
                new Row(1, 0, 1, 0, 240, 15, 15), new Row(1, 0, 0, 1, 240, 10, 15), new Row(1, 1, 1, 1, 220, 15, 20),
                new Row(3, 3, 3, 3, 180, 45, 60), new Row(2, 2, 0, 0, 200, 20, 20))) {
            RadiantPulseTerms.Resolved got = RadiantPulseTerms.of(levels(row.a(), row.b(), row.c(), row.d()), r::find)
                    .orElseThrow();
            assertEquals(new RadiantPulse.Terms(row.interval(), row.ally(), row.self()), got.terms(), row.toString());
            assertEquals("radiant_pulse", got.enchantId());
            assertEquals(8.0, got.spec().radius());
        }
        assertTrue(RadiantPulseTerms.of(Map.of("pulsar", 3, "refund", 3), r::find).isEmpty(), "no Radiant Pulse: no pulse");
        assertTrue(RadiantPulseTerms.of(Map.of(), r::find).isEmpty());
        assertEquals(Map.of("radiant_pulse", 3, "pulsar", 1), RadiantPulseTerms.levels(at(3, 1, 0, 0)),
                "a state's ACTIVE levels by id; a locked column is not listed");
    }

    // ---- T6: the tome ----

    @Test
    void t6_theShippedTome() {
        AccessoryDefinition t = tome();
        assertEquals("Healing Tome", t.displayName());
        assertEquals(Rarity.RARE, t.rarity());
        assertEquals("book", t.material());
        assertEquals(io.github.butterflysmp.rpg.core.accessory.AccessorySlotKind.ARTIFACT, t.slot());
        assertEquals(WeaponClass.MAGE, t.accessoryClass());
        assertEquals(AccessoryType.TOME, t.type());
        assertEquals(Map.of(), t.modifiers());
        assertEquals(DECLARED, t.enchants(), "Radiant Pulse active at I, then Pulsar, Overflow, Refund locked");
    }

    @Test
    void t6_anOldFormTome_readsAsRadiantPulseIActive_andThreeLocked() {
        Keys keys = new Keys((Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class<?>[]{Plugin.class},
                (p, m, a) -> m.getName().equals("getName") || m.getName().equals("namespace") ? "rpg" : null));
        // A tome minted before 2026-12-01: its meta carries its accessory id and NO enchant data (the old tome had none).
        PersistentDataContainer pdc = (PersistentDataContainer) Proxy.newProxyInstance(
                PersistentDataContainer.class.getClassLoader(), new Class<?>[]{PersistentDataContainer.class},
                (p, m, a) -> m.getName().equals("get") && a[0].equals(keys.accessoryId) ? "healing_tome" : null);
        ItemMeta old = (ItemMeta) Proxy.newProxyInstance(ItemMeta.class.getClassLoader(), new Class<?>[]{ItemMeta.class},
                (p, m, a) -> m.getName().equals("getPersistentDataContainer") ? pdc : null);
        EnchantState read = EnchantItems.read(old, keys);
        assertTrue(read.slots().isEmpty(), "control: the old item carries no enchant state");
        EnchantState honoured = AccessoryItems.honoured(tome().enchants(), read, shipped());
        assertEquals(GuaranteedEnchant.minted(tome().enchants()), honoured, "M5: read as minted");
        assertEquals(1, honoured.activeLevel("radiant_pulse"));
        for (String locked : List.of("pulsar", "overflow", "refund")) assertEquals(0, honoured.activeLevel(locked), locked);
        assertEquals(plain(AccessoryLore.build(tome(), GuaranteedEnchant.minted(tome().enchants()), shipped())),
                plain(AccessoryLore.build(tome(), honoured, shipped())), "its tooltip is the new mint's");
    }

    // ---- T7: the table and the prices ----

    @Test
    void t7_fourColumns_eachByItsOwnClick_atTheExistingPrices() {
        EnchantRegistry r = shipped();
        EnchantState mint = GuaranteedEnchant.minted(tome().enchants());
        assertEquals(4, mint.slots().size(), "four columns");
        assertEquals(EnchantClickIntent.LEVEL_UP, EnchantClickIntent.of(mint.slots().get(0), 0, r.find("radiant_pulse").orElseThrow()));
        for (int col = 1; col <= 3; col++) {
            String id = DECLARED.get(col).enchantId();
            assertEquals(EnchantClickIntent.UNLOCK, EnchantClickIntent.of(mint.slots().get(col), 0, r.find(id).orElseThrow()), id);
            EnchantState unlocked = mint.withLevel(col, 0, 1).withActive(col, 0);
            assertEquals(EnchantClickIntent.LEVEL_UP, EnchantClickIntent.of(unlocked.slots().get(col), 0, r.find(id).orElseThrow()),
                    id + ": raised by its own click once unlocked");
            assertEquals(unlocked, AccessoryItems.honoured(tome().enchants(), unlocked, r), id + ": kept by the read (M5)");
        }
        List<Integer> prices = List.of(EnchantCost.xpPoints(1, 0), EnchantCost.xpPoints(2, 0), EnchantCost.xpPoints(3, 0));
        assertEquals(List.of(352, 910, 2920), prices, "I, II, III at power 0");
        // Radiant Pulse I -> III (910 + 2920) and each of the three unlocked and raised to III (352 + 910 + 2920).
        assertEquals(16376, (prices.get(1) + prices.get(2)) + 3 * (prices.get(0) + prices.get(1) + prices.get(2)),
                "THE TOTAL, every column to III from the mint, at power 0");
    }

    // ---- T8: what he sees (SEAT PLACEHOLDER 2026-12-01, OPEN FOR BEN) ----

    @Test
    void t8_theTooltip_atMint_andAtEachStep() {
        EnchantRegistry r = shipped();
        // T1, T2, T4 AND O3 (the seat, 2026-12-12; BEN: "15. Healing Tome ability description doesn't match other
        // abilities", and his yes to MOCK-UP 4): one ability block, "Radiant Pulse Passive", the heal lines ending in a full
        // stop, "Cooldown: Ns" its cadence; no modifier line, no slot line; the footer "Rare Mage Tome". Until then the
        // lines were gold ("... for 10 every 12s", "-1s Radiant Pulse cooldown", ...), then "Mage class accessory" and
        // "Rare Accessory".
        assertEquals(List.of("Radiant Pulse I", "", "Radiant Pulse Passive", "Heals allies within 8 blocks for 10.",
                "Cooldown: 12.0s", "", "Rare Artifact"), plain(AccessoryLore.build(tome(), at(1, 0, 0, 0), r)));   // 2026-12-20, Artifacts: was "Rare Mage Tome"
        assertEquals(List.of("Radiant Pulse I", "Pulsar I", "", "Radiant Pulse Passive", "Heals allies within 8 blocks for 10.",
                "Cooldown: 11.0s", "", "Rare Artifact"),   // 2026-12-20, Artifacts: was "Rare Mage Tome"
                plain(AccessoryLore.build(tome(), at(1, 1, 0, 0), r)));
        assertEquals(List.of("Radiant Pulse III", "Pulsar III", "Overflow III", "Refund III", "",
                "Radiant Pulse Passive", "Heals allies within 8 blocks for 45", "and heals you for 60.", "Cooldown: 9.0s",
                "", "Rare Artifact"),   // 2026-12-20, Artifacts: was "Rare Mage Tome"
                plain(AccessoryLore.build(tome(), at(3, 3, 3, 3), r)));
        assertEquals(plain(AccessoryLore.build(tome(), at(1, 0, 0, 0), r)),
                plain(AccessoryLore.build(tome(), GuaranteedEnchant.minted(tome().enchants()), r)), "identical across mints");
    }

    @Test
    void t8_theSheetParts_andTheTableCells() {
        EnchantRegistry r = shipped();
        assertEquals(List.of(List.of("Radiant Pulse I", "Heals allies within 8 blocks for 10 every 12s")),
                Accessories.wornEnchants(DECLARED, at(1, 0, 0, 0), r).sheetParts());
        assertEquals(List.of(List.of("Radiant Pulse III", "Heals allies within 8 blocks for 45 every 9s", "and heals you for 60"),
                        List.of("Pulsar III", "-3s Radiant Pulse cooldown"), List.of("Overflow III", "+15 Radiant Pulse healing"),
                        List.of("Refund III", "+15 Radiant Pulse self-heal")),
                Accessories.wornEnchants(DECLARED, at(3, 3, 3, 3), r).sheetParts());
        Accessories.WornEnchants worn = Accessories.wornEnchants(DECLARED, at(2, 1, 0, 3), r);
        assertEquals(Map.of(), worn.stats(), "no stat");
        assertEquals(List.of("radiant_pulse", "pulsar", "refund"), List.copyOf(worn.behaviourIds().keySet()), "column order");
        assertEquals(List.of(2, 1, 3), List.copyOf(worn.behaviourIds().values()));
        assertEquals("Heals allies within 8 blocks for 20 every 12s",
                EnchantEffectLine.bare(r.find("radiant_pulse").orElseThrow(), 2, GearClass.ACCESSORY), "the cell at II, alone");
        assertEquals("-2s Radiant Pulse cooldown", EnchantEffectLine.bare(r.find("pulsar").orElseThrow(), 2, GearClass.ACCESSORY));
        assertEquals("+10 Radiant Pulse healing", EnchantEffectLine.bare(r.find("overflow").orElseThrow(), 2, GearClass.ACCESSORY));
        assertEquals("+10 Radiant Pulse self-heal", EnchantEffectLine.bare(r.find("refund").orElseThrow(), 2, GearClass.ACCESSORY));
    }
}
