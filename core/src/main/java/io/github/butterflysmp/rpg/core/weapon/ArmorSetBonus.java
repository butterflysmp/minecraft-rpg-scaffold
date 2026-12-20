package io.github.butterflysmp.rpg.core.weapon;

import java.util.Locale;

/**
 * One entry of a tier file's {@code set_bonus:} list (the seat's B1, 2026-11-25): what wearing all four pieces of that
 * tier grants. FLAT (B4, Ben: "No it's flat"): no entry scales with gear score.
 *
 * <p><b>ONE EXCEPTION SINCE 2026-12-20: a {@code defense} entry.</b> Ben's Defense rework, change 3: "Set bonus Defense
 * (Diamond +20, Netherite +40): multiplied by the set's average gear score / 100 (+80 and +160 at 400)." It is
 * multiplied in {@code ArmorSetContributions.of}, through {@code GearScore.setDefense}. Every other type is still flat.
 *
 * <p><b>THE TYPE ENUM IS THE ONLY STAT NAME IN JAVA.</b> Which set grants what, and how much, is content.
 *
 * <p><b>ONE UNIT CONVERSION, HERE.</b> {@code health_regen} is authored in the per-5-seconds unit Ben used ("+2 regen,
 * this is to the every 5s number") and the engine's health regen is per SECOND, so {@link #engineValue} divides it by
 * {@link #HEALTH_REGEN_AUTHORED_SECONDS}, once. Every other type is authored in the engine's own unit: mana regen per
 * second (Ben: "this is every second"), max health and defense in points, max summons in summons.
 *
 * <p><b>CORRECTED 2026-11-25 (the seat's Q1 to Q3): {@code quiver_size_percent} IS A TYPE.</b> The quiver stat gained
 * a second, percent term, so the STOP below ended. The paragraph is kept as the record:
 *
 * <p><b>{@code quiver_size_percent} IS NOT A TYPE, AND THAT IS A STOP, NOT AN OMISSION</b> (PLAN-armor-sets.md 3.3): the
 * quiver's per-player stat is additive only, so a percent has no per-player modifier path, which the seat's B3 names as
 * a STOP for that stat alone. Absent from the enum, an authored {@code quiver_size_percent} is refused as unknown, so no
 * chainmail tooltip can advertise a bonus nothing delivers.
 */
