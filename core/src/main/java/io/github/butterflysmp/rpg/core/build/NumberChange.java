package io.github.butterflysmp.rpg.core.build;

/**
 * One {@code modify:} entry of an aspect: a whitelisted field, and a flat and/or a percent change. A record:
 * an immutable value whose fields are fixed at construction.
 *
 * <p>A change that changes nothing (both zero) is refused: it would read as a modification in the lore and
 * do nothing, the "-X that does nothing" case.
 */
public record NumberChange(AspectField field, double flat, double percent) {

    public NumberChange {
        if (field == null) throw new IllegalArgumentException("a modify entry needs a field");
        if (!Double.isFinite(flat) || !Double.isFinite(percent)) {
            throw new IllegalArgumentException(field.token() + ": flat and percent must be finite numbers");
        }
        if (flat == 0 && percent == 0) {
            throw new IllegalArgumentException(field.token() + ": a modify entry must change something (flat or percent)");
        }
    }

    /**
     * Whether this change makes the ability BETTER (true) or WORSE (false), by the field's direction
     * ({@link AspectField#higherIsBetter}); EMPTY when the flat and percent parts point opposite ways, which cannot be
     * called without the base. RULING 1b (the seat's amendment 1, 2026-12-21; SEAT PLACEHOLDER, OPEN FOR BEN).
     */
    public java.util.Optional<Boolean> better() {
        double flatSign = Math.signum(flat);
        double percentSign = Math.signum(percent);
        if (flatSign != 0 && percentSign != 0 && flatSign != percentSign) return java.util.Optional.empty();
        boolean raises = (flatSign != 0 ? flatSign : percentSign) > 0;
        return java.util.Optional.of(raises == field.higherIsBetter());
    }
}
