package io.github.butterflysmp.rpg.paper.souls;

import io.github.butterflysmp.rpg.core.souls.Souls;

/** The {@code /rpg souls} reply (S10, dev), read by the gate's rows by its named fields. Pure, so it is a unit row. */
public final class SoulsCommandLine {

    private SoulsCommandLine() {}

    public static String show(String player, double current, double max, double harvesting, boolean seeded) {
        return "SOULS player=" + player + " current=" + Souls.whole(current) + " max=" + Souls.whole(max)
                + " harvesting=" + Souls.whole(harvesting) + " seeded=" + seeded;
    }
}
