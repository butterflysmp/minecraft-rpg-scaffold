package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearScore;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.core.weapon.GearScoreBand;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Reading and writing an item's gear score, and gathering what a player wears and carries for the
 * five seats (Ben, 2026-12-12; six slots until then). The Bukkit half only.
 *
 * <p>Same split as {@link EnchantItems} and {@link EnchantRollItems}: <b>every DECISION lives in
 * {@code core/weapon/GearScore}</b> where a unit test reaches it at the two-second loop, and this
 * holds the PDC I/O, the inventory walk and the draw, which need a running server and are
 * boot-witnessed instead.
 *
 * <h2>*** PAPER GATHERS, CORE COMPUTES. THERE IS NO {@code max()} IN THIS FILE. ***</h2>
 *
 * The number reads a {@code PlayerInventory}, which {@code core} cannot see -- the same split
 * {@code CombatantSnapshot} and {@code VaultCodec} make. So this class builds ONE list of PLAIN
 * VALUES (a tag, a definition's slot, a declaration and a stamp per item) and hands it to
 * {@link GearScore#bestFive}; <b>which items count, for which seat, and what the five come to, are
 * decided in core.</b> A {@code max()} appearing here would move a ruling out of the only place it can
 * be reddened. (Until 2026-12-12 it built two arrays, four armour slots and a hand pool, for
 * {@code GearScore.sixSlots}.)
 *
 * <h2>THE STAMP FIRES AT ACQUISITION, NEVER IN MINT</h2>
 *
 * <b>Never call {@link #stampOnAcquire} from inside {@code WeaponItems.mint}.</b> {@code remint} calls
 * {@code mint}, so a roll placed there would re-roll on every join, every {@code /rpg refresh}, every
 * {@code /rpg enchant} sub-op and every enchant-table click -- <b>re-banding a player's whole
 * wardrobe against their current average four times a session.</b> This is the identical trap
 * {@link EnchantRollItems} documents, and the identical remedy: the rule is about the CALL SITE.
 *
 * <p>And the obvious guard does not save it. {@code mint} builds a FRESH {@code ItemMeta} with an
 * empty container and {@code carryInstanceData} runs AFTER {@code mint} returns, so {@link #read} is
 * always absent inside {@code mint}: the guard would read as present and fail open on every re-mint.
 *
 * <p>The absence check is still made here, and it is what makes this safe to call from any future
 * acquisition path (a loot drop, a quest reward) without that path having to know whether the item is
 * new. {@code GearItems.carryInstanceData} moves the stamp on every re-mint, so a scored item stays
 * scored through every refresh there will ever be.
 *
 * <p><b>Gear already in an inventory is never scored retroactively.</b> A sword minted before this
 * slice carries no stamp and nothing comes back to give it one; it reads {@link GearScore#ABSENT} and
 * behaves exactly as it did yesterday. That matters at a boot gate, where an old sword shows no score
 * line and reads exactly like a broken stamp.
 */
public final class GearScoreItems {

    private GearScoreItems() {}

    // ---------------------------------------------------------------- the PDC

    /** The score stamped on an item, or empty. The one place the tag is READ. */
    public static OptionalInt read(ItemStack item, Keys keys) {
        if (item == null || !item.hasItemMeta()) return OptionalInt.empty();
        return readMeta(item.getItemMeta(), keys);
    }

    /**
     * The score stamped on meta being built, or empty -- the {@code applyLore} read.
     *
     * <p>Separate from {@link #read} for {@code QuiverItems.loadedInMeta}'s reason: the lore builders
     * run inside {@code editMeta} and hold an {@code ItemMeta}, not an {@code ItemStack}.
     */
    public static OptionalInt readMeta(ItemMeta meta, Keys keys) {
        if (meta == null) return OptionalInt.empty();
        Integer stamped = meta.getPersistentDataContainer()
                .get(keys.gearScore, PersistentDataType.INTEGER);
        return stamped == null ? OptionalInt.empty() : OptionalInt.of(stamped);
    }

    /**
     * Stamp a score. Clamped through {@link GearScore#clamp} on the way in, so no caller can write a
     * value the readers would then have to defend against.
     */
    public static void write(ItemMeta meta, int score, Keys keys) {
        meta.getPersistentDataContainer().set(keys.gearScore, PersistentDataType.INTEGER,
                GearScore.clamp(score));
    }

    /**
     * Carry the stamp across a re-mint.
     *
     * <p><b>Losing this is a relog-to-downgrade</b> -- every scored item in the game reverting to 100
     * on the player's next login, silently, because {@link GearScore#ABSENT} is a legal reading and
     * nothing throws. Exactly the hazard {@code carryWear} names for durability and
     * {@code carryEnchants} for unlocks, and a re-mint happens on join.
     *
     * <p>Absent in, absent out: an unstamped item stays unstamped rather than being stamped with a
     * baseline, so the no-migration property survives a refresh. Writing 100 here would silently
     * convert every legacy item into an explicitly-scored one, which is a migration performed by a
     * display pass.
     */
    public static void carry(ItemMeta from, ItemMeta to, Keys keys) {
        Integer score = from.getPersistentDataContainer()
                .get(keys.gearScore, PersistentDataType.INTEGER);
        if (score != null) {
            to.getPersistentDataContainer().set(keys.gearScore, PersistentDataType.INTEGER, score);
        }
    }

    // ---------------------------------------------------------------- the roll

    /**
     * Roll and stamp a freshly acquired item's score, if it is scoreable and carries none.
     *
     * <p>A no-op on an item that already carries a stamp, whatever wrote it -- a previous acquisition
     * or {@code /rpg gearscore set}. That is deliberate, and it is the same call
     * {@link EnchantRollItems#rollOnAcquire} makes for the rolled flag: <b>a dev-assigned score must
     * not be re-rolled out from under the gate row it was staged for.</b>
     *
     * <p>A no-op on a TOOL, and on a definition that DECLARES itself unscored, through
     * {@link GearScore#carriesScore} -- the composed door, which asks both. The kind comes from
     * {@code GearItems.gearClassOf}, so the caller passes the definition's own class rather than
     * guessing from the material.
     *
     * <p>The draw is HERE, at the impure call site, and the band is {@code GearScore.dropScore} in core:
     * {@code GearScore.roll}, never below the player's own score (Ben, 2026-12-19).
     * {@code ThreadLocalRandom} for {@code EnchantRollItems}' reason: this runs on whichever thread
     * owns the player, many at once once Folia is on, and {@code Math.random()} is a synchronized
     * global.
     *
     * <p><b>The band is centred on the player's average AS IT IS NOW</b>, read one line above the
     * roll -- so an item acquired second in one grant bands against an average the first item has
     * already moved. That is Ben's ruling read literally ("banded on the player's CURRENT AVERAGE")
     * and it is the reason this takes a live {@code Player} rather than a precomputed figure.
     */
    public static void stampOnAcquire(ItemStack item, GearDefinition definition, Player player,
                                      AdapterContext adapters) {
        if (item == null || player == null) return;
        // *** THE DEFINITION, NOT A GearClass AND NOT A BOOLEAN. ***
        // Both facts are derived from the ONE object here, so no caller can hand this a naked
        // `false` for the instance half. A boolean parameter would be defaulted to false by any
        // caller that did not know about the flag -- and that caller is the one this refusal exists
        // for. There is no type that makes the hazard impossible, so the shape removes the argument
        // instead.
        if (!GearScore.carriesScore(GearItems.gearClassOf(definition), declaredUnscored(definition))) return;
        if (read(item, adapters.keys()).isPresent()) return;

        // Never below his own score (Ben, 2026-12-19): dropScore is roll, raised to the average, clamped.
        int rolled = GearScore.dropScore(averageOf(player, adapters.keys(), adapters.weapons(), adapters.armor()),
                GearScoreBand.SPREAD, GearScoreBand.SKEW,
                ThreadLocalRandom.current().nextDouble());
        // *** WRITE AND RE-RENDER IN ONE editMeta. THE PAIRING IS THE POINT. ***
        //
        // mint() already ran and applyLore read a STILL-EMPTY container, so without the second line
        // a freshly given, granted or crafted item carries a real score in its PDC and shows NO
        // "Gear Score:" line until its next re-mint (a join refresh, /rpg refresh, the enchant table
        // or the grindstone). That shipped in slice 12 and survived 12b.
        //
        // IT ALSO MADE A GATE ROW UNFALSIFIABLE. GATE-gearscore.md R12(i) predicted that a fresh
        // volley_stone (deleted 2026-11) shows no score line, to witness the unscored exclusion -- and NO fresh weapon
        // of any kind showed one, so the row passed on a build with no exclusion at all. Its reading
        // is withdrawn; see that file's ONE READING WITHDRAWN section.
        //
        // GearItems.refreshLore, not remint: remint returns a FRESH stack and this method holds an
        // ItemStack its caller is about to put in an inventory, so a returned copy would be dropped
        // silently. The dispatch is exhaustive, so a fifth gear kind cannot skip this.
        item.editMeta(meta -> {
            write(meta, rolled, adapters.keys());
            GearItems.refreshLore(meta, definition, adapters);
        });
    }

    // ---------------------------------------------------------------- the five seats

    /**
     * A player's gear score: the best of what they wear or carry in five seats, over five (Ben,
     * 2026-12-12). THE ONE FUNCTION every user reads -- the roll band at acquisition, the sidebar, the
     * Nexus sheet and {@code /rpg gearscore}.
     *
     * <p>Returns {@code 0} for a player with nothing of ours, which is the honest answer and not an
     * error: an empty seat counts zero, always. A new player holding one baseline sword reads <b>20</b>
     * -- below the minimum any item can roll, so their first drops sit at 100 until their seats fill.
     *
     * <p>(Until 2026-12-12: four armour slots plus the two best hands, over six, and one sword read 16.)
     */
    public static int averageOf(Player player, Keys keys, WeaponRegistry weapons, ArmorRegistry armor) {
        return GearScore.averageOf(seatsOf(player, keys, weapons, armor));
    }

    /** The five seats, in {@link GearScore.Seat} order: what {@link #averageOf} divides, for the dev readout. */
    public static int[] seatsOf(Player player, Keys keys, WeaponRegistry weapons, ArmorRegistry armor) {
        return GearScore.bestFive(carried(player, keys, weapons, armor));
    }

    /**
     * *** EVERYTHING THE PLAYER WEARS OR CARRIES, AS THE SERVER HOLDS IT. THE VAULT IS NOT HERE. ***
     *
     * <p>The seat's G4, 2026-12-12: the four armour slots, the offhand, the hotbar and the 27 storage
     * slots. {@code getStorageContents()} is the 36 of the hotbar and storage, {@code getArmorContents()}
     * the four worn pieces, and the offhand is read on its own. NOT read, and none of them is in a
     * {@code PlayerInventory}: the vault (Ben: "The vault is not included"), the ender chest, the item
     * on the cursor, the crafting grid. Nothing inside a container item is opened.
     *
     * <p>Each item goes into ONE list with no record of where it sat: an armour piece's seat is its own
     * definition's slot ({@link #candidate}), so where it sits is not an input. Which of them counts is
     * {@link GearScore#bestFive}'s, in core.
     *
     * <p>(Until 2026-12-12 there were two walks: the four armour slots read in place, and the hotbar
     * and offhand as a hand pool. A carried armour piece, or a weapon in storage, counted nothing.)
     */
    static List<GearScore.Carried> carried(Player player, Keys keys, WeaponRegistry weapons, ArmorRegistry armor) {
        PlayerInventory inventory = player.getInventory();
        List<GearScore.Carried> carried = new ArrayList<>();
        for (ItemStack item : inventory.getStorageContents()) candidate(item, keys, weapons, armor).ifPresent(carried::add);
        for (ItemStack item : inventory.getArmorContents()) candidate(item, keys, weapons, armor).ifPresent(carried::add);
        candidate(inventory.getItemInOffHand(), keys, weapons, armor).ifPresent(carried::add);
        return carried;
    }

    /**
     * This item as plain values, or empty when it carries none of our gear tags.
     *
     * <h2>*** EVERY TAGGED ITEM IS PASSED, A TOOL, AN ACCESSORY AND A SHIELD INCLUDED. CORE REFUSES. ***</h2>
     *
     * <p>Until 2026-12-12 this method was {@code candidateScore}, and it refused a tool and an accessory
     * itself, by an allowlist of three tags. The refusals now live in {@link GearScore#seatOf}, where a
     * unit row reddens each of them; this reads which tag the item carries and nothing else decides.
     *
     * <p>THE ARMOUR SLOT IS THE DEFINITION'S. A piece whose definition cannot be found has none and
     * fills no seat (CC'S CALL 2026-12-12; the alternative seats it by its material). A weapon whose
     * definition cannot be found still counts: the tag says it is a weapon, and only an explicit
     * declaration removes one ({@link #declaredUnscored(ItemStack, Keys, WeaponRegistry)}).
     *
     * <p>A tagged item with no stamp passes an empty stamp, which core reads as
     * {@link GearScore#ABSENT}. An untagged item -- vanilla armour, dirt -- is not passed at all.
     */
    static Optional<GearScore.Carried> candidate(ItemStack item, Keys keys, WeaponRegistry weapons, ArmorRegistry armor) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return Optional.empty();
        GearScore.Kind kind = kindOf(item, keys);
        if (kind == null) return Optional.empty();
        ArmorSlot slot = kind == GearScore.Kind.ARMOR ? armorSlotOf(item, keys, armor) : null;
        return Optional.of(new GearScore.Carried(kind, slot, declaredUnscored(item, keys, weapons, armor), read(item, keys)));
    }

    /** The gear tag this item carries, or {@code null} for none. One tag per item: the mints write one. */
    private static GearScore.Kind kindOf(ItemStack item, Keys keys) {
        if (GearItems.idOf(item, keys.weaponId).isPresent()) return GearScore.Kind.WEAPON;
        if (GearItems.idOf(item, keys.armorId).isPresent()) return GearScore.Kind.ARMOR;
        if (GearItems.idOf(item, keys.shieldId).isPresent()) return GearScore.Kind.SHIELD;
        if (GearItems.idOf(item, keys.toolId).isPresent()) return GearScore.Kind.TOOL;
        if (GearItems.idOf(item, keys.accessoryId).isPresent()) return GearScore.Kind.ACCESSORY;
        return null;
    }

    /** The slot this piece's OWN DEFINITION names, or {@code null} when the definition is missing. */
    private static ArmorSlot armorSlotOf(ItemStack item, Keys keys, ArmorRegistry armor) {
        if (armor == null) return null;
        return GearItems.idOf(item, keys.armorId).flatMap(armor::find).map(ArmorDefinition::slot).orElse(null);
    }

    /**
     * Does this DEFINITION declare that it carries no score? The primitive both doors resolve to.
     *
     * <p><b>Only a {@code WeaponDefinition} can declare it</b> -- armour and shields have no such
     * field, and tools are refused a rung up by {@link GearScore#carriesScore}'s kind-level half. A
     * definition of any other type is therefore {@code false} by pattern-match rather than by a
     * default, which is why widening the flag to {@code GearDefinition} later would be a visible
     * compile error at four implementors instead of a silent behaviour change here.
     *
     * <p>A {@code null} definition is {@code false}: not declared, so not excluded. Same direction as
     * the missing-definition rule below -- <b>only a positive declaration removes anything.</b>
     */
    private static boolean declaredUnscored(GearDefinition definition) {
        // 2026-12-19, THE ELYTRA (BEN: "Enchants only"): an armour piece may now declare it too (unscored: true).
        if (definition instanceof ArmorDefinition piece) return piece.unscored();
        return definition instanceof WeaponDefinition weapon && weapon.unscored();
    }

    /**
     * Does this item's own DEFINITION declare that it carries no score? The instance-level half of
     * {@link GearScore#carriesScore}, resolved from the weapon registry.
     *
     * <h2>*** A DEFINITION THAT CANNOT BE FOUND MEANS SCORED. THE {@code orElse(false)} IS THE RULING. ***</h2>
     *
     * <p><b>That line looks exactly like the bare-{@code false} bug it is the opposite of</b>, which
     * is why it is written out rather than left to read as an oversight. A weapon whose content file
     * was removed or renamed keeps the score already in its PDC: <b>only an explicit declaration
     * removes anything.</b>
     *
     * <p>The other default is SILENT and worse in every way -- the item would drop out of the
     * average, the player's drop band would fall, and nothing would report it. An over-inclusive
     * answer costs a score that should not be there and is visible on a tooltip; an over-exclusive
     * one costs a band nobody can see.
     *
     * <p><b>Only WEAPONS can declare it.</b> Armour and shields have no such flag -- a shield's ITEM still
     * carries a score by Ben's explicit ruling (it left the player's number on 2026-12-12), and tools are refused a rung up by {@link GearScore#carriesScore}'s
     * kind-level half. So a shield or an armour id resolves to {@code false} here by never matching
     * the weapon lookup at all, which is correct rather than incidental.
     *
     * <p><b>Declared BELOW {@code candidate} on purpose, and brace-free above.</b>
     * {@code GearScoreWiringSignatureTest} extracts that method's body by scanning to the first line
     * that trims to {@code "}"}; a braced block inside it would truncate the window and make its
     * scan pass VACUOUSLY. (Until 2026-12-12 the method was {@code candidateScore} and the scan was the
     * {@code toolId} ban.) The guard clause is the shape the three lines above it
     * already use -- this is the surrounding idiom, not a concession to the scanner -- but the
     * HELPER's placement is, and it is recorded here so the next reader knows the constraint exists.
     */
    private static boolean declaredUnscored(ItemStack item, Keys keys, WeaponRegistry weapons) {
        if (weapons == null) return false;
        return GearItems.idOf(item, keys.weaponId)
                .flatMap(weapons::find)
                .map(WeaponDefinition::unscored)
                .orElse(false);
    }

    /**
     * The seats' form (2026-12-19, THE ELYTRA, BEN: "Enchants only"): the weapon's declaration above, OR an armour piece's
     * own {@code unscored: true}, resolved by its {@code armor_id} tag. A piece whose definition cannot be found is not
     * declared (it already fills no seat: {@link #armorSlotOf}), so the missing-definition ruling above is unchanged.
     */
    private static boolean declaredUnscored(ItemStack item, Keys keys, WeaponRegistry weapons, ArmorRegistry armor) {
        if (declaredUnscored(item, keys, weapons)) return true;
        if (armor == null) return false;
        return GearItems.idOf(item, keys.armorId).flatMap(armor::find).map(ArmorDefinition::unscored).orElse(false);
    }

    // ---------------------------------------------------------------- the held weapon

    /**
     * The score of the item in the player's MAIN HAND, or {@link GearScore#ABSENT} when it carries
     * none.
     *
     * <p>Returns a usable score for ANY main-hand item rather than an optional, because its one caller
     * -- {@code WeaponAttackItems.desiredAttackModifiers} -- has already established that the hand
     * holds one of our weapons before it asks. <b>A weapon whose stamp is missing must scale by 1, not
     * by 0</b>, which is what {@link GearScore#ABSENT} delivers.
     *
     * <p>Not the seats ({@link #candidate}, {@code GearScore.seatOf}): they answer "does this belong in the
     * number", and a tool in the main hand is correctly refused there and would be wrongly refused here -- a tool
     * deals no {@code attack_damage} anyway, so there is nothing for its refusal to protect.
     */
    public static int heldScore(Player player, Keys keys, WeaponRegistry weapons) {
        ItemStack held = player.getInventory().getItemInMainHand();
        // *** THE DOOR IS BEFORE THE READ, NOT A FILTER AFTER IT, AND THAT IS FORCED. ***
        // GearScore.orAbsent resolves an absent stamp to ABSENT (100), so by the time this method has
        // an int it has COLLAPSED "declared unscored" with "carries no stamp" -- and the exclusion
        // lives on exactly that difference. A volley_stone (deleted 2026-11) minted since slice 12 carries a real score
        // in its PDC; filtering the returned value could not tell it from an ordinary scored weapon.
        if (declaredUnscored(held, keys, weapons)) return GearScore.BASELINE;
        return GearScore.orAbsent(read(held, keys));
    }
}
