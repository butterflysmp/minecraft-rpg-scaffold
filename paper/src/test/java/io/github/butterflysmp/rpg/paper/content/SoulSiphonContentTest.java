package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour;
import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.souls.SoulSiphon;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.paper.souls.SoulSiphonItems;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SOUL SIPHON, THE SHIPPED FILE (the seat's brief of 2026-12-20, F2, F6, F7). It loads; both numbers are the file's (the
 * extra souls [1, 3, 5] and the chance 20); it is Elemental, undead, universal; only the two undead weapons roll it, in
 * their Elemental column; the line a player reads; and the item read takes only the ACTIVE level.
 */
class SoulSiphonContentTest {

    private record Loaded(List<GearDefinition> gear, EnchantRegistry enchants) {}

    private static Loaded load() {
        Logger q = Logger.getLogger("SoulSiphonContentTest-" + System.nanoTime());
        q.setUseParentHandlers(false);
        File c = Path.of("src", "main", "resources", "content").toFile();
        var elements = new ElementLoader(q).loadAll(new File(c, "elements"));
        var w = new WeaponLoader(q).loadAll(new File(c, "weapons"));
        List<GearDefinition> gear = new ArrayList<>();
        gear.addAll(w.all());
        gear.addAll(new ShieldLoader(q).loadAll(new File(c, "shields")).all());
        gear.addAll(new ArmorLoader(q).loadAll(new File(c, "armor")).all());
        gear.addAll(new ToolLoader(q).loadAll(new File(c, "tools")).all());
        gear.addAll(new AccessoryLoader(q, 100.0).loadAll(new File(c, "accessories"), id -> false).all());
        EnchantRegistry enchants = EnchantLoader.withWeapons(q, id -> elements.find(id).isPresent(), w::find, false)
                .withTools(ShippedTools.ids()).loadAll(new File(c, "enchants"));
        return new Loaded(gear, enchants);
    }

    private static EnchantDefinition siphon(Loaded l) {
        return l.enchants().find("soul_siphon").orElseThrow(() -> new AssertionError("soul_siphon.yml did not load"));
    }

    /** F2: the shipped file, read for both numbers and its eligibility keys. */
    @Test
    void theShippedFileCarriesBothNumbers() {
        EnchantDefinition d = siphon(load());
        assertEquals("Soul Siphon", d.displayName());
        assertEquals(3, d.maxLevel());
        assertEquals(EnchantEffect.SOUL_SIPHON, d.effect());
        assertEquals(List.of(1, 3, 5), d.valueByLevel(), "the old game's extra souls at I, II, III");
        EnchantBehaviour.SoulSiphon b = (EnchantBehaviour.SoulSiphon) d.behaviour();
        assertEquals(20.0, b.chancePercent(), "the old game's 20%");
        assertEquals(0.2, b.chance());
        assertEquals("undead", d.element());
        assertNull(d.gearClass(), "universal");
        assertEquals(List.of(), d.weapons(), "no weapon:");
        assertTrue(!d.guaranteed());
        assertEquals("soul_torch", d.icon(), "SEAT PLACEHOLDER 2026-12-20");
    }

    /** The icon is no other enchant file's (the placeholder's one rule). */
    @Test
    void theIconIsNoOtherEnchantsIcon() {
        Loaded l = load();
        long same = l.enchants().all().stream().filter(d -> d.icon().equals("soul_torch")).count();
        assertEquals(1, same);
    }

    /** F7: the Elemental (slot 1) pool, over every shipped gear: soul_siphon exactly on the two undead weapons. */
    @Test
    void onlyTheTwoUndeadWeaponsRollIt_andOnlyInTheirElementalColumn() {
        Loaded l = load();
        var roster = EnchantRollItems.roster(l.enchants().all());
        List<String> rolling = new ArrayList<>();
        for (GearDefinition g : l.gear()) {
            GearClass cls = GearItems.gearClassOf(g);
            if (cls == null) continue;
            for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
                boolean in = EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(g), g.gearElement(),
                                ShippedDurability.has(g), cls, roster).stream()
                        .anyMatch(r -> r.enchantId().equals("soul_siphon"));
                if (in) {
                    assertEquals(EnchantRoll.UNIQUE_SLOT, slot, g.id() + ": the Elemental column only");
                    rolling.add(g.id());
                }
            }
        }
        assertEquals(List.of("revenant_repeater", "soul_knife"), rolling.stream().sorted().toList());
    }

    /** F6: the line every cell and tooltip reads, from the file's two numbers. WORDING: SEAT PLACEHOLDER 2026-12-20. */
    @Test
    void theLineIsBuiltFromTheTwoNumbers() {
        EnchantDefinition d = siphon(load());
        assertEquals("20% chance on a kill: +1 soul", EnchantEffectLine.bare(d, 1, GearClass.MELEE));
        assertEquals("20% chance on a kill: +3 souls", EnchantEffectLine.bare(d, 2, GearClass.RANGER));
        assertEquals("20% chance on a kill: +5 souls", EnchantEffectLine.bare(d, 3, GearClass.MELEE));
    }

    /** F3 at the item: only the ACTIVE candidate counts; a locked one and one not active in its column give none. */
    @Test
    void theItemReadTakesOnlyTheActiveLevel() {
        Loaded l = load();
        EnchantRegistry e = l.enchants();
        EnchantSlot empty = EnchantSlot.empty();
        EnchantState active = new EnchantState(List.of(empty,
                new EnchantSlot(List.of(new EnchantCandidate("soul_siphon", 2)), 0), empty, empty));
        assertEquals(new SoulSiphon.Held(2, 3, 0.2), SoulSiphonItems.heldFrom(active, e));
        EnchantState locked = new EnchantState(List.of(empty,
                new EnchantSlot(List.of(new EnchantCandidate("soul_siphon", 0)), EnchantSlot.NONE), empty, empty));
        assertEquals(SoulSiphon.Held.NONE, SoulSiphonItems.heldFrom(locked, e), "locked");
        EnchantState inactive = new EnchantState(List.of(empty,
                new EnchantSlot(List.of(new EnchantCandidate("soul_siphon", 3)), EnchantSlot.NONE), empty, empty));
        assertEquals(SoulSiphon.Held.NONE, SoulSiphonItems.heldFrom(inactive, e), "unlocked but not the active one");
        assertEquals(SoulSiphon.Held.NONE, SoulSiphonItems.heldFrom(EnchantState.empty(), e), "no enchant");
    }
}
