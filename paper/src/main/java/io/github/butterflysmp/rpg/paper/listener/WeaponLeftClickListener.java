package io.github.butterflysmp.rpg.paper.listener;

import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.FireCadence;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponService;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.weapon.BrokenNotice;
import io.github.butterflysmp.rpg.paper.weapon.QuiverNotice;
import io.github.butterflysmp.rpg.paper.weapon.Quivers;
import io.github.butterflysmp.rpg.paper.weapon.WeaponFire;
import io.papermc.paper.event.player.PlayerArmSwingEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.EquipmentSlot;

/**
 * A REAL LEFT-CLICK FIRES THE HELD WEAPON'S {@code left_click} TRIGGER, read from Paper's {@code PlayerArmSwingEvent}
 * with {@code EquipmentSlot.HAND} (the seat's ruling (b) on S1, 2026-12-04).
 *
 * <h2>WHY THE EVENT AND NOT THE PACKET ANY MORE</h2>
 * Until 26.3 this was {@code WeaponSwingListener}, a PacketEvents listener on the {@code ANIMATION} packet, which hopped
 * to the player's thread. 26.3 removed the client's swing packet: its {@code ServerboundPunchPacket} carries no hand,
 * and PacketEvents 2.14.0 lists {@code PUNCH} and no {@code ANIMATION} for 26.3 (READ, docs/accounts/reads-26.3.md,
 * S1). CLAUDE.md prefers the Bukkit API over packets, and 26.3 gives one.
 *
 * <h2>WHAT RAISES THE EVENT ON 26.3 (READ, javap)</h2>
 * <ul>
 *   <li><b>The server</b>, {@code ServerGamePacketListenerImpl.handlePunch}, on the server thread: it returns early only
 *       when the player {@code isImmobile()}; otherwise it fires its left-click {@code PlayerInteractEvent} (air, or a
 *       block in ADVENTURE, or an entity beyond reach), then {@code PlayerArmSwingEvent(player, HAND)}, and only if
 *       that is NOT cancelled does it broadcast the swing and reset the attack strength.</li>
 *   <li><b>The client</b> sends the punch from {@code Minecraft.startAttack} (one press: an attack, a block's first
 *       hit, or a miss in air) and from {@code Minecraft.continueAttack} (each tick a held button keeps mining a
 *       block). A held button in air or at an entity sends no further punch; a use, a drop or any other swing sends
 *       none. (26.1.2 sent its swing packet from {@code LocalPlayer.swing}, for every swing of either hand.)</li>
 * </ul>
 *
 * <h2>THE TWO RULES THIS HANDLER KEEPS</h2>
 * <ul>
 *   <li><b>It never cancels the event</b> and changes nothing vanilla does with the punch: a cancel would skip vanilla's
 *       swing broadcast and its attack-strength reset (READ, above). Not {@code ignoreCancelled}, as the packet path
 *       before it was not: a swing another plugin cancels still fires the weapon.</li>
 *   <li><b>Main hand only</b> ({@link #isLeftClick}): the event's API takes any slot.</li>
 * </ul>
 *
 * <p>It runs on the player's own thread (the server thread on Paper; the event is raised there), so the body touches
 * Bukkit directly. Nothing hops. The body is the old {@code onSwing}, unchanged.
 */
public final class WeaponLeftClickListener implements Listener {

    private final AdapterContext adapters;
    private final WeaponRegistry weapons;
    private final WeaponService weaponService;
    private final CooldownTracker cooldowns;
    private final FireCadence fireCadence;
    private final io.github.butterflysmp.rpg.paper.summon.SummonService summons;

    public WeaponLeftClickListener(AdapterContext adapters, WeaponRegistry weapons,
                                   WeaponService weaponService, CooldownTracker cooldowns,
                                   FireCadence fireCadence,
                                   io.github.butterflysmp.rpg.paper.summon.SummonService summons) {
        this.adapters = adapters;
        this.weapons = weapons;
        this.weaponService = weaponService;
        this.cooldowns = cooldowns;
        this.fireCadence = fireCadence;
        this.summons = summons;   // 3b: a summon cast is decided before it is charged
    }

    /** ST3 (2026-12-08): the attack stamp. Bound after construction, by RpgPlugin; unbound, a swing stamps nothing. */
    private volatile io.github.butterflysmp.rpg.paper.weapon.StrengthStamps strength;

    public void bindStrength(io.github.butterflysmp.rpg.paper.weapon.StrengthStamps strength) {
        this.strength = strength;
    }

    @EventHandler
    public void onArmSwing(PlayerArmSwingEvent event) {
        if (!isLeftClick(event.getHand())) return;
        onSwing(event.getPlayer());
    }

    /** The left-click signal: a MAIN-HAND arm swing. Pure, so the suite holds it. */
    static boolean isLeftClick(EquipmentSlot hand) {
        return hand == EquipmentSlot.HAND;
    }

