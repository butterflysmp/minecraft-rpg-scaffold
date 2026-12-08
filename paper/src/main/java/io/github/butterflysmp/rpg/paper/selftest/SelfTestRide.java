package io.github.butterflysmp.rpg.paper.selftest;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * THE RIDE'S DRIVERS, THEIR GRAMMAR AND THEIR LINES (the seat's brief "THE RIDEABLE BONE WHISTLE WOLF", PR 5, D1 and D2,
 * 2026-12-08). Pure, so the suite holds every line whole; {@code SelfTestDrivers} acts and logs.
 *
 * <ul>
 *   <li>{@code mount: <weapon>}: a synthetic {@code PlayerInteractEntityEvent} with {@code EquipmentSlot.HAND} on HIS
 *       summon of that weapon, into every listener, so the shipped mount path (R2) decides.</li>
 *   <li>{@code ride_input: "<forward> <backward> <left> <right> <jump>"}: five 0s and 1s, as a synthetic
 *       {@code PlayerInputEvent} into every listener (R5's own route); sneak and sprint are false.</li>
 *   <li>{@code sneak: on|off}: {@code Player#setSneaking}, the shift vanilla's {@code Player.rideTick} reads to dismount
 *       (READ, the reads account H.g).</li>
 *   <li>{@code probe_ride: <weapon>}: his vehicle, the body's passengers, both positions, the body's yaw, its
 *       {@code STEP_HEIGHT} as the server holds it, and whether it stands on the ground.</li>
 * </ul>
 */
final class SelfTestRide {

    private SelfTestRide() {}

    /** The five keys of a {@code ride_input} step. */
    record Keys(boolean forward, boolean backward, boolean left, boolean right, boolean jump) { }

    /** {@code "<f> <b> <l> <r> <j>"}, each 0 or 1; anything else is refused at load. */
    static Optional<Keys> parseKeys(String arg) {
        String[] f = arg.trim().split("\\s+");
        if (f.length != 5) return Optional.empty();
        boolean[] b = new boolean[5];
        for (int i = 0; i < 5; i++) {
            if (f[i].equals("1")) b[i] = true;
            else if (!f[i].equals("0")) return Optional.empty();
        }
        return Optional.of(new Keys(b[0], b[1], b[2], b[3], b[4]));
    }

    /** A weapon id: one word of lower case, digits and underscores. */
    static boolean weaponArg(String arg) {
        return arg.trim().matches("[a-z0-9_]+");
    }

    /** {@code on} or {@code off}. */
    static Optional<Boolean> parseSneak(String arg) {
        return switch (arg.trim()) {
            case "on" -> Optional.of(true);
            case "off" -> Optional.of(false);
            default -> Optional.empty();
        };
    }

    /** An {@code org.bukkit.Input} with fixed keys, for the synthetic event. Sneak and sprint are never held. */
    record Input(boolean isForward, boolean isBackward, boolean isLeft, boolean isRight, boolean isJump, boolean isSneak,
                 boolean isSprint) implements org.bukkit.Input {
        static Input of(Keys k) {
            return new Input(k.forward(), k.backward(), k.left(), k.right(), k.jump(), false, false);
        }
    }

    static String mountLine(String weapon, UUID body, boolean cancelled, UUID vehicle, long tick) {
        return String.format(Locale.ROOT, "DRIVE mount weapon=%s body=%s cancelled=%b vehicle=%s tick=%d", weapon, body,
                cancelled, vehicle == null ? "none" : vehicle, tick);
    }

    static String mountNoneLine(String weapon) {
        return "DRIVE mount weapon=" + weapon + " none: no summon of his for it";
    }

    static String inputLine(Keys k, long tick) {
        return String.format(Locale.ROOT, "DRIVE ride_input forward=%b backward=%b left=%b right=%b jump=%b tick=%d",
                k.forward(), k.backward(), k.left(), k.right(), k.jump(), tick);
    }

    static String sneakLine(boolean on, boolean readBack, long tick) {
        return String.format(Locale.ROOT, "DRIVE sneak on=%b read=%b tick=%d", on, readBack, tick);
    }

    /**
     * One {@code RIDEPROBE} line. {@code step} is the body's STEP_HEIGHT value, or NaN when it carries none ("none").
     */
    static String probeLine(String weapon, UUID body, UUID vehicle, List<UUID> passengers, double hx, double hy, double hz,
                            double bx, double by, double bz, double bodyYaw, double step, boolean onGround, long tick) {
        return String.format(Locale.ROOT, "RIDEPROBE weapon=%s body=%s vehicle=%s passengers=%s him=%.3f %.3f %.3f"
                        + " body_at=%.3f %.3f %.3f body_yaw=%.2f step=%s on_ground=%b tick=%d", weapon, body,
                vehicle == null ? "none" : vehicle, passengers, hx, hy, hz, bx, by, bz, bodyYaw,
                Double.isNaN(step) ? "none" : String.format(Locale.ROOT, "%.3f", step), onGround, tick);
    }

    static String probeNoneLine(String weapon, UUID vehicle) {
        return "RIDEPROBE none weapon=" + weapon + " vehicle=" + (vehicle == null ? "none" : vehicle);
    }

    /** A {@code probe_bite_sweep} argument: the weapon whose bite group is read, and the bite clock's cadence in ticks. */
    record SweepArg(String weapon, int cadence) { }

    /**
     * {@code "<weapon> <cadence>"}: a weapon id and a whole number of ticks, 1 or more; anything else is refused at load.
     * CC'S CALL: the cadence is the scenario's to give (its numbers test asserts it equals the shipped
     * {@code attack_cadence_ticks}), because no summon registry reaches the selftest. Alternative: a store accessor for
     * the last bite's tick, a change in core.
     */
    static Optional<SweepArg> parseSweep(String arg) {
        String[] f = arg.trim().split("\\s+");
        if (f.length != 2 || !weaponArg(f[0]) || !f[1].matches("[1-9][0-9]{0,8}")) return Optional.empty();
        return Optional.of(new SweepArg(f[0], Integer.parseInt(f[1])));
    }

    /**
     * One {@code BITESWEEP} line: {@code item} is his item cooldown on {@code group} in ticks; {@code clock} the body's bite
     * clock, or null when he has no summon of the weapon ("none"); {@code body} and {@code vehicle} null as "none".
     */
    static String sweepLine(String weapon, String group, int item, Long clock, int cadence, UUID body, UUID vehicle,
                            long tick) {
        return String.format(Locale.ROOT, "BITESWEEP weapon=%s group=%s item=%d clock=%s cadence=%d body=%s vehicle=%s tick=%d",
                weapon, group, item, clock == null ? "none" : clock.toString(), cadence, body == null ? "none" : body,
                vehicle == null ? "none" : vehicle, tick);
    }
}
