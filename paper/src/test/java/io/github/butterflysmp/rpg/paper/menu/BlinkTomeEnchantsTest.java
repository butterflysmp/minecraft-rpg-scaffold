package io.github.butterflysmp.rpg.paper.menu;

import io.github.butterflysmp.rpg.core.accessory.AccessoryEnchant;
import io.github.butterflysmp.rpg.core.accessory.AccessoryType;
import io.github.butterflysmp.rpg.core.accessory.Blinks;
import io.github.butterflysmp.rpg.core.accessory.GuaranteedEnchant;
import io.github.butterflysmp.rpg.core.accessory.RadiantPulse;
import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantCost;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.paper.accessory.Accessories;
import io.github.butterflysmp.rpg.paper.accessory.BlinkTerms;
import io.github.butterflysmp.rpg.paper.accessory.RadiantPulseTerms;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.ManaNecklaceContentTestAccess;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryItems;
import io.github.butterflysmp.rpg.paper.weapon.AccessoryLore;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * THE BLINK TOME REWORKED INTO ENCHANTS, the paper half (the seat's brief of 2026-12-01, B1, B3, B7, B8, its Displacement
 * amendment, and the ruling on F1: F1a, F1b, F1c). Every number is the SHIPPED files'; the wording is SEAT PLACEHOLDER
 * 2026-12-01, OPEN FOR BEN, predicted whole here before the code was written.
 */
class BlinkTomeEnchantsTest {

    @TempDir
    Path dir;

    private static EnchantRegistry shipped() {
        return ManaNecklaceContentTestAccess.shippedEnchants();
    }

    private static AccessoryDefinition tome() {
        return ManaNecklaceContentTestAccess.shippedAccessory("blink_tome");
    }

    private static List<String> plain(List<Component> lore) {
        return lore.stream().map(c -> PlainTextComponentSerializer.plainText().serialize(c)).toList();
    }

    private static final List<AccessoryEnchant> DECLARED = List.of(new AccessoryEnchant("blink", 1),
            new AccessoryEnchant("mirage", 0), new AccessoryEnchant("blink_range", 0));

    private static EnchantState at(int blink, int mirage, int displacement) {
        EnchantState s = GuaranteedEnchant.minted(DECLARED);
        if (blink > 1) s = s.withLevel(0, 0, blink);
        if (mirage > 0) s = s.withLevel(1, 0, mirage).withActive(1, 0);
        if (displacement > 0) s = s.withLevel(2, 0, displacement).withActive(2, 0);
        return s;
    }

    // ---- B1: three accessory-only enchants, every number in its own file ----

