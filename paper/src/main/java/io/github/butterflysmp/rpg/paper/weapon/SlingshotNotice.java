package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/**
 * A SLINGSHOT WOUND UP WITH NOTHING TO SHOOT (S4, 2026-12-06), in {@link QuiverNotice}'s form: a gray action-bar line
 * that names the remedy, the dispenser's fail sound, and its own 40-tick throttle key, so held releases stay quiet.
 *
 * <p>SEAT PLACEHOLDER 2026-12-06, OPEN FOR BEN: the wording ({@link #NO_AMMO_TEXT}).
 */
public final class SlingshotNotice {

    private SlingshotNotice() {}

    /** SEAT PLACEHOLDER 2026-12-06: the words. */
    public static final String NO_AMMO_TEXT =
            "You have nothing to shoot -- carry a nugget, an egg, a snowball, flint or an amethyst shard.";

    private static final String NO_AMMO_KEY = "__slingshot_no_ammo_notice";
    private static final int THROTTLE_TICKS = 40;
    private static final String EMPTY_SOUND = "block.dispenser.fail";

    public static void noAmmo(Player player, CooldownTracker cooldowns, io.github.butterflysmp.rpg.paper.hud.ActionBarNotices bar) {
        if (!cooldowns.isReady(player.getUniqueId(), NO_AMMO_KEY)) return;
        cooldowns.trigger(player.getUniqueId(), NO_AMMO_KEY, THROTTLE_TICKS);
        bar.notice(player, Component.text(NO_AMMO_TEXT, NamedTextColor.GRAY), "slingshot_no_ammo");
        player.playSound(player.getLocation(), EMPTY_SOUND, 1.0f, 1.0f);
    }
}
