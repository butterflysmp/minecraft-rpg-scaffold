package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.ability.CastSpec;
import io.github.butterflysmp.rpg.core.ability.RapidFire;
import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.FireCadence;
import io.github.butterflysmp.rpg.core.weapon.AmmoPick;
import io.github.butterflysmp.rpg.core.weapon.AmmoRegistry;
import io.github.butterflysmp.rpg.core.weapon.RangerType;
import io.github.butterflysmp.rpg.core.weapon.SlingshotRelease;
import io.github.butterflysmp.rpg.core.weapon.SlingshotShot;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponService;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * THE SLINGSHOT'S RELEASE (S4 and S5, the seat's brief, 2026-12-06). Reached from the ONE release entry every held and
 * released Ranger weapon uses, {@code RpgListeners.releaseBow}: the stop-using handler and the selftest's RELEASE driver
 * both call it, so a driven release and his own are the same code from there (N6's rule).
 *
 * <p>Every decision is core's: the pick ({@code AmmoPick}), the release ({@code SlingshotRelease}), the shot's numbers
 * ({@code SlingshotShot}). This class reads his slots, says what it decided, and spends exactly one item on a shot that
 * fired. It never clears his use: a slingshot is not a bow, and its item's own {@code releaseUsing} does nothing (READ,
 * the account's R3: the base {@code Item.releaseUsing} is empty), so an early release consumes nothing by itself.
 *
 * <p><b>THREADING.</b> {@code PlayerStopUsingItemEvent} fires on the player's own thread; everything here reads and
 * writes his inventory there, and the cast hops to the region in {@code WeaponFire} as every weapon's does.
 */
public final class SlingshotDraw {

    private final WeaponRegistry weapons;
    private final AdapterContext adapters;
    private final WeaponService weaponService;
    private final CooldownTracker cooldowns;
    private final FireCadence cadence;
    private volatile AmmoRegistry ammo = AmmoRegistry.empty();

    public SlingshotDraw(WeaponRegistry weapons, AdapterContext adapters, WeaponService weaponService,
                         CooldownTracker cooldowns, FireCadence cadence) {
        this.weapons = weapons;
        this.adapters = adapters;
        this.weaponService = weaponService;
        this.cooldowns = cooldowns;
        this.cadence = cadence;
    }

    /** Bound once by {@code RpgPlugin}, after content loads. Until then nothing is ammunition. */
    public void bindAmmo(AmmoRegistry registry) {
        this.ammo = registry == null ? AmmoRegistry.empty() : registry;
    }

    /** Is this one of our slingshots? Keyed on the weapon's declared type, never its material. */
    public static boolean isSlingshot(WeaponDefinition weapon) {
        return weapon.storeType() == RangerType.SLINGSHOT && weapon.windTicks() > 0;
    }

    public Optional<WeaponDefinition> slingshot(ItemStack item) {
        return WeaponItems.weaponId(item, adapters.keys()).flatMap(weapons::find).filter(SlingshotDraw::isSlingshot);
    }

    /**
     * One release. Returns true when the released item was a slingshot (handled here, whatever it decided), false when
     * it was anything else, for the bow's handler to look at.
     */
    public boolean onRelease(Player player, ItemStack released, int ticksHeldFor) {
        Optional<WeaponDefinition> weapon = slingshot(released);
        if (weapon.isEmpty()) return false;
        Optional<AmmoPick.Picked> picked = AmmoPick.pick(slot(AmmoPick.OFF_HAND, player.getInventory().getItemInOffHand()),
                mainSlots(player.getInventory()), ammo);
        // GUNSLINGER (2026-12-24): his rate of fire AT THE RELEASE; every held tick counts at it (1 without it).
        double rate = adapters.rapidFires().rate(player.getUniqueId());
        SlingshotRelease decided = SlingshotRelease.decide(RapidFire.counted(ticksHeldFor, rate), weapon.get().windTicks(),
                picked);
        switch (decided) {
            case SlingshotRelease.Nothing nothing -> {
                trace(releaseLine(player.getName(), weapon.get().id(), ticksHeldFor, weapon.get().windTicks(),
                        nothing.reason().name().toLowerCase(Locale.ROOT), null, null) + RapidFire.traced(rate));
                if (nothing.reason() == SlingshotRelease.Reason.NO_AMMO) SlingshotNotice.noAmmo(player, cooldowns, adapters.notices());
            }
            case SlingshotRelease.Shot shot -> fire(player, weapon.get(), ticksHeldFor, rate, shot.picked());
        }
        return true;
    }

    private void fire(Player player, WeaponDefinition weapon, int ticksHeldFor, double rate, AmmoPick.Picked picked) {
        Optional<Double> bowSpeed = drawSpeed(weapons.find(BOW_ID));
        Optional<Double> unit = drawSpeed(Optional.of(weapon));
        if (bowSpeed.isEmpty() || unit.isEmpty()) {
            adapters.warnOnce("Slingshot '" + weapon.id() + "' cannot price its shot: it needs its own draw projectile and"
                    + " the plain Bow's ('" + BOW_ID + "' with a draw projectile); nothing is fired or spent");
            return;
        }
        ItemStack stack = player.getInventory().getItem(picked.slot());
        String material = stack == null ? null : stack.getType().name().toLowerCase(Locale.ROOT);
        int score = GearScoreItems.heldScore(player, adapters.keys(), adapters.weapons());
        SlingshotShot shot = SlingshotShot.of(picked.ammo(), material, unit.get(), bowSpeed.get(), score);
        trace(releaseLine(player.getName(), weapon.id(), ticksHeldFor, weapon.windTicks(), "shot", picked, shot)
                + RapidFire.traced(rate));
        Optional<CastResult> result = WeaponFire.attemptSlingshot(player, weapons, weaponService, adapters, cooldowns,
                cadence, shot, () -> spend(player, picked));
        // W4 (2026-12-12): a BROKEN slingshot is refused by WeaponFire's broken gate (nothing fired, nothing spent), and
        // says so as a broken Bow does (VanillaShots: BrokenNotice). Before its own durability no slingshot could break.
        if (saysBroken(result)) BrokenNotice.notify(player, cooldowns);
    }

    /** W4: the release's answer is the broken gate's refusal. Its own row in {@code SlingshotDurabilityTest}. */
    static boolean saysBroken(Optional<CastResult> result) {
        return result.isPresent() && result.get() instanceof CastResult.Broken;
    }

    /**
     * EXACTLY ONE ITEM, FROM THE PICKED SLOT, on a shot that fired (WeaponFire runs this on a Success only). None in
     * creative, as a creative bow spends no arrow (S4). Re-checked at the debit: the slot must still hold that
     * ammunition, and a PLAIN item ({@link PlainItems}: no key of ours at all), or nothing is taken.
     */
    private void spend(Player player, AmmoPick.Picked picked) {
        PlayerInventory inventory = player.getInventory();
        ItemStack stack = inventory.getItem(picked.slot());
        boolean creative = player.getGameMode() == GameMode.CREATIVE;
        boolean still = stack != null && !stack.getType().isAir() && PlainItems.isPlain(stack, adapters.keys())
                && ammo.forMaterial(stack.getType().name()).filter(picked.ammo()::equals).isPresent();
        int before = stack == null ? 0 : stack.getAmount();
        if (still && !creative) {
            if (before <= 1) inventory.setItem(picked.slot(), null);
            else stack.setAmount(before - 1);
        }
        int after = inventory.getItem(picked.slot()) == null ? 0 : inventory.getItem(picked.slot()).getAmount();
        trace("SLINGSPEND player=" + player.getName() + " slot=" + picked.slot() + " ammo=" + picked.ammo().id()
                + " before=" + before + " after=" + after + " creative=" + creative + " matched=" + still);
    }

    /** The id of the plain Bow, whose draw projectile's authored speed is every slingshot shot's 100% (S5). */
    static final String BOW_ID = "bow";

    private static Optional<Double> drawSpeed(Optional<WeaponDefinition> weapon) {
        return weapon.flatMap(w -> w.trigger(WeaponDefinition.DRAW_TRIGGER))
                .map(TriggerBinding::ability)
                .map(a -> a.cast() instanceof CastSpec.Projectile p ? p.speed() : null);
    }

    private void trace(String line) {
        if (adapters.mobTrace().getAsBoolean()) adapters.log().info(line);
    }

    /**
     * {@code SLINGRELEASE player=<p> weapon=<id> ticks=<h> wind=<w> result=<shot|below_wind|no_ammo>}, and on a shot
     * {@code ammo=<id> item=<material> slot=<i> speed=<s> bonus=<b> crit=<c>}. Under {@code /rpg mobtrace}, as the bow's
     * {@code BOWRELEASE} line is, so a gate reads it by named field.
     */
    static String releaseLine(String player, String weaponId, int ticks, int wind, String result, AmmoPick.Picked picked,
                              SlingshotShot shot) {
        String line = "SLINGRELEASE player=" + player + " weapon=" + weaponId + " ticks=" + ticks + " wind=" + wind
                + " result=" + result;
        if (picked == null || shot == null) return line;
        return line + String.format(Locale.ROOT, " ammo=%s item=%s slot=%d speed=%.3f bonus=%.3f crit=%.3f",
                picked.ammo().id(), shot.item(), picked.slot(), shot.speed(), shot.attackBonus(), shot.critBonus());
    }

    private AmmoPick.Slot slot(int index, ItemStack item) {
        if (item == null || item.getType().isAir() || item.getAmount() <= 0) return new AmmoPick.Slot(index, null, false);
        return new AmmoPick.Slot(index, item.getType().name().toLowerCase(Locale.ROOT),
                !PlainItems.isPlain(item, adapters.keys()));
    }

    private List<AmmoPick.Slot> mainSlots(PlayerInventory inventory) {
        ItemStack[] storage = inventory.getStorageContents();
        List<AmmoPick.Slot> slots = new ArrayList<>(storage.length);
        for (int i = 0; i < storage.length; i++) slots.add(slot(i, storage[i]));
        return slots;
    }
}
