package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/**
 * Telling a player their quiver is empty, or still reloading, without spamming them.
 *
 * <p>{@link BrokenNotice}'s mechanism, reused wholesale: a throttle keyed in the existing
 * {@link CooldownTracker} under a {@code __}-prefixed id that no content filename could produce.
 * That class's javadoc gives the reason and it holds unchanged here -- the tracker is <i>"already
 * concurrent (Folia has two players on two region threads), already keyed per player, and already
 * cleared on quit by RpgListeners.onQuit, so this adds no state that can leak."</i> (As quoted when
 * written. Since 2026-12-17 a quit no longer clears the tracker; {@code CooldownTracker.onQuit} drops
 * the entries already over, which keeps the same no-leak property.)
 *
 * <h2>WHY NOT JUST CALL BrokenNotice</h2>
 *
 * <p>Because it would lie. {@code BrokenNotice} says <i>"Your weapon is broken -- repair it before
 * using it."</i> A full-durability Boltor with an empty magazine is neither broken nor repairable,
 * and a player has no way to check a message against the code the way a developer checks a comment.
 * The brief asked to reuse the throttle rather than invent messaging, and that is exactly what this
 * does: <b>same mechanism, same 40-tick window, different sentence.</b>
 *
 * <h2>SEPARATE THROTTLE KEYS, AND THAT IS NOT TIDINESS</h2>
 *
 * <p>Empty and reloading are the two halves of one loop -- you run dry, you reload, you run dry --
 * so sharing a bucket with each other or with {@code BrokenNotice} would let one state's message
 * suppress the other's. A player who empties a magazine and immediately presses fire would see
 * "empty" and then silence, rather than the reload countdown that tells them what to do about it.
 */
public final class QuiverNotice {

    private QuiverNotice() {}

    // *** THE ACTION BAR, NOT CHAT, AND THE WORDS ARE UNCHANGED. *** Ben's pick, 2026-09-23. A
    // magazine state is transient, so it belongs where transient things go; four of these in chat
    // is four permanent lines about a condition that lasted two seconds.
    //
    // THE THROTTLE IS STILL 40 TICKS AND STILL LOAD-BEARING. An action bar overwrites rather than
    // accumulating, so the SPAM is invisible here in a way it was not in chat -- which makes it
    // tempting to drop the throttle. Do not: these fire from a right-click handler and from a swing
    // path that sees roughly twenty arm-swing packets a second, and an action bar rewritten every
    // tick is a flickering one. The throttle is what makes it hold still long enough to read.
    //
    // *** AND THERE IS DELIBERATELY NO LIVE PER-TICK COUNTDOWN. *** The hotbar cooldown sweep on the
    // weapon itself is the progress indicator -- see QuiverSweep -- so a second, textual countdown
    // would be a duplicate readout of one fact, with two chances to disagree. `reloading` below
    // still names a remaining time because it answers a PRESS ("how long?"), not because anything
    // polls; it fires only when the player asks and only once per 40 ticks.

    /** Leading underscores so no content filename can collide -- {@code BrokenNotice}'s convention. */
    private static final String EMPTY_KEY = "__quiver_empty_notice";
    private static final String RELOADING_KEY = "__quiver_reloading_notice";

    /** {@code BrokenNotice}'s window, deliberately: held fire quiet, still responsive. */
    private static final int THROTTLE_TICKS = 40;

    private static final String EMPTY_SOUND = "block.dispenser.fail";
    private static final String RELOAD_SOUND = "item.crossbow.loading_start";
    private static final float SOUND_VOLUME = 1.0f;
    private static final float SOUND_PITCH = 1.0f;

    /**
     * ITS STORE IS EMPTY, SAID ONE WAY (the seat's A2.3, 2026-12-23): under the store's own name, {@code "Your magazine is
     * empty"} on a crossbow (T2 of the Ranger rework, 2026-12-05). {@code storeName} is {@code WeaponDefinition.storeName()},
     * and every caller names it. The form that named no store told a "quiver" to left-click, and is gone.
     */
    public static void empty(Player player, CooldownTracker cooldowns, io.github.butterflysmp.rpg.paper.hud.ActionBarNotices bar, String storeName) {
        if (!throttled(player, cooldowns, EMPTY_KEY)) return;
        bar.notice(player, Component.text(emptyText(storeName), NamedTextColor.GRAY), "quiver_empty");
        // Past the throttle check so message and sound are one notification and cannot drift apart,
        // exactly as BrokenNotice pairs them. Player#playSound, not World#playSound: the holder
        // hears it, nobody else does.
        player.playSound(player.getLocation(), EMPTY_SOUND, SOUND_VOLUME, SOUND_PITCH);
    }