    @Test
    void b1_theThreeShippedFiles_andDisplacementIsBens() {
        EnchantRegistry r = shipped();
        record Want(String id, String name, EnchantEffect effect, List<Integer> curve) {}
        for (Want w : List.of(new Want("blink", "Blink", EnchantEffect.BLINK, List.of(1, 2, 3)),
                new Want("mirage", "Mirage", EnchantEffect.MIRAGE, List.of(40, 80, 120)),
                new Want("blink_range", "Displacement", EnchantEffect.BLINK_RANGE, List.of(4, 8, 12)))) {
            var d = r.find(w.id()).orElseThrow(() -> new AssertionError(w.id() + " did not load"));
            assertEquals(w.name(), d.displayName(), w.id());
            assertEquals(w.effect(), d.effect(), w.id());
            assertEquals(GearClass.ACCESSORY, d.gearClass(), w.id());
            assertEquals(3, d.maxLevel(), w.id());
            assertEquals(w.curve(), d.valueByLevel(), w.id());
        }
        assertEquals(new EnchantBehaviour.Blink(5, 16, 5, 120, 1200, "poof", 12, "entity.enderman.teleport"),
                r.find("blink").orElseThrow().behaviour(), "Ben: 5, 16, 5, 6s, 60s; the tome's old look, moved here");
        assertNull(r.find("mirage").orElseThrow().behaviour());
        assertNull(r.find("blink_range").orElseThrow().behaviour());
        assertTrue(r.find("displacement").isEmpty(), "the id is blink_range, never the display name");
        List<EnchantRoll.Rollable> roster = EnchantRollItems.roster(r.all());
        for (String id : List.of("blink", "mirage", "blink_range")) {
            assertTrue(roster.stream().anyMatch(x -> x.enchantId().equals(id)), "control: " + id + " is in the roster");
            for (GearClass c : GearClass.values()) {
                assertFalse(EnchantRoll.normalPoolFor(EnchantRoll.Has.EVERY, c, roster).stream()
                        .anyMatch(x -> x.enchantId().equals(id)), id + " never offered on " + c);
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
            @Override public void publish(java.util.logging.LogRecord rec) { warnings.add(rec.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        if (EnchantLoader.withWeapons(log, e -> true, w -> java.util.Optional.empty(), false).loadAll(dir.toFile())
                .find("probe").isPresent()) {
            warnings.add("LOADED");
        }
        return warnings;
    }

    private static final String HEAD = "display_name: \"P\"\nmax_level: 3\neffect: blink\nclass: accessory\n"
            + "value_by_level: [1, 2, 3]\n";
    private static final String BLOCK = "blink:\n  trigger_radius: 5\n  range: 16\n  clear_radius: 5\n"
            + "  invisibility_ticks: 120\n  recharge_ticks: 1200\n";

    @Test
    void b1_theBlockIsDeclaredAndValidated_byName() throws IOException {
        assertEquals(List.of("LOADED"), loadEnchant(HEAD + BLOCK), "control: the block loads");
        assertTrue(loadEnchant(HEAD).stream().anyMatch(w -> w.contains("requires its blink: block")));
        assertTrue(loadEnchant(HEAD + BLOCK.replace("  range: 16\n", "")).stream().anyMatch(w -> w.contains("range")),
                "a missing range is named, never defaulted");
        assertTrue(loadEnchant(HEAD + BLOCK.replace("recharge_ticks: 1200", "recharge_ticks: 0")).stream()
                .anyMatch(w -> w.contains("recharge_ticks must be 1 or more")));
        assertTrue(loadEnchant(HEAD + BLOCK.replace("invisibility_ticks: 120", "invisibility_ticks: 120.5")).stream()
                .anyMatch(w -> w.contains("invisibility_ticks")));
        assertTrue(loadEnchant(HEAD + BLOCK + "  particle: no_such\n  particle_count: 2\n").stream()
                .anyMatch(w -> w.contains("unknown particle")));
        assertTrue(loadEnchant("display_name: \"P\"\nmax_level: 3\neffect: mirage\nclass: accessory\n"
                + "value_by_level: [40, 80, 120]\n" + BLOCK).stream().anyMatch(w -> w.contains("must not declare a behaviour block")));
    }

    // ---- B1 (T2's mechanism): a modifier without Blink is refused by name ----

    @Test
    void b1_aModifierWithoutBlinkIsRefusedByName() throws IOException {
        for (java.io.File f : dir.toFile().listFiles()) f.delete();
        String head = "display_name: \"T\"\nrarity: rare\nmaterial: book\nslot: artifact\nclass: mage\ntype: tome\nenchants:\n";
        Files.writeString(dir.resolve("ok_tome.yml"), head + "  - id: blink\n    starts_at: 1\n  - id: mirage\n    starts_at: 0\n");
        Files.writeString(dir.resolve("bad_tome.yml"), head + "  - id: radiant_pulse\n    starts_at: 1\n"
                + "  - id: blink_range\n    starts_at: 0\n");
        List<String> warnings = new ArrayList<>();
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord rec) { warnings.add(rec.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        var reg = new io.github.butterflysmp.rpg.paper.content.AccessoryLoader(log, 100.0, shipped()::find)
                .loadAll(dir.toFile(), id -> false);
        assertTrue(reg.find("ok_tome").isPresent(), "control: with its behaviour it loads: " + warnings);
        assertTrue(reg.find("bad_tome").isEmpty());
        assertTrue(warnings.stream().anyMatch(w -> w.contains("'blink_range'") && w.contains("which modifies blink")
                && w.contains("does nothing by itself")), "" + warnings);
    }

    // ---- B3: the shipped files through the one function ----

    @Test
    void b3_theShippedNumbers() {
        EnchantRegistry r = shipped();
        record Row(int b, int m, int d, Blinks.Terms terms) {}
        for (Row row : List.of(new Row(1, 0, 0, new Blinks.Terms(5, 16, 5, 120, 1200, 1)),
                new Row(3, 0, 0, new Blinks.Terms(5, 16, 5, 120, 1200, 3)),
                new Row(1, 3, 0, new Blinks.Terms(5, 16, 5, 240, 1200, 1)),
                new Row(1, 0, 3, new Blinks.Terms(5, 28, 5, 120, 1200, 1)),
                new Row(2, 1, 2, new Blinks.Terms(5, 24, 5, 160, 1200, 2)))) {
            assertEquals(row.terms(), BlinkTerms.of(RadiantPulseTerms.levels(at(row.b(), row.m(), row.d())), r::find)
                    .orElseThrow().terms(), row.toString());
        }
    }

    // ---- B7: the tome ----

    @Test
    void b7_theShippedTome() {
        AccessoryDefinition t = tome();
        assertEquals("Blink Tome", t.displayName());
        assertEquals(Rarity.RARE, t.rarity());
        assertEquals("book", t.material());
        assertEquals(io.github.butterflysmp.rpg.core.accessory.AccessorySlotKind.ARTIFACT, t.slot());
        assertEquals(WeaponClass.MAGE, t.accessoryClass());
        assertEquals(AccessoryType.TOME, t.type());
        assertEquals(Map.of(), t.modifiers());
        assertEquals(DECLARED, t.enchants(), "Blink active at I, then Mirage and Displacement locked");
    }

    // ---- B8 and T7's paths: the table and prices; what he sees ----

    @Test
    void b8_threeColumns_eachByItsOwnClick_atTheExistingPrices() {
        EnchantRegistry r = shipped();
        EnchantState mint = GuaranteedEnchant.minted(tome().enchants());
        assertEquals(3, mint.slots().size(), "three columns");
        assertEquals(EnchantClickIntent.LEVEL_UP, EnchantClickIntent.of(mint.slots().get(0), 0, r.find("blink").orElseThrow()));
        for (int col = 1; col <= 2; col++) {
            String id = DECLARED.get(col).enchantId();
            assertEquals(EnchantClickIntent.UNLOCK, EnchantClickIntent.of(mint.slots().get(col), 0, r.find(id).orElseThrow()), id);
            EnchantState unlocked = mint.withLevel(col, 0, 1).withActive(col, 0);
            assertEquals(unlocked, AccessoryItems.honoured(tome().enchants(), unlocked, r), id + ": kept by the read (M5)");
        }
        List<Integer> p = List.of(EnchantCost.xpPoints(1, 0), EnchantCost.xpPoints(2, 0), EnchantCost.xpPoints(3, 0));
        assertEquals(List.of(352, 910, 2920), p);
        assertEquals(12194, (p.get(1) + p.get(2)) + 2 * (p.get(0) + p.get(1) + p.get(2)),
                "THE TOTAL, every column to III from the mint, at power 0");
    }

    @Test
    void b8_theTooltip_atMint_andAllIII() {
        EnchantRegistry r = shipped();
        // T1, T3 AND O3 (the seat, 2026-12-12): one ability block, "Blink Passive", its three lines word for word, the charge
        // line now its cadence; no slot line; the footer "Rare Mage Tome". Until then: the four lines gold, "1 charge, back
        // 60s after use", "Mage class accessory", "Rare Accessory".
        assertEquals(List.of("Blink I", "", "Blink Passive", "When a hostile mob targeting you comes within 5 blocks,",
                        "you teleport up to 16 blocks to safety and turn invisible for 6s.",
                        "Casting or attacking ends the invisibility.", "Cooldown: 60.0s | Charges: 1",
                        "", "Rare Artifact"),   // 2026-12-20, Artifacts: was "Rare Mage Tome"
                plain(AccessoryLore.build(tome(), GuaranteedEnchant.minted(tome().enchants()), r)));
        // T4: the modifiers' own lines ("+6s Blink invisibility", "+12 blocks Blink range") are no longer printed.
        assertEquals(List.of("Blink III", "Mirage III", "Displacement III", "", "Blink Passive",
                        "When a hostile mob targeting you comes within 5 blocks,",
                        "you teleport up to 28 blocks to safety and turn invisible for 12s.",
                        "Casting or attacking ends the invisibility.", "Cooldown: 60.0s | Charges: 3",
                        "", "Rare Artifact"),   // 2026-12-20, Artifacts: was "Rare Mage Tome"
                plain(AccessoryLore.build(tome(), at(3, 3, 3), r)));
    }

    @Test
    void b8_theSheetParts_andTheTableCells() {
        EnchantRegistry r = shipped();
        assertEquals(List.of(List.of("Blink I", "When a hostile mob targeting you comes within 5 blocks,",
                        "you teleport up to 16 blocks to safety and turn invisible for 6s.",
                        "Casting or attacking ends the invisibility.", "1 charge, back 60s after use")),
                Accessories.wornEnchants(DECLARED, GuaranteedEnchant.minted(DECLARED), r).sheetParts());
        assertEquals("2 charges, each back 60s after use",
                EnchantEffectLine.bare(r.find("blink").orElseThrow(), 2, GearClass.ACCESSORY), "the cell at II: its charges");
        assertEquals("+4s Blink invisibility", EnchantEffectLine.bare(r.find("mirage").orElseThrow(), 2, GearClass.ACCESSORY));
        assertEquals("+8 blocks Blink range", EnchantEffectLine.bare(r.find("blink_range").orElseThrow(), 2, GearClass.ACCESSORY));
    }

    // ---- F1 (the seat's ruling on CC's stop, 2026-12-01) ----

    /**
     * F1b: WHAT CONTRIBUTES WHILE WORN IS THE HONOURED READ, NEVER THE LORE. An old-form tome, its stored item carrying no
     * enchant state (as every tome minted before 2026-12-01), is read by {@code Accessories.decode} through
     * {@code wornEnchants(declared, EnchantItems.read(item))}: the Healing Tome pulses as Radiant Pulse I (240 / 10 / 10)
     * and the Blink Tome blinks as Blink I (one charge, range 16, 120 ticks).
     */
    @Test
    void f1b_anOldFormEquippedTome_contributesAsLevelI() {
        EnchantRegistry r = shipped();
        AccessoryDefinition healing = ManaNecklaceContentTestAccess.shippedAccessory("healing_tome");
        var pulse = Accessories.wornEnchants(healing.enchants(), EnchantState.empty(), r);
        assertEquals(Map.of("radiant_pulse", 1), pulse.behaviourIds());
        assertEquals(new RadiantPulse.Terms(240, 10, 10), RadiantPulseTerms.of(pulse.behaviourIds(), r::find).orElseThrow().terms());
        var blink = Accessories.wornEnchants(tome().enchants(), EnchantState.empty(), r);
        assertEquals(Map.of("blink", 1), blink.behaviourIds());
        assertEquals(new Blinks.Terms(5, 16, 5, 120, 1200, 1), BlinkTerms.of(blink.behaviourIds(), r::find).orElseThrow().terms());
    }

    /**
     * F1a and F1b: THE RE-MINT BOTH PATHS USE comes out with the new tooltip and the state M5 gives. A unit test here cannot
     * build an ItemStack (no server), so the re-mint's two halves are held as the functions it calls: the HONOURED state of
     * an old-form item (minted: level I active, the others locked), and the lore built from it; an item at bought levels
     * keeps them. The item itself is the gate's (HE1, BT1).
     */
    @Test
    void f1_theRemintsHalves_onOldFormItems_ofBothTomes() {
        EnchantRegistry r = shipped();
        for (String id : List.of("healing_tome", "blink_tome")) {
            AccessoryDefinition d = ManaNecklaceContentTestAccess.shippedAccessory(id);
            EnchantState honoured = AccessoryItems.honoured(d.enchants(), EnchantState.empty(), r);
            assertEquals(GuaranteedEnchant.minted(d.enchants()), honoured, id + ": M5 reads an old item as minted");
            assertEquals(1, honoured.activeLevel(d.enchants().get(0).enchantId()), id);
            for (int c = 1; c < d.enchants().size(); c++) {
                assertEquals(0, honoured.activeLevel(d.enchants().get(c).enchantId()), id + " column " + (c + 1) + " locked");
            }
            assertFalse(plain(AccessoryLore.build(d, honoured, r)).isEmpty(), id + ": the lore is built from the honoured state");
        }
        EnchantState bought = at(2, 1, 0);
        assertEquals(bought, AccessoryItems.honoured(DECLARED, bought, r), "an item at bought levels keeps them");
    }

    /**
     * F1a (WITHDRAWN to a test, no change): the join and /rpg refresh pass re-mints a CARRIED accessory through the one
     * re-mint. F1b: the two places an EQUIPPED one leaves the store toward his eyes or inventory pass through ONE function,
     * which re-mints and never writes the store.
     */
    @Test
    void f1_theRoutes() throws IOException {
        String p = "src/main/java/io/github/butterflysmp/rpg/paper/";
        String refresher = Files.readString(Path.of(p + "weapon/GearRefresher.java")).replace("\r", "");
        assertTrue(refresher.contains("rebuilt = rebuild(item, keys.accessoryId, adapters.accessories().registry(), adapters);"));
        assertTrue(Files.readString(Path.of(p + "weapon/GearItems.java")).contains(
                "case AccessoryDefinition accessory -> AccessoryItems.remint(item, accessory, adapters);"));
        String items = Files.readString(Path.of(p + "weapon/AccessoryItems.java")).replace("\r", "");
        int at = items.indexOf("public static Optional<ItemStack> fromStore(String stored, AdapterContext adapters) {");
        String fromStore = items.substring(at, items.indexOf("\n    }\n", at));
        assertTrue(fromStore.contains("remint(decoded.get(), def.get(), adapters)"), "re-minted at the read");
        assertFalse(fromStore.contains("write(") || fromStore.contains("service()"), "and the store is never written");
        String menu = Files.readString(Path.of(p + "menu/EquipmentMenu.java")).replace("\r", "");
        assertEquals(2, count(menu, "AccessoryItems.fromStore("), "the render and the unequip");
        assertEquals(0, count(menu, "VaultCodec.decode("), "no other decode in the menu");
        int render = menu.indexOf("Optional<ItemStack> item = io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.fromStore(text.get(), adapters);");
        int unequip = menu.indexOf("Optional<ItemStack> item = io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.fromStore(text, adapters);");
        assertTrue(render > 0 && unequip > 0);
        assertTrue(menu.indexOf("private void unequip(int index, String text, boolean toCursor) {") < unequip);
    }

    private static int count(String s, String needle) {
        int n = 0;
        for (int i = s.indexOf(needle); i >= 0; i = s.indexOf(needle, i + 1)) n++;
        return n;
    }
}
