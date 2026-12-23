package io.github.butterflysmp.rpg.core.ability.effect;

import io.github.butterflysmp.rpg.core.weapon.GearScore;

/**
 * WHAT A {@code recorded_damage} HIT DEALS (update 7's Time Bomb, P2, the seat, 2026-12-21). Ben: "your body explodes
 * dealing damage based on how much damage it recieved. Minimum 100 and scales with gearscore"; his answer "Only the minimum
 * scales (Recommended)": "The minimum is 100 times your gear score / 100. The damage the body took counts exactly as it was
 * dealt. The explosion deals whichever is larger."
 *
 * <p><b>THE TWO QUANTITIES, NAMED.</b> (1) THE FLOOR: the authored {@code floor} (Time Bomb's 100) times the caster's OWN
 * gear score over 100, through {@link GearScore#scaledDamage} and so its clamp (100 to the hard cap 500): continuous in the
 * score, never zero (the floor is refused at 0 or below). (2) THE RECORDED SUM: what Levitate's body recorded, each hit the
 * amount it would have SENT a player standing there, before defence ({@code Decoys.recorded}); NOT scaled again, and a sum
 * that is no number, or below zero, counts as 0. The larger of the two is dealt.
 *
 * <p><b>NO OTHER TERM OF A PLAYER'S DAMAGE SUM</b> (no enchant multiplier, class or level bonus, charge or crit): SEAT
 * PLACEHOLDER 2026-12-21, OPEN FOR BEN (the seat reads his example as leaving no room for one). The victim's side (its
 * defence, its fire resistance) still applies, at the damage port.
 */
public final class RecordedDamages {

    private RecordedDamages() {}

    /** The larger of the floor scaled by his own score, and the recorded sum as recorded. */
    public static double dealt(double floor, int ownScore, double recorded) {
        double scaledFloor = GearScore.scaledDamage(floor, ownScore);
        double sum = recorded > 0 ? recorded : 0.0;   // NaN fails the test, so it counts as 0
        return Math.max(scaledFloor, sum);
    }

    /**
     * {@code effects} with every {@code recorded_damage} in them (at the top, or inside a burst) carrying {@code sum}: what
     * a decoy's end runs. Anything else is returned as it is.
     */
    public static java.util.List<EffectSpec> filled(java.util.List<EffectSpec> effects, double sum) {
        java.util.List<EffectSpec> out = new java.util.ArrayList<>();
        for (EffectSpec e : effects) {
            if (e instanceof EffectSpec.RecordedDamage r) {
                out.add(r.withRecorded(sum));
            } else if (e instanceof EffectSpec.Burst b) {
                java.util.List<EffectSpec.Targeted> inner = new java.util.ArrayList<>();
                for (EffectSpec.Targeted t : b.effects()) {
                    inner.add(t instanceof EffectSpec.RecordedDamage r ? r.withRecorded(sum) : t);
                }
                out.add(new EffectSpec.Burst(b.radius(), inner, b.needsSight()));
            } else {
                out.add(e);
            }
        }
        return out;
    }

    /** The first {@code recorded_damage} in {@code effects} (at the top, or inside a burst): what the TIMEBOMB line names. */
    public static java.util.Optional<EffectSpec.RecordedDamage> first(java.util.List<EffectSpec> effects) {
        for (EffectSpec e : effects) {
            if (e instanceof EffectSpec.RecordedDamage r) return java.util.Optional.of(r);
            if (e instanceof EffectSpec.Burst b) {
                for (EffectSpec.Targeted t : b.effects()) {
                    if (t instanceof EffectSpec.RecordedDamage r) return java.util.Optional.of(r);
                }
            }
        }
        return java.util.Optional.empty();
    }
}
