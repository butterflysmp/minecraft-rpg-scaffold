package io.github.butterflysmp.rpg.core.enchant;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.effect.EffectSpec;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * THE WHISPER OF THE VOID'S PULL, PURE (the seat's brief R1, 2026-12-18). Ben, verbatim: "Default the void pull is 4
 * blocks and every 4th shot. Level 1 is 5 blocks, level 2 is 6 blocks and 3rd shot, level 3 is 7 blocks and 2nd shot."
 *
 * <ul>
 *   <li>{@link #inForce}: THE ONE PLACE that answers which row is in force: the weapon's authored default
 *       ({@link EffectSpec.ShotPull}) when no {@link EnchantBehaviour.VoidPull} for this weapon is active, else that
 *       behaviour's level. Asked on the SHOT's frame, so the arrow carries the row it was fired with.</li>
 *   <li>{@link #decide}: given a player's count before this arrow and the N in force, does THIS arrow carry the pull, and
 *       what is the count after. Arrows 1 to N - 1 carry nothing; arrow N carries it and the count returns to 0. If N fell
 *       (a higher level was bought) and the count is already N - 1 or more, the next arrow carries it.</li>
 * </ul>
 */
public final class VoidPulls {

    private VoidPulls() {}

    /** The row in force: the pull's {@code reach} in blocks, which arrow carries it ({@code every}), the {@code level} (0: none). */
    public record InForce(double reach, int every, int level) {}

    /** One arrow's decision: the count {@code before} it, the count {@code after} it, the N in force, and whether it carries. */
    public record Decision(int before, int after, int every, boolean carries) {}

    /** The weapon's own pull in {@code onHit}, if it authors one (the first; the loader allows one). */
    public static Optional<EffectSpec.ShotPull> authored(List<? extends EffectSpec> onHit) {
        for (EffectSpec e : onHit) if (e instanceof EffectSpec.ShotPull p) return Optional.of(p);
        return Optional.empty();
    }

    /**
     * THE ROW IN FORCE for a shot of {@code abilityId} ({@code <weapon>/<input>}) carrying {@code behaviours}: the first
     * active {@link EnchantBehaviour.VoidPull} whose weapon made this cast, at its level; none, and the weapon's default.
     * The weapon check is the cast's, as a chain's is: the dev command can stage any enchant on any weapon.
     */
    public static InForce inForce(EffectSpec.ShotPull authored, String abilityId, List<ActiveBehaviour> behaviours) {
        for (ActiveBehaviour active : behaviours) {
            if (active.behaviour() instanceof EnchantBehaviour.VoidPull pull
                    && abilityId != null && abilityId.startsWith(pull.weaponId() + "/")) {
                return new InForce(pull.reachAt(active.level()), pull.everyAt(active.level()), active.level());
            }
        }
        return new InForce(authored.shape().reach(), authored.every(), 0);
    }

    /** One arrow fired: see the class javadoc. {@code before} below 0 is read as 0. */
    public static Decision decide(int before, int every) {
        if (every < 1) throw new IllegalArgumentException("every must be 1 or more, was " + every);
        int from = Math.max(0, before);
        int next = from + 1;
        boolean carries = next >= every;
        return new Decision(from, carries ? 0 : next, every, carries);
    }

    /**
     * THE SHOT LINE (Part C), one per arrow fired, under {@code /rpg mobtrace}: {@code VOIDPULL shot player=<name>
     * source=<ability> level=<L> before=<n> after=<n> every=<N> reach=<r> carries=<true|false> tick=<t>}.
     */
    public static String shotLine(String player, String source, InForce force, Decision d, long tick) {
        return "VOIDPULL shot player=" + player + " source=" + source + " level=" + force.level() + " before=" + d.before()
                + " after=" + d.after() + " every=" + d.every() + " reach=" + num(force.reach()) + " carries=" + d.carries()
                + " tick=" + tick;
    }

    /**
     * THE PLACED LINE (Part C), one per pull placed, under {@code /rpg mobtrace}: {@code VOIDPULL placed player=<name>
     * source=<ability> target=<kind> <uuid> at=<x> <y> <z> reach=<r> tick=<t>}, {@code at} the target's FEET.
     */
    public static String placedLine(String player, String source, String targetKind, java.util.UUID targetId, Vec3 at,
                                    double reach, long tick) {
        return "VOIDPULL placed player=" + player + " source=" + source + " target=" + targetKind + " " + targetId
                + String.format(Locale.ROOT, " at=%.3f %.3f %.3f", at.x(), at.y(), at.z()) + " reach=" + num(reach)
                + " tick=" + tick;
    }

    private static String num(double v) {
        return v == Math.rint(v) && Math.abs(v) < 1e15 ? Long.toString((long) v) : String.format(Locale.ROOT, "%.3f", v);
    }
}
