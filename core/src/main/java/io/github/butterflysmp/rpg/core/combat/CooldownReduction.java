package io.github.butterflysmp.rpg.core.combat;

/**
 * CHRONOS'S ONE SEAM (the seat's T3, 2026-11-28; Ben: "Decreases weapon and ability cooldowns by 10/20/30% (This does
 * not include ultimate abilities)"). Every cooldown Chronos reduces is reduced HERE, and nowhere else; every cooldown the
 * engine starts passes through {@link #start}, reduced or not, so a trace can show that an ultimate was left alone.
 *
 * <h2>The arithmetic</h2>
 *
 * {@code ticks = round-half-up(base x (1 - percent / 100))}, never below {@link #FLOOR_TICKS} and never above the base.
 * {@code base} is the cooldown AFTER every flat change (Fast and Fungal's tune (replaced 2026-12-22 by Rapid Growth), an aspect's {@code cooldown_ticks}
 * change, attack speed on a basic attack): the length the engine started before Chronos existed. So the order is the
 * seat's T5: flat first, then the percent. Blast Fungus with Fast and Fungal III and Chronos III: (140 - 60) x 0.7 = 56 (a preserved reading: Fast and Fungal replaced 2026-12-22 by Rapid Growth).
 *
 * <p><b>The percent is clamped to 0..{@link #MAX_PERCENT} where it is read</b> ({@link #clamp}): a guard for a later
 * source, not a ruling on balance (T2). A negative never lengthens a cooldown.
 *
 * <p><b>Read ONCE, at the moment the cooldown is STARTED</b> (T3): the percent rides the caster's snapshot, taken on the
 * caster's own thread at the press, and the tracker stores only the tick the cooldown ends. A cooldown already running
 * is never recomputed when his armor changes.
 *
 * <p><b>Rounding, computed in whole numbers.</b> {@code base x (100 - p)} is an exact integer for an integer percent, so
 * the half-up decision is made on integers ({@code floor((2n + 100) / 200)}) rather than on a double that might sit one
 * ULP either side of a half. A non-integer percent (no shipped source makes one) takes the double path.
 *
 * <p>In {@code core}: pure, no Bukkit. Java note: {@code Start} is a RECORD (an immutable value class whose fields,
 * constructor, {@code equals} and {@code toString} the compiler writes from the one line that declares it).
 */
public final class CooldownReduction {

    private CooldownReduction() {}

    /** T2: the most the stat can take off, where it is read. A guard for a later source, not a ruling on balance. */
    public static final int MAX_PERCENT = 90;

    /** T3: the shortest cooldown a reduction can leave. SEAT PLACEHOLDER 2026-11-28 (a guard; one input-grid step). */
    public static final int FLOOR_TICKS = 4;

    /**
     * T4: what kind of cooldown a start is, decided by WHERE the cast came from (the slot, the trigger, the accessory),
     * never by an ability id. Java note: an enum constant can carry a value; here each says whether Chronos reduces it.
     */
    public enum Kind {
        /** (i) Every weapon trigger's cooldown, any class: a staff, Blast Fungus, the Bone Whistle's summon. BEN. */
        WEAPON(true),
        /** (ii) An Active cast from the Ability Stone (the Left or Right slot). BEN: "ability cooldowns". */
        ACTIVE(true),
        /** (iii) The Ultimate (the Q slot). BEN: "(This does not include ultimate abilities)". */
        ULTIMATE(false),
        /** (iv) An accessory's cooldown (the Blink Tome's). SEAT PLACEHOLDER 2026-11-28, OPEN FOR BEN: he did not say. */
        ACCESSORY(false),
        /** (v) Anything else that starts a cooldown: an ability cast by id with no slot, or none named. Never reduced. */
        OTHER(false);

        private final boolean reduced;

        Kind(boolean reduced) {
            this.reduced = reduced;
        }

        /** Does Chronos reduce a cooldown of this kind? */
        public boolean reduced() {
            return reduced;
        }

        /**
         * T4: a stone cast's kind, by the SLOT it came from (never the ability id): Left and Right are ACTIVE, Q is
         * ULTIMATE. Exhaustive, so a new slot is a compile error here until someone decides what it is.
         */
        public static Kind ofSlot(io.github.butterflysmp.rpg.core.build.LoadoutSlot slot) {
            return switch (slot) {
                case ACTIVE_1, ACTIVE_2 -> ACTIVE;
                case ULTIMATE -> ULTIMATE;
            };
        }

        /** The trace's token: {@code weapon}. */
        public String token() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * One cooldown started: the base it was asked for, the percent APPLIED (0 when the kind is not reduced: the T8 form
     * chosen, so an ultimate reads {@code reduction=0}), the ticks actually started, and the kind.
     */
    public record Start(int base, int reduction, int ticks, Kind kind) {

        /** T8's trace line, whole: {@code COOLDOWN start player= key= base= reduction= ticks= kind= tick=}. */
        public String line(String player, String key, long tick) {
            return "COOLDOWN start player=" + player + " key=" + key + " base=" + base + " reduction=" + reduction
                    + " ticks=" + ticks + " kind=" + kind.token() + " tick=" + tick;
        }
    }

    /** The stat's value as it is read: 0..{@link #MAX_PERCENT}; NaN reads 0. */
    public static double clamp(double percent) {
        if (!(percent > 0)) return 0.0;
        return Math.min(percent, MAX_PERCENT);
    }

    /** T3: the cooldown {@code baseTicks} becomes at {@code percent}, clamped; never below the floor, never above the base. */
    public static int reduce(int baseTicks, double percent) {
        double p = clamp(percent);
        if (p == 0 || baseTicks <= 0) return baseTicks;
        long reduced;
        if (p == Math.rint(p)) {
            long n = (long) baseTicks * (100 - (long) p);   // exact
            reduced = (2 * n + 100) / 200;                   // round half up, in integers (n >= 0)
        } else {
            reduced = (long) Math.floor(baseTicks * (100.0 - p) / 100.0 + 0.5);
        }
        return (int) Math.min(baseTicks, Math.max(FLOOR_TICKS, reduced));
    }

    /** T3/T8: the start for a cooldown of {@code kind}: reduced by {@code wornPercent} only when the kind is reduced. */
    public static Start start(int baseTicks, double wornPercent, Kind kind) {
        return start(baseTicks, wornPercent, kind, 0);
    }

    /**
     * {@link #start}, never below {@code inFlightFloor}: a volley's {@code CastSpec.minimumCooldownTicks}, the guard that
     * stops a burst being re-pressed while its shots are still flying. CC'S CALL (PLAN-recovery-chronos.md 2): the
     * percent may not undo that guard, so the floor is raised again AFTER it, exactly as {@code AbilityService} raises it
     * after attack speed. The base already includes it, so {@code inFlightFloor <= base} and "never above the base" holds.
     */
    public static Start start(int baseTicks, double wornPercent, Kind kind, int inFlightFloor) {
        int applied = kind.reduced() ? (int) Math.round(clamp(wornPercent)) : 0;
        int ticks = kind.reduced() ? Math.max(reduce(baseTicks, wornPercent), Math.min(inFlightFloor, baseTicks)) : baseTicks;
        return new Start(baseTicks, applied, ticks, kind);
    }
}
