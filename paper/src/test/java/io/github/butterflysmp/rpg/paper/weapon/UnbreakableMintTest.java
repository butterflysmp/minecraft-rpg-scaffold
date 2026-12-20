package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantCandidate;
import io.github.butterflysmp.rpg.core.enchant.EnchantConversion;
import io.github.butterflysmp.rpg.core.enchant.EnchantSlot;
import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.content.ShippedDurability;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * U1 AND U4 OF UPDATE 6, AS BEHAVIOUR (Ben, 2026-12-20: "Make every weapon and armor item that uses durability unbreakable.
 * This does not include tools and the elytra"; shields, "Yes, unbreakable (Recommended)").
 *
 * <p>No unit test here can build an ItemStack ({@code new ItemStack(...)} throws without a server), so the mint's durability
 * write ({@code GearItems.applyDurability}, its meta-level form), the re-mint's wear carry ({@code GearItems.carryWear}) and
 * step 2's item half ({@code EnchantConversionItems.clearWearAtStepTwo}) are driven over a proxy {@code Damageable} meta that
 * records what was written ({@code EnchantLadderCarryTest}'s pattern). That each MINT reaches {@code applyDurability} is the
 * source pin in {@code DurabilityByRarityWiringTest}; a source pin cannot see a guard placed in front of the pinned call.
 */
class UnbreakableMintTest {

    private final Keys keys = new Keys((Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(),
            new Class<?>[]{Plugin.class}, (p, m, a) -> m.getName().equals("getName") || m.getName().equals("namespace") ? "rpg" : null));

    /** What the proxy meta holds: the item's own maximum and damage (null is none), the flag, the item flags, the PDC. */
    static final class Fake {
        Integer maxDamage;
        Integer damage;
        boolean unbreakable;
        final Set<ItemFlag> flags = EnumSet.noneOf(ItemFlag.class);
        final Map<NamespacedKey, Object> pdc = new HashMap<>();
        int otherWrites;   // any setter this test does not expect: lore, name, model...
    }

    static Damageable meta(Fake f) {
        PersistentDataContainer container = (PersistentDataContainer) Proxy.newProxyInstance(
                PersistentDataContainer.class.getClassLoader(), new Class<?>[]{PersistentDataContainer.class},
                (p, m, a) -> switch (m.getName()) {
                    case "set" -> { f.pdc.put((NamespacedKey) a[0], a[2]); yield null; }
                    case "get" -> f.pdc.get((NamespacedKey) a[0]);
                    case "remove" -> { f.pdc.remove((NamespacedKey) a[0]); yield null; }
                    case "has" -> f.pdc.containsKey((NamespacedKey) a[0]);
                    default -> null;
                });
        return (Damageable) Proxy.newProxyInstance(Damageable.class.getClassLoader(), new Class<?>[]{Damageable.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getPersistentDataContainer" -> container;
                    case "setMaxDamage" -> { f.maxDamage = (Integer) a[0]; yield null; }
                    case "hasMaxDamage" -> f.maxDamage != null;
                    case "getMaxDamage" -> f.maxDamage;
                    case "setDamage" -> { f.damage = (Integer) a[0]; yield null; }
                    case "resetDamage" -> { f.damage = null; yield null; }
                    case "hasDamage" -> f.damage != null && f.damage > 0;
                    case "getDamage" -> f.damage == null ? 0 : f.damage;
                    case "setUnbreakable" -> { f.unbreakable = (Boolean) a[0]; yield null; }
                    case "isUnbreakable" -> f.unbreakable;
                    case "addItemFlags" -> { f.flags.addAll(List.of((ItemFlag[]) a[0])); yield null; }
                    case "hasItemFlag" -> f.flags.contains((ItemFlag) a[0]);
                    case "hashCode" -> System.identityHashCode(p);
                    case "equals" -> p == a[0];
                    default -> {
                        if (m.getName().startsWith("set") || m.getName().startsWith("add")) f.otherWrites++;
                        yield m.getReturnType() == boolean.class ? false : m.getReturnType() == int.class ? 0 : null;
                    }
                });
    }

    private static final TrueTooltipsConsistencyTest.Content C = TrueTooltipsConsistencyTest.load();

    private static GearDefinition gear(String id) {
        for (GearDefinition g : C.weapons()) if (g.id().equals(id)) return g;
        for (GearDefinition g : C.armor()) if (g.id().equals(id)) return g;
        for (GearDefinition g : C.shields()) if (g.id().equals(id)) return g;
        Logger q = Logger.getLogger("UnbreakableMintTest-" + System.nanoTime());
        q.setUseParentHandlers(false);
        return new io.github.butterflysmp.rpg.paper.content.ToolLoader(q)
                .loadAll(new File("src/main/resources/content/tools")).find(id).orElseThrow();
    }

    private static Fake mint(String id) {
        Fake f = new Fake();
        GearDefinition g = gear(id);
        GearItems.applyDurability(meta(f), g, ShippedDurability.materialMaxOf(g), ShippedDurability.TABLE);
        return f;
    }

    // ------------------------------------------------------------------ U1, the mint

    @Test
    void aSwordABowArmourAndAShieldAreMintedUnbreakable_flagged_theLineHidden() {
        for (String id : List.of("iron_sword", "boltor", "diamond_chestplate", "shield", "skreel_spear", "buckler")) {
            Fake f = mint(id);
            assertNull(f.maxDamage, id + ": no maximum of its own");
            assertNull(f.damage, id + ": no damage");
            assertTrue(f.unbreakable, id + ": its material would wear, so the normal game's flag");
            assertTrue(f.flags.contains(ItemFlag.HIDE_UNBREAKABLE), id + ": its Unbreakable line hidden (SEAT PLACEHOLDER)");
        }
        // Mutation (EXECUTED 2026-12-20): delete the makeUnbreakable call in applyDurability's unbreakable arm -> red here,
        // "iron_sword: its material would wear, so the normal game's flag".
    }

    @Test
    void aStaffAndASlingshotGetNoFlag_theirMaterialHasNothingToWear() {
        for (String id : List.of("flint_staff", "slingshot", "gilded_slingshot", "bone_club")) {
            Fake f = mint(id);
            assertNull(f.maxDamage, id + ": no maximum (a slingshot had its rarity's until 2026-12-20)");
            assertFalse(f.unbreakable, id + ": a stick or a bone has no maximum; no flag is needed");
            assertFalse(f.flags.contains(ItemFlag.HIDE_UNBREAKABLE), id);
        }
    }

    @Test
    void aToolAndTheElytraKeepTheirRaritysMaximum_andAreNeverFlagged() {
        for (String id : List.of("iron_pickaxe", "shears", "elytra")) {
            Fake f = mint(id);
            GearDefinition g = gear(id);
            assertEquals(ShippedDurability.TABLE.maximumOf(g.rarity()), f.maxDamage, id + ": its rarity's maximum");
            assertEquals(0, f.damage, id + ": a damage of 0");
            assertFalse(f.unbreakable, id + ": never flagged");
            assertTrue(g instanceof ToolDefinition || (g instanceof ArmorDefinition a && a.wear() == ArmorDefinition.Wear.GLIDE));
        }
        // UnbreakableGear.of answering true for TOOL was mutated in core (UnbreakableGearTest, red); not run against this.
    }

    // ------------------------------------------------------------------ the readers: maxOf's rule

    @Test
    void aStackMarkedUnbreakableHasNoMaximum_evenWithItsMaterials() {
        assertEquals(OptionalInt.empty(), WeaponDurability.maximum(true, null, () -> 250), "a flagged iron sword: none");
        assertEquals(OptionalInt.empty(), WeaponDurability.maximum(true, 596, () -> 250), "even an old own maximum");
        assertEquals(OptionalInt.of(250), WeaponDurability.maximum(false, null, () -> 250), "CONTROL: unflagged, its material's");
        assertEquals(OptionalInt.of(596), WeaponDurability.maximum(false, 596, () -> 250), "CONTROL: its own first");
        // Mutation (EXECUTED 2026-12-20): drop the flag check from the three-argument maximum -> the first assertion reddens.
    }

    // ------------------------------------------------------------------ U4 a: the re-mint carry and step 2's item half

    @Test
    void aWornSwordReMintedArrivesWithNoWear_aWornPickaxeKeepsItsShare() {
        Fake old = new Fake();
        old.maxDamage = 596;
        old.damage = 595;   // broken
        Fake fresh = mint("iron_sword");
        GearItems.carryWear(meta(old), org.bukkit.Material.IRON_SWORD, meta(fresh), org.bukkit.Material.IRON_SWORD);
        assertNull(fresh.damage, "the broken sword arrives with no damage: it works again");

        Fake oldPick = new Fake();
        oldPick.maxDamage = 596;
        oldPick.damage = 298;
        Fake freshPick = mint("iron_pickaxe");
        GearItems.carryWear(meta(oldPick), org.bukkit.Material.IRON_PICKAXE, meta(freshPick), org.bukkit.Material.IRON_PICKAXE);
        assertEquals(298, freshPick.damage, "CONTROL: a tool keeps its wear across a re-mint, as before");
        // Mutation (EXECUTED 2026-12-20): drop the isUnbreakable return from carryWear -> the sword asks IRON_SWORD's
        // maximum (it has no own one), which throws without a server (ExceptionInInitializerError): red by an error, not
        // by the assertion. The pickaxe never asks its material.
    }

    private static final EnchantState SWORD = new EnchantState(List.of(
            new EnchantSlot(List.of(new EnchantCandidate("sweeping_edge", 1)), 0), EnchantSlot.empty(),
            new EnchantSlot(List.of(new EnchantCandidate("sharpness", 3), new EnchantCandidate("unbreaking", 2)), 0),
            new EnchantSlot(List.of(new EnchantCandidate("looting", 1)), 0)));

    /** U4 a and U5 together: a broken held sword at step 1, converted. Its damage cleared; nothing else of it moves. */
    @Test
    void stepTwoClearsTheDamage_andTouchesNothingElseOnTheItem() {
        Fake f = new Fake();
        f.maxDamage = 596;
        f.damage = 595;
        Damageable m = meta(f);
        EnchantItems.write(m, SWORD, keys);
        EnchantConversionItems.stamp(m, 1, keys);
        NamespacedKey score = keys.gearScore;
        f.pdc.put(score, 137);
        f.pdc.put(keys.weaponId, "iron_sword");
        Map<NamespacedKey, Object> before = new HashMap<>(f.pdc);

        GearDefinition sword = gear("iron_sword");
        EnchantConversion.Result r = EnchantConversion.convert(EnchantConversionItems.stepOf(m, keys), EnchantItems.read(m, keys),
                new EnchantConversion.Gear(false, true, column -> column >= 2 ? List.of("sharpness", "looting", "critical")
                        : List.of(), () -> 0.0), () -> null);
        int[] redraws = {0};
        EnchantConversionItems.writeConverted(m, r, keys, x -> redraws[0]++);
        EnchantConversionItems.clearWearAtStepTwo(m, r, sword, ShippedDurability.materialMaxOf(sword));

        assertNull(f.damage, "U4 a: damage cleared");
        assertNull(f.maxDamage, "no maximum of its own");
        assertTrue(f.unbreakable && f.flags.contains(ItemFlag.HIDE_UNBREAKABLE), "as the mint makes it");
        assertEquals(1262, r.refundPoints(), "Unbreaking II refunded: 352 + 910");
        EnchantState after = EnchantItems.read(m, keys);
        assertEquals(new EnchantSlot(List.of(new EnchantCandidate("sharpness", 3), new EnchantCandidate("looting", 0)), 0),
                after.slots().get(2), "Sharpness III kept and active; one locked replacement");
        assertEquals(SWORD.slots().get(0), after.slots().get(0), "U5: the other enchants and their levels");
        assertEquals(SWORD.slots().get(3), after.slots().get(3), "U5");
        assertEquals(EnchantConversion.CURRENT_STEP, EnchantConversionItems.stepOf(m, keys));
        Map<NamespacedKey, Object> afterPdc = new HashMap<>(f.pdc);
        afterPdc.remove(keys.enchantData);
        afterPdc.remove(keys.enchantStep);
        before.remove(keys.enchantData);
        before.remove(keys.enchantStep);
        assertEquals(before, afterPdc, "U5: the gear score, the id and every other key untouched");
        assertEquals(1, redraws[0], "redrawn once");
        assertEquals(0, f.otherWrites, "nothing else written onto the meta (name, lore, model) by these three calls");
    }

    @Test
    void stepTwoLeavesAToolsWearAlone_andAnItemAlreadyAtStepTwo() {
        Fake pick = new Fake();
        pick.maxDamage = 596;
        pick.damage = 300;
        EnchantConversion.Result fromOne = new EnchantConversion.Result(1, 2, EnchantState.empty(), List.of(), 0, false);
        EnchantConversionItems.clearWearAtStepTwo(meta(pick), fromOne, gear("iron_pickaxe"), 250);
        assertEquals(300, pick.damage, "a tool keeps its wear");
        assertEquals(596, pick.maxDamage);
        assertFalse(pick.unbreakable);

        Fake elytra = new Fake();
        elytra.maxDamage = 1365;
        elytra.damage = 10;
        EnchantConversionItems.clearWearAtStepTwo(meta(elytra), fromOne, gear("elytra"), 432);
        assertEquals(10, elytra.damage, "the elytra keeps its glide wear");

        Fake sword = new Fake();
        sword.damage = 7;
        EnchantConversion.Result already = new EnchantConversion.Result(2, 2, EnchantState.empty(), List.of(), 0, false);
        EnchantConversionItems.clearWearAtStepTwo(meta(sword), already, gear("iron_sword"), 250);
        assertEquals(7, sword.damage, "not at step 2: an item already converted is not touched again");
        // Mutations (EXECUTED 2026-12-20): drop the unbreakable check in clearWearAtStepTwo -> "a tool keeps its wear"; drop
        // its step check -> "not at step 2".
    }
}