public record ArmorSetBonus(Type type, double value, int pieces, java.util.Optional<ArmorStrike> strike,
                            java.util.Optional<ArmorSummon> summon) {

    /**
     * THE VOIDREN SET'S V2 (2026-12-19): a stat or strike entry, which keeps no summon (every entry before the summon type).
     */
    public ArmorSetBonus(Type type, double value, int pieces, java.util.Optional<ArmorStrike> strike) {
        this(type, value, pieces, strike, java.util.Optional.empty());
    }

    /**
     * V2: a SUMMON entry's {@code value}. It keeps ONE summon, so its value is 1, and the record's existing value check (a
     * finite, non-zero number) holds for it unchanged, as a strike's value is its damage. Nothing reads it as a stat.
     */
    public static final double SUMMON_VALUE = 1;

    /** V2: a SUMMON entry at a count. Its terms are content ({@link ArmorSummon}); its value is {@link #SUMMON_VALUE}. */
    public static ArmorSetBonus summon(ArmorSummon summon, int pieces) {
        return new ArmorSetBonus(Type.SUMMON, SUMMON_VALUE, pieces, java.util.Optional.empty(), java.util.Optional.of(summon));
    }

    /**
     * THE COUNT AN ENTRY NEEDS WHEN IT DECLARES NONE (the seat's A2, 2026-12-03, the Wither Rot brief): the whole set, so
     * every file written before {@code pieces:} existed reads exactly as it did (B2, Ben: "Full set only").
     */
    public static final int FULL_SET = 4;   // ArmorSlot.values().length; a constant expression so it can be read in a switch

    /** An entry that needs the whole set: every caller before A2. */
    public ArmorSetBonus(Type type, double value) {
        this(type, value, FULL_SET, java.util.Optional.empty());
    }

    /** A stat entry at a count (A2). */
    public ArmorSetBonus(Type type, double value, int pieces) {
        this(type, value, pieces, java.util.Optional.empty());
    }

    /** A3: a STRIKE entry at a count. Its {@code value} is its damage, so the record's own checks hold for it. */
    public static ArmorSetBonus strike(ArmorStrike strike, int pieces) {
        return new ArmorSetBonus(Type.STRIKE, strike.damage(), pieces, java.util.Optional.of(strike));
    }

    /**
     * A2: WHICH OF A SET'S ENTRIES ARE LIVE, a pure function of how many of its pieces are worn. An entry is live when
     * its {@code pieces} is met; and for a KIND ({@link Type}) declared at more than one count, ONLY THE HIGHEST COUNT
     * MET is live (Ben, of the 4-piece strike: "An upgraded version"), so 2 or 3 pieces give the 2-piece entry and 4 give
     * the 4-piece entry, never both. Entries of different kinds are independent and still add as before. Two entries of
     * one kind at the SAME count are both live, as before A2 (where every entry was at 4). Declared order is kept.
     *
     * @param worn how many of the set's pieces are worn, each in its own slot (a broken piece counts: B2)
     */
    public static java.util.List<ArmorSetBonus> live(java.util.List<ArmorSetBonus> declared, int worn) {
        java.util.Map<Type, Integer> highest = new java.util.EnumMap<>(Type.class);
        for (ArmorSetBonus b : declared) {
            if (b.pieces() <= worn) highest.merge(b.type(), b.pieces(), Math::max);
        }
        return declared.stream().filter(b -> b.pieces() <= worn && b.pieces() == highest.get(b.type())).toList();
    }

    /**
     * Ben's unit for health regen: "the every 5s number". The stats sheet's own window
     * ({@code StatsSheetLines.RATE_WINDOW_SECONDS}, 5), not a second literal 5 (the seat's U1, 2026-11-27): the same
     * value, so the engine is untouched ({@code RegenTooltipsSheetUnitTest} pins leather's 0.4 per second).
     */
    public static final double HEALTH_REGEN_AUTHORED_SECONDS =
            io.github.butterflysmp.rpg.core.combat.StatsSheetLines.RATE_WINDOW_SECONDS;

    public enum Type {
        HEALTH_REGEN, MANA_REGEN, MAX_SUMMONS, MAX_HEALTH, DEFENSE,
        /**
         * Q3 (2026-11-25): a percent of the quiver (50 = +50%), its own term of the quiver stat (Q1). Since the seat's C2
         * (2026-12-07) that stat sizes the PLAYER's quiver alone (a crossbow's magazine reads no player stat), and no
         * shipped set declares it: chainmail moved to {@link #RELOAD_TIME_PERCENT}. Held by a fixture test.
         */
        QUIVER_SIZE_PERCENT,
        /**
         * C1 (2026-12-07; Ben: full Chainmail set, "50% faster reloads"): a percent cut of the held weapon's AUTHORED reload
         * (50 = 50% off), its own stat, resolved by {@code ReloadTime.resolve(authored, bonus, percent)}.
         */
        RELOAD_TIME_PERCENT,
        /** A3 (2026-12-03): a STRIKE that acts (ArmorStrike); its value is its damage, and it is no stat. */
        STRIKE,
        /**
         * V2 (2026-12-19, the Voidren set): a SUMMON the set keeps while the entry is live ({@link ArmorSummon}); its value
         * is {@link #SUMMON_VALUE}, and it is no stat.
         */
        SUMMON;

        /** The YAML token: {@code health_regen}. */
        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** By token, case-insensitively; null for an unknown type, which the loader refuses. */
        public static Type fromToken(String token) {
            if (token == null) return null;
            for (Type t : values()) if (t.token().equalsIgnoreCase(token.trim())) return t;
            return null;
        }
    }

    public ArmorSetBonus {
        if (type == null) throw new IllegalArgumentException("a set bonus needs a type");
        // Negated, so NaN is refused with the infinities and zero (the seat's B1: "a non-finite or zero value").
        if (!Double.isFinite(value) || value == 0) {
            throw new IllegalArgumentException("set bonus " + type.token() + " has value " + value
                    + "; it must be a finite, non-zero number");
        }
        // A2: one to four pieces. A count above the slot count could never be met, and one below 1 always would be.
        if (pieces < 1 || pieces > FULL_SET) {
            throw new IllegalArgumentException("set bonus " + type.token() + " needs " + pieces
                    + " pieces; it must be 1 to " + FULL_SET);
        }
        // A3: a strike carries its terms, and only a strike does.
        strike = strike == null ? java.util.Optional.empty() : strike;
        if ((type == Type.STRIKE) != strike.isPresent()) {
            throw new IllegalArgumentException("set bonus " + type.token() + (type == Type.STRIKE
                    ? " needs its strike terms" : " cannot carry strike terms"));
        }
        // V2 (2026-12-19): a summon entry carries its terms, and only a summon entry does.
        summon = summon == null ? java.util.Optional.empty() : summon;
        if ((type == Type.SUMMON) != summon.isPresent()) {
            throw new IllegalArgumentException("set bonus " + type.token() + (type == Type.SUMMON
                    ? " needs its summon terms" : " cannot carry summon terms"));
        }
        if (type == Type.MAX_SUMMONS && value != Math.rint(value)) {
            throw new IllegalArgumentException("set bonus max_summons has value " + value + "; it must be a whole number");
        }
    }

    /** The value in the engine's unit: health regen per second, everything else as authored. */
    public double engineValue() {
        // R3 (2026-11-28): the conversion is HealthRegen's, shared with Recovery, so the two cannot drift. It divides by the
        // sheet's window, which is HEALTH_REGEN_AUTHORED_SECONDS (RegenTooltipsSheetUnitTest pins both at 5).
        return type == Type.HEALTH_REGEN
                ? io.github.butterflysmp.rpg.core.combat.HealthRegen.perSecondFromPerFiveSeconds(value) : value;
    }
}
