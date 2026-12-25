package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/**
 * The two things a Dragon's Plume has to tell its wielder, and the one it must not.
 *
 * <p>{@link QuiverNotice}'s mechanism, reused wholesale: a throttle keyed in the existing
 * {@link CooldownTracker} under {@code __}-prefixed ids no content filename could produce. That
 * class's argument holds unchanged -- the tracker is already concurrent, already keyed per player,
 * and already bounded at every quit ({@code CooldownTracker.onQuit} drops entries already over), so
 * this adds no state that can leak.
 *
 * <h2>THREE REASONS REACH A RELEASE AND THEY ARE NOT ONE REFUSAL</h2>
 *
 * <pre>
 * BELOW_VANILLA_FLOOR        SILENT. Nothing happened, so nothing is said.
 * NO_ROUNDS                  {@link #noRounds} -- his quiver is empty.
 * the draw never started     {@link #noDraw}   -- his quiver is empty, so vanilla found no arrow to draw.
 * </pre>
 *
 * <p><b>The silence is a decision and is the easiest of the three to get wrong.</b> A release under
 * {@code DrawRelease.MIN_RELEASE_TICKS} is a twitch vanilla would not have fired either; the player
 * has not asked for a shot, and answering a question they did not ask is how a notice becomes noise.
 * {@code DrawRelease.decide} checks the floor FIRST for exactly this reason, so a sub-floor twitch on
 * an empty magazine is silent rather than a lecture about ammunition.
 *
 * <h2>TWO MOMENTS, ONE SENTENCE (the seat's B7a, 2026-12-23)</h2>
 *
 * <pre>
 * noRounds   fires at a REAL RELEASE         -- PlumeDraw.fire, off DrawRelease.Reason
 * noDraw     fires when there was NO RELEASE -- PlumeDraw's scheduled tick finding
 *                                               hasActiveItem() false one tick after the interact,
 *                                               and his quiver at 0
 * </pre>
 *
 * <p>Both say {@link #QUIVER_EMPTY}, because both are the same fact and neither has a remedy but waiting: Ben,
 * 2026-12-23, <i>"Bows no longer reload." "The quiver refills itself: 2 arrows a second." "Bows do not need arrows in the
 * inventory."</i> So nothing here tells him to left-click, or to carry, hold or load an arrow. Until then the second was
 * {@code noArrow}, which told him to put a plain Arrow in his off-hand; it was written with its own deletion trigger (the day
 * that requirement is replaced) and is deleted on it. A bow that does not draw while his quiver HOLDS an arrow says nothing
 * ({@code PlumeDraw.refusedForWantOfARound}).
 *
 * <p>They keep one throttle each, as they had: a release with nothing and then a draw that does not start are two presses,
 * and the second one's answer must not be swallowed by the first's.
 */
public final class PlumeNotice {

    private PlumeNotice() {}

    // *** THE ACTION BAR, NOT CHAT, AND THE WORDS ARE UNCHANGED. *** Ben's action-bar pick,
    // 2026-09-23, reaching these two on 2026-09-24. QuiverNotice moved in this branch's first commit
    // and these were left behind -- a split the pick did not ask for, and the player-facing result was
    // that a Plume put its refusals in two different places depending on which refusal it was.
    //
    // THE ARGUMENT IS QuiverNotice'S AND IT TRANSFERS WITHOUT CHANGE: a magazine state is transient,
    // so it belongs where transient things go, and a permanent chat line about a condition that lasted
    // two seconds is the wrong shape.
    //
    // THE THROTTLE IS STILL 40 TICKS AND STILL LOAD-BEARING, for QuiverNotice's reason: an action bar
    // overwrites rather than accumulating, so the SPAM becomes invisible rather than absent. noDraw in
    // particular fires from a SCHEDULED TICK, and a held right-click on a bow with no arrow re-enters
    // onDrawStarted on every interact packet.
    //
    // *** NOT SWEPT, AND RECORDED AS UNRULED RATHER THAN EXCLUDED. *** Measured 2026-09-24: three
    // notices still send to chat -- BrokenNotice, ShieldBrokenNotice and NexusCollisionNotice, one
    // sendMessage each. Ben's pick was about the QUIVER's notices and nobody has put the question for
    // those three, whose subjects are not transient in the same way (a broken item stays broken). The
    // question is open, not answered; NoticeSurfaceTest scopes itself to the quiver family for exactly
    // that reason and says so.

