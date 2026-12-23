package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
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
import java.util.Random;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * FRAGMENTATION AS SHIPPED (the seat's brief of 2026-12-21, G1, G4, G5, G6). Ben: "A new Unique enchantment for the Crystal
 * Shard Staff, Fragmentation - Crystals split on impact hitting all targets in a 3 block radius dealing 4/8/12 damage". It
 * loads with his numbers; the loader refuses it, by name, on a weapon with no crystal to split; ONLY the Crystal Shard
 * Staff rolls it, in its Unique column; a fresh staff offers it beside Sharp Crystals; the conversion's pools touch the
 * staff alone; and the line a player reads.
 */
class FragmentationContentTest {

    private static final File CONTENT = Path.of("src", "main", "resources", "content").toFile();

    private static Logger quiet(List<String> warnings) {
        Logger log = Logger.getLogger("FragmentationContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) {
                if (r.getLevel().intValue() >= Level.WARNING.intValue()) warnings.add(r.getMessage());
            }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private record Loaded(WeaponRegistry weapons, List<GearDefinition> gear, EnchantRegistry enchants) {}

    private static Loaded load(List<String> warnings) {
        Logger q = quiet(warnings);
        var elements = new ElementLoader(q).loadAll(new File(CONTENT, "elements"));
        var w = new WeaponLoader(q).loadAll(new File(CONTENT, "weapons"));
        List<GearDefinition> gear = new ArrayList<>();
        gear.addAll(w.all());
        gear.addAll(new ShieldLoader(q).loadAll(new File(CONTENT, "shields")).all());
        gear.addAll(new ArmorLoader(q).loadAll(new File(CONTENT, "armor")).all());
        gear.addAll(new ToolLoader(q).loadAll(new File(CONTENT, "tools")).all());
        gear.addAll(new AccessoryLoader(q, 100.0).loadAll(new File(CONTENT, "accessories"), id -> false).all());
        EnchantRegistry enchants = EnchantLoader.withWeapons(q, id -> elements.find(id).isPresent(), w::find, false)
                .withTools(ShippedTools.ids()).loadAll(new File(CONTENT, "enchants"));
        return new Loaded(w, gear, enchants);
    }

    private static EnchantDefinition fragmentation(Loaded l, List<String> warnings) {
        return l.enchants().find("fragmentation")
                .orElseThrow(() -> new AssertionError("fragmentation.yml did not load: " + warnings));
    }

    @Test
    void itShipsAsBenRuledIt() {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition d = fragmentation(load(warnings), warnings);
        assertEquals(List.of(), warnings.stream().filter(m -> m.contains("fragmentation")).toList());
        assertEquals("Fragmentation", d.displayName(), "BEN");
        assertEquals(EnchantEffect.FRAGMENTATION, d.effect());
        assertEquals(3, d.maxLevel());
        assertEquals(List.of("crystal_shard_staff"), d.weapons(), "BEN: the Crystal Shard Staff's");
        assertTrue(d.guaranteed(), "SEAT PLACEHOLDER 2026-12-21");
        assertEquals("amethyst_shard", d.icon(), "SEAT PLACEHOLDER 2026-12-21");
        var b = assertInstanceOf(EnchantBehaviour.Fragmentation.class, d.behaviour());
        assertEquals(List.of(4.0, 8.0, 12.0), b.damageByLevel(), "BEN: \"4/8/12\"");
        assertEquals(3.0, b.radius(), "BEN: \"a 3 block radius\"");
        assertTrue(b.needsSight(), "BEN: \"Yes, walls block it\"");
        assertEquals("kinetic", b.element());
        assertEquals("crystal_impact", b.visual(), "SEAT PLACEHOLDER 2026-12-21");
        assertEquals("crystal_shard_staff", b.weaponId());
    }

    /** The visual it names is a loaded visual (the validator's check, run on the shipped files). */
    @Test
    void itsVisualIsALoadedVisual() {
        List<String> warnings = new ArrayList<>();
        Loaded l = load(warnings);
        List<String> problems = ContentValidator.validateBehaviourVisuals(l.enchants().all(),
                id -> new File(new File(CONTENT, "visuals"), id + ".yml").isFile());
        assertEquals(List.of(), problems);
        List<String> missing = ContentValidator.validateBehaviourVisuals(l.enchants().all(), id -> false);
        assertTrue(missing.stream().anyMatch(m -> m.contains("'fragmentation'") && m.contains("crystal_impact")),
                "CONTROL: with no visual loaded it is named: " + missing);
    }

    /**
     * NAME THE QUANTITY, ELIGIBILITY: the loader refuses it, by name, on a weapon with no crystal to split (the Boltor's
     * right click is a ray), and loads it on the staff (the control).
     */
    @Test
    void itIsRefusedOnAWeaponWithNoCrystalToSplit(@TempDir Path dir) throws IOException {
        String body = String.join("\n", "display_name: \"X\"", "max_level: 1", "effect: fragmentation",
                "class: universal", "weapon: %s", "fragmentation:", "  damage_by_level: [4]", "  element: kinetic",
                "  radius: 3", "");
        Files.writeString(dir.resolve("on_boltor.yml"), body.formatted("boltor"), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("on_staff.yml"), body.formatted("crystal_shard_staff"), StandardCharsets.UTF_8);
        List<String> warnings = new ArrayList<>();
        Logger log = quiet(warnings);
        var elements = new ElementLoader(log).loadAll(new File(CONTENT, "elements"));
        var w = new WeaponLoader(log).loadAll(new File(CONTENT, "weapons"));
        EnchantRegistry r = EnchantLoader.withWeapons(log, id -> elements.find(id).isPresent(), w::find, false)
                .loadAll(dir.toFile());
        assertTrue(r.find("on_boltor").isEmpty(), "refused");
        assertTrue(r.find("on_staff").isPresent(), "the control: on the staff it loads " + warnings);
        assertTrue(warnings.stream().anyMatch(m -> m.contains("on_boltor") && m.contains("nothing to split")),
                warnings.toString());
    }

    /** Over every shipped gear: fragmentation is in exactly one pool, the Crystal Shard Staff's Unique column (0). */
    @Test
    void onlyTheCrystalShardStaffRollsIt_andOnlyInItsUniqueColumn() {
        Loaded l = load(new ArrayList<>());
        var roster = EnchantRollItems.roster(l.enchants().all());
        List<String> rolling = new ArrayList<>();
        for (GearDefinition g : l.gear()) {
            GearClass cls = GearItems.gearClassOf(g);
            if (cls == null) continue;
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                boolean in = EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(g), g.gearElement(),
                                ShippedDurability.has(g), cls, roster).stream()
                        .anyMatch(r -> r.enchantId().equals(EnchantConversion.FRAGMENTATION));
                if (in) {
                    assertEquals(EnchantRoll.WEAPON_SLOT, slot, g.id() + ": the Unique column only");
                    rolling.add(g.id());
                }
            }
        }
        assertEquals(List.of("crystal_shard_staff"), rolling,
                "G5's STOP: step 3 is bound by this pool, so this is every item the conversion can touch");
    }

    /**
     * G4, READ: a fresh staff's Unique column offers BOTH guaranteed enchants, locked, Fragmentation first (the registry
     * is filled from sorted files, so f before s), on 500 seeded rolls; only one of the two can ever be active.
     */
    @Test
    void aFreshStaffOffersFragmentationAndSharpCrystalsBothLocked() {
        Loaded l = load(new ArrayList<>());
        var roster = EnchantRollItems.roster(l.enchants().all());
        var cascade = new EnchantCandidatesLoader(quiet(new ArrayList<>())).load(new File(CONTENT, "enchant_candidates.yml"));
        WeaponDefinition staff = l.weapons().find("crystal_shard_staff").orElseThrow();
        var cls = GearItems.gearClassOf(staff);
        Random random = new Random(1221L);
        for (int i = 0; i < 500; i++) {
            EnchantState s = EnchantRoll.roll(staff.id(), staff.gearElement(), ShippedDurability.has(staff), cls, roster,
                    cascade, random::nextDouble);
            EnchantSlot unique = s.slots().get(EnchantRoll.WEAPON_SLOT);
            assertEquals(List.of(new EnchantCandidate("fragmentation", 0), new EnchantCandidate("sharp_crystals", 0)),
                    unique.candidates(), "roll " + i);
            assertEquals(EnchantSlot.NONE, unique.activeIndex());
        }
    }

    /** G5 at the real pools: a held staff's Sharp Crystals II is kept active; Fragmentation joins it, locked. */
    @Test
    void aHeldStaffConvertsAtTheRealPools() {
        Loaded l = load(new ArrayList<>());
        var roster = EnchantRollItems.roster(l.enchants().all());
        WeaponDefinition staff = l.weapons().find("crystal_shard_staff").orElseThrow();
        var cls = GearItems.gearClassOf(staff);
        EnchantState held = new EnchantState(List.of(
                new EnchantSlot(List.of(new EnchantCandidate("sharp_crystals", 2)), 0), EnchantSlot.empty(),
                EnchantSlot.empty(), EnchantSlot.empty()));
        var gear = new EnchantConversion.Gear(false, false,
                column -> EnchantRoll.poolForSlot(column, EnchantRollItems.slotZeroKey(staff), staff.gearElement(),
                        ShippedDurability.has(staff), cls, roster).stream().map(EnchantRoll.Rollable::enchantId).toList(),
                () -> { throw new AssertionError("step 3 draws nothing"); });
        var r = EnchantConversion.convert(2, held, gear, () -> null);
        assertEquals(new EnchantSlot(List.of(new EnchantCandidate("sharp_crystals", 2),
                new EnchantCandidate("fragmentation", 0)), 0), r.state().slots().get(0));
        assertEquals(0, r.refundPoints());
        assertTrue(r.changed());
    }

    /** G6: the line every cell and tooltip reads. WORDING: SEAT PLACEHOLDER 2026-12-21, Ben's words rearranged. */
    @Test
    void theLineIsBuiltFromTheFilesNumbers() {
        List<String> warnings = new ArrayList<>();
        EnchantDefinition d = fragmentation(load(warnings), warnings);
        Map<Integer, String> expected = Map.of(
                1, "Crystals split on impact, hitting all other targets within 3 blocks for 4 damage",
                2, "Crystals split on impact, hitting all other targets within 3 blocks for 8 damage",
                3, "Crystals split on impact, hitting all other targets within 3 blocks for 12 damage");
        for (var e : expected.entrySet()) {
            assertEquals(e.getValue(), EnchantEffectLine.bare(d, e.getKey(), GearClass.MAGE));
        }
    }
}
