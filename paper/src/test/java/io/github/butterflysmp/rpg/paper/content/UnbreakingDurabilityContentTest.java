package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.enchant.EnchantRoll;
import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.weapon.EnchantRollItems;
import io.github.butterflysmp.rpg.paper.weapon.GearItems;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E3 EXECUTED ON SHIPPED CONTENT (the seat's brief, 2026-12-11; Ben: "Unbreaking shouldn't be available on magic weapons as
 * they don't have durability"). Every shipped gear, loaded by the production loaders, its pools built by production's
 * {@code EnchantRoll} with production's roster and {@code EnchantRollItems.has}, its durability from
 * {@link ShippedDurability} (vanilla 26.3's max_damage, measured) through core's {@code Durability.isDurable}.
 */
class UnbreakingDurabilityContentTest {

    /**
     * THE ITEMS THAT LOSE UNBREAKING (E3): every shipped item offered it before U1 whose material has no durability. The
     * seat's read named every mage weapon and these six others; this is the executed list, and it agrees.
     */
    private static final List<String> LOSE_UNBREAKING = List.of(
            "beehive",   // ADDED 2026-12-22 (the Beehive): bee_nest has no max_damage (ShippedDurability). Sorted.
            "blast_fungus", "blaze_kings_staff", "blaze_lantern", "bone_club", "bone_whistle", "broken_bottle",
            // RESTATED 2026-12-12 (W3): - slingshot, - gilded_slingshot: each stick now carries its own durability (SlingshotItems). Sorted.
            "crystal_shard_staff", "cursed_emerald", "flint_staff", "knell_beam", "lapis_staff",
            // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): a stick has no max_damage (ShippedDurability). Sorted
            // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): a nautilus shell has no max_damage (ShippedDurability). Sorted
            "living_lantern", "mini_golem_seeds", "overgrown_totem", "rotten_scepter");   // 2026-12-18 (R2): + voidren_eye, popped_chorus_fruit has no max_damage (ShippedDurability). Sorted. RESTATED 2026-12-19: - voidren_eye, deleted

    /** The normal slots a roll fills: {@code EnchantRoll.kindOf} names slots 2 and 3 NORMAL. */
    private static final int NORMAL_SLOTS = 2;

    private record Loaded(List<GearDefinition> gear, List<EnchantRoll.Rollable> roster,
                          java.util.function.Predicate<String> rides) {}

    private static Loaded load() {
        Logger q = Logger.getLogger("UnbreakingDurabilityContentTest-" + System.nanoTime());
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
                .loadAll(new File(c, "enchants"));
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 119 -> 120
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 120 -> 121
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 121 -> 122
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 122 -> 123
        assertEquals(123, gear.size(), "CONTROL: the 123 shipped gear UniqueSlotContentTest counts loaded (RESTATED 2026-12-22: 118 -> 119, + beehive; RESTATED 2026-12-19: 117 -> 118, + the elytra; RESTATED 2026-12-19: 118 -> 117, - voidren_eye, deleted; RESTATED 2026-12-19: 114 -> 118, + the four voidren pieces; RESTATED 2026-12-18, Ben: + buckler, 113 -> 114; RESTATED 2026-12-18, K1: 112 -> 113, + skreel_spear; RESTATED 2026-12-18, R2: 111 -> 112, + voidren_eye; RESTATED 2026-12-18, R1: 110 -> 111, + whisper_of_the_void; RESTATED 2026-12-14: 103 -> 110, + the seven spears; RESTATED 2026-12-12, B7: 100 -> 103, + the three gilded weapons)");
        assertTrue(enchants.find("unbreaking").isPresent(), "CONTROL: unbreaking loaded");
        return new Loaded(gear, EnchantRollItems.roster(enchants.all()), ShippedRides.over(w));
    }

    private static List<String> normal(GearDefinition g, EnchantRoll.Has has, List<EnchantRoll.Rollable> roster) {
        GearClass cls = GearItems.gearClassOf(g);
        if (cls == null) return List.of();
        return EnchantRoll.normalPoolFor(has, cls, roster).stream().map(EnchantRoll.Rollable::enchantId).toList();
    }

    private static boolean inAnyPool(GearDefinition g, EnchantRoll.Has has, List<EnchantRoll.Rollable> roster, String id) {
        GearClass cls = GearItems.gearClassOf(g);
        if (cls == null) return false;
        for (int slot = 0; slot < EnchantRoll.SLOTS; slot++) {
            if (EnchantRoll.poolForSlot(slot, EnchantRollItems.slotZeroKey(g), g.gearElement(), has, cls, roster).stream()
                    .anyMatch(r -> r.enchantId().equals(id))) return true;
        }
        return false;
    }

    /**
     * THE TABLE, EXECUTED: every item with durability still offers Unbreaking in its normal slots; every item without is
     * never offered it in any slot. Printed as {@code E3 <id> <material> <max> <durable> <now> <after> <slots>}, where
     * "now" is the normal pool with durability ignored (U1's requirement met by every item, as before it existed).
     */
    @Test
    void everyDurableItemOffersUnbreaking_andNoOtherItemEver() {
        Loaded l = load();
        List<String> lost = new ArrayList<>();
        int durableOffered = 0;
        int accessories = 0;
        for (GearDefinition g : l.gear()) {
            boolean durable = ShippedDurability.of(g);
            EnchantRoll.Has has = ShippedDurability.has(g, l.rides());
            // RESTATED 2026-12-21 (Smelting Touch, update 7): the sixth quantity, mining loot, is carried across as it is (a
            // digging tool offers Fortune either way); only durability is ignored.
            // RESTATED 2026-12-21 (Mark, update 7): the seventh, a directed summon, is carried across the same way.
            EnchantRoll.Has ignoringDurability = new EnchantRoll.Has(has.reload(), has.quiver(), has.wielderHit(), has.ride(), true,
                    has.miningLoot(), has.directSummon());
            List<String> now = normal(g, ignoringDurability, l.roster());
            List<String> after = normal(g, has, l.roster());
            System.out.println("E3 " + g.id() + " " + g.material() + " " + ShippedDurability.maxOf(g) + " " + durable
                    + " " + now.size() + " " + after.size() + " " + NORMAL_SLOTS + " " + now);
            if (g instanceof AccessoryDefinition) {
                accessories++;
                assertEquals(List.of(), now, g.id() + ": an accessory is offered nothing (ruling A4)");
                continue;
            }
            assertTrue(now.contains("unbreaking"), g.id() + ": every gear but an accessory was offered it before U1");
            if (durable) {
                assertTrue(after.contains("unbreaking"), g.id() + " has durability and still offers Unbreaking");
                assertEquals(now, after, g.id() + ": nothing else moves on an item with durability");
                durableOffered++;
            } else {
                assertFalse(inAnyPool(g, has, l.roster(), "unbreaking"), g.id() + " has no durability: never offered, in any slot");
                List<String> expected = new ArrayList<>(now);
                expected.remove("unbreaking");
                // 2026-12-20 (Mending, update 6): Mending requires durability as Unbreaking does, so it leaves with it.
                assertFalse(inAnyPool(g, has, l.roster(), "mending"), g.id() + " has no durability: never offered Mending");
                expected.remove("mending");
                assertEquals(expected, after, g.id() + ": Unbreaking alone leaves; nothing else moves");
                lost.add(g.id());
            }
        }
        lost.sort(null);
        // RESTATED 2026-12-20 (unbreakable gear, update 6; Ben: "Make every weapon and armor item that uses durability
        // unbreakable. This does not include tools and the elytra"): every weapon, shield and hit-worn armour piece on a
        // durable material, and both slingshots (durable as slingshots from 2026-12-12), is not durable now, and loses
        // Unbreaking with the thirteen above (UnbreakableGearPoolsContentTest holds the whole rule). They are taken out by
        // the rule and counted, so the thirteen stay the list they were.
        List<String> madeUnbreakable = new ArrayList<>();
        int onDurableMaterial = 0;
        for (GearDefinition g : l.gear()) {
            if (!GearItems.unbreakable(g) || LOSE_UNBREAKING.contains(g.id())) continue;
            madeUnbreakable.add(g.id());
            if (ShippedDurability.materialMaxOf(g) > 0) onDurableMaterial++;
        }
        lost.removeAll(madeUnbreakable);
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): on an iron sword: 69 -> 70
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): on a bow: 70 -> 71
        assertEquals(71, madeUnbreakable.size(), "the shipped gear that had durability and is unbreakable now");
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 67 -> 68
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 68 -> 69
        assertEquals(69, onDurableMaterial, "all but the two slingshots, whose stick has no vanilla maximum");
        assertEquals(LOSE_UNBREAKING, lost);
        assertEquals(6, accessories, "CONTROL: the six accessories UniqueSlotContentTest counts");
        // RESTATED 2026-12-23 (u8/h-rusty-sword: + rusty_sword): 119 -> 120, the gear counted at load()
        // RESTATED 2026-12-24 (u8/i-tattered-bow: + tattered_bow): 120 -> 121, the gear counted at load()
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): 121 -> 122, the gear counted at load()
        // RESTATED 2026-12-24 (u8/k-overgrown-totem: + overgrown_totem): 122 -> 123, the gear counted at load()
        assertEquals(123 - 6 - LOSE_UNBREAKING.size() - madeUnbreakable.size(), durableOffered,
                "every other item has durability and keeps it: the 29 tools and the elytra");
        assertEquals(30, durableOffered);   // RESTATED 2026-12-19 (117 -> 118 gear, + the elytra, which has durability, 432 vanilla). RESTATED 2026-12-19 (118 -> 117 gear, - voidren_eye, deleted, which had no durability and was in LOSE_UNBREAKING, so durable is unchanged). RESTATED 2026-12-19 (114 -> 118 gear, + the four voidren pieces, diamond armour with durability, so durable +4). RESTATED 2026-12-18 (Ben: + buckler: 113 -> 114 gear, a shield with durability, so durable +1). RESTATED 2026-12-18 (K1: 112 -> 113 gear, + skreel_spear, a netherite_spear with durability, so durable +1). // RESTATED 2026-12-18 (R2: 111 -> 112 gear, + voidren_eye, no durability, so in LOSE_UNBREAKING: durable unchanged). // RESTATED 2026-12-18 (R1: 110 -> 111 gear, + whisper_of_the_void, a bow, durable). // RESTATED 2026-12-14 (103 -> 110 gear, + the seven spears, every one durable). // RESTATED 2026-12-12 (W3: 82 -> 84 durable, + the slingshot and the gilded slingshot, as LOSE_UNBREAKING loses them). // RESTATED 2026-12-12 (B7: 100 -> 103 gear; 80 -> 82 durable, + the gilded bow and crossbow)
    }

    /**
     * U3: NO ITEM IS LEFT SHORT. With Unbreaking gone, every gear that rolls still has at least one normal candidate, so
     * each of its {@link #NORMAL_SLOTS} normal slots is offered one (the cascade's last tier is certain, and each slot draws
     * from a fresh copy of the pool). CC'S CALL, OPEN FOR THE SEAT: "fill" is read as "no normal slot left empty". Read as
     * "as many DISTINCT candidates as slots", the eleven items left with one would be short; they are pinned by name.
     */
    @Test
    void noItemIsLeftWithAnEmptyNormalSlot() {
        Loaded l = load();
        TreeSet<String> one = new TreeSet<>();
        for (GearDefinition g : l.gear()) {
            if (g instanceof AccessoryDefinition) continue;
            List<String> after = normal(g, ShippedDurability.has(g, l.rides()), l.roster());
            assertFalse(after.isEmpty(), g.id() + " would be left with an empty normal slot");
            if (after.size() < NORMAL_SLOTS && LOSE_UNBREAKING.contains(g.id())) one.add(g.id());
        }
        // RESTATED 2026-12-20 (Looting and Critical, update 6): NONE. Each of the ten below was a weapon, and Looting is now a
        // second normal candidate on every weapon, so none is left with one. It was: blast_fungus, blaze_kings_staff,
        // bone_club, broken_bottle, crystal_shard_staff, cursed_emerald, flint_staff, knell_beam, lapis_staff, living_lantern.
        assertEquals(new TreeSet<String>(),
                one,   // RESTATED 2026-12-12 (W3): - slingshot, - gilded_slingshot, which keep unbreaking now. (B7 had added gilded_slingshot.)
                "the items U1 leaves with ONE normal candidate");
    }

    /** The seat's read, executed: every shipped MAGE weapon has no durability, so every one loses Unbreaking. */
    @Test
    void everyMageWeaponLosesIt() {
        Loaded l = load();
        int mage = 0;
        for (GearDefinition g : l.gear()) {
            if (g instanceof WeaponDefinition w && GearItems.gearClassOf(w) == GearClass.MAGE) {
                mage++;
                assertFalse(ShippedDurability.of(w), w.id() + " is a mage weapon on " + w.material());
                assertTrue(LOSE_UNBREAKING.contains(w.id()), w.id());
            }
        }
        // RESTATED 2026-12-24 (u8/j-rotten-scepter: + rotten_scepter): eight -> nine
        assertEquals(9, mage, "CONTROL: the nine shipped mage weapons");
    }

    /** The table refuses a material it has not measured, so a new item on a new material cannot pass by default. */
    @Test
    void anUnmeasuredMaterialIsRefused() {
        Loaded l = load();
        for (GearDefinition g : l.gear()) ShippedDurability.maxOf(g);   // every shipped token is measured
        assertFalse(ShippedDurability.MAX_DAMAGE.containsKey("trident"), "CONTROL: a durable item no gear uses is absent");
    }
}
