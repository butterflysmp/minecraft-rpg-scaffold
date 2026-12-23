package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.summon.SummonDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * A RIDING ABILITY, AS A SUMMONER WEAPON'S TOOLTIP NAMES IT (the Summoner lore piece, 2026-12-21; Ben: "Also get the Ridable
 * ability names", and his answer "Name them as abilities"). One constant per thing a ridden summon does on a key, as
 * {@code SummonRides} wires it (READ 2026-12-21): his left click throws the fireball when the ride authors
 * {@code ride.fireball} ({@code SummonRides.fireball}); his left click bites when the summon authors {@code bite}
 * ({@code SummonRides.bite}); his jump leaps when it authors {@code leap} ({@code SummonRides.jump}). Each needs a
 * {@code ride:} block, because each is a press made in the saddle.
 *
 * <p>The YAML key of each ({@link #key}) is the summon file's own key for it, so a weapon's {@code riding:} block reads as
 * the summon's. The key labels are the seat's brief's (SEAT PLACEHOLDER 2026-12-21, OPEN FOR BEN: the other abilities'
 * keys read "Right-Click" with a hyphen).
 *
 * <p>(An {@code enum} is a class with a fixed list of instances, here four since the Blaze Train, 2026-12-22.)
 */
public enum RideAbility {
    FIREBALL("fireball", "Left Click (Riding)"),
    /** X11 (2026-12-22): the Blaze Train, his ridden left click when the ride authors {@code ride.train}. */
    TRAIN("train", "Left Click (Riding)"),
    BITE("bite", "Left Click (Riding)"),
    LEAP("leap", "Jump (Riding)");

    private final String key;
    private final String inputLabel;

    RideAbility(String key, String inputLabel) {
        this.key = key;
        this.inputLabel = inputLabel;
    }

    /** The YAML key under a weapon's {@code riding:}, the summon file's own key for the same ability. */
    public String key() {
        return key;
    }

    /** The yellow key label beside the ability's gold name. */
    public String inputLabel() {
        return inputLabel;
    }

    /** The constant a {@code riding:} key names, or empty for a key that names none. */
    public static Optional<RideAbility> ofKey(String key) {
        if (key == null) return Optional.empty();
        String k = key.trim().toLowerCase(Locale.ROOT);
        for (RideAbility a : values()) {
            if (a.key.equals(k)) return Optional.of(a);
        }
        return Optional.empty();
    }

    /**
     * THE RIDING ABILITIES THIS SUMMON AUTHORS, in this enum's order: none without a {@code ride:} block; with one, the
     * fireball when the ride authors one, the bite and the leap when the summon authors each. A weapon's tooltip shows a
     * riding block for exactly these (the loader refuses a weapon whose {@code riding:} keys differ).
     */
    public static List<RideAbility> authoredBy(SummonDefinition summon) {
        List<RideAbility> out = new ArrayList<>();
        if (summon.ride().isEmpty()) return out;
        if (summon.ride().get().fireball().isPresent()) out.add(FIREBALL);
        if (summon.ride().get().train().isPresent()) out.add(TRAIN);   // X11 (2026-12-22)
        if (summon.bite().isPresent()) out.add(BITE);
        if (summon.leap().isPresent()) out.add(LEAP);
        return out;
    }
}
