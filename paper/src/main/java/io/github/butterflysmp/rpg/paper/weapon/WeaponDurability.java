package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.enchant.Unbreaking;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

import java.util.OptionalInt;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The Bukkit half of durability: reading a stack's damage and writing it back. Every DECISION is
 * {@link Durability}, in core, where it is unit-tested; this class only moves values in and out of
 * item meta.
 *
 * Same split as {@link WeaponItems} and for the same reason: {@code new ItemStack(...)} throws
 * without a running server and there is no MockBukkit, so nothing here can be unit-tested and it is
 * boot-witnessed instead. That is the argument for keeping it this thin -- every line of arithmetic
 * that lives here is a line no test can reach.
 *
 * <p><b>Vanilla durability, not a custom stat.</b> The maximum is the material's own
 * ({@code iron_sword} 250, {@code bow} 384) and the damage value is the one the item already
 * carries, so the durability bar renders for free. A material with no durability
 * ({@code blaze_rod}, {@code stick} -- the ember_staff (deleted 2026-11) and the Flint Staff) is exempt by
 * construction: {@link #maxOf} is empty, and core's guards make every operation a no-op regardless.
 */
public final class WeaponDurability {

    private WeaponDurability() {}

    /**
     * The stack's maximum durability: ITS OWN maximum-damage component first, its material's second, or empty when it has
     * neither.
     *
     * Empty is the "this weapon has no durability" answer the dev command reports and the gates
     * treat as never-broken.
     *
     * <p><b>THE STACK'S OWN FIRST, SINCE 2026-12-12 (the seat's W3).</b> Until then this was deliberately the MATERIAL's
     * alone ("a blaze_rod has no durability whatever meta it carries"). A slingshot is a STICK and stays one (the seat's
     * ruling on S1), and is minted with its own maximum ({@code SlingshotItems.applyDurability}, Ben: "slingshots having
     * durability"), so the stack must be asked. THIS IS THE ONE PLACE: the wear, the broken gate, the remint's carry
     * ({@code GearItems.carryWear}) and the Unbreaking roll ({@code EnchantRollItems.durable}) all ask through it. Which of
     * the two wins is {@link #maximum}, a pure rule with its own test. Only a slingshot carries the component: we write it
     * nowhere else, and a vanilla item's meta carries only what its stack sets over its defaults (INFERRED, the meta is
     * read off the stack's component patch), so every other item answers its material's, as before.
     * <b>2026-12-19 (Ben: "We need to do a Durability Balance across all items"): every durable item we mint now carries
     * its rarity's maximum as its own ({@code GearItems.applyDurability}), so the stack's own answers for every one of
     * them; an item minted before that answers its material's until its next re-mint. This method is unchanged.</b>
     */
    public static OptionalInt maxOf(ItemStack item) {
        if (item == null) return OptionalInt.empty();
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        Integer own = meta instanceof Damageable damageable && damageable.hasMaxDamage()
                ? damageable.getMaxDamage() : null;
        return maximum(meta != null && meta.isUnbreakable(), own, () -> item.getType().getMaxDurability());
    }

    /**
     * {@link #maximum(Integer, java.util.function.IntSupplier)}, but NONE for a stack marked unbreakable (update 6, Ben,
     * 2026-12-20: weapons, armour and shields are unbreakable, {@code GearItems.makeUnbreakable}). Its material still has a
     * maximum (a sword's default component), so without this every reader here (the wear, the broken gates, the anvil's
     * repair side, the Unbreaking roll's {@code EnchantRollItems.durable}) would still see one. The normal game agrees:
     * {@code ItemStack.isDamageableItem} is false for it (READ, 26.3 server jar).
     */
    public static OptionalInt maximum(boolean unbreakable, Integer own, java.util.function.IntSupplier material) {
        if (unbreakable) return OptionalInt.empty();
        return maximum(own, material);
    }

    /**
     * WHICH MAXIMUM A STACK HAS (W3): its own ({@code own}, null when it carries none) when it has one, else its
     * material's ({@code material}, 0 or less when the material has none), else none. READ, the pinned server jar:
     * {@code CraftMetaItem.getMaxDamage} throws unless {@code hasMaxDamage}, and {@code setMaxDamage} refuses anything
     * below 1, so an own maximum is never 0 here. The material's figure is a SUPPLIER, asked only when the stack has none of
     * its own: {@code Material.getMaxDurability} throws without a server, so a test can execute the own-first branch.
     */
    public static OptionalInt maximum(Integer own, java.util.function.IntSupplier material) {
        if (own != null && own > 0) return OptionalInt.of(own);
        int fromMaterial = material.getAsInt();
        return fromMaterial <= 0 ? OptionalInt.empty() : OptionalInt.of(fromMaterial);
    }

    /** The stack's current durability damage; 0 for a stack that cannot carry any. */
    public static int damageOf(ItemStack item) {
        if (item == null || !(item.getItemMeta() instanceof Damageable damageable)) return 0;
        return damageable.getDamage();
    }

    /**
     * Is this stack worn to its floor and therefore inert?
     *
     * A pure item question -- it does NOT ask whether the item is one of ours. Callers that have
     * already resolved a {@code weapon_id} use this; the one caller that has not
     * ({@code RpgListeners.onPlayerMeleeAttack}) uses {@link #isHeldWeaponBroken} instead.
     */
    public static boolean isBroken(ItemStack item) {
        OptionalInt max = maxOf(item);
        return max.isPresent() && Durability.isBroken(damageOf(item), max.getAsInt());
    }

    /**
     * Is the player's main hand holding one of OUR weapons, broken?
     *
     * The scope gate in one place: an untagged vanilla sword answers false however worn it is, so
     * ordinary items keep breaking normally and never see a gate or a message. Weapons only: since
     * 2026-12-18 (Ben's bug, "tools can fully break") our TOOLS keep the no-break promise through
     * {@link ToolDurability}, not through this line, and an untagged vanilla tool still breaks.
     */
    public static boolean isHeldWeaponBroken(Player player, Keys keys) {
        ItemStack held = player.getInventory().getItemInMainHand();
        return WeaponItems.weaponId(held, keys).isPresent() && isBroken(held);
    }

    /**
     * What one basic attack costs. Flat, deliberately: a per-weapon {@code wear:} content field is
     * the obvious next step and is deferred to NEXT.md, because shipping it now would mean picking
     * a number for five weapons before a single one has been felt in play.
     */
    public static final int WEAR_PER_USE = 1;

    /**
     * Charge the player's held weapon one use. THE ONE PLACE WEAR IS APPLIED IN PLAY.
     *
     * Both hooks -- the melee swing that connects and the shot that launches -- arrive here rather
     * than each calling {@link #wear}, and that is the entire point of the method existing. WHEN a
     * use happens is core's decision ({@code CastExecutor.execute}: basic attacks only, melee on
     * connect, everything else at commit); WHAT it costs is this, and there is one of it so the
     * enchant below had one seam to plug into instead of two sites to reopen. That prediction came
     * good: Unbreaking arrived as two lines here and no change to either hook.
     *
     * <p><b>The exemptions, in order.</b> A non-Damageable material leaves with nothing done --
     * ember_staff (deleted 2026-11) (blaze_rod) and the Flint Staff (stick) are weapons that
     * should never wear, and {@link #maxOf} being empty is what makes that structural rather than a
     * rule each caller remembers. An already-broken weapon leaves too: the Pass 1 gate in
     * {@code WeaponFire} returns Broken before a Success can exist, so this is unreachable in
     * practice, and it is kept because it is what makes the just-broke test below mean "crossed
     * into broken ON THIS USE" rather than the weaker "is broken now".
     *
     * <p>Runs on the thread that owns the player. Both call sites are already there -- see the
     * threading note on {@code CastExecutor}'s two-arg constructor, which is what guarantees it.
     */
    public static void applyWearOnUse(Player player, Keys keys, CooldownTracker cooldowns) {
        wearOnce(player, keys, cooldowns, player.getInventory().getItemInMainHand(), true);
    }

    /**
     * ONE USE CHARGED AT A VANILLA SHOT (the seat's ruling I, Ben's: "I'd rather have our unbreaking work on the two"),
     * written THROUGH {@code liveBow}, the shot event's own bow (READ: an {@code asCraftMirror} of vanilla's stack). The
     * same path as {@link #applyWearOnUse}, so the same cost and the same Unbreaking roll; never a replaced main-hand
     * stack, the rule {@code Quivers.spendRoundOnShot} keeps at the shot. Vanilla's own wear on this weapon is cancelled
     * ({@code RpgListeners.onVanillaShotWeaponWear}), so this is its only wear and vanilla never destroys it.
     */
    public static void applyWearOnShot(Player player, Keys keys, CooldownTracker cooldowns, ItemStack liveBow) {
        wearOnce(player, keys, cooldowns, liveBow, false);
    }

    /** The one wear path. {@code writeBackToMainHand} is false only at a vanilla shot, which writes through the live bow. */
    private static void wearOnce(Player player, Keys keys, CooldownTracker cooldowns, ItemStack held,
                                 boolean writeBackToMainHand) {

        OptionalInt max = maxOf(held);
        if (max.isEmpty()) return;
        int maximum = max.getAsInt();

        if (Durability.isBroken(damageOf(held), maximum)) return;

        // THE UNBREAKING SEAM, OCCUPIED. Read the ACTIVE Unbreaking level off THE HELD ITEM's own
        // enchant state -- never off a definition -- and roll: a 1/(level+1) chance to consume, so
        // III skips three uses in four. Level 0 or absent is threshold 1.0, always consume, so an
        // unenchanted weapon wears exactly as it did before this line existed.
        //
        // This is OUR Unbreaking, not vanilla's: a player-held item can never carry a vanilla
        // enchant here, so there is nothing on the item to delegate to and the curve is written out
        // in core.
        //
        // Placement is load-bearing and unchanged from the comment this replaces. AFTER the
        // non-Damageable and already-broken exemptions above, so a staff never rolls for something
        // it can never spend and a spent weapon never rolls at all; BEFORE the wear below, so a
        // skip returns without touching the item and the just-broke signal cannot fire on a use
        // that cost nothing.
        //
        // The DRAW is here, at the impure call site; the DECISION is Unbreaking.consumes, in core,
        // reddening-tested against exact boundary doubles. Same split as DamagePopupManager's
        // jitter -- and ThreadLocalRandom for the reason that class already records: this runs on
        // whichever thread owns the player, many at once once Folia is on, and Math.random() is a
        // synchronized global.
        int unbreaking = EnchantItems.activeLevel(held, keys, Unbreaking.ID);
        if (!Unbreaking.consumes(unbreaking, ThreadLocalRandom.current().nextDouble())) return;

        int damage = wear(held, WEAR_PER_USE);
        // Write the stack back explicitly rather than trusting the main-hand read to be a live
        // mirror, and updateInventory so the bar moves on this swing rather than at the client's
        // next sync -- the same pair, for the same reasons, as RpgCommand's /rpg durability.
        if (writeBackToMainHand) player.getInventory().setItemInMainHand(held);
        player.updateInventory();

        // THE JUST-BROKE SIGNAL. This use is what took the weapon from usable to inert, so say so
        // now instead of leaving the player to discover it on their next dead swing -- a weapon
        // that silently stops working is indistinguishable from a bug, which is the whole argument
        // BrokenNotice was written on. Comparing before against after is what makes this fire once,
        // on the crossing, rather than on every use thereafter; BrokenNotice's 40-tick throttle
        // then dedups it against the gate's own message on the following action.
        if (Durability.isBroken(damage, maximum)) BrokenNotice.notify(player, cooldowns);
    }

    /**
     * Wear the stack by {@code amount} and return its resulting damage.
     *
     * Floors at one use via {@link Durability#wear}, so this can never destroy the item -- which is
     * the whole promise. A stack with no durability is left untouched and reports 0.
     */
    public static int wear(ItemStack item, int amount) {
        return write(item, max -> Durability.wear(damageOf(item), amount, max));
    }

    /** Repair the stack by {@code amount} and return its resulting damage; 0 is fully repaired. */
    public static int repair(ItemStack item, int amount) {
        return write(item, max -> Durability.repair(damageOf(item), amount));
    }

    /** Set the stack's damage outright, clamped so it can never be a destroyed or negative value. */
    public static int set(ItemStack item, int damage) {
        return write(item, max -> Durability.clamp(damage, max));
    }

    /**
     * Resolve the maximum, compute the new damage from it, and write it back.
     *
     * The one place item meta is mutated, so the "not damageable -- do nothing" branch cannot be
     * forgotten by one of the three operations above.
     */
    private static int write(ItemStack item, java.util.function.IntUnaryOperator newDamage) {
        OptionalInt max = maxOf(item);
        if (max.isEmpty()) return 0;
        int damage = newDamage.applyAsInt(max.getAsInt());
        item.editMeta(meta -> {
            if (meta instanceof Damageable damageable) damageable.setDamage(damage);
        });
        return damage;
    }
}
