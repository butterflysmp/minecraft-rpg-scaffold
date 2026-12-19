package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/**
 * Telling a player their TOOL is broken (Ben's bug, 2026-12-18: "Bug, tools can fully break, tested on Iron Pickaxe"). The
 * sibling of {@link ShieldBrokenNotice}, mirrored from it for the same two reasons: {@link BrokenNotice}'s text says
 * "weapon", which a pickaxe is not, and its throttle key would let a broken weapon silence a broken tool for two seconds.
 *
 * <p><b>THE WORDING IS A SEAT PLACEHOLDER, 2026-12-18, OPEN FOR BEN</b>, in the form of the other two notices.
 *
 * <p>Played once on the wear that crosses into broken ({@code ToolDurability.floorVanillaWear}) and, throttled, on each
 * refused use afterwards (a block break, a shear). The same sound key the other two proved from the pinned api.
 */
public final class ToolBrokenNotice {

    private ToolBrokenNotice() {}

    /** The tracker key, distinct from the weapon's and the shield's. Leading underscores: no ability id can collide. */
    private static final String KEY = "__broken_tool_notice";

    /** Matches the other two: long enough that a held mouse button is quiet, short enough to remind. */
    private static final int THROTTLE_TICKS = 40;

    /** {@code BrokenNotice.BROKEN_SOUND}'s key, inherited so the three notices sound like one system. */
    private static final String BROKEN_SOUND = "entity.item.break";

    private static final float BROKEN_SOUND_VOLUME = 1.0f;
    private static final float BROKEN_SOUND_PITCH = 1.0f;

    /** Tell {@code player} their tool is broken, at most once per {@link #THROTTLE_TICKS}. On the player's own thread. */
    public static void notify(Player player, CooldownTracker cooldowns) {
        if (!cooldowns.isReady(player.getUniqueId(), KEY)) return;
        cooldowns.trigger(player.getUniqueId(), KEY, THROTTLE_TICKS);
        player.sendMessage(Component.text(
                "Your tool is broken -- repair it before using it.", NamedTextColor.GRAY));
        player.playSound(player.getLocation(), BROKEN_SOUND,
                BROKEN_SOUND_VOLUME, BROKEN_SOUND_PITCH);
    }
}
