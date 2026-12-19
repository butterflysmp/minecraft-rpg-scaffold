package io.github.butterflysmp.rpg.core.combat;

import java.util.Locale;
import java.util.UUID;

/**
 * A PLAYER HURT THROUGH OUR OWN DAMAGE DOOR HEARS VANILLA'S OWN HURT SOUND, WHERE THE MANUAL HURT FLASH PLAYS.
 *
 * <p>Ben, 2026-12-18, verbatim: "Bug, when a knell hits a player, there is no hit sound". The Knell's beam, like every hit
 * that lands through {@code CombatantHandle.applyDamage} without a vanilla damage event (the Phage's blast, a mob's shot,
 * a pounce, a player's ability on another player, a status tick), gave him the manual hurt flash and no sound: vanilla
 * plays the hurt sound from its own damage path, which our door bypasses.
 *
 * <p><b>The rule, SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN:</b> a PLAYER whose hit through our door (a) passes the
 * flash's existing gate ({@code getNoDamageTicks() == 0}: no vanilla event already flashed and sounded this hit) and
 * (b) DEALT MORE THAN ZERO hears vanilla's hurt sound, and so do those near him. One rule, no throttle and no status
 * exception: a Scorch tick on a player under Fire Resistance sounds once a second (it already flashes once a second); a
 * wither tick may sound every two seconds beside vanilla's own.
 *
 * <p><b>The flash is not this rule's.</b> It keeps its own gate unchanged, and still plays on a hit that dealt nothing
 * (an untracked target, a zero amount): an existing defect, recorded OPEN, not fixed here. A MOB victim is unchanged.
 */
public final class PlayerHurtSound {

    private PlayerHurtSound() {}

    /**
     * Does this landed hit sound?
     *
     * @param victimIsPlayer is the victim a player (a mob is unchanged)
     * @param flashGateOpen  the flash's own gate, read at the flash's site: no vanilla event set i-frames on this hit
     * @param dealt          the post-mitigation amount that landed ({@code DamageOutcome.dealt}); NaN does not sound
     */
    public static boolean sounds(boolean victimIsPlayer, boolean flashGateOpen, double dealt) {
        return victimIsPlayer && flashGateOpen && dealt > 0.0;
    }

    /** The {@code HURTSOUND} trace line: what the server sent, to whom, and when. A client's ears are not in it. */
    public static String line(String victim, UUID id, String key, String category, float volume, float pitch, long tick) {
        return String.format(Locale.ROOT, "HURTSOUND victim=%s id=%s key=%s category=%s volume=%.2f pitch=%.2f tick=%d",
                victim, id, key, category, volume, pitch, tick);
    }
}
