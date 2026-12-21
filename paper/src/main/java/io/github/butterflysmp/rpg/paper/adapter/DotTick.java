package io.github.butterflysmp.rpg.paper.adapter;

import java.util.Locale;
import java.util.UUID;

/**
 * One damage-over-time tick, as the {@code DOTTICK} trace line reports it (WITHER-STATUS; the seat's S3
 * ruling, 2026-09-30: <i>"a DOTTICK line under /rpg mobtrace, carrying the target's uuid and type, the
 * status id, the applier's uuid, the amount sent, the cap in force, and the tick time. It is emitted
 * for BOTH scorch and wither, from the shared store"</i>).
 *
 * <p><b>THE BURN POOL (the seat's R13, 2026-12-20): {@code cap=} IS REPLACED BY {@code pool=<left> left=<ticks>}.</b>
 * The cap is deleted; the line keeps its leading fields, and now reports what the pool holds AFTER this tick and how
 * many ticks it has left after it, so a gate can read the whole schedule from the log.
 *
 * <p><b>Why it exists:</b> a DoT tick reaches {@code applyDamage} from the store's sink, not from
 * {@code CastExecutor}, so it has no {@code PLAYERHIT} line. Before this the tick rows' only witness was
 * the damage popup, read by eye. With it the tick rows are LOG-LINE rows, and the popup is secondary.
 *
 * <p><b>{@code sent} is what the store SENT</b>, {@code pool / ticks left} (the whole pool on the last tick), before
 * Defense (which a DoT bypasses anyway) and before the custom-health clamp. It is logged BEFORE the damage is dealt, so
 * the tick that kills a mob still has its line, ahead of the death.
 *
 * @param applier  null for a tick with no applier on record
 * @param poolLeft the pool after this tick's {@code sent} is taken off it
 * @param ticksLeft the ticks left after this one; 0 on the last
 */
public record DotTick(UUID victim, String victimType, String statusId, UUID applier,
                     double sent, double poolLeft, int ticksLeft) {

    /**
     * The log line, at server tick {@code tick}:
     * {@code DOTTICK <victim> <type> status=<id> applier=<uuid|-> sent=<%.3f> pool=<%.3f> left=<n> tick=<n>}.
     * {@code Locale.ROOT}, so the decimal point is a point on every machine (MOBHEAL's reason).
     */
    public String line(long tick) {
        return String.format(Locale.ROOT, "DOTTICK %s %s status=%s applier=%s sent=%.3f pool=%.3f left=%d tick=%d",
                victim, victimType, statusId, applier == null ? "-" : applier, sent, poolLeft, ticksLeft, tick);
    }
}
