package io.github.butterflysmp.rpg.paper.build;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;

/**
 * Why an Ability Stone input did not cast: an ACTION-BAR line, never chat (PLAN-build-system.md section
 * 2.5, and the seat's slice-1 rule 3). {@code QuiverNotice}'s shape.
 *
 * <p><b>THROTTLED, AND IT HAS TO BE.</b> Ruling 19 makes every held input try the cast, and a held left
 * click on a block swings EVERY tick (measured, section 3.1.0.1) -- so an unthrottled refusal would
 * rewrite the action bar twenty times a second. {@link #THROTTLE_TICKS} is short enough that the
 * seconds-left figure still visibly counts down.
 *
 * <p><b>IT HOLDS THE BAR</b> (the notice-holds brief, 2026-12-12; Ben: "all cooldown messages showing up at the action
 * bar ... the action bar stats ... override the cooldowns almost instantly"). Every line here goes through the one door,
 * {@code ActionBarNotices}: every line but the cooldown line for {@code NoticeHolds.HOLD_TICKS}, its text fixed. SINCE
 * 2026-12-12 (the cooldown-lines brief, L2; BEN: "only show for 0.5s and the timer should update while it occupies the
 * action bar") the cooldown line is a COOLDOWN LINE: held {@code CooldownLine.HOLD_TICKS} or what remains, counting down.
 */
public final class StoneNotice {

    private StoneNotice() {}

    // Three keys, each its own bucket (NoticeThrottleKeysTest): a player who is both short of mana and
    // then on cooldown must see the second line, not have it swallowed by the first one's window.
    private static final String COOLDOWN_KEY = "__stone_cooldown_notice";
    private static final String MANA_KEY = "__stone_mana_notice";
    private static final String NO_LOADOUT_KEY = "__stone_no_loadout_notice";
    private static final String EMPTY_SLOT_KEY = "__stone_empty_slot_notice";

    static final int THROTTLE_TICKS = 10;

    /**
     * A COOLDOWN LINE (the cooldown-lines brief, 2026-12-12, L1 and L2): held 10 ticks or what remains, its seconds read
     * LIVE from the tracker under {@code abilityId} (the key the cast checked) at every refresh, so the tenths count down.
     */
    public static void onCooldown(Player player, CooldownTracker cooldowns, io.github.butterflysmp.rpg.paper.hud.ActionBarNotices bar, String abilityDisplayName,
                                  String abilityId) {
        if (!throttled(player, cooldowns, COOLDOWN_KEY)) return;
        Component name = MiniMessage.miniMessage().deserialize(abilityDisplayName);
        java.util.UUID id = player.getUniqueId();
        bar.countdown(player, "stone_cooldown", new io.github.butterflysmp.rpg.core.hud.ActionBarHolds.Countdown<>(
                tick -> cooldowns.ticksRemaining(id, abilityId),
                remaining -> readyIn(name, remaining)));
    }

    /** {@code <name> -- ready in 4.9s}: the name as given, the rest gray. The Stone's line, and L3's weapon line. */
    public static Component readyIn(Component name, long remaining) {
        return name.append(Component.text(io.github.butterflysmp.rpg.core.hud.CooldownLine.readyIn(remaining),
                NamedTextColor.GRAY));
    }

    /**
     * Not enough of the cost's RESOURCE. READ (2026-11-29, U3): until then the reply said "mana" whatever the cost, so a
     * souls cost read "needs 20 mana". It now names the resource ({@link #notEnoughText}); a mana cost reads as before.
     * The wording is a SEAT PLACEHOLDER, OPEN FOR BEN.
     */
    public static void notEnoughMana(Player player, CooldownTracker cooldowns, io.github.butterflysmp.rpg.paper.hud.ActionBarNotices bar, String abilityDisplayName,
                                     String resourceId, double required, double available) {
        if (!throttled(player, cooldowns, MANA_KEY)) return;
        bar.notice(player, MiniMessage.miniMessage().deserialize(abilityDisplayName)
                .append(Component.text(notEnoughText(resourceId, required, available), NamedTextColor.GRAY)),
                "stone_not_enough");
    }

    /** {@code " -- needs 30 mana, you have 12"}; {@code " -- needs 1 souls, you have 0"} (a cost of all, U3). */
    static String notEnoughText(String resourceId, double required, double available) {
        return " -- needs %.0f %s, you have %.0f".formatted(required, resourceId, available);
    }

    /**
     * No loadout: class or element is {@code none}, or the cell has no pool. It points at the Build screen,
     * the only place a class and an element are chosen (slice 3).
     */
    public static void noLoadout(Player player, CooldownTracker cooldowns, io.github.butterflysmp.rpg.paper.hud.ActionBarNotices bar) {
        if (!throttled(player, cooldowns, NO_LOADOUT_KEY)) return;
        bar.notice(player, Component.text(
                "Choose a class and an element first: open the Nexus, then Build.", NamedTextColor.YELLOW),
                "stone_no_loadout");
    }

    /**
     * The input's slot is empty: a SAVED loadout names an ability its pool no longer offers there
     * ({@code LoadoutResolution}). The Build screen is where a slot is filled
     * (slice 3).
     */
    public static void emptySlot(Player player, CooldownTracker cooldowns, io.github.butterflysmp.rpg.paper.hud.ActionBarNotices bar) {
        if (!throttled(player, cooldowns, EMPTY_SLOT_KEY)) return;
        bar.notice(player, Component.text("Nothing is equipped in that slot.", NamedTextColor.GRAY), "stone_empty_slot");
    }

    private static boolean throttled(Player player, CooldownTracker cooldowns, String key) {
        if (!cooldowns.isReady(player.getUniqueId(), key)) return false;
        cooldowns.trigger(player.getUniqueId(), key, THROTTLE_TICKS);
        return true;
    }
}
