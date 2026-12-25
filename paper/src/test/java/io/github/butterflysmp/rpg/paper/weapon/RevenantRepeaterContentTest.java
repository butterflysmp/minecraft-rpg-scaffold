package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.ability.effect.DamagePayload;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.HeldWeaponSouls;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.ElementLoader;
import io.github.butterflysmp.rpg.paper.content.ElementRegistry;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.ShippedDurability;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * THE REVENANT REPEATER (the seat's R1 to R6, 2026-11-29). Its file as loaded (BEN's numbers, NO quiver), its shot (one
 * soul, 16 ticks, a particles-only homing wisp), its harvesting (R3, a placeholder), its tooltip WHOLE beside the
 * Boltor's (no quiver or reload line), and its enchant pools beside the Boltor's (the two quiver enchants never roll on
 * it, by the {@code requires:} filter the pool already reads: R6).
 */
class RevenantRepeaterContentTest {

    private static final Path CONTENT = Path.of("src", "main", "resources", "content");

    private static Logger quiet(List<String> warnings) {
        Logger log = Logger.getLogger("RevenantRepeaterContentTest-" + System.nanoTime());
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

    private static WeaponRegistry weapons(List<String> warnings) {
        return new WeaponLoader(quiet(warnings)).loadAll(CONTENT.resolve("weapons").toFile());
    }

    private static WeaponDefinition repeater(List<String> warnings) {
        return weapons(warnings).find("revenant_repeater").orElseThrow(() -> new AssertionError("did not load: " + warnings));
    }

    /** R1: BEN's numbers; NO quiver and NO reload, the declared state (NO_QUIVER), no ammo; no warning. */
    @Test
    void itLoadsWithBensNumbers_andNoQuiver() {
        List<String> warnings = new ArrayList<>();
        WeaponDefinition r = repeater(warnings);
        assertEquals(List.of(), warnings.stream().filter(w -> w.contains("revenant")).toList());
        assertEquals("Revenant Repeater", r.displayName());
        assertEquals(WeaponClass.RANGER, r.weaponClass());
        assertEquals(Rarity.RARE, r.rarity());
        assertEquals("undead", r.element());
        assertEquals("crossbow", r.material());
        assertEquals(38.0, r.attackDamage());
        assertEquals(WeaponDefinition.NO_QUIVER, r.quiverSize());
        assertEquals(0, r.reloadTicks());
        assertFalse(r.hasQuiver(), "no magazine: StatsBarSystem.heldMagazine filters on this, so the HUD shows no quiver");
        assertFalse(r.hasReload());
        // REMOVED 2026-12-23 (u8/f-free-reload, R1; Ben: "Crossbows do not need arrows in the inventory."): one assertion, that its
        // ammo() was the default. No weapon has an ammunition now, so there is no default to read.
        assertEquals(Optional.empty(), r.craftResult(), "loot only: no vanilla craft mints it");
        assertEquals(List.of("It holds no bolts.", "It fires what it has kept."), r.flavor(), "SEAT PLACEHOLDER");
        assertTrue(weapons(new ArrayList<>()).find("boltor").orElseThrow().hasQuiver(), "CONTROL: the Boltor has one");
    }

    /** R2, R4, R5: one soul, 16 ticks, a homing wisp with no body and no item, undead weapon damage, knockback 0.1. */
    @Test
    void itsShot() {
        WeaponDefinition r = repeater(new ArrayList<>());
        assertEquals(List.of("right_click"), r.triggers().stream().map(t -> t.input()).toList(), "one input: right-click");
        var shot = r.triggers().getFirst().ability();
        assertEquals(new ResourceCost(ResourceCost.SOULS, 1), shot.cost(), "BEN: 1 soul per shot");
        assertEquals(16, shot.cooldownTicks(), "the seat's 16, on the 4-tick grid");
        assertEquals(0, shot.cooldownTicks() % 4);
        CastSpec.Projectile p = assertInstanceOf(CastSpec.Projectile.class, shot.cast());
        assertEquals(1.25, p.speed());
        assertEquals(0.0, p.gravity());
        assertEquals(26, p.maxLifetimeTicks());
        assertEquals(32.5, p.speed() * p.maxLifetimeTicks(), "the exact reach: 26 traced segments of 1.25");
        assertNull(p.body(), "no arrow (R5)");
        assertNull(p.item(), "no item body (R5): particles only");
        assertEquals("revenant_trail", p.trail());
        assertEquals(new CastSpec.Homing(0.45, 0.0, 6.0), p.homing(), "RevenantWispHomingTest's LERP, and the seat's 0 and 6");
        assertEquals(List.of(new EffectSpec.Visual("revenant_impact"), new EffectSpec.WeaponDamage("undead"),
                new EffectSpec.Knockback(0.1)), shot.onHit(), "no status; knockback by the standing ruling");
        assertTrue(DamagePayload.isBasicAttack(shot.onHit()), "a basic attack: its refusal is silent (RpgListeners)");
        assertEquals(List.of(new EffectSpec.Visual("revenant_cast")), shot.onCast());
    }

    /** R3: +1 Soul Harvesting, held in the main hand; no max souls of its own. */
    @Test
    void itsHarvesting() {
        WeaponDefinition r = repeater(new ArrayList<>());
        assertEquals(1.0, r.soulHarvesting());
        assertEquals(Map.of("weapon:MAIN_HAND", 1.0), HeldWeaponSouls.sources(Optional.of(r), false));
        assertEquals(Map.of(), HeldWeaponSouls.sources(Optional.of(r), true), "broken, none");
    }

    /** R1 and R3: the tooltip WHOLE at score 100, and the Boltor's beside it, whose quiver and reload lines it lacks. */
    @Test
    void theTooltipWhole_beside_theBoltors() {
        ElementRegistryHolder h = new ElementRegistryHolder();
        List<String> lore = TrueTooltipsConsistencyTest.plain(WeaponLore.build(repeater(new ArrayList<>()), h.elements,
                OptionalInt.empty(), OptionalInt.empty(), OptionalInt.of(100)));
        System.out.println("RR1 TOOLTIP " + lore);
        // "Attack Speed: 1.3": the seat's 16 ticks is 20 / 16 = 1.25 a second, shown to one decimal (BEN asked 1.2).
        // O1 (2026-12-12; BEN: "Name, GS, Element, ..."): the score line above the element; the element led until then.
        assertEquals(List.of("Gear Score: 100", "Undead", "", "Ranged Damage: 38", "Attack Speed: 1.3", "+1 Soul Harvesting",
                "", "It holds no bolts.", "It fires what it has kept.", "", "Rare Ranged Weapon"), lore);
        assertTrue(lore.stream().noneMatch(l -> l.startsWith("Quiver") || l.startsWith("Magazine") || l.startsWith("Reload")), "no quiver, no reload");
        List<String> boltor = TrueTooltipsConsistencyTest.plain(WeaponLore.build(weapons(new ArrayList<>()).find("boltor")
                .orElseThrow(), h.elements, OptionalInt.empty(), OptionalInt.empty(), OptionalInt.of(100)));
        System.out.println("RR1 BOLTOR " + boltor);
        // READ 2026-11-29: a weapon's TOOLTIP carries the magazine ("Quiver: --/8") and never a reload line; the reload time
        // is a STATS SHEET line (StatsSheet, gated on hasQuiver like the HUD's quiver field), so "no reload line" holds there.
        assertTrue(boltor.contains("Magazine: --/8"), "CONTROL: the needle finds the Boltor's magazine line (T2, 2026-12-05): " + boltor);
        assertTrue(boltor.stream().noneMatch(l -> l.startsWith("Reload")), "and no weapon tooltip has a reload line");
    }

    private static final class ElementRegistryHolder {
        final ElementRegistry elements =
                new ElementLoader(quiet(new ArrayList<>())).loadAll(CONTENT.resolve("elements").toFile());
    }

    private static List<String> ids(List<EnchantRoll.Rollable> pool) {
        return pool.stream().map(EnchantRoll.Rollable::enchantId).toList();
    }

    /** The three pools as `rpg enchant pool` prints them (roster order), for one weapon. */
    private static List<String> pools(WeaponDefinition w, WeaponRegistry all) {
        var enchants = EnchantLoader.withWeapons(quiet(new ArrayList<>()), id -> true, all::find, false)
                .loadAll(CONTENT.resolve("enchants").toFile());
        var roster = EnchantRollItems.roster(enchants.all());
        GearClass gc = GearItems.gearClassOf(w);
        EnchantRoll.Has has = ShippedDurability.has(w);
        return List.of("Pool: " + String.join(", ", ids(EnchantRoll.normalPoolFor(has, gc, roster))),
                "Unique pool: " + String.join(", ", ids(EnchantRoll.uniquePoolFor(w.gearElement(), has, gc, roster))),
                "Weapon pool: " + String.join(", ", ids(EnchantRoll.weaponPoolFor(EnchantRollItems.slotZeroKey(w), has, gc, roster))));
    }

    /**
     * R6: the quiver enchants (Expanded Quiver, `requires: quiver`; Deft Hands, `requires: reload`) never roll on it, by
     * the filter the pool already reads (EnchantRollItems.has); every other ranger enchant rolls as on the Boltor.
     */
    @Test
    void theEnchantPools_beside_theBoltors() {
        WeaponRegistry all = weapons(new ArrayList<>());
        List<String> mine = pools(all.find("revenant_repeater").orElseThrow(), all);
        List<String> boltor = pools(all.find("boltor").orElseThrow(), all);
        System.out.println("RR1 POOLS " + mine + " BOLTOR " + boltor);
        // RESTATED 2026-12-20 (unbreakable gear, update 6): durability false, every weapon being unbreakable.
        assertEquals(new EnchantRoll.Has(false, false, true, false, false), ShippedDurability.has(all.find("revenant_repeater").orElseThrow()));
        assertFalse(mine.getFirst().contains("expanded_quiver") || mine.getFirst().contains("deft_hands"), mine.getFirst());
        // 2026-12-07 (the seat's E1): Expanded Quiver rolls on leggings, on no weapon, so Deft Hands is the control alone.
        assertTrue(boltor.getFirst().contains("deft_hands") && !boltor.getFirst().contains("expanded_quiver"),
                "CONTROL: Deft Hands rolls on the Boltor, Expanded Quiver on no weapon: " + boltor.getFirst());
        // 2026-12-07 (M1): Extended Mag (requires: quiver) never rolls on it either; it rolls on the Boltor.
        assertTrue(boltor.getFirst().contains("extended_mag") && !mine.getFirst().contains("extended_mag"), mine.getFirst());
        List<String> boltorWithout = List.of(boltor.getFirst().replace("deft_hands, ", "").replace("extended_mag, ", ""));
        assertEquals(boltorWithout.getFirst(), mine.getFirst(), "every other normal enchant as on the Boltor");
        // CHANGED 2026-12-20 (Soul Siphon, update 6; Ben: "Those two, Elemental column"): its unique pool was empty.
        // CHANGED 2026-12-20 (Looting and Critical, update 6): + looting, in every weapon's Common pool.
        // RESTATED 2026-12-20 (unbreakable gear, update 6): - unbreaking, which rolls only on tools and the elytra now.
        assertEquals(List.of("Pool: looting, power", "Unique pool: soul_siphon", "Weapon pool: "), mine, "the pools, whole");
    }

    /** Loot only (BEN: "Yes"): no recipe and no loot or dev source names it; controls find one that is named. */
    @Test
    void itIsObtainedByNoRecipeAndNoLootSource() throws IOException {
        for (String dir : List.of("recipes", "loot")) {
            List<Path> files;
            try (Stream<Path> s = Files.list(CONTENT.resolve(dir))) {
                files = s.filter(p -> p.toString().endsWith(".yml")).toList();
            }
            assertFalse(files.isEmpty(), dir);
            boolean controlHit = false;
            for (Path p : files) {
                String t = Files.readString(p, StandardCharsets.UTF_8);
                assertFalse(t.contains("revenant_repeater"), p.getFileName() + " names it");
                controlHit |= t.contains("flint_staff");
            }
            assertTrue(controlHit, "CONTROL: the search finds a weapon " + dir + " does name");
        }
        assertTrue(new File(CONTENT.resolve("weapons").toFile(), "revenant_repeater.yml").isFile());
    }
}
