package io.github.butterflysmp.rpg.core.souls;

/**
 * WHICH CREDITED KILLS CAN GRANT SOULS (the seat's S4, 2026-11-28). The kill is already credited to a player by the
 * engine's one credit ({@code MobDeathSystem}); this decides only whether that kill may reach the harvesting check.
 *
 * <ul>
 *   <li><b>THE VICTIM IS NOT A PLAYER</b> (BEN: "Any mob you kill, no players and no summons").</li>
 *   <li><b>THE VICTIM IS NOT A SUMMON</b>, anyone's (BEN, the same words).</li>
 *   <li><b>THE KILLING BLOW IS NOT A SUMMON'S</b> (NOT STATED by Ben; SEAT PLACEHOLDER 2026-11-28, OPEN FOR BEN: a kill
 *       by his summon does not count). READ: the engine credits a summon's kill to its OWNER, so without this clause it
 *       would count. Named here so it can be reversed in one place.</li>
 * </ul>
 */
public final class SoulKillRule {

    private SoulKillRule() {}

    /** Why a credited kill did not reach the harvesting check, or {@link #COUNTS}. */
    public enum Verdict { COUNTS, PLAYER_VICTIM, SUMMON_VICTIM, SUMMON_KILL }

    public static Verdict judge(boolean victimIsPlayer, boolean victimIsSummon, boolean killingBlowBySummon) {
        if (victimIsPlayer) return Verdict.PLAYER_VICTIM;
        if (victimIsSummon) return Verdict.SUMMON_VICTIM;
        if (killingBlowBySummon) return Verdict.SUMMON_KILL;
        return Verdict.COUNTS;
    }
}