    /**
     * THE SELFTEST'S RELOAD (2026-11-22, the Breacher's brief, PR 2): exactly {@link #onSwing}, for a caller ALREADY on
     * the player's own thread (a scenario step runs there). Nothing is duplicated, so the step drives what a real
     * left-click drives, minus the event and its main-hand check.
     */
    public void swing(Player player) {
        onSwing(player);
    }

    /**
     * Runs on the thread that owns the player. This is where the weapon_id reject happens -- reading the held item is a
     * Bukkit call -- and it is delegated to WeaponFire, shared with the right-click handler. Silent: a swing that lands
     * nothing because you are mid-cooldown or out of mana does not deserve chat spam.
     *
     * BROKEN is the one outcome that speaks, and it is the reason this method reads the result at all rather than
     * discarding it. The compiler does NOT catch this: adding an arm to the sealed CastResult breaks the two exhaustive
     * switches, but an ignored Optional is not a switch, so a broken weapon would be silently cancelled here and the
     * player would be left swinging a sword that does nothing with no explanation. Every other outcome stays silent,
     * which is what preserves the swing-silence above.
     */
    private void onSwing(Player player) {
        // ST3 (the seat, 2026-12-08): EVERY main-hand swing of a melee weapon stamps his Strength, hit or miss, cast or
        // not, before anything below can return. This is the stamp's one seam (StrengthStamps' javadoc says why).
        io.github.butterflysmp.rpg.paper.weapon.StrengthStamps stamps = strength;
        if (stamps != null) stamps.onSwing(player);

        // THE DISMISSING CLICK FIRES NOTHING (Ben, 2026-12-19: "Left click the summon with its summon weapon to despawn
        // it. Nothing more."). Its attack dismissed his summon (RpgListeners.onSummonDismiss); this is the same click's
        // punch, which the server handles after the attack (READ, the 26.3 client's startAttack), so the weapon's
        // left_click (a Sic or a Mark at whatever stands behind, a saddle bite or burst) does not also fire. After the
        // stamp, which only a melee weapon takes and no summoner weapon is.
        if (summons != null && summons.takeDismissedSwing(player)) return;

        // THE RELOAD, AND IT IS TRIED BEFORE THE SWING. Left-click is the reload input for a weapon
        // with a magazine, and WeaponDefinition refuses a weapon that declares both a quiver and a left_click
        // trigger, so these two can never both apply to one item. A BOW gets neither: it has no reload, and it
        // may bind no left_click (Ben, 2026-12-23: "Left-click does nothing on a bow.").
        //
        // beginReload returns true only on a REAL TRANSITION, which is what makes it safe on this
        // path: a held button keeps mining a block raises this event once per tick (on 26.3 as on 26.1.2,
        // READ: Minecraft.continueAttack), so an unconditional start would push the deadline another
        // reload_ticks away twenty times a second and the weapon would never come back -- with nothing
        // anywhere reporting a problem.
        if (Quivers.tryReloadHeldWeapon(player, weapons, adapters, cooldowns)) {
            QuiverNotice.reloadStarted(player, cooldowns, adapters.notices());
            return;
        }

        WeaponFire.attempt(player, "left_click", weapons, weaponService, adapters, cooldowns,
                        fireCadence, summons)
                .ifPresent(result -> {
                    // THE COMPILER DID NOT HELP HERE, AND THE JAVADOC ABOVE PREDICTED THAT EXACTLY.
                    // Adding Empty and Reloading to the sealed CastResult broke the two exhaustive
                    // switches (RpgListeners, RpgCommand) and this file compiled CLEAN -- an ignored
                    // Optional is not a switch. Left-click is the input that RELOADS, so a refusal
                    // dropped here is dropped on the one input a quiver player presses when the
                    // weapon has stopped firing.
                    //
                    // Written as an exhaustive switch rather than another .filter() chain so the
                    // NEXT arm added to CastResult breaks this file too, instead of silently
                    // widening the set of outcomes that vanish on left-click.
                    switch (result) {
                        case CastResult.Broken ignored -> BrokenNotice.notify(player, cooldowns);
                        case CastResult.SummonRefused refused ->
                                io.github.butterflysmp.rpg.paper.summon.SummonNotice.notify(player, cooldowns, refused.notice());   // O4
                        case CastResult.Empty ignored -> QuiverNotice.empty(player, cooldowns, adapters.notices(),
                                QuiverNotice.heldStoreName(player, weapons, adapters.keys()));
                        case CastResult.Reloading reloading ->
                                QuiverNotice.reloading(player, cooldowns, adapters.notices(), reloading.ticksRemaining());
                        // Every other outcome stays silent, which is what preserves the
                        // swing-silence the javadoc above describes: a swing that lands nothing
                        // because you are mid-cooldown or out of mana does not deserve chat spam.
                        case CastResult.Success ignored -> { }
                        case CastResult.OnCooldown ignored -> { }
                        case CastResult.InsufficientResource ignored -> { }
                        case CastResult.UnknownAbility ignored -> { }
                        case CastResult.Locked ignored -> { }
                    }
                });
    }
}
