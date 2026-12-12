package io.github.butterflysmp.rpg.core.accessory;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.enchant.EnchantCurve;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * RADIANT PULSE, AS A PURE DECISION (the seat's T2 to T5, 2026-12-01: the Healing Tome reworked into enchants). The four
 * enchants are {@code radiant_pulse} (the behaviour) and {@code pulsar}, {@code overflow}, {@code refund} (its modifiers);
 * each modifier's relation is declared on its effect ({@code EnchantEffect.modifies}, {@code modifierTerm}), and every
 * number is in the enchant files. This class holds no number of Ben's: it is handed the curves and the levels.
 *
 * <p>Ben, 2026-12-01: <i>"Radiant Pulse - Heals 10/20/30 HP to each ally in an 8 Block Radius every 12s"</i>; <i>"Pulsar -
 * Decreases the cooldown of Radiant Pulse by 1s/2s/3s"</i>; <i>"Overflow - Increases Healing Output by 5/10/15 HP"</i>;
 * <i>"Refund - Self Heals for an extra 5/10/15 every pulse"</i>; <i>"Don't forget it should heal friendly summons too"</i>.
 *
 * <h2>The terms (T3): {@link #terms}</h2>
 * <pre>
 * interval      = radiant_pulse's interval_ticks - the INTERVAL modifiers   240 / 220 / 200 / 180
 * an ally's heal = radiant_pulse's value         + the ALLY_HEAL modifiers  10 up to 45
 * his own heal   = an ally's heal                + the SELF_HEAL modifiers  10 up to 60
 * </pre>
 * FLAT: never his level, his gear score, his stats or a crit. Each heal is capped at what the body misses.
 *
 * <h2>Who is an ally (T4): {@link #isAlly}</h2>
 * Within {@code radius} blocks of his feet (feet to feet, inclusive), in his world, alive (custom health above 0), not a
 * spectator, a {@link Kind#PLAYER} (him included) or a {@link Kind#SUMMON} (a body the summon store owns), AND ALLIED WITH
 * HIM by the one port (the seat's A5, 2026-12-02; Ben: "4. Yes, only party members"): himself, his party's members, and the
 * summons of any of them. A player outside his party and that player's summon are NOT healed. Never a mob, an animal, a
 * villager or an armour stand. (Until 2026-12-02 every player and every player's summon was an ally: a SEAT PLACEHOLDER
 * "until a party system exists".)
 *
 * <h2>When it fires (T5): {@link Decision#fires}</h2>
 * Only when at least one ally is hurt (health below its max). Then each hurt ally is healed; an ally at full health gains
 * nothing.
 */
public final class RadiantPulse {

    private RadiantPulse() {}

    /** Which term of a pulse a modifier moves: a declared property of the modifier's effect (T2). */
    public enum Term implements ModifierTerm {
        /** Ticks taken OFF the interval (Pulsar). */
        INTERVAL,
        /** HP added to EVERY heal, his included (Overflow: "Increases Healing Output"). */
        ALLY_HEAL,
        /** HP added to HIS heal only (Refund: "Self Heals for an extra"). */
        SELF_HEAL
    }

    /** One modifier on the worn item: its term, its curve (from its own file), and its level there (0 = locked). */
    public record Modifier(Term term, List<Integer> curve, int level) {
        public Modifier {
            curve = List.copyOf(curve);
        }
    }

    /** A pulse's three terms. */
    public record Terms(int intervalTicks, int allyHeal, int selfHeal) {}

    /**
     * THE ONE FUNCTION (T3): the terms of a pulse from Radiant Pulse's interval and curve, its level, and its modifiers'.
     * Empty when Radiant Pulse is at level 0 (locked or absent): no pulse. A modifier at level 0 adds nothing.
     *
     * @throws IllegalArgumentException when the modifiers would take the interval below 1 tick (refused, never floored:
     *                                  a floor would pulse at a number nobody wrote; the accessory loader asks this
     *                                  function at every column's top level, so a file that could reach it is refused)
     */
    public static Optional<Terms> terms(int baseIntervalTicks, List<Integer> healCurve, int radiantLevel,
                                       List<Modifier> modifiers) {
        if (radiantLevel < 1) return Optional.empty();
        int interval = baseIntervalTicks;
        int ally = value(healCurve, radiantLevel);
        int self = 0;
        for (Modifier m : modifiers) {
            int v = value(m.curve(), m.level());
            switch (m.term()) {
                case INTERVAL -> interval -= v;
                case ALLY_HEAL -> ally += v;
                case SELF_HEAL -> self += v;
            }
        }
        if (interval < 1) {
            throw new IllegalArgumentException("radiant pulse interval would be " + interval + " ticks (" + baseIntervalTicks
                    + " less its modifiers); it must be 1 or more");
        }
        return Optional.of(new Terms(interval, ally, ally + self));
    }

    private static int value(List<Integer> curve, int level) {
        return (int) EnchantCurve.valueAt(curve, level);
    }

    /** What a body near the wearer is, as far as the pulse cares. */
    public enum Kind {
        PLAYER, SUMMON, MOB, ARMOR_STAND, OTHER;
    }

    /** How a heal is traced: the wearer, another player, or a summon. */
    public enum HealKind {
        SELF, PLAYER, SUMMON;

        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** One body near the wearer, read on his thread: its custom {@code health} and {@code max}, its world, its feet. */
    public record Candidate(UUID id, String name, Kind kind, String world, Vec3 feet, boolean alive, boolean spectator,
                            double health, double max) {}

    /** One heal the pulse decided: whom, as what, the health before, the amount, the health it will read after. */
    public record Heal(UUID id, String name, HealKind kind, double before, double amount, double after) {}

    /** The pulse's answer: how many allies it counted, and each heal in candidate order. It fires iff it heals someone. */
    public record Decision(int allies, List<Heal> heals) {
        public Decision {
            heals = List.copyOf(heals);
        }

        public boolean fires() {
            return !heals.isEmpty();
        }
    }

    /**
     * Is this body an ally the pulse counts (T4, A5)? Hurt or not is decided after.
     *
     * @param allied the allegiance port's answer for (the wearer, this body)
     */
    public static boolean isAlly(double radius, String wearerWorld, Vec3 wearerFeet, Candidate c, boolean allied) {
        boolean allowedKind = c.kind() == Kind.PLAYER || c.kind() == Kind.SUMMON;
        return allowedKind && allied
                && c.world() != null && c.world().equals(wearerWorld)
                && c.feet().distanceSquared(wearerFeet) <= radius * radius
                && c.alive() && c.health() > 0
                && !c.spectator();
    }

    /**
     * Decide one pulse (T4, T5). Each body is counted once (by id, first seen). The wearer is healed {@code selfHeal}; every
     * other ally {@code allyHeal}; each capped at what it misses. A full ally gains nothing.
     */
    public static Decision decide(Terms terms, double radius, UUID wearer, String wearerWorld, Vec3 wearerFeet,
                                  io.github.butterflysmp.rpg.core.party.Allegiance allegiance, List<Candidate> nearby) {
        Set<UUID> seen = new HashSet<>();
        int allies = 0;
        List<Heal> heals = new ArrayList<>();
        for (Candidate c : nearby) {
            if (!seen.add(c.id())) continue;
            if (!isAlly(radius, wearerWorld, wearerFeet, c, allegiance.allied(wearer, c.id()))) continue;
            allies++;
            if (!(c.health() < c.max())) continue;   // full: nothing
            boolean self = c.id().equals(wearer);
            HealKind kind = self ? HealKind.SELF : c.kind() == Kind.SUMMON ? HealKind.SUMMON : HealKind.PLAYER;
            double amount = Math.min(self ? terms.selfHeal() : terms.allyHeal(), c.max() - c.health());
            heals.add(new Heal(c.id(), c.name(), kind, c.health(), amount, Math.min(c.max(), c.health() + amount)));
        }
        return new Decision(allies, heals);
    }

    // ---- T8: the wording. SEAT PLACEHOLDER 2026-12-01, OPEN FOR BEN. ----

    /** Ticks as seconds, without a trailing ".0": 240 is "12", 250 is "12.5". */
    public static String seconds(int ticks) {
        return new BigDecimal(ticks).divide(new BigDecimal(20)).stripTrailingZeros().toPlainString();
    }

    private static String blocks(double radius) {
        return BigDecimal.valueOf(radius).stripTrailingZeros().toPlainString();
    }

    /** Radiant Pulse's line, with the numbers the item's current levels give. */
    public static String pulseLine(double radius, Terms t) {
        return "Heals allies within " + blocks(radius) + " blocks for " + t.allyHeal() + " every " + seconds(t.intervalTicks())
                + "s";
    }

    /**
     * THE ITEM'S ABILITY BLOCK'S DESCRIPTION (the seat's T2, 2026-12-12; BEN: "15. Healing Tome ability description doesn't
     * match other abilities"): {@link #pulseLine} without its cadence, then {@link #selfLine} when Refund raises his heal, and
     * the LAST line ends with a full stop. The cadence is {@link #cadence}. The stats sheet keeps {@link #pulseLine}.
     */
    public static java.util.List<String> description(double radius, Terms t) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        lines.add("Heals allies within " + blocks(radius) + " blocks for " + t.allyHeal());
        selfLine(t).ifPresent(lines::add);
        lines.set(lines.size() - 1, lines.getLast() + ".");
        return java.util.List.copyOf(lines);
    }

    /** The block's cadence line (T2): {@code "Cooldown: 12.0s"}, formatted as a weapon's cooldown is. */
    public static String cadence(Terms t) {
        return "Cooldown: " + io.github.butterflysmp.rpg.core.weapon.WeaponLoreLines.cooldownLabel(t.intervalTicks());
    }

    /** The second line, only when his heal is more than an ally's (Refund active). */
    public static Optional<String> selfLine(Terms t) {
        return t.selfHeal() == t.allyHeal() ? Optional.empty() : Optional.of("and heals you for " + t.selfHeal());
    }

    /** A modifier's own line, at the value its level gives. */
    public static String modifierLine(Term term, int value) {
        return switch (term) {
            case INTERVAL -> "-" + seconds(value) + "s Radiant Pulse cooldown";
            case ALLY_HEAL -> "+" + value + " Radiant Pulse healing";
            case SELF_HEAL -> "+" + value + " Radiant Pulse self-heal";
        };
    }
}