    /** Leading underscores so no content filename can collide -- {@code BrokenNotice}'s convention. */
    private static final String NO_ROUNDS_KEY = "__plume_no_rounds_notice";

    /** ITS OWN KEY, as {@code noArrow} had: see the class javadoc. */
    private static final String NO_DRAW_KEY = "__plume_no_draw_notice";

    /** B7 and B7a: the one thing a bow says about its rounds. SEAT PLACEHOLDER 2026-12-23, OPEN FOR BEN. */
    static final String QUIVER_EMPTY = "Your quiver is empty.";

    /** {@code QuiverNotice}'s window, deliberately: repeated presses stay quiet, still responsive. */
    private static final int THROTTLE_TICKS = 40;

    /**
     * The project's refusal sound. <b>Declared here rather than shared, which is the house shape</b>
     * -- {@code QuiverNotice} and {@code BrokenNotice} each own their sound constants too. A shared
     * constants class would couple three surfaces that have nothing else in common.
     */
    private static final String REFUSAL_SOUND = "block.dispenser.fail";
    private static final float SOUND_VOLUME = 1.0f;
    private static final float SOUND_PITCH = 1.0f;

    /**
     * The draw was earned and his quiver could not pay for it. (Until 2026-12-23 this named a remedy, "Left-click to
     * reload.", and the hold; there is no reload now, and an arrow arrives by itself.)
     */
    public static void noRounds(Player player, CooldownTracker cooldowns, io.github.butterflysmp.rpg.paper.hud.ActionBarNotices bar) {
        if (!throttled(player, cooldowns, NO_ROUNDS_KEY)) return;
        bar.notice(player, Component.text(QUIVER_EMPTY, NamedTextColor.GRAY), "plume_no_rounds");
        // Past the throttle check so message and sound are one notification and cannot drift apart,
        // exactly as BrokenNotice and QuiverNotice pair them. Player#playSound, not World#playSound:
        // the holder hears it, nobody else does.
        player.playSound(player.getLocation(), REFUSAL_SOUND, SOUND_VOLUME, SOUND_PITCH);
    }

    /**
     * HIS BOW DID NOT DRAW, BECAUSE HIS QUIVER IS EMPTY. {@code BowItem.use} returns FAIL when {@code getProjectile} finds
     * nothing, so the bow never pulls back and <b>no release event is delivered at all</b>: without this it is
     * indistinguishable from a broken item. The arrow vanilla finds is the Nexus slot's, which shows his count and is the star
     * at 0. {@code PlumeDraw.refusedForWantOfARound} decides when.
     */
    public static void noDraw(Player player, CooldownTracker cooldowns, io.github.butterflysmp.rpg.paper.hud.ActionBarNotices bar) {
        if (!throttled(player, cooldowns, NO_DRAW_KEY)) return;
        bar.notice(player, Component.text(QUIVER_EMPTY, NamedTextColor.GRAY), "plume_no_draw");
        player.playSound(player.getLocation(), REFUSAL_SOUND, SOUND_VOLUME, SOUND_PITCH);
    }

    /** True if this notice may be sent now; stamps the window as a side effect when it may. */
    private static boolean throttled(Player player, CooldownTracker cooldowns, String key) {
        if (!cooldowns.isReady(player.getUniqueId(), key)) return false;
        cooldowns.trigger(player.getUniqueId(), key, THROTTLE_TICKS);
        return true;
    }
}
