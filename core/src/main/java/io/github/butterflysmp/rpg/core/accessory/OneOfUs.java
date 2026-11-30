package io.github.butterflysmp.rpg.core.accessory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * ONE OF US, the rules (the seat's G2, 2026-11-30, with Ben's amendment the same day: "Swap the Fire Resistance with the
 * Piglin brutes"). Pure, so every level and every verdict is a unit row; paper's {@code OneOfUsGuard} asks here.
 *
 * <pre>
 *   I    piglins do not START attacking him unless provoked          (PIGLINS_FROM)
 *   II   the vanilla Fire Resistance effect while a living piglin
 *        or piglin brute is within 16 blocks of him                  (FIRE_RESISTANCE_FROM)
 *   III  piglin brutes do not START attacking him unless provoked    (BRUTES_FROM)
 * </pre>
 *
 * Each level keeps the ones below. So at level II a brute still attacks him, and a brute within 16 blocks still gives him
 * Fire Resistance (the seat's amendment, stated).
 *
 * <h2>Provoked is the SERVER'S state, read at that moment (G2b)</h2>
 *
 * He is provoked toward a mob when its brain's {@code ANGRY_AT} names him, or its {@code UNIVERSAL_ANGER} memory is set.
 * READ (javap, 26.1.2 build 74): every vanilla provocation writes {@code ANGRY_AT} whatever he wears, for 600 ticks; an
 * ability hit writes it too, through {@code AbilityAnger} (the seat's P1). Nothing of One of Us is added to it.
 *
 * <h2>The START only (G2a, G2c)</h2>
 *
 * A refusal stops a mob STARTING to target him. A mob already attacking him when he puts the Clump on keeps attacking
 * until vanilla ends that fight (READ: no API seam ends a brain mob's fight). Accepted by the seat, OPEN FOR BEN.
 */
public final class OneOfUs {

    private OneOfUs() {}

    /** Ben: "Piglins wont attack you unless provoked" (level I). */
    public static final int PIGLINS_FROM = 1;
    /** Ben's amendment: Fire Resistance at level II. */
    public static final int FIRE_RESISTANCE_FROM = 2;
    /** Ben's amendment: piglin brutes at level III. */
    public static final int BRUTES_FROM = 3;

    /** "Near" for the Fire Resistance, in blocks. SEAT PLACEHOLDER 2026-11-30, OPEN FOR BEN. */
    public static final double NEAR_RADIUS = 16.0;

    /**
     * The Fire Resistance effect's length when refreshed, and the remaining length below which a pass refreshes it (CC'S
     * CALL, reported). The reconcile pass runs every 5 ticks ({@code PlayerHealthSystem.RECONCILE_PERIOD_TICKS}), so a
     * refresh is always due long before the effect could end: it never flickers. It stays above 200 ticks, the length
     * below which vanilla's HUD blinks an effect's icon. When no piglin or brute is within {@link #NEAR_RADIUS} on a pass
     * the effect (ours: ambient) is removed, so it ends within one pass (5 ticks) of the last one leaving.
     */
    public static final int FIRE_EFFECT_TICKS = 220;
    public static final int FIRE_REFRESH_BELOW_TICKS = 210;

    /** The bodies One of Us reads. Not zombified piglins, not hoglins (the brief: those are OTHER). */
    public enum Kind { PIGLIN, PIGLIN_BRUTE, OTHER }

    /** Why a mob counts as provoked, or NO. The first that holds, in this order. */
    public enum Provoked { NO, ANGRY_AT, UNIVERSAL_ANGER }

    /** Is {@code kind} neutral to a wearer at {@code level} (it does not START on him unless provoked)? */
    public static boolean neutral(Kind kind, int level) {
        return switch (kind) {
            case PIGLIN -> level >= PIGLINS_FROM;
            case PIGLIN_BRUTE -> level >= BRUTES_FROM;
            case OTHER -> false;
        };
    }

    /** Does a wearer at {@code level} get Fire Resistance near piglins? */
    public static boolean fireResistance(int level) {
        return level >= FIRE_RESISTANCE_FROM;
    }

    /** Does a living body of {@code kind} within {@link #NEAR_RADIUS} count as "near Piglins"? Piglins and brutes. */
    public static boolean countsAsNear(Kind kind) {
        return kind == Kind.PIGLIN || kind == Kind.PIGLIN_BRUTE;
    }

    /** The server's state, read: is the mob's ANGRY_AT this player, or is it universally angry? */
    public static Provoked provoked(UUID angryAt, UUID player, boolean universalAnger) {
        if (angryAt != null && angryAt.equals(player)) return Provoked.ANGRY_AT;
        if (universalAnger) return Provoked.UNIVERSAL_ANGER;
        return Provoked.NO;
    }

    /** Refuse this START? Only a neutral kind, at the wearer's level, toward a player it is not provoked by. */
    public static boolean refusesStart(Kind kind, int level, Provoked provoked) {
        return neutral(kind, level) && provoked == Provoked.NO;
    }

    /**
     * What the tooltip and the sheet say at {@code level}, one line per rule it grants, in level order. SEAT PLACEHOLDER
     * 2026-11-30 (the brief's own examples, in the amended order), OPEN FOR BEN.
     */
    public static List<String> lines(int level) {
        List<String> out = new ArrayList<>();
        if (level >= PIGLINS_FROM) out.add("Piglins are neutral");
        if (level >= FIRE_RESISTANCE_FROM) out.add("Fire Resistance near Piglins");
        if (level >= BRUTES_FROM) out.add("Piglin Brutes are neutral");
        return List.copyOf(out);
    }

    /** What one reconcile pass does to his Fire Resistance. */
    public enum FireAction { ADD, REMOVE, NONE }

    /**
     * One pass's decision (paper's {@code OneOfUsGuard.reconcileFire} acts on it). {@code wanted}: his level grants it and a
     * living piglin or brute is near. {@code present}, {@code ambient}, {@code remaining}: his current Fire Resistance.
     * {@code ours}: we put it on. ADD only over nothing or over our own once it falls below the refresh mark; REMOVE only
     * ours, and only when it is ambient (ours is); a potion's effect is never touched, and none of ours is added over it.
     */
    public static FireAction fireAction(boolean wanted, boolean present, boolean ambient, int remaining, boolean ours) {
        if (wanted) {
            if (!present) return FireAction.ADD;
            return ours && ambient && remaining < FIRE_REFRESH_BELOW_TICKS ? FireAction.ADD : FireAction.NONE;
        }
        return ours && present && ambient ? FireAction.REMOVE : FireAction.NONE;
    }

    /** {@link #lines} on one line, for the table's cell and its reply. */
    public static String effectLine(int level) {
        return String.join(", ", lines(level));
    }
}