    /**
     * T2: the store name of the weapon in his main hand, for a refusal site that holds a result but not the weapon. "Quiver"
     * when he holds none of ours, which cannot be the case where an {@code Empty} result came from.
     */
    public static String heldStoreName(Player player, io.github.butterflysmp.rpg.core.weapon.WeaponRegistry weapons,
                                       io.github.butterflysmp.rpg.paper.adapter.Keys keys) {
        return WeaponItems.heldWeaponId(player, keys).flatMap(weapons::find)
                .map(io.github.butterflysmp.rpg.core.weapon.WeaponDefinition::storeName)
                .orElse(io.github.butterflysmp.rpg.core.weapon.RangerType.BOW.storeName());
    }

    /**
     * T2: "Your magazine is empty -- left-click to reload." on a crossbow. ON A BOW (B7, 2026-12-23; Ben: "Bows no longer
     * reload. Left-click does nothing on a bow."): "Your quiver is empty.", and nothing to press: it refills itself. SEAT
     * PLACEHOLDER 2026-12-23, OPEN FOR BEN. Pure, so the wording is a unit row.
     */
    static String emptyText(String storeName) {
        boolean reloads = !storeName.equals(io.github.butterflysmp.rpg.core.weapon.RangerType.BOW.storeName());
        return "Your " + storeName.toLowerCase(java.util.Locale.ROOT) + " is empty" + (reloads ? " -- left-click to reload." : ".");
    }

    /**
     * A reload has just STARTED -- the only one of the three that reports a success.
     *
     * <p>Throttled on the same key as {@link #reloading}, deliberately: they are one event seen from
     * two sides ("it began" / "it is still going"), so sharing a bucket means a player who starts a
     * reload and immediately presses fire gets one message rather than two in the same tick.
     */
    public static void reloadStarted(Player player, CooldownTracker cooldowns, io.github.butterflysmp.rpg.paper.hud.ActionBarNotices bar) {
        if (!throttled(player, cooldowns, RELOADING_KEY)) return;
        bar.notice(player, Component.text("Reloading...", NamedTextColor.GRAY), "quiver_reload_started");
        player.playSound(player.getLocation(), RELOAD_SOUND, SOUND_VOLUME, SOUND_PITCH);
    }

    /**
     * A reload is already running. Carries the remaining time, so the refusal has an end in sight.
     *
     * <p>No sound: this fires while the player is holding fire through a reload they started
     * deliberately, so it is the most repeated of the three notices and the least informative. A
     * click every two seconds for something the player already knows is noise.
     */
    public static void reloading(Player player, CooldownTracker cooldowns, io.github.butterflysmp.rpg.paper.hud.ActionBarNotices bar, long ticksRemaining) {
        if (!throttled(player, cooldowns, RELOADING_KEY)) return;
        // A COOLDOWN LINE since 2026-12-12 (the cooldown-lines brief, L1 and L2): held 10 ticks or what remains, counting
        // down. READ: the reload's end is a tick STAMPED when it starts (QuiverState's completesAt; only a magazine has one) on
        // Bukkit's current tick, the door's clock, and ticksRemaining is completesAt minus THIS tick; nothing moves a
        // running reload's end. So completesAt minus the refresh's tick IS what really remains.
        long completesAt = bar.now() + ticksRemaining;
        bar.countdown(player, "quiver_reloading", new io.github.butterflysmp.rpg.core.hud.ActionBarHolds.Countdown<>(
                tick -> Math.max(0, completesAt - tick),
                remaining -> Component.text(io.github.butterflysmp.rpg.core.hud.CooldownLine.reloading(remaining),
                        NamedTextColor.GRAY)));
    }

    /** True if this notice may be sent now; stamps the window as a side effect when it may. */
    private static boolean throttled(Player player, CooldownTracker cooldowns, String key) {
        if (!cooldowns.isReady(player.getUniqueId(), key)) return false;
        cooldowns.trigger(player.getUniqueId(), key, THROTTLE_TICKS);
        return true;
    }
}
