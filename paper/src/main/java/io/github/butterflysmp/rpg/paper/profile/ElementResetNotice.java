package io.github.butterflysmp.rpg.paper.profile;

import io.github.butterflysmp.rpg.storage.PlayerProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;

/**
 * THE ONE-TIME NOTICE OF AN ELEMENT RESET (Update 6, the seat's K2, 2026-12-20; Ben: "Remove the Kinetic element", and
 * "Reset to no element"). {@code ProfileMigrations}' v5 -&gt; v6 step resets a Kinetic profile to no element and records
 * the id as pending; at his join, once the profile has settled and the call has hopped onto his own thread, this tells
 * him in one gray chat line, logs one server line, and clears the pending id (written through), so it is said once.
 *
 * <p>The id is cleared only after the line is sent. A quit before the hop leaves it pending, and the next login says it.
 */
public final class ElementResetNotice {

    private ElementResetNotice() {}

    /** SEAT PLACEHOLDER 2026-12-20: the chat line's words, and its colour (gray). */
    public static final String KINETIC_REMOVED = "The Kinetic element was removed. Choose a new element in the Nexus.";

    /** The chat line for a reset from {@code removed}. Only Kinetic was ever removed; any other id gets a plain line. */
    public static String chatLine(String removed) {
        return "kinetic".equals(removed) ? KINETIC_REMOVED
                : "The " + removed + " element was removed. Choose a new element in the Nexus.";
    }

    /** The server log line, one per reset player: his name, his class, the element removed, the tick. */
    public static String logLine(String name, String classId, String removed, int tick) {
        return "ELEMENT RESET player=" + name + " class=" + classId + " from=" + removed + " to="
                + PlayerProfile.NONE + " tick=" + tick;
    }

    /**
     * THE DECISION, PURE (Update 6 tidy, T6, 2026-12-20): the element to tell him was removed, or empty when nothing is
     * said: no profile, a player who is not online, or nothing pending. Split out of {@link #deliver} unchanged, so a
     * unit test executes the three branches; {@code online} is asked only when there is a profile, as before.
     */
    static Optional<String> pending(Optional<PlayerProfile> profile, BooleanSupplier online) {
        if (profile.isEmpty() || !online.getAsBoolean()) return Optional.empty();
        return Optional.ofNullable(profile.get().elementResetFromOrNull());
    }

    /**
     * Deliver the notice if one is pending. ON THE PLAYER'S OWN THREAD ONLY: it sends a chat line. A profile that is
     * absent, or has nothing pending, does nothing.
     */
    public static void deliver(Player player, Optional<PlayerProfile> profile, ProfileService profiles, Logger log,
                               int tick) {
        String removed = pending(profile, player::isOnline).orElse(null);
        if (removed == null) return;
        player.sendMessage(Component.text(chatLine(removed), NamedTextColor.GRAY));
        log.info(logLine(player.getName(), profile.get().archetypeId(), removed, tick));
        profiles.clearElementReset(player.getUniqueId());
    }
}
