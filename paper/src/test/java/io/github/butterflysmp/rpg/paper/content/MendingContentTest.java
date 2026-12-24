package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantEffect;
import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.paper.weapon.EnchantEffectLine;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import io.github.butterflysmp.rpg.paper.weapon.MendingItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MENDING, THE SHIPPED FILE (the seat's brief of 2026-12-20, update 6, E1, E3, E7). Ben: "Add Mending into the pool of common
 * enchants for tools", "Three levels, 2/3/4 durability per xp point picked up", and of the elytra, "Unbreaking and Mending".
 * The file loads with Ben's numbers; walked over ALL shipped gear by production's roster, pools and {@code has}, it is in the
 * pool of every tool and of the elytra and of nothing else; the line a player reads; and the item read takes only the ACTIVE
 * level.
 */
class MendingContentTest {

    private record Loaded(List<GearDefinition> gear, EnchantRegistry enchants, List<EnchantRoll.Rollable> roster) {}

    private static Loaded load() {
        Logger q = Logger.getLogger("MendingContentTest-" + System.nanoTime());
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
        return new Loaded(gear, enchants, EnchantRollItems.roster(enchants.all()));
    }

    private static EnchantDefinition mending(Loaded l) {
        return l.enchants().find("mending").orElseThrow(() -> new AssertionError("mending.yml did not load"));
    }

    /** E1: the shipped file, Ben's three numbers and its two eligibility keys. */
    @Test
    void theShippedFileCarriesBensNumbers() {
        EnchantDefinition d = mending(load());
        assertEquals("Mending", d.displayName());
        assertEquals(3, d.maxLevel(), "BEN: \"Three levels\"");
        assertEquals(EnchantEffect.MENDING, d.effect());
        assertEquals(List.of(2, 3, 4), d.valueByLevel(), "BEN: \"2/3/4 durability per xp point picked up\"");
        assertNull(d.gearClass(), "universal");
        assertTrue(d.gearClasses().isEmpty(), "no class list");
        assertEquals(EnchantRoll.Requires.DURABILITY, d.requires(), "requires: durability, as Unbreaking");
        assertNull(d.element(), "no element: a Common enchant");
        assertEquals(List.of(), d.weapons(), "no weapon:");
        assertNull(d.behaviour(), "a stat: no behaviour block");
        assertTrue(d.rollable());
        assertEquals("experience_bottle", d.icon(), "SEAT PLACEHOLDER 2026-12-20");
    }

    /** No flavor line (Ben's alone, CLAUDE.md), and the icon is no other enchant file's. */
    @Test
    void noFlavorLine_andTheIconIsNoOtherEnchantsIcon() throws Exception {
        String raw = Files.readString(Path.of("src", "main", "resources", "content", "enchants", "mending.yml"));
        assertFalse(raw.lines().anyMatch(line -> line.startsWith("flavor")), "no flavor: key");
        assertTrue(raw.contains("value_by_level: [2, 3, 4]"), "CONTROL: the read file is the shipped one");
        Loaded l = load();
        assertEquals(1, l.enchants().all().stream().filter(d -> d.icon().equals("experience_bottle")).count());
    }

    private static boolean offers(GearDefinition g, EnchantRoll.Has has, List<EnchantRoll.Rollable> roster) {
        GearClass cls = GearItems.gearClassOf(g);
        for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
            if (EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(g), g.gearElement(), has, cls, roster).stream()
                    .anyMatch(r -> r.enchantId().equals("mending"))) return true;
        }
        return false;
    }

    /**
     * E1 AND REPORT B, WALKED OVER ALL SHIPPED GEAR: Mending is in the pool of every tool and of the elytra, and of nothing
     * else, in any column. {@code requires: durability} ALONE gates it (it is universal): the walk drives production's
     * {@code EnchantRollItems.has} both as minted and with the item's durability forced true (a held piece minted before
     * update 6, which still carries a maximum), and it is {@code has}'s unbreakable check that keeps it off every weapon,
     * shield and hit-worn piece in the second case.
     */
    @Test
    void mendingIsInThePoolOfEveryToolAndTheElytra_andOfNothingElse() {
        Loaded l = load();
        TreeSet<String> offered = new TreeSet<>();
        TreeMap<String, Integer> byKind = new TreeMap<>();
        int tools = 0;
        for (GearDefinition g : l.gear()) {
            boolean shouldOffer = g instanceof ToolDefinition
                    || (g instanceof ArmorDefinition a && a.wear() == ArmorDefinition.Wear.GLIDE);
            if (g instanceof ToolDefinition) tools++;
            boolean asMinted = offers(g, ShippedDurability.has(g), l.roster());
            boolean asHeldBefore = offers(g, EnchantRollItems.has(g, id -> false, true), l.roster());
            if (!(g instanceof AccessoryDefinition)) {
                assertEquals(shouldOffer, asHeldBefore, g.id() + ": durability forced true, the definition decides");
            }
            assertEquals(shouldOffer, asMinted, g.id() + " (" + g.getClass().getSimpleName() + ", " + g.material() + ")");
            if (asMinted) offered.add(g.id());
            byKind.merge(g.getClass().getSimpleName() + (asMinted ? " offers" : " never"), 1, Integer::sum);
        }
        System.out.println("MENDING POOLS " + byKind + " offered=" + offered);
        assertEquals(29, tools, "CONTROL: the 29 shipped tools");
        assertEquals(30, offered.size(), "the 29 tools and the elytra");
        assertTrue(offered.contains("elytra") && offered.contains("shears") && offered.contains("netherite_axe"), offered.toString());
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 119 -> 120
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 120 -> 121
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 121 -> 122
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 122 -> 123
        assertEquals(123, l.gear().size(), "CONTROL: the 123 shipped gear");   // RESTATED 2026-12-22: + beehive, 118 -> 119
    }

    /** "The pool of common enchants": a tool's and the elytra's Common columns hold it, beside Unbreaking. */
    @Test
    void itSitsInTheCommonColumnsBesideUnbreaking() {
        Loaded l = load();
        for (String id : List.of("iron_pickaxe", "elytra")) {
            GearDefinition g = l.gear().stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
            List<String> normal = EnchantRoll.normalPoolFor(ShippedDurability.has(g), GearItems.gearClassOf(g), l.roster())
                    .stream().map(EnchantRoll.Rollable::enchantId).toList();
            assertTrue(normal.contains("mending") && normal.contains("unbreaking"), id + ": " + normal);
        }
    }

    /** E7: the line, at each level (SEAT PLACEHOLDER 2026-12-20). */
    @Test
    void theLineAPlayerReads() {
        EnchantDefinition d = mending(load());
        for (int level = 1; level <= 3; level++) {
            assertEquals(" (restores " + (level + 1) + " durability per XP point picked up)",
                    EnchantEffectLine.of(d, level, GearClass.TOOL), "level " + level);
        }
    }

    /** E3: only an ACTIVE Mending counts, at its level's rate. */
    @Test
    void theItemReadTakesOnlyTheActiveLevel() {
        Loaded l = load();
        EnchantState unlocked = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                new EnchantSlot(List.of(new EnchantCandidate("unbreaking", 2), new EnchantCandidate("mending", 3)), 1)));
        assertEquals(new MendingItems.Held(3, 4), MendingItems.heldFrom(unlocked, l.enchants()));
        EnchantState levelTwo = unlocked.withLevel(2, 1, 2);
        assertEquals(new MendingItems.Held(2, 3), MendingItems.heldFrom(levelTwo, l.enchants()));
        EnchantState notSelected = unlocked.withActive(2, 0);
        assertEquals(MendingItems.Held.NONE, MendingItems.heldFrom(notSelected, l.enchants()), "another candidate is active");
        EnchantState locked = unlocked.withLevel(2, 1, 0);
        assertEquals(MendingItems.Held.NONE, MendingItems.heldFrom(locked, l.enchants()), "locked (level 0)");
        assertEquals(MendingItems.Held.NONE, MendingItems.heldFrom(EnchantState.empty(), l.enchants()));
        assertEquals(MendingItems.Held.NONE, MendingItems.heldFrom(unlocked, new EnchantRegistry()), "unknown id: nothing");
        // BOUND BY EFFECT: another enchant with a non-zero curve (Critical, [5, 10, 15]), active, mends nothing.
        // Mutation (EXECUTED 2026-12-20): drop "def.effect() != EnchantEffect.MENDING" from heldFrom -> green WITHOUT this
        // row; with it, red (Held[level=2, perPoint=10]).
        EnchantState critical = new EnchantState(List.of(EnchantSlot.empty(), EnchantSlot.empty(),
                new EnchantSlot(List.of(new EnchantCandidate("critical", 2)), 0)));
        assertEquals(MendingItems.Held.NONE, MendingItems.heldFrom(critical, l.enchants()), "an active Critical mends nothing");
    }
}
