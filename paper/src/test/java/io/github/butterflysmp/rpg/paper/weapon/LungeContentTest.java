package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.CarriedVanillaLunge;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.paper.content.EnchantDefinition;
import io.github.butterflysmp.rpg.paper.content.EnchantLoader;
import io.github.butterflysmp.rpg.paper.content.EnchantRegistry;
import io.github.butterflysmp.rpg.paper.content.WeaponLoader;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * LUNGE (the seat's brief of 2026-12-14, N1 and N5), on the SHIPPED content: the file as loaded, where it rolls, and the
 * vanilla level a minted weapon carries, executed through {@link VanillaLungeItems#sources} over the loaded definitions
 * and core's {@link CarriedVanillaLunge}. Writing that level onto an {@code ItemMeta} needs a server; the call site is held
 * by {@code VanillaLungeWiringSignatureTest}, and the item itself is UNREAD until a boot.
 */
class LungeContentTest {

    private static final Set<String> ELEMENTS = Set.of("fire", "kinetic", "nature", "undead", "void", "water", "wither");
    private static final Path CONTENT = Path.of("src", "main", "resources", "content");
    // RESTATED 2026-12-18 (K1: + skreel_spear): the Skreel Spear is a netherite_spear with the same kinetic_weapon, so
    // lunge.yml lists it; until this date the seven vanilla spears.
    static final List<String> SPEARS = List.of("copper_spear", "diamond_spear", "golden_spear", "iron_spear",
            "netherite_spear", "skreel_spear", "stone_spear", "wooden_spear");

    private static Logger into(List<String> lines) {
        Logger log = Logger.getLogger("LungeContentTest-" + System.nanoTime());
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override public void publish(LogRecord r) { lines.add(r.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        });
        return log;
    }

    private static WeaponRegistry weapons() {
        List<String> warnings = new ArrayList<>();
        WeaponRegistry registry = new WeaponLoader(into(warnings)).loadAll(CONTENT.resolve("weapons").toFile());
        assertTrue(warnings.stream().noneMatch(w -> w.contains("Skipping")), "every shipped weapon loads: " + warnings);
        return registry;
    }

    private static EnchantRegistry enchants(List<String> warnings) {
        return EnchantLoader.withWeapons(into(warnings), ELEMENTS::contains, weapons()::find, false)
                .loadAll(CONTENT.resolve("enchants").toFile());
    }

    private static EnchantDefinition lunge() {
        List<String> warnings = new ArrayList<>();
        return enchants(warnings).find("lunge").orElseThrow(() -> new AssertionError("lunge did not load: " + warnings));
    }

    /** The enchant in slot 0, at this level, active (TrueTooltipsConsistencyTest.activeAt's shape). */
    private static EnchantState activeAt(int level) {
        return EnchantState.empty().addCandidate(0, "lunge").withLevel(0, 0, level).withActive(0, 0);
    }

    private static int carried(String weaponId, EnchantState state) {
        WeaponDefinition w = weapons().find(weaponId).orElseThrow();
        return CarriedVanillaLunge.level(VanillaLungeItems.sources(w, state, enchants(new ArrayList<>()).all()));
    }

    /** N1: the file, as loaded. */
    @Test
    void theFileLoadsAsTheBriefNamesIt() {
        EnchantDefinition l = lunge();
        assertEquals("Lunge", l.displayName());
        assertEquals(EnchantEffect.LUNGE, l.effect());
        assertEquals(CarriedVanillaLunge.VANILLA_MAX_LEVEL, l.maxLevel(), "vanilla's maximum level");
        assertEquals(new TreeSet<>(SPEARS), new TreeSet<>(l.weapons()), "all seven spears and the Skreel Spear (RESTATED 2026-12-18, K1)");
        assertFalse(l.guaranteed(), "not guaranteed");
    }

    /** N5: it rolls on exactly the seven spears, in the weapon slot only, on every shipped weapon and every slot. */
    @Test
    void itRollsOnExactlyTheSevenSpearsInTheWeaponSlot() {
        var roster = EnchantRollItems.roster(enchants(new ArrayList<>()).all());
        TreeSet<String> rolls = new TreeSet<>();
        int asked = 0;
        for (WeaponDefinition w : weapons().all()) {
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                asked++;
                boolean in = EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(w), w.gearElement(),
                        io.github.butterflysmp.rpg.paper.content.ShippedDurability.has(w), GearClass.of(w.weaponClass()),
                        roster).stream().anyMatch(r -> r.enchantId().equals("lunge"));
                if (in) {
                    assertEquals(EnchantRoll.WEAPON_SLOT, slot, w.id() + " offers it outside the weapon slot");
                    rolls.add(w.id());
                }
            }
        }
        assertEquals(new TreeSet<>(SPEARS), rolls);
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 -> 46
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 -> 47
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 -> 48
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 -> 49
        assertEquals(49 * EnchantRoll.SLOTS, asked, "CONTROL: every shipped weapon's every slot was asked");   // RESTATED 2026-12-22: 44 -> 45, + beehive. RESTATED 2026-12-19: 45 -> 44, - voidren_eye, deleted. RESTATED 2026-12-18 (K1): 44 -> 45, + skreel_spear. RESTATED 2026-12-18 (R2): 43 -> 44, + voidren_eye. RESTATED 2026-12-18 (R1): 42 -> 43, + whisper_of_the_void
    }

    /** N2 and N5: a spear carries vanilla's lunge at exactly our active level; none when inactive or absent. */
    @Test
    void aSpearCarriesVanillasLungeAtExactlyOurActiveLevel() {
        for (String spear : SPEARS) {
            for (int level = 1; level <= 3; level++) {
                assertEquals(level, carried(spear, activeAt(level)), spear + " at " + level);
            }
            assertEquals(0, carried(spear, EnchantState.empty()), spear + ": no Lunge");
            assertEquals(0, carried(spear, EnchantState.empty().addCandidate(0, "lunge").withLevel(0, 0, 2)),
                    spear + ": bought, not the active candidate");
            assertEquals(0, carried(spear, EnchantState.empty().addCandidate(0, "lunge")), spear + ": locked");
        }
    }

    /** N5: no other weapon ever carries it, even with an active Lunge written by hand (the /rpg enchant dev route). */
    @Test
    void noOtherWeaponEverCarriesIt() {
        int asked = 0;
        for (WeaponDefinition w : weapons().all()) {
            if (SPEARS.contains(w.id())) continue;
            asked++;
            assertEquals(0, carried(w.id(), activeAt(3)), w.id());
        }
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 45 - 8 -> 46 - 8
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 46 - 8 -> 47 - 8
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 47 - 8 -> 48 - 8
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 48 - 8 -> 49 - 8
        assertEquals(49 - 8, asked, "CONTROL: every other shipped weapon was asked");   // RESTATED 2026-12-22: 44 - 8 -> 45 - 8, + beehive. RESTATED 2026-12-19: 45 - 8 -> 44 - 8, - voidren_eye, deleted. RESTATED 2026-12-18 (K1): 44 - 7 -> 45 - 8, + skreel_spear, which carries it. RESTATED 2026-12-18 (R2): 43 -> 44, + voidren_eye. RESTATED 2026-12-18 (R1): 42 -> 43, + whisper_of_the_void
    }

    /** N1: the table line, at each level, from U1's read. SEAT PLACEHOLDER 2026-12-14. */
    @Test
    void theTableLineSaysWhatVanillasLungeDoes() {
        EnchantDefinition l = lunge();
        List<String> lines = new ArrayList<>();
        for (int level = 1; level <= 3; level++) lines.add(EnchantEffectLine.bare(l, level, GearClass.MELEE));
        lines.forEach(s -> System.out.println("LUNGE LINE " + s));
        assertEquals(List.of(
                "each jab lunges you forward; costs 1 durability and 1 hunger point; needs 7 food, and not riding, gliding or swimming",
                "each jab lunges you forward; costs 1 durability and 2 hunger points; needs 7 food, and not riding, gliding or swimming",
                "each jab lunges you forward; costs 1 durability and 3 hunger points; needs 7 food, and not riding, gliding or swimming"),
                lines);
    }
}
