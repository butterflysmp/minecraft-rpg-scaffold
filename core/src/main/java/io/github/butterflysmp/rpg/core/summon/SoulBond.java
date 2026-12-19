package io.github.butterflysmp.rpg.core.summon;

import io.github.butterflysmp.rpg.core.mob.MobHostility;

/**
 * SOUL BOND, DECIDED (the seat's brief of 2026-12-08, S3, S4 and S6). Pure: which hits on a rider his summon takes, and what
 * the bond takes off a hit on the summon. The Paper side ({@code BukkitCombatant}'s one {@code applyNow}) reads the world and
 * acts on these.
 *
 * <p>Ben: <i>"While riding your summon, your health pools are merged. Damage your summon takes is reduced by 10/20/30%."</i>
 * and, to the merged-pools question, his answer B: <i>"The wolf takes your hits. While you ride, damage aimed at you comes out
 * of the wolf's health instead, and you only start losing your own once the wolf is dead."</i>
 */
public final class SoulBond {

    private SoulBond() {}

    /**
     * WHERE A HIT ON HIM CAME FROM, as S4 sorts it. Read at the seam from the hit's own facts, in this order (the first that
     * holds wins), by {@link #classify}:
     * <ul>
     *   <li>{@link #VOID}: the void tick, which the seam is told of by its caller (S7: unchanged);</li>
     *   <li>{@link #WORLD_OR_SELF}: the hit's source is HIM (every rerouted cause with no causing entity is credited to its
     *       victim: a fall, fire, lava, drowning), or the hit names no source at all. 2026-12-18 (Ben's bug, "fall damage
     *       is delt to the player not the summon"): a FALL taken while he rides a summon never reaches this sort; paper
     *       cancels his and the summon takes its own ({@code SummonWorldDamage}), so S3 still reduces it on a bonded one;</li>
     *   <li>{@link #OTHER_PLAYER}: the attacker's side is PLAYER (another player, PvP);</li>
     *   <li>{@link #SUMMON}: the attacker's side is SUMMON;</li>
     *   <li>{@link #MOB}: the attacker's side is MOB (a mob's melee, shot, beam, blast or status tick).</li>
     * </ul>
     */
    public enum Source {
        MOB, WORLD_OR_SELF, OTHER_PLAYER, SUMMON, VOID;

        /** The token a trace line prints. */
        public String token() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * S4's sort, from the facts the seam has. {@code attacker} is the side {@code CombatSides.attackerOf} resolved for the hit
     * (its explicit side, else its source's); {@code sourceIsVictim} is "the hit's source id is his own"; {@code sourceAbsent}
     * is "the hit names no source id".
     */
    public static Source classify(boolean voidTick, MobHostility.Side attacker, boolean sourceIsVictim, boolean sourceAbsent) {
        if (voidTick) return Source.VOID;
        if (sourceIsVictim || sourceAbsent) return Source.WORLD_OR_SELF;
        return switch (attacker) {
            case PLAYER -> Source.OTHER_PLAYER;
            case SUMMON -> Source.SUMMON;
            case MOB -> Source.MOB;
        };
    }

    /**
     * S4: IS THIS HIT ON HIM TAKEN BY HIS SUMMON? When ALL hold: he is seated on a summon he owns ({@code seatedOnOwn}), it was
     * cast with Soul Bond ({@code bondPercent} above 0), the hit is a hit ({@code amount} above 0; a heal never reaches the
     * damage seam, and a zero or negative figure stays his), and its source is a mob, or no attacker but himself or the world.
     * Another player's hit, a summon's hit and the void stay his.
     */
    public static boolean takenBySummon(boolean seatedOnOwn, double bondPercent, Source source, double amount) {
        if (!seatedOnOwn || !(bondPercent > 0.0) || !(amount > 0.0)) return false;
        return source == Source.MOB || source == Source.WORLD_OR_SELF;
    }

    /**
     * S3: A HIT THAT REACHES A BONDED SUMMON'S HEALTH, REDUCED: {@code amount x (1 - percent/100)}, once, before the store,
     * ridden or not. A percent of 0 (no Soul Bond) returns the amount unchanged.
     */
    public static double reduced(double amount, double bondPercent) {
        if (!Double.isFinite(bondPercent) || bondPercent < 0.0 || bondPercent > 100.0) {
            throw new IllegalArgumentException("a soul bond percent is 0 to 100, was " + bondPercent);
        }
        return amount * (1.0 - bondPercent / 100.0);
    }
}
