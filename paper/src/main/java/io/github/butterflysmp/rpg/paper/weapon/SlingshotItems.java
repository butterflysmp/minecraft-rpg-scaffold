package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;

/**
 * WHAT MAKES A MINTED SLINGSHOT WIND UP (the seat's F13 (a), 2026-12-06; READ, the account's R3).
 *
 * <p>A non-bow item gets the BOW use animation through the {@code consumable} component and through nothing else:
 * {@code Item.use} checks {@code CONSUMABLE} first, and {@code Consumable.startConsuming} starts the use with no
 * ammunition check when {@code consumeTicks > 0}. So right-click held winds it up, and letting go fires
 * {@code PlayerStopUsingItemEvent} with the ticks held, which reaches {@link SlingshotDraw} through the bows' release
 * entry. The component's settings, each for a reason:
 *
 * <ul>
 *   <li>{@link #CONSUME_SECONDS}: an hour. Running a consumable to completion CONSUMES the item (R3: {@code
 *       finishUsingItem} → {@code stack.consume(1)}, and a weapon is a stack of one). Nobody holds right-click for an
 *       hour, and {@code RpgListeners.onSlingshotConsume} cancels the completion if anyone does (the backstop).</li>
 *   <li>The BOW animation; the sound {@code minecraft:intentionally_empty} (READ 2026-12-06: {@code SoundEvents.EMPTY}
 *       registers {@code "intentionally_empty"}, so the account's UNVERIFIED id is now read); no consume particles.</li>
 * </ul>
 *
 * <p><b>ITS LOOK IS THE PACK'S</b>: {@code rpg:slingshot/<id>}, a placeholder Ben will skin, whose frames are scaled to
 * the weapon's {@code wind_ticks}. A player WITHOUT the pack sees the missing-model cube (magenta and black), the same
 * as the two short bows' fallback today, because the item names a model his client has no definition for.
 */
public final class SlingshotItems {

    private SlingshotItems() {}

    /** An hour, in seconds: far longer than any hold, so the use never completes and the item is never consumed. */
    static final float CONSUME_SECONDS = 3600f;

    /** {@code SoundEvents.EMPTY}'s id (READ, the 26.3 server jar). */
    static final Key SILENT = Key.key("minecraft", "intentionally_empty");

    /**
     * The item model a slingshot mints with, {@code rpg:slingshot/<id>}; none for any other weapon. THE ID IS THE ONE IT
     * BORROWS when it authors {@code model:} (B3, 2026-12-12: the Gilded Slingshot wears {@code rpg:slingshot/slingshot}
     * until Ben's skin), else its own. Before B3 it was always its own id, which would have shown a gilded slingshot as
     * the missing-model cube.
     */
    public static Optional<NamespacedKey> modelOf(WeaponDefinition weapon) {
        if (!SlingshotDraw.isSlingshot(weapon)) return Optional.empty();
        String wears = weapon.ranger().flatMap(io.github.butterflysmp.rpg.core.weapon.RangerSpec::model).orElse(weapon.id());
        return Optional.ofNullable(NamespacedKey.fromString("rpg:slingshot/" + wears));
    }

    /**
     * A SLINGSHOT'S OWN MAXIMUM DURABILITY (the seat's W1 and W2, 2026-12-12; Ben: "slingshots having durability"): its
     * authored {@code max_damage} ({@code RangerSpec.maxDamage}), or empty for anything that is not a slingshot or authors
     * none. The mint writes it onto the stick ({@link #applyDurability}); the Unbreaking content tests read the same answer.
     */
    public static java.util.OptionalInt maxDamageOf(WeaponDefinition weapon) {
        if (!SlingshotDraw.isSlingshot(weapon)) return java.util.OptionalInt.empty();
        int max = weapon.ranger().map(io.github.butterflysmp.rpg.core.weapon.RangerSpec::maxDamage).orElse(0);
        return max > 0 ? java.util.OptionalInt.of(max) : java.util.OptionalInt.empty();
    }

    /**
     * W1: the stick's own maximum-damage component and a damage of 0, written on the mint's meta. READ, the pinned server
     * jar: every item's meta is a {@code CraftMetaItem}, which IS {@code Damageable}; {@code setMaxDamage} stores the
     * component, and {@code ItemStack.isDamageableItem} is {@code MAX_DAMAGE} present, {@code UNBREAKABLE} absent and
     * {@code DAMAGE} present, so the damage is written too ({@code setDamage(0)} stores 0, and {@code applyToItem} writes
     * any stored damage). The maximum first: {@code setDamage} checks the damage against a stored maximum.
     */
    public static void applyDurability(org.bukkit.inventory.meta.ItemMeta meta, WeaponDefinition weapon) {
        java.util.OptionalInt max = maxDamageOf(weapon);
        if (max.isEmpty() || !(meta instanceof org.bukkit.inventory.meta.Damageable damageable)) return;
        damageable.setMaxDamage(max.getAsInt());
        damageable.setDamage(0);
    }

    /** The wind-up: the consumable component above, on a minted slingshot only. Called after the meta is written. */
    public static void applyWindUp(ItemStack item, WeaponDefinition weapon) {
        if (!SlingshotDraw.isSlingshot(weapon)) return;
        item.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable()
                .consumeSeconds(CONSUME_SECONDS)
                .animation(ItemUseAnimation.BOW)
                .sound(SILENT)
                .hasConsumeParticles(false)
                .build());
    }
}
